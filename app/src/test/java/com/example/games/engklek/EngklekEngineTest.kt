package com.example.games.engklek

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngklekEngineTest {

    private fun playCleanSoloGame(court: EngklekCourt): EngklekGameState {
        var state = EngklekEngine.createGame(court = court, mode = EngklekMode.SOLO, level = EngklekLevel.SANTAI)
        var t = 1000L
        while (state.phase != EngklekPhase.HOUSE_THROW) {
            val toss = EngklekEngine.tossDirectToTarget(state)
            assertTrue("Expected hit on target ${state.targetBox}", toss is TossOutcome.Hit)
            state = (toss as TossOutcome.Hit).state

            while (state.phase != EngklekPhase.TOSS && state.phase != EngklekPhase.HOUSE_THROW) {
                if (state.phase == EngklekPhase.PICKUP) {
                    val p = EngklekEngine.pickUpGaco(state, t)
                    assertTrue(p is HopOutcome.PickedUp)
                    state = (p as HopOutcome.PickedUp).state
                    t += 200L
                } else {
                    val box = EngklekEngine.nextRequiredBoxes(state).first()
                    val h = EngklekEngine.tapBox(state, box, t)
                    assertTrue("Expected Landed on box $box in phase ${state.phase}, got $h", h is HopOutcome.Landed)
                    state = (h as HopOutcome.Landed).state
                    t += 200L
                }
            }
        }
        return state
    }

    @Test
    fun fullSoloGame_hasExactly104Landings_onEveryCourt() {
        for (court in EngklekCourt.entries) {
            val done = playCleanSoloGame(court)
            assertEquals("Court ${court.id} should have 104 landings", 104, done.totalLandings)
            assertEquals("Should earn 8 clean round flowers", 8, done.p1.roundFlowers)
            val finished = EngklekEngine.throwHouse(done, emptySet())
            assertEquals(EngklekPhase.FINISHED, finished.phase)
            assertNotNull(finished.awardedHouseBox)
        }
    }

    @Test
    fun soloRoundSequence_skipsGacoBox_onAllCourtsAndTargets() {
        for (court in EngklekCourt.entries) {
            for (target in 1..8) {
                val seq = EngklekEngine.soloRoundSequence(court, target)
                assertFalse("Sequence must skip gaco box $target", target in seq)
                assertEquals(EngklekCourt.BOX_TOP, seq.count { it == EngklekCourt.BOX_TOP } * 9)
                assertEquals(EngklekCourt.BOX_START, seq.last())
                // 7 boxes up + 1 top + 7 boxes back + 1 start = 16 individual box entries.
                assertEquals("Court $court target $target count", 16, seq.size)
            }
        }
    }

    @Test
    fun doubleStep_worksInBothOrders_andIgnoresGraceTouches() {
        val base = EngklekEngine.createGame(court = EngklekCourt.GUNUNG)
        // Target box 1 so double step (4, 5) is untouched
        var s = (EngklekEngine.tossDirectToTarget(base) as TossOutcome.Hit).state
        var t = 1000L
        // Hop boxes 2, 3
        s = (EngklekEngine.tapBox(s, 2, t) as HopOutcome.Landed).state; t += 200L
        s = (EngklekEngine.tapBox(s, 3, t) as HopOutcome.Landed).state; t += 200L
        assertEquals(setOf(4, 5), EngklekEngine.nextRequiredBoxes(s))

        // Tap 5 first, then tap 5 again (grace), then tap 4
        val firstHalf = EngklekEngine.tapBox(s, 5, t) as HopOutcome.Landed
        assertFalse(firstHalf.isDoubleComplete)
        val repeatGrace = EngklekEngine.tapBox(firstHalf.state, 5, t + 200L)
        assertTrue(repeatGrace is HopOutcome.Ignored)

        // Debounce < 120ms ignored
        val fastBounce = EngklekEngine.tapBox(firstHalf.state, 2, t + 50L)
        assertTrue(fastBounce is HopOutcome.Ignored)

        val secondHalf = EngklekEngine.tapBox(firstHalf.state, 4, t + 5000L) as HopOutcome.Landed
        assertTrue(secondHalf.isDoubleComplete)
        assertEquals(setOf(6), EngklekEngine.nextRequiredBoxes(secondHalf.state))
    }

    @Test
    fun toss_isDeterministic_reachesAllBoxes_andThirdSoloTossAlwaysLands() {
        for (court in EngklekCourt.entries) {
            for (box in 1..8) {
                val (px, py) = EngklekEngine.idealPullForBox(court, box)
                val p1 = EngklekEngine.computeLandingFromPull(px, py)
                val p2 = EngklekEngine.computeLandingFromPull(px, py)
                assertEquals(p1, p2)
                assertTrue("Box $box on $court must be reachable", EngklekEngine.isHitOnTarget(court, box, p1, false))
            }
        }

        // Cancel pull < 16dp
        var s = EngklekEngine.createGame(court = EngklekCourt.GUNUNG, mode = EngklekMode.SOLO)
        assertTrue(EngklekEngine.toss(s, 5f, -5f) is TossOutcome.Cancelled)

        // Two misses, then 3rd toss always lands even with short pull
        s = (EngklekEngine.toss(s, 0f, -135f) as TossOutcome.Miss).state
        s = (EngklekEngine.toss(s, 0f, -135f) as TossOutcome.Miss).state
        assertEquals(2, s.p1.missesInRow)
        val third = EngklekEngine.toss(s, 0f, -135f)
        assertTrue("3rd solo toss must land", third is TossOutcome.Hit)
    }

    @Test
    fun tantangan_sendsBackToStart_atMostThreeTimes() {
        var s = EngklekEngine.createGame(court = EngklekCourt.GUNUNG, mode = EngklekMode.SOLO, level = EngklekLevel.TANTANGAN)
        s = (EngklekEngine.tossDirectToTarget(s) as TossOutcome.Hit).state
        repeat(3) { idx ->
            val w = EngklekEngine.tapBox(s, 6, 1000L + idx * 500L) as HopOutcome.WrongStep
            assertTrue("Reset ${idx + 1} should send back", w.sentBackToStart)
            s = w.state
            assertEquals(EngklekEngine.STEP_START, s.standingStepIndex)
        }
        val fourth = EngklekEngine.tapBox(s, 6, 5000L) as HopOutcome.WrongStep
        assertFalse("4th mistake only wobbles", fourth.sentBackToStart)
    }

    @Test
    fun berdua_skipsBothGacos_andPassesTurnProperly() {
        var s = EngklekEngine.createGame(court = EngklekCourt.GUNUNG, mode = EngklekMode.TWO_PLAYER)
        // P1 lands on box 1
        s = (EngklekEngine.tossDirectToTarget(s) as TossOutcome.Hit).state
        // P1 makes a wrong step -> passes to P2, P1's gaco stays on box 1
        val w1 = EngklekEngine.tapBox(s, 6, 1000L) as HopOutcome.WrongStep
        assertTrue(w1.turnPassed)
        s = w1.state
        assertEquals(EngklekPlayer.PLAYER_2, s.currentPlayer)
        assertEquals(1, s.p1.gacoBox)

        // P2 lands on box 1 too -> both gacos skipped, next hop is box 2!
        s = (EngklekEngine.tossDirectToTarget(s) as TossOutcome.Hit).state
        assertEquals(setOf(2), EngklekEngine.nextRequiredBoxes(s))
    }

    @Test
    fun houseThrow_picksFreeBox_andWorksWhenFull() {
        val done = playCleanSoloGame(EngklekCourt.GUNUNG)
        val occupied = (1..7).toSet()
        val withFree = EngklekEngine.throwHouse(done, occupied)
        assertEquals(8, withFree.awardedHouseBox)

        val allFull = (1..8).toSet()
        val fullDone = EngklekEngine.throwHouse(done, allFull)
        assertEquals(EngklekPhase.FINISHED, fullDone.phase)
        assertTrue(fullDone.awardedHouseBox in 1..8)
    }

    @Test
    fun randomGames500_allFinishWithoutGettingStuck() {
        val rng = Random(42L)
        for (i in 0 until 500) {
            val court = EngklekCourt.entries[i % EngklekCourt.entries.size]
            val mode = if (i % 2 == 0) EngklekMode.SOLO else EngklekMode.TWO_PLAYER
            val level = if ((i / 2) % 2 == 0) EngklekLevel.SANTAI else EngklekLevel.TANTANGAN
            var s = EngklekEngine.createGame(court, mode, level, seed = i.toLong())
            var t = 1000L
            var guard = 0
            while (s.phase != EngklekPhase.HOUSE_THROW && guard < 1500) {
                guard++
                when (s.phase) {
                    EngklekPhase.TOSS -> {
                        val res = if (rng.nextFloat() < 0.72f) {
                            EngklekEngine.tossDirectToTarget(s)
                        } else {
                            EngklekEngine.toss(s, 60f, -135f)
                        }
                        s = when (res) {
                            is TossOutcome.Hit -> res.state
                            is TossOutcome.Miss -> res.state
                            is TossOutcome.Cancelled -> res.state
                        }
                    }
                    EngklekPhase.PICKUP -> {
                        val res = EngklekEngine.pickUpGaco(s, t)
                        if (res is HopOutcome.PickedUp) s = res.state
                        t += 200L
                    }
                    else -> {
                        val req = EngklekEngine.nextRequiredBoxes(s)
                        val box = if (rng.nextFloat() < 0.85f || req.isEmpty()) {
                            req.first()
                        } else {
                            (1..8).firstOrNull { it !in req } ?: req.first()
                        }
                        val res = EngklekEngine.tapBox(s, box, t)
                        s = when (res) {
                            is HopOutcome.Landed -> res.state
                            is HopOutcome.WrongStep -> res.state
                            is HopOutcome.PickedUp -> res.state
                            is HopOutcome.Ignored -> res.state
                        }
                        t += 200L
                    }
                }
            }
            assertEquals("Game $i ($court/$mode/$level) did not finish", EngklekPhase.HOUSE_THROW, s.phase)
            val fin = EngklekEngine.throwHouse(s, emptySet())
            assertEquals(EngklekPhase.FINISHED, fin.phase)
        }
    }

    @Test
    fun saveAndRestore_roundTripsAndHandlesCorruption() {
        var s = EngklekEngine.createGame(EngklekCourt.PESAWAT, EngklekMode.TWO_PLAYER, EngklekLevel.TANTANGAN)
        s = (EngklekEngine.tossDirectToTarget(s) as TossOutcome.Hit).state
        val save = EngklekSave(
            housesByCourt = mapOf(EngklekCourt.GUNUNG to setOf(1, 5)),
            lastMode = EngklekMode.TWO_PLAYER,
            lastCourt = EngklekCourt.PESAWAT,
            lastLevel = EngklekLevel.TANTANGAN,
            lastGaco = EngklekGaco.KERAMIK,
            shownHints = setOf(EngklekSave.HINT_FIRST_TOSS),
            hasPlayedOnce = true,
            activeGame = s
        )
        val restored = EngklekSave.fromJsonString(save.toJsonString())
        assertEquals(setOf(1, 5), restored.housesOn(EngklekCourt.GUNUNG))
        assertEquals(EngklekMode.TWO_PLAYER, restored.lastMode)
        assertEquals(EngklekGaco.KERAMIK, restored.lastGaco)
        assertEquals(s.phase, restored.activeGame?.phase)
        assertEquals(s.p1.gacoBox, restored.activeGame?.p1?.gacoBox)

        // Corrupted JSON gives safe fresh save
        val corrupt = EngklekSave.fromJsonString("{broken json")
        assertNull(corrupt.activeGame)
        assertEquals(0, corrupt.totalHouses())
    }
}
