package com.example.games.damdaman

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/** Warm pandan-mat, oiled-teak, river-pebble & terracotta clay palette for Dam-daman. */
internal object DamdamanPalette {
    val CreamSurface = Color(0xFFFFF8F0)
    val CardCream = Color(0xFFFFFCF7)
    val CardLip = Color(0xFFDDCDB8)
    val MatFallback = Color(0xFFD8BE98)

    val TeakFace = Color(0xFFB97D4C)
    val TeakEdge = Color(0xFF8B5831)
    val TeakHighlight = Color(0xFFD8A473)
    val GrooveDark = Color(0xFF472914)
    val GrooveSoft = Color(0x55472914)

    val ButtonYellow = Color(0xFFFFD54F)
    val ButtonYellowLip = Color(0xFFE0AD24)
    val ButtonCream = Color(0xFFFFF8F0)
    val ButtonCreamLip = Color(0xFFD5BE9E)
    val ButtonSage = Color(0xFFE3EFE4)
    val ButtonSageLip = Color(0xFFA7C7AC)

    val Ink = Color(0xFF2D2A4A)
    val MutedInk = Color(0xFF56516F)
    val SoftShadow = Color(0x302D2A4A)
    val FocusBlue = Color(0xFF2F78B5)

    val SelectedTint = Color(0xFFFFF0C2)
    val SelectedLip = Color(0xFFE0B43E)
    val MoveDot = Color(0xFFFFF7E2)
    val CaptureRing = Color(0xFFFFD54F)
    val CaptureRingOuter = Color(0xFFE07A3D)
    val PieceRing = Color(0xFFFFF6DE)

    val ConfettiColors = listOf(
        Color(0xFFFFD54F),
        Color(0xFF5C9E7A),
        Color(0xFFD9724B),
        Color(0xFF6A8EA8),
        Color(0xFFFFF8E7)
    )
}

internal val DmdHeadingFont = FontFamily(
    Font(R.font.sour_gummy_semibold, FontWeight.SemiBold),
    Font(R.font.sour_gummy_bold, FontWeight.Bold),
    Font(R.font.sour_gummy_extrabold, FontWeight.ExtraBold)
)

internal val DmdBodyFont = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold)
)

/** Exact Bahasa Indonesia visible copy for Dam-daman (EYD V compliant). */
internal object DamdamanStrings {
    const val TITLE = "Dam-daman"
    const val START_WHO = "Main dengan siapa?"
    const val START_BOARD = "Pilih papan"
    const val START_LEVEL = "Pilih tingkat"

    const val MODE_HAHO = "Lawan Haho"
    const val MODE_BERDUA = "Berdua"

    const val FIRST_HINT = "Ketuk bidakmu, lalu ketuk titik kosong."
    const val TURN_YOU = "Giliranmu"
    const val TURN_HAHO = "Giliran Haho"
    const val TURN_P1 = "Giliran Pemain 1"
    const val TURN_P2 = "Giliran Pemain 2"

    const val CAPTURE = "Makan!"
    const val CHAIN_PROMPT = "Dam! Lompat lagi."
    const val END_CHAIN = "Selesai Giliran"
    const val WRONG_PIECE = "Itu bidak lawan. Pilih bidakmu."
    const val PICK_TARGET = "Pilih titik yang menyala."

    const val WIN_YOU = "Hebat! Bidakmu paling tangguh."
    const val WIN_HAHO = "Haho menang kali ini. Kamu sudah main dengan baik."
    fun winPlayer(num: Int): String = "Pemain $num menang! Kalian main dengan seru."
    const val DRAW = "Seri! Bidak kalian sama kuat."
    fun newSet(name: String): String = "Bidak baru terbuka: $name"

    const val COLLECTION = "Koleksi Bidak"
    const val LOCKED = "Belum terbuka"
    const val USE = "Pakai"
    const val IN_USE = "Dipakai"

    const val PLAY = "Main"
    const val SEE_COLLECTION = "Lihat Koleksi"
    const val DONE = "Selesai"
    const val BACK = "Kembali"

