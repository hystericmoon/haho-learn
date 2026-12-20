package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlashcardDeck
import com.example.data.FlashcardItem
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoIconButton
import com.example.ui.components.ScriptText
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite

/**
 * Tactile 3D Clay + Glass Flip Flashcard Studio ("Kartu Hafalan").
 */
@Composable
fun FlashcardScreen(
    decks: List<FlashcardDeck>,
    onExit: () -> Unit,
    onSpeakCard: (FlashcardItem) -> Unit,
    onDeckMastered: (FlashcardDeck) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)
    if (decks.isEmpty()) {
        onExit()
        return
    }

    var selectedDeckIdx by remember(decks) { mutableIntStateOf(0) }
    val deck = decks[selectedDeckIdx.coerceIn(0, decks.lastIndex)]

    val queue = remember(deck.id) { mutableStateListOf<FlashcardItem>().apply { addAll(deck.cards) } }
    var masteredCount by remember(deck.id) { mutableIntStateOf(0) }
    var isFlipped by remember(deck.id) { mutableStateOf(false) }
    var notifiedMastered by remember(deck.id) { mutableStateOf(false) }

    val totalCards = deck.cards.size.coerceAtLeast(1)
    val currentCard = queue.firstOrNull()
    val isDone = currentCard == null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("flashcard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke Beranda",
                    onClick = onExit,
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("flashcard_back")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kartu Hafalan",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$masteredCount/$totalCards hafal",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkMuted
                        )
                    }
                    ClayGlassProgressBar(
                        progress = masteredCount.toFloat() / totalCards,
                        fillColor = ClayMintGreen,
                        height = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (currentCard != null && com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Dengarkan isi kartu",
                        onClick = { onSpeakCard(currentCard) },
                        fillColor = ClaySunnyYellow,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("flashcard_speak")
                    )
                }
            }

            // Deck selector pills (padded inside scroll container so bottom clay lips never clip!)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Pilih Paket Kartu",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    decks.forEachIndexed { idx, d ->
                        val selected = idx == selectedDeckIdx
                        ClayGlassCard(
                            fillColor = if (selected) ClayCocoa else ClayGlassWhite,
                            lipColor = if (selected) ClayCocoaLip else ClayCardLip,
                            cornerRadius = 999.dp,
                            lipHeight = 4.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            onClick = { selectedDeckIdx = idx },
                            modifier = Modifier
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("flashcard_deck_${d.id}")
                        ) {
                            Text(
                                text = d.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (selected) SurfaceWhite else ClayCocoa,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isDone) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ClayGlassCard(
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        cornerRadius = 30.dp,
                        lipHeight = 7.dp,
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.clay_buddy_sedotan),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(92.dp)
                            )
                            Text(
                                text = "Masyaallah, Semua Kartu Hafal!",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Kamu baru saja menuntaskan $totalCards kartu pada paket ${deck.title}.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ClayCocoa.copy(alpha = 0.82f),
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ClayGlassButton(
                                    text = "Ulangi Paket",
                                    onClick = {
                                        queue.clear()
                                        queue.addAll(deck.cards)
                                        masteredCount = 0
                                        isFlipped = false
                                        notifiedMastered = false
                                    },
                                    fillColor = ClaySunnyTint,
                                    lipColor = ClaySunnyTintLip,
                                    textColor = ClayCocoa,
                                    leadingIcon = Icons.Rounded.Refresh,
                                    modifier = Modifier.weight(1f)
                                )
                                ClayGlassButton(
                                    text = "Kembali ke Beranda",
                                    onClick = onExit,
                                    fillColor = ClayCocoa,
                                    lipColor = ClayCocoaLip,
                                    textColor = SurfaceWhite,
                                    leadingIcon = Icons.Rounded.Home,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ClayGlassCard(
                        fillColor = if (isFlipped) ClayMintTint else ClayGlassWhite,
                        lipColor = if (isFlipped) ClayMintTintLip else ClayCardLip,
                        cornerRadius = 30.dp,
                        lipHeight = 7.dp,
                        topBandColor = if (isFlipped) ClayMintGreen else ClaySkyBlue,
                        topBandHeight = 16.dp,
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 34.dp, bottom = 28.dp),
                        onClick = { isFlipped = !isFlipped },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flashcard_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                        ) {
                            ClayGlassPill(
                                text = if (isFlipped) "Jawaban & Arti" else deck.subtitle,
                                fillColor = if (isFlipped) ClaySunnyTint else ClaySkyTint,
                                lipColor = if (isFlipped) ClaySunnyTintLip else ClaySkyTintLip,
                                textColor = ClayCocoa
                            )

                            if (!isFlipped) {
                                ScriptText(
                                    text = currentCard.front,
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                                if (currentCard.frontSub.isNotBlank()) {
                                    Text(
                                        text = currentCard.frontSub,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = InkMuted
                                    )
                                    Text(
                                        text = "Ketuk kartu untuk melihat jawaban",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = InkMuted
                                    )
                                }
                            } else {
                                Text(
                                    text = currentCard.back,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa,
                                    textAlign = TextAlign.Center
                                )
                                if (currentCard.backNote.isNotBlank()) {
                                    ClayGlassCard(
                                        fillColor = ClayGlassWhite,
                                        lipColor = ClayMintTintLip,
                                        cornerRadius = 18.dp,
                                        lipHeight = 3.dp,
                                        contentPadding = PaddingValues(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = currentCard.backNote,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ClayCocoa,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isFlipped) {
                    ClayGlassButton(
                        text = "Balik Kartu",
                        onClick = { isFlipped = true },
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.Rounded.TouchApp,
                        height = 58.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flashcard_flip_btn")
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ClayGlassButton(
                            text = "Ulangi Lagi",
                            onClick = {
                                val card = queue.removeAt(0)
                                queue.add(card)
                                isFlipped = false
                            },
                            fillColor = ClayCoralTint,
                            lipColor = ClayCoralTintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Replay,
                            height = 58.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flashcard_retry_btn")
                        )
                        ClayGlassButton(
                            text = "Sudah Hafal!",
                            onClick = {
                                queue.removeAt(0)
                                masteredCount++
                                isFlipped = false
                                if (queue.isEmpty() && !notifiedMastered) {
                                    notifiedMastered = true
                                    onDeckMastered(deck)
                                }
                            },
                            fillColor = ClayMintGreen,
                            lipColor = ClayMintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Check,
                            height = 58.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flashcard_mastered_btn")
                        )
                    }
                }
            }
        }
    }
}
