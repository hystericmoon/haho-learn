package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.InkPurple
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PastelButter
import com.example.ui.theme.SunYellow

enum class KomoPose {
    IDLE,
    WAVING,
    CHEERING,
    THINKING,
    TRY_AGAIN
}

/**
 * Faceless young komodo dragon mascot (Komo) rendered in Ransel Stiker flat vector style.
 *
 * HARD RULE: Strictly NO eyes, NO mouth, NO nose, NO facial features of any kind.
 * The head is a clean, smooth blank rounded shape; emotion is conveyed solely by posture,
 * head tilt, arm position, and color accents.
 */
@Composable
fun KomoMascot(
    pose: KomoPose = KomoPose.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    animate: Boolean = false,
    contentDesc: String = "Maskot Komo"
) {
    val bobOffset = if (animate) {
        val transition = rememberInfiniteTransition(label = "komo_bob")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "komo_y"
        )
        value
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDesc }
    ) {
        val unit = this.size.minDimension / 120f
        val strokeWidth = 3.6f * unit
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shadowOffset = 4f * unit

        // Ground shadow oval (stays grounded while Komo gently bobs)
        drawOval(
            color = InkPurple.copy(alpha = 0.16f),
            topLeft = Offset(24f * unit, 102f * unit),
            size = Size(72f * unit, 11f * unit)
        )

        translate(top = bobOffset * unit) {
            val headTilt = when (pose) {
                KomoPose.THINKING -> -10f
                KomoPose.TRY_AGAIN -> 12f
                KomoPose.CHEERING -> -4f
                else -> 0f
            }
            val bodyDrop = if (pose == KomoPose.TRY_AGAIN) 5f * unit else 0f

            // 1. Short stubby tail on the left
            val tailPath = Path().apply {
                moveTo(35f * unit, (74f * unit) + bodyDrop)
                cubicTo(
                    16f * unit, (74f * unit) + bodyDrop,
                    12f * unit, (88f * unit) + bodyDrop,
                    20f * unit, (92f * unit) + bodyDrop
                )
                cubicTo(
                    28f * unit, (95f * unit) + bodyDrop,
                    36f * unit, (88f * unit) + bodyDrop,
                    40f * unit, (86f * unit) + bodyDrop
                )
                close()
            }
            drawPathWithHardShadow(tailPath, KomoGreen, stroke, shadowOffset)

            // 2. Orange spiky crest along back & tail
            val spikes = listOf(
                Triple(22f, 75f, 17f),
                Triple(31f, 65f, 24f),
                Triple(36f, 52f, 28f),
                Triple(42f, 38f, 33f)
            )
            spikes.forEach { (baseX, baseY, tipX) ->
                val spike = Path().apply {
                    moveTo(baseX * unit, (baseY * unit) + bodyDrop)
                    lineTo(tipX * unit, ((baseY - 7f) * unit) + bodyDrop)
                    lineTo((baseX + 8f) * unit, ((baseY - 4f) * unit) + bodyDrop)
                    close()
                }
                drawPath(spike, color = KomoOrange)
                drawPath(spike, color = InkPurple, style = stroke)
            }

            // 3. Stubby feet
            drawRoundedLimb(
                topLeft = Offset(40f * unit, 88f * unit),
                size = Size(16f * unit, 15f * unit),
                radius = 7f * unit,
                color = KomoGreen,
                stroke = stroke,
                shadowOffset = shadowOffset * 0.6f
            )
            drawRoundedLimb(
                topLeft = Offset(66f * unit, 88f * unit),
                size = Size(16f * unit, 15f * unit),
                radius = 7f * unit,
                color = KomoGreen,
                stroke = stroke,
                shadowOffset = shadowOffset * 0.6f
            )

            // 4. Chubby rounded body
            val bodyTop = 48f * unit + bodyDrop
            val bodySize = Size(52f * unit, 48f * unit)
            val bodyPos = Offset(34f * unit, bodyTop)
            // Hard offset shadow
            drawRoundRect(
                color = InkPurple,
                topLeft = Offset(bodyPos.x + shadowOffset, bodyPos.y + shadowOffset),
                size = bodySize,
                cornerRadius = CornerRadius(24f * unit, 24f * unit)
            )
            drawRoundRect(
                color = KomoGreen,
                topLeft = bodyPos,
                size = bodySize,
                cornerRadius = CornerRadius(24f * unit, 24f * unit)
            )
            // Soft butter belly patch (decorative chest shape, NOT a face)
            drawOval(
                color = PastelButter,
                topLeft = Offset(46f * unit, bodyTop + 14f * unit),
                size = Size(30f * unit, 28f * unit)
            )
            drawRoundRect(
                color = InkPurple,
                topLeft = bodyPos,
                size = bodySize,
                cornerRadius = CornerRadius(24f * unit, 24f * unit),
                style = stroke
            )

            // 5. Expressive arms based on pose
            when (pose) {
                KomoPose.CHEERING -> {
                    rotate(degrees = -42f, pivot = Offset(38f * unit, 58f * unit)) {
                        drawRoundedLimb(Offset(20f * unit, 52f * unit), Size(22f * unit, 12f * unit), 6f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    rotate(degrees = 42f, pivot = Offset(82f * unit, 58f * unit)) {
                        drawRoundedLimb(Offset(78f * unit, 52f * unit), Size(22f * unit, 12f * unit), 6f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    // Celebratory star sparkles above arms
                    drawSparkle(Offset(18f * unit, 26f * unit), 6f * unit, SunYellow, InkPurple, 2.2f * unit)
                    drawSparkle(Offset(102f * unit, 24f * unit), 7f * unit, SunYellow, InkPurple, 2.2f * unit)
                }
                KomoPose.WAVING -> {
                    rotate(degrees = 18f, pivot = Offset(38f * unit, 64f * unit)) {
                        drawRoundedLimb(Offset(23f * unit, 62f * unit), Size(18f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    rotate(degrees = -48f, pivot = Offset(83f * unit, 58f * unit)) {
                        drawRoundedLimb(Offset(79f * unit, 52f * unit), Size(23f * unit, 12f * unit), 6f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                }
                KomoPose.THINKING -> {
                    rotate(degrees = 20f, pivot = Offset(38f * unit, 64f * unit)) {
                        drawRoundedLimb(Offset(23f * unit, 62f * unit), Size(18f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    // Hand raised to chin
                    rotate(degrees = -65f, pivot = Offset(78f * unit, 62f * unit)) {
                        drawRoundedLimb(Offset(72f * unit, 55f * unit), Size(20f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    // Floating thought bubble dot
                    drawCircle(color = SunYellow, radius = 4f * unit, center = Offset(98f * unit, 26f * unit))
                    drawCircle(color = InkPurple, radius = 4f * unit, center = Offset(98f * unit, 26f * unit), style = Stroke(2.2f * unit))
                }
                KomoPose.TRY_AGAIN -> {
                    rotate(degrees = -28f, pivot = Offset(38f * unit, 68f * unit)) {
                        drawRoundedLimb(Offset(25f * unit, 66f * unit), Size(18f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    rotate(degrees = 28f, pivot = Offset(82f * unit, 68f * unit)) {
                        drawRoundedLimb(Offset(78f * unit, 66f * unit), Size(18f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                }
                KomoPose.IDLE -> {
                    rotate(degrees = 22f, pivot = Offset(38f * unit, 64f * unit)) {
                        drawRoundedLimb(Offset(23f * unit, 62f * unit), Size(18f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                    rotate(degrees = -22f, pivot = Offset(82f * unit, 64f * unit)) {
                        drawRoundedLimb(Offset(79f * unit, 62f * unit), Size(18f * unit, 11f * unit), 5.5f * unit, KomoGreen, stroke, shadowOffset * 0.5f)
                    }
                }
            }

            // 6. Smooth, BLANK, FACELESS rounded komodo head (NO eyes, NO mouth, NO nose!)
            rotate(degrees = headTilt, pivot = Offset(60f * unit, 44f * unit + bodyDrop)) {
                val headPos = Offset(40f * unit, 18f * unit + bodyDrop)
                val headSize = Size(48f * unit, 34f * unit)
                val headCorner = CornerRadius(18f * unit, 18f * unit)

                // Small orange crest bump on top of head
                val topSpike = Path().apply {
                    moveTo(50f * unit, 19f * unit + bodyDrop)
                    lineTo(55f * unit, 10f * unit + bodyDrop)
                    lineTo(62f * unit, 18f * unit + bodyDrop)
                    close()
                }
                drawPath(topSpike, color = KomoOrange)
                drawPath(topSpike, color = InkPurple, style = stroke)

                // Hard shadow behind head
                drawRoundRect(
                    color = InkPurple,
                    topLeft = Offset(headPos.x + shadowOffset * 0.8f, headPos.y + shadowOffset * 0.8f),
                    size = headSize,
                    cornerRadius = headCorner
                )
                // Smooth blank head fill
                drawRoundRect(
                    color = KomoGreen,
                    topLeft = headPos,
                    size = headSize,
                    cornerRadius = headCorner
                )
                // Head outline
                drawRoundRect(
                    color = InkPurple,
                    topLeft = headPos,
                    size = headSize,
                    cornerRadius = headCorner,
                    style = stroke
                )
            }
        }
    }
}

private fun DrawScope.drawPathWithHardShadow(
    path: Path,
    fillColor: Color,
    stroke: Stroke,
    shadowOffset: Float
) {
    translate(left = shadowOffset, top = shadowOffset) {
        drawPath(path, color = InkPurple)
    }
    drawPath(path, color = fillColor)
    drawPath(path, color = InkPurple, style = stroke)
}

private fun DrawScope.drawRoundedLimb(
    topLeft: Offset,
    size: Size,
    radius: Float,
    color: Color,
    stroke: Stroke,
    shadowOffset: Float
) {
    val corner = CornerRadius(radius, radius)
    drawRoundRect(
        color = InkPurple,
        topLeft = Offset(topLeft.x + shadowOffset, topLeft.y + shadowOffset),
        size = size,
        cornerRadius = corner
    )
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = size,
        cornerRadius = corner
    )
    drawRoundRect(
        color = InkPurple,
        topLeft = topLeft,
        size = size,
        cornerRadius = corner,
        style = stroke
    )
}

private fun DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    fillColor: Color,
    outlineColor: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.35f, center.y - radius * 0.35f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.35f, center.y + radius * 0.35f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.35f, center.y + radius * 0.35f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.35f, center.y - radius * 0.35f)
        close()
    }
    drawPath(path, color = fillColor)
    drawPath(path, color = outlineColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
}
