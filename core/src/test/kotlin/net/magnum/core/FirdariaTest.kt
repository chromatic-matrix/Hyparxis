package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class FirdariaTest {
    private val b = LocalDate.of(2000, 3, 1)      // a neutral test date, nobody's birthday in these files

    @Test fun theNineLengthsMakeSeventyFiveYearsInEveryOrder() {
        assertEquals(75, Firdaria.YEARS.values.sum())
        for (s in Firdaria.Sect.entries) { val o = Firdaria.order(s); assertEquals(9, o.toSet().size); assertEquals(75, o.sumOf { Firdaria.YEARS.getValue(it) }) }
        assertEquals("Sun", Firdaria.order(Firdaria.Sect.DAY).first()); assertEquals("Moon", Firdaria.order(Firdaria.Sect.NIGHT_NODES_LAST).first())
        assertEquals(listOf("Mars", "North Node", "South Node", "Sun"), Firdaria.order(Firdaria.Sect.NIGHT_NODES_AFTER_MARS).subList(3, 7))
        assertEquals(listOf("Mercury", "North Node", "South Node"), Firdaria.order(Firdaria.Sect.NIGHT_NODES_LAST).takeLast(3))
        // the planets always keep the Chaldean order; only the Nodes move
        for (s in Firdaria.Sect.entries) { val pl = Firdaria.order(s).filter { it in Firdaria.CHALDEAN }
            pl.zipWithNext().forEach { (a, c) -> assertEquals(Firdaria.CHALDEAN[(Firdaria.CHALDEAN.indexOf(a) + 1) % 7], c) } }
    }
    @Test fun dayBirthPeriodsFallOnAnniversaries() {
        val p = Firdaria.periods(b, Firdaria.Sect.DAY); assertEquals(9, p.size)
        assertEquals(listOf("Sun" to 2000, "Venus" to 2010, "Mercury" to 2018, "Moon" to 2031, "Saturn" to 2040, "Jupiter" to 2051, "Mars" to 2063, "North Node" to 2070, "South Node" to 2073), p.map { it.lord to it.start.year })
        p.forEach { assertEquals(3, it.start.monthValue); assertEquals(1, it.start.dayOfMonth) }; assertEquals(LocalDate.of(2075, 3, 1), p.last().end)
        p.zipWithNext().forEach { (a, c) -> assertEquals(a.end, c.start) }
    }
    @Test fun subPeriodsAreSevenEqualPartsStartingFromThePeriodsOwnLord() {
        val p = Firdaria.periods(b, Firdaria.Sect.DAY)
        assertEquals(listOf("Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars"), p[0].subs.map { it.lord })
        assertEquals(listOf("Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars", "Sun"), p[1].subs.map { it.lord })
        assertEquals(listOf("Mars", "Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter"), p[6].subs.map { it.lord })
        assertTrue(p[7].isNode && p[8].isNode); assertEquals(49, p.sumOf { it.subs.size })                 // seven planets, seven sub-periods each; the Nodes have none
        // Sun period 1 Mar 2000 to 1 Mar 2010 = 3652 days; a seventh is 521.71 days: 4 Aug 2001, 8 Jan 2003 ...
        assertEquals(3652, ChronoUnit.DAYS.between(p[0].start, p[0].end))
        assertEquals(listOf(LocalDate.of(2000, 3, 1), LocalDate.of(2001, 8, 4), LocalDate.of(2003, 1, 8), LocalDate.of(2004, 6, 13), LocalDate.of(2005, 11, 16), LocalDate.of(2007, 4, 22), LocalDate.of(2008, 9, 25)),
            p[0].subs.map { it.start })
        for (per in p) if (!per.isNode) { assertEquals(per.start, per.subs.first().start); assertEquals(per.end, per.subs.last().end)
            per.subs.zipWithNext().forEach { (a, c) -> assertEquals(a.end, c.start) }
            val len = per.subs.map { ChronoUnit.DAYS.between(it.start, it.end) }; assertTrue("${per.lord} $len", len.max() - len.min() <= 1) }
    }
    @Test fun theCycleBeginsAgainAtSeventyFive() {
        val p = Firdaria.periods(b, Firdaria.Sect.NIGHT_NODES_AFTER_MARS, b.plusYears(160))
        assertEquals("Moon", p[9].lord); assertEquals(2, p[9].cycle); assertEquals(b.plusYears(75), p[9].start); assertEquals(3, p.last().cycle)
    }
    @Test fun whatIsInForceOnADate() {
        val n = Firdaria.at(b, Firdaria.Sect.DAY, LocalDate.of(2026, 12, 2))!!           // age 26: Mercury period (2018-2031)
        assertEquals("Mercury", n.period.lord); assertEquals(13, n.period.years); assertEquals("Moon", n.nextPeriod!!.lord)
        assertTrue(!LocalDate.of(2026, 12, 2).isBefore(n.sub!!.start) && LocalDate.of(2026, 12, 2).isBefore(n.sub!!.end)); assertEquals(n.sub!!.end, n.nextSub!!.start)
        val node = Firdaria.at(b, Firdaria.Sect.DAY, LocalDate.of(2071, 1, 1))!!; assertEquals("North Node", node.period.lord); assertNull(node.sub)
        val last = Firdaria.at(b, Firdaria.Sect.DAY, LocalDate.of(2031, 2, 20))!!; assertEquals("Mercury", last.period.lord); assertEquals("Moon", last.nextSub!!.lord)   // last sub of Mercury: next is the Moon period's first
        assertNull(Firdaria.at(b, Firdaria.Sect.DAY, b.minusDays(1))); assertEquals("Sun", Firdaria.at(b, Firdaria.Sect.DAY, b)!!.sub!!.lord)
        assertEquals("Sun", Firdaria.at(b, Firdaria.Sect.DAY, b.plusYears(75))!!.period.lord)
    }
    @Test fun planetaryYearOfLife() {
        val b = java.time.LocalDate.of(2000, 3, 1)
        assertEquals(1 to "Sun", PlanetaryYear.at(b, b)); assertEquals(2 to "Venus", PlanetaryYear.at(b, b.plusYears(1))); assertEquals(8 to "Sun", PlanetaryYear.at(b, b.plusYears(7)))
        assertEquals(7 to "Mars", PlanetaryYear.at(b, b.plusYears(7).minusDays(1)))
    }
}
