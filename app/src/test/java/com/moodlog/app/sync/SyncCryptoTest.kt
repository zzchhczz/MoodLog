package com.moodlog.app.sync

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SyncCryptoTest {
    private val salt = ByteArray(16) { it.toByte() }
    private val iters = 1000 // в тестах — быстрее; в приложении SyncCrypto.ITERATIONS

    @Test fun roundTrip() {
        val k = SyncCrypto.deriveKey("фраза", salt, iters)
        val plain = "Дневник: привет 🙂".toByteArray()
        assertArrayEquals(plain, SyncCrypto.decrypt(k, SyncCrypto.encrypt(k, plain)))
    }

    @Test fun emptyAndLargePayload() {
        val k = SyncCrypto.deriveKey("p", salt, iters)
        assertArrayEquals(ByteArray(0), SyncCrypto.decrypt(k, SyncCrypto.encrypt(k, ByteArray(0))))
        val big = ByteArray(3_000_000) { (it % 251).toByte() }
        assertArrayEquals(big, SyncCrypto.decrypt(k, SyncCrypto.encrypt(k, big)))
    }

    @Test fun sameKeyFromSamePassphraseAndSalt_differentOtherwise() {
        val a = SyncCrypto.deriveKey("one", salt, iters).encoded
        assertArrayEquals(a, SyncCrypto.deriveKey("one", salt, iters).encoded)
        assertFalse(a.contentEquals(SyncCrypto.deriveKey("two", salt, iters).encoded))
        assertFalse(a.contentEquals(SyncCrypto.deriveKey("one", ByteArray(16) { 9 }, iters).encoded))
        assertEquals(32, a.size) // AES-256
    }

    @Test fun otherPhoneWithSamePassphraseDecrypts() {
        val enc = SyncCrypto.encrypt(SyncCrypto.deriveKey("общая", salt, iters), "данные".toByteArray())
        assertEquals("данные", String(SyncCrypto.decrypt(SyncCrypto.deriveKey("общая", salt, iters), enc)))
    }

    @Test fun wrongPassphraseFails() {
        val enc = SyncCrypto.encrypt(SyncCrypto.deriveKey("верная", salt, iters), "x".toByteArray())
        assertThrows(WrongPassphraseException::class.java) { SyncCrypto.decrypt(SyncCrypto.deriveKey("неверная", salt, iters), enc) }
    }

    @Test fun tamperingIsDetected() {
        val k = SyncCrypto.deriveKey("p", salt, iters)
        val enc = SyncCrypto.encrypt(k, "secret".toByteArray())
        enc[enc.size - 1] = (enc[enc.size - 1].toInt() xor 1).toByte()
        assertThrows(WrongPassphraseException::class.java) { SyncCrypto.decrypt(k, enc) }
    }

    @Test fun garbageAndPlaintextRejected() {
        val k = SyncCrypto.deriveKey("p", salt, iters)
        assertThrows(WrongPassphraseException::class.java) { SyncCrypto.decrypt(k, "[]".toByteArray()) }
        assertThrows(WrongPassphraseException::class.java) { SyncCrypto.decrypt(k, ByteArray(5)) }
    }

    @Test fun randomIvEveryTime_andNoPlaintextInOutput() {
        val k = SyncCrypto.deriveKey("p", salt, iters)
        val p = "очень секретная заметка".toByteArray()
        val a = SyncCrypto.encrypt(k, p); val b = SyncCrypto.encrypt(k, p)
        assertFalse(a.contentEquals(b))
        assertFalse(String(a, Charsets.ISO_8859_1).contains("секрет"))
    }

    @Test fun sha256KnownValue() {
        val f = File.createTempFile("sha", ".bin").apply { writeText("abc"); deleteOnExit() }
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SyncCrypto.sha256Hex(f))
    }
}
