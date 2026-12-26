package com.example.games.layangan

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.games.common.MiniGameHelpAndSettingsRow
import com.example.games.common.MiniGameHelpDialog
import com.example.games.common.MiniGameSettingsDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

private enum class LayanganScreen { START, PLAY, FINISHED, COLLECTION }

/**
 * Calm traditional Indonesian paper-kite mini game entry point.
 * Pure UI + deterministic engine: zero storage, zero network, zero audio inside this package.
 */
@Composable
fun LayanganGame(
    save: LayanganSave,
    onSave: (LayanganSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (LayanganSound) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentSave by remember { mutableStateOf(save) }
    LaunchedEffect(save) {
        currentSave = save
    }

    var screen by remember {
        mutableStateOf(
            when {
                startInCollection -> LayanganScreen.COLLECTION
                save.activeGame != null && !save.activeGame.isFinished -> LayanganScreen.PLAY
                else -> LayanganScreen.START
            }
        )
    }

    var selectedMode by remember { mutableStateOf(save.lastMode) }
    var selectedShape by remember { mutableStateOf(save.lastShape) }
    var selectedSky by remember { mutableStateOf(save.lastSky) }
    var selectedLevel by remember { mutableStateOf(save.lastLevel) }

    val initialState = remember {
        save.activeGame?.takeIf { !it.isFinished } ?: LayanganEngine.createGame(
            mode = save.lastMode,
            level = save.lastLevel,
            shape = save.lastShape,
            sky = save.lastSky,
            motif = save.selectedMotif
        )
    }
    val holder = remember { LayanganLiveHolder(initialState) }
    val frameTick = remember { mutableLongStateOf(0L) }

    // Low-frequency HUD values updated ONLY when integers change (never every frame!).
    var hudAlt by remember { mutableIntStateOf(initialState.altitudeMeters) }
    var hudHoops by remember { mutableIntStateOf(initialState.hoopsCollected) }
    var hudTarget by remember { mutableIntStateOf(initialState.totalHoopsTarget) }
    var hudPlayer by remember { mutableStateOf(initialState.currentPlayer) }
    var hudPullsLeft by remember {
        mutableIntStateOf((initialState.maxPullsPerTurn - initialState.pullsUsedInTurn).coerceAtLeast(0))
    }
    var hudFeedback by remember { mutableStateOf<String?>(null) }
    var hudMode by remember { mutableStateOf(initialState.mode) }
    var roundStartedNotified by remember { mutableStateOf(initialState.hasStartedRound) }
    var unlockedOnFinish by remember { mutableStateOf<LayanganMotif?>(null) }
    var returnFromCollectionTo by remember { mutableStateOf(LayanganScreen.START) }
    var isResumed by remember { mutableStateOf(true) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (LayanganSound) -> Unit = { if (soundEnabled) onSound(it) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> {
                    isResumed = false
                    if (screen == LayanganScreen.PLAY && holder.state.hasStartedRound && !holder.state.isFinished) {
                        val updated = currentSave.copy(activeGame = holder.state)
                        currentSave = updated
                        onSave(updated)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun syncHud(st: LayanganState) {
        if (hudAlt != st.altitudeMeters) hudAlt = st.altitudeMeters
        if (hudHoops != st.hoopsCollected) hudHoops = st.hoopsCollected
        if (hudTarget != st.totalHoopsTarget) hudTarget = st.totalHoopsTarget
        if (hudPlayer != st.currentPlayer) hudPlayer = st.currentPlayer
        if (hudMode != st.mode) hudMode = st.mode
        val left = (st.maxPullsPerTurn - st.pullsUsedInTurn).coerceAtLeast(0)
        if (hudPullsLeft != left) hudPullsLeft = left
        if (hudFeedback != holder.feedbackText) hudFeedback = holder.feedbackText
    }

    fun notifyRoundStartedIfNeeded() {
        if (!roundStartedNotified) {
            roundStartedNotified = true
            onRoundStarted()
        }
    }

    // One-time gentle hints shown until the child finishes that step once
    val hintText = remember(screen, currentSave.shownHints, hudHoops, hudAlt) {
        if (screen != LayanganScreen.PLAY) return@remember null
        when {
            LayanganSave.HINT_PULL !in currentSave.shownHints -> LayanganStrings.HINT_PULL
            LayanganSave.HINT_RELEASE !in currentSave.shownHints -> LayanganStrings.HINT_RELEASE
            LayanganSave.HINT_HOOP !in currentSave.shownHints -> LayanganStrings.HINT_HOOP
            else -> null
        }
    }

    fun handleBack() {
        when (screen) {
            LayanganScreen.COLLECTION -> screen = returnFromCollectionTo
            LayanganScreen.PLAY -> {
                if (holder.state.hasStartedRound && !holder.state.isFinished) {
                    val updated = currentSave.copy(activeGame = holder.state)
                    currentSave = updated
                    onSave(updated)
                }
                onExit()
            }
            LayanganScreen.FINISHED, LayanganScreen.START -> onExit()
        }
    }

    BackHandler(onBack = ::handleBack)

    // Load sky/prop bitmaps off the main thread for the active sky & orientation
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (screen != LayanganScreen.PLAY) return@onPreviewKeyEvent false
                val down = keyEvent.type == KeyEventType.KeyDown
                val up = keyEvent.type == KeyEventType.KeyUp
                when (keyEvent.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                        holder.keyLeft = down && !up
                        true
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        holder.keyRight = down && !up
                        true
                    }
                    AndroidKeyEvent.KEYCODE_SPACE, AndroidKeyEvent.KEYCODE_ENTER, AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                        if (down && !holder.keyPull) {
                            emitSound(LayanganSound.PULL)
                            notifyRoundStartedIfNeeded()
                        } else if (up && holder.keyPull) {
                            emitSound(LayanganSound.RELEASE)
                            holder.state = LayanganEngine.registerPullCompleted(holder.state)
                        }
                        holder.keyPull = down && !up
                        true
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_DOWN, AndroidKeyEvent.KEYCODE_SHIFT_LEFT -> {
                        if (down) {
                            holder.pullPulseSec = 0f
                            holder.releasePulseSec = LayanganEngine.TAP_PULSE_SEC
                            emitSound(LayanganSound.RELEASE)
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        val isPortrait = maxHeight > maxWidth
        val activeSky = if (screen == LayanganScreen.PLAY || screen == LayanganScreen.FINISHED) {
            holder.state.sky
        } else {
            selectedSky
        }
        var artCache by remember { mutableStateOf<LayanganArtCache?>(null) }
        LaunchedEffect(activeSky, isPortrait) {
            artCache = LayanganArtCache.load(context, activeSky, isPortrait)
        }

        // 60 FPS frame loop runs ONLY during active play (or short celebration confetti)
        val shouldTick = isResumed && (screen == LayanganScreen.PLAY || (screen == LayanganScreen.FINISHED && holder.confettiActive))
        LaunchedEffect(shouldTick, reducedMotion) {
            if (!shouldTick) return@LaunchedEffect
            var lastNanos = 0L
            while (true) {
                val now = withFrameNanos { it }
                if (lastNanos == 0L) {
                    lastNanos = now
                    continue
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                if (screen == LayanganScreen.PLAY) {
                    holder.decayPulses(dt)
                    val input = holder.currentInput()
                    val result = LayanganEngine.step(holder.state, input, dt)
                    holder.state = result.state
                    if (result.state.hasStartedRound && !roundStartedNotified) {
                        notifyRoundStartedIfNeeded()
                    }
                    // Dismiss one-time hints naturally as the child tries them
                    if (input.pulling && LayanganSave.HINT_PULL !in currentSave.shownHints) {
                        currentSave = currentSave.withHintShown(LayanganSave.HINT_PULL)
                        onSave(currentSave)
                    }
                    if (!input.pulling && result.state.hasStartedRound && LayanganSave.HINT_RELEASE !in currentSave.shownHints) {
                        currentSave = currentSave.withHintShown(LayanganSave.HINT_RELEASE)
                        onSave(currentSave)
                    }

                    for (ev in result.events) {
                        when (ev) {
                            LayanganEvent.HOOP_COLLECTED -> {
                                emitSound(LayanganSound.HOOP)
                                holder.showFeedback(LayanganStrings.FEEDBACK_HOOP)
                                holder.spawnPuffBurst(
                                    result.state.kiteX,
                                    result.state.kiteY,
                                    LayanganPalette.HoopGold,
                                    count = 6
                                )
                                if (LayanganSave.HINT_HOOP !in currentSave.shownHints) {
                                    currentSave = currentSave.withHintShown(LayanganSave.HINT_HOOP)
                                }
                                holder.saveDirty = true
                            }
                            LayanganEvent.NEAR_HOOP -> {
                                holder.showFeedback(LayanganStrings.FEEDBACK_NEAR)
                            }
                            LayanganEvent.CLOUD_BRUSHED -> {
                                emitSound(LayanganSound.CLOUD)
                                holder.showFeedback(LayanganStrings.FEEDBACK_SOFT_WIND)
                                holder.spawnPuffBurst(
                                    result.state.kiteX,
                                    result.state.kiteY,
                                    Color.White,
                                    count = 5
                                )
                            }
                            LayanganEvent.SENDAREN_HUM -> {
                                emitSound(LayanganSound.HUM)
                            }
                            LayanganEvent.TURN_CHANGED -> {
                                emitSound(LayanganSound.RELEASE)
                                holder.saveDirty = true
                            }
                            LayanganEvent.GAME_FINISHED -> {
                                emitSound(LayanganSound.FINISH)
                                val (finishedSave, newMotif) = currentSave.withFlightFinished(result.state.peakAltitudeMeters)
                                currentSave = finishedSave
                                unlockedOnFinish = newMotif
                                onSave(finishedSave)
                                onGameFinished()
                                holder.spawnCelebrationConfetti()
                                screen = LayanganScreen.FINISHED
                            }
                        }
                    }

                    // Periodic gentle save during play without blocking frame rate
                    holder.elapsedSinceLastSaveSec += dt
                    if ((holder.saveDirty || holder.elapsedSinceLastSaveSec >= 3.0f) &&
                        result.state.hasStartedRound && !result.state.isFinished
                    ) {
                        holder.saveDirty = false
                        holder.elapsedSinceLastSaveSec = 0f
                        val nextSave = currentSave.copy(activeGame = result.state)
                        currentSave = nextSave
                        onSave(nextSave)
                    }
                    syncHud(result.state)
                }

                holder.stepFx(dt)
                frameTick.longValue = now
            }
        }

        // Single full-screen sky canvas (background stays visible behind all overlays!)
        LayanganBoardCanvas(
            holder = holder,
            artCache = artCache,
            frameTick = frameTick,
            reducedMotion = reducedMotion,
            interactive = screen == LayanganScreen.PLAY,
            onFirstPullOrRelease = { isPull ->
                if (isPull) {
                    emitSound(LayanganSound.PULL)
                    notifyRoundStartedIfNeeded()
                } else {
                    emitSound(LayanganSound.RELEASE)
                }
            },
            onPullReleased = {
                holder.state = LayanganEngine.registerPullCompleted(holder.state)
                holder.saveDirty = true
            }
        )

        when (screen) {
            LayanganScreen.START -> {
                LayanganStartOverlay(
                    save = currentSave,
                    selectedMode = selectedMode,
                    selectedShape = selectedShape,
                    selectedSky = selectedSky,
                    selectedLevel = selectedLevel,
                    canStartRound = canStartRound,
                    dailyLimitReached = dailyLimitReached,
                    reducedMotion = reducedMotion,
                    onSelectMode = {
                        selectedMode = it
                        currentSave = currentSave.copy(lastMode = it)
                        onSave(currentSave)
                    },
                    onSelectShape = {
                        selectedShape = it
                        holder.state = holder.state.copy(shape = it)
                        currentSave = currentSave.copy(lastShape = it)
                        onSave(currentSave)
                        frameTick.longValue++
                    },
                    onSelectSky = {
                        selectedSky = it
                        holder.state = holder.state.copy(sky = it)
                        currentSave = currentSave.copy(lastSky = it)
                        onSave(currentSave)
                        frameTick.longValue++
                    },
                    onSelectLevel = {
                        selectedLevel = it
                        currentSave = currentSave.copy(lastLevel = it)
                        onSave(currentSave)
                    },
                    onPlay = {
                        val fresh = LayanganEngine.createGame(
                            mode = selectedMode,
                            level = selectedLevel,
                            shape = selectedShape,
                            sky = selectedSky,
                            motif = currentSave.selectedMotif,
                            seed = System.nanoTime()
                        )
                        holder.state = fresh
                        holder.feedbackText = null
                        holder.confettiActive = false
                        roundStartedNotified = false
                        unlockedOnFinish = null
                        currentSave = currentSave.copy(
                            lastMode = selectedMode,
                            lastLevel = selectedLevel,
                            lastShape = selectedShape,
                            lastSky = selectedSky,
                            activeGame = null
                        )
                        onSave(currentSave)
                        syncHud(fresh)
                        screen = LayanganScreen.PLAY
                        frameTick.longValue++
                    },
                    onOpenCollection = {
                        returnFromCollectionTo = LayanganScreen.START
                        screen = LayanganScreen.COLLECTION
                    },
                    onExit = onExit
                )
            }

            LayanganScreen.PLAY -> {
                val isCompactWidth = maxWidth < 440.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Minimal calm top bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LayanganBackButton(onClick = ::handleBack, reducedMotion = reducedMotion)
                        if (hudMode == LayanganMode.TWO_PLAYER) {
                            LayanganPill(
                                text = LayanganStrings.turn(hudPlayer),
                                fillColor = LayanganPalette.SelectedTint,
                                lipColor = LayanganPalette.SelectedLip
                            )
                            LayanganPill(text = LayanganStrings.pullsLeft(hudPullsLeft))
                        } else {
                            LayanganPill(
                                text = LayanganStrings.hoops(hudHoops, hudTarget),
                                fillColor = LayanganPalette.SelectedTint,
                                lipColor = LayanganPalette.SelectedLip
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        LayanganPill(
                            text = LayanganStrings.altitude(hudAlt),
                            modifier = Modifier.semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = "Ketinggian $hudAlt meter"
                            }
                        )
                        MiniGameHelpAndSettingsRow(
                            onOpenHelp = { showHelp = true },
                            onOpenSettings = { showSettings = true }
                        )
                    }

                    // Gentle transient feedback or one-time hint near top-center
                    val banner = hudFeedback ?: hintText
                    if (banner != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LayanganPill(
                                text = banner,
                                fillColor = LayanganPalette.CardCream,
                                lipColor = LayanganPalette.CardLip,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Accessible tactile controls beside the bottom spool anchor (100% playable without dragging)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LayanganClayButton(
                            text = LayanganStrings.CTRL_LEFT,
                            onClick = {
                                holder.leftPulseSec = LayanganEngine.TAP_PULSE_SEC
                                notifyRoundStartedIfNeeded()
                            },
                            fillColor = LayanganPalette.ButtonCream,
                            lipColor = LayanganPalette.ButtonCreamLip,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = if (isCompactWidth) 10.dp else 16.dp, vertical = 8.dp),
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1f)
                        )
                        LayanganClayButton(
                            text = LayanganStrings.CTRL_PULL,
                            onClick = {
                                holder.releasePulseSec = 0f
                                holder.pullPulseSec = LayanganEngine.TAP_PULSE_SEC
                                emitSound(LayanganSound.PULL)
                                notifyRoundStartedIfNeeded()
                                holder.state = LayanganEngine.registerPullCompleted(holder.state)
                                holder.saveDirty = true
                            },
                            minHeight = 56.dp,
                            contentPadding = PaddingValues(horizontal = if (isCompactWidth) 10.dp else 18.dp, vertical = 10.dp),
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1.25f)
                        )
                        LayanganClayButton(
                            text = LayanganStrings.CTRL_RELEASE,
                            onClick = {
                                holder.pullPulseSec = 0f
                                holder.releasePulseSec = LayanganEngine.TAP_PULSE_SEC
                                emitSound(LayanganSound.RELEASE)
                                notifyRoundStartedIfNeeded()
                            },
                            fillColor = LayanganPalette.ButtonSky,
                            lipColor = LayanganPalette.ButtonSkyLip,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = if (isCompactWidth) 10.dp else 16.dp, vertical = 8.dp),
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1f)
                        )
                        LayanganClayButton(
                            text = LayanganStrings.CTRL_RIGHT,
                            onClick = {
                                holder.rightPulseSec = LayanganEngine.TAP_PULSE_SEC
                                notifyRoundStartedIfNeeded()
                            },
                            fillColor = LayanganPalette.ButtonCream,
                            lipColor = LayanganPalette.ButtonCreamLip,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = if (isCompactWidth) 10.dp else 16.dp, vertical = 8.dp),
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            LayanganScreen.FINISHED -> {
                LayanganFinishedOverlay(
                    state = holder.state,
                    newlyUnlockedMotif = unlockedOnFinish,
                    reducedMotion = reducedMotion,
                    onOpenCollection = {
                        returnFromCollectionTo = LayanganScreen.FINISHED
                        screen = LayanganScreen.COLLECTION
                    },
                    onDone = onExit
                )
            }

            LayanganScreen.COLLECTION -> {
                LayanganCollectionOverlay(
                    save = currentSave,
                    shape = selectedShape,
                    reducedMotion = reducedMotion,
                    onSelectMotif = { motif ->
                        currentSave = currentSave.copy(selectedMotif = motif)
                        holder.state = holder.state.copy(motif = motif)
                        onSave(currentSave)
                        frameTick.longValue++
                    },
                    onBack = { screen = returnFromCollectionTo }
                )
            }
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = "Layangan",
                steps = listOf(
                    "Tarik benang saat angin pas supaya layangan naik tinggi.",
                    "Ulur benang jika angin terasa kencang agar layangan tetap seimbang.",
                    "Geser ke kiri atau kanan untuk melewati cincin pita di langit.",
                    "Kumpulkan cincin pita untuk membuka motif layangan baru."
                ),
                tip = "Tip: Kamu juga bisa menarik gulungan benang di layar dengan jari.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = "Layangan",
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    returnFromCollectionTo = screen
                    screen = LayanganScreen.COLLECTION
                },
                collectionLabel = "Koleksi Layangan",
                onResetGame = if (screen == LayanganScreen.PLAY) {
                    {
                        val fresh = LayanganEngine.createGame(
                            mode = selectedMode,
                            level = selectedLevel,
                            shape = selectedShape,
                            sky = selectedSky,
                            motif = currentSave.selectedMotif,
                            seed = System.nanoTime()
                        )
                        holder.state = fresh
                        holder.feedbackText = null
                        holder.confettiActive = false
                        unlockedOnFinish = null
                        currentSave = currentSave.copy(activeGame = null)
                        onSave(currentSave)
                        syncHud(fresh)
                        frameTick.longValue++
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
