package com.example.data

import android.content.Context
import com.example.data.model.Juz30Ayah
import com.example.data.model.Juz30AyahDto
import com.example.data.model.Juz30LatinRootDto
import com.example.data.model.Juz30MetadataRootDto
import com.example.data.model.Juz30Surah
import com.example.data.model.Juz30TranslationRootDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * 100% offline loader for the 4 verified bundled Juz 30 Quran files in `assets/content/mengaji/`.
 * Uses Moshi KSP-generated adapters (zero reflection, R8-safe).
 */
object Juz30Catalog {
    private const val META_PATH = "content/mengaji/juz30_metadata.json"
    private const val AYAT_PATH = "content/mengaji/juz30_ayat.json"
    private const val LATIN_PATH = "content/mengaji/juz30_latin.json"
    private const val ID_KEMENAG_PATH = "content/mengaji/juz30_id_kemenag.json"

    private val moshi: Moshi = Moshi.Builder().build()

    @Volatile
    private var cachedSurahs: List<Juz30Surah>? = null

    fun loadSurahs(context: Context): List<Juz30Surah> {
        cachedSurahs?.let { return it }
        synchronized(this) {
            cachedSurahs?.let { return it }
            val appCtx = context.applicationContext
            val metaJson = readAsset(appCtx, META_PATH)
            val ayatJson = readAsset(appCtx, AYAT_PATH)
            val latinJson = readAsset(appCtx, LATIN_PATH)
            val translationJson = readAsset(appCtx, ID_KEMENAG_PATH)
            val parsed = parseAll(metaJson, ayatJson, latinJson, translationJson)
            cachedSurahs = parsed
            return parsed
        }
    }

    internal fun parseAll(
        metaJson: String,
        ayatJson: String,
        latinJson: String,
        translationJson: String
    ): List<Juz30Surah> {
        val metaAdapter = moshi.adapter(Juz30MetadataRootDto::class.java)
        val ayahListType = Types.newParameterizedType(List::class.java, Juz30AyahDto::class.java)
        val ayatAdapter = moshi.adapter<List<Juz30AyahDto>>(ayahListType)
        val latinAdapter = moshi.adapter(Juz30LatinRootDto::class.java)
        val translationAdapter = moshi.adapter(Juz30TranslationRootDto::class.java)

        val metaList = metaAdapter.fromJson(metaJson)?.surahs.orEmpty()
        val ayahDtos = ayatAdapter.fromJson(ayatJson).orEmpty()
        val latinMap = latinAdapter.fromJson(latinJson)?.ayat.orEmpty()
            .associate { (it.surah to it.ayah) to it.latin }
        val translationMap = translationAdapter.fromJson(translationJson)?.ayat.orEmpty()
            .associate { (it.surah to it.ayah) to it.text }

        val ayahsBySurah = ayahDtos.groupBy { it.surah }

        return metaList.sortedBy { it.number }.map { meta ->
            val mergedAyahs = ayahsBySurah[meta.number].orEmpty()
                .sortedBy { it.ayah }
                .map { dto ->
                    val key = dto.surah to dto.ayah
                    Juz30Ayah(
                        surah = dto.surah,
                        ayah = dto.ayah,
                        displayWords = dto.displayWords,
                        matchWords = dto.matchWords,
                        latin = latinMap[key].orEmpty(),
                        translationId = translationMap[key].orEmpty()
                    )
                }
            Juz30Surah(
                number = meta.number,
                arabicName = meta.arabicName,
                transliteration = meta.transliteration,
                indonesianName = meta.indonesianName,
                ayahCount = meta.ayahCount,
                revelationType = meta.revelationType,
                bismillah = meta.bismillah,
                ayahs = mergedAyahs
            )
        }
    }

    fun clearCache() {
        synchronized(this) {
            cachedSurahs = null
        }
    }

    private fun readAsset(context: Context, path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
}
