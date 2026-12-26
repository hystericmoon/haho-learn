package com.example.games.kelereng

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Bidirectional transform between canonical physics world space and screen pixels.
 * - Portrait: shooter at bottom (+Y) aiming up (-Y).
 * - Landscape: shooter at left (+Y -> left) aiming right (-Y -> right).
 */
internal class KelerengCourtGeometry(
    val isLandscape: Boolean,
    val canvasWidth: Float,
    val canvasHeight: Float
) {
    private val worldSpanX: Float = if (isLandscape) {
        KelerengEngine.COURT_HALF_Y * 2f
    } else {
        KelerengEngine.COURT_HALF_X * 2f
    }
    private val worldSpanY: Float = if (isLandscape) {
        KelerengEngine.COURT_HALF_X * 2f
    } else {
        KelerengEngine.COURT_HALF_Y * 2f
    }

    val scale: Float
    val courtRect: RectF
    private val centerX: Float
    private val centerY: Float

    init {
        val pad = min(canvasWidth, canvasHeight) * 0.045f
        val availW = (canvasWidth - pad * 2f).coerceAtLeast(80f)
        val availH = (canvasHeight - pad * 2f).coerceAtLeast(80f)
        scale = min(availW / worldSpanX, availH / worldSpanY).coerceAtLeast(24f)

        val courtW = worldSpanX * scale
        val courtH = worldSpanY * scale
        centerX = canvasWidth / 2f
        centerY = canvasHeight / 2f
        courtRect = RectF(
            centerX - courtW / 2f,
            centerY - courtH / 2f,
            centerX + courtW / 2f,
            centerY + courtH / 2f
        )
    }

    fun worldToScreen(wx: Float, wy: Float): Offset = if (isLandscape) {
        // wy = +0.88 -> left edge, wy = -0.88 -> right edge; wx = -0.62 -> top, +0.62 -> bottom
        Offset(
            x = centerX - wy * scale,
            y = centerY + wx * scale
        )
    } else {
        Offset(
            x = centerX + wx * scale,
            y = centerY + wy * scale
        )
    }

    /** Converts a screen drag vector into canonical world direction vector. */
    fun screenDeltaToWorld(dx: Float, dy: Float): Pair<Float, Float> = if (isLandscape) {
        // Inverse of (sx = cx - wy * s, sy = cy + wx * s): wx = sy / s, wy = -sx / s
        (dy / scale) to (-dx / scale)
    } else {
        (dx / scale) to (dy / scale)
    }

    fun worldRadiusToPx(radius: Float): Float = (radius * scale).coerceAtLeast(8f)

    val ringCenter: Offset
        get() = worldToScreen(KelerengEngine.RING_CENTER_X, KelerengEngine.RING_CENTER_Y)

    val ringRadiusPx: Float
        get() = worldRadiusToPx(KelerengEngine.RING_RADIUS)
}

/**
 * Memory-safe bitmap cache tuned for 1–2 GB RAM Android 7 tablets:
 * - courtyard board baked once per (orientation, canvas dims <= 1280px)
 * - marble WebP sprites decoded once at <= 192px
 */
internal class KelerengArtCache(private val resources: Resources) {

    private var cachedBgLand: ImageBitmap? = null
    private var cachedBgPort: ImageBitmap? = null
    private var bakedKey: String = ""
    private var bakedCourt: ImageBitmap? = null
    private val marbleCache = mutableMapOf<Int, ImageBitmap>()

    fun background(isLandscape: Boolean): ImageBitmap? {
        if (isLandscape) {
            if (cachedBgLand == null) {
                cachedBgLand = decodeSampled(R.drawable.klr_bg_land, 1280, 800)?.asImageBitmap()
            }
            return cachedBgLand
        } else {
            if (cachedBgPort == null) {
                cachedBgPort = decodeSampled(R.drawable.klr_bg_port, 800, 1280)?.asImageBitmap()
            }
            return cachedBgPort
        }
    }

    fun marbleBitmap(sprite: KelerengMarbleSprite): ImageBitmap? {
        val resId = spriteResId(sprite)
        return marbleCache.getOrPut(resId) {
            decodeSampled(resId, 192, 192)?.asImageBitmap() ?: return null
        }
    }

    fun bakedCourtBitmap(geom: KelerengCourtGeometry): ImageBitmap {
        val maxDim = 1280f
        val bmpScale = min(1f, maxDim / max(geom.canvasWidth, geom.canvasHeight).coerceAtLeast(1f))
        val bw = (geom.canvasWidth * bmpScale).roundToInt().coerceAtLeast(64)
        val bh = (geom.canvasHeight * bmpScale).roundToInt().coerceAtLeast(64)
        val key = "${geom.isLandscape}|$bw|$bh"
        val existing = bakedCourt
        if (existing != null && key == bakedKey) return existing

        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(bmpScale, bmpScale)

        val rect = geom.courtRect
        val corner = (geom.scale * 0.08f).coerceIn(18f, 34f)
        val curbWidth = (geom.scale * 0.036f).coerceIn(8f, 18f)
        val lipDepth = (geom.scale * 0.025f).coerceIn(5f, 12f)

        // Outer soft shadow beneath terracotta courtyard tray
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x362D2A4A }
        canvas.drawRoundRect(
            RectF(rect.left - curbWidth + 2f, rect.top - curbWidth + lipDepth + 4f, rect.right + curbWidth + 2f, rect.bottom + curbWidth + lipDepth + 4f),
            corner + curbWidth * 0.6f,
            corner + curbWidth * 0.6f,
            shadowPaint
        )

