package com.example.games.engklek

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import com.example.data.SusunBatikPlayState
import com.example.ui.screens.StudioRoom
import com.example.ui.theme.HahoLearnTheme
import org.junit.After
import org.junit.Assert.assertEquals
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
class EngklekUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val renderDir: File by lazy {
        File("build/engklek_renders").apply { mkdirs() }
    }

    @After
    fun drainMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private class Host(initial: EngklekSave = EngklekSave()) {
        var save by mutableStateOf(initial)
        var started = 0
        var finished = 0
        var exits = 0
        val sounds = mutableListOf<EngklekSound>()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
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

    @Composable
    private fun Game(
        host: Host,
        canStartRound: Boolean = true,
        startInCollection: Boolean = false,
        dailyLimitReached: Boolean = false,
        fontScale: Float = 1f
    ) {
        val current = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(current.density, fontScale)) {
            HahoLearnTheme {
                EngklekGame(
                    save = host.save,
                    onSave = { host.save = it },
                    onGameFinished = { host.finished++ },
                    onExit = { host.exits++ },
                    onSound = { host.sounds += it },
                    reducedMotion = true,
                    canStartRound = canStartRound,
                    onRoundStarted = { host.started++ },
                    startInCollection = startInCollection,
                    dailyLimitReached = dailyLimitReached
                )
            }
        }
    }

    @Test
    fun renderStartAndPlayScreens_andCheck72dpTargets() {
        val host = Host()
        play("w1024dp-h768dp-land-mdpi", { Game(host) }) { scenario ->
            composeRule.onNodeWithTag("egk_start_screen").assertIsDisplayed()
            capturePng(scenario, "start_tablet_land_1024x768.png")
            composeRule.onNodeWithTag("egk_play_btn").performClick()
            idle()
            composeRule.onNodeWithTag("egk_play_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("egk_throw_btn").assertIsDisplayed()
            for (b in 1..8) {
                val bounds = composeRule.onNodeWithTag("egk_box_$b").getUnclippedBoundsInRoot()
                assertTrue("Box $b width < 72dp", (bounds.right.value - bounds.left.value) >= 71.5f)
                assertTrue("Box $b height < 72dp", (bounds.bottom.value - bounds.top.value) >= 71.5f)
            }
            capturePng(scenario, "play_toss_tablet_land_1024x768.png")
            composeRule.onNodeWithTag("egk_throw_btn").performClick()
            idle()
            assertEquals(1, host.started)
            capturePng(scenario, "play_hop_tablet_land_1024x768.png")
        }

        val active = (EngklekEngine.tossDirectToTarget(EngklekEngine.createGame()) as TossOutcome.Hit).state
        play("w360dp-h780dp-xhdpi", { Game(Host(EngklekSave(activeGame = active, housesByCourt = mapOf(EngklekCourt.GUNUNG to setOf(5))))) }) { scenario ->
            composeRule.onNodeWithTag("egk_play_screen").assertIsDisplayed()
            capturePng(scenario, "play_hop_phone_port_360x780.png")
        }

        play("w780dp-h360dp-land-xhdpi", { Game(Host(EngklekSave(activeGame = active))) }) { scenario ->
            composeRule.onNodeWithTag("egk_play_screen").assertIsDisplayed()
            capturePng(scenario, "play_hop_phone_land_780x360.png")
        }
    }

    @Test
    fun renderFinishedAndRumahku_andFontScale130() {
        val fin = EngklekEngine.throwHouse(
            EngklekEngine.createGame().copy(phase = EngklekPhase.HOUSE_THROW, p1 = EngklekPlayerState(roundFlowers = 6)),
            emptySet()
        )
        play("w360dp-h780dp-xhdpi", {
            val current = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(current.density, 1.3f)) {
                HahoLearnTheme {
                    EngklekFinishedScreen(finalState = fin, reducedMotion = true, onViewCollection = {}, onDone = {})
                }
            }
        }) { scenario ->
            composeRule.onNodeWithTag("egk_finished_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("egk_finish_collection_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("egk_finish_done_btn").assertIsDisplayed()
            capturePng(scenario, "finished_phone_port_font130_360x780.png")
        }

        val save = EngklekSave(
            housesByCourt = mapOf(
                EngklekCourt.GUNUNG to (1..8).toSet(),
                EngklekCourt.PESAWAT to setOf(1, 3, 6),
                EngklekCourt.RUMAH to setOf(2)
            )
        )
        play("w1024dp-h768dp-land-mdpi", { Game(Host(save), startInCollection = true) }) { scenario ->
            composeRule.onNodeWithTag("egk_collection_screen").assertIsDisplayed()
            composeRule.onNodeWithText(EngklekStrings.housesCount(8)).assertIsDisplayed()
            capturePng(scenario, "rumahku_tablet_land_1024x768.png")
        }
    }

    @Test
    fun studioRoom_showsAllThreeMiniGames() {
        var opened = 0
        play("w1024dp-h768dp-land-mdpi", {
            HahoLearnTheme {
                StudioRoom(
                    isWide = true,
                    onOpenFlashcards = {},
                    onOpenTracing = {},
                    onOpenVoiceStudio = {},
                    onOpenCoPlay = {},
                    onOpenSusunBatik = {},
                    onOpenCongklak = {},
                    onOpenEngklek = { opened++ },
                    susunBatik = SusunBatikPlayState(tickets = 2),
                    congklak = SusunBatikPlayState(tickets = 2),
                    engklek = SusunBatikPlayState(tickets = 2)
                )
            }
        }) { scenario ->
            composeRule.onNodeWithTag("studio_games_folder_cta").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("open_susun_batik_cta").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_congklak_cta").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_engklek_cta").performScrollTo().assertIsDisplayed()
            capturePng(scenario, "studio_three_games_tablet.png")
            composeRule.onNodeWithTag("open_engklek_cta").performClick()
            idle()
            assertEquals(1, opened)
        }
    }
}
