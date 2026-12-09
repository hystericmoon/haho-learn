package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

/**
 * Lightweight flat-vector Ransel Stiker scene banner for Reading & Pancasila Scenario stories.
 *
 * HARD RULE: All human cast silhouettes (Dimas, Aisyah, Ketut, Butet, Nabila) have strictly
 * smooth blank faceless heads (ZERO eyes, ZERO mouth, ZERO nose). Girls wear modest hijab.
 */
@Composable
fun StorySceneBanner(
    scene: String,
    characters: List<String> = emptyList(),
    height: Dp = 136.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(HahoTokens.RadiusMedium)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(2.5.dp, InkPurple, shape)
            .semantics { contentDescription = "Ilustrasi latar cerita $scene" }
    ) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.6.dp.toPx())

        when (scene) {
            "classroom" -> drawClassroomScene(w, h, stroke)
            "market" -> drawMarketScene(w, h, stroke)
            "beach" -> drawBeachScene(w, h, stroke)
            "park" -> drawParkScene(w, h, stroke)
            else -> drawSchoolYardScene(w, h, stroke)
        }

        // Draw faceless SD kid cast silhouettes standing cleanly in the lower third
        if (characters.isNotEmpty()) {
            val count = characters.size.coerceAtMost(3)
            val startX = w * 0.5f - (count - 1) * (w * 0.14f)
            characters.take(3).forEachIndexed { idx, name ->
                val cx = startX + idx * (w * 0.28f)
                drawFacelessKid(
                    name = name,
                    centerX = cx,
                    groundY = h * 0.94f,
                    scale = h / 136f,
                    stroke = stroke
                )
            }
        }
    }
}

private fun DrawScope.drawSchoolYardScene(w: Float, h: Float, stroke: Stroke) {
    drawRect(PastelSky, size = Size(w, h * 0.72f))
    drawRect(PastelMint, topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))
    drawLine(InkPurple, Offset(0f, h * 0.72f), Offset(w, h * 0.72f), stroke.width)

    // Sun
    drawCircle(SunYellow, radius = h * 0.14f, center = Offset(w * 0.85f, h * 0.22f))
    drawCircle(InkPurple, radius = h * 0.14f, center = Offset(w * 0.85f, h * 0.22f), style = stroke)

    // Big leafy tree on left
    drawRect(PastelPeach, Offset(w * 0.12f, h * 0.44f), Size(w * 0.05f, h * 0.30f))
    drawRect(InkPurple, Offset(w * 0.12f, h * 0.44f), Size(w * 0.05f, h * 0.30f), style = stroke)
    drawCircle(KomoGreen, radius = h * 0.22f, center = Offset(w * 0.145f, h * 0.32f))
    drawCircle(InkPurple, radius = h * 0.22f, center = Offset(w * 0.145f, h * 0.32f), style = stroke)

    // Flagpole on right
    val poleX = w * 0.74f
    drawLine(InkPurple, Offset(poleX, h * 0.16f), Offset(poleX, h * 0.72f), stroke.width * 1.2f)
    drawRect(KomoOrange, Offset(poleX, h * 0.18f), Size(w * 0.10f, h * 0.08f))
    drawRect(SurfaceWhite, Offset(poleX, h * 0.26f), Size(w * 0.10f, h * 0.08f))
    drawRect(InkPurple, Offset(poleX, h * 0.18f), Size(w * 0.10f, h * 0.16f), style = stroke)
}

private fun DrawScope.drawClassroomScene(w: Float, h: Float, stroke: Stroke) {
    drawRect(PaperWarm, size = Size(w, h * 0.75f))
    drawRect(PastelPeach.copy(alpha = 0.7f), topLeft = Offset(0f, h * 0.75f), size = Size(w, h * 0.25f))
    drawLine(InkPurple, Offset(0f, h * 0.75f), Offset(w, h * 0.75f), stroke.width)

    // Blackboard
    val boardLeft = w * 0.20f
    val boardTop = h * 0.14f
    val boardSize = Size(w * 0.60f, h * 0.44f)
    drawRoundRect(KomoGreen, Offset(boardLeft, boardTop), boardSize, CornerRadius(10f, 10f))
    drawRoundRect(InkPurple, Offset(boardLeft, boardTop), boardSize, CornerRadius(10f, 10f), style = stroke)

    // Window on left
    drawRoundRect(PastelSky, Offset(w * 0.04f, h * 0.16f), Size(w * 0.11f, h * 0.32f), CornerRadius(8f, 8f))
    drawRoundRect(InkPurple, Offset(w * 0.04f, h * 0.16f), Size(w * 0.11f, h * 0.32f), CornerRadius(8f, 8f), style = stroke)

    // Decorative poster on right
    drawRoundRect(PastelButter, Offset(w * 0.85f, h * 0.18f), Size(w * 0.10f, h * 0.26f), CornerRadius(6f, 6f))
    drawRoundRect(InkPurple, Offset(w * 0.85f, h * 0.18f), Size(w * 0.10f, h * 0.26f), CornerRadius(6f, 6f), style = stroke)
}

