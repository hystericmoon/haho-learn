package com.example.games.engklek

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.min

/**
 * Zero-recomposition frame-driven animation controller for Engklek:
 * - Pooled chalk dust puffs (max 12)
 * - 90ms sandal drop squash
 * - 300ms wobble on wrong step
 * - 450ms gaco toss arc + bounce
 * - 300ms pickup jump
 * - House pop-up + pooled confetti (max 24)
 */
internal class EngklekMotionController {

    var frameTick by mutableLongStateOf(0L)
        private set

    var needsFrameLoop by mutableStateOf(false)
        private set

    var reducedMotion: Boolean = false

    // Slingshot drag state (read only inside draw phase!)
    var isDraggingToss by mutableStateOf(false)
        private set
    var dragPullXDp: Float = 0f
    var dragPullYDp: Float = 0f
    var dragLandingPreview: CourtPoint? = null

    // Toss flight animation (450ms arc + 1 small bounce)
    var isTossFlying: Boolean = false
        private set
    var tossFromBoxPos: Offset = Offset.Zero
    var tossToPos: Offset = Offset.Zero
    var tossElapsedMs: Float = 0f
    var tossDurationMs: Float = 450f
    var tossWasMiss: Boolean = false
    private var onTossComplete: (() -> Unit)? = null

    // Sandal landing animation (90ms drop + squash)
    var sandalLandTimerMs: Float = 0f
        private set
    var sandalLandBox: Int = -1
        private set

    // Wrong step wobble (300ms)
    var wobbleTimerMs: Float = 0f
        private set

    // Gaco pickup jump (300ms)
    var pickupJumpTimerMs: Float = 0f
        private set
    var pickupJumpFrom: Offset = Offset.Zero
    var pickupJumpTo: Offset = Offset.Zero

    // Box press-down spring (2dp on landing)
    var pressedBox: Int = -1
        private set
    var pressedBoxTimerMs: Float = 0f
        private set

    // First-time fingertip hint dot
    var hintVisible: Boolean = false
        private set
    var hintTargetBox: Int = -1
        private set
    var hintElapsedMs: Float = 0f
        private set

    // Pooled chalk dust puffs (max 12, zero per-frame allocations)
    data class DustPuff(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var ageMs: Float = 0f,
        var durationMs: Float = 380f,
        var maxRadius: Float = 26f
    )
    val dustPool = Array(12) { DustPuff() }

    fun notifyArtLoaded() {
        frameTick++
    }

    fun startDragToss() {
        isDraggingToss = true
        dragPullXDp = 0f
        dragPullYDp = 0f
        dragLandingPreview = null
        frameTick++
    }

    fun updateDragToss(pullXDp: Float, pullYDp: Float, preview: CourtPoint?) {
        dragPullXDp = pullXDp
        dragPullYDp = pullYDp
        dragLandingPreview = preview
        frameTick++
    }

    fun clearDragToss() {
        isDraggingToss = false
        dragPullXDp = 0f
        dragPullYDp = 0f
        dragLandingPreview = null
        frameTick++
    }

    fun startTossFlight(from: Offset, to: Offset, wasMiss: Boolean, onDone: () -> Unit) {
        clearDragToss()
        isTossFlying = true
        tossFromBoxPos = from
        tossToPos = to
        tossElapsedMs = 0f
        tossDurationMs = if (reducedMotion) 180f else 450f
        tossWasMiss = wasMiss
        onTossComplete = onDone
        updateLoopFlag()
        frameTick++
    }

    fun triggerLanding(box: Int, center: Offset, density: Float) {
        sandalLandBox = box
        sandalLandTimerMs = if (reducedMotion) 70f else 90f
        pressedBox = box
        pressedBoxTimerMs = if (reducedMotion) 80f else 180f
        if (!reducedMotion) spawnDust(center, 28f * density)
        updateLoopFlag()
        frameTick++
    }

    fun triggerWobble() {
        wobbleTimerMs = if (reducedMotion) 120f else 300f
        updateLoopFlag()
        frameTick++
    }

    fun triggerPickupJump(from: Offset, to: Offset) {
        pickupJumpFrom = from
        pickupJumpTo = to
        pickupJumpTimerMs = if (reducedMotion) 150f else 300f
        updateLoopFlag()
        frameTick++
    }

    fun showHintOnBox(box: Int) {
        if (reducedMotion) return
        hintTargetBox = box
        hintElapsedMs = 0f
        hintVisible = true
        updateLoopFlag()
        frameTick++
    }

    fun clearHint() {
        if (hintVisible || hintTargetBox != -1) {
            hintVisible = false
            hintTargetBox = -1
            updateLoopFlag()
            frameTick++
        }
    }

    private fun spawnDust(center: Offset, maxRadius: Float) {
        val slot = dustPool.firstOrNull { !it.active } ?: dustPool[0]
        slot.active = true
        slot.x = center.x
        slot.y = center.y
        slot.ageMs = 0f
        slot.durationMs = 360f
        slot.maxRadius = maxRadius
    }

    fun resetTransient() {
        isDraggingToss = false
        isTossFlying = false
        onTossComplete = null
        sandalLandTimerMs = 0f
        wobbleTimerMs = 0f
        pickupJumpTimerMs = 0f
        pressedBoxTimerMs = 0f
        hintVisible = false
        dustPool.forEach { it.active = false }
        updateLoopFlag()
    }

    fun advanceFrame(dtMsRaw: Float) {
        val dt = dtMsRaw.coerceIn(0f, 64f)

        if (isTossFlying) {
            tossElapsedMs += dt
            if (tossElapsedMs >= tossDurationMs) {
                isTossFlying = false
                val cb = onTossComplete
                onTossComplete = null
                if (!reducedMotion) spawnDust(tossToPos, 24f)
                cb?.invoke()
            }
        }

        if (sandalLandTimerMs > 0f) {
            sandalLandTimerMs = (sandalLandTimerMs - dt).coerceAtLeast(0f)
        }
        if (wobbleTimerMs > 0f) {
            wobbleTimerMs = (wobbleTimerMs - dt).coerceAtLeast(0f)
        }
        if (pickupJumpTimerMs > 0f) {
            pickupJumpTimerMs = (pickupJumpTimerMs - dt).coerceAtLeast(0f)
        }
        if (pressedBoxTimerMs > 0f) {
            pressedBoxTimerMs = (pressedBoxTimerMs - dt).coerceAtLeast(0f)
            if (pressedBoxTimerMs == 0f) pressedBox = -1
        }
        if (hintVisible) {
            hintElapsedMs += dt
            if (hintElapsedMs >= 1100f) {
                hintVisible = false
            }
        }
        for (p in dustPool) {
            if (p.active) {
                p.ageMs += dt
                if (p.ageMs >= p.durationMs) p.active = false
            }
        }

        updateLoopFlag()
        frameTick++
    }

    private fun updateLoopFlag() {
        needsFrameLoop = isTossFlying ||
            sandalLandTimerMs > 0f ||
            wobbleTimerMs > 0f ||
            pickupJumpTimerMs > 0f ||
            pressedBoxTimerMs > 0f ||
            hintVisible ||
            dustPool.any { it.active }
    }

    companion object {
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
