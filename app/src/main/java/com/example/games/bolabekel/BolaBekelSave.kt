package com.example.games.bolabekel

import org.json.JSONArray
import org.json.JSONObject

/** Persistent per-child save data for Bola Bekel (stored via org.json, no Room migration). */
data class BolaBekelSave(
    val selectedSetId: String = BolaBekelSets.DEFAULT.id,
    val unlockedSets: Set<String> = setOf(BolaBekelSets.DEFAULT.id),
    val lastMode: BolaBekelMode = BolaBekelMode.SENDIRI,
    val lastCount: BolaBekelCount = BolaBekelCount.KLASIK,
    val lastSpeed: BolaBekelSpeed = BolaBekelSpeed.SANTAI,
    val gamesFinished: Int = 0,
    val hintShown: Boolean = false,
    val activeGame: BolaBekelState? = null
) {
    val selectedSet: BolaBekelSet
        get() = if (selectedSetId in unlockedSets) {
            BolaBekelSets.byId(selectedSetId)
        } else {
            BolaBekelSets.DEFAULT
        }

    fun unlockNextSet(): Pair<BolaBekelSave, BolaBekelSet?> {
        val nextLocked = BolaBekelSets.ALL.firstOrNull { it.id !in unlockedSets }
        val updatedUnlocked = if (nextLocked != null) unlockedSets + nextLocked.id else unlockedSets
        return copy(
            unlockedSets = updatedUnlocked,
            gamesFinished = gamesFinished + 1,
            activeGame = null
        ) to nextLocked
    }

    companion object
}

fun BolaBekelSave.toJsonString(): String {
    val root = JSONObject()
    root.put("selectedSetId", selectedSetId)
    root.put("unlockedSets", JSONArray(unlockedSets.toList()))
    root.put("lastMode", lastMode.name)
    root.put("lastCount", lastCount.name)
    root.put("lastSpeed", lastSpeed.name)
    root.put("gamesFinished", gamesFinished)
    root.put("hintShown", hintShown)
    activeGame?.let { root.put("activeGame", it.toJson()) }
    return root.toString()
}

fun BolaBekelSave.Companion.fromJsonString(raw: String?): BolaBekelSave {
    if (raw.isNullOrBlank()) return BolaBekelSave()
    return runCatching {
        val obj = JSONObject(raw)
        val unlocked = mutableSetOf(BolaBekelSets.DEFAULT.id)
        val arr = obj.optJSONArray("unlockedSets")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (BolaBekelSets.ALL.any { it.id == id }) unlocked.add(id)
            }
        }
        val selectedId = obj.optString("selectedSetId", BolaBekelSets.DEFAULT.id)
            .takeIf { it in unlocked } ?: BolaBekelSets.DEFAULT.id
        val lastMode = enumOrDefault(obj.optString("lastMode"), BolaBekelMode.SENDIRI)
        val lastCount = enumOrDefault(obj.optString("lastCount"), BolaBekelCount.KLASIK)
        val lastSpeed = enumOrDefault(obj.optString("lastSpeed"), BolaBekelSpeed.SANTAI)
        val gamesFinished = obj.optInt("gamesFinished", 0).coerceAtLeast(0)
        val hintShown = obj.optBoolean("hintShown", false)
        val activeGame = obj.optJSONObject("activeGame")?.let { gameFromJson(it) }
            ?.takeIf { !it.isFinished && BolaBekelEngine.isConsistent(it) }

        BolaBekelSave(
            selectedSetId = selectedId,
            unlockedSets = unlocked,
            lastMode = lastMode,
            lastCount = lastCount,
            lastSpeed = lastSpeed,
            gamesFinished = gamesFinished,
            hintShown = hintShown,
            activeGame = activeGame
        )
    }.getOrDefault(BolaBekelSave())
}

