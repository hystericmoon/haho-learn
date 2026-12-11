package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import com.example.data.local.HahoDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is Haho Learn`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Haho Learn", appName)
    }

    @Test
    fun `bundled Matematika Fase A-C assets parse cleanly with CP traceability`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = HahoDatabase.getInstance(context)
        val repo = CurriculumRepository(context, db.hahoDao())

        var totalTopics = 0
        var totalItems = 0

        for (fase in listOf("A", "B", "C")) {
            val curriculum = repo.loadMatematikaFase(fase)
            assertEquals("matematika", curriculum.subject)
            assertEquals(fase, curriculum.fase)
            assertEquals("046/H/KR/2025", curriculum.source.cp)
            assertEquals(5, curriculum.elements.size)

            for (element in curriculum.elements) {
                val expectedCpRef = "046/H/KR/2025:${element.id}"
                for (topic in element.topics) {
                    totalTopics++
                    val items = repo.loadTopicItems(topic.itemsFile)
                    assertTrue("Expected >= 5 items for ${topic.id}, got ${items.size}", items.size >= 5)
                    for (item in items) {
                        totalItems++
                        assertEquals(expectedCpRef, item.cpRef)
                        assertTrue("audio_text required for ${item.id}", item.audioText.isNotBlank())
                        assertTrue("explanation required for ${item.id}", item.explanation.isNotBlank())
                        if (item.type == "mcq") {
                            assertTrue(
                                "MCQ answer must be in options for ${item.id}",
                                item.answer in item.options
                            )
                        }
                    }
                }
            }
        }

        assertTrue("topics >= 21, got $totalTopics", totalTopics >= 21)
        assertTrue("items >= 105, got $totalItems", totalItems >= 105)
    }
}
