package com.example.games.damdaman

import kotlin.random.Random

/**
 * Pure Kotlin deterministic engine for traditional Indonesian Dam-daman (Damdas 16 Batu / Alquerque).
 * Zero Android or Compose imports so rules, AI strength, termination, and invariants are unit-testable.
 */
object DamdamanEngine {

    const val MAX_PLIES_WITHOUT_CAPTURE = 40
    const val MAX_TOTAL_PLIES = 160

    private val klasikGraph: DamdamanGraph by lazy { buildGraph(DamdamanBoardSize.KLASIK) }
    private val kecilGraph: DamdamanGraph by lazy { buildGraph(DamdamanBoardSize.KECIL) }

    fun graphFor(size: DamdamanBoardSize): DamdamanGraph = when (size) {
        DamdamanBoardSize.KLASIK -> klasikGraph
        DamdamanBoardSize.KECIL -> kecilGraph
    }

    /** Builds the exact traditional Dam-daman intersection graph and collinear jump table. */
    private fun buildGraph(size: DamdamanBoardSize): DamdamanGraph {
        val coordToNode = LinkedHashMap<Pair<Int, Int>, DamdamanNode>()
        var nextId = 0

        fun addNode(row: Int, col: Int, isWing: Boolean): Int {
            val key = row to col
            val existing = coordToNode[key]
            if (existing != null) return existing.id
            val node = DamdamanNode(id = nextId++, row = row, col = col, isWing = isWing)
            coordToNode[key] = node
            return node.id
        }

        val edgeSet = LinkedHashSet<Pair<Int, Int>>()
        fun addEdgeByCoord(r1: Int, c1: Int, r2: Int, c2: Int) {
            val a = coordToNode[r1 to c1]?.id ?: return
            val b = coordToNode[r2 to c2]?.id ?: return
            if (a == b) return
            val pair = if (a < b) a to b else b to a
            edgeSet.add(pair)
        }

        // Top gunungan wing (Klasik only): 6 nodes fanning from (0,2).
        if (size == DamdamanBoardSize.KLASIK) {
            addNode(-2, 0, isWing = true)
            addNode(-2, 2, isWing = true)
            addNode(-2, 4, isWing = true)
            addNode(-1, 1, isWing = true)
            addNode(-1, 2, isWing = true)
            addNode(-1, 3, isWing = true)
        }

        // Core 5x5 Alquerque grid: 25 nodes.
        for (r in 0..4) {
            for (c in 0..4) {
                addNode(r, c, isWing = false)
            }
        }

        // Bottom gunungan wing (Klasik only): 6 nodes fanning from (4,2).
        if (size == DamdamanBoardSize.KLASIK) {
            addNode(5, 1, isWing = true)
            addNode(5, 2, isWing = true)
            addNode(5, 3, isWing = true)
            addNode(6, 0, isWing = true)
            addNode(6, 2, isWing = true)
            addNode(6, 4, isWing = true)
        }

        // Core orthogonal edges.
        for (r in 0..4) {
            for (c in 0..4) {
                if (c < 4) addEdgeByCoord(r, c, r, c + 1)
                if (r < 4) addEdgeByCoord(r, c, r + 1, c)
            }
        }

        // Core alternating 45-degree diagonal edges (classic Alquerque lattice).
        for (r in 0..4) {
            for (c in 0..4) {
                if ((r + c) % 2 == 0) {
                    if (r < 4 && c < 4) addEdgeByCoord(r, c, r + 1, c + 1)
                    if (r < 4 && c > 0) addEdgeByCoord(r, c, r + 1, c - 1)
                }
            }
        }

        // Wing edges connected straight into (0,2) and (4,2).
        if (size == DamdamanBoardSize.KLASIK) {
            // Top wing rays
            addEdgeByCoord(-2, 0, -1, 1)
            addEdgeByCoord(-1, 1, 0, 2)
            addEdgeByCoord(-2, 2, -1, 2)
            addEdgeByCoord(-1, 2, 0, 2)
            addEdgeByCoord(-2, 4, -1, 3)
            addEdgeByCoord(-1, 3, 0, 2)
            // Top wing crossbars
            addEdgeByCoord(-2, 0, -2, 2)
            addEdgeByCoord(-2, 2, -2, 4)
            addEdgeByCoord(-1, 1, -1, 2)
            addEdgeByCoord(-1, 2, -1, 3)

            // Bottom wing rays
            addEdgeByCoord(4, 2, 5, 1)
            addEdgeByCoord(5, 1, 6, 0)
            addEdgeByCoord(4, 2, 5, 2)
            addEdgeByCoord(5, 2, 6, 2)
            addEdgeByCoord(4, 2, 5, 3)
            addEdgeByCoord(5, 3, 6, 4)
            // Bottom wing crossbars
            addEdgeByCoord(5, 1, 5, 2)
            addEdgeByCoord(5, 2, 5, 3)
            addEdgeByCoord(6, 0, 6, 2)
            addEdgeByCoord(6, 2, 6, 4)
        }

        val nodes = coordToNode.values.sortedBy { it.id }
        val edges = edgeSet.map { (a, b) -> DamdamanEdge(a, b) }
        val neighborSets = List(nodes.size) { mutableListOf<Int>() }
        for (edge in edges) {
            neighborSets[edge.a].add(edge.b)
            neighborSets[edge.b].add(edge.a)
        }
        val neighbors = neighborSets.map { it.sorted() }

        // Precompute exact collinear jumps: (from -> over -> to) along two consecutive edges
        // pointing in the exact same direction vector.
        val jumpsFrom = List(nodes.size) { mutableListOf<DamdamanJumpDef>() }
        for (fromNode in nodes) {
            val from = fromNode.id
            for (over in neighbors[from]) {
                val overNode = nodes[over]
                val dr1 = overNode.row - fromNode.row
                val dc1 = overNode.col - fromNode.col
                for (to in neighbors[over]) {
                    if (to == from) continue
                    val toNode = nodes[to]
                    val dr2 = toNode.row - overNode.row
                    val dc2 = toNode.col - overNode.col
                    val cross = dr1 * dc2 - dc1 * dr2
                    val dot = dr1 * dr2 + dc1 * dc2
                    if (cross == 0 && dot > 0) {
                        jumpsFrom[from].add(DamdamanJumpDef(from = from, over = over, to = to))
                    }
                }
            }
        }

        return DamdamanGraph(
            boardSize = size,
            nodes = nodes,
            edges = edges,
            neighbors = neighbors,
            jumpsFrom = jumpsFrom,
            minRow = nodes.minOf { it.row },
            maxRow = nodes.maxOf { it.row },
            minCol = nodes.minOf { it.col },
            maxCol = nodes.maxOf { it.col }
        )
    }

