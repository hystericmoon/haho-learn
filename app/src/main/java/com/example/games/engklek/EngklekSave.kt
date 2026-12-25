package com.example.games.engklek

import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent state for Engklek: won houses per court (max 8 each, 24 total),
 * last menu choices, one-time hint flags, and optional unfinished game.
 *
 * Uses `org.json` only. Damaged data returns a fresh save, never a crash.
 */
data class EngklekSave(
    val housesByCourt: Map<EngklekCourt, Set<Int>> = emptyMap(),
    val lastMode: EngklekMode = EngklekMode.SOLO,
    val lastCourt: EngklekCourt = EngklekCourt.GUNUNG,
    val lastLevel: EngklekLevel = EngklekLevel.SANTAI,
    val lastGaco: EngklekGaco = EngklekGaco.GENTENG,
    val shownHints: Set<String> = emptySet(),
    val hasPlayedOnce: Boolean = false,
    val activeGame: EngklekGameState? = null
) {
    fun housesOn(court: EngklekCourt): Set<Int> = housesByCourt[court].orEmpty()

    fun totalHouses(): Int = EngklekCourt.entries.sumOf { housesOn(it).size }

    fun withHouseAwarded(court: EngklekCourt, box: Int): EngklekSave {
        val nextSet = (housesOn(court) + box).filter { it in 1..EngklekCourt.TOTAL_BOXES }.toSet()
        val nextMap = housesByCourt.toMutableMap().apply { put(court, nextSet) }
        return copy(
            housesByCourt = nextMap,
            hasPlayedOnce = true,
            activeGame = null
        )
    }

    fun withHintShown(hintKey: String): EngklekSave =
        if (hintKey in shownHints) this else copy(shownHints = shownHints + hintKey)

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("version", SAVE_VERSION)
        root.put("lastMode", lastMode.id)
        root.put("lastCourt", lastCourt.id)
        root.put("lastLevel", lastLevel.id)
        root.put("lastGaco", lastGaco.id)
        root.put("hasPlayedOnce", hasPlayedOnce)

        val housesObj = JSONObject()
        for (court in EngklekCourt.entries) {
            val arr = JSONArray()
            for (b in housesOn(court).sorted()) {
                arr.put(b)
            }
            housesObj.put(court.id, arr)
        }
        root.put("housesByCourt", housesObj)

        val hintsArr = JSONArray()
        for (h in shownHints.sorted()) {
            hintsArr.put(h)
        }
        root.put("shownHints", hintsArr)

        val game = activeGame?.takeIf { !it.isFinished }
        if (game != null) {
            root.put("activeGame", encodeGameState(game))
        }
        return root.toString()
    }

    private fun encodeGameState(g: EngklekGameState): JSONObject = JSONObject().apply {
        put("court", g.court.id)
        put("mode", g.mode.id)
        put("level", g.level.id)
        put("gaco", g.gaco.id)
        put("currentPlayer", g.currentPlayer.id)
        put("phase", g.phase.id)
        put("p1", encodePlayer(g.p1))
        put("p2", encodePlayer(g.p2))
        put("standingStepIndex", g.standingStepIndex)
        put("landedBoxes", JSONArray().apply { g.landedBoxesInCurrentStep.forEach { put(it) } })
        put("goingBack", g.goingBack)
        put("nextFootLeft", g.nextFootLeft)
        put("gacoPickedUp", g.gacoPickedUp)
        put("awardedHouseBox", g.awardedHouseBox ?: JSONObject.NULL)
        put("winner", g.winner?.id ?: JSONObject.NULL)
        put("firstTossLanded", g.firstTossLanded)
        put("rngSeed", g.rngSeed)
        put("totalLandings", g.totalLandings)
    }

    private fun encodePlayer(p: EngklekPlayerState): JSONObject = JSONObject().apply {
        put("targetBox", p.targetBox)
        put("gacoBox", p.gacoBox ?: JSONObject.NULL)
        put("missesInRow", p.missesInRow)
        put("lostTurnsThisRound", p.lostTurnsThisRound)
        put("mistakesThisRound", p.mistakesThisRound)
        put("tantanganResetsThisRound", p.tantanganResetsThisRound)
        put("roundFlowers", p.roundFlowers)
    }

    companion object {
        private const val SAVE_VERSION = 1

        const val HINT_FIRST_TOSS = "first_toss"
        const val HINT_FIRST_HOP = "first_hop"
        const val HINT_DOUBLE_STEP = "double_step"
        const val HINT_TOP = "top"
        const val HINT_PICKUP = "pickup"

        fun fromJsonString(raw: String?): EngklekSave {
            if (raw.isNullOrBlank()) return EngklekSave()
            return try {
                val root = JSONObject(raw)
                val lastMode = EngklekMode.fromId(root.optString("lastMode", "")) ?: EngklekMode.SOLO
                val lastCourt = EngklekCourt.fromId(root.optString("lastCourt", "")) ?: EngklekCourt.GUNUNG
                val lastLevel = EngklekLevel.fromId(root.optString("lastLevel", "")) ?: EngklekLevel.SANTAI
                val lastGaco = EngklekGaco.fromId(root.optString("lastGaco", "")) ?: EngklekGaco.GENTENG
                val hasPlayedOnce = root.optBoolean("hasPlayedOnce", false)

                val housesMap = mutableMapOf<EngklekCourt, Set<Int>>()
                val housesObj = root.optJSONObject("housesByCourt")
                if (housesObj != null) {
                    for (court in EngklekCourt.entries) {
                        val arr = housesObj.optJSONArray(court.id) ?: continue
                        val set = mutableSetOf<Int>()
                        for (i in 0 until arr.length()) {
                            val box = arr.optInt(i, -1)
                            if (box in 1..EngklekCourt.TOTAL_BOXES) set.add(box)
                        }
                        if (set.isNotEmpty()) housesMap[court] = set
                    }
                }

                val hints = mutableSetOf<String>()
                val hintsArr = root.optJSONArray("shownHints")
                if (hintsArr != null) {
                    for (i in 0 until hintsArr.length()) {
                        val h = hintsArr.optString(i, "")
                        if (h.isNotEmpty()) hints.add(h)
                    }
                }

                val activeGame = parseGameState(root.optJSONObject("activeGame"))

                EngklekSave(
                    housesByCourt = housesMap,
                    lastMode = lastMode,
                    lastCourt = lastCourt,
                    lastLevel = lastLevel,
                    lastGaco = lastGaco,
                    shownHints = hints,
                    hasPlayedOnce = hasPlayedOnce,
                    activeGame = activeGame
                )
            } catch (_: Throwable) {
                EngklekSave()
            }
        }

        private fun parseGameState(obj: JSONObject?): EngklekGameState? {
            if (obj == null) return null
            val court = EngklekCourt.fromId(obj.optString("court", "")) ?: return null
            val mode = EngklekMode.fromId(obj.optString("mode", "")) ?: return null
            val level = EngklekLevel.fromId(obj.optString("level", "")) ?: return null
            val gaco = EngklekGaco.fromId(obj.optString("gaco", "")) ?: return null
            val currentPlayer = EngklekPlayer.fromId(obj.optString("currentPlayer", "")) ?: return null
            val phase = EngklekPhase.fromId(obj.optString("phase", "")) ?: return null
            if (phase == EngklekPhase.FINISHED) return null

            val p1 = parsePlayer(obj.optJSONObject("p1")) ?: return null
            val p2 = parsePlayer(obj.optJSONObject("p2")) ?: return null
            val standingStep = obj.optInt("standingStepIndex", EngklekEngine.STEP_START)
                .coerceIn(EngklekEngine.STEP_START, EngklekEngine.STEP_TOP)
            val landedSet = mutableSetOf<Int>()
            val landedArr = obj.optJSONArray("landedBoxes")
            if (landedArr != null) {
                for (i in 0 until landedArr.length()) {
                    val b = landedArr.optInt(i, -1)
                    if (b in 0..EngklekCourt.BOX_TOP) landedSet.add(b)
                }
            }
            val awardedRaw = if (obj.isNull("awardedHouseBox")) null else obj.optInt("awardedHouseBox", -1)
            val awarded = awardedRaw?.takeIf { it in 1..EngklekCourt.TOTAL_BOXES }
            val winner = if (obj.isNull("winner")) null else EngklekPlayer.fromId(obj.optString("winner", ""))

            return EngklekGameState(
                court = court,
                mode = mode,
                level = level,
                gaco = gaco,
                currentPlayer = currentPlayer,
                phase = phase,
                p1 = p1,
                p2 = p2,
                standingStepIndex = standingStep,
                landedBoxesInCurrentStep = landedSet,
                goingBack = obj.optBoolean("goingBack", false),
                nextFootLeft = obj.optBoolean("nextFootLeft", true),
                gacoPickedUp = obj.optBoolean("gacoPickedUp", false),
                lastLandingMs = -1L,
                recentHopIntervalsMs = emptyList(),
                iramaActive = false,
                awardedHouseBox = awarded,
                winner = winner,
                firstTossLanded = obj.optBoolean("firstTossLanded", false),
                rngSeed = obj.optLong("rngSeed", 1L),
                totalLandings = obj.optInt("totalLandings", 0).coerceAtLeast(0)
            )
        }

        private fun parsePlayer(obj: JSONObject?): EngklekPlayerState? {
            if (obj == null) return null
            val target = obj.optInt("targetBox", 1).coerceIn(1, EngklekCourt.TOTAL_ROUNDS)
            val gacoBoxRaw = if (obj.isNull("gacoBox")) null else obj.optInt("gacoBox", -1)
            val gacoBox = gacoBoxRaw?.takeIf { it in 1..EngklekCourt.TOTAL_BOXES }
            return EngklekPlayerState(
                targetBox = target,
                gacoBox = gacoBox,
                missesInRow = obj.optInt("missesInRow", 0).coerceAtLeast(0),
                lostTurnsThisRound = obj.optInt("lostTurnsThisRound", 0).coerceAtLeast(0),
                mistakesThisRound = obj.optInt("mistakesThisRound", 0).coerceAtLeast(0),
                tantanganResetsThisRound = obj.optInt("tantanganResetsThisRound", 0).coerceAtLeast(0),
                roundFlowers = obj.optInt("roundFlowers", 0).coerceAtLeast(0)
            )
        }
    }
}
