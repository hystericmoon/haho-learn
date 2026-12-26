package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.SusunBatikGate
import com.example.data.SusunBatikPlayState
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.SurfaceWhite

/** Clean, crisp single-row ticket pill on a mini-game tile (zero bloom or halo). */
@Composable
internal fun PlayTicketBadge(
    state: SusunBatikPlayState,
    modifier: Modifier = Modifier,
    tag: String = "susun_batik_badge"
) {
    val text = when {
        state.inProgress -> "Lanjutkan"
        state.freePlay -> "Main bebas"
        state.tickets > 0 -> "${state.tickets} tiket"
        else -> "Belum ada tiket"
    }
    val fillColor: Color
    val borderColor: Color
    val textColor: Color
    val iconAlpha: Float
    when {
        state.inProgress || state.freePlay -> {
            fillColor = Color(0xFFDDF3E7)
            borderColor = Color(0xFF7CB898)
            textColor = ClayCocoa
            iconAlpha = 1f
        }
        state.tickets > 0 -> {
            fillColor = Color(0xFFFFF0B8)
            borderColor = Color(0xFFD8AE42)
            textColor = ClayCocoa
            iconAlpha = 1f
        }
        else -> {
            fillColor = Color(0xFFF3ECE2)
            borderColor = Color(0xFFD3C3AE)
            textColor = ClayCocoa.copy(alpha = 0.84f)
            iconAlpha = 0.65f
        }
    }
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(fillColor, shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_ticket),
            contentDescription = null,
            modifier = Modifier
                .size(15.dp)
                .alpha(iconAlpha)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 14.sp
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** One row on a lesson's finish view when that lesson earned a ticket. */
@Composable
internal fun PlayTicketEarnedRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clayGlassSurface(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 20.dp,
                lipHeight = 4.dp
            )
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("ticket_earned_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_ticket),
            contentDescription = null,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "Kamu dapat 1 tiket main!",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/** Friendly "not now" dialog shown instead of the game. [gate] is never [SusunBatikGate.OPEN]. */
@Composable
internal fun PlayGateDialog(
    gate: SusunBatikGate,
    autoRead: Boolean,
    onSpeak: (String) -> Unit,
    onPrimary: () -> Unit,
    onShowCollection: () -> Unit,
    onDismiss: () -> Unit
) {
    val limit = gate == SusunBatikGate.LIMIT_REACHED
    val title = if (limit) "Main hari ini sudah cukup" else "Belum ada tiket main"
    val text = if (limit) {
        "Besok kamu bisa main lagi."
    } else {
        "Selesaikan Misi Harian atau satu topik baru untuk dapat tiket."
    }
    LaunchedEffect(gate) {
        if (autoRead) onSpeak("$title. $text")
    }
    Dialog(onDismissRequest = onDismiss) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 26.dp,
            lipHeight = 5.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .testTag(if (limit) "ticket_limit_dialog" else "ticket_empty_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_ticket),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClayCocoa,
                    textAlign = TextAlign.Center
                )
                ClayGlassButton(
                    text = if (limit) "Oke" else "Mulai Belajar",
                    onClick = onPrimary,
                    fillColor = ClayCocoa,
                    lipColor = ClayCocoaLip,
                    textColor = SurfaceWhite,
                    height = 64.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ticket_dialog_primary")
                )
                ClayGlassButton(
                    text = "Lihat Koleksi",
                    onClick = onShowCollection,
                    fillColor = ClayCreamCanvas,
                    lipColor = ClayCardLip,
                    textColor = ClayCocoa,
                    height = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("ticket_dialog_collection")
                )
            }
        }
    }
}
