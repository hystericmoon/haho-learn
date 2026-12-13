package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BorderCool
import com.example.ui.theme.CanvasParent
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.LavenderMist
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SageMint
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceMuted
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
        modifier = modifier.padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = InkNavy
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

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
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCell(
                    icon = Icons.Rounded.CheckCircle,
                    iconBg = SageMint,
                    value = "$completedTopics / $totalTopics",
                    label = "Topik Selesai",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    iconBg = AquaSeafoam,
                    value = "$avgMastery%",
                    label = "Rata-rata Penguasaan",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = BorderCool)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCell(
                    icon = Icons.Rounded.Star,
                    iconBg = SunnyYellow,
                    value = "$totalStars ★",
                    label = "Bintang · $totalStickers Stiker",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Rounded.Palette,
                    iconBg = LavenderMist,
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
                .border(1.5.dp, InkNavy, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkNavy,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = InkNavy,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ActiveTrackOverviewStrip(
    schoolType: String,
    bainaYadaikEnabled: Boolean,
    paiParentApproved: Boolean,
    onGoToKurikulum: () -> Unit,
    onGoToPai: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSchool = SchoolType.fromId(schoolType)
    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Jalur Belajar Aktif",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = InkNavy
            )
            QuickStatusRow(
                label = "Jenis Sekolah",
                value = activeSchool.label,
                badgeBg = if (activeSchool == SchoolType.SWASTA_ISLAM) SageMint else SunnyYellow,
                onClick = onGoToKurikulum
            )
            HorizontalDivider(thickness = 1.dp, color = BorderCool)
            QuickStatusRow(
                label = "Al-Arabiyyah Baina Yadaik",
                value = if (bainaYadaikEnabled) "Aktif" else "Belum Aktif",
                badgeBg = if (bainaYadaikEnabled) AquaSeafoam else SurfaceMuted,
                onClick = onGoToKurikulum
            )
            HorizontalDivider(thickness = 1.dp, color = BorderCool)
            QuickStatusRow(
                label = "PAI dan Budi Pekerti",
                value = if (paiParentApproved) "Tampil" else "Perlu Tinjauan",
                badgeBg = if (paiParentApproved) SageMint else BlushPeach,
                onClick = onGoToPai
            )
        }
    }
}

