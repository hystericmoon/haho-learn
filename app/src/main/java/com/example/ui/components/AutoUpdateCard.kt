package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.ApkDownloadState
import com.example.data.update.UpdateCheckResult
import com.example.ui.theme.BorderCool
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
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

    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("auto_update_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header row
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
                            .background(PastelSky, RoundedCornerShape(12.dp))
                            .border(2.dp, InkPurple, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = InkPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pembaruan Langsung",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPurple
                        )
                        Text(
                            text = "Aplikasi v${BuildConfig.VERSION_NAME} • Materi v$contentVersion",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                }
                HahoStickerBadge(
                    text = if (autoUpdateEnabled) "Otomatis" else "Manual",
                    fillColor = if (autoUpdateEnabled) PastelMint else PaperWarm
                )
            }

            // Live status & direct in-app APK installer banner
            UpdateStatusBanner(
                status = updateStatus,
                apkDownloadState = apkDownloadState,
                lastCheckedText = formattedLastCheck,
                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate
            )

            // Auto-update toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Periksa otomatis saat tersambung internet",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPurple
                    )
                    Text(
                        text = "Memeriksa versi aplikasi dan materi baru langsung di dalam aplikasi tanpa membuka peramban.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted
                    )
                }
                Switch(
                    checked = autoUpdateEnabled,
                    onCheckedChange = onToggleAutoUpdate,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = KomoGreen,
                        uncheckedThumbColor = InkPurple,
                        uncheckedTrackColor = SurfaceWhite,
                        uncheckedBorderColor = InkPurple
                    ),
                    modifier = Modifier.testTag("auto_update_switch")
                )
            }

            // Primary check now action
            val isBusy = updateStatus is UpdateCheckResult.Checking ||
                apkDownloadState is ApkDownloadState.Downloading
            HahoButton(
                text = if (updateStatus is UpdateCheckResult.Checking) {
                    "Memeriksa Pembaruan..."
                } else {
                    "Periksa Pembaruan Sekarang"
                },
                onClick = onCheckUpdatesNow,
                enabled = !isBusy,
                fillColor = SunYellow,
                leadingIcon = Icons.Rounded.Refresh,
                shadowSize = HahoTokens.ShadowSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_updates_button")
            )

            // Optional rollback button if curriculum JSON overlays have been applied
            if (contentVersion > 1) {
                HahoButton(
                    text = "Kembalikan Materi Bawaan (v1)",
                    onClick = onResetContentOverlays,
                    fillColor = PastelPeach,
                    leadingIcon = Icons.Rounded.Restore,
                    shadowSize = HahoTokens.ShadowSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_content_overlay_button")
                )
            }

            // Collapsible HTTPS manifest server config
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .clickable { showServerConfig = !showServerConfig }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_update_server_config"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sumber Pembaruan (Opsional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple
                )
                Icon(
                    imageVector = if (showServerConfig) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showServerConfig) "Tutup pengaturan sumber pembaruan" else "Buka pengaturan sumber pembaruan",
                    tint = InkPurple
                )
            }

            if (showServerConfig) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Masukkan tautan HTTPS daftar pembaruan untuk mengunduh versi baru dan materi tambahan secara langsung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurpleMuted
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = {
                            urlDraft = it
                            urlSavedHint = false
                        },
                        singleLine = true,
                        placeholder = { Text(com.example.data.update.AppUpdateManager.DEFAULT_MANIFEST_URL) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = InkPurple,
                            unfocusedBorderColor = InkPurpleMuted,
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            focusedTextColor = InkPurple,
                            unfocusedTextColor = InkPurple
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_manifest_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HahoButton(
                            text = "Simpan Tautan",
                            onClick = {
                                onSaveManifestUrl(urlDraft)
                                urlSavedHint = true
                            },
                            fillColor = KomoGreen,
                            textColor = InkPurple,
                            leadingIcon = Icons.Rounded.Save,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_update_url_button")
                        )
                    }
                    if (urlSavedHint) {
                        Text(
                            text = "Tautan sumber pembaruan disimpan.",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPurple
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
    val bgColor = when {
        apkDownloadState is ApkDownloadState.Error -> PastelPeach
        apkDownloadState is ApkDownloadState.Downloading -> PastelSky
        apkDownloadState is ApkDownloadState.ReadyToInstall -> PastelMint
        status is UpdateCheckResult.AppUpdateAvailable -> PastelButter
        status is UpdateCheckResult.ContentUpdated -> PastelMint
        status is UpdateCheckResult.UpToDate -> PastelMint
        status is UpdateCheckResult.Error -> PastelPeach
        status is UpdateCheckResult.OfflineMode -> PaperWarm
        else -> PastelSky.copy(alpha = 0.45f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(HahoTokens.RadiusMedium))
            .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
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
                        color = InkPurple,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
                apkDownloadState is ApkDownloadState.Downloading -> {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
                apkDownloadState is ApkDownloadState.ReadyToInstall -> {
                    Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        tint = KomoGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
                apkDownloadState is ApkDownloadState.NeedsInstallPermission -> {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = KomoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                apkDownloadState is ApkDownloadState.Error || status is UpdateCheckResult.Error -> {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = KomoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                status is UpdateCheckResult.AppUpdateAvailable -> {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = KomoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                status is UpdateCheckResult.ContentUpdated || status is UpdateCheckResult.UpToDate -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = KomoGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
                status is UpdateCheckResult.OfflineMode -> {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = InkPurpleMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(24.dp)
                    )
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
                    color = InkPurple
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurple
                )
            }
        }

        if (apkDownloadState is ApkDownloadState.Downloading) {
            if (apkDownloadState.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { apkDownloadState.progressFraction },
                    color = KomoGreen,
                    trackColor = SurfaceWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.5.dp, InkPurple, RoundedCornerShape(999.dp))
                        .testTag("apk_download_progress")
                )
            } else {
                LinearProgressIndicator(
                    color = KomoGreen,
                    trackColor = SurfaceWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.5.dp, InkPurple, RoundedCornerShape(999.dp))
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
            HahoButton(
                text = buttonText,
                onClick = onDownloadAndInstallUpdate,
                fillColor = KomoGreen,
                textColor = InkPurple,
                leadingIcon = buttonIcon,
                shadowSize = HahoTokens.ShadowSmall,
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
