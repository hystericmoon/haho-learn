package com.example.ui.screens

import com.example.ui.components.FitText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoPlayDiscussionCatalog
import com.example.data.CoPlayTheme
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.isPhoneLandscape
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite

/**
 * Interactive Family Conversation Deck ("Belajar Bareng") in warm 3D Clay + Glass style.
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("coplay_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)

        val discussionCard: @Composable () -> Unit = {
            ClayGlassCard(
                fillColor = ClaySunnyYellow,
                lipColor = ClaySunnyLip,
                cornerRadius = if (phoneLandscape) 24.dp else 28.dp,
                lipHeight = if (phoneLandscape) 5.dp else 6.dp,
                contentPadding = PaddingValues(if (phoneLandscape) 14.dp else 18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ClayGlassPill(
                                text = card.theme.label,
                                fillColor = ClayGlassWhite,
                                lipColor = ClaySunnyTintLip,
                                textColor = ClayCocoa
                            )
                            Text(
                                text = card.title,
                                style = (if (phoneLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                                    .copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                        }
                        Image(
                            painter = rememberPicture(id = themeStickerRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (phoneLandscape) 52.dp else 68.dp)
                        )
                    }

                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClaySunnyTintLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp,
                        contentPadding = PaddingValues(if (phoneLandscape) 12.dp else 16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Tanyakan kepada $childName:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkMuted
                            )
                            Text(
                                text = card.questionForChild,
                                style = (if (phoneLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                    .copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                        }
                    }
                }
            }
        }

        val miniActionAndGuide: @Composable () -> Unit = {
            ClayGlassCard(
                fillColor = if (actionDone) ClayMintTint else ClayGlassWhite,
                lipColor = if (actionDone) ClayMintTintLip else ClayCardLip,
                cornerRadius = 22.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(if (phoneLandscape) 12.dp else 16.dp),
                onClick = { completedActions[card.id] = !actionDone },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coplay_mini_action_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (actionDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (actionDone) "Misi selesai" else "Tandai misi selesai",
                        tint = if (actionDone) ClayMintLip else ClayCocoa,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (actionDone) "Misi Bersama Selesai!" else "Misi Kecil Bersama (Ketuk jika selesai)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = card.miniAction,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClayCocoa.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = 20.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clickable(role = Role.Button) { showParentGuide = !showParentGuide }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Panduan Orang Tua",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showParentGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showParentGuide) "Tutup panduan" else "Buka panduan",
                            tint = ClayCocoa
                        )
                    }
                    AnimatedVisibility(visible = showParentGuide) {
                        Text(
                            text = card.parentGuide,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClayCocoa.copy(alpha = 0.85f),
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }

        val navRow: @Composable () -> Unit = {
            val navBtnSize = if (phoneLandscape) 48.dp else 56.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kartu sebelumnya",
                    onClick = { idx = if (idx > 0) idx - 1 else cards.lastIndex },
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    size = navBtnSize
                )
                ClayGlassButton(
                    text = "Kartu Berikutnya",
                    onClick = { idx = (idx + 1) % cards.size },
                    fillColor = ClayCocoa,
                    lipColor = ClayCocoaLip,
                    textColor = SurfaceWhite,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    height = navBtnSize,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coplay_next_btn")
                )
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = if (phoneLandscape) 960.dp else 840.dp)
                .fillMaxSize()
                .padding(horizontal = if (phoneLandscape) 14.dp else 16.dp, vertical = if (phoneLandscape) 6.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke Studio",
                    onClick = onExit,
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("coplay_back")
                )
                Column(modifier = Modifier.weight(1f)) {
                    FitText(
                        text = "Belajar Bareng",
                        style = (if (phoneLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                            .copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Bersama $childName · Kartu ${idx + 1}/${cards.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                }
                if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Bacakan pertanyaan diskusi",
                        onClick = { onSpeakText("${card.title}. ${card.questionForChild}") },
                        fillColor = ClaySunnyYellow,
                        iconTint = ClayCocoa
                    )
                }
            }

            // Theme filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp, vertical = if (phoneLandscape) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 10.dp)
            ) {
                ClayGlassCard(
                    fillColor = if (selectedTheme == null) ClayCocoa else ClayGlassWhite,
                    lipColor = if (selectedTheme == null) ClayCocoaLip else ClayCardLip,
                    cornerRadius = 999.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(
                        horizontal = if (phoneLandscape) 12.dp else 16.dp,
                        vertical = if (phoneLandscape) 8.dp else 10.dp
                    ),
                    onClick = { selectedTheme = null },
                    modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin)
                ) {
                    FitText(
                        text = "Semua Topik",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (selectedTheme == null) SurfaceWhite else ClayCocoa,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
                CoPlayTheme.entries.forEach { t ->
                    val active = selectedTheme == t
                    ClayGlassCard(
                        fillColor = if (active) ClayCocoa else ClayGlassWhite,
                        lipColor = if (active) ClayCocoaLip else ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(
                            horizontal = if (phoneLandscape) 12.dp else 16.dp,
                            vertical = if (phoneLandscape) 8.dp else 10.dp
                        ),
                        onClick = { selectedTheme = t },
                        modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin)
                    ) {
                        FitText(
                            text = t.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (active) SurfaceWhite else ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }

            if (phoneLandscape) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        discussionCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            miniActionAndGuide()
                        }
                        navRow()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    discussionCard()
                    miniActionAndGuide()
                }
                navRow()
            }
        }
    }
}
