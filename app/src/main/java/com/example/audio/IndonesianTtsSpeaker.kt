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
 * Speaks lists of [VoiceUnit]s from the bundled clips (assets/voice, voice "Kore").
 * A new call stops the earlier speech. A missing clip is skipped (logged in debug builds).
 * There is no device voice. Live Gemini is only a last try for a missing clip, and only
 * when [GEMINI_LAST_TRY] is switched on (off by default).
 */
class IndonesianTtsSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private val clips = BundledClipPlayer(appContext)
    private val geminiEngine: GeminiTtsEngine by lazy { GeminiTtsEngine(appContext) }
    private val speakerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var speakJob: Job? = null

    private var statusListener: ((isLoading: Boolean, statusMessage: String?) -> Unit)? = null

    fun setStatusListener(listener: ((isLoading: Boolean, statusMessage: String?) -> Unit)?) {
        statusListener = listener
    }

    fun getActiveVoiceLabel(): String = "Suara Komo (bawaan aplikasi)"

    fun speak(parts: List<VoiceUnit>) {
        stop()
        if (parts.isEmpty()) return
        speakJob = speakerScope.launch {
            try {
                var run = ArrayList<String>()
                for (unit in parts) {
                    val key = unit.key
                    if (clips.hasClip(key)) {
                        run.add(key)
                        continue
                    }
                    clips.logMissing(unit)
                    if (GEMINI_LAST_TRY && !AppCheckStatus.isGeminiBlocked()) {
                        if (run.isNotEmpty()) {
                            clips.play(run)
                            run = ArrayList()
                        }
                        speakLive(unit)
                    }
                }
                if (run.isNotEmpty()) clips.play(run)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Speech failed", e)
            }
        }
    }

    private suspend fun speakLive(unit: VoiceUnit) {
        val result = geminiEngine.synthesizeAndPlay(
            text = unit.text,
            voiceName = GeminiTtsEngine.DEFAULT_VOICE,
            useEnglish = unit.lang == SpeechUnits.EN,
            slowMode = unit.slow,
            speechRate = 1f,
            useArabic = unit.lang == SpeechUnits.AR
        )
        if (result.isFailure) {
            Log.w(TAG, "Gemini last try failed", result.exceptionOrNull())
            AppCheckStatus.reportError(result.exceptionOrNull())
        }
    }

    fun previewVoice() {
        speak(SpeechUnits.preview())
    }

    fun stop() {
        speakJob?.cancel()
        speakJob = null
        clips.stop()
        if (GEMINI_LAST_TRY) geminiEngine.stopPlayback()
        statusListener?.invoke(false, null)
    }

    fun shutdown() {
        stop()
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
