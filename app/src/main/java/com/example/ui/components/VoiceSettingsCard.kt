package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.TtsVoiceOption
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite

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
    val trailingBelow = isScreenTooTightForText(420.dp)
    val trailing: @Composable () -> Unit = {
        ClayGlassButton(
            text = if (isGeminiTtsLoading) "Memuat..." else "Tes Suara",
            onClick = onPreviewVoice,
            enabled = !isGeminiTtsLoading,
            fillColor = ClaySunnyYellow,
            lipColor = ClaySunnyLip,
            textColor = ClayCocoa,
            leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("preview_voice_button")
        )
    }

    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 4.dp,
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
                            .clayGlassSurface(
                                fillColor = ClaySunnyTint,
                                lipColor = ClaySunnyTintLip,
                                cornerRadius = 14.dp,
                                lipHeight = 3.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = ClayCocoa,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pengaturan Suara",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ClayCocoa
                        )
                        Text(
                            text = "Aktif: $activeVoiceLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        if (trailingBelow) trailing()
                    }
                }
                if (!trailingBelow) trailing()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayGlassSurface(
                        fillColor = ClayCreamCanvas,
                        lipColor = ClayCardLip,
                        cornerRadius = 16.dp,
                        lipHeight = 2.dp,
                        tappable = true
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bacakan soal otomatis",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ClayCocoa
                    )
                    Text(
                        text = "Jika dimatikan, suara hanya berbunyi saat ikon suara diketuk.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                Switch(
                    checked = autoReadEnabled,
                    onCheckedChange = onToggleAutoRead,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = ForestTeal,
                        uncheckedThumbColor = ClayCocoa,
                        uncheckedTrackColor = ClayGlassWhite,
                        uncheckedBorderColor = SoftTapEdge
                    ),
                    modifier = Modifier
                        .semantics { contentDescription = "Baca otomatis soal" }
                        .testTag("auto_read_switch")
                )
            }
        }
    }
}
