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
        ScrapbookScene("kebun", "Sawah", "Terasering sawah dan pegunungan"),
        ScrapbookScene("pantai", "Pantai", "Pantai Nusantara dan perahu cadik"),
        ScrapbookScene("perpus", "Kelas", "Ruang kelas hangat dan papan tulis"),
        ScrapbookScene("masjid", "Pulau", "Gugusan pulau dan perahu kertas")
    )

    val stamps = listOf(
        PaperStamp("perahu_origami", "Perahu Pinisi", 0, "sky"),
        PaperStamp("pesawat_kertas", "Pohon Kelapa", 0, "mint"),
        PaperStamp("pena_ilmu", "Pena Ilmu", 0, "peach"),
        PaperStamp("bintang_geometri", "Lentera Ilmu", 0, "butter"),
        PaperStamp("kitab_terbuka", "Buku Catatan", 3, "lilac"),
        PaperStamp("pohon_zaitun", "Pohon Zaitun", 6, "mint"),
        PaperStamp("lentera_ilmu", "Rumah Gadang", 10, "butter"),
        PaperStamp("roket_krayon", "Anggrek Bulan", 15, "peach"),
        PaperStamp("masjid_kertas", "Masjid Istiqlal", 20, "sky"),
        PaperStamp("gunung_biru", "Gunung Bromo", 25, "lilac"),
        PaperStamp("buah_kurma", "Buah Kurma", 30, "peach"),
        PaperStamp("awan_kertas", "Rendang", 35, "sky")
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
