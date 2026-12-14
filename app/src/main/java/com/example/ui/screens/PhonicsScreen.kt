package com.example.ui.screens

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.sp
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.PhonicsMode
import com.example.ui.PhonicsUiState
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.FeedbackCorrectBg
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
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
            .notebookDotBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val tablet = layout != HahoLayout.COMPACT
        // Tablets and landscape phones: everything below the top bar scrolls and "Kata Berikutnya"
        // sits right under the practice card. Portrait phones keep it pinned at the bottom.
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
                HahoTile(
                    fillColor = PastelButter,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowLarge,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PaperCraftBuddy(
                            buddy = PaperBuddy.PAPER_AIRPLANE,
                            pose = KomoPose.CHEERING,
                            size = 104.dp,
                            animate = true
                        )
                        Text(
                            text = "Masyaallah, Lafalmu Makin Jelas!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPurple,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Kamu sudah berlatih ${state.cards.size} kata ${state.mode.label} hari ini.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkPurpleMuted,
                            textAlign = TextAlign.Center
                        )
                        HahoStickerBadge(
                            text = "+2 Bintang Bonus Latihan",
                            fillColor = SunYellow,
                            icon = Icons.Rounded.Star
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HahoButton(
                                text = "Kata Baru",
                                onClick = onReplay,
                                fillColor = PastelMint,
                                leadingIcon = Icons.Rounded.Replay,
                                shadowSize = HahoTokens.ShadowSmall,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phonics_replay_button")
                            )
                            HahoButton(
                                text = "Kembali",
                                onClick = onExit,
                                fillColor = SurfaceWhite,
                                shadowSize = HahoTokens.ShadowSmall,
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
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Beranda",
                        onClick = onExit,
                        fillColor = SurfaceWhite,
                        modifier = Modifier.testTag("phonics_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Latihan Eja & Lafal",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPurple
                        )
                        HahoProgressBar(
                            progress = progress,
                            fillColor = KomoGreen,
                            height = 12.dp,
                            label = "${state.currentIndex + 1}/${state.cards.size}"
                        )
                    }
                }

                if (onSwitchToSpeaking != null) {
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
                                .background(Color.Transparent, CircleShape)
                                .clickable(role = Role.Tab, onClick = onSwitchToSpeaking)
                                .padding(vertical = 10.dp)
                                .testTag("switch_to_speaking_tab"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Ucap & Rekam",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkNavy,
                                maxLines = 1
                            )
                        }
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
                                text = "Eja Suku Kata",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SurfaceWhite,
                                maxLines = 1
                            )
                        }
                    }
                }

                val modeSwitcher: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PhonicsMode.entries.forEach { mode ->
                            val active = state.mode == mode
                            HahoTile(
                                fillColor = if (active) {
                                    if (mode == PhonicsMode.INDONESIAN_SYLLABLES) PastelSky else PastelPink
                                } else SurfaceWhite,
                                cornerRadius = HahoTokens.RadiusPill,
                                shadowSize = if (active) HahoTokens.ShadowSmall else 2.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                onClick = { onSwitchMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phonics_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkPurple,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                if (!nextInline) modeSwitcher()

                // Scrollable Phonics Card
                if (card != null) {
                    val nextButton: @Composable () -> Unit = {
                        HahoButton(
                            text = if (state.currentIndex + 1 < state.cards.size) "Kata Berikutnya" else "Selesai & Ambil Bintang",
                            onClick = onNextCard,
                            fillColor = if (state.isMatched) KomoGreen else SunYellow,
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            shadowSize = HahoTokens.ShadowMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (tablet) Modifier.heightIn(min = 72.dp + HahoTokens.ShadowMedium) else Modifier)
                                .testTag("phonics_next_button")
                        )
                    }
                    val meaningBox: @Composable () -> Unit = {
                                // Meaning & Example Sentence
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                                        .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Arti: ${card.meaning}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InkPurple
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "\"${card.exampleSentence}\"",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = InkPurpleMuted,
                                                modifier = Modifier.weight(1f)
                                            )
                                            HahoIconButton(
                                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Dengar contoh kalimat",
                                                onClick = onSpeakSentence,
                                                fillColor = SurfaceWhite,
                                                size = HahoTokens.TouchTargetMin
                                            )
                                        }
                                    }
                                }
                    }
                    val practiceTile: @Composable () -> Unit = {
                        HahoTile(
                            fillColor = if (state.isMatched) FeedbackCorrectBg else PastelButter,
                            cornerRadius = HahoTokens.RadiusLarge,
                            shadowSize = HahoTokens.ShadowMedium,
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkPurple,
                                    textAlign = TextAlign.Center
                                )

                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val tabletMinHeight =
                                        if (tablet) Modifier.heightIn(min = 64.dp + HahoTokens.ShadowSmall) else Modifier
                                    val micButton: @Composable (Modifier) -> Unit = { sizing ->
                                        HahoButton(
                                            text = if (state.isListening) "Mendengarkan..." else "Ucapkan (Mikrofon)",
                                            onClick = { requestMicAndListen() },
                                            fillColor = if (state.isListening) KomoOrange else PastelMint,
                                            leadingIcon = if (state.isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                            shadowSize = HahoTokens.ShadowSmall,
                                            modifier = sizing.then(tabletMinHeight).testTag("phonics_mic_button")
                                        )
                                    }
                                    val selfCheckButton: @Composable (Modifier) -> Unit = { sizing ->
                                        HahoButton(
                                            text = "Sudah Ucapkan",
                                            onClick = onMarkSelfPracticed,
                                            fillColor = SurfaceWhite,
                                            leadingIcon = Icons.Rounded.CheckCircle,
                                            shadowSize = HahoTokens.ShadowSmall,
                                            modifier = sizing.then(tabletMinHeight).testTag("phonics_self_check_button")
                                        )
                                    }
                                    // Below this width the two buttons stack (narrow phones, large font).
                                    if (maxWidth < PHONICS_BUTTONS_STACK_BELOW) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            micButton(Modifier.fillMaxWidth())
                                            selfCheckButton(Modifier.fillMaxWidth())
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        HahoTile(
                            fillColor = SurfaceWhite,
                            cornerRadius = HahoTokens.RadiusLarge,
                            shadowSize = HahoTokens.ShadowLarge,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HahoStickerBadge(
                                    text = if (card.isEnglish) "Lafal Bahasa Inggris" else "Eja Suku Kata Indonesia",
                                    fillColor = if (card.isEnglish) PastelPink else PastelSky,
                                    icon = Icons.Rounded.Hearing
                                )

                                Text(
                                    text = card.word,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (tablet) 52.sp else 36.sp,
                                        lineHeight = if (tablet) 60.sp else 44.sp
                                    ),
                                    color = InkPurple,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Cara baca: ${card.phoneticGuide}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPurpleMuted,
                                    textAlign = TextAlign.Center
                                )

                                // Tappable Syllable Tiles!
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Ketuk setiap suku kata untuk mendengar:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPurpleMuted
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        card.syllables.forEachIndexed { idx, syl ->
                                            val tileColor = when (idx % 4) {
                                                0 -> PastelButter
                                                1 -> PastelMint
                                                2 -> PastelPeach
                                                else -> PastelLilac
                                            }
                                            HahoTile(
                                                fillColor = tileColor,
                                                cornerRadius = HahoTokens.RadiusMedium,
                                                shadowSize = HahoTokens.ShadowSmall,
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                                onClick = { onSpeakSyllable(syl) },
                                                modifier = Modifier
                                                    .heightIn(min = if (tablet) 64.dp else 48.dp)
                                                    .testTag("phonics_syllable_$idx")
                                            ) {
                                                Box(
                                                    modifier = Modifier.heightIn(min = if (tablet) 40.dp else 0.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                Text(
                                                    text = syl,
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = InkPurple
                                                )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Listen Normal vs Listen Slow
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HahoButton(
                                        text = "Dengar Biasa",
                                        onClick = { onSpeakWord(false) },
                                        fillColor = SunYellow,
                                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                                        shadowSize = HahoTokens.ShadowSmall,
                                        modifier = Modifier
                                            .weight(1f)
                                            .then(if (tablet) Modifier.heightIn(min = 64.dp + HahoTokens.ShadowSmall) else Modifier)
                                            .testTag("phonics_listen_normal")
                                    )
                                    HahoButton(
                                        text = "Dengar Pelan",
                                        onClick = { onSpeakWord(true) },
                                        fillColor = PastelButter,
                                        leadingIcon = Icons.Rounded.SlowMotionVideo,
                                        shadowSize = HahoTokens.ShadowSmall,
                                        modifier = Modifier
                                            .weight(1f)
                                            .then(if (tablet) Modifier.heightIn(min = 64.dp + HahoTokens.ShadowSmall) else Modifier)
                                            .testTag("phonics_listen_slow")
                                    )
                                }

                                if (withMeaning) meaningBox()
                            }
                        }
                    }
                    if (layout == HahoLayout.TABLET_LANDSCAPE) {
                        // Two panes: word card | meaning, practice, next. Fits 1024x696 without scrolling.
                        modeSwitcher()
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) { wordTile(false) }
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HahoTile(
                                    fillColor = SurfaceWhite,
                                    cornerRadius = HahoTokens.RadiusLarge,
                                    shadowSize = HahoTokens.ShadowMedium,
                                    contentPadding = PaddingValues(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { meaningBox() }
                                practiceTile()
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
                            if (nextInline) modeSwitcher()
                            wordTile(true)
                            practiceTile()
                            if (nextInline) nextButton()
                        }
                        if (!nextInline) nextButton()
                    }
                }
            }
        }
    }
}

/** Width below which the phonics mic and self-check buttons stack (phone-small, phone-font130; phone-land and tablets keep the Row). */
private val PHONICS_BUTTONS_STACK_BELOW = 400.dp
