package com.example.ui.screens

import com.example.ui.components.TitleWithCount
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.CappedFontScale
import com.example.ui.components.FitText
import com.example.ui.components.KidPose
import com.example.ui.components.HahoFriend
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.PhonicsMode
import com.example.ui.PhonicsUiState
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.hahoLayout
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
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClayPeachTint
import com.example.ui.theme.ClayPeachTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhonicsScreen(
    state: PhonicsUiState,
    onExit: () -> Unit,
    onSwitchMode: (PhonicsMode) -> Unit,
    onSpeakWord: (Boolean) -> Unit,
    onSpeakSentence: () -> Unit,
    onSpeakSyllable: (String) -> Unit,
    onListeningChanged: (Boolean, String?) -> Unit,
    onSpeechResult: (List<String>) -> Unit,
    onMarkSelfPracticed: () -> Unit,
    onNextCard: () -> Unit,
    onReplay: () -> Unit,
    onSwitchToSpeaking: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val speechAvailable = remember(context) {
        try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
    }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(context) {
        onDispose {
            try {
                recognizer?.cancel()
                recognizer?.destroy()
            } catch (_: Exception) {
            }
            recognizer = null
        }
    }

    fun startSpeechRecognition() {
        if (!speechAvailable) {
            onListeningChanged(
                false,
                "Fitur dengar suara belum aktif di perangkat ini. Ketuk \"Sudah Ucapkan\" setelah berlatih mandiri."
            )
            return
        }
        try {
            recognizer?.cancel()
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true, "Sedang mendengarkan... Ucapkan katanya dengan jelas!")
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    onListeningChanged(false, "Memeriksa pelafalanmu...")
                }
                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Belum terdengar jelas. Coba ucapkan lagi atau ketuk \"Sudah Ucapkan\"."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Pengenalan suara tanpa internet belum tersedia. Ketuk \"Sudah Ucapkan\" untuk lanjut."
                        else -> "Mikrofon siap dicoba lagi, atau ketuk \"Sudah Ucapkan\" untuk latihan mandiri."
                    }
                    onListeningChanged(false, msg)
                }
                override fun onResults(results: Bundle?) {
                    val matches = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                    if (matches.isNotEmpty()) {
                        onSpeechResult(matches)
                    } else {
                        onListeningChanged(false, "Suara belum tertangkap jelas. Yuk, coba lagi!")
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, state.mode.localeTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            sr.startListening(intent)
            onListeningChanged(true, "Sedang mendengarkan... Ucapkan sekarang!")
        } catch (_: Exception) {
            onListeningChanged(
                false,
                "Fitur dengar suara belum tersedia di perangkat ini. Ketuk \"Sudah Ucapkan\" untuk berlatih mandiri."
            )
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechRecognition()
        } else {
            onListeningChanged(
                false,
                "Izin mikrofon belum diberikan. Kamu tetap bisa mendengar contoh suara dan mengetuk \"Sudah Ucapkan\"."
            )
        }
    }

    fun requestMicAndListen() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startSpeechRecognition()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val tablet = layout != HahoLayout.COMPACT
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val nextInline = tablet || maxWidth > maxHeight
        if (state.isComplete) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 520.dp)
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ClayGlassCard(
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    cornerRadius = 30.dp,
                    lipHeight = 7.dp,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HahoFriend(pose = KidPose.HAPPY, modifier = Modifier.size(104.dp))
                        Text(
                            text = "Masyaallah, Lafalmu Makin Jelas!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Kamu sudah berlatih ${state.cards.size} kata ${state.mode.label} hari ini.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                        ClayGlassPill(
                            text = "+2 Bintang Bonus Latihan",
                            fillColor = ClaySunnyYellow,
                            lipColor = ClaySunnyLip,
                            textColor = ClayCocoa,
                            icon = Icons.Rounded.Star
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayGlassButton(
                                text = "Kata Baru",
                                onClick = onReplay,
                                fillColor = ClayMintGreen,
                                lipColor = ClayMintLip,
                                textColor = ClayCocoa,
                                leadingIcon = Icons.Rounded.Replay,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phonics_replay_button")
                            )
                            ClayGlassButton(
                                text = "Kembali",
                                onClick = onExit,
                                fillColor = ClayCocoa,
                                lipColor = ClayCocoaLip,
                                textColor = SurfaceWhite,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phonics_done_home_button")
                            )
                        }
                    }
                }
            }
        } else {
            val card = state.currentCard
            val progress = if (state.cards.isNotEmpty()) {
                (state.currentIndex + 1).toFloat() / state.cards.size.toFloat()
            } else 0f

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (phoneLandscape) 960.dp else 760.dp)
                    .align(Alignment.TopCenter)
                    .padding(
                        horizontal = if (phoneLandscape) 14.dp else 16.dp,
                        vertical = if (phoneLandscape) 6.dp else 12.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Beranda",
                        onClick = onExit,
                        fillColor = ClayGlassWhite,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("phonics_back_button")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TitleWithCount(
                            title = {
                                Text(
                                    text = "Latihan Eja & Lafal",
                                    style = (if (phoneLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                        .copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                            },
                            count = {
                                Text(
                                    text = "${state.currentIndex + 1}/${state.cards.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkMuted
                                )
                            }
                        )
                        ClayGlassProgressBar(
                            progress = progress,
                            fillColor = ClayMintGreen,
                            height = if (phoneLandscape) 10.dp else 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                val studioTabSwitcher: @Composable (Modifier) -> Unit = { switcherMod ->
                    if (onSwitchToSpeaking != null) {
                        Row(
                            modifier = switcherMod
                                .clayGlassSurface(
                                    fillColor = ClayGlassWhite,
                                    lipColor = ClayCardLip,
                                    cornerRadius = 999.dp,
                                    lipHeight = 3.dp
                                )
                                .padding(start = 5.dp, end = 5.dp, top = 4.dp, bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = HahoTokens.TouchTargetMin)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Tab, onClick = onSwitchToSpeaking)
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("switch_to_speaking_tab"),
                                contentAlignment = Alignment.Center
                            ) {
                                CappedFontScale {
                                    FitText(
                                        text = "Ucap & Rekam",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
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
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CappedFontScale {
                                    FitText(
                                        text = "Eja Suku Kata",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }

                val modeSwitcher: @Composable (Modifier) -> Unit = { modeMod ->
                    Row(
                        modifier = modeMod,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhonicsMode.entries.forEach { mode ->
                            val active = state.mode == mode
                            val (fill, lip) = when {
                                active && mode == PhonicsMode.INDONESIAN_SYLLABLES -> ClaySkyTint to ClaySkyTintLip
                                active -> ClayCoralTint to ClayCoralTintLip
                                else -> ClayGlassWhite to ClayCardLip
                            }
                            ClayGlassCard(
                                fillColor = fill,
                                lipColor = lip,
                                cornerRadius = 999.dp,
                                lipHeight = 3.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                onClick = { onSwitchMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = HahoTokens.TouchTargetMin)
                                    .testTag("phonics_mode_${mode.name.lowercase()}")
                            ) {
                                CappedFontScale {
                                    FitText(
                                        text = mode.label,
                                        style = (if (phoneLandscape) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge)
                                            .copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                if (phoneLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onSwitchToSpeaking != null) {
                            studioTabSwitcher(Modifier.weight(0.48f))
                            modeSwitcher(Modifier.weight(0.52f))
                        } else {
                            modeSwitcher(Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    studioTabSwitcher(Modifier.fillMaxWidth())
                    if (!nextInline) modeSwitcher(Modifier.fillMaxWidth())
                }

                if (card != null) {
                    val nextButton: @Composable () -> Unit = {
                        ClayGlassButton(
                            text = if (state.currentIndex + 1 < state.cards.size) "Kata Berikutnya" else "Selesai & Ambil Bintang",
                            onClick = onNextCard,
                            fillColor = if (state.isMatched) ClayMintGreen else ClayCocoa,
                            lipColor = if (state.isMatched) ClayMintLip else ClayCocoaLip,
                            textColor = if (state.isMatched) ClayCocoa else SurfaceWhite,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            height = when {
                                tablet -> 64.dp
                                phoneLandscape -> 48.dp
                                else -> 56.dp
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phonics_next_button")
                        )
                    }
                    val meaningBox: @Composable () -> Unit = {
                        ClayGlassCard(
                            fillColor = ClayCreamCanvas,
                            lipColor = ClayCardLip,
                            cornerRadius = 18.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(
                                horizontal = 12.dp,
                                vertical = if (phoneLandscape) 8.dp else 12.dp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 3.dp else 6.dp)) {
                                Text(
                                    text = "Arti: ${card.meaning}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "\"${card.exampleSentence}\"",
                                        style = if (phoneLandscape) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                        color = InkMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                                        HahoIconButton(
                                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Dengar contoh kalimat",
                                            onClick = onSpeakSentence,
                                            fillColor = ClayGlassWhite,
                                            iconTint = ClayCocoa,
                                            size = HahoTokens.TouchTargetMin
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val practiceTile: @Composable () -> Unit = {
                        ClayGlassCard(
                            fillColor = if (state.isMatched) ClayMintTint else ClaySunnyTint,
                            lipColor = if (state.isMatched) ClayMintTintLip else ClaySunnyTintLip,
                            cornerRadius = if (phoneLandscape) 20.dp else 24.dp,
                            lipHeight = if (phoneLandscape) 4.dp else 5.dp,
                            contentPadding = PaddingValues(if (phoneLandscape) 10.dp else 16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 10.dp)
                            ) {
                                Text(
                                    text = state.statusMessage,
                                    style = (if (phoneLandscape) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
                                        .copy(fontWeight = FontWeight.SemiBold),
                                    color = ClayCocoa,
                                    textAlign = TextAlign.Center
                                )

                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val btnHeight = when {
                                        tablet -> 58.dp
                                        phoneLandscape -> 48.dp
                                        else -> 50.dp
                                    }
                                    val micButton: @Composable (Modifier) -> Unit = { sizing ->
                                        ClayGlassButton(
                                            text = if (state.isListening) {
                                                "Mendengarkan..."
                                            } else if (phoneLandscape) {
                                                "Ucapkan"
                                            } else {
                                                "Ucapkan (Mikrofon)"
                                            },
                                            onClick = { requestMicAndListen() },
                                            fillColor = if (state.isListening) TerracottaCoral else ClayMintGreen,
                                            lipColor = if (state.isListening) ClayCoralLip else ClayMintLip,
                                            textColor = if (state.isListening) SurfaceWhite else ClayCocoa,
                                            leadingIcon = if (state.isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                            height = btnHeight,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = sizing.testTag("phonics_mic_button")
                                        )
                                    }
                                    val selfCheckButton: @Composable (Modifier) -> Unit = { sizing ->
                                        ClayGlassButton(
                                            text = "Sudah Ucapkan",
                                            onClick = onMarkSelfPracticed,
                                            fillColor = SurfaceWhite,
                                            lipColor = ClayCardLip,
                                            textColor = ClayCocoa,
                                            leadingIcon = Icons.Rounded.CheckCircle,
                                            height = btnHeight,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = sizing.testTag("phonics_self_check_button")
                                        )
                                    }
                                    val stackBelow = if (phoneLandscape) 320.dp else PHONICS_BUTTONS_STACK_BELOW
                                    if (maxWidth < stackBelow) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            micButton(Modifier.fillMaxWidth())
                                            selfCheckButton(Modifier.fillMaxWidth())
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            micButton(Modifier.weight(1f))
                                            selfCheckButton(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val wordTile: @Composable (Boolean) -> Unit = { withMeaning ->
                        ClayGlassCard(
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            cornerRadius = if (phoneLandscape) 22.dp else 26.dp,
                            lipHeight = if (phoneLandscape) 4.dp else 6.dp,
                            contentPadding = PaddingValues(
                                horizontal = if (phoneLandscape) 14.dp else 18.dp,
                                vertical = if (phoneLandscape) 10.dp else 18.dp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 12.dp)
                            ) {
                                ClayGlassPill(
                                    text = if (card.isEnglish) "Lafal Bahasa Inggris" else "Eja Suku Kata Indonesia",
                                    fillColor = if (card.isEnglish) ClayCoralTint else ClaySkyTint,
                                    lipColor = if (card.isEnglish) ClayCoralTintLip else ClaySkyTintLip,
                                    textColor = ClayCocoa,
                                    icon = Icons.Rounded.Hearing
                                )

                                Text(
                                    text = card.word,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = when {
                                            tablet -> 52.sp
                                            phoneLandscape -> 30.sp
                                            else -> 36.sp
                                        },
                                        lineHeight = when {
                                            tablet -> 60.sp
                                            phoneLandscape -> 36.sp
                                            else -> 44.sp
                                        }
                                    ),
                                    color = ClayCocoa,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Cara baca: ${card.phoneticGuide}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkMuted,
                                    textAlign = TextAlign.Center
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 4.dp else 6.dp)
                                ) {
                                    if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED && !phoneLandscape) {
                                        Text(
                                            text = "Ketuk setiap suku kata untuk mendengar:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkMuted
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        card.syllables.forEachIndexed { idx, syl ->
                                            val (fill, lip) = when (idx % 4) {
                                                0 -> ClaySunnyTint to ClaySunnyTintLip
                                                1 -> ClayMintTint to ClayMintTintLip
                                                2 -> ClayPeachTint to ClayPeachTintLip
                                                else -> ClayLavenderTint to ClayLavenderTintLip
                                            }
                                            ClayGlassCard(
                                                fillColor = fill,
                                                lipColor = lip,
                                                cornerRadius = 16.dp,
                                                lipHeight = 3.dp,
                                                contentPadding = PaddingValues(
                                                    horizontal = if (phoneLandscape) 14.dp else 16.dp,
                                                    vertical = if (phoneLandscape) 8.dp else 12.dp
                                                ),
                                                onClick = { onSpeakSyllable(syl) },
                                                modifier = Modifier
                                                    .widthIn(min = 52.dp)
                                                    .heightIn(min = if (tablet) 62.dp else 48.dp)
                                                    .testTag("phonics_syllable_$idx")
                                            ) {
                                                Box(
                                                    modifier = Modifier.heightIn(min = if (tablet) 36.dp else 0.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = syl,
                                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = ClayCocoa
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ClayGlassButton(
                                            text = "Biasa",
                                            onClick = { onSpeakWord(false) },
                                            fillColor = ClaySunnyYellow,
                                            lipColor = ClaySunnyLip,
                                            textColor = ClayCocoa,
                                            leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                                            height = when {
                                                tablet -> 58.dp
                                                phoneLandscape -> 48.dp
                                                else -> 50.dp
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("phonics_listen_normal")
                                        )
                                        ClayGlassButton(
                                            text = "Pelan",
                                            onClick = { onSpeakWord(true) },
                                            fillColor = ClaySunnyTint,
                                            lipColor = ClaySunnyTintLip,
                                            textColor = ClayCocoa,
                                            leadingIcon = Icons.Rounded.SlowMotionVideo,
                                            height = when {
                                                tablet -> 58.dp
                                                phoneLandscape -> 48.dp
                                                else -> 50.dp
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("phonics_listen_slow")
                                        )
                                    }
                                }

                                if (withMeaning) meaningBox()
                            }
                        }
                    }
                    if (layout == HahoLayout.TABLET_LANDSCAPE || phoneLandscape) {
                        if (!phoneLandscape) modeSwitcher(Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 12.dp else 16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 12.dp)
                            ) { wordTile(false) }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 12.dp)
                                ) {
                                    meaningBox()
                                    practiceTile()
                                }
                                nextButton()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (nextInline) modeSwitcher(Modifier.fillMaxWidth())
                            wordTile(true)
                            practiceTile()
                        }
                        nextButton()
                    }
                }
            }
        }
    }
}

private val PHONICS_BUTTONS_STACK_BELOW = 460.dp
