package com.example.ui.screens

import com.example.ui.components.CappedFontScale
import com.example.ui.components.isScreenTooTightForText
import com.example.ui.components.FitText
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import com.example.data.PlayTicketEngine
import com.example.data.SusunBatikPlayState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.SchoolType
import com.example.data.SubjectKey
import com.example.data.cloud.CloudSyncStatus
import com.example.data.local.PortfolioEntryEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.ui.CpElementSummary
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.SoftTapEdge
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralPink
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClayPeachTint
import com.example.ui.theme.ClayPeachTintLip
import com.example.ui.theme.ClaySkyBlue
import com.example.ui.theme.ClaySkyLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ClayTealTint
import com.example.ui.theme.ClayTealTintLip
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Narrower than this (at normal text size) a section header has no room for its badge. */
private val ACCORDION_BADGE_BESIDE = 420.dp

@Composable
internal fun ParentAccordionSection(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconBg: Color = ClaySkyTint,
    iconLip: Color = ClaySkyTintLip,
    badgeText: String? = null,
    badgeBg: Color = ClaySunnyTint,
    badgeLip: Color = ClaySunnyTintLip,
    initiallyExpanded: Boolean = false,
    testTag: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    // Inside the card's edge and round corners, so the header never paints over them.
    val headerShape = if (expanded) RoundedCornerShape(topStart = 21.dp, topEnd = 21.dp) else RoundedCornerShape(21.dp)
    val headerBg = if (expanded) ClayCreamCanvas.copy(alpha = 0.72f) else Color.Transparent

    val badge: @Composable () -> Unit = {
        if (!badgeText.isNullOrBlank()) {
            ClayGlassPill(
                text = badgeText,
                fillColor = badgeBg,
                lipColor = badgeLip,
                textColor = ClayCocoa
            )
        }
    }
    // At normal size the badge always sits beside the words.
    val badgeBelow = isScreenTooTightForText(ACCORDION_BADGE_BESIDE)

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 22.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(0.dp),
        showGlossStripe = false,
        rimColor = SoftTapEdge,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(HahoTokens.OutlineHairline)
                    .clip(headerShape)
                    .background(headerBg)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clayGlassSurface(
                            fillColor = iconBg,
                            lipColor = iconLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FitText(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 2,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!subtitle.isNullOrBlank()) {
                        FitText(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            maxLines = 2
                        )
                    }
                    if (badgeBelow) badge()
                }

                if (!badgeBelow) badge()

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            if (expanded) ClayCocoa else ClayCreamCanvas,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Tutup bagian $title" else "Buka bagian $title",
                        tint = if (expanded) SurfaceWhite else ClayCocoa,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.7f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = HahoTokens.OutlineHairline, end = HahoTokens.OutlineHairline, bottom = HahoTokens.OutlineHairline)
                            .clip(RoundedCornerShape(bottomStart = 21.dp, bottomEnd = 21.dp))
                            .background(ClayCreamCanvas.copy(alpha = 0.45f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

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
            color = ClayCocoa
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                    iconBg = ClayMintTint,
                    iconLip = ClayMintTintLip,
                    value = "$completedTopics / $totalTopics",
                    label = "Topik Selesai",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    iconBg = ClaySkyTint,
                    iconLip = ClaySkyTintLip,
                    value = "$avgMastery%",
                    label = "Rata-rata Penguasaan",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCell(
                    icon = Icons.Rounded.Star,
                    iconBg = ClaySunnyTint,
                    iconLip = ClaySunnyTintLip,
                    value = "$totalStars ★",
                    label = "Bintang · $totalStickers Stiker",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Rounded.Palette,
                    iconBg = ClayLavenderTint,
                    iconLip = ClayLavenderTintLip,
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
    iconLip: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clayGlassSurface(
                    fillColor = iconBg,
                    lipColor = iconLip,
                    cornerRadius = 14.dp,
                    lipHeight = 3.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ClayCocoa,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = ClayCocoa,
            maxLines = 1,
            softWrap = false
        )
        FitText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = InkMuted,
            maxLines = 2
        )
    }
}

