package com.example.audio

import com.example.data.PhonicsCard
import com.example.data.model.CreateLesson
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.ScenarioChoice
import com.example.data.model.ScenarioStep

/**
 * Single place that turns app text into [VoiceUnit]s. The ViewModel and the voice dump test
 * both call these functions, so the dump holds exactly what the app can speak.
 */
object SpeechUnits {
    const val ID = "id"
    const val EN = "en"
    const val AR = "ar"

    const val PRAISE = "Hebat sekali!"
    const val PREVIEW = "Assalamualaikum! Aku Komo. Ayo kita belajar bersama dengan gembira hari ini!"

    /** Fixed Kotlin phrases that are spoken as they are (lang id). */
    val FIXED_PHRASES: List<String> = listOf(PRAISE, PREVIEW)

    fun formatNaturalSpeech(raw: String, useEnglish: Boolean): String {
        var text = raw.trim()
        if (useEnglish) {
            return text
                .replace("___", " blank ")
                .replace("=", " equals ")
        }
        return text
            .replace("___", " titik-titik ")
            .replace("cm³", " sentimeter kubik")
            .replace("cm²", " sentimeter persegi")
            .replace("m²", " meter persegi")
            .replace("1/2", "setengah")
            .replace("1/4", "seperempat")
            .replace("3/4", "tiga perempat")
            .replace("×", " kali ")
            .replace("÷", " dibagi ")
            .replace("+", " ditambah ")
            .replace("=", " sama dengan ")
            .replace("°", " derajat")
            .replace("%", " persen")
            .replace("Rp", "rupiah ")
            .replace("→", " lalu ")
            .replace("•", ", ")
    }

    // --- Plain (bundled content) ---

    /** One unit from bundled or fixed text, symbols spelled out. Empty list when blank. */
    fun single(text: String, lang: String, slow: Boolean = false): List<VoiceUnit> {
        val t = VoiceKey.normalize(formatNaturalSpeech(text, lang == EN))
        return if (t.isEmpty()) emptyList() else listOf(VoiceUnit(lang, slow, t))
    }

    /** Parts that are already clean speech text (live generators). */
    fun fromParts(parts: List<String>, lang: String, slow: Boolean = false): List<VoiceUnit> =
        parts.map { VoiceKey.normalize(it) }.filter { it.isNotEmpty() }.map { VoiceUnit(lang, slow, it) }

    // --- Live (generated) text ---

    private val numberRegex = Regex(
        "(?<!\\d)(?:(\\d+)/(\\d+)|(\\d{1,3}(?:\\.\\d{3})+)|(\\d{1,2})\\.(\\d{2})|(\\d+),(\\d+)|(\\d+))(?!\\d)"
    )
    // Split after . ! ? ; but not after titles such as "Ir." or "Dr.".
    private val sentenceSplit = Regex("(?<=[.!?;])(?<!\\bIr\\.)(?<!\\bDr\\.)(?<!\\bDrs\\.)(?<!\\bProf\\.)\\s+")
    private val spaceBeforePunct = Regex("\\s+([,.;:!?])")

    /**
     * Splits generated text into clip parts: sentences and number clips. Numbers 0..999 are one
     * clip, bigger numbers are joined ("<n> ribu", "<n> juta"), fractions, times and decimals are
     * spelled out, symbols and units become words.
     */
    fun liveParts(text: String, lang: String): List<String> {
        val out = ArrayList<String>()
        var last = 0
        for (m in numberRegex.findAll(text)) {
            addTextParts(text.substring(last, m.range.first), lang, out)
            addNumberParts(m, lang, out)
            last = m.range.last + 1
        }
        addTextParts(text.substring(last), lang, out)
        return out
    }

    fun live(text: String, lang: String, slow: Boolean = false): List<VoiceUnit> =
        fromParts(liveParts(text, lang), lang, slow)

    private fun words(n: Long, lang: String): List<String> =
        if (lang == EN) NumberWords.partsEn(n) else NumberWords.partsId(n)

    private fun wordsOne(n: Int, lang: String): String =
        if (lang == EN) NumberWords.en(n) else NumberWords.id(n)

    private fun addNumberParts(m: MatchResult, lang: String, out: MutableList<String>) {
        val g = m.groupValues
        when {
            g[1].isNotEmpty() -> { // fraction a/b
                val a = g[1].toLongOrNull() ?: 0L
                val b = g[2].toLongOrNull() ?: 1L
                val sep = if (lang == EN) " over " else " per "
                out += words(a, lang).joinToString(" ") + sep + words(b, lang).joinToString(" ")
            }
            g[3].isNotEmpty() -> out += words(g[3].replace(".", "").toLong(), lang)
            g[4].isNotEmpty() -> { // time H.MM
                out += words(g[4].toLong(), lang)
                val mm = g[5].toInt()
                if (mm > 0) {
                    out += if (lang == EN) wordsOne(mm, lang) else "lewat " + wordsOne(mm, lang) + " menit"
                }
            }
            g[6].isNotEmpty() -> { // decimal a,b
                val sep = if (lang == EN) " point " else " koma "
                val digits = g[7].map { wordsOne(it - '0', lang) }.joinToString(" ")
                out += words(g[6].toLong(), lang).joinToString(" ") + sep + digits
            }
            else -> out += words(g[8].toLong(), lang)
        }
    }

