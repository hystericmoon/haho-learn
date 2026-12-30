package com.example.games.congklak

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.components.rememberPicture

/** Warm carved-teak, woven-pandan, and matte-clay palette matching Haho Learn. */
internal object CongklakPalette {
    val CreamSurface = Color(0xFFFFF8F0)
    val CardCream = Color(0xFFFFFCF7)
    val CardLip = Color(0xFFE5D2B8)

    val TeakFace = Color(0xFFB97A4A)
    val TeakLip = Color(0xFF8D5A34)
    val TeakHoleDark = Color(0xFF7A4A28)
    val TeakHoleLight = Color(0xFFD9A06B)
    val TeakCarving = Color(0xFF83502C)
    val TeakTopEdge = Color(0xFFF3D7B4)

    val ButtonYellow = Color(0xFFFFD54F)
    val ButtonYellowLip = Color(0xFFE0AD24)
    val ButtonCream = Color(0xFFFFF8F0)
    val ButtonCreamLip = Color(0xFFD9C3A3)

    val Ink = Color(0xFF2D2A4A)
    val MutedInk = Color(0xFF5A5573)
    val ActiveRimCream = Color(0xFFFFF5E1)
    val ActiveRimWarm = Color(0xFFFFD54F)
    val CaptureGlow = Color(0xFFFFC845)
    val GlassRim = Color(0xDCFFFFFF)
    val SoftShadow = Color(0x2E2D2A4A) // 18% navy contact shadow

    val LockedOutline = Color(0xFF8D7B68)
    val LockedCardFill = Color(0xFFF6EDE0)
    val SelectedTint = Color(0xFFFFF0C2)
    val SelectedLip = Color(0xFFE3B947)

    // Calm paper confetti colours (used only on win/draw celebration)
    val ConfettiColors = listOf(
        Color(0xFFFFD54F),
        Color(0xFF66BB9A),
        Color(0xFFE9967A),
        Color(0xFF7FA6C9),
        Color(0xFFD9A06B)
    )
}

internal val CgkHeadingFont = FontFamily(
    Font(R.font.sour_gummy_semibold, FontWeight.SemiBold),
    Font(R.font.sour_gummy_bold, FontWeight.Bold),
    Font(R.font.sour_gummy_extrabold, FontWeight.ExtraBold)
)

internal val CgkBodyFont = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold)
)

/**
 * Exact permitted visible Bahasa Indonesia copy for Congklak.
 * Every visible text string in the game must come from this object (plus seed names & numbers).
 */
internal object CongklakStrings {
    const val TITLE = "Congklak"

    const val START_WHO = "Main dengan siapa?"
    const val MODE_HAHO = "Lawan Haho"
    const val MODE_BERDUA = "Berdua"

    const val START_BOARD = "Pilih papan"
    const val BOARD_SMALL = "Papan Kecil"
    const val BOARD_LARGE = "Papan Besar"

    const val START_LEVEL = "Pilih tingkat"
    const val LEVEL_EASY = "Mudah"
    const val LEVEL_MEDIUM = "Sedang"
    const val LEVEL_HARD = "Sulit"

    const val FIRST_HINT = "Ketuk satu lubangmu. Bijinya akan jalan sendiri."

    const val TURN_YOU = "Giliranmu"
    const val TURN_HAHO = "Giliran Haho"
    const val TURN_P1 = "Giliran Pemain 1"
    const val TURN_P2 = "Giliran Pemain 2"

    const val PLAYER_1 = "Pemain 1"
    const val PLAYER_2 = "Pemain 2"

    const val EXTRA_TURN = "Masuk lumbung! Main lagi."
    const val EMPTY_HOLE = "Lubang ini kosong. Pilih yang lain."
    const val OPPONENT_HOLE = "Itu lubang lawan. Pilih lubangmu."

    const val WIN_YOU = "Hebat! Lumbungmu paling penuh."
    const val WIN_HAHO = "Haho menang kali ini. Kamu sudah main dengan baik."
    const val DRAW = "Seri! Bijinya sama banyak."

    const val COLLECTION_TITLE = "Koleksi Biji"
    const val LOCKED = "Belum terbuka"
    const val USE_SEED = "Pakai"
    const val USING_SEED = "Dipakai"

    const val BTN_PLAY = "Main"
    const val BTN_COLLECTION = "Lihat Koleksi"
    const val BTN_DONE = "Selesai"
    const val BACK_CD = "Kembali"

