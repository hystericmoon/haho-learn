package com.example.games.susunbatik

import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent state for Susun Batik: finished cloth IDs + optional unfinished round.
 * Serializes to and from JSON using `org.json` only (zero third-party serializers).
 */
data class SusunBatikSave(
    val finishedClothIds: Set<String> = emptySet(),
    val activeRound: SusunBatikRoundState? = null,
    val hasPlayedOnce: Boolean = false
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("version", SAVE_VERSION)
        root.put("hasPlayedOnce", hasPlayedOnce)

        val finishedArr = JSONArray()
        for (id in finishedClothIds.sorted()) {
            finishedArr.put(id)
        }
        root.put("finishedClothIds", finishedArr)

        val round = activeRound
        if (round != null) {
            val rObj = JSONObject()
            rObj.put("clothId", round.clothId)
            rObj.put("boardSize", round.boardSize)
            rObj.put("linesCleared", round.linesCleared)
            rObj.put("movesPlayed", round.movesPlayed)
            rObj.put("seed", round.seed)
            rObj.put("nextBlockUid", round.nextBlockUid)

            val motifsArr = JSONArray()
            for (m in round.roundMotifs) motifsArr.put(m.id)
            rObj.put("roundMotifs", motifsArr)

            val cellsArr = JSONArray()
            for (cell in round.cells) {
                cellsArr.put(cell?.id ?: JSONObject.NULL)
            }
            rObj.put("cells", cellsArr)

            val trayArr = JSONArray()
            for (block in round.tray) {
                if (block == null) {
                    trayArr.put(JSONObject.NULL)
                } else {
                    val bObj = JSONObject()
                    bObj.put("uid", block.uid)
                    bObj.put("shape", block.shape.id)
                    bObj.put("motif", block.motif.id)
                    trayArr.put(bObj)
                }
            }
            rObj.put("tray", trayArr)
            root.put("activeRound", rObj)
        }
        return root.toString()
    }

    companion object {
        private const val SAVE_VERSION = 1

        fun fromJsonString(raw: String?): SusunBatikSave {
            if (raw.isNullOrBlank()) return SusunBatikSave()
            return try {
                val root = JSONObject(raw)
                val finished = LinkedHashSet<String>()
                val finishedArr = root.optJSONArray("finishedClothIds")
                if (finishedArr != null) {
                    for (i in 0 until finishedArr.length()) {
                        val id = finishedArr.optString(i, "")
                        if (BatikClothCatalog.byId(id) != null) {
                            finished.add(id)
                        }
                    }
                }
                val hasPlayedOnce = root.optBoolean("hasPlayedOnce", finished.isNotEmpty())
                val activeRound = parseRound(root.optJSONObject("activeRound"))
                SusunBatikSave(
                    finishedClothIds = finished,
                    activeRound = activeRound,
                    hasPlayedOnce = hasPlayedOnce
                )
            } catch (_: Throwable) {
                SusunBatikSave()
            }
        }

        private fun parseRound(obj: JSONObject?): SusunBatikRoundState? {
            if (obj == null) return null
            val clothId = obj.optString("clothId", "")
            val cloth = BatikClothCatalog.byId(clothId) ?: return null
            val boardSize = obj.optInt("boardSize", SusunBatikEngine.BOARD_SIZE_TABLET)
            if (boardSize != SusunBatikEngine.BOARD_SIZE_PHONE &&
                boardSize != SusunBatikEngine.BOARD_SIZE_TABLET
            ) {
                return null
            }

            val motifsArr = obj.optJSONArray("roundMotifs") ?: return null
            val roundMotifs = buildList {
                for (i in 0 until motifsArr.length()) {
                    BatikMotif.fromId(motifsArr.optString(i, ""))?.let { add(it) }
                }
            }
            if (roundMotifs.size != 4) return null

            val cellsArr = obj.optJSONArray("cells") ?: return null
            if (cellsArr.length() != boardSize * boardSize) return null
            val cells = List(boardSize * boardSize) { idx ->
                if (cellsArr.isNull(idx)) null else BatikMotif.fromId(cellsArr.optString(idx, ""))
            }

            val trayArr = obj.optJSONArray("tray") ?: return null
            if (trayArr.length() != SusunBatikEngine.TRAY_SIZE) return null
            val tray = List(SusunBatikEngine.TRAY_SIZE) { idx ->
                if (trayArr.isNull(idx)) {
                    null
                } else {
                    val bObj = trayArr.optJSONObject(idx) ?: return null
                    val shape = BatikShape.fromId(bObj.optString("shape", "")) ?: return null
                    val motif = BatikMotif.fromId(bObj.optString("motif", "")) ?: return null
                    val uid = bObj.optLong("uid", idx + 1L)
                    BatikTrayBlock(uid = uid, shape = shape, motif = motif)
                }
            }

            val linesCleared = obj.optInt("linesCleared", 0).coerceIn(0, SusunBatikEngine.LINES_TO_FINISH)
            val movesPlayed = obj.optInt("movesPlayed", 0).coerceAtLeast(0)
            val seed = obj.optLong("seed", 1L)
            val nextBlockUid = obj.optLong("nextBlockUid", 100L).coerceAtLeast(1L)

            return SusunBatikRoundState(
                clothId = cloth.id,
                boardSize = boardSize,
                roundMotifs = roundMotifs,
                cells = cells,
                tray = tray,
                linesCleared = linesCleared,
                movesPlayed = movesPlayed,
                seed = seed,
                nextBlockUid = nextBlockUid
            )
        }
    }
}
