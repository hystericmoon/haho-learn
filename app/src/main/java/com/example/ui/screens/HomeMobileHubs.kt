package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurriculumRepository
import com.example.data.PhonicsMode
import com.example.data.SubjectKey
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.ui.HomeUiState
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.avatarPastelColor
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

@Composable
internal fun MobileStudyHeader(
    state: HomeUiState,
    onOpenProfileSwitcher: () -> Unit,
    onChangeGrade: () -> Unit,
    onOpenSubjectsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active child avatar pill (tap to switch/add siblings!)
        HahoTile(
            fillColor = avatarPastelColor(state.activeChildAvatarColor),
            cornerRadius = HahoTokens.RadiusPill,
            shadowSize = 2.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            onClick = onOpenProfileSwitcher,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("mobile_profile_switcher")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(SurfaceWhite, CircleShape)
                        .border(2.dp, InkPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.activeChildName.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPurple
                    )
                }
                Text(
                    text = state.activeChildName,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .clip(RoundedCornerShape(HahoTokens.RadiusSmall))
                .clickable(onClick = onOpenSubjectsTab)
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = state.activeSubject.label,
                style = MaterialTheme.typography.titleMedium,
                color = InkPurple,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (state.showAllFaseTopics) {
                    "Fase ${state.activeFase} • Pelajaran"
                } else {
                    "Kelas ${state.selectedKelas} • Pelajaran"
                },
                style = MaterialTheme.typography.labelSmall,
                color = InkPurpleMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Tappable Grade Pill
        HahoTile(
            fillColor = PastelButter,
            cornerRadius = HahoTokens.RadiusPill,
            shadowSize = 2.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            onClick = onChangeGrade,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("change_grade_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.home_change_grade),
                    tint = InkPurple,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Kelas ${state.selectedKelas}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPurple
                )
            }
        }

        // Stars badge
        HahoTile(
            fillColor = SunYellow,
            cornerRadius = HahoTokens.RadiusPill,
            shadowSize = 2.dp,
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 10.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Total bintang",
                    tint = InkPurple,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${state.totalStars}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPurple
                )
            }
        }
    }
}

@Composable
internal fun UlangPintarBanner(
    dueCount: Int,
    onStartSpacedReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (dueCount <= 0) return
    HahoTile(
        fillColor = PastelPeach,
        cornerRadius = HahoTokens.RadiusMedium,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onStartSpacedReview,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag("spaced_review_cta")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(SurfaceWhite, CircleShape)
                    .border(2.dp, InkPurple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HistoryEdu,
                    contentDescription = "Ulang Pintar",
                    tint = InkPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ulang Pintar • $dueCount Materi Siap Diulang",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Latihan singkat agar materi sebelumnya makin kuat diingat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPurpleMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HahoStickerBadge(text = "Mulai", fillColor = SunYellow)
        }
    }
}

