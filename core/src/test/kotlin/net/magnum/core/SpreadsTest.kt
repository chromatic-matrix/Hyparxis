package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class SpreadsTest {
    @Test fun generalSpreadsAreWellFormed() {
        assertEquals(1, Spreads.ONE.size); assertEquals(3, Spreads.THREE.size); assertEquals(12, Spreads.HOUSES.size); assertEquals(10, Spreads.TREE.size)
        assertEquals("1 Kether", Spreads.TREE.positions.first().label); assertEquals("10 Malkuth", Spreads.TREE.positions.last().label)
        // the houses run anticlockwise from the 1st on the left: 1st left of centre, 10th at the top
        val h = Spreads.HOUSES.positions; assertTrue(h[0].x < 1f); assertTrue(h[9].y < h[3].y)
        listOf(Spreads.ONE, Spreads.THREE, Spreads.HOUSES, Spreads.TREE).forEach { s -> assertEquals(s.size, s.positions.map { it.x to it.y }.distinct().size) }
    }
    @Test fun sourceSpreadsNumberTheirCards() {
        val s = Spreads.SOURCE.first { it.riteId == "MR-GDQ-0418-04" }; val n = Spreads.numbered(s, 21)
        assertEquals(21, n.size); assertEquals("Card 21", n.positions.last().label); assertEquals("MR-GDQ-0418-04", n.riteId)
        assertEquals(Spreads.SOURCE.size, Spreads.SOURCE.map { it.riteId }.toSet().size)
    }
    @Test fun readingRoundTripsAndCompares() {
        val a = Spreads.Reading(1, "2026-12-04T09:00", Spreads.THREE, "Q?", Spreads.Method.PHYSICAL, "", listOf(Tarot.Drawn("The Star", false), Tarot.Drawn("Ace of Cups", true), Tarot.Drawn("Five of Swords", false)), "n")
        val back = Spreads.readingFrom(Spreads.readingJson(a))
        assertEquals(a.cards, back.cards); assertEquals(a.method, back.method); assertEquals(3, back.spread.size); assertEquals("Q?", back.question)
        val b = a.copy(id = 2, cards = listOf(Tarot.Drawn("The Star", true), Tarot.Drawn("King of Pentacles", false), Tarot.Drawn("The Moon", false)))
        val c = Spreads.compare(a, b)
        assertEquals(listOf("The Star"), c.shared); assertEquals(1, c.a.majors); assertEquals(2, c.b.majors); assertEquals(1, c.b.suits["Pentacles"]); assertEquals(1, c.a.reversed)
    }
    @Test fun decksParseFromText() {
        val d = Spreads.parseDeck(" Bird oracle ", "Raven — messages, memory\nOwl: wisdom\n\nHeron\tpatience\nWren\nRaven — duplicate", true)
        assertEquals("Bird oracle", d.name); assertEquals(listOf("Raven", "Owl", "Heron", "Wren"), d.cards.map { it.first })
        assertEquals("messages, memory", d.cards[0].second); assertEquals("patience", d.cards[2].second); assertEquals("", d.cards[3].second)
        val back = Spreads.deckFrom(Spreads.deckJson(d)); assertEquals(d, back)
        val r = Spreads.Reading(5, "t", Spreads.ONE, "", Spreads.Method.APP, "x", listOf(Tarot.Drawn("Owl", false)), deck = d.name)
        assertEquals("Bird oracle", Spreads.readingFrom(Spreads.readingJson(r)).deck)
    }
}