    private fun spellSymbols(raw: String, lang: String): String {
        var t = raw
            .replace("...", " titik-titik ")
            .replace("…", " titik-titik ")
            .replace("□", " kotak ")
            .replace("−", " - ")
            .replace("½", " 1/2 ").replace("¼", " 1/4 ").replace("¾", " 3/4 ")
        if (lang != EN) {
            t = t.replace(" - ", " dikurangi ").replace("<", " kurang dari ").replace(">", " lebih dari ")
                .replace("/", " atau ")
        } else {
            t = t.replace(" - ", " minus ").replace("<", " less than ").replace(">", " greater than ")
                .replace("/", " or ")
        }
        t = formatNaturalSpeech(t, lang == EN)
        return t.replace(Regex("[\"“”()\\[\\]{}]"), " ").replace(spaceBeforePunct, "$1")
    }

    private fun addTextParts(raw: String, lang: String, out: MutableList<String>) {
        if (raw.isBlank()) return
        for (sentence in spellSymbols(raw, lang).split(sentenceSplit)) {
            val s = VoiceKey.normalize(sentence).trimStart(',', '.', ';', ':', '-', ' ').trim()
            if (s.any { it.isLetter() }) out += s
        }
    }

    // --- What the app speaks ---

    private val digit = Regex("\\d")
    private val arabicScript = Regex("[\\u0600-\\u06FF]")
    private val idCueWords = Regex(
        "\\b(?:urutkan|pilih|pasangkan|lengkap|lengkapi|artinya|bahasa|inggris|indonesia|adalah|yang|dan|dari|ke|di|terkecil|terbesar|berikut|ini|itu|apa|berapa|siapa|mana|kapan|mengapa|bagaimana|apakah|dengan|untuk|tidak|bukan|benar|salah|sesuai|ucapan|kalimat|kata|sebutkan|hitung|tulis|baca|dengarkan|terjemahkan|berarti|diucapkan|angka)\\b",
        RegexOption.IGNORE_CASE
    )
    private val enCueWords = Regex(
        "\\b(?:the|what|where|who|which|when|why|how|choose|match|order|count|read|listen|say|went|ate|likes|is|are|was|were|have|has|this|that|my|your|his|her|they|she|he|we|from|to|in|on|with|and|or)\\b",
        RegexOption.IGNORE_CASE
    )

    /** Routes Indonesian-written prompts inside English lessons to the native Indonesian voice. */
    fun effectiveLang(text: String, defaultLang: String): String {
        if (defaultLang != EN) return defaultLang
        val idHits = idCueWords.findAll(text).count()
        if (idHits == 0) return defaultLang
        val enHits = enCueWords.findAll(text).count()
        return if (idHits >= 2 || idHits > enHits) ID else EN
    }

    /** A tapped answer option. Text with digits is spelled with number clips. */
    fun option(text: String, lang: String): List<VoiceUnit> {
        val targetLang = effectiveLang(text, lang)
        return if (digit.containsMatchIn(text)) live(text, targetLang) else single(text, targetLang)
    }

    fun itemPrompt(item: PracticeItem, lang: String): List<VoiceUnit> {
        val effective = effectiveLang(item.audioText, lang)
        val main = item.audioParts?.let { fromParts(it, effective) } ?: single(item.audioText, effective)
        // Skip duplicate audio_ar when audio_text already embeds Arabic words.
        val skipDupAr = arabicScript.containsMatchIn(item.audioText)
        val ar = if (skipDupAr) emptyList() else {
            item.audioAr?.takeIf { it.isNotBlank() }?.let { single(it, AR) }.orEmpty()
        }
        return main + ar
    }

    /** Praise (only when correct) and the explanation, as separate parts. */
    fun itemFeedback(item: PracticeItem, isCorrect: Boolean): List<VoiceUnit> {
        val praise = if (isCorrect) single(PRAISE, ID) else emptyList()
        val expl = item.explanationParts?.let { fromParts(it, ID) } ?: single(item.explanation, ID)
        return praise + expl
    }

    fun lessonPassage(lesson: ReadingLesson, lang: String): List<VoiceUnit> {
        val effective = effectiveLang(lesson.audioText, lang)
        val main = lesson.audioParts?.let { fromParts(it, effective) } ?: single(lesson.audioText, effective)
        val skipDupAr = arabicScript.containsMatchIn(lesson.audioText)
        val ar = if (skipDupAr) emptyList() else {
            lesson.audioAr?.takeIf { it.isNotBlank() }?.let { single(it, AR) }.orEmpty()
        }
        return main + ar
    }

    fun scenarioStep(step: ScenarioStep): List<VoiceUnit> = single(step.audioText, ID)

    fun scenarioOutcome(choice: ScenarioChoice): List<VoiceUnit> =
        single(choice.outcome, ID) + single(choice.valueNote, ID)

    fun createPrompt(lesson: CreateLesson): List<VoiceUnit> = single(lesson.audioText, ID)

    fun phonicsWord(card: PhonicsCard, slow: Boolean): List<VoiceUnit> =
        single(card.word, if (card.isEnglish) EN else ID, slow)

    fun phonicsSentence(card: PhonicsCard): List<VoiceUnit> =
        single(card.exampleSentence, if (card.isEnglish) EN else ID)

    fun phonicsSyllable(card: PhonicsCard, syllable: String): List<VoiceUnit> =
        single(syllable, if (card.isEnglish) EN else ID, slow = true)

    fun adventureStory(parts: List<String>): List<VoiceUnit> = fromParts(parts, ID)

    fun preview(): List<VoiceUnit> = single(PREVIEW, ID)
}