    /** Creates a fresh starting game with symmetric piece placement. */
    fun createGame(
        boardSize: DamdamanBoardSize = DamdamanBoardSize.KLASIK,
        mode: DamdamanMode = DamdamanMode.LAWAN_HAHO,
        level: DamdamanLevel = DamdamanLevel.MUDAH,
        seed: Long = 1L
    ): DamdamanState {
        val graph = graphFor(boardSize)
        val board = MutableList(graph.nodes.size) { 0 }
        for (node in graph.nodes) {
            val occupant = when (boardSize) {
                DamdamanBoardSize.KLASIK -> when {
                    node.row <= 1 -> DamdamanPlayer.PEMAIN_2.code
                    node.row >= 3 -> DamdamanPlayer.PEMAIN_1.code
                    else -> 0
                }
                DamdamanBoardSize.KECIL -> when {
                    node.row <= 1 -> DamdamanPlayer.PEMAIN_2.code
                    node.row == 2 && node.col >= 3 -> DamdamanPlayer.PEMAIN_2.code
                    node.row == 2 && node.col <= 1 -> DamdamanPlayer.PEMAIN_1.code
                    node.row >= 3 -> DamdamanPlayer.PEMAIN_1.code
                    else -> 0 // Only center (2,2) starts empty.
                }
            }
            board[node.id] = occupant
        }
        return DamdamanState(
            boardSize = boardSize,
            mode = mode,
            level = level,
            board = board,
            currentTurn = DamdamanPlayer.PEMAIN_1,
            seed = seed
        )
    }

