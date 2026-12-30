package com.example.ui.screens

import com.example.ui.components.CappedFontScale
import com.example.ui.components.FitText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.ClaySoundEffects
import com.example.audio.Juz30AudioState
import com.example.audio.Juz30RecitationPlayer
import com.example.data.Juz30GameMode
import com.example.data.Juz30PuzzleEngine
import com.example.data.Juz30Round
import com.example.data.Juz30Stage
import com.example.data.Juz30TextChoice
import com.example.data.Juz30WordChoice
import com.example.data.model.Juz30Surah
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.HahoIconButton
import com.example.ui.components.isReducedMotionEnabled
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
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
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class RoundOutcome { PLAYING, CORRECT, RETRY }

private val CANDY_BLOCK_PALETTES = listOf(
    ClaySkyTint to ClaySkyTintLip,
    ClayMintTint to ClayMintTintLip,
    ClaySunnyTint to ClaySunnyTintLip,
    ClayLavenderTint to ClayLavenderTintLip,
    ClayPeachTint to ClayPeachTintLip
)

/**
 * Interactive Clay + Glass Puzzle Juz 30 gameplay board supporting all 3 game modes:
 * 1. Isi Kata Kosong (tappable Arabic word blocks)
 * 2. Lanjutkan Ayat (4 continuation choices)
 * 3. Ayat yang Hilang (3-ayah sequence + 4 full-ayah choices)
 * Plus real human Qari recitation, Latin + Kemenag hint card, streak badge, and 3-star summary.
 */
