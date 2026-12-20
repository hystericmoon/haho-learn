package com.example

import com.example.data.CurriculumRepository
import com.example.data.SubjectKey
import com.example.data.local.PinSecurity
import com.example.data.model.CreateLesson
import com.example.data.model.FaseCurriculum
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.ScenarioLesson
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CurriculumUnitTest {

    @Test
    fun `parent PIN format validation and PBKDF2 verification work accurately`() {
        assertTrue(PinSecurity.isValidPinFormat("2468"))
        assertFalse(PinSecurity.isValidPinFormat("123"))
        assertFalse(PinSecurity.isValidPinFormat("12ab"))

        val hash = PinSecurity.hashPin("2468")
        assertTrue(hash.startsWith("pbkdf2\$100000\$"))
        assertEquals(4, hash.split('$').size)
        assertTrue(PinSecurity.verifyPin("2468", hash))
        assertFalse(PinSecurity.verifyPin("1357", hash))
        assertFalse(PinSecurity.verifyPin("2468", null))
    }

    @Test
    fun `kelas maps to correct Kurikulum Merdeka Fase and filters Fase-specific subjects`() {
        assertEquals("A", CurriculumRepository.kelasToFase(1))
        assertEquals("A", CurriculumRepository.kelasToFase(2))
        assertEquals("B", CurriculumRepository.kelasToFase(3))
        assertEquals("B", CurriculumRepository.kelasToFase(4))
        assertEquals("C", CurriculumRepository.kelasToFase(5))
        assertEquals("C", CurriculumRepository.kelasToFase(6))

        // IPAS starts in Fase B; PAI requires parent approval
        val faseADefault = SubjectKey.availableFor("A", paiApproved = false)
        assertFalse(SubjectKey.IPAS in faseADefault)
        assertFalse(SubjectKey.PAI in faseADefault)
        assertTrue(SubjectKey.BINGGRIS in faseADefault)

        val faseBDefault = SubjectKey.availableFor("B", paiApproved = false)
        assertTrue(SubjectKey.IPAS in faseBDefault)
        assertFalse(SubjectKey.PAI in faseBDefault)

        val faseBWithPai = SubjectKey.availableFor("B", paiApproved = true)
        assertTrue(SubjectKey.IPAS in faseBWithPai)
        assertTrue(SubjectKey.PAI in faseBWithPai)
    }

    @Test
    fun `all core subjects parse cleanly with Moshi, audio_text, and official CP traceability`() {
        val moshi = Moshi.Builder().build()
        val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
        val itemsAdapter = moshi.adapter<List<PracticeItem>>(
            Types.newParameterizedType(List::class.java, PracticeItem::class.java)
        )
        val readingAdapter = moshi.adapter(ReadingLesson::class.java)
        val scenarioAdapter = moshi.adapter(ScenarioLesson::class.java)
        val createAdapter = moshi.adapter(CreateLesson::class.java)

        val contentRoot = File("src/main/assets/content")
        assertTrue("Content dir should exist", contentRoot.exists())

        var totalTopics = 0
        var totalDrills = 0
        var totalReadings = 0
        var totalScenarios = 0
        var totalCreates = 0

        val subjectFases = mapOf(
            "matematika" to listOf("A", "B", "C"),
            "bindonesia" to listOf("A", "B", "C"),
            "pancasila" to listOf("A", "B", "C"),
            "seni" to listOf("A", "B", "C"),
            "ipas" to listOf("A", "B", "C"),
            "binggris" to listOf("A", "B", "C"),
            "pai" to listOf("A", "B", "C")
        )

        for ((subject, fases) in subjectFases) {
            val subjectDir = File(contentRoot, subject)
            val expectedCpSource = if (subject == "pai") "BKPDM 020/2026" else "046/H/KR/2025"

            for (fase in fases) {
                val manifestFile = File(subjectDir, "fase_${fase.lowercase()}.json")
                assertTrue("Missing ${manifestFile.path}", manifestFile.exists())

                val curriculum = faseAdapter.fromJson(manifestFile.readText())
                assertNotNull("Failed to parse ${manifestFile.path}", curriculum)
                requireNotNull(curriculum)

                assertEquals(subject, curriculum.subject)
                assertEquals(fase, curriculum.fase)
                assertEquals(expectedCpSource, curriculum.source.cp)

                for (element in curriculum.elements) {
                    val expectedCpRef = "$expectedCpSource:${element.id}"
                    for (topic in element.topics) {
                        totalTopics++
                        if (subject == "pai") {
                            assertTrue(
                                "PAI topic ${topic.id} must be flagged needs_parent_review",
                                topic.needsParentReview
                            )
                        }

                        val file = File(subjectDir, topic.itemsFile)
                        assertTrue("Missing ${file.path}", file.exists())
                        val raw = file.readText()

                        when (topic.primaryActivityType) {
                            "read" -> {
                                val lesson = readingAdapter.fromJson(raw)
                                assertNotNull("Failed reading ${file.path}", lesson)
                                requireNotNull(lesson)
                                assertEquals(expectedCpRef, lesson.cpRef)
                                assertTrue(lesson.paragraphs.isNotEmpty())
                                assertTrue(lesson.audioText.isNotBlank())
                                assertTrue(lesson.questions.isNotEmpty())
                                lesson.questions.forEach { q ->
                                    assertEquals(expectedCpRef, q.cpRef)
                                    assertTrue(q.answer in q.options)
                                }
                                totalReadings++
                            }
                            "scenario" -> {
                                val lesson = scenarioAdapter.fromJson(raw)
                                assertNotNull("Failed scenario ${file.path}", lesson)
                                requireNotNull(lesson)
                                assertEquals(expectedCpRef, lesson.cpRef)
                                assertTrue(lesson.steps.isNotEmpty())
                                lesson.steps.forEach { step ->
                                    assertTrue(step.audioText.isNotBlank())
                                    assertTrue(step.choices.size >= 2)
                                }
                                totalScenarios++
                            }
                            "create", "reflect" -> {
                                val lesson = createAdapter.fromJson(raw)
                                assertNotNull("Failed create ${file.path}", lesson)
                                requireNotNull(lesson)
                                assertEquals(expectedCpRef, lesson.cpRef)
                                assertTrue(lesson.audioText.isNotBlank())
                                assertTrue(lesson.reflectionTags.isNotEmpty())
                                totalCreates++
                            }
                            else -> {
                                val items = itemsAdapter.fromJson(raw).orEmpty()
                                assertTrue("Empty items in ${file.path}", items.isNotEmpty())
                                items.forEach { item ->
                                    assertEquals(expectedCpRef, item.cpRef)
                                    assertTrue("audio_text missing in ${item.id}", item.audioText.isNotBlank())
                                    if (item.type == "mcq") {
                                        assertTrue("Answer not in options: ${item.id}", item.answer in item.options)
                                    }
                                    if (item.type == "order") {
                                        val expectedSet = item.answer.split(",").map { it.trim() }.toSet()
                                        assertEquals("Order answer mismatch in ${item.id}", item.options.toSet(), expectedSet)
                                    }
                                    if (item.type == "match") {
                                        val expectedPairs = item.answer.split("|").map { it.trim() }.toSet()
                                        assertEquals("Match answer mismatch in ${item.id}", item.options.toSet(), expectedPairs)
                                    }
                                }
                                totalDrills++
                            }
                        }
                    }
                }
            }
        }

        assertTrue("topics >= 56, got $totalTopics", totalTopics >= 56)
        assertTrue("drills >= 43, got $totalDrills", totalDrills >= 43)
        assertTrue("readings >= 4, got $totalReadings", totalReadings >= 4)
        assertTrue("scenarios >= 3, got $totalScenarios", totalScenarios >= 3)
        assertTrue("creates >= 6, got $totalCreates", totalCreates >= 6)
        assertTrue("barab subject dir must exist", File(contentRoot, "barab").isDirectory)
        assertTrue("every subject dir is covered or barab", contentRoot.listFiles()!!.filter { it.isDirectory }.map { it.name }.toSet().containsAll(subjectFases.keys + "barab"))
    }

    @Test
    fun `Play-safe auto-update validator blocks unsafe URLs, private hosts, path traversal, and non-JSON files`() {
        assertTrue(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://sekolah.id/haho/manifest.json"))
        assertTrue(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://raw.githubusercontent.com/hystericmoon/haho-learn/main/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("http://insecure.example/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://bad url.id/m.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl(""))
        // SSRF / local network / embedded credential protections
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://localhost/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://printer.local/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://127.0.0.1/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://10.0.0.5/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://172.16.0.1/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://192.168.1.10/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://169.254.169.254/latest/meta-data/"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://[::1]/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://user:pass@sekolah.id/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://sekolah.id/manifest.json\r\nX-Injected: 1"))

        assertTrue(com.example.data.update.UpdateValidator.isSafeRelativeContentPath("matematika/fase_a.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeRelativeContentPath("../evil.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeRelativeContentPath("/etc/passwd.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeRelativeContentPath("payload/app.apk"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeRelativeContentPath("payload/classes.dex"))

        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter(com.example.data.update.UpdateManifest::class.java)
        val parsed = adapter.fromJson(
            """
            {
              "latest_version_code": 2,
              "latest_version_name": "1.1",
              "store_url": "https://play.google.com/store/apps/details?id=com.example",
              "release_notes": "Pembaruan soal IPAS Fase B.",
              "content_version": 3,
              "content_files": [
                {
                  "relative_path": "ipas/fase_b.json",
                  "url": "https://sekolah.id/haho/ipas_b.json"
                }
              ]
            }
            """.trimIndent()
        )
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertTrue(com.example.data.update.UpdateValidator.isAppUpdateNeeded(1, parsed))
        assertFalse(com.example.data.update.UpdateValidator.isAppUpdateNeeded(2, parsed))
        assertTrue(com.example.data.update.UpdateValidator.isContentUpdateNeeded(1, parsed))
        assertFalse(com.example.data.update.UpdateValidator.isContentUpdateNeeded(3, parsed))
    }

    @Test
    fun `WeeklyReportGenerator escapes HTML injection vectors in certificate and report templates`() {
        val report = com.example.report.WeeklyReportData(
            childName = "<script>alert('xss')</script>",
            kelas = 3,
            fase = "B\"><img src=x>",
            generatedDateLabel = "20 Des '26",
            totalStars = 12,
            totalStickers = 3,
            topicsCompletedTotal = 5,
            topicsPlayedLast7Days = 3,
            averageMasteryPercent = 84,
            dueReviewCount = 1,
            portfolioCount = 2,
            elementSummaries = emptyList(),
            recommendationText = "Tetap semangat & belajar!"
        )
        val certHtml = com.example.report.WeeklyReportGenerator.buildCertificateHtml(report)
        assertFalse("Certificate HTML must not contain raw <script>", certHtml.contains("<script>"))
        assertFalse("Certificate HTML must not contain raw <img", certHtml.contains("<img"))
        assertTrue(certHtml.contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;"))
        assertTrue(certHtml.contains("B&quot;&gt;&lt;img src=x&gt;"))
        assertTrue(certHtml.contains("20 Des &#39;26"))
    }

    @Test
    fun `DynamicQuestionEngine generates fresh verified math questions across Kelas 1-6 on every run`() {
        val moshi = Moshi.Builder().build()
        val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
        val itemsAdapter = moshi.adapter<List<PracticeItem>>(
            Types.newParameterizedType(List::class.java, PracticeItem::class.java)
        )

        val mathDir = File("src/main/assets/content/matematika")
        var proceduralTopicsVerified = 0

        for (fase in listOf("a", "b", "c")) {
            val curriculum = faseAdapter.fromJson(File(mathDir, "fase_$fase.json").readText())!!
            for (element in curriculum.elements) {
                for (topic in element.topics) {
                    val bundled = itemsAdapter.fromJson(File(mathDir, topic.itemsFile).readText()).orEmpty()
                    val run1 = com.example.data.DynamicQuestionEngine.prepareSessionItems(
                        subject = SubjectKey.MATEMATIKA,
                        topic = topic,
                        bundledItems = bundled,
                        random = kotlin.random.Random(101)
                    )
                    val run2 = com.example.data.DynamicQuestionEngine.prepareSessionItems(
                        subject = SubjectKey.MATEMATIKA,
                        topic = topic,
                        bundledItems = bundled,
                        random = kotlin.random.Random(909)
                    )
                    assertTrue("Run 1 empty for ${topic.id}", run1.isNotEmpty())
                    assertTrue("Run 2 empty for ${topic.id}", run2.isNotEmpty())

                    (run1 + run2).forEach { item ->
                        assertTrue("Blank prompt in ${item.id}", item.prompt.isNotBlank())
                        assertTrue("Blank answer in ${item.id}", item.answer.isNotBlank())
                        assertTrue("Blank hint in ${item.id}", item.hint.isNotBlank())
                        assertTrue("Blank explanation in ${item.id}", item.explanation.isNotBlank())
                        if (item.type == "mcq") {
                            assertTrue(
                                "Answer '${item.answer}' missing from options ${item.options} in ${item.id}",
                                item.answer in item.options
                            )
                            assertEquals(
                                "Duplicate options in ${item.id}: ${item.options}",
                                item.options.size,
                                item.options.distinct().size
                            )
                        }
                        if (item.type == "order") {
                            val expectedSet = item.answer.split(",").map { it.trim() }.toSet()
                            assertEquals(item.options.toSet(), expectedSet)
                        }
                    }

                    val hasRuntimeGenerator = run1.any { it.id.startsWith("dyn-") }
                    if (hasRuntimeGenerator) {
                        assertFalse(
                            "Dynamic prompts should vary across runs for ${topic.id}",
                            run1.map { it.prompt } == run2.map { it.prompt }
                        )
                        proceduralTopicsVerified++
                    } else if (topic.id != "mat-A-geo-01") {
                        // Bundled-only topic: big bank, default session size, no repeated prompts.
                        assertTrue("Bundled-only ${topic.id} needs >= 30 items, has ${bundled.size}", bundled.size >= 30)
                        assertEquals(
                            "Session size for ${topic.id}",
                            com.example.data.DynamicQuestionEngine.DEFAULT_SESSION_SIZE,
                            run1.size
                        )
                        assertEquals(
                            "Session size for ${topic.id}",
                            com.example.data.DynamicQuestionEngine.DEFAULT_SESSION_SIZE,
                            run2.size
                        )
                        assertEquals("Duplicate prompts in ${topic.id}", bundled.size, bundled.map { it.prompt }.distinct().size)
                    }
                }
            }
        }

        assertTrue("Expected >= 20 procedural topics, got $proceduralTopicsVerified", proceduralTopicsVerified >= 20)
    }

    @Test
    fun `NonMathQuestionGenerator generates valid varied questions across all 22 non-math drill topics and procedural stories`() {
        val moshi = Moshi.Builder().build()
        val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
        val itemsAdapter = moshi.adapter<List<PracticeItem>>(
            Types.newParameterizedType(List::class.java, PracticeItem::class.java)
        )
        val readingAdapter = moshi.adapter(ReadingLesson::class.java)

        val contentRoot = File("src/main/assets/content")
        val subjects = listOf(
            SubjectKey.BINDONESIA to listOf("a", "b", "c"),
            SubjectKey.BINGGRIS to listOf("a", "b", "c"),
            SubjectKey.IPAS to listOf("b", "c"),
            SubjectKey.PANCASILA to listOf("a", "b", "c"),
            SubjectKey.PAI to listOf("a", "b", "c")
        )

        var verifiedDrillTopics = 0
        var verifiedReadingTopics = 0

        for ((subject, fases) in subjects) {
            val subjectDir = File(contentRoot, subject.id)
            for (fase in fases) {
                val cur = faseAdapter.fromJson(File(subjectDir, "fase_$fase.json").readText())!!
                for (el in cur.elements) {
                    for (topic in el.topics) {
                        when (topic.primaryActivityType) {
                            "drill" -> {
                                val bundled = itemsAdapter.fromJson(File(subjectDir, topic.itemsFile).readText()).orEmpty()
                                val r1 = com.example.data.DynamicQuestionEngine.prepareSessionItems(
                                    subject, topic, bundled, kotlin.random.Random(11)
                                )
                                val r2 = com.example.data.DynamicQuestionEngine.prepareSessionItems(
                                    subject, topic, bundled, kotlin.random.Random(97)
                                )
                                assertTrue("Empty run 1 for ${topic.id}", r1.isNotEmpty())
                                assertTrue("Empty run 2 for ${topic.id}", r2.isNotEmpty())
                                (r1 + r2).forEach { item ->
                                    assertTrue(item.prompt.isNotBlank())
                                    assertTrue(item.answer.isNotBlank())
                                    if (item.type == "mcq") {
                                        assertTrue("Missing answer in options for ${item.id}", item.answer in item.options)
                                        assertEquals("Duplicate options in ${item.id}", item.options.size, item.options.distinct().size)
                                    }
                                    if (item.type == "order") {
                                        assertEquals(item.options.toSet(), item.answer.split(",").map { it.trim() }.toSet())
                                    }
                                    if (item.type == "match") {
                                        assertEquals(item.options.toSet(), item.answer.split("|").map { it.trim() }.toSet())
                                    }
                                }
                                val defaultSize = com.example.data.DynamicQuestionEngine.DEFAULT_SESSION_SIZE
                                if (bundled.size > defaultSize && r1.all { !it.id.startsWith("dyn-") }) {
                                    assertEquals("Session size for ${topic.id}", defaultSize, r1.size)
                                }
                                verifiedDrillTopics++
                            }
                            "read" -> {
                                val base = readingAdapter.fromJson(File(subjectDir, topic.itemsFile).readText())!!
                                if (base.listenOnly) {
                                    // Listening lessons stay curated: never replaced by a procedural story.
                                    val kept = com.example.data.DynamicQuestionEngine.prepareReadingLesson(
                                        subject, base, forceProcedural = true, random = kotlin.random.Random(7)
                                    )
                                    assertEquals(base.paragraphs, kept.paragraphs)
                                    assertEquals(base.questions.size, kept.questions.size)
                                    verifiedReadingTopics++
                                    continue
                                }
                                val p1 = com.example.data.DynamicQuestionEngine.prepareReadingLesson(
                                    subject, base, forceProcedural = true, random = kotlin.random.Random(7)
                                )
                                val p2 = com.example.data.DynamicQuestionEngine.prepareReadingLesson(
                                    subject, base, forceProcedural = true, random = kotlin.random.Random(88)
                                )
                                assertTrue(p1.paragraphs.isNotEmpty())
                                assertTrue(p2.paragraphs.isNotEmpty())
                                assertFalse("Procedural reading should vary", p1.paragraphs == p2.paragraphs)
                                p1.questions.forEach { q -> assertTrue(q.answer in q.options) }
                                verifiedReadingTopics++
                            }
                        }
                    }
                }
            }
        }

        assertTrue("Expected >= 22 drill topics, got $verifiedDrillTopics", verifiedDrillTopics >= 22)
        assertTrue("Expected >= 4 reading topics, got $verifiedReadingTopics", verifiedReadingTopics >= 4)
    }

    @Test
    fun `PracticeItem ignores check field and ReadingLesson parses listen_only`() {
        val moshi = Moshi.Builder().build()
        val item = moshi.adapter(PracticeItem::class.java).fromJson(
            """{"id":"x-q1","skill_id":"x-s1","cp_ref":"046/H/KR/2025:x","type":"input","prompt":"2+3=?","audio_text":"Dua tambah tiga","options":[],"answer":"5","hint":"h","explanation":"e","difficulty":1,"check":{"expr":"2+3","fmt":"int"}}"""
        )!!
        assertEquals("5", item.answer)
        assertEquals("2+3", item.check?.get("expr"))
        val lesson = moshi.adapter(ReadingLesson::class.java).fromJson(
            """{"id":"l1","cp_ref":"c","title":"T","scene":"yard","paragraphs":["a"],"audio_text":"a","listen_only":true,"questions":[]}"""
        )!!
        assertTrue(lesson.listenOnly)
        val plain = moshi.adapter(ReadingLesson::class.java).fromJson(
            """{"id":"l2","cp_ref":"c","title":"T","scene":"yard","paragraphs":["a"],"audio_text":"a","questions":[]}"""
        )!!
        assertFalse(plain.listenOnly)
    }

    @Test
    fun `capSessionSize picks configurable count spread across difficulty tiers`() {
        fun mk(i: Int, d: Int) = PracticeItem("i$i", "s", "c", "input", "p$i", "a", emptyList(), "1", "h", "e", d)
        val bank = (1..16).map { mk(it, 1) } + (17..32).map { mk(it, 2) } + (33..40).map { mk(it, 3) }
        val pickedDefault = com.example.data.DynamicQuestionEngine.capSessionSize(bank, kotlin.random.Random(5))
        assertEquals(15, pickedDefault.size)
        assertEquals(6, pickedDefault.count { it.difficulty == 1 })
        assertEquals(6, pickedDefault.count { it.difficulty == 2 })
        assertEquals(3, pickedDefault.count { it.difficulty == 3 })

        val picked10 = com.example.data.DynamicQuestionEngine.capSessionSize(bank, kotlin.random.Random(5), sessionSize = 10)
        assertEquals(10, picked10.size)
        assertEquals(4, picked10.count { it.difficulty == 1 })
        assertEquals(4, picked10.count { it.difficulty == 2 })
        assertEquals(2, picked10.count { it.difficulty == 3 })

        val picked20 = com.example.data.DynamicQuestionEngine.capSessionSize(bank, kotlin.random.Random(5), sessionSize = 20)
        assertEquals(20, picked20.size)
        assertEquals(8, picked20.count { it.difficulty == 1 })
        assertEquals(8, picked20.count { it.difficulty == 2 })
        assertEquals(4, picked20.count { it.difficulty == 3 })

        val skewed = (1..30).map { mk(it, 1) } + (31..32).map { mk(it, 3) }
        val p2 = com.example.data.DynamicQuestionEngine.capSessionSize(skewed, kotlin.random.Random(5))
        assertEquals(15, p2.size)
        assertEquals(15, p2.map { it.id }.distinct().size)
        assertEquals(5, com.example.data.DynamicQuestionEngine.capSessionSize(bank.take(5), kotlin.random.Random(1)).size)
    }

    @Test
    fun `SpacedRepetitionScheduler advances Leitner boxes, resets on errors, and sorts due skills`() {
        val now = 1_700_000_000_000L
        val (box1, due1) = com.example.data.SpacedRepetitionScheduler.computeNextSchedule(0, isCorrect = true, nowMillis = now)
        assertEquals(1, box1)
        assertTrue(due1 > now)

        val (resetBox, dueNow) = com.example.data.SpacedRepetitionScheduler.computeNextSchedule(4, isCorrect = false, nowMillis = now)
        assertEquals(0, resetBox)
        assertEquals(now, dueNow)

        val skills = listOf(
            com.example.data.local.SkillMasteryEntity(1L, "s-strong", "matematika", "A", 5, 5, 95, now, reviewBox = 3, nextReviewAt = now + 86_400_000L),
            com.example.data.local.SkillMasteryEntity(1L, "s-weak", "matematika", "A", 2, 1, 40, now, reviewBox = 0, nextReviewAt = now - 1000L),
            com.example.data.local.SkillMasteryEntity(1L, "s-due", "bindonesia", "A", 4, 3, 75, now, reviewBox = 1, nextReviewAt = now - 5000L)
        )
        val due = com.example.data.SpacedRepetitionScheduler.getDueSkills(skills, fase = "A", nowMillis = now)
        assertEquals(listOf("s-weak", "s-due"), due.map { it.skillId })

        // Low mastery alone no longer makes a skill due; only nextReviewAt (or never reviewed rule) does.
        val lowButScheduled = com.example.data.local.SkillMasteryEntity(1L, "s-low-later", "matematika", "A", 3, 1, 30, now, reviewBox = 1, nextReviewAt = now + 86_400_000L)
        assertFalse(com.example.data.SpacedRepetitionScheduler.isDueForReview(lowButScheduled, now))
        assertTrue(com.example.data.SpacedRepetitionScheduler.isDueForReview(lowButScheduled, now + 86_400_000L))
        val neverTried = lowButScheduled.copy(skillId = "s-new", totalAttempts = 0, nextReviewAt = 0L)
        assertFalse(com.example.data.SpacedRepetitionScheduler.isDueForReview(neverTried, now))
    }

    @Test
    fun `PhonicsEngine builds ID and EN decks and scores spoken pronunciation accurately`() {
        val idDeck = com.example.data.PhonicsEngine.generateDeck(com.example.data.PhonicsMode.INDONESIAN_SYLLABLES, kelas = 1, count = 6, rng = kotlin.random.Random(1))
        val enDeck = com.example.data.PhonicsEngine.generateDeck(com.example.data.PhonicsMode.ENGLISH_WORDS, kelas = 4, count = 6, rng = kotlin.random.Random(2))
        assertEquals(6, idDeck.size)
        assertEquals(6, enDeck.size)
        assertTrue(idDeck.all { it.syllables.isNotEmpty() && !it.isEnglish })
        assertTrue(enDeck.all { it.syllables.isNotEmpty() && it.isEnglish })

        val (exactOk, exactScore) = com.example.data.PhonicsEngine.evaluateSpokenMatch("Good morning", listOf("good morning"))
        assertTrue(exactOk)
        assertEquals(100, exactScore)

        val (closeOk, closeScore) = com.example.data.PhonicsEngine.evaluateSpokenMatch("matahari", listOf("matahar"))
        assertTrue(closeOk)
        assertTrue(closeScore >= 80)

        val (wrongOk, _) = com.example.data.PhonicsEngine.evaluateSpokenMatch("pelangi", listOf("kursi"))
        assertFalse(wrongOk)
    }

    @Test
    fun `AdventureEngine builds Salaf-aligned sequential Rihlah Ilmu chapters and WeeklyReportGenerator formats reports`() {
        val moshi = Moshi.Builder().build()
        val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
        val contentRoot = File("src/main/assets/content")
        val curricula = linkedMapOf(
            SubjectKey.MATEMATIKA to faseAdapter.fromJson(File(contentRoot, "matematika/fase_a.json").readText())!!,
            SubjectKey.BINDONESIA to faseAdapter.fromJson(File(contentRoot, "bindonesia/fase_a.json").readText())!!,
            SubjectKey.PANCASILA to faseAdapter.fromJson(File(contentRoot, "pancasila/fase_a.json").readText())!!
        )

        val chaptersInitial = com.example.data.AdventureEngine.buildAdventureChapters(
            selectedKelas = 1,
            showAllFase = false,
            allCurricula = curricula,
            progressByTopic = emptyMap()
        )
        val allStops = chaptersInitial.flatMap { it.stops }
        assertTrue(allStops.size >= 3)
        assertEquals(com.example.data.AdventureStopStatus.CURRENT, allStops.first().status)
        assertEquals(com.example.data.AdventureStopStatus.LOCKED, allStops[1].status)

        // Ensure no musical instruments or temple references appear in stickers or adventure landmarks
        val forbidden = listOf("angklung", "gamelan", "borobudur", "sasando", "kolintang", "tifa", "kendang")
        val catalogText = CurriculumRepository.STICKER_CATALOG.joinToString(" ") { "${it.title} ${it.album}" }.lowercase()
        val adventureText = chaptersInitial.joinToString(" ") { ch ->
            "${ch.title} ${ch.treasureName} " + ch.stops.joinToString(" ") { "${it.landmarkName} ${it.storyPrompt}" }
        }.lowercase()
        forbidden.forEach { bad ->
            assertFalse("Forbidden token '$bad' in sticker catalog", catalogText.contains(bad))
            assertFalse("Forbidden token '$bad' in adventure text", adventureText.contains(bad))
        }

        // Complete stop #1 -> stop #2 becomes CURRENT automatically
        val firstTopic = allStops.first().topic
        val progress = mapOf(
            firstTopic.id to com.example.data.local.TopicProgressEntity(
                childId = 1L,
                topicId = firstTopic.id,
                subject = allStops.first().subject.id,
                fase = "A",
                elementId = allStops.first().elementId,
                bestScore = 5,
                totalQuestions = 5,
                starsEarned = 3,
                completedCount = 1
            )
        )
        val chaptersAfter = com.example.data.AdventureEngine.buildAdventureChapters(
            selectedKelas = 1,
            showAllFase = false,
            allCurricula = curricula,
            progressByTopic = progress
        ).flatMap { it.stops }
        assertEquals(com.example.data.AdventureStopStatus.COMPLETED, chaptersAfter[0].status)
        assertEquals(com.example.data.AdventureStopStatus.CURRENT, chaptersAfter[1].status)

        // Weekly report plain text & HTML generation
        val reportData = com.example.report.WeeklyReportGenerator.buildReportData(
            childName = "Zaid",
            kelas = 1,
            fase = "A",
            totalStars = 12,
            totalStickers = 4,
            progressByTopic = progress,
            masteryBySkill = emptyMap(),
            portfolioEntries = emptyList(),
            elementSummaries = emptyList()
        )
        val plain = com.example.report.WeeklyReportGenerator.buildPlainTextReport(reportData)
        val html = com.example.report.WeeklyReportGenerator.buildPrintableHtml(reportData)
        assertTrue(plain.contains("Zaid"))
        assertTrue(plain.contains("Kelas 1"))
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("Zaid"))

        // Natural speech expansion check
        val spoken = com.example.audio.IndonesianTtsSpeaker.formatNaturalSpeech("Rp5.000 + 1/2 = 2 × 3", useEnglish = false)
        assertTrue(spoken.contains("rupiah"))
        assertTrue(spoken.contains("ditambah"))
        assertTrue(spoken.contains("setengah"))
        assertTrue(spoken.contains("kali"))
    }
}
