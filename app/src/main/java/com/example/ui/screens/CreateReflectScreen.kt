package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CanvasPoint
import com.example.data.model.CanvasStroke
import com.example.ui.CreateReflectUiState
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperDot
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

private val PALETTE_HEX = listOf(
    0xFF2A1B4AL, // InkPurple
    0xFF3DBE7EL, // KomoGreen
    0xFFFF7A45L, // KomoOrange
    0xFFFFD84DL, // SunYellow
    0xFF8FD3FFL, // PastelSky
    0xFFFF9AA8L, // PastelPink
    0xFFC8B6FFL, // PastelLilac
    0xFFFFB38AL  // PastelPeach
)

// Spoken/read names for the swatches, in the same order as PALETTE_HEX.
private val PALETTE_NAMES = listOf(
    "Hitam", "Hijau", "Oranye", "Kuning", "Biru", "Merah muda", "Ungu", "Oranye muda"
)

private val BRUSH_SIZES = listOf(5f to "Kecil", 11f to "Sedang", 19f to "Tebal")

@Composable
fun CreateReflectScreen(
    state: CreateReflectUiState,
    onExit: () -> Unit,
    onSpeakPrompt: () -> Unit,
    onAddStroke: (CanvasStroke) -> Unit,
    onUndoStroke: () -> Unit,
    onClearCanvas: () -> Unit,
    onGoToReflect: () -> Unit,
    onBackToCanvas: () -> Unit,
    onSelectReflectionTag: (String) -> Unit,
    onUpdateReflectionNote: (String) -> Unit,
    onSaveToPortfolio: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.isReflecting && !state.isSaved) {
            onBackToCanvas()
        } else {
            onExit()
        }
    }

    if (state.isSaved) {
        CreateSavedView(
            state = state,
            onBackHome = onExit,
            modifier = modifier
        )
        return
    }

    val lesson = state.lesson ?: return

    if (state.isReflecting) {
        ReflectStepView(
            state = state,
            onBackToCanvas = onBackToCanvas,
            onSelectTag = onSelectReflectionTag,
            onUpdateNote = onUpdateReflectionNote,
            onSave = onSaveToPortfolio,
            modifier = modifier
        )
        return
    }

    var selectedColorHex by remember { mutableStateOf(PALETTE_HEX[0]) }
    var selectedBrushWidth by remember { mutableStateOf(BRUSH_SIZES[1].first) }
    var showGuide by remember { mutableStateOf(true) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val layout = hahoLayout(maxWidth, maxHeight)
    val useSplit = hahoUseSplit(layout, maxWidth)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .notebookDotBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactBar = maxWidth < 540.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onExit,
                    modifier = Modifier.testTag("create_back_button")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.title,
                        style = if (isCompactBar) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = InkPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Seni Rupa",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Dengarkan tantangan karya",
                    onClick = onSpeakPrompt,
                    fillColor = SunYellow
                )
                HahoButton(
                    text = if (isCompactBar) "Refleksi" else "Lanjut Refleksi",
                    onClick = onGoToReflect,
                    enabled = state.strokes.isNotEmpty(),
                    // Strong fill once there is a drawing: this is the next step.
                    fillColor = SunYellow,
                    textColor = InkPurple,
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = if (isCompactBar) 12.dp else 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = HahoTokens.TouchTargetMin)
                        .testTag("create_to_reflect_button")
                )
            }
        }

        val canUndo = state.strokes.isNotEmpty()
        when {
            layout == HahoLayout.TABLET_LANDSCAPE -> {
                // Left tools & brief, right drawing canvas.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DrawingToolsPane(
                        prompt = lesson.prompt,
                        steps = lesson.steps,
                        guideType = lesson.guideType,
                        showGuide = showGuide,
                        selectedColorHex = selectedColorHex,
                        selectedBrushWidth = selectedBrushWidth,
                        canUndo = canUndo,
                        onSelectColor = { selectedColorHex = it },
                        onSelectBrush = { selectedBrushWidth = it },
                        onToggleGuide = { showGuide = !showGuide },
                        onUndo = onUndoStroke,
                        onClear = onClearCanvas,
                        modifier = Modifier
                            .width(308.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                    InteractiveDrawingCanvas(
                        strokes = state.strokes,
                        activeColorHex = selectedColorHex,
                        activeWidthDp = selectedBrushWidth,
                        guideType = if (showGuide) lesson.guideType else "none",
                        onStrokeFinished = onAddStroke,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            layout == HahoLayout.TABLET_PORTRAIT -> {
                // Instructions + tools stacked above a full-width canvas.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InstructionTile(prompt = lesson.prompt, steps = lesson.steps)
                    ToolTray(
                        selectedColorHex = selectedColorHex,
                        selectedBrushWidth = selectedBrushWidth,
                        canUndo = canUndo,
                        onSelectColor = { selectedColorHex = it },
                        onSelectBrush = { selectedBrushWidth = it },
                        onUndo = onUndoStroke
                    )
                    GuideAndClearButtons(
                        guideType = lesson.guideType,
                        showGuide = showGuide,
                        canClear = canUndo,
                        onToggleGuide = { showGuide = !showGuide },
                        onClear = onClearCanvas
                    )
                    InteractiveDrawingCanvas(
                        strokes = state.strokes,
                        activeColorHex = selectedColorHex,
                        activeWidthDp = selectedBrushWidth,
                        guideType = if (showGuide) lesson.guideType else "none",
                        onStrokeFinished = onAddStroke,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
            useSplit -> {
                // Wide COMPACT (phone landscape): brief on the left, canvas + pinned tool tray on the right.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(260.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InstructionTile(prompt = lesson.prompt, steps = lesson.steps)
                        GuideAndClearButtons(
                            guideType = lesson.guideType,
                            showGuide = showGuide,
                            canClear = canUndo,
                            onToggleGuide = { showGuide = !showGuide },
                            onClear = onClearCanvas
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InteractiveDrawingCanvas(
                            strokes = state.strokes,
                            activeColorHex = selectedColorHex,
                            activeWidthDp = selectedBrushWidth,
                            guideType = if (showGuide) lesson.guideType else "none",
                            onStrokeFinished = onAddStroke,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        ToolTray(
                            selectedColorHex = selectedColorHex,
                            selectedBrushWidth = selectedBrushWidth,
                            canUndo = canUndo,
                            onSelectColor = { selectedColorHex = it },
                            onSelectBrush = { selectedBrushWidth = it },
                            onUndo = onUndoStroke
                        )
                    }
                }
            }
            else -> {
                // Phone portrait: tray pinned right above the canvas, brief scrolls underneath.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToolTray(
                        selectedColorHex = selectedColorHex,
                        selectedBrushWidth = selectedBrushWidth,
                        canUndo = canUndo,
                        onSelectColor = { selectedColorHex = it },
                        onSelectBrush = { selectedBrushWidth = it },
                        onUndo = onUndoStroke
                    )
                    InteractiveDrawingCanvas(
                        strokes = state.strokes,
                        activeColorHex = selectedColorHex,
                        activeWidthDp = selectedBrushWidth,
                        guideType = if (showGuide) lesson.guideType else "none",
                        onStrokeFinished = onAddStroke,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 130.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InstructionTile(prompt = lesson.prompt, steps = lesson.steps)
                        GuideAndClearButtons(
                            guideType = lesson.guideType,
                            showGuide = showGuide,
                            canClear = canUndo,
                            onToggleGuide = { showGuide = !showGuide },
                            onClear = onClearCanvas
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun InstructionTile(prompt: String, steps: List<String>) {
    HahoTile(
        fillColor = PastelLilac,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = InkPurple
            )
            steps.forEachIndexed { idx, step ->
                Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurple
                )
            }
        }
    }
}

@Composable
private fun ColorSwatch(idx: Int, selected: Boolean, onSelect: () -> Unit) {
    val hex = PALETTE_HEX[idx]
    val name = PALETTE_NAMES[idx]
    Box(
        modifier = Modifier
            .size(HahoTokens.TouchTargetMin)
            .clip(CircleShape)
            .background(Color(hex))
            .border(
                width = if (selected) 4.dp else 2.dp,
                color = if (selected) InkPurple else InkPurple.copy(alpha = 0.5f),
                shape = CircleShape
            )
            .clickable(onClick = onSelect)
            .testTag("color_swatch_$idx")
            .semantics {
                contentDescription = if (selected) "$name, dipilih" else name
            },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(SurfaceWhite, CircleShape)
                    .border(1.5.dp, InkPurple, CircleShape)
            )
        }
    }
}

/** Compact one-row tool tray: colours, brush size, undo. Scrolls sideways, never wraps. */
@Composable
private fun ToolTray(
    selectedColorHex: Long,
    selectedBrushWidth: Float,
    canUndo: Boolean,
    onSelectColor: (Long) -> Unit,
    onSelectBrush: (Float) -> Unit,
    onUndo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(end = HahoTokens.ShadowSmall, bottom = HahoTokens.ShadowSmall)
            .testTag("create_tool_tray"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PALETTE_HEX.forEachIndexed { idx, hex ->
            ColorSwatch(idx, selectedColorHex == hex) { onSelectColor(hex) }
        }
        Spacer(Modifier.width(4.dp))
        BRUSH_SIZES.forEach { (widthDp, label) ->
            val active = selectedBrushWidth == widthDp
            HahoTile(
                fillColor = if (active) SunYellow else SurfaceWhite,
                cornerRadius = HahoTokens.RadiusSmall,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(horizontal = 12.dp),
                onClick = { onSelectBrush(widthDp) },
                // No fixed height: HahoTile's sizeIn keeps the target at 48dp after the shadow inset.
                modifier = Modifier.semantics { contentDescription = "Kuas $label" }
            ) {
                Box(modifier = Modifier.height(HahoTokens.TouchTargetMin - 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurple,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            contentDescription = "Urungkan",
            onClick = onUndo,
            enabled = canUndo,
            fillColor = PastelSky,
            modifier = Modifier.testTag("canvas_undo_button")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideAndClearButtons(
    guideType: String,
    showGuide: Boolean,
    canClear: Boolean,
    onToggleGuide: () -> Unit,
    onClear: () -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (guideType != "none") {
            HahoButton(
                text = if (showGuide) "Sembunyikan Garis Bantu" else "Tampilkan Garis Bantu",
                onClick = onToggleGuide,
                fillColor = PastelButter,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin)
            )
        }
        HahoButton(
            text = "Bersihkan",
            onClick = onClear,
            enabled = canClear,
            fillColor = PastelPeach,
            leadingIcon = Icons.Rounded.DeleteOutline,
            shadowSize = 2.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .heightIn(min = HahoTokens.TouchTargetMin)
                .testTag("canvas_clear_button")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrawingToolsPane(
    prompt: String,
    steps: List<String>,
    guideType: String,
    showGuide: Boolean,
    selectedColorHex: Long,
    selectedBrushWidth: Float,
    canUndo: Boolean,
    onSelectColor: (Long) -> Unit,
    onSelectBrush: (Float) -> Unit,
    onToggleGuide: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HahoTile(
            fillColor = PastelLilac,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPurple
                )
                steps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurple
                    )
                }
            }
        }

        // Color Palette Card
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilihan Warna",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPurple
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PALETTE_HEX.forEachIndexed { idx, hex ->
                        ColorSwatch(idx, selectedColorHex == hex) { onSelectColor(hex) }
                    }
                }

                Text(
                    text = "Ukuran Kuas",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPurple
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BRUSH_SIZES.forEach { (widthDp, label) ->
                        val active = selectedBrushWidth == widthDp
                        HahoTile(
                            fillColor = if (active) SunYellow else SurfaceWhite,
                            cornerRadius = HahoTokens.RadiusSmall,
                            shadowSize = 2.dp,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            onClick = { onSelectBrush(widthDp) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkPurple,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (guideType != "none") {
                    HahoButton(
                        text = if (showGuide) "Sembunyikan Garis Bantu" else "Tampilkan Garis Bantu",
                        onClick = onToggleGuide,
                        fillColor = PastelButter,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HahoButton(
                        text = "Urungkan",
                        onClick = onUndo,
                        enabled = canUndo,
                        fillColor = PastelSky,
                        leadingIcon = Icons.AutoMirrored.Rounded.Undo,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("canvas_undo_button")
                    )
                    HahoButton(
                        text = "Bersihkan",
                        onClick = onClear,
                        enabled = canUndo,
                        fillColor = PastelPeach,
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("canvas_clear_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveDrawingCanvas(
    strokes: List<CanvasStroke>,
    activeColorHex: Long,
    activeWidthDp: Float,
    guideType: String,
    onStrokeFinished: (CanvasStroke) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePoints = remember { mutableStateListOf<CanvasPoint>() }
    val shape = RoundedCornerShape(HahoTokens.RadiusLarge)

    Box(
        modifier = modifier
            .background(SurfaceWhite, shape)
            .border(3.dp, InkPurple, shape)
            .clip(shape)
            .testTag("seni_drawing_canvas")
            .pointerInput(activeColorHex, activeWidthDp) {
                detectDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0 && size.height > 0) {
                            activePoints.clear()
                            activePoints.add(
                                CanvasPoint(
                                    x = (offset.x / size.width).coerceIn(0f, 1f),
                                    y = (offset.y / size.height).coerceIn(0f, 1f)
                                )
                            )
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            val pos = change.position
                            activePoints.add(
                                CanvasPoint(
                                    x = (pos.x / size.width).coerceIn(0f, 1f),
                                    y = (pos.y / size.height).coerceIn(0f, 1f)
                                )
                            )
                        }
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            onStrokeFinished(
                                CanvasStroke(
                                    colorHex = activeColorHex,
                                    widthDp = activeWidthDp,
                                    points = activePoints.toList()
                                )
                            )
                            activePoints.clear()
                        }
                    },
                    onDragCancel = {
                        activePoints.clear()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCanvasGuide(guideType)
            strokes.forEach { stroke -> drawNormalizedStroke(stroke) }
            if (activePoints.isNotEmpty()) {
                drawNormalizedStroke(
                    CanvasStroke(
                        colorHex = activeColorHex,
                        widthDp = activeWidthDp,
                        points = activePoints
                    )
                )
            }
        }
    }
}

/**
 * Reusable lightweight Canvas renderer for saved Seni Rupa portfolio thumbnails & previews.
 */
@Composable
fun ArtworkPreviewCanvas(
    strokes: List<CanvasStroke>,
    guideType: String = "none",
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(HahoTokens.RadiusMedium)
    Canvas(
        modifier = modifier
            .background(SurfaceWhite, shape)
            .border(2.5.dp, InkPurple, shape)
            .clip(shape)
    ) {
        drawCanvasGuide(guideType)
        strokes.forEach { stroke -> drawNormalizedStroke(stroke, scaleDown = 0.7f) }
    }
}

private fun DrawScope.drawCanvasGuide(guideType: String) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
    val guideColor = PaperDot.copy(alpha = 0.9f)
    when (guideType) {
        "grid" -> {
            val cols = 4
            val rows = 3
            for (c in 1 until cols) {
                val x = size.width * c / cols
                drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), 2.5f, pathEffect = dash)
            }
            for (r in 1 until rows) {
                val y = size.height * r / rows
                drawLine(guideColor, Offset(0f, y), Offset(size.width, y), 2.5f, pathEffect = dash)
            }
        }
        "symmetry" -> {
            val cx = size.width / 2f
            drawLine(PastelLilac, Offset(cx, 12f), Offset(cx, size.height - 12f), 3.5f, pathEffect = dash)
        }
        "frame" -> {
            val pad = 20.dp.toPx()
            drawRect(
                color = guideColor,
                topLeft = Offset(pad, pad),
                size = androidx.compose.ui.geometry.Size(
                    (size.width - pad * 2).coerceAtLeast(0f),
                    (size.height - pad * 2).coerceAtLeast(0f)
                ),
                style = Stroke(width = 3f, pathEffect = dash)
            )
        }
    }
}

private fun DrawScope.drawNormalizedStroke(stroke: CanvasStroke, scaleDown: Float = 1f) {
    val pts = stroke.points
    if (pts.isEmpty()) return
    val color = Color(stroke.colorHex)
    val widthPx = (stroke.widthDp * scaleDown).dp.toPx()
    if (pts.size == 1) {
        drawCircle(
            color = color,
            radius = widthPx / 2f,
            center = Offset(pts[0].x * size.width, pts[0].y * size.height)
        )
        return
    }
    val path = Path().apply {
        moveTo(pts[0].x * size.width, pts[0].y * size.height)
        for (i in 1 until pts.size) {
            lineTo(pts[i].x * size.width, pts[i].y * size.height)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReflectStepView(
    state: CreateReflectUiState,
    onBackToCanvas: () -> Unit,
    onSelectTag: (String) -> Unit,
    onUpdateNote: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lesson = state.lesson ?: return

    Column(
        modifier = modifier
            .fillMaxSize()
            .notebookDotBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali ke kanvas",
                onClick = onBackToCanvas
            )
            Text(
                text = "Refleksi Karyamu",
                style = MaterialTheme.typography.headlineMedium,
                color = InkPurple
            )
            HahoStickerBadge(text = "Seni Rupa", fillColor = PastelLilac, icon = Icons.Rounded.Palette)
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isWide = maxWidth >= 680.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    ArtworkPreviewCanvas(
                        strokes = state.strokes,
                        guideType = lesson.guideType,
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight()
                    )
                    ReflectFormPane(
                        prompts = lesson.reflectionPrompts,
                        tags = lesson.reflectionTags,
                        selectedTag = state.selectedReflectionTag,
                        note = state.reflectionNote,
                        onSelectTag = onSelectTag,
                        onUpdateNote = onUpdateNote,
                        onSave = onSave,
                        modifier = Modifier
                            .weight(0.50f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ArtworkPreviewCanvas(
                        strokes = state.strokes,
                        guideType = lesson.guideType,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    ReflectFormPane(
                        prompts = lesson.reflectionPrompts,
                        tags = lesson.reflectionTags,
                        selectedTag = state.selectedReflectionTag,
                        note = state.reflectionNote,
                        onSelectTag = onSelectTag,
                        onUpdateNote = onUpdateNote,
                        onSave = onSave,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReflectFormPane(
    prompts: List<String>,
    tags: List<String>,
    selectedTag: String,
    note: String,
    onSelectTag: (String) -> Unit,
    onUpdateNote: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(20.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KomoMascot(pose = KomoPose.WAVING, size = 64.dp, animate = false)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ceritakan tentang karyamu!",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPurple
                    )
                    prompts.forEach { p ->
                        Text(
                            text = "• $p",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPurpleMuted
                        )
                    }
                }
            }

            Text(
                text = "Bagaimana perasaanmu?",
                style = MaterialTheme.typography.titleSmall,
                color = InkPurple
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    val active = selectedTag == tag
                    HahoTile(
                        fillColor = if (active) SunYellow else PastelButter.copy(alpha = 0.4f),
                        cornerRadius = HahoTokens.RadiusPill,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        onClick = { onSelectTag(tag) }
                    ) {
                        Text(text = tag, style = MaterialTheme.typography.labelLarge, color = InkPurple)
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = onUpdateNote,
                label = { Text("Catatan singkat tentang karyamu (opsional)") },
                shape = RoundedCornerShape(HahoTokens.RadiusMedium),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = InkPurple,
                    unfocusedBorderColor = InkPurpleMuted,
                    focusedTextColor = InkPurple,
                    unfocusedTextColor = InkPurple
                ),
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflect_note_input")
            )

            HahoButton(
                text = "Simpan ke Galeri Karya",
                onClick = onSave,
                enabled = selectedTag.isNotBlank(),
                fillColor = KomoGreen,
                textColor = InkPurple,
                leadingIcon = Icons.Rounded.Check,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_portfolio_button")
            )
        }
    }
}

@Composable
private fun CreateSavedView(
    state: CreateReflectUiState,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .notebookDotBackground(ruledLines = true, showMarginRule = true)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PaperCraftBuddy(
                    buddy = PaperBuddy.CRAYON_ROCKET,
                    pose = KomoPose.CHEERING,
                    size = 114.dp,
                    animate = true
                )
                Text(
                    text = "Karyamu Sudah Tersimpan!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkPurple,
                    textAlign = TextAlign.Center
                )
                ArtworkPreviewCanvas(
                    strokes = state.strokes,
                    guideType = state.lesson?.guideType ?: "none",
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(140.dp)
                )
                HahoStickerBadge(
                    text = state.selectedReflectionTag,
                    fillColor = PastelLilac
                )
                state.earnedSticker?.let { sticker ->
                    HahoStickerBadge(
                        text = "Stiker Baru: ${sticker.title} (${sticker.album})",
                        fillColor = PastelButter,
                        icon = Icons.Rounded.AutoAwesome
                    )
                }
                Spacer(Modifier.height(4.dp))
                HahoButton(
                    text = "Kembali ke Beranda",
                    onClick = onBackHome,
                    fillColor = KomoGreen,
                    textColor = InkPurple,
                    leadingIcon = Icons.Rounded.Home,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_finish_home")
                )
            }
        }
    }
}
