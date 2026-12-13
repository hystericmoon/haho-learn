package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoPlayDiscussionCatalog
import com.example.data.CoPlayTheme
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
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
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SurfaceWhite

/**
 * Calm Parent-Child Co-Play Discussion Studio ("Belajar Bareng Orang Tua").
 * Designed for bedtime or weekend family conversations around Tadabbur Alam, Adab, and Pancasila.
 */
@Composable
fun CoPlayScreen(
    childName: String,
    onSpeakText: (String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    var selectedTheme by remember { mutableStateOf<CoPlayTheme?>(null) }
    val cards = remember(selectedTheme) { CoPlayDiscussionCatalog.cardsFor(selectedTheme) }
    var idx by remember(selectedTheme) { mutableIntStateOf(0) }
    val card = cards[idx.coerceIn(0, cards.lastIndex)]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("coplay_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    fillColor = InkBlack,
                    iconTint = SurfaceWhite,
                    modifier = Modifier.testTag("coplay_back")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kartu Obrolan Belajar Bareng",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy
                    )
                    Text(
                        text = "Waktu hangat bersama $childName · Kartu ${idx + 1}/${cards.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurpleMuted
                    )
                }
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Bacakan pertanyaan diskusi",
                    onClick = { onSpeakText("${card.title}. ${card.questionForChild}") },
                    fillColor = MarigoldAmber,
                    iconTint = InkNavy
                )
            }

            // Theme pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HahoButton(
                    text = "Semua Topik",
                    onClick = { selectedTheme = null },
                    fillColor = if (selectedTheme == null) PeriwinkleBlue else PaperWarm,
                    textColor = if (selectedTheme == null) SurfaceWhite else InkNavy,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                )
                CoPlayTheme.entries.forEach { t ->
                    val active = selectedTheme == t
                    val fill = when (t) {
                        CoPlayTheme.TADABBUR -> PastelMint
                        CoPlayTheme.ADAB -> PastelLilac
                        CoPlayTheme.PANCASILA -> PastelPeach
                    }
                    HahoButton(
                        text = t.label,
                        onClick = { selectedTheme = t },
                        fillColor = if (active) PeriwinkleBlue else fill,
                        textColor = if (active) SurfaceWhite else InkNavy,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Card content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HahoTile(
                    fillColor = CanvasCream,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowMedium,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HahoStickerBadge(text = card.theme.label, fillColor = PastelSky)
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkNavy
                        )
                        HahoTile(
                            fillColor = PastelButter,
                            borderColor = InkNavy,
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tanyakan kepada $childName:",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkPurpleMuted
                                )
                                Text(
                                    text = card.questionForChild,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkNavy
                                )
                            }
                        }

                        HahoTile(
                            fillColor = PastelMint,
                            borderColor = InkNavy,
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.People, contentDescription = null, tint = InkNavy)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Panduan Orang Tua",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = InkNavy
                                    )
                                    Text(
                                        text = card.parentGuide,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPurple
                                    )
                                }
                            }
                        }

                        HahoTile(
                            fillColor = PaperWarm,
                            borderColor = InkNavy,
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KomoMascot(pose = KomoPose.WAVING, size = 40.dp, animate = false)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Aksi Kecil Bersama",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = InkNavy
                                    )
                                    Text(
                                        text = card.miniAction,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPurple
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom prev/next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HahoButton(
                    text = "Sebelumnya",
                    onClick = { idx = if (idx > 0) idx - 1 else cards.lastIndex },
                    fillColor = PaperWarm,
                    textColor = InkNavy,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    modifier = Modifier
                        .weight(0.45f)
                        .heightIn(min = 56.dp)
                )
                HahoButton(
                    text = "Kartu Berikutnya",
                    onClick = { idx = (idx + 1) % cards.size },
                    fillColor = KomoGreen,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("coplay_next_btn")
                )
            }
        }
    }
}
