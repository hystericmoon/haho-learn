package com.example.games.congklak

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Zero-recomposition frame-driven animation controller for Congklak moves.
 *
 * All per-frame visual state is read inside the Canvas draw phase via [frameTick] so
 * moving seeds never trigger Jetpack Compose recomposition. The frame loop runs ONLY
 * while an animation, hint, or glow is active, and stops completely while idle.
 */
internal class CongklakMotionController {

    /** Monotonic draw trigger read ONLY inside Canvas draw scopes. */
    var frameTick by mutableLongStateOf(0L)
        private set

    /** True while a move is playing out (gates Compose frame loop and touch input). */
    var isAnimatingMove by mutableStateOf(false)
        private set

    /** True while any transient visual effect (move, store glow, hint dot) needs frames. */
    var needsFrameLoop by mutableStateOf(false)
        private set

    var reducedMotion: Boolean = false

    /** Press-and-hold anywhere while seeds move -> 3x speed; release -> 1x. */
    var fastForwardActive: Boolean = false

    // Active move playback state (replays verified CongklakStep list from CongklakEngine)
    private var activeMove: CongklakMoveResult? = null
    private var stepIndex: Int = 0
    private var phase: StepPhase = StepPhase.IDLE
    private var phaseElapsedMs: Float = 0f
    private var phaseDurationMs: Float = 1f
    private var dropsPlayedThisMove: Int = 0
    private var onMoveCompleted: ((CongklakMoveResult) -> Unit)? = null
    private var onSoundCallback: ((CongklakSound) -> Unit)? = null

    /** Rate-limit DROP ("tok") sound to at most 10/second (min 100ms spacing). */
    private var lastDropSoundMs: Long = 0L

    // Live visual snapshot during a move
    var displayedPits: List<Int>? = null
        private set
    var seedsInHand: Int = 0
        private set
    var handAnchorPit: Int = -1
        private set
    var handTargetPit: Int = -1
        private set
    var handProgress: Float = 0f
        private set
    var scoopLiftProgress: Float = 0f
        private set
    var scoopPit: Int = -1
        private set

    // Single dropping seed arc
    var droppingFromPit: Int = -1
        private set
    var droppingToPit: Int = -1
        private set
    var dropArcProgress: Float = 0f
        private set

    // Landing squash & relay bounce
    var landingSquashPit: Int = -1
        private set
    var landingSquashTimerMs: Float = 0f
        private set
    var relayBouncePit: Int = -1
        private set
    var relayBounceProgress: Float = 0f
        private set

    // Tembak dual-hole highlight & flying capture seeds (capped at 24)
    var captureHighlightA: Int = -1
        private set
    var captureHighlightB: Int = -1
        private set
    var captureHighlightAlpha: Float = 0f
        private set

    data class FlyingSeed(
        val fromPit: Int,
        val toPit: Int,
        val delayMs: Float,
        val durationMs: Float,
        val seedSlot: Int
    )

    var flyingSeeds: List<FlyingSeed> = emptyList()
        private set
    var flyingElapsedMs: Float = 0f
        private set

    // Extra turn store soft glow
    var storeGlowPit: Int = -1
        private set
    var storeGlowTimerMs: Float = 0f
        private set

    // Haho pre-move highlight (shown briefly during 600ms pause so child sees which hole Haho chose)
    var previewChosenPit: Int = -1
        private set

    // First-game soft white fingertip dot hint (repeats only after 6 idle seconds, vanishes on touch)
    var hintHoleIndex: Int = -1
        private set
    private var hintElapsedMs: Float = 0f
    var hintTapProgress: Float = 0f
        private set
    var hintVisible: Boolean = false
        private set

    private enum class StepPhase {
        IDLE,
        RELAY_PAUSE,
        SCOOP_LIFT,
        DROP_FLIGHT,
        CAPTURE_HIGHLIGHT,
        CAPTURE_FLIGHT,
        END_SWEEP_FLIGHT
    }

    private var hintResting: Boolean = false

    fun startHint(holeIndex: Int) {
        if (reducedMotion || isAnimatingMove) return
        hintHoleIndex = holeIndex
        hintElapsedMs = 0f
        hintResting = false
        hintVisible = true
        hintTapProgress = 0f
        updateLoopFlag()
        frameTick++
    }

