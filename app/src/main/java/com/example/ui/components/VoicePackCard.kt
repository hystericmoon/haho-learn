package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.voice.VoicePackManager
import com.example.data.voice.VoicePackPlanner
import com.example.data.voice.VoicePackScope
import com.example.data.voice.VoicePackState
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.InkMuted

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
    val scopeChoice by manager.scopeChoice.collectAsState()
    val hasSplitScopes by manager.hasSplitScopes.collectAsState()
    val k12Bytes by manager.k12RemainingBytes.collectAsState()
    val allBytes by manager.allRemainingBytes.collectAsState()
    var askMobileData by remember { mutableStateOf(false) }

    LaunchedEffect(manager) { manager.refresh() }

    val start: () -> Unit = {
        if (manager.isMetered()) askMobileData = true else manager.download(scopeChoice)
    }

    VoicePackCardContent(
        state = state,
        scopeChoice = scopeChoice,
        hasSplitScopes = hasSplitScopes,
        k12Bytes = k12Bytes,
        allBytes = allBytes,
        onSelectScope = manager::selectScope,
        onDownload = start,
        onStop = manager::cancel,
        modifier = modifier
    )

    if (askMobileData) {
        MobileDataDialog(
            bytes = (state as? VoicePackState.Missing)?.bytes ?: (state as? VoicePackState.UpdateAvailable)?.bytes
            ?: (state as? VoicePackState.Error)?.bytes,
            onYes = { askMobileData = false; manager.download(scopeChoice) },
            onNo = { askMobileData = false }
        )
    }
}

@Composable
fun VoicePackCardContent(
    state: VoicePackState,
    onDownload: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    scopeChoice: VoicePackScope = VoicePackScope.ALL,
    hasSplitScopes: Boolean = false,
    k12Bytes: Long? = null,
    allBytes: Long? = null,
    onSelectScope: (VoicePackScope) -> Unit = {}
) {
    val trailingBelow = isScreenTooTightForText(420.dp)
    val trailing: @Composable () -> Unit = {
        val (pillBg, pillLip) = when (state) {
            is VoicePackState.Ready -> ClayMintTint to ClayMintTintLip
            is VoicePackState.Downloading -> ClaySkyTint to ClaySkyTintLip
            else -> ClayCoralTint to ClayCoralTintLip
        }
        ClayGlassPill(
            text = when (state) {
                is VoicePackState.Ready -> "Siap"
                is VoicePackState.Downloading -> "${state.percent}%"
                is VoicePackState.UpdateAvailable -> "Baru"
                else -> "Belum ada"
            },
            fillColor = pillBg,
            lipColor = pillLip,
            textColor = ClayCocoa
        )
    }

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                        .clayGlassSurface(
                            fillColor = ClaySunnyTint,
                            lipColor = ClaySunnyTintLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Suara pelajaran",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = voiceStatusText(state),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                        modifier = Modifier.testTag("voice_pack_status")
                    )
                    if (trailingBelow) trailing()
                }
                if (!trailingBelow) trailing()
            }

            if (hasSplitScopes && state !is VoicePackState.Downloading) {
                val canSwitch = (allBytes ?: 0L) > 0L || (k12Bytes ?: 0L) > 0L
                if (canSwitch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val k12Selected = scopeChoice == VoicePackScope.K12
                        val allSelected = scopeChoice == VoicePackScope.ALL
                        ClayGlassButton(
                            text = "Kelas 1–2" + mbText(k12Bytes).let { if (it.isEmpty()) "" else " • $it" },
                            onClick = { onSelectScope(VoicePackScope.K12) },
                            fillColor = if (k12Selected) ClayMintTint else ClayCreamCanvas,
                            lipColor = if (k12Selected) ClayMintTintLip else ClayCardLip,
                            textColor = ClayCocoa,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("voice_scope_k12")
                        )
                        ClayGlassButton(
                            text = "Semua" + mbText(allBytes).let { if (it.isEmpty()) "" else " • $it" },
                            onClick = { onSelectScope(VoicePackScope.ALL) },
                            fillColor = if (allSelected) ClayMintTint else ClayCreamCanvas,
                            lipColor = if (allSelected) ClayMintTintLip else ClayCardLip,
                            textColor = ClayCocoa,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("voice_scope_all")
                        )
                    }
                }
            }

            if (state is VoicePackState.Downloading) {
                ClayGlassProgressBar(progress = state.percent / 100f, fillColor = ClayMintGreen, height = 10.dp)
            }

            when (state) {
                is VoicePackState.Ready -> Unit
                is VoicePackState.Downloading -> ClayGlassButton(
                    text = "Berhenti dulu",
                    onClick = onStop,
                    fillColor = ClayCreamCanvas,
                    lipColor = ClayCardLip,
                    textColor = ClayCocoa,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_pack_stop")
                )
                else -> {
                    if (state is VoicePackState.Missing) {
                        Text(
                            text = "Tanpa suara, pelajaran tetap bisa dipakai. Suara dibaca pelan-pelan setelah diunduh.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                    ClayGlassButton(
                        text = when (state) {
                            is VoicePackState.Error -> "Coba lagi"
                            is VoicePackState.UpdateAvailable -> "Perbarui suara"
                            else -> "Unduh suara"
                        },
                        onClick = onDownload,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.Rounded.Download,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_pack_download")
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
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 26.dp,
            lipHeight = 5.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Text(text = message, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClayGlassButton(
                        text = noText,
                        onClick = onNo,
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        textColor = ClayCocoa,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("voice_dialog_no")
                    )
                    ClayGlassButton(
                        text = yesText,
                        onClick = onYes,
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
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
    if (!IndonesianTtsSpeaker.VOICE_ENABLED) return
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
        message = "Agar Haho bisa membacakan soal, unduh suara pelajaran dulu (sekitar ${VoicePackPlanner.megabytes(missing.bytes)} MB). Pelajaran tetap bisa dipakai tanpa suara. Nanti bisa diunduh juga di Area Orang Tua.",
        yesText = "Unduh suara",
        noText = "Nanti saja",
        onYes = { if (manager.isMetered()) askMobileData = true else { manager.download(); finish() } },
        onNo = finish
    )
}