        // Curb base lip (3D thickness)
        val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF6B3E26.toInt() }
        canvas.drawRoundRect(
            RectF(rect.left - curbWidth, rect.top - curbWidth + lipDepth, rect.right + curbWidth, rect.bottom + curbWidth + lipDepth),
            corner + curbWidth * 0.6f,
            corner + curbWidth * 0.6f,
            lipPaint
        )

        // Raised matte terracotta clay curb
        val curbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top - curbWidth, rect.right, rect.bottom + curbWidth,
                0xFFB57750.toInt(), 0xFF8C5332.toInt(), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(rect.left - curbWidth, rect.top - curbWidth, rect.right + curbWidth, rect.bottom + curbWidth),
            corner + curbWidth * 0.6f,
            corner + curbWidth * 0.6f,
            curbPaint
        )

        // Inner packed earth floor (warm sunlit sand)
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                0xFFD9BB94.toInt(), 0xFFC8A379.toInt(), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, corner, corner, floorPaint)

        // Subtle inner shadow groove around curb perimeter
        val innerEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (curbWidth * 0.45f).coerceIn(3f, 8f)
            color = 0x354B2E1A
        }
        canvas.drawRoundRect(rect, corner, corner, innerEdge)

        // Soft chalk inner ring zone tint (*area lingkaran*)
        val rc = geom.ringCenter
        val rr = geom.ringRadiusPx
        val zonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFF5E0 }
        canvas.drawCircle(rc.x, rc.y, rr, zonePaint)

        // Faint chalk ring shadow + crisp thick hand-drawn matte chalk outline
        val chalkShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (rr * 0.055f).coerceIn(5f, 11f)
            color = 0x38573B22
        }
        val chalkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (rr * 0.044f).coerceIn(4f, 9f)
            color = 0xF2FFF6E5.toInt()
        }
        canvas.drawCircle(rc.x, rc.y + 2f, rr, chalkShadow)
        canvas.drawCircle(rc.x, rc.y, rr, chalkPaint)

        // Tiny center chalk dot
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x80FFF6E5.toInt() }
        canvas.drawCircle(rc.x, rc.y, (rr * 0.036f).coerceIn(3f, 7f), dotPaint)

        // Shoot baseline (*garis tembak*) as clean dashed chalk line
        val dash = (rr * 0.14f).coerceIn(10f, 24f)
        val gap = (rr * 0.09f).coerceIn(6f, 16f)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (rr * 0.032f).coerceIn(3f, 6f)
            color = 0xCCFFF6E5.toInt()
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
        }
        val lineStart = geom.worldToScreen(-KelerengEngine.COURT_HALF_X + 0.08f, KelerengEngine.SHOOT_LINE_Y)
        val lineEnd = geom.worldToScreen(KelerengEngine.COURT_HALF_X - 0.08f, KelerengEngine.SHOOT_LINE_Y)
        canvas.drawLine(lineStart.x, lineStart.y, lineEnd.x, lineEnd.y, linePaint)

        // Gentle circular launch halo pad on the baseline center
        val launchPad = geom.worldToScreen(0f, KelerengEngine.SHOOT_LINE_Y)
        val padR = geom.worldRadiusToPx(KelerengEngine.SHOOTER_RADIUS * 1.45f)
        val padPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x2AFFF6E5
        }
        canvas.drawCircle(launchPad.x, launchPad.y, padR, padPaint)

        val result = bmp.asImageBitmap()
        bakedCourt = result
        bakedKey = key
        return result
    }

    private fun decodeSampled(resId: Int, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resId, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= reqW && bounds.outHeight / (sample * 2) >= reqH) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(resources, resId, opts)
    }.getOrNull()

    fun release() {
        cachedBgLand = null
        cachedBgPort = null
        bakedCourt = null
        bakedKey = ""
        marbleCache.clear()
    }

    companion object {
        fun spriteResId(sprite: KelerengMarbleSprite): Int = when (sprite) {
            KelerengMarbleSprite.BIRU -> R.drawable.klr_marble_biru
            KelerengMarbleSprite.KUNING -> R.drawable.klr_marble_kuning
            KelerengMarbleSprite.HIJAU -> R.drawable.klr_marble_hijau
            KelerengMarbleSprite.MERAH -> R.drawable.klr_marble_merah
            KelerengMarbleSprite.PUTIH -> R.drawable.klr_marble_putih
            KelerengMarbleSprite.JINGGA -> R.drawable.klr_marble_jingga
            KelerengMarbleSprite.TEAL -> R.drawable.klr_marble_teal
            KelerengMarbleSprite.UNGU -> R.drawable.klr_marble_ungu
            KelerengMarbleSprite.PANDAN -> R.drawable.klr_marble_pandan
            KelerengMarbleSprite.EMAS -> R.drawable.klr_marble_emas
            KelerengMarbleSprite.COKLAT -> R.drawable.klr_marble_coklat
            KelerengMarbleSprite.SUSU -> R.drawable.klr_marble_susu
        }
    }
}
