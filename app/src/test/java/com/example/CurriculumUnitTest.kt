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
    fun `parent PIN format validation and salted SHA-256 verification work accurately`() {
        assertTrue(PinSecurity.isValidPinFormat("2468"))
        assertFalse(PinSecurity.isValidPinFormat("123"))
        assertFalse(PinSecurity.isValidPinFormat("12ab"))

        val hash = PinSecurity.hashPin("2468")
        assertEquals(64, hash.length)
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
    fun `all 7 subjects parse cleanly with Moshi, audio_text, and official CP traceability`() {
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
            "ipas" to listOf("B", "C"),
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

        assertEquals(56, totalTopics)
        assertEquals(43, totalDrills)
        assertEquals(4, totalReadings)
        assertEquals(3, totalScenarios)
        assertEquals(6, totalCreates)
    }

    @Test
    fun `Play-safe auto-update validator blocks unsafe URLs, path traversal, and non-JSON files`() {
        assertTrue(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://sekolah.id/haho/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("http://insecure.example/manifest.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl("https://bad url.id/m.json"))
        assertFalse(com.example.data.update.UpdateValidator.isSafeHttpsUrl(""))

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
}
