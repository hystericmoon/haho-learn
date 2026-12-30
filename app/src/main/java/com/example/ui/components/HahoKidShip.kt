package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * One rendered sea, with the numbers its camera was set up with (docs/sea/ship.py). All in picture
 * units. The rim is the front edge of the hull, cut out so it can be drawn over Haho's boots.
 */
private class SeaPicture(
    @DrawableRes val scene: Int,
    @DrawableRes val rim: Int,
    val width: Float,
    val height: Float,
    val kidX: Float,
    val kidFeetY: Float,
    val kidScale: Float,
    val rimLeft: Float,
    val rimTop: Float,
    val rimWidth: Float,
    val rimHeight: Float,
    val shipCenterX: Float,
    val hullBottomY: Float,
    /** Picture edge that may be cut off when the ship should sit as far left as it can. */
    val spareLeft: Float,
    val skyTop: Color
)

private val WideSea = SeaPicture(
    R.drawable.sea_ship_wide, R.drawable.sea_ship_wide_rim, 1024f, 696f,
    kidX = 312f, kidFeetY = 574f, kidScale = 0.8704f,
    rimLeft = 152f, rimTop = 536f, rimWidth = 268f, rimHeight = 48f,
    shipCenterX = 366f, hullBottomY = 676f, spareLeft = 122f, skyTop = Color(0xFF82CFE8)
)
private val TallSea = SeaPicture(
    R.drawable.sea_ship_tall, R.drawable.sea_ship_tall_rim, 411f, 891f,
    kidX = 176f, kidFeetY = 668f, kidScale = 0.6208f,
    rimLeft = 62f, rimTop = 640f, rimWidth = 192f, rimHeight = 36f,
    shipCenterX = 217f, hullBottomY = 742f, spareLeft = 0f, skyTop = Color(0xFF7CCDE9)
)

/** A little bigger than the screen, so the rocking never shows an edge. */
private const val OVERSCAN = 1.03f
private const val KID_HEAD_TOP = 386f
private const val HOP_HEIGHT = 34f

/** Where the page's own things are, in px from the top of the window. Read while drawing, never while composing. */
class SeaPlacement {
    /** Nothing covers the picture below this line: Haho's head goes under it. */
    val clearFrom = mutableFloatStateOf(0f)
    /** The buttons at the foot start here: the hull should reach them. 0 = no buttons over the ship. */
    val footFrom = mutableFloatStateOf(0f)
    internal val seaTop = mutableFloatStateOf(0f)
}

/**
 * Hari Ini's sea with Haho as captain, filling its space. He stands behind the front rim, never on
 * the water, and hops when tapped. One slow rocking of the whole picture is the only animation.
 */
@Composable
fun HahoKidShip(
    look: HahoKidLook,
    contentDesc: String,
    modifier: Modifier = Modifier,
    besideCard: Boolean = false,
    placement: SeaPlacement = remember { SeaPlacement() }
) {
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val hop = remember { Animatable(0f) }
    val rock = if (reducedMotion) null else rememberInfiniteTransition(label = "sea").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 6400, easing = LinearEasing)),
        label = "sea_rock"
    )

    BoxWithConstraints(modifier.clipToBounds()) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        if (!(w > 0f && h > 0f)) return@BoxWithConstraints
        val sea = if (w / h >= 0.7f) WideSea else TallSea
        val fit = maxOf(w / sea.width, h / sea.height) * OVERSCAN
        val scene = rememberPicture(sea.scene, neededWidth = sea.width * fit)
        val rim = rememberPicture(sea.rim, neededWidth = sea.rimWidth * fit)
        val kidFit = sea.kidScale * fit
        val kid = remember(look, kidFit) { shadedKid(look, kidFit) }

        Box(
            Modifier
                .fillMaxSize()
                .onPlaced { placement.seaTop.floatValue = it.positionInRoot().y }
                .background(sea.skyTop)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (!reducedMotion) {
                        scope.launch {
                            hop.animateTo(1f, tween(170))
                            hop.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                        }
                    }
                }
                .semantics { contentDescription = contentDesc }
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val turn = (rock?.value ?: 0f) * 2.0 * PI
                        translationY = (sin(turn) * 3.0).toFloat() * this.density
                        rotationZ = (cos(turn) * 0.3).toFloat()
                    }
            ) {
                val at = seaOffset(sea, fit, size, besideCard, placement, slack = 8.dp.toPx())
                drawPicture(scene, at.x, at.y, sea.width * fit, sea.height * fit)
                drawImage(
                    image = kid,
                    topLeft = Offset(
                        at.x + sea.kidX * fit + KID_BOX.left * kidFit,
                        at.y + (sea.kidFeetY - hop.value * HOP_HEIGHT * sea.kidScale) * fit + KID_BOX.top * kidFit
                    )
                )
                drawPicture(
                    rim, at.x + sea.rimLeft * fit, at.y + sea.rimTop * fit, sea.rimWidth * fit, sea.rimHeight * fit
                )
            }
        }
    }
}

