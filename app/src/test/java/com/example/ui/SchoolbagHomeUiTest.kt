package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.example.data.AdventureChapter
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.data.SubjectKey
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.ui.screens.HomeScreen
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class SchoolbagHomeUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun sampleHomeState(): HomeUiState {
        val sampleTopic = CurriculumTopic(
            id = "mat-A-bil-01",
            title = "Membilang & Nilai Tempat",
            kelas = 1,
            order = 1,
            skills = listOf(CurriculumSkill("s1", "Membilang", "drill")),
            itemsFile = "items/mat-A-bil-01.json"
        )
        val stop = AdventureStop(
            stepNumber = 1,
            chapterIndex = 0,
            landmarkName = "Beranda Rumah",
            storyPrompt = "Ayo belajar berhitung!",
            storyParts = listOf("Ayo belajar berhitung"),
            rewardHint = "1 Bintang",
            subject = SubjectKey.MATEMATIKA,
            topic = sampleTopic,
            elementId = "mat-A-bilangan",
            elementName = "Bilangan",
            status = AdventureStopStatus.CURRENT,
            starsEarned = 0
        )
        val chapter = AdventureChapter(
            index = 0,
            title = "Bab 1 • Serambi Ilmu",
            subtitle = "Mulai menuntut ilmu",
            colorKey = "mint",
            treasureName = "Lencana Pencari Ilmu",
            stops = listOf(stop)
        )
        return HomeUiState(
            screen = AppScreen.HOME,
            activeChildName = "Zaid",
            selectedKelas = 1,
            activeFase = "A",
            totalStars = 14,
            dailyStreakDays = 3,
            mistakeCount = 2,
            subjectProgressMap = mapOf(
                SubjectKey.MATEMATIKA to (3 to 7),
                SubjectKey.BINDONESIA to (2 to 6),
                SubjectKey.BINGGRIS to (1 to 7),
                SubjectKey.PANCASILA to (2 to 6),
                SubjectKey.SENI to (1 to 6)
            ),
            adventureChapters = listOf(chapter)
        )
    }

    private fun dumpPngIfRequested(scenario: ActivityScenario<ComponentActivity>, name: String) {
        val outRoot = System.getenv("HAHO_SCHOOLBAG_SHOTS") ?: return
        val dir = File(outRoot).apply { mkdirs() }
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
            File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun verifyAllFourRooms(qualifiers: String, prefix: String) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        val state = sampleHomeState()
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        HomeScreen(
                            state = state,
                            decodeStrokes = { emptyList() },
                            onChangeGrade = {},
                            onOpenParentArea = {},
                            onSelectSubject = {},
                            onSelectElement = {},
                            onToggleShowAllFase = {},
                            onStartTopic = { _, _, _ -> },
                            onStartAdventureStop = {},
                            onSpeakAdventureStory = {},
                            onStartSpacedReview = {},
                            onOpenPhonicsStudio = {},
                            onSwitchChild = {},
                            onCreateChild = { _, _, _, _, _ -> },
                            onDeleteChild = {}
                        )
                    }
                }
            }
            idle()
            // Room 1: Hari Ini
            composeRule.onNodeWithTag("room_today").assertIsDisplayed()
            composeRule.onNodeWithTag("daily_mission_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("today_continue_card").assertIsDisplayed()
            dumpPngIfRequested(scenario, "${prefix}-1-today")

            // Room 2: Pelajaran
            composeRule.onNodeWithTag("schoolbag_nav_subjects").performClick()
            idle()
            composeRule.onNodeWithTag("room_subjects").assertIsDisplayed()
            composeRule.onNodeWithTag("subject_tab_matematika").assertIsDisplayed()
            dumpPngIfRequested(scenario, "${prefix}-2-subjects")

            // Room 3: Studio
            composeRule.onNodeWithTag("schoolbag_nav_studio").performClick()
            idle()
            composeRule.onNodeWithTag("room_studio").assertIsDisplayed()
            composeRule.onNodeWithTag("open_flashcards_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("open_tracing_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("open_speaking_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("open_coplay_cta").assertIsDisplayed()
            dumpPngIfRequested(scenario, "${prefix}-3-studio")

            // Room 4: Karyaku
            composeRule.onNodeWithTag("schoolbag_nav_mystuff").performClick()
            idle()
            composeRule.onNodeWithTag("room_mystuff").assertIsDisplayed()
            composeRule.onNodeWithTag("open_scrapbook_cta").assertIsDisplayed()
            dumpPngIfRequested(scenario, "${prefix}-4-mystuff")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun schoolbagFourRoomsWorkOnTabletLandscape() {
        verifyAllFourRooms("+w1024dp-h696dp-land-xhdpi", "tablet")
    }

    @Test
    fun schoolbagFourRoomsWorkOnPhone() {
        verifyAllFourRooms("+w390dp-h844dp-port-xhdpi", "phone")
    }
}
