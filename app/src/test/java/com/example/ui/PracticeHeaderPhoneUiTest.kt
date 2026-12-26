package com.example.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.SubjectKey
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.data.model.PracticeItem
import com.example.data.model.StudyCard
import com.example.ui.screens.PracticeScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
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
class PracticeHeaderPhoneUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun samplePracticeState(): PracticeUiState {
        val topic = CurriculumTopic(
            id = "mat-A-bil-01",
            title = "Membilang & Nilai Tempat",
            kelas = 1,
            order = 1,
            skills = listOf(CurriculumSkill("s1", "Membilang", "drill")),
            itemsFile = "items/mat-A-bil-01.json"
        )
        val items = List(15) { index ->
            PracticeItem(
                id = "mat-item-$index",
                skillId = "s1",
                cpRef = "CP-A-1",
                type = "mcq",
                difficulty = 1,
                prompt = "Berapa jumlah kelereng pada nomor ${index + 1}?",
                audioText = "Berapa jumlah kelereng pada nomor ${index + 1}?",
                options = listOf("10", "12", "14", "16"),
                answer = "12",
                hint = "Hitung puluhan lalu satuan.",
                explanation = "Satu puluhan dan dua satuan sama dengan 12."
            )
        }
        return PracticeUiState(
            subject = SubjectKey.MATEMATIKA,
            fase = "A",
            elementId = "mat-A-bilangan",
            elementName = "Bilangan",
            topic = topic,
            items = items,
            currentIndex = 0,
            studyCards = listOf(
                StudyCard(
                    title = "Nilai Tempat",
                    body = "Puluhan di kiri, satuan di kanan.",
                    example = "12 = 1 puluhan + 2 satuan",
                    audioText = "Puluhan di kiri, satuan di kanan."
                )
            ),
            showLearnFirst = false
        )
    }

    @Test
    fun compactPhoneHeaderPlacesTitleAndProgressBelowActionButtonsWithoutCrushing() {
        RuntimeEnvironment.setQualifiers("+w360dp-h780dp-port-xxhdpi")
        val state = samplePracticeState()
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        PracticeScreen(
                            state = state,
                            onExit = {},
                            onSpeakPrompt = {},
                            onToggleHint = {},
                            onSelectMcq = {},
                            onAppendInput = {},
                            onBackspaceInput = {},
                            onClearInput = {},
                            onToggleOrder = {},
                            onResetOrder = {},
                            onSelectMatchLeft = {},
                            onSelectMatchRight = {},
                            onSubmit = {},
                            onContinue = {},
                            onReplay = {},
                            onDismissLearnFirst = {},
                            onOpenLearnFirst = {},
                            onToggleScratchpad = {},
                            onSpeakStudyCard = {}
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("practice_back_button").assertIsDisplayed()
            if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                composeRule.onNodeWithTag("practice_audio_button").assertIsDisplayed()
            }
            composeRule.onNodeWithTag("practice_learn_first_button").assertIsDisplayed()
            composeRule.onNodeWithTag("practice_scratchpad_button").assertIsDisplayed()
            composeRule.onNodeWithTag("practice_hint_button").assertIsDisplayed()
            composeRule.onNodeWithTag("practice_header_title").assertIsDisplayed()
            composeRule.onNodeWithText("Membilang & Nilai Tempat").assertIsDisplayed()
            composeRule.onNodeWithTag("practice_progress_counter").assertIsDisplayed()
            composeRule.onNodeWithText("1 / 15").assertIsDisplayed()

            val backBounds = composeRule.onNodeWithTag("practice_back_button").getUnclippedBoundsInRoot()
            val hintBounds = composeRule.onNodeWithTag("practice_hint_button").getUnclippedBoundsInRoot()
            val titleBounds = composeRule.onNodeWithTag("practice_header_title").getUnclippedBoundsInRoot()
            val counterBounds = composeRule.onNodeWithTag("practice_progress_counter").getUnclippedBoundsInRoot()

            // Row 2 title and progress counter must sit cleanly BELOW Row 1 buttons.
            assertTrue(
                "Expected title top (${titleBounds.top}) >= back bottom (${backBounds.bottom})",
                titleBounds.top >= backBounds.bottom
            )
            assertTrue(
                "Expected title top (${titleBounds.top}) >= hint bottom (${hintBounds.bottom})",
                titleBounds.top >= hintBounds.bottom
            )
            assertTrue(
                "Expected counter top (${counterBounds.top}) >= title bottom (${titleBounds.bottom})",
                counterBounds.top >= titleBounds.bottom
            )
            // Full-width title on 360dp phone (360 - 2*14 = 332dp) must be wide enough to never crush mid-word.
            val titleWidth = titleBounds.right - titleBounds.left
            assertTrue(
                "Expected full-width title >= 280.dp on 360dp phone, got $titleWidth",
                titleWidth >= 280.dp
            )
        } finally {
            scenario.close()
        }
    }

    @Test
    fun tabletLandscapeHeaderRemainsSingleRow() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val state = samplePracticeState()
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        PracticeScreen(
                            state = state,
                            onExit = {},
                            onSpeakPrompt = {},
                            onToggleHint = {},
                            onSelectMcq = {},
                            onAppendInput = {},
                            onBackspaceInput = {},
                            onClearInput = {},
                            onToggleOrder = {},
                            onResetOrder = {},
                            onSelectMatchLeft = {},
                            onSelectMatchRight = {},
                            onSubmit = {},
                            onContinue = {},
                            onReplay = {},
                            onDismissLearnFirst = {},
                            onOpenLearnFirst = {},
                            onToggleScratchpad = {},
                            onSpeakStudyCard = {}
                        )
                    }
                }
            }
            idle()

            val backBounds = composeRule.onNodeWithTag("practice_back_button").getUnclippedBoundsInRoot()
            val titleBounds = composeRule.onNodeWithTag("practice_header_title").getUnclippedBoundsInRoot()

            assertTrue(
                "Expected tablet title to sit beside back button (left=${titleBounds.left}, backRight=${backBounds.right})",
                titleBounds.left >= backBounds.right
            )
            assertTrue(
                "Expected tablet title on same row as back button (titleTop=${titleBounds.top}, backBottom=${backBounds.bottom})",
                titleBounds.top < backBounds.bottom
            )
        } finally {
            scenario.close()
        }
    }

    @Test
    fun tabletLandscapeLongMcqOptionsAreAllVisibleAndClickable() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h768dp-land-mdpi")
        val options = listOf(
            "Ia meminjam komik dari perpustakaan",
            "Ia membeli komik baru di toko buku",
            "Ia menulis cerita komik bersama Beni",
            "Ia tidak pergi ke perpustakaan kemarin"
        )
        val item = PracticeItem(
            id = "eng-C-08-q18",
            skillId = "eng-C-08-s1",
            cpRef = "046/H/KR/2025:eng-C-membaca",
            type = "mcq",
            difficulty = 3,
            prompt = "Baca dialog: \"Beni: Did you buy a new comic yesterday? Edo: No, I didn't. I borrowed one from the library.\" Apa yang dilakukan Edo kemarin?",
            audioText = "Beni: Did you buy a new comic yesterday? Edo: No, I didn't. I borrowed one from the library.",
            options = options,
            answer = options.first(),
            hint = "Perhatikan kalimat terakhir Edo.",
            explanation = "Edo meminjam satu komik dari perpustakaan."
        )
        val state = samplePracticeState().copy(
            subject = SubjectKey.BINGGRIS,
            fase = "C",
            items = listOf(item),
            currentIndex = 0
        )
        val clicked = mutableListOf<String>()
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        PracticeScreen(
                            state = state,
                            onExit = {},
                            onSpeakPrompt = {},
                            onToggleHint = {},
                            onSelectMcq = { clicked.add(it) },
                            onAppendInput = {},
                            onBackspaceInput = {},
                            onClearInput = {},
                            onToggleOrder = {},
                            onResetOrder = {},
                            onSelectMatchLeft = {},
                            onSelectMatchRight = {},
                            onSubmit = {},
                            onContinue = {},
                            onReplay = {},
                            onDismissLearnFirst = {},
                            onOpenLearnFirst = {},
                            onToggleScratchpad = {},
                            onSpeakStudyCard = {}
                        )
                    }
                }
            }
            idle()

            val checkBounds = composeRule.onNodeWithTag("check_answer_button").getUnclippedBoundsInRoot()
            val optionBounds = (0..3).map { idx ->
                val node = composeRule.onNodeWithTag("mcq_option_$idx")
                node.assertIsDisplayed()
                node.getUnclippedBoundsInRoot()
            }

            val firstHeight = optionBounds[0].bottom - optionBounds[0].top
            assertTrue("Expected option A height < 200.dp, got $firstHeight", firstHeight < 200.dp)
            for (i in 0 until 3) {
                assertTrue(
                    "Expected option $i bottom (${optionBounds[i].bottom}) <= option ${i + 1} top (${optionBounds[i + 1].top})",
                    optionBounds[i].bottom <= optionBounds[i + 1].top
                )
            }
            optionBounds.forEachIndexed { idx, bounds ->
                assertTrue(
                    "Expected option $idx bottom (${bounds.bottom}) <= check button top (${checkBounds.top})",
                    bounds.bottom <= checkBounds.top
                )
            }

            for (idx in 1..3) {
                composeRule.onNodeWithTag("mcq_option_$idx").performClick()
                idle()
            }
            assertEquals(listOf(options[1], options[2], options[3]), clicked)
        } finally {
            scenario.close()
        }
    }

    @Test
    fun tabletLandscapeShortMcqGridIsAllVisibleAndClickable() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h768dp-land-mdpi")
        val state = samplePracticeState()
        val clicked = mutableListOf<String>()
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        PracticeScreen(
                            state = state,
                            onExit = {},
                            onSpeakPrompt = {},
                            onToggleHint = {},
                            onSelectMcq = { clicked.add(it) },
                            onAppendInput = {},
                            onBackspaceInput = {},
                            onClearInput = {},
                            onToggleOrder = {},
                            onResetOrder = {},
                            onSelectMatchLeft = {},
                            onSelectMatchRight = {},
                            onSubmit = {},
                            onContinue = {},
                            onReplay = {},
                            onDismissLearnFirst = {},
                            onOpenLearnFirst = {},
                            onToggleScratchpad = {},
                            onSpeakStudyCard = {}
                        )
                    }
                }
            }
            idle()

            for (idx in 0..3) {
                composeRule.onNodeWithTag("mcq_option_$idx").assertIsDisplayed().performClick()
                idle()
            }
            assertEquals(listOf("10", "12", "14", "16"), clicked)
        } finally {
            scenario.close()
        }
    }
}
