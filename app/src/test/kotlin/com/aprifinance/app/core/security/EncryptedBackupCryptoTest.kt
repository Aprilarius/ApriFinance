package com.aprifinance.app.core.security

import javax.crypto.AEADBadTagException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EncryptedBackupCryptoTest {
  @Test
  fun encryptsAndDecryptsRoundTrip() {
    val plaintext = """{"accounts":[],"total":12345}""".toByteArray(Charsets.UTF_8)
    val encrypted = EncryptedBackupCrypto.encrypt(plaintext, "strong-pass-123")
    val decrypted = EncryptedBackupCrypto.decrypt(encrypted, "strong-pass-123")
    assertArrayEquals(plaintext, decrypted)
  }

  @Test
  fun failsWithWrongPassword() {
    val plaintext = "secret-finance-data".toByteArray(Charsets.UTF_8)
    val encrypted = EncryptedBackupCrypto.encrypt(plaintext, "right-password")
    assertThrows(AEADBadTagException::class.java) {
      EncryptedBackupCrypto.decrypt(encrypted, "wrong-password")
    }
  }
}
