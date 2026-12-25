package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class TemperamentTest {
    /** A chart counted by hand, step by step, from the book's rule (Avelar pdf 295-298). */
    @Test fun handCountedChart() {
        val lon = mapOf("Sun" to 130.0, "Moon" to 190.0, "Mercury" to 130.0, "Venus" to 100.0, "Mars" to 10.0, "Jupiter" to 40.0, "Saturn" to 280.0)
        val r = Temperament.of(lon, 5.0)
        assertEquals(16, r.entries.size); assertEquals(9, r.count("choleric")); assertEquals(3, r.count("sanguine")); assertEquals(2, r.count("phlegmatic")); assertEquals(2, r.count("melancholic"))
        assertEquals(12, r.hot); assertEquals(4, r.cold); assertEquals(5, r.moist); assertEquals(11, r.dry); assertEquals("choleric", r.order[0])
    }
    /** The book's two printed phase examples: Sun 16 Sagittarius with Moon 15 Aries is the second quarter, hot and dry (pdf 187-189). */
    @Test fun moonQuarterAsPrinted() { assertEquals(true to false, Temperament.ofPhase(15.0, 256.0)); assertEquals(true to true, Temperament.ofSeason(0)); assertEquals(false to true, Temperament.ofSeason(11)) }

    @Test fun hoursFromMidnightAfterWilson() {
        val eng = AstroEngine(); val d = LocalDate.of(2026, 12, 26); val usual = eng.planetaryHours(d)
        HourCount.fromMidnight = true
        try { val h = eng.planetaryHours(d); assertEquals(24, h.size); assertEquals(eng.dayRuler(d), h[0].ruler)
            assertEquals(usual[0].start, h[6].start); assertEquals(usual[11].end, h[17].end); assertTrue(h.subList(6, 18).all { it.isDay }); assertTrue(h.take(6).none { it.isDay })
            (1 until 24).forEach { assertEquals(h[it - 1].end, h[it].start) }; assertEquals(CHALDEAN[(CHALDEAN.indexOf(h[0].ruler) + 6) % 7], h[6].ruler)
        } finally { HourCount.fromMidnight = false }
        assertEquals(usual, eng.planetaryHours(d))
    }
    @Test fun riverAndNames() {
        val p = Provenance.parse(File("build-assets/provenance.json").readText()); assertEquals(87, p.timeline.size); assertEquals(53, p.borrowings.size)
        assertTrue(p.timeline.first().whenText.contains("BCE")); assertTrue(p.borrowings.any { it.weight == "rejected" }); assertTrue(p.borrowings.all { it.page.isNotBlank() })
        val n = org.json.JSONObject(File("build-assets/names72_variants.json").readText()).getJSONArray("angels"); assertEquals(72, n.length())
        assertFalse(File("build-assets/names72_variants.json").readText().contains("BAR-0007"))
        assertEquals(7, Ascent.MITHRAIC.size); assertTrue(Ascent.GATES.last().planetBy.contains("Campion"))
    }
}

class NakshatraTest {
    private val d = Nakshatra.parse(java.io.File("build-assets/nakshatra.json").readText())
    private fun lon(sign: Int, deg: Int, min: Int) = sign * 30 + deg + min / 60.0
    /** The book's own two worked charts (Dreyer pdf 62-63, 244-250). */
    @Test fun bookExamples() {
        assertEquals(27, d.list.size)
        // "Annemarie": tropical Moon 5 Taurus 6, ayanamsa 23 06 (the 1953 value) gives 12 Aries 00, Aswini, lord Kethu
        val a = d.sidereal(lon(1, 5, 6), d.krishnamurti(1953)); assertEquals(12.0, a, 0.001); assertEquals("Aswini", d.of(a).name); assertEquals("Kethu", d.of(a).lord)
        // "Barbara": tropical Moon 12 Pisces 14, ayanamsa 23 12 (1960) gives 19 Aquarius 2, Shatbisha, lord Rahu; balance 58/800 of 18 years, Rahu to 20 May 1961
        val b = d.sidereal(lon(11, 12, 14), d.krishnamurti(1960)); assertEquals(lon(10, 19, 2), b, 0.001); assertEquals("Rahu", d.of(b).lord)
        val p = d.periods(b, java.time.LocalDate.of(1960, 1, 30)); assertEquals("Rahu", p[0].lord); assertTrue(Math.abs(java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.of(1961, 5, 20), p[0].end)) <= 2)
        assertEquals(listOf("Rahu", "Jupiter", "Saturn", "Mercury", "Kethu", "Venus", "Sun", "Moon", "Mars"), p.map { it.lord })
        assertTrue(Math.abs(java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.of(1996, 5, 19), p[2].end)) <= 3)
        // the four systems at 1997, as printed
        assertEquals(23 + 43 / 60.0, d.krishnamurti(1997), 1e-9); assertEquals(24 + 42 / 60.0, d.ayanamsa(d.systems.first { it.name.startsWith("Fagan") }, 1997), 1e-9)
        assertEquals(22 + 22 / 60.0, d.raman(1997), 0.005); assertEquals(21 + 27 / 60.0 + 41 / 3600.0, d.raman(1932), 0.001); assertTrue(d.list.all { it.deity.isNotBlank() && it.symbol.isNotBlank() })
        assertTrue(d.krishnamurti(2026) > d.krishnamurti(2010) && d.krishnamurti(2026) - d.krishnamurti(2010) < 0.25)
    }
}

