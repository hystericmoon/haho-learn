package com.example.data

import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class PhonicsMode(val label: String, val localeTag: String, val isEnglish: Boolean) {
    INDONESIAN_SYLLABLES(label = "Suku Kata Indonesia", localeTag = "id-ID", isEnglish = false),
    ENGLISH_WORDS(label = "Lafal Bahasa Inggris", localeTag = "en-US", isEnglish = true)
}

data class PhonicsCard(
    val id: String,
    val word: String,
    val syllables: List<String>,
    val phoneticGuide: String,
    val meaning: String,
    val exampleSentence: String,
    val isEnglish: Boolean,
    val minKelas: Int = 1,
    val maxKelas: Int = 6
)

/**
 * 100% offline, zero-cost bilingual Audio Phonics & Pronunciation engine.
 * - Indonesian mode: teaches reading fluency by breaking real words into tappable syllables (suku kata).
 * - English mode: teaches practical SD English vocabulary with kid-friendly pronunciation guides & sentences.
 * - Speech matcher: normalized Levenshtein + token matcher for on-device Android SpeechRecognizer.
 */
object PhonicsEngine {

    private val indonesianBank: List<PhonicsCard> = listOf(
        // Kelas 1–2 (2–3 suku kata dasar, KV / KVK)
        PhonicsCard("ph-id-01", "buku", listOf("bu", "ku"), "bu-ku", "Benda untuk membaca dan belajar", "Aku suka membaca buku cerita.", false, 1, 3),
        PhonicsCard("ph-id-02", "bola", listOf("bo", "la"), "bo-la", "Mainan berbentuk bulat", "Zaid bermain bola di halaman rumah.", false, 1, 3),
        PhonicsCard("ph-id-03", "meja", listOf("me", "ja"), "me-ja", "Tempat meletakkan buku saat belajar", "Tas sekolah ditaruh rapi di dekat meja.", false, 1, 3),
        PhonicsCard("ph-id-04", "bunga", listOf("bu", "nga"), "bu-nga", "Bagian tumbuhan yang indah ciptaan Allah", "Ibu dan Fatimah menyiram bunga di taman pagi ini.", false, 1, 4),
        PhonicsCard("ph-id-05", "pelangi", listOf("pe", "la", "ngi"), "pe-la-ngi", "Lengkungan warna-warni setelah hujan", "Masyaallah, pelangi muncul indah setelah hujan.", false, 1, 4),
        PhonicsCard("ph-id-06", "kelinci", listOf("ke", "lin", "ci"), "ke-lin-ci", "Hewan bertelinga panjang yang suka melompat", "Kelinci putih itu makan wortel segar.", false, 1, 4),
        PhonicsCard("ph-id-07", "sekolah", listOf("se", "ko", "lah"), "se-ko-lah", "Tempat menuntut ilmu bersama guru dan teman", "Setiap pagi aku berangkat menuntut ilmu ke sekolah.", false, 1, 4),
        PhonicsCard("ph-id-08", "belajar", listOf("be", "la", "jar"), "be-la-jar", "Berusaha memahami ilmu yang bermanfaat", "Ayo kita mulai belajar dengan mengucap Bismillah.", false, 1, 4),
        PhonicsCard("ph-id-09", "sepeda", listOf("se", "pe", "da"), "se-pe-da", "Kendaraan roda dua yang dikayuh", "Bilal mengayuh sepeda dengan hati-hati.", false, 1, 4),
        PhonicsCard("ph-id-10", "amanah", listOf("a", "ma", "nah"), "a-ma-nah", "Sikap jujur dan dapat dipercaya", "Anak muslim selalu menjaga amanah dengan baik.", false, 1, 5),
        PhonicsCard("ph-id-11", "sahabat", listOf("sa", "ha", "bat"), "sa-ha-bat", "Teman baik yang saling menasihati dalam kebaikan", "Aku dan sahabatku saling membantu dalam kebaikan.", false, 1, 5),
        PhonicsCard("ph-id-12", "kelereng", listOf("ke", "le", "reng"), "ke-le-reng", "Bola kaca kecil untuk bermain", "Umar dan Anas bermain kelereng dengan jujur.", false, 1, 5),
        // Kelas 2–6 (3–4 suku kata, imbuhan, konsonan rangkap ng/ny)
        PhonicsCard("ph-id-13", "matahari", listOf("ma", "ta", "ha", "ri"), "ma-ta-ha-ri", "Bintang ciptaan Allah yang menyinari bumi", "Matahari terbit di sebelah timur atas izin Allah.", false, 1, 6),
        PhonicsCard("ph-id-14", "menyapu", listOf("me", "nya", "pu"), "me-nya-pu", "Membersihkan lantai memakai sapu", "Pagi ini Aisyah membantu Ibu menyapu teras.", false, 2, 6),
        PhonicsCard("ph-id-15", "menulis", listOf("me", "nu", "lis"), "me-nu-lis", "Mencatat ilmu dengan pensil atau pena", "Hafshah rajin menulis catatan ilmu di bukunya.", false, 1, 5),
        PhonicsCard("ph-id-16", "binatang", listOf("bi", "na", "tang"), "bi-na-tang", "Makhluk hidup seperti kucing dan burung", "Kita harus menyayangi binatang peliharaan.", false, 2, 6),
        PhonicsCard("ph-id-17", "perpustakaan", listOf("per", "pus", "ta", "ka", "an"), "per-pus-ta-ka-an", "Ruangan tempat meminjam dan membaca buku", "Di perpustakaan kita membaca dengan tenang.", false, 3, 6),
        PhonicsCard("ph-id-18", "lingkungan", listOf("ling", "ku", "ngan"), "ling-ku-ngan", "Keadaan alam di sekitar kita", "Mari menjaga lingkungan agar tetap bersih.", false, 3, 6),
        PhonicsCard("ph-id-19", "kebersihan", listOf("ke", "ber", "si", "han"), "ke-ber-si-han", "Keadaan bebas dari kotoran dan sampah", "Kebersihan kelas adalah tanggung jawab bersama.", false, 3, 6),
        PhonicsCard("ph-id-20", "gotong royong", listOf("go", "tong", "ro", "yong"), "go-tong ro-yong", "Bekerja bersama-sama demi kebaikan", "Warga melakukan gotong royong membersihkan selokan.", false, 3, 6),
        PhonicsCard("ph-id-21", "pengalaman", listOf("pe", "nga", "la", "man"), "pe-nga-la-man", "Kejadian yang pernah dialami sendiri", "Liburan ke desa memberi pengalaman berharga.", false, 3, 6),
        PhonicsCard("ph-id-22", "keberagaman", listOf("ke", "be", "ra", "ga", "man"), "ke-be-ra-ga-man", "Perbedaan suku, bahasa, dan budaya yang indah", "Keberagaman Indonesia membuat kita semakin kaya.", false, 4, 6),
        PhonicsCard("ph-id-23", "fotosintesis", listOf("fo", "to", "sin", "te", "sis"), "fo-to-sin-te-sis", "Cara tumbuhan membuat makanan memakai cahaya", "Daun hijau melakukan fotosintesis di siang hari.", false, 4, 6),
        PhonicsCard("ph-id-24", "tanggung jawab", listOf("tang", "gung", "ja", "wab"), "tang-gung ja-wab", "Sikap melaksanakan tugas dengan sungguh-sungguh", "Merapikan mainan adalah bentuk tanggung jawab.", false, 4, 6)
    )

