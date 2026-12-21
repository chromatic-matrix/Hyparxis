package net.magnum.core
import org.junit.Assert.*
import org.junit.Test

/** Greer, Earth Divination, Earth Magic (record DIV-0011): the worked chart of PDF pp. 76-81 and the reader's invariants. */
class EarthGeomancyTest {
    private val example = listOf(13, 10, 17, 15, 22, 9, 14, 13, 17, 11, 14, 18, 12, 16, 10, 19)
    private fun n(f: List<Int>) = EarthGeomancy.nameOf(f)

    @Test fun workedExampleOfTheRecord() {
        val c = Geomancy.cast(example)
        assertEquals(listOf("Puella", "Acquisitio", "Fortuna Minor", "Tristitia"), c.mothers.map(::n))
        assertEquals(listOf("Amissio", "Conjunctio", "Laetitia", "Puer"), c.daughters.map(::n))
        assertEquals(listOf("Cauda Draconis", "Puer", "Fortuna Minor", "Acquisitio"), c.nieces.map(::n))
        assertEquals("Fortuna Major", n(c.rightWitness)); assertEquals("Carcer", n(c.leftWitness)); assertEquals("Amissio", n(c.judge))
        assertTrue(EarthGeomancy.judgeValid(c))
        // Way of the Points (the record's computation): Judge -> Left Witness -> Niece 3 -> Daughter 1 Amissio
        val way = EarthGeomancy.wayOfPoints(c)
        assertEquals(1, way.size)
        assertEquals(listOf("Judge", "Left Witness", "Niece 3", "Daughter 1"), way[0].map { it.label })
        assertEquals("Amissio", n(way[0].last().fig))
        // houses 1-12 as the record lists them (p. 95)
        assertEquals(listOf("Puella", "Acquisitio", "Fortuna Minor", "Tristitia", "Amissio", "Conjunctio", "Laetitia", "Puer", "Cauda Draconis", "Puer",
            "Fortuna Minor", "Acquisitio"), c.houses.map(::n))
    }

    @Test fun addingExamplesOfTheRecord() {
        val r = EarthGeomancy.ROWS
        assertEquals("Caput Draconis", n(Geomancy.add(r.getValue("Conjunctio"), r.getValue("Tristitia"))))
        assertEquals("Tristitia", n(Geomancy.add(r.getValue("Caput Draconis"), r.getValue("Conjunctio"))))
        assertEquals("Fortuna Major", n(Geomancy.add(r.getValue("Conjunctio"), r.getValue("Acquisitio"))))
    }

    @Test fun judgeParityAndWayOverRandomCasts() {
        val rnd = java.util.Random(11)
        repeat(5000) {
            val c = Geomancy.cast(List(16) { 1 + rnd.nextInt(30) })
            assertEquals(0, Geomancy.points(c.judge) % 2)
            assertTrue(n(c.judge) in setOf("Amissio", "Populus", "Fortuna Major", "Conjunctio", "Carcer", "Acquisitio", "Fortuna Minor", "Via"))
            val way = EarthGeomancy.wayOfPoints(c)
            if (c.judge[0] == 1) { assertEquals(1, way.size); assertTrue(way[0].last().label.startsWith("Mother") || way[0].last().label.startsWith("Daughter")) }
            way.forEach { p -> assertTrue(p.all { it.fig[0] == c.judge[0] }) }
            val (_, ph) = EarthGeomancy.projection(c); assertTrue(ph in 1..12)
        }
    }

    @Test fun mothersEnteredAsFiguresGiveTheSameChart() {
        val c = Geomancy.cast(example)
        assertEquals(c, EarthGeomancy.fromMothers(c.mothers))
        assertEquals(example, EarthGeomancy.parseCounts(example.joinToString(" ")))
        assertNull(EarthGeomancy.parseCounts("1 2 3"))
    }

    @Test fun figureToAddSolvesTheAdvancedSigilMethod() {
        for (s in EarthGeomancy.ROWS.values) for (d in EarthGeomancy.ROWS.values) assertEquals(d, Geomancy.add(s, EarthGeomancy.figureToAdd(s, d)))
    }

    @Test fun houseDistances() {
        assertEquals(1, EarthGeomancy.distance(12, 1)); assertEquals(4, EarthGeomancy.distance(1, 5)); assertEquals(6, EarthGeomancy.distance(4, 10))
        assertTrue(EarthGeomancy.adjacent(1, 12)); assertFalse(EarthGeomancy.adjacent(1, 3))
    }

    @Test fun sixteenDistinctFigures() { assertEquals(16, EarthGeomancy.ROWS.values.toSet().size) }

    /** With the generated asset present (build-assets, private): every reading line cites a rule with a page, for every house and many casts. */
    @Test fun readerCitesEveryLine() {
        val f = java.io.File("build-assets/geomancy_earth.json"); if (!f.exists()) return
        val d = EarthGeomancy.parse(f.readText())!!
        assertEquals(16, d.figs.size); assertEquals(EarthGeomancy.ROWS.keys.toList(), d.figs.map { it.name })
        d.figs.forEach { assertEquals(it.name, EarthGeomancy.ROWS.getValue(it.name), it.rows) }
        assertEquals(44, d.sigils.size)
        val rnd = java.util.Random(3)
        repeat(300) { val c = Geomancy.cast(List(16) { 1 + rnd.nextInt(20) })
            for (q in 2..12) EarthGeomancy.read(c, q, d).forEach { l -> assertTrue(l.rule, l.page.isNotBlank()) }
            for (k in listOf("lost", "news", "dream", "weather", "treasure", "travel")) EarthGeomancy.special(k, c, d).forEach { assertTrue(it.rule, it.page.isNotBlank()) }
            EarthGeomancy.timing(c, 1 + rnd.nextInt(12), d) }
    }
}
