package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperMarginRule
import com.example.ui.theme.PaperNotebookLine
import com.example.ui.theme.SurfaceWhite

private object StudioTextureCache {
    @Volatile
    private var paperShader: ShaderBrush? = null

    @Volatile
    private var crayonShader: ShaderBrush? = null

    fun paperBrush(context: Context): ShaderBrush? {
        paperShader?.let { return it }
        return synchronized(this) {
            paperShader ?: decodeTileBrush(context, R.drawable.tex_paper_cream)?.also { paperShader = it }
        }
    }

    fun crayonBrush(context: Context): ShaderBrush? {
        crayonShader?.let { return it }
        return synchronized(this) {
            crayonShader ?: decodeTileBrush(context, R.drawable.tex_crayon_grain)?.also { crayonShader = it }
        }
    }

    private fun decodeTileBrush(context: Context, resId: Int): ShaderBrush? = try {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, resId, opts)
            ?.asImageBitmap()
            ?.let { img -> ShaderBrush(ImageShader(img, TileMode.Repeated, TileMode.Repeated)) }
    } catch (_: Throwable) {
        null
    }
}

/**
 * Tactile Pop-Up Cardstock surface with solid bottom lip + crisp inner paper highlight
 * (zero GPU blur — silky 60fps on Android 7.0 tablets).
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

    // 1. Crisp bottom cardstock thickness lip
    if (lipY > 0f) {
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(lipX, lipY),
            size = Size(size.width, size.height),
            cornerRadius = corner
        )
    }

    // 2. Main cardstock fill (depresses cleanly into the lip on pointer-down)
    val bodyTopLeft = Offset(0f, pressPx)
    drawRoundRect(
        color = fillColor,
        topLeft = bodyTopLeft,
        size = Size(size.width, size.height),
        cornerRadius = corner
    )

    // 3. Subtle top paper highlight bevel on light cardstock surfaces
    if (fillColor.luminance() > 0.45f && size.height > 12f) {
        val inset = (strokePx + 2.dp.toPx()).coerceAtMost(size.width / 4f)
        drawLine(
            color = SurfaceWhite.copy(alpha = 0.65f),
            start = Offset(bodyTopLeft.x + inset, bodyTopLeft.y + strokePx + 1.dp.toPx()),
            end = Offset(size.width - inset, bodyTopLeft.y + strokePx + 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }

    // 4. Crisp ink outline (skipped when borderWidth == 0dp)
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
 * Lightweight WebP warm cardstock paper canvas (cached ~260 KB shader, zero per-frame allocation).
 * Optionally adds subtle ruled notebook lines for reading/writing spreads.
 */
fun Modifier.notebookDotBackground(
    backgroundColor: Color = CanvasCream,
    @Suppress("UNUSED_PARAMETER") dotColor: Color = BorderWarm,
    @Suppress("UNUSED_PARAMETER") spacing: Dp = 24.dp,
    @Suppress("UNUSED_PARAMETER") dotRadius: Dp = 1.dp,
    ruledLines: Boolean = false,
    showMarginRule: Boolean = false
): Modifier = composed {
    val context = LocalContext.current
    val paperBrush = remember(context) { StudioTextureCache.paperBrush(context) }

    this.drawBehind {
        drawRect(color = backgroundColor)
        if (paperBrush != null && (backgroundColor == CanvasCream || backgroundColor == SurfaceWhite)) {
            drawRect(brush = paperBrush, alpha = if (backgroundColor == CanvasCream) 0.9f else 0.35f)
        }
        if (ruledLines) {
            val stepPx = 32.dp.toPx()
            val lineAlpha = if (backgroundColor == SurfaceWhite) 0.45f else 0.6f
            var y = stepPx
            while (y < size.height) {
                drawLine(
                    color = PaperNotebookLine.copy(alpha = lineAlpha),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += stepPx
            }
        }
        if (showMarginRule && size.width > 120.dp.toPx()) {
            val marginX = 34.dp.toPx()
            drawLine(
                color = PaperMarginRule.copy(alpha = 0.65f),
                start = Offset(marginX, 0f),
                end = Offset(marginX, size.height),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

/**
 * Subtle cached wax-crayon paper tooth overlay for colored blocks & stripes.
 */
fun Modifier.crayonTextureOverlay(alpha: Float = 0.34f): Modifier = composed {
    val context = LocalContext.current
    val crayonBrush = remember(context) { StudioTextureCache.crayonBrush(context) }
    if (crayonBrush == null) {
        this
    } else {
        this.drawWithContent {
            drawContent()
            drawRect(brush = crayonBrush, alpha = alpha)
        }
    }
}
