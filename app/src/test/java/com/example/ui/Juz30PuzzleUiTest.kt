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
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.Juz30Catalog
import com.example.data.Juz30PuzzleEngine
import com.example.data.Juz30Round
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
class Juz30PuzzleUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun maybeSaveScreenshot(scenario: ActivityScenario<ComponentActivity>, filename: String) {
        val outDirPath = System.getenv("JUZ30_PREVIEW_DIR")
            ?: System.getProperty("juz30.previewDir")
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
    fun phonePortraitSwitchesToJuz30MapOpensStagePickerAndGameplay() {
        RuntimeEnvironment.setQualifiers("+w360dp-h780dp-port-xxhdpi")
        var stageStars by mutableStateOf(
            mapOf(
                Juz30PuzzleEngine.stageId(108, 1) to 3,
                Juz30PuzzleEngine.stageId(112, 1) to 2
            )
        )
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        MengajiScreen(
                            passedPageIds = emptySet(),
                            juz30StageStars = stageStars,
                            onExit = {},
                            onSpeakText = {},
                            onStopSpeech = {},
                            onMarkPagePassed = { false },
                            onSaveJuz30StageResult = { stageId, stars ->
                                val isNew = (stageStars[stageId] ?: 0) == 0
                                stageStars = stageStars + (stageId to maxOf(stageStars[stageId] ?: 0, stars))
                                isNew
                            }
                        )
                    }
                }
            }
            idle()

            // Switch from Qaidah to Puzzle Juz 30 via mode switcher pill
            val juz30Tab = composeRule.onNodeWithTag("mengaji_mode_juz30")
            juz30Tab.assertIsDisplayed()
            val tabBounds = juz30Tab.getUnclippedBoundsInRoot()
            assertTrue("Puzzle Juz 30 pill >= 48dp", (tabBounds.bottom - tabBounds.top) >= 48.dp)
            juz30Tab.performClick()
            idle()

            composeRule.onNodeWithTag("juz30_map_root").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_island_banner").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_star_counter").assertIsDisplayed()
            composeRule.onNodeWithText("5 / 111 Bintang").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_sort_shortest_first").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_sort_surah_order").assertIsDisplayed()

            maybeSaveScreenshot(scenario, "juz30_phone_map.png")

            // Switch sort to Urutan Surah (An-Naba 78 appears first) and open multi-stage picker sheet
            composeRule.onNodeWithTag("juz30_sort_surah_order").performClick()
            idle()
            composeRule.onNodeWithTag("juz30_surah_grid")
                .performScrollToNode(hasTestTag("juz30_surah_card_78"))
            idle()
            composeRule.onNodeWithTag("juz30_surah_card_78").performClick()
            idle()

            composeRule.onNodeWithTag("juz30_stage_picker_sheet").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_stage_item_1").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "juz30_phone_picker.png")

            // Launch stage 1 of An-Naba
            composeRule.onNodeWithTag("juz30_stage_item_1").performClick()
            idle()

            composeRule.onNodeWithTag("juz30_gameplay_root").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_gameplay_top_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_prompt_card").assertIsDisplayed()

            // Verify touch targets >= 48dp on top bar speaker & hint buttons
            val speakerBounds = composeRule.onNodeWithTag("juz30_qari_speaker_btn").getUnclippedBoundsInRoot()
            val hintBounds = composeRule.onNodeWithTag("juz30_hint_btn").getUnclippedBoundsInRoot()
            assertTrue("Qari speaker button >= 48dp", (speakerBounds.bottom - speakerBounds.top) >= 48.dp)
            assertTrue("Hint button >= 48dp", (hintBounds.bottom - hintBounds.top) >= 48.dp)

            // Toggle hint card on to show Latin + Kemenag Indonesian meaning
            composeRule.onNodeWithTag("juz30_hint_btn").performClick()
            idle()
            composeRule.onNodeWithTag("juz30_hint_card").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "juz30_phone_play.png")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun phoneLandscapeRendersCompactMapAndTwoColumnGameplayBoard() {
        RuntimeEnvironment.setQualifiers("+w780dp-h360dp-land-xxhdpi")
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        MengajiScreen(
                            passedPageIds = emptySet(),
                            juz30StageStars = mapOf(Juz30PuzzleEngine.stageId(108, 1) to 3),
                            onExit = {},
                            onSpeakText = {},
                            onStopSpeech = {},
                            onMarkPagePassed = { false },
                            onSaveJuz30StageResult = { _, _ -> true }
                        )
                    }
                }
            }
            idle()

            // In phoneLandscape Qaidah mode, inline top-bar pill switches directly to Puzzle Juz 30
            composeRule.onNodeWithTag("mengaji_mode_juz30").assertIsDisplayed().performClick()
            idle()

            composeRule.onNodeWithTag("juz30_map_root").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_surah_card_108").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "juz30_phone_land_map.png")

            // Open Al-Kautsar (108, 1 stage) directly into 2-column landscape gameplay board
            composeRule.onNodeWithTag("juz30_surah_card_108").performClick()
            idle()

            composeRule.onNodeWithTag("juz30_gameplay_root").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_prompt_card").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_hint_btn").performClick()
            idle()
            composeRule.onNodeWithTag("juz30_hint_card").assertIsDisplayed()

            // Verify prompt card sits inside screen bounds (no clipping outside 360dp height)
            val rootBounds = composeRule.onNodeWithTag("juz30_gameplay_root").getUnclippedBoundsInRoot()
            val promptBounds = composeRule.onNodeWithTag("juz30_prompt_card").getUnclippedBoundsInRoot()
            assertTrue(
                "Prompt card fits inside phone landscape height",
                promptBounds.bottom <= rootBounds.bottom + 2.dp
            )

            maybeSaveScreenshot(scenario, "juz30_phone_land_play.png")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun tabletLandscapeCompletesAlKautsarStageAndShowsThreeStarCelebration() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h768dp-land-xhdpi")
        var stageStars by mutableStateOf<Map<String, Int>>(emptyMap())
        var awardedBonus = false
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        MengajiScreen(
                            passedPageIds = emptySet(),
                            juz30StageStars = stageStars,
                            onExit = {},
                            onSpeakText = {},
                            onStopSpeech = {},
                            onMarkPagePassed = { false },
                            onSaveJuz30StageResult = { stageId, stars ->
                                val isNew = (stageStars[stageId] ?: 0) == 0
                                stageStars = stageStars + (stageId to maxOf(stageStars[stageId] ?: 0, stars))
                                if (isNew) awardedBonus = true
                                isNew
                            }
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("mengaji_mode_juz30").assertIsDisplayed().performClick()
            idle()

            composeRule.onNodeWithTag("juz30_map_root").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_surah_card_108").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "juz30_tablet_map.png")

            // Start Al-Kautsar (Surah 108, stage 1, seed = 108 * 10000 + 1 * 100 + 1 = 1080101)
            composeRule.onNodeWithTag("juz30_surah_card_108").performClick()
            idle()
            composeRule.onNodeWithTag("juz30_gameplay_root").assertIsDisplayed()
            maybeSaveScreenshot(scenario, "juz30_tablet_play.png")

            // Deterministically solve all rounds of Al-Kautsar stage 1 to verify full flow + celebration summary
            val allSurahs = Juz30Catalog.loadSurahs(RuntimeEnvironment.getApplication())
            val alKautsar = allSurahs.first { it.number == 108 }
            val stage1 = Juz30PuzzleEngine.buildStages(alKautsar).first()
            val rounds = Juz30PuzzleEngine.generateStageRounds(
                stage = stage1,
                surah = alKautsar,
                allSurahs = allSurahs,
                seed = 108L * 10000L + 1L * 100L + 1L
            )

            for (round in rounds) {
                when (round) {
                    is Juz30Round.FillBlanks -> {
                        val usedBlockIndices = mutableSetOf<Int>()
                        for (blankIdx in round.blankIndices) {
                            val expectedNorm = Juz30PuzzleEngine.normalizeArabic(round.words[blankIdx])
                            val blockIdx = round.wordBank.indexOfFirst { idxChoice ->
                                idxChoice.normalized == expectedNorm
                            }.let { firstMatch ->
                                if (firstMatch !in usedBlockIndices) {
                                    firstMatch
                                } else {
                                    round.wordBank.indices.first { idx ->
                                        idx !in usedBlockIndices && round.wordBank[idx].normalized == expectedNorm
                                    }
                                }
                            }
                            usedBlockIndices.add(blockIdx)
                            composeRule.onNodeWithTag("juz30_word_block_$blockIdx").performClick()
                            idle()
                        }
                    }

                    is Juz30Round.ContinueAyah -> {
                        val correctIdx = round.choices.indexOfFirst { it.isCorrect }
                        composeRule.onNodeWithTag("juz30_choice_$correctIdx").performClick()
                        idle()
                    }

                    is Juz30Round.MissingAyah -> {
                        val correctIdx = round.choices.indexOfFirst { it.isCorrect }
                        composeRule.onNodeWithTag("juz30_choice_$correctIdx").performClick()
                        idle()
                    }
                }
                // Advance the 650ms auto-advance delay to the next round (or celebration)
                composeRule.mainClock.advanceTimeBy(900L)
                idle()
            }

            composeRule.onNodeWithTag("juz30_celebration_summary").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_bonus_star_badge").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_replay_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("juz30_back_to_map_btn").assertIsDisplayed()
            assertTrue("First stage completion should award +1 Haho bonus star", awardedBonus)
            assertTrue(
                "Best stars (3) should be saved for stage 108-1",
                stageStars[Juz30PuzzleEngine.stageId(108, 1)] == 3
            )

            maybeSaveScreenshot(scenario, "juz30_tablet_celebration.png")

            // Verify returning to map shows updated star total (3 / 111 Bintang)
            composeRule.onNodeWithTag("juz30_back_to_map_btn").performClick()
            idle()
            composeRule.onNodeWithTag("juz30_map_root").assertIsDisplayed()
            composeRule.onNodeWithText("3 / 111 Bintang").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }
}
