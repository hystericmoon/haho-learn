package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.update.AppUpdateManager
import com.example.data.update.UpdateChannel
import com.example.data.update.UpdateCheckResult
import com.example.ui.components.AutoUpdateCard
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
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
class BetaChannelUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun save(view: View, name: String) {
        val outDir = System.getenv("BETA_SCREENSHOT_DIR") ?: return
        val dir = File(outDir).apply { mkdirs() }
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(dir, "$name.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun channelDetectionMatchesExpectedUrls() {
        assertEquals(UpdateChannel.STABLE, AppUpdateManager.channelForManifestUrl(null))
        assertEquals(UpdateChannel.STABLE, AppUpdateManager.channelForManifestUrl(""))
        assertEquals(UpdateChannel.STABLE, AppUpdateManager.channelForManifestUrl(AppUpdateManager.DEFAULT_MANIFEST_URL))
        assertEquals(UpdateChannel.STABLE, AppUpdateManager.channelForManifestUrl("https://example.com/custom.json"))
        assertEquals(UpdateChannel.BETA, AppUpdateManager.channelForManifestUrl(AppUpdateManager.BETA_MANIFEST_URL))
        assertEquals(UpdateChannel.BETA, AppUpdateManager.channelForManifestUrl("  ${AppUpdateManager.BETA_MANIFEST_URL}  "))
    }

    @Test
    fun stabilBetaToggleWorksOnPhoneAndTablet() {
        for ((qualifiers, fontScale, shotName) in listOf(
            Triple("w360dp-h780dp-xhdpi", 1.3f, "beta_card_phone_360_font13"),
            Triple("w1024dp-h768dp-mdpi", 1f, "beta_card_tablet")
        )) {
            RuntimeEnvironment.setQualifiers(qualifiers)
            RuntimeEnvironment.setFontScale(fontScale)
            val saved = mutableListOf<String>()
            val scenario = ActivityScenario.launch(ComponentActivity::class.java)
            try {
                scenario.onActivity {
                    it.setContent {
                        HahoLearnTheme {
                            var url by remember { mutableStateOf(AppUpdateManager.DEFAULT_MANIFEST_URL) }
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                AutoUpdateCard(
                                    autoUpdateEnabled = true,
                                    manifestUrl = url,
                                    contentVersion = 1,
                                    lastUpdateCheckAt = 0L,
                                    updateStatus = UpdateCheckResult.Idle,
                                    onToggleAutoUpdate = {},
                                    onSaveManifestUrl = { next ->
                                        saved += next
                                        url = next
                                    },
                                    onCheckUpdatesNow = {},
                                    onResetContentOverlays = {}
                                )
                            }
                        }
                    }
                }
                composeRule.mainClock.autoAdvance = false
                composeRule.mainClock.advanceTimeBy(120)
                idle()

                composeRule.onNodeWithText("Jalur Pembaruan").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("update_channel_stable").performScrollTo().assertIsSelected()
                composeRule.onNodeWithTag("update_channel_beta").performScrollTo().performClick()
                composeRule.mainClock.advanceTimeBy(120)
                idle()

                composeRule.onNodeWithTag("update_channel_beta").performScrollTo().assertIsSelected()
                composeRule.onNodeWithText("Mencoba fitur baru lebih dulu sebelum rilis resmi.").assertIsDisplayed()
                scenario.onActivity { save(it.window.decorView, shotName) }

                composeRule.onNodeWithTag("update_channel_stable").performScrollTo().performClick()
                composeRule.mainClock.advanceTimeBy(120)
                idle()
                composeRule.onNodeWithTag("update_channel_stable").performScrollTo().assertIsSelected()

                assertEquals(
                    listOf(AppUpdateManager.BETA_MANIFEST_URL, AppUpdateManager.DEFAULT_MANIFEST_URL),
                    saved
                )
            } finally {
                scenario.close()
            }
        }
    }
}