    fun pulseHintAgain() {
        if (reducedMotion || isAnimatingMove || hintHoleIndex < 0) return
        hintElapsedMs = 0f
        hintResting = false
        hintVisible = true
        hintTapProgress = 0f
        updateLoopFlag()
        frameTick++
    }

    fun stopHint() {
        if (hintHoleIndex != -1 || hintVisible || hintResting) {
            hintHoleIndex = -1
            hintResting = false
            hintVisible = false
            hintTapProgress = 0f
            updateLoopFlag()
            frameTick++
        }
    }

    fun notifyArtLoaded() {
        frameTick++
    }

    fun setPreviewChosenPit(pitIndex: Int) {
        if (previewChosenPit != pitIndex) {
            previewChosenPit = pitIndex
            frameTick++
        }
    }

    fun triggerStoreGlow(storePitIndex: Int) {
        storeGlowPit = storePitIndex
        storeGlowTimerMs = if (reducedMotion) 250f else 620f
        updateLoopFlag()
        frameTick++
    }

    /**
     * Begins playing a pre-computed [CongklakMoveResult].
     * [initialPits] are the board counts immediately before this move.
     */
    fun startMove(
        initialPits: List<Int>,
        move: CongklakMoveResult,
        onSound: (CongklakSound) -> Unit,
        onFinished: (CongklakMoveResult) -> Unit
    ) {
        stopHint()
        previewChosenPit = -1
        activeMove = move
        stepIndex = 0
        dropsPlayedThisMove = 0
        displayedPits = initialPits
        seedsInHand = 0
        handAnchorPit = move.chosenHole
        handTargetPit = move.chosenHole
        handProgress = 0f
        scoopPit = -1
        droppingFromPit = -1
        droppingToPit = -1
        captureHighlightA = -1
        captureHighlightB = -1
        captureHighlightAlpha = 0f
        flyingSeeds = emptyList()
        flyingElapsedMs = 0f
        relayBouncePit = -1
        landingSquashPit = -1
        landingSquashTimerMs = 0f
        onMoveCompleted = onFinished
        onSoundCallback = onSound
        isAnimatingMove = true

        beginCurrentStep(nowMs = System.nanoTime() / 1_000_000L)
        updateLoopFlag()
        frameTick++
    }

    /** Immediately snaps any active animation to rest (used on exit/dispose). */
    fun resetTransient() {
        activeMove = null
        phase = StepPhase.IDLE
        isAnimatingMove = false
        fastForwardActive = false
        displayedPits = null
        seedsInHand = 0
        scoopPit = -1
        droppingFromPit = -1
        droppingToPit = -1
        captureHighlightA = -1
        captureHighlightB = -1
        captureHighlightAlpha = 0f
        flyingSeeds = emptyList()
        relayBouncePit = -1
        landingSquashPit = -1
        landingSquashTimerMs = 0f
        storeGlowPit = -1
        storeGlowTimerMs = 0f
        previewChosenPit = -1
        stopHint()
        onMoveCompleted = null
        onSoundCallback = null
        updateLoopFlag()
    }

    /** Advances animation clock by [dtMs] (clamped to avoid jumps after frame pauses). */
    fun advanceFrame(dtMsRaw: Float, nowMs: Long) {
        val dtMs = dtMsRaw.coerceIn(0f, 64f)
        val speed = if (fastForwardActive && isAnimatingMove) 3f else 1f

        // 1. Update landing squash decay
        if (landingSquashTimerMs > 0f) {
            landingSquashTimerMs = (landingSquashTimerMs - dtMs * speed).coerceAtLeast(0f)
            if (landingSquashTimerMs == 0f) landingSquashPit = -1
        }

        // 2. Update extra-turn store glow decay
        if (storeGlowTimerMs > 0f) {
            storeGlowTimerMs = (storeGlowTimerMs - dtMs).coerceAtLeast(0f)
            if (storeGlowTimerMs == 0f) storeGlowPit = -1
        }

        // 3. Update first-game fingertip hint (1.1s tap pulse, then stop loop during 6.0s idle wait)
        if (hintHoleIndex >= 0 && !hintResting && !isAnimatingMove && !reducedMotion) {
            hintElapsedMs += dtMs
            if (hintElapsedMs < 1100f) {
                hintVisible = true
                hintTapProgress = hintElapsedMs / 1100f
            } else {
                hintVisible = false
                hintTapProgress = 0f
                hintResting = true
            }
        }

        // 4. Advance active move steps
        val move = activeMove
        if (move != null && isAnimatingMove) {
            var remainingDt = dtMs * speed
            var safety = 0
            while (remainingDt > 0f && activeMove != null && safety < 16) {
                safety++
                val stepLeft = phaseDurationMs - phaseElapsedMs
                if (remainingDt >= stepLeft) {
                    remainingDt -= stepLeft
                    phaseElapsedMs = phaseDurationMs
                    completeCurrentPhase(nowMs)
                } else {
                    phaseElapsedMs += remainingDt
                    remainingDt = 0f
                    updatePhaseInterpolations()
                }
            }
        }

        updateLoopFlag()
        frameTick++
    }

