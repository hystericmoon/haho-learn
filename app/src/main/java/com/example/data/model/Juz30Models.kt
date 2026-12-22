package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * Moshi DTOs for the 4 verified bundled Juz 30 assets in `assets/content/mengaji/`:
 * - juz30_metadata.json
 * - juz30_ayat.json
 * - juz30_latin.json
 * - juz30_id_kemenag.json
 */
@JsonClass(generateAdapter = true)
data class Juz30MetadataRootDto(
    val surahs: List<Juz30SurahMetaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Juz30SurahMetaDto(
    val number: Int,
    val arabicName: String,
    val transliteration: String,
    val englishName: String = "",
    val indonesianName: String,
    val ayahCount: Int,
    val revelationType: String = "",
    val bismillah: String = ""
)

@JsonClass(generateAdapter = true)
data class Juz30AyahDto(
    val surah: Int,
    val ayah: Int,
    val juz: Int = 30,
    val displayWords: List<String> = emptyList(),
    val matchWords: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Juz30LatinRootDto(
    val source: String = "",
    val ayat: List<Juz30LatinDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Juz30LatinDto(
    val surah: Int,
    val ayah: Int,
    val latin: String
)

@JsonClass(generateAdapter = true)
data class Juz30TranslationRootDto(
    val ayat: List<Juz30TranslationDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Juz30TranslationDto(
    val surah: Int,
    val ayah: Int,
    val text: String
)

/** Verified single ayah merged from all 4 bundled Juz 30 JSON files. */
data class Juz30Ayah(
    val surah: Int,
    val ayah: Int,
    val displayWords: List<String>,
    val matchWords: List<String>,
    val latin: String,
    val translationId: String
) {
    val fullArabic: String
        get() = displayWords.joinToString(" ")
}

/** Verified Surah entry (Surahs 78–114) with all ayahs in order. */
data class Juz30Surah(
    val number: Int,
    val arabicName: String,
    val transliteration: String,
    val indonesianName: String,
    val ayahCount: Int,
    val revelationType: String,
    val bismillah: String,
    val ayahs: List<Juz30Ayah>
)
