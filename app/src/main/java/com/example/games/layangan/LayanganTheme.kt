package com.example.games.layangan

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
import androidx.compose.foundation.layout.Column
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

/** Warm sunny-sky, paper-kite, bamboo, and matte-clay palette matching Haho Learn. */
internal object LayanganPalette {
    val CreamSurface = Color(0xFFFFF8F0)
    val CardCream = Color(0xFFFFFCF7)
    val CardLip = Color(0xFFE0D4C2)

    val SkyFallback = Color(0xFFCDE7F6)
    val SkyPantaiFallback = Color(0xFFF6DFCA)
    val SkySenjaFallback = Color(0xFFD9CEE8)

    val ButtonYellow = Color(0xFFFFD54F)
    val ButtonYellowLip = Color(0xFFE0AD24)
    val ButtonCream = Color(0xFFFFF8F0)
    val ButtonCreamLip = Color(0xFFD9C3A3)

    val ButtonSky = Color(0xFFDCEEF8)
    val ButtonSkyLip = Color(0xFF9EC4DC)

    val Ink = Color(0xFF2D2A4A)
    val MutedInk = Color(0xFF56516F)
    val GlassRim = Color(0xDCFFFFFF)
    val SoftShadow = Color(0x2E2D2A4A)

    val SelectedTint = Color(0xFFFFF0C2)
    val SelectedLip = Color(0xFFE3B947)
    val StringCream = Color(0xFFFFFAF0)
    val StringShadow = Color(0x402D2A4A)
    val Bamboo = Color(0xFFB4814E)
    val BambooDark = Color(0xFF7D542E)
    val BreezeWhite = Color(0xB8FFFFFF)
    val HoopGold = Color(0xFFFFD54F)
    val HoopCoral = Color(0xFFE3785B)

    val ConfettiColors = listOf(
        Color(0xFFFFD54F),
        Color(0xFF5BB396),
        Color(0xFFE3785B),
        Color(0xFF6DA6D4),
        Color(0xFFFFF8E7)
    )
}

internal val LygHeadingFont = FontFamily(
    Font(R.font.sour_gummy_semibold, FontWeight.SemiBold),
    Font(R.font.sour_gummy_bold, FontWeight.Bold),
    Font(R.font.sour_gummy_extrabold, FontWeight.ExtraBold)
)

internal val LygBodyFont = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold)
)

/**
 * Exact permitted visible Bahasa Indonesia copy for Layangan (EYD V compliant).
 */
internal object LayanganStrings {
    const val TITLE = "Layangan"

    const val START_WHO = "Main dengan siapa?"
    const val MODE_SOLO = "Sendiri"
    const val MODE_TWO_PLAYER = "Berdua"

    const val START_SHAPE = "Pilih layangan"
    const val START_SKY = "Pilih langit"
    const val START_LEVEL = "Pilih tingkat"
    const val LEVEL_SANTAI = "Santai"
    const val LEVEL_TANTANGAN = "Tantangan"

    const val HINT_PULL = "Tarik gulungan ke bawah untuk naik."
    const val HINT_RELEASE = "Lepas pelan supaya melayang."
    const val HINT_HOOP = "Arahkan layangan lewat pita angin."

    const val CTRL_LEFT = "Kiri"
    const val CTRL_PULL = "Tarik"
    const val CTRL_RELEASE = "Ulur"
    const val CTRL_RIGHT = "Kanan"

    const val FEEDBACK_SOFT_WIND = "Angin lembut!"
    const val FEEDBACK_HOOP = "Masuk pita angin!"
    const val FEEDBACK_NEAR = "Hampir! Geser sedikit lagi."

    const val FINISHED_SOLO = "Hebat! Layanganmu terbang tinggi."
    const val FINISHED_DRAW = "Seri! Langit kalian sama indahnya."

    const val COLLECTION_TITLE = "Koleksi Layangan"
    const val COLLECTION_LOCKED = "Belum terbuka"
    const val COLLECTION_USE = "Pakai"
    const val COLLECTION_IN_USE = "Dipakai"

    const val BTN_PLAY = "Main"
    const val BTN_VIEW_COLLECTION = "Lihat Koleksi"
    const val BTN_DONE = "Selesai"
    const val BACK_LABEL = "Kembali"

    const val GATE_DAILY_LIMIT = "Besok kamu bisa main lagi, ya."
    const val GATE_NEED_TICKET = "Kumpulkan tiket main dulu, ya."

    fun turn(player: LayanganPlayer): String = when (player) {
        LayanganPlayer.PLAYER_1 -> "Giliran Pemain 1"
        LayanganPlayer.PLAYER_2 -> "Giliran Pemain 2"
    }

    fun altitude(meters: Int): String = "$meters m"
    fun hoops(collected: Int, total: Int): String = "Pita $collected/$total"
    fun pullsLeft(left: Int): String = "Sisa $left"
    fun newMotif(name: String): String = "Motif baru terbuka: $name"
    fun twoPlayerWin(player: LayanganPlayer): String =
        "Pemain ${if (player == LayanganPlayer.PLAYER_1) 1 else 2} unggul! Langit kalian seru."
}

