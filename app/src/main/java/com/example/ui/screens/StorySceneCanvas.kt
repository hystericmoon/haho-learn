package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.decodePicture
import com.example.ui.components.isLowRam
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayGlassWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@DrawableRes
private fun sceneDrawableFor(theme: String): Int = when (theme) {
    "desert_night" -> R.drawable.story_scene_desert_night
    "oasis_well" -> R.drawable.story_scene_oasis_well
    "lantern_study" -> R.drawable.story_scene_lantern_study
    "olive_garden" -> R.drawable.story_scene_olive_garden
    "madinah_courtyard" -> R.drawable.story_scene_madinah_courtyard
    else -> R.drawable.story_scene_warm_home
}

private data class LeafSpec(
    val baseY: Float,
    val speed: Float,
    val phase: Float,
    val sizeDp: Float,
    val tint: Color
)

private val DRIFTING_LEAVES = listOf(
    LeafSpec(baseY = 0.24f, speed = 1.0f, phase = 0.08f, sizeDp = 9f, tint = Color(0xFF7FB26A)),
    LeafSpec(baseY = 0.42f, speed = 0.78f, phase = 0.31f, sizeDp = 7.5f, tint = Color(0xFF9AC57B)),
    LeafSpec(baseY = 0.56f, speed = 1.15f, phase = 0.54f, sizeDp = 8.5f, tint = Color(0xFF6A9D58)),
    LeafSpec(baseY = 0.34f, speed = 0.88f, phase = 0.73f, sizeDp = 6.5f, tint = Color(0xFFD6B96E)),
    LeafSpec(baseY = 0.66f, speed = 0.94f, phase = 0.90f, sizeDp = 7.0f, tint = Color(0xFF88B472))
)

/**
 * Cozy handmade 3D clay diorama backdrop for Pojok Cerita with ONE gentle ambient
 * animation loop: drifting wind ribbons, swaying leaves, theme-matched shimmer/glow,
 * and a dry tumbleweed rolling over the sand in the desert scenes.
 * No living beings (owner's rule) and no tap-prop UI.
 */
