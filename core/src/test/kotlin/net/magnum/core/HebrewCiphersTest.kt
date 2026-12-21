package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HebrewCiphersTest {
    private val A = HebrewCiphers.ALEPHBET

    @Test fun atbashAndAlbamAreInvolutionsAndPermutations() {
        for (c in A) {
            assertEquals(c, HebrewCiphers.atbash(HebrewCiphers.atbash(c)))
            assertEquals(c, HebrewCiphers.albam(HebrewCiphers.albam(c)))
            assertTrue(HebrewCiphers.atbash(c) != c && HebrewCiphers.albam(c) != c)
        }
        assertEquals(22, A.map { HebrewCiphers.atbash(it) }.toSet().size); assertEquals(22, A.map { HebrewCiphers.albam(it) }.toSet().size)
        assertEquals('ת', HebrewCiphers.atbash('א')); assertEquals('ל', HebrewCiphers.albam('א')); assertEquals('ת', HebrewCiphers.albam('כ'))
    }

    @Test fun achasBetaIsAThreeCycleWithTavFixed() {
        for (c in A) { val once = HebrewCiphers.achasBeta(c); assertEquals(c, HebrewCiphers.achasBeta(HebrewCiphers.achasBeta(once)))
            if (c != 'ת') assertTrue(once != c) }
        assertEquals('ת', HebrewCiphers.achasBeta('ת'))
        assertEquals("חסא", listOf('א', 'ח', 'ס').map { HebrewCiphers.achasBeta(it) }.joinToString(""))
        assertEquals(22, A.map { HebrewCiphers.achasBeta(it) }.toSet().size)
        for (c in A) assertEquals(c, HebrewCiphers.achasBeta(HebrewCiphers.achasBetaBack(c)))
    }

    @Test fun theBooksOwnDerivations() {
        assertEquals('צ', HebrewCiphers.achasBeta('כ'))                 // Ps 42: Tzade from Kaf of k'ayal by Achas Beta (p. 66)
        assertEquals('ב', HebrewCiphers.albam('מ'))                      // Ps 42: Bet from Mem of mah by Albam
        assertEquals('א', HebrewCiphers.atbash('ת'))                     // Ps 84 variant: Alef from Tav of tz'va'ot by Atbash
        assertEquals("בי", HebrewCiphers.apply(HebrewCiphers.Cipher.ATBASH, "שָׁם"))   // Ps 87:6 sham -> Yod + Bet, gematria 12
        assertEquals(12, HebrewCiphers.gematria("בי"))
        assertTrue('י' in HebrewCiphers.ayakBachar('ק'))                 // Ayak Bachar: Kof with Yod (Ps 49, Ps 61 per Selig)
        assertTrue('ד' in HebrewCiphers.ayakBachar('מ') && 'ה' in HebrewCiphers.ayakBachar('נ'))
    }

    @Test fun finalsAndPoints() {
        assertEquals('מ', HebrewCiphers.base('ם')); assertEquals("שלום", HebrewCiphers.letters("שָׁל֣וֹם"))
        assertEquals(HebrewCiphers.apply(HebrewCiphers.Cipher.ALBAM, "שלומ"), HebrewCiphers.apply(HebrewCiphers.Cipher.ALBAM, "שלום"))
        assertEquals(376, HebrewCiphers.gematria("שלום")); assertEquals(936, HebrewCiphers.gematria("שלום", finalsHigh = true))
    }
}
