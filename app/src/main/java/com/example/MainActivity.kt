package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.HahoDatabase
import com.example.data.update.ApkDownloadState
import com.example.data.update.AppUpdateManager
import com.example.ui.AppScreen
import com.example.ui.HahoViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.safeFirebaseAuthOrNull
import com.example.ui.auth.signOutGoogleAccount
import com.example.ui.components.HahoButton
import com.example.ui.components.PopUpBookOpeningOverlay
import com.example.ui.screens.CoPlayScreen
import com.example.ui.screens.CreateReflectScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.GradePickerScreen
import com.example.ui.components.PaperBuddy
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KidStudioScreen
import com.example.ui.screens.MengajiScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ParentPinGateScreen
import com.example.ui.screens.PhonicsScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.ScenarioScreen
import com.example.ui.screens.ScrapbookScreen
import com.example.ui.screens.ScreenTimeRestOverlay
import com.example.ui.screens.SpeakingPracticeScreen
import com.example.ui.screens.StoryCornerScreen
import com.example.ui.screens.TracingScreen
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.HahoLearnTheme
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PastelMint
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            HahoLearnTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth? = null) {
    val context = LocalContext.current
    val resolvedAuth = remember(context, auth) {
        auth ?: safeFirebaseAuthOrNull(context)
    }
    val authPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("haho_auth_prefs", Context.MODE_PRIVATE)
    }
    val currentUser by remember(resolvedAuth) {
        resolvedAuth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = resolvedAuth?.currentUser)
    var guestModeEnabled by remember {
        mutableStateOf(authPrefs.getBoolean("guest_mode_enabled", false))
    }
    var showAuthFromGuest by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            if (guestModeEnabled) {
                guestModeEnabled = false
                authPrefs.edit().putBoolean("guest_mode_enabled", false).apply()
            }
            showAuthFromGuest = false
        }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                HahoLearnApp(
                    currentUserId = user.uid,
                    userEmail = user.email,
                    userDisplayName = user.displayName,
                    onRequestGoogleSignIn = {},
                    onDidSignOut = {
                        guestModeEnabled = false
                        showAuthFromGuest = false
                        authPrefs.edit().putBoolean("guest_mode_enabled", false).apply()
                    }
                )
            }
        }

        !guestModeEnabled || showAuthFromGuest -> {
            AuthScreen(
                onAuthSuccess = {
                    guestModeEnabled = false
                    showAuthFromGuest = false
                    authPrefs.edit().putBoolean("guest_mode_enabled", false).apply()
                },
                onContinueWithoutLogin = {
                    guestModeEnabled = true
                    showAuthFromGuest = false
                    authPrefs.edit().putBoolean("guest_mode_enabled", true).apply()
                },
                showBackToLocal = showAuthFromGuest
            )
        }

        else -> {
            key("local_guest") {
                HahoLearnApp(
                    currentUserId = "",
                    userEmail = null,
                    userDisplayName = null,
                    onRequestGoogleSignIn = {
                        if (resolvedAuth != null) showAuthFromGuest = true
                    },
                    onDidSignOut = {}
                )
            }
        }
    }
}