    /** Returns all legal capture jumps starting from [node] for the current occupant. */
    fun captureMovesFrom(state: DamdamanState, node: Int): List<DamdamanMove> {
        if (state.isFinished || node !in state.board.indices) return emptyList()
        val owner = state.board[node]
        if (owner != state.currentTurn.code) return emptyList()
        val opponent = state.currentTurn.opponent().code
        val graph = graphFor(state.boardSize)
        return graph.jumpsFrom[node].mapNotNull { jump ->
            if (state.board[jump.over] == opponent && state.board[jump.to] == 0) {
                DamdamanMove(from = jump.from, to = jump.to, captured = jump.over)
            } else {
                null
            }
        }
    }

    /** Returns all legal non-capturing single steps from [node]. */
    fun stepMovesFrom(state: DamdamanState, node: Int): List<DamdamanMove> {
        if (state.isFinished || state.inChainJump || node !in state.board.indices) return emptyList()
        if (state.board[node] != state.currentTurn.code) return emptyList()
        val graph = graphFor(state.boardSize)
        return graph.neighbors[node].mapNotNull { next ->
            if (state.board[next] == 0) DamdamanMove(from = node, to = next) else null
        }
    }

    /** All legal moves from [node] respecting an active chain jump if one is in progress. */
    fun legalMovesFrom(state: DamdamanState, node: Int): List<DamdamanMove> {
        if (state.isFinished) return emptyList()
        if (state.inChainJump) {
            return if (node == state.chainPieceNode) captureMovesFrom(state, node) else emptyList()
        }
        return captureMovesFrom(state, node) + stepMovesFrom(state, node)
    }

    /** All legal moves for the current player across the entire board. */
    fun legalMoves(state: DamdamanState): List<DamdamanMove> {
        if (state.isFinished) return emptyList()
        if (state.inChainJump) {
            return captureMovesFrom(state, state.chainPieceNode)
        }
        val moves = mutableListOf<DamdamanMove>()
        for (i in state.board.indices) {
            if (state.board[i] == state.currentTurn.code) {
                moves.addAll(captureMovesFrom(state, i))
                moves.addAll(stepMovesFrom(state, i))
            }
        }
        return moves
    }

    /** Returns nodes belonging to the active player that currently have at least one capture jump. */
    fun capturingPieceNodes(state: DamdamanState): Set<Int> {
        if (state.isFinished) return emptySet()
        if (state.inChainJump) {
            return if (captureMovesFrom(state, state.chainPieceNode).isNotEmpty()) {
                setOf(state.chainPieceNode)
            } else {
                emptySet()
            }
        }
        val result = mutableSetOf<Int>()
        for (i in state.board.indices) {
            if (state.board[i] == state.currentTurn.code && captureMovesFrom(state, i).isNotEmpty()) {
                result.add(i)
            }
        }
        return result
    }

    /** True if the active player has any legal move from any piece. */
    fun hasAnyMove(state: DamdamanState, player: DamdamanPlayer): Boolean {
        val probe = if (state.currentTurn == player && !state.inChainJump) {
            state
        } else {
            state.copy(currentTurn = player, chainPieceNode = -1, chainCount = 0)
        }
        val graph = graphFor(state.boardSize)
        val opp = player.opponent().code
        for (i in probe.board.indices) {
            if (probe.board[i] != player.code) continue
            for (next in graph.neighbors[i]) {
                if (probe.board[next] == 0) return true
            }
            for (jump in graph.jumpsFrom[i]) {
                if (probe.board[jump.over] == opp && probe.board[jump.to] == 0) return true
            }
        }
        return false
    }

