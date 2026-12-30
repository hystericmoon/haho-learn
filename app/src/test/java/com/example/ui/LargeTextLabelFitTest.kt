package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.local.ChildProfileEntity
import com.example.ui.components.ChildProfileDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertFalse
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

/**
 * With the device's text at 200%, no label on a tab or in the child sheet may be cut off.
 * Set HAHO_LARGE_TEXT_SHOTS to a folder to also get pictures.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class LargeTextLabelFitTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val rooms = listOf("today", "subjects", "studio", "mystuff")

    private val profiles = listOf(
        ChildProfileEntity(id = 1L, name = "Hamid", selectedKelas = 1),
        ChildProfileEntity(id = 2L, name = "Aisyah", selectedKelas = 5, schoolType = "swasta_islam")
    )

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun show(
        qualifiers: String,
        content: @Composable () -> Unit,
        block: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(2f)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { it.setContent { HahoLearnTheme { content() } } }
            idle()
            block(scenario)
        } finally {
            scenario.close()
        }
    }

    /** Every text under [tag] is shown whole: nothing hidden, no "...", no word cut in two. */
    private fun assertWholeLabels(tag: String, skip: String? = null) {
        var matcher = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
            .and(hasAnyAncestor(hasTestTag(tag)))
        if (skip != null) matcher = matcher.and(hasAnyAncestor(hasTestTag(skip)).not())
        val nodes = composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("no text under $tag", nodes.isNotEmpty())
        nodes.forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val result = results.first()
            val text = result.layoutInput.text.text
            // Not hasVisualOverflow: its width half is also true for a short text that simply takes
            // less than the room it was offered. The lines themselves must fit inside the box.
            assertFalse("$tag '$text' overflows in height", result.didOverflowHeight)
            for (line in 0 until result.lineCount) {
                val drawn = result.getLineRight(line) - result.getLineLeft(line)
                assertTrue("$tag '$text' is wider than its box", drawn <= result.size.width + 1f)
            }
            for (line in 0 until result.lineCount) {
                assertFalse("$tag '$text' ellipsized", result.isLineEllipsized(line))
                val end = result.getLineEnd(line)
                if (end < text.length) {
                    assertTrue(
                        "$tag '$text' breaks inside a word",
                        text[end - 1].isWhitespace() || text[end].isWhitespace() || text[end - 1] in "-/"
                    )
                }
            }
            assertTrue("$tag '$text' was cut off", result.getLineEnd(result.lineCount - 1) >= text.length)
        }
    }

    private fun checkNav(name: String, qualifiers: String) = show(
        qualifiers,
        {
            HomeScreen(
                state = HomeUiState(
                    screen = AppScreen.HOME,
                    activeChildId = 1L,
                    activeChildName = "Hamid",
                    selectedKelas = 1,
                    activeFase = "A",
                    childProfiles = profiles
                ),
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
                onCreateChild = { _, _, _, _ -> },
                onDeleteChild = {},
                onOpenKidStudio = {}
            )
        }
    ) { scenario ->
        // Every tab is checked both as the chosen one (heavier type) and as one of the others.
        rooms.forEach { chosen ->
            composeRule.onNodeWithTag("schoolbag_nav_$chosen").performClick()
            idle()
            rooms.forEach { room ->
                composeRule.onNodeWithTag("schoolbag_nav_$room")
                    .assertHeightIsAtLeast(48.dp)
                    .assertWidthIsAtLeast(48.dp)
                assertWholeLabels("schoolbag_nav_$room")
            }
            dump(scenario.decorView(), "nav-$name-$chosen")
        }
        assertWholeLabels("profile_switcher_pill")
    }

    private fun checkProfileSheet(name: String, qualifiers: String) = show(
        qualifiers,
        {
            ChildProfileDialog(
                profiles = profiles,
                activeChildId = 1L,
                onDismiss = {},
                onSwitchChild = {},
                onCreateChild = { _, _, _, _ -> },
                onDeleteChild = {},
                onChangeGrade = {},
                onOpenKidStudio = {}
            )
        }
    ) {
        assertWholeLabels("child_profile_dialog")
        composeRule.onNodeWithTag("open_kid_studio_from_profile").assertHeightIsAtLeast(64.dp)
        dumpDialog("sheet-$name")
        composeRule.onNodeWithTag("open_add_child_form").performScrollTo().performClick()
        idle()
        // The name field is one line that scrolls sideways while typing.
        assertWholeLabels("child_profile_dialog", skip = "new_child_name_input")
        composeRule.onNodeWithTag("save_new_child_button").performScrollTo().assertHeightIsAtLeast(48.dp)
        dumpDialog("sheet-add-$name")
    }

    @Test
    fun navOnPhone() = checkNav("phone", "+w360dp-h740dp-port-xhdpi")

    @Test
    fun navOnPhoneLandscape() = checkNav("phone-land", "+w740dp-h360dp-land-xhdpi")

    @Test
    fun navOnTablet() = checkNav("tablet", "+w800dp-h1280dp-port-mdpi")

    @Test
    fun navOnTabletLandscape() = checkNav("tablet-land", "+w1280dp-h800dp-land-mdpi")

    @Test
    fun profileSheetOnPhone() = checkProfileSheet("phone", "+w360dp-h740dp-port-xhdpi")

    @Test
    fun profileSheetOnPhoneLandscape() = checkProfileSheet("phone-land", "+w740dp-h360dp-land-xhdpi")

    @Test
    fun profileSheetOnTablet() = checkProfileSheet("tablet", "+w800dp-h1280dp-port-mdpi")

    @Test
    fun profileSheetOnTabletLandscape() = checkProfileSheet("tablet-land", "+w1280dp-h800dp-land-mdpi")

    private fun ActivityScenario<ComponentActivity>.decorView(): android.view.View {
        lateinit var view: android.view.View
        onActivity { view = it.window.decorView }
        return view
    }

    /** A dialog lives in its own window, so the activity's picture would not show it. */
    private fun dumpDialog(name: String) {
        ShadowDialog.getLatestDialog()?.window?.decorView?.let { dump(it, name) }
    }

    private fun dump(view: android.view.View, name: String) {
        val outRoot = System.getenv("HAHO_LARGE_TEXT_SHOTS") ?: return
        if (view.width <= 0 || view.height <= 0) return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(outRoot).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
