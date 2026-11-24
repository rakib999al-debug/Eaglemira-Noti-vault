package com.example

import com.example.security.VaultCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun encryptAndDecryptVaultSnapshotRoundTrip() {
    val plaintext = "{\"schemaVersion\":1,\"sourceDevice\":\"Pixel 8\"}".toByteArray(Charsets.UTF_8)
    val passphrase = "strong-vault-passphrase"
    val encrypted = VaultCrypto.encryptSnapshot(plaintext, passphrase)
    assertTrue(VaultCrypto.isEncryptedVaultPayload(encrypted))
    val decrypted = VaultCrypto.decryptSnapshot(encrypted, passphrase)
    assertEquals(String(plaintext, Charsets.UTF_8), String(decrypted, Charsets.UTF_8))
  }

  @Test
  fun otpRedactionMasksVerificationCodes() {
    val result = VaultCrypto.redactSensitiveContent("Your verification code is 482910. Do not share.")
    assertTrue(result.wasRedacted)
    assertFalse(result.text.contains("482910"))
    assertTrue(result.text.contains("••••••"))
  }

  @Test
  fun computeContentHashIsDeterministic() {
    val h1 = VaultCrypto.computeContentHash("com.test", "Title", "Body", 1700000000L)
    val h2 = VaultCrypto.computeContentHash("com.test", "Title", "Body", 1700000000L)
    assertEquals(64, h1.length)
    assertEquals(h1, h2)
  }
}
