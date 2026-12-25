package com.example.games.susunbatik

/** Sound events emitted by [SusunBatikGame] for the host app to play. */
enum class SusunBatikSound {
    PICK,
    PLACE,
    RETURN,
    LINE,
    CLOTH
}

/** Six traditional Indonesian batik motifs (geometry, clouds, and plants only). */
enum class BatikMotif(
    val id: String,
    val displayName: String,
    val region: String,
    val baseColorArgb: Long,
    val lipColorArgb: Long,
    val shapeDescription: String
) {
    KAWUNG(
        id = "kawung",
        displayName = "Kawung",
        region = "Yogyakarta dan Surakarta",
        baseColorArgb = 0xFF8A4F26L,
        lipColorArgb = 0xFF5E3316L,
        shapeDescription = "empat kelopak lonjong"
    ),
    PARANG(
        id = "parang",
        displayName = "Parang",
        region = "Yogyakarta dan Surakarta",
        baseColorArgb = 0xFF2B4A7FL,
        lipColorArgb = 0xFF1B3157L,
        shapeDescription = "ombak miring"
    ),
    TRUNTUM(
        id = "truntum",
        displayName = "Truntum",
        region = "Yogyakarta dan Surakarta",
        baseColorArgb = 0xFFA83A32L,
        lipColorArgb = 0xFF74241EL,
        shapeDescription = "bunga bintang"
    ),
    MEGA_MENDUNG(
        id = "megamendung",
        displayName = "Mega Mendung",
        region = "Cirebon",
        baseColorArgb = 0xFF6B3F69L,
        lipColorArgb = 0xFF472846L,
        shapeDescription = "awan berombak"
    ),
    CEPLOK(
        id = "ceplok",
        displayName = "Ceplok",
        region = "Yogyakarta dan Surakarta",
        baseColorArgb = 0xFF2C6B57L,
        lipColorArgb = 0xFF1B4739L,
        shapeDescription = "belah ketupat ganda"
    ),
    TAMBAL(
        id = "tambal",
        displayName = "Tambal",
        region = "Yogyakarta",
        baseColorArgb = 0xFFB9770EL,
        lipColorArgb = 0xFF805006L,
        shapeDescription = "segitiga bergaris"
    );

    companion object {
        fun fromId(id: String?): BatikMotif? = entries.firstOrNull { it.id == id }
    }
}

/** Five colour sets applied across the six motifs (6 × 5 = 30 collectible cloths). */
enum class BatikColorSet(
    val id: String,
    val displayName: String,
    val difficultyTier: Int,
    /** Target dye hue tint ARGB used to recolour the base cloth bitmap in code (null = original). */
    val tintArgb: Long?,
    /** Blend strength for recolouring the darker dye regions while preserving cream wax lines. */
    val tintStrength: Float
) {
    KLASIK("klasik", "Klasik", 0, null, 0f),
    SOGA_SENJA("soga_senja", "Soga Senja", 1, 0xFF9C4A2EL, 0.58f),
    BIRU_PESISIR("biru_pesisir", "Biru Pesisir", 2, 0xFF245C73L, 0.62f),
    HIJAU_DAUN("hijau_daun", "Hijau Daun", 3, 0xFF2F6B46L, 0.62f),
    WUNGU_MALAM("wungu_malam", "Wungu Malam", 4, 0xFF5D3566L, 0.62f);

    companion object {
        fun fromId(id: String?): BatikColorSet? = entries.firstOrNull { it.id == id }
    }
}

/** One of the 30 collectible Indonesian batik cloths. */
data class BatikClothSpec(
    val id: String,
    val motif: BatikMotif,
    val colorSet: BatikColorSet,
    val index: Int
) {
    val displayName: String
        get() = if (colorSet == BatikColorSet.KLASIK) {
            "Batik ${motif.displayName}"
        } else {
            "Batik ${motif.displayName} ${colorSet.displayName}"
        }

    val region: String
        get() = motif.region
}

/** Catalog of all 30 cloths (ordered by colour set tier so all 6 motifs appear first). */
object BatikClothCatalog {
    val allCloths: List<BatikClothSpec> = buildList {
        var idx = 0
        for (colorSet in BatikColorSet.entries) {
            for (motif in BatikMotif.entries) {
                add(
                    BatikClothSpec(
                        id = "${motif.id}_${colorSet.id}",
                        motif = motif,
                        colorSet = colorSet,
                        index = idx++
                    )
                )
            }
        }
    }

    fun byId(id: String?): BatikClothSpec? = allCloths.firstOrNull { it.id == id }

    fun nextUnfinished(finishedIds: Set<String>): BatikClothSpec =
        allCloths.firstOrNull { it.id !in finishedIds } ?: allCloths.first()
}

