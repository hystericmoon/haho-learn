package com.example.games.damdaman

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Node screen layout computed from board size, orientation, and canvas bounds. */
internal class DamdamanBoardGeometry(
    val boardSize: DamdamanBoardSize,
    val isLandscape: Boolean,
    val canvasWidth: Float,
    val canvasHeight: Float
) {
    val graph: DamdamanGraph = DamdamanEngine.graphFor(boardSize)

    // Canonical extent after optional 90-degree CW rotation in landscape:
    // Portrait: x = col (0..4), y = row (-2..6 or 0..4). P1 at bottom, P2 at top.
    // Landscape: x = maxRow - row (so P1 moves left -> right!), y = col (0..4).
    private val logicalSpanX: Float = if (isLandscape) {
        (graph.maxRow - graph.minRow).toFloat()
    } else {
        (graph.maxCol - graph.minCol).toFloat()
    }
    private val logicalSpanY: Float = if (isLandscape) {
        (graph.maxCol - graph.minCol).toFloat()
    } else {
        (graph.maxRow - graph.minRow).toFloat()
    }

    val cellSpacing: Float
    val boardRect: RectF
    val nodeRadius: Float
    val pieceRadius: Float
    private val nodeCenters: Array<Offset>

    init {
        val outerPad = min(canvasWidth, canvasHeight) * 0.045f
        val availW = (canvasWidth - outerPad * 2f).coerceAtLeast(80f)
        val availH = (canvasHeight - outerPad * 2f).coerceAtLeast(80f)
        val innerPadFactor = 0.68f
        val rawSpacingX = availW / (logicalSpanX + innerPadFactor * 2f)
        val rawSpacingY = availH / (logicalSpanY + innerPadFactor * 2f)
        cellSpacing = min(rawSpacingX, rawSpacingY).coerceAtLeast(24f)

        val boardW = (logicalSpanX + innerPadFactor * 2f) * cellSpacing
        val boardH = (logicalSpanY + innerPadFactor * 2f) * cellSpacing
        val left = (canvasWidth - boardW) / 2f
        val top = (canvasHeight - boardH) / 2f
        boardRect = RectF(left, top, left + boardW, top + boardH)

        nodeRadius = (cellSpacing * 0.14f).coerceIn(4f, 12f)
        pieceRadius = (cellSpacing * 0.40f).coerceIn(14f, 42f)

        nodeCenters = Array(graph.nodes.size) { id ->
            val n = graph.nodes[id]
            val lx = if (isLandscape) (graph.maxRow - n.row).toFloat() else (n.col - graph.minCol).toFloat()
            val ly = if (isLandscape) (n.col - graph.minCol).toFloat() else (n.row - graph.minRow).toFloat()
            Offset(
                x = left + (innerPadFactor + lx) * cellSpacing,
                y = top + (innerPadFactor + ly) * cellSpacing
            )
        }
    }

    fun centerOf(nodeId: Int): Offset = nodeCenters[nodeId]

    /** Finds the closest node within [maxRadius], or -1 if touch fell outside nodes. */
    fun hitTestNode(point: Offset, maxRadius: Float = cellSpacing * 0.48f): Int {
        var best = -1
        var bestDistSq = maxRadius * maxRadius
        for (i in nodeCenters.indices) {
            val c = nodeCenters[i]
            val dx = point.x - c.x
            val dy = point.y - c.y
            val d2 = dx * dx + dy * dy
            if (d2 <= bestDistSq) {
                bestDistSq = d2
                best = i
            }
        }
        return best
    }
}

/**
 * Offscreen bitmap cache tuned for 1–2 GB RAM Android 7 tablets:
 * - sampled WebP decode off UI hot path
 * - wood board & carved grooves baked once per (size, orientation, canvas dims <= 1280px)
 * - piece sprites decoded once per selected [DamdamanPieceSet]
 */
internal class DamdamanArtCache(private val resources: Resources) {

    private var cachedBgLand: ImageBitmap? = null
    private var cachedBgPort: ImageBitmap? = null
    private var cachedWoodTile: Bitmap? = null

    private var bakedBoardKey: String = ""
    private var bakedBoard: ImageBitmap? = null

    private val pieceCache = mutableMapOf<Int, ImageBitmap>()

    fun background(isLandscape: Boolean): ImageBitmap? {
        if (isLandscape) {
            if (cachedBgLand == null) {
                cachedBgLand = decodeSampled(R.drawable.dmd_bg_land, 1280, 800)?.asImageBitmap()
            }
            return cachedBgLand
        } else {
            if (cachedBgPort == null) {
                cachedBgPort = decodeSampled(R.drawable.dmd_bg_port, 800, 1280)?.asImageBitmap()
            }
            return cachedBgPort
        }
    }

    private fun woodTile(): Bitmap? {
        if (cachedWoodTile == null) {
            cachedWoodTile = decodeSampled(R.drawable.dmd_wood, 1024, 512)
        }
        return cachedWoodTile
    }

    fun pieceBitmapFor(set: DamdamanPieceSet, player: DamdamanPlayer): ImageBitmap? {
        val resId = pieceResId(set, player)
        return pieceCache.getOrPut(resId) {
            decodeSampled(resId, 192, 192)?.asImageBitmap() ?: return null
        }
    }

