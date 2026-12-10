package com.example.data.local

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

object PinSecurity {
    private const val LEGACY_SALT = "haho_learn_offline_parent_gate_v1:"
    private const val PBKDF2_PREFIX = "pbkdf2"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val PBKDF2_ITERATIONS = 100_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256

    const val MAX_FREE_ATTEMPTS = 5
    private const val BASE_LOCK_MS = 30_000L
    private const val MAX_LOCK_MS = 15L * 60L * 1000L

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() }

    /** Legacy SHA-256 hex with a fixed app-wide salt; kept only to verify and upgrade old PINs. */
    internal fun legacyHashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((LEGACY_SALT + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * PBKDF2WithHmacSHA256. The platform SecretKeyFactory only offers this algorithm from API 26,
     * so fall back to an equivalent HMAC-based implementation on API 24-25.
     */
    internal fun pbkdf2(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } catch (_: java.security.NoSuchAlgorithmException) {
            return pbkdf2Manual(pin.toByteArray(Charsets.UTF_8), salt, iterations)
        } finally {
            spec.clearPassword()
        }
    }

    internal fun pbkdf2Manual(password: ByteArray, salt: ByteArray, iterations: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        // KEY_BITS == 256 == one HMAC-SHA256 block, so only block index 1 is needed.
        var u = mac.doFinal(salt + byteArrayOf(0, 0, 0, 1))
        val result = u.copyOf()
        for (i in 1 until iterations) {
            u = mac.doFinal(u)
            for (j in result.indices) result[j] = (result[j].toInt() xor u[j].toInt()).toByte()
        }
        return result
    }

    /** Returns `pbkdf2$iter$saltB64$hashB64` with a fresh random 16-byte salt. */
    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pin, salt, PBKDF2_ITERATIONS)
        val enc = Base64
        return listOf(
            PBKDF2_PREFIX,
            PBKDF2_ITERATIONS.toString(),
            enc.encode(salt),
            enc.encode(hash)
        ).joinToString("$")
    }

    fun isLegacyHash(stored: String?): Boolean =
        !stored.isNullOrBlank() && !stored.startsWith("$PBKDF2_PREFIX$")

    fun verifyPin(pin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank() || !isValidPinFormat(pin)) return false
        if (isLegacyHash(storedHash)) {
            return MessageDigest.isEqual(
                legacyHashPin(pin).toByteArray(Charsets.UTF_8),
                storedHash.toByteArray(Charsets.UTF_8)
            )
        }
        val parts = storedHash.split('$')
        if (parts.size != 4) return false
        return try {
            val iterations = parts[1].toInt()
            if (iterations < 1) return false
            val dec = Base64
            val expected = dec.decode(parts[3])
            val actual = pbkdf2(pin, dec.decode(parts[2]), iterations)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    // --- Brute-force lockout (pure functions; persistence lives in the caller) ---

    data class LockoutState(val failedAttempts: Int = 0, val lockedUntilMillis: Long = 0L)

    fun remainingLockMillis(state: LockoutState, nowMillis: Long): Long =
        (state.lockedUntilMillis - nowMillis).coerceAtLeast(0L)

    /** Lock length after the [failedAttempts]-th wrong PIN; 0 when no new lock starts there. */
    fun lockDurationMillis(failedAttempts: Int): Long {
        if (failedAttempts < MAX_FREE_ATTEMPTS || failedAttempts % MAX_FREE_ATTEMPTS != 0) return 0L
        val round = failedAttempts / MAX_FREE_ATTEMPTS - 1
        if (round >= 6) return MAX_LOCK_MS
        return (BASE_LOCK_MS shl round).coerceAtMost(MAX_LOCK_MS)
    }

    fun registerFailure(state: LockoutState, nowMillis: Long): LockoutState {
        val attempts = state.failedAttempts + 1
        val lock = lockDurationMillis(attempts)
        return LockoutState(
            failedAttempts = attempts,
            lockedUntilMillis = if (lock > 0L) nowMillis + lock else state.lockedUntilMillis
        )
    }
}
