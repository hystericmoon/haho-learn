package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.theme.ClayAmberTint
import com.example.ui.theme.ClayAmberTintLip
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
import com.example.ui.theme.SurfaceWhite

private data class GradeOption(
    val kelas: Int,
    val fase: String,
    val subtitle: String,
    val fill: Color,
    val lip: Color
)

private val GRADE_OPTIONS = listOf(
    GradeOption(1, "Fase A", "Berhitung & penjumlahan sampai 20", ClaySkyTint, ClaySkyTintLip),
    GradeOption(2, "Fase A", "Pecahan sederhana, jam & uang", ClaySunnyTint, ClaySunnyTintLip),
    GradeOption(3, "Fase B", "Hitung bersusun & perkalian", ClayLavenderTint, ClayLavenderTintLip),
    GradeOption(4, "Fase B", "Pecahan, sudut & membaca data", ClayCoralTint, ClayCoralTintLip),
    GradeOption(5, "Fase C", "KPK, FPB & luas bangun datar", ClayMintTint, ClayMintTintLip),
    GradeOption(6, "Fase C", "Rasio, volume & peluang", ClayAmberTint, ClayAmberTintLip)
)

@Composable
fun GradePickerScreen(
    currentKelas: Int,
    canCancel: Boolean,
    onSelectKelas: (Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (canCancel) {
        BackHandler(onBack = onCancel)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val isWide = hahoUseSplit(layout, maxWidth)

        if (layout == HahoLayout.TABLET_PORTRAIT) {
            // Welcome card on top, then a 2 x 3 grid that fills the remaining height.
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WelcomeHeroCard(
                    canCancel = canCancel,
                    compact = true,
                    onCancel = onCancel,
                    modifier = Modifier.fillMaxWidth()
                )
                GradeGrid(
                    currentKelas = currentKelas,
                    columns = 2,
                    onSelectKelas = onSelectKelas,
                    large = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WelcomeHeroCard(
                    canCancel = canCancel,
                    compact = false,
                    onCancel = onCancel,
                    modifier = Modifier.weight(0.42f)
                )
                GradeGrid(
                    currentKelas = currentKelas,
                    columns = 3,
                    onSelectKelas = onSelectKelas,
                    modifier = Modifier.weight(0.58f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WelcomeHeroCard(
                    canCancel = canCancel,
                    compact = true,
                    onCancel = onCancel,
                    modifier = Modifier.fillMaxWidth()
                )
                GradeGrid(
                    currentKelas = currentKelas,
                    columns = 2,
                    onSelectKelas = onSelectKelas,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WelcomeHeroCard(
    canCancel: Boolean,
    compact: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 30.dp,
        lipHeight = 7.dp,
        contentPadding = PaddingValues(if (compact) 18.dp else 26.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canCancel) {
                    HahoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onCancel,
                        fillColor = ClayCocoa,
                        iconTint = SurfaceWhite,
                        modifier = Modifier.testTag("grade_picker_back")
                    )
                } else {
                    Spacer(Modifier.height(1.dp))
                }
                ClayGlassPill(
                    text = "Kurikulum Merdeka · Tanpa Internet",
                    fillColor = ClayMintTint,
                    lipColor = ClayMintTintLip,
                    textColor = ClayCocoa,
                    icon = Icons.Rounded.AutoAwesome,
                    iconTint = ClayMintGreen
                )
            }

            Image(
                painter = painterResource(id = R.drawable.clay_haho_logo),
                contentDescription = "Haho Learn",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = if (compact) 168.dp else 210.dp)
                    .fillMaxWidth()
                    .heightIn(max = if (compact) 90.dp else 112.dp)
            )

            Image(
                painter = painterResource(id = R.drawable.clay_buddy_komo),
                contentDescription = stringResource(R.string.cd_komo_mascot),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 74.dp else 104.dp)
            )

            Text(
                text = stringResource(R.string.welcome_title),
                style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium).copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = ClayCocoa,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ClayCocoa.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GradeGrid(
    currentKelas: Int,
    columns: Int,
    onSelectKelas: (Int) -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    val rows = GRADE_OPTIONS.chunked(columns)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (large) Modifier.weight(1f) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                rowItems.forEach { option ->
                    val isSelected = currentKelas == option.kelas
                    ClayGlassCard(
                        fillColor = option.fill,
                        lipColor = if (isSelected) ClaySunnyLip else option.lip,
                        cornerRadius = 26.dp,
                        lipHeight = if (isSelected) 7.dp else 5.dp,
                        contentPadding = PaddingValues(16.dp),
                        onClick = { onSelectKelas(option.kelas) },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (large) Modifier.fillMaxHeight() else Modifier)
                            .testTag("grade_tile_${option.kelas}")
                    ) {
                        Column(
                            modifier = if (large) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (large) Arrangement.spacedBy(8.dp, Alignment.CenterVertically) else Arrangement.spacedBy(6.dp)
                        ) {
                            ClayGlassPill(
                                text = option.fase,
                                fillColor = if (isSelected) ClayCocoa else ClayGlassWhite,
                                lipColor = if (isSelected) ClayCocoaLip else ClayCardLip,
                                textColor = if (isSelected) SurfaceWhite else ClayCocoa,
                                icon = Icons.Rounded.School,
                                iconTint = if (isSelected) ClaySunnyYellow else ClayCocoa
                            )
                            Text(
                                text = "Kelas ${option.kelas}",
                                style = (if (large) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium).copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = ClayCocoa
                            )
                            Text(
                                text = option.subtitle,
                                style = if (large) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                                color = ClayCocoa.copy(alpha = 0.80f),
                                textAlign = TextAlign.Center,
                                maxLines = if (large) 3 else 2
                            )
                        }
                    }
                }
            }
        }
    }
}
