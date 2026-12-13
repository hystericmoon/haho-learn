package com.example

import com.example.data.DailyMissionEngine
import com.example.data.FlashcardDeckCatalog
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
import com.example.data.local.DailyMissionLogEntity
import com.example.data.local.MistakeItemEntity
import com.example.data.model.CurriculumSkill
import com.example.data.model.CurriculumTopic
import com.example.data.model.MathVisual
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WaveOneStudioTest {

    @Test
    fun dailyMissionStreakCountsConsecutiveDays() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = baseCal.timeInMillis
        val logs = listOf(
            DailyMissionLogEntity(childId = 1L, dateKey = "2026-12-13"),
            DailyMissionLogEntity(childId = 1L, dateKey = "2026-12-12"),
            DailyMissionLogEntity(childId = 1L, dateKey = "2026-12-11"),
            DailyMissionLogEntity(childId = 1L, dateKey = "2026-12-09") // gap on Dec 10
        )

        assertTrue(DailyMissionEngine.isCompletedToday(logs, now))
        assertEquals(3, DailyMissionEngine.computeStreakDays(logs, now))
    }

    @Test
    fun dailyMissionStreakStillActiveFromYesterday() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = baseCal.timeInMillis
        val logs = listOf(
            DailyMissionLogEntity(childId = 1L, dateKey = "2026-12-12"),
            DailyMissionLogEntity(childId = 1L, dateKey = "2026-12-11")
        )

        assertFalse(DailyMissionEngine.isCompletedToday(logs, now))
        assertEquals(2, DailyMissionEngine.computeStreakDays(logs, now))
    }

    @Test
    fun prioritizeMistakesSortsByMissCountAndFiltersByFase() {
        val mistakes = listOf(
            MistakeItemEntity(1L, "mat-A-bil-01-q1", "mat-A-bil-01", "matematika", "A", missCount = 1, lastMissedAt = 100L),
            MistakeItemEntity(1L, "mat-A-bil-02-q2", "mat-A-bil-02", "matematika", "A", missCount = 3, lastMissedAt = 90L),
            MistakeItemEntity(1L, "mat-B-bil-01-q1", "mat-B-bil-01", "matematika", "B", missCount = 5, lastMissedAt = 200L),
            MistakeItemEntity(1L, "aby-u01-q1", "aby-u01-drill", "baina_yadaik", "A", missCount = 2, lastMissedAt = 150L)
        )

        val faseA = DailyMissionEngine.prioritizeMistakes(mistakes, "A", limit = 6)
        assertEquals(listOf("mat-A-bil-02-q2", "aby-u01-q1", "mat-A-bil-01-q1"), faseA.map { it.itemId })

        val faseB = DailyMissionEngine.prioritizeMistakes(mistakes, "B", limit = 6)
        assertEquals(listOf("mat-B-bil-01-q1", "aby-u01-q1"), faseB.map { it.itemId })
    }

    @Test
    fun studyCardCatalogProvidesCardsAndVisualsForDrillSubjects() {
        val sampleTopics = listOf(
            SubjectKey.MATEMATIKA to CurriculumTopic("mat-A-bil-03", "Mengenal Setengah & Seperempat", 2, 1, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json"),
            SubjectKey.MATEMATIKA to CurriculumTopic("mat-A-ukur-01", "Membaca Jam & Uang Koin", 2, 2, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json"),
            SubjectKey.MATEMATIKA to CurriculumTopic("mat-B-geo-01", "Bangun Datar & Jenis Sudut", 4, 3, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json"),
            SubjectKey.IPAS to CurriculumTopic("ipas-B-01", "Tumbuhan & Fotosintesis", 3, 1, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json"),
            SubjectKey.BINGGRIS to CurriculumTopic("eng-A-01", "Greetings, Colors & Numbers 1-10", 1, 1, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json"),
            SubjectKey.PAI to CurriculumTopic("pai-A-01", "Kalimat Thayyibah & Hormat Orang Tua", 1, 1, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json"),
            SubjectKey.PANCASILA to CurriculumTopic("pan-A-simbol-01", "Mengenal Lambang Sila Pancasila", 1, 1, listOf(CurriculumSkill("s1", "d", "drill")), "items/x.json")
        )

        for ((subj, topic) in sampleTopics) {
            val cards = StudyCardCatalog.cardsForTopic(subj, topic, "Elemen")
            assertTrue("Expected study cards for ${topic.id}", cards.isNotEmpty())
            assertNotNull("Expected visual on first study card for ${topic.id}", cards.first().visual)
            assertTrue(cards.all { it.audioText.isNotBlank() && it.body.isNotBlank() })
        }
    }

    @Test
    fun flashcardDeckCatalogAdaptsToGradeAndArabicOptIn() {
        val grade1NoArabic = FlashcardDeckCatalog.decksFor(kelas = 1, arabicEnabled = false, bainaYadaikEnabled = false)
        assertEquals(3, grade1NoArabic.size)
        assertTrue(grade1NoArabic.all { it.cards.isNotEmpty() })

        val grade5WithBaina = FlashcardDeckCatalog.decksFor(kelas = 5, arabicEnabled = false, bainaYadaikEnabled = true)
        assertEquals(4, grade5WithBaina.size)
        assertTrue(grade5WithBaina.any { it.id == "fc_arabic" && it.title.contains("Baina Yadaik") })
    }

    @Test
    fun moshiParsesExtendedMathVisualKinds() {
        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter(MathVisual::class.java)

        val geo = adapter.fromJson("""{"kind":"geometry_shape","shape":"sudut_siku"}""")
        assertEquals("geometry_shape", geo?.kind)
        assertEquals("sudut_siku", geo?.shape)

        val sci = adapter.fromJson("""{"kind":"science_diagram","diagram":"siklus_air"}""")
        assertEquals("science_diagram", sci?.kind)
        assertEquals("siklus_air", sci?.diagram)

        val interactiveClock = adapter.fromJson("""{"kind":"clock","hour":7,"minute":30,"interactive":true}""")
        assertEquals(true, interactiveClock?.interactive)
        assertEquals(7, interactiveClock?.hour)
    }
}
