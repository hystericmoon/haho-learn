package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.SubjectKey
import com.example.data.SusunBatikPlayState
import com.example.data.model.CurriculumTopic
import com.example.ui.screens.CreateReflectScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.ScenarioScreen
import com.example.ui.screens.SusunBatikSettingsCard
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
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
@Config(sdk = [36])
class PlayTicketUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val tablet = "+w1024dp-h768dp-land-mdpi"
    private val phone = "+w360dp-h740dp-port-xhdpi"

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun show(
        qualifiers: String,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
        check: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { it.setContent { HahoLearnTheme { content() } } }
            idle()
            check(scenario)
        } finally {
            scenario.close()
        }
    }

    private fun save(view: View, name: String) {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/ticket_renders").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun render(scenario: ActivityScenario<ComponentActivity>, name: String) =
        scenario.onActivity { save(it.window.decorView, name) }

    private val spoken = mutableListOf<String>()
    private var opened = 0
    private var collection = 0
    private var congklakOpened = 0
    private var congklakCollection = 0
    private var room = "studio"

    @Composable
    private fun Home(
        play: SusunBatikPlayState,
        congklak: SusunBatikPlayState = SusunBatikPlayState(),
        engklek: SusunBatikPlayState = SusunBatikPlayState(),
        layangan: SusunBatikPlayState = SusunBatikPlayState(),
        damdaman: SusunBatikPlayState = SusunBatikPlayState(),
        kelereng: SusunBatikPlayState = SusunBatikPlayState(),
        bolaBekel: SusunBatikPlayState = SusunBatikPlayState(),
        autoRead: Boolean = false
    ) {
        var state by remember {
            mutableStateOf(
                HomeUiState(
                    screen = AppScreen.HOME,
                    activeChildName = "Hamid",
                    selectedKelas = 1,
                    activeHomeRoomId = "studio",
                    autoReadEnabled = autoRead,
                    susunBatik = play,
                    congklak = congklak,
                    engklek = engklek,
                    layangan = layangan,
                    damdaman = damdaman,
                    kelereng = kelereng,
                    bolaBekel = bolaBekel
                )
            )
        }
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
            onDeleteChild = {},
            onOpenSusunBatik = { opened++ },
            onOpenSusunBatikCollection = { collection++ },
            onOpenCongklak = { congklakOpened++ },
            onOpenCongklakCollection = { congklakCollection++ },
            onSpeakUiText = { spoken += it },
            onSelectHomeRoom = { id, subject, map ->
                room = id
                state = state.copy(activeHomeRoomId = id, viewingSubjectDetail = subject, viewingAdventureMap = map)
            }
        )
    }

    private fun folder() = composeRule.onNodeWithTag("studio_games_folder_cta")
    private fun tile() = composeRule.onNodeWithTag("open_susun_batik_cta")

    private fun openGamesFolder() {
        folder().performScrollTo().performClick()
        idle()
    }

    private fun tileShows(play: SusunBatikPlayState, badge: String, renderName: String?, qualifiers: String, scale: Float) =
        show(qualifiers, scale, { Home(play) }) { scenario ->
            folder().performScrollTo().assertIsDisplayed()
            if (renderName != null) render(scenario, "${renderName}_folder")
            openGamesFolder()
            tile().performScrollTo().assertIsDisplayed()
            // The clickable tile merges its texts, so TalkBack reads the badge with the title.
            tile().assertHasClickAction()
            tile().assertTextContains("Susun Batik")
            tile().assertTextContains(badge)
            tile().assertHeightIsAtLeast(64.dp)
            if (renderName != null) render(scenario, renderName)
        }

    @Test
    fun tileBadgeOnTablet() {
        tileShows(SusunBatikPlayState(tickets = 2), "2 tiket", "studio_tablet", tablet, 1f)
        tileShows(SusunBatikPlayState(tickets = 1), "1 tiket", null, tablet, 1f)
        tileShows(SusunBatikPlayState(tickets = 0), "Belum ada tiket", null, tablet, 1f)
        tileShows(SusunBatikPlayState(tickets = 1, inProgress = true), "Lanjutkan", null, tablet, 1f)
        tileShows(SusunBatikPlayState(tickets = 0, freePlay = true), "Main bebas", "studio_free_play_tablet", tablet, 1f)
    }

    @Test
    fun tileBadgeFitsSmallPhoneWithLargeText() {
        tileShows(SusunBatikPlayState(tickets = 0), "Belum ada tiket", "studio_phone_360_font13", phone, 1.3f)
        tileShows(SusunBatikPlayState(tickets = 2), "2 tiket", "studio_phone_360_font13_tickets", phone, 1.3f)
        tileShows(SusunBatikPlayState(tickets = 0), "Belum ada tiket", "studio_phone_landscape", "+w740dp-h360dp-land-xhdpi", 1.3f)
    }

    @Test
    fun tileIsHiddenWhenSwitchedOff() {
        for (qualifiers in listOf(tablet, phone, "+w740dp-h360dp-land-xhdpi")) {
            val off = SusunBatikPlayState(enabled = false, tickets = 2)
            show(qualifiers, 1f, { Home(off, congklak = off, engklek = off, layangan = off, damdaman = off, kelereng = off, bolaBekel = off) }) {
                folder().assertDoesNotExist()
                tile().assertDoesNotExist()
                composeRule.onNodeWithTag("susun_batik_badge", useUnmergedTree = true).assertDoesNotExist()
                composeRule.onNodeWithTag("open_congklak_cta").assertDoesNotExist()
                composeRule.onNodeWithTag("congklak_badge", useUnmergedTree = true).assertDoesNotExist()
                composeRule.onNodeWithTag("open_coplay_cta").assertExists()
            }
        }
    }

    @Test
    fun congklakGateOpensCongklakCollection() {
        val play = SusunBatikPlayState(tickets = 0, dailyLimit = 1, playedToday = 1)
        show(tablet, 1f, { Home(play = play, congklak = play) }) {
            openGamesFolder()
            composeRule.onNodeWithTag("open_congklak_cta").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("ticket_limit_dialog").assertIsDisplayed()
            composeRule.onNodeWithText("Lihat Koleksi").performClick()
            idle()
            assertEquals(0, congklakOpened)
            assertEquals(1, congklakCollection)
            assertEquals(0, collection)
        }
    }

    @Test
    fun tileOpensTheGameWithATicketOrAStartedCloth() {
        show(tablet, 1f, { Home(SusunBatikPlayState(tickets = 1)) }) {
            openGamesFolder()
            tile().performScrollTo().performClick()
            idle()
            assertEquals(1, opened)
        }
        show(tablet, 1f, { Home(SusunBatikPlayState(tickets = 0, playedToday = 2, inProgress = true)) }) {
            openGamesFolder()
            tile().performScrollTo().performClick()
            idle()
            assertEquals(2, opened)
        }
    }

    private fun dialog(
        play: SusunBatikPlayState,
        tag: String,
        renderName: String?,
        qualifiers: String,
        scale: Float,
        check: () -> Unit
    ) = show(qualifiers, scale, { Home(play, autoRead = true) }) {
        openGamesFolder()
        tile().performScrollTo().performClick()
        idle()
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
        composeRule.onNodeWithTag("ticket_dialog_primary").assertHeightIsAtLeast(64.dp)
        composeRule.onNodeWithTag("ticket_dialog_collection").assertHeightIsAtLeast(48.dp)
        if (renderName != null) save(ShadowDialog.getLatestDialog().window!!.decorView, renderName)
        assertEquals(0, opened)
        check()
    }

    @Test
    fun noTicketDialogReadsAloudAndLeadsToLearning() {
        dialog(SusunBatikPlayState(), "ticket_empty_dialog", "dialog_no_ticket_tablet", tablet, 1f) {
            composeRule.onNodeWithText("Belum ada tiket main").assertIsDisplayed()
            composeRule.onNodeWithText("Selesaikan Misi Harian atau satu topik baru untuk dapat tiket.")
                .assertIsDisplayed()
            assertEquals(
                listOf("Belum ada tiket main. Selesaikan Misi Harian atau satu topik baru untuk dapat tiket."),
                spoken
            )
            composeRule.onNodeWithText("Mulai Belajar").performClick()
            idle()
            assertEquals("today", room)
            composeRule.onNodeWithTag("ticket_empty_dialog").assertDoesNotExist()
        }
    }

    @Test
    fun limitDialogOnSmallPhoneStillOffersTheCollection() {
        val play = SusunBatikPlayState(tickets = 1, dailyLimit = 1, playedToday = 1)
        dialog(play, "ticket_limit_dialog", "dialog_limit_phone_360_font13", phone, 1.3f) {
            composeRule.onNodeWithText("Main hari ini sudah cukup").assertIsDisplayed()
            composeRule.onNodeWithText("Besok kamu bisa main lagi.").assertIsDisplayed()
            composeRule.onNodeWithText("Lihat Koleksi").performClick()
            idle()
            assertEquals(1, collection)
            composeRule.onNodeWithTag("ticket_limit_dialog").assertDoesNotExist()
        }
        dialog(play, "ticket_limit_dialog", "dialog_limit_tablet", tablet, 1f) {
            composeRule.onNodeWithText("Oke").performClick()
            idle()
            assertEquals("studio", room)
        }
        dialog(SusunBatikPlayState(), "ticket_empty_dialog", "dialog_no_ticket_phone_360_font13", phone, 1.3f) {}
    }

    @Composable
    private fun Practice(earned: Boolean) = PracticeScreen(
        state = PracticeUiState(
            topic = CurriculumTopic(
                id = "mat-A-bil-01", title = "Membilang", kelas = 1, order = 1,
                skills = emptyList(), itemsFile = ""
            ),
            isSessionComplete = true,
            originalItemCount = 10,
            firstPassCorrectCount = 8,
            earnedStars = 2,
            earnedTicket = earned
        ),
        onExit = {}, onSpeakPrompt = {}, onToggleHint = {}, onSelectMcq = {}, onAppendInput = {},
        onBackspaceInput = {}, onClearInput = {}, onToggleOrder = {}, onResetOrder = {},
        onSelectMatchLeft = {}, onSelectMatchRight = {}, onSubmit = {}, onContinue = {}, onReplay = {}
    )

    private val finishRow get() = composeRule.onNodeWithTag("ticket_earned_row")

    private fun finishViewShowsRow(renderName: String?, qualifiers: String, scale: Float, content: @Composable () -> Unit) =
        show(qualifiers, scale, content) { scenario ->
            finishRow.performScrollTo().assertIsDisplayed()
            finishRow.assertTextContains("Kamu dapat 1 tiket main!")
            if (renderName != null) render(scenario, renderName)
        }

    @Test
    fun finishViewsShowTheEarnedTicket() {
        finishViewShowsRow("finish_practice_tablet", tablet, 1f) { Practice(true) }
        finishViewShowsRow("finish_practice_phone_360_font13", phone, 1.3f) { Practice(true) }
        finishViewShowsRow(null, tablet, 1f) {
            ReadingScreen(
                state = ReadingUiState(isSessionComplete = true, earnedStars = 3, earnedTicket = true),
                onExit = {}, onSpeakPassage = {}, onSpeakQuestion = {}, onToggleHint = {},
                onSelectOption = {}, onSubmit = {}, onContinue = {}, onReplay = {}
            )
        }
        finishViewShowsRow(null, phone, 1.3f) {
            ScenarioScreen(
                state = ScenarioUiState(isComplete = true, earnedTicket = true),
                onExit = {}, onSpeakStory = {}, onSelectChoice = {}, onTryAnotherChoice = {},
                onNextStep = {}, onReplay = {}
            )
        }
        finishViewShowsRow(null, phone, 1.3f) {
            CreateReflectScreen(
                state = CreateReflectUiState(isSaved = true, earnedTicket = true),
                onExit = {}, onSpeakPrompt = {}, onAddStroke = {}, onUndoStroke = {}, onClearCanvas = {},
                onGoToReflect = {}, onBackToCanvas = {}, onSelectReflectionTag = {},
                onUpdateReflectionNote = {}, onSaveToPortfolio = {}
            )
        }
    }

    @Test
    fun finishViewHasNoRowWithoutATicket() {
        show(tablet, 1f, { Practice(false) }) { finishRow.assertDoesNotExist() }
    }

    @Test
    fun parentSwitchAndDailyLimit() {
        val choices = mutableListOf<Int>()
        for ((qualifiers, scale, name) in listOf(
            Triple(tablet, 1f, "parent_row_tablet"),
            Triple(phone, 1.3f, "parent_row_phone_360_font13")
        )) {
            var play by mutableStateOf(SusunBatikPlayState())
            var congklak by mutableStateOf(SusunBatikPlayState())
            var engklek by mutableStateOf(SusunBatikPlayState())
            var layangan by mutableStateOf(SusunBatikPlayState())
            var damdaman by mutableStateOf(SusunBatikPlayState())
            var kelereng by mutableStateOf(SusunBatikPlayState())
            var bolaBekel by mutableStateOf(SusunBatikPlayState())
            show(qualifiers, scale, {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    SusunBatikSettingsCard(
                        state = play,
                        congklakState = congklak,
                        engklekState = engklek,
                        layanganState = layangan,
                        damdamanState = damdaman,
                        kelerengState = kelereng,
                        bolaBekelState = bolaBekel,
                        onToggle = { play = play.copy(enabled = it) },
                        onToggleCongklak = { congklak = congklak.copy(enabled = it) },
                        onToggleEngklek = { engklek = engklek.copy(enabled = it) },
                        onToggleLayangan = { layangan = layangan.copy(enabled = it) },
                        onToggleDamdaman = { damdaman = damdaman.copy(enabled = it) },
                        onToggleKelereng = { kelereng = kelereng.copy(enabled = it) },
                        onToggleBolaBekel = { bolaBekel = bolaBekel.copy(enabled = it) },
                        onToggleFreePlay = { enabled ->
                            play = play.copy(freePlay = enabled)
                            congklak = congklak.copy(freePlay = enabled)
                            engklek = engklek.copy(freePlay = enabled)
                            layangan = layangan.copy(freePlay = enabled)
                            damdaman = damdaman.copy(freePlay = enabled)
                            kelereng = kelereng.copy(freePlay = enabled)
                            bolaBekel = bolaBekel.copy(freePlay = enabled)
                        },
                        onSelectLimit = {
                            choices += it
                            play = play.copy(dailyLimit = it)
                            congklak = congklak.copy(dailyLimit = it)
                            engklek = engklek.copy(dailyLimit = it)
                            layangan = layangan.copy(dailyLimit = it)
                            damdaman = damdaman.copy(dailyLimit = it)
                            kelereng = kelereng.copy(dailyLimit = it)
                            bolaBekel = bolaBekel.copy(dailyLimit = it)
                        }
                    )
                }
            }) { scenario ->
                composeRule.onNodeWithText("Main Susun Batik").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Main Congklak").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Main Engklek").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Main Layangan").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Main Dam-daman").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Main Kelereng").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Main Bola Bekel").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("1 permainan").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("2 permainan").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Aktif · Tiket main didapat setelah Misi Harian atau topik baru selesai")
                    .performScrollTo()
                    .assertIsDisplayed()
                composeRule.onNodeWithTag("susun_batik_limit_2").performScrollTo().assertIsSelected().assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("susun_batik_limit_1").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
                idle()
                composeRule.onNodeWithTag("susun_batik_limit_1").performScrollTo().assertIsSelected()
                render(scenario, name)
                composeRule.onNodeWithText("Main Bebas (Tanpa Tiket)").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_mini_game_free_play_switch").performScrollTo().performClick()
                idle()
                composeRule.onNodeWithText("Batas main per hari").assertDoesNotExist()
                composeRule.onNodeWithTag("toggle_mini_game_free_play_switch").performScrollTo().performClick()
                idle()
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_susun_batik_switch").performScrollTo().performClick()
                idle()
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_congklak_switch").performScrollTo().performClick()
                idle()
                // Engklek is still on, so daily limit stays visible.
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_engklek_switch").performScrollTo().performClick()
                idle()
                // Layangan is still on, so daily limit stays visible.
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_layangan_switch").performScrollTo().performClick()
                idle()
                // Dam-daman is still on, so daily limit stays visible.
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_damdaman_switch").performScrollTo().performClick()
                idle()
                // Kelereng is still on, so daily limit stays visible.
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_kelereng_switch").performScrollTo().performClick()
                idle()
                // Bola Bekel is still on, so daily limit stays visible.
                composeRule.onNodeWithText("Batas main per hari").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("toggle_bola_bekel_switch").performScrollTo().performClick()
                idle()
                composeRule.onNodeWithText("Tidak aktif · Permainan tidak muncul di Studio Belajar").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithText("Batas main per hari").assertDoesNotExist()
            }
        }
        assertEquals(listOf(1, 1), choices)
    }

    @Test
    fun parentDashboardSettingsTabHasTheRowInBothLayouts() {
        for ((qualifiers, name) in listOf(tablet to "parent_dashboard_tablet", phone to "parent_dashboard_phone")) {
            var toggled: Boolean? = null
            var limit = 0
            show(qualifiers, 1f, {
                ParentDashboardScreen(
                    homeState = HomeUiState(activeSubject = SubjectKey.MATEMATIKA, selectedKelas = 1),
                    parentState = ParentUiState(selectedTab = 2),
                    decodeStrokes = { emptyList() },
                    onExitToChild = {}, onChangePin = {}, onChangeGrade = {}, onSwitchChild = {},
                    onCreateChild = { _, _, _, _, _ -> }, onDeleteChild = {}, onTogglePaiApproved = {},
                    onToggleAutoUpdate = {}, onSaveUpdateManifestUrl = {}, onCheckUpdatesNow = {},
                    onResetContentOverlays = {}, onToggleAutoRead = {}, onToggleGeminiTts = {},
                    onSelectGeminiVoice = {}, onSelectSpeechRate = {}, onSelectVoice = {},
                    onPreviewVoice = {}, onResetActiveProfile = {}, onSyncCloudNow = {},
                    onSignInGoogle = {}, onSignOutGoogle = {},
                    onLaunchUpcomingTopic = { _, _, _, _ -> },
                    onToggleSusunBatik = { toggled = it },
                    onSelectSusunBatikLimit = { limit = it }
                )
            }) { scenario ->
                composeRule.onNodeWithTag("parent_accordion_mini_games").performScrollTo().performClick()
                idle()
                composeRule.onNodeWithTag("toggle_susun_batik_switch").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("susun_batik_limit_1").performScrollTo().performClick()
                idle()
                render(scenario, name)
                composeRule.onNodeWithTag("toggle_susun_batik_switch").performScrollTo().performClick()
                idle()
                assertEquals(false, toggled)
                assertEquals(1, limit)
            }
        }
    }
}
