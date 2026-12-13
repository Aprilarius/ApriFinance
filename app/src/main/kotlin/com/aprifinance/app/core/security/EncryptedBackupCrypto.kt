package com.aprifinance.app.core.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object EncryptedBackupCrypto {
  private val MAGIC = byteArrayOf('A'.code.toByte(), 'P'.code.toByte(), 'R'.code.toByte(), 'F'.code.toByte())
  private const val VERSION: Byte = 1
  private const val SALT_LEN = 16
  private const val IV_LEN = 12
  private const val ITERATIONS = 100_000
  private const val KEY_BITS = 256
  private const val GCM_TAG_BITS = 128

  fun encrypt(plaintext: ByteArray, password: String): ByteArray {
    val random = SecureRandom()
    val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
    val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
    val key = deriveKey(password, salt)

    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
    val ciphertext = cipher.doFinal(plaintext)

    return MAGIC + byteArrayOf(VERSION) + salt + iv + ciphertext
  }

  fun decrypt(payload: ByteArray, password: String): ByteArray {
    val headerLen = MAGIC.size + 1 + SALT_LEN + IV_LEN
    require(payload.size > headerLen) { "Invalid backup file" }
    for (i in MAGIC.indices) {
      require(payload[i] == MAGIC[i]) { "Invalid backup header" }
    }
    require(payload[MAGIC.size] == VERSION) { "Unsupported backup version" }

    var offset = MAGIC.size + 1
    val salt = payload.copyOfRange(offset, offset + SALT_LEN)
    offset += SALT_LEN
    val iv = payload.copyOfRange(offset, offset + IV_LEN)
    offset += IV_LEN
    val ciphertext = payload.copyOfRange(offset, payload.size)

    val key = deriveKey(password, salt)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
    return cipher.doFinal(ciphertext)
  }

  private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
    val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
    val bytes = try {
      SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
    return try {
      SecretKeySpec(bytes, "AES")
    } finally {
      bytes.fill(0)
    }
  }
}
