package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.data.cloud.CloudChildProfileDoc
import com.example.data.cloud.CloudKeys
import com.example.data.cloud.CloudSkillMasteryDoc
import com.example.data.cloud.CloudTopicProgressDoc
import com.example.data.local.ChildProfileEntity
import com.example.data.local.DailyMissionLogEntity
import com.example.data.local.HahoDao
import com.example.data.local.LearnerProfileEntity
import com.example.data.local.MistakeItemEntity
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

enum class SchoolType(
    val id: String,
    val label: String,
    val subtitle: String
) {
    UMUM("umum", "SD Umum", "Kurikulum Merdeka standar"),
    SWASTA_ISLAM("swasta_islam", "SD Swasta / Islam", "Tambah Sains Dini & Bahasa Arab");

    companion object {
        fun fromId(id: String?): SchoolType =
            entries.firstOrNull { it.id == id } ?: UMUM
    }
}

enum class SubjectKey(
    val id: String,
    val label: String,
    val supportedFases: Set<String> = setOf("A", "B", "C"),
    val requiresParentApproval: Boolean = false,
    /** Shown only when the parent switches it on for that child (child_profiles.arabicEnabled). */
    val requiresChildOptIn: Boolean = false
) {
    MATEMATIKA("matematika", "Matematika"),
    BINDONESIA("bindonesia", "B. Indonesia"),
    IPAS("ipas", "IPAS", supportedFases = setOf("B", "C")),
    PANCASILA("pancasila", "Pancasila"),
    SENI("seni", "Seni Rupa"),
    BINGGRIS("binggris", "B. Inggris"),
    PAI("pai", "PAI", requiresParentApproval = true),
    BARAB("barab", "Bahasa Arab", requiresChildOptIn = true),
    BAINA_YADAIK("baina_yadaik", "Baina Yadaik", requiresChildOptIn = true),
    BJEPANG("bjepang", "B. Jepang", requiresChildOptIn = true);

    fun displayLabelFor(fase: String): String =
        if (this == IPAS && fase.equals("A", ignoreCase = true)) "Sains Dini" else label

    fun isAvailableIn(
        fase: String,
        paiApproved: Boolean,
        arabicEnabled: Boolean = false,
        schoolType: String = SchoolType.UMUM.id,
        bainaYadaikEnabled: Boolean = false,
        japaneseEnabled: Boolean = false
    ): Boolean {
        val normFase = fase.uppercase()
        if (this == BAINA_YADAIK) return bainaYadaikEnabled
        if (this == BJEPANG) return japaneseEnabled
        if (this == IPAS && normFase == "A") {
            return SchoolType.fromId(schoolType) == SchoolType.SWASTA_ISLAM
        }
        if (normFase !in supportedFases) return false
        if (requiresParentApproval && !paiApproved) return false
        if (requiresChildOptIn && !arabicEnabled) return false
        return true
    }

    companion object {
        fun availableFor(
            fase: String,
            paiApproved: Boolean,
            arabicEnabled: Boolean = false,
            schoolType: String = SchoolType.UMUM.id,
            bainaYadaikEnabled: Boolean = false,
            japaneseEnabled: Boolean = false
        ): List<SubjectKey> =
            entries.filter {
                it.isAvailableIn(
                    fase = fase,
                    paiApproved = paiApproved,
                    arabicEnabled = arabicEnabled,
                    schoolType = schoolType,
                    bainaYadaikEnabled = bainaYadaikEnabled,
                    japaneseEnabled = japaneseEnabled
                )
            }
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
    val childProfilesFlow: Flow<List<ChildProfileEntity>> = dao.observeChildProfiles()

    fun observeProgressForChild(childId: Long): Flow<List<TopicProgressEntity>> =
        dao.observeProgressForChild(childId)

    fun observeSkillMasteryForChild(childId: Long): Flow<List<SkillMasteryEntity>> =
        dao.observeSkillMasteryForChild(childId)

    fun observePortfolioForChild(childId: Long): Flow<List<PortfolioEntryEntity>> =
        dao.observePortfolioForChild(childId)

    fun observeMistakesForChild(childId: Long): Flow<List<MistakeItemEntity>> =
        dao.observeMistakesForChild(childId)

    fun observeDailyMissionsForChild(childId: Long): Flow<List<DailyMissionLogEntity>> =
        dao.observeDailyMissionsForChild(childId)

    suspend fun getMistakesForChildOnce(childId: Long): List<MistakeItemEntity> =
        dao.getMistakesForChildOnce(childId)

    suspend fun recordMistake(
        childId: Long,
        itemId: String,
        topicId: String,
        subject: String,
        fase: String
    ) {
        val existing = dao.getMistakeOnce(childId, itemId)
        dao.upsertMistake(
            MistakeItemEntity(
                childId = childId,
                itemId = itemId,
                topicId = topicId,
                subject = subject,
                fase = fase,
                missCount = (existing?.missCount ?: 0) + 1,
                lastMissedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearMistake(childId: Long, itemId: String) {
        dao.deleteMistake(childId, itemId)
    }

    suspend fun recordDailyMissionCompleted(
        childId: Long,
        starsEarned: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val dateKey = DailyMissionEngine.todayDateKey(nowMillis)
        dao.upsertDailyMission(
            DailyMissionLogEntity(
                childId = childId,
                dateKey = dateKey,
                completedAt = nowMillis,
                starsEarned = starsEarned.coerceAtLeast(1)
            )
        )
    }

    companion object {
        const val OVERLAY_PREFS = "haho_content_overlay"
        const val OVERLAY_APP_VERSION_KEY = "overlay_app_version_code"
        private const val SYNC_PREFS = "haho_sync_state"
        private const val PENDING_RESET_KEY = "pending_cloud_reset_child_ids"
        private const val PENDING_DELETE_KEY = "pending_cloud_delete_keys"
        private const val PAI_DEFAULT_ON_MIGRATED_KEY = "pai_default_on_v1"

        fun kelasToFase(kelas: Int): String = when (kelas) {
            1, 2 -> "A"
            3, 4 -> "B"
            else -> "C"
        }

        val STICKER_CATALOG = listOf(
            NusantaraSticker("st_pinisi", "Perahu Pinisi", "Alam Nusantara"),
            NusantaraSticker("st_istiqlal", "Masjid Istiqlal", "Masjid Nusantara"),
            NusantaraSticker("st_baiturrahman", "Masjid Baiturrahman", "Masjid Nusantara"),
            NusantaraSticker("st_klepon", "Klepon", "Makanan Halal"),
            NusantaraSticker("st_kelapa", "Pohon Kelapa", "Alam Nusantara"),
            NusantaraSticker("st_pena", "Pena Ilmu", "Penuntut Ilmu"),
            NusantaraSticker("st_monas", "Taman Kota", "Tempat"),
            NusantaraSticker("st_rendang", "Rendang", "Makanan Halal"),
            NusantaraSticker("st_terumbu", "Terumbu Karang", "Alam Nusantara"),
            NusantaraSticker("st_kurma", "Buah Kurma", "Makanan Sunnah"),
            NusantaraSticker("st_toba", "Danau Toba", "Alam Nusantara"),
            NusantaraSticker("st_sate", "Sate Ayam", "Makanan Halal"),
            NusantaraSticker("st_rajaampat", "Raja Ampat", "Alam Nusantara"),
            NusantaraSticker("st_madu", "Madu Hutan", "Makanan Sunnah"),
            NusantaraSticker("st_martabak", "Martabak", "Makanan Halal"),
            NusantaraSticker("st_bromo", "Gunung Bromo", "Alam Nusantara"),
            NusantaraSticker("st_batik", "Kain Batik", "Budaya Nusantara"),
            NusantaraSticker("st_kitab", "Buku Catatan", "Penuntut Ilmu"),
            NusantaraSticker("st_soto", "Soto Ayam", "Makanan Halal"),
            NusantaraSticker("st_gadang", "Rumah Gadang", "Tempat"),
            NusantaraSticker("st_anggrek", "Anggrek Bulan", "Alam Nusantara"),
            NusantaraSticker("st_zaitun", "Pohon Zaitun", "Alam Berkah"),
            NusantaraSticker("st_lentera", "Lentera Ilmu", "Penuntut Ilmu"),
            NusantaraSticker("st_kebunteh", "Kebun Teh", "Alam Nusantara")
        )

        private val LEGACY_STICKER_TITLES = mapOf(
            "Komodo" to "Perahu Pinisi",
            "Cendrawasih" to "Pohon Kelapa",
            "Penyu Laut" to "Terumbu Karang",
            "Jalak Bali" to "Kain Batik",
            "Gajah Sumatra" to "Anggrek Bulan"
        )

        fun normalizeStickerTitle(title: String): String =
            LEGACY_STICKER_TITLES[title] ?: title
    }

    private val overlayRoot: File
        get() = File(context.filesDir, "content_updates")

    init {
        discardOverlaysFromOlderApp()
    }

    /**
     * Overlays downloaded for an older app build must not shadow newer bundled content.
     */
    private fun discardOverlaysFromOlderApp() {
        try {
            val prefs = context.getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            val stored = prefs.getInt(OVERLAY_APP_VERSION_KEY, -1)
            if (stored != BuildConfig.VERSION_CODE) {
                if (overlayRoot.exists()) overlayRoot.deleteRecursively()
                prefs.edit().putInt(OVERLAY_APP_VERSION_KEY, BuildConfig.VERSION_CODE).apply()
            }
        } catch (_: Exception) {
            // Never block startup because of overlay housekeeping
        }
    }

    /**
     * Parses the overlay copy first; if it is unreadable or malformed the overlay file is deleted
     * and the bundled asset is used instead (now and on later launches).
     */
    private fun <T : Any> loadParsed(relativePath: String, parse: (String) -> T?): T {
        val overlayFile = File(overlayRoot, relativePath)
        if (overlayFile.isFile && overlayFile.canRead()) {
            try {
                val text = overlayFile.readText()
                if (text.isNotBlank()) {
                    parse(text)?.let { return it }
                }
            } catch (_: Exception) {
                // Fall through to the bundled asset
            }
            runCatching { overlayFile.delete() }
        }
        val json = context.assets.open("content/$relativePath").bufferedReader().use { it.readText() }
        return requireNotNull(parse(json)) { "Gagal memuat $relativePath" }
    }

    fun clearContentCaches() {
        faseCache.clear()
        itemsCache.clear()
        readingCache.clear()
        scenarioCache.clear()
        createCache.clear()
    }

    suspend fun loadCurriculum(subject: String, fase: String): FaseCurriculum {
        val isAllAgesBainaYadaik = subject.equals(SubjectKey.BAINA_YADAIK.id, ignoreCase = true)
        val cacheKey = if (isAllAgesBainaYadaik) "${SubjectKey.BAINA_YADAIK.id}_ALL" else "${subject.lowercase()}_${fase.uppercase()}"
        faseCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = if (isAllAgesBainaYadaik) {
                "baina_yadaik/fase_a.json"
            } else {
                "${subject.lowercase()}/fase_${fase.lowercase()}.json"
            }
            val parsed = loadParsed(relative) { faseAdapter.fromJson(it) }
            faseCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadMatematikaFase(fase: String): FaseCurriculum =
        loadCurriculum(SubjectKey.MATEMATIKA.id, fase)

    suspend fun loadAllCurriculaForFase(
        fase: String,
        includePai: Boolean = true,
        includeArabic: Boolean = false,
        schoolType: String = SchoolType.UMUM.id,
        includeBainaYadaik: Boolean = false,
        includeJapanese: Boolean = false
    ): Map<SubjectKey, FaseCurriculum> {
        val result = linkedMapOf<SubjectKey, FaseCurriculum>()
        for (subject in SubjectKey.entries) {
            if (!subject.isAvailableIn(fase, includePai, includeArabic, schoolType, includeBainaYadaik, includeJapanese)) continue
            val isOptional = subject.requiresChildOptIn || (subject == SubjectKey.IPAS && fase.equals("A", ignoreCase = true))
            // Optional subjects: a missing or broken content folder must not break the others.
            if (isOptional) {
                val loaded = try {
                    loadCurriculum(subject.id, fase)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (loaded != null) result[subject] = loaded
            } else {
                result[subject] = loadCurriculum(subject.id, fase)
            }
        }
        return result
    }

    suspend fun setPaiParentApproved(approved: Boolean) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(current.copy(paiParentApproved = approved))
        markPaiDefaultMigrationDone()
    }

    private fun isPaiDefaultMigrationDone(): Boolean = runCatching {
        context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .getBoolean(PAI_DEFAULT_ON_MIGRATED_KEY, false)
    }.getOrDefault(false)

    private fun markPaiDefaultMigrationDone() {
        runCatching {
            context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PAI_DEFAULT_ON_MIGRATED_KEY, true)
                .apply()
        }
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
            val parsed = loadParsed(relative) { itemsAdapter.fromJson(it)?.takeIf { l -> l.isNotEmpty() } }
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
            val parsed = loadParsed(relative) { readingAdapter.fromJson(it) }
            readingCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadScenarioLesson(subject: String, itemsFile: String): ScenarioLesson {
        val cacheKey = "$subject/$itemsFile"
        scenarioCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/$itemsFile"
            val parsed = loadParsed(relative) { scenarioAdapter.fromJson(it) }
            scenarioCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun loadCreateLesson(subject: String, itemsFile: String): CreateLesson {
        val cacheKey = "$subject/$itemsFile"
        createCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            val relative = "${subject.lowercase()}/$itemsFile"
            val parsed = loadParsed(relative) { createAdapter.fromJson(it) }
            createCache[cacheKey] = parsed
            parsed
        }
    }

    suspend fun ensureDefaultChildProfile(): ChildProfileEntity {
        val existingChildren = dao.getChildProfilesOnce()
        var household = dao.getProfileOnce() ?: LearnerProfileEntity()
        if (!isPaiDefaultMigrationDone()) {
            if (!household.paiParentApproved) {
                household = household.copy(paiParentApproved = true)
                dao.upsertProfile(household)
            }
            markPaiDefaultMigrationDone()
        }
        if (existingChildren.isEmpty()) {
            val seed = ChildProfileEntity(
                id = 1L,
                name = "Anak 1",
                selectedKelas = household.selectedKelas,
                avatarColor = "mint",
                totalStars = household.totalStars,
                totalStickers = household.totalStickers
            )
            dao.upsertChildProfile(seed)
            dao.upsertProfile(household.copy(activeChildId = 1L))
            return seed
        }
        val active = existingChildren.firstOrNull { it.id == household.activeChildId }
            ?: existingChildren.first()
        if (active.id != household.activeChildId) {
            dao.upsertProfile(household.copy(activeChildId = active.id, selectedKelas = active.selectedKelas))
        }
        return active
    }

    suspend fun createChildProfile(
        name: String,
        kelas: Int,
        avatarColor: String = "sky",
        schoolType: String = SchoolType.UMUM.id
    ): Long {
        val cleanName = name.trim().ifBlank { "Anak Baru" }.take(24)
        val safeKelas = kelas.coerceIn(1, 6)
        val resolvedType = SchoolType.fromId(schoolType)
        val takenKeys = dao.getChildProfilesOnce().map { it.cloudKey }.toSet()
        val newId = dao.upsertChildProfile(
            ChildProfileEntity(
                cloudKey = CloudKeys.generate(takenKeys),
                name = cleanName,
                selectedKelas = safeKelas,
                avatarColor = avatarColor,
                arabicEnabled = resolvedType == SchoolType.SWASTA_ISLAM,
                schoolType = resolvedType.id
            )
        )
        switchActiveChild(newId)
        return newId
    }

    suspend fun switchActiveChild(childId: Long) {
        val child = dao.getChildProfileOnce(childId) ?: return
        val household = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(
            household.copy(
                activeChildId = child.id,
                selectedKelas = child.selectedKelas,
                totalStars = child.totalStars,
                totalStickers = child.totalStickers
            )
        )
    }

    suspend fun setArabicEnabled(childId: Long, enabled: Boolean) {
        val existing = dao.getChildProfileOnce(childId) ?: return
        if (existing.arabicEnabled != enabled) dao.upsertChildProfile(existing.copy(arabicEnabled = enabled))
    }

    suspend fun setJapaneseEnabled(childId: Long, enabled: Boolean) {
        val existing = dao.getChildProfileOnce(childId) ?: return
        if (existing.japaneseEnabled != enabled) dao.upsertChildProfile(existing.copy(japaneseEnabled = enabled))
    }

    suspend fun setSchoolType(childId: Long, schoolType: SchoolType) {
        val existing = dao.getChildProfileOnce(childId) ?: return
        val nextArabic = schoolType == SchoolType.SWASTA_ISLAM
        if (existing.schoolType != schoolType.id || existing.arabicEnabled != nextArabic) {
            dao.upsertChildProfile(
                existing.copy(
                    schoolType = schoolType.id,
                    arabicEnabled = nextArabic
                )
            )
        }
    }

    suspend fun updateChildProfile(
        childId: Long,
        name: String,
        kelas: Int,
        avatarColor: String
    ) {
        val existing = dao.getChildProfileOnce(childId) ?: return
        val updated = existing.copy(
            name = name.trim().ifBlank { existing.name }.take(24),
            selectedKelas = kelas.coerceIn(1, 6),
            avatarColor = avatarColor
        )
        dao.upsertChildProfile(updated)
        val household = dao.getProfileOnce()
        if (household != null && household.activeChildId == childId) {
            dao.upsertProfile(household.copy(selectedKelas = updated.selectedKelas))
        }
    }

    suspend fun deleteChildProfile(childId: Long): Boolean {
        val all = dao.getChildProfilesOnce()
        if (all.size <= 1) return false
        dao.deleteChildProgress(childId)
        dao.deleteChildMastery(childId)
        dao.deleteChildPortfolio(childId)
        dao.deleteChildMistakes(childId)
        dao.deleteChildDailyMissions(childId)
        dao.deleteChildProfile(childId)
        val remaining = dao.getChildProfilesOnce()
        val next = remaining.firstOrNull() ?: return true
        switchActiveChild(next.id)
        return true
    }

    /** The profile as it will look after a reset, without touching local data. */
    suspend fun previewResetChild(childId: Long): ChildProfileEntity? =
        dao.getChildProfileOnce(childId)?.copy(selectedKelas = 0, totalStars = 0, totalStickers = 0)

    // --- Reset coordination with cloud sync ---

    private val resettingChildIds: MutableSet<Long> = ConcurrentHashMap.newKeySet()
    private val syncPrefs by lazy {
        context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
    }

    /** Remote observers ignore this child's documents until [endRemoteReset]. */
    fun beginRemoteReset(childId: Long) {
        resettingChildIds.add(childId)
    }

    fun endRemoteReset(childId: Long) {
        resettingChildIds.remove(childId)
    }

    fun pendingCloudResetChildIds(): Set<Long> =
        syncPrefs.getStringSet(PENDING_RESET_KEY, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.toSet()

    @Synchronized
    fun setCloudResetPending(childId: Long, pending: Boolean) {
        val current = syncPrefs.getStringSet(PENDING_RESET_KEY, emptySet()).orEmpty().toMutableSet()
        val changed = if (pending) current.add(childId.toString()) else current.remove(childId.toString())
        if (changed) syncPrefs.edit().putStringSet(PENDING_RESET_KEY, current).apply()
    }

    /** Cloud keys (not local ids: the local row is gone) of children whose cloud delete is not done yet. */
    fun pendingCloudDeleteKeys(): Set<Long> =
        syncPrefs.getStringSet(PENDING_DELETE_KEY, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.toSet()

    @Synchronized
    fun setCloudDeletePending(cloudKey: Long, pending: Boolean) {
        val current = syncPrefs.getStringSet(PENDING_DELETE_KEY, emptySet()).orEmpty().toMutableSet()
        val changed = if (pending) current.add(cloudKey.toString()) else current.remove(cloudKey.toString())
        if (changed) syncPrefs.edit().putStringSet(PENDING_DELETE_KEY, current).apply()
    }

    private fun isChildSyncBlocked(childId: Long): Boolean =
        childId in resettingChildIds || childId in pendingCloudResetChildIds()

    suspend fun resetChildProfile(childId: Long): ChildProfileEntity? {
        val current = dao.getChildProfileOnce(childId) ?: return null
        dao.deleteChildProgress(childId)
        dao.deleteChildMastery(childId)
        dao.deleteChildPortfolio(childId)
        dao.deleteChildMistakes(childId)
        dao.deleteChildDailyMissions(childId)
        val reset = current.copy(
            selectedKelas = 0,
            totalStars = 0,
            totalStickers = 0
        )
        dao.upsertChildProfile(reset)
        val household = dao.getProfileOnce() ?: LearnerProfileEntity()
        if (household.activeChildId == childId) {
            dao.upsertProfile(
                household.copy(
                    selectedKelas = 0,
                    totalStars = 0,
                    totalStickers = 0
                )
            )
        }
        return reset
    }

    suspend fun saveSelectedKelas(childId: Long, kelas: Int) {
        val safeKelas = kelas.coerceIn(1, 6)
        val child = dao.getChildProfileOnce(childId) ?: ensureDefaultChildProfile()
        dao.upsertChildProfile(child.copy(selectedKelas = safeKelas))
        val household = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(
            household.copy(
                activeChildId = child.id,
                selectedKelas = safeKelas
            )
        )
    }

    /**
     * Records mastery progression & Leitner spaced-repetition nextReviewAt for a child's skill.
     */
    suspend fun recordSkillAttempt(
        childId: Long,
        skillId: String,
        subject: String,
        fase: String,
        isCorrect: Boolean
    ): Int {
        val existing = dao.getSkillMasteryOnce(childId, skillId)
        val total = (existing?.totalAttempts ?: 0) + 1
        val correct = (existing?.correctAttempts ?: 0) + if (isCorrect) 1 else 0
        val prevMastery = existing?.masteryPercent ?: 0
        val newMastery = if (isCorrect) {
            (prevMastery + 22).coerceAtMost(100)
        } else {
            (prevMastery - 8).coerceAtLeast(10)
        }
        val now = System.currentTimeMillis()
        val (nextBox, nextReviewAt) = SpacedRepetitionScheduler.computeNextSchedule(
            currentBox = existing?.reviewBox ?: 0,
            isCorrect = isCorrect,
            nowMillis = now
        )
        dao.upsertSkillMastery(
            SkillMasteryEntity(
                childId = childId,
                skillId = skillId,
                subject = subject,
                fase = fase,
                totalAttempts = total,
                correctAttempts = correct,
                masteryPercent = newMastery,
                lastPracticedAt = now,
                reviewBox = nextBox,
                nextReviewAt = nextReviewAt
            )
        )
        return newMastery
    }

    suspend fun awardBonusStars(childId: Long, stars: Int) {
        if (stars <= 0) return
        val child = dao.getChildProfileOnce(childId) ?: ensureDefaultChildProfile()
        val updatedStars = child.totalStars + stars
        dao.upsertChildProfile(child.copy(totalStars = updatedStars))
        val household = dao.getProfileOnce()
        if (household != null && household.activeChildId == child.id) {
            dao.upsertProfile(household.copy(totalStars = updatedStars))
        }
    }

    suspend fun recordTopicCompletion(
        childId: Long,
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

        val existing = dao.getTopicProgressOnce(childId, topicId)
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
            childId = childId,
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

        val child = dao.getChildProfileOnce(childId) ?: ensureDefaultChildProfile()
        val updatedStars = child.totalStars + starDelta
        val updatedStickers = child.totalStickers + if (newlyAwardedSticker != null) 1 else 0
        dao.upsertChildProfile(
            child.copy(
                totalStars = updatedStars,
                totalStickers = updatedStickers
            )
        )
        val household = dao.getProfileOnce() ?: LearnerProfileEntity()
        dao.upsertProfile(
            household.copy(
                activeChildId = child.id,
                totalStars = updatedStars,
                totalStickers = updatedStickers
            )
        )
        return newlyAwardedSticker
    }

    suspend fun savePortfolioArtwork(
        childId: Long,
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
                childId = childId,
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
            childId = childId,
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

    // --- Cloud Sync Local Snapshot & Non-Destructive Merge Helpers ---

    suspend fun getHouseholdOnce(): LearnerProfileEntity? = dao.getProfileOnce()

    suspend fun getAllChildProfilesOnce(): List<ChildProfileEntity> = dao.getChildProfilesOnce()

    suspend fun getChildProfileOnce(childId: Long): ChildProfileEntity? = dao.getChildProfileOnce(childId)

    suspend fun getAllTopicProgressOnce(): List<TopicProgressEntity> = dao.getAllTopicProgressOnce()

    suspend fun getTopicProgressOnce(childId: Long, topicId: String): TopicProgressEntity? =
        dao.getTopicProgressOnce(childId, topicId)

    suspend fun getAllSkillMasteryOnce(): List<SkillMasteryEntity> = dao.getAllSkillMasteryOnce()

    suspend fun getSkillMasteryOnce(childId: Long, skillId: String): SkillMasteryEntity? =
        dao.getSkillMasteryOnce(childId, skillId)

    suspend fun mergeRemoteHousehold(
        paiParentApproved: Boolean,
        activeChildKey: Long
    ) {
        val current = dao.getProfileOnce() ?: LearnerProfileEntity()
        val remoteActive = dao.getChildProfilesOnce().firstOrNull { it.cloudKey == activeChildKey }
        val targetActive = remoteActive?.id ?: current.activeChildId
        val updated = current.copy(
            paiParentApproved = current.paiParentApproved || paiParentApproved,
            activeChildId = targetActive
        )
        if (updated != current) {
            dao.upsertProfile(updated)
        }
    }

    class RemoteMergeResult(
        val keyToLocalId: Map<Long, Long>,
        val importedLegacy: Boolean,
        val deduplicatedCloudKeys: List<Long> = emptyList()
    )

    /**
     * A device with no children, or only the untouched default "Anak 1" with zero progress/stars
     * (even if the user tapped a grade on first launch before Google Sign-In completed).
     */
    private suspend fun isLocalBlank(children: List<ChildProfileEntity>): Boolean {
        if (children.isEmpty()) return true
        val only = children.singleOrNull() ?: return false
        val untouched = only.name == "Anak 1" &&
            only.totalStars == 0 && only.totalStickers == 0
        return untouched && dao.getAllTopicProgressOnce().isEmpty() &&
            dao.getAllSkillMasteryOnce().isEmpty()
    }

    /**
     * Merges one consistent cloud snapshot. Children are matched by cloudKey first, progress and
     * mastery follow the same key mapping, and then any duplicate children created across two
     * devices (same name + grade, different cloudKeys) are losslessly merged into the smallest
     * cloudKey so every device converges to one canonical child.
     */
    suspend fun mergeRemoteSnapshot(
        children: List<CloudChildProfileDoc>,
        progress: List<CloudTopicProgressDoc>,
        mastery: List<CloudSkillMasteryDoc>
    ): RemoteMergeResult {
        val removed = pendingCloudDeleteKeys()
        val result = mergeRemoteChildren(CloudKeys.withoutKeys(children, removed) { it.localId })
        mergeRemoteProgress(CloudKeys.withoutKeys(progress, removed) { it.childId }, result.keyToLocalId)
        mergeRemoteMastery(CloudKeys.withoutKeys(mastery, removed) { it.childId }, result.keyToLocalId)
        val dedupedKeys = deduplicateLocalChildren()
        return RemoteMergeResult(
            keyToLocalId = result.keyToLocalId,
            importedLegacy = result.importedLegacy,
            deduplicatedCloudKeys = dedupedKeys
        )
    }

    /**
     * Losslessly collapses duplicate local child rows (same normalized name + grade) into the
     * child with the smallest cloudKey, merging all progress, mastery, stars, stickers, and
     * portfolio entries. Marks losing cloudKeys as pending cloud delete so remote snapshots never
     * resurrect the duplicate.
     */
    suspend fun deduplicateLocalChildren(): List<Long> {
        val all = dao.getChildProfilesOnce()
        val groups = CloudKeys.planDeduplication(
            all.map { CloudKeys.ChildIdentity(it.id, it.cloudKey, it.name, it.selectedKelas) }
        )
        if (groups.isEmpty()) return emptyList()

        val deletedCloudKeys = mutableListOf<Long>()
        val allProgress = dao.getAllTopicProgressOnce().groupBy { it.childId }
        val allMastery = dao.getAllSkillMasteryOnce().groupBy { it.childId }

        for (group in groups) {
            val winnerEntity = dao.getChildProfileOnce(group.winner.localId) ?: continue
            if (isChildSyncBlocked(winnerEntity.id)) continue
            var updatedWinner = winnerEntity
            var mergedAny = false

            for (loserRef in group.losers) {
                val loserEntity = dao.getChildProfileOnce(loserRef.localId) ?: continue
                if (isChildSyncBlocked(loserEntity.id)) continue

                // 1. Merge topic progress losslessly into winner
                for (lp in allProgress[loserEntity.id].orEmpty()) {
                    val wp = dao.getTopicProgressOnce(updatedWinner.id, lp.topicId)
                    val mergedProgress = if (wp == null) {
                        lp.copy(childId = updatedWinner.id)
                    } else {
                        wp.copy(
                            bestScore = maxOf(wp.bestScore, lp.bestScore),
                            totalQuestions = maxOf(wp.totalQuestions, lp.totalQuestions),
                            starsEarned = maxOf(wp.starsEarned, lp.starsEarned),
                            completedCount = maxOf(wp.completedCount, lp.completedCount),
                            stickerTitle = wp.stickerTitle ?: lp.stickerTitle,
                            lastPlayedAt = maxOf(wp.lastPlayedAt, lp.lastPlayedAt)
                        )
                    }
                    if (mergedProgress != wp) dao.upsertTopicProgress(mergedProgress)
                }

                // 2. Merge skill mastery losslessly into winner
                for (lm in allMastery[loserEntity.id].orEmpty()) {
                    val wm = dao.getSkillMasteryOnce(updatedWinner.id, lm.skillId)
                    val mergedMastery = if (wm == null) {
                        lm.copy(childId = updatedWinner.id)
                    } else {
                        wm.copy(
                            totalAttempts = maxOf(wm.totalAttempts, lm.totalAttempts),
                            correctAttempts = maxOf(wm.correctAttempts, lm.correctAttempts),
                            masteryPercent = maxOf(wm.masteryPercent, lm.masteryPercent),
                            lastPracticedAt = maxOf(wm.lastPracticedAt, lm.lastPracticedAt),
                            reviewBox = maxOf(wm.reviewBox, lm.reviewBox),
                            nextReviewAt = maxOf(wm.nextReviewAt, lm.nextReviewAt)
                        )
                    }
                    if (mergedMastery != wm) dao.upsertSkillMastery(mergedMastery)
                }

                // 3. Reassign Seni Rupa portfolio entries to winner
                dao.reassignPortfolio(fromChildId = loserEntity.id, toChildId = updatedWinner.id)

                // 4. Merge profile metadata (keep non-zero grade, max stars/stickers, preserve opt-ins)
                val mergedSchoolType = if (
                    SchoolType.fromId(updatedWinner.schoolType) == SchoolType.SWASTA_ISLAM ||
                    SchoolType.fromId(loserEntity.schoolType) == SchoolType.SWASTA_ISLAM
                ) {
                    SchoolType.SWASTA_ISLAM.id
                } else {
                    SchoolType.UMUM.id
                }
                updatedWinner = updatedWinner.copy(
                    selectedKelas = if (updatedWinner.selectedKelas in 1..6) {
                        updatedWinner.selectedKelas
                    } else {
                        loserEntity.selectedKelas
                    },
                    totalStars = maxOf(updatedWinner.totalStars, loserEntity.totalStars),
                    totalStickers = maxOf(updatedWinner.totalStickers, loserEntity.totalStickers),
                    arabicEnabled = updatedWinner.arabicEnabled || loserEntity.arabicEnabled,
                    schoolType = mergedSchoolType,
                    japaneseEnabled = updatedWinner.japaneseEnabled || loserEntity.japaneseEnabled
                )

                // 5. Mark losing cloudKey pending delete BEFORE deleting local row
                setCloudDeletePending(loserEntity.cloudKey, true)
                dao.deleteChildProgress(loserEntity.id)
                dao.deleteChildMastery(loserEntity.id)
                dao.deleteChildProfile(loserEntity.id)
                deletedCloudKeys += loserEntity.cloudKey
                mergedAny = true
            }

            if (mergedAny && updatedWinner != winnerEntity) {
                dao.upsertChildProfile(updatedWinner)
            }
        }

        if (deletedCloudKeys.isNotEmpty()) {
            fixHouseholdActiveChild()
        }
        return deletedCloudKeys
    }

    suspend fun mergeRemoteChildren(remoteChildren: List<CloudChildProfileDoc>): RemoteMergeResult {
        val local = dao.getChildProfilesOnce()
        val plan = CloudKeys.planPull(
            remoteKeys = remoteChildren.map { it.localId },
            local = local.map { CloudKeys.ChildRef(it.id, it.cloudKey) },
            localIsBlank = isLocalBlank(local)
        )
        if (plan.mode == CloudKeys.ImportMode.NONE) return RemoteMergeResult(emptyMap(), false)
        dropPlaceholderIfReplaced(local, plan)
        val keyToLocalId = plan.existing.toMutableMap()
        for (remote in remoteChildren) {
            val remoteKey = remote.localId
            val existingId = keyToLocalId[remoteKey]
            val existing = existingId?.let { dao.getChildProfileOnce(it) }
            val newKey = plan.legacyToNewKey[remoteKey]
            if (existing == null && remoteKey !in plan.toCreate && newKey == null) continue
            if (existing != null && isChildSyncBlocked(existing.id)) continue
            val remoteKelas = remote.selectedKelas.toInt().coerceIn(0, 6)
            val remoteStars = remote.totalStars.toInt().coerceAtLeast(0)
            val remoteStickers = remote.totalStickers.toInt().coerceAtLeast(0)
            val remoteSchoolType = SchoolType.fromId(remote.schoolType).id
            val merged = if (existing == null) {
                ChildProfileEntity(
                    cloudKey = newKey ?: remoteKey,
                    name = remote.name.ifBlank { "Anak" },
                    selectedKelas = remoteKelas,
                    avatarColor = remote.avatarColor.ifBlank { "mint" },
                    totalStars = remoteStars,
                    totalStickers = remoteStickers,
                    arabicEnabled = remote.arabicEnabled,
                    schoolType = remoteSchoolType,
                    japaneseEnabled = remote.japaneseEnabled
                )
            } else {
                existing.copy(
                    name = if (existing.name == "Anak 1" && remote.name.isNotBlank()) remote.name else existing.name,
                    selectedKelas = if (existing.selectedKelas in 1..6) existing.selectedKelas else remoteKelas,
                    avatarColor = remote.avatarColor.ifBlank { existing.avatarColor },
                    totalStars = maxOf(existing.totalStars, remoteStars),
                    totalStickers = maxOf(existing.totalStickers, remoteStickers),
                    arabicEnabled = remote.arabicEnabled,
                    schoolType = remoteSchoolType,
                    japaneseEnabled = remote.japaneseEnabled
                )
            }
            if (merged != existing) {
                val id = dao.upsertChildProfile(merged)
                if (existing == null) keyToLocalId[remoteKey] = id
            }
        }
        fixHouseholdActiveChild()
        return RemoteMergeResult(keyToLocalId, plan.mode == CloudKeys.ImportMode.LEGACY)
    }

    private suspend fun dropPlaceholderIfReplaced(
        local: List<ChildProfileEntity>,
        plan: CloudKeys.PullPlan
    ) {
        val placeholder = local.singleOrNull() ?: return
        if (!isLocalBlank(local) || placeholder.id in plan.existing.values) return
        dao.deleteChildProfile(placeholder.id)
    }

    private suspend fun fixHouseholdActiveChild() {
        val household = dao.getProfileOnce() ?: LearnerProfileEntity()
        val active = dao.getChildProfileOnce(household.activeChildId)
            ?: dao.getChildProfilesOnce().firstOrNull()
        if (active != null) {
            val syncedHousehold = household.copy(
                activeChildId = active.id,
                selectedKelas = if (active.selectedKelas in 1..6) active.selectedKelas else household.selectedKelas,
                totalStars = maxOf(household.totalStars, active.totalStars),
                totalStickers = maxOf(household.totalStickers, active.totalStickers)
            )
            if (syncedHousehold != household) {
                dao.upsertProfile(syncedHousehold)
            }
        }
    }

    suspend fun mergeRemoteProgress(
        remoteList: List<CloudTopicProgressDoc>,
        keyToLocalId: Map<Long, Long>
    ) {
        for (remote in remoteList) {
            val childId = keyToLocalId[remote.childId] ?: continue
            if (remote.topicId.isBlank()) continue
            if (isChildSyncBlocked(childId)) continue
            val existing = dao.getTopicProgressOnce(childId, remote.topicId)
            val remoteBest = remote.bestScore.toInt().coerceAtLeast(0)
            val remoteTotal = remote.totalQuestions.toInt().coerceAtLeast(0)
            val remoteStars = remote.starsEarned.toInt().coerceIn(0, 3)
            val remoteCompleted = remote.completedCount.toInt().coerceAtLeast(0)
            val merged = if (existing == null) {
                TopicProgressEntity(
                    childId = childId,
                    topicId = remote.topicId,
                    subject = remote.subject.ifBlank { "matematika" },
                    fase = remote.fase.ifBlank { "A" },
                    elementId = remote.elementId,
                    bestScore = remoteBest,
                    totalQuestions = remoteTotal,
                    starsEarned = remoteStars,
                    completedCount = remoteCompleted,
                    stickerTitle = remote.stickerTitle,
                    lastPlayedAt = remote.lastPlayedAt
                )
            } else {
                existing.copy(
                    bestScore = maxOf(existing.bestScore, remoteBest),
                    totalQuestions = maxOf(existing.totalQuestions, remoteTotal),
                    starsEarned = maxOf(existing.starsEarned, remoteStars),
                    completedCount = maxOf(existing.completedCount, remoteCompleted),
                    stickerTitle = existing.stickerTitle ?: remote.stickerTitle,
                    lastPlayedAt = maxOf(existing.lastPlayedAt, remote.lastPlayedAt)
                )
            }
            if (merged != existing) {
                dao.upsertTopicProgress(merged)
            }
        }
    }

    suspend fun mergeRemoteMastery(
        remoteList: List<CloudSkillMasteryDoc>,
        keyToLocalId: Map<Long, Long>
    ) {
        for (remote in remoteList) {
            val childId = keyToLocalId[remote.childId] ?: continue
            if (remote.skillId.isBlank()) continue
            if (isChildSyncBlocked(childId)) continue
            val existing = dao.getSkillMasteryOnce(childId, remote.skillId)
            val remoteAttempts = remote.totalAttempts.toInt().coerceAtLeast(0)
            val remoteCorrect = remote.correctAttempts.toInt().coerceAtLeast(0)
            val remotePercent = remote.masteryPercent.toInt().coerceIn(0, 100)
            val remoteBox = remote.reviewBox.toInt().coerceIn(0, 5)
            val merged = if (existing == null) {
                SkillMasteryEntity(
                    childId = childId,
                    skillId = remote.skillId,
                    subject = remote.subject.ifBlank { "matematika" },
                    fase = remote.fase.ifBlank { "A" },
                    totalAttempts = remoteAttempts,
                    correctAttempts = remoteCorrect,
                    masteryPercent = remotePercent,
                    lastPracticedAt = remote.lastPracticedAt,
                    reviewBox = remoteBox,
                    nextReviewAt = remote.nextReviewAt
                )
            } else if (remote.lastPracticedAt > existing.lastPracticedAt || remoteAttempts > existing.totalAttempts) {
                existing.copy(
                    totalAttempts = maxOf(existing.totalAttempts, remoteAttempts),
                    correctAttempts = maxOf(existing.correctAttempts, remoteCorrect),
                    masteryPercent = maxOf(existing.masteryPercent, remotePercent),
                    lastPracticedAt = maxOf(existing.lastPracticedAt, remote.lastPracticedAt),
                    reviewBox = maxOf(existing.reviewBox, remoteBox),
                    nextReviewAt = maxOf(existing.nextReviewAt, remote.nextReviewAt)
                )
            } else {
                existing
            }
            if (merged != existing) {
                dao.upsertSkillMastery(merged)
            }
        }
    }
}
