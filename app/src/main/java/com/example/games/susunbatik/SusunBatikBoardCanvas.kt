package com.example.games.susunbatik

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Geometry of the square batik board in root pixel coordinates (updated on layout). */
internal data class BoardMetrics(
    val boardSize: Int = SusunBatikEngine.BOARD_SIZE_PHONE,
    val rootTopLeft: Offset = Offset.Zero,
    val totalPx: Int = 0,
    val framePadPx: Int = 0,
    val cellPx: Int = 0,
    val cellGapPx: Int = 0,
    val gridOriginOffsetPx: Float = 0f
) {
    val cellStepPx: Float get() = (cellPx + cellGapPx).toFloat()

    fun cellTopLeftLocal(row: Int, col: Int): Offset = Offset(
        x = gridOriginOffsetPx + col * cellStepPx,
        y = gridOriginOffsetPx + row * cellStepPx
    )

    fun cellCenterInRoot(row: Int, col: Int): Offset {
        val local = cellTopLeftLocal(row, col)
        return Offset(
            x = rootTopLeft.x + local.x + cellPx * 0.5f,
            y = rootTopLeft.y + local.y + cellPx * 0.5f
        )
    }

    fun localPointToCell(local: Offset): GridCell? {
        if (cellPx <= 0) return null
        val c = floor((local.x - gridOriginOffsetPx) / cellStepPx).toInt()
        val r = floor((local.y - gridOriginOffsetPx) / cellStepPx).toInt()
        if (r !in 0 until boardSize || c !in 0 until boardSize) return null
        return GridCell(r, c)
    }
}

/** Start time of an animation that has not had its first frame yet. */
internal const val UNSTARTED = Long.MIN_VALUE

/** Pre-allocated confetti particle for multi-line clear bursts (zero per-frame allocation). */
internal class ConfettiParticle {
    var active: Boolean = false
    var startX: Float = 0f
    var startY: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var rotationDeg: Float = 0f
    var vRot: Float = 0f
    var sizePx: Float = 10f
    var color: Color = SusunBatikPalette.GoldGlow
    var startNanos: Long = UNSTARTED
    var durationNanos: Long = 650_000_000L
}

/** Flying tile state from cleared row/column into the cloth strip. */
internal class FlyingTileAnim(
    val motif: BatikMotif,
    val startRoot: Offset,
    val endRoot: Offset,
    val controlRoot: Offset,
    val delayNanos: Long,
    val durationNanos: Long
) {
    var startNanos: Long = UNSTARTED
}

/** Brief squash animation when a block lands into the wells. */
internal class LandingSquashAnim(
    val row: Int,
    val col: Int,
    val durationNanos: Long = 200_000_000L
) {
    var startNanos: Long = UNSTARTED
}

/**
 * Zero-recomposition animation & drag state holder.
 * Plain fields are read inside Canvas draw blocks, which subscribe to one of the three ticks
 * ([overlayTick], [boardTick], [trayTick]) so each canvas redraws only when what it shows changes.
 * All animation times are frame times, stamped by the first [stepAnimations] that sees them.
 */
internal class SusunBatikMotionController {
    var overlayTick by mutableLongStateOf(0L)
        private set
    var boardTick by mutableLongStateOf(0L)
        private set
    var trayTick by mutableLongStateOf(0L)
        private set

    /** Bumped when the frame loop must (re)check for work. */
    var wakeCount by mutableLongStateOf(0L)
        private set

    var rootTopLeftInWindow: Offset = Offset.Zero
    var boardMetrics: BoardMetrics = BoardMetrics()
    var clothStripRectRoot: Rect = Rect.Zero
    val traySlotRectsRoot: Array<Rect> = Array(SusunBatikEngine.TRAY_SIZE) { Rect.Zero }
    var trayCellPx: Int = 36
    var reducedMotion: Boolean = false

    /** True while input must be ignored (the last line is still flying into the cloth). */
    var inputLocked: Boolean = false

    // Active drag state (read only inside Canvas draw lambdas). One drag at a time,
    // owned by the tray slot [draggingTrayIndex].
    var draggingTrayIndex: Int = -1
        private set
    var draggingBlock: BatikTrayBlock? = null
        private set
    var dragCurrentRoot: Offset = Offset.Zero
        private set
    var dragStartNanos: Long = UNSTARTED
        private set
    var dragIsTouch: Boolean = true
        private set
    var dragSnapAnchor: GridCell? = null
        private set
    var previewRows: Set<Int> = emptySet()
        private set
    var previewCols: Set<Int> = emptySet()
        private set

    // Glide-back animation when dropped on invalid area (180ms)
    var returningTrayIndex: Int = -1
        private set
    var returningBlock: BatikTrayBlock? = null
        private set
    var returnFromRoot: Offset = Offset.Zero
        private set
    var returnToRoot: Offset = Offset.Zero
        private set
    var returnStartNanos: Long = UNSTARTED
        private set

    // Keyboard & tap selection highlight
    var selectedTrayIndex: Int = -1
    var keyboardCursor: GridCell? = null

    // Non-blocking flying tiles + landing squash + reusable 24-piece confetti pool
    val flyingTiles: ArrayList<FlyingTileAnim> = ArrayList(20)
    val landingSquashes: ArrayList<LandingSquashAnim> = ArrayList(8)
    val confettiPool: Array<ConfettiParticle> = Array(MAX_CONFETTI) { ConfettiParticle() }

    // First-play fingertip hint (repeats only after 6 idle seconds, stops on first interaction)
    var hintActive: Boolean = false
        private set
    var hintTrayIndex: Int = -1
        private set
    var hintTargetCell: GridCell? = null
        private set
    var hintCycleStartNanos: Long = UNSTARTED
        private set
    /** The hint is in its idle gap: nothing moves, so the frame loop sleeps. */
    var isHintResting: Boolean = false
        private set

