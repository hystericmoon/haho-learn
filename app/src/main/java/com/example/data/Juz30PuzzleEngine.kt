package com.example.data

import com.example.data.model.Juz30Ayah
import com.example.data.model.Juz30Surah
import kotlin.random.Random

enum class Juz30SortOrder(val label: String) {
    SHORTEST_FIRST("Terpendek"),
    SURAH_ORDER("Urutan Surah")
}

enum class Juz30GameMode(val label: String, val instruction: String) {
    FILL_BLANKS(
        label = "Isi Kata Kosong",
        instruction = "Ketuk balok kata Arab di bawah untuk melengkapi ayat."
    ),
    CONTINUE_AYAH(
        label = "Lanjutkan Ayat",
        instruction = "Pilih lanjutan yang tepat untuk potongan ayat ini."
    ),
    MISSING_AYAH(
        label = "Ayat yang Hilang",
        instruction = "Pilih ayat yang tepat untuk mengisi kotak kosong."
    )
}

data class Juz30Stage(
    val id: String,
    val surahNumber: Int,
    val surahName: String,
    val surahArabicName: String,
    val stageIndex: Int,
    val stageCount: Int,
    val startAyah: Int,
    val endAyah: Int,
    val ayahs: List<Juz30Ayah>
) {
    val label: String
        get() = if (stageCount <= 1) {
            "Surah Lengkap ($startAyah–$endAyah)"
        } else {
            "Tahap $stageIndex · Ayat $startAyah–$endAyah"
        }
}

data class Juz30WordChoice(
    val id: String,
    val arabic: String,
    val normalized: String
)

data class Juz30TextChoice(
    val id: String,
    val arabic: String,
    val normalized: String,
    val isCorrect: Boolean
)

sealed interface Juz30Round {
    val id: String
    val mode: Juz30GameMode
    val targetAyah: Juz30Ayah

    /** Mode 1: Ayah with 1–2 blanks + shuffled bottom tray (missing words + 3 deduped distractors). */
    data class FillBlanks(
        override val id: String,
        override val targetAyah: Juz30Ayah,
        val words: List<String>,
        val blankIndices: List<Int>,
        val wordBank: List<Juz30WordChoice>
    ) : Juz30Round {
        override val mode: Juz30GameMode = Juz30GameMode.FILL_BLANKS
    }

    /** Mode 2: Opening words of an ayah + 4 deduped continuation choices. */
    data class ContinueAyah(
        override val id: String,
        override val targetAyah: Juz30Ayah,
        val promptPrefix: String,
        val correctContinuation: String,
        val choices: List<Juz30TextChoice>
    ) : Juz30Round {
        override val mode: Juz30GameMode = Juz30GameMode.CONTINUE_AYAH
    }

    /** Mode 3: 3-ayah sequence with 1 missing slot + 4 deduped full-ayah choices. */
    data class MissingAyah(
        override val id: String,
        override val targetAyah: Juz30Ayah,
        val sequenceAyahs: List<Juz30Ayah>,
        val missingIndexInSequence: Int,
        val choices: List<Juz30TextChoice>
    ) : Juz30Round {
        override val mode: Juz30GameMode = Juz30GameMode.MISSING_AYAH
    }
}

/**
 * Pure Kotlin, deterministic Juz 30 puzzle engine (all 37 Surahs, 78–114).
 * Uses ONLY verified text passed in from [Juz30Catalog].
 */
object Juz30PuzzleEngine {

    const val MAX_TOTAL_STARS = 37 * 3 // 111 stars across 37 Surahs

    private val DIACRITICS_REGEX = Regex(
        "[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200C\\u200D]"
    )
    private val WHITESPACE_REGEX = Regex("\\s+")

