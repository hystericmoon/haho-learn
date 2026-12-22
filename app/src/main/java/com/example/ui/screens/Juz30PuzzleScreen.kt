package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ClaySoundEffects
import com.example.audio.Juz30RecitationPlayer
import com.example.data.Juz30Catalog
import com.example.data.Juz30PuzzleEngine
import com.example.data.Juz30SortOrder
import com.example.data.Juz30Stage
import com.example.data.model.Juz30Surah
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.HahoIconButton
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClayPeachTint
import com.example.ui.theme.ClayPeachTintLip
import com.example.ui.theme.ClaySakuraTint
import com.example.ui.theme.ClaySakuraTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ClayTealTint
import com.example.ui.theme.ClayTealTintLip
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.SurfaceWhite

private data class SteppingStonePalette(
    val fill: Color,
    val lip: Color,
    val badgeBg: Color
)

private val ISLAND_PALETTES = listOf(
    SteppingStonePalette(ClayMintTint, ClayMintTintLip, ClayMintGreen),
    SteppingStonePalette(ClaySkyTint, ClaySkyTintLip, Color(0xFF9CD1FC)),
    SteppingStonePalette(ClaySunnyTint, ClaySunnyTintLip, ClaySunnyYellow),
    SteppingStonePalette(ClayLavenderTint, ClayLavenderTintLip, Color(0xFFD2C2FA)),
    SteppingStonePalette(ClayPeachTint, ClayPeachTintLip, Color(0xFFFFC8AE)),
    SteppingStonePalette(ClayTealTint, ClayTealTintLip, Color(0xFF9ADAD4)),
    SteppingStonePalette(ClaySakuraTint, ClaySakuraTintLip, Color(0xFFF8BDD0))
)

/**
 * Cute 3D Clay + Glass "Peta Pulau Juz 30" map, stage picker sheet, and gameplay host.
 * Embedded cleanly inside Belajar Mengaji alongside Qaidah Madaniyyah / Nooraniyyah.
 */
