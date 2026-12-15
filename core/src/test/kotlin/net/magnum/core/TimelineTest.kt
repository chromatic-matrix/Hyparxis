package net.magnum.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TimelineTest {
    @Test fun stationsAndIngressesOverAYear() {
        val from = ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC"))
        val ev = Timeline.planetEvents(AstroEngine(), from, 366)
        val merc = ev.filter { it.kind == "Station" && it.title.startsWith("Mercury") }
        // Mercury turns retrograde three times a year: three stations retrograde and three direct (give or take one at the edges)
        assertTrue(merc.toString(), merc.size in 5..7)
        assertTrue(merc.count { it.title.endsWith("retrograde") } in 2..4)
        // the Sun enters each of the twelve signs once in a year, never retrograde
        val sun = ev.filter { it.kind == "Ingress" && it.title.startsWith("Sun") }
        assertTrue(sun.toString(), sun.size == 12 && sun.none { it.title.contains("retrograde") })
        assertTrue(ev.none { it.kind == "Station" && it.title.startsWith("Sun") })
    }

    @Test fun moonIngressesAndVoids() {
        val from = ZonedDateTime.of(2026, 3, 1, 0, 0, 0, 0, ZoneId.of("UTC"))
        val ev = Timeline.moonEvents(AstroEngine(), from, 30)
        val ins = ev.filter { it.kind == "Moon" }
        assertTrue(ins.toString(), ins.size in 12..15)                     // the Moon changes sign every two and a half days
        assertTrue(ins.zipWithNext().all { (a, b) -> java.time.Duration.between(a.at, b.at).toHours() in 40..70 })
        assertTrue(ev.count { it.kind == "Void" } >= 10)
    }

    @Test fun transitsToSyntheticChart() {
        val from = ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC"))
        // synthetic natal point at 0 Aries: the Sun conjoins it once a year (about 20 March) and opposes it once (about 22 September)
        val ev = Timeline.transitEvents(AstroEngine(), from, 366, mapOf("Test point" to 0.0))
        val sunConj = ev.filter { it.title == "Sun conjunct natal Test point" }
        assertTrue(sunConj.toString(), sunConj.size == 1 && sunConj[0].at.monthValue == 3 && sunConj[0].at.dayOfMonth in 19..21)
        assertTrue(ev.count { it.title == "Sun opposite natal Test point" } == 1)
        assertTrue(ev.count { it.title == "Sun square natal Test point" } == 2)
    }
}
