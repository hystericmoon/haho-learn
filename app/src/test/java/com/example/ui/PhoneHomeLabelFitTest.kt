package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdventureEngine
import com.example.data.CurriculumRepository
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import com.example.data.local.PortfolioEntryEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.example.data.model.FaseCurriculum
import com.example.data.update.UpdateCheckResult
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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
 * No label on the HOME screens may be cut off on 1080px wide phones. Always on.
 * Set HAHO_UI_AUDIT_OUT to also save PNGs under <out>/home-fit-<width>/.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PhoneHomeLabelFitTest(private val width: String, private val qualifiers: String) {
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
    private val truncated = LinkedHashMap<String, MutableList<String>>()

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

    // ---------------- states ----------------

    private fun faseOf(kelas: Int) = when (kelas) { 1, 2 -> "A"; 3, 4 -> "B"; else -> "C" }

    /** Every optional subject on. SWASTA_ISLAM also gives Fase A its "Sains Dini". */
    private fun curricula(fase: String): Map<SubjectKey, FaseCurriculum> = runBlocking {
        repo.loadAllCurriculaForFase(
            fase = fase, includePai = true, includeArabic = true, schoolType = "swasta_islam",
            includeBainaYadaik = true, includeJapanese = true
        )
    }

    private fun base(kelas: Int, all: Map<SubjectKey, FaseCurriculum>) = HomeUiState(
        screen = AppScreen.HOME,
        activeChildName = "Anak 1",
        selectedKelas = kelas,
        activeFase = faseOf(kelas),
        schoolType = "swasta_islam",
        paiParentApproved = true,
        arabicEnabled = true,
        bainaYadaikEnabled = true,
        japaneseEnabled = true,
        mengajiEnabled = true,
        adventureChapters = AdventureEngine.buildAdventureChapters(kelas, false, all, emptyMap()),
        subjectProgressMap = all.mapValues { (_, c) ->
            val topics = c.elements.flatMap { it.topics }
            val n = topics.filter { it.kelas == kelas }.ifEmpty { topics }.size
            n to n
        }
    )

    // ---------------- tests ----------------

    @Test
    fun rooms() {
        for (kelas in 1..6) {
            val state = base(kelas, curricula(faseOf(kelas)))
            today(state, "k$kelas")
            home(state.copy(activeHomeRoomId = "subjects"))
            sweep("k$kelas-pelajaran")
            home(state.copy(activeHomeRoomId = "studio"))
            sweep("k$kelas-studio")
            myStuff(state, "k$kelas")
        }
        verify()
    }

    @Test
    fun topicLists() {
        val seen = HashSet<SubjectKey>()
        for (kelas in 1..6) {
            val all = curricula(faseOf(kelas))
            val state = base(kelas, all)
            for ((subject, curriculum) in all) {
                seen += subject
                home(
                    state.copy(
                        activeHomeRoomId = "subjects",
                        viewingSubjectDetail = true,
                        activeSubject = subject,
                        curriculum = curriculum
                    )
                )
                sweep("k$kelas-topics-${subject.id}")
            }
        }
        check(seen.size == SubjectKey.entries.size) { "subjects missing: ${SubjectKey.entries - seen}" }
        verify()
    }

    /** Longest titles, filled counters, stickers, artwork, review chips and banners. */
    @Test
    fun filledStates() {
        for (kelas in listOf(1, 5)) {
            val all = curricula(faseOf(kelas))
            val state = base(kelas, all)
            val entries = all.flatMap { (s, c) -> c.elements.flatMap { e -> e.topics.map { Triple(s, e, it) } } }
            val (subject, element, topic) = entries.maxBy { it.third.title.length }
            println("longest title k$kelas: ${topic.title} (${subject.id})")

            today(
                state.copy(
                    pinnedTopicIds = setOf(topic.id),
                    pinnedTopics = listOf(UpcomingTopicItem(subject, element.id, element.name, topic))
                ),
                "k$kelas-pinned"
            )
            today(
                state.copy(lastLearnedTopic = LastLearnedTopic(subject, topic, element.id, element.name, 0.9f, 14, 15)),
                "k$kelas-last"
            )
            val review = SkillMasteryEntity(skillId = "s", subject = "matematika", fase = faseOf(kelas))
            val busy = state.copy(
                dailyMissionCompletedToday = true,
                dailyStreakDays = 365,
                totalStars = 999,
                mistakeCount = 99,
                dueReviewSkills = List(99) { review },
                updateStatus = UpdateCheckResult.AppUpdateAvailable("2.0.0", "10.10.10", "", "", "")
            )
            today(busy, "k$kelas-busy")
            today(busy.copy(dueReviewSkills = emptyList(), dailyMissionCompletedToday = false), "k$kelas-mistakes")
            today(busy.copy(mistakeCount = 0), "k$kelas-due")

            val artTitle = curricula(faseOf(kelas))[SubjectKey.SENI]!!.elements.flatMap { it.topics }.maxBy { it.title.length }.title
            val filled = state.copy(
                progressByTopic = CurriculumRepository.STICKER_CATALOG.mapIndexed { i, s ->
                    "t$i" to TopicProgressEntity(
                        topicId = "t$i", fase = faseOf(kelas), elementId = "e", bestScore = 15,
                        totalQuestions = 15, starsEarned = 3, completedCount = 1, stickerTitle = s.title
                    )
                }.toMap(),
                portfolioEntries = listOf(
                    PortfolioEntryEntity(
                        id = 1, topicId = "t", fase = faseOf(kelas), title = artTitle, cpRef = "", guideType = "",
                        strokesJson = "[]", reflectionTag = longestReflectionTag(), reflectionNote = "Aku senang sekali."
                    )
                )
            )
            myStuff(filled, "k$kelas-filled")
            home(filled.copy(activeHomeRoomId = "subjects", viewingSubjectDetail = true,
                activeSubject = SubjectKey.SENI, curriculum = all[SubjectKey.SENI]))
            sweep("k$kelas-filled-topics-seni")
        }
        verify()
    }

    // ---------------- helpers ----------------

    private fun longestReflectionTag(): String =
        File("src/main/assets/content/seni").walk().filter { it.extension == "json" }.flatMap { f ->
            val tags = runCatching { JSONObject(f.readText()).optJSONArray("reflectionTags") }.getOrNull()
            (0 until (tags?.length() ?: 0)).map { tags!!.getString(it) }
        }.maxByOrNull { it.length } ?: "Aku bangga dengan karyaku"

    private fun today(state: HomeUiState, name: String) {
        home(state)
        sweep("$name-today")
    }

    private fun myStuff(state: HomeUiState, name: String) {
        home(state.copy(activeHomeRoomId = "mystuff"))
        sweep("$name-karyaku-papan")
        composeRule.onNode(hasText("Stiker & Karya")).performSemanticsAction(SemanticsActions.OnClick)
        idle()
        sweep("$name-karyaku-stiker")
    }

    private fun home(state: HomeUiState) = show {
        HomeScreen(
            state = state,
            decodeStrokes = { emptyList() },
            onChangeGrade = {}, onOpenParentArea = {}, onSelectSubject = {}, onSelectElement = {},
            onToggleShowAllFase = {}, onOpenKidStudio = {}, onStartTopic = { _, _, _ -> }, onStartAdventureStop = {},
            onSpeakAdventureStory = {}, onStartSpacedReview = {}, onOpenPhonicsStudio = {},
            onSwitchChild = {}, onCreateChild = { _, _, _, _ -> }, onDeleteChild = {},
            onSelectHomeRoom = { _, _, _ -> }
        )
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun show(content: @Composable () -> Unit) {
        activity.onActivity { it.setContent { } }
        idle()
        activity.onActivity { act -> act.setContent { HahoLearnTheme { content() } } }
        idle()
    }

    private fun tree() = composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode()

    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }

    /** Checks the screen, then pages every vertical scroller down about a viewport at a time. */
    private fun sweep(step: String) {
        for (page in 0..60) {
            if (inspect("$step-$page") || page == 0) savePng("$step-$page")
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

    /** Returns true if this page shows a cut label not seen before. */
    private fun inspect(step: String): Boolean {
        var new = false
        all(tree()).forEach { n ->
            val b = n.boundsInRoot
            if (b.width <= 0f || b.height <= 0f) return@forEach // not on screen
            val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
            if (text.isBlank()) return@forEach
            val results = ArrayList<TextLayoutResult>()
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val r = results.firstOrNull() ?: return@forEach
            val ellipsized = (0 until r.lineCount).any { r.isLineEllipsized(it) }
            val contentW = (0 until r.lineCount).maxOfOrNull { r.getLineRight(it) - r.getLineLeft(it) } ?: 0f
            val overflow = r.hasVisualOverflow &&
                (contentW - r.size.width > 2f || r.multiParagraph.height - r.size.height > 2f)
            // "Lanjut Belajar" may cut a very long topic name after two lines; the screen reader gets all of it.
            val longTopic = generateSequence(n) { it.parent }
                .any { it.config.getOrNull(SemanticsProperties.TestTag) == "today_continue_btn" }
            if ((ellipsized && !longTopic) || overflow) {
                val key = "\"$text\" box %.0fx%.0fdp lines=${r.lineCount} ${if (ellipsized) "ellipsized" else "overflow"}"
                    .format(n.size.width / density, n.size.height / density)
                val steps = truncated.getOrPut(key) { new = true; mutableListOf() }
                if (step !in steps) steps += step
            }
        }
        return new
    }

    private fun savePng(name: String) {
        val out = System.getenv("HAHO_UI_AUDIT_OUT") ?: return
        val dir = File(out, "home-fit-$width").apply { mkdirs() }
        activity.onActivity { act ->
            val v = act.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun verify() {
        if (truncated.isNotEmpty()) {
            fail("${truncated.size} truncated label(s) at ${width}dp:\n" + truncated.entries.joinToString("\n") { (label, steps) ->
                "$label in ${steps.size} step(s): ${steps.take(4).joinToString()}"
            })
        }
    }
}
