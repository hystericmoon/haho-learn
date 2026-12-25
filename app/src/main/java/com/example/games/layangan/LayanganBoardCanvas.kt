package com.example.games.layangan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Mutable pooled puff for gentle cloud brush & hoop chime rings (max 12, zero allocations). */
internal class LayanganPuff {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var age = 0f
    var life = 0.7f
    var radius = 14f
    var color: Color = Color.White
}

/** Mutable pooled paper confetti piece (max 24, zero allocations). */
internal class LayanganConfetti {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var rot = 0f
    var vRot = 0f
    var age = 0f
    var life = 2.0f
    var size = 10f
    var color: Color = LayanganPalette.HoopGold
}

/**
 * Non-recomposition mutable holder for live Layangan physics, drag gestures, and pooled FX.
 * Composable Canvas reads [frameTick] strictly inside its draw phase.
 */
internal class LayanganLiveHolder(
    initialState: LayanganState
) {
    var state: LayanganState = initialState
    var dragActive = false
    var dragPointerId: PointerId? = null
    var dragStartX = 0f
    var dragStartY = 0f
    var dragPullStrength = 0f
    var dragSteer = 0f

    // Tap-control pulse timers (accessible alternative to dragging)
    var pullPulseSec = 0f
    var releasePulseSec = 0f
    var leftPulseSec = 0f
    var rightPulseSec = 0f

    // Keyboard held states
    var keyPull = false
    var keyLeft = false
    var keyRight = false

    val puffs = Array(12) { LayanganPuff() }
    val confetti = Array(24) { LayanganConfetti() }
    var confettiActive = false
    var feedbackAgeSec = 0f
    var feedbackText: String? = null
    var saveDirty = false
    var elapsedSinceLastSaveSec = 0f

    fun currentInput(): LayanganInput {
        val pulling = dragActive && dragPullStrength > 0.08f ||
            pullPulseSec > 0f || keyPull
        val strength = when {
            dragActive && dragPullStrength > 0.08f -> dragPullStrength
            pullPulseSec > 0f || keyPull -> 0.85f
            else -> 0f
        }
        val tapSteer = (if (rightPulseSec > 0f || keyRight) 0.9f else 0f) -
            (if (leftPulseSec > 0f || keyLeft) 0.9f else 0f)
        val steer = when {
            dragActive -> dragSteer
            releasePulseSec > 0f -> tapSteer * 0.6f
            else -> tapSteer
        }.coerceIn(-1f, 1f)
        return LayanganInput(pulling = pulling, pullStrength = strength, steer = steer)
    }

    fun decayPulses(dtSec: Float) {
        pullPulseSec = (pullPulseSec - dtSec).coerceAtLeast(0f)
        releasePulseSec = (releasePulseSec - dtSec).coerceAtLeast(0f)
        leftPulseSec = (leftPulseSec - dtSec).coerceAtLeast(0f)
        rightPulseSec = (rightPulseSec - dtSec).coerceAtLeast(0f)
        if (feedbackText != null) {
            feedbackAgeSec += dtSec
            if (feedbackAgeSec > 2.0f) {
                feedbackText = null
            }
        }
    }

    fun showFeedback(text: String) {
        feedbackText = text
        feedbackAgeSec = 0f
    }

    fun spawnPuffBurst(normX: Float, normY: Float, color: Color, count: Int = 5) {
        var spawned = 0
        for (p in puffs) {
            if (!p.active && spawned < count) {
                val ang = (spawned.toFloat() / count.coerceAtLeast(1)) * PI.toFloat() * 2f
                p.active = true
                p.x = normX
                p.y = normY
                p.vx = cos(ang) * 0.09f
                p.vy = sin(ang) * 0.09f
                p.age = 0f
                p.life = 0.65f
                p.radius = 0.018f + (spawned % 2) * 0.008f
                p.color = color
                spawned++
            }
        }
    }

    fun spawnCelebrationConfetti() {
        confettiActive = true
        for (i in confetti.indices) {
            val c = confetti[i]
            val spread = (i.toFloat() / confetti.size) - 0.5f
            c.active = true
            c.x = 0.50f + spread * 0.45f
            c.y = 0.65f + ((i % 4) - 1.5f) * 0.04f
            c.vx = spread * 0.35f + if (i % 2 == 0) 0.06f else -0.06f
            c.vy = 0.16f + (i % 5) * 0.04f
            c.rot = (i * 29f) % 360f
            c.vRot = if (i % 2 == 0) 140f else -140f
            c.age = 0f
            c.life = 2.4f
            c.size = 9f + (i % 3) * 3f
            c.color = LayanganPalette.ConfettiColors[i % LayanganPalette.ConfettiColors.size]
        }
    }

    fun stepFx(dtSec: Float) {
        for (p in puffs) {
            if (!p.active) continue
            p.age += dtSec
            if (p.age >= p.life) {
                p.active = false
            } else {
                p.x += p.vx * dtSec
                p.y += p.vy * dtSec
            }
        }
        var anyConfetti = false
        for (c in confetti) {
            if (!c.active) continue
            c.age += dtSec
            if (c.age >= c.life) {
                c.active = false
            } else {
                c.x += c.vx * dtSec
                c.y += c.vy * dtSec
                c.vy -= 0.24f * dtSec
                c.rot += c.vRot * dtSec
                anyConfetti = true
            }
        }
        confettiActive = anyConfetti
    }
}

