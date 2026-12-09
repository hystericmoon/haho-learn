package com.example.audio

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

data class TtsVoiceOption(
    val id: String,
    val label: String,
    val isHighQuality: Boolean,
    val requiresNetwork: Boolean
)

/**
 * 100% Free, Offline-First Bahasa Indonesia & English Text-to-Speech helper.
 *
 * Explicitly prefers Google Speech Services ("com.google.android.tts") over legacy
 * robotic AOSP engines when available, ranks high-quality neural voices highest,
 * normalizes math/currency symbols into natural spoken Indonesian phrasing,
 * supports adjustable speed, and provides a 1-tap shortcut to download Google's
 * free HD Indonesian voice data on real Android devices.
 */
class IndonesianTtsSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false

    private val indonesianLocale = Locale("id", "ID")
    private val englishLocale = Locale.US
    private var currentLocaleTag: String = ""
    private var preferredIndonesianVoiceId: String? = null
    private var activeVoiceName: String = "Suara Bawaan"
    private var speechRate: Float = 0.96f
    private var usingGoogleEngine: Boolean = false

    init {
        initEngine(preferGoogle = true)
    }

    private fun initEngine(preferGoogle: Boolean) {
        try {
            val listener = TextToSpeech.OnInitListener { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    usingGoogleEngine = preferGoogle
                    tts?.setPitch(1.0f)
                    tts?.setSpeechRate(speechRate)
                    applyBestVoice(useEnglish = false)
                } else if (preferGoogle) {
                    // Gracefully fall back to default system engine if Google TTS isn't installed
                    initEngine(preferGoogle = false)
                } else {
                    isReady = false
                }
            }
            tts = if (preferGoogle) {
                TextToSpeech(appContext, listener, "com.google.android.tts")
            } else {
                TextToSpeech(appContext, listener)
            }
        } catch (_: Exception) {
            if (preferGoogle) {
                initEngine(preferGoogle = false)
            } else {
                isReady = false
            }
        }
    }

    fun getActiveVoiceLabel(): String = activeVoiceName

    fun isGoogleSpeechEngineActive(): Boolean = usingGoogleEngine

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.75f, 1.25f)
        try {
            tts?.setSpeechRate(speechRate)
        } catch (_: Exception) {
        }
    }

    fun getAvailableIndonesianVoices(): List<TtsVoiceOption> {
        val engine = tts ?: return emptyList()
        if (!isReady) return emptyList()
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        return voices
            .filter { isMatchingLocale(it, useEnglish = false) }
            .sortedByDescending { scoreVoice(it) }
            .mapIndexed { idx, voice ->
                val qualityTag = when {
                    voice.quality >= Voice.QUALITY_VERY_HIGH -> "Sangat Jernih"
                    voice.quality >= Voice.QUALITY_HIGH -> "Alami"
                    else -> "Standar"
                }
                val modeTag = if (voice.isNetworkConnectionRequired) "Perlu Internet" else "Tanpa Internet"
                TtsVoiceOption(
                    id = voice.name,
                    label = "Suara ${idx + 1} ($qualityTag • $modeTag)",
                    isHighQuality = voice.quality >= Voice.QUALITY_HIGH,
                    requiresNetwork = voice.isNetworkConnectionRequired
                )
            }
            .take(6)
    }

    fun selectIndonesianVoice(voiceId: String?) {
        preferredIndonesianVoiceId = voiceId?.takeIf { it.isNotBlank() }
        currentLocaleTag = ""
        if (isReady) {
            applyBestVoice(useEnglish = false)
        }
    }

    private fun applyBestVoice(useEnglish: Boolean) {
        val engine = tts ?: return
        val targetTag = if (useEnglish) "en" else "id"
        if (currentLocaleTag == targetTag) return

        val locale = if (useEnglish) englishLocale else indonesianLocale
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        val matchingVoices = voices.filter { isMatchingLocale(it, useEnglish) }
        val chosenVoice: Voice? = if (!useEnglish && preferredIndonesianVoiceId != null) {
            matchingVoices.firstOrNull { it.name == preferredIndonesianVoiceId }
                ?: matchingVoices.maxByOrNull { scoreVoice(it) }
        } else {
            matchingVoices.maxByOrNull { scoreVoice(it) }
        }

        if (chosenVoice != null) {
            engine.voice = chosenVoice
            if (!useEnglish) {
                activeVoiceName = friendlyVoiceLabel(chosenVoice)
            }
        } else {
            val result = engine.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.language = Locale.getDefault()
            }
            if (!useEnglish) {
                activeVoiceName = if (usingGoogleEngine) "Suara Google" else "Suara Sistem"
            }
        }

        engine.setPitch(1.0f)
        engine.setSpeechRate(if (useEnglish) (speechRate * 0.94f).coerceAtLeast(0.8f) else speechRate)
        currentLocaleTag = targetTag
    }

    private fun isMatchingLocale(voice: Voice, useEnglish: Boolean): Boolean {
        val lang = voice.locale?.language?.lowercase(Locale.ROOT).orEmpty()
        return if (useEnglish) {
            lang == "en"
        } else {
            lang == "id" || lang == "in"
        }
    }

    private fun scoreVoice(voice: Voice): Int {
        var score = 0
        val lowerName = voice.name.lowercase(Locale.ROOT)

        score += when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> 520
            voice.quality >= Voice.QUALITY_HIGH -> 360
            voice.quality >= Voice.QUALITY_NORMAL -> 150
            else -> 20
        }

        if (!voice.isNetworkConnectionRequired) score += 90 else score += 45
        if (lowerName.contains("idc") || lowerName.contains("idf") || lowerName.contains("ide")) score += 90
        if (lowerName.contains("neural") || lowerName.contains("wavenet")) score += 130
        if (lowerName.contains("espeak") || lowerName.contains("pico") || lowerName.contains("robot")) score -= 450

        val features = voice.features.orEmpty()
        if (features.any { it.contains("notInstalled", ignoreCase = true) }) {
            score -= 650
        }
        return score
    }

    private fun friendlyVoiceLabel(voice: Voice): String {
        val quality = when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> "Sangat Jernih"
            voice.quality >= Voice.QUALITY_HIGH -> "Alami"
            else -> "Standar"
        }
        val mode = if (voice.isNetworkConnectionRequired) "Perlu Internet" else "Tanpa Internet"
        val prefix = if (usingGoogleEngine) "Google" else "Sistem"
        return "$prefix $quality ($mode)"
    }

    fun speak(text: String, useEnglish: Boolean = false, slowMode: Boolean = false) {
        if (!isReady || text.isBlank()) return
        try {
            applyBestVoice(useEnglish)
            val rate = if (slowMode) 0.76f else speechRate
            tts?.setSpeechRate(rate)
            val naturalText = formatNaturalSpeech(text, useEnglish)
            tts?.speak(naturalText, TextToSpeech.QUEUE_FLUSH, null, "haho_tts_${naturalText.hashCode()}")
        } catch (_: Exception) {
        }
    }

    fun previewIndonesianVoice() {
        speak("Assalamualaikum! Aku Komo. Ayo kita belajar bersama dengan gembira hari ini!", useEnglish = false)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }

    companion object {
        fun formatNaturalSpeech(raw: String, useEnglish: Boolean): String {
            var text = raw.trim()
            if (useEnglish) {
                text = text
                    .replace("___", " blank ")
                    .replace("=", " equals ")
                return text
            }
            return text
                .replace("___", " titik-titik ")
                .replace("cm³", " sentimeter kubik")
                .replace("cm²", " sentimeter persegi")
                .replace("m²", " meter persegi")
                .replace("1/2", "setengah")
                .replace("1/4", "seperempat")
                .replace("3/4", "tiga perempat")
                .replace("×", " kali ")
                .replace("÷", " dibagi ")
                .replace("+", " ditambah ")
                .replace("=", " sama dengan ")
                .replace("°", " derajat")
                .replace("%", " persen")
                .replace("Rp", "rupiah ")
                .replace("→", " lalu ")
                .replace("•", ", ")
        }

        fun openInstallVoiceData(context: Context) {
            try {
                val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
            } catch (_: Exception) {
                try {
                    val settingsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(settingsIntent)
                } catch (_: Exception) {
                }
            }
        }
    }
}