    fun bakedBoardBitmap(geom: DamdamanBoardGeometry): ImageBitmap {
        val maxDim = 1280f
        val scale = min(1f, maxDim / max(geom.canvasWidth, geom.canvasHeight).coerceAtLeast(1f))
        val bw = (geom.canvasWidth * scale).roundToInt().coerceAtLeast(64)
        val bh = (geom.canvasHeight * scale).roundToInt().coerceAtLeast(64)
        val key = "${geom.boardSize.id}|${geom.isLandscape}|$bw|$bh"
        val existing = bakedBoard
        if (existing != null && key == bakedBoardKey) return existing

        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(scale, scale)

        val rect = geom.boardRect
        val corner = (geom.cellSpacing * 0.34f).coerceIn(14f, 34f)
        val lipDepth = (geom.cellSpacing * 0.14f).coerceIn(6f, 14f)

        // Contact shadow under wooden board
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x3A2D2A4A
        }
        canvas.drawRoundRect(
            RectF(rect.left + 2f, rect.top + lipDepth + 5f, rect.right + 2f, rect.bottom + lipDepth + 5f),
            corner, corner, shadowPaint
        )

        // Lower teak lip (3D thickness)
        val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7D4C29.toInt()
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + lipDepth, rect.right, rect.bottom + lipDepth),
            corner, corner, lipPaint
        )

        // Main teak board face clipped to rounded rect
        val facePath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(facePath)

        val wood = woodTile()
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (wood != null) {
            // Draw teak grain stretched seamlessly to boardRect (matches ~2:1 aspect, zero tile seam).
            canvas.drawBitmap(wood, null, rect, facePaint)
            // Warm slight tint to unify contrast with cream UI and dark grooves.
            canvas.drawColor(0x22D49B63)
        } else {
            facePaint.shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                0xFFC98B56.toInt(), 0xFFA66B3B.toInt(), Shader.TileMode.CLAMP
            )
            canvas.drawRect(rect, facePaint)
        }

        // Subtle wing highlight tint inside gunungan triangles (pure geometric craft!)
        if (geom.boardSize == DamdamanBoardSize.KLASIK) {
            drawWingTint(canvas, geom)
        }

        // Soft top-left highlight & bottom-right edge vignette for carved feel
        val edgeBevel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (geom.cellSpacing * 0.08f).coerceIn(3f, 8f)
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                0x55FFF0D8, 0x33472914, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, corner, corner, edgeBevel)

        // Carved straight, diagonal, and wing groove lines
        val grooveOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55FFF0D5
            strokeWidth = (geom.cellSpacing * 0.095f).coerceIn(4f, 9f)
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val grooveInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE63D2210.toInt()
            strokeWidth = (geom.cellSpacing * 0.068f).coerceIn(3f, 7f)
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        for (edge in geom.graph.edges) {
            val a = geom.centerOf(edge.a)
            val b = geom.centerOf(edge.b)
            canvas.drawLine(a.x, a.y + 1.5f, b.x, b.y + 1.5f, grooveOuter)
        }
        for (edge in geom.graph.edges) {
            val a = geom.centerOf(edge.a)
            val b = geom.centerOf(edge.b)
            canvas.drawLine(a.x, a.y, b.x, b.y, grooveInner)
        }

        // Carved intersection dimples
        val dimpleRim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFF0D8 }
        val dimpleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xD8573218.toInt() }
        val dimpleCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3A1F0D.toInt() }
        val r = geom.nodeRadius
        for (node in geom.graph.nodes) {
            val c = geom.centerOf(node.id)
            canvas.drawCircle(c.x, c.y + 1.2f, r * 1.15f, dimpleRim)
            canvas.drawCircle(c.x, c.y, r, dimpleFill)
            canvas.drawCircle(c.x, c.y, r * 0.45f, dimpleCenter)
        }

        canvas.restore()

        val result = bmp.asImageBitmap()
        bakedBoard = result
        bakedBoardKey = key
        return result
    }

    private fun drawWingTint(canvas: Canvas, geom: DamdamanBoardGeometry) {
        val nodes = geom.graph.nodes
        fun nodePos(row: Int, col: Int): Offset =
            geom.centerOf(nodes.first { it.row == row && it.col == col }.id)

        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x223E2412
            style = Paint.Style.FILL
        }
        val topWing = Path().apply {
            val a = nodePos(-2, 0)
            val b = nodePos(-2, 4)
            val c = nodePos(0, 2)
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(c.x, c.y)
            close()
        }
        val bottomWing = Path().apply {
            val a = nodePos(6, 0)
            val b = nodePos(6, 4)
            val c = nodePos(4, 2)
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(c.x, c.y)
            close()
        }
        canvas.drawPath(topWing, tintPaint)
        canvas.drawPath(bottomWing, tintPaint)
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
        cachedWoodTile = null
        bakedBoard = null
        bakedBoardKey = ""
        pieceCache.clear()
    }

    companion object {
        fun pieceResId(set: DamdamanPieceSet, player: DamdamanPlayer): Int = when (set) {
            DamdamanPieceSet.BATU_GENTENG ->
                if (player == DamdamanPlayer.PEMAIN_1) R.drawable.dmd_piece_batu else R.drawable.dmd_piece_genteng
            DamdamanPieceSet.JATI_KREM ->
                if (player == DamdamanPlayer.PEMAIN_1) R.drawable.dmd_piece_kayu else R.drawable.dmd_piece_krem
            DamdamanPieceSet.SAGA_DAUN ->
                if (player == DamdamanPlayer.PEMAIN_1) R.drawable.dmd_piece_saga else R.drawable.dmd_piece_daun
            DamdamanPieceSet.KERANG_BIRU ->
                if (player == DamdamanPlayer.PEMAIN_1) R.drawable.dmd_piece_kerang else R.drawable.dmd_piece_biru
            DamdamanPieceSet.KACA_KUNING ->
                if (player == DamdamanPlayer.PEMAIN_1) R.drawable.dmd_piece_kaca else R.drawable.dmd_piece_kuning
            DamdamanPieceSet.EMAS_UNGU ->
                if (player == DamdamanPlayer.PEMAIN_1) R.drawable.dmd_piece_emas else R.drawable.dmd_piece_ungu
        }
    }
}
