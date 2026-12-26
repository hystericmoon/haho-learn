package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ClaySoundEffects
import com.example.data.StoryInteractiveProp
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.InkMuted
import kotlin.math.PI
import kotlin.math.sin

private data class ScenePalette(
    val skyTop: Color,
    val skyBottom: Color,
    val hillBack: Color,
    val hillFront: Color,
    val accent: Color,
    val isNight: Boolean
)

private fun paletteForTheme(theme: String): ScenePalette = when (theme) {
    "desert_night" -> ScenePalette(
        skyTop = Color(0xFF283A63),
        skyBottom = Color(0xFF536F9E),
        hillBack = Color(0xFFD9A66E),
        hillFront = Color(0xFFC98B52),
        accent = Color(0xFFFFD966),
        isNight = true
    )
    "oasis_well" -> ScenePalette(
        skyTop = Color(0xFF9AD3EA),
        skyBottom = Color(0xFFDEF4F7),
        hillBack = Color(0xFFE3C08C),
        hillFront = Color(0xFFD4AC74),
        accent = Color(0xFF4FB3C7),
        isNight = false
    )
    "lantern_study" -> ScenePalette(
        skyTop = Color(0xFF4E4068),
        skyBottom = Color(0xFF836B9E),
        hillBack = Color(0xFFD1B392),
        hillFront = Color(0xFFB38D67),
        accent = Color(0xFFFFD56E),
        isNight = true
    )
    "olive_garden" -> ScenePalette(
        skyTop = Color(0xFFA9DFF0),
        skyBottom = Color(0xFFEFF9E4),
        hillBack = Color(0xFFA6CE8E),
        hillFront = Color(0xFF84B26E),
        accent = Color(0xFF7CB342),
        isNight = false
    )
    "madinah_courtyard" -> ScenePalette(
        skyTop = Color(0xFFA3D2EE),
        skyBottom = Color(0xFFFBF1D8),
        hillBack = Color(0xFFE2CCA9),
        hillFront = Color(0xFFD4BA92),
        accent = Color(0xFF3E8E7E),
        isNight = false
    )
    else -> ScenePalette( // warm_home
        skyTop = Color(0xFFF8D6B5),
        skyBottom = Color(0xFFFFF2DF),
        hillBack = Color(0xFFD7B693),
        hillFront = Color(0xFFC29B74),
        accent = Color(0xFFF4B942),
        isNight = false
    )
}

/**
 * Interactive, animated Clay+Glass storybook scene.
 * Strictly 1 gentle idle animation loop (slow sway/twinkle), 100% inanimate (zero eyes/faces).
 */
