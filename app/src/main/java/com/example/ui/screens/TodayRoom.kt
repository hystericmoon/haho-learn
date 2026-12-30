package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.data.CurriculumRepository
import com.example.data.DailyMissionEngine
import com.example.data.update.ApkDownloadState
import com.example.data.update.UpdateCheckResult
import com.example.ui.HomeUiState
import com.example.ui.LastLearnedTopic
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.HahoKidShip
import com.example.ui.components.SeaPlacement
import com.example.ui.components.clayGlassSurface
import com.example.ui.theme.*

/** Room above the page for the floating top bar. */
private fun topBarSpace(isPhoneLandscape: Boolean): Dp = if (isPhoneLandscape) 66.dp else 76.dp

/** What "Lanjut Belajar" picks up: a pinned topic first, then the last one, then the next map stop. */
private class ContinueChoice(val label: String, val topic: String, val question: Pair<Int, Int>?, val open: () -> Unit)

private fun continueChoice(
    state: HomeUiState,
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit,
    onResumeLastTopic: (LastLearnedTopic) -> Unit,
    onStartAdventureStop: (AdventureStop) -> Unit
): ContinueChoice? {
    fun question(topicId: String) =
        state.savedSessionsByTopic[topicId]?.takeIf { it.isValidForResume }?.let { it.currentIndex + 1 to it.items.size }

    state.pinnedTopics.firstOrNull()?.let {
        return ContinueChoice("Persiapan Ulangan", it.topic.title, question(it.topic.id)) { onLaunchPinnedTopic(it) }
    }
    state.lastLearnedTopic?.let {
        val number = it.resumeQuestionNumber
        val total = it.resumeTotalQuestions
        val at = if (number != null && total != null) number to total else null
        return ContinueChoice("Lanjut Belajar", it.topic.title, at) { onResumeLastTopic(it) }
    }
    val stops = state.adventureChapters.flatMap { it.stops }
    val stop = stops.firstOrNull { it.status == AdventureStopStatus.CURRENT } ?: stops.lastOrNull()
    return stop?.let {
        ContinueChoice("Lanjut Belajar", it.topic.title, question(it.topic.id)) { onStartAdventureStop(it) }
    }
}

/**
 * ROOM 1: "Hari Ini". Haho waits on his ship. Tall screens: a speech bubble above him, the other ways in
 * at his sides and a cream sheet with today's mission at the foot. Wide screens: one card beside him.
 */
