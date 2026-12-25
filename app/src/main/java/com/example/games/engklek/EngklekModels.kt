package com.example.games.engklek

/** Sound events emitted by [EngklekGame] for the host to play. */
enum class EngklekSound {
    TOSS,
    LAND,
    HOP,
    WOBBLE,
    PICKUP,
    ROUND,
    HOUSE
}

/** Play modes supported by Engklek. */
enum class EngklekMode(val id: String) {
    SOLO("sendiri"),
    TWO_PLAYER("berdua");

    companion object {
        fun fromId(id: String?): EngklekMode? = entries.firstOrNull { it.id == id }
    }
}

/** Difficulty levels supported by Engklek. Default is [SANTAI]. */
enum class EngklekLevel(val id: String) {
    SANTAI("santai"),
    TANTANGAN("tantangan");

    companion object {
        fun fromId(id: String?): EngklekLevel? = entries.firstOrNull { it.id == id }
    }
}

/** Three traditional chalk hopscotch courts. Each has 8 numbered boxes in 6 steps + Gunung top. */
enum class EngklekCourt(
    val id: String,
    val displayName: String,
    val steps: List<List<Int>>
) {
    GUNUNG(
        id = "gunung",
        displayName = "Gunung",
        steps = listOf(listOf(1), listOf(2), listOf(3), listOf(4, 5), listOf(6), listOf(7, 8))
    ),
    PESAWAT(
        id = "pesawat",
        displayName = "Pesawat",
        steps = listOf(listOf(1), listOf(2), listOf(3, 4), listOf(5), listOf(6, 7), listOf(8))
    ),
    RUMAH(
        id = "rumah",
        displayName = "Rumah",
        steps = listOf(listOf(1), listOf(2, 3), listOf(4), listOf(5, 6), listOf(7), listOf(8))
    );

    /** 0-based step index containing [box] (1..8). */
    fun stepIndexOf(box: Int): Int {
        for (i in steps.indices) {
            if (box in steps[i]) return i
        }
        error("Box $box not found on court $id")
    }

    /** True if [box] belongs to a 2-box step. */
    fun isDoubleStepBox(box: Int): Boolean = steps[stepIndexOf(box)].size == 2

    companion object {
        const val BOX_START = 0
        const val BOX_TOP = 9
        const val TOTAL_BOXES = 8
        const val TOTAL_ROUNDS = 8

        fun fromId(id: String?): EngklekCourt? = entries.firstOrNull { it.id == id }
    }
}

/** Three collectible/selectable flat throwing stones (gacos). */
enum class EngklekGaco(
    val id: String,
    val displayName: String
) {
    GENTENG("genteng", "Genteng"),
    BATU("batu", "Batu"),
    KERAMIK("keramik", "Keramik");

    companion object {
        fun fromId(id: String?): EngklekGaco? = entries.firstOrNull { it.id == id }
    }
}

/** Player identity in Sendiri (always [PLAYER_1]) and Berdua. */
enum class EngklekPlayer(val id: String) {
    PLAYER_1("p1"),
    PLAYER_2("p2");

    fun opponent(): EngklekPlayer = when (this) {
        PLAYER_1 -> PLAYER_2
        PLAYER_2 -> PLAYER_1
    }

    companion object {
        fun fromId(id: String?): EngklekPlayer? = entries.firstOrNull { it.id == id }
    }
}

/** Phases within a round of Engklek. */
enum class EngklekPhase(val id: String) {
    TOSS("toss"),
    HOP_UP("hop_up"),
    TURN_TOP("turn_top"),
    HOP_BACK("hop_back"),
    PICKUP("pickup"),
    HOP_START("hop_start"),
    HOUSE_THROW("house_throw"),
    FINISHED("finished");

    companion object {
        fun fromId(id: String?): EngklekPhase? = entries.firstOrNull { it.id == id }
    }
}

/** Per-player progress inside an active Engklek match. */
data class EngklekPlayerState(
    val targetBox: Int = 1,
    val gacoBox: Int? = null,
    val missesInRow: Int = 0,
    val lostTurnsThisRound: Int = 0,
    val mistakesThisRound: Int = 0,
    val tantanganResetsThisRound: Int = 0,
    val roundFlowers: Int = 0
)

/**
 * Immutable snapshot of an active Engklek game.
 *
 * Logical step indices:
 * - `-1`: Start (off-court)
 * - `0..5`: The 6 court steps (`court.steps[i]`)
 * - `6`: Gunung half-circle at the top
 */
