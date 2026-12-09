package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.NusantaraSticker
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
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
import com.example.data.update.AppUpdateManager
import com.example.data.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    LOADING,
    GRADE_PICKER,
    HOME,
    PRACTICE,
    READING,
    SCENARIO,
    CREATE_REFLECT,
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

data class ParentUiState(
    val pinMode: ParentPinMode = ParentPinMode.CREATE_FIRST,
    val pinInput: String = "",
    val pendingNewPin: String = "",
    val pinError: String? = null,
    val recoveryPrompt: String = "17 × 6 = ?",
    val recoveryExpected: String = "102",
    val cpElementSummaries: List<CpElementSummary> = emptyList(),
    val upcomingTopics: List<UpcomingTopicItem> = emptyList(),
    val paiReviewTopics: List<UpcomingTopicItem> = emptyList()
)

data class HomeUiState(
    val screen: AppScreen = AppScreen.LOADING,
    val selectedKelas: Int = 0,
    val activeFase: String = "A",
    val activeSubject: SubjectKey = SubjectKey.MATEMATIKA,
    val totalStars: Int = 0,
    val totalStickers: Int = 0,
    val curriculum: FaseCurriculum? = null,
    val selectedElementId: String? = null,
    val progressByTopic: Map<String, TopicProgressEntity> = emptyMap(),
    val masteryBySkill: Map<String, SkillMasteryEntity> = emptyMap(),
    val portfolioEntries: List<PortfolioEntryEntity> = emptyList(),
    val subjectProgressMap: Map<SubjectKey, Pair<Int, Int>> = emptyMap(),
    val parentPinHash: String? = null,
    val paiParentApproved: Boolean = false,
    val autoUpdateEnabled: Boolean = true,
    val updateManifestUrl: String = "",
    val contentVersion: Int = 1,
    val lastUpdateCheckAt: Long = 0L,
    val updateStatus: UpdateCheckResult = UpdateCheckResult.Idle,
    val errorMessage: String? = null
)

data class PracticeUiState(
    val subject: SubjectKey = SubjectKey.MATEMATIKA,
    val topic: CurriculumTopic? = null,
    val elementId: String = "",
    val elementName: String = "",
    val fase: String = "A",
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
    val earnedSticker: NusantaraSticker? = null,
    val earnedStars: Int = 0
) {
    val currentItem: PracticeItem?
        get() = items.getOrNull(currentIndex)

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
    val earnedSticker: NusantaraSticker? = null
) {
    val currentQuestion: PracticeItem?
        get() = lesson?.questions?.getOrNull(currentIndex)
}

data class ScenarioUiState(
    val topic: CurriculumTopic? = null,
    val elementId: String = "",
    val fase: String = "A",
    val lesson: ScenarioLesson? = null,
    val currentStepIndex: Int = 0,
    val selectedChoice: ScenarioChoice? = null,
    val isComplete: Boolean = false,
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
    val earnedSticker: NusantaraSticker? = null
)

class HahoViewModel(application: Application) : AndroidViewModel(application) {
    private val database = HahoDatabase.getInstance(application)
    val repository = CurriculumRepository(application, database.hahoDao())
    private val updateManager = AppUpdateManager(application)
    private val speaker = IndonesianTtsSpeaker(application)

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _practiceState = MutableStateFlow(PracticeUiState())
    val practiceState: StateFlow<PracticeUiState> = _practiceState.asStateFlow()

    private val _readingState = MutableStateFlow(ReadingUiState())
    val readingState: StateFlow<ReadingUiState> = _readingState.asStateFlow()

    private val _scenarioState = MutableStateFlow(ScenarioUiState())
    val scenarioState: StateFlow<ScenarioUiState> = _scenarioState.asStateFlow()

    private val _createState = MutableStateFlow(CreateReflectUiState())
    val createState: StateFlow<CreateReflectUiState> = _createState.asStateFlow()

    private val _parentState = MutableStateFlow(ParentUiState())
    val parentState: StateFlow<ParentUiState> = _parentState.asStateFlow()

    private var loadedKey: String? = null
    private var hasRunStartupUpdateCheck = false