    var lastFrameNanos: Long = 0L

    val isDragging: Boolean
        get() = draggingTrayIndex >= 0

    val hiddenTrayIndex: Int
        get() = when {
            draggingTrayIndex >= 0 -> draggingTrayIndex
            returningTrayIndex >= 0 -> returningTrayIndex
            else -> -1
        }

    /** Time since [startNanos] on the frame clock; 0 before the first frame. */
    fun elapsedSince(startNanos: Long): Long =
        if (startNanos == UNSTARTED) 0L else (lastFrameNanos - startNanos).coerceAtLeast(0L)

    fun requestDraw() {
        overlayTick++
    }

    fun invalidateBoard() {
        boardTick++
    }

    fun invalidateTray() {
        trayTick++
    }

    private fun wakeFrameLoop() {
        wakeCount++
        requestDraw()
    }

    fun hasRunningFrameLoop(): Boolean {
        // A held block only needs frames while it grows from tray size to board size.
        if (draggingBlock != null && !reducedMotion &&
            (dragStartNanos == UNSTARTED || lastFrameNanos - dragStartNanos < PICK_GROW_NANOS)
        ) {
            return true
        }
        if (returningBlock != null) return true
        if (flyingTiles.isNotEmpty() || landingSquashes.isNotEmpty()) return true
        if (hintActive && !isHintResting) return true
        for (p in confettiPool) {
            if (p.active) return true
        }
        return false
    }

    /** Starts a drag owned by [trayIndex]. Refused while another drag is active. */
    fun startDrag(
        trayIndex: Int,
        block: BatikTrayBlock,
        fingerRoot: Offset,
        isTouch: Boolean
    ): Boolean {
        if (isDragging || inputLocked) return false
        stopHint()
        returningTrayIndex = -1
        returningBlock = null
        draggingTrayIndex = trayIndex
        draggingBlock = block
        dragCurrentRoot = fingerRoot
        dragStartNanos = UNSTARTED
        dragIsTouch = isTouch
        dragSnapAnchor = null
        previewRows = emptySet()
        previewCols = emptySet()
        invalidateBoard()
        invalidateTray()
        wakeFrameLoop()
        return true
    }

    fun updateDrag(
        trayIndex: Int,
        fingerRoot: Offset,
        roundState: SusunBatikRoundState,
        density: Float
    ) {
        if (trayIndex != draggingTrayIndex) return
        val block = draggingBlock ?: return
        dragCurrentRoot = fingerRoot
        val liftPx = if (dragIsTouch) TOUCH_LIFT_DP * density else 0f
        val blockCenterRoot = Offset(fingerRoot.x, fingerRoot.y - liftPx)

        val m = boardMetrics
        if (m.cellPx > 0) {
            val blockW = block.shape.widthCells * m.cellStepPx - m.cellGapPx
            val blockH = block.shape.heightCells * m.cellStepPx - m.cellGapPx
            val topLeftLocalX = (blockCenterRoot.x - blockW * 0.5f) - m.rootTopLeft.x - m.gridOriginOffsetPx
            val topLeftLocalY = (blockCenterRoot.y - blockH * 0.5f) - m.rootTopLeft.y - m.gridOriginOffsetPx
            val floatCol = topLeftLocalX / m.cellStepPx
            val floatRow = topLeftLocalY / m.cellStepPx

            val snap = SusunBatikEngine.findNearestSnap(
                state = roundState,
                shape = block.shape,
                floatRow = floatRow,
                floatCol = floatCol,
                maxCellDistance = SNAP_CELL_RADIUS
            )
            if (snap != dragSnapAnchor) {
                dragSnapAnchor = snap
                if (snap != null) {
                    val (rows, cols) = SusunBatikEngine.previewCompletedLines(
                        roundState,
                        block.shape,
                        snap.row,
                        snap.col
                    )
                    previewRows = rows
                    previewCols = cols
                } else {
                    previewRows = emptySet()
                    previewCols = emptySet()
                }
                invalidateBoard()
            }
        }
        requestDraw()
    }

    /**
     * Ends the drag owned by [trayIndex] on release. Returns the snap cell, or null when the
     * block does not fit (it then glides back). Ignored for a tray slot that owns no drag.
     */
    fun finishDrag(trayIndex: Int, density: Float): GridCell? {
        if (trayIndex != draggingTrayIndex) return null
        val block = draggingBlock
        val snap = dragSnapAnchor
        if (snap == null && block != null && !reducedMotion) {
            val liftPx = if (dragIsTouch) TOUCH_LIFT_DP * density else 0f
            returningTrayIndex = trayIndex
            returningBlock = block
            returnFromRoot = Offset(dragCurrentRoot.x, dragCurrentRoot.y - liftPx)
            returnToRoot = traySlotRectsRoot[trayIndex].center
            returnStartNanos = UNSTARTED
            wakeFrameLoop()
        }
        clearActiveDrag()
        return snap
    }

    /** Drops an unfinished drag without placing anything. */
    fun cancelDrag(trayIndex: Int) {
        if (trayIndex == draggingTrayIndex) clearActiveDrag()
    }

    private fun clearActiveDrag() {
        draggingTrayIndex = -1
        draggingBlock = null
        dragSnapAnchor = null
        previewRows = emptySet()
        previewCols = emptySet()
        invalidateBoard()
        invalidateTray()
        requestDraw()
    }

