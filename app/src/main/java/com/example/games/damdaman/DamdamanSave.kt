package com.example.games.damdaman

import org.json.JSONArray
import org.json.JSONObject

/**
 * Resilient `org.json` serialization for [DamdamanSave].
 * Any damaged, partial, or unexpected JSON safely falls back to a clean default save.
 */
object DamdamanSaveCodec {
    private const val VERSION = 1

    fun toJson(save: DamdamanSave): String {
        val root = JSONObject()
        root.put("v", VERSION)
        val unlocked = JSONArray()
        save.unlockedSets
            .filter { id -> DamdamanPieceSet.entries.any { it.id == id } }
            .ifEmpty { listOf(DamdamanPieceSet.BATU_GENTENG.id) }
            .forEach { unlocked.put(it) }
        root.put("unlocked", unlocked)
        root.put("selected", save.selectedSet.id)
        root.put("mode", save.lastMode.id)
        root.put("boardSize", save.lastBoardSize.id)
        root.put("level", save.lastLevel.id)
        root.put("hintShown", save.hintShown)
        root.put("gamesFinished", save.gamesFinished.coerceAtLeast(0))
        val active = save.activeGame
        if (active != null && !active.isFinished && DamdamanEngine.isConsistent(active)) {
            root.put("active", encodeGame(active))
        }
        return root.toString()
    }

    fun fromJson(raw: String?): DamdamanSave {
        if (raw.isNullOrBlank()) return DamdamanSave()
        return runCatching {
            val root = JSONObject(raw)
            val validSetIds = DamdamanPieceSet.entries.map { it.id }.toSet()
            val unlocked = mutableSetOf(DamdamanPieceSet.BATU_GENTENG.id)
            val arr = root.optJSONArray("unlocked")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id in validSetIds) unlocked.add(id)
                }
            }
            val selectedRaw = root.optString("selected", DamdamanPieceSet.BATU_GENTENG.id)
            val selected = if (selectedRaw in unlocked) selectedRaw else DamdamanPieceSet.BATU_GENTENG.id
            val mode = DamdamanMode.fromId(root.optString("mode"))
            val boardSize = DamdamanBoardSize.fromId(root.optString("boardSize"))
            val level = DamdamanLevel.fromId(root.optString("level"))
            val hintShown = root.optBoolean("hintShown", false)
            val gamesFinished = root.optInt("gamesFinished", 0).coerceAtLeast(0)
            val activeObj = root.optJSONObject("active")
            val activeGame = activeObj?.let { decodeGame(it) }
                ?.takeIf { !it.isFinished && DamdamanEngine.isConsistent(it) }
            DamdamanSave(
                unlockedSets = unlocked,
                selectedSetId = selected,
                lastMode = mode,
                lastBoardSize = boardSize,
                lastLevel = level,
                hintShown = hintShown,
                gamesFinished = gamesFinished,
                activeGame = activeGame
            )
        }.getOrDefault(DamdamanSave())
    }

    private fun encodeGame(state: DamdamanState): JSONObject {
        val obj = JSONObject()
        obj.put("boardSize", state.boardSize.id)
        obj.put("mode", state.mode.id)
        obj.put("level", state.level.id)
        val boardArr = JSONArray()
        state.board.forEach { boardArr.put(it) }
        obj.put("board", boardArr)
        obj.put("turn", state.currentTurn.code)
        obj.put("chainNode", state.chainPieceNode)
        obj.put("chainCount", state.chainCount)
        obj.put("noCap", state.movesSinceCapture)
        obj.put("plies", state.totalPlies)
        obj.put("capP1", state.capturedByP1)
        obj.put("capP2", state.capturedByP2)
        obj.put("firstMoved", state.firstMoveMade)
        obj.put("winner", state.winner.code)
        obj.put("endReason", state.endReason)
        obj.put("lastFrom", state.lastFrom)
        obj.put("lastTo", state.lastTo)
        obj.put("lastCap", state.lastCaptured)
        obj.put("seed", state.seed)
        return obj
    }

    private fun decodeGame(obj: JSONObject): DamdamanState? {
        val boardSize = DamdamanBoardSize.fromId(obj.optString("boardSize"))
        val boardArr = obj.optJSONArray("board") ?: return null
        if (boardArr.length() != boardSize.nodeCount) return null
        val board = List(boardArr.length()) { i ->
            val v = boardArr.optInt(i, -1)
            if (v !in 0..2) return null
            v
        }
        val turn = DamdamanPlayer.fromCode(obj.optInt("turn", 1))
        val chainNodeRaw = obj.optInt("chainNode", -1)
        val chainNode = if (chainNodeRaw in board.indices && board[chainNodeRaw] == turn.code) {
            chainNodeRaw
        } else {
            -1
        }
        val state = DamdamanState(
            boardSize = boardSize,
            mode = DamdamanMode.fromId(obj.optString("mode")),
            level = DamdamanLevel.fromId(obj.optString("level")),
            board = board,
            currentTurn = turn,
            chainPieceNode = chainNode,
            chainCount = if (chainNode >= 0) obj.optInt("chainCount", 0).coerceAtLeast(0) else 0,
            movesSinceCapture = obj.optInt("noCap", 0).coerceAtLeast(0),
            totalPlies = obj.optInt("plies", 0).coerceAtLeast(0),
            capturedByP1 = obj.optInt("capP1", 0).coerceAtLeast(0),
            capturedByP2 = obj.optInt("capP2", 0).coerceAtLeast(0),
            firstMoveMade = obj.optBoolean("firstMoved", false),
            winner = DamdamanWinner.fromCode(obj.optInt("winner", 0)),
            endReason = obj.optString("endReason", ""),
            lastFrom = obj.optInt("lastFrom", -1).takeIf { it in board.indices } ?: -1,
            lastTo = obj.optInt("lastTo", -1).takeIf { it in board.indices } ?: -1,
            lastCaptured = obj.optInt("lastCap", -1).takeIf { it in board.indices } ?: -1,
            seed = obj.optLong("seed", 1L)
        )
        // If chain node has no legal follow-up jump, clear chain cleanly instead of trapping the player.
        return if (state.chainPieceNode >= 0 && DamdamanEngine.captureMovesFrom(state, state.chainPieceNode).isEmpty()) {
            state.copy(chainPieceNode = -1, chainCount = 0)
        } else {
            state
        }
    }
}

fun DamdamanSave.toJsonString(): String = DamdamanSaveCodec.toJson(this)

fun DamdamanSave.Companion.fromJsonString(raw: String?): DamdamanSave = DamdamanSaveCodec.fromJson(raw)

/** Adds Companion support cleanly while keeping DamdamanSave a pure data class. */
fun DamdamanSave.unlockNextSet(): Pair<DamdamanSave, DamdamanPieceSet?> {
    val locked = DamdamanPieceSet.entries.firstOrNull { it.id !in unlockedSets }
    return if (locked != null) {
        copy(
            unlockedSets = unlockedSets + locked.id,
            gamesFinished = gamesFinished + 1
        ) to locked
    } else {
        copy(gamesFinished = gamesFinished + 1) to null
    }
}
