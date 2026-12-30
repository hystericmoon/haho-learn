package com.example.audio

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndonesianTtsSpeakerTest {

    private class FakeClips(private val available: Set<String>) : ClipSink {
        val played = mutableListOf<List<String>>()

        override fun hasClip(key: String): Boolean = key in available
        override suspend fun play(keys: List<String>) {
            played.add(keys)
        }
        override fun stop() = Unit
        override fun logMissing(unit: VoiceUnit) = Unit
    }

    @Test
    fun `plays all clips when every part of the sentence is ready`() = runBlocking {
        val u1 = VoiceUnit("id", false, "Berapa")
        val u2 = VoiceUnit("id", false, "tiga")
        val u3 = VoiceUnit("id", false, "ditambah dua?")
        val clips = FakeClips(setOf(u1.key, u2.key, u3.key))
        val speaker = IndonesianTtsSpeaker(clips)

        speaker.speakUnits(listOf(u1, u2, u3))

        assertEquals(listOf(listOf(u1.key, u2.key, u3.key)), clips.played)
    }

    @Test
    fun `skips whole sentence when any middle word clip is missing`() = runBlocking {
        val u1 = VoiceUnit("id", false, "Berapa")
        val u2 = VoiceUnit("id", false, "tiga")
        val u3 = VoiceUnit("id", false, "ditambah dua?")
        val clips = FakeClips(setOf(u1.key, u3.key))
        val speaker = IndonesianTtsSpeaker(clips)

        speaker.speakUnits(listOf(u1, u2, u3))

        assertTrue(clips.played.isEmpty())
    }

    @Test
    fun `keeps praise or main prompt when only explanation or arabic clip is missing`() = runBlocking {
        val praise = VoiceUnit("id", false, SpeechUnits.PRAISE)
        val expl1 = VoiceUnit("id", false, "Karena dua ditambah dua")
        val expl2 = VoiceUnit("id", false, "sama dengan empat.")
        val clips = FakeClips(setOf(praise.key, expl1.key))
        val speaker = IndonesianTtsSpeaker(clips)

        speaker.speakUnits(listOf(praise, expl1, expl2))

        assertEquals(listOf(listOf(praise.key)), clips.played)

        val clips2 = FakeClips(setOf(expl1.key))
        val ar = VoiceUnit("ar", true, "بِسْمِ اللَّهِ")
        val speaker2 = IndonesianTtsSpeaker(clips2)
        speaker2.speakUnits(listOf(expl1, ar))
        assertEquals(listOf(listOf(expl1.key)), clips2.played)
    }

    @Test
    fun `preview says the praise while the voice pack lacks the new preview sentence`() = runBlocking {
        val praise = SpeechUnits.single(SpeechUnits.PRAISE, SpeechUnits.ID).single()
        assertEquals(listOf(listOf(praise.key)), previewWith(setOf(praise.key)))

        val preview = SpeechUnits.preview().single()
        assertEquals(listOf(listOf(preview.key)), previewWith(setOf(praise.key, preview.key)))
    }

    /** previewVoice() speaks in the background, so wait for the clips to be asked for. */
    private fun previewWith(available: Set<String>): List<List<String>> {
        val clips = FakeClips(available)
        val speaker = IndonesianTtsSpeaker(clips)
        speaker.previewVoice()
        val end = System.currentTimeMillis() + 5_000
        while (clips.played.isEmpty() && System.currentTimeMillis() < end) Thread.sleep(10)
        speaker.shutdown()
        return clips.played.toList()
    }
}
