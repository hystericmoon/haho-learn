package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoKid
import com.example.ui.components.HahoKidLook
import com.example.ui.components.HahoLayout
import com.example.ui.components.HahoTabletTypography
import com.example.ui.components.KidCrop
import com.example.ui.components.KidItem
import com.example.ui.components.KidOutfit
import com.example.ui.components.KidPose
import com.example.ui.components.KidScarfColor
import com.example.ui.components.KidScarfPattern
import com.example.ui.components.KidStage
import com.example.ui.components.hahoLayout
import com.example.ui.components.isPhoneLandscape
import com.example.ui.components.isReducedMotionEnabled
import com.example.ui.components.kidStageColor
import com.example.ui.components.SoftTapEdge
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.SurfaceWhite

private const val UNDO_LIMIT = 20
private const val STAGE_SHARE_PORTRAIT = 0.38f
private const val STAGE_SHARE_LANDSCAPE = 0.42f

private val StageMinHeight = 200.dp
private val TileMinWidthTablet = 132.dp
private val TileMinWidthPhoneLandscape = 104.dp
private val TabRowLayoutMinWidth = 96.dp
private val GridGap = 8.dp
private val TwoRowWideFrom = 640.dp

private enum class StudioTab(val id: String, val label: String, val icon: ImageVector) {
    OUTFIT("baju", "Baju", Icons.Rounded.Checkroom),
    SCARF("syal", "Syal", Icons.Rounded.Waves),
    ITEM("pegang", "Pegang", Icons.Rounded.Edit),
    POSE("gaya", "Gaya", Icons.Rounded.AccessibilityNew),
    STAGE("latar", "Latar", Icons.Rounded.Palette)
}

/** One tile: [look] is this child's look with only this option applied, so the tile is a live preview. */
private class StudioOption(
    val id: String,
    val label: String,
    val look: HahoKidLook,
    val crop: KidCrop,
    val picked: Boolean
)

private class StudioGroup(val id: String, val title: String?, val options: List<StudioOption>)

private fun groupsFor(tab: StudioTab, look: HahoKidLook): List<StudioGroup> = when (tab) {
    StudioTab.OUTFIT -> listOf(
        StudioGroup("baju", null, KidOutfit.entries.map {
            StudioOption(it.id, it.label, look.copy(outfit = it), KidCrop.FULL, look.outfit == it)
        })
    )
    StudioTab.SCARF -> listOf(
        StudioGroup("warna", "Warna", KidScarfColor.entries.map {
            StudioOption(it.id, it.label, look.copy(scarfColor = it), KidCrop.SCARF, look.scarfColor == it)
        }),
        StudioGroup("motif", "Motif", KidScarfPattern.entries.map {
            StudioOption(it.id, it.label, look.copy(scarfPattern = it), KidCrop.SCARF, look.scarfPattern == it)
        })
    )
    StudioTab.ITEM -> listOf(
        StudioGroup("pegang", null, KidItem.entries.map {
            StudioOption(it.id, it.label, look.holding(it), KidCrop.HAND, look.item == it)
        })
    )
    StudioTab.POSE -> listOf(
        StudioGroup("gaya", null, KidPose.entries.map {
            StudioOption(it.id, it.label, look.copy(pose = it), KidCrop.FULL, look.pose == it)
        })
    )
    StudioTab.STAGE -> listOf(
        StudioGroup("latar", null, KidStage.entries.map {
            StudioOption(it.id, it.label, look.copy(stage = it), KidCrop.FULL, look.stage == it)
        })
    )
}

/**
 * "Ganti Seragam": a child dresses the Haho boy. Every pick is applied and saved at once, so leaving
 * never needs an "are you sure", and each tile says its name for children who cannot read yet.
 */
