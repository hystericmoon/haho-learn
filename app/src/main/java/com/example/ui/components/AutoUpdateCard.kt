package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.ApkDownloadState
import com.example.data.update.AppUpdateManager
import com.example.data.update.UpdateChannel
import com.example.data.update.UpdateCheckResult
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
import com.example.ui.theme.ClayPeachTint
import com.example.ui.theme.ClayPeachTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutoUpdateCard(
    autoUpdateEnabled: Boolean,
    manifestUrl: String,
    contentVersion: Int,
    lastUpdateCheckAt: Long,
    updateStatus: UpdateCheckResult,
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onSaveManifestUrl: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit = {},
    onResetContentOverlays: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showServerConfig by rememberSaveable { mutableStateOf(false) }
    var urlDraft by remember(manifestUrl) { mutableStateOf(manifestUrl) }
    var urlSavedHint by remember { mutableStateOf(false) }

    val formattedLastCheck = remember(lastUpdateCheckAt) {
        if (lastUpdateCheckAt <= 0L) {
            "Belum pernah diperiksa"
        } else {
            val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            "Terakhir diperiksa: ${fmt.format(Date(lastUpdateCheckAt))}"
        }
    }

    val trailingBelow = isScreenTooTightForText(420.dp)
    val trailing: @Composable () -> Unit = {
        ClayGlassPill(
            text = if (autoUpdateEnabled) "Otomatis" else "Manual",
            fillColor = if (autoUpdateEnabled) ClayMintTint else ClayCreamCanvas,
            lipColor = if (autoUpdateEnabled) ClayMintTintLip else ClayCardLip,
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
            .testTag("auto_update_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clayGlassSurface(
                                fillColor = ClaySkyTint,
                                lipColor = ClaySkyTintLip,
                                cornerRadius = 14.dp,
                                lipHeight = 3.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pembaruan Langsung",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = "Aplikasi v${BuildConfig.VERSION_NAME} • Materi v$contentVersion",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        if (trailingBelow) trailing()
                    }
                }
                if (!trailingBelow) trailing()
            }

            UpdateStatusBanner(
                status = updateStatus,
                apkDownloadState = apkDownloadState,
                lastCheckedText = formattedLastCheck,
                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        cornerRadius = 16.dp,
                        lipHeight = 2.dp,
                        tappable = true
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Periksa otomatis saat tersambung internet",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa
                    )
                    Text(
                        text = "Memeriksa versi aplikasi dan materi baru langsung di dalam aplikasi tanpa membuka peramban.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                Switch(
                    checked = autoUpdateEnabled,
                    onCheckedChange = onToggleAutoUpdate,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Periksa pembaruan otomatis" }
                        .testTag("auto_update_switch")
                )
            }

            val isBusy = updateStatus is UpdateCheckResult.Checking ||
                apkDownloadState is ApkDownloadState.Downloading
            ClayGlassButton(
                text = if (updateStatus is UpdateCheckResult.Checking) {
                    "Memeriksa Pembaruan..."
                } else {
                    "Periksa Pembaruan Sekarang"
                },
                onClick = onCheckUpdatesNow,
                enabled = !isBusy,
                fillColor = ClaySunnyYellow,
                lipColor = ClaySunnyLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.Refresh,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_updates_button")
            )

            if (contentVersion > 1) {
                ClayGlassButton(
                    text = "Kembalikan Materi Bawaan (v1)",
                    onClick = onResetContentOverlays,
                    fillColor = ClayPeachTint,
                    lipColor = ClayPeachTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Restore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_content_overlay_button")
                )
            }

            val currentChannel = AppUpdateManager.channelForManifestUrl(manifestUrl)
            val isBeta = currentChannel == UpdateChannel.BETA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        cornerRadius = 16.dp,
                        lipHeight = 2.dp
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Jalur Pembaruan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ClayCocoa
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayGlassButton(
                        text = "Stabil",
                        onClick = {
                            onSaveManifestUrl(AppUpdateManager.DEFAULT_MANIFEST_URL)
                            urlDraft = AppUpdateManager.DEFAULT_MANIFEST_URL
                            urlSavedHint = false
                        },
                        fillColor = if (!isBeta) ClaySunnyYellow else ClayGlassWhite,
                        lipColor = if (!isBeta) ClaySunnyLip else ClayCardLip,
                        textColor = ClayCocoa,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { selected = !isBeta }
                            .testTag("update_channel_stable")
                    )
                    ClayGlassButton(
                        text = "Beta",
                        onClick = {
                            onSaveManifestUrl(AppUpdateManager.BETA_MANIFEST_URL)
                            urlDraft = AppUpdateManager.BETA_MANIFEST_URL
                            urlSavedHint = false
                        },
                        fillColor = if (isBeta) ClaySunnyYellow else ClayGlassWhite,
                        lipColor = if (isBeta) ClaySunnyLip else ClayCardLip,
                        textColor = ClayCocoa,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { selected = isBeta }
                            .testTag("update_channel_beta")
                    )
                }
                Text(
                    text = if (isBeta) {
                        "Mencoba fitur baru lebih dulu sebelum rilis resmi."
                    } else {
                        "Menerima versi resmi yang sudah diuji."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clayGlassSurface(
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        cornerRadius = 16.dp,
                        lipHeight = 2.dp,
                        tappable = true
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showServerConfig = !showServerConfig }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_update_server_config"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sumber Pembaruan (Opsional)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ClayCocoa
                )
                Icon(
                    imageVector = if (showServerConfig) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showServerConfig) "Tutup pengaturan sumber pembaruan" else "Buka pengaturan sumber pembaruan",
                    tint = ClayCocoa
                )
            }

            if (showServerConfig) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayGlassSurface(
                            fillColor = ClayCreamCanvas,
                            lipColor = ClayCardLip,
                            cornerRadius = 16.dp,
                            lipHeight = 2.dp
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Masukkan tautan HTTPS daftar pembaruan untuk mengunduh versi baru dan materi tambahan secara langsung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = {
                            urlDraft = it
                            urlSavedHint = false
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(com.example.data.update.AppUpdateManager.DEFAULT_MANIFEST_URL) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ClayCocoa,
                            unfocusedBorderColor = tapEdgeColor(SurfaceWhite, ClayCardLip, TAP_EDGE_STRONG) ?: ClayCardLip,
                            focusedContainerColor = ClayGlassWhite,
                            unfocusedContainerColor = ClayGlassWhite,
                            focusedTextColor = ClayCocoa,
                            unfocusedTextColor = ClayCocoa
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_manifest_url_input")
                    )
                    ClayGlassButton(
                        text = "Simpan Tautan",
                        onClick = {
                            onSaveManifestUrl(urlDraft)
                            urlSavedHint = true
                        },
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.Rounded.Save,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_update_url_button")
                    )
                    if (urlSavedHint) {
                        Text(
                            text = "Tautan sumber pembaruan disimpan.",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClayCocoa
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusBanner(
    status: UpdateCheckResult,
    apkDownloadState: ApkDownloadState,
    lastCheckedText: String,
    onDownloadAndInstallUpdate: () -> Unit
) {
    val (bgColor, lipColor) = when {
        apkDownloadState is ApkDownloadState.Error -> ClayCoralTint to ClayCoralTintLip
        apkDownloadState is ApkDownloadState.Downloading -> ClaySkyTint to ClaySkyTintLip
        apkDownloadState is ApkDownloadState.ReadyToInstall -> ClayMintTint to ClayMintTintLip
        status is UpdateCheckResult.AppUpdateAvailable -> ClaySunnyTint to ClaySunnyTintLip
        status is UpdateCheckResult.ContentUpdated -> ClayMintTint to ClayMintTintLip
        status is UpdateCheckResult.UpToDate -> ClayMintTint to ClayMintTintLip
        status is UpdateCheckResult.Error -> ClayCoralTint to ClayCoralTintLip
        status is UpdateCheckResult.OfflineMode -> ClayCreamCanvas to ClayCardLip
        else -> ClaySkyTint to ClaySkyTintLip
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clayGlassSurface(
                fillColor = bgColor,
                lipColor = lipColor,
                cornerRadius = 18.dp,
                lipHeight = 3.dp
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                status is UpdateCheckResult.Checking -> {
                    CircularProgressIndicator(
                        color = ClayCocoa,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
                apkDownloadState is ApkDownloadState.Downloading -> {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = ClayCocoa, modifier = Modifier.size(24.dp))
                }
                apkDownloadState is ApkDownloadState.ReadyToInstall -> {
                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, tint = ForestTeal, modifier = Modifier.size(24.dp))
                }
                apkDownloadState is ApkDownloadState.NeedsInstallPermission -> {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = KomoOrange, modifier = Modifier.size(24.dp))
                }
                apkDownloadState is ApkDownloadState.Error || status is UpdateCheckResult.Error -> {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = KomoOrange, modifier = Modifier.size(24.dp))
                }
                status is UpdateCheckResult.AppUpdateAvailable -> {
                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, tint = KomoOrange, modifier = Modifier.size(24.dp))
                }
                status is UpdateCheckResult.ContentUpdated || status is UpdateCheckResult.UpToDate -> {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ForestTeal, modifier = Modifier.size(24.dp))
                }
                status is UpdateCheckResult.OfflineMode -> {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = InkMuted, modifier = Modifier.size(24.dp))
                }
                else -> {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = ClayCocoa, modifier = Modifier.size(24.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val title = when {
                    apkDownloadState is ApkDownloadState.Downloading -> {
                        val pct = (apkDownloadState.progressFraction * 100).toInt()
                        if (apkDownloadState.totalBytes > 0L) {
                            "Mengunduh v${apkDownloadState.versionName} ($pct%)"
                        } else {
                            "Mengunduh v${apkDownloadState.versionName}..."
                        }
                    }
                    apkDownloadState is ApkDownloadState.ReadyToInstall ->
                        "v${apkDownloadState.versionName} Siap Dipasang!"
                    apkDownloadState is ApkDownloadState.NeedsInstallPermission ->
                        "Perlu Izin Pasang Aplikasi"
                    apkDownloadState is ApkDownloadState.Error ->
                        "Unduhan Belum Berhasil"
                    status is UpdateCheckResult.Idle -> "Siap Dipakai Tanpa Internet"
                    status is UpdateCheckResult.Checking -> "Memeriksa pembaruan..."
                    status is UpdateCheckResult.OfflineMode -> "Sedang Tanpa Internet"
                    status is UpdateCheckResult.UpToDate -> "Sudah Versi Terbaru"
                    status is UpdateCheckResult.ContentUpdated -> "Materi Diperbarui ke v${status.newContentVersion}"
                    status is UpdateCheckResult.AppUpdateAvailable -> "Versi Baru Tersedia: v${status.latestVersionName}"
                    status is UpdateCheckResult.Error -> "Pemeriksaan Belum Berhasil"
                    else -> "Pembaruan"
                }

                val detail = when {
                    apkDownloadState is ApkDownloadState.Downloading -> {
                        val downloadedMb = formatMegabytes(apkDownloadState.bytesDownloaded)
                        if (apkDownloadState.totalBytes > 0L) {
                            val totalMb = formatMegabytes(apkDownloadState.totalBytes)
                            "$downloadedMb MB dari $totalMb MB • Tetap di dalam aplikasi."
                        } else {
                            "$downloadedMb MB terunduh..."
                        }
                    }
                    apkDownloadState is ApkDownloadState.ReadyToInstall ->
                        "Berkas pembaruan sudah diunduh. Ketuk tombol di bawah untuk langsung memasang pembaruan."
                    apkDownloadState is ApkDownloadState.NeedsInstallPermission ->
                        "Aktifkan izin \"Pasang aplikasi tidak dikenal\" untuk Haho Learn satu kali saja agar pembaruan dapat dipasang langsung."
                    apkDownloadState is ApkDownloadState.Error ->
                        apkDownloadState.message
                    status is UpdateCheckResult.Idle -> "Aplikasi v${BuildConfig.VERSION_NAME} • $lastCheckedText"
                    status is UpdateCheckResult.Checking -> "Menghubungi layanan pembaruan secara aman..."
                    status is UpdateCheckResult.OfflineMode -> "Tidak ada sambungan internet. Semua soal dan bacaan bawaan tetap lengkap."
                    status is UpdateCheckResult.UpToDate -> "${status.message} ($lastCheckedText)"
                    status is UpdateCheckResult.ContentUpdated -> "${status.filesUpdated} paket materi diperbarui. ${status.releaseNotes}"
                    status is UpdateCheckResult.AppUpdateAvailable -> status.releaseNotes
                    status is UpdateCheckResult.Error -> status.message
                    else -> ""
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayCocoa.copy(alpha = 0.85f)
                )
            }
        }

        if (apkDownloadState is ApkDownloadState.Downloading) {
            if (apkDownloadState.totalBytes > 0L) {
                ClayGlassProgressBar(
                    progress = apkDownloadState.progressFraction,
                    fillColor = ClayMintGreen,
                    height = 10.dp,
                    modifier = Modifier.testTag("apk_download_progress")
                )
            } else {
                LinearProgressIndicator(
                    color = ForestTeal,
                    trackColor = ClayGlassWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("apk_download_progress")
                )
            }
        }

        if (status is UpdateCheckResult.AppUpdateAvailable &&
            apkDownloadState !is ApkDownloadState.Downloading
        ) {
            val (buttonText, buttonIcon) = when (apkDownloadState) {
                is ApkDownloadState.ReadyToInstall ->
                    "Pasang v${apkDownloadState.versionName} Sekarang" to Icons.Rounded.InstallMobile
                is ApkDownloadState.NeedsInstallPermission ->
                    "Izinkan & Pasang Pembaruan" to Icons.Rounded.Security
                is ApkDownloadState.Error ->
                    "Coba Unduh Ulang v${status.latestVersionName}" to Icons.Rounded.Download
                else ->
                    "Unduh & Pasang v${status.latestVersionName}" to Icons.Rounded.Download
            }
            ClayGlassButton(
                text = buttonText,
                onClick = onDownloadAndInstallUpdate,
                fillColor = ClayMintGreen,
                lipColor = ClayMintLip,
                textColor = ClayCocoa,
                leadingIcon = buttonIcon,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("install_in_app_update_button")
            )
        }
    }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
    return String.format(Locale.getDefault(), "%.1f", mb)
}
