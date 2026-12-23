package com.example.data

import com.example.data.local.TopicProgressEntity
import com.example.data.model.CurriculumTopic
import com.example.data.model.FaseCurriculum

enum class AdventureStopStatus {
    COMPLETED,
    CURRENT,
    LOCKED
}

data class AdventureStop(
    val stepNumber: Int,
    val chapterIndex: Int,
    val landmarkName: String,
    val storyPrompt: String,
    /** The story as speech parts: small pieces (landmark, friend, topic title) so clips can be reused. */
    val storyParts: List<String>,
    val rewardHint: String,
    val subject: SubjectKey,
    val topic: CurriculumTopic,
    val elementId: String,
    val elementName: String,
    val status: AdventureStopStatus,
    val starsEarned: Int
)

data class AdventureChapter(
    val index: Int,
    val title: String,
    val subtitle: String,
    val colorKey: String,
    val treasureName: String,
    val stops: List<AdventureStop>
) {
    val completedCount: Int
        get() = stops.count { it.status == AdventureStopStatus.COMPLETED }
    val isChapterComplete: Boolean
        get() = stops.isNotEmpty() && completedCount == stops.size
}

/**
 * 100% offline Story Adventure Timeline builder ("Rihlah Ilmu Nusantara").
 * Adheres strictly to the teachings and adab of the Salafush Shalih:
 * - Authentic names of the Sahabat & righteous Muslim names (Zaid, Umar, Bilal, Salman, Aisyah, Fatimah, Hafshah, Maryam).
 * - Themes centered on Thalabul Ilmi (seeking beneficial knowledge), Bismillah, Birrul Walidain,
 *   honesty (shidq), trustworthiness (amanah), and reflecting on Allah's creation (tadabbur alam).
 * - Free from music/instruments, magic/fantasy, or non-Islamic religious monuments.
 */
object AdventureEngine {

    private data class ChapterTemplate(
        val title: String,
        val subtitle: String,
        val colorKey: String,
        val treasureName: String
    )

    private val chapterTemplates = listOf(
        ChapterTemplate(
            title = "Bab 1 • Serambi Ilmu & Kebun Buah",
            subtitle = "Ucapkan Bismillah! Mulai perjalanan menuntut ilmu dengan semangat dan adab mulia.",
            colorKey = "mint",
            treasureName = "Lencana Pencari Ilmu"
        ),
        ChapterTemplate(
            title = "Bab 2 • Perpustakaan & Kampung Amanah",
            subtitle = "Belajar jujur, berbakti kepada orang tua, dan tekun membaca bersama sahabat.",
            colorKey = "sky",
            treasureName = "Lencana Sahabat Buku"
        ),
        ChapterTemplate(
            title = "Bab 3 • Lembah Tadabbur & Alam Nusantara",
            subtitle = "Mengamati indahnya ciptaan Allah di gunung, sungai, dan kebun hijau.",
            colorKey = "peach",
            treasureName = "Lencana Tadabbur Alam"
        ),
        ChapterTemplate(
            title = "Bab 4 • Gerbang Generasi Shalih",
            subtitle = "Tantangan puncak untuk menjadi penuntut ilmu yang bermanfaat dan berakhlak mulia!",
            colorKey = "lilac",
            treasureName = "Lencana Penuntut Ilmu Hebat"
        )
    )

    private val landmarks = listOf(
        "Beranda Rumah",
        "Kebun Mangga",
        "Serambi Masjid",
        "Perpustakaan Kecil",
        "Jembatan Sungai",
        "Pasar Jujur",
        "Taman Bunga",
        "Sawah Hijau",
        "Bukit Pagi",
        "Sumber Mata Air",
        "Kebun Sayur",
        "Ruang Belajar",
        "Pantai Teduh",
        "Hutan Jati",
        "Taman Kurma",
        "Taman Syukur"
    )

    private val companions = listOf(
        "Zaid", "Aisyah", "Umar", "Fatimah", "Bilal", "Hafshah", "Salman", "Maryam"
    )

    private data class RawQuest(
        val subject: SubjectKey,
        val topic: CurriculumTopic,
        val elementId: String,
        val elementName: String
    )

