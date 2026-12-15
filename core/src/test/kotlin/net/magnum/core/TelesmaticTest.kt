package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class TelesmaticTest {
    private val t = mapOf("Samekh" to Telesmatic.Letter("Samekh", "thin expressive face, masculine", "Blue"), "Nun" to Telesmatic.Letter("Nun", "square determined face, masculine, dark", "Green blue"),
        "Daleth" to Telesmatic.Letter("Daleth", null, "Emerald green"), "Lamed" to Telesmatic.Letter("Lamed", "well proportioned, feminine", "Emerald green"),
        "Peh" to Telesmatic.Letter("Peh", "fierce, strong, resolute, feminine", "Scarlet"), "Vav" to Telesmatic.Letter("Vav", "steady, strong, heavy, clumsy, masculine", "Red orange"),
        "Aleph" to Telesmatic.Letter("Aleph", "spiritual, winged, epicene (rather male), thin", "Bright pale yellow"), "Yod" to Telesmatic.Letter("Yod", "white, delicate, feminine", "Green, yellowish"),
        "Heh" to Telesmatic.Letter("Heh", "fierce, strong, fiery, feminine", "Scarlet"), "Gimel" to Telesmatic.Letter("Gimel", "grey, beautiful yet changeful, feminine", "Blue"),
        "Beth" to Telesmatic.Letter("Beth", "active, slight, male", "Yellow"), "Resh" to Telesmatic.Letter("Resh", "proud, dominant, masculine", "Orange"))
    /** The book's worked example, Sandalphon (pp. 215-217): seven letters, head to feet; masculine predominates. */
    @Test fun sandalphon() {
        val im = Telesmatic.build(listOf("Samekh", "Nun", "Daleth", "Lamed", "Peh", "Vav", "Nun"), t)
        assertEquals(Telesmatic.BODY, im.parts.map { it.body }); assertEquals("masculine", im.sex); assertEquals(4.0, im.masculine, 0.0); assertEquals(2.0, im.feminine, 0.0)
        assertEquals("Blue", im.parts[0].colour); assertTrue(im.parts[2].attribute.startsWith("not in Mathers")); assertTrue(im.endings.isEmpty())
    }
    @Test fun endingsAndShortNames() {
        val gabriel = Telesmatic.build(listOf("Gimel", "Beth", "Resh", "Yod", "Aleph", "Lamed"), t)
        assertEquals("head", gabriel.parts.first().body); assertEquals("feet", gabriel.parts.last().body); assertTrue(gabriel.endings.single().contains("EL"))
        assertTrue(Telesmatic.build(listOf("Aleph", "Lamed", "Yod", "Heh"), t).endings.single().contains("YAH"))
        assertEquals("the whole figure", Telesmatic.build(listOf("Heh"), t).parts.single().body)
        for (n in 2..12) { val b = (0 until n).map { Telesmatic.body(it, n) }; assertEquals("head", b.first()); assertEquals("feet", b.last())
            assertEquals(b, b.sortedBy { Telesmatic.BODY.indexOf(it) }) }      // always head to feet in order
    }
}
