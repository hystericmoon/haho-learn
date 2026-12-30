package com.example.ui.screens

import com.example.ui.components.TitleWithCount
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.CappedFontScale
import com.example.ui.components.FitText
import com.example.ui.components.KidPose
import com.example.ui.components.HahoFriend
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoIconButton
import com.example.ui.components.ScriptText
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.isPhoneLandscape
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassRimSoft
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

/**
 * Listen & Record Yourself ("Eja & Rekam") in playful 3D Clay + Glass style.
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("speaking_practice_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)

        val tabSwitcher: @Composable (Modifier) -> Unit = { switcherMod ->
            Row(
                modifier = switcherMod
                    .clayGlassSurface(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = 3.dp
                    )
                    .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .clayGlassSurface(
                            fillColor = ClayCocoa,
                            lipColor = ClayCocoaLip,
                            cornerRadius = 999.dp,
                            lipHeight = 3.dp,
                            rimColor = ClayGlassRimSoft
                        )
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CappedFontScale {
                        FitText(
                            text = "Ucap & Rekam",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = SurfaceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .clip(CircleShape)
                        .clickable(role = Role.Tab) {
                            recorder.clearRecording()
                            onSwitchToPhonics?.invoke()
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("switch_to_phonics_tab"),
                    contentAlignment = Alignment.Center
                ) {
                    CappedFontScale {
                        FitText(
                            text = "Eja Suku Kata",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        val trackPillsRow: @Composable (Modifier) -> Unit = { pillsMod ->
            Row(
                modifier = pillsMod
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp, vertical = if (phoneLandscape) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 10.dp)
            ) {
                tracks.forEach { track ->
                    val active = track == selectedTrack
                    ClayGlassCard(
                        fillColor = if (active) ClayCocoa else ClayGlassWhite,
                        lipColor = if (active) ClayCocoaLip else ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(
                            horizontal = if (phoneLandscape) 12.dp else 16.dp,
                            vertical = if (phoneLandscape) 8.dp else 10.dp
                        ),
                        onClick = {
                            recorder.clearRecording()
                            isRecording = false
                            isPlayingMine = false
                            selectedTrack = track
                        },
                        modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin)
                    ) {
                        CappedFontScale {
                            FitText(
                                text = track.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (active) SurfaceWhite else ClayCocoa,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }

        val phraseCard: @Composable () -> Unit = {
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = if (phoneLandscape) 24.dp else 28.dp,
                lipHeight = if (phoneLandscape) 5.dp else 6.dp,
                topBandColor = ClayMintGreen,
                topBandHeight = if (phoneLandscape) 10.dp else 14.dp,
                contentPadding = PaddingValues(
                    start = if (phoneLandscape) 16.dp else 20.dp,
                    end = if (phoneLandscape) 16.dp else 20.dp,
                    top = if (phoneLandscape) 20.dp else 28.dp,
                    bottom = if (phoneLandscape) 14.dp else 20.dp
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 7.dp else 10.dp)
                ) {
                    ClayGlassPill(
                        text = selectedTrack.label,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa
                    )

                    ScriptText(
                        text = phrase.text,
                        style = (if (phoneLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
                            .copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )

                    if (phrase.transliteration.isNotBlank()) {
                        Text(
                            text = phrase.transliteration,
                            style = (if (phoneLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                                .copy(fontWeight = FontWeight.Bold),
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = phrase.meaning,
                        style = if (phoneLandscape) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                        color = ClayCocoa.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )

                    ClayGlassCard(
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        cornerRadius = 16.dp,
                        lipHeight = 3.dp,
                        contentPadding = PaddingValues(if (phoneLandscape) 10.dp else 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HahoFriend(pose = KidPose.THINK, modifier = Modifier.size(if (phoneLandscape) 48.dp else 56.dp))
                            Text(
                                text = phrase.tip,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ClayCocoa,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        val practiceActions: @Composable () -> Unit = {
            val actionHeight = if (phoneLandscape) 48.dp else 56.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                    ClayGlassButton(
                        text = "Dengar",
                        onClick = { onSpeakModel(phrase) },
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        height = actionHeight,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speaking_listen_btn")
                    )
                }
                ClayGlassButton(
                    text = if (isRecording) "Berhenti" else "Rekam",
                    onClick = { toggleRecord() },
                    fillColor = if (isRecording) TerracottaCoral else ClayCoralTint,
                    lipColor = if (isRecording) ClayCoralLip else ClayCoralTintLip,
                    textColor = if (isRecording) SurfaceWhite else ClayCocoa,
                    leadingIcon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    height = actionHeight,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("speaking_record_btn")
                )
            }

            if (hasRecording) {
                ClayGlassButton(
                    text = if (isPlayingMine) "Sedang Memutar Suaramu..." else "Dengar Suaraku",
                    onClick = {
                        if (!isPlayingMine) {
                            isPlayingMine = recorder.playRecording {
                                isPlayingMine = false
                            }
                        }
                    },
                    fillColor = ClayMintTint,
                    lipColor = ClayMintTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    height = if (phoneLandscape) 48.dp else 54.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speaking_playback_btn")
                )
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val nextBtn: @Composable () -> Unit = {
            ClayGlassButton(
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
                fillColor = if (hasRecording) ClayMintGreen else ClayCocoa,
                lipColor = if (hasRecording) ClayMintLip else ClayCocoaLip,
                textColor = if (hasRecording) ClayCocoa else SurfaceWhite,
                leadingIcon = if (currentIdx == phrases.lastIndex) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                height = if (phoneLandscape) 48.dp else 56.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speaking_next_btn")
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = if (phoneLandscape) 960.dp else 840.dp)
                .fillMaxSize()
                .padding(horizontal = if (phoneLandscape) 14.dp else 16.dp, vertical = if (phoneLandscape) 6.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 12.dp)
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
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("speaking_back")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TitleWithCount(
                        title = {
                            Text(
                                text = "Eja & Rekam",
                                style = (if (phoneLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                    .copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                        },
                        count = {
                            Text(
                                text = "Kalimat ${currentIdx + 1}/${phrases.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkMuted
                            )
                        }
                    )
                    ClayGlassProgressBar(
                        progress = (currentIdx + 1).toFloat() / phrases.size.coerceAtLeast(1),
                        fillColor = ClayMintGreen,
                        height = 10.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (phoneLandscape) {
                // Single merged row for tab switcher + language track pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onSwitchToPhonics != null) {
                        tabSwitcher(Modifier.weight(0.46f))
                    }
                    trackPillsRow(Modifier.weight(if (onSwitchToPhonics != null) 0.54f else 1f))
                }

                // Side-by-side phrase card (left) + recording actions & next button (right)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        phraseCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                        ) {
                            practiceActions()
                        }
                        nextBtn()
                    }
                }
            } else {
                // Unified Clay + Glass 2-tab capsule switcher
                if (onSwitchToPhonics != null) {
                    tabSwitcher(Modifier.fillMaxWidth())
                }

                // Language track pills
                trackPillsRow(Modifier.fillMaxWidth())

                // Main phrase card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    phraseCard()
                    practiceActions()
                }

                // Bottom progress button
                nextBtn()
            }
        }
    }
}