@Composable
private fun QuickStatusRow(
    label: String,
    value: String,
    badgeBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HahoTokens.TouchTargetMin)
            .clip(RoundedCornerShape(HahoTokens.RadiusSmall))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = InkNavy,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HahoStickerBadge(text = value, fillColor = badgeBg, textColor = InkNavy)
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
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
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_report_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(AquaSeafoam, CircleShape)
                        .border(1.5.dp, InkNavy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = InkNavy,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Laporan Mingguan",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavy
                    )
                    Text(
                        text = "$topicsPlayedLast7Days topik dalam 7 hari · $dueReviewCount siap diulang",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CanvasParent, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .border(1.dp, BorderCool, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Saran untuk $childName: $recommendationText",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavy
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HahoButton(
                    text = "Bagikan",
                    onClick = onShareText,
                    fillColor = SurfaceMuted,
                    textColor = InkNavy,
                    borderColor = BorderCool,
                    leadingIcon = Icons.Rounded.Share,
                    shadowSize = 0.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_weekly_report_button")
                )
                HahoButton(
                    text = "Simpan PDF",
                    onClick = onPrintPdf,
                    fillColor = SunnyYellow,
                    textColor = InkNavy,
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
internal fun SchoolTypeSpotlightCard(
    schoolType: String,
    childName: String,
    onSelectSchoolType: (SchoolType) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSchoolType = SchoolType.fromId(schoolType)
    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jenis Sekolah",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy
                    )
                    Text(
                        text = if (childName.isBlank()) {
                            "Menyesuaikan pelajaran untuk anak yang aktif"
                        } else {
                            "Jalur belajar untuk $childName"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                HahoStickerBadge(
                    text = activeSchoolType.label,
                    fillColor = if (activeSchoolType == SchoolType.SWASTA_ISLAM) SageMint else SunnyYellow,
                    textColor = InkNavy
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SchoolType.entries.forEach { option ->
                    val selected = option == activeSchoolType
                    val fill = if (selected) {
                        if (option == SchoolType.SWASTA_ISLAM) SageMint else SunnyYellow
                    } else {
                        CanvasParent
                    }
                    HahoTile(
                        fillColor = fill,
                        borderColor = if (selected) InkNavy else BorderCool,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = if (selected) HahoTokens.ShadowSmall else 0.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onSelectSchoolType(option) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 74.dp)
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkNavy,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Aktif",
                                        tint = InkNavy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) InkNavy.copy(alpha = 0.85f) else InkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExtraSubjectsSpotlightCard(
    childName: String,
    arabicEnabled: Boolean,
    bainaYadaikEnabled: Boolean,
    onToggleArabic: (Boolean) -> Unit,
    onToggleBainaYadaik: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pelajaran Tambahan & Kitab",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy
                    )
                    Text(
                        text = if (childName.isBlank()) "Tampilkan sesuai kebutuhan anak" else "Atur materi tambahan untuk $childName",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                HahoStickerBadge(
                    text = "Semua Usia",
                    fillColor = AquaSeafoam,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    iconTint = InkNavy,
                    textColor = InkNavy
                )
            }

            // Highlighted: Al-Arabiyyah Baina Yadaik (Jilid 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (bainaYadaikEnabled) AquaSeafoam.copy(alpha = 0.45f) else CanvasParent,
                        RoundedCornerShape(HahoTokens.RadiusMedium)
                    )
                    .border(
                        width = if (bainaYadaikEnabled) 1.5.dp else 1.dp,
                        color = if (bainaYadaikEnabled) ForestTeal else BorderCool,
                        shape = RoundedCornerShape(HahoTokens.RadiusMedium)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Al-Arabiyyah Baina Yadaik (Jilid 1)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy
                    )
                    Text(
                        text = if (bainaYadaikEnabled) {
                            "Aktif di layar anak · 16 Unit Percakapan + 2 Ujian"
                        } else {
                            "Kitab percakapan bahasa Arab lengkap (Unit 1–16) untuk semua usia"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Switch(
                    checked = bainaYadaikEnabled,
                    onCheckedChange = onToggleBainaYadaik,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = InkNavy,
                        uncheckedTrackColor = SurfaceWhite,
                        uncheckedBorderColor = BorderCool
                    ),
                    modifier = Modifier.testTag("toggle_baina_yadaik_switch")
                )
            }

            // Bahasa Arab SD switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bahasa Arab SD (KMA)",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkNavy
                    )
                    Text(
                        text = if (arabicEnabled) "Tampil di daftar pelajaran anak" else "Tidak tampil di daftar pelajaran anak",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Switch(
                    checked = arabicEnabled,
                    onCheckedChange = onToggleArabic,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = PeriwinkleBlue,
                        uncheckedThumbColor = InkNavy,
                        uncheckedTrackColor = SurfaceWhite,
                        uncheckedBorderColor = BorderCool
                    ),
                    modifier = Modifier.testTag("toggle_arabic_switch")
                )
            }
        }
    }
}

@Composable
internal fun FamilyPrintAndCoPlayCard(
    childName: String,
    onPrintWorksheet: () -> Unit,
    onPrintCertificate: () -> Unit,
    onOpenCoPlay: () -> Unit,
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
            .testTag("parent_print_coplay_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ParentSectionLabel(
                title = "Paket Cetak & Belajar Bareng",
                subtitle = "Lembar latihan khusus $childName, sertifikat penghargaan, dan kartu obrolan keluarga"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HahoButton(
                    text = "Lembar Latihan",
                    onClick = onPrintWorksheet,
                    fillColor = PastelSky,
                    textColor = InkNavy,
                    leadingIcon = Icons.Rounded.Print,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("parent_print_worksheet_btn")
                )
                HahoButton(
                    text = "Sertifikat Anak",
                    onClick = onPrintCertificate,
                    fillColor = PastelButter,
                    textColor = InkNavy,
                    leadingIcon = Icons.Rounded.EmojiEvents,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("parent_print_certificate_btn")
                )
            }
            HahoButton(
                text = "Buka Kartu Obrolan Belajar Bareng",
                onClick = onOpenCoPlay,
                fillColor = PastelMint,
                textColor = InkNavy,
                leadingIcon = Icons.Rounded.People,
                shadowSize = HahoTokens.ShadowSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parent_open_coplay_btn")
            )
        }
    }
}

