package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.FiveColorStripe
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdventureChapter
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.avatarPastelColor
import com.example.ui.components.crayonTextureOverlay
import com.example.ui.theme.DisabledFill
import com.example.ui.theme.DisabledInk
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

/**
 * Interactive Story Adventure Timeline ("Petualangan Nusantara").
 * Kids follow Komo along a winding illustrated stepping-stone trail across Indonesian islands,
 * solving one fun quest at a time to unlock the next stop and earn chapter treasures!
 */
@Composable
fun AdventureMapView(
    childName: String,
    selectedKelas: Int,
    activeFase: String,
    chapters: List<AdventureChapter>,
    dueReviewCount: Int,
    onStartStop: (AdventureStop) -> Unit,
    onSpeakStory: (List<String>) -> Unit,
    onStartSpacedReview: () -> Unit,
    modifier: Modifier = Modifier,
    compactHero: Boolean = false,
    activeBuddy: PaperBuddy = PaperBuddy.ORIGAMI_BOAT,
    quickActionStrip: (@Composable () -> Unit)? = null
) {
    val allStops = remember(chapters) { chapters.flatMap { it.stops } }
    val activeStop = remember(allStops) {
        allStops.firstOrNull { it.status == AdventureStopStatus.CURRENT } ?: allStops.lastOrNull()
    }
    val completedTotal = remember(allStops) {
        allStops.count { it.status == AdventureStopStatus.COMPLETED }
    }
    val overallProgress = if (allStops.isNotEmpty()) completedTotal.toFloat() / allStops.size else 0f

    var lockedToast by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("adventure_map_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Active Story Quest Hero Banner
        if (activeStop != null) {
            item(key = "adventure_hero") {
                if (compactHero) {
                    ContinueMissionBar(
                        activeStop = activeStop,
                        onPlayActive = {
                            lockedToast = null
                            onStartStop(activeStop)
                        }
                    )
                } else ActiveQuestStoryCard(
                    childName = childName,
                    selectedKelas = selectedKelas,
                    activeStop = activeStop,
                    completedTotal = completedTotal,
                    totalStops = allStops.size,
                    overallProgress = overallProgress,
                    activeBuddy = activeBuddy,
                    onPlayActive = {
                        lockedToast = null
                        onStartStop(activeStop)
                    },
                    onSpeakStory = { onSpeakStory(activeStop.storyParts) }
                )
            }
        }

        // 2. Daily Mission, Mistake Pocket & Flashcards strip
        if (quickActionStrip != null) {
            item(key = "adventure_daily_studio") {
                quickActionStrip()
            }
        }

        // 3. Spaced Repetition Review banner (only shown when due skills exist)
        if (dueReviewCount > 0) {
            item(key = "adventure_spaced_review") {
                UlangPintarBanner(
                    dueCount = dueReviewCount,
                    onStartSpacedReview = onStartSpacedReview
                )
            }
        }

        // Friendly guidance toast when kid taps a locked future node
        if (lockedToast != null) {
            item(key = "locked_notice") {
                HahoTile(
                    fillColor = PastelButter,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lockedToast.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPurple
                    )
                }
            }
        }

        // 3. Winding Chapter Trail
        chapters.forEach { chapter ->
            item(key = "chapter_header_${chapter.index}") {
                ChapterBannerCard(chapter = chapter)
            }

            items(
                items = chapter.stops,
                key = { "stop_${it.stepNumber}_${it.topic.id}" }
            ) { stop ->
                val positionInChapter = stop.stepNumber - chapter.stops.first().stepNumber
                val isLastInChapter = stop == chapter.stops.last()
                val laneBias = laneForIndex(positionInChapter)
                val nextLaneBias = laneForIndex(positionInChapter + 1)

                AdventurePathNodeRow(
                    stop = stop,
                    laneBias = laneBias,
                    nextLaneBias = nextLaneBias,
                    showConnectorBelow = !isLastInChapter,
                    onClick = {
                        if (stop.status == AdventureStopStatus.LOCKED) {
                            val currentNum = activeStop?.stepNumber ?: 1
                            lockedToast = "Selesaikan Misi #$currentNum dulu untuk membuka ${stop.landmarkName}. Kamu juga bisa memilih langsung di Semua Materi."
                        } else {
                            lockedToast = null
                            onStartStop(stop)
                        }
                    }
                )
            }

            // Chapter Treasure Chest Checkpoint
            item(key = "chapter_treasure_${chapter.index}") {
                ChapterTreasureCheckpoint(chapter = chapter)
            }
        }
    }
}

