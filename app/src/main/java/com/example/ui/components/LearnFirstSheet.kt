package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyCard
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SurfaceWhite

/**
 * Tactile "Belajar Dulu" mini-lesson intro shown before a drill session (or reopened anytime).
 * Lets kids understand the idea with a crisp diagram and voice before jumping into questions,
 * with a clear skip/start button so fast learners are never slowed down.
 */
@Composable
fun LearnFirstIntroView(
    topicTitle: String,
    cards: List<StudyCard>,
    onSpeakCard: (String) -> Unit,
    onStartPractice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) {
        onStartPractice()
        return
    }
    var cardIndex by remember(cards) { mutableIntStateOf(0) }
    val card = cards[cardIndex.coerceIn(0, cards.lastIndex)]
    val isLast = cardIndex >= cards.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("learn_first_view"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onExit,
                    fillColor = InkBlack,
                    iconTint = SurfaceWhite
                )
                Column(modifier = Modifier.weight(1f)) {
                    HahoStickerBadge(
                        text = "Belajar Dulu • Kartu ${cardIndex + 1}/${cards.size}",
                        fillColor = PastelSky
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = topicTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy,
                        maxLines = 1
                    )
                }
                HahoButton(
                    text = "Langsung Latihan",
                    onClick = onStartPractice,
                    fillColor = PaperWarm,
                    textColor = InkNavy,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("learn_first_skip")
                )
            }

            // Concept card body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HahoTile(
                    fillColor = CanvasCream,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowMedium,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkNavy,
                                modifier = Modifier.weight(1f)
                            )
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Dengarkan penjelasan kartu belajar",
                                onClick = { onSpeakCard(card.audioText) },
                                fillColor = MarigoldAmber,
                                iconTint = InkNavy
                            )
                        }

                        if (card.visual != null) {
                            MathVisualCard(
                                visual = card.visual,
                                revealAnswer = true,
                                scale = 1.25f
                            )
                        }

                        Text(
                            text = card.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkPurple
                        )

                        HahoTile(
                            fillColor = PastelButter,
                            borderColor = InkPurple,
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KomoMascot(pose = KomoPose.WAVING, size = 44.dp, animate = false)
                                Text(
                                    text = card.example,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkNavy,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cardIndex > 0) {
                    HahoButton(
                        text = "Sebelumnya",
                        onClick = { cardIndex-- },
                        fillColor = PastelMint,
                        textColor = InkNavy,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        modifier = Modifier.weight(0.42f)
                    )
                }
                if (!isLast) {
                    HahoButton(
                        text = "Kartu Berikutnya",
                        onClick = { cardIndex++ },
                        fillColor = PeriwinkleBlue,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_first_next")
                    )
                } else {
                    HahoButton(
                        text = "Mulai Latihan Sekarang",
                        onClick = onStartPractice,
                        fillColor = KomoGreen,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.Rounded.PlayArrow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_first_start")
                    )
                }
            }
        }
    }
}
