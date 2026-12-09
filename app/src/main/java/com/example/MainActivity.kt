package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.HahoViewModel
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.notebookDotBackground
import com.example.ui.screens.CreateReflectScreen
import com.example.ui.screens.GradePickerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ParentPinGateScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.ScenarioScreen
import com.example.ui.theme.HahoLearnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HahoLearnTheme {
                HahoLearnApp()
            }
        }
    }
}

@Composable
fun HahoLearnApp(
    viewModel: HahoViewModel = viewModel()
) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val readingState by viewModel.readingState.collectAsStateWithLifecycle()
    val scenarioState by viewModel.scenarioState.collectAsStateWithLifecycle()
    val createState by viewModel.createState.collectAsStateWithLifecycle()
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
                onStartTopic = viewModel::startTopic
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
                onTogglePaiApproved = viewModel::togglePaiParentApproved,
                onToggleAutoUpdate = viewModel::toggleAutoUpdate,
                onSaveUpdateManifestUrl = viewModel::saveUpdateManifestUrl,
                onCheckUpdatesNow = viewModel::checkUpdatesNow,
                onResetContentOverlays = viewModel::resetContentOverlays,
                onLaunchUpcomingTopic = viewModel::launchTopicFromParent
            )
        }
    }
}
