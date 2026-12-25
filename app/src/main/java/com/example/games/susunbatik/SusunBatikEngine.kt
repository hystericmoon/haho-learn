package com.example.games.susunbatik

import kotlin.random.Random

/**
 * Pure Kotlin, deterministic game engine for Susun Batik.
 * Zero Android or Compose imports. Seeded via [Random] for reproducible tests.
 */
object SusunBatikEngine {

    const val BOARD_SIZE_PHONE = 7
    const val BOARD_SIZE_TABLET = 8
    const val TRAY_SIZE = 3
    const val LINES_TO_FINISH = 10

    private val SMALL_RESCUE_SHAPES = BatikShape.entries.filter { it.isRescueSmall }
    private val TOTAL_SHAPE_WEIGHT = BatikShape.entries.sumOf { it.weight }

    /**
     * Starts a fresh round for [cloth] on a [boardSize]×[boardSize] board.
     * Pre-places 6 to 10 tiles (no pre-completed line) so the child can clear their
     * first line within ~3 moves, with slightly trickier scatter on higher tiers.
     */
    fun createRound(
        cloth: BatikClothSpec,
        boardSize: Int,
        seed: Long = 1001L
    ): SusunBatikRoundState {
        require(boardSize == BOARD_SIZE_PHONE || boardSize == BOARD_SIZE_TABLET) {
            "Unsupported board size: $boardSize"
        }
        val rng = Random(seed)
        val roundMotifs = pickRoundMotifs(cloth.motif, rng)
        val board = MutableList<BatikMotif?>(boardSize * boardSize) { null }

        seedInitialTiles(
            board = board,
            boardSize = boardSize,
            roundMotifs = roundMotifs,
            difficultyTier = cloth.colorSet.difficultyTier,
            rng = rng
        )

        val deal = dealFittingTray(
            cells = board,
            boardSize = boardSize,
            roundMotifs = roundMotifs,
            nextUid = 1L,
            rng = rng,
            smallOnly = false
        )

        return SusunBatikRoundState(
            clothId = cloth.id,
            boardSize = boardSize,
            roundMotifs = roundMotifs,
            cells = board.toList(),
            tray = deal.tray,
            linesCleared = 0,
            movesPlayed = 0,
            seed = rng.nextLong(),
            nextBlockUid = deal.nextUid
        )
    }

    /** Chooses 4 distinct motifs for the round, always including [primaryMotif]. */
    fun pickRoundMotifs(primaryMotif: BatikMotif, rng: Random): List<BatikMotif> {
        val others = BatikMotif.entries.filter { it != primaryMotif }.shuffled(rng)
        return listOf(primaryMotif) + others.take(3)
    }

