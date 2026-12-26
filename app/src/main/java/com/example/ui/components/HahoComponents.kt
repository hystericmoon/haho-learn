package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.DisabledFill
import com.example.ui.theme.DisabledInk
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralPink
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.FeedbackCorrectBg
import com.example.ui.theme.FeedbackRetryAccent
import com.example.ui.theme.FeedbackRetryBg
import com.example.ui.theme.FiveStripeColors
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

// Emil Design Eng strong ease-out curve for crisp, responsive micro-interactions
val StudioEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * Signature 5-color crayon & paper divider stripe placed beneath crisp white headers.
 */
@Composable
fun FiveColorStripe(
    modifier: Modifier = Modifier,
    height: Dp = HahoTokens.StripeHeight
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .crayonTextureOverlay(alpha = 0.25f)
    ) {
        FiveStripeColors.forEach { color ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

/**
 * Minimalist 4-shape Bauhaus brand emblem paired with the plain solid-navy Sour Gummy wordmark.
 */
@Composable
fun HahoBrandMark(
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    titleColor: Color = InkNavy
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val half = size.minDimension / 2f
            val gap = size.minDimension * 0.08f
            val cell = half - gap / 2f
            // Top-left: Aqua rounded square
            drawRoundRect(
                color = AquaPrimary,
                topLeft = Offset.Zero,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.25f, cell * 0.25f)
            )
            // Top-right: Terracotta circle
            drawCircle(
                color = TerracottaCoral,
                radius = cell / 2f,
                center = Offset(half + gap / 2f + cell / 2f, cell / 2f)
            )
            // Bottom-left: Marigold quarter/rounded square
            drawRoundRect(
                color = MarigoldAmber,
                topLeft = Offset(0f, half + gap / 2f),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
            )
            // Bottom-right: Periwinkle triangle
            val tri = Path().apply {
                moveTo(half + gap / 2f + cell / 2f, half + gap / 2f)
                lineTo(size.width, size.height)
                lineTo(half + gap / 2f, size.height)
                close()
            }
            drawPath(tri, color = PeriwinkleBlue)
        }
        Text(
            text = "Haho Learn",
            style = titleStyle,
            color = titleColor,
            maxLines = 1
        )
    }
}

/**
 * Clean flat studio card/tile with subtle border & optional instant touch-down press physics.
 */
@Composable
fun HahoTile(
    modifier: Modifier = Modifier,
    fillColor: Color = SurfaceWhite,
    borderColor: Color = BorderWarm,
    cornerRadius: Dp = HahoTokens.RadiusMedium,
    shadowSize: Dp = HahoTokens.ShadowSmall,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = isReducedMotionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && enabled && !reducedMotion) 0.978f else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 110, easing = StudioEaseOut),
        label = "tile_scale"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && onClick != null && enabled && !reducedMotion) shadowSize.coerceAtMost(2.dp) else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 100, easing = StudioEaseOut),
        label = "tile_press"
    )

    val effectiveFill = if (enabled) fillColor else DisabledFill
    val effectiveShadow = if (onClick != null) shadowSize else shadowSize.coerceAtMost(2.dp)
    val lipColor = if (borderColor == InkNavy) InkNavy.copy(alpha = 0.85f) else BorderWarm

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = effectiveShadow)
            .then(
                if (onClick != null) {
                    Modifier.sizeIn(minWidth = HahoTokens.TouchTargetMin, minHeight = HahoTokens.TouchTargetMin)
                } else {
                    Modifier.defaultMinSize(minWidth = HahoTokens.TouchTargetMin, minHeight = HahoTokens.TouchTargetMin)
                }
            )
            .ranselStickerSurface(
                fillColor = effectiveFill,
                borderColor = borderColor,
                shadowColor = lipColor,
                cornerRadius = cornerRadius,
                borderWidth = if (borderColor == InkNavy) HahoTokens.OutlineStandard else HahoTokens.OutlineThin,
                shadowOffsetX = 0.dp,
                shadowOffsetY = effectiveShadow,
                pressedOffset = pressOffset
            )
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Tactile studio pill button (Chicago Montessori / Bunky / Limbus spirit).
 * Responds instantaneously on pointer-down with scale(0.97f) + tactile lip press.
 */
