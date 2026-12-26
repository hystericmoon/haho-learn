package com.example.data

import android.content.SharedPreferences
import com.example.data.model.CurriculumTopic
import com.example.data.model.PracticeItem
import kotlin.random.Random

data class DailyMixEntry(
    val subject: SubjectKey,
    val topic: CurriculumTopic,
    val item: PracticeItem
)

data class DailyMixSession(
    val dateKey: String,
    val entries: List<DailyMixEntry>
) {
    val subjectCount: Int get() = entries.map { it.subject }.toSet().size
}

/**
 * Builds a calm, deterministic 5-question daily mix ("Tantangan Hari Ini") across enabled subjects.
 * Seeded by child cloudKey + local date so reopening on the same day shows a consistent mission.
 */
object DailyMixEngine {
    const val DEFAULT_QUESTION_COUNT = 5
    const val BONUS_STARS = 2

    private fun donePrefKey(cloudKey: Long, dateKey: String): String =
        "daily_mix_done_${cloudKey}_${dateKey}"

    fun isCompletedToday(prefs: SharedPreferences, cloudKey: Long, dateKey: String): Boolean =
        prefs.getBoolean(donePrefKey(cloudKey, dateKey), false)

    fun markCompletedToday(prefs: SharedPreferences, cloudKey: Long, dateKey: String) {
        prefs.edit().putBoolean(donePrefKey(cloudKey, dateKey), true).apply()
    }

    fun buildDailyMix(
        candidates: List<DailyMixEntry>,
        childCloudKey: Long,
        dateKey: String,
        targetKelas: Int,
        count: Int = DEFAULT_QUESTION_COUNT
    ): DailyMixSession {
        if (candidates.isEmpty() || count <= 0) {
            return DailyMixSession(dateKey = dateKey, entries = emptyList())
        }
        val seed = childCloudKey * 31L + dateKey.hashCode().toLong()
        val rng = Random(seed)

        // Prefer current grade first, falling back to any available grade in the same Fase.
        val gradePool = candidates.filter { it.topic.kelas == targetKelas }
            .ifEmpty { candidates }

        val bySubject = gradePool.groupBy { it.subject }.toMutableMap()
        val subjects = bySubject.keys.sortedBy { it.name }.shuffled(rng)
        val picked = mutableListOf<DailyMixEntry>()
        val usedItemIds = mutableSetOf<String>()

        // Pass 1: pick one distinct item from each subject for variety.
        for (subj in subjects) {
            if (picked.size >= count) break
            val pool = bySubject[subj].orEmpty().shuffled(rng)
            val chosen = pool.firstOrNull { usedItemIds.add(it.item.id) }
            if (chosen != null) picked += chosen
        }

        // Pass 2: fill remaining slots randomly without duplicates.
        if (picked.size < count) {
            val remaining = gradePool.shuffled(rng)
            for (entry in remaining) {
                if (picked.size >= count) break
                if (usedItemIds.add(entry.item.id)) picked += entry
            }
        }

        return DailyMixSession(dateKey = dateKey, entries = picked)
    }
}
