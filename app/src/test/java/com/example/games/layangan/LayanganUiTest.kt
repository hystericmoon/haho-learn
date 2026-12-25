package com.example.games.layangan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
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
@Config(sdk = [33])
class LayanganUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun save(view: View, name: String) {
        val outDir = System.getenv("HAHO_LYG_SHOTS_OUT") ?: return
        val dir = File(outDir).apply { mkdirs() }
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(dir, "$name.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun render(scenario: ActivityScenario<ComponentActivity>, name: String) {
        scenario.onActivity { save(it.window.decorView, name) }
    }

    private fun withHost(
        qualifiers: String,
        content: @androidx.compose.runtime.Composable () -> Unit,
        block: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(1f)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { it.setContent { HahoLearnTheme { content() } } }
            composeRule.mainClock.autoAdvance = false
            composeRule.mainClock.advanceTimeBy(120)
            idle()
            block(scenario)
        } finally {
            scenario.close()
        }
    }

    @Test
    fun startPlayAndCollectionWorkOnPortraitPhone() {
        var latestSave = LayanganSave()
        var startedCount = 0

        withHost("w360dp-h780dp-xhdpi", {
            LayanganGame(
                save = latestSave,
                onSave = { latestSave = it },
                onGameFinished = {},
                onExit = {},
                onSound = {},
                reducedMotion = true,
                canStartRound = true,
                onRoundStarted = { startedCount++ }
            )
        }) { scenario ->
            composeRule.onNodeWithText("Layangan").assertIsDisplayed()
            composeRule.onNodeWithText("Main").assertIsDisplayed()
            render(scenario, "lyg_start_phone_port")

            composeRule.onNodeWithText("Main").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            composeRule.onNodeWithText("Tarik").assertIsDisplayed()
            composeRule.onNodeWithText("Ulur").assertIsDisplayed()
            render(scenario, "lyg_play_phone_port")

            composeRule.onNodeWithText("Tarik").performClick()
            composeRule.mainClock.advanceTimeBy(80)
            idle()
            assertTrue("onRoundStarted should fire on first Tarik", startedCount == 1)
        }
    }

    @Test
    fun rendersCleanlyOnPhoneLandscape() {
        withHost("w780dp-h360dp-land-xhdpi", {
            LayanganGame(
                save = LayanganSave(),
                onSave = {},
                onGameFinished = {},
                onExit = {},
                onSound = {},
                reducedMotion = true
            )
        }) { scenario ->
            composeRule.onNodeWithText("Main").assertIsDisplayed()
            render(scenario, "lyg_start_phone_land")

            composeRule.onNodeWithText("Main").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            composeRule.onNodeWithText("Tarik").assertIsDisplayed()
            render(scenario, "lyg_play_phone_land")
        }
    }

    @Test
    fun rendersStartPlayAndCollectionOnTabletLandscape() {
        withHost("w1024dp-h768dp-land-mdpi", {
            LayanganGame(
                save = LayanganSave(),
                onSave = {},
                onGameFinished = {},
                onExit = {},
                onSound = {},
                reducedMotion = true
            )
        }) { scenario ->
            composeRule.onNodeWithText("Main").assertIsDisplayed()
            render(scenario, "lyg_start_tablet_land")

            composeRule.onNodeWithText("Lihat Koleksi").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            composeRule.onNodeWithText("Koleksi Layangan").assertIsDisplayed()
            render(scenario, "lyg_collection_tablet_land")

            composeRule.onNodeWithContentDescription("Kembali").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            composeRule.onNodeWithText("Main").performClick()
            composeRule.mainClock.advanceTimeBy(160)
            idle()
            composeRule.onNodeWithText("Pita 0/5").assertIsDisplayed()
            render(scenario, "lyg_play_tablet_land")
        }
    }

    @Test
    fun ticketAndDailyLimitMessagesShowWhenBlocked() {
        withHost("w360dp-h780dp-xhdpi", {
            LayanganGame(
                save = LayanganSave(),
                onSave = {},
                onGameFinished = {},
                onExit = {},
                onSound = {},
                reducedMotion = true,
                canStartRound = false,
                dailyLimitReached = true
            )
        }) {
            composeRule.onNodeWithText("Besok kamu bisa main lagi, ya.").assertIsDisplayed()
        }
    }
}
