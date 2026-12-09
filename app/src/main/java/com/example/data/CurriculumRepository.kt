package com.example.data

import android.content.Context
import com.example.data.local.HahoDao
import com.example.data.local.LearnerProfileEntity
import com.example.data.local.PortfolioEntryEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CreateLesson
import com.example.data.model.FaseCurriculum
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.ScenarioLesson
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class NusantaraSticker(
    val id: String,
    val title: String,
    val album: String
)

enum class SubjectKey(
    val id: String,
    val label: String,
    val supportedFases: Set<String> = setOf("A", "B", "C"),
    val requiresParentApproval: Boolean = false
) {
    MATEMATIKA("matematika", "Matematika"),
    BINDONESIA("bindonesia", "B. Indonesia"),
    IPAS("ipas", "IPAS", supportedFases = setOf("B", "C")),
    PANCASILA("pancasila", "Pancasila"),
    SENI("seni", "Seni Rupa"),
    BINGGRIS("binggris", "B. Inggris"),
    PAI("pai", "PAI", requiresParentApproval = true);

    fun isAvailableIn(fase: String, paiApproved: Boolean): Boolean {
        if (fase.uppercase() !in supportedFases) return false
        if (requiresParentApproval && !paiApproved) return false
        return true
    }

    companion object {
        fun availableFor(fase: String, paiApproved: Boolean): List<SubjectKey> =
            entries.filter { it.isAvailableIn(fase, paiApproved) }
    }
}

