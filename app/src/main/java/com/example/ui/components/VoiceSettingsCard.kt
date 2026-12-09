package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.IndonesianTtsSpeaker
import com.example.audio.TtsVoiceOption
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSettingsCard(
    autoReadEnabled: Boolean,
    speechRate: Float,
    activeVoiceLabel: String,
    availableVoices: List<TtsVoiceOption>,
    selectedVoiceId: String,
    onToggleAutoRead: (Boolean) -> Unit,
    onSelectSpeechRate: (Float) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val speedChoices = listOf(
        "Pelan (0.85x)" to 0.85f,
        "Normal (0.96x)" to 0.96f,
        "Cepat (1.08x)" to 1.08f
    )

    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_settings_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(PastelButter, RoundedCornerShape(12.dp))
                            .border(2.dp, InkPurple, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = InkPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pengaturan Suara (Gratis)",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPurple
                        )
                        Text(
                            text = "Aktif: $activeVoiceLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                }
                HahoButton(
                    text = "Tes Suara",
                    onClick = onPreviewVoice,
                    fillColor = SunYellow,
                    leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                    shadowSize = HahoTokens.ShadowSmall,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("preview_voice_button")
                )
            }

            // Auto-read toggle (OFF by default so kids/parents only hear audio when tapping speaker)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bacakan soal otomatis",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPurple
                    )
                    Text(
                        text = "Jika dimatikan, suara hanya berbunyi saat tombol speaker diketuk.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted
                    )
                }
                Switch(
                    checked = autoReadEnabled,
                    onCheckedChange = onToggleAutoRead,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = KomoGreen,
                        uncheckedThumbColor = InkPurple,
                        uncheckedTrackColor = SurfaceWhite,
                        uncheckedBorderColor = InkPurple
                    ),
                    modifier = Modifier.testTag("auto_read_switch")
                )
            }

            // Speech rate selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Kecepatan bicara:",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speedChoices.forEachIndexed { idx, (label, rate) ->
                        val active = abs(speechRate - rate) < 0.05f
                        HahoTile(
                            fillColor = if (active) PastelSky else PaperWarm,
                            cornerRadius = HahoTokens.RadiusPill,
                            shadowSize = if (active) HahoTokens.ShadowSmall else 2.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { onSelectSpeechRate(rate) },
                            modifier = Modifier.testTag("speech_rate_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkPurple
                            )
                        }
                    }
                }
            }

            if (availableVoices.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pilih suara Bahasa Indonesia di perangkat:",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPurple
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableVoices.forEachIndexed { idx, voice ->
                            val isSelected = selectedVoiceId == voice.id ||
                                (selectedVoiceId.isBlank() && idx == 0)
                            HahoTile(
                                fillColor = if (isSelected) PastelMint else PaperWarm,
                                cornerRadius = HahoTokens.RadiusPill,
                                shadowSize = if (isSelected) HahoTokens.ShadowSmall else 2.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                onClick = { onSelectVoice(voice.id) },
                                modifier = Modifier.testTag("voice_option_$idx")
                            ) {
                                Text(
                                    text = voice.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPurple
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Mengutamakan suara Google Speech Services (gratis & offline). Di emulator pratinjau suara bawaan lebih datar, namun di HP Android jauh lebih natural setelah mengunduh paket suara Google HD.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
            }

            HahoButton(
                text = "Unduh Suara Google HD (Gratis)",
                onClick = { IndonesianTtsSpeaker.openInstallVoiceData(context) },
                fillColor = PastelMint,
                leadingIcon = Icons.Rounded.Download,
                shadowSize = HahoTokens.ShadowSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("install_hd_voice_button")
            )
        }
    }
}
