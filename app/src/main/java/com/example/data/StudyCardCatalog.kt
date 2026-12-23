package com.example.data

import com.example.data.model.CurriculumTopic
import com.example.data.model.MathVisual
import com.example.data.model.StudyCard

/**
 * Provides 2 bite-sized "Belajar Dulu" concept cards before any drill session.
 * Every card uses child-friendly Indonesian, concrete examples, and 100%-inanimate visual aids.
 */
object StudyCardCatalog {

    /** Reads '&' as Indonesian 'dan' inside spoken titles so TTS never says English 'and'. */
    private fun spokenId(rawTitle: String): String = rawTitle.replace(Regex("\\s*&\\s*"), " dan ")

    fun cardsForTopic(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementName: String
    ): List<StudyCard> {
        val tid = topic.id.lowercase()
        val titleLower = topic.title.lowercase()

        return when (subject) {
            SubjectKey.MATEMATIKA -> mathCards(tid, titleLower, topic.title, topic.kelas)
            SubjectKey.IPAS -> ipasCards(tid, titleLower, topic.title)
            SubjectKey.BINGGRIS -> englishCards(tid, titleLower, topic.title)
            SubjectKey.PAI -> paiCards(tid, titleLower, topic.title)
            SubjectKey.PANCASILA -> pancasilaCards(tid, titleLower, topic.title)
            SubjectKey.BINDONESIA -> indoCards(topic.title, elementName)
            SubjectKey.BARAB, SubjectKey.BAINA_YADAIK -> arabicCards(topic.title, subject == SubjectKey.BAINA_YADAIK)
            SubjectKey.BJEPANG -> japaneseCards(tid, topic.title)
            SubjectKey.SENI -> emptyList()
        }
    }

