package com.example.ui.screens

import com.example.ui.components.isTooTightForText
import com.example.ui.components.FitText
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
import com.example.R
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.FiveColorStripe
import com.example.ui.components.rememberPicture
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayEmptyStar
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
 * Kids follow Haho along a winding illustrated stepping-stone trail across Indonesian islands,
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
        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 1. Compact Journey Progress Strip (no redundant hero card duplicating the active step!)
        if (activeStop != null) {
            item(key = "adventure_hero") {
                JourneyProgressStrip(
                    childName = childName,
                    selectedKelas = selectedKelas,
                    completedTotal = completedTotal,
                    totalStops = allStops.size,
                    overallProgress = overallProgress,
                    allDone = activeStop.status == AdventureStopStatus.COMPLETED && completedTotal >= allStops.size,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }

        // 2. Optional quick action strip
        if (quickActionStrip != null) {
            item(key = "adventure_daily_studio") {
                Box(modifier = Modifier.padding(bottom = 12.dp)) {
                    quickActionStrip()
                }
            }
        }

        // 3. Spaced Repetition Review banner (only shown when due skills exist)
        if (dueReviewCount > 0) {
            item(key = "adventure_spaced_review") {
                UlangPintarBanner(
                    dueCount = dueReviewCount,
                    onStartSpacedReview = onStartSpacedReview,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }

        // Friendly guidance toast when kid taps a locked future node
        if (lockedToast != null) {
            item(key = "locked_notice") {
                ClayGlassCard(
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    cornerRadius = 18.dp,
                    lipHeight = 3.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = lockedToast.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa
                    )
                }
            }
        }

        // 4. Clean connected vertical Chapter Trail (active step highlighted directly in place)
        chapters.forEach { chapter ->
            item(key = "chapter_header_${chapter.index}") {
                ChapterBannerCard(
                    chapter = chapter,
                    modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                )
            }

            itemsIndexed(
                items = chapter.stops,
                key = { _, it -> "stop_${it.stepNumber}_${it.topic.id}" }
            ) { idx, stop ->
                val isFirstInChapter = idx == 0
                val isLastInChapter = idx == chapter.stops.lastIndex
                val prevCompleted = idx > 0 && chapter.stops[idx - 1].status == AdventureStopStatus.COMPLETED

                AdventurePathNodeRow(
                    stop = stop,
                    showConnectorAbove = !isFirstInChapter,
                    prevCompleted = prevCompleted,
                    showConnectorBelow = !isLastInChapter,
                    onSpeakStory = { onSpeakStory(stop.storyParts) },
                    onClick = {
                        if (stop.status == AdventureStopStatus.LOCKED) {
                            val currentNum = activeStop?.stepNumber ?: 1
                            lockedToast = "Selesaikan Misi #$currentNum dulu untuk membuka ${stop.landmarkName}. Kamu juga bisa memilih langsung di tab Pelajaran."
                        } else {
                            lockedToast = null
                            onStartStop(stop)
                        }
                    }
                )
            }

            // Chapter Treasure Chest Checkpoint
            item(key = "chapter_treasure_${chapter.index}") {
                ChapterTreasureCheckpoint(
                    chapter = chapter,
                    modifier = Modifier.padding(top = 8.dp, bottom = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun JourneyProgressStrip(
    childName: String,
    selectedKelas: Int,
    completedTotal: Int,
    totalStops: Int,
    overallProgress: Float,
    allDone: Boolean,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 26.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("adventure_active_quest_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val title: @Composable (Modifier) -> Unit = { titleModifier ->
                FitText(
                    text = if (allDone) {
                        "Semua misi Kelas $selectedKelas tuntas, $childName!"
                    } else {
                        "Peta Misi Kelas $selectedKelas"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = titleModifier
                )
            }
            val count: @Composable () -> Unit = {
                ClayGlassPill(
                    text = "$completedTotal/$totalStops Selesai",
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    textColor = ClayCocoa
                )
            }
            // With large text the count goes under the title, which needs the width.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (isTooTightForText(maxWidth, 340.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        title(Modifier.fillMaxWidth())
                        count()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        title(Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        count()
                    }
                }
            }
            ClayGlassProgressBar(
                progress = overallProgress,
                fillColor = ClayMintGreen,
                height = 12.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ChapterBannerCard(
    chapter: AdventureChapter,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(24.dp))
            .border(1.5.dp, ClayGlassRim, RoundedCornerShape(24.dp))
            .testTag("adventure_chapter_${chapter.index}")
    ) {
        // Sunlit archipelago vista banner behind the chapter card
        Image(
            painter = rememberPicture(id = R.drawable.ill_map_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ClayGlassWhite)
                .border(1.dp, ClayGlassRim, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FitText(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ClayCocoa.copy(alpha = 0.78f)
                )
            }
            ClayGlassPill(
                text = "${chapter.completedCount}/${chapter.stops.size}",
                fillColor = if (chapter.isChapterComplete) ClayMintGreen else ClaySunnyYellow,
                lipColor = if (chapter.isChapterComplete) ClayMintLip else ClaySunnyLip,
                textColor = ClayCocoa
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdventurePathNodeRow(
    stop: AdventureStop,
    showConnectorAbove: Boolean,
    prevCompleted: Boolean,
    showConnectorBelow: Boolean,
    onSpeakStory: () -> Unit,
    onClick: () -> Unit
) {
    val isCurrent = stop.status == AdventureStopStatus.CURRENT
    val isCompleted = stop.status == AdventureStopStatus.COMPLETED
    val isLocked = stop.status == AdventureStopStatus.LOCKED

    // Only the current stop pulses: one looping animation per screen.
    val pulseScale = if (isCurrent) {
        val infinite = rememberInfiniteTransition(label = "quest_pulse")
        val scale by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(950),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
        scale
    } else 1f

    val nodeFill = when (stop.status) {
        AdventureStopStatus.COMPLETED -> ClayMintGreen
        AdventureStopStatus.CURRENT -> ClaySunnyYellow
        AdventureStopStatus.LOCKED -> ClayGlassWhite
    }

    val nodeBorder = when (stop.status) {
        AdventureStopStatus.COMPLETED -> ClayMintLip
        AdventureStopStatus.CURRENT -> ClaySunnyLip
        AdventureStopStatus.LOCKED -> ClayCardLip
    }

    val cardFill = when (stop.status) {
        AdventureStopStatus.COMPLETED -> ClayGlassWhite
        AdventureStopStatus.CURRENT -> ClaySunnyTint
        AdventureStopStatus.LOCKED -> ClayGlassWhite.copy(alpha = 0.85f)
    }

    val cardLip = when (stop.status) {
        AdventureStopStatus.COMPLETED -> ClayCardLip
        AdventureStopStatus.CURRENT -> ClaySunnyLip
        AdventureStopStatus.LOCKED -> ClayCardLip.copy(alpha = 0.75f)
    }

    val lineDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("adventure_stop_${stop.stepNumber}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left vertical stepping-stone rail: cleanly connects circle-to-circle with zero gaps
        Column(
            modifier = Modifier
                .width(60.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top connector segment down into the medallion
            Canvas(
                modifier = Modifier
                    .width(6.dp)
                    .height(14.dp)
            ) {
                if (showConnectorAbove) {
                    val cx = size.width / 2f
                    drawLine(
                        color = if (prevCompleted) ClayMintLip else ClayCardLip,
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = if (prevCompleted) null else lineDash
                    )
                }
            }

            // Glossy clay step medallion
            Box(
                modifier = Modifier
                    .size(if (isCurrent) 58.dp else 50.dp)
                    .scale(if (isCurrent) pulseScale else 1f)
                    .background(nodeFill, CircleShape)
                    .border(
                        width = if (isCurrent) 3.dp else 2.5.dp,
                        color = nodeBorder,
                        shape = CircleShape
                    )
                    .clickable(onClick = onClick),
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
                        Image(
                            painter = rememberPicture(id = R.drawable.clay_ic_boat),
                            contentDescription = "Misi aktif ${stop.stepNumber}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    AdventureStopStatus.LOCKED -> {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Terkunci",
                            tint = MarigoldAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Bottom connector segment extending cleanly to the next node
            Canvas(
                modifier = Modifier
                    .width(6.dp)
                    .weight(1f)
                    .heightIn(min = 16.dp)
            ) {
                if (showConnectorBelow) {
                    val cx = size.width / 2f
                    drawLine(
                        color = if (isCompleted) ClayMintLip else ClayCardLip,
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = if (isCompleted) null else lineDash
                    )
                }
            }
        }

        // Right Quest Detail Card (Clay + Glass with active spotlight & CTA!)
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = 12.dp)
        ) {
            ClayGlassCard(
                fillColor = cardFill,
                lipColor = cardLip,
                cornerRadius = 24.dp,
                lipHeight = if (isCurrent) 6.dp else 4.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                onClick = if (isCurrent) null else onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isLocked) Modifier.semantics { stateDescription = "Terkunci" } else Modifier
                    )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ClayGlassPill(
                                text = stop.subject.label,
                                fillColor = if (isLocked) DisabledFill else ClaySkyTint,
                                lipColor = if (isLocked) ClayCardLip else ClaySkyTintLip,
                                textColor = if (isLocked) DisabledInk else ClayCocoa
                            )
                            if (isCurrent) {
                                ClayGlassPill(
                                    text = "AKTIF",
                                    fillColor = ClayGlassWhite,
                                    lipColor = ClaySunnyTintLip,
                                    textColor = ClayCocoa,
                                    icon = Icons.Rounded.AutoAwesome,
                                    iconTint = MarigoldAmber
                                )
                            }
                        }
                        if (isCompleted) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (s in 1..3) {
                                    if (s <= stop.starsEarned) {
                                        Image(
                                            painter = rememberPicture(id = R.drawable.clay_ic_star),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.StarOutline,
                                            contentDescription = null,
                                            tint = ClayEmptyStar,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else if (isCurrent && com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Dengarkan cerita misi",
                                onClick = onSpeakStory,
                                fillColor = ClayGlassWhite,
                                iconTint = ClayCocoa,
                                size = 48.dp,
                                modifier = Modifier.testTag("adventure_speak_story_button")
                            )
                        }
                    }

                    Text(
                        text = stop.landmarkName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrent) ClayCocoa.copy(alpha = 0.75f) else InkPurpleMuted
                    )

                    Text(
                        text = stop.topic.title,
                        style = if (isCurrent) {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        } else {
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        },
                        color = if (isLocked) InkPurpleMuted else ClayCocoa
                    )

                    if (isCurrent) {
                        Text(
                            text = stop.storyPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = ClayCocoa.copy(alpha = 0.85f)
                        )
                        ClayGlassButton(
                            text = "Mulai Belajar",
                            onClick = onClick,
                            fillColor = ClayCocoa,
                            lipColor = ClayCocoaLip,
                            textColor = SurfaceWhite,
                            leadingIcon = Icons.Rounded.PlayArrow,
                            height = 54.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("adventure_play_active_button")
                        )
                    } else if (isCompleted) {
                        Text(
                            text = "Tuntas! Ketuk untuk berlatih lagi dengan soal baru.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    } else {
                        Text(
                            text = "Selesaikan misi sebelumnya untuk membuka tahap ini.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterTreasureCheckpoint(
    chapter: AdventureChapter,
    modifier: Modifier = Modifier
) {
    val unlocked = chapter.isChapterComplete
    ClayGlassCard(
        fillColor = if (unlocked) ClaySunnyTint else ClayGlassWhite,
        lipColor = if (unlocked) ClaySunnyTintLip else ClayCardLip,
        cornerRadius = 22.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("adventure_treasure_${chapter.index}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (unlocked) ClaySunnyYellow else DisabledFill, CircleShape)
                    .border(2.dp, if (unlocked) ClaySunnyLip else ClayCardLip, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (unlocked) ClayCocoa else DisabledInk,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (unlocked) "Alhamdulillah! ${chapter.treasureName} berhasil diraih!" else "Lencana Bab ${chapter.index + 1}: ${chapter.treasureName}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (unlocked) ClayCocoa else InkPurpleMuted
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
