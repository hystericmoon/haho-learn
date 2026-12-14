package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.data.CurriculumRepository
import com.example.data.ScrapbookCatalog
import com.example.data.SubjectKey
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.ui.HomeUiState
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.FiveColorStripe
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.crayonTextureOverlay
import com.example.ui.components.isReducedMotionEnabled
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.StickerTintButter
import com.example.ui.theme.StickerTintMint
import com.example.ui.theme.StickerTintPeach
import com.example.ui.theme.StickerTintSky
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite

/**
 * The 4 permanent, calm rooms of the "Schoolbag" architecture (identical on Tablet & Phone):
 * 1. Hari Ini  — 2 focal cards (Misi Harian + Lanjut Belajar)
 * 2. Pelajaran — Big icon-first Subject Grid -> clean Topic Page
 * 3. Studio    — Clean 2x2 Hands-On Practice tiles
 * 4. Karyaku   — Buku Stempel (Diorama) + Stiker & Galeri Seni
 */
internal enum class SchoolbagRoom(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    TODAY("today", "Hari Ini", Icons.Rounded.WbSunny),
    SUBJECTS("subjects", "Pelajaran", Icons.Rounded.GridView),
    STUDIO("studio", "Studio", Icons.Rounded.AutoAwesome),
    MY_STUFF("mystuff", "Karyaku", Icons.Rounded.Palette)
}

@Composable
internal fun SchoolbagTopBar(
    state: HomeUiState,
    hasAppUpdate: Boolean,
    compactWidth: Boolean,
    onOpenProfileSwitcher: () -> Unit,
    onOpenParentArea: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compactWidth) 14.dp else 22.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Active Child Pill (gets all available space before right pills)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Row(
                    modifier = Modifier
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .clip(CircleShape)
                        .background(PeriwinkleBlue, CircleShape)
                        .clickable(role = Role.Button, onClick = onOpenProfileSwitcher)
                        .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                        .testTag("profile_switcher_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(SurfaceWhite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.activeChildName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkNavy
                        )
                    }
                    Text(
                        text = "${state.activeChildName} · Kelas ${state.selectedKelas}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SurfaceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Compact Stars Pill
            Row(
                modifier = Modifier
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .background(MarigoldAmber, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Total bintang",
                    tint = InkNavy,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${state.totalStars}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkNavy
                )
            }

            // Right: Calm Jet Black Parent Area Pill
            Row(
                modifier = Modifier
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .clip(CircleShape)
                    .background(InkBlack, CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenParentArea)
                    .padding(horizontal = if (compactWidth) 12.dp else 16.dp, vertical = 10.dp)
                    .testTag("open_parent_area_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Area Orang Tua",
                    tint = if (hasAppUpdate) SunnyYellow else SurfaceWhite,
                    modifier = Modifier.size(18.dp)
                )
                if (!compactWidth) {
                    Text(
                        text = if (hasAppUpdate) "Orang Tua · Baru" else "Orang Tua",
                        style = MaterialTheme.typography.labelLarge,
                        color = SurfaceWhite,
                        maxLines = 1
                    )
                }
            }
        }
        FiveColorStripe()
    }
}

