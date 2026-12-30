package com.example.games.kelereng

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal class KlrDustPuff(
    var active: Boolean = false,
    var wx: Float = 0f,
    var wy: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 0.42f,
    var radiusScale: Float = 1f,
    var colorIndex: Int = 0
)

internal class KlrConfetti(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 1.65f,
    var colorIndex: Int = 0,
    var size: Float = 10f
)

/**
 * Non-Snapshot animation & slingshot state read strictly inside Canvas draw block
 * for zero-recomposition playback on 1–2 GB RAM Android 7 tablets.
 */
internal class KelerengMotionController {
    var reducedMotion: Boolean = false

    // Active shot playback
    var playingShot: Boolean = false
    var frames: List<KelerengFrame> = emptyList()
    var frameCursor: Float = 0f
    var lastSoundedIndex: Int = -1
    var pendingOwner: KelerengPlayer = KelerengPlayer.PEMAIN_1
    var onShotVisualComplete: (() -> Unit)? = null
    var onFrameSound: ((KelerengSound) -> Unit)? = null

    // Slingshot drag state (single pointer only)
    var dragging: Boolean = false
    var dragPointerId: PointerId? = null
    var dragWorldDirX: Float = 0f
    var dragWorldDirY: Float = -1f
    var dragPower: Float = 0f

    // Idle fingertip pull hint for the first game only
    var showHintPulse: Boolean = false
    var hintElapsed: Float = 0f

    // Object pools (zero per-frame allocations)
    val dustPool = Array(14) { KlrDustPuff() }
    val confettiPool = Array(24) { KlrConfetti() }
    private var nextDust = 0

    // Frame clock trigger read strictly inside Canvas draw block.
    val frameTick = mutableLongStateOf(0L)
    val animEpoch = mutableIntStateOf(0)

    fun wakeLoop() {
        frameTick.longValue++
        animEpoch.intValue++
    }

    fun requestHint(show: Boolean) {
        if (show && !reducedMotion) {
            if (!showHintPulse) {
                showHintPulse = true
                hintElapsed = 0f
                wakeLoop()
            }
        } else if (showHintPulse) {
            showHintPulse = false
            frameTick.longValue++
        }
    }

    fun startShotPlayback(
        shotFrames: List<KelerengFrame>,
        shooterOwner: KelerengPlayer,
        soundCallback: (KelerengSound) -> Unit,
        onComplete: () -> Unit
    ) {
        if (shotFrames.isEmpty() || reducedMotion) {
            playingShot = false
            frames = emptyList()
            onShotVisualComplete = null
            onComplete()
            frameTick.longValue++
            return
        }
        frames = shotFrames
        frameCursor = 0f
        lastSoundedIndex = -1
        pendingOwner = shooterOwner
        playingShot = true
        showHintPulse = false
        onFrameSound = soundCallback
        onShotVisualComplete = onComplete
        wakeLoop()
    }

    fun clearDrag() {
        dragging = false
        dragPointerId = null
        dragPower = 0f
        frameTick.longValue++
    }

    fun spawnBurst(wx: Float, wy: Float, gold: Boolean) {
        if (reducedMotion) return
        val p = dustPool[nextDust]
        nextDust = (nextDust + 1) % dustPool.size
        p.active = true
        p.wx = wx
        p.wy = wy
        p.age = 0f
        p.maxAge = if (gold) 0.56f else 0.34f
        p.radiusScale = if (gold) 2.2f else 1.2f
        p.colorIndex = if (gold) 1 else 0
        wakeLoop()
    }

    fun spawnConfetti(width: Float, height: Float) {
        if (reducedMotion) return
        for (i in confettiPool.indices) {
            val c = confettiPool[i]
            c.active = true
            c.x = width * (0.18f + (i % 8) * 0.09f)
            c.y = height * 0.16f + (i / 8) * 18f
            val angle = -1.2f + (i % 7) * 0.4f
            c.vx = cos(angle) * (65f + (i % 5) * 28f)
            c.vy = -120f - (i % 4) * 32f
            c.age = 0f
            c.maxAge = 1.6f + (i % 3) * 0.25f
            c.colorIndex = i % KelerengPalette.ConfettiColors.size
            c.size = 8f + (i % 3) * 3f
        }
        wakeLoop()
    }