private fun DrawScope.drawMarketScene(w: Float, h: Float, stroke: Stroke) {
    drawRect(PastelButter.copy(alpha = 0.55f), size = Size(w, h * 0.72f))
    drawRect(PastelPeach.copy(alpha = 0.6f), topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))
    drawLine(InkPurple, Offset(0f, h * 0.72f), Offset(w, h * 0.72f), stroke.width)

    // Striped market awning
    val stripeCount = 8
    val stripeW = w / stripeCount
    for (i in 0 until stripeCount) {
        val fill = if (i % 2 == 0) PastelPink else SurfaceWhite
        drawRect(fill, Offset(i * stripeW, 0f), Size(stripeW, h * 0.26f))
        drawRect(InkPurple, Offset(i * stripeW, 0f), Size(stripeW, h * 0.26f), style = stroke)
    }

    // Fruit baskets
    val baskets = listOf(w * 0.18f to KomoOrange, w * 0.50f to KomoGreen, w * 0.82f to SunYellow)
    baskets.forEach { (cx, fruitColor) ->
        drawCircle(fruitColor, radius = h * 0.11f, center = Offset(cx, h * 0.56f))
        drawCircle(InkPurple, radius = h * 0.11f, center = Offset(cx, h * 0.56f), style = stroke)
        drawRoundRect(PastelButter, Offset(cx - w * 0.08f, h * 0.58f), Size(w * 0.16f, h * 0.14f), CornerRadius(6f, 6f))
        drawRoundRect(InkPurple, Offset(cx - w * 0.08f, h * 0.58f), Size(w * 0.16f, h * 0.14f), CornerRadius(6f, 6f), style = stroke)
    }
}

private fun DrawScope.drawBeachScene(w: Float, h: Float, stroke: Stroke) {
    drawRect(PastelSky, size = Size(w, h * 0.52f))
    drawRect(Color(0xFF6BC2F5), topLeft = Offset(0f, h * 0.52f), size = Size(w, h * 0.22f))
    drawRect(PastelButter, topLeft = Offset(0f, h * 0.74f), size = Size(w, h * 0.26f))
    drawLine(InkPurple, Offset(0f, h * 0.52f), Offset(w, h * 0.52f), stroke.width)
    drawLine(InkPurple, Offset(0f, h * 0.74f), Offset(w, h * 0.74f), stroke.width)

    // Sun
    drawCircle(SunYellow, radius = h * 0.13f, center = Offset(w * 0.84f, h * 0.22f))
    drawCircle(InkPurple, radius = h * 0.13f, center = Offset(w * 0.84f, h * 0.22f), style = stroke)

    // Mangrove shrubs on left
    listOf(w * 0.12f, w * 0.24f).forEach { mx ->
        drawCircle(KomoGreen, radius = h * 0.16f, center = Offset(mx, h * 0.58f))
        drawCircle(InkPurple, radius = h * 0.16f, center = Offset(mx, h * 0.58f), style = stroke)
    }

    // Small fishing boat
    val boatPath = Path().apply {
        moveTo(w * 0.58f, h * 0.58f)
        lineTo(w * 0.76f, h * 0.58f)
        lineTo(w * 0.72f, h * 0.68f)
        lineTo(w * 0.62f, h * 0.68f)
        close()
    }
    drawPath(boatPath, PastelPeach)
    drawPath(boatPath, InkPurple, style = stroke)
    val sail = Path().apply {
        moveTo(w * 0.67f, h * 0.34f)
        lineTo(w * 0.74f, h * 0.56f)
        lineTo(w * 0.67f, h * 0.56f)
        close()
    }
    drawPath(sail, SurfaceWhite)
    drawPath(sail, InkPurple, style = stroke)
}

