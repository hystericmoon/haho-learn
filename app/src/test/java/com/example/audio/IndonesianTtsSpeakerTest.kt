package com.example.audio

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndonesianTtsSpeakerTest {

    private class FakeClips(private val available: Set<String>) : ClipSink {
        val events = mutableListOf<String>()

        override fun hasClip(key: String): Boolean = key in available
        override suspend fun play(keys: List<String>) {
            events.add("clips:${keys.joinToString(",")}")
        }
        override fun stop() {
            events.add("clips:stop")
        }
        override fun logMissing(unit: VoiceUnit) = Unit
    }

    private class FakeFallback : FallbackSink {
        val events = mutableListOf<String>()

        override suspend fun speak(text: String, lang: String, slow: Boolean) {
            events.add("fb:$lang:${if (slow) "s" else "n"}:$text")
        }
        override fun stop() {
            events.add("fb:stop")
        }
        override fun shutdown() {
            events.add("fb:shutdown")
        }
    }

    @Test
    fun `plays clips only and never invokes fallback when all clips exist`() = runBlocking {
        val u1 = VoiceUnit("id", false, "Hebat sekali!")
        val u2 = VoiceUnit("id", false, "Dua ditambah tiga.")
        val clips = FakeClips(setOf(u1.key, u2.key))
        val fb = FakeFallback()
        val speaker = IndonesianTtsSpeaker(clips, fb)

        speaker.speakUnits(listOf(u1, u2))

        assertEquals(listOf("clips:${u1.key},${u2.key}"), clips.events)
        assertTrue(fb.events.isEmpty())
    }

    @Test
    fun `groups consecutive missing units with same language and speed into one fallback utterance`() = runBlocking {
        val praise = VoiceUnit("id", false, "Hebat sekali!")
        val part1 = VoiceUnit("id", false, "Dua puluh")
        val part2 = VoiceUnit("id", false, "ditambah lima.")
        val clips = FakeClips(setOf(praise.key))
        val fb = FakeFallback()
        val speaker = IndonesianTtsSpeaker(clips, fb)

        speaker.speakUnits(listOf(praise, part1, part2))

        assertEquals(listOf("clips:${praise.key}"), clips.events)
        assertEquals(listOf("fb:id:n:Dua puluh ditambah lima."), fb.events)
    }

    @Test
    fun `splits missing fallback calls when language or speed changes`() = runBlocking {
        val idPart = VoiceUnit("id", false, "Bacalah kata berikut.")
        val arPart = VoiceUnit("ar", true, "بِسْمِ اللَّهِ")
        val clips = FakeClips(emptySet())
        val fb = FakeFallback()
        val speaker = IndonesianTtsSpeaker(clips, fb)

        speaker.speakUnits(listOf(idPart, arPart))

        assertTrue(clips.events.isEmpty())
        assertEquals(
            listOf("fb:id:n:Bacalah kata berikut.", "fb:ar:s:بِسْمِ اللَّهِ"),
            fb.events
        )
    }
}
