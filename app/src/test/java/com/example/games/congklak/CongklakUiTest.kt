package com.example.games.congklak

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import com.example.data.SusunBatikPlayState
import com.example.ui.screens.StudioRoom
import com.example.ui.theme.HahoLearnTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class CongklakUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val renderDir: File by lazy {
        File("build/congklak_renders").apply { mkdirs() }
    }

    @After
    fun drainMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private class Host(initial: CongklakSave = CongklakSave()) {
        var save by mutableStateOf(initial)
        var started = 0
        var finished = 0
        var exits = 0
        val sounds = mutableListOf<CongklakSound>()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun advance(millis: Long) {
        val step = 50L
        val count = (millis / step).toInt().coerceAtLeast(1)
        repeat(count) {
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(step)
        }
    }

    @Composable
    private fun Game(
        host: Host,
        reducedMotion: Boolean = true,
        canStartRound: Boolean = true,
        startInCollection: Boolean = false,
        dailyLimitReached: Boolean = false,
        fontScale: Float = 1f
    ) {
        val current = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(current.density, fontScale)) {
            HahoLearnTheme {
                CongklakGame(
                    save = host.save,
                    onSave = { host.save = it },
                    onGameFinished = { host.finished++ },
                    onExit = { host.exits++ },
                    onSound = { host.sounds += it },
                    reducedMotion = reducedMotion,
                    canStartRound = canStartRound,
                    onRoundStarted = { host.started++ },
                    startInCollection = startInCollection,
                    dailyLimitReached = dailyLimitReached
                )
            }
        }
    }

    private fun play(
        qualifiers: String = "w360dp-h780dp-xhdpi",
        content: @Composable () -> Unit,
        test: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { it.setContent { content() } }
            idle()
            test(scenario)
        }
    }

    private fun boundsInRoot(tag: String): Rect =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun exists(tag: String): Boolean =
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun capturePng(scenario: ActivityScenario<ComponentActivity>, fileName: String) {
        scenario.onActivity { activity ->
            val root = activity.window.decorView
            if (root.width > 0 && root.height > 0) {
                val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(bmp))
                File(renderDir, fileName).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            }
        }
    }

    // --- 1. Touch Safety Tests (required by PROMPT.md) ---

    @Test
    fun twoFingersDownAtOnce_choosesOnlyFirstHole() {
        val initial = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.TWO_PLAYER,
            difficulty = CongklakDifficulty.EASY
        )
        val host = Host(CongklakSave(activeGame = initial, hasPlayedOnce = true))
        play("w780dp-h360dp-land-xhdpi", { Game(host, reducedMotion = false) }) {
            val canvasBounds = boundsInRoot("cgk_board_canvas")
            val hole0Center = boundsInRoot("cgk_hole_0").center - canvasBounds.topLeft
            val hole1Center = boundsInRoot("cgk_hole_1").center - canvasBounds.topLeft

            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithTag("cgk_board_canvas").performTouchInput {
                down(0, hole0Center)
                down(1, hole1Center)
                up(1)
                up(0)
            }
            advance(100L)

            val expected = CongklakEngine.playMove(initial, 0)!!.finalState
            assertEquals(1, host.save.activeGame?.movesPlayed)
            assertEquals(expected.pits, host.save.activeGame?.pits)
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun tapWhileSeedsMove_isIgnoredAndNotQueued() {
        val initial = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.TWO_PLAYER,
            difficulty = CongklakDifficulty.EASY
        )
        // Hole 1 on SMALL has 4 seeds -> drops into 2, 3, 4, 5 (Player 1 store) -> extra turn!
        val expectedAfterHole1 = CongklakEngine.playMove(initial, 1)!!.finalState
        assertEquals(CongklakPlayer.PLAYER_1, expectedAfterHole1.currentPlayer)

        val host = Host(CongklakSave(activeGame = initial, hasPlayedOnce = true))
        play("w780dp-h360dp-land-xhdpi", { Game(host, reducedMotion = false) }) {
            val canvasBounds = boundsInRoot("cgk_board_canvas")
            val hole1Center = boundsInRoot("cgk_hole_1").center - canvasBounds.topLeft
            val hole2Center = boundsInRoot("cgk_hole_2").center - canvasBounds.topLeft

            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithTag("cgk_board_canvas").performTouchInput {
                down(0, hole1Center)
                up(0)
            }
            // Mid-animation: tap hole 2 while seeds are still moving
            advance(180L)
            composeRule.onNodeWithTag("cgk_board_canvas").performTouchInput {
                down(0, hole2Center)
                up(0)
            }
            // Let the animation finish completely
            advance(2500L)
            composeRule.mainClock.autoAdvance = true
            idle()

            // Still only 1 move played — hole 2 was ignored and NOT queued after the animation!
            assertEquals(1, host.save.activeGame?.movesPlayed)
            assertEquals(expectedAfterHole1.pits, host.save.activeGame?.pits)

            // Now that the board is idle, tapping hole 2 DOES work (extra turn works cleanly!)
            composeRule.onNodeWithTag("cgk_board_canvas").performTouchInput {
                down(0, hole2Center)
                up(0)
            }
            idle()
            assertEquals(2, host.save.activeGame?.movesPlayed)
        }
    }

    @Test
    fun exitMidAnimation_savesExactFinishedResultOnce_andResumeContinuesCleanly() {
        val initial = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.TWO_PLAYER,
            difficulty = CongklakDifficulty.EASY
        )
        val expectedAfterMove = CongklakEngine.playMove(initial, 0)!!.finalState

        val host = Host(CongklakSave(activeGame = initial, hasPlayedOnce = true))
        play("w780dp-h360dp-land-xhdpi", { Game(host, reducedMotion = false) }) { scenario ->
            val canvasBounds = boundsInRoot("cgk_board_canvas")
            val hole0Center = boundsInRoot("cgk_hole_0").center - canvasBounds.topLeft

            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithTag("cgk_board_canvas").performTouchInput {
                down(0, hole0Center)
                up(0)
            }
            // Leave mid-animation!
            advance(150L)
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            composeRule.mainClock.autoAdvance = true
            idle()

            assertEquals(1, host.exits)
            val savedMid = host.save.activeGame
            assertNotNull(savedMid)
            assertEquals(expectedAfterMove.pits, savedMid!!.pits)
            assertEquals(initial.boardSize.totalSeeds, savedMid.pits.sum())
        }

        // Re-open with that saved state: skips Start and continues from exact finished move!
        val reopenedHost = Host(host.save)
        play("w780dp-h360dp-land-xhdpi", { Game(reopenedHost, reducedMotion = true, canStartRound = false) }) {
            composeRule.onNodeWithTag("cgk_play_screen").assertIsDisplayed()
            assertFalse(exists("cgk_start_screen"))
            assertEquals(0, reopenedHost.started)
            assertEquals(expectedAfterMove.pits, reopenedHost.save.activeGame?.pits)
        }
    }

    @Test
    fun motionController_stopsFrameLoopDuringHintRestGap() {
        val controller = CongklakMotionController()
        controller.reducedMotion = false
        controller.startHint(0)
        assertTrue(controller.needsFrameLoop)
        assertTrue(controller.hintVisible)
        // Advance past the 1100ms pulse into the 6-second rest gap
        repeat(25) { idx ->
            controller.advanceFrame(50f, (idx + 1) * 50L)
        }
        assertFalse("Hint must hide during the 6s rest gap", controller.hintVisible)
        assertFalse("Frame loop must stop during the 6s rest gap", controller.needsFrameLoop)
    }

    // --- 2. Start / Gate / Collection / Finished Flow ---

    @Test
    fun canStartRoundFalse_showsTicketOrTomorrowMessage() {
        val host1 = Host(CongklakSave())
        play("w360dp-h780dp-xhdpi", { Game(host1, canStartRound = false, dailyLimitReached = false) }) {
            composeRule.onNodeWithText(CongklakStrings.NEED_TICKET).assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_play_btn").performClick()
            idle()
            assertEquals(0, host1.started)
            assertTrue(exists("cgk_start_screen"))
        }

        val host2 = Host(CongklakSave())
        play("w360dp-h780dp-xhdpi", { Game(host2, canStartRound = false, dailyLimitReached = true) }) {
            composeRule.onNodeWithText(CongklakStrings.PLAY_AGAIN_TOMORROW).assertIsDisplayed()
        }
    }

    @Test
    fun finishingAGame_unlocksNextSeedSet_andNeverAutoStartsAnother() {
        // Construct a 1-move-to-finish board on SMALL (total 40 seeds: P1 hole 4 has 1, store 24, P2 store 15)
        val pits = MutableList(12) { 0 }
        pits[4] = 1
        pits[5] = 24
        pits[11] = 15
        val nearEnd = CongklakGameState(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.VS_HAHO,
            difficulty = CongklakDifficulty.EASY,
            pits = pits,
            currentPlayer = CongklakPlayer.PLAYER_1,
            movesPlayed = 10
        )
        val host = Host(CongklakSave(activeGame = nearEnd))
        play("w1024dp-h768dp-land-mdpi", { Game(host, reducedMotion = true) }) { scenario ->
            composeRule.onNodeWithTag("cgk_hole_4").performSemanticsAction(SemanticsActions.OnClick)
            idle()

            composeRule.onNodeWithTag("cgk_finished_screen").assertIsDisplayed()
            composeRule.onNodeWithText(CongklakStrings.WIN_YOU).assertIsDisplayed()
            composeRule.onNodeWithText(CongklakStrings.newSeedUnlocked(CongklakSeedSet.KERANG.displayName)).assertIsDisplayed()
            assertEquals(1, host.finished)
            assertNull(host.save.activeGame)
            assertTrue(CongklakSeedSet.KERANG.id in host.save.unlockedSeedIds)

            capturePng(scenario, "finished_tablet_1024x768.png")

            // Open Koleksi Biji from Finished screen and select newly unlocked Kerang!
            composeRule.onNodeWithTag("cgk_finish_collection_btn").performClick()
            idle()
            composeRule.onNodeWithTag("cgk_collection_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_seed_card_kerang").performClick()
            idle()
            assertEquals(CongklakSeedSet.KERANG.id, host.save.selectedSeedId)
            capturePng(scenario, "collection_tablet_1024x768.png")
        }
    }

    @Test
    fun talkBack_describesHolesAndStoresInIndonesian() {
        val initial = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.VS_HAHO,
            difficulty = CongklakDifficulty.EASY
        )
        val host = Host(CongklakSave(activeGame = initial))
        play("w360dp-h780dp-xhdpi", { Game(host, reducedMotion = true) }) {
            composeRule.onNodeWithContentDescription("Lubangmu nomor 1, 4 biji").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Lumbungmu, 0 biji").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Lumbung Haho, 0 biji").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_hole_0").performSemanticsAction(SemanticsActions.OnClick)
            idle()
            assertEquals(1, host.save.activeGame?.movesPlayed)
        }
    }

    // --- 3. Layout, Touch-Target Size, Font Scale 1.3 & Visual PNG Renders ---

    @Test
    fun renderStartScreens_acrossAllOrientationsAndLargeFont() {
        val host = Host(CongklakSave(unlockedSeedIds = setOf("sawo", "kerang", "kerikil"), hasPlayedOnce = true))
        play("w360dp-h780dp-xhdpi", { Game(host) }) { scenario ->
            composeRule.onNodeWithTag("cgk_start_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_play_btn").assertIsDisplayed()
            capturePng(scenario, "start_phone_port_360x780.png")
        }
        play("w360dp-h780dp-xhdpi", { Game(host, fontScale = 1.3f) }) { scenario ->
            composeRule.onNodeWithTag("cgk_start_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_play_btn").performScrollTo().assertIsDisplayed()
            capturePng(scenario, "start_phone_port_font130_360x780.png")
        }
        play("w780dp-h360dp-land-xhdpi", { Game(host) }) { scenario ->
            composeRule.onNodeWithTag("cgk_start_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_play_btn").assertIsDisplayed()
            capturePng(scenario, "start_phone_land_780x360.png")
        }
        play("w1024dp-h768dp-land-mdpi", { Game(host) }) { scenario ->
            composeRule.onNodeWithTag("cgk_start_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_play_btn").assertIsDisplayed()
            capturePng(scenario, "start_tablet_land_1024x768.png")
        }
    }

    @Test
    fun renderPlayScreens_andVerifyTouchTargetsAtLeast56dp() {
        val smallGame = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.VS_HAHO,
            difficulty = CongklakDifficulty.EASY
        )
        val largeGame = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.LARGE,
            mode = CongklakMode.VS_HAHO,
            difficulty = CongklakDifficulty.MEDIUM
        )
        // Hole 0 on SMALL has 4 seeds -> drops into 1, 2, 3, 4 (non-empty -> relay!) or let's pick a clean P2 turn state
        val berduaP2 = CongklakGameState(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.TWO_PLAYER,
            difficulty = CongklakDifficulty.EASY,
            pits = listOf(0, 5, 5, 5, 5, 1, 4, 4, 4, 4, 3, 0),
            currentPlayer = CongklakPlayer.PLAYER_2,
            movesPlayed = 1
        )

        // Portrait phone 360x780 with LARGE (7 holes/side — hardest fit for touch targets!)
        play("w360dp-h780dp-xhdpi", { Game(Host(CongklakSave(activeGame = largeGame))) }) { scenario ->
            composeRule.onNodeWithTag("cgk_play_screen").assertIsDisplayed()
            for (pit in 0 until 7) {
                val b = composeRule.onNodeWithTag("cgk_hole_$pit").getUnclippedBoundsInRoot()
                val wDp = b.right.value - b.left.value
                val hDp = b.bottom.value - b.top.value
                assertTrue("Hole $pit width ${wDp}dp < 56dp", wDp >= 55.5f)
                assertTrue("Hole $pit height ${hDp}dp < 56dp", hDp >= 55.5f)
            }
            capturePng(scenario, "play_large7_phone_port_360x780.png")
        }

        // Portrait phone 360x780 with SMALL + fontScale 1.3 (first-time hint visible!)
        play("w360dp-h780dp-xhdpi", { Game(Host(CongklakSave(activeGame = smallGame)), fontScale = 1.3f) }) { scenario ->
            composeRule.onNodeWithTag("cgk_play_screen").assertIsDisplayed()
            capturePng(scenario, "play_small5_phone_port_font130_360x780.png")
        }

        // Landscape phone 780x360 with LARGE
        play("w780dp-h360dp-land-xhdpi", { Game(Host(CongklakSave(activeGame = largeGame))) }) { scenario ->
            composeRule.onNodeWithTag("cgk_play_screen").assertIsDisplayed()
            for (pit in 0 until 7) {
                val b = composeRule.onNodeWithTag("cgk_hole_$pit").getUnclippedBoundsInRoot()
                val wDp = b.right.value - b.left.value
                val hDp = b.bottom.value - b.top.value
                assertTrue("Landscape hole $pit width ${wDp}dp < 56dp", wDp >= 55.5f)
                assertTrue("Landscape hole $pit height ${hDp}dp < 56dp", hDp >= 55.5f)
            }
            capturePng(scenario, "play_large7_phone_land_780x360.png")
        }

        // Landscape tablet 1024x768 with LARGE + Saga seeds
        play(
            "w1024dp-h768dp-land-mdpi",
            {
                Game(
                    Host(
                        CongklakSave(
                            activeGame = largeGame,
                            selectedSeedId = CongklakSeedSet.SAGA.id,
                            unlockedSeedIds = setOf("sawo", "kerang", "kerikil", "saga"),
                            hasPlayedOnce = true
                        )
                    )
                )
            }
        ) { scenario ->
            composeRule.onNodeWithTag("cgk_play_screen").assertIsDisplayed()
            capturePng(scenario, "play_large7_tablet_land_1024x768.png")
        }

        // Landscape tablet 1024x768 Berdua on Pemain 2's turn (upside-down turn pill)
        play("w1024dp-h768dp-land-mdpi", { Game(Host(CongklakSave(activeGame = berduaP2, hasPlayedOnce = true))) }) { scenario ->
            composeRule.onNodeWithTag("cgk_play_screen").assertIsDisplayed()
            composeRule.onNodeWithText(CongklakStrings.TURN_P2).assertIsDisplayed()
            capturePng(scenario, "play_berdua_p2_tablet_1024x768.png")
        }
    }

    @Test
    fun renderCollectionPhonePortrait_andFontScale130() {
        val save = CongklakSave(
            selectedSeedId = CongklakSeedSet.KERIKIL.id,
            unlockedSeedIds = setOf("sawo", "kerang", "kerikil"),
            hasPlayedOnce = true
        )
        play("w360dp-h780dp-xhdpi", { Game(Host(save), startInCollection = true, fontScale = 1.3f) }) { scenario ->
            composeRule.onNodeWithTag("cgk_collection_screen").assertIsDisplayed()
            composeRule.onNodeWithText(CongklakStrings.COLLECTION_TITLE).assertIsDisplayed()
            capturePng(scenario, "collection_phone_port_font130_360x780.png")
        }
    }

    @Test
    fun studioRoom_showsCongklakBesideSusunBatik_andOpensWhenTapped() {
        var openedCongklak = 0
        play("w360dp-h780dp-xhdpi", {
            HahoLearnTheme {
                StudioRoom(
                    isWide = false,
                    onOpenFlashcards = {},
                    onOpenTracing = {},
                    onOpenVoiceStudio = {},
                    onOpenCoPlay = {},
                    onOpenSusunBatik = {},
                    onOpenCongklak = { openedCongklak++ },
                    isPhoneLandscape = false,
                    susunBatik = SusunBatikPlayState(enabled = true)
                )
            }
        }) { scenario ->
            composeRule.onNodeWithTag("studio_games_folder_cta").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("open_susun_batik_cta").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_congklak_cta").performScrollTo().assertIsDisplayed()
            capturePng(scenario, "studio_phone_port_360x780.png")
            composeRule.onNodeWithTag("open_congklak_cta").performClick()
            idle()
            assertEquals(1, openedCongklak)
        }

        play("w780dp-h360dp-land-xhdpi", {
            HahoLearnTheme {
                StudioRoom(
                    isWide = false,
                    onOpenFlashcards = {},
                    onOpenTracing = {},
                    onOpenVoiceStudio = {},
                    onOpenCoPlay = {},
                    onOpenSusunBatik = {},
                    onOpenCongklak = { openedCongklak++ },
                    isPhoneLandscape = true,
                    susunBatik = SusunBatikPlayState(enabled = true)
                )
            }
        }) { scenario ->
            composeRule.onNodeWithTag("studio_games_folder_cta").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("open_susun_batik_cta").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_congklak_cta").performScrollTo().assertIsDisplayed()
            capturePng(scenario, "studio_phone_land_780x360.png")
        }
    }

    @Test
    fun renderFinishedPhonePortrait_fontScale130() {
        val finalState = CongklakGameState(
            boardSize = CongklakBoardSize.SMALL,
            mode = CongklakMode.VS_HAHO,
            difficulty = CongklakDifficulty.EASY,
            pits = listOf(0, 0, 0, 0, 0, 25, 0, 0, 0, 0, 0, 15),
            currentPlayer = CongklakPlayer.PLAYER_1,
            movesPlayed = 18,
            isFinished = true
        )
        play("w360dp-h780dp-xhdpi", {
            val current = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(current.density, 1.3f)) {
                HahoLearnTheme {
                    CongklakFinishedScreen(
                        finalState = finalState,
                        seedSet = CongklakSeedSet.SAWO,
                        newlyUnlockedSeed = CongklakSeedSet.KERANG,
                        artCache = CongklakArtCache(RuntimeEnvironment.getApplication().resources),
                        reducedMotion = true,
                        onViewCollection = {},
                        onDone = {}
                    )
                }
            }
        }) { scenario ->
            composeRule.onNodeWithTag("cgk_finished_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_finish_collection_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("cgk_finish_done_btn").assertIsDisplayed()
            capturePng(scenario, "finished_phone_port_font130_360x780.png")
        }
    }
}
