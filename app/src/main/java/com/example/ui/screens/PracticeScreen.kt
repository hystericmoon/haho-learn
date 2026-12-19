package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import com.example.R
import com.example.data.model.PracticeItem
import com.example.ui.PracticeUiState
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoButton
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.components.LatinFallbackLine
import com.example.ui.components.ScriptText
import com.example.ui.components.HahoFeedbackSheet
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.HahoAnswerOption
import com.example.ui.components.HahoLayout
import com.example.ui.components.LearnFirstIntroView
import com.example.ui.components.MathScratchpadOverlay
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.SPLIT_MIN_WIDTH
import com.example.ui.components.MathVisualCard
import com.example.ui.components.answerOptionState
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.FeedbackCorrectBg
import com.example.ui.theme.FeedbackRetryBg
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PracticeScreen(
    state: PracticeUiState,
    onExit: () -> Unit,
    onSpeakPrompt: () -> Unit,
    onToggleHint: () -> Unit,
    onSelectMcq: (String) -> Unit,
    onAppendInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onClearInput: () -> Unit,
    onToggleOrder: (String) -> Unit,
    onResetOrder: () -> Unit,
    onSelectMatchLeft: (String) -> Unit,
    onSelectMatchRight: (String) -> Unit,
    onSubmit: () -> Unit,
    onContinue: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
    /** Fase A: speaks the text of a tapped answer option. */
    onSpeakText: (String) -> Unit = {},
    onDismissLearnFirst: () -> Unit = {},
    onOpenLearnFirst: () -> Unit = {},
    onToggleScratchpad: () -> Unit = {},
    onSpeakStudyCard: (String) -> Unit = {}
) {
    BackHandler(onBack = {
        if (state.showScratchpad) onToggleScratchpad() else onExit()
    })

    if (state.isSessionComplete) {
        SessionCompleteView(
            state = state,
            onBackHome = onExit,
            onReplay = onReplay,
            modifier = modifier
        )
        return
    }

    if (state.showLearnFirst && state.studyCards.isNotEmpty()) {
        LearnFirstIntroView(
            topicTitle = state.topic?.title.orEmpty(),
            cards = state.studyCards,
            onSpeakCard = onSpeakStudyCard,
            onStartPractice = onDismissLearnFirst,
            onExit = onExit,
            modifier = modifier
        )
        return
    }

    val item = state.currentItem ?: return
    val isLastItem = state.currentIndex == state.items.lastIndex
    val progressRatio = if (state.items.isNotEmpty()) {
        (state.currentIndex + if (state.isSubmitted) 1 else 0).toFloat() / state.items.size
    } else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val screenHeight = maxHeight
        val isWide = maxWidth >= SPLIT_MIN_WIDTH
        val useSplit = hahoUseSplit(layout, maxWidth)
        val padH = if (isWide) 20.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Navigation & Glossy Progress Bar (Clay + Glass)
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
                    modifier = Modifier.testTag("practice_back_button")
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.topic?.title.orEmpty(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isWide || state.isRetryItem) {
                            ClayGlassPill(
                                text = if (state.isRetryItem) "Ulangi" else state.elementName,
                                fillColor = if (state.isRetryItem) PastelPeach else ClaySkyTint,
                                lipColor = if (state.isRetryItem) PastelPeach else ClaySkyTintLip,
                                textColor = ClayCocoa
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayGlassProgressBar(
                            progress = progressRatio,
                            fillColor = ClayMintGreen,
                            height = 14.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${state.currentIndex + 1} / ${state.items.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                    }
                }

                if (state.fase == "A" && isWide) {
                    HahoButton(
                        text = stringResource(R.string.practice_listen),
                        onClick = onSpeakPrompt,
                        fillColor = ClaySkyBlue,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("practice_audio_button")
                    )
                } else {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.cd_listen_audio),
                        onClick = onSpeakPrompt,
                        fillColor = ClaySkyBlue,
                        iconTint = SurfaceWhite,
                        modifier = Modifier.testTag("practice_audio_button")
                    )
                }

                if (state.studyCards.isNotEmpty()) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "Buka kartu belajar dulu",
                        onClick = onOpenLearnFirst,
                        fillColor = ClaySkyTint,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("practice_learn_first_button")
                    )
                }

                HahoIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Buka kertas coret-coret",
                    onClick = onToggleScratchpad,
                    fillColor = if (state.showScratchpad) ClayMintGreen else ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("practice_scratchpad_button")
                )

                HahoIconButton(
                    icon = Icons.Rounded.Lightbulb,
                    contentDescription = stringResource(R.string.cd_hint),
                    onClick = onToggleHint,
                    fillColor = if (state.showHint) PastelPeach else ClaySunnyYellow,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("practice_hint_button")
                )
            }

            // Main Content Area: tablet landscape 2 panes, tablet portrait centred column,
            // compact = wide split or single scroll (phones).
            Box(modifier = Modifier.weight(1f)) {
                val feedbackRequester = remember { BringIntoViewRequester() }
                LaunchedEffect(state.isSubmitted) {
                    if (state.isSubmitted && layout != HahoLayout.TABLET_LANDSCAPE) {
                        delay(260)
                        feedbackRequester.bringIntoView()
                    }
                }
                val finishLabel = if (isLastItem) {
                    stringResource(R.string.practice_finish)
                } else {
                    stringResource(R.string.practice_next)
                }
                val tabletFeedback: @Composable () -> Unit = {
                    HahoFeedbackSheet(
                        visible = state.isSubmitted,
                        isCorrect = state.isCurrentCorrect,
                        explanation = item.explanation,
                        cpRef = item.cpRef,
                        buttonLabel = finishLabel,
                        onContinue = onContinue,
                        buttonMinHeight = TabletActionHeight,
                        large = true,
                        modifier = Modifier.bringIntoViewRequester(feedbackRequester)
                    )
                }

                when (layout) {
                    HahoLayout.TABLET_LANDSCAPE -> Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        QuestionStagePane(
                            item = item,
                            showHint = state.showHint,
                            revealAnswer = state.isSubmitted || state.showHint,
                            layout = layout,
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxHeight()
                        )
                        AnswerInteractionPane(
                            state = state,
                            item = item,
                            onSelectMcq = onSelectMcq,
                            onAppendInput = onAppendInput,
                            onBackspaceInput = onBackspaceInput,
                            onClearInput = onClearInput,
                            onToggleOrder = onToggleOrder,
                            onResetOrder = onResetOrder,
                            onSelectMatchLeft = onSelectMatchLeft,
                            onSelectMatchRight = onSelectMatchRight,
                            onSubmit = onSubmit,
                            onSpeakText = onSpeakText,
                            layout = layout,
                            feedback = tabletFeedback,
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxHeight()
                                .then(
                                    if (item.type == "mcq") Modifier
                                    else Modifier.verticalScroll(rememberScrollState())
                                )
                        )
                    }

                    HahoLayout.TABLET_PORTRAIT -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        // The column is at least as tall as the screen; the visual takes the
                        // spare height so the page reads as one composition.
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            QuestionStagePane(
                                item = item,
                                showHint = state.showHint,
                                revealAnswer = state.isSubmitted || state.showHint,
                                layout = layout,
                                visualMinHeight = screenHeight * 0.3f,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AnswerInteractionPane(
                                state = state,
                                item = item,
                                onSelectMcq = onSelectMcq,
                                onAppendInput = onAppendInput,
                                onBackspaceInput = onBackspaceInput,
                                onClearInput = onClearInput,
                                onToggleOrder = onToggleOrder,
                                onResetOrder = onResetOrder,
                                onSelectMatchLeft = onSelectMatchLeft,
                                onSelectMatchRight = onSelectMatchRight,
                                onSubmit = onSubmit,
                                onSpeakText = onSpeakText,
                                layout = layout,
                                feedback = tabletFeedback,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    HahoLayout.COMPACT -> if (useSplit) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            QuestionStagePane(
                                item = item,
                                showHint = state.showHint,
                                revealAnswer = state.isSubmitted || state.showHint,
                                modifier = Modifier
                                    .weight(0.50f)
                                    .verticalScroll(rememberScrollState())
                            )
                            AnswerInteractionPane(
                                state = state,
                                item = item,
                                onSelectMcq = onSelectMcq,
                                onAppendInput = onAppendInput,
                                onBackspaceInput = onBackspaceInput,
                                onClearInput = onClearInput,
                                onToggleOrder = onToggleOrder,
                                onResetOrder = onResetOrder,
                                onSelectMatchLeft = onSelectMatchLeft,
                                onSelectMatchRight = onSelectMatchRight,
                                onSubmit = onSubmit,
                                onSpeakText = onSpeakText,
                                modifier = Modifier
                                    .weight(0.50f)
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                        // Wide compact windows: feedback overlays the content area.
                        HahoFeedbackSheet(
                            visible = state.isSubmitted,
                            isCorrect = state.isCurrentCorrect,
                            explanation = item.explanation,
                            cpRef = item.cpRef,
                            buttonLabel = finishLabel,
                            onContinue = onContinue
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            QuestionStagePane(
                                item = item,
                                showHint = state.showHint,
                                revealAnswer = state.isSubmitted || state.showHint,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AnswerInteractionPane(
                                state = state,
                                item = item,
                                onSelectMcq = onSelectMcq,
                                onAppendInput = onAppendInput,
                                onBackspaceInput = onBackspaceInput,
                                onClearInput = onClearInput,
                                onToggleOrder = onToggleOrder,
                                onResetOrder = onResetOrder,
                                onSelectMatchLeft = onSelectMatchLeft,
                                onSelectMatchRight = onSelectMatchRight,
                                onSubmit = onSubmit,
                                onSpeakText = onSpeakText,
                                modifier = Modifier.fillMaxWidth()
                            )
                            HahoFeedbackSheet(
                                visible = state.isSubmitted,
                                isCorrect = state.isCurrentCorrect,
                                explanation = item.explanation,
                                cpRef = item.cpRef,
                                buttonLabel = finishLabel,
                                onContinue = onContinue,
                                modifier = Modifier.bringIntoViewRequester(feedbackRequester)
                            )
                        }
                    }
                }
            }
        }

        if (state.showScratchpad) {
            MathScratchpadOverlay(
                questionPreview = item.prompt,
                onClose = onToggleScratchpad
            )
        }
    }
}

