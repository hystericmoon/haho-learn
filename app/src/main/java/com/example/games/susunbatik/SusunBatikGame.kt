package com.example.games.susunbatik

import com.example.ui.components.FitText
import android.content.Context
import android.view.accessibility.AccessibilityManager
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.games.common.MiniGameHelpAndSettingsRow
import com.example.games.common.MiniGameHelpDialog
import com.example.games.common.MiniGameSettingsDialog
import com.example.ui.components.isLowRam
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val CELEBRATION_DELAY_MS = 750L

private enum class SusunBatikScreen {
    PLAY,
    CLOTH_FINISHED,
    COLLECTION
}

/**
 * Self-contained Susun Batik puzzle game composable.
 * Never reads storage, plays audio, opens network, or requests permissions directly —
 * all persistence, sound, and exit actions flow cleanly through callbacks.
 */
@Composable
fun SusunBatikGame(
    save: SusunBatikSave,
    onSave: (SusunBatikSave) -> Unit,
    onRoundFinished: (clothId: String) -> Unit,
    onExit: () -> Unit,
    onSound: (SusunBatikSound) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    /** False when the host does not allow a NEW cloth to be started. Continuing a started cloth is always allowed. */
    canStartRound: Boolean = true,
    /** Called exactly once per cloth, when its first block is placed. */
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    /** Why [canStartRound] is false: today's limit is used up, rather than no ticket. */
    dailyLimitReached: Boolean = false
) {
    SusunBatikGameContent(
        save = save,
        onSave = onSave,
        onRoundFinished = onRoundFinished,
        onExit = onExit,
        onSound = onSound,
        reducedMotion = reducedMotion,
        modifier = modifier,
        canStartRound = canStartRound,
        onRoundStarted = onRoundStarted,
        startInCollection = startInCollection,
        dailyLimitReached = dailyLimitReached,
        touchExploration = rememberTouchExploration()
    )
}

/** True while TalkBack (or another explore-by-touch service) is on. */
@Composable
private fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var enabled by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        enabled = manager?.isTouchExplorationEnabled == true
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}

