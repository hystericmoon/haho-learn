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
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.PaperDot

/**
 * Draws the signature Ransel Stiker flat hard offset shadow (down-right) + pastel fill + thick
 * uniform dark purple outline. Uses pure Canvas drawRoundRect for 60fps performance on Android 7
 * tablets with weak GPUs (zero Gaussian blur cost).
 */
fun Modifier.ranselStickerSurface(
    fillColor: Color,
    borderColor: Color = InkPurple,
    shadowColor: Color = InkPurple,
    cornerRadius: Dp = HahoTokens.RadiusMedium,
    borderWidth: Dp = HahoTokens.OutlineStandard,
    shadowOffsetX: Dp = HahoTokens.ShadowMedium,
    shadowOffsetY: Dp = HahoTokens.ShadowMedium,
    pressedOffset: Dp = 0.dp
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val strokePx = borderWidth.toPx()
    val sx = shadowOffsetX.toPx()
    val sy = shadowOffsetY.toPx()
    val pressPx = pressedOffset.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)

    // 1. Hard offset shadow anchored at bottom-right
    if (sx > 0f || sy > 0f) {
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(sx, sy),
            size = Size(size.width, size.height),
            cornerRadius = corner
        )
    }

    // 2. Main card body (shifts toward shadow when pressed)
    val bodyTopLeft = Offset(pressPx, pressPx)
    drawRoundRect(
        color = fillColor,
        topLeft = bodyTopLeft,
        size = Size(size.width, size.height),
        cornerRadius = corner
    )

    // 3. Crisp uniform outline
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

/**
 * Lightweight warm notebook dot-grid background for Ransel Stiker boards.
 */
fun Modifier.notebookDotBackground(
    backgroundColor: Color = CanvasCream,
    dotColor: Color = PaperDot,
    spacing: Dp = 24.dp,
    dotRadius: Dp = 1.6.dp
): Modifier = this.drawBehind {
    drawRect(color = backgroundColor)
    val step = spacing.toPx()
    val r = dotRadius.toPx()
    if (step <= 0f) return@drawBehind
    var y = step * 0.6f
    while (y < size.height) {
        var x = step * 0.6f
        while (x < size.width) {
            drawCircle(
                color = dotColor,
                radius = r,
                center = Offset(x, y)
            )
            x += step
        }
        y += step
    }
}