internal fun Modifier.lygClaySurface(
    fillColor: Color,
    lipColor: Color,
    cornerRadius: Dp = 20.dp,
    lipHeight: Dp = 4.dp,
    rimColor: Color = LayanganPalette.GlassRim,
    showShadow: Boolean = true
): Modifier = drawBehind {
    val radiusPx = cornerRadius.toPx()
    val lipPx = lipHeight.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    if (showShadow && lipPx > 0f) {
        drawRoundRect(
            color = LayanganPalette.SoftShadow,
            topLeft = Offset(0f, lipPx + 2.dp.toPx()),
            size = Size(size.width, (size.height - lipPx).coerceAtLeast(0f)),
            cornerRadius = corner
        )
    }
    if (lipPx > 0f) {
        drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, lipPx),
            size = Size(size.width, (size.height - lipPx).coerceAtLeast(0f)),
            cornerRadius = corner
        )
    }
    drawRoundRect(
        color = fillColor,
        topLeft = Offset.Zero,
        size = Size(size.width, (size.height - lipPx).coerceAtLeast(0f)),
        cornerRadius = corner
    )
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
        size = Size(
            (size.width - 2.dp.toPx()).coerceAtLeast(0f),
            (size.height - lipPx - 2.dp.toPx()).coerceAtLeast(0f)
        ),
        cornerRadius = CornerRadius((radiusPx - 1.dp.toPx()).coerceAtLeast(0f)),
        style = Stroke(width = 1.4.dp.toPx())
    )
}

internal fun Modifier.lygFocusRing(cornerRadius: Dp = 20.dp): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (focused) {
                drawRoundRect(
                    color = LayanganPalette.Ink,
                    topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                    size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                    cornerRadius = CornerRadius(cornerRadius.toPx() + 2.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
}

@Composable
internal fun LayanganClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = LayanganPalette.ButtonYellow,
    lipColor: Color = LayanganPalette.ButtonYellowLip,
    textColor: Color = LayanganPalette.Ink,
    minHeight: Dp = 48.dp,
    cornerRadius: Dp = 999.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    enabled: Boolean = true,
    reducedMotion: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lip = if (pressed && enabled) 1.dp else 4.dp
    val shift by animateDpAsState(
        targetValue = if (pressed && enabled) 3.dp else 0.dp,
        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = 700f),
        label = "lygBtnShift"
    )
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .lygFocusRing(cornerRadius)
            .graphicsLayer { translationY = shift.toPx() }
            .lygClaySurface(
                fillColor = if (enabled) fillColor else Color(0xFFE7DFD3),
                lipColor = if (enabled) lipColor else Color(0xFFCBC0B0),
                cornerRadius = cornerRadius,
                lipHeight = lip,
                showShadow = enabled
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding)
            .padding(bottom = lip),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = LygBodyFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) textColor else LayanganPalette.MutedInk,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun LayanganBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = 700f),
        label = "lygBackScale"
    )
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(48.dp)
            .lygFocusRing(24.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .lygClaySurface(
                fillColor = LayanganPalette.ButtonCream,
                lipColor = LayanganPalette.ButtonCreamLip,
                cornerRadius = 24.dp,
                lipHeight = if (pressed) 1.dp else 3.dp
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = LayanganStrings.BACK_LABEL }
            .padding(bottom = if (pressed) 1.dp else 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = LayanganPalette.Ink,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
internal fun LayanganPill(
    text: String,
    modifier: Modifier = Modifier,
    fillColor: Color = LayanganPalette.CreamSurface,
    lipColor: Color = LayanganPalette.CardLip,
    leading: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .lygClaySurface(
                fillColor = fillColor,
                lipColor = lipColor,
                cornerRadius = 999.dp,
                lipHeight = 3.dp,
                showShadow = false
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leading != null) leading()
        Text(
            text = text,
            fontFamily = LygBodyFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            color = LayanganPalette.Ink,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun LayanganChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    verticalLayout: Boolean = false,
    leading: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (pressed) 2.dp else 0.dp,
        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = 700f),
        label = "lygChipShift"
    )
    val bg = if (selected) LayanganPalette.SelectedTint else LayanganPalette.ButtonCream
    val lip = if (selected) LayanganPalette.SelectedLip else LayanganPalette.ButtonCreamLip
    val rim = if (selected) LayanganPalette.Ink.copy(alpha = 0.55f) else LayanganPalette.GlassRim

    val chipMod = modifier
        .heightIn(min = 48.dp)
        .lygFocusRing(16.dp)
        .graphicsLayer { translationY = shift.toPx() }
        .lygClaySurface(
            fillColor = bg,
            lipColor = lip,
            cornerRadius = 16.dp,
            lipHeight = if (pressed) 1.dp else 3.dp,
            rimColor = rim,
            showShadow = selected
        )
        .clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick
        )
        .padding(horizontal = if (verticalLayout) 6.dp else 10.dp, vertical = 6.dp)
        .padding(bottom = 2.dp)

    if (verticalLayout && leading != null) {
        Column(
            modifier = chipMod,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            leading()
            Text(
                text = label,
                fontFamily = LygBodyFont,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = LayanganPalette.Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Row(
            modifier = chipMod,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (leading != null) leading()
            Text(
                text = label,
                fontFamily = LygBodyFont,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                color = LayanganPalette.Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun LayanganHeadingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LayanganPalette.Ink
) {
    Text(
        text = text,
        fontFamily = LygHeadingFont,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.headlineSmall,
        color = color,
        modifier = modifier,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun LayanganCardSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .background(Color.Transparent, RoundedCornerShape(24.dp))
            .lygClaySurface(
                fillColor = LayanganPalette.CardCream,
                lipColor = LayanganPalette.CardLip,
                cornerRadius = 24.dp,
                lipHeight = 5.dp
            )
    ) {
        content()
    }
}
