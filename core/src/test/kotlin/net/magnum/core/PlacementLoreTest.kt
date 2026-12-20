package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** Key matching and disagreement marking for the book readings of extended placements. The chart and the statements are invented. */
class PlacementLoreTest {
    // An invented day chart: Ascendant 10° Leo, Sun 10° Taurus (10th place, above the horizon).
    private val asc = 130.0
    private val pos = mapOf("Sun" to 40.0, "Moon" to 200.0, "Mercury" to 25.0, "Venus" to 70.0, "Mars" to 95.0, "Jupiter" to 255.0, "Saturn" to 300.0)
    private val fortune = Hellenistic.fortune(asc, 40.0, 200.0, true)
    private val ps = PlacementLore.placements(pos, asc, age = 30, lots = listOf("Fortune" to fortune, "Foundation (Basis)" to 10.0))
    private fun keys() = ps.flatMap { it.keys }.toSet()

    private fun st(key: String, work: String, text: String, kind: String = "reading", context: String = "natal", facet: String = "", value: String = "", from: Int? = null, to: Int? = null) =
        PlacementLore.Statement(key, kind, context, "label", text, "paraphrase", "ID-$work", work, "Book $work", "Author $work", "12", "pdf", "12", "", facet, value, from, to)

    @Test fun planetKeys() {
        val k = keys()
        listOf("planet_sign:Mars:Cancer", "planet_house:Mars:12", "dignity:Mars:fall", "decan:Cancer:1", "bound_table:Cancer", "bound_of:Mars", "triplicity:Water",
            "planet_sign:Jupiter:Sagittarius", "dignity:Jupiter:domicile", "dignity:Venus:peregrine", "decan:Leo:2", "bound_of:Jupiter").forEach { assertTrue("missing $it", it in k) }
        val bound = ps.first { it.title == "Mars in the bound of Mars" }; assertEquals(5.0, bound.degreeInSign!!, 1e-9)
    }

    @Test fun sectKeys() {
        val jup = ps.first { it.title == "Jupiter and sect" }; assertTrue(jup.value.contains("benefic of the sect")); assertTrue("sect:role" in jup.keys)
        val mars = ps.first { it.title == "Mars and sect" }; assertTrue(mars.value.contains("malefic contrary to the sect"))
        val merc = ps.first { it.title == "Mercury and sect" }; assertTrue(merc.value.contains("day sect"))          // 25° Aries rises before the Sun at 10° Taurus
        assertTrue(ps.first { it.title == "Sect of the chart" }.value.startsWith("Day chart"))
        assertTrue("sect:light" in ps.first { it.title == "Sun and sect" }.keys)
    }

    @Test fun lotAndProfectionKeys() {
        assertEquals(290.0, fortune, 1e-9)                                                   // Asc + Moon - Sun by day: 20° Capricorn
        listOf("lot:Fortune", "lot_sign:Fortune:Capricorn", "lot_house:Fortune:6", "lot_lord:Fortune", "lot:Basis", "lot_sign:Basis:Aries", "lot_house:Basis:9").forEach { assertTrue("missing $it", it in keys()) }
        listOf("technique:profections", "house:7", "lord_of_year:Saturn").forEach { assertTrue("missing $it", it in keys()) }   // age 30: Leo + 6 = Aquarius, the 7th
        assertEquals("Basis", PlacementLore.lotKey("Foundation (Basis)")); assertEquals("Eros", PlacementLore.lotKey("Eros (Valens)"))
        assertEquals("Fortune", PlacementLore.lotKey("Part of Fortune")); assertEquals("Spirit", PlacementLore.lotKey("Lot of Spirit"))
    }

    @Test fun boundRowsMatchByDegree() {
        val p = ps.first { it.title == "Mars in the bound of Mars" }
        assertTrue(PlacementLore.matches(st("bound_table:Cancer", "A", "Mars", "table", facet = "bound lord · Egyptian", value = "Mars", from = 0, to = 7), p))
        assertFalse(PlacementLore.matches(st("bound_table:Cancer", "A", "Venus", "table", facet = "bound lord · Egyptian", value = "Venus", from = 7, to = 13), p))
        assertTrue(PlacementLore.matches(st("bound_table:Cancer", "B", "whole-sign row", "table"), p))
        assertFalse(PlacementLore.matches(st("bound_table:Leo", "A", "Jupiter", from = 0, to = 6), p))
    }

    @Test fun polarityWordCheck() {
        assertEquals(1, PlacementLore.polarity("good fortune and honour")); assertEquals(-1, PlacementLore.polarity("loss, illness and quarrels"))
        assertEquals(0, PlacementLore.polarity("good, but dangerous")); assertEquals(0, PlacementLore.polarity("a sign of the air"))
        assertEquals(-1, PlacementLore.polarity("not good")); assertEquals(1, PlacementLore.polarity("passes without harm"))
    }

