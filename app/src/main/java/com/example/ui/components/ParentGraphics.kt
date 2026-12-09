package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.InkPurple
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

/**
 * U5 Parent Area illustration (per assets.md): flat-vector padlock with a key
 * in Ransel Stiker style (#2A1B4A thick outlines, pastel fills, hard offset shadow).
 */
@Composable
fun PadlockKeyIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Ilustrasi gembok dan kunci area orang tua" }
    ) {
        val u = this.size.minDimension / 96f
        val stroke = Stroke(width = 3.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shadow = 3.5f * u

        // Padlock shackle arch
        drawArc(
            color = InkPurple,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(22f * u, 10f * u),
            size = Size(36f * u, 38f * u),
            style = Stroke(width = 9f * u, cap = StrokeCap.Round)
        )
        drawArc(
            color = SurfaceWhite,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(22f * u, 10f * u),
            size = Size(36f * u, 38f * u),
            style = Stroke(width = 4.2f * u, cap = StrokeCap.Round)
        )

        // Padlock body (hard offset shadow + SunYellow fill + outline)
        val bodyPos = Offset(14f * u, 36f * u)
        val bodySize = Size(52f * u, 44f * u)
        val corner = CornerRadius(12f * u, 12f * u)
        drawRoundRect(InkPurple, Offset(bodyPos.x + shadow, bodyPos.y + shadow), bodySize, corner)
        drawRoundRect(SunYellow, bodyPos, bodySize, corner)
        drawRoundRect(InkPurple, bodyPos, bodySize, corner, style = stroke)

        // Keyhole
        drawCircle(InkPurple, radius = 5.5f * u, center = Offset(40f * u, 54f * u))
        drawRoundRect(
            color = InkPurple,
            topLeft = Offset(37.5f * u, 56f * u),
            size = Size(5f * u, 12f * u),
            cornerRadius = CornerRadius(2.5f * u, 2.5f * u)
        )

        // Key on bottom-right (PastelSky)
        val keyHead = Offset(75f * u, 60f * u)
        drawCircle(InkPurple, radius = 12f * u, center = Offset(keyHead.x + shadow * 0.7f, keyHead.y + shadow * 0.7f))
        drawCircle(PastelSky, radius = 12f * u, center = keyHead)
        drawCircle(InkPurple, radius = 12f * u, center = keyHead, style = stroke)
        drawCircle(SurfaceWhite, radius = 4.5f * u, center = keyHead)
        drawCircle(InkPurple, radius = 4.5f * u, center = keyHead, style = Stroke(2.2f * u))

        // Key shaft
        drawRoundRect(
            color = PastelSky,
            topLeft = Offset(71.5f * u, 70f * u),
            size = Size(7f * u, 18f * u),
            cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
        )
        drawRoundRect(
            color = InkPurple,
            topLeft = Offset(71.5f * u, 70f * u),
            size = Size(7f * u, 18f * u),
            cornerRadius = CornerRadius(3.5f * u, 3.5f * u),
            style = stroke
        )
        // Key tooth
        drawLine(
            color = InkPurple,
            start = Offset(78.5f * u, 82f * u),
            end = Offset(85f * u, 82f * u),
            strokeWidth = 3.2f * u,
            cap = StrokeCap.Round
        )
    }
}
