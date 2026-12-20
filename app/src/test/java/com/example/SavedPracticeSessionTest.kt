package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SavedPracticeItem
import com.example.data.SavedPracticeSession
import com.example.data.SavedPracticeSessionStore
import com.example.data.model.PracticeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavedPracticeSessionTest {

    private fun sampleItem(id: String, withParts: Boolean = false): PracticeItem = PracticeItem(
        id = id,
        skillId = "mat-A-bil-01-s1",
        cpRef = "CP-A-1",
        type = "mcq",
        prompt = "Berapa 2 + 3?",
        audioText = "Berapa dua ditambah tiga?",
        options = listOf("4", "5", "6", "7"),
        answer = "5",
        hint = "Hitung maju 3 langkah dari 2.",
        explanation = "Dua ditambah tiga sama dengan lima.",
        difficulty = 1,
        audioParts = if (withParts) listOf("id_t_plus", "num_2", "num_3") else null,
        explanationParts = if (withParts) listOf("id_exp_eq", "num_5") else null
    )

    private fun sampleSession(
        topicId: String = "mat-A-bil-01",
        currentIndex: Int = 5,
        totalItems: Int = 15
    ): SavedPracticeSession = SavedPracticeSession(
        topicId = topicId,
        subjectId = "matematika",
        elementId = "mat-A-bilangan",
        elementName = "Bilangan",
        fase = "A",
        items = List(totalItems) { idx ->
            SavedPracticeItem.fromPracticeItem(sampleItem("q-$idx", withParts = idx == 0))
        },
        originalItemCount = totalItems,
        currentIndex = currentIndex,
        retryQueuedIds = listOf("q-1"),
        firstPassCorrectCount = 4,
        savedAt = 1_700_000_000_000L
    )

    @Test
    fun roundTripsLiveSpeechPartsAndProgressFraction() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_saved_practice_1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val session = sampleSession(currentIndex = 6, totalItems = 15)
        SavedPracticeSessionStore.save(prefs, childId = 1L, session = session)

        val loaded = SavedPracticeSessionStore.load(prefs, childId = 1L, topicId = "mat-A-bil-01")
        assertNotNull(loaded)
        loaded!!
        assertEquals(6, loaded.currentIndex)
        assertEquals(15, loaded.items.size)
        assertEquals(4, loaded.firstPassCorrectCount)
        assertEquals(listOf("q-1"), loaded.retryQueuedIds)
        assertEquals(6f / 15f, loaded.progressFraction, 0.0001f)

        val restoredFirst = loaded.items.first().toPracticeItem()
        assertEquals(listOf("id_t_plus", "num_2", "num_3"), restoredFirst.audioParts)
        assertEquals(listOf("id_exp_eq", "num_5"), restoredFirst.explanationParts)
    }

    @Test
    fun rejectsUnstartedOrCompletedSessionsAndIsolatesChildren() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_saved_practice_2", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Zero answered questions must NOT be saved as a paused session
        SavedPracticeSessionStore.save(prefs, childId = 1L, session = sampleSession(currentIndex = 0))
        assertNull(SavedPracticeSessionStore.load(prefs, childId = 1L, topicId = "mat-A-bil-01"))

        // Past end index must NOT be saved as a paused session
        SavedPracticeSessionStore.save(prefs, childId = 1L, session = sampleSession(currentIndex = 15))
        assertNull(SavedPracticeSessionStore.load(prefs, childId = 1L, topicId = "mat-A-bil-01"))

        // Valid sessions stay separated by childId
        SavedPracticeSessionStore.save(prefs, childId = 1L, session = sampleSession("mat-A-bil-01", currentIndex = 3))
        SavedPracticeSessionStore.save(prefs, childId = 2L, session = sampleSession("mat-A-bil-01", currentIndex = 8))
        assertEquals(3, SavedPracticeSessionStore.load(prefs, 1L, "mat-A-bil-01")?.currentIndex)
        assertEquals(8, SavedPracticeSessionStore.load(prefs, 2L, "mat-A-bil-01")?.currentIndex)

        // Clearing child 1 does not touch child 2
        SavedPracticeSessionStore.clearAllForChild(prefs, 1L)
        assertTrue(SavedPracticeSessionStore.loadAllForChild(prefs, 1L).isEmpty())
        assertEquals(8, SavedPracticeSessionStore.load(prefs, 2L, "mat-A-bil-01")?.currentIndex)
    }
}
