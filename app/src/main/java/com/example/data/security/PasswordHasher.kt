package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Utility for hashing credentials with a per-record cryptographic salt
 * so plain-text passwords are never stored in memory or repositories.
 */
object PasswordHasher {

    private val random = SecureRandom()

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(passwordChars: CharArray, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltHex.toByteArray(Charsets.UTF_8))
        val passwordBytes = String(passwordChars).toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(passwordBytes)
        passwordBytes.fill(0)
        return hashed.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(passwordChars: CharArray, saltHex: String, expectedHashHex: String): Boolean {
        val actual = hashPassword(passwordChars, saltHex)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }
}
