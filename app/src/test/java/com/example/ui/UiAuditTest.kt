package com.example.ui

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.HahoAppContent
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import com.example.data.model.CurriculumTopic
import com.example.data.AdventureStopStatus
import com.example.data.update.AppUpdateManager
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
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
 * Screenshot + flow audit harness. Skipped unless env HAHO_UI_AUDIT=1.
 * Output dir: env HAHO_UI_AUDIT_OUT (default build/ui-audit).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class UiAuditTest(
    private val device: String,
    private val qualifiers: String,
    private val fontScale: Float
) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun devices(): List<Array<Any>> = listOf(
            arrayOf("s-phone", "w360dp-h800dp-port-xxhdpi", 1f),
            arrayOf("s-tab2560", "w1280dp-h800dp-land-xhdpi", 1f),
            arrayOf("s-tab3200", "w1280dp-h854dp-land-400dpi", 1f),
            arrayOf("phone-small", "w360dp-h640dp-port-hdpi", 1f),
            arrayOf("phone", "w411dp-h891dp-port-xxhdpi", 1f),
            arrayOf("phone-land", "w891dp-h411dp-land-xxhdpi", 1f),
            arrayOf("foldable", "w673dp-h841dp-port-xhdpi", 1f),
            arrayOf("tablet7", "w600dp-h960dp-port-hdpi", 1f),
            arrayOf("tablet7-land", "w960dp-h600dp-land-hdpi", 1f),
            arrayOf("tablet10", "w800dp-h1280dp-port-mdpi", 1f),
            arrayOf("tablet10-land", "w1280dp-h800dp-land-mdpi", 1f),
            // Samsung Galaxy Tab S2 (the target device): 2048x1536 at xhdpi = 1024x768dp, minus status + nav bars.
            arrayOf("tabs2-land", "w1024dp-h696dp-land-xhdpi", 1f),
            arrayOf("tabs2", "w768dp-h952dp-port-xhdpi", 1f),
            arrayOf("phone-font130", "w411dp-h891dp-port-xxhdpi", 1.3f),
            arrayOf("tablet10-land-font130", "w1280dp-h800dp-land-mdpi", 1.3f),
        )
    }

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var vm: HahoViewModel
    private lateinit var scenario: ActivityScenario<ComponentActivity>
    private lateinit var outRoot: File
    private lateinit var devDir: File
    private val report = JSONArray()
    private var stepNo = 0
    private var density = 1f

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun settle(ms: Long = 250) {
        repeat(3) { idle(); Thread.sleep(ms / 3) }
        idle()
    }

    private fun waitFor(timeoutMs: Long = 15000, cond: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            idle()
            if (cond()) { settle(150); return true }
            Thread.sleep(50)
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
    fun journey() {
        assumeTrue("set HAHO_UI_AUDIT=1 to run", System.getenv("HAHO_UI_AUDIT") == "1")
        outRoot = File(System.getenv("HAHO_UI_AUDIT_OUT") ?: "build/ui-audit")
        devDir = File(outRoot, device).also { it.deleteRecursively(); it.mkdirs() }

        RuntimeEnvironment.setQualifiers("+$qualifiers")
        if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
        val context = ApplicationProvider.getApplicationContext<Context>()
        density = context.resources.displayMetrics.density
        resetDb(context)
        context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE).edit().clear()
            .putBoolean("use_gemini_tts", false).commit()
        context.getSharedPreferences("haho_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val dao = HahoDatabase.getInstance(context).hahoDao()
        val repo = CurriculumRepository(context, dao)
        // Disable the startup network update check before the ViewModel reads the profile.
        runBlocking(Dispatchers.IO) {
            repo.ensureDefaultChildProfile()
            repo.setAutoUpdateEnabled(false)
        }
        vm = HahoViewModel(
            repository = repo,
            cloudSyncRepository = null,
            updateManager = AppUpdateManager(context),
            speaker = IndonesianTtsSpeaker(context),
            audioPrefs = context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE),
            currentUserId = "",
            currentUserEmail = null,
            currentUserDisplayName = null
        )

        scenario = ActivityScenario.launch(ComponentActivity::class.java)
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
        settle()

        try {
            runJourney()
        } finally {
            File(devDir, "report.json").writeText(report.toString(2))
            writeRoot()
            scenario.close()
        }
    }

    private fun writeRoot() {
        val all = JSONArray()
        outRoot.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name }?.forEach { d ->
            val r = File(d, "report.json")
            if (r.exists()) {
                val a = JSONArray(r.readText())
                for (i in 0 until a.length()) all.put(a.get(i))
            }
        }
        File(outRoot, "report.json").writeText(all.toString(2))
    }

    // ---------------- journey ----------------

    private val home get() = vm.homeState.value
    private val practice get() = vm.practiceState.value

    private fun skip(name: String, reason: String) {
        stepNo++
        val label = "%02d-%s".format(stepNo, name)
        report.put(JSONObject().put("device", device).put("step", label).put("png", JSONObject.NULL)
            .put("findings", JSONArray().put(JSONObject().put("type", "skipped").put("detail", reason))))
    }

    private fun step(name: String, scrolled: Boolean = false, block: () -> Unit) {
        stepNo++
        val label = "%02d-%s".format(stepNo, name)
        try {
            block()
            settle()
            capture(label)
            if (scrolled) {
                scrollToEnd()
                settle()
                capture("$label-scrolled")
            }
        } catch (t: Throwable) {
            val trace = t.stackTrace.take(6).joinToString(" <- ") { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }
            report.put(JSONObject().put("device", device).put("step", label).put("png", JSONObject.NULL)
                .put("findings", JSONArray().put(JSONObject().put("type", "error")
                    .put("detail", "${t::class.simpleName}: ${t.message?.take(300)} @ $trace"))))
            try { capture("$label-error") } catch (_: Throwable) {}
        }
    }

    private fun scrollToEnd() {
        val root = composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().first()
        fun find(n: SemanticsNode): SemanticsNode? {
            val range = n.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
            if (range != null && n.config.contains(SemanticsActions.ScrollBy) && range.maxValue() > 0f) return n
            n.children.forEach { c -> find(c)?.let { return it } }
            return null
        }
        val sc = find(root) ?: return
        repeat(4) {
            sc.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, 100000f)
            settle(150)
        }
    }

    private fun capture(label: String) {
        val bmp = drawRoot()
        val png = File(devDir, "$label.png")
        png.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        // An open dialog is a second root: check every root.
        val roots = composeRule.onAllNodes(isRoot()).fetchSemanticsNodes()
        val unmerged = composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
        val findings = JSONArray()
        roots.zip(unmerged).forEach { (merged, raw) ->
            val a = analyse(merged, raw)
            for (i in 0 until a.length()) findings.put(a.get(i))
        }
        report.put(JSONObject().put("device", device).put("step", label).put("png", png.absolutePath)
            .put("size", "${bmp.width}x${bmp.height}").put("findings", findings))
    }

    /** Software-draws the activity's decor view. captureToImage times out waiting for a Choreographer frame under Robolectric. */
    private fun drawRoot(): android.graphics.Bitmap {
        var bmp: android.graphics.Bitmap? = null
        scenario.onActivity { act ->
            val v = act.window.decorView
            val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
            bmp = b
        }
        return bmp!!
    }

    private fun analyse(root: SemanticsNode, unmergedRoot: SemanticsNode): JSONArray {
        val out = JSONArray()
        val seen = HashSet<String>()
        fun add(type: String, label: String, detail: String) {
            if (seen.add("$type|$label|$detail")) {
                out.put(JSONObject().put("type", type).put("element", label).put("detail", detail))
            }
        }
        val rootW = root.boundsInRoot.width
        val clickables = ArrayList<Pair<String, androidx.compose.ui.geometry.Rect>>()
        val ignoredDupTags = listOf("mcq_option_", "reading_option_", "mengaji_tile_", "story_card_", "juz30_surah_card_", "juz30_stage_item_", "keypad_", "pin_digit_", "scratchpad_")
        val ignoredDupLabels = setOf("+", "-", "×", "÷", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "←", "→", "▲", "▼", "✓", "Buka", "Main", "Mulai", "Pilih", "Lanjut")
        fun label(n: SemanticsNode): String {
            val c = n.config
            val text = c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
            val cd = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
            val tag = c.getOrNull(SemanticsProperties.TestTag)
            return listOfNotNull(text?.takeIf { it.isNotBlank() }?.take(50),
                cd?.takeIf { it.isNotBlank() }?.let { "cd:" + it.take(50) },
                tag?.let { "tag:$it" }).joinToString(" | ")
        }
        fun walk(n: SemanticsNode, inHScroll: Boolean) {
            val c = n.config
            val b = n.boundsInRoot
            val hs = inHScroll || c.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
            val clickable = c.contains(SemanticsActions.OnClick)
            val lbl = label(n)
            val tag = c.getOrNull(SemanticsProperties.TestTag) ?: ""
            val empty = b.width <= 0f || b.height <= 0f // unplaced / hidden-tab nodes: not on screen
            val wDp = b.width / density
            val hDp = b.height / density
            if (!empty && clickable && (wDp < 47.5f || hDp < 47.5f)) {
                add("small_target", lbl, "%.0fx%.0fdp".format(wDp, hDp))
            }
            val hasText = c.getOrNull(SemanticsProperties.Text)?.any { it.text.isNotBlank() } == true
            val hasCd = !c.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty()
            val isImage = c.getOrNull(SemanticsProperties.Role) == Role.Image
            if (!empty && ((clickable && !hasText && !hasCd) || (isImage && !hasCd))) {
                add("unlabeled_control", lbl.ifEmpty { "(no label)" }, "%.0fx%.0fdp at (%.0f,%.0f)dp".format(wDp, hDp, b.left / density, b.top / density))
            }
            if (!empty && !hs && (b.left < -1f || b.right > rootW + 1f)) {
                add("offscreen", lbl.ifEmpty { "(node)" }, "x=%.0f..%.0fdp, root width %.0fdp".format(b.left / density, b.right / density, rootW / density))
            }
            if (!empty && clickable && ignoredDupTags.none { tag.startsWith(it) }) {
                val dupKey = (c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.trim()?.takeIf { it.isNotBlank() }
                    ?: c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.trim()?.takeIf { it.isNotBlank() })
                if (dupKey != null && dupKey.length >= 2 && dupKey !in ignoredDupLabels) {
                    clickables.add(dupKey to b)
                }
            }
            n.children.forEach { walk(it, hs) }
        }
        walk(root, false)
        // Flag duplicate visible clickable labels that occupy distinct areas on screen.
        clickables.groupBy { it.first.lowercase() }.forEach { (_, items) ->
            if (items.size >= 2) {
                val distinct = mutableListOf<androidx.compose.ui.geometry.Rect>()
                items.forEach { (_, rect) ->
                    val overlaps = distinct.any { d ->
                        val dx = kotlin.math.abs(d.center.x - rect.center.x)
                        val dy = kotlin.math.abs(d.center.y - rect.center.y)
                        dx < 8f * density && dy < 8f * density
                    }
                    if (!overlaps) distinct.add(rect)
                }
                if (distinct.size >= 2) {
                    val coords = distinct.joinToString(", ") { "(%.0f,%.0f)dp".format(it.left / density, it.top / density) }
                    add("duplicate_button", items.first().first.take(50), "${distinct.size}x at $coords")
                }
            }
        }
        // Unmerged: a clickable card's merged node only exposes the layout of its first Text.
        fun walkText(n: SemanticsNode) {
            val c = n.config
            val b = n.boundsInRoot
            val lbl = label(n)
            val empty = b.width <= 0f || b.height <= 0f
            val wDp = b.width / density
            val hDp = b.height / density
            val results = ArrayList<TextLayoutResult>()
            c.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            if (!empty) results.firstOrNull()?.let { r ->
                val ellipsized = (0 until r.lineCount).any { r.isLineEllipsized(it) }
                val contentW = (0 until r.lineCount).maxOfOrNull { r.getLineRight(it) - r.getLineLeft(it) } ?: 0f
                val overW = contentW - r.size.width > 2f
                val overH = r.multiParagraph.height - r.size.height > 2f
                if (ellipsized || overW || overH) {
                    add("text_clipped", lbl, (if (ellipsized) "ellipsized " else "") + (if (overW) "overW(${contentW}>${r.size.width}) " else "") + (if (overH) "overH(${r.multiParagraph.height}>${r.size.height}) " else "") + "lines=${r.lineCount} box=%.0fx%.0fdp".format(wDp, hDp))
                }
            }
            n.children.forEach { walkText(it) }
        }
        walkText(unmergedRoot)
        return out
    }

    // ---------------- actions ----------------

    private fun openSubject(s: SubjectKey): Boolean {
        vm.selectSubject(s)
        return waitFor { home.curriculum?.subject == s.id }
    }

    private fun topicsOf(type: String): List<CurriculumTopic> =
        home.curriculum?.elements?.flatMap { it.topics }
            ?.filter { it.primaryActivityType in type.split(",") && it.kelas == home.selectedKelas }
            .orEmpty()

    private fun elementOf(t: CurriculumTopic) =
        home.curriculum!!.elements.first { e -> e.topics.any { it.id == t.id } }

    private fun start(t: CurriculumTopic) {
        val e = elementOf(t)
        vm.startTopic(t, e.id, e.name)
    }

    private fun exitToHome() {
        vm.exitActivity()
        waitFor { home.screen == AppScreen.HOME }
    }

    /** Starts drill topics (current subject) until the first item has [type]; returns false if none. */
    private fun startDrillWithType(type: String): Boolean {
        for (t in topicsOf("drill")) {
            start(t)
            if (!waitFor(5000) { home.screen == AppScreen.PRACTICE && practice.currentItem != null }) continue
            if (practice.currentItem?.type == type) return true
            exitToHome()
        }
        return false
    }

    private fun answerCurrent(correct: Boolean): Boolean {
        val item = practice.currentItem ?: return false
        when (item.type) {
            "mcq" -> {
                val opt = if (correct) item.answer else item.options.firstOrNull { it != item.answer } ?: return false
                vm.selectMcqOption(opt)
            }
            "input" -> {
                vm.clearInput()
                val txt = if (correct) item.answer else "9999"
                txt.forEach { vm.appendInputChar(it.toString()) }
            }
            else -> return false
        }
        settle(100)
        vm.submitAnswer()
        return waitFor(5000) { practice.isSubmitted }
    }

    private fun runJourney() {
        // 01 grade picker (first run)
        step("grade-picker") { check(waitFor { home.screen == AppScreen.GRADE_PICKER }) { "grade picker not shown, screen=${home.screen}" } }

        // 02 home kelas 1
        step("home-kelas1", scrolled = true) {
            vm.selectKelas(1)
            check(waitFor { home.screen == AppScreen.HOME && home.curriculum != null && home.adventureChapters.isNotEmpty() }) { "home not ready" }
        }

        // 03 subject Matematika
        step("home-matematika-subject") { check(openSubject(SubjectKey.MATEMATIKA)) { "matematika not loaded" } }

        // 04-07 practice
        var havePractice = false
        if (startDrillWithType("mcq")) havePractice = true
        if (havePractice) {
            step("practice-mcq") { }
            step("practice-mcq-wrong") { check(answerCurrent(false)) { "wrong answer failed" } }
            step("practice-after-correct") {
                vm.continueToNextItem()
                settle()
                if (!answerCurrent(true)) {
                    // retry-queue puts the missed item at the end; answer whatever type is possible
                    error("could not answer next item (type=${practice.currentItem?.type})")
                }
            }
            exitToHome()
        } else {
            skip("practice-mcq", "no kelas-1 drill topic starts with an mcq item")
            skip("practice-mcq-wrong", "no mcq"); skip("practice-after-correct", "no mcq")
        }
        if (startDrillWithType("input")) {
            step("practice-input") { }
            step("practice-input-typed") {
                val item = practice.currentItem!!
                item.answer.take(1).forEach { vm.appendInputChar(it.toString()) }
            }
            exitToHome()
        } else {
            skip("practice-input", "no kelas-1 drill topic starts with an input item")
        }

        // 08 reading
        runTopicStep("reading-bindonesia", SubjectKey.BINDONESIA, "read", AppScreen.READING)
        runTopicStep("scenario-pancasila", SubjectKey.PANCASILA, "scenario", AppScreen.SCENARIO)
        runTopicStep("create-reflect-seni", SubjectKey.SENI, "create,reflect", AppScreen.CREATE_REFLECT)

        // 11 phonics
        step("phonics") {
            vm.openPhonicsStudio()
            check(waitFor { home.screen == AppScreen.PHONICS && vm.phonicsState.value.cards.isNotEmpty() }) { "phonics not ready" }
        }
        exitToHome()

        // 12 adventure stop
        val stop = home.adventureChapters.flatMap { it.stops }.firstOrNull { it.status == AdventureStopStatus.CURRENT }
        if (stop != null) {
            step("adventure-stop") {
                vm.startAdventureStop(stop)
                check(waitFor(8000) { home.screen != AppScreen.HOME }) { "adventure stop did not leave home" }
            }
            exitToHome()
        } else skip("adventure-stop", "no CURRENT adventure stop")

        // 13-14 parent
        step("parent-pin-create") {
            vm.openParentArea()
            check(waitFor { home.screen == AppScreen.PARENT_PIN_GATE }) { "pin gate not shown" }
        }
        step("parent-dashboard", scrolled = true) {
            repeat(2) { "1234".forEach { c -> vm.appendParentPinDigit(c.toString()) }; settle(300) }
            check(waitFor(10000) { home.screen == AppScreen.PARENT_DASHBOARD }) { "dashboard not shown, screen=${home.screen}" }
        }
        exitToHome()

        // 15-16 kelas 5
        step("home-kelas5", scrolled = true) {
            vm.selectKelas(5)
            check(waitFor { home.screen == AppScreen.HOME && home.selectedKelas == 5 && home.activeFase == "C" && home.curriculum?.fase == "C" }) { "kelas 5 home not ready" }
            waitFor { home.adventureChapters.isNotEmpty() }
        }
        openSubject(SubjectKey.MATEMATIKA)
        val t5 = topicsOf("drill").firstOrNull()
        if (t5 != null) {
            step("practice-kelas5") {
                start(t5)
                check(waitFor { home.screen == AppScreen.PRACTICE && practice.currentItem != null }) { "practice k5 not started" }
            }
        } else skip("practice-kelas5", "no kelas-5 drill topic")

        // Appended last so earlier step numbers stay stable.
        if (home.screen != AppScreen.HOME) exitToHome()
        vm.selectKelas(1)
        waitFor { home.screen == AppScreen.HOME && home.selectedKelas == 1 && home.curriculum?.fase == "A" }

        step("scenario-answered", scrolled = true) {
            check(openSubject(SubjectKey.PANCASILA)) { "pancasila not loaded" }
            start(topicsOf("scenario").first())
            check(waitFor(8000) { home.screen == AppScreen.SCENARIO && vm.scenarioState.value.currentStep != null }) { "scenario not started" }
            vm.selectScenarioChoice(vm.scenarioState.value.currentStep!!.choices.first())
        }
        exitToHome()

        step("flashcards-flipped", scrolled = true) {
            vm.openFlashcards()
            check(waitFor { home.screen == AppScreen.FLASHCARDS }) { "flashcards not shown" }
            composeRule.onNodeWithTag("flashcard_flip_btn").performClick()
        }
        exitToHome()

        step("adventure-map", scrolled = true) {
            vm.selectHomeRoom("today", viewingMap = true)
            check(waitFor { home.viewingAdventureMap && home.adventureChapters.isNotEmpty() }) { "map not ready" }
        }
        vm.selectHomeRoom("today")

        listOf(
            Triple("tracing", AppScreen.TRACING, vm::openTracing),
            Triple("speaking", AppScreen.SPEAKING, vm::openSpeaking),
            Triple("scrapbook", AppScreen.SCRAPBOOK, vm::openScrapbook),
            Triple("coplay", AppScreen.COPLAY, vm::openCoPlay),
            Triple("mengaji", AppScreen.MENGAJI, vm::openMengaji)
        ).forEach { (name, screen, open) ->
            step(name, scrolled = true) {
                open()
                check(waitFor { home.screen == screen }) { "$name not shown, screen=${home.screen}" }
            }
            exitToHome()
        }

        vm.openParentArea()
        waitFor { home.screen == AppScreen.PARENT_PIN_GATE }
        "1234".forEach { c -> vm.appendParentPinDigit(c.toString()) }
        waitFor(10000) { home.screen == AppScreen.PARENT_DASHBOARD }
        listOf("ringkasan", "kurikulum", "pengaturan").forEachIndexed { tab, name ->
            step("parent-$name", scrolled = true) {
                check(home.screen == AppScreen.PARENT_DASHBOARD) { "dashboard not shown, screen=${home.screen}" }
                vm.selectParentTab(tab)
            }
        }
        exitToHome()

        // Home rooms: subjects, studio, works
        listOf("subjects", "studio", "works").forEach { room ->
            step("home-$room", scrolled = true) {
                vm.selectHomeRoom(room)
                check(waitFor { home.screen == AppScreen.HOME && home.activeHomeRoomId == room }) { "home room $room not shown" }
            }
        }
        vm.selectHomeRoom("today")

        // Pojok Cerita (library + opened reader)
        step("story-corner-library", scrolled = true) {
            vm.openStoryCorner()
            check(waitFor { home.screen == AppScreen.STORY_CORNER }) { "story corner not shown" }
        }
        step("story-corner-reader") {
            val cards = composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("story_card_sirah_amanah"))
            if (cards.fetchSemanticsNodes().isNotEmpty()) {
                cards[0].performClick()
            } else {
                // fallback: click first story card in tree
                val root = composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().first()
                fun findCard(n: SemanticsNode): SemanticsNode? {
                    val t = n.config.getOrNull(SemanticsProperties.TestTag)
                    if (t != null && t.startsWith("story_card_")) return n
                    n.children.forEach { c -> findCard(c)?.let { return it } }
                    return null
                }
                findCard(root)?.config?.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
            }
            settle(200)
        }
        exitToHome()

        // Mengaji switched to Puzzle Juz 30
        step("mengaji-juz30", scrolled = true) {
            vm.openMengaji()
            check(waitFor { home.screen == AppScreen.MENGAJI }) { "mengaji not shown" }
            val juzBtns = composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("mengaji_mode_juz30"))
            if (juzBtns.fetchSemanticsNodes().isNotEmpty()) {
                juzBtns[0].performClick()
                settle(300)
            }
        }
        exitToHome()

        // Mini-game (Susun Batik)
        step("minigame-susun-batik") {
            vm.openSusunBatik()
            check(waitFor { home.screen == AppScreen.SUSUN_BATIK }) { "susun batik not shown" }
        }
        exitToHome()
    }

    private fun runTopicStep(name: String, subject: SubjectKey, type: String, screen: AppScreen) {
        if (home.screen != AppScreen.HOME) exitToHome()
        if (!openSubject(subject)) { skip(name, "subject ${subject.id} not loadable"); return }
        val t = topicsOf(type).firstOrNull()
        if (t == null) { skip(name, "no $type topic for kelas ${home.selectedKelas} in ${subject.id}"); return }
        step(name) {
            start(t)
            check(waitFor(8000) { home.screen == screen }) { "screen ${home.screen}, expected $screen" }
        }
        exitToHome()
    }
}
