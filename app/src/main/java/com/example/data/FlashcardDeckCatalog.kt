package com.example.data

/**
 * Tactile Flip Flashcard Decks ("Kartu Hafalan") tailored to each child's grade and enabled tracks.
 * 100% offline, clean Bahasa Indonesia, zero music, zero faces.
 */
data class FlashcardItem(
    val id: String,
    val front: String,
    val frontSub: String = "",
    val back: String,
    val backNote: String = "",
    val audioText: String,
    val audioLang: String = "id", // "id" | "en" | "ar"
    val isArabicFront: Boolean = false
)

data class FlashcardDeck(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentKey: String, // "mint" | "sky" | "peach" | "lilac" | "butter"
    val cards: List<FlashcardItem>
)

object FlashcardDeckCatalog {

    fun decksFor(
        kelas: Int,
        arabicEnabled: Boolean,
        bainaYadaikEnabled: Boolean
    ): List<FlashcardDeck> {
        val decks = mutableListOf<FlashcardDeck>()
        decks += mathDeckFor(kelas)
        decks += englishDeckFor(kelas)
        decks += scienceDeckFor(kelas)
        if (arabicEnabled || bainaYadaikEnabled) {
            decks += arabicDeck(bainaYadaikEnabled)
        }
        return decks
    }

