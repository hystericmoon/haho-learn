package com.example.games.bolabekel

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure Kotlin deterministic rules engine for Indonesian traditional Bola Bekel.
 * Zero Android, Compose, storage, or network dependencies.
 */
object BolaBekelEngine {
    const val COURT_HALF_X = 0.88f
    const val COURT_HALF_Y = 0.88f
    const val SEED_MIN_X = -0.68f
    const val SEED_MAX_X = 0.68f
    const val SEED_MIN_Y = -0.68f
    const val SEED_MAX_Y = 0.18f
    const val MIN_SEED_SPACING = 0.30f
    const val BOUNCE_PAD_X = 0f
    const val BOUNCE_PAD_Y = 0.58f
    const val BOUNCE_PAD_RADIUS = 0.24f
    const val SEED_HIT_RADIUS = 0.145f
    const val BOUNCE_TIME_RATIO = 0.46f

    private class Lcg(seed: Long) {
        private var state: Long = (seed xor 0x5DEECE66DL) and ((1L shl 48) - 1L)
        fun nextInt(bound: Int): Int {
            state = (state * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1L)
            val value = ((state ushr 17) and 0x7FFFFFFFL).toInt()
            return if (bound > 0) value % bound else 0
        }
        fun nextFloat(): Float = nextInt(10_000) / 10_000f
        fun currentSeed(): Long = state
    }

    fun createGame(
        count: BolaBekelCount = BolaBekelCount.KLASIK,
        mode: BolaBekelMode = BolaBekelMode.SENDIRI,
        speed: BolaBekelSpeed = BolaBekelSpeed.SANTAI,
        seed: Long = 101L
    ): BolaBekelState {
        val (scattered, nextRng) = scatterSeeds(count.seedCount, seed)
        return BolaBekelState(
            count = count,
            mode = mode,
            speed = speed,
            phase = BolaBekelPhase.READY,
            currentTurn = BolaBekelPlayer.PEMAIN_1,
            seeds = scattered,
            pickedIdsThisToss = emptyList(),
            p1 = BolaBekelPlayerProgress(),
            p2 = BolaBekelPlayerProgress(),
            firstTossMade = false,
            totalTosses = 0,
            seedRng = nextRng,
            winner = null,
            lastNotice = BolaBekelNotice.NONE
        )
    }

    /** Generates well-spaced, deterministic seed coordinates inside the play mat. */
    fun scatterSeeds(count: Int, seed: Long): Pair<List<BolaBekelSeed>, Long> {
        val rng = Lcg(seed)
        val placed = ArrayList<BolaBekelSeed>(count)
        var attempts = 0
        val minDist = MIN_SEED_SPACING
        while (placed.size < count && attempts < 500) {
            attempts++
            val x = SEED_MIN_X + rng.nextFloat() * (SEED_MAX_X - SEED_MIN_X)
            val y = SEED_MIN_Y + rng.nextFloat() * (SEED_MAX_Y - SEED_MIN_Y)
            val tooClose = placed.any { hypot(it.x - x, it.y - y) < minDist }
            if (!tooClose) {
                placed.add(
                    BolaBekelSeed(
                        id = placed.size + 1,
                        x = x,
                        y = y,
                        rotationDeg = rng.nextFloat() * 360f,
                        collected = false
                    )
                )
            }
        }
        // Fallback grid if random rejection didn't fill every slot
        if (placed.size < count) {
            val cols = 3
            val rows = (count + cols - 1) / cols
            val fallback = ArrayList<BolaBekelSeed>(count)
            for (i in 0 until count) {
                val r = i / cols
                val c = i % cols
                val fx = -0.44f + c * 0.44f
                val fy = -0.48f + r * 0.42f
                val clampedY = fy.coerceIn(SEED_MIN_Y, SEED_MAX_Y)
                val jitterX = if (rows == 1) 0f else (if (r % 2 == 1) 0.06f else -0.06f)
                fallback.add(
                    BolaBekelSeed(
                        id = i + 1,
                        x = (fx + jitterX).coerceIn(SEED_MIN_X, SEED_MAX_X),
                        y = clampedY,
                        rotationDeg = ((i * 57) % 360).toFloat(),
                        collected = false
                    )
                )
            }
            return fallback to rng.currentSeed()
        }
        return placed to rng.currentSeed()
    }

