package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.example.R
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

/**
 * Learning buddies for Haho Learn: folded paper & 3D clay toys, plus the Haho boy.
 * The boy is allowed. Hard rule: no eyes, mouths, noses, or facial features on anyone.
 * IDs ("boat", "plane", "rocket") stay unchanged so saved child profiles keep working seamlessly.
 */
enum class PaperBuddy(val id: String, val label: String, @DrawableRes val clayRes: Int?) {
    ORIGAMI_BOAT("boat", "Kapal Komo", R.drawable.clay_buddy_komo),
    PAPER_AIRPLANE("plane", "Bola Kaca", R.drawable.clay_buddy_bola),
    CRAYON_ROCKET("rocket", "Sedotan Ceria", R.drawable.clay_buddy_sedotan),

    /** The Haho boy, drawn in code from the child's [HahoKidLook]. Keep last. */
    HAHO_KID("haho", "Teman Haho", clayRes = null);

    companion object {
        fun fromId(id: String?): PaperBuddy = entries.firstOrNull { it.id == id } ?: ORIGAMI_BOAT
    }
}

@Composable
internal fun isReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

/** The buddy's picture: the boy in his current look, or the bundled clay toy. */
@Composable
fun BuddyImage(
    buddy: PaperBuddy,
    look: HahoKidLook,
    modifier: Modifier = Modifier,
    contentDescription: String? = buddy.label
) {
    val clayRes = buddy.clayRes
    if (clayRes == null) {
        HahoKid(look = look, modifier = modifier, crop = KidCrop.FULL, contentDesc = contentDescription)
    } else {
        Image(
            painter = painterResource(id = clayRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    }
}

@Composable
fun PaperCraftBuddy(
    buddy: PaperBuddy,
    pose: KomoPose = KomoPose.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    animate: Boolean = false,
    contentDesc: String = buddy.label,
    look: HahoKidLook = HahoKidLook()
) {
    if (buddy == PaperBuddy.HAHO_KID) {
        HahoKid(look = look, modifier = modifier.size(size), contentDesc = contentDesc)
        return
    }

    val reducedMotion = isReducedMotionEnabled()
    val bobOffset = if (animate && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "buddy_bob")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = -4.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "buddy_y"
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
        when (buddy) {
            PaperBuddy.ORIGAMI_BOAT -> drawOrigamiBoat(u, pose, bobOffset)
            PaperBuddy.PAPER_AIRPLANE -> drawPaperAirplane(u, pose, bobOffset)
            PaperBuddy.CRAYON_ROCKET -> drawCrayonRocket(u, pose, bobOffset)
            PaperBuddy.HAHO_KID -> Unit // handled above
        }
    }
}

private fun DrawScope.drawOrigamiBoat(u: Float, pose: KomoPose, bobOffset: Float) {
    val stroke = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tilt = poseTilt(pose)

    // Sunlit aqua ripple lines beneath the origami boat
    drawLine(
        color = AquaPrimary.copy(alpha = 0.72f),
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

            val sailShadow = Path().apply {
                moveTo(60f * u, 24f * u)
                lineTo(82f * u, 68f * u)
                lineTo(60f * u, 68f * u)
                close()
            }
            drawPath(sailShadow, color = PeriwinkleBlue.copy(alpha = 0.22f))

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

            val hull = Path().apply {
                moveTo(16f * u, 58f * u)
                lineTo(60f * u, 70f * u)
                lineTo(104f * u, 58f * u)
                lineTo(90f * u, 88f * u)
                lineTo(30f * u, 88f * u)
                close()
            }
            drawPath(hull, color = SurfaceWhite)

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
        drawPoseSparks(u, pose)
    }
}

private fun DrawScope.drawPaperAirplane(u: Float, pose: KomoPose, bobOffset: Float) {
    val stroke = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tilt = poseTilt(pose)

    // Dashed ink flight arc trail
    val trail = Path().apply {
        moveTo(12f * u, 96f * u)
        quadraticTo(28f * u, 84f * u, 36f * u, 74f * u)
    }
    drawPath(
        path = trail,
        color = PeriwinkleBlue.copy(alpha = 0.65f),
        style = Stroke(
            width = 2.5f * u,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * u, 6f * u))
        )
    )

    translate(top = bobOffset * u) {
        rotate(degrees = tilt, pivot = Offset(62f * u, 58f * u)) {
            // Top wing (crisp white paper with coral crayon trim)
            val upperWing = Path().apply {
                moveTo(18f * u, 52f * u)
                lineTo(104f * u, 32f * u)
                lineTo(54f * u, 62f * u)
                close()
            }
            drawPath(upperWing, color = SurfaceWhite)

            val wingTrim = Path().apply {
                moveTo(28f * u, 50f * u)
                lineTo(86f * u, 36f * u)
                lineTo(66f * u, 48f * u)
                close()
            }
            drawPath(wingTrim, color = TerracottaCoral)
            drawPath(upperWing, color = InkNavy, style = stroke)

            // Center fuselage fold shadow (Aqua)
            val centerFold = Path().apply {
                moveTo(104f * u, 32f * u)
                lineTo(54f * u, 62f * u)
                lineTo(58f * u, 82f * u)
                close()
            }
            drawPath(centerFold, color = AquaPrimary)
            drawPath(centerFold, color = InkNavy, style = stroke)

            // Lower wing (Sunny Yellow or Seafoam)
            val lowerWing = Path().apply {
                moveTo(104f * u, 32f * u)
                lineTo(58f * u, 66f * u)
                lineTo(86f * u, 84f * u)
                close()
            }
            drawPath(lowerWing, color = if (pose == KomoPose.CHEERING) SunnyYellow else AquaSeafoam)
            drawPath(lowerWing, color = InkNavy, style = stroke)
        }
        drawPoseSparks(u, pose)
    }
}