    const val NEED_TICKET = "Kumpulkan tiket main dulu, ya."
    const val PLAY_AGAIN_TOMORROW = "Besok kamu bisa main lagi, ya."

    fun capture(count: Int): String = "Tembak! Dapat $count biji."
    fun twoPlayerWin(playerNumber: Int): String = "Pemain $playerNumber menang! Kalian main dengan seru."
    fun newSeedUnlocked(name: String): String = "Biji baru terbuka: $name"

    fun turnLabel(mode: CongklakMode, player: CongklakPlayer): String = when (mode) {
        CongklakMode.VS_HAHO -> if (player == CongklakPlayer.PLAYER_1) TURN_YOU else TURN_HAHO
        CongklakMode.TWO_PLAYER -> if (player == CongklakPlayer.PLAYER_1) TURN_P1 else TURN_P2
    }

    /** TalkBack description for an individual small hole (1-based number along player's own row). */
    fun holeAccessibilityLabel(
        mode: CongklakMode,
        owner: CongklakPlayer,
        numberOneBased: Int,
        seeds: Int
    ): String {
        val ownerLabel = when (mode) {
            CongklakMode.VS_HAHO -> if (owner == CongklakPlayer.PLAYER_1) "Lubangmu" else "Lubang Haho"
            CongklakMode.TWO_PLAYER -> if (owner == CongklakPlayer.PLAYER_1) "Lubang Pemain 1" else "Lubang Pemain 2"
        }
        return "$ownerLabel nomor $numberOneBased, $seeds biji"
    }

    /** TalkBack description for a store (lumbung). */
    fun storeAccessibilityLabel(mode: CongklakMode, owner: CongklakPlayer, seeds: Int): String {
        val ownerLabel = when (mode) {
            CongklakMode.VS_HAHO -> if (owner == CongklakPlayer.PLAYER_1) "Lumbungmu" else "Lumbung Haho"
            CongklakMode.TWO_PLAYER -> if (owner == CongklakPlayer.PLAYER_1) "Lumbung Pemain 1" else "Lumbung Pemain 2"
        }
        return "$ownerLabel, $seeds biji"
    }

    /** One concise TalkBack move summary after a turn finishes (never per seed). */
    fun moveSummaryAnnouncement(
        mode: CongklakMode,
        actor: CongklakPlayer,
        holeNumberOneBased: Int,
        seedsGained: Int,
        extraTurn: Boolean,
        capturedCount: Int,
        gameEnded: Boolean,
        nextPlayer: CongklakPlayer
    ): String {
        val actorWord = when (mode) {
            CongklakMode.VS_HAHO -> if (actor == CongklakPlayer.PLAYER_1) "Kamu" else "Haho"
            CongklakMode.TWO_PLAYER -> if (actor == CongklakPlayer.PLAYER_1) "Pemain 1" else "Pemain 2"
        }
        val gainPart = if (seedsGained > 0) " dan dapat $seedsGained biji" else ""
        val capturePart = if (capturedCount > 0) " ${capture(capturedCount)}" else ""
        val nextPart = when {
            gameEnded -> " Permainan selesai."
            extraTurn -> " $EXTRA_TURN"
            else -> " Sekarang ${turnLabel(mode, nextPlayer).replaceFirstChar { it.lowercase() }}."
        }
        return "$actorWord memilih lubang $holeNumberOneBased$gainPart.$capturePart$nextPart"
    }
}

