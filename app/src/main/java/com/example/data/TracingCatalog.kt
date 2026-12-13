package com.example.data

enum class TracingCategory(val id: String, val label: String) {
    LETTERS("letters", "Huruf A–Z"),
    NUMBERS("numbers", "Angka 0–9"),
    HIJAIYAH("hijaiyah", "Huruf Hijaiyah")
}

data class TracingCharacter(
    val id: String,
    val glyph: String,
    val name: String,
    val hint: String,
    val audioText: String,
    val audioLang: String = "id",
    val isArabic: Boolean = false
)

/**
 * Guided Finger Tracing Catalog ("Latihan Menulis & Hijaiyah").
 * Covers Latin letters, numbers 0-9, and all 28 Hijaiyah letters for offline handwriting practice.
 */
object TracingCatalog {

    private val letterItems = listOf(
        TracingCharacter("tr_a", "Aa", "Huruf A", "Tarik garis miring kiri, kanan, lalu garis tengah.", "Huruf A, seperti Apel"),
        TracingCharacter("tr_b", "Bb", "Huruf B", "Tarik garis lurus dari atas ke bawah, lalu buat dua lengkungan.", "Huruf B, seperti Buku"),
        TracingCharacter("tr_c", "Cc", "Huruf C", "Buat lengkungan terbuka menghadap ke kanan.", "Huruf C, seperti Cangkir"),
        TracingCharacter("tr_d", "Dd", "Huruf D", "Tarik garis lurus turun, lalu buat satu lengkungan besar.", "Huruf D, seperti Daun"),
        TracingCharacter("tr_e", "Ee", "Huruf E", "Tarik garis lurus turun, lalu tiga garis mendatar ke kanan.", "Huruf E, seperti Ember"),
        TracingCharacter("tr_f", "Ff", "Huruf F", "Tarik garis lurus turun, lalu dua garis mendatar di atas dan tengah.", "Huruf F, seperti Foto"),
        TracingCharacter("tr_g", "Gg", "Huruf G", "Buat lengkungan seperti C, lalu tambahkan garis masuk ke dalam.", "Huruf G, seperti Gunung"),
        TracingCharacter("tr_h", "Hh", "Huruf H", "Dua garis tegak berdiri sejajar, hubungkan dengan garis tengah.", "Huruf H, seperti Hujan"),
        TracingCharacter("tr_i", "Ii", "Huruf I", "Tarik satu garis lurus dari atas ke bawah.", "Huruf I, seperti Ilmu"),
        TracingCharacter("tr_k", "Kk", "Huruf K", "Garis tegak turun, lalu dua garis miring bertemu di tengah.", "Huruf K, seperti Kapal"),
        TracingCharacter("tr_m", "Mm", "Huruf M", "Naik, turun ke tengah, naik lagi, lalu turun lurus.", "Huruf M, seperti Masjid"),
        TracingCharacter("tr_n", "Nn", "Huruf N", "Garis tegak naik, garis miring turun, lalu garis tegak naik.", "Huruf N, seperti Nanas"),
        TracingCharacter("tr_o", "Oo", "Huruf O", "Buat lingkaran bulat utuh mulai dari atas.", "Huruf O, seperti Ombak"),
        TracingCharacter("tr_p", "Pp", "Huruf P", "Garis lurus turun, lalu satu lengkungan di bagian atas.", "Huruf P, seperti Pena"),
        TracingCharacter("tr_r", "Rr", "Huruf R", "Buat huruf P dulu, lalu tambahkan kaki miring ke kanan bawah.", "Huruf R, seperti Rumah"),
        TracingCharacter("tr_s", "Ss", "Huruf S", "Buat lengkungan atas ke kiri, lalu lengkungan bawah ke kanan.", "Huruf S, seperti Sawah"),
        TracingCharacter("tr_t", "Tt", "Huruf T", "Garis lurus dari atas ke bawah, lalu topi mendatar di atas.", "Huruf T, seperti Taman"),
        TracingCharacter("tr_u", "Uu", "Huruf U", "Turun lurus, melengkung di bawah, lalu naik kembali.", "Huruf U, seperti Udara")
    )

