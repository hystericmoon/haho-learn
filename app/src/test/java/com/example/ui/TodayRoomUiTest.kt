package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.example.data.AdventureChapter
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.data.SubjectKey
import com.example.data.local.SkillMasteryEntity
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.data.update.UpdateCheckResult
import com.example.ui.components.HahoKidLook
import com.example.ui.components.KidOutfit
import com.example.ui.components.KidPose
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Hari Ini: "Ulang Soal", and every button within reach on small, tall and wide screens and with big text. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class TodayRoomUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private var reviews = 0
    private var shown: ComponentActivity? = null

    private val topic = CurriculumTopic(
        id = "bin-A-01",
        title = "Huruf Vokal, Konsonan & Suku Kata",
        kelas = 1,
        order = 1,
        skills = listOf(CurriculumSkill("s1", "Membaca", "drill")),
        itemsFile = ""
    )

    private fun state(mistakes: Int = 27, due: Int = 2) = HomeUiState(
        screen = AppScreen.HOME,
        activeChildName = "Hamid",
        selectedKelas = 1,
        activeFase = "A",
        totalStars = 6,
        mistakeCount = mistakes,
        dueReviewSkills = List(due) { SkillMasteryEntity(skillId = "s$it", subject = "matematika", fase = "A") },
        adventureChapters = listOf(
            AdventureChapter(
                index = 0, title = "Bab 1", subtitle = "", colorKey = "mint", treasureName = "",
                stops = listOf(
                    AdventureStop(
                        stepNumber = 1, chapterIndex = 0, landmarkName = "Beranda", storyPrompt = "",
                        storyParts = emptyList(), rewardHint = "", subject = SubjectKey.BINDONESIA, topic = topic,
                        elementId = "e", elementName = "Membaca", status = AdventureStopStatus.CURRENT,
                        starsEarned = 0
                    )
                )
            )
        )
    )

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun home(
        qualifiers: String,
        state: HomeUiState,
        fontScale: Float = 1f,
        block: () -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                shown = act
                act.setContent {
                    HahoLearnTheme {
                        HomeScreen(
                            state = state,
                            decodeStrokes = { emptyList() },
                            onChangeGrade = {}, onOpenParentArea = {}, onSelectSubject = {}, onSelectElement = {},
                            onToggleShowAllFase = {}, onStartTopic = { _, _, _ -> }, onStartAdventureStop = {},
                            onSpeakAdventureStory = {}, onStartSpacedReview = {}, onStartReview = { reviews++ },
                            onOpenPhonicsStudio = {}, onOpenKidStudio = {}, onSwitchChild = {},
                            onCreateChild = { _, _, _, _ -> }, onDeleteChild = {}
                        )
                    }
                }
            }
            idle()
            block()
        } finally {
            scenario.close()
        }
    }

    @Test
    fun ulangSoalShowsTheSumAndStartsTheReview() = home("+w411dp-h891dp-port-xhdpi", state()) {
        composeRule.onNodeWithText("29 menunggu", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("open_stickers_pill").assertContentDescriptionContains("Stiker, 0 dari", substring = true)
        composeRule.onNodeWithTag("open_adventure_map_pill").assertContentDescriptionContains("Peta misi, 0 dari 1 selesai")
        composeRule.onNodeWithTag("today_review_btn").performClick()
        idle()
        assertEquals(1, reviews)
    }

    @Test
    fun ulangSoalIsHiddenWhenNothingWaits() = home("+w411dp-h891dp-port-xhdpi", state(0, 0)) {
        composeRule.onNodeWithTag("today_review_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("today_continue_btn").assertIsDisplayed()
    }

    private val buttons = listOf(
        "daily_mission_cta", "today_continue_btn", "today_review_btn",
        "today_dress_pill", "open_stickers_pill", "open_adventure_map_pill"
    )

    /** Every button can be brought fully into view, clear of the bottom bar and of the others. */
    private fun reachable(name: String, qualifiers: String, fontScale: Float, state: HomeUiState = state()) =
        home(qualifiers, state, fontScale) {
            buttons.forEach { tag ->
                val node = composeRule.onNodeWithTag(tag)
                runCatching { node.performScrollTo() } // floating buttons have nothing to scroll
                idle()
                node.assertIsDisplayed()
                val info = node.fetchSemanticsNode()
                val shown = info.boundsInRoot
                assertTrue("$name: $tag is cut: $shown of ${info.size}", shown.height >= info.size.height - 1)
                assertTrue("$name: $tag is cut: $shown of ${info.size}", shown.width >= info.size.width - 1)
                buttons.filter { it != tag }.forEach { other ->
                    val there = composeRule.onNodeWithTag(other).fetchSemanticsNode().boundsInRoot
                    assertTrue("$name: $tag overlaps $other", !shown.overlaps(there))
                }
                composeRule.onAllNodes(hasTestTag("today_bubble")).fetchSemanticsNodes().forEach {
                    assertTrue("$name: $tag overlaps the bubble", !shown.overlaps(it.boundsInRoot))
                }
            }
        }

    @Test
    fun smallPhone() = reachable("360", "+w360dp-h640dp-port-xhdpi", 1f)

    @Test
    fun phone() = reachable("411", "+w411dp-h891dp-port-xhdpi", 1f)

    @Test
    fun tablet() = reachable("1280", "+w1280dp-h800dp-land-mdpi", 1f)

    @Test
    fun smallPhoneBigText() = reachable("360-big", "+w360dp-h640dp-port-xhdpi", 2f)

    @Test
    fun phoneBigText() = reachable("411-big", "+w411dp-h891dp-port-xhdpi", 2f)

    @Test
    fun tabletBigText() = reachable("1280-big", "+w1280dp-h800dp-land-mdpi", 2f)

    @Test
    fun smallPhoneWithUpdateKeepsHahoInView() = home("+w360dp-h640dp-port-xhdpi", state().copy(updateStatus = update)) {
        composeRule.onNodeWithTag("home_update_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("today_bubble").assertDoesNotExist()
        composeRule.onNodeWithTag("today_dress_pill").assertIsDisplayed()
    }

    private val update = UpdateCheckResult.AppUpdateAvailable("2.0.0", "1.27", "", "", "")

    /** Pictures to look at: HAHO_TODAY_SHOTS=<folder>. */
    @Test
    fun pictures() {
        val dir = System.getenv("HAHO_TODAY_SHOTS")?.let { File(it).apply { mkdirs() } }
        assumeTrue(dir != null)
        val phone = "+w411dp-h891dp-port-xhdpi"
        val small = "+w360dp-h640dp-port-xhdpi"
        val tablet = "+w1280dp-h800dp-land-mdpi"
        listOf(
            Triple("411", phone, state()),
            Triple("360", small, state()),
            Triple("360-update", small, state().copy(updateStatus = update)),
            Triple("411-update", phone, state().copy(updateStatus = update)),
            Triple("411-batik", phone, state().copy(activeKidLook = HahoKidLook(outfit = KidOutfit.BATIK, pose = KidPose.MARCH))),
            Triple("411-sad", phone, state().copy(activeKidLook = HahoKidLook(outfit = KidOutfit.SKY, pose = KidPose.SAD))),
            Triple("1280", tablet, state()),
            Triple("1024", "+w1024dp-h600dp-land-mdpi", state()),
            Triple("1280-garden", tablet, state().copy(activeKidLook = HahoKidLook(outfit = KidOutfit.GARDEN, pose = KidPose.HAPPY))),
            Triple("800", "+w800dp-h1280dp-port-mdpi", state()),
            Triple("land891", "+w891dp-h411dp-land-xhdpi", state()),
            Triple("land640", "+w640dp-h360dp-land-xhdpi", state())
        ).forEach { (name, qualifiers, state) ->
            home(qualifiers, state) {
                val view = shown!!.window.decorView
                val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bmp))
                File(dir, "today-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
