package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class GeminiVoiceOption(
    val id: String,
    val label: String
)

private data class CachedAudioClip(
    val bytes: ByteArray,
    val mimeType: String
)

/**
 * Natural Indonesian & English speech synthesis powered by Gemini 3.1 Flash TTS Preview
 * through Firebase AI Logic (no API key or billing required).
 */
@OptIn(PublicPreviewAPI::class)
class GeminiTtsEngine(context: Context) {
    private val appContext = context.applicationContext
    private val modelsByVoice = ConcurrentHashMap<String, GenerativeModel>()

    private val cacheLock = Any()
    private val audioCache = object : LinkedHashMap<String, CachedAudioClip>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedAudioClip>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private val playbackLock = Any()
    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    private fun getModelForVoice(voiceName: String): GenerativeModel {
        val safeVoice = AVAILABLE_VOICES.firstOrNull { it.id == voiceName }?.id ?: DEFAULT_VOICE
        return modelsByVoice.getOrPut(safeVoice) {
            Firebase.ai.generativeModel(
                modelName = MODEL_NAME,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(safeVoice))
                }
            )
        }
    }

    suspend fun synthesizeAndPlay(
        text: String,
        voiceName: String,
        useEnglish: Boolean,
        slowMode: Boolean,
        speechRate: Float
    ): Result<Unit> {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return Result.success(Unit)

        val safeVoice = AVAILABLE_VOICES.firstOrNull { it.id == voiceName }?.id ?: DEFAULT_VOICE
        val cacheKey = "$safeVoice|$useEnglish|$slowMode|$cleaned"

        val clip = synchronized(cacheLock) { audioCache[cacheKey] } ?: run {
            val prompt = buildTtsPrompt(cleaned, useEnglish, slowMode)
            val generated = try {
                withTimeout(SYNTHESIS_TIMEOUT_MS) {
                    val response = getModelForVoice(safeVoice).generateContent(prompt)
                    extractAudioClip(response)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini TTS synthesis timed out after ${SYNTHESIS_TIMEOUT_MS}ms", e)
                return Result.failure(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini TTS synthesis failed", e)
                return Result.failure(e)
            }

            if (generated == null || generated.bytes.isEmpty()) {
                val emptyError = IllegalStateException("Gemini tidak mengembalikan data suara.")
                Log.e(TAG, emptyError.message.orEmpty())
                return Result.failure(emptyError)
            }

            synchronized(cacheLock) {
                audioCache[cacheKey] = generated
            }
            generated
        }

        val effectiveSpeed = if (slowMode) {
            0.84f
        } else {
            speechRate.coerceIn(0.80f, 1.20f)
        }

        return try {
            playClip(clip, effectiveSpeed)
            Result.success(Unit)
        } catch (e: CancellationException) {
            stopPlayback()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS playback failed", e)
            stopPlayback()
            Result.failure(e)
        }
    }

    private fun buildTtsPrompt(text: String, useEnglish: Boolean, slowMode: Boolean): String {
        return when {
            useEnglish && slowMode ->
                "Read the following English text slowly, clearly, and warmly for an elementary school student. Speak only the text itself:\n$text"
            useEnglish ->
                "Read the following English text clearly and warmly for an elementary school student. Speak only the text itself:\n$text"
            slowMode ->
                "Bacakan teks bahasa Indonesia berikut secara perlahan, jelas per suku kata, dan ramah untuk anak SD. Ucapkan hanya isi teksnya tanpa tambahan kata lain:\n$text"
            else ->
                "Bacakan teks bahasa Indonesia berikut secara alami, jelas, ceria, dan ramah untuk anak SD. Ucapkan hanya isi teksnya tanpa tambahan kata lain:\n$text"
        }
    }

    private fun extractAudioClip(
        response: com.google.firebase.ai.type.GenerateContentResponse
    ): CachedAudioClip? {
        val parts = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            .orEmpty()
        for (part in parts) {
            if (part is InlineDataPart && part.inlineData.isNotEmpty()) {
                return CachedAudioClip(
                    bytes = part.inlineData,
                    mimeType = part.mimeType
                )
            }
        }
        return null
    }

    private suspend fun playClip(clip: CachedAudioClip, speed: Float) = withContext(Dispatchers.IO) {
        stopPlayback()
        val lowerMime = clip.mimeType.lowercase()
        val isRawPcm = lowerMime.startsWith("audio/l16") ||
            lowerMime.startsWith("audio/pcm") ||
            lowerMime.contains("codec=pcm")

        if (isRawPcm) {
            val sampleRate = parseSampleRate(lowerMime)
            playPcmBytes(clip.bytes, sampleRate, speed)
        } else {
            playEncodedAudio(clip.bytes, lowerMime, speed)
        }
    }

    private fun parseSampleRate(mimeType: String): Int {
        val match = RATE_REGEX.find(mimeType)
        val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return parsed?.coerceIn(8000, 48000) ?: DEFAULT_PCM_SAMPLE_RATE
    }

    private fun playPcmBytes(pcmBytes: ByteArray, sampleRate: Int, speed: Float) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val bufferSize = maxOf(minBuf, pcmBytes.size)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bufferSize)
            .build()

        synchronized(playbackLock) {
            activeAudioTrack = track
        }

        try {
            val written = track.write(pcmBytes, 0, pcmBytes.size)
            if (written <= 0) {
                throw IllegalStateException("Gagal menulis data audio ke AudioTrack ($written).")
            }
            if (kotlin.math.abs(speed - 1.0f) > 0.03f) {
                try {
                    track.playbackParams = PlaybackParams().setSpeed(speed)
                } catch (_: Exception) {
                    // Some emulators ignore custom playback speed; keep default speed gracefully.
                }
            }
            track.play()

            val bytesPerSecond = sampleRate * 2.0 // 16-bit mono = 2 bytes/sample
            val durationMs = ((pcmBytes.size / bytesPerSecond) * 1000.0 / speed).toLong().coerceAtLeast(150L)
            val deadline = System.currentTimeMillis() + durationMs + 180L
            while (System.currentTimeMillis() < deadline && activeAudioTrack === track) {
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) break
                Thread.sleep(40L)
            }
        } finally {
            synchronized(playbackLock) {
                if (activeAudioTrack === track) {
                    activeAudioTrack = null
                }
            }
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun playEncodedAudio(bytes: ByteArray, mimeType: String, speed: Float) {
        val ext = when {
            mimeType.contains("wav") -> "wav"
            mimeType.contains("ogg") -> "ogg"
            mimeType.contains("mp4") || mimeType.contains("m4a") -> "m4a"
            else -> "mp3"
        }
        val tempFile = File.createTempFile("gemini_tts_", ".$ext", appContext.cacheDir)
        tempFile.writeBytes(bytes)

        val player = MediaPlayer()
        synchronized(playbackLock) {
            activeMediaPlayer = player
        }
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(tempFile.absolutePath)
            player.prepare()
            if (kotlin.math.abs(speed - 1.0f) > 0.03f) {
                try {
                    player.playbackParams = PlaybackParams().setSpeed(speed)
                } catch (_: Exception) {
                }
            }
            player.start()
            while (activeMediaPlayer === player && player.isPlaying) {
                Thread.sleep(40L)
            }
        } finally {
            synchronized(playbackLock) {
                if (activeMediaPlayer === player) {
                    activeMediaPlayer = null
                }
            }
            try {
                if (player.isPlaying) player.stop()
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
            tempFile.delete()
        }
    }

    fun stopPlayback() {
        val trackToStop: AudioTrack?
        val playerToStop: MediaPlayer?
        synchronized(playbackLock) {
            trackToStop = activeAudioTrack
            activeAudioTrack = null
            playerToStop = activeMediaPlayer
            activeMediaPlayer = null
        }
        try {
            if (trackToStop?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                trackToStop.pause()
                trackToStop.flush()
                trackToStop.stop()
            }
        } catch (_: Exception) {
        }
        try {
            if (playerToStop?.isPlaying == true) {
                playerToStop.stop()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "GeminiTts"
        const val MODEL_NAME = "gemini-3.1-flash-tts-preview"
        const val DEFAULT_VOICE = "Kore"
        private const val DEFAULT_PCM_SAMPLE_RATE = 24000
        private const val SYNTHESIS_TIMEOUT_MS = 25_000L
        private const val MAX_CACHE_ENTRIES = 40
        private val RATE_REGEX = Regex("rate=(\\d+)")

        val AVAILABLE_VOICES: List<GeminiVoiceOption> = listOf(
            GeminiVoiceOption("Kore", "Kore (Ramah & Jelas)"),
            GeminiVoiceOption("Aoede", "Aoede (Hangat & Lembut)"),
            GeminiVoiceOption("Puck", "Puck (Ceria & Lincah)"),
            GeminiVoiceOption("Zephyr", "Zephyr (Tenang & Santai)"),
            GeminiVoiceOption("Charon", "Charon (Tegas & Berwibawa)")
        )

        fun labelFor(voiceId: String): String =
            AVAILABLE_VOICES.firstOrNull { it.id == voiceId }?.label ?: "Kore (Ramah & Jelas)"
    }
}
