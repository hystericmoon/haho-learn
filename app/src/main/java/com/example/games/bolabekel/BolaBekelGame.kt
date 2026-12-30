package com.example.games.bolabekel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.games.common.MiniGameHelpAndSettingsRow
import com.example.games.common.MiniGameHelpDialog
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.components.isLowRam
import com.example.ui.components.rememberPicture

private enum class BolaBekelScreen {
    START,
    PLAY,
    FINISHED,
    COLLECTION
}

/**
 * Self-contained traditional Indonesian Bola Bekel mini game.
 * Zero storage, network, or audio hardware access inside this package —
 * everything flows through callbacks to [BolaBekelHost].
 */
@Composable
fun BolaBekelGame(
    save: BolaBekelSave,
    onSave: (BolaBekelSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (BolaBekelSound) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val artCache = remember(context.resources) { BolaBekelArtCache(context.resources, context.isLowRam()) }
    val controller = remember { BolaBekelMotionController() }
    controller.reducedMotion = reducedMotion

    DisposableEffect(artCache) {
        onDispose { artCache.release() }
    }

    var localSave by remember(save.unlockedSets, save.selectedSetId, save.hintShown, save.gamesFinished) {
        mutableStateOf(save)
    }
    var activeState by remember {
        mutableStateOf(save.activeGame?.takeIf { !it.isFinished && BolaBekelEngine.isConsistent(it) })
    }
    var modeChoice by rememberSaveable { mutableStateOf(save.lastMode) }
    var countChoice by rememberSaveable { mutableStateOf(save.lastCount) }
    var speedChoice by rememberSaveable { mutableStateOf(save.lastSpeed) }

    var screen by rememberSaveable {
        mutableStateOf(
            when {
                startInCollection -> BolaBekelScreen.COLLECTION
                activeState != null -> BolaBekelScreen.PLAY
                else -> BolaBekelScreen.START
            }
        )
    }
    var previousScreenBeforeCollection by rememberSaveable { mutableStateOf(BolaBekelScreen.START) }
    var noticeText by remember { mutableStateOf<String?>(null) }
    var newlyUnlocked by remember { mutableStateOf<BolaBekelSet?>(null) }
    var roundStartedNotified by remember { mutableStateOf(activeState?.firstTossMade == true) }
    var finishedNotified by remember { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (BolaBekelSound) -> Unit = { if (soundEnabled) onSound(it) }

    val previewState = activeState ?: remember(countChoice, modeChoice, speedChoice) {
        BolaBekelEngine.createGame(countChoice, modeChoice, speedChoice)
    }
    val currentState = activeState ?: previewState

    fun persist(nextGame: BolaBekelState?, nextSave: BolaBekelSave = localSave) {
        val updated = nextSave.copy(
            lastMode = modeChoice,
            lastCount = countChoice,
            lastSpeed = speedChoice,
            activeGame = nextGame?.takeIf { !it.isFinished }
        )
        localSave = updated
        onSave(updated)
    }

    fun handleFinished(finishedState: BolaBekelState) {
        if (finishedNotified) return
        finishedNotified = true
        controller.stopBall()
        activeState = finishedState
        val (unlockedSave, unlockedSet) = localSave.unlockNextSet()
        newlyUnlocked = unlockedSet
        persist(nextGame = null, nextSave = unlockedSave)
        emitSound(BolaBekelSound.FINISH)
        onGameFinished()
        screen = BolaBekelScreen.FINISHED
    }

    fun noticeFor(notice: BolaBekelNotice, targetLeft: Int = 0): String? = when (notice) {
        BolaBekelNotice.NONE -> null
        BolaBekelNotice.TOSS_FIRST -> BolaBekelStrings.TOSS_FIRST
        BolaBekelNotice.PICK_MORE -> BolaBekelStrings.pickMore(targetLeft.coerceAtLeast(1))
        BolaBekelNotice.ENOUGH_PICKED -> BolaBekelStrings.ENOUGH_PICKED
        BolaBekelNotice.CAUGHT -> BolaBekelStrings.CAUGHT
        BolaBekelNotice.STAGE_UP -> BolaBekelStrings.STAGE_UP
        BolaBekelNotice.BALL_DROPPED -> BolaBekelStrings.BALL_DROPPED
        BolaBekelNotice.TURN_SWITCH -> BolaBekelStrings.TURN_SWITCH
    }

    fun doToss() {
        val st = activeState ?: return
        val wasFirst = !st.firstTossMade
        val res = BolaBekelEngine.tossBall(st)
        if (!res.accepted) {
            emitSound(BolaBekelSound.INVALID)
            return
        }
        if (wasFirst && !roundStartedNotified) {
            roundStartedNotified = true
            onRoundStarted()
        }
        activeState = res.state
        noticeText = null
        val updatedSave = if (!localSave.hintShown) localSave.copy(hintShown = true) else localSave
        persist(res.state, updatedSave)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        emitSound(BolaBekelSound.TOSS)
        controller.startToss(res.state.speed.flightSeconds)
    }

    fun doPickSeed(seedId: Int) {
        val st = activeState ?: return
        val seedObj = st.seeds.firstOrNull { it.id == seedId }
        val res = BolaBekelEngine.pickSeed(st, seedId)
        if (!res.accepted) {
            noticeText = noticeFor(res.state.lastNotice, st.currentTargetPick - st.pickedIdsThisToss.size)
            emitSound(BolaBekelSound.INVALID)
            return
        }
        activeState = res.state
        if (seedObj != null) controller.spawnSparkle(seedObj.x, seedObj.y, colorIndex = seedId)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        emitSound(BolaBekelSound.PICK)
        val remaining = res.state.currentTargetPick - res.state.pickedIdsThisToss.size
        noticeText = if (remaining <= 0) "Siap! Ketuk Tangkap." else null
    }

    fun doPickNext() {
        val st = activeState ?: return
        val next = st.seeds.firstOrNull { !it.collected && it.id !in st.pickedIdsThisToss } ?: return
        doPickSeed(next.id)
    }

    fun doCatch() {
        val st = activeState ?: return
        val res = BolaBekelEngine.catchBall(st)
        if (!res.accepted) {
            val left = st.currentTargetPick - st.pickedIdsThisToss.size
            noticeText = noticeFor(res.state.lastNotice, left)
            emitSound(BolaBekelSound.INVALID)
            return
        }
        controller.stopBall()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (res.state.isFinished) {
            handleFinished(res.state)
            return
        }
        activeState = res.state
        noticeText = noticeFor(res.state.lastNotice)
        emitSound(if (res.stageCleared) BolaBekelSound.STAGE_UP else BolaBekelSound.CATCH)
        persist(res.state)
    }

    // Wire bounce & flight-end callbacks on the motion controller
    controller.onBounce = { emitSound(BolaBekelSound.BOUNCE) }
    controller.onFlightComplete = {
        val st = activeState
        if (st != null && st.phase == BolaBekelPhase.IN_AIR) {
            val res = BolaBekelEngine.dropBall(st)
            if (res.state.isFinished) {
                handleFinished(res.state)
            } else {
                activeState = res.state
                noticeText = noticeFor(res.state.lastNotice)
                emitSound(
                    when {
                        res.stageCleared -> BolaBekelSound.STAGE_UP
                        res.autoCaught -> BolaBekelSound.CATCH
                        else -> BolaBekelSound.DROP
                    }
                )
                persist(res.state)
            }
        }
    }

    // Idle gentle pulse on bounce pad before first toss
    LaunchedEffect(screen, localSave.hintShown, currentState.firstTossMade, currentState.phase, reducedMotion) {
        val show = screen == BolaBekelScreen.PLAY &&
            !reducedMotion &&
            !localSave.hintShown &&
            !currentState.firstTossMade &&
            currentState.phase == BolaBekelPhase.READY
        controller.requestHint(show)
    }

    BackHandler {
        when (screen) {
            BolaBekelScreen.COLLECTION -> screen = previousScreenBeforeCollection
            BolaBekelScreen.FINISHED, BolaBekelScreen.PLAY, BolaBekelScreen.START -> onExit()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BolaBekelPalette.GroundFallback)
    ) {
        val isLandscape = maxWidth > maxHeight
        val isPhoneLandscape = isLandscape && maxHeight < 500.dp
        val isNarrowPhone = maxWidth < 400.dp

        val bg = remember(isLandscape) { artCache.background(isLandscape) }
        if (bg != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawImage(
                    image = bg,
                    dstSize = IntSize(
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
            if (screen == BolaBekelScreen.PLAY) {
                val turnPillText = when (currentState.mode) {
                    BolaBekelMode.SENDIRI ->
                        "${BolaBekelStrings.TURN_YOU} ${currentState.stageNumber}/${currentState.totalStages}"
                    BolaBekelMode.BERDUA ->
                        (if (currentState.currentTurn == BolaBekelPlayer.PEMAIN_1) {
                            BolaBekelStrings.TURN_P1
                        } else {
                            BolaBekelStrings.TURN_P2
                        }) + " · ${currentState.stageNumber}/${currentState.totalStages}"
                }
                val targetPillText = "Ambil ${currentState.currentTargetPick}"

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
                            BklBackButton(onClick = onExit)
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
                            BklPill(
                                text = turnPillText,
                                leading = {
                                    Image(
                                        painter = rememberPicture(BolaBekelArtCache.ballResId(localSave.selectedSet.ball)),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                            BklPill(
                                text = targetPillText,
                                fillColor = BolaBekelPalette.SelectedTint,
                                lipColor = BolaBekelPalette.SelectedLip,
                                leading = {
                                    Image(
                                        painter = rememberPicture(BolaBekelArtCache.seedResId(localSave.selectedSet.seed)),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isPhoneLandscape) 4.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BklBackButton(onClick = onExit)

                        BklPill(
                            text = turnPillText,
                            leading = {
                                Image(
                                    painter = rememberPicture(BolaBekelArtCache.ballResId(localSave.selectedSet.ball)),
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )

                        Spacer(Modifier.weight(1f))

                        BklPill(
                            text = targetPillText,
                            fillColor = BolaBekelPalette.SelectedTint,
                            lipColor = BolaBekelPalette.SelectedLip,
                            leading = {
                                Image(
                                    painter = rememberPicture(BolaBekelArtCache.seedResId(localSave.selectedSet.seed)),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )

                        MiniGameHelpAndSettingsRow(
                            onOpenHelp = { showHelp = true },
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }

                val hintBanner = noticeText ?: if (!localSave.hintShown && !currentState.firstTossMade) {
                    BolaBekelStrings.FIRST_HINT
                } else {
                    null
                }
                if (hintBanner != null && !isPhoneLandscape) {
                    Text(
                        text = hintBanner,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = BklBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BolaBekelPalette.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp)
                            .bklClaySurface(
                                fillColor = BolaBekelPalette.CreamSurface.copy(alpha = 0.94f),
                                lipColor = BolaBekelPalette.CardLip,
                                cornerRadius = 16.dp,
                                lipHeight = 2.dp
                            )
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                BolaBekelBoardCanvas(
                    state = currentState,
                    bekelSet = localSave.selectedSet,
                    artCache = artCache,
                    controller = controller,
                    interactive = screen == BolaBekelScreen.PLAY && !currentState.isFinished,
                    isLandscape = isLandscape,
                    onToss = ::doToss,
                    onPickSeed = ::doPickSeed,
                    onCatch = ::doCatch,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (screen == BolaBekelScreen.PLAY) {
                BolaBekelControlsBar(
                    state = currentState,
                    enabled = !currentState.isFinished,
                    isCompact = isPhoneLandscape || isNarrowPhone,
                    onToss = ::doToss,
                    onPickNext = ::doPickNext,
                    onCatch = ::doCatch
                )
            }
        }

        LaunchedEffect(screen) {
            if (screen == BolaBekelScreen.FINISHED && !reducedMotion) {
                controller.spawnConfetti(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        }

        when (screen) {
            BolaBekelScreen.START -> BolaBekelStartOverlay(
                mode = modeChoice,
                count = countChoice,
                speed = speedChoice,
                canStartRound = canStartRound,
                dailyLimitReached = dailyLimitReached,
                onSelectMode = {
                    modeChoice = it
                    persist(activeState)
                },
                onSelectCount = {
                    countChoice = it
                    persist(activeState)
                },
                onSelectSpeed = {
                    speedChoice = it
                    persist(activeState)
                },
                onStart = {
                    if (!canStartRound) return@BolaBekelStartOverlay
                    val fresh = BolaBekelEngine.createGame(
                        count = countChoice,
                        mode = modeChoice,
                        speed = speedChoice,
                        seed = System.nanoTime() and 0x7FFFFFL
                    )
                    activeState = fresh
                    noticeText = null
                    newlyUnlocked = null
                    finishedNotified = false
                    roundStartedNotified = false
                    controller.stopBall()
                    persist(fresh)
                    screen = BolaBekelScreen.PLAY
                },
                onOpenCollection = {
                    previousScreenBeforeCollection = BolaBekelScreen.START
                    screen = BolaBekelScreen.COLLECTION
                },
                onExit = onExit,
                isPhoneLandscape = isPhoneLandscape
            )

            BolaBekelScreen.FINISHED -> BolaBekelFinishedOverlay(
                state = currentState,
                bekelSet = localSave.selectedSet,
                newlyUnlocked = newlyUnlocked,
                onOpenCollection = {
                    previousScreenBeforeCollection = BolaBekelScreen.FINISHED
                    screen = BolaBekelScreen.COLLECTION
                },
                onDone = onExit,
                isNarrowPhone = isNarrowPhone
            )

            BolaBekelScreen.COLLECTION -> BolaBekelCollectionScreen(
                unlockedIds = localSave.unlockedSets,
                selectedId = localSave.selectedSet.id,
                onSelect = { chosen ->
                    val updated = localSave.copy(selectedSetId = chosen.id)
                    localSave = updated
                    onSave(updated)
                },
                onBack = { screen = previousScreenBeforeCollection }
            )

            BolaBekelScreen.PLAY -> Unit
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = BolaBekelStrings.TITLE,
                steps = listOf(
                    "Ketuk Lempar Bola (atau bantalan kuning) agar bola memantul ke atas.",
                    "Saat bola di udara, ketuk biji bekel sesuai jumlah tahap yang diminta.",
                    "Setelah biji cukup, ketuk Tangkap sebelum bola jatuh.",
                    "Selesaikan semua tahap (ambil 1, 2, 3, lalu semua biji) untuk menang."
                ),
                tip = "Tip: Pilih kecepatan Santai agar bola memantul lebih lama dan tertangkap otomatis.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = BolaBekelStrings.TITLE,
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    previousScreenBeforeCollection = screen
                    screen = BolaBekelScreen.COLLECTION
                },
                collectionLabel = BolaBekelStrings.COLLECTION,
                onResetGame = if (screen == BolaBekelScreen.PLAY) {
                    {
                        val fresh = BolaBekelEngine.createGame(
                            count = countChoice,
                            mode = modeChoice,
                            speed = speedChoice,
                            seed = System.nanoTime() and 0x7FFFFFL
                        )
                        activeState = fresh
                        noticeText = null
                        newlyUnlocked = null
                        finishedNotified = false
                        controller.stopBall()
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
