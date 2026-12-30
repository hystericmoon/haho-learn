package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdventureStop
import com.example.data.AdventureStopStatus
import com.example.data.CurriculumRepository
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
 * ROOM 1: "Hari Ini". Haho waits on his ship; one card holds today's mission and the topic to go on
 * with. Wide screens put the card beside him, tall ones above him.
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

    val card: @Composable (Modifier) -> Unit = { cardModifier ->
        Column(cardModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // The new version shows right on Hari Ini, so parents don't miss it.
            if (appUpdate != null) {
                HomeUpdateBanner(
                    latestVersionName = appUpdate.latestVersionName,
                    downloadState = state.apkDownloadState,
                    onClickUpdate = onDownloadAndInstallUpdate
                )
            }
            MissionCard(
                state = state,
                next = next,
                size = if (short) CardSize.SMALL else if (isWide) CardSize.LARGE else CardSize.MEDIUM,
                onStartDailyMission = onStartDailyMission,
                onStartMistakeReview = onStartMistakeReview,
                onStartSpacedReview = onStartSpacedReview,
                onOpenAdventureMap = onOpenAdventureMap
            )
        }
    }
    val pills: @Composable (Modifier) -> Unit = { pillsModifier ->
        TodayPills(unlockedStickerCount, onOpenKidStudio, onGoToMyStuff, pillsModifier)
    }

    BoxWithConstraints(modifier.fillMaxSize().testTag("room_today")) {
        HahoKidShip(
            look = state.activeKidLook,
            contentDesc = "Haho di kapal",
            besideCard = besideCard,
            placement = placement,
            modifier = Modifier.fillMaxSize()
        )
        val insets = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        if (besideCard) {
            val cardWidth = minOf(if (isPhoneLandscape) 356.dp else 400.dp, maxWidth * 0.47f)
            BoxWithConstraints(insets) {
                val room = maxHeight
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp)
                        .width(cardWidth)
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = room)
                        .padding(top = topSpace, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
                ) {
                    card(Modifier.fillMaxWidth())
                    if (!isPhoneLandscape) pills(Modifier.fillMaxWidth())
                }
                // A phone on its side has no height under the card: the buttons go under Haho instead.
                if (isPhoneLandscape) {
                    pills(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 12.dp)
                            .width(minOf(360.dp, this@BoxWithConstraints.maxWidth - cardWidth - 46.dp))
                            .onPlaced { placement.footFrom.floatValue = it.boundsInRoot().top }
                    )
                }
            }
        } else {
            Column(
                modifier = insets.padding(top = topSpace, bottom = 94.dp, start = 14.dp, end = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 640.dp)
                        .onPlaced { placement.clearFrom.floatValue = it.boundsInRoot().bottom }
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp)
                ) { card(Modifier.fillMaxWidth()) }
                pills(
                    Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .onPlaced { placement.footFrom.floatValue = it.boundsInRoot().top }
                )
            }
        }
    }
}

/** SMALL leaves room for Haho on a short phone. */
private enum class CardSize { SMALL, MEDIUM, LARGE }

