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
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

enum class KomoPose {
    IDLE,
    WAVING,
    CHEERING,
    THINKING,
    TRY_AGAIN
}

/**
 * 100% INANIMATE brand emblem ("Perahu Kertas Komo" — folded origami paper boat & geometric sparks).
 * Strictly ZERO animals, ZERO humans, ZERO eyes, ZERO faces — compliant with Salafus Saleh guidelines
 * and matched to our Exploring Prespa + Bunky studio aesthetic.
 */
@Composable
fun KomoMascot(
    pose: KomoPose = KomoPose.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    animate: Boolean = false,
    contentDesc: String = "Perahu Kertas Komo"
) {
    val bobOffset = if (animate) {
        val transition = rememberInfiniteTransition(label = "boat_bob")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = -4.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "boat_y"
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
        val u = this.size.minDimension / 120f
        val stroke = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tilt = when (pose) {
            KomoPose.CHEERING -> -7f
            KomoPose.THINKING -> 6f
            KomoPose.TRY_AGAIN -> -5f
            KomoPose.WAVING -> -3f
            KomoPose.IDLE -> 0f
        }

        // Calm sunlit aqua water ripple lines beneath the origami boat
        drawLine(
            color = AquaPrimary.copy(alpha = 0.7f),
            start = Offset(22f * u, 96f * u),
            end = Offset(98f * u, 96f * u),
            strokeWidth = 3.2f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = AquaPrimary.copy(alpha = 0.45f),
            start = Offset(34f * u, 104f * u),
            end = Offset(86f * u, 104f * u),
            strokeWidth = 2.6f * u,
            cap = StrokeCap.Round
        )

        translate(top = bobOffset * u) {
            rotate(degrees = tilt, pivot = Offset(60f * u, 68f * u)) {
                // 1. Center folded origami sail (sunny yellow / crisp white)
                val sailFill = when (pose) {
                    KomoPose.CHEERING -> SunnyYellow
                    KomoPose.TRY_AGAIN -> MarigoldAmber
                    else -> SurfaceWhite
                }
                val centerSail = Path().apply {
                    moveTo(60f * u, 24f * u)
                    lineTo(82f * u, 68f * u)
                    lineTo(38f * u, 68f * u)
                    close()
                }
                drawPath(centerSail, color = sailFill)
                drawPath(centerSail, color = InkNavy, style = stroke)

                // Inner fold crease shading on right half of sail
                val sailShadow = Path().apply {
                    moveTo(60f * u, 24f * u)
                    lineTo(82f * u, 68f * u)
                    lineTo(60f * u, 68f * u)
                    close()
                }
                drawPath(sailShadow, color = PeriwinkleBlue.copy(alpha = 0.22f))

                // 2. Left & right origami side wings (Periwinkle Blue)
                val leftWing = Path().apply {
                    moveTo(16f * u, 58f * u)
                    lineTo(44f * u, 68f * u)
                    lineTo(28f * u, 88f * u)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(104f * u, 58f * u)
                    lineTo(76f * u, 68f * u)
                    lineTo(92f * u, 88f * u)
                    close()
                }
                drawPath(leftWing, color = PeriwinkleBlue)
                drawPath(leftWing, color = InkNavy, style = stroke)
                drawPath(rightWing, color = PeriwinkleBlue)
                drawPath(rightWing, color = InkNavy, style = stroke)

                // 3. Main front origami hull (Crisp White or Terracotta accent)
                val hull = Path().apply {
                    moveTo(16f * u, 58f * u)
                    lineTo(60f * u, 70f * u)
                    lineTo(104f * u, 58f * u)
                    lineTo(90f * u, 88f * u)
                    lineTo(30f * u, 88f * u)
                    close()
                }
                drawPath(hull, color = SurfaceWhite)
                drawPath(hull, color = InkNavy, style = stroke)

                // Colored keel accent stripe along lower hull
                val keel = Path().apply {
                    moveTo(27f * u, 79f * u)
                    lineTo(93f * u, 79f * u)
                    lineTo(90f * u, 88f * u)
                    lineTo(30f * u, 88f * u)
                    close()
                }
                val keelColor = when (pose) {
                    KomoPose.CHEERING -> BunkyTangerine
                    KomoPose.TRY_AGAIN -> TerracottaCoral
                    else -> MarigoldAmber
                }
                drawPath(keel, color = keelColor)
                drawPath(hull, color = InkNavy, style = stroke)
            }

            // 4. Pose-specific purely geometric paper-cut accents (NO faces/eyes!)
            when (pose) {
                KomoPose.CHEERING -> {
                    drawPaperStar(Offset(24f * u, 28f * u), 8f * u, MarigoldAmber, InkNavy, 1.8f * u)
                    drawPaperStar(Offset(96f * u, 24f * u), 9.5f * u, BunkyTangerine, InkNavy, 1.8f * u)
                    drawCircle(color = PeriwinkleBlue, radius = 4f * u, center = Offset(40f * u, 16f * u))
                    drawCircle(color = TerracottaCoral, radius = 3.5f * u, center = Offset(82f * u, 14f * u))
                }
                KomoPose.WAVING -> {
                    drawPaperStar(Offset(94f * u, 28f * u), 7f * u, SunnyYellow, InkNavy, 1.8f * u)
                    drawCircle(color = ChartreuseLime, radius = 4f * u, center = Offset(26f * u, 30f * u))
                }
                KomoPose.THINKING -> {
                    drawCircle(color = SunnyYellow, radius = 5f * u, center = Offset(94f * u, 24f * u))
                    drawCircle(color = InkNavy, radius = 5f * u, center = Offset(94f * u, 24f * u), style = Stroke(1.8f * u))
                    drawCircle(color = AquaPrimary, radius = 3.2f * u, center = Offset(83f * u, 34f * u))
                }
                KomoPose.TRY_AGAIN -> {
                    drawPaperStar(Offset(92f * u, 28f * u), 6.5f * u, MarigoldAmber, InkNavy, 1.6f * u)
                }
                KomoPose.IDLE -> Unit
            }
        }
    }
}

private fun DrawScope.drawPaperStar(
    center: Offset,
    radius: Float,
    fillColor: Color,
    outlineColor: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.34f, center.y - radius * 0.34f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.34f, center.y + radius * 0.34f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.34f, center.y + radius * 0.34f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.34f, center.y - radius * 0.34f)
        close()
    }
    drawPath(path, color = fillColor)
    drawPath(path, color = outlineColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
}