    /** Applies one single step or one jump hop. Updates chain jump and end-of-game checks cleanly. */
    fun applyMove(state: DamdamanState, move: DamdamanMove): DamdamanStepResult {
        if (state.isFinished) return DamdamanStepResult(state, accepted = false)
        val legal = legalMovesFrom(state, move.from).firstOrNull {
            it.to == move.to && it.captured == move.captured
        } ?: return DamdamanStepResult(state, accepted = false)

        val nextBoard = state.board.toMutableList()
        val mover = state.currentTurn
        nextBoard[legal.from] = 0
        nextBoard[legal.to] = mover.code

        val nextP1Cap: Int
        val nextP2Cap: Int
        val nextMovesSinceCapture: Int
        val nextChainCount: Int
        if (legal.isCapture) {
            nextBoard[legal.captured] = 0
            if (mover == DamdamanPlayer.PEMAIN_1) {
                nextP1Cap = state.capturedByP1 + 1
                nextP2Cap = state.capturedByP2
            } else {
                nextP1Cap = state.capturedByP1
                nextP2Cap = state.capturedByP2 + 1
            }
            nextMovesSinceCapture = 0
            nextChainCount = state.chainCount + 1
        } else {
            nextP1Cap = state.capturedByP1
            nextP2Cap = state.capturedByP2
            nextMovesSinceCapture = state.movesSinceCapture + 1
            nextChainCount = 0
        }

        val afterStep = state.copy(
            board = nextBoard,
            capturedByP1 = nextP1Cap,
            capturedByP2 = nextP2Cap,
            movesSinceCapture = nextMovesSinceCapture,
            chainCount = nextChainCount,
            firstMoveMade = true,
            lastFrom = legal.from,
            lastTo = legal.to,
            lastCaptured = legal.captured
        )

        // Check immediate elimination win before continuing chain.
        val oppCount = nextBoard.count { it == mover.opponent().code }
        if (oppCount == 0) {
            val won = afterStep.copy(
                chainPieceNode = -1,
                totalPlies = state.totalPlies + 1,
                winner = if (mover == DamdamanPlayer.PEMAIN_1) DamdamanWinner.PEMAIN_1 else DamdamanWinner.PEMAIN_2,
                endReason = "all_captured"
            )
            return DamdamanStepResult(
                state = won,
                accepted = true,
                capturedNode = legal.captured,
                turnEnded = true,
                comboCount = nextChainCount
            )
        }

        // If this was a capture and the same piece can immediately jump again, keep turn!
        if (legal.isCapture) {
            val nextJumps = captureMovesFrom(
                afterStep.copy(chainPieceNode = legal.to),
                legal.to
            )
            if (nextJumps.isNotEmpty()) {
                return DamdamanStepResult(
                    state = afterStep.copy(chainPieceNode = legal.to),
                    accepted = true,
                    capturedNode = legal.captured,
                    turnEnded = false,
                    canContinueChain = true,
                    comboCount = nextChainCount
                )
            }
        }

        val switched = finishTurn(afterStep)
        return DamdamanStepResult(
            state = switched,
            accepted = true,
            capturedNode = legal.captured,
            turnEnded = true,
            canContinueChain = false,
            comboCount = nextChainCount
        )
    }

    /** Allows a player to gently stop an active multi-jump chain and hand over the turn. */
    fun endChainJump(state: DamdamanState): DamdamanStepResult {
        if (!state.inChainJump) return DamdamanStepResult(state, accepted = false)
        val switched = finishTurn(state.copy(chainPieceNode = -1, chainCount = 0))
        return DamdamanStepResult(state = switched, accepted = true, turnEnded = true)
    }

