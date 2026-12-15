package net.magnum.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    @Test fun encryptsAndRefusesAWrongPassphrase() {
        val plain = "dream journal 3 Dec: the Moon in Taurus".toByteArray()
        val enc = Backup.encrypt(plain, "seven planets".toCharArray(), iterations = 1000)
        assertNotEquals(String(plain), String(enc.copyOfRange(36, enc.size)))
        assertArrayEquals(plain, Backup.decrypt(enc, "seven planets".toCharArray(), iterations = 1000))
        assertTrue(runCatching { Backup.decrypt(enc, "wrong".toCharArray(), iterations = 1000) }.isFailure)
        assertTrue(runCatching { Backup.decrypt("not a backup file at all, just text".toByteArray(), "x".toCharArray()) }.isFailure)
    }
}
