package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.HahoAppContent
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.Juz30Catalog
import com.example.data.Juz30PuzzleEngine
import com.example.data.Juz30Round
import com.example.data.ScrapbookPlacement
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import com.example.data.model.CanvasPoint
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.data.update.AppUpdateManager
import com.example.data.voice.VoicePackManager
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PopUpBookOpeningOverlay
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class WalkthroughShots {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val out = File("/tmp/claude-0/s/421364676933/scratchpad/ui/walk411")
    private val nodesDir = File("/tmp/claude-0/s/421364676933/scratchpad/ui/nodes411")
    private lateinit var vm: HahoViewModel
    private lateinit var scenario: ActivityScenario<ComponentActivity>
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val home get() = vm.homeState.value
    private val failures = ArrayList<String>()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun settle(ms: Long = 300) {
        repeat(3) { idle(); Thread.sleep(ms / 3) }
        idle()
    }

    private fun waitFor(what: String, timeoutMs: Long = 20000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            idle()
            if (cond()) { settle(); return }
            Thread.sleep(50)
        }
        error("timeout: $what (screen=${home.screen})")
    }

    private fun attempt(name: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            failures.add("$name: $t @ " + t.stackTrace.firstOrNull { it.className.contains("WalkthroughShots") })
            println("FAIL $name: $t")
        }
    }

    private fun report() {
        if (failures.isNotEmpty()) error(failures.joinToString("\n"))
    }

    private fun drawRoot(): Bitmap {
        var bmp: Bitmap? = null
        scenario.onActivity { act ->
            val v = act.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            bmp = b
        }
        return bmp!!
    }

    private fun save(name: String) {
        val bmp = drawRoot()
        assertEquals("1080x2340", "${bmp.width}x${bmp.height}")
        out.mkdirs()
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        dump(name)
    }

    private fun shot(name: String) {
        settle()
        save(name)
    }

    private fun dump(name: String) {
        nodesDir.mkdirs()
        val sb = StringBuilder()
        fun walk(n: SemanticsNode) {
            val c = n.config
            val text = c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
            val cd = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
            val tag = c.getOrNull(SemanticsProperties.TestTag)
            val edit = c.getOrNull(SemanticsProperties.EditableText)?.text
            val b = n.boundsInRoot
            if ((text != null || cd != null || tag != null || edit != null) && b.width > 0 && b.height > 0) {
                sb.appendLine("[${b.left.toInt()},${b.top.toInt()},${b.width.toInt()},${b.height.toInt()}] " +
                    listOfNotNull(tag?.let { "tag=$it" }, text, edit?.let { "edit=$it" }, cd?.let { "cd=$it" }).joinToString(" | ").replace("\n", " "))
            }
            val layouts = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
            c.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            layouts.firstOrNull()?.let { r ->
                if (b.width > 0 && b.height > 0 && (0 until r.lineCount).any { r.isLineEllipsized(it) }) {
                    sb.appendLine("ELLIPSIZED [${b.left.toInt()},${b.top.toInt()},${b.width.toInt()},${b.height.toInt()}] $text")
                }
            }
            n.children.forEach { walk(it) }
        }
        walk(composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode())
        File(nodesDir, "$name.txt").writeText(sb.toString())
    }

    private fun click(tag: String) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = false).performClick()
        settle()
    }

    private fun clickText(text: String) {
        composeRule.onNodeWithText(text).performClick()
        settle()
    }

    private fun scroller(): SemanticsNode? {
        fun find(n: SemanticsNode): SemanticsNode? {
            val range = n.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
            if (range != null && n.config.contains(SemanticsActions.ScrollBy) && n.boundsInRoot.height > 600f) return n
            n.children.forEach { c -> find(c)?.let { return it } }
            return null
        }
        return find(composeRule.onRoot().fetchSemanticsNode())
    }

    private fun scrollBy(dy: Float) {
        val sc = scroller() ?: return
        sc.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, dy)
        settle()
    }

    private fun scrollValue(): Pair<Float, Float> {
        val r = scroller()?.config?.getOrNull(SemanticsProperties.VerticalScrollAxisRange) ?: return 0f to 0f
        return r.value() to r.maxValue()
    }

    private fun contentTop(): Float = scroller()?.boundsInRoot?.top ?: 0f

    private fun boundsOf(tag: String) = composeRule.onNodeWithTag(tag).fetchSemanticsNode().let {
        Pair(it.positionInRoot, it.size)
    }

    /** Scrolls the page so that the node's top sits at [y] px. */
    private fun scrollTagTo(tag: String, y: Float) {
        repeat(2) { scrollBy(boundsOf(tag).first.y - y) }
    }

    // ---------------- app setup ----------------

    private fun resetAll() {
        RuntimeEnvironment.setQualifiers("+w411dp-h891dp-port-420dpi")
        try {
            val f = HahoDatabase::class.java.getDeclaredField("INSTANCE")
            f.isAccessible = true
            (f.get(null) as? HahoDatabase)?.close()
            f.set(null, null)
        } catch (_: Throwable) {
        }
        context.deleteDatabase("haho_learn.db")
        context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("haho_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        VoicePackManager.get(context).markPromptShown()
    }

    private fun wave(y: Float, amp: Float, color: Long) = CanvasStroke(
        colorHex = color, widthDp = 8f,
        points = (0..60).map { CanvasPoint(0.08f + 0.84f * it / 60f, y + amp * sin(it / 60f * 6 * PI).toFloat()) }
    )

    private suspend fun seed(repo: CurriculumRepository) {
        val child = repo.ensureDefaultChildProfile()
        repo.updateChildProfile(child.id, "Aisyah", 3, child.avatarColor)
        repo.saveSelectedKelas(child.id, 3)
        repo.saveParentPin("1234")
        val all = repo.loadAllCurriculaForFase(fase = "B", includePai = true)
        var n = 0
        for ((subject, cur) in all) {
            var perSubject = 0
            for (e in cur.elements) for (t in e.topics) {
                if (t.kelas != 3 || perSubject >= 3) continue
                // keep the topics used by the walkthrough itself untouched
                if (t.id in listOf("mat-B-bil-06", "ind-B-simak-01", "pan-B-nkri-02", "sen-B-karya-01")) continue
                perSubject++
                n++
                val correct = if (n % 3 == 0) 8 else 10
                repo.recordTopicCompletion(child.id, subject.id, t.id, "B", e.id, correct, 10)
                t.skills.forEach { s ->
                    repeat(if (n % 3 == 0) 3 else 5) { repo.recordSkillAttempt(child.id, s.id, subject.id, "B", true) }
                }
            }
        }
        val now = System.currentTimeMillis()
        for (d in 1..3) repo.recordDailyMissionCompleted(child.id, 1, now - d * 86_400_000L)
        repo.savePortfolioArtwork(
            childId = child.id, topicId = "sen-B-karya-03", fase = "B",
            elementId = all.entries.first { it.key == SubjectKey.SENI }.value.elements.first().id,
            title = "Pola Motif Parang", cpRef = "", guideType = "none",
            strokes = listOf(wave(0.25f, 0.08f, 0xFF2D3250), wave(0.5f, 0.08f, 0xFFE07A5F), wave(0.75f, 0.08f, 0xFF2A9D8F)),
            reflectionTag = "Aku bangga", reflectionNote = "Garisnya seperti ombak."
        )
    }

    private fun launch(seeded: Boolean = true) {
        resetAll()
        val prefs = context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE)
        val dao = HahoDatabase.getInstance(context).hahoDao()
        val repo = CurriculumRepository(context, dao)
        runBlocking(Dispatchers.IO) {
            repo.ensureDefaultChildProfile()
            repo.setAutoUpdateEnabled(false)
            if (seeded) seed(repo)
        }
        vm = HahoViewModel(
            repository = repo,
            cloudSyncRepository = null,
            updateManager = AppUpdateManager(context),
            speaker = IndonesianTtsSpeaker(context),
            audioPrefs = prefs,
            currentUserId = "",
            currentUserEmail = null,
            currentUserDisplayName = null
        )
        scenario = ActivityScenario.launch(ComponentActivity::class.java)
        scenario.onActivity { act ->
            // 411dp truncates to 1078px: size the window to the real 1080x2340 panel.
            act.window.setLayout(1080, 2340)
            act.setContent {
                HahoLearnTheme {
                    HahoAppContent(viewModel = vm, onRequestGoogleSignIn = {}, onDidSignOut = {}, startInAppApkUpdate = {})
                }
            }
        }
        if (seeded) {
            waitFor("home") { home.screen == AppScreen.HOME && home.curriculum != null && home.adventureChapters.isNotEmpty() && home.totalStars > 0 }
        } else {
            waitFor("picker") { home.screen == AppScreen.GRADE_PICKER }
        }
    }

    private fun toHome() {
        vm.exitActivity()
        waitFor("back home") { home.screen == AppScreen.HOME }
    }

    private fun openDashboard() {
        vm.openParentArea()
        waitFor("pin") { home.screen == AppScreen.PARENT_PIN_GATE }
        "1234".forEach { vm.appendParentPinDigit(it.toString()) }
        waitFor("dashboard") { home.screen == AppScreen.PARENT_DASHBOARD && vm.parentState.value.upcomingTopics.isNotEmpty() }
    }

    // ---------------- parents ----------------

    @Test
    fun parents() {
        launch()
        attempt("pin") {
            vm.openParentArea()
            waitFor("pin") { home.screen == AppScreen.PARENT_PIN_GATE }
            shot("pin-0")
            click("pin_key_1"); click("pin_key_2"); shot("pin-2")
            click("pin_key_3"); shot("pin-3")
            click("pin_key_4")
            waitFor("dashboard") { home.screen == AppScreen.PARENT_DASHBOARD && vm.parentState.value.upcomingTopics.isNotEmpty() }
        }
        attempt("ringkasan") {
            shot("ortu-ringkasan-1")
            scrollTagTo("weekly_report_card", contentTop() + 60f)
            shot("ortu-ringkasan-2")
        }
        attempt("kurikulum") {
            click("parent_tab_topics")
            shot("ortu-kurikulum-0")
            scrollTagTo("toggle_pai_approval_button", contentTop() + 170f)
            shot("ortu-kurikulum-1")
            val (v, _) = scrollValue()
            vm.setArabicEnabled(true)
            waitFor("arab") { home.arabicEnabled }
            vm.setJapaneseEnabled(true)
            waitFor("jp") { home.japaneseEnabled }
            settle(600)
            scrollBy(v - scrollValue().first)
            shot("ortu-kurikulum-2")
            vm.setArabicEnabled(false); settle()
            vm.setJapaneseEnabled(false); settle()
        }
        report()
    }

    @Test
    fun parentsSettings() {
        launch()
        openDashboard()
        runBlocking(Dispatchers.IO) { vm.repository.setAutoUpdateEnabled(true) }
        waitFor("auto update on") { home.autoUpdateEnabled }
        attempt("atur") {
            click("parent_tab_updates")
            shot("ortu-atur-1")
            scrollTagTo("parent_switch_child_button", contentTop() + 170f)
            shot("ortu-atur-2")
            var i = 3
            while (i <= 4) {
                scrollBy(1300f)
                shot("ortu-atur-$i")
                val (v, max) = scrollValue()
                println("atur page $i scroll $v/$max")
                i++
            }
        }
        attempt("latihan") {
            scrollBy(-100000f)
            scrollTagTo("parent_session_size_card", contentTop() + 170f)
            shot("ortu-atur-latihan-a")
            val (v, _) = scrollValue()
            click("session_size_10")
            scrollBy(v - scrollValue().first)
            shot("ortu-atur-latihan-b")
        }
        report()
    }

    // ---------------- opening + grade picker ----------------

    @Test
    fun pembuka() {
        resetAll()
        composeRule.mainClock.autoAdvance = false
        scenario = ActivityScenario.launch(ComponentActivity::class.java)
        scenario.onActivity { act ->
            // 411dp truncates to 1078px: size the window to the real 1080x2340 panel.
            act.window.setLayout(1080, 2340)
            act.setContent {
                HahoLearnTheme { PopUpBookOpeningOverlay(visible = true, activeBuddy = PaperBuddy.ORIGAMI_BOAT, onFinished = {}) }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.mainClock.advanceTimeBy(920)
        shadowOf(Looper.getMainLooper()).idle()
        save("pembuka")
    }

    @Test
    fun kelas() {
        launch(seeded = false)
        composeRule.onNodeWithTag("onboarding_child_name_input").performTextInput("Aisyah")
        settle()
        attempt("kelas0") { shot("kelas-0") }
        attempt("kelas3") {
            composeRule.onNodeWithTag("grade_tile_3").performScrollTo().performClick()
            settle()
            scrollBy(-100000f)
            shot("kelas-3")
            composeRule.onNodeWithTag("onboarding_next_step_0").performScrollTo()
            shot("kelas-3-tombol")
        }
        report()
    }

    // ---------------- child home ----------------

    @Test
    fun homeRooms() {
        launch()
        attempt("home") { shot("home") }
        attempt("peta") {
            click("open_adventure_map_pill"); shot("peta")
        }
        attempt("pelajaran") { click("schoolbag_nav_subjects"); shot("pelajaran") }
        attempt("studio") { click("schoolbag_nav_studio"); shot("studio") }
        attempt("stiker") { click("schoolbag_nav_mystuff"); clickText("Stiker & Karya"); shot("stiker") }
        attempt("papan") {
            vm.openScrapbook()
            waitFor("papan") { home.screen == AppScreen.SCRAPBOOK }
            vm.updateScrapbookPlacements(
                listOf(
                    ScrapbookPlacement("perahu_origami", 0.26f, 0.72f),
                    ScrapbookPlacement("pesawat_kertas", 0.78f, 0.58f),
                    ScrapbookPlacement("bintang_geometri", 0.62f, 0.20f),
                    ScrapbookPlacement("pohon_zaitun", 0.18f, 0.46f)
                )
            )
            waitFor("placed") { home.scrapbookPlacements.size == 4 }
            click("stamp_masjid_kertas")
            shot("papan-0")
            composeRule.onNodeWithTag("scrapbook_canvas").performTouchInput {
                down(Offset(width * 0.50f, height * 0.50f)); up()
            }
            waitFor("one more") { home.scrapbookPlacements.size == 5 }
            shot("papan-1")
        }
        report()
    }

    @Test
    fun pelajaranSemua() {
        launch()
        vm.selectKelas(4)
        waitFor("k4") { home.selectedKelas == 4 }
        vm.setArabicEnabled(true); settle()
        vm.setBainaYadaikEnabled(true); settle()
        vm.setJapaneseEnabled(true); settle()
        click("schoolbag_nav_subjects")
        shot("pelajaran-semua")
        if (scrollValue().second > 1f) {
            scrollBy(100000f)
            shot("pelajaran-semua-2")
        }
    }

    // ---------------- activities ----------------

    private fun open(subject: SubjectKey, topicId: String) {
        vm.selectSubject(subject)
        waitFor("subject") { home.curriculum?.subject == subject.id }
        val element = home.curriculum!!.elements.first { e -> e.topics.any { it.id == topicId } }
        val topic: CurriculumTopic = element.topics.first { it.id == topicId }
        vm.startTopic(topic, element.id, element.name)
    }

    @Test
    fun quiz() {
        launch()
        open(SubjectKey.MATEMATIKA, "mat-B-bil-06")
        waitFor("practice") { home.screen == AppScreen.PRACTICE && vm.practiceState.value.currentItem != null }
        vm.dismissLearnFirst(); settle()
        var guard = 0
        while (guard++ < 40) {
            val it = vm.practiceState.value.currentItem!!
            if (it.type == "mcq" && it.visual != null) break
            when (it.type) {
                "mcq" -> vm.selectMcqOption(it.answer)
                "input" -> it.answer.forEach { c -> vm.appendInputChar(c.toString()) }
                else -> error("type ${it.type}")
            }
            vm.submitAnswer()
            waitFor("sub") { vm.practiceState.value.isSubmitted }
            vm.continueToNextItem(); settle()
        }
        val item = vm.practiceState.value.currentItem!!
        println("quiz item $item")
        shot("quiz-0")
        click("mcq_option_${item.options.indexOf(item.answer)}")
        shot("quiz-1")
        click("check_answer_button")
        waitFor("sub") { vm.practiceState.value.isSubmitted }
        settle(900)
        shot("quiz-2")
    }

    @Test
    fun cerita() {
        launch()
        open(SubjectKey.BINDONESIA, "ind-B-simak-01")
        waitFor("reading") { home.screen == AppScreen.READING }
        val q = vm.readingState.value.currentQuestion!!
        val idx = q.options.indexOf(q.answer)
        composeRule.onNodeWithTag("reading_option_$idx").performScrollTo()
        settle()
        shot("cerita-0")
        click("reading_option_$idx")
        shot("cerita-1")
    }

    @Test
    fun pancasila() {
        launch()
        open(SubjectKey.PANCASILA, "pan-B-nkri-02")
        waitFor("scenario") { home.screen == AppScreen.SCENARIO }
        shot("pancasila-atas")
        composeRule.onNodeWithTag("scenario_choice_0").performScrollTo()
        settle()
        scrollBy(100000f)
        shot("pancasila-0")
        click("scenario_choice_0")
        shot("pancasila-1")
        scrollBy(100000f)
        shot("pancasila-2")
    }

    private fun drag(tag: String, pts: List<Pair<Float, Float>>) {
        composeRule.onNodeWithTag(tag).performTouchInput {
            down(Offset(width * pts[0].first, height * pts[0].second))
            pts.drop(1).forEach { moveTo(Offset(width * it.first, height * it.second)) }
            up()
        }
        idle()
    }

    @Test
    fun seni() {
        launch()
        open(SubjectKey.SENI, "sen-B-karya-01")
        waitFor("create") { home.screen == AppScreen.CREATE_REFLECT }
        shot("seni-0")
        val (_, size) = boundsOf("seni_drawing_canvas")
        val aspect = size.width.toFloat() / size.height
        fun waveAt(y: Float) = (0..72).map { (0.07f + 0.86f * it / 72f) to (y + 0.045f * sin(it / 72f * 6 * PI).toFloat()) }
        fun diamond(cx: Float, cy: Float): List<Pair<Float, Float>> {
            val rx = 0.06f
            val ry = rx * aspect * 1.35f
            val corners = listOf(cx to cy - ry, cx + rx to cy, cx to cy + ry, cx - rx to cy)
            // one and a half laps so the touch-slop gap at the start is closed
            return (0 until 6).flatMap { i ->
                val from = corners[i % 4]
                val to = corners[(i + 1) % 4]
                (0..10).map { k ->
                    (from.first + (to.first - from.first) * k / 10f) to (from.second + (to.second - from.second) * k / 10f)
                }
            }
        }
        fun pick(i: Int) = click("color_swatch_$i")
        val columns = listOf(0.14f, 0.32f, 0.50f, 0.68f, 0.86f)
        pick(0); drag("seni_drawing_canvas", waveAt(0.14f))
        pick(1); drag("seni_drawing_canvas", waveAt(0.86f))
        pick(2); columns.forEach { drag("seni_drawing_canvas", diamond(it, 0.39f)) }
        shot("seni-1")
        pick(3); columns.forEach { drag("seni_drawing_canvas", diamond(it, 0.61f)) }
        shot("seni-2")
    }

    @Test
    fun kartu() {
        launch()
        vm.openFlashcards()
        waitFor("cards") { home.screen == AppScreen.FLASHCARDS }
        shot("kartu-0")
        click("flashcard_flip_btn")
        shot("kartu-1")
    }

    @Test
    fun tulis() {
        launch()
        vm.openTracing()
        waitFor("tracing") { home.screen == AppScreen.TRACING }
        shot("tulis-0")
        // Screen pixel coordinates read off tulis-0 (the ghost "Aa" glyph).
        val (pos, size) = boundsOf("tracing_canvas")
        fun px(x: Float, y: Float) = (0.5f + (x - 540f) * (2.625f / 3f) / size.width) to
            (0.5f + (y - 1443.5f) * (2.625f / 3f) / size.height)
        fun path(vararg p: Pair<Float, Float>) = (0 until p.size - 1).flatMap { i ->
            (0..12).map { k ->
                val f = k / 12f
                px(p[i].first + (p[i + 1].first - p[i].first) * f, p[i].second + (p[i + 1].second - p[i].second) * f)
            }
        }
        drag("tracing_canvas", path(398f to 1335f, 362f to 1430f, 332f to 1520f, 313f to 1575f))
        drag("tracing_canvas", path(398f to 1335f, 438f to 1430f, 465f to 1520f, 485f to 1575f))
        drag("tracing_canvas", path(342f to 1524f, 398f to 1520f, 455f to 1524f))
        shot("tulis-1")
        val bowl = (0..32).map {
            val a = -0.25 * PI - it / 32.0 * 2 * PI
            px(674f + 100f * cos(a).toFloat(), 1484f + 92f * sin(a).toFloat())
        }
        drag("tracing_canvas", bowl)
        drag("tracing_canvas", path(774f to 1395f, 770f to 1490f, 776f to 1572f))
        shot("tulis-2")
    }

    @Test
    fun ejaBareng() {
        launch()
        attempt("eja0") {
            vm.openSpeaking()
            waitFor("speaking") { home.screen == AppScreen.SPEAKING }
            shot("eja-0")
        }
        attempt("eja1") {
            vm.openPhonicsStudio()
            waitFor("phonics") { home.screen == AppScreen.PHONICS && vm.phonicsState.value.cards.isNotEmpty() }
            shot("eja-1")
        }
        attempt("bareng") {
            toHome()
            vm.openCoPlay()
            waitFor("coplay") { home.screen == AppScreen.COPLAY }
            shot("bareng")
        }
        report()
    }

    @Test
    fun mengaji() {
        launch()
        context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE).edit().putBoolean("use_gemini_tts", false).commit()
        vm.setMengajiEnabled(true); settle()
        vm.openMengaji()
        waitFor("mengaji") { home.screen == AppScreen.MENGAJI }
        attempt("qaidah") {
            shot("qaidah-0")
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithTag("mengaji_tile_0_0").performClick()
            composeRule.mainClock.advanceTimeBy(300)
            shadowOf(Looper.getMainLooper()).idle()
            save("qaidah-1")
            composeRule.mainClock.autoAdvance = true
            settle()
        }
        attempt("juz") {
            click("mengaji_mode_juz30")
            composeRule.onNodeWithTag("juz30_surah_grid").fetchSemanticsNode()
            click("juz30_surah_card_108")
            if (composeRule.onAllNodesWithTagCount("juz30_stage_item_1") > 0) click("juz30_stage_item_1")
            val surahs = Juz30Catalog.loadSurahs(context)
            val surah = surahs.first { it.number == 108 }
            val stage = Juz30PuzzleEngine.buildStages(surah).first()
            val rounds = Juz30PuzzleEngine.generateStageRounds(stage, surah, surahs, seed = 108 * 10000L + stage.stageIndex * 100L + 1L)
            shot("juz-0")
            var first = true
            for (round in rounds) {
                composeRule.mainClock.autoAdvance = false
                when (round) {
                    is Juz30Round.FillBlanks -> {
                        round.blankIndices.forEach { wi ->
                            val norm = Juz30PuzzleEngine.normalizeArabic(round.words[wi])
                            val bi = round.wordBank.indexOfFirst { it.normalized == norm }
                            composeRule.onNodeWithTag("juz30_word_block_$bi").performClick()
                            composeRule.mainClock.advanceTimeBy(400)
                            shadowOf(Looper.getMainLooper()).idle()
                            if (first) { save("juz-1"); first = false }
                        }
                    }
                    is Juz30Round.ContinueAyah -> {
                        val ci = round.choices.indexOfFirst { it.isCorrect }
                        composeRule.onNodeWithTag("juz30_choice_$ci").performClick()
                    }
                    is Juz30Round.MissingAyah -> {
                        val ci = round.choices.indexOfFirst { it.isCorrect }
                        composeRule.onNodeWithTag("juz30_choice_$ci").performClick()
                    }
                }
                composeRule.mainClock.advanceTimeBy(1600)
                composeRule.mainClock.autoAdvance = true
                settle(600)
            }
            settle(900)
            shot("juz-2")
        }
        report()
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