class VedicDayTest {
    private val d = Nakshatra.parse(java.io.File("build-assets/nakshatra.json").readText())
    /** Raman's printed examples (pdf 31, 126) and one cell of Dreyer's table 9.4 (pdf 251). */
    @Test fun booksExamples() {
        assertEquals(4, VedicDay.taraRemainder(5, 26))                      // birth Mrigasira, day Uttarabhadra: count 22, remainder 4, Kshema
        assertEquals(2, VedicDay.panchakaRemainder(13, 1, 9, 6))            // 17-9-1933 at sunrise: 29, remainder 2, fire
        val t = VedicDay.parse(java.io.File("build-assets/vedic_day.json").readText()); assertEquals("Kshema", t.tara.getValue(4).first); assertTrue(t.panchaka.getValue(2).second.contains("fire")); assertEquals(7, t.rahu.size)
        assertEquals(12 to 0, d.monthsDays("Venus", "Sun")); assertEquals(28 to 24, d.monthsDays("Jupiter", "Rahu")); assertEquals(4 to 27, d.monthsDays("Kethu", "Kethu"))
    }
    /** The same example reckoned from the sky: sunrise at Bangalore, 17 September 1933, should give tithi 13 of the dark half, star 9, Virgo rising, a Sunday. */
    @Test fun ramanSunriseFromTheSky() {
        val eng = AstroEngine(Place("Bangalore", 12.97, 77.59, java.time.ZoneId.of("Asia/Kolkata"))); val day = java.time.LocalDate.of(1933, 9, 17); val z = eng.sunEvent(day, true); val tm = eng.time(z); val ay = d.raman(1933)
        val sun = eng.longitude("Sun", tm); val moon = eng.longitude("Moon", tm); val (ti, dark) = VedicDay.tithi(sun, moon)
        assertEquals(13, ti); assertTrue(dark); assertEquals(9, VedicDay.star(moon - ay)); assertEquals(java.time.DayOfWeek.SUNDAY, day.dayOfWeek)
        assertEquals(6, ((d.sidereal(Angles.ascMc(eng, z).first, ay)) / 30).toInt() + 1)
    }
    @Test fun subPeriodsFillThePeriod() {
        val birth = java.time.LocalDate.of(1960, 1, 30); val p = d.periods(d.sidereal(342.0 + 14 / 60.0, d.krishnamurti(1960)), birth)
        val b = d.bhuktis(p[1], birth); assertEquals(9, b.size); assertEquals("Jupiter", b[0].lord); assertEquals(p[1].start, b[0].start); assertEquals(p[1].end, b.last().end)
        (1 until 9).forEach { assertEquals(b[it - 1].end, b[it].start) }
        val first = d.bhuktis(p[0], birth); assertEquals(birth, first[0].start); assertEquals(p[0].end, first.last().end); assertTrue(first.size < 9)
    }
    @Test fun sunStone() { val o = org.json.JSONObject(java.io.File("build-assets/sunstone.json").readText()); assertEquals(20, o.getJSONArray("signs").length()); assertEquals("Cipactli", o.getJSONArray("signs").getJSONObject(0).getString("name")); assertTrue(o.getJSONArray("ages").length() >= 5) }
}
