package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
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
import com.example.ui.components.pictureSample
import com.example.ui.components.rememberPicture
import com.example.ui.components.screenPictureSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        // 40 dp is 120 px: 1152 x 864 halves twice (288 x 216), 512 x 512 twice (128 x 128).
        assertEquals(288, PictureCache.of(context).get(R.drawable.ill_home_hero).width)
        assertEquals(128, PictureCache.of(context).get(R.drawable.clay_juz30_puzzle).width)
    }
}
