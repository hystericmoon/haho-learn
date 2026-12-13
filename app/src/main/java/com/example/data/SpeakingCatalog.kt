package com.example.data

enum class SpeakingTrack(val id: String, val label: String) {
    ENGLISH("en", "Bahasa Inggris"),
    ARABIC("ar", "Bahasa Arab & Hiwar"),
    INDONESIAN("id", "Membaca Nyaring")
}

data class SpeakingPhrase(
    val id: String,
    val text: String,
    val transliteration: String = "",
    val meaning: String,
    val tip: String,
    val audioLang: String, // "en" | "ar" | "id"
    val isArabic: Boolean = false
)

/**
 * Listen & Record Yourself ("Latihan Ucap & Rekam") phrase catalog.
 * 100% offline: kids hear a model phrase, record their own voice locally, and compare playback.
 */
object SpeakingCatalog {

    fun tracksFor(arabicEnabled: Boolean, bainaYadaikEnabled: Boolean): List<SpeakingTrack> {
        val list = mutableListOf(SpeakingTrack.ENGLISH, SpeakingTrack.INDONESIAN)
        if (arabicEnabled || bainaYadaikEnabled) {
            list.add(0, SpeakingTrack.ARABIC)
        }
        return list
    }

    fun phrasesFor(track: SpeakingTrack, kelas: Int): List<SpeakingPhrase> = when (track) {
        SpeakingTrack.ENGLISH -> if (kelas <= 2) listOf(
            SpeakingPhrase("sp_en_a1", "Good morning, Teacher!", "", "Selamat pagi, Ibu/Bapak Guru!", "Ucapkan 'mor-ning' dengan jelas dan ceria.", "en"),
            SpeakingPhrase("sp_en_a2", "My name is Zaid.", "", "Nama saya Zaid.", "Jeda sejenak setelah 'My name is'.", "en"),
            SpeakingPhrase("sp_en_a3", "Thank you very much!", "", "Terima kasih banyak!", "Ucapkan 'thank' lembut di ujung lidah.", "en"),
            SpeakingPhrase("sp_en_a4", "This is my blue pencil.", "", "Ini pensil biruku.", "Tekankan kata 'blue' dan 'pencil'.", "en"),
            SpeakingPhrase("sp_en_a5", "I love my mother and father.", "", "Saya sayang ibu dan ayah.", "Bacalah pelan tanpa terburu-buru.", "en")
        ) else if (kelas <= 4) listOf(
            SpeakingPhrase("sp_en_b1", "May I borrow your ruler, please?", "", "Bolehkah saya meminjam penggarismu?", "Gunakan nada sopan pada kata 'please'.", "en"),
            SpeakingPhrase("sp_en_b2", "I wake up at five o'clock.", "", "Saya bangun pada pukul lima tepat.", "Perhatikan bunyi 'five o'clock'.", "en"),
            SpeakingPhrase("sp_en_b3", "We study together in the library.", "", "Kami belajar bersama di perpustakaan.", "Ucapkan 'li-bra-ry' perlahan.", "en"),
            SpeakingPhrase("sp_en_b4", "Let us keep our classroom clean.", "", "Ayo jaga kelas kita tetap bersih.", "Jelas di kata 'classroom' dan 'clean'.", "en"),
            SpeakingPhrase("sp_en_b5", "It is half past seven now.", "", "Sekarang pukul setengah delapan.", "Ucapkan 'half past seven' dengan tenang.", "en")
        ) else listOf(
            SpeakingPhrase("sp_en_c1", "Last Sunday, we visited a batik museum.", "", "Hari Ahad lalu, kami mengunjungi museum batik.", "Tekankan bentuk lampau 'visited'.", "en"),
            SpeakingPhrase("sp_en_c2", "I will finish my homework before sunset.", "", "Saya akan menyelesaikan PR sebelum magrib.", "Jeda ringan setelah 'homework'.", "en"),
            SpeakingPhrase("sp_en_c3", "The train journey was comfortable and fun.", "", "Perjalanan kereta itu nyaman dan menyenangkan.", "Ucapkan 'jour-ney' dan 'com-for-ta-ble'.", "en"),
            SpeakingPhrase("sp_en_c4", "She bought a small souvenir for her friend.", "", "Ia membeli oleh-oleh kecil untuk sahabatnya.", "Perhatikan bunyi 'bought' (bot).", "en"),
            SpeakingPhrase("sp_en_c5", "Always speak honestly and help others.", "", "Selalu berkata jujur dan menolong sesama.", "Bacalah dengan intonasi tegas dan santun.", "en")
        )

        SpeakingTrack.ARABIC -> listOf(
            SpeakingPhrase("sp_ar_1", "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ", "As-salāmu 'alaikum wa raḥmatullāh", "Semoga keselamatan dan rahmat Allah atas kalian", "Panjangkan mad pada 'sā' dan 'lāh'.", "ar", true),
            SpeakingPhrase("sp_ar_2", "أَهْلًا وَسَهْلًا يَا صَدِيقِي", "Ahlan wa sahlan yā ṣadīqī", "Selamat datang wahai sahabatku", "Ucapkan huruf 'ṣad' tebal dan mantap.", "ar", true),
            SpeakingPhrase("sp_ar_3", "كَيْفَ حَالُكَ؟ بِخَيْرٍ وَالْحَمْدُ لِلَّهِ", "Kaifa ḥāluka? Bi-khairin wal-ḥamdulillāh", "Bagaimana kabarmu? Baik, Alhamdulillah", "Bedakan bunyi 'ḥā' bersih dan 'khā'.", "ar", true),
            SpeakingPhrase("sp_ar_4", "أَنَا طَالِبٌ فِي الْمَدْرَسَةِ الْاِبْتِدَائِيَّةِ", "Anā ṭālibun fil-madrasatil-ibtidā'iyyah", "Saya seorang pelajar di sekolah dasar", "Bacalah perlahan kata demi kata.", "ar", true),
            SpeakingPhrase("sp_ar_5", "هَذَا كِتَابٌ جَدِيدٌ وَقَلَمٌ جَمِيلٌ", "Hādzā kitābun jadīdun wa qalamun jamīl", "Ini buku baru dan pena yang bagus", "Perhatikan tanwin '-un' di akhir kata.", "ar", true)
        )

        SpeakingTrack.INDONESIAN -> listOf(
            SpeakingPhrase("sp_id_1", "Sebelum belajar, mari membaca Basmalah bersama.", "", "Latihan jeda koma & intonasi santun", "Beri jeda singkat setelah kata 'belajar'.", "id"),
            SpeakingPhrase("sp_id_2", "Pohon hijau di halaman menyejukkan udara pagi.", "", "Latihan artikulasi jelas", "Ucapkan setiap suku kata dengan bulat dan terang.", "id"),
            SpeakingPhrase("sp_id_3", "Anak yang jujur dan amanah disayang keluarga dan teman.", "", "Latihan membaca kalimat panjang", "Atur napas sebelum membaca agar tidak terpotong.", "id"),
            SpeakingPhrase("sp_id_4", "Setiap hari aku merapikan buku setelah selesai belajar.", "", "Latihan kelancaran membaca", "Jaga tempo tetap tenang, tidak terlalu cepat.", "id")
        )
    }
}