    private fun mathCards(tid: String, title: String, rawTitle: String, kelas: Int): List<StudyCard> {
        return when {
            "pecahan" in title || "setengah" in title || "desimal" in title || "persen" in title || tid.contains("bil-03") || tid.contains("bil-04") -> listOf(
                StudyCard(
                    title = "Mengenal Bagian Pecahan",
                    body = "Angka di atas (pembilang) menunjukkan bagian yang dipilih. Angka di bawah (penyebut) menunjukkan jumlah semua potongan sama besar.",
                    example = "Contoh: 1/2 berarti 1 dari 2 bagian sama besar, dan 1/4 berarti 1 dari 4 bagian.",
                    audioText = "Mari belajar dulu tentang pecahan. Angka di atas menunjukkan bagian yang dipilih, sedangkan angka di bawah menunjukkan seluruh potongan sama besar.",
                    visual = MathVisual(kind = "fraction_bar", numerator = 1, denominator = 2, interactive = true)
                ),
                StudyCard(
                    title = "Coba Ketuk Batang Pecahan!",
                    body = "Makin banyak potongan pada satu benda utuh, ukuran setiap potongannya makin kecil. Pecahan senilai punya luas arsir yang sama.",
                    example = "Contoh: 1/2 sama besar dengan 2/4, dan 1/2 lebih besar dari 1/4.",
                    audioText = "Kamu bisa mengetuk batang pecahan di gambar untuk mencoba mewarnai bagiannya sendiri.",
                    visual = MathVisual(kind = "fraction_bar", numerator = 2, denominator = 4, secondNumerator = 1, secondDenominator = 2, interactive = true)
                )
            )
            "panjang" in title || "berat" in title || "tinggi" in title || ("ukur" in tid && !tid.contains("ukur-01") && "jam" !in title && "waktu" !in title) -> listOf(
                StudyCard(
                    title = "Membandingkan Panjang Benda",
                    body = "Sejajarkan pangkal kedua benda di garis yang sama dulu. Benda yang ujungnya lebih jauh adalah yang lebih panjang.",
                    example = "Contoh: Pensil baru biasanya lebih panjang daripada penghapus kecil.",
                    audioText = "Untuk membandingkan panjang benda, sejajarkan pangkalnya dulu. Benda yang ujungnya lebih jauh berarti lebih panjang.",
                    visual = null
                ),
                StudyCard(
                    title = "Membandingkan Berat Benda",
                    body = "Bayangkan sebuah timbangan jungkat-jungkit. Sisi yang turun lebih rendah berarti bendanya lebih berat.",
                    example = "Contoh: Semangka lebih berat daripada apel, dan bola kapas lebih ringan daripada buku.",
                    audioText = "Pada timbangan, sisi yang turun lebih rendah berarti benda itu lebih berat, sedangkan sisi yang naik lebih ringan.",
                    visual = null
                )
            )
            "jam" in title || "waktu" in title || tid.contains("ukur-01") -> listOf(
                StudyCard(
                    title = "Cara Membaca Jam",
                    body = "Jarum pendek berwarna oranye menunjukkan jam. Jarum panjang berwarna ungu menunjukkan menit.",
                    example = "Contoh: Jarum panjang di 12 artinya tepat (.00). Di angka 6 artinya lewat 30 menit (.30).",
                    audioText = "Ingat ya, jarum pendek menunjukkan jam dan jarum panjang menunjukkan menit. Jika jarum panjang di angka dua belas, artinya jam tepat.",
                    visual = MathVisual(kind = "clock", hour = 7, minute = 30, interactive = true)
                ),
                StudyCard(
                    title = "Menghitung Nilai Uang & Satuan",
                    body = "Jumlahkan nilai tiap koin atau lembar uang dari yang paling besar dulu supaya lebih mudah.",
                    example = "Contoh: Rp500 + Rp200 + Rp100 = Rp800. Sedangkan 1 meter = 100 sentimeter.",
                    audioText = "Saat menghitung uang, mulai dari nilai terbesar dulu agar mudah dijumlahkan.",
                    visual = MathVisual(kind = "coins", values = listOf(500, 200, 100))
                )
            )
            "geo" in tid || "bangun" in title || "sudut" in title || "luas" in title || "keliling" in title || "volume" in title -> listOf(
                StudyCard(
                    title = "Mengenal Bentuk Bangun",
                    body = "Amati jumlah sisi lurus dan titik sudutnya. Segitiga punya 3 sisi, persegi punya 4 sisi sama panjang, dan lingkaran berbentuk bundar tanpa sudut.",
                    example = "Contoh: Keliling adalah jumlah panjang semua sisi di sekeliling bangun.",
                    audioText = "Perhatikan jumlah sisi dan sudut setiap bangun. Segitiga punya tiga sisi, persegi punya empat sisi sama panjang, dan lingkaran tidak bersudut.",
                    visual = MathVisual(kind = "geometry_shape", shape = if (kelas <= 2) "segitiga" else "sudut_siku")
                ),
                StudyCard(
                    title = "Jenis Sudut & Bangun Ruang",
                    body = "Sudut siku-siku tepat 90 derajat seperti pojok buku. Sudut lancip lebih kecil dari 90 derajat, dan sudut tumpul lebih besar dari 90 derajat.",
                    example = "Contoh: Kubus punya 6 sisi berbentuk persegi yang sama besar.",
                    audioText = "Sudut siku-siku besarnya sembilan puluh derajat seperti pojok buku. Sudut lancip lebih kecil dan sudut tumpul lebih besar.",
                    visual = MathVisual(kind = "geometry_shape", shape = if (kelas >= 5) "kubus" else "persegi")
                )
            )
            "data" in tid || "diagram" in title || "tabel" in title || "rata" in title -> listOf(
                StudyCard(
                    title = "Membaca Diagram Batang",
                    body = "Batang yang paling tinggi menunjukkan jumlah terbanyak. Batang paling pendek menunjukkan jumlah paling sedikit.",
                    example = "Contoh: Selisih artinya jumlah terbanyak dikurangi jumlah paling sedikit.",
                    audioText = "Pada diagram batang, batang paling tinggi berarti paling banyak, dan batang paling pendek berarti paling sedikit.",
                    visual = MathVisual(kind = "bar_chart", labels = listOf("Apel", "Jeruk", "Mangga"), counts = listOf(4, 6, 8))
                ),
                StudyCard(
                    title = "Menghitung Jumlah & Rata-Rata",
                    body = "Untuk mencari total, jumlahkan semua batang. Untuk mencari rata-rata, bagi total dengan banyaknya data.",
                    example = "Contoh: Total 4 + 6 + 8 = 18. Rata-rata = 18 dibagi 3 = 6.",
                    audioText = "Jumlahkan semua data untuk mencari total, lalu bagi banyaknya kelompok untuk mencari rata-rata.",
                    visual = MathVisual(kind = "number_line", start = 0, end = 10, mark = 6)
                )
            )
            else -> listOf(
                StudyCard(
                    title = "Pahami Nilai Tempat & Langkahnya",
                    body = "Pisahkan ratusan, puluhan, dan satuan supaya hitungan lebih rapi. Kamu juga bisa membuka Kertas Coret-Coret di kanan atas!",
                    example = if (kelas <= 2) "Contoh: 24 terdiri dari 2 puluhan (20) dan 4 satuan (4)."
                    else "Contoh: Saat menjumlahkan bersusun, hitung dari satuan di kanan terlebih dahulu.",
                    audioText = "Mari belajar dulu tentang ${spokenId(rawTitle)}. Pisahkan nilai tempat dengan rapi, lalu hitung langkah demi langkah.",
                    visual = MathVisual(kind = "base_ten", value = if (kelas <= 2) 24 else 135, interactive = true)
                ),
                StudyCard(
                    title = "Cek Lagi dengan Garis Bilangan",
                    body = "Menambah berarti melompat ke kanan. Mengurangi berarti melompat ke kiri. Periksa hasilmu sebelum menekan tombol periksa.",
                    example = "Contoh: Mulai dari 7, lompat 5 langkah ke kanan menjadi 12.",
                    audioText = "Menambah artinya maju ke kanan pada garis bilangan, sedangkan mengurangi artinya mundur ke kiri.",
                    visual = MathVisual(kind = "number_line", start = 5, end = 15, mark = 7, jump = 5)
                )
            )
        }
    }

