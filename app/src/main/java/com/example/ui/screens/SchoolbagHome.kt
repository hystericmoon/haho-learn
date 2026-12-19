package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassEntrance
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.FiveColorStripe
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.crayonTextureOverlay
import com.example.ui.components.isReducedMotionEnabled
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralPink
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassBar
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassRimSoft
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClayPeachTint
import com.example.ui.theme.ClayPeachTintLip
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ClayTealTint
import com.example.ui.theme.ClayTealTintLip
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import kotlinx.coroutines.delay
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
    val icon: ImageVector,
    val clayIconRes: Int
) {
    TODAY("today", "Hari Ini", Icons.Rounded.WbSunny, R.drawable.clay_nav_today),
    SUBJECTS("subjects", "Pelajaran", Icons.Rounded.GridView, R.drawable.clay_nav_subjects),
    STUDIO("studio", "Studio", Icons.Rounded.AutoAwesome, R.drawable.clay_nav_studio),
    MY_STUFF("mystuff", "Karyaku", Icons.Rounded.Palette, R.drawable.clay_nav_mystuff)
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
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current

    val profileInteraction = remember { MutableInteractionSource() }
    val profilePressed by profileInteraction.collectIsPressedAsState()
    val profileScale by animateFloatAsState(
        targetValue = if (profilePressed && !reducedMotion) 0.94f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "top_profile_scale"
    )
    val profileLipOffset by animateDpAsState(
        targetValue = if (profilePressed) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 70),
        label = "top_profile_press"
    )

    var starBounceTick by remember { mutableIntStateOf(0) }
    var starBouncing by remember { mutableStateOf(false) }
    LaunchedEffect(starBounceTick, state.totalStars) {
        if (!reducedMotion && (starBounceTick > 0 || state.totalStars > 0)) {
            starBouncing = true
            delay(180)
            starBouncing = false
        }
    }
    val starScale by animateFloatAsState(
        targetValue = if (starBouncing && !reducedMotion) 1.14f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "top_star_scale"
    )
    val starRotation by animateFloatAsState(
        targetValue = if (starBouncing && !reducedMotion) -8f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "top_star_rot"
    )

    val parentInteraction = remember { MutableInteractionSource() }
    val parentPressed by parentInteraction.collectIsPressedAsState()
    val parentScale by animateFloatAsState(
        targetValue = if (parentPressed && !reducedMotion) 0.93f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "top_parent_scale"
    )
    val parentLipOffset by animateDpAsState(
        targetValue = if (parentPressed) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 70),
        label = "top_parent_press"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ClayGlassBar)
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
            // Left: Frosted Glass Cream Child Pill with real 3D clay origami boat
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Row(
                    modifier = Modifier
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .graphicsLayer {
                            scaleX = profileScale
                            scaleY = profileScale
                        }
                        .clayGlassSurface(
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            cornerRadius = 999.dp,
                            lipHeight = 3.dp,
                            pressedOffset = profileLipOffset,
                            showGlossStripe = true,
                            rimColor = ClayGlassRim
                        )
                        .clickable(
                            interactionSource = profileInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenProfileSwitcher()
                            }
                        )
                        .padding(
                            start = 12.dp,
                            end = 18.dp,
                            top = 7.dp + profileLipOffset,
                            bottom = 7.dp + (3.dp - profileLipOffset).coerceAtLeast(0.dp)
                        )
                        .testTag("profile_switcher_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.clay_ic_boat),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = if (compactWidth) {
                            "${state.activeChildName} · K${state.selectedKelas}"
                        } else {
                            "${state.activeChildName} · Kelas ${state.selectedKelas}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Soft Glowing Clay Star Pill (tap to bounce!)
            Row(
                modifier = Modifier
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .graphicsLayer {
                        scaleX = starScale
                        scaleY = starScale
                        rotationZ = starRotation
                    }
                    .clayGlassSurface(
                        fillColor = Color(0xFFFFF4CC),
                        lipColor = Color(0xFFEAD99A),
                        cornerRadius = 999.dp,
                        lipHeight = 3.dp,
                        showGlossStripe = true,
                        rimColor = ClayGlassRim
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        starBounceTick++
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.clay_ic_star),
                    contentDescription = "Total bintang",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "${state.totalStars}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
            }

            // Right: Soft Cream Glass Parent Area Pill with real 3D clay padlock
            Box(
                modifier = Modifier
                    .then(
                        if (compactWidth) Modifier.size(HahoTokens.TouchTargetMin)
                        else Modifier.heightIn(min = HahoTokens.TouchTargetMin)
                    )
                    .graphicsLayer {
                        scaleX = parentScale
                        scaleY = parentScale
                    }
                    .clayGlassSurface(
                        fillColor = if (hasAppUpdate) Color(0xFFFFF2C2) else ClayGlassWhite,
                        lipColor = if (hasAppUpdate) ClaySunnyLip.copy(alpha = 0.7f) else ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = 3.dp,
                        pressedOffset = parentLipOffset,
                        showGlossStripe = true,
                        rimColor = ClayGlassRim
                    )
                    .clickable(
                        interactionSource = parentInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenParentArea()
                        }
                    )
                    .padding(
                        horizontal = if (compactWidth) 0.dp else 16.dp,
                        vertical = if (compactWidth) 0.dp else 8.dp
                    )
                    .padding(top = parentLipOffset, bottom = (3.dp - parentLipOffset).coerceAtLeast(0.dp))
                    .testTag("open_parent_area_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.clay_ic_lock),
                        contentDescription = "Area Orang Tua",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(22.dp)
                    )
                    if (!compactWidth) {
                        Text(
                            text = if (hasAppUpdate) "Orang Tua · Baru" else "Orang Tua",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(ClayCardLip.copy(alpha = 0.55f))
        )
    }
}

