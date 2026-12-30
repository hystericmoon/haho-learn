package com.example.games.susunbatik

import android.app.ActivityManager
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.ui.components.decodePicture
import com.example.ui.components.decodeScreenPicture
import com.example.ui.components.pictureSample
import com.example.ui.components.pictureSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Decodes and caches all Susun Batik bitmaps off the main thread, builds the pre-baked
 * 3D clay tile [ImageBitmap]s (exact 4-step recipe), pre-bakes the carved teak board frame
 * + pressed wells bitmap, and recolours the 6 base cloth bitmaps into 30 distinct cloths.
 *
 * Memory: one background (the current orientation) and an LRU of cloths bounded to
 * [clothCacheBytes]. Bitmaps are never recycled, because an evicted one may still be on screen.
 */
internal class SusunBatikArtCache(
    private val resources: Resources,
    clothCacheBytes: Int = DEFAULT_CLOTH_CACHE_BYTES,
    private val lowRam: Boolean = false
) {

    /** Only one decode or recolour at a time: keeps the memory peak low and the caches consistent. */
    private val loadMutex = Mutex()

    private var background: Pair<Boolean, ImageBitmap>? = null
    private val rawTiles = ConcurrentHashMap<BatikMotif, Bitmap>()

    /** Cloth id + decode sample size, so a small thumbnail is never stretched to a large view. */
    private data class ClothKey(val clothId: String, val sampleSize: Int)

    private val cloths = object : LruCache<ClothKey, Bitmap>(clothCacheBytes) {
        override fun sizeOf(key: ClothKey, value: Bitmap): Int = value.allocationByteCount
    }

    // Pre-baked clay tile bitmaps keyed by (motif, cellPx). Main thread only.
    private var cachedTileCellPx: Int = -1
    private val bakedBoardTiles = HashMap<BatikMotif, ImageBitmap>()
    private var cachedTrayCellPx: Int = -1
    private val bakedTrayTiles = HashMap<BatikMotif, ImageBitmap>()

    // Pre-baked teak board + pressed wells bitmap (rebuilt only when pixel size changes)
    private var boardBaseKey: BoardBaseKey? = null
    private var bakedBoardBase: ImageBitmap? = null

    data class BoardBaseKey(
        val boardSize: Int,
        val totalPx: Int,
        val framePadPx: Int,
        val cellPx: Int,
        val cellGapPx: Int
    )

    suspend fun preloadCoreAssets() = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            for (motif in BatikMotif.entries) {
                if (!rawTiles.containsKey(motif)) {
                    // A cell is at most a fifth of the screen's short side.
                    val px = min(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels) / 5
                    resources.decodePicture(tileDrawableRes(motif), px, px)?.let { bmp ->
                        rawTiles[motif] = bmp
                    }
                }
            }
        }
    }

    /** Background for one orientation; the other orientation's bitmap is dropped. */
    suspend fun loadBackground(isLandscape: Boolean): ImageBitmap? =
        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                background?.takeIf { it.first == isLandscape }?.let { return@withLock it.second }
                background = null
                val res = if (isLandscape) R.drawable.batik_bg_land else R.drawable.batik_bg_port
                resources.decodeScreenPicture(res, !isLandscape, Bitmap.Config.RGB_565, lowRam)
                    ?.asImageBitmap()
                    ?.also { background = isLandscape to it }
            }
        }

    suspend fun getOrLoadCloth(cloth: BatikClothSpec, maxEdgePx: Int = clothEdgePx(STRIP_CLOTH_DP)): ImageBitmap? {
        peekCloth(cloth.id, maxEdgePx)?.let { return it }
        return withContext(Dispatchers.IO) {
            loadMutex.withLock {
                val res = clothDrawableRes(cloth.motif)
                val key = ClothKey(cloth.id, sampleSizeFor(res, maxEdgePx))
                cloths.get(key)?.let { return@withLock it.asImageBitmap() }

                // The klasik cloth is the undyed base, so reuse it when it is already cached.
                val klasikId = "${cloth.motif.id}_${BatikColorSet.KLASIK.id}"
                val base = cloths.get(ClothKey(klasikId, key.sampleSize))
                    ?: decodeSampled(res, key.sampleSize, Bitmap.Config.RGB_565)
                    ?: return@withLock null

                val finalBitmap = if (cloth.colorSet.tintArgb == null) {
                    base
                } else {
                    recolorClothBitmap(base, cloth.colorSet)
                }
                cloths.put(key, finalBitmap)
                finalBitmap.asImageBitmap()
            }
        }
    }

    /** Fast synchronous lookup for an already-loaded cloth of this size (null until loaded). */
    fun peekCloth(clothId: String, maxEdgePx: Int): ImageBitmap? {
        val motif = BatikClothCatalog.byId(clothId)?.motif ?: return null
        val sample = sampleSizeFor(clothDrawableRes(motif), maxEdgePx)
        return cloths.get(ClothKey(clothId, sample))?.asImageBitmap()
    }

    /** Bytes held by cached cloths. */
    fun clothBytesInUse(): Int = cloths.size()

    private val sizes = ConcurrentHashMap<Int, IntSize>()

    /** Shrinks a picture whose longest edge is drawn [maxEdgePx] long. */
    private fun sampleSizeFor(@DrawableRes resId: Int, maxEdgePx: Int): Int {
        val size = sizes.getOrPut(resId) { resources.pictureSize(resId) }
        val longest = maxOf(size.width, size.height).coerceAtLeast(1)
        return pictureSample(size.width, size.height, size.width * maxEdgePx / longest, size.height * maxEdgePx / longest)
    }

    /** Longest edge to ask for when a cloth is shown [widthDp] wide at most. */
    fun clothEdgePx(widthDp: Int): Int {
        val screen = resources.displayMetrics
        // The rack's shape is a little taller than the cloth file, hence the extra tenth.
        return (minOf(widthDp * screen.density, screen.widthPixels.toFloat()) * 1.1f).roundToInt()
    }

    /**
     * Pre-composed clay tile [ImageBitmap] implementing the exact 4-step Tile Recipe:
     * 1. Contact shadow (#2D2A4A at 18%, 2dp down, no blur)
     * 2. Clay lip (darker lip tone, 4dp deep below face)
     * 3. Rounded face (corner radius = 22% of cell) drawn from batik_tile_<motif>.webp
     * 4. 1.5dp light rim on top/left, soft gloss band in top quarter at 14% white, darker bottom edge.
     */
    fun getBakedBoardTile(motif: BatikMotif, cellPx: Int, density: Float): ImageBitmap? {
        if (cellPx <= 4) return null
        if (cachedTileCellPx != cellPx) {
            bakedBoardTiles.clear()
            cachedTileCellPx = cellPx
        }
        bakedBoardTiles[motif]?.let { return it }
        val source = rawTiles[motif] ?: return null
        return bakeClayTile(source, motif, cellPx, density, isTray = false).also {
            bakedBoardTiles[motif] = it
        }
    }

    fun getBakedTrayTile(motif: BatikMotif, cellPx: Int, density: Float): ImageBitmap? {
        if (cellPx <= 4) return null
        if (cachedTrayCellPx != cellPx) {
            bakedTrayTiles.clear()
            cachedTrayCellPx = cellPx
        }
        bakedTrayTiles[motif]?.let { return it }
        val source = rawTiles[motif] ?: return null
        return bakeClayTile(source, motif, cellPx, density, isTray = true).also {
            bakedTrayTiles[motif] = it
        }
    }

    /**
     * Pre-baked carved teak wood board frame (#B97A4A, lip #8D5A34) with pressed-in cream
     * wells (#FFF1D8 with dark top inner shadow and light bottom inner edge).
     * Rebuilt ONLY when board dimensions change.
     */
    fun getBakedBoardBase(
        boardSize: Int,
        totalPx: Int,
        framePadPx: Int,
        cellPx: Int,
        cellGapPx: Int,
        density: Float
    ): ImageBitmap? {
        if (totalPx <= 8 || cellPx <= 4) return null
        val key = BoardBaseKey(boardSize, totalPx, framePadPx, cellPx, cellGapPx)
        if (boardBaseKey == key && bakedBoardBase != null) return bakedBoardBase

        val lipPx = (7f * density).roundToInt().coerceAtLeast(4)
        val shadowExtraPx = (4f * density).roundToInt().coerceAtLeast(2)
        val bmpW = totalPx
        val bmpH = totalPx + lipPx + shadowExtraPx
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val outerRadius = (18f * density).coerceAtMost(totalPx * 0.08f)

        // 1. Soft board contact shadow on the workbench
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.argb(48, 0x2D, 0x2A, 0x4A)
        canvas.drawRoundRect(
            RectF(2f, (lipPx + shadowExtraPx * 0.7f), bmpW - 2f, bmpH.toFloat()),
            outerRadius,
            outerRadius,
            paint
        )

        // 2. Teak wood 3D bottom lip (#8D5A34)
        paint.color = 0xFF8D5A34.toInt()
        canvas.drawRoundRect(
            RectF(0f, lipPx.toFloat(), bmpW.toFloat(), (totalPx + lipPx).toFloat()),
            outerRadius,
            outerRadius,
            paint
        )

        // 3. Carved teak frame top body (#B97A4A with warm top-to-bottom wood sheen)
        paint.shader = LinearGradient(
            0f, 0f, 0f, totalPx.toFloat(),
            0xFFC68756.toInt(),
            0xFFAE6E3F.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            RectF(0f, 0f, bmpW.toFloat(), totalPx.toFloat()),
            outerRadius,
            outerRadius,
            paint
        )
        paint.shader = null

        // Subtle warm carved inner groove around the grid tray
        val trayInset = (framePadPx - 3f * density).coerceAtLeast(2f)
        val trayRadius = (12f * density).coerceAtMost(outerRadius * 0.8f)
        paint.color = 0xFF9C643B.toInt()
        canvas.drawRoundRect(
            RectF(trayInset, trayInset, totalPx - trayInset, totalPx - trayInset),
            trayRadius,
            trayRadius,
            paint
        )

        // Subtle teak wood top-left rim highlight
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f * density
        paint.color = AndroidColor.argb(110, 0xFF, 0xE7, 0xC6)
        canvas.drawRoundRect(
            RectF(
                paint.strokeWidth / 2f,
                paint.strokeWidth / 2f,
                totalPx - paint.strokeWidth / 2f,
                totalPx - paint.strokeWidth / 2f
            ),
            outerRadius,
            outerRadius,
            paint
        )

        // 4. Pressed-in empty wells (#FFF1D8 with dark top inner edge + light bottom inner edge)
        val gridSpan = boardSize * cellPx + (boardSize - 1) * cellGapPx
        val origin = ((totalPx - gridSpan) / 2f)
        val wellRadius = cellPx * 0.20f
        val wellRect = RectF()
        val wellClipPath = Path()

        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                val left = origin + c * (cellPx + cellGapPx)
                val top = origin + r * (cellPx + cellGapPx)
                wellRect.set(left, top, left + cellPx, top + cellPx)

                // Base cream well
                paint.style = Paint.Style.FILL
                paint.color = 0xFFFFF1D8.toInt()
                canvas.drawRoundRect(wellRect, wellRadius, wellRadius, paint)

                // Clipped recessed shadow at top and soft catch-light at bottom so well looks pressed in
                canvas.save()
                wellClipPath.reset()
                wellClipPath.addRoundRect(wellRect, wellRadius, wellRadius, Path.Direction.CW)
                canvas.clipPath(wellClipPath)

                // Dark top inner edge + subtle left shade
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (2.2f * density).coerceAtLeast(1.8f)
                paint.color = AndroidColor.argb(68, 0x7A, 0x4C, 0x28)
                canvas.drawRoundRect(
                    RectF(wellRect.left, wellRect.top + 1f, wellRect.right, wellRect.bottom + 3f * density),
                    wellRadius,
                    wellRadius,
                    paint
                )

                // Soft vertical recess tint near top
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    0f, wellRect.top, 0f, wellRect.top + cellPx * 0.28f,
                    AndroidColor.argb(26, 0x8D, 0x5A, 0x34),
                    AndroidColor.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(wellRect.left, wellRect.top, wellRect.right, wellRect.top + cellPx * 0.28f, paint)
                paint.shader = null

                // Thin light inner highlight along the bottom edge
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (1.5f * density).coerceAtLeast(1.2f)
                paint.color = AndroidColor.argb(190, 0xFF, 0xFF, 0xFF)
                canvas.drawLine(
                    wellRect.left + wellRadius * 0.6f,
                    wellRect.bottom - paint.strokeWidth * 0.5f,
                    wellRect.right - wellRadius * 0.6f,
                    wellRect.bottom - paint.strokeWidth * 0.5f,
                    paint
                )
                canvas.restore()
            }
        }

        val imageBitmap = bitmap.asImageBitmap()
        boardBaseKey = key
        bakedBoardBase = imageBitmap
        return imageBitmap
    }

    private fun bakeClayTile(
        source: Bitmap,
        motif: BatikMotif,
        cellPx: Int,
        density: Float,
        isTray: Boolean
    ): ImageBitmap {
        val lipDp = if (isTray) 3f else 4f
        val shadowDp = if (isTray) 1.5f else 2f
        val lipPx = (lipDp * density).roundToInt().coerceAtLeast(2)
        val shadowPx = (shadowDp * density).roundToInt().coerceAtLeast(1)
        val bmpW = cellPx
        val bmpH = cellPx + lipPx + shadowPx

        val out = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cornerR = cellPx * 0.22f
        val faceH = (cellPx - (lipPx * 0.35f)).coerceAtLeast(cellPx * 0.82f)
        val faceRect = RectF(0f, 0f, cellPx.toFloat(), faceH)
        val lipRect = RectF(0f, lipPx.toFloat(), cellPx.toFloat(), faceH + lipPx)
        val shadowRect = RectF(0f, (lipPx + shadowPx).toFloat(), cellPx.toFloat(), faceH + lipPx + shadowPx)

        // Step 1: Contact shadow (#2D2A4A at 18%, offset 2dp down, no blur)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.argb(46, 0x2D, 0x2A, 0x4A)
        canvas.drawRoundRect(shadowRect, cornerR, cornerR, paint)

        // Step 2: Clay lip (tile's darker lip tone, 4dp deep below the face)
        paint.color = motif.lipColorArgb.toInt()
        canvas.drawRoundRect(lipRect, cornerR, cornerR, paint)

        // Step 3: Face clipped to rounded square (22% corner radius) from batik_tile_<motif>.webp
        val clipPath = Path().apply {
            addRoundRect(faceRect, cornerR, cornerR, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // Solid clay base colour fallback behind bitmap
        paint.color = motif.baseColorArgb.toInt()
        canvas.drawRect(faceRect, paint)

        // Draw generated clay batik tile bitmap cleanly edge-to-edge
        val srcRect = Rect(0, 0, source.width, source.height)
        canvas.drawBitmap(source, srcRect, faceRect, paint)

        // Step 4a: Soft gloss band in the top quarter at 14% white
        val glossH = faceH * 0.26f
        paint.shader = LinearGradient(
            0f, 0f, 0f, glossH,
            AndroidColor.argb(38, 255, 255, 255), // ~15% white
            AndroidColor.argb(0, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, cellPx.toFloat(), glossH, paint)
        paint.shader = null

        // Step 4b: Slightly darker inner edge at the bottom of the face
        val bottomShadeH = faceH * 0.16f
        paint.shader = LinearGradient(
            0f, faceH - bottomShadeH, 0f, faceH,
            AndroidColor.TRANSPARENT,
            AndroidColor.argb(54, 0x1A, 0x10, 0x0B),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, faceH - bottomShadeH, cellPx.toFloat(), faceH, paint)
        paint.shader = null

        // Step 4c: 1.5dp light rim along top and left edges
        val rimStroke = (1.5f * density).coerceIn(1.2f, 3.2f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = rimStroke
        paint.shader = LinearGradient(
            0f, 0f, cellPx.toFloat(), faceH,
            AndroidColor.argb(155, 255, 250, 238),
            AndroidColor.argb(12, 255, 250, 238),
            Shader.TileMode.CLAMP
        )
        val half = rimStroke / 2f
        canvas.drawRoundRect(
            RectF(half, half, cellPx - half, faceH - half),
            (cornerR - half).coerceAtLeast(0f),
            (cornerR - half).coerceAtLeast(0f),
            paint
        )
        paint.shader = null
        canvas.restore()

        return out.asImageBitmap()
    }

    /**
     * Recolours one of the 6 base cloth bitmaps into one of the 4 extra colour sets in code:
     * keeps bright warm cream wax lines untouched while smoothly shifting the darker dye
     * regions toward [colorSet.tintArgb], preserving woven cotton texture.
     */
    private fun recolorClothBitmap(base: Bitmap, colorSet: BatikColorSet): Bitmap {
        val tint = colorSet.tintArgb?.toInt() ?: return base
        val tintR = AndroidColor.red(tint)
        val tintG = AndroidColor.green(tint)
        val tintB = AndroidColor.blue(tint)
        val strength = colorSet.tintStrength

        val w = base.width
        val h = base.height
        val pixels = IntArray(w * h)
        base.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = px ushr 24
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            // Relative luminance [0..1]
            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            // High luminance pixels are cream wax lines -> preserve warm cream!
            // Mid/dark pixels are dye -> blend smoothly toward the colour set's dye hue.
            val dyeWeight = ((0.82f - lum) / 0.56f).coerceIn(0f, 1f) * strength
            if (dyeWeight > 0.01f) {
                // Keep cotton weave luminance modulation while shifting chromatic hue
                val targetScale = (0.45f + lum * 1.15f).coerceIn(0.35f, 1.25f)
                val tr = (tintR * targetScale).roundToInt().coerceIn(0, 255)
                val tg = (tintG * targetScale).roundToInt().coerceIn(0, 255)
                val tb = (tintB * targetScale).roundToInt().coerceIn(0, 255)

                val nr = (r + (tr - r) * dyeWeight).roundToInt().coerceIn(0, 255)
                val ng = (g + (tg - g) * dyeWeight).roundToInt().coerceIn(0, 255)
                val nb = (b + (tb - b) * dyeWeight).roundToInt().coerceIn(0, 255)
                pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun decodeSampled(
        @DrawableRes resId: Int,
        sampleSize: Int,
        config: Bitmap.Config = Bitmap.Config.ARGB_8888
    ): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = config
        }
        return BitmapFactory.decodeResource(resources, resId, opts)
    }

    companion object {
        const val STRIP_CLOTH_DP = 720
        const val FINISHED_CLOTH_DP = 820
        const val INSPECT_CLOTH_DP = 520
        const val CARD_CLOTH_DP = 360
        const val DEFAULT_CLOTH_CACHE_BYTES = 24 * 1024 * 1024
        const val LOW_RAM_CLOTH_CACHE_BYTES = 12 * 1024 * 1024

        fun clothCacheBytesFor(context: Context): Int {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val lowRam = am != null && (am.isLowRamDevice || am.memoryClass <= 128)
            return if (lowRam) LOW_RAM_CLOTH_CACHE_BYTES else DEFAULT_CLOTH_CACHE_BYTES
        }

        @DrawableRes
        fun tileDrawableRes(motif: BatikMotif): Int = when (motif) {
            BatikMotif.KAWUNG -> R.drawable.batik_tile_kawung
            BatikMotif.PARANG -> R.drawable.batik_tile_parang
            BatikMotif.TRUNTUM -> R.drawable.batik_tile_truntum
            BatikMotif.MEGA_MENDUNG -> R.drawable.batik_tile_megamendung
            BatikMotif.CEPLOK -> R.drawable.batik_tile_ceplok
            BatikMotif.TAMBAL -> R.drawable.batik_tile_tambal
        }

        @DrawableRes
        fun clothDrawableRes(motif: BatikMotif): Int = when (motif) {
            BatikMotif.KAWUNG -> R.drawable.batik_cloth_kawung
            BatikMotif.PARANG -> R.drawable.batik_cloth_parang
            BatikMotif.TRUNTUM -> R.drawable.batik_cloth_truntum
            BatikMotif.MEGA_MENDUNG -> R.drawable.batik_cloth_megamendung
            BatikMotif.CEPLOK -> R.drawable.batik_cloth_ceplok
            BatikMotif.TAMBAL -> R.drawable.batik_cloth_tambal
        }
    }
}

/**
 * Draws a faint, delicate pencil outline of [motif] on unfinished cream cloths in Collection.
 * Pure geometry, clouds, and plants — zero faces or animals.
 */
internal fun DrawScope.drawUnfinishedMotifPencil(
    motif: BatikMotif,
    strokeColor: Color = SusunBatikPalette.PencilStroke.copy(alpha = 0.36f)
) {
    val stroke = Stroke(width = (1.3f * density).coerceAtLeast(1.2f))
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = min(size.width, size.height) * 0.28f

    when (motif) {
        BatikMotif.KAWUNG -> {
            // 4 graceful elongated Kawung petals meeting at center + tiny dot
            val petalW = unit * 0.44f
            val petalH = unit * 0.82f
            val offset = unit * 0.48f
            drawOval(strokeColor, Offset(cx - petalW * 0.5f, cy - offset - petalH * 0.5f), Size(petalW, petalH), style = stroke)
            drawOval(strokeColor, Offset(cx - petalW * 0.5f, cy + offset - petalH * 0.5f), Size(petalW, petalH), style = stroke)
            drawOval(strokeColor, Offset(cx - offset - petalH * 0.5f, cy - petalW * 0.5f), Size(petalH, petalW), style = stroke)
            drawOval(strokeColor, Offset(cx + offset - petalH * 0.5f, cy - petalW * 0.5f), Size(petalH, petalW), style = stroke)
            drawCircle(strokeColor, radius = unit * 0.12f, center = Offset(cx, cy), style = stroke)
        }
        BatikMotif.PARANG -> {
            // Parallel diagonal S-wave ribbons
            val path = androidx.compose.ui.graphics.Path()
            for (k in -1..1) {
                val shift = k * unit * 0.72f
                path.reset()
                path.moveTo(cx - unit * 1.1f + shift, cy + unit * 0.85f)
                path.cubicTo(
                    cx - unit * 0.4f + shift, cy + unit * 0.1f,
                    cx + unit * 0.4f + shift, cy - unit * 0.1f,
                    cx + unit * 1.1f + shift, cy - unit * 0.85f
                )
                drawPath(path, strokeColor, style = stroke)
            }
        }
        BatikMotif.TRUNTUM -> {
            // 8-petal star flower around center circle
            drawCircle(strokeColor, radius = unit * 0.22f, center = Offset(cx, cy), style = stroke)
            for (i in 0 until 8) {
                val angle = (i * PI / 4.0).toFloat()
                val px = cx + cos(angle) * unit * 0.68f
                val py = cy + sin(angle) * unit * 0.68f
                drawCircle(strokeColor, radius = unit * 0.24f, center = Offset(px, py), style = stroke)
            }
        }
        BatikMotif.MEGA_MENDUNG -> {
            // Layered scalloped cloud with curling sides
            val path = androidx.compose.ui.graphics.Path()
            for (layer in 0 until 2) {
                val s = 1.0f - layer * 0.30f
                val w = unit * 1.05f * s
                val h = unit * 0.54f * s
                path.reset()
                path.moveTo(cx - w, cy + h * 0.35f)
                path.cubicTo(cx - w * 1.15f, cy - h * 0.35f, cx - w * 0.55f, cy - h * 0.9f, cx - w * 0.25f, cy - h * 0.45f)
                path.cubicTo(cx - w * 0.1f, cy - h * 1.15f, cx + w * 0.1f, cy - h * 1.15f, cx + w * 0.25f, cy - h * 0.45f)
                path.cubicTo(cx + w * 0.55f, cy - h * 0.9f, cx + w * 1.15f, cy - h * 0.35f, cx + w, cy + h * 0.35f)
                path.cubicTo(cx + w * 0.5f, cy + h * 0.65f, cx - w * 0.5f, cy + h * 0.65f, cx - w, cy + h * 0.35f)
                drawPath(path, strokeColor, style = stroke)
            }
        }
        BatikMotif.CEPLOK -> {
            // Nested diamond rosette
            for (scale in listOf(1.0f, 0.62f)) {
                val r = unit * scale
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(path, strokeColor, style = stroke)
            }
            drawCircle(strokeColor, radius = unit * 0.2f, center = Offset(cx, cy), style = stroke)
        }
        BatikMotif.TAMBAL -> {
            // Patchwork X diagonal quarters with tiny interior lines
            val r = unit * 0.92f
            drawRect(strokeColor, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = stroke)
            drawLine(strokeColor, Offset(cx - r, cy - r), Offset(cx + r, cy + r), strokeWidth = stroke.width)
            drawLine(strokeColor, Offset(cx + r, cy - r), Offset(cx - r, cy + r), strokeWidth = stroke.width)
            drawLine(strokeColor, Offset(cx - r * 0.5f, cy - r * 0.72f), Offset(cx + r * 0.5f, cy - r * 0.72f), strokeWidth = stroke.width)
            drawLine(strokeColor, Offset(cx - r * 0.5f, cy + r * 0.72f), Offset(cx + r * 0.5f, cy + r * 0.72f), strokeWidth = stroke.width)
        }
    }
}
