package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DisabledFill
import com.example.ui.theme.DisabledInk
import com.example.ui.theme.FeedbackCorrectAccent
import com.example.ui.theme.FeedbackCorrectBg
import com.example.ui.theme.FeedbackRetryAccent
import com.example.ui.theme.FeedbackRetryBg
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite

/**
 * Tactile Ransel Stiker Tile (Card) with thick #2A1B4A outline and hard offset shadow.
 * Supports clickable press-down shift or static presentation.
 */
@Composable
fun HahoTile(
    modifier: Modifier = Modifier,
    fillColor: Color = SurfaceWhite,
    borderColor: Color = InkPurple,
    cornerRadius: Dp = HahoTokens.RadiusMedium,
    shadowSize: Dp = HahoTokens.ShadowMedium,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && onClick != null && enabled) shadowSize - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 70),
        label = "tile_press"
    )

    val effectiveFill = if (enabled) fillColor else DisabledFill

    Box(
        modifier = modifier
            .padding(end = shadowSize, bottom = shadowSize)
            .then(
                if (onClick != null) {
                    // sizeIn (not defaultMinSize) so an outer heightIn() cannot shrink the target below 48dp
                    Modifier.sizeIn(minWidth = HahoTokens.TouchTargetMin, minHeight = HahoTokens.TouchTargetMin)
                } else {
                    Modifier.defaultMinSize(minWidth = HahoTokens.TouchTargetMin, minHeight = HahoTokens.TouchTargetMin)
                }
            )
            .ranselStickerSurface(
                fillColor = effectiveFill,
                borderColor = borderColor,
                shadowColor = borderColor,
                cornerRadius = cornerRadius,
                shadowOffsetX = shadowSize,
                shadowOffsetY = shadowSize,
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
            .offset(x = pressOffset, y = pressOffset)
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Chunky tactile Ransel Stiker Button with press-down depth.
 */
@Composable
fun HahoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = SunYellow,
    textColor: Color = InkPurple,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    shadowSize: Dp = HahoTokens.ShadowMedium,
    cornerRadius: Dp = HahoTokens.RadiusMedium,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) shadowSize - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 65),
        label = "btn_press"
    )
    val bgColor = if (enabled) fillColor else DisabledFill
    val fgColor = if (enabled) textColor else DisabledInk

    Box(
        modifier = modifier
            .padding(end = shadowSize, bottom = shadowSize)
            .sizeIn(minWidth = HahoTokens.TouchTargetMin, minHeight = 52.dp)
            .ranselStickerSurface(
                fillColor = bgColor,
                borderColor = InkPurple,
                shadowColor = InkPurple,
                cornerRadius = cornerRadius,
                shadowOffsetX = shadowSize,
                shadowOffsetY = shadowSize,
                pressedOffset = pressOffset
            )
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .offset(x = pressOffset, y = pressOffset)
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
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Circular tactile sticker icon button (minimum 48dp touch target).
 */
@Composable
fun HahoIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = SurfaceWhite,
    iconTint: Color = InkPurple,
    size: Dp = 48.dp,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shadow = HahoTokens.ShadowSmall
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) shadow - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 65),
        label = "icon_btn_press"
    )
    Box(
        modifier = modifier
            .padding(end = shadow, bottom = shadow)
            .size(size)
            .ranselStickerSurface(
                fillColor = if (enabled) fillColor else DisabledFill,
                borderColor = InkPurple,
                shadowColor = InkPurple,
                cornerRadius = size / 2,
                borderWidth = 2.5.dp,
                shadowOffsetX = shadow,
                shadowOffsetY = shadow,
                pressedOffset = pressOffset
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .offset(x = pressOffset, y = pressOffset),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) iconTint else DisabledInk,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Thick-outlined Ransel Stiker Progress Bar with subtle highlight band.
 */
@Composable
fun HahoProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = KomoGreen,
    trackColor: Color = SurfaceWhite,
    height: Dp = 20.dp,
    label: String? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 260),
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
                .semantics { contentDescription = "Capaian ${(clamped * 100).toInt()} persen" }
        ) {
            val strokePx = 2.8.dp.toPx()
            val shadowPx = 3.dp.toPx()
            val radius = CornerRadius(size.height / 2f, size.height / 2f)

            // Offset hard shadow
            drawRoundRect(
                color = InkPurple,
                topLeft = Offset(shadowPx, shadowPx),
                size = Size(size.width - shadowPx, size.height - shadowPx),
                cornerRadius = radius
            )

            val barWidth = size.width - shadowPx
            val barHeight = size.height - shadowPx

            // Track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = Size(barWidth, barHeight),
                cornerRadius = radius
            )

            // Fill
            val fillWidth = (barWidth * animatedProgress).coerceAtLeast(
                if (animatedProgress > 0f) barHeight else 0f
            )
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth.coerceAtMost(barWidth), barHeight),
                    cornerRadius = radius
                )
                // Crisp sticker shine stripe
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(barHeight * 0.35f, barHeight * 0.22f),
                    size = Size(
                        (fillWidth - barHeight * 0.7f).coerceAtLeast(0f),
                        barHeight * 0.22f
                    ),
                    cornerRadius = CornerRadius(barHeight * 0.15f, barHeight * 0.15f)
                )
            }

            // Thick border
            drawRoundRect(
                color = InkPurple,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(barWidth - strokePx, barHeight - strokePx),
                cornerRadius = radius,
                style = Stroke(width = strokePx)
            )
        }

        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = InkPurple
            )
        }
    }
}

