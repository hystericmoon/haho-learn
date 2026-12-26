package com.example.games.kelereng

import org.json.JSONArray
import org.json.JSONObject

/**
 * Resilient `org.json` codec for [KelerengSave].
 * Damaged or unexpected JSON safely resets to a clean default save.
 */
object KelerengSaveCodec {
    private const val VERSION = 1

    fun toJson(save: KelerengSave): String {
        val root = JSONObject()
        root.put("v", VERSION)
        val unlocked = JSONArray()
        val validIds = KelerengMarbleSet.entries.map { it.id }.toSet()
        save.unlockedSets
            .filter { it in validIds }
            .ifEmpty { listOf(KelerengMarbleSet.KACA_BELIMBING.id) }
            .forEach { unlocked.put(it) }
        root.put("unlocked", unlocked)
        root.put("selected", save.selectedSet.id)
        root.put("mode", save.lastMode.id)
        root.put("boardSize", save.lastBoardSize.id)
        root.put("level", save.lastLevel.id)
        root.put("hintShown", save.hintShown)
        root.put("gamesFinished", save.gamesFinished.coerceAtLeast(0))
        val active = save.activeGame
        if (active != null && !active.isFinished && KelerengEngine.isConsistent(active)) {
            root.put("active", encodeGame(active))
        }
        return root.toString()
    }

    fun fromJson(raw: String?): KelerengSave {
        if (raw.isNullOrBlank()) return KelerengSave()
        return runCatching {
            val root = JSONObject(raw)
            val validIds = KelerengMarbleSet.entries.map { it.id }.toSet()
            val unlocked = mutableSetOf(KelerengMarbleSet.KACA_BELIMBING.id)
            val arr = root.optJSONArray("unlocked")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id in validIds) unlocked.add(id)
                }
            }
            val selectedRaw = root.optString("selected", KelerengMarbleSet.KACA_BELIMBING.id)
            val selected = if (selectedRaw in unlocked) selectedRaw else KelerengMarbleSet.KACA_BELIMBING.id
            val mode = KelerengMode.fromId(root.optString("mode"))
            val boardSize = KelerengBoardSize.fromId(root.optString("boardSize"))
            val level = KelerengLevel.fromId(root.optString("level"))
            val hintShown = root.optBoolean("hintShown", false)
            val gamesFinished = root.optInt("gamesFinished", 0).coerceAtLeast(0)
            val activeGame = root.optJSONObject("active")?.let { decodeGame(it) }
                ?.takeIf { !it.isFinished && KelerengEngine.isConsistent(it) }
            KelerengSave(
                unlockedSets = unlocked,
                selectedSetId = selected,
                lastMode = mode,
                lastBoardSize = boardSize,
                lastLevel = level,
                hintShown = hintShown,
                gamesFinished = gamesFinished,
                activeGame = activeGame
            )
        }.getOrDefault(KelerengSave())
    }

    private fun encodeGame(state: KelerengState): JSONObject {
        val obj = JSONObject()
        obj.put("boardSize", state.boardSize.id)
        obj.put("mode", state.mode.id)
        obj.put("level", state.level.id)
        obj.put("shooter", encodeBody(state.shooter))
        val targetArr = JSONArray()
        state.targets.forEach { targetArr.put(encodeBody(it)) }
        obj.put("targets", targetArr)
        obj.put("turn", state.currentTurn.code)
        obj.put("s1", state.scoreP1)
        obj.put("s2", state.scoreP2)
        obj.put("firstShot", state.firstShotMade)
        obj.put("totalShots", state.totalShots)
        obj.put("streak", state.streakCount)
        obj.put("baseline", state.shooterAtBaseline)
        obj.put("winner", state.winner.code)
        obj.put("seed", state.seed)
        return obj
    }

    private fun decodeGame(obj: JSONObject): KelerengState? {
        val boardSize = KelerengBoardSize.fromId(obj.optString("boardSize"))
        val shooter = obj.optJSONObject("shooter")?.let { decodeBody(it, isShooter = true) } ?: return null
        val targetArr = obj.optJSONArray("targets") ?: return null
        if (targetArr.length() != boardSize.targetCount) return null
        val targets = mutableListOf<MarbleBody>()
        for (i in 0 until targetArr.length()) {
            val t = targetArr.optJSONObject(i)?.let { decodeBody(it, isShooter = false) } ?: return null
            targets.add(t)
        }
        return KelerengState(
            boardSize = boardSize,
            mode = KelerengMode.fromId(obj.optString("mode")),
            level = KelerengLevel.fromId(obj.optString("level")),
            shooter = shooter,
            targets = targets,
            currentTurn = KelerengPlayer.fromCode(obj.optInt("turn", 1)),
            scoreP1 = obj.optInt("s1", 0).coerceAtLeast(0),
            scoreP2 = obj.optInt("s2", 0).coerceAtLeast(0),
            firstShotMade = obj.optBoolean("firstShot", false),
            totalShots = obj.optInt("totalShots", 0).coerceAtLeast(0),
            streakCount = obj.optInt("streak", 0).coerceAtLeast(0),
            shooterAtBaseline = obj.optBoolean("baseline", true),
            winner = KelerengWinner.fromCode(obj.optInt("winner", 0)),
            lastNotice = KelerengNotice.NONE,
            lastKnockedOutCount = 0,
            seed = obj.optLong("seed", 1L)
        )
    }

    private fun encodeBody(b: MarbleBody): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("x", b.x.toDouble())
        put("y", b.y.toDouble())
        put("r", b.radius.toDouble())
        put("m", b.mass.toDouble())
        put("in", b.inPlay)
        put("si", b.spriteIndex)
    }

    private fun decodeBody(obj: JSONObject, isShooter: Boolean): MarbleBody? {
        val x = obj.optDouble("x", Double.NaN).toFloat()
        val y = obj.optDouble("y", Double.NaN).toFloat()
        val r = obj.optDouble("r", if (isShooter) KelerengEngine.SHOOTER_RADIUS.toDouble() else KelerengEngine.TARGET_RADIUS.toDouble()).toFloat()
        val m = obj.optDouble("m", if (isShooter) KelerengEngine.SHOOTER_MASS.toDouble() else KelerengEngine.TARGET_MASS.toDouble()).toFloat()
        if (!x.isFinite() || !y.isFinite() || !r.isFinite() || r <= 0f || !m.isFinite() || m <= 0f) return null
        return MarbleBody(
            id = obj.optInt("id", if (isShooter) KelerengEngine.SHOOTER_ID else 1),
            x = x.coerceIn(-KelerengEngine.COURT_HALF_X, KelerengEngine.COURT_HALF_X),
            y = y.coerceIn(-KelerengEngine.COURT_HALF_Y, KelerengEngine.COURT_HALF_Y),
            radius = r,
            mass = m,
            isShooter = isShooter,
            inPlay = obj.optBoolean("in", true),
            spriteIndex = obj.optInt("si", 0).coerceIn(0, 4)
        )
    }
}

fun KelerengSave.toJsonString(): String = KelerengSaveCodec.toJson(this)

fun KelerengSave.Companion.fromJsonString(raw: String?): KelerengSave = KelerengSaveCodec.fromJson(raw)

fun KelerengSave.unlockNextSet(): Pair<KelerengSave, KelerengMarbleSet?> {
    val locked = KelerengMarbleSet.entries.firstOrNull { it.id !in unlockedSets }
    return if (locked != null) {
        copy(
            unlockedSets = unlockedSets + locked.id,
            gamesFinished = gamesFinished + 1
        ) to locked
    } else {
        copy(gamesFinished = gamesFinished + 1) to null
    }
}
