package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.SubjectKey
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.VocabItem
import com.example.ui.components.PlayTicketEarnedRow
import com.example.ui.ReadingUiState
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassButtonPair
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoAnswerOption
import com.example.ui.components.HahoFeedbackSheet
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.KomoHintDialog
import com.example.ui.components.ScriptText
import com.example.ui.components.StorySceneBanner
import com.example.ui.components.answerOptionState
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.isPhoneLandscape
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayEmptyStar
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ReadingScreen(
    state: ReadingUiState,
    onExit: () -> Unit,
    onSpeakPassage: () -> Unit,
    onSpeakQuestion: () -> Unit,
    onToggleHint: () -> Unit,
    onSelectOption: (String) -> Unit,
    onSubmit: () -> Unit,
    onContinue: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    if (state.isSessionComplete) {
        ReadingCompleteView(
            state = state,
            onBackHome = onExit,
            onReplay = onReplay,
            modifier = modifier
        )
        return
    }

    val lesson = state.lesson ?: return
    val question = state.currentQuestion ?: return
    val isLast = state.currentIndex == lesson.questions.lastIndex
    val progress = if (lesson.questions.isNotEmpty()) {
        (state.currentIndex + if (state.isSubmitted) 1 else 0).toFloat() / lesson.questions.size
    } else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val tablet = layout != HahoLayout.COMPACT
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val isCompactHeader = maxWidth < 600.dp
        val modeBadgeLabel = when {
            lesson.listenOnly -> "Menyimak"
            state.subject == SubjectKey.BINGGRIS -> "Bahasa Inggris"
            state.subject == SubjectKey.BARAB -> "Bahasa Arab"
            state.subject == SubjectKey.BAINA_YADAIK -> "Baina Yadaik"
            state.subject == SubjectKey.BJEPANG -> "Bahasa Jepang"
            else -> "Membaca"
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactHeader) 14.dp else 18.dp,
                    vertical = if (phoneLandscape) 6.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 12.dp)
        ) {
            // Top Header Bar
            if (isCompactHeader) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onExit,
                            fillColor = ClayGlassWhite,
                            iconTint = ClayCocoa,
                            modifier = Modifier.testTag("reading_back_button")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ClayGlassPill(
                            text = modeBadgeLabel,
                            fillColor = ClaySkyTint,
                            lipColor = ClaySkyTintLip,
                            textColor = ClayCocoa,
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            iconTint = ClayCocoa
                        )
                        HahoIconButton(
                            icon = Icons.Rounded.Lightbulb,
                            contentDescription = stringResource(R.string.cd_hint),
                            onClick = onToggleHint,
                            fillColor = if (state.showHint) ClayCoralTint else ClaySunnyTint,
                            iconTint = ClayCocoa,
                            modifier = Modifier.testTag("reading_hint_button")
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reading_header_title")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayGlassProgressBar(
                                progress = progress,
                                fillColor = ClaySkyBlue,
                                height = 12.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${state.currentIndex + 1}/${lesson.questions.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("reading_progress_counter")
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onExit,
                        fillColor = ClayGlassWhite,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("reading_back_button")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("reading_header_title")
                            )
                            ClayGlassPill(
                                text = modeBadgeLabel,
                                fillColor = ClaySkyTint,
                                lipColor = ClaySkyTintLip,
                                textColor = ClayCocoa,
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                iconTint = ClayCocoa
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayGlassProgressBar(
                                progress = progress,
                                fillColor = ClaySkyBlue,
                                height = 12.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${state.currentIndex + 1}/${lesson.questions.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("reading_progress_counter")
                            )
                        }
                    }
                    HahoIconButton(
                        icon = Icons.Rounded.Lightbulb,
                        contentDescription = stringResource(R.string.cd_hint),
                        onClick = onToggleHint,
                        fillColor = if (state.showHint) ClayCoralTint else ClaySunnyTint,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("reading_hint_button")
                    )
                }
            }

            // Landscape (tablet or wide phone): story | questions split. Tablet portrait: one centred
            // column. Phones: one column plus a "Ke pertanyaan" chip.
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val useSplit = hahoUseSplit(layout, maxWidth)
                if (useSplit) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 12.dp else 18.dp)
                    ) {
                        ReadingPassagePane(
                            lesson = lesson,
                            onSpeakPassage = onSpeakPassage,
                            canReveal = isLast && state.isSubmitted,
                            largeText = tablet,
                            compactLandscape = phoneLandscape,
                            modifier = Modifier
                                .weight(if (phoneLandscape) 0.48f else 0.54f)
                                .verticalScroll(rememberScrollState())
                        )
                        ReadingQuestionPane(
                            question = question,
                            state = state,
                            onSpeakQuestion = onSpeakQuestion,
                            onSelectOption = onSelectOption,
                            largeText = tablet,
                            compactLandscape = phoneLandscape,
                            modifier = Modifier
                                .weight(if (phoneLandscape) 0.52f else 0.46f)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    val scrollState = rememberScrollState()
                    val scope = rememberCoroutineScope()
                    var questionTop by remember { mutableIntStateOf(0) }
                    val viewportPx = with(LocalDensity.current) { maxHeight.roundToPx() }
                    val showJumpChip = !tablet && scrollState.value + viewportPx * 0.75f < questionTop
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize()
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(if (tablet) 18.dp else 14.dp)
                        ) {
                            ReadingPassagePane(
                                lesson = lesson,
                                onSpeakPassage = onSpeakPassage,
                                canReveal = isLast && state.isSubmitted,
                                largeText = tablet,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ReadingQuestionPane(
                                question = question,
                                state = state,
                                onSpeakQuestion = onSpeakQuestion,
                                onSelectOption = onSelectOption,
                                largeText = tablet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { questionTop = it.positionInParent().y.roundToInt() }
                            )
                        }
                        if (showJumpChip) {
                            ClayGlassButton(
                                text = "Ke pertanyaan",
                                onClick = { scope.launch { scrollState.animateScrollTo(questionTop) } },
                                fillColor = ClaySunnyYellow,
                                lipColor = ClaySunnyLip,
                                textColor = ClayCocoa,
                                leadingIcon = Icons.Rounded.KeyboardArrowDown,
                                height = 48.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                                    .testTag("reading_jump_to_questions")
                            )
                        }
                    }
                }
            }

            if (!state.isSubmitted) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ClayGlassButton(
                        text = "Periksa Jawaban",
                        onClick = onSubmit,
                        enabled = state.selectedOption != null,
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.Rounded.Check,
                        height = when {
                            tablet -> 64.dp
                            phoneLandscape -> 48.dp
                            else -> 56.dp
                        },
                        modifier = Modifier
                            .then(
                                if (layout == HahoLayout.TABLET_PORTRAIT) Modifier.widthIn(max = 720.dp)
                                else Modifier
                            )
                            .fillMaxWidth()
                            .testTag("reading_check_button")
                    )
                }
            }

            HahoFeedbackSheet(
                visible = state.isSubmitted,
                isCorrect = state.isCurrentCorrect,
                explanation = question.explanation,
                cpRef = question.cpRef,
                buttonLabel = if (isLast) "Selesai & Ambil Stiker" else "Lanjut",
                onContinue = onContinue,
                buttonMinHeight = if (tablet) 64.dp else Dp.Unspecified,
                large = tablet
            )
        }

        if (state.showHint && question.hint.isNotBlank()) {
            KomoHintDialog(
                title = "Petunjuk Komo",
                hint = question.hint,
                onDismiss = onToggleHint
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingPassagePane(
    lesson: ReadingLesson,
    onSpeakPassage: () -> Unit,
    modifier: Modifier = Modifier,
    /** Listen-only lessons: true once every question is answered, so the story text may be shown. */
    canReveal: Boolean = false,
    /** Tablet: 18sp story text with 1.6 line height. */
    largeText: Boolean = false,
    compactLandscape: Boolean = false
) {
    var selectedVocab by remember(lesson.id) { mutableStateOf<VocabItem?>(lesson.vocabulary.firstOrNull()) }
    var revealed by remember(lesson.id) { mutableStateOf(false) }
    var showTranslation by remember(lesson.id) { mutableStateOf(false) }
    var played by remember(lesson.id) { mutableStateOf(false) }
    val showText = !lesson.listenOnly || revealed || !IndonesianTtsSpeaker.VOICE_ENABLED
    val hasTranslation = lesson.paragraphsId.isNotEmpty() || lesson.paragraphsLatin.isNotEmpty()

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = if (compactLandscape) 20.dp else 26.dp,
        lipHeight = if (compactLandscape) 4.dp else 5.dp,
        contentPadding = PaddingValues(if (compactLandscape) 12.dp else 18.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp)) {
            StorySceneBanner(scene = lesson.scene, height = if (compactLandscape) 72.dp else 118.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lesson.title,
                    style = (if (compactLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall)
                        .copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    modifier = Modifier.weight(1f)
                )
                if (!lesson.listenOnly && IndonesianTtsSpeaker.VOICE_ENABLED) {
                    ClayGlassButton(
                        text = "Bacakan",
                        onClick = onSpeakPassage,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        height = 48.dp,
                        modifier = Modifier.testTag("reading_audio_button")
                    )
                }
            }

            if (lesson.listenOnly && IndonesianTtsSpeaker.VOICE_ENABLED) {
                Text(
                    text = "Dengarkan ceritanya baik-baik, lalu jawab pertanyaannya.",
                    style = if (compactLandscape) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    color = InkPurpleMuted
                )
                ClayGlassButton(
                    text = if (played) "Putar lagi" else "Dengarkan",
                    onClick = { played = true; onSpeakPassage() },
                    fillColor = ClaySunnyYellow,
                    lipColor = ClaySunnyLip,
                    textColor = ClayCocoa,
                    leadingIcon = if (played) Icons.Rounded.Refresh else Icons.AutoMirrored.Rounded.VolumeUp,
                    height = when {
                        compactLandscape -> 48.dp
                        played -> 54.dp
                        else -> 64.dp
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listen_play_button")
                )
                if (canReveal && !revealed) {
                    ClayGlassButton(
                        text = "Lihat teks cerita",
                        onClick = { revealed = true },
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.AutoMirrored.Rounded.MenuBook,
                        height = 50.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("listen_reveal_button")
                    )
                }
            }

            if (showText) {
                if (hasTranslation) {
                    ClayGlassButton(
                        text = if (showTranslation) "Sembunyikan Arti" else "Lihat Arti & Cara Baca",
                        onClick = { showTranslation = !showTranslation },
                        fillColor = if (showTranslation) ClaySunnyTint else ClaySkyTint,
                        lipColor = if (showTranslation) ClaySunnyTintLip else ClaySkyTintLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        modifier = Modifier.testTag("reading_toggle_translation")
                    )
                }
                lesson.paragraphs.forEachIndexed { idx, para ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ScriptText(
                            text = para,
                            style = if (largeText) MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 29.sp)
                            else MaterialTheme.typography.bodyLarge,
                            color = ClayCocoa
                        )
                        if (showTranslation) {
                            lesson.paragraphsLatin.getOrNull(idx)?.takeIf { it.isNotBlank() }?.let { latinLine ->
                                Text(
                                    text = latinLine,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = InkPurpleMuted
                                )
                            }
                            lesson.paragraphsId.getOrNull(idx)?.takeIf { it.isNotBlank() }?.let { idLine ->
                                Text(
                                    text = idLine,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = ClayCocoa
                                )
                            }
                        }
                    }
                }
            }

            if (showText && lesson.vocabulary.isNotEmpty()) {
                ClayGlassCard(
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    cornerRadius = 20.dp,
                    lipHeight = 3.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Kamus Kecil (ketuk kata):",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lesson.vocabulary.forEach { vocab ->
                                val active = selectedVocab?.word == vocab.word
                                ClayGlassCard(
                                    fillColor = if (active) ClaySunnyYellow else SurfaceWhite,
                                    lipColor = if (active) ClaySunnyLip else ClayCardLip,
                                    cornerRadius = 999.dp,
                                    lipHeight = 3.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    onClick = { selectedVocab = vocab },
                                    modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin)
                                ) {
                                    Box(
                                        modifier = Modifier.heightIn(min = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ScriptText(
                                            text = vocab.word,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ClayCocoa
                                        )
                                    }
                                }
                            }
                        }
                        selectedVocab?.let { v ->
                            ScriptText(
                                text = "${v.word}: ${v.meaning}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ClayCocoa
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingQuestionPane(
    question: PracticeItem,
    state: ReadingUiState,
    onSpeakQuestion: () -> Unit,
    onSelectOption: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Tablet: question and options at 20sp. */
    largeText: Boolean = false,
    compactLandscape: Boolean = false
) {
    val letters = listOf("A", "B", "C", "D")
    val useTwoByTwo = compactLandscape &&
        question.options.size == 4 &&
        question.options.all { it.length <= 22 }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp)
    ) {
        ClayGlassCard(
            fillColor = ClaySkyTint,
            lipColor = ClaySkyTintLip,
            cornerRadius = if (compactLandscape) 18.dp else 24.dp,
            lipHeight = if (compactLandscape) 3.dp else 4.dp,
            contentPadding = PaddingValues(if (compactLandscape) 10.dp else 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScriptText(
                    text = question.prompt,
                    style = when {
                        largeText -> MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 30.sp)
                        compactLandscape -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        else -> MaterialTheme.typography.titleLarge
                    },
                    color = ClayCocoa,
                    modifier = Modifier.weight(1f)
                )
                if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Bacakan pertanyaan",
                        onClick = onSpeakQuestion,
                        fillColor = ClaySunnyYellow,
                        iconTint = ClayCocoa,
                        size = 48.dp
                    )
                }
            }
        }

        if (useTwoByTwo) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until 2) {
                            val idx = r * 2 + c
                            val option = question.options[idx]
                            HahoAnswerOption(
                                letter = letters.getOrElse(idx) { "${idx + 1}" },
                                text = option,
                                optionState = answerOptionState(option, state.selectedOption, question.answer, state.isSubmitted),
                                locked = state.isSubmitted,
                                onClick = { onSelectOption(option) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                badgeSize = 28.dp,
                                minHeight = 48.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reading_option_$idx")
                            )
                        }
                    }
                }
            }
        } else {
            question.options.forEachIndexed { idx, option ->
                HahoAnswerOption(
                    letter = letters.getOrElse(idx) { "${idx + 1}" },
                    text = option,
                    optionState = answerOptionState(option, state.selectedOption, question.answer, state.isSubmitted),
                    locked = state.isSubmitted,
                    onClick = { onSelectOption(option) },
                    textStyle = when {
                        largeText -> MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp)
                        compactLandscape -> MaterialTheme.typography.bodyMedium
                        else -> MaterialTheme.typography.bodyLarge
                    },
                    badgeSize = if (largeText) 36.dp else 28.dp,
                    minHeight = if (compactLandscape) 48.dp else Dp.Unspecified,
                    contentPadding = PaddingValues(
                        horizontal = if (compactLandscape) 12.dp else 14.dp,
                        vertical = if (compactLandscape) 8.dp else 12.dp
                    ),
                    modifier = Modifier.testTag("reading_option_$idx")
                )
            }
        }
    }
}