@Composable
fun HahoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = InkBlack,
    textColor: Color = Color.Unspecified,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    shadowSize: Dp = HahoTokens.ShadowSmall,
    cornerRadius: Dp = HahoTokens.RadiusPill,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    borderColor: Color? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.968f else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 115, easing = StudioEaseOut),
        label = "btn_scale"
    )
    val bgColor = if (enabled) fillColor else DisabledFill
    val resolvedTextColor = if (textColor != Color.Unspecified) {
        textColor
    } else {
        if (fillColor.luminance() > 0.34f) InkNavy else SurfaceWhite
    }
    val fgColor = if (enabled) resolvedTextColor else DisabledInk
    val isDarkSolid = bgColor == InkBlack || bgColor == InkNavy
    val effectiveBorder = borderColor ?: if (isDarkSolid) Color.Transparent else InkNavy
    val effectiveBorderWidth = if (effectiveBorder == Color.Transparent) 0.dp else HahoTokens.OutlineStandard
    val effectiveLip = if (isDarkSolid || !enabled) 0.dp else shadowSize.coerceAtMost(3.dp)
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled && effectiveLip > 0.dp && !reducedMotion) effectiveLip - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 95, easing = StudioEaseOut),
        label = "btn_lip"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = effectiveLip)
            .sizeIn(minWidth = HahoTokens.TouchTargetMin, minHeight = 52.dp)
            .ranselStickerSurface(
                fillColor = bgColor,
                borderColor = effectiveBorder,
                shadowColor = InkNavy,
                cornerRadius = cornerRadius,
                borderWidth = effectiveBorderWidth,
                shadowOffsetX = 0.dp,
                shadowOffsetY = effectiveLip,
                pressedOffset = pressOffset
            )
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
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
                    tint = fgColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = if (trailingIcon != null) Modifier.weight(1f, fill = false) else Modifier
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Limbus Studio Electro style circular icon button (minimum 48dp touch target, instant touch-down).
 */
@Composable
fun HahoIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = SurfaceWhite,
    iconTint: Color = InkNavy,
    size: Dp = 48.dp,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.94f else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 110, easing = StudioEaseOut),
        label = "icon_scale"
    )
    val bgColor = if (enabled) fillColor else DisabledFill
    val resolvedLip = when {
        !enabled -> ClayCardLip.copy(alpha = 0.45f)
        bgColor == ClayCocoa || bgColor == InkBlack || bgColor == InkNavy -> ClayCocoaLip
        bgColor == SurfaceWhite || bgColor == ClayGlassWhite || bgColor == Color(0xFFFEF9EB) -> ClayCardLip
        else -> bgColor.copy(
            red = (bgColor.red * 0.78f).coerceIn(0f, 1f),
            green = (bgColor.green * 0.78f).coerceIn(0f, 1f),
            blue = (bgColor.blue * 0.78f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .clayGlassSurface(
                fillColor = bgColor,
                lipColor = resolvedLip,
                cornerRadius = 999.dp,
                lipHeight = 3.dp
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) iconTint else DisabledInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Clean Bauhaus pill progress bar (zero heavy offset shadows, crisp smooth fill).
 */
@Composable
fun HahoProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = PeriwinkleBlue,
    trackColor: Color = SurfaceMuted,
    height: Dp = 14.dp,
    label: String? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val reducedMotion = isReducedMotionEnabled()
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240, easing = StudioEaseOut),
        label = "progress_fill"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .crayonTextureOverlay(alpha = 0.22f)
                .semantics { contentDescription = "Capaian ${(clamped * 100).toInt()} persen" }
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            val fillWidth = (size.width * animatedProgress).coerceAtLeast(
                if (animatedProgress > 0f) size.height else 0f
            )
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth.coerceAtMost(size.width), size.height),
                    cornerRadius = radius
                )
            }
        }

        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = InkNavy
            )
        }
    }
}

