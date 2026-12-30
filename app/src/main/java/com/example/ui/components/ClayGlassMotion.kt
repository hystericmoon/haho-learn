package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassRimSoft
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay

/**
 * Lightweight clay + frosted glass surface (zero GPU blur — smooth on Android 7.0 Tab S2).
 * Renders a soft rounded clay base lip, translucent/solid puffy body, crisp top glass rim,
 * and subtle inner specular gloss line.
 *
 * Set [tappable] on anything a child or parent can press: it swaps the white rim, which disappears on
 * cream, for a hairline edge from [tapEdgeColor]. Plain cards keep the white rim, so an edge means "tap me".
 */
fun Modifier.clayGlassSurface(
    fillColor: Color,
    lipColor: Color = ClayCardLip,
    cornerRadius: Dp = 24.dp,
    lipHeight: Dp = 5.dp,
    pressedOffset: Dp = 0.dp,
    showGlossStripe: Boolean = true,
    topBandColor: Color? = null,
    topBandHeight: Dp = 0.dp,
    rimColor: Color = ClayGlassRim,
    tappable: Boolean = false
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val lipPx = lipHeight.toPx()
    val pressPx = pressedOffset.toPx().coerceIn(0f, lipPx)
    val corner = CornerRadius(radiusPx, radiusPx)
    val bodyTop = pressPx
    val bodySize = Size(size.width, (size.height - lipPx + pressPx).coerceAtLeast(1f))

    // 1. Soft clay bottom thickness lip + whisper halo (no harsh black border)
    if (lipPx > 0f) {
        drawRoundRect(
            color = lipColor.copy(alpha = 0.30f),
            topLeft = Offset(0f, lipPx + 2.dp.toPx()),
            size = Size(size.width, (size.height - lipPx + 1.dp.toPx()).coerceAtLeast(1f)),
            cornerRadius = corner
        )
        drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, lipPx),
            size = Size(size.width, (size.height - lipPx).coerceAtLeast(1f)),
            cornerRadius = corner
        )
    }

    // 2. Main puffy clay/glass fill
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(0f, bodyTop),
        size = bodySize,
        cornerRadius = corner
    )

    // 3. Optional colored top accent band (cleanly follows outer top corners via clipPath)
    if (topBandColor != null && topBandHeight > 0.dp) {
        val bandH = topBandHeight.toPx().coerceAtMost(bodySize.height * 0.45f)
        val clipPath = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = bodyTop,
                    right = size.width,
                    bottom = bodyTop + bodySize.height,
                    cornerRadius = corner
                )
            )
        }
        drawContext.canvas.save()
        drawContext.canvas.clipPath(clipPath)
        drawRect(
            color = topBandColor,
            topLeft = Offset(0f, bodyTop),
            size = Size(size.width, bandH)
        )
        drawRect(
            color = SurfaceWhite.copy(alpha = 0.25f),
            topLeft = Offset(0f, bodyTop),
            size = Size(size.width, (bandH * 0.35f).coerceAtLeast(3.dp.toPx()))
        )
        drawContext.canvas.restore()
    }

    // 4. Subtle frosted-glass specular top sheen pill (softer on dark fills)
    if (showGlossStripe && topBandColor == null && bodySize.width > 40f && bodySize.height > 20f) {
        val isDark = (fillColor.red * 0.299f + fillColor.green * 0.587f + fillColor.blue * 0.114f) < 0.38f
        val sheenAlpha = if (isDark) 0.13f else 0.24f
        val sheenInset = (radiusPx * 0.62f).coerceAtLeast(14.dp.toPx())
        val sheenWidth = (bodySize.width - sheenInset * 2f).coerceAtLeast(0f)
        val sheenHeight = (bodySize.height * 0.14f).coerceIn(3.dp.toPx(), 7.dp.toPx())
        if (sheenWidth > 16f) {
            drawRoundRect(
                color = SurfaceWhite.copy(alpha = sheenAlpha),
                topLeft = Offset(sheenInset, bodyTop + 3.dp.toPx()),
                size = Size(sheenWidth, sheenHeight),
                cornerRadius = CornerRadius(sheenHeight / 2f, sheenHeight / 2f)
            )
        }
    }

    // 5. Hairline edge in a darker tone of the button's own colour, or a hairline white glass rim on plain cards
    val edge = if (tappable) tapEdgeColor(fillColor, lipColor) else null
    val strokePx = HahoTokens.OutlineHairline.toPx()
    drawRoundRect(
        color = edge ?: rimColor,
        topLeft = Offset(strokePx / 2f, bodyTop + strokePx / 2f),
        size = Size((size.width - strokePx).coerceAtLeast(1f), (bodySize.height - strokePx).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((radiusPx - strokePx / 2f).coerceAtLeast(0f), (radiusPx - strokePx / 2f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )
}

/**
 * Edge colour for a tappable surface: its own lip colour, darkened just enough to be seen on the cream
 * page. Null for fills that are already dark, such as the navy main button.
 *
 * The edge is soft on purpose: the label or icon inside names the button, so WCAG 1.4.11 does not ask
 * 3:1 of it. Pass [TAP_EDGE_STRONG] where the edge is all there is to see, such as a white paint pot.
 */
internal fun tapEdgeColor(fillColor: Color, lipColor: Color, minContrast: Float = TAP_EDGE_SOFT): Color? {
    val page = ClayCreamCanvas.luminance() + 0.05f
    if (page / (fillColor.compositeOver(ClayCreamCanvas).luminance() + 0.05f) >= 4.5f) return null
    val base = lipColor.copy(alpha = 1f)
    var step = 0f
    var edge = base
    while (page / (edge.luminance() + 0.05f) < minContrast && step < 1f) {
        step += 0.05f
        edge = lerp(base, Color.Black, step)
    }
    return edge
}

internal const val TAP_EDGE_SOFT = 1.7f
internal const val TAP_EDGE_STRONG = 3f

/** The soft edge on cream or white, for borders that are not drawn by [clayGlassSurface]. */
internal val SoftTapEdge = tapEdgeColor(ClayCreamCanvas, ClayCardLip) ?: ClayCardLip

/**
 * Staggered spring pop-in entrance when opening a Home room card.
 */
@Composable
fun ClayGlassEntrance(
    delayMillis: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = isReducedMotionEnabled()
    var visible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            visible = true
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "clay_entrance_scale"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "clay_entrance_y"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220),
        label = "clay_entrance_alpha"
    )
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = offsetY
            this.alpha = alpha
        }
    ) {
        content()
    }
}

