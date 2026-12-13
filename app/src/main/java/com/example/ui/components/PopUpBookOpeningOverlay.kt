package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral
import kotlinx.coroutines.delay

/**
 * 1.2-second Pop-Up Notebook Studio opening spread (tactile cover wings + 100%-inanimate
 * paper-craft buddies popping up from cardstock folds). Tapping anywhere skips immediately,
 * and reduced-motion systems fade gently in 180ms without translation.
 */
@Composable
fun PopUpBookOpeningOverlay(
    visible: Boolean,
    activeBuddy: PaperBuddy = PaperBuddy.ORIGAMI_BOAT,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val reducedMotion = isReducedMotionEnabled()
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val fadeOut = remember { Animatable(1f) }
    var skipped by remember { mutableStateOf(false) }

    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            delay(180L)
            if (!skipped) onFinished()
            return@LaunchedEffect
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = StudioEaseOut)
        )
        delay(220L)
        fadeOut.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 160, easing = StudioEaseOut)
        )
        if (!skipped) onFinished()
    }

    val p = progress.value
    val overlayAlpha = fadeOut.value

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .notebookDotBackground(
                backgroundColor = CanvasCream,
                ruledLines = true,
                showMarginRule = true
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = "Lewati pembuka buku",
                onClick = {
                    if (!skipped) {
                        skipped = true
                        onFinished()
                    }
                }
            )
            .testTag("popup_opening_overlay")
    ) {
        val isWide = maxWidth >= 600.dp
        val popScale = (0.72f + 0.28f * p).coerceIn(0.72f, 1f)
        val popRisePx = (1f - p) * 44f
        val wingSlideFraction = p

        // Stepped cut-paper landscape backdrop at bottom
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Pembuka buku tempel Haho Learn" }
        ) {
            val w = size.width
            val h = size.height
            // Center book spine crease
            drawLine(
                color = InkNavy.copy(alpha = 0.14f),
                start = Offset(w / 2f, 0f),
                end = Offset(w / 2f, h),
                strokeWidth = 2.dp.toPx()
            )
            // Back chartreuse hill
            val hill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.78f)
                quadraticTo(w * 0.28f, h * 0.66f, w * 0.56f, h * 0.78f)
                quadraticTo(w * 0.80f, h * 0.88f, w, h * 0.74f)
                lineTo(w, h)
                close()
            }
            drawPath(hill, color = ChartreuseLime.copy(alpha = 0.72f))

            // Sunlit aqua wave fold
            val wave = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.84f)
                quadraticTo(w * 0.35f, h * 0.78f, w * 0.68f, h * 0.85f)
                quadraticTo(w * 0.86f, h * 0.89f, w, h * 0.82f)
                lineTo(w, h)
                close()
            }
            drawPath(wave, color = AquaSeafoam)
        }

        // Center Pop-Up Stage
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                        translationY = popRisePx
                        alpha = (p * 1.35f).coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(HahoTokens.RadiusSheet))
                    .background(SurfaceWhite)
                    .border(HahoTokens.OutlineThick, InkNavy, RoundedCornerShape(HahoTokens.RadiusSheet))
                    .padding(horizontal = if (isWide) 36.dp else 22.dp, vertical = if (isWide) 28.dp else 20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FiveColorStripe(
                        height = 5.dp,
                        modifier = Modifier
                            .width(if (isWide) 220.dp else 160.dp)
                            .clip(CircleShape)
                    )

                    // All 3 100%-inanimate paper-craft buddies popping up cleanly
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isWide) 20.dp else 10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val sideSize = if (isWide) 82.dp else 64.dp
                        val mainSize = if (isWide) 108.dp else 84.dp

                        PaperCraftBuddy(
                            buddy = PaperBuddy.PAPER_AIRPLANE,
                            pose = KomoPose.WAVING,
                            size = sideSize,
                            animate = false
                        )
                        PaperCraftBuddy(
                            buddy = activeBuddy,
                            pose = KomoPose.CHEERING,
                            size = mainSize,
                            animate = false
                        )
                        PaperCraftBuddy(
                            buddy = if (activeBuddy == PaperBuddy.CRAYON_ROCKET) {
                                PaperBuddy.ORIGAMI_BOAT
                            } else {
                                PaperBuddy.CRAYON_ROCKET
                            },
                            pose = KomoPose.WAVING,
                            size = sideSize,
                            animate = false
                        )
                    }

                    Text(
                        text = "Haho Learn",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isWide) 46.sp else 36.sp,
                            lineHeight = if (isWide) 50.sp else 40.sp
                        ),
                        color = InkNavy,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Buku Kertas, Tinta & Krayon",
                        style = MaterialTheme.typography.titleMedium,
                        color = PeriwinkleBlue,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(2.dp))

                    HahoStickerBadge(
                        text = "Ketuk untuk langsung mulai",
                        fillColor = SunnyYellow,
                        textColor = InkNavy
                    )
                }
            }
        }

        // Tactile left & right cardstock cover flaps sliding open from center
        if (!reducedMotion && wingSlideFraction < 0.99f) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = -size.width * wingSlideFraction
                        }
                        .background(AquaPrimary)
                        .crayonTextureOverlay(alpha = 0.25f)
                        .border(2.dp, InkNavy)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = size.width * wingSlideFraction
                        }
                        .background(MarigoldAmber)
                        .crayonTextureOverlay(alpha = 0.25f)
                        .border(2.dp, InkNavy)
                )
            }
        }
    }
}