    fun buildAdventureChapters(
        selectedKelas: Int,
        showAllFase: Boolean,
        allCurricula: Map<SubjectKey, FaseCurriculum>,
        progressByTopic: Map<String, TopicProgressEntity>
    ): List<AdventureChapter> {
        val subjectQueues = mutableListOf<ArrayDeque<RawQuest>>()
        val orderedSubjects = listOf(
            SubjectKey.MATEMATIKA,
            SubjectKey.BINDONESIA,
            SubjectKey.IPAS,
            SubjectKey.PANCASILA,
            SubjectKey.BINGGRIS,
            SubjectKey.SENI,
            SubjectKey.PAI,
            SubjectKey.BARAB,
            SubjectKey.BJEPANG
        )

        for (subj in orderedSubjects) {
            if (subj == SubjectKey.BAINA_YADAIK) continue
            val cur = allCurricula[subj] ?: continue
            val allInSubj = cur.elements.flatMap { el ->
                el.topics.map { t -> RawQuest(subj, t, el.id, el.name) }
            }
            val filtered = if (showAllFase) {
                allInSubj
            } else {
                val exact = allInSubj.filter { it.topic.kelas == selectedKelas }
                exact.ifEmpty { allInSubj.take(1) }
            }.sortedWith(compareBy({ it.topic.kelas }, { it.topic.order }))

            if (filtered.isNotEmpty()) {
                subjectQueues.add(ArrayDeque(filtered))
            }
        }

        val interleaved = mutableListOf<RawQuest>()
        while (subjectQueues.any { it.isNotEmpty() }) {
            for (q in subjectQueues) {
                if (q.isNotEmpty()) {
                    interleaved.add(q.removeFirst())
                }
            }
        }

        if (interleaved.isEmpty()) return emptyList()

        var foundCurrent = false
        val chapterCount = when {
            interleaved.size <= 4 -> 1
            interleaved.size <= 8 -> 2
            interleaved.size <= 13 -> 3
            else -> 4
        }
        val chunkSize = ((interleaved.size + chapterCount - 1) / chapterCount).coerceAtLeast(1)

        val stops = interleaved.mapIndexed { idx, raw ->
            val stars = progressByTopic[raw.topic.id]?.starsEarned ?: 0
            val status = when {
                stars >= 1 -> AdventureStopStatus.COMPLETED
                !foundCurrent -> {
                    foundCurrent = true
                    AdventureStopStatus.CURRENT
                }
                else -> AdventureStopStatus.LOCKED
            }
            val chapIdx = (idx / chunkSize).coerceAtMost(chapterTemplates.lastIndex)
            val landmark = landmarks[idx % landmarks.size]
            val friend = companions[idx % companions.size]
            AdventureStop(
                stepNumber = idx + 1,
                chapterIndex = chapIdx,
                landmarkName = landmark,
                storyPrompt = buildStoryPrompt(landmark, friend, raw.subject, raw.topic),
                storyParts = storyParts(landmark, friend, raw.subject, raw.topic.title),
                rewardHint = "Bintang & Stiker Ilmu",
                subject = raw.subject,
                topic = raw.topic,
                elementId = raw.elementId,
                elementName = raw.elementName,
                status = status,
                starsEarned = stars
            )
        }

        return stops.groupBy { it.chapterIndex }
            .toSortedMap()
            .map { (chapIdx, chapStops) ->
                val tmpl = chapterTemplates[chapIdx.coerceIn(0, chapterTemplates.lastIndex)]
                AdventureChapter(
                    index = chapIdx,
                    title = tmpl.title,
                    subtitle = tmpl.subtitle,
                    colorKey = tmpl.colorKey,
                    treasureName = tmpl.treasureName,
                    stops = chapStops
                )
            }
    }

    val landmarkNames: List<String> get() = landmarks
    val companionNames: List<String> get() = companions