    init {
        viewModelScope.launch {
            combine(
                repository.profileFlow,
                repository.progressFlow,
                repository.skillMasteryFlow,
                repository.portfolioFlow
            ) { profile, progressList, masteryList, portfolio ->
                Quadruple(profile, progressList, masteryList, portfolio)
            }.collect { (profile, progressList, masteryList, portfolio) ->
                val kelas = profile?.selectedKelas ?: 0
                val fase = CurriculumRepository.kelasToFase(if (kelas in 1..6) kelas else 1)
                val progressMap = progressList.associateBy { it.topicId }
                val masteryMap = masteryList.associateBy { it.skillId }

                val currentScreen = _homeState.value.screen
                val inActivity = currentScreen == AppScreen.PRACTICE ||
                    currentScreen == AppScreen.READING ||
                    currentScreen == AppScreen.SCENARIO ||
                    currentScreen == AppScreen.CREATE_REFLECT ||
                    currentScreen == AppScreen.PARENT_PIN_GATE ||
                    currentScreen == AppScreen.PARENT_DASHBOARD

                val nextScreen = when {
                    inActivity -> currentScreen
                    kelas !in 1..6 -> AppScreen.GRADE_PICKER
                    currentScreen == AppScreen.GRADE_PICKER -> AppScreen.GRADE_PICKER
                    else -> AppScreen.HOME
                }

                val paiApproved = profile?.paiParentApproved ?: false
                val autoUpdate = profile?.autoUpdateEnabled ?: true
                val manifestUrl = profile?.updateManifestUrl.orEmpty()
                val contentVer = profile?.contentVersion ?: 1
                val lastCheck = profile?.lastUpdateCheckAt ?: 0L

                val effectiveSubject = if (_homeState.value.activeSubject.isAvailableIn(fase, paiApproved)) {
                    _homeState.value.activeSubject
                } else {
                    SubjectKey.MATEMATIKA
                }

                _homeState.update { state ->
                    state.copy(
                        screen = nextScreen,
                        selectedKelas = kelas,
                        activeFase = fase,
                        activeSubject = effectiveSubject,
                        totalStars = profile?.totalStars ?: 0,
                        totalStickers = profile?.totalStickers ?: 0,
                        progressByTopic = progressMap,
                        masteryBySkill = masteryMap,
                        portfolioEntries = portfolio,
                        parentPinHash = profile?.parentPinHash,
                        paiParentApproved = paiApproved,
                        autoUpdateEnabled = autoUpdate,
                        updateManifestUrl = manifestUrl,
                        contentVersion = contentVer,
                        lastUpdateCheckAt = lastCheck
                    )
                }

                if (kelas in 1..6) {
                    refreshSubjectProgressCounts(fase, paiApproved, progressMap)
                }

                if (currentScreen == AppScreen.PARENT_DASHBOARD && kelas in 1..6) {
                    refreshParentDashboardData(fase, kelas, paiApproved, progressMap, masteryMap)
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
        paiApproved: Boolean,
        progressMap: Map<String, TopicProgressEntity>
    ) {
        viewModelScope.launch {
            try {
                val all = repository.loadAllCurriculaForFase(fase, includePai = paiApproved)
                val counts = linkedMapOf<SubjectKey, Pair<Int, Int>>()
                for ((subj, cur) in all) {
                    val topics = cur.elements.flatMap { it.topics }
                    val done = topics.count { (progressMap[it.id]?.starsEarned ?: 0) >= 1 }
                    counts[subj] = done to topics.size
                }
                _homeState.update { it.copy(subjectProgressMap = counts) }
            } catch (_: Exception) {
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
                        message = "Materi dikembalikan ke paket bawaan offline (v1)."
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
                    repository.recordUpdateCheck()
                }
                else -> Unit
            }
            _homeState.update { it.copy(updateStatus = result) }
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

    fun selectKelas(kelas: Int) {
        viewModelScope.launch {
            repository.saveSelectedKelas(kelas)
            val fase = CurriculumRepository.kelasToFase(kelas)
            val paiApproved = _homeState.value.paiParentApproved
            val currentSubj = _homeState.value.activeSubject
            val subject = if (currentSubj.isAvailableIn(fase, paiApproved)) {
                currentSubj
            } else {
                SubjectKey.MATEMATIKA
            }
            loadCurriculum(subject, fase)
            _homeState.update {
                it.copy(
                    screen = AppScreen.HOME,
                    selectedKelas = kelas,
                    activeFase = fase,
                    activeSubject = subject
                )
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
        _homeState.update { it.copy(screen = AppScreen.GRADE_PICKER) }
    }

    fun cancelGradePickerIfReady() {
        if (_homeState.value.selectedKelas in 1..6) {
            _homeState.update { it.copy(screen = AppScreen.HOME) }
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
        when (topic.primaryActivityType) {
            "read" -> startReadingLesson(subject, topic, elementId, fase)
            "scenario" -> startScenarioLesson(subject, topic, elementId, fase)
            "create", "reflect" -> startCreateLesson(subject, topic, elementId, fase)
            else -> startDrillPractice(subject, topic, elementId, elementName, fase)
        }
    }

    // --- Engine 1: Mastery Drill Engine ---

    private fun startDrillPractice(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        elementName: String,
        fase: String
    ) {
        viewModelScope.launch {
            val items = repository.loadTopicItems(subject.id, topic.itemsFile)
            if (items.isEmpty()) return@launch
            val firstItem = items.first()
            val skillId = topic.skills.firstOrNull()?.id.orEmpty()
            val currentMastery = _homeState.value.masteryBySkill[skillId]?.masteryPercent ?: 0

            _practiceState.value = PracticeUiState(
                subject = subject,
                topic = topic,
                elementId = elementId,
                elementName = elementName,
                fase = fase,
                items = items,
                originalItemCount = items.size,
                currentIndex = 0,
                latestMasteryPercent = currentMastery,
                shuffledRightOptions = extractShuffledRightOptions(firstItem)
            )
            _homeState.update { it.copy(screen = AppScreen.PRACTICE) }
            if (fase == "A") {
                speaker.speak(firstItem.audioText, useEnglish = subject == SubjectKey.BINGGRIS)
            }
        }
    }

    fun exitActivity() {
        speaker.stop()
        _homeState.update { it.copy(screen = AppScreen.HOME) }
    }

    fun speakCurrentPrompt() {
        val state = _practiceState.value
        val item = state.currentItem ?: return
        speaker.speak(item.audioText, useEnglish = state.subject == SubjectKey.BINGGRIS)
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

        _practiceState.update {
            it.copy(
                items = updatedItems,
                retryQueuedIds = updatedRetryIds,
                isSubmitted = true,
                isCurrentCorrect = isCorrect,
                firstPassCorrectCount = it.firstPassCorrectCount + if (isCorrect && isFirstPass) 1 else 0
            )
        }

        viewModelScope.launch {
            val newMastery = repository.recordSkillAttempt(
                skillId = item.skillId,
                subject = state.subject.id,
                fase = state.fase,
                isCorrect = isCorrect
            )
            _practiceState.update { it.copy(latestMasteryPercent = newMastery) }
        }

        if (state.fase == "A") {
            val spoken = if (isCorrect) "Hebat sekali! ${item.explanation}" else item.explanation
            speaker.speak(spoken)
        }
    }

    fun continueToNextItem() {
        speaker.stop()
        val state = _practiceState.value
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
            if (state.fase == "A") {
                speaker.speak(nextItem.audioText, useEnglish = state.subject == SubjectKey.BINGGRIS)
            }
        } else {
            finishDrillSession()
        }
    }

    private fun finishDrillSession() {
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
            val newSticker = repository.recordTopicCompletion(
                subject = state.subject.id,
                topicId = topic.id,
                fase = state.fase,
                elementId = state.elementId,
                correctCount = state.firstPassCorrectCount,
                totalQuestions = total
            )
            _practiceState.update {
                it.copy(
                    isSessionComplete = true,
                    earnedSticker = newSticker,
                    earnedStars = stars
                )
            }
        }
    }

    fun replayCurrentTopic() {
        val state = _practiceState.value
        val topic = state.topic ?: return
        startDrillPractice(state.subject, topic, state.elementId, state.elementName, state.fase)
    }

    // --- Engine 2: Reading Engine (Bahasa Indonesia & Bahasa Inggris) ---

    private fun startReadingLesson(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        fase: String
    ) {
        viewModelScope.launch {
            val lesson = repository.loadReadingLesson(subject.id, topic.itemsFile)
            _readingState.value = ReadingUiState(
                subject = subject,
                topic = topic,
                elementId = elementId,
                fase = fase,
                lesson = lesson
            )
            _homeState.update { it.copy(screen = AppScreen.READING) }
            if (fase == "A") {
                speaker.speak(lesson.audioText, useEnglish = subject == SubjectKey.BINGGRIS)
            }
        }
    }

    fun speakReadingPassage() {
        val state = _readingState.value
        val text = state.lesson?.audioText ?: return
        speaker.speak(text, useEnglish = state.subject == SubjectKey.BINGGRIS)
    }

    fun speakReadingQuestion() {
        val state = _readingState.value
        val text = state.currentQuestion?.audioText ?: return
        speaker.speak(text, useEnglish = state.subject == SubjectKey.BINGGRIS)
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

        _readingState.update {
            it.copy(
                isSubmitted = true,
                isCurrentCorrect = isCorrect,
                correctCount = it.correctCount + if (isCorrect) 1 else 0
            )
        }
        viewModelScope.launch {
            repository.recordSkillAttempt(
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
                val sticker = repository.recordTopicCompletion(
                    subject = state.subject.id,
                    topicId = topic.id,
                    fase = state.fase,
                    elementId = state.elementId,
                    correctCount = state.correctCount,
                    totalQuestions = total
                )
                _readingState.update {
                    it.copy(
                        isSessionComplete = true,
                        earnedStars = stars,
                        earnedSticker = sticker
                    )
                }
            }
        }
    }

    fun replayReading() {
        val state = _readingState.value
        val topic = state.topic ?: return
        startReadingLesson(state.subject, topic, state.elementId, state.fase)
    }

    // --- Engine 3: Pancasila Unscored Scenario Engine ---

    private fun startScenarioLesson(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        fase: String
    ) {
        viewModelScope.launch {
            val lesson = repository.loadScenarioLesson(subject.id, topic.itemsFile)
            _scenarioState.value = ScenarioUiState(
                topic = topic,
                elementId = elementId,
                fase = fase,
                lesson = lesson
            )
            _homeState.update { it.copy(screen = AppScreen.SCENARIO) }
            if (fase == "A") {
                lesson.steps.firstOrNull()?.let { speaker.speak(it.audioText) }
            }
        }
    }

    fun speakScenarioStory() {
        val step = _scenarioState.value.currentStep ?: return
        speaker.speak(step.audioText)
    }

    fun selectScenarioChoice(choice: ScenarioChoice) {
        _scenarioState.update { it.copy(selectedChoice = choice) }
        if (_scenarioState.value.fase == "A") {
            speaker.speak("${choice.outcome} ${choice.valueNote}")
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
            if (state.fase == "A") {
                speaker.speak(lesson.steps[nextIdx].audioText)
            }
        } else {
            val topic = state.topic ?: return
            viewModelScope.launch {
                val sticker = repository.recordTopicCompletion(
                    subject = SubjectKey.PANCASILA.id,
                    topicId = topic.id,
                    fase = state.fase,
                    elementId = state.elementId,
                    correctCount = lesson.steps.size,
                    totalQuestions = lesson.steps.size,
                    unscoredCompletion = true
                )
                _scenarioState.update {
                    it.copy(isComplete = true, earnedSticker = sticker)
                }
            }
        }
    }

    fun replayScenario() {
        val state = _scenarioState.value
        val topic = state.topic ?: return
        startScenarioLesson(SubjectKey.PANCASILA, topic, state.elementId, state.fase)
    }

    // --- Engine 4: Seni Rupa Create + Reflect Engine ---

    private fun startCreateLesson(
        subject: SubjectKey,
        topic: CurriculumTopic,
        elementId: String,
        fase: String
    ) {
        viewModelScope.launch {
            val lesson = repository.loadCreateLesson(subject.id, topic.itemsFile)
            _createState.value = CreateReflectUiState(
                topic = topic,
                elementId = elementId,
                fase = fase,
                lesson = lesson,
                selectedReflectionTag = lesson.reflectionTags.firstOrNull().orEmpty()
            )
            _homeState.update { it.copy(screen = AppScreen.CREATE_REFLECT) }
            if (fase == "A") {
                speaker.speak(lesson.audioText)
            }
        }
    }

    fun speakCreatePrompt() {
        val lesson = _createState.value.lesson ?: return
        speaker.speak(lesson.audioText)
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
            val sticker = repository.savePortfolioArtwork(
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
            _createState.update {
                it.copy(isSaved = true, earnedSticker = sticker)
            }
        }
    }

    // --- Phase 3: Parent Area (PIN Gate + CP Dashboard + Upcoming Topics) ---

    fun openParentArea() {
        speaker.stop()
        val hasPin = !_homeState.value.parentPinHash.isNullOrBlank()
        _parentState.update {
            it.copy(
                pinMode = if (hasPin) ParentPinMode.UNLOCK else ParentPinMode.CREATE_FIRST,
                pinInput = "",
                pendingNewPin = "",
                pinError = null
            )
        }
        _homeState.update { it.copy(screen = AppScreen.PARENT_PIN_GATE) }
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
        val challenges = listOf(
            "17 × 6 = ?" to "102",
            "14 × 8 = ?" to "112",
            "19 × 5 = ?" to "95",
            "16 × 7 = ?" to "112"
        )
        val picked = challenges[(System.currentTimeMillis() % challenges.size).toInt()]
        _parentState.update {
            it.copy(
                pinMode = ParentPinMode.FORGOT_CHALLENGE,
                pinInput = "",
                pinError = null,
                recoveryPrompt = picked.first,
                recoveryExpected = picked.second
            )
        }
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
        if (state.pinInput.trim() == state.recoveryExpected) {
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
            _parentState.update {
                it.copy(
                    pinInput = "",
                    pinError = "Jawaban belum tepat. Silakan hitung kembali ya."
                )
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
                            pinError = "PIN kedua tidak cocok. Silakan buat ulang 4 angka."
                        )
                    }
                }
            }
            ParentPinMode.UNLOCK -> {
                val storedHash = _homeState.value.parentPinHash
                if (com.example.data.local.PinSecurity.verifyPin(pin, storedHash)) {
                    openParentDashboardUnlocked()
                } else {
                    _parentState.update {
                        it.copy(
                            pinInput = "",
                            pinError = "PIN kurang tepat, coba lagi ya."
                        )
                    }
                }
            }
            ParentPinMode.FORGOT_CHALLENGE -> Unit
        }
    }

    fun togglePaiParentApproved(approved: Boolean) {
        viewModelScope.launch {
            repository.setPaiParentApproved(approved)
        }
    }

    private fun openParentDashboardUnlocked() {
        val home = _homeState.value
        _parentState.update { it.copy(pinInput = "", pendingNewPin = "", pinError = null) }
        _homeState.update { it.copy(screen = AppScreen.PARENT_DASHBOARD) }
        refreshParentDashboardData(
            fase = home.activeFase,
            selectedKelas = home.selectedKelas,
            paiApproved = home.paiParentApproved,
            progressMap = home.progressByTopic,
            masteryMap = home.masteryBySkill
        )
    }

    private fun refreshParentDashboardData(
        fase: String,
        selectedKelas: Int,
        paiApproved: Boolean,
        progressMap: Map<String, TopicProgressEntity>,
        masteryMap: Map<String, SkillMasteryEntity>
    ) {
        viewModelScope.launch {
            try {
                val allCurricula = repository.loadAllCurriculaForFase(fase, includePai = true)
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
        val fase = _homeState.value.activeFase
        if (subject.isAvailableIn(fase, _homeState.value.paiParentApproved)) {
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
            "input" -> normalizeNumber(state.inputText) == normalizeNumber(item.answer)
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

    private fun normalizeNumber(raw: String): String =
        raw.trim().replace(".", "").replace(" ", "").lowercase()

    private fun extractShuffledRightOptions(item: PracticeItem): List<String> {
        if (item.type != "match") return emptyList()
        val rights = item.options.mapNotNull { entry -> entry.split("=").getOrNull(1)?.trim() }
        return if (rights.size >= 2) rights.drop(1) + rights.first() else rights
    }

    override fun onCleared() {
        super.onCleared()
        speaker.shutdown()
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