@Composable
internal fun UpcomingTopicsCard(
    upcoming: List<UpcomingTopicItem>,
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    pinnedTopicIds: Set<String> = emptySet(),
    onTogglePin: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ParentSectionLabel(
            title = "Rekomendasi Topik Berikutnya",
            subtitle = "Ketuk untuk membuka materi; tombol Kembali mengembalikan ke sini"
        )

        if (upcoming.isEmpty()) {
            HahoTile(
                fillColor = SageMint,
                borderColor = BorderCool,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = 1.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = InkNavy)
                    Text(
                        text = "Masyaallah! Semua topik di fase ini sudah pernah dituntaskan. Anak dapat mengulang dengan soal baru.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = InkNavy
                    )
                }
            }
        } else {
            HahoTile(
                fillColor = SurfaceWhite,
                borderColor = BorderCool,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = 1.dp,
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val displayed = upcoming.take(5)
                    displayed.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clickable {
                                    onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("upcoming_topic_${item.topic.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${item.subject.label} · Kelas ${item.topic.kelas}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkMuted
                                )
                                Text(
                                    text = item.topic.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val isPinned = item.topic.id in pinnedTopicIds
                            Box(
                                modifier = Modifier
                                    .size(HahoTokens.TouchTargetMin)
                                    .clip(CircleShape)
                                    .background(if (isPinned) PastelSky else SurfaceMuted, CircleShape)
                                    .border(1.5.dp, if (isPinned) InkNavy else BorderCool, CircleShape)
                                    .clickable { onTogglePin(item.topic.id) }
                                    .testTag("pin_topic_${item.topic.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isPinned) "Lepas tanda persiapan ulangan" else "Tandai untuk persiapan ulangan",
                                    tint = InkNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(SunnyYellow, CircleShape)
                                    .border(1.5.dp, InkNavy, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Buka materi",
                                    tint = InkNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < displayed.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = BorderCool,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Decluttered Capaian per Mata Pelajaran accordion: collapses long CP element lists into
 * clean per-subject summary rows so parents only expand the subject they want to inspect.
 */
@Composable
internal fun CpProgressAccordionSection(
    availableSubjects: List<SubjectKey>,
    activeFase: String,
    elements: List<CpElementSummary>,
    modifier: Modifier = Modifier
) {
    val grouped = remember(elements, availableSubjects) {
        val bySubj = elements.groupBy { it.subject }
        availableSubjects.mapNotNull { subj ->
            val list = bySubj[subj].orEmpty()
            if (list.isEmpty()) null else subj to list
        }
    }
    var expandedSubjectId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ParentSectionLabel(
            title = "Capaian Kurikulum per Pelajaran",
            subtitle = "Ketuk pelajaran untuk melihat rincian elemen"
        )

        if (grouped.isEmpty()) {
            HahoTile(
                fillColor = SurfaceWhite,
                borderColor = BorderCool,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = 1.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada data capaian untuk fase ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            return
        }

        HahoTile(
            fillColor = SurfaceWhite,
            borderColor = BorderCool,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = 1.dp,
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                grouped.forEachIndexed { idx, (subject, subjectElements) ->
                    val completed = subjectElements.sumOf { it.completedTopics }
                    val total = subjectElements.sumOf { it.totalTopics }
                    val ratio = if (total > 0) completed.toFloat() / total else 0f
                    val avgMastery = subjectElements.mapNotNull { it.averageMasteryPercent }
                        .takeIf { it.isNotEmpty() }
                        ?.average()
                        ?.toInt()
                    val isExpanded = expandedSubjectId == subject.id

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable {
                                    expandedSubjectId = if (isExpanded) null else subject.id
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("cp_subject_row_${subject.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(subjectAccentColor(subject), CircleShape)
                                    .border(1.dp, InkNavy, CircleShape)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = subject.displayLabelFor(activeFase),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = buildString {
                                            append("$completed/$total topik")
                                            if (avgMastery != null) append(" · $avgMastery%")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkMuted
                                    )
                                }
                                HahoProgressBar(
                                    progress = ratio,
                                    fillColor = subjectAccentColor(subject),
                                    height = 8.dp
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Tutup rincian" else "Lihat rincian",
                                tint = InkNavy,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CanvasParent)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subjectElements.forEach { summary ->
                                    val elemRatio = if (summary.totalTopics > 0) {
                                        summary.completedTopics.toFloat() / summary.totalTopics
                                    } else 0f
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(SurfaceWhite, RoundedCornerShape(HahoTokens.RadiusMedium))
                                            .border(1.dp, BorderCool, RoundedCornerShape(HahoTokens.RadiusMedium))
                                            .padding(12.dp)
                                            .testTag("cp_element_card_${summary.elementId}"),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = summary.elementName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkNavy,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${summary.completedTopics}/${summary.totalTopics} topik",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                        HahoProgressBar(
                                            progress = elemRatio,
                                            fillColor = AquaPrimary,
                                            height = 8.dp
                                        )
                                        Text(
                                            text = summary.cpText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (idx < grouped.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = BorderCool,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated PAI review & approval tab (separated cleanly out of Kurikulum).
 */
@Composable
internal fun PaiReviewTabSection(
    paiReviewTopics: List<UpcomingTopicItem>,
    paiParentApproved: Boolean,
    selectedKelas: Int,
    onTogglePaiApproved: (Boolean) -> Unit,
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prioritized = remember(paiReviewTopics, selectedKelas) {
        paiReviewTopics.sortedWith(
            compareBy<UpcomingTopicItem>(
                { if (it.topic.kelas == selectedKelas) 0 else 1 },
                { it.topic.kelas },
                { it.topic.order }
            )
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HahoTile(
            fillColor = SurfaceWhite,
            borderColor = BorderCool,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = 1.dp,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(SageMint, CircleShape)
                                .border(1.5.dp, InkNavy, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = InkNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Tinjauan Orang Tua: PAI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkNavy
                            )
                            Text(
                                text = "Materi akidah, akhlak, adab & ibadah yang aman untuk anak",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                    HahoStickerBadge(
                        text = if (paiParentApproved) "Aktif" else "Menunggu",
                        fillColor = if (paiParentApproved) SageMint else SunnyYellow,
                        textColor = InkNavy
                    )
                }

                Text(
                    text = "Silakan tinjau topik di bawah terlebih dahulu. Jika sudah sesuai, aktifkan agar pelajaran PAI muncul di layar belajar anak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                HahoButton(
                    text = if (paiParentApproved) "Sembunyikan PAI dari Anak" else "Setujui & Tampilkan PAI",
                    onClick = { onTogglePaiApproved(!paiParentApproved) },
                    fillColor = if (paiParentApproved) BlushPeach else ChartreuseLime,
                    textColor = InkNavy,
                    shadowSize = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_pai_approval_button")
                )
            }
        }

        ParentSectionLabel(
            title = "Materi PAI untuk Ditinjau (${prioritized.size})",
            subtitle = "Ketuk salah satu topik untuk membaca isinya"
        )

        if (prioritized.isEmpty()) {
            HahoTile(
                fillColor = SurfaceWhite,
                borderColor = BorderCool,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = 1.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada materi PAI untuk ditinjau pada fase ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        } else {
            HahoTile(
                fillColor = SurfaceWhite,
                borderColor = BorderCool,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = 1.dp,
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    prioritized.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("pai_preview_${item.topic.id}"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Kelas ${item.topic.kelas} · ${item.elementName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                Text(
                                    text = item.topic.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkNavy,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            HahoStickerBadge(
                                text = "Tinjau →",
                                fillColor = PaperWarm,
                                textColor = InkNavy
                            )
                        }
                        if (idx < prioritized.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = BorderCool,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ParentPortfolioPreviewSection(
    portfolio: List<PortfolioEntryEntity>,
    decodeStrokes: (String) -> List<CanvasStroke>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ParentSectionLabel(
            title = "Karya Seni Anak (${portfolio.size})",
            subtitle = "Hasil gambar dan catatan refleksi anak"
        )
        if (portfolio.isEmpty()) {
            HahoTile(
                fillColor = SurfaceWhite,
                borderColor = BorderCool,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = 1.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada karya Seni Rupa yang disimpan. Karya anak akan muncul otomatis di sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        } else {
            portfolio.take(3).forEach { entry ->
                PortfolioArtworkCard(entry = entry, decodeStrokes = decodeStrokes)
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
            borderColor = BorderCool,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = 1.dp,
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
                            .background(SunnyYellow, CircleShape)
                            .border(1.5.dp, InkNavy, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = InkNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mode Tanpa Akun",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Data tersimpan di perangkat ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HahoStickerBadge(text = "Lokal", fillColor = SunnyYellow, textColor = InkNavy)
                }

                if (!compact) {
                    Text(
                        text = "Catatan belajar anak aman di perangkat ini. Masuk dengan Google jika ingin mencadangkan dan menyamakan data ke ponsel atau tablet lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }

                HahoButton(
                    text = "Masuk dengan Google",
                    onClick = onSignInGoogle,
                    fillColor = SunnyYellow,
                    textColor = InkNavy,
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
        CloudSyncStatus.Syncing -> Triple("Menyinkronkan...", SunnyYellow, Icons.Rounded.Sync)
        is CloudSyncStatus.Synced -> {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(syncStatus.syncedAtMillis))
            Triple("Tersimpan $timeStr", SageMint, Icons.Rounded.CloudDone)
        }
        is CloudSyncStatus.Error -> Triple("Tanpa Internet", BlushPeach, Icons.Rounded.CloudOff)
    }

    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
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
                        .border(1.5.dp, InkNavy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = InkNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { "Akun Google Orang Tua" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = email.ifBlank { "Tersambung ke akun Google" },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HahoStickerBadge(text = statusLabel, fillColor = statusBg, textColor = InkNavy)
            }

            if (syncStatus is CloudSyncStatus.Error) {
                Text(
                    text = syncStatus.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }

            if (compact) {
                HahoButton(
                    text = if (syncStatus == CloudSyncStatus.Syncing) "Menyinkronkan..." else "Sinkronkan Sekarang",
                    onClick = onSyncNow,
                    enabled = syncStatus != CloudSyncStatus.Syncing,
                    fillColor = SageMint,
                    textColor = InkNavy,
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
                    color = InkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoButton(
                        text = if (syncStatus == CloudSyncStatus.Syncing) "Menyinkronkan..." else "Sinkronkan",
                        onClick = onSyncNow,
                        enabled = syncStatus != CloudSyncStatus.Syncing,
                        fillColor = SageMint,
                        textColor = InkNavy,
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
                        fillColor = BlushPeach,
                        textColor = InkNavy,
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
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsActionRow(
                icon = Icons.Rounded.People,
                iconBg = SageMint,
                title = "Kelola Profil Anak",
                subtitle = "$activeChildName aktif · $childCount profil tersimpan",
                onClick = onOpenChildProfiles,
                testTag = "parent_switch_child_button"
            )
            HorizontalDivider(thickness = 1.dp, color = BorderCool, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.School,
                iconBg = SunnyYellow,
                title = "Ubah Kelas Belajar",
                subtitle = "Saat ini Kelas $selectedKelas SD (Fase $activeFase)",
                onClick = onChangeGrade,
                testTag = "parent_change_grade_button"
            )
            HorizontalDivider(thickness = 1.dp, color = BorderCool, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Key,
                iconBg = AquaSeafoam,
                title = "Ubah PIN Orang Tua",
                subtitle = "Kunci 4 angka untuk melindungi pengaturan",
                onClick = onChangePin,
                testTag = "parent_change_pin_button"
            )
            HorizontalDivider(thickness = 1.dp, color = BorderCool, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.RestartAlt,
                iconBg = BlushPeach,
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
            borderColor = BorderCool,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Atur Ulang Profil $childName?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkNavy
                )
                Text(
                    text = "Semua bintang, stiker, karya seni, dan capaian belajar $childName akan dihapus agar bisa mulai dari awal. Profil anak lain tetap aman.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HahoButton(
                        text = "Batal",
                        onClick = onDismiss,
                        fillColor = SurfaceMuted,
                        textColor = InkNavy,
                        borderColor = BorderCool,
                        shadowSize = 0.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_reset_profile_button")
                    )
                    HahoButton(
                        text = "Ya, Atur Ulang",
                        onClick = onConfirmReset,
                        fillColor = BlushPeach,
                        textColor = InkNavy,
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
                .border(1.5.dp, InkNavy, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkNavy,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = InkNavy
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkMuted,
            modifier = Modifier.size(20.dp)
        )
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
    SubjectKey.BAINA_YADAIK -> AquaSeafoam
}
