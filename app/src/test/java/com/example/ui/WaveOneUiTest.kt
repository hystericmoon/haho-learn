package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.FlashcardDeckCatalog
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.ui.components.LearnFirstDialogCard
import com.example.ui.components.LearnFirstIntroDialog
import com.example.ui.components.MathScratchpadOverlay
import com.example.ui.screens.FlashcardScreen
import com.example.ui.theme.HahoLearnTheme
import java.io.File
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

    private fun maybeSavePreview(scenario: ActivityScenario<ComponentActivity>, filename: String) {
        val outDirPath = System.getenv("LEARN_FIRST_PREVIEW_DIR") ?: return
        val dir = File(outDirPath).apply { mkdirs() }
        var bmp: Bitmap? = null
        scenario.onActivity { act ->
            val v = act.window.decorView
            if (v.width > 0 && v.height > 0) {
                val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
                v.draw(Canvas(b))
                bmp = b
            }
        }
        bmp?.let { b ->
            File(dir, filename).outputStream().use { out ->
                b.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    @Test
    fun learnFirstDialogRendersCleanlyOnPhoneAndTablet() {
        val topic = CurriculumTopic(
            id = "mat-A-bil-03",
            title = "Mengenal Setengah & Seperempat",
            kelas = 2,
            order = 1,
            skills = listOf(CurriculumSkill("s1", "Pecahan", "drill")),
            itemsFile = "items/mat-A-bil-03.json"
        )
        val cards = StudyCardCatalog.cardsForTopic(SubjectKey.MATEMATIKA, topic, "Bilangan")

        listOf(
            Triple("+w360dp-h780dp-port-xxhdpi", 686.dp to false, "phone-learn-first-dialog.png"),
            Triple("+w1024dp-h696dp-land-xhdpi", 612.dp to true, "tablet-learn-first-dialog.png")
        ).forEach { (qualifiers, sizeInfo, filename) ->
            RuntimeEnvironment.setQualifiers(qualifiers)
            val scenario = ActivityScenario.launch(ComponentActivity::class.java)
            try {
                scenario.onActivity { act ->
                    act.setContent {
                        HahoLearnTheme {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.38f))
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LearnFirstDialogCard(
                                    topicTitle = topic.title,
                                    cards = cards,
                                    onSpeakCard = {},
                                    onStartPractice = {},
                                    maxDialogHeight = sizeInfo.first,
                                    isWide = sizeInfo.second
                                )
                            }
                        }
                    }
                }
                idle()
                composeRule.onNodeWithTag("learn_first_view").assertIsDisplayed()
                composeRule.onNodeWithTag("learn_first_start").assertIsDisplayed()
                maybeSavePreview(scenario, filename)
            } finally {
                scenario.close()
            }
        }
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
                        LearnFirstIntroDialog(
                            topicTitle = topic.title,
                            cards = cards,
                            onSpeakCard = {},
                            onStartPractice = { started = true }
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("learn_first_view").assertIsDisplayed()
            // Swipeable carousel shows one concept card per slide (zero vertical scroll).
            composeRule.onNodeWithText(cards.first().title).assertExists()
            // Step through each slide via "Lanjut" until "Mulai Latihan" starts practice.
            repeat(cards.size) {
                composeRule.onNodeWithTag("learn_first_start").performClick()
                idle()
            }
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