@Composable
internal fun ContextualPhonicsBanner(
    subject: SubjectKey,
    onOpenPhonics: (PhonicsMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isIndonesian = subject == SubjectKey.BINDONESIA
    val isEnglish = subject == SubjectKey.BINGGRIS
    if (!isIndonesian && !isEnglish) return

    val targetMode = if (isEnglish) PhonicsMode.ENGLISH_WORDS else PhonicsMode.INDONESIAN_SYLLABLES
    val title = if (isEnglish) "Latihan Lafal Bahasa Inggris" else "Latihan Eja Suku Kata"
    val subtitle = if (isEnglish) {
        "Dengarkan cara baca kata Inggris lalu tirukan lewat mikrofon."
    } else {
        "Ketuk tiap suku kata untuk mengeja perlahan lalu ucapkan."
    }

    HahoTile(
        fillColor = if (isEnglish) PastelPink else PastelSky,
        cornerRadius = HahoTokens.RadiusMedium,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = { onOpenPhonics(targetMode) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag("open_phonics_studio_button")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(SurfaceWhite, CircleShape)
                    .border(2.dp, InkPurple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Hearing,
                    contentDescription = title,
                    tint = InkPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPurpleMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HahoStickerBadge(text = "Latihan", fillColor = SurfaceWhite)
        }
    }
}

@Composable
internal fun ResumeLearningHeroCard(
    subject: SubjectKey,
    topic: CurriculumTopic,
    elementName: String,
    isCompleted: Boolean,
    subjectProgress: Float,
    completedCount: Int,
    totalTopics: Int,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HahoTile(
        fillColor = subjectAccentColor(subject),
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(14.dp),
        onClick = onResumeClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_learning_button")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HahoStickerBadge(
                    text = if (isCompleted) "Ulangi Topik" else "Lanjutkan Belajar",
                    fillColor = SurfaceWhite,
                    icon = subjectIcon(subject)
                )
                Text(
                    text = "$completedCount/$totalTopics selesai",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPurple
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPurple,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$elementName • Kelas ${topic.kelas}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurpleMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(SunYellow, CircleShape)
                        .border(2.5.dp, InkPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Mulai belajar",
                        tint = InkPurple,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            HahoProgressBar(
                progress = subjectProgress,
                fillColor = KomoGreen,
                height = 14.dp
            )
        }
    }
}

@Composable
internal fun MobileSubjectGridHub(
    state: HomeUiState,
    availableSubjects: List<SubjectKey>,
    onSelectSubjectAndOpen: (SubjectKey) -> Unit,
    onOpenPhonicsStudio: (PhonicsMode) -> Unit,
    onChangeGrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pilih Mata Pelajaran",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPurple
                )
                Text(
                    text = "Kelas ${state.selectedKelas} SD • Fase ${state.activeFase} (${availableSubjects.size} pelajaran)",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
            }
            HahoTile(
                fillColor = PastelButter,
                cornerRadius = HahoTokens.RadiusPill,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                onClick = onChangeGrade,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mapel_change_grade_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.home_change_grade),
                        tint = InkPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Kelas ${state.selectedKelas}", style = MaterialTheme.typography.labelLarge, color = InkPurple)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(availableSubjects, key = { it.id }) { subject ->
                val isSelected = state.activeSubject == subject
                val counts = state.subjectProgressMap[subject]
                val done = counts?.first ?: 0
                val total = counts?.second ?: 0
                val progress = if (total > 0) done.toFloat() / total else 0f

                HahoTile(
                    fillColor = if (isSelected) subjectAccentColor(subject) else SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = if (isSelected) HahoTokens.ShadowMedium else HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onSelectSubjectAndOpen(subject) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_tab_${subject.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        if (isSelected) SurfaceWhite else subjectAccentColor(subject),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .border(2.dp, InkPurple, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = subjectIcon(subject),
                                    contentDescription = null,
                                    tint = InkPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Aktif",
                                    tint = KomoGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = subject.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subjectSubtitle(subject),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (total > 0) {
                            HahoProgressBar(
                                progress = progress,
                                fillColor = KomoGreen,
                                height = 12.dp,
                                label = "$done/$total"
                            )
                        }
                    }
                }
            }

            // Dedicated Extra Practice section for Studio Fonik & Lafal
            item(span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Latihan Baca & Lafal",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPurpleMuted
                    )
                    HahoTile(
                        fillColor = PastelPink,
                        cornerRadius = HahoTokens.RadiusLarge,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onOpenPhonicsStudio(PhonicsMode.INDONESIAN_SYLLABLES) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mapel_phonics_studio_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(SurfaceWhite, RoundedCornerShape(14.dp))
                                    .border(2.dp, InkPurple, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Hearing,
                                    contentDescription = "Latihan Eja & Lafal",
                                    tint = InkPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Latihan Eja & Lafal",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPurple
                                )
                                Text(
                                    text = "Eja suku kata bahasa Indonesia dan latih pengucapan bahasa Inggris dengan mikrofon.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPurpleMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            HahoStickerBadge(text = "Buka", fillColor = SurfaceWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MobileStickerAndPortfolioHub(
    state: HomeUiState,
    unlockedStickerTitles: Set<String>,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onGoToSeniRupa: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catalog = CurriculumRepository.STICKER_CATALOG
    val unlockedCount = catalog.count { it.title in unlockedStickerTitles }
    val albumProgress = if (catalog.isNotEmpty()) unlockedCount.toFloat() / catalog.size else 0f

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Summary Hero Banner
        item(span = { GridItemSpan(2) }) {
            HahoTile(
                fillColor = PastelButter,
                cornerRadius = HahoTokens.RadiusLarge,
                shadowSize = HahoTokens.ShadowMedium,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KomoMascot(pose = KomoPose.CHEERING, size = 64.dp, animate = true)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Koleksi Stikerku",
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPurple
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HahoStickerBadge(
                                    text = "${state.totalStars} Bintang",
                                    fillColor = SunYellow,
                                    icon = Icons.Rounded.Star
                                )
                                HahoStickerBadge(
                                    text = "$unlockedCount/${catalog.size} Stiker",
                                    fillColor = PastelPink,
                                    icon = Icons.Rounded.AutoAwesome
                                )
                            }
                        }
                    }
                    HahoProgressBar(
                        progress = albumProgress,
                        fillColor = KomoGreen,
                        height = 14.dp
                    )
                }
            }
        }

        // Section title: Stickers
        item(span = { GridItemSpan(2) }) {
            Text(
                text = "Stiker Nusantara",
                style = MaterialTheme.typography.titleLarge,
                color = InkPurple,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // All 24 stickers (unlocked pastel vs locked muted)
        itemsIndexed(catalog, key = { _, s -> s.id }) { idx, sticker ->
            val unlocked = sticker.title in unlockedStickerTitles
            val pastel = when (idx % 5) {
                0 -> PastelSky
                1 -> PastelMint
                2 -> PastelPeach
                3 -> PastelLilac
                else -> PastelPink
            }

            HahoTile(
                fillColor = if (unlocked) pastel else PaperWarm,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = if (unlocked) HahoTokens.ShadowSmall else 2.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (unlocked) SunYellow else SurfaceWhite,
                                    CircleShape
                                )
                                .border(2.dp, InkPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                                contentDescription = if (unlocked) "Terbuka" else "Terkunci",
                                tint = if (unlocked) InkPurple else InkPurpleMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (unlocked) {
                            HahoStickerBadge(text = "Terbuka", fillColor = SurfaceWhite)
                        }
                    }

                    Text(
                        text = sticker.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (unlocked) InkPurple else InkPurpleMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (unlocked) sticker.album else "Tuntaskan topik untuk membuka",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Section title: Seni Rupa Portfolio
        item(span = { GridItemSpan(2) }) {
            Text(
                text = "Galeri Karya Seni (${state.portfolioEntries.size})",
                style = MaterialTheme.typography.titleLarge,
                color = InkPurple,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (state.portfolioEntries.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                HahoTile(
                    fillColor = SurfaceWhite,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Belum ada gambar di galeri karyamu. Yuk, menggambar di pelajaran Seni Rupa!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPurpleMuted
                        )
                        HahoButton(
                            text = "Buka Seni Rupa",
                            onClick = onGoToSeniRupa,
                            fillColor = PastelLilac,
                            leadingIcon = Icons.Rounded.Palette,
                            shadowSize = HahoTokens.ShadowSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            items(state.portfolioEntries, key = { "hub_art_${it.id}" }) { entry ->
                PortfolioArtworkCard(entry = entry, decodeStrokes = decodeStrokes)
            }
        }
    }
}

@Composable
internal fun MobileBottomNavBar(
    selectedTab: Int,
    hasUpdateBadge: Boolean,
    onSelectTab: (Int) -> Unit,
    onOpenParentArea: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
    ) {
        HorizontalDivider(thickness = 2.5.dp, color = InkPurple)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavTabItem(
                label = "Belajar",
                icon = Icons.Rounded.MenuBook,
                selected = selectedTab == 0,
                activeColor = PastelMint,
                showDot = false,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_belajar")
            )
            BottomNavTabItem(
                label = "Pelajaran",
                icon = Icons.Rounded.GridView,
                selected = selectedTab == 1,
                activeColor = PastelSky,
                showDot = false,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_mapel")
            )
            BottomNavTabItem(
                label = "Stiker",
                icon = Icons.Rounded.AutoAwesome,
                selected = selectedTab == 2,
                activeColor = PastelPink,
                showDot = false,
                onClick = { onSelectTab(2) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_stiker")
            )
            BottomNavTabItem(
                label = "Orang Tua",
                icon = Icons.Rounded.Lock,
                selected = false,
                activeColor = PastelButter,
                showDot = hasUpdateBadge,
                onClick = onOpenParentArea,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_parent_area_button")
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    showDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(HahoTokens.RadiusMedium))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .background(
                        color = if (selected) activeColor else Color.Transparent,
                        shape = RoundedCornerShape(HahoTokens.RadiusPill)
                    )
                    .then(
                        if (selected) {
                            Modifier.border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusPill))
                        } else Modifier
                    )
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) InkPurple else InkPurpleMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (showDot) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp, end = 6.dp)
                        .size(9.dp)
                        .background(KomoOrange, CircleShape)
                        .border(1.5.dp, InkPurple, CircleShape)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (selected) InkPurple else InkPurpleMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
