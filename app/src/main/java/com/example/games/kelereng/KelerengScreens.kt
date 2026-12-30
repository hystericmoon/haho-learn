package com.example.games.kelereng

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.rememberPicture

/** Compact accessible aim/power bar matching touch & TalkBack users (zero jargon). */
@Composable
internal fun KelerengAimControls(
    aimPower: Float,
    enabled: Boolean,
    isCompact: Boolean,
    isLandscape: Boolean,
    onAimLeft: () -> Unit,
    onAimRight: () -> Unit,
    onSelectPower: (Float) -> Unit,
    onShoot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftGlyph = if (isLandscape) "▲" else "◀"
    val rightGlyph = if (isLandscape) "▼" else "▶"
    val leftDesc = if (isLandscape) "Arahkan ke atas" else KelerengStrings.AIM_LEFT
    val rightDesc = if (isLandscape) "Arahkan ke bawah" else KelerengStrings.AIM_RIGHT
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = if (isCompact) 4.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlrClayButton(
                text = leftGlyph,
                onClick = onAimLeft,
                enabled = enabled,
                fillColor = KelerengPalette.ButtonCream,
                lipColor = KelerengPalette.ButtonCreamLip,
                minHeight = 48.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.semantics { contentDescription = leftDesc }
            )
            KlrClayButton(
                text = rightGlyph,
                onClick = onAimRight,
                enabled = enabled,
                fillColor = KelerengPalette.ButtonCream,
                lipColor = KelerengPalette.ButtonCreamLip,
                minHeight = 48.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.semantics { contentDescription = rightDesc }
            )

            if (!isCompact) {
                val presets = listOf(
                    KelerengStrings.POWER_SOFT to 0.44f,
                    KelerengStrings.POWER_MED to 0.70f,
                    KelerengStrings.POWER_STRONG to 0.94f
                )
                presets.forEach { (label, valPower) ->
                    val selected = kotlin.math.abs(aimPower - valPower) < 0.14f
                    KlrChoiceChip(
                        label = label,
                        selected = selected,
                        onClick = { if (enabled) onSelectPower(valPower) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                val label = when {
                    aimPower < 0.57f -> KelerengStrings.POWER_SOFT
                    aimPower < 0.82f -> KelerengStrings.POWER_MED
                    else -> KelerengStrings.POWER_STRONG
                }
                val nextPower = when {
                    aimPower < 0.57f -> 0.70f
                    aimPower < 0.82f -> 0.94f
                    else -> 0.44f
                }
                KlrClayButton(
                    text = label,
                    onClick = { if (enabled) onSelectPower(nextPower) },
                    enabled = enabled,
                    fillColor = KelerengPalette.ButtonTeal,
                    lipColor = KelerengPalette.ButtonTealLip,
                    minHeight = 48.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            KlrClayButton(
                text = KelerengStrings.SHOOT,
                onClick = onShoot,
                enabled = enabled,
                fillColor = KelerengPalette.ButtonYellow,
                lipColor = KelerengPalette.ButtonYellowLip,
                minHeight = 48.dp,
                contentPadding = PaddingValues(horizontal = if (isCompact) 18.dp else 24.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
internal fun KelerengStartOverlay(
    mode: KelerengMode,
    boardSize: KelerengBoardSize,
    level: KelerengLevel,
    canStartRound: Boolean,
    dailyLimitReached: Boolean,
    onSelectMode: (KelerengMode) -> Unit,
    onSelectBoardSize: (KelerengBoardSize) -> Unit,
    onSelectLevel: (KelerengLevel) -> Unit,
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
        KlrBackButton(
            onClick = onExit,
            modifier = Modifier.align(Alignment.TopStart)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = if (isPhoneLandscape) 660.dp else 440.dp)
                .fillMaxWidth()
                .klrClaySurface(
                    fillColor = KelerengPalette.CardCream,
                    lipColor = KelerengPalette.CardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = if (isPhoneLandscape) 14.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 8.dp else 12.dp)
        ) {
            Text(
                text = KelerengStrings.TITLE,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = KlrHeadingFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = KelerengPalette.Ink,
                textAlign = TextAlign.Center
            )

            SectionHeading(KelerengStrings.START_WHO)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KlrChoiceChip(
                    label = KelerengStrings.MODE_HAHO,
                    selected = mode == KelerengMode.LAWAN_HAHO,
                    onClick = { onSelectMode(KelerengMode.LAWAN_HAHO) },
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
                KlrChoiceChip(
                    label = KelerengStrings.MODE_BERDUA,
                    selected = mode == KelerengMode.BERDUA,
                    onClick = { onSelectMode(KelerengMode.BERDUA) },
                    modifier = Modifier.weight(1f)
                )
            }

            SectionHeading(KelerengStrings.START_COUNT)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KelerengBoardSize.entries.forEach { size ->
                    KlrChoiceChip(
                        label = "${size.label} (${size.targetCount})",
                        selected = boardSize == size,
                        onClick = { onSelectBoardSize(size) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (mode == KelerengMode.LAWAN_HAHO) {
                SectionHeading(KelerengStrings.START_LEVEL)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KelerengLevel.entries.forEach { lv ->
                        KlrChoiceChip(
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
                    text = if (dailyLimitReached) KelerengStrings.LIMIT_REACHED else KelerengStrings.NEED_TICKET,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = KlrBodyFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KelerengPalette.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .klrClaySurface(
                            fillColor = KelerengPalette.SelectedTint,
                            lipColor = KelerengPalette.SelectedLip,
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
                KlrClayButton(
                    text = KelerengStrings.COLLECTION,
                    onClick = onOpenCollection,
                    fillColor = KelerengPalette.ButtonMint,
                    lipColor = KelerengPalette.ButtonMintLip,
                    minHeight = 52.dp,
                    modifier = Modifier.weight(1f)
                )
                KlrClayButton(
                    text = KelerengStrings.PLAY,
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
internal fun KelerengFinishedOverlay(
    state: KelerengState,
    marbleSet: KelerengMarbleSet,
    newlyUnlocked: KelerengMarbleSet?,
    onOpenCollection: () -> Unit,
    onDone: () -> Unit,
    isNarrowPhone: Boolean,
    modifier: Modifier = Modifier
) {
    val headline = when (state.winner) {
        KelerengWinner.DRAW -> KelerengStrings.DRAW
        KelerengWinner.PEMAIN_1 ->
            if (state.mode == KelerengMode.LAWAN_HAHO) KelerengStrings.WIN_YOU else KelerengStrings.winPlayer(1)
        KelerengWinner.PEMAIN_2 ->
            if (state.mode == KelerengMode.LAWAN_HAHO) KelerengStrings.WIN_HAHO else KelerengStrings.winPlayer(2)
        KelerengWinner.NONE -> KelerengStrings.DRAW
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
                .klrClaySurface(
                    fillColor = KelerengPalette.CardCream,
                    lipColor = KelerengPalette.CardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = KelerengStrings.TITLE,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = KlrHeadingFont,
                    fontWeight = FontWeight.Bold
                ),
                color = KelerengPalette.MutedInk
            )
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = KlrHeadingFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = KelerengPalette.Ink,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScoreBox(
                    label = if (state.mode == KelerengMode.LAWAN_HAHO) "Kamu" else "Pemain 1",
                    count = state.scoreP1,
                    resId = KelerengArtCache.spriteResId(marbleSet.p1Shooter),
                    modifier = Modifier.weight(1f)
                )
                ScoreBox(
                    label = if (state.mode == KelerengMode.LAWAN_HAHO) "Haho" else "Pemain 2",
                    count = state.scoreP2,
                    resId = KelerengArtCache.spriteResId(marbleSet.p2Shooter),
                    modifier = Modifier.weight(1f)
                )
            }

            if (newlyUnlocked != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .klrClaySurface(
                            fillColor = KelerengPalette.SelectedTint,
                            lipColor = KelerengPalette.SelectedLip,
                            cornerRadius = 18.dp,
                            lipHeight = 3.dp
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Image(
                        painter = rememberPicture(KelerengArtCache.spriteResId(newlyUnlocked.p1Shooter)),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Image(
                        painter = rememberPicture(KelerengArtCache.spriteResId(newlyUnlocked.p2Shooter)),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = KelerengStrings.newSet(newlyUnlocked.displayName),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = KlrBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KelerengPalette.Ink,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isNarrowPhone) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KlrClayButton(
                        text = KelerengStrings.SEE_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = KelerengPalette.ButtonMint,
                        lipColor = KelerengPalette.ButtonMintLip,
                        modifier = Modifier.fillMaxWidth()
                    )
                    KlrClayButton(
                        text = KelerengStrings.DONE,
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
                    KlrClayButton(
                        text = KelerengStrings.SEE_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = KelerengPalette.ButtonMint,
                        lipColor = KelerengPalette.ButtonMintLip,
                        modifier = Modifier.weight(1f)
                    )
                    KlrClayButton(
                        text = KelerengStrings.DONE,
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
internal fun KelerengCollectionScreen(
    unlockedIds: Set<String>,
    selectedId: String,
    onSelect: (KelerengMarbleSet) -> Unit,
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
            KlrBackButton(onClick = onBack)
            KlrPill(text = KelerengStrings.COLLECTION)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .klrClaySurface(
                    fillColor = KelerengPalette.CardCream,
                    lipColor = KelerengPalette.CardLip,
                    cornerRadius = 26.dp,
                    lipHeight = 5.dp
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KelerengMarbleSet.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { set ->
                        val unlocked = set.id in unlockedIds
                        val selected = set.id == selectedId
                        MarbleSetCard(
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
private fun MarbleSetCard(
    set: KelerengMarbleSet,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fill = when {
        selected -> KelerengPalette.SelectedTint
        unlocked -> KelerengPalette.CreamSurface
        else -> Color(0xFFECE5DA)
    }
    val lip = when {
        selected -> KelerengPalette.SelectedLip
        unlocked -> KelerengPalette.CardLip
        else -> Color(0xFFCFC6B8)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .klrClaySurface(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 20.dp,
                lipHeight = 4.dp,
                borderColor = if (selected) KelerengPalette.Ink else null,
                borderWidth = if (selected) 2.dp else 0.dp
            )
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.alpha(if (unlocked) 1f else 0.35f)
        ) {
            Image(
                painter = rememberPicture(KelerengArtCache.spriteResId(set.p1Shooter)),
                contentDescription = null,
                modifier = Modifier.size(40.dp)
            )
            Image(
                painter = rememberPicture(KelerengArtCache.spriteResId(set.p2Shooter)),
                contentDescription = null,
                modifier = Modifier.size(40.dp)
            )
        }
        Text(
            text = set.displayName,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = KlrHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = KelerengPalette.Ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        selected -> KelerengPalette.ButtonYellow
                        unlocked -> KelerengPalette.ButtonMint
                        else -> Color(0xFFD9D0C3)
                    }
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = when {
                    selected -> KelerengStrings.IN_USE
                    unlocked -> KelerengStrings.USE
                    else -> KelerengStrings.LOCKED
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = KlrBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = KelerengPalette.Ink,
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
            .klrClaySurface(
                fillColor = KelerengPalette.CreamSurface,
                lipColor = KelerengPalette.CardLip,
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
                fontFamily = KlrBodyFont,
                fontWeight = FontWeight.Bold
            ),
            color = KelerengPalette.MutedInk
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = KlrHeadingFont,
                fontWeight = FontWeight.ExtraBold
            ),
            color = KelerengPalette.Ink
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = KlrBodyFont,
            fontWeight = FontWeight.Bold
        ),
        color = KelerengPalette.MutedInk,
        modifier = Modifier.fillMaxWidth()
    )
}
