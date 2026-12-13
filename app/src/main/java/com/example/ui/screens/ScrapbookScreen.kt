package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaperStamp
import com.example.data.ScrapbookCatalog
import com.example.data.ScrapbookPlacement
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoStickerBadge
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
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
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm Pop-Up Paper-Craft Sticker Scrapbook ("Buku Stempel & Diorama").
 * Stars unlock 100%-inanimate craft stamps that kids place on paper-craft diorama scenes.
 */
@Composable
fun ScrapbookScreen(
    totalStars: Int,
    selectedSceneId: String,
    placements: List<ScrapbookPlacement>,
    onSelectScene: (String) -> Unit,
    onUpdatePlacements: (List<ScrapbookPlacement>) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val unlocked = remember(totalStars) { ScrapbookCatalog.unlockedStamps(totalStars) }
    var selectedStampId by remember(unlocked) {
        mutableStateOf(unlocked.firstOrNull()?.id ?: "perahu_origami")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("scrapbook_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    modifier = Modifier.testTag("scrapbook_back")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buku Stempel & Diorama",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy
                    )
                    Text(
                        text = "${unlocked.size}/${ScrapbookCatalog.stamps.size} stempel terbuka · Ketuk latar untuk menempel!",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurpleMuted
                    )
                }
                HahoStickerBadge(
                    text = "$totalStars Bintang",
                    fillColor = MarigoldAmber,
                    icon = Icons.Rounded.Star,
                    iconTint = InkNavy,
                    textColor = InkNavy
                )
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hapus stempel terakhir",
                    onClick = {
                        if (placements.isNotEmpty()) onUpdatePlacements(placements.dropLast(1))
                    },
                    fillColor = PastelMint,
                    iconTint = InkNavy
                )
                HahoIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Bersihkan semua stempel",
                    onClick = { onUpdatePlacements(emptyList()) },
                    fillColor = PastelPeach,
                    iconTint = InkNavy
                )
            }

            // Scene backdrop pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScrapbookCatalog.scenes.forEach { scene ->
                    val active = scene.id == selectedSceneId
                    HahoButton(
                        text = scene.title,
                        onClick = { onSelectScene(scene.id) },
                        fillColor = if (active) PeriwinkleBlue else CanvasCream,
                        textColor = if (active) SurfaceWhite else InkNavy,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Interactive Diorama Canvas (100% inanimate cut-paper art)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
                    .border(3.dp, InkNavy, RoundedCornerShape(HahoTokens.RadiusLarge))
                    .testTag("scrapbook_canvas")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedStampId, placements) {
                            detectTapGestures { tap ->
                                val fx = (tap.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                val fy = (tap.y / size.height.coerceAtLeast(1)).coerceIn(0.10f, 0.90f)
                                val updated = (placements + ScrapbookPlacement(selectedStampId, fx, fy)).takeLast(24)
                                onUpdatePlacements(updated)
                            }
                        }
                        .semantics { contentDescription = "Bidang diorama kertas. Ketuk untuk menempel stempel." }
                ) {
                    drawDioramaBackdrop(selectedSceneId, size.width, size.height)
                    placements.forEach { p ->
                        drawPaperStamp(
                            stampId = p.stampId,
                            cx = p.xFraction * size.width,
                            cy = p.yFraction * size.height,
                            r = (size.minDimension * 0.095f).coerceIn(28f, 52f)
                        )
                    }
                }
            }

            // Stamp picker tray
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScrapbookCatalog.stamps.forEach { stamp ->
                    val isUnlocked = totalStars >= stamp.requiredStars
                    val isSelected = isUnlocked && stamp.id == selectedStampId
                    StampTrayItem(
                        stamp = stamp,
                        unlocked = isUnlocked,
                        selected = isSelected,
                        onClick = { if (isUnlocked) selectedStampId = stamp.id }
                    )
                }
            }
        }
    }
}