data class EngklekGameState(
    val court: EngklekCourt = EngklekCourt.GUNUNG,
    val mode: EngklekMode = EngklekMode.SOLO,
    val level: EngklekLevel = EngklekLevel.SANTAI,
    val gaco: EngklekGaco = EngklekGaco.GENTENG,
    val currentPlayer: EngklekPlayer = EngklekPlayer.PLAYER_1,
    val phase: EngklekPhase = EngklekPhase.TOSS,
    val p1: EngklekPlayerState = EngklekPlayerState(),
    val p2: EngklekPlayerState = EngklekPlayerState(),
    /** Current logical step index (`-1` start, `0..5` court steps, `6` Gunung top). */
    val standingStepIndex: Int = -1,
    /** Boxes landed on in the current step (used for 2-box steps and grace taps). */
    val landedBoxesInCurrentStep: Set<Int> = emptySet(),
    /** Whether the current hop is going back toward Start. */
    val goingBack: Boolean = false,
    /** Which foot alternates on single hops (true = left, false = right). */
    val nextFootLeft: Boolean = true,
    /** True when the gaco is currently picked up (already removed for this round). */
    val gacoPickedUp: Boolean = false,
    /** Last landing timestamp (ms) for 120ms debounce and Irama rhythm detection. */
    val lastLandingMs: Long = -1L,
    /** Last 4 inter-hop intervals (ms) for Irama bonus flowers. */
    val recentHopIntervalsMs: List<Long> = emptyList(),
    /** True when the child currently has a steady Irama rhythm. */
    val iramaActive: Boolean = false,
    /** Box (1..8) where the winning house landed once finished. */
    val awardedHouseBox: Int? = null,
    /** Winner of this match once finished. */
    val winner: EngklekPlayer? = null,
    /** True once the first landed toss of this game occurred (for ticket spending). */
    val firstTossLanded: Boolean = false,
    /** Seeded RNG state for deterministic house placement in tests & gameplay. */
    val rngSeed: Long = 1L,
    /** Total successful landings so far in this match. */
    val totalLandings: Int = 0
) {
    fun playerState(player: EngklekPlayer = currentPlayer): EngklekPlayerState =
        if (player == EngklekPlayer.PLAYER_1) p1 else p2

    fun withPlayerState(player: EngklekPlayer, updated: EngklekPlayerState): EngklekGameState =
        if (player == EngklekPlayer.PLAYER_1) copy(p1 = updated) else copy(p2 = updated)

    /** All boxes currently holding a gaco on the court (1 or 2 in Berdua). */
    fun placedGacoBoxes(): Set<Int> = buildSet {
        p1.gacoBox?.let { add(it) }
        if (mode == EngklekMode.TWO_PLAYER) {
            p2.gacoBox?.let { add(it) }
        }
    }

    val targetBox: Int get() = playerState().targetBox
    val isFinished: Boolean get() = phase == EngklekPhase.FINISHED
}

/** Normalized court coordinates: x in [0, 1] across width, y in [0, 1] from Start (0) to Gunung (1). */
data class CourtPoint(val x: Float, val y: Float)

/** Result of a slingshot or button toss attempt. */
sealed class TossOutcome {
    data class Cancelled(val state: EngklekGameState) : TossOutcome()
    data class Hit(
        val state: EngklekGameState,
        val landingBox: Int,
        val landingPoint: CourtPoint,
        val firstTossLandedNow: Boolean
    ) : TossOutcome()
    data class Miss(
        val state: EngklekGameState,
        val landingPoint: CourtPoint,
        val turnPassed: Boolean
    ) : TossOutcome()
}

/** Result of tapping a box, Gunung top, Start area, or gaco. */
sealed class HopOutcome {
    /** Ignored touch (debounce < 120ms, standing box, already-tapped double half, outside court). */
    data class Ignored(val state: EngklekGameState) : HopOutcome()

    /** Valid landing on one box (single step, part of double step, top turn, or start return). */
    data class Landed(
        val state: EngklekGameState,
        val box: Int,
        val isDoubleComplete: Boolean,
        val isTopTurn: Boolean,
        val isRoundFinished: Boolean,
        val roundFlowerEarned: Boolean,
        val iramaActive: Boolean,
        val nextReadyForPickup: Boolean
    ) : HopOutcome()

    /** Picked up the gaco cleanly during the return trip. */
    data class PickedUp(val state: EngklekGameState, val box: Int) : HopOutcome()

    /** Wrong step: wobble only, or Tantangan reset, or Berdua turn pass. */
    data class WrongStep(
        val state: EngklekGameState,
        val sentBackToStart: Boolean,
        val turnPassed: Boolean
    ) : HopOutcome()
}