@Composable
internal fun TodayRoom(
    state: HomeUiState,
    isWide: Boolean,
    unlockedStickerCount: Int,
    onStartDailyMission: () -> Unit,
    onStartReview: () -> Unit,
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit,
    onStartAdventureStop: (AdventureStop) -> Unit,
    onOpenAdventureMap: () -> Unit,
    onGoToMyStuff: () -> Unit,
    modifier: Modifier = Modifier,
    onResumeLastTopic: (LastLearnedTopic) -> Unit = {},
    onDownloadAndInstallUpdate: () -> Unit = {},
    onOpenKidStudio: (() -> Unit)? = null,
    isPhoneLandscape: Boolean = false
) {
    val appUpdate = state.updateStatus as? UpdateCheckResult.AppUpdateAvailable
    val next = continueChoice(state, onLaunchPinnedTopic, onResumeLastTopic, onStartAdventureStop)
    val besideCard = isWide || isPhoneLandscape
    val placement = remember(besideCard, isPhoneLandscape) { SeaPlacement() }
    val topSpace = topBarSpace(isPhoneLandscape)
    val short = isPhoneLandscape || (!besideCard && LocalConfiguration.current.screenHeightDp < 700)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val stops = state.adventureChapters.flatMap { it.stops }
    var origin by remember { mutableStateOf(Offset.Zero) }

    val stickers = TileSpec(
        label = "Stiker",
        description = "Stiker, $unlockedStickerCount dari ${CurriculumRepository.STICKER_CATALOG.size}",
        icon = R.drawable.clay_stikerku,
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        tag = "open_stickers_pill",
        onClick = onGoToMyStuff
    )
    val map = if (stops.isEmpty()) null else TileSpec(
        label = "Peta",
        description = "Peta misi, ${stops.count { it.status == AdventureStopStatus.COMPLETED }} dari ${stops.size} selesai",
        icon = R.drawable.clay_peta_misi,
        fillColor = ClayMintTint,
        lipColor = ClayMintTintLip,
        tag = "open_adventure_map_pill",
        onClick = onOpenAdventureMap
    )
    val tiles = listOfNotNull(stickers, map)
    val banner: @Composable () -> Unit = {
        // The new version shows right on Hari Ini, so parents don't miss it.
        if (appUpdate != null) {
            HomeUpdateBanner(
                latestVersionName = appUpdate.latestVersionName,
                downloadState = state.apkDownloadState,
                onClickUpdate = onDownloadAndInstallUpdate
            )
        }
    }
    val actions: @Composable () -> Unit = {
        MissionActions(state, next, short, onStartDailyMission, onStartReview)
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .testTag("room_today")
            .onGloballyPositioned { origin = it.positionInRoot() }
    ) {
        val rootWidth = maxWidth
        val rootHeight = maxHeight
        HahoKidShip(
            look = state.activeKidLook,
            contentDesc = "Haho di kapal",
            besideCard = besideCard,
            placement = placement,
            modifier = Modifier.fillMaxSize()
        )
        var floatingHanger = true
        if (besideCard) {
            // Without the side rail the floating bottom bar lies over the foot of the page.
            val dock = if (isWide) 0.dp else DOCK_SPACE
            // A phone on its side has no height under the card: the buttons go under Haho instead,
            // unless the bottom bar is there too. Then they would cover him, and scroll with the card.
            val tilesUnderHaho = isPhoneLandscape && isWide
            val cardWidth = minOf(if (isPhoneLandscape) 356.dp else 400.dp, rootWidth * 0.47f)
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = dock)
            ) {
                val room = maxHeight
                val areaWidth = maxWidth
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp)
                        .width(cardWidth)
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = room)
                        .padding(top = topSpace, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    banner()
                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 28.dp,
                        contentPadding = PaddingValues(if (short) 16.dp else 24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(if (short) 10.dp else 14.dp)) {
                            Greeting(
                                state,
                                if (short) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge
                            )
                            actions()
                        }
                    }
                    if (!tilesUnderHaho) WideTiles(tiles, Modifier.fillMaxWidth())
                }
                if (tilesUnderHaho) {
                    WideTiles(
                        tiles,
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 12.dp)
                            .width(minOf(360.dp, areaWidth - cardWidth - 46.dp))
                            .onGloballyPositioned { placement.footFrom.floatValue = it.boundsInRoot().top }
                    )
                }
            }
        } else {
            val fontScale = LocalDensity.current.fontScale
            val density = LocalDensity.current
            var bubbleHeight by remember { mutableIntStateOf(0) }
            var actionsHeight by remember { mutableIntStateOf(0) }
            val sheetLimit = rootHeight * 0.6f
            val sheetTopPad = if (short) 12.dp else 16.dp
            val sheetBottomPad = DOCK_SPACE + navInset
            // Big text or a small phone can leave no room beside Haho: the buttons then move into the sheet.
            // Only sizes that do not depend on this answer go into it, so it cannot flip back and forth.
            val crowded = with(density) {
                val sheet = minOf(actionsHeight.toDp() + sheetTopPad + sheetBottomPad, sheetLimit)
                val free = rootHeight - statusTop - topSpace - bubbleHeight.toDp() - sheet
                val column = maxOf(76.dp, 46.dp + 20.dp * fontScale) * tiles.size + 13.dp * (tiles.size - 1)
                bubbleHeight > 0 && actionsHeight > 0 && free < column + 8.dp
            }
            floatingHanger = !crowded
            Column(Modifier.fillMaxSize()) {
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(top = statusTop + topSpace)
                ) {
                    val zoneHeight = maxHeight
                    val bubbleWidth = if (fontScale > 1.15f) maxWidth - 30.dp else minOf(296.dp, maxWidth * 0.72f)
                    Box(Modifier.heightIn(max = zoneHeight).verticalScroll(rememberScrollState())) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { bubbleHeight = it.height }
                                .onGloballyPositioned {
                                    // Unclipped, so scrolled-away text does not count.
                                    placement.clearFrom.floatValue = it.positionInRoot().y + it.size.height
                                }
                                .padding(horizontal = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            banner()
                            // A small phone has no room for both and Haho, and the update matters more.
                            if (!(short && appUpdate != null)) {
                                SpeechBubble(Modifier.widthIn(max = bubbleWidth)) {
                                    Greeting(state, MaterialTheme.typography.headlineSmall)
                                }
                            }
                        }
                    }
                    if (!crowded) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 13.dp)
                                // Level with the sail, never above the bubble's foot and never past the middle.
                                .layout { measurable, constraints ->
                                    val column = measurable.measure(constraints)
                                    val under = bubbleHeight + 8.dp.roundToPx()
                                    val middle = (bubbleHeight + zoneHeight.roundToPx() - column.height) / 2
                                    val sail = (216.dp - statusTop - topSpace).roundToPx()
                                    val y = minOf(middle, maxOf(sail, under)).coerceAtLeast(under)
                                    layout(column.width, column.height) { column.place(0, y) }
                                }
                                .width(IntrinsicSize.Max),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            tiles.forEach { SideTile(it, Modifier.fillMaxWidth()) }
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = sheetLimit)
                        .onGloballyPositioned { placement.footFrom.floatValue = it.positionInRoot().y }
                        .sheetSurface()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(start = 15.dp, end = 15.dp, top = sheetTopPad, bottom = sheetBottomPad),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.onSizeChanged { actionsHeight = it.height }) { actions() }
                        if (crowded) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (onOpenKidStudio != null) HangerButton(onOpenKidStudio)
                                tiles.forEach { SideTile(it) }
                            }
                        }
                    }
                }
            }
        }
        if (onOpenKidStudio != null && floatingHanger) {
            HangerButton(
                onOpenKidStudio,
                // Beside Haho wherever the sea put him. Read while placing, so the sea never recomposes the page.
                Modifier.layout { measurable, constraints ->
                    val button = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val feet = placement.kidFeet()
                        if (feet == null) {
                            button.placeWithLayer(0, 0) { alpha = 0f }
                        } else {
                            val at = feet - origin + Offset(-217f, -176f) * placement.kidUnit()
                            val gap = 8.dp.roundToPx()
                            val clear = placement.clearFrom.floatValue - origin.y
                            val foot = placement.footFrom.floatValue - origin.y
                            val top = if (besideCard) (statusTop + topSpace).roundToPx() else clear.toInt() + gap
                            val bottom = (if (foot > 0f) foot.toInt() else constraints.maxHeight) - gap - button.height
                            button.place(
                                (at.x.toInt() - button.width / 2).coerceAtLeast(9.dp.roundToPx()),
                                (at.y.toInt() - button.height / 2).coerceAtMost(bottom).coerceAtLeast(top)
                            )
                        }
                    }
                }
            )
        }
    }
}

