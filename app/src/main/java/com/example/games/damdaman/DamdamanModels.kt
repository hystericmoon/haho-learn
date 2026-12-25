package com.example.games.damdaman

/** Traditional Indonesian Dam-daman board variants. */
enum class DamdamanBoardSize(
    val id: String,
    val label: String,
    val piecesPerPlayer: Int,
    val nodeCount: Int
) {
    /** Classic 37-point board: 5×5 Alquerque grid + 2 triangular gunungan wings (16 pieces each). */
    KLASIK(id = "klasik", label = "Klasik", piecesPerPlayer = 16, nodeCount = 37),

    /** Compact 25-point 5×5 Alquerque grid without wings (12 pieces each). */
    KECIL(id = "kecil", label = "Papan Kecil", piecesPerPlayer = 12, nodeCount = 25);

    companion object {
        fun fromId(id: String?): DamdamanBoardSize =
            entries.firstOrNull { it.id == id } ?: KLASIK
    }
}

enum class DamdamanMode(val id: String, val label: String) {
    LAWAN_HAHO(id = "haho", label = "Lawan Haho"),
    BERDUA(id = "berdua", label = "Berdua");

    companion object {
        fun fromId(id: String?): DamdamanMode =
            entries.firstOrNull { it.id == id } ?: LAWAN_HAHO
    }
}

enum class DamdamanLevel(val id: String, val label: String) {
    MUDAH(id = "mudah", label = "Mudah"),
    SEDANG(id = "sedang", label = "Sedang"),
    SULIT(id = "sulit", label = "Sulit");

    companion object {
        fun fromId(id: String?): DamdamanLevel =
            entries.firstOrNull { it.id == id } ?: MUDAH
    }
}

enum class DamdamanPlayer(val code: Int, val label: String) {
    /** Bottom player in portrait, left player in landscape (the child in Lawan Haho). */
    PEMAIN_1(code = 1, label = "Pemain 1"),

    /** Top player in portrait, right player in landscape (Haho in Lawan Haho). */
    PEMAIN_2(code = 2, label = "Pemain 2");

    fun opponent(): DamdamanPlayer = if (this == PEMAIN_1) PEMAIN_2 else PEMAIN_1

    companion object {
        fun fromCode(code: Int): DamdamanPlayer = if (code == 2) PEMAIN_2 else PEMAIN_1
    }
}

/** Six handmade clay/wood piece pairs. Every pair differs in both colour and shape/marking. */
enum class DamdamanPieceSet(
    val id: String,
    val displayName: String,
    val p1Shape: PieceShape,
    val p2Shape: PieceShape,
    val p1ColorHex: Long,
    val p2ColorHex: Long,
    val p1LipHex: Long,
    val p2LipHex: Long
) {
    BATU_GENTENG(
        id = "batu_genteng",
        displayName = "Batu & Genteng",
        p1Shape = PieceShape.CIRCLE,
        p2Shape = PieceShape.ROUNDED_SQUARE,
        p1ColorHex = 0xFF6B8599,
        p2ColorHex = 0xFFC96E47,
        p1LipHex = 0xFF475C6B,
        p2LipHex = 0xFF8F492C
    ),
    JATI_KREM(
        id = "jati_krem",
        displayName = "Jati & Krem",
        p1Shape = PieceShape.CIRCLE,
        p2Shape = PieceShape.OCTAGON,
        p1ColorHex = 0xFF7D5031,
        p2ColorHex = 0xFFEDE0C8,
        p1LipHex = 0xFF4F301C,
        p2LipHex = 0xFFB5A383
    ),
    SAGA_DAUN(
        id = "saga_daun",
        displayName = "Saga & Daun",
        p1Shape = PieceShape.CIRCLE,
        p2Shape = PieceShape.ROUNDED_SQUARE,
        p1ColorHex = 0xFFC84B45,
        p2ColorHex = 0xFF5C9461,
        p1LipHex = 0xFF8A2C28,
        p2LipHex = 0xFF3A643D
    ),
    KERANG_BIRU(
        id = "kerang_biru",
        displayName = "Kerang & Biru",
        p1Shape = PieceShape.OVAL_DOME,
        p2Shape = PieceShape.OCTAGON,
        p1ColorHex = 0xFFF2E6D0,
        p2ColorHex = 0xFF4A6BA8,
        p1LipHex = 0xFFB8A485,
        p2LipHex = 0xFF2D4573
    ),
    KACA_KUNING(
        id = "kaca_kuning",
        displayName = "Kaca & Kuning",
        p1Shape = PieceShape.CIRCLE,
        p2Shape = PieceShape.ROUNDED_SQUARE,
        p1ColorHex = 0xFF4DA388,
        p2ColorHex = 0xFFF0BE45,
        p1LipHex = 0xFF2F6E5A,
        p2LipHex = 0xFFB0841F
    ),
    EMAS_UNGU(
        id = "emas_ungu",
        displayName = "Emas & Ungu",
        p1Shape = PieceShape.OCTAGON,
        p2Shape = PieceShape.CIRCLE,
        p1ColorHex = 0xFFD9A93E,
        p2ColorHex = 0xFF8B6AA1,
        p1LipHex = 0xFF966E1E,
        p2LipHex = 0xFF5A406B
    );

    companion object {
        fun fromId(id: String?): DamdamanPieceSet =
            entries.firstOrNull { it.id == id } ?: BATU_GENTENG
    }
}

