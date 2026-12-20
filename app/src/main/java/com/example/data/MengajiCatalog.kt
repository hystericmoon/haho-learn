package com.example.data

import android.content.Context
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap

enum class MengajiMethod(
    val id: String,
    val label: String,
    val assetPath: String,
) {
    IQRA(
        id = "iqra",
        label = "Iqra 1–6",
        assetPath = "content/mengaji/iqra.json",
    ),
    UMMI(
        id = "ummi",
        label = "Ummi 1–6",
        assetPath = "content/mengaji/ummi.json",
    ),
}

data class MengajiTile(
    val arabic: String,
    val latin: String,
    val audioText: String,
)

data class MengajiPage(
    val id: String,
    val method: String,
    val jilid: Int,
    val pageNumber: Int,
    val title: String,
    val pokokBahasan: String,
    val rows: List<List<MengajiTile>>,
) {
    val allTiles: List<MengajiTile>
        get() = rows.flatten()
}

/**
 * Lightweight, 100% offline loader for original Iqra-style and Ummi-style
 * step-by-step Arabic reading drills stored in assets/content/mengaji/.
 */
object MengajiCatalog {
    private val cache = ConcurrentHashMap<MengajiMethod, List<MengajiPage>>()

    fun loadPages(context: Context, method: MengajiMethod): List<MengajiPage> {
        cache[method]?.let { return it }
        val raw = context.assets.open(method.assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parsePages(raw)
        cache[method] = parsed
        return parsed
    }

    fun loadAllPages(context: Context): List<MengajiPage> =
        MengajiMethod.entries.flatMap { loadPages(context, it) }

    fun totalPages(context: Context): Int =
        MengajiMethod.entries.sumOf { loadPages(context, it).size }

    fun pagesForJilid(pages: List<MengajiPage>, jilid: Int): List<MengajiPage> =
        pages.filter { it.jilid == jilid }.sortedBy { it.pageNumber }

    fun jilidsIn(pages: List<MengajiPage>): List<Int> =
        pages.map { it.jilid }.distinct().sorted()

    fun parsePages(rawJson: String): List<MengajiPage> {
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
            result.add(
                MengajiPage(
                    id = pageObj.getString("id"),
                    method = pageObj.getString("method"),
                    jilid = pageObj.getInt("jilid"),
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
