package com.example.data

import com.example.data.model.CurriculumTopic
import com.example.data.model.MathVisual
import com.example.data.model.PracticeItem
import kotlin.math.abs
import kotlin.random.Random

/**
 * Generates fresh, randomized practice questions on every session so learners
 * never see the exact same questions or answer positions twice in a row.
 *
 * - Matematika (Kelas 1–6 / Fase A–C): Procedural template engine with verified
 *   arithmetic, everyday Indonesian story contexts, dynamic manipulatives,
 *   and smart plausible distractors.
 * - All other subjects: Difficulty-tiered question shuffling + MCQ/order option
 *   randomization while preserving official CP traceability.
 */
object DynamicQuestionEngine {

    private val names = listOf("Zaid", "Aisyah", "Umar", "Fatimah", "Bilal", "Hafshah", "Salman", "Maryam")
    private val countableItems = listOf("kurma", "mangga", "pensil warna", "stiker", "kue bolu", "jeruk", "buku catatan")

    fun prepareSessionItems(
        subject: SubjectKey,
        topic: CurriculumTopic,
        bundledItems: List<PracticeItem>,
        random: Random = Random.Default,
        sessionSize: Int = DEFAULT_SESSION_SIZE
    ): List<PracticeItem> {
        val targetSize = sessionSize.coerceAtLeast(1)
        val primarySkillId = topic.skills.firstOrNull()?.id
            ?: bundledItems.firstOrNull()?.skillId
            ?: "${topic.id}-s1"
        val cpRef = bundledItems.firstOrNull()?.cpRef ?: "046/H/KR/2025:${topic.id}"

        val dynamicItems = if (
            subject == SubjectKey.BARAB ||
            subject == SubjectKey.BAINA_YADAIK ||
            subject == SubjectKey.BJEPANG
        ) {
            null // hand-authored Arabic/Japanese items only; never regenerated
        } else if (subject == SubjectKey.MATEMATIKA) {
            generateMathSession(topic.id, primarySkillId, cpRef, bundledItems, random)
        } else {
            NonMathQuestionGenerator.generateNonMathSession(
                subject = subject,
                topicId = topic.id,
                skillId = primarySkillId,
                cpRef = cpRef,
                bundled = bundledItems,
                rng = random
            )
        }

        val selected = if (!dynamicItems.isNullOrEmpty()) {
            if (dynamicItems.size >= targetSize || bundledItems.isEmpty()) {
                capSessionSize(dynamicItems, random, targetSize)
            } else {
                val dynPrompts = dynamicItems.map { it.prompt.trim().lowercase() }.toSet()
                val remainingBundled = bundledItems.filter { it.prompt.trim().lowercase() !in dynPrompts }
                val needed = (targetSize - dynamicItems.size).coerceAtLeast(0)
                dynamicItems + capSessionSize(remainingBundled, random, needed)
            }
        } else {
            capSessionSize(bundledItems, random, targetSize)
        }
        return shuffleSessionSafely(selected, random)
    }

    const val DEFAULT_SESSION_SIZE = 15
    const val SESSION_SIZE = DEFAULT_SESSION_SIZE
    val ALLOWED_SESSION_SIZES = listOf(10, 15, 20)

    /**
     * Big item banks: pick [sessionSize] items with ~40% easy / ~40% medium / ~20% hard,
     * filling from neighbouring tiers when a tier is short. Returns all items if bank <= [sessionSize].
     */
    fun capSessionSize(
        items: List<PracticeItem>,
        random: Random,
        sessionSize: Int = DEFAULT_SESSION_SIZE
    ): List<PracticeItem> {
        val target = sessionSize.coerceAtLeast(1)
        if (items.size <= target) return items
        val tiers = listOf(1, 2, 3).associateWith { d ->
            items.filter { (it.difficulty.coerceIn(1, 3)) == d }.shuffled(random).toMutableList()
        }
        val hardWant = ((target * 2) + 5) / 10 // ~20% (10->2, 15->3, 20->4)
        val rem = (target - hardWant).coerceAtLeast(0)
        val easyWant = (rem + 1) / 2           // ~40% (10->4, 15->6, 20->8)
        val medWant = rem - easyWant           // ~40% (10->4, 15->6, 20->8)
        val want = mutableMapOf(1 to easyWant, 2 to medWant, 3 to hardWant)
        val picked = mutableListOf<PracticeItem>()
        var missing = 0
        // Neighbour order for filling a short tier.
        val fillOrder = mapOf(1 to listOf(2, 3), 2 to listOf(1, 3), 3 to listOf(2, 1))
        for (d in listOf(1, 2, 3)) {
            val pool = tiers.getValue(d)
            val n = minOf(want.getValue(d), pool.size)
            repeat(n) { picked.add(pool.removeAt(0)) }
            missing += want.getValue(d) - n
        }
        for (d in listOf(2, 1, 3)) {
            if (missing <= 0) break
            for (nb in fillOrder.getValue(d)) {
                val pool = tiers.getValue(nb)
                while (missing > 0 && pool.isNotEmpty()) {
                    picked.add(pool.removeAt(0)); missing--
                }
            }
        }
        return picked
    }

    /**
     * Prepares a reading lesson: uses curated passage with shuffled questions on first play,
     * and generates fresh procedural micro-stories on replay (or when forceProcedural = true).
     */
    fun prepareReadingLesson(
        subject: SubjectKey,
        baseLesson: com.example.data.model.ReadingLesson,
        forceProcedural: Boolean = false,
        random: Random = Random.Default
    ): com.example.data.model.ReadingLesson {
        val lesson = if (
            forceProcedural &&
            !baseLesson.listenOnly &&
            subject != SubjectKey.BARAB &&
            subject != SubjectKey.BAINA_YADAIK &&
            subject != SubjectKey.BJEPANG
        ) {
            NonMathQuestionGenerator.generateProceduralReadingLesson(subject, baseLesson, random)
        } else {
            baseLesson
        }
        return lesson.copy(questions = shuffleSessionSafely(lesson.questions, random))
    }

    /**
     * Shuffles question order within difficulty tiers and randomizes option positions
     * so answers are never memorized by slot.
     */
    fun shuffleSessionSafely(
        items: List<PracticeItem>,
        random: Random = Random.Default
    ): List<PracticeItem> {
        val byDifficulty = items
            .groupBy { it.difficulty }
            .toSortedMap()

        val ordered = byDifficulty.values.flatMap { group -> group.shuffled(random) }
        return ordered.map { item ->
            when (item.type) {
                "mcq" -> item.copy(options = item.options.shuffled(random))
                "order" -> item.copy(options = item.options.shuffled(random))
                "match" -> item.copy(options = item.options.shuffled(random))
                else -> item
            }
        }
    }