@Composable
internal fun ActiveTrackOverviewStrip(
    schoolType: String,
    bainaYadaikEnabled: Boolean,
    paiParentApproved: Boolean,
    mengajiEnabled: Boolean = false,
    onGoToKurikulum: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSchool = SchoolType.fromId(schoolType)
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Jalur Belajar Aktif",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )
            QuickStatusRow(
                label = "Jenis Sekolah",
                value = activeSchool.label,
                badgeBg = if (activeSchool == SchoolType.SWASTA_ISLAM) ClayMintTint else ClaySunnyTint,
                badgeLip = if (activeSchool == SchoolType.SWASTA_ISLAM) ClayMintTintLip else ClaySunnyTintLip,
                onClick = onGoToKurikulum
            )
            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f))
            QuickStatusRow(
                label = "PAI dan Budi Pekerti",
                value = "Selalu Aktif",
                badgeBg = ClayTealTint,
                badgeLip = ClayTealTintLip,
                onClick = onGoToKurikulum
            )
            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f))
            QuickStatusRow(
                label = "Al-Arabiyyah Baina Yadaik",
                value = if (bainaYadaikEnabled) "Aktif" else "Belum Aktif",
                badgeBg = if (bainaYadaikEnabled) ClaySkyTint else ClayCreamCanvas,
                badgeLip = if (bainaYadaikEnabled) ClaySkyTintLip else ClayCardLip,
                onClick = onGoToKurikulum
            )
            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f))
            QuickStatusRow(
                label = "Mengaji · Qaidah Madaniyyah & Nooraniyyah",
                value = if (mengajiEnabled) "Aktif" else "Belum Aktif",
                badgeBg = if (mengajiEnabled) ClayMintTint else ClayCreamCanvas,
                badgeLip = if (mengajiEnabled) ClayMintTintLip else ClayCardLip,
                onClick = onGoToKurikulum
            )
        }
    }
}