    private fun mathDeckFor(kelas: Int): FlashcardDeck = when {
        kelas <= 2 -> FlashcardDeck(
            id = "fc_math_a",
            title = "Pasangan Bilangan 10 & 20",
            subtitle = "Hafalan cepat tambah & kurang",
            accentKey = "mint",
            cards = listOf(
                FlashcardItem("m_a1", "6 + 4 = ?", "Pasangan 10", "10", "6 dan 4 selalu membentuk 10!", "Enam ditambah empat sama dengan sepuluh"),
                FlashcardItem("m_a2", "7 + 3 = ?", "Pasangan 10", "10", "7 dan 3 juga membentuk 10!", "Tujuh ditambah tiga sama dengan sepuluh"),
                FlashcardItem("m_a3", "8 + 5 = ?", "Tambah lewat 10", "13", "8 + 2 = 10, lalu + 3 = 13.", "Delapan ditambah lima sama dengan tiga belas"),
                FlashcardItem("m_a4", "9 + 6 = ?", "Tambah lewat 10", "15", "9 + 1 = 10, lalu + 5 = 15.", "Sembilan ditambah enam sama dengan lima belas"),
                FlashcardItem("m_a5", "14 - 6 = ?", "Kurang cepat", "8", "Karena 8 + 6 = 14.", "Empat belas dikurangi enam sama dengan delapan"),
                FlashcardItem("m_a6", "17 - 9 = ?", "Kurang cepat", "8", "Karena 8 + 9 = 17.", "Tujuh belas dikurangi sembilan sama dengan delapan"),
                FlashcardItem("m_a7", "Setengah dari 12", "Pecahan 1/2", "6", "12 dibagi 2 sama besar = 6.", "Setengah dari dua belas adalah enam"),
                FlashcardItem("m_a8", "Seperempat dari 12", "Pecahan 1/4", "3", "12 dibagi 4 sama besar = 3.", "Seperempat dari dua belas adalah tiga")
            )
        )
        kelas <= 4 -> FlashcardDeck(
            id = "fc_math_b",
            title = "Hafalan Perkalian Cepat",
            subtitle = "Perkalian inti Kelas 3–4",
            accentKey = "mint",
            cards = listOf(
                FlashcardItem("m_b1", "6 × 7 = ?", "Perkalian 6 & 7", "42", "6 × 7 sama dengan 7 × 6 = 42.", "Enam dikali tujuh sama dengan empat puluh dua"),
                FlashcardItem("m_b2", "7 × 8 = ?", "Perkalian 7 & 8", "56", "Ingat urutan angka: 5, 6 = 7 × 8!", "Tujuh dikali delapan sama dengan lima puluh enam"),
                FlashcardItem("m_b3", "8 × 9 = ?", "Perkalian 8 & 9", "72", "8 × 10 = 80, dikurangi 8 = 72.", "Delapan dikali sembilan sama dengan tujuh puluh dua"),
                FlashcardItem("m_b4", "6 × 8 = ?", "Perkalian 6 & 8", "48", "6 × 8 = 48. Kebalikannya 48 ÷ 6 = 8.", "Enam dikali delapan sama dengan empat puluh delapan"),
                FlashcardItem("m_b5", "9 × 7 = ?", "Perkalian 9 & 7", "63", "7 × 10 = 70, dikurangi 7 = 63.", "Sembilan dikali tujuh sama dengan enam puluh tiga"),
                FlashcardItem("m_b6", "9 × 9 = ?", "Bilangan kuadrat", "81", "9 × 9 = 81.", "Sembilan dikali sembilan sama dengan delapan puluh satu"),
                FlashcardItem("m_b7", "72 ÷ 8 = ?", "Pembagian balik", "9", "Karena 8 × 9 = 72.", "Tujuh puluh dua dibagi delapan sama dengan sembilan"),
                FlashcardItem("m_b8", "1 meter = ... cm", "Satuan panjang", "100 cm", "Setiap 1 meter sama dengan 100 sentimeter.", "Satu meter sama dengan seratus sentimeter")
            )
        )
        else -> FlashcardDeck(
            id = "fc_math_c",
            title = "Pecahan, Desimal & Persen",
            subtitle = "Konversi cepat Kelas 5–6",
            accentKey = "mint",
            cards = listOf(
                FlashcardItem("m_c1", "1/2 = ... %", "Pecahan ke persen", "50% (0,5)", "Setengah bagian adalah 50 dari 100.", "Satu per dua sama dengan lima puluh persen atau nol koma lima"),
                FlashcardItem("m_c2", "1/4 = ... %", "Pecahan ke persen", "25% (0,25)", "Seperempat dari 100 adalah 25.", "Satu per empat sama dengan dua puluh lima persen atau nol koma dua lima"),
                FlashcardItem("m_c3", "3/4 = ... %", "Pecahan ke persen", "75% (0,75)", "3 × 25% = 75%.", "Tiga per empat sama dengan tujuh puluh lima persen atau nol koma tujuh lima"),
                FlashcardItem("m_c4", "1/5 = ... %", "Pecahan ke persen", "20% (0,2)", "100 ÷ 5 = 20%.", "Satu per lima sama dengan dua puluh persen atau nol koma dua"),
                FlashcardItem("m_c5", "Luas Segitiga", "Rumus bangun datar", "1/2 × alas × tinggi", "Kalikan alas dan tinggi, lalu bagi dua.", "Luas segitiga sama dengan setengah kali alas kali tinggi"),
                FlashcardItem("m_c6", "Volume Kubus", "Rumus bangun ruang", "sisi × sisi × sisi", "Contoh: kubus sisi 4 cm bervolume 64 cm³.", "Volume kubus sama dengan sisi kali sisi kali sisi"),
                FlashcardItem("m_c7", "Jumlah Sudut Segitiga", "Sifat geometri", "180°", "Ketiga sudut segitiga selalu berjumlah 180 derajat.", "Jumlah sudut dalam segitiga adalah seratus delapan puluh derajat"),
                FlashcardItem("m_c8", "1 liter = ... dm³", "Satuan volume", "1 dm³ (1.000 ml)", "1 liter tepat sama dengan 1 desimeter kubik.", "Satu liter sama dengan satu desimeter kubik atau seribu mililiter")
            )
        )
    }

