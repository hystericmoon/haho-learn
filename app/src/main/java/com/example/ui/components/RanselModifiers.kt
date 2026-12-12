package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkNavy

/**
 * Clean tactile flat surface with subtle bottom-only physical lip (no heavy diagonal comic shadows
 * and zero GPU blur — silky 60fps on Android 7.0 tablets).
 */
fun Modifier.ranselStickerSurface(
    fillColor: Color,
    borderColor: Color = InkNavy,
    shadowColor: Color = InkNavy,
    cornerRadius: Dp = HahoTokens.RadiusMedium,
    borderWidth: Dp = HahoTokens.OutlineStandard,
    shadowOffsetX: Dp = 0.dp,
    shadowOffsetY: Dp = HahoTokens.ShadowMedium,
    pressedOffset: Dp = 0.dp
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val strokePx = borderWidth.toPx()
    val lipY = shadowOffsetY.toPx()
    val lipX = shadowOffsetX.toPx().coerceAtMost(1.dp.toPx())
    val pressPx = pressedOffset.toPx().coerceAtMost(lipY)
    val corner = CornerRadius(radiusPx, radiusPx)

    // 1. Crisp bottom tactile lip (anchored directly beneath the surface)
    if (lipY > 0f) {
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(lipX, lipY),
            size = Size(size.width, size.height),
            cornerRadius = corner
        )
    }

    // 2. Main flat matte fill (depresses cleanly into the lip on touch-down)
    val bodyTopLeft = Offset(0f, pressPx)
    drawRoundRect(
        color = fillColor,
        topLeft = bodyTopLeft,
        size = Size(size.width, size.height),
        cornerRadius = corner
    )

    // 3. Crisp hairline or standard outline (skipped when borderWidth == 0dp)
    if (strokePx > 0f) {
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(bodyTopLeft.x + strokePx / 2f, bodyTopLeft.y + strokePx / 2f),
            size = Size(
                (size.width - strokePx).coerceAtLeast(0f),
                (size.height - strokePx).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(
                (radiusPx - strokePx / 2f).coerceAtLeast(0f),
                (radiusPx - strokePx / 2f).coerceAtLeast(0f)
            ),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Calm, airy flat cream studio canvas (replaces busy dotted paper for gallery-level clarity).
 */
fun Modifier.notebookDotBackground(
    backgroundColor: Color = CanvasCream,
    @Suppress("UNUSED_PARAMETER") dotColor: Color = BorderWarm,
    @Suppress("UNUSED_PARAMETER") spacing: Dp = 24.dp,
    @Suppress("UNUSED_PARAMETER") dotRadius: Dp = 1.dp
): Modifier = this.drawBehind {
    drawRect(color = backgroundColor)
}