    /**
     * Forgets every drag and animation, e.g. when the play screen goes away. Writes no state
     * when nothing is active (the canvases that would read it are going away too).
     */
    fun resetTransient() {
        if (isDragging) clearActiveDrag()
        returningTrayIndex = -1
        returningBlock = null
        flyingTiles.clear()
        landingSquashes.clear()
        for (p in confettiPool) p.active = false
        stopHint()
    }

    fun updateSelectionPreview(
        roundState: SusunBatikRoundState,
        selectedIdx: Int,
        cursor: GridCell?
    ) {
        selectedTrayIndex = selectedIdx
        keyboardCursor = cursor
        val block = if (selectedIdx in roundState.tray.indices) roundState.tray[selectedIdx] else null
        if (block != null && cursor != null && SusunBatikEngine.canPlace(roundState, block.shape, cursor.row, cursor.col)) {
            val (r, c) = SusunBatikEngine.previewCompletedLines(roundState, block.shape, cursor.row, cursor.col)
            previewRows = r
            previewCols = c
        } else {
            previewRows = emptySet()
            previewCols = emptySet()
        }
        invalidateBoard()
        requestDraw()
    }

    fun triggerLandingSquash(placedCells: List<GridCell>) {
        if (reducedMotion) return
        for (cell in placedCells) {
            landingSquashes.add(LandingSquashAnim(cell.row, cell.col))
        }
        invalidateBoard()
        wakeFrameLoop()
    }

    fun triggerLineClearEffects(
        clearedTiles: List<ClearedTile>,
        linesClearedNow: Int,
        totalLinesAfter: Int,
        density: Float
    ) {
        if (reducedMotion || clearedTiles.isEmpty()) return
        val m = boardMetrics
        val strip = clothStripRectRoot
        val targetFrac = ((totalLinesAfter - 0.5f) / SusunBatikEngine.LINES_TO_FINISH.toFloat()).coerceIn(0.05f, 0.95f)
        val stripTarget = if (!strip.isEmpty) {
            Offset(strip.left + strip.width * targetFrac, strip.center.y)
        } else {
            Offset(m.rootTopLeft.x + m.totalPx * 0.5f, m.rootTopLeft.y - 40f * density)
        }

        // Staggered tile arc flight: 25ms apart, total finished under 700ms
        val staggerMs = 25L
        val maxDelay = 240L
        clearedTiles.forEachIndexed { idx, tile ->
            val delayMs = (idx * staggerMs).coerceAtMost(maxDelay)
            val start = m.cellCenterInRoot(tile.row, tile.col)
            val mid = Offset(
                x = (start.x + stripTarget.x) * 0.5f + ((idx % 3) - 1) * 28f * density,
                y = minOf(start.y, stripTarget.y) - 68f * density
            )
            flyingTiles.add(
                FlyingTileAnim(
                    motif = tile.motif,
                    startRoot = start,
                    endRoot = stripTarget,
                    controlRoot = mid,
                    delayNanos = delayMs * 1_000_000L,
                    durationNanos = 420_000_000L
                )
            )
        }

        // Reusable 24-piece paper confetti burst for 2+ simultaneous lines
        if (linesClearedNow >= 2) {
            val origin = Offset(m.rootTopLeft.x + m.totalPx * 0.5f, m.rootTopLeft.y + m.totalPx * 0.45f)
            val palette = CONFETTI_COLORS
            for (i in 0 until MAX_CONFETTI) {
                val p = confettiPool[i]
                val angle = (i.toFloat() / MAX_CONFETTI) * (2f * PI.toFloat()) + (i % 3) * 0.14f
                val speed = (180f + (i * 37 % 170)) * density
                p.active = true
                p.startX = origin.x + ((i % 5) - 2) * 16f * density
                p.startY = origin.y + ((i % 3) - 1) * 12f * density
                p.vx = cos(angle) * speed
                p.vy = sin(angle) * speed - 140f * density
                p.rotationDeg = (i * 29f) % 360f
                p.vRot = if (i % 2 == 0) 260f else -240f
                p.sizePx = (7f + (i % 4) * 2f) * density
                p.color = palette[i % palette.size]
                p.startNanos = UNSTARTED
                p.durationNanos = (560_000_000L + (i % 4) * 35_000_000L)
            }
        }
        wakeFrameLoop()
    }

    fun startHint(trayIndex: Int, targetCell: GridCell) {
        hintActive = true
        hintTrayIndex = trayIndex
        hintTargetCell = targetCell
        restartHintCycle()
    }

    fun restartHintCycle() {
        hintCycleStartNanos = UNSTARTED
        isHintResting = false
        wakeFrameLoop()
    }

    fun stopHint() {
        if (hintActive) {
            hintActive = false
            isHintResting = false
            hintTrayIndex = -1
            hintTargetCell = null
            // Wake the loop so a sleeping idle gap is cancelled.
            wakeFrameLoop()
        }
    }

