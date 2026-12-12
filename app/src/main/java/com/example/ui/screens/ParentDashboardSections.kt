package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SchoolType
import com.example.data.SubjectKey
import com.example.data.cloud.CloudSyncStatus
import com.example.data.local.PortfolioEntryEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.ui.CpElementSummary
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ParentSectionLabel(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = InkPurple
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkPurpleMuted
            )
        }
    }
}

/**
 * Calm, unified 2x2 summary card replacing 4 competing pastel tiles.
 */
@Composable
internal fun ParentSummaryMetricsCard(
    completedTopics: Int,
    totalTopics: Int,
    avgMastery: Int,
    totalStars: Int,
    totalStickers: Int,
    portfolioCount: Int,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCell(
                    icon = Icons.Rounded.CheckCircle,
                    iconBg = PastelMint,
                    value = "$completedTopics / $totalTopics",
                    label = "Topik Selesai",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    iconBg = PastelSky,
                    value = "$avgMastery%",
                    label = "Rata-rata Penguasaan",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = InkPurple.copy(alpha = 0.12f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCell(
                    icon = Icons.Rounded.Star,
                    iconBg = PastelButter,
                    value = "$totalStars ★",
                    label = "Bintang • $totalStickers Stiker",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Rounded.Palette,
                    iconBg = PastelLilac,
                    value = "$portfolioCount",
                    label = "Karya Seni",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    icon: ImageVector,
    iconBg: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconBg, CircleShape)
                .border(1.5.dp, InkPurple, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkPurple,
                modifier = Modifier.size(20.dp)
            )
        }
        // headlineMedium is 24sp: stat numbers stay readable from a tablet on the table.
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = InkPurple,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = InkPurpleMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun WeeklyReportSummaryCard(
    childName: String,
    topicsPlayedLast7Days: Int,
    dueReviewCount: Int,
    recommendationText: String,
    onShareText: () -> Unit,
    onPrintPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_report_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(PastelSky, CircleShape)
                            .border(1.5.dp, InkPurple, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = InkPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Laporan Mingguan",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPurple
                        )
                        Text(
                            text = "$topicsPlayedLast7Days topik dalam 7 hari • $dueReviewCount siap diulang",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .border(1.5.dp, InkPurple.copy(alpha = 0.16f), RoundedCornerShape(HahoTokens.RadiusMedium))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Saran untuk $childName: $recommendationText",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurple
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoButton(
                    text = "Bagikan",
                    onClick = onShareText,
                    fillColor = PaperWarm,
                    leadingIcon = Icons.Rounded.Share,
                    shadowSize = 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_weekly_report_button")
                )
                HahoButton(
                    text = "Simpan PDF",
                    onClick = onPrintPdf,
                    fillColor = SunYellow,
                    leadingIcon = Icons.Rounded.Print,
                    shadowSize = 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("print_weekly_report_button")
                )
            }
        }
    }
}

