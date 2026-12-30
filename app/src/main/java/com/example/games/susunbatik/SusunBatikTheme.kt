package com.example.games.susunbatik

import com.example.ui.components.isLargeText
import com.example.ui.components.CappedFontScale
import com.example.ui.components.WholeWordText
import com.example.ui.components.FitText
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Exact warm Indonesian batik clay + teak colour palette. */
internal object SusunBatikPalette {
    val WarmCream = Color(0xFFFFF9F0)
    val CardCream = Color(0xFFFFFCF7)
    val CardLip = Color(0xFFE7D6BF)
    val TeakFrame = Color(0xFFB97A4A)
    val TeakLip = Color(0xFF8D5A34)
    val TeakHighlight = Color(0xFFD9A06F)
    val EmptyWell = Color(0xFFFFF1D8)
    val WellInnerShadow = Color(0x2E6E4627)
    val WellInnerHighlight = Color(0xCCFFFFFF)

    val ButtonYellow = Color(0xFFFFD54F)
    val ButtonYellowLip = Color(0xFFE0AD24)
    val ButtonCream = Color(0xFFFFF7E8)
    val ButtonCreamLip = Color(0xFFD9C3A3)

    val Ink = Color(0xFF2D2A4A)
    val MutedInk = Color(0xFF5E5A78)
    val GoldGlow = Color(0xFFFFC845)
    val GoldStroke = Color(0xFFE59D19)
    val GlassRim = Color(0xD9FFFFFF)
    val SoftShadow = Color(0x2E2D2A4A) // 18% ink contact shadow

    val BambooBody = Color(0xFFCFA566)
    val BambooLip = Color(0xFF9E7439)
    val BambooHighlight = Color(0xFFEDD29D)
    val BambooNode = Color(0xFF8A622D)

    val UnfinishedClothCream = Color(0xFFFAF1DF)
    val UnfinishedClothEdge = Color(0xFFD9C7A9)
    val PencilStroke = Color(0xFF7D6C58)
    val StitchThread = Color(0xFFB89B74)
}

/**
 * Complete list of permitted visible strings in Bahasa Indonesia.
 * Keep every visible UI label strictly inside this object (plus cloth names from [BatikClothSpec]).
 */
internal object SusunBatikStrings {
    const val GAME_TITLE = "Susun Batik"
    const val FIRST_HINT = "Seret balok ke papan. Penuhi satu baris atau kolom."
    const val BLOCK_SELECTED = "Sekarang pilih kotak di papan."
    const val DOES_NOT_FIT = "Belum muat di situ. Coba kotak lain."
    const val ONE_LINE = "Bagus! Kainmu bertambah."
    const val SMALLER_BLOCKS = "Papannya penuh. Ini balok yang lebih kecil."
    const val CLOTH_FINISHED = "Kain batikmu selesai!"

    const val BTN_VIEW_COLLECTION = "Lihat Koleksi"
    const val BTN_DONE = "Selesai"
    const val BTN_PLAY = "Main"
    const val BACK_CD = "Kembali"

    const val COLLECTION_TITLE = "Koleksi Kain"
    const val UNFINISHED_CLOTH = "Belum dibuat"

    const val FINISH_CURRENT_FIRST = "Selesaikan dulu kain yang sedang kamu buat."
    const val NEED_TICKET = "Kumpulkan tiket main dulu, ya."
    const val PLAY_AGAIN_TOMORROW = "Besok kamu bisa main lagi, ya."

    fun severalLines(count: Int): String = "Hebat! $count baris sekaligus."

    fun cellDescription(row: Int, col: Int, motif: BatikMotif?): String {
        val content = if (motif == null) "kosong" else "ubin ${motif.displayName}"
        return "Baris ${row + 1}, kolom ${col + 1}, $content"
    }
}

