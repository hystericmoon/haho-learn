package com.example.games.layangan

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin deterministic wind-and-kite physics engine for Layangan.
 * Zero Android or Compose imports. No timer, no cutting strings, no failure or crash state.
 */
object LayanganEngine {
    const val SOLO_HOOPS_TARGET = 5
    const val TWO_PLAYER_TURNS_EACH = 2
    const val TWO_PLAYER_PULLS_PER_TURN = 6
    const val TWO_PLAYER_MAX_HOOPS_PER_TURN = 5

    const val MIN_X = 0.10f
    const val MAX_X = 0.90f
    const val MIN_Y = 0.19f
    const val MAX_Y = 0.87f

    private const val MAX_VX = 0.42f
    private const val MAX_VY = 0.46f
    private const val BASE_GRAVITY = 0.22f
    private const val PULL_UP_ACCEL = 0.78f
    private const val STEER_ACCEL = 0.92f
    private const val AIR_DRAG_X = 1.65f
    private const val AIR_DRAG_Y = 1.25f

    const val TAP_PULSE_SEC = 0.42f

    fun createGame(
        mode: LayanganMode = LayanganMode.SOLO,
        level: LayanganLevel = LayanganLevel.SANTAI,
        shape: LayanganShape = LayanganShape.WAJIK,
        sky: LayanganSky = LayanganSky.PADANG,
        motif: LayanganMotif = LayanganMotif.MERAH_KREM,
        seed: Long = 104729L
    ): LayanganState {
        val rng = Random(seed)
        val firstHoop = spawnHoop(
            index = 1,
            total = if (mode == LayanganMode.SOLO) SOLO_HOOPS_TARGET else TWO_PLAYER_MAX_HOOPS_PER_TURN,
            level = level,
            previousX = 0.50f,
            rng = rng
        )
        val clouds = createInitialClouds(level, rng)
        return LayanganState(
            mode = mode,
            level = level,
            shape = shape,
            sky = sky,
            motif = motif,
            currentPlayer = LayanganPlayer.PLAYER_1,
            kiteX = 0.50f,
            kiteY = 0.24f,
            kiteVx = 0f,
            kiteVy = 0f,
            angleDeg = 0f,
            tension = 0.15f,
            windDir = if (rng.nextBoolean()) 1f else -1f,
            windStrength = sky.baseWindStrength,
            hoopsCollected = 0,
            totalHoopsTarget = if (mode == LayanganMode.SOLO) SOLO_HOOPS_TARGET else TWO_PLAYER_MAX_HOOPS_PER_TURN,
            activeHoop = firstHoop,
            clouds = clouds,
            altitudeMeters = altitudeFromY(0.24f),
            peakAltitudeMeters = altitudeFromY(0.24f),
            pullsUsedInTurn = 0,
            maxPullsPerTurn = TWO_PLAYER_PULLS_PER_TURN,
            hasStartedRound = false,
            isFinished = false,
            rngSeed = rng.nextLong()
        )
    }

    /** Convert normalized height [y] into calm display altitude in meters (0..100 m). */
    fun altitudeFromY(y: Float): Int {
        val norm = ((y - MIN_Y) / (MAX_Y - MIN_Y)).coerceIn(0f, 1f)
        return (norm * 100f).toInt().coerceIn(0, 100)
    }

