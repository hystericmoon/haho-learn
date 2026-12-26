package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.screens.ScreenTimeRestOverlay
import com.example.ui.screens.StoryCornerScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
class NewFeaturesUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun miniGameSettingsDialogRequiresConfirmationBeforeReset() {
        var resetCalled = false
        composeRule.setContent {
            HahoLearnTheme {
                MiniGameSettingsDialog(
                    title = "Congklak",
                    soundEnabled = true,
                    onToggleSound = {},
                    onOpenHelp = {},
                    onExit = {},
                    onDismiss = {},
                    onResetGame = { resetCalled = true }
                )
            }
        }

        composeRule.onNodeWithTag("mini_game_reset_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Mulai Ulang Congklak?").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_game_reset_confirm_btn").performClick()
        assertTrue(resetCalled)
    }

    @Test
    fun screenTimeRestOverlayDisplaysCalmMessageAndParentButton() {
        composeRule.setContent {
            HahoLearnTheme {
                ScreenTimeRestOverlay(
                    usedMinutes = 30,
                    onOpenParentArea = {}
                )
            }
        }

        composeRule.onNodeWithText("Waktunya Istirahat").assertIsDisplayed()
        composeRule.onNodeWithTag("rest_overlay_parent_btn").assertIsDisplayed()
    }

    @Test
    fun storyCornerOpensStoryAndAdvancesPages() {
        composeRule.setContent {
            HahoLearnTheme {
                StoryCornerScreen(
                    readStoryIds = emptySet(),
                    onExit = {},
                    onSpeakText = {},
                    onStopSpeech = {},
                    onStoryCompleted = {}
                )
            }
        }

        composeRule.onNodeWithTag("story_corner_library").assertIsDisplayed()
        composeRule.onNodeWithTag("story_card_sirah_al_amin").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("story_corner_reader").assertIsDisplayed()
        composeRule.onNodeWithTag("story_scene_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("story_next_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Halaman 2 dari 8").assertIsDisplayed()
    }
}
