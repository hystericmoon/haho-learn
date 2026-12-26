package com.example.games.kelereng

/** Pure Kotlin data models for traditional Indonesian Kelereng / Gundu. */
enum class KelerengMode(val id: String) {
    LAWAN_HAHO("haho"),
    BERDUA("berdua");

    companion object {
        fun fromId(raw: String?): KelerengMode = entries.firstOrNull { it.id == raw } ?: LAWAN_HAHO
    }
}

enum class KelerengBoardSize(val id: String, val label: String, val targetCount: Int) {
    KECIL("kecil", "Ringkas", 5),
    KLASIK("klasik", "Klasik", 7);

    companion object {
        fun fromId(raw: String?): KelerengBoardSize = entries.firstOrNull { it.id == raw } ?: KLASIK
    }
}

enum class KelerengLevel(val id: String, val label: String, val aimSpreadRad: Float, val powerSpread: Float) {
    SANTAI("santai", "Santai", 0.20f, 0.16f),
    PAS("pas", "Pas", 0.095f, 0.09f),
    JAGO("jago", "Jago", 0.036f, 0.045f);

    companion object {
        fun fromId(raw: String?): KelerengLevel = entries.firstOrNull { it.id == raw } ?: PAS
    }
}

enum class KelerengPlayer(val code: Int) {
    PEMAIN_1(1),
    PEMAIN_2(2);

    fun opponent(): KelerengPlayer = if (this == PEMAIN_1) PEMAIN_2 else PEMAIN_1

    companion object {
        fun fromCode(code: Int): KelerengPlayer = if (code == 2) PEMAIN_2 else PEMAIN_1
    }
}

enum class KelerengWinner(val code: Int) {
    NONE(0),
    PEMAIN_1(1),
    PEMAIN_2(2),
    DRAW(3);

