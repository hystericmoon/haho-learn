package com.example.ui

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.ui.components.PictureCache
import com.example.ui.components.decodePicture
import com.example.ui.components.decodeScreenPicture
import com.example.ui.components.pictureSample
import com.example.ui.components.rememberPicture
import com.example.ui.components.screenPictureSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-port-xxhdpi")
class PictureTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun sample_keepsEveryDrawnPixel_andNotTwiceAsMany() {
        val sources = listOf(1 to 1, 189 to 232, 256 to 256, 513 to 640, 1200 to 675, 1601 to 2561, 3200 to 1800)
        val needs = listOf(1, 2, 63, 94, 95, 128, 300, 599, 600, 601, 2000, 5000)
        for ((w, h) in sources) for (need in needs) {
            // The picture's own shape, as Fit and Crop draw it.
            val needW = need
            val needH = maxOf(1, need * h / w)
            val s = pictureSample(w, h, needW, needH)
            val what = "$w x $h drawn $needW x $needH gives $s"
            assertEquals(what, 0, s and (s - 1))
            if (s > 1) {
                assertTrue(what, w / s >= needW && h / s >= needH)
            }
            // One step smaller would lose pixels, so there are never twice as many as needed.
            assertTrue(what, w / (s * 2) < needW || h / (s * 2) < needH)
        }
        // A shape unlike the box: the tighter side decides, neither side goes below the need.
        assertEquals(2, pictureSample(2000, 1000, 100, 500))
        assertEquals(1, pictureSample(100, 100, 400, 10))
    }

    @Test
    fun aFullScreenPictureShrinksFurtherOnlyOnAWeakDeviceAndWhenHeavy() {
        // 2560 x 1600 x 4 bytes is 16 MB.
        assertEquals(2, screenPictureSample(2560, 1600, 1920, 1200, 1920, 1200, lowRam = true))
        assertEquals(1, screenPictureSample(2560, 1600, 1920, 1200, 1920, 1200, lowRam = false))
        assertEquals(1, screenPictureSample(2560, 1600, 1920, 1200, 1920, 1200, lowRam = true, bytesPerPixel = 2))
        // Not full screen: stays sharp.
        assertEquals(1, screenPictureSample(2560, 1600, 1400, 800, 1920, 1200, lowRam = true))
    }

    @Test
    fun cacheSizeFollowsTheMemoryClass() {
        assertEquals(32 shl 20, PictureCache.maxBytes(256, lowRam = false))
        assertEquals(48 shl 20, PictureCache.maxBytes(512, lowRam = false))
        assertEquals((96L shl 20).toInt() / 10, PictureCache.maxBytes(96, lowRam = true))
    }

    @Test
    fun rememberPicture_keepsTheSize_andDecodesOnlyWhatIsDrawn() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        PictureCache.of(context).evictAll()
        // One from drawable-nodpi and one that Android would scale with the screen's density.
        val ids = listOf(R.drawable.ill_home_hero, R.drawable.clay_juz30_puzzle)
        val expected = HashMap<Int, Size>()
        val actual = HashMap<Int, Size>()
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { act ->
                act.setContent {
                    for (id in ids) {
                        expected[id] = painterResource(id).intrinsicSize
                        val picture = rememberPicture(id)
                        actual[id] = picture.intrinsicSize
                        Image(picture, contentDescription = null, modifier = Modifier.size(40.dp))
                    }
                }
            }
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            scenario.onActivity { act ->
                val view = act.window.decorView
                view.draw(Canvas(Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)))
            }
        }
        for (id in ids) assertEquals(expected[id], actual[id])
        // 40 dp is 120 px: 1152 x 864 halves three times (144 x 108 >= 120 x 90), 512 x 512 twice (128 x 128).
        assertEquals(144, PictureCache.of(context).get(R.drawable.ill_home_hero).width)
        assertEquals(128, PictureCache.of(context).get(R.drawable.clay_juz30_puzzle).width)
    }

    @Test
    fun cacheKeep_ignoresOversizedBitmap_andKeepsHigherResolution() {
        val smallBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val mediumBmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val hugeBmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888) // 1 MB > 200 KB max
        val cache = object : LruCache<Int, Bitmap>(200 * 1024) {
            override fun sizeOf(key: Int, value: Bitmap) = value.allocationByteCount
        }
        PictureCache.keep(cache, 1, smallBmp)
        assertEquals(64, cache.get(1).width)

        // Smaller bitmap must not replace a larger cached one.
        PictureCache.keep(cache, 1, mediumBmp)
        assertEquals(128, cache.get(1).width)
        PictureCache.keep(cache, 1, smallBmp)
        assertEquals(128, cache.get(1).width)

        // Oversized bitmap must not evict existing entries.
        PictureCache.keep(cache, 2, hugeBmp)
        assertNull(cache.get(2))
        assertEquals(128, cache.get(1).width)
    }

    @Test
    @Suppress("DEPRECATION")
    fun cacheTrim_clearsOnLowMemoryAndUiHidden_only() {
        val cache = object : LruCache<Int, Bitmap>(1024 * 1024) {
            override fun sizeOf(key: Int, value: Bitmap) = value.allocationByteCount
        }
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)

        cache.put(1, bmp)
        PictureCache.trim(cache, ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE)
        assertEquals(bmp, cache.get(1))

        PictureCache.trim(cache, ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        assertNull(cache.get(1))

        cache.put(2, bmp)
        PictureCache.trim(cache, ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        assertNull(cache.get(2))
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land-mdpi")
    fun oneGbTablet_screenAndIconsStayWithinMemoryBudget() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val res = context.resources
        val stickerIds = listOf(
            R.drawable.st_anggrek, R.drawable.st_baiturrahman, R.drawable.st_batik, R.drawable.st_bromo,
            R.drawable.st_gadang, R.drawable.st_istiqlal, R.drawable.st_kebunteh, R.drawable.st_kelapa,
            R.drawable.st_kitab, R.drawable.st_klepon, R.drawable.st_kurma, R.drawable.st_lentera,
            R.drawable.st_madu, R.drawable.st_martabak, R.drawable.st_monas, R.drawable.st_pena,
            R.drawable.st_pinisi, R.drawable.st_rajaampat, R.drawable.st_rendang, R.drawable.st_sate,
            R.drawable.st_soto, R.drawable.st_terumbu, R.drawable.st_toba, R.drawable.st_zaitun
        )
        val subjectIds = listOf(
            R.drawable.clay_subj_arab, R.drawable.clay_subj_baina, R.drawable.clay_subj_bindo,
            R.drawable.clay_subj_eng, R.drawable.clay_subj_ipas, R.drawable.clay_subj_jepang,
            R.drawable.clay_subj_math, R.drawable.clay_subj_mengaji, R.drawable.clay_subj_pai,
            R.drawable.clay_subj_pancasila, R.drawable.clay_subj_seni
        )

        var totalBytes = 0L
        val bg = res.decodeScreenPicture(
            R.drawable.batik_bg_land,
            isPortrait = false,
            config = Bitmap.Config.RGB_565,
            lowRam = true
        )!!
        totalBytes += bg.allocationByteCount

        for (id in stickerIds) {
            totalBytes += res.decodePicture(id, 64, 64, lowRam = true)!!.allocationByteCount
        }
        totalBytes += res.decodePicture(R.drawable.st_pinisi, 128, 128, lowRam = true)!!.allocationByteCount

        for (id in subjectIds) {
            totalBytes += res.decodePicture(id, 64, 64, lowRam = true)!!.allocationByteCount
        }

        val limitBytes = 8L * 1024 * 1024
        assertTrue(
            "Expected decoded screen + stickers + subject icons < 8 MB on low-RAM tablet, got ${totalBytes / 1024} KB",
            totalBytes < limitBytes
        )
    }

    @Test
    fun everyRasterPictureInAppCode_goesThroughPictureLoader() {
        val candidates = listOf(File("src/main/java"), File("app/src/main/java"))
        val srcRoot = candidates.firstOrNull { it.isDirectory }
            ?: error("Could not find app/src/main/java from ${File(".").absolutePath}")

        val imageResourceViolations = mutableListOf<String>()
        val painterResourceViolations = mutableListOf<String>()
        val bitmapFactoryViolations = mutableListOf<String>()

        val allowedPainterResource = setOf("Picture.kt", "PlayTicket.kt")
        val allowedBitmapFactory = setOf("Picture.kt", "HahoKidFigure.kt", "RanselModifiers.kt")

        srcRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            if (text.contains("imageResource(")) {
                imageResourceViolations += file.path
            }
            if (text.contains("painterResource(") && file.name !in allowedPainterResource) {
                painterResourceViolations += file.path
            }
            if (text.contains("BitmapFactory.decode") && file.name !in allowedBitmapFactory) {
                bitmapFactoryViolations += file.path
            }
        }

        assertTrue("Unexpected imageResource() calls: $imageResourceViolations", imageResourceViolations.isEmpty())
        assertTrue("Unexpected painterResource() calls: $painterResourceViolations", painterResourceViolations.isEmpty())
        assertTrue("Unexpected BitmapFactory.decode calls: $bitmapFactoryViolations", bitmapFactoryViolations.isEmpty())
    }
}
