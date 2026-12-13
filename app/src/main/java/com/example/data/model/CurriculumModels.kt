package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CurriculumSource(
    val cp: String,
    val book: String
)

@JsonClass(generateAdapter = true)
data class CurriculumSkill(
    val id: String,
    val desc: String,
    @Json(name = "activity_type") val activityType: String // "drill" | "read" | "scenario" | "create" | "reflect"
)

@JsonClass(generateAdapter = true)
data class CurriculumTopic(
    val id: String,
    val title: String,
    val kelas: Int,
    val order: Int,
    val skills: List<CurriculumSkill>,
    @Json(name = "items_file") val itemsFile: String,
    @Json(name = "needs_parent_review") val needsParentReview: Boolean = false
) {
    val primaryActivityType: String
        get() = skills.firstOrNull()?.activityType ?: "drill"
}

@JsonClass(generateAdapter = true)
data class CurriculumElement(
    val id: String,
    val name: String,
    @Json(name = "cp_text") val cpText: String,
    val topics: List<CurriculumTopic>
)

@JsonClass(generateAdapter = true)
data class FaseCurriculum(
    val subject: String,
    val fase: String,
    val source: CurriculumSource,
    val elements: List<CurriculumElement>
)

@JsonClass(generateAdapter = true)
data class MathVisual(
    val kind: String,
    val value: Int? = null,
    val numerator: Int? = null,
    val denominator: Int? = null,
    @Json(name = "second_numerator") val secondNumerator: Int? = null,
    @Json(name = "second_denominator") val secondDenominator: Int? = null,
    val start: Int? = null,
    val end: Int? = null,
    val mark: Int? = null,
    val jump: Int? = null,
    val hour: Int? = null,
    val minute: Int? = null,
    val values: List<Int>? = null,
    val labels: List<String>? = null,
    val counts: List<Int>? = null,
    /** Geometry visual key: segitiga, persegi, persegi_panjang, lingkaran, kubus, balok, tabung, kerucut, sudut_lancip, sudut_siku, sudut_tumpul. */
    val shape: String? = null,
    /** Science diagram key: bagian_tumbuhan, siklus_air, wujud_zat, tata_surya, rangkaian_listrik, sifat_cahaya, cuaca_siang_malam. */
    val diagram: String? = null,
    /** Ordered visual steps for PAI, Pancasila, or process sequences. */
    val steps: List<String>? = null,
    /** Optional inanimate vocab card metadata (English / Arabic). */
    @Json(name = "swatch_color") val swatchColor: String? = null,
    @Json(name = "badge_text") val badgeText: String? = null,
    val subtitle: String? = null,
    /** Enables touch-and-explore manipulative controls (clock hands, fraction shading, base-ten blocks). */
    val interactive: Boolean = false
)

/**
 * Bite-sized "Belajar Dulu" concept card shown before a drill session or via the study button.
 */
data class StudyCard(
    val title: String,
    val body: String,
    val example: String,
    val audioText: String,
    val visual: MathVisual? = null
)

@JsonClass(generateAdapter = true)
data class PracticeItem(
    val id: String,
    @Json(name = "skill_id") val skillId: String,
    @Json(name = "cp_ref") val cpRef: String,
    val type: String, // "mcq" | "input" | "order" | "match"
    val prompt: String,
    @Json(name = "audio_text") val audioText: String,
    val options: List<String> = emptyList(),
    val answer: String,
    val hint: String,
    val explanation: String,
    val difficulty: Int = 1,
    val visual: MathVisual? = null,
    /** Optional authoring-time answer check (used by scripts); ignored at runtime. */
    val check: Map<String, String>? = null,
    /** Bahasa Arab: "ar" when [audioAr] is spoken with an Arabic voice. */
    @Json(name = "audio_lang") val audioLang: String? = null,
    /** Bahasa Arab: Arabic-only string to speak with an Arabic voice (after [audioText]). */
    @Json(name = "audio_ar") val audioAr: String? = null,
    /** Bahasa Arab: transliteration for parents; also the fallback when no Arabic voice exists. */
    val latin: String? = null,
    /** Live (generated) items only: speech parts, fixed template pieces plus number clips. Never in JSON. */
    @Json(ignore = true) val audioParts: List<String>? = null,
    /** Live (generated) items only: the explanation as speech parts. Never in JSON. */
    @Json(ignore = true) val explanationParts: List<String>? = null
)

// --- Phase 2: Reading Engine Models (Bahasa Indonesia) ---

@JsonClass(generateAdapter = true)
data class VocabItem(
    val word: String,
    val meaning: String
)

@JsonClass(generateAdapter = true)
data class ReadingLesson(
    val id: String,
    @Json(name = "cp_ref") val cpRef: String,
    val title: String,
    val scene: String, // "classroom" | "yard" | "market" | "library" | "ricefield" | "beach"
    val paragraphs: List<String>,
    @Json(name = "paragraphs_latin") val paragraphsLatin: List<String> = emptyList(),
    @Json(name = "paragraphs_id") val paragraphsId: List<String> = emptyList(),
    @Json(name = "audio_text") val audioText: String,
    val vocabulary: List<VocabItem> = emptyList(),
    val questions: List<PracticeItem>,
    @Json(name = "listen_only") val listenOnly: Boolean = false,
    /** Optional Arabic-only passage text spoken with an Arabic voice. */
    @Json(name = "audio_ar") val audioAr: String? = null,
    /** Live (generated) lessons only: the passage as speech parts. Never in JSON. */
    @Json(ignore = true) val audioParts: List<String>? = null
)

// --- Phase 2: Scenario Engine Models (Pancasila Values - unscored) ---

@JsonClass(generateAdapter = true)
data class ScenarioChoice(
    val id: String,
    val label: String,
    val outcome: String,
    @Json(name = "value_note") val valueNote: String,
    val sila: String
)

@JsonClass(generateAdapter = true)
data class ScenarioStep(
    val id: String,
    val scene: String, // "classroom" | "yard" | "home" | "market" | "park"
    val characters: List<String>, // e.g., ["Dimas", "Aisyah"]
    val story: String,
    @Json(name = "audio_text") val audioText: String,
    val question: String,
    val choices: List<ScenarioChoice>
)

@JsonClass(generateAdapter = true)
data class ScenarioLesson(
    val id: String,
    @Json(name = "cp_ref") val cpRef: String,
    val title: String,
    @Json(name = "closing_message") val closingMessage: String,
    val steps: List<ScenarioStep>
)

// --- Phase 2: Create + Reflect Engine Models (Seni Rupa Portfolio) ---

@JsonClass(generateAdapter = true)
data class CreateLesson(
    val id: String,
    @Json(name = "cp_ref") val cpRef: String,
    val title: String,
    val prompt: String,
    @Json(name = "audio_text") val audioText: String,
    val steps: List<String>,
    @Json(name = "guide_type") val guideType: String, // "none" | "grid" | "symmetry" | "frame"
    @Json(name = "reflection_prompts") val reflectionPrompts: List<String>,
    @Json(name = "reflection_tags") val reflectionTags: List<String>
)

// Lightweight drawing stroke serialization for Seni Rupa portfolio
@JsonClass(generateAdapter = true)
data class CanvasPoint(
    val x: Float, // normalized 0..1
    val y: Float  // normalized 0..1
)

@JsonClass(generateAdapter = true)
data class CanvasStroke(
    val colorHex: Long,
    val widthDp: Float,
    val points: List<CanvasPoint>
)
