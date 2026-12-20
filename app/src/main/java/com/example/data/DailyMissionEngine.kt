package com.example.data

import com.example.data.local.DailyMissionLogEntity
import com.example.data.local.MistakeItemEntity
import java.util.Calendar
import java.util.Locale

/**
 * Pure helper for the 5-minute Daily Mission ("Misi Harian") and streak calculations.
 * Uses only java.util.Calendar so it works safely on Android 7.0 (API 24) without desugaring issues.
 */
object DailyMissionEngine {

    const val TARGET_SESSION_SIZE = 8
    const val MAX_MISTAKE_SLOTS = 3
    const val MAX_REVIEW_SLOTS = 2

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return formatDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDateKey(year: Int, monthOneBased: Int, dayOfMonth: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthOneBased, dayOfMonth)

    fun isCompletedToday(
        logs: List<DailyMissionLogEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val today = todayDateKey(nowMillis)
        return logs.any { it.dateKey == today }
    }

    /**
     * Counts consecutive days ending today (or yesterday if today is not yet completed).
     */
    fun computeStreakDays(
        logs: List<DailyMissionLogEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (logs.isEmpty()) return 0
        val completedKeys = logs.map { it.dateKey }.toSet()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayKey = formatDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        if (todayKey !in completedKeys) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (true) {
            val key = formatDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            if (key in completedKeys) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    /**
     * Picks up to [limit] prioritized mistake entries for the active fase (most-missed and most-recent first).
     */
    fun prioritizeMistakes(
        mistakes: List<MistakeItemEntity>,
        activeFase: String,
        limit: Int = TARGET_SESSION_SIZE
    ): List<MistakeItemEntity> =
        mistakes
            .filter { it.fase.equals(activeFase, ignoreCase = true) || it.subject == SubjectKey.BAINA_YADAIK.id }
            .sortedWith(
                compareByDescending<MistakeItemEntity> { it.missCount }
                    .thenByDescending { it.lastMissedAt }
            )
            .take(limit)
}