@Composable
fun HahoLearnApp(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    onRequestGoogleSignIn: () -> Unit,
    onDidSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appUpdateManager = remember(context) { AppUpdateManager(context.applicationContext) }
    val sessionKey = currentUserId.ifBlank { "local_guest" }

    val viewModel: HahoViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val roomDb = HahoDatabase.getInstance(app)
                val curriculumRepo = CurriculumRepository(app, roomDb.hahoDao())
                val cloudSyncRepo = if (currentUserId.isNotBlank()) {
                    try {
                        val databaseId = app.getString(R.string.firestore_database_id)
                        CloudSyncRepository(FirebaseFirestore.getInstance(databaseId))
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
                val speaker = IndonesianTtsSpeaker(app)
                com.example.audio.ClaySoundEffects.init(app)
                val audioPrefs = app.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE)
                HahoViewModel(
                    repository = curriculumRepo,
                    cloudSyncRepository = cloudSyncRepo,
                    updateManager = appUpdateManager,
                    speaker = speaker,
                    audioPrefs = audioPrefs,
                    currentUserId = currentUserId,
                    currentUserEmail = userEmail,
                    currentUserDisplayName = userDisplayName,
                    susunBatikPrefs = app.getSharedPreferences(
                        com.example.ui.screens.SUSUN_BATIK_PREFS,
                        Context.MODE_PRIVATE
                    ),
                    congklakPrefs = app.getSharedPreferences(
                        com.example.ui.screens.CONGKLAK_PREFS,
                        Context.MODE_PRIVATE
                    ),
                    engklekPrefs = app.getSharedPreferences(
                        com.example.ui.screens.ENGKLEK_PREFS,
                        Context.MODE_PRIVATE
                    ),
                    layanganPrefs = app.getSharedPreferences(
                        com.example.ui.screens.LAYANGAN_PREFS,
                        Context.MODE_PRIVATE
                    ),
                    damdamanPrefs = app.getSharedPreferences(
                        com.example.ui.screens.DAMDAMAN_PREFS,
                        Context.MODE_PRIVATE
                    ),
                    kelerengPrefs = app.getSharedPreferences(
                        com.example.ui.screens.KELERENG_PREFS,
                        Context.MODE_PRIVATE
                    ),
                    bolaBekelPrefs = app.getSharedPreferences(
                        com.example.ui.screens.BOLA_BEKEL_PREFS,
                        Context.MODE_PRIVATE
                    )
                )
            }
        }
    )

    val launchSystemApkInstaller: (File) -> Unit = remember(context, appUpdateManager) {
        { apkFile ->
            try {
                context.startActivity(appUpdateManager.createInstallApkIntent(apkFile))
            } catch (e: Exception) {
                android.util.Log.w("HahoUpdate", "Cannot open APK installer", e)
                android.widget.Toast.makeText(
                    context,
                    "Pemasang aplikasi belum bisa dibuka di perangkat ini.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionReturned(onLaunchInstaller = launchSystemApkInstaller)
    }

    val startInAppApkUpdate: () -> Unit = remember(viewModel, appUpdateManager, unknownSourcesLauncher, context) {
        {
            viewModel.downloadAndInstallAppUpdate(
                onLaunchInstaller = launchSystemApkInstaller,
                onRequestInstallPermission = {
                    try {
                        unknownSourcesLauncher.launch(
                            appUpdateManager.createUnknownSourcesSettingsIntent()
                        )
                    } catch (e: Exception) {
                        android.util.Log.w("HahoUpdate", "Cannot open unknown sources settings", e)
                        android.widget.Toast.makeText(
                            context,
                            "Pengaturan izin pemasangan belum bisa dibuka otomatis.",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }
    }

    HahoAppContent(
        viewModel = viewModel,
        onRequestGoogleSignIn = onRequestGoogleSignIn,
        onDidSignOut = onDidSignOut,
        startInAppApkUpdate = startInAppApkUpdate,
        showOpeningIntro = true
    )
}

/** Screen router for the app; split out of [HahoLearnApp] so tests can render it from a ViewModel. */
@Composable
internal fun HahoAppContent(
    viewModel: HahoViewModel,
    onRequestGoogleSignIn: () -> Unit,
    onDidSignOut: () -> Unit,
    startInAppApkUpdate: () -> Unit,
    showOpeningIntro: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val readingState by viewModel.readingState.collectAsStateWithLifecycle()
    val scenarioState by viewModel.scenarioState.collectAsStateWithLifecycle()
    val createState by viewModel.createState.collectAsStateWithLifecycle()
    val phonicsState by viewModel.phonicsState.collectAsStateWithLifecycle()
    val parentState by viewModel.parentState.collectAsStateWithLifecycle()
    var showBookOpening by remember { mutableStateOf(showOpeningIntro) }

    // Track foreground screen time every 15s during child-facing screens only.
    val isChildFacingScreen = homeState.screen != AppScreen.LOADING &&
        homeState.screen != AppScreen.GRADE_PICKER &&
        homeState.screen != AppScreen.PARENT_PIN_GATE &&
        homeState.screen != AppScreen.PARENT_DASHBOARD
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, isChildFacingScreen) {
        if (!isChildFacingScreen) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(15_000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                viewModel.recordScreenTimeTick(15)
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.example.ui.components.LocalArabicVoiceMissing provides homeState.arabicVoiceMissing
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (homeState.screen) {
            AppScreen.LOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ClayCreamCanvas)
                )
            }

            AppScreen.GRADE_PICKER -> {
                GradePickerScreen(
                    currentKelas = homeState.selectedKelas,
                    canCancel = homeState.selectedKelas in 1..6,
                    initialChildName = homeState.activeChildName,
                    onSelectKelas = viewModel::selectKelas,
                    onCompleteOnboarding = viewModel::completeInitialOnboarding,
                    onCancel = viewModel::cancelGradePickerIfReady
                )
            }

            AppScreen.HOME -> {
                com.example.ui.components.VoicePackFirstPrompt()
                HomeScreen(
                    state = homeState,
                    decodeStrokes = viewModel.repository::decodeStrokes,
                    onChangeGrade = viewModel::openGradePicker,
                    onOpenParentArea = viewModel::openParentArea,
                    onSelectSubject = viewModel::selectSubject,
                    onSelectElement = viewModel::selectElementFilter,
                    onToggleShowAllFase = viewModel::toggleShowAllFaseTopics,
                    onStartTopic = viewModel::startTopic,
                    onStartAdventureStop = viewModel::startAdventureStop,
                    onResumeLastTopic = viewModel::resumeLastLearnedTopic,
                    onDownloadAndInstallUpdate = startInAppApkUpdate,
                    onSpeakAdventureStory = viewModel::speakAdventureStory,
                    onStartSpacedReview = viewModel::startSpacedRepetitionReview,
                    onStartDailyMission = viewModel::startDailyMission,
                    onStartMistakeReview = viewModel::startMistakePocketReview,
                    onOpenFlashcards = viewModel::openFlashcards,
                    onOpenTracing = viewModel::openTracing,
                    onOpenSpeaking = viewModel::openSpeaking,
                    onOpenScrapbook = viewModel::openScrapbook,
                    onOpenCoPlay = viewModel::openCoPlay,
                    onOpenMengaji = viewModel::openMengaji,
                    onOpenStoryCorner = viewModel::openStoryCorner,
                    onOpenSusunBatik = viewModel::openSusunBatik,
                    onOpenSusunBatikCollection = { viewModel.openSusunBatik(startInCollection = true) },
                    onOpenCongklak = viewModel::openCongklak,
                    onOpenCongklakCollection = { viewModel.openCongklak(startInCollection = true) },
                    onOpenEngklek = viewModel::openEngklek,
                    onOpenEngklekCollection = { viewModel.openEngklek(startInCollection = true) },
                    onOpenLayangan = viewModel::openLayangan,
                    onOpenLayanganCollection = { viewModel.openLayangan(startInCollection = true) },
                    onOpenDamdaman = viewModel::openDamdaman,
                    onOpenDamdamanCollection = { viewModel.openDamdaman(startInCollection = true) },
                    onOpenKelereng = viewModel::openKelereng,
                    onOpenKelerengCollection = { viewModel.openKelereng(startInCollection = true) },
                    onOpenBolaBekel = viewModel::openBolaBekel,
                    onOpenBolaBekelCollection = { viewModel.openBolaBekel(startInCollection = true) },
                    onSpeakUiText = viewModel::speakUiText,
                    onLaunchPinnedTopic = viewModel::launchPinnedTopic,
                    onOpenPhonicsStudio = viewModel::openPhonicsStudio,
                    onSwitchChild = viewModel::switchChildProfile,
                    onCreateChild = viewModel::createChildProfile,
                    onDeleteChild = viewModel::deleteChildProfile,
                    onSelectPaperBuddy = viewModel::setActivePaperBuddy,
                    onOpenKidStudio = viewModel::openKidStudio,
                    onSelectHomeRoom = viewModel::selectHomeRoom
                )
            }

            AppScreen.PRACTICE -> {
                PracticeScreen(
                    state = practiceState,
                    onExit = viewModel::exitActivity,
                    onSpeakPrompt = viewModel::speakCurrentPrompt,
                    onSpeakText = viewModel::speakPracticeText,
                    onToggleHint = viewModel::toggleHint,
                    onSelectMcq = viewModel::selectMcqOption,
                    onAppendInput = viewModel::appendInputChar,
                    onBackspaceInput = viewModel::backspaceInput,
                    onClearInput = viewModel::clearInput,
                    onToggleOrder = viewModel::toggleOrderOption,
                    onResetOrder = viewModel::resetOrderSelection,
                    onSelectMatchLeft = viewModel::selectMatchLeft,
                    onSelectMatchRight = viewModel::selectMatchRight,
                    onSubmit = viewModel::submitAnswer,
                    onContinue = viewModel::continueToNextItem,
                    onReplay = viewModel::replayCurrentTopic,
                    onDismissLearnFirst = viewModel::dismissLearnFirst,
                    onOpenLearnFirst = viewModel::openLearnFirst,
                    onToggleScratchpad = viewModel::toggleScratchpad,
                    onSpeakStudyCard = viewModel::speakStudyCard,
                    onGoPrevious = viewModel::goToPreviousItem
                )
            }

            AppScreen.READING -> {
                ReadingScreen(
                    state = readingState,
                    onExit = viewModel::exitActivity,
                    onSpeakPassage = viewModel::speakReadingPassage,
                    onSpeakQuestion = viewModel::speakReadingQuestion,
                    onToggleHint = viewModel::toggleReadingHint,
                    onSelectOption = viewModel::selectReadingOption,
                    onSubmit = viewModel::submitReadingAnswer,
                    onContinue = viewModel::continueReadingQuestion,
                    onReplay = viewModel::replayReading
                )
            }

            AppScreen.SCENARIO -> {
                ScenarioScreen(
                    state = scenarioState,
                    onExit = viewModel::exitActivity,
                    onSpeakStory = viewModel::speakScenarioStory,
                    onSelectChoice = viewModel::selectScenarioChoice,
                    onTryAnotherChoice = viewModel::tryAnotherScenarioChoice,
                    onNextStep = viewModel::nextScenarioStep,
                    onReplay = viewModel::replayScenario
                )
            }

            AppScreen.CREATE_REFLECT -> {
                CreateReflectScreen(
                    state = createState,
                    onExit = viewModel::exitActivity,
                    onSpeakPrompt = viewModel::speakCreatePrompt,
                    onAddStroke = viewModel::addCanvasStroke,
                    onUndoStroke = viewModel::undoCanvasStroke,
                    onClearCanvas = viewModel::clearCanvasStrokes,
                    onGoToReflect = viewModel::goToReflectStep,
                    onBackToCanvas = viewModel::backToDrawingCanvas,
                    onSelectReflectionTag = viewModel::selectReflectionTag,
                    onUpdateReflectionNote = viewModel::updateReflectionNote,
                    onSaveToPortfolio = viewModel::savePortfolioArtwork
                )
            }

            AppScreen.PHONICS -> {
                PhonicsScreen(
                    state = phonicsState,
                    onExit = viewModel::exitActivity,
                    onSwitchMode = viewModel::switchPhonicsMode,
                    onSpeakWord = viewModel::speakPhonicsWord,
                    onSpeakSentence = viewModel::speakPhonicsSentence,
                    onSpeakSyllable = viewModel::speakPhonicsSyllable,
                    onListeningChanged = viewModel::onPhonicsListeningChanged,
                    onSpeechResult = viewModel::onPhonicsSpeechResult,
                    onMarkSelfPracticed = viewModel::markPhonicsSelfPracticed,
                    onNextCard = viewModel::nextPhonicsCard,
                    onReplay = viewModel::replayPhonics,
                    onSwitchToSpeaking = viewModel::openSpeaking
                )
            }

            AppScreen.FLASHCARDS -> {
                FlashcardScreen(
                    decks = homeState.flashcardDecks,
                    onExit = viewModel::exitActivity,
                    onSpeakCard = viewModel::speakFlashcard,
                    onDeckMastered = viewModel::onFlashcardDeckMastered
                )
            }

            AppScreen.TRACING -> {
                TracingScreen(
                    onExit = viewModel::exitActivity,
                    onSpeakCharacter = viewModel::speakTracingCharacter,
                    onTraceCompleted = viewModel::awardStudioStar
                )
            }

            AppScreen.SPEAKING -> {
                SpeakingPracticeScreen(
                    kelas = homeState.selectedKelas.coerceIn(1, 6),
                    arabicEnabled = homeState.arabicEnabled,
                    bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                    onExit = viewModel::exitActivity,
                    onSpeakModel = viewModel::speakSpeakingPhrase,
                    onCompletedTrack = viewModel::awardStudioStar,
                    onSwitchToPhonics = {
                        viewModel.openPhonicsStudio(com.example.data.PhonicsMode.INDONESIAN_SYLLABLES)
                    }
                )
            }

            AppScreen.SCRAPBOOK -> {
                ScrapbookScreen(
                    totalStars = homeState.totalStars,
                    selectedSceneId = homeState.scrapbookSceneId,
                    placements = homeState.scrapbookPlacements,
                    onSelectScene = viewModel::selectScrapbookScene,
                    onUpdatePlacements = viewModel::updateScrapbookPlacements,
                    onExit = viewModel::exitActivity
                )
            }

            AppScreen.COPLAY -> {
                CoPlayScreen(
                    childName = homeState.activeChildName,
                    onSpeakText = viewModel::speakCoPlayText,
                    onExit = viewModel::exitActivity
                )
            }

            AppScreen.MENGAJI -> {
                MengajiScreen(
                    passedPageIds = homeState.mengajiPassedPageIds,
                    juz30StageStars = homeState.juz30StageStars,
                    onExit = viewModel::exitActivity,
                    onSpeakText = viewModel::speakMengajiText,
                    onStopSpeech = viewModel::stopMengajiSpeech,
                    onMarkPagePassed = viewModel::markMengajiPagePassed,
                    onSaveJuz30StageResult = viewModel::recordJuz30StageResult
                )
            }

            AppScreen.STORY_CORNER -> {
                StoryCornerScreen(
                    readStoryIds = homeState.readStoryIds,
                    onExit = viewModel::exitActivity,
                    onSpeakText = { text -> viewModel.speakStoryText(text) },
                    onSpeakTextWithCallback = viewModel::speakStoryText,
                    onStopSpeech = viewModel::stopStorySpeech,
                    onStoryCompleted = viewModel::markStoryCompleted
                )
            }

            AppScreen.SUSUN_BATIK -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.SusunBatikHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.susunBatik.canStartRound,
                    onRoundStarted = viewModel::onSusunBatikRoundStarted,
                    startInCollection = homeState.susunBatikStartInCollection,
                    dailyLimitReached = homeState.susunBatik.limitReached
                )
            }

            AppScreen.CONGKLAK -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.CongklakHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.congklak.canStartRound,
                    onRoundStarted = viewModel::onCongklakRoundStarted,
                    startInCollection = homeState.congklakStartInCollection,
                    dailyLimitReached = homeState.congklak.limitReached
                )
            }

            AppScreen.ENGKLEK -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.EngklekHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.engklek.canStartRound,
                    onRoundStarted = viewModel::onEngklekRoundStarted,
                    startInCollection = homeState.engklekStartInCollection,
                    dailyLimitReached = homeState.engklek.limitReached
                )
            }

            AppScreen.LAYANGAN -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.LayanganHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.layangan.canStartRound,
                    onRoundStarted = viewModel::onLayanganRoundStarted,
                    startInCollection = homeState.layanganStartInCollection,
                    dailyLimitReached = homeState.layangan.limitReached
                )
            }

            AppScreen.DAMDAMAN -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.DamdamanHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.damdaman.canStartRound,
                    onRoundStarted = viewModel::onDamdamanRoundStarted,
                    startInCollection = homeState.damdamanStartInCollection,
                    dailyLimitReached = homeState.damdaman.limitReached
                )
            }

            AppScreen.KELERENG -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.KelerengHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.kelereng.canStartRound,
                    onRoundStarted = viewModel::onKelerengRoundStarted,
                    startInCollection = homeState.kelerengStartInCollection,
                    dailyLimitReached = homeState.kelereng.limitReached
                )
            }

            AppScreen.BOLA_BEKEL -> {
                val activeCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId
                com.example.ui.screens.BolaBekelHost(
                    childCloudKey = activeCloudKey,
                    onExit = viewModel::exitActivity,
                    canStartRound = homeState.bolaBekel.canStartRound,
                    onRoundStarted = viewModel::onBolaBekelRoundStarted,
                    startInCollection = homeState.bolaBekelStartInCollection,
                    dailyLimitReached = homeState.bolaBekel.limitReached
                )
            }

            AppScreen.KID_STUDIO -> {
                KidStudioScreen(
                    look = homeState.activeKidLook,
                    isActiveBuddy = homeState.activePaperBuddy == PaperBuddy.HAHO_KID,
                    childName = homeState.activeChildName,
                    onLookChange = viewModel::setKidLook,
                    onSpeak = viewModel::speakUiText,
                    onWear = viewModel::wearKid,
                    onExit = viewModel::exitActivity
                )
            }

            AppScreen.PARENT_PIN_GATE -> {
                ParentPinGateScreen(
                    state = parentState,
                    onExit = viewModel::exitActivity,
                    onAppendDigit = viewModel::appendParentPinDigit,
                    onBackspace = viewModel::backspaceParentPin,
                    onClear = viewModel::clearParentPinInput,
                    onOpenForgotChallenge = viewModel::openForgotPinChallenge,
                    onCancelForgotChallenge = viewModel::cancelForgotPinChallenge,
                    onSubmitRecoveryAnswer = viewModel::submitForgotChallengeAnswer
                )
            }

            AppScreen.PARENT_DASHBOARD -> {
                ParentDashboardScreen(
                    homeState = homeState,
                    parentState = parentState,
                    decodeStrokes = viewModel.repository::decodeStrokes,
                    onExitToChild = viewModel::exitActivity,
                    onChangePin = viewModel::startChangeParentPin,
                    onChangeGrade = viewModel::openGradePicker,
                    onSwitchChild = viewModel::switchChildProfile,
                    onCreateChild = viewModel::createChildProfile,
                    onDeleteChild = viewModel::deleteChildProfile,
                    onSelectPaperBuddy = viewModel::setActivePaperBuddy,
                    onOpenKidStudio = viewModel::openKidStudio,
                    onTogglePaiApproved = viewModel::togglePaiParentApproved,
                    onToggleArabic = viewModel::setArabicEnabled,
                    onToggleBainaYadaik = viewModel::setBainaYadaikEnabled,
                    onToggleJapanese = viewModel::setJapaneseEnabled,
                    onToggleMengaji = viewModel::setMengajiEnabled,
                    onToggleSusunBatik = viewModel::setSusunBatikEnabled,
                    onToggleCongklak = viewModel::setCongklakEnabled,
                    onToggleEngklek = viewModel::setEngklekEnabled,
                    onToggleLayangan = viewModel::setLayanganEnabled,
                    onToggleDamdaman = viewModel::setDamdamanEnabled,
                    onToggleKelereng = viewModel::setKelerengEnabled,
                    onToggleBolaBekel = viewModel::setBolaBekelEnabled,
                    onSelectSusunBatikLimit = viewModel::setSusunBatikDailyLimit,
                    onToggleMiniGameFreePlay = viewModel::setMiniGameFreePlay,
                    onSelectScreenTimeLimit = viewModel::setScreenTimeLimit,
                    onGrantScreenTimeBonus = { viewModel.grantScreenTimeBonus(15) },
                    onUnlockScreenTimeToday = viewModel::unlockScreenTimeToday,
                    onResetScreenTimeToday = viewModel::resetScreenTimeToday,
                    onClearJuz30Cache = { viewModel.clearJuz30OfflineAudio(context) },
                    onSelectSessionSize = viewModel::setSessionSize,
                    onToggleSfx = viewModel::setSfxEnabled,
                    onSelectSchoolType = viewModel::setSchoolType,
                    onToggleAutoUpdate = viewModel::toggleAutoUpdate,
                    onSaveUpdateManifestUrl = viewModel::saveUpdateManifestUrl,
                    onCheckUpdatesNow = viewModel::checkUpdatesNow,
                    onResetContentOverlays = viewModel::resetContentOverlays,
                    onToggleAutoRead = viewModel::toggleAutoRead,
                    onToggleGeminiTts = viewModel::toggleGeminiTts,
                    onSelectGeminiVoice = viewModel::selectGeminiVoice,
                    onSelectSpeechRate = viewModel::setSpeechRate,
                    onSelectVoice = viewModel::selectIndonesianVoice,
                    onPreviewVoice = viewModel::previewIndonesianVoice,
                    onResetActiveProfile = viewModel::resetActiveChildProfile,
                    onSyncCloudNow = viewModel::syncAllToCloudNow,
                    onSignInGoogle = onRequestGoogleSignIn,
                    onSignOutGoogle = {
                        signOutGoogleAccount(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = viewModel::stopCloudSyncBeforeSignOut,
                            onSignOutComplete = onDidSignOut
                        )
                    },
                    onLaunchUpcomingTopic = viewModel::launchTopicFromParent,
                    onTogglePinnedTopic = viewModel::togglePinnedTopic,
                    onOpenCoPlay = viewModel::openCoPlay,
                    onPrintWeeklyWorksheet = {
                        viewModel.printCustomWeeklyWorksheet { questions ->
                            com.example.report.WeeklyReportGenerator.printWeeklyWorksheet(
                                context = context,
                                childName = homeState.activeChildName,
                                kelas = homeState.selectedKelas.coerceIn(1, 6),
                                questions = questions
                            )
                        }
                    },
                    onSelectTab = viewModel::selectParentTab,
                    onDownloadAndInstallUpdate = startInAppApkUpdate
                )
            }
        }

        if (isChildFacingScreen && homeState.screenTimeState.isLimitReached) {
            ScreenTimeRestOverlay(
                usedMinutes = homeState.screenTimeState.usedMinutesToday,
                onOpenParentArea = viewModel::openParentArea
            )
        }

        val downloadState = homeState.apkDownloadState
        if (downloadState is ApkDownloadState.ReadyToInstall &&
            homeState.screen != AppScreen.PARENT_DASHBOARD
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .background(PastelMint, RoundedCornerShape(HahoTokens.RadiusLarge))
                    .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusLarge))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("floating_install_apk_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pembaruan v${downloadState.versionName} siap dipasang!",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPurple,
                    modifier = Modifier.weight(1f)
                )
                HahoButton(
                    text = "Pasang",
                    onClick = startInAppApkUpdate,
                    fillColor = KomoGreen,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.Rounded.InstallMobile,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("floating_install_apk_button")
                )
            }
        }

        PopUpBookOpeningOverlay(
            visible = showBookOpening,
            activeBuddy = homeState.activePaperBuddy,
            onFinished = { showBookOpening = false }
        )
    }
    }
}