@Composable
private fun QuickStatusRow(
    label: String,
    value: String,
    badgeBg: Color,
    badgeLip: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HahoTokens.TouchTargetMin)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ClayCocoa,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ClayGlassPill(
                text = value,
                fillColor = badgeBg,
                lipColor = badgeLip,
                textColor = ClayCocoa
            )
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                        .size(38.dp)
                        .clayGlassSurface(
                            fillColor = ClaySkyTint,
                            lipColor = ClaySkyTintLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Laporan Mingguan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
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
                    .clayGlassSurface(
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        cornerRadius = 16.dp,
                        lipHeight = 2.dp
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = "Saran untuk $childName: $recommendationText",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayCocoa
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayGlassButton(
                    text = "Bagikan",
                    onClick = onShareText,
                    fillColor = ClaySkyTint,
                    lipColor = ClaySkyTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Share,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("share_weekly_report_button")
                )
                ClayGlassButton(
                    text = "Simpan PDF",
                    onClick = onPrintPdf,
                    fillColor = ClaySunnyYellow,
                    lipColor = ClaySunnyLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Print,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                        text = "Jenis Sekolah",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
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
                ClayGlassPill(
                    text = activeSchoolType.label,
                    fillColor = if (activeSchoolType == SchoolType.SWASTA_ISLAM) ClayMintTint else ClaySunnyTint,
                    lipColor = if (activeSchoolType == SchoolType.SWASTA_ISLAM) ClayMintTintLip else ClaySunnyTintLip,
                    textColor = ClayCocoa
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SchoolType.entries.forEach { option ->
                    val selected = option == activeSchoolType
                    val (fill, lip) = if (selected) {
                        if (option == SchoolType.SWASTA_ISLAM) ClayMintTint to ClayMintLip else ClaySunnyTint to ClaySunnyLip
                    } else {
                        ClayCreamCanvas to ClayCardLip
                    }
                    ClayGlassCard(
                        fillColor = fill,
                        lipColor = lip,
                        cornerRadius = 18.dp,
                        lipHeight = if (selected) 4.dp else 2.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onSelectSchoolType(option) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .testTag("school_type_${option.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FitText(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Aktif",
                                        tint = ClayCocoa,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            FitText(
                                text = option.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ClayCocoa.copy(alpha = 0.85f) else InkMuted,
                                maxLines = 2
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
    selectedKelas: Int,
    paiParentApproved: Boolean,
    paiReviewTopics: List<UpcomingTopicItem>,
    arabicEnabled: Boolean,
    bainaYadaikEnabled: Boolean,
    japaneseEnabled: Boolean = false,
    mengajiEnabled: Boolean = false,
    onTogglePaiApproved: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit,
    onToggleBainaYadaik: (Boolean) -> Unit,
    onToggleJapanese: (Boolean) -> Unit = {},
    onToggleMengaji: (Boolean) -> Unit = {},
    onLaunchTopic: (SubjectKey, CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPaiTopics by rememberSaveable { mutableStateOf(false) }
    val prioritizedPai = remember(paiReviewTopics, selectedKelas) {
        paiReviewTopics.sortedWith(
            compareBy<UpcomingTopicItem>(
                { if (it.topic.kelas == selectedKelas) 0 else 1 },
                { it.topic.kelas },
                { it.topic.order }
            )
        )
    }

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                        text = "Pelajaran Pilihan & Agama",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (childName.isBlank()) "Tampilkan sesuai kebutuhan anak" else "Atur materi untuk $childName",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                ClayGlassPill(
                    text = "Kurikulum",
                    fillColor = ClayTealTint,
                    lipColor = ClayTealTintLip,
                    textColor = ClayCocoa,
                    icon = Icons.AutoMirrored.Rounded.MenuBook
                )
            }

            // 1. PAI dan Budi Pekerti (always ON, with expandable topic review)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = ClayTealTint,
                        lipColor = ClayTealTintLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = rememberPicture(id = R.drawable.clay_subj_pai),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(38.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "PAI dan Budi Pekerti",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = "Selalu aktif · Akidah, akhlak, adab & ibadah",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    ClayGlassPill(
                        text = "Aktif",
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa,
                        modifier = Modifier.testTag("pai_always_on_badge")
                    )
                }

                if (prioritizedPai.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ClayGlassWhite.copy(alpha = 0.72f))
                            .border(HahoTokens.OutlineHairline, SoftTapEdge, RoundedCornerShape(14.dp))
                            .clickable { showPaiTopics = !showPaiTopics }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("toggle_pai_topics_preview"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tinjau Materi PAI (${prioritizedPai.size} topik)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ClayCocoa
                        )
                        Icon(
                            imageVector = if (showPaiTopics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showPaiTopics) "Tutup daftar materi PAI" else "Buka daftar materi PAI",
                            tint = ClayCocoa,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = showPaiTopics) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ClayGlassWhite)
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            prioritizedPai.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable {
                                            onLaunchTopic(item.subject, item.topic, item.elementId, item.elementName)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("pai_preview_${item.topic.id}"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kelas ${item.topic.kelas} · ${item.elementName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                        FitText(
                                            text = item.topic.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ClayCocoa,
                                            maxLines = 2
                                        )
                                    }
                                    ClayGlassPill(
                                        text = "Tinjau",
                                        fillColor = ClayCreamCanvas,
                                        lipColor = ClayCardLip,
                                        textColor = ClayCocoa
                                    )
                                }
                                if (idx < prioritizedPai.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = ClayCardLip.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Al-Arabiyyah Baina Yadaik (Jilid 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = if (bainaYadaikEnabled) ClayMintTint else ClayCreamCanvas,
                        lipColor = if (bainaYadaikEnabled) ClayMintTintLip else ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp,
                        tappable = true
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_subj_baina),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Al-Arabiyyah Baina Yadaik",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (bainaYadaikEnabled) {
                            "Aktif · 16 Unit Percakapan + 2 Ujian"
                        } else {
                            "Kitab percakapan bahasa Arab lengkap (Unit 1–16)"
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
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan Bahasa Arab Baina Yadaik" }
                        .testTag("toggle_baina_yadaik_switch")
                )
            }

            // 3. Bahasa Arab SD (KMA)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = if (arabicEnabled) ClayAmberTint else ClayCreamCanvas,
                        lipColor = if (arabicEnabled) ClayAmberTintLip else ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp,
                        tappable = true
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_subj_arab),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bahasa Arab SD (KMA)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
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
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan Bahasa Arab" }
                        .testTag("toggle_arabic_switch")
                )
            }

            // 4. Bahasa Jepang Dasar SD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = if (japaneseEnabled) com.example.ui.theme.ClaySakuraTint else ClayCreamCanvas,
                        lipColor = if (japaneseEnabled) com.example.ui.theme.ClaySakuraTintLip else ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_subj_jepang),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bahasa Jepang Dasar SD",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (japaneseEnabled) {
                            "Aktif · Sapaan, angka, hiragana & katakana"
                        } else {
                            "Pelajaran pilihan: kosakata sopan, hiragana & katakana dasar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Switch(
                    checked = japaneseEnabled,
                    onCheckedChange = onToggleJapanese,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = com.example.ui.theme.ClaySakuraAccent,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan Bahasa Jepang" }
                        .testTag("toggle_japanese_switch")
                )
            }

            // 5. Mengaji · Qaidah Madaniyyah & Nooraniyyah
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = if (mengajiEnabled) ClayMintTint else ClayCreamCanvas,
                        lipColor = if (mengajiEnabled) ClaySunnyLip else ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp,
                        tappable = true
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.clay_subj_mengaji),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Mengaji · Qaidah Madaniyyah & Nooraniyyah",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (mengajiEnabled) {
                            "Aktif · Latihan membaca Qaidah Madaniyyah & Nooraniyyah tanpa internet"
                        } else {
                            "Latihan membaca Qaidah Madaniyyah & Nooraniyyah tanpa internet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Switch(
                    checked = mengajiEnabled,
                    onCheckedChange = onToggleMengaji,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan Mengaji" }
                        .testTag("toggle_mengaji_switch")
                )
            }
        }
    }
}