    private val englishBank: List<PhonicsCard> = listOf(
        // Kelas 1–3
        PhonicsCard("ph-en-01", "Good morning", listOf("Good", "morn", "ing"), "gud mor-ning", "Selamat pagi", "Good morning, Teacher!", true, 1, 4),
        PhonicsCard("ph-en-02", "Thank you", listOf("Thank", "you"), "thengk yu", "Terima kasih", "Thank you for helping me.", true, 1, 4),
        PhonicsCard("ph-en-03", "Apple", listOf("Ap", "ple"), "ae-pel", "Buah apel", "I eat a sweet red apple.", true, 1, 3),
        PhonicsCard("ph-en-04", "Pencil", listOf("Pen", "cil"), "pen-sel", "Pensil", "This is my yellow pencil.", true, 1, 4),
        PhonicsCard("ph-en-05", "Water", listOf("Wa", "ter"), "wo-ter", "Air", "Please drink clean water every day.", true, 1, 4),
        PhonicsCard("ph-en-06", "Family", listOf("Fam", "i", "ly"), "fae-mi-li", "Keluarga", "I love my family very much.", true, 1, 5),
        PhonicsCard("ph-en-07", "School", listOf("School"), "skul", "Sekolah", "We go to school in the morning.", true, 1, 4),
        PhonicsCard("ph-en-08", "Butterfly", listOf("But", "ter", "fly"), "ba-ter-flai", "Kupu-kupu", "Look at the colorful butterfly!", true, 1, 5),
        PhonicsCard("ph-en-09", "Elephant", listOf("El", "e", "phant"), "e-le-fen", "Gajah", "The elephant has a long trunk.", true, 1, 5),
        PhonicsCard("ph-en-10", "Rainbow", listOf("Rain", "bow"), "rein-bou", "Pelangi", "We see a rainbow after rain.", true, 1, 5),
        // Kelas 3–6
        PhonicsCard("ph-en-11", "Library", listOf("Li", "brar", "y"), "lai-bre-ri", "Perpustakaan", "Let us read books in the library.", true, 3, 6),
        PhonicsCard("ph-en-12", "Breakfast", listOf("Break", "fast"), "brek-fes", "Sarapan pagi", "I have rice and egg for breakfast.", true, 2, 6),
        PhonicsCard("ph-en-13", "Classroom", listOf("Class", "room"), "klas-rum", "Ruang kelas", "Our classroom is neat and clean.", true, 2, 6),
        PhonicsCard("ph-en-14", "Beautiful", listOf("Beau", "ti", "ful"), "byu-ti-ful", "Indah / cantik", "Indonesia has beautiful mountains.", true, 3, 6),
        PhonicsCard("ph-en-15", "Together", listOf("To", "geth", "er"), "tu-ge-der", "Bersama-sama", "We study and play together.", true, 3, 6),
        PhonicsCard("ph-en-16", "Mountain", listOf("Moun", "tain"), "maun-ten", "Gunung", "The mountain air feels very cool.", true, 3, 6),
        PhonicsCard("ph-en-17", "Hospital", listOf("Hos", "pi", "tal"), "hos-pi-tel", "Rumah sakit", "Doctors help people at the hospital.", true, 3, 6),
        PhonicsCard("ph-en-18", "Vegetable", listOf("Veg", "e", "ta", "ble"), "vej-te-bel", "Sayuran", "Carrot is a healthy vegetable.", true, 3, 6),
        PhonicsCard("ph-en-19", "Favorite", listOf("Fa", "vor", "ite"), "fei-ve-rit", "Kesukaan / favorit", "My favorite subject is Math.", true, 4, 6),
        PhonicsCard("ph-en-20", "Tomorrow", listOf("To", "mor", "row"), "tu-mo-rou", "Besok", "Tomorrow we will visit the museum.", true, 4, 6),
        PhonicsCard("ph-en-21", "Environment", listOf("En", "vi", "ron", "ment"), "en-vai-ren-men", "Lingkungan", "We must protect our environment.", true, 5, 6),
        PhonicsCard("ph-en-22", "Adventure", listOf("Ad", "ven", "ture"), "ed-ven-cer", "Petualangan", "Reading opens a new adventure.", true, 5, 6)
    )