private fun BolaBekelState.toJson(): JSONObject = JSONObject().apply {
    put("count", count.name)
    put("mode", mode.name)
    put("speed", speed.name)
    // Always restore as READY so an interrupted mid-air ball never unfairly drops on resume.
    put("phase", if (phase == BolaBekelPhase.FINISHED) BolaBekelPhase.FINISHED.name else BolaBekelPhase.READY.name)
    put("currentTurn", currentTurn.name)
    put("seeds", JSONArray().apply {
        seeds.forEach { s ->
            put(
                JSONObject().apply {
                    put("id", s.id)
                    put("x", s.x.toDouble())
                    put("y", s.y.toDouble())
                    put("rot", s.rotationDeg.toDouble())
                    put("col", s.collected)
                }
            )
        }
    })
    put("p1", p1.toJson())
    put("p2", p2.toJson())
    put("firstTossMade", firstTossMade)
    put("totalTosses", totalTosses)
    put("seedRng", seedRng)
    winner?.let { put("winner", it.name) }
}

private fun BolaBekelPlayerProgress.toJson(): JSONObject = JSONObject().apply {
    put("stageIndex", stageIndex)
    put("stagesCompleted", stagesCompleted)
    put("totalPicked", totalPicked)
    put("cleanCatches", cleanCatches)
}

private fun progressFromJson(obj: JSONObject?): BolaBekelPlayerProgress {
    if (obj == null) return BolaBekelPlayerProgress()
    return BolaBekelPlayerProgress(
        stageIndex = obj.optInt("stageIndex", 0).coerceAtLeast(0),
        stagesCompleted = obj.optInt("stagesCompleted", 0).coerceAtLeast(0),
        totalPicked = obj.optInt("totalPicked", 0).coerceAtLeast(0),
        cleanCatches = obj.optInt("cleanCatches", 0).coerceAtLeast(0)
    )
}

private fun gameFromJson(obj: JSONObject): BolaBekelState? = runCatching {
    val count = enumOrDefault(obj.optString("count"), BolaBekelCount.KLASIK)
    val mode = enumOrDefault(obj.optString("mode"), BolaBekelMode.SENDIRI)
    val speed = enumOrDefault(obj.optString("speed"), BolaBekelSpeed.SANTAI)
    val phase = enumOrDefault(obj.optString("phase"), BolaBekelPhase.READY)
    val currentTurn = enumOrDefault(obj.optString("currentTurn"), BolaBekelPlayer.PEMAIN_1)
    val arr = obj.optJSONArray("seeds") ?: return null
    val seeds = ArrayList<BolaBekelSeed>(arr.length())
    for (i in 0 until arr.length()) {
        val s = arr.getJSONObject(i)
        seeds.add(
            BolaBekelSeed(
                id = s.getInt("id"),
                x = s.getDouble("x").toFloat(),
                y = s.getDouble("y").toFloat(),
                rotationDeg = s.optDouble("rot", 0.0).toFloat(),
                collected = s.optBoolean("col", false)
            )
        )
    }
    val winnerRaw = obj.optString("winner", "")
    val winner = if (winnerRaw.isNotBlank()) enumOrNull<BolaBekelPlayer>(winnerRaw) else null
    BolaBekelState(
        count = count,
        mode = mode,
        speed = speed,
        phase = phase,
        currentTurn = currentTurn,
        seeds = seeds,
        pickedIdsThisToss = emptyList(),
        p1 = progressFromJson(obj.optJSONObject("p1")),
        p2 = progressFromJson(obj.optJSONObject("p2")),
        firstTossMade = obj.optBoolean("firstTossMade", false),
        totalTosses = obj.optInt("totalTosses", 0).coerceAtLeast(0),
        seedRng = obj.optLong("seedRng", 101L),
        winner = winner,
        lastNotice = BolaBekelNotice.NONE
    )
}.getOrNull()

private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

private inline fun <reified T : Enum<T>> enumOrNull(name: String): T? =
    enumValues<T>().firstOrNull { it.name == name }
