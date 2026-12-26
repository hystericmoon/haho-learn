package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.InkMuted

/**
 * Calm, full-screen rest overlay shown when a child reaches the parent-configured daily screen time.
 * Strictly inanimate clay lantern illustration (zero eyes/faces), one slow breathing glow loop.
 */
@Composable
fun ScreenTimeRestOverlay(
    usedMinutes: Int,
    onOpenParentArea: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "rest_lantern_glow")
    val glowPulse by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("screen_time_rest_overlay")
    ) {
        val compact = maxHeight < 460.dp
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 32.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(
                horizontal = if (compact) 20.dp else 24.dp,
                vertical = if (compact) 16.dp else 28.dp
            ),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Calm inanimate clay lantern + crescent + stars
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(if (compact) 96.dp else 132.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawCircle(
                            color = ClaySunnyYellow.copy(alpha = glowPulse),
                            radius = size.minDimension * 0.46f,
                            center = Offset(cx, cy)
                        )
                        // Lantern handle
                        drawRoundRect(
                            color = Color(0xFFB38B59),
                            topLeft = Offset(cx - 14f, cy - 52f),
                            size = Size(28f, 10f),
                            cornerRadius = CornerRadius(5f, 5f)
                        )
                        // Lantern cap
                        drawRoundRect(
                            color = Color(0xFFD99B38),
                            topLeft = Offset(cx - 26f, cy - 42f),
                            size = Size(52f, 14f),
                            cornerRadius = CornerRadius(7f, 7f)
                        )
                        // Warm glass body
                        drawRoundRect(
                            color = Color(0xFFFFE58F),
                            topLeft = Offset(cx - 22f, cy - 28f),
                            size = Size(44f, 54f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        // Inner flame glow (inanimate)
                        drawCircle(
                            color = Color(0xFFFFF8DC),
                            radius = 12f,
                            center = Offset(cx, cy - 2f)
                        )
                        // Lantern base
                        drawRoundRect(
                            color = Color(0xFFD99B38),
                            topLeft = Offset(cx - 28f, cy + 26f),
                            size = Size(56f, 14f),
                            cornerRadius = CornerRadius(7f, 7f)
                        )
                        // Soft decorative stars
                        drawCircle(color = Color(0xFFFFC947), radius = 5f, center = Offset(cx - 46f, cy - 30f))
                        drawCircle(color = Color(0xFFA7C7E7), radius = 4f, center = Offset(cx + 48f, cy - 22f))
                        drawCircle(color = Color(0xFFFFC947), radius = 3.5f, center = Offset(cx + 42f, cy + 24f))
                    }
                }

                Text(
                    text = "Waktunya Istirahat",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )

                Text(
                    text = "Kamu sudah hebat belajar selama $usedMinutes menit hari ini! Yuk istirahatkan mata dan minum air putih dulu.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                ClayGlassButton(
                    text = "Orang Tua (PIN)",
                    onClick = onOpenParentArea,
                    fillColor = ClayLavenderTint,
                    lipColor = ClayLavenderTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Lock,
                    height = 52.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rest_overlay_parent_btn")
                )

                Text(
                    text = "Ayah atau Ibu bisa menambahkan waktu atau membuka kembali hari ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