    fun stepAnimations(nowNanos: Long) {
        lastFrameNanos = nowNanos
        if (draggingBlock != null && dragStartNanos == UNSTARTED) dragStartNanos = nowNanos
        // Finish glide-back after 180ms
        if (returningBlock != null) {
            if (returnStartNanos == UNSTARTED) returnStartNanos = nowNanos
            if (nowNanos - returnStartNanos >= RETURN_GLIDE_NANOS) {
                returningBlock = null
                returningTrayIndex = -1
                invalidateTray()
            }
        }
        // Prune finished squashes
        if (landingSquashes.isNotEmpty()) {
            var i = landingSquashes.size - 1
            while (i >= 0) {
                val s = landingSquashes[i]
                if (s.startNanos == UNSTARTED) s.startNanos = nowNanos
                if (nowNanos - s.startNanos >= s.durationNanos) {
                    landingSquashes.removeAt(i)
                }
                i--
            }
            invalidateBoard()
        }
        // Prune finished flying tiles
        var j = flyingTiles.size - 1
        while (j >= 0) {
            val f = flyingTiles[j]
            if (f.startNanos == UNSTARTED) f.startNanos = nowNanos + f.delayNanos
            if (nowNanos >= f.startNanos + f.durationNanos) {
                flyingTiles.removeAt(j)
            }
            j--
        }
        // Prune finished confetti
        for (p in confettiPool) {
            if (!p.active) continue
            if (p.startNanos == UNSTARTED) p.startNanos = nowNanos
            if (nowNanos - p.startNanos >= p.durationNanos) {
                p.active = false
            }
        }
        if (hintActive && !isHintResting) {
            if (hintCycleStartNanos == UNSTARTED) hintCycleStartNanos = nowNanos
            if (nowNanos - hintCycleStartNanos >= HINT_DRAG_NANOS + HINT_HOLD_NANOS) {
                isHintResting = true
            }
        }
        requestDraw()
    }

    companion object {
        const val TOUCH_LIFT_DP = 72f
        const val SNAP_CELL_RADIUS = 0.6f
        const val PICK_GROW_NANOS = 120_000_000L
        const val RETURN_GLIDE_NANOS = 180_000_000L
        const val MAX_CONFETTI = 24
        const val HINT_DRAG_NANOS = 1_350_000_000L
        const val HINT_HOLD_NANOS = 650_000_000L
        const val HINT_IDLE_GAP_NANOS = 6_000_000_000L

        private val CONFETTI_COLORS = arrayOf(
            Color(0xFFFFC845),
            Color(0xFFA83A32),
            Color(0xFF2B4A7F),
            Color(0xFF2C6B57),
            Color(0xFFB9770E),
            Color(0xFFFFE9B8)
        )
    }
}

/**
 * Single-Canvas batik board: draws the cached carved teak frame + pressed wells,
 * all settled clay tiles, landing squash, drag/selection preview glow, and keyboard focus ring.
 */
