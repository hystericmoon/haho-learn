package com.example.games.engklek

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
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

private enum class EngklekScreen {
    START,
    PLAY,
    FINISHED,
    COLLECTION
}

/**
 * Self-contained Engklek traditional Indonesian hopscotch composable.
 * Never reads storage, plays audio directly, opens network, or requests permissions.
 */
@Composable
fun EngklekGame(
    save: EngklekSave,
    onSave: (EngklekSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (EngklekSound) -> Unit,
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
    val density = LocalDensity.current.density

    val artCache = remember(context.resources) { EngklekArtCache(context.resources, context.isLowRam()) }
    val controller = remember { EngklekMotionController() }
    controller.reducedMotion = reducedMotion

    var housesByCourt by remember(save) { mutableStateOf(save.housesByCourt) }
    var shownHints by remember(save) { mutableStateOf(save.shownHints) }
    var hasPlayedOnce by remember(save) { mutableStateOf(save.hasPlayedOnce) }

    var chosenMode by rememberSaveable { mutableStateOf(save.lastMode) }
    var chosenCourt by rememberSaveable { mutableStateOf(save.lastCourt) }
    var chosenLevel by rememberSaveable { mutableStateOf(save.lastLevel) }
    var chosenGaco by rememberSaveable { mutableStateOf(save.lastGaco) }

    var currentScreen by rememberSaveable {
        mutableStateOf(
            when {
                startInCollection -> EngklekScreen.COLLECTION
                save.activeGame != null && !save.activeGame.isFinished -> EngklekScreen.PLAY
                else -> EngklekScreen.START
            }
        )
    }
    var returnFromCollection by rememberSaveable { mutableStateOf(EngklekScreen.START) }

    var gameState by remember {
        mutableStateOf(
            save.activeGame?.takeIf { !it.isFinished }?.let { EngklekEngine.sanitizeForResume(it) }
                ?: EngklekEngine.createGame(
                    court = save.lastCourt,
                    mode = save.lastMode,
                    level = save.lastLevel,
                    gaco = save.lastGaco,
                    seed = System.nanoTime()
                )
        )
    }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusToken by remember { mutableIntStateOf(0) }
    var startBlockedMessage by remember { mutableStateOf<String?>(null) }
    var roundStartedNotified by rememberSaveable { mutableStateOf(save.activeGame?.firstTossLanded == true) }
    var finishNotified by rememberSaveable { mutableStateOf(false) }
    var keyboardFocusedBox by remember { mutableStateOf<Int?>(null) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (EngklekSound) -> Unit = { if (soundEnabled) onSound(it) }

    LaunchedEffect(artCache, chosenGaco) {
        artCache.preloadCoreAssets(chosenGaco)
        artCache.loadGaco(chosenGaco)
        controller.notifyArtLoaded()
    }

    DisposableEffect(controller) {
        onDispose { controller.resetTransient() }
    }

    fun buildSave(
        nextActive: EngklekGameState?,
        nextHouses: Map<EngklekCourt, Set<Int>> = housesByCourt,
        nextHints: Set<String> = shownHints,
        nextPlayedOnce: Boolean = hasPlayedOnce,
        nextMode: EngklekMode = chosenMode,
        nextCourt: EngklekCourt = chosenCourt,
        nextLevel: EngklekLevel = chosenLevel,
        nextGaco: EngklekGaco = chosenGaco
    ): EngklekSave = EngklekSave(
        housesByCourt = nextHouses,
        lastMode = nextMode,
        lastCourt = nextCourt,
        lastLevel = nextLevel,
        lastGaco = nextGaco,
        shownHints = nextHints,
        hasPlayedOnce = nextPlayedOnce,
        activeGame = nextActive?.takeIf { !it.isFinished }
    )

    fun showWhisper(msg: String, announce: Boolean = true) {
        statusMessage = msg
        statusToken++
        if (announce) {
            @Suppress("DEPRECATION")
            view.announceForAccessibility(msg)
        }
    }

    LaunchedEffect(statusToken) {
        val m = statusMessage
        if (m != null) {
            delay(3000L)
            if (statusMessage == m) statusMessage = null
        }
    }

    fun markHintOnce(key: String, text: String) {
        if (key !in shownHints) {
            shownHints = shownHints + key
            showWhisper(text)
            onSave(buildSave(gameState, nextHints = shownHints))
        }
    }

    fun finishRoundHouse(stateAfterRound8: EngklekGameState) {
        val existing = housesByCourt[stateAfterRound8.court].orEmpty()
        val finished = EngklekEngine.throwHouse(stateAfterRound8, existing)
        val houseBox = finished.awardedHouseBox ?: 1
        val nextSave = buildSave(null).withHouseAwarded(stateAfterRound8.court, houseBox)
        housesByCourt = nextSave.housesByCourt
        hasPlayedOnce = true
        gameState = finished
        onSave(nextSave)
        if (!finishNotified) {
            finishNotified = true
            onGameFinished()
        }
        emitSound(EngklekSound.HOUSE)
        currentScreen = EngklekScreen.FINISHED
    }

    fun applyTossOutcome(outcome: TossOutcome, fromPos: Offset, layout: EngklekCourtLayout) {
        when (outcome) {
            is TossOutcome.Cancelled -> Unit
            is TossOutcome.Hit -> {
                emitSound(EngklekSound.TOSS)
                val targetPos = layout.toScreen(outcome.landingPoint)
                if (outcome.firstTossLandedNow && !roundStartedNotified) {
                    roundStartedNotified = true
                    onRoundStarted()
                }
                // Persist landed state immediately so rotation/exit mid-flight never loses the toss.
                onSave(buildSave(outcome.state))
                controller.startTossFlight(fromPos, targetPos, wasMiss = false) {
                    emitSound(EngklekSound.LAND)
                    gameState = outcome.state
                    if (outcome.state.targetBox == 1) {
                        markHintOnce(EngklekSave.HINT_FIRST_HOP, EngklekStrings.FIRST_HOP)
                    }
                }
            }
            is TossOutcome.Miss -> {
                emitSound(EngklekSound.TOSS)
                val targetPos = layout.toScreen(outcome.landingPoint)
                onSave(buildSave(outcome.state))
                controller.startTossFlight(fromPos, targetPos, wasMiss = true) {
                    gameState = outcome.state
                    showWhisper(
                        if (outcome.turnPassed) {
                            EngklekStrings.turnLabel(outcome.state.currentPlayer)
                        } else {
                            EngklekStrings.MISS
                        }
                    )
                }
            }
        }
    }

    fun handleHopOutcome(outcome: HopOutcome, box: Int, layout: EngklekCourtLayout) {
        when (outcome) {
            is HopOutcome.Ignored -> Unit
            is HopOutcome.PickedUp -> {
                emitSound(EngklekSound.PICKUP)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                controller.clearHint()
                controller.triggerPickupJump(layout.boxCenter(box), Offset(layout.canvasWidth * 0.5f, 36f * density))
                gameState = outcome.state
                onSave(buildSave(outcome.state))
            }
            is HopOutcome.WrongStep -> {
                emitSound(EngklekSound.WOBBLE)
                controller.triggerWobble()
                gameState = outcome.state
                onSave(buildSave(outcome.state))
                showWhisper(
                    if (outcome.turnPassed) EngklekStrings.turnLabel(outcome.state.currentPlayer)
                    else EngklekStrings.WRONG_STEP
                )
            }
            is HopOutcome.Landed -> {
                emitSound(if (outcome.isRoundFinished) EngklekSound.ROUND else EngklekSound.HOP)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                controller.clearHint()
                controller.triggerLanding(box, layout.boxCenter(box), density)
                gameState = outcome.state

                when {
                    outcome.state.phase == EngklekPhase.HOUSE_THROW -> {
                        finishRoundHouse(outcome.state)
                    }
                    outcome.isRoundFinished -> {
                        onSave(buildSave(outcome.state))
                        showWhisper(EngklekStrings.roundFinished(outcome.state.targetBox))
                    }
                    outcome.isTopTurn -> {
                        onSave(buildSave(outcome.state))
                        markHintOnce(EngklekSave.HINT_TOP, EngklekStrings.TOP)
                    }
                    outcome.nextReadyForPickup -> {
                        onSave(buildSave(outcome.state))
                        markHintOnce(EngklekSave.HINT_PICKUP, EngklekStrings.PICKUP)
                    }
                    else -> {
                        onSave(buildSave(outcome.state))
                        val req = EngklekEngine.nextRequiredBoxes(outcome.state)
                        if (req.size == 2) {
                            markHintOnce(EngklekSave.HINT_DOUBLE_STEP, EngklekStrings.DOUBLE_STEP)
                        }
                    }
                }
            }
        }
    }

    fun startNewGame() {
        val unfinished = save.activeGame?.takeIf { !it.isFinished && it.firstTossLanded }
        if (unfinished != null) {
            gameState = EngklekEngine.sanitizeForResume(unfinished)
            roundStartedNotified = true
            currentScreen = EngklekScreen.PLAY
            return
        }
        if (!canStartRound) {
            startBlockedMessage = if (dailyLimitReached) {
                EngklekStrings.PLAY_AGAIN_TOMORROW
            } else {
                EngklekStrings.NEED_TICKET
            }
            return
        }
        startBlockedMessage = null
        val fresh = EngklekEngine.createGame(
            court = chosenCourt,
            mode = chosenMode,
            level = chosenLevel,
            gaco = chosenGaco,
            seed = System.nanoTime()
        )
        gameState = fresh
        roundStartedNotified = false
        finishNotified = false
        statusMessage = null
        currentScreen = EngklekScreen.PLAY
        onSave(buildSave(fresh))
        markHintOnce(EngklekSave.HINT_FIRST_TOSS, EngklekStrings.FIRST_TOSS)
    }

    BackHandler {
        when (currentScreen) {
            EngklekScreen.START, EngklekScreen.FINISHED -> onExit()
            EngklekScreen.PLAY -> {
                controller.resetTransient()
                onExit()
            }
            EngklekScreen.COLLECTION -> {
                if (startInCollection && returnFromCollection == EngklekScreen.START) {
                    onExit()
                } else {
                    currentScreen = returnFromCollection
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(EngklekPalette.EarthFallback)
            .testTag("egk_root")
    ) {
        val isPortrait = maxHeight >= maxWidth

        val bgBitmap by produceState<ImageBitmap?>(initialValue = null, artCache, isPortrait) {
            value = null
            value = artCache.loadBackground(isPortrait = isPortrait)
        }
        bgBitmap?.let { bmp ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scale = max(size.width / bmp.width, size.height / bmp.height)
                val drawW = (bmp.width * scale).roundToInt()
                val drawH = (bmp.height * scale).roundToInt()
                val offX = ((size.width - drawW) * 0.5f).roundToInt()
                val offY = ((size.height - drawH) * 0.5f).roundToInt()
                drawImage(bmp, dstOffset = IntOffset(offX, offY), dstSize = IntSize(drawW, drawH))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            when (currentScreen) {
                EngklekScreen.START -> {
                    val previewState = remember(chosenCourt, chosenMode, chosenLevel, chosenGaco) {
                        EngklekEngine.createGame(chosenCourt, chosenMode, chosenLevel, chosenGaco, 1L)
                    }
                    EngklekBoardCanvas(
                        gameState = previewState,
                        housesOnCourt = housesByCourt[chosenCourt].orEmpty(),
                        artCache = artCache,
                        controller = controller,
                        isPortrait = isPortrait,
                        interactive = false,
                        reducedMotion = reducedMotion,
                        keyboardFocusedBox = null,
                        onTossPullRelease = { _, _, _, _ -> },
                        onBoxTapDown = { _, _ -> },
                        onKeyboardMove = {},
                        onKeyboardSelect = {}
                    )
                    val blocked = if (!canStartRound) {
                        if (dailyLimitReached) EngklekStrings.PLAY_AGAIN_TOMORROW else EngklekStrings.NEED_TICKET
                    } else {
                        startBlockedMessage
                    }
                    EngklekStartOverlay(
                        mode = chosenMode,
                        court = chosenCourt,
                        level = chosenLevel,
                        gaco = chosenGaco,
                        reducedMotion = reducedMotion,
                        blockedReason = blocked,
                        onSelectMode = {
                            chosenMode = it
                            onSave(buildSave(save.activeGame, nextMode = it))
                        },
                        onSelectCourt = {
                            chosenCourt = it
                            onSave(buildSave(save.activeGame, nextCourt = it))
                        },
                        onSelectLevel = {
                            chosenLevel = it
                            onSave(buildSave(save.activeGame, nextLevel = it))
                        },
                        onSelectGaco = {
                            chosenGaco = it
                            onSave(buildSave(save.activeGame, nextGaco = it))
                        },
                        onStartPlay = ::startNewGame,
                        onOpenCollection = {
                            returnFromCollection = EngklekScreen.START
                            currentScreen = EngklekScreen.COLLECTION
                        },
                        onBack = onExit
                    )
                }

                EngklekScreen.PLAY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("egk_play_screen")
                            .padding(horizontal = if (isPortrait) 6.dp else 12.dp, vertical = 6.dp)
                    ) {
                        // Top bar: round back button + target pill (+ turn pill in Berdua)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EgkRoundBackButton(
                                onClick = {
                                    controller.resetTransient()
                                    onExit()
                                },
                                reducedMotion = reducedMotion,
                                modifier = Modifier.testTag("egk_play_back_btn")
                            )
                            EgkTitlePill(
                                title = EngklekStrings.targetPill(gameState.targetBox),
                                accentActive = true,
                                modifier = Modifier.testTag("egk_target_pill")
                            )
                            if (gameState.mode == EngklekMode.TWO_PLAYER) {
                                EgkTitlePill(
                                    title = EngklekStrings.turnLabel(gameState.currentPlayer),
                                    compact = true
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            AnimatedVisibility(visible = statusMessage != null, enter = fadeIn(), exit = fadeOut()) {
                                statusMessage?.let { EgkStatusWhisperPill(it) }
                            }
                            MiniGameHelpAndSettingsRow(
                                onOpenHelp = { showHelp = true },
                                onOpenSettings = { showSettings = true }
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            EngklekBoardCanvas(
                                gameState = gameState,
                                housesOnCourt = housesByCourt[gameState.court].orEmpty(),
                                artCache = artCache,
                                controller = controller,
                                isPortrait = isPortrait,
                                interactive = true,
                                reducedMotion = reducedMotion,
                                keyboardFocusedBox = keyboardFocusedBox,
                                onTossPullRelease = { pullX, pullY, maxPull, layout ->
                                    val outcome = EngklekEngine.toss(gameState, pullX, pullY, maxPull)
                                    applyTossOutcome(outcome, layout.gacoRestSpot, layout)
                                },
                                onBoxTapDown = { box, layout ->
                                    val outcome = EngklekEngine.tapBox(gameState, box, System.currentTimeMillis())
                                    handleHopOutcome(outcome, box, layout)
                                },
                                onKeyboardMove = { delta ->
                                    val cur = keyboardFocusedBox ?: 1
                                    keyboardFocusedBox = (cur + delta).coerceIn(0, 9)
                                },
                                onKeyboardSelect = {
                                    if (gameState.phase == EngklekPhase.TOSS) {
                                        val out = EngklekEngine.tossDirectToTarget(gameState)
                                        if (out is TossOutcome.Hit) {
                                            emitSound(EngklekSound.TOSS)
                                            if (out.firstTossLandedNow && !roundStartedNotified) {
                                                roundStartedNotified = true
                                                onRoundStarted()
                                            }
                                            gameState = out.state
                                            onSave(buildSave(out.state))
                                            emitSound(EngklekSound.LAND)
                                        }
                                    } else {
                                        val box = keyboardFocusedBox
                                            ?: EngklekEngine.nextRequiredBoxes(gameState).firstOrNull()
                                            ?: return@EngklekBoardCanvas
                                        val out = EngklekEngine.tapDoubleStepTogether(
                                            gameState,
                                            box,
                                            System.currentTimeMillis()
                                        )
                                        val dummyLayout = EngklekCourtLayout.compute(
                                            gameState.court, isPortrait, 400f, 400f, density
                                        )
                                        handleHopOutcome(out, box, dummyLayout)
                                    }
                                }
                            )

                            // Accessible "Lempar" button (>= 64dp) during TOSS for easy one-tap/TalkBack/keyboard throw
                            if (gameState.phase == EngklekPhase.TOSS && !controller.isTossFlying) {
                                EgkPillButton(
                                    text = EngklekStrings.BTN_THROW,
                                    onClick = {
                                        val out = EngklekEngine.tossDirectToTarget(gameState)
                                        if (out is TossOutcome.Hit) {
                                            emitSound(EngklekSound.TOSS)
                                            if (out.firstTossLandedNow && !roundStartedNotified) {
                                                roundStartedNotified = true
                                                onRoundStarted()
                                            }
                                            gameState = out.state
                                            onSave(buildSave(out.state))
                                            emitSound(EngklekSound.LAND)
                                            if (out.state.targetBox == 1) {
                                                markHintOnce(EngklekSave.HINT_FIRST_HOP, EngklekStrings.FIRST_HOP)
                                            }
                                        }
                                    },
                                    primary = true,
                                    reducedMotion = reducedMotion,
                                    minHeight = 64.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                        .widthIn(min = 132.dp)
                                        .testTag("egk_throw_btn")
                                )
                            }
                        }
                    }
                }

                EngklekScreen.FINISHED -> {
                    EngklekFinishedScreen(
                        finalState = gameState,
                        reducedMotion = reducedMotion,
                        onViewCollection = {
                            returnFromCollection = EngklekScreen.FINISHED
                            currentScreen = EngklekScreen.COLLECTION
                        },
                        onDone = onExit
                    )
                }

                EngklekScreen.COLLECTION -> {
                    EngklekRumahkuScreen(
                        housesByCourt = housesByCourt,
                        reducedMotion = reducedMotion,
                        onBack = {
                            if (startInCollection && returnFromCollection == EngklekScreen.START) {
                                onExit()
                            } else {
                                currentScreen = returnFromCollection
                            }
                        }
                    )
                }
            }
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = "Engklek",
                steps = listOf(
                    "Lempar gaco ke petak yang sedang menyala.",
                    "Lompat ke setiap petak dengan tenang tanpa menginjak petak tempat gaco.",
                    "Saat kembali, ambil gaco lalu lanjut ke petak berikutnya.",
                    "Jika selesai satu putaran, kamu bisa memilih satu petak jadi rumah."
                ),
                tip = "Tip: Kamu bisa mengetuk tombol Lempar atau tarik gaco ke arah petak.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = "Engklek",
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    returnFromCollection = currentScreen
                    currentScreen = EngklekScreen.COLLECTION
                },
                collectionLabel = "Rumahku",
                onResetGame = if (currentScreen == EngklekScreen.PLAY) {
                    {
                        controller.resetTransient()
                        val fresh = EngklekEngine.createGame(
                            court = gameState.court,
                            mode = gameState.mode,
                            level = gameState.level,
                            gaco = gameState.gaco,
                            seed = System.nanoTime()
                        )
                        gameState = fresh
                        finishNotified = false
                        statusMessage = null
                        onSave(buildSave(fresh))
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
