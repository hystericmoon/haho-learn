package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.ui.components.FiveColorStripe
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunnyYellow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.CurriculumRepository
import com.example.data.NusantaraSticker
import com.example.data.PhonicsMode
import com.example.data.SubjectKey
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.ui.HomeUiState
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.NusantaraStickerArtwork
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.avatarPastelColor
import com.example.ui.components.crayonTextureOverlay
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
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
import com.example.ui.theme.StickerTintButter
import com.example.ui.theme.StickerTintMint
import com.example.ui.theme.StickerTintPeach
import com.example.ui.theme.StickerTintSky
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Periwinkle active child pill (Bunky / MY STELLA style)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(PeriwinkleBlue, CircleShape)
                    .clickable(onClick = onOpenProfileSwitcher)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("mobile_profile_switcher"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(SurfaceWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.activeChildName.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkNavy
                    )
                }
                Text(
                    text = state.activeChildName,
                    style = MaterialTheme.typography.labelLarge,
                    color = SurfaceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                    text = state.activeSubject.displayLabelFor(state.activeFase),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.showAllFaseTopics) {
                        "Fase ${state.activeFase} · Pelajaran"
                    } else {
                        "Kelas ${state.selectedKelas} · Pelajaran"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPurpleMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Clean Grade Pill
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(CanvasCream, CircleShape)
                    .border(HahoTokens.OutlineThin, BorderWarm, CircleShape)
                    .clickable(onClick = onChangeGrade)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("change_grade_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.home_change_grade),
                    tint = InkNavy,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Kelas ${state.selectedKelas}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkNavy
                )
            }

            // Marigold Stars Pill
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .background(MarigoldAmber, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Total bintang",
                    tint = InkNavy,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${state.totalStars}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkNavy
                )
            }
        }
        FiveColorStripe()
    }
}