    /** Throws the ball up from the bounce pad. Spends ticket only on first toss via host. */
    fun tossBall(state: BolaBekelState): BolaBekelActionResult {
        if (state.phase != BolaBekelPhase.READY || state.isFinished) {
            return BolaBekelActionResult(state, accepted = false)
        }
        return BolaBekelActionResult(
            state = state.copy(
                phase = BolaBekelPhase.IN_AIR,
                pickedIdsThisToss = emptyList(),
                firstTossMade = true,
                totalTosses = state.totalTosses + 1,
                lastNotice = BolaBekelNotice.NONE
            ),
            accepted = true
        )
    }

    /** Picks a single uncollected seed while the ball is in the air. */
    fun pickSeed(state: BolaBekelState, seedId: Int): BolaBekelActionResult {
        if (state.phase == BolaBekelPhase.READY) {
            return BolaBekelActionResult(
                state = state.copy(lastNotice = BolaBekelNotice.TOSS_FIRST),
                accepted = false
            )
        }
        if (state.phase != BolaBekelPhase.IN_AIR) {
            return BolaBekelActionResult(state, accepted = false)
        }
        val target = state.seeds.firstOrNull { it.id == seedId }
            ?: return BolaBekelActionResult(state, accepted = false)
        if (target.collected || seedId in state.pickedIdsThisToss) {
            return BolaBekelActionResult(state, accepted = false)
        }
        if (state.pickedIdsThisToss.size >= state.currentTargetPick) {
            return BolaBekelActionResult(
                state = state.copy(lastNotice = BolaBekelNotice.ENOUGH_PICKED),
                accepted = false
            )
        }
        val updated = state.pickedIdsThisToss + seedId
        return BolaBekelActionResult(
            state = state.copy(
                pickedIdsThisToss = updated,
                lastNotice = BolaBekelNotice.NONE
            ),
            accepted = true
        )
    }

    /** Picks the first available uncollected seed (used by accessible button & keyboard shortcuts). */
    fun pickNextSeed(state: BolaBekelState): BolaBekelActionResult {
        val next = state.seeds.firstOrNull { !it.collected && it.id !in state.pickedIdsThisToss }
            ?: return BolaBekelActionResult(state, accepted = false)
        return pickSeed(state, next.id)
    }

    /** Catches the ball after picking the required number of seeds for the current stage. */
    fun catchBall(state: BolaBekelState): BolaBekelActionResult {
        if (state.phase != BolaBekelPhase.IN_AIR) {
            return BolaBekelActionResult(state, accepted = false)
        }
        val target = state.currentTargetPick
        if (state.pickedIdsThisToss.size < target) {
            return BolaBekelActionResult(
                state = state.copy(lastNotice = BolaBekelNotice.PICK_MORE),
                accepted = false
            )
        }
        return completeSuccessfulCatch(state, autoCaught = false)
    }

    /**
     * Called when the ball flight completes before the player manually tapped Catch.
     * On Santai mode with autoCatchAssist, meeting the target auto-catches gently.
     */
    fun dropBall(state: BolaBekelState): BolaBekelActionResult {
        if (state.phase != BolaBekelPhase.IN_AIR) {
            return BolaBekelActionResult(state, accepted = false)
        }
        val target = state.currentTargetPick
        if (state.speed.autoCatchAssist && state.pickedIdsThisToss.size >= target && target > 0) {
            return completeSuccessfulCatch(state, autoCaught = true)
        }
        val nextTurn = if (state.mode == BolaBekelMode.BERDUA) {
            state.currentTurn.other()
        } else {
            state.currentTurn
        }
        val (freshSeeds, nextRng) = if (state.mode == BolaBekelMode.BERDUA) {
            scatterSeeds(state.count.seedCount, state.seedRng + 17L)
        } else {
            state.seeds to state.seedRng
        }
        return BolaBekelActionResult(
            state = state.copy(
                phase = BolaBekelPhase.READY,
                currentTurn = nextTurn,
                seeds = freshSeeds,
                pickedIdsThisToss = emptyList(),
                seedRng = nextRng,
                lastNotice = if (state.mode == BolaBekelMode.BERDUA) {
                    BolaBekelNotice.TURN_SWITCH
                } else {
                    BolaBekelNotice.BALL_DROPPED
                }
            ),
            accepted = true
        )
    }

