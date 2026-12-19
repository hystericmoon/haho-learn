package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StudyCard
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.SurfaceWhite

/**
 * Tactile "Belajar Dulu" mini-lesson intro shown before a drill session (or reopened anytime).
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
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("learn_first_view"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onExit,
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa
                )
                Column(modifier = Modifier.weight(1f)) {
                    ClayGlassPill(
                        text = "Belajar ${cardIndex + 1}/${cards.size}",
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = topicTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ClayGlassButton(
                    text = "Lewati",
                    onClick = onStartPractice,
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    textColor = ClayCocoa,
                    height = 48.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("learn_first_skip")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ClayGlassCard(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = 26.dp,
                    lipHeight = 6.dp,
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
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                modifier = Modifier.weight(1f)
                            )
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Dengarkan penjelasan kartu belajar",
                                onClick = { onSpeakCard(card.audioText) },
                                fillColor = ClaySunnyYellow,
                                iconTint = ClayCocoa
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
                            color = ClayCocoa
                        )

                        ClayGlassCard(
                            fillColor = ClaySunnyTint,
                            lipColor = ClaySunnyTintLip,
                            cornerRadius = 20.dp,
                            lipHeight = 4.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.clay_buddy_komo),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = card.example,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ClayCocoa,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cardIndex > 0) {
                    ClayGlassButton(
                        text = "Sebelumnya",
                        onClick = { cardIndex-- },
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        modifier = Modifier.weight(0.45f)
                    )
                }
                if (!isLast) {
                    ClayGlassButton(
                        text = "Kartu Berikutnya",
                        onClick = { cardIndex++ },
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_first_next")
                    )
                } else {
                    ClayGlassButton(
                        text = "Mulai Latihan Sekarang",
                        onClick = onStartPractice,
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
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
