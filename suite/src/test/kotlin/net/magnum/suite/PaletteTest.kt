package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test

class PaletteTest {
    private val items = listOf(PaletteItem("Lunar mansions", "the 28 stations", "Lunar mansions moon", "Go") {}, PaletteItem("Best Mars hours", "", "Mars hour elect", "Do") {},
        PaletteItem("Best Moon hours", "", "Moon hour elect", "Do") {})
    @Test fun ranks() {
        assertEquals("Best Mars hours", Palette.rank("mars hour", items).first().title)
        assertEquals("Lunar mansions", Palette.rank("mans", items).first().title)
        assertTrue(Palette.rank("venus", items).isEmpty()); assertTrue(Palette.rank(" ", items).isEmpty())
        assertEquals(2, Palette.rank("moon", items).size)
    }
}