/** Lightweight 3D clay pill surface (zero GPU blur — smooth on Android 7 tablets). */
internal fun Modifier.batikClayPill(
    fillColor: Color,
    lipColor: Color,
    cornerRadius: Dp = 24.dp,
    lipHeight: Dp = 5.dp,
    pressedOffset: Dp = 0.dp
): Modifier = this.drawBehind {
    val rPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val lipPx = lipHeight.toPx()
    val pressPx = pressedOffset.toPx().coerceIn(0f, lipPx)
    val corner = CornerRadius(rPx, rPx)
    val bodyH = (size.height - lipPx + pressPx).coerceAtLeast(1f)

    // 1. Contact shadow (no blur, 18% ink)
    drawRoundRect(
        color = SusunBatikPalette.SoftShadow,
        topLeft = Offset(0f, lipPx + 2.dp.toPx()),
        size = Size(size.width, (size.height - lipPx).coerceAtLeast(1f)),
        cornerRadius = corner
    )
    // 2. Clay bottom lip
    if (lipPx > 0f) {
        drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, lipPx),
            size = Size(size.width, (size.height - lipPx).coerceAtLeast(1f)),
            cornerRadius = corner
        )
    }
    // 3. Main puffy face
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(0f, pressPx),
        size = Size(size.width, bodyH),
        cornerRadius = corner
    )
    // 4. Soft top gloss band
    val sheenInset = (rPx * 0.55f).coerceAtLeast(12.dp.toPx())
    val sheenW = (size.width - sheenInset * 2f).coerceAtLeast(0f)
    val sheenH = (bodyH * 0.16f).coerceIn(3.dp.toPx(), 6.dp.toPx())
    if (sheenW > 14f) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.24f),
            topLeft = Offset(sheenInset, pressPx + 3.dp.toPx()),
            size = Size(sheenW, sheenH),
            cornerRadius = CornerRadius(sheenH / 2f, sheenH / 2f)
        )
    }
    // 5. Crisp 1.25dp light rim
    val stroke = 1.25.dp.toPx()
    drawRoundRect(
        color = SusunBatikPalette.GlassRim,
        topLeft = Offset(stroke / 2f, pressPx + stroke / 2f),
        size = Size((size.width - stroke).coerceAtLeast(1f), (bodyH - stroke).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((rPx - stroke / 2f).coerceAtLeast(0f), (rPx - stroke / 2f).coerceAtLeast(0f)),
        style = Stroke(width = stroke)
    )
}

/** Clear ring around the control that has keyboard focus. */
internal fun Modifier.batikFocusRing(cornerRadius: Dp): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (focused) {
                val outer = 3.5.dp.toPx()
                val radius = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
                drawRoundRect(
                    color = SusunBatikPalette.Ink,
                    topLeft = Offset(outer / 2f, outer / 2f),
                    size = Size(size.width - outer, size.height - outer),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = outer)
                )
                drawRoundRect(
                    color = SusunBatikPalette.GoldGlow,
                    topLeft = Offset(outer, outer),
                    size = Size(size.width - outer * 2f, size.height - outer * 2f),
                    cornerRadius = CornerRadius((radius - outer / 2f).coerceAtLeast(0f), (radius - outer / 2f).coerceAtLeast(0f)),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
}

/** Round 48dp+ clay back button used in Play and Collection top bars. */
@Composable
internal fun BatikRoundBackButton(
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDp by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = tween(if (reducedMotion) 0 else 70),
        label = "batik_back_press"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "batik_back_scale"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .batikClayPill(
                fillColor = SusunBatikPalette.CardCream,
                lipColor = SusunBatikPalette.CardLip,
                cornerRadius = 999.dp,
                lipHeight = 4.dp,
                pressedOffset = pressDp
            )
            .batikFocusRing(999.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = SusunBatikStrings.BACK_CD }
            .padding(top = pressDp, bottom = (4.dp - pressDp).coerceAtLeast(0.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = SusunBatikPalette.Ink,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Chunky tactile clay pill button matching Haho Learn's visual craft. */
@Composable
internal fun BatikPillButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDp by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = tween(if (reducedMotion) 0 else 70),
        label = "batik_btn_press"
    )
    val scaleX by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "batik_btn_sx"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "batik_btn_sy"
    )

    val fill = if (primary) SusunBatikPalette.ButtonYellow else SusunBatikPalette.ButtonCream
    val lip = if (primary) SusunBatikPalette.ButtonYellowLip else SusunBatikPalette.ButtonCreamLip

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .batikClayPill(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 999.dp,
                lipHeight = 5.dp,
                pressedOffset = pressDp
            )
            .batikFocusRing(999.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(top = pressDp, bottom = (5.dp - pressDp).coerceAtLeast(0.dp))
            .padding(PaddingValues(horizontal = 24.dp, vertical = 10.dp)),
        contentAlignment = Alignment.Center
    ) {
        FitText(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = SusunBatikPalette.Ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Soft pill tag for the cloth name in the top bar (high contrast over workbench). */
@Composable
internal fun BatikClothTitlePill(
    title: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    // A two-line title needs a softer corner so the text is not cut by the pill's round ends.
    val corner = if (maxLines > 1) 22.dp else 999.dp
    Row(
        modifier = modifier
            .background(
                color = SusunBatikPalette.CardCream.copy(alpha = 0.94f),
                shape = if (maxLines > 1) RoundedCornerShape(corner) else CircleShape
            )
            .batikClayPill(
                fillColor = SusunBatikPalette.CardCream,
                lipColor = SusunBatikPalette.CardLip,
                cornerRadius = corner,
                lipHeight = 3.dp
            )
            .padding(bottom = 3.dp)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        if (isLargeText()) {
            // The bar it sits in has a fixed height: the name shrinks to fit instead of being cut.
            CappedFontScale {
                WholeWordText(text = title, style = style, color = SusunBatikPalette.Ink, maxLines = maxLines)
            }
        } else {
            Text(
                text = title,
                style = style,
                color = SusunBatikPalette.Ink,
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
