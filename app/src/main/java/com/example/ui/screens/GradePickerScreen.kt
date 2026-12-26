package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SchoolType
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import com.example.ui.components.isPhoneLandscape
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
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySakuraTint
import com.example.ui.theme.ClaySakuraTintLip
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
    modifier: Modifier = Modifier,
    initialChildName: String = "",
    onCompleteOnboarding: ((
        childName: String,
        kelas: Int,
        schoolType: String,
        paiApproved: Boolean,
        arabicEnabled: Boolean,
        bainaYadaikEnabled: Boolean,
        japaneseEnabled: Boolean,
        mengajiEnabled: Boolean
    ) -> Unit)? = null
) {
    if (canCancel) {
        BackHandler(onBack = onCancel)
    }

    // First-launch parent setup wizard (name & grade -> school type -> optional subjects)
    if (!canCancel && onCompleteOnboarding != null) {
        ParentOnboardingWizard(
            initialChildName = if (initialChildName == "Anak 1") "" else initialChildName,
            initialKelas = if (currentKelas in 1..6) currentKelas else 0,
            onComplete = onCompleteOnboarding,
            modifier = modifier
        )
        return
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
                    iconTint = ClayMintGreen,
                    maxLines = 2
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
    large: Boolean = false,
    compact: Boolean = false
) {
    val rows = GRADE_OPTIONS.chunked(columns)
    val gap = if (compact) 8.dp else 14.dp
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (large) Modifier.weight(1f) else Modifier.height(IntrinsicSize.Min)),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                rowItems.forEach { option ->
                    val isSelected = currentKelas == option.kelas
                    ClayGlassCard(
                        fillColor = option.fill,
                        lipColor = if (isSelected) ClaySunnyLip else option.lip,
                        cornerRadius = if (compact) 20.dp else 26.dp,
                        lipHeight = if (isSelected) (if (compact) 5.dp else 7.dp) else (if (compact) 3.dp else 5.dp),
                        contentPadding = PaddingValues(if (compact) 10.dp else 16.dp),
                        onClick = { onSelectKelas(option.kelas) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("grade_tile_${option.kelas}")
                    ) {
                        Column(
                            modifier = if (large) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (large) {
                                Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                            } else {
                                Arrangement.spacedBy(if (compact) 3.dp else 6.dp)
                            }
                        ) {
                            ClayGlassPill(
                                text = option.fase,
                                fillColor = if (isSelected) ClayCocoa else ClayGlassWhite,
                                lipColor = if (isSelected) ClayCocoaLip else ClayCardLip,
                                textColor = if (isSelected) SurfaceWhite else ClayCocoa,
                                icon = if (compact) null else Icons.Rounded.School,
                                iconTint = if (isSelected) ClaySunnyYellow else ClayCocoa
                            )
                            Text(
                                text = "Kelas ${option.kelas}",
                                style = (when {
                                    large -> MaterialTheme.typography.headlineLarge
                                    compact -> MaterialTheme.typography.titleLarge
                                    else -> MaterialTheme.typography.headlineMedium
                                }).copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = ClayCocoa
                            )
                            Text(
                                text = option.subtitle,
                                style = when {
                                    large -> MaterialTheme.typography.bodyLarge
                                    compact -> MaterialTheme.typography.bodySmall
                                    else -> MaterialTheme.typography.bodyMedium
                                },
                                color = ClayCocoa.copy(alpha = 0.80f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentOnboardingWizard(
    initialChildName: String,
    initialKelas: Int,
    onComplete: (
        childName: String,
        kelas: Int,
        schoolType: String,
        paiApproved: Boolean,
        arabicEnabled: Boolean,
        bainaYadaikEnabled: Boolean,
        japaneseEnabled: Boolean,
        mengajiEnabled: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var childName by rememberSaveable { mutableStateOf(initialChildName) }
    var selectedKelas by rememberSaveable { mutableIntStateOf(initialKelas) }
    var selectedSchoolType by rememberSaveable { mutableStateOf(SchoolType.UMUM.id) }
    var paiApproved by rememberSaveable { mutableStateOf(true) }
    var arabicEnabled by rememberSaveable { mutableStateOf(false) }
    var bainaYadaikEnabled by rememberSaveable { mutableStateOf(false) }
    var japaneseEnabled by rememberSaveable { mutableStateOf(false) }
    var mengajiEnabled by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val layout = hahoLayout(maxWidth, maxHeight)
        val isWide = hahoUseSplit(layout, maxWidth)
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)

        if (phoneLandscape && step == 0) {
            // Side-by-side phone landscape onboarding: welcome + name + Next on left, all 6 grades on right
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 22.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.clay_buddy_komo),
                                contentDescription = stringResource(R.string.cd_komo_mascot),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(40.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ClayGlassPill(
                                    text = "Langkah 1 dari 3",
                                    fillColor = ClayMintTint,
                                    lipColor = ClayMintTintLip,
                                    textColor = ClayCocoa
                                )
                                Text(
                                    text = "Siapa yang belajar hari ini?",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa
                                )
                            }
                        }
                    }

                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 20.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Nama Panggilan Anak",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            OutlinedTextField(
                                value = childName,
                                onValueChange = { if (it.length <= 24) childName = it },
                                placeholder = { Text("Misalnya: Aisyah atau Zaid") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ClayCocoa,
                                    unfocusedBorderColor = ClayCardLip,
                                    focusedContainerColor = SurfaceWhite,
                                    unfocusedContainerColor = SurfaceWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_child_name_input")
                            )
                        }
                    }

                    ClayGlassButton(
                        text = "Lanjut",
                        onClick = { if (selectedKelas in 1..6) step = 1 },
                        fillColor = if (selectedKelas in 1..6) ClayCoralPink else ClayCardLip,
                        lipColor = if (selectedKelas in 1..6) ClayCoralLip else ClayCardLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_next_step_0")
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    GradeGrid(
                        currentKelas = selectedKelas,
                        columns = 3,
                        compact = true,
                        onSelectKelas = { selectedKelas = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            return@BoxWithConstraints
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (phoneLandscape) 12.dp else 20.dp)
                .widthIn(max = if (isWide) 880.dp else 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (phoneLandscape) 10.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClayGlassCard(
                fillColor = ClayGlassWhite,
                lipColor = ClayCardLip,
                cornerRadius = if (phoneLandscape) 22.dp else 28.dp,
                lipHeight = if (phoneLandscape) 4.dp else 6.dp,
                contentPadding = PaddingValues(if (phoneLandscape) 12.dp else 18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.clay_buddy_komo),
                        contentDescription = stringResource(R.string.cd_komo_mascot),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(if (phoneLandscape) 42.dp else 54.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ClayGlassPill(
                            text = "Langkah ${step + 1} dari 3",
                            fillColor = ClayMintTint,
                            lipColor = ClayMintTintLip,
                            textColor = ClayCocoa
                        )
                        Text(
                            text = when (step) {
                                0 -> "Siapa yang belajar hari ini?"
                                1 -> "Pilih jenis sekolah anak"
                                else -> "Pilih pelajaran tambahan"
                            },
                            style = (if (phoneLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                .copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = when (step) {
                                0 -> "Isi nama panggilan (boleh dikosongkan) lalu pilih kelas."
                                1 -> "Menyesuaikan pelajaran yang tampil di beranda anak."
                                else -> "Semua bisa diubah kapan saja di Area Orang Tua."
                            },
                            style = if (phoneLandscape) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            color = ClayCocoa.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            when (step) {
                0 -> {
                    ClayGlassCard(
                        fillColor = ClayGlassWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 24.dp,
                        lipHeight = 5.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Nama Panggilan Anak",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            OutlinedTextField(
                                value = childName,
                                onValueChange = { if (it.length <= 24) childName = it },
                                placeholder = { Text("Misalnya: Aisyah atau Zaid") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ClayCocoa,
                                    unfocusedBorderColor = ClayCardLip,
                                    focusedContainerColor = SurfaceWhite,
                                    unfocusedContainerColor = SurfaceWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_child_name_input")
                            )
                        }
                    }

                    GradeGrid(
                        currentKelas = selectedKelas,
                        columns = if (isWide) 3 else 2,
                        onSelectKelas = { selectedKelas = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    ClayGlassButton(
                        text = "Lanjut",
                        onClick = { if (selectedKelas in 1..6) step = 1 },
                        fillColor = if (selectedKelas in 1..6) ClayCoralPink else ClayCardLip,
                        lipColor = if (selectedKelas in 1..6) ClayCoralLip else ClayCardLip,
                        textColor = ClayCocoa,
                        height = 56.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_next_step_0")
                    )
                }

                1 -> {
                    val schoolOptions = listOf(
                        Triple(
                            SchoolType.UMUM.id,
                            "SD Umum",
                            "Kurikulum Merdeka standar untuk sekolah dasar umum."
                        ),
                        Triple(
                            SchoolType.SWASTA_ISLAM.id,
                            "SD Swasta / Islam",
                            "Menambah Sains Dini (Kelas 1–2) serta menyarankan Bahasa Arab dan Belajar Mengaji."
                        )
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        schoolOptions.forEach { (id, title, desc) ->
                            val isSelected = selectedSchoolType == id
                            val isIslam = id == SchoolType.SWASTA_ISLAM.id
                            ClayGlassCard(
                                fillColor = if (isSelected) (if (isIslam) ClayMintTint else ClaySkyTint) else ClayGlassWhite,
                                lipColor = if (isSelected) ClaySunnyLip else ClayCardLip,
                                cornerRadius = 26.dp,
                                lipHeight = if (isSelected) 7.dp else 4.dp,
                                contentPadding = PaddingValues(18.dp),
                                onClick = {
                                    selectedSchoolType = id
                                    arabicEnabled = isIslam
                                    mengajiEnabled = isIslam
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_school_$id")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ClayGlassPill(
                                        text = if (isSelected) "Dipilih" else "Pilih",
                                        fillColor = if (isSelected) ClayCocoa else ClayCreamCanvas,
                                        lipColor = if (isSelected) ClayCocoaLip else ClayCardLip,
                                        textColor = if (isSelected) SurfaceWhite else ClayCocoa,
                                        icon = if (isIslam) Icons.Rounded.Mosque else Icons.Rounded.School,
                                        iconTint = if (isSelected) ClaySunnyYellow else ClayCocoa
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ClayCocoa
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ClayCocoa.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ClayGlassButton(
                            text = "Kembali",
                            onClick = { step = 0 },
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            textColor = ClayCocoa,
                            height = 56.dp,
                            modifier = Modifier.weight(1f)
                        )
                        ClayGlassButton(
                            text = "Lanjut",
                            onClick = { step = 2 },
                            fillColor = ClayCoralPink,
                            lipColor = ClayCoralLip,
                            textColor = ClayCocoa,
                            height = 56.dp,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("onboarding_next_step_1")
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OnboardingSubjectToggleRow(
                            title = "Pendidikan Agama Islam (PAI)",
                            subtitle = "Materi akidah, ibadah, dan adab harian (bisa dimatikan kapan saja).",
                            checked = paiApproved,
                            fill = if (paiApproved) ClayMintTint else ClayGlassWhite,
                            lip = if (paiApproved) ClayMintTintLip else ClayCardLip,
                            onCheckedChange = { paiApproved = it },
                            modifier = Modifier.testTag("onboarding_toggle_pai")
                        )
                        OnboardingSubjectToggleRow(
                            title = "Bahasa Arab",
                            subtitle = "Kosakata dan percakapan dasar Bahasa Arab untuk SD.",
                            checked = arabicEnabled,
                            fill = if (arabicEnabled) ClayAmberTint else ClayGlassWhite,
                            lip = if (arabicEnabled) ClayAmberTintLip else ClayCardLip,
                            onCheckedChange = { arabicEnabled = it },
                            modifier = Modifier.testTag("onboarding_toggle_arabic")
                        )
                        OnboardingSubjectToggleRow(
                            title = "Kitab Baina Yadaik Jilid 1",
                            subtitle = "Percakapan (hiwar) dan latihan dwibahasa untuk semua usia.",
                            checked = bainaYadaikEnabled,
                            fill = if (bainaYadaikEnabled) ClaySkyTint else ClayGlassWhite,
                            lip = if (bainaYadaikEnabled) ClaySkyTintLip else ClayCardLip,
                            onCheckedChange = { bainaYadaikEnabled = it },
                            modifier = Modifier.testTag("onboarding_toggle_baina")
                        )
                        OnboardingSubjectToggleRow(
                            title = "Bahasa Jepang Dasar SD",
                            subtitle = "Sapaan, angka, huruf hiragana & katakana dasar.",
                            checked = japaneseEnabled,
                            fill = if (japaneseEnabled) ClaySakuraTint else ClayGlassWhite,
                            lip = if (japaneseEnabled) ClaySakuraTintLip else ClayCardLip,
                            onCheckedChange = { japaneseEnabled = it },
                            modifier = Modifier.testTag("onboarding_toggle_japanese")
                        )
                        OnboardingSubjectToggleRow(
                            title = "Mengaji · Qaidah Madaniyyah & Nooraniyyah",
                            subtitle = "Latihan membaca Qaidah Madaniyyah & Nooraniyyah tanpa internet.",
                            checked = mengajiEnabled,
                            fill = if (mengajiEnabled) ClayMintTint else ClayGlassWhite,
                            lip = if (mengajiEnabled) ClaySunnyLip else ClayCardLip,
                            onCheckedChange = { mengajiEnabled = it },
                            modifier = Modifier.testTag("onboarding_toggle_mengaji")
                        )
                        val onboardingContext = androidx.compose.ui.platform.LocalContext.current
                        var selectedModules by remember {
                            mutableStateOf(com.example.data.packs.ContentPackCatalog.defaultSelectedIds())
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pilih Paket Tambahan (Opsional)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa,
                            modifier = Modifier.testTag("onboarding_modules_heading")
                        )
                        Text(
                            text = "Agar ukuran aplikasi tetap ringan, kamu bisa memilih paket yang ingin disimpan sekarang atau nanti di Pengaturan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ClayCocoa.copy(alpha = 0.72f)
                        )
                        com.example.data.packs.ContentPackCatalog.specs.forEach { pack ->
                            val checked = pack.id.id in selectedModules
                            OnboardingSubjectToggleRow(
                                title = "${pack.title} · ${pack.approxSizeLabel}",
                                subtitle = pack.subtitle,
                                checked = checked,
                                fill = if (checked) ClaySkyTint else ClayGlassWhite,
                                lip = if (checked) ClaySkyTintLip else ClayCardLip,
                                onCheckedChange = { enable ->
                                    val next = selectedModules.toMutableSet()
                                    if (enable) next.add(pack.id.id) else next.remove(pack.id.id)
                                    selectedModules = next
                                    val prefs = onboardingContext.getSharedPreferences("haho_audio_prefs", android.content.Context.MODE_PRIVATE)
                                    com.example.data.packs.ContentPackCatalog.saveSelectedModuleIds(prefs, 1L, next)
                                },
                                modifier = Modifier.testTag("onboarding_module_${pack.id.id}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ClayGlassButton(
                            text = "Kembali",
                            onClick = { step = 1 },
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            textColor = ClayCocoa,
                            height = 56.dp,
                            modifier = Modifier.weight(1f)
                        )
                        ClayGlassButton(
                            text = "Mulai Belajar!",
                            onClick = {
                                onComplete(
                                    childName,
                                    selectedKelas.coerceIn(1, 6),
                                    selectedSchoolType,
                                    true,
                                    arabicEnabled,
                                    bainaYadaikEnabled,
                                    japaneseEnabled,
                                    mengajiEnabled
                                )
                            },
                            fillColor = ClayMintGreen,
                            lipColor = ClayMintTintLip,
                            textColor = ClayCocoa,
                            height = 56.dp,
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("onboarding_finish_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingSubjectToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    fill: Color,
    lip: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ClayGlassCard(
        fillColor = fill,
        lipColor = lip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayCocoa.copy(alpha = 0.78f)
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SurfaceWhite,
                    checkedTrackColor = ClayCocoa
                ),
                modifier = Modifier.semantics { contentDescription = title }
            )
        }
    }
}
