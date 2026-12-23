package com.loglatih.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Keamanan akun: password di-hash dengan PBKDF2-HMAC-SHA256 dan salt acak per akun. */
object Auth {
    private const val ITERATIONS = 120_000
    private val usernameRegex = Regex("^[a-z0-9_]{3,20}$")

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(key)
    }

    /** Perbandingan waktu-tetap agar tidak membocorkan informasi lewat waktu respons. */
    fun verify(password: String, salt: String, expectedHash: String): Boolean =
        MessageDigest.isEqual(hash(password, salt).toByteArray(), expectedHash.toByteArray())

    fun validUsername(u: String): Boolean = usernameRegex.matches(u)
    fun validPassword(p: String): Boolean = p.length >= 6
}
