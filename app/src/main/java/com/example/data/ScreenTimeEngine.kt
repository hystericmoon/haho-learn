package com.example.data

import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ScreenTimeState(
    val dailyLimitMinutes: Int = 0,
    val dateKey: String = "",
    val usedSecondsToday: Int = 0,
    val bonusMinutesToday: Int = 0,
    val unlockedForToday: Boolean = false
) {
    val isEnabled: Boolean get() = dailyLimitMinutes > 0
    val effectiveLimitSeconds: Int
        get() = if (dailyLimitMinutes <= 0) Int.MAX_VALUE else (dailyLimitMinutes + bonusMinutesToday) * 60
    val remainingSeconds: Int
        get() = if (!isEnabled || unlockedForToday) Int.MAX_VALUE else (effectiveLimitSeconds - usedSecondsToday).coerceAtLeast(0)
    val usedMinutesToday: Int get() = usedSecondsToday / 60
    val isLimitReached: Boolean
        get() = isEnabled && !unlockedForToday && usedSecondsToday >= effectiveLimitSeconds
}

/**
 * Pure, deterministic daily screen-time timer engine stored in SharedPreferences.
 * Zero Room migration required. Supports daily reset, bonus +15m grants, and full-day unlock.
 */
object ScreenTimeEngine {
    val LIMIT_OPTIONS_MINUTES = listOf(0, 15, 20, 30, 45, 60)

    private const val KEY_LIMIT_MINUTES = "screen_time_limit_minutes"
    private const val KEY_DATE = "screen_time_date"
    private const val KEY_USED_SECONDS = "screen_time_used_seconds"
    private const val KEY_BONUS_MINUTES = "screen_time_bonus_minutes"
    private const val KEY_UNLOCKED_DATE = "screen_time_unlocked_date"

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun load(prefs: SharedPreferences, today: String = todayKey()): ScreenTimeState {
        val limit = prefs.getInt(KEY_LIMIT_MINUTES, 0).coerceAtLeast(0)
        val savedDate = prefs.getString(KEY_DATE, "").orEmpty()
        val sameDay = savedDate == today
        val used = if (sameDay) prefs.getInt(KEY_USED_SECONDS, 0).coerceAtLeast(0) else 0
        val bonus = if (sameDay) prefs.getInt(KEY_BONUS_MINUTES, 0).coerceAtLeast(0) else 0
        val unlocked = prefs.getString(KEY_UNLOCKED_DATE, "") == today
        return ScreenTimeState(
            dailyLimitMinutes = limit,
            dateKey = today,
            usedSecondsToday = used,
            bonusMinutesToday = bonus,
            unlockedForToday = unlocked
        )
    }

    fun save(prefs: SharedPreferences, state: ScreenTimeState) {
        prefs.edit()
            .putInt(KEY_LIMIT_MINUTES, state.dailyLimitMinutes.coerceAtLeast(0))
            .putString(KEY_DATE, state.dateKey)
            .putInt(KEY_USED_SECONDS, state.usedSecondsToday.coerceAtLeast(0))
            .putInt(KEY_BONUS_MINUTES, state.bonusMinutesToday.coerceAtLeast(0))
            .putString(KEY_UNLOCKED_DATE, if (state.unlockedForToday) state.dateKey else "")
            .apply()
    }

    fun normalizeForDate(state: ScreenTimeState, today: String): ScreenTimeState {
        if (state.dateKey == today) return state
        return state.copy(
            dateKey = today,
            usedSecondsToday = 0,
            bonusMinutesToday = 0,
            unlockedForToday = false
        )
    }

    fun setLimitMinutes(state: ScreenTimeState, minutes: Int, today: String): ScreenTimeState {
        val normalized = normalizeForDate(state, today)
        return normalized.copy(
            dailyLimitMinutes = minutes.coerceAtLeast(0),
            unlockedForToday = if (minutes <= 0) false else normalized.unlockedForToday
        )
    }

    fun addElapsedSeconds(state: ScreenTimeState, deltaSeconds: Int, today: String): ScreenTimeState {
        val normalized = normalizeForDate(state, today)
        if (deltaSeconds <= 0) return normalized
        return normalized.copy(usedSecondsToday = normalized.usedSecondsToday + deltaSeconds)
    }

    fun grantBonusMinutes(state: ScreenTimeState, minutes: Int, today: String): ScreenTimeState {
        val normalized = normalizeForDate(state, today)
        if (minutes <= 0) return normalized
        return normalized.copy(bonusMinutesToday = normalized.bonusMinutesToday + minutes)
    }

    fun unlockForToday(state: ScreenTimeState, today: String): ScreenTimeState =
        normalizeForDate(state, today).copy(unlockedForToday = true)

    fun resetToday(state: ScreenTimeState, today: String): ScreenTimeState =
        normalizeForDate(state, today).copy(
            usedSecondsToday = 0,
            bonusMinutesToday = 0,
            unlockedForToday = false
        )

    fun formatLimitLabel(minutes: Int): String =
        if (minutes <= 0) "Mati" else "$minutes mnt"
}
