package com.example.games.kelereng

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KelerengEngineTest {

    @Test
    fun createGameHasCorrectCountsAndConsistentState() {
        for (size in KelerengBoardSize.entries) {
            val g = KelerengEngine.createGame(boardSize = size, seed = 42L)
            assertEquals(size.targetCount, g.targets.size)
            assertEquals(size.targetCount, g.remainingInRing)
            assertTrue(KelerengEngine.isConsistent(g))
            assertFalse(g.isFinished)
            assertTrue(g.targets.all {
                hypot(it.x - KelerengEngine.RING_CENTER_X, it.y - KelerengEngine.RING_CENTER_Y) < KelerengEngine.RING_RADIUS
            })
        }
    }

    @Test
    fun shotIsDeterministicForSameInputAndSeed() {
        val g = KelerengEngine.createGame(seed = 123L)
        val shot = KelerengShot(dirX = 0f, dirY = -1f, power = 0.85f)
        val r1 = KelerengEngine.applyShot(g, shot, recordFrames = true)
        val r2 = KelerengEngine.applyShot(g, shot, recordFrames = true)
        assertTrue(r1.accepted)
        assertEquals(r1.state, r2.state)
        assertEquals(r1.knockedOutIds, r2.knockedOutIds)
        assertEquals(r1.frames.size, r2.frames.size)
    }

    @Test
    fun tinyPullIsRejectedWithoutSpendingTurnOrFirstShot() {
        val g = KelerengEngine.createGame(seed = 7L)
        val r = KelerengEngine.applyShot(g, KelerengShot(0f, -1f, 0.05f))
        assertFalse(r.accepted)
        assertEquals(KelerengNotice.PULL_LONGER, r.state.lastNotice)
        assertFalse(r.state.firstShotMade)
        assertEquals(KelerengPlayer.PEMAIN_1, r.state.currentTurn)
    }

    @Test
    fun strongAimedShotMovesMarblesAndKeepsAllBodiesInCourt() {
        val g = KelerengEngine.createGame(seed = 99L)
        val hint = KelerengEngine.hintShot(g)
        assertNotNull(hint)
        val r = KelerengEngine.applyShot(g, hint!!)
        assertTrue(r.accepted)
        assertTrue(r.state.firstShotMade)
        assertTrue(r.frames.size > 2)
        assertTrue(KelerengEngine.isConsistent(r.state))
        val s = r.state.shooter
        assertTrue(abs(s.x) <= KelerengEngine.COURT_HALF_X + 0.001f)
        assertTrue(abs(s.y) <= KelerengEngine.COURT_HALF_Y + 0.001f)
        for (t in r.state.targets.filter { it.inPlay }) {
            assertTrue(abs(t.x) <= KelerengEngine.COURT_HALF_X + 0.001f)
            assertTrue(abs(t.y) <= KelerengEngine.COURT_HALF_Y + 0.001f)
        }
    }

    @Test
    fun knockingOutTargetAwardsPointAndBonusTurn() {
        // Place one target marble right near the north rim of the ring directly ahead of the shooter.
        val target = MarbleBody(
            id = 1,
            x = 0f,
            y = KelerengEngine.RING_CENTER_Y - KelerengEngine.RING_RADIUS + 0.055f,
            radius = KelerengEngine.TARGET_RADIUS,
            mass = KelerengEngine.TARGET_MASS,
            isShooter = false,
            inPlay = true
        )
        val decoy = MarbleBody(
            id = 2,
            x = 0.16f,
            y = KelerengEngine.RING_CENTER_Y,
            radius = KelerengEngine.TARGET_RADIUS,
            mass = KelerengEngine.TARGET_MASS,
            isShooter = false,
            inPlay = true
        )
        val state = KelerengState(
            boardSize = KelerengBoardSize.KECIL,
            targets = listOf(
                target,
                decoy,
                decoy.copy(id = 3, x = -0.16f),
                decoy.copy(id = 4, x = 0.10f, y = KelerengEngine.RING_CENTER_Y + 0.10f),
                decoy.copy(id = 5, x = -0.10f, y = KelerengEngine.RING_CENTER_Y + 0.10f)
            )
        )
        val res = KelerengEngine.applyShot(state, KelerengShot(0f, -1f, 0.96f))
        assertTrue(res.accepted)
        assertTrue("Expected target 1 to be knocked out", 1 in res.knockedOutIds)
        assertTrue(res.bonusTurn)
        assertEquals(KelerengPlayer.PEMAIN_1, res.state.currentTurn)
        assertTrue(res.state.scoreP1 >= 1)
        assertEquals(KelerengNotice.BONUS_TURN, res.state.lastNotice)
    }

    @Test
    fun previewPathStopsCleanlyInsideBoundsAndNeverProducesNaN() {
        val g = KelerengEngine.createGame(seed = 11L)
        val pts = KelerengEngine.previewPath(g, KelerengShot(0.15f, -0.95f, 0.8f), dotCount = 8)
        assertTrue(pts.isNotEmpty())
        pts.forEach { (x, y) ->
            assertTrue(x.isFinite() && y.isFinite())
            assertTrue(abs(x) <= KelerengEngine.COURT_HALF_X + 0.001f)
            assertTrue(abs(y) <= KelerengEngine.COURT_HALF_Y + 0.001f)
        }
    }

    @Test
    fun randomFullGamesAlwaysFinishCleanly() {
        for (gameIdx in 0 until 60) {
            val size = if (gameIdx % 2 == 0) KelerengBoardSize.KECIL else KelerengBoardSize.KLASIK
            val level = KelerengLevel.entries[gameIdx % KelerengLevel.entries.size]
            var g = KelerengEngine.createGame(boardSize = size, level = level, seed = (gameIdx + 1).toLong() * 37L)
            var turns = 0
            while (!g.isFinished && turns < 120) {
                val aiShot = KelerengEngine.chooseAiShot(g) ?: break
                val r = KelerengEngine.applyShot(g, aiShot, recordFrames = false)
                assertTrue(r.accepted)
                assertTrue(KelerengEngine.isConsistent(r.state))
                g = r.state
                turns++
            }
            assertEquals(size.targetCount, g.scoreP1 + g.scoreP2 + g.remainingInRing)
        }
    }

    @Test
    fun saveCodecRoundTripsAndHandlesCorruptionSafely() {
        val g = KelerengEngine.createGame(KelerengBoardSize.KECIL, KelerengMode.BERDUA, KelerengLevel.JAGO, 55L)
        val moved = KelerengEngine.applyShot(g, KelerengEngine.hintShot(g)!!, recordFrames = false).state
        val original = KelerengSave(
            unlockedSets = setOf(KelerengMarbleSet.KACA_BELIMBING.id, KelerengMarbleSet.HUTAN_SURYA.id),
            selectedSetId = KelerengMarbleSet.HUTAN_SURYA.id,
            lastMode = KelerengMode.BERDUA,
            lastBoardSize = KelerengBoardSize.KECIL,
            lastLevel = KelerengLevel.JAGO,
            hintShown = true,
            gamesFinished = 3,
            activeGame = if (moved.isFinished) null else moved
        )
        val decoded = KelerengSave.fromJsonString(original.toJsonString())
        assertEquals(original.unlockedSets, decoded.unlockedSets)
        assertEquals(original.selectedSetId, decoded.selectedSetId)
        assertEquals(original.lastMode, decoded.lastMode)
        assertEquals(original.lastBoardSize, decoded.lastBoardSize)
        assertEquals(original.lastLevel, decoded.lastLevel)
        assertTrue(decoded.hintShown)
        assertEquals(3, decoded.gamesFinished)
        if (!moved.isFinished) {
            assertNotNull(decoded.activeGame)
            assertEquals(moved.totalShots, decoded.activeGame?.totalShots)
            assertEquals(moved.scoreP1, decoded.activeGame?.scoreP1)
        }

        // Damaged JSON resets cleanly without throwing
        val bad = KelerengSave.fromJsonString("{not valid json")
        assertEquals(setOf(KelerengMarbleSet.KACA_BELIMBING.id), bad.unlockedSets)
        assertNull(bad.activeGame)

        // Unlocking progresses through all 6 marble sets
        var s = KelerengSave()
        for (i in 1 until KelerengMarbleSet.entries.size) {
            val (next, unlocked) = s.unlockNextSet()
            assertNotNull(unlocked)
            s = next
        }
        assertEquals(KelerengMarbleSet.entries.size, s.unlockedSets.size)
        val (_, extra) = s.unlockNextSet()
        assertNull(extra)
    }
}