/** What the floating bottom bar takes from the foot of the page, above the system's own inset. */
private val DOCK_SPACE = 94.dp

private class TileSpec(
    val label: String,
    val description: String,
    @DrawableRes val icon: Int,
    val fillColor: Color,
    val lipColor: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun Greeting(state: HomeUiState, titleStyle: TextStyle) {
    val done = state.dailyMissionCompletedToday
    val streak = if (state.dailyStreakDays > 0) " ${state.dailyStreakDays}\u00A0hari beruntun!" else ""
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (done) "Misi Selesai!" else "Assalamu'alaikum, ${state.activeChildName}!",
            style = titleStyle.copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa
        )
        Text(
            text = if (done) {
                "Hebat! Misi hari ini tuntas.$streak"
            } else {
                "${DailyMissionEngine.TARGET_SESSION_SIZE} soal seru sudah siap.$streak"
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = InkMuted
        )
    }
}

/** A cream bubble whose little tail points down at Haho. Body and tail are one shape, so no seam shows. */
@Composable
private fun SpeechBubble(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .testTag("today_bubble")
            .drawBehind {
                val lip = 4.dp.toPx()
                val tail = 12.dp.toPx()
                val wide = 22.dp.toPx()
                val bottom = size.height - tail - lip
                val left = minOf(100.dp.toPx(), size.width - wide - 24.dp.toPx()).coerceAtLeast(24.dp.toPx())
                val radius = 24.dp.toPx()
                val body = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, size.width, bottom, CornerRadius(radius, radius)))
                }
                val point = Path().apply {
                    moveTo(left, bottom - 1f)
                    lineTo(left + wide * 0.4f, bottom + tail * 0.82f)
                    quadraticTo(left + wide * 0.5f, bottom + tail * 1.1f, left + wide * 0.6f, bottom + tail * 0.82f)
                    lineTo(left + wide, bottom - 1f)
                    close()
                }
                val shape = Path().apply { op(body, point, PathOperation.Union) }
                translate(top = lip) { drawPath(shape, ClayCardLip) }
                drawPath(shape, ClayGlassWhite.compositeOver(ClayCreamCanvas))
                drawPath(shape, ClayCardLip, style = Stroke(HahoTokens.OutlineHairline.toPx()))
            }
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 12.dp + 16.dp)
    ) { content() }
}

