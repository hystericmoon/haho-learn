package com.example.games.layangan

import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent state for Layangan: unlocked paper motifs, chosen motif,
 * last menu choices, one-time hint flags, best altitude, and optional unfinished flight.
 *
 * Uses `org.json` only. Damaged JSON always returns a fresh default save, never a crash.
 */
data class LayanganSave(
    val unlockedMotifs: Set<LayanganMotif> = setOf(LayanganMotif.MERAH_KREM),
    val selectedMotif: LayanganMotif = LayanganMotif.MERAH_KREM,
    val lastMode: LayanganMode = LayanganMode.SOLO,
    val lastLevel: LayanganLevel = LayanganLevel.SANTAI,
    val lastShape: LayanganShape = LayanganShape.WAJIK,
    val lastSky: LayanganSky = LayanganSky.PADANG,
    val bestAltitudeMeters: Int = 0,
    val shownHints: Set<String> = emptySet(),
    val activeGame: LayanganState? = null
) {
    /** Unlock the next motif in catalog order after any finished flight. */
    fun withFlightFinished(peakAltitudeMeters: Int): Pair<LayanganSave, LayanganMotif?> {
        val nextLocked = LayanganMotif.entries.firstOrNull { it !in unlockedMotifs }
        val nextUnlocked = if (nextLocked != null) unlockedMotifs + nextLocked else unlockedMotifs
        val nextSave = copy(
            unlockedMotifs = nextUnlocked,
            bestAltitudeMeters = maxOf(bestAltitudeMeters, peakAltitudeMeters.coerceIn(0, 100)),
            activeGame = null
        )
        return nextSave to nextLocked
    }

    fun withHintShown(hintKey: String): LayanganSave =
        if (hintKey in shownHints) this else copy(shownHints = shownHints + hintKey)

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("version", SAVE_VERSION)
        root.put("selectedMotif", selectedMotif.id)
        root.put("lastMode", lastMode.id)
        root.put("lastLevel", lastLevel.id)
        root.put("lastShape", lastShape.id)
        root.put("lastSky", lastSky.id)
        root.put("bestAltitudeMeters", bestAltitudeMeters.coerceIn(0, 100))

        val motifsArr = JSONArray()
        for (m in unlockedMotifs.sortedBy { it.ordinal }) {
            motifsArr.put(m.id)
        }
        root.put("unlockedMotifs", motifsArr)

        val hintsArr = JSONArray()
        for (h in shownHints.sorted()) {
            hintsArr.put(h)
        }
        root.put("shownHints", hintsArr)

        val game = activeGame?.takeIf { !it.isFinished && it.hasStartedRound }
        if (game != null) {
            root.put("activeGame", encodeState(game))
        }
        return root.toString()
    }

    private fun encodeState(g: LayanganState): JSONObject = JSONObject().apply {
        put("mode", g.mode.id)
        put("level", g.level.id)
        put("shape", g.shape.id)
        put("sky", g.sky.id)
        put("motif", g.motif.id)
        put("currentPlayer", g.currentPlayer.id)
        put("p1", encodeScore(g.p1))
        put("p2", encodeScore(g.p2))
        put("kiteX", g.kiteX.toDouble())
        put("kiteY", g.kiteY.toDouble())
        put("kiteVx", g.kiteVx.toDouble())
        put("kiteVy", g.kiteVy.toDouble())
        put("angleDeg", g.angleDeg.toDouble())
        put("tension", g.tension.toDouble())
        put("windDir", g.windDir.toDouble())
        put("windStrength", g.windStrength.toDouble())
        put("elapsedSec", g.elapsedSec.toDouble())
        put("tailPhase", g.tailPhase.toDouble())
        put("hoopsCollected", g.hoopsCollected)
        put("totalHoopsTarget", g.totalHoopsTarget)
        put("activeHoop", JSONObject().apply {
            put("index", g.activeHoop.index)
            put("x", g.activeHoop.x.toDouble())
            put("y", g.activeHoop.y.toDouble())
            put("radius", g.activeHoop.radius.toDouble())
            put("phase", g.activeHoop.phase.toDouble())
        })
        put("clouds", JSONArray().apply {
            g.clouds.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("x", c.x.toDouble())
                    put("y", c.y.toDouble())
                    put("width", c.width.toDouble())
                    put("height", c.height.toDouble())
                    put("speed", c.speed.toDouble())
                })
            }
        })
        put("altitudeMeters", g.altitudeMeters)
        put("peakAltitudeMeters", g.peakAltitudeMeters)
        put("pullsUsedInTurn", g.pullsUsedInTurn)
        put("maxPullsPerTurn", g.maxPullsPerTurn)
        put("settlingTurnEnd", g.settlingTurnEnd)
        put("settleRemainingSec", g.settleRemainingSec.toDouble())
        put("hasStartedRound", g.hasStartedRound)
        put("rngSeed", g.rngSeed)
    }

    private fun encodeScore(s: LayanganPlayerScore): JSONObject = JSONObject().apply {
        put("hoopsCollected", s.hoopsCollected)
        put("peakAltitudeMeters", s.peakAltitudeMeters)
        put("turnsCompleted", s.turnsCompleted)
    }

    companion object {
        private const val SAVE_VERSION = 1

        const val HINT_PULL = "pull"
        const val HINT_RELEASE = "release"
        const val HINT_HOOP = "hoop"

        fun fromJsonString(raw: String?): LayanganSave {
            if (raw.isNullOrBlank()) return LayanganSave()
            return try {
                val root = JSONObject(raw)
                val unlocked = mutableSetOf(LayanganMotif.MERAH_KREM)
                val motifsArr = root.optJSONArray("unlockedMotifs")
                if (motifsArr != null) {
                    for (i in 0 until motifsArr.length()) {
                        LayanganMotif.fromId(motifsArr.optString(i, ""))?.let { unlocked.add(it) }
                    }
                }
                val selectedRaw = LayanganMotif.fromId(root.optString("selectedMotif", ""))
                val selected = if (selectedRaw != null && selectedRaw in unlocked) {
                    selectedRaw
                } else {
                    LayanganMotif.MERAH_KREM
                }
                val lastMode = LayanganMode.fromId(root.optString("lastMode", "")) ?: LayanganMode.SOLO
                val lastLevel = LayanganLevel.fromId(root.optString("lastLevel", "")) ?: LayanganLevel.SANTAI
                val lastShape = LayanganShape.fromId(root.optString("lastShape", "")) ?: LayanganShape.WAJIK
                val lastSky = LayanganSky.fromId(root.optString("lastSky", "")) ?: LayanganSky.PADANG
                val bestAlt = root.optInt("bestAltitudeMeters", 0).coerceIn(0, 100)

                val hints = mutableSetOf<String>()
                val hintsArr = root.optJSONArray("shownHints")
                if (hintsArr != null) {
                    for (i in 0 until hintsArr.length()) {
                        val h = hintsArr.optString(i, "")
                        if (h.isNotEmpty()) hints.add(h)
                    }
                }

                val activeGame = parseState(root.optJSONObject("activeGame"))

                LayanganSave(
                    unlockedMotifs = unlocked,
                    selectedMotif = selected,
                    lastMode = lastMode,
                    lastLevel = lastLevel,
                    lastShape = lastShape,
                    lastSky = lastSky,
                    bestAltitudeMeters = bestAlt,
                    shownHints = hints,
                    activeGame = activeGame
                )
            } catch (_: Throwable) {
                LayanganSave()
            }
        }

        private fun parseState(obj: JSONObject?): LayanganState? {
            if (obj == null) return null
            val mode = LayanganMode.fromId(obj.optString("mode", "")) ?: return null
            val level = LayanganLevel.fromId(obj.optString("level", "")) ?: return null
            val shape = LayanganShape.fromId(obj.optString("shape", "")) ?: return null
            val sky = LayanganSky.fromId(obj.optString("sky", "")) ?: return null
            val motif = LayanganMotif.fromId(obj.optString("motif", "")) ?: return null
            val player = LayanganPlayer.fromId(obj.optString("currentPlayer", "")) ?: return null
            val hasStarted = obj.optBoolean("hasStartedRound", false)
            if (!hasStarted) return null

            val hoopObj = obj.optJSONObject("activeHoop") ?: return null
            val hoop = LayanganHoop(
                index = hoopObj.optInt("index", 1).coerceAtLeast(1),
                x = safeFloat(hoopObj.optDouble("x", 0.5), 0.5f).coerceIn(0.18f, 0.82f),
                y = safeFloat(hoopObj.optDouble("y", 0.45), 0.45f).coerceIn(0.28f, 0.82f),
                radius = safeFloat(hoopObj.optDouble("radius", 0.095), 0.095f).coerceIn(0.05f, 0.14f),
                phase = safeFloat(hoopObj.optDouble("phase", 0.0), 0f)
            )

            val clouds = mutableListOf<LayanganCloud>()
            val cloudsArr = obj.optJSONArray("clouds")
            if (cloudsArr != null) {
                for (i in 0 until cloudsArr.length()) {
                    val c = cloudsArr.optJSONObject(i) ?: continue
                    clouds.add(
                        LayanganCloud(
                            id = c.optInt("id", i),
                            x = safeFloat(c.optDouble("x", 0.5), 0.5f).coerceIn(-0.2f, 1.2f),
                            y = safeFloat(c.optDouble("y", 0.55), 0.55f).coerceIn(0.25f, 0.85f),
                            width = safeFloat(c.optDouble("width", 0.2), 0.2f).coerceIn(0.10f, 0.35f),
                            height = safeFloat(c.optDouble("height", 0.095), 0.095f).coerceIn(0.05f, 0.18f),
                            speed = safeFloat(c.optDouble("speed", 0.025), 0.025f).coerceIn(0.005f, 0.12f)
                        )
                    )
                }
            }

            val totalTarget = obj.optInt("totalHoopsTarget", LayanganEngine.SOLO_HOOPS_TARGET).coerceIn(1, 10)
            return LayanganState(
                mode = mode,
                level = level,
                shape = shape,
                sky = sky,
                motif = motif,
                currentPlayer = player,
                p1 = parseScore(obj.optJSONObject("p1")),
                p2 = parseScore(obj.optJSONObject("p2")),
                kiteX = safeFloat(obj.optDouble("kiteX", 0.5), 0.5f).coerceIn(LayanganEngine.MIN_X, LayanganEngine.MAX_X),
                kiteY = safeFloat(obj.optDouble("kiteY", 0.24), 0.24f).coerceIn(LayanganEngine.MIN_Y, LayanganEngine.MAX_Y),
                kiteVx = safeFloat(obj.optDouble("kiteVx", 0.0), 0f).coerceIn(-0.5f, 0.5f),
                kiteVy = safeFloat(obj.optDouble("kiteVy", 0.0), 0f).coerceIn(-0.5f, 0.5f),
                angleDeg = safeFloat(obj.optDouble("angleDeg", 0.0), 0f).coerceIn(-35f, 35f),
                tension = safeFloat(obj.optDouble("tension", 0.15), 0.15f).coerceIn(0.08f, 1f),
                windDir = if (obj.optDouble("windDir", 1.0) >= 0.0) 1f else -1f,
                windStrength = safeFloat(obj.optDouble("windStrength", 0.22), 0.22f).coerceIn(0.05f, 0.6f),
                elapsedSec = safeFloat(obj.optDouble("elapsedSec", 0.0), 0f).coerceAtLeast(0f),
                tailPhase = safeFloat(obj.optDouble("tailPhase", 0.0), 0f),
                hoopsCollected = obj.optInt("hoopsCollected", 0).coerceIn(0, totalTarget),
                totalHoopsTarget = totalTarget,
                activeHoop = hoop,
                clouds = clouds,
                altitudeMeters = obj.optInt("altitudeMeters", 10).coerceIn(0, 100),
                peakAltitudeMeters = obj.optInt("peakAltitudeMeters", 10).coerceIn(0, 100),
                pullsUsedInTurn = obj.optInt("pullsUsedInTurn", 0).coerceIn(0, 12),
                maxPullsPerTurn = obj.optInt("maxPullsPerTurn", LayanganEngine.TWO_PLAYER_PULLS_PER_TURN).coerceIn(1, 12),
                settlingTurnEnd = obj.optBoolean("settlingTurnEnd", false),
                settleRemainingSec = safeFloat(obj.optDouble("settleRemainingSec", 0.0), 0f).coerceIn(0f, 3f),
                hasStartedRound = true,
                isFinished = false,
                rngSeed = obj.optLong("rngSeed", 104729L)
            )
        }

        private fun parseScore(obj: JSONObject?): LayanganPlayerScore {
            if (obj == null) return LayanganPlayerScore()
            return LayanganPlayerScore(
                hoopsCollected = obj.optInt("hoopsCollected", 0).coerceAtLeast(0),
                peakAltitudeMeters = obj.optInt("peakAltitudeMeters", 0).coerceIn(0, 100),
                turnsCompleted = obj.optInt("turnsCompleted", 0).coerceIn(0, 4)
            )
        }

        private fun safeFloat(value: Double, fallback: Float): Float =
            if (value.isNaN() || value.isInfinite()) fallback else value.toFloat()
    }
}
