package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.components.ChildProfileDialog
import com.example.ui.components.FiveColorStripe
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.PaperBuddy
import com.example.ui.components.VoicePackCard
import com.example.ui.components.VoiceSettingsCard
import com.example.ui.components.hahoLayout
import com.example.ui.theme.BorderCool
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasParent
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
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
    onCreateChild: (String, Int, String, String, PaperBuddy) -> Unit,
    onDeleteChild: (Long) -> Unit,
    onSelectPaperBuddy: (PaperBuddy) -> Unit = {},
    onTogglePaiApproved: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit = {},
    onToggleBainaYadaik: (Boolean) -> Unit = {},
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
    onTogglePinnedTopic: (String) -> Unit = {},
    onOpenCoPlay: () -> Unit = {},
    onPrintWeeklyWorksheet: () -> Unit = {},
    onSelectTab: (Int) -> Unit = {},
    onDownloadAndInstallUpdate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExitToChild)

    val context = LocalContext.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showResetProfileDialog by remember { mutableStateOf(false) }

    val activeTab = parentState.selectedTab.coerceIn(0, 3)
    val hasAppUpdate = homeState.updateStatus is UpdateCheckResult.AppUpdateAvailable
    val hasSyncWarning = homeState.isSignedIn && homeState.cloudSyncStatus is CloudSyncStatus.Error
    val needsPaiReview = !homeState.paiParentApproved && parentState.paiReviewTopics.isNotEmpty()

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
            activePaperBuddy = homeState.activePaperBuddy,
            onDismiss = { showProfileDialog = false },
            onSwitchChild = onSwitchChild,
            onCreateChild = onCreateChild,
            onDeleteChild = onDeleteChild,
            onSelectPaperBuddy = onSelectPaperBuddy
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

    val totalTopicsInFase = parentState.cpElementSummaries.sumOf { it.totalTopics }
    val completedTopicsInFase = parentState.cpElementSummaries.sumOf { it.completedTopics }
    val practicedSkills = homeState.masteryBySkill.values.filter { it.fase == homeState.activeFase }
    val avgMastery = if (practicedSkills.isNotEmpty()) {
        practicedSkills.map { it.masteryPercent }.average().toInt()
    } else 0

    val availableSubjects = remember(
        homeState.activeFase,
        homeState.paiParentApproved,
        homeState.arabicEnabled,
        homeState.schoolType,
        homeState.bainaYadaikEnabled
    ) {
        SubjectKey.availableFor(
            homeState.activeFase,
            homeState.paiParentApproved,
            homeState.arabicEnabled,
            homeState.schoolType,
            homeState.bainaYadaikEnabled
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasParent)
    ) {
        val isWide = hahoLayout(maxWidth, maxHeight) == HahoLayout.TABLET_LANDSCAPE
        val padH = if (isWide) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Calm adult white top header + signature 5-color stripe + unified 4-tab bar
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
                            color = InkMuted,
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

                // Clean 4-tab bar across both tablet & phone so nothing is buried in giant scrolls
                ParentSegmentedTabBar(
                    selectedTab = activeTab,
                    showPaiBadge = needsPaiReview,
                    showSettingsBadge = hasAppUpdate || hasSyncWarning,
                    isWide = isWide,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.padding(
                        start = padH,
                        end = padH,
                        bottom = 10.dp
                    )
                )

                FiveColorStripe()
            }

            // Tab body content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = padH, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeTab) {
                    0 -> SummaryTabBody(
                        isWide = isWide,
                        homeState = homeState,
                        completedTopicsInFase = completedTopicsInFase,
                        totalTopicsInFase = totalTopicsInFase,
                        avgMastery = avgMastery,
                        weeklyReport = weeklyReport,
                        decodeStrokes = decodeStrokes,
                        onShareText = { WeeklyReportGenerator.shareTextReport(context, weeklyReport) },
                        onPrintPdf = { WeeklyReportGenerator.printOrSavePdfReport(context, weeklyReport) },
                        onPrintWorksheet = onPrintWeeklyWorksheet,
                        onPrintCertificate = { WeeklyReportGenerator.printAchievementCertificate(context, weeklyReport) },
                        onOpenCoPlay = onOpenCoPlay,
                        onGoToKurikulum = { onSelectTab(1) },
                        onGoToPai = { onSelectTab(2) },
                        onSyncNow = onSyncCloudNow,
                        onSignInGoogle = onSignInGoogle,
                        onSignOutGoogle = onSignOutGoogle,
                        modifier = Modifier.weight(1f)
                    )

                    1 -> CurriculumTabBody(
                        isWide = isWide,
                        homeState = homeState,
                        parentState = parentState,
                        availableSubjects = availableSubjects,
                        onSelectSchoolType = onSelectSchoolType,
                        onToggleArabic = onToggleArabic,
                        onToggleBainaYadaik = onToggleBainaYadaik,
                        onLaunchTopic = onLaunchUpcomingTopic,
                        onTogglePinnedTopic = onTogglePinnedTopic,
                        modifier = Modifier.weight(1f)
                    )

                    2 -> PaiTabBody(
                        isWide = isWide,
                        homeState = homeState,
                        parentState = parentState,
                        onTogglePaiApproved = onTogglePaiApproved,
                        onLaunchTopic = onLaunchUpcomingTopic,
                        modifier = Modifier.weight(1f)
                    )

                    else -> SettingsTabBody(
                        isWide = isWide,
                        homeState = homeState,
                        onOpenChildProfiles = { showProfileDialog = true },
                        onChangeGrade = onChangeGrade,
                        onChangePin = onChangePin,
                        onResetProfile = { showResetProfileDialog = true },
                        onSyncCloudNow = onSyncCloudNow,
                        onSignInGoogle = onSignInGoogle,
                        onSignOutGoogle = onSignOutGoogle,
                        onToggleAutoRead = onToggleAutoRead,
                        onToggleGeminiTts = onToggleGeminiTts,
                        onSelectGeminiVoice = onSelectGeminiVoice,
                        onSelectSpeechRate = onSelectSpeechRate,
                        onSelectVoice = onSelectVoice,
                        onPreviewVoice = onPreviewVoice,
                        onToggleAutoUpdate = onToggleAutoUpdate,
                        onSaveUpdateManifestUrl = onSaveUpdateManifestUrl,
                        onCheckUpdatesNow = onCheckUpdatesNow,
                        onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                        onResetContentOverlays = onResetContentOverlays,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryTabBody(
    isWide: Boolean,
    homeState: HomeUiState,
    completedTopicsInFase: Int,
    totalTopicsInFase: Int,
    avgMastery: Int,
    weeklyReport: com.example.report.WeeklyReportData,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onShareText: () -> Unit,
    onPrintPdf: () -> Unit,
    onPrintWorksheet: () -> Unit,
    onPrintCertificate: () -> Unit,
    onOpenCoPlay: () -> Unit,
    onGoToKurikulum: () -> Unit,
    onGoToPai: () -> Unit,
    onSyncNow: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isWide) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.5f)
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
                ActiveTrackOverviewStrip(
                    schoolType = homeState.schoolType,
                    bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                    paiParentApproved = homeState.paiParentApproved,
                    onGoToKurikulum = onGoToKurikulum,
                    onGoToPai = onGoToPai
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WeeklyReportSummaryCard(
                    childName = weeklyReport.childName,
                    topicsPlayedLast7Days = weeklyReport.topicsPlayedLast7Days,
                    dueReviewCount = weeklyReport.dueReviewCount,
                    recommendationText = weeklyReport.recommendationText,
                    onShareText = onShareText,
                    onPrintPdf = onPrintPdf
                )
                FamilyPrintAndCoPlayCard(
                    childName = weeklyReport.childName,
                    onPrintWorksheet = onPrintWorksheet,
                    onPrintCertificate = onPrintCertificate,
                    onOpenCoPlay = onOpenCoPlay
                )
                ParentPortfolioPreviewSection(
                    portfolio = homeState.portfolioEntries,
                    decodeStrokes = decodeStrokes
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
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
            ActiveTrackOverviewStrip(
                schoolType = homeState.schoolType,
                bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                paiParentApproved = homeState.paiParentApproved,
                onGoToKurikulum = onGoToKurikulum,
                onGoToPai = onGoToPai
            )
            WeeklyReportSummaryCard(
                childName = weeklyReport.childName,
                topicsPlayedLast7Days = weeklyReport.topicsPlayedLast7Days,
                dueReviewCount = weeklyReport.dueReviewCount,
                recommendationText = weeklyReport.recommendationText,
                onShareText = onShareText,
                onPrintPdf = onPrintPdf
            )
            FamilyPrintAndCoPlayCard(
                childName = weeklyReport.childName,
                onPrintWorksheet = onPrintWorksheet,
                onPrintCertificate = onPrintCertificate,
                onOpenCoPlay = onOpenCoPlay
            )
            CloudSyncAccountCard(
                isSignedIn = homeState.isSignedIn,
                displayName = homeState.signedInDisplayName,
                email = homeState.signedInEmail,
                syncStatus = homeState.cloudSyncStatus,
                compact = true,
                onSyncNow = onSyncNow,
                onSignInGoogle = onSignInGoogle,
                onSignOut = onSignOutGoogle
            )
            ParentPortfolioPreviewSection(
                portfolio = homeState.portfolioEntries,
                decodeStrokes = decodeStrokes
            )
        }
    }
}

