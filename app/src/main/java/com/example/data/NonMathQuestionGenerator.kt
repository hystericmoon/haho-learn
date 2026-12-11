package com.example.data

import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.VocabItem
import kotlin.random.Random

/**
 * 100% Free, Offline Infinite Non-Math Question & Reading Generator.
 *
 * Uses verified combinatorial templates (syllables, SPOK grammar, prefixes,
 * synonyms/antonyms, English dialogues/times/tenses, IPAS ecosystems/matter/
 * energy/organs/planets/history, Pancasila symbols/norms, PAI virtues, and
 * procedural micro-stories) to generate thousands of unique, curriculum-accurate
 * questions at $0 cost forever.
 */
object NonMathQuestionGenerator {

    private val indonesianNames = listOf("Zaid", "Aisyah", "Umar", "Fatimah", "Bilal", "Hafshah", "Salman", "Maryam", "Anas", "Zainab")
    private val places = listOf("perpustakaan sekolah", "serambi masjid", "halaman rumah", "taman kampung", "kebun mangga", "ruang belajar")

    fun generateNonMathSession(
        subject: SubjectKey,
        topicId: String,
        skillId: String,
        cpRef: String,
        bundled: List<PracticeItem>,
        rng: Random
    ): List<PracticeItem>? {
        val salt = rng.nextInt(1000, 9999)
        val lang = if (subject == SubjectKey.BINGGRIS) "en" else "id"
        val generated: List<PracticeItem> = when (topicId) {
            // Bahasa Indonesia
            "ind-A-tulis-01" -> genIndSukuKataTandaBaca(skillId, cpRef, salt, rng)
            "ind-B-tulis-01" -> genIndSpokImbuhan(skillId, cpRef, salt, rng)
            "ind-C-tulis-01" -> genIndSinonimAntonimHubung(skillId, cpRef, salt, rng)

            // Bahasa Inggris
            "eng-A-01" -> genEngGreetingsColorsNumbers(skillId, cpRef, salt, rng)
            "eng-A-02" -> genEngFamilyClassroom(skillId, cpRef, salt, rng)
            "eng-B-01" -> genEngDailyActivitiesTime(skillId, cpRef, salt, rng)
            "eng-B-02" -> genEngRoomsFoodPolite(skillId, cpRef, salt, rng)
            "eng-C-02" -> genEngPastFuturePlaces(skillId, cpRef, salt, rng)

            // IPAS
            "ipas-B-01" -> genIpasTumbuhanFotosintesis(skillId, cpRef, salt, rng)
            "ipas-B-02" -> genIpasWujudZat(skillId, cpRef, salt, rng)
            "ipas-B-03" -> genIpasGayaEnergi(skillId, cpRef, salt, rng)
            "ipas-B-04" -> genIpasBentangAlam(skillId, cpRef, salt, rng)
            "ipas-C-01" -> genIpasCahayaBunyiRantai(skillId, cpRef, salt, rng)
            "ipas-C-02" -> genIpasOrganTubuh(skillId, cpRef, salt, rng)
            "ipas-C-03" -> genIpasTataSurya(skillId, cpRef, salt, rng)
            "ipas-C-04" -> genIpasSejarahKemerdekaan(skillId, cpRef, salt, rng)

            // Pancasila Drills
            "pan-A-simbol-01" -> genPancasilaSimbol(skillId, cpRef, salt, rng)
            "pan-B-aturan-01" -> genPancasilaHakKewajiban(skillId, cpRef, salt, rng)
            "pan-C-fakta-01" -> genPancasilaSejarahNorma(skillId, cpRef, salt, rng)

            // PAI (BKPDM 020/2026)
            "pai-A-01" -> genPaiKalimatThayyibah(skillId, cpRef, salt, rng)
            "pai-B-01" -> genPaiAsmaulHusna(skillId, cpRef, salt, rng)
            "pai-C-01" -> genPaiZakatPeduli(skillId, cpRef, salt, rng)

            // No generator: curated items stay as they are (their audio comes from the content files).
            else -> return if (bundled.isNotEmpty()) bundled else null
        }
        return generated.map { if (it.id.startsWith("dyn-")) it.withLiveParts(lang) else it }
    }

    /**
     * Generates a fresh procedural reading comprehension micro-story on replay
     * (alternating or augmenting the curated story so kids always get new reading practice).
     */
    fun generateProceduralReadingLesson(
        subject: SubjectKey,
        baseLesson: ReadingLesson,
        rng: Random
    ): ReadingLesson {
        val salt = rng.nextInt(1000, 9999)
        val cpRef = baseLesson.cpRef
        val skillId = baseLesson.questions.firstOrNull()?.skillId ?: "${baseLesson.id}-s1"

        val lang = if (subject == SubjectKey.BINGGRIS) "en" else "id"
        val lesson = if (subject == SubjectKey.BINGGRIS) {
            buildEnglishReadingStory(salt, cpRef, skillId, rng)
        } else {
            buildIndonesianReadingStory(salt, cpRef, skillId, baseLesson.scene, rng)
        }
        return lesson.copy(questions = lesson.questions.map { it.withLiveParts(lang) })
    }

    // ==================== BAHASA INDONESIA ====================

