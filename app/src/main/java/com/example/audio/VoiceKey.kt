package com.example.audio

import java.security.MessageDigest

/**
 * One spoken unit: a language ("id", "en" or "ar"), the slow flag (phonics syllables and slow
 * words only) and the exact text. See docs/voice-clips.md.
 */
data class VoiceUnit(val lang: String, val slow: Boolean, val text: String) {
    val key: String get() = VoiceKey.of(this)
}

object VoiceKey {
    private val spaces = Regex("\\s+")

    /** Trim and collapse runs of whitespace to one space. Nothing else. */
    fun normalize(text: String): String = text.trim().replace(spaces, " ")

    /** First 16 hex chars of SHA-1 over "$lang|n-or-s|$normText" (UTF-8). */
    fun of(lang: String, slow: Boolean, text: String): String {
        val raw = "$lang|${if (slow) "s" else "n"}|${normalize(text)}"
        val digest = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(40)
        for (b in digest) sb.append(String.format("%02x", b.toInt() and 0xff))
        return sb.substring(0, 16)
    }

    fun of(unit: VoiceUnit): String = of(unit.lang, unit.slow, unit.text)
}