    private fun englishDeckFor(kelas: Int): FlashcardDeck = when {
        kelas <= 2 -> FlashcardDeck(
            id = "fc_eng_a",
            title = "Kosakata Bahasa Inggris Dasar",
            subtitle = "Sapaan, warna & benda kelas",
            accentKey = "sky",
            cards = listOf(
                FlashcardItem("e_a1", "Good morning", "Sapaan pagi", "Selamat pagi", "Dipakai saat bertemu di pagi hari.", "Good morning", "en"),
                FlashcardItem("e_a2", "Thank you", "Ungkapan santun", "Terima kasih", "Balasannya: You are welcome.", "Thank you", "en"),
                FlashcardItem("e_a3", "Pencil & Eraser", "Benda di kelas", "Pensil & Penghapus", "I have a pencil and an eraser.", "Pencil and eraser", "en"),
                FlashcardItem("e_a4", "Red, Blue, Yellow", "Warna dasar", "Merah, Biru, Kuning", "Tiga warna utama yang mudah diingat.", "Red, blue, yellow", "en"),
                FlashcardItem("e_a5", "Mother & Father", "Keluarga inti", "Ibu & Ayah", "I love my mother and father.", "Mother and father", "en"),
                FlashcardItem("e_a6", "Book & Bag", "Perlengkapan sekolah", "Buku & Tas", "Put the book inside your bag.", "Book and bag", "en")
            )
        )
        kelas <= 4 -> FlashcardDeck(
            id = "fc_eng_b",
            title = "Kegiatan Harian & Waktu",
            subtitle = "Ungkapan Kelas 3–4",
            accentKey = "sky",
            cards = listOf(
                FlashcardItem("e_b1", "Wake up early", "Kegiatan pagi", "Bangun pagi", "I wake up early every morning.", "Wake up early", "en"),
                FlashcardItem("e_b2", "Half past seven", "Membaca jam", "Pukul 07.30", "Half past berarti lewat 30 menit.", "Half past seven", "en"),
                FlashcardItem("e_b3", "May I borrow...?", "Meminta izin santun", "Bolehkah saya meminjam...?", "Gunakan 'please' agar makin sopan.", "May I borrow your pencil, please?", "en"),
                FlashcardItem("e_b4", "Kitchen & Bedroom", "Ruangan di rumah", "Dapur & Kamar tidur", "Mother cooks warm soup in the kitchen.", "Kitchen and bedroom", "en"),
                FlashcardItem("e_b5", "Study together", "Kegiatan belajar", "Belajar bersama", "We study together in the library.", "Study together", "en"),
                FlashcardItem("e_b6", "Clean the classroom", "Menjaga kebersihan", "Membersihkan kelas", "Let us clean the classroom together.", "Clean the classroom", "en")
            )
        )
        else -> FlashcardDeck(
            id = "fc_eng_c",
            title = "Past Tense & Future Plans",
            subtitle = "Kata kerja penting Kelas 5–6",
            accentKey = "sky",
            cards = listOf(
                FlashcardItem("e_c1", "Go → Went", "Bentuk lampau", "Pergi (sudah lewat)", "Last Sunday, we went to the museum.", "Go, went", "en"),
                FlashcardItem("e_c2", "See → Saw", "Bentuk lampau", "Melihat (sudah lewat)", "I saw colorful batik cloth.", "See, saw", "en"),
                FlashcardItem("e_c3", "Buy → Bought", "Bentuk lampau", "Membeli (sudah lewat)", "She bought a book for her friend.", "Buy, bought", "en"),
                FlashcardItem("e_c4", "Write → Wrote", "Bentuk lampau", "Menulis (sudah lewat)", "He wrote a neat diary entry.", "Write, wrote", "en"),
                FlashcardItem("e_c5", "I will visit...", "Rencana masa depan", "Saya akan mengunjungi...", "Gunakan 'will + kata kerja dasar'.", "I will visit my grandmother tomorrow.", "en"),
                FlashcardItem("e_c6", "Journey & Souvenir", "Kosakata bacaan", "Perjalanan & Oleh-oleh", "Our train journey was fun.", "Journey and souvenir", "en")
            )
        )
    }

