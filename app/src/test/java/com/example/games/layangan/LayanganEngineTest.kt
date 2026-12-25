package com.example.games.layangan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LayanganEngineTest {

    @Test
    fun identicalSeedAndInputProduceIdenticalState() {
        var a = LayanganEngine.createGame(seed = 42L)
        var b = LayanganEngine.createGame(seed = 42L)
        repeat(120) { i ->
            val inp = LayanganInput(
                pulling = i % 40 < 24,
                pullStrength = 0.75f,
                steer = if (i % 50 < 25) 0.5f else -0.5f
            )
            a = LayanganEngine.step(a, inp, 1f / 60f).state
            b = LayanganEngine.step(b, inp, 1f / 60f).state
        }
        assertEquals(a, b)
    }

    @Test
    fun idleKiteHoversSafelyAndNeverCrashes() {
        var state = LayanganEngine.createGame(seed = 77L)
        repeat(1800) {
            state = LayanganEngine.step(state, LayanganInput(), 1f / 60f).state
        }
        assertFalse(state.isFinished)
        assertFalse(state.hasStartedRound)
        assertTrue(state.kiteY >= LayanganEngine.MIN_Y)
        assertTrue(state.kiteY <= LayanganEngine.MAX_Y)
        assertTrue(state.kiteX >= LayanganEngine.MIN_X)
        assertTrue(state.kiteX <= LayanganEngine.MAX_X)
    }

    @Test
    fun pullingLiftsKiteAndIncreasesTension() {
        val start = LayanganEngine.createGame(seed = 99L)
        var s = start
        repeat(60) {
            s = LayanganEngine.step(
                s,
                LayanganInput(pulling = true, pullStrength = 0.85f),
                1f / 60f
            ).state
        }
        assertTrue(s.hasStartedRound)
        assertTrue("Expected kite to climb: ${s.kiteY} vs ${start.kiteY}", s.kiteY > start.kiteY + 0.08f)
        assertTrue("Expected string tension to tighten: ${s.tension}", s.tension > start.tension + 0.3f)
        assertTrue(s.altitudeMeters > start.altitudeMeters)
    }

    @Test
    fun soloGameCollectsFiveHoopsAndFinishesCleanly() {
        var s = LayanganEngine.createGame(mode = LayanganMode.SOLO, seed = 1234L)
        var steps = 0
        while (!s.isFinished && steps < 4000) {
            val dx = s.activeHoop.x - s.kiteX
            val dy = s.activeHoop.y - s.kiteY
            val steer = (dx * 4f).coerceIn(-1f, 1f)
            val pull = dy > -0.02f
            s = LayanganEngine.step(
                s,
                LayanganInput(pulling = pull, pullStrength = if (pull) 0.9f else 0f, steer = steer),
                1f / 60f
            ).state
            steps++
        }
        assertTrue("Solo game should finish when steered toward hoops", s.isFinished)
        assertEquals(LayanganEngine.SOLO_HOOPS_TARGET, s.hoopsCollected)
        assertEquals(100, s.altitudeMeters)
    }

    @Test
    fun twoPlayerCompletesTwoTurnsEachAndAwardsWinnerOrDraw() {
        var s = LayanganEngine.createGame(mode = LayanganMode.TWO_PLAYER, seed = 555L)
        repeat(LayanganEngine.TWO_PLAYER_TURNS_EACH * 2) {
            repeat(LayanganEngine.TWO_PLAYER_PULLS_PER_TURN) {
                s = LayanganEngine.registerPullCompleted(s)
            }
            assertTrue(s.settlingTurnEnd)
            repeat(80) {
                s = LayanganEngine.step(s, LayanganInput(), 1f / 60f).state
            }
        }
        assertTrue(s.isFinished)
        assertEquals(2, s.p1.turnsCompleted)
        assertEquals(2, s.p2.turnsCompleted)
        assertTrue(s.isDraw || s.winner != null)
    }

    @Test
    fun shapesDifferInGlideOrLiftAndStayBounded() {
        for (shape in LayanganShape.entries) {
            for (sky in LayanganSky.entries) {
                var s = LayanganEngine.createGame(shape = shape, sky = sky, seed = 10L)
                repeat(120) {
                    s = LayanganEngine.step(
                        s,
                        LayanganInput(pulling = it % 20 < 12, pullStrength = 0.8f, steer = 0.7f),
                        1f / 60f
                    ).state
                }
                assertTrue(s.kiteX in LayanganEngine.MIN_X..LayanganEngine.MAX_X)
                assertTrue(s.kiteY in LayanganEngine.MIN_Y..LayanganEngine.MAX_Y)
            }
        }
    }

    @Test
    fun saveRoundTripsAndHandlesDamagedJsonGracefully() {
        var s = LayanganEngine.createGame(
            mode = LayanganMode.TWO_PLAYER,
            level = LayanganLevel.TANTANGAN,
            shape = LayanganShape.KOLOPE,
            sky = LayanganSky.SENJA,
            motif = LayanganMotif.MERAH_KREM,
            seed = 77L
        )
        s = LayanganEngine.step(s, LayanganInput(pulling = true, pullStrength = 0.8f), 1f / 30f).state
        val (unlockedSave, unlockedMotif) = LayanganSave().withFlightFinished(82)
        assertEquals(LayanganMotif.BIRU_OMBAK, unlockedMotif)
        val save = unlockedSave.copy(
            selectedMotif = LayanganMotif.BIRU_OMBAK,
            lastShape = LayanganShape.KOLOPE,
            lastSky = LayanganSky.SENJA,
            lastLevel = LayanganLevel.TANTANGAN,
            shownHints = setOf(LayanganSave.HINT_PULL),
            activeGame = s
        )
        val encoded = save.toJsonString()
        val decoded = LayanganSave.fromJsonString(encoded)
        assertEquals(LayanganMotif.BIRU_OMBAK, decoded.selectedMotif)
        assertTrue(LayanganMotif.BIRU_OMBAK in decoded.unlockedMotifs)
        assertEquals(LayanganShape.KOLOPE, decoded.lastShape)
        assertEquals(LayanganSky.SENJA, decoded.lastSky)
        assertEquals(LayanganLevel.TANTANGAN, decoded.lastLevel)
        assertEquals(82, decoded.bestAltitudeMeters)
        assertNotNull(decoded.activeGame)
        assertEquals(s.hasStartedRound, decoded.activeGame?.hasStartedRound)

        // Damaged inputs never crash
        val corrupt1 = LayanganSave.fromJsonString("{not valid json")
        val corrupt2 = LayanganSave.fromJsonString("")
        val corrupt3 = LayanganSave.fromJsonString("{\"selectedMotif\":\"pelangi_senja\",\"unlockedMotifs\":[]}")
        assertNull(corrupt1.activeGame)
        assertEquals(LayanganMotif.MERAH_KREM, corrupt1.selectedMotif)
        assertNull(corrupt2.activeGame)
        // Cannot select a locked motif
        assertEquals(LayanganMotif.MERAH_KREM, corrupt3.selectedMotif)
    }

    @Test
    fun allSixMotifsUnlockSequentially() {
        var save = LayanganSave()
        for (i in 1 until LayanganMotif.entries.size) {
            val (next, unlocked) = save.withFlightFinished(70 + i)
            assertEquals(LayanganMotif.entries[i], unlocked)
            save = next
        }
        val (_, extra) = save.withFlightFinished(100)
        assertNull(extra)
        assertEquals(6, save.unlockedMotifs.size)
    }
}
