package com.example.games.kelereng

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin deterministic 2D marble physics and rules engine for Indonesian Kelereng / Gundu.
 * Zero Android, Compose, network, or storage imports.
 *
 * World coordinates (canonical portrait orientation; landscape rotates cleanly in geometry):
 * - X in [-COURT_HALF_X, +COURT_HALF_X]
 * - Y in [-COURT_HALF_Y, +COURT_HALF_Y]
 * - Ring center at (0, RING_CENTER_Y), radius RING_RADIUS
 * - Shoot baseline (*garis tembak*) at Y = SHOOT_LINE_Y (shooter shoots toward -Y)
 */
object KelerengEngine {
    const val SHOOTER_ID = 0

    const val COURT_HALF_X = 0.62f
    const val COURT_HALF_Y = 0.88f
    const val RING_CENTER_X = 0f
    const val RING_CENTER_Y = -0.14f
    const val RING_RADIUS = 0.28f
    const val SHOOT_LINE_Y = 0.58f

    const val SHOOTER_RADIUS = 0.056f
    const val TARGET_RADIUS = 0.048f
    const val SHOOTER_MASS = 1.38f
    const val TARGET_MASS = 1.0f

    const val MIN_SHOT_POWER = 0.14f
    const val MAX_LAUNCH_SPEED = 2.45f
    const val MIN_LAUNCH_SPEED = 0.68f

    private const val FIXED_DT = 1f / 60f
    private const val MAX_SIM_STEPS = 240
    private const val RESTITUTION_MARBLE = 0.86f
    private const val RESTITUTION_WALL = 0.58f
    private const val LINEAR_DECEL = 0.66f
    private const val VISCOUS_DAMP = 0.72f
    private const val STOP_SPEED = 0.024f
    private const val RING_EXIT_MARGIN = 0.012f
    private const val FRAME_STRIDE = 2 // 30 FPS snapshots are crisp and tiny in memory

    private class DetRng(seed: Long) {
        private var state = if (seed == 0L) 0x9E3779B97F4A7C15UL.toLong() else seed

        fun nextFloat(): Float {
            var x = state
            x = x xor (x shl 13)
            x = x xor (x ushr 7)
            x = x xor (x shl 17)
            state = x
            return ((x and 0x7FFFFFL).toFloat() / 0x800000L.toFloat())
        }

        fun nextSigned(): Float = nextFloat() * 2f - 1f
    }

    fun createGame(
        boardSize: KelerengBoardSize = KelerengBoardSize.KLASIK,
        mode: KelerengMode = KelerengMode.LAWAN_HAHO,
        level: KelerengLevel = KelerengLevel.PAS,
        seed: Long = 1L
    ): KelerengState {
        val rng = DetRng(seed * 6364136223846793005L + 1442695040888963407L)
        val targets = mutableListOf<MarbleBody>()
        val ringRadiusInner = if (boardSize == KelerengBoardSize.KECIL) 0.135f else 0.155f
        val baseAngle = rng.nextFloat() * (PI.toFloat() * 2f)

        // Center target marble
        targets.add(
            MarbleBody(
                id = 1,
                x = RING_CENTER_X + rng.nextSigned() * 0.010f,
                y = RING_CENTER_Y + rng.nextSigned() * 0.010f,
                radius = TARGET_RADIUS,
                mass = TARGET_MASS,
                isShooter = false,
                inPlay = true,
                spriteIndex = 0
            )
        )

        val outerCount = boardSize.targetCount - 1
        for (i in 0 until outerCount) {
            val angle = baseAngle + i * (PI.toFloat() * 2f / outerCount)
            val jitterR = ringRadiusInner + rng.nextSigned() * 0.015f
            targets.add(
                MarbleBody(
                    id = i + 2,
                    x = RING_CENTER_X + cos(angle) * jitterR,
                    y = RING_CENTER_Y + sin(angle) * jitterR,
                    radius = TARGET_RADIUS,
                    mass = TARGET_MASS,
                    isShooter = false,
                    inPlay = true,
                    spriteIndex = (i + 1) % 5
                )
            )
        }

        return KelerengState(
            boardSize = boardSize,
            mode = mode,
            level = level,
            shooter = resetShooter(),
            targets = targets,
            currentTurn = KelerengPlayer.PEMAIN_1,
            scoreP1 = 0,
            scoreP2 = 0,
            firstShotMade = false,
            totalShots = 0,
            streakCount = 0,
            shooterAtBaseline = true,
            winner = KelerengWinner.NONE,
            lastNotice = KelerengNotice.NONE,
            lastKnockedOutCount = 0,
            seed = seed
        )
    }