    fun hasActiveVisuals(): Boolean {
        if (playingShot || dragging) return true
        if (showHintPulse && !reducedMotion) return true
        for (p in dustPool) if (p.active) return true
        for (c in confettiPool) if (c.active) return true
        return false
    }

    fun step(dt: Float) {
        val safeDt = dt.coerceIn(0f, 0.05f)
        if (playingShot) {
            // Engine emits frames at 30 Hz (FRAME_STRIDE = 2 over 60 Hz steps).
            frameCursor += safeDt * 30f
            val idx = frameCursor.toInt().coerceAtMost((frames.size - 1).coerceAtLeast(0))
            while (lastSoundedIndex < idx) {
                lastSoundedIndex++
                val f = frames[lastSoundedIndex]
                if (f.newlyKnockedOut.isNotEmpty()) {
                    onFrameSound?.invoke(KelerengSound.KNOCK_OUT)
                    for (id in f.newlyKnockedOut) {
                        val m = f.marbles.firstOrNull { it.id == id }
                        if (m != null) spawnBurst(m.x, m.y, gold = true)
                    }
                } else if (f.hadMarbleClack) {
                    onFrameSound?.invoke(KelerengSound.CLACK)
                    val s = f.marbles.firstOrNull { it.isShooter }
                    if (s != null) spawnBurst(s.x, s.y, gold = false)
                } else if (f.hadWallBounce) {
                    onFrameSound?.invoke(KelerengSound.WALL)
                }
            }
            if (frameCursor >= (frames.size - 1).coerceAtLeast(0)) {
                playingShot = false
                frames = emptyList()
                val cb = onShotVisualComplete
                onShotVisualComplete = null
                cb?.invoke()
            }
        }
        if (showHintPulse && !reducedMotion) {
            hintElapsed = (hintElapsed + safeDt) % 5.2f
        }
        for (p in dustPool) {
            if (p.active) {
                p.age += safeDt
                if (p.age >= p.maxAge) p.active = false
            }
        }
        for (c in confettiPool) {
            if (c.active) {
                c.age += safeDt
                c.vy += 290f * safeDt
                c.x += c.vx * safeDt
                c.y += c.vy * safeDt
                if (c.age >= c.maxAge) c.active = false
            }
        }
    }
}

