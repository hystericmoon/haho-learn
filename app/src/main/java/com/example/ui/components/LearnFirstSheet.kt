package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.model.StudyCard
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens

/**
 * Single compact "Belajar Dulu" dialog floating over the practice screen so kids jump straight
 * into questions without stepping through two separate intro screens.
 */
@Composable
fun LearnFirstIntroDialog(
    topicTitle: String,
    cards: List<StudyCard>,
    onSpeakCard: (String) -> Unit,
    onStartPractice: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) {
        onStartPractice()
        return
    }

    Dialog(
        onDismissRequest = onStartPractice,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxDialogHeight = (maxHeight * 0.88f).coerceAtLeast(260.dp)
            val isWide = maxWidth >= 600.dp

            LearnFirstDialogCard(
                topicTitle = topicTitle,
                cards = cards,
                onSpeakCard = onSpeakCard,
                onStartPractice = onStartPractice,
                maxDialogHeight = maxDialogHeight,
                isWide = isWide
            )
        }
    }
}

@Composable
internal fun LearnFirstDialogCard(
    topicTitle: String,
    cards: List<StudyCard>,
    onSpeakCard: (String) -> Unit,
    onStartPractice: () -> Unit,
    maxDialogHeight: androidx.compose.ui.unit.Dp,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { cards.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage >= cards.lastIndex

    ClayGlassCard(
        fillColor = ClayCreamCanvas,
        lipColor = ClayCardLip,
        cornerRadius = 28.dp,
        lipHeight = 6.dp,
        contentPadding = PaddingValues(if (isWide) 20.dp else 16.dp),
        modifier = modifier
            .widthIn(max = 580.dp)
            .fillMaxWidth()
            .heightIn(max = maxDialogHeight)
            .testTag("learn_first_view")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact header with title + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayGlassPill(
                            text = "Belajar Dulu",
                            fillColor = ClaySkyTint,
                            lipColor = ClaySkyTintLip,
                            textColor = ClayCocoa
                        )
                        if (cards.size > 1) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${cards.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ClayCocoa.copy(alpha = 0.65f)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = topicTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                }
                HahoIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Tutup dan mulai latihan",
                    onClick = onStartPractice,
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier
                        .size(HahoTokens.TouchTargetMin)
                        .testTag("learn_first_skip")
                )
            }

            // Swipeable concept cards, one per slide. The button below is measured first, so on a
            // short screen the card scrolls instead of being squeezed.
            HorizontalPager(
                state = pagerState,
                pageSpacing = 12.dp,
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
            ) { page ->
                val card = cards[page]
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    LearnFirstCompactCard(
                        card = card,
                        onSpeakCard = { onSpeakCard(card.audioText) }
                    )
                }
            }

            // Slide dots when there are multiple cards
            if (cards.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(cards.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(if (active) RoundedCornerShape(999.dp) else CircleShape)
                                .background(
                                    if (active) ClayCocoa else ClayCocoa.copy(alpha = 0.22f)
                                )
                                .clickable {
                                    com.example.audio.ClaySoundEffects.cardFlip()
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }
            }

            // Single clear action: Next slide -> Start Practice
            ClayGlassButton(
                text = if (isLastPage) "Mulai Latihan" else "Lanjut",
                onClick = {
                    if (isLastPage) {
                        onStartPractice()
                    } else {
                        com.example.audio.ClaySoundEffects.cardFlip()
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                fillColor = if (isLastPage) ClayMintGreen else ClaySunnyYellow,
                lipColor = if (isLastPage) ClayMintLip else ClaySunnyTintLip,
                textColor = ClayCocoa,
                leadingIcon = if (isLastPage) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.ArrowForward,
                height = 54.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learn_first_start")
            )
        }
    }
}

@Composable
private fun LearnFirstCompactCard(
    card: StudyCard,
    onSpeakCard: () -> Unit
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 20.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    modifier = Modifier.weight(1f)
                )
                if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Dengarkan penjelasan kartu belajar",
                        onClick = onSpeakCard,
                        fillColor = ClaySunnyYellow,
                        iconTint = ClayCocoa,
                        modifier = Modifier.size(HahoTokens.TouchTargetMin)
                    )
                }
            }

            if (card.visual != null) {
                MathVisualCard(
                    visual = card.visual,
                    revealAnswer = true,
                    scale = 0.92f
                )
            }

            Text(
                text = card.body,
                style = MaterialTheme.typography.bodyMedium,
                color = ClayCocoa
            )

            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 16.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.clay_buddy_komo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = card.example,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ClayCocoa,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Compatibility entry point delegating to the single [LearnFirstIntroDialog]. */
@Composable
fun LearnFirstIntroView(
    topicTitle: String,
    cards: List<StudyCard>,
    onSpeakCard: (String) -> Unit,
    onStartPractice: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    LearnFirstIntroDialog(
        topicTitle = topicTitle,
        cards = cards,
        onSpeakCard = onSpeakCard,
        onStartPractice = onStartPractice,
        modifier = modifier
    )
}

/**
 * Clean Clay + Glass popup dialog for "Petunjuk Komo" so tapping the lightbulb never shifts
 * the question or answer buttons around.
 */
@Composable
fun KomoHintDialog(
    title: String,
    hint: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ClayGlassCard(
                fillColor = ClayCreamCanvas,
                lipColor = ClayCardLip,
                cornerRadius = 28.dp,
                lipHeight = 6.dp,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .testTag("hint_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.clay_buddy_komo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            modifier = Modifier.weight(1f)
                        )
                        HahoIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Tutup petunjuk",
                            onClick = onDismiss,
                            fillColor = ClayGlassWhite,
                            iconTint = ClayCocoa,
                            modifier = Modifier.size(HahoTokens.TouchTargetMin)
                        )
                    }

                    ClayGlassCard(
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        cornerRadius = 20.dp,
                        lipHeight = 3.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ScriptText(
                            text = hint,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = ClayCocoa
                        )
                    }

                    ClayGlassButton(
                        text = "Mengerti!",
                        onClick = onDismiss,
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
                        height = 52.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
