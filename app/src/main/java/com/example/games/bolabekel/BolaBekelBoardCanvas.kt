package com.example.games.bolabekel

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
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
import kotlin.math.roundToInt
import kotlin.math.sin

internal class BklSparkle(
    var active: Boolean = false,
    var wx: Float = 0f,
    var wy: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 0.45f,
    var colorIndex: Int = 0
)

internal class BklConfetti(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 1.6f,
    var colorIndex: Int = 0,
    var size: Float = 10f
)

/**
 * Non-Snapshot animation controller read strictly inside Canvas draw block
 * for zero-recomposition playback on 1–2 GB RAM Android 7 tablets.
 */
internal class BolaBekelMotionController {
    var reducedMotion: Boolean = false

    // Ball flight state
    var ballInAir: Boolean = false
    var ballProgress: Float = 0f
    var flightSeconds: Float = 3.6f
    var bounceSounded: Boolean = false
    var onBounce: (() -> Unit)? = null
    var onFlightComplete: (() -> Unit)? = null

    // Gentle pulse hint on bounce pad before first toss
    var showHintPulse: Boolean = false
    var hintElapsed: Float = 0f

    // Pooled particles (zero per-frame allocations)
    val sparkles = Array(14) { BklSparkle() }
    val confetti = Array(24) { BklConfetti() }
    private var nextSparkle = 0

    // Frame clock trigger read strictly inside Canvas draw block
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

    fun startToss(flightSeconds: Float) {
        this.flightSeconds = flightSeconds.coerceAtLeast(1.2f)
        ballInAir = true
        ballProgress = if (reducedMotion) 0.25f else 0f
        bounceSounded = false
        showHintPulse = false
        if (!reducedMotion) {
            wakeLoop()
        } else {
            frameTick.longValue++
        }
    }

    fun stopBall() {
        ballInAir = false
        ballProgress = 0f
        bounceSounded = false
        frameTick.longValue++
    }

    fun spawnSparkle(wx: Float, wy: Float, colorIndex: Int = 0) {
        if (reducedMotion) return
        val s = sparkles[nextSparkle % sparkles.size]
        nextSparkle++
        s.active = true
        s.wx = wx
        s.wy = wy
        s.age = 0f
        s.maxAge = 0.42f
        s.colorIndex = colorIndex
        wakeLoop()
    }

    fun spawnConfetti(width: Float, height: Float) {
        if (reducedMotion) return
        val cx = width / 2f
        val cy = height * 0.35f
        for (i in confetti.indices) {
            val c = confetti[i]
            val angle = -PI * 0.85 + (i.toDouble() / confetti.size) * PI * 0.70
            val speed = 170f + (i % 5) * 65f
            c.active = true
            c.x = cx + ((i % 7) - 3) * 18f
            c.y = cy
            c.vx = (cos(angle) * speed).toFloat()
            c.vy = (sin(angle) * speed - 80f).toFloat()
            c.age = 0f
            c.maxAge = 1.4f + (i % 4) * 0.2f
            c.colorIndex = i % BolaBekelPalette.ConfettiColors.size
            c.size = 9f + (i % 3) * 3f
        }
        wakeLoop()
    }

    fun hasActiveAnimations(): Boolean {
        if (ballInAir && !reducedMotion) return true
        if (showHintPulse && !reducedMotion) return true
        if (sparkles.any { it.active }) return true
        if (confetti.any { it.active }) return true
        return false
    }

