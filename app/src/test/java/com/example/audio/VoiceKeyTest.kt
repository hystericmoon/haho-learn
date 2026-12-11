package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceKeyTest {
    // Expected values come from Python: hashlib.sha1(f"{lang}|{n or s}|{text}".encode()).hexdigest()[:16]
    @Test
    fun `key matches the python sha1 of lang, slow flag and text`() {
        assertEquals("a51943550084ff20", VoiceKey.of("id", false, "Hebat sekali!"))
        assertEquals("32eed67ea4fcf1f4", VoiceKey.of("id", true, "ba"))
        assertEquals("e8691ec28ae47192", VoiceKey.of("ar", true, "بِسْمِ اللَّهِ"))
        assertEquals("5f640e2c39ec05c4", VoiceKey.of("en", false, "Good morning"))
    }

    @Test
    fun `text is trimmed and whitespace runs collapse before hashing`() {
        assertEquals("a51943550084ff20", VoiceKey.of("id", false, "  Hebat   sekali!\n"))
        assertEquals(VoiceUnit("id", false, "Hebat sekali!").key, VoiceKey.of("id", false, "Hebat sekali!"))
    }

    @Test
    fun `number words`() {
        assertEquals("nol", NumberWords.id(0))
        assertEquals("sebelas", NumberWords.id(11))
        assertEquals("tujuh belas", NumberWords.id(17))
        assertEquals("dua puluh tiga", NumberWords.id(23))
        assertEquals("seratus", NumberWords.id(100))
        assertEquals("seratus dua puluh lima", NumberWords.id(125))
        assertEquals("sembilan ratus sembilan puluh sembilan", NumberWords.id(999))
        assertEquals(listOf("dua belas ribu", "lima ratus"), NumberWords.partsId(12_500))
        assertEquals(listOf("seribu"), NumberWords.partsId(1000))
        assertEquals(listOf("dua juta", "seribu", "tiga"), NumberWords.partsId(2_001_003))
    }

    @Test
    fun `live parts spell numbers, fractions, symbols and money`() {
        assertEquals(
            listOf("Zaid punya", "dua belas", "kurma.", "Ibu memberi", "tiga", "kurma lagi."),
            SpeechUnits.liveParts("Zaid punya 12 kurma. Ibu memberi 3 kurma lagi.", "id")
        )
        assertEquals(
            listOf("satu per dua", "ditambah", "tiga", "sama dengan", "lima per dua"),
            SpeechUnits.liveParts("1/2 + 3 = 5/2", "id")
        )
        assertEquals(listOf("rupiah", "seribu", "lima ratus"), SpeechUnits.liveParts("Rp1.500", "id"))
        assertEquals(listOf("tiga", "lewat tiga puluh menit"), SpeechUnits.liveParts("3.30", "id"))
    }

    @Test
    fun `live parts keep titles together and spell comparison signs`() {
        assertEquals(
            listOf("Ir. Soekarno membaca teks.", "Karena", "empat puluh lima", "derajat kurang dari", "sembilan puluh", "derajat."),
            SpeechUnits.liveParts("Ir. Soekarno membaca teks. Karena 45° < 90°.", "id")
        )
    }
}
