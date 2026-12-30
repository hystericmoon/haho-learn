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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.ui.components.HahoKid
import com.example.ui.components.HahoKidShip
import com.example.ui.components.kidFigure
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
import com.example.ui.components.drawKid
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

    private fun render(scene: KidScene, stage: KidStage, width: Int, height: Int): Bitmap {
        val image = ImageBitmap(width, height)
        val canvas = androidx.compose.ui.graphics.Canvas(image)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(width.toFloat(), height.toFloat())) {
            drawRect(kidStageColor(stage))
            drawKid(scene)
        }
        return image.asAndroidBitmap()
    }

    @Test
    fun everyPartDrawsAtAnySize() {
        for ((name, look) in looks()) {
            for (crop in KidCrop.entries) {
                render(kidScene(look, crop), look.stage, 40, 60)
                render(kidScene(look, crop), look.stage, 1, 1)
            }
            // A fixed frame, the same one the source drawing is compared in.
            val frame = KidScene(kidScene(look, KidCrop.FULL).ops, Rect(-210f, -545f, 210f, 25f))
            val bmp = render(frame, look.stage, 630, 855)
            assertNotEquals(kidStageColor(look.stage).hashCode(), bmp.getPixel(315, 640))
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
            val bmp = render(KidScene(kidFigure(look), frame), look.stage, 520, 660)
            val ground = bmp.getPixel(0, 0)
            for (y in 0 until 660) for (x in 0 until 520) {
                val inside = x + frame.left in box.left..box.right && y + frame.top in box.top..box.bottom
                if (!inside) assertEquals("${pose.id} ${item.id} at $x,$y", ground, bmp.getPixel(x, y))
            }
        }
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