@Composable
private fun MissionCard(
    state: HomeUiState,
    next: ContinueChoice?,
    size: CardSize,
    onStartDailyMission: () -> Unit,
    onStartMistakeReview: () -> Unit,
    onStartSpacedReview: () -> Unit,
    onOpenAdventureMap: () -> Unit
) {
    val done = state.dailyMissionCompletedToday
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(if (size == CardSize.LARGE) 24.dp else 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints {
            val sideBySide = maxWidth >= 480.dp
            val nameBreak = if (sideBySide) " " else "\n"
            Column(verticalArrangement = Arrangement.spacedBy(if (size == CardSize.LARGE) 14.dp else 10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (done) "Misi Selesai!" else "Assalamu'alaikum,$nameBreak${state.activeChildName}!",
                            style = when (size) {
                                CardSize.SMALL -> MaterialTheme.typography.headlineSmall
                                CardSize.MEDIUM -> MaterialTheme.typography.headlineMedium
                                CardSize.LARGE -> MaterialTheme.typography.headlineLarge
                            }.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        val streak = if (state.dailyStreakDays > 0) " ${state.dailyStreakDays}\u00A0hari beruntun!" else ""
                        Text(
                            text = if (done) {
                                "Hebat! Misi hari ini tuntas.$streak"
                            } else {
                                "Haho sudah siapkan ${com.example.data.DailyMissionEngine.TARGET_SESSION_SIZE} soal seru.$streak"
                            },
                            style = (if (size == CardSize.SMALL) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(fontWeight = FontWeight.SemiBold),
                            color = InkMuted
                        )
                    }
                    val stops = state.adventureChapters.flatMap { it.stops }
                    if (stops.isNotEmpty()) {
                        MapTile(
                            done = stops.count { it.status == AdventureStopStatus.COMPLETED },
                            total = stops.size,
                            onClick = onOpenAdventureMap
                        )
                    }
                }
                ReviewChips(state, onStartMistakeReview, onStartSpacedReview)
                val mission: @Composable (Modifier) -> Unit = {
                    ClayGlassButton(
                        text = if (done) "Main Lagi" else "Mulai Misi",
                        onClick = onStartDailyMission,
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        height = 64.dp,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        modifier = it.testTag("daily_mission_cta")
                    )
                }
                if (sideBySide && next != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        mission(Modifier.weight(1f))
                        ContinueButton(next, Modifier.weight(1f))
                    }
                } else {
                    mission(Modifier.fillMaxWidth())
                    if (next != null) ContinueButton(next, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ContinueButton(next: ContinueChoice, modifier: Modifier = Modifier) {
    ClayGlassCard(
        fillColor = ClaySkyTint,
        lipColor = ClaySkyTintLip,
        cornerRadius = 32.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
        onClick = next.open,
        modifier = modifier.heightIn(min = 64.dp).testTag("today_continue_btn")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = next.label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                textAlign = TextAlign.Center
            )
            val question = next.question?.let { (number, total) -> " · soal $number dari $total" }.orEmpty()
            Text(
                text = next.topic + question,
                style = MaterialTheme.typography.titleSmall,
                color = ClayCocoa,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MapTile(done: Int, total: Int, onClick: () -> Unit) {
    ClayGlassCard(
        fillColor = ClayMintTint,
        lipColor = ClayMintTintLip,
        cornerRadius = 20.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
        onClick = onClick,
        modifier = Modifier
            .widthIn(min = 64.dp)
            .heightIn(min = 64.dp)
            .semantics { contentDescription = "Peta misi, $done dari $total selesai" }
            .testTag("open_adventure_map_pill")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.clay_peta_misi),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "Peta",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )
        }
    }
}

/** "Ganti Seragam" and "Stiker", always the same size. */
@Composable
private fun TodayPills(
    unlockedStickerCount: Int,
    onOpenKidStudio: (() -> Unit)?,
    onGoToMyStuff: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onOpenKidStudio != null) {
            TodayPill(
                label = "Ganti Seragam",
                fillColor = ClaySunnyYellow,
                lipColor = ClaySunnyLip,
                onClick = onOpenKidStudio,
                modifier = Modifier.weight(1f).testTag("today_dress_pill")
            ) {
                Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = ClayCocoa, modifier = Modifier.size(26.dp))
            }
        }
        TodayPill(
            label = "Stiker $unlockedStickerCount/${CurriculumRepository.STICKER_CATALOG.size}",
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            onClick = onGoToMyStuff,
            modifier = Modifier.weight(1f).testTag("open_stickers_pill")
        ) {
            Image(
                painter = painterResource(R.drawable.clay_stikerku),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun TodayPill(
    label: String,
    fillColor: Color,
    lipColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    ClayGlassCard(
        fillColor = fillColor,
        lipColor = lipColor,
        cornerRadius = HahoTokens.RadiusPill,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )
        }
    }
}

@Composable
private fun ReviewChips(state: HomeUiState, onStartMistakeReview: () -> Unit, onStartSpacedReview: () -> Unit) {
    val mistakes = state.mistakeCount
    val due = state.dueReviewSkills.size
    if (mistakes == 0 && due == 0) return
    val mistakeChip: @Composable (Modifier) -> Unit = {
        ReviewStatChip(
            label = "Ulang Salah",
            count = mistakes,
            badgeColor = ClayCoralTint,
            onClick = onStartMistakeReview,
            modifier = it.testTag("mistake_pocket_cta")
        )
    }
    val spacedChip: @Composable (Modifier) -> Unit = {
        ReviewStatChip(
            label = "Ulang Pintar",
            count = due,
            badgeColor = ClaySunnyTint,
            onClick = onStartSpacedReview,
            modifier = it.testTag("spaced_review_cta")
        )
    }
    val chips = listOfNotNull(mistakeChip.takeIf { mistakes > 0 }, spacedChip.takeIf { due > 0 })
    // Side by side only while both labels fit, so a big text size stacks them instead of cutting them.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth / LocalDensity.current.fontScale >= 290.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { chip -> chip(Modifier.weight(1f)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { chip -> chip(Modifier.fillMaxWidth()) }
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

@Composable
private fun ReviewStatChip(
    label: String,
    count: Int,
    badgeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 999.dp,
        lipHeight = 2.dp,
        showGlossStripe = true,
        rimColor = ClayGlassRim,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        onClick = onClick,
        modifier = modifier.heightIn(min = HahoTokens.TouchTargetMin)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .background(badgeColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1
                )
            }
        }
    }
}