@Composable
internal fun BatikBoardCanvas(
    roundState: SusunBatikRoundState,
    artCache: SusunBatikArtCache,
    controller: SusunBatikMotionController,
    boardSizeDp: Dp,
    framePadDp: Dp,
    reducedMotion: Boolean,
    onCellTap: (GridCell) -> Unit,
    onKeyboardMove: (dRow: Int, dCol: Int) -> Unit,
    onKeyboardPlace: () -> Unit,
    modifier: Modifier = Modifier,
    touchExploration: Boolean = false
) {
    val density = LocalDensity.current.density
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val currentOnCellTap by rememberUpdatedState(onCellTap)
    val totalPx = (boardSizeDp.value * density).roundToInt().coerceAtLeast(64)
    val framePadPx = (framePadDp.value * density).roundToInt().coerceAtLeast(4)
    val cellGapPx = (2f * density).roundToInt().coerceAtLeast(1)
    val n = roundState.boardSize
    val usableGridPx = (totalPx - framePadPx * 2 - cellGapPx * (n - 1)).coerceAtLeast(n * 8)
    val cellPx = usableGridPx / n
    val gridSpan = n * cellPx + (n - 1) * cellGapPx
    val gridOrigin = (totalPx - gridSpan) / 2f
    val boardLipExtraDp = 11.dp

    val occupiedCount = roundState.cells.count { it != null }
    val boardDescription = "Papan Susun Batik ${n} kali ${n}, $occupiedCount kotak terisi. " +
        "${roundState.linesCleared} dari ${SusunBatikEngine.LINES_TO_FINISH} baris selesai."

    Box(
        modifier = modifier
            .size(width = boardSizeDp, height = boardSizeDp + boardLipExtraDp)
            .testTag("susun_batik_board")
            .onGloballyPositioned { coords ->
                val rootPos = coords.positionInRoot()
                controller.boardMetrics = BoardMetrics(
                    boardSize = n,
                    rootTopLeft = rootPos,
                    totalPx = totalPx,
                    framePadPx = framePadPx,
                    cellPx = cellPx,
                    cellGapPx = cellGapPx,
                    gridOriginOffsetPx = gridOrigin
                )
            }
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> { onKeyboardMove(-1, 0); true }
                    Key.DirectionDown -> { onKeyboardMove(1, 0); true }
                    Key.DirectionLeft -> { onKeyboardMove(0, -1); true }
                    Key.DirectionRight -> { onKeyboardMove(0, 1); true }
                    Key.Enter, Key.Spacebar -> { onKeyboardPlace(); true }
                    else -> false
                }
            }
            .pointerInput(roundState.boardSize, totalPx, cellPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // A second finger during a drag must not place anything.
                    if (controller.isDragging) return@awaitEachGesture
                    val startPos = down.position
                    var movedFar = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (hypot(change.position.x - startPos.x, change.position.y - startPos.y) > touchSlop) {
                            movedFar = true
                        }
                        if (!change.pressed) {
                            // A consumed release is a cancelled gesture, not a tap.
                            if (!movedFar && !change.isConsumed) {
                                controller.boardMetrics.localPointToCell(change.position)?.let(currentOnCellTap)
                            }
                            break
                        }
                    }
                }
            }
            .semantics {
                contentDescription = boardDescription
                // With TalkBack exploring, each cell below has its own action.
                if (!touchExploration) {
                    onClick(label = "Pilih kotak di papan") {
                        onKeyboardPlace()
                        true
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            // Subscribe ONLY draw phase to motion updates (0 composable recompositions!)
            @Suppress("UNUSED_VARIABLE")
            val tick = controller.boardTick

            // 1. Pre-baked carved teak frame + pressed empty wells
            val boardBase = artCache.getBakedBoardBase(
                boardSize = n,
                totalPx = totalPx,
                framePadPx = framePadPx,
                cellPx = cellPx,
                cellGapPx = cellGapPx,
                density = density
            )
            if (boardBase != null) {
                drawImage(boardBase, topLeft = Offset.Zero)
            }

            // 2. Soft gold highlight along rows/columns that will complete on drop
            val glowRows = controller.previewRows
            val glowCols = controller.previewCols
            val step = (cellPx + cellGapPx).toFloat()
            val wellCorner = CornerRadius(cellPx * 0.20f, cellPx * 0.20f)

            if (glowRows.isNotEmpty() || glowCols.isNotEmpty()) {
                for (r in glowRows) {
                    val top = gridOrigin + r * step - cellGapPx * 0.5f
                    drawRoundRect(
                        color = SusunBatikPalette.GoldGlow.copy(alpha = 0.32f),
                        topLeft = Offset(gridOrigin - cellGapPx * 0.5f, top),
                        size = Size(gridSpan + cellGapPx.toFloat(), cellPx + cellGapPx.toFloat()),
                        cornerRadius = wellCorner
                    )
                }
                for (c in glowCols) {
                    val left = gridOrigin + c * step - cellGapPx * 0.5f
                    drawRoundRect(
                        color = SusunBatikPalette.GoldGlow.copy(alpha = 0.32f),
                        topLeft = Offset(left, gridOrigin - cellGapPx * 0.5f),
                        size = Size(cellPx + cellGapPx.toFloat(), gridSpan + cellGapPx.toFloat()),
                        cornerRadius = wellCorner
                    )
                }
            }

            // 3. Soft landing-cell glow while dragging (or hovering with keyboard cursor)
            val snapBlock = controller.draggingBlock
                ?: controller.selectedTrayIndex.takeIf { it in roundState.tray.indices }?.let { roundState.tray[it] }
            val snapAnchor = if (controller.isDragging) {
                controller.dragSnapAnchor
            } else {
                controller.keyboardCursor?.takeIf { cursor ->
                    snapBlock != null && SusunBatikEngine.canPlace(roundState, snapBlock.shape, cursor.row, cursor.col)
                }
            }
            if (snapBlock != null && snapAnchor != null) {
                for (offset in snapBlock.shape.offsets) {
                    val r = snapAnchor.row + offset.row
                    val c = snapAnchor.col + offset.col
                    val left = gridOrigin + c * step
                    val top = gridOrigin + r * step
                    drawRoundRect(
                        color = SusunBatikPalette.GoldGlow.copy(alpha = 0.42f),
                        topLeft = Offset(left, top),
                        size = Size(cellPx.toFloat(), cellPx.toFloat()),
                        cornerRadius = wellCorner
                    )
                    drawRoundRect(
                        color = SusunBatikPalette.GoldStroke,
                        topLeft = Offset(left + 1.5f, top + 1.5f),
                        size = Size(cellPx - 3f, cellPx - 3f),
                        cornerRadius = wellCorner,
                        style = Stroke(width = 2.2f * density)
                    )
                }
            }

            // 4. Settled clay tiles using pre-baked ImageBitmaps + subtle landing squash
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val motif = roundState.cells[r * n + c] ?: continue
                    val tileBmp = artCache.getBakedBoardTile(motif, cellPx, density) ?: continue
                    val left = gridOrigin + c * step
                    val top = gridOrigin + r * step

                    var scaleY = 1f
                    if (!reducedMotion && controller.landingSquashes.isNotEmpty()) {
                        for (idx in 0 until controller.landingSquashes.size) {
                            val sq = controller.landingSquashes[idx]
                            if (sq.row == r && sq.col == c) {
                                val t = (controller.elapsedSince(sq.startNanos).toFloat() / sq.durationNanos).coerceIn(0f, 1f)
                                // Brief dip to 0.92 then gentle spring back to 1.0
                                scaleY = 1f - 0.08f * sin(t * PI.toFloat()) * (1f - t * 0.35f)
                                break
                            }
                        }
                    }

                    if (scaleY < 0.999f) {
                        withTransform({
                            scale(
                                scaleX = 1f + (1f - scaleY) * 0.4f,
                                scaleY = scaleY,
                                pivot = Offset(left + cellPx * 0.5f, top + cellPx.toFloat())
                            )
                        }) {
                            drawImage(tileBmp, topLeft = Offset(left, top))
                        }
                    } else {
                        drawImage(tileBmp, topLeft = Offset(left, top))
                    }

                    // Warm gold halo on tiles inside a completing row/col
                    if (r in glowRows || c in glowCols) {
                        drawRoundRect(
                            color = SusunBatikPalette.GoldGlow.copy(alpha = 0.24f),
                            topLeft = Offset(left, top),
                            size = Size(cellPx.toFloat(), cellPx.toFloat()),
                            cornerRadius = wellCorner
                        )
                    }
                }
            }

            // 5. High-contrast keyboard focus ring
            controller.keyboardCursor?.let { cursor ->
                val left = gridOrigin + cursor.col * step
                val top = gridOrigin + cursor.row * step
                drawRoundRect(
                    color = SusunBatikPalette.Ink,
                    topLeft = Offset(left - 2f, top - 2f),
                    size = Size(cellPx + 4f, cellPx + 4f),
                    cornerRadius = wellCorner,
                    style = Stroke(width = 3.5f * density)
                )
                drawRoundRect(
                    color = SusunBatikPalette.GoldGlow,
                    topLeft = Offset(left, top),
                    size = Size(cellPx.toFloat(), cellPx.toFloat()),
                    cornerRadius = wellCorner,
                    style = Stroke(width = 2.2f * density)
                )
            }
        }

        // One TalkBack node per cell, only while the child explores by touch.
        if (touchExploration) {
            val cellDp = (cellPx / density).dp
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val label = SusunBatikStrings.cellDescription(r, c, roundState.cells[r * n + c])
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (gridOrigin + c * (cellPx + cellGapPx)).roundToInt(),
                                    (gridOrigin + r * (cellPx + cellGapPx)).roundToInt()
                                )
                            }
                            .size(cellDp)
                            .testTag("susun_batik_cell_${r}_$c")
                            .semantics {
                                contentDescription = label
                                onClick {
                                    currentOnCellTap(GridCell(r, c))
                                    true
                                }
                            }
                    )
                }
            }
        }
    }
}