    private fun scienceDeckFor(kelas: Int): FlashcardDeck = FlashcardDeck(
        id = "fc_ipas_${if (kelas <= 2) "a" else if (kelas <= 4) "b" else "c"}",
        title = if (kelas <= 2) "Fakta Sains Dini" else "Fakta Penting IPAS",
        subtitle = "Konsep inti alam & sains",
        accentKey = "peach",
        cards = when {
            kelas <= 2 -> listOf(
                FlashcardItem("s_a1", "Lima Pancaindra", "Tubuh kita", "Mata, Telinga, Hidung, Lidah, Kulit", "Masing-masing untuk melihat, mendengar, mencium, mengecap, dan meraba.", "Lima pancaindra adalah mata, telinga, hidung, lidah, dan kulit"),
                FlashcardItem("s_a2", "Ciri Makhluk Hidup", "Alam sekitar", "Bernapas, tumbuh, butuh makan & air", "Contohnya manusia, hewan, dan tumbuhan.", "Makhluk hidup bernapas, tumbuh, dan membutuhkan makanan serta air"),
                FlashcardItem("s_a3", "Benda Padat vs Cair", "Wujud benda", "Padat bentuknya tetap, cair mengikuti wadah", "Contoh padat: buku. Contoh cair: air putih.", "Benda padat bentuknya tetap, sedangkan benda cair mengikuti bentuk wadahnya"),
                FlashcardItem("s_a4", "Kebutuhan Tumbuhan", "Merawat alam", "Air, cahaya matahari & tanah subur", "Siram tanaman secukupnya di pagi atau sore hari.", "Tumbuhan membutuhkan air, cahaya matahari, dan tanah yang subur"),
                FlashcardItem("s_a5", "Siang dan Malam", "Benda langit", "Siang ada matahari, malam ada bulan & bintang", "Allah menciptakan siang untuk beraktivitas dan malam untuk beristirahat.", "Pada siang hari tampak matahari, sedangkan pada malam hari tampak bulan dan bintang")
            )
            kelas <= 4 -> listOf(
                FlashcardItem("s_b1", "Fotosintesis", "Tumbuhan hijau", "Proses daun membuat makanan dengan cahaya matahari", "Memerlukan air, karbon dioksida, dan cahaya matahari.", "Fotosintesis adalah proses tumbuhan membuat makanan di daun dengan bantuan cahaya matahari"),
                FlashcardItem("s_b2", "Fungsi Akar", "Bagian tumbuhan", "Menyerap air & mineral, memperkokoh tumbuhan", "Akar tumbuh masuk ke dalam tanah.", "Akar berfungsi menyerap air dan mineral serta memperkokoh berdirinya tumbuhan"),
                FlashcardItem("s_b3", "Urutan Siklus Air", "Alam semesta", "Penguapan → Pengembunan → Hujan", "Air di bumi terus berputar dalam siklus yang teratur.", "Urutan siklus air adalah penguapan, pengembunan membentuk awan, lalu turun hujan"),
                FlashcardItem("s_b4", "Mencair & Membeku", "Perubahan wujud", "Mencair: padat ke cair • Membeku: cair ke padat", "Es mencair jika kena panas, air membeku jika didinginkan.", "Mencair adalah perubahan padat menjadi cair, sedangkan membeku adalah cair menjadi padat"),
                FlashcardItem("s_b5", "Gaya Gravitasi", "Gaya & gerak", "Gaya tarik bumi ke arah bawah", "Membuat buah yang lepas dari pohon jatuh ke tanah.", "Gaya gravitasi adalah gaya tarik bumi yang membuat benda jatuh ke bawah")
            )
            else -> listOf(
                FlashcardItem("s_c1", "Urutan 8 Planet", "Tata surya", "Merkurius, Venus, Bumi, Mars, Jupiter, Saturnus, Uranus, Neptunus", "Merkurius paling dekat dengan Matahari; Jupiter paling besar.", "Urutan planet adalah Merkurius, Venus, Bumi, Mars, Jupiter, Saturnus, Uranus, dan Neptunus"),
                FlashcardItem("s_c2", "Rotasi vs Revolusi Bumi", "Gerak bumi", "Rotasi (24 jam) → siang malam • Revolusi (365 hari) → pergantian musim", "Rotasi = berputar pada porosnya; revolusi = mengelilingi matahari.", "Rotasi bumi menyebabkan siang dan malam, sedangkan revolusi bumi mengelilingi matahari menyebabkan pergantian musim"),
                FlashcardItem("s_c3", "Sifat Cahaya", "Energi cahaya", "Merambat lurus, menembus benda bening, dapat dipantulkan & dibiaskan", "Pensil dalam gelas air tampak bengkok karena pembiasan cahaya.", "Cahaya merambat lurus, menembus benda bening, dapat dipantulkan, dan dapat dibiaskan"),
                FlashcardItem("s_c4", "Rantai Makanan", "Ekosistem", "Produsen → Konsumen I → Konsumen II → Pengurai", "Tumbuhan hijau berperan sebagai produsen pembuat makanan.", "Urutan rantai makanan adalah produsen, konsumen tingkat satu, konsumen tingkat dua, lalu pengurai"),
                FlashcardItem("s_c5", "Rangkaian Seri vs Paralel", "Listrik dasar", "Seri: satu jalur • Paralel: bercabang (lampu lain tetap menyala)", "Lampu di rumah dipasang paralel agar bisa dinyalakan terpisah.", "Rangkaian seri memakai satu jalur, sedangkan rangkaian paralel bercabang sehingga lampu lain tetap menyala")
            )
        }
    )