    private fun ipasCards(tid: String, title: String, rawTitle: String): List<StudyCard> {
        val diagram = when {
            "tumbuhan" in title || "fotosintesis" in title || "tanaman" in title -> "bagian_tumbuhan"
            "air" in title || "iklim" in title || "siklus" in title -> "siklus_air"
            "wujud" in title || "padat" in title || "gaya" in title || "energi" in title -> "wujud_zat"
            "surya" in title || "planet" in title || "rotasi" in title -> "tata_surya"
            "cahaya" in title || "bunyi" in title -> "sifat_cahaya"
            "listrik" in title || "magnet" in title -> "rangkaian_listrik"
            else -> "cuaca_siang_malam"
        }
        return listOf(
            StudyCard(
                title = "Amati Gambar: $rawTitle",
                body = "Ilmu pengetahuan alam dimulai dari mengamati ciptaan Allah di sekitar kita dengan teliti. Perhatikan bagian-bagian penting pada gambar.",
                example = "Tips: Cari kata kunci pada setiap soal, lalu hubungkan dengan kejadian sehari-hari di rumah atau alam.",
                audioText = "Mari belajar dulu tentang ${spokenId(rawTitle)}. Amati gambar dengan teliti dan hubungkan dengan hal yang kamu temui sehari-hari.",
                visual = MathVisual(kind = "science_diagram", diagram = diagram)
            ),
            StudyCard(
                title = "Cara Menjawab Soal Sains",
                body = "Baca sebab dan akibatnya dengan tenang. Jika ragu, ketuk tombol lampu petunjuk untuk mendapat bantuan tanpa kehilangan semangat.",
                example = "Ingat: Setiap kejadian alam punya urutan dan alasan yang teratur.",
                audioText = "Perhatikan sebab dan akibat pada setiap pertanyaan. Jika perlu bantuan, ketuk tombol lampu petunjuk.",
                visual = MathVisual(
                    kind = "step_flow",
                    steps = listOf("1. Amati ciri benda atau kejadian", "2. Pahami sebab dan manfaatnya", "3. Pilih jawaban paling tepat")
                )
            )
        )
    }

    private fun englishCards(tid: String, title: String, rawTitle: String): List<StudyCard> {
        val badge = when {
            "greet" in title || "color" in title -> "Good Morning!"
            "family" in title || "classroom" in title -> "My Classroom"
            "time" in title || "daily" in title -> "It is 07.00"
            "food" in title || "room" in title -> "May I, please?"
            else -> "Let's Learn!"
        }
        return listOf(
            StudyCard(
                title = "Kosakata Inti: $rawTitle",
                body = "Dengarkan bunyi kata bahasa Inggris dengan saksama, lalu ingat artinya dalam bahasa Indonesia.",
                example = "Tips: Ucapkan kata yang kamu dengar dengan suara pelan agar lebih cepat hafal!",
                audioText = "Mari kenali kosakata bahasa Inggris untuk topik $rawTitle. Dengarkan baik-baik dan tirukan pelafalannya.",
                visual = MathVisual(kind = "vocab_visual", swatchColor = "sky", badgeText = badge, subtitle = rawTitle)
            ),
            StudyCard(
                title = "Susun Kata dengan Rapi",
                body = "Untuk soal menyusun kalimat bahasa Inggris, ingat urutannya: siapa pelakunya, apa kegiatannya, lalu keterangan tempat atau waktu.",
                example = "Contoh: I (saya) + read (membaca) + a book (sebuah buku).",
                audioText = "Saat menyusun kalimat bahasa Inggris, mulai dari pelaku, lalu kata kerja, kemudian objeknya.",
                visual = MathVisual(
                    kind = "step_flow",
                    steps = listOf("Pelaku (I / She / He)", "Kata Kerja (read / go / eat)", "Objek & Waktu (a book)")
                )
            )
        )
    }

