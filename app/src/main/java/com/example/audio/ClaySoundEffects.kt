package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import kotlin.random.Random

/**
 * Lightweight tactile clay/squish SFX player backed by Android [SoundPool].
 * Safe on Android 7.0+ tablets and no-ops cleanly in Robolectric/headless unit tests.
 */
object ClaySoundEffects {
    private const val MAX_STREAMS = 4

    @Volatile
    private var pool: SoundPool? = null

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var loaded: Boolean = false

    private var idTap = 0
    private var idTab = 0
    private var idCardFlip = 0
    private var idSticker = 0
    private var idCorrect = 0
    private var idRetry = 0
    private var idStar = 0

    fun init(context: Context) {
        if (pool != null) return
        val appCtx = context.applicationContext
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val sp = SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(attrs)
                .build()
            idTap = sp.load(appCtx, R.raw.sfx_tap, 1)
            idTab = sp.load(appCtx, R.raw.sfx_tab, 1)
            idCardFlip = sp.load(appCtx, R.raw.sfx_card_flip, 1)
            idSticker = sp.load(appCtx, R.raw.sfx_sticker, 1)
            idCorrect = sp.load(appCtx, R.raw.sfx_correct, 1)
            idRetry = sp.load(appCtx, R.raw.sfx_retry, 1)
            idStar = sp.load(appCtx, R.raw.sfx_star, 1)
            pool = sp
            loaded = true
        } catch (_: Throwable) {
            pool = null
            loaded = false
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
    }

    fun isEnabled(): Boolean = enabled

    fun tap() = play(idTap, baseVol = 0.65f, jitterPitch = true)
    fun tab() = play(idTab, baseVol = 0.58f, jitterPitch = true)
    fun cardFlip() = play(idCardFlip, baseVol = 0.68f, jitterPitch = false)
    fun sticker() = play(idSticker, baseVol = 0.80f, jitterPitch = true)
    fun correct() = play(idCorrect, baseVol = 0.85f, jitterPitch = false)
    fun retry() = play(idRetry, baseVol = 0.65f, jitterPitch = false)
    fun star() = play(idStar, baseVol = 0.88f, jitterPitch = false)

    private fun play(soundId: Int, baseVol: Float, jitterPitch: Boolean) {
        if (!enabled || !loaded || soundId == 0) return
        val sp = pool ?: return
        val isAudioActive = IndonesianTtsSpeaker.isCurrentlySpeaking ||
            Juz30RecitationPlayer.isCurrentlyPlaying
        val duck = if (isAudioActive) 0.25f else 1.0f
        val vol = (baseVol * duck).coerceIn(0f, 1f)
        val rate = if (jitterPitch) 0.975f + Random.nextFloat() * 0.05f else 1.0f
        try {
            sp.play(soundId, vol, vol, 1, 0, rate)
        } catch (_: Throwable) {
            // Never crash UI on audio errors (old OEM decoders or tests).
        }
    }

    fun release() {
        try {
            pool?.release()
        } catch (_: Throwable) {
        } finally {
            pool = null
            loaded = false
            idTap = 0; idTab = 0; idCardFlip = 0; idSticker = 0
            idCorrect = 0; idRetry = 0; idStar = 0
        }
    }
}