    private fun beginCurrentStep(nowMs: Long) {
        val move = activeMove ?: return
        if (stepIndex >= move.steps.size) {
            finishMove()
            return
        }
        val step = move.steps[stepIndex]
        phaseElapsedMs = 0f

        when (step) {
            is CongklakStep.Scoop -> {
                droppingFromPit = -1
                droppingToPit = -1
                if (step.isRelay && !reducedMotion) {
                    // 250ms pause + hole bounce so the child sees why sowing continues!
                    phase = StepPhase.RELAY_PAUSE
                    phaseDurationMs = 250f
                    relayBouncePit = step.pitIndex
                    relayBounceProgress = 0f
                    handAnchorPit = step.pitIndex
                    handTargetPit = step.pitIndex
                } else if (step.isRelay && reducedMotion) {
                    phase = StepPhase.RELAY_PAUSE
                    phaseDurationMs = 140f
                    relayBouncePit = step.pitIndex
                    relayBounceProgress = 0.5f
                } else {
                    enterScoopLift(step)
                }
            }

            is CongklakStep.Drop -> {
                scoopPit = -1
                relayBouncePit = -1
                phase = StepPhase.DROP_FLIGHT
                phaseDurationMs = computeDropDurationMs(dropsPlayedThisMove, reducedMotion)
                droppingFromPit = step.fromPitIndex
                droppingToPit = step.toPitIndex
                handAnchorPit = step.fromPitIndex
                handTargetPit = step.toPitIndex
                dropArcProgress = 0f
                handProgress = 0f
            }

            is CongklakStep.Capture -> {
                scoopPit = -1
                droppingFromPit = -1
                droppingToPit = -1
                seedsInHand = 0
                phase = StepPhase.CAPTURE_HIGHLIGHT
                // Light up both holes for 400ms first!
                phaseDurationMs = if (reducedMotion) 220f else 400f
                captureHighlightA = step.landingPitIndex
                captureHighlightB = step.oppositePitIndex
                captureHighlightAlpha = 1f
                onSoundCallback?.invoke(CongklakSound.CAPTURE)
            }

            is CongklakStep.EndSweep -> {
                scoopPit = -1
                droppingFromPit = -1
                droppingToPit = -1
                seedsInHand = 0
                if (reducedMotion) {
                    displayedPits = step.pitsAfter
                    phase = StepPhase.END_SWEEP_FLIGHT
                    phaseDurationMs = 180f
                    flyingSeeds = emptyList()
                } else {
                    // Clear swept holes immediately as seeds lift off toward store
                    val cleared = (displayedPits ?: step.pitsAfter).toMutableList()
                    val flights = mutableListOf<FlyingSeed>()
                    var countAdded = 0
                    for ((pitIdx, cnt) in step.sweptFromPits) {
                        cleared[pitIdx] = 0
                        val take = min(cnt, 24 - countAdded)
                        for (s in 0 until take) {
                            flights += FlyingSeed(
                                fromPit = pitIdx,
                                toPit = step.storeIndex,
                                delayMs = countAdded * 22f,
                                durationMs = 260f,
                                seedSlot = s
                            )
                            countAdded++
                        }
                    }
                    displayedPits = cleared
                    flyingSeeds = flights
                    flyingElapsedMs = 0f
                    val totalDur = if (flights.isEmpty()) 120f else {
                        (flights.last().delayMs + flights.last().durationMs).coerceAtMost(620f)
                    }
                    phase = StepPhase.END_SWEEP_FLIGHT
                    phaseDurationMs = totalDur
                }
            }
        }
    }

