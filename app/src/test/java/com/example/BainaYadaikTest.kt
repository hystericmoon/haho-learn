package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import com.example.data.DynamicQuestionEngine
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BainaYadaikTest {

    @Test
    fun `baina yadaik is opt-in and available across all fases for any age`() {
        for (fase in listOf("A", "B", "C")) {
            assertFalse(SubjectKey.BAINA_YADAIK in SubjectKey.availableFor(fase, paiApproved = true, arabicEnabled = true))
            assertTrue(
                SubjectKey.BAINA_YADAIK in SubjectKey.availableFor(
                    fase = fase,
                    paiApproved = false,
                    arabicEnabled = false,
                    bainaYadaikEnabled = true
                )
            )
        }
    }

    @Test
    fun `all 16 units and exams load identically across Fase A, B, and C`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HahoDatabase::class.java)
            .allowMainThreadQueries().build()
        val repo = CurriculumRepository(context, db.hahoDao())

        runBlocking {
            for (fase in listOf("A", "B", "C")) {
                val curricula = repo.loadAllCurriculaForFase(
                    fase = fase,
                    includePai = false,
                    includeArabic = false,
                    includeBainaYadaik = true
                )
                val by = curricula[SubjectKey.BAINA_YADAIK]!!
                assertEquals("baina_yadaik", by.subject)
                assertEquals(2, by.elements.size)
                val allTopics = by.elements.flatMap { it.topics }
                assertEquals(34, allTopics.size)

                // Verify unit 1 hiwar lesson includes bilingual translation & vocab
                val hiwar1 = repo.loadReadingLesson(SubjectKey.BAINA_YADAIK.id, allTopics.first().itemsFile)
                assertTrue(hiwar1.paragraphs.isNotEmpty())
                assertEquals(hiwar1.paragraphs.size, hiwar1.paragraphsId.size)
                assertEquals(hiwar1.paragraphs.size, hiwar1.paragraphsLatin.size)
                assertTrue(hiwar1.vocabulary.isNotEmpty())

                // Verify unit 1 drill preserves Arabic audio & transliteration
                val drillTopic = allTopics[1]
                val items = repo.loadTopicItems(SubjectKey.BAINA_YADAIK.id, drillTopic.itemsFile)
                val session = DynamicQuestionEngine.prepareSessionItems(
                    SubjectKey.BAINA_YADAIK, drillTopic, items, Random(42)
                )
                assertTrue(session.isNotEmpty())
                assertTrue(session.all { !it.audioAr.isNullOrBlank() && !it.latin.isNullOrBlank() })
            }
        }
        db.close()
    }
}
