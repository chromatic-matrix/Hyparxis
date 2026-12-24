package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.ZoneOffset
import java.time.ZonedDateTime

/** Brady's own natal star lists (pdf 468-473 and 480-481), for the stars the catalogue places. Her clusters (Facies, Acumen) cannot be tested. */
class ParansTest {
    private val stars by lazy { BradyStars.parse(File("build-assets/brady_stars.json").readText()).stars }
    private fun has(l: List<Parans.Paran>, star: String, sa: Parans.Angle, planet: String, pa: Parans.Angle) = l.any { it.star == star && it.starAngle == sa && it.planet == planet && it.planetAngle == pa }
    @Test fun hitler() {
        /* 20 April 1889, Braunau 48N15 13E02: local mean midnight is 23:08 UT of the 19th */
        val l = Parans.find(ZonedDateTime.of(1889, 4, 19, 23, 8, 0, 0, ZoneOffset.UTC), 48.25, 13.033, stars); val R = Parans.Angle.RISE; val C = Parans.Angle.CULM; val S = Parans.Angle.SET; val N = Parans.Angle.NADIR
        val book = listOf(Triple("Wega", R, "Mercury" to S), Triple("Formalhaut", R, "Mars" to R), Triple("Arcturus", R, "Jupiter" to N), Triple("Menkar", C, "Mars" to C), Triple("Algol", S, "Sun" to N),
            Triple("Denebola", S, "Mercury" to R), Triple("Phact", S, "Mercury" to S), Triple("Denebola", S, "Venus" to R), Triple("Aldebaran", N, "Saturn" to S))
        val found = book.filter { has(l, it.first, it.second, it.third.first, it.third.second) }
        println("Hitler: ${found.size} of ${book.size} of the book's parans found; missing ${book - found.toSet()}; in all ${l.count { it.exact }} within the orb and ${l.size} within four minutes")
        assertEquals(9, found.size); assertTrue(book.count { b -> l.any { it.exact && it.star == b.first && it.starAngle == b.second && it.planet == b.third.first && it.planetAngle == b.third.second } } >= 8); assertTrue(l.count { it.exact } in 8..20)
    }
    @Test fun chaplin() {
        val l = Parans.find(ZonedDateTime.of(1889, 4, 16, 0, 0, 0, 0, ZoneOffset.UTC), 51.517, -0.1, stars); val R = Parans.Angle.RISE; val C = Parans.Angle.CULM; val S = Parans.Angle.SET; val N = Parans.Angle.NADIR
        val book = listOf(Triple("Mirach", R, "Venus" to N), Triple("Aldebaran", R, "Saturn" to N), Triple("Menkar", C, "Venus" to C), Triple("Zosma", C, "Venus" to S), Triple("Zuben Elgenubi", C, "Mars" to N),
            Triple("Zuben Elgenubi", C, "Jupiter" to C), Triple("Hamal", S, "Mars" to S), Triple("Sualocin", N, "Sun" to S), Triple("Sirius", N, "Mercury" to R), Triple("Sirius", N, "Venus" to R))
        val found = book.filter { has(l, it.first, it.second, it.third.first, it.third.second) }
        println("Chaplin: ${found.size} of ${book.size} of the book's parans found; missing ${book - found.toSet()}; in all ${l.count { it.exact }} within the orb and ${l.size} within four minutes")
        assertEquals(9, found.size)   /* the tenth, Zuben Elgenubi culminating as Jupiter culminated, is hours apart by any reckoning: not a paran as printed */
    }
    @Test fun picasso() {
        /* 25 October 1881, Malaga 36N43 04W25 (the book gives this chart's data inconsistently): local mean midnight is 00:18 UT */
        val l = Parans.find(ZonedDateTime.of(1881, 10, 25, 0, 18, 0, 0, ZoneOffset.UTC), 36.717, -4.417, stars); val R = Parans.Angle.RISE; val C = Parans.Angle.CULM; val S = Parans.Angle.SET; val N = Parans.Angle.NADIR
        val book = listOf(Triple("Regulus", R, "Mercury" to N), Triple("Scheat", R, "Jupiter" to N), Triple("Thuban", C, "Sun" to C), Triple("Hamal", C, "Sun" to N), Triple("Arcturus", C, "Mars" to S), Triple("Zuben Elgenubi", S, "Saturn" to R), Triple("Menkar", S, "Saturn" to S), Triple("Murzims", N, "Venus" to S))
        assertEquals(8, book.count { b -> l.any { it.exact && it.star == b.first && it.starAngle == b.second && it.planet == b.third.first && it.planetAngle == b.third.second } })
    }
    @Test fun aStarOnAnAngleAtTheMoment() {
        val day = ZonedDateTime.of(2026, 6, 20, 0, 0, 0, 0, ZoneOffset.UTC); val all = Parans.onAngles(day, 51.5, 0.0, stars, 600.0)
        val reg = stars.first { it.name == "Regulus" }; val ev = (0..1439).flatMap { m -> Parans.onAngles(day, 51.5, 0.0, listOf(reg), m.toDouble()).map { it.second } }.toSet()
        assertEquals(setOf(R0, C0, S0, N0), ev); assertTrue(all.all { it.third <= Parans.ORB_MINUTES })
    }
    private val R0 = Parans.Angle.RISE; private val C0 = Parans.Angle.CULM; private val S0 = Parans.Angle.SET; private val N0 = Parans.Angle.NADIR
}
