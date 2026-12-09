package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Offline Bahasa Indonesia Text-to-Speech helper so Fase A kids can play audio-first
 * without needing to read long prompts, and Fase B/C kids can listen to word problems.
 */
class IndonesianTtsSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false

    private val indonesianLocale = Locale("id", "ID")
    private val englishLocale = Locale.US
    private var currentLocaleTag: String = "id"

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    applyLocale(useEnglish = false)
                    tts?.setSpeechRate(0.92f)
                    tts?.setPitch(1.05f)
                    isReady = true
                }
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    private fun applyLocale(useEnglish: Boolean) {
        val targetTag = if (useEnglish) "en" else "id"
        if (currentLocaleTag == targetTag && isReady) return
        val locale = if (useEnglish) englishLocale else indonesianLocale
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            tts?.language = Locale.getDefault()
        }
        currentLocaleTag = targetTag
    }

    fun speak(text: String, useEnglish: Boolean = false) {
        if (!isReady || text.isBlank()) return
        try {
            applyLocale(useEnglish)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "haho_tts_${text.hashCode()}")
        } catch (_: Exception) {
            // Gracefully ignore on devices without TTS audio service
        }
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
}
