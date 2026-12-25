package com.example.games.engklek

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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

/** Warm sunny-yard, chalk, terracotta, and matte-clay palette matching Haho Learn. */
internal object EngklekPalette {
    val CreamSurface = Color(0xFFFFF8F0)
    val CardCream = Color(0xFFFFFCF7)
    val CardLip = Color(0xFFE5D2B8)

    val ChalkWhite = Color(0xFFFFF8E7)
    val ChalkDust = Color(0xB8FFF8E7)
    val EarthFallback = Color(0xFF8C6245)
    val EarthDark = Color(0xFF6B472E)

    val ButtonYellow = Color(0xFFFFD54F)
    val ButtonYellowLip = Color(0xFFE0AD24)
    val ButtonCream = Color(0xFFFFF8F0)
    val ButtonCreamLip = Color(0xFFD9C3A3)

    val Ink = Color(0xFF2D2A4A)
    val MutedInk = Color(0xFF5A5573)
    val GlassRim = Color(0xDCFFFFFF)
    val SoftShadow = Color(0x2E2D2A4A) // 18% navy contact shadow

    val SelectedTint = Color(0xFFFFF0C2)
    val SelectedLip = Color(0xFFE3B947)
    val PickupGlow = Color(0xFFFFD54F)
    val TargetGlow = Color(0xFFFFF4C8)

    // Calm pastel chalk washes for boxes 1..8 + Gunung
    val BoxWashes = listOf(
        Color(0x47FFF3D6),
        Color(0x47FFE4CC),
        Color(0x47E6F4E2),
        Color(0x47DCEEF8),
        Color(0x47FDE8EC),
        Color(0x47EFE7FB),
        Color(0x47FFF2D1),
        Color(0x47E0F2EA)
    )

    val ConfettiColors = listOf(
        Color(0xFFFFD54F),
        Color(0xFF66BB9A),
        Color(0xFFE9967A),
        Color(0xFF7FA6C9),
        Color(0xFFFFF8E7)
    )
}

internal val EgkHeadingFont = FontFamily(
    Font(R.font.sour_gummy_semibold, FontWeight.SemiBold),
    Font(R.font.sour_gummy_bold, FontWeight.Bold),
    Font(R.font.sour_gummy_extrabold, FontWeight.ExtraBold)
)

internal val EgkBodyFont = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold)
)

/**
 * Exact permitted visible Bahasa Indonesia copy for Engklek.
 */
internal object EngklekStrings {
    const val TITLE = "Engklek"

    const val START_WHO = "Main dengan siapa?"
    const val MODE_SOLO = "Sendiri"
    const val MODE_BERDUA = "Berdua"

    const val START_COURT = "Pilih petak"
    const val COURT_GUNUNG = "Gunung"
    const val COURT_PESAWAT = "Pesawat"
    const val COURT_RUMAH = "Rumah"

    const val START_LEVEL = "Pilih tingkat"
    const val LEVEL_SANTAI = "Santai"
    const val LEVEL_TANTANGAN = "Tantangan"

    const val START_GACO = "Pilih gaco"
    const val GACO_GENTENG = "Genteng"
    const val GACO_BATU = "Batu"
    const val GACO_KERAMIK = "Keramik"

    const val FIRST_TOSS = "Tarik gaco, lalu lepas ke kotak 1."
    const val FIRST_HOP = "Lompat dengan jarimu. Lewati kotak yang ada gaconya."
    const val DOUBLE_STEP = "Dua kotak, dua jari."
    const val TOP = "Sampai! Sekarang lompat kembali."
    const val PICKUP = "Ambil gaconya."
    const val MISS = "Hampir! Coba lempar lagi."
    const val WRONG_STEP = "Bukan kotak itu. Lihat kotak berikutnya."

    const val TURN_P1 = "Giliran Pemain 1"
    const val TURN_P2 = "Giliran Pemain 2"

    const val COLLECTION_TITLE = "Rumahku"

    const val BTN_PLAY = "Main"
    const val BTN_THROW = "Lempar"
    const val BTN_COLLECTION = "Lihat Rumahku"
    const val BTN_DONE = "Selesai"
    const val BACK_CD = "Kembali"

    const val NEED_TICKET = "Kumpulkan tiket main dulu, ya."
    const val PLAY_AGAIN_TOMORROW = "Besok kamu bisa main lagi, ya."

    fun targetPill(box: Int): String = "Kotak $box"
    fun roundFinished(nextBox: Int): String = "Bagus! Sekarang kotak $nextBox."
    fun houseWon(box: Int): String = "Kamu dapat rumah di kotak $box!"
    fun twoPlayerHouseWon(playerNumber: Int): String = "Pemain $playerNumber dapat rumah! Kalian main dengan seru."
    fun housesCount(count: Int): String = "$count dari 8 rumah"

    fun turnLabel(player: EngklekPlayer): String =
        if (player == EngklekPlayer.PLAYER_1) TURN_P1 else TURN_P2

    fun boxAccessibilityLabel(
        box: Int,
        isNext: Boolean,
        hasGaco: Boolean,
        hasHouse: Boolean
    ): String {
        val base = when (box) {
            EngklekCourt.BOX_START -> "Garis awal"
            EngklekCourt.BOX_TOP -> "Gunung"
            else -> "Kotak $box"
        }
        val parts = mutableListOf(base)
        if (isNext) parts += "berikutnya"
        if (hasGaco) parts += "ada gaco"
        if (hasHouse) parts += "ada rumahmu"
        return parts.joinToString(", ")
    }
}