private fun DrawScope.drawParkScene(w: Float, h: Float, stroke: Stroke) {
    drawRect(PastelSky, size = Size(w, h * 0.66f))
    drawRect(PastelMint, topLeft = Offset(0f, h * 0.66f), size = Size(w, h * 0.34f))
    drawLine(InkPurple, Offset(0f, h * 0.66f), Offset(w, h * 0.66f), stroke.width)

    // Rounded hills
    drawCircle(KomoGreen.copy(alpha = 0.65f), radius = h * 0.32f, center = Offset(w * 0.16f, h * 0.68f))
    drawCircle(KomoGreen.copy(alpha = 0.65f), radius = h * 0.26f, center = Offset(w * 0.86f, h * 0.68f))

    // Flower beds
    listOf(w * 0.14f to PastelPink, w * 0.22f to SunYellow, w * 0.84f to PastelLilac).forEach { (fx, col) ->
        drawCircle(col, radius = h * 0.06f, center = Offset(fx, h * 0.76f))
        drawCircle(InkPurple, radius = h * 0.06f, center = Offset(fx, h * 0.76f), style = stroke)
    }
}

/**
 * Draws a strictly FACELESS SD child silhouette in red-and-white school uniform.
 * ZERO eyes, ZERO mouth, ZERO nose.
 */
private fun DrawScope.drawFacelessKid(
    name: String,
    centerX: Float,
    groundY: Float,
    scale: Float,
    stroke: Stroke
) {
    val isGirlWithHijab = name.equals("Aisyah", ignoreCase = true) ||
        name.equals("Butet", ignoreCase = true) ||
        name.equals("Nabila", ignoreCase = true)
    val wearsUdeng = name.equals("Ketut", ignoreCase = true)

    val headR = 14f * scale
    val bodyW = 28f * scale
    val shirtH = 22f * scale
    val skirtPantsH = 18f * scale

    val headCenterY = groundY - skirtPantsH - shirtH - headR + 2f * scale

    // Lower uniform (SD red skirt/shorts)
    drawRoundRect(
        color = KomoOrange,
        topLeft = Offset(centerX - bodyW / 2f, groundY - skirtPantsH),
        size = Size(bodyW, skirtPantsH),
        cornerRadius = CornerRadius(6f * scale, 6f * scale)
    )
    drawRoundRect(
        color = InkPurple,
        topLeft = Offset(centerX - bodyW / 2f, groundY - skirtPantsH),
        size = Size(bodyW, skirtPantsH),
        cornerRadius = CornerRadius(6f * scale, 6f * scale),
        style = stroke
    )

    // Upper uniform (white SD shirt)
    drawRoundRect(
        color = SurfaceWhite,
        topLeft = Offset(centerX - bodyW / 2f, groundY - skirtPantsH - shirtH),
        size = Size(bodyW, shirtH + 3f * scale),
        cornerRadius = CornerRadius(8f * scale, 8f * scale)
    )
    drawRoundRect(
        color = InkPurple,
        topLeft = Offset(centerX - bodyW / 2f, groundY - skirtPantsH - shirtH),
        size = Size(bodyW, shirtH + 3f * scale),
        cornerRadius = CornerRadius(8f * scale, 8f * scale),
        style = stroke
    )

    // Hijab outer drape for girls (modest white hijab per assets.md)
    if (isGirlWithHijab) {
        drawRoundRect(
            color = SurfaceWhite,
            topLeft = Offset(centerX - headR * 1.22f, headCenterY - headR * 1.15f),
            size = Size(headR * 2.44f, headR * 2.75f),
            cornerRadius = CornerRadius(headR * 1.15f, headR * 1.15f)
        )
        drawRoundRect(
            color = InkPurple,
            topLeft = Offset(centerX - headR * 1.22f, headCenterY - headR * 1.15f),
            size = Size(headR * 2.44f, headR * 2.75f),
            cornerRadius = CornerRadius(headR * 1.15f, headR * 1.15f),
            style = stroke
        )
    }

    // Smooth BLANK FACELESS head (NO eyes, NO mouth, NO nose)
    drawCircle(
        color = PastelPeach,
        radius = headR,
        center = Offset(centerX, headCenterY)
    )
    drawCircle(
        color = InkPurple,
        radius = headR,
        center = Offset(centerX, headCenterY),
        style = stroke
    )

    // Boy hair cap or Ketut's Balinese udeng headband
    if (!isGirlWithHijab) {
        if (wearsUdeng) {
            drawRoundRect(
                color = SurfaceWhite,
                topLeft = Offset(centerX - headR * 1.05f, headCenterY - headR * 1.05f),
                size = Size(headR * 2.1f, headR * 0.72f),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRoundRect(
                color = InkPurple,
                topLeft = Offset(centerX - headR * 1.05f, headCenterY - headR * 1.05f),
                size = Size(headR * 2.1f, headR * 0.72f),
                cornerRadius = CornerRadius(6f * scale, 6f * scale),
                style = stroke
            )
        } else {
            drawArc(
                color = InkPurple,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(centerX - headR, headCenterY - headR),
                size = Size(headR * 2f, headR * 1.4f)
            )
        }
    }
}
