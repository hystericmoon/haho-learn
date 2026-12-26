package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import kotlinx.coroutines.delay

private fun segment(t: Float, start: Float, end: Float): Float =
    ((t - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOutCubic(x: Float): Float {
    val inv = 1f - x
    return 1f - inv * inv * inv
}

private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}

/**
 * 1-second gentle pop-in opening splash (no cover doors). The card fades in,
 * the Haho Learn logo pops up, then the 3 inanimate 3D clay buddies bounce in
 * before fading smoothly into Home. Tapping anywhere skips immediately, and
 * reduced-motion systems hold briefly (180ms) without movement.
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
            animationSpec = tween(durationMillis = 660, easing = LinearEasing)
        )
        delay(200L)
        fadeOut.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 180, easing = StudioEaseOut)
        )
        if (!skipped) onFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = fadeOut.value
                if (!reducedMotion) {
                    val exitScale = 1f + (1f - fadeOut.value) * 0.02f
                    scaleX = exitScale
                    scaleY = exitScale
                }
            }
            .background(ClayCreamCanvas)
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

        // Soft sculpted pastel clay waves at bottom (zero harsh outlines)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Pembuka Haho Learn" }
        ) {
            val w = size.width
            val h = size.height
            val hill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.78f)
                quadraticTo(w * 0.28f, h * 0.67f, w * 0.56f, h * 0.79f)
                quadraticTo(w * 0.80f, h * 0.88f, w, h * 0.75f)
                lineTo(w, h)
                close()
            }
            drawPath(hill, color = ClayMintTint)

            val wave = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.85f)
                quadraticTo(w * 0.35f, h * 0.79f, w * 0.68f, h * 0.86f)
                quadraticTo(w * 0.86f, h * 0.90f, w, h * 0.83f)
                lineTo(w, h)
                close()
            }
            drawPath(wave, color = AquaSeafoam.copy(alpha = 0.75f))
        }

        // Center Clay + Glass Pop-Up Stage with the exact Haho Learn logo + all 3 real 3D clay buddies
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = 34.dp,
                lipHeight = 8.dp,
                rimColor = ClayGlassRim,
                contentPadding = PaddingValues(horizontal = if (isWide) 40.dp else 24.dp, vertical = if (isWide) 32.dp else 24.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val tCard = easeOutCubic(segment(progress.value, 0f, 0.42f))
                        alpha = tCard
                        val s = 0.92f + 0.08f * tCard
                        scaleX = s
                        scaleY = s
                        translationY = (1f - tCard) * 24f
                    }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.clay_haho_logo),
                        contentDescription = "Haho Learn",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = if (isWide) 270.dp else 210.dp)
                            .fillMaxWidth()
                            .heightIn(max = if (isWide) 146.dp else 112.dp)
                            .graphicsLayer {
                                val raw = segment(progress.value, 0.10f, 0.52f)
                                val pop = easeOutBack(raw)
                                alpha = raw.coerceIn(0f, 1f)
                                val s = 0.72f + 0.28f * pop
                                scaleX = s
                                scaleY = s
                                translationY = (1f - pop) * 18f
                            }
                    )

                    Text(
                        text = "Belajar seru setiap hari",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            val tSub = easeOutCubic(segment(progress.value, 0.24f, 0.56f))
                            alpha = tSub
                            translationY = (1f - tSub) * 10f
                        }
                    )

                    // All 3 real 3D clay + glass buddies from the approved Karakter Mainan sheet
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isWide) 22.dp else 12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val sideSize = if (isWide) 84.dp else 64.dp
                        val mainSize = if (isWide) 108.dp else 82.dp

                        Image(
                            painter = painterResource(id = R.drawable.clay_buddy_bola),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(sideSize)
                                .graphicsLayer {
                                    val raw = segment(progress.value, 0.30f, 0.70f)
                                    val pop = easeOutBack(raw)
                                    alpha = (raw * 1.4f).coerceIn(0f, 1f)
                                    val s = 0.55f + 0.45f * pop
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - pop) * 26f
                                    rotationZ = (1f - pop) * -6f
                                }
                        )
                        Image(
                            painter = painterResource(id = R.drawable.clay_buddy_komo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(mainSize)
                                .graphicsLayer {
                                    val raw = segment(progress.value, 0.40f, 0.82f)
                                    val pop = easeOutBack(raw)
                                    alpha = (raw * 1.4f).coerceIn(0f, 1f)
                                    val s = 0.55f + 0.45f * pop
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - pop) * 30f
                                }
                        )
                        Image(
                            painter = painterResource(id = R.drawable.clay_buddy_sedotan),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(sideSize)
                                .graphicsLayer {
                                    val raw = segment(progress.value, 0.50f, 0.90f)
                                    val pop = easeOutBack(raw)
                                    alpha = (raw * 1.4f).coerceIn(0f, 1f)
                                    val s = 0.55f + 0.45f * pop
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - pop) * 26f
                                    rotationZ = (1f - pop) * 6f
                                }
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    ClayGlassPill(
                        text = "Ketuk untuk langsung mulai",
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        textColor = ClayCocoa,
                        modifier = Modifier.graphicsLayer {
                            val tPill = easeOutCubic(segment(progress.value, 0.58f, 0.92f))
                            alpha = tPill
                            translationY = (1f - tPill) * 8f
                        }
                    )
                }
            }
        }
    }
}