@Composable
fun StorySceneCard(
    theme: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "story_scene_loop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "story_scene_phase"
    )

    val isDesert = theme == "desert_night" || theme == "oasis_well"
    val isNight = theme == "desert_night" || theme == "lantern_study"
    val context = LocalContext.current
    val tumbleweedPx = with(LocalDensity.current) { (15f * density * 2f).roundToInt().coerceAtLeast(1) }
    val tumbleweed = remember(isDesert, tumbleweedPx) {
        if (isDesert) {
            context.resources.decodePicture(
                R.drawable.clay_tumbleweed,
                tumbleweedPx,
                tumbleweedPx,
                lowRam = context.isLowRam()
            )?.asImageBitmap()
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(ClayGlassWhite)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .heightIn(min = 160.dp, max = 260.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ClayCardLip.copy(alpha = 0.25f))
                .testTag("story_scene_canvas")
        ) {
            Image(
                painter = rememberPicture(sceneDrawableFor(theme)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val twoPi = (PI * 2.0).toFloat()

                // 1. Subtle distant twinkling stars or warm lantern/water shimmer
                if (isNight) {
                    val starCoords = listOf(
                        Offset(w * 0.14f, h * 0.14f),
                        Offset(w * 0.29f, h * 0.20f),
                        Offset(w * 0.47f, h * 0.11f),
                        Offset(w * 0.62f, h * 0.18f),
                        Offset(w * 0.86f, h * 0.13f)
                    )
                    starCoords.forEachIndexed { i, pos ->
                        val pulse = 0.45f + 0.55f * (0.5f + 0.5f * sin(phase * twoPi * 3f + i * 1.4f))
                        drawCircle(
                            color = Color(0xFFFFF5CC).copy(alpha = pulse * 0.82f),
                            radius = (2.2f + i % 2 * 1.0f) * density,
                            center = pos
                        )
                    }
                } else if (theme == "oasis_well") {
                    val shimmerAlpha = 0.22f + 0.18f * (0.5f + 0.5f * sin(phase * twoPi * 2f))
                    drawLine(
                        color = Color.White.copy(alpha = shimmerAlpha),
                        start = Offset(w * 0.24f + sin(phase * twoPi) * 8f, h * 0.72f),
                        end = Offset(w * 0.44f + sin(phase * twoPi) * 8f, h * 0.72f),
                        strokeWidth = 2.2f * density,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = shimmerAlpha * 0.85f),
                        start = Offset(w * 0.30f - sin(phase * twoPi) * 6f, h * 0.78f),
                        end = Offset(w * 0.48f - sin(phase * twoPi) * 6f, h * 0.78f),
                        strokeWidth = 1.8f * density,
                        cap = StrokeCap.Round
                    )
                }

                // 2. A dry tumbleweed rolling over the sand with small hops
                if (isDesert && tumbleweed != null) {
                    val night = theme == "desert_night"
                    val radius = (if (night) 15f else 14f) * density
                    val travel = (phase * 1.18f - 0.09f) * w
                    val groundY = if (night) h * 0.64f else h * 0.53f
                    drawTumbleweed(
                        ground = Offset(travel, groundY),
                        radius = radius,
                        hop = abs(sin(phase * twoPi * 6f)) * 7f * density,
                        turn = Math.toDegrees((travel / radius).toDouble()).toFloat(),
                        picture = tumbleweed,
                        shade = if (night) NIGHT_SHADE else null
                    )
                }

                // 3. Soft drifting wind ribbons
                val windColor = if (isNight) {
                    Color(0xFFEAF2FF).copy(alpha = 0.24f)
                } else {
                    Color.White.copy(alpha = 0.42f)
                }
                for (r in 0 until 3) {
                    val progress = (phase * (1.2f + r * 0.18f) + r * 0.34f) % 1.3f - 0.15f
                    val startX = progress * w
                    val baseY = h * (0.20f + r * 0.16f)
                    val len = w * (0.16f + r * 0.04f)
                    val windPath = Path().apply {
                        moveTo(startX, baseY)
                        cubicTo(
                            startX + len * 0.33f, baseY - 7f * density,
                            startX + len * 0.66f, baseY + 7f * density,
                            startX + len, baseY - 1f * density
                        )
                    }
                    drawPath(
                        path = windPath,
                        color = windColor,
                        style = Stroke(width = (1.8f + r * 0.25f) * density, cap = StrokeCap.Round)
                    )
                }

                // 4. Gently drifting & rotating leaves
                DRIFTING_LEAVES.forEachIndexed { idx, leaf ->
                    val lx = (((phase * leaf.speed + leaf.phase) % 1.18f) - 0.09f) * w
                    val ly = h * leaf.baseY + sin(phase * twoPi * 2.5f + idx * 1.3f) * 14f * density
                    val rot = sin(phase * twoPi * 2f + idx * 1.7f) * 28f
                    val ls = leaf.sizeDp * density
                    withTransform({
                        translate(left = lx, top = ly)
                        rotate(degrees = rot)
                    }) {
                        val lp = Path().apply {
                            moveTo(-ls * 0.6f, 0f)
                            quadraticTo(0f, -ls * 0.48f, ls * 0.6f, 0f)
                            quadraticTo(0f, ls * 0.48f, -ls * 0.6f, 0f)
                            close()
                        }
                        drawPath(
                            path = lp,
                            color = leaf.tint.copy(alpha = if (isNight) 0.58f else 0.78f)
                        )
                    }
                }
            }
        }
    }
}

/** At night the twigs take the blue of the sky. */
private val NIGHT_SHADE = ColorFilter.tint(Color(0xFFA99BB8), BlendMode.Modulate)

/** The ball of dry twigs turns as it rolls, with a soft shadow on the sand. */
private fun DrawScope.drawTumbleweed(
    ground: Offset,
    radius: Float,
    hop: Float,
    turn: Float,
    picture: ImageBitmap,
    shade: ColorFilter?
) {
    val shadow = radius * (1.9f - hop / radius * 0.5f)
    drawOval(
        color = Color(0xFF3E2623).copy(alpha = 0.22f),
        topLeft = Offset(ground.x - shadow / 2f, ground.y - radius * 0.16f),
        size = Size(shadow, radius * 0.36f)
    )
    val center = Offset(ground.x, ground.y - radius - hop)
    rotate(degrees = turn, pivot = center) {
        drawImage(
            image = picture,
            dstOffset = IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()),
            dstSize = IntSize((radius * 2f).roundToInt(), (radius * 2f).roundToInt()),
            colorFilter = shade,
            filterQuality = FilterQuality.Medium
        )
    }
}
