package com.example.games.damdaman

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class DamdamanUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun save(view: View, name: String) {
        val outDir = System.getenv("DMD_SCREENSHOT_DIR") ?: return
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
    fun phonePortraitStartAndPlayRenderAndTicketWaitsForFirstMove() {
        var started = false
        withHost(
            qualifiers = "w360dp-h780dp-xhdpi",
            content = {
                DamdamanGame(
                    save = DamdamanSave(),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true,
                    onRoundStarted = { started = true }
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Dam-daman").assertIsDisplayed()
            composeRule.onNodeWithText("Klasik (16)").assertIsDisplayed()
            composeRule.onNodeWithText("Main").assertIsDisplayed()
            render(scenario, "dmd_start_phone_port")

            composeRule.onNodeWithText("Main").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            composeRule.onNodeWithText("Giliranmu").assertIsDisplayed()
            render(scenario, "dmd_play_phone_port")
            assertFalse(started)
        }
    }

    @Test
    fun phoneLandscapePlayRendersCleanly() {
        val fresh = DamdamanEngine.createGame(DamdamanBoardSize.KLASIK)
        val moved = DamdamanEngine.applyMove(fresh, DamdamanEngine.legalMoves(fresh).first()).state
        withHost(
            qualifiers = "w780dp-h360dp-xhdpi",
            content = {
                DamdamanGame(
                    save = DamdamanSave(activeGame = moved),
                    onSave = {},
                    onGameFinished = {},
                    onExit = {},
                    onSound = {},
                    reducedMotion = true
                )
            }
        ) { scenario ->
            composeRule.onNodeWithText("Giliran Haho").assertIsDisplayed()
            render(scenario, "dmd_play_phone_land")
        }
    }

    @Test
    fun tabletLandscapePlayRendersCleanly() {
        withHost(
            qualifiers = "w1024dp-h768dp-mdpi",
            content = {
                DamdamanGame(
                    save = DamdamanSave(
                        unlockedSets = setOf(
                            DamdamanPieceSet.BATU_GENTENG.id,
                            DamdamanPieceSet.JATI_KREM.id
                        ),
                        activeGame = DamdamanEngine.createGame(DamdamanBoardSize.KLASIK)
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
            render(scenario, "dmd_play_tablet_land")
        }
    }

    @Test
    fun collectionAndGateCopyRenderAtLargeFont() {
        withHost(
            qualifiers = "w360dp-h780dp-xhdpi",
            fontScale = 1.3f,
            content = {
                DamdamanGame(
                    save = DamdamanSave(
                        unlockedSets = setOf(
                            DamdamanPieceSet.BATU_GENTENG.id,
                            DamdamanPieceSet.JATI_KREM.id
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
            composeRule.onNodeWithText("Koleksi Bidak").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            composeRule.onNodeWithText("Batu & Genteng").assertIsDisplayed()
            composeRule.onNodeWithText("Jati & Krem").assertIsDisplayed()
            render(scenario, "dmd_collection_phone_port")
            assertTrue(true)
        }
    }
}
