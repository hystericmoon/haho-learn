package com.example.games.bolabekel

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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Bidirectional transform between canonical Bola Bekel world space and screen pixels.
 * - Portrait: tegel mat top, bounce pad bottom.
 * - Landscape: tegel mat left/center, bounce pad right.
 */
internal class BolaBekelCourtGeometry(
    val isLandscape: Boolean,
    val canvasWidth: Float,
    val canvasHeight: Float
) {
    val scale: Float
    val matRect: RectF
    private val centerX: Float
    private val centerY: Float

    init {
        val pad = min(canvasWidth, canvasHeight) * 0.045f
        val availW = (canvasWidth - pad * 2f).coerceAtLeast(80f)
        val availH = (canvasHeight - pad * 2f).coerceAtLeast(80f)
        val worldW = if (isLandscape) 2.20f else 1.76f
        val worldH = if (isLandscape) 1.50f else 1.76f
        scale = min(availW / worldW, availH / worldH).coerceAtLeast(24f)

        centerX = canvasWidth / 2f
        centerY = canvasHeight / 2f
        val mw = worldW * scale
        val mh = worldH * scale
        matRect = RectF(
            centerX - mw / 2f,
            centerY - mh / 2f,
            centerX + mw / 2f,
            centerY + mh / 2f
        )
    }

    fun worldToScreen(wx: Float, wy: Float): Offset = if (isLandscape) {
        // wy in [-0.72..0.22] -> left side, bounce pad at wy=0.58 -> right side
        val shiftedX = (wy + 0.05f) * 1.15f
        val shiftedY = wx * 0.90f
        Offset(
            x = centerX + shiftedX * scale,
            y = centerY + shiftedY * scale
        )
    } else {
        Offset(
            x = centerX + wx * scale,
            y = centerY + wy * scale
        )
    }

    fun seedRadiusPx(): Float = (0.115f * scale).coerceAtLeast(18f)
    fun ballRadiusPx(): Float = (0.135f * scale).coerceAtLeast(22f)
    fun bouncePadCenter(): Offset = worldToScreen(BolaBekelEngine.BOUNCE_PAD_X, BolaBekelEngine.BOUNCE_PAD_Y)
    fun bouncePadRadiusPx(): Float = (BolaBekelEngine.BOUNCE_PAD_RADIUS * scale).coerceAtLeast(32f)

    fun hitTestSeed(tap: Offset, seeds: List<BolaBekelSeed>, pickedIds: List<Int>): Int? {
        val hitR = max(seedRadiusPx() * 1.38f, 32f)
        var bestId: Int? = null
        var bestDist = hitR
        for (s in seeds) {
            if (s.collected || s.id in pickedIds) continue
            val pos = worldToScreen(s.x, s.y)
            val d = hypot(tap.x - pos.x, tap.y - pos.y)
            if (d <= bestDist) {
                bestDist = d
                bestId = s.id
            }
        }
        return bestId
    }

    fun hitTestBouncePad(tap: Offset): Boolean {
        val c = bouncePadCenter()
        return hypot(tap.x - c.x, tap.y - c.y) <= bouncePadRadiusPx() * 1.25f
    }
}

/**
 * Memory-safe bitmap cache tuned for 1–2 GB RAM Android 7 tablets:
 * - tegel floor mat baked once per (orientation, canvas dims <= 1280px)
 * - ball & seed WebP sprites decoded once at <= 192px
 */
internal class BolaBekelArtCache(private val resources: Resources) {
    private var cachedBgLand: ImageBitmap? = null
    private var cachedBgPort: ImageBitmap? = null
    private var bakedKey: String = ""
    private var bakedCourt: ImageBitmap? = null
    private val spriteCache = mutableMapOf<Int, ImageBitmap>()

    fun background(isLandscape: Boolean): ImageBitmap? {
        if (isLandscape) {
            if (cachedBgLand == null) {
                cachedBgLand = decodeSampled(R.drawable.bkl_bg_land, 1280, 800)?.asImageBitmap()
            }
            return cachedBgLand
        } else {
            if (cachedBgPort == null) {
                cachedBgPort = decodeSampled(R.drawable.bkl_bg_port, 800, 1280)?.asImageBitmap()
            }
            return cachedBgPort
        }
    }

    fun ballBitmap(sprite: BolaBekelBallSprite): ImageBitmap? {
        val resId = ballResId(sprite)
        return spriteCache.getOrPut(resId) {
            decodeSampled(resId, 192, 192)?.asImageBitmap() ?: return null
        }
    }

    fun seedBitmap(sprite: BolaBekelSeedSprite): ImageBitmap? {
        val resId = seedResId(sprite)
        return spriteCache.getOrPut(resId) {
            decodeSampled(resId, 160, 160)?.asImageBitmap() ?: return null
        }
    }

