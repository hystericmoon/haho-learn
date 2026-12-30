package com.example.ui.screens

import com.example.ui.components.isLargeText
import com.example.ui.components.CappedFontScale
import com.example.ui.components.FitText
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MengajiCatalog
import com.example.data.MengajiMethod
import com.example.data.MengajiPage
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

internal enum class MengajiPlaybackMode {
    NONE,
    ROW,
    ALL
}

/**
 * Expandable Parameters Panel for Mengaji (Qaidah Madaniyyah & Qaidah Nooraniyyah):
 * shows active track + overall progress, 2-pill method switcher, Pokok Bahasan,
 * Tampilkan Latin switch, page number grid, and all sections/lessons with completion checks.
 */
@Composable
internal fun MengajiParametersOverlay(
    selectedMethod: MengajiMethod,
    allPages: List<MengajiPage>,
    lessons: List<Int>,
    selectedLesson: Int,
    lessonPages: List<MengajiPage>,
    currentPage: MengajiPage?,
    passedPageIds: Set<String>,
    passedCount: Int,
    showLatin: Boolean,
    isWide: Boolean,
    maxPanelHeight: Dp,
    onSelectMethod: (MengajiMethod) -> Unit,
    onSelectLesson: (Int) -> Unit,
    onSelectPage: (Int) -> Unit,
    onToggleLatin: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Scrim behind the panel (dismisses on outside tap without merging panel semantics)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(ClayCocoa.copy(alpha = 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 28.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(if (isWide) 20.dp else 14.dp),
            modifier = Modifier
                .padding(horizontal = if (isWide) 24.dp else 10.dp, vertical = 10.dp)
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .heightIn(max = maxPanelHeight)
                .testTag("mengaji_params_panel")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Mengaji · Active Book + Progress + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = rememberPicture(id = R.drawable.clay_subj_mengaji),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(if (isWide) 34.dp else 30.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FitText(
                            text = "Mengaji · ${selectedMethod.label}",
                            style = if (isWide) {
                                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            } else {
                                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            },
                            color = ClayCocoa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isWide) {
                            val wideSubtitle = if (selectedMethod == MengajiMethod.MADANIYYAH) {
                                "13 bagian bertahap Mushaf Madinah tanpa internet"
                            } else {
                                "17 pelajaran bertahap membaca Al-Qur'an tanpa internet"
                            }
                            FitText(
                                text = wideSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            FitText(
                                text = "$passedCount/${allPages.size} Lulus · ${selectedMethod.sectionCount} ${selectedMethod.unitLabel.lowercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ForestTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (isWide) {
                        ClayGlassPill(
                            text = "$passedCount/${allPages.size} Lulus",
                            fillColor = ClaySunnyTint,
                            lipColor = ClaySunnyTintLip,
                            textColor = ClayCocoa,
                            icon = Icons.Rounded.Star,
                            iconTint = ClaySunnyLip
                        )
                    }
                    HahoIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Tutup panel pelajaran",
                        onClick = onDismiss,
                        fillColor = ClayCreamCanvas,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("mengaji_params_close_btn")
                    )
                }

                // 2-pill method switcher inside the Parameters panel (keeps top bar slim)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mengaji_method_switcher"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MengajiMethod.entries.forEach { method ->
                        val isSelected = method == selectedMethod
                        ClayGlassCard(
                            fillColor = if (isSelected) ClayCocoa else ClayCreamCanvas,
                            lipColor = if (isSelected) ClayCocoaLip else ClayCardLip,
                            cornerRadius = 999.dp,
                            lipHeight = if (isSelected) 4.dp else 3.dp,
                            contentPadding = PaddingValues(
                                horizontal = if (isWide) 14.dp else 8.dp,
                                vertical = 10.dp
                            ),
                            onClick = { onSelectMethod(method) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = HahoTokens.TouchTargetMin)
                                .testTag("mengaji_method_${method.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ClaySunnyYellow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                CappedFontScale {
                                    FitText(
                                        text = method.label,
                                        style = if (isWide) {
                                            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                        } else {
                                            MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        },
                                        color = if (isSelected) SurfaceWhite else ClayCocoa,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pokok Bahasan card for current page
                    if (currentPage != null) {
                        ClayGlassCard(
                            fillColor = ClaySunnyTint,
                            lipColor = ClaySunnyTintLip,
                            cornerRadius = 18.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mengaji_pokok_bahasan_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Pokok Bahasan · ${selectedMethod.unitLabel} ${currentPage.lesson}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = currentPage.pokokBahasan,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ClayCocoa
                                )
                            }
                        }
                    }

                    // Tampilkan Latin switch
                    ClayGlassCard(
                        fillColor = if (showLatin) ClayMintTint else ClayCreamCanvas,
                        lipColor = if (showLatin) ClayMintTintLip else ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Tampilkan Latin",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                                Text(
                                    text = "Aktif otomatis untuk ${selectedMethod.unitLabel} 1–5, bisa diubah kapan saja.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Switch(
                                checked = showLatin,
                                onCheckedChange = onToggleLatin,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SurfaceWhite,
                                    checkedTrackColor = ForestTeal,
                                    uncheckedThumbColor = ClayCocoa,
                                    uncheckedTrackColor = ClayGlassWhite,
                                    uncheckedBorderColor = ClayCardLip
                                ),
                                modifier = Modifier
                                    .semantics { contentDescription = "Tampilkan tulisan Latin" }
                                    .testTag("mengaji_params_latin_switch")
                            )
                        }
                    }

                    // Clean page number grid for the selected lesson
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Halaman · ${selectedMethod.unitLabel} $selectedLesson",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        val pageColumns = if (isWide) 4 else 3
                        val pageRows = lessonPages.chunked(pageColumns)
                        pageRows.forEach { rowPages ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPages.forEach { page ->
                                    val selected = page.pageNumber == (currentPage?.pageNumber ?: 1)
                                    val passed = page.id in passedPageIds
                                    ClayGlassCard(
                                        fillColor = when {
                                            selected -> ClayCocoa
                                            passed -> ClayMintTint
                                            else -> ClayCreamCanvas
                                        },
                                        lipColor = when {
                                            selected -> ClayCocoaLip
                                            passed -> ClayMintTintLip
                                            else -> ClayCardLip
                                        },
                                        cornerRadius = 16.dp,
                                        lipHeight = if (selected) 4.dp else 3.dp,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        onClick = { onSelectPage(page.pageNumber) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = HahoTokens.TouchTargetMin)
                                            .testTag("mengaji_page_${page.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                        ) {
                                            FitText(
                                                text = "Hal ${page.pageNumber}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (selected) SurfaceWhite else ClayCocoa,
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                            if (passed) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Halaman ${page.pageNumber} lulus",
                                                    tint = if (selected) ClaySunnyYellow else ForestTeal,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(pageColumns - rowPages.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // All Sections / Lessons grid
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Daftar ${selectedMethod.sectionCount} ${selectedMethod.unitLabel}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        val lessonColumns = if (isWide) 3 else 2
                        val lessonRows = lessons.chunked(lessonColumns)
                        lessonRows.forEach { rowLessons ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowLessons.forEach { lesson ->
                                    val selected = lesson == selectedLesson
                                    val pagesInLesson = allPages.filter { it.lesson == lesson }
                                    val passedInLesson = pagesInLesson.count { it.id in passedPageIds }
                                    val allPassed = pagesInLesson.isNotEmpty() && passedInLesson == pagesInLesson.size
                                    ClayGlassCard(
                                        fillColor = when {
                                            selected -> ClayMintTint
                                            allPassed -> ClaySunnyTint
                                            else -> ClayCreamCanvas
                                        },
                                        lipColor = when {
                                            selected -> ClaySunnyLip
                                            allPassed -> ClaySunnyTintLip
                                            else -> ClayCardLip
                                        },
                                        cornerRadius = 18.dp,
                                        lipHeight = if (selected) 5.dp else 3.dp,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        onClick = { onSelectLesson(lesson) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .heightIn(min = HahoTokens.TouchTargetMin)
                                            .testTag("mengaji_lesson_$lesson")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            val name: @Composable () -> Unit = {
                                                FitText(
                                                    text = "${selectedMethod.unitLabel} $lesson",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = ForestTeal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Clip
                                                )
                                            }
                                            val count: @Composable () -> Unit = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    FitText(
                                                        text = "$passedInLesson/${pagesInLesson.size}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = InkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Clip
                                                    )
                                                    if (allPassed) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "${selectedMethod.unitLabel} $lesson selesai",
                                                            tint = ForestTeal,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            // Not BoxWithConstraints: the grid row around this card asks for its height first.
                                            if (isLargeText()) {
                                                Column {
                                                    name()
                                                    count()
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    name()
                                                    count()
                                                }
                                            }
                                            FitText(
                                                text = MengajiCatalog.sectionTitle(selectedMethod, lesson),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = ClayCocoa,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                repeat(lessonColumns - rowLessons.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Expandable Tools Tray docked above the bottom bar (toggled from Alat or automatically while recording):
 * offline Record & Compare, sequential playback controls, repeat reset, and parent/teacher guidance note.
 */
@Composable
internal fun MengajiToolsTrayOverlay(
    isRecording: Boolean,
    hasRecording: Boolean,
    isPlayingMine: Boolean,
    recorderStatus: String,
    playbackMode: MengajiPlaybackMode,
    isWide: Boolean,
    bottomBarClearance: Dp,
    onToggleRecord: () -> Unit,
    onTogglePlayMine: () -> Unit,
    onPlayTeacher: () -> Unit,
    onTogglePlayRow: () -> Unit,
    onTogglePlayAll: () -> Unit,
    onRepeat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Scrim behind the tray (dismisses on outside tap without merging tray semantics)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(ClayCocoa.copy(alpha = 0.22f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 26.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(if (isWide) 18.dp else 14.dp),
            modifier = Modifier
                .padding(
                    start = if (isWide) 24.dp else 10.dp,
                    end = if (isWide) 24.dp else 10.dp,
                    bottom = bottomBarClearance,
                    top = 24.dp
                )
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .testTag("mengaji_tools_tray")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Rekam & Bandingkan",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    HahoIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Tutup panel alat",
                        onClick = onDismiss,
                        fillColor = ClayCreamCanvas,
                        iconTint = ClayCocoa,
                        modifier = Modifier.testTag("mengaji_tools_close_btn")
                    )
                }

                ClayGlassButton(
                    text = if (isRecording) "Berhenti Merekam" else "Rekam Suara",
                    onClick = onToggleRecord,
                    fillColor = if (isRecording) TerracottaCoral else ClayMintGreen,
                    lipColor = if (isRecording) ClayCoralLip else ClayMintLip,
                    textColor = if (isRecording) SurfaceWhite else ClayCocoa,
                    leadingIcon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    height = 50.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mengaji_tools_record_btn")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MengajiActionButton(
                        text = if (isPlayingMine) "Berhenti" else "Suaraku",
                        onClick = onTogglePlayMine,
                        enabled = hasRecording && !isRecording,
                        fillColor = if (hasRecording && !isRecording) ClaySunnyTint else ClayCreamCanvas,
                        lipColor = if (hasRecording && !isRecording) ClaySunnyTintLip else ClayCardLip,
                        textColor = ClayCocoa,
                        leadingIcon = if (isPlayingMine) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("mengaji_playback_btn")
                    )
                    if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                        MengajiActionButton(
                            text = "Contoh Guru",
                            onClick = onPlayTeacher,
                            fillColor = ClayMintTint,
                            lipColor = ClayMintTintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("mengaji_teacher_btn")
                        )
                    }
                }

                androidx.compose.material3.HorizontalDivider(
                    color = ClayCardLip.copy(alpha = 0.5f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                Text(
                    text = "Baca Halaman",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa.copy(alpha = 0.78f)
                )

                // Stacked icon-on-top + 1-word label below: zero awkward 2-line wraps!
                val isPlayingRow = playbackMode == MengajiPlaybackMode.ROW
                val isPlayingAll = playbackMode == MengajiPlaybackMode.ALL
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (com.example.audio.IndonesianTtsSpeaker.VOICE_ENABLED) {
                        MengajiStackedToolButton(
                            label = if (isPlayingRow) "Berhenti" else "Baris",
                            icon = if (isPlayingRow) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            onClick = onTogglePlayRow,
                            fillColor = if (isPlayingRow) TerracottaCoral else ClayMintTint,
                            lipColor = if (isPlayingRow) ClayCoralLip else ClayMintTintLip,
                            contentColor = if (isPlayingRow) SurfaceWhite else ClayCocoa,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("mengaji_play_row_btn")
                        )
                        MengajiStackedToolButton(
                            label = if (isPlayingAll) "Berhenti" else "Semua",
                            icon = if (isPlayingAll) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            onClick = onTogglePlayAll,
                            fillColor = if (isPlayingAll) TerracottaCoral else ClaySunnyYellow,
                            lipColor = if (isPlayingAll) ClayCoralLip else ClaySunnyLip,
                            contentColor = if (isPlayingAll) SurfaceWhite else ClayCocoa,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("mengaji_play_sequence_btn")
                        )
                    }
                    MengajiStackedToolButton(
                        label = "Ulangi",
                        icon = Icons.Rounded.Refresh,
                        onClick = onRepeat,
                        fillColor = ClayCoralTint,
                        lipColor = ClayCoralTintLip,
                        contentColor = ClayCocoa,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("mengaji_repeat_btn")
                    )
                }

                FitText(
                    text = if (isRecording || hasRecording) recorderStatus else "Dampingi anak untuk cek makhraj & tajwid.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun MengajiStackedToolButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    fillColor: Color,
    lipColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = fillColor,
        lipColor = lipColor,
        cornerRadius = 18.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            FitText(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
internal fun MengajiActionButton(
    text: String,
    onClick: () -> Unit,
    fillColor: Color,
    lipColor: Color,
    textColor: Color,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val effectiveFill = if (enabled) fillColor else fillColor.copy(alpha = 0.52f)
    val effectiveLip = if (enabled) lipColor else lipColor.copy(alpha = 0.48f)
    val effectiveText = if (enabled) textColor else textColor.copy(alpha = 0.55f)
    ClayGlassCard(
        fillColor = effectiveFill,
        lipColor = effectiveLip,
        cornerRadius = 999.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        onClick = if (enabled) onClick else null,
        modifier = modifier.heightIn(min = HahoTokens.TouchTargetMin)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = effectiveText,
                modifier = Modifier.size(18.dp)
            )
            FitText(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = effectiveText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
