package com.example.games.susunbatik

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
    startInCollection: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    val artCache = remember(context.resources) { SusunBatikArtCache(context.resources) }
    var assetsReady by remember { mutableStateOf(false) }
    LaunchedEffect(artCache) {
        artCache.preloadCoreAssets(maxBgEdgePx = 1280)
        assetsReady = true
    }

    val controller = remember { SusunBatikMotionController() }

    // Internal persistent snapshot mirrored to host via onSave
    var finishedIds by remember(save) { mutableStateOf(save.finishedClothIds) }
    var hasPlayedOnce by remember(save) { mutableStateOf(save.hasPlayedOnce) }

    var currentScreen by remember {
        mutableStateOf(if (startInCollection) SusunBatikScreen.COLLECTION else SusunBatikScreen.PLAY)
    }
    var returnFromCollectionScreen by remember { mutableStateOf(SusunBatikScreen.PLAY) }
    var finishedClothForCelebration by remember { mutableStateOf<BatikClothSpec?>(null) }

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

    var selectedTrayIndex by remember { mutableIntStateOf(-1) }
    var keyboardCursor by remember { mutableStateOf<GridCell?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusToken by remember { mutableIntStateOf(0) }

    fun pushStatus(message: String, announce: Boolean = true) {
        statusMessage = message
        statusToken++
        if (announce) {
            @Suppress("DEPRECATION")
            view.announceForAccessibility(message)
        }
    }

    // Auto-dismiss transient feedback whisper after 3.4s (unless waiting for board cell tap)
    LaunchedEffect(statusToken) {
        val msg = statusMessage
        if (msg != null && msg != SusunBatikStrings.BLOCK_SELECTED) {
            delay(3400L)
            if (statusMessage == msg) statusMessage = null
        }
    }

    // Preload the current cloth image off the main thread for the cloth strip
    LaunchedEffect(roundState.clothId) {
        artCache.getOrLoadCloth(roundState.cloth, maxEdgePx = 640)
    }

    // Start first-play fingertip hint only on a child's first unfinished game before any move
    LaunchedEffect(assetsReady, currentScreen, hasPlayedOnce, roundState.movesPlayed, reducedMotion) {
        if (assetsReady && currentScreen == SusunBatikScreen.PLAY && !hasPlayedOnce && roundState.movesPlayed == 0) {
            delay(500L)
            val hint = SusunBatikEngine.findHintPlacement(roundState)
            if (hint != null) {
                if (reducedMotion) {
                    pushStatus(SusunBatikStrings.FIRST_HINT, announce = true)
                } else {
                    controller.startHint(hint.first, hint.second, System.nanoTime())
                    @Suppress("DEPRECATION")
                    view.announceForAccessibility(SusunBatikStrings.FIRST_HINT)
                }
            }
        } else {
            controller.stopHint()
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
        selectedTrayIndex = -1
        keyboardCursor = null
        controller.updateSelectionPreview(next, -1, null)
        statusMessage = null
        currentScreen = SusunBatikScreen.PLAY
        persist(nextRound = next)
    }

    fun handlePlacementAttempt(trayIdx: Int, anchor: GridCell?) {
        controller.stopHint()
        if (anchor == null) {
            onSound(SusunBatikSound.RETURN)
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
            onSound(SusunBatikSound.RETURN)
            pushStatus(SusunBatikStrings.DOES_NOT_FIT)
            return
        }

        val now = System.nanoTime()
        if (roundState.movesPlayed == 0) onRoundStarted()
        roundState = result.state
        selectedTrayIndex = -1
        controller.updateSelectionPreview(result.state, -1, keyboardCursor)
        if (!hasPlayedOnce) hasPlayedOnce = true

        // Light haptic tick + landing squash
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        controller.triggerLandingSquash(result.placedCells, now, reducedMotion)

        if (result.finishedCloth) {
            onSound(SusunBatikSound.CLOTH)
            controller.triggerLineClearEffects(
                clearedTiles = result.clearedTiles,
                linesClearedNow = result.linesClearedNow,
                totalLinesAfter = result.state.linesCleared,
                nowNanos = now,
                density = density,
                reducedMotion = reducedMotion
            )
            val cloth = result.state.cloth
            val nextFinished = finishedIds + cloth.id
            finishedIds = nextFinished
            finishedClothForCelebration = cloth
            persist(nextRound = null, nextFinished = nextFinished, played = true)
            onRoundFinished(cloth.id)
            pushStatus(SusunBatikStrings.CLOTH_FINISHED)
            currentScreen = SusunBatikScreen.CLOTH_FINISHED
            return
        }

        if (result.linesClearedNow > 0) {
            onSound(SusunBatikSound.LINE)
            controller.triggerLineClearEffects(
                clearedTiles = result.clearedTiles,
                linesClearedNow = result.linesClearedNow,
                totalLinesAfter = result.state.linesCleared,
                nowNanos = now,
                density = density,
                reducedMotion = reducedMotion
            )
            val lineText = if (result.linesClearedNow == 1) {
                SusunBatikStrings.ONE_LINE
            } else {
                SusunBatikStrings.severalLines(result.linesClearedNow)
            }
            pushStatus(lineText)
        } else {
            onSound(SusunBatikSound.PLACE)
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

    fun handleTrayTap(trayIdx: Int) {
        controller.stopHint()
        val block = roundState.tray.getOrNull(trayIdx) ?: return
        if (selectedTrayIndex == trayIdx) {
            selectedTrayIndex = -1
            controller.updateSelectionPreview(roundState, -1, keyboardCursor)
            if (statusMessage == SusunBatikStrings.BLOCK_SELECTED) statusMessage = null
        } else {
            selectedTrayIndex = trayIdx
            onSound(SusunBatikSound.PICK)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            controller.updateSelectionPreview(roundState, trayIdx, keyboardCursor)
            pushStatus(SusunBatikStrings.BLOCK_SELECTED)
            // Keep screen reader users aware of the block's motif & size
            @Suppress("DEPRECATION")
            view.announceForAccessibility(
                "Balok ${block.motif.displayName}, ${block.shape.cellCount} kotak dipilih. ${SusunBatikStrings.BLOCK_SELECTED}"
            )
        }
    }

    fun handleBoardCellTap(cell: GridCell) {
        controller.stopHint()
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
        controller.stopHint()
        val cur = keyboardCursor ?: GridCell(0, 0)
        val next = GridCell(
            row = (cur.row + dRow).coerceIn(0, roundState.boardSize - 1),
            col = (cur.col + dCol).coerceIn(0, roundState.boardSize - 1)
        )
        keyboardCursor = next
        controller.updateSelectionPreview(roundState, selectedTrayIndex, next)
        val occupant = roundState.cellAt(next.row, next.col)
        val cellText = if (occupant == null) {
            "Baris ${next.row + 1}, kolom ${next.col + 1}, kosong."
        } else {
            "Baris ${next.row + 1}, kolom ${next.col + 1}, ubin ${occupant.displayName}."
        }
        @Suppress("DEPRECATION")
        view.announceForAccessibility(cellText)
    }

    fun handleKeyboardPlace() {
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

    BackHandler {
        when (currentScreen) {
            SusunBatikScreen.COLLECTION -> {
                currentScreen = returnFromCollectionScreen
            }
            SusunBatikScreen.CLOTH_FINISHED -> {
                onExit()
            }
            SusunBatikScreen.PLAY -> {
                persist(nextRound = roundState)
                onExit()
            }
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
            if (roundState.boardSize != targetBoardSize) {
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
        val bgBitmap: ImageBitmap? = if (assetsReady) artCache.getBackground(isLandscape) else null
        if (bgBitmap != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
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
                        onBack = {
                            persist(nextRound = roundState)
                            onExit()
                        },
                        onOpenCollection = {
                            returnFromCollectionScreen = SusunBatikScreen.PLAY
                            currentScreen = SusunBatikScreen.COLLECTION
                        },
                        onCellTap = ::handleBoardCellTap,
                        onKeyboardMove = ::handleKeyboardMove,
                        onKeyboardPlace = ::handleKeyboardPlace,
                        onTrayTap = ::handleTrayTap,
                        onPickSound = { onSound(SusunBatikSound.PICK) },
                        onDropAttempt = ::handlePlacementAttempt
                    )
                }

                SusunBatikScreen.CLOTH_FINISHED -> {
                    val cloth = finishedClothForCelebration ?: roundState.cloth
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
                        onBack = { currentScreen = returnFromCollectionScreen },
                        onPlayCloth = { cloth ->
                            startFreshRound(cloth, targetBoardSize)
                        }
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
    onOpenCollection: () -> Unit,
    onCellTap: (GridCell) -> Unit,
    onKeyboardMove: (Int, Int) -> Unit,
    onKeyboardPlace: () -> Unit,
    onTrayTap: (Int) -> Unit,
    onPickSound: () -> Unit,
    onDropAttempt: (Int, GridCell?) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerW = maxWidth
        val containerH = maxHeight
        val compactHeight = containerH < 420.dp
        val narrowPortrait = !isLandscape && containerW < 400.dp
        // Keep side margins <= 12dp on 360dp phone so 7×7 cells stay >= 48dp!
        val outerHPad = if (narrowPortrait) 4.dp else 14.dp
        val outerVPad = if (compactHeight) 4.dp else 10.dp
        val topBarHeight = 52.dp
        val stripHeight = if (compactHeight) 48.dp else 52.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerHPad, vertical = outerVPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: round back button and cloth name ONLY. Nothing else.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarHeight)
                    .padding(horizontal = if (narrowPortrait) 6.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BatikRoundBackButton(
                    onClick = onBack,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("susun_batik_back_btn")
                )
                BatikClothTitlePill(
                    title = roundState.cloth.displayName,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            if (isLandscape) {
                // LANDSCAPE: board left, tray in a vertical column right, cloth strip below board
                val availW = (containerW - outerHPad * 2).coerceAtLeast(240.dp)
                val availH = (containerH - outerVPad * 2 - topBarHeight - 6.dp).coerceAtLeast(180.dp)
                val traySlotDp = ((availH - 20.dp) / 3f).coerceIn(68.dp, 128.dp)
                val gapBetween = if (compactHeight) 14.dp else 22.dp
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
                        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 4.dp else 8.dp)
                    ) {
                        BatikBoardCanvas(
                            roundState = roundState,
                            artCache = artCache,
                            controller = controller,
                            boardSizeDp = boardDp,
                            framePadDp = framePad,
                            reducedMotion = reducedMotion,
                            onCellTap = onCellTap,
                            onKeyboardMove = onKeyboardMove,
                            onKeyboardPlace = onKeyboardPlace
                        )
                        BatikClothStrip(
                            cloth = roundState.cloth,
                            linesCleared = roundState.linesCleared,
                            artCache = artCache,
                            onBoundsChanged = { controller.clothStripRectRoot = it },
                            onOpenCollection = onOpenCollection,
                            stripHeight = stripHeight,
                            modifier = Modifier.width(boardDp)
                        )
                    }

                    // Right column: 3 tray blocks in a vertical column
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (i in 0 until SusunBatikEngine.TRAY_SIZE) {
                            BatikTrayBlockSlot(
                                trayIndex = i,
                                block = roundState.tray.getOrNull(i),
                                isSelected = selectedTrayIndex == i,
                                roundState = roundState,
                                artCache = artCache,
                                controller = controller,
                                slotSizeDp = traySlotDp,
                                reducedMotion = reducedMotion,
                                onTapSelect = onTrayTap,
                                onPickSound = onPickSound,
                                onDropAttempt = onDropAttempt
                            )
                        }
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
                    BatikClothStrip(
                        cloth = roundState.cloth,
                        linesCleared = roundState.linesCleared,
                        artCache = artCache,
                        onBoundsChanged = { controller.clothStripRectRoot = it },
                        onOpenCollection = onOpenCollection,
                        stripHeight = stripHeight,
                        modifier = Modifier
                            .width(boardDp)
                            .padding(horizontal = if (narrowPortrait) 4.dp else 0.dp)
                    )

                    BatikBoardCanvas(
                        roundState = roundState,
                        artCache = artCache,
                        controller = controller,
                        boardSizeDp = boardDp,
                        framePadDp = framePad,
                        reducedMotion = reducedMotion,
                        onCellTap = onCellTap,
                        onKeyboardMove = onKeyboardMove,
                        onKeyboardPlace = onKeyboardPlace
                    )

                    Row(
                        modifier = Modifier
                            .widthIn(max = boardDp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until SusunBatikEngine.TRAY_SIZE) {
                            BatikTrayBlockSlot(
                                trayIndex = i,
                                block = roundState.tray.getOrNull(i),
                                isSelected = selectedTrayIndex == i,
                                roundState = roundState,
                                artCache = artCache,
                                controller = controller,
                                slotSizeDp = traySlotDp,
                                reducedMotion = reducedMotion,
                                onTapSelect = onTrayTap,
                                onPickSound = onPickSound,
                                onDropAttempt = onDropAttempt
                            )
                        }
                    }
                }
            }
        }

        // Gentle transient Bahasa Indonesia whisper pill (only visible when needed; zero clutter)
        AnimatedVisibility(
            visible = statusMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topBarHeight + outerVPad + 4.dp, start = 20.dp, end = 20.dp)
        ) {
            statusMessage?.let { text ->
                Box(
                    modifier = Modifier
                        .background(
                            color = SusunBatikPalette.Ink.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("susun_batik_status_pill")
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = SusunBatikPalette.WarmCream,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
