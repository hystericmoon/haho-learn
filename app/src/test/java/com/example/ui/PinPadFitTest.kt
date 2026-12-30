package com.example.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import com.example.ui.screens.ParentPinGateScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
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

/** A phone on its side is short: the bottom row of the PIN pad must keep its keys and labels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PinPadFitTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun check(fontScale: Float, qualifiers: String, mode: ParentPinMode = ParentPinMode.UNLOCK) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        ParentPinGateScreen(
                            state = ParentUiState(pinMode = mode),
                            onExit = {}, onAppendDigit = {}, onBackspace = {}, onClear = {},
                            onOpenForgotChallenge = {}, onCancelForgotChallenge = {},
                            onSubmitRecoveryAnswer = {}
                        )
                    }
                }
            }
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            val density = composeRule.density.density
            listOf("pin_key_1", "pin_key_clear", "pin_key_0", "pin_key_backspace").forEach { tag ->
                val key = composeRule.onNodeWithTag(tag)
                // Without the reset button below, every key is on screen with no scrolling at all.
                // With the button there, the pad may scroll.
                if (mode == ParentPinMode.FORGOT_CHALLENGE) runCatching { key.performScrollTo() }
                key.assertIsDisplayed()
                val node = key.fetchSemanticsNode()
                // boundsInRoot is what is left after clipping: it must be the whole key.
                assertEquals("$tag is cut off", node.size.height.toFloat(), node.boundsInRoot.height, 1f)
                assertTrue("$tag is under 48dp", node.size.height >= 48f * density - 1f)
            }
            if (mode != ParentPinMode.FORGOT_CHALLENGE) {
                // Nobody should have to type a PIN without seeing how far they are.
                val dots = composeRule.onNodeWithTag("pin_dots_row").fetchSemanticsNode()
                assertEquals("PIN dots are cut off", dots.size.height.toFloat(), dots.boundsInRoot.height, 1f)
            }
            if (mode == ParentPinMode.FORGOT_CHALLENGE) {
                val answer = composeRule.onNodeWithTag("recovery_answer_box").fetchSemanticsNode()
                assertEquals("answer is cut off", answer.size.height.toFloat(), answer.boundsInRoot.height, 1f)
                assertLabel("recovery_submit_button")
            }
            assertLabel("pin_key_0")
            assertLabel("pin_key_clear")
            val icon = composeRule.onNode(
                hasContentDescription("Hapus", substring = true).and(
                    hasTestTag("pin_key_backspace").or(hasAnyAncestor(hasTestTag("pin_key_backspace")))
                ),
                useUnmergedTree = true
            ).fetchSemanticsNode()
            assertEquals("delete icon is cut off", icon.size.height.toFloat(), icon.boundsInRoot.height, 1f)
            assertTrue("delete icon has no height", icon.size.height >= 20f * density)
        } finally {
            scenario.close()
        }
    }

    private fun assertLabel(tag: String) {
        val node = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
                .and(hasAnyAncestor(hasTestTag(tag))),
            useUnmergedTree = true
        ).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertFalse("$tag label overflows", results.first().didOverflowHeight)
        assertEquals("$tag label is cut off", node.size.height.toFloat(), node.boundsInRoot.height, 1f)
    }

    @Test
    fun phoneLandscape() = check(1f, "+w740dp-h360dp-land-xhdpi")

    @Test
    fun phoneLandscapeLargeText() = check(2f, "+w740dp-h360dp-land-xhdpi")

    @Test
    fun narrowestPhoneLandscapeLargeText() = check(2f, "+w720dp-h360dp-land-xhdpi")

    @Test
    fun forgottenPinOnPhoneLandscape() =
        check(2f, "+w740dp-h360dp-land-xhdpi", ParentPinMode.FORGOT_CHALLENGE)
}
