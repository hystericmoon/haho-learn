package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MengajiCatalog
import com.example.data.ScrapbookCatalog
import com.example.data.SubjectKey
import com.example.data.SusunBatikPlayState
import com.example.ui.components.PlayTicketBadge
import com.example.data.model.CanvasStroke
import com.example.ui.HomeUiState
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassEntrance
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoIconButton
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.example.ui.components.kidStageColor
import com.example.ui.components.KidCrop
import com.example.ui.components.HahoKidLook
import com.example.ui.components.HahoKid
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.isReducedMotionEnabled
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralPink
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayGlassBar
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassRimSoft
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClayPeachTint
import com.example.ui.theme.ClayPeachTintLip
import com.example.ui.theme.ClaySkyBlue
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
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MarigoldAmber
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
    modifier: Modifier = Modifier,
    floatingTransparent: Boolean = false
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
            .then(if (floatingTransparent) Modifier else Modifier.background(ClayGlassBar))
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
                            rimColor = ClayGlassRim,
                            tappable = true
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
                    // On his stage colour: a white peci would vanish on the white pill.
                    HahoKid(
                        look = state.activeKidLook,
                        crop = KidCrop.HEAD,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(kidStageColor(state.activeKidLook.stage))
                            .padding(4.dp)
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
                        rimColor = ClayGlassRim,
                        tappable = true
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
                        rimColor = ClayGlassRim,
                        tappable = true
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
        if (!floatingTransparent) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ClayCardLip.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
internal fun SchoolbagSideRail(
    activeRoom: SchoolbagRoom,
    onSelectRoom: (SchoolbagRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxHeight()) {
        val compactRail = maxHeight < 460.dp
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .width(if (compactRail) 108.dp else 122.dp)
                    .fillMaxHeight()
                    .background(ClayGlassBar)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (compactRail) 6.dp else 8.dp,
                        vertical = if (compactRail) 8.dp else 14.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compactRail) 6.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_haho_glass),
                    contentDescription = "Haho Learn",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.width(if (compactRail) 66.dp else 88.dp)
                )
                SchoolbagRoom.entries.forEach { room ->
                    ClayNavTab(
                        room = room,
                        isActive = room == activeRoom,
                        compact = compactRail,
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
}

@Composable
internal fun SchoolbagBottomBar(
    activeRoom: SchoolbagRoom,
    onSelectRoom: (SchoolbagRoom) -> Unit,
    modifier: Modifier = Modifier,
    floatingDock: Boolean = false
) {
    if (floatingDock) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = ClayGlassWhite.copy(alpha = 0.90f),
                        lipColor = ClayCardLip.copy(alpha = 0.85f),
                        cornerRadius = 28.dp,
                        lipHeight = 4.dp,
                        showGlossStripe = true,
                        rimColor = ClayGlassRim
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
    } else {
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
 * ROOM 2: "Pelajaran" — Puffy 3D Clay + Glass Subject Grid matching approved tablet concept.
 */
@Composable
internal fun SubjectsGridRoom(
    state: HomeUiState,
    availableSubjects: List<SubjectKey>,
    isWide: Boolean,
    onOpenSubject: (SubjectKey) -> Unit,
    onOpenMengaji: () -> Unit = {},
    modifier: Modifier = Modifier,
    isPhoneLandscape: Boolean = false
) {
    val gridGap = when {
        isPhoneLandscape -> 10.dp
        isWide -> 16.dp
        else -> 12.dp
    }
    val tileIconSize = when {
        isPhoneLandscape -> 54.dp
        isWide -> 84.dp
        else -> 74.dp
    }
    val tilePadding = if (isPhoneLandscape) 10.dp else 14.dp
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = when {
                    isPhoneLandscape -> 16.dp
                    isWide -> 28.dp
                    else -> 14.dp
                },
                vertical = if (isPhoneLandscape) 8.dp else 14.dp
            )
            .testTag("room_subjects"),
        verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 8.dp else 14.dp)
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
                    style = (if (isPhoneLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                        .copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                if (!isPhoneLandscape) {
                    Text(
                        text = if (isWide) "Pilih pelajaran yang mau dipelajari" else "Pilih pelajaranmu",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            val subjectTileCount = availableSubjects.size + if (state.mengajiEnabled) 1 else 0
            ClayGlassPill(
                text = "Kelas ${state.selectedKelas} · $subjectTileCount Pelajaran",
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                textColor = ClayCocoa
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isWide || isPhoneLandscape) 4 else 2),
            verticalArrangement = Arrangement.spacedBy(gridGap),
            horizontalArrangement = Arrangement.spacedBy(gridGap),
            contentPadding = PaddingValues(bottom = if (isPhoneLandscape) 12.dp else 20.dp),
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
                        cornerRadius = if (isPhoneLandscape) 20.dp else 26.dp,
                        lipHeight = if (isPhoneLandscape) 4.dp else 6.dp,
                        contentPadding = PaddingValues(horizontal = tilePadding, vertical = tilePadding),
                        onClick = { onOpenSubject(subject) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subject_tab_${subject.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 5.dp else 8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = subjectClayIconRes(subject)),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(tileIconSize)
                            )

                            Text(
                                text = subject.displayLabelFor(state.activeFase),
                                style = (if (isPhoneLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                                    .copy(fontWeight = FontWeight.ExtraBold),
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
                                    height = if (isPhoneLandscape) 8.dp else 10.dp,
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

            if (state.mengajiEnabled) {
                item(key = "belajar_mengaji") {
                    val context = LocalContext.current
                    val mengajiPageIds = remember(context) {
                        MengajiCatalog.loadAllPages(context).map { it.id }.toSet()
                    }
                    val totalMengajiPages = mengajiPageIds.size.coerceAtLeast(1)
                    val donePages = state.mengajiPassedPageIds.count { it in mengajiPageIds }.coerceAtMost(totalMengajiPages)
                    val progress = donePages.toFloat() / totalMengajiPages
                    ClayGlassEntrance(delayMillis = (availableSubjects.size * 35).coerceAtMost(240)) {
                        ClayGlassCard(
                            fillColor = ClayMintTint,
                            lipColor = ClaySunnyLip,
                            cornerRadius = if (isPhoneLandscape) 20.dp else 26.dp,
                            lipHeight = if (isPhoneLandscape) 4.dp else 6.dp,
                            contentPadding = PaddingValues(horizontal = tilePadding, vertical = tilePadding),
                            onClick = onOpenMengaji,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subject_tab_mengaji")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 5.dp else 8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.clay_subj_mengaji),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(tileIconSize)
                                )

                                Text(
                                    text = "Belajar Mengaji",
                                    style = (if (isPhoneLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                                        .copy(fontWeight = FontWeight.ExtraBold),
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
                                        fillColor = ForestTeal,
                                        trackColor = SurfaceWhite.copy(alpha = 0.65f),
                                        height = if (isPhoneLandscape) 8.dp else 10.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$donePages/$totalMengajiPages",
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
    SubjectKey.BJEPANG -> SubjectClayPalette(
        com.example.ui.theme.ClaySakuraTint,
        com.example.ui.theme.ClaySakuraTintLip,
        com.example.ui.theme.ClaySakuraAccent
    )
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
    SubjectKey.BJEPANG -> R.drawable.clay_subj_jepang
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
    onOpenSusunBatik: () -> Unit = {},
    onOpenCongklak: () -> Unit = {},
    onOpenEngklek: () -> Unit = {},
    onOpenLayangan: () -> Unit = {},
    onOpenDamdaman: () -> Unit = {},
    onOpenKelereng: () -> Unit = {},
    onOpenBolaBekel: () -> Unit = {},
    modifier: Modifier = Modifier,
    isPhoneLandscape: Boolean = false,
    susunBatik: SusunBatikPlayState = SusunBatikPlayState(),
    congklak: SusunBatikPlayState = SusunBatikPlayState(),
    engklek: SusunBatikPlayState = SusunBatikPlayState(),
    layangan: SusunBatikPlayState = SusunBatikPlayState(),
    damdaman: SusunBatikPlayState = SusunBatikPlayState(),
    kelereng: SusunBatikPlayState = SusunBatikPlayState(),
    bolaBekel: SusunBatikPlayState = SusunBatikPlayState(),
    readStoryCount: Int = 0,
    onOpenStoryCorner: () -> Unit = {}
) {
    var viewingGamesFolder by rememberSaveable { mutableStateOf(false) }

    val enabledGames = remember(susunBatik, congklak, engklek, layangan, damdaman, kelereng, bolaBekel) {
        buildList {
            if (susunBatik.enabled) add(R.drawable.batik_tile_kawung to susunBatik)
            if (congklak.enabled) add(R.drawable.cgk_tile to congklak)
            if (engklek.enabled) add(R.drawable.egk_tile to engklek)
            if (layangan.enabled) add(R.drawable.lyg_tile to layangan)
            if (damdaman.enabled) add(R.drawable.dmd_tile to damdaman)
            if (kelereng.enabled) add(R.drawable.klr_tile to kelereng)
            if (bolaBekel.enabled) add(R.drawable.bkl_tile to bolaBekel)
        }
    }
    val enabledGamesCount = enabledGames.size
    val folderBadgeState = remember(enabledGames) {
        val sample = enabledGames.firstOrNull()?.second ?: SusunBatikPlayState(enabled = false)
        sample.copy(
            enabled = enabledGamesCount > 0,
            inProgress = enabledGames.any { it.second.inProgress },
            freePlay = enabledGames.any { it.second.freePlay }
        )
    }

    LaunchedEffect(enabledGamesCount) {
        if (enabledGamesCount == 0 && viewingGamesFolder) {
            viewingGamesFolder = false
        }
    }

    BackHandler(enabled = viewingGamesFolder) {
        viewingGamesFolder = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = when {
                    isPhoneLandscape -> 16.dp
                    isWide -> 28.dp
                    else -> 14.dp
                },
                vertical = if (isPhoneLandscape) 8.dp else 14.dp
            )
            .testTag("room_studio"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isPhoneLandscape) 960.dp else 880.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(
                when {
                    isPhoneLandscape -> 10.dp
                    isWide -> 16.dp
                    else -> 12.dp
                }
            )
        ) {
            if (viewingGamesFolder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayGlassCard(
                        fillColor = SurfaceWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 24.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(0.dp),
                        onClick = { viewingGamesFolder = false },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("games_folder_back_btn")
                            .semantics { contentDescription = "Kembali" }
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = ClayCocoa,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Permainan Tradisional",
                            style = (if (isPhoneLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                                .copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isPhoneLandscape) {
                            Text(
                                text = "$enabledGamesCount permainan seru Nusantara",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClayCocoa.copy(alpha = 0.72f)
                            )
                        }
                    }
                    PlayTicketBadge(folderBadgeState, tag = "games_folder_header_badge")
                }

                if (isPhoneLandscape) {
                    val compactGameTiles = buildList<@Composable (Modifier) -> Unit> {
                        if (susunBatik.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 0, modifier = mod) {
                                StudioBigTile(
                                    title = "Susun Batik",
                                    description = "Susun ubin jadi kain",
                                    artworkRes = R.drawable.batik_tile_kawung,
                                    fillColor = Color(0xFFFFF1DC),
                                    lipColor = Color(0xFFE7CAA0),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(susunBatik, tag = "susun_batik_badge") },
                                    tag = "open_susun_batik_cta",
                                    onClick = onOpenSusunBatik,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (congklak.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 40, modifier = mod) {
                                StudioBigTile(
                                    title = "Congklak",
                                    description = "Kumpulkan biji terbanyak",
                                    artworkRes = R.drawable.cgk_tile,
                                    fillColor = Color(0xFFF6E7D4),
                                    lipColor = Color(0xFFD8B894),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(congklak, tag = "congklak_badge") },
                                    tag = "open_congklak_cta",
                                    onClick = onOpenCongklak,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (engklek.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 80, modifier = mod) {
                                StudioBigTile(
                                    title = "Engklek",
                                    description = "Lempar gaco, lalu lompat",
                                    artworkRes = R.drawable.egk_tile,
                                    fillColor = Color(0xFFF4E6D6),
                                    lipColor = Color(0xFFD4B598),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(engklek, tag = "engklek_badge") },
                                    tag = "open_engklek_cta",
                                    onClick = onOpenEngklek,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (layangan.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 120, modifier = mod) {
                                StudioBigTile(
                                    title = "Layangan",
                                    description = "Tarik benang, naik ke awan",
                                    artworkRes = R.drawable.lyg_tile,
                                    fillColor = Color(0xFFE1F1FB),
                                    lipColor = Color(0xFFA8CBE0),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(layangan, tag = "layangan_badge") },
                                    tag = "open_layangan_cta",
                                    onClick = onOpenLayangan,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (damdaman.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 160, modifier = mod) {
                                StudioBigTile(
                                    title = "Dam-daman",
                                    description = "Lompati bidak di papan kayu",
                                    artworkRes = R.drawable.dmd_tile,
                                    fillColor = Color(0xFFE9F0E6),
                                    lipColor = Color(0xFFB3C7AE),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(damdaman, tag = "damdaman_badge") },
                                    tag = "open_damdaman_cta",
                                    onClick = onOpenDamdaman,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (kelereng.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 200, modifier = mod) {
                                StudioBigTile(
                                    title = "Kelereng",
                                    description = "Sentil gaco, keluarkan kelereng",
                                    artworkRes = R.drawable.klr_tile,
                                    fillColor = Color(0xFFE6F3F2),
                                    lipColor = Color(0xFFA7CFCB),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(kelereng, tag = "kelereng_badge") },
                                    tag = "open_kelereng_cta",
                                    onClick = onOpenKelereng,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (bolaBekel.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 240, modifier = mod) {
                                StudioBigTile(
                                    title = "Bola Bekel",
                                    description = "Pantulkan bola, ambil bijinya",
                                    artworkRes = R.drawable.bkl_tile,
                                    fillColor = Color(0xFFFBECE4),
                                    lipColor = Color(0xFFD9B29E),
                                    isWide = false,
                                    compact = true,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(bolaBekel, tag = "bola_bekel_badge") },
                                    tag = "open_bola_bekel_cta",
                                    onClick = onOpenBolaBekel,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    compactGameTiles.chunked(4).forEach { rowTiles ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { render -> render(Modifier.weight(1f).fillMaxHeight()) }
                            if (rowTiles.size < 4) {
                                Spacer(Modifier.weight((4 - rowTiles.size).toFloat()))
                            }
                        }
                    }
                } else {
                    val gameTiles = buildList<@Composable (Modifier) -> Unit> {
                        if (susunBatik.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 0, modifier = mod) {
                                StudioBigTile(
                                    title = "Susun Batik",
                                    description = "Susun ubin jadi kain",
                                    artworkRes = R.drawable.batik_tile_kawung,
                                    fillColor = Color(0xFFFFF1DC),
                                    lipColor = Color(0xFFE7CAA0),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(susunBatik, tag = "susun_batik_badge") },
                                    tag = "open_susun_batik_cta",
                                    onClick = onOpenSusunBatik,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (congklak.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 40, modifier = mod) {
                                StudioBigTile(
                                    title = "Congklak",
                                    description = "Kumpulkan biji terbanyak",
                                    artworkRes = R.drawable.cgk_tile,
                                    fillColor = Color(0xFFF6E7D4),
                                    lipColor = Color(0xFFD8B894),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(congklak, tag = "congklak_badge") },
                                    tag = "open_congklak_cta",
                                    onClick = onOpenCongklak,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (engklek.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 80, modifier = mod) {
                                StudioBigTile(
                                    title = "Engklek",
                                    description = "Lempar gaco, lalu lompat",
                                    artworkRes = R.drawable.egk_tile,
                                    fillColor = Color(0xFFF4E6D6),
                                    lipColor = Color(0xFFD4B598),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(engklek, tag = "engklek_badge") },
                                    tag = "open_engklek_cta",
                                    onClick = onOpenEngklek,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (layangan.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 120, modifier = mod) {
                                StudioBigTile(
                                    title = "Layangan",
                                    description = "Tarik benang, naik ke awan",
                                    artworkRes = R.drawable.lyg_tile,
                                    fillColor = Color(0xFFE1F1FB),
                                    lipColor = Color(0xFFA8CBE0),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(layangan, tag = "layangan_badge") },
                                    tag = "open_layangan_cta",
                                    onClick = onOpenLayangan,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (damdaman.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 160, modifier = mod) {
                                StudioBigTile(
                                    title = "Dam-daman",
                                    description = "Lompati bidak di papan kayu",
                                    artworkRes = R.drawable.dmd_tile,
                                    fillColor = Color(0xFFE9F0E6),
                                    lipColor = Color(0xFFB3C7AE),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(damdaman, tag = "damdaman_badge") },
                                    tag = "open_damdaman_cta",
                                    onClick = onOpenDamdaman,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (kelereng.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 200, modifier = mod) {
                                StudioBigTile(
                                    title = "Kelereng",
                                    description = "Sentil gaco, keluarkan kelereng",
                                    artworkRes = R.drawable.klr_tile,
                                    fillColor = Color(0xFFE6F3F2),
                                    lipColor = Color(0xFFA7CFCB),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(kelereng, tag = "kelereng_badge") },
                                    tag = "open_kelereng_cta",
                                    onClick = onOpenKelereng,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (bolaBekel.enabled) add { mod ->
                            ClayGlassEntrance(delayMillis = 240, modifier = mod) {
                                StudioBigTile(
                                    title = "Bola Bekel",
                                    description = "Pantulkan bola, ambil bijinya",
                                    artworkRes = R.drawable.bkl_tile,
                                    fillColor = Color(0xFFFBECE4),
                                    lipColor = Color(0xFFD9B29E),
                                    isWide = isWide,
                                    roundedArtwork = true,
                                    badge = { PlayTicketBadge(bolaBekel, tag = "bola_bekel_badge") },
                                    tag = "open_bola_bekel_cta",
                                    onClick = onOpenBolaBekel,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    gameTiles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp)
                        ) {
                            pair.forEach { render -> render(Modifier.weight(1f).fillMaxHeight()) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Studio Belajar",
                        style = (if (isPhoneLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                            .copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    if (!isPhoneLandscape) {
                        Text(
                            text = "Pilih kegiatan bermain dan belajar",
                            style = MaterialTheme.typography.bodySmall,
                            color = ClayCocoa.copy(alpha = 0.72f)
                        )
                    }
                }

                if (isPhoneLandscape) {
                    StoryCornerBannerCard(
                        readCount = readStoryCount,
                        onClick = onOpenStoryCorner
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClayGlassEntrance(delayMillis = 0, modifier = Modifier.weight(1f)) {
                            StudioBigTile(
                                title = "Kartu Hafalan",
                                description = "Balik kartu & hafal",
                                artworkRes = R.drawable.clay_studio_flashcards,
                                fillColor = ClaySkyTint,
                                lipColor = ClaySkyTintLip,
                                isWide = false,
                                compact = true,
                                tag = "open_flashcards_cta",
                                onClick = onOpenFlashcards,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ClayGlassEntrance(delayMillis = 50, modifier = Modifier.weight(1f)) {
                            StudioBigTile(
                                title = "Menulis & Hijaiyah",
                                description = "Tulis dengan jari",
                                artworkRes = R.drawable.clay_studio_tracing,
                                fillColor = ClaySunnyTint,
                                lipColor = ClaySunnyTintLip,
                                isWide = false,
                                compact = true,
                                tag = "open_tracing_cta",
                                onClick = onOpenTracing,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ClayGlassEntrance(delayMillis = 100, modifier = Modifier.weight(1f)) {
                            StudioBigTile(
                                title = "Eja & Rekam",
                                description = "Ucapkan & rekam",
                                artworkRes = R.drawable.clay_studio_speaking,
                                fillColor = ClayMintTint,
                                lipColor = ClayMintTintLip,
                                isWide = false,
                                compact = true,
                                tag = "open_speaking_cta",
                                onClick = onOpenVoiceStudio,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ClayGlassEntrance(delayMillis = 150, modifier = Modifier.weight(1f)) {
                            StudioBigTile(
                                title = "Belajar Bareng",
                                description = "Main bersama Bunda",
                                artworkRes = R.drawable.clay_studio_coplay,
                                fillColor = ClayCoralTint,
                                lipColor = ClayCoralTintLip,
                                isWide = false,
                                compact = true,
                                tag = "open_coplay_cta",
                                onClick = onOpenCoPlay,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    StoryCornerBannerCard(
                        readCount = readStoryCount,
                        onClick = onOpenStoryCorner
                    )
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

                if (enabledGamesCount > 0) {
                    val previewIcons = enabledGames.take(4).map { it.first }
                    ClayGlassEntrance(delayMillis = 220, modifier = Modifier.fillMaxWidth()) {
                        ClayGlassCard(
                            fillColor = Color(0xFFFFF4E3),
                            lipColor = Color(0xFFE0C39B),
                            cornerRadius = if (isPhoneLandscape) 22.dp else 28.dp,
                            lipHeight = if (isPhoneLandscape) 5.dp else 6.dp,
                            contentPadding = PaddingValues(
                                horizontal = if (isPhoneLandscape) 14.dp else 18.dp,
                                vertical = if (isPhoneLandscape) 12.dp else 16.dp
                            ),
                            onClick = { viewingGamesFolder = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (isPhoneLandscape) 86.dp else 104.dp)
                                .testTag("studio_games_folder_cta")
                        ) {
                            val renderThumbCollage: @Composable () -> Unit = {
                                val thumbSize = if (isPhoneLandscape) 28.dp else 34.dp
                                val thumbShape = RoundedCornerShape(if (isPhoneLandscape) 8.dp else 10.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        previewIcons.getOrNull(0)?.let { res ->
                                            Image(
                                                painter = painterResource(res),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(thumbSize).clip(thumbShape)
                                            )
                                        }
                                        previewIcons.getOrNull(1)?.let { res ->
                                            Image(
                                                painter = painterResource(res),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(thumbSize).clip(thumbShape)
                                            )
                                        }
                                    }
                                    if (previewIcons.size > 2) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            previewIcons.getOrNull(2)?.let { res ->
                                                Image(
                                                    painter = painterResource(res),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(thumbSize).clip(thumbShape)
                                                )
                                            }
                                            previewIcons.getOrNull(3)?.let { res ->
                                                Image(
                                                    painter = painterResource(res),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(thumbSize).clip(thumbShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val renderOpenPill: @Composable () -> Unit = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(ClaySunnyTint)
                                        .border(1.dp, ClaySunnyTintLip, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Buka",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa
                                    )
                                }
                            }
                            if (!isWide && !isPhoneLandscape) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        renderThumbCollage()
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Permainan Tradisional",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = ClayCocoa,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$enabledGamesCount permainan seru",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ClayCocoa.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PlayTicketBadge(folderBadgeState, tag = "games_folder_badge")
                                        renderOpenPill()
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 12.dp else 16.dp)
                                ) {
                                    renderThumbCollage()
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Permainan Tradisional",
                                            style = (if (isPhoneLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                                .copy(fontWeight = FontWeight.ExtraBold),
                                            color = ClayCocoa,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$enabledGamesCount permainan seru",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ClayCocoa.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        PlayTicketBadge(folderBadgeState, tag = "games_folder_badge")
                                    }
                                    renderOpenPill()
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
private fun StudioBigTile(
    title: String,
    description: String,
    @androidx.annotation.DrawableRes artworkRes: Int,
    fillColor: Color,
    lipColor: Color,
    isWide: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    roundedArtwork: Boolean = false,
    badge: (@Composable () -> Unit)? = null
) {
    ClayGlassCard(
        fillColor = fillColor,
        lipColor = lipColor,
        cornerRadius = if (compact) 22.dp else 28.dp,
        lipHeight = if (compact) 5.dp else 7.dp,
        contentPadding = PaddingValues(
            horizontal = if (compact) 10.dp else 16.dp,
            vertical = when {
                compact -> 14.dp
                isWide -> 24.dp
                else -> 18.dp
            }
        ),
        onClick = onClick,
        modifier = modifier
            .heightIn(
                min = when {
                    compact -> 176.dp
                    isWide -> 224.dp
                    else -> 186.dp
                }
            )
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            val artShape = RoundedCornerShape(if (compact) 16.dp else 22.dp)
            Image(
                painter = painterResource(id = artworkRes),
                contentDescription = null,
                contentScale = if (roundedArtwork) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .size(
                        when {
                            compact -> 64.dp
                            isWide -> 108.dp
                            else -> 84.dp
                        }
                    )
                    .then(
                        if (roundedArtwork) {
                            Modifier
                                .clip(artShape)
                                .border(1.dp, ClayCocoa.copy(alpha = 0.08f), artShape)
                        } else {
                            Modifier
                        }
                    )
            )
            Text(
                text = title,
                style = (when {
                    compact -> MaterialTheme.typography.titleSmall
                    isWide -> MaterialTheme.typography.titleLarge
                    else -> MaterialTheme.typography.titleMedium
                }).copy(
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
            if (badge != null) {
                Spacer(Modifier.weight(1f))
                badge()
            }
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
    modifier: Modifier = Modifier,
    isPhoneLandscape: Boolean = false,
    onOpenKidStudio: (() -> Unit)? = null
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val unlockedStamps = ScrapbookCatalog.unlockedStamps(state.totalStars).size
    val totalStamps = ScrapbookCatalog.stamps.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = when {
                    isPhoneLandscape -> 16.dp
                    isWide -> 28.dp
                    else -> 14.dp
                },
                vertical = if (isPhoneLandscape) 8.dp else 14.dp
            )
            .testTag("room_mystuff"),
        verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 10.dp else 14.dp)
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
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isPhoneLandscape) 8.dp else 12.dp)
              ) {
                if (onOpenKidStudio != null) {
                    KidStudioCard(
                        look = state.activeKidLook,
                        compact = isPhoneLandscape,
                        onClick = onOpenKidStudio,
                        modifier = Modifier
                            .widthIn(max = if (isPhoneLandscape) 820.dp else 680.dp)
                            .fillMaxWidth()
                    )
                }
                ClayGlassCard(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = if (isPhoneLandscape) 24.dp else 28.dp,
                    lipHeight = if (isPhoneLandscape) 5.dp else 7.dp,
                    contentPadding = PaddingValues(if (isPhoneLandscape) 14.dp else 18.dp),
                    modifier = Modifier
                        .widthIn(max = if (isPhoneLandscape) 820.dp else 680.dp)
                        .fillMaxWidth()
                ) {
                    val scenePreview: @Composable (Modifier) -> Unit = { boxMod ->
                        Box(
                            modifier = boxMod
                                .clip(RoundedCornerShape(20.dp))
                                .border(2.dp, ClayGlassRim, RoundedCornerShape(20.dp))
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
                                    .padding(10.dp)
                                    .size(if (isPhoneLandscape) 52.dp else 66.dp)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.st_lentera),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(if (isPhoneLandscape) 46.dp else 58.dp)
                            )
                        }
                    }

                    if (isPhoneLandscape) {
                        // Under the studio card there is only room for a lower board without its blurb.
                        val underStudioCard = onOpenKidStudio != null
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            scenePreview(
                                Modifier
                                    .weight(0.46f)
                                    .height(if (underStudioCard) 128.dp else 168.dp)
                            )
                            Column(
                                modifier = Modifier.weight(0.54f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Papan Stiker Nusantara",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                                if (!underStudioCard) {
                                    Text(
                                        text = "Hias pemandangan sawah, pantai, dan kelas dengan stiker Nusantara yang kamu kumpulkan!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ClayCocoa.copy(alpha = 0.78f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                                    height = 48.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_scrapbook_cta")
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            scenePreview(
                                Modifier
                                    .fillMaxWidth()
                                    // Shorter on a tablet under the studio card, so the button stays in view.
                                    .height(
                                        when {
                                            !isWide -> 164.dp
                                            onOpenKidStudio != null -> 140.dp
                                            else -> 196.dp
                                        }
                                    )
                            )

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

/** The way into "Ganti Seragam" from "Karyaku": the whole compact card is one button. */
@Composable
private fun KidStudioCard(
    look: HahoKidLook,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(if (compact) 8.dp else 12.dp),
        onClick = onClick,
        modifier = modifier.testTag("open_kid_studio_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 64.dp else 84.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(kidStageColor(look.stage))
                    .padding(4.dp)
            ) {
                HahoKid(look = look, modifier = Modifier.fillMaxSize())
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Ganti Seragam",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Text(
                    text = "Pilih baju, syal, dan gayanya!",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ClayCocoa,
                modifier = Modifier.size(32.dp)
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
