package net.magnum.suite

import net.magnum.suite.PlateMicrography.Guard
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class PlateMicrographyTest {
    private val eps = 1e-9

    private fun regions(): List<Pair<String, PlateMicrography.Region>> = listOf(
        "disc" to PlateMicrography.Disc(0.12),
        "annulus" to PlateMicrography.Annulus(0.15, 0.22),
        "heptagram" to PlateMicrography.Shape(PlateMicrography.starOutline(7, 2, 0.25), 0.07),
        "hexagon" to PlateMicrography.Shape(PlateGeometry.polygon(6, 0.0, 0.0, 0.25), 0.05),
        "border" to PlateMicrography.Frame(0.45, 0.45, 0.405, 0.405))

    @Test fun clearanceSignsAndStarCorners() {
        val d = PlateMicrography.Disc(1.0); assertEquals(1.0, d.clearance(0.0, 0.0), eps); assertEquals(-1.0, d.clearance(2.0, 0.0), eps)
        val a = PlateMicrography.Annulus(1.0, 2.0); assertEquals(0.5, a.clearance(1.5, 0.0), eps); assertTrue(a.clearance(0.5, 0.0) < 0)
        val f = PlateMicrography.Frame(2.0, 2.0, 1.0, 1.0); assertEquals(0.5, f.clearance(1.5, 0.0), eps); assertTrue(f.clearance(0.0, 0.0) < 0); assertTrue(f.clearance(3.0, 0.0) < 0)
        // the pentagram's inner corners are at R / phi^2, as PlateGeometry has it
        val star = PlateMicrography.starOutline(5, 2, 1.0); assertEquals(10, star.size)
        assertEquals(PlateGeometry.pentagramInner(1.0), hypot(star[1].x, star[1].y), 1e-12)
        assertEquals(1.0 / Math.sqrt(3.0), hypot(PlateMicrography.starOutline(6, 2, 1.0)[1].x, PlateMicrography.starOutline(6, 2, 1.0)[1].y), 1e-12)
        val s = PlateMicrography.Shape(star, 0.1)
        assertTrue(s.clearance(0.0, -0.6) > 0)            // inside the upper point
        assertTrue(s.clearance(0.0, 0.0) < 0)             // the hole
        assertTrue(s.clearance(0.0, 0.9) < 0)             // between the lower points
        val r = PlateMicrography.Clipped(PlateMicrography.Disc(1.0), listOf(PlateMicrography.avoidCircle(0.5, 0.0, 0.2)))
        assertTrue(r.clearance(0.5, 0.0) < 0); assertTrue(r.clearance(-0.5, 0.0) > 0)
    }

    @Test fun everyLineStaysInsideItsRegion() {
        val size = 0.006
        for ((name, reg) in regions()) for (algo in listOf("rings", "spiral", "scan", "spokes")) {
            val tr = PlateMicrography.tracks(reg, algo, size)
            if (!PlateMicrography.supports(reg, algo)) { assertTrue("$name $algo", tr.isEmpty()); continue }
            assertTrue("$name $algo has lines", tr.isNotEmpty())
            tr.forEach { t -> t.pts.forEach { p -> assertTrue("$name $algo ${t.label}", reg.clearance(p.x, p.y) >= size * PlateMicrography.CLEAR - 1e-12) } }
        }
    }

    @Test fun ringsRunOutsideInAndSpiralShrinks() {
        val tr = PlateMicrography.tracks(PlateMicrography.Disc(0.1), "rings", 0.005)
        val radii = tr.map { hypot(it.pts[0].x, it.pts[0].y) }
        assertEquals(radii.sortedDescending(), radii)                                         // outermost first
        assertEquals(0.005 * PlateMicrography.LEADING, radii[0] - radii[1], 1e-9)               // one line apart
        assertTrue(tr[0].pts[0].y < 0 && kotlin.math.abs(tr[0].pts[0].x) < 1e-9)                // starts at the top
        assertTrue(tr[0].pts[1].x > 0)                                                          // runs clockwise
        val sp = PlateMicrography.tracks(PlateMicrography.Disc(0.1), "spiral", 0.005).single()
        val r = sp.pts.map { hypot(it.x, it.y) }; for (i in 1 until r.size) assertTrue(r[i] <= r[i - 1] + 1e-12)   // always inward
        val scan = PlateMicrography.tracks(PlateMicrography.Annulus(0.05, 0.1), "scan", 0.005)
        assertTrue(scan.any { it.label.contains("part 2") })                                    // a line broken by the hole reads left part, then right part
    }

    @Test fun wordsAreWholeInOrderAndNeverOverrun() {
        val tracks = listOf(PlateMicrography.Track(listOf(PlateGeometry.P(0.0, 0.0), PlateGeometry.P(10.0, 0.0)), "a"),
            PlateMicrography.Track(listOf(PlateGeometry.P(0.0, 1.0), PlateGeometry.P(10.0, 1.0)), "b"))
        val p = PlateMicrography.place(listOf(4.0, 4.0, 4.0, 4.0, 4.0), 1.0, tracks, 1.0)
        assertEquals(listOf(0, 1, 2, 3), p.map { it.word })                                     // the fifth does not fit: stops, nothing skipped
        assertEquals(listOf(0, 0, 1, 1), p.map { it.track })
        assertEquals(listOf(0.0, 5.0, 0.0, 5.0), p.map { it.at })
        p.forEach { assertTrue(it.at + it.width <= tracks[it.track].length + eps) }
        // a word longer than every line places nothing rather than cutting it
        assertTrue(PlateMicrography.place(listOf(20.0, 1.0), 1.0, tracks, 1.0).isEmpty())
    }

    @Test fun fitUsesTheLargestWholeSizeAndNeverGoesUnderTheFloor() {
        val reg = PlateMicrography.Disc(0.12)
        val short = List(40) { 3.0 }; val f = PlateMicrography.fit(reg, "rings", short, 0.5, 0.002, 0.02)
        assertTrue(f.whole); assertTrue(f.size >= 0.002 && f.size <= 0.02)
        if (f.size < 0.02) assertFalse(PlateMicrography.fit(reg, "rings", short, 0.5, f.size * 1.02, f.size * 1.02).whole)
        val long = List(20000) { 3.0 }; val g = PlateMicrography.fit(reg, "rings", long, 0.5, 0.004, 0.02)
        assertFalse(g.whole); assertEquals(0.004, g.size, eps); assertTrue(g.placed.size in 1 until 20000)
        assertEquals((0 until g.placed.size).toList(), g.placed.map { it.word })                // a prefix of the text, in order
    }

    @Test fun transcriptListsExactlyWhatWasDrawn() {
        val words = PlateMicrography.words(listOf("The LORD is my shepherd; I shall not want.", "He maketh me to lie down"))
        assertEquals("shepherd;", words[4].first); assertEquals(2, words[9].second)
        val ws = words.map { it.first }
        val f = PlateMicrography.fit(PlateMicrography.Disc(0.12), "spiral", ws.map { it.length * 0.6 }, 0.3, 0.003, 0.02)
        val t = PlateMicrography.transcript(f, ws)
        assertEquals(ws.take(f.placed.size).joinToString(" "), t.joinToString(" ") { it.text })
        assertEquals(1, t.first().first)
    }

    @Test fun legibilityGuardThresholds() {
        assertEquals(Guard.Level.PASS, Guard.level(1.6)); assertEquals(Guard.Level.WARN, Guard.level(1.59)); assertEquals(Guard.Level.WARN, Guard.level(1.0))
        assertEquals(Guard.Level.BLOCK, Guard.level(0.99))
        val w = 8 * 25.4
        assertEquals(1.0, Guard.capMm(Guard.sizeFor(1.0, w), w), 1e-12)
        // the lab's own check: its densest micrography (15 px on a 2400 px plate) blocks at 8 inches and passes at 16
        assertEquals(Guard.Level.BLOCK, Guard.level(Guard.capMm(15.0 / 2400, 8 * 25.4)))
        assertEquals(Guard.Level.PASS, Guard.level(Guard.capMm(15.0 / 2400, 16 * 25.4)))
    }
}
