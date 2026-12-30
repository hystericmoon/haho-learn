package com.example.ui.screens

import com.example.ui.components.isScreenTooTightForText
import com.example.ui.components.IconAndLabel
import com.example.ui.components.CappedFontScale
import com.example.ui.components.FitText
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.ClaySoundEffects
import com.example.audio.OfflineAudioRecorder
import com.example.data.MengajiCatalog
import com.example.data.MengajiMethod
import com.example.data.MengajiPage
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.HahoIconButton
import com.example.ui.components.LocalArabicVoiceMissing
import com.example.ui.components.isPhoneLandscape
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral
import kotlinx.coroutines.delay

private enum class MengajiStudioMode {
    QAIDAH,
    JUZ30_PUZZLE
}

/**
 * Full-screen offline Mengaji studio supporting both Qaidah (Madaniyyah / Nooraniyyah)
 * and Puzzle Juz 30. In Qaidah mode, the RTL Arabic book card stays dominant (~76-80% height)
 * on narrow phones (360dp) and tablet landscape (1024x768dp).
 */
@Composable
fun MengajiScreen(
    passedPageIds: Set<String>,
    onExit: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onMarkPagePassed: (String) -> Boolean,
    modifier: Modifier = Modifier,
    juz30StageStars: Map<String, Int> = emptyMap(),
    onSaveJuz30StageResult: (stageId: String, stars: Int) -> Boolean = { _, _ -> false }
) {
    val context = LocalContext.current
    val recorder = remember(context) { OfflineAudioRecorder(context) }

    var activeModeName by rememberSaveable { mutableStateOf(MengajiStudioMode.QAIDAH.name) }
    val activeMode = remember(activeModeName) {
        MengajiStudioMode.entries.firstOrNull { it.name == activeModeName } ?: MengajiStudioMode.QAIDAH
    }
    var isPlayingJuz30Stage by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(recorder) {
        onDispose {
            onStopSpeech()
            recorder.release()
        }
    }

    var selectedMethodId by rememberSaveable { mutableStateOf(MengajiMethod.DEFAULT.id) }
    val selectedMethod = remember(selectedMethodId) { MengajiMethod.fromId(selectedMethodId) }
    val allPages = remember(context, selectedMethod) {
        MengajiCatalog.loadPages(context, selectedMethod)
    }
    val lessons = remember(allPages, selectedMethod) {
        MengajiCatalog.lessonsIn(allPages).ifEmpty { (1..selectedMethod.sectionCount).toList() }
    }
    var selectedLesson by rememberSaveable(selectedMethodId) { mutableIntStateOf(1) }
    val lessonPages = remember(allPages, selectedLesson) {
        MengajiCatalog.pagesForLesson(allPages, selectedLesson)
    }
    var selectedPageNumber by rememberSaveable(selectedMethodId, selectedLesson) { mutableIntStateOf(1) }
    val currentPage = remember(lessonPages, selectedPageNumber) {
        lessonPages.firstOrNull { it.pageNumber == selectedPageNumber } ?: lessonPages.firstOrNull()
    }

    // Default Latin helper: ON for Bagian/Pelajaran 1-5, OFF for 6+.
    var showLatin by remember(selectedMethodId, selectedLesson) {
        mutableStateOf(selectedLesson <= 5)
    }

    var showParamsPanel by remember { mutableStateOf(false) }
    var showToolsTray by remember { mutableStateOf(false) }

    var activeRowIndex by remember(currentPage?.id) { mutableIntStateOf(-1) }
    var activeColIndex by remember(currentPage?.id) { mutableIntStateOf(-1) }
    var playbackMode by remember(currentPage?.id) { mutableStateOf(MengajiPlaybackMode.NONE) }
    var playbackRunId by remember(currentPage?.id) { mutableIntStateOf(0) }

    var isRecording by remember { mutableStateOf(false) }
    var hasRecording by remember(currentPage?.id) { mutableStateOf(false) }
    var isPlayingMine by remember { mutableStateOf(false) }
    var recorderStatus by remember(currentPage?.id) {
        mutableStateOf("Ketuk huruf untuk mendengar contoh guru, lalu rekam suaramu.")
    }

    var justPassedNotice by remember(currentPage?.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(currentPage?.id) {
        recorder.clearRecording()
        isRecording = false
        isPlayingMine = false
        hasRecording = false
    }

    fun switchStudioMode(target: MengajiStudioMode) {
        if (target == activeMode) return
        ClaySoundEffects.tab()
        playbackMode = MengajiPlaybackMode.NONE
        onStopSpeech()
        if (isRecording) {
            recorder.stopRecording()
            isRecording = false
        }
        if (isPlayingMine) {
            recorder.stopPlayback()
            isPlayingMine = false
        }
        showParamsPanel = false
        showToolsTray = false
        if (target == MengajiStudioMode.QAIDAH) {
            isPlayingJuz30Stage = false
        }
        activeModeName = target.name
    }

    val exitCleanly: () -> Unit = {
        playbackMode = MengajiPlaybackMode.NONE
        onStopSpeech()
        recorder.clearRecording()
        onExit()
    }

    BackHandler {
        when {
            activeMode == MengajiStudioMode.QAIDAH && showParamsPanel -> showParamsPanel = false
            activeMode == MengajiStudioMode.QAIDAH && showToolsTray -> showToolsTray = false
            else -> exitCleanly()
        }
    }

    // Teacher pointer playback: steps right-to-left (index 0 -> last) through one row or all rows.
    LaunchedEffect(currentPage?.id, playbackMode, playbackRunId) {
        val page = currentPage ?: return@LaunchedEffect
        if (playbackMode == MengajiPlaybackMode.NONE) return@LaunchedEffect
        val targetRows = if (playbackMode == MengajiPlaybackMode.ROW) {
            val rowIdx = if (activeRowIndex in page.rows.indices) activeRowIndex else 0
            listOf(rowIdx)
        } else {
            page.rows.indices.toList()
        }
        for (r in targetRows) {
            val row = page.rows.getOrNull(r).orEmpty()
            for (c in row.indices) {
                activeRowIndex = r
                activeColIndex = c
                onSpeakText(row[c].audioText)
                val waitMs = when {
                    row[c].arabic.length > 24 -> 2600L
                    row[c].arabic.length > 10 -> 1900L
                    else -> 1250L
                }
                delay(waitMs)
            }
        }
        playbackMode = MengajiPlaybackMode.NONE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.startRecording()) {
                isRecording = true
                isPlayingMine = false
                hasRecording = false
                showParamsPanel = false
                showToolsTray = true
                recorderStatus = "Sedang merekam... Baca dengan jelas, lalu ketuk Berhenti."
            } else {
                recorderStatus = "Mikrofon sedang tidak tersedia. Tetap berlatih dengan suara lantang!"
            }
        } else {
            recorderStatus = "Izin mikrofon belum aktif. Kamu tetap bisa membaca langsung bersama pendamping."
        }
    }

    fun toggleRecord() {
        playbackMode = MengajiPlaybackMode.NONE
        onStopSpeech()
        if (isRecording) {
            hasRecording = recorder.stopRecording()
            isRecording = false
            recorderStatus = if (hasRecording) {
                "Rekaman siap! Ketuk Dengar Suaraku lalu bandingkan dengan Contoh Guru."
            } else {
                "Rekaman belum terekam. Coba ketuk Rekam Suara lagi, ya."
            }
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                if (recorder.startRecording()) {
                    isRecording = true
                    isPlayingMine = false
                    hasRecording = false
                    showParamsPanel = false
                    showToolsTray = true
                    recorderStatus = "Sedang merekam... Baca dengan jelas, lalu ketuk Berhenti."
                } else {
                    showParamsPanel = false
                    showToolsTray = true
                    recorderStatus = "Mikrofon tidak dapat dibuka. Tetap berlatih dengan suara lantang!"
                }
            } else {
                showParamsPanel = false
                showToolsTray = true
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun playTeacherExample() {
        val page = currentPage ?: return
        playbackMode = MengajiPlaybackMode.NONE
        if (isPlayingMine) {
            recorder.stopPlayback()
            isPlayingMine = false
        }
        val r = if (activeRowIndex in page.rows.indices) activeRowIndex else 0
        val row = page.rows.getOrNull(r) ?: return
        val c = if (activeColIndex in row.indices) activeColIndex else 0
        val tile = row.getOrNull(c) ?: return
        activeRowIndex = r
        activeColIndex = c
        onSpeakText(tile.audioText)
    }

    fun togglePlayOwnVoice() {
        if (isRecording || !hasRecording) return
        playbackMode = MengajiPlaybackMode.NONE
        onStopSpeech()
        if (isPlayingMine) {
            recorder.stopPlayback()
            isPlayingMine = false
        } else {
            isPlayingMine = recorder.playRecording {
                isPlayingMine = false
            }
            if (!isPlayingMine) {
                recorderStatus = "Rekaman belum bisa diputar. Coba rekam sekali lagi, ya."
            }
        }
    }

    fun repeatPage() {
        playbackMode = MengajiPlaybackMode.NONE
        onStopSpeech()
        recorder.clearRecording()
        isRecording = false
        isPlayingMine = false
        hasRecording = false
        activeRowIndex = -1
        activeColIndex = -1
        justPassedNotice = null
        recorderStatus = "Siap diulang! Ketuk huruf untuk mendengar contoh, lalu rekam suaramu."
    }

    fun navigateToTarget(target: Pair<Int, Int>?) {
        val dest = target ?: return
        playbackMode = MengajiPlaybackMode.NONE
        onStopSpeech()
        selectedLesson = dest.first
        selectedPageNumber = dest.second
    }

    val currentIndexInAll = remember(allPages, currentPage) {
        val id = currentPage?.id ?: return@remember -1
        allPages.indexOfFirst { it.id == id }
    }
    val prevTarget: Pair<Int, Int>? = remember(allPages, currentIndexInAll) {
        if (currentIndexInAll > 0) {
            allPages[currentIndexInAll - 1].let { it.lesson to it.pageNumber }
        } else {
            null
        }
    }
    val nextTarget: Pair<Int, Int>? = remember(allPages, currentIndexInAll) {
        if (currentIndexInAll in 0 until (allPages.size - 1)) {
            allPages[currentIndexInAll + 1].let { it.lesson to it.pageNumber }
        } else {
            null
        }
    }

    val passedCount = remember(allPages, passedPageIds) {
        allPages.count { it.id in passedPageIds }
    }
    val arabicVoiceMissing = LocalArabicVoiceMissing.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("mengaji_screen")
    ) {
        val isWide = maxWidth >= 600.dp
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val showNavLabels = maxWidth >= 430.dp
        val padH = if (isWide) 20.dp else 8.dp
        val maxPanelHeight = (maxHeight * if (phoneLandscape) 0.92f else 0.86f).coerceAtLeast(280.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = padH, vertical = if (phoneLandscape) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 4.dp else 6.dp)
        ) {
            if (activeMode == MengajiStudioMode.JUZ30_PUZZLE) {
                if (!isPlayingJuz30Stage) {
                    MengajiJuz30HeaderRow(
                        activeMode = activeMode,
                        compact = phoneLandscape,
                        onBack = exitCleanly,
                        onSelectMode = ::switchStudioMode
                    )
                }
                Juz30PuzzleHost(
                    stageStars = juz30StageStars,
                    isWide = isWide,
                    phoneLandscape = phoneLandscape,
                    onPlayingStateChanged = { playing -> isPlayingJuz30Stage = playing },
                    onStageCompleted = onSaveJuz30StageResult,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                // 1. Slim Top Bar
                MengajiTopBar(
                    isWide = isWide,
                    phoneLandscape = phoneLandscape,
                    selectedMethod = selectedMethod,
                    selectedLesson = selectedLesson,
                    pageNumber = currentPage?.pageNumber ?: 1,
                    lessonPageCount = lessonPages.size.coerceAtLeast(1),
                    showLatin = showLatin,
                    isPlayingAll = playbackMode == MengajiPlaybackMode.ALL,
                    isParamsOpen = showParamsPanel,
                    onBack = exitCleanly,
                    onOpenJuz30 = { switchStudioMode(MengajiStudioMode.JUZ30_PUZZLE) },
                    onToggleParams = {
                        showToolsTray = false
                        showParamsPanel = !showParamsPanel
                    },
                    onToggleLatin = { showLatin = !showLatin },
                    onTogglePlayAll = {
                        if (playbackMode == MengajiPlaybackMode.ALL) {
                            playbackMode = MengajiPlaybackMode.NONE
                            onStopSpeech()
                        } else {
                            playbackRunId += 1
                            playbackMode = MengajiPlaybackMode.ALL
                        }
                    }
                )

                // 1b. Clean 2-pill Mode Switcher (Qaidah | Puzzle Juz 30) on portrait & tablet
                if (!phoneLandscape) {
                    MengajiModeSwitcherRow(
                        activeMode = activeMode,
                        isWide = isWide,
                        onSelectMode = ::switchStudioMode
                    )
                }

                // 2. Full-Screen RTL Arabic Reading Card (>= 75% of screen height)
                if (currentPage == null) {
                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 26.dp,
                        lipHeight = 6.dp,
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("mengaji_reading_card")
                    ) {
                        Text(
                            text = "Halaman bacaan belum tersedia.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ClayCocoa
                        )
                    }
                } else {
                    MengajiFullScreenReadingCard(
                        page = currentPage,
                        isPassed = currentPage.id in passedPageIds,
                        justPassedNotice = justPassedNotice,
                        showLatin = showLatin,
                        arabicVoiceMissing = arabicVoiceMissing,
                        activeRowIndex = activeRowIndex,
                        activeColIndex = activeColIndex,
                        isWide = isWide,
                        compactLandscape = phoneLandscape,
                        onTapTile = { r, c, audioText ->
                            playbackMode = MengajiPlaybackMode.NONE
                            activeRowIndex = r
                            activeColIndex = c
                            onSpeakText(audioText)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                // 3. Slim Docked Bottom Bar
                MengajiBottomBar(
                    showNavLabels = showNavLabels,
                    hasPrev = prevTarget != null,
                    hasNext = nextTarget != null,
                    isRecording = isRecording,
                    isPassed = currentPage?.id in passedPageIds,
                    isToolsOpen = showToolsTray,
                    onPrev = { navigateToTarget(prevTarget) },
                    onToggleRecord = ::toggleRecord,
                    onMarkPassed = {
                        val page = currentPage ?: return@MengajiBottomBar
                        playbackMode = MengajiPlaybackMode.NONE
                        onStopSpeech()
                        val awardedStar = onMarkPagePassed(page.id)
                        justPassedNotice = if (awardedStar) {
                            "+1 ★ Masyaallah! Halaman ini lulus."
                        } else {
                            "Halaman ini sudah ditandai lulus ★."
                        }
                    },
                    onToggleTools = {
                        showParamsPanel = false
                        showToolsTray = !showToolsTray
                    },
                    onNext = { navigateToTarget(nextTarget) }
                )
            }
        }

        // Expandable Parameters Panel Overlay
        AnimatedVisibility(
            visible = activeMode == MengajiStudioMode.QAIDAH && showParamsPanel,
            enter = fadeIn() + slideInVertically { -it / 6 },
            exit = fadeOut() + slideOutVertically { -it / 6 },
            modifier = Modifier.fillMaxSize()
        ) {
            MengajiParametersOverlay(
                selectedMethod = selectedMethod,
                allPages = allPages,
                lessons = lessons,
                selectedLesson = selectedLesson,
                lessonPages = lessonPages,
                currentPage = currentPage,
                passedPageIds = passedPageIds,
                passedCount = passedCount,
                showLatin = showLatin,
                isWide = isWide,
                maxPanelHeight = maxPanelHeight,
                onSelectMethod = { method ->
                    if (method != selectedMethod) {
                        playbackMode = MengajiPlaybackMode.NONE
                        onStopSpeech()
                        selectedMethodId = method.id
                    }
                },
                onSelectLesson = { lesson ->
                    playbackMode = MengajiPlaybackMode.NONE
                    onStopSpeech()
                    selectedLesson = lesson
                    selectedPageNumber = 1
                },
                onSelectPage = { pageNum ->
                    playbackMode = MengajiPlaybackMode.NONE
                    onStopSpeech()
                    selectedPageNumber = pageNum
                    showParamsPanel = false
                },
                onToggleLatin = { showLatin = it },
                onDismiss = { showParamsPanel = false }
            )
        }

        // Expandable Tools Tray Overlay (above bottom bar)
        AnimatedVisibility(
            visible = activeMode == MengajiStudioMode.QAIDAH && showToolsTray,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.fillMaxSize()
        ) {
            MengajiToolsTrayOverlay(
                isRecording = isRecording,
                hasRecording = hasRecording,
                isPlayingMine = isPlayingMine,
                recorderStatus = recorderStatus,
                playbackMode = playbackMode,
                isWide = isWide,
                bottomBarClearance = 68.dp,
                onToggleRecord = ::toggleRecord,
                onTogglePlayMine = ::togglePlayOwnVoice,
                onPlayTeacher = ::playTeacherExample,
                onTogglePlayRow = {
                    if (playbackMode == MengajiPlaybackMode.ROW) {
                        playbackMode = MengajiPlaybackMode.NONE
                        onStopSpeech()
                    } else {
                        playbackRunId += 1
                        playbackMode = MengajiPlaybackMode.ROW
                    }
                },
                onTogglePlayAll = {
                    if (playbackMode == MengajiPlaybackMode.ALL) {
                        playbackMode = MengajiPlaybackMode.NONE
                        onStopSpeech()
                    } else {
                        playbackRunId += 1
                        playbackMode = MengajiPlaybackMode.ALL
                    }
                },
                onRepeat = ::repeatPage,
                onDismiss = { showToolsTray = false }
            )
        }
    }
}

@Composable
private fun MengajiJuz30HeaderRow(
    activeMode: MengajiStudioMode,
    compact: Boolean,
    onBack: () -> Unit,
    onSelectMode: (MengajiStudioMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_juz30_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Kembali",
            onClick = onBack,
            fillColor = ClayGlassWhite,
            iconTint = ClayCocoa,
            modifier = Modifier.testTag("mengaji_back")
        )
        MengajiModeSwitcherPills(
            activeMode = activeMode,
            compact = compact,
            onSelectMode = onSelectMode,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MengajiModeSwitcherRow(
    activeMode: MengajiStudioMode,
    isWide: Boolean,
    onSelectMode: (MengajiStudioMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_mode_switcher"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MengajiModeSwitcherPills(
            activeMode = activeMode,
            compact = false,
            onSelectMode = onSelectMode,
            modifier = if (isWide) Modifier.widthIn(max = 460.dp) else Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MengajiModeSwitcherPills(
    activeMode: MengajiStudioMode,
    compact: Boolean,
    onSelectMode: (MengajiStudioMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val qaidahSelected = activeMode == MengajiStudioMode.QAIDAH
        ClayGlassCard(
            fillColor = if (qaidahSelected) ClayMintTint else ClayGlassWhite,
            lipColor = if (qaidahSelected) ClayMintTintLip else ClayCardLip,
            cornerRadius = 999.dp,
            lipHeight = if (qaidahSelected) 4.dp else 3.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compact) 6.dp else 8.dp),
            onClick = { onSelectMode(MengajiStudioMode.QAIDAH) },
            modifier = Modifier
                .weight(0.84f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("mengaji_mode_qaidah")
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_subj_mengaji),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
                CappedFontScale {
                    FitText(
                        text = "Qaidah",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val juz30Selected = activeMode == MengajiStudioMode.JUZ30_PUZZLE
        ClayGlassCard(
            fillColor = if (juz30Selected) ClaySunnyYellow else ClayGlassWhite,
            lipColor = if (juz30Selected) ClaySunnyLip else ClayCardLip,
            cornerRadius = 999.dp,
            lipHeight = if (juz30Selected) 4.dp else 3.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compact) 6.dp else 8.dp),
            onClick = { onSelectMode(MengajiStudioMode.JUZ30_PUZZLE) },
            modifier = Modifier
                .weight(1.16f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("mengaji_mode_juz30")
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_juz30_puzzle),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
                CappedFontScale {
                    FitText(
                        text = "Puzzle Juz 30",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MengajiTopBar(
    isWide: Boolean,
    phoneLandscape: Boolean,
    selectedMethod: MengajiMethod,
    selectedLesson: Int,
    pageNumber: Int,
    lessonPageCount: Int,
    showLatin: Boolean,
    isPlayingAll: Boolean,
    isParamsOpen: Boolean,
    onBack: () -> Unit,
    onOpenJuz30: () -> Unit,
    onToggleParams: () -> Unit,
    onToggleLatin: () -> Unit,
    onTogglePlayAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 4.dp)
    ) {
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Kembali",
            onClick = onBack,
            fillColor = ClayGlassWhite,
            iconTint = ClayCocoa,
            modifier = Modifier.testTag("mengaji_back")
        )

        // With large text on a narrower tablet the lesson pill needs this room; it names the method too.
        if (isWide && !phoneLandscape && !isScreenTooTightForText(600.dp)) {
            Image(
                painter = rememberPicture(id = R.drawable.clay_subj_mengaji),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(32.dp)
            )
            FitText(
                text = "Mengaji · ${selectedMethod.label}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (phoneLandscape) {
            // Compact inline pill to jump straight to Puzzle Juz 30 without adding a second header row
            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyLip,
                cornerRadius = 999.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                onClick = onOpenJuz30,
                modifier = Modifier
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .testTag("mengaji_mode_juz30")
            ) {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Image(
                        painter = rememberPicture(id = R.drawable.clay_juz30_puzzle),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                    CappedFontScale {
                        FitText(
                            text = "Puzzle Juz 30",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        // Tappable Lesson/Page pill opening the Expandable Parameters Panel
        ClayGlassCard(
            fillColor = if (isParamsOpen) ClaySunnyTint else ClayGlassWhite,
            lipColor = if (isParamsOpen) ClaySunnyLip else ClayCardLip,
            cornerRadius = 999.dp,
            lipHeight = 3.dp,
            contentPadding = PaddingValues(horizontal = if (isWide) 14.dp else 8.dp, vertical = 6.dp),
            onClick = onToggleParams,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("mengaji_lesson_picker_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)
            ) {
                FitText(
                    text = "${selectedMethod.shortLabel} · ${selectedMethod.unitShortLabel} $selectedLesson · Hal $pageNumber/$lessonPageCount",
                    style = if (isWide) {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    } else {
                        MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            letterSpacing = (-0.2).sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    color = ClayCocoa,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = if (isParamsOpen) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = ClayCocoa,
                    modifier = Modifier.size(if (isWide) 18.dp else 16.dp)
                )
            }
        }

        // Quick Latin eye toggle
        val latinDescription = if (showLatin) "Sembunyikan tulisan Latin" else "Tampilkan tulisan Latin"
        ClayGlassCard(
            fillColor = if (showLatin) ClayMintTint else ClayGlassWhite,
            lipColor = if (showLatin) ClayMintTintLip else ClayCardLip,
            cornerRadius = 999.dp,
            lipHeight = 3.dp,
            contentPadding = PaddingValues(horizontal = if (isWide) 14.dp else 0.dp, vertical = 10.dp),
            onClick = onToggleLatin,
            modifier = Modifier
                .widthIn(min = HahoTokens.TouchTargetMin)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .semantics { contentDescription = latinDescription }
                .testTag("mengaji_toggle_latin")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    imageVector = if (showLatin) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = ClayCocoa,
                    modifier = Modifier.size(20.dp)
                )
                if (isWide) {
                    CappedFontScale {
                        FitText(
                            text = if (showLatin) "Latin: Aktif" else "Latin",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        // Quick Baca play/stop button
        val playDescription = if (isPlayingAll) "Berhenti membaca" else "Baca halaman berurutan"
        ClayGlassCard(
            fillColor = if (isPlayingAll) TerracottaCoral else ClaySunnyYellow,
            lipColor = if (isPlayingAll) ClayCoralLip else ClaySunnyLip,
            cornerRadius = 999.dp,
            lipHeight = 3.dp,
            contentPadding = PaddingValues(horizontal = if (isWide) 14.dp else 0.dp, vertical = 10.dp),
            onClick = onTogglePlayAll,
            modifier = Modifier
                .widthIn(min = HahoTokens.TouchTargetMin)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .semantics { contentDescription = playDescription }
                .testTag("mengaji_quick_play_btn")
        ) {
            IconAndLabel(spacing = 6.dp, modifier = Modifier.align(Alignment.Center)) {
                Icon(
                    imageVector = if (isPlayingAll) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (isPlayingAll) SurfaceWhite else ClayCocoa,
                    modifier = Modifier.size(22.dp)
                )
                if (isWide) {
                    CappedFontScale {
                        FitText(
                            text = if (isPlayingAll) "Berhenti" else "Baca",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isPlayingAll) SurfaceWhite else ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MengajiFullScreenReadingCard(
    page: MengajiPage,
    isPassed: Boolean,
    justPassedNotice: String?,
    showLatin: Boolean,
    arabicVoiceMissing: Boolean,
    activeRowIndex: Int,
    activeColIndex: Int,
    isWide: Boolean,
    compactLandscape: Boolean = false,
    onTapTile: (Int, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = if (compactLandscape) 20.dp else 26.dp,
        lipHeight = if (compactLandscape) 4.dp else 6.dp,
        contentPadding = PaddingValues(
            horizontal = if (isWide) 16.dp else 10.dp,
            vertical = when {
                compactLandscape -> 6.dp
                isWide -> 14.dp
                else -> 10.dp
            }
        ),
        modifier = modifier.testTag("mengaji_reading_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 4.dp else 8.dp)
        ) {
            // Subtle single-line book page heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FitText(
                    text = page.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ForestTeal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isPassed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("mengaji_page_passed_chip")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Halaman sudah lulus",
                            tint = ForestTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        FitText(
                            text = "Lulus ★",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ForestTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }

            if (arabicVoiceMissing) {
                ClayGlassCard(
                    fillColor = ClayAmberTint,
                    lipColor = ClayAmberTintLip,
                    cornerRadius = 14.dp,
                    lipHeight = 2.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mengaji_arabic_voice_notice")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(16.dp)
                        )
                        FitText(
                            text = "Suara contoh Arab belum tersedia. Gunakan bantuan Latin atau dampingan guru.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ClayCocoa,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (justPassedNotice != null) {
                ClayGlassCard(
                    fillColor = ClayMintTint,
                    lipColor = ClayMintTintLip,
                    cornerRadius = 14.dp,
                    lipHeight = 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mengaji_passed_banner")
                ) {
                    Text(
                        text = justPassedNotice,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Full-screen scrollable RTL Arabic book rows
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("mengaji_rtl_board"),
                verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else 8.dp)
            ) {
                page.rows.forEachIndexed { rowIdx, row ->
                    val maxArabicLen = row.maxOfOrNull { it.arabic.length } ?: 2
                    val arabicFontSize = when {
                        maxArabicLen > 28 -> if (isWide && !compactLandscape) 22.sp else 19.sp
                        maxArabicLen > 16 -> if (isWide && !compactLandscape) 25.sp else 21.sp
                        maxArabicLen >= 10 || row.size >= 5 -> if (isWide && !compactLandscape) 27.sp else 23.sp
                        maxArabicLen >= 6 || row.size >= 4 -> if (isWide && !compactLandscape) 30.sp else 25.sp
                        else -> if (isWide && !compactLandscape) 34.sp else 28.sp
                    }
                    val arabicLineHeight = (arabicFontSize.value * 1.48f).sp
                    val tileMinHeight = when {
                        compactLandscape && showLatin -> 58.dp
                        compactLandscape -> 52.dp
                        showLatin && isWide -> 74.dp
                        showLatin -> 76.dp
                        isWide -> 68.dp
                        else -> 66.dp
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .testTag("mengaji_row_$rowIdx"),
                            horizontalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 6.dp)
                        ) {
                            row.forEachIndexed { colIdx, tile ->
                                val isHighlighted = rowIdx == activeRowIndex && colIdx == activeColIndex
                                ClayGlassCard(
                                    fillColor = if (isHighlighted) ClaySunnyTint else ClayCreamCanvas,
                                    lipColor = if (isHighlighted) ClaySunnyLip else ClayCardLip,
                                    cornerRadius = 18.dp,
                                    lipHeight = if (isHighlighted) 5.dp else 3.dp,
                                    contentPadding = PaddingValues(
                                        horizontal = if (isWide) 10.dp else 4.dp,
                                        vertical = if (isWide) 6.dp else 8.dp
                                    ),
                                    onClick = { onTapTile(rowIdx, colIdx, tile.audioText) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = tileMinHeight)
                                        .testTag("mengaji_tile_${rowIdx}_${colIdx}")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                                    ) {
                                        Text(
                                            text = tile.arabic,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = arabicFontSize,
                                                lineHeight = arabicLineHeight,
                                                fontWeight = FontWeight.Bold,
                                                textDirection = TextDirection.Rtl
                                            ),
                                            color = ClayCocoa,
                                            textAlign = TextAlign.Center
                                        )
                                        if (showLatin) {
                                            FitText(
                                                text = tile.latin,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDirection = TextDirection.Ltr
                                                ),
                                                color = InkMuted,
                                                textAlign = TextAlign.Center,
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
        }
    }
}

@Composable
private fun MengajiBottomBar(
    showNavLabels: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    isRecording: Boolean,
    isPassed: Boolean,
    isToolsOpen: Boolean,
    onPrev: () -> Unit,
    onToggleRecord: () -> Unit,
    onMarkPassed: () -> Unit,
    onToggleTools: () -> Unit,
    onNext: () -> Unit
) {
    val pillLabelStyle = if (showNavLabels) {
        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
    } else {
        MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
    val pillIconSize = if (showNavLabels) 18.dp else 16.dp
    val pillPadH = if (showNavLabels) 10.dp else 4.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_bottom_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (showNavLabels) 10.dp else 4.dp)
    ) {
        // [‹ Hal] previous page
        ClayGlassCard(
            fillColor = if (hasPrev) ClayGlassWhite else ClayCreamCanvas.copy(alpha = 0.65f),
            lipColor = if (hasPrev) ClayCardLip else ClayCardLip.copy(alpha = 0.45f),
            cornerRadius = 999.dp,
            lipHeight = 3.dp,
            contentPadding = PaddingValues(horizontal = if (showNavLabels) 12.dp else 0.dp, vertical = 10.dp),
            onClick = if (hasPrev) onPrev else null,
            modifier = Modifier
                .widthIn(min = HahoTokens.TouchTargetMin)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .semantics { contentDescription = "Halaman sebelumnya" }
                .testTag("mengaji_prev_page_btn")
        ) {
            IconAndLabel(spacing = 2.dp, modifier = Modifier.align(Alignment.Center)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = if (hasPrev) ClayCocoa else InkMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )
                if (showNavLabels) {
                    CappedFontScale {
                        FitText(
                            text = "Hal",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (hasPrev) ClayCocoa else InkMuted.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        // [Rekam] compact mic pill
        ClayGlassCard(
            fillColor = if (isRecording) TerracottaCoral else ClayMintTint,
            lipColor = if (isRecording) ClayCoralLip else ClayMintTintLip,
            cornerRadius = 999.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(horizontal = pillPadH, vertical = 10.dp),
            onClick = onToggleRecord,
            modifier = Modifier
                .weight(1.05f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("mengaji_record_btn")
        ) {
            IconAndLabel(spacing = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (isRecording) SurfaceWhite else ClayCocoa,
                    modifier = Modifier.size(pillIconSize)
                )
                CappedFontScale {
                    FitText(
                        text = if (isRecording) "Henti" else "Rekam",
                        style = pillLabelStyle,
                        color = if (isRecording) SurfaceWhite else ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        // [Lulus ★] stamp pill
        ClayGlassCard(
            fillColor = if (isPassed) ClayMintTint else ClaySunnyYellow,
            lipColor = if (isPassed) ClayMintTintLip else ClaySunnyLip,
            cornerRadius = 999.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(horizontal = pillPadH, vertical = 10.dp),
            onClick = onMarkPassed,
            modifier = Modifier
                .weight(1.05f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("mengaji_pass_btn")
        ) {
            IconAndLabel(spacing = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = if (isPassed) Icons.Rounded.CheckCircle else Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (isPassed) ForestTeal else ClayCocoa,
                    modifier = Modifier.size(pillIconSize)
                )
                CappedFontScale {
                    FitText(
                        text = if (showNavLabels && isPassed) "Lulus ★" else "Lulus",
                        style = pillLabelStyle,
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        // [▴ Alat] expand tools button
        ClayGlassCard(
            fillColor = if (isToolsOpen) ClayCocoa else ClayGlassWhite,
            lipColor = if (isToolsOpen) ClayCocoaLip else ClayCardLip,
            cornerRadius = 999.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(horizontal = pillPadH, vertical = 10.dp),
            onClick = onToggleTools,
            modifier = Modifier
                .weight(0.90f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("mengaji_tools_toggle_btn")
        ) {
            IconAndLabel(spacing = 2.dp, modifier = Modifier) {
                Icon(
                    imageVector = if (isToolsOpen) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = null,
                    tint = if (isToolsOpen) SurfaceWhite else ClayCocoa,
                    modifier = Modifier.size(pillIconSize)
                )
                CappedFontScale {
                    FitText(
                        text = "Alat",
                        style = pillLabelStyle,
                        color = if (isToolsOpen) SurfaceWhite else ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        // [Hal ›] next page
        ClayGlassCard(
            fillColor = if (hasNext) ClayGlassWhite else ClayCreamCanvas.copy(alpha = 0.65f),
            lipColor = if (hasNext) ClayCardLip else ClayCardLip.copy(alpha = 0.45f),
            cornerRadius = 999.dp,
            lipHeight = 3.dp,
            contentPadding = PaddingValues(horizontal = if (showNavLabels) 12.dp else 0.dp, vertical = 10.dp),
            onClick = if (hasNext) onNext else null,
            modifier = Modifier
                .widthIn(min = HahoTokens.TouchTargetMin)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .semantics { contentDescription = "Halaman berikutnya" }
                .testTag("mengaji_next_page_btn")
        ) {
            IconAndLabel(spacing = 2.dp, modifier = Modifier.align(Alignment.Center)) {
                if (showNavLabels) {
                    CappedFontScale {
                        FitText(
                            text = "Hal",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (hasNext) ClayCocoa else InkMuted.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (hasNext) ClayCocoa else InkMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