@Composable
private fun StampTrayItem(
    stamp: PaperStamp,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        !unlocked -> PaperWarm
        selected -> SunnyYellow
        stamp.colorKey == "mint" -> PastelMint
        stamp.colorKey == "sky" -> PastelSky
        stamp.colorKey == "peach" -> PastelPeach
        stamp.colorKey == "lilac" -> PastelLilac
        else -> PastelButter
    }
    Column(
        modifier = Modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
            .background(bg)
            .border(if (selected) 3.dp else 1.5.dp, if (selected) InkNavy else BorderWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("stamp_${stamp.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (unlocked) {
            Canvas(modifier = Modifier.size(30.dp)) {
                drawPaperStamp(stamp.id, size.width / 2f, size.height / 2f, size.minDimension * 0.44f)
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Terkunci, butuh ${stamp.requiredStars} bintang",
                tint = InkPurpleMuted,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = if (unlocked) stamp.label else "${stamp.requiredStars} ★",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (unlocked) InkNavy else InkPurpleMuted
        )
    }
}

private fun DrawScope.drawDioramaBackdrop(sceneId: String, w: Float, h: Float) {
    val stroke = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (sceneId) {
        "masjid" -> {
            drawRect(CanvasCream, size = Size(w, h))
            drawRect(PastelSky.copy(alpha = 0.55f), size = Size(w, h * 0.65f))
            drawRect(PastelMint.copy(alpha = 0.65f), Offset(0f, h * 0.65f), Size(w, h * 0.35f))
            // Crisp geometric silhouette dome (inanimate architecture)
            drawArc(SurfaceWhite, 180f, 180f, true, Offset(w * 0.34f, h * 0.32f), Size(w * 0.32f, h * 0.42f))
            drawArc(InkNavy, 180f, 180f, false, Offset(w * 0.34f, h * 0.32f), Size(w * 0.32f, h * 0.42f), style = stroke)
            drawRect(SurfaceWhite, Offset(w * 0.30f, h * 0.53f), Size(w * 0.40f, h * 0.16f))
            drawRect(InkNavy, Offset(w * 0.30f, h * 0.53f), Size(w * 0.40f, h * 0.16f), style = stroke)
        }
        "pantai" -> {
            drawRect(PastelSky.copy(alpha = 0.65f), size = Size(w, h * 0.55f))
            drawRect(AquaPrimary.copy(alpha = 0.6f), Offset(0f, h * 0.55f), Size(w, h * 0.22f))
            drawRect(PastelButter, Offset(0f, h * 0.77f), Size(w, h * 0.23f))
            drawCircle(SunnyYellow, radius = h * 0.11f, center = Offset(w * 0.82f, h * 0.20f))
        }
        "perpus" -> {
            drawRect(CanvasCream, size = Size(w, h))
            drawRect(BlushPeach.copy(alpha = 0.45f), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            // Minimalist wooden bookshelf lines
            drawRoundRect(PastelPeach, Offset(w * 0.10f, h * 0.16f), Size(w * 0.80f, h * 0.54f), CornerRadius(12f, 12f))
            drawRoundRect(InkNavy, Offset(w * 0.10f, h * 0.16f), Size(w * 0.80f, h * 0.54f), CornerRadius(12f, 12f), style = stroke)
            drawLine(InkNavy, Offset(w * 0.10f, h * 0.34f), Offset(w * 0.90f, h * 0.34f), 3f)
            drawLine(InkNavy, Offset(w * 0.10f, h * 0.52f), Offset(w * 0.90f, h * 0.52f), 3f)
        }
        else -> {
            // Kebun Nusantara hills
            drawRect(PastelSky.copy(alpha = 0.5f), size = Size(w, h))
            drawCircle(SunnyYellow, radius = h * 0.10f, center = Offset(w * 0.16f, h * 0.18f))
            drawOval(ChartreuseLime.copy(alpha = 0.7f), Offset(-w * 0.1f, h * 0.56f), Size(w * 0.75f, h * 0.65f))
            drawOval(KomoGreen.copy(alpha = 0.55f), Offset(w * 0.35f, h * 0.60f), Size(w * 0.80f, h * 0.65f))
        }
    }
}

private fun DrawScope.drawPaperStamp(stampId: String, cx: Float, cy: Float, r: Float) {
    val stroke = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (stampId) {
        "perahu_origami" -> {
            val sail = Path().apply {
                moveTo(cx, cy - r * 0.85f)
                lineTo(cx + r * 0.55f, cy + r * 0.15f)
                lineTo(cx - r * 0.55f, cy + r * 0.15f)
                close()
            }
            val hull = Path().apply {
                moveTo(cx - r * 0.90f, cy + r * 0.15f)
                lineTo(cx + r * 0.90f, cy + r * 0.15f)
                lineTo(cx + r * 0.58f, cy + r * 0.68f)
                lineTo(cx - r * 0.58f, cy + r * 0.68f)
                close()
            }
            drawPath(sail, SunnyYellow); drawPath(sail, InkNavy, style = stroke)
            drawPath(hull, AquaPrimary); drawPath(hull, InkNavy, style = stroke)
        }
        "pesawat_kertas" -> {
            val p = Path().apply {
                moveTo(cx + r * 0.90f, cy - r * 0.15f)
                lineTo(cx - r * 0.80f, cy - r * 0.60f)
                lineTo(cx - r * 0.45f, cy + r * 0.55f)
                close()
            }
            drawPath(p, PastelMint); drawPath(p, InkNavy, style = stroke)
            drawLine(InkNavy, Offset(cx + r * 0.85f, cy - r * 0.15f), Offset(cx - r * 0.55f, cy + r * 0.10f), 2.5f)
        }
        "roket_krayon" -> {
            val body = Path().apply {
                moveTo(cx, cy - r * 0.90f)
                lineTo(cx + r * 0.42f, cy - r * 0.25f)
                lineTo(cx + r * 0.42f, cy + r * 0.65f)
                lineTo(cx - r * 0.42f, cy + r * 0.65f)
                lineTo(cx - r * 0.42f, cy - r * 0.25f)
                close()
            }
            drawPath(body, TerracottaCoral); drawPath(body, InkNavy, style = stroke)
            drawCircle(SurfaceWhite, r * 0.18f, Offset(cx, cy + r * 0.05f))
            drawCircle(InkNavy, r * 0.18f, Offset(cx, cy + r * 0.05f), style = stroke)
        }
        "bintang_geometri" -> {
            val p = Path()
            for (i in 0 until 10) {
                val rad = (i * 36.0 - 90.0) * PI / 180.0
                val dist = if (i % 2 == 0) r * 0.85f else r * 0.40f
                val px = cx + (cos(rad) * dist).toFloat()
                val py = cy + (sin(rad) * dist).toFloat()
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
            drawPath(p, SunnyYellow); drawPath(p, InkNavy, style = stroke)
        }
        "pohon_zaitun" -> {
            drawRect(BunkyTangerine, Offset(cx - r * 0.14f, cy + r * 0.15f), Size(r * 0.28f, r * 0.65f))
            drawCircle(KomoGreen, r * 0.58f, Offset(cx, cy - r * 0.18f))
            drawCircle(InkNavy, r * 0.58f, Offset(cx, cy - r * 0.18f), style = stroke)
        }
        "lentera_ilmu" -> {
            drawRoundRect(SunnyYellow, Offset(cx - r * 0.42f, cy - r * 0.55f), Size(r * 0.84f, r * 1.05f), CornerRadius(12f, 12f))
            drawRoundRect(InkNavy, Offset(cx - r * 0.42f, cy - r * 0.55f), Size(r * 0.84f, r * 1.05f), CornerRadius(12f, 12f), style = stroke)
            drawRect(InkNavy, Offset(cx - r * 0.30f, cy - r * 0.72f), Size(r * 0.60f, r * 0.18f))
            drawRect(InkNavy, Offset(cx - r * 0.30f, cy + r * 0.50f), Size(r * 0.60f, r * 0.16f))
        }
        "masjid_kertas" -> {
            drawArc(AquaSeafoam, 180f, 180f, true, Offset(cx - r * 0.55f, cy - r * 0.65f), Size(r * 1.10f, r * 0.90f))
            drawArc(InkNavy, 180f, 180f, false, Offset(cx - r * 0.55f, cy - r * 0.65f), Size(r * 1.10f, r * 0.90f), style = stroke)
            drawRect(SurfaceWhite, Offset(cx - r * 0.65f, cy - r * 0.20f), Size(r * 1.30f, r * 0.80f))
            drawRect(InkNavy, Offset(cx - r * 0.65f, cy - r * 0.20f), Size(r * 1.30f, r * 0.80f), style = stroke)
        }
        "gunung_biru" -> {
            val m = Path().apply {
                moveTo(cx, cy - r * 0.78f)
                lineTo(cx + r * 0.88f, cy + r * 0.68f)
                lineTo(cx - r * 0.88f, cy + r * 0.68f)
                close()
            }
            drawPath(m, PeriwinkleBlue); drawPath(m, InkNavy, style = stroke)
        }
        "kitab_terbuka" -> {
            drawRoundRect(PastelLilac, Offset(cx - r * 0.78f, cy - r * 0.48f), Size(r * 0.76f, r * 0.96f), CornerRadius(6f, 6f))
            drawRoundRect(PastelSky, Offset(cx + r * 0.02f, cy - r * 0.48f), Size(r * 0.76f, r * 0.96f), CornerRadius(6f, 6f))
            drawRoundRect(InkNavy, Offset(cx - r * 0.78f, cy - r * 0.48f), Size(r * 1.56f, r * 0.96f), CornerRadius(6f, 6f), style = stroke)
            drawLine(InkNavy, Offset(cx, cy - r * 0.48f), Offset(cx, cy + r * 0.48f), 2.5f)
        }
        "awan_kertas" -> {
            drawCircle(SurfaceWhite, r * 0.42f, Offset(cx - r * 0.36f, cy + r * 0.08f))
            drawCircle(SurfaceWhite, r * 0.50f, Offset(cx, cy - r * 0.10f))
            drawCircle(SurfaceWhite, r * 0.40f, Offset(cx + r * 0.38f, cy + r * 0.08f))
            drawRoundRect(SurfaceWhite, Offset(cx - r * 0.62f, cy + r * 0.06f), Size(r * 1.24f, r * 0.42f), CornerRadius(12f, 12f))
        }
        else -> {
            // Pena Ilmu / Keranjang Kurma crisp craft emblem
            drawRoundRect(MarigoldAmber, Offset(cx - r * 0.55f, cy - r * 0.55f), Size(r * 1.10f, r * 1.10f), CornerRadius(14f, 14f))
            drawRoundRect(InkNavy, Offset(cx - r * 0.55f, cy - r * 0.55f), Size(r * 1.10f, r * 1.10f), CornerRadius(14f, 14f), style = stroke)
            drawCircle(ForestTeal, r * 0.26f, Offset(cx, cy))
        }
    }
}
