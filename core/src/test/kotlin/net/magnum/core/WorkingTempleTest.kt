package net.magnum.core

import net.magnum.core.WorkingTemple.Dir
import net.magnum.core.WorkingTemple.Trace
import net.magnum.core.WorkingTemple.Tracer
import net.magnum.core.WorkingTemple.Turn
import net.magnum.core.WorkingTemple.Use
import net.magnum.core.WorkingTemple.Vibrate
import org.junit.Assert.*
import org.junit.Test

class WorkingTempleTest {
    @Test fun banishingEarthStartsLowerLeft() { val r = WorkingTemple.lesser(false); val t = r.acts.filterIsInstance<Trace>(); assertEquals(4, t.size); assertEquals(listOf("Earth", "Spirit", "Fire", "Air", "Water", "Earth"), t[0].path)
        assertEquals(listOf("Spirit", "Earth"), WorkingTemple.lesser(true).acts.filterIsInstance<Trace>()[0].path.take(2)) }
    @Test fun theRoundGoesRight() { val d = WorkingTemple.lesser(false).acts.filterIsInstance<Turn>().map { it.to }; assertEquals(listOf(Dir.EAST, Dir.SOUTH, Dir.WEST, Dir.NORTH, Dir.EAST), d); assertEquals(listOf("Yod-Heh-Vav-Heh", "Adonai", "Eheieh", "Agla"), WorkingTemple.lesser(false).acts.filterIsInstance<Vibrate>().map { it.word }) }
    @Test fun everyElementOpenedIsClosed() { val a = WorkingTemple.quarters().acts; val tr = a.filterIsInstance<Trace>(); assertEquals(8, tr.size); Dir.entries.forEachIndexed { i, d -> assertEquals(Pentagram.path(d.element, true), tr[i].path); assertEquals(Pentagram.path(d.element, false), tr[i + 4].path) } }
    @Test fun allRitesOpenAndClose() { WorkingTemple.RITES.forEach { r -> assertEquals("candle", (r.acts.first() as Use).thing); assertEquals("candle", (r.acts.last() as Use).thing); assertTrue(r.source.isNotBlank()); assertTrue(r.acts.all { it.say.isNotBlank() }) }; assertEquals(9, WorkingTemple.RITES.map { it.key }.toSet().size); assertEquals(15, WorkingTemple.pillar.acts.filterIsInstance<Vibrate>().size) }
    @Test fun tracerNeedsTheRightOrder() { val t = Tracer(Pentagram.path("Earth", false)); val (x1, y1) = t.at(1); assertFalse(t.feed(x1, y1)); for (i in 0..5) { val (x, y) = t.at(i); assertTrue(t.feed(x, y)) }; assertTrue(t.finished); assertFalse(t.feed(x1, y1)) }
}
