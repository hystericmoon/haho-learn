package com.example.ui.screens

import com.example.ui.components.WholeWordText
import com.example.ui.components.CappedFontScale
import com.example.ui.components.isLargeText
import com.example.ui.components.isTooTightForText
import com.example.ui.components.FitText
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdateAlt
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
import com.example.ui.components.VoicePackCard
import com.example.ui.components.VoiceSettingsCard
import com.example.ui.components.SoftTapEdge
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.hahoLayout
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralPink
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClayTealTint
import com.example.ui.theme.ClayTealTintLip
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
    onCreateChild: (String, Int, String, String) -> Unit,
    onDeleteChild: (Long) -> Unit,
    onOpenKidStudio: (() -> Unit)? = null,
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
            onDismiss = { showProfileDialog = false },
            onSwitchChild = onSwitchChild,
            onCreateChild = onCreateChild,
            onDeleteChild = onDeleteChild,
            activeKidLook = homeState.activeKidLook,
            kidLooks = homeState.kidLooks,
            onOpenKidStudio = onOpenKidStudio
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
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackChip = isTooTightForText(maxWidth, 370.dp)
                    val childChip: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clayGlassSurface(
                                fillColor = ClaySkyTint,
                                lipColor = ClaySkyTintLip,
                                cornerRadius = HahoTokens.RadiusPill,
                                lipHeight = 3.dp,
                                tappable = true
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
                            CappedFontScale {
                                Text(
                                    text = homeState.activeChildName.take(1).uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                            }
                        }
                        FitText(
                            text = homeState.activeChildName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ClayCocoa,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Ganti profil anak",
                            tint = ClayCocoa,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = padH, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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

                            val titleModifier = Modifier.weight(1f)
                            Column(modifier = titleModifier) {
                                FitText(
                                    text = "Area Orang Tua",
                                    style = if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                                    color = ClayCocoa,
                                    maxLines = 2
                                )
                                FitText(
                                    text = "Kelas ${homeState.selectedKelas} SD · Fase ${homeState.activeFase}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkMuted,
                                    maxLines = 1
                                )
                            }

                            if (!stackChip) childChip()
                        }
                        if (stackChip) childChip()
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
    val summaryMetricsAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Ringkasan Belajar",
            subtitle = "$completedTopicsInFase/$totalTopicsInFase topik · ${homeState.totalStars} ★",
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            iconBg = ClaySkyTint,
            iconLip = ClaySkyTintLip,
            initiallyExpanded = true,
            testTag = "parent_accordion_summary_metrics"
        ) {
            ParentSummaryMetricsCard(
                completedTopics = completedTopicsInFase,
                totalTopics = totalTopicsInFase,
                avgMastery = avgMastery,
                totalStars = homeState.totalStars,
                totalStickers = homeState.totalStickers,
                portfolioCount = homeState.portfolioEntries.size
            )
        }
    }
    val activeTrackAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Jalur Belajar Aktif",
            subtitle = SchoolType.fromId(homeState.schoolType).label,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            iconBg = ClayMintTint,
            iconLip = ClayMintTintLip,
            testTag = "parent_accordion_active_track"
        ) {
            ActiveTrackOverviewStrip(
                schoolType = homeState.schoolType,
                bainaYadaikEnabled = homeState.bainaYadaikEnabled,
                paiParentApproved = homeState.paiParentApproved,
                mengajiEnabled = homeState.mengajiEnabled,
                onGoToKurikulum = onGoToKurikulum
            )
        }
    }
    val weeklyReportAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Laporan Mingguan",
            subtitle = "${weeklyReport.topicsPlayedLast7Days} topik minggu ini · ${weeklyReport.dueReviewCount} siap ulang",
            icon = Icons.Rounded.Description,
            iconBg = ClaySunnyTint,
            iconLip = ClaySunnyTintLip,
            testTag = "parent_accordion_weekly_report"
        ) {
            WeeklyReportSummaryCard(
                childName = weeklyReport.childName,
                topicsPlayedLast7Days = weeklyReport.topicsPlayedLast7Days,
                dueReviewCount = weeklyReport.dueReviewCount,
                recommendationText = weeklyReport.recommendationText,
                onShareText = onShareText,
                onPrintPdf = onPrintPdf
            )
        }
    }
    val familyPrintAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Paket Cetak & Belajar Bareng",
            subtitle = "PDF latihan, sertifikat & obrolan",
            icon = Icons.Rounded.Print,
            iconBg = ClayTealTint,
            iconLip = ClayTealTintLip,
            testTag = "parent_accordion_family_print"
        ) {
            FamilyPrintAndCoPlayCard(
                childName = weeklyReport.childName,
                onPrintWorksheet = onPrintWorksheet,
                onPrintCertificate = onPrintCertificate,
                onOpenCoPlay = onOpenCoPlay
            )
        }
    }
    val cloudSyncSummaryAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Akun Google & Sinkronisasi",
            subtitle = if (homeState.isSignedIn) homeState.signedInEmail.ifBlank { "Tersambung" } else "Data lokal di perangkat ini",
            icon = Icons.Rounded.CloudSync,
            iconBg = ClaySunnyTint,
            iconLip = ClaySunnyTintLip,
            badgeText = if (homeState.isSignedIn) "Aktif" else "Lokal",
            badgeBg = if (homeState.isSignedIn) ClayMintTint else ClayCreamCanvas,
            badgeLip = if (homeState.isSignedIn) ClayMintTintLip else ClayCardLip,
            testTag = "parent_accordion_summary_cloud"
        ) {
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
        }
    }
    val portfolioAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Karya Seni Anak",
            subtitle = "${homeState.portfolioEntries.size} karya tersimpan",
            icon = Icons.Rounded.Palette,
            iconBg = ClayLavenderTint,
            iconLip = ClayLavenderTintLip,
            testTag = "parent_accordion_portfolio"
        ) {
            ParentPortfolioPreviewSection(
                portfolio = homeState.portfolioEntries,
                decodeStrokes = decodeStrokes
            )
        }
    }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                summaryMetricsAccordion()
                activeTrackAccordion()
            }
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                weeklyReportAccordion()
                familyPrintAccordion()
                portfolioAccordion()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            summaryMetricsAccordion()
            activeTrackAccordion()
            weeklyReportAccordion()
            familyPrintAccordion()
            cloudSyncSummaryAccordion()
            portfolioAccordion()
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
    val activeSchool = SchoolType.fromId(homeState.schoolType)
    val extraEnabledCount = listOf(
        homeState.paiParentApproved,
        homeState.bainaYadaikEnabled,
        homeState.arabicEnabled,
        homeState.japaneseEnabled,
        homeState.mengajiEnabled
    ).count { it }
    val totalTopicsInFase = parentState.cpElementSummaries.sumOf { it.totalTopics }
    val completedTopicsInFase = parentState.cpElementSummaries.sumOf { it.completedTopics }

    val schoolTypeAccordion: @Composable (Modifier) -> Unit = { mod ->
        ParentAccordionSection(
            title = "Jenis Sekolah",
            subtitle = "Jalur belajar untuk ${homeState.activeChildName}",
            icon = Icons.Rounded.School,
            iconBg = if (activeSchool == SchoolType.SWASTA_ISLAM) ClayMintTint else ClaySunnyTint,
            iconLip = if (activeSchool == SchoolType.SWASTA_ISLAM) ClayMintTintLip else ClaySunnyTintLip,
            badgeText = activeSchool.label,
            badgeBg = if (activeSchool == SchoolType.SWASTA_ISLAM) ClayMintTint else ClaySunnyTint,
            badgeLip = if (activeSchool == SchoolType.SWASTA_ISLAM) ClayMintTintLip else ClaySunnyTintLip,
            testTag = "parent_accordion_school_type",
            modifier = mod
        ) {
            SchoolTypeSpotlightCard(
                schoolType = homeState.schoolType,
                childName = homeState.activeChildName,
                onSelectSchoolType = onSelectSchoolType
            )
        }
    }
    val extraSubjectsAccordion: @Composable (Modifier) -> Unit = { mod ->
        ParentAccordionSection(
            title = "Pelajaran Pilihan & Agama",
            subtitle = "$extraEnabledCount dari 5 pelajaran aktif",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            iconBg = ClayTealTint,
            iconLip = ClayTealTintLip,
            testTag = "parent_accordion_extra_subjects",
            modifier = mod
        ) {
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
        }
    }
    val upcomingAccordion: @Composable (Modifier) -> Unit = { mod ->
        ParentAccordionSection(
            title = "Rekomendasi Topik Berikutnya",
            subtitle = "${parentState.upcomingTopics.size} topik disarankan untuk dipelajari",
            icon = Icons.Rounded.AutoAwesome,
            iconBg = ClaySunnyTint,
            iconLip = ClaySunnyTintLip,
            testTag = "parent_accordion_upcoming",
            modifier = mod
        ) {
            UpcomingTopicsCard(
                upcoming = parentState.upcomingTopics,
                onLaunchTopic = onLaunchTopic,
                pinnedTopicIds = homeState.pinnedTopicIds,
                onTogglePin = onTogglePinnedTopic
            )
        }
    }
    val cpAccordion: @Composable (Modifier) -> Unit = { mod ->
        ParentAccordionSection(
            title = "Capaian Kurikulum per Pelajaran",
            subtitle = "$completedTopicsInFase/$totalTopicsInFase topik selesai di Fase ${homeState.activeFase}",
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            iconBg = ClaySkyTint,
            iconLip = ClaySkyTintLip,
            testTag = "parent_accordion_cp",
            modifier = mod
        ) {
            CpProgressAccordionSection(
                availableSubjects = availableSubjects,
                activeFase = homeState.activeFase,
                elements = parentState.cpElementSummaries
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                schoolTypeAccordion(Modifier.weight(1f))
                extraSubjectsAccordion(Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                upcomingAccordion(Modifier.weight(1f))
                cpAccordion(Modifier.weight(1f))
            }
        } else {
            schoolTypeAccordion(Modifier)
            extraSubjectsAccordion(Modifier)
            upcomingAccordion(Modifier)
            cpAccordion(Modifier)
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
    val enabledGamesCount = listOf(
        homeState.susunBatik.enabled,
        homeState.congklak.enabled,
        homeState.engklek.enabled,
        homeState.layangan.enabled,
        homeState.damdaman.enabled,
        homeState.kelereng.enabled,
        homeState.bolaBekel.enabled
    ).count { it }
    val hasAppUpdate = homeState.updateStatus is UpdateCheckResult.AppUpdateAvailable
    val activeCloudKey = homeState.childProfiles
        .firstOrNull { it.id == homeState.activeChildId }
        ?.cloudKey ?: homeState.activeChildId

    val cloudAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Akun Google & Sinkronisasi",
            subtitle = if (homeState.isSignedIn) homeState.signedInEmail.ifBlank { "Tersambung" } else "Data tersimpan lokal di perangkat",
            icon = Icons.Rounded.CloudSync,
            iconBg = ClaySunnyTint,
            iconLip = ClaySunnyTintLip,
            badgeText = if (homeState.isSignedIn) "Aktif" else "Lokal",
            badgeBg = if (homeState.isSignedIn) ClayMintTint else ClayCreamCanvas,
            badgeLip = if (homeState.isSignedIn) ClayMintTintLip else ClayCardLip,
            testTag = "parent_accordion_cloud_sync"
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
        }
    }
    val sessionSizeAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Pengaturan Latihan",
            subtitle = "${homeState.sessionSize} soal per sesi",
            icon = Icons.Rounded.Quiz,
            iconBg = ClaySkyTint,
            iconLip = ClaySkyTintLip,
            testTag = "parent_accordion_session_size"
        ) {
            PracticeSessionSizeCard(
                sessionSize = homeState.sessionSize,
                onSelectSessionSize = onSelectSessionSize
            )
        }
    }
    val sfxAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Efek Suara Tombol",
            subtitle = "Suara saat ketuk tombol",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            iconBg = ClayTealTint,
            iconLip = ClayTealTintLip,
            badgeText = if (homeState.sfxEnabled) "Nyala" else "Mati",
            badgeBg = if (homeState.sfxEnabled) ClayMintTint else ClayCreamCanvas,
            badgeLip = if (homeState.sfxEnabled) ClayMintTintLip else ClayCardLip,
            testTag = "parent_accordion_sfx"
        ) {
            SoundEffectsToggleCard(
                sfxEnabled = homeState.sfxEnabled,
                onToggleSfx = onToggleSfx
            )
        }
    }
    val screenTimeAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Batas Waktu Layar",
            subtitle = com.example.data.ScreenTimeEngine.formatLimitLabel(homeState.screenTimeState.dailyLimitMinutes),
            icon = Icons.Rounded.Schedule,
            iconBg = ClayLavenderTint,
            iconLip = ClayLavenderTintLip,
            testTag = "parent_accordion_screen_time"
        ) {
            ScreenTimeSettingsCard(
                state = homeState.screenTimeState,
                onSelectLimitMinutes = onSelectScreenTimeLimit,
                onGrantBonusMinutes = onGrantScreenTimeBonus,
                onUnlockToday = onUnlockScreenTimeToday,
                onResetToday = onResetScreenTimeToday
            )
        }
    }
    val miniGamesAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Permainan Tradisional",
            subtitle = "$enabledGamesCount dari 7 permainan aktif" + if (homeState.susunBatik.freePlay) " · Main Bebas" else "",
            icon = Icons.Rounded.Extension,
            iconBg = ClayMintTint,
            iconLip = ClayMintTintLip,
            testTag = "parent_accordion_mini_games"
        ) {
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
        }
    }
    val profileSecurityAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Profil Anak & Keamanan",
            subtitle = "${homeState.activeChildName} · Kelas ${homeState.selectedKelas} · PIN",
            icon = Icons.Rounded.Key,
            iconBg = ClayCoralTint,
            iconLip = ClayCoralTintLip,
            testTag = "parent_accordion_profile_security"
        ) {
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
    }
    val voicePackAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Suara Pelajaran",
            subtitle = "Paket suara tanpa internet",
            icon = Icons.Rounded.RecordVoiceOver,
            iconBg = ClaySunnyTint,
            iconLip = ClaySunnyTintLip,
            testTag = "parent_accordion_voice_pack"
        ) {
            VoicePackCard()
        }
    }
    val voiceSettingsAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Pengaturan Suara",
            subtitle = homeState.activeVoiceLabel,
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            iconBg = ClaySkyTint,
            iconLip = ClaySkyTintLip,
            testTag = "parent_accordion_voice_settings"
        ) {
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
    }
    val autoUpdateAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Pembaruan Aplikasi",
            subtitle = if (hasAppUpdate) "Ada versi baru siap diunduh" else "Cek versi baru & jalur",
            icon = Icons.Rounded.SystemUpdateAlt,
            iconBg = ClayMintTint,
            iconLip = ClayMintTintLip,
            badgeText = if (hasAppUpdate) "Baru" else null,
            badgeBg = ClayCoralTint,
            badgeLip = ClayCoralTintLip,
            testTag = "parent_accordion_auto_update"
        ) {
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
    val contentPacksAccordion: @Composable () -> Unit = {
        ParentAccordionSection(
            title = "Modul & Unduhan",
            subtitle = "Ukuran paket di perangkat",
            icon = Icons.Rounded.Storage,
            iconBg = ClayMintTint,
            iconLip = ClayMintTintLip,
            testTag = "parent_accordion_content_packs"
        ) {
            ContentPacksSettingsCard(
                childCloudKey = activeCloudKey,
                onClearJuz30Cache = onClearJuz30Cache
            )
        }
    }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                cloudAccordion()
                sessionSizeAccordion()
                sfxAccordion()
                screenTimeAccordion()
                miniGamesAccordion()
                profileSecurityAccordion()
            }
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                    voicePackAccordion()
                    voiceSettingsAccordion()
                }
                autoUpdateAccordion()
                contentPacksAccordion()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            cloudAccordion()
            sessionSizeAccordion()
            sfxAccordion()
            screenTimeAccordion()
            miniGamesAccordion()
            profileSecurityAccordion()
            if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                voicePackAccordion()
                voiceSettingsAccordion()
            }
            autoUpdateAccordion()
            contentPacksAccordion()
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
                lipHeight = 3.dp,
                rimColor = SoftTapEdge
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
        if (isLargeText()) {
            CappedFontScale {
                WholeWordText(
                    text = label,
                    style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall).copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (selected) SurfaceWhite else InkMuted,
                    maxLines = 2
                )
            }
        } else {
            Text(
                text = label,
                style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall).copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (selected) SurfaceWhite else InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
