package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.components.PlayTicketEarnedRow
import com.example.ui.CreateReflectUiState
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.isPhoneLandscape
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.PaperDot
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.SurfaceWhite

private val PALETTE_HEX = listOf(
    0xFF2D2A4AL, // ClayCocoa
    0xFF3DBE7EL, // KomoGreen
    0xFFFF7A45L, // KomoOrange
    0xFFFFD84DL, // SunYellow
    0xFF72C4FFL, // ClaySkyBlue
    0xFFFF8BA7L, // ClayCoralPink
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
    var showStepsDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val useSplit = hahoUseSplit(layout, maxWidth)
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val isPhonePortrait = layout == HahoLayout.COMPACT && !useSplit
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ClayCreamCanvas)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (phoneLandscape) 12.dp else 18.dp, vertical = if (phoneLandscape) 6.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 6.dp else 10.dp)
        ) {
            // Top Bar
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompactBar = maxWidth < 540.dp
                if (isPhonePortrait) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                onClick = onExit,
                                fillColor = ClayGlassWhite,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("create_back_button")
                            )
                            Spacer(Modifier.weight(1f))
                            if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                                HahoIconButton(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Dengarkan tantangan karya",
                                    onClick = onSpeakPrompt,
                                    fillColor = ClaySunnyYellow,
                                    iconTint = ClayCocoa
                                )
                            }
                            HahoIconButton(
                                icon = Icons.Rounded.Lightbulb,
                                contentDescription = "Lihat langkah karya",
                                onClick = { showStepsDialog = true },
                                fillColor = ClayLavenderTint,
                                iconTint = ClayCocoa
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            Text(
                                text = "Seni Rupa",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPurpleMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HahoIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onExit,
                            fillColor = ClayGlassWhite,
                            iconTint = ClayCocoa,
                            modifier = Modifier.testTag("create_back_button")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.title,
                                style = (if (isCompactBar) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                    .copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                maxLines = 2,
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
                        if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Dengarkan tantangan karya",
                                onClick = onSpeakPrompt,
                                fillColor = ClaySunnyYellow,
                                iconTint = ClayCocoa
                            )
                        }
                        ClayGlassButton(
                            text = if (isCompactBar) "Refleksi" else "Lanjut Refleksi",
                            onClick = onGoToReflect,
                            enabled = state.strokes.isNotEmpty(),
                            fillColor = ClaySunnyYellow,
                            lipColor = ClaySunnyLip,
                            textColor = ClayCocoa,
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            height = 48.dp,
                            modifier = Modifier.testTag("create_to_reflect_button")
                        )
                    }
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
                                .width(312.dp)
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
                    val compactSide = phoneLandscape
                    // Wide COMPACT (phone landscape): compact brief on left, generous canvas + pinned tool tray on right.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(if (compactSide) 10.dp else 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(if (compactSide) 212.dp else 260.dp)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(if (compactSide) 6.dp else 10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                InstructionTile(
                                    prompt = lesson.prompt,
                                    steps = lesson.steps,
                                    compact = compactSide
                                )
                            }
                            GuideAndClearButtons(
                                guideType = lesson.guideType,
                                showGuide = showGuide,
                                canClear = canUndo,
                                compact = compactSide,
                                onToggleGuide = { showGuide = !showGuide },
                                onClear = onClearCanvas
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                compact = compactSide,
                                onSelectColor = { selectedColorHex = it },
                                onSelectBrush = { selectedBrushWidth = it },
                                onUndo = onUndoStroke
                            )
                        }
                    }
                }
                else -> {
                    // Phone portrait: guide/clear right above canvas; color picker + Refleksi stacked at bottom.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                        ToolTray(
                            selectedColorHex = selectedColorHex,
                            selectedBrushWidth = selectedBrushWidth,
                            canUndo = canUndo,
                            onSelectColor = { selectedColorHex = it },
                            onSelectBrush = { selectedBrushWidth = it },
                            onUndo = onUndoStroke
                        )
                        ClayGlassButton(
                            text = "Refleksi",
                            onClick = onGoToReflect,
                            enabled = state.strokes.isNotEmpty(),
                            fillColor = ClaySunnyYellow,
                            lipColor = ClaySunnyLip,
                            textColor = ClayCocoa,
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            height = 54.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_to_reflect_button")
                        )
                    }
                }
            }
        }

        if (showStepsDialog) {
            val stepsText = buildString {
                append(lesson.prompt)
                lesson.steps.forEachIndexed { idx, step ->
                    append("\n${idx + 1}. $step")
                }
            }
            com.example.ui.components.KomoHintDialog(
                title = "Langkah Karya",
                hint = stepsText,
                onDismiss = { showStepsDialog = false }
            )
        }
    }
}