/** Visible height of the main action ("Periksa Jawaban", "Lanjut") on tablet layouts. */
private val TabletActionHeight = 72.dp

/** Math visual scale on tablets (1f = phone size). */
private const val TabletVisualScaleLandscape = 2f
private const val TabletVisualScalePortrait = 2f

@Composable
private fun QuestionStagePane(
    item: PracticeItem,
    showHint: Boolean,
    revealAnswer: Boolean,
    modifier: Modifier = Modifier,
    layout: HahoLayout = HahoLayout.COMPACT,
    /** Portrait tablets: the visual card is at least this tall so the page fills the screen. */
    visualMinHeight: Dp = 0.dp
) {
    val tablet = layout != HahoLayout.COMPACT
    val landscape = layout == HahoLayout.TABLET_LANDSCAPE
    BoxWithConstraints(modifier = modifier) {
    // Landscape: the pane scrolls when its content is taller than the screen; the card is at
    // least as tall as the pane so the visual can use the free space.
    val paneHeight = maxHeight
    val hintReserve = if (showHint) 128.dp else 0.dp
    Column(
        modifier = when (layout) {
            HahoLayout.TABLET_LANDSCAPE -> Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            else -> Modifier
        },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 26.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = if (landscape) {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = (paneHeight - hintReserve - 40.dp - HahoTokens.ShadowMedium).coerceAtLeast(0.dp))
                } else Modifier,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HahoStickerBadge(
                        text = when (item.type) {
                            "mcq" -> "Pilih Jawaban"
                            "input" -> "Tulis Angka"
                            "order" -> "Urutkan"
                            "match" -> "Pasangkan"
                            else -> "Latihan"
                        },
                        fillColor = PastelLilac
                    )
                    Text(
                        text = "Tingkat ${item.difficulty}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurpleMuted
                    )
                }

                if (!tablet && item.visual != null) {
                    MathVisualCard(visual = item.visual, revealAnswer = revealAnswer)
                }

                ScriptText(
                    text = item.prompt,
                    // Tablets: 28sp question (headlineLarge); phones keep headlineSmall.
                    style = if (tablet) MaterialTheme.typography.headlineLarge
                    else MaterialTheme.typography.headlineSmall,
                    color = InkPurple
                )
                LatinFallbackLine(item.latin, color = InkPurple)

                if (landscape && item.visual != null) {
                    // The visual card fills the card's remaining height (content centred inside),
                    // so no empty band floats above and below it.
                    MathVisualCard(
                        visual = item.visual,
                        revealAnswer = revealAnswer,
                        scale = TabletVisualScaleLandscape,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        if (layout == HahoLayout.TABLET_PORTRAIT && item.visual != null) {
            MathVisualCard(
                visual = item.visual,
                revealAnswer = revealAnswer,
                scale = TabletVisualScalePortrait,
                modifier = Modifier.heightIn(min = visualMinHeight)
            )
        }

        if (showHint) {
            HahoTile(
                fillColor = PastelButter,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hint_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KomoMascot(pose = KomoPose.THINKING, size = 56.dp, animate = false)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.practice_hint),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPurple
                        )
                        ScriptText(
                            text = item.hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPurple
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun AnswerInteractionPane(
    state: PracticeUiState,
    item: PracticeItem,
    onSelectMcq: (String) -> Unit,
    onAppendInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onClearInput: () -> Unit,
    onToggleOrder: (String) -> Unit,
    onResetOrder: () -> Unit,
    onSelectMatchLeft: (String) -> Unit,
    onSelectMatchRight: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    layout: HahoLayout = HahoLayout.COMPACT,
    onSpeakText: (String) -> Unit = {},
    /** Tablet layouts: in-flow feedback shown in place of the check button once submitted. */
    feedback: (@Composable () -> Unit)? = null
) {
    val tablet = layout != HahoLayout.COMPACT
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (tablet) 16.dp else 14.dp)
    ) {
        when (item.type) {
            "mcq" -> McqOptionsGrid(
                options = item.options,
                selected = state.selectedMcqOption,
                correctAnswer = item.answer,
                isSubmitted = state.isSubmitted,
                onSelect = { option ->
                    onSelectMcq(option)
                    if (state.fase == "A" && !state.isSubmitted) onSpeakText(option)
                },
                layout = layout,
                modifier = if (layout == HahoLayout.TABLET_LANDSCAPE) Modifier.weight(1f) else Modifier
            )

            "input" -> NumberPadAnswerArea(
                value = state.inputText,
                isSubmitted = state.isSubmitted,
                isCorrect = state.isCurrentCorrect,
                correctAnswer = item.answer,
                extraKeys = com.example.data.AnswerNormalizer.extraKeysFor(item.answer),
                onAppend = onAppendInput,
                onBackspace = onBackspaceInput,
                onClear = onClearInput,
                big = tablet
            )

            "order" -> OrderAnswerArea(
                options = item.options,
                orderedSelection = state.orderedSelection,
                isSubmitted = state.isSubmitted,
                onToggle = onToggleOrder,
                onReset = onResetOrder,
                big = tablet
            )

            "match" -> MatchAnswerArea(
                rawPairs = item.options,
                shuffledRights = state.shuffledRightOptions,
                currentPairs = state.matchPairs,
                activeLeft = state.activeMatchLeft,
                isSubmitted = state.isSubmitted,
                onSelectLeft = onSelectMatchLeft,
                onSelectRight = onSelectMatchRight,
                big = tablet
            )
        }

        if (!state.isSubmitted) {
            HahoButton(
                text = stringResource(R.string.practice_check),
                onClick = onSubmit,
                enabled = state.canSubmit,
                fillColor = KomoGreen,
                textColor = InkPurple,
                leadingIcon = Icons.Rounded.Check,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (tablet) Modifier.heightIn(min = TabletActionHeight + HahoTokens.ShadowMedium)
                        else Modifier
                    )
                    .testTag("check_answer_button")
            )
        } else if (tablet && feedback != null) {
            feedback()
        }
    }
}

@Composable
private fun McqOptionsGrid(
    options: List<String>,
    selected: String?,
    correctAnswer: String,
    isSubmitted: Boolean,
    onSelect: (String) -> Unit,
    layout: HahoLayout = HahoLayout.COMPACT,
    modifier: Modifier = Modifier
) {
    val letters = listOf("A", "B", "C", "D")
    if (layout == HahoLayout.COMPACT) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            options.forEachIndexed { idx, option ->
                HahoAnswerOption(
                    letter = letters.getOrElse(idx) { "${idx + 1}" },
                    text = option,
                    optionState = answerOptionState(option, selected, correctAnswer, isSubmitted),
                    locked = isSubmitted,
                    onClick = { onSelect(option) },
                    modifier = Modifier.testTag("mcq_option_$idx")
                )
            }
        }
        return
    }

    // Tablet: 2x2 tiles when there are exactly 4 short options, otherwise one column.
    val landscape = layout == HahoLayout.TABLET_LANDSCAPE
    val grid = options.size == 4 && options.all { it.length <= 24 }
    val gap = 12.dp
    val shadow = HahoTokens.ShadowSmall
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val bounded = maxHeight != Dp.Infinity
        val rows = if (grid) 2 else options.size.coerceAtLeast(1)
        val fitted = if (bounded) (maxHeight - gap * (rows - 1)) / rows - shadow else Dp.Unspecified
        val tileHeight = when {
            grid && landscape -> if (bounded) fitted.coerceIn(120.dp, 200.dp) else 140.dp
            grid -> 100.dp
            landscape -> if (bounded) fitted.coerceIn(72.dp, 120.dp) else 88.dp
            else -> 80.dp
        }
        val textStyle = when {
            grid && landscape -> MaterialTheme.typography.headlineLarge
            grid -> MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, lineHeight = 32.sp)
            else -> MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp)
        }
        val badge = if (grid && landscape) 44.dp else 40.dp

        @Composable
        fun Tile(idx: Int, option: String, tileModifier: Modifier) {
            HahoAnswerOption(
                letter = letters.getOrElse(idx) { "${idx + 1}" },
                text = option,
                optionState = answerOptionState(option, selected, correctAnswer, isSubmitted),
                locked = isSubmitted,
                onClick = { onSelect(option) },
                textStyle = textStyle,
                badgeSize = badge,
                minHeight = tileHeight,
                modifier = tileModifier.testTag("mcq_option_$idx")
            )
        }

        if (grid) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (r in 0 until 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        for (c in 0 until 2) {
                            val idx = r * 2 + c
                            Tile(idx, options[idx], Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                options.forEachIndexed { idx, option -> Tile(idx, option, Modifier) }
            }
        }
    }
}