    private fun enterScoopLift(step: CongklakStep.Scoop) {
        relayBouncePit = -1
        phase = StepPhase.SCOOP_LIFT
        phaseDurationMs = if (reducedMotion) 110f else 160f
        phaseElapsedMs = 0f
        scoopPit = step.pitIndex
        scoopLiftProgress = 0f
        handAnchorPit = step.pitIndex
        handTargetPit = step.pitIndex
        displayedPits = step.pitsAfter
        seedsInHand = step.seedsInHand
        onSoundCallback?.invoke(CongklakSound.SCOOP)
    }

    private fun completeCurrentPhase(nowMs: Long) {
        val move = activeMove ?: return
        val step = move.steps.getOrNull(stepIndex) ?: run {
            finishMove()
            return
        }

        when (phase) {
            StepPhase.RELAY_PAUSE -> {
                enterScoopLift(step as CongklakStep.Scoop)
            }

            StepPhase.SCOOP_LIFT -> {
                scoopPit = -1
                scoopLiftProgress = 1f
                stepIndex++
                beginCurrentStep(nowMs)
            }

            StepPhase.DROP_FLIGHT -> {
                val drop = step as CongklakStep.Drop
                displayedPits = drop.pitsAfter
                seedsInHand = drop.seedsInHand
                handAnchorPit = drop.toPitIndex
                handTargetPit = drop.toPitIndex
                droppingFromPit = -1
                droppingToPit = -1
                dropsPlayedThisMove++

                // Tiny landing squash
                if (!reducedMotion) {
                    landingSquashPit = drop.toPitIndex
                    landingSquashTimerMs = 110f
                }

                // Sound: STORE for store landing, DROP ("tok") rate-limited to <= 10/sec
                if (drop.isStore) {
                    onSoundCallback?.invoke(CongklakSound.STORE)
                } else if (nowMs - lastDropSoundMs >= 100L) {
                    lastDropSoundMs = nowMs
                    onSoundCallback?.invoke(CongklakSound.DROP)
                }

                stepIndex++
                beginCurrentStep(nowMs)
            }

            StepPhase.CAPTURE_HIGHLIGHT -> {
                val cap = step as CongklakStep.Capture
                if (reducedMotion) {
                    captureHighlightA = -1
                    captureHighlightB = -1
                    captureHighlightAlpha = 0f
                    displayedPits = cap.pitsAfter
                    onSoundCallback?.invoke(CongklakSound.STORE)
                    stepIndex++
                    beginCurrentStep(nowMs)
                } else {
                    // Launch up to 24 flying seeds 30ms apart, total under 700ms!
                    val pre = (displayedPits ?: cap.pitsAfter).toMutableList()
                    val oppCount = pre[cap.oppositePitIndex]
                    pre[cap.landingPitIndex] = 0
                    pre[cap.oppositePitIndex] = 0
                    displayedPits = pre

                    val totalToFly = min(cap.capturedCount, 24)
                    val spacingMs = if (totalToFly <= 1) 0f else min(30f, 360f / (totalToFly - 1))
                    val singleFlightMs = (680f - spacingMs * (totalToFly - 1).coerceAtLeast(0))
                        .coerceIn(220f, 360f)

                    val flights = ArrayList<FlyingSeed>(totalToFly)
                    // First seed flies from landing pit, rest fly from opposite pit
                    flights.add(
                        FlyingSeed(
                            fromPit = cap.landingPitIndex,
                            toPit = cap.storeIndex,
                            delayMs = 0f,
                            durationMs = singleFlightMs,
                            seedSlot = 0
                        )
                    )
                    val oppFly = min(oppCount, totalToFly - 1)
                    for (i in 0 until oppFly) {
                        flights.add(
                            FlyingSeed(
                                fromPit = cap.oppositePitIndex,
                                toPit = cap.storeIndex,
                                delayMs = (i + 1) * spacingMs,
                                durationMs = singleFlightMs,
                                seedSlot = i
                            )
                        )
                    }
                    flyingSeeds = flights
                    flyingElapsedMs = 0f
                    phase = StepPhase.CAPTURE_FLIGHT
                    phaseElapsedMs = 0f
                    phaseDurationMs = (flights.last().delayMs + flights.last().durationMs).coerceAtMost(690f)
                }
            }

            StepPhase.CAPTURE_FLIGHT -> {
                val cap = step as CongklakStep.Capture
                captureHighlightA = -1
                captureHighlightB = -1
                captureHighlightAlpha = 0f
                flyingSeeds = emptyList()
                displayedPits = cap.pitsAfter
                onSoundCallback?.invoke(CongklakSound.STORE)
                triggerStoreGlow(cap.storeIndex)
                stepIndex++
                beginCurrentStep(nowMs)
            }

            StepPhase.END_SWEEP_FLIGHT -> {
                val sweep = step as CongklakStep.EndSweep
                flyingSeeds = emptyList()
                displayedPits = sweep.pitsAfter
                onSoundCallback?.invoke(CongklakSound.STORE)
                stepIndex++
                beginCurrentStep(nowMs)
            }

            StepPhase.IDLE -> Unit
        }
    }

