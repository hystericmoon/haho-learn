package com.example.games.kelereng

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
class KelerengUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun save(view: View, name: String) {
        val outDir = System.getenv("KLR_SCREENSHOT_DIR") ?: return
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
    fun phonePortraitStartAndPlayRenderAndTicketWaitsForFirstShot() {
        var started = false
        withHost(
            qualifiers = "w360dp-h780dp-xhdpi",
            content = {
                KelerengGame(
                    save = KelerengSave(),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true,
                    onRoundStarted = { started = true }
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Kelereng").assertIsDisplayed()
            composeRule.onNodeWithText("Klasik (7)").assertIsDisplayed()
            composeRule.onNodeWithText("Main").assertIsDisplayed()
            render(scenario, "klr_start_phone_port")

            composeRule.onNodeWithText("Main").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            composeRule.onNodeWithText("Giliranmu").assertIsDisplayed()
            composeRule.onNodeWithText("Sentil").assertIsDisplayed()
            render(scenario, "klr_play_phone_port")
            assertFalse(started)

            // Accessible aim + flick button shoots and spends ticket on first valid shot
            composeRule.onNodeWithText("Sentil").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            assertTrue(started)
        }
    }

    @Test
    fun phoneLandscapePlayRendersCleanly() {
        val g = KelerengEngine.createGame(KelerengBoardSize.KLASIK, seed = 15L)
        withHost(
            qualifiers = "w780dp-h360dp-xhdpi",
            content = {
                KelerengGame(
                    save = KelerengSave(activeGame = g),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Giliranmu").assertIsDisplayed()
            composeRule.onNodeWithText("Sentil").assertIsDisplayed()
            render(scenario, "klr_play_phone_land")
        }
    }

    @Test
    fun tabletLandscapePlayRendersCleanly() {
        val g = KelerengEngine.createGame(KelerengBoardSize.KLASIK, seed = 15L)
        withHost(
            qualifiers = "w1024dp-h768dp-mdpi",
            content = {
                KelerengGame(
                    save = KelerengSave(
                        unlockedSets = setOf(
                            KelerengMarbleSet.KACA_BELIMBING.id,
                            KelerengMarbleSet.HUTAN_SURYA.id
                        ),
                        activeGame = g
                    ),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Giliranmu").assertIsDisplayed()
            composeRule.onNodeWithText("Pas").assertIsDisplayed()
            render(scenario, "klr_play_tablet_land")
        }
    }

    @Test
    fun collectionAndGateCopyRenderAtLargeFont() {
        withHost(
            qualifiers = "w360dp-h780dp-xhdpi",
            fontScale = 1.3f,
            content = {
                KelerengGame(
                    save = KelerengSave(
                        unlockedSets = setOf(
                            KelerengMarbleSet.KACA_BELIMBING.id,
                            KelerengMarbleSet.HUTAN_SURYA.id
                        )
                    ),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true,
                    canStartRound = false,
                    dailyLimitReached = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Besok kamu bisa main lagi, ya.").assertIsDisplayed()
            composeRule.onNodeWithText("Koleksi Kelereng").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            composeRule.onNodeWithText("Kaca Belimbing").assertIsDisplayed()
            composeRule.onNodeWithText("Hutan & Surya").assertIsDisplayed()
            render(scenario, "klr_collection_phone_port")
        }
    }

    private fun verifyHelpAndSettings(qualifiers: String, suffix: String) {
        val g = KelerengEngine.createGame(KelerengBoardSize.KLASIK, seed = 15L)
        withHost(
            qualifiers = qualifiers,
            content = {
                KelerengGame(
                    save = KelerengSave(activeGame = g),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true
                )
            }
        ) {
            composeRule.onNodeWithTag("mini_game_help_btn").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            composeRule.onNodeWithText("Cara Main Kelereng").assertIsDisplayed()
            composeRule.onNodeWithText("Mengerti").assertIsDisplayed()
            ShadowDialog.getLatestDialog()?.window?.decorView?.let { save(it, "klr_help_$suffix") }
            composeRule.onNodeWithText("Mengerti").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()

            composeRule.onNodeWithTag("mini_game_settings_btn").performClick()
            composeRule.mainClock.advanceTimeBy(200)
            idle()
            ShadowDialog.getLatestDialog()?.window?.decorView?.let { save(it, "klr_settings_$suffix") }
            composeRule.onNodeWithText("Pengaturan Kelereng").assertIsDisplayed()
            composeRule.onNodeWithText("Efek Suara").assertIsDisplayed()
            composeRule.onNodeWithText("Tutup").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
        }
    }

    @Test
    fun helpAndSettingsDialogsOpenOnPhone() {
        verifyHelpAndSettings("w360dp-h780dp-xhdpi", "phone")
    }

    @Test
    fun helpAndSettingsDialogsOpenOnTablet() {
        verifyHelpAndSettings("w1024dp-h768dp-mdpi", "tablet")
    }
}
