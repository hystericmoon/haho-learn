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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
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
import com.example.data.update.PlayUpdateUiState
import com.example.data.update.UpdateCheckResult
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
    playUpdateState: PlayUpdateUiState = PlayUpdateUiState.Idle,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onSaveManifestUrl: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onStartPlayUpdate: () -> Unit = {},
    onCompletePlayUpdate: () -> Unit = {},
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
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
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
                            text = "Pembaruan Otomatis",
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

            // Native Google Play In-App Update status banner (updates directly inside the app)
            if (playUpdateState !is PlayUpdateUiState.Idle) {
                PlayInAppUpdateBanner(
                    state = playUpdateState,
                    onStartUpdate = onStartPlayUpdate,
                    onCompleteUpdate = onCompletePlayUpdate
                )
            }

            // Curriculum content & fallback status banner
            UpdateStatusBanner(
                status = updateStatus,
                playUpdateState = playUpdateState,
                lastCheckedText = formattedLastCheck,
                onStartPlayUpdate = onStartPlayUpdate,
                onCompletePlayUpdate = onCompletePlayUpdate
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
                        text = "Memeriksa pembaruan aplikasi Google Play dan materi pelajaran langsung di dalam aplikasi tanpa mengganggu belajar.",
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
            val isChecking = updateStatus is UpdateCheckResult.Checking ||
                playUpdateState is PlayUpdateUiState.Checking
            HahoButton(
                text = if (isChecking) {
                    "Memeriksa Pembaruan..."
                } else {
                    "Periksa Pembaruan Sekarang"
                },
                onClick = onCheckUpdatesNow,
                enabled = !isChecking && playUpdateState !is PlayUpdateUiState.Downloading &&
                    playUpdateState !is PlayUpdateUiState.Installing,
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

            // Collapsible HTTPS manifest server config (keeps mobile view clean & distilled)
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
                    text = "Sumber Materi Tambahan (Opsional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple
                )
                Icon(
                    imageVector = if (showServerConfig) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showServerConfig) "Tutup pengaturan sumber materi" else "Buka pengaturan sumber materi",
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
                        text = "Masukkan tautan HTTPS daftar materi untuk mengunduh pembaruan soal dan bacaan secara aman.",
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
                            textColor = SurfaceWhite,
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
                            text = "Tautan sumber materi disimpan.",
                            style = MaterialTheme.typography.labelMedium,
                            color = KomoGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayInAppUpdateBanner(
    state: PlayUpdateUiState,
    onStartUpdate: () -> Unit,
    onCompleteUpdate: () -> Unit
) {
    val bgColor = when (state) {
        is PlayUpdateUiState.Available -> PastelButter
        is PlayUpdateUiState.Downloading -> PastelSky
        is PlayUpdateUiState.DownloadedReadyToInstall -> PastelMint
        is PlayUpdateUiState.Installing -> PastelSky
        is PlayUpdateUiState.UpToDate -> PastelMint
        is PlayUpdateUiState.Message -> if (state.isWarning) PastelPeach else PaperWarm
        else -> PaperWarm
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(HahoTokens.RadiusMedium))
            .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
            .padding(12.dp)
            .testTag("play_in_app_update_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (state) {
                is PlayUpdateUiState.Checking, is PlayUpdateUiState.Installing -> {
                    CircularProgressIndicator(
                        color = InkPurple,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
                is PlayUpdateUiState.Available -> {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = KomoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is PlayUpdateUiState.Downloading -> {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is PlayUpdateUiState.DownloadedReadyToInstall, is PlayUpdateUiState.UpToDate -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = KomoGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is PlayUpdateUiState.Message -> {
                    Icon(
                        imageVector = if (state.isWarning) Icons.Rounded.Warning else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (state.isWarning) KomoOrange else InkPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
                PlayUpdateUiState.Idle -> Unit
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val title = when (state) {
                    is PlayUpdateUiState.Checking -> "Memeriksa Google Play..."
                    is PlayUpdateUiState.UpToDate -> "Aplikasi Google Play Terbaru"
                    is PlayUpdateUiState.Available -> "Pembaruan Aplikasi Siap Diunduh"
                    is PlayUpdateUiState.Downloading -> {
                        val pct = (state.progressFraction * 100).toInt()
                        if (state.totalBytesToDownload > 0L) {
                            "Mengunduh Pembaruan ($pct%)"
                        } else {
                            "Menyiapkan Unduhan..."
                        }
                    }
                    is PlayUpdateUiState.DownloadedReadyToInstall -> "Pembaruan Siap Dipasang!"
                    is PlayUpdateUiState.Installing -> "Memasang Pembaruan..."
                    is PlayUpdateUiState.Message -> "Pembaruan Dalam Aplikasi"
                    PlayUpdateUiState.Idle -> ""
                }
                val detail = when (state) {
                    is PlayUpdateUiState.Checking -> "Menghubungi layanan pembaruan Google Play..."
                    is PlayUpdateUiState.UpToDate -> "Haho Learn v${BuildConfig.VERSION_NAME} sudah menggunakan versi terbaru dari Google Play."
                    is PlayUpdateUiState.Available -> "Versi terbaru (build ${state.availableVersionCode}) dapat langsung diunduh dan dipasang di dalam aplikasi."
                    is PlayUpdateUiState.Downloading -> "Proses pengunduhan berjalan di latar belakang. Anak tetap dapat belajar."
                    is PlayUpdateUiState.DownloadedReadyToInstall -> "Unduhan selesai. Ketuk tombol di bawah untuk memasang dan memulai ulang Haho Learn."
                    is PlayUpdateUiState.Installing -> "Mohon tunggu sebentar, aplikasi akan dimulai ulang otomatis."
                    is PlayUpdateUiState.Message -> state.text
                    PlayUpdateUiState.Idle -> ""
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

        if (state is PlayUpdateUiState.Downloading) {
            if (state.totalBytesToDownload > 0L) {
                LinearProgressIndicator(
                    progress = { state.progressFraction },
                    color = KomoGreen,
                    trackColor = SurfaceWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.5.dp, InkPurple, RoundedCornerShape(999.dp))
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
                )
            }
        }

        if (state is PlayUpdateUiState.Available) {
            HahoButton(
                text = "Perbarui Sekarang (Di Dalam Aplikasi)",
                onClick = onStartUpdate,
                fillColor = KomoGreen,
                textColor = SurfaceWhite,
                leadingIcon = Icons.Rounded.SystemUpdateAlt,
                shadowSize = HahoTokens.ShadowSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_play_in_app_update_button")
            )
        }

        if (state is PlayUpdateUiState.DownloadedReadyToInstall) {
            HahoButton(
                text = "Pasang & Mulai Ulang",
                onClick = onCompleteUpdate,
                fillColor = KomoGreen,
                textColor = SurfaceWhite,
                leadingIcon = Icons.Rounded.RestartAlt,
                shadowSize = HahoTokens.ShadowSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_play_in_app_update_button")
            )
        }
    }
}

@Composable
private fun UpdateStatusBanner(
    status: UpdateCheckResult,
    playUpdateState: PlayUpdateUiState,
    lastCheckedText: String,
    onStartPlayUpdate: () -> Unit,
    onCompletePlayUpdate: () -> Unit
) {
    val bgColor = when (status) {
        is UpdateCheckResult.AppUpdateAvailable -> PastelButter
        is UpdateCheckResult.ContentUpdated -> PastelMint
        is UpdateCheckResult.UpToDate -> PastelMint
        is UpdateCheckResult.Error -> PastelPeach
        is UpdateCheckResult.OfflineMode -> PaperWarm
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
            when (status) {
                is UpdateCheckResult.Checking -> {
                    CircularProgressIndicator(
                        color = InkPurple,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
                is UpdateCheckResult.AppUpdateAvailable -> {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = KomoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is UpdateCheckResult.ContentUpdated, is UpdateCheckResult.UpToDate -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = KomoGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is UpdateCheckResult.OfflineMode -> {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = InkPurpleMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is UpdateCheckResult.Error -> {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = KomoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                is UpdateCheckResult.Idle -> {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val title = when (status) {
                    is UpdateCheckResult.Idle -> "Materi Siap Dipakai Tanpa Internet"
                    is UpdateCheckResult.Checking -> "Memeriksa pembaruan materi..."
                    is UpdateCheckResult.OfflineMode -> "Sedang Tanpa Internet"
                    is UpdateCheckResult.UpToDate -> "Materi Sudah Terbaru"
                    is UpdateCheckResult.ContentUpdated -> "Materi Diperbarui ke v${status.newContentVersion}"
                    is UpdateCheckResult.AppUpdateAvailable -> "Versi Baru Tersedia: v${status.latestVersionName}"
                    is UpdateCheckResult.Error -> "Pemeriksaan Belum Berhasil"
                }
                val detail = when (status) {
                    is UpdateCheckResult.Idle -> "Aplikasi v${BuildConfig.VERSION_NAME} • $lastCheckedText"
                    is UpdateCheckResult.Checking -> "Menghubungi layanan pembaruan secara aman..."
                    is UpdateCheckResult.OfflineMode -> "Tidak ada sambungan internet. Semua soal dan bacaan bawaan tetap lengkap."
                    is UpdateCheckResult.UpToDate -> "${status.message} ($lastCheckedText)"
                    is UpdateCheckResult.ContentUpdated -> "${status.filesUpdated} paket materi diperbarui. ${status.releaseNotes}"
                    is UpdateCheckResult.AppUpdateAvailable -> status.releaseNotes
                    is UpdateCheckResult.Error -> status.message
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

        if (status is UpdateCheckResult.AppUpdateAvailable &&
            playUpdateState !is PlayUpdateUiState.Available &&
            playUpdateState !is PlayUpdateUiState.Downloading &&
            playUpdateState !is PlayUpdateUiState.Installing
        ) {
            val isReadyToInstall = playUpdateState is PlayUpdateUiState.DownloadedReadyToInstall
            HahoButton(
                text = if (isReadyToInstall) {
                    "Pasang & Mulai Ulang"
                } else {
                    "Perbarui di Dalam Aplikasi"
                },
                onClick = if (isReadyToInstall) onCompletePlayUpdate else onStartPlayUpdate,
                fillColor = KomoGreen,
                textColor = SurfaceWhite,
                leadingIcon = if (isReadyToInstall) Icons.Rounded.RestartAlt else Icons.Rounded.SystemUpdateAlt,
                shadowSize = HahoTokens.ShadowSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_store_update_button")
            )
        }
    }
}
