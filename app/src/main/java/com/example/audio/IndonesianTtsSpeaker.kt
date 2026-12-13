package com.example.audio

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Kept for the stored voice setting and the parent screen state; the device voice list is gone. */
data class TtsVoiceOption(
    val id: String,
    val label: String,
    val isHighQuality: Boolean,
    val requiresNetwork: Boolean
)

/**
 * Speaks lists of [VoiceUnit]s from downloaded/bundled Komo clips (voice "Kore").
 * When a clip is not ready yet, falls back to the tablet's built-in voice (grouping
 * adjacent missing units of the same language/speed so sentences read smoothly).
 */
class IndonesianTtsSpeaker internal constructor(
    private val clips: ClipSink,
    private val deviceFallback: FallbackSink,
    private val geminiEngineProvider: () -> GeminiTtsEngine? = { null }
) {
    constructor(context: Context) : this(
        clips = BundledClipPlayer(context.applicationContext),
        deviceFallback = DeviceTtsFallback(context.applicationContext),
        geminiEngineProvider = { GeminiTtsEngine(context.applicationContext) }
    )

    private val geminiEngine: GeminiTtsEngine? by lazy { geminiEngineProvider() }
    private val speakerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var speakJob: Job? = null

    private var statusListener: ((isLoading: Boolean, statusMessage: String?) -> Unit)? = null

    fun setStatusListener(listener: ((isLoading: Boolean, statusMessage: String?) -> Unit)?) {
        statusListener = listener
    }

    fun getActiveVoiceLabel(): String = "Suara Komo (cadangan suara tablet)"

    fun speak(parts: List<VoiceUnit>) {
        stop()
        if (parts.isEmpty()) return
        speakJob = speakerScope.launch {
            speakUnits(parts)
        }
    }

    internal suspend fun speakUnits(parts: List<VoiceUnit>) {
        try {
            var run = ArrayList<String>()
            var idx = 0
            while (idx < parts.size) {
                val unit = parts[idx]
                if (clips.hasClip(unit.key)) {
                    run.add(unit.key)
                    idx++
                    continue
                }
                if (run.isNotEmpty()) {
                    clips.play(run)
                    run = ArrayList()
                }
                // Group adjacent missing units with the same language & speed into one smooth utterance.
                val missingGroup = ArrayList<VoiceUnit>()
                while (idx < parts.size &&
                    !clips.hasClip(parts[idx].key) &&
                    parts[idx].lang == unit.lang &&
                    parts[idx].slow == unit.slow
                ) {
                    clips.logMissing(parts[idx])
                    missingGroup.add(parts[idx])
                    idx++
                }
                speakMissingGroup(missingGroup, unit.lang, unit.slow)
            }
            if (run.isNotEmpty()) clips.play(run)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Speech failed", e)
        }
    }

    private suspend fun speakMissingGroup(group: List<VoiceUnit>, lang: String, slow: Boolean) {
        val combinedText = group.joinToString(" ") { it.text }.trim()
        if (combinedText.isEmpty()) return
        if (GEMINI_LAST_TRY && !AppCheckStatus.isGeminiBlocked()) {
            val engine = geminiEngine
            if (engine != null) {
                val result = engine.synthesizeAndPlay(
                    text = combinedText,
                    voiceName = GeminiTtsEngine.DEFAULT_VOICE,
                    useEnglish = lang == SpeechUnits.EN,
                    slowMode = slow,
                    speechRate = 1f,
                    useArabic = lang == SpeechUnits.AR
                )
                if (result.isSuccess) return
                Log.w(TAG, "Gemini last try failed", result.exceptionOrNull())
                AppCheckStatus.reportError(result.exceptionOrNull())
            }
        }
        deviceFallback.speak(combinedText, lang, slow)
    }

    fun previewVoice() {
        speak(SpeechUnits.preview())
    }

    fun stop() {
        speakJob?.cancel()
        speakJob = null
        clips.stop()
        deviceFallback.stop()
        if (GEMINI_LAST_TRY) geminiEngine?.stopPlayback()
        statusListener?.invoke(false, null)
    }

    fun shutdown() {
        stop()
        deviceFallback.shutdown()
        speakerScope.cancel()
    }

    companion object {
        private const val TAG = "IndonesianTts"

        /** Last try with live Gemini for a clip that is missing. Off by default. */
        const val GEMINI_LAST_TRY = false

        fun formatNaturalSpeech(raw: String, useEnglish: Boolean): String =
            SpeechUnits.formatNaturalSpeech(raw, useEnglish)
    }
}
