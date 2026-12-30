package com.example.games.kelereng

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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.games.common.MiniGameHelpAndSettingsRow
import com.example.games.common.MiniGameHelpDialog
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.components.isLowRam
import com.example.ui.components.rememberPicture
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private enum class KelerengScreen {
    START,
    PLAY,
    FINISHED,
    COLLECTION
}

/**
 * Self-contained traditional Indonesian Kelereng / Gundu mini game.
 * Zero storage, network, or audio hardware access inside this package —
 * everything flows through callbacks to [KelerengHost].
 */
@Composable
fun KelerengGame(
    save: KelerengSave,
    onSave: (KelerengSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (KelerengSound) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val artCache = remember(context.resources) { KelerengArtCache(context.resources, context.isLowRam()) }
    val controller = remember { KelerengMotionController() }
    controller.reducedMotion = reducedMotion

    DisposableEffect(artCache) {
        onDispose { artCache.release() }
    }

    var localSave by remember(save.unlockedSets, save.selectedSetId, save.hintShown, save.gamesFinished) {
        mutableStateOf(save)
    }
    var activeState by remember {
        mutableStateOf(save.activeGame?.takeIf { !it.isFinished && KelerengEngine.isConsistent(it) })
    }
    var modeChoice by rememberSaveable { mutableStateOf(save.lastMode) }
    var boardSizeChoice by rememberSaveable { mutableStateOf(save.lastBoardSize) }
    var levelChoice by rememberSaveable { mutableStateOf(save.lastLevel) }

    var screen by rememberSaveable {
        mutableStateOf(
            when {
                startInCollection -> KelerengScreen.COLLECTION
                activeState != null -> KelerengScreen.PLAY
                else -> KelerengScreen.START
            }
        )
    }
    var previousScreenBeforeCollection by rememberSaveable { mutableStateOf(KelerengScreen.START) }
    var isAnimatingShot by remember { mutableStateOf(false) }
    var noticeText by remember { mutableStateOf<String?>(null) }
    var newlyUnlocked by remember { mutableStateOf<KelerengMarbleSet?>(null) }
    var roundStartedNotified by remember { mutableStateOf(activeState?.firstShotMade == true) }
    var finishedNotified by remember { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (KelerengSound) -> Unit = { if (soundEnabled) onSound(it) }

    // Accessible tap/keyboard aim controls synced with preview arc
    var aimAngleDeg by remember { mutableFloatStateOf(0f) }
    var aimPower by remember { mutableFloatStateOf(0.70f) }
    var showAimPreview by remember { mutableStateOf(false) }

    val previewState = activeState ?: remember(boardSizeChoice, modeChoice, levelChoice) {
        KelerengEngine.createGame(boardSizeChoice, modeChoice, levelChoice)
    }
    val currentState = activeState ?: previewState
    val isHahoTurn = currentState.mode == KelerengMode.LAWAN_HAHO &&
        currentState.currentTurn == KelerengPlayer.PEMAIN_2 &&
        !currentState.isFinished &&
        screen == KelerengScreen.PLAY

    fun persist(nextGame: KelerengState?, nextSave: KelerengSave = localSave) {
        val updated = nextSave.copy(
            lastMode = modeChoice,
            lastBoardSize = boardSizeChoice,
            lastLevel = levelChoice,
            activeGame = nextGame?.takeIf { !it.isFinished }
        )
        localSave = updated
        onSave(updated)
    }

    fun handleFinished(finishedState: KelerengState) {
        if (finishedNotified) return
        finishedNotified = true
        activeState = finishedState
        val (unlockedSave, unlockedSet) = localSave.unlockNextSet()
        newlyUnlocked = unlockedSet
        persist(nextGame = null, nextSave = unlockedSave)
        emitSound(KelerengSound.FINISH)
        onGameFinished()
        screen = KelerengScreen.FINISHED
    }

    fun fireShot(shot: KelerengShot) {
        val st = activeState ?: return
        if (isAnimatingShot || st.isFinished) return

        val wasFirstShot = !st.firstShotMade
        val result = KelerengEngine.applyShot(st, shot, recordFrames = !reducedMotion)
        if (!result.accepted) {
            noticeText = KelerengStrings.PULL_LONGER
            emitSound(KelerengSound.INVALID)
            return
        }

        if (wasFirstShot && !roundStartedNotified) {
            roundStartedNotified = true
            onRoundStarted()
        }

        showAimPreview = false
        noticeText = null
        controller.requestHint(false)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        emitSound(KelerengSound.FLICK)
        isAnimatingShot = true

        val updatedSave = if (!localSave.hintShown) localSave.copy(hintShown = true) else localSave
        val shooterOwner = st.currentTurn

        controller.startShotPlayback(
            shotFrames = result.frames,
            shooterOwner = shooterOwner,
            soundCallback = emitSound,
            onComplete = {
                isAnimatingShot = false
                if (result.knockedOutIds.isNotEmpty()) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                noticeText = when (result.state.lastNotice) {
                    KelerengNotice.BONUS_TURN -> KelerengStrings.BONUS_TURN
                    KelerengNotice.SHOOTER_IN_RING -> KelerengStrings.SHOOTER_IN_RING
                    KelerengNotice.MISS_TURN -> KelerengStrings.MISS_TURN
                    KelerengNotice.PULL_LONGER -> KelerengStrings.PULL_LONGER
                    KelerengNotice.NONE -> null
                }
                aimAngleDeg = 0f
                if (result.state.isFinished) {
                    handleFinished(result.state)
                } else {
                    if (!result.bonusTurn) emitSound(KelerengSound.TURN)
                    activeState = result.state
                    persist(result.state, updatedSave)
                }
            }
        )
    }

    // Idle gentle hint on very first shot
    LaunchedEffect(screen, localSave.hintShown, currentState.firstShotMade, isHahoTurn, isAnimatingShot, reducedMotion) {
        val show = screen == KelerengScreen.PLAY &&
            !reducedMotion &&
            !localSave.hintShown &&
            !currentState.firstShotMade &&
            !isHahoTurn &&
            !isAnimatingShot
        controller.requestHint(show)
    }

    // Gentle calm Haho turn delay
    LaunchedEffect(isHahoTurn, isAnimatingShot, activeState?.totalShots) {
        if (!isHahoTurn || isAnimatingShot) return@LaunchedEffect
        val st = activeState ?: return@LaunchedEffect
        delay(if (reducedMotion) 250L else 700L)
        val aiShot = KelerengEngine.chooseAiShot(st)
        if (aiShot != null) {
            fireShot(aiShot)
        }
    }

    BackHandler {
        when (screen) {
            KelerengScreen.COLLECTION -> screen = previousScreenBeforeCollection
            KelerengScreen.FINISHED, KelerengScreen.PLAY, KelerengScreen.START -> onExit()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(KelerengPalette.GroundFallback)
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
            if (screen == KelerengScreen.PLAY) {
                val turnLabel = when {
                    currentState.mode == KelerengMode.LAWAN_HAHO ->
                        if (currentState.currentTurn == KelerengPlayer.PEMAIN_1) {
                            KelerengStrings.TURN_YOU
                        } else {
                            KelerengStrings.TURN_HAHO
                        }
                    currentState.currentTurn == KelerengPlayer.PEMAIN_1 -> KelerengStrings.TURN_P1
                    else -> KelerengStrings.TURN_P2
                }

                // Clean top HUD row (splits cleanly on narrow portrait phones so ? and ⚙ stay on-screen)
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
                            KlrBackButton(onClick = onExit)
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
                            KlrPill(
                                text = turnLabel,
                                fillColor = if (currentState.currentTurn == KelerengPlayer.PEMAIN_1) {
                                    KelerengPalette.CreamSurface
                                } else {
                                    KelerengPalette.SelectedTint
                                },
                                leading = {
                                    if (currentState.mode == KelerengMode.LAWAN_HAHO &&
                                        currentState.currentTurn == KelerengPlayer.PEMAIN_2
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
                                                KelerengArtCache.spriteResId(
                                                    if (currentState.currentTurn == KelerengPlayer.PEMAIN_1) {
                                                        localSave.selectedSet.p1Shooter
                                                    } else {
                                                        localSave.selectedSet.p2Shooter
                                                    }
                                                )
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                            KlrPill(
                                text = "${currentState.scoreP1} : ${currentState.scoreP2}",
                                fillColor = KelerengPalette.CreamSurface,
                                leading = {
                                    Image(
                                        painter = rememberPicture(
                                            KelerengArtCache.spriteResId(localSave.selectedSet.p1Shooter)
                                        ),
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
                        KlrBackButton(onClick = onExit)

                        KlrPill(
                            text = turnLabel,
                            fillColor = if (currentState.currentTurn == KelerengPlayer.PEMAIN_1) {
                                KelerengPalette.CreamSurface
                            } else {
                                KelerengPalette.SelectedTint
                            },
                            leading = {
                                if (currentState.mode == KelerengMode.LAWAN_HAHO &&
                                    currentState.currentTurn == KelerengPlayer.PEMAIN_2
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
                                            KelerengArtCache.spriteResId(
                                                if (currentState.currentTurn == KelerengPlayer.PEMAIN_1) {
                                                    localSave.selectedSet.p1Shooter
                                                } else {
                                                    localSave.selectedSet.p2Shooter
                                                }
                                            )
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )

                        Spacer(Modifier.weight(1f))

                        KlrPill(
                            text = "${currentState.scoreP1} : ${currentState.scoreP2}",
                            fillColor = KelerengPalette.CreamSurface,
                            leading = {
                                Image(
                                    painter = rememberPicture(
                                        KelerengArtCache.spriteResId(localSave.selectedSet.p1Shooter)
                                    ),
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

                // Gentle status / first-game tip line
                val hintBanner = noticeText ?: if (!localSave.hintShown && !currentState.firstShotMade) {
                    KelerengStrings.FIRST_HINT
                } else {
                    null
                }
                if (hintBanner != null && !isPhoneLandscape) {
                    Text(
                        text = hintBanner,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = KlrBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KelerengPalette.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp)
                            .klrClaySurface(
                                fillColor = KelerengPalette.CreamSurface.copy(alpha = 0.94f),
                                lipColor = KelerengPalette.CardLip,
                                cornerRadius = 16.dp,
                                lipHeight = 2.dp
                            )
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }

            // Main court Canvas fills the remaining viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                KelerengBoardCanvas(
                    state = currentState,
                    marbleSet = localSave.selectedSet,
                    artCache = artCache,
                    controller = controller,
                    interactive = screen == KelerengScreen.PLAY && !isHahoTurn && !isAnimatingShot && !currentState.isFinished,
                    isLandscape = isLandscape,
                    aimAngleDeg = aimAngleDeg,
                    aimPower = aimPower,
                    showAimPreview = showAimPreview,
                    onAdjustAimDeg = {
                        aimAngleDeg = it
                        showAimPreview = true
                        emitSound(KelerengSound.AIM)
                    },
                    onAdjustPower = {
                        aimPower = it
                        showAimPreview = true
                        emitSound(KelerengSound.AIM)
                    },
                    onShoot = ::fireShot,
                    onTooShortPull = {
                        noticeText = KelerengStrings.PULL_LONGER
                        emitSound(KelerengSound.INVALID)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (screen == KelerengScreen.PLAY) {
                val controlsEnabled = !isHahoTurn && !isAnimatingShot && !currentState.isFinished
                KelerengAimControls(
                    aimPower = aimPower,
                    enabled = controlsEnabled,
                    isCompact = isPhoneLandscape || isNarrowPhone,
                    isLandscape = isLandscape,
                    onAimLeft = {
                        aimAngleDeg = (aimAngleDeg - 7f).coerceIn(-56f, 56f)
                        showAimPreview = true
                        emitSound(KelerengSound.AIM)
                    },
                    onAimRight = {
                        aimAngleDeg = (aimAngleDeg + 7f).coerceIn(-56f, 56f)
                        showAimPreview = true
                        emitSound(KelerengSound.AIM)
                    },
                    onSelectPower = {
                        aimPower = it
                        showAimPreview = true
                        emitSound(KelerengSound.AIM)
                    },
                    onShoot = {
                        val rad = Math.toRadians((aimAngleDeg - 90f).toDouble())
                        fireShot(KelerengShot(cos(rad).toFloat(), sin(rad).toFloat(), aimPower))
                    }
                )
            }
        }

        // Gentle confetti burst on Finish
        LaunchedEffect(screen) {
            if (screen == KelerengScreen.FINISHED && !reducedMotion) {
                controller.spawnConfetti(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        }

        when (screen) {
            KelerengScreen.START -> KelerengStartOverlay(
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
                    if (!canStartRound) return@KelerengStartOverlay
                    val fresh = KelerengEngine.createGame(
                        boardSize = boardSizeChoice,
                        mode = modeChoice,
                        level = levelChoice,
                        seed = System.nanoTime() and 0x7FFFFFL
                    )
                    activeState = fresh
                    noticeText = null
                    newlyUnlocked = null
                    finishedNotified = false
                    roundStartedNotified = false
                    isAnimatingShot = false
                    aimAngleDeg = 0f
                    aimPower = 0.70f
                    showAimPreview = false
                    persist(fresh)
                    screen = KelerengScreen.PLAY
                },
                onOpenCollection = {
                    previousScreenBeforeCollection = KelerengScreen.START
                    screen = KelerengScreen.COLLECTION
                },
                onExit = onExit,
                isPhoneLandscape = isPhoneLandscape
            )

            KelerengScreen.FINISHED -> KelerengFinishedOverlay(
                state = currentState,
                marbleSet = localSave.selectedSet,
                newlyUnlocked = newlyUnlocked,
                onOpenCollection = {
                    previousScreenBeforeCollection = KelerengScreen.FINISHED
                    screen = KelerengScreen.COLLECTION
                },
                onDone = onExit,
                isNarrowPhone = isNarrowPhone
            )

            KelerengScreen.COLLECTION -> KelerengCollectionScreen(
                unlockedIds = localSave.unlockedSets,
                selectedId = localSave.selectedSet.id,
                onSelect = { chosen ->
                    val updated = localSave.copy(selectedSetId = chosen.id)
                    localSave = updated
                    onSave(updated)
                },
                onBack = { screen = previousScreenBeforeCollection }
            )

            KelerengScreen.PLAY -> Unit
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = KelerengStrings.TITLE,
                steps = listOf(
                    "Tarik gaco ke belakang lalu lepas, atau pakai tombol arah dan Sentil di bawah.",
                    "Arahkan gaco supaya menyentil kelereng keluar dari lingkaran kapur.",
                    "Jika ada kelereng yang keluar, kamu dapat nilai dan lanjut tembak sekali lagi.",
                    "Kumpulkan kelereng keluar paling banyak untuk menang."
                ),
                tip = "Tip: Arahkan ke kelereng yang dekat pinggir lingkaran agar lebih mudah keluar.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = KelerengStrings.TITLE,
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    previousScreenBeforeCollection = screen
                    screen = KelerengScreen.COLLECTION
                },
                collectionLabel = KelerengStrings.COLLECTION,
                onResetGame = if (screen == KelerengScreen.PLAY) {
                    {
                        val fresh = KelerengEngine.createGame(
                            boardSize = boardSizeChoice,
                            mode = modeChoice,
                            level = levelChoice,
                            seed = System.nanoTime() and 0x7FFFFFL
                        )
                        activeState = fresh
                        noticeText = null
                        newlyUnlocked = null
                        finishedNotified = false
                        isAnimatingShot = false
                        aimAngleDeg = 0f
                        aimPower = 0.70f
                        showAimPreview = false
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
