package com.example.games.common

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R

private val ChromeCream = Color(0xFFFFFCF7)
private val ChromeSurface = Color(0xFFFFF8F0)
private val ChromeLip = Color(0xFFD5BE9E)
private val ChromeShadow = Color(0x2E2D2A4A)
private val ChromeInk = Color(0xFF2D2A4A)
private val ChromeMuted = Color(0xFF56516F)
private val ChromeYellow = Color(0xFFFFD54F)
private val ChromeYellowLip = Color(0xFFE0AD24)
private val ChromeMint = Color(0xFFE3EFE4)
private val ChromeMintLip = Color(0xFFA7C7AC)
private val ChromeTeal = Color(0xFF2B7A78)
private val ChromeFocus = Color(0xFF2F78B5)

private val ChromeHeadingFont = FontFamily(
    Font(R.font.sour_gummy_semibold, FontWeight.SemiBold),
    Font(R.font.sour_gummy_bold, FontWeight.Bold),
    Font(R.font.sour_gummy_extrabold, FontWeight.ExtraBold)
)

private val ChromeBodyFont = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold)
)

private fun Modifier.chromeClaySurface(
    fillColor: Color,
    lipColor: Color,
    cornerRadius: Dp = 24.dp,
    lipHeight: Dp = 4.dp
): Modifier = drawBehind {
    val radius = cornerRadius.toPx()
    val lip = lipHeight.toPx()
    if (lip > 0f) {
        drawRoundRect(
            color = ChromeShadow,
            topLeft = Offset(0f, lip + 2.dp.toPx()),
            size = Size(size.width, (size.height - lip).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(radius, radius)
        )
        drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, lip),
            size = Size(size.width, (size.height - lip).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(radius, radius)
        )
    }
    drawRoundRect(
        color = fillColor,
        topLeft = Offset.Zero,
        size = Size(size.width, (size.height - lip).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(radius, radius)
    )
}

/** 48x48dp tactile cream clay icon button for mini-game Help & Settings. */
@Composable
fun MiniGameIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var focused by remember { mutableStateOf(false) }
    val lipDp = if (pressed) 1.dp else 4.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .drawWithContent {
                drawContent()
                if (focused) {
                    drawRoundRect(
                        color = ChromeFocus,
                        cornerRadius = CornerRadius(24.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            .chromeClaySurface(
                fillColor = ChromeSurface,
                lipColor = ChromeLip,
                cornerRadius = 24.dp,
                lipHeight = lipDp
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(bottom = lipDp)
            .semantics { this.contentDescription = contentDescription }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ChromeInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** Compact pair of Help (`?`) and Settings (`⚙`) buttons shared by all 6 mini games. */
@Composable
fun MiniGameHelpAndSettingsRow(
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniGameIconButton(
            icon = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = "Cara Main",
            onClick = onOpenHelp,
            testTag = "mini_game_help_btn"
        )
        MiniGameIconButton(
            icon = Icons.Rounded.Settings,
            contentDescription = "Pengaturan",
            onClick = onOpenSettings,
            testTag = "mini_game_settings_btn"
        )
    }
}

@Composable
private fun ChromeDialogButton(
    text: String,
    onClick: () -> Unit,
    fillColor: Color,
    lipColor: Color,
    textColor: Color = ChromeInk,
    minHeight: Dp = 50.dp,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipDp by animateDpAsState(
        targetValue = if (pressed) 1.dp else 4.dp,
        animationSpec = spring(stiffness = 700f),
        label = "chrome_btn_lip"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = minHeight)
            .chromeClaySurface(
                fillColor = fillColor,
                lipColor = lipColor,
                cornerRadius = 22.dp,
                lipHeight = lipDp
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(
                top = if (pressed) 3.dp else 0.dp,
                bottom = lipDp
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = ChromeHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Child-friendly "Cara Main" dialog usable across all 6 Indonesian mini games. */
@Composable
fun MiniGameHelpDialog(
    title: String,
    steps: List<String>,
    tip: String? = null,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .chromeClaySurface(
                    fillColor = ChromeCream,
                    lipColor = ChromeLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState())
                .testTag("mini_game_help_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cara Main $title",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ChromeHeadingFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ChromeInk,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ChromeSurface)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Tutup" }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = ChromeInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ChromeYellow)
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = ChromeHeadingFont,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = ChromeInk
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = ChromeBodyFont,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = ChromeInk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (!tip.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ChromeMint)
                        .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp))
                ) {
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = ChromeBodyFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ChromeInk
                    )
                }
            }

            ChromeDialogButton(
                text = "Mengerti",
                onClick = onDismiss,
                fillColor = ChromeYellow,
                lipColor = ChromeYellowLip,
                minHeight = 52.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** In-game "Pengaturan" dialog usable across all 7 Indonesian mini games. */
@Composable
fun MiniGameSettingsDialog(
    title: String,
    soundEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onOpenHelp: () -> Unit,
    onExit: () -> Unit,
    onDismiss: () -> Unit,
    onOpenCollection: (() -> Unit)? = null,
    collectionLabel: String = "Lihat Koleksi",
    onResetGame: (() -> Unit)? = null
) {
    var confirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .chromeClaySurface(
                    fillColor = ChromeCream,
                    lipColor = ChromeLip,
                    cornerRadius = 28.dp,
                    lipHeight = 6.dp
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState())
                .testTag("mini_game_settings_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (confirmReset && onResetGame != null) {
                Text(
                    text = "Mulai Ulang $title?",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ChromeHeadingFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ChromeInk,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Permainan ini akan dimulai dari awal. Tiket bermain tidak akan berkurang lagi.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = ChromeBodyFont,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ChromeMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChromeDialogButton(
                        text = "Batal",
                        onClick = { confirmReset = false },
                        fillColor = ChromeSurface,
                        lipColor = ChromeLip,
                        minHeight = 50.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mini_game_reset_cancel_btn")
                    )
                    ChromeDialogButton(
                        text = "Ya, Mulai Ulang",
                        onClick = {
                            confirmReset = false
                            onDismiss()
                            onResetGame()
                        },
                        fillColor = ChromeYellow,
                        lipColor = ChromeYellowLip,
                        minHeight = 50.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mini_game_reset_confirm_btn")
                    )
                }
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pengaturan $title",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ChromeHeadingFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ChromeInk,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ChromeSurface)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Tutup" }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = ChromeInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ChromeSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Efek Suara",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ChromeHeadingFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ChromeInk
                    )
                    Text(
                        text = if (soundEnabled) "Nyala" else "Mati",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = ChromeBodyFont,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ChromeMuted
                    )
                }
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = onToggleSound,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ChromeTeal,
                        uncheckedThumbColor = ChromeInk,
                        uncheckedTrackColor = ChromeCream,
                        uncheckedBorderColor = ChromeLip
                    ),
                    modifier = Modifier
                        .testTag("mini_game_sound_switch")
                        .semantics { contentDescription = "Efek Suara" }
                )
            }

            HorizontalDivider(thickness = 1.dp, color = ChromeLip.copy(alpha = 0.55f))

            if (onResetGame != null) {
                ChromeDialogButton(
                    text = "Mulai Ulang",
                    onClick = { confirmReset = true },
                    fillColor = Color(0xFFFFEFC7),
                    lipColor = ChromeYellowLip,
                    minHeight = 50.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mini_game_reset_btn")
                )
            }

            ChromeDialogButton(
                text = "Cara Main",
                onClick = {
                    onDismiss()
                    onOpenHelp()
                },
                fillColor = ChromeMint,
                lipColor = ChromeMintLip,
                minHeight = 50.dp,
                modifier = Modifier.fillMaxWidth()
            )

            if (onOpenCollection != null) {
                ChromeDialogButton(
                    text = collectionLabel,
                    onClick = {
                        onDismiss()
                        onOpenCollection()
                    },
                    fillColor = ChromeSurface,
                    lipColor = ChromeLip,
                    minHeight = 50.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChromeDialogButton(
                    text = "Keluar",
                    onClick = {
                        onDismiss()
                        onExit()
                    },
                    fillColor = Color(0xFFFCE8E3),
                    lipColor = Color(0xFFDFB8AF),
                    minHeight = 50.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeDialogButton(
                    text = "Tutup",
                    onClick = onDismiss,
                    fillColor = ChromeYellow,
                    lipColor = ChromeYellowLip,
                    minHeight = 50.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