    private fun finishTurn(state: DamdamanState): DamdamanState {
        val nextPlies = state.totalPlies + 1
        val nextPlayer = state.currentTurn.opponent()
        val base = state.copy(
            currentTurn = nextPlayer,
            chainPieceNode = -1,
            chainCount = 0,
            totalPlies = nextPlies
        )

        val p1Count = base.remainingPieces(DamdamanPlayer.PEMAIN_1)
        val p2Count = base.remainingPieces(DamdamanPlayer.PEMAIN_2)

        if (p1Count == 0) {
            return base.copy(winner = DamdamanWinner.PEMAIN_2, endReason = "all_captured")
        }
        if (p2Count == 0) {
            return base.copy(winner = DamdamanWinner.PEMAIN_1, endReason = "all_captured")
        }
        if (!hasAnyMove(base, nextPlayer)) {
            return base.copy(
                winner = if (nextPlayer == DamdamanPlayer.PEMAIN_1) {
                    DamdamanWinner.PEMAIN_2
                } else {
                    DamdamanWinner.PEMAIN_1
                },
                endReason = "no_moves"
            )
        }
        if (base.movesSinceCapture >= MAX_PLIES_WITHOUT_CAPTURE || nextPlies >= MAX_TOTAL_PLIES) {
            val winner = when {
                p1Count > p2Count -> DamdamanWinner.PEMAIN_1
                p2Count > p1Count -> DamdamanWinner.PEMAIN_2
                else -> DamdamanWinner.DRAW
            }
            return base.copy(
                winner = winner,
                endReason = if (base.movesSinceCapture >= MAX_PLIES_WITHOUT_CAPTURE) "calm_limit" else "max_plies"
            )
        }
        return base
    }

    /**
     * Picks one deterministic move for [state.currentTurn] at [level].
     * Never cheats and obeys the exact same rules as human players.
     */
    fun chooseAiMove(
        state: DamdamanState,
        level: DamdamanLevel = state.level,
        rng: Random = Random(state.seed xor (state.totalPlies.toLong() * 31L + state.chainCount * 7L))
    ): DamdamanMove? {
        val moves = legalMoves(state)
        if (moves.isEmpty()) return null
        if (moves.size == 1) return moves.first()

        val captures = moves.filter { it.isCapture }
        return when (level) {
            DamdamanLevel.MUDAH -> {
                // Gentle: mostly random, picks a capture ~35% of the time when offered.
                if (captures.isNotEmpty() && rng.nextInt(100) < 35) {
                    captures[rng.nextInt(captures.size)]
                } else {
                    moves[rng.nextInt(moves.size)]
                }
            }
            DamdamanLevel.SEDANG -> {
                if (captures.isNotEmpty()) {
                    captures.maxByOrNull { chainGain(state, it, maxDepth = 4) }
                } else if (rng.nextInt(100) < 70) {
                    val scored = moves.map { it to evaluateMove(state, it, lookaheadDepth = 2) }
                    val best = scored.maxOf { it.second }
                    val top = scored.filter { it.second == best }
                    top[rng.nextInt(top.size)].first
                } else {
                    moves[rng.nextInt(moves.size)]
                }
            }
            DamdamanLevel.SULIT -> {
                val scored = moves.map { move ->
                    val tie = rng.nextInt(100) / 10_000.0
                    move to (evaluateMove(state, move, lookaheadDepth = 4) + tie)
                }
                scored.maxByOrNull { it.second }?.first ?: moves.first()
            }
        }
    }

    /** Estimates total pieces captured if starting with [firstMove] along the best greedy chain. */
    private fun chainGain(state: DamdamanState, firstMove: DamdamanMove, maxDepth: Int): Int {
        if (!firstMove.isCapture) return 0
        val step = applyMove(state, firstMove)
        if (!step.accepted) return 0
        if (!step.canContinueChain || maxDepth <= 1) return 1
        val nextCaptures = captureMovesFrom(step.state, step.state.chainPieceNode)
        val extra = nextCaptures.maxOfOrNull { chainGain(step.state, it, maxDepth - 1) } ?: 0
        return 1 + extra
    }