/**
 * Interactive puffy clay-glass card with bouncy press physics and optional haptic tap.
 */
@Composable
fun ClayGlassCard(
    fillColor: Color,
    lipColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    lipHeight: Dp = 6.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    showGlossStripe: Boolean = true,
    topBandColor: Color? = null,
    topBandHeight: Dp = 0.dp,
    rimColor: Color = ClayGlassRim,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = if (cornerRadius >= 999.dp) Alignment.Center else Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "clay_card_scale"
    )
    val pressedOffset by animateDpAsState(
        targetValue = if (isPressed && onClick != null) (lipHeight - 1.dp).coerceAtLeast(0.dp) else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 80),
        label = "clay_card_press"
    )
    val animatedFill by animateColorAsState(
        targetValue = fillColor,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240),
        label = "clay_card_fill"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clayGlassSurface(
                fillColor = animatedFill,
                lipColor = lipColor,
                cornerRadius = cornerRadius,
                lipHeight = lipHeight,
                pressedOffset = pressedOffset,
                showGlossStripe = showGlossStripe,
                topBandColor = topBandColor,
                topBandHeight = topBandHeight,
                rimColor = rimColor,
                tappable = onClick != null
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            com.example.audio.ClaySoundEffects.tap()
                            onClick()
                        }
                    )
                } else Modifier
            )
            .padding(top = pressedOffset, bottom = (lipHeight - pressedOffset).coerceAtLeast(0.dp))
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Chunky, glossy clay-glass pill button with joyful spring bounce on press.
 */