    /** Same words as [buildStoryPrompt], cut into small reusable pieces for the voice clips. */
    fun storyParts(landmark: String, friend: String, subject: SubjectKey, title: String): List<String> {
        val spokenTitle = if (subject == SubjectKey.BINGGRIS) title else title.replace(Regex("\\s*&\\s*"), " dan ")
        return when (subject) {
            SubjectKey.MATEMATIKA -> listOf(
                "Bismillah!", "Di $landmark,", "$friend membantu orang tua berhitung dengan teliti.",
                "Ayo tuntaskan misi", spokenTitle
            )
            SubjectKey.BINDONESIA -> listOf(
                "Di $landmark,", "$friend membuka buku catatan ilmu.", "Ayo baca dan pahami misi", spokenTitle
            )
            SubjectKey.IPAS -> listOf(
                "Masyaallah, indahnya ciptaan Allah di $landmark!", "Yuk, pelajari", spokenTitle, "bersama $friend."
            )
            SubjectKey.PANCASILA -> listOf(
                "Di $landmark,", "$friend belajar adab, kejujuran, dan saling menolong.",
                "Yuk, ikuti cerita", spokenTitle
            )
            SubjectKey.SENI -> listOf(
                "Di $landmark,", "$friend menggambar keindahan alam dan pola geometris.",
                "Yuk, berkarya di misi", spokenTitle
            )
            SubjectKey.BINGGRIS -> listOf(
                "Di $landmark,", "$friend berlatih bahasa Inggris untuk bekal menuntut ilmu.",
                "Ayo mulai misi", spokenTitle
            )
            SubjectKey.PAI -> listOf(
                "Alhamdulillah!", "Di $landmark, mari kita perkuat iman, adab, dan ibadah lewat misi", spokenTitle
            )
            SubjectKey.BARAB -> listOf(
                "Di $landmark,", "$friend belajar huruf dan kata bahasa Arab.", "Ayo mulai misi", spokenTitle
            )
            SubjectKey.BAINA_YADAIK -> listOf(
                "Di $landmark,", "$friend berlatih percakapan bahasa Arab.", "Ayo mulai misi", spokenTitle
            )
            SubjectKey.BJEPANG -> listOf(
                "Di $landmark,", "$friend belajar sapaan dan kosakata bahasa Jepang dasar.", "Ayo mulai misi", spokenTitle
            )
        }
    }

    private fun buildStoryPrompt(
        landmark: String,
        friend: String,
        subject: SubjectKey,
        topic: CurriculumTopic
    ): String = when (subject) {
        SubjectKey.MATEMATIKA ->
            "Bismillah! Di $landmark, $friend membantu orang tua berhitung dengan teliti. Ayo tuntaskan misi \"${topic.title}\"!"
        SubjectKey.BINDONESIA ->
            "Di $landmark, $friend membuka buku catatan ilmu. Ayo baca dan pahami misi \"${topic.title}\"!"
        SubjectKey.IPAS ->
            "Masyaallah, indahnya ciptaan Allah di $landmark! Yuk, pelajari \"${topic.title}\" bersama $friend."
        SubjectKey.PANCASILA ->
            "Di $landmark, $friend belajar adab, kejujuran, dan saling menolong. Yuk, ikuti cerita \"${topic.title}\"!"
        SubjectKey.SENI ->
            "Di $landmark, $friend menggambar keindahan alam dan pola geometris. Yuk, berkarya di misi \"${topic.title}\"!"
        SubjectKey.BINGGRIS ->
            "Di $landmark, $friend berlatih bahasa Inggris untuk bekal menuntut ilmu. Ayo mulai misi \"${topic.title}\"!"
        SubjectKey.PAI ->
            "Alhamdulillah! Di $landmark, mari kita perkuat iman, adab, dan ibadah lewat misi \"${topic.title}\"."
        SubjectKey.BARAB ->
            "Di $landmark, $friend belajar huruf dan kata bahasa Arab. Ayo mulai misi \"${topic.title}\"!"
        SubjectKey.BAINA_YADAIK ->
            "Di $landmark, $friend berlatih percakapan bahasa Arab. Ayo mulai misi \"${topic.title}\"!"
        SubjectKey.BJEPANG ->
            "Di $landmark, $friend belajar sapaan dan kosakata bahasa Jepang dasar. Ayo mulai misi \"${topic.title}\"!"
    }
}
