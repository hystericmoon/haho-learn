package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.ui.screens.StorySceneCard
import com.example.ui.theme.HahoLearnTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The moving layer of every story scene draws at several moments of its loop.
 * Set HAHO_STORY_SHOTS to a folder to also get pictures.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StorySceneUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun everySceneDrawsThroughItsLoop() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        composeRule.mainClock.autoAdvance = false
        listOf("desert_night", "oasis_well", "lantern_study", "olive_garden", "madinah_courtyard", "warm_home").forEach { theme ->
            ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
                scenario.onActivity {
                    it.setContent { HahoLearnTheme { StorySceneCard(theme, Modifier.width(480.dp)) } }
                }
                for (moment in 0 until 3) {
                    composeRule.mainClock.advanceTimeBy(4300)
                    shadowOf(Looper.getMainLooper()).idle()
                    composeRule.onNodeWithTag("story_scene_canvas").assertIsDisplayed()
                    shot(scenario, "$theme-$moment")
                }
            }
        }
    }

    private fun shot(scenario: ActivityScenario<ComponentActivity>, name: String) {
        scenario.onActivity { activity ->
            val view = activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val out = System.getenv("HAHO_STORY_SHOTS") ?: return@onActivity
            val scene = Bitmap.createBitmap(bitmap, 0, 0, minOf(960, bitmap.width), minOf(560, bitmap.height))
            File(out).mkdirs()
            File(out, "$name.png").outputStream().use { scene.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
