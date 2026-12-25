package com.example.games.congklak

/** Sound events emitted by [CongklakGame] for the host to play. */
enum class CongklakSound {
    SCOOP,
    DROP,
    STORE,
    CAPTURE,
    FINISH
}

/** The two sides of the Congklak board. */
enum class CongklakPlayer(val id: String) {
    PLAYER_1("p1"),
    PLAYER_2("p2");

    fun opponent(): CongklakPlayer = when (this) {
        PLAYER_1 -> PLAYER_2
        PLAYER_2 -> PLAYER_1
    }

    companion object {
        fun fromId(id: String?): CongklakPlayer? = entries.firstOrNull { it.id == id }
    }
}

/** Play modes supported by Congklak. */
enum class CongklakMode(val id: String) {
    VS_HAHO("haho"),
    TWO_PLAYER("berdua");

    companion object {
        fun fromId(id: String?): CongklakMode? = entries.firstOrNull { it.id == id }
    }
}

/** Two traditional board sizes. Default is [SMALL]. */
enum class CongklakBoardSize(
    val id: String,
    val holesPerSide: Int,
    val initialSeedsPerHole: Int
) {
    SMALL(id = "kecil", holesPerSide = 5, initialSeedsPerHole = 4),
    LARGE(id = "besar", holesPerSide = 7, initialSeedsPerHole = 7);

    val totalPits: Int get() = holesPerSide * 2 + 2
    val totalSeeds: Int get() = holesPerSide * 2 * initialSeedsPerHole
    val player1StoreIndex: Int get() = holesPerSide
    val player2StoreIndex: Int get() = holesPerSide * 2 + 1

    fun storeIndexOf(player: CongklakPlayer): Int = when (player) {
        CongklakPlayer.PLAYER_1 -> player1StoreIndex
        CongklakPlayer.PLAYER_2 -> player2StoreIndex
    }

    fun holeRangeOf(player: CongklakPlayer): IntRange = when (player) {
        CongklakPlayer.PLAYER_1 -> 0 until holesPerSide
        CongklakPlayer.PLAYER_2 -> (holesPerSide + 1)..(holesPerSide * 2)
    }

    fun isStore(pitIndex: Int): Boolean =
        pitIndex == player1StoreIndex || pitIndex == player2StoreIndex

    fun ownerOfHole(pitIndex: Int): CongklakPlayer? = when (pitIndex) {
        in 0 until holesPerSide -> CongklakPlayer.PLAYER_1
        in (holesPerSide + 1)..(holesPerSide * 2) -> CongklakPlayer.PLAYER_2
        else -> null
    }

    /** Opposite small hole across the board. Requires a valid small hole index. */
    fun oppositeHole(pitIndex: Int): Int {
        require(!isStore(pitIndex) && pitIndex in 0 until totalPits) {
            "Not a small hole: $pitIndex"
        }
        return holesPerSide * 2 - pitIndex
    }

    companion object {
        fun fromId(id: String?): CongklakBoardSize? = entries.firstOrNull { it.id == id }
    }
}

/** Three difficulty levels for Haho. Default is [EASY]. */
enum class CongklakDifficulty(val id: String) {
    EASY("mudah"),
    MEDIUM("sedang"),
    HARD("sulit");

    companion object {
        fun fromId(id: String?): CongklakDifficulty? = entries.firstOrNull { it.id == id }
    }
}

/** Six collectible seed sets unlocked sequentially, one per finished game. */
enum class CongklakSeedSet(
    val id: String,
    val displayName: String,
    val baseColorArgb: Long,
    val highlightColorArgb: Long,
    val outlineColorArgb: Long
) {
    SAWO("sawo", "Biji Sawo", 0xFF4A2511L, 0xFF8B5432L, 0xFF2B1308L),
    KERANG("kerang", "Kerang", 0xFFF2E2C9L, 0xFFFFFBF2L, 0xFFB89E7CL),
    KERIKIL("kerikil", "Kerikil", 0xFF7B8E9EL, 0xFFB3C3D0L, 0xFF4E5E6BL),
    SAGA("saga", "Biji Saga", 0xFFD93025L, 0xFFFF6E63L, 0xFF961B14L),
    KACA("kaca", "Manik Kaca", 0xFF3E9C6DL, 0xFF8ADCB1L, 0xFF236644L),
    EMAS("emas", "Manik Emas", 0xFFDDA938L, 0xFFF7DA84L, 0xFF9E7017L);

    companion object {
        val defaultUnlockedIds: Set<String> = setOf(SAWO.id)

        fun fromId(id: String?): CongklakSeedSet? = entries.firstOrNull { it.id == id }

        /** Returns the next locked seed set in order, or null if all six are already open. */
        fun nextLocked(unlockedIds: Set<String>): CongklakSeedSet? =
            entries.firstOrNull { it.id !in unlockedIds }
    }
}