    /** True if [shape] fits completely inside the board at ([anchorRow], [anchorCol]) on empty wells. */
    fun canPlace(
        cells: List<BatikMotif?>,
        boardSize: Int,
        shape: BatikShape,
        anchorRow: Int,
        anchorCol: Int
    ): Boolean {
        for (offset in shape.offsets) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            if (r !in 0 until boardSize || c !in 0 until boardSize) return false
            if (cells[r * boardSize + c] != null) return false
        }
        return true
    }

    fun canPlace(
        state: SusunBatikRoundState,
        shape: BatikShape,
        anchorRow: Int,
        anchorCol: Int
    ): Boolean = canPlace(state.cells, state.boardSize, shape, anchorRow, anchorCol)

    /** True if [shape] has at least one legal placement anywhere on [cells]. */
    fun canPlaceAnywhere(
        cells: List<BatikMotif?>,
        boardSize: Int,
        shape: BatikShape
    ): Boolean {
        val maxRow = boardSize - shape.heightCells
        val maxCol = boardSize - shape.widthCells
        for (r in 0..maxRow) {
            for (c in 0..maxCol) {
                if (canPlace(cells, boardSize, shape, r, c)) return true
            }
        }
        return false
    }

    /** Finds the first legal placement for [shape] (row-major), or null if none fits. */
    fun findFirstValidPlacement(
        cells: List<BatikMotif?>,
        boardSize: Int,
        shape: BatikShape
    ): GridCell? {
        val maxRow = boardSize - shape.heightCells
        val maxCol = boardSize - shape.widthCells
        for (r in 0..maxRow) {
            for (c in 0..maxCol) {
                if (canPlace(cells, boardSize, shape, r, c)) return GridCell(r, c)
            }
        }
        return null
    }

    /** Finds the best placement for the first-play fingertip hint (prefers completing a line). */
    fun findHintPlacement(state: SusunBatikRoundState): Pair<Int, GridCell>? {
        var best: Triple<Int, Int, GridCell>? = null // (score, trayIndex, anchor)
        state.tray.forEachIndexed { trayIdx, block ->
            if (block == null) return@forEachIndexed
            val maxRow = state.boardSize - block.shape.heightCells
            val maxCol = state.boardSize - block.shape.widthCells
            for (r in 0..maxRow) {
                for (c in 0..maxCol) {
                    if (!canPlace(state, block.shape, r, c)) continue
                    val preview = previewCompletedLines(state, block.shape, r, c)
                    val lineScore = (preview.first.size + preview.second.size) * 100
                    val neighborScore = countFilledNeighbors(state, block.shape, r, c)
                    val score = lineScore + neighborScore
                    val currentBest = best
                    if (currentBest == null || score > currentBest.first) {
                        best = Triple(score, trayIdx, GridCell(r, c))
                    }
                }
            }
        }
        return best?.let { it.second to it.third }
    }

    /**
     * Returns the rows and columns that would become completely full if [shape]
     * were dropped at ([anchorRow], [anchorCol]). Used for glowing preview while dragging.
     */
    fun previewCompletedLines(
        state: SusunBatikRoundState,
        shape: BatikShape,
        anchorRow: Int,
        anchorCol: Int
    ): Pair<Set<Int>, Set<Int>> {
        if (!canPlace(state, shape, anchorRow, anchorCol)) return emptySet<Int>() to emptySet()
        val n = state.boardSize
        val placed = HashSet<Int>(shape.cellCount * 2)
        val touchedRows = HashSet<Int>()
        val touchedCols = HashSet<Int>()
        for (offset in shape.offsets) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            placed.add(r * n + c)
            touchedRows.add(r)
            touchedCols.add(c)
        }
        val fullRows = touchedRows.filter { r ->
            (0 until n).all { c -> state.cells[r * n + c] != null || (r * n + c) in placed }
        }.toSet()
        val fullCols = touchedCols.filter { c ->
            (0 until n).all { r -> state.cells[r * n + c] != null || (r * n + c) in placed }
        }.toSet()
        return fullRows to fullCols
    }

    /**
     * Finds the nearest valid snap anchor within [maxCellDistance] (in cell units, default 0.6f)
     * of the floating fractional anchor ([floatRow], [floatCol]).
     */
    fun findNearestSnap(
        state: SusunBatikRoundState,
        shape: BatikShape,
        floatRow: Float,
        floatCol: Float,
        maxCellDistance: Float = 0.6f
    ): GridCell? {
        val n = state.boardSize
        val minR = kotlin.math.floor(floatRow - maxCellDistance).toInt().coerceAtLeast(0)
        val maxR = kotlin.math.ceil(floatRow + maxCellDistance).toInt().coerceAtMost(n - shape.heightCells)
        val minC = kotlin.math.floor(floatCol - maxCellDistance).toInt().coerceAtLeast(0)
        val maxC = kotlin.math.ceil(floatCol + maxCellDistance).toInt().coerceAtMost(n - shape.widthCells)
        if (minR > maxR || minC > maxC) return null

        val maxDistSq = maxCellDistance * maxCellDistance
        var bestCell: GridCell? = null
        var bestDistSq = Float.MAX_VALUE

        for (r in minR..maxR) {
            for (c in minC..maxC) {
                val dr = r - floatRow
                val dc = c - floatCol
                val dSq = dr * dr + dc * dc
                if (dSq <= maxDistSq && dSq < bestDistSq && canPlace(state, shape, r, c)) {
                    bestDistSq = dSq
                    bestCell = GridCell(r, c)
                }
            }
        }
        return bestCell
    }

    /** True if at least one unused block in [tray] fits somewhere on [cells]. */
    fun anyTrayBlockFits(
        cells: List<BatikMotif?>,
        boardSize: Int,
        tray: List<BatikTrayBlock?>
    ): Boolean = tray.any { block -> block != null && canPlaceAnywhere(cells, boardSize, block.shape) }

    /**
     * Places tray block [trayIndex] at ([anchorRow], [anchorCol]), clears any completed rows
     * and columns simultaneously, deals a fresh tray when empty, and guarantees nobody loses
     * by swapping stuck blocks for 1- or 2-cell blocks that fit.
     *
     * Returns null if the placement is invalid or the round is already finished.
     */
    fun placeBlock(
        state: SusunBatikRoundState,
        trayIndex: Int,
        anchorRow: Int,
        anchorCol: Int
    ): SusunBatikPlacementResult? {
        if (state.isFinished) return null
        val block = state.tray.getOrNull(trayIndex) ?: return null
        if (!canPlace(state, block.shape, anchorRow, anchorCol)) return null

        val n = state.boardSize
        val board = state.cells.toMutableList()
        val placedCells = ArrayList<GridCell>(block.shape.cellCount)
        for (offset in block.shape.offsets) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            board[r * n + c] = block.motif
            placedCells += GridCell(r, c)
        }

        // Check completed rows & columns simultaneously before clearing any cells
        val clearedRows = (0 until n).filter { r ->
            (0 until n).all { c -> board[r * n + c] != null }
        }
        val clearedCols = (0 until n).filter { c ->
            (0 until n).all { r -> board[r * n + c] != null }
        }

        val clearedTiles = ArrayList<ClearedTile>()
        val seenCleared = HashSet<Int>()
        for (r in clearedRows) {
            for (c in 0 until n) {
                val idx = r * n + c
                if (seenCleared.add(idx)) {
                    board[idx]?.let { motif -> clearedTiles += ClearedTile(r, c, motif) }
                }
            }
        }
        for (c in clearedCols) {
            for (r in 0 until n) {
                val idx = r * n + c
                if (seenCleared.add(idx)) {
                    board[idx]?.let { motif -> clearedTiles += ClearedTile(r, c, motif) }
                }
            }
        }
        for (idx in seenCleared) {
            board[idx] = null
        }

        val linesClearedNow = clearedRows.size + clearedCols.size
        val newTotalLines = (state.linesCleared + linesClearedNow).coerceAtMost(LINES_TO_FINISH)
        val finishedCloth = newTotalLines >= LINES_TO_FINISH

        val rng = Random(state.seed)
        var nextUid = state.nextBlockUid
        val remainingTray = state.tray.toMutableList()
        remainingTray[trayIndex] = null

        var dealtNewTray = false
        var swappedToSmallBlocks = false

        if (!finishedCloth) {
            if (remainingTray.all { it == null }) {
                val deal = dealFittingTray(
                    cells = board,
                    boardSize = n,
                    roundMotifs = state.roundMotifs,
                    nextUid = nextUid,
                    rng = rng,
                    smallOnly = false
                )
                for (i in 0 until TRAY_SIZE) remainingTray[i] = deal.tray[i]
                nextUid = deal.nextUid
                dealtNewTray = true
                swappedToSmallBlocks = deal.usedSmallRescue
            } else if (!anyTrayBlockFits(board, n, remainingTray)) {
                // Nobody loses: swap remaining unused blocks for 1- or 2-cell blocks with at least one fitting.
                val rescue = replaceStuckTrayWithSmallBlocks(
                    cells = board,
                    boardSize = n,
                    currentTray = remainingTray,
                    roundMotifs = state.roundMotifs,
                    nextUid = nextUid,
                    rng = rng
                )
                for (i in 0 until TRAY_SIZE) remainingTray[i] = rescue.tray[i]
                nextUid = rescue.nextUid
                swappedToSmallBlocks = true
            }
        }

        val nextState = state.copy(
            cells = board.toList(),
            tray = remainingTray.toList(),
            linesCleared = newTotalLines,
            movesPlayed = state.movesPlayed + 1,
            seed = rng.nextLong(),
            nextBlockUid = nextUid
        )

        return SusunBatikPlacementResult(
            state = nextState,
            placedCells = placedCells,
            clearedRows = clearedRows,
            clearedCols = clearedCols,
            clearedTiles = clearedTiles,
            linesClearedNow = linesClearedNow,
            dealtNewTray = dealtNewTray,
            swappedToSmallBlocks = swappedToSmallBlocks,
            finishedCloth = finishedCloth
        )
    }

    /**
     * Adapts an existing round if the screen size class changes across a configuration change
     * (e.g., foldable unfolded 7 -> 8 or 8 -> 7) while keeping the round alive and valid.
     */
    fun adaptToBoardSize(state: SusunBatikRoundState, targetBoardSize: Int): SusunBatikRoundState {
        if (state.boardSize == targetBoardSize || state.isFinished) return state
        val newCells = MutableList<BatikMotif?>(targetBoardSize * targetBoardSize) { null }
        val copySize = minOf(state.boardSize, targetBoardSize)
        for (r in 0 until copySize) {
            for (c in 0 until copySize) {
                newCells[r * targetBoardSize + c] = state.cellAt(r, c)
            }
        }
        // Clear any accidentally full line after shrinking 8 -> 7
        for (r in 0 until targetBoardSize) {
            if ((0 until targetBoardSize).all { c -> newCells[r * targetBoardSize + c] != null }) {
                newCells[r * targetBoardSize + targetBoardSize - 1] = null
            }
        }
        for (c in 0 until targetBoardSize) {
            if ((0 until targetBoardSize).all { r -> newCells[r * targetBoardSize + c] != null }) {
                newCells[(targetBoardSize - 1) * targetBoardSize + c] = null
            }
        }
        val rng = Random(state.seed)
        val tray = if (anyTrayBlockFits(newCells, targetBoardSize, state.tray)) {
            state.tray
        } else {
            replaceStuckTrayWithSmallBlocks(
                cells = newCells,
                boardSize = targetBoardSize,
                currentTray = state.tray,
                roundMotifs = state.roundMotifs,
                nextUid = state.nextBlockUid,
                rng = rng
            ).tray
        }
        return state.copy(
            boardSize = targetBoardSize,
            cells = newCells,
            tray = tray,
            seed = rng.nextLong(),
            nextBlockUid = state.nextBlockUid + TRAY_SIZE
        )
    }

    private data class DealOutcome(
        val tray: List<BatikTrayBlock?>,
        val nextUid: Long,
        val usedSmallRescue: Boolean
    )

    private fun seedInitialTiles(
        board: MutableList<BatikMotif?>,
        boardSize: Int,
        roundMotifs: List<BatikMotif>,
        difficultyTier: Int,
        rng: Random
    ) {
        val targetCount = (6 + difficultyTier.coerceIn(0, 4)).coerceIn(6, 10)
        // Tier 0-1: build a friendly nearly-complete bottom row (n-2 tiles) + 2-3 neighbours
        // so the child clears their first line in ~2-3 moves.
        // Tier 2-4: trickier staggered clusters across 2-3 rows/cols, still 6-10 tiles, never full.
        val placed = HashSet<Int>()

        if (difficultyTier <= 1) {
            val row = boardSize - 1
            val gapStart = rng.nextInt(1, boardSize - 2)
            val gapCols = setOf(gapStart, gapStart + 1)
            for (c in 0 until boardSize) {
                if (c !in gapCols && placed.size < targetCount) {
                    val idx = row * boardSize + c
                    board[idx] = roundMotifs[rng.nextInt(roundMotifs.size)]
                    placed.add(idx)
                }
            }
            val rowAbove = boardSize - 2
            val startCol = rng.nextInt(0, boardSize - 2)
            for (c in startCol until boardSize) {
                if (placed.size >= targetCount) break
                val idx = rowAbove * boardSize + c
                if (idx !in placed) {
                    board[idx] = roundMotifs[rng.nextInt(roundMotifs.size)]
                    placed.add(idx)
                }
            }
        } else {
            // Trickier scattered layout on later cloths, while still keeping a promising row
            val anchorRow = boardSize - 1 - rng.nextInt(0, 2)
            val anchorFill = (boardSize - 3).coerceAtLeast(3)
            val cols = (0 until boardSize).shuffled(rng).take(anchorFill)
            for (c in cols) {
                val idx = anchorRow * boardSize + c
                board[idx] = roundMotifs[rng.nextInt(roundMotifs.size)]
                placed.add(idx)
            }
            var guard = 0
            while (placed.size < targetCount && guard < 200) {
                guard++
                val r = rng.nextInt(1, boardSize)
                val c = rng.nextInt(0, boardSize)
                val idx = r * boardSize + c
                if (idx in placed) continue
                // Never complete a row or column during initial setup
                val rowFilled = (0 until boardSize).count { col -> board[r * boardSize + col] != null }
                val colFilled = (0 until boardSize).count { row -> board[row * boardSize + c] != null }
                if (rowFilled >= boardSize - 2 || colFilled >= boardSize - 2) continue
                board[idx] = roundMotifs[rng.nextInt(roundMotifs.size)]
                placed.add(idx)
            }
        }
    }

    private fun dealFittingTray(
        cells: List<BatikMotif?>,
        boardSize: Int,
        roundMotifs: List<BatikMotif>,
        nextUid: Long,
        rng: Random,
        smallOnly: Boolean
    ): DealOutcome {
        var uid = nextUid
        val fittingStandard = BatikShape.entries.filter { canPlaceAnywhere(cells, boardSize, it) }
        val fittingSmall = SMALL_RESCUE_SHAPES.filter { canPlaceAnywhere(cells, boardSize, it) }

        val mustUseSmallRescue = smallOnly || fittingStandard.none { !it.isRescueSmall }
        val chosenShapes = MutableList(TRAY_SIZE) {
            if (mustUseSmallRescue) {
                pickFromPool(fittingSmall.ifEmpty { listOf(BatikShape.DOT_1) }, rng)
            } else {
                pickWeightedShape(rng)
            }
        }

        // Guarantee at least one block in the deal fits the current board
        if (chosenShapes.none { canPlaceAnywhere(cells, boardSize, it) }) {
            val guaranteed = if (fittingStandard.isNotEmpty()) {
                pickFromPool(fittingStandard, rng)
            } else {
                fittingSmall.firstOrNull() ?: BatikShape.DOT_1
            }
            chosenShapes[rng.nextInt(TRAY_SIZE)] = guaranteed
        }

        val tray = chosenShapes.map { shape ->
            val motif = roundMotifs[rng.nextInt(roundMotifs.size)]
            BatikTrayBlock(uid = uid++, shape = shape, motif = motif)
        }
        return DealOutcome(
            tray = tray,
            nextUid = uid,
            usedSmallRescue = mustUseSmallRescue && !smallOnly
        )
    }

    private fun replaceStuckTrayWithSmallBlocks(
        cells: List<BatikMotif?>,
        boardSize: Int,
        currentTray: List<BatikTrayBlock?>,
        roundMotifs: List<BatikMotif>,
        nextUid: Long,
        rng: Random
    ): DealOutcome {
        var uid = nextUid
        val fittingSmall = SMALL_RESCUE_SHAPES.filter { canPlaceAnywhere(cells, boardSize, it) }
        val fallbackPool = fittingSmall.ifEmpty { listOf(BatikShape.DOT_1) }
        val activeSlots = currentTray.indices.filter { currentTray[it] != null }
        val guaranteedSlot = activeSlots.firstOrNull() ?: 0

        val updated = MutableList<BatikTrayBlock?>(TRAY_SIZE) { idx ->
            if (currentTray[idx] == null) {
                null
            } else {
                val shape = if (idx == guaranteedSlot) {
                    pickFromPool(fallbackPool, rng)
                } else {
                    SMALL_RESCUE_SHAPES[rng.nextInt(SMALL_RESCUE_SHAPES.size)]
                }
                BatikTrayBlock(
                    uid = uid++,
                    shape = shape,
                    motif = roundMotifs[rng.nextInt(roundMotifs.size)]
                )
            }
        }
        return DealOutcome(tray = updated, nextUid = uid, usedSmallRescue = true)
    }

    private fun pickWeightedShape(rng: Random): BatikShape {
        var roll = rng.nextInt(TOTAL_SHAPE_WEIGHT)
        for (shape in BatikShape.entries) {
            roll -= shape.weight
            if (roll < 0) return shape
        }
        return BatikShape.LINE_2_H
    }

    private fun pickFromPool(pool: List<BatikShape>, rng: Random): BatikShape {
        val total = pool.sumOf { it.weight }
        if (total <= 0) return pool.first()
        var roll = rng.nextInt(total)
        for (shape in pool) {
            roll -= shape.weight
            if (roll < 0) return shape
        }
        return pool.first()
    }

    private fun countFilledNeighbors(
        state: SusunBatikRoundState,
        shape: BatikShape,
        anchorRow: Int,
        anchorCol: Int
    ): Int {
        var count = 0
        val n = state.boardSize
        for (offset in shape.offsets) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            if (r > 0 && state.cellAt(r - 1, c) != null) count++
            if (r < n - 1 && state.cellAt(r + 1, c) != null) count++
            if (c > 0 && state.cellAt(r, c - 1) != null) count++
            if (c < n - 1 && state.cellAt(r, c + 1) != null) count++
        }
        return count
    }
}
