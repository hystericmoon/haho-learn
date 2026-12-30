package com.example.games.damdaman

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.games.common.MiniGameHelpAndSettingsRow
import com.example.games.common.MiniGameHelpDialog
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.components.isLowRam
import com.example.ui.components.rememberPicture
import kotlinx.coroutines.delay

private enum class DamdamanScreen {
    START,
    PLAY,
    FINISHED,
    COLLECTION
}

/**
 * Self-contained traditional Indonesian Dam-daman board game composable.
 * Never touches storage, audio hardware, network, or permissions directly —
 * all persistence, sound, and exit actions flow through callbacks.
 */
@Composable
fun DamdamanGame(
    save: DamdamanSave,
    onSave: (DamdamanSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (DamdamanSound) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val artCache = remember(context.resources) { DamdamanArtCache(context.resources, context.isLowRam()) }
    val controller = remember { DamdamanMotionController() }
    controller.reducedMotion = reducedMotion

    DisposableEffect(artCache) {
        onDispose { artCache.release() }
    }

    var localSave by remember(save.unlockedSets, save.selectedSetId, save.hintShown, save.gamesFinished) {
        mutableStateOf(save)
    }
    var activeState by remember {
        mutableStateOf(
            save.activeGame?.takeIf { !it.isFinished && DamdamanEngine.isConsistent(it) }
        )
    }
    var modeChoice by rememberSaveable { mutableStateOf(save.lastMode) }
    var boardSizeChoice by rememberSaveable { mutableStateOf(save.lastBoardSize) }
    var levelChoice by rememberSaveable { mutableStateOf(save.lastLevel) }

    var screen by rememberSaveable {
        mutableStateOf(
            when {
                startInCollection -> DamdamanScreen.COLLECTION
                activeState != null -> DamdamanScreen.PLAY
                else -> DamdamanScreen.START
            }
        )
    }
    var previousScreenBeforeCollection by rememberSaveable { mutableStateOf(DamdamanScreen.START) }
    var selectedNode by remember { mutableStateOf(-1) }
    var noticeText by remember { mutableStateOf<String?>(null) }
    var newlyUnlocked by remember { mutableStateOf<DamdamanPieceSet?>(null) }
    var roundStartedNotified by remember { mutableStateOf(activeState?.firstMoveMade == true) }
    var finishedNotified by remember { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (DamdamanSound) -> Unit = { if (soundEnabled) onSound(it) }

    val previewState = activeState ?: remember(boardSizeChoice, modeChoice, levelChoice) {
        DamdamanEngine.createGame(boardSizeChoice, modeChoice, levelChoice)
    }
    val currentState = activeState ?: previewState
    val isHahoTurn = currentState.mode == DamdamanMode.LAWAN_HAHO &&
        currentState.currentTurn == DamdamanPlayer.PEMAIN_2 &&
        !currentState.isFinished &&
        screen == DamdamanScreen.PLAY

    fun persist(nextGame: DamdamanState?, nextSave: DamdamanSave = localSave) {
        val updated = nextSave.copy(
            lastMode = modeChoice,
            lastBoardSize = boardSizeChoice,
            lastLevel = levelChoice,
            activeGame = nextGame?.takeIf { !it.isFinished }
        )
        localSave = updated
        onSave(updated)
    }

    fun handleFinished(finishedState: DamdamanState) {
        if (finishedNotified) return
        finishedNotified = true
        activeState = finishedState
        val (unlockedSave, unlockedSet) = localSave.unlockNextSet()
        newlyUnlocked = unlockedSet
        persist(nextGame = null, nextSave = unlockedSave)
        emitSound(DamdamanSound.FINISH)
        onGameFinished()
        screen = DamdamanScreen.FINISHED
    }

    fun applyMoveAndReact(move: DamdamanMove) {
        val st = activeState ?: return
        val wasFirstMove = !st.firstMoveMade
        val res = DamdamanEngine.applyMove(st, move)
        if (!res.accepted) {
            emitSound(DamdamanSound.INVALID)
            return
        }

        if (wasFirstMove && !roundStartedNotified) {
            roundStartedNotified = true
            onRoundStarted()
        }

        controller.startMoveAnim(move.from, move.to, st.currentTurn, res.capturedNode)
        if (res.capturedNode >= 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            emitSound(if (res.canContinueChain) DamdamanSound.CHAIN else DamdamanSound.CAPTURE)
            noticeText = if (res.canContinueChain) DamdamanStrings.CHAIN_PROMPT else DamdamanStrings.CAPTURE
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            emitSound(DamdamanSound.MOVE)
            noticeText = null
        }

        controller.clearHint()
        val updatedSave = if (!localSave.hintShown) localSave.copy(hintShown = true) else localSave

        if (res.state.isFinished) {
            selectedNode = -1
            handleFinished(res.state)
        } else {
            activeState = res.state
            selectedNode = if (res.canContinueChain) res.state.chainPieceNode else -1
            persist(res.state, updatedSave)
        }
    }

    // Idle fingertip hint for the very first game only (repeats softly every 6 seconds until touched).
    LaunchedEffect(screen, localSave.hintShown, currentState.currentTurn, currentState.firstMoveMade, reducedMotion) {
        if (screen == DamdamanScreen.PLAY &&
            !reducedMotion &&
            !localSave.hintShown &&
            !currentState.firstMoveMade &&
            currentState.currentTurn == DamdamanPlayer.PEMAIN_1
        ) {
            val hint = DamdamanEngine.hintMove(currentState)
            if (hint != null) {
                controller.requestHint(hint.from, hint.to)
            }
        } else {
            controller.clearHint()
        }
    }

    // Haho's calm delayed turn (600ms so child sees which piece moves).
    LaunchedEffect(isHahoTurn, activeState?.totalPlies, activeState?.chainPieceNode) {
        if (!isHahoTurn) return@LaunchedEffect
        val st = activeState ?: return@LaunchedEffect
        delay(if (reducedMotion) 250L else 600L)
        val aiMove = DamdamanEngine.chooseAiMove(st)
        if (aiMove != null) {
            applyMoveAndReact(aiMove)
        }
    }

    BackHandler {
        when (screen) {
            DamdamanScreen.COLLECTION -> screen = previousScreenBeforeCollection
            DamdamanScreen.FINISHED -> onExit()
            DamdamanScreen.PLAY -> onExit()
            DamdamanScreen.START -> onExit()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DamdamanPalette.MatFallback)
    ) {
        val isLandscape = maxWidth > maxHeight
        val isPhoneLandscape = isLandscape && maxHeight < 500.dp
        val isNarrowPhone = maxWidth < 400.dp

        val bg = remember(isLandscape) { artCache.background(isLandscape) }
        if (bg != null) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                drawImage(
                    image = bg,
                    dstSize = androidx.compose.ui.unit.IntSize(
                        size.width.toInt().coerceAtLeast(1),
                        size.height.toInt().coerceAtLeast(1)
                    )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            if (screen == DamdamanScreen.PLAY) {
                val p1Count = currentState.remainingPieces(DamdamanPlayer.PEMAIN_1)
                val p2Count = currentState.remainingPieces(DamdamanPlayer.PEMAIN_2)
                val turnLabel = when {
                    currentState.mode == DamdamanMode.LAWAN_HAHO ->
                        if (currentState.currentTurn == DamdamanPlayer.PEMAIN_1) {
                            DamdamanStrings.TURN_YOU
                        } else {
                            DamdamanStrings.TURN_HAHO
                        }
                    currentState.currentTurn == DamdamanPlayer.PEMAIN_1 -> DamdamanStrings.TURN_P1
                    else -> DamdamanStrings.TURN_P2
                }

                // Clean top bar (splits cleanly on narrow portrait phones so ? and ⚙ stay on-screen)
                if (isNarrowPhone && !isLandscape) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DmdBackButton(onClick = onExit)
                            Spacer(Modifier.weight(1f))
                            MiniGameHelpAndSettingsRow(
                                onOpenHelp = { showHelp = true },
                                onOpenSettings = { showSettings = true }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DmdPill(
                                text = turnLabel,
                                fillColor = if (currentState.currentTurn == DamdamanPlayer.PEMAIN_1) {
                                    DamdamanPalette.CreamSurface
                                } else {
                                    DamdamanPalette.SelectedTint
                                },
                                leading = {
                                    if (currentState.mode == DamdamanMode.LAWAN_HAHO &&
                                        currentState.currentTurn == DamdamanPlayer.PEMAIN_2
                                    ) {
                                        Image(
                                            painter = rememberPicture(R.drawable.clay_ic_boat),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Image(
                                            painter = rememberPicture(
                                                DamdamanArtCache.pieceResId(localSave.selectedSet, currentState.currentTurn)
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                            if (currentState.inChainJump && !isHahoTurn) {
                                DmdClayButton(
                                    text = DamdamanStrings.END_CHAIN,
                                    onClick = {
                                        val res = DamdamanEngine.endChainJump(currentState)
                                        if (res.accepted) {
                                            activeState = res.state
                                            selectedNode = -1
                                            noticeText = null
                                            persist(res.state)
                                        }
                                    },
                                    fillColor = DamdamanPalette.ButtonSage,
                                    lipColor = DamdamanPalette.ButtonSageLip,
                                    minHeight = 40.dp
                                )
                            } else {
                                DmdPill(
                                    text = "$p1Count : $p2Count",
                                    fillColor = DamdamanPalette.CreamSurface,
                                    leading = {
                                        Image(
                                            painter = rememberPicture(
                                                DamdamanArtCache.pieceResId(localSave.selectedSet, DamdamanPlayer.PEMAIN_1)
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isPhoneLandscape) 6.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DmdBackButton(onClick = onExit)

                        DmdPill(
                            text = turnLabel,
                            fillColor = if (currentState.currentTurn == DamdamanPlayer.PEMAIN_1) {
                                DamdamanPalette.CreamSurface
                            } else {
                                DamdamanPalette.SelectedTint
                            },
                            leading = {
                                if (currentState.mode == DamdamanMode.LAWAN_HAHO &&
                                    currentState.currentTurn == DamdamanPlayer.PEMAIN_2
                                ) {
                                    Image(
                                        painter = rememberPicture(R.drawable.clay_ic_boat),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Image(
                                        painter = rememberPicture(
                                            DamdamanArtCache.pieceResId(localSave.selectedSet, currentState.currentTurn)
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )

                        Spacer(Modifier.weight(1f))

                        if (currentState.inChainJump && !isHahoTurn) {
                            DmdClayButton(
                                text = DamdamanStrings.END_CHAIN,
                                onClick = {
                                    val res = DamdamanEngine.endChainJump(currentState)
                                    if (res.accepted) {
                                        activeState = res.state
                                        selectedNode = -1
                                        noticeText = null
                                        persist(res.state)
                                    }
                                },
                                fillColor = DamdamanPalette.ButtonSage,
                                lipColor = DamdamanPalette.ButtonSageLip,
                                minHeight = 44.dp
                            )
                        } else {
                            // Compact piece count pill
                            DmdPill(
                                text = "$p1Count : $p2Count",
                                fillColor = DamdamanPalette.CreamSurface,
                                leading = {
                                    Image(
                                        painter = rememberPicture(
                                            DamdamanArtCache.pieceResId(localSave.selectedSet, DamdamanPlayer.PEMAIN_1)
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                        }
                        MiniGameHelpAndSettingsRow(
                            onOpenHelp = { showHelp = true },
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }

                // Optional brief gentle notice line (capture / first hint / gentle tip)
                val hintBanner = noticeText ?: if (!localSave.hintShown && !currentState.firstMoveMade) {
                    DamdamanStrings.FIRST_HINT
                } else {
                    null
                }
                if (hintBanner != null && !isPhoneLandscape) {
                    Text(
                        text = hintBanner,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DmdBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = DamdamanPalette.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp)
                            .dmdClaySurface(
                                fillColor = DamdamanPalette.CreamSurface.copy(alpha = 0.94f),
                                lipColor = DamdamanPalette.CardLip,
                                cornerRadius = 16.dp,
                                lipHeight = 2.dp
                            )
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }

            // Board fills available space cleanly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                DamdamanBoardCanvas(
                    state = currentState,
                    pieceSet = localSave.selectedSet,
                    artCache = artCache,
                    controller = controller,
                    selectedNode = selectedNode,
                    interactive = screen == DamdamanScreen.PLAY && !isHahoTurn && !currentState.isFinished,
                    isLandscape = isLandscape,
                    showAccessibilityNodes = screen == DamdamanScreen.PLAY && !isHahoTurn,
                    onNodeTap = { nodeId ->
                        val st = activeState ?: return@DamdamanBoardCanvas
                        if (isHahoTurn || st.isFinished) return@DamdamanBoardCanvas
                        controller.clearHint()

                        val occupant = st.board[nodeId]
                        if (selectedNode >= 0) {
                            val legal = DamdamanEngine.legalMovesFrom(st, selectedNode).firstOrNull { it.to == nodeId }
                            if (legal != null) {
                                applyMoveAndReact(legal)
                                return@DamdamanBoardCanvas
                            }
                        }

                        when {
                            st.inChainJump && nodeId != st.chainPieceNode -> {
                                noticeText = DamdamanStrings.PICK_TARGET
                                emitSound(DamdamanSound.INVALID)
                            }
                            occupant == st.currentTurn.code -> {
                                val moves = DamdamanEngine.legalMovesFrom(st, nodeId)
                                if (moves.isNotEmpty()) {
                                    selectedNode = nodeId
                                    noticeText = null
                                    emitSound(DamdamanSound.SELECT)
                                } else {
                                    noticeText = DamdamanStrings.PICK_TARGET
                                    emitSound(DamdamanSound.INVALID)
                                }
                            }
                            occupant != 0 -> {
                                noticeText = DamdamanStrings.WRONG_PIECE
                                emitSound(DamdamanSound.INVALID)
                            }
                            selectedNode >= 0 -> {
                                noticeText = DamdamanStrings.PICK_TARGET
                                emitSound(DamdamanSound.INVALID)
                            }
                        }
                    },
                    onDragMove = { from, to ->
                        val st = activeState ?: return@DamdamanBoardCanvas
                        val legal = DamdamanEngine.legalMovesFrom(st, from).firstOrNull { it.to == to }
                        if (legal != null) {
                            applyMoveAndReact(legal)
                        }
                    },
                    onDragCancel = {
                        // Gentle cancel keeps piece selected so tapping works too.
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Trigger soft confetti when Finished appears
        LaunchedEffect(screen) {
            if (screen == DamdamanScreen.FINISHED && !reducedMotion) {
                controller.spawnConfetti(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        }

        when (screen) {
            DamdamanScreen.START -> DamdamanStartOverlay(
                mode = modeChoice,
                boardSize = boardSizeChoice,
                level = levelChoice,
                canStartRound = canStartRound,
                dailyLimitReached = dailyLimitReached,
                onSelectMode = {
                    modeChoice = it
                    persist(activeState)
                },
                onSelectBoardSize = {
                    boardSizeChoice = it
                    persist(activeState)
                },
                onSelectLevel = {
                    levelChoice = it
                    persist(activeState)
                },
                onStart = {
                    if (!canStartRound) return@DamdamanStartOverlay
                    val fresh = DamdamanEngine.createGame(
                        boardSize = boardSizeChoice,
                        mode = modeChoice,
                        level = levelChoice,
                        seed = System.nanoTime() and 0x7FFFFFL
                    )
                    activeState = fresh
                    selectedNode = -1
                    noticeText = null
                    newlyUnlocked = null
                    finishedNotified = false
                    roundStartedNotified = false
                    persist(fresh)
                    screen = DamdamanScreen.PLAY
                },
                onOpenCollection = {
                    previousScreenBeforeCollection = DamdamanScreen.START
                    screen = DamdamanScreen.COLLECTION
                },
                onExit = onExit,
                isPhoneLandscape = isPhoneLandscape
            )

            DamdamanScreen.FINISHED -> DamdamanFinishedOverlay(
                state = currentState,
                pieceSet = localSave.selectedSet,
                newlyUnlocked = newlyUnlocked,
                onOpenCollection = {
                    previousScreenBeforeCollection = DamdamanScreen.FINISHED
                    screen = DamdamanScreen.COLLECTION
                },
                onDone = onExit,
                isNarrowPhone = isNarrowPhone
            )

            DamdamanScreen.COLLECTION -> DamdamanCollectionScreen(
                unlockedIds = localSave.unlockedSets,
                selectedId = localSave.selectedSet.id,
                onSelect = { chosen ->
                    val updated = localSave.copy(selectedSetId = chosen.id)
                    localSave = updated
                    onSave(updated)
                },
                onBack = { screen = previousScreenBeforeCollection }
            )

            DamdamanScreen.PLAY -> Unit
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = DamdamanStrings.TITLE,
                steps = listOf(
                    "Ketuk atau geser bidakmu ke titik kosong yang terhubung garis.",
                    "Lompati bidak lawan menuju titik kosong di belakangnya untuk memakan bidak itu.",
                    "Kalau masih bisa melompat lagi dari tempat yang sama, kamu dapat lompat berantai.",
                    "Kalahkan semua bidak lawan atau kumpulkan bidak tersisa paling banyak."
                ),
                tip = "Tip: Perhatikan bidak yang menyala karena bisa memakan bidak lawan.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = DamdamanStrings.TITLE,
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    previousScreenBeforeCollection = screen
                    screen = DamdamanScreen.COLLECTION
                },
                collectionLabel = DamdamanStrings.COLLECTION,
                onResetGame = if (screen == DamdamanScreen.PLAY) {
                    {
                        val fresh = DamdamanEngine.createGame(
                            boardSize = boardSizeChoice,
                            mode = modeChoice,
                            level = levelChoice,
                            seed = System.nanoTime() and 0x7FFFFFL
                        )
                        activeState = fresh
                        selectedNode = -1
                        noticeText = null
                        newlyUnlocked = null
                        finishedNotified = false
                        persist(fresh)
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