    private fun paiCards(tid: String, title: String, rawTitle: String): List<StudyCard> {
        val steps = when {
            "wudu" in title || "wudhu" in title || "bersuci" in title ->
                listOf("Niat dan membaca Basmalah", "Mencuci tangan, berkumur, dan membasuh wajah", "Membasuh tangan hingga siku, mengusap kepala, dan membasuh kaki")
            "zakat" in title || "sedekah" in title || "infak" in title ->
                listOf("Zakat: kewajiban bagi yang mampu", "Infak & Sedekah: berbagi harta atau kebaikan secara sukarela", "Niat ikhlas hanya karena Allah")
            "asmaul" in title || "iman" in title || "rukun" in title ->
                listOf("Mengenal nama-nama Allah yang indah", "Meyakini dengan hati yang tulus", "Mengamalkan sikap jujur dan amanah setiap hari")
            else ->
                listOf("Awali setiap kebaikan dengan Basmalah", "Bersyukur kepada Allah dengan Alhamdulillah", "Berbakti kepada orang tua dan bersikap santun")
        }
        return listOf(
            StudyCard(
                title = "Inti Pelajaran: $rawTitle",
                body = "Menuntut ilmu agama adalah ibadah yang mulia. Pahami maknanya agar bisa kita amalkan setiap hari.",
                example = "Jangan lupa niatkan belajar karena Allah dan ucapkan Bismillah sebelum memulai.",
                audioText = "Mari belajar dulu tentang ${spokenId(rawTitle)}. Awali dengan Bismillah dan pahami inti kebaikannya untuk diamalkan sehari-hari.",
                visual = MathVisual(kind = "step_flow", steps = steps)
            ),
            StudyCard(
                title = "Adab Penuntut Ilmu",
                body = "Baca pertanyaan dengan tenang dan teliti. Setiap jawaban benar disertai penjelasan singkat agar kamu makin paham.",
                example = "Kamu bisa mengajak ayah atau bunda membaca bersama penjelasan di setiap soal.",
                audioText = "Bacalah soal dengan tenang dan simak penjelasannya agar ilmumu semakin bermanfaat.",
                visual = MathVisual(kind = "vocab_visual", swatchColor = "mint", badgeText = "Bismillah", subtitle = "Ilmu yang bermanfaat & akhlak mulia")
            )
        )
    }

    private fun pancasilaCards(tid: String, title: String, rawTitle: String): List<StudyCard> {
        return listOf(
            StudyCard(
                title = "5 Lambang Sila Pancasila",
                body = "Setiap sila punya lambang khusus di perisai Garuda: 1 Bintang, 2 Rantai, 3 Pohon Beringin, 4 Kepala Banteng, dan 5 Padi dan Kapas.",
                example = "Tips: Ingat urutannya dari sila pertama sampai sila kelima.",
                audioText = "Mari ingat lima lambang Pancasila. Satu bintang, dua rantai, tiga pohon beringin, empat kepala banteng, lima padi dan kapas.",
                visual = MathVisual(
                    kind = "step_flow",
                    steps = listOf("1. Bintang • 2. Rantai", "3. Pohon Beringin • 4. Kepala Banteng", "5. Padi dan Kapas")
                )
            ),
            StudyCard(
                title = "Hidup Rukun, Hak & Kewajiban",
                body = "Kewajiban adalah hal yang harus kita lakukan dulu, sedangkan hak adalah hal yang kita terima setelah menunaikan kewajiban.",
                example = "Contoh: Menjaga kebersihan kelas (kewajiban) agar dapat belajar di ruang nyaman (hak).",
                audioText = "Dahulukan kewajiban sebelum menuntut hak agar suasana di rumah dan sekolah selalu rukun.",
                visual = MathVisual(kind = "vocab_visual", swatchColor = "peach", badgeText = rawTitle, subtitle = "Rukun, Adil, & Saling Menghargai")
            )
        )
    }

