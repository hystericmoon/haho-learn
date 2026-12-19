package com.example.ui

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.HahoAppContent
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.local.HahoDatabase
import com.example.data.update.AppUpdateManager
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PopUpBookOpeningOverlay
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PopUpAndParentRedesignTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun waitFor(timeoutMs: Long = 10000, cond: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            idle()
            if (cond()) return true
            Thread.sleep(40)
        }
        return false
    }

    private fun resetDb(context: Context) {
        try {
            val f = HahoDatabase::class.java.getDeclaredField("INSTANCE")
            f.isAccessible = true
            (f.get(null) as? HahoDatabase)?.close()
            f.set(null, null)
        } catch (_: Throwable) {
        }
        context.deleteDatabase("haho_learn.db")
    }

    @Test
    fun `paper buddy ids map cleanly with origami boat default`() {
        assertEquals(PaperBuddy.ORIGAMI_BOAT, PaperBuddy.fromId("boat"))
        assertEquals(PaperBuddy.PAPER_AIRPLANE, PaperBuddy.fromId("plane"))
        assertEquals(PaperBuddy.CRAYON_ROCKET, PaperBuddy.fromId("rocket"))
        assertEquals(PaperBuddy.ORIGAMI_BOAT, PaperBuddy.fromId("unknown"))
        assertEquals(PaperBuddy.ORIGAMI_BOAT, PaperBuddy.fromId(null))
    }

    @Test
    fun `popup book opening skips immediately on tap`() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        var finished = false
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        PopUpBookOpeningOverlay(
                            visible = true,
                            activeBuddy = PaperBuddy.CRAYON_ROCKET,
                            onFinished = { finished = true }
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithContentDescription("Haho Learn").assertIsDisplayed()
            composeRule.onNodeWithText("Belajar seru setiap hari").assertIsDisplayed()
            if (System.getenv("HAHO_UI_AUDIT") == "1") {
                val outDir = File(System.getenv("HAHO_UI_AUDIT_OUT") ?: "/tmp/ui-audit", "custom").apply { mkdirs() }
                var bmp: android.graphics.Bitmap? = null
                scenario.onActivity { act ->
                    val v = act.window.decorView
                    val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
                    v.draw(android.graphics.Canvas(b))
                    bmp = b
                }
                File(outDir, "popup-opening-tabs2-land.png").outputStream().use {
                    bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            composeRule.onNodeWithTag("popup_opening_overlay").performClick()
            idle()
            assertTrue("Expected tap to skip Pop-Up Book Opening", finished)
        } finally {
            scenario.close()
        }
    }

    @Test
    fun `parent dashboard tabs and back from upcoming topic return to parent kurikulum`() {
        RuntimeEnvironment.setQualifiers("+w1024dp-h696dp-land-xhdpi")
        val context = ApplicationProvider.getApplicationContext<Context>()
        resetDb(context)
        context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE).edit().clear()
            .putBoolean("use_gemini_tts", false).commit()

        val dao = HahoDatabase.getInstance(context).hahoDao()
        val repo = CurriculumRepository(context, dao)
        runBlocking(Dispatchers.IO) {
            repo.ensureDefaultChildProfile()
            repo.setAutoUpdateEnabled(false)
        }
        val vm = HahoViewModel(
            repository = repo,
            cloudSyncRepository = null,
            updateManager = AppUpdateManager(context),
            speaker = IndonesianTtsSpeaker(context),
            audioPrefs = context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE),
            currentUserId = "",
            currentUserEmail = null,
            currentUserDisplayName = null
        )

        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { act ->
                act.setContent {
                    HahoLearnTheme {
                        HahoAppContent(
                            viewModel = vm,
                            onRequestGoogleSignIn = {},
                            onDidSignOut = {},
                            startInAppApkUpdate = {}
                        )
                    }
                }
            }
            assertTrue(waitFor { vm.homeState.value.screen == AppScreen.GRADE_PICKER })
            vm.selectKelas(1)
            assertTrue(waitFor { vm.homeState.value.screen == AppScreen.HOME })

            // Enter Parent Area and create PIN 1234
            vm.openParentArea()
            assertTrue(waitFor { vm.homeState.value.screen == AppScreen.PARENT_PIN_GATE })
            repeat(2) {
                "1234".forEach { vm.appendParentPinDigit(it.toString()) }
                Thread.sleep(200)
                idle()
            }
            assertTrue(waitFor {
                vm.homeState.value.screen == AppScreen.PARENT_DASHBOARD &&
                    vm.parentState.value.upcomingTopics.isNotEmpty()
            })

            // Switch to Kurikulum tab: spotlights are surfaced, CP starts collapsed, PAI not here
            composeRule.onNodeWithTag("parent_tab_topics").performClick()
            idle()
            assertEquals(1, vm.parentState.value.selectedTab)
            if (System.getenv("HAHO_UI_AUDIT") == "1") {
                val outDir = File(System.getenv("HAHO_UI_AUDIT_OUT") ?: "/tmp/ui-audit", "custom").apply { mkdirs() }
                var bmp: android.graphics.Bitmap? = null
                scenario.onActivity { act ->
                    val v = act.window.decorView
                    val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
                    v.draw(android.graphics.Canvas(b))
                    bmp = b
                }
                File(outDir, "parent-kurikulum-tabs2-land.png").outputStream().use {
                    bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            composeRule.onNodeWithTag("school_type_umum").assertIsDisplayed()
            composeRule.onNodeWithTag("toggle_baina_yadaik_switch").assertIsDisplayed()
            composeRule.onNodeWithTag("cp_subject_row_matematika").assertIsDisplayed()
            assertEquals(
                0,
                composeRule.onAllNodesWithTag("toggle_pai_approval_button").fetchSemanticsNodes().size
            )

            // Expand Matematika CP accordion on tap
            composeRule.onNodeWithTag("cp_subject_row_matematika").performScrollTo().performClick()
            assertTrue(
                waitFor {
                    composeRule.onAllNodesWithTag("cp_element_card_mat-A-bilangan", useUnmergedTree = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
            )

            // Launch topic from Rekomendasi Topik Berikutnya and verify Back returns to Kurikulum
            val upcoming = vm.parentState.value.upcomingTopics.first()
            vm.launchTopicFromParent(upcoming.subject, upcoming.topic, upcoming.elementId, upcoming.elementName)
            assertTrue(waitFor {
                vm.homeState.value.screen != AppScreen.PARENT_DASHBOARD &&
                    vm.homeState.value.screen != AppScreen.HOME
            })
            vm.exitActivity()
            assertTrue(waitFor { vm.homeState.value.screen == AppScreen.PARENT_DASHBOARD })
            assertEquals(1, vm.parentState.value.selectedTab)

            // Switch to dedicated Tinjauan PAI tab, preview a PAI topic, and verify Back returns to PAI tab
            composeRule.onNodeWithTag("parent_tab_pai").performClick()
            idle()
            assertEquals(2, vm.parentState.value.selectedTab)
            if (System.getenv("HAHO_UI_AUDIT") == "1") {
                val outDir = File(System.getenv("HAHO_UI_AUDIT_OUT") ?: "/tmp/ui-audit", "custom").apply { mkdirs() }
                var bmp: android.graphics.Bitmap? = null
                scenario.onActivity { act ->
                    val v = act.window.decorView
                    val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
                    v.draw(android.graphics.Canvas(b))
                    bmp = b
                }
                File(outDir, "parent-pai-tabs2-land.png").outputStream().use {
                    bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            composeRule.onNodeWithTag("toggle_pai_approval_button").assertIsDisplayed()
            val paiTopic = vm.parentState.value.paiReviewTopics.first()
            vm.launchTopicFromParent(paiTopic.subject, paiTopic.topic, paiTopic.elementId, paiTopic.elementName)
            assertTrue(waitFor {
                vm.homeState.value.screen != AppScreen.PARENT_DASHBOARD &&
                    vm.homeState.value.screen != AppScreen.HOME
            })
            vm.exitActivity()
            assertTrue(waitFor { vm.homeState.value.screen == AppScreen.PARENT_DASHBOARD })
            assertEquals(2, vm.parentState.value.selectedTab)

            // Exiting from Parent Dashboard returns to child Home
            vm.exitActivity()
            assertTrue(waitFor { vm.homeState.value.screen == AppScreen.HOME })
        } finally {
            scenario.close()
        }
    }
}
