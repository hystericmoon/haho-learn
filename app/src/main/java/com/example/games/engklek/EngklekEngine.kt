package com.example.games.engklek

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure Kotlin rules engine for Engklek.
 * Zero Android or Compose dependencies. Deterministic via explicit timestamps and seeded [Random].
 */
object EngklekEngine {

    const val CANCEL_PULL_DP = 16f
    const val MAX_PULL_DP = 140f
    const val DEBOUNCE_MS = 120L
    const val MAX_TANTANGAN_RESETS = 3
    const val MAX_BERDUA_LOST_TURNS = 3
    const val STEP_TOP = 6
    const val STEP_START = -1

    /** Creates a fresh match. */
    fun createGame(
        court: EngklekCourt = EngklekCourt.GUNUNG,
        mode: EngklekMode = EngklekMode.SOLO,
        level: EngklekLevel = EngklekLevel.SANTAI,
        gaco: EngklekGaco = EngklekGaco.GENTENG,
        seed: Long = 1L
    ): EngklekGameState = EngklekGameState(
        court = court,
        mode = mode,
        level = level,
        gaco = gaco,
        currentPlayer = EngklekPlayer.PLAYER_1,
        phase = EngklekPhase.TOSS,
        p1 = EngklekPlayerState(targetBox = 1),
        p2 = EngklekPlayerState(targetBox = 1),
        standingStepIndex = STEP_START,
        rngSeed = seed
    )

    /**
     * Normalized bounding box `(left, top, right, bottom)` in court space where:
     * - `x` is `[0f, 1f]` across court width
     * - `y` is `[0f, 1f]` from Start (`0f`) to bottom of Gunung (`0.84f`), Gunung covers `[0.84f, 1f]`.
     */
    fun normalizedBoxBounds(court: EngklekCourt, box: Int): FloatArray {
        val stepIdx = court.stepIndexOf(box)
        val step = court.steps[stepIdx]
        val stepHeight = 0.84f / court.steps.size.toFloat()
        val yBottom = stepIdx * stepHeight
        val yTop = yBottom + stepHeight
        return if (step.size == 1) {
            floatArrayOf(0.22f, yBottom, 0.78f, yTop)
        } else if (step[0] == box) {
            floatArrayOf(0.06f, yBottom, 0.50f, yTop)
        } else {
            floatArrayOf(0.50f, yBottom, 0.94f, yTop)
        }
    }

    /** Center of [box] (1..8) in normalized court space. */
    fun normalizedBoxCenter(court: EngklekCourt, box: Int): CourtPoint {
        val b = normalizedBoxBounds(court, box)
        return CourtPoint((b[0] + b[2]) * 0.5f, (b[1] + b[3]) * 0.5f)
    }

    /**
     * Computes the exact deterministic landing point from a slingshot pull `(pullXDp, pullYDp)`
     * where pulling backward (negative `pullYDp` in court space = toward Start) throws forward
     * along `y`, and pulling sideways aims opposite along `x`.
     */
    fun computeLandingFromPull(pullXDp: Float, pullYDp: Float, maxPullDp: Float = MAX_PULL_DP): CourtPoint {
        val safeMax = maxPullDp.coerceAtLeast(32f)
        // Forward throw corresponds to negative pullYDp (pulled back behind Start line).
        val forwardPull = (-pullYDp).coerceIn(0f, safeMax)
        val normY = (forwardPull / safeMax).coerceIn(0f, 1f)
        // Side pull aims opposite horizontally (slingshot feel).
        val normX = (0.5f + (-pullXDp / safeMax) * 0.78f).coerceIn(0f, 1f)
        return CourtPoint(normX, normY)
    }

