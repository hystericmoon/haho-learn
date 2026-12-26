package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.IndonesianTtsSpeaker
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
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.PaperBuddy
import com.example.ui.components.VoicePackCard
import com.example.ui.components.VoiceSettingsCard
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.hahoLayout
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralPink
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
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
    onToggleJapanese: (Boolean) -> Unit = {},
    onToggleMengaji: (Boolean) -> Unit = {},
    onSelectSessionSize: (Int) -> Unit = {},
    onToggleSfx: (Boolean) -> Unit = {},
    onToggleSusunBatik: (Boolean) -> Unit = {},
    onToggleCongklak: (Boolean) -> Unit = {},
    onToggleEngklek: (Boolean) -> Unit = {},
    onToggleLayangan: (Boolean) -> Unit = {},
    onToggleDamdaman: (Boolean) -> Unit = {},
    onToggleKelereng: (Boolean) -> Unit = {},
    onToggleBolaBekel: (Boolean) -> Unit = {},
    onSelectSusunBatikLimit: (Int) -> Unit = {},
    onToggleMiniGameFreePlay: (Boolean) -> Unit = {},
    onSelectScreenTimeLimit: (Int) -> Unit = {},
    onGrantScreenTimeBonus: () -> Unit = {},
    onUnlockScreenTimeToday: () -> Unit = {},
    onResetScreenTimeToday: () -> Unit = {},
    onClearJuz30Cache: () -> Long = { 0L },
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

    val activeTab = parentState.selectedTab.coerceIn(0, 2)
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
        homeState.bainaYadaikEnabled,
        homeState.japaneseEnabled
    ) {
        SubjectKey.availableFor(
            fase = homeState.activeFase,
            paiApproved = homeState.paiParentApproved,
            arabicEnabled = homeState.arabicEnabled,
            schoolType = homeState.schoolType,
            bainaYadaikEnabled = homeState.bainaYadaikEnabled,
            japaneseEnabled = homeState.japaneseEnabled
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
    ) {
        val isWide = hahoLayout(maxWidth, maxHeight) == HahoLayout.TABLET_LANDSCAPE
        val padH = if (isWide) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Calm Clay + Glass top header with unified 3-tab bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClayGlassWhite)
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
                        fillColor = ClayCocoa,
                        iconTint = SurfaceWhite,
                        modifier = Modifier.testTag("parent_dashboard_back")
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Area Orang Tua",
                            style = if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                            color = ClayCocoa,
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
                            .clayGlassSurface(
                                fillColor = ClaySkyTint,
                                lipColor = ClaySkyTintLip,
                                cornerRadius = HahoTokens.RadiusPill,
                                lipHeight = 3.dp
                            )
                            .clip(RoundedCornerShape(HahoTokens.RadiusPill))
                            .clickable { showProfileDialog = true }
                            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("parent_header_child_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(ClayGlassWhite, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = homeState.activeChildName.take(1).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                        }
                        Text(
                            text = homeState.activeChildName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Ganti profil anak",
                            tint = ClayCocoa,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 3 calm Clay + Glass tabs: Ringkasan, Kurikulum, Pengaturan
                ParentSegmentedTabBar(
                    selectedTab = activeTab,
                    showSettingsBadge = hasAppUpdate || hasSyncWarning,
                    isWide = isWide,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.padding(
                        start = padH,
                        end = padH,
                        bottom = 12.dp
                    )
                )

                HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.7f))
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
                        onTogglePaiApproved = onTogglePaiApproved,
                        onToggleArabic = onToggleArabic,
                        onToggleBainaYadaik = onToggleBainaYadaik,
                        onToggleJapanese = onToggleJapanese,
                        onToggleMengaji = onToggleMengaji,
                        onLaunchTopic = onLaunchUpcomingTopic,
                        onTogglePinnedTopic = onTogglePinnedTopic,
                        modifier = Modifier.weight(1f)
                    )

                    else -> SettingsTabBody(
                        isWide = isWide,
                        homeState = homeState,
                        onOpenChildProfiles = { showProfileDialog = true },
                        onChangeGrade = onChangeGrade,
                        onChangePin = onChangePin,
                        onResetProfile = { showResetProfileDialog = true },
                        onSelectSessionSize = onSelectSessionSize,
                        onToggleSfx = onToggleSfx,
                        onToggleSusunBatik = onToggleSusunBatik,
                        onToggleCongklak = onToggleCongklak,
                        onToggleEngklek = onToggleEngklek,
                        onToggleLayangan = onToggleLayangan,
                        onToggleDamdaman = onToggleDamdaman,
                        onToggleKelereng = onToggleKelereng,
                        onToggleBolaBekel = onToggleBolaBekel,
                        onSelectSusunBatikLimit = onSelectSusunBatikLimit,
                        onToggleMiniGameFreePlay = onToggleMiniGameFreePlay,
                        onSelectScreenTimeLimit = onSelectScreenTimeLimit,
                        onGrantScreenTimeBonus = onGrantScreenTimeBonus,
                        onUnlockScreenTimeToday = onUnlockScreenTimeToday,
                        onResetScreenTimeToday = onResetScreenTimeToday,
                        onClearJuz30Cache = onClearJuz30Cache,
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
                    mengajiEnabled = homeState.mengajiEnabled,
                    onGoToKurikulum = onGoToKurikulum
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
                mengajiEnabled = homeState.mengajiEnabled,
                onGoToKurikulum = onGoToKurikulum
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
    onTogglePaiApproved: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit,
    onToggleBainaYadaik: (Boolean) -> Unit,
    onToggleJapanese: (Boolean) -> Unit,
    onToggleMengaji: (Boolean) -> Unit = {},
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
                    selectedKelas = homeState.selectedKelas,
                    paiParentApproved = homeState.paiParentApproved,
                    paiReviewTopics = parentState.paiReviewTopics,
                    arabicEnabled = homeState.arabicEnabled,
                    bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                    japaneseEnabled = homeState.japaneseEnabled,
                    mengajiEnabled = homeState.mengajiEnabled,
                    onTogglePaiApproved = onTogglePaiApproved,
                    onToggleArabic = onToggleArabic,
                    onToggleBainaYadaik = onToggleBainaYadaik,
                    onToggleJapanese = onToggleJapanese,
                    onToggleMengaji = onToggleMengaji,
                    onLaunchTopic = onLaunchTopic,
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
                selectedKelas = homeState.selectedKelas,
                paiParentApproved = homeState.paiParentApproved,
                paiReviewTopics = parentState.paiReviewTopics,
                arabicEnabled = homeState.arabicEnabled,
                bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                japaneseEnabled = homeState.japaneseEnabled,
                mengajiEnabled = homeState.mengajiEnabled,
                onTogglePaiApproved = onTogglePaiApproved,
                onToggleArabic = onToggleArabic,
                onToggleBainaYadaik = onToggleBainaYadaik,
                onToggleJapanese = onToggleJapanese,
                onToggleMengaji = onToggleMengaji,
                onLaunchTopic = onLaunchTopic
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
private fun SettingsTabBody(
    isWide: Boolean,
    homeState: HomeUiState,
    onOpenChildProfiles: () -> Unit,
    onChangeGrade: () -> Unit,
    onChangePin: () -> Unit,
    onResetProfile: () -> Unit,
    onSelectSessionSize: (Int) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleSusunBatik: (Boolean) -> Unit,
    onToggleCongklak: (Boolean) -> Unit,
    onToggleEngklek: (Boolean) -> Unit,
    onToggleLayangan: (Boolean) -> Unit,
    onToggleDamdaman: (Boolean) -> Unit,
    onToggleKelereng: (Boolean) -> Unit,
    onToggleBolaBekel: (Boolean) -> Unit,
    onSelectSusunBatikLimit: (Int) -> Unit,
    onToggleMiniGameFreePlay: (Boolean) -> Unit,
    onSelectScreenTimeLimit: (Int) -> Unit,
    onGrantScreenTimeBonus: () -> Unit,
    onUnlockScreenTimeToday: () -> Unit,
    onResetScreenTimeToday: () -> Unit,
    onClearJuz30Cache: () -> Long,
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
                PracticeSessionSizeCard(
                    sessionSize = homeState.sessionSize,
                    onSelectSessionSize = onSelectSessionSize
                )
                SoundEffectsToggleCard(
                    sfxEnabled = homeState.sfxEnabled,
                    onToggleSfx = onToggleSfx
                )
                ScreenTimeSettingsCard(
                    state = homeState.screenTimeState,
                    onSelectLimitMinutes = onSelectScreenTimeLimit,
                    onGrantBonusMinutes = onGrantScreenTimeBonus,
                    onUnlockToday = onUnlockScreenTimeToday,
                    onResetToday = onResetScreenTimeToday
                )
                SusunBatikSettingsCard(
                    state = homeState.susunBatik,
                    onToggle = onToggleSusunBatik,
                    onSelectLimit = onSelectSusunBatikLimit,
                    congklakState = homeState.congklak,
                    onToggleCongklak = onToggleCongklak,
                    engklekState = homeState.engklek,
                    onToggleEngklek = onToggleEngklek,
                    layanganState = homeState.layangan,
                    onToggleLayangan = onToggleLayangan,
                    damdamanState = homeState.damdaman,
                    onToggleDamdaman = onToggleDamdaman,
                    kelerengState = homeState.kelereng,
                    onToggleKelereng = onToggleKelereng,
                    bolaBekelState = homeState.bolaBekel,
                    onToggleBolaBekel = onToggleBolaBekel,
                    onToggleFreePlay = onToggleMiniGameFreePlay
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
                if (IndonesianTtsSpeaker.VOICE_ENABLED) {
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
                }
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
                ContentPacksSettingsCard(
                    childCloudKey = homeState.childProfiles
                        .firstOrNull { it.id == homeState.activeChildId }
                        ?.cloudKey ?: homeState.activeChildId,
                    onClearJuz30Cache = onClearJuz30Cache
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
                title = "Pengaturan Latihan",
                subtitle = "Tentukan banyak soal pada setiap sesi pelajaran"
            )
            PracticeSessionSizeCard(
                sessionSize = homeState.sessionSize,
                onSelectSessionSize = onSelectSessionSize
            )
            SoundEffectsToggleCard(
                sfxEnabled = homeState.sfxEnabled,
                onToggleSfx = onToggleSfx
            )
            ScreenTimeSettingsCard(
                state = homeState.screenTimeState,
                onSelectLimitMinutes = onSelectScreenTimeLimit,
                onGrantBonusMinutes = onGrantScreenTimeBonus,
                onUnlockToday = onUnlockScreenTimeToday,
                onResetToday = onResetScreenTimeToday
            )
            SusunBatikSettingsCard(
                state = homeState.susunBatik,
                onToggle = onToggleSusunBatik,
                onSelectLimit = onSelectSusunBatikLimit,
                congklakState = homeState.congklak,
                onToggleCongklak = onToggleCongklak,
                engklekState = homeState.engklek,
                onToggleEngklek = onToggleEngklek,
                layanganState = homeState.layangan,
                onToggleLayangan = onToggleLayangan,
                damdamanState = homeState.damdaman,
                onToggleDamdaman = onToggleDamdaman,
                kelerengState = homeState.kelereng,
                onToggleKelereng = onToggleKelereng,
                bolaBekelState = homeState.bolaBekel,
                onToggleBolaBekel = onToggleBolaBekel,
                onToggleFreePlay = onToggleMiniGameFreePlay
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

            if (IndonesianTtsSpeaker.VOICE_ENABLED) {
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
            }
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
            ContentPacksSettingsCard(
                childCloudKey = homeState.childProfiles
                    .firstOrNull { it.id == homeState.activeChildId }
                    ?.cloudKey ?: homeState.activeChildId,
                onClearJuz30Cache = onClearJuz30Cache
            )
        }
    }
}

@Composable
private fun ParentSegmentedTabBar(
    selectedTab: Int,
    showSettingsBadge: Boolean,
    isWide: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clayGlassSurface(
                fillColor = ClayCreamCanvas,
                lipColor = ClayCardLip,
                cornerRadius = HahoTokens.RadiusPill,
                lipHeight = 3.dp
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SegmentedTabItem(
            label = "Ringkasan",
            selected = selectedTab == 0,
            showDot = false,
            dotColor = ClayCoralPink,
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
            dotColor = ClayCoralPink,
            compact = !isWide,
            onClick = { onSelectTab(1) },
            modifier = Modifier
                .weight(1f)
                .testTag("parent_tab_topics")
        )
        SegmentedTabItem(
            label = "Pengaturan",
            selected = selectedTab == 2,
            showDot = showSettingsBadge,
            dotColor = ClayCoralPink,
            compact = !isWide,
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
    dotColor: Color,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = HahoTokens.TouchTargetMin)
            .then(
                if (selected) {
                    Modifier.clayGlassSurface(
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        cornerRadius = HahoTokens.RadiusPill,
                        lipHeight = 3.dp
                    )
                } else {
                    Modifier.clip(RoundedCornerShape(HahoTokens.RadiusPill))
                }
            )
            .clip(RoundedCornerShape(HahoTokens.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 4.dp else 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall).copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (selected) SurfaceWhite else InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
        }
    }
}
