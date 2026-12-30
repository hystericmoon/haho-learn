package com.example.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.SchoolType
import com.example.data.local.ChildProfileEntity
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SurfaceWhite

fun avatarPastelColor(key: String): Color = when (key) {
    "sky" -> PastelSky
    "peach" -> PastelPeach
    "pink" -> PastelPink
    "lilac" -> PastelLilac
    "butter" -> PastelButter
    else -> PastelMint
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChildProfileDialog(
    profiles: List<ChildProfileEntity>,
    activeChildId: Long,
    onDismiss: () -> Unit,
    onSwitchChild: (Long) -> Unit,
    onCreateChild: (name: String, kelas: Int, avatarColor: String, schoolType: String) -> Unit,
    onDeleteChild: (Long) -> Unit,
    onChangeGrade: (() -> Unit)? = null,
    activeKidLook: HahoKidLook = HahoKidLook(),
    kidLooks: Map<Long, HahoKidLook> = emptyMap(),
    onOpenKidStudio: (() -> Unit)? = null
) {
    var showAddForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newKelas by remember { mutableIntStateOf(1) }
    var newColor by remember { mutableStateOf("sky") }
    var newSchoolType by remember { mutableStateOf(SchoolType.UMUM) }

    val colorKeys = listOf("mint", "sky", "peach", "pink", "lilac", "butter")

    // Our own width: with the platform width this dialog never stops resizing once the form is open.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 30.dp,
            lipHeight = 7.dp,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("child_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pilih Anak",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = "Tiap anak punya catatan, bintang, dan seragam Haho sendiri.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                    HahoIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        onClick = onDismiss,
                        fillColor = ClayCreamCanvas,
                        iconTint = ClayCocoa,
                        size = 48.dp
                    )
                }

                // Existing sibling profiles
                profiles.forEach { child ->
                    val isActive = child.id == activeChildId
                    ClayGlassCard(
                        fillColor = if (isActive) ClaySkyTint else SurfaceWhite,
                        lipColor = if (isActive) ClaySkyTintLip else ClayCardLip,
                        cornerRadius = 20.dp,
                        lipHeight = if (isActive) 4.dp else 3.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            onSwitchChild(child.id)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("child_profile_row_${child.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HahoPortrait(
                                look = if (isActive) activeKidLook else kidLooks[child.id] ?: HahoKidLook(),
                                size = 56.dp,
                                modifier = Modifier.testTag("child_row_haho_${child.id}")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                FitText(
                                    text = child.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ClayCocoa,
                                    maxLines = 1
                                )
                                val schoolTag = if (SchoolType.fromId(child.schoolType) == SchoolType.SWASTA_ISLAM) {
                                    " • SD Swasta/Islam"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "Kelas ${child.selectedKelas.coerceIn(1, 6)}$schoolTag • ${child.totalStars} ★ • ${child.totalStickers} Stiker",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Profil aktif",
                                    tint = ClayMintLip,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else if (profiles.size > 1) {
                                HahoIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus profil ${child.name}",
                                    onClick = { onDeleteChild(child.id) },
                                    fillColor = ClayCoralTint,
                                    iconTint = ClayCocoa,
                                    size = 48.dp
                                )
                            }
                        }
                    }
                }

                if (!showAddForm) {
                    ClayGlassCard(
                        fillColor = SurfaceWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 22.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_child_haho_card")
                    ) {
                        val dressButton: @Composable (Modifier) -> Unit = { slot ->
                            if (onOpenKidStudio != null) {
                                ClayGlassButton(
                                    text = "Ganti Seragam",
                                    onClick = {
                                        onDismiss()
                                        onOpenKidStudio()
                                    },
                                    fillColor = ClaySunnyYellow,
                                    lipColor = ClaySunnyLip,
                                    textColor = ClayCocoa,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    height = 64.dp,
                                    modifier = slot.testTag("open_kid_studio_from_profile")
                                )
                            }
                        }
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            if (isTooTightForText(maxWidth, 240.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    HahoPortrait(look = activeKidLook, size = 96.dp)
                                    dressButton(Modifier.fillMaxWidth())
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                                ) {
                                    HahoPortrait(look = activeKidLook, size = 96.dp)
                                    dressButton(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    val addButton: @Composable (Modifier) -> Unit = { slot ->
                        ClayGlassButton(
                            text = "Tambah",
                            onClick = { showAddForm = true },
                            fillColor = ClayCoralTint,
                            lipColor = ClayCoralTintLip,
                            textColor = ClayCocoa,
                            leadingIcon = Icons.Rounded.Add,
                            height = 48.dp,
                            modifier = slot.testTag("open_add_child_form")
                        )
                    }
                    if (onChangeGrade != null) {
                        RowOrStack(
                            needed = 240.dp,
                            spacing = 10.dp,
                            first = { slot ->
                                ClayGlassButton(
                                    text = "Ganti Kelas",
                                    onClick = {
                                        onDismiss()
                                        onChangeGrade()
                                    },
                                    fillColor = ClaySkyTint,
                                    lipColor = ClaySkyTintLip,
                                    textColor = ClayCocoa,
                                    height = 48.dp,
                                    modifier = slot.testTag("change_grade_button")
                                )
                            },
                            second = addButton
                        )
                    } else {
                        addButton(Modifier.fillMaxWidth())
                    }

                    ClayGlassButton(
                        text = "Simpan",
                        onClick = onDismiss,
                        fillColor = ClayCocoa,
                        lipColor = ClayCocoaLip,
                        textColor = SurfaceWhite,
                        height = 52.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ClayGlassCard(
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        cornerRadius = 22.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Profil Anak Baru",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it.take(24) },
                                label = { Text("Nama panggilan") },
                                placeholder = { Text("Contoh: Aisyah atau Zaid") },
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
                                    .testTag("new_child_name_input")
                            )

                            Text(
                                text = "Pilih Kelas",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (1..6).forEach { k ->
                                    val picked = newKelas == k
                                    ClayGlassCard(
                                        fillColor = if (picked) ClaySunnyYellow else SurfaceWhite,
                                        lipColor = if (picked) ClaySunnyLip else ClayCardLip,
                                        cornerRadius = 999.dp,
                                        lipHeight = 3.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        onClick = { newKelas = k },
                                        modifier = Modifier
                                            .heightIn(min = HahoTokens.TouchTargetMin)
                                            .testTag("new_child_kelas_$k")
                                    ) {
                                        Text(
                                            text = "Kelas $k",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ClayCocoa
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Jenis Sekolah",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            val schoolChip: @Composable (SchoolType, Modifier) -> Unit = { option, slot ->
                                val picked = newSchoolType == option
                                ClayGlassCard(
                                    fillColor = if (picked) {
                                        if (option == SchoolType.SWASTA_ISLAM) ClayMintTint else ClaySunnyTint
                                    } else {
                                        SurfaceWhite
                                    },
                                    lipColor = if (picked) {
                                        if (option == SchoolType.SWASTA_ISLAM) ClayMintTintLip else ClaySunnyTintLip
                                    } else {
                                        ClayCardLip
                                    },
                                    cornerRadius = 999.dp,
                                    lipHeight = 3.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    onClick = { newSchoolType = option },
                                    modifier = slot
                                        .heightIn(min = HahoTokens.TouchTargetMin)
                                        .testTag("new_child_school_${option.id}")
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = ClayCocoa
                                    )
                                }
                            }
                            RowOrStack(
                                needed = 240.dp,
                                spacing = 8.dp,
                                first = { schoolChip(SchoolType.entries[0], it) },
                                second = { schoolChip(SchoolType.entries[1], it) }
                            )

                            Text(
                                text = "Warna Profil",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                colorKeys.forEach { key ->
                                    val picked = newColor == key
                                    ClayGlassCard(
                                        fillColor = avatarPastelColor(key),
                                        lipColor = if (picked) ClayCocoa else ClayCardLip,
                                        cornerRadius = 999.dp,
                                        lipHeight = 3.dp,
                                        contentPadding = PaddingValues(0.dp),
                                        onClick = { newColor = key },
                                        modifier = Modifier.size(HahoTokens.TouchTargetMin)
                                    ) {
                                        if (picked) {
                                            Box(
                                                modifier = Modifier.size(HahoTokens.TouchTargetMin),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = key,
                                                    tint = ClayCocoa,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            RowOrStack(
                                needed = 240.dp,
                                spacing = 8.dp,
                                first = { slot ->
                                ClayGlassButton(
                                    text = "Batal",
                                    onClick = { showAddForm = false },
                                    fillColor = SurfaceWhite,
                                    lipColor = ClayCardLip,
                                    textColor = ClayCocoa,
                                    height = 48.dp,
                                    modifier = slot
                                )
                                },
                                second = { slot ->
                                ClayGlassButton(
                                    text = "Simpan",
                                    onClick = {
                                        val clean = newName.trim().ifBlank { "Anak ${profiles.size + 1}" }
                                        onCreateChild(clean, newKelas, newColor, newSchoolType.id)
                                        showAddForm = false
                                        newName = ""
                                        newSchoolType = SchoolType.UMUM
                                        onDismiss()
                                    },
                                    fillColor = ClayMintGreen,
                                    lipColor = ClayMintLip,
                                    textColor = ClayCocoa,
                                    leadingIcon = Icons.Rounded.Star,
                                    height = 48.dp,
                                    modifier = slot.testTag("save_new_child_button")
                                )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Haho on the stage colour the child picked: a white peci would vanish on a white card. */
@Composable
private fun HahoPortrait(look: HahoKidLook, size: Dp, modifier: Modifier = Modifier) {
    HahoKid(
        look = look,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(kidStageColor(look.stage))
            .padding(4.dp)
    )
}
