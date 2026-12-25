package com.example.games.layangan

/** Sound events emitted by [LayanganGame] for the host to play. */
enum class LayanganSound {
    PULL,
    RELEASE,
    HOOP,
    HUM,
    CLOUD,
    FINISH
}

/** Play modes supported by Layangan. Default is [SOLO]. */
enum class LayanganMode(val id: String) {
    SOLO("sendiri"),
    TWO_PLAYER("berdua");

    companion object {
        fun fromId(id: String?): LayanganMode? = entries.firstOrNull { it.id == id }
    }
}

/** Difficulty levels supported by Layangan. Default is [SANTAI]. */
enum class LayanganLevel(val id: String) {
    SANTAI("santai"),
    TANTANGAN("tantangan");

    companion object {
        fun fromId(id: String?): LayanganLevel? = entries.firstOrNull { it.id == id }
    }
}

/** Three traditional Indonesian kite silhouettes (strictly geometric, zero faces/animals). */
enum class LayanganShape(
    val id: String,
    val displayName: String,
    val liftFactor: Float,
    val glideFactor: Float,
    val gravityFactor: Float
) {
    WAJIK(
        id = "wajik",
        displayName = "Wajik",
        liftFactor = 1.00f,
        glideFactor = 1.00f,
        gravityFactor = 1.00f
    ),
    BULAN(
        id = "bulan",
        displayName = "Bulan",
        liftFactor = 0.94f,
        glideFactor = 1.18f,
        gravityFactor = 0.88f
    ),
    KOLOPE(
        id = "kolope",
        displayName = "Kolope",
        liftFactor = 1.08f,
        glideFactor = 1.08f,
        gravityFactor = 0.84f
    );

    companion object {
        fun fromId(id: String?): LayanganShape? = entries.firstOrNull { it.id == id }
    }
}

/** Three peaceful Indonesian sky scenes. */
enum class LayanganSky(
    val id: String,
    val displayName: String,
    val baseWindStrength: Float
) {
    PADANG(
        id = "padang",
        displayName = "Padang Rumput",
        baseWindStrength = 0.22f
    ),
    PANTAI(
        id = "pantai",
        displayName = "Pantai Sore",
        baseWindStrength = 0.28f
    ),
    SENJA(
        id = "senja",
        displayName = "Bukit Senja",
        baseWindStrength = 0.20f
    );

    companion object {
        fun fromId(id: String?): LayanganSky? = entries.firstOrNull { it.id == id }
    }
}

/** Six collectible paper-and-bamboo kite motifs. First is unlocked from the start. */
enum class LayanganMotif(
    val id: String,
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val bambooHex: Long
) {
    MERAH_KREM(
        id = "merah_krem",
        displayName = "Merah Krem",
        primaryHex = 0xFFD96459,
        secondaryHex = 0xFFFFF5E4,
        accentHex = 0xFFF2C14E,
        bambooHex = 0xFFB07D4B
    ),
    BIRU_OMBAK(
        id = "biru_ombak",
        displayName = "Biru Ombak",
        primaryHex = 0xFF3E6E9E,
        secondaryHex = 0xFFF7F9FC,
        accentHex = 0xFF6AB3B8,
        bambooHex = 0xFFA87B50
    ),
    HIJAU_PANDAN(
        id = "hijau_pandan",
        displayName = "Hijau Pandan",
        primaryHex = 0xFF4C956C,
        secondaryHex = 0xFFFFF6DC,
        accentHex = 0xFFE9C46A,
        bambooHex = 0xFF9C7A4A
    ),
    KUNING_SURYA(
        id = "kuning_surya",
        displayName = "Kuning Surya",
        primaryHex = 0xFFF2B830,
        secondaryHex = 0xFFFFF7E6,
        accentHex = 0xFFD96B43,
        bambooHex = 0xFFA4703F
    ),
    DAUN_KOLOPE(
        id = "daun_kolope",
        displayName = "Daun Kolope",
        primaryHex = 0xFFC59B6D,
        secondaryHex = 0xFFEBD9B8,
        accentHex = 0xFF7D5A3B,
        bambooHex = 0xFF8B623C
    ),
    PELANGI_SENJA(
        id = "pelangi_senja",
        displayName = "Pelangi Senja",
        primaryHex = 0xFFE07A5F,
        secondaryHex = 0xFF6D597A,
        accentHex = 0xFFF4D35E,
        bambooHex = 0xFF9E6E46
    );

    companion object {
        fun fromId(id: String?): LayanganMotif? = entries.firstOrNull { it.id == id }
    }
}