@Composable
fun KidStudioScreen(
    look: HahoKidLook,
    childName: String,
    onLookChange: (HahoKidLook) -> Unit,
    onSpeak: (String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val haptic = LocalHapticFeedback.current
    // Encoded looks, newest last. Kept per child and only while the studio is open.
    var history by rememberSaveable(childName) { mutableStateOf(listOf<String>()) }
    var tabIndex by rememberSaveable { mutableStateOf(0) }
    val tab = StudioTab.entries[tabIndex]

    fun apply(next: HahoKidLook) {
        if (next == look) return
        history = (history + look.encode()).takeLast(UNDO_LIMIT)
        onLookChange(next)
    }

    fun undo() {
        val previous = history.lastOrNull() ?: return
        history = history.dropLast(1)
        onLookChange(HahoKidLook.decode(previous))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("kid_studio")
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val landscape = maxWidth > maxHeight
        val stageHeight = maxOf(StageMinHeight, maxHeight * STAGE_SHARE_PORTRAIT)

        HahoTabletTypography(layout) {
            val header: @Composable () -> Unit = {
                StudioHeader(
                    canUndo = history.isNotEmpty(),
                    compact = phoneLandscape,
                    onUndo = ::undo,
                    onExit = onExit
                )
            }
            val stage: @Composable (Modifier) -> Unit = { stageModifier ->
                StudioStage(
                    look = look,
                    onShuffle = { apply(HahoKidLook.shuffled(look)) },
                    modifier = stageModifier
                )
            }
            val tabs: @Composable () -> Unit = {
                StudioTabs(
                    selected = tab,
                    iconBeside = phoneLandscape,
                    onSelect = {
                        tabIndex = it.ordinal
                        onSpeak(it.label)
                    }
                )
            }
            val options: @Composable (Modifier) -> Unit = { gridModifier ->
                // A new tab starts at the top.
                key(tab) {
                    StudioOptions(
                        groups = groupsFor(tab, look),
                        layout = layout,
                        phoneLandscape = phoneLandscape,
                        onPick = { option ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            apply(option.look)
                            onSpeak(option.label)
                        },
                        modifier = gridModifier
                    )
                }
            }
            val doneButton: @Composable () -> Unit = {
                ClayGlassButton(
                    text = "Selesai",
                    onClick = onExit,
                    fillColor = ClayCocoa,
                    lipColor = ClayCocoaLip,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.Rounded.Check,
                    height = if (phoneLandscape) HahoTokens.TouchTargetMin else 56.dp,
                    contentPadding = PaddingValuesCompact,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (phoneLandscape) 4.dp else 8.dp)
                        .testTag("kid_studio_done")
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                header()
                if (landscape) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        stage(
                            Modifier
                                .weight(STAGE_SHARE_LANDSCAPE)
                                .fillMaxHeight()
                                .padding(start = 12.dp, end = 4.dp, bottom = 8.dp)
                        )
                        Column(modifier = Modifier.weight(1f - STAGE_SHARE_LANDSCAPE).fillMaxHeight()) {
                            tabs()
                            options(Modifier.weight(1f).fillMaxWidth())
                            doneButton()
                        }
                    }
                } else {
                    stage(
                        Modifier
                            .fillMaxWidth()
                            .height(stageHeight)
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                    )
                    tabs()
                    options(Modifier.weight(1f).fillMaxWidth())
                    doneButton()
                }
            }
        }
    }
}

private val PaddingValuesCompact =
    androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp)

@Composable
private fun StudioHeader(canUndo: Boolean, compact: Boolean, onUndo: () -> Unit, onExit: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Kembali",
            onClick = onExit,
            iconTint = ClayCocoa,
            modifier = Modifier.testTag("kid_studio_back")
        )
        Text(
            text = "Ganti Seragam",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            contentDescription = "Urungkan",
            onClick = onUndo,
            enabled = canUndo,
            iconTint = ClayCocoa,
            modifier = Modifier.testTag("kid_studio_undo")
        )
    }
}

@Composable
private fun StudioStage(look: HahoKidLook, onShuffle: () -> Unit, modifier: Modifier = Modifier) {
    // A short bounce when the look changes, never on first show and never with reduced motion.
    val reducedMotion = isReducedMotionEnabled()
    val scale = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(look) }
    LaunchedEffect(look) {
        if (look != shown) {
            shown = look
            if (!reducedMotion) {
                scale.snapTo(0.92f)
                scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
            }
        }
    }
    val description = "Haho, baju ${look.outfit.label}, syal ${look.scarfColor.label}, " +
        "gaya ${look.pose.label}"

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(kidStageColor(look.stage))
                .border(2.dp, ClayGlassRim, RoundedCornerShape(28.dp))
                .testTag("kid_studio_stage")
        ) {
            HahoKid(
                look = look,
                contentDesc = description,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 40.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
            ClayGlassPill(
                text = look.pose.label,
                fillColor = SurfaceWhite,
                textColor = ClayCocoa,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .testTag("kid_pose_pill")
            )
            ClayGlassButton(
                text = "Acak",
                onClick = onShuffle,
                fillColor = SurfaceWhite,
                lipColor = ClayCardLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.Casino,
                height = HahoTokens.TouchTargetMin,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .testTag("kid_studio_shuffle")
            )
        }
    }
}

