package com.example.data

import java.util.GregorianCalendar
import java.util.TimeZone

/**
 * Play tickets shared by Haho Learn mini games (Susun Batik, Congklak, and future games).
 * Pure Kotlin: the caller passes today's date key ([DailyMissionEngine.todayDateKey], "yyyy-MM-dd")
 * and stores the returned state.
 *
 * One ticket opens one new game of any kind. At most [MAX_EARNED_PER_DAY] tickets are earned a day
 * and at most [MAX_BALANCE] are kept.
 */
data class PlayTicketState(
    val balance: Int = 0,
    /** Latest day the counters below belong to. */
    val dayKey: String = "",
    val earnedToday: Int = 0,
    val playedToday: Int = 0,
    val missionRewarded: Boolean = false
)

data class PlayTicketEarn(val state: PlayTicketState, val earned: Boolean)

/** What tapping a mini-game Studio tile does. */
enum class PlayGameGate { OPEN, NO_TICKET, LIMIT_REACHED }

/** Backward-compatible alias for existing Susun Batik callers and tests. */
typealias SusunBatikGate = PlayGameGate

/** What the screens need to know about a mini game for the active child. */
data class MiniGamePlayState(
    val enabled: Boolean = true,
    val tickets: Int = 0,
    val dailyLimit: Int = PlayTicketEngine.DEFAULT_DAILY_LIMIT,
    val playedToday: Int = 0,
    /** An unfinished game with at least one move is waiting. Continuing it is free. */
    val inProgress: Boolean = false,
    /** Parent mode: open mini games without spending tickets or hitting the daily limit. */
    val freePlay: Boolean = false
) {
    val limitReached: Boolean get() = !freePlay && playedToday >= dailyLimit
    val canStartRound: Boolean get() = enabled && (freePlay || (tickets > 0 && !limitReached))
    val gate: PlayGameGate
        get() = when {
            freePlay || inProgress -> PlayGameGate.OPEN
            limitReached -> PlayGameGate.LIMIT_REACHED
            tickets <= 0 -> PlayGameGate.NO_TICKET
            else -> PlayGameGate.OPEN
        }
}

/** Backward-compatible alias for existing Susun Batik callers and tests. */
typealias SusunBatikPlayState = MiniGamePlayState

object PlayTicketEngine {
    const val MAX_BALANCE = 2
    const val MAX_EARNED_PER_DAY = 2
    const val DEFAULT_DAILY_LIMIT = 2
    val DAILY_LIMIT_CHOICES = listOf(1, 2)

    /** A clock this far behind the stored day is treated as a corrected wrong date, not a small rewind. */
    private const val CLOCK_CORRECTION_DAYS = 7L
    private val DAY_KEY = Regex("""\d{4}-\d{2}-\d{2}""")

    fun sanitizeLimit(limit: Int): Int = if (limit in DAILY_LIMIT_CHOICES) limit else DEFAULT_DAILY_LIMIT

    /**
     * Starts fresh counters on a later day. A clock moved backwards never resets them. If it is more
     * than a week back (the date was wrong before), the counters stay but move to today, so the child
     * is not locked out until that wrong date arrives.
     */
    fun rollOver(state: PlayTicketState, todayKey: String): PlayTicketState = when {
        todayKey > state.dayKey -> PlayTicketState(balance = state.balance, dayKey = todayKey)
        todayKey < state.dayKey && daysBetween(todayKey, state.dayKey) > CLOCK_CORRECTION_DAYS ->
            state.copy(dayKey = todayKey)
        else -> state
    }

    /** First daily mission completion of the day. */
    fun earnForMission(state: PlayTicketState, todayKey: String): PlayTicketEarn {
        val today = rollOver(state, todayKey)
        if (today.missionRewarded) return PlayTicketEarn(today, earned = false)
        return addTicket(today.copy(missionRewarded = true))
    }

    /** First ever completion of a topic. The caller checks "first ever". */
    fun earnForNewTopic(state: PlayTicketState, todayKey: String): PlayTicketEarn =
        addTicket(rollOver(state, todayKey))

    private fun addTicket(state: PlayTicketState): PlayTicketEarn =
        if (state.balance >= MAX_BALANCE || state.earnedToday >= MAX_EARNED_PER_DAY) {
            PlayTicketEarn(state, earned = false)
        } else {
            PlayTicketEarn(
                state.copy(balance = state.balance + 1, earnedToday = state.earnedToday + 1),
                earned = true
            )
        }

    /** A new cloth got its first block: uses one ticket and counts one play for today. */
    fun spend(state: PlayTicketState, todayKey: String): PlayTicketState {
        val today = rollOver(state, todayKey)
        return today.copy(
            balance = (today.balance - 1).coerceAtLeast(0),
            playedToday = today.playedToday + 1
        )
    }

    fun encode(state: PlayTicketState): String = listOf(
        state.balance,
        state.dayKey,
        state.earnedToday,
        state.playedToday,
        if (state.missionRewarded) 1 else 0
    ).joinToString("|")

    /** Anything unreadable gives an empty state. */
    fun decode(raw: String?): PlayTicketState {
        val parts = raw?.split("|") ?: return PlayTicketState()
        if (parts.size != 5) return PlayTicketState()
        val balance = parts[0].toIntOrNull() ?: return PlayTicketState()
        val dayKey = parts[1].takeIf { it.isEmpty() || DAY_KEY.matches(it) } ?: return PlayTicketState()
        val earned = parts[2].toIntOrNull() ?: return PlayTicketState()
        val played = parts[3].toIntOrNull() ?: return PlayTicketState()
        return PlayTicketState(
            balance = balance.coerceIn(0, MAX_BALANCE),
            dayKey = dayKey,
            earnedToday = earned.coerceAtLeast(0),
            playedToday = played.coerceAtLeast(0),
            missionRewarded = parts[4] == "1"
        )
    }

    private fun daysBetween(fromKey: String, toKey: String): Long =
        (epochDay(toKey) ?: 0L) - (epochDay(fromKey) ?: 0L)

    private fun epochDay(key: String): Long? {
        if (!DAY_KEY.matches(key)) return null
        val (year, month, day) = key.split("-").map { it.toInt() }
        val cal = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month - 1, day)
        return cal.timeInMillis / 86_400_000L
    }
}
