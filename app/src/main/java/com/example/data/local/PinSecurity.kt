package com.example.data.local

import java.security.MessageDigest

object PinSecurity {
    private const val SALT = "haho_learn_offline_parent_gate_v1:"

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank() || !isValidPinFormat(pin)) return false
        return hashPin(pin) == storedHash
    }
}
