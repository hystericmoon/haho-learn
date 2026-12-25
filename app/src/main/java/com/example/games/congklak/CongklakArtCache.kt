package com.example.games.congklak

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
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
 * Off-main-thread bitmap loader and baker for Congklak:
 * - Loads ONLY the current orientation's background (drops the other).
 * - Loads ONLY the currently selected seed set at display size, pre-baked in 4 rotations
 *   with a crisp 1dp contact shadow (#2D2A4A at 18%, zero blur).
 * - Pre-bakes the boat-shaped carved teak board (with cgk_wood texture, 10dp lip, botanical
 *   leaf/wave edge carving, and deeply scooped concave holes & oval stores) into one bitmap.
 * - Maintains a cached resting board+seeds snapshot so moving animations only patch the
 *   specific holes whose seed counts changed, keeping 60 FPS on Android 7 1-2 GB tablets.
 */
internal class CongklakArtCache(private val resources: Resources) {

    private val loadMutex = Mutex()
    private val boundsCache = ConcurrentHashMap<Int, Int>()

    private var background: Pair<Boolean, ImageBitmap>? = null
    private var woodBitmap: Bitmap? = null

    private var activeRawSeed: Pair<CongklakSeedSet, Bitmap>? = null
    private val collectionThumbs = ConcurrentHashMap<CongklakSeedSet, ImageBitmap>()

    // 4 pre-baked rotated seed bitmaps (with 1dp contact shadow) for current (seedSet, seedPx, hasRaw).
    private data class SeedBakeKey(val seedSet: CongklakSeedSet, val seedPx: Int, val hasRaw: Boolean)
    private var seedBakeKey: SeedBakeKey? = null
    private var bakedSeedAndroid: List<Bitmap> = emptyList()
    private var bakedSeedCompose: List<ImageBitmap> = emptyList()

    // Pre-baked empty boat board bitmap (rebuilt only when layout dimensions, boardSize, or wood load change).
    private data class BoardBaseKey(
        val boardSize: CongklakBoardSize,
        val isPortrait: Boolean,
        val widthPx: Int,
        val heightPx: Int,
        val hasWood: Boolean
    )
    private var boardBaseKey: BoardBaseKey? = null
    private var bakedBoardBaseAndroid: Bitmap? = null

    // Resting board + resting seeds composite bitmap (patched per-hole during moves!).
    private var snapshotBitmap: Bitmap? = null
    private var snapshotCompose: ImageBitmap? = null
    private var snapshotCanvas: AndroidCanvas? = null
    private var snapshotLayoutKey: BoardBaseKey? = null
    private var snapshotSeedKey: SeedBakeKey? = null
    private var snapshotPitCounts: IntArray? = null
    private var snapshotScale: Float = 1f

    private val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** Loads the teak wood grain texture once (sampled to display size, RGB_565). */
    suspend fun preloadWood(maxEdgePx: Int = 1024) = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            if (woodBitmap == null) {
                val res = R.drawable.cgk_wood
                woodBitmap = decodeSampled(res, sampleSizeFor(res, maxEdgePx), Bitmap.Config.RGB_565)
            }
        }
    }

    /** Loads ONLY the background for the current orientation; drops the other orientation. */
    suspend fun loadBackground(isPortrait: Boolean, maxEdgePx: Int = 1280): ImageBitmap? =
        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                background?.takeIf { it.first == isPortrait }?.let { return@withLock it.second }
                background = null
                val res = if (isPortrait) R.drawable.cgk_bg_port else R.drawable.cgk_bg_land
                decodeSampled(res, sampleSizeFor(res, maxEdgePx), Bitmap.Config.RGB_565)
                    ?.asImageBitmap()
                    ?.also { background = isPortrait to it }
            }
        }

    /** Loads ONLY the active seed set bitmap off the main thread. */
    suspend fun loadActiveSeed(seedSet: CongklakSeedSet, maxEdgePx: Int = 192): Boolean =
        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                if (activeRawSeed?.first == seedSet) return@withLock true
                val res = seedDrawableRes(seedSet)
                val decoded = decodeSampled(res, sampleSizeFor(res, maxEdgePx), Bitmap.Config.ARGB_8888)
                if (decoded != null) {
                    activeRawSeed = seedSet to decoded
                    true
                } else {
                    false
                }
            }
        }

    /** Loads small sampled thumbnails for Koleksi Biji & Start button. */
    suspend fun loadCollectionThumbnail(seedSet: CongklakSeedSet, maxEdgePx: Int = 144): ImageBitmap? {
        collectionThumbs[seedSet]?.let { return it }
        return withContext(Dispatchers.IO) {
            loadMutex.withLock {
                collectionThumbs[seedSet]?.let { return@withLock it }
                val res = seedDrawableRes(seedSet)
                decodeSampled(res, sampleSizeFor(res, maxEdgePx), Bitmap.Config.ARGB_8888)
                    ?.asImageBitmap()
                    ?.also { collectionThumbs[seedSet] = it }
            }
        }
    }

    fun peekCollectionThumbnail(seedSet: CongklakSeedSet): ImageBitmap? = collectionThumbs[seedSet]

    /** Returns 4 pre-baked rotated Compose [ImageBitmap]s (each with 1dp contact shadow). */
    fun getBakedSeedsCompose(seedSet: CongklakSeedSet, seedPx: Int, density: Float): List<ImageBitmap> {
        ensureSeedsBaked(seedSet, seedPx, density)
        return bakedSeedCompose
    }

    /**
     * Returns the cached resting board+seeds [ImageBitmap] matching [pitCounts].
     * Caps offscreen bitmap size to [MAX_BOARD_BITMAP_EDGE_PX] for 1–2 GB RAM devices.
     * When only a few holes changed since the previous frame, patches ONLY those holes'
     * bounding rects from [bakedBoardBaseAndroid] and redraws only those holes' seeds!
     */
    fun getRestingBoardSnapshot(
        layout: CongklakBoardLayout,
        seedSet: CongklakSeedSet,
        pitCounts: List<Int>,
        density: Float
    ): ImageBitmap? {
        val w = layout.canvasWidth.roundToInt()
        val h = layout.canvasHeight.roundToInt()
        if (w <= 8 || h <= 8) return null

        val maxDim = maxOf(w, h)
        val scale = if (maxDim > MAX_BOARD_BITMAP_EDGE_PX) {
            MAX_BOARD_BITMAP_EDGE_PX.toFloat() / maxDim.toFloat()
        } else {
            1f
        }
        val bmpW = (w * scale).roundToInt().coerceAtLeast(8)
        val bmpH = (h * scale).roundToInt().coerceAtLeast(8)

        val seedPx = layout.seedDrawPx.roundToInt().coerceAtLeast(12)
        val hasRaw = activeRawSeed?.first == seedSet
        val hasWood = woodBitmap != null
        ensureSeedsBaked(seedSet, seedPx, density)

        val baseKey = BoardBaseKey(layout.boardSize, layout.isPortrait, bmpW, bmpH, hasWood)
        val baseBmp = ensureBoardBaseBaked(baseKey, layout, scale, density) ?: return null
        val curSeedKey = SeedBakeKey(seedSet, seedPx, hasRaw)

        val needFullRebuild = snapshotBitmap == null ||
            snapshotLayoutKey != baseKey ||
            snapshotSeedKey != curSeedKey ||
            snapshotPitCounts == null ||
            snapshotPitCounts?.size != pitCounts.size

        if (needFullRebuild) {
            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bmp)
            canvas.drawBitmap(baseBmp, 0f, 0f, null)
            canvas.save()
            if (scale < 1f) canvas.scale(scale, scale)
            for (idx in pitCounts.indices) {
                drawPitSeedsIntoCanvas(canvas, layout, idx, pitCounts[idx])
            }
            canvas.restore()
            snapshotBitmap = bmp
            snapshotCanvas = canvas
            snapshotCompose = bmp.asImageBitmap()
            snapshotLayoutKey = baseKey
            snapshotSeedKey = curSeedKey
            snapshotPitCounts = pitCounts.toIntArray()
            snapshotScale = scale
            return snapshotCompose
        }

        // Incremental dirty-pit update: redraw ONLY the holes whose count changed!
        val prevCounts = snapshotPitCounts!!
        val canvas = snapshotCanvas!!
        var anyChanged = false
        for (idx in pitCounts.indices) {
            if (prevCounts[idx] != pitCounts[idx]) {
                val pit = layout.pit(idx)
                val pad = (layout.seedDrawPx * 0.65f + 4f * density)
                val dirtyLeft = ((pit.center.x - pit.radiusX - pad) * snapshotScale).roundToInt().coerceIn(0, bmpW)
                val dirtyTop = ((pit.center.y - pit.radiusY - pad) * snapshotScale).roundToInt().coerceIn(0, bmpH)
                val dirtyRight = ((pit.center.x + pit.radiusX + pad) * snapshotScale).roundToInt().coerceIn(0, bmpW)
                val dirtyBottom = ((pit.center.y + pit.radiusY + pad) * snapshotScale).roundToInt().coerceIn(0, bmpH)
                if (dirtyRight > dirtyLeft && dirtyBottom > dirtyTop) {
                    val dirtyRect = Rect(dirtyLeft, dirtyTop, dirtyRight, dirtyBottom)
                    canvas.save()
                    canvas.clipRect(dirtyRect)
                    canvas.drawBitmap(baseBmp, dirtyRect, dirtyRect, null)
                    if (snapshotScale < 1f) canvas.scale(snapshotScale, snapshotScale)
                    drawPitSeedsIntoCanvas(canvas, layout, idx, pitCounts[idx])
                    canvas.restore()
                }
                prevCounts[idx] = pitCounts[idx]
                anyChanged = true
            }
        }
        if (anyChanged) {
            snapshotCompose = snapshotBitmap!!.asImageBitmap()
        }
        return snapshotCompose
    }

    private fun drawPitSeedsIntoCanvas(
        canvas: AndroidCanvas,
        layout: CongklakBoardLayout,
        pitIndex: Int,
        seedCount: Int
    ) {
        if (seedCount <= 0 || bakedSeedAndroid.isEmpty()) return
        val pit = layout.pit(pitIndex)
        val cap = if (pit.isStore) {
            CongklakBoardLayout.MAX_DRAWN_STORE_SEEDS
        } else {
            CongklakBoardLayout.MAX_DRAWN_HOLE_SEEDS
        }
        val toDraw = min(seedCount, cap)
        // Sort back-to-front by Y so overlapping beads layer naturally inside deep wooden cups.
        val slots = (0 until toDraw)
            .map { slot -> slot to layout.seedCenterFor(pitIndex, slot) }
            .sortedBy { it.second.y }

        // Soft pile ambient occlusion underneath multi-bead clusters (zero GPU blur).
        if (toDraw >= 3) {
            val pileAoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    pit.center.x,
                    pit.center.y + 2f,
                    maxOf(pit.radiusX, pit.radiusY) * 0.78f,
                    intArrayOf(
                        AndroidColor.argb(64, 0x22, 0x13, 0x09),
                        AndroidColor.argb(26, 0x22, 0x13, 0x09),
                        AndroidColor.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawOval(
                RectF(
                    pit.center.x - pit.radiusX * 0.85f,
                    pit.center.y - pit.radiusY * 0.85f,
                    pit.center.x + pit.radiusX * 0.85f,
                    pit.center.y + pit.radiusY * 0.85f
                ),
                pileAoPaint
            )
        }

        for ((slot, center) in slots) {
            val rotIdx = layout.seedRotationBucket(pitIndex, slot)
            val seedBmp = bakedSeedAndroid[rotIdx % bakedSeedAndroid.size]
            val drawLeft = center.x - seedBmp.width * 0.5f
            val drawTop = center.y - seedBmp.height * 0.5f
            canvas.drawBitmap(seedBmp, drawLeft, drawTop, drawPaint)
        }
    }

    private fun ensureSeedsBaked(seedSet: CongklakSeedSet, seedPx: Int, density: Float) {
        val raw = activeRawSeed?.takeIf { it.first == seedSet }?.second
        val key = SeedBakeKey(seedSet, seedPx, raw != null)
        if (seedBakeKey == key && bakedSeedAndroid.size == 4) return
        val shadowOffsetPx = (1f * density).coerceAtLeast(1f)
        val padPx = (shadowOffsetPx + 2f).roundToInt()
        val outW = seedPx + padPx * 2
        val outH = seedPx + padPx * 2 + shadowOffsetPx.roundToInt()

        val angles = floatArrayOf(0f, 36f, -42f, 108f)
        val androidList = ArrayList<Bitmap>(4)
        val composeList = ArrayList<ImageBitmap>(4)

        val shadowTightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(88, 0x1E, 0x12, 0x0A) // dark warm contact shadow, 34%
            style = Paint.Style.FILL
        }
        val shadowSoftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(38, 0x2D, 0x2A, 0x4A) // soft AO shadow, 15%
            style = Paint.Style.FILL
        }
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        for (angle in angles) {
            val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(out)
            val cx = outW * 0.5f
            val cy = padPx + seedPx * 0.5f

            if (raw != null) {
                // Step 1: Build rotated seed sprite
                val rotated = Bitmap.createBitmap(seedPx, seedPx, Bitmap.Config.ARGB_8888)
                val rc = AndroidCanvas(rotated)
                val matrix = Matrix().apply {
                    val scale = seedPx.toFloat() / raw.width.coerceAtLeast(1).toFloat()
                    postScale(scale, scale)
                    postRotate(angle, seedPx * 0.5f, seedPx * 0.5f)
                }
                rc.drawBitmap(raw, matrix, bmpPaint)

                // Step 2: Two-layer grounded contact shadow straight DOWN (zero blur!)
                val alphaMask = rotated.extractAlpha()
                canvas.drawBitmap(
                    alphaMask,
                    cx - seedPx * 0.5f + shadowOffsetPx * 0.55f,
                    cy - seedPx * 0.5f + shadowOffsetPx * 1.45f,
                    shadowSoftPaint
                )
                canvas.drawBitmap(
                    alphaMask,
                    cx - seedPx * 0.5f + shadowOffsetPx * 0.15f,
                    cy - seedPx * 0.5f + shadowOffsetPx * 0.85f,
                    shadowTightPaint
                )
                alphaMask.recycle()

                // Step 3: Draw the crisp rotated seed on top
                canvas.drawBitmap(rotated, cx - seedPx * 0.5f, cy - seedPx * 0.5f, bmpPaint)

                // Step 4: Subtle top-left specular daylight catch-light for 3D realism
                val specR = seedPx * 0.24f
                val specX = cx - seedPx * 0.16f
                val specY = cy - seedPx * 0.16f
                glossPaint.shader = RadialGradient(
                    specX, specY, specR,
                    intArrayOf(
                        AndroidColor.argb(62, 0xFF, 0xFA, 0xEE),
                        AndroidColor.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(specX, specY, specR, glossPaint)
                glossPaint.shader = null
                rotated.recycle()
            } else {
                // High-craft fallback while IO decode settles (never empty/grey)
                val rx = seedPx * 0.44f
                val ry = seedPx * 0.36f
                canvas.save()
                canvas.translate(cx, cy + shadowOffsetPx)
                canvas.rotate(angle)
                canvas.drawOval(RectF(-rx, -ry, rx, ry), shadowTightPaint)
                canvas.restore()

                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(angle)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        -rx * 0.3f, -ry * 0.3f, rx * 1.35f,
                        seedSet.highlightColorArgb.toInt(),
                        seedSet.baseColorArgb.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawOval(RectF(-rx, -ry, rx, ry), fillPaint)
                canvas.restore()
            }

            androidList.add(out)
            composeList.add(out.asImageBitmap())
        }

        seedBakeKey = key
        bakedSeedAndroid = androidList
        bakedSeedCompose = composeList
    }

    private fun ensureBoardBaseBaked(
        key: BoardBaseKey,
        layout: CongklakBoardLayout,
        scale: Float,
        density: Float
    ): Bitmap? {
        if (boardBaseKey == key && bakedBoardBaseAndroid != null) {
            return bakedBoardBaseAndroid
        }
        val bmp = Bitmap.createBitmap(key.widthPx, key.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.save()
        if (scale < 1f) canvas.scale(scale, scale)
        drawCarvedTeakBoard(canvas, layout, woodBitmap, density)
        canvas.restore()
        boardBaseKey = key
        bakedBoardBaseAndroid = bmp
        return bmp
    }

    /**
     * Draws the long boat-shaped carved teak board:
     * - Soft contact shadow on pandan mat (#2D2A4A at 20%, no blur)
     * - 10dp deep sculpted wood lip (#8D5A34)
     * - Face #B97A4A overlaid with smooth oiled teak grain (`cgk_wood`)
     * - Thin warm top-left daylight rim highlight
     * - Simple botanical leaf & wave edge carvings (plants & geometry only)
     * - Deeply scooped round holes and oval stores (#7A4A28 top-left shadow -> #D9A06B bottom-right light)
     */
    private fun drawCarvedTeakBoard(
        canvas: AndroidCanvas,
        layout: CongklakBoardLayout,
        wood: Bitmap?,
        density: Float
    ) {
        val r = layout.boardRect
        val lipPx = layout.boardLipPx
        val shadowDrop = 4.5f * density
        val isPortrait = layout.isPortrait
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        fun boatPath(rect: RectF): Path {
            val path = Path()
            if (!isPortrait) {
                val endW = rect.height() * 0.46f
                val swell = rect.height() * 0.03f
                path.moveTo(rect.left + endW, rect.top)
                path.quadTo(rect.centerX(), rect.top - swell, rect.right - endW, rect.top)
                path.cubicTo(
                    rect.right + endW * 0.10f, rect.top + rect.height() * 0.10f,
                    rect.right + endW * 0.10f, rect.bottom - rect.height() * 0.10f,
                    rect.right - endW, rect.bottom
                )
                path.quadTo(rect.centerX(), rect.bottom + swell, rect.left + endW, rect.bottom)
                path.cubicTo(
                    rect.left - endW * 0.10f, rect.bottom - rect.height() * 0.10f,
                    rect.left - endW * 0.10f, rect.top + rect.height() * 0.10f,
                    rect.left + endW, rect.top
                )
            } else {
                val endH = rect.width() * 0.46f
                val swell = rect.width() * 0.03f
                path.moveTo(rect.left, rect.top + endH)
                path.quadTo(rect.left - swell, rect.centerY(), rect.left, rect.bottom - endH)
                path.cubicTo(
                    rect.left + rect.width() * 0.10f, rect.bottom + endH * 0.10f,
                    rect.right - rect.width() * 0.10f, rect.bottom + endH * 0.10f,
                    rect.right, rect.bottom - endH
                )
                path.quadTo(rect.right + swell, rect.centerY(), rect.right, rect.top + endH)
                path.cubicTo(
                    rect.right - rect.width() * 0.10f, rect.top - endH * 0.10f,
                    rect.left + rect.width() * 0.10f, rect.top - endH * 0.10f,
                    rect.left, rect.top + endH
                )
            }
            path.close()
            return path
        }

        val faceRect = RectF(r.left, r.top, r.right, r.bottom)
        val lipRect = RectF(r.left, r.top + lipPx, r.right, r.bottom + lipPx)
        val shadowRect = RectF(r.left + 2.5f * density, r.top + lipPx + shadowDrop, r.right + 2.5f * density, r.bottom + lipPx + shadowDrop)

        // 1. Two-layer contact shadow on the woven pandan mat (zero GPU blur)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.argb(38, 0x1E, 0x12, 0x0A)
        canvas.drawPath(
            boatPath(RectF(shadowRect.left - 2f * density, shadowRect.top + 2f * density, shadowRect.right + 2f * density, shadowRect.bottom + 3f * density)),
            paint
        )
        paint.color = AndroidColor.argb(72, 0x20, 0x14, 0x0B)
        canvas.drawPath(boatPath(shadowRect), paint)

        // 2. 10dp carved teak bottom lip (#8D5A34 with rich beveled shading)
        paint.shader = LinearGradient(
            lipRect.left, lipRect.top, lipRect.left, lipRect.bottom,
            intArrayOf(0xFFA26A3E.toInt(), 0xFF83512B.toInt(), 0xFF61391C.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(boatPath(lipRect), paint)
        paint.shader = null

        // 3. Main teak board face clipped to boat silhouette
        val facePath = boatPath(faceRect)
        canvas.save()
        canvas.clipPath(facePath)

        // Base teak colour (#B97A4A)
        paint.color = 0xFFB97A4A.toInt()
        canvas.drawRect(faceRect, paint)

        // Smooth oiled teak wood grain (`cgk_wood`), aligned along the board's long axis
        if (wood != null) {
            paint.alpha = 238
            if (!isPortrait) {
                canvas.drawBitmap(wood, Rect(0, 0, wood.width, wood.height), faceRect, paint)
            } else {
                canvas.save()
                canvas.translate(faceRect.centerX(), faceRect.centerY())
                canvas.rotate(90f)
                val rotatedDst = RectF(
                    -faceRect.height() * 0.5f,
                    -faceRect.width() * 0.5f,
                    faceRect.height() * 0.5f,
                    faceRect.width() * 0.5f
                )
                canvas.drawBitmap(wood, Rect(0, 0, wood.width, wood.height), rotatedDst, paint)
                canvas.restore()
            }
            paint.alpha = 255
        }

        // Warm top-left to bottom-right daylight sheen across the wooden deck
        paint.shader = LinearGradient(
            faceRect.left, faceRect.top, faceRect.right, faceRect.bottom,
            AndroidColor.argb(46, 0xFF, 0xEB, 0xCF),
            AndroidColor.argb(38, 0x5A, 0x32, 0x16),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(faceRect, paint)
        paint.shader = null

        // Subtle carved groove + botanical wave & leaf pattern along the outer edges (plants & geometry only)
        drawCarvedBotanicalBorder(canvas, faceRect, isPortrait, density)

        canvas.restore()

        // 4. Thin light highlight along the top-left wooden bevel
        val bevelStroke = (1.8f * density).coerceAtLeast(1.5f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = bevelStroke
        paint.shader = LinearGradient(
            faceRect.left, faceRect.top, faceRect.right, faceRect.bottom,
            AndroidColor.argb(145, 0xFF, 0xF0, 0xD8),
            AndroidColor.argb(28, 0x6B, 0x3D, 0x1D),
            Shader.TileMode.CLAMP
        )
        val insetRect = RectF(
            faceRect.left + bevelStroke * 0.5f,
            faceRect.top + bevelStroke * 0.5f,
            faceRect.right - bevelStroke * 0.5f,
            faceRect.bottom - bevelStroke * 0.5f
        )
        canvas.drawPath(boatPath(insetRect), paint)
        paint.shader = null

        // 5. Center decorative ridge line between the two rows
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.4f * density
        paint.color = AndroidColor.argb(56, 0x68, 0x3B, 0x1B)
        if (!isPortrait) {
            val p1Store = layout.pit(layout.boardSize.player1StoreIndex)
            val p2Store = layout.pit(layout.boardSize.player2StoreIndex)
            val x1 = p1Store.center.x + p1Store.radiusX + 10f * density
            val x2 = p2Store.center.x - p2Store.radiusX - 10f * density
            if (x2 > x1) {
                canvas.drawLine(x1, faceRect.centerY(), x2, faceRect.centerY(), paint)
            }
        } else {
            val p2Store = layout.pit(layout.boardSize.player2StoreIndex)
            val p1Store = layout.pit(layout.boardSize.player1StoreIndex)
            val y1 = p2Store.center.y + p2Store.radiusY + 10f * density
            val y2 = p1Store.center.y - p1Store.radiusY - 10f * density
            if (y2 > y1) {
                canvas.drawLine(faceRect.centerX(), y1, faceRect.centerX(), y2, paint)
            }
        }

        // 6. Deeply scooped concave holes and oval stores (with real teak wood grain inside!)
        for (pit in layout.pits) {
            drawScoopedPit(canvas, pit, wood, isPortrait, density)
        }
    }

    private fun drawCarvedBotanicalBorder(
        canvas: AndroidCanvas,
        faceRect: RectF,
        isPortrait: Boolean,
        density: Float
    ) {
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * density
            strokeCap = Paint.Cap.ROUND
            color = AndroidColor.argb(72, 0x6B, 0x3E, 0x1E)
        }
        val lightGroovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.9f * density
            strokeCap = Paint.Cap.ROUND
            color = AndroidColor.argb(58, 0xF5, 0xD2, 0xA4)
        }

        val inset = 6.5f * density
        val innerRect = RectF(
            faceRect.left + inset,
            faceRect.top + inset,
            faceRect.right - inset,
            faceRect.bottom - inset
        )
        val innerR = if (!isPortrait) innerRect.height() * 0.48f else innerRect.width() * 0.48f
        canvas.drawRoundRect(innerRect, innerR, innerR, groovePaint)

        // Carved gentle wave & small leaf petals along the two long edges
        val wavePath = Path()
        val amp = 2.4f * density
        if (!isPortrait) {
            val startX = faceRect.left + faceRect.height() * 0.52f
            val endX = faceRect.right - faceRect.height() * 0.52f
            val span = endX - startX
            if (span > 40f * density) {
                val waves = ((span / (28f * density)).roundToInt()).coerceIn(4, 18)
                val step = span / waves
                for (edgeY in floatArrayOf(faceRect.top + 11.5f * density, faceRect.bottom - 11.5f * density)) {
                    wavePath.reset()
                    wavePath.moveTo(startX, edgeY)
                    for (i in 0 until waves) {
                        val x0 = startX + i * step
                        val xm = x0 + step * 0.5f
                        val x1 = x0 + step
                        val dir = if (i % 2 == 0) -1f else 1f
                        wavePath.quadTo(xm, edgeY + dir * amp, x1, edgeY)
                    }
                    canvas.drawPath(wavePath, groovePaint)
                    canvas.save()
                    canvas.translate(0f, 1f * density)
                    canvas.drawPath(wavePath, lightGroovePaint)
                    canvas.restore()
                }
            }
        } else {
            val startY = faceRect.top + faceRect.width() * 0.52f
            val endY = faceRect.bottom - faceRect.width() * 0.52f
            val span = endY - startY
            if (span > 40f * density) {
                val waves = ((span / (28f * density)).roundToInt()).coerceIn(4, 18)
                val step = span / waves
                for (edgeX in floatArrayOf(faceRect.left + 11.5f * density, faceRect.right - 11.5f * density)) {
                    wavePath.reset()
                    wavePath.moveTo(edgeX, startY)
                    for (i in 0 until waves) {
                        val y0 = startY + i * step
                        val ym = y0 + step * 0.5f
                        val y1 = y0 + step
                        val dir = if (i % 2 == 0) -1f else 1f
                        wavePath.quadTo(edgeX + dir * amp, ym, edgeX, y1)
                    }
                    canvas.drawPath(wavePath, groovePaint)
                    canvas.save()
                    canvas.translate(1f * density, 0f)
                    canvas.drawPath(wavePath, lightGroovePaint)
                    canvas.restore()
                }
            }
        }

        // Small botanical diamond-leaf motif at both rounded boat tips
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
            color = AndroidColor.argb(80, 0x6B, 0x3E, 0x1E)
        }
        val leafSize = 5.5f * density
        fun drawLeaf(cx: Float, cy: Float, angleDeg: Float) {
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(angleDeg)
            val lp = Path().apply {
                moveTo(-leafSize, 0f)
                quadTo(0f, -leafSize * 0.62f, leafSize, 0f)
                quadTo(0f, leafSize * 0.62f, -leafSize, 0f)
                close()
            }
            canvas.drawPath(lp, leafPaint)
            canvas.restore()
        }
        if (!isPortrait) {
            drawLeaf(faceRect.left + 12f * density, faceRect.centerY(), 0f)
            drawLeaf(faceRect.right - 12f * density, faceRect.centerY(), 0f)
        } else {
            drawLeaf(faceRect.centerX(), faceRect.top + 12f * density, 90f)
            drawLeaf(faceRect.centerX(), faceRect.bottom - 12f * density, 90f)
        }
    }

    /**
     * Draws a single deeply scooped wooden bowl:
     * darker #7A4A28 at top-left inside edge, smooth concave shading across the bowl,
     * lighter #D9A06B catch-light at bottom-right inside edge so holes read deep and seeds read raised!
     */
    private fun drawScoopedPit(
        canvas: AndroidCanvas,
        pit: CongklakPitGeometry,
        wood: Bitmap?,
        isPortrait: Boolean,
        density: Float
    ) {
        val rx = pit.radiusX
        val ry = pit.radiusY
        val rect = RectF(pit.center.x - rx, pit.center.y - ry, pit.center.x + rx, pit.center.y + ry)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Outer carved bevel ring (subtle shadow on top-left lip, warm highlight on bottom-right lip)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f * density
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            0xFF5D3418.toInt(),
            0xFFE9BA86.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(
            RectF(rect.left - 1.1f * density, rect.top - 1.1f * density, rect.right + 1.1f * density, rect.bottom + 1.1f * density),
            paint
        )
        paint.shader = null

        // Concave bowl interior
        val clipPath = Path().apply { addOval(rect, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        // Subtle solid-teak wood grain inside the carved bowl
        paint.style = Paint.Style.FILL
        paint.color = 0xFF7D4B28.toInt()
        canvas.drawOval(rect, paint)
        if (wood != null) {
            paint.alpha = 115
            if (!isPortrait) {
                canvas.drawBitmap(wood, Rect(0, 0, wood.width, wood.height), rect, paint)
            } else {
                canvas.save()
                canvas.translate(rect.centerX(), rect.centerY())
                canvas.rotate(90f)
                val rot = RectF(-ry, -rx, ry, rx)
                canvas.drawBitmap(wood, Rect(0, 0, wood.width, wood.height), rot, paint)
                canvas.restore()
            }
            paint.alpha = 255
        }

        // Smooth top-left dark (#5A3116) -> rich warm mid-teak -> bottom-right light (#DFA66E)
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(
                AndroidColor.argb(215, 0x4E, 0x2A, 0x12),
                AndroidColor.argb(175, 0x7A, 0x47, 0x24),
                AndroidColor.argb(145, 0xB8, 0x79, 0x48),
                AndroidColor.argb(200, 0xDF, 0xA6, 0x6E)
            ),
            floatArrayOf(0f, 0.34f, 0.70f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(rect, paint)
        paint.shader = null

        // Deeper concave center well shading (creates strong 3D bowl depth)
        val maxR = maxOf(rx, ry)
        paint.shader = RadialGradient(
            pit.center.x + rx * 0.16f,
            pit.center.y + ry * 0.18f,
            maxR * 1.05f,
            intArrayOf(
                AndroidColor.argb(38, 0xFF, 0xDB, 0xAA),
                AndroidColor.argb(12, 0x8C, 0x56, 0x30),
                AndroidColor.argb(115, 0x4E, 0x2B, 0x13)
            ),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(rect, paint)
        paint.shader = null

        // Crescent inner cast shadow along the top-left rim (top-left daylight falls into the pit)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (4.2f * density).coerceIn(3f, 8f)
        paint.color = AndroidColor.argb(115, 0x4A, 0x28, 0x11)
        canvas.drawOval(
            RectF(
                rect.left + 1.5f * density,
                rect.top + 2.0f * density,
                rect.right + 4.0f * density,
                rect.bottom + 4.5f * density
            ),
            paint
        )

        // Soft bottom-right inner catch-light crescent
        paint.strokeWidth = (2.0f * density).coerceIn(1.5f, 4f)
        paint.color = AndroidColor.argb(150, 0xF3, 0xCC, 0x99)
        canvas.drawOval(
            RectF(
                rect.left - 2.5f * density,
                rect.top - 2.5f * density,
                rect.right - 0.8f * density,
                rect.bottom - 0.8f * density
            ),
            paint
        )

        canvas.restore()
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
        private const val MAX_BOARD_BITMAP_EDGE_PX = 1280

        @DrawableRes
        fun seedDrawableRes(seedSet: CongklakSeedSet): Int = when (seedSet) {
            CongklakSeedSet.SAWO -> R.drawable.cgk_seed_sawo
            CongklakSeedSet.KERANG -> R.drawable.cgk_seed_kerang
            CongklakSeedSet.KERIKIL -> R.drawable.cgk_seed_kerikil
            CongklakSeedSet.SAGA -> R.drawable.cgk_seed_saga
            CongklakSeedSet.KACA -> R.drawable.cgk_seed_kaca
            CongklakSeedSet.EMAS -> R.drawable.cgk_seed_emas
        }
    }
}
