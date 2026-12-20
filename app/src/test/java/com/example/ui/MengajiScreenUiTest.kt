package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.ui.screens.MengajiScreen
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class MengajiScreenUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun maybeSaveScreenshot(scenario: ActivityScenario<ComponentActivity>, filename: String) {
        val outDirPath = System.getenv("MENGAJI_PREVIEW_DIR")
            ?: System.getProperty("mengaji.previewDir")
            ?: return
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
    fun narrowPhoneRendersFullScreenBookPageAndSwitchesMethodInsideParamsPanel() {
        RuntimeEnvironment.setQualifiers("+w360dp-h780dp-port-xxhdpi")
        val spoken = mutableListOf<String>()
        var passed by mutableStateOf(setOf("madaniyyah-01-01"))
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        MengajiScreen(
                            passedPageIds = passed,
                            onExit = {},
                            onSpeakText = { spoken.add(it) },
                            onStopSpeech = {},
                            onMarkPagePassed = { id ->
                                val isNew = id !in passed
                                passed = passed + id
                                isNew
                            }
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("mengaji_top_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_reading_card").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_bottom_bar").assertIsDisplayed()

            // Default track is Qaidah Madaniyyah with slim single-row top bar (method switcher stays hidden when collapsed).
            composeRule.onNodeWithText("Madaniyyah · Bag 1 · Hal 1/2").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_switcher").assertDoesNotExist()

            // Verify reading card fills ~80% of the screen height on narrow phone.
            val screenBounds = composeRule.onNodeWithTag("mengaji_screen").getUnclippedBoundsInRoot()
            val cardBounds = composeRule.onNodeWithTag("mengaji_reading_card").getUnclippedBoundsInRoot()
            val screenHeight = (screenBounds.bottom - screenBounds.top).value
            val cardHeight = (cardBounds.bottom - cardBounds.top).value
            val heightRatio = cardHeight / screenHeight
            assertTrue(
                "Expected full-screen reading card >= 72% of phone height, got ${(heightRatio * 100).toInt()}%",
                heightRatio >= 0.72f
            )

            // Verify 48dp minimum touch targets on key controls.
            val backBounds = composeRule.onNodeWithTag("mengaji_back").getUnclippedBoundsInRoot()
            val pickerBounds = composeRule.onNodeWithTag("mengaji_lesson_picker_pill").getUnclippedBoundsInRoot()
            assertTrue("Back button >= 48dp", (backBounds.bottom - backBounds.top) >= 48.dp)
            assertTrue("Picker pill >= 48dp", (pickerBounds.bottom - pickerBounds.top) >= 48.dp)

            // Verify RTL row layout: tile 0 sits to the RIGHT of tile 1.
            val tile0 = composeRule.onNodeWithTag("mengaji_tile_0_0").getUnclippedBoundsInRoot()
            val tile1 = composeRule.onNodeWithTag("mengaji_tile_0_1").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected RTL tile 0 left (${tile0.left}) > tile 1 left (${tile1.left})",
                tile0.left > tile1.left
            )
            assertTrue("Expected tile touch height >= 48dp", (tile0.bottom - tile0.top) >= 48.dp)

            // Bagian 1 defaults Latin ON -> Latin transliteration is visible.
            composeRule.onNodeWithText("tsaa").assertIsDisplayed()

            // Tap tile 0_0 and verify teacher audio callback fires.
            composeRule.onNodeWithTag("mengaji_tile_0_0").performClick()
            idle()
            assertTrue("Tapping tile should trigger teacher audio", spoken.isNotEmpty())

            maybeSaveScreenshot(scenario, "mengaji_phone_360dp.png")

            // Open Expandable Parameters Panel from top Lesson/Page pill.
            composeRule.onNodeWithTag("mengaji_lesson_picker_pill").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_params_panel").assertIsDisplayed()
            composeRule.onNodeWithText("Mengaji · Qaidah Madaniyyah").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_madaniyyah").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_nooraniyyah").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_pokok_bahasan_card").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_params_latin_switch").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "mengaji_phone_360dp_params.png")

            // Select Bagian 6 in Madaniyyah (Latin defaults OFF for 6+), then pick page 1.
            composeRule.onNodeWithTag("mengaji_lesson_6").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_page_madaniyyah-06-01").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_params_panel").assertDoesNotExist()
            composeRule.onNodeWithText("Madaniyyah · Bag 6 · Hal 1/3").assertIsDisplayed()
            composeRule.onNodeWithText("ban").assertDoesNotExist()

            // Re-open Parameters Panel and switch to Qaidah Nooraniyyah.
            composeRule.onNodeWithTag("mengaji_lesson_picker_pill").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_method_nooraniyyah").performClick()
            idle()
            composeRule.onNodeWithText("Mengaji · Qaidah Nooraniyyah").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_lesson_17").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_params_close_btn").performClick()
            idle()
            composeRule.onNodeWithText("Nooraniyyah · Pel 1 · Hal 1/2").assertIsDisplayed()
            composeRule.onNodeWithText("tsaa").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "mengaji_phone_360dp_noor.png")

            // Open Expandable Tools Tray from bottom Alat button.
            composeRule.onNodeWithTag("mengaji_tools_toggle_btn").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_tools_tray").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_tools_record_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_playback_btn").assertIsDisplayed()
            if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                composeRule.onNodeWithTag("mengaji_teacher_btn").assertIsDisplayed()
                composeRule.onNodeWithTag("mengaji_play_row_btn").assertIsDisplayed()
                composeRule.onNodeWithTag("mengaji_play_sequence_btn").assertIsDisplayed()
            }
            composeRule.onNodeWithTag("mengaji_repeat_btn").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "mengaji_phone_360dp_tools.png")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun tabletLandscapeRendersFullWidthReadingPageAndSwitchesTracksInsideParamsPanel() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h768dp-land-xhdpi")
        var passed by mutableStateOf(emptySet<String>())
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        MengajiScreen(
                            passedPageIds = passed,
                            onExit = {},
                            onSpeakText = {},
                            onStopSpeech = {},
                            onMarkPagePassed = { id ->
                                val isNew = id !in passed
                                passed = passed + id
                                isNew
                            }
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("mengaji_top_bar").assertIsDisplayed()
            composeRule.onNodeWithText("Mengaji · Qaidah Madaniyyah").assertIsDisplayed()
            composeRule.onNodeWithText("Madaniyyah · Bag 1 · Hal 1/2").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_reading_card").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_bottom_bar").assertIsDisplayed()

            // Verify reading card fills full width and ~80% height on 1024x768 tablet landscape.
            val screenBounds = composeRule.onNodeWithTag("mengaji_screen").getUnclippedBoundsInRoot()
            val cardBounds = composeRule.onNodeWithTag("mengaji_reading_card").getUnclippedBoundsInRoot()
            val screenWidth = (screenBounds.right - screenBounds.left).value
            val screenHeight = (screenBounds.bottom - screenBounds.top).value
            val cardWidth = (cardBounds.right - cardBounds.left).value
            val cardHeight = (cardBounds.bottom - cardBounds.top).value
            assertTrue(
                "Expected full-width reading card >= 88% of tablet width, got ${(cardWidth / screenWidth * 100).toInt()}%",
                cardWidth / screenWidth >= 0.88f
            )
            assertTrue(
                "Expected full-screen reading card >= 72% of tablet height, got ${(cardHeight / screenHeight * 100).toInt()}%",
                cardHeight / screenHeight >= 0.72f
            )

            // Verify Parameters panel and Tools tray are collapsed by default.
            composeRule.onNodeWithTag("mengaji_tools_tray").assertDoesNotExist()
            composeRule.onNodeWithTag("mengaji_params_panel").assertDoesNotExist()
            composeRule.onNodeWithTag("mengaji_method_switcher").assertDoesNotExist()

            // Verify RTL tile order on tablet.
            val tile0 = composeRule.onNodeWithTag("mengaji_tile_0_0").getUnclippedBoundsInRoot()
            val tile1 = composeRule.onNodeWithTag("mengaji_tile_0_1").getUnclippedBoundsInRoot()
            assertTrue("Expected RTL order on tablet", tile0.left > tile1.left)

            // Mark page passed from docked bottom bar.
            composeRule.onNodeWithTag("mengaji_pass_btn").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_passed_banner").assertIsDisplayed()
            assertTrue("madaniyyah-01-01" in passed)

            maybeSaveScreenshot(scenario, "mengaji_tablet_1024x768.png")

            // Navigate to next page via bottom bar [Hal ›].
            composeRule.onNodeWithTag("mengaji_next_page_btn").performClick()
            idle()
            composeRule.onNodeWithText("Madaniyyah · Bag 1 · Hal 2/2").assertIsDisplayed()

            // Open Parameters Panel, verify Bagian 13 exists, then switch to Qaidah Nooraniyyah.
            composeRule.onNodeWithTag("mengaji_lesson_picker_pill").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_params_panel").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_madaniyyah").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_nooraniyyah").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_lesson_13").performScrollTo().assertIsDisplayed()
            maybeSaveScreenshot(scenario, "mengaji_tablet_1024x768_params.png")

            composeRule.onNodeWithTag("mengaji_method_nooraniyyah").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_lesson_17").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_params_close_btn").performClick()
            idle()
            composeRule.onNodeWithText("Mengaji · Qaidah Nooraniyyah").assertIsDisplayed()
            composeRule.onNodeWithText("Nooraniyyah · Pel 1 · Hal 1/2").assertIsDisplayed()

            // Open Tools tray.
            composeRule.onNodeWithTag("mengaji_tools_toggle_btn").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_tools_tray").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "mengaji_tablet_1024x768_tools.png")
        } finally {
            scenario.close()
        }
    }
}
