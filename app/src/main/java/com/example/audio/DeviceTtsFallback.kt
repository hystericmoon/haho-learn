package com.example.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

internal interface ClipSink {
    fun hasClip(key: String): Boolean
    suspend fun play(keys: List<String>)
    fun stop()
    fun logMissing(unit: VoiceUnit)
}

internal interface FallbackSink {
    suspend fun speak(text: String, lang: String, slow: Boolean)
    fun stop()
    fun shutdown()
}

/**
 * Built-in Android [TextToSpeech] used only when a lesson clip is not in the voice pack yet.
 * Initializes lazily on first missing clip so devices with full packs pay zero startup cost.
 * Prefers Google's offline speech engine and skips Arabic if the tablet lacks an Arabic voice.
 */
internal class DeviceTtsFallback(context: Context) : FallbackSink {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val initLock = Any()
    private val utteranceSeq = AtomicLong(0L)
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var readyDeferred: CompletableDeferred<Boolean>? = null
    @Volatile private var isReady = false
    @Volatile private var isShutdown = false
    @Volatile private var currentLangTag = ""

    private suspend fun ensureReady(): Boolean {
        if (isShutdown) return false
        if (isReady && tts != null) return true
        val deferred = synchronized(initLock) {
            if (isShutdown) return false
            if (isReady && tts != null) return true
            readyDeferred ?: CompletableDeferred<Boolean>().also { created ->
                readyDeferred = created
                main.post { startEngine(preferGoogle = true, deferred = created) }
            }
        }
        return withTimeoutOrNull(INIT_TIMEOUT_MS) { deferred.await() } == true && isReady && tts != null
    }

    private fun startEngine(preferGoogle: Boolean, deferred: CompletableDeferred<Boolean>) {
        if (isShutdown) {
            deferred.complete(false)
            return
        }
        try {
            var created: TextToSpeech? = null
            val listener = TextToSpeech.OnInitListener { status ->
                if (status == TextToSpeech.SUCCESS && created != null && !isShutdown) {
                    attachUtteranceListener(created!!)
                    tts = created
                    isReady = true
                    currentLangTag = ""
                    deferred.complete(true)
                } else {
                    try {
                        created?.shutdown()
                    } catch (_: Exception) {
                    }
                    if (preferGoogle && !isShutdown) {
                        startEngine(preferGoogle = false, deferred = deferred)
                    } else {
                        isReady = false
                        deferred.complete(false)
                    }
                }
            }
            created = if (preferGoogle) {
                TextToSpeech(appContext, listener, GOOGLE_TTS_PACKAGE)
            } else {
                TextToSpeech(appContext, listener)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Device TTS init failed (preferGoogle=$preferGoogle)", e)
            if (preferGoogle && !isShutdown) {
                startEngine(preferGoogle = false, deferred = deferred)
            } else {
                isReady = false
                deferred.complete(false)
            }
        }
    }

    private fun attachUtteranceListener(engine: TextToSpeech) {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                if (utteranceId != null) pending.remove(utteranceId)?.complete(Unit)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId != null) pending.remove(utteranceId)?.complete(Unit)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId != null) pending.remove(utteranceId)?.complete(Unit)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId != null) pending.remove(utteranceId)?.complete(Unit)
            }
        })
    }

    override suspend fun speak(text: String, lang: String, slow: Boolean) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || !ensureReady()) return
        val engine = tts ?: return
        if (!configureLanguage(engine, lang, slow)) return

        val utteranceId = "haho_fb_${utteranceSeq.incrementAndGet()}"
        val done = CompletableDeferred<Unit>()
        pending[utteranceId] = done
        try {
            val result = engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                pending.remove(utteranceId)
                return
            }
            withTimeoutOrNull(SPEAK_TIMEOUT_MS) { done.await() }
        } catch (e: CancellationException) {
            try {
                engine.stop()
            } catch (_: Exception) {
            }
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Device TTS speak failed", e)
        } finally {
            pending.remove(utteranceId)?.complete(Unit)
        }
    }

    private fun configureLanguage(engine: TextToSpeech, lang: String, slow: Boolean): Boolean {
        return try {
            if (lang == SpeechUnits.AR) {
                val availability = engine.isLanguageAvailable(ARABIC_LOCALE)
                if (availability < TextToSpeech.LANG_AVAILABLE) return false
                if (currentLangTag != SpeechUnits.AR) {
                    engine.language = ARABIC_LOCALE
                    currentLangTag = SpeechUnits.AR
                }
                engine.setPitch(1.0f)
                engine.setSpeechRate(if (slow) 0.78f else 0.88f)
                return true
            }

            val targetTag = if (lang == SpeechUnits.EN) SpeechUnits.EN else SpeechUnits.ID
            if (currentLangTag != targetTag) {
                val useEnglish = targetTag == SpeechUnits.EN
                val voices = try {
                    engine.voices.orEmpty()
                } catch (_: Exception) {
                    emptySet()
                }
                val best = voices.filter { isMatchingLocale(it, useEnglish) }.maxByOrNull { scoreVoice(it) }
                if (best != null) {
                    engine.voice = best
                } else {
                    val res = engine.setLanguage(if (useEnglish) ENGLISH_LOCALE else INDONESIAN_LOCALE)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.language = Locale.getDefault()
                    }
                }
                currentLangTag = targetTag
            }
            engine.setPitch(1.0f)
            val rate = when {
                slow -> 0.78f
                targetTag == SpeechUnits.EN -> 0.90f
                else -> 0.96f
            }
            engine.setSpeechRate(rate)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Device TTS language setup failed for $lang", e)
            false
        }
    }

    private fun isMatchingLocale(voice: Voice, useEnglish: Boolean): Boolean {
        val code = voice.locale?.language?.lowercase(Locale.ROOT).orEmpty()
        return if (useEnglish) code == "en" else (code == "id" || code == "in")
    }

    private fun scoreVoice(voice: Voice): Int {
        var score = when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> 520
            voice.quality >= Voice.QUALITY_HIGH -> 360
            voice.quality >= Voice.QUALITY_NORMAL -> 150
            else -> 20
        }
        // Prefer offline voices so missing clips never stall on weak tablet Wi-Fi.
        score += if (!voice.isNetworkConnectionRequired) 140 else 30
        val name = voice.name.lowercase(Locale.ROOT)
        if (name.contains("idc") || name.contains("idf") || name.contains("ide")) score += 90
        if (name.contains("neural") || name.contains("wavenet")) score += 130
        if (name.contains("espeak") || name.contains("pico") || name.contains("robot")) score -= 450
        if (voice.features.orEmpty().any { it.contains("notInstalled", ignoreCase = true) }) score -= 650
        return score
    }

    override fun stop() {
        for ((_, deferred) in pending) deferred.complete(Unit)
        pending.clear()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    override fun shutdown() {
        isShutdown = true
        stop()
        synchronized(initLock) {
            readyDeferred?.complete(false)
            readyDeferred = null
        }
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }

    companion object {
        private const val TAG = "DeviceTtsFallback"
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private const val INIT_TIMEOUT_MS = 2_000L
        private const val SPEAK_TIMEOUT_MS = 15_000L
        private val INDONESIAN_LOCALE = Locale.Builder().setLanguage("id").setRegion("ID").build()
        private val ENGLISH_LOCALE = Locale.US
        private val ARABIC_LOCALE = Locale.Builder().setLanguage("ar").build()
    }
}