@Composable
internal fun Juz30GameplayScreen(
    surah: Juz30Surah,
    stage: Juz30Stage,
    allSurahs: List<Juz30Surah>,
    playSeed: Long,
    recitationPlayer: Juz30RecitationPlayer,
    isWide: Boolean,
    phoneLandscape: Boolean,
    hasNextStage: Boolean,
    onStageCompleted: (stageId: String, stars: Int) -> Boolean,
    onNextStage: () -> Unit,
    onReplay: () -> Unit,
    onBackToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rounds = remember(stage.id, playSeed) {
        Juz30PuzzleEngine.generateStageRounds(stage, surah, allSurahs, seed = playSeed)
    }
    val audioState by recitationPlayer.state.collectAsStateWithLifecycle()
    val reducedMotion = isReducedMotionEnabled()
    val scope = rememberCoroutineScope()

    var roundIndex by remember(stage.id, playSeed) { mutableIntStateOf(0) }
    var mistakes by remember(stage.id, playSeed) { mutableIntStateOf(0) }
    var streak by remember(stage.id, playSeed) { mutableIntStateOf(0) }
    var showHint by remember(stage.id, playSeed, roundIndex) { mutableStateOf(false) }
    var outcome by remember(stage.id, playSeed, roundIndex) { mutableStateOf(RoundOutcome.PLAYING) }
    var wrongChoiceIds by remember(stage.id, playSeed, roundIndex) { mutableStateOf(emptySet<String>()) }
    var finished by remember(stage.id, playSeed) { mutableStateOf(false) }
    var earnedStars by remember(stage.id, playSeed) { mutableIntStateOf(3) }
    var awardedBonusStar by remember(stage.id, playSeed) { mutableStateOf(false) }

    // Fill-blanks slot assignments: blankWordIndex -> chosen Juz30WordChoice
    val filledSlots = remember(stage.id, playSeed, roundIndex) {
        mutableStateMapOf<Int, Juz30WordChoice>()
    }

    val shakeOffset = remember(stage.id, playSeed, roundIndex) { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose { recitationPlayer.stop() }
    }

    LaunchedEffect(roundIndex, stage.id, playSeed) {
        recitationPlayer.stop()
    }

    fun triggerShake() {
        if (reducedMotion) return
        scope.launch {
            shakeOffset.snapTo(0f)
            for (target in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    fun advanceOrFinish() {
        recitationPlayer.stop()
        if (roundIndex + 1 < rounds.size) {
            roundIndex += 1
        } else {
            val stars = Juz30PuzzleEngine.calculateStars(rounds.size, mistakes)
            earnedStars = stars
            awardedBonusStar = onStageCompleted(stage.id, stars)
            finished = true
            ClaySoundEffects.star()
        }
    }

    // Auto-advance slightly after a correct answer so gameplay feels joyful and rhythmic.
    LaunchedEffect(outcome, roundIndex, finished) {
        if (outcome == RoundOutcome.CORRECT && !finished) {
            delay(1050L)
            advanceOrFinish()
        }
    }

    if (finished) {
        Juz30CelebrationSummary(
            surah = surah,
            stage = stage,
            earnedStars = earnedStars,
            awardedBonusStar = awardedBonusStar,
            mistakes = mistakes,
            hasNextStage = hasNextStage,
            compact = phoneLandscape,
            onNextStage = onNextStage,
            onReplay = onReplay,
            onBackToMap = onBackToMap,
            modifier = modifier
        )
        return
    }

    val currentRound = rounds.getOrNull(roundIndex)
    if (currentRound == null) {
        onBackToMap()
        return
    }

    val targetAyah = currentRound.targetAyah
    val bounceScale by animateFloatAsState(
        targetValue = if (outcome == RoundOutcome.CORRECT && !reducedMotion) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "juz30_correct_bounce"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("juz30_gameplay_root"),
        verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 10.dp)
    ) {
        // 1. Compact HUD Top Bar (Qari & Hint stay inline on phone landscape, attached below Ayah elsewhere)
        Juz30GameplayTopBar(
            surah = surah,
            roundIndex = roundIndex,
            totalRounds = rounds.size,
            streak = streak,
            showHint = showHint,
            audioState = audioState,
            targetAyahNumber = targetAyah.ayah,
            compact = phoneLandscape,
            showInlineActions = phoneLandscape,
            onBack = {
                recitationPlayer.stop()
                onBackToMap()
            },
            onPlayQari = {
                recitationPlayer.playAyah(targetAyah.surah, targetAyah.ayah)
            },
            onToggleHint = {
                ClaySoundEffects.tap()
                showHint = !showHint
            }
        )

        // Gentle no-internet hint banner (never blocks play)
        val offlineMessage = (audioState as? Juz30AudioState.OfflineHint)?.message
        AnimatedVisibility(
            visible = offlineMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (offlineMessage != null) {
                ClayGlassCard(
                    fillColor = ClayAmberTint,
                    lipColor = ClayAmberTintLip,
                    cornerRadius = 16.dp,
                    lipHeight = 3.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = { recitationPlayer.clearHint() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("juz30_offline_audio_hint")
                ) {
                    Text(
                        text = offlineMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa
                    )
                }
            }
        }

        // 2. Adaptive Cozy Puzzle Desk:
        //    - Phone Landscape + MissingAyah: 2-column split so 3-ayah sequence + 4 choices never clip.
        //    - Phone Landscape + FillBlanks / ContinueAyah: calm centered stack (Ayah wide -> pills centered below).
        //    - Phone Portrait & Tablet: vertically centered Cozy Desk with attached Dengar/Arti strip & tray dock.
        val boardModifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
            }

        val onPickWordHandler: (Juz30WordChoice) -> Unit = { choice ->
            handleFillBlankTap(
                round = currentRound as Juz30Round.FillBlanks,
                choice = choice,
                filledSlots = filledSlots,
                onWrong = {
                    mistakes += 1
                    streak = 0
                    outcome = RoundOutcome.RETRY
                    ClaySoundEffects.retry()
                    triggerShake()
                },
                onCorrect = {
                    streak += 1
                    outcome = RoundOutcome.CORRECT
                    ClaySoundEffects.correct()
                }
            )
        }
        val onPickChoiceHandler: (Juz30TextChoice) -> Unit = { choice ->
            if (outcome != RoundOutcome.CORRECT) {
                if (choice.isCorrect) {
                    streak += 1
                    outcome = RoundOutcome.CORRECT
                    ClaySoundEffects.correct()
                } else {
                    mistakes += 1
                    streak = 0
                    wrongChoiceIds = wrongChoiceIds + choice.id
                    outcome = RoundOutcome.RETRY
                    ClaySoundEffects.retry()
                    triggerShake()
                }
            }
        }

        if (phoneLandscape && currentRound.mode == Juz30GameMode.MISSING_AYAH) {
            Row(
                modifier = boardModifier,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    Juz30ModeHeaderPill(round = currentRound, outcome = outcome, compact = true)
                    Juz30RoundPromptCard(
                        round = currentRound,
                        filledSlots = filledSlots,
                        outcome = outcome,
                        compact = true,
                        isWide = false,
                        showAttachedActions = false,
                        showHint = showHint,
                        audioState = audioState,
                        onPlayQari = { recitationPlayer.playAyah(targetAyah.surah, targetAyah.ayah) },
                        onToggleHint = {
                            ClaySoundEffects.tap()
                            showHint = !showHint
                        },
                        onClearSlot = { blankWordIdx ->
                            if (outcome != RoundOutcome.CORRECT) {
                                ClaySoundEffects.tap()
                                filledSlots.remove(blankWordIdx)
                                if (outcome == RoundOutcome.RETRY) outcome = RoundOutcome.PLAYING
                            }
                        }
                    )
                    if (showHint) {
                        Juz30HintCard(
                            latin = targetAyah.latin,
                            translationId = targetAyah.translationId,
                            compact = true
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    Juz30RoundInteractionTray(
                        round = currentRound,
                        filledSlots = filledSlots,
                        wrongChoiceIds = wrongChoiceIds,
                        outcome = outcome,
                        compact = true,
                        isWide = false,
                        onPickWord = onPickWordHandler,
                        onPickChoice = onPickChoiceHandler
                    )
                }
            }
        } else {
            Box(
                modifier = boardModifier,
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWide && !phoneLandscape) 780.dp else 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        if (phoneLandscape) 8.dp else if (isWide) 16.dp else 14.dp,
                        Alignment.CenterVertically
                    )
                ) {
                    Juz30ModeHeaderPill(round = currentRound, outcome = outcome, compact = phoneLandscape)

                    Juz30RoundPromptCard(
                        round = currentRound,
                        filledSlots = filledSlots,
                        outcome = outcome,
                        compact = phoneLandscape,
                        isWide = isWide,
                        showAttachedActions = !phoneLandscape,
                        showHint = showHint,
                        audioState = audioState,
                        onPlayQari = { recitationPlayer.playAyah(targetAyah.surah, targetAyah.ayah) },
                        onToggleHint = {
                            ClaySoundEffects.tap()
                            showHint = !showHint
                        },
                        onClearSlot = { blankWordIdx ->
                            if (outcome != RoundOutcome.CORRECT) {
                                ClaySoundEffects.tap()
                                filledSlots.remove(blankWordIdx)
                                if (outcome == RoundOutcome.RETRY) outcome = RoundOutcome.PLAYING
                            }
                        }
                    )

                    AnimatedVisibility(visible = showHint, enter = fadeIn(), exit = fadeOut()) {
                        Juz30HintCard(
                            latin = targetAyah.latin,
                            translationId = targetAyah.translationId,
                            compact = phoneLandscape
                        )
                    }

                    // Soft docked puzzle-piece tray for tactile cohesion
                    ClayGlassCard(
                        fillColor = ClayGlassWhite.copy(alpha = 0.72f),
                        lipColor = ClayCardLip.copy(alpha = 0.6f),
                        cornerRadius = if (phoneLandscape) 20.dp else 26.dp,
                        lipHeight = if (phoneLandscape) 3.dp else 4.dp,
                        contentPadding = PaddingValues(
                            horizontal = if (phoneLandscape) 10.dp else if (isWide) 18.dp else 12.dp,
                            vertical = if (phoneLandscape) 8.dp else if (isWide) 16.dp else 14.dp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Juz30RoundInteractionTray(
                            round = currentRound,
                            filledSlots = filledSlots,
                            wrongChoiceIds = wrongChoiceIds,
                            outcome = outcome,
                            compact = phoneLandscape,
                            isWide = isWide || phoneLandscape,
                            onPickWord = onPickWordHandler,
                            onPickChoice = onPickChoiceHandler
                        )
                    }
                }
            }
        }
    }
}

private fun handleFillBlankTap(
    round: Juz30Round.FillBlanks,
    choice: Juz30WordChoice,
    filledSlots: MutableMap<Int, Juz30WordChoice>,
    onWrong: () -> Unit,
    onCorrect: () -> Unit
) {
    if (filledSlots.values.any { it.id == choice.id }) return
    val nextSlot = round.blankIndices.firstOrNull { it !in filledSlots } ?: return
    ClaySoundEffects.tap()
    filledSlots[nextSlot] = choice

    if (filledSlots.size == round.blankIndices.size) {
        val allMatch = round.blankIndices.all { idx ->
            val expectedNorm = Juz30PuzzleEngine.normalizeArabic(round.words[idx])
            filledSlots[idx]?.normalized == expectedNorm
        }
        if (allMatch) {
            onCorrect()
        } else {
            onWrong()
        }
    }
}

@Composable
private fun Juz30GameplayTopBar(
    surah: Juz30Surah,
    roundIndex: Int,
    totalRounds: Int,
    streak: Int,
    showHint: Boolean,
    audioState: Juz30AudioState,
    targetAyahNumber: Int,
    compact: Boolean,
    showInlineActions: Boolean,
    onBack: () -> Unit,
    onPlayQari: () -> Unit,
    onToggleHint: () -> Unit
) {
    val progress = if (totalRounds > 0) ((roundIndex + 1).toFloat() / totalRounds.toFloat()).coerceIn(0f, 1f) else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz30_gameplay_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Kembali ke Peta Juz 30",
            onClick = onBack,
            fillColor = ClayGlassWhite,
            iconTint = ClayCocoa,
            modifier = Modifier.testTag("juz30_gameplay_back")
        )

        // Stage title + progress pill
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FitText(
                    text = "${surah.transliteration} · Ayat $targetAyahNumber",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (streak >= 2) ClaySunnyYellow else ClayGlassWhite)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .testTag("juz30_streak_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (streak >= 2) Icons.Rounded.LocalFireDepartment else Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (streak >= 2) TerracottaCoral else MarigoldAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    FitText(
                        text = if (streak >= 2) "$streak beruntun" else "${roundIndex + 1}/$totalRounds",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 7.dp else 9.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ClayCardLip.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(RoundedCornerShape(999.dp))
                        .background(ClayMintGreen)
                )
            }
        }

        if (showInlineActions) {
            Juz30QariActionPill(
                audioState = audioState,
                showLabel = false,
                onClick = onPlayQari
            )
            Juz30HintActionPill(
                showHint = showHint,
                showLabel = false,
                onClick = onToggleHint
            )
        }
    }
}