@Composable
internal fun SchoolbagSideRail(
    activeRoom: SchoolbagRoom,
    onSelectRoom: (SchoolbagRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(114.dp)
                .fillMaxHeight()
                .background(ClayGlassBar)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Official 3D Clay Haho Learn logo matching Login, Splash & Grade Picker
            Image(
                painter = painterResource(id = R.drawable.clay_haho_logo),
                contentDescription = "Haho Learn",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .height(48.dp)
            )
            SchoolbagRoom.entries.forEach { room ->
                ClayNavTab(
                    room = room,
                    isActive = room == activeRoom,
                    compact = false,
                    onClick = { onSelectRoom(room) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(ClayCardLip.copy(alpha = 0.55f))
        )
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
            .background(ClayGlassBar)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(ClayCardLip.copy(alpha = 0.55f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SchoolbagRoom.entries.forEach { room ->
                ClayNavTab(
                    room = room,
                    isActive = room == activeRoom,
                    compact = true,
                    onClick = { onSelectRoom(room) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ClayNavTab(
    room: SchoolbagRoom,
    isActive: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val iconAccent = when (room) {
        SchoolbagRoom.TODAY -> ClaySunnyLip
        SchoolbagRoom.SUBJECTS -> ClaySkyBlue
        SchoolbagRoom.STUDIO -> ClayCoralPink
        SchoolbagRoom.MY_STUFF -> ClayMintGreen
    }
    val fillColor by animateColorAsState(
        targetValue = if (isActive) ClaySunnyYellow else Color.Transparent,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200),
        label = "nav_fill_${room.id}"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            pressed && !reducedMotion -> 0.90f
            isActive && !reducedMotion -> 1.03f
            else -> 1f
        },
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_scale_${room.id}"
    )
    val lipOffset by animateDpAsState(
        targetValue = if (pressed && isActive) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 70),
        label = "nav_press_${room.id}"
    )

    Column(
        modifier = modifier
            .heightIn(min = if (compact) 58.dp else 70.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isActive) {
                    Modifier.clayGlassSurface(
                        fillColor = fillColor,
                        lipColor = ClaySunnyLip,
                        cornerRadius = 20.dp,
                        lipHeight = 3.dp,
                        pressedOffset = lipOffset,
                        showGlossStripe = true,
                        rimColor = ClayGlassRim
                    )
                } else {
                    Modifier.clip(RoundedCornerShape(20.dp))
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(
                vertical = if (compact) 7.dp else 10.dp,
                horizontal = 4.dp
            )
            .semantics { selected = isActive; role = Role.Tab }
            .testTag("schoolbag_nav_${room.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
    ) {
        Image(
            painter = painterResource(id = room.clayIconRes),
            contentDescription = room.label,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(if (compact) 34.dp else 44.dp)
        )
        Text(
            text = room.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold
            ),
            color = if (isActive) ClayCocoa else InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * ROOM 1: "Hari Ini" — Animated clay + frosted-glass start screen (Tab S2–safe, zero blur).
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
            .background(ClayCreamCanvas)
            .verticalScroll(rememberScrollState())
            .padding(
                start = if (isWide) 28.dp else 14.dp,
                end = if (isWide) 28.dp else 14.dp,
                top = if (isWide) 18.dp else 8.dp,
                bottom = if (isWide) 18.dp else 12.dp
            )
            .testTag("room_today"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 9.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ClayGlassEntrance(delayMillis = 0, modifier = Modifier.weight(1.06f)) {
                        DailyMissionHeroTile(
                            state = state,
                            isWide = true,
                            onStartDailyMission = onStartDailyMission,
                            onStartMistakeReview = onStartMistakeReview,
                            onStartSpacedReview = onStartSpacedReview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 398.dp)
                        )
                    }
                    ClayGlassEntrance(delayMillis = 70, modifier = Modifier.weight(0.94f)) {
                        ContinueLearningTile(
                            state = state,
                            isWide = true,
                            activeStop = activeStop,
                            onLaunchPinnedTopic = onLaunchPinnedTopic,
                            onStartAdventureStop = onStartAdventureStop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 398.dp)
                        )
                    }
                }
            } else {
                ClayGlassEntrance(delayMillis = 0) {
                    DailyMissionHeroTile(
                        state = state,
                        isWide = false,
                        onStartDailyMission = onStartDailyMission,
                        onStartMistakeReview = onStartMistakeReview,
                        onStartSpacedReview = onStartSpacedReview,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ClayGlassEntrance(delayMillis = 70) {
                    ContinueLearningTile(
                        state = state,
                        isWide = false,
                        activeStop = activeStop,
                        onLaunchPinnedTopic = onLaunchPinnedTopic,
                        onStartAdventureStop = onStartAdventureStop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Cohesive 3D clay bottom progress cards (Peta Misi + Stikerku)
            val allStops = state.adventureChapters.flatMap { it.stops }
            val completedStops = allStops.count { it.status == AdventureStopStatus.COMPLETED }
            val mapProgress = if (allStops.isNotEmpty()) completedStops.toFloat() / allStops.size else 0f
            val stickerProgress = if (totalStickers > 0) unlockedStickerCount.toFloat() / totalStickers else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (state.adventureChapters.isNotEmpty()) {
                    ClayGlassEntrance(delayMillis = 130, modifier = Modifier.weight(1f)) {
                        ClayGlassCard(
                            fillColor = ClaySkyTint,
                            lipColor = ClaySkyTintLip,
                            cornerRadius = if (isWide) 26.dp else 22.dp,
                            lipHeight = if (isWide) 5.dp else 4.dp,
                            contentPadding = PaddingValues(
                                horizontal = if (isWide) 16.dp else 12.dp,
                                vertical = if (isWide) 14.dp else 9.dp
                            ),
                            onClick = onOpenAdventureMap,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_adventure_map_pill")
                        ) {
                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.clay_peta_misi),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(width = 88.dp, height = 74.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Text(
                                            text = "Peta Misi",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ClayCocoa,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ClayGlassProgressBar(
                                            progress = mapProgress,
                                            fillColor = ClayMintGreen,
                                            trackColor = SurfaceWhite.copy(alpha = 0.72f),
                                            height = 11.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "$completedStops / ${allStops.size} Pos",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = ClayCocoa.copy(alpha = 0.80f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.clay_peta_misi),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(width = 48.dp, height = 42.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Peta Misi",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ClayCocoa,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ClayGlassProgressBar(
                                            progress = mapProgress,
                                            fillColor = ClayMintGreen,
                                            trackColor = SurfaceWhite.copy(alpha = 0.72f),
                                            height = 7.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "$completedStops / ${allStops.size} Pos",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ClayCocoa.copy(alpha = 0.80f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ClayGlassEntrance(delayMillis = 180, modifier = Modifier.weight(1f)) {
                    ClayGlassCard(
                        fillColor = ClayCoralTint,
                        lipColor = ClayCoralTintLip,
                        cornerRadius = if (isWide) 26.dp else 22.dp,
                        lipHeight = if (isWide) 5.dp else 4.dp,
                        contentPadding = PaddingValues(
                            horizontal = if (isWide) 16.dp else 12.dp,
                            vertical = if (isWide) 14.dp else 9.dp
                        ),
                        onClick = onGoToMyStuff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_stickers_pill")
                    ) {
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.clay_stikerku),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(width = 96.dp, height = 74.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        text = "Stikerku",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    ClayGlassProgressBar(
                                        progress = stickerProgress,
                                        fillColor = ClaySkyBlue,
                                        trackColor = SurfaceWhite.copy(alpha = 0.72f),
                                        height = 11.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "$unlockedStickerCount / $totalStickers Stiker",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = ClayCocoa.copy(alpha = 0.80f),
                                        maxLines = 1
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.clay_stikerku),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(width = 50.dp, height = 42.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Stikerku",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    ClayGlassProgressBar(
                                        progress = stickerProgress,
                                        fillColor = ClaySkyBlue,
                                        trackColor = SurfaceWhite.copy(alpha = 0.72f),
                                        height = 7.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "$unlockedStickerCount / $totalStickers",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ClayCocoa.copy(alpha = 0.80f),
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
}

@Composable
private fun DailyMissionHeroTile(
    state: HomeUiState,
    isWide: Boolean,
    onStartDailyMission: () -> Unit,
    onStartMistakeReview: () -> Unit,
    onStartSpacedReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = state.dailyMissionCompletedToday
    val reducedMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current

    // Single looping ambient animation on Home: gentle boat bob inside the diorama window
    val floatOffsetDp = if (!reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "daily_mission_float")
        val offset by infinite.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_art_bob"
        )
        offset
    } else 0f

    // Interactive tap-to-hop joy on the hero diorama!
    var hopTick by remember { mutableIntStateOf(0) }
    var hopping by remember { mutableStateOf(false) }
    LaunchedEffect(hopTick) {
        if (hopTick > 0 && !reducedMotion) {
            hopping = true
            delay(200)
            hopping = false
        }
    }
    val hopY by animateFloatAsState(
        targetValue = if (hopping && !reducedMotion) -14f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hero_hop_y"
    )
    val hopTilt by animateFloatAsState(
        targetValue = if (hopping && !reducedMotion) (if (hopTick % 2 == 0) 2.2f else -2.2f) else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hero_hop_tilt"
    )
    val hopScale by animateFloatAsState(
        targetValue = if (hopping && !reducedMotion) 1.04f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hero_hop_scale"
    )

    ClayGlassCard(
        fillColor = if (done) ClayMintTint else ClaySunnyYellow,
        lipColor = if (done) ClayMintTintLip else ClaySunnyLip,
        cornerRadius = if (isWide) 28.dp else 24.dp,
        lipHeight = if (isWide) 7.dp else 5.dp,
        contentPadding = PaddingValues(
            horizontal = if (isWide) 18.dp else 14.dp,
            vertical = if (isWide) 18.dp else 11.dp
        ),
        modifier = modifier.testTag("today_daily_mission_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 6.dp)
        ) {
            // Full-width inset 3D clay ocean sailboat diorama window (matches approved concept!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWide) 188.dp else 104.dp)
                    .graphicsLayer {
                        translationY = hopY
                        rotationZ = hopTilt
                        scaleX = hopScale
                        scaleY = hopScale
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFCBE7FA))
                    .border(2.dp, ClayGlassRim, RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hopTick++
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.clay_hero_boat),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = floatOffsetDp * density
                            scaleX = 1.05f
                            scaleY = 1.05f
                        }
                )
                // Optional tiny glossy badge on corner when completed or on streak
                if (done || state.dailyStreakDays > 0) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (done) {
                            ClayGlassPill(
                                text = "Selesai",
                                fillColor = ClayGlassWhite,
                                lipColor = ClayMintTintLip,
                                textColor = ClayCocoa,
                                icon = Icons.Rounded.CheckCircle,
                                iconTint = ClayMintLip
                            )
                        }
                        if (state.dailyStreakDays > 0) {
                            ClayGlassPill(
                                text = "${state.dailyStreakDays} Hari",
                                fillColor = ClayGlassWhite,
                                lipColor = ClaySunnyLip.copy(alpha = 0.55f),
                                textColor = ClayCocoa
                            )
                        }
                    }
                }
            }

            Text(
                text = "Misi Harian",
                style = (if (isWide) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge).copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (done) {
                    "Hebat! Misi hari ini tuntas."
                } else {
                    "6 soal seru siap dimainkan!"
                },
                style = (if (isWide) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium).copy(fontWeight = FontWeight.SemiBold),
                color = ClayCocoa.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            ClayGlassButton(
                text = if (done) "Main Lagi" else "Mulai Misi",
                onClick = onStartDailyMission,
                fillColor = ClayCocoa,
                lipColor = ClayCocoaLip,
                textColor = SurfaceWhite,
                height = if (isWide) 56.dp else 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_mission_cta")
            )

            // Frosted glass inline chips ONLY when mistakes or spaced reviews need extra focus
            if (state.mistakeCount > 0 || state.dueReviewSkills.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    if (state.mistakeCount > 0) {
                        ClayGlassCard(
                            fillColor = ClayGlassWhite,
                            lipColor = if (done) ClayMintTintLip else ClaySunnyLip.copy(alpha = 0.65f),
                            cornerRadius = 999.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            onClick = onStartMistakeReview,
                            modifier = Modifier
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("mistake_pocket_cta")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ClayCocoa, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Ulang Salah (${state.mistakeCount})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ClayCocoa,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (state.dueReviewSkills.isNotEmpty()) {
                        ClayGlassCard(
                            fillColor = ClayGlassWhite,
                            lipColor = if (done) ClayMintTintLip else ClaySunnyLip.copy(alpha = 0.65f),
                            cornerRadius = 999.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            onClick = onStartSpacedReview,
                            modifier = Modifier
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("spaced_review_cta")
                        ) {
                            Text(
                                text = "Ulang Pintar (${state.dueReviewSkills.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ClayCocoa,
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
    isWide: Boolean,
    activeStop: AdventureStop?,
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit,
    onStartAdventureStop: (AdventureStop) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstPinned = state.pinnedTopics.firstOrNull()
    val stopProgress = remember(activeStop, state.progressByTopic) {
        val topicId = activeStop?.topic?.id
        val mastery = if (topicId != null) state.progressByTopic[topicId]?.starsEarned ?: 0 else 0
        when {
            activeStop?.status == AdventureStopStatus.COMPLETED -> 1f
            mastery > 0 -> (mastery / 3f).coerceIn(0.25f, 0.9f)
            activeStop != null -> 0.55f
            else -> 0f
        }
    }

    Box(modifier = modifier.testTag("today_continue_card")) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = if (isWide) 28.dp else 24.dp,
            lipHeight = if (isWide) 7.dp else 5.dp,
            topBandColor = ClaySkyBlue,
            topBandHeight = if (isWide) 28.dp else 14.dp,
            contentPadding = PaddingValues(
                start = if (isWide) 22.dp else 14.dp,
                end = if (isWide) 22.dp else 14.dp,
                top = if (isWide) 42.dp else 22.dp,
                bottom = if (isWide) 20.dp else 11.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (isWide) 398.dp else 0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 6.dp)
            ) {
                // Header row inside card matching approved concept
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Lanjut Belajar",
                        style = (if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(end = if (isWide) 92.dp else 74.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.65f))

                if (firstPinned != null) {
                    ClayGlassPill(
                        text = "Persiapan Ulangan",
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa,
                        icon = Icons.Rounded.Bookmark,
                        iconTint = ClayCocoa
                    )
                    Text(
                        text = firstPinned.topic.title,
                        style = (if (isWide) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = if (isWide) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ClayGlassProgressBar(
                        progress = 0.45f,
                        fillColor = ClayMintGreen,
                        height = if (isWide) 14.dp else 9.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isWide) Spacer(Modifier.height(14.dp))
                    ClayGlassButton(
                        text = "Latihan Sekarang",
                        onClick = { onLaunchPinnedTopic(firstPinned) },
                        fillColor = ClayCoralPink,
                        lipColor = ClayCoralLip,
                        textColor = ClayCocoa,
                        height = if (isWide) 56.dp else 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (activeStop != null) {
                    ClayGlassPill(
                        text = activeStop.subject.displayLabelFor(state.activeFase),
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa
                    )
                    Text(
                        text = activeStop.topic.title,
                        style = (if (isWide) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = if (isWide) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ClayGlassProgressBar(
                        progress = stopProgress,
                        fillColor = ClayMintGreen,
                        height = if (isWide) 14.dp else 9.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isWide) Spacer(Modifier.height(28.dp))
                    ClayGlassButton(
                        text = "Lanjut",
                        onClick = { onStartAdventureStop(activeStop) },
                        fillColor = ClayCoralPink,
                        lipColor = ClayCoralLip,
                        textColor = ClayCocoa,
                        height = if (isWide) 56.dp else 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("today_continue_btn")
                    )
                } else {
                    ClayGlassPill(
                        text = "Kelas ${state.selectedKelas}",
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa
                    )
                    Text(
                        text = "Pilih pelajaranmu di tab Pelajaran!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa
                    )
                }
            }
        }

        // Real 3D clay study trio perched on top-right corner (overlapping sky band just like concept!)
        Image(
            painter = painterResource(id = R.drawable.clay_books_abacus),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 10.dp)
                .offset(y = (-6).dp)
                .size(width = if (isWide) 114.dp else 76.dp, height = if (isWide) 96.dp else 62.dp)
        )
    }
}

/**
 * ROOM 2: "Pelajaran" — Puffy 3D Clay + Glass Subject Grid matching approved tablet concept.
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
            .padding(horizontal = if (isWide) 28.dp else 14.dp, vertical = 14.dp)
            .testTag("room_subjects"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Pelajaran",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Text(
                    text = if (isWide) "Pilih pelajaran yang mau dipelajari" else "Pilih pelajaranmu",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayCocoa.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            ClayGlassPill(
                text = "Kelas ${state.selectedKelas} · ${availableSubjects.size} Pelajaran",
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                textColor = ClayCocoa
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isWide) 4 else 2),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(availableSubjects, key = { it.id }) { subject ->
                val counts = state.subjectProgressMap[subject]
                val done = counts?.first ?: 0
                val total = counts?.second ?: 0
                val progress = if (total > 0) done.toFloat() / total else 0f
                val palette = subjectClayPalette(subject)

                ClayGlassEntrance(delayMillis = (availableSubjects.indexOf(subject) * 35).coerceAtMost(240)) {
                    ClayGlassCard(
                        fillColor = palette.fill,
                        lipColor = palette.lip,
                        cornerRadius = 26.dp,
                        lipHeight = 6.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        onClick = { onOpenSubject(subject) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subject_tab_${subject.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = subjectClayIconRes(subject)),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(if (isWide) 84.dp else 74.dp)
                            )

                            Text(
                                text = subject.displayLabelFor(state.activeFase),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ClayGlassProgressBar(
                                    progress = progress,
                                    fillColor = palette.bar,
                                    trackColor = SurfaceWhite.copy(alpha = 0.65f),
                                    height = 10.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (total > 0) {
                                    Text(
                                        text = "$done/$total",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa.copy(alpha = 0.8f),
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
}

internal data class SubjectClayPalette(
    val fill: Color,
    val lip: Color,
    val bar: Color
)

internal fun subjectClayPalette(subject: SubjectKey): SubjectClayPalette = when (subject) {
    SubjectKey.MATEMATIKA -> SubjectClayPalette(ClaySkyTint, ClaySkyTintLip, ClaySkyBlue)
    SubjectKey.BINDONESIA -> SubjectClayPalette(ClayCoralTint, ClayCoralTintLip, ClayCoralPink)
    SubjectKey.IPAS -> SubjectClayPalette(ClayMintTint, ClayMintTintLip, ClayMintGreen)
    SubjectKey.PANCASILA -> SubjectClayPalette(ClaySunnyTint, ClaySunnyTintLip, ClaySunnyYellow)
    SubjectKey.BINGGRIS -> SubjectClayPalette(ClayLavenderTint, ClayLavenderTintLip, Color(0xFF9C7CE3))
    SubjectKey.SENI -> SubjectClayPalette(ClayPeachTint, ClayPeachTintLip, Color(0xFFF39C6B))
    SubjectKey.PAI -> SubjectClayPalette(ClayTealTint, ClayTealTintLip, Color(0xFF4FB0A6))
    SubjectKey.BARAB -> SubjectClayPalette(ClayAmberTint, ClayAmberTintLip, MarigoldAmber)
    SubjectKey.BAINA_YADAIK -> SubjectClayPalette(ClayMintTint, ClayMintTintLip, ForestTeal)
}

@androidx.annotation.DrawableRes
internal fun subjectClayIconRes(subject: SubjectKey): Int = when (subject) {
    SubjectKey.MATEMATIKA -> R.drawable.clay_subj_math
    SubjectKey.BINDONESIA -> R.drawable.clay_subj_bindo
    SubjectKey.IPAS -> R.drawable.clay_subj_ipas
    SubjectKey.PANCASILA -> R.drawable.clay_subj_pancasila
    SubjectKey.BINGGRIS -> R.drawable.clay_subj_eng
    SubjectKey.SENI -> R.drawable.clay_subj_seni
    SubjectKey.PAI -> R.drawable.clay_subj_pai
    SubjectKey.BARAB -> R.drawable.clay_subj_arab
    SubjectKey.BAINA_YADAIK -> R.drawable.clay_subj_baina
}

/**
 * ROOM 3: "Studio Belajar" — Clean 2x2 Puffy 3D Clay + Glass Tile Grid.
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
            .padding(horizontal = if (isWide) 28.dp else 14.dp, vertical = 14.dp)
            .testTag("room_studio"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Studio Belajar",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Text(
                    text = "Pilih kegiatan bermain dan belajar",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayCocoa.copy(alpha = 0.72f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp)
            ) {
                ClayGlassEntrance(delayMillis = 0, modifier = Modifier.weight(1f)) {
                    StudioBigTile(
                        title = "Kartu Hafalan",
                        description = "Balik kartu dan hafal cepat",
                        artworkRes = R.drawable.clay_studio_flashcards,
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        isWide = isWide,
                        tag = "open_flashcards_cta",
                        onClick = onOpenFlashcards,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ClayGlassEntrance(delayMillis = 60, modifier = Modifier.weight(1f)) {
                    StudioBigTile(
                        title = "Menulis & Hijaiyah",
                        description = "Tulis huruf dengan jari",
                        artworkRes = R.drawable.clay_studio_tracing,
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        isWide = isWide,
                        tag = "open_tracing_cta",
                        onClick = onOpenTracing,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp)
            ) {
                ClayGlassEntrance(delayMillis = 120, modifier = Modifier.weight(1f)) {
                    StudioBigTile(
                        title = "Eja & Rekam",
                        description = "Ucapkan kata dan dengar suaramu",
                        artworkRes = R.drawable.clay_studio_speaking,
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        isWide = isWide,
                        tag = "open_speaking_cta",
                        onClick = onOpenVoiceStudio,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ClayGlassEntrance(delayMillis = 180, modifier = Modifier.weight(1f)) {
                    StudioBigTile(
                        title = "Belajar Bareng",
                        description = "Main seru bersama Ayah Bunda",
                        artworkRes = R.drawable.clay_studio_coplay,
                        fillColor = ClayCoralTint,
                        lipColor = ClayCoralTintLip,
                        isWide = isWide,
                        tag = "open_coplay_cta",
                        onClick = onOpenCoPlay,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
    lipColor: Color,
    isWide: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = fillColor,
        lipColor = lipColor,
        cornerRadius = 28.dp,
        lipHeight = 7.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = if (isWide) 24.dp else 18.dp),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = if (isWide) 224.dp else 186.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = artworkRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (isWide) 108.dp else 84.dp)
            )
            Text(
                text = title,
                style = (if (isWide) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium).copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = ClayCocoa,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = ClayCocoa.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * ROOM 4: "Karyaku" — Clay + Glass 2-tab shelf: Papan Stiker + Stiker & Karya.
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
            .padding(horizontal = if (isWide) 28.dp else 14.dp, vertical = 14.dp)
            .testTag("room_mystuff"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Frosted clay-glass 2-tab switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clayGlassSurface(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = 999.dp,
                    lipHeight = 3.dp,
                    showGlossStripe = true
                )
                .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Papan Stiker", "Stiker & Karya").forEachIndexed { idx, label ->
                val active = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .then(
                            if (active) {
                                Modifier.clayGlassSurface(
                                    fillColor = ClayCocoa,
                                    lipColor = ClayCocoaLip,
                                    cornerRadius = 999.dp,
                                    lipHeight = 3.dp,
                                    showGlossStripe = true,
                                    rimColor = ClayGlassRimSoft
                                )
                            } else Modifier
                        )
                        .clip(CircleShape)
                        .clickable(role = Role.Tab) { tab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (active) SurfaceWhite else ClayCocoa,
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
                ClayGlassCard(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = 28.dp,
                    lipHeight = 7.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Illustrated scene preview with die-cut stickers
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isWide) 196.dp else 164.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(2.dp, ClayGlassRim, RoundedCornerShape(22.dp))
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
                                    .size(66.dp)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.st_lentera),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .size(58.dp)
                            )
                        }

                        Text(
                            text = "Papan Stiker Nusantara",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Hias pemandangan sawah, pantai, dan kelas dengan stiker Nusantara yang kamu kumpulkan!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClayCocoa.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                        ClayGlassPill(
                            text = "$unlockedStamps/$totalStamps Stiker Papan Terbuka",
                            fillColor = ClaySunnyTint,
                            lipColor = ClaySunnyTintLip,
                            textColor = ClayCocoa
                        )
                        ClayGlassButton(
                            text = "Buka Papan Stiker",
                            onClick = onOpenScrapbook,
                            fillColor = ClayCocoa,
                            lipColor = ClayCocoaLip,
                            textColor = SurfaceWhite,
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            height = 58.dp,
                            modifier = Modifier
                                .fillMaxWidth()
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
    @androidx.annotation.DrawableRes clayIconRes: Int? = null,
    lipColor: Color = ClayCardLip,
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
            fillColor = ClayCocoa,
            iconTint = SurfaceWhite,
            modifier = Modifier.testTag("subject_detail_back")
        )
        Row(
            modifier = Modifier
                .clayGlassSurface(
                    fillColor = accentColor,
                    lipColor = lipColor,
                    cornerRadius = 999.dp,
                    lipHeight = 3.dp
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (clayIconRes != null) {
                Image(
                    painter = painterResource(id = clayIconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = subjectTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = onAccentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