class CurriculumRepository(
    private val context: Context,
    private val dao: HahoDao
) {
    private val moshi: Moshi = Moshi.Builder().build()
    private val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
    private val itemsAdapter = moshi.adapter<List<PracticeItem>>(
        Types.newParameterizedType(List::class.java, PracticeItem::class.java)
    )
    private val readingAdapter = moshi.adapter(ReadingLesson::class.java)
    private val scenarioAdapter = moshi.adapter(ScenarioLesson::class.java)
    private val createAdapter = moshi.adapter(CreateLesson::class.java)
    private val strokesAdapter = moshi.adapter<List<CanvasStroke>>(
        Types.newParameterizedType(List::class.java, CanvasStroke::class.java)
    )

    private val faseCache = ConcurrentHashMap<String, FaseCurriculum>()
    private val itemsCache = ConcurrentHashMap<String, List<PracticeItem>>()
    private val readingCache = ConcurrentHashMap<String, ReadingLesson>()
    private val scenarioCache = ConcurrentHashMap<String, ScenarioLesson>()
    private val createCache = ConcurrentHashMap<String, CreateLesson>()

    val profileFlow: Flow<LearnerProfileEntity?> = dao.observeProfile()
    val progressFlow: Flow<List<TopicProgressEntity>> = dao.observeAllProgress()
    val skillMasteryFlow: Flow<List<SkillMasteryEntity>> = dao.observeAllSkillMastery()
    val portfolioFlow: Flow<List<PortfolioEntryEntity>> = dao.observePortfolioEntries()

    companion object {
        fun kelasToFase(kelas: Int): String = when (kelas) {
            1, 2 -> "A"
            3, 4 -> "B"
            else -> "C"
        }

        val STICKER_CATALOG = listOf(
            NusantaraSticker("st_komodo", "Komodo", "Fauna Nusantara"),
            NusantaraSticker("st_angklung", "Angklung", "Alat Musik"),
            NusantaraSticker("st_borobudur", "Borobudur", "Tempat"),
            NusantaraSticker("st_klepon", "Klepon", "Makanan"),
            NusantaraSticker("st_cendrawasih", "Cendrawasih", "Fauna Nusantara"),
            NusantaraSticker("st_gamelan", "Gamelan", "Alat Musik"),
            NusantaraSticker("st_monas", "Monas", "Tempat"),
            NusantaraSticker("st_rendang", "Rendang", "Makanan"),
            NusantaraSticker("st_penyu", "Penyu", "Fauna Nusantara"),
            NusantaraSticker("st_sasando", "Sasando", "Alat Musik"),
            NusantaraSticker("st_toba", "Danau Toba", "Tempat"),
            NusantaraSticker("st_sate", "Sate", "Makanan"),
            NusantaraSticker("st_rajaampat", "Raja Ampat", "Tempat"),
            NusantaraSticker("st_kolintang", "Kolintang", "Alat Musik"),
            NusantaraSticker("st_martabak", "Martabak", "Makanan"),
            NusantaraSticker("st_bromo", "Gunung Bromo", "Tempat"),
            NusantaraSticker("st_jalak", "Jalak Bali", "Fauna Nusantara"),
            NusantaraSticker("st_tifa", "Tifa", "Alat Musik"),
            NusantaraSticker("st_soto", "Soto", "Makanan"),
            NusantaraSticker("st_gadang", "Rumah Gadang", "Tempat"),
            NusantaraSticker("st_gajah", "Gajah Sumatra", "Fauna Nusantara"),
            NusantaraSticker("st_orangutan", "Orangutan", "Fauna Nusantara"),
            NusantaraSticker("st_kendang", "Kendang", "Alat Musik"),
            NusantaraSticker("st_toraja", "Tana Toraja", "Tempat")
        )
    }

    private fun readContentJson(relativePath: String): String {
        val overlayFile = File(File(context.filesDir, "content_updates"), relativePath)
        if (overlayFile.isFile && overlayFile.canRead()) {
            try {
                val text = overlayFile.readText()
                if (text.isNotBlank()) return text
            } catch (_: Exception) {
                // Fall back to bundled APK asset safely
            }
        }
        return context.assets.open("content/$relativePath").bufferedReader().use { it.readText() }
    }

    fun clearContentCaches() {
        faseCache.clear()
        itemsCache.clear()
        readingCache.clear()
        scenarioCache.clear()
        createCache.clear()
    }

    suspend fun loadCurriculum(subject: String, fase: String): FaseCurriculum {
        val cacheKey = "${subject.lowercase()}_${fase.uppercase()}"
        faseCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/fase_${fase.lowercase()}.json"
            val json = readContentJson(relative)
            val parsed = requireNotNull(faseAdapter.fromJson(json)) {
                "Gagal memuat kurikulum $relative"
            }
            faseCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadMatematikaFase(fase: String): FaseCurriculum =
        loadCurriculum(SubjectKey.MATEMATIKA.id, fase)

    suspend fun loadAllCurriculaForFase(
        fase: String,
        includePai: Boolean = false
    ): Map<SubjectKey, FaseCurriculum> {
        val result = linkedMapOf<SubjectKey, FaseCurriculum>()
        for (subject in SubjectKey.entries) {
            if (fase.uppercase() !in subject.supportedFases) continue
            if (subject.requiresParentApproval && !includePai) continue
            result[subject] = loadCurriculum(subject.id, fase)
        }
        return result
    }

    suspend fun setPaiParentApproved(approved: Boolean) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(current.copy(paiParentApproved = approved))
    }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(current.copy(autoUpdateEnabled = enabled))
    }

    suspend fun setUpdateManifestUrl(url: String) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(current.copy(updateManifestUrl = url.trim()))
    }

    suspend fun recordUpdateCheck(contentVersion: Int? = null) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(
            current.copy(
                contentVersion = contentVersion ?: current.contentVersion,
                lastUpdateCheckAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveParentPin(pin: String) {
        if (!com.example.data.local.PinSecurity.isValidPinFormat(pin)) return
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(
            current.copy(parentPinHash = com.example.data.local.PinSecurity.hashPin(pin))
        )
    }

    suspend fun clearParentPin() {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(current.copy(parentPinHash = null))
    }

    suspend fun loadTopicItems(subject: String, itemsFile: String): List<PracticeItem> {
        val cacheKey = "$subject/$itemsFile"
        itemsCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/$itemsFile"
            val json = readContentJson(relative)
            val parsed = itemsAdapter.fromJson(json).orEmpty()
            itemsCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadTopicItems(itemsFile: String): List<PracticeItem> =
        loadTopicItems(SubjectKey.MATEMATIKA.id, itemsFile)

    suspend fun loadReadingLesson(subject: String, itemsFile: String): ReadingLesson {
        val cacheKey = "$subject/$itemsFile"
        readingCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/$itemsFile"
            val json = readContentJson(relative)
            val parsed = requireNotNull(readingAdapter.fromJson(json)) {
                "Gagal memuat bacaan $relative"
            }
            readingCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadScenarioLesson(subject: String, itemsFile: String): ScenarioLesson {
        val cacheKey = "$subject/$itemsFile"
        scenarioCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/$itemsFile"
            val json = readContentJson(relative)
            val parsed = requireNotNull(scenarioAdapter.fromJson(json)) {
                "Gagal memuat cerita skenario $relative"
            }
            scenarioCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadCreateLesson(subject: String, itemsFile: String): CreateLesson {
        val cacheKey = "$subject/$itemsFile"
        createCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/$itemsFile"
            val json = readContentJson(relative)
            val parsed = requireNotNull(createAdapter.fromJson(json)) {
                "Gagal memuat panduan karya $relative"
            }
            createCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun saveSelectedKelas(kelas: Int) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(current.copy(selectedKelas = kelas.coerceIn(1, 6)))
    }

    /**
     * Records mastery progression for a skill after a drill or reading answer.
     * Uses exponential-weighted moving mastery so recent mastery improvements shine quickly.
     */
    suspend fun recordSkillAttempt(
        skillId: String,
        subject: String,
        fase: String,
        isCorrect: Boolean
    ): Int {
        val existing = dao.getSkillMasteryOnce(skillId)
        val total = (existing?.totalAttempts ?: 0) + 1
        val correct = (existing?.correctAttempts ?: 0) + if (isCorrect) 1 else 0
        val prevMastery = existing?.masteryPercent ?: 0
        val newMastery = if (isCorrect) {
            (prevMastery + 22).coerceAtMost(100)
        } else {
            (prevMastery - 8).coerceAtLeast(10)
        }
        dao.upsertSkillMastery(
            SkillMasteryEntity(
                skillId = skillId,
                subject = subject,
                fase = fase,
                totalAttempts = total,
                correctAttempts = correct,
                masteryPercent = newMastery,
                lastPracticedAt = System.currentTimeMillis()
            )
        )
        return newMastery
    }

    suspend fun recordTopicCompletion(
        subject: String,
        topicId: String,
        fase: String,
        elementId: String,
        correctCount: Int,
        totalQuestions: Int,
        unscoredCompletion: Boolean = false
    ): NusantaraSticker? {
        val newStars = if (unscoredCompletion) {
            3
        } else {
            val ratio = if (totalQuestions > 0) correctCount.toFloat() / totalQuestions else 0f
            when {
                ratio >= 0.95f -> 3
                ratio >= 0.70f -> 2
                ratio >= 0.40f -> 1
                else -> 0
            }
        }

        val existing = dao.getTopicProgressOnce(topicId)
        val starDelta = (newStars - (existing?.starsEarned ?: 0)).coerceAtLeast(0)

        var newlyAwardedSticker: NusantaraSticker? = null
        val finalStickerTitle = if (existing?.stickerTitle != null) {
            existing.stickerTitle
        } else if (newStars >= 1) {
            val sticker = stickerForTopic(topicId)
            newlyAwardedSticker = sticker
            sticker.title
        } else {
            null
        }

        val updatedProgress = TopicProgressEntity(
            topicId = topicId,
            subject = subject,
            fase = fase,
            elementId = elementId,
            bestScore = maxOf(existing?.bestScore ?: 0, correctCount),
            totalQuestions = totalQuestions,
            starsEarned = maxOf(existing?.starsEarned ?: 0, newStars),
            completedCount = (existing?.completedCount ?: 0) + 1,
            stickerTitle = finalStickerTitle,
            lastPlayedAt = System.currentTimeMillis()
        )
        dao.upsertTopicProgress(updatedProgress)

        val profile = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                totalStars = profile.totalStars + starDelta,
                totalStickers = profile.totalStickers + if (newlyAwardedSticker != null) 1 else 0
            )
        )
        return newlyAwardedSticker
    }

    suspend fun savePortfolioArtwork(
        topicId: String,
        fase: String,
        elementId: String,
        title: String,
        cpRef: String,
        guideType: String,
        strokes: List<CanvasStroke>,
        reflectionTag: String,
        reflectionNote: String
    ): NusantaraSticker? {
        val strokesJson = encodeStrokes(strokes)
        dao.insertPortfolioEntry(
            PortfolioEntryEntity(
                topicId = topicId,
                fase = fase,
                title = title,
                cpRef = cpRef,
                guideType = guideType,
                strokesJson = strokesJson,
                reflectionTag = reflectionTag,
                reflectionNote = reflectionNote
            )
        )
        return recordTopicCompletion(
            subject = SubjectKey.SENI.id,
            topicId = topicId,
            fase = fase,
            elementId = elementId,
            correctCount = 1,
            totalQuestions = 1,
            unscoredCompletion = true
        )
    }

    fun encodeStrokes(strokes: List<CanvasStroke>): String =
        strokesAdapter.toJson(strokes)

    fun decodeStrokes(json: String): List<CanvasStroke> =
        try {
            strokesAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

    fun stickerForTopic(topicId: String): NusantaraSticker {
        val index = (topicId.hashCode().and(0x7fffffff)) % STICKER_CATALOG.size
        return STICKER_CATALOG[index]
    }
}
