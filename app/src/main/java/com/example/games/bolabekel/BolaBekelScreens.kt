package com.example.games.bolabekel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.rememberPicture

@Composable
internal fun BolaBekelControlsBar(
    state: BolaBekelState,
    enabled: Boolean,
    isCompact: Boolean,
    onToss: () -> Unit,
    onPickNext: () -> Unit,
    onCatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hPad = if (isCompact) 10.dp else 16.dp
    val vPad = if (isCompact) 6.dp else 10.dp
    val btnHeight = if (isCompact) 48.dp else 54.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = vPad),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.phase == BolaBekelPhase.READY) {
            BklClayButton(
                text = BolaBekelStrings.TOSS,
                onClick = onToss,
                enabled = enabled,
                fillColor = BolaBekelPalette.ButtonYellow,
                lipColor = BolaBekelPalette.ButtonYellowLip,
                minHeight = btnHeight,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth()
            )
        } else if (state.phase == BolaBekelPhase.IN_AIR) {
            val picked = state.pickedIdsThisToss.size
            val target = state.currentTargetPick
            val readyToCatch = picked >= target
            BklClayButton(
                text = "${BolaBekelStrings.PICK} ($picked/$target)",
                onClick = onPickNext,
                enabled = enabled && !readyToCatch,
                fillColor = BolaBekelPalette.ButtonMint,
                lipColor = BolaBekelPalette.ButtonMintLip,
                minHeight = btnHeight,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            )
            BklClayButton(
                text = BolaBekelStrings.CATCH,
                onClick = onCatch,
                enabled = enabled && readyToCatch,
                fillColor = if (readyToCatch) BolaBekelPalette.ButtonYellow else BolaBekelPalette.ButtonCream,
                lipColor = if (readyToCatch) BolaBekelPalette.ButtonYellowLip else BolaBekelPalette.ButtonCreamLip,
                minHeight = btnHeight,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun BolaBekelStartOverlay(
    mode: BolaBekelMode,
    count: BolaBekelCount,
    speed: BolaBekelSpeed,
    canStartRound: Boolean,
    dailyLimitReached: Boolean,
    onSelectMode: (BolaBekelMode) -> Unit,
    onSelectCount: (BolaBekelCount) -> Unit,
    onSelectSpeed: (BolaBekelSpeed) -> Unit,
    onStart: () -> Unit,
    onOpenCollection: () -> Unit,
    onExit: () -> Unit,
    isPhoneLandscape: Boolean
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x662D2A4A))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = if (isPhoneLandscape) 8.dp else 16.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isPhoneLandscape) 560.dp else 440.dp)
                .fillMaxWidth()
                .bklClaySurface(
                    fillColor = BolaBekelPalette.CardCream,
                    lipColor = BolaBekelPalette.CardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .padding(horizontal = 18.dp, vertical = if (isPhoneLandscape) 12.dp else 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 8.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BklBackButton(onClick = onExit)
                Image(
                    painter = rememberPicture(R.drawable.bkl_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (isPhoneLandscape) 40.dp else 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Text(
                    text = BolaBekelStrings.TITLE,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = BklHeadingFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = BolaBekelPalette.Ink,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = BolaBekelStrings.START_WHO,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = BklHeadingFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BolaBekelPalette.Ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BolaBekelMode.entries.forEach { m ->
                        BklChoiceChip(
                            label = m.label,
                            selected = mode == m,
                            onClick = { onSelectMode(m) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = BolaBekelStrings.START_COUNT,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = BklHeadingFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BolaBekelPalette.Ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BolaBekelCount.entries.forEach { c ->
                        BklChoiceChip(
                            label = c.label,
                            selected = count == c,
                            onClick = { onSelectCount(c) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = BolaBekelStrings.START_SPEED,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = BklHeadingFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BolaBekelPalette.Ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BolaBekelSpeed.entries.forEach { s ->
                        BklChoiceChip(
                            label = s.label,
                            selected = speed == s,
                            onClick = { onSelectSpeed(s) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (!canStartRound) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BolaBekelPalette.ButtonCoral)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (dailyLimitReached) {
                            BolaBekelStrings.LIMIT_REACHED
                        } else {
                            BolaBekelStrings.NEED_TICKET
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = BklBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BolaBekelPalette.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BklClayButton(
                    text = BolaBekelStrings.SEE_COLLECTION,
                    onClick = onOpenCollection,
                    fillColor = BolaBekelPalette.ButtonCream,
                    lipColor = BolaBekelPalette.ButtonCreamLip,
                    minHeight = 52.dp,
                    modifier = Modifier.weight(1f)
                )
                BklClayButton(
                    text = BolaBekelStrings.PLAY,
                    onClick = onStart,
                    enabled = canStartRound,
                    fillColor = BolaBekelPalette.ButtonYellow,
                    lipColor = BolaBekelPalette.ButtonYellowLip,
                    minHeight = 52.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun BolaBekelFinishedOverlay(
    state: BolaBekelState,
    bekelSet: BolaBekelSet,
    newlyUnlocked: BolaBekelSet?,
    onOpenCollection: () -> Unit,
    onDone: () -> Unit,
    isNarrowPhone: Boolean
) {
    val message = when (state.mode) {
        BolaBekelMode.SENDIRI -> BolaBekelStrings.WIN_SOLO
        BolaBekelMode.BERDUA -> {
            val winnerNum = if (state.winner == BolaBekelPlayer.PEMAIN_2) 2 else 1
            BolaBekelStrings.winPlayer(winnerNum)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x662D2A4A))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .bklClaySurface(
                    fillColor = BolaBekelPalette.CardCream,
                    lipColor = BolaBekelPalette.CardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(BolaBekelArtCache.ballResId((newlyUnlocked ?: bekelSet).ball)),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp)
                )
                Image(
                    painter = rememberPicture(BolaBekelArtCache.seedResId((newlyUnlocked ?: bekelSet).seed)),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp)
                )
            }

            Text(
                text = message,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = BklHeadingFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = BolaBekelPalette.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )

            Text(
                text = "Biji terambil: ${state.p1.totalPicked}" +
                    if (state.mode == BolaBekelMode.BERDUA) " · Pemain 2: ${state.p2.totalPicked}" else "",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = BklBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = BolaBekelPalette.MutedInk,
                textAlign = TextAlign.Center
            )

            if (newlyUnlocked != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BolaBekelPalette.ButtonMint)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = BolaBekelStrings.newSet(newlyUnlocked.name),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = BklBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BolaBekelPalette.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (isNarrowPhone) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BklClayButton(
                        text = BolaBekelStrings.SEE_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = BolaBekelPalette.ButtonCream,
                        lipColor = BolaBekelPalette.ButtonCreamLip,
                        minHeight = 50.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BklClayButton(
                        text = BolaBekelStrings.DONE,
                        onClick = onDone,
                        fillColor = BolaBekelPalette.ButtonYellow,
                        lipColor = BolaBekelPalette.ButtonYellowLip,
                        minHeight = 52.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BklClayButton(
                        text = BolaBekelStrings.SEE_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = BolaBekelPalette.ButtonCream,
                        lipColor = BolaBekelPalette.ButtonCreamLip,
                        minHeight = 52.dp,
                        modifier = Modifier.weight(1f)
                    )
                    BklClayButton(
                        text = BolaBekelStrings.DONE,
                        onClick = onDone,
                        fillColor = BolaBekelPalette.ButtonYellow,
                        lipColor = BolaBekelPalette.ButtonYellowLip,
                        minHeight = 52.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BolaBekelCollectionScreen(
    unlockedIds: Set<String>,
    selectedId: String,
    onSelect: (BolaBekelSet) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BolaBekelPalette.GroundFallback)
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BklBackButton(onClick = onBack)
            Text(
                text = BolaBekelStrings.COLLECTION,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = BklHeadingFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = BolaBekelPalette.Ink,
                modifier = Modifier.semantics { heading() }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BolaBekelSets.ALL.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { set ->
                        val unlocked = set.id in unlockedIds
                        val isSelected = set.id == selectedId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .bklClaySurface(
                                    fillColor = if (isSelected) BolaBekelPalette.SelectedTint else BolaBekelPalette.CardCream,
                                    lipColor = if (isSelected) BolaBekelPalette.SelectedLip else BolaBekelPalette.CardLip,
                                    cornerRadius = 22.dp,
                                    lipHeight = 4.dp,
                                    borderColor = if (isSelected) BolaBekelPalette.Ink else null,
                                    borderWidth = if (isSelected) 2.dp else 0.dp
                                )
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.alpha(if (unlocked) 1f else 0.4f)
                            ) {
                                Image(
                                    painter = rememberPicture(BolaBekelArtCache.ballResId(set.ball)),
                                    contentDescription = null,
                                    modifier = Modifier.size(44.dp)
                                )
                                Image(
                                    painter = rememberPicture(BolaBekelArtCache.seedResId(set.seed)),
                                    contentDescription = null,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Text(
                                text = set.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = BklHeadingFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = BolaBekelPalette.Ink,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BklClayButton(
                                text = when {
                                    !unlocked -> BolaBekelStrings.LOCKED
                                    isSelected -> BolaBekelStrings.IN_USE
                                    else -> BolaBekelStrings.USE
                                },
                                onClick = { if (unlocked) onSelect(set) },
                                enabled = unlocked && !isSelected,
                                fillColor = if (isSelected) BolaBekelPalette.ButtonMint else BolaBekelPalette.ButtonYellow,
                                lipColor = if (isSelected) BolaBekelPalette.ButtonMintLip else BolaBekelPalette.ButtonYellowLip,
                                minHeight = 44.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
