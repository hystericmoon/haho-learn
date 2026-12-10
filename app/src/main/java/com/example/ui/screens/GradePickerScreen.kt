package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.HahoLayout
import com.example.ui.components.KomoPose
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

private data class GradeOption(
    val kelas: Int,
    val fase: String,
    val subtitle: String,
    val color: Color
)

private val GRADE_OPTIONS = listOf(
    GradeOption(1, "Fase A", "Berhitung & penjumlahan sampai 20", PastelMint),
    GradeOption(2, "Fase A", "Pecahan sederhana, jam & uang", PastelSky),
    GradeOption(3, "Fase B", "Hitung bersusun & perkalian", PastelButter),
    GradeOption(4, "Fase B", "Pecahan, sudut & membaca data", PastelPeach),
    GradeOption(5, "Fase C", "KPK, FPB & luas bangun datar", PastelLilac),
    GradeOption(6, "Fase C", "Rasio, volume & peluang", PastelPink)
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
            .notebookDotBackground()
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
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowLarge,
        contentPadding = PaddingValues(if (compact) 16.dp else 24.dp),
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
                        fillColor = PastelButter,
                        modifier = Modifier.testTag("grade_picker_back")
                    )
                } else {
                    Spacer(Modifier.height(1.dp))
                }
                HahoStickerBadge(
                    text = "Kurikulum Merdeka • Tanpa Internet",
                    fillColor = PastelMint,
                    icon = Icons.Rounded.AutoAwesome
                )
            }

            KomoMascot(
                pose = KomoPose.WAVING,
                size = if (compact) 92.dp else 132.dp,
                animate = true,
                contentDesc = stringResource(R.string.cd_komo_mascot)
            )

            Text(
                text = stringResource(R.string.welcome_title),
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = InkPurple,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = InkPurpleMuted,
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
                    HahoTile(
                        fillColor = option.color,
                        cornerRadius = HahoTokens.RadiusLarge,
                        shadowSize = HahoTokens.ShadowMedium,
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
                            HahoStickerBadge(
                                text = option.fase,
                                fillColor = if (isSelected) SunYellow else SurfaceWhite,
                                icon = Icons.Rounded.School
                            )
                            Text(
                                text = "Kelas ${option.kelas}",
                                style = if (large) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
                                color = InkPurple
                            )
                            Text(
                                text = option.subtitle,
                                style = if (large) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                                color = InkPurple,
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