/**
 * Single tray slot (>= 64dp touch target) supporting both smooth direct dragging
 * and accessible tap-to-select + keyboard selection.
 */
@Composable
internal fun BatikTrayBlockSlot(
    trayIndex: Int,
    block: BatikTrayBlock?,
    isSelected: Boolean,
    roundState: SusunBatikRoundState,
    artCache: SusunBatikArtCache,
    controller: SusunBatikMotionController,
    slotSizeDp: Dp,
    reducedMotion: Boolean,
    onTapSelect: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDropAttempt: (trayIndex: Int, snap: GridCell?) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val slotPx = (slotSizeDp.value * density).roundToInt().coerceAtLeast(64)
    val cellGapPx = (1.5f * density).roundToInt().coerceAtLeast(1)
    // Max shape span is 4 cells (LINE_4); size tray cell cleanly inside slot
    val trayCellPx = ((slotPx - (14f * density)) / 4.2f).roundToInt().coerceIn(14, (34f * density).roundToInt())

    // The gesture coroutine outlives recompositions, so it must call the latest lambdas.
    val currentRoundState by rememberUpdatedState(roundState)
    val currentOnTapSelect by rememberUpdatedState(onTapSelect)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDropAttempt by rememberUpdatedState(onDropAttempt)

    val blockCd = if (block == null) {
        "Tempat balok ${trayIndex + 1} kosong"
    } else {
        "Balok ${trayIndex + 1}, motif ${block.motif.displayName}, ${block.shape.cellCount} kotak"
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 64.dp, minHeight = 64.dp)
            .size(slotSizeDp)
            .testTag("susun_batik_tray_$trayIndex")
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                controller.traySlotRectsRoot[trayIndex] = Rect(
                    offset = pos,
                    size = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                )
                controller.trayCellPx = trayCellPx
            }
            .batikFocusRing(18.dp)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.Enter || event.key == Key.Spacebar) &&
                    block != null
                ) {
                    onTapSelect(trayIndex)
                    true
                } else {
                    false
                }
            }
            .pointerInput(block?.uid, roundState.movesPlayed, roundState.boardSize) {
                if (block == null) return@pointerInput
                val touchSlopPx = 10f * density
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downLocal = down.position
                    val isTouch = down.type != PointerType.Mouse
                    var passedSlop = false
                    var ownsDrag = false

                    fun fingerRoot(local: Offset) =
                        controller.traySlotRectsRoot[trayIndex].topLeft + local

                    // finally: a lost pointer, a restarted gesture or a removed slot must not
                    // leave the block floating.
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (!change.pressed) {
                                // A consumed release is a cancelled gesture (ACTION_CANCEL).
                                if (change.isConsumed) break
                                if (ownsDrag) {
                                    ownsDrag = false
                                    currentOnDropAttempt(trayIndex, controller.finishDrag(trayIndex, density))
                                } else if (!passedSlop) {
                                    currentOnTapSelect(trayIndex)
                                }
                                break
                            }

                            val dist = hypot(change.position.x - downLocal.x, change.position.y - downLocal.y)
                            if (!passedSlop && dist >= touchSlopPx) {
                                passedSlop = true
                                val finger = fingerRoot(change.position)
                                ownsDrag = controller.startDrag(
                                    trayIndex = trayIndex,
                                    block = block,
                                    fingerRoot = finger,
                                    isTouch = isTouch
                                )
                                if (ownsDrag) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnDragStart()
                                    controller.updateDrag(trayIndex, finger, currentRoundState, density)
                                    change.consume()
                                }
                            } else if (ownsDrag) {
                                controller.updateDrag(trayIndex, fingerRoot(change.position), currentRoundState, density)
                                if (change.positionChange() != Offset.Zero) {
                                    change.consume()
                                }
                            }
                        }
                    } finally {
                        if (ownsDrag) controller.cancelDrag(trayIndex)
                    }
                }
            }
            .semantics {
                contentDescription = blockCd
                role = Role.Button
                if (block != null) {
                    selected = isSelected
                    onClick(label = "Pilih balok") {
                        currentOnTapSelect(trayIndex)
                        true
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = controller.trayTick
            val corner = CornerRadius(18.dp.toPx(), 18.dp.toPx())

            // Soft cream tray coaster underneath each block
            drawRoundRect(
                color = if (isSelected) SusunBatikPalette.GoldGlow.copy(alpha = 0.30f) else SusunBatikPalette.CardCream.copy(alpha = 0.86f),
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                cornerRadius = corner
            )
            drawRoundRect(
                color = if (isSelected) SusunBatikPalette.GoldStroke else SusunBatikPalette.CardLip,
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                cornerRadius = corner,
                style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.25.dp.toPx())
            )

            // Hide stationary block while it is lifted or gliding back (0 recomposition!)
            if (block == null || controller.hiddenTrayIndex == trayIndex) return@Canvas

            val tileBmp = artCache.getBakedTrayTile(block.motif, trayCellPx, density) ?: return@Canvas
            val step = (trayCellPx + cellGapPx).toFloat()
            val bw = block.shape.widthCells * step - cellGapPx
            val bh = block.shape.heightCells * step - cellGapPx
            val startX = (size.width - bw) * 0.5f
            val startY = (size.height - bh) * 0.5f - 2.dp.toPx()

            for (offset in block.shape.offsets) {
                val x = startX + offset.col * step
                val y = startY + offset.row * step
                drawImage(tileBmp, topLeft = Offset(x, y))
            }
        }
    }
}

