package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HeptameronCircleTest {
    private val t = HeptameronCircle.parse(File("build-assets/hept_circle.json").readText())

    /** The book's own example (p. 102, the engraved plate): the first hour of Sunday in spring. */
    @Test fun theBooksExampleCircle() {
        val c = HeptameronCircle.compose(t, "Sun", 1, 0)
        assertEquals("Yain", c.hourName); assertEquals("Michael", c.hourAngel); assertEquals(listOf("Michael", "Dardiel", "Huratapel"), c.dayAngels)
        assertEquals("Talvi", c.season.name); assertEquals(listOf("Caracasa", "Core", "Amatiel", "Commissoros"), c.season.angels)
        assertEquals("Spugliguel", c.season.headOfSign); assertEquals("Amadai", c.season.earth); assertEquals("Abraym" to "Agusita", c.season.sun to c.season.moon)
        assertEquals(listOf("Varcan", "Tus", "Andas", "Cynabal"), c.outer)
        listOf("Yain", "Michael", "Dardiel", "Huratapel", "Talvi", "Caracasa", "Commissoros", "Spugliguel", "Amadai", "Abraym", "Agusita", "Varcan", "Tus", "Andas", "Cynabal")
            .forEach { assertTrue("the book's example names $it", t.example.contains(it)) }
        assertEquals(listOf("Yain", "Michael", "(seal of Michael)", "Michael", "Dardiel", "Huratapel", "Talvi"), c.middle.take(7))
    }
    @Test fun nightHoursAndOtherDays() {
        val c = HeptameronCircle.compose(t, "Saturn", 13, 3)       // first hour of Saturday night, winter
        assertFalse(c.isDay); assertEquals(1, c.hourNumber); assertEquals("Beron", c.hourName); assertEquals("Raphael", c.hourAngel)   // Saturday night hour 1: Mercury, Raphael
        assertEquals("Farlas", c.season.name); assertEquals("Maymon", c.king); assertEquals("Saturday", c.dayName)
        assertEquals("Salam", HeptameronCircle.compose(t, "Moon", 24, 1).hourName)
        assertEquals("Gabriel", HeptameronCircle.compose(t, "Moon", 1, 1).hourAngel)
        // every hour's angel is the angel of the hour's planet in the Chaldean sequence from the day's planet
        val angel = mapOf("Saturn" to "Cassiel", "Jupiter" to "Sachiel", "Mars" to "Samael", "Sun" to "Michael", "Venus" to "Anael", "Mercury" to "Raphael", "Moon" to "Gabriel")
        val ch = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
        for (d in t.days) for (h in 1..24) assertEquals(angel.getValue(ch[(ch.indexOf(d.planet) + h - 1) % 7]), HeptameronCircle.compose(t, d.planet, h, 0).hourAngel)
    }
    @Test fun seasonRules() {
        val r = HeptameronCircle.SeasonRule.SUN_SIGN
        assertEquals(0, HeptameronCircle.seasonIndex(r, 0.0, 6)); assertEquals(0, HeptameronCircle.seasonIndex(r, 89.9, 6)); assertEquals(1, HeptameronCircle.seasonIndex(r, 90.0, 1))
        assertEquals(3, HeptameronCircle.seasonIndex(r, 359.0, 1)); assertEquals(3, HeptameronCircle.seasonIndex(r, -1.0, 1))
        val c = HeptameronCircle.SeasonRule.CALENDAR
        assertEquals(listOf(3, 3, 0, 0, 0, 1, 1, 1, 2, 2, 2, 3), (1..12).map { HeptameronCircle.seasonIndex(c, 0.0, it) })
    }
}
