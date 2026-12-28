package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.io.File

@JsonClass(generateAdapter = true)
data class StoryInteractiveProp(
    val id: String,
    val label: String,
    val reaction: String,
    val kind: String // "lantern" | "scroll" | "palm" | "water" | "star" | "book" | "dates"
)

@JsonClass(generateAdapter = true)
data class StoryPage(
    val text: String,
    val sceneTheme: String, // "desert_night" | "oasis_well" | "lantern_study" | "olive_garden" | "madinah_courtyard" | "warm_home"
    val caption: String,
    val props: List<StoryInteractiveProp> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StoryItem(
    val id: String,
    val title: String,
    val category: String, // "sirah" | "sahabat" | "ulama"
    val categoryLabel: String,
    val readingMinutes: String,
    val source: String,
    val hikmah: String,
    val accentKey: String,
    val pages: List<StoryPage>
)

@JsonClass(generateAdapter = true)
data class StoryCollection(
    val version: Int = 1,
    val stories: List<StoryItem> = emptyList()
)

/**
 * Loads the 12-story pilot library of child-filtered Sirah, Sahabat, and Salaf/Ulama stories.
 * Prefers downloaded modular pack in `filesDir/content_packs/stories/` if present, else bundled asset.
 */
object StoryCatalog {
    const val ASSET_PATH = "content/stories/kisah_teladan.json"
    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(StoryCollection::class.java)

    val VALID_CATEGORIES = setOf("sirah", "sahabat", "ulama")
    val VALID_THEMES = setOf(
        "desert_night",
        "oasis_well",
        "lantern_study",
        "olive_garden",
        "madinah_courtyard",
        "warm_home"
    )

    fun parseJson(json: String): List<StoryItem> =
        runCatching { adapter.fromJson(json)?.stories.orEmpty() }.getOrDefault(emptyList())

    /** Normalizes symbols like `ﷺ` into natural Indonesian speech for TTS/voice packs. */
    fun spokenText(raw: String): String = raw
        .replace("ﷺ", " shallallahu alaihi wasallam ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /**
     * Splits a story page into two balanced, readable paragraphs without altering [spokenText].
     * Preserves explicit blank-line breaks; otherwise splits at the sentence boundary closest
     * to the middle (or after a colon on single-sentence pages).
     */
    fun paragraphsFor(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val explicit = trimmed.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        if (explicit.size >= 2) return explicit

        val sentences = trimmed.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.size >= 2) {
            val midChars = trimmed.length / 2
            var bestSplit = 1
            var running = 0
            var bestDiff = Int.MAX_VALUE
            for (i in 0 until sentences.lastIndex) {
                running += sentences[i].length + 1
                val diff = kotlin.math.abs(running - midChars)
                if (diff < bestDiff) {
                    bestDiff = diff
                    bestSplit = i + 1
                }
            }
            return listOf(
                sentences.subList(0, bestSplit).joinToString(" "),
                sentences.subList(bestSplit, sentences.size).joinToString(" ")
            )
        }

        val colonIdx = trimmed.indexOf(": ")
        if (colonIdx in 19 until (trimmed.length - 18)) {
            return listOf(
                trimmed.substring(0, colonIdx + 1).trim(),
                trimmed.substring(colonIdx + 2).trim()
            )
        }
        return listOf(trimmed)
    }

    fun loadStories(context: Context): List<StoryItem> {
        val packFile = File(context.filesDir, "content_packs/stories/kisah_teladan.json")
        if (packFile.exists() && packFile.canRead()) {
            val loaded = runCatching { parseJson(packFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
            if (loaded.isNotEmpty()) return loaded
        }
        return runCatching {
            context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { reader ->
                parseJson(reader.readText())
            }
        }.getOrDefault(emptyList())
    }

    private fun readPrefKey(cloudKey: Long): String = "stories_read_$cloudKey"

    fun readStoryIds(prefs: SharedPreferences, cloudKey: Long): Set<String> =
        prefs.getStringSet(readPrefKey(cloudKey), emptySet()).orEmpty().toSet()

    fun markStoryRead(prefs: SharedPreferences, cloudKey: Long, storyId: String): Boolean {
        val current = readStoryIds(prefs, cloudKey).toMutableSet()
        val isFirstTime = current.add(storyId)
        if (isFirstTime) {
            prefs.edit().putStringSet(readPrefKey(cloudKey), current).apply()
        }
        return isFirstTime
    }
}