/**
 * Single high-speed Canvas rendering the calm sky world, drifting clouds, bamboo spool,
 * catenary cotton string, numbered ribbon hoop, waving kite tail, and pooled FX.
 *
 * Reads [frameTick] ONLY in the draw phase so active flight causes zero recomposition.
 */
@Composable
internal fun LayanganBoardCanvas(
    holder: LayanganLiveHolder,
    artCache: LayanganArtCache?,
    frameTick: MutableLongState,
    reducedMotion: Boolean,
    interactive: Boolean,
    onFirstPullOrRelease: (isPull: Boolean) -> Unit,
    onPullReleased: () -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (interactive) {
                    Modifier.pointerInput(holder) {
                        val maxPullPx = min(size.width, size.height).coerceAtLeast(240) * 0.30f
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (holder.dragPointerId != null) return@awaitEachGesture
                            val pointerId = down.id
                            holder.dragPointerId = pointerId
                            holder.dragActive = true
                            holder.dragStartX = down.position.x
                            holder.dragStartY = down.position.y
                            holder.dragPullStrength = 0.28f
                            holder.dragSteer = 0f
                            onFirstPullOrRelease(true)
                            var didTriggerStrongPull = false

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (change.changedToUpIgnoreConsumed()) {
                                        change.consume()
                                        break
                                    }
                                    val dx = change.position.x - holder.dragStartX
                                    val dy = change.position.y - holder.dragStartY
                                    // Pulling downward or holding taut pulls the kite up; sideways steers gently.
                                    val pullDist = dy.coerceAtLeast(0f) + hypot(dx, dy) * 0.25f
                                    holder.dragPullStrength = (pullDist / maxPullPx).coerceIn(0.20f, 1.0f)
                                    if (holder.dragPullStrength > 0.35f) didTriggerStrongPull = true
                                    holder.dragSteer = (dx / (maxPullPx * 0.85f)).coerceIn(-1f, 1f)
                                    change.consume()
                                }
                            } finally {
                                holder.dragActive = false
                                holder.dragPointerId = null
                                holder.dragPullStrength = 0f
                                holder.dragSteer = 0f
                                if (didTriggerStrongPull || !holder.state.isFinished) {
                                    onFirstPullOrRelease(false)
                                    onPullReleased()
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // Subscribe strictly inside the draw phase -> zero Compose recomposition!
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick.longValue
        val st = holder.state

        val w = size.width
        val h = size.height
        val spoolX = w * 0.50f
        val isShort = h < 600f
        val spoolY = h * if (w > h) { if (isShort) 0.72f else 0.78f } else 0.81f
        val skyTopY = h * 0.14f
        val skySpanY = (spoolY - skyTopY).coerceAtLeast(h * 0.45f)
        val unitSize = min(w, h).coerceAtLeast(240f)
        val kiteSize = unitSize * if (w > h) 0.17f else 0.21f
        // Leave clear vertical room between the bamboo spool and the waving tail above it
        val visualFloorY = spoolY - kiteSize * 0.92f
        val visualSpanY = (visualFloorY - skyTopY).coerceAtLeast(h * 0.30f)
        fun toScreenY(normY: Float): Float = visualFloorY - (((normY - 0.18f) / 0.72f).coerceIn(-0.08f, 1.05f) * visualSpanY)

        // 1. Background sky diorama (cropped BottomCenter so hills anchor neatly at bottom)
        val fallbackBg = when (st.sky) {
            LayanganSky.PADANG -> LayanganPalette.SkyFallback
            LayanganSky.PANTAI -> LayanganPalette.SkyPantaiFallback
            LayanganSky.SENJA -> LayanganPalette.SkySenjaFallback
        }
        drawRect(color = fallbackBg)
        artCache?.bgBitmap?.let { bmp ->
            val img = bmp.asImageBitmap()
            val scale = maxOf(w / bmp.width.toFloat(), h / bmp.height.toFloat())
            val dw = (bmp.width * scale).roundToInt()
            val dh = (bmp.height * scale).roundToInt()
            val ox = ((w - dw) * 0.5f).roundToInt()
            val oy = (h - dh).roundToInt()
            drawImage(
                image = img,
                dstOffset = IntOffset(ox, oy),
                dstSize = IntSize(dw, dh)
            )
        }

        // 2. Subtle breeze stream lines (paused when reducedMotion is on)
        if (!reducedMotion && interactive) {
            drawBreezeStreaks(st, w, h)
        }

        // 3. Soft drifting clay clouds (faceless! preserve crisp 2:1 aspect ratio)
        val cloudBmp = artCache?.cloudBitmap?.asImageBitmap()
        for (c in st.clouds) {
            val cx = c.x * w
            val cy = toScreenY(c.y)
            val cw = c.width * unitSize * (if (w > h) 1.05f else 1.25f)
            val ch = cw * 0.5f
            if (cloudBmp != null) {
                drawImage(
                    image = cloudBmp,
                    dstOffset = IntOffset((cx - cw * 0.5f).roundToInt(), (cy - ch * 0.5f).roundToInt()),
                    dstSize = IntSize(cw.roundToInt().coerceAtLeast(1), ch.roundToInt().coerceAtLeast(1)),
                    alpha = 0.94f
                )
            } else {
                drawOval(
                    color = Color(0xECFFFDF7),
                    topLeft = Offset(cx - cw * 0.5f, cy - ch * 0.5f),
                    size = Size(cw, ch)
                )
            }
        }

        // Only draw kite, string, hoop, and spool when interactive (clean uncluttered Start & Collection backdrops!)
        if (!interactive && !holder.confettiActive) return@Canvas

        // 4. Active Pita Angin ribbon hoop (never color alone: number + dashed outer ring)
        val kitePxX = st.kiteX * w
        val kitePxY = toScreenY(st.kiteY)
        if (interactive && !st.isFinished) {
            drawActiveHoop(st, artCache, w, h, ::toScreenY, reducedMotion)
        }

        // 5. Catenary cotton string (kenur) from bamboo spool up to kite bridle
        val bridleX = kitePxX
        val bridleY = kitePxY + unitSize * 0.015f
        drawKiteString(
            spoolX = spoolX,
            spoolY = spoolY,
            kiteX = bridleX,
            kiteY = bridleY,
            tension = st.tension,
            windDir = st.windDir
        )

        // 6. Waving multi-segment paper tail + bows below the kite (already sized above)
        drawKiteTail(
            kiteX = kitePxX,
            kiteY = kitePxY,
            kiteSize = kiteSize,
            angleDeg = st.angleDeg,
            phase = if (reducedMotion) 0f else st.tailPhase,
            windDir = st.windDir,
            motif = st.motif
        )

        // 7. Sendaren humming breeze arcs around kite bow when in the sweet spot
        if (st.isHumming && !reducedMotion) {
            val humAlpha = (0.35f + 0.20f * sin(st.elapsedSec * 18f)).coerceIn(0.15f, 0.65f)
            drawCircle(
                color = Color.White.copy(alpha = humAlpha),
                radius = kiteSize * 0.68f,
                center = Offset(kitePxX, kitePxY),
                style = Stroke(width = 3.5f)
            )
            drawCircle(
                color = LayanganPalette.HoopGold.copy(alpha = humAlpha * 0.7f),
                radius = kiteSize * 0.80f,
                center = Offset(kitePxX, kitePxY),
                style = Stroke(width = 2.5f)
            )
        }

        // 8. Pre-baked kite sprite
        val kiteBmp = artCache?.kiteFor(st.shape, st.motif)?.asImageBitmap()
        rotate(degrees = st.angleDeg, pivot = Offset(kitePxX, kitePxY)) {
            if (kiteBmp != null) {
                val half = kiteSize * 0.5f
                drawImage(
                    image = kiteBmp,
                    dstOffset = IntOffset((kitePxX - half).roundToInt(), (kitePxY - half).roundToInt()),
                    dstSize = IntSize(kiteSize.roundToInt().coerceAtLeast(1), kiteSize.roundToInt().coerceAtLeast(1))
                )
            } else {
                drawFallbackKite(kitePxX, kitePxY, kiteSize * 0.45f, st.motif)
            }
        }

        // 9. Pooled dust / breeze puffs
        for (p in holder.puffs) {
            if (!p.active) continue
            val t = (p.age / p.life).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = (1f - t) * 0.75f),
                radius = p.radius * unitSize * (0.8f + t * 0.9f),
                center = Offset(p.x * w, toScreenY(p.y))
            )
        }

        // 10. Bamboo spool (gelungan) at the bottom anchor (clear above tap buttons)
        if (interactive) {
            val spoolSize = unitSize * if (w > h) 0.135f else 0.165f
            val pullOffsetY = if (holder.dragActive) holder.dragPullStrength * 14f else 0f
            val pullOffsetX = if (holder.dragActive) holder.dragSteer * 12f else 0f
            val scx = spoolX + pullOffsetX
            val scy = spoolY + pullOffsetY

            // Subtle tactile drag halo when pulling
            if (holder.dragActive) {
                drawCircle(
                    color = LayanganPalette.HoopGold.copy(alpha = 0.28f),
                    radius = spoolSize * 0.68f,
                    center = Offset(scx, scy)
                )
            }

            val spoolBmp = artCache?.spoolBitmap?.asImageBitmap()
            if (spoolBmp != null) {
                val half = spoolSize * 0.5f
                drawImage(
                    image = spoolBmp,
                    dstOffset = IntOffset((scx - half).roundToInt(), (scy - half).roundToInt()),
                    dstSize = IntSize(spoolSize.roundToInt().coerceAtLeast(1), spoolSize.roundToInt().coerceAtLeast(1))
                )
            } else {
                drawCircle(
                    color = LayanganPalette.Bamboo,
                    radius = spoolSize * 0.36f,
                    center = Offset(scx, scy)
                )
                drawCircle(
                    color = LayanganPalette.StringCream,
                    radius = spoolSize * 0.24f,
                    center = Offset(scx, scy)
                )
            }
        }

        // 11. Pooled paper confetti on celebration
        if (holder.confettiActive) {
            for (c in holder.confetti) {
                if (!c.active) continue
                val t = (c.age / c.life).coerceIn(0f, 1f)
                val alpha = if (reducedMotion) (1f - t) * 0.5f else (1f - t * t)
                val px = c.x * w
                val py = (1f - c.y) * h
                rotate(degrees = if (reducedMotion) 0f else c.rot, pivot = Offset(px, py)) {
                    drawRect(
                        color = c.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                        topLeft = Offset(px - c.size * 0.5f, py - c.size * 0.35f),
                        size = Size(c.size, c.size * 0.7f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBreezeStreaks(st: LayanganState, w: Float, h: Float) {
    val speed = 0.08f + st.windStrength * 0.28f
    for (i in 0 until 5) {
        val raw = (st.elapsedSec * speed + i * 0.21f) % 1.2f
        val xNorm = if (st.windDir >= 0f) raw - 0.1f else 1.1f - raw
        val yNorm = 0.30f + (i % 4) * 0.16f
        val sx = xNorm * w
        val sy = (1f - yNorm) * h
        val len = 46f + (i % 3) * 18f
        drawLine(
            color = LayanganPalette.BreezeWhite.copy(alpha = 0.42f),
            start = Offset(sx, sy),
            end = Offset(sx + len * st.windDir, sy),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawActiveHoop(
    st: LayanganState,
    artCache: LayanganArtCache?,
    w: Float,
    h: Float,
    toScreenY: (Float) -> Float,
    reducedMotion: Boolean
) {
    val hoop = st.activeHoop
    val hx = hoop.x * w
    val hy = toScreenY(hoop.y)
    val r = hoop.radius * min(w, h) * 1.15f
    val pulse = if (reducedMotion) 1f else (1f + sin(st.elapsedSec * 3.8f) * 0.05f)
    val drawR = r * pulse

    // Dashed outer breeze ring so active hoop is unmistakable without color alone
    drawCircle(
        color = LayanganPalette.Ink.copy(alpha = 0.42f),
        radius = drawR * 1.18f,
        center = Offset(hx, hy),
        style = Stroke(
            width = 3.2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), if (reducedMotion) 0f else st.elapsedSec * 18f)
        )
    )

    val hoopBmp = artCache?.hoopBitmap?.asImageBitmap()
    if (hoopBmp != null) {
        val diam = drawR * 2.15f
        val half = diam * 0.5f
        drawImage(
            image = hoopBmp,
            dstOffset = IntOffset((hx - half).roundToInt(), (hy - half).roundToInt()),
            dstSize = IntSize(diam.roundToInt().coerceAtLeast(1), diam.roundToInt().coerceAtLeast(1))
        )
    } else {
        drawCircle(
            color = LayanganPalette.HoopGold,
            radius = drawR,
            center = Offset(hx, hy),
            style = Stroke(width = 10f)
        )
    }

    // Crisp target number badge at top of hoop (contrast >= 4.5:1)
    val badgeY = hy - drawR * 1.18f
    drawCircle(
        color = LayanganPalette.CreamSurface,
        radius = 15f,
        center = Offset(hx, badgeY)
    )
    drawCircle(
        color = LayanganPalette.Ink,
        radius = 15f,
        center = Offset(hx, badgeY),
        style = Stroke(width = 2.4f)
    )
    val textPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.rgb(45, 42, 74)
        textSize = 19f
        isFakeBoldText = true
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(
        hoop.index.toString(),
        hx,
        badgeY + 6.5f,
        textPaint
    )

    // Helpful gentle guide arrow in Santai mode pointing toward the active hoop
    if (st.level == LayanganLevel.SANTAI) {
        val kx = st.kiteX * w
        val ky = toScreenY(st.kiteY)
        val dist = hypot(hx - kx, hy - ky)
        if (dist > r * 1.85f) {
            val ang = atan2(hy - ky, hx - kx)
            val ax = kx + cos(ang) * (min(w, h) * 0.13f)
            val ay = ky + sin(ang) * (min(w, h) * 0.13f)
            val tipX = ax + cos(ang) * 18f
            val tipY = ay + sin(ang) * 18f
            drawLine(
                color = LayanganPalette.Ink.copy(alpha = 0.45f),
                start = Offset(ax, ay),
                end = Offset(tipX, tipY),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            val wing = 8f
            drawLine(
                color = LayanganPalette.Ink.copy(alpha = 0.45f),
                start = Offset(tipX, tipY),
                end = Offset(tipX - cos(ang - 0.6f) * wing, tipY - sin(ang - 0.6f) * wing),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = LayanganPalette.Ink.copy(alpha = 0.45f),
                start = Offset(tipX, tipY),
                end = Offset(tipX - cos(ang + 0.6f) * wing, tipY - sin(ang + 0.6f) * wing),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawKiteString(
    spoolX: Float,
    spoolY: Float,
    kiteX: Float,
    kiteY: Float,
    tension: Float,
    windDir: Float
) {
    // Realistic catenary sag: taut straight line when pulled, soft bow when released
    val sag = ((1f - tension.coerceIn(0f, 1f)) * 96f).coerceAtLeast(6f)
    val midX = (spoolX + kiteX) * 0.5f - windDir * sag * 0.55f
    val midY = (spoolY + kiteY) * 0.5f + sag

    val path = Path().apply {
        moveTo(spoolX, spoolY)
        quadraticTo(midX, midY, kiteX, kiteY)
    }
    drawPath(
        path = path,
        color = LayanganPalette.StringShadow,
        style = Stroke(width = 4.6f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = LayanganPalette.StringCream,
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawKiteTail(
    kiteX: Float,
    kiteY: Float,
    kiteSize: Float,
    angleDeg: Float,
    phase: Float,
    windDir: Float,
    motif: LayanganMotif
) {
    val rad = angleDeg * (PI.toFloat() / 180f)
    val anchorX = kiteX - sin(rad) * (kiteSize * 0.36f)
    val anchorY = kiteY + cos(rad) * (kiteSize * 0.36f)
    val segLen = kiteSize * 0.16f
    val primary = Color(motif.primaryHex)
    val accent = Color(motif.accentHex)

    val path = Path().apply {
        moveTo(anchorX, anchorY)
        var px = anchorX
        var py = anchorY
        for (i in 1..5) {
            val sway = sin(phase - i * 0.9f) * (kiteSize * 0.08f) - windDir * (i * 2.5f)
            px += sway * 0.5f
            py += segLen
            lineTo(px, py)
        }
    }
    drawPath(
        path = path,
        color = LayanganPalette.BambooDark.copy(alpha = 0.65f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )

    // Small geometric paper ribbon bows along the tail
    var bx = anchorX
    var by = anchorY
    for (i in 1..4) {
        val sway = sin(phase - i * 0.9f) * (kiteSize * 0.08f) - windDir * (i * 2.5f)
        bx += sway * 0.5f
        by += segLen
        if (i == 2 || i == 4) {
            val bow = Path().apply {
                val bw = kiteSize * 0.07f
                val bh = kiteSize * 0.036f
                moveTo(bx, by)
                lineTo(bx - bw, by - bh)
                lineTo(bx - bw, by + bh)
                close()
                moveTo(bx, by)
                lineTo(bx + bw, by - bh)
                lineTo(bx + bw, by + bh)
                close()
            }
            drawPath(bow, if (i == 2) accent else primary)
        }
    }
}

private fun DrawScope.drawFallbackKite(
    cx: Float,
    cy: Float,
    r: Float,
    motif: LayanganMotif
) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r * 0.8f, cy)
        lineTo(cx, cy + r * 1.1f)
        lineTo(cx - r * 0.8f, cy)
        close()
    }
    drawPath(p, Color(motif.primaryHex))
    drawPath(p, Color(motif.bambooHex), style = Stroke(width = 3f))
}
