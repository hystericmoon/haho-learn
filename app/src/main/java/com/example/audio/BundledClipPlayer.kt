package com.example.audio

import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.data.voice.VoicePackManager
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume

/**
 * Plays voice clips (filesDir/voice/<key>.ogg, else assets/voice/<key>.ogg) one after another, gapless where the device allows:
 * the next clip is prepared while the current one plays and chained with setNextMediaPlayer.
 * All player work runs on the main thread. A missing clip is skipped (logged in debug builds).
 */
internal interface ClipSink {
    fun hasClip(key: String): Boolean
    suspend fun play(keys: List<String>)
    fun stop()
    fun logMissing(unit: VoiceUnit)
}

internal class BundledClipPlayer(context: Context) : ClipSink {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val isDebug = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /** Downloaded voice: filesDir/voice/<key>.ogg (see VoicePackManager). */
    private val voiceDir = File(appContext.filesDir, DIR)

    private fun downloaded(key: String): File? {
        if (!VoicePackManager.isCompatibleInstalled(appContext)) return null
        return File(voiceDir, "$key$EXT").takeIf { it.isFile && it.length() > 0 }
    }

    /** Old fallback: clips inside the app (assets/voice), if any. */
    private val available: Set<String> by lazy {
        try {
            appContext.assets.list(DIR).orEmpty()
                .filter { it.endsWith(EXT) }
                .mapTo(HashSet()) { it.removeSuffix(EXT) }
        } catch (_: Exception) {
            emptySet()
        }
    }

    override fun hasClip(key: String): Boolean = downloaded(key) != null || key in available

    override fun logMissing(unit: VoiceUnit) {
        if (isDebug) Log.w(TAG, "No clip ${unit.key} for ${unit.lang}/${if (unit.slow) "slow" else "normal"}: ${unit.text}")
    }

    private class Clip(val key: String) {
        var player: MediaPlayer? = null
        var ready = false
        var attached = false
    }

    // Main-thread state.
    private var generation = 0
    private var queue = ArrayDeque<String>()
    private var current: Clip? = null
    private var next: Clip? = null
    private var onFinished: (() -> Unit)? = null

    /** Plays the clips in order and returns when the last one ends or [stop] is called. */
    override suspend fun play(keys: List<String>) {
        if (keys.isEmpty()) return
        suspendCancellableCoroutine { cont ->
            var myGen = -1
            main.post {
                stopOnMain()
                val gen = generation
                myGen = gen
                queue = ArrayDeque(keys)
                onFinished = { if (cont.isActive) cont.resume(Unit) }
                startFirst(gen)
            }
            cont.invokeOnCancellation {
                main.post {
                    if (myGen != -1 && generation == myGen) stopOnMain()
                }
            }
        }
    }

    override fun stop() {
        main.post { stopOnMain() }
    }

    private fun stopOnMain() {
        generation++
        queue.clear()
        val cb = onFinished
        onFinished = null
        release(current)
        release(next)
        current = null
        next = null
        cb?.invoke()
    }

    private fun release(clip: Clip?) {
        val p = clip?.player ?: return
        clip.player = null
        try { p.setOnCompletionListener(null); p.setOnPreparedListener(null); p.setOnErrorListener(null) } catch (_: Exception) {}
        try { if (p.isPlaying) p.stop() } catch (_: Exception) {}
        try { p.release() } catch (_: Exception) {}
    }

    private fun finishIfDone(gen: Int) {
        if (gen != generation) return
        if (current == null && next == null && queue.isEmpty()) {
            val cb = onFinished
            onFinished = null
            cb?.invoke()
        }
    }

    private fun open(key: String, gen: Int): Clip? {
        val clip = Clip(key)
        try {
            val mp = MediaPlayer()
            clip.player = mp
            val file = downloaded(key)
            if (file != null) {
                FileInputStream(file).use { mp.setDataSource(it.fd) }
            } else {
                val afd = appContext.assets.openFd("$DIR/$key$EXT")
                try {
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } finally {
                    afd.close()
                }
            }
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setOnPreparedListener {
                if (gen != generation) return@setOnPreparedListener
                clip.ready = true
                if (current === clip) {
                    startCurrent(clip, gen)
                } else if (current != null && next === clip) {
                    attach(clip)
                }
            }
            mp.setOnCompletionListener { onClipDone(clip, gen) }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "Clip $key failed ($what/$extra)")
                if (gen == generation) {
                    if (current === clip) {
                        onClipDone(clip, gen)
                    } else if (next === clip) {
                        release(clip)
                        next = null
                        prepareNext(gen)
                    }
                }
                true
            }
            mp.prepareAsync()
            return clip
        } catch (e: Exception) {
            Log.w(TAG, "Cannot open clip $key", e)
            release(clip)
            return null
        }
    }

    private fun startFirst(gen: Int) {
        while (queue.isNotEmpty()) {
            val clip = open(queue.removeFirst(), gen)
            if (clip != null) {
                current = clip
                return
            }
        }
        finishIfDone(gen)
    }

    private fun startCurrent(clip: Clip, gen: Int) {
        try {
            clip.player?.start()
        } catch (e: Exception) {
            Log.w(TAG, "Cannot start clip ${clip.key}", e)
            onClipDone(clip, gen)
            return
        }
        prepareNext(gen)
    }

    private fun prepareNext(gen: Int) {
        if (next != null) return
        while (queue.isNotEmpty()) {
            val clip = open(queue.removeFirst(), gen)
            if (clip != null) {
                next = clip
                return
            }
        }
    }

    private fun attach(nextClip: Clip) {
        val cur = current ?: return
        if (cur.player == null || nextClip.player == null || nextClip.attached) return
        try {
            cur.player?.setNextMediaPlayer(nextClip.player)
            nextClip.attached = true
        } catch (_: Exception) {
            // Falls back to starting it on completion.
        }
    }

    private fun onClipDone(clip: Clip, gen: Int) {
        if (gen != generation || current !== clip) return
        val promoted = next
        release(clip)
        current = promoted
        next = null
        if (promoted == null) {
            if (queue.isEmpty()) {
                finishIfDone(gen)
            } else {
                startFirst(gen)
                current?.let { c -> if (c.ready) startCurrent(c, gen) }
            }
            return
        }
        if (promoted.attached) {
            // The framework already started it.
            prepareNext(gen)
        } else if (promoted.ready) {
            startCurrent(promoted, gen)
        } // else: onPrepared starts it because it is now current.
    }

    companion object {
        private const val TAG = "BundledClipPlayer"
        const val DIR = "voice"
        const val EXT = ".ogg"
    }
}
