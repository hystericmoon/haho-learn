package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class Juz30Reciter(val folder: String, val displayName: String) {
    HUSARY_MUALLIM("Husary_Muallim_128kbps", "Syaikh Al-Husary (Muallim)"),
    ALAFASY("Alafasy_128kbps", "Syaikh Mishary Al-Afasy")
}

sealed interface Juz30AudioState {
    data object Idle : Juz30AudioState
    data class Loading(val surah: Int, val ayah: Int) : Juz30AudioState
    data class Playing(val surah: Int, val ayah: Int, val reciterName: String) : Juz30AudioState
    data class OfflineHint(val message: String) : Juz30AudioState
}

/**
 * Real human Qari ayah recitation player backed by EveryAyah HTTPS MP3s + local persistent cache
 * (`filesDir/juz30_audio/<reciter>/<SSSAAA>.mp3`). Never uses AI TTS for Quran verses.
 *
 * Security & resilience:
 * - Strictly enforces HTTPS on `everyayah.com` with bounded per-file size (`MAX_AUDIO_BYTES`).
 * - Reuses locally cached MP3 files seamlessly with zero network access.
 * - On network absence for uncached ayahs, emits a gentle Bahasa Indonesia hint without blocking gameplay.
 */
class Juz30RecitationPlayer(
    context: Context,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    private val appContext = context.applicationContext
    private val cacheRoot = File(appContext.filesDir, "juz30_audio")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<Juz30AudioState>(Juz30AudioState.Idle)
    val state: StateFlow<Juz30AudioState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    fun playAyah(
        surah: Int,
        ayah: Int,
        primaryReciter: Juz30Reciter = Juz30Reciter.HUSARY_MUALLIM
    ) {
        if (surah !in 78..114 || ayah !in 1..60) return
        val current = _state.value
        if (current is Juz30AudioState.Playing && current.surah == surah && current.ayah == ayah) {
            stop()
            return
        }
        stop()

        val reciters = listOf(primaryReciter) +
            Juz30Reciter.entries.filter { it != primaryReciter }

        _state.value = Juz30AudioState.Loading(surah, ayah)
        activeJob = scope.launch {
            val resolved = withContext(Dispatchers.IO) {
                resolveCachedOrDownload(surah, ayah, reciters)
            }
            if (resolved == null) {
                _state.value = Juz30AudioState.OfflineHint(OFFLINE_HINT_MESSAGE)
                return@launch
            }
            startPlayback(surah, ayah, resolved.first, resolved.second)
        }
    }

    fun clearHint() {
        if (_state.value is Juz30AudioState.OfflineHint) {
            _state.value = Juz30AudioState.Idle
        }
    }

    fun isCached(
        surah: Int,
        ayah: Int,
        reciter: Juz30Reciter = Juz30Reciter.HUSARY_MUALLIM
    ): Boolean {
        val file = cacheFileFor(surah, ayah, reciter)
        return file.isFile && file.length() in MIN_AUDIO_BYTES..MAX_AUDIO_BYTES
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        releaseMediaPlayer()
        isCurrentlyPlaying = false
        _state.value = Juz30AudioState.Idle
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun resolveCachedOrDownload(
        surah: Int,
        ayah: Int,
        reciters: List<Juz30Reciter>
    ): Pair<Juz30Reciter, File>? {
        // 1. Prefer any already-cached reciter first so playback works 100% without internet.
        for (reciter in reciters) {
            val file = cacheFileFor(surah, ayah, reciter)
            if (file.isFile && file.length() in MIN_AUDIO_BYTES..MAX_AUDIO_BYTES) {
                return reciter to file
            }
        }
        // 2. Otherwise download primary reciter, falling back to secondary if needed.
        for (reciter in reciters) {
            val downloaded = downloadToCache(surah, ayah, reciter)
            if (downloaded != null) {
                return reciter to downloaded
            }
        }
        return null
    }

    private fun downloadToCache(surah: Int, ayah: Int, reciter: Juz30Reciter): File? {
        val url = buildEveryAyahUrl(surah, ayah, reciter)
        val parsed = url.toHttpUrlOrNull() ?: return null
        if (!parsed.isHttps || parsed.host != ALLOWED_HOST) return null

        val target = cacheFileFor(surah, ayah, reciter)
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")

        return try {
            val request = Request.Builder()
                .url(parsed)
                .header("Accept", "audio/mpeg, audio/*;q=0.8")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                // Confirm final redirected URL stayed HTTPS on allowed host.
                val finalUrl = response.request.url
                if (!finalUrl.isHttps || finalUrl.host != ALLOWED_HOST) return null

                val body = response.body ?: return null
                val declaredLen = body.contentLength()
                if (declaredLen > MAX_AUDIO_BYTES) return null

                var written = 0L
                val buf = ByteArray(8192)
                tmp.outputStream().use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            written += read
                            if (written > MAX_AUDIO_BYTES) {
                                tmp.delete()
                                return null
                            }
                            out.write(buf, 0, read)
                        }
                    }
                }
                if (written < MIN_AUDIO_BYTES) {
                    tmp.delete()
                    return null
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                target
            }
        } catch (ce: CancellationException) {
            tmp.delete()
            throw ce
        } catch (_: IOException) {
            tmp.delete()
            null
        } catch (_: Throwable) {
            tmp.delete()
            null
        }
    }

    private fun startPlayback(surah: Int, ayah: Int, reciter: Juz30Reciter, file: File) {
        releaseMediaPlayer()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    releaseMediaPlayer()
                    isCurrentlyPlaying = false
                    _state.value = Juz30AudioState.Idle
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    isCurrentlyPlaying = false
                    _state.value = Juz30AudioState.OfflineHint(OFFLINE_HINT_MESSAGE)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            isCurrentlyPlaying = true
            _state.value = Juz30AudioState.Playing(surah, ayah, reciter.displayName)
        } catch (_: Throwable) {
            releaseMediaPlayer()
            isCurrentlyPlaying = false
            _state.value = Juz30AudioState.OfflineHint(OFFLINE_HINT_MESSAGE)
        }
    }

    private fun releaseMediaPlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Throwable) {
            }
            try {
                mp.release()
            } catch (_: Throwable) {
            }
        }
    }

    internal fun cacheFileFor(surah: Int, ayah: Int, reciter: Juz30Reciter): File {
        val name = formatAyahFileName(surah, ayah)
        return File(File(cacheRoot, reciter.folder), name)
    }

    companion object {
        private const val ALLOWED_HOST = "everyayah.com"
        private const val MIN_AUDIO_BYTES = 1024L
        private const val MAX_AUDIO_BYTES = 5L * 1024L * 1024L

        const val OFFLINE_HINT_MESSAGE =
            "Hubungkan internet sekali untuk mendengar bacaan qari."

        @Volatile
        var isCurrentlyPlaying: Boolean = false
            internal set

        fun formatAyahFileName(surah: Int, ayah: Int): String =
            String.format(Locale.US, "%03d%03d.mp3", surah, ayah)

        fun buildEveryAyahUrl(surah: Int, ayah: Int, reciter: Juz30Reciter): String =
            "https://$ALLOWED_HOST/data/${reciter.folder}/${formatAyahFileName(surah, ayah)}"

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followSslRedirects(true)
            .followRedirects(false)
            .build()
    }
}
