package net.magnum.core
import org.junit.Assert.*
import org.junit.Test

class RuneStavesTest {
    @Test fun tableIsComplete() {
        val t = RuneStaves.TABLE
        assertEquals(24, t.size); assertEquals((1..24).toList(), t.map { it.n })
        assertEquals(24, t.map { it.name }.toSet().size); assertEquals(24, t.map { it.cp }.toSet().size)
        assertTrue(t.all { it.segs.isNotEmpty() })
    }
    /** Each stroke drawing carries the code point of the same rune the app's Futhark list (checked against the Unicode names) gives. */
    @Test fun codePointsAgreeWithTheFutharkList() {
        RuneStaves.TABLE.zip(Runes.FUTHARK).forEach { (s, r) -> assertEquals(r.name, r.glyph, s.glyph) }
    }
    @Test fun kellysNumberExample() {   // ansuz, wunjo, isa, elhaz, sowilo: 54 and five staves (the record's computation, pp. 96-97, 108)
        val p = listOf("ansuz", "wunjo", "isa", "elhaz", "sowilo").map { RuneStaves.byName(it)!! }
        assertEquals(54 to 5, RuneStaves.numberSum(p))
    }
    @Test fun bindKeepsEveryStave() {
        val parts = listOf("ansuz", "wunjo", "elhaz").map { RuneStaves.Part(RuneStaves.byName(it)!!) }
        val all = RuneStaves.bind(parts)
        parts.forEach { p -> RuneStaves.place(p).forEach { s -> assertTrue(all.any { a -> (Math.abs(a.x1 - s.x1) + Math.abs(a.y1 - s.y1) + Math.abs(a.x2 - s.x2) + Math.abs(a.y2 - s.y2) < 1e-4) ||
            (Math.abs(a.x1 - s.x2) + Math.abs(a.y1 - s.y2) + Math.abs(a.x2 - s.x1) + Math.abs(a.y2 - s.y1) < 1e-4) }) } }
        assertNull(RuneStaves.readsAs(RuneStaves.Part(RuneStaves.byName("isa")!!, mirror = true, turn = true)))
        assertNotNull(RuneStaves.byName("naudhiz")); assertNotNull(RuneStaves.byName("othala"))
    }
    @Test fun helmGeometry() {
        assertEquals(4, RuneStaves.helm(4, RuneStaves.byName("elhaz"), null, 0).size)
        val h8 = RuneStaves.helm(8, null, null, 1, shortDiagonals = true)
        assertEquals(listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f), h8.map { it.angleDeg })
        assertEquals(0.7f, h8[1].length); assertEquals(1f, h8[2].length)
        assertTrue(RuneStaves.helmSegments(h8).isNotEmpty())
        assertEquals(listOf(6, 2, 12, 2), RuneStaves.songCycle(6).map { it.seconds })
    }
}