    private fun indoCards(rawTitle: String, elementName: String): List<StudyCard> = listOf(
        StudyCard(
            title = "Kunci $elementName",
            body = "Bacalah setiap kalimat dari awal sampai tanda titik. Perhatikan huruf kapital pada awal kalimat dan nama orang atau tempat.",
            example = "Tips: Bayangkan isi kalimatnya supaya mudah menemukan pokok pikiran dan tanda baca yang tepat.",
            audioText = "Mari bersiap untuk materi ${spokenId(rawTitle)}. Baca kalimat dari awal sampai titik dan perhatikan huruf kapital serta tanda bacanya.",
            visual = MathVisual(
                kind = "step_flow",
                steps = listOf("1. Baca kalimat utuh sampai titik", "2. Cari kata kunci atau ide pokok", "3. Periksa huruf kapital & ejaan")
            )
        )
    )

    private fun arabicCards(rawTitle: String, isBainaYadaik: Boolean): List<StudyCard> = listOf(
        StudyCard(
            title = if (isBainaYadaik) "Tips Latihan Baina Yadaik" else "Tips Latihan Bahasa Arab",
            body = "Tekan tombol suara untuk mendengar pelafalan huruf dan harakatnya. Perhatikan juga cara baca latin jika masih berlatih membaca huruf Arab.",
            example = "Tips: Ulangi ucapan kata Arab sebanyak 3 kali supaya langsung melekat di ingatan!",
            audioText = "Mari berlatih ${spokenId(rawTitle)}. Dengarkan suara pelafalan dan ulangi pelan-pelan agar cepat hafal.",
            visual = MathVisual(kind = "vocab_visual", swatchColor = "lilac", badgeText = "بِسْمِ اللَّهِ", subtitle = rawTitle)
        )
    )

    private fun japaneseCards(tid: String, rawTitle: String): List<StudyCard> {
        val (sampleWord, sampleMeaning) = when {
            tid.contains("a-01") -> "こんにちは" to "Halo / Selamat siang (konnichiwa)"
            tid.contains("a-02") -> "いち" to "Satu (ichi)"
            tid.contains("a-03") -> "あか" to "Merah (aka)"
            tid.contains("a-04") -> "ほん" to "Buku (hon)"
            tid.contains("a-05") -> "はは" to "Ibu (haha)"
            tid.contains("a-06") -> "まど" to "Jendela (mado)"
            tid.contains("a-07") -> "みず" to "Air minum (mizu)"
            tid.contains("a-08") -> "あめ" to "Hujan (ame)"
            tid.contains("b-01") -> "あ" to "Hiragana a"
            tid.contains("b-02") -> "さ" to "Hiragana sa"
            tid.contains("b-03") -> "じゅう" to "Sepuluh (juu)"
            tid.contains("b-04") -> "りんご" to "Apel (ringo)"
            tid.contains("b-05") -> "はる" to "Musim semi (haru)"
            tid.contains("c-01") -> "わたし" to "Saya (watashi)"
            tid.contains("c-02") -> "ペン" to "Pena (pen)"
            tid.contains("c-03") -> "よむ" to "Membaca (yomu)"
            tid.contains("c-04") -> "はい" to "Ya / Baik (hai)"
            else -> "あめ" to rawTitle
        }
        return listOf(
            StudyCard(
                title = "Tips Latihan Bahasa Jepang",
                body = "Setiap soal dilengkapi huruf Jepang (hiragana atau katakana), cara baca romaji, dan arti bahasa Indonesia agar mudah dipelajari bersama orang tua.",
                example = "Tips: Ucapkan romaji dengan lantang dan pelan, misalnya ohayou (selamat pagi) dan arigatou (terima kasih).",
                audioText = "Mari belajar bahasa Jepang dasar tentang ${spokenId(rawTitle)}. Perhatikan cara baca romaji dan artinya pelan-pelan.",
                visual = MathVisual(kind = "vocab_visual", swatchColor = "pink", badgeText = sampleWord, subtitle = sampleMeaning)
            )
        )
    }
}