@Composable
private fun InstructionTile(
    prompt: String,
    steps: List<String>,
    compact: Boolean = false
) {
    ClayGlassCard(
        fillColor = ClayLavenderTint,
        lipColor = ClayLavenderTintLip,
        cornerRadius = if (compact) 18.dp else 22.dp,
        lipHeight = if (compact) 3.dp else 4.dp,
        contentPadding = PaddingValues(if (compact) 10.dp else 14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
            Text(
                text = prompt,
                style = (if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
                    .copy(fontWeight = FontWeight.Bold),
                color = ClayCocoa
            )
            steps.forEachIndexed { idx, step ->
                Text(
                    text = "${idx + 1}. $step",
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                    color = ClayCocoa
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
                width = if (selected) 3.5.dp else 2.dp,
                color = if (selected) ClayCocoa else ClayGlassRim,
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
                    .size(13.dp)
                    .background(SurfaceWhite, CircleShape)
                    .border(1.5.dp, ClayCocoa, CircleShape)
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
    compact: Boolean = false,
    onSelectColor: (Long) -> Unit,
    onSelectBrush: (Float) -> Unit,
    onUndo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag("create_tool_tray"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)
    ) {
        PALETTE_HEX.forEachIndexed { idx, hex ->
            ColorSwatch(idx, selectedColorHex == hex) { onSelectColor(hex) }
        }
        Spacer(Modifier.width(if (compact) 2.dp else 4.dp))
        BRUSH_SIZES.forEach { (widthDp, label) ->
            val active = selectedBrushWidth == widthDp
            ClayGlassCard(
                fillColor = if (active) ClaySunnyYellow else ClayGlassWhite,
                lipColor = if (active) ClaySunnyLip else ClayCardLip,
                cornerRadius = 16.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(
                    horizontal = if (compact) 9.dp else 14.dp,
                    vertical = if (compact) 8.dp else 10.dp
                ),
                onClick = { onSelectBrush(widthDp) },
                modifier = Modifier
                    .widthIn(min = HahoTokens.TouchTargetMin)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .semantics { contentDescription = "Kuas $label" }
            ) {
                Box(modifier = Modifier.heightIn(min = 24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.width(if (compact) 2.dp else 4.dp))
        HahoIconButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            contentDescription = "Urungkan",
            onClick = onUndo,
            enabled = canUndo,
            fillColor = ClaySkyTint,
            iconTint = ClayCocoa,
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
    compact: Boolean = false,
    onToggleGuide: () -> Unit,
    onClear: () -> Unit
) {
    if (compact) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (guideType != "none") {
                ClayGlassButton(
                    text = if (showGuide) "Garis ✓" else "Garis",
                    onClick = onToggleGuide,
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    textColor = ClayCocoa,
                    height = 48.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.92f)
                        .semantics {
                            contentDescription = if (showGuide) "Sembunyikan Garis Bantu" else "Tampilkan Garis Bantu"
                        }
                )
            }
            ClayGlassButton(
                text = "Hapus",
                onClick = onClear,
                enabled = canClear,
                fillColor = ClayCoralTint,
                lipColor = ClayCoralTintLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.DeleteOutline,
                height = 48.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1.08f)
                    .testTag("canvas_clear_button")
            )
        }
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (guideType != "none") {
            ClayGlassButton(
                text = if (showGuide) "Sembunyikan Garis Bantu" else "Tampilkan Garis Bantu",
                onClick = onToggleGuide,
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                textColor = ClayCocoa,
                height = 48.dp
            )
        }
        ClayGlassButton(
            text = "Bersihkan",
            onClick = onClear,
            enabled = canClear,
            fillColor = ClayCoralTint,
            lipColor = ClayCoralTintLip,
            textColor = ClayCocoa,
            leadingIcon = Icons.Rounded.DeleteOutline,
            height = 48.dp,
            modifier = Modifier.testTag("canvas_clear_button")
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
        InstructionTile(prompt = prompt, steps = steps)

        // Color Palette Card
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 24.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilihan Warna",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BRUSH_SIZES.forEach { (widthDp, label) ->
                        val active = selectedBrushWidth == widthDp
                        ClayGlassCard(
                            fillColor = if (active) ClaySunnyYellow else SurfaceWhite,
                            lipColor = if (active) ClaySunnyLip else ClayCardLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(vertical = 10.dp),
                            onClick = { onSelectBrush(widthDp) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = HahoTokens.TouchTargetMin)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ClayCocoa,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (guideType != "none") {
                    ClayGlassButton(
                        text = if (showGuide) "Sembunyikan Garis Bantu" else "Tampilkan Garis Bantu",
                        onClick = onToggleGuide,
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayGlassButton(
                        text = "Batal",
                        onClick = onUndo,
                        enabled = canUndo,
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.AutoMirrored.Rounded.Undo,
                        height = 48.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("canvas_undo_button")
                    )
                    ClayGlassButton(
                        text = "Hapus",
                        onClick = onClear,
                        enabled = canUndo,
                        fillColor = ClayCoralTint,
                        lipColor = ClayCoralTintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        height = 48.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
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
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .background(SurfaceWhite, shape)
            .border(2.5.dp, ClayCardLip, shape)
            .clip(shape)
            .testTag("seni_drawing_canvas")
            .pointerInput(activeColorHex, activeWidthDp) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (size.width <= 0 || size.height <= 0) return@awaitEachGesture
                    down.consume()
                    activePoints.clear()
                    activePoints.add(
                        CanvasPoint(
                            x = (down.position.x / size.width).coerceIn(0f, 1f),
                            y = (down.position.y / size.height).coerceIn(0f, 1f)
                        )
                    )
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
                            activePoints.add(
                                CanvasPoint(
                                    x = (change.position.x / size.width).coerceIn(0f, 1f),
                                    y = (change.position.y / size.height).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                    if (!cancelled && activePoints.isNotEmpty()) {
                        onStrokeFinished(
                            CanvasStroke(
                                colorHex = activeColorHex,
                                widthDp = activeWidthDp,
                                points = activePoints.toList()
                            )
                        )
                    }
                    activePoints.clear()
                }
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
    val shape = RoundedCornerShape(20.dp)
    Canvas(
        modifier = modifier
            .background(SurfaceWhite, shape)
            .border(2.dp, ClayCardLip, shape)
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
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali ke kanvas",
                onClick = onBackToCanvas,
                fillColor = ClayGlassWhite,
                iconTint = ClayCocoa
            )
            Text(
                text = "Refleksi Karyamu",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                modifier = Modifier.weight(1f)
            )
            ClayGlassPill(
                text = "Seni Rupa",
                fillColor = ClayLavenderTint,
                lipColor = ClayLavenderTintLip,
                textColor = ClayCocoa,
                icon = Icons.Rounded.Palette,
                iconTint = ClayCocoa
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isWide = maxWidth >= 680.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 26.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(20.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.clay_buddy_komo),
                    contentDescription = "Sahabat Komo bertanya tentang karyamu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(60.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ceritakan tentang karyamu!",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    val active = selectedTag == tag
                    ClayGlassCard(
                        fillColor = if (active) ClaySunnyYellow else ClaySunnyTint,
                        lipColor = if (active) ClaySunnyLip else ClaySunnyTintLip,
                        cornerRadius = 999.dp,
                        lipHeight = 3.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        onClick = { onSelectTag(tag) },
                        modifier = Modifier.heightIn(min = HahoTokens.TouchTargetMin)
                    ) {
                        Box(modifier = Modifier.heightIn(min = 24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ClayCocoa
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = onUpdateNote,
                label = { Text("Catatan singkat tentang karyamu (opsional)") },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ClayCocoa,
                    unfocusedBorderColor = ClayCardLip,
                    focusedTextColor = ClayCocoa,
                    unfocusedTextColor = ClayCocoa,
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite
                ),
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflect_note_input")
            )

            ClayGlassButton(
                text = "Simpan ke Galeri Karya",
                onClick = onSave,
                enabled = selectedTag.isNotBlank(),
                fillColor = ClayMintGreen,
                lipColor = ClayMintLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.Check,
                height = 56.dp,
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
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 28.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.clay_buddy_sedotan),
                    contentDescription = "Sahabat Sedotan merayakan karyamu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(112.dp)
                )
                Text(
                    text = "Karyamu Sudah Tersimpan!",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center
                )
                ArtworkPreviewCanvas(
                    strokes = state.strokes,
                    guideType = state.lesson?.guideType ?: "none",
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(140.dp)
                )
                ClayGlassPill(
                    text = state.selectedReflectionTag,
                    fillColor = ClayLavenderTint,
                    lipColor = ClayLavenderTintLip,
                    textColor = ClayCocoa
                )
                if (state.earnedTicket) PlayTicketEarnedRow()
                state.earnedSticker?.let { sticker ->
                    ClayGlassPill(
                        text = "Stiker Baru: ${sticker.title} (${sticker.album})",
                        fillColor = ClaySunnyTint,
                        lipColor = ClaySunnyTintLip,
                        textColor = ClayCocoa,
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = ClayCocoa
                    )
                }
                Spacer(Modifier.height(4.dp))
                ClayGlassButton(
                    text = "Kembali ke Beranda",
                    onClick = onBackHome,
                    fillColor = ClayMintGreen,
                    lipColor = ClayMintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Home,
                    height = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_finish_home")
                )
            }
        }
    }
}