@Composable
fun ClayGlassButton(
    text: String,
    onClick: () -> Unit,
    fillColor: Color,
    lipColor: Color,
    textColor: Color = SurfaceWhite,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 56.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    textStyle: TextStyle = MaterialTheme.typography.titleMedium
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current

    val scaleX by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "clay_btn_sx"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.91f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "clay_btn_sy"
    )
    val lipHeight = 5.dp
    val pressedOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 4.dp else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 70),
        label = "clay_btn_press"
    )

    val effectiveFill = if (enabled) fillColor else fillColor.copy(alpha = 0.48f)
    val effectiveLip = if (enabled) lipColor else lipColor.copy(alpha = 0.45f)
    val effectiveText = if (enabled) textColor else textColor.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .heightIn(min = height)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .clayGlassSurface(
                fillColor = effectiveFill,
                lipColor = effectiveLip,
                cornerRadius = 999.dp,
                lipHeight = lipHeight,
                pressedOffset = pressedOffset,
                showGlossStripe = true,
                rimColor = ClayGlassRimSoft,
                tappable = enabled
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    com.example.audio.ClaySoundEffects.tap()
                    onClick()
                }
            )
            .padding(top = pressedOffset, bottom = (lipHeight - pressedOffset).coerceAtLeast(0.dp))
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = effectiveText,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = textStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = effectiveText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = if (trailingIcon != null) Modifier.weight(1f, fill = false) else Modifier
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = effectiveText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Two action buttons side by side, or stacked full-width when the row is too narrow for both labels.
 * Each slot must apply the [Modifier] it is given.
 */
@Composable
fun ClayGlassButtonPair(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    secondWeight: Float = 1f
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth < CLAY_BUTTON_PAIR_MIN_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                first(Modifier.weight(1f))
                second(Modifier.weight(secondWeight))
            }
        }
    }
}

/** Below this width, two buttons with an icon and a label like "Lihat Pilihan Lain" no longer fit side by side. */
val CLAY_BUTTON_PAIR_MIN_WIDTH = 460.dp

/**
 * Glossy translucent clay pill badge (for "5 Menit", streak, or subject chips).
 * Pass a larger [maxLines] for long labels: the pill then wraps with softly rounded corners.
 */
@Composable
fun ClayGlassPill(
    text: String,
    fillColor: Color,
    lipColor: Color = ClayCardLip,
    textColor: Color = ClayCocoa,
    icon: ImageVector? = null,
    iconTint: Color = textColor,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    Box(
        modifier = modifier
            .clayGlassSurface(
                fillColor = fillColor,
                lipColor = lipColor,
                cornerRadius = if (maxLines == 1) 999.dp else 16.dp,
                lipHeight = 2.dp,
                showGlossStripe = true,
                rimColor = ClayGlassRim
            )
            .padding(bottom = 2.dp)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = textColor,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Chunky spring-animated clay-glass progress bar with inner glossy highlight streak.
 */
@Composable
fun ClayGlassProgressBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color = Color(0xFFEDE4D8),
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val reducedMotion = isReducedMotionEnabled()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(clamped) { started = true }

    val animatedProgress by animateFloatAsState(
        targetValue = if (started) clamped else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "clay_progress_fill"
    )

    Canvas(
        modifier = modifier
            .widthIn(min = 24.dp)
            .height(height)
            .semantics { contentDescription = "Capaian ${(clamped * 100).toInt()} persen" }
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        // Recessed track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = radius
        )
        // Filled glossy clay capsule
        val fillWidth = (size.width * animatedProgress).coerceAtLeast(
            if (animatedProgress > 0.01f) size.height else 0f
        ).coerceAtMost(size.width)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(fillWidth, size.height),
                cornerRadius = radius
            )
            // Soft glass shine along the upper inner strip
            val shineH = (size.height * 0.30f).coerceAtLeast(2.dp.toPx())
            val inset = (size.height * 0.4f)
            if (fillWidth > inset * 2f) {
                drawRoundRect(
                    color = SurfaceWhite.copy(alpha = 0.42f),
                    topLeft = Offset(inset, size.height * 0.16f),
                    size = Size(fillWidth - inset * 2f, shineH),
                    cornerRadius = CornerRadius(shineH / 2f, shineH / 2f)
                )
            }
        }
    }
}
