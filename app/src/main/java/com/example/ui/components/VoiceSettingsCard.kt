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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.AppCheckState
import com.example.audio.AppCheckStatus
import com.example.audio.GeminiTtsEngine
import com.example.audio.IndonesianTtsSpeaker
import com.example.audio.TtsVoiceOption
import com.example.ui.theme.BorderCool
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSettingsCard(
    useGeminiTts: Boolean,
    geminiVoiceName: String,
    isGeminiTtsLoading: Boolean,
    voiceStatusMessage: String?,
    arabicVoiceStatus: String = "",
    autoReadEnabled: Boolean,
    speechRate: Float,
    activeVoiceLabel: String,
    availableVoices: List<TtsVoiceOption>,
    selectedVoiceId: String,
    onToggleGeminiTts: (Boolean) -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onSelectSpeechRate: (Float) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Only the bundled voice "Kore" exists now: voice choice, speed, device voices and the
    // Gemini switch are hidden. The parameters stay so the stored settings remain harmless.

    HahoTile(
        fillColor = SurfaceWhite,
        borderColor = BorderCool,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = 1.dp,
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
                            text = "Pengaturan Suara",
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
                    text = if (isGeminiTtsLoading) "Memuat..." else "Tes Suara",
                    onClick = onPreviewVoice,
                    enabled = !isGeminiTtsLoading,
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
                        text = "Jika dimatikan, suara hanya berbunyi saat ikon suara diketuk.",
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
        }
    }
}
