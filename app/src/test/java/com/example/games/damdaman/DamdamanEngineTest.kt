package com.example.games.damdaman

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DamdamanEngineTest {

    @Test
    fun graphTopologyMatchesTraditionalDamdamanAndAlquerque() {
        val klasik = DamdamanEngine.graphFor(DamdamanBoardSize.KLASIK)
        assertEquals(37, klasik.nodes.size)
        assertEquals(12, klasik.nodes.count { it.isWing })
        assertEquals(25, klasik.nodes.count { !it.isWing })
        // Every edge is symmetric and undirected.
        for (edge in klasik.edges) {
            assertTrue(edge.b in klasik.neighbors[edge.a])
            assertTrue(edge.a in klasik.neighbors[edge.b])
        }
        // Center (2,2) connects to all 8 surrounding nodes.
        val center = klasik.nodes.first { it.row == 2 && it.col == 2 }
        assertEquals(8, klasik.neighbors[center.id].size)
        // Wing attachment (0,2) connects to 3 wing nodes + 5 grid neighbors = 8 edges.
        val topApex = klasik.nodes.first { it.row == 0 && it.col == 2 }
        assertEquals(8, klasik.neighbors[topApex.id].size)
        // Straight ray from (-2,0) jumps over (-1,1) directly to (0,2).
        val topLeftWing = klasik.nodes.first { it.row == -2 && it.col == 0 }
        val topMidWing = klasik.nodes.first { it.row == -1 && it.col == 1 }
        assertTrue(klasik.jumpsFrom[topLeftWing.id].any { it.over == topMidWing.id && it.to == topApex.id })

        val kecil = DamdamanEngine.graphFor(DamdamanBoardSize.KECIL)
        assertEquals(25, kecil.nodes.size)
        assertEquals(0, kecil.nodes.count { it.isWing })
        assertEquals(12, DamdamanEngine.createGame(DamdamanBoardSize.KECIL).remainingPieces(DamdamanPlayer.PEMAIN_1))
        assertEquals(12, DamdamanEngine.createGame(DamdamanBoardSize.KECIL).remainingPieces(DamdamanPlayer.PEMAIN_2))
    }

    @Test
    fun initialPlacementIsSymmetricAndConsistent() {
        for (size in DamdamanBoardSize.entries) {
            val game = DamdamanEngine.createGame(size)
            assertTrue(DamdamanEngine.isConsistent(game))
            assertEquals(size.piecesPerPlayer, game.remainingPieces(DamdamanPlayer.PEMAIN_1))
            assertEquals(size.piecesPerPlayer, game.remainingPieces(DamdamanPlayer.PEMAIN_2))
            assertEquals(0, game.capturedByP1)
            assertEquals(0, game.capturedByP2)
            assertTrue(DamdamanEngine.capturingPieceNodes(game).isEmpty())
            assertTrue(DamdamanEngine.legalMoves(game).isNotEmpty())
        }
    }

    @Test
    fun singleCaptureAndChainJumpWorkProperly() {
        val graph = DamdamanEngine.graphFor(DamdamanBoardSize.KECIL)
        fun id(r: Int, c: Int) = graph.nodes.first { it.row == r && it.col == c }.id

        val board = MutableList(25) { 0 }
        board[id(4, 0)] = DamdamanPlayer.PEMAIN_1.code
        board[id(3, 1)] = DamdamanPlayer.PEMAIN_2.code
        board[id(1, 3)] = DamdamanPlayer.PEMAIN_2.code
        val state = DamdamanState(
            boardSize = DamdamanBoardSize.KECIL,
            mode = DamdamanMode.LAWAN_HAHO,
            level = DamdamanLevel.MUDAH,
            board = board,
            currentTurn = DamdamanPlayer.PEMAIN_1,
            capturedByP1 = 10,
            capturedByP2 = 11
        )
        assertTrue(DamdamanEngine.isConsistent(state))

        // First jump: (4,0) over (3,1) to (2,2).
        val first = DamdamanEngine.applyMove(state, DamdamanMove(id(4, 0), id(2, 2), id(3, 1)))
        assertTrue(first.accepted)
        assertEquals(id(3, 1), first.capturedNode)
        assertTrue(first.canContinueChain)
        assertFalse(first.turnEnded)
        assertEquals(id(2, 2), first.state.chainPieceNode)
        assertEquals(1, first.state.chainCount)
        assertTrue(DamdamanEngine.isConsistent(first.state))

        // While in chain jump, only jumps from (2,2) are legal.
        val chainMoves = DamdamanEngine.legalMoves(first.state)
        assertEquals(listOf(DamdamanMove(id(2, 2), id(0, 4), id(1, 3))), chainMoves)

        // Second jump eliminates the last enemy piece and wins immediately!
        val second = DamdamanEngine.applyMove(first.state, chainMoves.first())
        assertTrue(second.accepted)
        assertTrue(second.state.isFinished)
        assertEquals(DamdamanWinner.PEMAIN_1, second.state.winner)
        assertEquals(2, second.comboCount)
        assertTrue(DamdamanEngine.isConsistent(second.state))
    }

    @Test
    fun playerCanStopChainJumpEarly() {
        val graph = DamdamanEngine.graphFor(DamdamanBoardSize.KECIL)
        fun id(r: Int, c: Int) = graph.nodes.first { it.row == r && it.col == c }.id

        val board = MutableList(25) { 0 }
        board[id(4, 0)] = 1
        board[id(3, 1)] = 2
        board[id(1, 3)] = 2
        board[id(0, 0)] = 2
        val state = DamdamanState(
            boardSize = DamdamanBoardSize.KECIL,
            mode = DamdamanMode.BERDUA,
            level = DamdamanLevel.MUDAH,
            board = board,
            currentTurn = DamdamanPlayer.PEMAIN_1,
            capturedByP1 = 9,
            capturedByP2 = 11
        )
        val jump = DamdamanEngine.applyMove(state, DamdamanMove(id(4, 0), id(2, 2), id(3, 1)))
        assertTrue(jump.canContinueChain)
        val stopped = DamdamanEngine.endChainJump(jump.state)
        assertTrue(stopped.accepted)
        assertTrue(stopped.turnEnded)
        assertFalse(stopped.state.inChainJump)
        assertEquals(DamdamanPlayer.PEMAIN_2, stopped.state.currentTurn)
    }

    @Test
    fun fiveHundredRandomGamesAllTerminateAndPreserveInvariants() {
        val rng = Random(42L)
        for (size in DamdamanBoardSize.entries) {
            repeat(250) { gameIndex ->
                var state = DamdamanEngine.createGame(size, seed = gameIndex.toLong())
                var safety = 0
                while (!state.isFinished && safety < 400) {
                    val legal = DamdamanEngine.legalMoves(state)
                    assertTrue("Game $size #$gameIndex stuck with no moves", legal.isNotEmpty())
                    val move = legal[rng.nextInt(legal.size)]
                    val res = DamdamanEngine.applyMove(state, move)
                    assertTrue(res.accepted)
                    assertTrue("Invariant failed at game $size #$gameIndex", DamdamanEngine.isConsistent(res.state))
                    state = res.state
                    safety++
                }
                assertTrue("Game $size #$gameIndex did not finish", state.isFinished)
            }
        }
    }

    @Test
    fun sulitBeatsMudahConsistentlyAndMudahFeelsFair() {
        var sulitWins = 0
        val total = 100
        for (i in 0 until total) {
            val sulitIsP1 = (i % 2 == 0)
            var state = DamdamanEngine.createGame(
                boardSize = DamdamanBoardSize.KECIL,
                mode = DamdamanMode.LAWAN_HAHO,
                level = DamdamanLevel.SULIT,
                seed = 1000L + i
            )
            var guard = 0
            while (!state.isFinished && guard < 300) {
                val lvl = if ((state.currentTurn == DamdamanPlayer.PEMAIN_1) == sulitIsP1) {
                    DamdamanLevel.SULIT
                } else {
                    DamdamanLevel.MUDAH
                }
                val move = DamdamanEngine.chooseAiMove(state, lvl)
                assertNotNull(move)
                state = DamdamanEngine.applyMove(state, move!!).state
                guard++
            }
            assertTrue(state.isFinished)
            val wonBySulit = (sulitIsP1 && state.winner == DamdamanWinner.PEMAIN_1) ||
                (!sulitIsP1 && state.winner == DamdamanWinner.PEMAIN_2)
            if (wonBySulit) sulitWins++
        }
        assertTrue("Expected Sulit to beat Mudah >75% on Kecil, got $sulitWins/$total", sulitWins > 75)
    }

    @Test
    fun saveAndRestoreMidGameAndCorruptedJsonAreSafe() {
        var game = DamdamanEngine.createGame(DamdamanBoardSize.KLASIK, DamdamanMode.BERDUA, DamdamanLevel.SEDANG, 99L)
        val firstMove = DamdamanEngine.legalMoves(game).first()
        game = DamdamanEngine.applyMove(game, firstMove).state

        val (unlocked, newSet) = DamdamanSave(
            lastMode = DamdamanMode.BERDUA,
            lastBoardSize = DamdamanBoardSize.KLASIK,
            lastLevel = DamdamanLevel.SEDANG,
            hintShown = true,
            activeGame = game
        ).unlockNextSet()
        assertEquals(DamdamanPieceSet.JATI_KREM, newSet)

        val equipped = unlocked.copy(selectedSetId = DamdamanPieceSet.JATI_KREM.id)
        val encoded = equipped.toJsonString()
        val restored = DamdamanSaveCodec.fromJson(encoded)
        assertEquals(DamdamanPieceSet.JATI_KREM, restored.selectedSet)
        assertEquals(DamdamanMode.BERDUA, restored.lastMode)
        assertTrue(restored.hintShown)
        assertNotNull(restored.activeGame)
        assertEquals(game.board, restored.activeGame?.board)
        assertEquals(game.currentTurn, restored.activeGame?.currentTurn)

        // Damaged / adversarial JSON never crashes and returns safe default.
        val corruptedSamples = listOf(
            null,
            "",
            "{bad json",
            """{"unlocked":["bogus"],"selected":"bogus","active":{"boardSize":"klasik","board":[1,2]}}""",
            """{"active":{"boardSize":"kecil","board":[9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9,9]}}"""
        )
        for (sample in corruptedSamples) {
            val safe = DamdamanSaveCodec.fromJson(sample)
            assertEquals(DamdamanPieceSet.BATU_GENTENG, safe.selectedSet)
            assertNull(safe.activeGame)
        }
    }
}
