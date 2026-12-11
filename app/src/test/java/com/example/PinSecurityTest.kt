package com.example

import com.example.data.AnswerNormalizer
import com.example.data.local.PinSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class PinSecurityTest {

    @Test
    fun `new hashes use pbkdf2 format with random salt`() {
        val a = PinSecurity.hashPin("1234")
        val b = PinSecurity.hashPin("1234")
        val parts = a.split('$')
        assertEquals(4, parts.size)
        assertEquals("pbkdf2", parts[0])
        assertEquals("100000", parts[1])
        assertNotEquals(a, b)
        assertTrue(PinSecurity.verifyPin("1234", a))
        assertTrue(PinSecurity.verifyPin("1234", b))
        assertFalse(PinSecurity.verifyPin("1235", a))
        assertFalse(PinSecurity.isLegacyHash(a))
    }

    @Test
    fun `legacy sha256 hashes still verify and are flagged for upgrade`() {
        val legacy = PinSecurity.legacyHashPin("2468")
        assertEquals(64, legacy.length)
        assertTrue(PinSecurity.isLegacyHash(legacy))
        assertTrue(PinSecurity.verifyPin("2468", legacy))
        assertFalse(PinSecurity.verifyPin("2469", legacy))
        // Re-hashing a verified legacy PIN yields the new format.
        val upgraded = PinSecurity.hashPin("2468")
        assertFalse(PinSecurity.isLegacyHash(upgraded))
        assertTrue(PinSecurity.verifyPin("2468", upgraded))
    }

    @Test
    fun `malformed stored hashes never verify`() {
        assertFalse(PinSecurity.verifyPin("1234", "pbkdf2\$abc\$xx\$yy"))
        assertFalse(PinSecurity.verifyPin("1234", "pbkdf2\$100000\$only"))
        assertFalse(PinSecurity.verifyPin("12", PinSecurity.hashPin("1234")))
    }

    @Test
    fun `manual pbkdf2 matches the platform implementation`() {
        val salt = ByteArray(16) { it.toByte() }
        val spec = PBEKeySpec("4321".toCharArray(), salt, 1000, 256)
        val expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val actual = PinSecurity.pbkdf2Manual("4321".toByteArray(), salt, 1000)
        assertTrue(expected.contentEquals(actual))
    }

    @Test
    fun `lockout starts after five failures and doubles per round up to 15 minutes`() {
        val now = 1_000_000L
        var state = PinSecurity.LockoutState()
        repeat(4) { state = PinSecurity.registerFailure(state, now) }
        assertEquals(0L, PinSecurity.remainingLockMillis(state, now))

        state = PinSecurity.registerFailure(state, now)
        assertEquals(5, state.failedAttempts)
        assertEquals(30_000L, PinSecurity.remainingLockMillis(state, now))
        assertEquals(10_000L, PinSecurity.remainingLockMillis(state, now + 20_000L))
        assertEquals(0L, PinSecurity.remainingLockMillis(state, now + 30_000L))

        val later = now + 60_000L
        repeat(5) { state = PinSecurity.registerFailure(state, later) }
        assertEquals(60_000L, PinSecurity.remainingLockMillis(state, later))

        assertEquals(120_000L, PinSecurity.lockDurationMillis(15))
        assertEquals(15L * 60_000L, PinSecurity.lockDurationMillis(50))
        assertEquals(15L * 60_000L, PinSecurity.lockDurationMillis(500))
        assertEquals(0L, PinSecurity.lockDurationMillis(7))
    }

    @Test
    fun `answer normalizer handles Indonesian number formats`() {
        assertTrue(AnswerNormalizer.isEquivalent("1.000", "1000"))
        assertTrue(AnswerNormalizer.isEquivalent("1000", "1.000"))
        assertTrue(AnswerNormalizer.isEquivalent("12.345.678", "12345678"))
        assertTrue(AnswerNormalizer.isEquivalent("0,5", "0.5"))
        assertTrue(AnswerNormalizer.isEquivalent("0,50", "0,5"))
        assertTrue(AnswerNormalizer.isEquivalent(" 1 000 ", "1000"))
        assertTrue(AnswerNormalizer.isEquivalent("1.234,5", "1234.5"))
        assertFalse(AnswerNormalizer.isEquivalent("1.5", "15"))
        assertFalse(AnswerNormalizer.isEquivalent(".5", "0.5"))
        assertFalse(AnswerNormalizer.isEquivalent("0,5", "5"))
        assertTrue(AnswerNormalizer.isEquivalent("Pukul 3.00", "pukul 3.00"))
        assertFalse(AnswerNormalizer.isEquivalent("abc", "abd"))
        assertEquals("1000", AnswerNormalizer.normalize("1.000"))
    }

    @Test
    fun `fractions and mixed numbers compare after collapsing spaces`() {
        assertTrue(AnswerNormalizer.isEquivalent("1  1/8", "1 1/8"))
        assertTrue(AnswerNormalizer.isEquivalent(" 2/7 ", "2/7"))
        assertTrue(!AnswerNormalizer.isEquivalent("1/8", "1 1/8"))
        assertTrue(!AnswerNormalizer.isEquivalent("2/7", "2/8"))
        assertTrue(!AnswerNormalizer.isEquivalent("11/8", "1 1/8"))
        assertTrue(AnswerNormalizer.isEquivalent("8200", "8.200"))
        assertTrue(AnswerNormalizer.isEquivalent("2,5", "2,5"))
    }

    @Test
    fun `extra keypad keys depend on the answer`() {
        assertEquals(emptyList<String>(), AnswerNormalizer.extraKeysFor("8.200"))
        assertEquals(listOf("/"), AnswerNormalizer.extraKeysFor("2/7"))
        assertEquals(listOf("/", " "), AnswerNormalizer.extraKeysFor("1 1/8"))
        assertEquals(listOf(","), AnswerNormalizer.extraKeysFor("2,5"))
        assertEquals(listOf("-"), AnswerNormalizer.extraKeysFor("-3"))
    }
}
