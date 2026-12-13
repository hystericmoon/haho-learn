package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

data class ScrapbookScene(
    val id: String,
    val title: String,
    val subtitle: String
)

data class PaperStamp(
    val id: String,
    val label: String,
    val requiredStars: Int,
    val colorKey: String
)

@JsonClass(generateAdapter = true)
data class ScrapbookPlacement(
    val stampId: String,
    val xFraction: Float,
    val yFraction: Float
)

/**
 * 100%-inanimate Pop-Up Paper-Craft Sticker Scrapbook ("Buku Stempel & Diorama").
 * Strictly zero eyes, zero faces, zero animals/humans — calm geometric & craft shapes unlocked by stars.
 */
object ScrapbookCatalog {

    val scenes = listOf(
        ScrapbookScene("kebun", "Kebun Nusantara", "Bukit hijau & langit cerah"),
        ScrapbookScene("masjid", "Serambi Masjid", "Kubah tenang & halaman bersih"),
        ScrapbookScene("pantai", "Pantai Teduh", "Ombak kertas & pasir hangat"),
        ScrapbookScene("perpus", "Sudut Pustaka", "Rak buku & meja belajar")
    )

    val stamps = listOf(
        PaperStamp("perahu_origami", "Perahu Origami", 0, "sky"),
        PaperStamp("pesawat_kertas", "Pesawat Kertas", 0, "mint"),
        PaperStamp("pena_ilmu", "Pena Ilmu", 0, "peach"),
        PaperStamp("bintang_geometri", "Bintang Kertas", 0, "butter"),
        PaperStamp("kitab_terbuka", "Kitab Terbuka", 3, "lilac"),
        PaperStamp("pohon_zaitun", "Pohon Zaitun", 6, "mint"),
        PaperStamp("lentera_ilmu", "Lentera Ilmu", 10, "butter"),
        PaperStamp("roket_krayon", "Roket Krayon", 15, "peach"),
        PaperStamp("masjid_kertas", "Masjid Kertas", 20, "sky"),
        PaperStamp("gunung_biru", "Gunung Nusantara", 25, "lilac"),
        PaperStamp("buah_kurma", "Keranjang Kurma", 30, "peach"),
        PaperStamp("awan_kertas", "Awan Kertas", 35, "sky")
    )

    private val moshi = Moshi.Builder().build()
    private val listAdapter = moshi.adapter<List<ScrapbookPlacement>>(
        Types.newParameterizedType(List::class.java, ScrapbookPlacement::class.java)
    )

    fun unlockedStamps(totalStars: Int): List<PaperStamp> =
        stamps.filter { totalStars >= it.requiredStars }

    fun encodePlacements(placements: List<ScrapbookPlacement>): String =
        runCatching { listAdapter.toJson(placements) }.getOrDefault("[]")

    fun decodePlacements(json: String?): List<ScrapbookPlacement> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { listAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }
}
