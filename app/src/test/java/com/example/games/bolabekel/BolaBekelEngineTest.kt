package com.example.games.bolabekel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BolaBekelEngineTest {

    @Test
    fun scatterSeedsAreDeterministicAndWellSpaced() {
        val a = BolaBekelEngine.createGame(BolaBekelCount.KLASIK, seed = 42L)
        val b = BolaBekelEngine.createGame(BolaBekelCount.KLASIK, seed = 42L)
        assertEquals(a.seeds, b.seeds)
        assertEquals(6, a.seeds.size)
        for (i in a.seeds.indices) {
            for (j in i + 1 until a.seeds.size) {
                val dist = hypot(a.seeds[i].x - a.seeds[j].x, a.seeds[i].y - a.seeds[j].y)
                assertTrue("Seeds $i and $j too close: $dist", dist >= BolaBekelEngine.MIN_SEED_SPACING - 0.001f)
            }
        }
        assertTrue(BolaBekelEngine.isConsistent(a))
    }

    @Test
    fun soloRingkasCompletesAllStagesAndUnlocksWinner() {
        var st = BolaBekelEngine.createGame(
            count = BolaBekelCount.RINGKAS,
            mode = BolaBekelMode.SENDIRI,
            speed = BolaBekelSpeed.SEDANG,
            seed = 7L
        )
        var guard = 0
        while (!st.isFinished && guard < 100) {
            guard++
            val tossed = BolaBekelEngine.tossBall(st)
            assertTrue(tossed.accepted)
            st = tossed.state
            assertTrue(st.firstTossMade)

            val need = st.currentTargetPick
            repeat(need) {
                val picked = BolaBekelEngine.pickNextSeed(st)
                assertTrue(picked.accepted)
                st = picked.state
            }

            // Extra pick should be rejected politely
            if (st.remainingSeedsCount > need) {
                val extra = BolaBekelEngine.pickNextSeed(st)
                assertFalse(extra.accepted)
                assertEquals(BolaBekelNotice.ENOUGH_PICKED, extra.state.lastNotice)
            }

            val caught = BolaBekelEngine.catchBall(st)
            assertTrue(caught.accepted)
            st = caught.state
            assertTrue(BolaBekelEngine.isConsistent(st))
        }
        assertTrue(st.isFinished)
        assertEquals(BolaBekelPlayer.PEMAIN_1, st.winner)
        assertEquals(3, st.p1.stagesCompleted)
    }

    @Test
    fun cannotPickBeforeTossOrCatchBeforeTargetMet() {
        val initial = BolaBekelEngine.createGame(BolaBekelCount.KLASIK, seed = 11L)
        val pickEarly = BolaBekelEngine.pickNextSeed(initial)
        assertFalse(pickEarly.accepted)
        assertEquals(BolaBekelNotice.TOSS_FIRST, pickEarly.state.lastNotice)

        val tossed = BolaBekelEngine.tossBall(initial).state
        val catchEmpty = BolaBekelEngine.catchBall(tossed)
        assertFalse(catchEmpty.accepted)
        assertEquals(BolaBekelNotice.PICK_MORE, catchEmpty.state.lastNotice)
    }

    @Test
    fun santaiAutoCatchesOnTimeoutWhenTargetMet() {
        var st = BolaBekelEngine.createGame(
            count = BolaBekelCount.RINGKAS,
            mode = BolaBekelMode.SENDIRI,
            speed = BolaBekelSpeed.SANTAI,
            seed = 19L
        )
        st = BolaBekelEngine.tossBall(st).state
        st = BolaBekelEngine.pickNextSeed(st).state
        val dropped = BolaBekelEngine.dropBall(st)
        assertTrue(dropped.accepted)
        assertTrue(dropped.autoCaught)
        assertEquals(1, dropped.state.p1.cleanCatches)
        assertEquals(BolaBekelPhase.READY, dropped.state.phase)
    }

    @Test
    fun berduaDropSwitchesTurnToOtherPlayer() {
        var st = BolaBekelEngine.createGame(
            count = BolaBekelCount.KLASIK,
            mode = BolaBekelMode.BERDUA,
            speed = BolaBekelSpeed.SEDANG,
            seed = 23L
        )
        assertEquals(BolaBekelPlayer.PEMAIN_1, st.currentTurn)
        st = BolaBekelEngine.tossBall(st).state
        val dropped = BolaBekelEngine.dropBall(st).state
        assertEquals(BolaBekelPlayer.PEMAIN_2, dropped.currentTurn)
        assertEquals(BolaBekelNotice.TURN_SWITCH, dropped.lastNotice)
        assertEquals(BolaBekelPhase.READY, dropped.phase)
    }

    @Test
    fun saveRoundTripAndCorruptResilience() {
        val g = BolaBekelEngine.tossBall(BolaBekelEngine.createGame(BolaBekelCount.KLASIK, seed = 99L)).state
        val orig = BolaBekelSave(
            selectedSetId = BolaBekelSets.ALL[1].id,
            unlockedSets = setOf(BolaBekelSets.ALL[0].id, BolaBekelSets.ALL[1].id),
            lastMode = BolaBekelMode.BERDUA,
            lastCount = BolaBekelCount.RINGKAS,
            lastSpeed = BolaBekelSpeed.CEPAT,
            gamesFinished = 2,
            hintShown = true,
            activeGame = g
        )
        val json = orig.toJsonString()
        val restored = BolaBekelSave.fromJsonString(json)
        assertEquals(orig.selectedSetId, restored.selectedSetId)
        assertEquals(orig.unlockedSets, restored.unlockedSets)
        assertEquals(orig.lastMode, restored.lastMode)
        assertEquals(orig.lastCount, restored.lastCount)
        assertEquals(orig.lastSpeed, restored.lastSpeed)
        assertEquals(orig.gamesFinished, restored.gamesFinished)
        assertEquals(orig.hintShown, restored.hintShown)
        assertNotNull(restored.activeGame)
        // Interrupted in-air ball restores cleanly as READY
        assertEquals(BolaBekelPhase.READY, restored.activeGame!!.phase)

        val corrupt = BolaBekelSave.fromJsonString("{not valid json!!!")
        assertEquals(BolaBekelSets.DEFAULT.id, corrupt.selectedSetId)
        assertNull(corrupt.activeGame)
    }

    @Test
    fun ballHeightCurveHasBounceAndEndsAtZero() {
        assertEquals(0f, BolaBekelEngine.ballHeightAt(0f), 0.001f)
        assertTrue(BolaBekelEngine.ballHeightAt(0.23f) > 0.95f)
        assertEquals(0f, BolaBekelEngine.ballHeightAt(BolaBekelEngine.BOUNCE_TIME_RATIO), 0.01f)
        assertTrue(BolaBekelEngine.ballHeightAt(0.73f) > 0.7f)
        assertEquals(0f, BolaBekelEngine.ballHeightAt(1f), 0.001f)
    }

    @Test
    fun fiveHundredRandomGamesStayConsistent() {
        for (seed in 1L..500L) {
            val count = if (seed % 2L == 0L) BolaBekelCount.RINGKAS else BolaBekelCount.KLASIK
            val mode = if (seed % 3L == 0L) BolaBekelMode.BERDUA else BolaBekelMode.SENDIRI
            var st = BolaBekelEngine.createGame(count, mode, BolaBekelSpeed.SANTAI, seed)
            assertTrue(BolaBekelEngine.isConsistent(st))
            var steps = 0
            while (!st.isFinished && steps < 60) {
                steps++
                st = BolaBekelEngine.tossBall(st).state
                repeat(st.currentTargetPick) {
                    st = BolaBekelEngine.pickNextSeed(st).state
                }
                st = BolaBekelEngine.catchBall(st).state
                assertTrue(BolaBekelEngine.isConsistent(st))
            }
            assertTrue("Game $seed should finish", st.isFinished)
        }
    }
}
