package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.voice.VoicePackManager
import com.example.data.voice.VoicePackPlanner
import com.example.data.voice.VoicePackState
import com.example.ui.theme.BorderCool
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SurfaceWhite

private fun mbText(bytes: Long?): String =
    if (bytes == null || bytes <= 0L) "" else "${VoicePackPlanner.megabytes(bytes)} MB"

internal fun voiceStatusText(state: VoicePackState): String = when (state) {
    is VoicePackState.Missing -> "Belum diunduh" + mbText(state.bytes).let { if (it.isEmpty()) "" else " • $it" }
    is VoicePackState.Downloading -> "Mengunduh ${state.percent}%"
    is VoicePackState.Ready -> "Siap"
    is VoicePackState.UpdateAvailable -> "Ada pembaruan" + mbText(state.bytes).let { if (it.isEmpty()) "" else " • $it" }
    is VoicePackState.Error -> state.message
}

/** Parent area row "Suara pelajaran". Talks to [VoicePackManager] directly. */
@Composable
fun VoicePackCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val manager = remember(context) { VoicePackManager.get(context) }
    val state by manager.state.collectAsState()
    var askMobileData by remember { mutableStateOf(false) }

    LaunchedEffect(manager) { manager.refresh() }

    val start: () -> Unit = {
        if (manager.isMetered()) askMobileData = true else manager.download()
    }

    VoicePackCardContent(state = state, onDownload = start, onStop = manager::cancel, modifier = modifier)

    if (askMobileData) {
        MobileDataDialog(
            bytes = (state as? VoicePackState.Missing)?.bytes ?: (state as? VoicePackState.UpdateAvailable)?.bytes
            ?: (state as? VoicePackState.Error)?.bytes,
            onYes = { askMobileData = false; manager.download() },
            onNo = { askMobileData = false }
        )
    }
}

@Composable
fun VoicePackCardContent(
    state: VoicePackState,
    onDownload: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_pack_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(PastelButter, RoundedCornerShape(12.dp))
                        .border(2.dp, InkPurple, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Suara pelajaran",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPurple
                    )
                    Text(
                        text = voiceStatusText(state),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurpleMuted,
                        modifier = Modifier.testTag("voice_pack_status")
                    )
                }
                HahoStickerBadge(
                    text = when (state) {
                        is VoicePackState.Ready -> "Siap"
                        is VoicePackState.Downloading -> "${state.percent}%"
                        is VoicePackState.UpdateAvailable -> "Baru"
                        else -> "Belum ada"
                    },
                    fillColor = when (state) {
                        is VoicePackState.Ready -> PastelMint
                        is VoicePackState.Downloading -> PastelSky
                        else -> PastelPeach
                    }
                )
            }

            if (state is VoicePackState.Downloading) {
                HahoProgressBar(progress = state.percent / 100f, fillColor = KomoGreen)
            }

            when (state) {
                is VoicePackState.Ready -> Unit
                is VoicePackState.Downloading -> HahoButton(
                    text = "Berhenti dulu",
                    onClick = onStop,
                    fillColor = PaperWarm,
                    shadowSize = HahoTokens.ShadowSmall,
                    modifier = Modifier.testTag("voice_pack_stop")
                )
                else -> {
                    if (state is VoicePackState.Missing) {
                        Text(
                            text = "Tanpa suara, pelajaran tetap bisa dipakai. Suara dibaca pelan-pelan setelah diunduh.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                    HahoButton(
                        text = when (state) {
                            is VoicePackState.Error -> "Coba lagi"
                            is VoicePackState.UpdateAvailable -> "Perbarui suara"
                            else -> "Unduh suara"
                        },
                        onClick = onDownload,
                        leadingIcon = Icons.Rounded.Download,
                        modifier = Modifier.testTag("voice_pack_download")
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileDataDialog(bytes: Long?, onYes: () -> Unit, onNo: () -> Unit) {
    val size = bytes?.takeIf { it > 0 }?.let { " (sekitar ${VoicePackPlanner.megabytes(it)} MB)" }.orEmpty()
    BigChoiceDialog(
        title = "Pakai data seluler?",
        message = "Tablet sedang memakai data seluler. Suara pelajaran$size bisa menghabiskan kuota. Lebih hemat kalau menunggu Wi-Fi.",
        yesText = "Unduh sekarang",
        noText = "Tunggu Wi-Fi",
        onYes = onYes,
        onNo = onNo
    )
}

@Composable
private fun BigChoiceDialog(
    title: String,
    message: String,
    yesText: String,
    noText: String,
    onYes: () -> Unit,
    onNo: () -> Unit
) {
    Dialog(onDismissRequest = onNo) {
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkPurple
                )
                Text(text = message, style = MaterialTheme.typography.bodySmall, color = InkPurpleMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HahoButton(
                        text = noText,
                        onClick = onNo,
                        fillColor = PaperWarm,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("voice_dialog_no")
                    )
                    HahoButton(
                        text = yesText,
                        onClick = onYes,
                        fillColor = KomoGreen,
                        textColor = SurfaceWhite,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("voice_dialog_yes")
                    )
                }
            }
        }
    }
}

/**
 * One-time, gentle note to a parent on the home screen when the voice is missing. Shown only
 * after the voice list could be reached (so the button works), and never again after any answer.
 */
@Composable
fun VoicePackFirstPrompt() {
    val context = LocalContext.current
    val manager = remember(context) { VoicePackManager.get(context) }
    val state by manager.state.collectAsState()
    var dismissed by remember { mutableStateOf(manager.promptShown()) }
    var askMobileData by remember { mutableStateOf(false) }

    LaunchedEffect(manager, dismissed) { if (!dismissed) manager.refresh() }

    val missing = state as? VoicePackState.Missing
    if (dismissed || missing == null || missing.bytes == null) return

    val finish: () -> Unit = { manager.markPromptShown(); dismissed = true }

    if (askMobileData) {
        MobileDataDialog(
            bytes = missing.bytes,
            onYes = { askMobileData = false; manager.download(); finish() },
            onNo = { askMobileData = false }
        )
        return
    }
    BigChoiceDialog(
        title = "Untuk orang tua: suara pelajaran",
        message = "Agar Komo bisa membacakan soal, unduh suara pelajaran dulu (sekitar ${VoicePackPlanner.megabytes(missing.bytes)} MB). Pelajaran tetap bisa dipakai tanpa suara. Nanti bisa diunduh juga di Area Orang Tua.",
        yesText = "Unduh suara",
        noText = "Nanti saja",
        onYes = { if (manager.isMetered()) askMobileData = true else { manager.download(); finish() } },
        onNo = finish
    )
}
