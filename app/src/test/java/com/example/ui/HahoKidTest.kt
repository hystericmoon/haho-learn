package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.ui.components.HahoKid
import com.example.ui.components.HahoKidShip
import com.example.ui.components.KidPieces
import com.example.ui.components.kidParts
import com.example.ui.components.kidFullBox
import com.example.ui.components.HahoKidLook
import com.example.ui.components.KidCrop
import com.example.ui.components.KidItem
import com.example.ui.components.KidOutfit
import com.example.ui.components.KidPose
import com.example.ui.components.KidScarfColor
import com.example.ui.components.KidScarfPattern
import com.example.ui.components.KidScene
import com.example.ui.components.KidStage
import com.example.ui.components.kidScene
import com.example.ui.components.kidStageColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class HahoKidTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val shots: File? = System.getenv("HAHO_KID_SHOTS")?.let { File(it).apply { mkdirs() } }

    private fun save(bmp: Bitmap, name: String) {
        val dir = shots ?: return
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun lookSurvivesEncodeAndDecode() {
        val random = Random(7)
        var look = HahoKidLook()
        repeat(100) {
            look = HahoKidLook.shuffled(look, random)
            assertEquals(look, HahoKidLook.decode(look.encode()))
        }
        val sad = HahoKidLook(pose = KidPose.SAD, stage = KidStage.NIGHT)
        assertEquals(sad, HahoKidLook.decode(sad.encode()))
    }

    @Test
    fun unknownIdsFallBackToDefaults() {
        assertEquals(HahoKidLook(), HahoKidLook.decode(null))
        assertEquals(HahoKidLook(), HahoKidLook.decode("x,y,z"))
        assertEquals(HahoKidLook(outfit = KidOutfit.BATIK), HahoKidLook.decode("batik,??,??"))
    }

    @Test
    fun holdingShowsTheItem() {
        val fromEmpty = HahoKidLook(pose = KidPose.MARCH).holding(KidItem.FLAG)
        assertEquals(KidItem.FLAG, fromEmpty.item)
        assertEquals(KidPose.RAISE, fromEmpty.pose)
        assertEquals(KidPose.PROUD, HahoKidLook(pose = KidPose.PROUD).holding(KidItem.FLAG).pose)
    }

    @Test
    fun shuffleStaysCheerfulAndAlwaysChanges() {
        val random = Random(11)
        var look = HahoKidLook(pose = KidPose.SAD)
        repeat(500) {
            val next = HahoKidLook.shuffled(look, random)
            assertNotEquals(look, next)
            assertTrue(next.pose != KidPose.SAD && next.pose != KidPose.ANGRY)
            look = next
        }
    }

    private fun looks(): List<Pair<String, HahoKidLook>> {
        val base = HahoKidLook()
        return KidPose.entries.map { "pose_${it.id}" to base.copy(pose = it) } +
            KidOutfit.entries.map {
                val march = it == KidOutfit.SKY || it == KidOutfit.BATIK || it == KidOutfit.REEF
                "outfit_${it.id}" to base.copy(outfit = it, pose = if (march) KidPose.MARCH else KidPose.RAISE)
            } +
            KidScarfPattern.entries.map { "pat_${it.id}" to base.copy(scarfPattern = it) } +
            KidScarfPattern.entries.map {
                "march_${it.id}" to base.copy(outfit = KidOutfit.GARDEN, scarfPattern = it, pose = KidPose.MARCH)
            } +
            KidItem.entries.map { "item_${it.id}" to base.copy(item = it) } +
            KidScarfColor.entries.filter { it != KidScarfColor.MATCH }.map {
                "color_${it.id}" to base.copy(scarfColor = it, pose = KidPose.REST)
            } +
            listOf(KidPose.HAPPY, KidPose.ANGRY).map {
                "batik_${it.id}" to base.copy(outfit = KidOutfit.BATIK, pose = it)
            }
    }

    private val context get() = RuntimeEnvironment.getApplication()

    /** The scene in the middle of a [width] by [height] picture on its stage colour. */
    private fun render(scene: KidScene, stage: KidStage, width: Int, height: Int): Bitmap {
        val fit = minOf(width / scene.box.width, height / scene.box.height)
        val kid = KidPieces.paint(context, scene.parts, scene.box, fit)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.eraseColor(kidStageColor(stage).toArgb())
        Canvas(out).drawBitmap(kid, (width - kid.width) / 2f, (height - kid.height) / 2f, null)
        return out
    }

    @Test
    fun everyPartDrawsAtAnySize() {
        for ((name, look) in looks()) {
            for (crop in KidCrop.entries) {
                render(kidScene(look, crop), look.stage, 40, 60)
                render(kidScene(look, crop), look.stage, 1, 1)
            }
            // A fixed frame, so the pictures can be compared.
            val frame = KidScene(kidScene(look, KidCrop.FULL).parts, Rect(-210f, -545f, 210f, 25f))
            val bmp = render(frame, look.stage, 630, 855)
            assertNotEquals(kidStageColor(look.stage).toArgb(), bmp.getPixel(315, 640))
            save(bmp, name)
        }
        val crops = listOf(
            HahoKidLook(),
            HahoKidLook(outfit = KidOutfit.BATIK, item = KidItem.FLAG, pose = KidPose.SAD, stage = KidStage.NIGHT)
        )
        crops.forEachIndexed { i, look ->
            for (crop in KidCrop.entries) {
                save(render(kidScene(look, crop), look.stage, 480, 480), "crop_${i}_${crop.name.lowercase()}")
            }
        }
        for (stage in listOf(KidStage.BLUE, KidStage.PURPLE)) {
            val look = HahoKidLook(pose = KidPose.WOW, stage = stage)
            save(render(kidScene(look, KidCrop.FULL), stage, 400, 540), "stage_${stage.id}")
        }
    }

    @Test
    fun fullCropCutsNothingOffInAnyPose() {
        for (pose in KidPose.entries) for (item in KidItem.entries) {
            val look = HahoKidLook(pose = pose, item = item)
            val box = kidFullBox(pose)
            val frame = Rect(-260f, -600f, 260f, 60f)
            val bmp = KidPieces.paint(context, kidParts(look), frame, 1f)
            val pixels = IntArray(520 * 660)
            bmp.getPixels(pixels, 0, 520, 0, 0, 520, 660)
            for (y in 0 until 660) for (x in 0 until 520) {
                val inside = x + frame.left in box.left..box.right && y + frame.top in box.top..box.bottom
                // Half a pixel of soft edge is fine.
                if (!inside) assertTrue("${pose.id} ${item.id} at $x,$y", pixels[y * 520 + x] ushr 24 < 40)
            }
        }
    }

    @Test
    fun everyPieceAndColourIsInTheApp() {
        // Every combination a child can choose, so no choice can ever crash the home screen.
        val looks = KidOutfit.entries.flatMap { outfit ->
            KidPose.entries.flatMap { pose ->
                KidScarfPattern.entries.map { HahoKidLook(outfit = outfit, pose = pose, scarfPattern = it) }
            }
        } + KidScarfColor.entries.map { HahoKidLook(scarfColor = it, scarfPattern = KidScarfPattern.ZIGZAG) } +
            KidItem.entries.map { HahoKidLook(item = it) } +
            KidStage.entries.map { HahoKidLook(stage = it, pose = KidPose.WOW) }
        for (look in looks) KidPieces.paint(context, kidParts(look), kidFullBox(look.pose), 0.1f)
    }

    @Test
    fun composableDrawsEveryPoseAndCrop() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-mdpi")
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    Column(Modifier.background(kidStageColor(KidStage.SAND))) {
                        Row {
                            KidPose.entries.forEach {
                                HahoKid(HahoKidLook(pose = it), Modifier.size(110.dp, 160.dp), contentDesc = it.label)
                            }
                        }
                        Row {
                            KidCrop.entries.forEach {
                                HahoKid(HahoKidLook(outfit = KidOutfit.BATIK), Modifier.size(200.dp), crop = it)
                            }
                            HahoKid(HahoKidLook(), Modifier.size(0.dp))
                        }
                        Row {
                            listOf(KidPose.RAISE, KidPose.MARCH, KidPose.HAPPY, KidPose.SAD).forEach {
                                HahoKidShip(HahoKidLook(pose = it), "Kapal", Modifier.size(242.dp))
                            }
                        }
                    }
                }
            }
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            scenario.onActivity { act ->
                val v = act.window.decorView
                assertTrue(v.width > 0 && v.height > 0)
                val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
                v.draw(Canvas(bmp))
                save(bmp, "composable")
            }
        } finally {
            scenario.close()
        }
    }
}