@Composable
internal fun SchoolbagSideRail(
    activeRoom: SchoolbagRoom,
    onSelectRoom: (SchoolbagRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(104.dp)
            .fillMaxHeight()
            .background(SurfaceWhite)
            .border(HahoTokens.OutlineThin, BorderWarm)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SchoolbagRoom.entries.forEach { room ->
            val isActive = room == activeRoom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                    .background(if (isActive) SunnyYellow else Color.Transparent)
                    .then(
                        if (isActive) Modifier.border(1.5.dp, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium))
                        else Modifier
                    )
                    .clickable(role = Role.Tab) { onSelectRoom(room) }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
                    .semantics { selected = isActive; role = Role.Tab }
                    .testTag("schoolbag_nav_${room.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = room.icon,
                    contentDescription = room.label,
                    tint = if (isActive) InkNavy else InkMuted,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = room.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (isActive) InkNavy else InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SchoolbagBottomBar(
    activeRoom: SchoolbagRoom,
    onSelectRoom: (SchoolbagRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HorizontalDivider(thickness = 1.dp, color = BorderWarm)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SchoolbagRoom.entries.forEach { room ->
                val isActive = room == activeRoom
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                        .background(if (isActive) SunnyYellow else Color.Transparent)
                        .then(
                            if (isActive) Modifier.border(1.5.dp, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium))
                            else Modifier
                        )
                        .clickable(role = Role.Tab) { onSelectRoom(room) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .semantics { selected = isActive; role = Role.Tab }
                        .testTag("schoolbag_nav_${room.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = room.icon,
                        contentDescription = room.label,
                        tint = if (isActive) InkNavy else InkMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = room.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = if (isActive) InkNavy else InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * ROOM 1: "Hari Ini" — Calm, scannable start screen with ONLY 2 focal cards + 1 quiet bottom bar.
 */
@Composable
internal fun TodayRoom(
    state: HomeUiState,
    isWide: Boolean,
    unlockedStickerCount: Int,
    onStartDailyMission: () -> Unit,
    onStartMistakeReview: () -> Unit,
    onStartSpacedReview: () -> Unit,
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit,
    onStartAdventureStop: (AdventureStop) -> Unit,
    onOpenAdventureMap: () -> Unit,
    onGoToMyStuff: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStop = state.adventureChapters
        .flatMap { it.stops }
        .firstOrNull { it.status == AdventureStopStatus.CURRENT }
        ?: state.adventureChapters.flatMap { it.stops }.lastOrNull()

    val totalStickers = CurriculumRepository.STICKER_CATALOG.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 18.dp)
            .testTag("room_today"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    DailyMissionHeroTile(
                        state = state,
                        onStartDailyMission = onStartDailyMission,
                        onStartMistakeReview = onStartMistakeReview,
                        onStartSpacedReview = onStartSpacedReview,
                        modifier = Modifier.weight(1.1f)
                    )
                    ContinueLearningTile(
                        state = state,
                        activeStop = activeStop,
                        onLaunchPinnedTopic = onLaunchPinnedTopic,
                        onStartAdventureStop = onStartAdventureStop,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            } else {
                DailyMissionHeroTile(
                    state = state,
                    onStartDailyMission = onStartDailyMission,
                    onStartMistakeReview = onStartMistakeReview,
                    onStartSpacedReview = onStartSpacedReview,
                    modifier = Modifier.fillMaxWidth()
                )
                ContinueLearningTile(
                    state = state,
                    activeStop = activeStop,
                    onLaunchPinnedTopic = onLaunchPinnedTopic,
                    onStartAdventureStop = onStartAdventureStop,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Cohesive bottom progress cards (Peta Misi + Koleksi Stiker)
            val allStops = state.adventureChapters.flatMap { it.stops }
            val completedStops = allStops.count { it.status == AdventureStopStatus.COMPLETED }
            val mapProgress = if (allStops.isNotEmpty()) completedStops.toFloat() / allStops.size else 0f
            val stickerProgress = if (totalStickers > 0) unlockedStickerCount.toFloat() / totalStickers else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (state.adventureChapters.isNotEmpty()) {
                    HahoTile(
                        fillColor = SurfaceWhite,
                        borderColor = InkNavy,
                        cornerRadius = HahoTokens.RadiusLarge,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(14.dp),
                        onClick = onOpenAdventureMap,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_adventure_map_pill")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(PastelMint, RoundedCornerShape(12.dp))
                                        .border(1.5.dp, InkNavy, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Map,
                                        contentDescription = null,
                                        tint = InkNavy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Peta Misi",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = InkNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$completedStops/${allStops.size} misi tuntas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HahoProgressBar(
                                progress = mapProgress,
                                fillColor = AquaDeep,
                                trackColor = PaperWarm,
                                height = 8.dp
                            )
                        }
                    }
                }

                HahoTile(
                    fillColor = SurfaceWhite,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(14.dp),
                    onClick = onGoToMyStuff,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(PastelPeach, RoundedCornerShape(12.dp))
                                    .border(1.5.dp, InkNavy, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = InkNavy,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Stikerku",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$unlockedStickerCount/$totalStickers stiker",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HahoProgressBar(
                            progress = stickerProgress,
                            fillColor = MarigoldAmber,
                            trackColor = PaperWarm,
                            height = 8.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMissionHeroTile(
    state: HomeUiState,
    onStartDailyMission: () -> Unit,
    onStartMistakeReview: () -> Unit,
    onStartSpacedReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = state.dailyMissionCompletedToday
    val reducedMotion = isReducedMotionEnabled()
    val floatOffsetDp = if (!reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "daily_mission_float")
        val offset by infinite.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_art_bob"
        )
        offset
    } else 0f

    HahoTile(
        fillColor = if (done) PastelMint else SunnyYellow,
        borderColor = InkNavy,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(20.dp),
        modifier = modifier
            .crayonTextureOverlay(alpha = 0.10f)
            .testTag("today_daily_mission_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HahoStickerBadge(
                            text = if (done) "Selesai" else "5 Menit",
                            fillColor = SurfaceWhite,
                            icon = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Bolt,
                            iconTint = if (done) KomoGreen else InkNavy
                        )
                        if (state.dailyStreakDays > 0) {
                            HahoStickerBadge(
                                text = "${state.dailyStreakDays} Hari",
                                fillColor = SurfaceWhite
                            )
                        }
                    }

                    Text(
                        text = "Misi Harian",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy
                    )

                    Text(
                        text = if (done) {
                            "Hebat! Misi hari ini tuntas. Kamu bisa berlatih lagi kapan saja."
                        } else {
                            "6 soal singkat campuran dari materi baru dan ulangan hari ini."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkNavy.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Montessori hero artwork with gentle floating motion (max 1 looping animation on screen)
                if (!done && state.activePaperBuddy == PaperBuddy.ORIGAMI_BOAT) {
                    Image(
                        painter = painterResource(id = R.drawable.ill_home_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 118.dp, height = 104.dp)
                            .offset(y = floatOffsetDp.dp)
                            .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 100.dp, height = 96.dp)
                            .offset(y = floatOffsetDp.dp)
                            .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                            .background(SurfaceWhite.copy(alpha = 0.55f))
                            .border(1.5.dp, InkNavy.copy(alpha = 0.25f), RoundedCornerShape(HahoTokens.RadiusMedium)),
                        contentAlignment = Alignment.Center
                    ) {
                        PaperCraftBuddy(
                            buddy = state.activePaperBuddy,
                            pose = if (done) KomoPose.CHEERING else KomoPose.WAVING,
                            size = 76.dp,
                            animate = false
                        )
                    }
                }
            }

            HahoButton(
                text = if (done) "Main Lagi" else "Mulai Misi",
                onClick = onStartDailyMission,
                fillColor = InkBlack,
                textColor = SurfaceWhite,
                leadingIcon = Icons.Rounded.PlayArrow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .testTag("daily_mission_cta")
            )

            // Quiet inline chip ONLY when mistakes or spaced reviews need extra focus
            if (state.mistakeCount > 0 || state.dueReviewSkills.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.mistakeCount > 0) {
                        HahoTile(
                            fillColor = SurfaceWhite,
                            borderColor = InkNavy,
                            cornerRadius = HahoTokens.RadiusPill,
                            shadowSize = 1.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            onClick = onStartMistakeReview,
                            modifier = Modifier
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("mistake_pocket_cta")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = InkNavy, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Ulang Salah (${state.mistakeCount})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkNavy,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (state.dueReviewSkills.isNotEmpty()) {
                        HahoTile(
                            fillColor = SurfaceWhite,
                            borderColor = InkNavy,
                            cornerRadius = HahoTokens.RadiusPill,
                            shadowSize = 1.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            onClick = onStartSpacedReview,
                            modifier = Modifier
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("spaced_review_cta")
                        ) {
                            Text(
                                text = "Ulang Pintar (${state.dueReviewSkills.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkNavy,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueLearningTile(
    state: HomeUiState,
    activeStop: AdventureStop?,
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit,
    onStartAdventureStop: (AdventureStop) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstPinned = state.pinnedTopics.firstOrNull()
    HahoTile(
        fillColor = CanvasCream,
        borderColor = InkNavy,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(20.dp),
        modifier = modifier.testTag("today_continue_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (firstPinned != null) {
                HahoStickerBadge(
                    text = "Persiapan Ulangan",
                    fillColor = PastelSky,
                    icon = Icons.Rounded.Bookmark,
                    iconTint = InkNavy
                )
                Text(
                    text = firstPinned.topic.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                HahoButton(
                    text = "Latihan Sekarang",
                    onClick = { onLaunchPinnedTopic(firstPinned) },
                    fillColor = InkNavy,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                )
                if (state.pinnedTopics.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.pinnedTopics.drop(1).forEach { item ->
                            HahoButton(
                                text = item.topic.title,
                                onClick = { onLaunchPinnedTopic(item) },
                                fillColor = SurfaceWhite,
                                textColor = InkNavy,
                                shadowSize = HahoTokens.ShadowSmall,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            } else if (activeStop != null) {
                val subjColor = subjectAccentColor(activeStop.subject)
                val onSubj = subjectOnAccentColor(activeStop.subject)
                HahoStickerBadge(
                    text = activeStop.subject.displayLabelFor(state.activeFase),
                    fillColor = subjColor,
                    textColor = onSubj
                )
                Text(
                    text = activeStop.topic.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                HahoButton(
                    text = "Lanjut Belajar",
                    onClick = { onStartAdventureStop(activeStop) },
                    fillColor = InkNavy,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("today_continue_btn")
                )
            } else {
                HahoStickerBadge(text = "Kelas ${state.selectedKelas}", fillColor = PastelMint)
                Text(
                    text = "Pilih pelajaranmu di tab Pelajaran!",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkNavy
                )
            }
        }
    }
}

/**
 * ROOM 2: "Pelajaran" — Icon-first Visual Subject Grid (zero 2-line subtitles!).
 */
@Composable
internal fun SubjectsGridRoom(
    state: HomeUiState,
    availableSubjects: List<SubjectKey>,
    isWide: Boolean,
    onOpenSubject: (SubjectKey) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (isWide) 24.dp else 14.dp, vertical = 14.dp)
            .testTag("room_subjects"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pelajaran",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = InkNavy
            )
            HahoStickerBadge(
                text = "Kelas ${state.selectedKelas} · ${availableSubjects.size} Pelajaran",
                fillColor = PastelButter
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isWide) 3 else 2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 18.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(availableSubjects, key = { it.id }) { subject ->
                val counts = state.subjectProgressMap[subject]
                val done = counts?.first ?: 0
                val total = counts?.second ?: 0
                val progress = if (total > 0) done.toFloat() / total else 0f
                val accent = subjectAccentColor(subject)
                val onAccent = subjectOnAccentColor(subject)

                HahoTile(
                    fillColor = accent,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onOpenSubject(subject) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .crayonTextureOverlay(alpha = 0.12f)
                        .testTag("subject_tab_${subject.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(SurfaceWhite.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = subjectIcon(subject),
                                contentDescription = null,
                                tint = onAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = subject.displayLabelFor(state.activeFase),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = onAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // High-contrast scan-first progress row (zero long subtitle!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HahoProgressBar(
                                progress = progress,
                                fillColor = if (onAccent == SurfaceWhite) SunnyYellow else InkNavy,
                                height = 10.dp,
                                label = "",
                                modifier = Modifier.weight(1f)
                            )
                            if (total > 0) {
                                Text(
                                    text = "$done/$total",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = onAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * ROOM 3: "Studio" — Clean 2x2 Big Visual Tile Grid for Hands-On Practice.
 */
@Composable
internal fun StudioRoom(
    isWide: Boolean,
    onOpenFlashcards: () -> Unit,
    onOpenTracing: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenCoPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 16.dp)
            .testTag("room_studio"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Studio Belajar",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkNavy
                )
                Text(
                    text = "Latihan seru sambil bermain untuk mengasah hafalan, tulisan, dan suara.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudioBigTile(
                    title = "Kartu Hafalan",
                    description = "Balik kartu untuk hafal hitung cepat dan kosakata.",
                    artworkRes = R.drawable.st_kitab,
                    fillColor = StickerTintButter,
                    tag = "open_flashcards_cta",
                    onClick = onOpenFlashcards,
                    modifier = Modifier.weight(1f)
                )
                StudioBigTile(
                    title = "Menulis & Hijaiyah",
                    description = "Tebalkan huruf A–Z, angka, dan Hijaiyah dengan krayon.",
                    artworkRes = R.drawable.st_pena,
                    fillColor = StickerTintSky,
                    tag = "open_tracing_cta",
                    onClick = onOpenTracing,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudioBigTile(
                    title = "Eja & Rekam",
                    description = "Dengar contoh, eja suku kata, lalu rekam suaramu.",
                    artworkRes = R.drawable.st_lentera,
                    fillColor = StickerTintMint,
                    tag = "open_speaking_cta",
                    onClick = onOpenVoiceStudio,
                    modifier = Modifier.weight(1f)
                )
                StudioBigTile(
                    title = "Belajar Bareng",
                    description = "Kartu obrolan seru dan misi kecil bersama orang tua.",
                    artworkRes = R.drawable.st_gadang,
                    fillColor = StickerTintPeach,
                    tag = "open_coplay_cta",
                    onClick = onOpenCoPlay,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StudioBigTile(
    title: String,
    description: String,
    @androidx.annotation.DrawableRes artworkRes: Int,
    fillColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = fillColor,
        borderColor = InkNavy,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 196.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = artworkRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = InkNavy,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = InkNavy.copy(alpha = 0.78f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * ROOM 4: "Karyaku" — Unified 2-tab shelf: Buku Stempel (Diorama) + Stiker & Galeri Seni.
 */
@Composable
internal fun MyStuffRoom(
    state: HomeUiState,
    unlockedStickers: Set<String>,
    decodeStrokes: (String) -> List<CanvasStroke>,
    isWide: Boolean,
    onOpenScrapbook: () -> Unit,
    onGoToSeniRupa: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val unlockedStamps = ScrapbookCatalog.unlockedStamps(state.totalStars).size
    val totalStamps = ScrapbookCatalog.stamps.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (isWide) 24.dp else 14.dp, vertical = 14.dp)
            .testTag("room_mystuff"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Crisp 2-tab switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite, CircleShape)
                .border(HahoTokens.OutlineThin, BorderWarm, CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Papan Stiker", "Stiker & Karya").forEachIndexed { idx, label ->
                val active = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .clip(CircleShape)
                        .background(if (active) InkBlack else Color.Transparent, CircleShape)
                        .clickable(role = Role.Tab) { tab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (active) SurfaceWhite else InkNavy,
                        maxLines = 1
                    )
                }
            }
        }

        if (tab == 0) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                HahoTile(
                    fillColor = SurfaceWhite,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowMedium,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Illustrated scene preview with sample die-cut stickers
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                                .border(2.dp, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ill_scene_sawah),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Image(
                                painter = painterResource(id = R.drawable.st_pinisi),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                                    .size(64.dp)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.st_lentera),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .size(56.dp)
                            )
                        }

                        Text(
                            text = "Papan Stiker Nusantara",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkNavy,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Hias pemandangan sawah, pantai, dan kelas dengan stiker Nusantara yang kamu kumpulkan!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                        HahoStickerBadge(
                            text = "$unlockedStamps/$totalStamps Stiker Papan Terbuka",
                            fillColor = SunnyYellow,
                            textColor = InkNavy
                        )
                        HahoButton(
                            text = "Buka Papan Stiker",
                            onClick = onOpenScrapbook,
                            fillColor = InkBlack,
                            textColor = SurfaceWhite,
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("open_scrapbook_cta")
                        )
                    }
                }
            }
        } else {
            MobileStickerAndPortfolioHub(
                state = state,
                unlockedStickerTitles = unlockedStickers,
                decodeStrokes = decodeStrokes,
                onGoToSeniRupa = onGoToSeniRupa,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun SubjectTopicDetailHeader(
    subjectTitle: String,
    accentColor: Color,
    onAccentColor: Color,
    onBackToSubjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Kembali ke daftar pelajaran",
            onClick = onBackToSubjects,
            fillColor = InkBlack,
            iconTint = SurfaceWhite,
            modifier = Modifier.testTag("subject_detail_back")
        )
        HahoStickerBadge(
            text = subjectTitle,
            fillColor = accentColor,
            textColor = onAccentColor
        )
    }
}
