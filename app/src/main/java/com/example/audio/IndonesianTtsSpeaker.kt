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
 * Plays a spoken segment only when every clip in that segment is available so sentences
 * never drop words in the middle or mix voices.
 */
class IndonesianTtsSpeaker internal constructor(
    private val clips: ClipSink,
    private val geminiEngineProvider: () -> GeminiTtsEngine? = { null }
) {
    constructor(context: Context) : this(
        clips = BundledClipPlayer(context.applicationContext),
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

    fun getActiveVoiceLabel(): String = "Suara Komo (bawaan aplikasi)"

    fun speak(parts: List<VoiceUnit>) {
        stop()
        if (!VOICE_ENABLED || parts.isEmpty()) return
        speakJob = speakerScope.launch {
            speakUnits(parts)
        }
    }

    internal suspend fun speakUnits(parts: List<VoiceUnit>) {
        isCurrentlySpeaking = true
        try {
            val readyKeys = ArrayList<String>(parts.size)
            for (segment in splitSegments(parts)) {
                val missing = segment.filterNot { clips.hasClip(it.key) }
                if (missing.isEmpty()) {
                    segment.mapTo(readyKeys) { it.key }
                    continue
                }
                missing.forEach(clips::logMissing)
                if (GEMINI_LAST_TRY && !AppCheckStatus.isGeminiBlocked()) {
                    if (readyKeys.isNotEmpty()) {
                        clips.play(readyKeys)
                        readyKeys.clear()
                    }
                    speakLive(segment)
                }
            }
            if (readyKeys.isNotEmpty()) clips.play(readyKeys)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Speech failed", e)
        } finally {
            isCurrentlySpeaking = false
        }
    }

    /**
     * Splits [parts] into independent spoken segments (separating leading praise and language
     * changes such as Indonesian + Arabic) so an incomplete segment is skipped as a whole.
     */
    private fun splitSegments(parts: List<VoiceUnit>): List<List<VoiceUnit>> {
        if (parts.isEmpty()) return emptyList()
        val segments = ArrayList<List<VoiceUnit>>()
        var start = 0
        if (parts.size > 1 &&
            parts[0].lang == SpeechUnits.ID &&
            !parts[0].slow &&
            parts[0].text == SpeechUnits.PRAISE
        ) {
            segments.add(listOf(parts[0]))
            start = 1
        }
        var current = ArrayList<VoiceUnit>()
        for (i in start until parts.size) {
            val unit = parts[i]
            if (current.isNotEmpty() && current.last().lang != unit.lang) {
                segments.add(current)
                current = ArrayList()
            }
            current.add(unit)
        }
        if (current.isNotEmpty()) segments.add(current)
        return segments
    }

    private suspend fun speakLive(segment: List<VoiceUnit>) {
        val engine = geminiEngine ?: return
        val lang = segment.first().lang
        val slow = segment.any { it.slow }
        val text = segment.joinToString(" ") { it.text }.trim()
        if (text.isEmpty()) return
        val result = engine.synthesizeAndPlay(
            text = text,
            voiceName = GeminiTtsEngine.DEFAULT_VOICE,
            useEnglish = lang == SpeechUnits.EN,
            slowMode = slow,
            speechRate = 1f,
            useArabic = lang == SpeechUnits.AR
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
        isCurrentlySpeaking = false
        clips.stop()
        if (GEMINI_LAST_TRY) geminiEngine?.stopPlayback()
        statusListener?.invoke(false, null)
    }

    fun shutdown() {
        stop()
        speakerScope.cancel()
    }

    companion object {
        private const val TAG = "IndonesianTts"

        /** Global master switch for lesson voice playback and voice-pack downloads. */
        const val VOICE_ENABLED = true

        /** Last try with live Gemini for a missing segment. Off by default. */
        const val GEMINI_LAST_TRY = false

        /** Read by [ClaySoundEffects] to duck button clicks while the teacher voice plays. */
        @Volatile
        var isCurrentlySpeaking: Boolean = false
            internal set

        fun formatNaturalSpeech(raw: String, useEnglish: Boolean): String =
            SpeechUnits.formatNaturalSpeech(raw, useEnglish)
    }
}
