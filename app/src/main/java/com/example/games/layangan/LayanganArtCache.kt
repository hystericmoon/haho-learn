package com.example.games.layangan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * Decodes Layangan WebP sprites at bounded display sizes off the main thread,
 * and pre-bakes all crisp paper-and-bamboo kite silhouettes once so 60 FPS
 * drawing allocates zero bitmaps or paths per frame.
 */
internal class LayanganArtCache(
    val bgBitmap: Bitmap?,
    val cloudBitmap: Bitmap?,
    val spoolBitmap: Bitmap?,
    val hoopBitmap: Bitmap?,
    val pinwheelBitmap: Bitmap?,
    private val kiteSprites: Map<Pair<LayanganShape, LayanganMotif>, Bitmap>
) {
    fun kiteFor(shape: LayanganShape, motif: LayanganMotif): Bitmap? =
        kiteSprites[shape to motif]

    companion object {
        private const val MAX_BG_DIM = 1280
        private const val SPRITE_KITE_PX = 256

        suspend fun load(
            context: Context,
            sky: LayanganSky,
            isPortrait: Boolean
        ): LayanganArtCache = withContext(Dispatchers.IO) {
            val res = context.resources
            val bgRes = when {
                sky == LayanganSky.PADANG && isPortrait -> R.drawable.lyg_bg_port
                sky == LayanganSky.PADANG -> R.drawable.lyg_bg_land
                sky == LayanganSky.PANTAI -> R.drawable.lyg_bg_pantai_land
                else -> R.drawable.lyg_bg_senja_land
            }
            val bg = decodeBounded(res, bgRes, MAX_BG_DIM)
            val cloud = decodeBounded(res, R.drawable.lyg_cloud_soft, 280)
            val spool = decodeBounded(res, R.drawable.lyg_spool, 220)
            val hoop = decodeBounded(res, R.drawable.lyg_ring_pita, 192)
            val pinwheel = decodeBounded(res, R.drawable.lyg_pinwheel, 160)

            val sprites = mutableMapOf<Pair<LayanganShape, LayanganMotif>, Bitmap>()
            for (shape in LayanganShape.entries) {
                for (motif in LayanganMotif.entries) {
                    sprites[shape to motif] = bakeKiteBitmap(shape, motif, SPRITE_KITE_PX)
                }
            }
            LayanganArtCache(bg, cloud, spool, hoop, pinwheel, sprites)
        }

        /** Quick synchronous sprite bake for Collection previews or fallback. */
        fun bakePreview(shape: LayanganShape, motif: LayanganMotif, sizePx: Int = 160): Bitmap =
            bakeKiteBitmap(shape, motif, sizePx)

        private fun decodeBounded(res: android.content.res.Resources, resId: Int, maxDim: Int): Bitmap? {
            return runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(res, resId, bounds)
                val largest = maxOf(bounds.outWidth, bounds.outHeight)
                var sample = 1
                while (largest / (sample * 2) >= maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Bitmap.Config.ARGB_8888
                    } else {
                        Bitmap.Config.ARGB_8888
                    }
                }
                BitmapFactory.decodeResource(res, resId, opts)
            }.getOrNull()
        }

        private fun bakeKiteBitmap(
            shape: LayanganShape,
            motif: LayanganMotif,
            sizePx: Int
        ): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val w = sizePx.toFloat()
            val h = sizePx.toFloat()
            val cx = w * 0.5f

            val pPrimary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = motif.primaryHex.toInt()
            }
            val pSecondary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = motif.secondaryHex.toInt()
            }
            val pAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = motif.accentHex.toInt()
            }
            val pBamboo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = w * 0.030f
                color = motif.bambooHex.toInt()
            }
            val pOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                strokeWidth = w * 0.022f
                color = Color.argb(120, 45, 42, 74)
            }
            val pStitch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = w * 0.015f
                color = motif.accentHex.toInt()
            }

            when (shape) {
                LayanganShape.WAJIK -> {
                    val topY = h * 0.12f
                    val midY = h * 0.42f
                    val botY = h * 0.88f
                    val halfW = w * 0.36f

                    val q1 = Path().apply { moveTo(cx, topY); lineTo(cx + halfW, midY); lineTo(cx, midY); close() }
                    val q2 = Path().apply { moveTo(cx, topY); lineTo(cx, midY); lineTo(cx - halfW, midY); close() }
                    val q3 = Path().apply { moveTo(cx, midY); lineTo(cx + halfW, midY); lineTo(cx, botY); close() }
                    val q4 = Path().apply { moveTo(cx, midY); lineTo(cx, botY); lineTo(cx - halfW, midY); close() }

                    c.drawPath(q1, pPrimary)
                    c.drawPath(q2, pSecondary)
                    c.drawPath(q3, pSecondary)
                    c.drawPath(q4, pPrimary)

                    // Center diamond inlay
                    val inlay = Path().apply {
                        val s = w * 0.11f
                        moveTo(cx, midY - s)
                        lineTo(cx + s, midY)
                        lineTo(cx, midY + s * 1.15f)
                        lineTo(cx - s, midY)
                        close()
                    }
                    c.drawPath(inlay, pAccent)

                    // Split bamboo cross-frame
                    c.drawLine(cx, topY, cx, botY, pBamboo)
                    val bow = Path().apply {
                        moveTo(cx - halfW, midY)
                        quadTo(cx, midY - h * 0.06f, cx + halfW, midY)
                    }
                    c.drawPath(bow, pBamboo)

                    val outer = Path().apply {
                        moveTo(cx, topY)
                        lineTo(cx + halfW, midY)
                        lineTo(cx, botY)
                        lineTo(cx - halfW, midY)
                        close()
                    }
                    c.drawPath(outer, pOutline)
                }

                LayanganShape.BULAN -> {
                    // Sendaren humming bamboo bow across the top
                    val bowArc = Path().apply {
                        moveTo(cx - w * 0.28f, h * 0.21f)
                        quadTo(cx, h * 0.06f, cx + w * 0.28f, h * 0.21f)
                    }
                    c.drawPath(bowArc, pBamboo)
                    c.drawLine(cx - w * 0.27f, h * 0.21f, cx + w * 0.27f, h * 0.21f, pOutline.apply { strokeWidth = w * 0.012f })
                    pOutline.strokeWidth = w * 0.022f

                    // Upper broad wings (geometric wau arch, zero face!)
                    val wingL = Path().apply {
                        moveTo(cx, h * 0.19f)
                        cubicTo(cx - w * 0.22f, h * 0.18f, cx - w * 0.44f, h * 0.30f, cx - w * 0.41f, h * 0.46f)
                        cubicTo(cx - w * 0.30f, h * 0.56f, cx - w * 0.12f, h * 0.52f, cx, h * 0.50f)
                        close()
                    }
                    val wingR = Path().apply {
                        moveTo(cx, h * 0.19f)
                        cubicTo(cx + w * 0.22f, h * 0.18f, cx + w * 0.44f, h * 0.30f, cx + w * 0.41f, h * 0.46f)
                        cubicTo(cx + w * 0.30f, h * 0.56f, cx + w * 0.12f, h * 0.52f, cx, h * 0.50f)
                        close()
                    }
                    c.drawPath(wingL, pPrimary)
                    c.drawPath(wingR, pPrimary)

                    // Lower crescent moon skirt
                    val crescent = Path().apply {
                        moveTo(cx - w * 0.32f, h * 0.62f)
                        cubicTo(cx - w * 0.20f, h * 0.88f, cx + w * 0.20f, h * 0.88f, cx + w * 0.32f, h * 0.62f)
                        cubicTo(cx + w * 0.18f, h * 0.72f, cx - w * 0.18f, h * 0.72f, cx - w * 0.32f, h * 0.62f)
                        close()
                    }
                    // Connecting central waist
                    val waist = Path().apply {
                        moveTo(cx - w * 0.10f, h * 0.47f)
                        lineTo(cx + w * 0.10f, h * 0.47f)
                        lineTo(cx + w * 0.15f, h * 0.67f)
                        lineTo(cx - w * 0.15f, h * 0.67f)
                        close()
                    }
                    c.drawPath(waist, pSecondary)
                    c.drawPath(crescent, pSecondary)
                    c.drawPath(crescent, pOutline)

                    // Accent sun band (pure geometry)
                    c.drawCircle(cx, h * 0.41f, min(w, h) * 0.085f, pAccent)
                    c.drawLine(cx, h * 0.18f, cx, h * 0.76f, pBamboo)
                    c.drawPath(wingL, pOutline)
                    c.drawPath(wingR, pOutline)
                }

                LayanganShape.KOLOPE -> {
                    // Inspired by Muna Kaghati Kolope stitched-leaf shield kite
                    val leftLeaf = Path().apply {
                        moveTo(cx, h * 0.12f)
                        cubicTo(cx - w * 0.24f, h * 0.18f, cx - w * 0.40f, h * 0.42f, cx - w * 0.28f, h * 0.70f)
                        quadTo(cx - w * 0.14f, h * 0.86f, cx, h * 0.89f)
                        close()
                    }
                    val rightLeaf = Path().apply {
                        moveTo(cx, h * 0.12f)
                        cubicTo(cx + w * 0.24f, h * 0.18f, cx + w * 0.40f, h * 0.42f, cx + w * 0.28f, h * 0.70f)
                        quadTo(cx + w * 0.14f, h * 0.86f, cx, h * 0.89f)
                        close()
                    }
                    c.drawPath(leftLeaf, pPrimary)
                    c.drawPath(rightLeaf, pSecondary)

                    // Simple stitched leaf veins (plant craft only!)
                    for (i in 1..4) {
                        val vy = h * (0.24f + i * 0.12f)
                        val span = w * (0.27f - i * 0.03f)
                        c.drawLine(cx, vy + h * 0.03f, cx - span, vy - h * 0.04f, pStitch)
                        c.drawLine(cx, vy + h * 0.03f, cx + span, vy - h * 0.04f, pStitch)
                    }
                    // Inner leaf border rib
                    val oval = RectF(cx - w * 0.15f, h * 0.34f, cx + w * 0.15f, h * 0.64f)
                    c.drawArc(oval, 0f, 360f, false, pStitch)

                    // Center bamboo spine & cross ribs
                    c.drawLine(cx, h * 0.12f, cx, h * 0.89f, pBamboo)
                    val rib = Path().apply {
                        moveTo(cx - w * 0.32f, h * 0.46f)
                        quadTo(cx, h * 0.38f, cx + w * 0.32f, h * 0.46f)
                    }
                    c.drawPath(rib, pBamboo)
                    c.drawPath(leftLeaf, pOutline)
                    c.drawPath(rightLeaf, pOutline)
                }
            }
            return bmp
        }
    }
}