    private fun generateMathSession(
        topicId: String,
        skillId: String,
        cpRef: String,
        bundled: List<PracticeItem>,
        rng: Random
    ): List<PracticeItem>? {
        val salt = rng.nextInt(1000, 9999)
        val generated: List<PracticeItem> = when (topicId) {
            "mat-A-bil-01" -> genMatABil01(skillId, cpRef, salt, rng)
            "mat-A-bil-02" -> genMatABil02(skillId, cpRef, salt, rng)
            "mat-A-bil-03" -> genMatABil03(skillId, cpRef, salt, rng)
            "mat-A-alj-01" -> genMatAAlj01(skillId, cpRef, salt, rng)
            "mat-A-ukur-01" -> genMatAUkur01(skillId, cpRef, salt, rng)
            "mat-A-data-01" -> genBarChartSession(skillId, cpRef, salt, maxCount = 9, rng = rng)

            "mat-B-bil-01" -> genMatBBil01(skillId, cpRef, salt, rng)
            "mat-B-bil-02" -> genMatBBil02(skillId, cpRef, salt, rng)
            "mat-B-bil-03" -> genMatBBil03(skillId, cpRef, salt, rng)
            "mat-B-bil-04" -> genMatBBil04(skillId, cpRef, salt, rng)
            "mat-B-alj-01" -> genMatBAlj01(skillId, cpRef, salt, rng)
            "mat-B-ukur-01" -> genMatBUkur01(skillId, cpRef, salt, rng)
            "mat-B-geo-01" -> genMatBGeo01(skillId, cpRef, salt, bundled, rng)
            "mat-B-data-01" -> genBarChartSession(skillId, cpRef, salt, maxCount = 24, rng = rng)

            "mat-C-bil-01" -> genMatCBil01(skillId, cpRef, salt, rng)
            "mat-C-bil-02" -> genMatCBil02(skillId, cpRef, salt, rng)
            "mat-C-alj-01" -> genMatCAlj01(skillId, cpRef, salt, rng)
            "mat-C-ukur-01" -> genMatCUkur01(skillId, cpRef, salt, rng)
            "mat-C-geo-01" -> genMatCGeo01(skillId, cpRef, salt, rng)
            "mat-C-data-01" -> genMatCData01(skillId, cpRef, salt, rng)

            // e.g., mat-A-geo-01 uses curated shape recognition shuffled cleanly
            else -> return null
        }
        return generated.map { if (it.id.startsWith("dyn-")) it.withLiveParts("id") else it }
    }

    // --- FASE A (Kelas 1–2) ---

    private fun genMatABil01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val v1 = rng.nextInt(12, 39)
        val v2 = rng.nextInt(21, 59)
        val tens2 = v2 / 10
        val ones2 = v2 % 10
        val v3 = rng.nextInt(11, 29)
        val seq = generateDistinctInts(4, 11, 49, rng)
        val sortedAsc = seq.sorted()
        val beforeAfter = rng.nextInt(15, 48)

