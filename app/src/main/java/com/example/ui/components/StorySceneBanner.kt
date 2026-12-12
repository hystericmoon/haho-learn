package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

/**
 * 100% INANIMATE storybook scene banner for Reading & Scenario lessons.
 * Renders our compact editorial cut-paper WebP illustrations (`ill_scene_*`) with clean
 * purely inanimate fallback scenery (ZERO humans, ZERO animals, ZERO faces).
 */
@Composable
fun StorySceneBanner(
    scene: String,
    @Suppress("UNUSED_PARAMETER") characters: List<String> = emptyList(),
    height: Dp = 156.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(HahoTokens.RadiusLarge)
    val normalized = scene.lowercase().trim()

    val drawableRes = when {
        normalized.contains("class") || normalized.contains("kelas") || normalized.contains("library") || normalized.contains("perpus") ->
            R.drawable.ill_scene_classroom
        normalized.contains("beach") || normalized.contains("pantai") || normalized.contains("laut") ->
            R.drawable.ill_scene_beach
        normalized.contains("sawah") || normalized.contains("desa") || normalized.contains("park") ||
            normalized.contains("taman") || normalized.contains("school") || normalized.contains("yard") ||
            normalized.contains("nature") || normalized.contains("gunung") || normalized.contains("kebun") ->
            R.drawable.ill_scene_sawah
        else -> null
    }

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "Ilustrasi latar cerita $scene",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .border(HahoTokens.OutlineThin, BorderWarm, shape)
        )
    } else {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .border(HahoTokens.OutlineThin, BorderWarm, shape)
                .semantics { contentDescription = "Ilustrasi latar cerita $scene" }
        ) {
            val w = size.width
            val h = size.height
            when {
                normalized.contains("market") || normalized.contains("pasar") || normalized.contains("warung") ->
                    drawInanimateMarketScene(w, h)
                normalized.contains("mosque") || normalized.contains("masjid") || normalized.contains("arab") ->
                    drawInanimateMosqueScene(w, h)
                else -> drawInanimateHomeScene(w, h)
            }
        }
    }
}

private fun DrawScope.drawInanimateMarketScene(w: Float, h: Float) {
    drawRect(CanvasCream, size = Size(w, h * 0.72f))
    drawRect(BlushPeach.copy(alpha = 0.55f), topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))

    // Striped cut-paper market awning
    val stripes = 8
    val stripeW = w / stripes
    for (i in 0 until stripes) {
        val fill = if (i % 2 == 0) TerracottaCoral else SurfaceWhite
        drawRect(fill, Offset(i * stripeW, 0f), Size(stripeW, h * 0.25f))
    }

    // Minimal geometric fruit baskets (100% inanimate)
    val baskets = listOf(w * 0.20f to BunkyTangerine, w * 0.50f to ChartreuseLime, w * 0.80f to MarigoldAmber)
    baskets.forEach { (cx, fruitColor) ->
        drawCircle(fruitColor, radius = h * 0.12f, center = Offset(cx, h * 0.56f))
        drawRoundRect(
            color = SunnyYellow,
            topLeft = Offset(cx - w * 0.08f, h * 0.58f),
            size = Size(w * 0.16f, h * 0.16f),
            cornerRadius = CornerRadius(10f, 10f)
        )
    }
}

private fun DrawScope.drawInanimateMosqueScene(w: Float, h: Float) {
    drawRect(AquaSeafoam, size = Size(w, h * 0.74f))
    drawRect(CanvasCream, topLeft = Offset(0f, h * 0.74f), size = Size(w, h * 0.26f))

    // Soft clouds
    drawOval(SurfaceWhite, Offset(w * 0.10f, h * 0.14f), Size(w * 0.16f, h * 0.12f))
    drawOval(SurfaceWhite, Offset(w * 0.72f, h * 0.18f), Size(w * 0.18f, h * 0.11f))

    // Serene geometric dome silhouette
    drawCircle(AquaPrimary, radius = h * 0.28f, center = Offset(w * 0.50f, h * 0.52f))
    drawRect(CanvasCream, topLeft = Offset(w * 0.28f, h * 0.50f), size = Size(w * 0.44f, h * 0.24f))

    // Three graceful periwinkle arches
    listOf(0.36f, 0.50f, 0.64f).forEach { rx ->
        val archW = w * 0.085f
        val archH = h * 0.20f
        drawRoundRect(
            color = PeriwinkleBlue,
            topLeft = Offset(w * rx - archW / 2f, h * 0.54f),
            size = Size(archW, archH),
            cornerRadius = CornerRadius(archW / 2f, archW / 2f)
        )
    }
}

private fun DrawScope.drawInanimateHomeScene(w: Float, h: Float) {
    drawRect(CanvasCream, size = Size(w, h * 0.72f))
    drawRect(BlushPeach.copy(alpha = 0.5f), topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))

    // Sunlit window with aqua sky & geometric leaves
    drawRoundRect(
        color = AquaSeafoam,
        topLeft = Offset(w * 0.10f, h * 0.14f),
        size = Size(w * 0.22f, h * 0.36f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawCircle(ChartreuseLime, radius = h * 0.10f, center = Offset(w * 0.17f, h * 0.40f))

    // Low wooden study table + colorful stacked books
    drawRoundRect(
        color = MarigoldAmber,
        topLeft = Offset(w * 0.46f, h * 0.56f),
        size = Size(w * 0.38f, h * 0.18f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = PeriwinkleBlue,
        topLeft = Offset(w * 0.52f, h * 0.47f),
        size = Size(w * 0.14f, h * 0.09f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = TerracottaCoral,
        topLeft = Offset(w * 0.54f, h * 0.39f),
        size = Size(w * 0.11f, h * 0.08f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawCircle(
        color = SunnyYellow,
        radius = h * 0.08f,
        center = Offset(w * 0.76f, h * 0.48f)
    )
}
