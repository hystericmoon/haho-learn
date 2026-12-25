package com.example.games.congklak

import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent state for Congklak: unlocked seed sets, active seed set, last menu choices,
 * first-play flag, and optional unfinished game.
 *
 * Serializes to and from JSON using `org.json` only. Corrupted or unknown input
 * returns a safe default save and never crashes.
 */
data class CongklakSave(
    val unlockedSeedIds: Set<String> = CongklakSeedSet.defaultUnlockedIds,
    val selectedSeedId: String = CongklakSeedSet.SAWO.id,
    val lastMode: CongklakMode = CongklakMode.VS_HAHO,
    val lastBoardSize: CongklakBoardSize = CongklakBoardSize.SMALL,
    val lastDifficulty: CongklakDifficulty = CongklakDifficulty.EASY,
    val hasPlayedOnce: Boolean = false,
    val activeGame: CongklakGameState? = null
) {
    val selectedSeedSet: CongklakSeedSet
        get() = CongklakSeedSet.fromId(selectedSeedId)
            ?.takeIf { it.id in unlockedSeedIds }
            ?: CongklakSeedSet.SAWO

    /** Returns an updated save after a game finishes, unlocking the next seed set if any. */
    fun withFinishedGame(): Pair<CongklakSave, CongklakSeedSet?> {
        val newlyUnlocked = CongklakSeedSet.nextLocked(unlockedSeedIds)
        val nextUnlocked = if (newlyUnlocked != null) {
            unlockedSeedIds + newlyUnlocked.id
        } else {
            unlockedSeedIds
        }
        val nextSave = copy(
            unlockedSeedIds = nextUnlocked,
            hasPlayedOnce = true,
            activeGame = null
        )
        return nextSave to newlyUnlocked
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("version", SAVE_VERSION)
        root.put("selectedSeedId", selectedSeedSet.id)
        root.put("lastMode", lastMode.id)
        root.put("lastBoardSize", lastBoardSize.id)
        root.put("lastDifficulty", lastDifficulty.id)
        root.put("hasPlayedOnce", hasPlayedOnce)

        val unlockedArr = JSONArray()
        for (set in CongklakSeedSet.entries) {
            if (set.id in unlockedSeedIds || set == CongklakSeedSet.SAWO) {
                unlockedArr.put(set.id)
            }
        }
        root.put("unlockedSeedIds", unlockedArr)

        val game = activeGame?.takeIf { !it.isFinished }
        if (game != null) {
            val gObj = JSONObject()
            gObj.put("boardSize", game.boardSize.id)
            gObj.put("mode", game.mode.id)
            gObj.put("difficulty", game.difficulty.id)
            gObj.put("currentPlayer", game.currentPlayer.id)
            gObj.put("movesPlayed", game.movesPlayed)
            gObj.put("rngSeed", game.rngSeed)
            val pitsArr = JSONArray()
            for (count in game.pits) {
                pitsArr.put(count)
            }
            gObj.put("pits", pitsArr)
            root.put("activeGame", gObj)
        }
        return root.toString()
    }

    companion object {
        private const val SAVE_VERSION = 1

        fun fromJsonString(raw: String?): CongklakSave {
            if (raw.isNullOrBlank()) return CongklakSave()
            return try {
                val root = JSONObject(raw)
                val unlocked = LinkedHashSet<String>().apply {
                    add(CongklakSeedSet.SAWO.id)
                }
                val unlockedArr = root.optJSONArray("unlockedSeedIds")
                if (unlockedArr != null) {
                    for (i in 0 until unlockedArr.length()) {
                        val id = unlockedArr.optString(i, "")
                        if (CongklakSeedSet.fromId(id) != null) {
                            unlocked.add(id)
                        }
                    }
                }
                val selectedRaw = root.optString("selectedSeedId", CongklakSeedSet.SAWO.id)
                val selectedId = if (selectedRaw in unlocked) selectedRaw else CongklakSeedSet.SAWO.id
                val lastMode = CongklakMode.fromId(root.optString("lastMode", "")) ?: CongklakMode.VS_HAHO
                val lastBoardSize = CongklakBoardSize.fromId(root.optString("lastBoardSize", ""))
                    ?: CongklakBoardSize.SMALL
                val lastDifficulty = CongklakDifficulty.fromId(root.optString("lastDifficulty", ""))
                    ?: CongklakDifficulty.EASY
                val hasPlayedOnce = root.optBoolean("hasPlayedOnce", unlocked.size > 1)
                val activeGame = parseActiveGame(root.optJSONObject("activeGame"))

                CongklakSave(
                    unlockedSeedIds = unlocked,
                    selectedSeedId = selectedId,
                    lastMode = lastMode,
                    lastBoardSize = lastBoardSize,
                    lastDifficulty = lastDifficulty,
                    hasPlayedOnce = hasPlayedOnce,
                    activeGame = activeGame
                )
            } catch (_: Throwable) {
                CongklakSave()
            }
        }

        private fun parseActiveGame(obj: JSONObject?): CongklakGameState? {
            if (obj == null) return null
            val boardSize = CongklakBoardSize.fromId(obj.optString("boardSize", "")) ?: return null
            val mode = CongklakMode.fromId(obj.optString("mode", "")) ?: return null
            val difficulty = CongklakDifficulty.fromId(obj.optString("difficulty", "")) ?: return null
            val currentPlayer = CongklakPlayer.fromId(obj.optString("currentPlayer", "")) ?: return null
            val pitsArr = obj.optJSONArray("pits") ?: return null
            if (pitsArr.length() != boardSize.totalPits) return null

            val pits = ArrayList<Int>(boardSize.totalPits)
            var sum = 0
            for (i in 0 until pitsArr.length()) {
                val count = pitsArr.optInt(i, -1)
                if (count < 0) return null
                pits.add(count)
                sum += count
            }
            if (sum != boardSize.totalSeeds) return null

            // Validate that the current player still has at least one playable hole.
            val hasPlayable = boardSize.holeRangeOf(currentPlayer).any { pits[it] > 0 }
            if (!hasPlayable) return null

            val movesPlayed = obj.optInt("movesPlayed", 0).coerceAtLeast(0)
            val rngSeed = obj.optLong("rngSeed", 1L)
            return CongklakGameState(
                boardSize = boardSize,
                mode = mode,
                difficulty = difficulty,
                pits = pits,
                currentPlayer = currentPlayer,
                movesPlayed = movesPlayed,
                isFinished = false,
                rngSeed = rngSeed
            )
        }
    }
}
