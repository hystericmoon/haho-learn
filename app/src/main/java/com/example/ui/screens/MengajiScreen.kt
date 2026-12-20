package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.OfflineAudioRecorder
import com.example.data.MengajiCatalog
import com.example.data.MengajiMethod
import com.example.data.MengajiPage
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.LocalArabicVoiceMissing
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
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

private enum class SequencePlaybackMode {
    NONE,
    ROW,
    ALL
}

/**
 * Interactive 100% offline guided Iqra & Ummi reading studio ("Belajar Mengaji").
 * Designed for warm Clay + Glass clarity on both tablet landscape (1024x768dp)
 * and narrow phones (360-390dp).
 */
@Composable
fun MengajiScreen(
    passedPageIds: Set<String>,
    onExit: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onMarkPagePassed: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recorder = remember(context) { OfflineAudioRecorder(context) }

    DisposableEffect(recorder) {
        onDispose {
            onStopSpeech()
            recorder.release()
        }
    }

    var selectedMethodId by rememberSaveable { mutableStateOf(MengajiMethod.IQRA.id) }
    val selectedMethod = remember(selectedMethodId) {
        MengajiMethod.entries.firstOrNull { it.id == selectedMethodId } ?: MengajiMethod.IQRA
    }
    val allMethodPages = remember(context, selectedMethod) {
        MengajiCatalog.loadPages(context, selectedMethod)
    }
    val jilids = remember(allMethodPages) {
        MengajiCatalog.jilidsIn(allMethodPages).ifEmpty { (1..6).toList() }
    }
    var selectedJilid by rememberSaveable(selectedMethodId) { mutableIntStateOf(1) }
    val jilidPages = remember(allMethodPages, selectedJilid) {
        MengajiCatalog.pagesForJilid(allMethodPages, selectedJilid)
    }
    var selectedPageNumber by rememberSaveable(selectedMethodId, selectedJilid) { mutableIntStateOf(1) }
    val currentPage = remember(jilidPages, selectedPageNumber) {
        jilidPages.firstOrNull { it.pageNumber == selectedPageNumber } ?: jilidPages.firstOrNull()
    }

    // Default Latin helper: ON for Jilid 1-2, OFF for Jilid 3-6.
    var showLatin by remember(selectedMethodId, selectedJilid) {
        mutableStateOf(selectedJilid <= 2)
    }

    var activeRowIndex by remember(currentPage?.id) { mutableIntStateOf(-1) }
    var activeColIndex by remember(currentPage?.id) { mutableIntStateOf(-1) }
    var playbackMode by remember(currentPage?.id) { mutableStateOf(SequencePlaybackMode.NONE) }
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

    val exitCleanly: () -> Unit = {
        playbackMode = SequencePlaybackMode.NONE
        onStopSpeech()
        recorder.clearRecording()
        onExit()
    }

    BackHandler(onBack = exitCleanly)

    // Teacher pointer playback: steps right-to-left (index 0 -> last) through one row or all rows.
    LaunchedEffect(currentPage?.id, playbackMode, playbackRunId) {
        val page = currentPage ?: return@LaunchedEffect
        if (playbackMode == SequencePlaybackMode.NONE) return@LaunchedEffect
        val targetRows = if (playbackMode == SequencePlaybackMode.ROW) {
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
                val waitMs = if (row[c].arabic.length > 10) 1900L else 1250L
                delay(waitMs)
            }
        }
        playbackMode = SequencePlaybackMode.NONE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.startRecording()) {
                isRecording = true
                isPlayingMine = false
                hasRecording = false
                recorderStatus = "Sedang merekam... Baca dengan jelas, lalu ketuk Berhenti."
            } else {
                recorderStatus = "Mikrofon sedang tidak tersedia. Tetap berlatih dengan suara lantang!"
            }
        } else {
            recorderStatus = "Izin mikrofon belum aktif. Kamu tetap bisa membaca langsung bersama pendamping."
        }
    }

    fun toggleRecord() {
        playbackMode = SequencePlaybackMode.NONE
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
                    recorderStatus = "Sedang merekam... Baca dengan jelas, lalu ketuk Berhenti."
                } else {
                    recorderStatus = "Mikrofon tidak dapat dibuka. Tetap berlatih dengan suara lantang!"
                }
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun playTeacherExample() {
        val page = currentPage ?: return
        playbackMode = SequencePlaybackMode.NONE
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
        playbackMode = SequencePlaybackMode.NONE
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
        playbackMode = SequencePlaybackMode.NONE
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

    val nextTarget: Pair<Int, Int>? = remember(allMethodPages, currentPage) {
        val page = currentPage ?: return@remember null
        val sameJilidNext = allMethodPages
            .filter { it.jilid == page.jilid && it.pageNumber > page.pageNumber }
            .minByOrNull { it.pageNumber }
        if (sameJilidNext != null) {
            sameJilidNext.jilid to sameJilidNext.pageNumber
        } else {
            val nextJilidFirst = allMethodPages
                .filter { it.jilid > page.jilid }
                .minWithOrNull(compareBy<MengajiPage> { it.jilid }.thenBy { it.pageNumber })
            nextJilidFirst?.let { it.jilid to it.pageNumber }
        }
    }

    val passedCountInMethod = remember(allMethodPages, passedPageIds) {
        allMethodPages.count { it.id in passedPageIds }
    }
    val arabicVoiceMissing = LocalArabicVoiceMissing.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("mengaji_screen")
    ) {
        val compactHeader = maxWidth < 600.dp
        val isTabletLandscape = maxWidth >= 820.dp && maxHeight >= 500.dp
        val padH = if (isTabletLandscape) 24.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1120.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = padH, vertical = if (compactHeader) 10.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactHeader) 10.dp else 10.dp)
        ) {
            MengajiHeader(
                compactHeader = compactHeader,
                selectedMethod = selectedMethod,
                passedCount = passedCountInMethod,
                totalCount = allMethodPages.size,
                onSelectMethod = { method ->
                    if (selectedMethod != method) {
                        playbackMode = SequencePlaybackMode.NONE
                        onStopSpeech()
                        selectedMethodId = method.id
                        selectedJilid = 1
                        selectedPageNumber = 1
                    }
                },
                onBack = exitCleanly
            )

            MengajiJilidAndPageBar(
                jilids = jilids,
                selectedJilid = selectedJilid,
                allMethodPages = allMethodPages,
                jilidPages = jilidPages,
                selectedPageNumber = currentPage?.pageNumber ?: 1,
                passedPageIds = passedPageIds,
                onSelectJilid = { jilid ->
                    playbackMode = SequencePlaybackMode.NONE
                    onStopSpeech()
                    selectedJilid = jilid
                    selectedPageNumber = 1
                },
                onSelectPage = { pageNum ->
                    playbackMode = SequencePlaybackMode.NONE
                    onStopSpeech()
                    selectedPageNumber = pageNum
                }
            )

            if (currentPage == null) {
                ClayGlassCard(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = 24.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Halaman bacaan belum tersedia.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ClayCocoa
                    )
                }
            } else if (isTabletLandscape) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MengajiReadingCard(
                            page = currentPage,
                            showLatin = showLatin,
                            arabicVoiceMissing = arabicVoiceMissing,
                            activeRowIndex = activeRowIndex,
                            activeColIndex = activeColIndex,
                            playbackMode = playbackMode,
                            compact = false,
                            onToggleLatin = { showLatin = !showLatin },
                            onTapTile = { r, c, audioText ->
                                playbackMode = SequencePlaybackMode.NONE
                                activeRowIndex = r
                                activeColIndex = c
                                onSpeakText(audioText)
                            },
                            onTogglePlayRow = {
                                if (playbackMode == SequencePlaybackMode.ROW) {
                                    playbackMode = SequencePlaybackMode.NONE
                                    onStopSpeech()
                                } else {
                                    playbackRunId += 1
                                    playbackMode = SequencePlaybackMode.ROW
                                }
                            },
                            onTogglePlayAll = {
                                if (playbackMode == SequencePlaybackMode.ALL) {
                                    playbackMode = SequencePlaybackMode.NONE
                                    onStopSpeech()
                                } else {
                                    playbackRunId += 1
                                    playbackMode = SequencePlaybackMode.ALL
                                }
                            }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MengajiRecordCompareCard(
                            isRecording = isRecording,
                            hasRecording = hasRecording,
                            isPlayingMine = isPlayingMine,
                            statusText = recorderStatus,
                            compact = false,
                            onToggleRecord = ::toggleRecord,
                            onTogglePlayMine = ::togglePlayOwnVoice,
                            onPlayTeacher = ::playTeacherExample
                        )

                        MengajiStampFooterCard(
                            isPassed = currentPage.id in passedPageIds,
                            justPassedNotice = justPassedNotice,
                            hasNextPage = nextTarget != null,
                            onRepeat = ::repeatPage,
                            onMarkPassed = {
                                playbackMode = SequencePlaybackMode.NONE
                                onStopSpeech()
                                val awardedStar = onMarkPagePassed(currentPage.id)
                                justPassedNotice = if (awardedStar) {
                                    "+1 ★ Masyaallah! Halaman ini lulus."
                                } else {
                                    "Halaman ini sudah ditandai lulus ★."
                                }
                            },
                            onGoNextPage = {
                                val next = nextTarget ?: return@MengajiStampFooterCard
                                playbackMode = SequencePlaybackMode.NONE
                                onStopSpeech()
                                selectedJilid = next.first
                                selectedPageNumber = next.second
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MengajiReadingCard(
                        page = currentPage,
                        showLatin = showLatin,
                        arabicVoiceMissing = arabicVoiceMissing,
                        activeRowIndex = activeRowIndex,
                        activeColIndex = activeColIndex,
                        playbackMode = playbackMode,
                        compact = compactHeader,
                        onToggleLatin = { showLatin = !showLatin },
                        onTapTile = { r, c, audioText ->
                            playbackMode = SequencePlaybackMode.NONE
                            activeRowIndex = r
                            activeColIndex = c
                            onSpeakText(audioText)
                        },
                        onTogglePlayRow = {
                            if (playbackMode == SequencePlaybackMode.ROW) {
                                playbackMode = SequencePlaybackMode.NONE
                                onStopSpeech()
                            } else {
                                playbackRunId += 1
                                playbackMode = SequencePlaybackMode.ROW
                            }
                        },
                        onTogglePlayAll = {
                            if (playbackMode == SequencePlaybackMode.ALL) {
                                playbackMode = SequencePlaybackMode.NONE
                                onStopSpeech()
                            } else {
                                playbackRunId += 1
                                playbackMode = SequencePlaybackMode.ALL
                            }
                        }
                    )

                    MengajiRecordCompareCard(
                        isRecording = isRecording,
                        hasRecording = hasRecording,
                        isPlayingMine = isPlayingMine,
                        statusText = recorderStatus,
                        compact = compactHeader,
                        onToggleRecord = ::toggleRecord,
                        onTogglePlayMine = ::togglePlayOwnVoice,
                        onPlayTeacher = ::playTeacherExample
                    )

                    MengajiStampFooterCard(
                        isPassed = currentPage.id in passedPageIds,
                        justPassedNotice = justPassedNotice,
                        hasNextPage = nextTarget != null,
                        onRepeat = ::repeatPage,
                        onMarkPassed = {
                            playbackMode = SequencePlaybackMode.NONE
                            onStopSpeech()
                            val awardedStar = onMarkPagePassed(currentPage.id)
                            justPassedNotice = if (awardedStar) {
                                "+1 ★ Masyaallah! Halaman ini lulus."
                            } else {
                                "Halaman ini sudah ditandai lulus ★."
                            }
                        },
                        onGoNextPage = {
                            val next = nextTarget ?: return@MengajiStampFooterCard
                            playbackMode = SequencePlaybackMode.NONE
                            onStopSpeech()
                            selectedJilid = next.first
                            selectedPageNumber = next.second
                        }
                    )

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun MengajiHeader(
    compactHeader: Boolean,
    selectedMethod: MengajiMethod,
    passedCount: Int,
    totalCount: Int,
    onSelectMethod: (MengajiMethod) -> Unit,
    onBack: () -> Unit
) {
    if (compactHeader) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mengaji_header_compact"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke Pelajaran",
                    onClick = onBack,
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("mengaji_back")
                )
                Image(
                    painter = painterResource(id = R.drawable.clay_subj_mengaji),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "Belajar Mengaji",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                ClayGlassPill(
                    text = "$passedCount/$totalCount",
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    textColor = ClayCocoa,
                    icon = Icons.Rounded.Star,
                    iconTint = ClaySunnyLip
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MengajiMethod.entries.forEach { method ->
                    val selected = method == selectedMethod
                    ClayGlassCard(
                        fillColor = if (selected) ClayCocoa else ClayGlassWhite,
                        lipColor = if (selected) ClayCocoaLip else ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = if (selected) 4.dp else 3.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = { onSelectMethod(method) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .testTag("mengaji_method_${method.id}")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = method.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (selected) SurfaceWhite else ClayCocoa,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mengaji_header_wide"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali ke Pelajaran",
                onClick = onBack,
                fillColor = ClayGlassWhite,
                iconTint = ClayCocoa,
                modifier = Modifier.testTag("mengaji_back")
            )
            Image(
                painter = painterResource(id = R.drawable.clay_subj_mengaji),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "Belajar Mengaji",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MengajiMethod.entries.forEach { method ->
                    val selected = method == selectedMethod
                    ClayGlassCard(
                        fillColor = if (selected) ClayCocoa else ClayGlassWhite,
                        lipColor = if (selected) ClayCocoaLip else ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = if (selected) 4.dp else 3.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        onClick = { onSelectMethod(method) },
                        modifier = Modifier
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .testTag("mengaji_method_${method.id}")
                    ) {
                        Text(
                            text = method.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (selected) SurfaceWhite else ClayCocoa,
                            maxLines = 1
                        )
                    }
                }
            }
            ClayGlassPill(
                text = "$passedCount/$totalCount Lulus",
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                textColor = ClayCocoa,
                icon = Icons.Rounded.Star,
                iconTint = ClaySunnyLip
            )
        }
    }
}

@Composable
private fun MengajiJilidAndPageBar(
    jilids: List<Int>,
    selectedJilid: Int,
    allMethodPages: List<MengajiPage>,
    jilidPages: List<MengajiPage>,
    selectedPageNumber: Int,
    passedPageIds: Set<String>,
    onSelectJilid: (Int) -> Unit,
    onSelectPage: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            jilids.forEach { jilid ->
                val selected = jilid == selectedJilid
                val pagesInJilid = allMethodPages.filter { it.jilid == jilid }
                val allPassed = pagesInJilid.isNotEmpty() && pagesInJilid.all { it.id in passedPageIds }
                ClayGlassCard(
                    fillColor = when {
                        selected -> ClayMintTint
                        allPassed -> ClaySunnyTint
                        else -> ClayGlassWhite
                    },
                    lipColor = when {
                        selected -> ClaySunnyLip
                        allPassed -> ClaySunnyTintLip
                        else -> ClayCardLip
                    },
                    cornerRadius = 18.dp,
                    lipHeight = if (selected) 5.dp else 3.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = { onSelectJilid(jilid) },
                    modifier = Modifier
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .testTag("mengaji_jilid_$jilid")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Jilid $jilid",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1
                        )
                        if (allPassed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Jilid $jilid selesai",
                                tint = ForestTeal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            jilidPages.forEach { page ->
                val selected = page.pageNumber == selectedPageNumber
                val passed = page.id in passedPageIds
                ClayGlassCard(
                    fillColor = when {
                        selected -> ClayCocoa
                        passed -> ClayMintTint
                        else -> ClayGlassWhite
                    },
                    lipColor = when {
                        selected -> ClayCocoaLip
                        passed -> ClayMintTintLip
                        else -> ClayCardLip
                    },
                    cornerRadius = 16.dp,
                    lipHeight = if (selected) 4.dp else 3.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = { onSelectPage(page.pageNumber) },
                    modifier = Modifier
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .testTag("mengaji_page_${page.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Hal ${page.pageNumber}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) SurfaceWhite else ClayCocoa,
                            maxLines = 1
                        )
                        if (passed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Halaman ${page.pageNumber} lulus",
                                tint = if (selected) ClaySunnyYellow else ForestTeal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MengajiReadingCard(
    page: MengajiPage,
    showLatin: Boolean,
    arabicVoiceMissing: Boolean,
    activeRowIndex: Int,
    activeColIndex: Int,
    playbackMode: SequencePlaybackMode,
    compact: Boolean,
    onToggleLatin: () -> Unit,
    onTapTile: (Int, Int, String) -> Unit,
    onTogglePlayRow: () -> Unit,
    onTogglePlayAll: () -> Unit
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 28.dp,
        lipHeight = 6.dp,
        contentPadding = PaddingValues(if (compact) 14.dp else 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_reading_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title + Tampilkan Latin toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Jilid ${page.jilid} · Halaman ${page.pageNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ForestTeal
                    )
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ClayGlassCard(
                    fillColor = if (showLatin) ClayMintTint else ClayCreamCanvas,
                    lipColor = if (showLatin) ClayMintTintLip else ClayCardLip,
                    cornerRadius = 999.dp,
                    lipHeight = 3.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = onToggleLatin,
                    modifier = Modifier
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .testTag("mengaji_toggle_latin")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (showLatin) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (showLatin) "Latin: Aktif" else "Tampilkan Latin",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1
                        )
                    }
                }
            }

            // Pokok bahasan banner
            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 18.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pokok Bahasan",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa.copy(alpha = 0.72f)
                    )
                    Text(
                        text = page.pokokBahasan,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ClayCocoa
                    )
                }
            }

            if (arabicVoiceMissing) {
                ClayGlassCard(
                    fillColor = ClayAmberTint,
                    lipColor = ClayAmberTintLip,
                    cornerRadius = 16.dp,
                    lipHeight = 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mengaji_arabic_voice_notice")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Suara contoh Arab belum tersedia di perangkat ini. Gunakan bacaan Latin atau dampingan guru/orang tua.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ClayCocoa
                        )
                    }
                }
            }

            // Teacher pointer controls: Putar Baris & Baca Berurutan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isPlayingRow = playbackMode == SequencePlaybackMode.ROW
                val isPlayingAll = playbackMode == SequencePlaybackMode.ALL
                MengajiActionButton(
                    text = if (isPlayingRow) "Berhenti" else "Putar Baris",
                    onClick = onTogglePlayRow,
                    fillColor = if (isPlayingRow) TerracottaCoral else ClayMintTint,
                    lipColor = if (isPlayingRow) ClayCoralLip else ClayMintTintLip,
                    textColor = if (isPlayingRow) SurfaceWhite else ClayCocoa,
                    leadingIcon = if (isPlayingRow) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("mengaji_play_row_btn")
                )
                MengajiActionButton(
                    text = if (isPlayingAll) "Berhenti" else "Baca Berurutan",
                    onClick = onTogglePlayAll,
                    fillColor = if (isPlayingAll) TerracottaCoral else ClaySunnyYellow,
                    lipColor = if (isPlayingAll) ClayCoralLip else ClaySunnyLip,
                    textColor = if (isPlayingAll) SurfaceWhite else ClayCocoa,
                    leadingIcon = if (isPlayingAll) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .testTag("mengaji_play_sequence_btn")
                )
            }

            // RTL Arabic Reading Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mengaji_rtl_board"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                page.rows.forEachIndexed { rowIdx, row ->
                    val maxArabicLen = row.maxOfOrNull { it.arabic.length } ?: 2
                    val arabicFontSize = when {
                        maxArabicLen > 14 -> if (compact) 19.sp else 23.sp
                        maxArabicLen >= 10 || row.size >= 4 -> if (compact) 21.sp else 26.sp
                        maxArabicLen >= 6 -> if (compact) 23.sp else 30.sp
                        else -> if (compact) 28.sp else 34.sp
                    }
                    val arabicLineHeight = (arabicFontSize.value * 1.6f).sp

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .testTag("mengaji_row_$rowIdx"),
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                        ) {
                            row.forEachIndexed { colIdx, tile ->
                                val isHighlighted = rowIdx == activeRowIndex && colIdx == activeColIndex
                                ClayGlassCard(
                                    fillColor = if (isHighlighted) ClaySunnyTint else ClayCreamCanvas,
                                    lipColor = if (isHighlighted) ClaySunnyLip else ClayCardLip,
                                    cornerRadius = 20.dp,
                                    lipHeight = if (isHighlighted) 6.dp else 4.dp,
                                    contentPadding = PaddingValues(
                                        horizontal = if (compact) 6.dp else 10.dp,
                                        vertical = if (compact) 10.dp else 10.dp
                                    ),
                                    onClick = { onTapTile(rowIdx, colIdx, tile.audioText) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = if (showLatin) 78.dp else 64.dp)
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
                                            Text(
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
private fun MengajiRecordCompareCard(
    isRecording: Boolean,
    hasRecording: Boolean,
    isPlayingMine: Boolean,
    statusText: String,
    compact: Boolean,
    onToggleRecord: () -> Unit,
    onTogglePlayMine: () -> Unit,
    onPlayTeacher: () -> Unit
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 26.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(if (compact) 14.dp else 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_record_bar")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Rekam & Bandingkan Suara",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )

            ClayGlassButton(
                text = if (isRecording) "Berhenti Merekam" else "Rekam Suara",
                onClick = onToggleRecord,
                fillColor = if (isRecording) TerracottaCoral else ClayMintGreen,
                lipColor = if (isRecording) ClayCoralLip else ClayMintLip,
                textColor = if (isRecording) SurfaceWhite else ClayCocoa,
                leadingIcon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                height = 54.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mengaji_record_btn")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MengajiActionButton(
                    text = if (isPlayingMine) "Berhenti" else "Dengar Suaraku",
                    onClick = onTogglePlayMine,
                    enabled = hasRecording && !isRecording,
                    fillColor = if (hasRecording && !isRecording) ClaySunnyTint else ClayCreamCanvas,
                    lipColor = if (hasRecording && !isRecording) ClaySunnyTintLip else ClayCardLip,
                    textColor = ClayCocoa,
                    leadingIcon = if (isPlayingMine) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("mengaji_playback_btn")
                )
                MengajiActionButton(
                    text = "Dengar Contoh Guru",
                    onClick = onPlayTeacher,
                    fillColor = ClayMintTint,
                    lipColor = ClayMintTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .testTag("mengaji_teacher_btn")
                )
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun MengajiStampFooterCard(
    isPassed: Boolean,
    justPassedNotice: String?,
    hasNextPage: Boolean,
    onRepeat: () -> Unit,
    onMarkPassed: () -> Unit,
    onGoNextPage: () -> Unit
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 26.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mengaji_stamp_footer")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Cap Lulus Orang Tua / Guru",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MengajiActionButton(
                    text = "Ulangi Lagi",
                    onClick = onRepeat,
                    fillColor = ClayCoralTint,
                    lipColor = ClayCoralTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Refresh,
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .testTag("mengaji_repeat_btn")
                )
                MengajiActionButton(
                    text = if (isPassed) "Sudah Lulus ★" else "Lulus Halaman Ini ★",
                    onClick = onMarkPassed,
                    fillColor = if (isPassed) ClayMintTint else ClaySunnyYellow,
                    lipColor = if (isPassed) ClayMintTintLip else ClaySunnyLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.CheckCircle,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .testTag("mengaji_pass_btn")
                )
            }

            if (justPassedNotice != null) {
                ClayGlassCard(
                    fillColor = ClayMintTint,
                    lipColor = ClayMintTintLip,
                    cornerRadius = 18.dp,
                    lipHeight = 3.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mengaji_passed_banner")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = justPassedNotice,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        if (hasNextPage) {
                            ClayGlassButton(
                                text = "Halaman Berikutnya",
                                onClick = onGoNextPage,
                                fillColor = ClayCocoa,
                                lipColor = ClayCocoaLip,
                                textColor = SurfaceWhite,
                                leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                height = 48.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mengaji_next_page_btn")
                            )
                        }
                    }
                }
            }

            Text(
                text = "Untuk ketepatan makhraj dan tajwid, dampingi anak atau periksa bersama ustadz/ustadzah.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun MengajiActionButton(
    text: String,
    onClick: () -> Unit,
    fillColor: Color,
    lipColor: Color,
    textColor: Color,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val effectiveFill = if (enabled) fillColor else fillColor.copy(alpha = 0.52f)
    val effectiveLip = if (enabled) lipColor else lipColor.copy(alpha = 0.48f)
    val effectiveText = if (enabled) textColor else textColor.copy(alpha = 0.55f)
    ClayGlassCard(
        fillColor = effectiveFill,
        lipColor = effectiveLip,
        cornerRadius = 999.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        onClick = if (enabled) onClick else null,
        modifier = modifier.heightIn(min = HahoTokens.TouchTargetMin)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = effectiveText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = effectiveText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