@Composable
private fun StudioTabs(selected: StudioTab, iconBeside: Boolean, onSelect: (StudioTab) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
    ) {
        val beside = iconBeside && (maxWidth / StudioTab.entries.size) >= TabRowLayoutMinWidth
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioTab.entries.forEach { tab ->
                val active = tab == selected
                val content = if (active) SurfaceWhite else ClayCocoa
                val shape = RoundedCornerShape(18.dp)
                val tabModifier = Modifier
                    .weight(1f)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .clip(shape)
                    .background(if (active) ClayCocoa else SurfaceWhite)
                    .border(HahoTokens.OutlineThin, if (active) ClayCocoa else SoftTapEdge, shape)
                    .selectable(selected = active, role = Role.Tab) { onSelect(tab) }
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                    .testTag("kid_tab_${tab.id}")
                val label: @Composable (Modifier) -> Unit = { labelModifier ->
                    WholeWordText(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            letterSpacing = 0.sp
                        ),
                        color = content,
                        modifier = labelModifier
                    )
                }
                val icon: @Composable () -> Unit = {
                    Icon(tab.icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
                }
                if (beside) {
                    Row(
                        modifier = tabModifier,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        icon()
                        Spacer(Modifier.size(6.dp))
                        label(Modifier.weight(1f, fill = false))
                    }
                } else {
                    Column(
                        modifier = tabModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        icon()
                        label(Modifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioOptions(
    groups: List<StudioGroup>,
    layout: HahoLayout,
    phoneLandscape: Boolean,
    onPick: (StudioOption) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val inner = maxWidth - 20.dp
        fun fitting(minWidth: Dp) = ((inner + GridGap) / (minWidth + GridGap)).toInt().coerceAtLeast(3)
        // Up to six options fill a tablet as two rows of three, instead of leaving one alone on a row.
        val twoRows = layout != HahoLayout.COMPACT && !phoneLandscape && groups.all { it.options.size <= 6 }
        val tileRatio = if (twoRows && maxWidth > TwoRowWideFrom) 1.6f else 1f
        val columns = when {
            twoRows -> 3
            phoneLandscape -> fitting(TileMinWidthPhoneLandscape)
            layout != HahoLayout.COMPACT -> fitting(TileMinWidthTablet)
            else -> 3
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("kid_option_grid"),
            verticalArrangement = Arrangement.spacedBy(GridGap)
        ) {
            groups.forEach { group ->
                if (group.title != null) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(GridGap)
                ) {
                    group.options.chunked(columns).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(GridGap)
                        ) {
                            row.forEach { option ->
                                StudioTile(
                                    groupId = group.id,
                                    option = option,
                                    ratio = tileRatio,
                                    onClick = { onPick(option) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTile(
    groupId: String,
    option: StudioOption,
    ratio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(selected = option.picked, role = Role.RadioButton, onClick = onClick)
            .testTag("kid_tile_${groupId}_${option.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(shape)
                .background(kidStageColor(option.look.stage))
                .border(
                    width = if (option.picked) 5.dp else 2.dp,
                    color = if (option.picked) ClayCocoa else SoftTapEdge,
                    shape = shape
                )
                // A light line inside the dark ring, so the pick also shows on the night background.
                .then(
                    if (option.picked) {
                        Modifier.padding(5.dp).border(2.dp, SurfaceWhite, RoundedCornerShape(15.dp))
                    } else {
                        Modifier
                    }
                )
        ) {
            HahoKid(
                look = option.look,
                crop = option.crop,
                // The scarf close-up runs to the edge of the tile, everything else stands free.
                modifier = Modifier.fillMaxSize().padding(if (option.picked || option.crop == KidCrop.SCARF) 0.dp else 5.dp),
                inTurn = true
            )
            if (option.picked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .background(ClayCocoa, CircleShape)
                        .border(2.dp, SurfaceWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // "Selected" is already announced by the radio button semantics.
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                }
            }
        }
        WholeWordText(
            text = option.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (option.picked) FontWeight.ExtraBold else FontWeight.Bold,
                letterSpacing = 0.sp
            ),
            color = ClayCocoa,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("kid_label_${groupId}_${option.id}")
        )
    }
}

/**
 * A short label that never cuts a word in half: when its longest word is wider than the space
 * (narrow phone with large text), the type shrinks just enough for that word to fit.
 */
@Composable
private fun WholeWordText(
    text: String,
    style: TextStyle,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    androidx.compose.ui.layout.SubcomposeLayout(modifier) { constraints ->
        val words = if (maxLines == 1) listOf(text) else text.split(" ")
        val widest = words.maxOf { measurer.measure(it, style, softWrap = false, density = density).size.width }
        val fitted = if (constraints.hasBoundedWidth && widest > constraints.maxWidth) {
            style.copy(fontSize = style.fontSize * (constraints.maxWidth * 0.96f / widest))
        } else {
            style
        }
        val placeable = subcompose(Unit) {
            Text(text = text, style = fitted, color = color, textAlign = TextAlign.Center, maxLines = maxLines)
        }.first().measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}
