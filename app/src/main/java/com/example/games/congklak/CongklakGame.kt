package com.example.games.congklak

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.games.common.MiniGameHelpAndSettingsRow
import com.example.games.common.MiniGameHelpDialog
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.components.isLowRam
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class CongklakScreen {
    START,
    PLAY,
    FINISHED,
    COLLECTION
}

/**
 * Self-contained Congklak traditional Indonesian seed game composable.
 * Never reads storage, plays audio directly, opens network, or requests permissions —
 * all persistence, sound, and exit actions flow through the provided callbacks.
 */
@Composable
fun CongklakGame(
    save: CongklakSave,
    onSave: (CongklakSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (CongklakSound) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    val artCache = remember(context.resources) { CongklakArtCache(context.resources, context.isLowRam()) }
    val controller = remember { CongklakMotionController() }
    controller.reducedMotion = reducedMotion

    // Mirror persisted choices & unlocked seed sets
    var unlockedSeedIds by remember(save) { mutableStateOf(save.unlockedSeedIds) }
    var selectedSeedId by remember(save) { mutableStateOf(save.selectedSeedSet.id) }
    var chosenMode by rememberSaveable { mutableStateOf(save.lastMode) }
    var chosenBoardSize by rememberSaveable { mutableStateOf(save.lastBoardSize) }
    var chosenDifficulty by rememberSaveable { mutableStateOf(save.lastDifficulty) }
    var hasPlayedOnce by remember(save) { mutableStateOf(save.hasPlayedOnce) }

    val activeSeedSet = remember(selectedSeedId, unlockedSeedIds) {
        CongklakSeedSet.fromId(selectedSeedId)
            ?.takeIf { it.id in unlockedSeedIds }
            ?: CongklakSeedSet.SAWO
    }

    // Skip Start screen if an unfinished game is already in progress (unless startInCollection)
    var currentScreen by rememberSaveable {
        mutableStateOf(
            when {
                startInCollection -> CongklakScreen.COLLECTION
                save.activeGame != null && !save.activeGame.isFinished -> CongklakScreen.PLAY
                else -> CongklakScreen.START
            }
        )
    }
    var returnFromCollection by rememberSaveable { mutableStateOf(CongklakScreen.START) }

    // Live game state (or preview board behind the Start card)
    var gameState by remember {
        mutableStateOf(
            save.activeGame?.takeIf { !it.isFinished }
                ?: CongklakEngine.createGame(
                    boardSize = save.lastBoardSize,
                    mode = save.lastMode,
                    difficulty = save.lastDifficulty,
                    seed = System.nanoTime()
                )
        )
    }

    // Track finished screen payload across rotation
    var finishedPitsSnapshot by rememberSaveable { mutableStateOf<IntArray?>(null) }
    var finishedBoardSize by rememberSaveable { mutableStateOf(save.lastBoardSize) }
    var finishedMode by rememberSaveable { mutableStateOf(save.lastMode) }
    var newlyUnlockedSeedId by rememberSaveable { mutableStateOf<String?>(null) }
    var roundStartedNotified by rememberSaveable { mutableStateOf(save.activeGame != null && save.activeGame.movesPlayed > 0) }
    var finishRecordedForCurrentGame by rememberSaveable { mutableStateOf(false) }

    // Synchronous lock preventing duplicate taps before recomposition
    var pendingMoveLock by remember { mutableStateOf(false) }

    // Transient feedback whisper & keyboard cursor
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusToken by remember { mutableIntStateOf(0) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (CongklakSound) -> Unit = { if (soundEnabled) onSound(it) }
    var keyboardFocusedHole by remember { mutableStateOf<Int?>(null) }
    var startBlockedMessage by remember { mutableStateOf<String?>(null) }

    // Turn pill single bounce on extra turn
    val turnPillBounce = remember { Animatable(1f) }
    var extraTurnBounceToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(extraTurnBounceToken) {
        if (extraTurnBounceToken > 0 && !reducedMotion) {
            turnPillBounce.snapTo(1.16f)
            turnPillBounce.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    // Preload wood texture and active seed set off the main thread
    var artReady by remember { mutableStateOf(false) }
    LaunchedEffect(artCache, activeSeedSet) {
        artCache.preloadWood()
        artCache.loadActiveSeed(activeSeedSet)
        controller.notifyArtLoaded()
        artReady = true
    }

    fun buildSave(
        nextActiveGame: CongklakGameState?,
        nextUnlocked: Set<String> = unlockedSeedIds,
        nextSelectedSeed: String = activeSeedSet.id,
        nextPlayedOnce: Boolean = hasPlayedOnce,
        nextMode: CongklakMode = chosenMode,
        nextBoardSize: CongklakBoardSize = chosenBoardSize,
        nextDifficulty: CongklakDifficulty = chosenDifficulty
    ): CongklakSave = CongklakSave(
        unlockedSeedIds = nextUnlocked,
        selectedSeedId = nextSelectedSeed,
        lastMode = nextMode,
        lastBoardSize = nextBoardSize,
        lastDifficulty = nextDifficulty,
        hasPlayedOnce = nextPlayedOnce,
        activeGame = nextActiveGame?.takeIf { !it.isFinished }
    )

    fun pushStatus(message: String, announce: Boolean = true) {
        statusMessage = message
        statusToken++
        if (announce) {
            @Suppress("DEPRECATION")
            view.announceForAccessibility(message)
        }
    }

    // Auto-clear transient status whisper after 3.2s (keep first hint until touch)
    LaunchedEffect(statusToken) {
        val msg = statusMessage
        if (msg != null && msg != CongklakStrings.FIRST_HINT) {
            delay(3200L)
            if (statusMessage == msg) statusMessage = null
        }
    }

    // First-game soft white fingertip dot hint (repeats only after 6 idle seconds, vanishes on touch)
    LaunchedEffect(
        artReady,
        currentScreen,
        hasPlayedOnce,
        gameState.movesPlayed,
        gameState.currentPlayer,
        controller.isAnimatingMove,
        reducedMotion
    ) {
        if (artReady &&
            currentScreen == CongklakScreen.PLAY &&
            !hasPlayedOnce &&
            gameState.movesPlayed == 0 &&
            !gameState.isFinished &&
            !controller.isAnimatingMove &&
            gameState.currentPlayer == CongklakPlayer.PLAYER_1
        ) {
            val hintHole = CongklakEngine.findHintHole(gameState)
            if (hintHole != null) {
                pushStatus(CongklakStrings.FIRST_HINT, announce = true)
                if (!reducedMotion) {
                    controller.startHint(hintHole)
                    while (true) {
                        delay(7100L) // 1.1s tap pulse + 6.0s frame-loop-free rest
                        controller.pulseHintAgain()
                    }
                }
            }
        } else {
            controller.stopHint()
            if (statusMessage == CongklakStrings.FIRST_HINT) statusMessage = null
        }
    }

    // Cleanup transient motion if user leaves the game (finished move result is already saved!)
    DisposableEffect(controller) {
        onDispose {
            controller.resetTransient()
        }
    }

    fun executeMoveFromHole(holeIndex: Int) {
        if (pendingMoveLock || controller.isAnimatingMove || gameState.isFinished) return
        val preMoveState = gameState
        val result = CongklakEngine.playMove(preMoveState, holeIndex) ?: return

        pendingMoveLock = true
        controller.stopHint()
        if (statusMessage == CongklakStrings.FIRST_HINT) statusMessage = null

        if (!roundStartedNotified) {
            roundStartedNotified = true
            onRoundStarted()
        }
        if (!hasPlayedOnce) {
            hasPlayedOnce = true
        }

        // CRITICAL TOUCH/LIFECYCLE SAFETY:
        // Save the FINISHED result of this move IMMEDIATELY so rotating, leaving the app,
        // or pressing Back mid-animation never loses seeds or counts anything twice!
        if (result.gameEnded) {
            if (!finishRecordedForCurrentGame) {
                finishRecordedForCurrentGame = true
                val baseSave = buildSave(nextActiveGame = null, nextPlayedOnce = true)
                val (afterUnlock, unlocked) = baseSave.withFinishedGame()
                unlockedSeedIds = afterUnlock.unlockedSeedIds
                newlyUnlockedSeedId = unlocked?.id
                finishedPitsSnapshot = result.finalState.pits.toIntArray()
                finishedBoardSize = result.finalState.boardSize
                finishedMode = result.finalState.mode
                onSave(afterUnlock)
                onGameFinished()
            }
        } else {
            onSave(buildSave(nextActiveGame = result.finalState, nextPlayedOnce = true))
        }

        controller.startMove(
            initialPits = preMoveState.pits,
            move = result,
            onSound = emitSound,
            onFinished = { completed ->
                gameState = completed.finalState
                pendingMoveLock = false
                keyboardFocusedHole = null

                // Concise TalkBack move summary (one short sentence, never per seed)
                val chosenOneBased = preMoveState.boardSize.holeRangeOf(completed.actor)
                    .indexOf(completed.chosenHole) + 1
                val summary = CongklakStrings.moveSummaryAnnouncement(
                    mode = preMoveState.mode,
                    actor = completed.actor,
                    holeNumberOneBased = chosenOneBased.coerceAtLeast(1),
                    seedsGained = completed.seedsGainedInStore,
                    extraTurn = completed.extraTurn,
                    capturedCount = completed.capturedCount,
                    gameEnded = completed.gameEnded,
                    nextPlayer = completed.finalState.currentPlayer
                )

                when {
                    completed.gameEnded -> {
                        emitSound(CongklakSound.FINISH)
                        @Suppress("DEPRECATION")
                        view.announceForAccessibility(summary)
                        currentScreen = CongklakScreen.FINISHED
                    }
                    completed.capturedCount > 0 -> {
                        pushStatus(CongklakStrings.capture(completed.capturedCount), announce = false)
                        @Suppress("DEPRECATION")
                        view.announceForAccessibility(summary)
                    }
                    completed.extraTurn -> {
                        extraTurnBounceToken++
                        pushStatus(CongklakStrings.EXTRA_TURN, announce = false)
                        @Suppress("DEPRECATION")
                        view.announceForAccessibility(summary)
                    }
                    else -> {
                        @Suppress("DEPRECATION")
                        view.announceForAccessibility(summary)
                    }
                }
            }
        )
    }

    // Haho's turn: board stays calm for 600ms so the child sees which hole Haho chose, then plays!
    LaunchedEffect(
        currentScreen,
        gameState.currentPlayer,
        gameState.movesPlayed,
        gameState.isFinished,
        controller.isAnimatingMove
    ) {
        if (currentScreen == CongklakScreen.PLAY &&
            gameState.mode == CongklakMode.VS_HAHO &&
            gameState.currentPlayer == CongklakPlayer.PLAYER_2 &&
            !gameState.isFinished &&
            !controller.isAnimatingMove &&
            !pendingMoveLock
        ) {
            val hahoChoice = CongklakEngine.chooseAiHole(
                state = gameState,
                difficulty = gameState.difficulty,
                rng = Random(gameState.rngSeed)
            ) ?: return@LaunchedEffect

            // Calm 350ms pause, then highlight Haho's chosen hole for 250ms (600ms total before moving)
            delay(if (reducedMotion) 250L else 350L)
            controller.setPreviewChosenPit(hahoChoice)
            delay(if (reducedMotion) 180L else 250L)
            controller.setPreviewChosenPit(-1)
            executeMoveFromHole(hahoChoice)
        }
    }

    fun handlePlayerHoleTap(holeIndex: Int) {
        if (pendingMoveLock || controller.isAnimatingMove || gameState.isFinished) return
        // Ignore human taps during Haho's turn
        if (gameState.mode == CongklakMode.VS_HAHO && gameState.currentPlayer == CongklakPlayer.PLAYER_2) {
            return
        }
        val owner = gameState.boardSize.ownerOfHole(holeIndex) ?: return
        if (owner != gameState.currentPlayer) {
            pushStatus(CongklakStrings.OPPONENT_HOLE)
            return
        }
        if (gameState.pits[holeIndex] <= 0) {
            pushStatus(CongklakStrings.EMPTY_HOLE)
            return
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        executeMoveFromHole(holeIndex)
    }

    fun handleKeyboardStep(delta: Int) {
        if (delta == 0 || pendingMoveLock || controller.isAnimatingMove || gameState.isFinished) return
        val ownHoles = gameState.boardSize.holeRangeOf(gameState.currentPlayer).toList()
        if (ownHoles.isEmpty()) return
        val curPos = keyboardFocusedHole?.let { ownHoles.indexOf(it) } ?: -1
        val nextPos = if (curPos < 0) 0 else (curPos + delta).coerceIn(0, ownHoles.lastIndex)
        val holeIdx = ownHoles[nextPos]
        keyboardFocusedHole = holeIdx
        val cd = CongklakStrings.holeAccessibilityLabel(
            mode = gameState.mode,
            owner = gameState.currentPlayer,
            numberOneBased = nextPos + 1,
            seeds = gameState.pits[holeIdx]
        )
        @Suppress("DEPRECATION")
        view.announceForAccessibility(cd)
    }

    fun startNewGame() {
        val unfinished = save.activeGame?.takeIf { !it.isFinished && it.movesPlayed > 0 }
        if (unfinished != null) {
            gameState = unfinished
            roundStartedNotified = true
            startBlockedMessage = null
            currentScreen = CongklakScreen.PLAY
            return
        }
        if (!canStartRound) {
            startBlockedMessage = if (dailyLimitReached) {
                CongklakStrings.PLAY_AGAIN_TOMORROW
            } else {
                CongklakStrings.NEED_TICKET
            }
            return
        }
        startBlockedMessage = null
        val fresh = CongklakEngine.createGame(
            boardSize = chosenBoardSize,
            mode = chosenMode,
            difficulty = chosenDifficulty,
            startingPlayer = CongklakPlayer.PLAYER_1,
            seed = System.nanoTime()
        )
        gameState = fresh
        finishedPitsSnapshot = null
        newlyUnlockedSeedId = null
        roundStartedNotified = false
        finishRecordedForCurrentGame = false
        pendingMoveLock = false
        keyboardFocusedHole = null
        statusMessage = null
        currentScreen = CongklakScreen.PLAY
        onSave(buildSave(nextActiveGame = null))
    }

    fun exitPlay() {
        // Finished move result is already saved in onSave; cancel visual animation cleanly & exit.
        controller.resetTransient()
        pendingMoveLock = false
        onExit()
    }

    fun leaveCollection() {
        if (startInCollection && returnFromCollection == CongklakScreen.START) {
            onExit()
        } else {
            currentScreen = returnFromCollection
        }
    }

    BackHandler {
        when (currentScreen) {
            CongklakScreen.START -> onExit()
            CongklakScreen.PLAY -> exitPlay()
            CongklakScreen.FINISHED -> onExit()
            CongklakScreen.COLLECTION -> leaveCollection()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CongklakPalette.CreamSurface)
            .testTag("cgk_root")
    ) {
        val isPortrait = maxHeight >= maxWidth

        // Load ONLY the background for the current orientation (drops the other orientation!)
        val bgBitmap by produceState<ImageBitmap?>(initialValue = null, artCache, isPortrait) {
            value = null
            value = artCache.loadBackground(isPortrait = isPortrait)
        }
        bgBitmap?.let { bmp ->
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
                val scale = max(size.width / bmp.width, size.height / bmp.height)
                val drawW = (bmp.width * scale).roundToInt()
                val drawH = (bmp.height * scale).roundToInt()
                val offX = ((size.width - drawW) * 0.5f).roundToInt()
                val offY = ((size.height - drawH) * 0.5f).roundToInt()
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(offX, offY),
                    dstSize = IntSize(drawW, drawH)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            when (currentScreen) {
                CongklakScreen.START -> {
                    // Board shown large behind the Start cream card!
                    val previewState = remember(chosenBoardSize, chosenMode, chosenDifficulty) {
                        CongklakEngine.createGame(
                            boardSize = chosenBoardSize,
                            mode = chosenMode,
                            difficulty = chosenDifficulty,
                            seed = 1L
                        )
                    }
                    CongklakBoardCanvas(
                        gameState = previewState,
                        seedSet = activeSeedSet,
                        artCache = artCache,
                        controller = controller,
                        isPortrait = isPortrait,
                        interactive = false,
                        reducedMotion = reducedMotion,
                        keyboardFocusedHole = null,
                        onHoleTap = {},
                        onKeyboardMove = {},
                        onKeyboardSelect = {},
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp)
                    )
                    val activeBlockedReason = if (!canStartRound) {
                        if (dailyLimitReached) CongklakStrings.PLAY_AGAIN_TOMORROW else CongklakStrings.NEED_TICKET
                    } else {
                        startBlockedMessage
                    }
                    CongklakStartOverlay(
                        mode = chosenMode,
                        boardSize = chosenBoardSize,
                        difficulty = chosenDifficulty,
                        selectedSeedSet = activeSeedSet,
                        artCache = artCache,
                        reducedMotion = reducedMotion,
                        blockedReason = activeBlockedReason,
                        onSelectMode = {
                            chosenMode = it
                            onSave(buildSave(nextActiveGame = save.activeGame, nextMode = it))
                        },
                        onSelectBoardSize = {
                            chosenBoardSize = it
                            onSave(buildSave(nextActiveGame = save.activeGame, nextBoardSize = it))
                        },
                        onSelectDifficulty = {
                            chosenDifficulty = it
                            onSave(buildSave(nextActiveGame = save.activeGame, nextDifficulty = it))
                        },
                        onStartPlay = { startNewGame() },
                        onOpenCollection = {
                            returnFromCollection = CongklakScreen.START
                            currentScreen = CongklakScreen.COLLECTION
                        },
                        onBack = onExit
                    )
                }

                CongklakScreen.PLAY -> {
                    CongklakPlayScreen(
                        gameState = gameState,
                        seedSet = activeSeedSet,
                        artCache = artCache,
                        controller = controller,
                        isPortrait = isPortrait,
                        reducedMotion = reducedMotion,
                        statusMessage = statusMessage,
                        turnBounceScale = turnPillBounce.value,
                        keyboardFocusedHole = keyboardFocusedHole,
                        onHoleTap = ::handlePlayerHoleTap,
                        onKeyboardMove = ::handleKeyboardStep,
                        onKeyboardSelect = {
                            val hole = keyboardFocusedHole
                                ?: gameState.validMoves().firstOrNull()
                            if (hole != null) handlePlayerHoleTap(hole)
                        },
                        onBack = ::exitPlay,
                        onOpenHelp = { showHelp = true },
                        onOpenSettings = { showSettings = true }
                    )
                }

                CongklakScreen.FINISHED -> {
                    val finalSnap = remember(finishedPitsSnapshot, finishedBoardSize, finishedMode, gameState) {
                        val savedPits = finishedPitsSnapshot?.toList()
                        if (savedPits != null && savedPits.size == finishedBoardSize.totalPits) {
                            CongklakGameState(
                                boardSize = finishedBoardSize,
                                mode = finishedMode,
                                difficulty = chosenDifficulty,
                                pits = savedPits,
                                currentPlayer = CongklakPlayer.PLAYER_1,
                                isFinished = true
                            )
                        } else {
                            gameState.copy(isFinished = true)
                        }
                    }
                    CongklakFinishedScreen(
                        finalState = finalSnap,
                        seedSet = activeSeedSet,
                        newlyUnlockedSeed = CongklakSeedSet.fromId(newlyUnlockedSeedId),
                        artCache = artCache,
                        reducedMotion = reducedMotion,
                        onViewCollection = {
                            returnFromCollection = CongklakScreen.FINISHED
                            currentScreen = CongklakScreen.COLLECTION
                        },
                        onDone = onExit
                    )
                }

                CongklakScreen.COLLECTION -> {
                    CongklakCollectionScreen(
                        unlockedSeedIds = unlockedSeedIds,
                        selectedSeedSet = activeSeedSet,
                        artCache = artCache,
                        reducedMotion = reducedMotion,
                        onSelectSeedSet = { chosen ->
                            selectedSeedId = chosen.id
                            onSave(
                                buildSave(
                                    nextActiveGame = save.activeGame,
                                    nextSelectedSeed = chosen.id
                                )
                            )
                        },
                        onBack = ::leaveCollection
                    )
                }
            }
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = "Congklak",
                steps = listOf(
                    "Ketuk satu lubang berisi biji di sisimu.",
                    "Biji akan disebar satu per satu ke lubang berikutnya searah jarum jam.",
                    "Jika biji terakhir jatuh di rumahmu, kamu dapat giliran lagi.",
                    "Kumpulkan biji paling banyak di rumahmu saat permainan selesai."
                ),
                tip = "Tip: Pilih lubang yang jumlah bijinya pas berakhir di rumahmu.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = "Congklak",
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    returnFromCollection = currentScreen
                    currentScreen = CongklakScreen.COLLECTION
                },
                collectionLabel = "Koleksi Biji",
                onResetGame = if (currentScreen == CongklakScreen.PLAY) {
                    {
                        controller.resetTransient()
                        pendingMoveLock = false
                        val fresh = CongklakEngine.createGame(
                            boardSize = gameState.boardSize,
                            mode = gameState.mode,
                            difficulty = gameState.difficulty,
                            startingPlayer = CongklakPlayer.PLAYER_1,
                            seed = System.nanoTime()
                        )
                        gameState = fresh
                        finishedPitsSnapshot = null
                        newlyUnlockedSeedId = null
                        finishRecordedForCurrentGame = false
                        keyboardFocusedHole = null
                        statusMessage = null
                        onSave(buildSave(nextActiveGame = null))
                    }
                } else {
                    null
                },
                onExit = onExit,
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
private fun CongklakPlayScreen(
    gameState: CongklakGameState,
    seedSet: CongklakSeedSet,
    artCache: CongklakArtCache,
    controller: CongklakMotionController,
    isPortrait: Boolean,
    reducedMotion: Boolean,
    statusMessage: String?,
    turnBounceScale: Float,
    keyboardFocusedHole: Int?,
    onHoleTap: (Int) -> Unit,
    onKeyboardMove: (Int) -> Unit,
    onKeyboardSelect: () -> Unit,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isBerdua = gameState.mode == CongklakMode.TWO_PLAYER
    val isP2Turn = gameState.currentPlayer == CongklakPlayer.PLAYER_2
    val turnText = CongklakStrings.turnLabel(gameState.mode, gameState.currentPlayer)
    val showHahoBoat = gameState.mode == CongklakMode.VS_HAHO && isP2Turn

    // In Berdua landscape, Pemain 2 sits opposite -> turn pill moves to top & rotates 180°.
    // Pemain 1 sits at bottom -> turn pill moves to bottom & right-side up.
    val showBerduaBottomPill = isBerdua && !isPortrait && !isP2Turn

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cgk_play_screen")
            .padding(horizontal = if (isPortrait) 4.dp else 10.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: round back button + turn pill (and status pill in landscape so it never overlaps the board!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CgkRoundBackButton(
                    onClick = onBack,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("cgk_play_back_btn")
                )

                if (!showBerduaBottomPill) {
                    // In Berdua portrait, align pill toward active player's side (left = P2, right = P1).
                    if (isBerdua && isPortrait && !isP2Turn) {
                        Spacer(Modifier.weight(1f))
                    } else if (!isPortrait && statusMessage == null) {
                        Spacer(Modifier.weight(1f))
                    }
                    CgkTitlePill(
                        title = turnText,
                        showBoat = showHahoBoat,
                        accentActive = !isP2Turn || isBerdua,
                        upsideDown = isBerdua && !isPortrait && isP2Turn,
                        bounceScale = turnBounceScale,
                        modifier = Modifier.testTag("cgk_turn_pill")
                    )
                    if (!isPortrait) {
                        Spacer(Modifier.weight(1f))
                        AnimatedVisibility(
                            visible = statusMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            statusMessage?.let { text ->
                                CgkStatusWhisperPill(text = text)
                            }
                        }
                    } else if (isBerdua && isP2Turn) {
                        Spacer(Modifier.weight(1f))
                    }
                } else {
                    // Berdua landscape P1 turn: turn pill sits at bottom, so status whisper fits cleanly at top!
                    Spacer(Modifier.weight(1f))
                    AnimatedVisibility(
                        visible = statusMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        statusMessage?.let { text ->
                            CgkStatusWhisperPill(text = text)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }

                MiniGameHelpAndSettingsRow(
                    onOpenHelp = onOpenHelp,
                    onOpenSettings = onOpenSettings
                )
            }

            // Carved wooden board takes as much space as possible
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                CongklakBoardCanvas(
                    gameState = gameState,
                    seedSet = seedSet,
                    artCache = artCache,
                    controller = controller,
                    isPortrait = isPortrait,
                    interactive = true,
                    reducedMotion = reducedMotion,
                    keyboardFocusedHole = keyboardFocusedHole,
                    onHoleTap = onHoleTap,
                    onKeyboardMove = onKeyboardMove,
                    onKeyboardSelect = onKeyboardSelect,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Portrait dedicated footer strip keeps the board stationary AND prevents overlap over the bottom store!
            if (isPortrait) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = statusMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        statusMessage?.let { text ->
                            CgkStatusWhisperPill(text = text)
                        }
                    }
                }
            }

            // In Berdua landscape on Pemain 1's turn, show turn pill on Pemain 1's bottom side!
            if (showBerduaBottomPill) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CgkTitlePill(
                        title = turnText,
                        accentActive = true,
                        upsideDown = false,
                        bounceScale = turnBounceScale,
                        modifier = Modifier.testTag("cgk_turn_pill")
                    )
                }
            }
        }
    }
}

@Composable
private fun CgkStatusWhisperPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = CongklakPalette.Ink.copy(alpha = 0.90f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .testTag("cgk_status_pill")
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = CgkBodyFont,
                fontWeight = FontWeight.Bold
            ),
            color = CongklakPalette.CreamSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