/** [SusunBatikGame] with [touchExploration] as a parameter, so tests can force it. */
@Composable
internal fun SusunBatikGameContent(
    save: SusunBatikSave,
    onSave: (SusunBatikSave) -> Unit,
    onRoundFinished: (clothId: String) -> Unit,
    onExit: () -> Unit,
    onSound: (SusunBatikSound) -> Unit,
    reducedMotion: Boolean,
    touchExploration: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    /** Why [canStartRound] is false: today's limit is used up, rather than no ticket. */
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    val artCache = remember(context.resources) {
        SusunBatikArtCache(context.resources, SusunBatikArtCache.clothCacheBytesFor(context), context.isLowRam())
    }
    val controller = remember { SusunBatikMotionController() }
    controller.reducedMotion = reducedMotion

    var assetsReady by remember { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val emitSound: (SusunBatikSound) -> Unit = { if (soundEnabled) onSound(it) }
    LaunchedEffect(artCache) {
        artCache.preloadCoreAssets()
        assetsReady = true
        controller.invalidateBoard()
        controller.invalidateTray()
    }

    // Internal persistent snapshot mirrored to host via onSave
    var finishedIds by remember(save) { mutableStateOf(save.finishedClothIds) }
    var hasPlayedOnce by remember(save) { mutableStateOf(save.hasPlayedOnce) }

    // Saveable: rotating the tablet recreates the activity.
    var currentScreen by rememberSaveable {
        mutableStateOf(if (startInCollection) SusunBatikScreen.COLLECTION else SusunBatikScreen.PLAY)
    }
    var returnFromCollectionScreen by rememberSaveable { mutableStateOf(SusunBatikScreen.PLAY) }
    var celebratedClothId by rememberSaveable { mutableStateOf<String?>(null) }
    var inspectedClothId by rememberSaveable { mutableStateOf<String?>(null) }

    // The finished cloth is already saved; its last tiles are still flying into the strip.
    val celebrationPending = currentScreen == SusunBatikScreen.PLAY && celebratedClothId != null
    controller.inputLocked = celebrationPending

    var roundState by remember {
        mutableStateOf(
            save.activeRound?.takeIf { !it.isFinished }
                ?: SusunBatikEngine.createRound(
                    cloth = BatikClothCatalog.nextUnfinished(save.finishedClothIds),
                    boardSize = SusunBatikEngine.BOARD_SIZE_PHONE,
                    seed = System.nanoTime()
                )
        )
    }

    var selectedTrayIndex by rememberSaveable { mutableIntStateOf(-1) }
    var keyboardCursor by remember { mutableStateOf<GridCell?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusToken by remember { mutableIntStateOf(0) }

    /** Shows [message] in the status pill and reads it out once ([spoken] may say more). */
    fun pushStatus(message: String, spoken: String = message) {
        statusMessage = message
        statusToken++
        @Suppress("DEPRECATION")
        view.announceForAccessibility(spoken)
    }

    var hintDismissed by remember { mutableStateOf(false) }

    /** The first interaction removes the fingertip dot and the first hint text. */
    fun dismissHint() {
        hintDismissed = true
        controller.stopHint()
        if (statusMessage == SusunBatikStrings.FIRST_HINT) statusMessage = null
    }

    // Auto-dismiss transient feedback whisper after 3.4s (unless waiting for board cell tap)
    LaunchedEffect(statusToken) {
        val msg = statusMessage
        if (msg != null && msg != SusunBatikStrings.BLOCK_SELECTED && msg != SusunBatikStrings.FIRST_HINT) {
            delay(3400L)
            if (statusMessage == msg) statusMessage = null
        }
    }

    // Preload the current cloth image off the main thread for the cloth strip
    LaunchedEffect(roundState.clothId) {
        artCache.getOrLoadCloth(roundState.cloth)
    }

    // Start first-play fingertip hint only on a child's first unfinished game before any move
    LaunchedEffect(assetsReady, currentScreen, hasPlayedOnce, roundState.movesPlayed, reducedMotion) {
        hintDismissed = false
        controller.stopHint()
        if (statusMessage == SusunBatikStrings.FIRST_HINT) statusMessage = null
        if (assetsReady && currentScreen == SusunBatikScreen.PLAY && !hasPlayedOnce &&
            roundState.movesPlayed == 0 && canStartRound
        ) {
            delay(500L)
            val hint = SusunBatikEngine.findHintPlacement(roundState)
            if (hint != null && !hintDismissed) {
                if (!reducedMotion) controller.startHint(hint.first, hint.second)
                pushStatus(SusunBatikStrings.FIRST_HINT)
            }
        }
    }

    // A restored selection must also show on the board.
    LaunchedEffect(controller) {
        controller.updateSelectionPreview(roundState, selectedTrayIndex, keyboardCursor)
    }

    // Show the celebration once the last line has flown into the cloth.
    LaunchedEffect(celebrationPending) {
        if (celebrationPending) {
            if (!reducedMotion) delay(CELEBRATION_DELAY_MS)
            currentScreen = SusunBatikScreen.CLOTH_FINISHED
        }
    }

    fun persist(nextRound: SusunBatikRoundState?, nextFinished: Set<String> = finishedIds, played: Boolean = hasPlayedOnce) {
        onSave(
            SusunBatikSave(
                finishedClothIds = nextFinished,
                activeRound = nextRound,
                hasPlayedOnce = played
            )
        )
    }

    fun startFreshRound(cloth: BatikClothSpec, boardSize: Int) {
        val next = SusunBatikEngine.createRound(
            cloth = cloth,
            boardSize = boardSize,
            seed = System.nanoTime()
        )
        roundState = next
        celebratedClothId = null
        selectedTrayIndex = -1
        keyboardCursor = null
        controller.updateSelectionPreview(next, -1, null)
        statusMessage = null
        currentScreen = SusunBatikScreen.PLAY
        persist(nextRound = next)
    }

    val cannotStartReason =
        if (dailyLimitReached) SusunBatikStrings.PLAY_AGAIN_TOMORROW else SusunBatikStrings.NEED_TICKET

    fun handlePlacementAttempt(trayIdx: Int, anchor: GridCell?) {
        dismissHint()
        if (controller.isDragging || celebrationPending || roundState.isFinished) return
        // A new cloth needs the host's permission; a started one can always be continued.
        if (!canStartRound && roundState.movesPlayed == 0) {
            emitSound(SusunBatikSound.RETURN)
            pushStatus(cannotStartReason)
            return
        }
        if (anchor == null) {
            emitSound(SusunBatikSound.RETURN)
            pushStatus(SusunBatikStrings.DOES_NOT_FIT)
            return
        }
        val result = SusunBatikEngine.placeBlock(
            state = roundState,
            trayIndex = trayIdx,
            anchorRow = anchor.row,
            anchorCol = anchor.col
        )
        if (result == null) {
            emitSound(SusunBatikSound.RETURN)
            pushStatus(SusunBatikStrings.DOES_NOT_FIT)
            return
        }

        if (roundState.movesPlayed == 0) onRoundStarted()
        roundState = result.state
        selectedTrayIndex = -1
        controller.updateSelectionPreview(result.state, -1, keyboardCursor)
        if (!hasPlayedOnce) hasPlayedOnce = true

        // Light haptic tick + landing squash
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        controller.triggerLandingSquash(result.placedCells)

        fun flyClearedTiles() {
            if (reducedMotion) return
            controller.triggerLineClearEffects(
                clearedTiles = result.clearedTiles,
                linesClearedNow = result.linesClearedNow,
                totalLinesAfter = result.state.linesCleared,
                density = density
            )
        }

        if (result.finishedCloth) {
            emitSound(SusunBatikSound.CLOTH)
            flyClearedTiles()
            val cloth = result.state.cloth
            val nextFinished = finishedIds + cloth.id
            finishedIds = nextFinished
            persist(nextRound = null, nextFinished = nextFinished, played = true)
            onRoundFinished(cloth.id)
            pushStatus(SusunBatikStrings.CLOTH_FINISHED)
            // Lock now: a second touch may arrive before the next recomposition.
            controller.inputLocked = true
            celebratedClothId = cloth.id
            return
        }

        if (result.linesClearedNow > 0) {
            emitSound(SusunBatikSound.LINE)
            flyClearedTiles()
            val lineText = if (result.linesClearedNow == 1) {
                SusunBatikStrings.ONE_LINE
            } else {
                SusunBatikStrings.severalLines(result.linesClearedNow)
            }
            pushStatus(lineText)
        } else {
            emitSound(SusunBatikSound.PLACE)
            if (result.swappedToSmallBlocks) {
                pushStatus(SusunBatikStrings.SMALLER_BLOCKS)
            } else if (statusMessage == SusunBatikStrings.BLOCK_SELECTED ||
                statusMessage == SusunBatikStrings.DOES_NOT_FIT
            ) {
                statusMessage = null
            }
        }

        persist(nextRound = result.state, played = true)
    }

    fun inputBlocked(): Boolean = controller.isDragging || controller.inputLocked

    fun handleTrayTap(trayIdx: Int) {
        if (inputBlocked()) return
        dismissHint()
        val block = roundState.tray.getOrNull(trayIdx) ?: return
        if (selectedTrayIndex == trayIdx) {
            selectedTrayIndex = -1
            controller.updateSelectionPreview(roundState, -1, keyboardCursor)
            if (statusMessage == SusunBatikStrings.BLOCK_SELECTED) statusMessage = null
        } else {
            selectedTrayIndex = trayIdx
            emitSound(SusunBatikSound.PICK)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            controller.updateSelectionPreview(roundState, trayIdx, keyboardCursor)
            pushStatus(
                message = SusunBatikStrings.BLOCK_SELECTED,
                spoken = "Balok ${block.motif.displayName}, ${block.shape.cellCount} kotak dipilih. " +
                    SusunBatikStrings.BLOCK_SELECTED
            )
        }
    }

    fun handleBoardCellTap(cell: GridCell) {
        if (inputBlocked()) return
        dismissHint()
        keyboardCursor = cell
        val sel = selectedTrayIndex
        if (sel !in roundState.tray.indices || roundState.tray[sel] == null) {
            controller.updateSelectionPreview(roundState, -1, cell)
            return
        }
        val block = roundState.tray[sel] ?: return
        // First try placing directly with tapped cell as anchor; if not valid, snap nearby within 0.6 cell
        val anchor = if (SusunBatikEngine.canPlace(roundState, block.shape, cell.row, cell.col)) {
            cell
        } else {
            // Also try centering the tapped cell inside multi-cell blocks so tapping the middle feels natural
            val centeredRow = (cell.row - block.shape.heightCells / 2).coerceIn(0, roundState.boardSize - block.shape.heightCells)
            val centeredCol = (cell.col - block.shape.widthCells / 2).coerceIn(0, roundState.boardSize - block.shape.widthCells)
            if (SusunBatikEngine.canPlace(roundState, block.shape, centeredRow, centeredCol)) {
                GridCell(centeredRow, centeredCol)
            } else {
                null
            }
        }
        handlePlacementAttempt(sel, anchor)
    }

    fun handleKeyboardMove(dRow: Int, dCol: Int) {
        if (inputBlocked()) return
        dismissHint()
        val cur = keyboardCursor ?: GridCell(0, 0)
        val next = GridCell(
            row = (cur.row + dRow).coerceIn(0, roundState.boardSize - 1),
            col = (cur.col + dCol).coerceIn(0, roundState.boardSize - 1)
        )
        keyboardCursor = next
        controller.updateSelectionPreview(roundState, selectedTrayIndex, next)
        val occupant = roundState.cellAt(next.row, next.col)
        val cellText = SusunBatikStrings.cellDescription(next.row, next.col, occupant) + "."
        @Suppress("DEPRECATION")
        view.announceForAccessibility(cellText)
    }

    fun handleKeyboardPlace() {
        if (inputBlocked()) return
        val cur = keyboardCursor ?: GridCell(0, 0)
        if (selectedTrayIndex !in roundState.tray.indices || roundState.tray[selectedTrayIndex] == null) {
            val firstIdx = roundState.tray.indexOfFirst { it != null }
            if (firstIdx >= 0) {
                handleTrayTap(firstIdx)
            }
        } else {
            handleBoardCellTap(cur)
        }
    }

    /** The cloth being woven now: at least one block placed and not yet finished. */
    fun clothInProgressId(): String? =
        roundState.takeIf { it.movesPlayed > 0 && !it.isFinished }?.clothId

    fun exitFromPlay() {
        // After the last line the cloth is already saved: never store the finished round again.
        if (!celebrationPending && !roundState.isFinished) persist(nextRound = roundState)
        onExit()
    }

    fun leaveCollection() {
        inspectedClothId = null
        val nothingToPlay = startInCollection && !canStartRound && clothInProgressId() == null &&
            returnFromCollectionScreen == SusunBatikScreen.PLAY
        if (nothingToPlay) onExit() else currentScreen = returnFromCollectionScreen
    }

    fun playBlockedReason(cloth: BatikClothSpec): String? {
        val inProgress = clothInProgressId()
        return when {
            inProgress == cloth.id -> null
            inProgress != null -> SusunBatikStrings.FINISH_CURRENT_FIRST
            !canStartRound -> cannotStartReason
            else -> null
        }
    }

    BackHandler {
        when (currentScreen) {
            SusunBatikScreen.COLLECTION -> leaveCollection()
            SusunBatikScreen.CLOTH_FINISHED -> onExit()
            SusunBatikScreen.PLAY -> exitFromPlay()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SusunBatikPalette.WarmCream)
            .testTag("susun_batik_root")
    ) {
        val isLandscape = maxWidth > maxHeight
        val smallestSide = minOf(maxWidth, maxHeight)
        val targetBoardSize = if (smallestSide >= 600.dp) {
            SusunBatikEngine.BOARD_SIZE_TABLET
        } else {
            SusunBatikEngine.BOARD_SIZE_PHONE
        }

        // Adapt board size cleanly (7×7 below 600dp, 8×8 at >= 600dp)
        LaunchedEffect(targetBoardSize) {
            if (roundState.boardSize != targetBoardSize && !roundState.isFinished) {
                val adapted = if (roundState.movesPlayed == 0 && roundState.linesCleared == 0) {
                    SusunBatikEngine.createRound(
                        cloth = roundState.cloth,
                        boardSize = targetBoardSize,
                        seed = roundState.seed
                    )
                } else {
                    SusunBatikEngine.adaptToBoardSize(roundState, targetBoardSize)
                }
                roundState = adapted
                persist(nextRound = adapted)
            }
        }

        // 1. Handcrafted teak workbench background (cropped cleanly, warm cream fallback while loading)
        val loadedBg by produceState<ImageBitmap?>(initialValue = null, artCache, isLandscape) {
            value = null
            value = artCache.loadBackground(isLandscape)
        }
        val bgBitmap = loadedBg
        if (bgBitmap != null) {
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
                val scale = max(size.width / bgBitmap.width, size.height / bgBitmap.height)
                val drawW = (bgBitmap.width * scale).roundToInt()
                val drawH = (bgBitmap.height * scale).roundToInt()
                val offX = ((size.width - drawW) * 0.5f).roundToInt()
                val offY = ((size.height - drawH) * 0.5f).roundToInt()
                drawImage(
                    image = bgBitmap,
                    dstOffset = IntOffset(offX, offY),
                    dstSize = IntSize(drawW, drawH)
                )
            }
        }

        // 2. Main screen content (respects system bars cleanly)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            when (currentScreen) {
                SusunBatikScreen.PLAY -> {
                    SusunBatikPlayContent(
                        roundState = roundState,
                        selectedTrayIndex = selectedTrayIndex,
                        statusMessage = statusMessage,
                        artCache = artCache,
                        controller = controller,
                        isLandscape = isLandscape,
                        reducedMotion = reducedMotion,
                        onBack = { exitFromPlay() },
                        onOpenHelp = { showHelp = true },
                        onOpenSettings = { showSettings = true },
                        onOpenCollection = {
                            if (!controller.inputLocked) {
                                returnFromCollectionScreen = SusunBatikScreen.PLAY
                                currentScreen = SusunBatikScreen.COLLECTION
                            }
                        },
                        onCellTap = { handleBoardCellTap(it) },
                        onKeyboardMove = { dRow, dCol -> handleKeyboardMove(dRow, dCol) },
                        onKeyboardPlace = { handleKeyboardPlace() },
                        onTrayTap = { handleTrayTap(it) },
                        onDragStart = {
                            dismissHint()
                            emitSound(SusunBatikSound.PICK)
                        },
                        onDropAttempt = { index, snap -> handlePlacementAttempt(index, snap) },
                        touchExploration = touchExploration
                    )
                }

                SusunBatikScreen.CLOTH_FINISHED -> {
                    val cloth = BatikClothCatalog.byId(celebratedClothId) ?: roundState.cloth
                    ClothFinishedScreen(
                        cloth = cloth,
                        artCache = artCache,
                        reducedMotion = reducedMotion,
                        onViewCollection = {
                            returnFromCollectionScreen = SusunBatikScreen.CLOTH_FINISHED
                            currentScreen = SusunBatikScreen.COLLECTION
                        },
                        onDone = onExit
                    )
                }

                SusunBatikScreen.COLLECTION -> {
                    BatikCollectionScreen(
                        finishedClothIds = finishedIds,
                        artCache = artCache,
                        reducedMotion = reducedMotion,
                        onBack = { leaveCollection() },
                        onPlayCloth = { cloth ->
                            if (cloth.id == clothInProgressId()) {
                                // Back to the cloth on the board, unchanged.
                                currentScreen = SusunBatikScreen.PLAY
                            } else if (playBlockedReason(cloth) == null) {
                                startFreshRound(cloth, targetBoardSize)
                            }
                        },
                        inspectedClothId = inspectedClothId,
                        onInspect = { inspectedClothId = it },
                        playBlockedReason = { playBlockedReason(it) }
                    )
                }
            }
        }

        // 3. Full-screen zero-recomposition drag, arc-flight, confetti & fingertip-hint overlay
        if (currentScreen == SusunBatikScreen.PLAY) {
            BatikPlayOverlayCanvas(
                artCache = artCache,
                controller = controller,
                reducedMotion = reducedMotion,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showHelp) {
            MiniGameHelpDialog(
                title = "Susun Batik",
                steps = listOf(
                    "Pilih satu ubin batik dari baki di bawah atau samping.",
                    "Geser atau ketuk kotak kosong di papan untuk menaruh ubin.",
                    "Penuhi satu baris atau kolom agar ubin terlipat jadi kain.",
                    "Selesaikan semua bagian untuk membuka kain batik baru."
                ),
                tip = "Tip: Lihat garis bayangan tipis sebelum melepas ubin.",
                onDismiss = { showHelp = false }
            )
        }

        if (showSettings) {
            MiniGameSettingsDialog(
                title = "Susun Batik",
                soundEnabled = soundEnabled,
                onToggleSound = { soundEnabled = it },
                onOpenHelp = { showHelp = true },
                onOpenCollection = {
                    if (!controller.inputLocked) {
                        returnFromCollectionScreen = currentScreen
                        currentScreen = SusunBatikScreen.COLLECTION
                    }
                },
                collectionLabel = "Koleksi Kain",
                onResetGame = if (currentScreen == SusunBatikScreen.PLAY && !controller.inputLocked) {
                    {
                        controller.resetTransient()
                        startFreshRound(roundState.cloth, roundState.boardSize)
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
private fun SusunBatikPlayContent(
    roundState: SusunBatikRoundState,
    selectedTrayIndex: Int,
    statusMessage: String?,
    artCache: SusunBatikArtCache,
    controller: SusunBatikMotionController,
    isLandscape: Boolean,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCollection: () -> Unit,
    onCellTap: (GridCell) -> Unit,
    onKeyboardMove: (Int, Int) -> Unit,
    onKeyboardPlace: () -> Unit,
    onTrayTap: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDropAttempt: (Int, GridCell?) -> Unit,
    touchExploration: Boolean
) {
    // Nothing in motion survives leaving the play screen.
    DisposableEffect(controller) {
        onDispose { controller.resetTransient() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerW = maxWidth
        val containerH = maxHeight
        val compactHeight = containerH < 420.dp
        val phoneLandscape = isLandscape && compactHeight
        val narrowPortrait = !isLandscape && containerW < 400.dp
        // Keep side margins <= 12dp on 360dp phone so 7×7 cells stay >= 48dp!
        val outerHPad = if (narrowPortrait) 4.dp else if (phoneLandscape) 8.dp else 14.dp
        val outerVPad = if (compactHeight) 4.dp else 10.dp
        val topBarHeight = 52.dp
        val stripHeight = if (compactHeight) 48.dp else 52.dp

        val boardCanvas: @Composable (Dp, Dp) -> Unit = { boardDp, framePad ->
            BatikBoardCanvas(
                roundState = roundState,
                artCache = artCache,
                controller = controller,
                boardSizeDp = boardDp,
                framePadDp = framePad,
                reducedMotion = reducedMotion,
                onCellTap = onCellTap,
                onKeyboardMove = onKeyboardMove,
                onKeyboardPlace = onKeyboardPlace,
                touchExploration = touchExploration
            )
        }
        val clothStrip: @Composable (Modifier) -> Unit = { stripModifier ->
            BatikClothStrip(
                cloth = roundState.cloth,
                linesCleared = roundState.linesCleared,
                artCache = artCache,
                onBoundsChanged = { controller.clothStripRectRoot = it },
                onOpenCollection = onOpenCollection,
                stripHeight = stripHeight,
                modifier = stripModifier
            )
        }
        val trayBlocks: @Composable (Dp) -> Unit = { slotSize ->
            for (i in 0 until SusunBatikEngine.TRAY_SIZE) {
                BatikTrayBlockSlot(
                    trayIndex = i,
                    block = roundState.tray.getOrNull(i),
                    isSelected = selectedTrayIndex == i,
                    roundState = roundState,
                    artCache = artCache,
                    controller = controller,
                    slotSizeDp = slotSize,
                    reducedMotion = reducedMotion,
                    onTapSelect = onTrayTap,
                    onDragStart = onDragStart,
                    onDropAttempt = onDropAttempt
                )
            }
        }
        val backButton: @Composable () -> Unit = {
            BatikRoundBackButton(
                onClick = onBack,
                reducedMotion = reducedMotion,
                modifier = Modifier.testTag("susun_batik_back_btn")
            )
        }

        if (phoneLandscape) {
            // PHONE LANDSCAPE: back, title and strip left; board over the full height; tray right.
            val gap = 10.dp
            val boardLip = 11.dp
            val traySlotDp = ((containerH - outerVPad * 2 - 12.dp) / 3f).coerceIn(68.dp, 112.dp)
            val minSideW = 140.dp
            val boardDp = minOf(
                containerH - outerVPad * 2 - boardLip,
                containerW - outerHPad * 2 - traySlotDp - minSideW - gap * 2
            ).coerceIn(150.dp, 560.dp)
            val sideW = (containerW - outerHPad * 2 - boardDp - traySlotDp - gap * 2)
                .coerceIn(minSideW, 300.dp)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = outerHPad, vertical = outerVPad),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(sideW)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        backButton()
                        MiniGameHelpAndSettingsRow(
                            onOpenHelp = onOpenHelp,
                            onOpenSettings = onOpenSettings
                        )
                    }
                    BatikClothTitlePill(
                        title = roundState.cloth.displayName,
                        maxLines = 2,
                        modifier = Modifier.testTag("susun_batik_title")
                    )
                    clothStrip(Modifier.fillMaxWidth())
                    // The status pill lives here so it never covers the board.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        SusunBatikStatusPill(statusMessage, maxLines = 4)
                    }
                }
                boardCanvas(boardDp, if (boardDp < 280.dp) 4.dp else 6.dp)
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    trayBlocks(traySlotDp)
                }
            }
            return@BoxWithConstraints
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerHPad, vertical = outerVPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: round back button, cloth name, help & settings.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarHeight)
                    .padding(horizontal = if (narrowPortrait) 6.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                backButton()
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BatikClothTitlePill(
                        title = roundState.cloth.displayName,
                        modifier = Modifier.testTag("susun_batik_title")
                    )
                }
                MiniGameHelpAndSettingsRow(
                    onOpenHelp = onOpenHelp,
                    onOpenSettings = onOpenSettings
                )
            }

            if (isLandscape) {
                // LANDSCAPE: board left, tray in a vertical column right, cloth strip below board
                val availW = (containerW - outerHPad * 2).coerceAtLeast(240.dp)
                val availH = (containerH - outerVPad * 2 - topBarHeight - 6.dp).coerceAtLeast(180.dp)
                val traySlotDp = ((availH - 20.dp) / 3f).coerceIn(68.dp, 128.dp)
                val gapBetween = 22.dp
                val maxBoardW = (availW - traySlotDp - gapBetween - 12.dp).coerceAtLeast(160.dp)
                val maxBoardH = (availH - stripHeight - 20.dp).coerceAtLeast(150.dp)
                val boardDp = min(maxBoardW.value, maxBoardH.value).dp.coerceAtMost(560.dp)
                val framePad = if (boardDp < 280.dp) 6.dp else 10.dp

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gapBetween, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left column: Board + Cloth Strip below board
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        boardCanvas(boardDp, framePad)
                        clothStrip(Modifier.width(boardDp))
                    }

                    // Right column: 3 tray blocks in a vertical column
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        trayBlocks(traySlotDp)
                    }
                }
            } else {
                // PORTRAIT: cloth strip above, square board in middle, tray row below
                val availW = (containerW - outerHPad * 2).coerceAtLeast(240.dp)
                val availH = (containerH - outerVPad * 2 - topBarHeight).coerceAtLeast(300.dp)
                val traySlotDp = ((availW - 24.dp) / 3f).coerceIn(76.dp, 118.dp)
                val maxBoardH = (availH - stripHeight - traySlotDp - 44.dp).coerceAtLeast(200.dp)
                val boardDp = min(availW.value, maxBoardH.value).dp.coerceAtMost(560.dp)
                val framePad = if (narrowPortrait) 6.dp else 10.dp

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    clothStrip(
                        Modifier
                            .width(boardDp)
                            .padding(horizontal = if (narrowPortrait) 4.dp else 0.dp)
                    )

                    boardCanvas(boardDp, framePad)

                    Row(
                        modifier = Modifier
                            .widthIn(max = boardDp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        trayBlocks(traySlotDp)
                    }
                }
            }
        }

        // Gentle transient Bahasa Indonesia whisper pill (only visible when needed; zero clutter)
        SusunBatikStatusPill(
            message = statusMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topBarHeight + outerVPad + 4.dp, start = 20.dp, end = 20.dp)
        )
    }
}

/** Announced by [SusunBatikGame] itself, so it is deliberately not a live region. */
@Composable
private fun SusunBatikStatusPill(
    message: String?,
    modifier: Modifier = Modifier,
    maxLines: Int = 2
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        message?.let { text ->
            Box(
                modifier = Modifier
                    .background(
                        color = SusunBatikPalette.Ink.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(if (maxLines > 2) 18.dp else 999.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("susun_batik_status_pill")
            ) {
                FitText(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = SusunBatikPalette.WarmCream,
                    textAlign = TextAlign.Center,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