/** The cream sheet: rounded at the top only, running on behind the bottom bar. */
private fun Modifier.sheetSurface(): Modifier = testTag("today_sheet").drawBehind {
    val radius = 32.dp.toPx()
    val shape = CornerRadius(radius, radius)
    // Taller than the box, so the lower corners fall below the screen.
    val whole = Size(size.width, size.height + radius)
    drawRoundRect(ClayCardLip, topLeft = Offset(0f, -HahoTokens.OutlineHairline.toPx()), size = whole, cornerRadius = shape)
    drawRoundRect(ClayGlassWhite.compositeOver(ClayCreamCanvas), size = whole, cornerRadius = shape)
}

/** Today's mission, then the topic to go on with and the questions waiting to be tried again. */
@Composable
private fun MissionActions(
    state: HomeUiState,
    next: ContinueChoice?,
    short: Boolean,
    onStartDailyMission: () -> Unit,
    onStartReview: () -> Unit
) {
    val waiting = state.mistakeCount + state.dueReviewSkills.size
    Column(verticalArrangement = Arrangement.spacedBy(if (short) 10.dp else 14.dp)) {
        ClayGlassButton(
            text = if (state.dailyMissionCompletedToday) "Main Lagi" else "Mulai Misi",
            onClick = onStartDailyMission,
            fillColor = ClayCocoa,
            lipColor = ClayCocoaLip,
            height = if (short) 64.dp else 70.dp,
            textStyle = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.fillMaxWidth().testTag("daily_mission_cta")
        )
        val review: @Composable (Modifier) -> Unit = {
            SecondaryButton(
                title = "Ulang Soal",
                detail = "$waiting menunggu",
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                onClick = onStartReview,
                modifier = it.testTag("today_review_btn")
            )
        }
        val resume: @Composable (ContinueChoice, Modifier) -> Unit = { choice, it -> ContinueButton(choice, it) }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Side by side only while both labels fit, so a big text size stacks them instead of cutting them.
            val sideBySide = maxWidth / LocalDensity.current.fontScale >= 320.dp
            when {
                next != null && waiting > 0 && sideBySide -> SideBySide(
                    { resume(next, it) },
                    review
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (next != null) resume(next, Modifier.fillMaxWidth())
                    if (waiting > 0) review(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** Two buttons of one height, the first one wider. */
@Composable
private fun SideBySide(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        first(Modifier.weight(1f).fillMaxHeight())
        second(Modifier.weight(0.62f).fillMaxHeight())
    }
}

@Composable
private fun ContinueButton(next: ContinueChoice, modifier: Modifier = Modifier) {
    val question = next.question?.let { (number, total) -> " · soal $number dari $total" }.orEmpty()
    SecondaryButton(
        title = next.label,
        detail = next.topic + question,
        fillColor = ClaySkyTint,
        lipColor = ClaySkyTintLip,
        onClick = next.open,
        modifier = modifier.testTag("today_continue_btn")
    )
}

@Composable
private fun SecondaryButton(
    title: String,
    detail: String,
    fillColor: Color,
    lipColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = fillColor,
        lipColor = lipColor,
        cornerRadius = 24.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                textAlign = TextAlign.Center
            )
            // Topic names can be long; the screen reader still gets all of it.
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = InkMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HangerButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    // The outer box takes the placing; the button keeps its own round size inside it.
    Box(modifier) {
        ClayGlassCard(
            fillColor = ClaySunnyYellow,
            lipColor = ClaySunnyLip,
            cornerRadius = HahoTokens.RadiusPill,
            lipHeight = 5.dp,
            contentPadding = PaddingValues(0.dp),
            onClick = onClick,
            modifier = Modifier
                .size(64.dp)
                .semantics { contentDescription = "Ganti Seragam" }
                .testTag("today_dress_pill")
        ) {
            Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = ClayCocoa, modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
private fun TileCard(spec: TileSpec, modifier: Modifier, content: @Composable () -> Unit) {
    ClayGlassCard(
        fillColor = spec.fillColor,
        lipColor = spec.lipColor,
        cornerRadius = 22.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
        onClick = spec.onClick,
        modifier = modifier
            .semantics { contentDescription = spec.description }
            .testTag(spec.tag)
    ) { content() }
}

@Composable
private fun TileIcon(spec: TileSpec) {
    Image(
        painter = painterResource(spec.icon),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(34.dp)
    )
}

@Composable
private fun TileLabel(spec: TileSpec) {
    Text(
        text = spec.label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
        color = ClayCocoa
    )
}

/** Icon over label, for the column at Haho's side. */
@Composable
private fun SideTile(spec: TileSpec, modifier: Modifier = Modifier) {
    TileCard(spec, modifier.widthIn(min = 72.dp).heightIn(min = 76.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TileIcon(spec)
            TileLabel(spec)
        }
    }
}

/** Equal tiles in a row, icon beside label, for wide screens. */
@Composable
private fun WideTiles(tiles: List<TileSpec>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.forEach { spec ->
            TileCard(spec, Modifier.weight(1f).heightIn(min = 64.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TileIcon(spec)
                    TileLabel(spec)
                }
            }
        }
    }
}

@Composable
private fun HomeUpdateBanner(
    latestVersionName: String,
    downloadState: ApkDownloadState,
    onClickUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (label, actionLabel, clickable) = when (downloadState) {
        is ApkDownloadState.Downloading -> {
            val pct = if (downloadState.totalBytes > 0L) {
                ((downloadState.bytesDownloaded * 100L) / downloadState.totalBytes).toInt().coerceIn(0, 100)
            } else -1
            val msg = if (pct >= 0) "Mengunduh v$latestVersionName ($pct%)..." else "Mengunduh v$latestVersionName..."
            Triple(msg, null, false)
        }
        is ApkDownloadState.ReadyToInstall -> Triple("v$latestVersionName siap dipasang", "Pasang", true)
        is ApkDownloadState.Error -> Triple("Gagal mengunduh pembaruan", "Coba Lagi", true)
        else -> Triple("Ada versi baru v$latestVersionName", "Perbarui", true)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clayGlassSurface(
                fillColor = ClaySunnyTint.copy(alpha = 0.94f),
                lipColor = ClaySunnyTintLip,
                cornerRadius = 18.dp,
                lipHeight = 3.dp,
                showGlossStripe = true,
                rimColor = ClayGlassRim
            )
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("home_update_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.SystemUpdateAlt,
            contentDescription = null,
            tint = ClayCocoa,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa,
            modifier = Modifier.weight(1f)
        )
        if (clickable && actionLabel != null) {
            Box(
                modifier = Modifier
                    .clayGlassSurface(
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        cornerRadius = 999.dp,
                        lipHeight = 2.dp,
                        showGlossStripe = false
                    )
                    .clickable(role = Role.Button, onClick = onClickUpdate)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .testTag("home_update_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = SurfaceWhite
                )
            }
        }
    }
}
