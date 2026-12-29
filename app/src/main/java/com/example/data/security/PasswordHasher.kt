package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted PBKDF2 password hashing utility compatible with Android API 24+.
 * Format: pbkdf2$<iterations>$<saltBase64>$<hashBase64>
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PREFIX = "pbkdf2"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hash(rawPassword: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(rawPassword, salt, ITERATIONS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$PREFIX$$ITERATIONS$$saltB64$$hashB64"
    }

    fun isHashed(stored: String): Boolean = stored.startsWith("$PREFIX$")

    /**
     * Verifies [rawPassword] against [stored]. Supports both PBKDF2 hashes
     * and legacy plaintext entries so existing accounts can be upgraded transparently.
     */
    fun verify(rawPassword: String, stored: String): Boolean {
        if (stored.isEmpty()) return false
        return if (isHashed(stored)) {
            val parts = stored.split("$")
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
            val expectedHash = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false
            val actualHash = deriveKey(rawPassword, salt, iterations)
            MessageDigest.isEqual(expectedHash, actualHash)
        } else {
            MessageDigest.isEqual(
                stored.toByteArray(Charsets.UTF_8),
                rawPassword.toByteArray(Charsets.UTF_8)
            )
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