@Composable
fun StorySceneCard(
    theme: String,
    caption: String,
    props: List<StoryInteractiveProp>,
    modifier: Modifier = Modifier
) {
    val palette = remember(theme) { paletteForTheme(theme) }
    var activePropId by remember(theme, caption) { mutableStateOf<String?>(null) }
    val activeProp = props.firstOrNull { it.id == activePropId }

    // Exactly ONE gentle ambient animation loop per screen
    val ambientTransition = rememberInfiniteTransition(label = "story_scene_ambient")
    val ambientPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_phase"
    )

    val popScale by animateFloatAsState(
        targetValue = if (activePropId != null) 1.0f else 0.96f,
        animationSpec = spring(stiffness = 500f),
        label = "prop_pop"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(ClayGlassWhite)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(18.dp))
                .testTag("story_scene_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val drift = sin(ambientPhase * PI.toFloat()) * 10f

                // Sky gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.skyTop, palette.skyBottom)
                    )
                )

                // Sun or Crescent Moon + Stars
                if (palette.isNight) {
                    val moonX = w * 0.78f
                    val moonY = h * 0.24f
                    drawCircle(Color(0xFFFFF1B8), radius = 20f, center = Offset(moonX, moonY))
                    drawCircle(palette.skyTop, radius = 17f, center = Offset(moonX + 8f, moonY - 5f))
                    val twinkle = 0.55f + 0.45f * ambientPhase
                    val stars = listOf(
                        Offset(w * 0.16f, h * 0.18f),
                        Offset(w * 0.34f, h * 0.14f),
                        Offset(w * 0.52f, h * 0.24f),
                        Offset(w * 0.66f, h * 0.13f),
                        Offset(w * 0.88f, h * 0.34f)
                    )
                    stars.forEachIndexed { i, pos ->
                        val alpha = if (i % 2 == 0) twinkle else (1.1f - twinkle).coerceIn(0.3f, 1f)
                        val boost = if (activeProp?.kind == "star") 1.8f else 1f
                        drawCircle(Color(0xFFFFF4C1).copy(alpha = alpha), radius = 3.5f * boost, center = pos)
                    }
                } else {
                    // Warm sun + gentle drifting clouds
                    drawCircle(
                        color = Color(0xFFFFE082).copy(alpha = 0.42f),
                        radius = 38f,
                        center = Offset(w * 0.82f, h * 0.24f)
                    )
                    drawCircle(
                        color = Color(0xFFFFD54F),
                        radius = 22f,
                        center = Offset(w * 0.82f, h * 0.24f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.82f),
                        topLeft = Offset(w * 0.12f + drift, h * 0.14f),
                        size = Size(72f, 22f),
                        cornerRadius = CornerRadius(11f, 11f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.72f),
                        topLeft = Offset(w * 0.48f - drift * 0.7f, h * 0.20f),
                        size = Size(58f, 18f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                }

                // Layered hills
                val backPath = Path().apply {
                    moveTo(0f, h * 0.72f)
                    quadraticTo(w * 0.30f, h * 0.48f, w * 0.62f, h * 0.68f)
                    quadraticTo(w * 0.84f, h * 0.56f, w, h * 0.68f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(backPath, color = palette.hillBack)

                val frontPath = Path().apply {
                    moveTo(0f, h * 0.80f)
                    quadraticTo(w * 0.25f, h * 0.68f, w * 0.55f, h * 0.78f)
                    quadraticTo(w * 0.82f, h * 0.66f, w, h * 0.78f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(frontPath, color = palette.hillFront)

                // Theme-specific inanimate focal props
                when (theme) {
                    "oasis_well" -> {
                        val ripple = if (activeProp?.kind == "water") 1.2f else 1f
                        drawOval(
                            color = Color(0xFF4FB3C7),
                            topLeft = Offset(w * 0.32f, h * 0.72f),
                            size = Size(w * 0.36f * ripple, h * 0.16f)
                        )
                        drawOval(
                            color = Color(0xFF9DE2EE).copy(alpha = 0.65f),
                            topLeft = Offset(w * 0.37f, h * 0.75f),
                            size = Size(w * 0.22f, h * 0.08f)
                        )
                    }
                    "madinah_courtyard" -> {
                        // Simple clay arch + dome silhouette (inanimate)
                        val dx = w * 0.50f
                        drawCircle(Color(0xFF3E8E7E), radius = 32f, center = Offset(dx, h * 0.56f))
                        drawRoundRect(
                            color = Color(0xFFF6E8D0),
                            topLeft = Offset(dx - 52f, h * 0.56f),
                            size = Size(104f, h * 0.32f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = Color(0xFF7B5E3B),
                            topLeft = Offset(dx - 16f, h * 0.66f),
                            size = Size(32f, h * 0.22f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                    }
                    else -> Unit
                }

                // Swaying inanimate palm / tree anchored relative to trunkX so leaves stay attached on wide screens
                val trunkX = w * 0.18f
                val palmSway = (if (activeProp?.kind == "palm") 7f else 3f) * sin(ambientPhase * PI.toFloat())
                withTransform({
                    rotate(degrees = palmSway, pivot = Offset(trunkX, h * 0.78f))
                }) {
                    drawRoundRect(
                        color = Color(0xFF8C6239),
                        topLeft = Offset(trunkX - 6f, h * 0.44f),
                        size = Size(12f, h * 0.36f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawOval(
                        color = Color(0xFF5D9B59),
                        topLeft = Offset(trunkX - 36f, h * 0.38f),
                        size = Size(48f, 18f)
                    )
                    drawOval(
                        color = Color(0xFF72B46A),
                        topLeft = Offset(trunkX - 10f, h * 0.34f),
                        size = Size(50f, 18f)
                    )
                }

                // Glowing clay lantern on the right
                val lanternGlowBoost = if (activeProp?.kind == "lantern") 1.5f else 1f
                val lx = w * 0.80f
                val ly = h * 0.64f
                drawCircle(
                    color = Color(0xFFFFE58F).copy(alpha = (0.30f * lanternGlowBoost).coerceAtMost(0.70f)),
                    radius = 28f * lanternGlowBoost,
                    center = Offset(lx, ly)
                )
                drawRoundRect(
                    color = Color(0xFFD99B38),
                    topLeft = Offset(lx - 14f, ly - 18f),
                    size = Size(28f, 8f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFFFFEC99),
                    topLeft = Offset(lx - 12f, ly - 10f),
                    size = Size(24f, 28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFFD99B38),
                    topLeft = Offset(lx - 15f, ly + 18f),
                    size = Size(30f, 8f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // Reaction bubble when a child taps an interactive prop
            if (activeProp != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ClaySunnyTint)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = activeProp.reaction,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Caption + Interactive prop chips
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = InkMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        if (props.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                props.take(3).forEach { prop ->
                    val isSelected = prop.id == activePropId
                    val icon = when (prop.kind) {
                        "lantern" -> Icons.Rounded.Lightbulb
                        "scroll" -> Icons.Rounded.Description
                        "palm" -> Icons.Rounded.Park
                        "water" -> Icons.Rounded.WaterDrop
                        "star" -> Icons.Rounded.Star
                        "book" -> Icons.Rounded.MenuBook
                        else -> Icons.Rounded.AutoAwesome
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) ClaySunnyYellow else ClayMintTint)
                            .clickable(role = Role.Button) {
                                ClaySoundEffects.tap()
                                activePropId = prop.id
                            }
                            .padding(horizontal = 10.dp)
                            .semantics { contentDescription = "Ketuk ${prop.label}" }
                            .testTag("story_prop_${prop.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = prop.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        // Keeps popScale referenced cleanly for future spring polish
        @Suppress("UNUSED_EXPRESSION")
        popScale
    }
}
