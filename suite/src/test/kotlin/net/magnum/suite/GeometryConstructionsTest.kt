package net.magnum.suite

import net.magnum.suite.GeoPrim.Arc
import net.magnum.suite.GeoPrim.Circ
import net.magnum.suite.GeoPrim.Poly
import net.magnum.suite.GeoPrim.Seg
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class GeometryConstructionsTest {
    private val g = GeometryConstructions
    private val eps = 1e-9
    private fun build(id: String, v: Map<String, String> = emptyMap()) = g.build(id, v) ?: error("not drawn: $id")
    private fun step(id: String, i: Int, v: Map<String, String> = emptyMap()) = build(id, v).steps[i].prims

    @Test fun catalogueMatchesTheDataAndTheForensicRating() {
        assertEquals(59, g.all.size)
        assertEquals(59, g.all.map { it.id }.toSet().size)
        assertEquals(31, g.all.count { it.rating == "yes" }); assertEquals(25, g.all.count { it.rating == "partly" }); assertEquals(3, g.all.count { it.rating == "no" })
        // exactly the 31 records rated "yes" are drawn
        assertEquals(g.all.filter { it.rating == "yes" }.map { it.id }.toSet(), g.drawnIds.toSet())
        assertTrue(g.all.none { it.steps.isEmpty() || it.name.isBlank() })
    }

    @Test fun everyDrawnFigureBuildsAtItsDefaultsWithFiniteGeometryAndValidStepRefs() {
        for (c in g.all.filter { g.isDrawn(it.id) }) {
            val b = g.build(c)!!
            assertTrue(c.id, b.steps.isNotEmpty())
            b.steps.forEach { assertTrue("${c.id} ref ${it.ref}", it.ref in c.steps.indices) }
            assertTrue(c.id, b.allPrims().isNotEmpty())
            b.allPrims().flatMap { it.extent() }.forEach { assertTrue(c.id, it.x.isFinite() && it.y.isFinite()) }
        }
    }

    @Test fun equilateralTriangleHasThreeEqualSides() {
        val tri = step("equilateral_euclid_i1", 3, mapOf("side" to "2.5")).filterIsInstance<Poly>().single().pts
        assertEquals(3, tri.size)
        for (i in 0..2) assertEquals(2.5, tri[i].dist(tri[(i + 1) % 3]), eps)
    }

    @Test fun vesicaHeightOverWidthIsRootThree() {
        val arcs = step("vesica_piscis", 2).filterIsInstance<Arc>()
        assertEquals(2, arcs.size)
        val ends = arcs.flatMap { listOf(it.start(), it.end()) }
        val height = ends.maxOf { it.y } - ends.minOf { it.y }
        val width = 2.0 - 1.0   // 2r - d with r = d = 1
        assertEquals(sqrt(3.0), height / width, 1e-9)
        // arcs of the two circles meet at the lens tips
        assertEquals(0.0, arcs[0].start().dist(arcs[1].end()), 1e-9); assertEquals(0.0, arcs[0].end().dist(arcs[1].start()), 1e-9)
    }

    @Test fun pointedArchArcsMeetAtTheApex() {
        val arcs = step("two_centre_pointed_arch", 2, mapOf("span" to "2", "centre_offset_ratio" to "0.25")).filterIsInstance<Arc>()
        val apexL = arcs[0].start(); val apexR = arcs[1].end()
        assertEquals(0.0, apexL.dist(apexR), 1e-9)
        assertEquals(sqrt(1.5 * 1.5 - 0.5 * 0.5), apexL.y, 1e-9)
        assertEquals(-1.0, arcs[0].end().x, 1e-9); assertEquals(1.0, arcs[1].start().x, 1e-9)
    }

    @Test fun seedOfLifeHasSevenCirclesAndOuterCirclesPassThroughTheCentre() {
        val circles = step("seed_of_life_7", 2).filterIsInstance<Circ>()
        assertEquals(7, circles.size)
        circles.filter { it.c.len() > eps }.forEach { assertEquals(it.r, it.c.len(), eps) }
        assertEquals(12, step("seed_of_life_7", 3).size)     // six lenses, two arcs each
    }

    @Test fun flowerOfLifeHasNineteenCirclesAtTwoRings() {
        assertEquals(19, step("flower_of_life_19", 1).filterIsInstance<Circ>().size)
        assertEquals(37, step("flower_of_life_19", 1, mapOf("rings" to "3")).filterIsInstance<Circ>().size)
    }

    @Test fun metatronAllPairsIs78() {
        assertEquals(78, step("fruit_metatron_modern", 1).filterIsInstance<Seg>().size)
        assertEquals(18, step("fruit_metatron_modern", 1, mapOf("join_rule" to "nearest_neighbours")).filterIsInstance<Seg>().size)
    }

    @Test fun hexagonSideEqualsRadius() {
        val hex = step("hexagon_division_6petal", 0, mapOf("radius" to "3")).filterIsInstance<Poly>().single().pts
        assertEquals(6, hex.size)
        for (i in 0..5) assertEquals(3.0, hex[i].dist(hex[(i + 1) % 6]), eps)
        // classic petals: arcs of radius r through the centre
        step("hexagon_division_6petal", 1, mapOf("radius" to "3")).filterIsInstance<Arc>().forEach { a ->
            assertEquals(3.0, a.r, eps); assertTrue(g.arcPoints(a, 60).any { it.len() < 0.2 }) }
    }

    @Test fun rosettePetalsCloseTipToBase() {
        val b = build("n_fold_rosette_petal_arcs")
        val arcs = (b.steps[1].prims + b.steps[2].prims).filterIsInstance<Arc>()
        assertEquals(24, arcs.size)
        arcs.chunked(2).forEach { (l, r) -> assertEquals(0.0, l.start().dist(r.start()), 1e-9); assertEquals(0.0, l.end().dist(r.end()), 1e-9); assertEquals(1.0, l.end().len(), 1e-9) }
    }

    @Test fun starPolygonComponentsFollowGcd() {
        val p83 = step("star_polygon_n_k", 1, mapOf("n" to "8", "k" to "3")).filterIsInstance<Poly>()
        assertEquals(1, p83.size); assertEquals(8, p83[0].pts.size)
        val p62 = step("star_polygon_n_k", 1, mapOf("n" to "6", "k" to "2")).filterIsInstance<Poly>()
        assertEquals(2, p62.size); p62.forEach { assertEquals(3, it.pts.size) }
        // pentagram point angle 36 degrees, inner pentagon present
        val inner = step("star_polygon_n_k", 3, mapOf("n" to "5", "k" to "2")).filterIsInstance<Poly>().single().pts
        assertEquals(5, inner.size)
        assertTrue(build("star_polygon_n_k", mapOf("n" to "5", "k" to "2")).steps[3].note.contains("Point angle 36°"))
    }

    @Test fun khatamOctagonRadius() {
        val oct = step("khatam_two_squares", 2).filterIsInstance<Poly>().first { it.pts.size == 8 }.pts
        oct.forEach { assertEquals(Math.cos(PI / 4) / Math.cos(PI / 8), it.len(), 1e-9) }
        assertEquals(16, step("khatam_two_squares", 2).filterIsInstance<Poly>().first { it.pts.size == 16 }.pts.size)
    }

    @Test fun pentagonAndDecagonFromTheGoldenSection() {
        val b = build("regular_pentagon_decagon", mapOf("radius" to "1"))
        val x = b.steps[0].prims.filterIsInstance<GeoPrim.Dot>().first { it.label == "X" }.p
        assertEquals(1 / g.PHI, x.len(), 1e-12)                                    // decagon side = R/phi
        val bx = b.steps[1].prims.filterIsInstance<Seg>().single()
        assertEquals(sqrt(10 - 2 * sqrt(5.0)) / 2, bx.a.dist(bx.b), 1e-12)          // pentagon side
        val pent = b.steps[2].prims.filterIsInstance<Poly>().first { it.pts.size == 5 && it.tone == 1 }.pts
        assertEquals(g.PHI, pent[0].dist(pent[2]) / pent[0].dist(pent[1]), 1e-12)   // diagonal / side = phi
    }

    @Test fun heptagonApproximationIsAboutPointTwoPercent() {
        val b = build("approx_heptagon_nonconstructible")
        val err = (sqrt(3.0) / 2 - 2 * sin(PI / 7)) / (2 * sin(PI / 7)) * 100
        assertTrue(abs(err) in 0.15..0.25)
        assertNotNull(b.approx); assertTrue(b.approx!!.contains("−0.201%") || b.approx!!.contains("-0.201%"))
    }

    @Test fun girihTilesCloseWithEqualEdgesAndAnglesInStepsOf36() {
        for ((name, ang) in g.GIRIH) {
            assertEquals(name, 0.0, g.closureGap(ang, 1.0), 1e-9)
            assertEquals(name, (ang.size - 2) * 180.0, ang.sum(), 1e-9)
            ang.forEach { assertEquals(name, 0.0, it % 36.0, 1e-9) }
            val t = g.polyFromAngles(ang, 1.0)
            for (i in t.indices) assertEquals(name, 1.0, t[i].dist(t[(i + 1) % t.size]), 1e-9)
        }
    }

    @Test fun hankinStarsSitOnTheSymmetryAxes() {
        for (n in listOf(4, 5, 6, 8, 10, 12)) {
            val poly = g.regular(n, 1.0, 0.0); val h = g.hankin(poly, 54.0)
            assertEquals(0, h.misses); assertEquals(n, h.stars.size)
            val r0 = h.stars[0].len(); h.stars.forEach { assertEquals(r0, it.len(), 1e-9) }
            // each star point lies on the ray from the centre through a vertex
            h.stars.forEach { s -> assertTrue(poly.any { v -> abs(g.cross(v, s)) < 1e-9 && g.dot(v, s) > 0 }) }
        }
        // every base tiling builds
        for (t in listOf("4.8.8", "6.6.6", "4.6.12", "3.12.12", "girih_decagonal")) assertTrue(t, g.tilingPatch(t, 1.0).isNotEmpty())
    }

    @Test fun tilingPatchesAreEdgeToEdgeWithoutOverlaps() {
        for (t in listOf("4.8.8", "6.6.6", "4.6.12", "3.12.12")) {
            val polys = g.tilingPatch(t, 1.0)
            polys.forEach { p -> for (i in p.indices) assertEquals(t, 1.0, p[i].dist(p[(i + 1) % p.size]), 1e-9) }
            // no polygon centre lies inside another polygon
            val centres = polys.map { p -> GeoPt(p.sumOf { it.x } / p.size, p.sumOf { it.y } / p.size) }
            for (i in polys.indices) for (j in polys.indices) if (i != j) assertFalse(t, g.inside(polys[j], centres[i]))
        }
    }

    @Test fun plaitStrandCountIsGcdAndAlternates() {
        for ((c, r) in listOf(2 to 2, 3 to 2, 4 to 6, 6 to 6, 5 to 3, 8 to 12)) {
            val k = g.knot(c, r)
            assertEquals("$c x $r", g.gcd(c, r), k.loops.size)
            assertEquals("$c x $r", 0, k.alternationFaults())
        }
    }

    @Test fun breaksKeepAlternationForEverySymmetry() {
        for (sym in listOf("none", "vertical", "horizontal", "both_mirrors", "half_turn", "four_way")) for (seed in 0..4) {
            val b = build("knotwork_breaks", mapOf("break_symmetry" to sym, "seed" to "$seed", "break_density" to "0.3"))
            assertTrue("$sym $seed", b.steps[2].note.contains("alternation faults: 0"))
        }
    }

    @Test fun archimedeanSpacingIsTwoPiB() {
        val note = build("archimedean_spiral", mapOf("b" to "0.5", "turns" to "3")).steps[1].note
        assertTrue(note, note.contains("= 2πb = ${g.f(PI)}")); assertTrue(note, note.startsWith("Spacing between turns along θ = 0: ${g.f(PI)} ="))
    }

    @Test fun logarithmicSpiralIsSelfSimilar() {
        val note = build("logarithmic_spiral").steps[2].note
        val dev = Regex("deviation ([0-9.eE+-]+)").find(note)!!.groupValues[1].toDouble()
        assertTrue(note, dev < 1e-9)
    }

    @Test fun fibonacciArcsFormAContinuousChain() {
        val (sq, arcs) = g.fibonacciArcs(12)
        assertEquals(listOf(1.0, 1.0, 2.0, 3.0, 5.0, 8.0, 13.0, 21.0, 34.0, 55.0, 89.0, 144.0), sq.map { it[0].dist(it[1]) })
        for (i in 0 until arcs.size - 1) assertEquals(0.0, arcs[i].end().dist(arcs[i + 1].start()), 1e-9)
    }

    @Test fun theodorusHypotenusesAndOverlap() {
        val q = g.theodorus(20, 1.0)
        q.forEachIndexed { i, p -> assertEquals(sqrt(i + 1.0), p.len(), 1e-9) }
        assertEquals(17, g.theodorusOverlap())
    }

    @Test fun phyllotaxisGoldenAngleMatchesTheData() {
        assertEquals(137.507764, 360 / (g.PHI * g.PHI), 1e-6)
        assertEquals(500, step("phyllotaxis_vogel", 0).size)
    }

    @Test fun goldenSectionAndRootRectangles() {
        val b = build("golden_section", mapOf("length" to "1"))
        val gp = b.steps[0].prims.filterIsInstance<GeoPrim.Dot>().first { it.label == "G" }.p
        assertEquals(1 / g.PHI, gp.x, 1e-12); assertEquals(g.PHI * g.PHI, g.PHI + 1, 1e-12)
        for ((root, w) in listOf("sqrt2" to sqrt(2.0), "sqrt3" to sqrt(3.0), "sqrt4" to 2.0, "sqrt5" to sqrt(5.0), "phi" to g.PHI)) {
            val rb = build("root_rectangles", mapOf("root" to root, "short_side" to "1"))
            val widths = rb.steps.take(2).flatMap { it.prims }.filterIsInstance<Poly>().filter { it.tone == 1 }.map { p -> p.pts.maxOf { it.x } }
            assertEquals(root, w, widths.last(), 1e-12)
        }
    }

    @Test fun platonicSolidsCountsAndEuler() {
        val want = mapOf("tetrahedron" to Triple(4, 6, 4), "cube" to Triple(8, 12, 6), "octahedron" to Triple(6, 12, 8), "dodecahedron" to Triple(20, 30, 12), "icosahedron" to Triple(12, 30, 20))
        for ((name, t) in want) {
            val s = g.solid(name); val f = g.faces(s)
            assertEquals(name, t.first, s.v.size); assertEquals(name, t.second, s.edges.size); assertEquals(name, t.third, f.size)
            assertEquals(name, 2, s.v.size - s.edges.size + f.size)
            f.forEach { assertTrue(name, it.size >= 3) }
            for (view in listOf("face", "edge", "vertex", "custom")) assertNotNull(g.build("platonic_projection", mapOf("solid" to name, "view" to view)))
        }
    }

    @Test fun fractalCounts() {
        val snow = step("fractal_koch_sierpinski", 1, mapOf("type" to "koch_snowflake", "depth" to "3")).filterIsInstance<Poly>().single()
        assertEquals(3 * 64, snow.pts.size)
        assertTrue(build("fractal_koch_sierpinski", mapOf("type" to "koch_snowflake", "depth" to "3")).steps[1].note.contains("192 segments"))
        assertEquals(2, build("girih_five_tiles").warnings.single().takeWhile { it != ' ' }.toInt())
        assertEquals(27, step("fractal_koch_sierpinski", 1, mapOf("type" to "sierpinski_triangle", "depth" to "3")).size)
        assertEquals(64, step("fractal_koch_sierpinski", 1, mapOf("type" to "sierpinski_carpet", "depth" to "2")).size)
        assertEquals(16, step("fractal_koch_sierpinski", 1, mapOf("type" to "cantor_dust", "depth" to "2")).size)
        assertEquals(1, build("fractal_koch_sierpinski", mapOf("type" to "sierpinski_carpet", "depth" to "9")).warnings.size)
    }

    @Test fun lSystemRewriting() {
        val (s, d) = g.lsystem("F", "F->F[+F]F[-F]F", 2)
        assertEquals(2, d); assertEquals(25, s.count { it == 'F' })
        assertEquals(625, step("l_system_botanical", 1).size)
    }

    @Test fun constructibleListMatchesTheData() {
        assertEquals(g.DATA_CONSTRUCTIBLE_TO_64, (3..64).filter { g.constructible(it) })
        assertFalse(g.constructible(7)); assertFalse(g.constructible(9)); assertTrue(g.constructible(17)); assertTrue(g.constructible(257))
    }

    @Test fun guillocheClosesForIntegerRadii() {
        val poly = step("guilloche_hypotrochoid", 0, mapOf("R_outer" to "5", "r_rolling" to "3", "turns" to "3")).filterIsInstance<Poly>().single()
        assertEquals(0.0, poly.pts.first().dist(poly.pts.last()), 1e-9)
    }

    @Test fun roundelAndGreekKeyAndNestedRosette() {
        assertEquals(48, step("byzantine_interlace_roundel", 1).filterIsInstance<Circ>().size)   // bead ring: 4n with n = 12
        val key = build("greek_key_meander")
        assertTrue(key.steps[2].note.contains("equal to the stroke"))
        assertEquals(1 + 6 * 6, key.steps[1].prims.filterIsInstance<Poly>().single().pts.size)
        assertEquals(4, Regex("(\\d+) of 4 levels").find(build("nested_rosette_recursion").steps[1].note)!!.groupValues[1].toInt())
    }
}