    const val LIMIT_REACHED = "Besok kamu bisa main lagi, ya."
    const val NEED_TICKET = "Kumpulkan tiket main dulu, ya."
}

internal fun Modifier.dmdClaySurface(
    fillColor: Color,
    lipColor: Color,
    cornerRadius: Dp = 24.dp,
    lipHeight: Dp = 4.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 0.dp
): Modifier = drawBehind {
    val radius = cornerRadius.toPx()
    val lip = lipHeight.toPx()
    if (lip > 0f) {
        drawRoundRect(
            color = DamdamanPalette.SoftShadow,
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
    if (borderColor != null && borderWidth > 0.dp) {
        val stroke = borderWidth.toPx()
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size((size.width - stroke).coerceAtLeast(0f), (size.height - lip - stroke).coerceAtLeast(0f)),
            cornerRadius = CornerRadius((radius - stroke / 2f).coerceAtLeast(0f)),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
internal fun DmdClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = DamdamanPalette.ButtonYellow,
    lipColor: Color = DamdamanPalette.ButtonYellowLip,
    textColor: Color = DamdamanPalette.Ink,
    minHeight: Dp = 48.dp,
    cornerRadius: Dp = 24.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var focused by remember { mutableStateOf(false) }
    val lipDp by animateDpAsState(
        targetValue = if (pressed && enabled) 1.dp else 4.dp,
        animationSpec = spring(stiffness = 700f),
        label = "dmd_btn_lip"
    )
    val effectiveFill = if (enabled) fillColor else Color(0xFFE7DFD3)
    val effectiveLip = if (enabled) lipColor else Color(0xFFC7BCA9)
    val effectiveText = if (enabled) textColor else DamdamanPalette.MutedInk

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = minHeight)
            .onFocusChanged { focused = it.isFocused }
            .drawWithContent {
                drawContent()
                if (focused) {
                    val stroke = 3.dp.toPx()
                    drawRoundRect(
                        color = DamdamanPalette.FocusBlue,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                        style = Stroke(width = stroke)
                    )
                }
            }
            .dmdClaySurface(
                fillColor = effectiveFill,
                lipColor = effectiveLip,
                cornerRadius = cornerRadius,
                lipHeight = lipDp
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(top = if (pressed && enabled) 3.dp else 0.dp, bottom = lipDp)
            .padding(contentPadding)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = DmdHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = effectiveText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DmdBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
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
                        color = DamdamanPalette.FocusBlue,
                        cornerRadius = CornerRadius(24.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            .dmdClaySurface(
                fillColor = DamdamanPalette.ButtonCream,
                lipColor = DamdamanPalette.ButtonCreamLip,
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
            .semantics { contentDescription = DamdamanStrings.BACK }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = DamdamanPalette.Ink,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
internal fun DmdPill(
    text: String,
    fillColor: Color = DamdamanPalette.CreamSurface,
    lipColor: Color = DamdamanPalette.CardLip,
    textColor: Color = DamdamanPalette.Ink,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .heightIn(min = 40.dp)
            .dmdClaySurface(
                fillColor = fillColor,
                lipColor = lipColor,
                cornerRadius = 22.dp,
                lipHeight = 3.dp
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        leading?.invoke()
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = DmdHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DmdChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val fill = if (selected) DamdamanPalette.SelectedTint else DamdamanPalette.CreamSurface
    val lip = if (selected) DamdamanPalette.SelectedLip else DamdamanPalette.CardLip
    val border = if (selected) DamdamanPalette.Ink else null

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .onFocusChanged { focused = it.isFocused }
            .drawWithContent {
                drawContent()
                if (focused) {
                    drawRoundRect(
                        color = DamdamanPalette.FocusBlue,
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            .dmdClaySurface(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 18.dp,
                lipHeight = 3.dp,
                borderColor = border,
                borderWidth = if (selected) 2.dp else 0.dp
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        if (leading != null) {
            leading()
            Box(Modifier.size(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = DmdBodyFont,
                fontWeight = FontWeight.Bold
            ),
            color = DamdamanPalette.Ink,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}
