package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/** One loose layer of the sea and where it goes, in picture units. */
internal class SeaLayer(@DrawableRes val image: Int, val left: Float, val top: Float, val width: Float, val height: Float)

/**
 * One rendered sea in loose layers, with the numbers its camera was set up with
 * (docs/hari-ini/layers.py and cutlayers.py). All in picture units.
 */
internal class SeaPicture(
    val width: Float,
    val height: Float,
    val kidX: Float,
    val kidFeetY: Float,
    val kidScale: Float,
    val shipCenterX: Float,
    val hullBottomY: Float,
    /** Picture edge that may be cut off when the ship should sit as far left as it can. */
    val spareLeft: Float,
    val skyTop: Color,
    val sea: SeaLayer,
    /** Three clouds; each drifts a little to and fro. */
    val clouds: List<SeaLayer>,
    val ship: SeaLayer,
    /** The front edge of the hull, drawn over Haho's shoes: he stands in the ship. */
    val rim: SeaLayer,
    /** The sea in front of the hull, so the ship lies in the water. */
    val water: SeaLayer,
    /** Middle and size of the glints on the water. */
    val glints: List<Triple<Float, Float, Float>>
)

private val WideSea = SeaPicture(
    1024f, 696f, kidX = 312f, kidFeetY = 574f, kidScale = 0.8704f,
    shipCenterX = 366f, hullBottomY = 676f, spareLeft = 84f, skyTop = Color(0xFF82CFE8),
    sea = SeaLayer(R.drawable.sea_wide_bg, 0f, 0f, 1024f, 696f),
    clouds = listOf(
        SeaLayer(R.drawable.sea_wide_cloud1, 476.9f, 50.6f, 193.1f, 75.6f),
        SeaLayer(R.drawable.sea_wide_cloud2, 0f, 108.8f, 120f, 64.4f),
        SeaLayer(R.drawable.sea_wide_cloud3, 905f, 112.5f, 118.8f, 53.8f)
    ),
    ship = SeaLayer(R.drawable.sea_wide_ship, 132.5f, 105f, 480.6f, 591f),
    rim = SeaLayer(R.drawable.sea_wide_rim, 198.8f, 552.5f, 226.2f, 37.5f),
    water = SeaLayer(R.drawable.sea_wide_water, 0f, 633.8f, 1024f, 62.2f),
    glints = listOf(
        Triple(116f, 420f, 11f), Triple(640f, 470f, 10f), Triple(104f, 560f, 13f),
        Triple(700f, 372f, 9f), Triple(664f, 590f, 13f), Triple(150f, 330f, 8f)
    )
)
private val TallSea = SeaPicture(
    411f, 891f, kidX = 176f, kidFeetY = 668f, kidScale = 0.6208f,
    shipCenterX = 217f, hullBottomY = 742f, spareLeft = 0f, skyTop = Color(0xFF7CCDE9),
    sea = SeaLayer(R.drawable.sea_tall_bg, 0f, 0f, 411f, 891f),
    clouds = listOf(
        SeaLayer(R.drawable.sea_tall_cloud1, 238f, 77f, 166.5f, 70f),
        SeaLayer(R.drawable.sea_tall_cloud2, 75.5f, 13f, 137.5f, 52f),
        SeaLayer(R.drawable.sea_tall_cloud3, 0f, 148f, 121.5f, 52.5f)
    ),
    ship = SeaLayer(R.drawable.sea_tall_ship, 48f, 333.5f, 343f, 427.5f),
    rim = SeaLayer(R.drawable.sea_tall_rim, 95f, 646.5f, 162f, 37.5f),
    water = SeaLayer(R.drawable.sea_tall_water, 0f, 711f, 411f, 70.5f),
    glints = listOf(
        Triple(28f, 554f, 6.5f), Triple(372f, 646f, 6f), Triple(48f, 708f, 7.5f),
        Triple(324f, 758f, 5.5f), Triple(62f, 602f, 4.5f), Triple(397f, 565f, 5f)
    )
)

private const val KID_HEAD_TOP = 354f
private const val HOP_HEIGHT = 48f
private const val HOP_MILLIS = 900
/** The sea rests after this long without a touch, which also saves the battery. */
private const val REST_AFTER_SECONDS = 30f

