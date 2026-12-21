package com.example.data.voice

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePackPlannerTest {
    private val sha = "a".repeat(64)
    private val shaB = "b".repeat(64)
    private val k1 = "0123456789abcdef"
    private val k2 = "fedcba9876543210"
    private val k3 = "1111222233334444"

    private fun index() = VoiceIndex(
        version = 3,
        packs = listOf(
            VoicePackFile("voice-001.zip", sha, 15_000_000, listOf(k1, k2)),
            VoicePackFile("voice-002.zip", shaB, 3_000_000, listOf(k3))
        )
    )

    @Test
    fun `index json parses`() {
        val json = """{"version":2,"packs":[{"name":"voice-001.zip","sha256":"$sha","bytes":12,"keys":["$k1"]}]}"""
        val idx = Moshi.Builder().build().adapter(VoiceIndex::class.java).fromJson(json)!!
        assertEquals(2, idx.version)
        assertEquals("voice-001.zip", idx.packs[0].name)
        assertEquals(listOf(k1), idx.packs[0].keys)
        assertEquals("voice-001.zip:$sha", idx.packs[0].installId)
    }

    @Test
    fun `nothing installed needs all packs`() {
        assertEquals(2, VoicePackPlanner.packsNeeded(index(), emptySet()).size)
        assertEquals(18_000_000L, VoicePackPlanner.bytesNeeded(index(), emptySet()))
    }

    @Test
    fun `only packs not installed are needed, a rebuilt pack counts as new`() {
        val installed = setOf("voice-001.zip:$sha")
        assertEquals(listOf("voice-002.zip"), VoicePackPlanner.packsNeeded(index(), installed).map { it.name })
        val rebuilt = setOf("voice-001.zip:${"c".repeat(64)}", "voice-002.zip:$shaB")
        assertEquals(listOf("voice-001.zip"), VoicePackPlanner.packsNeeded(index(), rebuilt).map { it.name })
    }

    @Test
    fun `unsafe pack names and bad hashes are ignored`() {
        val bad = VoiceIndex(1, listOf(
            VoicePackFile("../evil.zip", sha, 10, listOf(k1)),
            VoicePackFile("voice-001.zip", "zz", 10, listOf(k1)),
            VoicePackFile("voice-002.zip", sha, 0, listOf(k1)),
            VoicePackFile("voice-003.zip", sha, 10, listOf(k1, "../x", "ABC"))
        ))
        assertEquals(listOf("voice-003.zip"), VoicePackPlanner.validPacks(bad).map { it.name })
        assertEquals(setOf(k1), VoicePackPlanner.allKeys(bad))
    }

    @Test
    fun `cleanup lists clips that the index no longer names`() {
        val onDisk = listOf(k1, k2, k3, "deadbeefdeadbeef")
        val idx = VoiceIndex(1, listOf(VoicePackFile("voice-001.zip", sha, 10, listOf(k1, k3))))
        assertEquals(listOf(k2, "deadbeefdeadbeef"), VoicePackPlanner.clipsToDelete(onDisk, idx))
        assertTrue(VoicePackPlanner.clipsToDelete(listOf(k1), idx).isEmpty())
    }

    @Test
    fun `zip entry names must be exactly key dot ogg`() {
        assertEquals(k1, VoicePackPlanner.keyOfEntry("$k1.ogg"))
        assertNull(VoicePackPlanner.keyOfEntry("sub/$k1.ogg"))
        assertNull(VoicePackPlanner.keyOfEntry("../$k1.ogg"))
        assertNull(VoicePackPlanner.keyOfEntry("$k1.txt"))
        assertNull(VoicePackPlanner.keyOfEntry("short.ogg"))
    }

    @Test
    fun `status missing, update, ready`() {
        val none = emptySet<String>()
        assertEquals(VoicePackPlanner.Status.MISSING, VoicePackPlanner.status(index(), none, false))
        assertEquals(VoicePackPlanner.Status.MISSING, VoicePackPlanner.status(null, none, false))
        assertEquals(VoicePackPlanner.Status.READY, VoicePackPlanner.status(null, none, true))
        val partly = setOf("voice-001.zip:$sha")
        assertEquals(VoicePackPlanner.Status.UPDATE, VoicePackPlanner.status(index(), partly, false))
        assertEquals(VoicePackPlanner.Status.READY, VoicePackPlanner.status(null, partly, false))
        val all = partly + "voice-002.zip:$shaB"
        assertEquals(VoicePackPlanner.Status.READY, VoicePackPlanner.status(index(), all, false))
    }

    @Test
    fun `version compatibility blocks older packs`() {
        assertFalse(VoicePackPlanner.isVersionCompatible(0, 8))
        assertFalse(VoicePackPlanner.isVersionCompatible(6, 8))
        assertFalse(VoicePackPlanner.isVersionCompatible(7, 8))
        assertTrue(VoicePackPlanner.isVersionCompatible(8, 8))
        assertTrue(VoicePackPlanner.isVersionCompatible(9, 8))
    }

    @Test
    fun `megabytes rounds and is at least one`() {
        assertEquals(1, VoicePackPlanner.megabytes(10))
        assertEquals(135, VoicePackPlanner.megabytes(135_200_000))
    }
}
