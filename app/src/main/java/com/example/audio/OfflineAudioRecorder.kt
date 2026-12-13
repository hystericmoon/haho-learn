package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * 100% offline, privacy-first local voice recorder for Listen & Record Yourself practice.
 * Writes only to a single temporary file in cacheDir (never uploaded) and cleans it up on release.
 */
class OfflineAudioRecorder(context: Context) {

    private val appContext = context.applicationContext
    private val tempFile: File = File(appContext.cacheDir, "haho_speaking_practice.m4a")
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    var isRecording: Boolean = false
        private set

    var hasRecording: Boolean = false
        private set

    fun startRecording(): Boolean {
        stopPlayback()
        stopRecording()
        return try {
            if (tempFile.exists()) tempFile.delete()
            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(22050)
            mr.setAudioEncodingBitRate(48000)
            mr.setOutputFile(tempFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            isRecording = true
            hasRecording = false
            true
        } catch (_: Exception) {
            releaseRecorder()
            isRecording = false
            false
        }
    }

    fun stopRecording(): Boolean {
        if (!isRecording) return hasRecording
        return try {
            recorder?.stop()
            hasRecording = tempFile.exists() && tempFile.length() > 0L
            hasRecording
        } catch (_: Exception) {
            hasRecording = false
            false
        } finally {
            releaseRecorder()
            isRecording = false
        }
    }

    fun playRecording(onCompleted: () -> Unit = {}): Boolean {
        if (isRecording || !tempFile.exists() || tempFile.length() <= 0L) return false
        stopPlayback()
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompleted()
                }
                prepare()
                start()
            }
            player = mp
            true
        } catch (_: Exception) {
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    fun clearRecording() {
        stopPlayback()
        stopRecording()
        runCatching { if (tempFile.exists()) tempFile.delete() }
        hasRecording = false
    }

    fun release() {
        clearRecording()
    }

    private fun releaseRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
