package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sqrt

class PlateGeometryTest {
    private val eps = 1e-9

    @Test fun polygonVerticesLieOnTheCircleAtEqualSteps() {
        for (n in 3..12) {
            val pts = PlateGeometry.polygon(n, 10.0, 20.0, 5.0)
            assertEquals(n, pts.size)
            pts.forEach { assertEquals(5.0, hypot(it.x - 10.0, it.y - 20.0), eps) }
            assertEquals(10.0, pts[0].x, eps); assertEquals(15.0, pts[0].y, eps)   // first point straight up
            val side = 2 * 5.0 * Math.sin(PI / n)
            for (i in 0 until n) { val a = pts[i]; val b = pts[(i + 1) % n]; assertEquals(side, hypot(a.x - b.x, a.y - b.y), 1e-9) }
        }
    }

    @Test fun starPolygonSteps() {
        assertTrue(PlateGeometry.starValid(7, 2)); assertTrue(PlateGeometry.starValid(7, 3)); assertTrue(PlateGeometry.starValid(5, 2))
        assertFalse(PlateGeometry.starValid(7, 1)); assertFalse(PlateGeometry.starValid(8, 4)); assertFalse(PlateGeometry.starValid(7, 4)); assertFalse(PlateGeometry.starValid(4, 2))
        assertEquals(listOf(listOf(0, 2, 4), listOf(1, 3, 5)), PlateGeometry.starLoops(6, 2))           // hexagram: two triangles
        assertEquals(listOf(listOf(0, 2, 4, 6, 1, 3, 5)), PlateGeometry.starLoops(7, 2))               // heptagram: one line
        assertEquals(listOf(listOf(0, 3, 6, 1, 4, 7, 2, 5)), PlateGeometry.starLoops(8, 3))
        assertEquals(2, PlateGeometry.starLoops(8, 2).size); assertEquals(1, PlateGeometry.starLoops(12, 5).size)
        // every armature the composer offers is a valid figure, and each star visits every point exactly once
        PlateSpec.ARMATURES.map { it.first }.filter { it.startsWith("star") }.forEach { id ->
            val (n, k) = id.removePrefix("star").split("_").map { it.toInt() }
            assertTrue(id, PlateGeometry.starValid(n, k)); assertEquals(id, (0 until n).toList(), PlateGeometry.starLoops(n, k).flatten().sorted())
        }
    }

    @Test fun circleFigures() {
        assertEquals(19, PlateGeometry.flowerCentres(0.0, 0.0, 1.0).size)
        assertEquals(7, PlateGeometry.seedCentres(0.0, 0.0, 1.0).size)
        val m = PlateGeometry.metatronCentres(0.0, 0.0, 1.0); assertEquals(13, m.size); assertEquals(78, PlateGeometry.allPairs(13).size)
        val v = PlateGeometry.vesicaCentres(0.0, 0.0, 2.0); assertEquals(2.0, v[1].x - v[0].x, eps)  // each centre on the other circle
        // golden pentagram series: the inner pentagon of a pentagram is R / phi^2
        assertEquals(1 / (PlateGeometry.PHI * PlateGeometry.PHI), PlateGeometry.pentagramInner(1.0), 1e-12)
        assertEquals(PlateGeometry.pentagramInner(1.0), PlateGeometry.pentagramSeries(1.0, 2)[1].first, 1e-12)
        // squared circle: equal areas
        val s = PlateGeometry.squareOfEqualArea(3.0); assertEquals(PI * 9, s * s, 1e-9)
    }