    private fun arabicDeck(isBainaYadaik: Boolean): FlashcardDeck = FlashcardDeck(
        id = "fc_arabic",
        title = if (isBainaYadaik) "Mufrodat Baina Yadaik" else "Mufrodat Bahasa Arab",
        subtitle = "Kosakata & ungkapan harian",
        accentKey = "lilac",
        cards = listOf(
            FlashcardItem("ar_1", "السَّلَامُ عَلَيْكُمْ", "As-salāmu 'alaikum", "Semoga keselamatan atas kalian", "Jawabannya: وَعَلَيْكُمُ السَّلَامُ (Wa 'alaikumus-salām).", "السَّلَامُ عَلَيْكُمْ", "ar", isArabicFront = true),
            FlashcardItem("ar_2", "كَيْفَ حَالُكَ؟", "Kaifa ḥāluka?", "Bagaimana kabarmu?", "Jawabannya: بِخَيْرٍ وَالْحَمْدُ لِلَّهِ (Baik, Alhamdulillah).", "كَيْفَ حَالُكَ", "ar", isArabicFront = true),
            FlashcardItem("ar_3", "مَا اسْمُكَ؟", "Masmuka?", "Siapa namamu?", "Jawabannya: اِسْمِي ... (Namaku ...).", "مَا اسْمُكَ", "ar", isArabicFront = true),
            FlashcardItem("ar_4", "كِتَابٌ وَقَلَمٌ", "Kitābun wa qalamun", "Buku dan pena", "Perlengkapan utama penuntut ilmu.", "كِتَابٌ وَقَلَمٌ", "ar", isArabicFront = true),
            FlashcardItem("ar_5", "بَيْتٌ وَمَسْجِدٌ", "Baitun wa masjidun", "Rumah dan masjid", "Masjid adalah tempat salat berjamaah dan menuntut ilmu.", "بَيْتٌ وَمَسْجِدٌ", "ar", isArabicFront = true),
            FlashcardItem("ar_6", "طَالِبٌ وَمُدَرِّسٌ", "Ṭālibun wa mudarrisun", "Pelajar dan guru", "Hormati guru saat belajar di kelas.", "طَالِبٌ وَمُدَرِّسٌ", "ar", isArabicFront = true)
        )
    )
}
