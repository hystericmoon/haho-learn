package com.example.ui.screens

import com.example.ui.components.isScreenTooShortForText
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.FitText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TracingCatalog
import com.example.data.TracingCategory
import com.example.data.TracingCharacter
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoIconButton
import com.example.ui.components.ScratchStroke
import com.example.ui.components.ScriptText
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.isPhoneLandscape
import com.example.ui.components.rememberPicture
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

/**
 * Finger Tracing Pad ("Menulis & Hijaiyah") in playful 3D Clay + Glass style.
 */
/** The drawing area when the whole page scrolls because of large text. */
private val LargeTextCanvasHeight = 420.dp

@OptIn(ExperimentalLayoutApi::class)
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("tracing_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)

        val categoryPillsRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp, vertical = if (phoneLandscape) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 8.dp else 10.dp)
            ) {
                TracingCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    ClayGlassCard(
                        fillColor = if (active) ClayCocoa else ClayGlassWhite,
                        lipColor = if (active) ClayCocoaLip else ClayCardLip,
                        cornerRadius = 999.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(
                            horizontal = if (phoneLandscape) 12.dp else 16.dp,
                            vertical = if (phoneLandscape) 8.dp else 10.dp
                        ),
                        onClick = { selectedCategory = cat },
                        modifier = Modifier
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .testTag("tracing_cat_${cat.id}")
                    ) {
                        FitText(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (active) SurfaceWhite else ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        val guidanceCard: @Composable () -> Unit = {
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = 20.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (phoneLandscape) 7.dp else 9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayGlassPill(
                        text = currentChar.name,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa
                    )
                    Text(
                        text = currentChar.hint,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ClayCocoa,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val toolsRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 8.dp)
                ) {
                    penChoices.forEach { (label, color) ->
                        val picked = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(HahoTokens.TouchTargetMin)
                                .clayGlassSurface(
                                    fillColor = if (picked) ClaySunnyYellow else ClayGlassWhite,
                                    lipColor = if (picked) ClaySunnyLip else ClayCardLip,
                                    cornerRadius = 999.dp,
                                    lipHeight = 3.dp,
                                    tappable = true
                                )
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { selectedColor = color }
                                .padding(bottom = 3.dp)
                                .semantics { contentDescription = "Warna krayon $label" },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(color, CircleShape)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 8.dp)
                ) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Batalkan goresan",
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        fillColor = ClayMintTint,
                        iconTint = ClayCocoa,
                        enabled = strokes.isNotEmpty()
                    )
                    HahoIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus semua goresan",
                        onClick = {
                            strokes.clear()
                            activePoints = emptyList()
                        },
                        fillColor = ClayCoralTint,
                        iconTint = ClayCocoa,
                        enabled = strokes.isNotEmpty()
                    )
                }
            }
        }

        val tracingCanvasCard: @Composable (Modifier) -> Unit = { canvasModifier ->
            ClayGlassCard(
                fillColor = SurfaceWhite,
                lipColor = ClayCardLip,
                cornerRadius = 26.dp,
                lipHeight = 6.dp,
                contentPadding = PaddingValues(0.dp),
                showGlossStripe = false,
                modifier = canvasModifier.testTag("tracing_canvas")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dashed = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                        val midY = size.height * 0.5f
                        val topY = size.height * 0.22f
                        val botY = size.height * 0.78f
                        drawLine(BorderWarm, Offset(24f, topY), Offset(size.width - 24f, topY), strokeWidth = 2f)
                        drawLine(
                            PeriwinkleBlue.copy(alpha = 0.40f),
                            Offset(24f, midY),
                            Offset(size.width - 24f, midY),
                            strokeWidth = 2f,
                            pathEffect = dashed
                        )
                        drawLine(BorderWarm, Offset(24f, botY), Offset(size.width - 24f, botY), strokeWidth = 2.5f)
                    }

                    val glyphSize = when {
                        phoneLandscape && currentChar.isArabic -> 132.sp
                        phoneLandscape -> 124.sp
                        currentChar.isArabic -> 168.sp
                        else -> 160.sp
                    }
                    ScriptText(
                        text = currentChar.glyph,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = glyphSize,
                            lineHeight = (glyphSize.value * 1.18f).sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = InkMuted.copy(alpha = 0.22f)
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(currentChar.id, selectedColor) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    var pts = listOf(down.position)
                                    activePoints = pts
                                    var cancelled = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null) {
                                            cancelled = true
                                            break
                                        }
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        if (change.positionChanged()) {
                                            change.consume()
                                            pts = pts + change.position
                                            activePoints = pts
                                        }
                                    }
                                    if (!cancelled && pts.isNotEmpty()) {
                                        strokes.add(ScratchStroke(selectedColor, pts))
                                    }
                                    activePoints = emptyList()
                                }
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

                    // Star goal pill
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clayGlassSurface(
                                fillColor = ClaySunnyTint,
                                lipColor = ClaySunnyTintLip,
                                cornerRadius = 999.dp,
                                lipHeight = 2.dp
                            )
                            .padding(bottom = 2.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = rememberPicture(id = R.drawable.clay_ic_star),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$starsStep/3 huruf → +1 ★",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                    }

                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        ClayGlassPill(
                            text = "Tebalkan huruf bayangan dengan jarimu!",
                            fillColor = ClayCreamCanvas,
                            lipColor = ClayCardLip,
                            textColor = InkMuted,
                            maxLines = 2,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(if (phoneLandscape) 8.dp else 12.dp)
                        )
                    }
                }
            }
        }

        val bottomNavRow: @Composable () -> Unit = {
            val navBtnSize = if (phoneLandscape) 48.dp else 56.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Huruf sebelumnya",
                    onClick = { currentIdx = if (currentIdx > 0) currentIdx - 1 else items.lastIndex },
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    size = navBtnSize
                )
                ClayGlassButton(
                    text = if (strokes.isNotEmpty()) "Selesai & Lanjut" else "Huruf Berikutnya",
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            practicedCount++
                            if (practicedCount % 3 == 0) onTraceCompleted()
                        }
                        currentIdx = (currentIdx + 1) % items.size
                    },
                    fillColor = if (strokes.isNotEmpty()) ClayMintGreen else ClayCocoa,
                    lipColor = if (strokes.isNotEmpty()) ClayMintLip else ClayCocoaLip,
                    textColor = if (strokes.isNotEmpty()) ClayCocoa else SurfaceWhite,
                    leadingIcon = if (strokes.isNotEmpty()) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    height = navBtnSize,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tracing_next_btn")
                )
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = if (phoneLandscape) 960.dp else 860.dp)
                .fillMaxSize()
                .padding(horizontal = if (phoneLandscape) 14.dp else 16.dp, vertical = if (phoneLandscape) 6.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 10.dp)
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
                    fillColor = ClayGlassWhite,
                    iconTint = ClayCocoa,
                    modifier = Modifier.testTag("tracing_back")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Menulis & Hijaiyah",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "${currentIdx + 1}/${items.size} · ${currentChar.name}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkMuted,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    ClayGlassProgressBar(
                        progress = (currentIdx + 1).toFloat() / items.size.coerceAtLeast(1),
                        fillColor = ClaySkyBlue,
                        height = 10.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Dengarkan bunyi huruf",
                        onClick = { onSpeakCharacter(currentChar) },
                        fillColor = ClaySunnyYellow,
                        iconTint = ClayCocoa
                    )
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
                            .weight(0.42f)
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
                            categoryPillsRow()
                            guidanceCard()
                            toolsRow()
                        }
                        bottomNavRow()
                    }
                    tracingCanvasCard(
                        Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .heightIn(min = 180.dp)
                    )
                }
            } else if (isScreenTooShortForText(500.dp)) {
                // Large text: the words take their room and the drawing area keeps a usable size.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categoryPillsRow()
                    guidanceCard()
                    toolsRow()
                    tracingCanvasCard(Modifier.fillMaxWidth().height(LargeTextCanvasHeight))
                }
                bottomNavRow()
            } else {
                categoryPillsRow()
                guidanceCard()
                toolsRow()
                tracingCanvasCard(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .heightIn(min = 220.dp)
                )
                bottomNavRow()
            }
        }
    }
}