    @Test fun planetarySquaresSumToTheirConstants() {
        val expect = mapOf("Saturn" to 15, "Jupiter" to 34, "Mars" to 65, "Sun" to 111, "Venus" to 175, "Mercury" to 260, "Moon" to 369)
        expect.forEach { (planet, sum) ->
            val n = PlateGeometry.PLANET_ORDER.getValue(planet)
            assertEquals(planet, sum, PlateGeometry.magicConstant(n))
            val g = PlateGeometry.constructSquare(n)
            assertEquals(n, g.size)
            g.forEach { assertEquals(planet, sum, it.sum()) }
            for (c in 0 until n) assertEquals(planet, sum, (0 until n).sumOf { g[it][c] })
            assertEquals(planet, sum, (0 until n).sumOf { g[it][it] }); assertEquals(planet, sum, (0 until n).sumOf { g[it][n - 1 - it] })
            assertEquals((1..n * n).toList(), g.flatten().sorted())
            assertTrue(planet, PlateGeometry.isMagic(g))
        }
        // the square printed for Saturn (Lo Shu arrangement) passes; a swapped pair fails
        assertTrue(PlateGeometry.isMagic(listOf(listOf(4, 9, 2), listOf(3, 5, 7), listOf(8, 1, 6))))
        assertFalse(PlateGeometry.isMagic(listOf(listOf(9, 4, 2), listOf(3, 5, 7), listOf(8, 1, 6))))
    }

    @Test fun arcTextFitting() {
        val circ = 2 * PI * 100
        assertEquals(10.0, PlateGeometry.ringFit(5.0, circ, 10.0, 4.0)!!, eps)                 // short text: largest size
        val s = PlateGeometry.ringFit(200.0, circ, 10.0, 2.0)!!; assertEquals(circ * 0.96 / 200.0, s, eps)
        assertTrue(s * 200.0 <= circ * 0.96 + eps)                                               // never longer than the ring
        assertNull(PlateGeometry.ringFit(500.0, circ, 10.0, 2.0))                                // would need letters under the minimum
        assertEquals(2, PlateGeometry.wordsThatFit(listOf(3.0, 3.0, 3.0), 7.0))                  // whole words only
        assertEquals(1, PlateGeometry.wordsThatFit(listOf(30.0, 3.0), 7.0))                      // a ring is never left empty
        assertEquals(3, PlateGeometry.wordsThatFit(listOf(1.0, 1.0, 1.0), 7.0))
    }

    @Test fun specSurvivesItsCode() {
        val a = PlateSpec(portrait = true, frame = "serpent", armature = "metatron", centre = "kamea", planet = "Mercury", colour = "lapis", stroke = 1.7f, density = 4, small = true,
            rings = listOf(PlateRing("kjv", 91, 11), PlateRing("cont", 91, 11), PlateRing("he", 23, 2)))
        assertEquals(a, PlateSpec.decode(a.encode()))
        assertEquals(PlateSpec(), PlateSpec.decode("nonsense"))
        assertEquals("div3", PlateSpec.decode("a=div3;d=99").armature); assertEquals(6, PlateSpec.decode("d=99").density)
        // the new fields survive their code too
        val b = a.copy(micro = "figure", microAlgo = "spiral", microPsalm = 119, printW = 36.5f, printUnit = "cm", strict = true, sealMode = "latin",
            sealLatin = "Raphael", sealKey = "agiel", moment = 1798000000L, lineOnly = true, paper = "letter")
        assertEquals(b, PlateSpec.decode(b.encode()))
        assertEquals(108f, PlateSpec.decode("pw=500;pu=in").printW); assertEquals("Ra", PlateSpec.decode("sl=Ra;;ph").sealLatin)
    }

    @Test fun olderSavedCodesStillLoad() {
        // a code saved by the composer before micrography, seals, moments and PDFs existed
        val old = "p=0;f=knot;a=star8_3;c=kamea;pl=Venus;cw=lapis;s=1.2;d=3;sm=0;r0=kjv,91,1;r1=cont,91,1;r2=none,23,1"
        val s = PlateSpec.decode(old)
        assertEquals("knot", s.frame); assertEquals("star8_3", s.armature); assertEquals("Venus", s.planet); assertEquals(PlateRing("cont", 91, 1), s.rings[1])
        val d = PlateSpec()
        assertEquals(d.micro, s.micro); assertEquals(d.printW, s.printW); assertEquals(d.sealMode, s.sealMode); assertEquals(0L, s.moment); assertFalse(s.lineOnly); assertEquals("a4", s.paper)
        assertEquals(s, PlateSpec.decode(s.encode()))
    }
}
