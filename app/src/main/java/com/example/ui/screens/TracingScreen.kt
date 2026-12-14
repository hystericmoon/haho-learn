package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TracingCatalog
import com.example.data.TracingCategory
import com.example.data.TracingCharacter
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.ScratchStroke
import com.example.ui.components.ScriptText
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

/**
 * Finger Tracing Pad ("Menulis & Hijaiyah") on warm ruled notebook paper.
 * Kids trace Latin letters, numbers 0-9, and Arabic Hijaiyah glyphs over a crisp guide,
 * pick crayon colors, and earn a bonus star every 3 completed letters.
 */
@Composable
fun TracingScreen(
    initialCategory: TracingCategory = TracingCategory.LETTERS,
    onExit: () -> Unit,
    onSpeakCharacter: (TracingCharacter) -> Unit,
    onTraceCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val items = remember(selectedCategory) { TracingCatalog.itemsFor(selectedCategory) }
    var currentIdx by remember(selectedCategory) { mutableIntStateOf(0) }
    val currentChar = items[currentIdx.coerceIn(0, items.lastIndex)]

    val strokes = remember(currentChar.id) { mutableStateListOf<ScratchStroke>() }
    var activePoints by remember(currentChar.id) { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(InkNavy) }
    var practicedCount by remember(selectedCategory) { mutableIntStateOf(0) }
    val starsStep = practicedCount % 3

    val penChoices = remember {
        listOf(
            "Biru Tua" to InkNavy,
            "Merah Bata" to TerracottaCoral,
            "Oranye" to KomoOrange,
            "Hijau" to ForestTeal
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasCream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("tracing_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    contentDescription = "Kembali ke Studio",
                    onClick = onExit,
                    fillColor = InkBlack,
                    iconTint = SurfaceWhite,
                    modifier = Modifier.testTag("tracing_back")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Menulis & Hijaiyah",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HahoProgressBar(
                        progress = (currentIdx + 1).toFloat() / items.size.coerceAtLeast(1),
                        fillColor = AquaPrimary,
                        trackColor = SurfaceWhite,
                        height = 10.dp,
                        label = "${currentIdx + 1}/${items.size} · ${currentChar.name}"
                    )
                }
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Dengarkan bunyi huruf",
                    onClick = { onSpeakCharacter(currentChar) },
                    fillColor = MarigoldAmber,
                    iconTint = InkNavy
                )
            }

            // Category selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TracingCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    HahoButton(
                        text = cat.label,
                        onClick = { selectedCategory = cat },
                        fillColor = if (active) InkNavy else SurfaceWhite,
                        textColor = if (active) SurfaceWhite else InkNavy,
                        shadowSize = if (active) 0.dp else HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("tracing_cat_${cat.id}")
                    )
                }
            }

            // Dedicated guidance strip (never squeezed by buttons!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                    .background(SurfaceWhite)
                    .border(1.5.dp, BorderWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HahoStickerBadge(text = currentChar.name, fillColor = SunnyYellow, textColor = InkNavy)
                Text(
                    text = currentChar.hint,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = InkNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Dedicated Crayon & Canvas Tools Row + 3-letter Star Goal
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    penChoices.forEach { (label, color) ->
                        val picked = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(HahoTokens.TouchTargetMin)
                                .clip(CircleShape)
                                .background(if (picked) SunnyYellow else SurfaceWhite)
                                .border(if (picked) 2.5.dp else 1.5.dp, if (picked) InkNavy else BorderWarm, CircleShape)
                                .clickable(role = Role.Button) { selectedColor = color }
                                .semantics { contentDescription = "Warna krayon $label" },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(22.dp).background(color, CircleShape))
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Batalkan goresan",
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        fillColor = PastelMint,
                        iconTint = InkNavy,
                        enabled = strokes.isNotEmpty()
                    )
                    HahoIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus semua goresan",
                        onClick = {
                            strokes.clear()
                            activePoints = emptyList()
                        },
                        fillColor = PastelPeach,
                        iconTint = InkNavy,
                        enabled = strokes.isNotEmpty()
                    )
                }
            }

            // Generous Tracing Notebook Pad (always gets full remaining height!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .heightIn(min = 220.dp)
                    .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
                    .background(SurfaceWhite)
                    .border(2.5.dp, InkNavy, RoundedCornerShape(HahoTokens.RadiusLarge))
                    .testTag("tracing_canvas"),
                contentAlignment = Alignment.Center
            ) {
                // Ruled writing lines behind ghost character
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dashed = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    val midY = size.height * 0.5f
                    val topY = size.height * 0.22f
                    val botY = size.height * 0.78f
                    drawLine(BorderWarm, Offset(24f, topY), Offset(size.width - 24f, topY), strokeWidth = 2f)
                    drawLine(PeriwinkleBlue.copy(alpha = 0.40f), Offset(24f, midY), Offset(size.width - 24f, midY), strokeWidth = 2f, pathEffect = dashed)
                    drawLine(BorderWarm, Offset(24f, botY), Offset(size.width - 24f, botY), strokeWidth = 2.5f)
                }

                // Giant ghost guide glyph
                ScriptText(
                    text = currentChar.glyph,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (currentChar.isArabic) 168.sp else 160.sp,
                        lineHeight = 192.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = InkPurpleMuted.copy(alpha = 0.22f)
                )

                // Active finger-drawing layer
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentChar.id, selectedColor) {
                            detectDragGestures(
                                onDragStart = { offset -> activePoints = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(ScratchStroke(selectedColor, activePoints))
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                        .semantics { contentDescription = "Bidang tebalkan huruf ${currentChar.name}" }
                ) {
                    fun drawPath(color: Color, pts: List<Offset>) {
                        if (pts.isEmpty()) return
                        if (pts.size == 1) {
                            drawCircle(color, radius = 7.dp.toPx(), center = pts.first())
                            return
                        }
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    strokes.forEach { drawPath(it.color, it.points) }
                    if (activePoints.isNotEmpty()) drawPath(selectedColor, activePoints)
                }

                // Subtle top-right star goal chip (3 traced letters = 1 bonus star!)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .background(PaperWarm, CircleShape)
                        .border(1.dp, BorderWarm, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MarigoldAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$starsStep/3 huruf → +1 ★",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy
                    )
                }

                // Friendly prompt pill when canvas is empty
                if (strokes.isEmpty() && activePoints.isEmpty()) {
                    Text(
                        text = "Tebalkan huruf bayangan dengan jarimu!",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .background(CanvasCream.copy(alpha = 0.92f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom navigation: crisp circular back button + big primary CTA (zero mangled labels!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Huruf sebelumnya",
                    onClick = { currentIdx = if (currentIdx > 0) currentIdx - 1 else items.lastIndex },
                    fillColor = SurfaceWhite,
                    iconTint = InkNavy,
                    size = 56.dp
                )
                HahoButton(
                    text = if (strokes.isNotEmpty()) "Selesai & Lanjut" else "Huruf Berikutnya",
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            practicedCount++
                            if (practicedCount % 3 == 0) onTraceCompleted()
                        }
                        currentIdx = (currentIdx + 1) % items.size
                    },
                    fillColor = if (strokes.isNotEmpty()) KomoGreen else InkBlack,
                    textColor = SurfaceWhite,
                    leadingIcon = if (strokes.isNotEmpty()) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("tracing_next_btn")
                )
            }
        }
    }
}