@Composable
private fun ReadingCompleteView(
    state: ReadingUiState,
    onBackHome: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = state.lesson?.questions?.size ?: 0
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 28.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.clay_buddy_bola),
                    contentDescription = "Sahabat Bola merayakan keberhasilan membaca",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(116.dp)
                )
                Text(
                    text = "Masyaallah, Pintar Membaca!",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${state.lesson?.title.orEmpty()} • Benar ${state.correctCount} dari $total",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPurpleMuted,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..3) {
                        if (i <= state.earnedStars) {
                            Image(
                                painter = painterResource(id = R.drawable.clay_ic_star),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(42.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.StarOutline,
                                contentDescription = null,
                                tint = ClayEmptyStar,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                }
                if (state.earnedTicket) PlayTicketEarnedRow()
                state.earnedSticker?.let { sticker ->
                    ClayGlassPill(
                        text = "Stiker Baru: ${sticker.title} (${sticker.album})",
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa,
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = ClayCocoa
                    )
                }
                Spacer(Modifier.height(4.dp))
                ClayGlassButtonPair(
                    secondWeight = 1.3f,
                    first = { slot ->
                        ClayGlassButton(
                            text = "Baca Lagi",
                            onClick = onReplay,
                            fillColor = ClaySkyTint,
                            lipColor = ClaySkyTintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Refresh,
                            height = 54.dp,
                            modifier = slot
                        )
                    },
                    second = { slot ->
                        ClayGlassButton(
                            text = "Kembali ke Beranda",
                            onClick = onBackHome,
                            fillColor = ClayMintGreen,
                            lipColor = ClayMintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Home,
                            height = 54.dp,
                            modifier = slot
                        )
                    }
                )
            }
        }
    }
}
