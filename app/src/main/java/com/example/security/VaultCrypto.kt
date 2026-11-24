package com.example.security

import android.util.Base64
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object VaultCrypto {

    private const val MAGIC_HEADER = "EMNV1"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val KEY_BITS = 256
    private const val PBKDF2_ITERATIONS = 120_000
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    private val otpContextRegex = Regex(
        pattern = """(?i)\b(otp|code|pin|passcode|verification|verify|token|2fa|auth|login)\b[^0-9]{0,20}(\d{4,8})\b"""
    )
    private val trailingOtpRegex = Regex(
        pattern = """(?i)\b(\d{4,8})\b[^0-9]{0,16}\b(is your|verification|otp|code|pin)\b"""
    )
    private val cardPatternRegex = Regex(
        pattern = """\b(?:\d[ -]*?){13,16}\b"""
    )

    data class RedactionResult(
        val text: String,
        val wasRedacted: Boolean
    )

    fun redactSensitiveContent(input: String): RedactionResult {
        if (input.isBlank()) return RedactionResult(input, false)
        var changed = false
        var output = otpContextRegex.replace(input) { match ->
            changed = true
            val prefix = match.value.substring(0, match.groups[2]!!.range.first - match.range.first)
            val mask = "•".repeat(match.groups[2]!!.value.length)
            "$prefix$mask"
        }
        output = trailingOtpRegex.replace(output) { match ->
            changed = true
            val codeLen = match.groups[1]!!.value.length
            val suffix = match.value.substring(match.groups[1]!!.range.last - match.range.first + 1)
            "${"•".repeat(codeLen)}$suffix"
        }
        output = cardPatternRegex.replace(output) { match ->
            val digitsOnly = match.value.filter { it.isDigit() }
            if (digitsOnly.length in 13..16) {
                changed = true
                "•••• •••• •••• ${digitsOnly.takeLast(4)}"
            } else {
                match.value
            }
        }
        return RedactionResult(output, changed)
    }

    fun computeContentHash(
        packageName: String,
        title: String,
        body: String,
        postedAt: Long
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val normalized = "$packageName|$title|$body|$postedAt"
        val hashBytes = digest.digest(normalized.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_LEN)
        secureRandom.nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.encodeToString(derived, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val actual = Base64.decode(hashPin(pin, saltBase64), Base64.NO_WRAP)
        val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
        return MessageDigest.isEqual(actual, expected)
    }

    fun encryptSnapshot(plainBytes: ByteArray, passphrase: String): ByteArray {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty" }
        val salt = ByteArray(SALT_LEN).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { secureRandom.nextBytes(it) }
        val secretKey = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainBytes)

        val headerBytes = MAGIC_HEADER.toByteArray(Charsets.US_ASCII)
        return ByteBuffer.allocate(headerBytes.size + SALT_LEN + IV_LEN + cipherBytes.size)
            .put(headerBytes)
            .put(salt)
            .put(iv)
            .put(cipherBytes)
            .array()
    }

    fun decryptSnapshot(payload: ByteArray, passphrase: String): ByteArray {
        val headerBytes = MAGIC_HEADER.toByteArray(Charsets.US_ASCII)
        val minSize = headerBytes.size + SALT_LEN + IV_LEN + 16
        require(payload.size >= minSize) { "Invalid encrypted vault file." }

        val buffer = ByteBuffer.wrap(payload)
        val actualHeader = ByteArray(headerBytes.size)
        buffer.get(actualHeader)
        require(actualHeader.contentEquals(headerBytes)) { "Unrecognized vault file format." }

        val salt = ByteArray(SALT_LEN).also { buffer.get(it) }
        val iv = ByteArray(IV_LEN).also { buffer.get(it) }
        val cipherBytes = ByteArray(buffer.remaining()).also { buffer.get(it) }

        val secretKey = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherBytes)
    }

    fun isEncryptedVaultPayload(bytes: ByteArray): Boolean {
        val headerBytes = MAGIC_HEADER.toByteArray(Charsets.US_ASCII)
        if (bytes.size < headerBytes.size) return false
        return bytes.copyOfRange(0, headerBytes.size).contentEquals(headerBytes)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