/** Tactile 3D clay pill surface with 4dp lip and 18% navy contact shadow (zero GPU blur). */
internal fun Modifier.cgkClayPill(
    fillColor: Color,
    lipColor: Color,
    cornerRadius: Dp = 24.dp,
    lipHeight: Dp = 4.dp,
    pressedOffset: Dp = 0.dp,
    borderColor: Color = CongklakPalette.GlassRim,
    borderWidth: Dp = 1.25.dp
): Modifier = this.drawBehind {
    val rPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val lipPx = lipHeight.toPx()
    val pressPx = pressedOffset.toPx().coerceIn(0f, lipPx)
    val corner = CornerRadius(rPx, rPx)
    val bodyH = (size.height - lipPx).coerceAtLeast(1f)

    // 1. Contact shadow (#2D2A4A at 18%, no blur)
    drawRoundRect(
        color = CongklakPalette.SoftShadow,
        topLeft = Offset(0f, lipPx + 1.5.dp.toPx()),
        size = Size(size.width, bodyH),
        cornerRadius = corner
    )
    // 2. Clay lip
    if (lipPx > 0f) {
        drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, lipPx),
            size = Size(size.width, bodyH),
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
    // 4. Soft top daylight gloss band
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
    // 5. Crisp rim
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
internal fun Modifier.cgkFocusRing(cornerRadius: Dp): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (focused) {
                val outer = 3.5.dp.toPx()
                val radius = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
                drawRoundRect(
                    color = CongklakPalette.Ink,
                    topLeft = Offset(outer / 2f, outer / 2f),
                    size = Size(size.width - outer, size.height - outer),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = outer)
                )
                drawRoundRect(
                    color = CongklakPalette.CaptureGlow,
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

/** Round 48dp clay back button matching Susun Batik. */
@Composable
internal fun CgkRoundBackButton(
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDp by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = tween(if (reducedMotion) 0 else 70),
        label = "cgk_back_press"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "cgk_back_scale"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .cgkClayPill(
                fillColor = CongklakPalette.CreamSurface,
                lipColor = CongklakPalette.CardLip,
                cornerRadius = 999.dp,
                lipHeight = 4.dp,
                pressedOffset = pressDp
            )
            .cgkFocusRing(999.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = CongklakStrings.BACK_CD }
            .padding(top = pressDp, bottom = (4.dp - pressDp).coerceAtLeast(0.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = CongklakPalette.Ink,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Chunky clay pill button with 4dp lip that presses down. Main button uses minHeight = 64dp. */
@Composable
internal fun CgkPillButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    minHeight: Dp = if (primary) 64.dp else 52.dp,
    compact: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDp by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = tween(if (reducedMotion) 0 else 70),
        label = "cgk_btn_press"
    )
    val scaleX by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "cgk_btn_sx"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "cgk_btn_sy"
    )

    val fill = if (primary) CongklakPalette.ButtonYellow else CongklakPalette.ButtonCream
    val lip = if (primary) CongklakPalette.ButtonYellowLip else CongklakPalette.ButtonCreamLip

    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .cgkClayPill(
                fillColor = fill,
                lipColor = lip,
                cornerRadius = 999.dp,
                lipHeight = 4.dp,
                pressedOffset = pressDp
            )
            .cgkFocusRing(999.dp)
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
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp, Alignment.CenterHorizontally)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        }
        Text(
            text = text,
            style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge).copy(
                fontFamily = CgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = CongklakPalette.Ink,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 1 else 2,
            softWrap = !compact,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** High-contrast cream pill for title or current turn indicator. */
@Composable
internal fun CgkTitlePill(
    title: String,
    modifier: Modifier = Modifier,
    showBoat: Boolean = false,
    accentActive: Boolean = false,
    upsideDown: Boolean = false,
    bounceScale: Float = 1f,
    maxLines: Int = 1,
    compact: Boolean = false
) {
    val corner = if (maxLines > 1) 22.dp else 999.dp
    Row(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (upsideDown) 180f else 0f
                scaleX = bounceScale
                scaleY = bounceScale
            }
            .background(
                color = CongklakPalette.CreamSurface.copy(alpha = 0.94f),
                shape = if (maxLines > 1) RoundedCornerShape(corner) else CircleShape
            )
            .cgkClayPill(
                fillColor = if (accentActive) CongklakPalette.SelectedTint else CongklakPalette.CreamSurface,
                lipColor = if (accentActive) CongklakPalette.SelectedLip else CongklakPalette.CardLip,
                cornerRadius = corner,
                lipHeight = 4.dp,
                borderColor = if (accentActive) CongklakPalette.Ink else CongklakPalette.GlassRim,
                borderWidth = if (accentActive) 2.dp else 1.25.dp
            )
            .padding(bottom = 4.dp)
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp, Alignment.CenterHorizontally)
    ) {
        if (showBoat) {
            Image(
                painter = rememberPicture(R.drawable.clay_ic_boat),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 22.dp else 26.dp)
            )
        }
        Text(
            text = title,
            style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                fontFamily = CgkHeadingFont,
                fontWeight = FontWeight.Bold
            ),
            color = CongklakPalette.Ink,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