    /**
     * Normalizes Arabic text for fair comparison and distractor deduplication:
     * strips harakat/diacritics/Quranic marks/tatweel and unifies alef/ya/ta-marbuta variants.
     */
    fun normalizeArabic(text: String): String {
        if (text.isBlank()) return ""
        val stripped = DIACRITICS_REGEX.replace(text, "")
        val sb = StringBuilder(stripped.length)
        for (ch in stripped) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> sb.append('ا')
                'ى', 'ئ' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ة' -> sb.append('ه')
                'ـ' -> Unit
                else -> sb.append(ch)
            }
        }
        return WHITESPACE_REGEX.replace(sb.toString().trim(), " ")
    }

    fun sortSurahs(surahs: List<Juz30Surah>, order: Juz30SortOrder): List<Juz30Surah> =
        when (order) {
            Juz30SortOrder.SURAH_ORDER -> surahs.sortedBy { it.number }
            Juz30SortOrder.SHORTEST_FIRST -> surahs.sortedWith(
                compareBy<Juz30Surah> { it.ayahCount }.thenByDescending { it.number }
            )
        }

    /**
     * Auto-splits a Surah into kid-friendly stages:
     * - `<= 7` ayahs: 1 full-Surah stage
     * - `> 7` ayahs: balanced 5–6 ayah stages (4–6 for 8–9 ayahs), never an orphan 1–2 ayah stage.
     */
    fun buildStages(surah: Juz30Surah): List<Juz30Stage> {
        val all = surah.ayahs
        if (all.isEmpty()) return emptyList()
        if (all.size <= 7) {
            return listOf(
                Juz30Stage(
                    id = stageId(surah.number, 1),
                    surahNumber = surah.number,
                    surahName = surah.transliteration,
                    surahArabicName = surah.arabicName,
                    stageIndex = 1,
                    stageCount = 1,
                    startAyah = all.first().ayah,
                    endAyah = all.last().ayah,
                    ayahs = all
                )
            )
        }

        val count = (all.size + 5) / 6 // ceil(n / 6.0)
        val base = all.size / count
        val extra = all.size % count
        val stages = ArrayList<Juz30Stage>(count)
        var cursor = 0
        for (idx in 0 until count) {
            val size = base + if (idx < extra) 1 else 0
            val slice = all.subList(cursor, cursor + size)
            cursor += size
            stages += Juz30Stage(
                id = stageId(surah.number, idx + 1),
                surahNumber = surah.number,
                surahName = surah.transliteration,
                surahArabicName = surah.arabicName,
                stageIndex = idx + 1,
                stageCount = count,
                startAyah = slice.first().ayah,
                endAyah = slice.last().ayah,
                ayahs = slice
            )
        }
        return stages
    }

    fun stageId(surahNumber: Int, stageIndex: Int): String = "s${surahNumber}_t${stageIndex}"

    /**
     * Generates a blended set of rounds for [stage] covering all 3 game modes:
     * FillBlanks, ContinueAyah, and MissingAyah. Deterministic for a given [seed].
     */
    fun generateStageRounds(
        stage: Juz30Stage,
        surah: Juz30Surah,
        allSurahs: List<Juz30Surah>,
        seed: Long = (stage.surahNumber * 1000L + stage.stageIndex * 31L)
    ): List<Juz30Round> {
        val stageAyahs = stage.ayahs
        if (stageAyahs.isEmpty()) return emptyList()

        val rng = Random(seed)
        val sameSurahAyahs = surah.ayahs
        val otherSurahAyahs = allSurahs.asSequence()
            .filter { it.number != surah.number }
            .flatMap { it.ayahs.asSequence() }
            .toList()

        val rounds = ArrayList<Juz30Round>(stageAyahs.size)

        // Ensure all 3 modes appear in every stage (even 3-ayah surahs):
        // index % 3 -> 0: FillBlanks, 1: ContinueAyah, 2: MissingAyah.
        for ((idx, ayah) in stageAyahs.withIndex()) {
            val desiredMode = when (idx % 3) {
                0 -> Juz30GameMode.FILL_BLANKS
                1 -> Juz30GameMode.CONTINUE_AYAH
                else -> Juz30GameMode.MISSING_AYAH
            }
            val round = when (desiredMode) {
                Juz30GameMode.FILL_BLANKS ->
                    buildFillBlanksRound(stage.id, idx, ayah, sameSurahAyahs, otherSurahAyahs, rng)
                Juz30GameMode.CONTINUE_AYAH ->
                    buildContinueAyahRound(stage.id, idx, ayah, sameSurahAyahs, otherSurahAyahs, rng)
                        ?: buildFillBlanksRound(stage.id, idx, ayah, sameSurahAyahs, otherSurahAyahs, rng)
                Juz30GameMode.MISSING_AYAH ->
                    buildMissingAyahRound(stage.id, idx, ayah, sameSurahAyahs, otherSurahAyahs, rng)
                        ?: buildFillBlanksRound(stage.id, idx, ayah, sameSurahAyahs, otherSurahAyahs, rng)
            }
            rounds += round
        }

        return rounds
    }

    private fun buildFillBlanksRound(
        stageId: String,
        roundIdx: Int,
        ayah: Juz30Ayah,
        sameSurahAyahs: List<Juz30Ayah>,
        otherSurahAyahs: List<Juz30Ayah>,
        rng: Random
    ): Juz30Round.FillBlanks {
        val words = ayah.displayWords.ifEmpty { listOf(ayah.fullArabic) }
        val blankCount = if (words.size >= 4) 2 else 1
        val candidateIndices = words.indices.toList().shuffled(rng)
        val blankIndices = candidateIndices.take(blankCount).sorted()

        val correctChoices = blankIndices.mapIndexed { slotIdx, wordIdx ->
            val w = words[wordIdx]
            Juz30WordChoice(
                id = "${stageId}_r${roundIdx}_c$slotIdx",
                arabic = w,
                normalized = normalizeArabic(w)
            )
        }
        val usedNormalized = HashSet<String>(8).apply {
            correctChoices.forEach { add(it.normalized) }
        }

        val distractorWords = ArrayList<Juz30WordChoice>(3)
        val sameSurahPool = sameSurahAyahs
            .filter { it.ayah != ayah.ayah }
            .flatMap { it.displayWords }
            .shuffled(rng)
        val fallbackPool = otherSurahAyahs
            .shuffled(rng)
            .take(40)
            .flatMap { it.displayWords }

        for (candidate in sameSurahPool.asSequence() + fallbackPool.asSequence()) {
            if (distractorWords.size >= 3) break
            val norm = normalizeArabic(candidate)
            if (norm.isNotBlank() && usedNormalized.add(norm)) {
                distractorWords += Juz30WordChoice(
                    id = "${stageId}_r${roundIdx}_d${distractorWords.size}",
                    arabic = candidate,
                    normalized = norm
                )
            }
        }

        val bank = (correctChoices + distractorWords).shuffled(rng)
        return Juz30Round.FillBlanks(
            id = "${stageId}_r$roundIdx",
            targetAyah = ayah,
            words = words,
            blankIndices = blankIndices,
            wordBank = bank
        )
    }

    private fun buildContinueAyahRound(
        stageId: String,
        roundIdx: Int,
        ayah: Juz30Ayah,
        sameSurahAyahs: List<Juz30Ayah>,
        otherSurahAyahs: List<Juz30Ayah>,
        rng: Random
    ): Juz30Round.ContinueAyah? {
        val words = ayah.displayWords
        if (words.size < 2) return null

        val splitAt = when {
            words.size <= 3 -> 1
            words.size <= 6 -> 2
            else -> (words.size * 2) / 5
        }.coerceIn(1, words.size - 1)

        val prefix = words.subList(0, splitAt).joinToString(" ")
        val continuation = words.subList(splitAt, words.size).joinToString(" ")
        val correctNorm = normalizeArabic(continuation)

        val usedNormalized = HashSet<String>(6).apply { add(correctNorm) }
        val choices = ArrayList<Juz30TextChoice>(4)
        choices += Juz30TextChoice(
            id = "${stageId}_r${roundIdx}_ok",
            arabic = continuation,
            normalized = correctNorm,
            isCorrect = true
        )

        fun tailOf(other: Juz30Ayah): String? {
            val ow = other.displayWords
            if (ow.size < 2) return null
            val targetTailLen = (words.size - splitAt).coerceIn(1, ow.size - 1)
            val start = (ow.size - targetTailLen).coerceAtLeast(1)
            return ow.subList(start, ow.size).joinToString(" ")
        }

        val sameCandidates = sameSurahAyahs
            .filter { it.ayah != ayah.ayah }
            .shuffled(rng)
            .mapNotNull { tailOf(it) }
        val otherCandidates = otherSurahAyahs
            .shuffled(rng)
            .take(80)
            .mapNotNull { tailOf(it) }

        for (candidate in sameCandidates.asSequence() + otherCandidates.asSequence()) {
            if (choices.size >= 4) break
            val norm = normalizeArabic(candidate)
            if (norm.isNotBlank() && usedNormalized.add(norm)) {
                choices += Juz30TextChoice(
                    id = "${stageId}_r${roundIdx}_d${choices.size}",
                    arabic = candidate,
                    normalized = norm,
                    isCorrect = false
                )
            }
        }

        if (choices.size < 4) return null

        return Juz30Round.ContinueAyah(
            id = "${stageId}_r$roundIdx",
            targetAyah = ayah,
            promptPrefix = prefix,
            correctContinuation = continuation,
            choices = choices.shuffled(rng)
        )
    }

    private fun buildMissingAyahRound(
        stageId: String,
        roundIdx: Int,
        ayah: Juz30Ayah,
        sameSurahAyahs: List<Juz30Ayah>,
        otherSurahAyahs: List<Juz30Ayah>,
        rng: Random
    ): Juz30Round.MissingAyah? {
        if (sameSurahAyahs.size < 3) return null
        val pos = sameSurahAyahs.indexOfFirst { it.ayah == ayah.ayah }
        if (pos < 0) return null

        // Build a 3-ayah contiguous window around [pos], preferring middle position (index 1).
        val windowStart = when {
            pos == 0 -> 0
            pos == sameSurahAyahs.lastIndex -> sameSurahAyahs.size - 3
            else -> pos - 1
        }
        val window = sameSurahAyahs.subList(windowStart, windowStart + 3)
        val missingIdx = pos - windowStart

        val correctText = ayah.fullArabic
        val correctNorm = normalizeArabic(correctText)
        val usedNormalized = HashSet<String>(6).apply {
            add(correctNorm)
            // Avoid offering the visible neighbor ayahs in the window as distractors when possible.
            window.forEach { add(normalizeArabic(it.fullArabic)) }
        }

        val choices = ArrayList<Juz30TextChoice>(4)
        choices += Juz30TextChoice(
            id = "${stageId}_r${roundIdx}_ok",
            arabic = correctText,
            normalized = correctNorm,
            isCorrect = true
        )

        val samePool = sameSurahAyahs
            .filter { it.ayah != ayah.ayah }
            .shuffled(rng)
        val otherPool = otherSurahAyahs
            .shuffled(rng)
            .take(80)

        for (candidate in samePool.asSequence() + otherPool.asSequence()) {
            if (choices.size >= 4) break
            val full = candidate.fullArabic
            val norm = normalizeArabic(full)
            if (norm.isNotBlank() && usedNormalized.add(norm)) {
                choices += Juz30TextChoice(
                    id = "${stageId}_r${roundIdx}_d${choices.size}",
                    arabic = full,
                    normalized = norm,
                    isCorrect = false
                )
            }
        }

        if (choices.size < 4) return null

        return Juz30Round.MissingAyah(
            id = "${stageId}_r$roundIdx",
            targetAyah = ayah,
            sequenceAyahs = window,
            missingIndexInSequence = missingIdx,
            choices = choices.shuffled(rng)
        )
    }

    /**
     * Kid-friendly 1–3 star scoring:
     * - 0 mistakes -> 3 stars
     * - <= 2 mistakes OR mistake ratio <= 35% -> 2 stars
     * - otherwise -> 1 star (always rewards completion!)
     */
    fun calculateStars(totalRounds: Int, mistakes: Int): Int {
        val safeMistakes = mistakes.coerceAtLeast(0)
        if (safeMistakes == 0) return 3
        if (safeMistakes <= 2) return 2
        if (totalRounds > 0 && safeMistakes.toFloat() / totalRounds.toFloat() <= 0.35f) return 2
        return 1
    }

    /** Computes displayed 0..3 stars for a Surah given per-stage best stars. */
    fun surahStars(surah: Juz30Surah, stageStars: Map<String, Int>): Int {
        val stages = buildStages(surah)
        if (stages.isEmpty()) return 0
        val sum = stages.sumOf { (stageStars[it.id] ?: 0).coerceIn(0, 3) }
        if (sum == 0) return 0
        val completedCount = stages.count { (stageStars[it.id] ?: 0) > 0 }
        return if (completedCount == stages.size) {
            (sum / stages.size).coerceIn(1, 3)
        } else {
            (sum / stages.size).coerceIn(0, 2)
        }
    }

    fun completedStagesCount(surah: Juz30Surah, stageStars: Map<String, Int>): Int =
        buildStages(surah).count { (stageStars[it.id] ?: 0) > 0 }

    fun totalSurahStars(surahs: List<Juz30Surah>, stageStars: Map<String, Int>): Int =
        surahs.sumOf { surahStars(it, stageStars) }.coerceIn(0, MAX_TOTAL_STARS)

    /** Encodes stageId -> bestStars map cleanly for SharedPreferences (zero Room migration). */
    fun encodeStarsMap(stars: Map<String, Int>): String =
        stars.entries
            .filter { it.key.isNotBlank() && it.value in 1..3 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }

    /** Decodes stageId -> bestStars map from SharedPreferences. */
    fun decodeStarsMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        for (entry in raw.split(',')) {
            val parts = entry.split(':')
            if (parts.size == 2) {
                val id = parts[0].trim()
                val star = parts[1].trim().toIntOrNull()
                if (id.isNotBlank() && star != null && star in 1..3) {
                    result[id] = star
                }
            }
        }
        return result
    }
}