data class GridCell(val row: Int, val col: Int)

/** Fixed polyomino shapes (no rotation). */
enum class BatikShape(
    val id: String,
    val offsets: List<GridCell>,
    val weight: Int,
    val isRescueSmall: Boolean
) {
    DOT_1("dot_1", listOf(GridCell(0, 0)), weight = 8, isRescueSmall = true),

    LINE_2_H("line_2_h", listOf(GridCell(0, 0), GridCell(0, 1)), weight = 14, isRescueSmall = true),
    LINE_2_V("line_2_v", listOf(GridCell(0, 0), GridCell(1, 0)), weight = 14, isRescueSmall = true),

    LINE_3_H("line_3_h", listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2)), weight = 14, isRescueSmall = false),
    LINE_3_V("line_3_v", listOf(GridCell(0, 0), GridCell(1, 0), GridCell(2, 0)), weight = 14, isRescueSmall = false),

    LINE_4_H("line_4_h", listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2), GridCell(0, 3)), weight = 8, isRescueSmall = false),
    LINE_4_V("line_4_v", listOf(GridCell(0, 0), GridCell(1, 0), GridCell(2, 0), GridCell(3, 0)), weight = 8, isRescueSmall = false),

    SQUARE_2X2(
        "square_2x2",
        listOf(GridCell(0, 0), GridCell(0, 1), GridCell(1, 0), GridCell(1, 1)),
        weight = 12,
        isRescueSmall = false
    ),

    // Four 3-cell corners
    CORNER_TL("corner_tl", listOf(GridCell(0, 0), GridCell(0, 1), GridCell(1, 0)), weight = 10, isRescueSmall = false),
    CORNER_TR("corner_tr", listOf(GridCell(0, 0), GridCell(0, 1), GridCell(1, 1)), weight = 10, isRescueSmall = false),
    CORNER_BL("corner_bl", listOf(GridCell(0, 0), GridCell(1, 0), GridCell(1, 1)), weight = 10, isRescueSmall = false),
    CORNER_BR("corner_br", listOf(GridCell(0, 1), GridCell(1, 0), GridCell(1, 1)), weight = 10, isRescueSmall = false),

    // T (4-cell)
    T_DOWN(
        "t_down",
        listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2), GridCell(1, 1)),
        weight = 7,
        isRescueSmall = false
    ),

    // L (4-cell)
    L_RIGHT(
        "l_right",
        listOf(GridCell(0, 0), GridCell(1, 0), GridCell(2, 0), GridCell(2, 1)),
        weight = 7,
        isRescueSmall = false
    ),

    // 2x3 (6-cell)
    RECT_2X3(
        "rect_2x3",
        listOf(
            GridCell(0, 0), GridCell(0, 1), GridCell(0, 2),
            GridCell(1, 0), GridCell(1, 1), GridCell(1, 2)
        ),
        weight = 4,
        isRescueSmall = false
    );

    val cellCount: Int get() = offsets.size
    val widthCells: Int get() = (offsets.maxOfOrNull { it.col } ?: 0) + 1
    val heightCells: Int get() = (offsets.maxOfOrNull { it.row } ?: 0) + 1

    companion object {
        fun fromId(id: String?): BatikShape? = entries.firstOrNull { it.id == id }
    }
}

data class BatikTrayBlock(
    val uid: Long,
    val shape: BatikShape,
    val motif: BatikMotif
)

data class ClearedTile(
    val row: Int,
    val col: Int,
    val motif: BatikMotif
)

/**
 * Complete snapshot of an in-progress Susun Batik round.
 * [cells] is row-major of length `boardSize * boardSize` (null = empty well).
 */
data class SusunBatikRoundState(
    val clothId: String,
    val boardSize: Int,
    val roundMotifs: List<BatikMotif>,
    val cells: List<BatikMotif?>,
    val tray: List<BatikTrayBlock?>,
    val linesCleared: Int,
    val movesPlayed: Int,
    val seed: Long,
    val nextBlockUid: Long
) {
    val cloth: BatikClothSpec
        get() = BatikClothCatalog.byId(clothId) ?: BatikClothCatalog.allCloths.first()

    val isFinished: Boolean
        get() = linesCleared >= SusunBatikEngine.LINES_TO_FINISH

    fun cellAt(row: Int, col: Int): BatikMotif? {
        if (row !in 0 until boardSize || col !in 0 until boardSize) return null
        return cells[row * boardSize + col]
    }
}

data class SusunBatikPlacementResult(
    val state: SusunBatikRoundState,
    val placedCells: List<GridCell>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val clearedTiles: List<ClearedTile>,
    val linesClearedNow: Int,
    val dealtNewTray: Boolean,
    val swappedToSmallBlocks: Boolean,
    val finishedCloth: Boolean
)