/** Outcome of a finished game. */
enum class CongklakOutcome {
    PLAYER_1_WIN,
    PLAYER_2_WIN,
    DRAW
}

/**
 * Immutable game snapshot for Congklak.
 *
 * Circular pit layout in clockwise sowing order:
 * - `0 until N`: Player 1 small holes (landscape bottom row, right-to-left)
 * - `N`: Player 1 store (landscape left store; portrait bottom store)
 * - `(N + 1)..(2 * N)`: Player 2 small holes (landscape top row, left-to-right)
 * - `2 * N + 1`: Player 2 store (landscape right store; portrait top store)
 */
data class CongklakGameState(
    val boardSize: CongklakBoardSize,
    val mode: CongklakMode,
    val difficulty: CongklakDifficulty,
    val pits: List<Int>,
    val currentPlayer: CongklakPlayer,
    val movesPlayed: Int = 0,
    val isFinished: Boolean = false,
    val rngSeed: Long = 1L
) {
    init {
        require(pits.size == boardSize.totalPits) {
            "Expected ${boardSize.totalPits} pits, got ${pits.size}"
        }
    }

    fun storeCount(player: CongklakPlayer): Int = pits[boardSize.storeIndexOf(player)]

    fun rowSeedCount(player: CongklakPlayer): Int {
        var sum = 0
        for (idx in boardSize.holeRangeOf(player)) {
            sum += pits[idx]
        }
        return sum
    }

    fun validMoves(player: CongklakPlayer = currentPlayer): List<Int> {
        if (isFinished) return emptyList()
        return boardSize.holeRangeOf(player).filter { pits[it] > 0 }
    }

    fun outcome(): CongklakOutcome? {
        if (!isFinished) return null
        val p1 = storeCount(CongklakPlayer.PLAYER_1)
        val p2 = storeCount(CongklakPlayer.PLAYER_2)
        return when {
            p1 > p2 -> CongklakOutcome.PLAYER_1_WIN
            p2 > p1 -> CongklakOutcome.PLAYER_2_WIN
            else -> CongklakOutcome.DRAW
        }
    }

    fun totalSeedsOnBoard(): Int = pits.sum()
}

/** Atomic animation step produced by [CongklakEngine.playMove]. */
sealed class CongklakStep {
    abstract val pitsAfter: List<Int>
    abstract val seedsInHand: Int

    /** Scoop all seeds from [pitIndex]. [isRelay] is true when continuing from a non-empty landing. */
    data class Scoop(
        val pitIndex: Int,
        val pickedCount: Int,
        val isRelay: Boolean,
        override val pitsAfter: List<Int>,
        override val seedsInHand: Int
    ) : CongklakStep()

    /** Drop one seed from hand into [toPitIndex]. */
    data class Drop(
        val fromPitIndex: Int,
        val toPitIndex: Int,
        val isStore: Boolean,
        val isLastInHand: Boolean,
        override val pitsAfter: List<Int>,
        override val seedsInHand: Int
    ) : CongklakStep()

    /** "Tembak!" Last seed in [landingPitIndex] + opposite [oppositePitIndex] go to [storeIndex]. */
    data class Capture(
        val landingPitIndex: Int,
        val oppositePitIndex: Int,
        val storeIndex: Int,
        val capturedCount: Int,
        override val pitsAfter: List<Int>
    ) : CongklakStep() {
        override val seedsInHand: Int = 0
    }

    /** End-of-game sweep: remaining seeds in [sweepingPlayer]'s row move to [storeIndex]. */
    data class EndSweep(
        val sweepingPlayer: CongklakPlayer,
        val sweptFromPits: List<Pair<Int, Int>>,
        val storeIndex: Int,
        val totalSwept: Int,
        override val pitsAfter: List<Int>
    ) : CongklakStep() {
        override val seedsInHand: Int = 0
    }
}

/** Complete pre-computed result of a single hole selection. */
data class CongklakMoveResult(
    val actor: CongklakPlayer,
    val chosenHole: Int,
    val steps: List<CongklakStep>,
    val finalState: CongklakGameState,
    val extraTurn: Boolean,
    val capturedCount: Int,
    val seedsGainedInStore: Int,
    val gameEnded: Boolean
)
