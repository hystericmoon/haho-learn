package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.data.update.AppUpdateManager
import com.example.ui.AppScreen
import com.example.ui.HahoViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutGoogleAccount
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.notebookDotBackground
import com.example.ui.screens.CreateReflectScreen
import com.example.ui.screens.GradePickerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ParentPinGateScreen
import com.example.ui.screens.PhonicsScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.ScenarioScreen
import com.example.ui.theme.HahoLearnTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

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
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val authPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("haho_auth_prefs", Context.MODE_PRIVATE)
    }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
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
                    onRequestGoogleSignIn = { showAuthFromGuest = true },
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
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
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
                    val databaseId = app.getString(R.string.firestore_database_id)
                    CloudSyncRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    null
                }
                val updateManager = AppUpdateManager(app)
                val speaker = IndonesianTtsSpeaker(app)
                val audioPrefs = app.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE)
                HahoViewModel(
                    repository = curriculumRepo,
                    cloudSyncRepository = cloudSyncRepo,
                    updateManager = updateManager,
                    speaker = speaker,
                    audioPrefs = audioPrefs,
                    currentUserId = currentUserId,
                    currentUserEmail = userEmail,
                    currentUserDisplayName = userDisplayName
                )
            }
        }
    )

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val readingState by viewModel.readingState.collectAsStateWithLifecycle()
    val scenarioState by viewModel.scenarioState.collectAsStateWithLifecycle()
    val createState by viewModel.createState.collectAsStateWithLifecycle()
    val phonicsState by viewModel.phonicsState.collectAsStateWithLifecycle()
    val parentState by viewModel.parentState.collectAsStateWithLifecycle()

    when (homeState.screen) {
        AppScreen.LOADING -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .notebookDotBackground(),
                contentAlignment = Alignment.Center
            ) {
                KomoMascot(pose = KomoPose.IDLE, size = 120.dp, animate = true)
            }
        }

        AppScreen.GRADE_PICKER -> {
            GradePickerScreen(
                currentKelas = homeState.selectedKelas,
                canCancel = homeState.selectedKelas in 1..6,
                onSelectKelas = viewModel::selectKelas,
                onCancel = viewModel::cancelGradePickerIfReady
            )
        }

        AppScreen.HOME -> {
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
                onSpeakAdventureStory = viewModel::speakAdventureStory,
                onStartSpacedReview = viewModel::startSpacedRepetitionReview,
                onOpenPhonicsStudio = viewModel::openPhonicsStudio,
                onSwitchChild = viewModel::switchChildProfile,
                onCreateChild = viewModel::createChildProfile,
                onDeleteChild = viewModel::deleteChildProfile
            )
        }

        AppScreen.PRACTICE -> {
            PracticeScreen(
                state = practiceState,
                onExit = viewModel::exitActivity,
                onSpeakPrompt = viewModel::speakCurrentPrompt,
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
                onReplay = viewModel::replayCurrentTopic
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
                onReplay = viewModel::replayPhonics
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
                onTogglePaiApproved = viewModel::togglePaiParentApproved,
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
                onLaunchUpcomingTopic = viewModel::launchTopicFromParent
            )
        }
    }
}