    @Test fun opposingReadingsAreMarkedAcrossBooksOnly() {
        val k = "planet_sign:Mars:Cancer"
        val a1 = st(k, "A", "brings honour and success"); val a2 = st(k, "A", "brings trouble"); val b = st(k, "B", "brings loss and quarrels"); val c = st(k, "C", "good and bad by turns")
        val d = PlacementLore.disagreements(listOf(a1, a2, b, c))
        assertEquals(1, d.size); assertSame(a1, d[0].a); assertSame(b, d[0].b)
        assertEquals(1, PlacementLore.disagreements(listOf(a1, b, st(k, "A", "great honour"), st(k, "B", "ruin"))).size)   // once per pair of books
        assertTrue(PlacementLore.disagreements(listOf(a1, a2)).isEmpty())                     // one book is never set against itself
        assertTrue(PlacementLore.disagreements(listOf(a1, st("other:key", "B", "brings loss"))).isEmpty())   // different keys are not compared
    }

    @Test fun differentValuesForOneFactAreMarked() {
        val k = "decan:Aries:3"
        val x = st(k, "X", "Venus", "table", facet = "decan ruler", value = "Venus"); val y = st(k, "Y", "Jupiter", "table", facet = "decan ruler", value = "Jupiter")
        val z = st(k, "Z", "Venus", "table", facet = "decan ruler", value = "Venus"); val x2 = st(k, "X", "Jupiter (triplicity order)", "table", facet = "decan ruler", value = "Jupiter")
        val d = PlacementLore.disagreements(listOf(x, y, z))
        assertEquals(2, d.size); assertTrue(d.all { it.reason.contains("decan ruler") })        // X-Y and Y-Z; X and Z agree
        assertTrue(PlacementLore.disagreements(listOf(x, x2)).isEmpty())                         // two systems in one book: not a disagreement
        assertTrue(PlacementLore.disagreements(listOf(x, x2, y)).isEmpty())                      // X names Venus and Jupiter, Y names Jupiter: they share a value
        val w = st(k, "W", "Mars", "table", facet = "dignity", value = "domicile")
        assertTrue(PlacementLore.disagreements(listOf(x, w)).isEmpty())                          // different kinds of fact are not compared
    }

    @Test fun readGroupsByBookAndPicksOneDefinition() {
        val p = ps.first { it.title == "Mars in the 1st decan of Cancer" }
        val def1 = st("technique:decans", "G", "A third of a sign.", "definition"); val def2 = st("technique:decans", "H", "A decan is a ten-degree third of a sign with its own ruler.", "definition")
        val r1 = st("decan:Cancer:1", "G", "a reading"); val r2 = st("decan:Cancer:1", "H", "another reading"); val m = st("decan:Cancer:1", "H", "an image for a ring", context = "magic")
        val none = st("decan:Cancer:2", "H", "not this decan")
        val r = PlacementLore.read(p, listOf(def1, def2, r1, r2, m, none))
        assertSame(def1, r.definition)                                                            // shortest when no Hellenistic tag
        assertEquals(listOf("Book G", "Book H"), r.books.map { it.book }); assertEquals(listOf(m), r.magicAndElection)
        assertFalse(r.books.flatMap { it.statements }.contains(none))
        assertTrue(PlacementLore.read(ps.first { it.title == "Saturn in Aquarius" }, emptyList()).empty)
    }

    @Test fun planetNatureAndRisingSignKeys() {
        listOf("planet:Mars", "planet:Moon", "asc_sign:Leo").forEach { assertTrue("missing $it", it in keys()) }
    }

    @Test fun traditionGroupsAndFilter() {
        assertEquals("19th century", PlacementLore.traditionGroup("Hermetic Brotherhood of Luxor, 19th century"))
        assertEquals("Hellenistic", PlacementLore.traditionGroup("Hellenistic / modern"))
        assertEquals("Medieval", PlacementLore.traditionGroup("medieval"))
        assertEquals("Modern", PlacementLore.traditionGroup("modern"))
        assertEquals("Tradition not stated", PlacementLore.traditionGroup(""))
        val p = ps.first { it.title == "The nature of Mars" }
        val a = st("planet:Mars", "A", "Bold.").copy(tradition = "Hermetic Brotherhood of Luxor, 19th century")
        val b = st("planet:Mars", "B", "Hot.").copy(tradition = "Hellenistic")
        val c = st("planet:Mars", "C", "Rash.").copy(tradition = "modern")
        val r = PlacementLore.read(p, listOf(c, a, b))
        assertEquals(listOf("Hellenistic", "19th century", "Modern"), r.byTradition.map { it.first })   // ancient first, modern after
        val only = PlacementLore.read(p, listOf(c, a, b), setOf("Hellenistic"))
        assertEquals(listOf("B"), only.books.map { it.work })
    }
}