@Composable
private fun NumberPadAnswerArea(
    value: String,
    isSubmitted: Boolean,
    isCorrect: Boolean,
    correctAnswer: String,
    extraKeys: List<String> = emptyList(),
    onAppend: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    big: Boolean = false
) {
    val displayBg = when {
        isSubmitted && isCorrect -> FeedbackCorrectBg
        isSubmitted && !isCorrect -> FeedbackRetryBg
        else -> SurfaceWhite
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Answer display box
        HahoTile(
            fillColor = displayBg,
            cornerRadius = HahoTokens.RadiusMedium,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_display")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (value.isEmpty()) stringResource(R.string.practice_input_placeholder) else value,
                    style = MaterialTheme.typography.displayMedium,
                    color = if (value.isEmpty()) InkPurpleMuted else InkPurple
                )
                if (isSubmitted && !isCorrect) {
                    HahoStickerBadge(
                        text = "Benar: $correctAnswer",
                        fillColor = PastelMint
                    )
                }
            }
        }

        // Kid-friendly big tablet keypad (3 rows + bottom row)
        val rows = listOf(
            listOf("1", "2", "3", "4", "5"),
            listOf("6", "7", "8", "9", "0")
        )
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowKeys.forEach { digit ->
                    HahoTile(
                        fillColor = SurfaceWhite,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        enabled = !isSubmitted,
                        onClick = { onAppend(digit) },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (big) Modifier.heightIn(min = TabletActionHeight + HahoTokens.ShadowSmall) else Modifier)
                            .testTag("keypad_$digit")
                    ) {
                        Text(
                            text = digit,
                            style = if (big) MaterialTheme.typography.headlineLarge
                            else MaterialTheme.typography.headlineSmall,
                            color = InkPurple,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (big) Modifier.padding(vertical = 10.dp) else Modifier)
                        )
                    }
                }
            }
        }

        if (extraKeys.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                extraKeys.forEach { key ->
                    val label = if (key == " ") "spasi" else key
                    val tag = when (key) {
                        " " -> "keypad_space"
                        "/" -> "keypad_slash"
                        "," -> "keypad_comma"
                        else -> "keypad_minus"
                    }
                    HahoTile(
                        fillColor = PastelButter,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        enabled = !isSubmitted,
                        onClick = { onAppend(key) },
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .then(if (big) Modifier.heightIn(min = TabletActionHeight + HahoTokens.ShadowSmall) else Modifier)
                            .testTag(tag)
                    ) {
                        Text(
                            text = label,
                            style = if (big) MaterialTheme.typography.headlineLarge
                            else MaterialTheme.typography.headlineSmall,
                            color = InkPurple,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                // Keep extra keys close to digit-key size instead of stretching across the pad.
                val filler = 5f - 1.5f * extraKeys.size
                if (filler > 0f) Spacer(Modifier.weight(filler))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HahoButton(
                text = "Hapus Semua",
                onClick = onClear,
                enabled = !isSubmitted && value.isNotEmpty(),
                fillColor = PastelPeach,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .then(if (big) Modifier.heightIn(min = TabletActionHeight + HahoTokens.ShadowSmall) else Modifier)
                    .testTag("keypad_clear")
            )
            HahoButton(
                text = "Hapus 1",
                onClick = onBackspace,
                enabled = !isSubmitted && value.isNotEmpty(),
                fillColor = PastelButter,
                leadingIcon = Icons.AutoMirrored.Rounded.Backspace,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .then(if (big) Modifier.heightIn(min = TabletActionHeight + HahoTokens.ShadowSmall) else Modifier)
                    .testTag("keypad_backspace")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderAnswerArea(
    options: List<String>,
    orderedSelection: List<String>,
    isSubmitted: Boolean,
    onToggle: (String) -> Unit,
    onReset: () -> Unit,
    big: Boolean = false
) {
    val itemStyle = if (big) MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp)
    else MaterialTheme.typography.titleMedium
    val itemMin = if (big) 64.dp else 48.dp
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.practice_order_instruction),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPurple
        )

        // Selected sequence slots (wraps gracefully for longer words/phrases on phones)
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                .border(2.5.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in options.indices) {
                val chosen = orderedSelection.getOrNull(i)
                Box(
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .height(itemMin)
                        .background(
                            if (chosen != null) PastelMint else SurfaceWhite,
                            RoundedCornerShape(12.dp)
                        )
                        .border(2.dp, InkPurple, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ScriptText(
                        text = chosen ?: "${i + 1}",
                        style = itemStyle,
                        color = if (chosen != null) InkPurple else InkPurpleMuted,
                        maxLines = 1
                    )
                }
            }
        }

        // Source tiles (FlowRow avoids text squishing on narrow phones)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.forEachIndexed { idx, opt ->
                val isUsed = opt in orderedSelection
                HahoTile(
                    fillColor = if (isUsed) PastelSky else SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    enabled = !isSubmitted,
                    onClick = { onToggle(opt) },
                    modifier = Modifier
                        .widthIn(min = 72.dp)
                        .then(if (big) Modifier.heightIn(min = itemMin + HahoTokens.ShadowSmall) else Modifier)
                        .testTag("order_opt_$idx")
                ) {
                    ScriptText(
                        text = opt,
                        style = itemStyle,
                        color = InkPurple,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (!isSubmitted && orderedSelection.isNotEmpty()) {
            HahoButton(
                text = stringResource(R.string.practice_order_reset),
                onClick = onReset,
                fillColor = PastelButter,
                leadingIcon = Icons.Rounded.Refresh,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .then(if (big) Modifier.heightIn(min = itemMin + HahoTokens.ShadowSmall) else Modifier)
                    .testTag("order_reset_button")
            )
        }
    }
}

@Composable
private fun MatchAnswerArea(
    rawPairs: List<String>,
    shuffledRights: List<String>,
    currentPairs: Map<String, String>,
    activeLeft: String?,
    isSubmitted: Boolean,
    onSelectLeft: (String) -> Unit,
    onSelectRight: (String) -> Unit,
    big: Boolean = false
) {
    val itemStyle = if (big) MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp)
    else MaterialTheme.typography.titleMedium
    val itemMin = if (big) 72.dp else 48.dp
    val leftItems = rawPairs.map { it.substringBefore("=").trim() }
    val pairColors = listOf(PastelSky, PastelMint, PastelPeach, PastelPink)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.practice_match_instruction),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPurple
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                leftItems.forEachIndexed { idx, left ->
                    val isPaired = currentPairs.containsKey(left)
                    val isActive = activeLeft == left
                    val color = when {
                        isActive -> SunYellow
                        isPaired -> pairColors[idx % pairColors.size]
                        else -> SurfaceWhite
                    }
                    HahoTile(
                        fillColor = color,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        enabled = !isSubmitted,
                        onClick = { onSelectLeft(left) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (big) Modifier.heightIn(min = itemMin + HahoTokens.ShadowSmall) else Modifier)
                            .testTag("match_left_$idx")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(
                                        if (isPaired || isActive) SurfaceWhite else PaperWarm,
                                        CircleShape
                                    )
                                    .border(2.dp, InkPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPurple
                                )
                            }
                            ScriptText(
                                text = left,
                                style = itemStyle,
                                color = InkPurple,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                shuffledRights.forEachIndexed { idx, right ->
                    val pairedLeft = currentPairs.entries.firstOrNull { it.value == right }?.key
                    val leftIdx = if (pairedLeft != null) leftItems.indexOf(pairedLeft) else -1
                    val color = if (leftIdx >= 0) pairColors[leftIdx % pairColors.size] else SurfaceWhite

                    HahoTile(
                        fillColor = color,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        enabled = !isSubmitted && activeLeft != null,
                        onClick = { onSelectRight(right) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (big) Modifier.heightIn(min = itemMin + HahoTokens.ShadowSmall) else Modifier)
                            .testTag("match_right_$idx")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScriptText(
                                text = right,
                                style = itemStyle,
                                color = InkPurple,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            if (leftIdx >= 0) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .background(SurfaceWhite, CircleShape)
                                        .border(2.dp, InkPurple, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${leftIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPurple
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

@Composable
private fun SessionCompleteView(
    state: PracticeUiState,
    onBackHome: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .notebookDotBackground(ruledLines = true)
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
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .testTag("session_complete_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PaperCraftBuddy(
                    buddy = PaperBuddy.CRAYON_ROCKET,
                    pose = if (state.earnedStars >= 1) KomoPose.CHEERING else KomoPose.WAVING,
                    size = 128.dp,
                    animate = true
                )

                Text(
                    text = if (state.earnedStars >= 2) "Masyaallah, Hebat!" else "Latihan Selesai!",
                    style = MaterialTheme.typography.displayMedium,
                    color = InkPurple
                )

                Text(
                    text = "${state.topic?.title.orEmpty()} • Benar ${state.correctCount} dari ${state.originalItemCount.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPurpleMuted,
                    textAlign = TextAlign.Center
                )

                if (state.latestMasteryPercent > 0) {
                    HahoStickerBadge(
                        text = "Penguasaan Materi: ${state.latestMasteryPercent}%",
                        fillColor = PastelMint
                    )
                }

                // Earned Stars Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= state.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (i <= state.earnedStars) KomoOrange else InkPurpleMuted,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                // Sticker Unlock Callout
                state.earnedSticker?.let { sticker ->
                    HahoTile(
                        fillColor = PastelButter,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = KomoOrange,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Stiker Baru Berhasil Diraih!",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPurple
                                )
                                Text(
                                    text = "${sticker.title} (${sticker.album})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkPurple
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HahoButton(
                        text = "Ulangi",
                        onClick = onReplay,
                        fillColor = PastelSky,
                        leadingIcon = Icons.Rounded.Refresh,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("replay_topic_button")
                    )
                    HahoButton(
                        text = "Kembali ke Beranda",
                        onClick = onBackHome,
                        fillColor = KomoGreen,
                        textColor = InkPurple,
                        leadingIcon = Icons.Rounded.Home,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("finish_home_button")
                    )
                }
            }
        }
    }
}