    /** Returns the exact pull vector (in dp) that lands squarely at the center of [box]. */
    fun idealPullForBox(court: EngklekCourt, box: Int, maxPullDp: Float = MAX_PULL_DP): Pair<Float, Float> {
        val c = normalizedBoxCenter(court, box)
        val pullX = -(c.x - 0.5f) / 0.78f * maxPullDp
        val pullY = -c.y * maxPullDp
        return pullX to pullY
    }

    /**
     * Returns true if [point] lands inside [targetBox] (or within line margin).
     * When [widerCatch] is true (after 2 misses in a row in Sendiri), the target grows generously.
     */
    fun isHitOnTarget(court: EngklekCourt, targetBox: Int, point: CourtPoint, widerCatch: Boolean): Boolean {
        val b = normalizedBoxBounds(court, targetBox)
        val margin = if (widerCatch) 0.14f else 0.045f
        return point.x in (b[0] - margin)..(b[2] + margin) &&
            point.y in (b[1] - margin)..(b[3] + margin)
    }

    /** Processes a slingshot toss from pull vector `(pullXDp, pullYDp)`. */
    fun toss(
        state: EngklekGameState,
        pullXDp: Float,
        pullYDp: Float,
        maxPullDp: Float = MAX_PULL_DP
    ): TossOutcome {
        if (state.phase != EngklekPhase.TOSS) {
            return TossOutcome.Cancelled(state)
        }
        val dist = hypot(pullXDp, pullYDp)
        if (dist < CANCEL_PULL_DP) {
            return TossOutcome.Cancelled(state)
        }
        val landing = computeLandingFromPull(pullXDp, pullYDp, maxPullDp)
        val player = state.currentPlayer
        val ps = state.playerState(player)
        val target = ps.targetBox

        // In Sendiri: after 2 misses in a row, 3rd toss always lands in the target box!
        val guaranteedHit = state.mode == EngklekMode.SOLO && ps.missesInRow >= 2
        val widerCatch = state.mode == EngklekMode.SOLO && ps.missesInRow >= 2
        val isHit = guaranteedHit || isHitOnTarget(state.court, target, landing, widerCatch)

        return if (isHit) {
            val landedPoint = if (guaranteedHit && !isHitOnTarget(state.court, target, landing, false)) {
                normalizedBoxCenter(state.court, target)
            } else {
                landing
            }
            applyTossHit(state, landedPoint)
        } else {
            applyTossMiss(state, landing)
        }
    }

    /** Second way to throw ("Lempar" button, TalkBack, keyboard): always lands in the target box. */
    fun tossDirectToTarget(state: EngklekGameState): TossOutcome {
        if (state.phase != EngklekPhase.TOSS) {
            return TossOutcome.Cancelled(state)
        }
        return applyTossHit(state, normalizedBoxCenter(state.court, state.targetBox))
    }

    private fun applyTossHit(state: EngklekGameState, landingPoint: CourtPoint): TossOutcome.Hit {
        val player = state.currentPlayer
        val ps = state.playerState(player)
        val target = ps.targetBox
        val firstNow = !state.firstTossLanded

        val updatedPs = ps.copy(gacoBox = target, missesInRow = 0)
        var next = state.withPlayerState(player, updatedPs).copy(
            phase = EngklekPhase.HOP_UP,
            standingStepIndex = STEP_START,
            landedBoxesInCurrentStep = emptySet(),
            goingBack = false,
            gacoPickedUp = false,
            firstTossLanded = true
        )
        // Edge case: if in Berdua the opponent's gaco occupies the ONLY box of step 0 and ours is on it too,
        // both players can share the same box target and skip step 0 cleanly!
        next = advancePhaseAfterStepIfComplete(next)
        return TossOutcome.Hit(next, target, landingPoint, firstNow)
    }

