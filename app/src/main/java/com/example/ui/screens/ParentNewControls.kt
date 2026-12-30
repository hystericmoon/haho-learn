package com.example.ui.screens

import com.example.ui.components.isScreenTooTightForText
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ScreenTimeEngine
import com.example.data.ScreenTimeState
import com.example.data.packs.ContentPackCatalog
import com.example.data.packs.ContentPackId
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.SoftTapEdge
import com.example.ui.components.clayGlassSurface
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted

@Composable
internal fun ScreenTimeSettingsCard(
    state: ScreenTimeState,
    onSelectLimitMinutes: (Int) -> Unit,
    onGrantBonusMinutes: () -> Unit,
    onUnlockToday: () -> Unit,
    onResetToday: () -> Unit,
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
            .testTag("screen_time_settings_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clayGlassSurface(
                            fillColor = ClayLavenderTint,
                            lipColor = ClayLavenderTintLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Batas Waktu Layar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    val summary = when {
                        !state.isEnabled -> "Tanpa batas harian"
                        state.unlockedForToday -> "Dibuka untuk hari ini · Terpakai ${state.usedMinutesToday} mnt"
                        else -> "Hari ini: ${state.usedMinutesToday} dari ${state.dailyLimitMinutes + state.bonusMinutesToday} mnt"
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScreenTimeEngine.LIMIT_OPTIONS_MINUTES.forEach { minutes ->
                    val selected = state.dailyLimitMinutes == minutes
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .clayGlassSurface(
                                fillColor = if (selected) ClaySunnyYellow else ClayCreamCanvas,
                                lipColor = if (selected) ClaySunnyLip else ClayCardLip,
                                cornerRadius = 16.dp,
                                lipHeight = 3.dp,
                                tappable = true
                            )
                            .clickable(role = Role.Button) { onSelectLimitMinutes(minutes) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("screen_time_opt_$minutes")
                    ) {
                        Text(
                            text = ScreenTimeEngine.formatLimitLabel(minutes),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ClayCocoa,
                            maxLines = 1
                        )
                    }
                }
            }

            if (state.isEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayGlassButton(
                        text = "+15 Menit",
                        onClick = onGrantBonusMinutes,
                        fillColor = ClayMintTint,
                        lipColor = ClayMintTintLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("screen_time_bonus_btn")
                    )
                    ClayGlassButton(
                        text = if (state.unlockedForToday) "Atur Ulang" else "Buka Hari Ini",
                        onClick = { if (state.unlockedForToday) onResetToday() else onUnlockToday() },
                        fillColor = ClaySkyTint,
                        lipColor = ClaySkyTintLip,
                        textColor = ClayCocoa,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("screen_time_unlock_btn")
                    )
                }
            }
        }
    }
}

@Composable
internal fun ContentPacksSettingsCard(
    childCloudKey: Long,
    onClearJuz30Cache: () -> Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("haho_audio_prefs", android.content.Context.MODE_PRIVATE)
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    val statuses = remember(context, childCloudKey, refreshTick) {
        ContentPackCatalog.inspectStatuses(context, prefs, childCloudKey)
    }

    val trailingBelow = isScreenTooTightForText(420.dp)

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("content_packs_settings_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clayGlassSurface(
                            fillColor = ClayMintTint,
                            lipColor = ClayMintTintLip,
                            cornerRadius = 14.dp,
                            lipHeight = 3.dp
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Modul & Unduhan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                    Text(
                        text = "Lihat ukuran paket tambahan di perangkat ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            statuses.forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(thickness = 1.dp, color = ClayCardLip.copy(alpha = 0.45f))
                }
                val trailing: @Composable () -> Unit = {
                    when {
                        item.spec.id == ContentPackId.QURAN_JUZ30_AUDIO && item.localBytes > 0L -> {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ClayCreamCanvas)
                                    .border(HahoTokens.OutlineHairline, SoftTapEdge, RoundedCornerShape(14.dp))
                                    .clickable(role = Role.Button) {
                                        onClearJuz30Cache()
                                        refreshTick++
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus audio tersimpan",
                                    tint = ClayCocoa,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Hapus",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ClayCocoa
                                )
                            }
                        }
                        item.isInstalledOrCached -> {
                            ClayGlassPill(
                                text = "Tersedia",
                                fillColor = ClayMintTint,
                                lipColor = ClayMintTintLip,
                                textColor = ForestTeal,
                                icon = Icons.Rounded.DownloadDone
                            )
                        }
                        else -> {
                            ClayGlassPill(
                                text = item.spec.approxSizeLabel,
                                fillColor = ClaySunnyTint,
                                lipColor = ClaySunnyTintLip,
                                textColor = ClayCocoa
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.spec.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ClayCocoa
                        )
                        val sizeNote = if (item.localBytes > 0L) {
                            "Tersimpan: ${ContentPackCatalog.formatBytes(item.localBytes)}"
                        } else {
                            "Perkiraan ukuran: ${item.spec.approxSizeLabel}"
                        }
                        Text(
                            text = sizeNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        if (trailingBelow) trailing()
                    }
                    if (!trailingBelow) trailing()
                }
            }
        }
    }
}
