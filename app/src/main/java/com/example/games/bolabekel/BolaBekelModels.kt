package com.example.games.bolabekel

/** Play mode for Bola Bekel. */
enum class BolaBekelMode(val label: String) {
    SENDIRI("Main Sendiri"),
    BERDUA("Berdua")
}

/** Number of seeds (biji bekel) and progressive pick stages (ambil 1, 2, 3, lalu semua). */
enum class BolaBekelCount(
    val label: String,
    val seedCount: Int,
    val stagePicks: List<Int>
) {
    RINGKAS("Ringkas (4)", seedCount = 4, stagePicks = listOf(1, 2, 4)),
    KLASIK("Klasik (6)", seedCount = 6, stagePicks = listOf(1, 2, 3, 6))
}

/** Ball bounce speed; Santai gives generous time and catches automatically once target seeds are picked. */
enum class BolaBekelSpeed(
    val label: String,
    val flightSeconds: Float,
    val autoCatchAssist: Boolean
) {
    SANTAI("Santai", flightSeconds = 3.6f, autoCatchAssist = true),
    SEDANG("Sedang", flightSeconds = 2.7f, autoCatchAssist = false),
    CEPAT("Cepat", flightSeconds = 2.0f, autoCatchAssist = false)
}

enum class BolaBekelPlayer {
    PEMAIN_1,
    PEMAIN_2;

    fun other(): BolaBekelPlayer = if (this == PEMAIN_1) PEMAIN_2 else PEMAIN_1
}

enum class BolaBekelPhase {
    READY,
    IN_AIR,
    FINISHED
}

enum class BolaBekelNotice {
    NONE,
    TOSS_FIRST,
    PICK_MORE,
    ENOUGH_PICKED,
    CAUGHT,
    STAGE_UP,
    BALL_DROPPED,
    TURN_SWITCH
}

enum class BolaBekelSound {
    TOSS,
    BOUNCE,
    PICK,
    CATCH,
    STAGE_UP,
    DROP,
    FINISH,
    INVALID
}

enum class BolaBekelBallSprite {
    MERAH,
    TEAL,
    JINGGA,
    BIRU,
    PANDAN,
    PELANGI
}

enum class BolaBekelSeedSprite {
    KUNINGAN,
    PERAK,
    TEMBAGA,
    MUTIARA,
    EMAS,
    MAWAR
}

data class BolaBekelSet(
    val id: String,
    val name: String,
    val ball: BolaBekelBallSprite,
    val seed: BolaBekelSeedSprite
)

object BolaBekelSets {
    val ALL: List<BolaBekelSet> = listOf(
        BolaBekelSet(
            id = "teras_kuningan",
            name = "Teras Kuningan",
            ball = BolaBekelBallSprite.MERAH,
            seed = BolaBekelSeedSprite.KUNINGAN
        ),
        BolaBekelSet(
            id = "tegel_hijau",
            name = "Tegel Teal",
            ball = BolaBekelBallSprite.TEAL,
            seed = BolaBekelSeedSprite.PERAK
        ),
        BolaBekelSet(
            id = "senja_jingga",
            name = "Senja Jingga",
            ball = BolaBekelBallSprite.JINGGA,
            seed = BolaBekelSeedSprite.TEMBAGA
        ),
        BolaBekelSet(
            id = "laut_biru",
            name = "Laut Biru",
            ball = BolaBekelBallSprite.BIRU,
            seed = BolaBekelSeedSprite.MUTIARA
        ),
        BolaBekelSet(
            id = "pandan_manis",
            name = "Pandan Emas",
            ball = BolaBekelBallSprite.PANDAN,
            seed = BolaBekelSeedSprite.EMAS
        ),
        BolaBekelSet(
            id = "pelangi_ceria",
            name = "Pelangi Ceria",
            ball = BolaBekelBallSprite.PELANGI,
            seed = BolaBekelSeedSprite.MAWAR
        )
    )

    val DEFAULT: BolaBekelSet = ALL.first()

    fun byId(id: String): BolaBekelSet = ALL.firstOrNull { it.id == id } ?: DEFAULT
}

/**
 * Single biji bekel in normalized court coordinates:
 * x in [-0.72, 0.72], y in [-0.72, 0.22].
 * Bounce pad sits below at (0f, 0.58f).
 */
data class BolaBekelSeed(
    val id: Int,
    val x: Float,
    val y: Float,
    val rotationDeg: Float,
    val collected: Boolean = false
)

data class BolaBekelPlayerProgress(
    val stageIndex: Int = 0,
    val stagesCompleted: Int = 0,
    val totalPicked: Int = 0,
    val cleanCatches: Int = 0
)

data class BolaBekelState(
    val count: BolaBekelCount,
    val mode: BolaBekelMode,
    val speed: BolaBekelSpeed,
    val phase: BolaBekelPhase,
    val currentTurn: BolaBekelPlayer,
    val seeds: List<BolaBekelSeed>,
    val pickedIdsThisToss: List<Int>,
    val p1: BolaBekelPlayerProgress,
    val p2: BolaBekelPlayerProgress,
    val firstTossMade: Boolean,
    val totalTosses: Int,
    val seedRng: Long,
    val winner: BolaBekelPlayer? = null,
    val lastNotice: BolaBekelNotice = BolaBekelNotice.NONE
) {
    val activeProgress: BolaBekelPlayerProgress
        get() = if (currentTurn == BolaBekelPlayer.PEMAIN_1) p1 else p2

    val remainingSeedsCount: Int
        get() = seeds.count { !it.collected }

    val currentTargetPick: Int
        get() {
            val stages = count.stagePicks
            val stagePick = stages[activeProgress.stageIndex.coerceIn(0, stages.lastIndex)]
            val remaining = remainingSeedsCount
            return if (remaining <= 0) 0 else stagePick.coerceAtMost(remaining)
        }

    val stageNumber: Int
        get() = (activeProgress.stageIndex + 1).coerceAtMost(count.stagePicks.size)

    val totalStages: Int
        get() = count.stagePicks.size

    val isFinished: Boolean
        get() = phase == BolaBekelPhase.FINISHED
}

data class BolaBekelActionResult(
    val state: BolaBekelState,
    val accepted: Boolean,
    val autoCaught: Boolean = false,
    val stageCleared: Boolean = false
)