    private fun applyTossMiss(state: EngklekGameState, landingPoint: CourtPoint): TossOutcome.Miss {
        val player = state.currentPlayer
        val ps = state.playerState(player)
        val nextMisses = ps.missesInRow + 1

        if (state.mode == EngklekMode.TWO_PLAYER && nextMisses >= 2) {
            val nextLost = ps.lostTurnsThisRound + 1
            // In Berdua, 2 misses in a row passes the turn unless player already lost 3 turns in this round.
            if (ps.lostTurnsThisRound < MAX_BERDUA_LOST_TURNS) {
                val updatedPs = ps.copy(missesInRow = 0, lostTurnsThisRound = nextLost)
                val swapped = state.withPlayerState(player, updatedPs)
                val passed = switchTurn(swapped)
                return TossOutcome.Miss(passed, landingPoint, turnPassed = true)
            }
            val updatedPs = ps.copy(missesInRow = nextMisses, lostTurnsThisRound = nextLost)
            return TossOutcome.Miss(state.withPlayerState(player, updatedPs), landingPoint, turnPassed = false)
        }

        val updatedPs = ps.copy(missesInRow = nextMisses)
        return TossOutcome.Miss(state.withPlayerState(player, updatedPs), landingPoint, turnPassed = false)
    }

    /**
     * All playable steps (in order) for the current upward hop, skipping any step whose
     * boxes are ALL occupied by gacos (in Berdua, both gacos are skipped!).
     */
    fun requiredBoxesForStep(state: EngklekGameState, stepIndex: Int): List<Int> {
        if (stepIndex !in state.court.steps.indices) return emptyList()
        val gacos = state.placedGacoBoxes()
        return state.court.steps[stepIndex].filter { it !in gacos }
    }

    /** Exact expected step index for the next hop (`0..5`, `STEP_TOP`, or `STEP_START`). */
    fun nextStepIndex(state: EngklekGameState): Int? = when (state.phase) {
        EngklekPhase.HOP_UP -> {
            if (state.standingStepIndex in state.court.steps.indices) {
                val curReq = requiredBoxesForStep(state, state.standingStepIndex)
                if (!state.landedBoxesInCurrentStep.containsAll(curReq)) {
                    return state.standingStepIndex
                }
            }
            var s = state.standingStepIndex + 1
            while (s < state.court.steps.size && requiredBoxesForStep(state, s).isEmpty()) {
                s++
            }
            if (s < state.court.steps.size) s else STEP_TOP
        }
        EngklekPhase.TURN_TOP -> STEP_TOP
        EngklekPhase.HOP_BACK, EngklekPhase.HOP_START -> {
            if (state.standingStepIndex in state.court.steps.indices) {
                val curReq = requiredBoxesForStep(state, state.standingStepIndex)
                if (!state.landedBoxesInCurrentStep.containsAll(curReq)) {
                    return state.standingStepIndex
                }
            }
            var s = state.standingStepIndex - 1
            while (s >= 0 && requiredBoxesForStep(state, s).isEmpty()) {
                s--
            }
            if (s >= 0) s else STEP_START
        }
        else -> null
    }

    /** Exact boxes the child must tap next (empty during TOSS / PICKUP / HOUSE_THROW / FINISHED). */
    fun nextRequiredBoxes(state: EngklekGameState): Set<Int> = when (state.phase) {
        EngklekPhase.TURN_TOP -> setOf(EngklekCourt.BOX_TOP)
        EngklekPhase.HOP_UP, EngklekPhase.HOP_BACK, EngklekPhase.HOP_START -> {
            val nextStep = nextStepIndex(state) ?: return emptySet()
            when (nextStep) {
                STEP_TOP -> setOf(EngklekCourt.BOX_TOP)
                STEP_START -> setOf(EngklekCourt.BOX_START)
                else -> {
                    val req = requiredBoxesForStep(state, nextStep)
                    val remaining = req.filter { it !in state.landedBoxesInCurrentStep }
                    if (remaining.isNotEmpty()) remaining.toSet() else req.toSet()
                }
            }
        }
        else -> emptySet()
    }

