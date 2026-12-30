package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.SurfaceWhite

data class ScratchStroke(
    val color: Color,
    val points: List<Offset>
)

/**
 * Lightweight, Android 7-safe finger scratchpad ("Kertas Coret-Coret") overlay.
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
            .background(ClayCocoa.copy(alpha = 0.45f))
            .padding(16.dp)
            .testTag("math_scratchpad_overlay"),
        contentAlignment = Alignment.Center
    ) {
        ClayGlassCard(
            fillColor = ClayCreamCanvas,
            lipColor = ClayCardLip,
            cornerRadius = 28.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompact = maxWidth < 600.dp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isCompact) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = ClayCocoa,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kertas Coret-Coret",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (questionPreview.isNotBlank()) {
                                    Text(
                                        text = questionPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HahoIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Tutup kertas coret-coret",
                                onClick = onClose,
                                fillColor = ClayCocoa,
                                iconTint = SurfaceWhite,
                                modifier = Modifier.testTag("scratchpad_close")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            penChoices.forEach { (label, color) ->
                                val isSelected = selectedColor == color
                                Box(
                                    modifier = Modifier
                                        .size(HahoTokens.TouchTargetMin)
                                        .clayGlassSurface(
                                            fillColor = if (isSelected) ClaySunnyYellow else ClayGlassWhite,
                                            lipColor = if (isSelected) ClaySunnyLip else ClayCardLip,
                                            cornerRadius = 999.dp,
                                            lipHeight = 3.dp,
                                            tappable = true
                                        )
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { selectedColor = color }
                                        .padding(bottom = 3.dp)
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

                            Spacer(modifier = Modifier.weight(1f))

                            HahoIconButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Batalkan goresan terakhir",
                                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                                fillColor = ClayMintTint,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("scratchpad_undo")
                            )

                            HahoIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Bersihkan semua coretan",
                                onClick = {
                                    strokes.clear()
                                    activePoints = emptyList()
                                },
                                fillColor = ClayCoralTint,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("scratchpad_clear")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = ClayCocoa,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kertas Coret-Coret",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                                if (questionPreview.isNotBlank()) {
                                    Text(
                                        text = questionPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                penChoices.forEach { (label, color) ->
                                    val isSelected = selectedColor == color
                                    Box(
                                        modifier = Modifier
                                            .size(HahoTokens.TouchTargetMin)
                                            .clayGlassSurface(
                                                fillColor = if (isSelected) ClaySunnyYellow else ClayGlassWhite,
                                                lipColor = if (isSelected) ClaySunnyLip else ClayCardLip,
                                                cornerRadius = 999.dp,
                                                lipHeight = 3.dp,
                                                tappable = true
                                            )
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) { selectedColor = color }
                                            .padding(bottom = 3.dp)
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
                                fillColor = ClayMintTint,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("scratchpad_undo")
                            )

                            HahoIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Bersihkan semua coretan",
                                onClick = {
                                    strokes.clear()
                                    activePoints = emptyList()
                                },
                                fillColor = ClayCoralTint,
                                iconTint = ClayCocoa,
                                modifier = Modifier.testTag("scratchpad_clear")
                            )

                            HahoIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Tutup kertas coret-coret",
                                onClick = onClose,
                                fillColor = ClayCocoa,
                                iconTint = SurfaceWhite,
                                modifier = Modifier.testTag("scratchpad_close")
                            )
                        }
                    }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceWhite)
                        .border(2.dp, ClayCardLip, RoundedCornerShape(20.dp))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(selectedColor) {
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
                            .semantics { contentDescription = "Bidang gambar kertas coret-coret" }
                    ) {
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
                            color = InkMuted,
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
}
