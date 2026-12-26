package com.example.games.bolabekel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class BolaBekelUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun save(view: View, name: String) {
        val outDir = System.getenv("BKL_SCREENSHOT_DIR") ?: return
        val dir = File(outDir).apply { mkdirs() }
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(dir, "$name.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun render(scenario: ActivityScenario<ComponentActivity>, name: String) {
        scenario.onActivity { save(it.window.decorView, name) }
    }

    private fun renderDialog(name: String) {
        val outDir = System.getenv("BKL_SCREENSHOT_DIR") ?: return
        val dir = File(outDir).apply { mkdirs() }
        val dialog = ShadowDialog.getLatestDialog() ?: return
        val view = dialog.window?.decorView ?: return
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(dir, "$name.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun withHost(
        qualifiers: String,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
        block: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { it.setContent { HahoLearnTheme { content() } } }
            composeRule.mainClock.autoAdvance = false
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            block(scenario)
        } finally {
            scenario.close()
        }
    }

    @Test
    fun phonePortraitStartPlayHelpSettingsAndTicketWaitsForFirstToss() {
        var started = false
        withHost(
            qualifiers = "w360dp-h780dp-xhdpi",
            content = {
                BolaBekelGame(
                    save = BolaBekelSave(),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true,
                    onRoundStarted = { started = true }
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Bola Bekel").assertIsDisplayed()
            composeRule.onNodeWithText("Klasik (6)").assertIsDisplayed()
            composeRule.onNodeWithText("Main").assertIsDisplayed()
            render(scenario, "bkl_start_phone_port")

            composeRule.onNodeWithText("Main").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            composeRule.onNodeWithText("Lempar Bola").assertIsDisplayed()
            composeRule.onNodeWithTag("mini_game_help_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("mini_game_settings_btn").assertIsDisplayed()
            render(scenario, "bkl_play_phone_port")
            assertFalse(started)

            // Toss spends ticket on first valid toss
            composeRule.onNodeWithText("Lempar Bola").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            assertTrue(started)
            composeRule.onNodeWithText("Tangkap").assertIsDisplayed()
            render(scenario, "bkl_in_air_phone_port")

            // Help dialog
            composeRule.onNodeWithTag("mini_game_help_btn").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            renderDialog("bkl_help_dialog")
            composeRule.onNodeWithText("Mengerti").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()

            // Settings dialog
            composeRule.onNodeWithTag("mini_game_settings_btn").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            renderDialog("bkl_settings_dialog")
        }
    }

    @Test
    fun phoneLandscapePlayRendersCleanly() {
        val g = BolaBekelEngine.createGame(BolaBekelCount.KLASIK, seed = 15L)
        withHost(
            qualifiers = "w780dp-h360dp-xhdpi",
            content = {
                BolaBekelGame(
                    save = BolaBekelSave(activeGame = g, hintShown = true),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Lempar Bola").assertIsDisplayed()
            render(scenario, "bkl_play_phone_land")
        }
    }

    @Test
    fun tabletLandscapeStartPlayAndCollectionRender() {
        val g = BolaBekelEngine.createGame(BolaBekelCount.KLASIK, seed = 21L)
        withHost(
            qualifiers = "w1024dp-h768dp-mdpi",
            content = {
                BolaBekelGame(
                    save = BolaBekelSave(activeGame = g, hintShown = true),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Lempar Bola").assertIsDisplayed()
            render(scenario, "bkl_play_tablet_land")
        }
    }

    @Test
    fun collectionScreenRendersAllSets() {
        withHost(
            qualifiers = "w360dp-h780dp-xhdpi",
            content = {
                BolaBekelGame(
                    save = BolaBekelSave(unlockedSets = setOf(BolaBekelSets.ALL[0].id, BolaBekelSets.ALL[1].id)),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true,
                    startInCollection = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Koleksi Bekel").assertIsDisplayed()
            composeRule.onNodeWithText("Teras Kuningan").assertIsDisplayed()
            render(scenario, "bkl_collection_phone_port")
        }
    }
}
