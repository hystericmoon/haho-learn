package com.example.games.engklek

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Off-main-thread bitmap loader and chalk-court baker for Engklek:
 * - Loads ONLY the current orientation background (RGB_565).
 * - Decodes left sandal, mirrored right sandal, active gaco, house, and flower once at display size.
 * - Pre-bakes the hand-drawn white chalk court (#FFF8E7, 5dp), soft pastel chalk washes,
 *   Sour Gummy box numbers, and won houses into one capped bitmap (max 1280px edge).
 */
internal class EngklekArtCache(private val resources: Resources) {

    private val loadMutex = Mutex()
    private val boundsCache = ConcurrentHashMap<Int, Int>()

    private var background: Pair<Boolean, ImageBitmap>? = null
    private var sandalLeft: ImageBitmap? = null
    private var sandalRight: ImageBitmap? = null
    private var houseAndroid: Bitmap? = null
    private var houseCompose: ImageBitmap? = null
    private var flowerCompose: ImageBitmap? = null
    private val gacoBitmaps = ConcurrentHashMap<EngklekGaco, ImageBitmap>()
    private var headingTypeface: Typeface? = null

    private data class CourtBakeKey(
        val court: EngklekCourt,
        val isPortrait: Boolean,
        val widthPx: Int,
        val heightPx: Int,
        val houses: Set<Int>,
        val hasHouseImg: Boolean
    )

    private var bakedKey: CourtBakeKey? = null
    private var bakedCourt: ImageBitmap? = null

    suspend fun preloadCoreAssets(activeGaco: EngklekGaco) = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            if (headingTypeface == null) {
                headingTypeface = runCatching {
                    ResourcesCompat.getFont(resources.let { return@runCatching null }, R.font.sour_gummy_bold)
                }.getOrNull()
            }
            if (sandalLeft == null) {
                decodeSampled(R.drawable.egk_sandal, sampleSizeFor(R.drawable.egk_sandal, 256), Bitmap.Config.ARGB_8888)
                    ?.let { left ->
                        sandalLeft = left.asImageBitmap()
                        val m = Matrix().apply { postScale(-1f, 1f) }
                        val right = Bitmap.createBitmap(left, 0, 0, left.width, left.height, m, true)
                        sandalRight = right.asImageBitmap()
                    }
            }
            if (houseAndroid == null) {
                decodeSampled(R.drawable.egk_house, sampleSizeFor(R.drawable.egk_house, 256), Bitmap.Config.ARGB_8888)
                    ?.let {
                        houseAndroid = it
                        houseCompose = it.asImageBitmap()
                    }
            }
            if (flowerCompose == null) {
                decodeSampled(R.drawable.egk_flower, sampleSizeFor(R.drawable.egk_flower, 128), Bitmap.Config.ARGB_8888)
                    ?.let { flowerCompose = it.asImageBitmap() }
            }
            loadGacoLocked(activeGaco)
        }
    }

    suspend fun loadGaco(gaco: EngklekGaco) = withContext(Dispatchers.IO) {
        loadMutex.withLock { loadGacoLocked(gaco) }
    }

    private fun loadGacoLocked(gaco: EngklekGaco) {
        if (gacoBitmaps.containsKey(gaco)) return
        val res = gacoDrawableRes(gaco)
        decodeSampled(res, sampleSizeFor(res, 192), Bitmap.Config.ARGB_8888)
            ?.asImageBitmap()
            ?.let { gacoBitmaps[gaco] = it }
    }

    suspend fun loadBackground(isPortrait: Boolean, maxEdgePx: Int = 1280): ImageBitmap? =
        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                background?.takeIf { it.first == isPortrait }?.let { return@withLock it.second }
                background = null
                val res = if (isPortrait) R.drawable.egk_bg_port else R.drawable.egk_bg_land
                decodeSampled(res, sampleSizeFor(res, maxEdgePx), Bitmap.Config.RGB_565)
                    ?.asImageBitmap()
                    ?.also { background = isPortrait to it }
            }
        }

    fun getSandalLeft(): ImageBitmap? = sandalLeft
    fun getSandalRight(): ImageBitmap? = sandalRight
    fun getGaco(gaco: EngklekGaco): ImageBitmap? = gacoBitmaps[gaco]
    fun getHouse(): ImageBitmap? = houseCompose
    fun getFlower(): ImageBitmap? = flowerCompose

    /**
     * Returns the pre-baked transparent chalk court bitmap (lines, pastel chalk washes,
     * box numbers, and corner houses). Rebuilds only when size, court, houses, or house bitmap changes.
     */
    fun getBakedCourt(
        layout: EngklekCourtLayout,
        houses: Set<Int>,
        density: Float
    ): ImageBitmap? {
        val w = layout.canvasWidth.roundToInt()
        val h = layout.canvasHeight.roundToInt()
        if (w <= 8 || h <= 8) return null

        val maxDim = maxOf(w, h)
        val scale = if (maxDim > MAX_COURT_BITMAP_EDGE_PX) {
            MAX_COURT_BITMAP_EDGE_PX.toFloat() / maxDim.toFloat()
        } else {
            1f
        }
        val bmpW = (w * scale).roundToInt().coerceAtLeast(8)
        val bmpH = (h * scale).roundToInt().coerceAtLeast(8)

        val key = CourtBakeKey(
            court = layout.court,
            isPortrait = layout.isPortrait,
            widthPx = bmpW,
            heightPx = bmpH,
            houses = houses,
            hasHouseImg = houseAndroid != null
        )
        if (bakedKey == key && bakedCourt != null) return bakedCourt

        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.save()
        if (scale < 1f) canvas.scale(scale, scale)

        drawChalkCourt(canvas, layout, houses, density)

        canvas.restore()
        bakedKey = key
        bakedCourt = bmp.asImageBitmap()
        return bakedCourt
    }

    private fun drawChalkCourt(
        canvas: AndroidCanvas,
        layout: EngklekCourtLayout,
        houses: Set<Int>,
        density: Float
    ) {
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val dustEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = AndroidColor.argb(85, 0xFF, 0xF8, 0xE7)
            strokeWidth = 9f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val chalkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = AndroidColor.argb(242, 0xFF, 0xF8, 0xE7) // #FFF8E7 warm chalk white
            strokeWidth = 5f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            pathEffect = DashPathEffect(floatArrayOf(28f * density, 2.6f * density, 16f * density, 1.8f * density), 0f)
        }
        val numShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(120, 0x3A, 0x24, 0x14)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(248, 0xFF, 0xF8, 0xE7)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // 1. Boxes 1..8
        for (b in 1..8) {
            val geom = layout.box(b)
            val r = RectF(geom.rect.left, geom.rect.top, geom.rect.right, geom.rect.bottom)
            val washColors = intArrayOf(
                0x45FFF3D6.toInt(),
                0x45FFE4CC.toInt(),
                0x45E6F4E2.toInt(),
                0x45DCEEF8.toInt(),
                0x45FDE8EC.toInt(),
                0x45EFE7FB.toInt(),
                0x45FFF2D1.toInt(),
                0x45E0F2EA.toInt()
            )
            washPaint.color = washColors[(b - 1) % washColors.size]
            val corner = 8f * density
            canvas.drawRoundRect(r, corner, corner, washPaint)
            canvas.drawRoundRect(r, corner, corner, dustEdgePaint)
            canvas.drawRoundRect(r, corner, corner, chalkPaint)

            // Large readable chalk number tucked cleanly toward top-left inside box
            val textSize = (minOf(r.width(), r.height()) * 0.34f).coerceIn(18f * density, 34f * density)
            numPaint.textSize = textSize
            numShadowPaint.textSize = textSize
            val nx = r.left + r.width() * 0.24f
            val fm = numPaint.fontMetrics
            val ny = r.top + r.height() * 0.24f - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(b.toString(), nx + 1f * density, ny + 1.5f * density, numShadowPaint)
            canvas.drawText(b.toString(), nx, ny, numPaint)

            // Small won house in bottom-right corner so it never hides the box number
            if (b in houses) {
                val hBmp = houseAndroid
                if (hBmp != null) {
                    val hSize = (minOf(r.width(), r.height()) * 0.42f).coerceIn(22f * density, 44f * density)
                    val dst = RectF(
                        r.right - hSize - 5f * density,
                        r.bottom - hSize - 4f * density,
                        r.right - 5f * density,
                        r.bottom - 4f * density
                    )
                    canvas.drawBitmap(hBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                }
            }
        }

        // 2. Gunung half-circle at the top (portrait) / right (landscape)
        val topGeom = layout.box(EngklekCourt.BOX_TOP)
        val tr = RectF(topGeom.rect.left, topGeom.rect.top, topGeom.rect.right, topGeom.rect.bottom)
        val topPath = Path()
        if (layout.isPortrait) {
            val oval = RectF(tr.left, tr.top, tr.right, tr.bottom + tr.height())
            topPath.addArc(oval, 180f, 180f)
            topPath.close()
        } else {
            val oval = RectF(tr.left - tr.width(), tr.top, tr.right, tr.bottom)
            topPath.addArc(oval, -90f, 180f)
            topPath.close()
        }
        washPaint.color = 0x52FFE5A8
        canvas.drawPath(topPath, washPaint)
        canvas.drawPath(topPath, dustEdgePaint)
        canvas.drawPath(topPath, chalkPaint)

        // Subtle Start chalk line
        val sRect = layout.box(EngklekCourt.BOX_START).rect
        val startLinePaint = Paint(chalkPaint).apply { strokeWidth = 3.5f * density }
        if (layout.isPortrait) {
            canvas.drawLine(sRect.left, layout.courtRect.bottom + 4f * density, sRect.right, layout.courtRect.bottom + 4f * density, startLinePaint)
        } else {
            canvas.drawLine(layout.courtRect.left - 4f * density, sRect.top, layout.courtRect.left - 4f * density, sRect.bottom, startLinePaint)
        }
    }

    private fun sampleSizeFor(@DrawableRes resId: Int, maxEdgePx: Int): Int {
        val longest = boundsCache.getOrPut(resId) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, resId, bounds)
            maxOf(bounds.outWidth, bounds.outHeight)
        }
        var sample = 1
        while (longest / (sample * 2) >= maxEdgePx) sample *= 2
        return sample
    }

    private fun decodeSampled(
        @DrawableRes resId: Int,
        sampleSize: Int,
        config: Bitmap.Config
    ): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = config
        }
        return BitmapFactory.decodeResource(resources, resId, opts)
    }

    companion object {
        private const val MAX_COURT_BITMAP_EDGE_PX = 1280

        @DrawableRes
        fun gacoDrawableRes(gaco: EngklekGaco): Int = when (gaco) {
            EngklekGaco.GENTENG -> R.drawable.egk_gaco_genteng
            EngklekGaco.BATU -> R.drawable.egk_gaco_batu
            EngklekGaco.KERAMIK -> R.drawable.egk_gaco_keramik
        }
    }
}
