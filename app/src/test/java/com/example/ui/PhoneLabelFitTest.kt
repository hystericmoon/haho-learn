package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.AdventureEngine
import com.example.data.CoPlayDiscussionCatalog
import com.example.data.CurriculumRepository
import com.example.data.FlashcardDeckCatalog
import com.example.data.NusantaraSticker
import com.example.data.ScrapbookCatalog
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
import com.example.data.TracingCatalog
import com.example.data.TracingCategory
import com.example.data.local.HahoDatabase
import com.example.data.model.PracticeItem
import com.example.data.model.ScenarioLesson
import com.example.data.update.AppUpdateManager
import com.example.ui.components.LearnFirstDialogCard
import com.example.ui.screens.AdventureMapView
import com.example.ui.screens.CoPlayScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.GradePickerScreen
import com.example.ui.screens.MengajiScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ScenarioScreen
import com.example.ui.screens.ScrapbookScreen
import com.example.ui.screens.SpeakingPracticeScreen
import com.example.ui.screens.TracingScreen
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.fail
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
 * No label may be cut off on 1080px wide phones. Always on.
 * Set HAHO_UI_AUDIT_OUT to also save PNGs under <out>/label-fit-<width>/.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PhoneLabelFitTest(private val width: String, private val qualifiers: String) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}dp")
        fun phones(): List<Array<Any>> = listOf(
            arrayOf("360", "w360dp-h780dp-port-xxhdpi"),
            arrayOf("411", "w411dp-h891dp-port-420dpi"),
        )
    }

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var context: Context
    private lateinit var repo: CurriculumRepository
    private lateinit var activity: ActivityScenario<ComponentActivity>
    private var density = 1f
    private val truncated = LinkedHashMap<String, String>()
    private val smallTargets = LinkedHashSet<String>()

    @Before
    fun setUp() {
        RuntimeEnvironment.setQualifiers("+$qualifiers")
        context = ApplicationProvider.getApplicationContext()
        density = context.resources.displayMetrics.density
        runCatching {
            val f = HahoDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
            (f.get(null) as? HahoDatabase)?.close()
            f.set(null, null)
        }
        context.deleteDatabase("haho_learn.db")
        repo = CurriculumRepository(context, HahoDatabase.getInstance(context).hahoDao())
        activity = ActivityScenario.launch(ComponentActivity::class.java)
    }

    @After
    fun tearDown() = activity.close()

    @Test
    fun flashcards() {
        val decks = FlashcardDeckCatalog.decksFor(1, arabicEnabled = true, bainaYadaikEnabled = true)
        show { FlashcardScreen(decks, {}, {}, {}) }
        sweep("flashcards-front")
        click("flashcard_flip_btn")
        sweep("flashcards-flipped")
        click("flashcard_mastered_btn")
        repeat(decks.first().cards.size - 1) {
            click("flashcard_flip_btn")
            click("flashcard_mastered_btn")
        }
        sweep("flashcards-finished")
        verify()
    }

    @Test
    fun scenarioAnswered() {
        val lessons = runBlocking {
            listOf("pancasila", "pai", "ipas").flatMap { subject ->
                context.assets.list("content/$subject/items").orEmpty().mapNotNull { file ->
                    runCatching { subject to repo.loadScenarioLesson(subject, "items/$file") }.getOrNull()
                        ?.takeIf { it.second.steps.isNotEmpty() }
                }
            }
        }
        val longest = lessons.flatMap { it.second.steps }.flatMap { it.choices }.maxOf { it.sila.length }
        val longestSila = lessons.flatMap { it.second.steps }.flatMap { it.choices }.first { it.sila.length == longest }.sila
        val targets = listOf("Sila ke-4: Musyawarah untuk Mufakat" to "mufakat", longestSila to "longest-sila")

        var shown: Pair<String, ScenarioLesson>? = null
        for ((sila, name) in targets) {
            val (subject, lesson) = lessons.first { (_, l) -> l.steps.any { s -> s.choices.any { it.sila == sila } } }
            val step = lesson.steps.first { s -> s.choices.any { it.sila == sila } }
            val other = lesson.steps.first { it.id != step.id }
            val choice = step.choices.first { it.sila == sila }
            for ((position, steps) in listOf("middle" to listOf(step, other), "last" to listOf(other, step))) {
                val state = ScenarioUiState(
                    subject = SubjectKey.entries.first { it.id == subject },
                    lesson = lesson.copy(steps = steps),
                    currentStepIndex = steps.indexOf(step),
                    selectedChoice = choice
                )
                show { ScenarioScreen(state, {}, {}, {}, {}, {}, {}) }
                sweep("scenario-$name-$position")
            }
            if (shown == null) shown = subject to lesson
        }
        val done = ScenarioUiState(
            lesson = shown!!.second,
            isComplete = true,
            earnedSticker = NusantaraSticker("s", "Stiker Musyawarah", "Nusantara")
        )
        show { ScenarioScreen(done, {}, {}, {}, {}, {}, {}) }
        sweep("scenario-complete")
        verify()
    }

    @Test
    fun gradePicker() {
        show { GradePickerScreen(currentKelas = 1, canCancel = true, onSelectKelas = {}, onCancel = {}) }
        sweep("grade-picker")
        show {
            GradePickerScreen(
                currentKelas = 1,
                canCancel = false,
                onSelectKelas = {},
                onCancel = {},
                onCompleteOnboarding = { _, _, _, _, _, _, _, _ -> }
            )
        }
        sweep("onboarding-1-blank")
        composeRule.onNodeWithTag("onboarding_child_name_input").performTextInput("Anak 2")
        idle()
        sweep("onboarding-1-filled")
        click("onboarding_next_step_0")
        sweep("onboarding-2")
        click("onboarding_next_step_1")
        sweep("onboarding-3")
        verify()
    }

    @Test
    fun adventureMap() {
        for ((kelas, fase) in listOf(1 to "A", 5 to "C")) {
            val curricula = runBlocking { repo.loadAllCurriculaForFase(fase) }
            val chapters = AdventureEngine.buildAdventureChapters(kelas, false, curricula, emptyMap())
            show {
                // Same side padding as HomeScreen gives the map.
                AdventureMapView(
                    "Anak 1", kelas, fase, chapters, 0, {}, {}, {},
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            sweep("adventure-kelas$kelas")
        }
        verify()
    }

    @Test
    fun parentDashboard() {
        // A real ViewModel fills the state, so topics and progress rows are the real ones.
        context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("use_gemini_tts", false).commit()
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
        waitFor("grade picker") { vm.homeState.value.screen == AppScreen.GRADE_PICKER }
        vm.selectKelas(1)
        waitFor("home") { vm.homeState.value.screen == AppScreen.HOME && vm.homeState.value.curriculum != null }
        vm.openParentArea()
        repeat(2) {
            "1234".forEach { c -> vm.appendParentPinDigit(c.toString()) }
            repeat(6) { idle(); Thread.sleep(50) }
        }
        waitFor("dashboard") {
            vm.homeState.value.screen == AppScreen.PARENT_DASHBOARD &&
                vm.parentState.value.upcomingTopics.isNotEmpty() &&
                vm.parentState.value.cpElementSummaries.isNotEmpty()
        }
        val home = vm.homeState.value.copy(activeChildName = "Anak 1", sessionSize = 15)
        val parent = vm.parentState.value
        listOf("ringkasan", "kurikulum", "pengaturan").forEachIndexed { tab, name ->
            show {
                ParentDashboardScreen(
                    homeState = home,
                    parentState = parent.copy(selectedTab = tab),
                    decodeStrokes = repo::decodeStrokes,
                    onExitToChild = {}, onChangePin = {}, onChangeGrade = {}, onSwitchChild = {},
                    onCreateChild = { _, _, _, _, _ -> }, onDeleteChild = {}, onTogglePaiApproved = {},
                    onToggleAutoUpdate = {}, onSaveUpdateManifestUrl = {}, onCheckUpdatesNow = {},
                    onResetContentOverlays = {}, onToggleAutoRead = {}, onToggleGeminiTts = {},
                    onSelectGeminiVoice = {}, onSelectSpeechRate = {}, onSelectVoice = {},
                    onPreviewVoice = {}, onResetActiveProfile = {}, onSyncCloudNow = {},
                    onSignInGoogle = {}, onSignOutGoogle = {}, onLaunchUpcomingTopic = { _, _, _, _ -> }
                )
            }
            sweep("parent-$name")
        }
        verify()
    }

    @Test
    fun learnFirstAndPracticeHeader() {
        val topics = listOf("A", "B", "C").flatMap { fase ->
            runBlocking { repo.loadAllCurriculaForFase(fase) }.flatMap { (subject, curriculum) ->
                curriculum.elements.flatMap { e -> e.topics.map { Triple(subject, it, e.name) } }
            }
        }
        // The longest titles, plus the fraction card: its picture makes it one of the tallest.
        val picked = topics.sortedByDescending { it.second.title.length }.take(3) +
            topics.first { it.second.id == "mat-A-bil-03" }
        for ((subject, topic, element) in picked) {
            val cards = StudyCardCatalog.cardsForTopic(subject, topic, element)
            // 88% of the window minus its margins, as LearnFirstIntroDialog does: a 780dp and a 640dp tall phone.
            for (maxHeight in listOf(651.dp, 528.dp)) {
                val step = "learn-first-${topic.id}-${maxHeight.value.toInt()}"
                show {
                    Box(Modifier.padding(16.dp)) {
                        LearnFirstDialogCard(topic.title, cards, {}, {}, maxHeight, isWide = false)
                    }
                }
                repeat(cards.size) { page ->
                    sweep("$step-card$page")
                    val button = composeRule.onNodeWithTag("learn_first_start").fetchSemanticsNode()
                    val heightDp = button.boundsInRoot.height / density
                    check(heightDp >= 48f) { "$step: start button only ${heightDp}dp tall" }
                    if (page < cards.lastIndex) click("learn_first_start")
                }
            }
            val item = PracticeItem(
                id = "i", skillId = "s", cpRef = "CP", type = "mcq", difficulty = 1, prompt = "2 + 3 = ...",
                audioText = "", options = listOf("4", "5", "6", "7"), answer = "5", hint = "", explanation = ""
            )
            val state = PracticeUiState(
                subject = subject, fase = "A", elementId = "e", elementName = element, topic = topic, items = listOf(item, item)
            )
            show {
                PracticeScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
            }
            sweep("practice-${topic.id}")
        }
        verify()
    }

    @Test
    fun studioScreens() {
        TracingCategory.entries.forEach { category ->
            show { TracingScreen(category, {}, {}, {}) }
            repeat(TracingCatalog.itemsFor(category).size) { i ->
                if (i == 0) sweep("tracing-${category.id}") else inspect("tracing-${category.id}")
                click("tracing_next_btn")
            }
        }
        listOf(0, 1280).forEach { stars ->
            show { ScrapbookScreen(stars, ScrapbookCatalog.scenes.first().id, emptyList(), {}, {}, {}) }
            sweep("scrapbook-$stars")
        }
        show { CoPlayScreen("Muhammad Alfarizi Ramadhan", {}, {}) }
        repeat(CoPlayDiscussionCatalog.cardsFor(null).size) {
            sweep("coplay-$it")
            click("coplay_next_btn")
        }
        show { SpeakingPracticeScreen(1, true, true, {}, {}, {}, {}) }
        sweep("speaking")
        show { MengajiScreen(emptySet(), {}, {}, {}, { false }) }
        sweep("mengaji")
        verify()
    }

    // ---------------- helpers ----------------

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun waitFor(what: String, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 20000
        while (System.currentTimeMillis() < end) {
            idle()
            if (cond()) return
            Thread.sleep(50)
        }
        fail("timed out waiting for $what")
    }

    private fun show(content: @Composable () -> Unit) {
        activity.onActivity { it.setContent { } }
        idle()
        activity.onActivity { act -> act.setContent { HahoLearnTheme { content() } } }
        idle()
    }

    private fun click(tag: String) {
        check(composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) { "no node $tag" }
        composeRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        idle()
    }

    private fun tree() = composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode()

    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }

    /** Checks the screen, then pages every vertical scroller down about a viewport at a time. */
    private fun sweep(step: String) {
        for (page in 0..60) {
            inspect(step)
            savePng("$step-$page")
            var moved = false
            all(tree()).forEach { n ->
                val range = n.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) ?: return@forEach
                val scroll = n.config.getOrNull(SemanticsActions.ScrollBy)?.action ?: return@forEach
                if (range.value() < range.maxValue() && n.size.height > 0) {
                    scroll(0f, n.size.height * 0.8f)
                    moved = true
                }
            }
            if (!moved) return
            idle()
        }
        fail("$step: still scrolling after 60 pages")
    }

    private fun inspect(step: String) {
        all(tree()).forEach { n ->
            val b = n.boundsInRoot
            if (b.width <= 0f || b.height <= 0f) return@forEach // not on screen
            val wDp = n.size.width / density
            val hDp = n.size.height / density
            val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
            if (n.config.contains(SemanticsActions.OnClick) && (wDp < 47.5f || hDp < 47.5f)) {
                val name = text.ifBlank {
                    n.config.getOrNull(SemanticsProperties.TestTag)
                        ?: all(n).firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { t -> t.text } }
                        ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
                        ?: "(no label)"
                }
                smallTargets += "${step.substringBefore('-')}: $name %.0fx%.0fdp".format(wDp, hDp)
            }
            if (text.isBlank()) return@forEach
            val results = ArrayList<TextLayoutResult>()
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val r = results.firstOrNull() ?: return@forEach
            val ellipsized = (0 until r.lineCount).any { r.isLineEllipsized(it) }
            val contentW = (0 until r.lineCount).maxOfOrNull { r.getLineRight(it) - r.getLineLeft(it) } ?: 0f
            val overflow = r.hasVisualOverflow &&
                (contentW - r.size.width > 2f || r.multiParagraph.height - r.size.height > 2f)
            if (ellipsized || overflow) {
                truncated.putIfAbsent(
                    text,
                    "[$step] \"$text\" box %.0fx%.0fdp lines=${r.lineCount}${if (ellipsized) " ellipsized" else " overflow"}".format(wDp, hDp)
                )
            }
        }
    }

    private fun savePng(name: String) {
        val out = System.getenv("HAHO_UI_AUDIT_OUT") ?: return
        val dir = File(out, "label-fit-$width").apply { mkdirs() }
        activity.onActivity { act ->
            val v = act.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun verify() {
        smallTargets.forEach { println("small_target ${width}dp $it") }
        if (truncated.isNotEmpty()) {
            fail("${truncated.size} truncated label(s) at ${width}dp:\n" + truncated.values.joinToString("\n"))
        }
    }
}