    private fun completeSuccessfulCatch(
        state: BolaBekelState,
        autoCaught: Boolean
    ): BolaBekelActionResult {
        val pickedSet = state.pickedIdsThisToss.toSet()
        val updatedSeeds = state.seeds.map { seed ->
            if (seed.id in pickedSet) seed.copy(collected = true) else seed
        }
        val cur = state.activeProgress
        val newTotalPicked = cur.totalPicked + pickedSet.size
        val newCleanCatches = cur.cleanCatches + 1
        val allSeedsCleared = updatedSeeds.all { it.collected }

        val stageCount = state.count.stagePicks.size
        val nextStageIndex = if (allSeedsCleared) cur.stageIndex + 1 else cur.stageIndex
        val newStagesCompleted = if (allSeedsCleared) cur.stagesCompleted + 1 else cur.stagesCompleted
        val updatedProgress = cur.copy(
            stageIndex = nextStageIndex.coerceAtMost(stageCount),
            stagesCompleted = newStagesCompleted,
            totalPicked = newTotalPicked,
            cleanCatches = newCleanCatches
        )

        val newP1 = if (state.currentTurn == BolaBekelPlayer.PEMAIN_1) updatedProgress else state.p1
        val newP2 = if (state.currentTurn == BolaBekelPlayer.PEMAIN_2) updatedProgress else state.p2

        val finishedPlayer = allSeedsCleared && nextStageIndex >= stageCount
        if (finishedPlayer) {
            val winner = when (state.mode) {
                BolaBekelMode.SENDIRI -> BolaBekelPlayer.PEMAIN_1
                BolaBekelMode.BERDUA -> state.currentTurn
            }
            return BolaBekelActionResult(
                state = state.copy(
                    phase = BolaBekelPhase.FINISHED,
                    seeds = updatedSeeds,
                    pickedIdsThisToss = emptyList(),
                    p1 = newP1,
                    p2 = newP2,
                    winner = winner,
                    lastNotice = BolaBekelNotice.STAGE_UP
                ),
                accepted = true,
                autoCaught = autoCaught,
                stageCleared = true
            )
        }

        val (nextSeeds, nextRng) = if (allSeedsCleared) {
            scatterSeeds(state.count.seedCount, state.seedRng + 31L)
        } else {
            updatedSeeds to state.seedRng
        }

        return BolaBekelActionResult(
            state = state.copy(
                phase = BolaBekelPhase.READY,
                seeds = nextSeeds,
                pickedIdsThisToss = emptyList(),
                p1 = newP1,
                p2 = newP2,
                seedRng = nextRng,
                lastNotice = if (allSeedsCleared) BolaBekelNotice.STAGE_UP else BolaBekelNotice.CAUGHT
            ),
            accepted = true,
            autoCaught = autoCaught,
            stageCleared = allSeedsCleared
        )
    }

    /**
     * Smooth single-bounce height curve in [0, 1] for normalized flight time t in [0, 1].
     * First arc peaks at ~0.23, bounces at t = BOUNCE_TIME_RATIO (0.46),
     * second slightly lower arc peaks at ~0.73, lands in catch zone at t = 1.0.
     */
    fun ballHeightAt(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return if (clamped <= BOUNCE_TIME_RATIO) {
            val u = clamped / BOUNCE_TIME_RATIO
            sin(u * Math.PI).toFloat().coerceAtLeast(0f)
        } else {
            val u = (clamped - BOUNCE_TIME_RATIO) / (1f - BOUNCE_TIME_RATIO)
            (0.76f * sin(u * Math.PI).toFloat()).coerceAtLeast(0f)
        }
    }

    /** Sanity validator used before restoring a saved in-progress match. */
    fun isConsistent(state: BolaBekelState): Boolean {
        if (state.seeds.size != state.count.seedCount) return false
        val ids = state.seeds.map { it.id }.toSet()
        if (ids.size != state.seeds.size) return false
        for (s in state.seeds) {
            if (s.x.isNaN() || s.y.isNaN() || abs(s.x) > COURT_HALF_X || abs(s.y) > COURT_HALF_Y) {
                return false
            }
        }
        val stages = state.count.stagePicks.size
        if (state.p1.stageIndex !in 0..stages || state.p2.stageIndex !in 0..stages) return false
        if (state.pickedIdsThisToss.any { it !in ids }) return false
        return true
    }
}
