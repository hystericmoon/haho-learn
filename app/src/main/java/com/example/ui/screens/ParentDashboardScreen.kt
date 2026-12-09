package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SubjectKey
import com.example.data.local.PortfolioEntryEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.data.update.UpdateCheckResult
import com.example.ui.CpElementSummary
import com.example.ui.HomeUiState
import com.example.ui.ParentUiState
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.AutoUpdateCard
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

@Composable
fun ParentDashboardScreen(
    homeState: HomeUiState,
    parentState: ParentUiState,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onExitToChild: () -> Unit,
    onChangePin: () -> Unit,
    onChangeGrade: () -> Unit,
    onTogglePaiApproved: (Boolean) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onSaveUpdateManifestUrl: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onResetContentOverlays: () -> Unit,
    onLaunchUpcomingTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExitToChild)

    var subjectFilter by remember { mutableStateOf<SubjectKey?>(null) }
    var mobileTab by rememberSaveable { mutableIntStateOf(0) }
    val hasAppUpdate = homeState.updateStatus is UpdateCheckResult.AppUpdateAvailable

    val visibleElements = if (subjectFilter == null) {
        parentState.cpElementSummaries
    } else {
        parentState.cpElementSummaries.filter { it.subject == subjectFilter }
    }

    val totalTopicsInFase = parentState.cpElementSummaries.sumOf { it.totalTopics }
    val completedTopicsInFase = parentState.cpElementSummaries.sumOf { it.completedTopics }
    val practicedSkills = homeState.masteryBySkill.values.filter { it.fase == homeState.activeFase }
    val avgMastery = if (practicedSkills.isNotEmpty()) {
        practicedSkills.map { it.masteryPercent }.average().toInt()
    } else 0

    val availableSubjects = remember(homeState.activeFase, homeState.paiParentApproved) {
        SubjectKey.availableFor(homeState.activeFase, homeState.paiParentApproved)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .notebookDotBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWide = maxWidth >= 680.dp
        val padH = if (isWide) 20.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Responsive Header
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke layar anak",
                        onClick = onExitToChild,
                        fillColor = SurfaceWhite,
                        modifier = Modifier.testTag("parent_dashboard_back")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Area Orang Tua — Laporan Belajar",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPurple
                        )
                        Text(
                            text = "Kelas ${homeState.selectedKelas} SD • Kurikulum Merdeka Fase ${homeState.activeFase} (BSKAP 046/H/KR/2025)",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPurpleMuted
                        )
                    }
                    HahoButton(
                        text = "Ganti Kelas",
                        onClick = onChangeGrade,
                        fillColor = PastelButter,
                        leadingIcon = Icons.Rounded.School,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("parent_change_grade_button")
                    )
                    HahoButton(
                        text = "Ubah PIN",
                        onClick = onChangePin,
                        fillColor = PastelSky,
                        leadingIcon = Icons.Rounded.Key,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("parent_change_pin_button")
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke layar anak",
                            onClick = onExitToChild,
                            fillColor = SurfaceWhite,
                            modifier = Modifier.testTag("parent_dashboard_back")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Area Orang Tua",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Kelas ${homeState.selectedKelas} • Fase ${homeState.activeFase} (046/H/KR/2025)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPurpleMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HahoButton(
                            text = "Ganti Kelas",
                            onClick = onChangeGrade,
                            fillColor = PastelButter,
                            leadingIcon = Icons.Rounded.School,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parent_change_grade_button")
                        )
                        HahoButton(
                            text = "Ubah PIN",
                            onClick = onChangePin,
                            fillColor = PastelSky,
                            leadingIcon = Icons.Rounded.Key,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parent_change_pin_button")
                        )
                    }
                }
            }

            // Responsive KPI Cards on tablet, and 3-tab mobile switcher on phones
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ParentKpiCard(
                        label = "Topik Selesai",
                        value = "$completedTopicsInFase / $totalTopicsInFase",
                        icon = Icons.Rounded.CheckCircle,
                        fillColor = PastelMint,
                        modifier = Modifier.weight(1f)
                    )
                    ParentKpiCard(
                        label = "Rata-rata Kuasai",
                        value = "$avgMastery%",
                        icon = Icons.Rounded.TrendingUp,
                        fillColor = PastelSky,
                        modifier = Modifier.weight(1f)
                    )
                    ParentKpiCard(
                        label = "Bintang & Stiker",
                        value = "${homeState.totalStars} ★ • ${homeState.totalStickers}",
                        icon = Icons.Rounded.Star,
                        fillColor = SunYellow,
                        modifier = Modifier.weight(1f)
                    )
                    ParentKpiCard(
                        label = "Portofolio Seni",
                        value = "${homeState.portfolioEntries.size} karya",
                        icon = Icons.Rounded.Palette,
                        fillColor = PastelLilac,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                // Mobile 3-tab segmented switcher for effortless thumb navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ParentMobileTabChip(
                        label = "Progres CP",
                        selected = mobileTab == 0,
                        selectedColor = PastelMint,
                        showDot = false,
                        onClick = { mobileTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_tab_progress")
                    )
                    ParentMobileTabChip(
                        label = "Topik & PAI",
                        selected = mobileTab == 1,
                        selectedColor = PastelButter,
                        showDot = false,
                        onClick = { mobileTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_tab_topics")
                    )
                    ParentMobileTabChip(
                        label = "Pembaruan",
                        selected = mobileTab == 2,
                        selectedColor = PastelSky,
                        showDot = hasAppUpdate,
                        onClick = { mobileTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_tab_updates")
                    )
                }
            }

            // Main Split Dashboard on tablet; focused 3-tab body on compact phones
            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    CpProgressColumn(
                        availableSubjects = availableSubjects,
                        subjectFilter = subjectFilter,
                        elements = visibleElements,
                        onSelectSubjectFilter = { subjectFilter = it },
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (hasAppUpdate) {
                            AutoUpdateCard(
                                autoUpdateEnabled = homeState.autoUpdateEnabled,
                                manifestUrl = homeState.updateManifestUrl,
                                contentVersion = homeState.contentVersion,
                                lastUpdateCheckAt = homeState.lastUpdateCheckAt,
                                updateStatus = homeState.updateStatus,
                                onToggleAutoUpdate = onToggleAutoUpdate,
                                onSaveManifestUrl = onSaveUpdateManifestUrl,
                                onCheckUpdatesNow = onCheckUpdatesNow,
                                onResetContentOverlays = onResetContentOverlays
                            )
                        }
                        UpcomingAndPortfolioColumn(
                            upcoming = parentState.upcomingTopics,
                            paiReviewTopics = parentState.paiReviewTopics,
                            paiParentApproved = homeState.paiParentApproved,
                            portfolio = homeState.portfolioEntries,
                            decodeStrokes = decodeStrokes,
                            onTogglePaiApproved = onTogglePaiApproved,
                            onLaunchTopic = onLaunchUpcomingTopic,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!hasAppUpdate) {
                            AutoUpdateCard(
                                autoUpdateEnabled = homeState.autoUpdateEnabled,
                                manifestUrl = homeState.updateManifestUrl,
                                contentVersion = homeState.contentVersion,
                                lastUpdateCheckAt = homeState.lastUpdateCheckAt,
                                updateStatus = homeState.updateStatus,
                                onToggleAutoUpdate = onToggleAutoUpdate,
                                onSaveManifestUrl = onSaveUpdateManifestUrl,
                                onCheckUpdatesNow = onCheckUpdatesNow,
                                onResetContentOverlays = onResetContentOverlays
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (mobileTab) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ParentKpiCard(
                                        label = "Topik Selesai",
                                        value = "$completedTopicsInFase/$totalTopicsInFase",
                                        icon = Icons.Rounded.CheckCircle,
                                        fillColor = PastelMint,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ParentKpiCard(
                                        label = "Rata-rata Kuasai",
                                        value = "$avgMastery%",
                                        icon = Icons.Rounded.TrendingUp,
                                        fillColor = PastelSky,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ParentKpiCard(
                                        label = "Bintang & Stiker",
                                        value = "${homeState.totalStars} ★ • ${homeState.totalStickers}",
                                        icon = Icons.Rounded.Star,
                                        fillColor = SunYellow,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ParentKpiCard(
                                        label = "Portofolio Seni",
                                        value = "${homeState.portfolioEntries.size} karya",
                                        icon = Icons.Rounded.Palette,
                                        fillColor = PastelLilac,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            CpProgressColumn(
                                availableSubjects = availableSubjects,
                                subjectFilter = subjectFilter,
                                elements = visibleElements,
                                onSelectSubjectFilter = { subjectFilter = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        1 -> {
                            UpcomingAndPortfolioColumn(
                                upcoming = parentState.upcomingTopics,
                                paiReviewTopics = parentState.paiReviewTopics,
                                paiParentApproved = homeState.paiParentApproved,
                                portfolio = homeState.portfolioEntries,
                                decodeStrokes = decodeStrokes,
                                onTogglePaiApproved = onTogglePaiApproved,
                                onLaunchTopic = onLaunchUpcomingTopic,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            AutoUpdateCard(
                                autoUpdateEnabled = homeState.autoUpdateEnabled,
                                manifestUrl = homeState.updateManifestUrl,
                                contentVersion = homeState.contentVersion,
                                lastUpdateCheckAt = homeState.lastUpdateCheckAt,
                                updateStatus = homeState.updateStatus,
                                onToggleAutoUpdate = onToggleAutoUpdate,
                                onSaveManifestUrl = onSaveUpdateManifestUrl,
                                onCheckUpdatesNow = onCheckUpdatesNow,
                                onResetContentOverlays = onResetContentOverlays,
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
private fun ParentMobileTabChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    showDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = if (selected) selectedColor else SurfaceWhite,
        cornerRadius = HahoTokens.RadiusPill,
        shadowSize = if (selected) HahoTokens.ShadowSmall else 2.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = InkPurple,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .padding(start = 5.dp)
                        .size(8.dp)
                        .background(KomoOrange, CircleShape)
                        .border(1.5.dp, InkPurple, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ParentKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = fillColor,
        cornerRadius = HahoTokens.RadiusMedium,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkPurple,
                modifier = Modifier.size(26.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPurple,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CpProgressColumn(
    availableSubjects: List<SubjectKey>,
    subjectFilter: SubjectKey?,
    elements: List<CpElementSummary>,
    onSelectSubjectFilter: (SubjectKey?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Progres per Elemen CP (Kurikulum Merdeka)",
            style = MaterialTheme.typography.titleLarge,
            color = InkPurple
        )

        // Subject Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HahoTile(
                fillColor = if (subjectFilter == null) SunYellow else SurfaceWhite,
                cornerRadius = HahoTokens.RadiusPill,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = { onSelectSubjectFilter(null) },
                modifier = Modifier.testTag("parent_filter_all")
            ) {
                Text("Semua Mapel", style = MaterialTheme.typography.labelLarge, color = InkPurple)
            }
            availableSubjects.forEach { subj ->
                val active = subjectFilter == subj
                HahoTile(
                    fillColor = if (active) subjectChipColor(subj) else SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusPill,
                    shadowSize = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    onClick = { onSelectSubjectFilter(subj) },
                    modifier = Modifier.testTag("parent_filter_${subj.id}")
                ) {
                    Text(subj.label, style = MaterialTheme.typography.labelLarge, color = InkPurple)
                }
            }
        }

        elements.forEach { summary ->
            CpElementProgressCard(summary = summary)
        }
    }
}

@Composable
private fun CpElementProgressCard(summary: CpElementSummary) {
    val ratio = if (summary.totalTopics > 0) {
        summary.completedTopics.toFloat() / summary.totalTopics
    } else 0f

    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cp_element_card_${summary.elementId}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    HahoStickerBadge(
                        text = summary.subject.label,
                        fillColor = subjectChipColor(summary.subject)
                    )
                    Text(
                        text = summary.elementName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (summary.averageMasteryPercent != null) {
                    HahoStickerBadge(
                        text = "Kuasai ${summary.averageMasteryPercent}%",
                        fillColor = PastelMint
                    )
                }
            }

            HahoProgressBar(
                progress = ratio,
                fillColor = KomoGreen,
                height = 16.dp,
                label = "${summary.completedTopics}/${summary.totalTopics} topik"
            )

            Text(
                text = summary.cpText,
                style = MaterialTheme.typography.bodySmall,
                color = InkPurpleMuted
            )

            Text(
                text = "Referensi: ${summary.cpSource}:${summary.elementId}",
                style = MaterialTheme.typography.labelSmall,
                color = InkPurpleMuted
            )
        }
    }
}

@Composable
private fun UpcomingAndPortfolioColumn(
    upcoming: List<UpcomingTopicItem>,
    paiReviewTopics: List<UpcomingTopicItem>,
    paiParentApproved: Boolean,
    portfolio: List<PortfolioEntryEntity>,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onTogglePaiApproved: (Boolean) -> Unit,
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Topik Berikutnya (Rekomendasi)",
            style = MaterialTheme.typography.titleLarge,
            color = InkPurple
        )

        if (upcoming.isEmpty()) {
            HahoTile(
                fillColor = PastelMint,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = InkPurple)
                    Text(
                        text = "Luar biasa! Semua topik pada fase ini sudah pernah diselesaikan. Anak dapat mengulang topik untuk memperkuat penguasaan.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = InkPurple
                    )
                }
            }
        } else {
            upcoming.take(6).forEach { item ->
                HahoTile(
                    fillColor = SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upcoming_topic_${item.topic.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HahoStickerBadge(
                                    text = item.subject.label,
                                    fillColor = subjectChipColor(item.subject)
                                )
                                HahoStickerBadge(
                                    text = "Kls ${item.topic.kelas}",
                                    fillColor = PaperWarm
                                )
                            }
                            Text(
                                text = item.topic.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.elementName,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPurpleMuted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(SunYellow, RoundedCornerShape(HahoTokens.RadiusPill))
                                .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusPill))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Buka materi",
                                    tint = InkPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("Buka", style = MaterialTheme.typography.labelMedium, color = InkPurple)
                            }
                        }
                    }
                }
            }
        }

        // Parent Review Gate for PAI & Budi Pekerti (BKPDM 020/2026)
        if (paiReviewTopics.isNotEmpty()) {
            Text(
                text = "Tinjauan Orang Tua: PAI (BKPDM 020/2026)",
                style = MaterialTheme.typography.titleLarge,
                color = InkPurple,
                modifier = Modifier.padding(top = 6.dp)
            )
            HahoTile(
                fillColor = PaperWarm,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HahoStickerBadge(
                            text = if (paiParentApproved) "Aktif untuk Anak" else "Perlu Tinjauan Orang Tua",
                            fillColor = if (paiParentApproved) PastelMint else PastelButter
                        )
                    }
                    Text(
                        text = "Materi Pendidikan Agama Islam & Budi Pekerti mengikuti CP BKPDM 020/2026. Orang tua dapat meninjau soal terlebih dahulu sebelum menampilkannya di layar anak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurple
                    )
                    paiReviewTopics.forEach { item ->
                        HahoTile(
                            fillColor = SurfaceWhite,
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = 2.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pai_preview_${item.topic.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.topic.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPurple
                                    )
                                    Text(
                                        text = "Ketuk untuk meninjau soal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkPurpleMuted
                                    )
                                }
                                HahoStickerBadge(text = "Tinjau", fillColor = SunYellow)
                            }
                        }
                    }
                    HahoButton(
                        text = if (paiParentApproved) "Sembunyikan PAI dari Anak" else "Setujui & Tampilkan PAI di Ransel",
                        onClick = { onTogglePaiApproved(!paiParentApproved) },
                        fillColor = if (paiParentApproved) PastelPeach else KomoGreen,
                        textColor = if (paiParentApproved) InkPurple else SurfaceWhite,
                        shadowSize = HahoTokens.ShadowSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_pai_approval_button")
                    )
                }
            }
        }

        // Recent Seni Rupa Portfolio reflections for parents
        Text(
            text = "Karya Terbaru Anak (Seni Rupa)",
            style = MaterialTheme.typography.titleLarge,
            color = InkPurple,
            modifier = Modifier.padding(top = 6.dp)
        )

        if (portfolio.isEmpty()) {
            HahoTile(
                fillColor = PaperWarm,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada karya tersimpan. Ajak anak mencoba tantangan Seni Rupa untuk melihat hasil karya dan refleksinya di sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
            }
        } else {
            portfolio.take(3).forEach { entry ->
                val strokes = remember(entry.id, entry.strokesJson) { decodeStrokes(entry.strokesJson) }
                HahoTile(
                    fillColor = SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkPreviewCanvas(
                            strokes = strokes,
                            guideType = entry.guideType,
                            modifier = Modifier
                                .size(width = 110.dp, height = 76.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            HahoStickerBadge(text = entry.reflectionTag, fillColor = PastelLilac)
                            if (entry.reflectionNote.isNotBlank()) {
                                Text(
                                    text = "\"${entry.reflectionNote}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPurpleMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun subjectChipColor(subject: SubjectKey): Color = when (subject) {
    SubjectKey.MATEMATIKA -> PastelMint
    SubjectKey.BINDONESIA -> PastelSky
    SubjectKey.IPAS -> PastelButter
    SubjectKey.PANCASILA -> PastelPeach
    SubjectKey.SENI -> PastelLilac
    SubjectKey.BINGGRIS -> PastelPink
    SubjectKey.PAI -> PastelMint
}