/** Player identity in Sendiri (always [PLAYER_1]) and Berdua. */
enum class LayanganPlayer(val id: String) {
    PLAYER_1("p1"),
    PLAYER_2("p2");

    fun opponent(): LayanganPlayer = when (this) {
        PLAYER_1 -> PLAYER_2
        PLAYER_2 -> PLAYER_1
    }

    companion object {
        fun fromId(id: String?): LayanganPlayer? = entries.firstOrNull { it.id == id }
    }
}

/** Active hoop target in normalized sky space (`x` left..right, `y` bottom..top). */
data class LayanganHoop(
    val index: Int,
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float = 0f
)

/** Soft drifting clay cloud that nudges gently without harm. */
data class LayanganCloud(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val speed: Float
)

/** Score record for one player in Berdua mode. */
data class LayanganPlayerScore(
    val hoopsCollected: Int = 0,
    val peakAltitudeMeters: Int = 0,
    val turnsCompleted: Int = 0
)

/** Control snapshot fed into [LayanganEngine.step] for one deterministic frame. */
data class LayanganInput(
    /** True while child pulls the string taut (drag down or hold Tarik). */
    val pulling: Boolean = false,
    /** 0..1 pull strength derived from drag distance (tap button uses 0.8f). */
    val pullStrength: Float = 0f,
    /** Horizontal steer input in [-1f, 1f]: negative left, positive right. */
    val steer: Float = 0f
)

/** One-shot events emitted from [LayanganEngine.step] for sound, haptics, and feedback pills. */
enum class LayanganEvent {
    HOOP_COLLECTED,
    NEAR_HOOP,
    CLOUD_BRUSHED,
    SENDAREN_HUM,
    TURN_CHANGED,
    GAME_FINISHED
}

/** Complete pure-Kotlin game state. Serializable safely via [LayanganSave]. */
data class LayanganState(
    val mode: LayanganMode = LayanganMode.SOLO,
    val level: LayanganLevel = LayanganLevel.SANTAI,
    val shape: LayanganShape = LayanganShape.WAJIK,
    val sky: LayanganSky = LayanganSky.PADANG,
    val motif: LayanganMotif = LayanganMotif.MERAH_KREM,
    val currentPlayer: LayanganPlayer = LayanganPlayer.PLAYER_1,
    val p1: LayanganPlayerScore = LayanganPlayerScore(),
    val p2: LayanganPlayerScore = LayanganPlayerScore(),
    // Kite kinematics in normalized sky space (y = 0 bottom, y = 1 top)
    val kiteX: Float = 0.50f,
    val kiteY: Float = 0.24f,
    val kiteVx: Float = 0f,
    val kiteVy: Float = 0f,
    val angleDeg: Float = 0f,
    val tension: Float = 0.15f,
    val windDir: Float = 1f,
    val windStrength: Float = 0.22f,
    val elapsedSec: Float = 0f,
    val tailPhase: Float = 0f,
    val isHumming: Boolean = false,
    // Progress
    val hoopsCollected: Int = 0,
    val totalHoopsTarget: Int = 5,
    val activeHoop: LayanganHoop = LayanganHoop(index = 1, x = 0.50f, y = 0.42f, radius = 0.095f),
    val clouds: List<LayanganCloud> = emptyList(),
    val altitudeMeters: Int = 10,
    val peakAltitudeMeters: Int = 10,
    // Berdua pull budget (no timer!)
    val pullsUsedInTurn: Int = 0,
    val maxPullsPerTurn: Int = 6,
    val settlingTurnEnd: Boolean = false,
    val settleRemainingSec: Float = 0f,
    // Lifecycle & deterministic RNG
    val hasStartedRound: Boolean = false,
    val isFinished: Boolean = false,
    val winner: LayanganPlayer? = null,
    val isDraw: Boolean = false,
    val cloudCooldownSec: Float = 0f,
    val nearHoopCooldownSec: Float = 0f,
    val rngSeed: Long = 104729L
)

data class LayanganStepResult(
    val state: LayanganState,
    val events: List<LayanganEvent>
)
