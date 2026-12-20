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
    fun narrowPhoneRendersTwoRowHeaderAndRtlReadingTiles() {
        RuntimeEnvironment.setQualifiers("+w360dp-h780dp-port-xxhdpi")
        val spoken = mutableListOf<String>()
        var passed by mutableStateOf(setOf("iqra-1-01"))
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

            composeRule.onNodeWithTag("mengaji_header_compact").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_iqra").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_method_ummi").assertIsDisplayed()

            // Verify 2-row header on 360dp phone: method pill sits cleanly below back button.
            val backBounds = composeRule.onNodeWithTag("mengaji_back").getUnclippedBoundsInRoot()
            val methodBounds = composeRule.onNodeWithTag("mengaji_method_iqra").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected compact phone method pill (${methodBounds.top}) below back button (${backBounds.bottom})",
                methodBounds.top >= backBounds.bottom
            )

            // Verify RTL row layout: first tile (index 0) sits to the RIGHT of second tile (index 1).
            val tile0 = composeRule.onNodeWithTag("mengaji_tile_0_0").getUnclippedBoundsInRoot()
            val tile1 = composeRule.onNodeWithTag("mengaji_tile_0_1").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected RTL tile 0 left (${tile0.left}) > tile 1 left (${tile1.left})",
                tile0.left > tile1.left
            )
            assertTrue("Expected tile touch height >= 48dp", (tile0.bottom - tile0.top) >= 48.dp)

            // Tap a tile and verify teacher audio callback fires.
            composeRule.onNodeWithTag("mengaji_tile_0_0").performClick()
            idle()
            assertTrue("Tapping tile should trigger teacher audio", spoken.isNotEmpty())

            maybeSaveScreenshot(scenario, "mengaji_phone_360dp.png")

            // Scroll down to verify Record & Compare + Stamp Footer controls render cleanly.
            composeRule.onNodeWithTag("mengaji_record_btn").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_pass_btn").performScrollTo().assertIsDisplayed()
            idle()
            maybeSaveScreenshot(scenario, "mengaji_phone_360dp_bottom.png")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun tabletLandscapeRendersSingleRowHeaderAndSplitStudio() {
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

            composeRule.onNodeWithTag("mengaji_header_wide").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_reading_card").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_record_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("mengaji_stamp_footer").assertIsDisplayed()

            // Verify 1-row header on 1024dp tablet: method pill sits beside back button on same row.
            val backBounds = composeRule.onNodeWithTag("mengaji_back").getUnclippedBoundsInRoot()
            val methodBounds = composeRule.onNodeWithTag("mengaji_method_iqra").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected tablet method pill on same row as back button",
                methodBounds.top < backBounds.bottom && methodBounds.left > backBounds.right
            )

            // Verify split layout: record card sits to the right of reading card.
            val readingBounds = composeRule.onNodeWithTag("mengaji_reading_card").getUnclippedBoundsInRoot()
            val recordBounds = composeRule.onNodeWithTag("mengaji_record_bar").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected tablet split layout with record bar (${recordBounds.left}) right of reading card (${readingBounds.right})",
                recordBounds.left >= readingBounds.right
            )

            // Verify RTL tile order on tablet.
            val tile0 = composeRule.onNodeWithTag("mengaji_tile_0_0").getUnclippedBoundsInRoot()
            val tile1 = composeRule.onNodeWithTag("mengaji_tile_0_1").getUnclippedBoundsInRoot()
            assertTrue("Expected RTL order on tablet", tile0.left > tile1.left)

            // Tap tile 0_0 and mark page passed.
            composeRule.onNodeWithTag("mengaji_tile_0_0").performClick()
            composeRule.onNodeWithTag("mengaji_pass_btn").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_passed_banner").assertIsDisplayed()
            assertTrue("iqra-1-01" in passed)

            maybeSaveScreenshot(scenario, "mengaji_tablet_1024x768.png")

            // Switch to Ummi 1-6 and Jilid 3 (Latin defaults OFF for Jilid 3-6).
            composeRule.onNodeWithTag("mengaji_method_ummi").performClick()
            idle()
            composeRule.onNodeWithTag("mengaji_jilid_3").performClick()
            idle()
            composeRule.onNodeWithText("Tampilkan Latin").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }
}
