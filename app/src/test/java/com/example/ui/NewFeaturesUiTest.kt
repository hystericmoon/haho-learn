package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import com.example.data.model.CreateLesson
import com.example.data.StoryCatalog
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.CreateReflectUiState
import com.example.ui.screens.CreateReflectScreen
import com.example.ui.screens.ScreenTimeRestOverlay
import com.example.ui.screens.StoryCornerScreen
import com.example.ui.screens.TracingScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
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
        val spoken = mutableListOf<String>()
        val callbacks = mutableListOf<(Boolean) -> Unit>()
        composeRule.setContent {
            HahoLearnTheme {
                StoryCornerScreen(
                    readStoryIds = emptySet(),
                    onExit = {},
                    onSpeakText = { spoken.add(it) },
                    onSpeakTextWithCallback = { text, done ->
                        spoken.add(text)
                        callbacks.add(done)
                    },
                    onStopSpeech = {},
                    onStoryCompleted = {}
                )
            }
        }

        composeRule.onNodeWithTag("story_corner_library").assertIsDisplayed()
        composeRule.onNodeWithTag("story_card_sirah_al_amin").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("story_corner_reader").assertIsDisplayed()
        composeRule.onNodeWithTag("story_scene_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("story_autoplay_btn").assertIsDisplayed()

        // Pressing Lanjut advances AND autoplays page 2 audio
        composeRule.onNodeWithTag("story_next_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Halaman 2 dari 8").assertIsDisplayed()
        composeRule.waitForIdle()
        assertEquals(1, spoken.size)

        // Turning on Putar Otomatis reads and advances automatically when audio completes
        composeRule.onNodeWithTag("story_autoplay_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(2, spoken.size)
        callbacks.last().invoke(true)
        composeRule.mainClock.advanceTimeBy(800L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Halaman 3 dari 8").assertIsDisplayed()
    }

    @Test
    fun storyCatalogSplitsMostPagesIntoTwoParagraphsWithoutChangingSpokenText() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val stories = StoryCatalog.loadStories(context)
        assertTrue(stories.isNotEmpty())
        var twoParaCount = 0
        var totalPages = 0
        for (story in stories) {
            for (page in story.pages) {
                totalPages++
                val paras = StoryCatalog.paragraphsFor(page.text)
                assertTrue("${story.id}: expected 1 or 2 paragraphs", paras.size in 1..2)
                if (paras.size == 2) twoParaCount++
                assertEquals(
                    "${story.id}: spokenText must stay identical",
                    StoryCatalog.spokenText(page.text),
                    StoryCatalog.spokenText(paras.joinToString(" "))
                )
            }
        }
        assertTrue("Expected at least 95% of pages split into 2 paragraphs, got $twoParaCount/$totalPages", twoParaCount * 20 >= totalPages * 19)
    }

    @Test
    fun singleTapRegistersDotInCreateReflectAndTracing() {
        var addedStrokePoints = 0
        val lesson = CreateLesson(
            id = "test_lesson",
            cpRef = "seni-test",
            title = "Gambar Bebas",
            prompt = "Buat titik dengan sekali ketuk",
            audioText = "Buat titik dengan sekali ketuk",
            steps = listOf("Ketuk kanvas"),
            guideType = "none",
            reflectionPrompts = listOf("Apa yang kamu gambar?"),
            reflectionTags = listOf("Senang")
        )
        composeRule.setContent {
            HahoLearnTheme {
                CreateReflectScreen(
                    state = CreateReflectUiState(lesson = lesson),
                    onExit = {},
                    onSpeakPrompt = {},
                    onAddStroke = { addedStrokePoints = it.points.size },
                    onUndoStroke = {},
                    onClearCanvas = {},
                    onGoToReflect = {},
                    onBackToCanvas = {},
                    onSelectReflectionTag = {},
                    onUpdateReflectionNote = {},
                    onSaveToPortfolio = {}
                )
            }
        }

        composeRule.onNodeWithTag("seni_drawing_canvas").performTouchInput { click(center) }
        composeRule.waitForIdle()
        assertEquals(1, addedStrokePoints)
    }

    @Test
    fun singleTapRegistersDotInTracingScreen() {
        composeRule.setContent {
            HahoLearnTheme {
                TracingScreen(
                    onExit = {},
                    onSpeakCharacter = {},
                    onTraceCompleted = {}
                )
            }
        }

        composeRule.onNodeWithTag("tracing_canvas").performTouchInput { click(center) }
        composeRule.waitForIdle()
        // Once a dot stroke is recorded, the primary button flips to "Selesai & Lanjut"
        composeRule.onNodeWithText("Selesai & Lanjut").assertIsDisplayed().assertIsEnabled()
    }
}