    /** Exact logical box sequence for a solo round skipping [gacoBox] (used for testing & TalkBack). */
    fun soloRoundSequence(court: EngklekCourt, gacoBox: Int): List<Int> {
        val out = mutableListOf<Int>()
        for (step in court.steps) {
            for (b in step) {
                if (b != gacoBox) out += b
            }
        }
        out += EngklekCourt.BOX_TOP
        for (step in court.steps.asReversed()) {
            for (b in step) {
                if (b != gacoBox) out += b
            }
        }
        out += EngklekCourt.BOX_START
        return out
    }

    /** True if the active player's gaco is ready to be picked up right now. */
    fun isPickupReady(state: EngklekGameState): Boolean {
        if (state.phase == EngklekPhase.PICKUP) return true
        if (!state.goingBack || state.gacoPickedUp) return false
        val gacoBox = state.playerState().gacoBox ?: return false
        val gacoStep = state.court.stepIndexOf(gacoBox)
        return state.standingStepIndex == gacoStep + 1
    }

    /** Picks up the active player's gaco when glowing on the return trip. */
    fun pickUpGaco(state: EngklekGameState, nowMs: Long): HopOutcome {
        if (!isPickupReady(state)) return HopOutcome.Ignored(state)
        val gacoBox = state.playerState().gacoBox ?: return HopOutcome.Ignored(state)
        val updated = state.copy(
            phase = EngklekPhase.HOP_START,
            gacoPickedUp = true,
            lastLandingMs = nowMs
        )
        return HopOutcome.PickedUp(updated, gacoBox)
    }

    /**
     * Handles a tap on [tappedBox] (`0` = Start, `1..8` = court box, `9` = Gunung top) at [nowMs].
     * If the child taps the glowing gaco's box during [EngklekPhase.PICKUP], it picks up the gaco!
     */
    fun tapBox(state: EngklekGameState, tappedBox: Int, nowMs: Long): HopOutcome {
        if (state.phase == EngklekPhase.TOSS ||
            state.phase == EngklekPhase.HOUSE_THROW ||
            state.phase == EngklekPhase.FINISHED
        ) {
            return HopOutcome.Ignored(state)
        }

        // Debounce: a tap less than 120ms after a landing never counts as a wrong step.
        if (state.lastLandingMs >= 0L && nowMs - state.lastLandingMs < DEBOUNCE_MS) {
            return HopOutcome.Ignored(state)
        }

        // During PICKUP phase, tapping the active gaco's box picks it up!
        if (state.phase == EngklekPhase.PICKUP) {
            val gacoBox = state.playerState().gacoBox
            return if (tappedBox == gacoBox) {
                pickUpGaco(state, nowMs)
            } else {
                HopOutcome.Ignored(state)
            }
        }

        // Grace touches: touching the standing box or already-landed half of the current step never counts as wrong.
        val nextStep = nextStepIndex(state) ?: return HopOutcome.Ignored(state)
        val required = nextRequiredBoxes(state)

        // Check if tapping a valid next box FIRST (so the second half of a double step is never ignored!).
        if (tappedBox in required) {
            return applyValidHop(state, tappedBox, nextStep, nowMs)
        }

        if (tappedBox in state.landedBoxesInCurrentStep) {
            return HopOutcome.Ignored(state)
        }
        if (state.standingStepIndex in state.court.steps.indices &&
            tappedBox in state.court.steps[state.standingStepIndex] &&
            tappedBox !in state.placedGacoBoxes()
        ) {
            return HopOutcome.Ignored(state)
        }
        if (state.standingStepIndex == STEP_TOP && tappedBox == EngklekCourt.BOX_TOP) {
            return HopOutcome.Ignored(state)
        }
        if (state.standingStepIndex == STEP_START && tappedBox == EngklekCourt.BOX_START) {
            return HopOutcome.Ignored(state)
        }

        // Otherwise: wrong step (tapping a gaco box or a box that is not next).
        return applyWrongStep(state)
    }

