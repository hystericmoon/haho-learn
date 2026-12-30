package com.example.games.damdaman

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.rememberPicture

@Composable
internal fun DamdamanStartOverlay(
    mode: DamdamanMode,
    boardSize: DamdamanBoardSize,
    level: DamdamanLevel,
    canStartRound: Boolean,
    dailyLimitReached: Boolean,
    onSelectMode: (DamdamanMode) -> Unit,
    onSelectBoardSize: (DamdamanBoardSize) -> Unit,
    onSelectLevel: (DamdamanLevel) -> Unit,
    onStart: () -> Unit,
    onOpenCollection: () -> Unit,
    onExit: () -> Unit,
    isPhoneLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x522D2A4A))
            .padding(horizontal = 16.dp, vertical = if (isPhoneLandscape) 10.dp else 18.dp)
    ) {
        DmdBackButton(
            onClick = onExit,
            modifier = Modifier.align(Alignment.TopStart)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = if (isPhoneLandscape) 660.dp else 440.dp)
                .fillMaxWidth()
                .dmdClaySurface(
                    fillColor = DamdamanPalette.CardCream,
                    lipColor = DamdamanPalette.CardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = if (isPhoneLandscape) 14.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 8.dp else 12.dp)
        ) {
            Text(
                text = DamdamanStrings.TITLE,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DmdHeadingFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = DamdamanPalette.Ink,
                textAlign = TextAlign.Center
            )

            // Who to play with
            SectionHeading(DamdamanStrings.START_WHO)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DmdChoiceChip(
                    label = DamdamanStrings.MODE_HAHO,
                    selected = mode == DamdamanMode.LAWAN_HAHO,
                    onClick = { onSelectMode(DamdamanMode.LAWAN_HAHO) },
                    leading = {
                        Image(
                            painter = rememberPicture(R.drawable.clay_ic_boat),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            contentScale = ContentScale.Fit
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                DmdChoiceChip(
                    label = DamdamanStrings.MODE_BERDUA,
                    selected = mode == DamdamanMode.BERDUA,
                    onClick = { onSelectMode(DamdamanMode.BERDUA) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Board size
            SectionHeading(DamdamanStrings.START_BOARD)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DamdamanBoardSize.entries.forEach { size ->
                    DmdChoiceChip(
                        label = "${size.label} (${size.piecesPerPlayer})",
                        selected = boardSize == size,
                        onClick = { onSelectBoardSize(size) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Haho difficulty (only for Lawan Haho)
            if (mode == DamdamanMode.LAWAN_HAHO) {
                SectionHeading(DamdamanStrings.START_LEVEL)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DamdamanLevel.entries.forEach { lv ->
                        DmdChoiceChip(
                            label = lv.label,
                            selected = level == lv,
                            onClick = { onSelectLevel(lv) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (!canStartRound) {
                Text(
                    text = if (dailyLimitReached) DamdamanStrings.LIMIT_REACHED else DamdamanStrings.NEED_TICKET,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DmdBodyFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DamdamanPalette.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .dmdClaySurface(
                            fillColor = DamdamanPalette.SelectedTint,
                            lipColor = DamdamanPalette.SelectedLip,
                            cornerRadius = 16.dp,
                            lipHeight = 2.dp
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DmdClayButton(
                    text = DamdamanStrings.COLLECTION,
                    onClick = onOpenCollection,
                    fillColor = DamdamanPalette.ButtonSage,
                    lipColor = DamdamanPalette.ButtonSageLip,
                    minHeight = 52.dp,
                    modifier = Modifier.weight(1f)
                )
                DmdClayButton(
                    text = DamdamanStrings.PLAY,
                    onClick = onStart,
                    enabled = canStartRound,
                    minHeight = if (isPhoneLandscape) 56.dp else 64.dp,
                    modifier = Modifier.weight(1.25f)
                )
            }
        }
    }
}

@Composable
internal fun DamdamanFinishedOverlay(
    state: DamdamanState,
    pieceSet: DamdamanPieceSet,
    newlyUnlocked: DamdamanPieceSet?,
    onOpenCollection: () -> Unit,
    onDone: () -> Unit,
    isNarrowPhone: Boolean,
    modifier: Modifier = Modifier
) {
    val p1Left = state.remainingPieces(DamdamanPlayer.PEMAIN_1)
    val p2Left = state.remainingPieces(DamdamanPlayer.PEMAIN_2)
    val headline = when (state.winner) {
        DamdamanWinner.DRAW -> DamdamanStrings.DRAW
        DamdamanWinner.PEMAIN_1 ->
            if (state.mode == DamdamanMode.LAWAN_HAHO) DamdamanStrings.WIN_YOU else DamdamanStrings.winPlayer(1)
        DamdamanWinner.PEMAIN_2 ->
            if (state.mode == DamdamanMode.LAWAN_HAHO) DamdamanStrings.WIN_HAHO else DamdamanStrings.winPlayer(2)
        DamdamanWinner.NONE -> DamdamanStrings.DRAW
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x522D2A4A))
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .dmdClaySurface(
                    fillColor = DamdamanPalette.CardCream,
                    lipColor = DamdamanPalette.CardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = DamdamanStrings.TITLE,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DmdHeadingFont,
                    fontWeight = FontWeight.Bold
                ),
                color = DamdamanPalette.MutedInk
            )
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DmdHeadingFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = DamdamanPalette.Ink,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScoreBox(
                    label = if (state.mode == DamdamanMode.LAWAN_HAHO) "Kamu" else "Pemain 1",
                    count = p1Left,
                    resId = DamdamanArtCache.pieceResId(pieceSet, DamdamanPlayer.PEMAIN_1),
                    modifier = Modifier.weight(1f)
                )
                ScoreBox(
                    label = if (state.mode == DamdamanMode.LAWAN_HAHO) "Haho" else "Pemain 2",
                    count = p2Left,
                    resId = DamdamanArtCache.pieceResId(pieceSet, DamdamanPlayer.PEMAIN_2),
                    modifier = Modifier.weight(1f)
                )
            }

            if (newlyUnlocked != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .dmdClaySurface(
                            fillColor = DamdamanPalette.SelectedTint,
                            lipColor = DamdamanPalette.SelectedLip,
                            cornerRadius = 18.dp,
                            lipHeight = 3.dp
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Image(
                        painter = rememberPicture(DamdamanArtCache.pieceResId(newlyUnlocked, DamdamanPlayer.PEMAIN_1)),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Image(
                        painter = rememberPicture(DamdamanArtCache.pieceResId(newlyUnlocked, DamdamanPlayer.PEMAIN_2)),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = DamdamanStrings.newSet(newlyUnlocked.displayName),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DmdBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = DamdamanPalette.Ink,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isNarrowPhone) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DmdClayButton(
                        text = DamdamanStrings.SEE_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = DamdamanPalette.ButtonSage,
                        lipColor = DamdamanPalette.ButtonSageLip,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DmdClayButton(
                        text = DamdamanStrings.DONE,
                        onClick = onDone,
                        minHeight = 56.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DmdClayButton(
                        text = DamdamanStrings.SEE_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = DamdamanPalette.ButtonSage,
                        lipColor = DamdamanPalette.ButtonSageLip,
                        modifier = Modifier.weight(1f)
                    )
                    DmdClayButton(
                        text = DamdamanStrings.DONE,
                        onClick = onDone,
                        minHeight = 56.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun DamdamanCollectionScreen(
    unlockedIds: Set<String>,
    selectedId: String,
    onSelect: (DamdamanPieceSet) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x662D2A4A))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DmdBackButton(onClick = onBack)
            DmdPill(text = DamdamanStrings.COLLECTION)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .dmdClaySurface(
                    fillColor = DamdamanPalette.CardCream,
                    lipColor = DamdamanPalette.CardLip,
                    cornerRadius = 26.dp,
                    lipHeight = 5.dp
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DamdamanPieceSet.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { set ->
                        val unlocked = set.id in unlockedIds
                        val selected = set.id == selectedId
                        PieceSetCard(
                            set = set,
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelect(set) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PieceSetCard(
    set: DamdamanPieceSet,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fill = when {
        selected -> DamdamanPalette.SelectedTint
        unlocked -> DamdamanPalette.CreamSurface
        else -> Color(0xFFECE5DA)
    }
    val lip = when {
        selected -> DamdamanPalette.SelectedLip
        unlocked -> DamdamanPalette.CardLip
        else -> Color(0xFFCFC6B8)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .dmdClaySurface(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 20.dp,
                lipHeight = 4.dp,
                borderColor = if (selected) DamdamanPalette.Ink else null,
                borderWidth = if (selected) 2.dp else 0.dp
            )
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.alpha(if (unlocked) 1f else 0.35f)
        ) {
            Image(
                painter = rememberPicture(DamdamanArtCache.pieceResId(set, DamdamanPlayer.PEMAIN_1)),
                contentDescription = null,
                modifier = Modifier.size(44.dp)
            )
            Image(
                painter = rememberPicture(DamdamanArtCache.pieceResId(set, DamdamanPlayer.PEMAIN_2)),
                contentDescription = null,
                modifier = Modifier.size(44.dp)
            )
        }
        Text(
            text = set.displayName,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = DmdHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = DamdamanPalette.Ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        selected -> DamdamanPalette.ButtonYellow
                        unlocked -> DamdamanPalette.ButtonSage
                        else -> Color(0xFFD9D0C3)
                    }
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = when {
                    selected -> DamdamanStrings.IN_USE
                    unlocked -> DamdamanStrings.USE
                    else -> DamdamanStrings.LOCKED
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = DmdBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = DamdamanPalette.Ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScoreBox(
    label: String,
    count: Int,
    resId: Int,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .dmdClaySurface(
                fillColor = DamdamanPalette.CreamSurface,
                lipColor = DamdamanPalette.CardLip,
                cornerRadius = 18.dp,
                lipHeight = 3.dp
            )
            .padding(12.dp)
    ) {
        Image(
            painter = rememberPicture(resId),
            contentDescription = null,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = DmdBodyFont,
                fontWeight = FontWeight.Bold
            ),
            color = DamdamanPalette.MutedInk
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = DmdHeadingFont,
                fontWeight = FontWeight.ExtraBold
            ),
            color = DamdamanPalette.Ink
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = DmdBodyFont,
            fontWeight = FontWeight.Bold
        ),
        color = DamdamanPalette.MutedInk,
        modifier = Modifier.fillMaxWidth()
    )
}