@Composable
private fun Juz30QariActionPill(
    audioState: Juz30AudioState,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoadingAudio = audioState is Juz30AudioState.Loading
    val isPlayingAudio = audioState is Juz30AudioState.Playing
    val audioDesc = if (isPlayingAudio) "Hentikan bacaan qari" else "Dengar bacaan qari"
    ClayGlassCard(
        fillColor = if (isPlayingAudio) TerracottaCoral else ClaySkyTint,
        lipColor = if (isPlayingAudio) ClayCoralLip else ClaySkyTintLip,
        cornerRadius = 999.dp,
        lipHeight = 3.dp,
        contentPadding = PaddingValues(horizontal = if (showLabel) 14.dp else 0.dp, vertical = 8.dp),
        onClick = onClick,
        modifier = modifier
            .widthIn(min = HahoTokens.TouchTargetMin)
            .heightIn(min = HahoTokens.TouchTargetMin)
            .semantics { contentDescription = audioDesc }
            .testTag("juz30_qari_speaker_btn")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier.align(Alignment.Center)
        ) {
            if (isLoadingAudio) {
                CircularProgressIndicator(
                    color = ClayCocoa,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlayingAudio) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (isPlayingAudio) SurfaceWhite else ClayCocoa,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (showLabel) {
                CappedFontScale {
                    FitText(
                        text = if (isPlayingAudio) "Berhenti" else "Dengar Qari",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isPlayingAudio) SurfaceWhite else ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
private fun Juz30HintActionPill(
    showHint: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hintDesc = if (showHint) "Tutup petunjuk arti" else "Lihat petunjuk arti"
    ClayGlassCard(
        fillColor = if (showHint) ClaySunnyYellow else ClaySunnyTint,
        lipColor = if (showHint) ClaySunnyLip else ClaySunnyTintLip,
        cornerRadius = 999.dp,
        lipHeight = 3.dp,
        contentPadding = PaddingValues(horizontal = if (showLabel) 14.dp else 0.dp, vertical = 8.dp),
        onClick = onClick,
        modifier = modifier
            .widthIn(min = HahoTokens.TouchTargetMin)
            .heightIn(min = HahoTokens.TouchTargetMin)
            .semantics { contentDescription = hintDesc }
            .testTag("juz30_hint_btn")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = ClayCocoa,
                modifier = Modifier.size(20.dp)
            )
            if (showLabel) {
                CappedFontScale {
                    FitText(
                        text = if (showHint) "Tutup Arti" else "Lihat Arti",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
private fun Juz30ModeHeaderPill(
    round: Juz30Round,
    outcome: RoundOutcome,
    compact: Boolean
) {
    val bg = when (outcome) {
        RoundOutcome.CORRECT -> ClayMintTint
        RoundOutcome.RETRY -> ClayCoralTint
        RoundOutcome.PLAYING -> ClayLavenderTint
    }
    val text = when (outcome) {
        RoundOutcome.CORRECT -> "Masyaallah! Tepat sekali!"
        RoundOutcome.RETRY -> "Hampir tepat! Coba pilihan lain, ya."
        RoundOutcome.PLAYING -> round.mode.label
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 5.dp else 7.dp)
            .testTag("juz30_mode_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (outcome == RoundOutcome.CORRECT) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ForestTeal,
                modifier = Modifier.size(16.dp)
            )
        }
        FitText(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Juz30RoundPromptCard(
    round: Juz30Round,
    filledSlots: Map<Int, Juz30WordChoice>,
    outcome: RoundOutcome,
    compact: Boolean,
    isWide: Boolean,
    showAttachedActions: Boolean,
    showHint: Boolean,
    audioState: Juz30AudioState,
    onPlayQari: () -> Unit,
    onToggleHint: () -> Unit,
    onClearSlot: (Int) -> Unit
) {
    val cardFill = when (outcome) {
        RoundOutcome.CORRECT -> ClayMintTint
        RoundOutcome.RETRY -> ClayGlassWhite
        RoundOutcome.PLAYING -> ClayGlassWhite
    }
    val cardLip = when (outcome) {
        RoundOutcome.CORRECT -> ClayMintLip
        RoundOutcome.RETRY -> ClayCoralTintLip
        RoundOutcome.PLAYING -> ClayCardLip
    }

    ClayGlassCard(
        fillColor = cardFill,
        lipColor = cardLip,
        cornerRadius = if (compact) 22.dp else 28.dp,
        lipHeight = if (compact) 4.dp else 6.dp,
        contentPadding = PaddingValues(
            horizontal = if (compact) 14.dp else if (isWide) 24.dp else 16.dp,
            vertical = if (compact) 12.dp else if (isWide) 22.dp else 16.dp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz30_prompt_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                when (round) {
                    is Juz30Round.FillBlanks -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            round.words.forEachIndexed { idx, word ->
                                if (idx in round.blankIndices) {
                                    val placed = filledSlots[idx]
                                    val slotFill = when {
                                        outcome == RoundOutcome.CORRECT -> ClayMintGreen
                                        placed != null && outcome == RoundOutcome.RETRY -> ClayCoralTint
                                        placed != null -> ClaySunnyTint
                                        else -> ClayAmberTint
                                    }
                                    val slotBorder = when {
                                        outcome == RoundOutcome.CORRECT -> ForestTeal
                                        placed != null && outcome == RoundOutcome.RETRY -> TerracottaCoral
                                        placed != null -> ClaySunnyLip
                                        else -> ClayCardLip
                                    }
                                    Box(
                                        modifier = Modifier
                                            .widthIn(min = 76.dp)
                                            .heightIn(min = HahoTokens.TouchTargetMin)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(slotFill)
                                            .border(2.dp, slotBorder, RoundedCornerShape(16.dp))
                                            .clickable(enabled = placed != null && outcome != RoundOutcome.CORRECT) {
                                                onClearSlot(idx)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("juz30_blank_slot_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = placed?.arabic ?: "・・・",
                                            style = amiriArabicStyle(
                                                fontSize = if (compact) 22.sp else if (isWide) 32.sp else 27.sp,
                                                lineHeight = if (compact) 36.sp else if (isWide) 50.sp else 44.sp,
                                                color = if (placed != null) ClayCocoa else InkMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        )
                                    }
                                } else {
                                    Text(
                                        text = word,
                                        style = amiriArabicStyle(
                                            fontSize = if (compact) 23.sp else if (isWide) 33.sp else 28.sp,
                                            lineHeight = if (compact) 40.sp else if (isWide) 54.sp else 48.sp,
                                            color = ClayCocoa,
                                            textAlign = TextAlign.Center
                                        ),
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Text(
                                text = ayahEndOrnament(round.targetAyah.ayah),
                                style = amiriArabicStyle(
                                    fontSize = if (compact) 20.sp else if (isWide) 26.sp else 23.sp,
                                    lineHeight = if (compact) 36.sp else if (isWide) 48.sp else 44.sp,
                                    color = MarigoldAmber,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    is Juz30Round.ContinueAyah -> {
                        Text(
                            text = if (outcome == RoundOutcome.CORRECT) {
                                "${round.targetAyah.fullArabic} ${ayahEndOrnament(round.targetAyah.ayah)}"
                            } else {
                                "${round.promptPrefix}  ・・・"
                            },
                            style = amiriArabicStyle(
                                fontSize = if (compact) 24.sp else if (isWide) 33.sp else 29.sp,
                                lineHeight = if (compact) 42.sp else if (isWide) 56.sp else 52.sp,
                                color = ClayCocoa,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is Juz30Round.MissingAyah -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            round.sequenceAyahs.forEachIndexed { idx, ayahItem ->
                                val isMissing = idx == round.missingIndexInSequence
                                if (isMissing && outcome != RoundOutcome.CORRECT) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(ClaySunnyTint)
                                            .border(2.dp, ClaySunnyLip, RoundedCornerShape(16.dp))
                                            .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "؟  ${ayahEndOrnament(ayahItem.ayah)}",
                                            style = amiriArabicStyle(
                                                fontSize = if (compact) 20.sp else 24.sp,
                                                lineHeight = if (compact) 32.sp else 38.sp,
                                                color = ClayCocoa,
                                                textAlign = TextAlign.Center
                                            )
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isMissing) ClayMintGreen.copy(alpha = 0.45f)
                                                else ClayAmberTint.copy(alpha = 0.55f)
                                            )
                                            .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 8.dp)
                                    ) {
                                        Text(
                                            text = "${ayahItem.fullArabic} ${ayahEndOrnament(ayahItem.ayah)}",
                                            style = amiriArabicStyle(
                                                fontSize = if (compact) 20.sp else 24.sp,
                                                lineHeight = if (compact) 34.sp else 42.sp,
                                                color = ClayCocoa,
                                                textAlign = TextAlign.Right
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showAttachedActions) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ClayCardLip.copy(alpha = 0.55f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Juz30QariActionPill(
                        audioState = audioState,
                        showLabel = true,
                        onClick = onPlayQari,
                        modifier = Modifier.weight(1f)
                    )
                    Juz30HintActionPill(
                        showHint = showHint,
                        showLabel = true,
                        onClick = onToggleHint,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun Juz30HintCard(
    latin: String,
    translationId: String,
    compact: Boolean
) {
    ClayGlassCard(
        fillColor = ClaySunnyTint,
        lipColor = ClaySunnyTintLip,
        cornerRadius = 18.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (compact) 8.dp else 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz30_hint_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (latin.isNotBlank()) {
                Text(
                    text = latin,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic
                    ),
                    color = ClayCocoa
                )
            }
            if (translationId.isNotBlank()) {
                Text(
                    text = "“$translationId”",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayCocoa.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Juz30RoundInteractionTray(
    round: Juz30Round,
    filledSlots: Map<Int, Juz30WordChoice>,
    wrongChoiceIds: Set<String>,
    outcome: RoundOutcome,
    compact: Boolean,
    isWide: Boolean,
    onPickWord: (Juz30WordChoice) -> Unit,
    onPickChoice: (Juz30TextChoice) -> Unit
) {
    when (round) {
        is Juz30Round.FillBlanks -> {
            val usedIds = remember(filledSlots.toMap()) { filledSlots.values.map { it.id }.toSet() }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("juz30_word_tray"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    round.wordBank.forEachIndexed { idx, wordChoice ->
                        val isUsed = wordChoice.id in usedIds
                        val (fill, lip) = CANDY_BLOCK_PALETTES[idx % CANDY_BLOCK_PALETTES.size]
                        ClayGlassCard(
                            fillColor = if (isUsed) ClayCardLip.copy(alpha = 0.35f) else fill,
                            lipColor = if (isUsed) ClayCardLip.copy(alpha = 0.4f) else lip,
                            cornerRadius = 20.dp,
                            lipHeight = if (isUsed) 2.dp else 5.dp,
                            contentPadding = PaddingValues(
                                horizontal = if (compact) 14.dp else 18.dp,
                                vertical = if (compact) 8.dp else 10.dp
                            ),
                            onClick = if (isUsed || outcome == RoundOutcome.CORRECT) null else {
                                { onPickWord(wordChoice) }
                            },
                            modifier = Modifier
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("juz30_word_block_$idx")
                        ) {
                            Text(
                                text = wordChoice.arabic,
                                style = amiriArabicStyle(
                                    fontSize = if (compact) 21.sp else 26.sp,
                                    lineHeight = if (compact) 34.sp else 42.sp,
                                    color = if (isUsed) ClayCocoa.copy(alpha = 0.3f) else ClayCocoa,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }

        is Juz30Round.ContinueAyah -> {
            Juz30ChoiceGrid(
                choices = round.choices,
                wrongChoiceIds = wrongChoiceIds,
                outcome = outcome,
                twoColumns = isWide && !compact,
                compact = compact,
                onPickChoice = onPickChoice
            )
        }

        is Juz30Round.MissingAyah -> {
            Juz30ChoiceGrid(
                choices = round.choices,
                wrongChoiceIds = wrongChoiceIds,
                outcome = outcome,
                twoColumns = isWide && !compact,
                compact = compact,
                onPickChoice = onPickChoice
            )
        }
    }
}

@Composable
private fun Juz30ChoiceGrid(
    choices: List<Juz30TextChoice>,
    wrongChoiceIds: Set<String>,
    outcome: RoundOutcome,
    twoColumns: Boolean,
    compact: Boolean,
    onPickChoice: (Juz30TextChoice) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz30_choice_tray"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        if (twoColumns) {
            choices.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEachIndexed { colIdx, choice ->
                        val globalIdx = rowIdx * 2 + colIdx
                        Juz30ChoiceCard(
                            choice = choice,
                            index = globalIdx,
                            isWrong = choice.id in wrongChoiceIds,
                            isSolvedCorrect = outcome == RoundOutcome.CORRECT && choice.isCorrect,
                            enabled = outcome != RoundOutcome.CORRECT && choice.id !in wrongChoiceIds,
                            compact = compact,
                            onClick = { onPickChoice(choice) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            choices.forEachIndexed { idx, choice ->
                Juz30ChoiceCard(
                    choice = choice,
                    index = idx,
                    isWrong = choice.id in wrongChoiceIds,
                    isSolvedCorrect = outcome == RoundOutcome.CORRECT && choice.isCorrect,
                    enabled = outcome != RoundOutcome.CORRECT && choice.id !in wrongChoiceIds,
                    compact = compact,
                    onClick = { onPickChoice(choice) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun Juz30ChoiceCard(
    choice: Juz30TextChoice,
    index: Int,
    isWrong: Boolean,
    isSolvedCorrect: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (baseFill, baseLip) = CANDY_BLOCK_PALETTES[index % CANDY_BLOCK_PALETTES.size]
    val fill = when {
        isSolvedCorrect -> ClayMintGreen
        isWrong -> ClayCoralTint.copy(alpha = 0.7f)
        else -> baseFill
    }
    val lip = when {
        isSolvedCorrect -> ClayMintLip
        isWrong -> ClayCoralTintLip
        else -> baseLip
    }

    ClayGlassCard(
        fillColor = fill,
        lipColor = lip,
        cornerRadius = 20.dp,
        lipHeight = if (isWrong) 2.dp else 5.dp,
        contentPadding = PaddingValues(
            horizontal = if (compact) 12.dp else 16.dp,
            vertical = if (compact) 8.dp else 12.dp
        ),
        onClick = if (enabled) onClick else null,
        modifier = modifier
            .heightIn(min = HahoTokens.TouchTargetMin)
            .testTag("juz30_choice_$index")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = choice.arabic,
                style = amiriArabicStyle(
                    fontSize = if (compact) 20.sp else 24.sp,
                    lineHeight = if (compact) 34.sp else 42.sp,
                    color = if (isWrong) ClayCocoa.copy(alpha = 0.45f) else ClayCocoa,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun Juz30CelebrationSummary(
    surah: Juz30Surah,
    stage: Juz30Stage,
    earnedStars: Int,
    awardedBonusStar: Boolean,
    mistakes: Int,
    hasNextStage: Boolean,
    compact: Boolean,
    onNextStage: () -> Unit,
    onReplay: () -> Unit,
    onBackToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val praiseTitle = when (earnedStars) {
        3 -> "Masyaallah, Hebat!"
        2 -> "Bagus Sekali!"
        else -> "Terus Semangat!"
    }
    val praiseSubtitle = when {
        mistakes == 0 -> "Semua ayat di ${surah.transliteration} kamu susun tanpa salah!"
        else -> "Kamu berhasil menyelesaikan ${stage.label} di Surah ${surah.transliteration}."
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("juz30_celebration_summary"),
        contentAlignment = Alignment.Center
    ) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClaySunnyTintLip,
            cornerRadius = 30.dp,
            lipHeight = 7.dp,
            contentPadding = PaddingValues(if (compact) 16.dp else 26.dp),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_juz30_puzzle),
                    contentDescription = "Lencana Puzzle Juz 30",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 68.dp else 96.dp)
                )

                Juz30StarRow(
                    stars = earnedStars,
                    starSize = if (compact) 34.dp else 44.dp,
                    spacing = 6.dp
                )

                Text(
                    text = praiseTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = praiseSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                if (awardedBonusStar) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ClaySunnyYellow)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("juz30_bonus_star_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "+1 Bintang Bonus Haho!",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                if (hasNextStage) {
                    ClayGlassButton(
                        text = "Lanjut Tahap",
                        onClick = onNextStage,
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("juz30_next_stage_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayGlassButton(
                        text = "Main Lagi",
                        onClick = onReplay,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.Rounded.Refresh,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("juz30_replay_btn")
                    )
                    ClayGlassButton(
                        text = "Kembali ke Peta",
                        onClick = onBackToMap,
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        textColor = SurfaceWhite,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("juz30_back_to_map_btn")
                    )
                }
            }
        }
    }
}
