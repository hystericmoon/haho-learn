package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayTicketEngineTest {

    private val day1 = "2026-12-24"
    private val day2 = "2026-12-25"

    private fun mission(state: PlayTicketState, day: String = day1) = PlayTicketEngine.earnForMission(state, day)
    private fun topic(state: PlayTicketState, day: String = day1) = PlayTicketEngine.earnForNewTopic(state, day)
    private fun spend(state: PlayTicketState, day: String = day1) = PlayTicketEngine.spend(state, day)

    @Test
    fun firstMissionOfTheDayEarnsOneTicketOnly() {
        val first = mission(PlayTicketState())
        assertTrue(first.earned)
        assertEquals(1, first.state.balance)
        val replay = mission(first.state)
        assertFalse(replay.earned)
        assertEquals(1, replay.state.balance)
        // Spending does not make the mission pay again.
        assertFalse(mission(spend(first.state)).earned)
    }

    @Test
    fun atMostTwoTicketsAreEarnedADay() {
        var state = topic(PlayTicketState()).state
        state = spend(state)
        state = topic(state).state
        state = spend(state)
        val third = topic(state)
        assertFalse(third.earned)
        assertEquals(0, third.state.balance)
        assertEquals(2, third.state.earnedToday)
    }

    @Test
    fun ticketsCarryOverAndStayCappedAtTwo() {
        var state = mission(PlayTicketState()).state
        state = topic(state).state
        val nextDay = topic(state, day2)
        assertFalse(nextDay.earned)
        assertEquals(2, nextDay.state.balance)
        // A full pocket does not use up today's allowance.
        assertEquals(0, nextDay.state.earnedToday)
        assertTrue(topic(spend(nextDay.state, day2), day2).earned)
    }

    @Test
    fun missionOnAFullPocketIsStillUsedUp() {
        var state = topic(topic(PlayTicketState()).state).state
        state = mission(state, day2).state
        assertFalse(mission(spend(state, day2), day2).earned)
    }

    @Test
    fun spendingUsesATicketAndCountsAPlay() {
        val state = spend(topic(PlayTicketState()).state)
        assertEquals(0, state.balance)
        assertEquals(1, state.playedToday)
        assertEquals(0, spend(state).balance)
    }

    @Test
    fun aNewDayResetsTheDailyCounters() {
        val state = spend(mission(PlayTicketState()).state)
        val next = PlayTicketEngine.rollOver(state, day2)
        assertEquals(PlayTicketState(dayKey = day2), next)
        assertTrue(mission(state, day2).earned)
    }

    @Test
    fun aClockMovedBackwardsHandsOutNothingExtra() {
        var state = mission(PlayTicketState(), day2).state
        state = spend(topic(state, day2).state, day2)
        state = spend(state, day2)
        val back = PlayTicketEngine.rollOver(state, day1)
        assertEquals(state, back)
        assertFalse(mission(back, day1).earned)
        assertFalse(topic(back, day1).earned)
        // Returning to the real date does not reset either.
        assertEquals(state, PlayTicketEngine.rollOver(back, day2))
    }

    @Test
    fun aFarFutureDateDoesNotLockTheChildOutForGood() {
        val wrong = spend(topic(PlayTicketState(), "2030-01-01").state, "2030-01-01")
        val fixed = PlayTicketEngine.rollOver(wrong, day1)
        // Today's counters are kept, so nothing extra now.
        assertEquals(wrong.copy(dayKey = day1), fixed)
        assertEquals(0, PlayTicketEngine.rollOver(fixed, day2).playedToday)
    }

    @Test
    fun dailyLimitStopsNewCloths() {
        val one = SusunBatikPlayState(tickets = 1, dailyLimit = 1, playedToday = 1)
        assertFalse(one.canStartRound)
        assertEquals(SusunBatikGate.LIMIT_REACHED, one.gate)
        val two = one.copy(dailyLimit = 2)
        assertTrue(two.canStartRound)
        assertEquals(SusunBatikGate.OPEN, two.gate)
        assertEquals(1, PlayTicketEngine.sanitizeLimit(1))
        assertEquals(2, PlayTicketEngine.sanitizeLimit(0))
        assertEquals(2, PlayTicketEngine.sanitizeLimit(99))
    }

    @Test
    fun continuingAClothIsAlwaysOpen() {
        val state = SusunBatikPlayState(tickets = 0, dailyLimit = 1, playedToday = 1, inProgress = true)
        assertEquals(SusunBatikGate.OPEN, state.gate)
        assertFalse(state.canStartRound)
        assertEquals(SusunBatikGate.NO_TICKET, SusunBatikPlayState().gate)
        assertFalse(SusunBatikPlayState(enabled = false, tickets = 2).canStartRound)
    }

    @Test
    fun freePlayOpensAllGamesWithoutTicketsOrDailyLimit() {
        val state = SusunBatikPlayState(tickets = 0, dailyLimit = 1, playedToday = 2, freePlay = true)
        assertEquals(SusunBatikGate.OPEN, state.gate)
        assertTrue(state.canStartRound)
        assertFalse(state.limitReached)

        val disabled = state.copy(enabled = false)
        assertFalse(disabled.canStartRound)
    }

    @Test
    fun stateSurvivesSaving() {
        val state = spend(mission(PlayTicketState()).state)
        assertEquals(state, PlayTicketEngine.decode(PlayTicketEngine.encode(state)))
    }

    @Test
    fun corruptDataFallsBackToSafeDefaults() {
        val empty = PlayTicketState()
        listOf(null, "", "abc", "1|2", "x|2026-12-24|0|0|0", "1|yesterday|0|0|0", "1|2026-12-24|a|0|0")
            .forEach { assertEquals("for $it", empty, PlayTicketEngine.decode(it)) }
        val wild = PlayTicketEngine.decode("99|2026-12-24|-3|-1|7")
        assertEquals(PlayTicketState(balance = 2, dayKey = day1), wild)
    }
}
