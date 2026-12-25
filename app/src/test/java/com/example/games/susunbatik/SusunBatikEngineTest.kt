package com.example.games.susunbatik

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SusunBatikEngineTest {

    @Test
    fun catalogHas30UniqueClothsAcross6MotifsAnd5ColorSets() {
        val cloths = BatikClothCatalog.allCloths
        assertEquals(30, cloths.size)
        assertEquals(30, cloths.map { it.id }.toSet().size)
        assertEquals(6, BatikMotif.entries.size)
        assertEquals(5, BatikColorSet.entries.size)

        // Exact region mapping from spec
        assertEquals("Yogyakarta dan Surakarta", BatikMotif.KAWUNG.region)
        assertEquals("Yogyakarta dan Surakarta", BatikMotif.PARANG.region)
        assertEquals("Yogyakarta dan Surakarta", BatikMotif.TRUNTUM.region)
        assertEquals("Yogyakarta dan Surakarta", BatikMotif.CEPLOK.region)
        assertEquals("Cirebon", BatikMotif.MEGA_MENDUNG.region)
        assertEquals("Yogyakarta", BatikMotif.TAMBAL.region)
    }

    @Test
    fun initialRoundHas6To10TilesFourMotifsNoFullLinesAndFittingDeal() {
        for (boardSize in listOf(SusunBatikEngine.BOARD_SIZE_PHONE, SusunBatikEngine.BOARD_SIZE_TABLET)) {
            for ((idx, cloth) in BatikClothCatalog.allCloths.withIndex()) {
                val round = SusunBatikEngine.createRound(cloth, boardSize, seed = 100L + idx)
                val filledCount = round.cells.count { it != null }
                assertTrue(
                    "Expected 6..10 starting tiles for ${cloth.id} on $boardSize, got $filledCount",
                    filledCount in 6..10
                )
                assertEquals(4, round.roundMotifs.size)
                assertEquals(4, round.roundMotifs.toSet().size)
                assertTrue(cloth.motif in round.roundMotifs)
                assertEquals(3, round.tray.size)
                assertTrue(round.tray.all { it != null })
                assertTrue(
                    "Initial deal must have at least one fitting block",
                    SusunBatikEngine.anyTrayBlockFits(round.cells, boardSize, round.tray)
                )
                // No pre-completed row or column
                for (r in 0 until boardSize) {
                    assertFalse((0 until boardSize).all { c -> round.cellAt(r, c) != null })
                }
                for (c in 0 until boardSize) {
                    assertFalse((0 until boardSize).all { r -> round.cellAt(r, c) != null })
                }
            }
        }
    }

    @Test
    fun placingCompletesRowAndColumnSimultaneouslyAndCountsEachAsOneLine() {
        val n = 7
        val cells = MutableList<BatikMotif?>(n * n) { null }
        // Fill row 3 except col 3, and col 3 except row 3
        for (c in 0 until n) if (c != 3) cells[3 * n + c] = BatikMotif.KAWUNG
        for (r in 0 until n) if (r != 3) cells[r * n + 3] = BatikMotif.PARANG

        val state = SusunBatikRoundState(
            clothId = BatikClothCatalog.allCloths.first().id,
            boardSize = n,
            roundMotifs = listOf(BatikMotif.KAWUNG, BatikMotif.PARANG, BatikMotif.TRUNTUM, BatikMotif.CEPLOK),
            cells = cells,
            tray = listOf(
                BatikTrayBlock(1L, BatikShape.DOT_1, BatikMotif.TRUNTUM),
                BatikTrayBlock(2L, BatikShape.LINE_2_H, BatikMotif.KAWUNG),
                BatikTrayBlock(3L, BatikShape.LINE_2_V, BatikMotif.PARANG)
            ),
            linesCleared = 0,
            movesPlayed = 0,
            seed = 42L,
            nextBlockUid = 10L
        )

        val preview = SusunBatikEngine.previewCompletedLines(state, BatikShape.DOT_1, 3, 3)
        assertEquals(setOf(3), preview.first)
        assertEquals(setOf(3), preview.second)

        val result = SusunBatikEngine.placeBlock(state, trayIndex = 0, anchorRow = 3, anchorCol = 3)
        assertNotNull(result)
        result!!
        assertEquals(listOf(3), result.clearedRows)
        assertEquals(listOf(3), result.clearedCols)
        assertEquals(2, result.linesClearedNow)
        assertEquals(2, result.state.linesCleared)
        assertEquals(2 * n - 1, result.clearedTiles.size)
        // Entire board should now be empty
        assertTrue(result.state.cells.all { it == null })
    }

    @Test
    fun stuckTraySwapsToSmall1Or2CellBlocksThatFitSoNobodyLoses() {
        val n = 7
        // Checkerboard-like pattern leaving only isolated single empty cells (no 2x3 or 4-line fits)
        val cells = MutableList<BatikMotif?>(n * n) { idx ->
            val r = idx / n
            val c = idx % n
            if ((r + c) % 2 == 0) null else BatikMotif.KAWUNG
        }
        // Keep one extra empty cell at (0,0) and (0,1) doesn't exist, let's place DOT_1 at (0,0)
        // leaving only isolated single empty cells where RECT_2X3 and LINE_4_H cannot fit
        val state = SusunBatikRoundState(
            clothId = BatikClothCatalog.allCloths.first().id,
            boardSize = n,
            roundMotifs = listOf(BatikMotif.KAWUNG, BatikMotif.PARANG, BatikMotif.TRUNTUM, BatikMotif.CEPLOK),
            cells = cells,
            tray = listOf(
                BatikTrayBlock(1L, BatikShape.DOT_1, BatikMotif.KAWUNG),
                BatikTrayBlock(2L, BatikShape.RECT_2X3, BatikMotif.PARANG),
                BatikTrayBlock(3L, BatikShape.LINE_4_H, BatikMotif.TRUNTUM)
            ),
            linesCleared = 0,
            movesPlayed = 0,
            seed = 77L,
            nextBlockUid = 10L
        )

        val res = SusunBatikEngine.placeBlock(state, trayIndex = 0, anchorRow = 0, anchorCol = 0)
        assertNotNull(res)
        res!!
        assertTrue("Expected stuck remaining tray to swap to small rescue blocks", res.swappedToSmallBlocks)
        val remaining = res.state.tray.filterNotNull()
        assertTrue(remaining.isNotEmpty())
        assertTrue("Rescue blocks must be 1 or 2 cells", remaining.all { it.shape.cellCount <= 2 })
        assertTrue(
            "At least one swapped rescue block must fit",
            SusunBatikEngine.anyTrayBlockFits(res.state.cells, n, res.state.tray)
        )
    }

    @Test
    fun finishingAtTenLinesEndsRoundAndBlocksFurtherMoves() {
        val n = 7
        val cells = MutableList<BatikMotif?>(n * n) { null }
        for (c in 0 until n - 1) cells[0 * n + c] = BatikMotif.KAWUNG

        val state = SusunBatikRoundState(
            clothId = BatikClothCatalog.allCloths[0].id,
            boardSize = n,
            roundMotifs = listOf(BatikMotif.KAWUNG, BatikMotif.PARANG, BatikMotif.TRUNTUM, BatikMotif.CEPLOK),
            cells = cells,
            tray = listOf(
                BatikTrayBlock(1L, BatikShape.DOT_1, BatikMotif.KAWUNG),
                BatikTrayBlock(2L, BatikShape.DOT_1, BatikMotif.PARANG),
                BatikTrayBlock(3L, BatikShape.DOT_1, BatikMotif.TRUNTUM)
            ),
            linesCleared = 9,
            movesPlayed = 20,
            seed = 99L,
            nextBlockUid = 50L
        )

        val result = SusunBatikEngine.placeBlock(state, trayIndex = 0, anchorRow = 0, anchorCol = n - 1)
        assertNotNull(result)
        result!!
        assertTrue(result.finishedCloth)
        assertTrue(result.state.isFinished)
        assertEquals(10, result.state.linesCleared)
        // Further placements are rejected once cloth is finished
        assertNull(SusunBatikEngine.placeBlock(result.state, trayIndex = 1, anchorRow = 1, anchorCol = 1))
    }

    @Test
    fun saveAndRestoreRoundTripsExactlyWithOrgJsonOnly() {
        val round = SusunBatikEngine.createRound(
            cloth = BatikClothCatalog.allCloths[4],
            boardSize = 8,
            seed = 2026L
        )
        val save = SusunBatikSave(
            finishedClothIds = setOf("kawung_klasik", "parang_klasik"),
            activeRound = round,
            hasPlayedOnce = true
        )
        val json = save.toJsonString()
        val restored = SusunBatikSave.fromJsonString(json)

        assertEquals(save, restored)
        assertEquals(SusunBatikSave(), SusunBatikSave.fromJsonString(""))
        assertEquals(SusunBatikSave(), SusunBatikSave.fromJsonString("{bad json"))
    }

    @Test
    fun simpleBotFinishes500RandomRoundsOnBothBoardSizesWithoutGettingStuck() {
        for (boardSize in listOf(SusunBatikEngine.BOARD_SIZE_PHONE, SusunBatikEngine.BOARD_SIZE_TABLET)) {
            for (roundIdx in 0 until 500) {
                val cloth = BatikClothCatalog.allCloths[roundIdx % BatikClothCatalog.allCloths.size]
                var state = SusunBatikEngine.createRound(
                    cloth = cloth,
                    boardSize = boardSize,
                    seed = 10_000L * boardSize + roundIdx
                )
                var guardMoves = 0
                while (!state.isFinished && guardMoves < 400) {
                    guardMoves++
                    val move = pickGreedyBotMove(state)
                    assertNotNull(
                        "Bot got stuck on board=$boardSize round=$roundIdx move=$guardMoves",
                        move
                    )
                    val (trayIdx, anchor) = move!!
                    val res = SusunBatikEngine.placeBlock(state, trayIdx, anchor.row, anchor.col)
                    assertNotNull("Valid bot move must succeed", res)
                    state = res!!.state
                }
                assertTrue(
                    "Round $roundIdx on ${boardSize}x$boardSize must finish at 10 lines (got ${state.linesCleared} in $guardMoves moves)",
                    state.isFinished
                )
            }
        }
    }

    private fun pickGreedyBotMove(state: SusunBatikRoundState): Pair<Int, GridCell>? {
        var bestScore = Int.MIN_VALUE
        var bestMove: Pair<Int, GridCell>? = null
        val n = state.boardSize

        state.tray.forEachIndexed { trayIdx, block ->
            if (block == null) return@forEachIndexed
            val maxR = n - block.shape.heightCells
            val maxC = n - block.shape.widthCells
            for (r in 0..maxR) {
                for (c in 0..maxC) {
                    if (!SusunBatikEngine.canPlace(state, block.shape, r, c)) continue
                    val (rows, cols) = SusunBatikEngine.previewCompletedLines(state, block.shape, r, c)
                    val lineBonus = (rows.size + cols.size) * 200
                    // Favor placing into already-populated rows/cols so lines complete briskly
                    var densityScore = 0
                    for (off in block.shape.offsets) {
                        val rr = r + off.row
                        val cc = c + off.col
                        for (k in 0 until n) {
                            if (state.cellAt(rr, k) != null) densityScore += 3
                            if (state.cellAt(k, cc) != null) densityScore += 3
                        }
                    }
                    val score = lineBonus + densityScore + block.shape.cellCount * 5
                    if (score > bestScore) {
                        bestScore = score
                        bestMove = trayIdx to GridCell(r, c)
                    }
                }
            }
        }
        return bestMove
    }
}
