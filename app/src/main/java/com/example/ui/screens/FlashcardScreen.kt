package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FlashcardDeck
import com.example.data.FlashcardItem
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.ScriptText
import com.example.ui.theme.CanvasCream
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
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SurfaceWhite

/**
 * Tactile Paper-Craft Flip Flashcard Studio ("Kartu Hafalan").
 * Tap the card to flip between question & answer, hear native voice, and sort into
 * "Sudah Hafal" vs "Ulangi Lagi" until every card in the deck is mastered.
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
            .background(CanvasCream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("flashcard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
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
                    fillColor = InkBlack,
                    iconTint = SurfaceWhite,
                    modifier = Modifier.testTag("flashcard_back")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Kartu Hafalan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy
                    )
                    HahoProgressBar(
                        progress = masteredCount.toFloat() / totalCards,
                        fillColor = KomoGreen,
                        height = 12.dp,
                        label = "$masteredCount/$totalCards hafal"
                    )
                }
                if (currentCard != null) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Dengarkan isi kartu",
                        onClick = { onSpeakCard(currentCard) },
                        fillColor = MarigoldAmber,
                        iconTint = InkNavy,
                        modifier = Modifier.testTag("flashcard_speak")
                    )
                }
            }

            // Deck selector pills (clearly labeled category switcher)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pilih Paket Kartu",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPurpleMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    decks.forEachIndexed { idx, d ->
                        val selected = idx == selectedDeckIdx
                        HahoButton(
                            text = d.title,
                            onClick = { selectedDeckIdx = idx },
                            fillColor = if (selected) InkNavy else SurfaceWhite,
                            textColor = if (selected) SurfaceWhite else InkNavy,
                            shadowSize = if (selected) 0.dp else HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("flashcard_deck_${d.id}")
                        )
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
                    HahoTile(
                        fillColor = PastelMint,
                        borderColor = InkNavy,
                        cornerRadius = HahoTokens.RadiusLarge,
                        shadowSize = HahoTokens.ShadowMedium,
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KomoMascot(pose = KomoPose.CHEERING, size = 84.dp, animate = false)
                            Text(
                                text = "Masyaallah, Semua Kartu Hafal!",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkNavy,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Kamu baru saja menuntaskan $totalCards kartu pada paket ${deck.title}.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = InkPurple,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HahoButton(
                                    text = "Ulangi Paket",
                                    onClick = {
                                        queue.clear()
                                        queue.addAll(deck.cards)
                                        masteredCount = 0
                                        isFlipped = false
                                        notifiedMastered = false
                                    },
                                    fillColor = PastelButter,
                                    textColor = InkNavy,
                                    leadingIcon = Icons.Rounded.Refresh,
                                    modifier = Modifier.weight(1f)
                                )
                                HahoButton(
                                    text = "Kembali ke Beranda",
                                    onClick = onExit,
                                    fillColor = PeriwinkleBlue,
                                    textColor = SurfaceWhite,
                                    leadingIcon = Icons.Rounded.Home,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                // Main tactile flip card (generous centered canvas, no awkward empty void)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HahoTile(
                        fillColor = if (isFlipped) PastelMint else SurfaceWhite,
                        borderColor = InkNavy,
                        cornerRadius = HahoTokens.RadiusLarge,
                        shadowSize = HahoTokens.ShadowMedium,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { isFlipped = !isFlipped }
                            .testTag("flashcard_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                        ) {
                            HahoStickerBadge(
                                text = if (isFlipped) "Jawaban & Arti" else deck.subtitle,
                                fillColor = if (isFlipped) PastelButter else PastelSky
                            )

                            if (!isFlipped) {
                                ScriptText(
                                    text = currentCard.front,
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkNavy
                                )
                                if (currentCard.frontSub.isNotBlank()) {
                                    Text(
                                        text = currentCard.frontSub,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPurpleMuted,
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
                                        tint = InkPurpleMuted
                                    )
                                    Text(
                                        text = "Ketuk kartu untuk membalik dan melihat jawaban",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPurpleMuted
                                    )
                                }
                            } else {
                                Text(
                                    text = currentCard.back,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkNavy,
                                    textAlign = TextAlign.Center
                                )
                                if (currentCard.backNote.isNotBlank()) {
                                    HahoTile(
                                        fillColor = PaperWarm,
                                        borderColor = InkPurple,
                                        cornerRadius = HahoTokens.RadiusMedium,
                                        shadowSize = HahoTokens.ShadowSmall,
                                        contentPadding = PaddingValues(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = currentCard.backNote,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPurple,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom action buttons (large 64dp kid-friendly targets)
                if (!isFlipped) {
                    HahoButton(
                        text = "Balik Kartu",
                        onClick = { isFlipped = true },
                        fillColor = InkNavy,
                        textColor = SurfaceWhite,
                        leadingIcon = Icons.Rounded.TouchApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("flashcard_flip_btn")
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HahoButton(
                            text = "Ulangi Lagi",
                            onClick = {
                                val card = queue.removeAt(0)
                                queue.add(card)
                                isFlipped = false
                            },
                            fillColor = PastelPeach,
                            textColor = InkNavy,
                            leadingIcon = Icons.Rounded.Replay,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .testTag("flashcard_retry_btn")
                        )
                        HahoButton(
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
                            fillColor = KomoGreen,
                            textColor = SurfaceWhite,
                            leadingIcon = Icons.Rounded.Check,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .testTag("flashcard_mastered_btn")
                        )
                    }
                }
            }
        }
    }
}
