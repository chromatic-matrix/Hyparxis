package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import net.magnum.core.Houses.System as S

/** Reference cusps: Swiss Ephemeris 2.10.03 (pyswisseph houses_ex), 1 Jan 2000 12:00 UT; ARMC and true obliquity 23.437677° as it reports them. Public data, no personal chart. */
class HousesTest {
    private val EPS = 23.43767671605485
    private class Place(val name: String, val lat: Double, val armc: Double, val ref: Map<Houses.System, List<Double>>)
    private val places = listOf(
        Place("Greenwich", 51.4779, 280.45707, mapOf(
            S.REGIOMONTANUS to listOf(24.26619, 67.75422, 86.53324, 99.61109, 114.42261, 142.24369, 204.26619, 247.75422, 266.53324, 279.61109, 294.42261, 322.24369),
            S.PLACIDUS to listOf(24.26619, 61.1424, 82.02081, 99.61109, 119.06191, 147.70066, 204.26619, 241.1424, 262.02081, 279.61109, 299.06191, 327.70066),
            S.PORPHYRY to listOf(24.26619, 49.38116, 74.49612, 99.61109, 134.49612, 169.38116, 204.26619, 229.38116, 254.49612, 279.61109, 314.49612, 349.38116),
            S.CAMPANUS to listOf(24.26619, 77.20526, 91.18834, 99.61109, 108.72946, 127.33901, 204.26619, 257.20526, 271.18834, 279.61109, 288.72946, 307.33901),
            S.EQUAL to List(12) { (24.26619 + 30 * it) % 360 }, S.WHOLE to List(12) { 30.0 * it })),
        Place("Cairo", 30.0444, 311.69277, mapOf(
            S.REGIOMONTANUS to listOf(55.62163, 84.64662, 107.08466, 129.25738, 157.43826, 196.1638, 235.62163, 264.64662, 287.08466, 309.25738, 337.43826, 16.1638),
            S.PLACIDUS to listOf(55.62163, 81.97019, 105.04985, 129.25738, 158.42298, 195.21739, 235.62163, 261.97019, 285.04985, 309.25738, 338.42298, 15.21739),
            S.PORPHYRY to listOf(55.62163, 80.16688, 104.71213, 129.25738, 164.71213, 200.16688, 235.62163, 260.16688, 284.71213, 309.25738, 344.71213, 20.16688),
            S.CAMPANUS to listOf(55.62163, 87.63505, 109.53236, 129.25738, 153.68391, 190.96971, 235.62163, 267.63505, 289.53236, 309.25738, 333.68391, 10.96971),
            S.WHOLE to List(12) { (30.0 + 30 * it) % 360 })),
        Place("Sydney", -33.8688, 71.66637, mapOf(
            S.REGIOMONTANUS to listOf(152.48891, 196.85743, 230.30047, 253.08919, 273.04211, 296.88511, 332.48891, 16.85743, 50.30047, 73.08919, 93.04211, 116.88511),
            S.PLACIDUS to listOf(152.48891, 195.67757, 228.13155, 253.08919, 275.56341, 299.97944, 332.48891, 15.67757, 48.13155, 73.08919, 95.56341, 119.97944),
            S.PORPHYRY to listOf(152.48891, 186.02234, 219.55576, 253.08919, 279.55576, 306.02234, 332.48891, 6.02234, 39.55576, 73.08919, 99.55576, 126.02234),
            S.CAMPANUS to listOf(152.48891, 203.23779, 234.09329, 253.08919, 270.04846, 292.47975, 332.48891, 23.23779, 54.09329, 73.08919, 90.04846, 112.47975),
            S.WHOLE to List(12) { (150.0 + 30 * it) % 360 })))

    private fun diff(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)

    @Test fun cuspsAgreeWithSwissEphemeris() {
        var checked = 0
        for (p in places) for ((sys, ref) in p.ref) {
            val got = Houses.cusps(sys, p.armc, EPS, p.lat); assertNotNull("${p.name} $sys", got)
            for (i in 0 until 12) { assertTrue("${p.name} $sys house ${i + 1}: ${got!![i]} against ${ref[i]}", diff(got[i], ref[i]) < 0.001); checked++ }
        }
        assertEquals(16 * 12, checked)
    }

    @Test fun cuspsRunInOrderAndOppositeHousesFaceEachOther() {
        for (lat in listOf(-60.0, -33.0, 0.0, 26.6, 45.0, 60.0)) for (armc in 0 until 360 step 7) for (sys in S.entries) {
            val c = Houses.cusps(sys, armc.toDouble(), EPS, lat) ?: throw AssertionError("$sys undefined at $lat")
            var total = 0.0; for (i in 0 until 12) { val span = ((c[(i + 1) % 12] - c[i]) % 360 + 360) % 360; assertTrue("$sys lat $lat armc $armc house ${i + 1} spans $span", span > 0 && span < 180); total += span }
            assertEquals("$sys lat $lat armc $armc", 360.0, total, 1e-6)
            for (i in 0 until 6) assertTrue(diff(c[i] + 180, c[i + 6]) < 1e-6)
            if (sys != S.WHOLE) assertTrue(diff(c[0], Houses.asc(armc.toDouble(), EPS, lat).let { a -> if (((a - Houses.mc(armc.toDouble(), EPS)) % 360 + 360) % 360 > 180) a + 180 else a }) < 1e-6)
            if (sys !in listOf(S.WHOLE, S.EQUAL)) assertTrue(diff(c[9], Houses.mc(armc.toDouble(), EPS)) < 1e-6)
            for (i in 0 until 12) assertEquals(i + 1, Houses.houseOf(c[i] + 0.01, c))
        }
    }

    @Test fun placidusIsTheThirdOfEachSemiArcAndPolarLatitudesAreRefused() {
        // the definition, tested directly: the 11th cusp's distance from the meridian in right ascension is a third of its own diurnal semi-arc
        val lat = 40.0; val armc = 123.0; val c = Houses.cusps(S.PLACIDUS, armc, EPS, lat)!!
        fun raDec(lon: Double): Pair<Double, Double> { val l = Math.toRadians(lon); val e = Math.toRadians(EPS)
            return Math.toDegrees(Math.atan2(Math.sin(l) * Math.cos(e), Math.cos(l))) to Math.toDegrees(Math.asin(Math.sin(e) * Math.sin(l))) }
        val (ra, dec) = raDec(c[10]); val dsa = Math.toDegrees(Math.acos(-Math.tan(Math.toRadians(lat)) * Math.tan(Math.toRadians(dec))))
        assertEquals(dsa / 3, ((ra - armc) % 360 + 360) % 360, 1e-6)
        assertNull(Houses.cusps(S.PLACIDUS, 100.0, EPS, 70.0)); assertNull(Houses.cusps(S.REGIOMONTANUS, 100.0, EPS, 80.0)); assertNotNull(Houses.cusps(S.WHOLE, 100.0, EPS, 80.0))
        for (p in places) { val (ramc, lat) = Houses.frameFromAngles(p.ref.getValue(S.REGIOMONTANUS)[0], p.ref.getValue(S.REGIOMONTANUS)[9], EPS)
            assertEquals(p.name, p.armc, ramc, 0.0005); assertEquals(p.name, p.lat, lat, 0.0005) }                 // the frame is recovered from the two angles alone
        assertEquals("5°01' Pis", Houses.fmt(335.02579)); assertEquals("0°00' Ari", Houses.fmt(360.0))
    }
}
