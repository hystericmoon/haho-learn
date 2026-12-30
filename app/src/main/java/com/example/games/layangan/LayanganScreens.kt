package com.example.games.layangan

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.rememberPicture

@Composable
internal fun LayanganKitePreview(
    shape: LayanganShape,
    motif: LayanganMotif,
    sizeDp: Int = 44,
    modifier: Modifier = Modifier
) {
    val bmp: Bitmap = remember(shape, motif, sizeDp) {
        LayanganArtCache.bakePreview(shape, motif, sizePx = (sizeDp * 3).coerceIn(96, 220))
    }
    Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(sizeDp.dp)
    )
}

@Composable
internal fun LayanganStartOverlay(
    save: LayanganSave,
    selectedMode: LayanganMode,
    selectedShape: LayanganShape,
    selectedSky: LayanganSky,
    selectedLevel: LayanganLevel,
    canStartRound: Boolean,
    dailyLimitReached: Boolean,
    reducedMotion: Boolean,
    onSelectMode: (LayanganMode) -> Unit,
    onSelectShape: (LayanganShape) -> Unit,
    onSelectSky: (LayanganSky) -> Unit,
    onSelectLevel: (LayanganLevel) -> Unit,
    onPlay: () -> Unit,
    onOpenCollection: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp && maxHeight < 650.dp || maxWidth >= 760.dp
        val isShort = maxHeight < 460.dp
        val isNarrowPort = maxWidth < 460.dp
        val scroll = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isWide) 18.dp else 14.dp, vertical = if (isShort) 6.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isShort) 4.dp else 10.dp)
        ) {
            if (!isShort) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LayanganBackButton(onClick = onExit, reducedMotion = reducedMotion)
                    Spacer(Modifier.weight(1f))
                    LayanganClayButton(
                        text = LayanganStrings.BTN_VIEW_COLLECTION,
                        onClick = onOpenCollection,
                        fillColor = LayanganPalette.ButtonCream,
                        lipColor = LayanganPalette.ButtonCreamLip,
                        minHeight = 48.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        reducedMotion = reducedMotion
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LayanganCardSurface(
                    modifier = Modifier
                        .widthIn(max = if (isWide) 740.dp else 460.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scroll)
                            .padding(
                                horizontal = if (isWide) 16.dp else 14.dp,
                                vertical = if (isShort) 8.dp else 16.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isShort) {
                                LayanganBackButton(onClick = onExit, reducedMotion = reducedMotion)
                            }
                            LayanganKitePreview(
                                shape = selectedShape,
                                motif = save.selectedMotif,
                                sizeDp = if (isShort) 36 else if (isWide) 54 else 48
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                LayanganHeadingText(text = LayanganStrings.TITLE)
                                if (!isShort) {
                                    Text(
                                        text = save.selectedMotif.displayName,
                                        fontFamily = LygBodyFont,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LayanganPalette.MutedInk
                                    )
                                }
                            }
                            if (isShort) {
                                LayanganClayButton(
                                    text = LayanganStrings.BTN_VIEW_COLLECTION,
                                    onClick = onOpenCollection,
                                    fillColor = LayanganPalette.ButtonCream,
                                    lipColor = LayanganPalette.ButtonCreamLip,
                                    minHeight = 48.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    reducedMotion = reducedMotion
                                )
                                LayanganClayButton(
                                    text = LayanganStrings.BTN_PLAY,
                                    onClick = onPlay,
                                    enabled = canStartRound,
                                    minHeight = 48.dp,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                                    reducedMotion = reducedMotion
                                )
                            }
                        }

                        if (!canStartRound) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(LayanganPalette.SelectedTint)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (dailyLimitReached) {
                                        LayanganStrings.GATE_DAILY_LIMIT
                                    } else {
                                        LayanganStrings.GATE_NEED_TICKET
                                    },
                                    fontFamily = LygBodyFont,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LayanganPalette.Ink
                                )
                            }
                        }

                        // Who plays & Level side by side on wide screens
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                StartSection(
                                    label = LayanganStrings.START_WHO,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        LayanganChoiceChip(
                                            label = LayanganStrings.MODE_SOLO,
                                            selected = selectedMode == LayanganMode.SOLO,
                                            onClick = { onSelectMode(LayanganMode.SOLO) },
                                            reducedMotion = reducedMotion,
                                            modifier = Modifier.weight(1f)
                                        )
                                        LayanganChoiceChip(
                                            label = LayanganStrings.MODE_TWO_PLAYER,
                                            selected = selectedMode == LayanganMode.TWO_PLAYER,
                                            onClick = { onSelectMode(LayanganMode.TWO_PLAYER) },
                                            reducedMotion = reducedMotion,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                StartSection(
                                    label = LayanganStrings.START_LEVEL,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        LayanganChoiceChip(
                                            label = LayanganStrings.LEVEL_SANTAI,
                                            selected = selectedLevel == LayanganLevel.SANTAI,
                                            onClick = { onSelectLevel(LayanganLevel.SANTAI) },
                                            reducedMotion = reducedMotion,
                                            modifier = Modifier.weight(1f)
                                        )
                                        LayanganChoiceChip(
                                            label = LayanganStrings.LEVEL_TANTANGAN,
                                            selected = selectedLevel == LayanganLevel.TANTANGAN,
                                            onClick = { onSelectLevel(LayanganLevel.TANTANGAN) },
                                            reducedMotion = reducedMotion,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        } else {
                            StartSection(label = LayanganStrings.START_WHO) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LayanganChoiceChip(
                                        label = LayanganStrings.MODE_SOLO,
                                        selected = selectedMode == LayanganMode.SOLO,
                                        onClick = { onSelectMode(LayanganMode.SOLO) },
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LayanganChoiceChip(
                                        label = LayanganStrings.MODE_TWO_PLAYER,
                                        selected = selectedMode == LayanganMode.TWO_PLAYER,
                                        onClick = { onSelectMode(LayanganMode.TWO_PLAYER) },
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            StartSection(label = LayanganStrings.START_LEVEL) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LayanganChoiceChip(
                                        label = LayanganStrings.LEVEL_SANTAI,
                                        selected = selectedLevel == LayanganLevel.SANTAI,
                                        onClick = { onSelectLevel(LayanganLevel.SANTAI) },
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LayanganChoiceChip(
                                        label = LayanganStrings.LEVEL_TANTANGAN,
                                        selected = selectedLevel == LayanganLevel.TANTANGAN,
                                        onClick = { onSelectLevel(LayanganLevel.TANTANGAN) },
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Shape selector
                        StartSection(label = LayanganStrings.START_SHAPE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LayanganShape.entries.forEach { shape ->
                                    LayanganChoiceChip(
                                        label = shape.displayName,
                                        selected = selectedShape == shape,
                                        onClick = { onSelectShape(shape) },
                                        reducedMotion = reducedMotion,
                                        verticalLayout = isNarrowPort,
                                        leading = {
                                            LayanganKitePreview(
                                                shape = shape,
                                                motif = save.selectedMotif,
                                                sizeDp = if (isShort) 24 else 28
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Sky selector
                        StartSection(label = LayanganStrings.START_SKY) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LayanganSky.entries.forEach { sky ->
                                    val swatchRes = when (sky) {
                                        LayanganSky.PADANG -> R.drawable.lyg_bg_land
                                        LayanganSky.PANTAI -> R.drawable.lyg_bg_pantai_land
                                        LayanganSky.SENJA -> R.drawable.lyg_bg_senja_land
                                    }
                                    LayanganChoiceChip(
                                        label = sky.displayName,
                                        selected = selectedSky == sky,
                                        onClick = { onSelectSky(sky) },
                                        reducedMotion = reducedMotion,
                                        verticalLayout = isNarrowPort,
                                        leading = {
                                            Image(
                                                painter = rememberPicture(swatchRes),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(if (isShort) 18.dp else 22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (!isShort) {
                            LayanganClayButton(
                                text = LayanganStrings.BTN_PLAY,
                                onClick = onPlay,
                                enabled = canStartRound,
                                minHeight = 56.dp,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartSection(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontFamily = LygBodyFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            color = LayanganPalette.MutedInk
        )
        content()
    }
}

@Composable
internal fun LayanganFinishedOverlay(
    state: LayanganState,
    newlyUnlockedMotif: LayanganMotif?,
    reducedMotion: Boolean,
    onOpenCollection: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when {
        state.mode == LayanganMode.SOLO -> LayanganStrings.FINISHED_SOLO
        state.isDraw -> LayanganStrings.FINISHED_DRAW
        state.winner != null -> LayanganStrings.twoPlayerWin(state.winner)
        else -> LayanganStrings.FINISHED_SOLO
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LayanganCardSurface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = rememberPicture(R.drawable.lyg_pinwheel),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(64.dp)
                )
                LayanganHeadingText(
                    text = message,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.mode == LayanganMode.SOLO) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LayanganPill(text = LayanganStrings.hoops(state.hoopsCollected, state.totalHoopsTarget))
                        LayanganPill(text = LayanganStrings.altitude(state.peakAltitudeMeters))
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerResultBox(
                            title = "Pemain 1",
                            hoops = state.p1.hoopsCollected,
                            peakAlt = state.p1.peakAltitudeMeters,
                            modifier = Modifier.weight(1f)
                        )
                        PlayerResultBox(
                            title = "Pemain 2",
                            hoops = state.p2.hoopsCollected,
                            peakAlt = state.p2.peakAltitudeMeters,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (newlyUnlockedMotif != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LayanganPalette.SelectedTint)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LayanganKitePreview(
                            shape = state.shape,
                            motif = newlyUnlockedMotif,
                            sizeDp = 42
                        )
                        Text(
                            text = LayanganStrings.newMotif(newlyUnlockedMotif.displayName),
                            fontFamily = LygBodyFont,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LayanganPalette.Ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Stack cleanly on narrow portrait screens so labels never squeeze
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 340.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LayanganClayButton(
                                text = LayanganStrings.BTN_VIEW_COLLECTION,
                                onClick = onOpenCollection,
                                fillColor = LayanganPalette.ButtonCream,
                                lipColor = LayanganPalette.ButtonCreamLip,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.fillMaxWidth()
                            )
                            LayanganClayButton(
                                text = LayanganStrings.BTN_DONE,
                                onClick = onDone,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LayanganClayButton(
                                text = LayanganStrings.BTN_VIEW_COLLECTION,
                                onClick = onOpenCollection,
                                fillColor = LayanganPalette.ButtonCream,
                                lipColor = LayanganPalette.ButtonCreamLip,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                            LayanganClayButton(
                                text = LayanganStrings.BTN_DONE,
                                onClick = onDone,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerResultBox(
    title: String,
    hoops: Int,
    peakAlt: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(LayanganPalette.CreamSurface)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontFamily = LygBodyFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            color = LayanganPalette.MutedInk
        )
        Text(
            text = "Pita $hoops",
            fontFamily = LygHeadingFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = LayanganPalette.Ink
        )
        Text(
            text = LayanganStrings.altitude(peakAlt),
            fontFamily = LygBodyFont,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodySmall,
            color = LayanganPalette.MutedInk
        )
    }
}

@Composable
internal fun LayanganCollectionOverlay(
    save: LayanganSave,
    shape: LayanganShape,
    reducedMotion: Boolean,
    onSelectMotif: (LayanganMotif) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cols = if (maxWidth >= 600.dp) 3 else 2
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LayanganBackButton(onClick = onBack, reducedMotion = reducedMotion)
                LayanganPill(text = LayanganStrings.COLLECTION_TITLE)
                Spacer(Modifier.weight(1f))
                LayanganPill(text = LayanganStrings.altitude(save.bestAltitudeMeters))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LayanganMotif.entries.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { motif ->
                            val unlocked = motif in save.unlockedMotifs
                            val inUse = save.selectedMotif == motif
                            MotifCard(
                                motif = motif,
                                shape = shape,
                                unlocked = unlocked,
                                inUse = inUse,
                                reducedMotion = reducedMotion,
                                onSelect = { if (unlocked) onSelectMotif(motif) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MotifCard(
    motif: LayanganMotif,
    shape: LayanganShape,
    unlocked: Boolean,
    inUse: Boolean,
    reducedMotion: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val desc = if (unlocked) {
        if (inUse) "${motif.displayName}, dipakai" else "${motif.displayName}, ketuk untuk pakai"
    } else {
        "${motif.displayName}, belum terbuka"
    }
    LayanganCardSurface(
        modifier = modifier.semantics { contentDescription = desc }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (unlocked) Color(0xFFEAF3FA) else Color(0xFFE6DED4)),
                contentAlignment = Alignment.Center
            ) {
                if (unlocked) {
                    LayanganKitePreview(shape = shape, motif = motif, sizeDp = 58)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = LayanganPalette.MutedInk,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = motif.displayName,
                fontFamily = LygBodyFont,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                color = LayanganPalette.Ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            LayanganClayButton(
                text = when {
                    !unlocked -> LayanganStrings.COLLECTION_LOCKED
                    inUse -> LayanganStrings.COLLECTION_IN_USE
                    else -> LayanganStrings.COLLECTION_USE
                },
                onClick = onSelect,
                enabled = unlocked && !inUse,
                fillColor = if (inUse) LayanganPalette.SelectedTint else LayanganPalette.ButtonYellow,
                lipColor = if (inUse) LayanganPalette.SelectedLip else LayanganPalette.ButtonYellowLip,
                minHeight = 48.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                reducedMotion = reducedMotion,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            )
        }
    }
}
