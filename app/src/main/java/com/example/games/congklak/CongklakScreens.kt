package com.example.games.congklak

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Start screen overlay: the carved board sits large behind a warm cream card
 * with big picture buttons for Mode, Board Size, and Level (only for Lawan Haho),
 * a 64dp+ yellow "Main" button, and a "Koleksi Biji" button.
 */
@Composable
internal fun CongklakStartOverlay(
    mode: CongklakMode,
    boardSize: CongklakBoardSize,
    difficulty: CongklakDifficulty,
    selectedSeedSet: CongklakSeedSet,
    artCache: CongklakArtCache,
    reducedMotion: Boolean,
    blockedReason: String?,
    onSelectMode: (CongklakMode) -> Unit,
    onSelectBoardSize: (CongklakBoardSize) -> Unit,
    onSelectDifficulty: (CongklakDifficulty) -> Unit,
    onStartPlay: () -> Unit,
    onOpenCollection: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSeedThumb by produceState<ImageBitmap?>(
        initialValue = artCache.peekCollectionThumbnail(selectedSeedSet),
        selectedSeedSet
    ) {
        value = artCache.loadCollectionThumbnail(selectedSeedSet, 96)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("cgk_start_screen")
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val compactH = maxHeight < 460.dp
        val narrowW = maxWidth < 420.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compactH) 6.dp else 10.dp)
        ) {
            // Top bar: round back button + "Congklak" title pill + small "Koleksi Biji" pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (narrowW) 6.dp else 10.dp)
            ) {
                CgkRoundBackButton(
                    onClick = onBack,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("cgk_start_back_btn")
                )
                CgkTitlePill(
                    title = CongklakStrings.TITLE,
                    compact = narrowW,
                    modifier = Modifier.testTag("cgk_start_title")
                )
                Spacer(Modifier.weight(1f))
                CgkPillButton(
                    text = CongklakStrings.COLLECTION_TITLE,
                    onClick = onOpenCollection,
                    primary = false,
                    reducedMotion = reducedMotion,
                    minHeight = 48.dp,
                    compact = narrowW,
                    leadingIcon = {
                        if (activeSeedThumb != null) {
                            Image(
                                bitmap = activeSeedThumb!!,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(if (narrowW) 18.dp else 24.dp)
                            )
                        }
                    },
                    modifier = Modifier.testTag("cgk_open_collection_btn")
                )
            }

            // Centered warm cream card floating over the live board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (compactH) 680.dp else 520.dp)
                        .fillMaxWidth()
                        .cgkClayPill(
                            fillColor = CongklakPalette.CreamSurface.copy(alpha = 0.96f),
                            lipColor = CongklakPalette.CardLip,
                            cornerRadius = 26.dp,
                            lipHeight = 5.dp
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = if (compactH) 12.dp else 16.dp,
                            bottom = if (compactH) 16.dp else 21.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (compactH) 10.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (compactH) {
                        // Phone landscape: pair Mode + Board side by side to stay sleek & scrollable
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SectionLabel(CongklakStrings.START_WHO)
                                ModeChoiceRow(mode, onSelectMode, compact = true)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SectionLabel(CongklakStrings.START_BOARD)
                                BoardSizeChoiceRow(boardSize, onSelectBoardSize, compact = true)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionLabel(CongklakStrings.START_WHO)
                            ModeChoiceRow(mode, onSelectMode, compact = false)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionLabel(CongklakStrings.START_BOARD)
                            BoardSizeChoiceRow(boardSize, onSelectBoardSize, compact = false)
                        }
                    }

                    // Level selector shown ONLY for Lawan Haho
                    if (mode == CongklakMode.VS_HAHO) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (compactH) 6.dp else 8.dp)
                        ) {
                            SectionLabel(CongklakStrings.START_LEVEL)
                            DifficultyChoiceRow(difficulty, onSelectDifficulty)
                        }
                    }

                    if (blockedReason != null) {
                        Text(
                            text = blockedReason,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = CgkBodyFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CongklakPalette.Ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cgk_blocked_reason")
                        )
                    }

                    // Main button >= 64dp tall
                    CgkPillButton(
                        text = CongklakStrings.BTN_PLAY,
                        onClick = onStartPlay,
                        primary = true,
                        reducedMotion = reducedMotion,
                        minHeight = 64.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp)
                            .testTag("cgk_play_btn")
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = CgkHeadingFont,
            fontWeight = FontWeight.Bold
        ),
        color = CongklakPalette.Ink,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ModeChoiceRow(
    selectedMode: CongklakMode,
    onSelect: (CongklakMode) -> Unit,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OptionTileButton(
            label = CongklakStrings.MODE_HAHO,
            isSelected = selectedMode == CongklakMode.VS_HAHO,
            onClick = { onSelect(CongklakMode.VS_HAHO) },
            compact = compact,
            modifier = Modifier
                .weight(1f)
                .testTag("cgk_mode_haho"),
            picture = {
                Image(
                    painter = painterResource(R.drawable.clay_ic_boat),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 28.dp else 36.dp)
                )
            }
        )
        OptionTileButton(
            label = CongklakStrings.MODE_BERDUA,
            isSelected = selectedMode == CongklakMode.TWO_PLAYER,
            onClick = { onSelect(CongklakMode.TWO_PLAYER) },
            compact = compact,
            modifier = Modifier
                .weight(1f)
                .testTag("cgk_mode_berdua"),
            picture = {
                // Two geometric clay bowls/seeds icon (zero people, faces, or hands!)
                Canvas(modifier = Modifier.size(if (compact) 28.dp else 36.dp)) {
                    val r = size.minDimension * 0.26f
                    drawCircle(
                        color = CongklakPalette.TeakFace,
                        radius = r,
                        center = Offset(size.width * 0.32f, size.height * 0.56f)
                    )
                    drawCircle(
                        color = CongklakPalette.TeakLip,
                        radius = r,
                        center = Offset(size.width * 0.32f, size.height * 0.56f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = CongklakPalette.ButtonYellow,
                        radius = r,
                        center = Offset(size.width * 0.68f, size.height * 0.44f)
                    )
                    drawCircle(
                        color = CongklakPalette.ButtonYellowLip,
                        radius = r,
                        center = Offset(size.width * 0.68f, size.height * 0.44f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        )
    }
}

@Composable
private fun BoardSizeChoiceRow(
    selectedSize: CongklakBoardSize,
    onSelect: (CongklakBoardSize) -> Unit,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OptionTileButton(
            label = CongklakStrings.BOARD_SMALL,
            isSelected = selectedSize == CongklakBoardSize.SMALL,
            onClick = { onSelect(CongklakBoardSize.SMALL) },
            compact = compact,
            modifier = Modifier
                .weight(1f)
                .testTag("cgk_board_small"),
            picture = {
                MiniBoardDiagram(holesPerSide = 5, modifier = Modifier.size(width = 58.dp, height = 26.dp))
            }
        )
        OptionTileButton(
            label = CongklakStrings.BOARD_LARGE,
            isSelected = selectedSize == CongklakBoardSize.LARGE,
            onClick = { onSelect(CongklakBoardSize.LARGE) },
            compact = compact,
            modifier = Modifier
                .weight(1f)
                .testTag("cgk_board_large"),
            picture = {
                MiniBoardDiagram(holesPerSide = 7, modifier = Modifier.size(width = 72.dp, height = 26.dp))
            }
        )
    }
}

@Composable
private fun DifficultyChoiceRow(
    selectedDifficulty: CongklakDifficulty,
    onSelect: (CongklakDifficulty) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val entries = listOf(
            Triple(CongklakDifficulty.EASY, CongklakStrings.LEVEL_EASY, 1),
            Triple(CongklakDifficulty.MEDIUM, CongklakStrings.LEVEL_MEDIUM, 2),
            Triple(CongklakDifficulty.HARD, CongklakStrings.LEVEL_HARD, 3)
        )
        for ((diff, label, dots) in entries) {
            OptionTileButton(
                label = label,
                isSelected = selectedDifficulty == diff,
                onClick = { onSelect(diff) },
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cgk_diff_${diff.id}"),
                picture = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(dots) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(CongklakPalette.TeakFace)
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun OptionTileButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit
) {
    val fill = if (isSelected) CongklakPalette.SelectedTint else CongklakPalette.CardCream
    val lip = if (isSelected) CongklakPalette.SelectedLip else CongklakPalette.CardLip
    val borderColor = if (isSelected) CongklakPalette.Ink else CongklakPalette.CardLip
    val borderWidth = if (isSelected) 2.5.dp else 1.25.dp

    Box(
        modifier = modifier
            .heightIn(min = if (compact) 54.dp else 68.dp)
            .cgkClayPill(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 18.dp,
                lipHeight = 4.dp,
                borderColor = borderColor,
                borderWidth = borderWidth
            )
            .cgkFocusRing(18.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics {
                selected = isSelected
            }
            .padding(
                start = 10.dp,
                end = 10.dp,
                top = if (compact) 7.dp else 9.dp,
                bottom = if (compact) 11.dp else 13.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                picture()
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = CongklakPalette.Ink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = CgkBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = CongklakPalette.Ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniBoardDiagram(holesPerSide: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        val corner = CornerRadius(h * 0.48f, h * 0.48f)
        drawRoundRect(
            color = CongklakPalette.TeakFace,
            size = size,
            cornerRadius = corner
        )
        drawRoundRect(
            color = CongklakPalette.TeakLip,
            size = size,
            cornerRadius = corner,
            style = Stroke(width = 1.5.dp.toPx())
        )
        val storeR = h * 0.24f
        drawCircle(CongklakPalette.TeakHoleDark, storeR, Offset(h * 0.34f, h * 0.5f))
        drawCircle(CongklakPalette.TeakHoleDark, storeR, Offset(w - h * 0.34f, h * 0.5f))

        val innerStart = h * 0.68f
        val innerEnd = w - h * 0.68f
        val step = (innerEnd - innerStart) / holesPerSide
        val dotR = min(step * 0.34f, h * 0.16f)
        for (i in 0 until holesPerSide) {
            val cx = innerStart + (i + 0.5f) * step
            drawCircle(CongklakPalette.TeakHoleDark, dotR, Offset(cx, h * 0.33f))
            drawCircle(CongklakPalette.TeakHoleDark, dotR, Offset(cx, h * 0.67f))
        }
    }
}

/**
 * Finished screen: both stores shown side by side with their actual seeds and totals
 * counting up together in under 1.5s, one gentle sentence, newly unlocked seed set if any,
 * and up to 24 pooled paper confetti pieces on win or draw (never on gentle loss).
 */
@Composable
internal fun CongklakFinishedScreen(
    finalState: CongklakGameState,
    seedSet: CongklakSeedSet,
    newlyUnlockedSeed: CongklakSeedSet?,
    artCache: CongklakArtCache,
    reducedMotion: Boolean,
    onViewCollection: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p1Total = finalState.storeCount(CongklakPlayer.PLAYER_1)
    val p2Total = finalState.storeCount(CongklakPlayer.PLAYER_2)
    val outcome = finalState.outcome() ?: CongklakOutcome.DRAW

    val headline = when {
        outcome == CongklakOutcome.DRAW -> CongklakStrings.DRAW
        finalState.mode == CongklakMode.VS_HAHO && outcome == CongklakOutcome.PLAYER_1_WIN -> CongklakStrings.WIN_YOU
        finalState.mode == CongklakMode.VS_HAHO && outcome == CongklakOutcome.PLAYER_2_WIN -> CongklakStrings.WIN_HAHO
        outcome == CongklakOutcome.PLAYER_1_WIN -> CongklakStrings.twoPlayerWin(1)
        else -> CongklakStrings.twoPlayerWin(2)
    }

    val celebrateConfetti = !reducedMotion && (
        outcome == CongklakOutcome.DRAW ||
            outcome == CongklakOutcome.PLAYER_1_WIN ||
            finalState.mode == CongklakMode.TWO_PLAYER
        )

    // Count up both stores together in under 1.5 seconds (1150ms)
    val countProgress = remember(finalState, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    LaunchedEffect(finalState, reducedMotion) {
        if (!reducedMotion) {
            countProgress.animateTo(1f, tween(durationMillis = 1150, easing = LinearEasing))
        }
    }

    val p1Display = (p1Total * countProgress.value).roundToInt().coerceIn(0, p1Total)
    val p2Display = (p2Total * countProgress.value).roundToInt().coerceIn(0, p2Total)

    val seedThumb by produceState<ImageBitmap?>(
        initialValue = artCache.peekCollectionThumbnail(seedSet),
        seedSet
    ) {
        value = artCache.loadCollectionThumbnail(seedSet, 128)
    }
    val unlockedThumb by produceState<ImageBitmap?>(
        initialValue = newlyUnlockedSeed?.let { artCache.peekCollectionThumbnail(it) },
        newlyUnlockedSeed
    ) {
        value = newlyUnlockedSeed?.let { artCache.loadCollectionThumbnail(it, 128) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("cgk_finished_screen")
    ) {
        // Optional pooled paper confetti (max 24 pieces, finite 2.4s fall, stops automatically)
        if (celebrateConfetti) {
            PooledPaperConfetti(modifier = Modifier.fillMaxSize())
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .cgkClayPill(
                        fillColor = CongklakPalette.CreamSurface,
                        lipColor = CongklakPalette.CardLip,
                        cornerRadius = 28.dp,
                        lipHeight = 6.dp
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Both stores side by side with their seeds & counting totals
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FinishedStoreBowl(
                        count = p1Display,
                        winnerHighlight = outcome == CongklakOutcome.PLAYER_1_WIN || outcome == CongklakOutcome.DRAW,
                        seedBitmap = seedThumb,
                        seedSet = seedSet,
                        label = if (finalState.mode == CongklakMode.TWO_PLAYER) CongklakStrings.PLAYER_1 else null,
                        showBoat = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cgk_finish_store_p1")
                    )
                    FinishedStoreBowl(
                        count = p2Display,
                        winnerHighlight = outcome == CongklakOutcome.PLAYER_2_WIN || outcome == CongklakOutcome.DRAW,
                        seedBitmap = seedThumb,
                        seedSet = seedSet,
                        label = if (finalState.mode == CongklakMode.TWO_PLAYER) CongklakStrings.PLAYER_2 else null,
                        showBoat = finalState.mode == CongklakMode.VS_HAHO,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cgk_finish_store_p2")
                    )
                }

                // One friendly sentence
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = CgkHeadingFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CongklakPalette.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("cgk_finish_headline")
                )

                // Newly unlocked seed set banner (if one opened)
                if (newlyUnlockedSeed != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cgkClayPill(
                                fillColor = CongklakPalette.SelectedTint,
                                lipColor = CongklakPalette.SelectedLip,
                                cornerRadius = 20.dp,
                                lipHeight = 4.dp
                            )
                            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp)
                            .testTag("cgk_finish_unlocked_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        if (unlockedThumb != null) {
                            Image(
                                bitmap = unlockedThumb!!,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Text(
                            text = CongklakStrings.newSeedUnlocked(newlyUnlockedSeed.displayName),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = CgkBodyFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CongklakPalette.Ink,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Buttons: "Lihat Koleksi" and "Selesai" (never auto-start another game!)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 360.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CgkPillButton(
                                text = CongklakStrings.BTN_COLLECTION,
                                onClick = onViewCollection,
                                primary = true,
                                reducedMotion = reducedMotion,
                                minHeight = 64.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cgk_finish_collection_btn")
                            )
                            CgkPillButton(
                                text = CongklakStrings.BTN_DONE,
                                onClick = onDone,
                                primary = false,
                                reducedMotion = reducedMotion,
                                minHeight = 56.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cgk_finish_done_btn")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CgkPillButton(
                                text = CongklakStrings.BTN_COLLECTION,
                                onClick = onViewCollection,
                                primary = true,
                                reducedMotion = reducedMotion,
                                minHeight = 64.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cgk_finish_collection_btn")
                            )
                            CgkPillButton(
                                text = CongklakStrings.BTN_DONE,
                                onClick = onDone,
                                primary = false,
                                reducedMotion = reducedMotion,
                                minHeight = 64.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cgk_finish_done_btn")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishedStoreBowl(
    count: Int,
    winnerHighlight: Boolean,
    seedBitmap: ImageBitmap?,
    seedSet: CongklakSeedSet,
    label: String?,
    showBoat: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .cgkClayPill(
                fillColor = if (winnerHighlight) CongklakPalette.SelectedTint else CongklakPalette.CardCream,
                lipColor = if (winnerHighlight) CongklakPalette.SelectedLip else CongklakPalette.CardLip,
                cornerRadius = 22.dp,
                lipHeight = 4.dp,
                borderColor = if (winnerHighlight) CongklakPalette.Ink else CongklakPalette.CardLip,
                borderWidth = if (winnerHighlight) 2.dp else 1.25.dp
            )
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showBoat) {
            Image(
                painter = painterResource(R.drawable.clay_ic_boat),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp)
            )
        } else if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = CgkHeadingFont,
                    fontWeight = FontWeight.Bold
                ),
                color = CongklakPalette.Ink,
                maxLines = 1
            )
        } else {
            // Matching spacer height for visual symmetry with Haho's boat icon
            if (seedBitmap != null) {
                Image(
                    bitmap = seedBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(30.dp)
                )
            } else {
                Spacer(Modifier.height(30.dp))
            }
        }

        // Carved wooden bowl showing up to 24 seeds inside
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
        ) {
            val rx = size.width * 0.44f
            val ry = size.height * 0.44f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val topLeft = Offset(cx - rx, cy - ry)
            val ovalSize = Size(rx * 2f, ry * 2f)

            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF4E2A12), Color(0xFF8C5630), Color(0xFFDFA66E)),
                    start = topLeft,
                    end = Offset(cx + rx, cy + ry)
                ),
                topLeft = topLeft,
                size = ovalSize
            )
            // Inner cast shadow crescent for concave depth
            drawOval(
                color = Color(0x553B1E0B),
                topLeft = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 2.dp.toPx()),
                size = Size(ovalSize.width - 4.dp.toPx(), ovalSize.height - 4.dp.toPx()),
                style = Stroke(width = 4.dp.toPx())
            )
            drawOval(
                color = CongklakPalette.TeakLip,
                topLeft = topLeft,
                size = ovalSize,
                style = Stroke(width = 2.5.dp.toPx())
            )

            val drawn = min(count, 24)
            val seedPx = min(rx, ry) * 0.46f
            val golden = 2.3999632f
            val pts = (0 until drawn).map { i ->
                val frac = sqrt((i + 0.4f) / 24f).coerceIn(0.12f, 0.78f)
                val ang = i * golden
                Offset(cx + cos(ang) * rx * frac, cy + sin(ang) * ry * frac)
            }.sortedBy { it.y }
            for (pt in pts) {
                val sx = pt.x
                val sy = pt.y
                // Grounded contact shadow beneath each bead
                drawOval(
                    color = Color(0x4D1E120A),
                    topLeft = Offset(sx - seedPx * 0.42f, sy + seedPx * 0.08f),
                    size = Size(seedPx * 0.84f, seedPx * 0.56f)
                )
                if (seedBitmap != null) {
                    val sz = seedPx.roundToInt().coerceAtLeast(10)
                    drawImage(
                        image = seedBitmap,
                        dstOffset = IntOffset((sx - sz * 0.5f).roundToInt(), (sy - sz * 0.5f).roundToInt()),
                        dstSize = IntSize(sz, sz)
                    )
                } else {
                    drawCircle(
                        color = Color(seedSet.baseColorArgb),
                        radius = seedPx * 0.45f,
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        // Crisp total seed count
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = CgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = CongklakPalette.Ink
        )
    }
}

private data class ConfettiPiece(
    val startXFrac: Float,
    val speedFrac: Float,
    val swayAmp: Float,
    val phase: Float,
    val sizeDp: Float,
    val rotSpeed: Float,
    val color: Color
)

/** Reused pool of exactly 24 lightweight paper confetti pieces, finite 2.4s fall (stops automatically). */
@Composable
private fun PooledPaperConfetti(modifier: Modifier = Modifier) {
    val pool = remember {
        List(24) { i ->
            val h = (i * 2654435761L) and 0xFFFFL
            ConfettiPiece(
                startXFrac = ((i + 0.5f) / 24f),
                speedFrac = 0.36f + ((h % 100) / 100f) * 0.28f,
                swayAmp = 14f + ((h ushr 4) % 18),
                phase = (i * 0.75f),
                sizeDp = 7f + (i % 4) * 2f,
                rotSpeed = if (i % 2 == 0) 140f else -120f,
                color = CongklakPalette.ConfettiColors[i % CongklakPalette.ConfettiColors.size]
            )
        }
    }
    val elapsedSec = remember { mutableFloatStateOf(0f) }
    var finished by remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (elapsedSec.floatValue < 2.4f) {
            withFrameNanos { now ->
                if (last != 0L) {
                    elapsedSec.floatValue += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                last = now
            }
        }
        finished = true
    }

    if (finished) return

    Canvas(modifier = modifier) {
        // Read elapsedSec strictly inside DrawScope so confetti causes zero recomposition.
        val t = elapsedSec.floatValue
        if (t >= 2.4f) return@Canvas
        val alpha = ((2.4f - t) / 0.5f).coerceIn(0f, 1f)
        for (p in pool) {
            val y = -20f + t * p.speedFrac * size.height * 1.15f
            if (y > size.height + 24f) continue
            val x = p.startXFrac * size.width + sin(t * 3.5f + p.phase) * p.swayAmp * density
            val w = p.sizeDp * density
            val h = w * 0.62f
            rotate(degrees = t * p.rotSpeed + p.phase * 40f, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - w * 0.5f, y - h * 0.5f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}

/**
 * Collection screen ("Koleksi Biji"): all 6 seed sets.
 * Open sets display their real image and "Pakai" / "Dipakai"; tap to play with it.
 * Locked sets display a plain grey-brown outline of the seed and "Belum terbuka".
 */
@Composable
internal fun CongklakCollectionScreen(
    unlockedSeedIds: Set<String>,
    selectedSeedSet: CongklakSeedSet,
    artCache: CongklakArtCache,
    reducedMotion: Boolean,
    onSelectSeedSet: (CongklakSeedSet) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("cgk_collection_screen")
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CgkRoundBackButton(
                onClick = onBack,
                reducedMotion = reducedMotion,
                modifier = Modifier.testTag("cgk_collection_back_btn")
            )
            CgkTitlePill(
                title = CongklakStrings.COLLECTION_TITLE,
                modifier = Modifier.testTag("cgk_collection_title")
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val columns = if (maxWidth >= 560.dp) 3 else 2
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(CongklakSeedSet.entries, key = { it.id }) { seed ->
                    val unlocked = seed.id in unlockedSeedIds
                    val isSelected = seed == selectedSeedSet && unlocked
                    CollectionSeedCard(
                        seedSet = seed,
                        unlocked = unlocked,
                        isSelected = isSelected,
                        artCache = artCache,
                        onClick = {
                            if (unlocked) onSelectSeedSet(seed)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionSeedCard(
    seedSet: CongklakSeedSet,
    unlocked: Boolean,
    isSelected: Boolean,
    artCache: CongklakArtCache,
    onClick: () -> Unit
) {
    val thumb by produceState<ImageBitmap?>(
        initialValue = if (unlocked) artCache.peekCollectionThumbnail(seedSet) else null,
        seedSet,
        unlocked
    ) {
        value = if (unlocked) artCache.loadCollectionThumbnail(seedSet, 160) else null
    }

    val statusText = when {
        !unlocked -> CongklakStrings.LOCKED
        isSelected -> CongklakStrings.USING_SEED
        else -> CongklakStrings.USE_SEED
    }
    val cd = if (unlocked) {
        "${seedSet.displayName}, $statusText"
    } else {
        "${seedSet.displayName}, ${CongklakStrings.LOCKED}"
    }

    val fill = when {
        !unlocked -> CongklakPalette.LockedCardFill
        isSelected -> CongklakPalette.SelectedTint
        else -> CongklakPalette.CardCream
    }
    val lip = when {
        !unlocked -> CongklakPalette.CardLip
        isSelected -> CongklakPalette.SelectedLip
        else -> CongklakPalette.CardLip
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cgk_seed_card_${seedSet.id}")
            .cgkClayPill(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 22.dp,
                lipHeight = 4.dp,
                borderColor = if (isSelected) CongklakPalette.Ink else CongklakPalette.CardLip,
                borderWidth = if (isSelected) 2.5.dp else 1.25.dp
            )
            .cgkFocusRing(22.dp)
            .then(
                if (unlocked) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .semantics {
                contentDescription = cd
                if (unlocked) selected = isSelected
            }
            .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(74.dp),
            contentAlignment = Alignment.Center
        ) {
            if (unlocked && thumb != null) {
                Image(
                    bitmap = thumb!!,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Plain grey-brown outline of the seed for locked sets (never a face or colour alone)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLockedSeedOutline(seedSet)
                }
            }
        }

        Text(
            text = seedSet.displayName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = CgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = if (unlocked) CongklakPalette.Ink else CongklakPalette.MutedInk,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier
                .background(
                    color = when {
                        !unlocked -> CongklakPalette.CardLip.copy(alpha = 0.45f)
                        isSelected -> CongklakPalette.ButtonYellow
                        else -> CongklakPalette.CreamSurface
                    },
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = CongklakPalette.Ink,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = CgkBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = if (unlocked) CongklakPalette.Ink else CongklakPalette.MutedInk,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Draws a calm grey-brown silhouette outline for each locked seed set. */
private fun DrawScope.drawLockedSeedOutline(seedSet: CongklakSeedSet) {
    val stroke = Stroke(width = 2.4.dp.toPx())
    val color = CongklakPalette.LockedOutline
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val u = size.minDimension * 0.38f

    when (seedSet) {
        CongklakSeedSet.SAWO -> {
            val path = Path().apply {
                moveTo(cx - u * 1.05f, cy)
                cubicTo(cx - u * 0.8f, cy - u * 0.72f, cx + u * 0.65f, cy - u * 0.72f, cx + u * 1.05f, cy)
                cubicTo(cx + u * 0.65f, cy + u * 0.72f, cx - u * 0.8f, cy + u * 0.72f, cx - u * 1.05f, cy)
                close()
            }
            drawPath(path, color, style = stroke)
        }
        CongklakSeedSet.KERANG -> {
            drawOval(color, Offset(cx - u * 0.78f, cy - u * 0.96f), Size(u * 1.56f, u * 1.92f), style = stroke)
            drawOval(color.copy(alpha = 0.45f), Offset(cx - u * 0.50f, cy - u * 0.65f), Size(u, u * 1.30f), style = Stroke(width = 1.4.dp.toPx()))
        }
        CongklakSeedSet.KERIKIL -> {
            drawOval(color, Offset(cx - u * 0.98f, cy - u * 0.84f), Size(u * 1.96f, u * 1.68f), style = stroke)
        }
        CongklakSeedSet.SAGA -> {
            drawOval(color, Offset(cx - u * 0.74f, cy - u * 0.96f), Size(u * 1.48f, u * 1.92f), style = stroke)
        }
        CongklakSeedSet.KACA -> {
            drawCircle(color, radius = u * 0.92f, center = Offset(cx, cy), style = stroke)
            drawArc(
                color = color.copy(alpha = 0.55f),
                startAngle = 200f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.66f, cy - u * 0.66f),
                size = Size(u * 1.32f, u * 1.32f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
        CongklakSeedSet.EMAS -> {
            drawCircle(color, radius = u * 0.92f, center = Offset(cx, cy), style = stroke)
            val leaf = Path().apply {
                moveTo(cx, cy - u * 0.48f)
                cubicTo(cx + u * 0.42f, cy - u * 0.12f, cx + u * 0.36f, cy + u * 0.32f, cx, cy + u * 0.48f)
                cubicTo(cx - u * 0.36f, cy + u * 0.32f, cx - u * 0.42f, cy - u * 0.12f, cx, cy - u * 0.48f)
                close()
            }
            drawPath(leaf, color, style = Stroke(width = 1.7.dp.toPx()))
            drawLine(color, Offset(cx, cy - u * 0.42f), Offset(cx, cy + u * 0.54f), strokeWidth = 1.4.dp.toPx())
        }
    }
}