@Composable
internal fun KelerengBoardCanvas(
    state: KelerengState,
    marbleSet: KelerengMarbleSet,
    artCache: KelerengArtCache,
    controller: KelerengMotionController,
    interactive: Boolean,
    isLandscape: Boolean,
    aimAngleDeg: Float,
    aimPower: Float,
    showAimPreview: Boolean,
    onAdjustAimDeg: (Float) -> Unit,
    onAdjustPower: (Float) -> Unit,
    onShoot: (KelerengShot) -> Unit,
    onTooShortPull: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    // Single frame loop driven strictly by animEpoch (never keyed on frameTick!).
    LaunchedEffect(controller.animEpoch.intValue, controller.reducedMotion) {
        if (!controller.hasActiveVisuals()) return@LaunchedEffect
        var lastNanos = 0L
        while (controller.hasActiveVisuals()) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                controller.step(dt)
                controller.frameTick.longValue = now
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val geom = remember(isLandscape, wPx.roundToInt(), hPx.roundToInt()) {
            KelerengCourtGeometry(isLandscape, wPx, hPx)
        }
        val courtBmp = remember(geom) { artCache.bakedCourtBitmap(geom) }

        // Every marble is opened for the shooter's size, the largest there is.
        val marblePx = (geom.worldRadiusToPx(KelerengEngine.SHOOTER_RADIUS) * 2.16f).roundToInt()
        val p1Bmp = remember(marbleSet, marblePx) { artCache.marbleBitmap(marbleSet.p1Shooter, marblePx) }
        val p2Bmp = remember(marbleSet, marblePx) { artCache.marbleBitmap(marbleSet.p2Shooter, marblePx) }
        val targetBmps = remember(marbleSet, marblePx) { marbleSet.targets.map { artCache.marbleBitmap(it, marblePx) } }

        val shooterScreenPos = geom.worldToScreen(state.shooter.x, state.shooter.y)
        val grabRadius = (geom.worldRadiusToPx(KelerengEngine.SHOOTER_RADIUS) * 3.0f).coerceAtLeast(with(density) { 54.dp.toPx() })
        val maxPullPx = (geom.scale * 0.34f).coerceIn(70f, 175f)

        val pointerModifier = if (interactive) {
            Modifier.pointerInput(geom, state, interactive) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val sPos = geom.worldToScreen(state.shooter.x, state.shooter.y)
                    val distToShooter = (down.position - sPos).getDistance()
                    // Allow grabbing near the shooter OR anywhere in the shooter's launch end zone.
                    val inLaunchZone = if (isLandscape) {
                        down.position.x <= sPos.x + geom.scale * 0.25f
                    } else {
                        down.position.y >= sPos.y - geom.scale * 0.25f
                    }
                    if (distToShooter > grabRadius && !inLaunchZone) return@awaitEachGesture

                    val pointerId = down.id
                    val anchor = if (distToShooter <= grabRadius) sPos else down.position
                    controller.dragPointerId = pointerId
                    controller.dragging = true
                    controller.showHintPulse = false
                    controller.dragPower = 0f
                    controller.frameTick.longValue++

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                val power = controller.dragPower
                                val dx = controller.dragWorldDirX
                                val dy = controller.dragWorldDirY
                                controller.clearDrag()
                                change.consume()
                                if (power >= KelerengEngine.MIN_SHOT_POWER) {
                                    onShoot(KelerengShot(dx, dy, power))
                                } else {
                                    onTooShortPull()
                                }
                                break
                            } else {
                                // Pull back vector -> shoot in opposite direction (slingshot!)
                                val pullDx = anchor.x - change.position.x
                                val pullDy = anchor.y - change.position.y
                                val pullLen = hypot(pullDx, pullDy)
                                if (pullLen > 4f) {
                                    val (wdx, wdy) = geom.screenDeltaToWorld(pullDx, pullDy)
                                    val wLen = hypot(wdx, wdy).coerceAtLeast(1e-4f)
                                    controller.dragWorldDirX = wdx / wLen
                                    controller.dragWorldDirY = wdy / wLen
                                    controller.dragPower = (pullLen / maxPullPx).coerceIn(0f, 1f)
                                } else {
                                    controller.dragPower = 0f
                                }
                                controller.frameTick.longValue++
                                change.consume()
                            }
                        }
                    } finally {
                        if (controller.dragPointerId == pointerId) {
                            controller.clearDrag()
                        }
                    }
                }
            }
        } else {
            Modifier
        }

        val keyModifier = if (interactive) {
            Modifier
                .focusable()
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            onAdjustAimDeg((aimAngleDeg - 6f).coerceIn(-58f, 58f))
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onAdjustAimDeg((aimAngleDeg + 6f).coerceIn(-58f, 58f))
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            onAdjustPower((aimPower + 0.14f).coerceIn(0.35f, 1f))
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            onAdjustPower((aimPower - 0.14f).coerceIn(0.35f, 1f))
                            true
                        }
                        KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> {
                            val rad = Math.toRadians((aimAngleDeg - 90f).toDouble())
                            onShoot(KelerengShot(cos(rad).toFloat(), sin(rad).toFloat(), aimPower))
                            true
                        }
                        else -> false
                    }
                }
        } else {
            Modifier
        }

        val boardDesc = "Arena kelereng. Sisa ${state.remainingInRing} kelereng di lingkaran. " +
            "Skor ${state.scoreP1} banding ${state.scoreP2}."

        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = boardDesc
                    liveRegion = LiveRegionMode.Polite
                }
                .then(keyModifier)
                .then(pointerModifier)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Read clock strictly inside draw block.
                @Suppress("UNUSED_EXPRESSION")
                controller.frameTick.longValue

                drawImage(
                    image = courtBmp,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                )

                val frameIdx = if (controller.playingShot && controller.frames.isNotEmpty()) {
                    controller.frameCursor.toInt().coerceIn(0, controller.frames.lastIndex)
                } else {
                    -1
                }

                // Draw active aim preview + slingshot rubber band before shooting
                if (interactive && !controller.playingShot) {
                    val activeShot = when {
                        controller.dragging && controller.dragPower >= KelerengEngine.MIN_SHOT_POWER ->
                            KelerengShot(controller.dragWorldDirX, controller.dragWorldDirY, controller.dragPower)
                        showAimPreview -> {
                            val rad = Math.toRadians((aimAngleDeg - 90f).toDouble())
                            KelerengShot(cos(rad).toFloat(), sin(rad).toFloat(), aimPower)
                        }
                        else -> null
                    }

                    // Gentle ready ring around shooter gaco
                    drawCircle(
                        color = KelerengPalette.ChalkRing.copy(alpha = 0.72f),
                        radius = geom.worldRadiusToPx(KelerengEngine.SHOOTER_RADIUS) * 1.38f,
                        center = shooterScreenPos,
                        style = Stroke(width = 3.5f)
                    )

                    if (activeShot != null) {
                        val dots = KelerengEngine.previewPath(state, activeShot, dotCount = 8)
                        for ((i, pt) in dots.withIndex()) {
                            val sp = geom.worldToScreen(pt.first, pt.second)
                            val alpha = (0.90f - i * 0.085f).coerceAtLeast(0.24f)
                            val rad = (7.5f - i * 0.45f).coerceAtLeast(3.5f)
                            drawCircle(
                                color = KelerengPalette.Ink.copy(alpha = alpha * 0.35f),
                                radius = rad + 1.5f,
                                center = Offset(sp.x, sp.y + 1.5f)
                            )
                            drawCircle(
                                color = KelerengPalette.AimDot.copy(alpha = alpha),
                                radius = rad,
                                center = sp
                            )
                        }
                    }

                    if (controller.dragging && controller.dragPower > 0.02f) {
                        val pullScreen = geom.worldToScreen(
                            state.shooter.x - controller.dragWorldDirX * (controller.dragPower * 0.28f),
                            state.shooter.y - controller.dragWorldDirY * (controller.dragPower * 0.28f)
                        )
                        // Stretched matte clay elastic band
                        drawLine(
                            color = KelerengPalette.SlingshotBand.copy(alpha = 0.85f),
                            start = shooterScreenPos,
                            end = pullScreen,
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = KelerengPalette.CreamSurface,
                            radius = 12f,
                            center = pullScreen
                        )
                        drawCircle(
                            color = KelerengPalette.SlingshotBand,
                            radius = 12f,
                            center = pullScreen,
                            style = Stroke(width = 3.5f)
                        )
                    }
                }

                // Draw marbles (either live playback frame or resting board state)
                val activeShooterOwner = if (controller.playingShot) controller.pendingOwner else state.currentTurn
                val shooterBmp = if (activeShooterOwner == KelerengPlayer.PEMAIN_1) p1Bmp else p2Bmp
                val shooterFallbackColor = Color(
                    if (activeShooterOwner == KelerengPlayer.PEMAIN_1) marbleSet.p1ColorHex else marbleSet.p2ColorHex
                )

                if (frameIdx >= 0) {
                    val frameMarbles = controller.frames[frameIdx].marbles
                    for (m in frameMarbles) {
                        if (!m.inPlay) continue
                        val pos = geom.worldToScreen(m.x, m.y)
                        val rPx = geom.worldRadiusToPx(m.radius)
                        if (m.isShooter) {
                            drawMarble(pos, rPx, shooterBmp, shooterFallbackColor, isShooter = true)
                        } else {
                            val bmp = targetBmps.getOrNull(m.spriteIndex % targetBmps.size.coerceAtLeast(1))
                            drawMarble(pos, rPx, bmp, KelerengPalette.ButtonTealLip, isShooter = false)
                        }
                    }
                } else {
                    for (t in state.targets) {
                        if (!t.inPlay) continue
                        val pos = geom.worldToScreen(t.x, t.y)
                        val rPx = geom.worldRadiusToPx(t.radius)
                        val bmp = targetBmps.getOrNull(t.spriteIndex % targetBmps.size.coerceAtLeast(1))
                        drawMarble(pos, rPx, bmp, KelerengPalette.ButtonTealLip, isShooter = false)
                    }
                    // Shooter gaco
                    drawMarble(
                        center = shooterScreenPos,
                        radius = geom.worldRadiusToPx(state.shooter.radius),
                        bitmap = shooterBmp,
                        fallbackColor = shooterFallbackColor,
                        isShooter = true
                    )
                }

                // Gentle pull-back hint dot on very first turn
                if (interactive && !controller.playingShot && controller.showHintPulse && !controller.reducedMotion) {
                    val phase = controller.hintElapsed
                    if (phase < 1.9f) {
                        val p = phase / 1.9f
                        val pullEnd = geom.worldToScreen(state.shooter.x, state.shooter.y + 0.24f)
                        val dotPos = Offset(
                            shooterScreenPos.x + (pullEnd.x - shooterScreenPos.x) * p,
                            shooterScreenPos.y + (pullEnd.y - shooterScreenPos.y) * p
                        )
                        val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.88f * alpha),
                            radius = 15f,
                            center = dotPos
                        )
                        drawCircle(
                            color = KelerengPalette.Ink.copy(alpha = 0.45f * alpha),
                            radius = 15f,
                            center = dotPos,
                            style = Stroke(width = 2.5f)
                        )
                    }
                }

                // Pooled dust / gold knockout sparkle rings
                for (p in controller.dustPool) {
                    if (!p.active) continue
                    val t = (p.age / p.maxAge).coerceIn(0f, 1f)
                    val sp = geom.worldToScreen(p.wx, p.wy)
                    val baseR = geom.worldRadiusToPx(KelerengEngine.TARGET_RADIUS) * p.radiusScale
                    if (p.colorIndex == 1) {
                        drawCircle(
                            color = KelerengPalette.ButtonYellow.copy(alpha = (1f - t) * 0.85f),
                            radius = baseR * (0.45f + t * 0.85f),
                            center = sp,
                            style = Stroke(width = 5f * (1f - t * 0.5f))
                        )
                    } else {
                        drawCircle(
                            color = KelerengPalette.CreamSurface.copy(alpha = (1f - t) * 0.62f),
                            radius = baseR * (0.5f + t * 0.9f),
                            center = sp
                        )
                    }
                }

                // Pooled paper confetti on win
                for (c in controller.confettiPool) {
                    if (!c.active) continue
                    val alpha = (1f - c.age / c.maxAge).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = KelerengPalette.ConfettiColors[c.colorIndex].copy(alpha = alpha),
                        topLeft = Offset(c.x - c.size / 2f, c.y - c.size * 0.35f),
                        size = Size(c.size, c.size * 0.7f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMarble(
    center: Offset,
    radius: Float,
    bitmap: ImageBitmap?,
    fallbackColor: Color,
    isShooter: Boolean
) {
    // Contact shadow grounding the marble naturally onto packed earth
    drawCircle(
        color = KelerengPalette.SoftShadow.copy(alpha = 0.36f),
        radius = radius * 0.90f,
        center = Offset(center.x + radius * 0.14f, center.y + radius * 0.22f)
    )
    if (bitmap != null) {
        val diameter = (radius * 2.16f).roundToInt().coerceAtLeast(16)
        drawImage(
            image = bitmap,
            dstOffset = IntOffset((center.x - diameter / 2f).roundToInt(), (center.y - diameter / 2f).roundToInt()),
            dstSize = IntSize(diameter, diameter)
        )
    } else {
        drawCircle(color = fallbackColor, radius = radius, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = radius * 0.28f,
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
        )
    }
    if (isShooter) {
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = radius * 1.03f,
            center = center,
            style = Stroke(width = 2.0f)
        )
    }
}
