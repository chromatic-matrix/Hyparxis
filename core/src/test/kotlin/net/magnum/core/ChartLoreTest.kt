package net.magnum.core

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class ChartLoreTest {
    /** Lister's own chart (pdf 60-61): Sun 24° Libra is Wunjo, Moon 22° Virgo Kenaz, rising 14° Libra Gebo; 0° Cancer is Fehu; Gemini is Othala then Dagaz. */
    @Test fun runicWheel() {
        assertEquals("Wunjo", RunicWheel.rune(180.0 + 24).name); assertTrue(RunicWheel.rune(150.0 + 22).name.startsWith("Ken")); assertEquals("Gebo", RunicWheel.rune(180.0 + 14).name)
        assertEquals("Fehu", RunicWheel.rune(90.0).name); assertEquals("Fehu", RunicWheel.rune(105.0).name); assertEquals("Uruz", RunicWheel.rune(105.5).name)
        assertTrue(RunicWheel.rune(65.0).name.startsWith("Oth")); assertTrue(RunicWheel.rune(80.0).name.startsWith("Dag"))
    }
    /** Bailey's examples: Libra is Venus 5, Uranus 7, Saturn 3, ray 3; Capricorn Saturn, Saturn, Venus with rays 1, 3, 7. */
    @Test fun esotericRulers() {
        val l = EsotericRulers.of("Libra")!!; assertEquals(listOf("Venus", "Uranus", "Saturn"), listOf(l.orthodox, l.esoteric, l.hierarchical)); assertEquals(listOf(3), l.signRays)
        assertEquals(7, EsotericRulers.RAY[l.esoteric]); assertEquals(listOf(1, 3, 7), EsotericRulers.of("Capricorn")!!.signRays); assertEquals(12, EsotericRulers.TABLE.size)
    }
    /** Keyes's example: Sun Aries, Moon Leo, Ascendant Taurus give Fire 8 and Earth 4; a full chart totals 28. */
    @Test fun weights() {
        val w = ChartWeights.of(mapOf("Sun" to 5.0, "Moon" to 125.0, "Ascendant" to 35.0)); assertEquals(8, w.elements["Fire"]); assertEquals(4, w.elements["Earth"])
        val all = ChartWeights.of(ChartWeights.POINTS.keys.associateWith { 200.0 }); assertEquals(28, all.elements.values.sum()); assertEquals(28, all.modes["Cardinal"])
    }
    /** After 7 December 2026 the next station is the winter solstice, on 21 December 2026 (UTC), then Imbolc and the spring equinox of 2027. */
    @Test fun festivals() {
        val f = Festivals.upcoming(ZonedDateTime.of(2026, 12, 7, 12, 0, 0, 0, ZoneId.of("UTC")), 3)
        assertTrue(f[0].name.startsWith("Winter solstice")); assertEquals(21, f[0].at.withZoneSameInstant(ZoneId.of("UTC")).dayOfMonth); assertEquals(12, f[0].at.monthValue)
        assertTrue(f[1].name.startsWith("Imbolc")); assertTrue(f[2].name.startsWith("Spring equinox")); assertEquals(2027, f[2].at.year)
    }
}
