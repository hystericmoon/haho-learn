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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayGlassWhite
import kotlin.math.PI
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
 * and a tiny distant faceless camel silhouette walking along the desert horizon.
 * Strictly zero eyes, zero faces, and zero tap-prop UI.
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

                // 2. Tiny distant faceless camel silhouette walking slowly across the horizon
                if (isDesert) {
                    val walkX = ((phase * 1.18f) - 0.10f) * w
                    val horizonY = if (theme == "desert_night") h * 0.59f else h * 0.47f
                    val bob = sin(phase * twoPi * 9f) * 1.6f * density
                    val camelScale = if (theme == "desert_night") 0.52f * density else 0.44f * density
                    val silhouetteColor = if (theme == "desert_night") {
                        Color(0xFF3E2623).copy(alpha = 0.80f)
                    } else {
                        Color(0xFF8C5B39).copy(alpha = 0.72f)
                    }
                    drawDistantCamelSilhouette(
                        origin = Offset(walkX, horizonY + bob),
                        scale = camelScale,
                        step = sin(phase * twoPi * 9f),
                        color = silhouetteColor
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

/**
 * Pure distant flat silhouette of a camel walking in profile.
 * Strictly inanimate contour ONLY — zero eyes, zero face, zero facial details.
 */
private fun DrawScope.drawDistantCamelSilhouette(
    origin: Offset,
    scale: Float,
    step: Float,
    color: Color
) {
    val s = scale
    val x = origin.x
    val y = origin.y
    val legSwing = step * 3.8f * s

    val body = Path().apply {
        // Back rump up to gentle hump, curving down to neck & small smooth profile head
        moveTo(x - 16f * s, y)
        quadraticTo(x - 14f * s, y - 9f * s, x - 6f * s, y - 10f * s)
        quadraticTo(x - 1f * s, y - 18f * s, x + 5f * s, y - 10f * s)
        quadraticTo(x + 11f * s, y - 9f * s, x + 15f * s, y - 6f * s)
        quadraticTo(x + 19f * s, y - 14f * s, x + 22f * s, y - 17f * s)
        quadraticTo(x + 26f * s, y - 17f * s, x + 27f * s, y - 14f * s)
        quadraticTo(x + 24f * s, y - 11f * s, x + 20f * s, y - 10f * s)
        quadraticTo(x + 18f * s, y - 2f * s, x + 12f * s, y + 2f * s)
        lineTo(x - 13f * s, y + 2f * s)
        close()
    }
    drawPath(body, color = color)

    val legStroke = Stroke(width = 2.6f * s, cap = StrokeCap.Round)
    // Back legs
    drawLine(color, Offset(x - 11f * s, y + 1f * s), Offset(x - 12f * s - legSwing, y + 15f * s), legStroke.width, StrokeCap.Round)
    drawLine(color, Offset(x - 7f * s, y + 1f * s), Offset(x - 6f * s + legSwing, y + 15f * s), legStroke.width, StrokeCap.Round)
    // Front legs
    drawLine(color, Offset(x + 8f * s, y + 1f * s), Offset(x + 7f * s + legSwing, y + 15f * s), legStroke.width, StrokeCap.Round)
    drawLine(color, Offset(x + 12f * s, y + 1f * s), Offset(x + 13f * s - legSwing, y + 15f * s), legStroke.width, StrokeCap.Round)
    // Short tail
    drawLine(color, Offset(x - 15f * s, y - 2f * s), Offset(x - 19f * s, y + 5f * s), 1.8f * s, StrokeCap.Round)
}
