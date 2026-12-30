package com.example.games.engklek

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.rememberPicture
import kotlin.math.sin

@Composable
internal fun EngklekStartOverlay(
    mode: EngklekMode,
    court: EngklekCourt,
    level: EngklekLevel,
    gaco: EngklekGaco,
    reducedMotion: Boolean,
    blockedReason: String?,
    onSelectMode: (EngklekMode) -> Unit,
    onSelectCourt: (EngklekCourt) -> Unit,
    onSelectLevel: (EngklekLevel) -> Unit,
    onSelectGaco: (EngklekGaco) -> Unit,
    onStartPlay: () -> Unit,
    onOpenCollection: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("egk_start_screen")
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val compactH = maxHeight < 460.dp
        val narrowW = maxWidth < 420.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compactH) 6.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (narrowW) 6.dp else 10.dp)
            ) {
                EgkRoundBackButton(onClick = onBack, reducedMotion = reducedMotion)
                EgkTitlePill(title = EngklekStrings.TITLE, compact = narrowW)
                Spacer(Modifier.weight(1f))
                EgkPillButton(
                    text = EngklekStrings.COLLECTION_TITLE,
                    onClick = onOpenCollection,
                    primary = false,
                    reducedMotion = reducedMotion,
                    minHeight = 48.dp,
                    compact = narrowW,
                    modifier = Modifier.testTag("egk_open_collection_btn")
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (compactH) 700.dp else 540.dp)
                        .fillMaxWidth()
                        .egkClayPill(
                            fillColor = EngklekPalette.CreamSurface.copy(alpha = 0.96f),
                            lipColor = EngklekPalette.CardLip,
                            cornerRadius = 26.dp,
                            lipHeight = 5.dp
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (compactH) 12.dp else 16.dp,
                            bottom = if (compactH) 16.dp else 20.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (compactH) 8.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (compactH) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EgkSectionLabel(EngklekStrings.START_WHO)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EgkOptionChip(EngklekStrings.MODE_SOLO, mode == EngklekMode.SOLO, { onSelectMode(EngklekMode.SOLO) }, Modifier.weight(1f).testTag("egk_mode_solo"))
                                    EgkOptionChip(EngklekStrings.MODE_BERDUA, mode == EngklekMode.TWO_PLAYER, { onSelectMode(EngklekMode.TWO_PLAYER) }, Modifier.weight(1f).testTag("egk_mode_berdua"))
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EgkSectionLabel(EngklekStrings.START_LEVEL)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EgkOptionChip(EngklekStrings.LEVEL_SANTAI, level == EngklekLevel.SANTAI, { onSelectLevel(EngklekLevel.SANTAI) }, Modifier.weight(1f).testTag("egk_level_santai"))
                                    EgkOptionChip(EngklekStrings.LEVEL_TANTANGAN, level == EngklekLevel.TANTANGAN, { onSelectLevel(EngklekLevel.TANTANGAN) }, Modifier.weight(1f).testTag("egk_level_tantangan"))
                                }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            EgkSectionLabel(EngklekStrings.START_WHO)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                EgkOptionChip(EngklekStrings.MODE_SOLO, mode == EngklekMode.SOLO, { onSelectMode(EngklekMode.SOLO) }, Modifier.weight(1f).testTag("egk_mode_solo"))
                                EgkOptionChip(EngklekStrings.MODE_BERDUA, mode == EngklekMode.TWO_PLAYER, { onSelectMode(EngklekMode.TWO_PLAYER) }, Modifier.weight(1f).testTag("egk_mode_berdua"))
                            }
                        }
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            EgkSectionLabel(EngklekStrings.START_LEVEL)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                EgkOptionChip(EngklekStrings.LEVEL_SANTAI, level == EngklekLevel.SANTAI, { onSelectLevel(EngklekLevel.SANTAI) }, Modifier.weight(1f).testTag("egk_level_santai"))
                                EgkOptionChip(EngklekStrings.LEVEL_TANTANGAN, level == EngklekLevel.TANTANGAN, { onSelectLevel(EngklekLevel.TANTANGAN) }, Modifier.weight(1f).testTag("egk_level_tantangan"))
                            }
                        }
                    }

                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EgkSectionLabel(EngklekStrings.START_COURT)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (c in EngklekCourt.entries) {
                                EgkOptionChip(c.displayName, court == c, { onSelectCourt(c) }, Modifier.weight(1f).testTag("egk_court_${c.id}"))
                            }
                        }
                    }

                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EgkSectionLabel(EngklekStrings.START_GACO)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (g in EngklekGaco.entries) {
                                EgkOptionChip(
                                    label = g.displayName,
                                    isSelected = gaco == g,
                                    onClick = { onSelectGaco(g) },
                                    modifier = Modifier.weight(1f).testTag("egk_gaco_${g.id}"),
                                    iconRes = EngklekArtCache.gacoDrawableRes(g)
                                )
                            }
                        }
                    }

                    if (blockedReason != null) {
                        Text(
                            text = blockedReason,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = EgkBodyFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EngklekPalette.Ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().testTag("egk_blocked_reason")
                        )
                    }

                    EgkPillButton(
                        text = EngklekStrings.BTN_PLAY,
                        onClick = onStartPlay,
                        primary = true,
                        reducedMotion = reducedMotion,
                        minHeight = 64.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp)
                            .testTag("egk_play_btn")
                    )
                }
            }
        }
    }
}

