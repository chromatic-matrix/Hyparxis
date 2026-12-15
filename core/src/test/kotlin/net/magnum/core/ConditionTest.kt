package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/**
 * Against Demetra George's two worked charts (Ancient Astrology vol. 1): Chart I, Jacqueline Kennedy Onassis, 28 July 1929 2:30 pm EDT,
 * Southampton NY (ASC 17 Scorpio 58); Chart II, Pablo Picasso, 25 October 1881 11:15 pm LMT, Malaga (ASC 5 Leo 38). Expected values are
 * her tables on pp. 138, 140, 302, 312-313, 324-325 and 370. Public birth data printed in the book.
 */
class ConditionTest {
    private val eng = AstroEngine(Place("test", 0.0, 0.0, ZoneId.of("UTC")))
    private val onassis = ZonedDateTime.of(1929, 7, 28, 14, 30, 0, 0, ZoneOffset.ofHours(-4))
    private val picasso = ZonedDateTime.of(1881, 10, 25, 23, 15, 0, 0, ZoneOffset.ofTotalSeconds(-(4.42 * 240).toInt()))
    private val one by lazy { Condition.chart(eng, onassis, 227 + 58 / 60.0) }
    private val two by lazy { Condition.chart(eng, picasso, 125 + 38 / 60.0) }
    private fun Condition.Chart.r(p: String) = rows.first { it.planet == p }
    private fun yn(b: Boolean?) = when (b) { true -> "Yes"; false -> "No"; null -> "n/a" }

    @Test fun ascendantsFromTheEngineAgreeWithTheBook() {
        val a1 = Angles.ascMc(eng, onassis, 40.884, -72.389).first; val a2 = Angles.ascMc(eng, picasso, 36.72, -4.42).first
        assertEquals(227.97, a1, 0.5); assertEquals(125.63, a2, 0.5)
    }
    @Test fun sectTablesPages138And140() {
        assertTrue(one.day); assertFalse(two.day)
        // planet to (sect, same, hemisphere, sign, phase) as printed
        val t1 = mapOf("Sun" to "Day Same n/a Yes n/a", "Jupiter" to "Day Same Yes Yes Yes", "Saturn" to "Day Same No Yes No", "Mercury" to "Day Same Yes Yes n/a",
            "Moon" to "Night Contrary Yes No No", "Venus" to "Night Contrary No No No", "Mars" to "Night Contrary No Yes Yes")
        val t2 = mapOf("Sun" to "Day Contrary n/a No n/a", "Jupiter" to "Day Contrary No No Yes", "Saturn" to "Day Contrary No No Yes", "Mercury" to "Night Same No Yes n/a",
            "Moon" to "Night Same No No No", "Venus" to "Night Same No No No", "Mars" to "Night Same Yes Yes No")
        for ((c, t) in listOf(one to t1, two to t2)) for ((p, want) in t) { val r = c.r(p)
            assertEquals("$p (${if (c.day) "Chart I" else "Chart II"})", want, "${r.sect.replaceFirstChar { it.uppercase() }} ${if (r.sameAsChart) "Same" else "Contrary"} ${yn(r.rejoiceHemisphere)} ${yn(r.rejoiceSign)} ${yn(r.rejoicePhase)}") }
        assertEquals("benefic of the sect", one.r("Jupiter").role); assertEquals("malefic contrary to the sect", one.r("Mars").role); assertEquals("benefic of the sect", two.r("Venus").role)
    }
    @Test fun phaseAndVisibilityPages312To325() {
        val p1 = mapOf("Jupiter" to "morning star", "Saturn" to "acronychal", "Mercury" to "lying hidden", "Venus" to "morning star", "Mars" to "evening star")
        val p2 = mapOf("Jupiter" to "acronychal", "Saturn" to "acronychal", "Mercury" to "evening star", "Venus" to "morning star", "Mars" to "morning star")
        p1.forEach { (p, w) -> assertEquals("Chart I $p", w, one.r(p).phase) }; p2.forEach { (p, w) -> assertEquals("Chart II $p", w, two.r(p).phase) }
        assertTrue(one.r("Mercury").visibility!!.contains("combust")); listOf("Jupiter", "Saturn", "Venus", "Mars").forEach { assertEquals("Chart I $it", "visible", one.r(it).visibility) }
        assertTrue(two.r("Saturn").visibility!!.startsWith("invisible at the opposition")); listOf("Jupiter", "Mercury", "Venus", "Mars").forEach { assertEquals("Chart II $it", "visible", two.r(it).visibility) }
    }
    @Test fun speedDirectionAndStationPage302() {
        assertFalse(one.r("Jupiter").retrograde); assertTrue(one.r("Saturn").retrograde); assertTrue(two.r("Jupiter").retrograde); assertTrue(two.r("Saturn").retrograde)
        listOf("Mercury", "Venus", "Mars").forEach { assertFalse(one.r(it).retrograde); assertFalse(two.r(it).retrograde) }
        // faster or slower than Table 20, where the book's word is not "average"
        assertTrue(one.r("Jupiter").swift); assertTrue(one.r("Mercury").swift); assertTrue(one.r("Mars").swift); assertFalse(one.r("Saturn").swift)
        assertFalse(two.r("Jupiter").swift); assertFalse(two.r("Saturn").swift); assertFalse(two.r("Mercury").swift); assertFalse(two.r("Mars").swift)
        assertEquals("Chart I Venus is 'average'", 1.0, one.r("Venus").ratio, 0.2)
        // The book prints "Rx on 10/29": the first noon ephemeris day showing Mercury retrograde. The station itself fell at about 00:00 UT on 28 October
        // (Swiss Ephemeris 2.10: daily motion +0.0008° at 28 Oct 0h UT, -0.069° at 12h), which is the evening of 27 October in Malaga's local mean time.
        val st = two.r("Mercury").station!!; assertEquals(LocalDate.of(1881, 10, 27), st.date); assertEquals("stations retrograde", st.turning)
        listOf("Jupiter", "Saturn", "Venus", "Mars").forEach { assertNull("Chart II $it", two.r(it).station) }; listOf("Jupiter", "Saturn", "Mercury", "Venus", "Mars").forEach { assertNull("Chart I $it", one.r(it).station) }
    }
    @Test fun phasisWithinSevenDaysPages324And325() {
        assertEquals("heliacal evening setting", two.r("Mercury").phasis!!.kind)
        listOf("Jupiter", "Saturn", "Venus", "Mars").forEach { assertNull("Chart II $it", two.r(it).phasis) }
        listOf("Jupiter", "Saturn", "Venus", "Mars").forEach { assertNull("Chart I $it", one.r(it).phasis) }
    }
    @Test fun moonPhasePage370() {
        assertEquals(260.0, one.moonElongation, 2.0); assertEquals("Disseminating", one.moonPhase8)
        assertEquals(36.0, two.moonElongation, 2.0); assertEquals("New", two.moonPhase8)
    }
}