    /** Every card of both banks (used to list all phonics speech). */
    fun allCards(): List<PhonicsCard> = indonesianBank + englishBank

    fun generateDeck(
        mode: PhonicsMode,
        kelas: Int,
        count: Int = 6,
        rng: Random = Random.Default
    ): List<PhonicsCard> {
        val bank = when (mode) {
            PhonicsMode.INDONESIAN_SYLLABLES -> indonesianBank
            PhonicsMode.ENGLISH_WORDS -> englishBank
        }
        val gradeMatched = bank.filter { kelas in it.minKelas..it.maxKelas }
        val primary = gradeMatched.shuffled(rng)
        val fallback = bank.filter { it !in gradeMatched }.shuffled(rng)
        return (primary + fallback).take(count.coerceAtMost(bank.size))
    }

    /**
     * Evaluates speech-to-text recognition candidates against the target word.
     * Returns Pair(isMatched, scorePercent 0..100).
     */
    fun evaluateSpokenMatch(expected: String, spokenCandidates: List<String>): Pair<Boolean, Int> {
        val normExpected = normalize(expected)
        if (normExpected.isEmpty() || spokenCandidates.isEmpty()) return Pair(false, 0)

        var bestScore = 0
        for (candidate in spokenCandidates) {
            val normSpoken = normalize(candidate)
            if (normSpoken.isEmpty()) continue
            if (normSpoken == normExpected) return Pair(true, 100)
            // Exact phrase contained inside a slightly longer spoken utterance
            val tokens = normSpoken.split(" ")
            val expectedTokens = normExpected.split(" ")
            if (expectedTokens.all { it in tokens }) {
                bestScore = max(bestScore, 95)
                continue
            }
            val dist = levenshtein(normExpected, normSpoken)
            val maxLen = max(normExpected.length, normSpoken.length)
            val sim = (((maxLen - dist).toFloat() / maxLen.toFloat()) * 100f).toInt().coerceIn(0, 100)
            bestScore = max(bestScore, sim)
        }
        return Pair(bestScore >= 72, bestScore)
    }

    private fun normalize(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[a.length][b.length]
    }
}