@Composable
internal fun DailyStudioQuickStrip(
    dailyMissionDone: Boolean,
    dailyStreakDays: Int,
    mistakeCount: Int,
    pinnedTopics: List<UpcomingTopicItem> = emptyList(),
    onStartDailyMission: () -> Unit,
    onStartMistakeReview: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenTracing: () -> Unit = {},
    onOpenSpeaking: () -> Unit = {},
    onOpenScrapbook: () -> Unit = {},
    onOpenCoPlay: () -> Unit = {},
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Parent-Pinned Exam Prep ("Persiapan Ulangan Minggu Ini")
        if (pinnedTopics.isNotEmpty()) {
            HahoTile(
                fillColor = PastelSky,
                borderColor = InkNavy,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pinned_exam_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = InkNavy, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Persiapan Ulangan Minggu Ini",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinnedTopics.forEach { item ->
                            HahoButton(
                                text = item.topic.title,
                                onClick = { onLaunchPinnedTopic(item) },
                                fillColor = SurfaceWhite,
                                textColor = InkNavy,
                                leadingIcon = Icons.Rounded.PlayArrow,
                                shadowSize = HahoTokens.ShadowSmall,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1-Tap 5-Minute Daily Mission ("Misi Harian")
        HahoTile(
            fillColor = if (dailyMissionDone) PastelMint else SunnyYellow,
            borderColor = InkNavy,
            cornerRadius = HahoTokens.RadiusMedium,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = onStartDailyMission,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .testTag("daily_mission_cta")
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
                        .border(2.dp, InkNavy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (dailyMissionDone) Icons.Rounded.CheckCircle else Icons.Rounded.Bolt,
                        contentDescription = "Misi Harian",
                        tint = if (dailyMissionDone) KomoGreen else InkNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val streakSuffix = if (dailyStreakDays > 0) " · $dailyStreakDays hari berturut" else ""
                    Text(
                        text = if (dailyMissionDone) "Misi Harian Selesai$streakSuffix" else "Misi Harian (5 Menit)$streakSuffix",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (dailyMissionDone) {
                            "Masyaallah! Ketuk jika ingin latihan campuran lagi."
                        } else {
                            "6 soal pilihan pintar dari materi baru & ulangan."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HahoStickerBadge(
                    text = if (dailyMissionDone) "Lagi" else "Mulai",
                    fillColor = SurfaceWhite
                )
            }
        }

        // Secondary row: Mistake Pocket ("Yuk Coba Lagi") + Flip Flashcards ("Kartu Hafalan")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (mistakeCount > 0) {
                HahoTile(
                    fillColor = PastelPeach,
                    borderColor = InkNavy,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = onStartMistakeReview,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("mistake_pocket_cta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Yuk Coba Lagi",
                            tint = InkNavy,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Yuk Coba Lagi",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$mistakeCount soal siap ditaklukkan",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPurpleMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HahoTile(
                fillColor = PastelLilac,
                borderColor = InkNavy,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                onClick = onOpenFlashcards,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .testTag("open_flashcards_cta")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = "Kartu Hafalan",
                        tint = InkNavy,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kartu Hafalan",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Balik kartu perkalian & kosakata",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Compact horizontal Studio Belajar strip (Tracing, Speaking, Scrapbook, Co-Play)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioQuickPill(
                label = "Menulis & Hijaiyah",
                icon = Icons.Rounded.Edit,
                fillColor = PastelSky,
                tag = "open_tracing_cta",
                onClick = onOpenTracing
            )
            StudioQuickPill(
                label = "Ucap & Rekam",
                icon = Icons.Rounded.Mic,
                fillColor = PastelMint,
                tag = "open_speaking_cta",
                onClick = onOpenSpeaking
            )
            StudioQuickPill(
                label = "Buku Stempel",
                icon = Icons.Rounded.AutoAwesome,
                fillColor = PastelButter,
                tag = "open_scrapbook_cta",
                onClick = onOpenScrapbook
            )
            StudioQuickPill(
                label = "Belajar Bareng",
                icon = Icons.Rounded.People,
                fillColor = PastelPeach,
                tag = "open_coplay_cta",
                onClick = onOpenCoPlay
            )
        }
    }
}

@Composable
private fun StudioQuickPill(
    label: String,
    icon: ImageVector,
    fillColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    HahoTile(
        fillColor = fillColor,
        borderColor = InkNavy,
        cornerRadius = HahoTokens.RadiusPill,
        shadowSize = HahoTokens.ShadowSmall,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = HahoTokens.TouchTargetMin)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = InkNavy, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = InkNavy,
                maxLines = 1
            )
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
    ClayGlassCard(
        fillColor = ClayCoralTint,
        lipColor = ClayCoralTintLip,
        cornerRadius = 22.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onStartSpacedReview,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("spaced_review_cta")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(SurfaceWhite, CircleShape)
                    .border(2.dp, ClayCoralTintLip, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HistoryEdu,
                    contentDescription = "Ulang Pintar",
                    tint = ClayCocoa,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ulang Pintar • $dueCount Materi Siap Diulang",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Latihan singkat agar materi sebelumnya makin kuat diingat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClayCocoa.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ClayGlassPill(
                text = "Mulai",
                fillColor = ClaySunnyYellow,
                lipColor = ClaySunnyLip,
                textColor = ClayCocoa
            )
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HahoTokens.RadiusLarge))
            .background(SunnyYellow)
            .crayonTextureOverlay(alpha = 0.22f)
            .border(HahoTokens.OutlineStandard, InkNavy, RoundedCornerShape(HahoTokens.RadiusLarge))
            .clickable(onClick = onResumeClick)
            .padding(16.dp)
            .testTag("resume_learning_button")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkNavy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$elementName · $completedCount/$totalTopics selesai",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkNavy.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.ill_home_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 88.dp, height = 72.dp)
                        .clip(RoundedCornerShape(HahoTokens.RadiusSmall))
                )
            }

            HahoProgressBar(
                progress = subjectProgress,
                fillColor = PeriwinkleBlue,
                trackColor = SurfaceWhite,
                height = 10.dp
            )

            Row(
                modifier = Modifier
                    .background(InkBlack, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isCompleted) "Ulangi Topik" else "Mulai Belajar",
                    style = MaterialTheme.typography.labelLarge,
                    color = SurfaceWhite
                )
            }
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

                val accent = subjectAccentColor(subject)
                val onAccent = subjectOnAccentColor(subject)
                HahoTile(
                    fillColor = accent,
                    borderColor = if (isSelected) InkBlack else Color.Transparent,
                    cornerRadius = HahoTokens.RadiusLarge,
                    shadowSize = if (isSelected) HahoTokens.ShadowMedium else 0.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onSelectSubjectAndOpen(subject) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .crayonTextureOverlay(alpha = 0.14f)
                        .testTag("subject_tab_${subject.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(SurfaceWhite.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = subjectIcon(subject),
                                    contentDescription = null,
                                    tint = onAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Aktif",
                                    tint = onAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = subject.displayLabelFor(state.activeFase),
                            style = MaterialTheme.typography.titleLarge,
                            color = onAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subjectSubtitle(subject, state.activeFase),
                            style = MaterialTheme.typography.labelSmall,
                            color = onAccent.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Sharp Chicago Montessori solid Jet Black "Buka" pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(InkBlack, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (total > 0) "Buka · $done/$total" else "Buka",
                                style = MaterialTheme.typography.labelMedium,
                                color = SurfaceWhite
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
    val normalizedUnlocked = remember(unlockedStickerTitles) {
        unlockedStickerTitles.map { CurriculumRepository.normalizeStickerTitle(it) }.toSet()
    }
    val catalog = CurriculumRepository.STICKER_CATALOG
    val unlockedCount = catalog.count { it.title in normalizedUnlocked }
    val albumProgress = if (catalog.isNotEmpty()) unlockedCount.toFloat() / catalog.size else 0f
    var inspectedSticker by remember { mutableStateOf<NusantaraSticker?>(null) }

    inspectedSticker?.let { sticker ->
        Dialog(onDismissRequest = { inspectedSticker = null }) {
            ClayGlassCard(
                fillColor = ClayCreamCanvas,
                lipColor = ClayCardLip,
                cornerRadius = 28.dp,
                lipHeight = 6.dp,
                contentPadding = PaddingValues(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NusantaraStickerArtwork(
                        stickerId = sticker.id,
                        unlocked = true,
                        contentDescription = sticker.title,
                        size = 168.dp
                    )
                    Text(
                        text = sticker.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        textAlign = TextAlign.Center
                    )
                    ClayGlassPill(
                        text = sticker.album,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa
                    )
                    ClayGlassButton(
                        text = "Tutup",
                        onClick = { inspectedSticker = null },
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        textColor = SurfaceWhite,
                        height = 50.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 22.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Summary Hero Banner
        item(span = { GridItemSpan(2) }) {
            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 26.dp,
                lipHeight = 5.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.clay_stikerku),
                            contentDescription = "Album stiker Nusantara",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(62.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Koleksi Stikerku",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ClayGlassPill(
                                    text = "${state.totalStars}",
                                    fillColor = ClayGlassWhite,
                                    lipColor = ClaySunnyTintLip,
                                    textColor = ClayCocoa,
                                    icon = Icons.Rounded.Star,
                                    iconTint = MarigoldAmber
                                )
                                ClayGlassPill(
                                    text = "$unlockedCount/${catalog.size} Stiker",
                                    fillColor = ClayGlassWhite,
                                    lipColor = ClaySunnyTintLip,
                                    textColor = ClayCocoa,
                                    icon = Icons.Rounded.AutoAwesome,
                                    iconTint = ClayCocoa
                                )
                            }
                        }
                    }
                    ClayGlassProgressBar(
                        progress = albumProgress,
                        fillColor = ClayMintGreen,
                        height = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Section title: Stickers
        item(span = { GridItemSpan(2) }) {
            Text(
                text = "Stiker Nusantara",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // All 24 real die-cut illustrated stickers (unlocked crisp clay pastel vs locked mystery silhouette)
        itemsIndexed(catalog, key = { _, s -> s.id }) { idx, sticker ->
            val unlocked = sticker.title in normalizedUnlocked
            val (unlockedFill, unlockedLip) = when (idx % 4) {
                0 -> ClaySkyTint to ClaySkyTintLip
                1 -> ClayMintTint to ClayMintTintLip
                2 -> ClayCoralTint to ClayCoralTintLip
                else -> ClaySunnyTint to ClaySunnyTintLip
            }

            ClayGlassCard(
                fillColor = if (unlocked) unlockedFill else ClayGlassWhite.copy(alpha = 0.85f),
                lipColor = if (unlocked) unlockedLip else ClayCardLip,
                cornerRadius = 24.dp,
                lipHeight = if (unlocked) 4.dp else 2.dp,
                contentPadding = PaddingValues(12.dp),
                onClick = if (unlocked) {
                    { inspectedSticker = sticker }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sticker_card_${sticker.id}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NusantaraStickerArtwork(
                        stickerId = sticker.id,
                        unlocked = unlocked,
                        contentDescription = if (unlocked) "Stiker ${sticker.title}" else "Stiker ${sticker.title} terkunci",
                        size = 92.dp
                    )
                    Text(
                        text = sticker.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (unlocked) ClayCocoa else InkPurpleMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (unlocked) sticker.album else "Tuntaskan 1 topik",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) ClayCocoa.copy(alpha = 0.72f) else InkPurpleMuted,
                        textAlign = TextAlign.Center,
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
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (state.portfolioEntries.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                ClayGlassCard(
                    fillColor = ClayGlassWhite,
                    lipColor = ClayCardLip,
                    cornerRadius = 24.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Belum ada gambar di galeri karyamu. Yuk, menggambar di pelajaran Seni Rupa!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPurpleMuted
                        )
                        ClayGlassButton(
                            text = "Buka Seni Rupa",
                            onClick = onGoToSeniRupa,
                            fillColor = ClayLavenderTint,
                            lipColor = ClayLavenderTintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Palette,
                            height = 50.dp,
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
                icon = Icons.AutoMirrored.Rounded.MenuBook,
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
