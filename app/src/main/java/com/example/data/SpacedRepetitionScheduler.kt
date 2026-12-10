package com.example.data

import com.example.data.local.SkillMasteryEntity

/**
 * Leitner-inspired Spaced-Repetition Scheduler (100% offline).
 *
 * Schedules skill reviews at expanding intervals as mastery grows:
 * Box 0 -> due immediately (0 days)
 * Box 1 -> 1 day
 * Box 2 -> 3 days
 * Box 3 -> 7 days
 * Box 4 -> 14 days
 * Box 5 -> 30 days
 */
object SpacedRepetitionScheduler {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    private val intervalDays = intArrayOf(0, 1, 3, 7, 14, 30)

    fun intervalDaysForBox(box: Int): Int =
        intervalDays[box.coerceIn(0, intervalDays.lastIndex)]

    fun computeNextSchedule(
        currentBox: Int,
        isCorrect: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Int, Long> {
        val nextBox = if (isCorrect) {
            (currentBox + 1).coerceAtMost(intervalDays.lastIndex)
        } else {
            0
        }
        val nextReviewAt = nowMillis + intervalDaysForBox(nextBox) * DAY_MS
        return nextBox to nextReviewAt
    }

    fun isDueForReview(
        skill: SkillMasteryEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        // Never practiced skills are not scheduled; otherwise due only once nextReviewAt has passed.
        if (skill.totalAttempts <= 0) return false
        return skill.nextReviewAt <= nowMillis
    }

    /**
     * Orders due skills with lowest mastery and oldest due date first.
     */
    fun getDueSkills(
        allSkills: List<SkillMasteryEntity>,
        fase: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SkillMasteryEntity> {
        return allSkills
            .filter { skill ->
                (fase == null || skill.fase == fase) && isDueForReview(skill, nowMillis)
            }
            .sortedWith(
                compareBy<SkillMasteryEntity>(
                    { it.masteryPercent },
                    { it.nextReviewAt }
                )
            )
    }
}