/**
 * Die-cut white-bordered sticker pill badge for CP tags, stars, kelas, and rewards.
 */
@Composable
fun HahoStickerBadge(
    text: String,
    modifier: Modifier = Modifier,
    fillColor: Color = PastelButter,
    icon: ImageVector? = null,
    iconTint: Color = InkPurple
) {
    Row(
        modifier = modifier
            .background(SurfaceWhite, RoundedCornerShape(HahoTokens.RadiusPill))
            .padding(2.dp)
            .background(fillColor, RoundedCornerShape(HahoTokens.RadiusPill))
            .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusPill))
            .padding(horizontal = 12.dp, vertical = 5.dp),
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
            style = MaterialTheme.typography.labelMedium,
            color = InkPurple,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Ransel Stiker Feedback Sheet shown after answering a practice item.
 * Includes Komo's faceless reaction pose, encouraging message, step-by-step explanation,
 * CP reference badge, and Next/Finish button.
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
    /** Tablet layouts ask for a bigger continue button. */
    buttonMinHeight: Dp = Dp.Unspecified,
    /** Tablet layouts: 22sp title, 18sp explanation, 72dp Komo; narrow sheets stack the button below. */
    large: Boolean = false
) {
    val buttonSize = if (buttonMinHeight != Dp.Unspecified) {
        Modifier.heightIn(min = buttonMinHeight + HahoTokens.ShadowMedium)
    } else Modifier
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(180)),
        modifier = modifier
    ) {
        val sheetBg = if (isCorrect) FeedbackCorrectBg else FeedbackRetryBg
        val buttonBg = if (isCorrect) FeedbackCorrectAccent else FeedbackRetryAccent
        val title = if (isCorrect) "Masyaallah, tepat!" else "Hampir tepat! Yuk, lihat caranya."

        HahoTile(
            fillColor = sheetBg,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_sheet")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= (if (large) 640.dp else 520.dp)
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        KomoMascot(
                            pose = if (isCorrect) KomoPose.CHEERING else KomoPose.TRY_AGAIN,
                            size = 72.dp,
                            animate = false,
                            contentDesc = if (isCorrect) "Komo bersorak" else "Komo menyemangati"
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
                                    tint = if (isCorrect) KomoGreen else FeedbackRetryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = title,
                                    style = if (large) MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp)
                                    else MaterialTheme.typography.headlineSmall,
                                    color = InkPurple
                                )
                            }
                            Text(
                                text = explanation,
                                style = (if (large) MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp)
                                else MaterialTheme.typography.bodyMedium).copy(fontWeight = FontWeight.SemiBold),
                                color = InkPurple
                            )
                        }

                        HahoButton(
                            text = buttonLabel,
                            onClick = onContinue,
                            fillColor = buttonBg,
                            textColor = InkPurple,
                            modifier = buttonSize
                                .then(if (large) Modifier.widthIn(min = 200.dp) else Modifier)
                                .testTag("feedback_continue_button")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KomoMascot(
                                pose = if (isCorrect) KomoPose.CHEERING else KomoPose.TRY_AGAIN,
                                size = if (large) 72.dp else 54.dp,
                                animate = false,
                                contentDesc = if (isCorrect) "Komo bersorak" else "Komo menyemangati"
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
                                        tint = if (isCorrect) KomoGreen else FeedbackRetryAccent,
                                        modifier = Modifier.size(if (large) 26.dp else 20.dp)
                                    )
                                    Text(
                                        text = title,
                                        style = if (large) MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp)
                                        else MaterialTheme.typography.titleMedium,
                                        color = InkPurple
                                    )
                                }
                                Text(
                                    text = explanation,
                                    style = (if (large) MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp)
                                    else MaterialTheme.typography.bodySmall).copy(fontWeight = FontWeight.SemiBold),
                                    color = InkPurple
                                )
                            }
                        }
                        HahoButton(
                            text = buttonLabel,
                            onClick = onContinue,
                            fillColor = buttonBg,
                            textColor = InkPurple,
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
 * Shared multiple-choice option tile. After checking, the correct option gets a green tint plus a
 * check icon, the child's wrong pick gets an orange tint plus a close icon, and the rest fade back.
 * Colour is never the only signal: icon and semantics state carry the same information.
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
    badgeSize: Dp = 34.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    /** Tablet tiles: minimum visible height; content is centred vertically inside it. */
    minHeight: Dp = Dp.Unspecified
) {
    val fill = when (optionState) {
        AnswerOptionState.CORRECT -> FeedbackCorrectBg
        AnswerOptionState.WRONG -> FeedbackRetryBg
        AnswerOptionState.SELECTED -> PastelSky
        AnswerOptionState.DIMMED -> SurfaceMuted
        AnswerOptionState.IDLE -> SurfaceWhite
    }
    val inkColor = if (optionState == AnswerOptionState.DIMMED) InkPurpleMuted else InkPurple
    val stateText = when (optionState) {
        AnswerOptionState.CORRECT -> "Jawaban benar"
        AnswerOptionState.WRONG -> "Jawabanmu, belum tepat"
        else -> null
    }
    HahoTile(
        fillColor = fill,
        cornerRadius = HahoTokens.RadiusMedium,
        shadowSize = if (optionState == AnswerOptionState.DIMMED) 2.dp else HahoTokens.ShadowSmall,
        contentPadding = contentPadding,
        onClick = if (locked) null else onClick,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (minHeight != Dp.Unspecified) Modifier.heightIn(min = minHeight + HahoTokens.ShadowSmall)
                else Modifier
            )
            .semantics(mergeDescendants = true) {
                if (stateText != null) stateDescription = stateText
                selected = optionState == AnswerOptionState.SELECTED
            }
    ) {
        Row(
            modifier = if (minHeight != Dp.Unspecified) Modifier.fillMaxHeight() else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .background(
                        if (optionState == AnswerOptionState.SELECTED) SunYellow else PaperWarm,
                        CircleShape
                    )
                    .border(2.dp, InkPurple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = letter, style = MaterialTheme.typography.titleMedium, color = InkPurple)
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
                    tint = InkPurple,
                    modifier = Modifier.size(28.dp)
                )
                AnswerOptionState.WRONG -> Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = InkPurple,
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
