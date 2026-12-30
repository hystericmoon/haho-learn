package com.example.ui

import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.IndonesianTtsSpeaker
import com.example.audio.SpeechUnits
import com.example.audio.TtsVoiceOption
import com.example.data.AdventureChapter
import com.example.data.AdventureEngine
import com.example.data.AdventureStop
import com.example.data.AnswerNormalizer
import com.example.data.CurriculumRepository
import com.example.data.DailyMissionEngine
import com.example.data.MiniGamePlayState
import com.example.data.PlayTicketEarn
import com.example.data.PlayTicketEngine
import com.example.data.PlayTicketState
import com.example.games.bolabekel.BolaBekelSave
import com.example.games.bolabekel.fromJsonString
import com.example.games.congklak.CongklakSave
import com.example.games.engklek.EngklekSave
import com.example.games.damdaman.DamdamanSave
import com.example.games.damdaman.fromJsonString
import com.example.games.kelereng.KelerengSave
import com.example.games.kelereng.fromJsonString
import com.example.games.layangan.LayanganSave
import com.example.games.susunbatik.SusunBatikSave
import com.example.ui.screens.bolaBekelSaveKey
import com.example.ui.screens.congklakSaveKey
import com.example.ui.screens.damdamanSaveKey
import com.example.ui.screens.engklekSaveKey
import com.example.ui.screens.kelerengSaveKey
import com.example.ui.screens.layanganSaveKey
import com.example.ui.screens.susunBatikSaveKey
import com.example.data.DynamicQuestionEngine
import com.example.data.FlashcardDeck
import com.example.data.FlashcardDeckCatalog
import com.example.data.FlashcardItem
import com.example.data.Juz30PuzzleEngine
import com.example.data.NusantaraSticker
import com.example.data.PhonicsCard
import com.example.data.PhonicsEngine
import com.example.data.PhonicsMode
import com.example.data.SavedPracticeItem
import com.example.data.SavedPracticeSession
import com.example.data.SavedPracticeSessionStore
import com.example.data.SchoolType
import com.example.data.ScrapbookCatalog
import com.example.data.ScrapbookPlacement
import com.example.data.ScrapbookPrefsStore
import com.example.data.ScreenTimeEngine
import com.example.data.ScreenTimeState
import com.example.data.StoryCatalog
import com.example.data.SpacedRepetitionScheduler
import com.example.data.SpeakingPhrase
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
import com.example.data.TracingCharacter
import com.example.data.cloud.CloudChildProfileDoc
import com.example.data.cloud.CloudSkillMasteryDoc
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.CloudTopicProgressDoc
import com.example.data.cloud.CloudSyncStatus
import com.example.data.local.ChildProfileEntity
import com.example.data.local.DailyMissionLogEntity
import com.example.data.local.PinSecurity
import com.example.data.local.LearnerProfileEntity
import com.example.data.local.MistakeItemEntity
import com.example.data.local.PortfolioEntryEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CreateLesson
import com.example.data.model.CurriculumTopic
import com.example.data.model.FaseCurriculum
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.ScenarioChoice
import com.example.data.model.ScenarioLesson
import com.example.data.model.ScenarioStep
import com.example.data.model.StudyCard
import com.example.data.update.ApkDownloadState
import com.example.data.update.AppUpdateManager
import com.example.data.update.UpdateCheckResult
import com.example.ui.components.HahoKidLook
import com.example.ui.components.PaperBuddy
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AppScreen {
    LOADING,
    GRADE_PICKER,
    HOME,
    PRACTICE,
    READING,
    SCENARIO,
    CREATE_REFLECT,
    PHONICS,
    FLASHCARDS,
    TRACING,
    SPEAKING,
    SCRAPBOOK,
    COPLAY,
    MENGAJI,
    STORY_CORNER,
    SUSUN_BATIK,
    CONGKLAK,
    ENGKLEK,
    LAYANGAN,
    DAMDAMAN,
    KELERENG,
    BOLA_BEKEL,
    KID_STUDIO,
    PARENT_PIN_GATE,
    PARENT_DASHBOARD
}

enum class ParentPinMode {
    CREATE_FIRST,
    CONFIRM_NEW,
    UNLOCK,
    FORGOT_CHALLENGE
}

data class CpElementSummary(
    val subject: SubjectKey,
    val elementId: String,
    val elementName: String,
    val cpText: String,
    val cpSource: String = "046/H/KR/2025",
    val completedTopics: Int,
    val totalTopics: Int,
    val averageMasteryPercent: Int?
)

data class UpcomingTopicItem(
    val subject: SubjectKey,
    val elementId: String,
    val elementName: String,
    val topic: CurriculumTopic
)

data class LastLearnedTopic(
    val subject: SubjectKey,
    val topic: CurriculumTopic,
    val elementId: String,
    val elementName: String,
    val progressFraction: Float,
    val resumeQuestionNumber: Int? = null,
    val resumeTotalQuestions: Int? = null
)

data class ParentUiState(
    val pinMode: ParentPinMode = ParentPinMode.CREATE_FIRST,
    val pinInput: String = "",
    val pendingNewPin: String = "",
    val pinError: String? = null,
    val pinLockRemainingSeconds: Int = 0,
    val recoveryPrompt: String = "17 × 6 = ?",
    val recoveryExpected: String = "102",
    val selectedTab: Int = 0,
    val cpElementSummaries: List<CpElementSummary> = emptyList(),
    val upcomingTopics: List<UpcomingTopicItem> = emptyList(),
    val paiReviewTopics: List<UpcomingTopicItem> = emptyList()
)

data class HomeUiState(
    val screen: AppScreen = AppScreen.LOADING,
    val activeChildId: Long = 1L,
    val activeChildName: String = "Anak 1",
    val activeChildAvatarColor: String = "mint",
    val activePaperBuddy: PaperBuddy = PaperBuddy.ORIGAMI_BOAT,
    val activeKidLook: HahoKidLook = HahoKidLook(),
    val childProfiles: List<ChildProfileEntity> = emptyList(),
    val selectedKelas: Int = 0,
    val activeFase: String = "A",
    val activeSubject: SubjectKey = SubjectKey.MATEMATIKA,
    val activeHomeRoomId: String = "today",
    val viewingSubjectDetail: Boolean = false,
    val viewingAdventureMap: Boolean = false,
    val totalStars: Int = 0,
    val totalStickers: Int = 0,
    val curriculum: FaseCurriculum? = null,
    val selectedElementId: String? = null,
    val progressByTopic: Map<String, TopicProgressEntity> = emptyMap(),
    val masteryBySkill: Map<String, SkillMasteryEntity> = emptyMap(),
    val dueReviewSkills: List<SkillMasteryEntity> = emptyList(),
    val mistakeCount: Int = 0,
    val dailyMissionCompletedToday: Boolean = false,
    val dailyStreakDays: Int = 0,
    val flashcardDecks: List<FlashcardDeck> = emptyList(),
    val scrapbookSceneId: String = "kebun",
    val scrapbookPlacements: List<ScrapbookPlacement> = emptyList(),
    val pinnedTopicIds: Set<String> = emptySet(),
    val pinnedTopics: List<UpcomingTopicItem> = emptyList(),
    val savedSessionsByTopic: Map<String, SavedPracticeSession> = emptyMap(),
    val lastLearnedTopic: LastLearnedTopic? = null,
    val portfolioEntries: List<PortfolioEntryEntity> = emptyList(),
    val subjectProgressMap: Map<SubjectKey, Pair<Int, Int>> = emptyMap(),
    val adventureChapters: List<AdventureChapter> = emptyList(),
    val parentPinHash: String? = null,
    val paiParentApproved: Boolean = true,
    val arabicEnabled: Boolean = false,
    val bainaYadaikEnabled: Boolean = false,
    val japaneseEnabled: Boolean = false,
    val mengajiEnabled: Boolean = false,
    val mengajiPassedPageIds: Set<String> = emptySet(),
    val juz30StageStars: Map<String, Int> = emptyMap(),
    val readStoryIds: Set<String> = emptySet(),
    val screenTimeState: ScreenTimeState = ScreenTimeState(),
    val selectedModuleIds: Set<String> = com.example.data.packs.ContentPackCatalog.defaultSelectedIds(),
    val susunBatik: MiniGamePlayState = MiniGamePlayState(),
    val susunBatikStartInCollection: Boolean = false,
    val congklak: MiniGamePlayState = MiniGamePlayState(),
    val congklakStartInCollection: Boolean = false,
    val engklek: MiniGamePlayState = MiniGamePlayState(),
    val engklekStartInCollection: Boolean = false,
    val layangan: MiniGamePlayState = MiniGamePlayState(),
    val layanganStartInCollection: Boolean = false,
    val damdaman: MiniGamePlayState = MiniGamePlayState(),
    val damdamanStartInCollection: Boolean = false,
    val kelereng: MiniGamePlayState = MiniGamePlayState(),
    val kelerengStartInCollection: Boolean = false,
    val bolaBekel: MiniGamePlayState = MiniGamePlayState(),
    val bolaBekelStartInCollection: Boolean = false,
    val schoolType: String = SchoolType.UMUM.id,
    val sessionSize: Int = DynamicQuestionEngine.DEFAULT_SESSION_SIZE,
    val sfxEnabled: Boolean = true,
    /** Null = not tried yet; true = no Arabic voice worked; false = Arabic was spoken. */
    val arabicVoiceMissing: Boolean = false,
    val arabicVoiceStatus: String = "",
    val autoUpdateEnabled: Boolean = true,
    val updateManifestUrl: String = "",
    val contentVersion: Int = 1,
    val lastUpdateCheckAt: Long = 0L,
    val updateStatus: UpdateCheckResult = UpdateCheckResult.Idle,
    val apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    val showAllFaseTopics: Boolean = false,
    val autoReadEnabled: Boolean = false,
    val useGeminiTts: Boolean = true,
    val geminiVoiceName: String = com.example.audio.GeminiTtsEngine.DEFAULT_VOICE,
    val isGeminiTtsLoading: Boolean = false,
    val voiceStatusMessage: String? = null,
    val speechRate: Float = 0.96f,
    val availableVoices: List<TtsVoiceOption> = emptyList(),
    val selectedVoiceId: String = "",
    val activeVoiceLabel: String = "Gemini 3.1 Flash • Kore (Ramah & Jelas)",
    val isSignedIn: Boolean = false,
    val signedInEmail: String = "",
    val signedInDisplayName: String = "",
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.Idle,
    val errorMessage: String? = null
)

data class PhonicsUiState(
    val mode: PhonicsMode = PhonicsMode.INDONESIAN_SYLLABLES,
    val cards: List<PhonicsCard> = emptyList(),
    val currentIndex: Int = 0,
    val isListening: Boolean = false,
    val recognizedText: String = "",
    val matchScore: Int = 0,
    val isMatched: Boolean = false,
    val completedCount: Int = 0,
    val isComplete: Boolean = false,
    val statusMessage: String = "Ketuk suku kata untuk mendengar, lalu ucapkan dengan lantang!"
) {
    val currentCard: PhonicsCard?
        get() = cards.getOrNull(currentIndex)
}

data class AnsweredQuestionRecord(
    val selectedMcqOption: String? = null,
    val inputText: String = "",
    val orderedSelection: List<String> = emptyList(),
    val matchPairs: Map<String, String> = emptyMap(),
    val shuffledRightOptions: List<String> = emptyList(),
    val isSubmitted: Boolean = false,
    val isCorrect: Boolean = false
)

data class PracticeUiState(
    val subject: SubjectKey = SubjectKey.MATEMATIKA,
    val topic: CurriculumTopic? = null,
    val elementId: String = "",
    val elementName: String = "",
    val fase: String = "A",
    val isSpacedReview: Boolean = false,
    val isDailyMission: Boolean = false,
    val isMistakeReview: Boolean = false,
    /** Spaced review / daily mission mixes subjects: item id to its own subject (voice language). */
    val itemSubjects: Map<String, SubjectKey> = emptyMap(),
    val studyCards: List<StudyCard> = emptyList(),
    val showLearnFirst: Boolean = false,
    val showScratchpad: Boolean = false,
    val items: List<PracticeItem> = emptyList(),
    val originalItemCount: Int = 0,
    val currentIndex: Int = 0,
    val retryQueuedIds: Set<String> = emptySet(),
    val isRetryItem: Boolean = false,
    val selectedMcqOption: String? = null,
    val inputText: String = "",
    val orderedSelection: List<String> = emptyList(),
    val matchPairs: Map<String, String> = emptyMap(),
    val activeMatchLeft: String? = null,
    val shuffledRightOptions: List<String> = emptyList(),
    val showHint: Boolean = false,
    val isSubmitted: Boolean = false,
    val isCurrentCorrect: Boolean = false,
    val firstPassCorrectCount: Int = 0,
    val latestMasteryPercent: Int = 0,
    val isSessionComplete: Boolean = false,
    val earnedTicket: Boolean = false,
    val earnedSticker: NusantaraSticker? = null,
    val earnedStars: Int = 0,
    val answeredHistory: Map<Int, AnsweredQuestionRecord> = emptyMap(),
    val liveSnapshot: AnsweredQuestionRecord? = null,
    val viewingHistoryIndex: Int? = null
) {
    val activeIndex: Int
        get() = viewingHistoryIndex ?: currentIndex

    val isViewingHistory: Boolean
        get() = viewingHistoryIndex != null

    val canGoPrevious: Boolean
        get() = answeredHistory.keys.any { it < activeIndex }

    val currentItem: PracticeItem?
        get() = items.getOrNull(activeIndex)

    val correctCount: Int
        get() = firstPassCorrectCount

    val canSubmit: Boolean
        get() {
            val item = currentItem ?: return false
            if (isSubmitted) return false
            return when (item.type) {
                "mcq" -> selectedMcqOption != null
                "input" -> inputText.trim().isNotEmpty()
                "order" -> orderedSelection.size == item.options.size
                "match" -> matchPairs.size == item.options.size
                else -> false
            }
        }
}

data class ReadingUiState(
    val subject: SubjectKey = SubjectKey.BINDONESIA,
    val topic: CurriculumTopic? = null,
    val elementId: String = "",
    val fase: String = "A",
    val lesson: ReadingLesson? = null,
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val showHint: Boolean = false,
    val isSubmitted: Boolean = false,
    val isCurrentCorrect: Boolean = false,
    val correctCount: Int = 0,
    val isSessionComplete: Boolean = false,
    val earnedStars: Int = 0,
    val earnedTicket: Boolean = false,
    val earnedSticker: NusantaraSticker? = null
) {
    val currentQuestion: PracticeItem?
        get() = lesson?.questions?.getOrNull(currentIndex)
}

data class ScenarioUiState(
    val subject: SubjectKey = SubjectKey.PANCASILA,
    val topic: CurriculumTopic? = null,
    val elementId: String = "",
    val fase: String = "A",
    val lesson: ScenarioLesson? = null,
    val currentStepIndex: Int = 0,
    val selectedChoice: ScenarioChoice? = null,
    val isComplete: Boolean = false,
    val earnedTicket: Boolean = false,
    val earnedSticker: NusantaraSticker? = null
) {
    val currentStep: ScenarioStep?
        get() = lesson?.steps?.getOrNull(currentStepIndex)
}

data class CreateReflectUiState(
    val topic: CurriculumTopic? = null,
    val elementId: String = "",
    val fase: String = "A",
    val lesson: CreateLesson? = null,
    val strokes: List<CanvasStroke> = emptyList(),
    val isReflecting: Boolean = false,
    val selectedReflectionTag: String = "",
    val reflectionNote: String = "",
    val isSaved: Boolean = false,
    val earnedTicket: Boolean = false,
    val earnedSticker: NusantaraSticker? = null
)

private const val PIN_FAILED_KEY = "pin_failed_attempts"
private const val PIN_LOCKED_UNTIL_KEY = "pin_locked_until"
private const val TOPIC_UNAVAILABLE_NOTICE = "Materi ini belum bisa dibuka. Coba materi lain dulu, ya."