    /**
     * Convenience for TalkBack/keyboard double-tap on either half of a double step:
     * lands both feet on the step cleanly in one action.
     */
    fun tapDoubleStepTogether(state: EngklekGameState, boxInStep: Int, nowMs: Long): HopOutcome {
        val required = nextRequiredBoxes(state)
        if (boxInStep !in required) return tapBox(state, boxInStep, nowMs)
        if (required.size <= 1) return tapBox(state, boxInStep, nowMs)
        var last = tapBox(state, boxInStep, nowMs)
        if (last !is HopOutcome.Landed || last.isDoubleComplete) return last
        val remaining = nextRequiredBoxes(last.state).firstOrNull() ?: return last
        // Bypass 120ms debounce intentionally because both feet land together as one action.
        return tapBox(last.state, remaining, nowMs + DEBOUNCE_MS)
    }

    private fun applyValidHop(
        state: EngklekGameState,
        tappedBox: Int,
        nextStep: Int,
        nowMs: Long
    ): HopOutcome.Landed {
        val (intervals, irama) = updateIrama(state, nowMs)
        val newLandings = state.totalLandings + 1

        // 1. Turning around at Gunung top
        if (nextStep == STEP_TOP) {
            var next = state.copy(
                phase = EngklekPhase.HOP_BACK,
                standingStepIndex = STEP_TOP,
                landedBoxesInCurrentStep = setOf(EngklekCourt.BOX_TOP),
                goingBack = true,
                nextFootLeft = !state.nextFootLeft,
                lastLandingMs = nowMs,
                recentHopIntervalsMs = intervals,
                iramaActive = irama,
                totalLandings = newLandings
            )
            // If gaco is in the step right below Gunung (step 5), it's ready to pick up immediately!
            if (isPickupReady(next)) {
                next = next.copy(phase = EngklekPhase.PICKUP)
            }
            return HopOutcome.Landed(
                state = next,
                box = EngklekCourt.BOX_TOP,
                isDoubleComplete = true,
                isTopTurn = true,
                isRoundFinished = false,
                roundFlowerEarned = false,
                iramaActive = irama,
                nextReadyForPickup = next.phase == EngklekPhase.PICKUP
            )
        }

        // 2. Returning to Start finishes the round!
        if (nextStep == STEP_START) {
            val player = state.currentPlayer
            val ps = state.playerState(player)
            val flowerEarned = ps.mistakesThisRound == 0
            val nextFlowers = ps.roundFlowers + if (flowerEarned) 1 else 0

            // Check if round 8 is now finished!
            if (ps.targetBox >= EngklekCourt.TOTAL_ROUNDS) {
                val donePs = ps.copy(
                    gacoBox = null,
                    roundFlowers = nextFlowers
                )
                val next = state.withPlayerState(player, donePs).copy(
                    phase = EngklekPhase.HOUSE_THROW,
                    standingStepIndex = STEP_START,
                    landedBoxesInCurrentStep = emptySet(),
                    goingBack = false,
                    gacoPickedUp = false,
                    winner = player,
                    lastLandingMs = nowMs,
                    recentHopIntervalsMs = intervals,
                    iramaActive = irama,
                    totalLandings = newLandings
                )
                return HopOutcome.Landed(
                    state = next,
                    box = EngklekCourt.BOX_START,
                    isDoubleComplete = true,
                    isTopTurn = false,
                    isRoundFinished = true,
                    roundFlowerEarned = flowerEarned,
                    iramaActive = irama,
                    nextReadyForPickup = false
                )
            }

            // Advance to next round (1 -> 2 -> ... -> 8)
            val nextRoundPs = ps.copy(
                targetBox = ps.targetBox + 1,
                gacoBox = null,
                missesInRow = 0,
                lostTurnsThisRound = 0,
                mistakesThisRound = 0,
                tantanganResetsThisRound = 0,
                roundFlowers = nextFlowers
            )
            val next = state.withPlayerState(player, nextRoundPs).copy(
                phase = EngklekPhase.TOSS,
                standingStepIndex = STEP_START,
                landedBoxesInCurrentStep = emptySet(),
                goingBack = false,
                gacoPickedUp = false,
                lastLandingMs = nowMs,
                recentHopIntervalsMs = intervals,
                iramaActive = irama,
                totalLandings = newLandings
            )
            return HopOutcome.Landed(
                state = next,
                box = EngklekCourt.BOX_START,
                isDoubleComplete = true,
                isTopTurn = false,
                isRoundFinished = true,
                roundFlowerEarned = flowerEarned,
                iramaActive = irama,
                nextReadyForPickup = false
            )
        }

        // 3. Landing on a normal court step (single or half of double)
        val required = requiredBoxesForStep(state, nextStep)
        val alreadyOnThisStep = if (nextStep == state.standingStepIndex) {
            state.landedBoxesInCurrentStep
        } else {
            emptySet()
        }
        val landedNow = alreadyOnThisStep + tappedBox
        val isComplete = landedNow.containsAll(required)

        var next = state.copy(
            standingStepIndex = nextStep,
            landedBoxesInCurrentStep = landedNow,
            nextFootLeft = if (required.size == 1) !state.nextFootLeft else state.nextFootLeft,
            lastLandingMs = nowMs,
            recentHopIntervalsMs = if (isComplete) intervals else state.recentHopIntervalsMs,
            iramaActive = if (isComplete) irama else state.iramaActive,
            // Count each completed step as one landing so every court has exactly 104 landings!
            totalLandings = if (isComplete) newLandings else state.totalLandings
        )

        if (isComplete) {
            next = advancePhaseAfterStepIfComplete(next)
            if (isPickupReady(next)) {
                next = next.copy(phase = EngklekPhase.PICKUP)
            }
        }

        return HopOutcome.Landed(
            state = next,
            box = tappedBox,
            isDoubleComplete = isComplete,
            isTopTurn = false,
            isRoundFinished = false,
            roundFlowerEarned = false,
            iramaActive = irama,
            nextReadyForPickup = next.phase == EngklekPhase.PICKUP
        )
    }

