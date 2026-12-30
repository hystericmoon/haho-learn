package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.local.ChildProfileEntity
import com.example.ui.components.HahoKidLook
import com.example.ui.components.KidItem
import com.example.ui.components.KidOutfit
import com.example.ui.components.KidPose
import com.example.ui.components.KidScarfColor
import com.example.ui.components.KidScarfPattern
import com.example.ui.components.KidStage
import com.example.ui.components.PaperBuddy
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KidStudioScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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
class KidStudioUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private var look by mutableStateOf(HahoKidLook())
    private val spoken = mutableListOf<String>()
    private var worn = 0

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun withStudio(
        qualifiers: String = "+w411dp-h891dp-port-xhdpi",
        fontScale: Float = 1f,
        start: HahoKidLook = HahoKidLook(),
        isActive: Boolean = false,
        block: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        look = start
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        KidStudioScreen(
                            look = look,
                            isActiveBuddy = isActive,
                            childName = "Hamid",
                            onLookChange = { look = it },
                            onSpeak = { spoken += it },
                            onWear = { worn++ },
                            onExit = {}
                        )
                    }
                }
            }
            idle()
            block(scenario)
        } finally {
            scenario.close()
        }
    }

    private fun tap(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        idle()
    }

    private fun tapTile(group: String, id: String) {
        composeRule.onNodeWithTag("kid_tile_${group}_$id").performScrollTo().performClick()
        idle()
    }

    @Test
    fun tappingOutfitAppliesSpeaksAndUndoRestores() = withStudio {
        composeRule.onNodeWithTag("kid_studio_undo").assertIsNotEnabled()
        tapTile("baju", KidOutfit.BATIK.id)
        assertEquals(KidOutfit.BATIK, look.outfit)
        assertEquals("Batik", spoken.last())
        composeRule.onNodeWithTag("kid_tile_baju_batik").assertIsSelected()
        composeRule.onNodeWithContentDescription("Teman Haho, baju Batik, syal Cocok Baju, gaya Angkat Tangan")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("kid_studio_undo").assertIsEnabled()
        tap("kid_studio_undo")
        assertEquals(HahoKidLook(), look)
        composeRule.onNodeWithTag("kid_studio_undo").assertIsNotEnabled()
    }

    @Test
    fun shuffleChangesTheLookAndUndoBringsItBack() = withStudio {
        composeRule.onNodeWithText("Acak").performClick()
        idle()
        assertNotEquals(HahoKidLook(), look)
        tap("kid_studio_undo")
        assertEquals(HahoKidLook(), look)
    }

    @Test
    fun pickingAPencilWhileWalkingShowsItInTheHand() = withStudio(start = HahoKidLook(pose = KidPose.MARCH)) {
        tap("kid_tab_pegang")
        tapTile("pegang", KidItem.PENCIL_BLUE.id)
        assertEquals(KidItem.PENCIL_BLUE, look.item)
        assertTrue(look.pose.holdsItem)
    }

    @Test
    fun allTabsAreReachableAndOptionsApply() = withStudio {
        tap("kid_tab_syal")
        composeRule.onNodeWithText("Warna").assertIsDisplayed()
        tapTile("warna", KidScarfColor.BLUE.id)
        tapTile("motif", KidScarfPattern.ZIGZAG.id)
        tap("kid_tab_gaya")
        composeRule.onNodeWithTag("kid_tab_gaya").assertIsSelected()
        tapTile("gaya", KidPose.MARCH.id)
        tap("kid_tab_latar")
        tapTile("latar", KidStage.NIGHT.id)
        tap("kid_tab_baju")
        composeRule.onNodeWithTag("kid_tile_baju_sekolah").assertIsDisplayed()
        assertEquals(
            HahoKidLook(
                scarfColor = KidScarfColor.BLUE,
                scarfPattern = KidScarfPattern.ZIGZAG,
                pose = KidPose.MARCH,
                stage = KidStage.NIGHT
            ),
            look
        )
    }

    @Test
    fun buttonSaysUseThisBuddyWhenNotActive() = withStudio(isActive = false) {
        composeRule.onNodeWithText("Pakai Teman Ini").assertIsDisplayed().performClick()
        idle()
        assertEquals(1, worn)
    }

    @Test
    fun buttonSaysDoneWhenAlreadyActive() = withStudio(isActive = true) {
        composeRule.onNodeWithText("Selesai").assertIsDisplayed().performClick()
        idle()
        assertEquals(1, worn)
    }

    /** No tile or tab label may be ellipsized, clipped or broken in the middle of a word. */
    private fun assertWholeLabel(tag: String) {
        val node = composeRule
            .onNode(
                SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
                    .and(hasAnyAncestor(hasTestTag(tag))),
                useUnmergedTree = true
            )
            .fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val result = results.first()
        val text = result.layoutInput.text.text
        assertFalse("$tag '$text' overflows", result.didOverflowHeight)
        for (line in 0 until result.lineCount) {
            assertFalse("$tag '$text' ellipsized", result.isLineEllipsized(line))
            val end = result.getLineEnd(line)
            if (end < text.length) {
                assertTrue("$tag '$text' breaks inside a word", text[end - 1] == ' ' || text[end] == ' ')
            }
        }
        assertTrue("$tag '$text' was cut off", result.getLineEnd(result.lineCount - 1) >= text.length)
    }

    private val tiles = mapOf(
        "baju" to listOf("baju" to KidOutfit.entries.map { it.id }),
        "syal" to listOf(
            "warna" to KidScarfColor.entries.map { it.id },
            "motif" to KidScarfPattern.entries.map { it.id }
        ),
        "pegang" to listOf("pegang" to KidItem.entries.map { it.id }),
        "gaya" to listOf("gaya" to KidPose.entries.map { it.id }),
        "latar" to listOf("latar" to KidStage.entries.map { it.id })
    )

    private fun checkEveryTab(name: String, qualifiers: String, fontScale: Float, extraShots: Boolean) =
        withStudio(qualifiers = qualifiers, fontScale = fontScale) { scenario ->
            dump(scenario, "studio-$name-baju")
            composeRule.onNodeWithTag("kid_studio_wear").assertIsDisplayed()
            composeRule.onNodeWithTag("kid_studio_shuffle").assertIsDisplayed()
            composeRule.onNodeWithTag("kid_pose_pill").assertIsDisplayed()
            tiles.forEach { (tab, groups) ->
                composeRule.onNodeWithTag("kid_tab_$tab").assertIsDisplayed()
                    .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
                assertWholeLabel("kid_tab_$tab")
                tap("kid_tab_$tab")
                if (extraShots && tab != "baju") dump(scenario, "studio-$name-$tab")
                groups.forEach { (group, ids) ->
                    ids.forEach { id ->
                        composeRule.onNodeWithTag("kid_tile_${group}_$id").performScrollTo()
                            .assertIsDisplayed()
                            .assertHeightIsAtLeast(96.dp).assertWidthIsAtLeast(96.dp)
                        assertWholeLabel("kid_label_${group}_$id")
                    }
                }
            }
        }

    @Test
    fun darkStageKeepsThePickVisible() = withStudio(
        start = HahoKidLook(outfit = KidOutfit.BATIK, pose = KidPose.SAD, stage = KidStage.NIGHT),
        qualifiers = "+w1024dp-h696dp-land-xhdpi",
        isActive = true
    ) { scenario ->
        tap("kid_tab_latar")
        composeRule.onNodeWithTag("kid_tile_latar_malam").assertIsSelected()
        dump(scenario, "studio-night")
    }

    @Test
    fun smallPhoneWithLargeText() = checkEveryTab("360x640", "+w360dp-h640dp-port-xhdpi", 1.3f, true)

    @Test
    fun phonePortrait() = checkEveryTab("411x891", "+w411dp-h891dp-port-xhdpi", 1f, true)

    @Test
    fun phoneLandscape() = checkEveryTab("891x411", "+w891dp-h411dp-land-xhdpi", 1f, false)

    @Test
    fun tabletLandscape() = checkEveryTab("1024x696", "+w1024dp-h696dp-land-xhdpi", 1f, true)

    @Test
    fun tabletPortrait() = checkEveryTab("768x952", "+w768dp-h952dp-port-xhdpi", 1f, false)

    private fun homeState() = HomeUiState(
        screen = AppScreen.HOME,
        activeChildId = 1L,
        activeChildName = "Hamid",
        selectedKelas = 1,
        activeFase = "A",
        totalStars = 5,
        activePaperBuddy = PaperBuddy.HAHO_KID,
        childProfiles = listOf(ChildProfileEntity(id = 1L, name = "Hamid", selectedKelas = 1))
    )

    private fun withHome(qualifiers: String, onStudio: () -> Unit, block: (ActivityScenario<ComponentActivity>) -> Unit) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        HomeScreen(
                            state = homeState(),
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
                            onOpenKidStudio = onStudio
                        )
                    }
                }
            }
            idle()
            block(scenario)
        } finally {
            scenario.close()
        }
    }

    private fun checkWaysIn(name: String, qualifiers: String) {
        var opened = 0
        withHome(qualifiers, { opened++ }) { scenario ->
            composeRule.onNodeWithContentDescription("Teman Haho di kapal").assertIsDisplayed()
            dump(scenario, "home-$name")
            tap("schoolbag_nav_mystuff")
            composeRule.onNodeWithTag("open_kid_studio_card").assertIsDisplayed()
            composeRule.onNodeWithTag("open_scrapbook_cta").assertIsDisplayed()
            dump(scenario, "karyaku-$name")
            tap("open_kid_studio_card")
            assertEquals(1, opened)

            tap("profile_switcher_pill")
            PaperBuddy.entries.forEach {
                composeRule.onNodeWithTag("pick_active_buddy_${it.id}").performScrollTo().assertIsDisplayed()
            }
            dumpDialog("dialog-$name")
            composeRule.onNodeWithTag("open_kid_studio_from_profile").performScrollTo().performClick()
            idle()
            assertEquals(2, opened)
            composeRule.onNodeWithTag("child_profile_dialog").assertDoesNotExist()
        }
    }

    @Test
    fun waysInOnSmallPhone() = checkWaysIn("360", "+w360dp-h780dp-port-xhdpi")

    @Test
    fun waysInOnPhone() = checkWaysIn("411", "+w411dp-h891dp-port-xhdpi")

    @Test
    fun waysInOnTablet() = checkWaysIn("1024", "+w1024dp-h696dp-land-xhdpi")

    @Test
    fun waysInOnPhoneLandscape() = checkWaysIn("891", "+w891dp-h411dp-land-xhdpi")

    private fun dump(scenario: ActivityScenario<ComponentActivity>, name: String) {
        scenario.onActivity { save(it.window.decorView, name) }
    }

    /** A dialog lives in its own window, so the activity's picture would not show it. */
    private fun dumpDialog(name: String) {
        ShadowDialog.getLatestDialog()?.window?.decorView?.let { save(it, name) }
    }

    private fun save(view: android.view.View, name: String) {
        val outRoot = System.getenv("HAHO_KID_STUDIO_SHOTS") ?: return
        if (view.width <= 0 || view.height <= 0) return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(outRoot).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