    private val numberItems = listOf(
        TracingCharacter("tr_0", "0", "Angka Nol", "Buat lingkaran lonjong mulai dari atas.", "Angka nol"),
        TracingCharacter("tr_1", "1", "Angka Satu", "Tarik satu garis tegak lurus dari atas ke bawah.", "Angka satu"),
        TracingCharacter("tr_2", "2", "Angka Dua", "Lengkung atas, miring ke kiri bawah, lalu mendatar ke kanan.", "Angka dua"),
        TracingCharacter("tr_3", "3", "Angka Tiga", "Dua lengkungan kecil menghadap ke kiri.", "Angka tiga"),
        TracingCharacter("tr_4", "4", "Angka Empat", "Miring turun ke kiri, mendatar ke kanan, lalu garis tegak memotong.", "Angka empat"),
        TracingCharacter("tr_5", "5", "Angka Lima", "Turun pendek, buat perut melengkung, lalu topi mendatar di atas.", "Angka lima"),
        TracingCharacter("tr_6", "6", "Angka Enam", "Melengkung turun ke bawah lalu tutup menjadi lingkaran kecil.", "Angka enam"),
        TracingCharacter("tr_7", "7", "Angka Tujuh", "Garis mendatar ke kanan, lalu garis miring turun ke kiri.", "Angka tujuh"),
        TracingCharacter("tr_8", "8", "Angka Delapan", "Buat huruf S lalu sambungkan kembali ke titik atas.", "Angka delapan"),
        TracingCharacter("tr_9", "9", "Angka Sembilan", "Lingkaran kecil di atas, lalu tarik garis turun melengkung.", "Angka sembilan")
    )

    private val hijaiyahItems = listOf(
        TracingCharacter("hj_alif", "ا", "Alif", "Tarik garis lurus dari atas ke bawah.", "أَلِف", "ar", true),
        TracingCharacter("hj_ba", "ب", "Ba", "Buat perahu mendatar dari kanan ke kiri, beri 1 titik di bawah.", "بَاء", "ar", true),
        TracingCharacter("hj_ta", "ت", "Ta", "Buat perahu dari kanan ke kiri, beri 2 titik di atas.", "تَاء", "ar", true),
        TracingCharacter("hj_tsa", "ث", "Tsa", "Buat perahu dari kanan ke kiri, beri 3 titik di atas.", "ثَاء", "ar", true),
        TracingCharacter("hj_jim", "ج", "Jim", "Garis atas ke kanan lalu lengkung besar ke bawah, 1 titik di tengah.", "جِيم", "ar", true),
        TracingCharacter("hj_ha", "ح", "Ha", "Sama seperti Jim, bersih tanpa titik.", "حَاء", "ar", true),
        TracingCharacter("hj_kha", "خ", "Kha", "Sama seperti Ha, dengan 1 titik di atas.", "خَاء", "ar", true),
        TracingCharacter("hj_dal", "د", "Dal", "Lengkung kecil dari atas kanan turun lalu mendatar ke kiri.", "دَال", "ar", true),
        TracingCharacter("hj_dzal", "ذ", "Dzal", "Sama seperti Dal, beri 1 titik di atas.", "ذَال", "ar", true),
        TracingCharacter("hj_ra", "ر", "Ra", "Melengkung turun luwes dari kanan ke kiri bawah.", "رَاء", "ar", true),
        TracingCharacter("hj_zay", "ز", "Zai", "Sama seperti Ra, beri 1 titik di atas.", "زَاي", "ar", true),
        TracingCharacter("hj_sin", "س", "Sin", "Dua gigi kecil lalu mangkuk melengkung ke kiri.", "سِين", "ar", true),
        TracingCharacter("hj_syin", "ش", "Syin", "Sama seperti Sin, beri 3 titik di atas.", "شِين", "ar", true),
        TracingCharacter("hj_mim", "م", "Mim", "Lingkaran kecil di kanan lalu tarik ekor turun ke bawah.", "مِيم", "ar", true),
        TracingCharacter("hj_nun", "ن", "Nun", "Mangkuk melengkung dari kanan ke kiri, 1 titik di tengah atas.", "نُون", "ar", true),
        TracingCharacter("hj_lam", "ل", "Lam", "Tarik garis lurus turun lalu melengkung seperti kail ke kiri.", "لَام", "ar", true),
        TracingCharacter("hj_kaf", "ك", "Kaf", "Turun lurus, mendatar ke kiri, beri hamzah kecil di tengah.", "كَاف", "ar", true),
        TracingCharacter("hj_ya", "ي", "Ya", "Lengkung seperti huruf S tidur, beri 2 titik di bawah.", "يَاء", "ar", true)
    )

    fun itemsFor(category: TracingCategory): List<TracingCharacter> = when (category) {
        TracingCategory.LETTERS -> letterItems
        TracingCategory.NUMBERS -> numberItems
        TracingCategory.HIJAIYAH -> hijaiyahItems
    }
}
