package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.AdventureChapter
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.data.FlashcardDeckCatalog
import com.example.data.PhonicsMode
import com.example.data.ScrapbookPlacement
import com.example.data.SubjectKey
import com.example.data.TracingCategory
import com.example.data.local.TopicProgressEntity
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.ui.screens.CoPlayScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PhonicsScreen
import com.example.ui.screens.ScrapbookScreen
import com.example.ui.screens.SpeakingPracticeScreen
import com.example.ui.screens.TracingScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertFalse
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
        val stopDone = AdventureStop(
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
            status = AdventureStopStatus.COMPLETED,
            starsEarned = 2
        )
        val stop2 = AdventureStop(
            stepNumber = 2,
            chapterIndex = 0,
            landmarkName = "Kebun Mangga",
            storyPrompt = "Di Kebun Mangga, Aisyah membuka buku catatan ilmu. Ayo baca dan pahami misi ini!",
            storyParts = listOf("Ayo baca dan pahami misi ini"),
            rewardHint = "1 Bintang",
            subject = SubjectKey.BINDONESIA,
            topic = sampleTopic.copy(id = "bin-A-01", title = "Huruf Vokal, Konsonan & Suku Kata"),
            elementId = "bin-A-membaca",
            elementName = "Membaca",
            status = AdventureStopStatus.CURRENT,
            starsEarned = 0
        )
        val stop3 = AdventureStop(
            stepNumber = 3,
            chapterIndex = 0,
            landmarkName = "Taman Baca",
            storyPrompt = "Lanjut belajar berikutnya.",
            storyParts = listOf("Lanjut belajar berikutnya"),
            rewardHint = "1 Bintang",
            subject = SubjectKey.PANCASILA,
            topic = sampleTopic.copy(id = "pan-A-01", title = "Aturan di Rumah"),
            elementId = "pan-A-uud",
            elementName = "UUD",
            status = AdventureStopStatus.LOCKED,
            starsEarned = 0
        )
        val chapter = AdventureChapter(
            index = 0,
            title = "Bab 1 • Serambi Ilmu & Kebun Mangga",
            subtitle = "Ucapkan Bismillah! Mulai perjalanan belajarmu.",
            colorKey = "mint",
            treasureName = "Lencana Pencari Ilmu",
            stops = listOf(stopDone, stop2, stop3)
        )
        return HomeUiState(
            screen = AppScreen.HOME,
            activeChildName = "Hamid",
            selectedKelas = 1,
            activeFase = "A",
            totalStars = 5,
            dailyStreakDays = 0,
            mistakeCount = 0,
            progressByTopic = mapOf(
                "t1" to TopicProgressEntity(1, "t1", "matematika", "A", "e1", 10, 10, 3, 1, "Rendang", 1L),
                "t2" to TopicProgressEntity(1, "t2", "bindonesia", "A", "e2", 10, 10, 2, 1, "Danau Toba", 1L),
                "t3" to TopicProgressEntity(1, "t3", "pancasila", "A", "e3", 10, 10, 3, 1, "Komodo", 1L)
            ),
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
                            onOpenKidStudio = {},
                            onSwitchChild = {},
                            onCreateChild = { _, _, _, _ -> },
                            onDeleteChild = {}
                        )
                    }
                }
            }
            idle()
            // Room 1: Hari Ini: Haho on his ship, today's mission and the ways in around him
            composeRule.onNodeWithTag("room_today").assertIsDisplayed()
            composeRule.onNodeWithTag("daily_mission_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("today_continue_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("open_adventure_map_pill").assertIsDisplayed()
            composeRule.onNodeWithTag("open_stickers_pill").assertIsDisplayed()
            composeRule.onNodeWithTag("today_dress_pill").assertIsDisplayed()
            // The hanger is a round button of its own: big enough, named, and on top of nothing.
            composeRule.onNodeWithTag("today_dress_pill")
                .assertHeightIsAtLeast(64.dp)
                .assertWidthIsAtLeast(64.dp)
                .assertContentDescriptionEquals("Ganti Seragam")
            val hanger = composeRule.onNodeWithTag("today_dress_pill").fetchSemanticsNode().boundsInRoot
            listOf("open_stickers_pill", "open_adventure_map_pill", "daily_mission_cta", "today_continue_btn")
                .forEach { tag ->
                    val other = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                    assertFalse("hanger overlaps $tag", hanger.overlaps(other))
                }
            listOf("today_bubble", "today_sheet").forEach { tag ->
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().forEach {
                    assertFalse("hanger overlaps $tag", hanger.overlaps(it.boundsInRoot))
                }
            }
            dumpPngIfRequested(scenario, "${prefix}-1-today")

            // Room 2: Pelajaran
            composeRule.onNodeWithTag("schoolbag_nav_subjects").performClick()
            idle()
            composeRule.onNodeWithTag("room_subjects").assertIsDisplayed()
            composeRule.onNodeWithTag("subject_tab_matematika").assertIsDisplayed()
            composeRule.onNodeWithTag("subject_tab_pai").assertIsDisplayed()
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

    @Test
    fun schoolbagFourRoomsWorkOnTallPhone1080x2340() {
        verifyAllFourRooms("+w360dp-h780dp-port-xxhdpi", "tallphone")
    }

    @Test
    fun fixedScreensShowLabelsStickersAndCleanMapOnPhone() {
        RuntimeEnvironment.setQualifiers("+w390dp-h844dp-port-xhdpi")
        val state = sampleHomeState()
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            // 1. Peta Misi + Stiker & Karya inside HomeScreen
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
                            onOpenKidStudio = {},
                            onSwitchChild = {},
                            onCreateChild = { _, _, _, _ -> },
                            onDeleteChild = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("open_adventure_map_pill").performClick()
            idle()
            composeRule.onNodeWithTag("adventure_play_active_button").assertIsDisplayed()
            dumpPngIfRequested(scenario, "phone-5-petamisi")

            composeRule.onNodeWithTag("schoolbag_nav_mystuff").performClick()
            idle()
            composeRule.onNodeWithText("Stiker & Karya").performClick()
            idle()
            composeRule.onNodeWithTag("sticker_card_st_pinisi").assertIsDisplayed()
            composeRule.onNodeWithText("Perahu Pinisi").assertIsDisplayed()
            dumpPngIfRequested(scenario, "phone-6-stickers")

            // 2. Papan Stiker (ScrapbookScreen) — verify scene pill labels are visible
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        ScrapbookScreen(
                            totalStars = 5,
                            selectedSceneId = "kebun",
                            placements = listOf(
                                ScrapbookPlacement("perahu_origami", 0.30f, 0.62f),
                                ScrapbookPlacement("bintang_geometri", 0.72f, 0.34f)
                            ),
                            onSelectScene = {},
                            onUpdatePlacements = {},
                            onExit = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithText("Sawah").assertIsDisplayed()
            composeRule.onNodeWithText("Pantai").assertIsDisplayed()
            composeRule.onNodeWithText("Kelas").assertIsDisplayed()
            composeRule.onNodeWithText("Pulau").assertIsDisplayed()
            dumpPngIfRequested(scenario, "phone-7-scrapbook")

            // 3. Kartu Hafalan (FlashcardScreen) — verify deck pill labels are visible
            val decks = FlashcardDeckCatalog.decksFor(kelas = 1, arabicEnabled = true, bainaYadaikEnabled = false)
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
            composeRule.onNodeWithText(decks.first().title).assertIsDisplayed()
            if (decks.size > 1) {
                composeRule.onNodeWithText(decks[1].title).assertIsDisplayed()
            }
            dumpPngIfRequested(scenario, "phone-8-flashcards")

            // 4. Studio: TracingScreen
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
            dumpPngIfRequested(scenario, "phone-9-tracing")

            // 5. Studio: SpeakingPracticeScreen
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        SpeakingPracticeScreen(
                            kelas = 1,
                            arabicEnabled = true,
                            bainaYadaikEnabled = false,
                            onExit = {},
                            onSpeakModel = {},
                            onCompletedTrack = {},
                            onSwitchToPhonics = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("speaking_practice_screen").assertIsDisplayed()
            dumpPngIfRequested(scenario, "phone-10-speaking")

            // 6. Studio: CoPlayScreen
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        CoPlayScreen(
                            childName = "Hamid",
                            onSpeakText = {},
                            onExit = {}
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("coplay_screen").assertIsDisplayed()
            dumpPngIfRequested(scenario, "phone-11-coplay")
        } finally {
            scenario.close()
        }
    }
}