/**
 * Full-screen non-blocking overlay Canvas drawing:
 * - lifted dragged block (growing smoothly from tray size to board size over 120ms)
 * - invalid-drop glide-back block (180ms ease-out)
 * - cleared tiles flying in staggered arcs into the cloth strip
 * - reusable 24-piece paper confetti pool
 * - first-play soft white fingertip hint dot
 */
@Composable
internal fun BatikPlayOverlayCanvas(
    artCache: SusunBatikArtCache,
    controller: SusunBatikMotionController,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density

    // Run the frame clock ONLY while something moves. One stable effect: nothing here is read
    // during composition, so pointer moves and frames never recompose.
    LaunchedEffect(controller) {
        snapshotFlow { controller.wakeCount }.collectLatest {
            while (true) {
                while (controller.hasRunningFrameLoop()) {
                    withFrameNanos { frameNanos -> controller.stepAnimations(frameNanos) }
                }
                if (!controller.isHintResting) break
                delay(SusunBatikMotionController.HINT_IDLE_GAP_NANOS / 1_000_000L)
                controller.restartHintCycle()
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                controller.rootTopLeftInWindow = coords.positionInRoot()
            }
            .graphicsLayer()
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = controller.overlayTick
        val now = controller.lastFrameNanos
        val origin = controller.rootTopLeftInWindow
        val boardM = controller.boardMetrics

        // 1. Flying tiles arcing from cleared line to the cloth strip
        if (controller.flyingTiles.isNotEmpty() && boardM.cellPx > 0) {
            val baseSize = boardM.cellPx
            for (idx in 0 until controller.flyingTiles.size) {
                val ft = controller.flyingTiles[idx]
                if (ft.startNanos == UNSTARTED || now < ft.startNanos) continue
                val t = ((now - ft.startNanos).toFloat() / ft.durationNanos).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val oneMinus = 1f - eased
                val x = oneMinus * oneMinus * ft.startRoot.x +
                    2f * oneMinus * eased * ft.controlRoot.x +
                    eased * eased * ft.endRoot.x - origin.x
                val y = oneMinus * oneMinus * ft.startRoot.y +
                    2f * oneMinus * eased * ft.controlRoot.y +
                    eased * eased * ft.endRoot.y - origin.y

                val scale = (1f - 0.58f * eased).coerceAtLeast(0.35f)
                val alpha = if (t > 0.82f) ((1f - t) / 0.18f).coerceIn(0f, 1f) else 1f
                val bmp = artCache.getBakedBoardTile(ft.motif, baseSize, density) ?: continue
                val drawW = (bmp.width * scale).roundToInt().coerceAtLeast(6)
                val drawH = (bmp.height * scale).roundToInt().coerceAtLeast(6)
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset((x - drawW * 0.5f).roundToInt(), (y - drawH * 0.5f).roundToInt()),
                    dstSize = IntSize(drawW, drawH),
                    alpha = alpha
                )
            }
        }

        // 2. Reusable 24-piece paper confetti burst (zero allocations)
        for (p in controller.confettiPool) {
            if (!p.active) continue
            val elapsedNanos = controller.elapsedSince(p.startNanos)
            val t = (elapsedNanos.toFloat() / p.durationNanos).coerceIn(0f, 1f)
            val sec = elapsedNanos / 1_000_000_000f
            val gravity = 520f * density
            val px = p.startX + p.vx * sec - origin.x
            val py = p.startY + p.vy * sec + 0.5f * gravity * sec * sec - origin.y
            val rot = p.rotationDeg + p.vRot * sec
            val alpha = if (t > 0.7f) ((1f - t) / 0.3f).coerceIn(0f, 1f) else 1f

            withTransform({
                rotate(degrees = rot, pivot = Offset(px, py))
            }) {
                drawRoundRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(px - p.sizePx * 0.5f, py - p.sizePx * 0.32f),
                    size = Size(p.sizePx, p.sizePx * 0.64f),
                    cornerRadius = CornerRadius(2f * density, 2f * density)
                )
            }
        }

        // 3. Returning block gliding smoothly back to its tray slot (180ms)
        val retBlock = controller.returningBlock
        if (retBlock != null && boardM.cellPx > 0) {
            val t = (controller.elapsedSince(controller.returnStartNanos).toFloat() / SusunBatikMotionController.RETURN_GLIDE_NANOS)
                .coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t) * (1f - t) // cubic ease-out
            val centerRoot = Offset(
                x = controller.returnFromRoot.x + (controller.returnToRoot.x - controller.returnFromRoot.x) * eased,
                y = controller.returnFromRoot.y + (controller.returnToRoot.y - controller.returnFromRoot.y) * eased
            )
            val scale = 1f + ((controller.trayCellPx.toFloat() / boardM.cellPx.toFloat()) - 1f) * eased
            drawFloatingBlock(
                block = retBlock,
                centerLocal = centerRoot - origin,
                cellPx = boardM.cellPx,
                cellGapPx = boardM.cellGapPx,
                scale = scale,
                extraShadowOffsetPx = (6f * (1f - eased)) * density,
                artCache = artCache,
                density = density
            )
        }

        // 4. Actively dragged block (grows from tray size to board size in 120ms with gentle spring)
        val dragBlock = controller.draggingBlock
        if (dragBlock != null && boardM.cellPx > 0) {
            val liftPx = if (controller.dragIsTouch) SusunBatikMotionController.TOUCH_LIFT_DP * density else 0f
            val centerRoot = Offset(controller.dragCurrentRoot.x, controller.dragCurrentRoot.y - liftPx)
            val rawT = if (reducedMotion) 1f else {
                (controller.elapsedSince(controller.dragStartNanos).toFloat() / SusunBatikMotionController.PICK_GROW_NANOS)
                    .coerceIn(0f, 1f)
            }
            val startScale = (controller.trayCellPx.toFloat() / boardM.cellPx.toFloat()).coerceIn(0.45f, 1f)
            // Soft overshoot spring curve to board size (1.03 peak then settles at 1.0)
            val springProgress = if (rawT >= 1f) 1f else {
                val ease = 1f - (1f - rawT) * (1f - rawT)
                ease + 0.06f * sin(rawT * PI.toFloat())
            }
            val currentScale = startScale + (1f - startScale) * springProgress
            drawFloatingBlock(
                block = dragBlock,
                centerLocal = centerRoot - origin,
                cellPx = boardM.cellPx,
                cellGapPx = boardM.cellGapPx,
                scale = currentScale,
                extraShadowOffsetPx = 10f * density,
                artCache = artCache,
                density = density
            )
        }

        // 5. First-play soft white fingertip hint dot (drags first block to board, waits, repeats after 6s)
        if (controller.hintActive && !controller.isHintResting && !reducedMotion) {
            val hIdx = controller.hintTrayIndex
            val hCell = controller.hintTargetCell
            if (hIdx in 0 until SusunBatikEngine.TRAY_SIZE && hCell != null && boardM.cellPx > 0) {
                val startRoot = controller.traySlotRectsRoot[hIdx].center
                val endRoot = boardM.cellCenterInRoot(hCell.row, hCell.col)
                val elapsed = controller.elapsedSince(controller.hintCycleStartNanos)
                val activeWindow = SusunBatikMotionController.HINT_DRAG_NANOS +
                    SusunBatikMotionController.HINT_HOLD_NANOS

                if (elapsed < activeWindow && !controller.traySlotRectsRoot[hIdx].isEmpty) {
                    val moveT = (elapsed.toFloat() / SusunBatikMotionController.HINT_DRAG_NANOS).coerceIn(0f, 1f)
                    val smoothT = moveT * moveT * (3f - 2f * moveT)
                    val dotPos = Offset(
                        x = startRoot.x + (endRoot.x - startRoot.x) * smoothT - origin.x,
                        y = startRoot.y + (endRoot.y - startRoot.y) * smoothT - origin.y
                    )
                    val alpha = when {
                        elapsed < 220_000_000L -> elapsed / 220_000_000f
                        elapsed > activeWindow - 260_000_000L -> (activeWindow - elapsed) / 260_000_000f
                        else -> 1f
                    }.coerceIn(0f, 1f)

                    val outerR = 22f * density
                    val innerR = 12f * density
                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f * alpha),
                        radius = outerR,
                        center = dotPos
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.88f * alpha),
                        radius = innerR,
                        center = dotPos
                    )
                    drawCircle(
                        color = SusunBatikPalette.Ink.copy(alpha = 0.25f * alpha),
                        radius = innerR,
                        center = dotPos,
                        style = Stroke(width = 1.5f * density)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFloatingBlock(
    block: BatikTrayBlock,
    centerLocal: Offset,
    cellPx: Int,
    cellGapPx: Int,
    scale: Float,
    extraShadowOffsetPx: Float,
    artCache: SusunBatikArtCache,
    density: Float
) {
    val tileBmp: ImageBitmap = artCache.getBakedBoardTile(block.motif, cellPx, density) ?: return
    val step = (cellPx + cellGapPx) * scale
    val scaledCell = cellPx * scale
    val bw = block.shape.widthCells * step - cellGapPx * scale
    val bh = block.shape.heightCells * step - cellGapPx * scale
    val topLeftX = centerLocal.x - bw * 0.5f
    val topLeftY = centerLocal.y - bh * 0.5f
    val corner = CornerRadius(scaledCell * 0.22f, scaledCell * 0.22f)

    // Lifted contact shadow below each cell of the floating block
    if (extraShadowOffsetPx > 1f) {
        for (offset in block.shape.offsets) {
            val sx = topLeftX + offset.col * step
            val sy = topLeftY + offset.row * step + extraShadowOffsetPx
            drawRoundRect(
                color = SusunBatikPalette.SoftShadow,
                topLeft = Offset(sx, sy),
                size = Size(scaledCell, scaledCell),
                cornerRadius = corner
            )
        }
    }

    val dstW = (tileBmp.width * scale).roundToInt().coerceAtLeast(8)
    val dstH = (tileBmp.height * scale).roundToInt().coerceAtLeast(8)
    for (offset in block.shape.offsets) {
        val x = (topLeftX + offset.col * step).roundToInt()
        val y = (topLeftY + offset.row * step).roundToInt()
        drawImage(
            image = tileBmp,
            dstOffset = IntOffset(x, y),
            dstSize = IntSize(dstW, dstH)
        )
    }
}