@Composable
private fun CurriculumTabBody(
    isWide: Boolean,
    homeState: HomeUiState,
    parentState: ParentUiState,
    availableSubjects: List<SubjectKey>,
    onSelectSchoolType: (SchoolType) -> Unit,
    onToggleArabic: (Boolean) -> Unit,
    onToggleBainaYadaik: (Boolean) -> Unit,
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    onTogglePinnedTopic: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Spotlight row: Jenis Sekolah + Pelajaran Tambahan & Baina Yadaik right at the top
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                SchoolTypeSpotlightCard(
                    schoolType = homeState.schoolType,
                    childName = homeState.activeChildName,
                    onSelectSchoolType = onSelectSchoolType,
                    modifier = Modifier.weight(1f)
                )
                ExtraSubjectsSpotlightCard(
                    childName = homeState.activeChildName,
                    arabicEnabled = homeState.arabicEnabled,
                    bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                    onToggleArabic = onToggleArabic,
                    onToggleBainaYadaik = onToggleBainaYadaik,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                UpcomingTopicsCard(
                    upcoming = parentState.upcomingTopics,
                    onLaunchTopic = onLaunchTopic,
                    pinnedTopicIds = homeState.pinnedTopicIds,
                    onTogglePin = onTogglePinnedTopic,
                    modifier = Modifier.weight(1f)
                )
                CpProgressAccordionSection(
                    availableSubjects = availableSubjects,
                    activeFase = homeState.activeFase,
                    elements = parentState.cpElementSummaries,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            SchoolTypeSpotlightCard(
                schoolType = homeState.schoolType,
                childName = homeState.activeChildName,
                onSelectSchoolType = onSelectSchoolType
            )
            ExtraSubjectsSpotlightCard(
                childName = homeState.activeChildName,
                arabicEnabled = homeState.arabicEnabled,
                bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                onToggleArabic = onToggleArabic,
                onToggleBainaYadaik = onToggleBainaYadaik
            )
            UpcomingTopicsCard(
                upcoming = parentState.upcomingTopics,
                onLaunchTopic = onLaunchTopic,
                pinnedTopicIds = homeState.pinnedTopicIds,
                onTogglePin = onTogglePinnedTopic
            )
            CpProgressAccordionSection(
                availableSubjects = availableSubjects,
                activeFase = homeState.activeFase,
                elements = parentState.cpElementSummaries
            )
        }
    }
}