        return listOf(
            mcqNumber(
                id = "dyn-ab1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa jumlah balok puluhan dan satuan pada gambar?",
                answer = v1,
                hint = "Hitung batang puluhan (${v1 / 10} batang = ${(v1 / 10) * 10}), lalu tambah ${v1 % 10} kubus satuan.",
                explanation = "Ada ${v1 / 10} puluhan (${(v1 / 10) * 10}) dan ${v1 % 10} satuan, jadi jumlahnya $v1.",
                difficulty = 1,
                visual = MathVisual(kind = "base_ten", value = v1),
                rng = rng
            ),
            mcqString(
                id = "dyn-ab1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pada bilangan $v2, angka $tens2 menempati nilai tempat apa?",
                answer = "Puluhan (${tens2 * 10})",
                distractors = listOf("Satuan ($tens2)", "Ratusan (${tens2 * 100})", "Satuan ($ones2)"),
                hint = "Angka di sebelah kiri pada bilangan dua angka adalah puluhan.",
                explanation = "$v2 terdiri atas $tens2 puluhan (${tens2 * 10}) dan $ones2 satuan.",
                difficulty = 1,
                visual = MathVisual(kind = "base_ten", value = v2),
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ab1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Tulis bilangan yang terdiri atas ${v3 / 10} puluhan dan ${v3 % 10} satuan!",
                audioText = "Tulis bilangan yang terdiri atas ${v3 / 10} puluhan dan ${v3 % 10} satuan.",
                answer = v3.toString(),
                hint = "Gabungkan angka puluhan di depan dan angka satuan di belakang.",
                explanation = "${v3 / 10} puluhan dan ${v3 % 10} satuan ditulis $v3.",
                difficulty = 2,
                visual = MathVisual(kind = "base_ten", value = v3)
            ),
            PracticeItem(
                id = "dyn-ab1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Urutkan bilangan berikut dari yang TERKECIL ke TERBESAR!",
                audioText = "Urutkan bilangan berikut dari yang terkecil ke terbesar.",
                options = seq.map { it.toString() },
                answer = sortedAsc.joinToString(","),
                hint = "Bandingkan angka puluhannya terlebih dahulu.",
                explanation = "Urutan dari yang paling kecil adalah ${sortedAsc.joinToString(", ")}.",
                difficulty = 2
            ),
            mcqNumber(
                id = "dyn-ab1-$salt-5",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bilangan yang tepat sesudah $beforeAfter adalah ...",
                answer = beforeAfter + 1,
                hint = "Tambahkan 1 dari bilangan $beforeAfter.",
                explanation = "Setelah membilang $beforeAfter, bilangan berikutnya adalah ${beforeAfter + 1}.",
                difficulty = 1,
                visual = MathVisual(
                    kind = "number_line",
                    start = beforeAfter - 2,
                    end = beforeAfter + 3,
                    mark = beforeAfter,
                    jump = 1
                ),
                rng = rng
            )
        )
    }

    private fun genMatABil02(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val a1 = rng.nextInt(4, 11)
        val b1 = rng.nextInt(3, 20 - a1)
        val sum1 = a1 + b1

        val a2 = rng.nextInt(11, 20)
        val b2 = rng.nextInt(3, a2 - 2)
        val diff2 = a2 - b2

        val a3 = rng.nextInt(5, 12)
        val b3 = rng.nextInt(4, 20 - a3)
        val name1 = names.random(rng)
        val item1 = countableItems.random(rng)

        val a4 = rng.nextInt(12, 20)
        val b4 = rng.nextInt(4, 9)
        val name2 = names.random(rng)
        val item2 = countableItems.random(rng)

        val a5 = rng.nextInt(6, 13)
        val b5 = rng.nextInt(2, 20 - a5)

        return listOf(
            mcqNumber(
                id = "dyn-ab2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa hasil dari $a1 + $b1?",
                answer = sum1,
                hint = "Mulai dari angka $a1 di garis bilangan, lalu lompat maju $b1 langkah.",
                explanation = "$a1 ditambah $b1 sama dengan $sum1.",
                difficulty = 1,
                visual = MathVisual(kind = "number_line", start = 0, end = 20, mark = a1, jump = b1),
                rng = rng
            ),
            mcqNumber(
                id = "dyn-ab2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa hasil dari $a2 - $b2?",
                answer = diff2,
                hint = "Hitung mundur $b2 langkah mulai dari angka $a2.",
                explanation = "$a2 dikurangi $b2 menghasilkan $diff2.",
                difficulty = 1,
                visual = MathVisual(kind = "number_line", start = 0, end = 20, mark = a2, jump = -b2),
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ab2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "$name1 punya $a3 $item1. Ibu memberi $b3 $item1 lagi. Berapa jumlah $item1 $name1 sekarang?",
                audioText = "$name1 punya $a3 $item1. Ibu memberi $b3 $item1 lagi. Berapa jumlah $item1 $name1 sekarang?",
                answer = (a3 + b3).toString(),
                hint = "Karena diberi lagi, jumlahkan $a3 dan $b3.",
                explanation = "$a3 + $b3 = ${a3 + b3} $item1.",
                difficulty = 2
            ),
            mcqNumber(
                id = "dyn-ab2-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "$name2 membawa $a4 $item2. Sebanyak $b4 $item2 dibagikan kepada teman. Berapa sisanya?",
                answer = a4 - b4,
                hint = "Kurangkan $b4 dari $a4.",
                explanation = "$a4 dikurangi $b4 menyisakan ${a4 - b4} $item2.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ab2-$salt-5",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Hitung cepat: $a5 + $b5 = ...",
                audioText = "Hitung cepat, $a5 ditambah $b5 sama dengan berapa?",
                answer = (a5 + b5).toString(),
                hint = "Simpan $a5 di kepala, lalu hitung maju $b5 jari.",
                explanation = "$a5 + $b5 = ${a5 + b5}.",
                difficulty = 2
            )
        )
    }

    private fun genMatABil03(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val halfTotal = listOf(6, 8, 10, 12, 14, 16, 18, 20).random(rng)
        val quarterTotal = listOf(8, 12, 16, 20).random(rng)
        val item = countableItems.random(rng)
        val name = names.random(rng)
        val showQuarterFirst = rng.nextBoolean()
        val den1 = if (showQuarterFirst) 4 else 2
        val label1 = if (den1 == 4) "1/4 (seperempat)" else "1/2 (setengah)"
        val other1 = if (den1 == 4) "1/2 (setengah)" else "1/4 (seperempat)"

        return listOf(
            mcqString(
                id = "dyn-ab3-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bagian berwarna pada batang pecahan menunjukkan pecahan berapa?",
                answer = label1,
                distractors = listOf(other1, "1/3 (sepertiga)", "3/4 (tiga perempat)"),
                hint = "Hitung 1 bagian berwarna dari $den1 bagian sama besar.",
                explanation = "1 dari $den1 bagian sama besar ditulis $label1.",
                difficulty = 1,
                visual = MathVisual(kind = "fraction_bar", numerator = 1, denominator = den1),
                rng = rng
            ),
            mcqNumber(
                id = "dyn-ab3-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "$name punya $halfTotal $item. Setengah bagian diberikan kepada adik. Berapa $item yang diterima adik?",
                answer = halfTotal / 2,
                hint = "Setengah berarti dibagi 2 sama banyak.",
                explanation = "Setengah dari $halfTotal adalah $halfTotal ÷ 2 = ${halfTotal / 2}.",
                difficulty = 1,
                visual = MathVisual(kind = "fraction_bar", numerator = 1, denominator = 2),
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ab3-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Ada $quarterTotal potong martabak. Seperempat (1/4) bagian sudah dimakan. Berapa potong yang dimakan?",
                audioText = "Ada $quarterTotal potong martabak. Seperempat bagian sudah dimakan. Berapa potong yang dimakan?",
                answer = (quarterTotal / 4).toString(),
                hint = "Seperempat berarti membagi $quarterTotal menjadi 4 kelompok sama banyak.",
                explanation = "$quarterTotal dibagi 4 sama dengan ${quarterTotal / 4} potong.",
                difficulty = 2,
                visual = MathVisual(kind = "fraction_bar", numerator = 1, denominator = 4)
            ),
            mcqString(
                id = "dyn-ab3-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sebuah kue dipotong menjadi 4 bagian sama besar. 1 potong kue bernilai pecahan ...",
                answer = "1/4",
                distractors = listOf("1/2", "1/3", "2/3"),
                hint = "Pembilang adalah 1 potong, penyebut adalah 4 potong seluruhnya.",
                explanation = "Satu potong dari empat bagian sama besar adalah 1/4.",
                difficulty = 1,
                visual = MathVisual(kind = "fraction_bar", numerator = 1, denominator = 4),
                rng = rng
            ),
            mcqString(
                id = "dyn-ab3-$salt-5",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Manakah yang LEBIH BESAR: 1/2 pizza atau 1/4 pizza?",
                answer = "1/2 lebih besar daripada 1/4",
                distractors = listOf("1/4 lebih besar daripada 1/2", "Keduanya sama besar", "Tidak bisa dibandingkan"),
                hint = "Bayangkan membagi 1 pizza untuk 2 orang dibandingkan untuk 4 orang.",
                explanation = "Semakin sedikit potongan pembaginya, setiap potongannya semakin besar, jadi 1/2 > 1/4.",
                difficulty = 2,
                visual = MathVisual(
                    kind = "fraction_bar",
                    numerator = 1,
                    denominator = 2,
                    secondNumerator = 1,
                    secondDenominator = 4
                ),
                rng = rng
            )
        )
    }

    private fun genMatAAlj01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val step1 = listOf(2, 3, 5, 10).random(rng)
        val start1 = rng.nextInt(2, 12)
        val seq1 = List(4) { start1 + it * step1 }
        val ans1 = start1 + 4 * step1

        val step2 = listOf(2, 4, 5).random(rng)
        val start2 = rng.nextInt(5, 18)
        val missing2 = start2 + 2 * step2

        val target3 = rng.nextInt(12, 20)
        val known3 = rng.nextInt(4, target3 - 3)
        val ans3 = target3 - known3

        val orderNums = generateDistinctInts(4, 10, 60, rng)

        return listOf(
            mcqNumber(
                id = "dyn-aa1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Lanjutkan pola bilangan berikut: ${seq1.joinToString(", ")}, ...",
                answer = ans1,
                hint = "Perhatikan selisih antar bilangan selalu bertambah $step1.",
                explanation = "Pola bertambah $step1, jadi ${seq1.last()} + $step1 = $ans1.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-aa1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Isi bilangan yang hilang: $start2, ${start2 + step2}, ___, ${start2 + 3 * step2}",
                audioText = "Isi bilangan yang hilang pada pola $start2, ${start2 + step2}, titik-titik, ${start2 + 3 * step2}.",
                answer = missing2.toString(),
                hint = "Setiap langkah bertambah $step2.",
                explanation = "${start2 + step2} + $step2 = $missing2.",
                difficulty = 2
            ),
            PracticeItem(
                id = "dyn-aa1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Lengkapi kalimat matematika: $known3 + ___ = $target3",
                audioText = "$known3 ditambah berapa agar hasilnya $target3?",
                answer = ans3.toString(),
                hint = "Hitung selisih $target3 dikurangi $known3.",
                explanation = "Karena $known3 + $ans3 = $target3, maka angka yang tepat adalah $ans3.",
                difficulty = 2
            ),
            PracticeItem(
                id = "dyn-aa1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "order",
                prompt = "Urutkan bilangan berikut dari yang TERBESAR ke TERKECIL!",
                audioText = "Urutkan bilangan berikut dari yang terbesar ke terkecil.",
                options = orderNums.map { it.toString() },
                answer = orderNums.sortedDescending().joinToString(","),
                hint = "Cari bilangan dengan puluhan terbesar terlebih dahulu.",
                explanation = "Urutan dari terbesar adalah ${orderNums.sortedDescending().joinToString(", ")}.",
                difficulty = 2
            )
        )
    }

    private fun genMatAUkur01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val h1 = rng.nextInt(1, 12)
        val h2 = rng.nextInt(1, 12)
        val coins1 = listOf(500, 500, 200, 100).shuffled(rng).take(3)
        val total1 = coins1.sum()
        val coins2 = listOf(1000, 500, 500, 200).shuffled(rng).take(3)
        val total2 = coins2.sum()

        return listOf(
            mcqString(
                id = "dyn-au1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Jam pada gambar menunjukkan pukul berapa?",
                answer = "Pukul $h1.00",
                distractors = listOf(
                    "Pukul ${(h1 % 12) + 1}.00",
                    "Pukul $h1.30",
                    "Pukul ${if (h1 == 1) 12 else h1 - 1}.00"
                ),
                hint = "Jarum pendek menunjuk angka jam ($h1), jarum panjang di angka 12.",
                explanation = "Jarum pendek di $h1 dan jarum panjang di 12 menunjukkan pukul $h1.00.",
                difficulty = 1,
                visual = MathVisual(kind = "clock", hour = h1, minute = 0),
                rng = rng
            ),
            mcqString(
                id = "dyn-au1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Perhatikan jarum jam! Pukul berapakah yang ditunjukkan?",
                answer = "Pukul $h2.30",
                distractors = listOf(
                    "Pukul $h2.00",
                    "Pukul ${(h2 % 12) + 1}.30",
                    "Pukul $h2.15"
                ),
                hint = "Jarum panjang di angka 6 artinya lewat 30 menit (setengah).",
                explanation = "Jarum pendek melewati $h2 dan jarum panjang di 6 berarti pukul $h2.30.",
                difficulty = 2,
                visual = MathVisual(kind = "clock", hour = h2, minute = 30),
                rng = rng
            ),
            mcqString(
                id = "dyn-au1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa jumlah seluruh uang koin pada gambar?",
                answer = "Rp$total1",
                distractors = listOf("Rp${total1 + 200}", "Rp${(total1 - 100).coerceAtLeast(100)}", "Rp${total1 + 500}"),
                hint = "Jumlahkan nilai semua koin: ${coins1.joinToString(" + ")}.",
                explanation = "${coins1.joinToString(" + ")} = Rp$total1.",
                difficulty = 1,
                visual = MathVisual(kind = "coins", values = coins1),
                rng = rng
            ),
            PracticeItem(
                id = "dyn-au1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Hitung total nilai koin pada gambar (tulis angkanya saja, tanpa Rp)!",
                audioText = "Hitung total nilai koin pada gambar, tulis angkanya saja.",
                answer = total2.toString(),
                hint = "Tambahkan ${coins2.joinToString(" + ")}.",
                explanation = "Jumlah semua koin adalah $total2 rupiah.",
                difficulty = 2,
                visual = MathVisual(kind = "coins", values = coins2)
            )
        )
    }

    // --- FASE B (Kelas 3–4) ---

    private fun genMatBBil01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val v1 = rng.nextInt(125, 489)
        val a1 = rng.nextInt(120, 450)
        val b1 = rng.nextInt(115, 440)
        val a2 = rng.nextInt(235, 580)
        val b2 = rng.nextInt(148, 395)
        val name = names.random(rng)
        val item = countableItems.random(rng)

        return listOf(
            mcqNumber(
                id = "dyn-bb1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapakah bilangan yang ditunjukkan oleh balok ratusan, puluhan, dan satuan?",
                answer = v1,
                hint = "Ada ${v1 / 100} ratusan, ${(v1 % 100) / 10} puluhan, dan ${v1 % 10} satuan.",
                explanation = "${(v1 / 100) * 100} + ${((v1 % 100) / 10) * 10} + ${v1 % 10} = $v1.",
                difficulty = 1,
                visual = MathVisual(kind = "base_ten", value = v1),
                rng = rng
            ),
            mcqNumber(
                id = "dyn-bb1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Hitung penjumlahan bersusun: $a1 + $b1 = ...",
                answer = a1 + b1,
                hint = "Jumlahkan dari nilai tempat satuan, lalu puluhan, lalu ratusan.",
                explanation = "$a1 + $b1 = ${a1 + b1}.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-bb1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Koperasi sekolah punya $a2 $item. Datang kiriman baru $b2 $item. Berapa total $item sekarang?",
                audioText = "Koperasi sekolah punya $a2 $item. Datang kiriman baru $b2 $item. Berapa total $item sekarang?",
                answer = (a2 + b2).toString(),
                hint = "Gunakan penjumlahan bersusun $a2 + $b2 (ingat teknik menyimpan bila satuan ≥ 10).",
                explanation = "$a2 + $b2 = ${a2 + b2} $item.",
                difficulty = 2
            ),
            mcqString(
                id = "dyn-bb1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "$name membaca bilangan $v1. Nilai angka ${(v1 % 100) / 10} pada bilangan $v1 adalah ...",
                answer = "${((v1 % 100) / 10) * 10}",
                distractors = listOf("${(v1 % 100) / 10}", "${((v1 % 100) / 10) * 100}", "${(v1 / 100) * 100}"),
                hint = "Angka di tengah menempati nilai tempat puluhan.",
                explanation = "Angka ${(v1 % 100) / 10} berada di tempat puluhan, sehingga nilainya ${((v1 % 100) / 10) * 10}.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatBBil02(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        // Construct guaranteed borrowing subtraction (ones of minuend < ones of subtrahend)
        val h1 = rng.nextInt(4, 9)
        val t1 = rng.nextInt(2, 8)
        val o1 = rng.nextInt(1, 5)
        val a1 = h1 * 100 + t1 * 10 + o1
        val b1 = rng.nextInt(1, h1) * 100 + rng.nextInt(1, 6) * 10 + rng.nextInt(o1 + 2, 10)

        val a2 = rng.nextInt(520, 890)
        val b2 = rng.nextInt(175, 450)
        val a3 = rng.nextInt(310, 640)
        val b3 = rng.nextInt(135, 290)
        val name = names.random(rng)

        return listOf(
            mcqNumber(
                id = "dyn-bb2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa hasil pengurangan bersusun $a1 - $b1?",
                answer = a1 - b1,
                hint = "Pinjam 1 puluhan untuk satuan karena $o1 lebih kecil daripada ${b1 % 10}.",
                explanation = "$a1 - $b1 = ${a1 - b1}.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-bb2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Perpustakaan memiliki $a2 buku. Sebanyak $b2 buku sedang dipinjam siswa. Berapa sisa buku di rak?",
                audioText = "Perpustakaan memiliki $a2 buku. Sebanyak $b2 buku sedang dipinjam siswa. Berapa sisa buku di rak?",
                answer = (a2 - b2).toString(),
                hint = "Kurangkan $a2 dengan $b2 menggunakan cara bersusun.",
                explanation = "$a2 - $b2 = ${a2 - b2} buku.",
                difficulty = 2
            ),
            mcqNumber(
                id = "dyn-bb2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "$name punya $a3 butir kelereng. Ia memberikan $b3 butir kepada adiknya. Sisa kelereng $name adalah ...",
                answer = a3 - b3,
                hint = "Hitung $a3 dikurangi $b3.",
                explanation = "$a3 - $b3 = ${a3 - b3} butir kelereng.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-bb2-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Hitung cepat pengurangan: ${a1 + 40} - $b1 = ...",
                audioText = "Hitung ${a1 + 40} dikurangi $b1.",
                answer = (a1 + 40 - b1).toString(),
                hint = "Karena bilangan pertama lebih besar 40 dari $a1, hasilnya juga lebih besar 40.",
                explanation = "${a1 + 40} - $b1 = ${a1 + 40 - b1}.",
                difficulty = 3
            )
        )
    }

    private fun genMatBBil03(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val m1 = rng.nextInt(3, 9)
        val m2 = rng.nextInt(4, 10)
        val dDivisor = rng.nextInt(3, 9)
        val dQuotient = rng.nextInt(4, 10)
        val dDividend = dDivisor * dQuotient
        val boxes = rng.nextInt(4, 9)
        val perBox = rng.nextInt(6, 10)
        val name = names.random(rng)
        val item = countableItems.random(rng)

        return listOf(
            mcqNumber(
                id = "dyn-bb3-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa hasil perkalian $m1 × $m2?",
                answer = m1 * m2,
                hint = "Artinya menjumlahkan $m2 sebanyak $m1 kali.",
                explanation = "$m1 × $m2 = ${m1 * m2}.",
                difficulty = 1,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-bb3-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa hasil pembagian $dDividend ÷ $dDivisor?",
                answer = dQuotient,
                hint = "Cari bilangan yang jika dikalikan $dDivisor hasilnya $dDividend.",
                explanation = "Karena $dDivisor × $dQuotient = $dDividend, maka $dDividend ÷ $dDivisor = $dQuotient.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-bb3-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "$name membeli $boxes kotak $item. Setiap kotak berisi $perBox $item. Berapa jumlah seluruh $item?",
                audioText = "$name membeli $boxes kotak $item. Setiap kotak berisi $perBox $item. Berapa jumlah seluruh $item?",
                answer = (boxes * perBox).toString(),
                hint = "Kalikan banyak kotak ($boxes) dengan isi per kotak ($perBox).",
                explanation = "$boxes × $perBox = ${boxes * perBox} $item.",
                difficulty = 2
            ),
            PracticeItem(
                id = "dyn-bb3-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Bu Guru membagi ${dDivisor * (dQuotient + 1)} pensil sama banyak kepada $dDivisor siswa. Berapa pensil tiap siswa?",
                audioText = "Bu Guru membagi ${dDivisor * (dQuotient + 1)} pensil sama banyak kepada $dDivisor siswa. Berapa pensil tiap siswa?",
                answer = (dQuotient + 1).toString(),
                hint = "Bagi ${dDivisor * (dQuotient + 1)} dengan $dDivisor.",
                explanation = "${dDivisor * (dQuotient + 1)} ÷ $dDivisor = ${dQuotient + 1} pensil.",
                difficulty = 2
            )
        )
    }

    private fun genMatBBil04(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val basePairs = listOf(
            Triple(1, 2, 2), // 1/2 = 2/4
            Triple(1, 2, 3), // 1/2 = 3/6
            Triple(1, 3, 2), // 1/3 = 2/6
            Triple(2, 3, 2), // 2/3 = 4/6
            Triple(1, 4, 2)  // 1/4 = 2/8
        ).shuffled(rng)
        val p1 = basePairs[0]
        val eqNum = p1.first * p1.third
        val eqDen = p1.second * p1.third

        val tenths = rng.nextInt(1, 10)
        val compPairs = listOf(
            Pair("2/3" to "1/3", "2/3"),
            Pair("3/4" to "1/2", "3/4"),
            Pair("3/5" to "2/5", "3/5")
        ).random(rng)

        return listOf(
            mcqString(
                id = "dyn-bb4-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pecahan yang SENILAI dengan ${p1.first}/${p1.second} adalah ...",
                answer = "$eqNum/$eqDen",
                distractors = listOf("${eqNum + 1}/$eqDen", "$eqNum/${eqDen + 2}", "${p1.first}/${eqDen}"),
                hint = "Kalikan pembilang dan penyebut dengan angka yang sama (${p1.third}).",
                explanation = "${p1.first}×${p1.third} / ${p1.second}×${p1.third} = $eqNum/$eqDen.",
                difficulty = 1,
                visual = MathVisual(
                    kind = "fraction_bar",
                    numerator = p1.first,
                    denominator = p1.second,
                    secondNumerator = eqNum,
                    secondDenominator = eqDen
                ),
                rng = rng
            ),
            mcqString(
                id = "dyn-bb4-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bentuk desimal dari pecahan $tenths/10 adalah ...",
                answer = "0,$tenths",
                distractors = listOf("0,0$tenths", "$tenths,0", "1,$tenths"),
                hint = "Pecahan persepuluhan memiliki 1 angka di belakang koma.",
                explanation = "$tenths/10 ditulis dalam desimal sebagai 0,$tenths.",
                difficulty = 1,
                rng = rng
            ),
            mcqString(
                id = "dyn-bb4-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Manakah pecahan yang lebih besar antara ${compPairs.first.first} dan ${compPairs.first.second}?",
                answer = compPairs.second,
                distractors = listOf(compPairs.first.second, "Keduanya sama", "1/8"),
                hint = "Bandingkan bagian yang diarsir dari keseluruhan yang sama besar.",
                explanation = "${compPairs.second} memiliki bagian lebih besar daripada ${compPairs.first.second}.",
                difficulty = 2,
                rng = rng
            ),
            mcqString(
                id = "dyn-bb4-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bilangan desimal 0,$tenths jika diubah menjadi pecahan biasa adalah ...",
                answer = "$tenths/10",
                distractors = listOf("$tenths/100", "1/$tenths", "${tenths}/5"),
                hint = "Satu angka di belakang koma berarti penyebutnya 10.",
                explanation = "0,$tenths sama dengan $tenths per sepuluh ($tenths/10).",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatBAlj01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val addA = rng.nextInt(14, 45)
        val addAns = rng.nextInt(12, 39)
        val mulA = rng.nextInt(4, 9)
        val mulAns = rng.nextInt(5, 11)
        val step = rng.nextInt(4, 12)
        val start = rng.nextInt(10, 35)
        val seq = List(4) { start + it * step }

        return listOf(
            PracticeItem(
                id = "dyn-ba1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Tentukan nilai yang hilang: $addA + ___ = ${addA + addAns}",
                audioText = "$addA ditambah berapa agar sama dengan ${addA + addAns}?",
                answer = addAns.toString(),
                hint = "Kurangkan ${addA + addAns} dengan $addA.",
                explanation = "${addA + addAns} - $addA = $addAns.",
                difficulty = 1
            ),
            mcqNumber(
                id = "dyn-ba1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Jika $mulA × □ = ${mulA * mulAns}, maka nilai □ adalah ...",
                answer = mulAns,
                hint = "Gunakan pembagian: ${mulA * mulAns} ÷ $mulA.",
                explanation = "$mulA × $mulAns = ${mulA * mulAns}, sehingga □ = $mulAns.",
                difficulty = 2,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-ba1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bilangan berikutnya pada pola ${seq.joinToString(", ")}, ... adalah",
                answer = start + 4 * step,
                hint = "Selisih tiap bilangan adalah +$step.",
                explanation = "${seq.last()} + $step = ${start + 4 * step}.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ba1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Berapa nilai △ pada kalimat: ${addA + addAns} - △ = $addA?",
                audioText = "${addA + addAns} dikurangi berapa agar sama dengan $addA?",
                answer = addAns.toString(),
                hint = "Cari selisih ${addA + addAns} dan $addA.",
                explanation = "${addA + addAns} - $addAns = $addA.",
                difficulty = 2
            )
        )
    }

    private fun genMatBUkur01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val meters = rng.nextInt(2, 9)
        val extraCm = listOf(15, 25, 40, 50, 75).random(rng)
        val startHour = rng.nextInt(7, 11)
        val duration = rng.nextInt(2, 4)
        val coins = listOf(1000, 1000, 500, 500, 200).shuffled(rng).take(4)

        return listOf(
            PracticeItem(
                id = "dyn-bu1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Panjang tali $meters m lebih $extraCm cm. Berapa panjangnya dalam satuan cm?",
                audioText = "Panjang tali $meters meter lebih $extraCm sentimeter. Berapa panjangnya dalam sentimeter?",
                answer = (meters * 100 + extraCm).toString(),
                hint = "Ingat: 1 meter = 100 cm, jadi $meters m = ${meters * 100} cm.",
                explanation = "${meters * 100} cm + $extraCm cm = ${meters * 100 + extraCm} cm.",
                difficulty = 1
            ),
            mcqString(
                id = "dyn-bu1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Pelajaran dimulai pukul $startHour.00 selama $duration jam. Pelajaran selesai pukul ...",
                answer = "Pukul ${startHour + duration}.00",
                distractors = listOf(
                    "Pukul ${startHour + duration + 1}.00",
                    "Pukul ${startHour + duration - 1}.00",
                    "Pukul ${startHour + duration}.30"
                ),
                hint = "Tambahkan $duration jam dari pukul $startHour.00.",
                explanation = "$startHour + $duration = ${startHour + duration}, jadi selesai pukul ${startHour + duration}.00.",
                difficulty = 1,
                visual = MathVisual(kind = "clock", hour = startHour, minute = 0),
                rng = rng
            ),
            mcqString(
                id = "dyn-bu1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa jumlah uang koin pada gambar?",
                answer = "Rp${coins.sum()}",
                distractors = listOf("Rp${coins.sum() + 500}", "Rp${coins.sum() - 200}", "Rp${coins.sum() + 1000}"),
                hint = "Jumlahkan seluruh nilai koin: ${coins.joinToString(" + ")}.",
                explanation = "Total uang koin adalah Rp${coins.sum()}.",
                difficulty = 2,
                visual = MathVisual(kind = "coins", values = coins),
                rng = rng
            ),
            mcqNumber(
                id = "dyn-bu1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "$duration jam sama dengan berapa menit?",
                answer = duration * 60,
                hint = "1 jam = 60 menit.",
                explanation = "$duration × 60 menit = ${duration * 60} menit.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatBGeo01(
        skillId: String,
        cpRef: String,
        salt: Int,
        bundled: List<PracticeItem>,
        rng: Random
    ): List<PracticeItem> {
        val acute = listOf(30, 45, 60, 75).random(rng)
        val obtuse = listOf(105, 120, 135, 150).random(rng)
        val side = rng.nextInt(5, 14)

        val generated = listOf(
            mcqString(
                id = "dyn-bg1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sudut yang besarnya $acute° termasuk jenis sudut apa?",
                answer = "Sudut lancip",
                distractors = listOf("Sudut siku-siku", "Sudut tumpul", "Sudut lurus"),
                hint = "Sudut kurang dari 90° disebut sudut lancip.",
                explanation = "Karena $acute° < 90°, maka sudut ini adalah sudut lancip.",
                difficulty = 1,
                rng = rng
            ),
            mcqString(
                id = "dyn-bg1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sudut yang besarnya $obtuse° termasuk jenis sudut apa?",
                answer = "Sudut tumpul",
                distractors = listOf("Sudut lancip", "Sudut siku-siku", "Sudut penuh"),
                hint = "Sudut antara 90° dan 180° disebut sudut tumpul.",
                explanation = "Karena $obtuse° lebih besar daripada 90° dan kurang dari 180°, ini adalah sudut tumpul.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-bg1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Sebuah persegi memiliki panjang sisi $side cm. Berapa keliling persegi tersebut (dalam cm)?",
                audioText = "Sebuah persegi memiliki panjang sisi $side sentimeter. Berapa kelilingnya?",
                answer = (side * 4).toString(),
                hint = "Keliling persegi = 4 × sisi.",
                explanation = "4 × $side cm = ${side * 4} cm.",
                difficulty = 2
            )
        )
        val extra = bundled.shuffled(rng).take(2)
        return generated + extra
    }

    // --- FASE C (Kelas 5–6) ---

    private fun genMatCBil01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val a = rng.nextInt(12, 35)
        val b = rng.nextInt(3, 9)
        val c = rng.nextInt(4, 10)
        val mixAns = a + b * c

        val kpkPairs = listOf(
            Triple(4, 6, 12),
            Triple(6, 8, 24),
            Triple(4, 10, 20),
            Triple(6, 9, 18),
            Triple(8, 12, 24)
        ).random(rng)

        val fpbPairs = listOf(
            Triple(12, 18, 6),
            Triple(16, 24, 8),
            Triple(15, 25, 5),
            Triple(18, 27, 9),
            Triple(20, 30, 10)
        ).random(rng)

        val d = rng.nextInt(60, 120)
        val e = rng.nextInt(4, 9)
        val f = rng.nextInt(3, 7)

        return listOf(
            PracticeItem(
                id = "dyn-cb1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Hitung operasi campuran: $a + $b × $c = ...",
                audioText = "Hitung operasi campuran, $a ditambah $b dikali $c.",
                answer = mixAns.toString(),
                hint = "Kerjakan perkalian ($b × $c) terlebih dahulu sebelum penjumlahan!",
                explanation = "$b × $c = ${b * c}, lalu $a + ${b * c} = $mixAns.",
                difficulty = 1
            ),
            mcqNumber(
                id = "dyn-cb1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapakah KPK (Kelipatan Persekutuan Terkecil) dari ${kpkPairs.first} dan ${kpkPairs.second}?",
                answer = kpkPairs.third,
                hint = "Cari kelipatan terkecil yang habis dibagi ${kpkPairs.first} dan ${kpkPairs.second}.",
                explanation = "KPK dari ${kpkPairs.first} dan ${kpkPairs.second} adalah ${kpkPairs.third}.",
                difficulty = 2,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-cb1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapakah FPB (Faktor Persekutuan Terbesar) dari ${fpbPairs.first} dan ${fpbPairs.second}?",
                answer = fpbPairs.third,
                hint = "Cari bilangan terbesar yang dapat membagi habis ${fpbPairs.first} dan ${fpbPairs.second}.",
                explanation = "FPB dari ${fpbPairs.first} dan ${fpbPairs.second} adalah ${fpbPairs.third}.",
                difficulty = 2,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-cb1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Hitung hasil dari $d - $e × $f = ...",
                answer = d - e * f,
                hint = "Kerjakan $e × $f terlebih dahulu, lalu kurangkan dari $d.",
                explanation = "$e × $f = ${e * f}, sehingga $d - ${e * f} = ${d - e * f}.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatCBil02(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val pct = listOf(10, 20, 25, 50).random(rng)
        val base = listOf(40, 80, 120, 200, 400).random(rng)
        val partAns = (base * pct) / 100

        val fracToPct = listOf(
            Triple(1, 2, "50%"),
            Triple(1, 4, "25%"),
            Triple(3, 4, "75%"),
            Triple(1, 5, "20%"),
            Triple(2, 5, "40%")
        ).random(rng)

        val price = listOf(20000, 40000, 50000, 80000).random(rng)
        val discount = (price * pct) / 100

        return listOf(
            PracticeItem(
                id = "dyn-cb2-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Berapakah $pct% dari $base?",
                audioText = "Berapakah $pct persen dari $base?",
                answer = partAns.toString(),
                hint = "Hitung ($pct / 100) × $base.",
                explanation = "$pct% dari $base adalah ($pct × $base) ÷ 100 = $partAns.",
                difficulty = 1
            ),
            mcqString(
                id = "dyn-cb2-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Bentuk persen dari pecahan ${fracToPct.first}/${fracToPct.second} adalah ...",
                answer = fracToPct.third,
                distractors = listOf("10%", "30%", "60%", "80%").filter { it != fracToPct.third }.take(3),
                hint = "Kalikan pecahan dengan 100%.",
                explanation = "(${fracToPct.first}/${fracToPct.second}) × 100% = ${fracToPct.third}.",
                difficulty = 1,
                visual = MathVisual(kind = "fraction_bar", numerator = fracToPct.first, denominator = fracToPct.second),
                rng = rng
            ),
            mcqString(
                id = "dyn-cb2-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sebuah tas seharga Rp$price mendapat diskon $pct%. Berapa besar potongan harganya?",
                answer = "Rp$discount",
                distractors = listOf("Rp${discount + 2000}", "Rp${(discount / 2).coerceAtLeast(1000)}", "Rp${price - discount}"),
                hint = "Hitung $pct% dari Rp$price.",
                explanation = "Diskon $pct% × Rp$price = Rp$discount.",
                difficulty = 2,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-cb2-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Di sebuah kelas ada $base buku paket, $pct% buku adalah buku Matematika. Berapa banyak buku Matematika?",
                answer = partAns,
                hint = "Cari $pct per seratus dikali $base.",
                explanation = "$pct% × $base = $partAns buku.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatCAlj01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val unitPrice = listOf(3000, 4000, 5000, 6000).random(rng)
        val q1 = rng.nextInt(2, 5)
        val q2 = rng.nextInt(q1 + 2, 9)

        val ratioA = rng.nextInt(2, 5)
        val ratioB = rng.nextInt(ratioA + 1, 7)
        val factor = rng.nextInt(3, 8)

        return listOf(
            PracticeItem(
                id = "dyn-ca1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Harga $q1 buku tulis adalah Rp${q1 * unitPrice}. Berapa harga $q2 buku tulis yang sama (tulis angkanya saja)?",
                audioText = "Harga $q1 buku tulis adalah ${q1 * unitPrice} rupiah. Berapa harga $q2 buku tulis yang sama?",
                answer = (q2 * unitPrice).toString(),
                hint = "Cari harga 1 buku dulu (${q1 * unitPrice} ÷ $q1 = $unitPrice), lalu kalikan $q2.",
                explanation = "Harga 1 buku = Rp$unitPrice, maka $q2 buku = $q2 × $unitPrice = Rp${q2 * unitPrice}.",
                difficulty = 1
            ),
            mcqNumber(
                id = "dyn-ca1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Perbandingan kelereng Raka dan Bima adalah $ratioA : $ratioB. Jika Raka punya ${ratioA * factor} kelereng, berapa kelereng Bima?",
                answer = ratioB * factor,
                hint = "Kalikan perbandingan dengan faktor pengali yang sama ($factor).",
                explanation = "${ratioA * factor} ÷ $ratioA = $factor, jadi kelereng Bima = $ratioB × $factor = ${ratioB * factor}.",
                difficulty = 2,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-ca1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Untuk membuat 1 teko sirup perlu $ratioA sendok gula. Berapa sendok gula untuk membuat $factor teko sirup?",
                audioText = "Untuk membuat 1 teko sirup perlu $ratioA sendok gula. Berapa sendok gula untuk $factor teko?",
                answer = (ratioA * factor).toString(),
                hint = "Kalikan $ratioA sendok dengan $factor teko.",
                explanation = "$ratioA × $factor = ${ratioA * factor} sendok gula.",
                difficulty = 1
            ),
            mcqNumber(
                id = "dyn-ca1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Jumlah siswa kelas 6 mengikuti rasio $ratioA : $ratioB. Jika setiap 1 bagian bernilai $factor siswa, berapa jumlah total siswa?",
                answer = (ratioA + ratioB) * factor,
                hint = "Jumlahkan dulu bagian rasio ($ratioA + $ratioB), lalu kalikan $factor.",
                explanation = "($ratioA + $ratioB) × $factor = ${ratioA + ratioB} × $factor = ${(ratioA + ratioB) * factor} siswa.",
                difficulty = 3,
                rng = rng
            )
        )
    }

    private fun genMatCUkur01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val p = rng.nextInt(8, 18)
        val l = rng.nextInt(4, p - 1)
        val base = listOf(6, 8, 10, 12, 14).random(rng)
        val height = rng.nextInt(5, 13)
        val angA = rng.nextInt(40, 75)
        val angB = rng.nextInt(35, 70)
        val angC = 180 - angA - angB

        return listOf(
            PracticeItem(
                id = "dyn-cu1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Sebuah kebun berbentuk persegi panjang berukuran panjang $p m dan lebar $l m. Berapa LUAS kebun (m²)?",
                audioText = "Kebun persegi panjang memiliki panjang $p meter dan lebar $l meter. Berapa luasnya?",
                answer = (p * l).toString(),
                hint = "Luas persegi panjang = panjang × lebar.",
                explanation = "$p × $l = ${p * l} m².",
                difficulty = 1
            ),
            mcqNumber(
                id = "dyn-cu1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapakah KELILING persegi panjang dengan panjang $p cm dan lebar $l cm?",
                answer = 2 * (p + l),
                hint = "Keliling = 2 × (panjang + lebar).",
                explanation = "2 × ($p + $l) = 2 × ${p + l} = ${2 * (p + l)} cm.",
                difficulty = 1,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-cu1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Segitiga memiliki alas $base cm dan tinggi $height cm. Berapa luas segitiga (cm²)?",
                audioText = "Segitiga memiliki alas $base sentimeter dan tinggi $height sentimeter. Berapa luasnya?",
                answer = (base * height / 2).toString(),
                hint = "Luas segitiga = (alas × tinggi) ÷ 2.",
                explanation = "($base × $height) ÷ 2 = ${base * height / 2} cm².",
                difficulty = 2
            ),
            mcqNumber(
                id = "dyn-cu1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Dua sudut dalam sebuah segitiga besarnya $angA° dan $angB°. Berapa derajat besar sudut ketiganya?",
                answer = angC,
                hint = "Jumlah ketiga sudut dalam segitiga selalu 180°.",
                explanation = "180° - ($angA° + $angB°) = 180° - ${angA + angB}° = $angC°.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatCGeo01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        val s = rng.nextInt(4, 10)
        val p = rng.nextInt(6, 13)
        val l = rng.nextInt(4, 9)
        val t = rng.nextInt(3, 8)
        val s2 = rng.nextInt(3, 8)

        return listOf(
            PracticeItem(
                id = "dyn-cg1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Sebuah kubus memiliki panjang rusuk $s cm. Berapa volume kubus tersebut (cm³)?",
                audioText = "Sebuah kubus memiliki panjang rusuk $s sentimeter. Berapa volumenya?",
                answer = (s * s * s).toString(),
                hint = "Volume kubus = rusuk × rusuk × rusuk.",
                explanation = "$s × $s × $s = ${s * s * s} cm³.",
                difficulty = 1
            ),
            PracticeItem(
                id = "dyn-cg1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Akuarium berbentuk balok berukuran panjang $p cm, lebar $l cm, dan tinggi $t cm. Berapa volumenya (cm³)?",
                audioText = "Akuarium balok berukuran panjang $p, lebar $l, dan tinggi $t sentimeter. Berapa volumenya?",
                answer = (p * l * t).toString(),
                hint = "Volume balok = panjang × lebar × tinggi.",
                explanation = "$p × $l × $t = ${p * l * t} cm³.",
                difficulty = 2
            ),
            mcqNumber(
                id = "dyn-cg1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sebuah kotak kubus bervolume ${s2 * s2 * s2} cm³. Berapa cm panjang rusuknya?",
                answer = s2,
                hint = "Cari bilangan yang jika dipangkatkan 3 hasilnya ${s2 * s2 * s2}.",
                explanation = "Karena $s2 × $s2 × $s2 = ${s2 * s2 * s2}, maka panjang rusuknya $s2 cm.",
                difficulty = 2,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-cg1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sebuah balok memiliki alas seluas ${p * l} cm² dan tinggi $t cm. Berapa volume balok itu (cm³)?",
                answer = p * l * t,
                hint = "Volume balok = luas alas × tinggi.",
                explanation = "${p * l} × $t = ${p * l * t} cm³.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genMatCData01(skillId: String, cpRef: String, salt: Int, rng: Random): List<PracticeItem> {
        // Construct a 5-number dataset with a guaranteed exact integer mean
        val targetMean = rng.nextInt(70, 91)
        val d1 = rng.nextInt(-8, -2)
        val d2 = rng.nextInt(2, 9)
        val data = listOf(targetMean + d1, targetMean - d1, targetMean + d2, targetMean - d2, targetMean).shuffled(rng)

        val modeVal = listOf(7, 8, 9).random(rng)
        val others = listOf(6, 7, 8, 9, 10).filter { it != modeVal }.shuffled(rng)
        val modeSet = listOf(modeVal, modeVal, modeVal, others[0], others[1], others[0]).shuffled(rng)

        val chartLabels = listOf("Senin", "Selasa", "Rabu", "Kamis")
        val cBase = rng.nextInt(6, 15)
        val chartCounts = listOf(cBase, cBase + 4, cBase - 2, cBase + 2)
        val chartAvg = chartCounts.sum() / chartCounts.size // guaranteed exact: (4*cBase + 4)/4 = cBase + 1

        return listOf(
            PracticeItem(
                id = "dyn-cd1-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Nilai ulangan 5 siswa adalah: ${data.joinToString(", ")}. Berapakah rata-rata (mean) nilainya?",
                audioText = "Nilai ulangan 5 siswa adalah ${data.joinToString(", ")}. Berapa rata-ratanya?",
                answer = targetMean.toString(),
                hint = "Jumlahkan semua nilai (${data.sum()}), lalu bagi dengan banyaknya data (5).",
                explanation = "${data.sum()} ÷ 5 = $targetMean.",
                difficulty = 1
            ),
            mcqNumber(
                id = "dyn-cd1-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Data nilai kuis adalah: ${modeSet.joinToString(", ")}. Berapakah MODUS data tersebut?",
                answer = modeVal,
                hint = "Modus adalah nilai yang paling sering muncul.",
                explanation = "Angka $modeVal muncul sebanyak 3 kali (paling banyak), jadi modusnya $modeVal.",
                difficulty = 1,
                rng = rng
            ),
            mcqNumber(
                id = "dyn-cd1-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Lihat diagram kunjungan perpustakaan! Berapa rata-rata pengunjung per hari?",
                answer = chartAvg,
                hint = "Jumlahkan semua batang (${chartCounts.sum()}), lalu bagi 4 hari.",
                explanation = "${chartCounts.sum()} ÷ 4 = $chartAvg pengunjung per hari.",
                difficulty = 2,
                visual = MathVisual(kind = "bar_chart", labels = chartLabels, counts = chartCounts),
                rng = rng
            ),
            mcqString(
                id = "dyn-cd1-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Sebuah dadu bersisi 6 dilempar satu kali. Manakah kejadian yang PALING MUNGKIN terjadi?",
                answer = "Muncul angka kurang dari 6 (1, 2, 3, 4, atau 5)",
                distractors = listOf("Muncul angka 6", "Muncul angka 7", "Muncul angka genap saja"),
                hint = "Bandingkan banyak kemungkinan hasil yang sesuai.",
                explanation = "Ada 5 dari 6 kemungkinan angka kurang dari 6, sehingga peluangnya paling besar.",
                difficulty = 2,
                rng = rng
            )
        )
    }

    private fun genBarChartSession(
        skillId: String,
        cpRef: String,
        salt: Int,
        maxCount: Int,
        rng: Random
    ): List<PracticeItem> {
        val themes = listOf(
            "Buah Kesukaan" to listOf("Mangga", "Jeruk", "Apel", "Pisang"),
            "Hewan Peliharaan" to listOf("Kucing", "Ikan", "Burung", "Kelinci"),
            "Ekskul Favorit" to listOf("Pramuka", "Tari", "Futsal", "Lukis")
        )
        val (themeTitle, labels) = themes.random(rng)
        val counts = generateDistinctInts(4, (maxCount / 4).coerceAtLeast(2), maxCount, rng)
        val maxIdx = counts.indices.maxByOrNull { counts[it] } ?: 0
        val minIdx = counts.indices.minByOrNull { counts[it] } ?: 0
        val visual = MathVisual(kind = "bar_chart", labels = labels, counts = counts)

        return listOf(
            mcqString(
                id = "dyn-chart-$salt-1",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Dari diagram $themeTitle, manakah yang jumlahnya PALING BANYAK?",
                answer = labels[maxIdx],
                distractors = labels.filterIndexed { i, _ -> i != maxIdx },
                hint = "Cari batang yang paling tinggi pada diagram.",
                explanation = "${labels[maxIdx]} memiliki batang tertinggi yaitu ${counts[maxIdx]}.",
                difficulty = 1,
                visual = visual,
                rng = rng
            ),
            mcqString(
                id = "dyn-chart-$salt-2",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Dari diagram $themeTitle, manakah yang jumlahnya PALING SEDIKIT?",
                answer = labels[minIdx],
                distractors = labels.filterIndexed { i, _ -> i != minIdx },
                hint = "Cari batang yang paling pendek pada diagram.",
                explanation = "${labels[minIdx]} memiliki batang terpendek yaitu ${counts[minIdx]}.",
                difficulty = 1,
                visual = visual,
                rng = rng
            ),
            PracticeItem(
                id = "dyn-chart-$salt-3",
                skillId = skillId,
                cpRef = cpRef,
                type = "input",
                prompt = "Berapa SELISIH antara ${labels[maxIdx]} dan ${labels[minIdx]}?",
                audioText = "Berapa selisih antara ${labels[maxIdx]} dan ${labels[minIdx]}?",
                answer = (counts[maxIdx] - counts[minIdx]).toString(),
                hint = "Kurangkan ${counts[maxIdx]} dengan ${counts[minIdx]}.",
                explanation = "${counts[maxIdx]} - ${counts[minIdx]} = ${counts[maxIdx] - counts[minIdx]}.",
                difficulty = 2,
                visual = visual
            ),
            mcqNumber(
                id = "dyn-chart-$salt-4",
                skillId = skillId,
                cpRef = cpRef,
                prompt = "Berapa JUMLAH SELURUH data pada diagram $themeTitle?",
                answer = counts.sum(),
                hint = "Tambahkan keempat angka: ${counts.joinToString(" + ")}.",
                explanation = "${counts.joinToString(" + ")} = ${counts.sum()}.",
                difficulty = 2,
                visual = visual,
                rng = rng
            )
        )
    }

    // --- Helpers ---

    private fun mcqNumber(
        id: String,
        skillId: String,
        cpRef: String,
        prompt: String,
        answer: Int,
        hint: String,
        explanation: String,
        difficulty: Int,
        visual: MathVisual? = null,
        rng: Random
    ): PracticeItem {
        val distractors = linkedSetOf<Int>()
        val deltas = listOf(-10, -3, -2, -1, 1, 2, 3, 4, 5, 10).shuffled(rng)
        for (d in deltas) {
            val candidate = answer + d
            if (candidate >= 0 && candidate != answer) {
                distractors.add(candidate)
            }
            if (distractors.size == 3) break
        }
        var fallback = 1
        while (distractors.size < 3) {
            val candidate = abs(answer) + fallback
            if (candidate != answer) distractors.add(candidate)
            fallback++
        }
        val options = (distractors.map { it.toString() } + answer.toString()).shuffled(rng)
        return PracticeItem(
            id = id,
            skillId = skillId,
            cpRef = cpRef,
            type = "mcq",
            prompt = prompt,
            audioText = prompt,
            options = options,
            answer = answer.toString(),
            hint = hint,
            explanation = explanation,
            difficulty = difficulty,
            visual = visual
        )
    }

    private fun mcqString(
        id: String,
        skillId: String,
        cpRef: String,
        prompt: String,
        answer: String,
        distractors: List<String>,
        hint: String,
        explanation: String,
        difficulty: Int,
        visual: MathVisual? = null,
        rng: Random
    ): PracticeItem {
        val distinct = distractors.filter { it != answer }.distinct().take(3)
        val options = (distinct + answer).shuffled(rng)
        return PracticeItem(
            id = id,
            skillId = skillId,
            cpRef = cpRef,
            type = "mcq",
            prompt = prompt,
            audioText = prompt,
            options = options,
            answer = answer,
            hint = hint,
            explanation = explanation,
            difficulty = difficulty,
            visual = visual
        )
    }

    private fun generateDistinctInts(count: Int, min: Int, max: Int, rng: Random): List<Int> {
        val set = linkedSetOf<Int>()
        var attempts = 0
        while (set.size < count && attempts < 100) {
            set.add(rng.nextInt(min, max + 1))
            attempts++
        }
        return set.toList()
    }
}
