package com.moodlog.app.sync

import java.io.File
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class WrongPassphraseException(cause: Throwable? = null) : GeneralSecurityException("wrong passphrase or corrupted data", cause)

/**
 * Сквозное шифрование: AES-256-GCM, ключ из парольной фразы через PBKDF2-HMAC-SHA256.
 * Соль и число итераций лежат в manifest.json (не секрет); ключ выводится один раз за синхронизацию.
 * Формат файла: "MLE1" | iv(12) | шифртекст+тег(16).
 */
object SyncCrypto {
    const val ITERATIONS = 210_000
    private val MAGIC = byteArrayOf('M'.code.toByte(), 'L'.code.toByte(), 'E'.code.toByte(), '1'.code.toByte())
    private const val IV_LEN = 12
    private val rnd = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(16).also { rnd.nextBytes(it) }

    fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int = ITERATIONS): SecretKey {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        try {
            val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(raw, "AES")
        } finally { spec.clearPassword() }
    }

    fun encrypt(key: SecretKey, plain: ByteArray): ByteArray {
        val iv = ByteArray(IV_LEN).also { rnd.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return MAGIC + iv + c.doFinal(plain)
    }

    /** @throws WrongPassphraseException неверный ключ, повреждённые данные или чужой формат. */
    fun decrypt(key: SecretKey, data: ByteArray): ByteArray {
        if (data.size < MAGIC.size + IV_LEN + 16 || !data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) throw WrongPassphraseException()
        try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data.copyOfRange(MAGIC.size, MAGIC.size + IV_LEN)))
            return c.doFinal(data, MAGIC.size + IV_LEN, data.size - MAGIC.size - IV_LEN)
        } catch (e: AEADBadTagException) { throw WrongPassphraseException(e) }
    }

    fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { ins -> val buf = ByteArray(64 * 1024); while (true) { val n = ins.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
