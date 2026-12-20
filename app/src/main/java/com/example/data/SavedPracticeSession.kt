package com.example.data

import android.content.SharedPreferences
import com.example.data.model.PracticeItem
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

/**
 * Serializes a single practice item together with live-generated speech part lists,
 * which are @Json(ignore = true) on PracticeItem.
 */
@JsonClass(generateAdapter = true)
data class SavedPracticeItem(
    val item: PracticeItem,
    val audioParts: List<String>? = null,
    val explanationParts: List<String>? = null
) {
    fun toPracticeItem(): PracticeItem = item.copy(
        audioParts = audioParts,
        explanationParts = explanationParts
    )

    companion object {
        fun fromPracticeItem(item: PracticeItem): SavedPracticeItem = SavedPracticeItem(
            item = item,
            audioParts = item.audioParts,
            explanationParts = item.explanationParts
        )
    }
}

/**
 * Lightweight snapshot of an in-progress drill session so kids resume on the exact
 * question and score they left off on, across Back navigation and app restarts.
 */
@JsonClass(generateAdapter = true)
data class SavedPracticeSession(
    val topicId: String,
    val subjectId: String,
    val elementId: String,
    val elementName: String,
    val fase: String,
    val items: List<SavedPracticeItem>,
    val originalItemCount: Int,
    val currentIndex: Int,
    val retryQueuedIds: List<String> = emptyList(),
    val firstPassCorrectCount: Int = 0,
    val savedAt: Long = System.currentTimeMillis()
) {
    val isValidForResume: Boolean
        get() = items.isNotEmpty() &&
            originalItemCount in 1..items.size &&
            currentIndex in 1 until items.size

    val progressFraction: Float
        get() = if (items.isEmpty()) 0f
        else (currentIndex.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
}

object SavedPracticeSessionStore {
    private const val KEY_PREFIX = "saved_practice_c"

    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(SavedPracticeSession::class.java)

    private fun prefixFor(childId: Long): String = "$KEY_PREFIX${childId}_"

    private fun keyFor(childId: Long, topicId: String): String = "${prefixFor(childId)}$topicId"

    fun encode(session: SavedPracticeSession): String? =
        runCatching { adapter.toJson(session) }.getOrNull()

    fun decode(json: String?): SavedPracticeSession? {
        if (json.isNullOrBlank()) return null
        return runCatching { adapter.fromJson(json) }
            .getOrNull()
            ?.takeIf { it.isValidForResume }
    }

    fun load(prefs: SharedPreferences, childId: Long, topicId: String): SavedPracticeSession? =
        decode(prefs.getString(keyFor(childId, topicId), null))

    fun loadAllForChild(prefs: SharedPreferences, childId: Long): Map<String, SavedPracticeSession> {
        val prefix = prefixFor(childId)
        val result = linkedMapOf<String, SavedPracticeSession>()
        for ((key, value) in prefs.all) {
            if (!key.startsWith(prefix)) continue
            val decoded = decode(value as? String) ?: continue
            result[decoded.topicId] = decoded
        }
        return result
    }

    fun save(prefs: SharedPreferences, childId: Long, session: SavedPracticeSession) {
        if (!session.isValidForResume) return
        val encoded = encode(session) ?: return
        prefs.edit().putString(keyFor(childId, session.topicId), encoded).apply()
    }

    fun clear(prefs: SharedPreferences, childId: Long, topicId: String) {
        val key = keyFor(childId, topicId)
        if (prefs.contains(key)) {
            prefs.edit().remove(key).apply()
        }
    }

    fun clearAllForChild(prefs: SharedPreferences, childId: Long) {
        val prefix = prefixFor(childId)
        val keysToRemove = prefs.all.keys.filter { it.startsWith(prefix) }
        if (keysToRemove.isEmpty()) return
        val editor = prefs.edit()
        keysToRemove.forEach(editor::remove)
        editor.apply()
    }
}
