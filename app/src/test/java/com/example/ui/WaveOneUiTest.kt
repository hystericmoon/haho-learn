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
import com.example.data.FlashcardDeckCatalog
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.ui.components.LearnFirstIntroView
import com.example.ui.components.MathScratchpadOverlay
import com.example.ui.screens.FlashcardScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertTrue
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
class WaveOneUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    @Test
    fun learnFirstIntroDisplaysVisualAndStartsPractice() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val topic = CurriculumTopic(
            id = "mat-A-bil-03",
            title = "Mengenal Setengah & Seperempat",
            kelas = 2,
            order = 1,
            skills = listOf(CurriculumSkill("s1", "Pecahan", "drill")),
            itemsFile = "items/mat-A-bil-03.json"
        )
        val cards = StudyCardCatalog.cardsForTopic(SubjectKey.MATEMATIKA, topic, "Bilangan")
        var started = false

        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        LearnFirstIntroView(
                            topicTitle = topic.title,
                            cards = cards,
                            onSpeakCard = {},
                            onStartPractice = { started = true },
                            onExit = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("learn_first_view").assertIsDisplayed()
            composeRule.onNodeWithTag("learn_first_next").performClick()
            idle()
            composeRule.onNodeWithTag("learn_first_start").performClick()
            idle()
            assertTrue("Expected Learn First start button to enter practice", started)
        } finally {
            scenario.close()
        }
    }

    @Test
    fun flashcardScreenFlipsAndMarksMastered() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val decks = FlashcardDeckCatalog.decksFor(kelas = 3, arabicEnabled = false, bainaYadaikEnabled = false)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        FlashcardScreen(
                            decks = decks,
                            onExit = {},
                            onSpeakCard = {},
                            onDeckMastered = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("flashcard_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("flashcard_flip_btn").performClick()
            idle()
            composeRule.onNodeWithTag("flashcard_mastered_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("flashcard_mastered_btn").performClick()
            idle()
            composeRule.onNodeWithText("1/${decks.first().cards.size} hafal").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }

    @Test
    fun scratchpadOverlayOpensAndCloses() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        var closed = false
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        MathScratchpadOverlay(
                            questionPreview = "348 + 275 = ...",
                            onClose = { closed = true }
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("math_scratchpad_overlay").assertIsDisplayed()
            composeRule.onNodeWithTag("scratchpad_close").performClick()
            idle()
            assertTrue("Expected scratchpad close button to dismiss overlay", closed)
        } finally {
            scenario.close()
        }
    }
}
