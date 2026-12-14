package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoPlayDiscussionCatalog
import com.example.data.CoPlayTheme
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelMint
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite

/**
 * Interactive Family Conversation Deck ("Belajar Bareng").
 * Kids see a bright visual question card + checkable mini family mission, while
 * adult guidance stays tucked neatly in an expandable "Panduan Orang Tua" drawer.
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
    var showParentGuide by remember(card.id) { mutableStateOf(false) }
    val completedActions = remember { mutableStateMapOf<String, Boolean>() }
    val actionDone = completedActions[card.id] == true

    val themeStickerRes = when (card.theme) {
        CoPlayTheme.TADABBUR -> R.drawable.st_zaitun
        CoPlayTheme.ADAB -> R.drawable.st_lentera
        CoPlayTheme.PANCASILA -> R.drawable.st_gadang
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasCream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("coplay_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Crisp single-line header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke Studio",
                    onClick = onExit,
                    fillColor = InkBlack,
                    iconTint = SurfaceWhite,
                    modifier = Modifier.testTag("coplay_back")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Belajar Bareng",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Bersama $childName · Kartu ${idx + 1}/${cards.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

            // Harmonized theme filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HahoButton(
                    text = "Semua Topik",
                    onClick = { selectedTheme = null },
                    fillColor = if (selectedTheme == null) InkNavy else SurfaceWhite,
                    textColor = if (selectedTheme == null) SurfaceWhite else InkNavy,
                    shadowSize = if (selectedTheme == null) 0.dp else HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
                CoPlayTheme.entries.forEach { t ->
                    val active = selectedTheme == t
                    HahoButton(
                        text = t.label,
                        onClick = { selectedTheme = t },
                        fillColor = if (active) InkNavy else SurfaceWhite,
                        textColor = if (active) SurfaceWhite else InkNavy,
                        shadowSize = if (active) 0.dp else HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Main family conversation card (kid-first visual spotlight + checkable mini mission)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Big Sunny Yellow Question Spotlight with die-cut sticker art
                HahoTile(
                    fillColor = SunnyYellow,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowMedium,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HahoStickerBadge(
                                    text = card.theme.label,
                                    fillColor = SurfaceWhite,
                                    textColor = InkNavy
                                )
                                Text(
                                    text = card.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkNavy
                                )
                            }
                            Image(
                                painter = painterResource(id = themeStickerRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(68.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                                .background(SurfaceWhite)
                                .border(1.5.dp, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tanyakan kepada $childName:",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkMuted
                                )
                                Text(
                                    text = card.questionForChild,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkNavy
                                )
                            }
                        }
                    }
                }

                // Interactive checkable Mini Family Mission
                HahoTile(
                    fillColor = if (actionDone) PastelMint else SurfaceWhite,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { completedActions[card.id] = !actionDone },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("coplay_mini_action_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (actionDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (actionDone) "Misi selesai" else "Tandai misi selesai",
                            tint = if (actionDone) KomoGreen else InkNavy,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (actionDone) "Misi Bersama Selesai!" else "Misi Kecil Bersama (Ketuk jika selesai)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkNavy
                            )
                            Text(
                                text = card.miniAction,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkNavy.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Collapsible Parent Guide (keeps screen calm & kid-focused until parent taps!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
                        .background(PaperWarm)
                        .border(1.5.dp, BorderWarm, RoundedCornerShape(HahoTokens.RadiusLarge))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clickable(role = Role.Button) { showParentGuide = !showParentGuide }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = InkNavy,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Panduan Orang Tua",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showParentGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showParentGuide) "Tutup panduan" else "Buka panduan",
                            tint = InkNavy
                        )
                    }
                    AnimatedVisibility(visible = showParentGuide) {
                        Text(
                            text = card.parentGuide,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkNavy.copy(alpha = 0.85f),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        )
                    }
                }
            }

            // Bottom prev/next: crisp circular back button + big clear next CTA (never mangled!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kartu sebelumnya",
                    onClick = { idx = if (idx > 0) idx - 1 else cards.lastIndex },
                    fillColor = SurfaceWhite,
                    iconTint = InkNavy,
                    size = 56.dp
                )
                HahoButton(
                    text = "Kartu Berikutnya",
                    onClick = { idx = (idx + 1) % cards.size },
                    fillColor = InkBlack,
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
