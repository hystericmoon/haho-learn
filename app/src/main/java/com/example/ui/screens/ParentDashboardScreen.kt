package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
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
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SchoolType
import com.example.data.SubjectKey
import com.example.data.cloud.CloudSyncStatus
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.data.update.UpdateCheckResult
import com.example.report.WeeklyReportGenerator
import com.example.ui.HomeUiState
import com.example.ui.ParentUiState
import com.example.ui.components.AutoUpdateCard
import com.example.ui.components.VoicePackCard
import com.example.ui.components.ChildProfileDialog
import com.example.ui.components.FiveColorStripe
import com.example.ui.components.HahoIconButton
import com.example.ui.theme.CanvasParent
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.components.VoiceSettingsCard
import com.example.ui.components.avatarPastelColor
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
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
    onSwitchChild: (Long) -> Unit,
    onCreateChild: (String, Int, String, String) -> Unit,
    onDeleteChild: (Long) -> Unit,
    onTogglePaiApproved: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit = {},
    onSelectSchoolType: (SchoolType) -> Unit = {},
    onToggleAutoUpdate: (Boolean) -> Unit,
    onSaveUpdateManifestUrl: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onResetContentOverlays: () -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onToggleGeminiTts: (Boolean) -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onSelectSpeechRate: (Float) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit,
    onResetActiveProfile: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onLaunchUpcomingTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    onDownloadAndInstallUpdate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExitToChild)

    val context = LocalContext.current
    var subjectFilter by remember { mutableStateOf<SubjectKey?>(null) }
    var mobileTab by rememberSaveable { mutableIntStateOf(0) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showResetProfileDialog by remember { mutableStateOf(false) }

    val hasAppUpdate = homeState.updateStatus is UpdateCheckResult.AppUpdateAvailable
    val hasSyncWarning = homeState.isSignedIn && homeState.cloudSyncStatus is CloudSyncStatus.Error

    val weeklyReport = remember(
        homeState.activeChildName,
        homeState.selectedKelas,
        homeState.activeFase,
        homeState.totalStars,
        homeState.totalStickers,
        homeState.progressByTopic,
        homeState.masteryBySkill,
        homeState.portfolioEntries,
        parentState.cpElementSummaries
    ) {
        WeeklyReportGenerator.buildReportData(
            childName = homeState.activeChildName,
            kelas = homeState.selectedKelas.coerceIn(1, 6),
            fase = homeState.activeFase,
            totalStars = homeState.totalStars,
            totalStickers = homeState.totalStickers,
            progressByTopic = homeState.progressByTopic,
            masteryBySkill = homeState.masteryBySkill,
            portfolioEntries = homeState.portfolioEntries,
            elementSummaries = parentState.cpElementSummaries
        )
    }

    if (showProfileDialog) {
        ChildProfileDialog(
            profiles = homeState.childProfiles,
            activeChildId = homeState.activeChildId,
            onDismiss = { showProfileDialog = false },
            onSwitchChild = onSwitchChild,
            onCreateChild = onCreateChild,
            onDeleteChild = onDeleteChild
        )
    }

    if (showResetProfileDialog) {
        ResetProfileConfirmDialog(
            childName = homeState.activeChildName,
            onDismiss = { showResetProfileDialog = false },
            onConfirmReset = {
                showResetProfileDialog = false
                onResetActiveProfile()
            }
        )
    }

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

    val availableSubjects = remember(homeState.activeFase, homeState.paiParentApproved, homeState.arabicEnabled, homeState.schoolType) {
        SubjectKey.availableFor(homeState.activeFase, homeState.paiParentApproved, homeState.arabicEnabled, homeState.schoolType)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasParent)
    ) {
        val isWide = hahoLayout(maxWidth, maxHeight) == HahoLayout.TABLET_LANDSCAPE
        val padH = if (isWide) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Calm adult white top header + signature 5-color stripe
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = padH, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke layar anak",
                        onClick = onExitToChild,
                        fillColor = InkBlack,
                        iconTint = SurfaceWhite,
                        modifier = Modifier.testTag("parent_dashboard_back")
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Area Orang Tua",
                            style = if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                            color = InkNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Kelas ${homeState.selectedKelas} SD · Fase ${homeState.activeFase}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPurpleMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clip(RoundedCornerShape(HahoTokens.RadiusPill))
                            .background(PeriwinkleBlue)
                            .clickable { showProfileDialog = true }
                            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("parent_header_child_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(SurfaceWhite, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = homeState.activeChildName.take(1).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkNavy
                            )
                        }
                        Text(
                            text = homeState.activeChildName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SurfaceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Ganti profil anak",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                FiveColorStripe()
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = padH, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // 2. Responsive Body: Spacious 2-column split on tablets, clean 3-tab segmented layout on phones
            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Left column: Summary, Weekly Report & CP Progress
                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ParentSummaryMetricsCard(
                            completedTopics = completedTopicsInFase,
                            totalTopics = totalTopicsInFase,
                            avgMastery = avgMastery,
                            totalStars = homeState.totalStars,
                            totalStickers = homeState.totalStickers,
                            portfolioCount = homeState.portfolioEntries.size
                        )
                        WeeklyReportSummaryCard(
                            childName = weeklyReport.childName,
                            topicsPlayedLast7Days = weeklyReport.topicsPlayedLast7Days,
                            dueReviewCount = weeklyReport.dueReviewCount,
                            recommendationText = weeklyReport.recommendationText,
                            onShareText = { WeeklyReportGenerator.shareTextReport(context, weeklyReport) },
                            onPrintPdf = { WeeklyReportGenerator.printOrSavePdfReport(context, weeklyReport) }
                        )
                        CpProgressSection(
                            availableSubjects = availableSubjects,
                            subjectFilter = subjectFilter,
                            elements = visibleElements,
                            onSelectSubjectFilter = { subjectFilter = it }
                        )
                    }

                    // Right column: Account & Cloud Sync, Quick Settings, Topics/PAI, Voice, Updates
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CloudSyncAccountCard(
                            isSignedIn = homeState.isSignedIn,
                            displayName = homeState.signedInDisplayName,
                            email = homeState.signedInEmail,
                            syncStatus = homeState.cloudSyncStatus,
                            compact = false,
                            onSyncNow = onSyncCloudNow,
                            onSignInGoogle = onSignInGoogle,
                            onSignOut = onSignOutGoogle
                        )
                        ParentQuickSettingsCard(
                            childCount = homeState.childProfiles.size,
                            activeChildName = homeState.activeChildName,
                            selectedKelas = homeState.selectedKelas,
                            activeFase = homeState.activeFase,
                            onOpenChildProfiles = { showProfileDialog = true },
                            onChangeGrade = onChangeGrade,
                            onChangePin = onChangePin,
                            onResetProfile = { showResetProfileDialog = true }
                        )
                        UpcomingAndPaiSection(
                            upcoming = parentState.upcomingTopics,
                            paiReviewTopics = parentState.paiReviewTopics,
                            paiParentApproved = homeState.paiParentApproved,
                            portfolio = homeState.portfolioEntries,
                            decodeStrokes = decodeStrokes,
                            onTogglePaiApproved = onTogglePaiApproved,
                            onLaunchTopic = onLaunchUpcomingTopic,
                            arabicEnabled = homeState.arabicEnabled,
                            schoolType = homeState.schoolType,
                            childName = homeState.activeChildName,
                            onToggleArabic = onToggleArabic,
                            onSelectSchoolType = onSelectSchoolType
                        )
                        VoiceSettingsCard(
                            useGeminiTts = homeState.useGeminiTts,
                            geminiVoiceName = homeState.geminiVoiceName,
                            isGeminiTtsLoading = homeState.isGeminiTtsLoading,
                            voiceStatusMessage = homeState.voiceStatusMessage,
                            arabicVoiceStatus = homeState.arabicVoiceStatus,
                            autoReadEnabled = homeState.autoReadEnabled,
                            speechRate = homeState.speechRate,
                            activeVoiceLabel = homeState.activeVoiceLabel,
                            availableVoices = homeState.availableVoices,
                            selectedVoiceId = homeState.selectedVoiceId,
                            onToggleGeminiTts = onToggleGeminiTts,
                            onSelectGeminiVoice = onSelectGeminiVoice,
                            onToggleAutoRead = onToggleAutoRead,
                            onSelectSpeechRate = onSelectSpeechRate,
                            onSelectVoice = onSelectVoice,
                            onPreviewVoice = onPreviewVoice
                        )
                        VoicePackCard()
                        AutoUpdateCard(
                            autoUpdateEnabled = homeState.autoUpdateEnabled,
                            manifestUrl = homeState.updateManifestUrl,
                            contentVersion = homeState.contentVersion,
                            lastUpdateCheckAt = homeState.lastUpdateCheckAt,
                            updateStatus = homeState.updateStatus,
                            apkDownloadState = homeState.apkDownloadState,
                            onToggleAutoUpdate = onToggleAutoUpdate,
                            onSaveManifestUrl = onSaveUpdateManifestUrl,
                            onCheckUpdatesNow = onCheckUpdatesNow,
                            onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                            onResetContentOverlays = onResetContentOverlays
                        )
                    }
                }
            } else {
                // Clean unified segmented tab control
                ParentSegmentedTabBar(
                    selectedTab = mobileTab,
                    showSettingsBadge = hasAppUpdate || hasSyncWarning,
                    onSelectTab = { mobileTab = it }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (mobileTab) {
                        0 -> {
                            ParentSummaryMetricsCard(
                                completedTopics = completedTopicsInFase,
                                totalTopics = totalTopicsInFase,
                                avgMastery = avgMastery,
                                totalStars = homeState.totalStars,
                                totalStickers = homeState.totalStickers,
                                portfolioCount = homeState.portfolioEntries.size
                            )
                            WeeklyReportSummaryCard(
                                childName = weeklyReport.childName,
                                topicsPlayedLast7Days = weeklyReport.topicsPlayedLast7Days,
                                dueReviewCount = weeklyReport.dueReviewCount,
                                recommendationText = weeklyReport.recommendationText,
                                onShareText = { WeeklyReportGenerator.shareTextReport(context, weeklyReport) },
                                onPrintPdf = { WeeklyReportGenerator.printOrSavePdfReport(context, weeklyReport) }
                            )
                            CloudSyncAccountCard(
                                isSignedIn = homeState.isSignedIn,
                                displayName = homeState.signedInDisplayName,
                                email = homeState.signedInEmail,
                                syncStatus = homeState.cloudSyncStatus,
                                compact = true,
                                onSyncNow = onSyncCloudNow,
                                onSignInGoogle = onSignInGoogle,
                                onSignOut = onSignOutGoogle
                            )
                        }

                        1 -> {
                            CpProgressSection(
                                availableSubjects = availableSubjects,
                                subjectFilter = subjectFilter,
                                elements = visibleElements,
                                onSelectSubjectFilter = { subjectFilter = it }
                            )
                            UpcomingAndPaiSection(
                                upcoming = parentState.upcomingTopics,
                                paiReviewTopics = parentState.paiReviewTopics,
                                paiParentApproved = homeState.paiParentApproved,
                                portfolio = homeState.portfolioEntries,
                                decodeStrokes = decodeStrokes,
                                onTogglePaiApproved = onTogglePaiApproved,
                                onLaunchTopic = onLaunchUpcomingTopic,
                                arabicEnabled = homeState.arabicEnabled,
                                schoolType = homeState.schoolType,
                                childName = homeState.activeChildName,
                                onToggleArabic = onToggleArabic,
                                onSelectSchoolType = onSelectSchoolType
                            )
                        }

                        else -> {
                            ParentSectionLabel(
                                title = "Akun Google & Sinkronisasi",
                                subtitle = "Catatan belajar anak tetap sama di semua perangkat"
                            )
                            CloudSyncAccountCard(
                                isSignedIn = homeState.isSignedIn,
                                displayName = homeState.signedInDisplayName,
                                email = homeState.signedInEmail,
                                syncStatus = homeState.cloudSyncStatus,
                                compact = false,
                                onSyncNow = onSyncCloudNow,
                                onSignInGoogle = onSignInGoogle,
                                onSignOut = onSignOutGoogle
                            )

                            ParentSectionLabel(
                                title = "Profil Anak & Keamanan",
                                subtitle = "Kelola kelas, profil kakak-adik, dan PIN"
                            )
                            ParentQuickSettingsCard(
                                childCount = homeState.childProfiles.size,
                                activeChildName = homeState.activeChildName,
                                selectedKelas = homeState.selectedKelas,
                                activeFase = homeState.activeFase,
                                onOpenChildProfiles = { showProfileDialog = true },
                                onChangeGrade = onChangeGrade,
                                onChangePin = onChangePin,
                                onResetProfile = { showResetProfileDialog = true }
                            )

                            VoiceSettingsCard(
                                useGeminiTts = homeState.useGeminiTts,
                                geminiVoiceName = homeState.geminiVoiceName,
                                isGeminiTtsLoading = homeState.isGeminiTtsLoading,
                                voiceStatusMessage = homeState.voiceStatusMessage,
                            arabicVoiceStatus = homeState.arabicVoiceStatus,
                                autoReadEnabled = homeState.autoReadEnabled,
                                speechRate = homeState.speechRate,
                                activeVoiceLabel = homeState.activeVoiceLabel,
                                availableVoices = homeState.availableVoices,
                                selectedVoiceId = homeState.selectedVoiceId,
                                onToggleGeminiTts = onToggleGeminiTts,
                                onSelectGeminiVoice = onSelectGeminiVoice,
                                onToggleAutoRead = onToggleAutoRead,
                                onSelectSpeechRate = onSelectSpeechRate,
                                onSelectVoice = onSelectVoice,
                                onPreviewVoice = onPreviewVoice
                            )

                            VoicePackCard()
                            AutoUpdateCard(
                                autoUpdateEnabled = homeState.autoUpdateEnabled,
                                manifestUrl = homeState.updateManifestUrl,
                                contentVersion = homeState.contentVersion,
                                lastUpdateCheckAt = homeState.lastUpdateCheckAt,
                                updateStatus = homeState.updateStatus,
                                apkDownloadState = homeState.apkDownloadState,
                                onToggleAutoUpdate = onToggleAutoUpdate,
                                onSaveManifestUrl = onSaveUpdateManifestUrl,
                                onCheckUpdatesNow = onCheckUpdatesNow,
                                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                                onResetContentOverlays = onResetContentOverlays
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ParentSegmentedTabBar(
    selectedTab: Int,
    showSettingsBadge: Boolean,
    onSelectTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite, RoundedCornerShape(HahoTokens.RadiusPill))
            .border(HahoTokens.OutlineThin, InkNavy.copy(alpha = 0.2f), RoundedCornerShape(HahoTokens.RadiusPill))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SegmentedTabItem(
            label = "Ringkasan",
            selected = selectedTab == 0,
            showDot = false,
            onClick = { onSelectTab(0) },
            modifier = Modifier
                .weight(1f)
                .testTag("parent_tab_progress")
        )
        SegmentedTabItem(
            label = "Kurikulum",
            selected = selectedTab == 1,
            showDot = false,
            onClick = { onSelectTab(1) },
            modifier = Modifier
                .weight(1f)
                .testTag("parent_tab_topics")
        )
        SegmentedTabItem(
            label = "Pengaturan",
            selected = selectedTab == 2,
            showDot = showSettingsBadge,
            onClick = { onSelectTab(2) },
            modifier = Modifier
                .weight(1f)
                .testTag("parent_tab_updates")
        )
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    selected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = HahoTokens.TouchTargetMin)
            .clip(RoundedCornerShape(HahoTokens.RadiusPill))
            .background(if (selected) InkBlack else PaperWarm.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) SurfaceWhite else InkPurpleMuted,
            maxLines = 2
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .padding(start = 5.dp)
                    .size(8.dp)
                    .background(KomoOrange, CircleShape)
                    .border(1.dp, InkPurple, CircleShape)
            )
        }
    }
}
