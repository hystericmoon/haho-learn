package com.example.ui.screens

import com.example.ui.components.isScreenTooTightForText
import com.example.ui.components.FitText
import com.example.ui.components.KidPose
import com.example.ui.components.HahoFriend
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ScenarioChoice
import com.example.data.model.ScenarioStep
import com.example.ui.components.PlayTicketEarnedRow
import com.example.ui.ScenarioUiState
import com.example.audio.IndonesianTtsSpeaker
import com.example.ui.components.CLAY_BUTTON_PAIR_MIN_WIDTH
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassButtonPair
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoIconButton
import com.example.ui.components.StorySceneBanner
import com.example.ui.components.isPhoneLandscape
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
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
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.InkPurpleMuted

/**
 * Pancasila Values Scenario Engine (unscored by design per curriculum-spec.md).
 * No right/wrong grading — every choice opens a warm, empathetic outcome & Pancasila value
 * reflection so children can safely explore consequences and try other perspectives.
 */
@Composable
fun ScenarioScreen(
    state: ScenarioUiState,
    onExit: () -> Unit,
    onSpeakStory: () -> Unit,
    onSelectChoice: (ScenarioChoice) -> Unit,
    onTryAnotherChoice: () -> Unit,
    onNextStep: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    if (state.isComplete) {
        ScenarioCompleteView(
            state = state,
            onBackHome = onExit,
            onReplay = onReplay,
            modifier = modifier
        )
        return
    }

    val lesson = state.lesson ?: return
    val step = state.currentStep ?: return
    val isLast = state.currentStepIndex == lesson.steps.lastIndex
    val progress = if (lesson.steps.isNotEmpty()) {
        (state.currentStepIndex + if (state.selectedChoice != null) 1 else 0).toFloat() / lesson.steps.size
    } else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isCompactHeader = maxWidth < 600.dp
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val isWide = maxWidth >= 680.dp || phoneLandscape

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactHeader) 14.dp else 18.dp,
                    vertical = if (phoneLandscape) 6.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 14.dp)
        ) {
            // Header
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
                            modifier = Modifier.testTag("scenario_back_button")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ClayGlassPill(
                            text = "Tanpa Skor",
                            fillColor = ClayCoralTint,
                            lipColor = ClayCoralTintLip,
                            textColor = ClayCocoa,
                            icon = Icons.Rounded.Favorite,
                            iconTint = ClayCocoa
                        )
                        if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Dengarkan cerita",
                                onClick = onSpeakStory,
                                fillColor = ClaySunnyYellow,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("scenario_audio_button")
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FitText(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scenario_header_title")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayGlassProgressBar(
                                progress = progress,
                                fillColor = ClayMintGreen,
                                height = 12.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Adegan ${state.currentStepIndex + 1}/${lesson.steps.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("scenario_progress_counter")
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
                        modifier = Modifier.testTag("scenario_back_button")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FitText(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("scenario_header_title")
                            )
                            ClayGlassPill(
                                text = "Tanpa Skor",
                                fillColor = ClayCoralTint,
                                lipColor = ClayCoralTintLip,
                                textColor = ClayCocoa,
                                icon = Icons.Rounded.Favorite,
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
                                fillColor = ClayMintGreen,
                                height = 12.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Adegan ${state.currentStepIndex + 1}/${lesson.steps.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("scenario_progress_counter")
                            )
                        }
                    }
                    if (IndonesianTtsSpeaker.VOICE_ENABLED) {
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Dengarkan cerita",
                            onClick = onSpeakStory,
                            fillColor = ClaySunnyYellow,
                            iconTint = ClayCocoa,
                            modifier = Modifier.testTag("scenario_audio_button")
                        )
                    }
                }
            }

            // Tablet split-pane
            Box(modifier = Modifier.weight(1f)) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 12.dp else 18.dp)
                    ) {
                        ScenarioStoryPane(
                            step = step,
                            cpRef = lesson.cpRef,
                            compactLandscape = phoneLandscape,
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState())
                        )
                        ScenarioInteractionPane(
                            step = step,
                            selectedChoice = state.selectedChoice,
                            onSelectChoice = onSelectChoice,
                            compactLandscape = phoneLandscape,
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ScenarioStoryPane(
                            step = step,
                            cpRef = lesson.cpRef,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ScenarioInteractionPane(
                            step = step,
                            selectedChoice = state.selectedChoice,
                            onSelectChoice = onSelectChoice,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (state.selectedChoice != null) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackButtons = maxWidth < CLAY_BUTTON_PAIR_MIN_WIDTH
                    if (stackButtons) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayGlassButton(
                                text = if (isLast) "Selesai" else "Lanjut Cerita",
                                onClick = onNextStep,
                                fillColor = ClayMintGreen,
                                lipColor = ClayMintLip,
                                textColor = ClayCocoa,
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                height = 52.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scenario_next_button")
                            )
                            ClayGlassButton(
                                text = "Lihat Pilihan Lain",
                                onClick = onTryAnotherChoice,
                                fillColor = ClaySunnyTint,
                                lipColor = ClaySunnyTintLip,
                                textColor = ClayCocoa,
                                leadingIcon = Icons.Rounded.Explore,
                                height = 52.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scenario_try_other")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayGlassButton(
                                text = "Lihat Pilihan Lain",
                                onClick = onTryAnotherChoice,
                                fillColor = ClaySunnyTint,
                                lipColor = ClaySunnyTintLip,
                                textColor = ClayCocoa,
                                leadingIcon = Icons.Rounded.Explore,
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scenario_try_other")
                            )
                            ClayGlassButton(
                                text = if (isLast) "Selesai" else "Lanjut Cerita",
                                onClick = onNextStep,
                                fillColor = ClayMintGreen,
                                lipColor = ClayMintLip,
                                textColor = ClayCocoa,
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scenario_next_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScenarioStoryPane(
    step: ScenarioStep,
    @Suppress("UNUSED_PARAMETER") cpRef: String,
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = if (compactLandscape) 22.dp else 26.dp,
        lipHeight = if (compactLandscape) 4.dp else 5.dp,
        contentPadding = PaddingValues(if (compactLandscape) 12.dp else 18.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp)) {
            StorySceneBanner(
                scene = step.scene,
                characters = step.characters,
                height = if (compactLandscape) 92.dp else 148.dp
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                step.characters.forEach { name ->
                    ClayGlassPill(
                        text = name,
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa
                    )
                }
            }

            Text(
                text = step.story,
                style = MaterialTheme.typography.bodyLarge,
                color = ClayCocoa
            )
        }
    }
}

@Composable
private fun ScenarioInteractionPane(
    step: ScenarioStep,
    selectedChoice: ScenarioChoice?,
    onSelectChoice: (ScenarioChoice) -> Unit,
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp)
    ) {
        ClayGlassCard(
            fillColor = ClaySunnyTint,
            lipColor = ClaySunnyTintLip,
            cornerRadius = if (compactLandscape) 18.dp else 22.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(if (compactLandscape) 12.dp else 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = step.question,
                style = (if (compactLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                    .copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )
        }

        if (selectedChoice == null) {
            val pillPalettes = listOf(
                ClayMintTint to ClayMintTintLip,
                ClaySkyTint to ClaySkyTintLip,
                ClayLavenderTint to ClayLavenderTintLip
            )
            step.choices.forEachIndexed { idx, choice ->
                val (pillFill, pillLip) = pillPalettes[idx % pillPalettes.size]
                ClayGlassCard(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = if (compactLandscape) 18.dp else 22.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(if (compactLandscape) 12.dp else 16.dp),
                    onClick = { onSelectChoice(choice) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scenario_choice_$idx")
                ) {
                    val number: @Composable () -> Unit = {
                        ClayGlassPill(
                            text = "Pilihan ${idx + 1}",
                            fillColor = pillFill,
                            lipColor = pillLip,
                            textColor = ClayCocoa
                        )
                    }
                    val label: @Composable (Modifier) -> Unit = { labelModifier ->
                        Text(
                            text = choice.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ClayCocoa,
                            modifier = labelModifier
                        )
                    }
                    // With large text the choice's words go under its number, to get the width.
                    if (isScreenTooTightForText(500.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            number()
                            label(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            number()
                            label(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            // Unscored empathetic reflection & outcome card
            ClayGlassCard(
                fillColor = ClayMintTint,
                lipColor = ClayMintTintLip,
                cornerRadius = 26.dp,
                lipHeight = 5.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scenario_reflection_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HahoFriend(
                            pose = KidPose.THINK,
                            contentDesc = "Sahabat Haho menemani renungan",
                            modifier = Modifier.size(80.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ClayGlassPill(
                                text = selectedChoice.sila,
                                fillColor = ClaySunnyYellow,
                                lipColor = ClaySunnyLip,
                                textColor = ClayCocoa,
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = ClayCocoa,
                                maxLines = Int.MAX_VALUE
                            )
                            Text(
                                text = "Apa yang terjadi?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                        }
                    }

                    Text(
                        text = selectedChoice.outcome,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ClayCocoa
                    )

                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Renungan Haho: ${selectedChoice.valueNote}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ClayCocoa
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenarioCompleteView(
    state: ScenarioUiState,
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
                HahoFriend(
                    pose = KidPose.HAPPY,
                    contentDesc = "Haho merayakan refleksi Pancasila",
                    modifier = Modifier.size(116.dp)
                )
                ClayGlassPill(
                    text = "Refleksi Nilai Pancasila",
                    fillColor = ClayCoralTint,
                    lipColor = ClayCoralTintLip,
                    textColor = ClayCocoa,
                    icon = Icons.Rounded.Favorite,
                    iconTint = ClayCocoa
                )
                Text(
                    text = "Masyaallah, Pilihan yang Bijak!",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = state.lesson?.closingMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPurpleMuted,
                    textAlign = TextAlign.Center
                )
                if (state.earnedTicket) PlayTicketEarnedRow()
                state.earnedSticker?.let { sticker ->
                    ClayGlassPill(
                        text = "Stiker Baru: ${sticker.title} (${sticker.album})",
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        textColor = ClayCocoa,
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = ClayCocoa,
                        maxLines = Int.MAX_VALUE
                    )
                }
                Spacer(Modifier.height(4.dp))
                ClayGlassButtonPair(
                    secondWeight = 1.3f,
                    first = { slot ->
                        ClayGlassButton(
                            text = "Ulangi Cerita",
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
