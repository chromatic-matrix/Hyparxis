package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.sqrt

class RoseCrossTest {
    private val P = RoseCross.Layout.PRINTED; private val F = RoseCross.Layout.FIRST
    @Test fun allTwentyTwoPetalsArePlaced() { for (l in RoseCross.Layout.values()) { val s = RoseCross.spots(l)
        assertEquals(22, s.size); assertEquals(Kamea.HEBREW.map { it.name }.toSet(), s.keys)
        assertEquals(-1.0, s.getValue("Heh").y, 1e-9); assertEquals(1.0, s.getValue("Lamed").y, 1e-9)     // Aries top, Libra bottom
        assertEquals(l.r2, s.getValue("Daleth").y, 1e-9); assertEquals(0.0, s.getValue("Daleth").x, 1e-9)   // Daleth over Libra
        assertEquals(-l.r3, s.getValue("Aleph").y, 1e-9)                                                    // air petal under the air arm
        assertTrue(s.getValue("Mem").x < 0 && s.getValue("Shin").x > 0) }
        assertEquals(P, RoseCross.layout); assertSame(RoseCross.spots(P), RoseCross.SPOTS) }
    /** Echols, Ritual, p. 172, read clockwise from the top: outer H, Q, TZ, O, S, N, L, Y, T, CH, Z, V; middle P, K, T, G, D, B, R; inner A, SH on the right, M on the left. */
    @Test fun thePrintedRose() { val s = RoseCross.spots(P)
        fun clockwiseFromTop(ring: Int) = s.values.filter { it.ring == ring }.sortedBy { (Math.toDegrees(Math.atan2(it.x, -it.y)) + 360.0) % 360.0 }.map { it.letter }
        assertEquals(listOf("Heh", "Qoph", "Tzaddi", "Ayin", "Samekh", "Nun", "Lamed", "Yod", "Teth", "Cheth", "Zayin", "Vav"), clockwiseFromTop(0))
        assertEquals(listOf("Kaph", "Tav", "Gimel", "Daleth", "Beth", "Resh", "Peh"), clockwiseFromTop(1))   // Peh sits just left of the upright, so a clockwise reading from 0 degrees meets Kaph first and Peh last
        assertEquals(listOf("Aleph", "Shin", "Mem"), clockwiseFromTop(2))
        assertEquals(-s.getValue("Peh").x, s.getValue("Kaph").x, 1e-9); assertEquals(s.getValue("Peh").y, s.getValue("Kaph").y, 1e-9); assertTrue(s.getValue("Peh").x < 0)   // P and K either side of the upright
        val f = RoseCross.spots(F); assertTrue(f.getValue("Vav").x > 0 && s.getValue("Vav").x < 0)   // the first drawing is the mirror
    }
    /** Corner points measured on four sigils printed in The 360 Angels of Power (pp. 429, 140, 203, 748), in pixels of the printed image. */
    private val measured = listOf(
        listOf("Teth", "Vav", "Aleph", "Lamed") to listOf(263.4 to 341.1, 279.3 to 283.0, 300.7 to 301.7, 300.7 to 362.3),
        listOf("Cheth", "Zayin", "Yod", "Aleph", "Lamed") to listOf(246.7 to 309.2, 253.7 to 287.7, 273.0 to 352.0, 298.3 to 293.7, 298.7 to 362.0),
        listOf("Beth", "Cheth", "Yod", "Aleph", "Lamed") to listOf(270.5 to 331.3, 250.7 to 313.7, 273.3 to 352.0, 298.3 to 291.3, 299.3 to 361.7),
        listOf("Teth", "Cheth", "Aleph", "Lamed") to listOf(257.9 to 330.7, 251.3 to 303.3, 302.3 to 282.7, 303.0 to 356.7))
    /** The gap, in pixels, left when the name's path on the rose is laid over the printed corners with the best single scale and shift. */
    private fun gap(l: RoseCross.Layout, name: List<String>, v: List<Pair<Double, Double>>): Double { val p = RoseCross.sigil(name, l).path; val n = p.size
        val mx = p.sumOf { it.x } / n; val my = p.sumOf { it.y } / n; val vx = v.sumOf { it.first } / n; val vy = v.sumOf { it.second } / n
        val s = p.indices.sumOf { (p[it].x - mx) * (v[it].first - vx) + (p[it].y - my) * (v[it].second - vy) } / p.sumOf { (it.x - mx) * (it.x - mx) + (it.y - my) * (it.y - my) }
        return sqrt(p.indices.sumOf { val dx = s * (p[it].x - mx) + vx - v[it].first; val dy = s * (p[it].y - my) + vy - v[it].second; dx * dx + dy * dy } / n) }
    @Test fun theBooksOwnSigilsComeOut() { measured.forEach { (name, v) -> val g = gap(P, name, v); assertTrue("$name on the printed rose: $g px", g < 2.5); assertTrue("$name on the mirror: ${gap(F, name, v)} px", gap(F, name, v) > 8.0) }
        /* the corrected sigil of Aries 27 (p. 95): its corners are Teth, Beth, Aleph, Lamed, and not the spelling of Libra 11 */
        val p95 = listOf(258.5 to 330.8, 276.0 to 326.0, 302.0 to 286.3, 303.0 to 356.0)
        assertTrue(gap(P, listOf("Teth", "Beth", "Aleph", "Lamed"), p95) < 2.5); assertTrue(gap(P, listOf("Teth", "Vav", "Aleph", "Lamed"), p95) > 15.0) }
    /** The book's example, Metatron (MTTRVN): start circle, a wave for the doubled Teth, an end bar. */
    @Test fun metatron() {
        val s = RoseCross.sigil(listOf("Mem", "Teth", "Teth", "Resh", "Vav", "Nun"))
        assertEquals("start circle", s.marks.first().kind); assertEquals("end bar", s.marks.last().kind)
        assertTrue(s.marks.any { it.kind.startsWith("wave") && it.letter == "Teth" }); assertEquals(6, s.path.size)
        assertEquals(4, RoseCross.sigil(listOf("Yod", "Daleth", "Yod", "Aleph", "Lamed"), onlyOnce = true).path.size)
    }
    /** Echols, Ritual, p. 171: "magick" runs M, A, G, the Y/I petal, the CH petal for C, the middle-ring K. */
    @Test fun echolsWord() { val l = RoseCross.latin("magick"); assertEquals(listOf("Mem", "Aleph", "Gimel", "Yod", "Cheth", "Kaph"), l.path); assertTrue(l.left.isEmpty())
        assertTrue(l.twoPetals.any { it.startsWith("A:") } && l.twoPetals.any { it.startsWith("K:") })
        assertEquals(listOf("Shin", "Ayin", "Teth"), RoseCross.latin("shot", mapOf("O" to "Ayin", "T" to "Teth")).path); assertEquals(listOf("Shin", "Ayin", "Tav"), RoseCross.latin("shot").path)
        assertEquals(listOf("Tav", "Aleph", "Vav"), RoseCross.latin("thaw").path)   /* TH is one petal; W is not on the rose and is read as U */
        assertEquals(listOf("Kaph", "Shin"), RoseCross.latin("x").path); assertEquals(22, RoseCross.LATIN.size) }
}