    /** Moves phase forward automatically if the next step after [standingStepIndex] is Gunung or Start. */
    private fun advancePhaseAfterStepIfComplete(state: EngklekGameState): EngklekGameState {
        return when (state.phase) {
            EngklekPhase.HOP_UP -> {
                if (nextStepIndex(state) == STEP_TOP) {
                    state.copy(phase = EngklekPhase.TURN_TOP)
                } else {
                    state
                }
            }
            EngklekPhase.HOP_BACK -> {
                if (isPickupReady(state)) state.copy(phase = EngklekPhase.PICKUP) else state
            }
            else -> state
        }
    }

    private fun applyWrongStep(state: EngklekGameState): HopOutcome.WrongStep {
        val player = state.currentPlayer
        val ps = state.playerState(player)
        val bumpedMistakes = ps.copy(mistakesThisRound = ps.mistakesThisRound + 1)

        if (state.mode == EngklekMode.TWO_PLAYER) {
            // In Berdua: 1 wrong step passes the turn (gaco stays where it lies), unless lost 3 turns in this round.
            if (ps.lostTurnsThisRound < MAX_BERDUA_LOST_TURNS) {
                val updated = bumpedMistakes.copy(lostTurnsThisRound = ps.lostTurnsThisRound + 1)
                val passed = switchTurn(state.withPlayerState(player, updated))
                return HopOutcome.WrongStep(passed, sentBackToStart = true, turnPassed = true)
            }
            return HopOutcome.WrongStep(
                state.withPlayerState(player, bumpedMistakes),
                sentBackToStart = false,
                turnPassed = false
            )
        }

        // In Sendiri + Tantangan: wrong step sends sandals back to start of round (max 3 times per round).
        if (state.level == EngklekLevel.TANTANGAN && ps.tantanganResetsThisRound < MAX_TANTANGAN_RESETS) {
            val resetPs = bumpedMistakes.copy(tantanganResetsThisRound = ps.tantanganResetsThisRound + 1)
            val resetState = state.withPlayerState(player, resetPs).copy(
                phase = EngklekPhase.HOP_UP,
                standingStepIndex = STEP_START,
                landedBoxesInCurrentStep = emptySet(),
                goingBack = false,
                gacoPickedUp = false
            )
            return HopOutcome.WrongStep(resetState, sentBackToStart = true, turnPassed = false)
        }

        // Santai (or Tantangan after 3 resets): gentle wobble only, stay where you are.
        return HopOutcome.WrongStep(
            state.withPlayerState(player, bumpedMistakes),
            sentBackToStart = false,
            turnPassed = false
        )
    }

