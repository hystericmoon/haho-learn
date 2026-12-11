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
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class GeminiVoiceOption(
    val id: String,
    val label: String
)

private data class CachedAudioClip(
    val bytes: ByteArray,
    val mimeType: String
)

/**
 * Low-latency Indonesian & English speech synthesis powered by Gemini 3.1 Flash TTS Preview
 * through Firebase AI Logic:
 * 1. Real-time streaming (`generateContentStream` -> `AudioTrack.MODE_STREAM`) for fast first audio
 * 2. 2-tier RAM LRU + persistent disk cache (0ms replay across sessions & offline)
 * 3. Look-ahead background prefetching with in-flight request coalescing
 * 4. Background App Check + model cold-start warm-up
 */
@OptIn(PublicPreviewAPI::class)
class GeminiTtsEngine(context: Context) {
    private val appContext = context.applicationContext
    private val modelsByVoice = ConcurrentHashMap<String, GenerativeModel>()
    private val warmedUp = AtomicBoolean(false)

    private val cacheLock = Any()
    private val audioCache = object : LinkedHashMap<String, CachedAudioClip>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedAudioClip>?): Boolean {
            return size > MAX_RAM_CACHE_ENTRIES
        }
    }

    private val diskCacheDir: File by lazy {
        File(appContext.cacheDir, DISK_CACHE_FOLDER).apply { mkdirs() }
    }

    // Coalesces background prefetches with foreground playback requests for the exact same text.
    private val inFlightPrefetches = ConcurrentHashMap<String, Deferred<CachedAudioClip?>>()

    private val playbackLock = Any()
    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    /**
     * Pre-warms the Firebase App Check token (reCAPTCHA Enterprise / Debug) and default model
     * instance in the background so the very first spoken lesson has minimal cold-start delay.
     */
    fun warmUp(voiceName: String = DEFAULT_VOICE) {
        if (!warmedUp.compareAndSet(false, true)) return
        try {
            FirebaseAppCheck.getInstance().getAppCheckToken(false)
            getModelForVoice(voiceName)
        } catch (e: Exception) {
            Log.d(TAG, "Warm-up skipped: ${e.message}")
        }
    }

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

    private fun buildCacheKey(
        safeVoice: String,
        useEnglish: Boolean,
        slowMode: Boolean,
        cleaned: String,
        useArabic: Boolean = false
    ): String = if (useArabic) {
        "$MODEL_NAME|$safeVoice|ar|$slowMode|$cleaned"
    } else {
        "$MODEL_NAME|$safeVoice|$useEnglish|$slowMode|$cleaned"
    }

    private fun getCachedClip(cacheKey: String): CachedAudioClip? {
        synchronized(cacheLock) {
            audioCache[cacheKey]?.let { return it }
        }
        val diskClip = readFromDiskCache(cacheKey) ?: return null
        synchronized(cacheLock) {
            audioCache[cacheKey] = diskClip
        }
        return diskClip
    }

    private fun putCachedClip(cacheKey: String, clip: CachedAudioClip) {
        if (clip.bytes.isEmpty()) return
        synchronized(cacheLock) {
            audioCache[cacheKey] = clip
        }
        writeToDiskCache(cacheKey, clip)
    }

    /**
     * Synthesizes a clip silently in the background into RAM + disk cache so the next question
     * or phonics card plays instantaneously when reached.
     */
    suspend fun prefetch(
        text: String,
        voiceName: String,
        useEnglish: Boolean,
        slowMode: Boolean,
        useArabic: Boolean = false
    ) {
        val cleaned = text.trim()
        if (cleaned.isBlank() || cleaned.length > MAX_PREFETCH_CHARS) return
        if (AppCheckStatus.isGeminiBlocked() || AppCheckStatus.needsRetryRefresh()) return

        val safeVoice = AVAILABLE_VOICES.firstOrNull { it.id == voiceName }?.id ?: DEFAULT_VOICE
        val cacheKey = buildCacheKey(safeVoice, useEnglish, slowMode, cleaned, useArabic)

        if (getCachedClip(cacheKey) != null) return

        val deferred = CompletableDeferred<CachedAudioClip?>()
        if (inFlightPrefetches.putIfAbsent(cacheKey, deferred) != null) {
            return
        }

        try {
            val prompt = buildTtsPrompt(cleaned, useEnglish, slowMode, useArabic)
            val clip = withTimeout(PREFETCH_TIMEOUT_MS) {
                val buffer = ByteArrayOutputStream()
                var resolvedMime = DEFAULT_PCM_MIME
                getModelForVoice(safeVoice).generateContentStream(prompt).collect { chunk ->
                    val parts = chunk.candidates
                        .firstOrNull()
                        ?.content
                        ?.parts
                        .orEmpty()
                    for (part in parts) {
                        if (part is InlineDataPart && part.inlineData.isNotEmpty()) {
                            if (buffer.size() == 0 && part.mimeType.isNotBlank()) {
                                resolvedMime = part.mimeType
                            }
                            buffer.write(part.inlineData)
                        }
                    }
                }
                val allBytes = buffer.toByteArray()
                if (allBytes.isEmpty()) null else CachedAudioClip(allBytes, resolvedMime)
            }
            if (clip != null) {
                putCachedClip(cacheKey, clip)
            }
            deferred.complete(clip)
        } catch (e: CancellationException) {
            deferred.complete(null)
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Background prefetch skipped: ${e.message}")
            AppCheckStatus.reportError(e)
            deferred.complete(null)
        } finally {
            inFlightPrefetches.remove(cacheKey, deferred)
        }
    }

    suspend fun synthesizeAndPlay(
        text: String,
        voiceName: String,
        useEnglish: Boolean,
        slowMode: Boolean,
        speechRate: Float,
        onAudioStarted: () -> Unit = {},
        useArabic: Boolean = false
    ): Result<Unit> {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return Result.success(Unit)

        val safeVoice = AVAILABLE_VOICES.firstOrNull { it.id == voiceName }?.id ?: DEFAULT_VOICE
        val cacheKey = buildCacheKey(safeVoice, useEnglish, slowMode, cleaned, useArabic)
        val effectiveSpeed = if (slowMode) {
            0.84f
        } else {
            speechRate.coerceIn(0.80f, 1.20f)
        }

        // 1. Fast path: instant RAM or persistent disk cache hit (0ms network wait).
        getCachedClip(cacheKey)?.let { cached ->
            return playCachedClipSafely(cached, effectiveSpeed, onAudioStarted)
        }

        // 2. Coalesce with an active background prefetch if one is already in flight.
        val existingPrefetch = inFlightPrefetches[cacheKey]
        if (existingPrefetch != null) {
            val prefetched = try {
                withTimeout(SYNTHESIS_TIMEOUT_MS) { existingPrefetch.await() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (prefetched != null && prefetched.bytes.isNotEmpty()) {
                return playCachedClipSafely(prefetched, effectiveSpeed, onAudioStarted)
            }
        }

        // 3. Real-time streaming path: stream PCM chunks straight to AudioTrack as they arrive.
        return streamAndPlay(
            prompt = buildTtsPrompt(cleaned, useEnglish, slowMode, useArabic),
            safeVoice = safeVoice,
            cacheKey = cacheKey,
            speed = effectiveSpeed,
            onAudioStarted = onAudioStarted
        )
    }

    private suspend fun playCachedClipSafely(
        clip: CachedAudioClip,
        speed: Float,
        onAudioStarted: () -> Unit
    ): Result<Unit> {
        return try {
            playClip(clip, speed, onAudioStarted)
            Result.success(Unit)
        } catch (e: CancellationException) {
            stopPlayback()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS cached playback failed", e)
            stopPlayback()
            Result.failure(e)
        }
    }

    private suspend fun streamAndPlay(
        prompt: String,
        safeVoice: String,
        cacheKey: String,
        speed: Float,
        onAudioStarted: () -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        stopPlayback()
        val fullBuffer = ByteArrayOutputStream(32 * 1024)
        var resolvedMime = DEFAULT_PCM_MIME
        var streamingTrack: AudioTrack? = null
        var streamingSampleRate = DEFAULT_PCM_SAMPLE_RATE
        var totalPcmBytesWritten = 0L
        var leftoverByte: Byte? = null
        var notifiedStart = false
        var isRawPcmStream = false

        try {
            withTimeout(SYNTHESIS_TIMEOUT_MS) {
                getModelForVoice(safeVoice).generateContentStream(prompt).collect { chunk ->
                    currentCoroutineContext().ensureActive()
                    val parts = chunk.candidates
                        .firstOrNull()
                        ?.content
                        ?.parts
                        .orEmpty()

                    for (part in parts) {
                        if (part !is InlineDataPart || part.inlineData.isEmpty()) continue
                        val data = part.inlineData

                        if (fullBuffer.size() == 0) {
                            resolvedMime = part.mimeType.ifBlank { DEFAULT_PCM_MIME }
                            val lowerMime = resolvedMime.lowercase()
                            isRawPcmStream = lowerMime.startsWith("audio/l16") ||
                                lowerMime.startsWith("audio/pcm") ||
                                lowerMime.contains("codec=pcm")

                            if (isRawPcmStream) {
                                streamingSampleRate = parseSampleRate(lowerMime)
                                val track = createStreamingAudioTrack(streamingSampleRate, speed)
                                synchronized(playbackLock) {
                                    activeAudioTrack = track
                                }
                                track.play()
                                streamingTrack = track
                                if (!notifiedStart) {
                                    notifiedStart = true
                                    onAudioStarted()
                                }
                            }
                        }

                        fullBuffer.write(data)

                        val track = streamingTrack
                        if (isRawPcmStream && track != null && activeAudioTrack === track) {
                            val aligned = alignPcm16Chunk(leftoverByte, data)
                            leftoverByte = aligned.second
                            val toWrite = aligned.first
                            if (toWrite.isNotEmpty()) {
                                var offset = 0
                                while (offset < toWrite.size && activeAudioTrack === track) {
                                    currentCoroutineContext().ensureActive()
                                    val written = track.write(
                                        toWrite,
                                        offset,
                                        toWrite.size - offset,
                                        AudioTrack.WRITE_BLOCKING
                                    )
                                    if (written <= 0) break
                                    offset += written
                                    totalPcmBytesWritten += written
                                }
                            }
                        }
                    }
                }
            }

            val finalBytes = fullBuffer.toByteArray()
            if (finalBytes.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Gemini tidak mengembalikan data suara.")
                )
            }

            val clip = CachedAudioClip(bytes = finalBytes, mimeType = resolvedMime)
            putCachedClip(cacheKey, clip)

            val track = streamingTrack
            if (isRawPcmStream && track != null) {
                drainStreamingAudioTrack(
                    track = track,
                    totalBytesWritten = totalPcmBytesWritten,
                    sampleRate = streamingSampleRate,
                    speed = speed
                )
            } else {
                // Non-PCM encoded response (e.g., MP3/WAV): play once accumulated.
                playClip(clip, speed, onAudioStarted)
            }

            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini TTS streaming timed out after ${SYNTHESIS_TIMEOUT_MS}ms", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS streaming failed", e)
            Result.failure(e)
        } finally {
            streamingTrack?.let { releaseTrack(it) }
        }
    }

    private fun alignPcm16Chunk(carry: Byte?, chunk: ByteArray): Pair<ByteArray, Byte?> {
        val combinedSize = chunk.size + if (carry != null) 1 else 0
        val usableSize = combinedSize and 1.inv() // even number of bytes for 16-bit PCM
        val hasNewCarry = (combinedSize and 1) == 1
        if (carry == null && !hasNewCarry) {
            return chunk to null
        }
        val out = ByteArray(usableSize)
        var dst = 0
        var src = 0
        if (carry != null && usableSize > 0) {
            out[0] = carry
            dst = 1
        }
        val copyLen = usableSize - dst
        if (copyLen > 0) {
            System.arraycopy(chunk, src, out, dst, copyLen)
            src += copyLen
        }
        val nextCarry = if (hasNewCarry) {
            if (src < chunk.size) chunk[src] else carry
        } else {
            null
        }
        return out to nextCarry
    }

    private fun createStreamingAudioTrack(sampleRate: Int, speed: Float): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val bufferSize = maxOf(minBuf * 2, 16 * 1024)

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
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(bufferSize)
            .build()

        if (kotlin.math.abs(speed - 1.0f) > 0.03f) {
            try {
                track.playbackParams = PlaybackParams().setSpeed(speed)
            } catch (_: Exception) {
            }
        }
        return track
    }

    private suspend fun drainStreamingAudioTrack(
        track: AudioTrack,
        totalBytesWritten: Long,
        sampleRate: Int,
        speed: Float
    ) {
        val totalFrames = (totalBytesWritten / 2L).coerceAtLeast(0L)
        if (totalFrames <= 0L) return
        val maxDrainMs = (((totalFrames.toDouble() / sampleRate) * 1000.0 / speed).toLong() + 400L)
            .coerceIn(250L, 12_000L)
        val deadline = System.currentTimeMillis() + maxDrainMs

        while (System.currentTimeMillis() < deadline && activeAudioTrack === track) {
            currentCoroutineContext().ensureActive()
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) break
            val playedFrames = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
            if (playedFrames >= totalFrames) break
            delay(25L)
        }
    }

    private fun releaseTrack(track: AudioTrack) {
        synchronized(playbackLock) {
            if (activeAudioTrack === track) {
                activeAudioTrack = null
            }
        }
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.flush()
                track.stop()
            }
        } catch (_: Exception) {
        }
        try {
            track.release()
        } catch (_: Exception) {
        }
    }

    private fun buildTtsPrompt(text: String, useEnglish: Boolean, slowMode: Boolean, useArabic: Boolean = false): String {
        // Concise instructions minimize input token processing time before first audio frame.
        return when {
            useArabic && slowMode -> "Read this Arabic text slowly and clearly in Modern Standard Arabic, following every vowel mark (harakat), for children:\n$text"
            useArabic -> "Read this Arabic text clearly in Modern Standard Arabic, following every vowel mark (harakat), for children:\n$text"
            useEnglish && slowMode -> "Read slowly and clearly for kids:\n$text"
            useEnglish -> "Read warmly and clearly for kids:\n$text"
            slowMode -> "Bacakan perlahan dan jelas per suku kata:\n$text"
            else -> "Bacakan dengan ceria dan jelas untuk anak SD:\n$text"
        }
    }

    private suspend fun playClip(
        clip: CachedAudioClip,
        speed: Float,
        onAudioStarted: () -> Unit
    ) = withContext(Dispatchers.IO) {
        stopPlayback()
        val lowerMime = clip.mimeType.lowercase()
        val isRawPcm = lowerMime.startsWith("audio/l16") ||
            lowerMime.startsWith("audio/pcm") ||
            lowerMime.contains("codec=pcm")

        if (isRawPcm) {
            val sampleRate = parseSampleRate(lowerMime)
            playPcmBytes(clip.bytes, sampleRate, speed, onAudioStarted)
        } else {
            playEncodedAudio(clip.bytes, lowerMime, speed, onAudioStarted)
        }
    }

    private fun parseSampleRate(mimeType: String): Int {
        val match = RATE_REGEX.find(mimeType)
        val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return parsed?.coerceIn(8000, 48000) ?: DEFAULT_PCM_SAMPLE_RATE
    }

    private suspend fun playPcmBytes(
        pcmBytes: ByteArray,
        sampleRate: Int,
        speed: Float,
        onAudioStarted: () -> Unit
    ) {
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
                }
            }
            track.play()
            onAudioStarted()

            val bytesPerSecond = sampleRate * 2.0
            val durationMs = ((pcmBytes.size / bytesPerSecond) * 1000.0 / speed).toLong().coerceAtLeast(150L)
            val deadline = System.currentTimeMillis() + durationMs + 160L
            while (System.currentTimeMillis() < deadline && activeAudioTrack === track) {
                currentCoroutineContext().ensureActive()
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) break
                delay(25L)
            }
        } finally {
            releaseTrack(track)
        }
    }

    private suspend fun playEncodedAudio(
        bytes: ByteArray,
        mimeType: String,
        speed: Float,
        onAudioStarted: () -> Unit
    ) {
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
            onAudioStarted()
            while (activeMediaPlayer === player && player.isPlaying) {
                currentCoroutineContext().ensureActive()
                delay(25L)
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

    private fun cacheFileFor(cacheKey: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(cacheKey.toByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }
        return File(diskCacheDir, "$hex.tts")
    }

    private fun readFromDiskCache(cacheKey: String): CachedAudioClip? {
        return try {
            val file = cacheFileFor(cacheKey)
            if (!file.exists() || file.length() < 16L) return null
            DataInputStream(file.inputStream().buffered()).use { input ->
                val mime = input.readUTF()
                val length = input.readInt()
                if (length <= 0 || length > MAX_SINGLE_CLIP_BYTES) return null
                val bytes = ByteArray(length)
                input.readFully(bytes)
                file.setLastModified(System.currentTimeMillis())
                CachedAudioClip(bytes = bytes, mimeType = mime)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun writeToDiskCache(cacheKey: String, clip: CachedAudioClip) {
        if (clip.bytes.size > MAX_SINGLE_CLIP_BYTES) return
        try {
            val file = cacheFileFor(cacheKey)
            val tmp = File(diskCacheDir, "${file.name}.tmp")
            DataOutputStream(tmp.outputStream().buffered()).use { output ->
                output.writeUTF(clip.mimeType)
                output.writeInt(clip.bytes.size)
                output.write(clip.bytes)
                output.flush()
            }
            if (file.exists()) file.delete()
            tmp.renameTo(file)
            trimDiskCacheIfNeeded()
        } catch (_: Exception) {
        }
    }

    private fun trimDiskCacheIfNeeded() {
        try {
            val files = diskCacheDir.listFiles { f -> f.isFile && f.name.endsWith(".tts") } ?: return
            var totalBytes = files.sumOf { it.length() }
            if (totalBytes <= MAX_DISK_CACHE_BYTES && files.size <= MAX_DISK_CACHE_FILES) return
            val oldestFirst = files.sortedBy { it.lastModified() }
            var remaining = files.size
            for (file in oldestFirst) {
                if (totalBytes <= MAX_DISK_CACHE_BYTES && remaining <= MAX_DISK_CACHE_FILES) break
                val len = file.length()
                if (file.delete()) {
                    totalBytes -= len
                    remaining--
                }
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "GeminiTts"
        const val MODEL_NAME = "gemini-3.1-flash-tts-preview"
        const val DEFAULT_VOICE = "Kore"
        private const val DEFAULT_PCM_MIME = "audio/L16;codec=pcm;rate=24000"
        private const val DEFAULT_PCM_SAMPLE_RATE = 24000
        private const val SYNTHESIS_TIMEOUT_MS = 25_000L
        private const val PREFETCH_TIMEOUT_MS = 20_000L
        private const val MAX_PREFETCH_CHARS = 650
        private const val MAX_RAM_CACHE_ENTRIES = 64
        private const val MAX_DISK_CACHE_FILES = 200
        private const val MAX_DISK_CACHE_BYTES = 28L * 1024L * 1024L
        private const val MAX_SINGLE_CLIP_BYTES = 4 * 1024 * 1024
        private const val DISK_CACHE_FOLDER = "gemini_tts_cache"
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
