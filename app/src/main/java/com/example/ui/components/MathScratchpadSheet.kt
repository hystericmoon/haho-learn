package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.SurfaceWhite

data class ScratchStroke(
    val color: Color,
    val points: List<Offset>
)

/**
 * Lightweight, Android 7-safe finger scratchpad ("Kertas Coret-Coret") overlay
 * so kids can work out long addition, subtraction, or multiplication right on screen.
 */
@Composable
fun MathScratchpadOverlay(
    questionPreview: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strokes = remember { mutableStateListOf<ScratchStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(InkNavy) }

    val penChoices = remember {
        listOf(
            "Biru Tua" to InkNavy,
            "Oranye" to KomoOrange,
            "Hijau" to ForestTeal
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InkNavy.copy(alpha = 0.45f))
            .padding(16.dp)
            .testTag("math_scratchpad_overlay"),
        contentAlignment = Alignment.Center
    ) {
        HahoTile(
            fillColor = CanvasCream,
            borderColor = InkNavy,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowMedium,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = InkNavy,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kertas Coret-Coret",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy
                        )
                        if (questionPreview.isNotBlank()) {
                            Text(
                                text = questionPreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPurpleMuted,
                                maxLines = 1
                            )
                        }
                    }

                    // Pen color swatches (48dp touch targets)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        penChoices.forEach { (label, color) ->
                            val isSelected = selectedColor == color
                            Box(
                                modifier = Modifier
                                    .size(HahoTokens.TouchTargetMin)
                                    .clip(CircleShape)
                                    .background(if (isSelected) PastelButter else PaperWarm)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.5.dp,
                                        color = if (isSelected) InkNavy else BorderWarm,
                                        shape = CircleShape
                                    )
                                    .clickable(role = Role.Button) { selectedColor = color }
                                    .semantics { contentDescription = "Warna pena $label" },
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

                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Batalkan goresan terakhir",
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        fillColor = PastelMint,
                        iconTint = InkNavy,
                        modifier = Modifier.testTag("scratchpad_undo")
                    )

                    HahoIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Bersihkan semua coretan",
                        onClick = {
                            strokes.clear()
                            activePoints = emptyList()
                        },
                        fillColor = PastelPeach,
                        iconTint = InkNavy,
                        modifier = Modifier.testTag("scratchpad_clear")
                    )

                    HahoIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Tutup kertas coret-coret",
                        onClick = onClose,
                        fillColor = InkNavy,
                        iconTint = SurfaceWhite,
                        modifier = Modifier.testTag("scratchpad_close")
                    )
                }

                // Warm grid notebook canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
                        .background(SurfaceWhite)
                        .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(selectedColor) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activePoints = listOf(offset)
                                    },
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
                                    onDragCancel = {
                                        activePoints = emptyList()
                                    }
                                )
                            }
                            .semantics { contentDescription = "Bidang gambar kertas coret-coret" }
                    ) {
                        // Soft lined notebook grid for aligned vertical math (bersusun)
                        val gridStep = 36.dp.toPx()
                        val lineColor = BorderWarm.copy(alpha = 0.55f)
                        var x = gridStep
                        while (x < size.width) {
                            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += gridStep
                        }
                        var y = gridStep
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += gridStep
                        }

                        fun drawStroke(color: Color, pts: List<Offset>) {
                            if (pts.isEmpty()) return
                            if (pts.size == 1) {
                                drawCircle(color = color, radius = 4.dp.toPx(), center = pts.first())
                                return
                            }
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = 4.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        strokes.forEach { s -> drawStroke(s.color, s.points) }
                        if (activePoints.isNotEmpty()) {
                            drawStroke(selectedColor, activePoints)
                        }
                    }

                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        Text(
                            text = "Tulis hitungan bersusun atau catatanmu di sini dengan jari",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPurpleMuted,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
