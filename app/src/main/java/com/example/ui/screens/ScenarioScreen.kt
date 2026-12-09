package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import com.example.ui.ScenarioUiState
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.StorySceneBanner
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .notebookDotBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onExit,
                modifier = Modifier.testTag("scenario_back_button")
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
                        text = "Tanpa Skor",
                        fillColor = PastelPeach,
                        icon = Icons.Rounded.Favorite
                    )
                }
                HahoProgressBar(
                    progress = progress,
                    fillColor = KomoGreen,
                    height = 16.dp,
                    label = "Adegan ${state.currentStepIndex + 1}/${lesson.steps.size}"
                )
            }
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Dengarkan cerita",
                onClick = onSpeakStory,
                fillColor = SunYellow,
                modifier = Modifier.testTag("scenario_audio_button")
            )
        }

        // Tablet split-pane
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isWide = maxWidth >= 680.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ScenarioStoryPane(
                        step = step,
                        cpRef = lesson.cpRef,
                        modifier = Modifier
                            .weight(0.50f)
                            .verticalScroll(rememberScrollState())
                    )
                    ScenarioInteractionPane(
                        step = step,
                        selectedChoice = state.selectedChoice,
                        isLast = isLast,
                        onSelectChoice = onSelectChoice,
                        onTryAnotherChoice = onTryAnotherChoice,
                        onNextStep = onNextStep,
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
                        isLast = isLast,
                        onSelectChoice = onSelectChoice,
                        onTryAnotherChoice = onTryAnotherChoice,
                        onNextStep = onNextStep,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScenarioStoryPane(
    step: ScenarioStep,
    cpRef: String,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(18.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StorySceneBanner(
                scene = step.scene,
                characters = step.characters,
                height = 148.dp
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                step.characters.forEach { name ->
                    HahoStickerBadge(text = name, fillColor = PastelSky)
                }
            }

            Text(
                text = step.story,
                style = MaterialTheme.typography.bodyLarge,
                color = InkPurple
            )

            Text(
                text = "CP: $cpRef",
                style = MaterialTheme.typography.labelSmall,
                color = InkPurpleMuted
            )
        }
    }
}

@Composable
private fun ScenarioInteractionPane(
    step: ScenarioStep,
    selectedChoice: ScenarioChoice?,
    isLast: Boolean,
    onSelectChoice: (ScenarioChoice) -> Unit,
    onTryAnotherChoice: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HahoTile(
            fillColor = PastelButter,
            cornerRadius = HahoTokens.RadiusMedium,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = step.question,
                style = MaterialTheme.typography.titleLarge,
                color = InkPurple
            )
        }

        if (selectedChoice == null) {
            val colors = listOf(PastelMint, PastelSky, PastelLilac)
            step.choices.forEachIndexed { idx, choice ->
                HahoTile(
                    fillColor = SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onSelectChoice(choice) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scenario_choice_$idx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HahoStickerBadge(
                            text = "Pilihan ${idx + 1}",
                            fillColor = colors[idx % colors.size]
                        )
                        Text(
                            text = choice.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkPurple,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            // Unscored empathetic reflection & outcome card
            HahoTile(
                fillColor = PastelMint.copy(alpha = 0.5f),
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = HahoTokens.ShadowMedium,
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
                        KomoMascot(pose = KomoPose.THINKING, size = 68.dp, animate = false)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HahoStickerBadge(
                                text = selectedChoice.sila,
                                fillColor = SunYellow,
                                icon = Icons.Rounded.AutoAwesome
                            )
                            Text(
                                text = "Apa yang terjadi?",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPurple
                            )
                        }
                    }

                    Text(
                        text = selectedChoice.outcome,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkPurple
                    )

                    HahoTile(
                        fillColor = SurfaceWhite,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Renungan Komo: ${selectedChoice.valueNote}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = InkPurple
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackButtons = maxWidth < 380.dp
                        if (stackButtons) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HahoButton(
                                    text = if (isLast) "Selesai" else "Lanjut Cerita",
                                    onClick = onNextStep,
                                    fillColor = KomoGreen,
                                    textColor = SurfaceWhite,
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    shadowSize = HahoTokens.ShadowSmall,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scenario_next_button")
                                )
                                HahoButton(
                                    text = "Lihat Pilihan Lain",
                                    onClick = onTryAnotherChoice,
                                    fillColor = PastelButter,
                                    leadingIcon = Icons.Rounded.Explore,
                                    shadowSize = HahoTokens.ShadowSmall,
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
                                HahoButton(
                                    text = "Lihat Pilihan Lain",
                                    onClick = onTryAnotherChoice,
                                    fillColor = PastelButter,
                                    leadingIcon = Icons.Rounded.Explore,
                                    shadowSize = HahoTokens.ShadowSmall,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("scenario_try_other")
                                )
                                HahoButton(
                                    text = if (isLast) "Selesai" else "Lanjut Cerita",
                                    onClick = onNextStep,
                                    fillColor = KomoGreen,
                                    textColor = SurfaceWhite,
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    shadowSize = HahoTokens.ShadowSmall,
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
            .notebookDotBackground()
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
                KomoMascot(pose = KomoPose.CHEERING, size = 122.dp, animate = true)
                HahoStickerBadge(
                    text = "Refleksi Nilai Pancasila",
                    fillColor = PastelPink,
                    icon = Icons.Rounded.Favorite
                )
                Text(
                    text = "Masyaallah, Pilihan yang Bijak!",
                    style = MaterialTheme.typography.displayMedium,
                    color = InkPurple,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = state.lesson?.closingMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPurpleMuted,
                    textAlign = TextAlign.Center
                )
                state.earnedSticker?.let { sticker ->
                    HahoStickerBadge(
                        text = "Stiker Baru: ${sticker.title} (${sticker.album})",
                        fillColor = PastelButter,
                        icon = Icons.Rounded.AutoAwesome
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HahoButton(
                        text = "Ulangi Cerita",
                        onClick = onReplay,
                        fillColor = PastelSky,
                        leadingIcon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                    HahoButton(
                        text = "Kembali ke Beranda",
                        onClick = onBackHome,
                        fillColor = KomoGreen,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.Rounded.Home,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}