    private fun switchTurn(state: EngklekGameState): EngklekGameState {
        val nextPlayer = state.currentPlayer.opponent()
        val nextPs = state.playerState(nextPlayer)
        val nextPhase = if (nextPs.gacoBox != null) EngklekPhase.HOP_UP else EngklekPhase.TOSS
        return state.copy(
            currentPlayer = nextPlayer,
            phase = nextPhase,
            standingStepIndex = STEP_START,
            landedBoxesInCurrentStep = emptySet(),
            goingBack = false,
            gacoPickedUp = false,
            recentHopIntervalsMs = emptyList(),
            iramaActive = false
        )
    }

    /**
     * Steady pace bonus (Irama): true when the last 4 hops each took within 30% of the one before.
     * Only steadiness counts, never speed!
     */
    private fun updateIrama(state: EngklekGameState, nowMs: Long): Pair<List<Long>, Boolean> {
        if (state.lastLandingMs < 0L || nowMs <= state.lastLandingMs) {
            return state.recentHopIntervalsMs to false
        }
        val delta = nowMs - state.lastLandingMs
        val updated = (state.recentHopIntervalsMs + delta).takeLast(4)
        if (updated.size < 4) return updated to false
        val steady = (1 until updated.size).all { i ->
            val prev = updated[i - 1].coerceAtLeast(1L).toFloat()
            val cur = updated[i].toFloat()
            val ratio = kotlin.math.abs(cur - prev) / prev
            ratio <= 0.30f
        }
        return updated to steady
    }

    /**
     * Completes the backwards house throw after round 8.
     * Always picks an empty box on [state.court] when any exists; if all 8 are full,
     * celebrates on an existing house.
     */
    fun throwHouse(state: EngklekGameState, existingHousesOnCourt: Set<Int>): EngklekGameState {
        if (state.phase != EngklekPhase.HOUSE_THROW) return state
        val allBoxes = (1..EngklekCourt.TOTAL_BOXES).toList()
        val emptyBoxes = allBoxes.filter { it !in existingHousesOnCourt }
        val pool = if (emptyBoxes.isNotEmpty()) emptyBoxes else allBoxes
        val rng = Random(state.rngSeed)
        val chosen = pool[rng.nextInt(pool.size)]
        val nextSeed = state.rngSeed * 6364136223846793005L + 1442695040888963407L
        return state.copy(
            phase = EngklekPhase.FINISHED,
            awardedHouseBox = chosen,
            winner = state.winner ?: state.currentPlayer,
            rngSeed = nextSeed
        )
    }

    /**
     * Prepares a saved state after rotation/app leave: an unfinished toss goes back to start,
     * while round, target, houses, and placed gacos stay safe.
     */
    fun sanitizeForResume(state: EngklekGameState): EngklekGameState = state.copy(
        lastLandingMs = -1L,
        recentHopIntervalsMs = emptyList(),
        iramaActive = false
    )
}
