package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.OfflineAudioRecorder
import com.example.data.SpeakingCatalog
import com.example.data.SpeakingPhrase
import com.example.data.SpeakingTrack
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.ScriptText
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

/**
 * Listen & Record Yourself ("Latihan Ucap & Rekam").
 * 100% offline local recording so kids can listen to a model phrase, record their own voice,
 * and play it back right away to build speaking confidence in English, Arabic, and Indonesian.
 */
@Composable
fun SpeakingPracticeScreen(
    kelas: Int,
    arabicEnabled: Boolean,
    bainaYadaikEnabled: Boolean,
    onExit: () -> Unit,
    onSpeakModel: (SpeakingPhrase) -> Unit,
    onCompletedTrack: () -> Unit,
    onSwitchToPhonics: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val recorder = remember(context) { OfflineAudioRecorder(context) }
    DisposableEffect(recorder) {
        onDispose { recorder.release() }
    }

    val tracks = remember(arabicEnabled, bainaYadaikEnabled) {
        SpeakingCatalog.tracksFor(arabicEnabled, bainaYadaikEnabled)
    }
    var selectedTrack by remember(tracks) { mutableStateOf(tracks.first()) }
    val phrases = remember(selectedTrack, kelas) { SpeakingCatalog.phrasesFor(selectedTrack, kelas) }
    var currentIdx by remember(selectedTrack) { mutableIntStateOf(0) }
    val phrase = phrases[currentIdx.coerceIn(0, phrases.lastIndex)]

    var isRecording by remember { mutableStateOf(false) }
    var hasRecording by remember(phrase.id) { mutableStateOf(false) }
    var isPlayingMine by remember { mutableStateOf(false) }
    var statusText by remember(phrase.id) {
        mutableStateOf("1) Dengarkan contoh dulu, lalu 2) rekam suaramu sendiri!")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.startRecording()) {
                isRecording = true
                hasRecording = false
                statusText = "Sedang merekam... Ucapkan kalimatnya dengan jelas, lalu ketuk Berhenti."
            } else {
                statusText = "Mikrofon sedang tidak tersedia. Kamu tetap bisa berlatih bersuara lantang!"
            }
        } else {
            statusText = "Izin mikrofon belum aktif. Kamu tetap bisa menirukan kalimat dengan lantang!"
        }
    }

    fun toggleRecord() {
        if (isRecording) {
            hasRecording = recorder.stopRecording()
            isRecording = false
            statusText = if (hasRecording) {
                "Rekaman tersimpan sementara! Ketuk 'Dengar Suaraku' untuk membandingkan."
            } else {
                "Rekaman belum terekam. Coba tekan Rekam lagi, ya!"
            }
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                if (recorder.startRecording()) {
                    isRecording = true
                    hasRecording = false
                    statusText = "Sedang merekam... Ucapkan kalimatnya dengan jelas, lalu ketuk Berhenti."
                } else {
                    statusText = "Mikrofon tidak dapat dibuka. Kamu tetap bisa menirukan kalimatnya!"
                }
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasCream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("speaking_practice_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke Studio",
                    onClick = {
                        recorder.clearRecording()
                        onExit()
                    },
                    fillColor = InkBlack,
                    iconTint = SurfaceWhite,
                    modifier = Modifier.testTag("speaking_back")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Eja & Rekam",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy
                    )
                    HahoProgressBar(
                        progress = (currentIdx + 1).toFloat() / phrases.size.coerceAtLeast(1),
                        fillColor = AquaPrimary,
                        trackColor = SurfaceWhite,
                        height = 10.dp,
                        label = "Kalimat ${currentIdx + 1}/${phrases.size}"
                    )
                }
            }

            // Sleek unified 2-tab capsule switcher (matching Karyaku!)
            if (onSwitchToPhonics != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite, CircleShape)
                        .border(HahoTokens.OutlineThin, BorderWarm, CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clip(CircleShape)
                            .background(InkBlack, CircleShape)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ucap & Rekam",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SurfaceWhite,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clip(CircleShape)
                            .background(Color.Transparent, CircleShape)
                            .clickable(role = Role.Tab) {
                                recorder.clearRecording()
                                onSwitchToPhonics()
                            }
                            .padding(vertical = 10.dp)
                            .testTag("switch_to_phonics_tab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Eja Suku Kata",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            maxLines = 1
                        )
                    }
                }
            }

            // Harmonized language track pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tracks.forEach { track ->
                    val active = track == selectedTrack
                    HahoButton(
                        text = track.label,
                        onClick = {
                            recorder.clearRecording()
                            isRecording = false
                            isPlayingMine = false
                            selectedTrack = track
                        },
                        fillColor = if (active) InkNavy else SurfaceWhite,
                        textColor = if (active) SurfaceWhite else InkNavy,
                        shadowSize = if (active) 0.dp else HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Main phrase card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HahoTile(
                    fillColor = SurfaceWhite,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowMedium,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HahoStickerBadge(text = selectedTrack.label, fillColor = SunnyYellow, textColor = InkNavy)

                        ScriptText(
                            text = phrase.text,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkNavy
                        )

                        if (phrase.transliteration.isNotBlank()) {
                            Text(
                                text = phrase.transliteration,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }

                        Text(
                            text = phrase.meaning,
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkPurple,
                            textAlign = TextAlign.Center
                        )

                        HahoTile(
                            fillColor = PaperWarm,
                            borderColor = BorderWarm,
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = 0.dp,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KomoMascot(pose = KomoPose.WAVING, size = 38.dp, animate = false)
                                Text(
                                    text = phrase.tip,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkNavy,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 2 crisp primary practice actions (harmonized Sunny Yellow + Soft Peach/Coral)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoButton(
                        text = "Dengar Contoh",
                        onClick = { onSpeakModel(phrase) },
                        fillColor = SunnyYellow,
                        textColor = InkNavy,
                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .testTag("speaking_listen_btn")
                    )
                    HahoButton(
                        text = if (isRecording) "Berhenti Rekam" else "Rekam Suaraku",
                        onClick = { toggleRecord() },
                        fillColor = if (isRecording) TerracottaCoral else PastelPeach,
                        textColor = if (isRecording) SurfaceWhite else InkNavy,
                        leadingIcon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .testTag("speaking_record_btn")
                    )
                }

                if (hasRecording) {
                    HahoButton(
                        text = if (isPlayingMine) "Sedang Memutar Suaramu..." else "Dengar Suaraku",
                        onClick = {
                            if (!isPlayingMine) {
                                isPlayingMine = recorder.playRecording {
                                    isPlayingMine = false
                                }
                            }
                        },
                        fillColor = PastelMint,
                        textColor = InkNavy,
                        leadingIcon = Icons.Rounded.PlayArrow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("speaking_playback_btn")
                    )
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Bottom progress button
            HahoButton(
                text = if (currentIdx == phrases.lastIndex) "Selesai & Ambil Bintang" else "Sudah Ucapkan & Lanjut",
                onClick = {
                    recorder.clearRecording()
                    isRecording = false
                    isPlayingMine = false
                    if (currentIdx == phrases.lastIndex) {
                        onCompletedTrack()
                        currentIdx = 0
                    } else {
                        currentIdx++
                    }
                },
                fillColor = if (hasRecording) KomoGreen else InkBlack,
                textColor = SurfaceWhite,
                leadingIcon = if (currentIdx == phrases.lastIndex) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .testTag("speaking_next_btn")
            )
        }
    }
}