@Composable
private fun EgkSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = EgkHeadingFont,
            fontWeight = FontWeight.Bold
        ),
        color = EngklekPalette.Ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun EgkOptionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null
) {
    val fill = if (isSelected) EngklekPalette.SelectedTint else EngklekPalette.CardCream
    val lip = if (isSelected) EngklekPalette.SelectedLip else EngklekPalette.CardLip
    val border = if (isSelected) EngklekPalette.Ink else EngklekPalette.CardLip

    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .egkClayPill(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 18.dp,
                lipHeight = 4.dp,
                borderColor = border,
                borderWidth = if (isSelected) 2.5.dp else 1.25.dp
            )
            .egkFocusRing(18.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics { selected = isSelected }
            .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        if (iconRes != null) {
            Image(
                painter = rememberPicture(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = EngklekPalette.Ink,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = EgkBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = EngklekPalette.Ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun EngklekFinishedScreen(
    finalState: EngklekGameState,
    reducedMotion: Boolean,
    onViewCollection: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val houseBox = finalState.awardedHouseBox ?: 1
    val headline = if (finalState.mode == EngklekMode.TWO_PLAYER) {
        val winNum = if (finalState.winner == EngklekPlayer.PLAYER_2) 2 else 1
        EngklekStrings.twoPlayerHouseWon(winNum)
    } else {
        EngklekStrings.houseWon(houseBox)
    }
    val flowers = finalState.p1.roundFlowers

    Box(modifier = modifier.fillMaxSize().testTag("egk_finished_screen")) {
        if (!reducedMotion) {
            EgkPooledPaperConfetti(Modifier.fillMaxSize())
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .egkClayPill(
                        fillColor = EngklekPalette.CreamSurface,
                        lipColor = EngklekPalette.CardLip,
                        cornerRadius = 28.dp,
                        lipHeight = 6.dp
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = rememberPicture(R.drawable.egk_house),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(110.dp)
                )

                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = EgkHeadingFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = EngklekPalette.Ink,
                    textAlign = TextAlign.Center
                )

                if (flowers > 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(flowers.coerceAtMost(8)) {
                            Image(
                                painter = rememberPicture(R.drawable.egk_flower),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 360.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EgkPillButton(
                                text = EngklekStrings.BTN_COLLECTION,
                                onClick = onViewCollection,
                                primary = true,
                                reducedMotion = reducedMotion,
                                minHeight = 64.dp,
                                modifier = Modifier.fillMaxWidth().testTag("egk_finish_collection_btn")
                            )
                            EgkPillButton(
                                text = EngklekStrings.BTN_DONE,
                                onClick = onDone,
                                primary = false,
                                reducedMotion = reducedMotion,
                                minHeight = 56.dp,
                                modifier = Modifier.fillMaxWidth().testTag("egk_finish_done_btn")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EgkPillButton(
                                text = EngklekStrings.BTN_COLLECTION,
                                onClick = onViewCollection,
                                primary = true,
                                reducedMotion = reducedMotion,
                                minHeight = 64.dp,
                                modifier = Modifier.weight(1f).testTag("egk_finish_collection_btn")
                            )
                            EgkPillButton(
                                text = EngklekStrings.BTN_DONE,
                                onClick = onDone,
                                primary = false,
                                reducedMotion = reducedMotion,
                                minHeight = 64.dp,
                                modifier = Modifier.weight(1f).testTag("egk_finish_done_btn")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EngklekRumahkuScreen(
    housesByCourt: Map<EngklekCourt, Set<Int>>,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("egk_collection_screen")
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EgkRoundBackButton(onClick = onBack, reducedMotion = reducedMotion)
            EgkTitlePill(title = EngklekStrings.COLLECTION_TITLE)
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (court in EngklekCourt.entries) {
                        RumahkuCourtCard(
                            court = court,
                            houses = housesByCourt[court].orEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (court in EngklekCourt.entries) {
                        RumahkuCourtCard(
                            court = court,
                            houses = housesByCourt[court].orEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RumahkuCourtCard(
    court: EngklekCourt,
    houses: Set<Int>,
    modifier: Modifier = Modifier
) {
    val isFull = houses.size >= EngklekCourt.TOTAL_BOXES
    Column(
        modifier = modifier
            .egkClayPill(
                fillColor = if (isFull) EngklekPalette.SelectedTint else EngklekPalette.CreamSurface,
                lipColor = if (isFull) EngklekPalette.SelectedLip else EngklekPalette.CardLip,
                cornerRadius = 22.dp,
                lipHeight = 4.dp,
                borderColor = if (isFull) EngklekPalette.ButtonYellowLip else EngklekPalette.CardLip,
                borderWidth = if (isFull) 3.dp else 1.25.dp
            )
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = court.displayName,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = EgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = EngklekPalette.Ink
        )

        // 2x4 grid showing all 8 boxes of the court
        for (row in 0 until 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (col in 0 until 4) {
                    val boxNum = row * 4 + col + 1
                    val won = boxNum in houses
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (won) EngklekPalette.SelectedTint else EngklekPalette.CardCream)
                            .border(
                                width = if (won) 2.dp else 1.dp,
                                color = if (won) EngklekPalette.Ink else EngklekPalette.CardLip,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (won) {
                            Image(
                                painter = rememberPicture(R.drawable.egk_house),
                                contentDescription = EngklekStrings.boxAccessibilityLabel(boxNum, false, false, true),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(38.dp)
                            )
                        } else {
                            Text(
                                text = boxNum.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = EgkBodyFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EngklekPalette.MutedInk
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (isFull) {
                Image(
                    painter = rememberPicture(R.drawable.egk_flower),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = EngklekStrings.housesCount(houses.size),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = EgkBodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = EngklekPalette.Ink
            )
            if (isFull) {
                Image(
                    painter = rememberPicture(R.drawable.egk_flower),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EgkPooledPaperConfetti(modifier: Modifier = Modifier) {
    val pool = remember {
        List(24) { i ->
            val h = (i * 2654435761L) and 0xFFFFL
            floatArrayOf(
                (i + 0.5f) / 24f,
                0.36f + ((h % 100) / 100f) * 0.28f,
                14f + ((h ushr 4) % 18),
                i * 0.75f,
                7f + (i % 4) * 2f,
                if (i % 2 == 0) 140f else -120f
            )
        }
    }
    val elapsedSec = remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }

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
        val t = elapsedSec.floatValue
        if (t >= 2.4f) return@Canvas
        val alpha = ((2.4f - t) / 0.5f).coerceIn(0f, 1f)
        for (i in pool.indices) {
            val p = pool[i]
            val y = -20f + t * p[1] * size.height * 1.15f
            if (y > size.height + 24f) continue
            val x = p[0] * size.width + sin(t * 3.5f + p[3]) * p[2] * density
            val w = p[4] * density
            val h = w * 0.62f
            rotate(degrees = t * p[5] + p[3] * 40f, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = EngklekPalette.ConfettiColors[i % EngklekPalette.ConfettiColors.size].copy(alpha = alpha),
                    topLeft = Offset(x - w * 0.5f, y - h * 0.5f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}
