package com.example.ui.screens

import com.example.ui.components.isLargeText
import com.example.ui.components.isTooTightForText
import androidx.compose.ui.platform.LocalConfiguration
import com.example.ui.components.KidPose
import com.example.ui.components.HahoFriend
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.model.PracticeItem
import com.example.ui.components.PlayTicketEarnedRow
import com.example.ui.PracticeUiState
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassButtonPair
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoAnswerOption
import com.example.ui.components.HahoFeedbackSheet
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.LatinFallbackLine
import com.example.ui.components.HahoHintDialog
import com.example.ui.components.LearnFirstIntroDialog
import com.example.ui.components.MathScratchpadOverlay
import com.example.ui.components.MathVisualCard
import com.example.ui.components.SPLIT_MIN_WIDTH
import com.example.ui.components.ScriptText
import com.example.ui.components.answerOptionState
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.isPhoneLandscape
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayEmptyStar
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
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
import com.example.ui.theme.DisabledFill
import com.example.ui.theme.DisabledInk
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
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
    onSpeakStudyCard: (String) -> Unit = {},
    onGoPrevious: () -> Unit = {}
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

    val item = state.currentItem ?: return
    val isLastItem = !state.isViewingHistory && state.currentIndex == state.items.lastIndex
    val progressRatio = if (state.items.isNotEmpty()) {
        (state.activeIndex + if (state.isSubmitted) 1 else 0).toFloat() / state.items.size
    } else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val screenHeight = maxHeight
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val isCompactHeader = maxWidth < 600.dp || isTooTightForText(maxWidth, 600.dp)
        val isWide = maxWidth >= SPLIT_MIN_WIDTH
        val useSplit = hahoUseSplit(layout, maxWidth)
        val padH = if (isWide) 20.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = if (phoneLandscape) 6.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 12.dp)
        ) {
            // Top Navigation & Glossy Progress Bar (Clay + Glass)
            if (isCompactHeader) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onExit,
                            fillColor = ClayGlassWhite,
                            iconTint = ClayCocoa,
                            modifier = Modifier.testTag("practice_back_button")
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                                HahoIconButton(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_listen_audio),
                                    onClick = onSpeakPrompt,
                                    fillColor = ClaySkyTint,
                                    iconTint = ClayCocoa,
                                    modifier = Modifier.testTag("practice_audio_button")
                                )
                            }

                            if (state.studyCards.isNotEmpty()) {
                                HahoIconButton(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "Buka kartu belajar dulu",
                                    onClick = onOpenLearnFirst,
                                    fillColor = ClayLavenderTint,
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
                                fillColor = if (state.showHint) ClayPeachTint else ClaySunnyYellow,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("practice_hint_button")
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.topic?.title.orEmpty(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("practice_header_title")
                            )
                            if (state.isRetryItem) {
                                ClayGlassPill(
                                    text = "Ulangi",
                                    fillColor = ClayCoralTint,
                                    lipColor = ClayCoralTintLip,
                                    textColor = ClayCocoa
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.canGoPrevious) {
                                HahoIconButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Lihat soal sebelumnya",
                                    onClick = onGoPrevious,
                                    fillColor = ClayGlassWhite,
                                    iconTint = ClayCocoa,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("practice_prev_question_button")
                                )
                            }
                            ClayGlassProgressBar(
                                progress = progressRatio,
                                fillColor = ClayMintGreen,
                                height = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("practice_progress_bar")
                            )
                            Text(
                                text = "${state.activeIndex + 1} / ${state.items.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                modifier = Modifier.testTag("practice_progress_counter")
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
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("practice_header_title")
                            )
                            if (isWide || state.isRetryItem) {
                                ClayGlassPill(
                                    text = if (state.isRetryItem) "Ulangi" else state.elementName,
                                    fillColor = if (state.isRetryItem) ClayCoralTint else ClaySkyTint,
                                    lipColor = if (state.isRetryItem) ClayCoralTintLip else ClaySkyTintLip,
                                    textColor = ClayCocoa
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.canGoPrevious) {
                                HahoIconButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Lihat soal sebelumnya",
                                    onClick = onGoPrevious,
                                    fillColor = ClayGlassWhite,
                                    iconTint = ClayCocoa,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("practice_prev_question_button")
                                )
                            }
                            ClayGlassProgressBar(
                                progress = progressRatio,
                                fillColor = ClayMintGreen,
                                height = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("practice_progress_bar")
                            )
                            Text(
                                text = "${state.activeIndex + 1} / ${state.items.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                modifier = Modifier.testTag("practice_progress_counter")
                            )
                        }
                    }

                    if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                        if (state.fase == "A" && isWide) {
                            ClayGlassButton(
                                text = stringResource(R.string.practice_listen),
                                onClick = onSpeakPrompt,
                                fillColor = ClaySkyTint,
                                lipColor = ClaySkyTintLip,
                                textColor = ClayCocoa,
                                leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                                height = 48.dp,
                                modifier = Modifier.testTag("practice_audio_button")
                            )
                        } else {
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_listen_audio),
                                onClick = onSpeakPrompt,
                                fillColor = ClaySkyTint,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("practice_audio_button")
                            )
                        }
                    }

                    if (state.studyCards.isNotEmpty()) {
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = "Buka kartu belajar dulu",
                            onClick = onOpenLearnFirst,
                            fillColor = ClayLavenderTint,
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
                        fillColor = if (state.showHint) ClayPeachTint else ClaySunnyYellow,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("practice_hint_button")
                    )
                }
            }

            // Main Content Area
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
                val isTablet = layout != HahoLayout.COMPACT
                val stickyCheckButton: @Composable () -> Unit = {
                    ClayGlassButton(
                        text = stringResource(R.string.practice_check),
                        onClick = onSubmit,
                        enabled = state.canSubmit,
                        fillColor = if (state.canSubmit) ClayMintGreen else DisabledFill,
                        lipColor = if (state.canSubmit) ClayMintLip else ClayCardLip,
                        textColor = if (state.canSubmit) ClayCocoa else DisabledInk,
                        leadingIcon = Icons.Rounded.Check,
                        height = when {
                            isTablet -> TabletActionHeight
                            phoneLandscape -> 48.dp
                            else -> 56.dp
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_answer_button")
                    )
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
                        Column(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                                onSpeakText = onSpeakText,
                                layout = layout,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .then(
                                        if (item.type == "mcq") Modifier
                                        else Modifier.verticalScroll(rememberScrollState())
                                    )
                            )
                            if (!state.isSubmitted) {
                                stickyCheckButton()
                            } else {
                                tabletFeedback()
                            }
                        }
                    }

                    HahoLayout.TABLET_PORTRAIT -> Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .weight(1f)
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
                                onSpeakText = onSpeakText,
                                layout = layout,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            if (!state.isSubmitted) {
                                stickyCheckButton()
                            } else {
                                tabletFeedback()
                            }
                        }
                    }

                    HahoLayout.COMPACT -> if (useSplit) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 12.dp else 20.dp)
                            ) {
                                QuestionStagePane(
                                    item = item,
                                    showHint = state.showHint,
                                    revealAnswer = state.isSubmitted || state.showHint,
                                    modifier = Modifier
                                        .weight(if (phoneLandscape) 0.48f else 0.50f)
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
                                    onSpeakText = onSpeakText,
                                    compactLandscape = phoneLandscape,
                                    modifier = Modifier
                                        .weight(if (phoneLandscape) 0.52f else 0.50f)
                                        .verticalScroll(rememberScrollState())
                                )
                            }
                            if (!state.isSubmitted) {
                                stickyCheckButton()
                            } else {
                                HahoFeedbackSheet(
                                    visible = state.isSubmitted,
                                    isCorrect = state.isCurrentCorrect,
                                    explanation = item.explanation,
                                    cpRef = item.cpRef,
                                    buttonLabel = finishLabel,
                                    onContinue = onContinue
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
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
                                    onSpeakText = onSpeakText,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (!state.isSubmitted) {
                                stickyCheckButton()
                            } else {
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
        }

        if (state.showScratchpad) {
            MathScratchpadOverlay(
                questionPreview = item.prompt,
                onClose = onToggleScratchpad
            )
        }

        if (state.showHint && item != null && item.hint.isNotBlank()) {
            HahoHintDialog(
                title = stringResource(R.string.practice_hint),
                hint = item.hint,
                onDismiss = onToggleHint
            )
        }

        if (state.showLearnFirst && state.studyCards.isNotEmpty()) {
            LearnFirstIntroDialog(
                topicTitle = state.topic?.title.orEmpty(),
                cards = state.studyCards,
                onSpeakCard = onSpeakStudyCard,
                onStartPractice = onDismissLearnFirst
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
    visualMinHeight: Dp = 0.dp
) {
    val tablet = layout != HahoLayout.COMPACT
    val landscape = layout == HahoLayout.TABLET_LANDSCAPE
    BoxWithConstraints(modifier = modifier) {
        val paneHeight = maxHeight
        Column(
            modifier = when (layout) {
                HahoLayout.TABLET_LANDSCAPE -> Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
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
                            .heightIn(min = (paneHeight - 40.dp - HahoTokens.ShadowMedium).coerceAtLeast(0.dp))
                    } else Modifier,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayGlassPill(
                            text = when (item.type) {
                                "mcq" -> "Pilih Jawaban"
                                "input" -> "Tulis Angka"
                                "order" -> "Urutkan"
                                "match" -> "Pasangkan"
                                else -> "Latihan"
                            },
                            fillColor = ClayLavenderTint,
                            lipColor = ClayLavenderTintLip,
                            textColor = ClayCocoa
                        )
                        Text(
                            text = "Tingkat ${item.difficulty}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkMuted
                        )
                    }

                    if (!tablet && item.visual != null) {
                        MathVisualCard(visual = item.visual, revealAnswer = revealAnswer)
                    }

                    ScriptText(
                        text = item.prompt,
                        style = if (tablet) MaterialTheme.typography.headlineLarge
                        else MaterialTheme.typography.headlineSmall,
                        color = ClayCocoa
                    )
                    LatinFallbackLine(item.latin, color = ClayCocoa)

                    if (landscape && item.visual != null) {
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
    modifier: Modifier = Modifier,
    layout: HahoLayout = HahoLayout.COMPACT,
    compactLandscape: Boolean = false,
    onSpeakText: (String) -> Unit = {}
) {
    val tablet = layout != HahoLayout.COMPACT
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(
            when {
                tablet -> 16.dp
                compactLandscape -> 8.dp
                else -> 14.dp
            }
        )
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
                compactLandscape = compactLandscape,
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
                big = tablet,
                compactLandscape = compactLandscape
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
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val letters = listOf("A", "B", "C", "D")
    if (layout == HahoLayout.COMPACT) {
        // Large text: only short numbers fit two to a row.
        val longest = if (isLargeText()) 5 else 26
        val useCompactGrid = compactLandscape && options.size == 4 && options.all { it.length <= longest }
        if (useCompactGrid) {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until 2) {
                            val idx = r * 2 + c
                            val option = options[idx]
                            HahoAnswerOption(
                                letter = letters.getOrElse(idx) { "${idx + 1}" },
                                text = option,
                                optionState = answerOptionState(option, selected, correctAnswer, isSubmitted),
                                locked = isSubmitted,
                                onClick = { onSelect(option) },
                                minHeight = 60.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("mcq_option_$idx")
                            )
                        }
                    }
                }
            }
        } else {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else 12.dp)) {
                options.forEachIndexed { idx, option ->
                    HahoAnswerOption(
                        letter = letters.getOrElse(idx) { "${idx + 1}" },
                        text = option,
                        optionState = answerOptionState(option, selected, correctAnswer, isSubmitted),
                        locked = isSubmitted,
                        onClick = { onSelect(option) },
                        minHeight = if (compactLandscape) 48.dp else Dp.Unspecified,
                        contentPadding = if (compactLandscape) PaddingValues(horizontal = 12.dp, vertical = 8.dp) else PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("mcq_option_$idx")
                    )
                }
            }
        }
        return
    }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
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
    big: Boolean = false,
    compactLandscape: Boolean = false
) {
    val displayBg = when {
        isSubmitted && isCorrect -> ClayMintTint
        isSubmitted && !isCorrect -> ClayCoralTint
        else -> ClayGlassWhite
    }
    val displayLip = when {
        isSubmitted && isCorrect -> ClayMintTintLip
        isSubmitted && !isCorrect -> ClayCoralTintLip
        else -> ClayCardLip
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else 12.dp)) {
        ClayGlassCard(
            fillColor = displayBg,
            lipColor = displayLip,
            cornerRadius = if (compactLandscape) 16.dp else 22.dp,
            lipHeight = if (compactLandscape) 3.dp else 4.dp,
            contentPadding = PaddingValues(
                horizontal = if (compactLandscape) 14.dp else 20.dp,
                vertical = if (compactLandscape) 8.dp else 16.dp
            ),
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
                    style = (if (compactLandscape) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displayMedium)
                        .copy(fontWeight = FontWeight.ExtraBold),
                    color = if (value.isEmpty()) InkMuted else ClayCocoa
                )
                if (isSubmitted && !isCorrect) {
                    ClayGlassPill(
                        text = "Benar: $correctAnswer",
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa
                    )
                }
            }
        }

        val rows = listOf(
            listOf("1", "2", "3", "4", "5"),
            listOf("6", "7", "8", "9", "0")
        )
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else 8.dp)
            ) {
                rowKeys.forEach { digit ->
                    ClayGlassCard(
                        fillColor = SurfaceWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = if (compactLandscape) 14.dp else 18.dp,
                        lipHeight = if (compactLandscape) 3.dp else 4.dp,
                        contentPadding = PaddingValues(vertical = if (compactLandscape) 8.dp else 12.dp),
                        onClick = if (isSubmitted) null else { { onAppend(digit) } },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(
                                min = when {
                                    big -> TabletActionHeight
                                    compactLandscape -> HahoTokens.TouchTargetMin
                                    else -> 52.dp
                                }
                            )
                            .testTag("keypad_$digit")
                    ) {
                        Text(
                            text = digit,
                            style = (when {
                                big -> MaterialTheme.typography.headlineLarge
                                compactLandscape -> MaterialTheme.typography.titleLarge
                                else -> MaterialTheme.typography.headlineSmall
                            }).copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (big) Modifier.padding(vertical = 8.dp) else Modifier)
                        )
                    }
                }
            }
        }

        if (extraKeys.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else 8.dp)
            ) {
                extraKeys.forEach { key ->
                    val label = if (key == " ") "spasi" else key
                    val tag = when (key) {
                        " " -> "keypad_space"
                        "/" -> "keypad_slash"
                        "," -> "keypad_comma"
                        else -> "keypad_minus"
                    }
                    ClayGlassCard(
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        cornerRadius = if (compactLandscape) 14.dp else 18.dp,
                        lipHeight = if (compactLandscape) 3.dp else 4.dp,
                        contentPadding = PaddingValues(vertical = if (compactLandscape) 8.dp else 12.dp),
                        onClick = if (isSubmitted) null else { { onAppend(key) } },
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = if (big) TabletActionHeight else HahoTokens.TouchTargetMin)
                            .testTag(tag)
                    ) {
                        Text(
                            text = label,
                            style = (when {
                                big -> MaterialTheme.typography.headlineLarge
                                compactLandscape -> MaterialTheme.typography.titleLarge
                                else -> MaterialTheme.typography.headlineSmall
                            }).copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                val filler = 5f - 1.5f * extraKeys.size
                if (filler > 0f) Spacer(Modifier.weight(filler))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 10.dp)
        ) {
            ClayGlassButton(
                text = "Hapus Semua",
                onClick = onClear,
                enabled = !isSubmitted && value.isNotEmpty(),
                fillColor = if (!isSubmitted && value.isNotEmpty()) ClayCoralTint else DisabledFill,
                lipColor = if (!isSubmitted && value.isNotEmpty()) ClayCoralTintLip else ClayCardLip,
                textColor = if (!isSubmitted && value.isNotEmpty()) ClayCocoa else DisabledInk,
                height = when {
                    big -> TabletActionHeight
                    compactLandscape -> HahoTokens.TouchTargetMin
                    else -> 50.dp
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("keypad_clear")
            )
            ClayGlassButton(
                text = "Hapus 1",
                onClick = onBackspace,
                enabled = !isSubmitted && value.isNotEmpty(),
                fillColor = if (!isSubmitted && value.isNotEmpty()) ClaySunnyTint else DisabledFill,
                lipColor = if (!isSubmitted && value.isNotEmpty()) ClaySunnyTintLip else ClayCardLip,
                textColor = if (!isSubmitted && value.isNotEmpty()) ClayCocoa else DisabledInk,
                leadingIcon = Icons.AutoMirrored.Rounded.Backspace,
                height = when {
                    big -> TabletActionHeight
                    compactLandscape -> HahoTokens.TouchTargetMin
                    else -> 50.dp
                },
                modifier = Modifier
                    .weight(1f)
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
            color = ClayCocoa
        )

        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 22.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (i in options.indices) {
                    val chosen = orderedSelection.getOrNull(i)
                    Box(
                        modifier = Modifier
                            .widthIn(min = 56.dp)
                            .height(itemMin)
                            .clayGlassSurface(
                                fillColor = if (chosen != null) ClayMintTint else ClayCreamCanvas,
                                lipColor = if (chosen != null) ClayMintTintLip else ClayCardLip,
                                cornerRadius = 14.dp,
                                lipHeight = 3.dp
                            )
                            .padding(bottom = 3.dp)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ScriptText(
                            text = chosen ?: "${i + 1}",
                            style = itemStyle,
                            color = if (chosen != null) ClayCocoa else InkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.forEachIndexed { idx, opt ->
                val isUsed = opt in orderedSelection
                ClayGlassCard(
                    fillColor = if (isUsed) ClaySkyTint else SurfaceWhite,
                    lipColor = if (isUsed) ClaySkyTintLip else ClayCardLip,
                    cornerRadius = 18.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    onClick = if (isSubmitted) null else { { onToggle(opt) } },
                    modifier = Modifier
                        .widthIn(min = 72.dp)
                        .heightIn(min = itemMin)
                        .testTag("order_opt_$idx")
                ) {
                    ScriptText(
                        text = opt,
                        style = itemStyle,
                        color = ClayCocoa,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (!isSubmitted && orderedSelection.isNotEmpty()) {
            ClayGlassButton(
                text = stringResource(R.string.practice_order_reset),
                onClick = onReset,
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.Refresh,
                height = if (big) itemMin else 48.dp,
                modifier = Modifier.testTag("order_reset_button")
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
    val itemMin = if (big) 72.dp else 52.dp
    val leftItems = rawPairs.map { it.substringBefore("=").trim() }
    val pairPalettes = listOf(
        ClaySkyTint to ClaySkyTintLip,
        ClayMintTint to ClayMintTintLip,
        ClayPeachTint to ClayPeachTintLip,
        ClayLavenderTint to ClayLavenderTintLip
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.practice_match_instruction),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = ClayCocoa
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
                    val (fill, lip) = when {
                        isActive -> ClaySunnyYellow to ClaySunnyLip
                        isPaired -> pairPalettes[idx % pairPalettes.size]
                        else -> SurfaceWhite to ClayCardLip
                    }
                    ClayGlassCard(
                        fillColor = fill,
                        lipColor = lip,
                        cornerRadius = 18.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = if (isSubmitted) null else { { onSelectLeft(left) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = itemMin)
                            .testTag("match_left_$idx")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clayGlassSurface(
                                        fillColor = if (isPaired || isActive) SurfaceWhite else ClayCreamCanvas,
                                        lipColor = ClayCardLip,
                                        cornerRadius = 999.dp,
                                        lipHeight = 2.dp
                                    )
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                            }
                            ScriptText(
                                text = left,
                                style = itemStyle,
                                color = ClayCocoa,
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
                    val (fill, lip) = if (leftIdx >= 0) {
                        pairPalettes[leftIdx % pairPalettes.size]
                    } else {
                        SurfaceWhite to ClayCardLip
                    }

                    ClayGlassCard(
                        fillColor = fill,
                        lipColor = lip,
                        cornerRadius = 18.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = if (!isSubmitted && activeLeft != null) { { onSelectRight(right) } } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = itemMin)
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
                                color = ClayCocoa,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            if (leftIdx >= 0) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clayGlassSurface(
                                            fillColor = SurfaceWhite,
                                            lipColor = ClayCardLip,
                                            cornerRadius = 999.dp,
                                            lipHeight = 2.dp
                                        )
                                        .padding(bottom = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${leftIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ClayCocoa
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
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 30.dp,
            lipHeight = 7.dp,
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
                HahoFriend(
                    pose = if (state.earnedStars >= 1) KidPose.HAPPY else KidPose.RAISE,
                    // A phone on its side is short: a smaller Haho keeps the buttons in view.
                    modifier = Modifier.size(if (LocalConfiguration.current.screenHeightDp < 500) 80.dp else 116.dp)
                )

                Text(
                    text = if (state.earnedStars >= 2) "Masyaallah, Hebat!" else "Latihan Selesai!",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "${state.topic?.title.orEmpty()} • Benar ${state.correctCount} dari ${state.originalItemCount.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                if (state.latestMasteryPercent > 0) {
                    ClayGlassPill(
                        text = "Penguasaan Materi: ${state.latestMasteryPercent}%",
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa
                    )
                }

                // Earned 3D clay stars row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..3) {
                        if (i <= state.earnedStars) {
                            Image(
                                painter = rememberPicture(id = R.drawable.clay_ic_star),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(46.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.StarOutline,
                                contentDescription = null,
                                tint = ClayEmptyStar,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }
                }

                if (state.earnedTicket) PlayTicketEarnedRow()

                // Sticker Unlock Callout
                state.earnedSticker?.let { sticker ->
                    ClayGlassCard(
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        cornerRadius = 22.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ClayCocoa,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Stiker Baru Berhasil Diraih!",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ClayCocoa
                                )
                                Text(
                                    text = "${sticker.title} (${sticker.album})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                ClayGlassButtonPair(
                    secondWeight = 1.3f,
                    first = { slot ->
                        ClayGlassButton(
                            text = "Ulangi",
                            onClick = onReplay,
                            fillColor = ClaySkyTint,
                            lipColor = ClaySkyTintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Refresh,
                            modifier = slot
                                .testTag("replay_topic_button")
                        )
                    },
                    second = { slot ->
                        ClayGlassButton(
                            text = "Kembali ke Beranda",
                            onClick = onBackHome,
                            fillColor = ClayCocoa,
                            lipColor = ClayCocoaLip,
                            textColor = SurfaceWhite,
                            leadingIcon = Icons.Rounded.Home,
                            modifier = slot
                                .testTag("finish_home_button")
                        )
                    }
                )
            }
        }
    }
}
