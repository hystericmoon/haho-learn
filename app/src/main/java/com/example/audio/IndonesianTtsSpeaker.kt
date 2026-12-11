package com.example.audio

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.util.Log
import android.speech.tts.Voice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

data class TtsVoiceOption(
    val id: String,
    val label: String,
    val isHighQuality: Boolean,
    val requiresNetwork: Boolean
)

/**
 * Dual-engine Indonesian & English voice speaker:
 * - Primary: Gemini 3.1 Flash TTS Preview via Firebase AI Logic (natural voice, free tier, no API key)
 * - Fallback: On-device Google/Android TextToSpeech so every lesson stays audible without internet.
 */
class IndonesianTtsSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private val geminiEngine = GeminiTtsEngine(appContext)
    private val speakerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false
    @Volatile
    private var speakJob: Job? = null

    private val indonesianLocale = Locale("id", "ID")
    private val englishLocale = Locale.US
    private var currentLocaleTag: String = ""
    private var preferredIndonesianVoiceId: String? = null
    private var activeDeviceVoiceName: String = "Suara Bawaan"
    private var speechRate: Float = 0.96f
    private var usingGoogleEngine: Boolean = false

    @Volatile
    private var useGeminiTts: Boolean = true
    @Volatile
    private var geminiVoiceName: String = GeminiTtsEngine.DEFAULT_VOICE

    private var statusListener: ((isLoading: Boolean, statusMessage: String?) -> Unit)? = null

    /** Called with true when an Arabic line could not be spoken (no Gemini, no Arabic device voice). */
    private var arabicUnavailableListener: ((Boolean) -> Unit)? = null
    private val arabicLocale = Locale("ar")

    init {
        initEngine(preferGoogle = true)
    }

    fun setStatusListener(listener: ((isLoading: Boolean, statusMessage: String?) -> Unit)?) {
        statusListener = listener
    }

    fun setArabicUnavailableListener(listener: ((Boolean) -> Unit)?) {
        arabicUnavailableListener = listener
    }

    /** True when the tablet itself has an Arabic voice installed. */
    fun isDeviceArabicAvailable(): Boolean {
        val engine = tts ?: return false
        if (!isReady) return false
        return try {
            engine.isLanguageAvailable(arabicLocale) >= TextToSpeech.LANG_AVAILABLE
        } catch (_: Exception) {
            false
        }
    }

    /** Plain-words status for the parent area. */
    fun getArabicVoiceLabel(): String = when {
        isGeminiArabicPossible() -> "Suara Gemini (dengan cadangan suara tablet)"
        isDeviceArabicAvailable() -> "Suara tablet"
        else -> "Belum tersedia di tablet ini (teks Latin ditampilkan)"
    }

    /** True when Gemini may be tried for Arabic right now. */
    fun isGeminiArabicPossible(): Boolean = useGeminiTts && !AppCheckStatus.isGeminiBlocked()

    fun setUseGeminiTts(enabled: Boolean) {
        useGeminiTts = enabled
        if (enabled) {
            warmUpGemini()
        } else {
            speakJob?.cancel()
            geminiEngine.stopPlayback()
            statusListener?.invoke(false, null)
        }
    }

    fun setGeminiVoice(voiceName: String) {
        geminiVoiceName = GeminiTtsEngine.AVAILABLE_VOICES
            .firstOrNull { it.id == voiceName }
            ?.id ?: GeminiTtsEngine.DEFAULT_VOICE
        if (useGeminiTts) {
            warmUpGemini()
        }
    }

    fun warmUpGemini() {
        if (!useGeminiTts) return
        val voice = geminiVoiceName
        speakerScope.launch {
            geminiEngine.warmUp(voice)
        }
    }

    fun prefetch(text: String, useEnglish: Boolean = false, slowMode: Boolean = false) {
        if (!useGeminiTts || text.isBlank()) return
        if (AppCheckStatus.isGeminiBlocked() || AppCheckStatus.needsRetryRefresh()) return
        val naturalText = formatNaturalSpeech(text, useEnglish)
        val voiceToUse = geminiVoiceName
        speakerScope.launch {
            geminiEngine.prefetch(
                text = naturalText,
                voiceName = voiceToUse,
                useEnglish = useEnglish,
                slowMode = slowMode
            )
        }
    }

    fun prefetchArabic(text: String) {
        if (!useGeminiTts || text.isBlank()) return
        if (AppCheckStatus.isGeminiBlocked() || AppCheckStatus.needsRetryRefresh()) return
        val voiceToUse = geminiVoiceName
        speakerScope.launch {
            geminiEngine.prefetch(
                text = text.trim(), voiceName = voiceToUse, useEnglish = false,
                slowMode = true, useArabic = true
            )
        }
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

    fun getActiveVoiceLabel(): String = if (useGeminiTts) {
        "Gemini 3.1 Flash • ${GeminiTtsEngine.labelFor(geminiVoiceName)}"
    } else {
        activeDeviceVoiceName
    }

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
                activeDeviceVoiceName = friendlyVoiceLabel(chosenVoice)
            }
        } else {
            val result = engine.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.language = Locale.getDefault()
            }
            if (!useEnglish) {
                activeDeviceVoiceName = if (usingGoogleEngine) "Suara Google" else "Suara Sistem"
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
        if (text.isBlank()) return
        val naturalText = formatNaturalSpeech(text, useEnglish)
        stop()

        if (!useGeminiTts) {
            speakWithDeviceTts(naturalText, useEnglish, slowMode)
            return
        }

        if (AppCheckStatus.isGeminiBlocked()) {
            fallBackToDevice(naturalText, useEnglish, slowMode)
            return
        }

        val voiceToUse = geminiVoiceName
        val rateToUse = speechRate
        speakJob = speakerScope.launch {
            try {
                if (AppCheckStatus.needsRetryRefresh()) {
                    // Window passed: one forced token refresh decides whether to try Gemini again.
                    if (!AppCheckStatus.refreshAndAwait()) {
                        fallBackToDevice(naturalText, useEnglish, slowMode)
                        return@launch
                    }
                }
                statusListener?.invoke(true, null)
                val result = geminiEngine.synthesizeAndPlay(
                    text = naturalText,
                    voiceName = voiceToUse,
                    useEnglish = useEnglish,
                    slowMode = slowMode,
                    speechRate = rateToUse,
                    onAudioStarted = {
                        // Hide loading spinner the moment the first streamed audio frame plays.
                        statusListener?.invoke(false, null)
                    }
                )
                if (result.isSuccess) {
                    statusListener?.invoke(false, null)
                } else {
                    Log.w(TAG, "Gemini TTS failed", result.exceptionOrNull())
                    AppCheckStatus.reportError(result.exceptionOrNull())
                    fallBackToDevice(naturalText, useEnglish, slowMode)
                }
            } catch (e: CancellationException) {
                statusListener?.invoke(false, null)
                throw e
            }
        }
    }

    /** Device voice fallback; the child sees one short notice per app session, never error text. */
    private fun fallBackToDevice(naturalText: String, useEnglish: Boolean, slowMode: Boolean) {
        val notice = if (fallbackNoticeShown.compareAndSet(false, true)) FALLBACK_NOTICE else null
        statusListener?.invoke(false, notice)
        speakWithDeviceTts(naturalText, useEnglish, slowMode)
    }

    private fun speakWithDeviceTts(naturalText: String, useEnglish: Boolean, slowMode: Boolean) {
        if (!isReady || naturalText.isBlank()) return
        try {
            applyBestVoice(useEnglish)
            val rate = if (slowMode) 0.76f else speechRate
            tts?.setSpeechRate(rate)
            tts?.speak(naturalText, TextToSpeech.QUEUE_FLUSH, null, "haho_tts_${naturalText.hashCode()}")
        } catch (_: Exception) {
        }
    }

    /**
     * Speaks the Indonesian line, then the Arabic-only line with an Arabic voice (Gemini first,
     * then the device voice). If no Arabic voice exists, nothing Arabic is spoken: a one-time
     * notice is shown and the listener tells the screen to show the Latin text instead.
     */
    fun speakWithArabic(text: String, arabic: String, slowMode: Boolean = false) {
        if (arabic.isBlank()) {
            speak(text, useEnglish = false, slowMode = slowMode)
            return
        }
        stop()
        val naturalText = formatNaturalSpeech(text, false)
        if (!useGeminiTts || AppCheckStatus.isGeminiBlocked()) {
            speakIdThenArabicOnDevice(naturalText, arabic, slowMode)
            return
        }
        val voiceToUse = geminiVoiceName
        val rateToUse = speechRate
        speakJob = speakerScope.launch {
            try {
                if (AppCheckStatus.needsRetryRefresh() && !AppCheckStatus.refreshAndAwait()) {
                    speakIdThenArabicOnDevice(naturalText, arabic, slowMode)
                    return@launch
                }
                statusListener?.invoke(true, null)
                if (naturalText.isNotBlank()) {
                    val idResult = geminiEngine.synthesizeAndPlay(
                        text = naturalText, voiceName = voiceToUse, useEnglish = false,
                        slowMode = false, speechRate = rateToUse
                    )
                    if (idResult.isFailure) {
                        AppCheckStatus.reportError(idResult.exceptionOrNull())
                        speakIdThenArabicOnDevice(naturalText, arabic, slowMode)
                        return@launch
                    }
                }
                val arResult = geminiEngine.synthesizeAndPlay(
                    text = arabic.trim(), voiceName = voiceToUse, useEnglish = false,
                    slowMode = true, speechRate = rateToUse, useArabic = true
                )
                statusListener?.invoke(false, null)
                if (arResult.isSuccess) {
                    arabicUnavailableListener?.invoke(false)
                } else {
                    Log.w(TAG, "Gemini Arabic TTS failed", arResult.exceptionOrNull())
                    speakArabicOnDevice(arabic, queueAdd = false)
                }
            } catch (e: CancellationException) {
                statusListener?.invoke(false, null)
                throw e
            }
        }
    }

    private fun speakIdThenArabicOnDevice(naturalText: String, arabic: String, slowMode: Boolean) {
        statusListener?.invoke(false, null)
        val idSpoken = naturalText.isNotBlank() && isReady
        if (idSpoken) speakWithDeviceTts(naturalText, useEnglish = false, slowMode = slowMode)
        speakArabicOnDevice(arabic, queueAdd = idSpoken)
    }

    private fun speakArabicOnDevice(arabic: String, queueAdd: Boolean) {
        val engine = tts
        if (engine == null || !isDeviceArabicAvailable()) {
            if (arabicNoticeShown.compareAndSet(false, true)) {
                statusListener?.invoke(false, ARABIC_NOTICE)
            }
            arabicUnavailableListener?.invoke(true)
            return
        }
        try {
            engine.setLanguage(arabicLocale)
            engine.setSpeechRate(0.8f)
            // The next Indonesian/English line must re-apply its own voice.
            currentLocaleTag = "ar"
            engine.speak(
                arabic.trim(),
                if (queueAdd) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH,
                null,
                "haho_tts_ar_${arabic.hashCode()}"
            )
            arabicUnavailableListener?.invoke(false)
        } catch (_: Exception) {
            arabicUnavailableListener?.invoke(true)
        }
    }

    fun previewIndonesianVoice() {
        speak("Assalamualaikum! Aku Komo. Ayo kita belajar bersama dengan gembira hari ini!", useEnglish = false)
    }

    fun stop() {
        speakJob?.cancel()
        speakJob = null
        geminiEngine.stopPlayback()
        statusListener?.invoke(false, null)
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        stop()
        speakerScope.cancel()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }

    companion object {
        private const val TAG = "IndonesianTts"
        private const val FALLBACK_NOTICE = "Suara Komo sedang istirahat. Pakai suara tablet dulu ya."
        const val ARABIC_NOTICE = "Suara bahasa Arab belum tersedia di tablet ini."
        private val arabicNoticeShown = java.util.concurrent.atomic.AtomicBoolean(false)
        private val fallbackNoticeShown = java.util.concurrent.atomic.AtomicBoolean(false)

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