enum class PieceShape {
    CIRCLE,
    ROUNDED_SQUARE,
    OCTAGON,
    OVAL_DOME
}

enum class DamdamanSound {
    SELECT,
    MOVE,
    CAPTURE,
    CHAIN,
    FINISH,
    INVALID
}

enum class DamdamanWinner(val code: Int) {
    NONE(0),
    PEMAIN_1(1),
    PEMAIN_2(2),
    DRAW(3);

    companion object {
        fun fromCode(code: Int): DamdamanWinner =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

/** One intersection on the Dam-daman board in canonical vertical coordinates. */
data class DamdamanNode(
    val id: Int,
    /** Canonical row: -2..6 for Klasik, 0..4 for Kecil. Lower values are top (Pemain 2). */
    val row: Int,
    /** Canonical column: 0..4. */
    val col: Int,
    /** True when part of either triangular gunungan wing. */
    val isWing: Boolean
)

/** One undirected line segment connecting two adjacent board intersections. */
data class DamdamanEdge(val a: Int, val b: Int)

/** One possible straight jump: piece at [from] jumps over [over] onto [to]. */
data class DamdamanJumpDef(val from: Int, val over: Int, val to: Int)

/** Precomputed immutable board graph for a [DamdamanBoardSize]. */
data class DamdamanGraph(
    val boardSize: DamdamanBoardSize,
    val nodes: List<DamdamanNode>,
    val edges: List<DamdamanEdge>,
    val neighbors: List<List<Int>>,
    val jumpsFrom: List<List<DamdamanJumpDef>>,
    val minRow: Int,
    val maxRow: Int,
    val minCol: Int,
    val maxCol: Int
)

/** Single step or single capture hop chosen by a player or AI. */
data class DamdamanMove(
    val from: Int,
    val to: Int,
    /** Node id of the jumped opponent piece, or -1 for a non-capturing step. */
    val captured: Int = -1
) {
    val isCapture: Boolean get() = captured >= 0
}

/** Pure immutable game snapshot. */
data class DamdamanState(
    val boardSize: DamdamanBoardSize,
    val mode: DamdamanMode,
    val level: DamdamanLevel,
    /** Node occupant codes: 0 = empty, 1 = PEMAIN_1, 2 = PEMAIN_2. Length == boardSize.nodeCount. */
    val board: List<Int>,
    val currentTurn: DamdamanPlayer = DamdamanPlayer.PEMAIN_1,
    /** If >= 0, this player is mid-way through a multi-jump chain with this piece. */
    val chainPieceNode: Int = -1,
    /** Opponent nodes already captured in the active chain (visual & turn combo counter). */
    val chainCount: Int = 0,
    val movesSinceCapture: Int = 0,
    val totalPlies: Int = 0,
    val capturedByP1: Int = 0,
    val capturedByP2: Int = 0,
    val firstMoveMade: Boolean = false,
    val winner: DamdamanWinner = DamdamanWinner.NONE,
    val endReason: String = "",
    val lastFrom: Int = -1,
    val lastTo: Int = -1,
    val lastCaptured: Int = -1,
    val seed: Long = 1L
) {
    val isFinished: Boolean get() = winner != DamdamanWinner.NONE
    val inChainJump: Boolean get() = chainPieceNode >= 0 && !isFinished

    fun remainingPieces(player: DamdamanPlayer): Int = board.count { it == player.code }
}

/** Returned by [DamdamanEngine.applyMove] / [DamdamanEngine.endChainJump]. */
data class DamdamanStepResult(
    val state: DamdamanState,
    val accepted: Boolean,
    val capturedNode: Int = -1,
    val turnEnded: Boolean = false,
    val canContinueChain: Boolean = false,
    val comboCount: Int = 0
)

/** Persistent state for one child's Dam-daman progress and preferences. */
data class DamdamanSave(
    val unlockedSets: Set<String> = setOf(DamdamanPieceSet.BATU_GENTENG.id),
    val selectedSetId: String = DamdamanPieceSet.BATU_GENTENG.id,
    val lastMode: DamdamanMode = DamdamanMode.LAWAN_HAHO,
    val lastBoardSize: DamdamanBoardSize = DamdamanBoardSize.KLASIK,
    val lastLevel: DamdamanLevel = DamdamanLevel.MUDAH,
    val hintShown: Boolean = false,
    val gamesFinished: Int = 0,
    val activeGame: DamdamanState? = null
) {
    val selectedSet: DamdamanPieceSet
        get() = DamdamanPieceSet.fromId(selectedSetId).takeIf { it.id in unlockedSets }
            ?: DamdamanPieceSet.BATU_GENTENG

    companion object
}
