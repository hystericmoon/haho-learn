package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdventureEngine
import com.example.data.CurriculumRepository
import com.example.data.local.HahoDatabase
import com.example.data.update.ApkDownloadState
import com.example.data.update.UpdateCheckResult
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The update banner on Home must not cover the headline, and its button must be at least 48dp tall.
 * Set HAHO_UI_AUDIT_OUT to also save PNGs under <out>/home-banner/.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class HomeUpdateBannerTest(private val device: String, private val qualifiers: String) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun devices(): List<Array<Any>> = listOf(
            arrayOf("phone-small", "w360dp-h640dp-port-xhdpi"),
            arrayOf("phone", "w411dp-h891dp-port-xhdpi"),
            arrayOf("phone-land", "w891dp-h411dp-land-xhdpi"),
            arrayOf("tablet-land", "w1280dp-h800dp-land-mdpi"),
        )
    }

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var activity: ActivityScenario<ComponentActivity>
    private lateinit var base: HomeUiState
    private var density = 1f

    @Before
    fun setUp() {
        RuntimeEnvironment.setQualifiers("+$qualifiers")
        val context = ApplicationProvider.getApplicationContext<Context>()
        density = context.resources.displayMetrics.density
        runCatching {
            val f = HahoDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
            (f.get(null) as? HahoDatabase)?.close()
            f.set(null, null)
        }
        context.deleteDatabase("haho_learn.db")
        val repo = CurriculumRepository(context, HahoDatabase.getInstance(context).hahoDao())
        val curricula = runBlocking { repo.loadAllCurriculaForFase(fase = "B", includePai = true) }
        base = HomeUiState(
            screen = AppScreen.HOME,
            activeChildName = "Aisyah",
            selectedKelas = 3,
            activeFase = "B",
            totalStars = 56,
            dailyMissionCompletedToday = true,
            adventureChapters = AdventureEngine.buildAdventureChapters(3, false, curricula, emptyMap()),
            updateStatus = UpdateCheckResult.AppUpdateAvailable("2.0.0", "1.27", "", "", "")
        )
        activity = ActivityScenario.launch(ComponentActivity::class.java)
    }

    @After
    fun tearDown() = activity.close()

    @Test
    fun bannerClearsHeadlineAndButtonIsTappable() {
        val problems = mutableListOf<String>()
        listOf(
            "tersedia" to ApkDownloadState.Idle,
            "gagal" to ApkDownloadState.Error("x"),
        ).forEach { (name, download) ->
            show(base.copy(apkDownloadState = download))
            savePng("$name-misi")
            check("$name misi", "Misi Selesai!", problems)
            val cta = composeRule.onNodeWithTag("daily_mission_cta").fetchSemanticsNode().boundsInRoot
            val sub = textBounds("Hebat! Misi hari ini tuntas.")
            if (sub.bottom > cta.top) problems += "$name: subtitle runs into the main button"

            composeRule.onNodeWithTag("today_world_tab_continue").performSemanticsAction(SemanticsActions.OnClick)
            idle()
            savePng("$name-lanjut")
            check("$name lanjut", "Lanjut Belajar", problems, last = true)
        }
        assertTrue("$device:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun check(step: String, headline: String, problems: MutableList<String>, last: Boolean = false) {
        val banner = composeRule.onNodeWithTag("home_update_banner").fetchSemanticsNode().boundsInRoot
        val button = composeRule.onNodeWithTag("home_update_button").fetchSemanticsNode().boundsInRoot
        val title = textBounds(headline, last)
        if (banner.bottom > title.top) problems += "$step: banner covers headline by ${(banner.bottom - title.top) / density}dp"
        if (button.height / density < 47.9f) problems += "$step: button is ${button.height / density}dp tall"
    }

    /** "Lanjut Belajar" is also the tab label, so [last] picks the lower one. */
    private fun textBounds(text: String, last: Boolean = false): Rect =
        if (!last) composeRule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
        else composeRule.onAllNodes(androidx.compose.ui.test.hasText(text), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.boundsInRoot }.maxBy { it.top }

    private fun show(state: HomeUiState) {
        activity.onActivity { it.setContent { } }
        idle()
        activity.onActivity { act ->
            act.setContent {
                HahoLearnTheme {
                    HomeScreen(
                        state = state,
                        decodeStrokes = { emptyList() },
                        onChangeGrade = {}, onOpenParentArea = {}, onSelectSubject = {}, onSelectElement = {},
                        onToggleShowAllFase = {}, onStartTopic = { _, _, _ -> }, onStartAdventureStop = {},
                        onSpeakAdventureStory = {}, onStartSpacedReview = {}, onOpenPhonicsStudio = {},
                        onSwitchChild = {}, onCreateChild = { _, _, _, _, _ -> }, onDeleteChild = {},
                        onSelectHomeRoom = { _, _, _ -> }
                    )
                }
            }
        }
        idle()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun savePng(name: String) {
        val out = System.getenv("HAHO_UI_AUDIT_OUT") ?: return
        val dir = File(out, "home-banner").apply { mkdirs() }
        activity.onActivity { act ->
            val v = act.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            File(dir, "$device-$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
