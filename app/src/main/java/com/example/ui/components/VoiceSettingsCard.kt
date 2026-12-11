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
    val context = LocalContext.current
    val speedChoices = listOf(
        "Pelan (0.85x)" to 0.85f,
        "Sedang (0.96x)" to 0.96f,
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

            // Gemini 3.1 Flash TTS Preview toggle (ON by default, falls back to device TTS when offline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PastelMint.copy(alpha = 0.45f), RoundedCornerShape(HahoTokens.RadiusMedium))
                    .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = InkPurple,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Suara Alami Gemini 3.1 Flash",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPurple
                    )
                    Text(
                        text = "Gratis tanpa biaya tambahan. Saat tanpa internet, otomatis memakai suara perangkat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted
                    )
                }
                Switch(
                    checked = useGeminiTts,
                    onCheckedChange = onToggleGeminiTts,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = KomoGreen,
                        uncheckedThumbColor = InkPurple,
                        uncheckedTrackColor = SurfaceWhite,
                        uncheckedBorderColor = InkPurple
                    ),
                    modifier = Modifier.testTag("gemini_tts_switch")
                )
            }

            if (isGeminiTtsLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PastelSky.copy(alpha = 0.5f), RoundedCornerShape(HahoTokens.RadiusMedium))
                        .border(1.5.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = InkPurple,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Sedang menyiapkan suara Gemini...",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurple
                    )
                }
            } else if (!voiceStatusMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PastelPeach, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .border(1.5.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = voiceStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurple
                    )
                }
            }

            val appCheckState by AppCheckStatus.state.collectAsState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_check_status_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (appCheckState) {
                            is AppCheckState.Ready -> "Suara Gemini: siap"
                            is AppCheckState.Unknown -> "Suara Gemini: memeriksa…"
                            is AppCheckState.Failed -> "Suara Gemini: belum terhubung"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPurple
                    )
                    (appCheckState as? AppCheckState.Failed)?.let { failed ->
                        Text(
                            text = failed.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPurpleMuted
                        )
                    }
                }
                if (appCheckState is AppCheckState.Failed) {
                    TextButton(
                        onClick = { AppCheckStatus.retry() },
                        modifier = Modifier
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .testTag("app_check_retry_button")
                    ) {
                        Text(
                            text = "Coba lagi",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPurple
                        )
                    }
                }
            }

            if (arabicVoiceStatus.isNotBlank()) {
                Column(modifier = Modifier.fillMaxWidth().testTag("arabic_voice_status_row")) {
                    Text(
                        text = "Suara bahasa Arab",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPurple
                    )
                    Text(
                        text = arabicVoiceStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPurpleMuted
                    )
                }
            }

            if (useGeminiTts) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pilih karakter suara Gemini",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPurple
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GeminiTtsEngine.AVAILABLE_VOICES.forEachIndexed { idx, voice ->
                            val isSelected = geminiVoiceName == voice.id
                            HahoTile(
                                fillColor = if (isSelected) PastelMint else PaperWarm,
                                cornerRadius = HahoTokens.RadiusPill,
                                shadowSize = if (isSelected) HahoTokens.ShadowSmall else 2.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = { onSelectGeminiVoice(voice.id) },
                                modifier = Modifier.testTag("gemini_voice_$idx")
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

            // Speech rate selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Kecepatan suara",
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
                        text = "Suara cadangan di perangkat (saat tanpa internet)",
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
                    text = "Untuk suara cadangan tanpa internet yang lebih jernih, unduh paket suara Google bahasa Indonesia gratis di pengaturan perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
            }

            HahoButton(
                text = "Unduh Paket Suara Cadangan (Gratis)",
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