private fun DrawScope.drawCrayonRocket(u: Float, pose: KomoPose, bobOffset: Float) {
    val stroke = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tilt = poseTilt(pose) * 0.8f

    // Geometric paper-cut cloud puffs beneath the crayon rocket
    drawCircle(color = BlushPeach.copy(alpha = 0.7f), radius = 8f * u, center = Offset(44f * u, 102f * u))
    drawCircle(color = BlushPeach.copy(alpha = 0.7f), radius = 8f * u, center = Offset(76f * u, 102f * u))
    drawCircle(color = SurfaceWhite, radius = 10f * u, center = Offset(60f * u, 100f * u))
    drawCircle(color = InkNavy, radius = 10f * u, center = Offset(60f * u, 100f * u), style = Stroke(1.8f * u))

    translate(top = bobOffset * u) {
        rotate(degrees = tilt, pivot = Offset(60f * u, 60f * u)) {
            // Left & right folded cardstock fins
            val leftFin = Path().apply {
                moveTo(45f * u, 66f * u)
                lineTo(31f * u, 86f * u)
                lineTo(45f * u, 84f * u)
                close()
            }
            val rightFin = Path().apply {
                moveTo(75f * u, 66f * u)
                lineTo(89f * u, 86f * u)
                lineTo(75f * u, 84f * u)
                close()
            }
            drawPath(leftFin, color = TerracottaCoral)
            drawPath(leftFin, color = InkNavy, style = stroke)
            drawPath(rightFin, color = TerracottaCoral)
            drawPath(rightFin, color = InkNavy, style = stroke)

            // Crayon body (Sunny Yellow / Tangerine wax stick)
            val bodyColor = if (pose == KomoPose.TRY_AGAIN) MarigoldAmber else SunnyYellow
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(45f * u, 38f * u),
                size = Size(30f * u, 50f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            // Crayon paper wrapper stripes (top & bottom bands)
            drawRect(
                color = BunkyTangerine,
                topLeft = Offset(45f * u, 44f * u),
                size = Size(30f * u, 6f * u)
            )
            drawRect(
                color = BunkyTangerine,
                topLeft = Offset(45f * u, 76f * u),
                size = Size(30f * u, 6f * u)
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(45f * u, 38f * u),
                size = Size(30f * u, 50f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u),
                style = stroke
            )

            // Geometric star emblem on wrapper (purely geometric, NO face!)
            drawPaperStar(Offset(60f * u, 63f * u), 7f * u, SurfaceWhite, InkNavy, 1.8f * u)

            // Conical wax-crayon nose tip (Periwinkle Blue)
            val tip = Path().apply {
                moveTo(60f * u, 16f * u)
                lineTo(74f * u, 38f * u)
                lineTo(46f * u, 38f * u)
                close()
            }
            drawPath(tip, color = PeriwinkleBlue)
            drawPath(tip, color = InkNavy, style = stroke)
        }
        drawPoseSparks(u, pose)
    }
}

private fun poseTilt(pose: KomoPose): Float = when (pose) {
    KomoPose.CHEERING -> -7f
    KomoPose.THINKING -> 6f
    KomoPose.TRY_AGAIN -> -5f
    KomoPose.WAVING -> -3f
    KomoPose.IDLE -> 0f
}

private fun DrawScope.drawPoseSparks(u: Float, pose: KomoPose) {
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

internal fun DrawScope.drawPaperStar(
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