@Composable
internal fun CloudSyncAccountCard(
    isSignedIn: Boolean,
    displayName: String,
    email: String,
    syncStatus: CloudSyncStatus,
    compact: Boolean,
    onSyncNow: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isSignedIn) {
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(16.dp),
            modifier = modifier
                .fillMaxWidth()
                .testTag("cloud_sync_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(PastelButter, CircleShape)
                            .border(1.5.dp, InkPurple, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = InkPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mode Tanpa Akun",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Data tersimpan di perangkat ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HahoStickerBadge(text = "Lokal", fillColor = PastelButter)
                }

                if (!compact) {
                    Text(
                        text = "Catatan belajar anak aman di perangkat ini. Masuk dengan Google jika ingin mencadangkan dan menyamakan data ke ponsel atau tablet lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurpleMuted
                    )
                }

                HahoButton(
                    text = "Masuk dengan Google",
                    onClick = onSignInGoogle,
                    fillColor = SunYellow,
                    leadingIcon = Icons.Rounded.CloudDone,
                    shadowSize = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_sign_in_google_button")
                )
            }
        }
        return
    }

    val (statusLabel, statusBg, statusIcon) = when (syncStatus) {
        CloudSyncStatus.Idle -> Triple("Siap Disinkronkan", PaperWarm, Icons.Rounded.CloudSync)
        CloudSyncStatus.Syncing -> Triple("Menyinkronkan...", PastelButter, Icons.Rounded.Sync)
        is CloudSyncStatus.Synced -> {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(syncStatus.syncedAtMillis))
            Triple("Tersimpan $timeStr", PastelMint, Icons.Rounded.CloudDone)
        }
        is CloudSyncStatus.Error -> Triple("Tanpa Internet", PastelPeach, Icons.Rounded.CloudOff)
    }

    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_sync_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(statusBg, CircleShape)
                        .border(1.5.dp, InkPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { "Akun Google Orang Tua" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = email.ifBlank { "Tersambung ke akun Google" },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HahoStickerBadge(text = statusLabel, fillColor = statusBg)
            }

            if (syncStatus is CloudSyncStatus.Error) {
                Text(
                    text = syncStatus.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPurpleMuted
                )
            }

            if (compact) {
                HahoButton(
                    text = if (syncStatus == CloudSyncStatus.Syncing) "Menyinkronkan..." else "Sinkronkan Sekarang",
                    onClick = onSyncNow,
                    enabled = syncStatus != CloudSyncStatus.Syncing,
                    fillColor = PastelMint,
                    leadingIcon = Icons.Rounded.CloudSync,
                    shadowSize = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_sync_now_button")
                )
            } else {
                Text(
                    text = "Catatan belajar, bintang, stiker, dan jadwal Ulang Pintar otomatis tersimpan di akun Google ini agar sama di ponsel maupun tablet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoButton(
                        text = if (syncStatus == CloudSyncStatus.Syncing) "Menyinkronkan..." else "Sinkronkan",
                        onClick = onSyncNow,
                        enabled = syncStatus != CloudSyncStatus.Syncing,
                        fillColor = PastelMint,
                        leadingIcon = Icons.Rounded.CloudSync,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_sync_now_button")
                    )
                    HahoButton(
                        text = "Keluar Akun",
                        onClick = onSignOut,
                        fillColor = PastelPeach,
                        leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_sign_out_button")
                    )
                }
            }
        }
    }
}