    private fun genIndSukuKataTandaBaca(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val words = listOf(
            Triple("matahari", listOf("ma", "ta", "ha", "ri"), 4),
            Triple("sekolah", listOf("se", "ko", "lah"), 3),
            Triple("pelangi", listOf("pe", "la", "ngi"), 3),
            Triple("sepeda", listOf("se", "pe", "da"), 3),
            Triple("kelinci", listOf("ke", "lin", "ci"), 3),
            Triple("kupu-kupu", listOf("ku", "pu", "ku", "pu"), 4),
            Triple("belajar", listOf("be", "la", "jar"), 3),
            Triple("perpustakaan", listOf("per", "pus", "ta", "ka", "an"), 5),
            Triple("bendera", listOf("ben", "de", "ra"), 3),
            Triple("sahabat", listOf("sa", "ha", "bat"), 3),
            Triple("kelereng", listOf("ke", "le", "reng"), 3),
            Triple("mangga", listOf("mang", "ga"), 2)
        ).shuffled(rng)

        val w1 = words[0]
        val w2 = words[1]
        val w3 = words.first { it.second.size == 3 && it != w1 && it != w2 }
        val child = indonesianNames.random(rng)
        val place = places.random(rng)

        val punctPool = listOf(
            Triple("Siapa nama teman barumu___", "Tanda tanya (?)", "Kalimat tanya selalu diakhiri tanda tanya (?)."),
            Triple("Di mana $child meletakkan buku cerita___", "Tanda tanya (?)", "Kata 'di mana' membentuk kalimat tanya sehingga memakai tanda tanya (?)."),
            Triple("$child membaca buku di ${place}___", "Tanda titik (.)", "Kalimat berita diakhiri dengan tanda titik (.)."),
            Triple("Ayo kita jaga kebersihan kelas bersama___", "Tanda seru (!)", "Kalimat ajakan atau seruan diakhiri tanda seru (!)."),
            Triple("Wah, indah sekali pelangi itu___", "Tanda seru (!)", "Kalimat yang menyatakan kagum diakhiri tanda seru (!).")
        ).shuffled(rng)
        val p1 = punctPool[0]
        val p2 = punctPool[1]

        return listOf(
            mcq(
                id = "dyn-ind-a-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pemenggalan suku kata yang TEPAT untuk kata '${w1.first}' adalah ...",
                answer = w1.second.joinToString(" - "),
                distractors = listOf(
                    "${w1.first.take(1)} - ${w1.first.drop(1)}",
                    "${w1.first.take(3)} - ${w1.first.drop(3)}",
                    w1.second.reversed().joinToString(" - ")
                ),
                hint = "Ucapkan kata '${w1.first}' perlahan sambil bertepuk tangan setiap ketukan bunyi.",
                explanation = "'${w1.first}' terdiri atas ${w1.third} suku kata: ${w1.second.joinToString(" - ")}.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ind-a-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Susun suku kata berikut agar menjadi kata yang benar!",
                audioText = "Susun suku kata berikut agar menjadi kata ${w3.first}.",
                options = w3.second.shuffled(rng),
                answer = w3.second.joinToString(","),
                hint = "Kata yang dimaksud berawal dari suku kata '${w3.second.first()}'.",
                explanation = "Jika digabung berurutan, suku katanya membentuk kata '${w3.first}'.",
                difficulty = 1
            ),
            mcq(
                id = "dyn-ind-a-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Ada berapa suku kata pada kata '${w2.first}'?",
                answer = "${w2.third} suku kata",
                distractors = listOf(
                    "${(w2.third - 1).coerceAtLeast(1)} suku kata",
                    "${w2.third + 1} suku kata",
                    "${w2.third + 2} suku kata"
                ),
                hint = "Hitung ketukan bunyinya: ${w2.second.joinToString(" - ")}.",
                explanation = "Kata '${w2.first}' (${w2.second.joinToString("-")}) memiliki ${w2.third} suku kata.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-a-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Tanda baca yang tepat untuk melengkapi kalimat: \"${p1.first}\"",
                answer = p1.second,
                distractors = listOf("Tanda titik (.)", "Tanda tanya (?)", "Tanda seru (!)", "Tanda koma (,)").filter { it != p1.second }.take(3),
                hint = "Perhatikan apakah kalimat ini bertanya, bercerita, atau mengajak.",
                explanation = p1.third,
                difficulty = 2,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-a-$salt-5",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Lengkapi tanda baca yang tepat: \"${p2.first}\"",
                answer = p2.second,
                distractors = listOf("Tanda titik (.)", "Tanda tanya (?)", "Tanda seru (!)", "Tanda koma (,)").filter { it != p2.second }.take(3),
                hint = "Baca kembali intonasi akhir kalimatnya.",
                explanation = p2.third,
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genIndSpokImbuhan(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val spokTriples = listOf(
            listOf("Alya", "membaca", "buku cerita", "di perpustakaan"),
            listOf("Dimas", "menyiram", "bunga melati", "di halaman"),
            listOf("Nadia", "menggambar", "gunung tinggi", "di kelas"),
            listOf("Raka", "menulis", "surat pendek", "di meja belajar"),
            listOf("Ibu", "memasak", "sayur bayam", "di dapur"),
            listOf("Bima", "menanam", "bibit mangga", "di kebun sekolah")
        ).shuffled(rng)

        val s1 = spokTriples[0]
        val s2 = spokTriples[1]

        val prefixes = listOf(
            Triple("tulis", "menulis", "Huruf awal 't' luluh menjadi 'men-' pada awalan me-."),
            Triple("sapu", "menyapu", "Huruf awal 's' luluh menjadi 'meny-' pada awalan me-."),
            Triple("potong", "memotong", "Huruf awal 'p' luluh menjadi 'mem-' pada awalan me-."),
            Triple("kupas", "mengupas", "Huruf awal 'k' luluh menjadi 'meng-' pada awalan me-."),
            Triple("baca", "membaca", "Kata berawalan 'b' mendapat awalan 'mem-' tanpa luluh."),
            Triple("gambar", "menggambar", "Kata berawalan 'g' mendapat awalan 'meng-'."),
            Triple("sirami", "menyirami", "Huruf 's' luluh menjadi 'meny-' saat diberi awalan me-."),
            Triple("cuci", "mencuci", "Kata berawalan 'c' mendapat awalan 'men-'.")
        ).shuffled(rng)

        val p1 = prefixes[0]
        val p2 = prefixes[1]

        return listOf(
            mcq(
                id = "dyn-ind-b-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pada kalimat \"${s1.joinToString(" ")}\", bagian yang merupakan PREDIKAT (P) adalah ...",
                answer = s1[1],
                distractors = listOf(s1[0], s1[2], s1[3]),
                hint = "Predikat menunjukkan kegiatan atau pekerjaan yang dilakukan subjek.",
                explanation = "'${s1[1]}' adalah kata kerja yang menjadi Predikat (P).",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-b-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pada kalimat \"${s2.joinToString(" ")}\", bagian KETERANGAN TEMPAT (K) adalah ...",
                answer = s2[3],
                distractors = listOf(s2[0], s2[1], s2[2]),
                hint = "Keterangan tempat biasanya diawali kata 'di'.",
                explanation = "'${s2[3]}' menjelaskan lokasi kejadian, yaitu Keterangan tempat (K).",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-b-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bentuk kata berimbuhan 'me-' yang baku dari kata dasar '${p1.first}' adalah ...",
                answer = p1.second,
                distractors = listOf("me${p1.first}", "meng${p1.first}", "mem${p1.first}").filter { it != p1.second }.distinct().take(3),
                hint = "Ingat aturan peluluhan huruf K-T-S-P saat bertemu awalan me-.",
                explanation = p1.third,
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ind-b-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Susun potongan kalimat berikut mengikuti pola S - P - O - K!",
                audioText = "Susun potongan kalimat berikut mengikuti pola Subjek, Predikat, Objek, Keterangan.",
                options = s2.shuffled(rng),
                answer = s2.joinToString(","),
                hint = "Mulai dari pelakunya (${s2[0]}), lalu kata kerja, objek, dan tempat.",
                explanation = "Urutan S-P-O-K yang tepat adalah: ${s2.joinToString(" ")}.",
                difficulty = 2
            ),
            mcq(
                id = "dyn-ind-b-$salt-5",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Awalan 'me-' + kata dasar '${p2.first}' yang benar adalah ...",
                answer = p2.second,
                distractors = listOf("me${p2.first}", "men${p2.first}", "meny${p2.first}").filter { it != p2.second }.distinct().take(3),
                hint = "Ucapkan bentuk yang paling alami dan sesuai ejaan baku KBBI.",
                explanation = p2.third,
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genIndSinonimAntonimHubung(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val sinonim = listOf(
            Triple("rajin", "giat", listOf("malas", "lambat", "sedih")),
            Triple("indah", "elok", listOf("buruk", "kotor", "gelap")),
            Triple("cerdas", "pintar", listOf("bingung", "ragu", "pelan")),
            Triple("ramah", "baik hati", listOf("kasar", "jauh", "marah")),
            Triple("hemat", "irit", listOf("boros", "mahal", "cepat")),
            Triple("bahagia", "gembira", listOf("kecewa", "takut", "lelah"))
        ).shuffled(rng)

        val antonim = listOf(
            Triple("jujur", "bohong", listOf("benar", "tulus", "adil")),
            Triple("hemat", "boros", listOf("irit", "cukup", "murah")),
            Triple("berani", "penakut", listOf("tangguh", "kuat", "hebat")),
            Triple("ramai", "sepi", listOf("riuh", "meriah", "penuh")),
            Triple("tinggi", "rendah", listOf("panjang", "lebar", "besar")),
            Triple("dermawan", "kikir", listOf("murah hati", "peduli", "baik"))
        ).shuffled(rng)

        val konjungsi = listOf(
            Triple("Alya membawa payung ___ langit tampak mendung.", "karena", "Kata hubung 'karena' menyatakan hubungan sebab-akibat."),
            Triple("Dimas ingin bermain bola, ___ hari mulai hujan deras.", "tetapi", "Kata hubung 'tetapi' menyatakan pertentangan."),
            Triple("Siti mencuci tangan ___ makan siang bersama keluarga.", "sebelum", "Kata hubung 'sebelum' menyatakan urutan waktu."),
            Triple("Raka rajin berlatih matematika ___ nilainya meningkat pesat.", "sehingga", "Kata hubung 'sehingga' menyatakan akibat dari suatu tindakan."),
            Triple("Kamu ingin meminjam buku dongeng ___ buku sains?", "atau", "Kata hubung 'atau' menyatakan pilihan.")
        ).shuffled(rng)

        val syn = sinonim[0]
        val ant = antonim[0]
        val kon1 = konjungsi[0]
        val kon2 = konjungsi[1]

        return listOf(
            mcq(
                id = "dyn-ind-c-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "SINONIM (persamaan makna) dari kata '${syn.first}' adalah ...",
                answer = syn.second,
                distractors = syn.third,
                hint = "Sinonim berarti kata yang artinya sama atau mirip.",
                explanation = "Sinonim '${syn.first}' adalah '${syn.second}'.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-c-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "ANTONIM (lawan kata) dari kata '${ant.first}' adalah ...",
                answer = ant.second,
                distractors = ant.third,
                hint = "Antonim berarti kata yang maknanya berlawanan.",
                explanation = "Lawan kata dari '${ant.first}' adalah '${ant.second}'.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-c-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Lengkapi kalimat dengan kata hubung yang tepat:\n\"${kon1.first}\"",
                answer = kon1.second,
                distractors = listOf("karena", "tetapi", "atau", "sebelum", "sehingga").filter { it != kon1.second }.shuffled(rng).take(3),
                hint = "Pahami hubungan antara klausa pertama dan kedua.",
                explanation = kon1.third,
                difficulty = 2,
                rng = rng
            ),
            mcq(
                id = "dyn-ind-c-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pilih kata hubung yang paling tepat:\n\"${kon2.first}\"",
                answer = kon2.second,
                distractors = listOf("karena", "tetapi", "atau", "sebelum", "sehingga").filter { it != kon2.second }.shuffled(rng).take(3),
                hint = "Coba masukkan setiap pilihan lalu baca ulang kalimatnya.",
                explanation = kon2.third,
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ind-c-$salt-5",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Pasangkan setiap kata dengan SINONIM-nya yang tepat!",
                audioText = "Pasangkan setiap kata di kiri dengan sinonimnya di sebelah kanan.",
                options = sinonim.take(3).map { "${it.first}=${it.second}" },
                answer = sinonim.take(3).joinToString("|") { "${it.first}=${it.second}" },
                hint = "Cocokkan kata-kata yang memiliki arti serupa.",
                explanation = sinonim.take(3).joinToString(", ") { "${it.first} = ${it.second}" } + ".",
                difficulty = 2
            )
        )
    }

    // ==================== BAHASA INGGRIS ====================

    private fun genEngGreetingsColorsNumbers(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val greetings = listOf(
            Triple("Selamat pagi", "Good morning", "Digunakan di pagi hari sebelum pukul 12 siang."),
            Triple("Selamat siang / sore", "Good afternoon", "Digunakan dari siang hingga sore hari."),
            Triple("Selamat malam (saat menyapa)", "Good evening", "Digunakan untuk menyapa di malam hari."),
            Triple("Terima kasih", "Thank you", "'Thank you' berarti terima kasih dalam bahasa Inggris."),
            Triple("Sampai jumpa", "Goodbye", "'Goodbye' diucapkan saat berpisah.")
        ).shuffled(rng)

        val colors = listOf(
            "Merah" to "Red", "Biru" to "Blue", "Hijau" to "Green",
            "Kuning" to "Yellow", "Oranye" to "Orange", "Ungu" to "Purple", "Putih" to "White"
        ).shuffled(rng)

        val numbers = listOf(
            1 to "One", 2 to "Two", 3 to "Three", 4 to "Four", 5 to "Five",
            6 to "Six", 7 to "Seven", 8 to "Eight", 9 to "Nine", 10 to "Ten"
        ).shuffled(rng)

        val g1 = greetings[0]
        val c1 = colors[0]
        val n1 = numbers[0]

        return listOf(
            mcq(
                id = "dyn-eng-a1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "How do you say \"${g1.first}\" in English?",
                answer = g1.second,
                distractors = greetings.drop(1).map { it.second }.take(3),
                hint = "Pilih sapaan bahasa Inggris yang sesuai waktunya.",
                explanation = "${g1.first} = ${g1.second}. ${g1.third}",
                difficulty = 1,
                rng = rng,
                audioOverride = "How do you say ${g1.first} in English?"
            ),
            mcq(
                id = "dyn-eng-a1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "What color is \"${c1.first}\" in English?",
                answer = c1.second,
                distractors = colors.drop(1).map { it.second }.take(3),
                hint = "Ingat nama-nama warna dasar dalam bahasa Inggris.",
                explanation = "${c1.first} dalam bahasa Inggris adalah ${c1.second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-a1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Which English word means number ${n1.first}?",
                answer = n1.second,
                distractors = numbers.drop(1).map { it.second }.take(3),
                hint = "Hitung: one, two, three, four, five, six, seven, eight, nine, ten.",
                explanation = "Angka ${n1.first} dalam bahasa Inggris adalah ${n1.second}.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-eng-a1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Match each color with its English word!",
                audioText = "Match each color with its English word.",
                options = colors.take(3).map { "${it.first}=${it.second}" },
                answer = colors.take(3).joinToString("|") { "${it.first}=${it.second}" },
                hint = "Cocokkan warna di sebelah kiri dengan bahasa Inggrisnya.",
                explanation = colors.take(3).joinToString(", ") { "${it.first} = ${it.second}" } + ".",
                difficulty = 2
            )
        )
    }

    private fun genEngFamilyClassroom(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val family = listOf(
            "Ayah" to "Father", "Ibu" to "Mother", "Kakak/Adik Laki-laki" to "Brother",
            "Kakak/Adik Perempuan" to "Sister", "Kakek" to "Grandfather", "Nenek" to "Grandmother"
        ).shuffled(rng)

        val classroom = listOf(
            "Buku" to "Book", "Pensil" to "Pencil", "Tas" to "Bag",
            "Penggaris" to "Ruler", "Penghapus" to "Eraser", "Meja" to "Table", "Kursi" to "Chair"
        ).shuffled(rng)

        val f1 = family[0]
        val cl1 = classroom[0]
        val qty = rng.nextInt(2, 6)

        return listOf(
            mcq(
                id = "dyn-eng-a2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "What is \"${f1.first}\" in English?",
                answer = f1.second,
                distractors = family.drop(1).map { it.second }.take(3),
                hint = "Ingat anggota keluarga: Father, Mother, Brother, Sister.",
                explanation = "${f1.first} in English is ${f1.second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-a2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Look inside the school bag! \"${cl1.first}\" in English is ...",
                answer = cl1.second,
                distractors = classroom.drop(1).map { it.second }.take(3),
                hint = "Benda ini sering kita bawa ke sekolah.",
                explanation = "${cl1.first} = ${cl1.second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-a2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Choose the correct sentence for $qty ${cl1.second.lowercase()}s:",
                answer = "I have $qty ${cl1.second.lowercase()}s.",
                distractors = listOf(
                    "I have $qty ${cl1.second.lowercase()}.",
                    "I has $qty ${cl1.second.lowercase()}s.",
                    "I am $qty ${cl1.second.lowercase()}s."
                ),
                hint = "Subjek 'I' memakai 'have', dan benda lebih dari satu ditambah huruf '-s'.",
                explanation = "Untuk benda jamak ($qty), kita gunakan 'I have $qty ${cl1.second.lowercase()}s.'",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-eng-a2-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Match the classroom objects!",
                audioText = "Match the classroom objects with their English names.",
                options = classroom.take(3).map { "${it.first}=${it.second}" },
                answer = classroom.take(3).joinToString("|") { "${it.first}=${it.second}" },
                hint = "Pasangkan benda kelas dengan bahasa Inggrisnya.",
                explanation = classroom.take(3).joinToString(", ") { "${it.first} = ${it.second}" } + ".",
                difficulty = 2
            )
        )
    }

    private fun genEngDailyActivitiesTime(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val activities = listOf(
            Triple("bangun tidur", "wake up", "I wake up at six o'clock."),
            Triple("sarapan pagi", "have breakfast", "I have breakfast before school."),
            Triple("berangkat sekolah", "go to school", "I go to school at seven o'clock."),
            Triple("belajar", "study", "I study in the afternoon."),
            Triple("tidur malam", "go to sleep", "I go to sleep at nine o'clock.")
        ).shuffled(rng)

        val hour = rng.nextInt(5, 11)
        val hourWords = mapOf(
            5 to "five", 6 to "six", 7 to "seven", 8 to "eight", 9 to "nine", 10 to "ten"
        )
        val hWord = hourWords[hour] ?: "seven"
        val act1 = activities[0]
        val act2 = activities[1]

        return listOf(
            mcq(
                id = "dyn-eng-b1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "What does \"${act1.first}\" mean in English?",
                answer = act1.second,
                distractors = activities.drop(1).map { it.second }.take(3),
                hint = "Contoh kalimat: ${act1.third}",
                explanation = "${act1.first} = ${act1.second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-b1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "How do you say \"Pukul ${"%02d".format(hour)}.00\" in English?",
                answer = "It is $hWord o'clock.",
                distractors = listOf(
                    "It is half past $hWord.",
                    "It is ${hourWords[(hour % 6) + 5] ?: "eight"} o'clock.",
                    "It is a quarter to $hWord."
                ),
                hint = "Jam tepat (.00) dalam bahasa Inggris memakai 'o'clock'.",
                explanation = "Pukul ${"%02d".format(hour)}.00 = It is $hWord o'clock.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-eng-b1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Arrange the words into a good English sentence!",
                audioText = "Arrange the words into a good English sentence.",
                options = listOf("I", act2.second, "at", "$hWord o'clock").shuffled(rng),
                answer = "I,${act2.second},at,$hWord o'clock",
                hint = "Mulai dari subjek 'I', lalu kegiatan, lalu waktu.",
                explanation = "Kalimat yang benar: I ${act2.second} at $hWord o'clock.",
                difficulty = 2
            ),
            mcq(
                id = "dyn-eng-b1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Choose the correct verb: \"She ___ to school every morning.\"",
                answer = "goes",
                distractors = listOf("go", "going", "went"),
                hint = "Untuk subjek He/She dalam kebiasaan harian, kata kerja ditambah -s/-es.",
                explanation = "'She' menggunakan 'goes' pada Simple Present Tense.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genEngRoomsFoodPolite(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val rooms = listOf(
            Triple("Dapur", "Kitchen", "Mother cooks delicious food in the kitchen."),
            Triple("Kamar tidur", "Bedroom", "I sleep in my bedroom."),
            Triple("Ruang tamu", "Living room", "We watch TV in the living room."),
            Triple("Kamar mandi", "Bathroom", "I brush my teeth in the bathroom."),
            Triple("Ruang makan", "Dining room", "Our family eats dinner in the dining room.")
        ).shuffled(rng)

        val foods = listOf(
            "Nasi goreng" to "Fried rice", "Roti" to "Bread", "Susu" to "Milk",
            "Air putih" to "Water", "Telur" to "Egg", "Sup" to "Soup"
        ).shuffled(rng)

        val r1 = rooms[0]
        val f1 = foods[0]

        return listOf(
            mcq(
                id = "dyn-eng-b2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Where do we find \"${r1.first}\" in a house?",
                answer = r1.second,
                distractors = rooms.drop(1).map { it.second }.take(3),
                hint = r1.third,
                explanation = "${r1.first} = ${r1.second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-b2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "What is the polite way to ask for ${f1.second.lowercase()}?",
                answer = "May I have some ${f1.second.lowercase()}, please?",
                distractors = listOf(
                    "Give me ${f1.second.lowercase()} now!",
                    "I want ${f1.second.lowercase()} fast.",
                    "Where ${f1.second.lowercase()}?"
                ),
                hint = "Permintaan sopan diawali 'May I...' dan diakhiri 'please'.",
                explanation = "'May I have some ${f1.second.lowercase()}, please?' adalah kalimat permintaan yang sopan.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-eng-b2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Match the Indonesian food/drink with its English name!",
                audioText = "Match the food and drink with their English names.",
                options = foods.take(3).map { "${it.first}=${it.second}" },
                answer = foods.take(3).joinToString("|") { "${it.first}=${it.second}" },
                hint = "Pasangkan makanan dan minuman dengan terjemahan bahasa Inggrisnya.",
                explanation = foods.take(3).joinToString(", ") { "${it.first} = ${it.second}" } + ".",
                difficulty = 1
            ),
            mcq(
                id = "dyn-eng-b2-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Complete the sentence: \"${rooms[1].third.replace(rooms[1].second.lowercase(), "___")}\"",
                answer = rooms[1].second.lowercase(),
                distractors = rooms.filterIndexed { i, _ -> i != 1 }.map { it.second.lowercase() }.take(3),
                hint = "Cocokkan kegiatan dengan ruangan yang tepat di rumah.",
                explanation = rooms[1].third,
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genEngPastFuturePlaces(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val pastVerbs = listOf(
            Triple("go", "went", "Yesterday, Alya went to the library."),
            Triple("visit", "visited", "Last Sunday, we visited Borobudur."),
            Triple("play", "played", "Dimas played football yesterday afternoon."),
            Triple("read", "read", "She read a science book last night."),
            Triple("eat", "ate", "We ate satay at the market yesterday."),
            Triple("buy", "bought", "Father bought fresh mangoes yesterday.")
        ).shuffled(rng)

        val placesEng = listOf(
            "Perpustakaan" to "Library", "Rumah Sakit" to "Hospital",
            "Pasar" to "Market", "Museum" to "Museum", "Taman" to "Park"
        ).shuffled(rng)

        val v1 = pastVerbs[0]
        val v2 = pastVerbs[1]
        val pl1 = placesEng[0]

        return listOf(
            mcq(
                id = "dyn-eng-c2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "What is the Past Tense (Verb 2) of '${v1.first}'?",
                answer = v1.second,
                distractors = listOf("${v1.first}ing", "${v1.first}s", "will ${v1.first}"),
                hint = "Contoh: ${v1.third}",
                explanation = "Bentuk lampau (Past Tense) dari '${v1.first}' adalah '${v1.second}'.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-c2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Choose the correct Future Tense for tomorrow: \"Tomorrow, I ___ the ${pl1.second.lowercase()}.\"",
                answer = "will visit",
                distractors = listOf("visited", "visiting", "visits"),
                hint = "Rencana masa depan (tomorrow) menggunakan 'will + Verb 1'.",
                explanation = "'Tomorrow' menandakan masa depan, jadi gunakan 'will visit'.",
                difficulty = 2,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-c2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Which public place is \"${pl1.first}\" in English?",
                answer = pl1.second,
                distractors = placesEng.drop(1).map { it.second }.take(3),
                hint = "Pilih nama tempat umum dalam bahasa Inggris.",
                explanation = "${pl1.first} = ${pl1.second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-eng-c2-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Choose the correct Past Tense sentence using '${v2.first}':",
                answer = v2.third,
                distractors = listOf(
                    "Yesterday, we will ${v2.first} there.",
                    "Last week, she ${v2.first}ing happily.",
                    "Tomorrow, I ${v2.second} very early."
                ),
                hint = "Kata 'yesterday' atau 'last...' berpasangan dengan Verb 2 (${v2.second}).",
                explanation = "Kalimat Past Tense yang tepat adalah: \"${v2.third}\"",
                difficulty = 2,
                rng = rng
            )
        )
    }

    // ==================== IPAS (Fase B–C) ====================

    private fun genIpasTumbuhanFotosintesis(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val parts = listOf(
            "Akar" to "Menyerap air dan unsur hara dari tanah",
            "Batang" to "Menopang tumbuhan dan menyalurkan air",
            "Daun" to "Tempat berlangsungnya fotosintesis",
            "Bunga" to "Tempat terbentuknya buah dan biji",
            "Buah" to "Melindungi biji dan menyimpan cadangan makanan"
        ).shuffled(rng)

        val p1 = parts[0]
        val p2 = parts[1]

        return listOf(
            mcq(
                id = "dyn-ipas-b1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Apa fungsi utama bagian tumbuhan \"${p1.first}\"?",
                answer = p1.second,
                distractors = parts.drop(1).map { it.second }.take(3),
                hint = "Ingat peran ${p1.first.lowercase()} bagi pertumbuhan tanaman.",
                explanation = "Fungsi ${p1.first.lowercase()}: ${p1.second.lowercase()}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bagian tumbuhan dengan fungsi \"${p2.second.lowercase()}\" adalah ...",
                answer = p2.first,
                distractors = parts.filterIndexed { i, _ -> i != 1 }.map { it.first }.take(3),
                hint = "Hubungkan fungsi tersebut dengan organ tumbuhan.",
                explanation = "Fungsi ${p2.first.lowercase()}: ${p2.second.lowercase()}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Gas apa yang DIHASILKAN tumbuhan saat fotosintesis dan sangat dibutuhkan manusia untuk bernapas?",
                answer = "Oksigen (O2)",
                distractors = listOf("Karbon dioksida (CO2)", "Nitrogen", "Asap kendaraan"),
                hint = "Tumbuhan menyerap karbon dioksida dan melepaskan gas segar.",
                explanation = "Fotosintesis menghasilkan glukosa (makanan) dan oksigen (O2).",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ipas-b1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Pasangkan bagian tumbuhan dengan fungsinya!",
                audioText = "Pasangkan bagian tumbuhan dengan fungsinya yang tepat.",
                options = parts.take(3).map { "${it.first}=${partShort(it.first)}" },
                answer = parts.take(3).joinToString("|") { "${it.first}=${partShort(it.first)}" },
                hint = "Cocokkan organ tumbuhan dengan tugas utamanya.",
                explanation = parts.take(3).joinToString("; ") { "${it.first}: ${it.second}" } + ".",
                difficulty = 2
            )
        )
    }

    private fun genIpasWujudZat(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val changes = listOf(
            Triple("Es batu dibiarkan di ruang terbuka hingga menjadi air", "Mencair", "Perubahan padat menjadi cair disebut mencair."),
            Triple("Air dimasukkan ke dalam freezer hingga menjadi es batu", "Membeku", "Perubahan cair menjadi padat disebut membeku."),
            Triple("Air yang direbus terus-menerus hingga berubah menjadi uap", "Menguap", "Perubahan cair menjadi gas disebut menguap."),
            Triple("Munculnya titik-titik air di bagian luar gelas berisi es", "Mengembun", "Perubahan gas menjadi cair disebut mengembun."),
            Triple("Kapur barus di lemari pakaian lama-kelamaan habis menjadi gas", "Menyublim", "Perubahan padat langsung menjadi gas disebut menyublim.")
        ).shuffled(rng)

        val states = listOf(
            Triple("Bentuk dan volumenya tetap meskipun dipindahkan tempatnya", "Zat Padat", "Contohnya meja, batu, dan pensil."),
            Triple("Volumenya tetap tetapi bentuknya mengikuti wadahnya", "Zat Cair", "Contohnya air, minyak, dan sirup."),
            Triple("Mengisi seluruh ruangan dan bentuknya berubah-ubah", "Zat Gas", "Contohnya udara di dalam balon.")
        ).shuffled(rng)

        val c1 = changes[0]
        val c2 = changes[1]
        val st1 = states[0]

        return listOf(
            mcq(
                id = "dyn-ipas-b2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Peristiwa \"${c1.first}\" adalah contoh perubahan wujud ...",
                answer = c1.second,
                distractors = changes.drop(1).map { it.second }.take(3),
                hint = "Amati wujud awal dan wujud akhir bendanya.",
                explanation = c1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sifat zat: \"${st1.first}\". Ini merupakan sifat dari ...",
                answer = st1.second,
                distractors = listOf("Zat Padat", "Zat Cair", "Zat Gas", "Zat Listrik").filter { it != st1.second }.take(3),
                hint = st1.third,
                explanation = "${st1.second}: ${st1.first}. ${st1.third}",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Perubahan wujud yang terjadi pada \"${c2.first}\" disebut ...",
                answer = c2.second,
                distractors = changes.filterIndexed { i, _ -> i != 1 }.map { it.second }.take(3),
                hint = "Perhatikan apakah zat menyerap panas atau melepas panas.",
                explanation = c2.third,
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genIpasGayaEnergi(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val energies = listOf(
            Triple("Kipas angin menyala", "Listrik → Gerak", "Energi listrik menggerakkan motor baling-baling kipas."),
            Triple("Setrika listrik menjadi panas", "Listrik → Panas", "Energi listrik diubah menjadi energi panas untuk merapikan pakaian."),
            Triple("Lampu belajar menyala terang", "Listrik → Cahaya", "Energi listrik diubah menjadi energi cahaya."),
            Triple("Radio memutar lagu", "Listrik → Bunyi", "Energi listrik diubah menjadi energi bunyi."),
            Triple("Senter menyala menggunakan baterai", "Kimia → Cahaya", "Baterai menyimpan energi kimia yang berubah menjadi cahaya.")
        ).shuffled(rng)

        val forces = listOf(
            Triple("Buah mangga jatuh dari pohon ke tanah", "Gaya Gravitasi", "Bumi menarik semua benda ke arah pusat bumi."),
            Triple("Rem sepeda membuat roda berhenti melaju", "Gaya Gesek", "Gesekan antara kampas rem dan pelek memperlambat gerak."),
            Triple("Magnet menarik penjepit kertas dari besi", "Gaya Magnet", "Magnet dapat menarik benda-benda logam tertentu."),
            Triple("Anak panah melesat saat tali busur dilepaskan", "Gaya Pegas", "Benda elastis menghasilkan dorongan saat kembali ke bentuk semula.")
        ).shuffled(rng)

        val e1 = energies[0]
        val f1 = forces[0]
        val e2 = energies[1]

        return listOf(
            mcq(
                id = "dyn-ipas-b3-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Perubahan energi yang terjadi saat \"${e1.first}\" adalah ...",
                answer = e1.second,
                distractors = energies.drop(1).map { it.second }.take(3),
                hint = "Perhatikan sumber energinya dan hasil yang kita rasakan.",
                explanation = e1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b3-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Gaya utama yang bekerja pada peristiwa \"${f1.first}\" adalah ...",
                answer = f1.second,
                distractors = forces.drop(1).map { it.second }.take(3),
                hint = "Amati apa yang menyebabkan benda bergerak atau berhenti.",
                explanation = f1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b3-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Saat \"${e2.first}\", terjadi perubahan energi ...",
                answer = e2.second,
                distractors = energies.filterIndexed { i, _ -> i != 1 }.map { it.second }.take(3),
                hint = "Bandingkan energi masuk dan energi keluar alat tersebut.",
                explanation = e2.third,
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genIpasBentangAlam(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val landforms = listOf(
            Triple("Daerah pesisir pantai", "Nelayan dan petani garam", "Dekat laut sehingga cocok untuk menangkap ikan dan membuat garam."),
            Triple("Dataran tinggi / pegunungan sejuk", "Petani teh dan sayuran", "Suhu udara sejuk sangat ideal untuk kebun teh dan sayur."),
            Triple("Dataran rendah subur", "Petani padi dan perdagangan", "Tanah datar dan pengairan baik cocok untuk sawah dan permukiman.")
        ).shuffled(rng)

        val cultures = listOf(
            "Rumah Gadang" to "Sumatra Barat",
            "Tari Pendet" to "Bali",
            "Alat Musik Angklung" to "Jawa Barat",
            "Alat Musik Sasando" to "Nusa Tenggara Timur",
            "Rumah Honai" to "Papua"
        ).shuffled(rng)

        val l1 = landforms[0]
        val c1 = cultures[0]

        return listOf(
            mcq(
                id = "dyn-ipas-b4-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Mata pencaharian penduduk yang umum ditemui di \"${l1.first}\" adalah ...",
                answer = l1.second,
                distractors = landforms.drop(1).map { it.second } + listOf("Penambang salju"),
                hint = "Sesuaikan pekerjaan dengan sumber daya alam di lokasi tersebut.",
                explanation = l1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-b4-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Warisan budaya \"${c1.first}\" berasal dari daerah ...",
                answer = c1.second,
                distractors = cultures.drop(1).map { it.second }.take(3),
                hint = "Ingat kekayaan budaya Nusantara dari Sabang sampai Merauke.",
                explanation = "${c1.first} adalah warisan budaya dari ${c1.second}.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ipas-b4-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Pasangkan budaya Nusantara dengan daerah asalnya!",
                audioText = "Pasangkan budaya Nusantara dengan daerah asalnya.",
                options = cultures.take(3).map { "${it.first}=${it.second}" },
                answer = cultures.take(3).joinToString("|") { "${it.first}=${it.second}" },
                hint = "Cocokkan nama budaya dengan provinsinya.",
                explanation = cultures.take(3).joinToString(", ") { "${it.first} (${it.second})" } + ".",
                difficulty = 2
            )
        )
    }

    private fun genIpasCahayaBunyiRantai(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val chains = listOf(
            listOf("Padi", "Tikus", "Ular", "Elang"),
            listOf("Rumput", "Belalang", "Katak", "Ular"),
            listOf("Alga", "Ikan Kecil", "Ikan Besar", "Burung Bangau"),
            listOf("Daun", "Ulat", "Burung Pipit", "Elang")
        ).shuffled(rng)
        val chain = chains[0]

        val lightProps = listOf(
            Triple("Pensil di dalam gelas berisi air tampak seperti patah", "Cahaya dapat dibiaskan", "Pembiasan terjadi saat cahaya melewati dua medium berbeda (udara dan air)."),
            Triple("Wajah kita terlihat jelas di depan cermin datar", "Cahaya dapat dipantulkan", "Permukaan cermin yang rata memantulkan cahaya teratur."),
            Triple("Pelangi terbentuk setelah hujan terkena sinar matahari", "Cahaya dapat diuraikan", "Cahaya putih matahari diuraikan butir air menjadi spektrum warna."),
            Triple("Cahaya senter yang disorotkan membentuk berkas lurus", "Cahaya merambat lurus", "Cahaya selalu bergerak lurus jika tidak ada penghalang.")
        ).shuffled(rng)
        val lp = lightProps[0]

        return listOf(
            PracticeItem(
                id = "dyn-ipas-c1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Urutkan rantai makanan berikut dari PRODUSEN sampai KONSUMEN PUNCAK!",
                audioText = "Urutkan rantai makanan berikut dari produsen sampai konsumen puncak.",
                options = chain.shuffled(rng),
                answer = chain.joinToString(","),
                hint = "Rantai makanan selalu diawali tumbuhan hijau sebagai produsen (${chain.first()}).",
                explanation = "Urutan aliran energi: ${chain.joinToString(" → ")}.",
                difficulty = 1
            ),
            mcq(
                id = "dyn-ipas-c1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pada rantai makanan ${chain.joinToString(" → ")}, makhluk hidup yang berperan sebagai KONSUMEN TINGKAT 1 adalah ...",
                answer = chain[1],
                distractors = listOf(chain[0], chain[2], chain[3]),
                hint = "Konsumen tingkat 1 adalah pemakan langsung produsen (herbivora).",
                explanation = "${chain[1]} memakan ${chain[0]} (produsen), sehingga menjadi konsumen tingkat 1.",
                difficulty = 2,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-c1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Peristiwa \"${lp.first}\" membuktikan sifat cahaya yaitu ...",
                answer = lp.second,
                distractors = lightProps.drop(1).map { it.second }.take(3),
                hint = "Perhatikan bagaimana arah atau warna cahaya berubah.",
                explanation = lp.third,
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genIpasOrganTubuh(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val organs = listOf(
            "Paru-paru" to "Tempat pertukaran oksigen dan karbon dioksida",
            "Jantung" to "Memompa darah ke seluruh tubuh",
            "Lambung" to "Mencerna makanan dengan asam lambung dan enzim",
            "Usus Halus" to "Menyerap sari-sari makanan ke dalam darah",
            "Ginjal" to "Menyaring zat sisa dari darah menjadi urine"
        ).shuffled(rng)

        val o1 = organs[0]
        val o2 = organs[1]

        return listOf(
            mcq(
                id = "dyn-ipas-c2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Apa fungsi utama organ \"${o1.first}\" pada tubuh manusia?",
                answer = o1.second,
                distractors = organs.drop(1).map { it.second }.take(3),
                hint = "Ingat sistem tubuh (pernapasan, peredaran darah, pencernaan).",
                explanation = "Fungsi ${o1.first.lowercase()}: ${o1.second.lowercase()}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-c2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Organ tubuh dengan fungsi \"${o2.second.lowercase()}\" adalah ...",
                answer = o2.first,
                distractors = organs.filterIndexed { i, _ -> i != 1 }.map { it.first }.take(3),
                hint = "Pikirkan organ yang bekerja pada proses tersebut.",
                explanation = "Fungsi ${o2.first.lowercase()}: ${o2.second.lowercase()}.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ipas-c2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Urutkan perjalanan makanan pada sistem pencernaan manusia!",
                audioText = "Urutkan perjalanan makanan pada sistem pencernaan manusia.",
                options = listOf("Mulut", "Kerongkongan", "Lambung", "Usus Halus").shuffled(rng),
                answer = "Mulut,Kerongkongan,Lambung,Usus Halus",
                hint = "Makanan masuk dari mulut lalu turun ke kerongkongan.",
                explanation = "Urutan pencernaan: Mulut → Kerongkongan → Lambung → Usus Halus.",
                difficulty = 2
            )
        )
    }

    private fun genIpasTataSurya(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val planets = listOf(
            Triple("Merkurius", "Planet terdekat dari Matahari", "Merkurius adalah planet pertama dari Matahari."),
            Triple("Venus", "Planet terpanas dan sering disebut Bintang Fajar", "Atmosfer tebal Venus menahan panas sangat tinggi."),
            Triple("Mars", "Dijuluki Planet Merah karena permukaan berkarat besi", "Mars dikenal sebagai Planet Merah."),
            Triple("Yupiter", "Planet terbesar di Tata Surya", "Yupiter memiliki ukuran jauh lebih besar daripada planet lain."),
            Triple("Saturnus", "Planet dengan cincin yang paling jelas dan indah", "Cincin Saturnus tersusun dari es dan batuan."),
            Triple("Neptunus", "Planet terjauh dari Matahari yang berwarna biru", "Neptunus berada di orbit terluar Tata Surya.")
        ).shuffled(rng)

        val p1 = planets[0]
        val rotRev = listOf(
            Triple("Terjadinya siang dan malam setiap 24 jam", "Rotasi Bumi", "Rotasi adalah perputaran Bumi pada porosnya sendiri."),
            Triple("Perubahan musim di belahan bumi utara dan selatan", "Revolusi Bumi", "Revolusi adalah peredaran Bumi mengelilingi Matahari selama 365¼ hari."),
            Triple("Gerak semu harian Matahari terbit dari timur ke barat", "Rotasi Bumi", "Bumi berputar dari barat ke timur sehingga Matahari tampak terbit di timur.")
        ).random(rng)

        return listOf(
            mcq(
                id = "dyn-ipas-c3-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Planet manakah yang dikenal sebagai \"${p1.second}\"?",
                answer = p1.first,
                distractors = planets.drop(1).map { it.first }.take(3),
                hint = "Ingat urutan planet: Merkurius, Venus, Bumi, Mars, Yupiter, Saturnus, Uranus, Neptunus.",
                explanation = p1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-c3-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Peristiwa \"${rotRev.first}\" disebabkan oleh ...",
                answer = rotRev.second,
                distractors = listOf("Rotasi Bumi", "Revolusi Bumi", "Gerhana Bulan", "Pasang Surut").filter { it != rotRev.second }.take(3),
                hint = "Bedakan perputaran pada poros (rotasi) dengan mengelilingi Matahari (revolusi).",
                explanation = rotRev.third,
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ipas-c3-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Urutkan 4 planet dalam (planet berbatu) dari yang TERDEKAT dengan Matahari!",
                audioText = "Urutkan empat planet dalam dari yang terdekat dengan Matahari.",
                options = listOf("Merkurius", "Venus", "Bumi", "Mars").shuffled(rng),
                answer = "Merkurius,Venus,Bumi,Mars",
                hint = "Dimulai dari Merkurius dan diakhiri Mars.",
                explanation = "Urutan 4 planet dalam adalah Merkurius, Venus, Bumi, dan Mars.",
                difficulty = 2
            )
        )
    }

    private fun genIpasSejarahKemerdekaan(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val facts = listOf(
            Triple("Tanggal dibacakannya Proklamasi Kemerdekaan Indonesia", "17 Agustus 1945", "Ir. Soekarno dan Drs. Moh. Hatta memproklamasikan kemerdekaan pada 17 Agustus 1945."),
            Triple("Tokoh yang mengetik naskah Proklamasi Kemerdekaan", "Sayuti Melik", "Sayuti Melik mengetik naskah autentik Proklamasi."),
            Triple("Tokoh yang menjahit bendera pusaka Sang Saka Merah Putih", "Ibu Fatmawati", "Ibu Fatmawati menjahit bendera Merah Putih untuk upacara proklamasi."),
            Triple("Hari bersejarah ikrar Sumpah Pemuda", "28 Oktober 1928", "Sumpah Pemuda menyatukan bangsa, tanah air, dan bahasa Indonesia."),
            Triple("Pencipta lagu kebangsaan Indonesia Raya", "W. R. Supratman", "Wage Rudolf Supratman menciptakan lagu Indonesia Raya.")
        ).shuffled(rng)

        val f1 = facts[0]
        val f2 = facts[1]

        return listOf(
            mcq(
                id = "dyn-ipas-c4-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pilih jawaban yang tepat untuk \"${f1.first}\".",
                answer = f1.second,
                distractors = facts.drop(1).map { it.second }.take(3),
                hint = "Ingat peristiwa penting kemerdekaan bangsa Indonesia.",
                explanation = f1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-ipas-c4-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Jawaban yang tepat untuk \"${f2.first}\" adalah ...",
                answer = f2.second,
                distractors = facts.filterIndexed { i, _ -> i != 1 }.map { it.second }.take(3),
                hint = "Perhatikan peran pahlawan dan tanggal bersejarah Indonesia.",
                explanation = f2.third,
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ipas-c4-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Pasangkan peristiwa/peran kemerdekaan dengan tokoh atau tanggalnya!",
                audioText = "Pasangkan peristiwa kemerdekaan dengan tokoh atau tanggalnya.",
                options = facts.take(3).map { "${sejarahShort(it.first)}=${it.second}" },
                answer = facts.take(3).joinToString("|") { "${sejarahShort(it.first)}=${it.second}" },
                hint = "Hubungkan setiap peran sejarah dengan tokoh/tanggal yang tepat.",
                explanation = facts.take(3).joinToString("; ") { it.third },
                difficulty = 2
            )
        )
    }

    // ==================== PANCASILA & PAI ====================

    private fun genPancasilaSimbol(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val silas = listOf(
            Triple("Sila ke-1 (Ketuhanan Yang Maha Esa)", "Bintang", "Bintang melambangkan cahaya rohani Tuhan Yang Maha Esa."),
            Triple("Sila ke-2 (Kemanusiaan yang Adil dan Beradab)", "Rantai Emas", "Rantai yang saling berkaitan melambangkan manusia saling membantu."),
            Triple("Sila ke-3 (Persatuan Indonesia)", "Pohon Beringin", "Pohon beringin yang rindang melambangkan tempat berteduh seluruh bangsa."),
            Triple("Sila ke-4 (Kerakyatan / Musyawarah)", "Kepala Banteng", "Banteng adalah hewan sosial yang suka berkumpul seperti bermusyawarah."),
            Triple("Sila ke-5 (Keadilan Sosial)", "Padi dan Kapas", "Padi (pangan) dan kapas (sandang) melambangkan kemakmuran yang adil.")
        ).shuffled(rng)

        val s1 = silas[0]
        val s2 = silas[1]

        return listOf(
            mcq(
                id = "dyn-pan-a-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Apa lambang dari ${s1.first} pada perisai Garuda Pancasila?",
                answer = s1.second,
                distractors = silas.drop(1).map { it.second }.take(3),
                hint = "Ingat 5 lambang: Bintang, Rantai, Pohon Beringin, Kepala Banteng, Padi & Kapas.",
                explanation = s1.third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-pan-a-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Lambang '${s2.second}' melambangkan sila yang mana?",
                answer = s2.first,
                distractors = silas.filterIndexed { i, _ -> i != 1 }.map { it.first }.take(3),
                hint = s2.third,
                explanation = "${s2.second} adalah lambang ${s2.first}.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-pan-a-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Pasangkan sila Pancasila dengan lambangnya!",
                audioText = "Pasangkan sila Pancasila dengan lambangnya.",
                options = silas.take(3).map { "${it.first.substringBefore(" (")}=${it.second}" },
                answer = silas.take(3).joinToString("|") { "${it.first.substringBefore(" (")}=${it.second}" },
                hint = "Cocokkan urutan sila dengan simbol di perisai Garuda.",
                explanation = silas.take(3).joinToString(", ") { "${it.first.substringBefore(" (")} = ${it.second}" } + ".",
                difficulty = 2
            )
        )
    }

    private fun genPancasilaHakKewajiban(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val items = listOf(
            Triple("Mendapatkan pengajaran dan ilmu dari guru di kelas", "Hak siswa di sekolah", "Hak adalah sesuatu yang layak kita terima."),
            Triple("Menjaga kebersihan kelas dan menaati tata tertib", "Kewajiban siswa di sekolah", "Kewajiban adalah tanggung jawab yang harus kita laksanakan."),
            Triple("Bermusyawarah memilih ketua kelas dengan tertib", "Pengamalan Sila ke-4", "Musyawarah untuk mufakat mencerminkan Sila ke-4."),
            Triple("Berteman rukun tanpa membeda-bedakan suku dan daerah", "Pengamalan Sila ke-3", "Menjaga persatuan dalam keberagaman sesuai Sila ke-3."),
            Triple("Membantu teman yang terjatuh di halaman sekolah", "Pengamalan Sila ke-2", "Sikap tolong-menolong dan peduli sesama mencerminkan Sila ke-2.")
        ).shuffled(rng)

        return items.take(3).mapIndexed { i, entry ->
            mcq(
                id = "dyn-pan-b-$salt-${i + 1}",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Contoh sikap \"${entry.first}\" termasuk ...",
                answer = entry.second,
                distractors = items.filter { it != entry }.map { it.second }.distinct().take(3),
                hint = "Bedakan antara hak (yang diterima), kewajiban (yang dikerjakan), dan nilai sila.",
                explanation = entry.third,
                difficulty = if (i == 0) 1 else 2,
                rng = rng
            )
        }
    }

    private fun genPancasilaSejarahNorma(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val norms = listOf(
            Triple("Memakai helm dan berhenti saat lampu lalu lintas merah", "Norma Hukum", "Norma hukum dibuat negara dan bersifat mengikat dengan sanksi tegas."),
            Triple("Mengucapkan permisi dan berbicara sopan kepada orang yang lebih tua", "Norma Kesopanan", "Norma kesopanan bersumber dari tata pergaulan masyarakat."),
            Triple("Berkata jujur kepada teman dan orang tua", "Norma Kesusilaan", "Norma kesusilaan bersumber dari hati nurani manusia."),
            Triple("Beribadah sesuai agama dan kepercayaan masing-masing", "Norma Agama", "Norma agama bersumber dari ajaran Tuhan Yang Maha Esa.")
        ).shuffled(rng)

        return listOf(
            mcq(
                id = "dyn-pan-c-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Contoh perilaku \"${norms[0].first}\" merupakan pelaksanaan dari ...",
                answer = norms[0].second,
                distractors = norms.drop(1).map { it.second },
                hint = "Kenali sumber aturannya: agama, hati nurani, sopan santun, atau hukum negara.",
                explanation = norms[0].third,
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-pan-c-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Perilaku \"${norms[1].first}\" termasuk contoh ...",
                answer = norms[1].second,
                distractors = norms.filterIndexed { i, _ -> i != 1 }.map { it.second },
                hint = "Perhatikan lingkungan tempat aturan itu berlaku.",
                explanation = norms[1].third,
                difficulty = 2,
                rng = rng
            ),
            mcq(
                id = "dyn-pan-c-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Hari Lahir Pancasila diperingati bangsa Indonesia setiap tanggal ...",
                answer = "1 Juni",
                distractors = listOf("17 Agustus", "28 Oktober", "10 November"),
                hint = "Pidato Ir. Soekarno tentang dasar negara disampaikan pada 1 Juni 1945.",
                explanation = "1 Juni diperingati sebagai Hari Lahir Pancasila.",
                difficulty = 1,
                rng = rng
            )
        )
    }

    private fun genPaiKalimatThayyibah(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val phrases = listOf(
            Triple("Saat akan memulai belajar atau makan", "Bismillahirrahmanirrahim", "Membaca Basmalah memohon keberkahan sebelum beraktivitas."),
            Triple("Setelah selesai makan atau mendapat nikmat", "Alhamdulillah", "Hamdalah diucapkan sebagai rasa syukur kepada Allah."),
            Triple("Saat melihat keindahan alam ciptaan Allah", "Subhanallah", "Tasbih diucapkan untuk mengagungkan kesucian Allah."),
            Triple("Ketika tidak sengaja berbuat salah", "Astaghfirullah", "Istighfar diucapkan untuk memohon ampun kepada Allah.")
        ).shuffled(rng)

        return phrases.take(3).mapIndexed { i, p ->
            mcq(
                id = "dyn-pai-a-$salt-${i + 1}",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Kalimat thayyibah yang diucapkan ${p.first.lowercase()} adalah ...",
                answer = p.second,
                distractors = phrases.filter { it != p }.map { it.second }.take(3),
                hint = "Ingat adab mengucapkan kalimat baik sehari-hari.",
                explanation = p.third,
                difficulty = 1,
                rng = rng
            )
        }
    }

    private fun genPaiAsmaulHusna(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val namesAllah = listOf(
            "Ar-Rahman" to "Maha Pengasih",
            "Ar-Rahim" to "Maha Penyayang",
            "Al-Malik" to "Maha Merajai",
            "Al-Quddus" to "Maha Suci",
            "As-Salam" to "Maha Pemberi Keselamatan"
        ).shuffled(rng)

        return listOf(
            mcq(
                id = "dyn-pai-b-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Arti Asmaul Husna '${namesAllah[0].first}' adalah Allah ...",
                answer = namesAllah[0].second,
                distractors = namesAllah.drop(1).map { it.second }.take(3),
                hint = "Ingat makna nama-nama baik Allah dalam Asmaul Husna.",
                explanation = "${namesAllah[0].first} artinya Allah ${namesAllah[0].second}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-pai-b-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Menjaga barang titipan teman dengan baik dan mengembalikannya utuh mencerminkan sikap ...",
                answer = "Amanah (dapat dipercaya)",
                distractors = listOf("Tergesa-gesa", "Sombong", "Acuh tak acuh"),
                hint = "Amanah berarti bertanggung jawab atas kepercayaan yang diberikan.",
                explanation = "Menjaga titipan dengan jujur adalah wujud sikap amanah.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-pai-b-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "match",
                prompt = "Pasangkan Asmaul Husna dengan artinya!",
                audioText = "Pasangkan Asmaul Husna dengan artinya yang tepat.",
                options = namesAllah.take(3).map { "${it.first}=${it.second}" },
                answer = namesAllah.take(3).joinToString("|") { "${it.first}=${it.second}" },
                hint = "Cocokkan nama baik Allah dengan artinya.",
                explanation = namesAllah.take(3).joinToString(", ") { "${it.first} = ${it.second}" } + ".",
                difficulty = 2
            )
        )
    }

    private fun genPaiZakatPeduli(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val qs = listOf(
            Triple("Zakat yang wajib dikeluarkan menjelang Hari Raya Idulfitri berupa makanan pokok disebut ...", "Zakat Fitrah", listOf("Zakat Emas", "Sedekah Jalan", "Wakaf Tanah")),
            Triple("Berbagi rezeki dengan tulus tanpa ditentukan jumlah minimalnya untuk membantu sesama disebut ...", "Sedekah", listOf("Utang", "Pajak", "Pinjaman")),
            Triple("Hikmah utama berbagi kepada fakir miskin adalah ...", "Menumbuhkan kepedulian dan membersihkan harta", listOf("Membuat kita sombong", "Mengurangi persaudaraan", "Menunda kebaikan"))
        ).shuffled(rng)

        return qs.mapIndexed { i, q ->
            mcq(
                id = "dyn-pai-c-$salt-${i + 1}",
                skillId = skillId,
                cpRef = cpRef,
                prompt = q.first,
                answer = q.second,
                distractors = q.third,
                hint = "Ingat pelajaran berbagi, zakat, infak, dan sedekah.",
                explanation = "Jawaban yang tepat adalah ${q.second}.",
                difficulty = 1,
                rng = rng
            )
        }
    }

    // ==================== PROCEDURAL READING STORIES ====================

    private fun buildIndonesianReadingStory(
        salt: Int,
        cpRef: String,
        skillId: String,
        scene: String,
        rng: Random
    ): ReadingLesson {
        val hero = indonesianNames.random(rng)
        val friend = indonesianNames.filter { it != hero }.random(rng)
        val place = places.random(rng)
        val activity = listOf(
            Triple("membaca buku kisah teladan para sahabat", "rajin menuntut ilmu menambah kebaikan", "teladan"),
            Triple("menanam bibit pohon mangga", "merawat lingkungan adalah bentuk syukur atas ciptaan Allah", "bibit"),
            Triple("merapikan rak buku bersama", "tolong-menolong dalam kebaikan membuat pekerjaan ringan", "amanah")
        ).random(rng)
        val day = listOf("Senin pagi", "Rabu siang", "Sabtu pagi", "Jumat pagi").random(rng)

        val p1 = "Pada $day, $hero dan $friend pergi ke $place. Sebelum memulai, mereka mengucapkan Bismillah, lalu dengan semangat mulai ${activity.first}."
        val p2 = "Di sana, $hero mengajak $friend bekerja sama dengan tertib dan jujur. Mereka menyadari bahwa ${activity.second}."

        val questions = listOf(
            mcq(
                id = "dyn-read-id-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Ke manakah $hero dan $friend pergi pada $day?",
                answer = place.replaceFirstChar { it.uppercase() },
                distractors = places.filter { it != place }.shuffled(rng).take(3).map { it.replaceFirstChar { c -> c.uppercase() } },
                hint = "Lihat kalimat pertama pada cerita.",
                explanation = "Pada paragraf pertama disebutkan bahwa mereka pergi ke $place.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-read-id-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Kegiatan apa yang dilakukan $hero dan $friend di sana?",
                answer = activity.first.replaceFirstChar { it.uppercase() },
                distractors = listOf("Bermain hujan deras", "Tidur di kelas", "Berlari di jalan raya"),
                hint = "Cari kata kerja kegiatan mereka di paragraf pertama.",
                explanation = "$hero dan $friend dengan semangat mulai ${activity.first}.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-read-id-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pesan baik apa yang dapat kita pelajari dari cerita tersebut?",
                answer = activity.second.replaceFirstChar { it.uppercase() },
                distractors = listOf("Menunda pekerjaan sampai besok", "Bekerja sendiri tanpa peduli teman", "Melupakan kebersihan lingkungan"),
                hint = "Baca kembali kalimat terakhir pada paragraf kedua.",
                explanation = "Cerita ini mengajarkan bahwa ${activity.second}.",
                difficulty = 2,
                rng = rng
            )
        )

        return ReadingLesson(
            id = "dyn-read-id-$salt",
            cpRef = cpRef,
            title = "Kisah $hero di ${place.replaceFirstChar { it.uppercase() }}",
            scene = scene,
            paragraphs = listOf(p1, p2),
            audioText = "$p1 $p2",
            audioParts = listOf(
                "Pada $day,", "$hero dan $friend", "pergi ke $place.",
                "Sebelum memulai, mereka mengucapkan Bismillah, lalu dengan semangat mulai",
                "${activity.first}.",
                "Di sana,", "$hero mengajak $friend", "bekerja sama dengan tertib dan jujur.",
                "Mereka menyadari bahwa", "${activity.second}."
            ),
            vocabulary = listOf(
                VocabItem("Tertib", "Teratur dan mengikuti aturan dengan baik"),
                VocabItem("Bersemangat", "Penuh kesungguhan dan senang hati saat berbuat baik")
            ),
            questions = questions
        )
    }

    private fun buildEnglishReadingStory(
        salt: Int,
        cpRef: String,
        skillId: String,
        rng: Random
    ): ReadingLesson {
        val hero = listOf("Zaid", "Aisyah", "Umar", "Fatimah", "Bilal", "Hafshah").random(rng)
        val city = listOf("Bandung", "Bogor", "Malang", "Aceh").random(rng)
        val transport = listOf("train", "bus", "car").random(rng)
        val food = listOf("fried rice", "chicken satay", "sweet dates").random(rng)
        val day = listOf("Saturday", "Sunday").random(rng)

        val p1 = "Last $day, $hero went to $city with family by $transport. The morning air was cool and fresh."
        val p2 = "In $city, $hero visited a botanical garden and ate delicious $food. Everyone felt grateful and happy."

        val questions = listOf(
            mcq(
                id = "dyn-read-en-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Where did $hero go last $day?",
                answer = city,
                distractors = listOf("Yogyakarta", "Bandung", "Bali", "Malang", "Surabaya").filter { it != city }.shuffled(rng).take(3),
                hint = "Read the first sentence carefully.",
                explanation = "$hero went to $city last $day.",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-read-en-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "How did $hero travel to $city?",
                answer = "By $transport",
                distractors = listOf("train", "bus", "car", "ship").filter { it != transport }.take(3).map { "By $it" },
                hint = "Look for the word after 'by' in paragraph 1.",
                explanation = "The text says: '$hero went to $city with family by $transport.'",
                difficulty = 1,
                rng = rng
            ),
            mcq(
                id = "dyn-read-en-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "What delicious food did $hero eat in $city?",
                answer = food.replaceFirstChar { it.uppercase() },
                distractors = listOf("fried rice", "grilled fish", "sweet mango", "noodles").filter { it != food }.take(3).map { it.replaceFirstChar { c -> c.uppercase() } },
                hint = "Check paragraph 2 after the word 'ate'.",
                explanation = "$hero ate delicious $food in $city.",
                difficulty = 2,
                rng = rng
            )
        )

        return ReadingLesson(
            id = "dyn-read-en-$salt",
            cpRef = cpRef,
            title = "$hero's Fun Trip to $city",
            scene = "yard",
            paragraphs = listOf(p1, p2),
            audioText = "$p1 $p2",
            audioParts = listOf(
                "Last $day,", "$hero went to $city", "with family by $transport.",
                "The morning air was cool and fresh.",
                "In $city,", "$hero visited a botanical garden and ate delicious $food.",
                "Everyone felt grateful and happy."
            ),
            vocabulary = listOf(
                VocabItem("Sunny", "Cerah bermandikan sinar matahari"),
                VocabItem("Delicious", "Sangat enak / lezat")
            ),
            questions = questions
        )
    }

    private fun partShort(name: String): String = when (name) {
        "Akar" -> "Menyerap air dari tanah"
        "Batang" -> "Menopang tumbuhan"
        "Daun" -> "Tempat fotosintesis"
        "Bunga" -> "Tempat terbentuk buah"
        else -> "Melindungi biji"
    }

    private fun sejarahShort(fact: String): String = when {
        fact.contains("Proklamasi Kemerdekaan Indonesia") && fact.startsWith("Tanggal") -> "Tanggal Proklamasi"
        fact.contains("mengetik") -> "Pengetik naskah Proklamasi"
        fact.contains("menjahit") -> "Penjahit bendera pusaka"
        fact.contains("Sumpah Pemuda") -> "Hari Sumpah Pemuda"
        else -> "Pencipta lagu Indonesia Raya"
    }

    private fun mcq(
        id: String,
        skillId: String,
        cpRef: String,
        prompt: String,
        answer: String,
        distractors: List<String>,
        hint: String,
        explanation: String,
        difficulty: Int,
        rng: Random,
        audioOverride: String? = null
    ): PracticeItem {
        val cleanDistractors = distractors.filter { it != answer }.distinct().take(3)
        val options = (cleanDistractors + answer).shuffled(rng)
        return PracticeItem(
            id = id,
            skillId = skillId,
            cpRef = cpRef,
            type = "mcq",
            prompt = prompt,
            audioText = audioOverride ?: prompt,
            options = options,
            answer = answer,
            hint = hint,
            explanation = explanation,
            difficulty = difficulty
        )
    }
}