    /**
     * Advance the game deterministically by [dtSec] (clamped to <= 0.05 s for stability).
     */
    fun step(
        state: LayanganState,
        input: LayanganInput,
        dtSec: Float
    ): LayanganStepResult {
        if (state.isFinished) {
            return LayanganStepResult(state, emptyList())
        }
        val dt = dtSec.coerceIn(0.001f, 0.05f)
        val rng = Random(state.rngSeed)
        val events = mutableListOf<LayanganEvent>()

        val elapsed = state.elapsedSec + dt
        val isActiveInput = input.pulling || abs(input.steer) > 0.05f
        val started = state.hasStartedRound || isActiveInput

        // Gentle shifting breeze (stronger variation in Tantangan, calm in Santai)
        val gustPeriod = if (state.level == LayanganLevel.TANTANGAN) 3.8f else 6.8f
        val gustWave = sin((elapsed * 2f * PI.toFloat()) / gustPeriod)
        val breezeRange = if (state.level == LayanganLevel.TANTANGAN) 0.14f else 0.06f
        val windDir = if (gustWave >= -0.05f) 1f else -1f
        val windStrength = (state.sky.baseWindStrength + abs(gustWave) * breezeRange)
            .coerceIn(0.10f, 0.44f)

        // Update string tension smoothly
        val targetTension = if (input.pulling) {
            (0.55f + input.pullStrength.coerceIn(0f, 1f) * 0.45f).coerceIn(0.50f, 1f)
        } else {
            0.14f
        }
        val tensionRate = if (input.pulling) 6.0f else 3.8f
        val tension = (state.tension + (targetTension - state.tension) * (tensionRate * dt).coerceAtMost(1f))
            .coerceIn(0.08f, 1f)

        // Vertical & horizontal forces
        val gravity = BASE_GRAVITY * state.shape.gravityFactor
        val pullAccel = if (input.pulling) {
            PULL_UP_ACCEL * state.shape.liftFactor * (0.68f + 0.45f * input.pullStrength.coerceIn(0f, 1f))
        } else {
            0f
        }
        // Soft low-breeze cushion keeps the kite happily floating above the hills forever.
        val lowCushion = if (state.kiteY < MIN_Y + 0.09f) {
            ((MIN_Y + 0.09f - state.kiteY) / 0.09f) * 0.56f
        } else {
            0f
        }
        val ay = pullAccel + lowCushion - gravity

        // Horizontal gentle breeze push + player steer
        val crossWindScale = if (state.level == LayanganLevel.TANTANGAN) 0.28f else 0.10f
        val windPush = if (input.pulling) {
            windDir * windStrength * crossWindScale * 0.45f
        } else {
            windDir * windStrength * crossWindScale * state.shape.glideFactor
        }
        val steerAccel = input.steer.coerceIn(-1f, 1f) * STEER_ACCEL * state.shape.glideFactor
        val ax = steerAccel + windPush

        var vx = state.kiteVx + ax * dt
        var vy = state.kiteVy + ay * dt

        // Soft air drag
        vx *= (1f - AIR_DRAG_X * dt).coerceAtLeast(0.2f)
        vy *= (1f - AIR_DRAG_Y * dt).coerceAtLeast(0.2f)
        vx = vx.coerceIn(-MAX_VX, MAX_VX)
        vy = vy.coerceIn(-MAX_VY, MAX_VY)

        // Soft hover wave when completely idle so the kite looks alive even with gentle wind
        val idleFloat = sin(elapsed * 2.1f) * 0.015f

        var x = state.kiteX + vx * dt
        var y = state.kiteY + (vy + idleFloat) * dt

        if (x < MIN_X) {
            x = MIN_X
            vx = abs(vx) * 0.35f
        } else if (x > MAX_X) {
            x = MAX_X
            vx = -abs(vx) * 0.35f
        }

        if (y < MIN_Y) {
            y = MIN_Y
            vy = abs(vy) * 0.20f
        } else if (y > MAX_Y) {
            y = MAX_Y
            vy = -abs(vy) * 0.15f
        }

        // Smooth tilt into motion and wind
        val targetAngle = (vx * 56f + input.steer * 14f).coerceIn(-28f, 28f)
        val angleDeg = state.angleDeg + (targetAngle - state.angleDeg) * (6.5f * dt).coerceAtMost(1f)
        val tailPhase = state.tailPhase + dt * (4.2f + tension * 5.2f + windStrength * 6f)

        // Sendaren bamboo bow hum sweet spot
        val speed = hypot(vx, vy)
        val isHumming = input.pulling && tension in 0.52f..0.92f && speed >= 0.06f
        if (isHumming && !state.isHumming) {
            events.add(LayanganEvent.SENDAREN_HUM)
        }

        // Update clouds & gentle nudge (never crashes or cuts)
        var cloudCooldown = (state.cloudCooldownSec - dt).coerceAtLeast(0f)
        val updatedClouds = state.clouds.map { c ->
            var nx = c.x + c.speed * windDir * dt
            if (nx > 1.18f) nx = -0.18f
            if (nx < -0.18f) nx = 1.18f
            val dx = x - nx
            val dy = y - c.y
            val rx = c.width * 0.44f
            val ry = c.height * 0.44f
            if (cloudCooldown <= 0f && abs(dx) < rx && abs(dy) < ry && started) {
                val pushDir = if (dx >= 0f) 1f else -1f
                vx = (vx + pushDir * 0.15f).coerceIn(-MAX_VX, MAX_VX)
                vy = (vy + 0.05f).coerceIn(-MAX_VY, MAX_VY)
                cloudCooldown = 1.0f
                events.add(LayanganEvent.CLOUD_BRUSHED)
            }
            c.copy(x = nx)
        }

        // Gentle hoop bobbing
        val hoopBobAmp = if (state.level == LayanganLevel.TANTANGAN) 0.045f else 0.018f
        val hoopPhase = state.activeHoop.phase + dt * 1.4f
        val hoopX = (state.activeHoop.x + sin(hoopPhase) * hoopBobAmp * dt * 2.0f)
            .coerceIn(0.18f, 0.82f)
        var activeHoop = state.activeHoop.copy(x = hoopX, phase = hoopPhase)

        var hoops = state.hoopsCollected
        var nearCooldown = (state.nearHoopCooldownSec - dt).coerceAtLeast(0f)
        val distToHoop = hypot(x - activeHoop.x, y - activeHoop.y)
        val catchRadius = activeHoop.radius + 0.048f

        var altitude = altitudeFromY(y)
        var peakAlt = maxOf(state.peakAltitudeMeters, altitude)
        var isFinished = false
        var winner: LayanganPlayer? = null
        var isDraw = false
        var currentPlayer = state.currentPlayer
        var p1 = state.p1
        var p2 = state.p2
        var pullsUsed = state.pullsUsedInTurn
        var settling = state.settlingTurnEnd
        var settleRem = state.settleRemainingSec

        if (started && !settling) {
            if (distToHoop <= catchRadius) {
                hoops += 1
                events.add(LayanganEvent.HOOP_COLLECTED)
                if (state.mode == LayanganMode.SOLO && hoops >= state.totalHoopsTarget) {
                    altitude = 100
                    peakAlt = 100
                    isFinished = true
                    events.add(LayanganEvent.GAME_FINISHED)
                } else {
                    val nextIdx = hoops + 1
                    activeHoop = spawnHoop(
                        index = nextIdx,
                        total = state.totalHoopsTarget,
                        level = state.level,
                        previousX = activeHoop.x,
                        rng = rng
                    )
                    if (state.mode == LayanganMode.TWO_PLAYER && hoops >= state.totalHoopsTarget) {
                        settling = true
                        settleRem = 0.75f
                    }
                }
            } else if (distToHoop <= catchRadius + 0.06f && nearCooldown <= 0f && input.pulling) {
                nearCooldown = 1.6f
                events.add(LayanganEvent.NEAR_HOOP)
            }
        }

        // Berdua calm turn settle (no timer!)
        if (state.mode == LayanganMode.TWO_PLAYER && settling && !isFinished) {
            settleRem -= dt
            if (settleRem <= 0f) {
                val updatedScore = if (currentPlayer == LayanganPlayer.PLAYER_1) {
                    p1.copy(
                        hoopsCollected = p1.hoopsCollected + hoops,
                        peakAltitudeMeters = maxOf(p1.peakAltitudeMeters, peakAlt),
                        turnsCompleted = p1.turnsCompleted + 1
                    )
                } else {
                    p2.copy(
                        hoopsCollected = p2.hoopsCollected + hoops,
                        peakAltitudeMeters = maxOf(p2.peakAltitudeMeters, peakAlt),
                        turnsCompleted = p2.turnsCompleted + 1
                    )
                }
                if (currentPlayer == LayanganPlayer.PLAYER_1) {
                    p1 = updatedScore
                } else {
                    p2 = updatedScore
                }

                if (p1.turnsCompleted >= TWO_PLAYER_TURNS_EACH && p2.turnsCompleted >= TWO_PLAYER_TURNS_EACH) {
                    isFinished = true
                    when {
                        p1.hoopsCollected > p2.hoopsCollected -> winner = LayanganPlayer.PLAYER_1
                        p2.hoopsCollected > p1.hoopsCollected -> winner = LayanganPlayer.PLAYER_2
                        p1.peakAltitudeMeters > p2.peakAltitudeMeters -> winner = LayanganPlayer.PLAYER_1
                        p2.peakAltitudeMeters > p1.peakAltitudeMeters -> winner = LayanganPlayer.PLAYER_2
                        else -> isDraw = true
                    }
                    events.add(LayanganEvent.GAME_FINISHED)
                } else {
                    currentPlayer = currentPlayer.opponent()
                    hoops = 0
                    pullsUsed = 0
                    settling = false
                    settleRem = 0f
                    x = 0.50f
                    y = 0.24f
                    vx = 0f
                    vy = 0f
                    altitude = altitudeFromY(y)
                    peakAlt = altitude
                    activeHoop = spawnHoop(1, TWO_PLAYER_MAX_HOOPS_PER_TURN, state.level, 0.50f, rng)
                    events.add(LayanganEvent.TURN_CHANGED)
                }
            }
        }

        val next = state.copy(
            currentPlayer = currentPlayer,
            p1 = p1,
            p2 = p2,
            kiteX = x,
            kiteY = y,
            kiteVx = vx,
            kiteVy = vy,
            angleDeg = angleDeg,
            tension = tension,
            windDir = windDir,
            windStrength = windStrength,
            elapsedSec = elapsed,
            tailPhase = tailPhase,
            isHumming = isHumming,
            hoopsCollected = hoops,
            activeHoop = activeHoop,
            clouds = updatedClouds,
            altitudeMeters = altitude,
            peakAltitudeMeters = peakAlt,
            pullsUsedInTurn = pullsUsed,
            settlingTurnEnd = settling,
            settleRemainingSec = settleRem,
            hasStartedRound = started,
            isFinished = isFinished,
            winner = winner,
            isDraw = isDraw,
            cloudCooldownSec = cloudCooldown,
            nearHoopCooldownSec = nearCooldown,
            rngSeed = rng.nextLong()
        )
        return LayanganStepResult(next, events)
    }