/**
 * Crisp flat studio pill badge (zero noisy double borders).
 */
@Composable
fun HahoStickerBadge(
    text: String,
    modifier: Modifier = Modifier,
    fillColor: Color = SunnyYellow,
    icon: ImageVector? = null,
    iconTint: Color = InkNavy,
    textColor: Color = InkNavy
) {
    Row(
        modifier = modifier
            .background(fillColor, CircleShape)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Energetic Chartreuse Lime (#DDE062) / Blush Peach (#F5C5A8) Feedback Banner.
 * Enters from scale 0.96f + slide in 220ms ease-out; exits faster (150ms).
 * Pairs 100%-inanimate Perahu Kertas Komo + icon + clear Bahasa Indonesia + sharp Jet Black pill CTA.
 */
@Composable
fun HahoFeedbackSheet(
    visible: Boolean,
    isCorrect: Boolean,
    explanation: String,
    @Suppress("UNUSED_PARAMETER") cpRef: String,
    buttonLabel: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    buttonMinHeight: Dp = Dp.Unspecified,
    large: Boolean = false
) {
    val buttonSize = if (buttonMinHeight != Dp.Unspecified) {
        Modifier.heightIn(min = buttonMinHeight)
    } else Modifier

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 3 },
            animationSpec = tween(220, easing = StudioEaseOut)
        ) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(220, easing = StudioEaseOut)
        ) + fadeIn(tween(180)),
        exit = slideOutVertically(
            targetOffsetY = { it / 3 },
            animationSpec = tween(150, easing = StudioEaseOut)
        ) + fadeOut(tween(140)),
        modifier = modifier
    ) {
        val sheetBg = if (isCorrect) ClayMintTint else ClayCoralTint
        val sheetLip = if (isCorrect) ClayMintLip.copy(alpha = 0.45f) else ClayCoralLip.copy(alpha = 0.45f)
        val title = if (isCorrect) "Hebat sekali!" else "Hampir tepat! Yuk, lihat caranya."

        ClayGlassCard(
            fillColor = sheetBg,
            lipColor = sheetLip,
            cornerRadius = 24.dp,
            lipHeight = 5.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_sheet")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= (if (large) 620.dp else 500.dp)
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        KomoMascot(
                            pose = if (isCorrect) KomoPose.CHEERING else KomoPose.TRY_AGAIN,
                            size = 64.dp,
                            animate = false,
                            contentDesc = if (isCorrect) "Perahu Komo bersinar" else "Perahu Komo menyemangati"
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = if (isCorrect) ClayCocoa else FeedbackRetryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = title,
                                    style = if (large) MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 29.sp)
                                    else MaterialTheme.typography.headlineSmall,
                                    color = ClayCocoa
                                )
                            }
                            Text(
                                text = explanation,
                                style = (if (large) MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp)
                                else MaterialTheme.typography.bodyMedium).copy(fontWeight = FontWeight.SemiBold),
                                color = ClayCocoa
                            )
                        }

                        ClayGlassButton(
                            text = buttonLabel,
                            onClick = onContinue,
                            fillColor = ClayCocoa,
                            lipColor = ClayCocoaLip,
                            textColor = SurfaceWhite,
                            modifier = buttonSize
                                .then(if (large) Modifier.widthIn(min = 180.dp) else Modifier)
                                .testTag("feedback_continue_button")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KomoMascot(
                                pose = if (isCorrect) KomoPose.CHEERING else KomoPose.TRY_AGAIN,
                                size = if (large) 62.dp else 50.dp,
                                animate = false,
                                contentDesc = if (isCorrect) "Perahu Komo bersinar" else "Perahu Komo menyemangati"
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = if (isCorrect) ClayCocoa else FeedbackRetryAccent,
                                        modifier = Modifier.size(if (large) 24.dp else 20.dp)
                                    )
                                    Text(
                                        text = title,
                                        style = if (large) MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 27.sp)
                                        else MaterialTheme.typography.titleMedium,
                                        color = ClayCocoa
                                    )
                                }
                                Text(
                                    text = explanation,
                                    style = (if (large) MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp)
                                    else MaterialTheme.typography.bodySmall).copy(fontWeight = FontWeight.SemiBold),
                                    color = ClayCocoa
                                )
                            }
                        }
                        ClayGlassButton(
                            text = buttonLabel,
                            onClick = onContinue,
                            fillColor = ClayCocoa,
                            lipColor = ClayCocoaLip,
                            textColor = SurfaceWhite,
                            modifier = buttonSize
                                .fillMaxWidth()
                                .testTag("feedback_continue_button")
                        )
                    }
                }
            }
        }
    }
}

