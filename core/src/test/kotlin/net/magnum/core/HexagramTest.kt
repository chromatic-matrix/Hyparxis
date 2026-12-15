package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class HexagramTest {
    @Test fun invokingSaturnAsRegardieDescribes() {
        // pdf 504: first triangle from Saturn following the course of the Sun, second from the Moon
        assertEquals(listOf(listOf("Saturn", "Venus", "Mercury", "Saturn"), listOf("Moon", "Mars", "Jupiter", "Moon")), Hexagram.path("Saturn", true))
    }
    @Test fun moonStartsFromMoonThenSaturn() {
        val p = Hexagram.path("Moon", true); assertEquals("Moon", p[0][0]); assertEquals("Saturn", p[1][0])
    }
    @Test fun banishingSameStartsReversed() {
        for (pl in Hexagram.OPPOSITE.keys) {
            val inv = Hexagram.path(pl, true); val ban = Hexagram.path(pl, false)
            assertEquals(inv.map { it[0] }, ban.map { it[0] })
            inv.zip(ban).forEach { (a, b) -> assertEquals(a.reversed(), b) }
        }
    }
    @Test fun printedStartAngles() {
        // starting numbers as printed on pdf 506 (checked by eye): Mercury 1 lower left / 2 upper right; Mars 1 upper left / 2 lower right; Jupiter 1 upper right / 2 lower left
        assertEquals(listOf("Mercury", "Jupiter"), Hexagram.path("Mercury", true).map { it[0] })
        assertEquals(listOf("Mars", "Venus"), Hexagram.path("Mars", true).map { it[0] })
        assertEquals(listOf("Jupiter", "Mercury"), Hexagram.path("Jupiter", true).map { it[0] })
    }
    @Test fun eachTriangleIsOneOfTheTwo() {
        val up = setOf("Saturn", "Venus", "Mercury"); val down = setOf("Moon", "Mars", "Jupiter")
        Hexagram.OPPOSITE.keys.forEach { pl -> Hexagram.path(pl, true).forEach { t -> assertTrue(t.toSet() == up || t.toSet() == down) } }
        assertEquals(6, Hexagram.sun(true).size)
    }
}