    /** Record one completed pull in Berdua mode (called on release or Tarik tap). */
    fun registerPullCompleted(state: LayanganState): LayanganState {
        if (state.mode != LayanganMode.TWO_PLAYER || state.isFinished || state.settlingTurnEnd) {
            return state
        }
        val nextPulls = state.pullsUsedInTurn + 1
        val endTurn = nextPulls >= state.maxPullsPerTurn
        return state.copy(
            hasStartedRound = true,
            pullsUsedInTurn = nextPulls.coerceAtMost(state.maxPullsPerTurn),
            settlingTurnEnd = endTurn,
            settleRemainingSec = if (endTurn) 0.90f else 0f
        )
    }

    private fun spawnHoop(
        index: Int,
        total: Int,
        level: LayanganLevel,
        previousX: Float,
        rng: Random
    ): LayanganHoop {
        val progress = ((index - 1).coerceAtLeast(0).toFloat() / (total - 1).coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
        val baseY = (0.36f + progress * 0.44f + (rng.nextFloat() - 0.5f) * 0.04f)
            .coerceIn(0.32f, 0.80f)
        // Alternate gently across left/right sky so steering feels rewarding.
        val wantRight = previousX <= 0.50f
        val baseX = if (wantRight) {
            0.56f + rng.nextFloat() * 0.20f
        } else {
            0.24f + rng.nextFloat() * 0.20f
        }
        val radius = if (level == LayanganLevel.TANTANGAN) 0.072f else 0.095f
        return LayanganHoop(
            index = index,
            x = baseX.coerceIn(0.20f, 0.80f),
            y = baseY,
            radius = radius,
            phase = rng.nextFloat() * PI.toFloat() * 2f
        )
    }

    private fun createInitialClouds(level: LayanganLevel, rng: Random): List<LayanganCloud> {
        val count = if (level == LayanganLevel.TANTANGAN) 3 else 2
        val baseSpeed = if (level == LayanganLevel.TANTANGAN) 0.046f else 0.024f
        return List(count) { idx ->
            val y = when (idx) {
                0 -> 0.48f
                1 -> 0.72f
                else -> 0.60f
            }
            val x = when (idx) {
                0 -> 0.22f
                1 -> 0.78f
                else -> 0.50f
            }
            LayanganCloud(
                id = idx,
                x = x,
                y = y,
                width = 0.20f + rng.nextFloat() * 0.04f,
                height = 0.095f,
                speed = baseSpeed + idx * 0.009f
            )
        }
    }
}