/** Visual state of one answer option after (or before) the answer is checked. */
enum class AnswerOptionState { IDLE, SELECTED, CORRECT, WRONG, DIMMED }

/**
 * Crisp Bauhaus multiple-choice answer tile (Limbus + Chicago Montessori aesthetic).
 * Selected & correct tiles pop into vibrant Sunlit Aqua (#74C0C0) paired with a crisp checkmark circle.
 */
@Composable
fun HahoAnswerOption(
    letter: String,
    text: String,
    optionState: AnswerOptionState,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge,
    badgeSize: Dp = 36.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    minHeight: Dp = Dp.Unspecified
) {
    val fill = when (optionState) {
        AnswerOptionState.CORRECT -> ClayMintGreen
        AnswerOptionState.WRONG -> ClayCoralTint
        AnswerOptionState.SELECTED -> ClaySkyBlue
        AnswerOptionState.DIMMED -> SurfaceMuted
        AnswerOptionState.IDLE -> ClayGlassWhite
    }
    val lip = when (optionState) {
        AnswerOptionState.CORRECT -> ClayMintLip
        AnswerOptionState.WRONG -> ClayCoralLip
        AnswerOptionState.SELECTED -> ClaySkyLip
        AnswerOptionState.DIMMED -> ClayCardLip.copy(alpha = 0.4f)
        AnswerOptionState.IDLE -> ClayCardLip
    }
    val inkColor = when (optionState) {
        AnswerOptionState.DIMMED -> InkMuted
        else -> ClayCocoa
    }
    val stateText = when (optionState) {
        AnswerOptionState.CORRECT -> "Jawaban benar"
        AnswerOptionState.WRONG -> "Jawabanmu, belum tepat"
        else -> null
    }

    ClayGlassCard(
        fillColor = fill,
        lipColor = lip,
        cornerRadius = 22.dp,
        lipHeight = if (optionState == AnswerOptionState.DIMMED) 1.dp else 5.dp,
        contentPadding = contentPadding,
        onClick = if (locked) null else onClick,
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (minHeight != Dp.Unspecified) Modifier.heightIn(min = minHeight + 5.dp)
                else Modifier
            )
            .semantics(mergeDescendants = true) {
                if (stateText != null) stateDescription = stateText
                selected = optionState == AnswerOptionState.SELECTED
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .background(
                        when (optionState) {
                            AnswerOptionState.SELECTED, AnswerOptionState.CORRECT -> SurfaceWhite
                            AnswerOptionState.WRONG -> SurfaceWhite
                            else -> Color(0xFFFFF8F0)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
            }
            ScriptText(
                text = text,
                style = textStyle,
                color = inkColor,
                modifier = Modifier.weight(1f)
            )
            when (optionState) {
                AnswerOptionState.CORRECT -> Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ClayCocoa,
                    modifier = Modifier.size(28.dp)
                )
                AnswerOptionState.WRONG -> Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = ClayCoralLip,
                    modifier = Modifier.size(28.dp)
                )
                else -> Unit
            }
        }
    }
}

/** Maps submit state to the per-option visual state. */
fun answerOptionState(
    option: String,
    selected: String?,
    correctAnswer: String,
    isSubmitted: Boolean
): AnswerOptionState = when {
    isSubmitted && option == correctAnswer -> AnswerOptionState.CORRECT
    isSubmitted && selected == option -> AnswerOptionState.WRONG
    isSubmitted -> AnswerOptionState.DIMMED
    selected == option -> AnswerOptionState.SELECTED
    else -> AnswerOptionState.IDLE
}