    private fun updatePhaseInterpolations() {
        val t = (phaseElapsedMs / phaseDurationMs.coerceAtLeast(1f)).coerceIn(0f, 1f)
        when (phase) {
            StepPhase.RELAY_PAUSE -> {
                relayBounceProgress = t
            }
            StepPhase.SCOOP_LIFT -> {
                scoopLiftProgress = t
            }
            StepPhase.DROP_FLIGHT -> {
                dropArcProgress = t
                handProgress = t
            }
            StepPhase.CAPTURE_HIGHLIGHT -> {
                captureHighlightAlpha = 0.72f + 0.28f * sin(t * PI.toFloat())
            }
            StepPhase.CAPTURE_FLIGHT, StepPhase.END_SWEEP_FLIGHT -> {
                flyingElapsedMs = phaseElapsedMs
                if (phase == StepPhase.CAPTURE_FLIGHT) {
                    captureHighlightAlpha = (1f - t).coerceIn(0f, 1f) * 0.6f
                }
            }
            StepPhase.IDLE -> Unit
        }
    }

    private fun finishMove() {
        val completed = activeMove
        val cb = onMoveCompleted
        activeMove = null
        phase = StepPhase.IDLE
        isAnimatingMove = false
        fastForwardActive = false
        seedsInHand = 0
        scoopPit = -1
        droppingFromPit = -1
        droppingToPit = -1
        relayBouncePit = -1
        captureHighlightA = -1
        captureHighlightB = -1
        captureHighlightAlpha = 0f
        flyingSeeds = emptyList()
        displayedPits = completed?.finalState?.pits
        onMoveCompleted = null
        onSoundCallback = null

        if (completed != null) {
            if (completed.extraTurn) {
                triggerStoreGlow(completed.finalState.boardSize.storeIndexOf(completed.actor))
            }
            cb?.invoke(completed)
        }
        updateLoopFlag()
    }

    private fun updateLoopFlag() {
        needsFrameLoop = isAnimatingMove ||
            landingSquashTimerMs > 0f ||
            storeGlowTimerMs > 0f ||
            (hintHoleIndex >= 0 && !hintResting && !reducedMotion)
    }

    companion object {
        /**
         * Speed curve from spec:
         * - Start at 170ms a seed.
         * - After 12 seeds in the same turn, speed up smoothly to 80ms a seed.
         * - After 60 seeds, speed up smoothly to 45ms a seed.
         */
        fun computeDropDurationMs(dropsSoFar: Int, reducedMotion: Boolean): Float {
            if (reducedMotion) {
                return when {
                    dropsSoFar >= 60 -> 40f
                    dropsSoFar >= 12 -> 65f
                    else -> 105f
                }
            }
            return when {
                dropsSoFar < 12 -> 170f
                dropsSoFar < 24 -> {
                    val f = (dropsSoFar - 12) / 12f
                    170f + (80f - 170f) * f
                }
                dropsSoFar < 60 -> 80f
                dropsSoFar < 75 -> {
                    val f = (dropsSoFar - 60) / 15f
                    80f + (45f - 80f) * f
                }
                else -> 45f
            }
        }

        /** Quadratic Bezier arc helper for smooth parabolic seed flights. */
        fun arcPoint(from: Offset, to: Offset, liftPx: Float, t: Float): Offset {
            val u = 1f - t
            val midX = (from.x + to.x) * 0.5f
            val midY = min(from.y, to.y) - liftPx
            return Offset(
                x = u * u * from.x + 2f * u * t * midX + t * t * to.x,
                y = u * u * from.y + 2f * u * t * midY + t * t * to.y
            )
        }
    }
}