    companion object {
        fun fromCode(code: Int): KelerengWinner = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class KelerengSound {
    AIM,
    FLICK,
    CLACK,
    WALL,
    KNOCK_OUT,
    TURN,
    FINISH,
    INVALID
}

enum class KelerengMarbleSprite(val id: String) {
    BIRU("biru"),
    KUNING("kuning"),
    HIJAU("hijau"),
    MERAH("merah"),
    PUTIH("putih"),
    JINGGA("jingga"),
    TEAL("teal"),
    UNGU("ungu"),
    PANDAN("pandan"),
    EMAS("emas"),
    COKLAT("coklat"),
    SUSU("susu");

    companion object {
        fun fromId(raw: String?): KelerengMarbleSprite = entries.firstOrNull { it.id == raw } ?: BIRU
    }
}

/** 6 collectible handmade glass & clay marble sets unlocked by finishing rounds. */
enum class KelerengMarbleSet(
    val id: String,
    val displayName: String,
    val p1Shooter: KelerengMarbleSprite,
    val p2Shooter: KelerengMarbleSprite,
    val targets: List<KelerengMarbleSprite>,
    val p1ColorHex: Long,
    val p2ColorHex: Long
) {
    KACA_BELIMBING(
        id = "kaca_belimbing",
        displayName = "Kaca Belimbing",
        p1Shooter = KelerengMarbleSprite.BIRU,
        p2Shooter = KelerengMarbleSprite.KUNING,
        targets = listOf(
            KelerengMarbleSprite.HIJAU,
            KelerengMarbleSprite.MERAH,
            KelerengMarbleSprite.PUTIH,
            KelerengMarbleSprite.JINGGA,
            KelerengMarbleSprite.TEAL
        ),
        p1ColorHex = 0xFF1F9EB5,
        p2ColorHex = 0xFFE6A21D
    ),
    HUTAN_SURYA(
        id = "hutan_surya",
        displayName = "Hutan & Surya",
        p1Shooter = KelerengMarbleSprite.HIJAU,
        p2Shooter = KelerengMarbleSprite.JINGGA,
        targets = listOf(
            KelerengMarbleSprite.KUNING,
            KelerengMarbleSprite.PANDAN,
            KelerengMarbleSprite.PUTIH,
            KelerengMarbleSprite.COKLAT,
            KelerengMarbleSprite.SUSU
        ),
        p1ColorHex = 0xFF2B8C59,
        p2ColorHex = 0xFFE68C23
    ),
    SAWAH_SENJA(
        id = "sawah_senja",
        displayName = "Sawah & Senja",
        p1Shooter = KelerengMarbleSprite.SUSU,
        p2Shooter = KelerengMarbleSprite.MERAH,
        targets = listOf(
            KelerengMarbleSprite.PANDAN,
            KelerengMarbleSprite.JINGGA,
            KelerengMarbleSprite.KUNING,
            KelerengMarbleSprite.HIJAU,
            KelerengMarbleSprite.PUTIH
        ),
        p1ColorHex = 0xFF4F8E7F,
        p2ColorHex = 0xFFD65A45
    ),
    LAUT_MUTIARA(
        id = "laut_mutiara",
        displayName = "Laut & Mutiara",
        p1Shooter = KelerengMarbleSprite.TEAL,
        p2Shooter = KelerengMarbleSprite.PUTIH,
        targets = listOf(
            KelerengMarbleSprite.BIRU,
            KelerengMarbleSprite.SUSU,
            KelerengMarbleSprite.UNGU,
            KelerengMarbleSprite.EMAS,
            KelerengMarbleSprite.HIJAU
        ),
        p1ColorHex = 0xFF275EA8,
        p2ColorHex = 0xFFE7E2D6
    ),
    MANGGIS_PANDAN(
        id = "manggis_pandan",
        displayName = "Manggis & Pandan",
        p1Shooter = KelerengMarbleSprite.UNGU,
        p2Shooter = KelerengMarbleSprite.PANDAN,
        targets = listOf(
            KelerengMarbleSprite.MERAH,
            KelerengMarbleSprite.PUTIH,
            KelerengMarbleSprite.SUSU,
            KelerengMarbleSprite.EMAS,
            KelerengMarbleSprite.BIRU
        ),
        p1ColorHex = 0xFF7A4499,
        p2ColorHex = 0xFF7EA67B
    ),
    EMAS_TANAH(
        id = "emas_tanah",
        displayName = "Emas & Tanah",
        p1Shooter = KelerengMarbleSprite.EMAS,
        p2Shooter = KelerengMarbleSprite.COKLAT,
        targets = listOf(
            KelerengMarbleSprite.KUNING,
            KelerengMarbleSprite.PUTIH,
            KelerengMarbleSprite.MERAH,
            KelerengMarbleSprite.JINGGA,
            KelerengMarbleSprite.PANDAN
        ),
        p1ColorHex = 0xFFD49A24,
        p2ColorHex = 0xFF6E472D
    );

    companion object {
        fun fromId(raw: String?): KelerengMarbleSet = entries.firstOrNull { it.id == raw } ?: KACA_BELIMBING
    }
}

/** Deterministic 2D marble state in world coordinates. */
data class MarbleBody(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float,
    val mass: Float,
    val isShooter: Boolean = false,
    val inPlay: Boolean = true,
    val spriteIndex: Int = 0
)

/** Shot input expressed as launch direction (dx, dy) and power in [0..1]. */
data class KelerengShot(
    val dirX: Float,
    val dirY: Float,
    val power: Float
)

/** Snapshot of all marble positions during one animation frame of a simulated shot. */
data class KelerengFrame(
    val marbles: List<MarbleBody>,
    val newlyKnockedOut: List<Int> = emptyList(),
    val hadMarbleClack: Boolean = false,
    val hadWallBounce: Boolean = false
)

enum class KelerengNotice {
    NONE,
    BONUS_TURN,
    SHOOTER_IN_RING,
    PULL_LONGER,
    MISS_TURN
}

data class KelerengState(
    val boardSize: KelerengBoardSize = KelerengBoardSize.KLASIK,
    val mode: KelerengMode = KelerengMode.LAWAN_HAHO,
    val level: KelerengLevel = KelerengLevel.PAS,
    val shooter: MarbleBody = MarbleBody(
        id = KelerengEngine.SHOOTER_ID,
        x = 0f,
        y = KelerengEngine.SHOOT_LINE_Y,
        radius = KelerengEngine.SHOOTER_RADIUS,
        mass = KelerengEngine.SHOOTER_MASS,
        isShooter = true
    ),
    val targets: List<MarbleBody> = emptyList(),
    val currentTurn: KelerengPlayer = KelerengPlayer.PEMAIN_1,
    val scoreP1: Int = 0,
    val scoreP2: Int = 0,
    val firstShotMade: Boolean = false,
    val totalShots: Int = 0,
    val streakCount: Int = 0,
    val shooterAtBaseline: Boolean = true,
    val winner: KelerengWinner = KelerengWinner.NONE,
    val lastNotice: KelerengNotice = KelerengNotice.NONE,
    val lastKnockedOutCount: Int = 0,
    val seed: Long = 1L
) {
    val isFinished: Boolean get() = winner != KelerengWinner.NONE
    val remainingInRing: Int get() = targets.count { it.inPlay }
}

data class KelerengShotResult(
    val accepted: Boolean,
    val state: KelerengState,
    val knockedOutIds: List<Int> = emptyList(),
    val shooterStoppedInRing: Boolean = false,
    val bonusTurn: Boolean = false,
    val frames: List<KelerengFrame> = emptyList(),
    val shot: KelerengShot? = null
)

/** Per-child saved progress persisted outside the game package as JSON. */
data class KelerengSave(
    val unlockedSets: Set<String> = setOf(KelerengMarbleSet.KACA_BELIMBING.id),
    val selectedSetId: String = KelerengMarbleSet.KACA_BELIMBING.id,
    val lastMode: KelerengMode = KelerengMode.LAWAN_HAHO,
    val lastBoardSize: KelerengBoardSize = KelerengBoardSize.KLASIK,
    val lastLevel: KelerengLevel = KelerengLevel.PAS,
    val hintShown: Boolean = false,
    val gamesFinished: Int = 0,
    val activeGame: KelerengState? = null
) {
    val selectedSet: KelerengMarbleSet
        get() = if (selectedSetId in unlockedSets) {
            KelerengMarbleSet.fromId(selectedSetId)
        } else {
            KelerengMarbleSet.KACA_BELIMBING
        }

    companion object
}