    fun step(dt: Float) {
        val safeDt = dt.coerceIn(0f, 0.05f)
        if (showHintPulse && !reducedMotion) {
            hintElapsed += safeDt
        }

        if (ballInAir && !reducedMotion) {
            val prev = ballProgress
            ballProgress += safeDt / flightSeconds
            if (!bounceSounded && prev < BolaBekelEngine.BOUNCE_TIME_RATIO &&
                ballProgress >= BolaBekelEngine.BOUNCE_TIME_RATIO
            ) {
                bounceSounded = true
                onBounce?.invoke()
            }
            if (ballProgress >= 1f) {
                ballProgress = 1f
                ballInAir = false
                onFlightComplete?.invoke()
            }
        }

        for (s in sparkles) {
            if (!s.active) continue
            s.age += safeDt
            if (s.age >= s.maxAge) s.active = false
        }

        for (c in confetti) {
            if (!c.active) continue
            c.age += safeDt
            c.x += c.vx * safeDt
            c.y += c.vy * safeDt
            c.vy += 420f * safeDt
            if (c.age >= c.maxAge) c.active = false
        }
    }
}

@Composable
internal fun BolaBekelBoardCanvas(
    state: BolaBekelState,
    bekelSet: BolaBekelSet,
    artCache: BolaBekelArtCache,
    controller: BolaBekelMotionController,
    interactive: Boolean,
    isLandscape: Boolean,
    onToss: () -> Unit,
    onPickSeed: (Int) -> Unit,
    onCatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    // Single animation loop active ONLY while ball is flying, hint pulses, or particles animate.
    LaunchedEffect(controller.animEpoch.intValue) {
        if (!controller.hasActiveAnimations()) return@LaunchedEffect
        var lastNs = 0L
        while (controller.hasActiveAnimations()) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else (ns - lastNs) / 1_000_000_000f
                lastNs = ns
                controller.step(dt)
                controller.frameTick.longValue++
            }
        }
    }

    val semanticsText = when {
        state.isFinished -> "Permainan Bola Bekel selesai."
        state.phase == BolaBekelPhase.READY ->
            "Tahap ${state.stageNumber} dari ${state.totalStages}. Ambil ${state.currentTargetPick} biji. Ketuk Lempar Bola."
        else ->
            "Bola di udara. Terambil ${state.pickedIdsThisToss.size} dari ${state.currentTargetPick} biji."
    }

    BoxWithConstraints(
        modifier = modifier
            .focusable()
            .onKeyEvent { ev ->
                if (!interactive || ev.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (ev.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER -> {
                        if (state.phase == BolaBekelPhase.READY) {
                            onToss()
                            true
                        } else if (state.phase == BolaBekelPhase.IN_AIR) {
                            onCatch()
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_A -> {
                        if (state.phase == BolaBekelPhase.IN_AIR) {
                            val next = state.seeds.firstOrNull { !it.collected && it.id !in state.pickedIdsThisToss }
                            if (next != null) {
                                onPickSeed(next.id)
                                true
                            } else false
                        } else false
                    }
                    in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_6 -> {
                        if (state.phase == BolaBekelPhase.IN_AIR) {
                            val idx = ev.nativeKeyEvent.keyCode - KeyEvent.KEYCODE_1
                            val target = state.seeds.getOrNull(idx)
                            if (target != null && !target.collected && target.id !in state.pickedIdsThisToss) {
                                onPickSeed(target.id)
                                true
                            } else false
                        } else false
                    }
                    else -> false
                }
            }
            .semantics {
                contentDescription = semanticsText
                liveRegion = LiveRegionMode.Polite
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val geom = remember(isLandscape, widthPx, heightPx) {
            BolaBekelCourtGeometry(isLandscape, widthPx, heightPx)
        }
        val bakedCourt = remember(geom) { artCache.bakedCourtBitmap(geom) }
        // The ball grows by a little over half at the top of its bounce.
        val ballPx = (geom.ballRadiusPx() * 2f * 1.56f).roundToInt()
        val ballBmp = remember(bekelSet.ball, ballPx) { artCache.ballBitmap(bekelSet.ball, ballPx) }
        val seedPx = (geom.seedRadiusPx() * 2f).roundToInt()
        val seedBmp = remember(bekelSet.seed, seedPx) { artCache.seedBitmap(bekelSet.seed, seedPx) }

        val gestureMod = if (interactive) {
            Modifier.pointerInput(state, geom) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val tapPos = down.position
                    down.consume()

                    if (state.phase == BolaBekelPhase.READY) {
                        if (geom.hitTestBouncePad(tapPos)) {
                            onToss()
                        } else {
                            val seedHit = geom.hitTestSeed(tapPos, state.seeds, state.pickedIdsThisToss)
                            if (seedHit != null) {
                                onPickSeed(seedHit)
                            }
                        }
                    } else if (state.phase == BolaBekelPhase.IN_AIR) {
                        val seedHit = geom.hitTestSeed(tapPos, state.seeds, state.pickedIdsThisToss)
                        if (seedHit != null) {
                            onPickSeed(seedHit)
                        } else if (geom.hitTestBouncePad(tapPos)) {
                            onCatch()
                        }
                    }
                }
            }
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(gestureMod)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Read frameTick inside draw block for zero-recomposition animation.
                val _tick = controller.frameTick.longValue

                // 1) Pre-baked tegel mat & bounce pad
                drawImage(
                    image = bakedCourt,
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                )

                val padCenter = geom.bouncePadCenter()
                val padR = geom.bouncePadRadiusPx()

                // 2) Gentle pulsing ring on bounce pad before first toss
                if (controller.showHintPulse && state.phase == BolaBekelPhase.READY) {
                    val pulse = (sin(controller.hintElapsed * 3.8f) + 1f) * 0.5f
                    drawCircle(
                        color = BolaBekelPalette.PickedRing.copy(alpha = 0.25f + pulse * 0.45f),
                        radius = padR + (4f + pulse * 14f),
                        center = padCenter,
                        style = Stroke(width = 5f)
                    )
                }

                // 3) Subtle flight progress ring around bounce pad when ball is in the air
                if (state.phase == BolaBekelPhase.IN_AIR) {
                    val progress = if (controller.reducedMotion) 0.25f else controller.ballProgress.coerceIn(0f, 1f)
                    val remainingSweep = (1f - progress) * 360f
                    val readyToCatch = state.pickedIdsThisToss.size >= state.currentTargetPick
                    drawArc(
                        color = if (readyToCatch) BolaBekelPalette.PickedRing else BolaBekelPalette.MatTerracotta,
                        startAngle = -90f,
                        sweepAngle = if (controller.reducedMotion) 360f else remainingSweep,
                        useCenter = false,
                        topLeft = Offset(padCenter.x - padR - 6f, padCenter.y - padR - 6f),
                        size = androidx.compose.ui.geometry.Size((padR + 6f) * 2f, (padR + 6f) * 2f),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }

                // 4) Biji bekel seeds on the mat
                val seedR = geom.seedRadiusPx()
                val seedSize = (seedR * 2f).roundToInt().coerceAtLeast(24)
                for (seed in state.seeds) {
                    if (seed.collected) continue
                    val pos = geom.worldToScreen(seed.x, seed.y)
                    val isPicked = seed.id in state.pickedIdsThisToss

                    if (isPicked) {
                        // Gentle teal halo showing this seed was grabbed on the current toss
                        drawCircle(
                            color = BolaBekelPalette.PickedRing.copy(alpha = 0.24f),
                            radius = seedR * 1.18f,
                            center = pos
                        )
                        drawCircle(
                            color = BolaBekelPalette.PickedRing,
                            radius = seedR * 1.12f,
                            center = pos,
                            style = Stroke(width = 4f)
                        )
                    } else {
                        // Soft compact contact shadow under the 4-prong jack
                        drawOval(
                            color = Color(0x1F2D2A4A),
                            topLeft = Offset(pos.x - seedR * 0.56f + 2f, pos.y - seedR * 0.28f + seedR * 0.36f),
                            size = androidx.compose.ui.geometry.Size(seedR * 1.12f, seedR * 0.56f)
                        )
                        if (seedBmp != null) {
                            rotate(degrees = seed.rotationDeg, pivot = pos) {
                                drawImage(
                                    image = seedBmp,
                                    dstOffset = IntOffset(
                                        (pos.x - seedSize / 2f).roundToInt(),
                                        (pos.y - seedSize / 2f).roundToInt()
                                    ),
                                    dstSize = IntSize(seedSize, seedSize)
                                )
                            }
                        } else {
                            drawCircle(
                                color = Color(0xFFD4A346),
                                radius = seedR * 0.7f,
                                center = pos
                            )
                        }
                    }
                }

                // 5) Bouncing rubber ball (with shadow & height scale)
                val height = if (state.phase == BolaBekelPhase.IN_AIR) {
                    if (controller.reducedMotion) 0.72f else BolaBekelEngine.ballHeightAt(controller.ballProgress)
                } else {
                    0f
                }
                val baseBallR = geom.ballRadiusPx()
                val ballScale = 1f + height * 0.56f
                val ballDrawR = baseBallR * ballScale
                val ballLiftY = height * (geom.scale * 0.36f)
                val ballPos = Offset(padCenter.x, padCenter.y - ballLiftY)

                // Ground shadow stays on pad, shrinks & softens as ball rises
                val shadowScale = (1f - height * 0.42f).coerceIn(0.45f, 1f)
                val shadowAlpha = (0.28f - height * 0.16f).coerceIn(0.08f, 0.28f)
                drawOval(
                    color = Color(0xFF2D2A4A).copy(alpha = shadowAlpha),
                    topLeft = Offset(
                        padCenter.x - baseBallR * shadowScale,
                        padCenter.y - baseBallR * 0.45f * shadowScale + 8f
                    ),
                    size = androidx.compose.ui.geometry.Size(
                        baseBallR * 2f * shadowScale,
                        baseBallR * 0.9f * shadowScale
                    )
                )

                val ballSizePx = (ballDrawR * 2f).roundToInt().coerceAtLeast(28)
                if (ballBmp != null) {
                    val spin = if (state.phase == BolaBekelPhase.IN_AIR && !controller.reducedMotion) {
                        controller.ballProgress * 420f
                    } else 0f
                    rotate(degrees = spin, pivot = ballPos) {
                        drawImage(
                            image = ballBmp,
                            dstOffset = IntOffset(
                                (ballPos.x - ballSizePx / 2f).roundToInt(),
                                (ballPos.y - ballSizePx / 2f).roundToInt()
                            ),
                            dstSize = IntSize(ballSizePx, ballSizePx)
                        )
                    }
                } else {
                    drawCircle(
                        color = Color(0xFFD63A3A),
                        radius = ballDrawR,
                        center = ballPos
                    )
                }

                // 6) Pooled sparkles & confetti
                drawParticles(geom, controller)
            }
        }
    }
}

private fun DrawScope.drawParticles(
    geom: BolaBekelCourtGeometry,
    controller: BolaBekelMotionController
) {
    for (s in controller.sparkles) {
        if (!s.active) continue
        val t = (s.age / s.maxAge).coerceIn(0f, 1f)
        val pos = geom.worldToScreen(s.wx, s.wy)
        val color = BolaBekelPalette.ConfettiColors[s.colorIndex % BolaBekelPalette.ConfettiColors.size]
            .copy(alpha = (1f - t) * 0.9f)
        drawCircle(
            color = color,
            radius = 8f + t * 28f,
            center = pos,
            style = Stroke(width = (5f * (1f - t)).coerceAtLeast(1f))
        )
    }
    for (c in controller.confetti) {
        if (!c.active) continue
        val t = (c.age / c.maxAge).coerceIn(0f, 1f)
        val color = BolaBekelPalette.ConfettiColors[c.colorIndex % BolaBekelPalette.ConfettiColors.size]
            .copy(alpha = 1f - t * 0.7f)
        drawCircle(
            color = color,
            radius = c.size * (1f - t * 0.3f),
            center = Offset(c.x, c.y)
        )
    }
}