/** Tactile 3D clay pill surface with 4dp lip and 18% navy contact shadow. */
internal fun Modifier.egkClayPill(
    fillColor: Color,
    lipColor: Color,
    cornerRadius: Dp = 24.dp,
    lipHeight: Dp = 4.dp,
    pressedOffset: Dp = 0.dp,
    borderColor: Color = EngklekPalette.GlassRim,
    borderWidth: Dp = 1.25.dp
): Modifier = this.drawBehind {
    val rPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val lipPx = lipHeight.toPx()
    val pressPx = pressedOffset.toPx().coerceIn(0f, lipPx)
    val corner = CornerRadius(rPx, rPx)
    val bodyH = (size.height - lipPx).coerceAtLeast(1f)

    drawRoundRect(
        color = EngklekPalette.SoftShadow,
        topLeft = Offset(0f, lipPx + 1.5.dp.toPx()),
        size = Size(size.width, bodyH),
        cornerRadius = corner
    )
    if (lipPx > 0f) {
        drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, lipPx),
            size = Size(size.width, bodyH),
            cornerRadius = corner
        )
    }
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(0f, pressPx),
        size = Size(size.width, bodyH),
        cornerRadius = corner
    )
    val sheenInset = (rPx * 0.55f).coerceAtLeast(10.dp.toPx())
    val sheenW = (size.width - sheenInset * 2f).coerceAtLeast(0f)
    val sheenH = (bodyH * 0.16f).coerceIn(2.5.dp.toPx(), 5.dp.toPx())
    if (sheenW > 12f) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.24f),
            topLeft = Offset(sheenInset, pressPx + 2.5.dp.toPx()),
            size = Size(sheenW, sheenH),
            cornerRadius = CornerRadius(sheenH / 2f, sheenH / 2f)
        )
    }
    val stroke = borderWidth.toPx()
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(stroke / 2f, pressPx + stroke / 2f),
        size = Size((size.width - stroke).coerceAtLeast(1f), (bodyH - stroke).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((rPx - stroke / 2f).coerceAtLeast(0f), (rPx - stroke / 2f).coerceAtLeast(0f)),
        style = Stroke(width = stroke)
    )
}

/** High-contrast keyboard focus ring. */
internal fun Modifier.egkFocusRing(cornerRadius: Dp): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (focused) {
                val outer = 3.5.dp.toPx()
                val radius = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
                drawRoundRect(
                    color = EngklekPalette.Ink,
                    topLeft = Offset(outer / 2f, outer / 2f),
                    size = Size(size.width - outer, size.height - outer),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = outer)
                )
                drawRoundRect(
                    color = EngklekPalette.ButtonYellow,
                    topLeft = Offset(outer, outer),
                    size = Size(size.width - outer * 2f, size.height - outer * 2f),
                    cornerRadius = CornerRadius(
                        (radius - outer / 2f).coerceAtLeast(0f),
                        (radius - outer / 2f).coerceAtLeast(0f)
                    ),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
}

@Composable
internal fun EgkRoundBackButton(
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDp by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = tween(if (reducedMotion) 0 else 70),
        label = "egk_back_press"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "egk_back_scale"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .egkClayPill(
                fillColor = EngklekPalette.CreamSurface,
                lipColor = EngklekPalette.CardLip,
                cornerRadius = 999.dp,
                lipHeight = 4.dp,
                pressedOffset = pressDp
            )
            .egkFocusRing(999.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = EngklekStrings.BACK_CD }
            .padding(top = pressDp, bottom = (4.dp - pressDp).coerceAtLeast(0.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = EngklekPalette.Ink,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
internal fun EgkTitlePill(
    title: String,
    modifier: Modifier = Modifier,
    accentActive: Boolean = false,
    compact: Boolean = false
) {
    Row(
        modifier = modifier
            .heightIn(min = 46.dp)
            .egkClayPill(
                fillColor = if (accentActive) EngklekPalette.SelectedTint else EngklekPalette.CreamSurface,
                lipColor = if (accentActive) EngklekPalette.SelectedLip else EngklekPalette.CardLip,
                cornerRadius = 999.dp,
                lipHeight = 4.dp,
                borderColor = if (accentActive) EngklekPalette.Ink else EngklekPalette.GlassRim,
                borderWidth = if (accentActive) 2.dp else 1.25.dp
            )
            .padding(
                start = if (compact) 12.dp else 16.dp,
                end = if (compact) 12.dp else 16.dp,
                top = 6.dp,
                bottom = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                fontFamily = EgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = EngklekPalette.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun EgkPillButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    minHeight: Dp = if (primary) 64.dp else 52.dp,
    compact: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDp by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = tween(if (reducedMotion) 0 else 70),
        label = "egk_btn_press"
    )
    val scaleX by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "egk_btn_sx"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "egk_btn_sy"
    )

    val fill = if (primary) EngklekPalette.ButtonYellow else EngklekPalette.ButtonCream
    val lip = if (primary) EngklekPalette.ButtonYellowLip else EngklekPalette.ButtonCreamLip

    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .egkClayPill(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 999.dp,
                lipHeight = 4.dp,
                pressedOffset = pressDp
            )
            .egkFocusRing(999.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(top = pressDp, bottom = (4.dp - pressDp).coerceAtLeast(0.dp))
            .padding(
                PaddingValues(
                    horizontal = if (compact) 12.dp else 22.dp,
                    vertical = if (compact) 7.dp else 10.dp
                )
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = text,
            style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge).copy(
                fontFamily = EgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = EngklekPalette.Ink,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 1 else 2,
            softWrap = !compact,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun EgkStatusWhisperPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = EngklekPalette.Ink.copy(alpha = 0.90f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = EgkBodyFont,
                fontWeight = FontWeight.Bold
            ),
            color = EngklekPalette.CreamSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