@Composable
internal fun SoundEffectsToggleCard(
    sfxEnabled: Boolean,
    onToggleSfx: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("parent_sfx_toggle_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ParentSectionLabel(
                title = "Efek Suara Tombol",
                subtitle = "Suara empuk saat mengetuk tombol, kartu, dan stiker (otomatis pelan saat suara guru berbicara)"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(true to "Nyala", false to "Mati").forEach { (value, label) ->
                    val selected = sfxEnabled == value
                    ClayGlassButton(
                        text = label,
                        onClick = { onToggleSfx(value) },
                        fillColor = if (selected) ClayMintGreen else ClayCreamCanvas,
                        lipColor = if (selected) ClayMintLip else ClayCardLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(if (value) "sfx_toggle_on" else "sfx_toggle_off")
                    )
                }
            }
        }
    }
}

/** Switches and shared daily limit for the mini games, for the active child. */
@Composable
internal fun SusunBatikSettingsCard(
    state: SusunBatikPlayState,
    onToggle: (Boolean) -> Unit,
    onSelectLimit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    congklakState: SusunBatikPlayState = SusunBatikPlayState(),
    onToggleCongklak: (Boolean) -> Unit = {},
    engklekState: SusunBatikPlayState = SusunBatikPlayState(),
    onToggleEngklek: (Boolean) -> Unit = {},
    layanganState: SusunBatikPlayState = SusunBatikPlayState(),
    onToggleLayangan: (Boolean) -> Unit = {},
    damdamanState: SusunBatikPlayState = SusunBatikPlayState(),
    onToggleDamdaman: (Boolean) -> Unit = {},
    kelerengState: SusunBatikPlayState = SusunBatikPlayState(),
    onToggleKelereng: (Boolean) -> Unit = {},
    bolaBekelState: SusunBatikPlayState = SusunBatikPlayState(),
    onToggleBolaBekel: (Boolean) -> Unit = {},
    onToggleFreePlay: (Boolean) -> Unit = {}
) {
    val anyEnabled = state.enabled || congklakState.enabled || engklekState.enabled ||
        layanganState.enabled || damdamanState.enabled || kelerengState.enabled ||
        bolaBekelState.enabled
    ClayGlassCard(
        fillColor = if (anyEnabled) ClayMintTint else ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("parent_susun_batik_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.batik_tile_kawung),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Susun Batik",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (state.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Susun Batik" }
                        .testTag("toggle_susun_batik_switch")
                        .semantics { contentDescription = "Main Susun Batik" }
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.cgk_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Congklak",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (congklakState.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = congklakState.enabled,
                    onCheckedChange = onToggleCongklak,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Congklak" }
                        .testTag("toggle_congklak_switch")
                        .semantics { contentDescription = "Main Congklak" }
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.egk_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Engklek",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (engklekState.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = engklekState.enabled,
                    onCheckedChange = onToggleEngklek,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Engklek" }
                        .testTag("toggle_engklek_switch")
                        .semantics { contentDescription = "Main Engklek" }
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.lyg_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Layangan",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (layanganState.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = layanganState.enabled,
                    onCheckedChange = onToggleLayangan,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Layangan" }
                        .testTag("toggle_layangan_switch")
                        .semantics { contentDescription = "Main Layangan" }
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.dmd_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Dam-daman",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (damdamanState.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = damdamanState.enabled,
                    onCheckedChange = onToggleDamdaman,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Dam-daman" }
                        .testTag("toggle_damdaman_switch")
                        .semantics { contentDescription = "Main Dam-daman" }
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.klr_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Kelereng",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (kelerengState.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = kelerengState.enabled,
                    onCheckedChange = onToggleKelereng,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Kelereng" }
                        .testTag("toggle_kelereng_switch")
                        .semantics { contentDescription = "Main Kelereng" }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberPicture(id = R.drawable.bkl_tile),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Main Bola Bekel",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = if (bolaBekelState.enabled) {
                            "Aktif · Muncul di Studio Belajar"
                        } else {
                            "Tidak aktif · Disembunyikan dari Studio Belajar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ClayCocoa
                    )
                }
                Switch(
                    checked = bolaBekelState.enabled,
                    onCheckedChange = onToggleBolaBekel,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Aktifkan permainan Bola Bekel" }
                        .testTag("toggle_bola_bekel_switch")
                        .semantics { contentDescription = "Main Bola Bekel" }
                )
            }
            Text(
                text = if (anyEnabled) {
                    "Aktif · Tiket main didapat setelah Misi Harian atau topik baru selesai"
                } else {
                    "Tidak aktif · Permainan tidak muncul di Studio Belajar"
                },
                style = MaterialTheme.typography.bodySmall,
                color = ClayCocoa
            )
            if (anyEnabled) {
                HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Main Bebas (Tanpa Tiket)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = if (state.freePlay) {
                                "Aktif · Semua permainan bisa dibuka bebas untuk dicoba"
                            } else {
                                "Mati · Anak perlu tiket main dan mengikuti batas harian"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ClayCocoa
                        )
                    }
                    Switch(
                        checked = state.freePlay,
                        onCheckedChange = onToggleFreePlay,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SurfaceWhite,
                            checkedTrackColor = ForestTeal,
                            uncheckedThumbColor = ClayCocoa,
                            uncheckedTrackColor = ClayGlassWhite,
                            uncheckedBorderColor = SoftTapEdge
                        ),
                        modifier = Modifier
                            .semantics { contentDescription = "Aktifkan Main Bebas tanpa tiket" }
                            .testTag("toggle_mini_game_free_play_switch")
                            .semantics { contentDescription = "Main Bebas (Tanpa Tiket)" }
                    )
                }
            }
            if (anyEnabled && !state.freePlay) {
                Text(
                    text = "Batas main per hari",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ClayCocoa
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlayTicketEngine.DAILY_LIMIT_CHOICES.forEach { limit ->
                        val selected = state.dailyLimit == limit
                        val shape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(shape)
                                .background(if (selected) ClayMintGreen else ClayCreamCanvas)
                                .border(if (selected) 2.dp else 1.dp, if (selected) ClayCocoa else SoftTapEdge, shape)
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelectLimit(limit) },
                                    role = Role.RadioButton
                                )
                                .testTag("susun_batik_limit_$limit")
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = ClayCocoa,
                                modifier = Modifier.size(20.dp)
                            )
                            CappedFontScale {
                                FitText(
                                    text = "$limit permainan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ClayCocoa
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PracticeSessionSizeCard(
    sessionSize: Int,
    onSelectSessionSize: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("parent_session_size_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ParentSectionLabel(
                title = "Jumlah Soal per Sesi",
                subtitle = "Atur banyak soal saat anak membuka satu topik latihan (bawaan: 15 soal)"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.example.data.DynamicQuestionEngine.ALLOWED_SESSION_SIZES.forEach { count ->
                    val selected = sessionSize == count
                    ClayGlassButton(
                        text = "$count soal",
                        onClick = { onSelectSessionSize(count) },
                        fillColor = if (selected) ClayMintGreen else ClayCreamCanvas,
                        lipColor = if (selected) ClayMintLip else ClayCardLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("session_size_$count")
                    )
                }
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayGlassButton(
                    text = "Latihan PDF",
                    onClick = onPrintWorksheet,
                    fillColor = ClaySkyTint,
                    lipColor = ClaySkyTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.Print,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("parent_print_worksheet_btn")
                )
                ClayGlassButton(
                    text = "Sertifikat",
                    onClick = onPrintCertificate,
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.EmojiEvents,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("parent_print_certificate_btn")
                )
            }
            ClayGlassButton(
                text = "Kartu Obrolan Keluarga",
                onClick = onOpenCoPlay,
                fillColor = ClayMintTint,
                lipColor = ClayMintTintLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.People,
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
            ClayGlassCard(
                fillColor = ClayMintTint,
                lipColor = ClayMintTintLip,
                cornerRadius = 20.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ClayCocoa)
                    Text(
                        text = "Masyaallah! Semua topik di fase ini sudah pernah dituntaskan. Anak dapat mengulang dengan soal baru.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ClayCocoa
                    )
                }
            }
        } else {
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = 24.dp,
                lipHeight = 4.dp,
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
                                    color = ClayCocoa
                                )
                            }
                            val isPinned = item.topic.id in pinnedTopicIds
                            Box(
                                modifier = Modifier
                                    .size(HahoTokens.TouchTargetMin)
                                    .clayGlassSurface(
                                        fillColor = if (isPinned) ClaySkyTint else ClayCreamCanvas,
                                        lipColor = if (isPinned) ClaySkyTintLip else ClayCardLip,
                                        cornerRadius = 24.dp,
                                        lipHeight = 3.dp,
                                        tappable = true
                                    )
                                    .clip(CircleShape)
                                    .clickable { onTogglePin(item.topic.id) }
                                    .testTag("pin_topic_${item.topic.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isPinned) "Lepas tanda persiapan ulangan" else "Tandai untuk persiapan ulangan",
                                    tint = ClayCocoa,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clayGlassSurface(
                                        fillColor = ClaySunnyYellow,
                                        lipColor = ClaySunnyLip,
                                        cornerRadius = 18.dp,
                                        lipHeight = 3.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Buka materi",
                                    tint = ClayCocoa,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < displayed.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = ClayCardLip.copy(alpha = 0.55f),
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
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = 24.dp,
                lipHeight = 4.dp,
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

        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 24.dp,
            lipHeight = 4.dp,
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
                                    FitText(
                                        text = subject.displayLabelFor(activeFase),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ClayCocoa,
                                        maxLines = 1,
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
                                ClayGlassProgressBar(
                                    progress = ratio,
                                    fillColor = subjectAccentColor(subject),
                                    height = 10.dp
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Tutup rincian" else "Lihat rincian",
                                tint = ClayCocoa,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ClayCreamCanvas)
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
                                            .clayGlassSurface(
                                                fillColor = ClayGlassWhite,
                                                lipColor = ClayCardLip,
                                                cornerRadius = 16.dp,
                                                lipHeight = 2.dp
                                            )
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
                                                color = ClayCocoa,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${summary.completedTopics}/${summary.totalTopics} topik",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                        ClayGlassProgressBar(
                                            progress = elemRatio,
                                            fillColor = ClaySkyBlue,
                                            height = 8.dp
                                        )
                                        FitText(
                                            text = summary.cpText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (idx < grouped.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = ClayCardLip.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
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
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = 24.dp,
                lipHeight = 4.dp,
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
        val trailingBelow = isScreenTooTightForText(420.dp)
        val trailing: @Composable () -> Unit = {
            ClayGlassPill(
                text = "Lokal",
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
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
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        FitText(
                            text = "Mode Tanpa Akun",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            maxLines = 1
                        )
                        Text(
                            text = "Data tersimpan di perangkat ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        if (trailingBelow) trailing()
                    }
                    if (!trailingBelow) trailing()
                }

                if (!compact) {
                    Text(
                        text = "Catatan belajar anak aman di perangkat ini. Masuk dengan Google jika ingin mencadangkan dan menyamakan data ke ponsel atau tablet lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }

                ClayGlassButton(
                    text = "Masuk dengan Google",
                    onClick = onSignInGoogle,
                    fillColor = ClaySunnyYellow,
                    lipColor = ClaySunnyLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.CloudDone,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_sign_in_google_button")
                )
            }
        }
        return
    }

    val (statusLabel, statusBg, statusLip) = when (syncStatus) {
        CloudSyncStatus.Idle -> Triple("Siap Disinkronkan", ClayCreamCanvas, ClayCardLip)
        CloudSyncStatus.Syncing -> Triple("Menyinkronkan...", ClaySunnyTint, ClaySunnyTintLip)
        is CloudSyncStatus.Synced -> {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(syncStatus.syncedAtMillis))
            Triple("Tersimpan $timeStr", ClayMintTint, ClayMintTintLip)
        }
        is CloudSyncStatus.Error -> Triple("Tanpa Internet", ClayCoralTint, ClayCoralTintLip)
    }
    val statusIcon = when (syncStatus) {
        CloudSyncStatus.Idle -> Icons.Rounded.CloudSync
        CloudSyncStatus.Syncing -> Icons.Rounded.Sync
        is CloudSyncStatus.Synced -> Icons.Rounded.CloudDone
        is CloudSyncStatus.Error -> Icons.Rounded.CloudOff
    }

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                        .size(40.dp)
                        .clayGlassSurface(
                            fillColor = statusBg,
                            lipColor = statusLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FitText(
                        text = displayName.ifBlank { "Akun Google Orang Tua" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        maxLines = 1
                    )
                    FitText(
                        text = email.ifBlank { "Tersambung ke akun Google" },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1
                    )
                }
                ClayGlassPill(
                    text = statusLabel,
                    fillColor = statusBg,
                    lipColor = statusLip,
                    textColor = ClayCocoa
                )
            }

            if (syncStatus is CloudSyncStatus.Error) {
                Text(
                    text = syncStatus.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }

            if (compact) {
                ClayGlassButton(
                    text = if (syncStatus == CloudSyncStatus.Syncing) "Menyinkronkan..." else "Sinkronkan Sekarang",
                    onClick = onSyncNow,
                    enabled = syncStatus != CloudSyncStatus.Syncing,
                    fillColor = ClayMintGreen,
                    lipColor = ClayMintLip,
                    textColor = ClayCocoa,
                    leadingIcon = Icons.Rounded.CloudSync,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_sync_now_button")
                )
            } else {
                Text(
                    text = "Catatan belajar, bintang, stiker, dan jadwal Ulang Soal otomatis tersimpan di akun Google ini agar sama di ponsel maupun tablet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayGlassButton(
                        text = if (syncStatus == CloudSyncStatus.Syncing) "Menyinkronkan..." else "Sinkronkan",
                        onClick = onSyncNow,
                        enabled = syncStatus != CloudSyncStatus.Syncing,
                        fillColor = ClayMintGreen,
                        lipColor = ClayMintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.Rounded.CloudSync,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_sync_now_button")
                    )
                    ClayGlassButton(
                        text = "Keluar Akun",
                        onClick = onSignOut,
                        fillColor = ClayCoralTint,
                        lipColor = ClayCoralTintLip,
                        textColor = ClayCocoa,
                        leadingIcon = Icons.AutoMirrored.Rounded.Logout,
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsActionRow(
                icon = Icons.Rounded.People,
                iconBg = ClayMintTint,
                iconLip = ClayMintTintLip,
                title = "Kelola Profil Anak",
                subtitle = "$activeChildName aktif · $childCount profil tersimpan",
                onClick = onOpenChildProfiles,
                testTag = "parent_switch_child_button"
            )
            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.School,
                iconBg = ClaySunnyTint,
                iconLip = ClaySunnyTintLip,
                title = "Ubah Kelas Belajar",
                subtitle = "Saat ini Kelas $selectedKelas SD (Fase $activeFase)",
                onClick = onChangeGrade,
                testTag = "parent_change_grade_button"
            )
            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Key,
                iconBg = ClaySkyTint,
                iconLip = ClaySkyTintLip,
                title = "Ubah PIN Orang Tua",
                subtitle = "Kunci 4 angka untuk melindungi pengaturan",
                onClick = onChangePin,
                testTag = "parent_change_pin_button"
            )
            HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.RestartAlt,
                iconBg = ClayCoralTint,
                iconLip = ClayCoralTintLip,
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
                    text = "Atur Ulang Profil $childName?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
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
                    ClayGlassButton(
                        text = "Batal",
                        onClick = onDismiss,
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        textColor = ClayCocoa,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_reset_profile_button")
                    )
                    ClayGlassButton(
                        text = "Ya, Atur Ulang",
                        onClick = onConfirmReset,
                        fillColor = ClayCoralPink,
                        lipColor = ClayCoralLip,
                        textColor = ClayCocoa,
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
    iconLip: Color,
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
                .size(38.dp)
                .clayGlassSurface(
                    fillColor = iconBg,
                    lipColor = iconLip,
                    cornerRadius = 14.dp,
                    lipHeight = 3.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ClayCocoa,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = ClayCocoa
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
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
    SubjectKey.MATEMATIKA -> ClayCoralTint
    SubjectKey.BINDONESIA -> ClaySkyTint
    SubjectKey.IPAS -> ClayMintTint
    SubjectKey.PANCASILA -> ClaySunnyTint
    SubjectKey.SENI -> ClayLavenderTint
    SubjectKey.BINGGRIS -> ClayPeachTint
    SubjectKey.PAI -> ClayTealTint
    SubjectKey.BARAB -> ClayAmberTint
    SubjectKey.BAINA_YADAIK -> ClayMintTint
    SubjectKey.BJEPANG -> com.example.ui.theme.ClaySakuraTint
}