@Composable
fun Juz30PuzzleHost(
    stageStars: Map<String, Int>,
    isWide: Boolean,
    phoneLandscape: Boolean,
    onPlayingStateChanged: (Boolean) -> Unit,
    onStageCompleted: (stageId: String, stars: Int) -> Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allSurahs = remember(context) { Juz30Catalog.loadSurahs(context) }
    val recitationPlayer = remember(context) { Juz30RecitationPlayer(context) }

    DisposableEffect(recitationPlayer) {
        onDispose {
            recitationPlayer.release()
        }
    }

    var sortOrderName by rememberSaveable { mutableStateOf(Juz30SortOrder.SHORTEST_FIRST.name) }
    val sortOrder = remember(sortOrderName) {
        Juz30SortOrder.entries.firstOrNull { it.name == sortOrderName } ?: Juz30SortOrder.SHORTEST_FIRST
    }
    val sortedSurahs = remember(allSurahs, sortOrder) {
        Juz30PuzzleEngine.sortSurahs(allSurahs, sortOrder)
    }
    val totalStars = remember(allSurahs, stageStars) {
        Juz30PuzzleEngine.totalSurahStars(allSurahs, stageStars)
    }

    var pickerSurahNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var activeSurahNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var activeStageIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var replayCounter by rememberSaveable { mutableStateOf(0) }

    val activeSurah = remember(allSurahs, activeSurahNumber) {
        allSurahs.firstOrNull { it.number == activeSurahNumber }
    }
    val activeStages = remember(activeSurah) {
        activeSurah?.let { Juz30PuzzleEngine.buildStages(it) }.orEmpty()
    }
    val activeStage = remember(activeStages, activeStageIndex) {
        activeStages.firstOrNull { it.stageIndex == activeStageIndex }
    }
    val pickerSurah = remember(allSurahs, pickerSurahNumber) {
        allSurahs.firstOrNull { it.number == pickerSurahNumber }
    }

    fun startStage(surah: Juz30Surah, stage: Juz30Stage) {
        recitationPlayer.stop()
        pickerSurahNumber = null
        activeSurahNumber = surah.number
        activeStageIndex = stage.stageIndex
        replayCounter += 1
        onPlayingStateChanged(true)
    }

    fun returnToMap() {
        recitationPlayer.stop()
        activeSurahNumber = null
        activeStageIndex = null
        onPlayingStateChanged(false)
    }

    BackHandler(enabled = activeStage != null || pickerSurah != null) {
        when {
            activeStage != null -> returnToMap()
            pickerSurah != null -> pickerSurahNumber = null
        }
    }

    if (activeSurah != null && activeStage != null) {
        val nextStage = activeStages.firstOrNull { it.stageIndex == activeStage.stageIndex + 1 }
        Juz30GameplayScreen(
            surah = activeSurah,
            stage = activeStage,
            allSurahs = allSurahs,
            playSeed = activeSurah.number * 10000L + activeStage.stageIndex * 100L + replayCounter,
            recitationPlayer = recitationPlayer,
            isWide = isWide,
            phoneLandscape = phoneLandscape,
            hasNextStage = nextStage != null,
            onStageCompleted = onStageCompleted,
            onNextStage = {
                if (nextStage != null) startStage(activeSurah, nextStage) else returnToMap()
            },
            onReplay = {
                recitationPlayer.stop()
                replayCounter += 1
            },
            onBackToMap = ::returnToMap,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("juz30_map_root")
    ) {
        val columns = when {
            isWide && !phoneLandscape -> 3
            phoneLandscape -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .testTag("juz30_surah_grid"),
            contentPadding = PaddingValues(
                top = if (phoneLandscape) 2.dp else 4.dp,
                bottom = 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 10.dp)
        ) {
            // Sunny header banner + trophy progress bar
            item(span = { GridItemSpan(columns) }, key = "juz30_header") {
                Juz30IslandHeaderBanner(
                    totalStars = totalStars,
                    maxStars = Juz30PuzzleEngine.MAX_TOTAL_STARS,
                    completedSurahs = allSurahs.count {
                        Juz30PuzzleEngine.surahStars(it, stageStars) > 0
                    },
                    totalSurahs = allSurahs.size,
                    compact = phoneLandscape,
                    isWide = isWide
                )
            }

            // Sort pills row
            item(span = { GridItemSpan(columns) }, key = "juz30_sort_bar") {
                Juz30SortBar(
                    selected = sortOrder,
                    compact = phoneLandscape || !isWide,
                    onSelect = { next ->
                        if (next != sortOrder) {
                            ClaySoundEffects.tab()
                            sortOrderName = next.name
                        }
                    }
                )
            }

            // Stepping-stone Surah cards
            itemsIndexed(
                items = sortedSurahs,
                key = { _, s -> "surah_${s.number}" }
            ) { idx, surah ->
                val stages = remember(surah) { Juz30PuzzleEngine.buildStages(surah) }
                val stars = Juz30PuzzleEngine.surahStars(surah, stageStars)
                val doneStages = Juz30PuzzleEngine.completedStagesCount(surah, stageStars)
                val palette = ISLAND_PALETTES[idx % ISLAND_PALETTES.size]
                Juz30SurahSteppingCard(
                    surah = surah,
                    stageCount = stages.size,
                    completedStages = doneStages,
                    stars = stars,
                    palette = palette,
                    compact = phoneLandscape,
                    onClick = {
                        ClaySoundEffects.tap()
                        if (stages.size <= 1) {
                            stages.firstOrNull()?.let { startStage(surah, it) }
                        } else {
                            pickerSurahNumber = surah.number
                        }
                    }
                )
            }
        }

        // Cute rounded Stage Picker sheet overlay for longer Surahs (> 7 ayahs)
        AnimatedVisibility(
            visible = pickerSurah != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.fillMaxSize()
        ) {
            val surah = pickerSurah
            if (surah != null) {
                val stages = remember(surah) { Juz30PuzzleEngine.buildStages(surah) }
                Juz30StagePickerSheet(
                    surah = surah,
                    stages = stages,
                    stageStars = stageStars,
                    isWide = isWide,
                    compact = phoneLandscape,
                    onSelectStage = { stage -> startStage(surah, stage) },
                    onDismiss = { pickerSurahNumber = null }
                )
            }
        }
    }
}

@Composable
private fun Juz30IslandHeaderBanner(
    totalStars: Int,
    maxStars: Int,
    completedSurahs: Int,
    totalSurahs: Int,
    compact: Boolean,
    isWide: Boolean
) {
    val progress = if (maxStars > 0) (totalStars.toFloat() / maxStars.toFloat()).coerceIn(0f, 1f) else 0f

    ClayGlassCard(
        fillColor = ClaySunnyTint,
        lipColor = ClaySunnyTintLip,
        cornerRadius = if (compact) 20.dp else 26.dp,
        lipHeight = if (compact) 4.dp else 6.dp,
        contentPadding = PaddingValues(
            horizontal = if (compact) 14.dp else 16.dp,
            vertical = if (compact) 8.dp else 14.dp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz30_island_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.clay_juz30_puzzle),
                contentDescription = "Ikon Puzzle Juz 30",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 46.dp else if (isWide) 68.dp else 58.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                if (isWide || compact) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Peta Pulau Juz 30",
                            style = if (compact) {
                                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            } else {
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            },
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Juz30StarCounterPill(totalStars = totalStars, maxStars = maxStars)
                    }
                } else {
                    Text(
                        text = "Peta Pulau Juz 30",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1
                    )
                    Juz30StarCounterPill(totalStars = totalStars, maxStars = maxStars)
                }

                if (!compact) {
                    Text(
                        text = "Susun ayat-ayat indah dari 37 Surah Juz 30 ($completedSurahs/$totalSurahs surah dimulai).",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Glossy candy-pill progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 10.dp else 14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SurfaceWhite.copy(alpha = 0.85f))
                ) {
                    val visualFraction = progress.coerceAtLeast(if (totalStars > 0) 0.06f else 0f)
                    if (visualFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(visualFraction)
                                .clip(RoundedCornerShape(999.dp))
                                .background(ClayMintGreen)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SurfaceWhite.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Juz30StarCounterPill(
    totalStars: Int,
    maxStars: Int
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(ClayGlassWhite)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("juz30_star_counter"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = MarigoldAmber,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$totalStars / $maxStars Bintang",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa,
            maxLines = 1
        )
    }
}

@Composable
private fun Juz30SortBar(
    selected: Juz30SortOrder,
    compact: Boolean,
    onSelect: (Juz30SortOrder) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz30_sort_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = null,
            tint = InkMuted,
            modifier = Modifier.size(18.dp)
        )
        if (!compact) {
            Text(
                text = "Urutkan:",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = InkMuted,
                maxLines = 1
            )
        }

        for (order in Juz30SortOrder.entries) {
            val isActive = order == selected
            ClayGlassCard(
                fillColor = if (isActive) ClayCocoa else ClayGlassWhite,
                lipColor = if (isActive) ClayCocoaLip else ClayCardLip,
                cornerRadius = 999.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(
                    horizontal = if (compact) 10.dp else 14.dp,
                    vertical = if (compact) 6.dp else 8.dp
                ),
                onClick = { onSelect(order) },
                modifier = Modifier
                    .then(if (compact) Modifier.weight(1f) else Modifier)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .testTag("juz30_sort_${order.name.lowercase()}")
            ) {
                Text(
                    text = order.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isActive) SurfaceWhite else ClayCocoa,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun Juz30SurahSteppingCard(
    surah: Juz30Surah,
    stageCount: Int,
    completedStages: Int,
    stars: Int,
    palette: SteppingStonePalette,
    compact: Boolean,
    onClick: () -> Unit
) {
    ClayGlassCard(
        fillColor = palette.fill,
        lipColor = palette.lip,
        cornerRadius = 22.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(
            horizontal = if (compact) 12.dp else 14.dp,
            vertical = if (compact) 10.dp else 12.dp
        ),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .testTag("juz30_surah_card_${surah.number}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cute circular Surah number stepping-stone badge
            Box(
                modifier = Modifier
                    .size(if (compact) 40.dp else 44.dp)
                    .clip(CircleShape)
                    .background(palette.badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = surah.number.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1
                )
            }

            // Middle: Latin name, Indonesian meaning, stage count chip
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = surah.transliteration,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = surah.indonesianName,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    val stageBadgeText = if (stageCount <= 1) {
                        "${surah.ayahCount} ayat"
                    } else {
                        "$completedStages/$stageCount tahap · ${surah.ayahCount} ayat"
                    }
                    Text(
                        text = stageBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(SurfaceWhite.copy(alpha = 0.78f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Right: Crisp Amiri Arabic name + 3 glossy stars
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = surah.arabicName,
                    style = amiriArabicStyle(
                        fontSize = if (compact) 20.sp else 22.sp,
                        lineHeight = if (compact) 30.sp else 34.sp,
                        color = ClayCocoa
                    ),
                    maxLines = 1
                )
                Juz30StarRow(
                    stars = stars,
                    starSize = if (compact) 16.dp else 18.dp
                )
            }
        }
    }
}

@Composable
private fun Juz30StagePickerSheet(
    surah: Juz30Surah,
    stages: List<Juz30Stage>,
    stageStars: Map<String, Int>,
    isWide: Boolean,
    compact: Boolean,
    onSelectStage: (Juz30Stage) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(ClayCocoa.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 28.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(if (compact) 14.dp else 18.dp),
            modifier = Modifier
                .padding(horizontal = if (isWide) 32.dp else 10.dp, vertical = 10.dp)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .testTag("juz30_stage_picker_sheet")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${surah.number}. ${surah.transliteration}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${surah.indonesianName} · ${surah.ayahCount} ayat",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = surah.arabicName,
                        style = amiriArabicStyle(fontSize = 24.sp, lineHeight = 36.sp),
                        maxLines = 1
                    )
                    HahoIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Tutup pilihan tahap",
                        onClick = onDismiss,
                        fillColor = ClayCreamCanvas,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("juz30_stage_picker_close")
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (compact) 210.dp else 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stages.forEachIndexed { idx, stage ->
                        val earned = stageStars[stage.id] ?: 0
                        val isDone = earned > 0
                        ClayGlassCard(
                            fillColor = if (isDone) ClayMintTint else ClayAmberTint,
                            lipColor = if (isDone) ClayMintTintLip else ClayAmberTintLip,
                            cornerRadius = 18.dp,
                            lipHeight = 4.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            onClick = { onSelectStage(stage) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("juz30_stage_item_${stage.stageIndex}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) ClayMintGreen else ClaySunnyYellow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tahap ${stage.stageIndex}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Ayat ${stage.startAyah}–${stage.endAyah}" +
                                            if (isDone) " · Ulangi" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Juz30StarRow(stars = earned, starSize = 18.dp)
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = ClayCocoa,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
