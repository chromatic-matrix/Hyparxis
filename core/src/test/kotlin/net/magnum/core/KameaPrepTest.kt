package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** Worked examples printed in Cortubí, Creating Sigils with Planetary Magick Squares (2025). */
class KameaPrepTest {
    @Test fun consonantsOnce() = assertEquals(listOf(8, 4, 7, 9, 2, 3, 8, 5, 3, 4, 6), Kamea.prepare("I have great eloquence and influence", Kamea.Prep.CONSONANTS_ONCE, Kamea::western))   // HVGRTLQNCDF, p. 39
    @Test fun noRepeats() = assertEquals(listOf(4, 1, 2, 5, 9, 3, 6, 4, 3, 5, 9, 3, 1, 2, 9, 6, 5, 1, 2, 9, 3, 1), Kamea.prepare("Master communication skills", Kamea.Prep.NO_REPEATS, Kamea::western))   // p. 24
    @Test fun kabbalahTable() { assertEquals(400, Kamea.englishKabbalah('V')); assertEquals(90, Kamea.englishKabbalah('R')); assertEquals(800, Kamea.englishKabbalah('Z')); assertEquals(4, Kamea.reduce(400, 36, false)) }
}
