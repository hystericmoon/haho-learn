package com.example.data

enum class CoPlayTheme(val id: String, val label: String) {
    TADABBUR("tadabbur", "Tadabbur Alam"),
    ADAB("adab", "Adab & Keluarga"),
    PANCASILA("pancasila", "Hidup Rukun")
}

data class CoPlayCard(
    val id: String,
    val theme: CoPlayTheme,
    val title: String,
    val questionForChild: String,
    val parentGuide: String,
    val miniAction: String
)

/**
 * Parent-Child "Belajar Bareng" bedtime/weekend conversation cards.
 * Encourages calm, screen-healthy family talks aligned with Salafus Saleh values and Kurikulum Merdeka.
 */
object CoPlayDiscussionCatalog {

    val allCards: List<CoPlayCard> = listOf(
        CoPlayCard(
            id = "cp_tad_1",
            theme = CoPlayTheme.TADABBUR,
            title = "Mengapa Ada Siang dan Malam?",
            questionForChild = "Menurutmu, apa yang terjadi jika tidak pernah ada malam hari di bumi?",
            parentGuide = "Ajak anak mensyukuri nikmat Allah: siang untuk belajar dan beraktivitas, malam untuk beristirahat dengan tenang.",
            miniAction = "Malam ini, intip langit bersama dari jendela lalu ucapkan Subhanallah."
        ),
        CoPlayCard(
            id = "cp_tad_2",
            theme = CoPlayTheme.TADABBUR,
            title = "Perjalanan Setetes Air Hujan",
            questionForChild = "Dari mana datangnya air hujan, dan ke mana perginya setelah menyirami tanaman?",
            parentGuide = "Ceritakan secara sederhana tentang awan, hujan yang menyuburkan tanaman, dan pentingnya menghemat air di rumah.",
            miniAction = "Cek bersama apakah semua keran air di rumah sudah tertutup rapat."
        ),
        CoPlayCard(
            id = "cp_tad_3",
            theme = CoPlayTheme.TADABBUR,
            title = "Daun Hijau Pembuat Makanan",
            questionForChild = "Bagaimana cara pohon mendapatkan makanan padahal pohon tidak bisa berjalan ke dapur?",
            parentGuide = "Hubungkan dengan keajaiban fotosintesis: akar menyerap air dan daun menangkap cahaya matahari.",
            miniAction = "Siram satu pot tanaman di rumah bersama besok pagi."
        ),
        CoPlayCard(
            id = "cp_tad_4",
            theme = CoPlayTheme.TADABBUR,
            title = "Indahnya Keteraturan Planet",
            questionForChild = "Mengapa planet-planet di angkasa tidak saling bertabrakan saat bergerak?",
            parentGuide = "Jelaskan bahwa setiap benda langit bergerak di garis edarnya dengan sangat teratur atas kuasa Allah.",
            miniAction = "Ajak anak menggambar matahari dan 3 planet di kertas coret-coret."
        ),
        CoPlayCard(
            id = "cp_adab_1",
            theme = CoPlayTheme.ADAB,
            title = "Tiga Kata Ajaib di Rumah",
            questionForChild = "Kapan hari ini kamu mengucapkan 'tolong', 'terima kasih', atau 'maaf'?",
            parentGuide = "Beri pelukan dan pujian atas ucapan santun yang sudah dilakukan anak hari ini, sekecil apa pun.",
            miniAction = "Ucapkan terima kasih satu sama lain sebelum tidur malam ini."
        ),
        CoPlayCard(
            id = "cp_adab_2",
            theme = CoPlayTheme.ADAB,
            title = "Berani Jujur Saat Keliru",
            questionForChild = "Jika tidak sengaja memecahkan gelas atau menjatuhkan barang, apa yang paling baik kita lakukan?",
            parentGuide = "Yakinkan anak bahwa orang tua menghargai kejujuran jauh lebih tinggi daripada benda yang rusak.",
            miniAction = "Ceritakan satu kisah nyata saat ayah atau bunda memilih berkata jujur."
        ),
        CoPlayCard(
            id = "cp_adab_3",
            theme = CoPlayTheme.ADAB,
            title = "Menuntut Ilmu dengan Semangat",
            questionForChild = "Pelajaran apa yang paling seru minggu ini, dan hal baru apa yang ingin kamu ketahui besok?",
            parentGuide = "Ingatkan bahwa belajar dengan niat ikhlas adalah amal mulia yang memudahkan jalan menuju kebaikan.",
            miniAction = "Siapkan tas dan buku sekolah bersama dengan rapi untuk besok."
        ),
        CoPlayCard(
            id = "cp_adab_4",
            theme = CoPlayTheme.ADAB,
            title = "Berbagi Tanpa Menunggu Kaya",
            questionForChild = "Kebaikan kecil apa yang bisa kita bagikan kepada tetangga atau teman tanpa harus memakai uang?",
            parentGuide = "Tekankan bahwa senyum yang ramah, menyingkirkan duri di jalan, dan meminjamkan alat tulis juga termasuk sedekah.",
            miniAction = "Pilih 1 kebaikan kecil untuk dilakukan besok di sekolah atau rumah."
        ),
        CoPlayCard(
            id = "cp_pan_1",
            theme = CoPlayTheme.PANCASILA,
            title = "Aturan Membuat Rumah Nyaman",
            questionForChild = "Aturan apa di rumah kita yang menurutmu paling membantu semua orang merasa tenang?",
            parentGuide = "Dengarkan pendapat anak dengan serius; libatkan anak merawat kesepakatan keluarga bersama.",
            miniAction = "Sepakati jam belajar singkat 10 menit yang menyenangkan bersama anak."
        ),
        CoPlayCard(
            id = "cp_pan_2",
            theme = CoPlayTheme.PANCASILA,
            title = "Musyawarah Kecil di Keluarga",
            questionForChild = "Jika kakak dan adik ingin kegiatan yang berbeda di hari libur, bagaimana cara adil memilihnya?",
            parentGuide = "Kenalkan semangat bermusyawarah: saling mendengarkan, bergantian, dan mencari jalan tengah yang rukun.",
            miniAction = "Lakukan musyawarah kecil 2 menit untuk memilih menu sarapan besok."
        ),
        CoPlayCard(
            id = "cp_pan_3",
            theme = CoPlayTheme.PANCASILA,
            title = "Gotong Royong di Sekitar Kita",
            questionForChild = "Pekerjaan rumah mana yang terasa jauh lebih ringan dan cepat selesai jika dikerjakan bersama?",
            parentGuide = "Apresiasi setiap bantuan anak di rumah agar tumbuh rasa tanggung jawab sejak dini.",
            miniAction = "Lakukan 5 menit beres-beres ruang keluarga bersama-sama."
        )
    )

    fun cardsFor(theme: CoPlayTheme? = null): List<CoPlayCard> =
        if (theme == null) allCards else allCards.filter { it.theme == theme }
}