@Composable
private fun PaiTabBody(
    isWide: Boolean,
    homeState: HomeUiState,
    parentState: ParentUiState,
    onTogglePaiApproved: (Boolean) -> Unit,
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        PaiReviewTabSection(
            paiReviewTopics = parentState.paiReviewTopics,
            paiParentApproved = homeState.paiParentApproved,
            selectedKelas = homeState.selectedKelas,
            onTogglePaiApproved = onTogglePaiApproved,
            onLaunchTopic = onLaunchTopic,
            modifier = Modifier
                .widthIn(max = if (isWide) 820.dp else 640.dp)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun SettingsTabBody(
    isWide: Boolean,
    homeState: HomeUiState,
    onOpenChildProfiles: () -> Unit,
    onChangeGrade: () -> Unit,
    onChangePin: () -> Unit,
    onResetProfile: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onToggleGeminiTts: (Boolean) -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onSelectSpeechRate: (Float) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onSaveUpdateManifestUrl: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onResetContentOverlays: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isWide) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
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
                    onOpenChildProfiles = onOpenChildProfiles,
                    onChangeGrade = onChangeGrade,
                    onChangePin = onChangePin,
                    onResetProfile = onResetProfile
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                VoicePackCard()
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
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                onOpenChildProfiles = onOpenChildProfiles,
                onChangeGrade = onChangeGrade,
                onChangePin = onChangePin,
                onResetProfile = onResetProfile
            )

            VoicePackCard()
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

@Composable
private fun ParentSegmentedTabBar(
    selectedTab: Int,
    showPaiBadge: Boolean,
    showSettingsBadge: Boolean,
    isWide: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(CanvasParent, RoundedCornerShape(HahoTokens.RadiusPill))
            .border(HahoTokens.OutlineHairline, BorderCool, RoundedCornerShape(HahoTokens.RadiusPill))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SegmentedTabItem(
            label = "Ringkasan",
            selected = selectedTab == 0,
            showDot = false,
            dotColor = BunkyTangerine,
            compact = !isWide,
            onClick = { onSelectTab(0) },
            modifier = Modifier
                .weight(1f)
                .testTag("parent_tab_progress")
        )
        SegmentedTabItem(
            label = "Kurikulum",
            selected = selectedTab == 1,
            showDot = false,
            dotColor = BunkyTangerine,
            compact = !isWide,
            onClick = { onSelectTab(1) },
            modifier = Modifier
                .weight(1f)
                .testTag("parent_tab_topics")
        )
        SegmentedTabItem(
            label = if (isWide) "Tinjauan PAI" else "PAI",
            selected = selectedTab == 2,
            showDot = showPaiBadge,
            dotColor = MarigoldAmber,
            compact = !isWide,
            onClick = { onSelectTab(2) },
            modifier = Modifier
                .weight(if (isWide) 1f else 0.72f)
                .testTag("parent_tab_pai")
        )
        SegmentedTabItem(
            label = "Pengaturan",
            selected = selectedTab == 3,
            showDot = showSettingsBadge,
            dotColor = BunkyTangerine,
            compact = !isWide,
            onClick = { onSelectTab(3) },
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
    dotColor: androidx.compose.ui.graphics.Color,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = HahoTokens.TouchTargetMin)
            .clip(RoundedCornerShape(HahoTokens.RadiusPill))
            .background(if (selected) InkBlack else SurfaceWhite.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 4.dp else 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) SurfaceWhite else InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .padding(start = if (compact) 3.dp else 6.dp)
                    .size(if (compact) 7.dp else 8.dp)
                    .background(dotColor, CircleShape)
                    .border(1.dp, InkNavy, CircleShape)
            )
        }
    }
}