/** Where the page's own things are, in px from the top of the window. Read while drawing, never while composing. */
class SeaPlacement {
    /** Nothing covers the picture below this line: Haho's head goes under it. */
    val clearFrom = mutableFloatStateOf(0f)
    /** The buttons at the foot start here: the hull should reach them. 0 = no buttons over the ship. */
    val footFrom = mutableFloatStateOf(0f)
    internal val woken = mutableIntStateOf(0)
    internal val seaTop = mutableFloatStateOf(0f)
    internal val seaLeft = mutableFloatStateOf(0f)
    internal val frame = mutableStateOf<SeaFrame?>(null)

    /** Call on any touch: the resting sea starts to move again. */
    fun wake() {
        woken.intValue++
    }

    /** Middle of Haho's soles, in px from the window's top left. Null until the sea is laid out. Read while placing or drawing. */
    fun kidFeet(): Offset? {
        val f = frame.value ?: return null
        val at = seaOffset(f, this)
        return Offset(seaLeft.floatValue + at.x + f.sea.kidX * f.fit, seaTop.floatValue + at.y + f.sea.kidFeetY * f.fit)
    }

    /** Px for one unit of Haho. He is about 390 units tall. */
    fun kidUnit(): Float = frame.value?.let { it.sea.kidScale * it.fit } ?: 0f
}

/** How the picture is fitted in the space it got. */
internal class SeaFrame(val sea: SeaPicture, val fit: Float, val size: Size, val besideCard: Boolean, val slack: Float, val sheetCorner: Float)

/**
 * Hari Ini's sea with Haho as captain, filling its space. He stands behind the front rim, never on
 * the water, and hops when tapped. One clock moves everything that moves: only position, tilt and
 * transparency change, so nothing is ever redrawn for it. It rests after half a minute, and never
 * starts when the device is set to less motion.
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Seconds into the hop, below zero while he stands.
    val hop = remember { Animatable(-1f) }
    val time = remember { mutableFloatStateOf(0f) }
    val swing = remember { mutableFloatStateOf(0f) }
    if (!reducedMotion) {
        LaunchedEffect(placement.woken.intValue) {
            var last = 0L
            var awake = 0f
            while (awake < REST_AFTER_SECONDS || swing.floatValue > 0.004f) {
                withInfiniteAnimationFrameNanos { now ->
                    val step = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                    last = now
                    awake += step
                    time.floatValue += step
                    val goal = if (awake < REST_AFTER_SECONDS) 1f else 0f
                    swing.floatValue += (goal - swing.floatValue) * minOf(1f, step * 1.5f)
                }
            }
        }
    }

    BoxWithConstraints(modifier.clipToBounds()) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        if (!(w > 0f && h > 0f)) return@BoxWithConstraints
        val picture = if (w / h >= 0.7f) WideSea else TallSea
        val fit = maxOf(w / picture.width, h / picture.height)
        val frame = remember(picture, w, h, besideCard, density) {
            SeaFrame(picture, fit, Size(w, h), besideCard, slack = with(density) { 8.dp.toPx() }, sheetCorner = with(density) { 40.dp.toPx() })
        }
        SideEffect { placement.frame.value = frame }
        val sea = rememberLayer(picture.sea, fit)
        val clouds = picture.clouds.map { rememberLayer(it, fit) }
        val ship = rememberLayer(picture.ship, fit)
        val rim = rememberLayer(picture.rim, fit)
        val water = rememberLayer(picture.water, fit)
        val kidFit = picture.kidScale * fit
        val kid = remember(look, kidFit) { KidPieces.paint(context, kidParts(look), KID_BOX, kidFit).asImageBitmap() }

        Canvas(
            Modifier
                .fillMaxSize()
                .onPlaced {
                    placement.seaTop.floatValue = it.positionInRoot().y
                    placement.seaLeft.floatValue = it.positionInRoot().x
                }
                .background(picture.skyTop)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    placement.wake()
                    if (!reducedMotion && !hop.isRunning) {
                        scope.launch {
                            hop.snapTo(0f)
                            hop.animateTo(HOP_MILLIS / 1000f, tween(HOP_MILLIS, easing = LinearEasing))
                            hop.snapTo(-1f)
                        }
                    }
                }
                .semantics { contentDescription = contentDesc }
        ) {
            val t = time.floatValue
            val much = swing.floatValue
            val corner = seaOffset(frame, placement)
            withTransform({
                translate(corner.x, corner.y)
                scale(fit, fit, Offset.Zero)
            }) {
                drawLayer(sea, picture.sea)
                clouds.forEachIndexed { i, cloud ->
                    val drift = CLOUD_DRIFT[i] * sin(t * CLOUD_SPEED[i]) * much
                    translate(left = drift) { drawLayer(cloud, picture.clouds[i]) }
                }
                picture.glints.forEachIndexed { i, (x, y, size) ->
                    val shine = sin(t * 1.1f + i * 1.9f).coerceAtLeast(0f).pow(6) * much
                    if (shine > 0.02f) translate(x, y) { scale(size, size, Offset.Zero) { drawPath(Glint, Color.White, alpha = shine) } }
                }
                withTransform({
                    translate(top = 3f * sin(t * 1.25f) * much)
                    rotate(1.5f * sin(t * 0.9f + 0.6f) * much, Offset(picture.shipCenterX, picture.hullBottomY - 26f))
                }) {
                    drawLayer(ship, picture.ship)
                    val feet = Offset(picture.kidX, picture.kidFeetY)
                    val (up, tall) = hopAt(hop.value)
                    withTransform({
                        translate(top = -up * picture.kidScale)
                        scale(2f - tall, tall, feet)
                        translate(feet.x + KID_BOX.left * picture.kidScale, feet.y + KID_BOX.top * picture.kidScale)
                        scale(1 / fit, 1 / fit, Offset.Zero)
                    }) { drawImage(kid) }
                    drawLayer(rim, picture.rim)
                }
                drawLayer(water, picture.water)
            }
        }
    }
}

private val CLOUD_DRIFT = floatArrayOf(9f, -7f, 6f)
private val CLOUD_SPEED = floatArrayOf(0.20f, 0.26f, 0.18f)

/** A four-point star of size 1. */
private val Glint = Path().apply {
    moveTo(0f, -1f)
    quadraticTo(0.15f, -0.15f, 1f, 0f)
    quadraticTo(0.15f, 0.15f, 0f, 1f)
    quadraticTo(-0.15f, 0.15f, -1f, 0f)
    quadraticTo(-0.15f, -0.15f, 0f, -1f)
    close()
}