@OptIn(ExperimentalCoroutinesApi::class)
class HahoViewModel(
    val repository: CurriculumRepository,
    private val cloudSyncRepository: CloudSyncRepository?,
    private val updateManager: AppUpdateManager,
    private val speaker: IndonesianTtsSpeaker,
    private val audioPrefs: SharedPreferences,
    private val currentUserId: String,
    private val currentUserEmail: String?,
    private val currentUserDisplayName: String?,
    /** Where Susun Batik keeps its saved cloths; read to know whether one is in progress. */
    private val susunBatikPrefs: SharedPreferences? = null,
    private val congklakPrefs: SharedPreferences? = null,
    private val engklekPrefs: SharedPreferences? = null,
    private val layanganPrefs: SharedPreferences? = null,
    private val damdamanPrefs: SharedPreferences? = null,
    private val kelerengPrefs: SharedPreferences? = null,
    private val bolaBekelPrefs: SharedPreferences? = null
) : ViewModel() {

    private val _homeState = MutableStateFlow(
        HomeUiState(
            autoReadEnabled = audioPrefs.getBoolean("auto_read_enabled", false),
            useGeminiTts = audioPrefs.getBoolean("use_gemini_tts", true),
            geminiVoiceName = audioPrefs.getString(
                "gemini_voice_name",
                com.example.audio.GeminiTtsEngine.DEFAULT_VOICE
            ).orEmpty().ifBlank { com.example.audio.GeminiTtsEngine.DEFAULT_VOICE },
            speechRate = audioPrefs.getFloat("speech_rate", 0.96f),
            selectedVoiceId = audioPrefs.getString("selected_voice_id", "").orEmpty(),
            sessionSize = audioPrefs.getInt(
                "practice_session_size",
                DynamicQuestionEngine.DEFAULT_SESSION_SIZE
            ).let { saved ->
                if (saved in DynamicQuestionEngine.ALLOWED_SESSION_SIZES) saved
                else DynamicQuestionEngine.DEFAULT_SESSION_SIZE
            },
            sfxEnabled = audioPrefs.getBoolean("sfx_enabled", true).also {
                com.example.audio.ClaySoundEffects.setEnabled(it)
            },
            isSignedIn = currentUserId.isNotBlank(),
            signedInEmail = currentUserEmail.orEmpty(),
            signedInDisplayName = currentUserDisplayName.orEmpty()
        )
    )
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _practiceState = MutableStateFlow(PracticeUiState())
    val practiceState: StateFlow<PracticeUiState> = _practiceState.asStateFlow()

    private val _readingState = MutableStateFlow(ReadingUiState())
    val readingState: StateFlow<ReadingUiState> = _readingState.asStateFlow()

    private val _scenarioState = MutableStateFlow(ScenarioUiState())
    val scenarioState: StateFlow<ScenarioUiState> = _scenarioState.asStateFlow()

    private val _createState = MutableStateFlow(CreateReflectUiState())
    val createState: StateFlow<CreateReflectUiState> = _createState.asStateFlow()

    private val _phonicsState = MutableStateFlow(PhonicsUiState())
    val phonicsState: StateFlow<PhonicsUiState> = _phonicsState.asStateFlow()

    private val _parentState = MutableStateFlow(ParentUiState())
    val parentState: StateFlow<ParentUiState> = _parentState.asStateFlow()

    private var loadedKey: String? = null
    private var loadedSessionsChildId: Long? = null
    private var hasRunStartupUpdateCheck = false
    private var returnToParentAfterActivity = false
    private var returnToParentAfterGradePicker = false
    private val cloudSyncJobs = mutableListOf<Job>()

    init {
        val initial = _homeState.value
        speaker.setStatusListener { isLoading, statusMessage ->
            _homeState.update {
                it.copy(
                    isGeminiTtsLoading = isLoading,
                    voiceStatusMessage = statusMessage,
                    activeVoiceLabel = speaker.getActiveVoiceLabel()
                )
            }
        }
        _homeState.update { it.copy(activeVoiceLabel = speaker.getActiveVoiceLabel()) }
        viewModelScope.launch {
            repository.ensureDefaultChildProfile()
            retryPendingCloudResets()
            retryPendingCloudDeletes()
            startCloudSyncObservers()
        }
        viewModelScope.launch {
            combine(
                repository.profileFlow,
                repository.childProfilesFlow
            ) { profile, children ->
                profile to children
            }.flatMapLatest { (profile, children) ->
                val activeChild = children.firstOrNull { it.id == (profile?.activeChildId ?: 1L) }
                    ?: children.firstOrNull()
                val childId = activeChild?.id ?: profile?.activeChildId ?: 1L
                combine(
                    repository.observeProgressForChild(childId),
                    repository.observeSkillMasteryForChild(childId),
                    repository.observePortfolioForChild(childId),
                    repository.observeMistakesForChild(childId),
                    repository.observeDailyMissionsForChild(childId)
                ) { progressList, masteryList, portfolio, mistakes, dailyLogs ->
                    HouseholdSnapshot(
                        profile = profile,
                        children = children,
                        activeChild = activeChild,
                        progressList = progressList,
                        masteryList = masteryList,
                        portfolio = portfolio,
                        mistakes = mistakes,
                        dailyLogs = dailyLogs
                    )
                }
            }.collect { snap ->
                val profile = snap.profile
                val activeChild = snap.activeChild
                val kelas = activeChild?.selectedKelas ?: profile?.selectedKelas ?: 0
                val fase = CurriculumRepository.kelasToFase(if (kelas in 1..6) kelas else 1)
                val progressMap = snap.progressList.associateBy { it.topicId }
                val masteryMap = snap.masteryList.associateBy { it.skillId }
                val dueSkills = SpacedRepetitionScheduler.getDueSkills(snap.masteryList, fase = fase)
                val faseMistakes = DailyMissionEngine.prioritizeMistakes(snap.mistakes, fase, limit = 50)
                val missionDoneToday = DailyMissionEngine.isCompletedToday(snap.dailyLogs)
                val streakDays = DailyMissionEngine.computeStreakDays(snap.dailyLogs)

                val currentScreen = _homeState.value.screen
                val inActivity = currentScreen == AppScreen.PRACTICE ||
                    currentScreen == AppScreen.READING ||
                    currentScreen == AppScreen.SCENARIO ||
                    currentScreen == AppScreen.CREATE_REFLECT ||
                    currentScreen == AppScreen.PHONICS ||
                    currentScreen == AppScreen.FLASHCARDS ||
                    currentScreen == AppScreen.TRACING ||
                    currentScreen == AppScreen.SPEAKING ||
                    currentScreen == AppScreen.SCRAPBOOK ||
                    currentScreen == AppScreen.COPLAY ||
                    currentScreen == AppScreen.MENGAJI ||
                    currentScreen == AppScreen.SUSUN_BATIK ||
                    currentScreen == AppScreen.CONGKLAK ||
                    currentScreen == AppScreen.ENGKLEK ||
                    currentScreen == AppScreen.LAYANGAN ||
                    currentScreen == AppScreen.DAMDAMAN ||
                    currentScreen == AppScreen.KELERENG ||
                    currentScreen == AppScreen.BOLA_BEKEL ||
                    currentScreen == AppScreen.KID_STUDIO ||
                    currentScreen == AppScreen.PARENT_PIN_GATE ||
                    currentScreen == AppScreen.PARENT_DASHBOARD

                val nextScreen = when {
                    inActivity -> currentScreen
                    kelas !in 1..6 -> AppScreen.GRADE_PICKER
                    currentScreen == AppScreen.GRADE_PICKER -> AppScreen.GRADE_PICKER
                    else -> AppScreen.HOME
                }

                val paiApproved = true
                val autoUpdate = profile?.autoUpdateEnabled ?: true
                val manifestUrl = profile?.updateManifestUrl.orEmpty()
                    .ifBlank { AppUpdateManager.DEFAULT_MANIFEST_URL }
                val contentVer = profile?.contentVersion ?: 1
                val lastCheck = profile?.lastUpdateCheckAt ?: 0L

                val arabicOn = activeChild?.arabicEnabled ?: false
                val bainaYadaikOn = activeChild?.let { isBainaYadaikEnabledFor(it.cloudKey) } ?: false
                val japaneseOn = activeChild?.japaneseEnabled ?: false
                val mengajiOn = activeChild?.let { isMengajiEnabledFor(it.cloudKey) } ?: false
                val mengajiPassed = activeChild?.let { mengajiPassedPagesFor(it.cloudKey) } ?: emptySet()
                val juz30Stars = activeChild?.let { juz30StageStarsFor(it.cloudKey) } ?: emptyMap()
                val readStories = activeChild?.let { StoryCatalog.readStoryIds(audioPrefs, it.cloudKey) } ?: emptySet()
                val selectedModules = activeChild?.let {
                    com.example.data.packs.ContentPackCatalog.selectedModuleIds(audioPrefs, it.cloudKey)
                } ?: com.example.data.packs.ContentPackCatalog.defaultSelectedIds()
                val currentScreenTime = ScreenTimeEngine.load(audioPrefs)
                val susunBatik = activeChild?.let { susunBatikStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val congklak = activeChild?.let { congklakStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val engklek = activeChild?.let { engklekStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val layangan = activeChild?.let { layanganStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val damdaman = activeChild?.let { damdamanStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val kelereng = activeChild?.let { kelerengStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val bolaBekel = activeChild?.let { bolaBekelStateFor(it.cloudKey) } ?: MiniGamePlayState()
                val activeBuddy = activeChild?.let { paperBuddyFor(it.cloudKey) } ?: PaperBuddy.ORIGAMI_BOAT
                val kidLook = activeChild?.let { kidLookFor(it.cloudKey) } ?: HahoKidLook()
                val scrapbookScene = activeChild?.let { scrapbookSceneFor(it.cloudKey) } ?: "kebun"
                val scrapbookItems = activeChild?.let { scrapbookPlacementsFor(it.cloudKey, scrapbookScene) } ?: emptyList()
                val pinnedIds = activeChild?.let { pinnedTopicIdsFor(it.cloudKey) } ?: emptySet()
                val schoolType = SchoolType.fromId(activeChild?.schoolType).id
                val effectiveSubject = if (_homeState.value.activeSubject.isAvailableIn(
                        fase, paiApproved, arabicOn, schoolType, bainaYadaikOn, japaneseOn
                    )
                ) {
                    _homeState.value.activeSubject
                } else {
                    SubjectKey.MATEMATIKA
                }

                val activeChildId = activeChild?.id ?: 1L
                val savedSessions = if (loadedSessionsChildId == activeChildId) {
                    _homeState.value.savedSessionsByTopic
                } else {
                    loadedSessionsChildId = activeChildId
                    SavedPracticeSessionStore.loadAllForChild(audioPrefs, activeChildId)
                }

                _homeState.update { state ->
                    state.copy(
                        screen = nextScreen,
                        activeChildId = activeChildId,
                        activeChildName = activeChild?.name ?: "Anak 1",
                        activeChildAvatarColor = activeChild?.avatarColor ?: "mint",
                        activePaperBuddy = activeBuddy,
                        activeKidLook = kidLook,
                        childProfiles = snap.children,
                        selectedKelas = kelas,
                        activeFase = fase,
                        activeSubject = effectiveSubject,
                        totalStars = activeChild?.totalStars ?: profile?.totalStars ?: 0,
                        totalStickers = activeChild?.totalStickers ?: profile?.totalStickers ?: 0,
                        progressByTopic = progressMap,
                        masteryBySkill = masteryMap,
                        dueReviewSkills = dueSkills,
                        mistakeCount = faseMistakes.size,
                        dailyMissionCompletedToday = missionDoneToday,
                        dailyStreakDays = streakDays,
                        flashcardDecks = FlashcardDeckCatalog.decksFor(
                            kelas = kelas.coerceIn(1, 6),
                            arabicEnabled = arabicOn,
                            bainaYadaikEnabled = bainaYadaikOn
                        ),
                        scrapbookSceneId = scrapbookScene,
                        scrapbookPlacements = scrapbookItems,
                        pinnedTopicIds = pinnedIds,
                        savedSessionsByTopic = savedSessions,
                        portfolioEntries = snap.portfolio,
                        parentPinHash = profile?.parentPinHash,
                        paiParentApproved = paiApproved,
                        arabicEnabled = arabicOn,
                        bainaYadaikEnabled = bainaYadaikOn,
                        japaneseEnabled = japaneseOn,
                        mengajiEnabled = mengajiOn,
                        mengajiPassedPageIds = mengajiPassed,
                        juz30StageStars = juz30Stars,
                        readStoryIds = readStories,
                        screenTimeState = currentScreenTime,
                        selectedModuleIds = selectedModules,
                        susunBatik = susunBatik,
                        congklak = congklak,
                        engklek = engklek,
                        layangan = layangan,
                        damdaman = damdaman,
                        kelereng = kelereng,
                        bolaBekel = bolaBekel,
                        schoolType = schoolType,
                        autoUpdateEnabled = autoUpdate,
                        updateManifestUrl = manifestUrl,
                        contentVersion = contentVer,
                        lastUpdateCheckAt = lastCheck
                    )
                }

                if (kelas in 1..6) {
                    refreshSubjectProgressCounts(
                        fase = fase,
                        selectedKelas = kelas,
                        showAllFase = _homeState.value.showAllFaseTopics,
                        paiApproved = paiApproved,
                        arabicEnabled = arabicOn,
                        bainaYadaikEnabled = bainaYadaikOn,
                        japaneseEnabled = japaneseOn,
                        schoolType = schoolType,
                        progressMap = progressMap
                    )
                    refreshPinnedTopics(fase, paiApproved, arabicOn, schoolType, bainaYadaikOn, japaneseOn, pinnedIds)
                    refreshLastLearnedTopic(
                        childId = activeChildId,
                        fase = fase,
                        progressMap = progressMap,
                        savedSessions = savedSessions,
                        paiApproved = paiApproved,
                        arabicEnabled = arabicOn,
                        schoolType = schoolType,
                        bainaYadaikEnabled = bainaYadaikOn,
                        japaneseEnabled = japaneseOn
                    )
                }

                if (currentScreen == AppScreen.PARENT_DASHBOARD && kelas in 1..6) {
                    refreshParentDashboardData(fase, kelas, paiApproved, progressMap, masteryMap, arabicOn, schoolType, bainaYadaikOn, japaneseOn)
                }

                val desiredKey = "${effectiveSubject.id}_$fase"
                if (kelas in 1..6 && loadedKey != desiredKey) {
                    loadCurriculum(effectiveSubject, fase)
                }

                if (!hasRunStartupUpdateCheck && autoUpdate) {
                    hasRunStartupUpdateCheck = true
                    runUpdateCheck(manifestUrl, contentVer, silent = true)
                }
            }
        }
    }

    private fun refreshSubjectProgressCounts(
        fase: String,
        selectedKelas: Int,
        showAllFase: Boolean,
        paiApproved: Boolean,
        arabicEnabled: Boolean,
        bainaYadaikEnabled: Boolean = false,
        japaneseEnabled: Boolean = false,
        schoolType: String = SchoolType.UMUM.id,
        progressMap: Map<String, TopicProgressEntity>
    ) {
        viewModelScope.launch {
            try {
                val all = repository.loadAllCurriculaForFase(
                    fase = fase,
                    includePai = paiApproved,
                    includeArabic = arabicEnabled,
                    schoolType = schoolType,
                    includeBainaYadaik = bainaYadaikEnabled,
                    includeJapanese = japaneseEnabled
                )
                val counts = linkedMapOf<SubjectKey, Pair<Int, Int>>()
                for ((subj, cur) in all) {
                    val allTopics = cur.elements.flatMap { it.topics }
                    val gradeTopics = if (showAllFase || subj == SubjectKey.BAINA_YADAIK) {
                        allTopics
                    } else {
                        allTopics.filter { it.kelas == selectedKelas }.ifEmpty { allTopics }
                    }
                    val done = gradeTopics.count { (progressMap[it.id]?.starsEarned ?: 0) >= 1 }
                    counts[subj] = done to gradeTopics.size
                }
                val chapters = AdventureEngine.buildAdventureChapters(
                    selectedKelas = selectedKelas,
                    showAllFase = showAllFase,
                    allCurricula = all,
                    progressByTopic = progressMap
                )
                _homeState.update {
                    it.copy(
                        subjectProgressMap = counts,
                        adventureChapters = chapters
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    fun toggleShowAllFaseTopics(showAll: Boolean) {
        _homeState.update { it.copy(showAllFaseTopics = showAll, selectedElementId = null) }
        val state = _homeState.value
        if (state.selectedKelas in 1..6) {
            refreshSubjectProgressCounts(
                fase = state.activeFase,
                selectedKelas = state.selectedKelas,
                showAllFase = showAll,
                paiApproved = state.paiParentApproved,
                arabicEnabled = state.arabicEnabled,
                bainaYadaikEnabled = state.bainaYadaikEnabled,
                japaneseEnabled = state.japaneseEnabled,
                schoolType = state.schoolType,
                progressMap = state.progressByTopic
            )
        }
    }

    fun setSessionSize(size: Int) {
        val safe = if (size in DynamicQuestionEngine.ALLOWED_SESSION_SIZES) {
            size
        } else {
            DynamicQuestionEngine.DEFAULT_SESSION_SIZE
        }
        audioPrefs.edit().putInt("practice_session_size", safe).apply()
        _homeState.update { it.copy(sessionSize = safe) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        audioPrefs.edit().putBoolean("sfx_enabled", enabled).apply()
        com.example.audio.ClaySoundEffects.setEnabled(enabled)
        _homeState.update { it.copy(sfxEnabled = enabled) }
        if (enabled) com.example.audio.ClaySoundEffects.tab()
    }

    fun toggleGeminiTts(enabled: Boolean) {
        audioPrefs.edit().putBoolean("use_gemini_tts", enabled).apply()
        _homeState.update {
            it.copy(
                useGeminiTts = enabled,
                voiceStatusMessage = null,
                activeVoiceLabel = speaker.getActiveVoiceLabel()
            )
        }
    }

    fun selectGeminiVoice(voiceName: String) {
        audioPrefs.edit().putString("gemini_voice_name", voiceName).apply()
        _homeState.update {
            it.copy(
                geminiVoiceName = voiceName,
                voiceStatusMessage = null,
                activeVoiceLabel = speaker.getActiveVoiceLabel()
            )
        }
    }

    fun toggleAutoRead(enabled: Boolean) {
        audioPrefs.edit().putBoolean("auto_read_enabled", enabled).apply()
        if (!enabled) speaker.stop()
        _homeState.update { it.copy(autoReadEnabled = enabled) }
    }

    fun setSpeechRate(rate: Float) {
        val safe = rate.coerceIn(0.80f, 1.15f)
        audioPrefs.edit().putFloat("speech_rate", safe).apply()
        _homeState.update { it.copy(speechRate = safe) }
    }

    fun selectIndonesianVoice(voiceId: String) {
        audioPrefs.edit().putString("selected_voice_id", voiceId).apply()
        _homeState.update {
            it.copy(
                selectedVoiceId = voiceId,
                activeVoiceLabel = speaker.getActiveVoiceLabel()
            )
        }
    }

    fun previewIndonesianVoice() {
        speaker.previewVoice()
    }

    fun refreshAvailableVoices() {
        _homeState.update { it.copy(availableVoices = emptyList(), activeVoiceLabel = speaker.getActiveVoiceLabel()) }
    }

    // --- Multi-Child Profile Management & Cloud Sync ---

    private fun startCloudSyncObservers() {
        stopCloudSyncBeforeSignOut()
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return

        fun handleStreamError(streamName: String, error: Throwable) {
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val root = firestoreError ?: error
            Log.w("HahoSync", "Cloud sync observer error ($streamName)", root)
            _homeState.update {
                it.copy(
                    cloudSyncStatus = CloudSyncStatus.Error(
                        "Sinkronisasi tertunda. Aplikasi akan mencoba lagi otomatis. Catatan belajar tetap aman di perangkat ini."
                    )
                )
            }
        }

        // A snapshot listener ends for good after an error, so re-subscribe with backoff
        // (2s, 4s, 8s ... max 60s) for as long as the ViewModel is alive.
        fun <T> observeWithRetry(
            streamName: String,
            flowFactory: () -> kotlinx.coroutines.flow.Flow<T>,
            onValue: suspend (T) -> Unit
        ) {
            cloudSyncJobs += viewModelScope.launch {
                var backoffMs = 2_000L
                while (true) {
                    try {
                        flowFactory().collect { value ->
                            backoffMs = 2_000L
                            onValue(value)
                            _homeState.update {
                                it.copy(cloudSyncStatus = CloudSyncStatus.Synced(System.currentTimeMillis()))
                            }
                        }
                        return@launch
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        handleStreamError(streamName, e)
                    }
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(60_000L)
                }
            }
        }

        observeWithRetry("household", { syncRepo.observeHousehold(currentUserId) }) { remote ->
            if (remote != null) {
                repository.mergeRemoteHousehold(
                    paiParentApproved = remote.paiParentApproved,
                    activeChildKey = remote.activeChildId
                )
            }
        }
        observeWithRetry("children", { syncRepo.observeChildren(currentUserId) }) { remoteChildren ->
            remoteSnapshot.children = remoteChildren
            mergeRemoteSnapshotIfReady()
        }
        observeWithRetry("progress", { syncRepo.observeProgress(currentUserId) }) { remoteProgress ->
            remoteSnapshot.progress = remoteProgress
            mergeRemoteSnapshotIfReady()
        }
        observeWithRetry("mastery", { syncRepo.observeMastery(currentUserId) }) { remoteMastery ->
            remoteSnapshot.mastery = remoteMastery
            mergeRemoteSnapshotIfReady()
        }
    }

    private suspend fun retryPendingCloudResets() {
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return
        for (childId in repository.pendingCloudResetChildIds()) {
            val child = repository.getChildProfileOnce(childId)
            if (child == null) {
                repository.setCloudResetPending(childId, false)
                continue
            }
            if (syncRepo.resetChildProgressCloud(currentUserId, child).isSuccess) {
                repository.setCloudResetPending(childId, false)
            }
        }
    }

    private suspend fun retryPendingCloudDeletes() {
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return
        for (cloudKey in repository.pendingCloudDeleteKeys()) {
            if (syncRepo.deleteChildProfileCloud(currentUserId, cloudKey).isSuccess) {
                repository.setCloudDeletePending(cloudKey, false)
            }
        }
    }

    private class RemoteSnapshot {
        var children: List<CloudChildProfileDoc>? = null
        var progress: List<CloudTopicProgressDoc>? = null
        var mastery: List<CloudSkillMasteryDoc>? = null
        var pushedAfterFirstMerge = false
    }

    private var remoteSnapshot = RemoteSnapshot()
    private val remoteMergeMutex = Mutex()

    /**
     * Children, progress and mastery are merged together (children first) so progress can be
     * mapped through the children's cloud keys. After the first merge, local data is pushed
     * under the per-child cloud keys (also covers legacy import and upgraded devices).
     */
    private suspend fun mergeRemoteSnapshotIfReady() {
        remoteMergeMutex.withLock {
            val snap = remoteSnapshot
            val children = snap.children ?: return
            val progress = snap.progress ?: return
            val mastery = snap.mastery ?: return
            val result = repository.mergeRemoteSnapshot(children, progress, mastery)
            if (result.deduplicatedCloudKeys.isNotEmpty()) {
                retryPendingCloudDeletes()
            }
            _homeState.update {
                it.copy(cloudSyncStatus = CloudSyncStatus.Synced(System.currentTimeMillis()))
            }
            if (!snap.pushedAfterFirstMerge || result.importedLegacy || result.deduplicatedCloudKeys.isNotEmpty()) {
                snap.pushedAfterFirstMerge = true
                syncAllToCloudNow()
            }
        }
    }

    fun stopCloudSyncBeforeSignOut() {
        remoteSnapshot = RemoteSnapshot()
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs.clear()
    }

    fun syncAllToCloudNow() {
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            _homeState.update { it.copy(cloudSyncStatus = CloudSyncStatus.Syncing) }
            val result = syncRepo.pushFullSnapshot(
                userId = currentUserId,
                displayName = currentUserDisplayName,
                household = repository.getHouseholdOnce(),
                children = repository.getAllChildProfilesOnce(),
                progressList = repository.getAllTopicProgressOnce(),
                masteryList = repository.getAllSkillMasteryOnce()
            )
            _homeState.update { state ->
                if (result.isSuccess) {
                    state.copy(cloudSyncStatus = CloudSyncStatus.Synced(System.currentTimeMillis()))
                } else {
                    state.copy(
                        cloudSyncStatus = CloudSyncStatus.Error(
                            result.exceptionOrNull()?.localizedMessage
                                ?: "Belum tersimpan ke akun Google. Catatan belajar tetap aman di perangkat ini."
                        )
                    )
                }
            }
        }
    }

    private fun pushChildAndHouseholdInBackground(childId: Long) {
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            val child = repository.getChildProfileOnce(childId) ?: return@launch
            syncRepo.pushChildProfile(currentUserId, child)
            val household = repository.getHouseholdOnce()
            val activeChild = household?.activeChildId?.let { repository.getChildProfileOnce(it) } ?: child
            syncRepo.pushHousehold(
                userId = currentUserId,
                displayName = currentUserDisplayName,
                paiParentApproved = household?.paiParentApproved ?: true,
                activeChildKey = activeChild.cloudKey
            ).onSuccess {
                _homeState.update { it.copy(cloudSyncStatus = CloudSyncStatus.Synced(System.currentTimeMillis())) }
            }
        }
    }

    private fun pushTopicProgressInBackground(childId: Long, topicId: String) {
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            val child = repository.getChildProfileOnce(childId)
            if (child != null) {
                repository.getTopicProgressOnce(childId, topicId)?.let { prog ->
                    syncRepo.pushTopicProgress(currentUserId, child.cloudKey, prog)
                }
                syncRepo.pushChildProfile(currentUserId, child)
            }
            _homeState.update { it.copy(cloudSyncStatus = CloudSyncStatus.Synced(System.currentTimeMillis())) }
        }
    }

    private fun pushSkillMasteryInBackground(childId: Long, skillId: String) {
        val syncRepo = cloudSyncRepository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            val child = repository.getChildProfileOnce(childId) ?: return@launch
            repository.getSkillMasteryOnce(childId, skillId)?.let { mastery ->
                syncRepo.pushSkillMastery(currentUserId, child.cloudKey, mastery)
            }
        }
    }

    fun switchChildProfile(childId: Long) {
        speaker.stop()
        loadedKey = null
        viewModelScope.launch {
            repository.switchActiveChild(childId)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    fun createChildProfile(
        name: String,
        kelas: Int,
        avatarColor: String,
        schoolType: String = SchoolType.UMUM.id,
        paperBuddy: PaperBuddy = PaperBuddy.ORIGAMI_BOAT
    ) {
        speaker.stop()
        loadedKey = null
        viewModelScope.launch {
            val newId = repository.createChildProfile(
                name = name,
                kelas = kelas,
                avatarColor = avatarColor,
                schoolType = schoolType
            )
            repository.getChildProfileOnce(newId)?.let { created ->
                audioPrefs.edit().putString("paper_buddy_${created.cloudKey}", paperBuddy.id).apply()
            }
            pushChildAndHouseholdInBackground(newId)
        }
    }

    fun updateChildProfile(childId: Long, name: String, kelas: Int, avatarColor: String) {
        viewModelScope.launch {
            repository.updateChildProfile(childId, name, kelas, avatarColor)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    fun setArabicEnabled(enabled: Boolean) {
        val childId = _homeState.value.activeChildId
        viewModelScope.launch {
            repository.setArabicEnabled(childId, enabled)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    fun setJapaneseEnabled(enabled: Boolean) {
        val childId = _homeState.value.activeChildId
        viewModelScope.launch {
            repository.setJapaneseEnabled(childId, enabled)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    private fun paperBuddyFor(cloudKey: Long): PaperBuddy =
        PaperBuddy.fromId(audioPrefs.getString("paper_buddy_$cloudKey", PaperBuddy.ORIGAMI_BOAT.id))

    fun setActivePaperBuddy(buddy: PaperBuddy) {
        val state = _homeState.value
        val activeChild = state.childProfiles.firstOrNull { it.id == state.activeChildId } ?: return
        audioPrefs.edit().putString("paper_buddy_${activeChild.cloudKey}", buddy.id).apply()
        _homeState.update { it.copy(activePaperBuddy = buddy) }
    }

    private fun kidLookFor(cloudKey: Long): HahoKidLook =
        HahoKidLook.decode(audioPrefs.getString("haho_look_$cloudKey", null))

    /** "Dandani Teman": every pick is saved at once, per child, on this device only. */
    fun setKidLook(look: HahoKidLook) {
        val state = _homeState.value
        val activeChild = state.childProfiles.firstOrNull { it.id == state.activeChildId } ?: return
        audioPrefs.edit().putString("haho_look_${activeChild.cloudKey}", look.encode()).apply()
        _homeState.update { it.copy(activeKidLook = look) }
    }

    fun openKidStudio() {
        speaker.stop()
        returnToParentAfterActivity = _homeState.value.screen == AppScreen.PARENT_DASHBOARD
        _homeState.update { it.copy(screen = AppScreen.KID_STUDIO) }
    }

    /** The boy becomes the learning buddy, then the studio closes. */
    fun wearKid() {
        setActivePaperBuddy(PaperBuddy.HAHO_KID)
        exitActivity()
    }

    private fun isBainaYadaikEnabledFor(cloudKey: Long): Boolean =
        audioPrefs.getBoolean("baina_yadaik_$cloudKey", false)

    fun setBainaYadaikEnabled(enabled: Boolean) {
        val state = _homeState.value
        val activeChild = state.childProfiles.firstOrNull { it.id == state.activeChildId } ?: return
        audioPrefs.edit().putBoolean("baina_yadaik_${activeChild.cloudKey}", enabled).apply()
        val nextSubject = if (!enabled && state.activeSubject == SubjectKey.BAINA_YADAIK) {
            SubjectKey.MATEMATIKA
        } else {
            state.activeSubject
        }
        _homeState.update { it.copy(bainaYadaikEnabled = enabled, activeSubject = nextSubject) }
        if (nextSubject != state.activeSubject) {
            loadCurriculum(nextSubject, state.activeFase)
        }
        if (state.selectedKelas in 1..6) {
            refreshSubjectProgressCounts(
                fase = state.activeFase,
                selectedKelas = state.selectedKelas,
                showAllFase = state.showAllFaseTopics,
                paiApproved = state.paiParentApproved,
                arabicEnabled = state.arabicEnabled,
                bainaYadaikEnabled = enabled,
                japaneseEnabled = state.japaneseEnabled,
                schoolType = state.schoolType,
                progressMap = state.progressByTopic
            )
            refreshParentDashboardData(
                fase = state.activeFase,
                selectedKelas = state.selectedKelas,
                paiApproved = state.paiParentApproved,
                progressMap = state.progressByTopic,
                masteryMap = state.masteryBySkill,
                arabicEnabled = state.arabicEnabled,
                schoolType = state.schoolType,
                bainaYadaikEnabled = enabled,
                japaneseEnabled = state.japaneseEnabled
            )
        }
    }

    private fun isMengajiEnabledFor(cloudKey: Long): Boolean =
        audioPrefs.getBoolean("mengaji_$cloudKey", false)

    private fun mengajiPassedPagesFor(cloudKey: Long): Set<String> =
        audioPrefs.getStringSet("mengaji_passed_$cloudKey", emptySet()).orEmpty().toSet()

    private fun juz30StageStarsFor(cloudKey: Long): Map<String, Int> =
        Juz30PuzzleEngine.decodeStarsMap(audioPrefs.getString("juz30_stars_$cloudKey", null))

    fun setMengajiEnabled(enabled: Boolean) {
        val state = _homeState.value
        val activeChild = state.childProfiles.firstOrNull { it.id == state.activeChildId } ?: return
        audioPrefs.edit().putBoolean("mengaji_${activeChild.cloudKey}", enabled).apply()
        _homeState.update { it.copy(mengajiEnabled = enabled) }
    }

    // --- Shared mini-game play tickets (local only, per child) ---

    /** Keeps "first time" checks and the ticket write together, so a double tap cannot earn twice. */
    private val ticketMutex = Mutex()

    private fun isSusunBatikEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("susun_batik_on_$cloudKey", true) }.getOrDefault(true)

    private fun isCongklakEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("congklak_on_$cloudKey", true) }.getOrDefault(true)

    private fun isEngklekEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("engklek_on_$cloudKey", true) }.getOrDefault(true)

    private fun isLayanganEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("layangan_on_$cloudKey", true) }.getOrDefault(true)

    private fun isDamdamanEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("damdaman_on_$cloudKey", true) }.getOrDefault(true)

    private fun isKelerengEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("kelereng_on_$cloudKey", true) }.getOrDefault(true)

    private fun isBolaBekelEnabledFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("bola_bekel_on_$cloudKey", true) }.getOrDefault(true)

    private fun isAnyMiniGameEnabledFor(cloudKey: Long): Boolean =
        isSusunBatikEnabledFor(cloudKey) ||
            isCongklakEnabledFor(cloudKey) ||
            isEngklekEnabledFor(cloudKey) ||
            isLayanganEnabledFor(cloudKey) ||
            isDamdamanEnabledFor(cloudKey) ||
            isKelerengEnabledFor(cloudKey) ||
            isBolaBekelEnabledFor(cloudKey)

    private fun miniGameDailyLimitFor(cloudKey: Long): Int = PlayTicketEngine.sanitizeLimit(
        runCatching {
            audioPrefs.getInt("susun_batik_limit_$cloudKey", PlayTicketEngine.DEFAULT_DAILY_LIMIT)
        }.getOrDefault(PlayTicketEngine.DEFAULT_DAILY_LIMIT)
    )

    private fun playTicketsFor(cloudKey: Long): PlayTicketState =
        PlayTicketEngine.decode(runCatching { audioPrefs.getString("play_tickets_$cloudKey", null) }.getOrNull())

    private fun savePlayTickets(cloudKey: Long, tickets: PlayTicketState) {
        audioPrefs.edit().putString("play_tickets_$cloudKey", PlayTicketEngine.encode(tickets)).apply()
    }

    private fun isClothInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { susunBatikPrefs?.getString(susunBatikSaveKey(cloudKey), null) }.getOrNull()
        val round = SusunBatikSave.fromJsonString(raw).activeRound ?: return false
        return round.movesPlayed > 0 && !round.isFinished
    }

    private fun isCongklakInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { congklakPrefs?.getString(congklakSaveKey(cloudKey), null) }.getOrNull()
        val game = CongklakSave.fromJsonString(raw).activeGame ?: return false
        return game.movesPlayed > 0 && !game.isFinished
    }

    private fun isEngklekInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { engklekPrefs?.getString(engklekSaveKey(cloudKey), null) }.getOrNull()
        val game = EngklekSave.fromJsonString(raw).activeGame ?: return false
        return game.firstTossLanded && !game.isFinished
    }

    private fun isLayanganInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { layanganPrefs?.getString(layanganSaveKey(cloudKey), null) }.getOrNull()
        val game = LayanganSave.fromJsonString(raw).activeGame ?: return false
        return game.hasStartedRound && !game.isFinished
    }

    private fun isDamdamanInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { damdamanPrefs?.getString(damdamanSaveKey(cloudKey), null) }.getOrNull()
        val game = DamdamanSave.fromJsonString(raw).activeGame ?: return false
        return game.firstMoveMade && !game.isFinished
    }

    private fun isKelerengInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { kelerengPrefs?.getString(kelerengSaveKey(cloudKey), null) }.getOrNull()
        val game = KelerengSave.fromJsonString(raw).activeGame ?: return false
        return game.firstShotMade && !game.isFinished
    }

    private fun isBolaBekelInProgress(cloudKey: Long): Boolean {
        val raw = runCatching { bolaBekelPrefs?.getString(bolaBekelSaveKey(cloudKey), null) }.getOrNull()
        val game = BolaBekelSave.fromJsonString(raw).activeGame ?: return false
        return game.firstTossMade && !game.isFinished
    }

    private fun isMiniGameFreePlayFor(cloudKey: Long): Boolean =
        runCatching { audioPrefs.getBoolean("mini_game_free_play_$cloudKey", false) }.getOrDefault(false)

    private fun susunBatikStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isSusunBatikEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isClothInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun congklakStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isCongklakEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isCongklakInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun engklekStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isEngklekEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isEngklekInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun layanganStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isLayanganEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isLayanganInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun damdamanStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isDamdamanEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isDamdamanInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun kelerengStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isKelerengEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isKelerengInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun bolaBekelStateFor(cloudKey: Long): MiniGamePlayState {
        val tickets = PlayTicketEngine.rollOver(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        return MiniGamePlayState(
            enabled = isBolaBekelEnabledFor(cloudKey),
            tickets = tickets.balance,
            dailyLimit = miniGameDailyLimitFor(cloudKey),
            playedToday = tickets.playedToday,
            inProgress = isBolaBekelInProgress(cloudKey),
            freePlay = isMiniGameFreePlayFor(cloudKey)
        )
    }

    private fun activeChild(): ChildProfileEntity? {
        val state = _homeState.value
        return state.childProfiles.firstOrNull { it.id == state.activeChildId }
    }

    private fun refreshMiniGames() {
        val child = activeChild() ?: return
        val freshBatik = susunBatikStateFor(child.cloudKey)
        val freshCongklak = congklakStateFor(child.cloudKey)
        val freshEngklek = engklekStateFor(child.cloudKey)
        val freshLayangan = layanganStateFor(child.cloudKey)
        val freshDamdaman = damdamanStateFor(child.cloudKey)
        val freshKelereng = kelerengStateFor(child.cloudKey)
        val freshBolaBekel = bolaBekelStateFor(child.cloudKey)
        _homeState.update {
            it.copy(
                susunBatik = freshBatik,
                congklak = freshCongklak,
                engklek = freshEngklek,
                layangan = freshLayangan,
                damdaman = freshDamdaman,
                kelereng = freshKelereng,
                bolaBekel = freshBolaBekel
            )
        }
    }

    /** Returns true only when a ticket was really added. */
    private suspend fun awardPlayTicket(
        childId: Long,
        earn: (PlayTicketState, String) -> PlayTicketEarn
    ): Boolean {
        val cloudKey = repository.getChildProfileOnce(childId)?.cloudKey ?: return false
        if (!isAnyMiniGameEnabledFor(cloudKey)) return false
        val result = earn(playTicketsFor(cloudKey), DailyMissionEngine.todayDateKey())
        savePlayTickets(cloudKey, result.state)
        refreshMiniGames()
        return result.earned
    }

    /** Records a topic through [record]; the first ever completion of that topic earns a ticket. */
    private suspend fun <T> recordTopicEarningTicket(
        childId: Long,
        topicId: String,
        record: suspend () -> T
    ): Pair<T, Boolean> = ticketMutex.withLock {
        val firstEver = (repository.getTopicProgressOnce(childId, topicId)?.completedCount ?: 0) == 0
        val result = record()
        result to (firstEver && awardPlayTicket(childId, PlayTicketEngine::earnForNewTopic))
    }

    /** The first daily mission completion of the day earns a ticket. */
    private suspend fun recordDailyMissionEarningTicket(childId: Long, stars: Int): Boolean =
        ticketMutex.withLock {
            val doneBefore = DailyMissionEngine.isCompletedToday(
                repository.observeDailyMissionsForChild(childId).first()
            )
            repository.recordDailyMissionCompleted(childId, stars)
            !doneBefore && awardPlayTicket(childId, PlayTicketEngine::earnForMission)
        }

    private fun spendPlayTicket() {
        val child = activeChild() ?: return
        if (isMiniGameFreePlayFor(child.cloudKey)) return
        val spent = PlayTicketEngine.spend(playTicketsFor(child.cloudKey), DailyMissionEngine.todayDateKey())
        savePlayTickets(child.cloudKey, spent)
        refreshMiniGames()
    }

    /** Called by Susun Batik when a new cloth gets its first block. */
    fun onSusunBatikRoundStarted() = spendPlayTicket()

    /** Called by Congklak when a new game gets its first move. */
    fun onCongklakRoundStarted() = spendPlayTicket()

    /** Called by Engklek when a new game gets its first landed toss. */
    fun onEngklekRoundStarted() = spendPlayTicket()

    /** Called by Layangan when a new flight gets its first pull or tap. */
    fun onLayanganRoundStarted() = spendPlayTicket()

    /** Called by Dam-daman when a new match gets its first move. */
    fun onDamdamanRoundStarted() = spendPlayTicket()

    /** Called by Kelereng when a new match gets its first valid flick. */
    fun onKelerengRoundStarted() = spendPlayTicket()

    /** Called by Bola Bekel when a new match gets its first toss. */
    fun onBolaBekelRoundStarted() = spendPlayTicket()

    fun setSusunBatikEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("susun_batik_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setCongklakEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("congklak_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setEngklekEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("engklek_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setLayanganEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("layangan_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setDamdamanEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("damdaman_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setKelerengEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("kelereng_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setBolaBekelEnabled(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("bola_bekel_on_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    fun setSusunBatikDailyLimit(limit: Int) {
        val child = activeChild() ?: return
        audioPrefs.edit()
            .putInt("susun_batik_limit_${child.cloudKey}", PlayTicketEngine.sanitizeLimit(limit))
            .apply()
        refreshMiniGames()
    }

    fun setMiniGameFreePlay(enabled: Boolean) {
        val child = activeChild() ?: return
        audioPrefs.edit().putBoolean("mini_game_free_play_${child.cloudKey}", enabled).apply()
        refreshMiniGames()
    }

    private fun clearMiniGameProgress(cloudKey: Long) {
        audioPrefs.edit().remove("play_tickets_$cloudKey").apply()
        susunBatikPrefs?.edit()?.remove(susunBatikSaveKey(cloudKey))?.apply()
        congklakPrefs?.edit()?.remove(congklakSaveKey(cloudKey))?.apply()
        engklekPrefs?.edit()?.remove(engklekSaveKey(cloudKey))?.apply()
        layanganPrefs?.edit()?.remove(layanganSaveKey(cloudKey))?.apply()
        damdamanPrefs?.edit()?.remove(damdamanSaveKey(cloudKey))?.apply()
        kelerengPrefs?.edit()?.remove(kelerengSaveKey(cloudKey))?.apply()
        bolaBekelPrefs?.edit()?.remove(bolaBekelSaveKey(cloudKey))?.apply()
    }

    fun setSchoolType(schoolType: SchoolType) {
        val childId = _homeState.value.activeChildId
        viewModelScope.launch {
            repository.setSchoolType(childId, schoolType)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    fun deleteChildProfile(childId: Long) {
        viewModelScope.launch {
            val cloudKey = repository.getChildProfileOnce(childId)?.cloudKey
            // Mark first so remote snapshots cannot bring the child back while it is deleted.
            if (cloudKey != null) repository.setCloudDeletePending(cloudKey, true)
            val deleted = repository.deleteChildProfile(childId)
            if (!deleted && cloudKey != null) repository.setCloudDeletePending(cloudKey, false)
            if (deleted) {
                clearAllSavedPracticeSessions(childId)
                if (cloudKey != null) {
                    clearMiniGameProgress(cloudKey)
                    audioPrefs.edit()
                        .remove("susun_batik_on_$cloudKey")
                        .remove("congklak_on_$cloudKey")
                        .remove("engklek_on_$cloudKey")
                        .remove("layangan_on_$cloudKey")
                        .remove("damdaman_on_$cloudKey")
                        .remove("kelereng_on_$cloudKey")
                        .remove("bola_bekel_on_$cloudKey")
                        .remove("susun_batik_limit_$cloudKey")
                        .remove("haho_look_$cloudKey")
                        .apply()
                }
            }
            if (deleted && cloudKey != null) {
                val syncRepo = cloudSyncRepository
                if (syncRepo != null && currentUserId.isNotBlank()) {
                    if (syncRepo.deleteChildProfileCloud(currentUserId, cloudKey).isSuccess) {
                        repository.setCloudDeletePending(cloudKey, false)
                    }
                }
                val household = repository.getHouseholdOnce()
                if (household != null) {
                    pushChildAndHouseholdInBackground(household.activeChildId)
                }
            }
        }
    }

    fun resetActiveChildProfile() {
        speaker.stop()
        loadedKey = null
        returnToParentAfterActivity = false
        returnToParentAfterGradePicker = false
        val targetChildId = _homeState.value.activeChildId
        viewModelScope.launch {
            // Order matters: block remote observers, delete in the cloud first, then wipe locally.
            repository.beginRemoteReset(targetChildId)
            try {
                val preview = repository.previewResetChild(targetChildId) ?: return@launch
                val syncRepo = cloudSyncRepository
                val usesCloud = syncRepo != null && currentUserId.isNotBlank()
                val cloudOk = if (usesCloud) {
                    syncRepo!!.resetChildProgressCloud(currentUserId, preview).isSuccess
                } else true
                // Offline/failed: still reset locally, but remember to finish the cloud delete later.
                if (!cloudOk) repository.setCloudResetPending(targetChildId, true)
                repository.resetChildProfile(targetChildId)
                clearAllSavedPracticeSessions(targetChildId)
                audioPrefs.edit().remove("last_learned_topic_child_$targetChildId").apply()
                clearMiniGameProgress(preview.cloudKey)
                refreshMiniGames()
            } finally {
                repository.endRemoteReset(targetChildId)
            }
            _homeState.update {
                it.copy(
                    screen = AppScreen.GRADE_PICKER,
                    selectedElementId = null,
                    curriculum = null
                )
            }
        }
    }

    fun toggleAutoUpdate(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoUpdateEnabled(enabled)
        }
    }

    fun saveUpdateManifestUrl(url: String) {
        viewModelScope.launch {
            repository.setUpdateManifestUrl(url)
        }
    }

    fun checkUpdatesNow() {
        val state = _homeState.value
        runUpdateCheck(state.updateManifestUrl, state.contentVersion, silent = false)
    }

    private var apkDownloadJob: Job? = null

    fun downloadAndInstallAppUpdate(
        onLaunchInstaller: (java.io.File) -> Unit,
        onRequestInstallPermission: () -> Unit
    ) {
        val currentDownload = _homeState.value.apkDownloadState
        if (currentDownload is ApkDownloadState.Downloading) return

        // If already downloaded and cached on disk, skip re-downloading and install right away.
        if (currentDownload is ApkDownloadState.ReadyToInstall ||
            currentDownload is ApkDownloadState.NeedsInstallPermission
        ) {
            val path = when (currentDownload) {
                is ApkDownloadState.ReadyToInstall -> currentDownload.apkFilePath
                is ApkDownloadState.NeedsInstallPermission -> currentDownload.apkFilePath
                else -> ""
            }
            val version = when (currentDownload) {
                is ApkDownloadState.ReadyToInstall -> currentDownload.versionName
                is ApkDownloadState.NeedsInstallPermission -> currentDownload.versionName
                else -> ""
            }
            val existingFile = java.io.File(path)
            if (existingFile.exists() && existingFile.length() > 1024L) {
                launchOrRequestInstall(existingFile, version, onLaunchInstaller, onRequestInstallPermission)
                return
            }
        }

        val updateInfo = _homeState.value.updateStatus as? UpdateCheckResult.AppUpdateAvailable
            ?: return

        apkDownloadJob?.cancel()
        apkDownloadJob = viewModelScope.launch {
            _homeState.update {
                it.copy(
                    apkDownloadState = ApkDownloadState.Downloading(
                        versionName = updateInfo.latestVersionName,
                        bytesDownloaded = 0L,
                        totalBytes = -1L
                    )
                )
            }

            val result = updateManager.downloadApk(
                primaryApkUrl = updateInfo.apkUrl,
                versionName = updateInfo.latestVersionName,
                expectedVersionCode = updateInfo.latestVersionCode
            ) { downloaded, total ->
                _homeState.update {
                    it.copy(
                        apkDownloadState = ApkDownloadState.Downloading(
                            versionName = updateInfo.latestVersionName,
                            bytesDownloaded = downloaded,
                            totalBytes = total
                        )
                    )
                }
            }

            result.fold(
                onSuccess = { apkFile ->
                    launchOrRequestInstall(
                        apkFile = apkFile,
                        versionName = updateInfo.latestVersionName,
                        onLaunchInstaller = onLaunchInstaller,
                        onRequestInstallPermission = onRequestInstallPermission
                    )
                },
                onFailure = { error ->
                    _homeState.update {
                        it.copy(
                            apkDownloadState = ApkDownloadState.Error(
                                error.localizedMessage ?: "Gagal mengunduh pembaruan aplikasi."
                            )
                        )
                    }
                }
            )
        }
    }

    fun onInstallPermissionReturned(onLaunchInstaller: (java.io.File) -> Unit) {
        val dlState = _homeState.value.apkDownloadState
        val (path, version) = when (dlState) {
            is ApkDownloadState.NeedsInstallPermission -> dlState.apkFilePath to dlState.versionName
            is ApkDownloadState.ReadyToInstall -> dlState.apkFilePath to dlState.versionName
            else -> return
        }
        val file = java.io.File(path)
        if (!file.exists()) {
            _homeState.update {
                it.copy(apkDownloadState = ApkDownloadState.Error("Berkas pembaruan tidak ditemukan. Silakan unduh ulang."))
            }
            return
        }
        if (updateManager.canRequestPackageInstalls()) {
            _homeState.update {
                it.copy(apkDownloadState = ApkDownloadState.ReadyToInstall(file.absolutePath, version))
            }
            onLaunchInstaller(file)
        } else {
            _homeState.update {
                it.copy(apkDownloadState = ApkDownloadState.NeedsInstallPermission(file.absolutePath, version))
            }
        }
    }

    private fun launchOrRequestInstall(
        apkFile: java.io.File,
        versionName: String,
        onLaunchInstaller: (java.io.File) -> Unit,
        onRequestInstallPermission: () -> Unit
    ) {
        if (updateManager.canRequestPackageInstalls()) {
            _homeState.update {
                it.copy(
                    apkDownloadState = ApkDownloadState.ReadyToInstall(
                        apkFilePath = apkFile.absolutePath,
                        versionName = versionName
                    )
                )
            }
            onLaunchInstaller(apkFile)
        } else {
            _homeState.update {
                it.copy(
                    apkDownloadState = ApkDownloadState.NeedsInstallPermission(
                        apkFilePath = apkFile.absolutePath,
                        versionName = versionName
                    )
                )
            }
            onRequestInstallPermission()
        }
    }

    fun resetContentOverlays() {
        viewModelScope.launch {
            updateManager.clearContentOverlays()
            repository.clearContentCaches()
            repository.recordUpdateCheck(contentVersion = 1)
            loadedKey = null
            val state = _homeState.value
            loadCurriculum(state.activeSubject, state.activeFase)
            _homeState.update {
                it.copy(
                    updateStatus = UpdateCheckResult.UpToDate(
                        appVersionName = com.example.BuildConfig.VERSION_NAME,
                        contentVersion = 1,
                        message = "Materi dikembalikan ke paket bawaan awal (v1)."
                    )
                )
            }
        }
    }

    private fun runUpdateCheck(manifestUrl: String, localContentVersion: Int, silent: Boolean) {
        viewModelScope.launch {
            if (!silent) {
                _homeState.update { it.copy(updateStatus = UpdateCheckResult.Checking) }
            }
            val result = updateManager.checkForUpdates(manifestUrl, localContentVersion)
            when (result) {
                is UpdateCheckResult.ContentUpdated -> {
                    repository.clearContentCaches()
                    repository.recordUpdateCheck(contentVersion = result.newContentVersion)
                    loadedKey = null
                    val current = _homeState.value
                    if (current.selectedKelas in 1..6) {
                        loadCurriculum(current.activeSubject, current.activeFase)
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    repository.recordUpdateCheck(contentVersion = result.contentVersion)
                }
                is UpdateCheckResult.AppUpdateAvailable -> {
                    if (result.contentUpdatedCount > 0) {
                        repository.clearContentCaches()
                        loadedKey = null
                    }
                    repository.recordUpdateCheck(contentVersion = result.appliedContentVersion)
                }
                else -> Unit
            }
            if (!(silent && result is UpdateCheckResult.Error)) {
                _homeState.update { it.copy(updateStatus = result) }
            }
        }
    }

    private fun loadCurriculum(subject: SubjectKey, fase: String) {
        viewModelScope.launch {
            try {
                val curriculum = repository.loadCurriculum(subject.id, fase)
                loadedKey = "${subject.id}_$fase"
                _homeState.update {
                    it.copy(
                        activeSubject = subject,
                        curriculum = curriculum,
                        selectedElementId = null,
                        errorMessage = null
                    )
                }
            } catch (_: Exception) {
                _homeState.update {
                    it.copy(errorMessage = "Gagal membuka materi ${subject.label} Fase $fase.")
                }
            }
        }
    }

    fun completeInitialOnboarding(
        childName: String,
        kelas: Int,
        schoolType: String,
        paiApproved: Boolean,
        arabicEnabled: Boolean,
        bainaYadaikEnabled: Boolean,
        japaneseEnabled: Boolean,
        mengajiEnabled: Boolean = false
    ) {
        viewModelScope.launch {
            val state = _homeState.value
            val childId = state.activeChildId
            val cleanKelas = kelas.coerceIn(1, 6)
            val resolvedSchool = SchoolType.fromId(schoolType)
            val cleanName = childName.trim().ifBlank { state.activeChildName }
            repository.updateChildProfile(
                childId = childId,
                name = cleanName,
                kelas = cleanKelas,
                avatarColor = state.activeChildAvatarColor
            )
            repository.setSchoolType(childId, resolvedSchool)
            repository.setArabicEnabled(childId, arabicEnabled)
            repository.setJapaneseEnabled(childId, japaneseEnabled)
            repository.setPaiParentApproved(paiApproved)
            val activeChild = repository.getChildProfileOnce(childId)
            if (activeChild != null) {
                audioPrefs.edit()
                    .putBoolean("baina_yadaik_${activeChild.cloudKey}", bainaYadaikEnabled)
                    .putBoolean("mengaji_${activeChild.cloudKey}", mengajiEnabled)
                    .apply()
            }
            pushChildAndHouseholdInBackground(childId)

            val fase = CurriculumRepository.kelasToFase(cleanKelas)
            val nextSubject = SubjectKey.MATEMATIKA
            loadCurriculum(nextSubject, fase)
            _homeState.update {
                it.copy(
                    screen = AppScreen.HOME,
                    activeChildName = cleanName,
                    selectedKelas = cleanKelas,
                    activeFase = fase,
                    activeSubject = nextSubject,
                    schoolType = resolvedSchool.id,
                    paiParentApproved = paiApproved,
                    arabicEnabled = arabicEnabled,
                    bainaYadaikEnabled = bainaYadaikEnabled,
                    japaneseEnabled = japaneseEnabled,
                    mengajiEnabled = mengajiEnabled,
                    showAllFaseTopics = false,
                    selectedElementId = null
                )
            }
            refreshSubjectProgressCounts(
                fase = fase,
                selectedKelas = cleanKelas,
                showAllFase = false,
                paiApproved = paiApproved,
                arabicEnabled = arabicEnabled,
                bainaYadaikEnabled = bainaYadaikEnabled,
                japaneseEnabled = japaneseEnabled,
                schoolType = resolvedSchool.id,
                progressMap = _homeState.value.progressByTopic
            )
        }
    }

    fun selectKelas(kelas: Int) {
        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            repository.saveSelectedKelas(childId, kelas)
            pushChildAndHouseholdInBackground(childId)
            val fase = CurriculumRepository.kelasToFase(kelas)
            val paiApproved = _homeState.value.paiParentApproved
            val currentSubj = _homeState.value.activeSubject
            val subject = if (currentSubj.isAvailableIn(
                    fase,
                    paiApproved,
                    _homeState.value.arabicEnabled,
                    _homeState.value.schoolType,
                    _homeState.value.bainaYadaikEnabled,
                    _homeState.value.japaneseEnabled
                )
            ) {
                currentSubj
            } else {
                SubjectKey.MATEMATIKA
            }
            loadCurriculum(subject, fase)
            val returnToParent = returnToParentAfterGradePicker
            returnToParentAfterGradePicker = false
            if (returnToParent) {
                val snap = _homeState.value
                _homeState.update {
                    it.copy(
                        selectedKelas = kelas,
                        activeFase = fase,
                        activeSubject = subject,
                        showAllFaseTopics = false,
                        selectedElementId = null
                    )
                }
                refreshParentDashboardData(
                    fase = fase,
                    selectedKelas = kelas,
                    paiApproved = paiApproved,
                    progressMap = snap.progressByTopic,
                    masteryMap = snap.masteryBySkill,
                    arabicEnabled = snap.arabicEnabled,
                    schoolType = snap.schoolType,
                    bainaYadaikEnabled = snap.bainaYadaikEnabled,
                    japaneseEnabled = snap.japaneseEnabled
                )
                _homeState.update { it.copy(screen = AppScreen.PARENT_DASHBOARD) }
            } else {
                _homeState.update {
                    it.copy(
                        screen = AppScreen.HOME,
                        selectedKelas = kelas,
                        activeFase = fase,
                        activeSubject = subject,
                        showAllFaseTopics = false,
                        selectedElementId = null
                    )
                }
            }
        }
    }

    fun selectSubject(subject: SubjectKey) {
        if (_homeState.value.activeSubject == subject && _homeState.value.curriculum?.subject == subject.id) {
            return
        }
        val fase = _homeState.value.activeFase
        _homeState.update { it.copy(activeSubject = subject, selectedElementId = null) }
        loadCurriculum(subject, fase)
    }

    fun openGradePicker() {
        speaker.stop()
        returnToParentAfterGradePicker = _homeState.value.screen == AppScreen.PARENT_DASHBOARD
        _homeState.update { it.copy(screen = AppScreen.GRADE_PICKER) }
    }

    fun cancelGradePickerIfReady() {
        if (_homeState.value.selectedKelas in 1..6) {
            val target = if (returnToParentAfterGradePicker) AppScreen.PARENT_DASHBOARD else AppScreen.HOME
            returnToParentAfterGradePicker = false
            _homeState.update { it.copy(screen = target) }
        }
    }

    fun selectElementFilter(elementId: String?) {
        _homeState.update { it.copy(selectedElementId = elementId) }
    }

    /**
     * Unified dispatcher routing any curriculum topic to its matching Phase 2 engine:
     * drill (mastery), read, scenario (unscored Pancasila), or create+reflect (Seni portfolio).
     */
    fun startTopic(topic: CurriculumTopic, elementId: String, elementName: String) {
        val subject = _homeState.value.activeSubject
        val fase = _homeState.value.activeFase
        recordLastLearnedTopic(subject, topic, elementId, elementName)
        when (topic.primaryActivityType) {
            "read" -> startReadingLesson(subject, topic, elementId, fase)
            "scenario" -> startScenarioLesson(subject, topic, elementId, fase)
            "create", "reflect" -> startCreateLesson(subject, topic, elementId, fase)
            else -> startDrillPractice(subject, topic, elementId, elementName, fase)
        }
    }

    fun startAdventureStop(stop: AdventureStop) {
        val fase = _homeState.value.activeFase
        _homeState.update { it.copy(activeSubject = stop.subject) }
        if (loadedKey != "${stop.subject.id}_$fase") {
            loadCurriculum(stop.subject, fase)
        }
        recordLastLearnedTopic(stop.subject, stop.topic, stop.elementId, stop.elementName)
        when (stop.topic.primaryActivityType) {
            "read" -> startReadingLesson(stop.subject, stop.topic, stop.elementId, fase)
            "scenario" -> startScenarioLesson(stop.subject, stop.topic, stop.elementId, fase)
            "create", "reflect" -> startCreateLesson(stop.subject, stop.topic, stop.elementId, fase)
            else -> startDrillPractice(stop.subject, stop.topic, stop.elementId, stop.elementName, fase)
        }
    }

    fun resumeLastLearnedTopic(item: LastLearnedTopic) {
        val fase = _homeState.value.activeFase
        val elementId = item.elementId.ifBlank { item.subject.id }
        val elementName = item.elementName.ifBlank { item.subject.displayLabelFor(fase) }
        _homeState.update { it.copy(activeSubject = item.subject) }
        if (loadedKey != "${item.subject.id}_$fase") {
            loadCurriculum(item.subject, fase)
        }
        recordLastLearnedTopic(item.subject, item.topic, elementId, elementName)
        when (item.topic.primaryActivityType) {
            "read" -> startReadingLesson(item.subject, item.topic, elementId, fase)
            "scenario" -> startScenarioLesson(item.subject, item.topic, elementId, fase)
            "create", "reflect" -> startCreateLesson(item.subject, item.topic, elementId, fase)
            else -> startDrillPractice(item.subject, item.topic, elementId, elementName, fase)
        }
    }

    private fun buildLastLearnedTopic(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        elementName: String,
        progress: TopicProgressEntity?,
        savedSession: SavedPracticeSession?
    ): LastLearnedTopic {
        val validSession = savedSession?.takeIf { it.isValidForResume }
        val fraction = when {
            validSession != null -> validSession.progressFraction
            progress != null && progress.starsEarned > 0 -> (progress.starsEarned / 3f).coerceIn(0f, 1f)
            else -> 0f
        }
        return LastLearnedTopic(
            subject = subject,
            topic = topic,
            elementId = elementId,
            elementName = elementName,
            progressFraction = fraction,
            resumeQuestionNumber = validSession?.let { it.currentIndex + 1 },
            resumeTotalQuestions = validSession?.items?.size
        )
    }

    private fun savePracticeSessionSnapshot(
        childId: Long,
        session: SavedPracticeSession
    ) {
        if (!session.isValidForResume) return
        SavedPracticeSessionStore.save(audioPrefs, childId, session)
        _homeState.update { state ->
            val updatedSessions = state.savedSessionsByTopic + (session.topicId to session)
            val updatedLast = state.lastLearnedTopic?.let { last ->
                if (last.topic.id == session.topicId) {
                    buildLastLearnedTopic(
                        subject = last.subject,
                        topic = last.topic,
                        elementId = last.elementId,
                        elementName = last.elementName,
                        progress = state.progressByTopic[session.topicId],
                        savedSession = session
                    )
                } else last
            }
            state.copy(
                savedSessionsByTopic = updatedSessions,
                lastLearnedTopic = updatedLast
            )
        }
    }

    private fun clearSavedPracticeSession(childId: Long, topicId: String) {
        SavedPracticeSessionStore.clear(audioPrefs, childId, topicId)
        _homeState.update { state ->
            val updatedSessions = state.savedSessionsByTopic - topicId
            val updatedLast = state.lastLearnedTopic?.let { last ->
                if (last.topic.id == topicId) {
                    buildLastLearnedTopic(
                        subject = last.subject,
                        topic = last.topic,
                        elementId = last.elementId,
                        elementName = last.elementName,
                        progress = state.progressByTopic[topicId],
                        savedSession = null
                    )
                } else last
            }
            state.copy(
                savedSessionsByTopic = updatedSessions,
                lastLearnedTopic = updatedLast
            )
        }
    }

    private fun clearAllSavedPracticeSessions(childId: Long) {
        SavedPracticeSessionStore.clearAllForChild(audioPrefs, childId)
        if (loadedSessionsChildId == childId) {
            _homeState.update { state ->
                state.copy(
                    savedSessionsByTopic = emptyMap(),
                    lastLearnedTopic = state.lastLearnedTopic?.copy(
                        progressFraction = state.progressByTopic[state.lastLearnedTopic.topic.id]
                            ?.takeIf { it.starsEarned > 0 }
                            ?.let { (it.starsEarned / 3f).coerceIn(0f, 1f) } ?: 0f,
                        resumeQuestionNumber = null,
                        resumeTotalQuestions = null
                    )
                )
            }
        }
    }

    private fun recordLastLearnedTopic(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        elementName: String
    ) {
        val state = _homeState.value
        val childId = state.activeChildId
        audioPrefs.edit()
            .putString("last_learned_topic_child_$childId", "${subject.id}|${topic.id}")
            .apply()
        val last = buildLastLearnedTopic(
            subject = subject,
            topic = topic,
            elementId = elementId,
            elementName = elementName,
            progress = state.progressByTopic[topic.id],
            savedSession = state.savedSessionsByTopic[topic.id]
        )
        _homeState.update { it.copy(lastLearnedTopic = last) }
    }

    private fun refreshLastLearnedTopic(
        childId: Long,
        fase: String,
        progressMap: Map<String, TopicProgressEntity>,
        savedSessions: Map<String, SavedPracticeSession>,
        paiApproved: Boolean,
        arabicEnabled: Boolean,
        schoolType: String,
        bainaYadaikEnabled: Boolean,
        japaneseEnabled: Boolean
    ) {
        viewModelScope.launch {
            try {
                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = fase,
                    includePai = paiApproved,
                    includeArabic = arabicEnabled,
                    schoolType = schoolType,
                    includeBainaYadaik = bainaYadaikEnabled,
                    includeJapanese = japaneseEnabled
                )
                val savedRaw = audioPrefs.getString("last_learned_topic_child_$childId", null)
                val savedParts = savedRaw?.split("|", limit = 2)
                var resolved: LastLearnedTopic? = null

                if (savedParts != null && savedParts.size == 2) {
                    val savedSubjectId = savedParts[0]
                    val savedTopicId = savedParts[1]
                    val matchEntry = allCurricula.entries.firstOrNull { (subj, _) -> subj.id == savedSubjectId }
                    if (matchEntry != null) {
                        for (element in matchEntry.value.elements) {
                            val topic = element.topics.firstOrNull { it.id == savedTopicId }
                            if (topic != null) {
                                resolved = buildLastLearnedTopic(
                                    subject = matchEntry.key,
                                    topic = topic,
                                    elementId = element.id,
                                    elementName = element.name,
                                    progress = progressMap[topic.id],
                                    savedSession = savedSessions[topic.id]
                                )
                                break
                            }
                        }
                    }
                }

                if (resolved == null && savedSessions.isNotEmpty()) {
                    val mostRecentSession = savedSessions.values
                        .filter { it.isValidForResume }
                        .sortedByDescending { it.savedAt }
                        .firstNotNullOfOrNull { session ->
                            val matchEntry = allCurricula.entries.firstOrNull { (subj, _) -> subj.id == session.subjectId }
                                ?: return@firstNotNullOfOrNull null
                            var found: LastLearnedTopic? = null
                            for (element in matchEntry.value.elements) {
                                val topic = element.topics.firstOrNull { it.id == session.topicId }
                                if (topic != null) {
                                    found = buildLastLearnedTopic(
                                        subject = matchEntry.key,
                                        topic = topic,
                                        elementId = element.id,
                                        elementName = element.name,
                                        progress = progressMap[topic.id],
                                        savedSession = session
                                    )
                                    break
                                }
                            }
                            found
                        }
                    resolved = mostRecentSession
                }

                if (resolved == null && progressMap.isNotEmpty()) {
                    val mostRecent = progressMap.values
                        .sortedByDescending { it.lastPlayedAt }
                        .firstNotNullOfOrNull { progress ->
                            val matchEntry = allCurricula.entries.firstOrNull { (subj, _) -> subj.id == progress.subject }
                                ?: return@firstNotNullOfOrNull null
                            var found: LastLearnedTopic? = null
                            for (element in matchEntry.value.elements) {
                                val topic = element.topics.firstOrNull { it.id == progress.topicId }
                                if (topic != null) {
                                    found = buildLastLearnedTopic(
                                        subject = matchEntry.key,
                                        topic = topic,
                                        elementId = element.id,
                                        elementName = element.name,
                                        progress = progress,
                                        savedSession = savedSessions[topic.id]
                                    )
                                    break
                                }
                            }
                            found
                        }
                    resolved = mostRecent
                }

                _homeState.update { it.copy(lastLearnedTopic = resolved) }
            } catch (_: Exception) {
                // Keep previous lastLearnedTopic if asset lookup fails momentarily.
            }
        }
    }

    fun speakAdventureStory(parts: List<String>) {
        speaker.speak(SpeechUnits.adventureStory(parts))
    }

    private var noticeJob: Job? = null

    /** Shows a short child-friendly notice on the home screen (auto-dismissed). */
    private fun showHomeNotice(message: String) {
        returnToParentAfterActivity = false
        _homeState.update { it.copy(screen = AppScreen.HOME, errorMessage = message) }
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            delay(6000L)
            _homeState.update { if (it.errorMessage == message) it.copy(errorMessage = null) else it }
        }
    }

    private fun onTopicLoadFailed(topic: CurriculumTopic, error: Throwable?) {
        Log.w("HahoTopic", "Gagal membuka topik ${topic.id}", error)
        showHomeNotice(TOPIC_UNAVAILABLE_NOTICE)
    }

    // --- Engine 1: Mastery Drill Engine ---

    private fun startDrillPractice(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        elementName: String,
        fase: String,
        forceRestart: Boolean = false
    ) {
        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            if (forceRestart) {
                clearSavedPracticeSession(childId, topic.id)
            }
            val savedSession = if (!forceRestart) {
                _homeState.value.savedSessionsByTopic[topic.id]?.takeIf { it.isValidForResume }
                    ?: SavedPracticeSessionStore.load(audioPrefs, childId, topic.id)
            } else null

            val skillId = topic.skills.firstOrNull()?.id.orEmpty()
            val currentMastery = _homeState.value.masteryBySkill[skillId]?.masteryPercent ?: 0
            val studyCards = StudyCardCatalog.cardsForTopic(subject, topic, elementName)

            if (savedSession != null) {
                val restoredItems = savedSession.items.map { it.toPracticeItem() }
                val resumeIndex = savedSession.currentIndex.coerceIn(0, restoredItems.lastIndex)
                val resumeItem = restoredItems[resumeIndex]
                _practiceState.value = PracticeUiState(
                    subject = subject,
                    topic = topic,
                    elementId = elementId,
                    elementName = elementName,
                    fase = fase,
                    isSpacedReview = false,
                    isDailyMission = false,
                    isMistakeReview = false,
                    studyCards = studyCards,
                    showLearnFirst = false,
                    showScratchpad = false,
                    items = restoredItems,
                    originalItemCount = savedSession.originalItemCount.coerceIn(1, restoredItems.size),
                    currentIndex = resumeIndex,
                    retryQueuedIds = savedSession.retryQueuedIds.toSet(),
                    isRetryItem = resumeIndex >= savedSession.originalItemCount,
                    firstPassCorrectCount = savedSession.firstPassCorrectCount,
                    latestMasteryPercent = currentMastery,
                    shuffledRightOptions = extractShuffledRightOptions(resumeItem)
                )
                _homeState.update { it.copy(screen = AppScreen.PRACTICE) }
                val isEnglish = subject == SubjectKey.BINGGRIS
                if (_homeState.value.autoReadEnabled) {
                    speakItem(resumeItem, isEnglish)
                }
                return@launch
            }

            val items = try {
                val bundledItems = repository.loadTopicItems(subject.id, topic.itemsFile)
                DynamicQuestionEngine.prepareSessionItems(
                    subject = subject,
                    topic = topic,
                    bundledItems = bundledItems,
                    sessionSize = _homeState.value.sessionSize
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onTopicLoadFailed(topic, e)
                return@launch
            }
            if (items.isEmpty()) {
                onTopicLoadFailed(topic, null)
                return@launch
            }
            val firstItem = items.first()
            val isFirstTime = (_homeState.value.progressByTopic[topic.id]?.completedCount ?: 0) == 0

            _practiceState.value = PracticeUiState(
                subject = subject,
                topic = topic,
                elementId = elementId,
                elementName = elementName,
                fase = fase,
                isSpacedReview = false,
                isDailyMission = false,
                isMistakeReview = false,
                studyCards = studyCards,
                showLearnFirst = studyCards.isNotEmpty() && isFirstTime,
                showScratchpad = false,
                items = items,
                originalItemCount = items.size,
                currentIndex = 0,
                latestMasteryPercent = currentMastery,
                shuffledRightOptions = extractShuffledRightOptions(firstItem)
            )
            _homeState.update { it.copy(screen = AppScreen.PRACTICE) }
            val isEnglish = subject == SubjectKey.BINGGRIS
            if (_homeState.value.autoReadEnabled && !_practiceState.value.showLearnFirst) {
                speakItem(firstItem, isEnglish)
            }
        }
    }

    /**
     * Launches the 1-tap 5-minute Daily Mission ("Misi Harian"):
     * blends up to 2 mistake items, up to 2 spaced-repetition reviews, and fresh grade-level questions.
     */
    fun startDailyMission() {
        val state = _homeState.value
        viewModelScope.launch {
            try {
                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = state.activeFase,
                    includePai = state.paiParentApproved,
                    includeArabic = state.arabicEnabled,
                    schoolType = state.schoolType,
                    includeBainaYadaik = state.bainaYadaikEnabled,
                    includeJapanese = state.japaneseEnabled
                )
                val collected = mutableListOf<PracticeItem>()
                val usedIds = mutableSetOf<String>()
                val itemSubjects = mutableMapOf<String, SubjectKey>()
                val targetKelas = state.selectedKelas.coerceIn(1, 6)

                // 1. Pull up to 2 items from the Mistake Pocket
                val mistakes = DailyMissionEngine.prioritizeMistakes(
                    repository.getMistakesForChildOnce(state.activeChildId),
                    state.activeFase,
                    limit = DailyMissionEngine.MAX_MISTAKE_SLOTS
                )
                for (m in mistakes) {
                    val subj = SubjectKey.entries.firstOrNull { it.id == m.subject } ?: continue
                    val cur = allCurricula[subj] ?: continue
                    val topic = cur.elements.flatMap { it.topics }.firstOrNull { it.id == m.topicId }
                        ?: cur.elements.flatMap { it.topics }.firstOrNull { it.primaryActivityType == "drill" }
                        ?: continue
                    if (topic.primaryActivityType != "drill") continue
                    val bundled = runCatching { repository.loadTopicItems(subj.id, topic.itemsFile) }.getOrDefault(emptyList())
                    val match = bundled.firstOrNull { it.id == m.itemId } ?: bundled.firstOrNull()
                    if (match != null && usedIds.add(match.id)) {
                        collected += match
                        itemSubjects[match.id] = subj
                    }
                }

                // 2. Pull up to 2 items from due Spaced-Repetition skills
                val dueSkillIds = state.dueReviewSkills.take(4).map { it.skillId }.toSet()
                var addedReviews = 0
                for ((subj, cur) in allCurricula) {
                    if (addedReviews >= DailyMissionEngine.MAX_REVIEW_SLOTS) break
                    for (topic in cur.elements.flatMap { it.topics }) {
                        if (topic.primaryActivityType != "drill") continue
                        if (topic.skills.none { it.id in dueSkillIds }) continue
                        val bundled = runCatching { repository.loadTopicItems(subj.id, topic.itemsFile) }.getOrDefault(emptyList())
                        val picked = DynamicQuestionEngine.prepareSessionItems(subj, topic, bundled)
                            .firstOrNull { it.id !in usedIds }
                        if (picked != null && usedIds.add(picked.id)) {
                            collected += picked
                            itemSubjects[picked.id] = subj
                            addedReviews++
                            if (addedReviews >= DailyMissionEngine.MAX_REVIEW_SLOTS) break
                        }
                    }
                }

                // 3. Fill remaining slots up to 6 from fresh current-grade drill topics across subjects
                val candidateTopics = allCurricula.entries.flatMap { (subj, cur) ->
                    cur.elements.flatMap { el -> el.topics.map { subj to it } }
                }.filter { (_, t) -> t.primaryActivityType == "drill" }
                    .sortedWith(
                        compareByDescending<Pair<SubjectKey, CurriculumTopic>> { it.second.kelas == targetKelas }
                            .thenBy { state.progressByTopic[it.second.id]?.completedCount ?: 0 }
                    )

                for ((subj, topic) in candidateTopics) {
                    if (collected.size >= DailyMissionEngine.TARGET_SESSION_SIZE) break
                    val bundled = runCatching { repository.loadTopicItems(subj.id, topic.itemsFile) }.getOrDefault(emptyList())
                    val fresh = DynamicQuestionEngine.prepareSessionItems(subj, topic, bundled)
                    for (it in fresh) {
                        if (usedIds.add(it.id)) {
                            collected += it
                            itemSubjects[it.id] = subj
                            break
                        }
                    }
                }

                val missionItems = collected.take(DailyMissionEngine.TARGET_SESSION_SIZE)
                if (missionItems.isEmpty()) {
                    showHomeNotice(TOPIC_UNAVAILABLE_NOTICE)
                    return@launch
                }
                val firstItem = missionItems.first()
                val primarySubject = itemSubjects[firstItem.id] ?: state.activeSubject
                val syntheticTopic = CurriculumTopic(
                    id = "daily-mission-${state.activeFase}",
                    title = "Misi Harian (5 Menit)",
                    kelas = targetKelas,
                    order = 0,
                    skills = listOf(
                        com.example.data.model.CurriculumSkill(
                            id = "daily-mission-skill",
                            desc = "Campuran singkat soal ulangan dan materi baru setiap hari",
                            activityType = "drill"
                        )
                    ),
                    itemsFile = ""
                )
                _practiceState.value = PracticeUiState(
                    subject = primarySubject,
                    topic = syntheticTopic,
                    elementId = "daily_mission",
                    elementName = "Misi Harian",
                    fase = state.activeFase,
                    isSpacedReview = true,
                    isDailyMission = true,
                    isMistakeReview = false,
                    itemSubjects = itemSubjects,
                    items = missionItems,
                    originalItemCount = missionItems.size,
                    currentIndex = 0,
                    latestMasteryPercent = 0,
                    shuffledRightOptions = extractShuffledRightOptions(firstItem)
                )
                _homeState.update { it.copy(screen = AppScreen.PRACTICE) }
                if (_homeState.value.autoReadEnabled) {
                    speakItem(firstItem, itemSubjects[firstItem.id] == SubjectKey.BINGGRIS)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HahoTopic", "Gagal membuka Misi Harian", e)
                showHomeNotice(TOPIC_UNAVAILABLE_NOTICE)
            }
        }
    }

    /**
     * Launches the gentle Mistake Pocket review ("Yuk Coba Lagi") for items the child previously missed.
     */
    fun startMistakePocketReview() {
        val state = _homeState.value
        viewModelScope.launch {
            try {
                val mistakes = DailyMissionEngine.prioritizeMistakes(
                    repository.getMistakesForChildOnce(state.activeChildId),
                    state.activeFase,
                    limit = DailyMissionEngine.TARGET_SESSION_SIZE
                )
                if (mistakes.isEmpty()) return@launch

                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = state.activeFase,
                    includePai = state.paiParentApproved,
                    includeArabic = state.arabicEnabled,
                    schoolType = state.schoolType,
                    includeBainaYadaik = state.bainaYadaikEnabled,
                    includeJapanese = state.japaneseEnabled
                )
                val collected = mutableListOf<PracticeItem>()
                val usedIds = mutableSetOf<String>()
                val itemSubjects = mutableMapOf<String, SubjectKey>()

                for (m in mistakes) {
                    val subj = SubjectKey.entries.firstOrNull { it.id == m.subject } ?: continue
                    val cur = allCurricula[subj] ?: continue
                    val topic = cur.elements.flatMap { it.topics }.firstOrNull { it.id == m.topicId }
                        ?: cur.elements.flatMap { it.topics }.firstOrNull { it.primaryActivityType == "drill" }
                        ?: continue
                    if (topic.primaryActivityType != "drill") continue
                    val bundled = runCatching { repository.loadTopicItems(subj.id, topic.itemsFile) }.getOrDefault(emptyList())
                    val match = bundled.firstOrNull { it.id == m.itemId } ?: bundled.firstOrNull()
                    if (match != null && usedIds.add(match.id)) {
                        collected += match
                        itemSubjects[match.id] = subj
                    }
                }
                if (collected.isEmpty()) {
                    showHomeNotice("Semua catatan latihanmu sudah beres! Masyaallah!")
                    return@launch
                }
                val firstItem = collected.first()
                val primarySubject = itemSubjects[firstItem.id] ?: state.activeSubject
                val syntheticTopic = CurriculumTopic(
                    id = "mistake-pocket-${state.activeFase}",
                    title = "Yuk Coba Lagi (${collected.size} Soal)",
                    kelas = state.selectedKelas.coerceIn(1, 6),
                    order = 0,
                    skills = listOf(
                        com.example.data.model.CurriculumSkill(
                            id = "mistake-pocket-skill",
                            desc = "Menaklukkan kembali soal yang kemarin sempat keliru",
                            activityType = "drill"
                        )
                    ),
                    itemsFile = ""
                )
                _practiceState.value = PracticeUiState(
                    subject = primarySubject,
                    topic = syntheticTopic,
                    elementId = "mistake_pocket",
                    elementName = "Yuk Coba Lagi",
                    fase = state.activeFase,
                    isSpacedReview = true,
                    isDailyMission = false,
                    isMistakeReview = true,
                    itemSubjects = itemSubjects,
                    items = collected,
                    originalItemCount = collected.size,
                    currentIndex = 0,
                    latestMasteryPercent = 0,
                    shuffledRightOptions = extractShuffledRightOptions(firstItem)
                )
                _homeState.update { it.copy(screen = AppScreen.PRACTICE) }
                if (_homeState.value.autoReadEnabled) {
                    speakItem(firstItem, itemSubjects[firstItem.id] == SubjectKey.BINGGRIS)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HahoTopic", "Gagal membuka Yuk Coba Lagi", e)
                showHomeNotice(TOPIC_UNAVAILABLE_NOTICE)
            }
        }
    }

    fun dismissLearnFirst() {
        speaker.stop()
        _practiceState.update { it.copy(showLearnFirst = false) }
        val st = _practiceState.value
        val item = st.currentItem ?: return
        if (_homeState.value.autoReadEnabled) {
            speakItem(item, isEnglishItem(st, item))
        }
    }

    fun openLearnFirst() {
        speaker.stop()
        if (_practiceState.value.studyCards.isNotEmpty()) {
            _practiceState.update { it.copy(showLearnFirst = true) }
        }
    }

    fun toggleScratchpad() {
        _practiceState.update { it.copy(showScratchpad = !it.showScratchpad) }
    }

    fun speakStudyCard(text: String) {
        speaker.speak(SpeechUnits.option(text, SpeechUnits.ID))
    }

    // --- Flip Flashcard Studio ("Kartu Hafalan") ---

    fun openFlashcards() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.FLASHCARDS) }
    }

    fun speakFlashcard(card: FlashcardItem) {
        val lang = when (card.audioLang) {
            "en" -> SpeechUnits.EN
            "ar" -> SpeechUnits.AR
            else -> SpeechUnits.ID
        }
        speaker.speak(SpeechUnits.option(card.audioText, lang))
    }

    fun onFlashcardDeckMastered(@Suppress("UNUSED_PARAMETER") deck: FlashcardDeck) {
        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            repository.awardBonusStars(childId, 1)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    // --- Wave 2 Studios: Tracing, Speaking, Scrapbook, Co-Play, Exam Pinning & Weekly Worksheet ---

    private fun scrapbookSceneFor(cloudKey: Long): String =
        ScrapbookPrefsStore.activeSceneFor(audioPrefs, cloudKey)

    private fun scrapbookPlacementsFor(cloudKey: Long, sceneId: String): List<ScrapbookPlacement> =
        ScrapbookPrefsStore.placementsFor(audioPrefs, cloudKey, sceneId)

    private fun pinnedTopicIdsFor(cloudKey: Long): Set<String> =
        audioPrefs.getStringSet("pinned_topics_$cloudKey", emptySet()).orEmpty().toSet()

    private fun refreshPinnedTopics(
        fase: String,
        paiApproved: Boolean,
        arabicEnabled: Boolean,
        schoolType: String,
        bainaYadaikEnabled: Boolean,
        japaneseEnabled: Boolean,
        pinnedIds: Set<String>
    ) {
        if (pinnedIds.isEmpty()) {
            _homeState.update { it.copy(pinnedTopics = emptyList()) }
            return
        }
        viewModelScope.launch {
            try {
                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = fase,
                    includePai = paiApproved,
                    includeArabic = arabicEnabled,
                    schoolType = schoolType,
                    includeBainaYadaik = bainaYadaikEnabled,
                    includeJapanese = japaneseEnabled
                )
                val resolved = mutableListOf<UpcomingTopicItem>()
                for ((subj, cur) in allCurricula) {
                    for (el in cur.elements) {
                        for (t in el.topics) {
                            if (t.id in pinnedIds) {
                                resolved += UpcomingTopicItem(subj, el.id, el.name, t)
                            }
                        }
                    }
                }
                _homeState.update { it.copy(pinnedTopics = resolved) }
            } catch (_: Exception) {
            }
        }
    }

    fun togglePinnedTopic(topicId: String) {
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId } ?: return
        val current = pinnedTopicIdsFor(activeChild.cloudKey).toMutableSet()
        if (topicId in current) {
            current.remove(topicId)
        } else {
            if (current.size >= 3) {
                current.remove(current.first())
            }
            current.add(topicId)
        }
        audioPrefs.edit().putStringSet("pinned_topics_${activeChild.cloudKey}", current).apply()
        _homeState.update { it.copy(pinnedTopicIds = current) }
        refreshPinnedTopics(
            fase = st.activeFase,
            paiApproved = st.paiParentApproved,
            arabicEnabled = st.arabicEnabled,
            schoolType = st.schoolType,
            bainaYadaikEnabled = st.bainaYadaikEnabled,
            japaneseEnabled = st.japaneseEnabled,
            pinnedIds = current
        )
    }

    fun openTracing() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.TRACING) }
    }

    fun speakTracingCharacter(ch: TracingCharacter) {
        val lang = if (ch.audioLang == "ar") SpeechUnits.AR else SpeechUnits.ID
        speaker.speak(SpeechUnits.option(ch.audioText, lang))
    }

    fun openSpeaking() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.SPEAKING) }
    }

    fun speakSpeakingPhrase(phrase: SpeakingPhrase) {
        val lang = when (phrase.audioLang) {
            "en" -> SpeechUnits.EN
            "ar" -> SpeechUnits.AR
            else -> SpeechUnits.ID
        }
        speaker.speak(SpeechUnits.option(phrase.text, lang))
    }

    fun awardStudioStar() {
        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            repository.awardBonusStars(childId, 1)
            pushChildAndHouseholdInBackground(childId)
        }
    }

    fun openScrapbook() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.SCRAPBOOK) }
    }

    fun selectScrapbookScene(sceneId: String) {
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId } ?: return
        ScrapbookPrefsStore.setActiveScene(audioPrefs, activeChild.cloudKey, sceneId)
        val scenePlacements = ScrapbookPrefsStore.placementsFor(audioPrefs, activeChild.cloudKey, sceneId)
        _homeState.update {
            it.copy(
                scrapbookSceneId = sceneId,
                scrapbookPlacements = scenePlacements
            )
        }
    }

    fun updateScrapbookPlacements(placements: List<ScrapbookPlacement>) {
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId } ?: return
        if (placements.size > st.scrapbookPlacements.size) {
            com.example.audio.ClaySoundEffects.sticker()
        }
        ScrapbookPrefsStore.savePlacements(audioPrefs, activeChild.cloudKey, st.scrapbookSceneId, placements)
        _homeState.update { it.copy(scrapbookPlacements = placements) }
    }

    fun openCoPlay() {
        speaker.stop()
        returnToParentAfterActivity = _homeState.value.screen == AppScreen.PARENT_DASHBOARD
        _homeState.update { it.copy(screen = AppScreen.COPLAY) }
    }

    fun speakCoPlayText(text: String) {
        speaker.speak(SpeechUnits.option(text, SpeechUnits.ID))
    }

    fun openMengaji() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.MENGAJI) }
    }

    fun openStoryCorner() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.STORY_CORNER) }
    }

    fun markStoryCompleted(storyId: String) {
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId } ?: return
        val firstTime = StoryCatalog.markStoryRead(audioPrefs, activeChild.cloudKey, storyId)
        val updatedRead = StoryCatalog.readStoryIds(audioPrefs, activeChild.cloudKey)
        _homeState.update { it.copy(readStoryIds = updatedRead) }
        if (firstTime) {
            awardStudioStar()
        }
    }

    fun speakStoryText(text: String, onFinished: ((didPlay: Boolean) -> Unit)? = null) {
        speaker.speak(SpeechUnits.option(StoryCatalog.spokenText(text), SpeechUnits.ID), onFinished)
    }

    fun stopStorySpeech() {
        speaker.stop()
    }

    // --- Screen-Time Timer (Parent-configured daily limit) ---

    fun recordScreenTimeTick(deltaSeconds: Int = 15) {
        val today = ScreenTimeEngine.todayKey()
        val current = ScreenTimeEngine.load(audioPrefs, today)
        if (!current.isEnabled || current.unlockedForToday || current.isLimitReached) {
            if (_homeState.value.screenTimeState != current) {
                _homeState.update { it.copy(screenTimeState = current) }
            }
            return
        }
        val updated = ScreenTimeEngine.addElapsedSeconds(current, deltaSeconds, today)
        ScreenTimeEngine.save(audioPrefs, updated)
        _homeState.update { it.copy(screenTimeState = updated) }
    }

    fun setScreenTimeLimit(minutes: Int) {
        val today = ScreenTimeEngine.todayKey()
        val updated = ScreenTimeEngine.setLimitMinutes(ScreenTimeEngine.load(audioPrefs, today), minutes, today)
        ScreenTimeEngine.save(audioPrefs, updated)
        _homeState.update { it.copy(screenTimeState = updated) }
    }

    fun grantScreenTimeBonus(minutes: Int = 15) {
        val today = ScreenTimeEngine.todayKey()
        val updated = ScreenTimeEngine.grantBonusMinutes(ScreenTimeEngine.load(audioPrefs, today), minutes, today)
        ScreenTimeEngine.save(audioPrefs, updated)
        _homeState.update { it.copy(screenTimeState = updated) }
    }

    fun unlockScreenTimeToday() {
        val today = ScreenTimeEngine.todayKey()
        val updated = ScreenTimeEngine.unlockForToday(ScreenTimeEngine.load(audioPrefs, today), today)
        ScreenTimeEngine.save(audioPrefs, updated)
        _homeState.update { it.copy(screenTimeState = updated) }
    }

    fun resetScreenTimeToday() {
        val today = ScreenTimeEngine.todayKey()
        val updated = ScreenTimeEngine.resetToday(ScreenTimeEngine.load(audioPrefs, today), today)
        ScreenTimeEngine.save(audioPrefs, updated)
        _homeState.update { it.copy(screenTimeState = updated) }
    }

    // --- Modular Onboarding & Content Packs ---

    fun toggleOnboardingModule(moduleId: String) {
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId } ?: return
        val next = st.selectedModuleIds.toMutableSet()
        if (!next.add(moduleId)) next.remove(moduleId)
        com.example.data.packs.ContentPackCatalog.saveSelectedModuleIds(audioPrefs, activeChild.cloudKey, next)
        _homeState.update { it.copy(selectedModuleIds = next) }
    }

    fun clearJuz30OfflineAudio(context: android.content.Context): Long {
        return com.example.data.packs.ContentPackCatalog.clearJuz30AudioCache(context)
    }

    fun openSusunBatik(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.SUSUN_BATIK, susunBatikStartInCollection = startInCollection)
        }
    }

    fun openCongklak(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.CONGKLAK, congklakStartInCollection = startInCollection)
        }
    }

    fun openEngklek(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.ENGKLEK, engklekStartInCollection = startInCollection)
        }
    }

    fun openLayangan(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.LAYANGAN, layanganStartInCollection = startInCollection)
        }
    }

    fun openDamdaman(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.DAMDAMAN, damdamanStartInCollection = startInCollection)
        }
    }

    fun openKelereng(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.KELERENG, kelerengStartInCollection = startInCollection)
        }
    }

    fun openBolaBekel(startInCollection: Boolean = false) {
        speaker.stop()
        refreshMiniGames()
        _homeState.update {
            it.copy(screen = AppScreen.BOLA_BEKEL, bolaBekelStartInCollection = startInCollection)
        }
    }

    /** Reads a short piece of app text (a dialog) aloud. */
    fun speakUiText(text: String) {
        speaker.speak(SpeechUnits.option(text, SpeechUnits.ID))
    }

    fun speakMengajiText(audioText: String) {
        if (audioText.isBlank()) return
        speaker.speak(SpeechUnits.option(audioText, SpeechUnits.AR))
    }

    fun stopMengajiSpeech() {
        speaker.stop()
    }

    fun markMengajiPagePassed(pageId: String): Boolean {
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId }
        val alreadyPassed = pageId in st.mengajiPassedPageIds
        val updated = HashSet(st.mengajiPassedPageIds).apply { add(pageId) }
        if (activeChild != null) {
            audioPrefs.edit().putStringSet("mengaji_passed_${activeChild.cloudKey}", updated).apply()
        }
        _homeState.update { it.copy(mengajiPassedPageIds = updated.toSet()) }
        if (!alreadyPassed) {
            viewModelScope.launch {
                val childId = st.activeChildId
                repository.awardBonusStars(childId, 1)
                pushChildAndHouseholdInBackground(childId)
            }
            return true
        }
        return false
    }

    /**
     * Persists best star count (1..3) for a Juz 30 puzzle stage in SharedPreferences
     * keyed by child.cloudKey (zero Room migration). Awards +1 Haho bonus star the
     * first time a stage is completed.
     */
    fun recordJuz30StageResult(stageId: String, stars: Int): Boolean {
        val clamped = stars.coerceIn(1, 3)
        val st = _homeState.value
        val activeChild = st.childProfiles.firstOrNull { it.id == st.activeChildId }
        val existing = st.juz30StageStars[stageId] ?: 0
        val isFirstCompletion = existing == 0
        val best = maxOf(existing, clamped)
        val updated = LinkedHashMap(st.juz30StageStars).apply { put(stageId, best) }
        if (activeChild != null) {
            audioPrefs.edit()
                .putString("juz30_stars_${activeChild.cloudKey}", Juz30PuzzleEngine.encodeStarsMap(updated))
                .apply()
        }
        _homeState.update { it.copy(juz30StageStars = updated.toMap()) }
        if (isFirstCompletion) {
            viewModelScope.launch {
                val childId = st.activeChildId
                repository.awardBonusStars(childId, 1)
                pushChildAndHouseholdInBackground(childId)
            }
            return true
        }
        return false
    }

    fun launchPinnedTopic(item: UpcomingTopicItem) {
        val fase = _homeState.value.activeFase
        _homeState.update { it.copy(activeSubject = item.subject) }
        if (loadedKey != "${item.subject.id}_$fase") {
            loadCurriculum(item.subject, fase)
        }
        recordLastLearnedTopic(item.subject, item.topic, item.elementId, item.elementName)
        when (item.topic.primaryActivityType) {
            "read" -> startReadingLesson(item.subject, item.topic, item.elementId, fase)
            "scenario" -> startScenarioLesson(item.subject, item.topic, item.elementId, fase)
            "create", "reflect" -> startCreateLesson(item.subject, item.topic, item.elementId, fase)
            else -> startDrillPractice(item.subject, item.topic, item.elementId, item.elementName, fase)
        }
    }

    fun printCustomWeeklyWorksheet(onReady: (List<Pair<String, String>>) -> Unit) {
        val st = _homeState.value
        viewModelScope.launch {
            val out = mutableListOf<Pair<String, String>>()
            try {
                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = st.activeFase,
                    includePai = st.paiParentApproved,
                    includeArabic = st.arabicEnabled,
                    schoolType = st.schoolType,
                    includeBainaYadaik = st.bainaYadaikEnabled,
                    includeJapanese = st.japaneseEnabled
                )
                val mistakes = DailyMissionEngine.prioritizeMistakes(
                    repository.getMistakesForChildOnce(st.activeChildId),
                    st.activeFase,
                    limit = 4
                )
                for (m in mistakes) {
                    val subj = SubjectKey.entries.firstOrNull { it.id == m.subject } ?: continue
                    val topic = allCurricula[subj]?.elements?.flatMap { it.topics }
                        ?.firstOrNull { it.id == m.topicId && it.primaryActivityType == "drill" } ?: continue
                    val items = runCatching { repository.loadTopicItems(subj.id, topic.itemsFile) }.getOrDefault(emptyList())
                    val found = items.firstOrNull { it.id == m.itemId } ?: items.firstOrNull()
                    if (found != null) out += (found.prompt to found.answer)
                }
                val prioritizedTopics = st.pinnedTopics.map { it.subject to it.topic } +
                    allCurricula.entries.flatMap { (s, c) -> c.elements.flatMap { e -> e.topics.map { s to it } } }
                        .filter { (_, t) -> t.primaryActivityType == "drill" && t.kelas == st.selectedKelas.coerceIn(1, 6) }
                for ((subj, topic) in prioritizedTopics) {
                    if (out.size >= 8) break
                    val items = runCatching { repository.loadTopicItems(subj.id, topic.itemsFile) }.getOrDefault(emptyList())
                    items.firstOrNull { p -> out.none { it.first == p.prompt } }?.let {
                        out += (it.prompt to it.answer)
                    }
                }
            } catch (_: Exception) {
            }
            if (out.isEmpty()) {
                out += ("12 + 8 = ..." to "20")
                out += ("Sebutkan 3 contoh sikap jujur di sekolah!" to "Mengembalikan barang temuan, berkata benar, tidak menyontek")
            }
            onReady(out.take(8))
        }
    }

    /**
     * Launches a 100% offline Leitner Spaced-Repetition Review deck composed of fresh dynamic
     * questions targeting the child's due or low-mastery skills across all subjects in their Fase.
     */
    fun startSpacedRepetitionReview() {
        val state = _homeState.value
        val due = state.dueReviewSkills
        if (due.isEmpty()) return

        viewModelScope.launch {
            try {
                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = state.activeFase,
                    includePai = state.paiParentApproved,
                    includeArabic = state.arabicEnabled,
                    schoolType = state.schoolType,
                    includeBainaYadaik = state.bainaYadaikEnabled,
                    includeJapanese = state.japaneseEnabled
                )
                val collected = mutableListOf<PracticeItem>()
                val usedSubjects = mutableListOf<SubjectKey>()
                val itemSubjects = mutableMapOf<String, SubjectKey>()
                val targetSkillIds = due.take(5).map { it.skillId }.toSet()

                for ((subj, cur) in allCurricula) {
                    for (el in cur.elements) {
                        for (topic in el.topics) {
                            if (topic.primaryActivityType != "drill") continue
                            val matchesSkill = topic.skills.any { it.id in targetSkillIds } ||
                                due.any { it.subject == subj.id && it.skillId.startsWith(topic.id) }
                            if (!matchesSkill) continue
                            val bundled = repository.loadTopicItems(subj.id, topic.itemsFile)
                            val fresh = DynamicQuestionEngine.prepareSessionItems(subj, topic, bundled)
                            collected.addAll(fresh.take(2))
                            fresh.take(2).forEach { itemSubjects[it.id] = subj }
                            usedSubjects.add(subj)
                            if (collected.size >= 6) break
                        }
                        if (collected.size >= 6) break
                    }
                    if (collected.size >= 6) break
                }

                val reviewItems = collected.take(6)
                if (reviewItems.isEmpty()) {
                    showHomeNotice(TOPIC_UNAVAILABLE_NOTICE)
                    return@launch
                }
                val primarySubject = usedSubjects.firstOrNull() ?: state.activeSubject
                val firstItem = reviewItems.first()
                val syntheticTopic = CurriculumTopic(
                    id = "spaced-review-${state.activeFase}",
                    title = "Ulang Pintar (${due.size} Materi)",
                    kelas = state.selectedKelas.coerceIn(1, 6),
                    order = 0,
                    skills = listOf(
                        com.example.data.model.CurriculumSkill(
                            id = "spaced-review-skill",
                            desc = "Mengulang materi agar makin kuat diingat",
                            activityType = "drill"
                        )
                    ),
                    itemsFile = ""
                )
                _practiceState.value = PracticeUiState(
                    subject = primarySubject,
                    topic = syntheticTopic,
                    elementId = "spaced_review",
                    elementName = "Ulang Pintar",
                    fase = state.activeFase,
                    isSpacedReview = true,
                    itemSubjects = itemSubjects,
                    items = reviewItems,
                    originalItemCount = reviewItems.size,
                    currentIndex = 0,
                    latestMasteryPercent = due.firstOrNull()?.masteryPercent ?: 0,
                    shuffledRightOptions = extractShuffledRightOptions(firstItem)
                )
                _homeState.update { it.copy(screen = AppScreen.PRACTICE) }
                val isEnglish = itemSubjects[firstItem.id] == SubjectKey.BINGGRIS
                if (_homeState.value.autoReadEnabled) {
                    speakItem(firstItem, isEnglish)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HahoTopic", "Gagal membuka ulangan pintar", e)
                showHomeNotice(TOPIC_UNAVAILABLE_NOTICE)
            }
        }
    }

    fun selectHomeRoom(
        roomId: String,
        viewingSubject: Boolean = false,
        viewingMap: Boolean = false
    ) {
        if (_homeState.value.activeHomeRoomId != roomId) {
            com.example.audio.ClaySoundEffects.tab()
        }
        refreshMiniGames() // A new day may have started since Home was filled.
        _homeState.update {
            it.copy(
                activeHomeRoomId = roomId,
                viewingSubjectDetail = viewingSubject,
                viewingAdventureMap = viewingMap
            )
        }
    }

    fun exitActivity() {
        speaker.stop()
        val screen = _homeState.value.screen
        if (screen == AppScreen.PRACTICE) {
            val p = _practiceState.value
            // While looking back at an earlier question, the last one counts only if it was answered.
            val lastAnswered = if (p.isViewingHistory) p.liveSnapshot?.isSubmitted == true else p.isSubmitted
            if (!p.isSessionComplete && lastAnswered && p.items.isNotEmpty() && p.currentIndex + 1 >= p.items.size) {
                finishDrillSession(showCompleteView = false)
            }
        }
        val isActivity = screen == AppScreen.PRACTICE ||
            screen == AppScreen.READING ||
            screen == AppScreen.SCENARIO ||
            screen == AppScreen.CREATE_REFLECT ||
            screen == AppScreen.PHONICS ||
            screen == AppScreen.FLASHCARDS ||
            screen == AppScreen.TRACING ||
            screen == AppScreen.SPEAKING ||
            screen == AppScreen.SCRAPBOOK ||
            screen == AppScreen.COPLAY ||
            screen == AppScreen.MENGAJI ||
            screen == AppScreen.SUSUN_BATIK ||
            screen == AppScreen.CONGKLAK ||
            screen == AppScreen.ENGKLEK ||
            screen == AppScreen.KID_STUDIO
        if (screen == AppScreen.SUSUN_BATIK || screen == AppScreen.CONGKLAK || screen == AppScreen.ENGKLEK) refreshMiniGames()
        if (isActivity && returnToParentAfterActivity) {
            returnToParentAfterActivity = false
            openParentDashboardUnlocked()
        } else {
            returnToParentAfterActivity = false
            returnToParentAfterGradePicker = false
            _homeState.update { it.copy(screen = AppScreen.HOME) }
        }
    }

    /** Speaks an item; an Arabic-only line (audioAr) gets an Arabic voice after the Indonesian text. */
    private fun speakItem(item: PracticeItem, useEnglish: Boolean) {
        speaker.speak(SpeechUnits.itemPrompt(item, langOf(useEnglish)))
    }

    private fun langOf(useEnglish: Boolean): String = if (useEnglish) SpeechUnits.EN else SpeechUnits.ID

    private fun speakLesson(lesson: com.example.data.model.ReadingLesson, useEnglish: Boolean) {
        speaker.speak(SpeechUnits.lessonPassage(lesson, langOf(useEnglish)))
    }

    fun speakCurrentPrompt() {
        val state = _practiceState.value
        val item = state.currentItem ?: return
        speakItem(item, isEnglishItem(state, item))
    }

    private fun isEnglishItem(state: PracticeUiState, item: PracticeItem): Boolean =
        (state.itemSubjects[item.id] ?: state.subject) == SubjectKey.BINGGRIS

    /** Fase A: reads a tapped answer option aloud. */
    fun speakPracticeText(text: String) {
        val st = _practiceState.value
        val english = st.currentItem?.let { isEnglishItem(st, it) } ?: (st.subject == SubjectKey.BINGGRIS)
        speaker.speak(SpeechUnits.option(text, langOf(english)))
    }

    fun toggleHint() {
        _practiceState.update { it.copy(showHint = !it.showHint) }
    }

    fun selectMcqOption(option: String) {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { it.copy(selectedMcqOption = option) }
    }

    fun appendInputChar(char: String) {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { state ->
            if (state.inputText.length >= 10) state
            else state.copy(inputText = state.inputText + char)
        }
    }

    fun backspaceInput() {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { state -> state.copy(inputText = state.inputText.dropLast(1)) }
    }

    fun clearInput() {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { it.copy(inputText = "") }
    }

    fun toggleOrderOption(option: String) {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { state ->
            val updated = if (option in state.orderedSelection) {
                state.orderedSelection - option
            } else {
                state.orderedSelection + option
            }
            state.copy(orderedSelection = updated)
        }
    }

    fun resetOrderSelection() {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { it.copy(orderedSelection = emptyList()) }
    }

    fun selectMatchLeft(left: String) {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { it.copy(activeMatchLeft = left) }
    }

    fun selectMatchRight(right: String) {
        if (_practiceState.value.isSubmitted) return
        _practiceState.update { state ->
            val left = state.activeMatchLeft ?: return@update state
            val cleaned = state.matchPairs.filterValues { it != right }.toMutableMap()
            cleaned[left] = right
            state.copy(matchPairs = cleaned, activeMatchLeft = null)
        }
    }

    fun submitAnswer() {
        val state = _practiceState.value
        val item = state.currentItem ?: return
        if (state.isSubmitted) return

        val isCorrect = evaluateItemAnswer(item, state)
        val isFirstPass = state.currentIndex < state.originalItemCount

        // Mastery drill retry queue: bring missed items back once at the end of session!
        val shouldQueueRetry = !isCorrect && isFirstPass && item.id !in state.retryQueuedIds
        val updatedItems = if (shouldQueueRetry) state.items + item else state.items
        val updatedRetryIds = if (shouldQueueRetry) state.retryQueuedIds + item.id else state.retryQueuedIds

        val updatedFirstPassCorrect = state.firstPassCorrectCount + if (isCorrect && isFirstPass) 1 else 0
        val record = AnsweredQuestionRecord(
            selectedMcqOption = state.selectedMcqOption,
            inputText = state.inputText,
            orderedSelection = state.orderedSelection,
            matchPairs = state.matchPairs,
            shuffledRightOptions = state.shuffledRightOptions,
            isSubmitted = true,
            isCorrect = isCorrect
        )
        _practiceState.update {
            it.copy(
                items = updatedItems,
                retryQueuedIds = updatedRetryIds,
                isSubmitted = true,
                isCurrentCorrect = isCorrect,
                firstPassCorrectCount = updatedFirstPassCorrect,
                answeredHistory = it.answeredHistory + (state.currentIndex to record)
            )
        }

        // Save progress immediately after grading so leaving mid-session resumes on the next question.
        val isStandardDrill = !state.isDailyMission && !state.isSpacedReview && !state.isMistakeReview
        val topic = state.topic
        val nextResumeIndex = state.currentIndex + 1
        if (isStandardDrill && topic != null && nextResumeIndex < updatedItems.size) {
            val snapshot = SavedPracticeSession(
                topicId = topic.id,
                subjectId = state.subject.id,
                elementId = state.elementId,
                elementName = state.elementName,
                fase = state.fase,
                items = updatedItems.map(SavedPracticeItem::fromPracticeItem),
                originalItemCount = state.originalItemCount,
                currentIndex = nextResumeIndex,
                retryQueuedIds = updatedRetryIds.toList(),
                firstPassCorrectCount = updatedFirstPassCorrect,
                savedAt = System.currentTimeMillis()
            )
            savePracticeSessionSnapshot(_homeState.value.activeChildId, snapshot)
        }

        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            val itemSubject = state.itemSubjects[item.id] ?: state.subject
            val newMastery = repository.recordSkillAttempt(
                childId = childId,
                skillId = item.skillId,
                subject = itemSubject.id,
                fase = state.fase,
                isCorrect = isCorrect
            )
            if (isCorrect) {
                repository.clearMistake(childId, item.id)
            } else {
                val topicIdForMistake = state.topic?.id.orEmpty().takeIf {
                    !it.startsWith("daily-mission") && !it.startsWith("mistake-pocket") && !it.startsWith("spaced-review")
                } ?: item.id.substringBeforeLast("-q")
                repository.recordMistake(
                    childId = childId,
                    itemId = item.id,
                    topicId = topicIdForMistake,
                    subject = itemSubject.id,
                    fase = state.fase
                )
            }
            pushSkillMasteryInBackground(childId, item.skillId)
            _practiceState.update { it.copy(latestMasteryPercent = newMastery) }
        }

        if (isCorrect) com.example.audio.ClaySoundEffects.correct()
        else com.example.audio.ClaySoundEffects.retry()

        if (_homeState.value.autoReadEnabled) {
            speaker.speak(SpeechUnits.itemFeedback(item, isCorrect))
        }
    }

    fun goToPreviousItem() {
        speaker.stop()
        val state = _practiceState.value
        val prevIndex = state.answeredHistory.keys.filter { it < state.activeIndex }.maxOrNull() ?: return
        val prevRecord = state.answeredHistory[prevIndex] ?: return
        val savedLive = state.liveSnapshot ?: AnsweredQuestionRecord(
            selectedMcqOption = state.selectedMcqOption,
            inputText = state.inputText,
            orderedSelection = state.orderedSelection,
            matchPairs = state.matchPairs,
            shuffledRightOptions = state.shuffledRightOptions,
            isSubmitted = state.isSubmitted,
            isCorrect = state.isCurrentCorrect
        )
        _practiceState.update {
            it.copy(
                liveSnapshot = savedLive,
                viewingHistoryIndex = prevIndex,
                selectedMcqOption = prevRecord.selectedMcqOption,
                inputText = prevRecord.inputText,
                orderedSelection = prevRecord.orderedSelection,
                matchPairs = prevRecord.matchPairs,
                activeMatchLeft = null,
                shuffledRightOptions = prevRecord.shuffledRightOptions,
                showHint = false,
                isSubmitted = true,
                isCurrentCorrect = prevRecord.isCorrect
            )
        }
    }

    fun continueToNextItem() {
        speaker.stop()
        val state = _practiceState.value
        val historyIdx = state.viewingHistoryIndex
        if (historyIdx != null) {
            val nextHist = state.answeredHistory.keys.filter { it > historyIdx && it < state.currentIndex }.minOrNull()
            if (nextHist != null) {
                val rec = state.answeredHistory[nextHist]!!
                _practiceState.update {
                    it.copy(
                        viewingHistoryIndex = nextHist,
                        selectedMcqOption = rec.selectedMcqOption,
                        inputText = rec.inputText,
                        orderedSelection = rec.orderedSelection,
                        matchPairs = rec.matchPairs,
                        activeMatchLeft = null,
                        shuffledRightOptions = rec.shuffledRightOptions,
                        showHint = false,
                        isSubmitted = true,
                        isCurrentCorrect = rec.isCorrect
                    )
                }
            } else {
                val live = state.liveSnapshot
                _practiceState.update {
                    it.copy(
                        viewingHistoryIndex = null,
                        liveSnapshot = null,
                        selectedMcqOption = live?.selectedMcqOption,
                        inputText = live?.inputText.orEmpty(),
                        orderedSelection = live?.orderedSelection.orEmpty(),
                        matchPairs = live?.matchPairs.orEmpty(),
                        activeMatchLeft = null,
                        shuffledRightOptions = live?.shuffledRightOptions ?: it.shuffledRightOptions,
                        showHint = false,
                        isSubmitted = live?.isSubmitted ?: false,
                        isCurrentCorrect = live?.isCorrect ?: false
                    )
                }
            }
            return
        }
        val nextIndex = state.currentIndex + 1
        if (nextIndex < state.items.size) {
            val nextItem = state.items[nextIndex]
            _practiceState.update {
                it.copy(
                    currentIndex = nextIndex,
                    isRetryItem = nextIndex >= state.originalItemCount,
                    selectedMcqOption = null,
                    inputText = "",
                    orderedSelection = emptyList(),
                    matchPairs = emptyMap(),
                    activeMatchLeft = null,
                    shuffledRightOptions = extractShuffledRightOptions(nextItem),
                    showHint = false,
                    isSubmitted = false,
                    isCurrentCorrect = false
                )
            }
            val isEnglish = isEnglishItem(state, nextItem)
            if (_homeState.value.autoReadEnabled) {
                speakItem(nextItem, isEnglish)
            }
        } else {
            finishDrillSession()
        }
    }

    private fun finishDrillSession(showCompleteView: Boolean = true) {
        val state = _practiceState.value
        val topic = state.topic ?: return
        val total = state.originalItemCount.coerceAtLeast(1)
        val ratio = state.firstPassCorrectCount.toFloat() / total
        val stars = when {
            ratio >= 0.95f -> 3
            ratio >= 0.70f -> 2
            ratio >= 0.40f -> 1
            else -> 0
        }

        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            var earnedTicket = false
            val newSticker = if (state.isDailyMission) {
                val awardedStars = stars.coerceAtLeast(1)
                earnedTicket = recordDailyMissionEarningTicket(childId, awardedStars)
                repository.awardBonusStars(childId, awardedStars)
                pushChildAndHouseholdInBackground(childId)
                null
            } else if (state.isSpacedReview || state.isMistakeReview) {
                repository.awardBonusStars(childId, stars.coerceAtLeast(1))
                pushChildAndHouseholdInBackground(childId)
                null
            } else {
                clearSavedPracticeSession(childId, topic.id)
                val (awarded, ticket) = recordTopicEarningTicket(childId, topic.id) {
                    repository.recordTopicCompletion(
                        childId = childId,
                        subject = state.subject.id,
                        topicId = topic.id,
                        fase = state.fase,
                        elementId = state.elementId,
                        correctCount = state.firstPassCorrectCount,
                        totalQuestions = total
                    )
                }
                earnedTicket = ticket
                pushTopicProgressInBackground(childId, topic.id)
                awarded
            }
            if (showCompleteView) {
                com.example.audio.ClaySoundEffects.star()
                _practiceState.update {
                    it.copy(
                        isSessionComplete = true,
                        earnedSticker = newSticker,
                        earnedTicket = earnedTicket,
                        earnedStars = stars
                    )
                }
            }
        }
    }

    fun replayCurrentTopic() {
        val state = _practiceState.value
        if (state.isDailyMission) {
            startDailyMission()
            return
        }
        if (state.isMistakeReview) {
            startMistakePocketReview()
            return
        }
        if (state.isSpacedReview) {
            startSpacedRepetitionReview()
            return
        }
        val topic = state.topic ?: return
        startDrillPractice(
            subject = state.subject,
            topic = topic,
            elementId = state.elementId,
            elementName = state.elementName,
            fase = state.fase,
            forceRestart = true
        )
    }

    // --- Engine 2: Reading Engine (Bahasa Indonesia & Bahasa Inggris) ---

    private fun startReadingLesson(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        fase: String,
        forceProcedural: Boolean = false
    ) {
        viewModelScope.launch {
            val preparedLesson = try {
                val rawLesson = repository.loadReadingLesson(subject.id, topic.itemsFile)
                DynamicQuestionEngine.prepareReadingLesson(
                    subject = subject,
                    baseLesson = rawLesson,
                    forceProcedural = forceProcedural
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onTopicLoadFailed(topic, e)
                return@launch
            }
            _readingState.value = ReadingUiState(
                subject = subject,
                topic = topic,
                elementId = elementId,
                fase = fase,
                lesson = preparedLesson
            )
            _homeState.update { it.copy(screen = AppScreen.READING) }
            val isEnglish = subject == SubjectKey.BINGGRIS
            if (_homeState.value.autoReadEnabled) {
                speakLesson(preparedLesson, isEnglish)
            }
        }
    }

    fun speakReadingPassage() {
        val state = _readingState.value
        val lesson = state.lesson ?: return
        speaker.speak(SpeechUnits.lessonPassage(lesson, langOf(state.subject == SubjectKey.BINGGRIS)))
    }

    fun speakReadingQuestion() {
        val state = _readingState.value
        val q = state.currentQuestion ?: return
        speakItem(q, state.subject == SubjectKey.BINGGRIS)
    }

    fun toggleReadingHint() {
        _readingState.update { it.copy(showHint = !it.showHint) }
    }

    fun selectReadingOption(option: String) {
        if (_readingState.value.isSubmitted) return
        _readingState.update { it.copy(selectedOption = option) }
    }

    fun submitReadingAnswer() {
        val state = _readingState.value
        val question = state.currentQuestion ?: return
        if (state.isSubmitted) return
        val isCorrect = state.selectedOption?.trim() == question.answer.trim()

        if (isCorrect) com.example.audio.ClaySoundEffects.correct()
        else com.example.audio.ClaySoundEffects.retry()

        _readingState.update {
            it.copy(
                isSubmitted = true,
                isCurrentCorrect = isCorrect,
                correctCount = it.correctCount + if (isCorrect) 1 else 0
            )
        }
        viewModelScope.launch {
            repository.recordSkillAttempt(
                childId = _homeState.value.activeChildId,
                skillId = question.skillId,
                subject = state.subject.id,
                fase = state.fase,
                isCorrect = isCorrect
            )
        }
    }

    fun continueReadingQuestion() {
        speaker.stop()
        val state = _readingState.value
        val lesson = state.lesson ?: return
        val nextIndex = state.currentIndex + 1
        if (nextIndex < lesson.questions.size) {
            _readingState.update {
                it.copy(
                    currentIndex = nextIndex,
                    selectedOption = null,
                    showHint = false,
                    isSubmitted = false,
                    isCurrentCorrect = false
                )
            }
            val isEnglish = state.subject == SubjectKey.BINGGRIS
        } else {
            val topic = state.topic ?: return
            val total = lesson.questions.size.coerceAtLeast(1)
            val ratio = state.correctCount.toFloat() / total
            val stars = when {
                ratio >= 0.95f -> 3
                ratio >= 0.70f -> 2
                ratio >= 0.40f -> 1
                else -> 0
            }
            viewModelScope.launch {
                val childId = _homeState.value.activeChildId
                val (sticker, ticket) = recordTopicEarningTicket(childId, topic.id) {
                    repository.recordTopicCompletion(
                        childId = childId,
                        subject = state.subject.id,
                        topicId = topic.id,
                        fase = state.fase,
                        elementId = state.elementId,
                        correctCount = state.correctCount,
                        totalQuestions = total
                    )
                }
                pushTopicProgressInBackground(childId, topic.id)
                _readingState.update {
                    it.copy(
                        isSessionComplete = true,
                        earnedStars = stars,
                        earnedSticker = sticker,
                        earnedTicket = ticket
                    )
                }
            }
        }
    }

    fun replayReading() {
        val state = _readingState.value
        val topic = state.topic ?: return
        startReadingLesson(
            subject = state.subject,
            topic = topic,
            elementId = state.elementId,
            fase = state.fase,
            forceProcedural = true
        )
    }

    // --- Engine 3: Pancasila Unscored Scenario Engine ---

    private fun startScenarioLesson(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        fase: String
    ) {
        viewModelScope.launch {
            val lesson = try {
                repository.loadScenarioLesson(subject.id, topic.itemsFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onTopicLoadFailed(topic, e)
                return@launch
            }
            _scenarioState.value = ScenarioUiState(
                subject = subject,
                topic = topic,
                elementId = elementId,
                fase = fase,
                lesson = lesson
            )
            _homeState.update { it.copy(screen = AppScreen.SCENARIO) }
            val firstStep = lesson.steps.firstOrNull()
            if (firstStep != null) {
                if (_homeState.value.autoReadEnabled) {
                    speaker.speak(SpeechUnits.scenarioStep(firstStep))
                }
            }
        }
    }

    fun speakScenarioStory() {
        val step = _scenarioState.value.currentStep ?: return
        speaker.speak(SpeechUnits.scenarioStep(step))
    }

    fun selectScenarioChoice(choice: ScenarioChoice) {
        _scenarioState.update { it.copy(selectedChoice = choice) }
        if (_homeState.value.autoReadEnabled) {
            speaker.speak(SpeechUnits.scenarioOutcome(choice))
        }
    }

    fun tryAnotherScenarioChoice() {
        speaker.stop()
        _scenarioState.update { it.copy(selectedChoice = null) }
    }

    fun nextScenarioStep() {
        speaker.stop()
        val state = _scenarioState.value
        val lesson = state.lesson ?: return
        val nextIdx = state.currentStepIndex + 1
        if (nextIdx < lesson.steps.size) {
            _scenarioState.update {
                it.copy(currentStepIndex = nextIdx, selectedChoice = null)
            }
            if (_homeState.value.autoReadEnabled) {
                speaker.speak(SpeechUnits.scenarioStep(lesson.steps[nextIdx]))
            }
        } else {
            val topic = state.topic ?: return
            viewModelScope.launch {
                val childId = _homeState.value.activeChildId
                val (sticker, ticket) = recordTopicEarningTicket(childId, topic.id) {
                    repository.recordTopicCompletion(
                        childId = childId,
                        subject = state.subject.id,
                        topicId = topic.id,
                        fase = state.fase,
                        elementId = state.elementId,
                        correctCount = lesson.steps.size,
                        totalQuestions = lesson.steps.size,
                        unscoredCompletion = true
                    )
                }
                pushTopicProgressInBackground(childId, topic.id)
                _scenarioState.update {
                    it.copy(isComplete = true, earnedSticker = sticker, earnedTicket = ticket)
                }
            }
        }
    }

    fun replayScenario() {
        val state = _scenarioState.value
        val topic = state.topic ?: return
        startScenarioLesson(state.subject, topic, state.elementId, state.fase)
    }

    // --- Engine 4: Seni Rupa Create + Reflect Engine ---

    private fun startCreateLesson(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        fase: String
    ) {
        viewModelScope.launch {
            val lesson = try {
                repository.loadCreateLesson(subject.id, topic.itemsFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onTopicLoadFailed(topic, e)
                return@launch
            }
            _createState.value = CreateReflectUiState(
                topic = topic,
                elementId = elementId,
                fase = fase,
                lesson = lesson,
                selectedReflectionTag = lesson.reflectionTags.firstOrNull().orEmpty()
            )
            _homeState.update { it.copy(screen = AppScreen.CREATE_REFLECT) }
            if (_homeState.value.autoReadEnabled) {
                speaker.speak(SpeechUnits.createPrompt(lesson))
            }
        }
    }

    fun speakCreatePrompt() {
        val lesson = _createState.value.lesson ?: return
        speaker.speak(SpeechUnits.createPrompt(lesson))
    }

    fun addCanvasStroke(stroke: CanvasStroke) {
        _createState.update { it.copy(strokes = it.strokes + stroke) }
    }

    fun undoCanvasStroke() {
        _createState.update { it.copy(strokes = it.strokes.dropLast(1)) }
    }

    fun clearCanvasStrokes() {
        _createState.update { it.copy(strokes = emptyList()) }
    }

    fun goToReflectStep() {
        speaker.stop()
        _createState.update { it.copy(isReflecting = true) }
    }

    fun backToDrawingCanvas() {
        _createState.update { it.copy(isReflecting = false) }
    }

    fun selectReflectionTag(tag: String) {
        _createState.update { it.copy(selectedReflectionTag = tag) }
    }

    fun updateReflectionNote(note: String) {
        _createState.update { it.copy(reflectionNote = note.take(140)) }
    }

    fun savePortfolioArtwork() {
        val state = _createState.value
        val topic = state.topic ?: return
        val lesson = state.lesson ?: return
        viewModelScope.launch {
            val childId = _homeState.value.activeChildId
            val (sticker, ticket) = recordTopicEarningTicket(childId, topic.id) {
                repository.savePortfolioArtwork(
                    childId = childId,
                    topicId = topic.id,
                    fase = state.fase,
                    elementId = state.elementId,
                    title = lesson.title,
                    cpRef = lesson.cpRef,
                    guideType = lesson.guideType,
                    strokes = state.strokes,
                    reflectionTag = state.selectedReflectionTag.ifBlank { "Karya kreatif" },
                    reflectionNote = state.reflectionNote.trim()
                )
            }
            pushTopicProgressInBackground(childId, topic.id)
            _createState.update {
                it.copy(isSaved = true, earnedSticker = sticker, earnedTicket = ticket)
            }
        }
    }

    // --- Engine 5: Audio Phonics & Pronunciation Studio (100% Free Offline) ---

    fun openPhonicsStudio(mode: PhonicsMode = PhonicsMode.INDONESIAN_SYLLABLES) {
        speaker.stop()
        val kelas = _homeState.value.selectedKelas.coerceIn(1, 6)
        val deck = PhonicsEngine.generateDeck(mode = mode, kelas = kelas, count = 6)
        _phonicsState.value = PhonicsUiState(
            mode = mode,
            cards = deck,
            currentIndex = 0,
            statusMessage = if (mode == PhonicsMode.INDONESIAN_SYLLABLES) {
                "Ketuk tiap suku kata untuk mendengar, lalu ucapkan dengan jelas!"
            } else {
                "Dengarkan cara bacanya dalam bahasa Inggris, lalu tirukan!"
            }
        )
        _homeState.update { it.copy(screen = AppScreen.PHONICS) }
    }

    fun switchPhonicsMode(mode: PhonicsMode) {
        if (_phonicsState.value.mode == mode && !_phonicsState.value.isComplete) return
        openPhonicsStudio(mode)
    }

    fun speakPhonicsWord(slow: Boolean = false) {
        val card = _phonicsState.value.currentCard ?: return
        speaker.speak(SpeechUnits.phonicsWord(card, slow))
    }

    fun speakPhonicsSentence() {
        val card = _phonicsState.value.currentCard ?: return
        speaker.speak(SpeechUnits.phonicsSentence(card))
    }

    fun speakPhonicsSyllable(syllable: String) {
        val card = _phonicsState.value.currentCard ?: return
        speaker.speak(SpeechUnits.phonicsSyllable(card, syllable))
    }

    fun onPhonicsListeningChanged(listening: Boolean, message: String? = null) {
        _phonicsState.update { state ->
            state.copy(
                isListening = listening,
                statusMessage = message ?: if (listening) "Sedang mendengarkan... Ucapkan sekarang!" else state.statusMessage
            )
        }
    }

    fun onPhonicsSpeechResult(candidates: List<String>) {
        val state = _phonicsState.value
        val card = state.currentCard ?: return
        val (matched, score) = PhonicsEngine.evaluateSpokenMatch(card.word, candidates)
        val spoken = candidates.firstOrNull().orEmpty()
        _phonicsState.update {
            it.copy(
                isListening = false,
                recognizedText = spoken,
                matchScore = score,
                isMatched = matched,
                statusMessage = if (matched) {
                    "Masyaallah, tepat! Lafalmu cocok ($score%). Lanjut ke kata berikutnya!"
                } else {
                    "Terdengar \"$spoken\" ($score%). Coba dengar versi pelan lalu ucapkan lagi."
                }
            )
        }
    }

    fun markPhonicsSelfPracticed() {
        _phonicsState.update {
            it.copy(
                isListening = false,
                isMatched = true,
                matchScore = 100,
                statusMessage = "Bagus! Kamu sudah berlatih mengucapkan kata ini dengan jelas."
            )
        }
    }

    fun nextPhonicsCard() {
        speaker.stop()
        val state = _phonicsState.value
        val nextIndex = state.currentIndex + 1
        val newCompleted = state.completedCount + if (state.isMatched) 1 else 0
        if (nextIndex < state.cards.size) {
            _phonicsState.update {
                it.copy(
                    currentIndex = nextIndex,
                    isListening = false,
                    recognizedText = "",
                    matchScore = 0,
                    isMatched = false,
                    completedCount = newCompleted,
                    statusMessage = if (it.mode == PhonicsMode.INDONESIAN_SYLLABLES) {
                        "Ketuk tiap suku kata untuk mendengar, lalu ucapkan dengan jelas!"
                    } else {
                        "Dengarkan cara bacanya dalam bahasa Inggris, lalu tirukan!"
                    }
                )
            }
        } else {
            val childId = _homeState.value.activeChildId
            viewModelScope.launch {
                repository.awardBonusStars(childId, 2)
                pushChildAndHouseholdInBackground(childId)
            }
            _phonicsState.update {
                it.copy(
                    isListening = false,
                    completedCount = newCompleted,
                    isComplete = true,
                    statusMessage = "Alhamdulillah! Kamu sudah menyelesaikan sesi latihan eja dan lafal."
                )
            }
        }
    }

    fun replayPhonics() {
        openPhonicsStudio(_phonicsState.value.mode)
    }

    // --- Phase 3: Parent Area (PIN Gate + CP Dashboard + Upcoming Topics) ---

    fun openParentArea() {
        speaker.stop()
        returnToParentAfterActivity = false
        returnToParentAfterGradePicker = false
        val hasPin = !_homeState.value.parentPinHash.isNullOrBlank()
        _parentState.update {
            it.copy(
                pinMode = if (hasPin) ParentPinMode.UNLOCK else ParentPinMode.CREATE_FIRST,
                pinInput = "",
                pendingNewPin = "",
                pinError = null,
                selectedTab = 0
            )
        }
        if (hasPin) refreshPinLockState()
        _homeState.update { it.copy(screen = AppScreen.PARENT_PIN_GATE) }
    }

    fun selectParentTab(tab: Int) {
        _parentState.update { it.copy(selectedTab = tab.coerceIn(0, 2)) }
    }

    fun startChangeParentPin() {
        _parentState.update {
            it.copy(
                pinMode = ParentPinMode.CREATE_FIRST,
                pinInput = "",
                pendingNewPin = "",
                pinError = null
            )
        }
        _homeState.update { it.copy(screen = AppScreen.PARENT_PIN_GATE) }
    }

    fun openForgotPinChallenge() {
        val (prompt, expected) = newRecoveryChallenge()
        _parentState.update {
            it.copy(
                pinMode = ParentPinMode.FORGOT_CHALLENGE,
                pinInput = "",
                pinError = null,
                recoveryPrompt = prompt,
                recoveryExpected = expected
            )
        }
        refreshPinLockState()
    }

    /** Random 2-digit × 2-digit product: a new one per attempt, so answers can't be memorised. */
    private fun newRecoveryChallenge(): Pair<String, String> {
        val a = kotlin.random.Random.nextInt(23, 50)
        val b = kotlin.random.Random.nextInt(13, 20)
        return "$a × $b = ?" to (a * b).toString()
    }

    fun cancelForgotPinChallenge() {
        _parentState.update {
            it.copy(
                pinMode = ParentPinMode.UNLOCK,
                pinInput = "",
                pinError = null
            )
        }
    }

    fun appendParentPinDigit(digit: String) {
        val state = _parentState.value
        if (state.pinLockRemainingSeconds > 0 &&
            (state.pinMode == ParentPinMode.UNLOCK || state.pinMode == ParentPinMode.FORGOT_CHALLENGE)
        ) return
        val maxLen = if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) 4 else 4
        if (state.pinInput.length >= maxLen) return
        val updated = state.pinInput + digit
        _parentState.update { it.copy(pinInput = updated, pinError = null) }

        if (state.pinMode != ParentPinMode.FORGOT_CHALLENGE && updated.length == 4) {
            handleCompletedFourDigitPin(updated)
        }
    }

    fun backspaceParentPin() {
        _parentState.update { it.copy(pinInput = it.pinInput.dropLast(1), pinError = null) }
    }

    fun clearParentPinInput() {
        _parentState.update { it.copy(pinInput = "", pinError = null) }
    }

    fun submitForgotChallengeAnswer() {
        val state = _parentState.value
        if (state.pinLockRemainingSeconds > 0) return
        if (state.pinInput.trim() == state.recoveryExpected) {
            savePinLockout(PinSecurity.LockoutState())
            viewModelScope.launch {
                repository.clearParentPin()
                _parentState.update {
                    it.copy(
                        pinMode = ParentPinMode.CREATE_FIRST,
                        pinInput = "",
                        pendingNewPin = "",
                        pinError = null
                    )
                }
            }
        } else {
            // Wrong answers share the PIN lockout, and each attempt gets a fresh question.
            savePinLockout(PinSecurity.registerFailure(loadPinLockout(), System.currentTimeMillis()))
            val (prompt, expected) = newRecoveryChallenge()
            _parentState.update {
                it.copy(
                    pinInput = "",
                    pinError = "Jawaban belum tepat. Silakan hitung kembali.",
                    recoveryPrompt = prompt,
                    recoveryExpected = expected
                )
            }
            refreshPinLockState()
        }
    }

    private var pinLockJob: Job? = null

    private fun loadPinLockout() = PinSecurity.LockoutState(
        failedAttempts = audioPrefs.getInt(PIN_FAILED_KEY, 0),
        lockedUntilMillis = audioPrefs.getLong(PIN_LOCKED_UNTIL_KEY, 0L)
    )

    private fun savePinLockout(state: PinSecurity.LockoutState) {
        audioPrefs.edit()
            .putInt(PIN_FAILED_KEY, state.failedAttempts)
            .putLong(PIN_LOCKED_UNTIL_KEY, state.lockedUntilMillis)
            .apply()
    }

    private fun formatPinWait(seconds: Int): String =
        if (seconds < 60) "$seconds detik" else "${seconds / 60} menit ${seconds % 60} detik"

    /** Syncs the PIN gate with the persisted lockout and ticks the countdown once per second. */
    private fun refreshPinLockState() {
        pinLockJob?.cancel()
        val lockout = loadPinLockout()
        val remainingMs = PinSecurity.remainingLockMillis(lockout, System.currentTimeMillis())
        if (remainingMs <= 0L) {
            _parentState.update {
                if (it.pinLockRemainingSeconds > 0) it.copy(pinLockRemainingSeconds = 0, pinError = null)
                else it
            }
            return
        }
        pinLockJob = viewModelScope.launch {
            while (true) {
                val left = PinSecurity.remainingLockMillis(loadPinLockout(), System.currentTimeMillis())
                if (left <= 0L) {
                    _parentState.update { it.copy(pinLockRemainingSeconds = 0, pinError = null) }
                    break
                }
                val seconds = ((left + 999L) / 1000L).toInt()
                _parentState.update {
                    it.copy(
                        pinInput = "",
                        pinLockRemainingSeconds = seconds,
                        pinError = "Coba lagi dalam ${formatPinWait(seconds)}"
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun handleCompletedFourDigitPin(pin: String) {
        val state = _parentState.value
        when (state.pinMode) {
            ParentPinMode.CREATE_FIRST -> {
                _parentState.update {
                    it.copy(
                        pinMode = ParentPinMode.CONFIRM_NEW,
                        pendingNewPin = pin,
                        pinInput = "",
                        pinError = null
                    )
                }
            }
            ParentPinMode.CONFIRM_NEW -> {
                if (pin == state.pendingNewPin) {
                    viewModelScope.launch {
                        repository.saveParentPin(pin)
                        openParentDashboardUnlocked()
                    }
                } else {
                    _parentState.update {
                        it.copy(
                            pinMode = ParentPinMode.CREATE_FIRST,
                            pendingNewPin = "",
                            pinInput = "",
                            pinError = "PIN kedua belum sama. Silakan buat ulang 4 angka."
                        )
                    }
                }
            }
            ParentPinMode.UNLOCK -> {
                if (PinSecurity.remainingLockMillis(loadPinLockout(), System.currentTimeMillis()) > 0L) {
                    refreshPinLockState()
                    return
                }
                val storedHash = _homeState.value.parentPinHash
                viewModelScope.launch {
                    // PBKDF2 is intentionally slow: keep it off the main thread.
                    val ok = withContext(Dispatchers.Default) { PinSecurity.verifyPin(pin, storedHash) }
                    if (ok) {
                        savePinLockout(PinSecurity.LockoutState())
                        if (PinSecurity.isLegacyHash(storedHash)) {
                            withContext(Dispatchers.Default) { repository.saveParentPin(pin) }
                        }
                        openParentDashboardUnlocked()
                    } else {
                        val next = PinSecurity.registerFailure(loadPinLockout(), System.currentTimeMillis())
                        savePinLockout(next)
                        _parentState.update {
                            it.copy(pinInput = "", pinError = "PIN belum tepat. Silakan coba lagi.")
                        }
                        refreshPinLockState()
                    }
                }
            }
            ParentPinMode.FORGOT_CHALLENGE -> Unit
        }
    }

    fun togglePaiParentApproved(approved: Boolean) {
        viewModelScope.launch {
            repository.setPaiParentApproved(approved)
            pushChildAndHouseholdInBackground(_homeState.value.activeChildId)
        }
    }

    private fun openParentDashboardUnlocked() {
        val home = _homeState.value
        refreshAvailableVoices()
        _parentState.update { it.copy(pinInput = "", pendingNewPin = "", pinError = null) }
        _homeState.update {
            it.copy(screen = AppScreen.PARENT_DASHBOARD, arabicVoiceStatus = "")
        }
        refreshParentDashboardData(
            fase = home.activeFase,
            selectedKelas = home.selectedKelas,
            paiApproved = home.paiParentApproved,
            progressMap = home.progressByTopic,
            masteryMap = home.masteryBySkill,
            arabicEnabled = home.arabicEnabled,
            schoolType = home.schoolType,
            bainaYadaikEnabled = home.bainaYadaikEnabled,
            japaneseEnabled = home.japaneseEnabled
        )
    }

    private fun refreshParentDashboardData(
        fase: String,
        selectedKelas: Int,
        paiApproved: Boolean,
        progressMap: Map<String, TopicProgressEntity>,
        masteryMap: Map<String, SkillMasteryEntity>,
        arabicEnabled: Boolean = false,
        schoolType: String = SchoolType.UMUM.id,
        bainaYadaikEnabled: Boolean = false,
        japaneseEnabled: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val allCurricula = repository.loadAllCurriculaForFase(
                    fase = fase,
                    includePai = true,
                    includeArabic = arabicEnabled,
                    schoolType = schoolType,
                    includeBainaYadaik = bainaYadaikEnabled,
                    includeJapanese = japaneseEnabled
                )
                val summaries = mutableListOf<CpElementSummary>()
                val upcoming = mutableListOf<UpcomingTopicItem>()
                val paiReviewList = mutableListOf<UpcomingTopicItem>()

                for ((subject, curriculum) in allCurricula) {
                    val isHiddenUnapprovedPai = subject == SubjectKey.PAI && !paiApproved
                    for (element in curriculum.elements) {
                        if (subject == SubjectKey.PAI) {
                            element.topics.forEach { topic ->
                                paiReviewList.add(
                                    UpcomingTopicItem(
                                        subject = subject,
                                        elementId = element.id,
                                        elementName = element.name,
                                        topic = topic
                                    )
                                )
                            }
                        }

                        if (isHiddenUnapprovedPai) continue

                        val total = element.topics.size
                        val completed = element.topics.count { t ->
                            (progressMap[t.id]?.starsEarned ?: 0) >= 1
                        }
                        val skillMasteries = element.topics.flatMap { it.skills }
                            .mapNotNull { masteryMap[it.id]?.masteryPercent }
                        val avgMastery = if (skillMasteries.isNotEmpty()) {
                            skillMasteries.average().toInt()
                        } else null

                        summaries.add(
                            CpElementSummary(
                                subject = subject,
                                elementId = element.id,
                                elementName = element.name,
                                cpText = element.cpText,
                                cpSource = curriculum.source.cp,
                                completedTopics = completed,
                                totalTopics = total,
                                averageMasteryPercent = avgMastery
                            )
                        )

                        for (topic in element.topics) {
                            val isCompleted = (progressMap[topic.id]?.starsEarned ?: 0) >= 1
                            if (!isCompleted) {
                                upcoming.add(
                                    UpcomingTopicItem(
                                        subject = subject,
                                        elementId = element.id,
                                        elementName = element.name,
                                        topic = topic
                                    )
                                )
                            }
                        }
                    }
                }

                // Prioritize topics matching child's current kelas, then ascending syllabus order
                val sortedUpcoming = upcoming.sortedWith(
                    compareBy<UpcomingTopicItem>(
                        { if (it.topic.kelas == selectedKelas) 0 else 1 },
                        { it.topic.kelas },
                        { it.topic.order }
                    )
                )

                _parentState.update {
                    it.copy(
                        cpElementSummaries = summaries,
                        upcomingTopics = sortedUpcoming,
                        paiReviewTopics = paiReviewList
                    )
                }
            } catch (_: Exception) {
                // Keep existing state safely
            }
        }
    }

    fun launchTopicFromParent(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        elementName: String
    ) {
        returnToParentAfterActivity = true
        val fase = _homeState.value.activeFase
        if (subject.isAvailableIn(
                fase,
                _homeState.value.paiParentApproved,
                _homeState.value.arabicEnabled,
                _homeState.value.schoolType,
                _homeState.value.bainaYadaikEnabled,
                _homeState.value.japaneseEnabled
            )
        ) {
            _homeState.update { it.copy(activeSubject = subject) }
            loadCurriculum(subject, fase)
        }
        when (topic.primaryActivityType) {
            "read" -> startReadingLesson(subject, topic, elementId, fase)
            "scenario" -> startScenarioLesson(subject, topic, elementId, fase)
            "create", "reflect" -> startCreateLesson(subject, topic, elementId, fase)
            else -> startDrillPractice(subject, topic, elementId, elementName, fase)
        }
    }

    // --- Helpers ---

    private fun evaluateItemAnswer(item: PracticeItem, state: PracticeUiState): Boolean {
        return when (item.type) {
            "mcq" -> state.selectedMcqOption?.trim() == item.answer.trim()
            "input" -> AnswerNormalizer.isEquivalent(state.inputText, item.answer)
            "order" -> state.orderedSelection.joinToString(",") == item.answer.trim()
            "match" -> {
                val expectedPairs = item.answer.split("|").associate { pair ->
                    val parts = pair.split("=")
                    parts[0].trim() to parts.getOrElse(1) { "" }.trim()
                }
                state.matchPairs == expectedPairs
            }
            else -> false
        }
    }

    private fun extractShuffledRightOptions(item: PracticeItem): List<String> {
        if (item.type != "match") return emptyList()
        val rights = item.options.mapNotNull { entry -> entry.split("=").getOrNull(1)?.trim() }
        return if (rights.size >= 2) rights.drop(1) + rights.first() else rights
    }

    override fun onCleared() {
        super.onCleared()
        stopCloudSyncBeforeSignOut()
        speaker.shutdown()
    }
}

private data class HouseholdSnapshot(
    val profile: LearnerProfileEntity?,
    val children: List<ChildProfileEntity>,
    val activeChild: ChildProfileEntity?,
    val progressList: List<TopicProgressEntity>,
    val masteryList: List<SkillMasteryEntity>,
    val portfolio: List<PortfolioEntryEntity>,
    val mistakes: List<MistakeItemEntity> = emptyList(),
    val dailyLogs: List<DailyMissionLogEntity> = emptyList()
)
