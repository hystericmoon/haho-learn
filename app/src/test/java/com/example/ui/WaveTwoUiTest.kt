package com.example.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.example.data.ScrapbookPlacement
import com.example.data.TracingCategory
import com.example.ui.screens.CoPlayScreen
import com.example.ui.screens.ScrapbookScreen
import com.example.ui.screens.SpeakingPracticeScreen
import com.example.ui.screens.TracingScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class WaveTwoUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    @Test
    fun tracingScreenSwitchesToHijaiyahAndAdvances() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        TracingScreen(
                            initialCategory = TracingCategory.LETTERS,
                            onExit = {},
                            onSpeakCharacter = {},
                            onTraceCompleted = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("tracing_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("tracing_cat_hijaiyah").performClick()
            idle()
            composeRule.onNodeWithText("Alif").assertIsDisplayed()
            composeRule.onNodeWithTag("tracing_next_btn").performClick()
            idle()
            composeRule.onNodeWithText("Ba").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }

    @Test
    fun speakingScreenRendersControlsAndAdvancesPhrase() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        SpeakingPracticeScreen(
                            kelas = 2,
                            arabicEnabled = true,
                            bainaYadaikEnabled = false,
                            onExit = {},
                            onSpeakModel = {},
                            onCompletedTrack = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("speaking_practice_screen").assertIsDisplayed()
            if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                composeRule.onNodeWithTag("speaking_listen_btn").assertIsDisplayed()
            }
            composeRule.onNodeWithTag("speaking_record_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("speaking_next_btn").performClick()
            idle()
            composeRule.onNodeWithText("Kalimat 2/5").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }

    @Test
    fun scrapbookAndCoPlayScreensRenderCleanly() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        ScrapbookScreen(
                            totalStars = 12,
                            selectedSceneId = "kebun",
                            placements = listOf(ScrapbookPlacement("perahu_origami", 0.5f, 0.5f)),
                            onSelectScene = {},
                            onUpdatePlacements = {},
                            onExit = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("scrapbook_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("scrapbook_canvas").assertIsDisplayed()

            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        CoPlayScreen(
                            childName = "Zaid",
                            onSpeakText = {},
                            onExit = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("coplay_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("coplay_next_btn").performClick()
            idle()
            composeRule.onNodeWithTag("coplay_screen").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }
}