@Composable
internal fun ParentQuickSettingsCard(
    childCount: Int,
    activeChildName: String,
    selectedKelas: Int,
    activeFase: String,
    onOpenChildProfiles: () -> Unit,
    onChangeGrade: () -> Unit,
    onChangePin: () -> Unit,
    onResetProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsActionRow(
                icon = Icons.Rounded.People,
                iconBg = PastelMint,
                title = "Kelola Profil Anak",
                subtitle = "$activeChildName aktif • $childCount profil tersimpan",
                onClick = onOpenChildProfiles,
                testTag = "parent_switch_child_button"
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = InkPurple.copy(alpha = 0.10f),
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            SettingsActionRow(
                icon = Icons.Rounded.School,
                iconBg = PastelButter,
                title = "Ubah Kelas Belajar",
                subtitle = "Saat ini Kelas $selectedKelas SD (Fase $activeFase)",
                onClick = onChangeGrade,
                testTag = "parent_change_grade_button"
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = InkPurple.copy(alpha = 0.10f),
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            SettingsActionRow(
                icon = Icons.Rounded.Key,
                iconBg = PastelSky,
                title = "Ubah PIN Orang Tua",
                subtitle = "Kunci 4 angka untuk melindungi pengaturan",
                onClick = onChangePin,
                testTag = "parent_change_pin_button"
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = InkPurple.copy(alpha = 0.10f),
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            SettingsActionRow(
                icon = Icons.Rounded.RestartAlt,
                iconBg = PastelPeach,
                title = "Atur Ulang Profil Anak",
                subtitle = "Mulai ulang capaian, bintang, dan stiker $activeChildName",
                onClick = onResetProfile,
                testTag = "parent_reset_profile_button"
            )
        }
    }
}

@Composable
internal fun ResetProfileConfirmDialog(
    childName: String,
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Atur Ulang Profil $childName?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkPurple
                )
                Text(
                    text = "Semua bintang, stiker, karya seni, dan capaian belajar $childName akan dihapus agar bisa mulai dari awal. Profil anak lain tetap aman.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoButton(
                        text = "Batal",
                        onClick = onDismiss,
                        fillColor = PaperWarm,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_reset_profile_button")
                    )
                    HahoButton(
                        text = "Ya, Atur Ulang",
                        onClick = onConfirmReset,
                        fillColor = PastelPeach,
                        shadowSize = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_reset_profile_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconBg, CircleShape)
                .border(1.5.dp, InkPurple, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkPurple,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = InkPurple
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkPurpleMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkPurpleMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun CpProgressSection(
    availableSubjects: List<SubjectKey>,
    subjectFilter: SubjectKey?,
    elements: List<CpElementSummary>,
    onSelectSubjectFilter: (SubjectKey?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ParentSectionLabel(
            title = "Capaian per Elemen CP",
            subtitle = "Capaian Pembelajaran Kurikulum Merdeka"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill(
                label = "Semua",
                selected = subjectFilter == null,
                selectedColor = SunYellow,
                onClick = { onSelectSubjectFilter(null) },
                testTag = "parent_filter_all"
            )
            availableSubjects.forEach { subj ->
                FilterPill(
                    label = subj.label,
                    selected = subjectFilter == subj,
                    selectedColor = parentSubjectChipColor(subj),
                    onClick = { onSelectSubjectFilter(subj) },
                    testTag = "parent_filter_${subj.id}"
                )
            }
        }

        elements.forEach { summary ->
            val ratio = if (summary.totalTopics > 0) {
                summary.completedTopics.toFloat() / summary.totalTopics
            } else 0f

            HahoTile(
                fillColor = SurfaceWhite,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cp_element_card_${summary.elementId}")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            HahoStickerBadge(
                                text = summary.subject.label,
                                fillColor = parentSubjectChipColor(summary.subject)
                            )
                            Text(
                                text = summary.elementName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (summary.averageMasteryPercent != null) {
                            Text(
                                text = "${summary.averageMasteryPercent}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPurple
                            )
                        }
                    }

                    HahoProgressBar(
                        progress = ratio,
                        fillColor = KomoGreen,
                        height = 12.dp,
                        label = "${summary.completedTopics}/${summary.totalTopics} topik"
                    )

                    Text(
                        text = summary.cpText,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurpleMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = HahoTokens.TouchTargetMin)
            .clip(RoundedCornerShape(HahoTokens.RadiusPill))
            .background(if (selected) selectedColor else SurfaceWhite)
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = if (selected) InkPurple else InkPurple.copy(alpha = 0.25f),
                shape = RoundedCornerShape(HahoTokens.RadiusPill)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
            ),
            color = InkPurple
        )
    }
}

@Composable
internal fun UpcomingAndPaiSection(
    upcoming: List<UpcomingTopicItem>,
    paiReviewTopics: List<UpcomingTopicItem>,
    paiParentApproved: Boolean,
    portfolio: List<PortfolioEntryEntity>,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onTogglePaiApproved: (Boolean) -> Unit,
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier,
    arabicEnabled: Boolean = false,
    schoolType: String = SchoolType.UMUM.id,
    childName: String = "",
    onToggleArabic: (Boolean) -> Unit = {},
    onSelectSchoolType: (SchoolType) -> Unit = {}
) {
    val activeSchoolType = SchoolType.fromId(schoolType)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Per-child school track selector (SD Umum vs SD Swasta / Islam)
        ParentSectionLabel(
            title = "Jenis Sekolah",
            subtitle = if (childName.isBlank()) {
                "Menyesuaikan pelajaran untuk anak yang sedang aktif"
            } else {
                "Menyesuaikan pelajaran untuk $childName"
            }
        )
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SchoolType.entries.forEach { option ->
                        val selected = option == activeSchoolType
                        val fill = if (selected) {
                            if (option == SchoolType.SWASTA_ISLAM) PastelMint else SunYellow
                        } else {
                            PaperWarm
                        }
                        HahoTile(
                            fillColor = fill,
                            borderColor = if (selected) InkPurple else InkPurple.copy(alpha = 0.28f),
                            cornerRadius = HahoTokens.RadiusMedium,
                            shadowSize = if (selected) HahoTokens.ShadowSmall else 1.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = { onSelectSchoolType(option) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 68.dp)
                                .testTag("school_type_${option.id}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = InkPurple,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Aktif",
                                            tint = InkPurple,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPurpleMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (activeSchoolType == SchoolType.SWASTA_ISLAM && !paiParentApproved) {
                    Text(
                        text = "Tip: Aktifkan PAI dan Budi Pekerti di bagian Tinjauan Orang Tua di bawah agar semua materi Islam tampil di layar anak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurpleMuted
                    )
                }
            }
        }

        // 0b. Optional extra subject, per child
        ParentSectionLabel(
            title = "Pelajaran tambahan",
            subtitle = if (childName.isBlank()) "Untuk anak yang sedang aktif" else "Untuk $childName"
        )
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pelajaran tambahan: Bahasa Arab",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPurple
                    )
                    Text(
                        text = if (arabicEnabled) "Tampil di layar anak" else "Tidak tampil di layar anak",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurple.copy(alpha = 0.7f)
                    )
                }
                androidx.compose.material3.Switch(
                    checked = arabicEnabled,
                    onCheckedChange = onToggleArabic,
                    modifier = Modifier.testTag("toggle_arabic_switch")
                )
            }
        }

        // 1. Recommended Next Topics in ONE unified grouped card
        ParentSectionLabel(
            title = "Rekomendasi Topik Berikutnya",
            subtitle = "Ketuk untuk langsung membuka materi bagi anak"
        )

        if (upcoming.isEmpty()) {
            HahoTile(
                fillColor = PastelMint,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = InkPurple)
                    Text(
                        text = "Masyaallah! Semua topik di fase ini sudah pernah dituntaskan. Anak dapat mengulang dengan soal baru.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = InkPurple
                    )
                }
            }
        } else {
            HahoTile(
                fillColor = SurfaceWhite,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val displayed = upcoming.take(5)
                    displayed.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("upcoming_topic_${item.topic.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${item.subject.label} • Kelas ${item.topic.kelas}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkPurpleMuted
                                )
                                Text(
                                    text = item.topic.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(SunYellow, CircleShape)
                                    .border(1.5.dp, InkPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Buka materi",
                                    tint = InkPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < displayed.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = InkPurple.copy(alpha = 0.10f),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. PAI Parent Review Card
        if (paiReviewTopics.isNotEmpty()) {
            ParentSectionLabel(
                title = "Tinjauan Orang Tua: PAI",
                subtitle = "Aktifkan setelah orang tua meninjau materi"
            )
            HahoTile(
                fillColor = SurfaceWhite,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Status di Layar Anak",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPurple
                        )
                        HahoStickerBadge(
                            text = if (paiParentApproved) "Aktif" else "Menunggu Tinjauan",
                            fillColor = if (paiParentApproved) PastelMint else PastelButter
                        )
                    }

                    paiReviewTopics.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(HahoTokens.RadiusSmall))
                                .background(PaperWarm)
                                .clickable {
                                    onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("pai_preview_${item.topic.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.topic.title,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPurple,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tinjau →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPurple
                            )
                        }
                    }

                    HahoButton(
                        text = if (paiParentApproved) "Sembunyikan PAI dari Anak" else "Setujui & Tampilkan PAI",
                        onClick = { onTogglePaiApproved(!paiParentApproved) },
                        fillColor = if (paiParentApproved) PastelPeach else KomoGreen,
                        textColor = InkPurple,
                        shadowSize = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_pai_approval_button")
                    )
                }
            }
        }

        // 3. Portfolio Seni Rupa
        ParentSectionLabel(
            title = "Karya Seni Anak (${portfolio.size})",
            subtitle = "Hasil karya dan catatan refleksi anak"
        )
        if (portfolio.isEmpty()) {
            HahoTile(
                fillColor = SurfaceWhite,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada karya Seni Rupa yang disimpan. Karya anak akan muncul otomatis di sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
            }
        } else {
            portfolio.take(3).forEach { entry ->
                PortfolioArtworkCard(entry = entry, decodeStrokes = decodeStrokes)
            }
        }
    }
}

internal fun parentSubjectChipColor(subject: SubjectKey): Color = when (subject) {
    SubjectKey.MATEMATIKA -> PastelMint
    SubjectKey.BINDONESIA -> PastelSky
    SubjectKey.IPAS -> PastelButter
    SubjectKey.PANCASILA -> PastelPeach
    SubjectKey.SENI -> PastelLilac
    SubjectKey.BINGGRIS -> PastelPink
    SubjectKey.PAI -> PastelMint
    SubjectKey.BARAB -> PastelButter
}