    /** Deterministic positional + tactical evaluation for the moving player. */
    private fun evaluateMove(state: DamdamanState, move: DamdamanMove, lookaheadDepth: Int): Double {
        val graph = graphFor(state.boardSize)
        val mover = state.currentTurn
        val after = applyMove(state, move)
        if (!after.accepted) return -9999.0

        val next = after.state
        if (next.winner == (if (mover == DamdamanPlayer.PEMAIN_1) DamdamanWinner.PEMAIN_1 else DamdamanWinner.PEMAIN_2)) {
            return 10_000.0
        }
        if (next.winner == DamdamanWinner.DRAW) return 0.0

        // Immediate reward for multi-jump chains.
        var score = 0.0
        if (move.isCapture) {
            val gain = chainGain(state, move, maxDepth = lookaheadDepth)
            score += gain * 120.0
        }

        // If chain continues, value the immediate next capture potential highly.
        if (after.canContinueChain) {
            val followJumps = captureMovesFrom(next, next.chainPieceNode).size
            return score + 80.0 + followJumps * 20.0
        }

        // Material difference.
        val myCount = next.remainingPieces(mover)
        val oppCount = next.remainingPieces(mover.opponent())
        score += (myCount - oppCount) * 60.0

        // Opponent's best immediate capture chain penalty (avoid hanging pieces!).
        val oppCaptures = capturingPieceNodes(next)
        if (oppCaptures.isNotEmpty()) {
            var worstOppGain = 0
            for (n in oppCaptures) {
                for (cm in captureMovesFrom(next, n)) {
                    val g = chainGain(next, cm, maxDepth = 4)
                    if (g > worstOppGain) worstOppGain = g
                }
            }
            score -= worstOppGain * 110.0
        }

        // Subtle center control & mobility preference so Haho plays lively, purposeful Dam-daman.
        val centerRow = (graph.minRow + graph.maxRow) / 2.0
        val centerCol = (graph.minCol + graph.maxCol) / 2.0
        val toNode = graph.nodes[move.to]
        val fromNode = graph.nodes[move.from]
        val oldDist = kotlin.math.abs(fromNode.row - centerRow) + kotlin.math.abs(fromNode.col - centerCol)
        val newDist = kotlin.math.abs(toNode.row - centerRow) + kotlin.math.abs(toNode.col - centerCol)
        score += (oldDist - newDist) * 3.0
        score += graph.neighbors[move.to].size * 1.4

        // Encourage leaving wings and advancing slightly into the 5x5 core.
        if (fromNode.isWing && !toNode.isWing) score += 6.0
        return score
    }

    /** Picks the single best hint move for the gentle fingertip dot on a child's first turn. */
    fun hintMove(state: DamdamanState): DamdamanMove? {
        if (state.isFinished) return null
        val captures = legalMoves(state).filter { it.isCapture }
        if (captures.isNotEmpty()) {
            return captures.maxByOrNull { chainGain(state, it, maxDepth = 3) }
        }
        return chooseAiMove(state, DamdamanLevel.SULIT, Random(7L))
    }

    /** Verifies invariants: board size valid, piece counts match initial minus captures. */
    fun isConsistent(state: DamdamanState): Boolean {
        if (state.board.size != state.boardSize.nodeCount) return false
        if (state.board.any { it != 0 && it != 1 && it != 2 }) return false
        val p1 = state.remainingPieces(DamdamanPlayer.PEMAIN_1)
        val p2 = state.remainingPieces(DamdamanPlayer.PEMAIN_2)
        val max = state.boardSize.piecesPerPlayer
        return p1 + state.capturedByP2 == max && p2 + state.capturedByP1 == max
    }
}