    fun resetShooter(xOffset: Float = 0f): MarbleBody = MarbleBody(
        id = SHOOTER_ID,
        x = xOffset.coerceIn(-COURT_HALF_X + SHOOTER_RADIUS * 2.2f, COURT_HALF_X - SHOOTER_RADIUS * 2.2f),
        y = SHOOT_LINE_Y,
        vx = 0f,
        vy = 0f,
        radius = SHOOTER_RADIUS,
        mass = SHOOTER_MASS,
        isShooter = true,
        inPlay = true,
        spriteIndex = 0
    )

    /** Ensures saved state cannot trap gameplay or contain invalid positions/scores. */
    fun isConsistent(state: KelerengState): Boolean {
        if (state.targets.size != state.boardSize.targetCount) return false
        if (state.scoreP1 < 0 || state.scoreP2 < 0) return false
        if (state.scoreP1 + state.scoreP2 + state.remainingInRing != state.boardSize.targetCount) return false
        if (state.targets.any { !it.x.isFinite() || !it.y.isFinite() }) return false
        if (!state.shooter.x.isFinite() || !state.shooter.y.isFinite()) return false
        if (!state.isFinished && state.remainingInRing == 0) return false
        return true
    }

    /** Compute launch speed from normalized power in [0..1]. */
    fun launchSpeed(power: Float): Float {
        val clamped = power.coerceIn(0f, 1f)
        return MIN_LAUNCH_SPEED + (MAX_LAUNCH_SPEED - MIN_LAUNCH_SPEED) * clamped
    }

    /** Normalize shot direction; returns null if vector is too short. */
    fun normalizeShot(dirX: Float, dirY: Float, power: Float): KelerengShot? {
        if (!dirX.isFinite() || !dirY.isFinite() || !power.isFinite()) return null
        if (power < MIN_SHOT_POWER) return null
        val len = hypot(dirX, dirY)
        if (len < 1e-4f) return null
        return KelerengShot(dirX / len, dirY / len, power.coerceIn(MIN_SHOT_POWER, 1f))
    }

    /** Build short dotted preview points for the slingshot aim guide. */
    fun previewPath(state: KelerengState, shot: KelerengShot, dotCount: Int = 8): List<Pair<Float, Float>> {
        val normalized = normalizeShot(shot.dirX, shot.dirY, shot.power) ?: return emptyList()
        val speed = launchSpeed(normalized.power)
        var x = state.shooter.x
        var y = state.shooter.y
        var vx = normalized.dirX * speed
        var vy = normalized.dirY * speed
        val points = mutableListOf<Pair<Float, Float>>()
        val stepLimit = (dotCount * 4).coerceAtLeast(8)
        for (s in 1..stepLimit) {
            x += vx * FIXED_DT
            y += vy * FIXED_DT
            val curSpeed = hypot(vx, vy)
            if (curSpeed > 0f) {
                val nextSpeed = (curSpeed - LINEAR_DECEL * FIXED_DT) * (1f - VISCOUS_DAMP * FIXED_DT)
                val ratio = if (nextSpeed <= 0f) 0f else nextSpeed / curSpeed
                vx *= ratio
                vy *= ratio
            }
            if (x - SHOOTER_RADIUS < -COURT_HALF_X) {
                x = -COURT_HALF_X + SHOOTER_RADIUS
                vx = abs(vx) * RESTITUTION_WALL
            } else if (x + SHOOTER_RADIUS > COURT_HALF_X) {
                x = COURT_HALF_X - SHOOTER_RADIUS
                vx = -abs(vx) * RESTITUTION_WALL
            }
            if (y - SHOOTER_RADIUS < -COURT_HALF_Y) {
                y = -COURT_HALF_Y + SHOOTER_RADIUS
                vy = abs(vy) * RESTITUTION_WALL
            } else if (y + SHOOTER_RADIUS > COURT_HALF_Y) {
                y = COURT_HALF_Y - SHOOTER_RADIUS
                vy = -abs(vy) * RESTITUTION_WALL
            }
            // Stop guide if it reaches a target marble (kids love seeing the exact contact point!).
            var hitTarget = false
            for (t in state.targets) {
                if (!t.inPlay) continue
                val d = hypot(x - t.x, y - t.y)
                if (d <= SHOOTER_RADIUS + t.radius) {
                    hitTarget = true
                    break
                }
            }
            if (s % 4 == 0 || hitTarget) {
                points.add(x to y)
            }
            if (hitTarget || points.size >= dotCount) break
        }
        return points
    }

