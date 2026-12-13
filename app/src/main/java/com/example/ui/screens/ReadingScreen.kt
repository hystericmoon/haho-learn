package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.R
import com.example.data.SubjectKey
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.VocabItem
import com.example.ui.ReadingUiState
import com.example.ui.components.HahoAnswerOption
import com.example.ui.components.HahoButton
import com.example.ui.components.LatinFallbackLine
import com.example.ui.components.ScriptText
import com.example.ui.components.answerOptionState
import com.example.ui.components.HahoFeedbackSheet
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.StorySceneBanner
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.FeedbackCorrectBg
import com.example.ui.theme.FeedbackRetryBg
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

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
            .background(SurfaceWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
    val layout = hahoLayout(maxWidth, maxHeight)
    val tablet = layout != HahoLayout.COMPACT
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onExit,
                fillColor = InkBlack,
                iconTint = SurfaceWhite,
                modifier = Modifier.testTag("reading_back_button")
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    HahoStickerBadge(
                        text = when {
                            lesson.listenOnly -> "Menyimak"
                            state.subject == SubjectKey.BINGGRIS -> "Bahasa Inggris"
                            state.subject == SubjectKey.BARAB -> "Bahasa Arab"
                            state.subject == SubjectKey.BAINA_YADAIK -> "Baina Yadaik"
                            else -> "Membaca"
                        },
                        fillColor = PastelSky,
                        icon = Icons.AutoMirrored.Rounded.MenuBook
                    )
                }
                HahoProgressBar(
                    progress = progress,
                    fillColor = PeriwinkleBlue,
                    height = 14.dp,
                    label = "${state.currentIndex + 1}/${lesson.questions.size}"
                )
            }
            HahoIconButton(
                icon = Icons.Rounded.Lightbulb,
                contentDescription = stringResource(R.string.cd_hint),
                onClick = onToggleHint,
                fillColor = if (state.showHint) PastelPeach else PastelButter,
                modifier = Modifier.testTag("reading_hint_button")
            )
        }

        // Landscape (tablet or wide phone): story | questions split. Tablet portrait: one centred
        // column. Phones: one column plus a "Ke pertanyaan" chip.
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val useSplit = hahoUseSplit(layout, maxWidth)
            if (useSplit) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ReadingPassagePane(
                        lesson = lesson,
                        onSpeakPassage = onSpeakPassage,
                        canReveal = isLast && state.isSubmitted,
                        largeText = tablet,
                        modifier = Modifier
                            .weight(0.54f)
                            .verticalScroll(rememberScrollState())
                    )
                    ReadingQuestionPane(
                        question = question,
                        state = state,
                        onSpeakQuestion = onSpeakQuestion,
                        onSelectOption = onSelectOption,
                        onSubmit = onSubmit,
                        largeText = tablet,
                        modifier = Modifier
                            .weight(0.46f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                val scrollState = rememberScrollState()
                val scope = rememberCoroutineScope()
                var questionTop by remember { mutableIntStateOf(0) }
                val viewportPx = with(LocalDensity.current) { maxHeight.roundToPx() }
                // Phones only: the chip shows until the first question is mostly on screen.
                val showJumpChip = !tablet && scrollState.value + viewportPx * 0.75f < questionTop
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 14.dp)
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
                            onSubmit = onSubmit,
                            largeText = tablet,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { questionTop = it.positionInParent().y.roundToInt() }
                        )
                    }
                    if (showJumpChip) {
                        HahoButton(
                            text = "Ke pertanyaan",
                            onClick = { scope.launch { scrollState.animateScrollTo(questionTop) } },
                            fillColor = SunYellow,
                            leadingIcon = Icons.Rounded.KeyboardArrowDown,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .testTag("reading_jump_to_questions")
                        )
                    }
                }
            }
        }

        HahoFeedbackSheet(
            visible = state.isSubmitted,
            isCorrect = state.isCurrentCorrect,
            explanation = question.explanation,
            cpRef = question.cpRef,
            buttonLabel = if (isLast) "Selesai & Ambil Stiker" else "Lanjut",
            onContinue = onContinue,
            buttonMinHeight = if (tablet) 72.dp else Dp.Unspecified,
            large = tablet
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
    largeText: Boolean = false
) {
    var selectedVocab by remember(lesson.id) { mutableStateOf<VocabItem?>(lesson.vocabulary.firstOrNull()) }
    var revealed by remember(lesson.id) { mutableStateOf(false) }
    var showTranslation by remember(lesson.id) { mutableStateOf(false) }
    var played by remember(lesson.id) { mutableStateOf(false) }
    val showText = !lesson.listenOnly || revealed
    val hasTranslation = lesson.paragraphsId.isNotEmpty() || lesson.paragraphsLatin.isNotEmpty()

    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(18.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StorySceneBanner(scene = lesson.scene, height = 118.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPurple,
                    modifier = Modifier.weight(1f)
                )
                if (!lesson.listenOnly) {
                    HahoButton(
                        text = "Bacakan",
                        onClick = onSpeakPassage,
                        fillColor = SunYellow,
                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("reading_audio_button")
                    )
                }
            }

            if (lesson.listenOnly) {
                Text(
                    text = "Dengarkan ceritanya baik-baik, lalu jawab pertanyaannya.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPurpleMuted
                )
                HahoButton(
                    text = if (played) "Putar lagi" else "Dengarkan",
                    onClick = { played = true; onSpeakPassage() },
                    fillColor = SunYellow,
                    leadingIcon = if (played) Icons.Rounded.Refresh else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (played) HahoTokens.TouchTargetMin else 72.dp)
                        .testTag("listen_play_button")
                )
                if (canReveal && !revealed) {
                    HahoButton(
                        text = "Lihat teks cerita",
                        onClick = { revealed = true },
                        fillColor = PastelSky,
                        leadingIcon = Icons.AutoMirrored.Rounded.MenuBook,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .testTag("listen_reveal_button")
                    )
                }
            }

            if (showText) {
                if (hasTranslation) {
                    HahoButton(
                        text = if (showTranslation) "Sembunyikan Arti" else "Lihat Arti & Cara Baca",
                        onClick = { showTranslation = !showTranslation },
                        fillColor = if (showTranslation) PastelButter else PastelSky,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("reading_toggle_translation")
                    )
                }
                lesson.paragraphs.forEachIndexed { idx, para ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ScriptText(
                            text = para,
                            style = if (largeText) MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 29.sp)
                            else MaterialTheme.typography.bodyLarge,
                            color = InkPurple
                        )
                        if (showTranslation) {
                            lesson.paragraphsLatin.getOrNull(idx)?.takeIf { it.isNotBlank() }?.let { latinLine ->
                                Text(
                                    text = latinLine,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                                    color = InkPurpleMuted
                                )
                            }
                            lesson.paragraphsId.getOrNull(idx)?.takeIf { it.isNotBlank() }?.let { idLine ->
                                Text(
                                    text = idLine,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = InkPurple
                                )
                            }
                        }
                    }
                }
            }

            if (showText && lesson.vocabulary.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Kamus Kecil (ketuk kata):",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPurple
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lesson.vocabulary.forEach { vocab ->
                            val active = selectedVocab?.word == vocab.word
                            HahoTile(
                                fillColor = if (active) SunYellow else SurfaceWhite,
                                cornerRadius = HahoTokens.RadiusPill,
                                shadowSize = 2.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin),
                                onClick = { selectedVocab = vocab }
                            ) {
                                Box(
                                    modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin - 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ScriptText(
                                        text = vocab.word,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkPurple
                                    )
                                }
                            }
                        }
                    }
                    selectedVocab?.let { v ->
                        ScriptText(
                            text = "${v.word}: ${v.meaning}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = InkPurple
                        )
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
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tablet: question and options at 20sp. */
    largeText: Boolean = false
) {
    val letters = listOf("A", "B", "C", "D")
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HahoTile(
            fillColor = PastelSky,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScriptText(
                    text = question.prompt,
                    style = if (largeText) MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 30.sp)
                    else MaterialTheme.typography.titleLarge,
                    color = InkPurple,
                    modifier = Modifier.weight(1f)
                )
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Bacakan pertanyaan",
                    onClick = onSpeakQuestion,
                    fillColor = SunYellow,
                    size = 48.dp
                )
            }
        }

        if (state.showHint) {
            HahoTile(
                fillColor = PastelButter,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ScriptText(
                    text = "Petunjuk Komo: ${question.hint}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = InkPurple
                )
            }
        }

        question.options.forEachIndexed { idx, option ->
            HahoAnswerOption(
                letter = letters.getOrElse(idx) { "${idx + 1}" },
                text = option,
                optionState = answerOptionState(option, state.selectedOption, question.answer, state.isSubmitted),
                locked = state.isSubmitted,
                onClick = { onSelectOption(option) },
                textStyle = if (largeText) MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp)
                else MaterialTheme.typography.bodyLarge,
                badgeSize = if (largeText) 36.dp else 30.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.testTag("reading_option_$idx")
            )
        }

        if (!state.isSubmitted) {
            HahoButton(
                text = "Periksa Jawaban",
                onClick = onSubmit,
                enabled = state.selectedOption != null,
                fillColor = KomoGreen,
                textColor = InkPurple,
                leadingIcon = Icons.Rounded.Check,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reading_check_button")
            )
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
            .notebookDotBackground(ruledLines = true, showMarginRule = true)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PaperCraftBuddy(
                    buddy = PaperBuddy.PAPER_AIRPLANE,
                    pose = KomoPose.CHEERING,
                    size = 120.dp,
                    animate = true
                )
                Text(
                    text = "Masyaallah, Pintar Membaca!",
                    style = MaterialTheme.typography.displayMedium,
                    color = InkPurple,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${state.lesson?.title.orEmpty()} • Benar ${state.correctCount} dari $total",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPurpleMuted,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= state.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (i <= state.earnedStars) KomoOrange else InkPurpleMuted,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                state.earnedSticker?.let { sticker ->
                    HahoStickerBadge(
                        text = "Stiker Baru: ${sticker.title} (${sticker.album})",
                        fillColor = PastelMint,
                        icon = Icons.Rounded.AutoAwesome
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HahoButton(
                        text = "Baca Lagi",
                        onClick = onReplay,
                        fillColor = PastelSky,
                        leadingIcon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                    HahoButton(
                        text = "Kembali ke Beranda",
                        onClick = onBackHome,
                        fillColor = KomoGreen,
                        textColor = InkPurple,
                        leadingIcon = Icons.Rounded.Home,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}
