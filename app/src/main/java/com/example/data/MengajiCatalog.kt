package com.example.data

import android.content.Context
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap

enum class MengajiMethod(
    val id: String,
    val label: String,
    val shortLabel: String,
    val unitLabel: String,
    val unitShortLabel: String,
    val assetPath: String,
    val sectionCount: Int,
) {
    MADANIYYAH(
        id = "madaniyyah",
        label = "Qaidah Madaniyyah",
        shortLabel = "Madaniyyah",
        unitLabel = "Bagian",
        unitShortLabel = "Bag",
        assetPath = "content/mengaji/madaniyyah.json",
        sectionCount = 13,
    ),
    NOORANIYYAH(
        id = "nooraniyyah",
        label = "Qaidah Nooraniyyah",
        shortLabel = "Nooraniyyah",
        unitLabel = "Pelajaran",
        unitShortLabel = "Pel",
        assetPath = "content/mengaji/nooraniyyah.json",
        sectionCount = 17,
    );

    companion object {
        val DEFAULT: MengajiMethod = MADANIYYAH

        fun fromId(id: String?): MengajiMethod =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

data class MengajiTile(
    val arabic: String,
    val latin: String,
    val audioText: String,
)

data class MengajiPage(
    val id: String,
    val method: String = MengajiMethod.DEFAULT.id,
    val lesson: Int,
    val pageNumber: Int,
    val title: String,
    val pokokBahasan: String,
    val rows: List<List<MengajiTile>>,
) {
    val jilid: Int
        get() = lesson

    val allTiles: List<MengajiTile>
        get() = rows.flatten()
}

/**
 * Lightweight, 100% offline loader for both authentic Mengaji tracks:
 * - Qaidah Madaniyyah (13 sections, default for young SD learners)
 * - Qaidah Nooraniyyah (17 lessons)
 */
object MengajiCatalog {
    const val TRACK_LABEL = "Mengaji · Qaidah Madaniyyah & Nooraniyyah"

    private val cache = ConcurrentHashMap<MengajiMethod, List<MengajiPage>>()

    fun sectionTitle(method: MengajiMethod, number: Int): String = when (method) {
        MengajiMethod.MADANIYYAH -> when (number) {
            1 -> "Huruf Hijaiyah Tunggal"
            2 -> "Huruf Hijaiyah Bersambung"
            3 -> "Harakat Fathah"
            4 -> "Harakat Kasrah"
            5 -> "Harakat Dhammah"
            6 -> "Tanwin"
            7 -> "Huruf Mad & Mad Kecil"
            8 -> "Sukun & Huruf Lin"
            9 -> "Alif Lam Qamariyah & Syamsiyah"
            10 -> "Tasydid"
            11 -> "Dasar Tajwid"
            12 -> "Waqaf & Hamzah Washal"
            13 -> "Ayat & Surah Pendek"
            else -> "Bagian $number"
        }

        MengajiMethod.NOORANIYYAH -> when (number) {
            1 -> "Huruf Mufradat"
            2 -> "Huruf Murakkabat"
            3 -> "Huruf Muqaththa'at"
            4 -> "Harakat"
            5 -> "Tanwin"
            6 -> "Latihan Harakat & Tanwin"
            7 -> "Alif, Ya & Wawu Kecil"
            8 -> "Huruf Mad & Lin"
            9 -> "Latihan Tanwin, Mad & Lin"
            10 -> "Sukun"
            11 -> "Latihan Sukun"
            12 -> "Tasydid"
            13 -> "Latihan Tasydid"
            14 -> "Tasydid dengan Sukun"
            15 -> "Dua Tasydid dalam Satu Kata"
            16 -> "Tasydid setelah Mad"
            17 -> "Latihan Akhir & Ayat Pendek"
            else -> "Pelajaran $number"
        }
    }

    fun lessonTitle(lesson: Int): String = sectionTitle(MengajiMethod.NOORANIYYAH, lesson)

    fun loadPages(
        context: Context,
        method: MengajiMethod = MengajiMethod.DEFAULT,
    ): List<MengajiPage> {
        cache[method]?.let { return it }
        val raw = context.assets.open(method.assetPath)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val parsed = parsePages(raw, method)
        cache[method] = parsed
        return parsed
    }

    fun loadAllPages(context: Context): List<MengajiPage> =
        MengajiMethod.entries.flatMap { loadPages(context, it) }

    fun totalPages(context: Context): Int = loadAllPages(context).size

    fun totalPages(context: Context, method: MengajiMethod): Int =
        loadPages(context, method).size

    fun lessonsIn(pages: List<MengajiPage>): List<Int> =
        pages.map { it.lesson }.distinct().sorted()

    fun pagesForLesson(pages: List<MengajiPage>, lesson: Int): List<MengajiPage> =
        pages.filter { it.lesson == lesson }.sortedBy { it.pageNumber }

    fun parsePages(
        rawJson: String,
        method: MengajiMethod = MengajiMethod.DEFAULT,
    ): List<MengajiPage> {
        val root = JSONArray(rawJson)
        val result = ArrayList<MengajiPage>(root.length())
        for (i in 0 until root.length()) {
            val pageObj = root.getJSONObject(i)
            val rowsArray = pageObj.getJSONArray("rows")
            val rows = ArrayList<List<MengajiTile>>(rowsArray.length())
            for (r in 0 until rowsArray.length()) {
                val rowArray = rowsArray.getJSONArray(r)
                val row = ArrayList<MengajiTile>(rowArray.length())
                for (c in 0 until rowArray.length()) {
                    val tileObj = rowArray.getJSONObject(c)
                    row.add(
                        MengajiTile(
                            arabic = tileObj.getString("arabic"),
                            latin = tileObj.getString("latin"),
                            audioText = tileObj.getString("audioText"),
                        )
                    )
                }
                rows.add(row)
            }
            val lessonNumber = if (pageObj.has("lesson")) {
                pageObj.getInt("lesson")
            } else {
                pageObj.getInt("jilid")
            }
            result.add(
                MengajiPage(
                    id = pageObj.getString("id"),
                    method = method.id,
                    lesson = lessonNumber,
                    pageNumber = pageObj.getInt("pageNumber"),
                    title = pageObj.getString("title"),
                    pokokBahasan = pageObj.getString("pokokBahasan"),
                    rows = rows,
                )
            )
        }
        return result
    }

    fun clearCache() {
        cache.clear()
    }
}