private fun laneForIndex(idx: Int): Float = when (idx % 4) {
    0 -> 0.16f
    1 -> 0.50f
    2 -> 0.84f
    else -> 0.50f
}

/** Single-row replacement for the hero card on short screens: title plus a 64dp play button. */
@Composable
private fun ContinueMissionBar(
    activeStop: AdventureStop,
    onPlayActive: () -> Unit
) {
    HahoTile(
        fillColor = PastelButter,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adventure_continue_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lanjut misi #${activeStop.stepNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPurpleMuted,
                    maxLines = 1
                )
                Text(
                    text = activeStop.topic.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPurple,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HahoIconButton(
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Lanjut misi ${activeStop.stepNumber}: ${activeStop.topic.title}",
                onClick = onPlayActive,
                fillColor = SunYellow,
                size = 64.dp,
                modifier = Modifier.testTag("adventure_play_active_button")
            )
        }
    }
}

@Composable
private fun ActiveQuestStoryCard(
    childName: String,
    selectedKelas: Int,
    activeStop: AdventureStop,
    completedTotal: Int,
    totalStops: Int,
    overallProgress: Float,
    activeBuddy: PaperBuddy,
    onPlayActive: () -> Unit,
    onSpeakStory: () -> Unit
) {
    val allDone = activeStop.status == AdventureStopStatus.COMPLETED && completedTotal >= totalStops
    val headlineText = if (allDone) {
        "Semua misi Kelas $selectedKelas tuntas, $childName!"
    } else {
        activeStop.topic.title
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
            .background(SunnyYellow)
            .crayonTextureOverlay(alpha = 0.22f)
            .border(HahoTokens.OutlineStandard, InkNavy, RoundedCornerShape(HahoTokens.RadiusLarge))
            .testTag("adventure_active_quest_card")
    ) {
        val isWide = maxWidth >= 460.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = headlineText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Dengarkan cerita misi",
                            onClick = onSpeakStory,
                            fillColor = SurfaceWhite,
                            iconTint = InkNavy,
                            size = HahoTokens.TouchTargetMin,
                            modifier = Modifier.testTag("adventure_speak_story_button")
                        )
                    }

                    Text(
                        text = activeStop.storyPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavy.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    HahoProgressBar(
                        progress = overallProgress,
                        fillColor = PeriwinkleBlue,
                        trackColor = SurfaceWhite,
                        height = 12.dp,
                        label = "$completedTotal/$totalStops"
                    )

                    HahoButton(
                        text = if (allDone) "Ulangi Misi" else "Mulai Belajar",
                        onClick = onPlayActive,
                        fillColor = InkBlack,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.testTag("adventure_play_active_button")
                    )
                }

                if (activeBuddy == PaperBuddy.ORIGAMI_BOAT) {
                    Image(
                        painter = painterResource(id = R.drawable.ill_home_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 160.dp, height = 128.dp)
                            .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 160.dp, height = 128.dp)
                            .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                            .background(SurfaceWhite.copy(alpha = 0.55f))
                            .border(HahoTokens.OutlineThin, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium)),
                        contentAlignment = Alignment.Center
                    ) {
                        PaperCraftBuddy(
                            buddy = activeBuddy,
                            pose = KomoPose.WAVING,
                            size = 104.dp,
                            animate = true
                        )
                    }
                }
            }
        } else {
            // Compact phone layout: full-width title + tidy side-by-side story & thumbnail + full-width button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = headlineText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkNavy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Dengarkan cerita misi",
                        onClick = onSpeakStory,
                        fillColor = SurfaceWhite,
                        iconTint = InkNavy,
                        size = HahoTokens.TouchTargetMin,
                        modifier = Modifier.testTag("adventure_speak_story_button")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = activeStop.storyPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavy.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ill_home_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 88.dp, height = 72.dp)
                            .clip(RoundedCornerShape(HahoTokens.RadiusSmall))
                    )
                }

                HahoProgressBar(
                    progress = overallProgress,
                    fillColor = PeriwinkleBlue,
                    trackColor = SurfaceWhite,
                    height = 10.dp,
                    label = "$completedTotal/$totalStops"
                )

                HahoButton(
                    text = if (allDone) "Ulangi Misi" else "Mulai Belajar",
                    onClick = onPlayActive,
                    fillColor = InkBlack,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adventure_play_active_button")
                )
            }
        }
    }
}