    fun bakedCourtBitmap(geom: BolaBekelCourtGeometry): ImageBitmap {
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

        val rect = geom.matRect
        val radius = 28f * (geom.scale / 180f).coerceIn(0.6f, 1.5f)

        // Outer soft shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x262D2A4A
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + 8f, rect.right, rect.bottom + 8f),
            radius,
            radius,
            shadowPaint
        )

        // Terracotta lip & body
        val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8C4E30.toInt()
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + 5f, rect.right, rect.bottom + 5f),
            radius,
            radius,
            lipPaint
        )

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                0xFFD4895F.toInt(), 0xFFB86D47.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, framePaint)

        // Inner cream tegel floor mat
        val inset = 14f * (geom.scale / 180f).coerceIn(0.65f, 1.4f)
        val inner = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
        val innerR = (radius - inset * 0.45f).coerceAtLeast(10f)
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3E4CE.toInt()
        }
        canvas.drawRoundRect(inner, innerR, innerR, innerPaint)

        // Subtle geometric tegel tile grid inside inner mat
        val clipSave = canvas.save()
        val path = android.graphics.Path().apply {
            addRoundRect(inner, innerR, innerR, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(path)

        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x28C87D55
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val diamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x18D8A646
            style = Paint.Style.FILL
        }
        val step = (min(inner.width(), inner.height()) / 4f).coerceAtLeast(42f)
        var y = inner.top
        while (y < inner.bottom + step) {
            var x = inner.left
            while (x < inner.right + step) {
                canvas.drawRect(x, y, x + step, y + step, tilePaint)
                val cx = x + step * 0.5f
                val cy = y + step * 0.5f
                val d = step * 0.16f
                val diamond = android.graphics.Path().apply {
                    moveTo(cx, cy - d)
                    lineTo(cx + d, cy)
                    lineTo(cx, cy + d)
                    lineTo(cx - d, cy)
                    close()
                }
                canvas.drawPath(diamond, diamondPaint)
                x += step
            }
            y += step
        }
        canvas.restoreToCount(clipSave)

        // Subtle dashed zone line separating seed scatter area from bounce pad
        val zonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x558C4E30
            style = Paint.Style.STROKE
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        if (geom.isLandscape) {
            val sep = geom.worldToScreen(0f, 0.34f).x
            canvas.drawLine(sep, inner.top + 16f, sep, inner.bottom - 16f, zonePaint)
        } else {
            val sep = geom.worldToScreen(0f, 0.31f).y
            canvas.drawLine(inner.left + 16f, sep, inner.right - 16f, sep, zonePaint)
        }

        // Bounce pad ring
        val padCenter = geom.bouncePadCenter()
        val padR = geom.bouncePadRadiusPx()
        val padShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x228C4E30
        }
        canvas.drawCircle(padCenter.x, padCenter.y + 4f, padR, padShadow)
        val padFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFE6A8.toInt()
        }
        canvas.drawCircle(padCenter.x, padCenter.y, padR, padFill)
        val padRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC87D55.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(padCenter.x, padCenter.y, padR - 4f, padRing)

        val img = bmp.asImageBitmap()
        bakedKey = key
        bakedCourt = img
        return img
    }

    fun release() {
        cachedBgLand = null
        cachedBgPort = null
        bakedCourt = null
        bakedKey = ""
        spriteCache.clear()
    }

    private fun decodeSampled(resId: Int, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resId, opts)
        var sample = 1
        while (opts.outHeight / sample > reqH * 2 || opts.outWidth / sample > reqW * 2) {
            sample *= 2
        }
        BitmapFactory.decodeResource(
            resources,
            resId,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )
    }.getOrNull()

    companion object {
        fun ballResId(sprite: BolaBekelBallSprite): Int = when (sprite) {
            BolaBekelBallSprite.MERAH -> R.drawable.bkl_ball_merah
            BolaBekelBallSprite.TEAL -> R.drawable.bkl_ball_teal
            BolaBekelBallSprite.JINGGA -> R.drawable.bkl_ball_jingga
            BolaBekelBallSprite.BIRU -> R.drawable.bkl_ball_biru
            BolaBekelBallSprite.PANDAN -> R.drawable.bkl_ball_pandan
            BolaBekelBallSprite.PELANGI -> R.drawable.bkl_ball_pelangi
        }

        fun seedResId(sprite: BolaBekelSeedSprite): Int = when (sprite) {
            BolaBekelSeedSprite.KUNINGAN -> R.drawable.bkl_seed_kuningan
            BolaBekelSeedSprite.PERAK -> R.drawable.bkl_seed_perak
            BolaBekelSeedSprite.TEMBAGA -> R.drawable.bkl_seed_tembaga
            BolaBekelSeedSprite.MUTIARA -> R.drawable.bkl_seed_mutiara
            BolaBekelSeedSprite.EMAS -> R.drawable.bkl_seed_emas
            BolaBekelSeedSprite.MAWAR -> R.drawable.bkl_seed_mawar
        }
    }
}