/** Where the picture's top left corner goes, so Haho is clear of the card and the ship of the buttons. */
private fun seaOffset(
    sea: SeaPicture,
    fit: Float,
    size: Size,
    besideCard: Boolean,
    placement: SeaPlacement,
    slack: Float
): Offset {
    val minX = size.width - sea.width * fit
    val x = if (besideCard) -sea.spareLeft * fit else size.width / 2 - sea.shipCenterX * fit
    val minY = size.height - sea.height * fit + slack
    val seaTop = placement.seaTop.floatValue
    val headClear = placement.clearFrom.floatValue - seaTop + slack - (sea.kidFeetY - KID_HEAD_TOP * sea.kidScale) * fit
    val foot = placement.footFrom.floatValue
    val hullDown = if (foot > 0f) foot - seaTop + slack * 2 - sea.hullBottomY * fit else minY
    // Above the picture there is plain sky colour, so it may slide down a little to free his head.
    val lowest = maxOf(minY, size.height * 0.2f)
    return Offset(x.coerceIn(minOf(minX, 0f), 0f), maxOf(headClear, hullDown).coerceIn(minY, lowest))
}

private fun DrawScope.drawPicture(image: ImageBitmap, x: Float, y: Float, width: Float, height: Float) {
    withTransform({
        translate(x, y)
        scale(width / image.width, height / image.height, Offset.Zero)
    }) { drawImage(image, dstOffset = IntOffset.Zero, dstSize = IntSize(image.width, image.height), filterQuality = FilterQuality.Medium) }
}

/** Loads at half size where the screen cannot show more, or where memory is scarce. */
@Composable
private fun rememberPicture(@DrawableRes id: Int, neededWidth: Float): ImageBitmap {
    val context = LocalContext.current
    val need = neededWidth.roundToInt()
    return remember(id, need) {
        val options = BitmapFactory.Options().apply { inScaled = false; inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, id, options)
        val lowMemory = (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
        options.inSampleSize = if (lowMemory || options.outWidth >= need * 1.8f) 2 else 1
        options.inJustDecodeBounds = false
        BitmapFactory.decodeResource(context.resources, id, options).asImageBitmap()
    }
}

/** Every pose fits in here, the sad one with its cloud too. */
private val KID_BOX = kidFullBox(KidPose.SAD)

/**
 * Haho with soft light on him: a shade on the side away from the sun and a warm edge towards it. Drawn
 * once into a picture, so an old tablet never has to blur while something moves.
 */
private fun shadedKid(look: HahoKidLook, fit: Float): ImageBitmap {
    val bitmap = Bitmap.createBitmap(
        ceil(KID_BOX.width * fit).toInt(), ceil(KID_BOX.height * fit).toInt(), Bitmap.Config.ARGB_8888
    )
    val image = bitmap.asImageBitmap()
    CanvasDrawScope().draw(
        Density(1f), LayoutDirection.Ltr, Canvas(image), Size(image.width.toFloat(), image.height.toFloat())
    ) {
        withTransform({
            scale(fit, fit, Offset.Zero)
            translate(-KID_BOX.left, -KID_BOX.top)
        }) { drawKidOps(kidFigure(look)) }
    }
    val shape = bitmap.extractAlpha()
    val onKid = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
    val cutOut = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }

    /** Colours only the edge that a copy of his shape, moved by [dx], [dy] and softened, leaves bare. */
    fun edge(dx: Float, dy: Float, softness: Float, color: Color) {
        val edge = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(edge)
        canvas.drawBitmap(shape, 0f, 0f, Paint().apply { this.color = color.toArgb() })
        val shift = IntArray(2)
        val soft = shape.extractAlpha(
            Paint().apply { maskFilter = BlurMaskFilter((softness * fit).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL) },
            shift
        )
        canvas.drawBitmap(soft, shift[0] + dx * fit, shift[1] + dy * fit, cutOut)
        android.graphics.Canvas(bitmap).drawBitmap(edge, 0f, 0f, onKid)
        soft.recycle()
        edge.recycle()
    }
    edge(dx = -10.8f, dy = -8.4f, softness = 6.5f, color = KidShade)
    edge(dx = 6f, dy = 6f, softness = 5f, color = KidSunEdge)
    shape.recycle()
    return image
}

private val KidShade = Color(0x573B1D4A)
private val KidSunEdge = Color(0x52FFF3CF)