@Composable
private fun ChapterBannerCard(chapter: AdventureChapter) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
            .border(HahoTokens.OutlineThin, BorderWarm, RoundedCornerShape(HahoTokens.RadiusLarge))
            .testTag("adventure_chapter_${chapter.index}")
    ) {
        // Exploring Prespa sunlit archipelago vista banner behind the chapter pill
        Image(
            painter = painterResource(id = R.drawable.ill_map_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                .background(SurfaceWhite.copy(alpha = 0.94f))
                .border(HahoTokens.OutlineThin, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium))
        ) {
            FiveColorStripe(height = 3.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chapter.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkNavy.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HahoStickerBadge(
                    text = "${chapter.completedCount}/${chapter.stops.size}",
                    fillColor = if (chapter.isChapterComplete) ChartreuseLime else SunnyYellow,
                    textColor = InkNavy
                )
            }
        }
    }
}

@Composable
private fun AdventurePathNodeRow(
    stop: AdventureStop,
    laneBias: Float,
    nextLaneBias: Float,
    showConnectorBelow: Boolean,
    onClick: () -> Unit
) {
    val isCurrent = stop.status == AdventureStopStatus.CURRENT
    val isCompleted = stop.status == AdventureStopStatus.COMPLETED
    val isLocked = stop.status == AdventureStopStatus.LOCKED

    // Only the current stop pulses: one looping animation per screen, however long the map is.
    val pulseScale = if (isCurrent) {
        val infinite = rememberInfiniteTransition(label = "quest_pulse")
        val scale by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
        scale
    } else 1f

    val nodeFill = when (stop.status) {
        AdventureStopStatus.COMPLETED -> MarigoldAmber
        AdventureStopStatus.CURRENT -> PeriwinkleBlue
        AdventureStopStatus.LOCKED -> SurfaceWhite
    }

    val cardFill = when (stop.status) {
        AdventureStopStatus.COMPLETED -> SurfaceWhite
        AdventureStopStatus.CURRENT -> CanvasCream
        AdventureStopStatus.LOCKED -> SurfaceWhite.copy(alpha = 0.85f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
                .clickable(onClick = onClick)
                .then(
                    if (isLocked) Modifier.semantics { stateDescription = "Terkunci" } else Modifier
                )
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("adventure_stop_${stop.stepNumber}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left or right staggering visually mimics a stepping-stone island trail
            val indentDp = when {
                laneBias < 0.3f -> 0.dp
                laneBias > 0.7f -> 26.dp
                else -> 13.dp
            }
            if (indentDp > 0.dp) {
                Spacer(modifier = Modifier.width(indentDp))
            }

            // Stepping-stone Quest Medallion
            Box(
                modifier = Modifier
                    .size(if (isCurrent) 64.dp else 56.dp)
                    .scale(if (isCurrent) pulseScale else 1f)
                    .background(nodeFill, CircleShape)
                    .border(
                        width = if (isCurrent) 3.dp else 2.5.dp,
                        color = if (isLocked) InkPurpleMuted else InkPurple,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (stop.status) {
                    AdventureStopStatus.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selesai",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    AdventureStopStatus.CURRENT -> {
                        Text(
                            text = "${stop.stepNumber}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SurfaceWhite
                        )
                    }
                    AdventureStopStatus.LOCKED -> {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Terkunci",
                            tint = InkPurpleMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Quest Detail Card beside the medallion
            HahoTile(
                fillColor = cardFill,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = if (isCurrent) HahoTokens.ShadowMedium else 2.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 74.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HahoStickerBadge(
                            text = "${stop.landmarkName} · ${stop.subject.label}",
                            fillColor = if (isLocked) DisabledFill else subjectAccentColor(stop.subject),
                            textColor = if (isLocked) DisabledInk else subjectOnAccentColor(stop.subject),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCompleted) {
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = if (s <= stop.starsEarned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = null,
                                        tint = if (s <= stop.starsEarned) KomoOrange else InkPurpleMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else if (isCurrent) {
                            HahoStickerBadge(
                                text = "AKTIF",
                                fillColor = SunYellow,
                                icon = Icons.Rounded.AutoAwesome
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = InkPurpleMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stop.topic.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isLocked) InkPurpleMuted else InkPurple,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    if (isCurrent) {
                        Text(
                            text = "Ketuk untuk memulai misi bersama Komo!",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPurpleMuted
                        )
                    } else if (isCompleted) {
                        Text(
                            text = "Tuntas! Ketuk untuk berlatih lagi dengan soal baru.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    } else {
                        Text(
                            text = "Terkunci • Misi #${stop.stepNumber} terbuka setelah misi sebelumnya selesai",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                }
            }
        }

        // Winding dashed trail connector to next node
        if (showConnectorBelow) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                val startX = (36.dp.toPx() + when {
                    laneBias < 0.3f -> 0.dp.toPx()
                    laneBias > 0.7f -> 26.dp.toPx()
                    else -> 13.dp.toPx()
                }).coerceIn(24f, size.width - 24f)

                val endX = (36.dp.toPx() + when {
                    nextLaneBias < 0.3f -> 0.dp.toPx()
                    nextLaneBias > 0.7f -> 26.dp.toPx()
                    else -> 13.dp.toPx()
                }).coerceIn(24f, size.width - 24f)

                val path = Path().apply {
                    moveTo(startX, 0f)
                    cubicTo(
                        startX, size.height * 0.5f,
                        endX, size.height * 0.5f,
                        endX, size.height
                    )
                }
                drawPath(
                    path = path,
                    color = if (isCompleted) KomoGreen else InkPurpleMuted.copy(alpha = 0.55f),
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                )
            }
        }
    }
}

@Composable
private fun ChapterTreasureCheckpoint(chapter: AdventureChapter) {
    val unlocked = chapter.isChapterComplete
    HahoTile(
        fillColor = if (unlocked) SunYellow else PaperWarm,
        cornerRadius = HahoTokens.RadiusMedium,
        shadowSize = if (unlocked) HahoTokens.ShadowSmall else 1.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adventure_treasure_${chapter.index}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(if (unlocked) SurfaceWhite else DisabledFill, CircleShape)
                    .border(2.dp, if (unlocked) InkPurple else DisabledInk, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (unlocked) KomoOrange else DisabledInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (unlocked) "Alhamdulillah! ${chapter.treasureName} berhasil diraih!" else "Lencana Bab ${chapter.index + 1}: ${chapter.treasureName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (unlocked) InkPurple else InkPurpleMuted
                )
                Text(
                    text = if (unlocked) "Masyaallah, semua misi di bab ini sudah kamu tuntaskan!" else "Tuntaskan ${chapter.stops.size - chapter.completedCount} misi lagi untuk meraih lencana ini.",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPurpleMuted
                )
            }
        }
    }
}