/** He ducks, jumps and lands softly. Gives how far up he is, in his own units, and how tall (1 = normal). */
private fun hopAt(second: Float): Pair<Float, Float> {
    val pi = PI.toFloat()
    return when {
        second <= 0f -> 0f to 1f
        second < 0.12f -> 0f to 1f - 0.05f * sin(second / 0.12f * pi / 2)
        second < 0.62f -> {
            val v = (second - 0.12f) / 0.5f
            HOP_HEIGHT * 4 * v * (1 - v) to 1f - 0.05f * (1 - minOf(1f, v * 5)) + 0.02f * sin(v * pi)
        }
        else -> 0f to 1f - 0.045f * sin(((second - 0.62f) / 0.28f).coerceAtMost(1f) * pi)
    }
}

/** Where the picture's top left corner goes, so Haho is clear of the words above and the ship of the buttons. */
private fun seaOffset(frame: SeaFrame, placement: SeaPlacement): Offset {
    val sea = frame.sea
    val fit = frame.fit
    val size = frame.size
    val minX = size.width - sea.width * fit
    val x = if (frame.besideCard) -sea.spareLeft * fit else size.width / 2 - sea.shipCenterX * fit
    val seaTop = placement.seaTop.floatValue
    val foot = placement.footFrom.floatValue
    // Beside the card the picture fills the screen. On a tall one it only has to reach behind the sheet's round corners.
    val bottom = if (frame.besideCard || foot <= 0f) size.height else minOf(size.height, foot - seaTop + frame.sheetCorner)
    val minY = bottom - sea.height * fit
    val headClear = placement.clearFrom.floatValue - seaTop + frame.slack - (sea.kidFeetY - KID_HEAD_TOP * sea.kidScale) * fit
    val hullDown = if (foot > 0f) foot - seaTop + frame.slack / 2 - sea.hullBottomY * fit else minY
    // Above the picture there is plain sky colour, so it may slide down a little to free his head.
    val lowest = maxOf(minY, size.height * 0.2f)
    return Offset(x.coerceIn(minOf(minX, 0f), 0f), maxOf(headClear, hullDown).coerceIn(minY, lowest))
}

private fun DrawScope.drawLayer(image: ImageBitmap, layer: SeaLayer) {
    withTransform({
        translate(layer.left, layer.top)
        scale(layer.width / image.width, layer.height / image.height, Offset.Zero)
    }) { drawImage(image) }
}

/** Loads at half size where the screen cannot show more, or where memory is scarce. */
@Composable
private fun rememberLayer(layer: SeaLayer, fit: Float): ImageBitmap {
    val context = LocalContext.current
    val id = layer.image
    val need = (layer.width * fit).roundToInt()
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