    /** Executes one full deterministic marble flick until all bodies rest cleanly. */
    fun applyShot(state: KelerengState, rawShot: KelerengShot, recordFrames: Boolean = true): KelerengShotResult {
        if (state.isFinished) {
            return KelerengShotResult(accepted = false, state = state)
        }
        val shot = normalizeShot(rawShot.dirX, rawShot.dirY, rawShot.power)
            ?: return KelerengShotResult(
                accepted = false,
                state = state.copy(lastNotice = KelerengNotice.PULL_LONGER)
            )

        val speed = launchSpeed(shot.power)
        val bodies = mutableListOf<MarbleBody>()
        bodies.add(
            state.shooter.copy(
                vx = shot.dirX * speed,
                vy = shot.dirY * speed,
                inPlay = true
            )
        )
        for (t in state.targets) {
            if (t.inPlay) {
                bodies.add(t.copy(vx = 0f, vy = 0f))
            }
        }

        val outIds = mutableListOf<Int>()
        val outIdSet = mutableSetOf<Int>()
        val frames = if (recordFrames) mutableListOf<KelerengFrame>() else null

        if (frames != null) {
            frames.add(KelerengFrame(marbles = snapshotBodies(bodies)))
        }

        var step = 0
        var pendingClack = false
        var pendingWall = false
        val pendingOut = mutableListOf<Int>()

        while (step < MAX_SIM_STEPS) {
            step++
            var anyMoving = false

            // 1. Integrate positions & gentle ground friction
            for (i in bodies.indices) {
                val b = bodies[i]
                if (!b.inPlay) continue
                val nx = b.x + b.vx * FIXED_DT
                val ny = b.y + b.vy * FIXED_DT
                var nvx = b.vx
                var nvy = b.vy
                val sp = hypot(nvx, nvy)
                if (sp > STOP_SPEED) {
                    val damped = ((sp - LINEAR_DECEL * FIXED_DT) * (1f - VISCOUS_DAMP * FIXED_DT)).coerceAtLeast(0f)
                    if (damped > STOP_SPEED) {
                        val s = damped / sp
                        nvx *= s
                        nvy *= s
                        anyMoving = true
                    } else {
                        nvx = 0f
                        nvy = 0f
                    }
                } else {
                    nvx = 0f
                    nvy = 0f
                }

                // Soft raised clay curb boundary
                var fx = nx
                var fy = ny
                if (fx - b.radius < -COURT_HALF_X) {
                    fx = -COURT_HALF_X + b.radius
                    nvx = abs(nvx) * RESTITUTION_WALL
                    if (sp > 0.14f) pendingWall = true
                } else if (fx + b.radius > COURT_HALF_X) {
                    fx = COURT_HALF_X - b.radius
                    nvx = -abs(nvx) * RESTITUTION_WALL
                    if (sp > 0.14f) pendingWall = true
                }
                if (fy - b.radius < -COURT_HALF_Y) {
                    fy = -COURT_HALF_Y + b.radius
                    nvy = abs(nvy) * RESTITUTION_WALL
                    if (sp > 0.14f) pendingWall = true
                } else if (fy + b.radius > COURT_HALF_Y) {
                    fy = COURT_HALF_Y - b.radius
                    nvy = -abs(nvy) * RESTITUTION_WALL
                    if (sp > 0.14f) pendingWall = true
                }

                bodies[i] = b.copy(x = fx, y = fy, vx = nvx, vy = nvy)
            }

            // 2. Pairwise elastic-ish marble collisions (2 gentle solver passes for clean clusters)
            repeat(2) {
                for (i in 0 until bodies.size) {
                    val a = bodies[i]
                    if (!a.inPlay) continue
                    for (j in i + 1 until bodies.size) {
                        val b = bodies[j]
                        if (!b.inPlay) continue
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val distSq = dx * dx + dy * dy
                        val minDist = a.radius + b.radius
                        if (distSq >= minDist * minDist) continue

                        val dist = sqrt(distSq.coerceAtLeast(1e-8f))
                        val nx = if (dist > 1e-4f) dx / dist else 1f
                        val ny = if (dist > 1e-4f) dy / dist else 0f
                        val overlap = minDist - dist

                        val invMa = 1f / a.mass
                        val invMb = 1f / b.mass
                        val invSum = invMa + invMb

                        val ax = a.x - nx * overlap * (invMa / invSum)
                        val ay = a.y - ny * overlap * (invMa / invSum)
                        val bx = b.x + nx * overlap * (invMb / invSum)
                        val by = b.y + ny * overlap * (invMb / invSum)

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny

                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy
                        if (velAlongNormal < 0f) {
                            val jImpulse = -(1f + RESTITUTION_MARBLE) * velAlongNormal / invSum
                            val ix = jImpulse * nx
                            val iy = jImpulse * ny
                            avx -= ix * invMa
                            avy -= iy * invMa
                            bvx += ix * invMb
                            bvy += iy * invMb
                            if (-velAlongNormal > 0.10f) {
                                pendingClack = true
                            }
                            anyMoving = true
                        }
                        bodies[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy)
                        bodies[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
                    }
                }
            }

            // 3. Check target marbles that cleanly crossed outside the chalk ring
            for (i in 1 until bodies.size) {
                val b = bodies[i]
                if (!b.inPlay || b.id in outIdSet) continue
                val dFromRing = hypot(b.x - RING_CENTER_X, b.y - RING_CENTER_Y)
                if (dFromRing > RING_RADIUS + b.radius * 0.2f + RING_EXIT_MARGIN) {
                    outIdSet.add(b.id)
                    outIds.add(b.id)
                    pendingOut.add(b.id)
                }
            }

            val recordThis = frames != null && (step % FRAME_STRIDE == 0 || pendingOut.isNotEmpty() || !anyMoving)
            if (recordThis) {
                frames.add(
                    KelerengFrame(
                        marbles = snapshotBodies(bodies),
                        newlyKnockedOut = if (pendingOut.isEmpty()) emptyList() else pendingOut.toList(),
                        hadMarbleClack = pendingClack,
                        hadWallBounce = pendingWall
                    )
                )
                pendingClack = false
                pendingWall = false
                pendingOut.clear()
            }

            if (!anyMoving) break
        }

        // Rebuild updated marble bodies; knocked-out marbles leave the ring to the player's tray.
        val finalShooterRaw = bodies.first()
        val updatedById = bodies.associateBy { it.id }
        val updatedTargets = state.targets.map { original ->
            when {
                !original.inPlay -> original
                original.id in outIdSet -> original.copy(inPlay = false, vx = 0f, vy = 0f)
                else -> {
                    val sim = updatedById[original.id]
                    if (sim != null) {
                        // Gentle guard so uncollected targets never get stuck overlapping slightly outside
                        original.copy(x = sim.x, y = sim.y, vx = 0f, vy = 0f, inPlay = true)
                    } else original
                }
            }
        }

        val added = outIds.size
        val newP1 = state.scoreP1 + if (state.currentTurn == KelerengPlayer.PEMAIN_1) added else 0
        val newP2 = state.scoreP2 + if (state.currentTurn == KelerengPlayer.PEMAIN_2) added else 0
        val allCleared = updatedTargets.none { it.inPlay }

        val shooterDist = hypot(finalShooterRaw.x - RING_CENTER_X, finalShooterRaw.y - RING_CENTER_Y)
        val shooterInRing = shooterDist < RING_RADIUS - SHOOTER_RADIUS * 0.2f

        val winner = when {
            !allCleared -> KelerengWinner.NONE
            newP1 > newP2 -> KelerengWinner.PEMAIN_1
            newP2 > newP1 -> KelerengWinner.PEMAIN_2
            else -> KelerengWinner.DRAW
        }

        // Bonus turn if at least 1 marble knocked out & game still ongoing!
        val bonusTurn = !allCleared && added > 0
        val nextTurn = if (bonusTurn) state.currentTurn else state.currentTurn.opponent()

        // Where does the next shooter marble rest?
        val canStayForBonus = bonusTurn &&
            !shooterInRing &&
            abs(finalShooterRaw.x) < COURT_HALF_X - SHOOTER_RADIUS * 1.5f &&
            finalShooterRaw.y < COURT_HALF_Y - SHOOTER_RADIUS * 1.6f &&
            finalShooterRaw.y > -COURT_HALF_Y + SHOOTER_RADIUS * 1.6f &&
            updatedTargets.none { it.inPlay && hypot(it.x - finalShooterRaw.x, it.y - finalShooterRaw.y) < SHOOTER_RADIUS + TARGET_RADIUS + 0.02f }

        val nextShooter = if (canStayForBonus) {
            finalShooterRaw.copy(vx = 0f, vy = 0f)
        } else {
            resetShooter()
        }

        val notice = when {
            allCleared -> KelerengNotice.NONE
            bonusTurn -> KelerengNotice.BONUS_TURN
            shooterInRing -> KelerengNotice.SHOOTER_IN_RING
            else -> KelerengNotice.MISS_TURN
        }

        val nextState = state.copy(
            shooter = nextShooter,
            targets = updatedTargets,
            currentTurn = if (allCleared) state.currentTurn else nextTurn,
            scoreP1 = newP1,
            scoreP2 = newP2,
            firstShotMade = true,
            totalShots = state.totalShots + 1,
            streakCount = if (bonusTurn) state.streakCount + 1 else 0,
            shooterAtBaseline = !canStayForBonus,
            winner = winner,
            lastNotice = notice,
            lastKnockedOutCount = added,
            seed = state.seed * 1103515245L + 12345L
        )

        return KelerengShotResult(
            accepted = true,
            state = nextState,
            knockedOutIds = outIds,
            shooterStoppedInRing = shooterInRing,
            bonusTurn = bonusTurn,
            frames = frames ?: emptyList(),
            shot = shot
        )
    }

    /** Gentle deterministic hint shot targeting the active marble nearest the ring rim. */
    fun hintShot(state: KelerengState): KelerengShot? {
        val target = bestTarget(state) ?: return null
        val dx = target.x - state.shooter.x
        val dy = target.y - state.shooter.y
        val dist = hypot(dx, dy).coerceAtLeast(0.05f)
        val power = (dist * 0.88f + 0.16f).coerceIn(0.45f, 0.82f)
        return normalizeShot(dx, dy, power)
    }

    /** Gentle Haho AI choosing a real physics shot tuned by [KelerengLevel]. */
    fun chooseAiShot(state: KelerengState): KelerengShot? {
        val activeTargets = state.targets.filter { it.inPlay }
        if (activeTargets.isEmpty()) return null
        val rng = DetRng(state.seed + state.totalShots * 9973L + 31L)

        // Pick a great target: prefer marbles closer to the ring rim on higher levels.
        val chosen = if (state.level == KelerengLevel.SANTAI) {
            activeTargets[(rng.nextFloat() * activeTargets.size).toInt().coerceIn(0, activeTargets.lastIndex)]
        } else {
            bestTarget(state) ?: activeTargets.first()
        }

        // Slight aim line adjustment to push target away from ring center (authentic strategy!)
        val awayX = chosen.x - RING_CENTER_X
        val awayY = chosen.y - RING_CENTER_Y
        val awayLen = hypot(awayX, awayY).coerceAtLeast(0.001f)
        val aimOffset = if (state.level == KelerengLevel.JAGO) TARGET_RADIUS * 0.25f else 0f
        val aimX = chosen.x - (awayX / awayLen) * aimOffset
        val aimY = chosen.y - (awayY / awayLen) * aimOffset

        val baseAngle = atan2(aimY - state.shooter.y, aimX - state.shooter.x)
        val dist = hypot(aimX - state.shooter.x, aimY - state.shooter.y)
        val basePower = (dist * 0.86f + 0.28f).coerceIn(0.48f, 0.90f)

        val finalAngle = baseAngle + rng.nextSigned() * state.level.aimSpreadRad
        val finalPower = (basePower + rng.nextSigned() * state.level.powerSpread).coerceIn(0.32f, 0.96f)
        return normalizeShot(cos(finalAngle), sin(finalAngle), finalPower)
    }

    private fun bestTarget(state: KelerengState): MarbleBody? {
        val active = state.targets.filter { it.inPlay }
        if (active.isEmpty()) return null
        return active.maxByOrNull { t ->
            val fromCenter = hypot(t.x - RING_CENTER_X, t.y - RING_CENTER_Y)
            val fromShooter = hypot(t.x - state.shooter.x, t.y - state.shooter.y)
            fromCenter * 1.4f - fromShooter * 0.35f
        }
    }

    private fun snapshotBodies(bodies: List<MarbleBody>): List<MarbleBody> =
        ArrayList<MarbleBody>(bodies.size).apply {
            for (b in bodies) {
                add(b.copy(vx = 0f, vy = 0f))
            }
        }
}
