package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

/** 1.24: the nineteen Calls with word lookup, the mansion practice of al-Kattani, and two elections for gain. */
class BookRules124Test {
    private val utc = ZoneId.of("UTC"); private val eng = AstroEngine(Place("Greenwich", 51.4769, 0.0, utc)); private val now = ZonedDateTime.of(2026, 12, 23, 20, 0, 0, 0, utc)

    @Test fun theCalls() { val d = AngelicWords.parse(File("build-assets/angelic_words.json").readText()); assertEquals(57, d.calls.size); listOf("E", "L", "V").forEach { b -> assertEquals((1..19).toList(), d.calls.filter { it.book == b }.map { it.n }) }
        val c1 = d.call("L", 1)!!; assertEquals("Ol", c1.tokens.first()); assertEquals(-1, c1.aethyrAt); assertTrue(c1.english.startsWith("I reign over you")); assertTrue(d.call("V", 1)!!.english.contains("saith"))
        listOf("E", "L", "V").forEach { b -> val c = d.call(b, 19)!!; assertTrue(c.aethyrAt >= 0); assertEquals("lil", AngelicWords.key(c.tokens[c.aethyrAt])) }
        val e1 = d.call("E", 1)!!; assertEquals(e1.tokens.size, e1.under.size); assertEquals("Ol", e1.tokens[0]); assertEquals("I", e1.under[0]); assertTrue(e1.prose.startsWith("I reign over you")); assertTrue(c1.under.isEmpty()); assertEquals(c1.english, c1.prose)
        val iadE = d.lookup("Iad", "L").first(); assertEquals("E", iadE.book); assertTrue(iadE.said.startsWith("yad")); assertEquals(1, d.words.count { it.book == "E" && AngelicWords.key(it.word) == "iad" })   // Leitch first, and a word said one way is listed once
        assertEquals(30, d.aethyrs.size); assertEquals("Lil", d.aethyrs.first().name); assertEquals("Tex", d.aethyrs.last().name); assertEquals("Zax", d.aethyrs[9].name)
        val od = d.lookup("od", "V"); assertTrue(od.isNotEmpty()); val order = od.map { it.book }.distinct(); assertEquals(order.sortedBy { listOf("E", "V", "L").indexOf(it) }, order); assertEquals(d.lookup("od", "L").map { it.book }.distinct().sortedBy { listOf("E", "L", "V").indexOf(it) }, d.lookup("od", "L").map { it.book }.distinct()); assertTrue(d.lookup("(LIL),", "L").isNotEmpty()); assertTrue(d.lookup("zzzzq", "L").isEmpty()); assertTrue(d.lookup("", "L").isEmpty())
        // most words of the first Call are headwords of its own edition's dictionary; the rest are joined or divided forms, which the screen says
        val found = c1.tokens.count { d.lookup(it, "L").isNotEmpty() }; assertTrue("found $found of ${c1.tokens.size}", found * 10 >= c1.tokens.size * 7) }
    @Test fun mansionPractice() { val d = MansionDhikr.parse(File("build-assets/mansion_dhikr.json").readText()); assertEquals(26, d.rows.size); assertNull(d.of(2)); assertNull(d.of(28)); assertEquals((listOf(1) + (3..27)).toList(), d.rows.map { it.mansion })
        val j = d.of(10)!!; assertTrue(j.name.contains("Jabhah")); assertTrue(j.verse.contains("36:5")); assertTrue(j.names.contains("Yā Baṣīr x310")); assertFalse(j.flagged)   // the record's own example
        assertEquals(listOf(3, 21, 26), d.rows.filter { it.flagged }.map { it.mansion }); assertTrue(d.of(3)!!.name.contains("Thurayy")); assertTrue(d.of(27)!!.name.contains("Muʾakhkhar")); assertTrue(d.rows.all { it.page == "658-671" && it.names.isNotBlank() }) }
    @Test fun gainAndBusiness() { val g = BookElections.gain(eng, now); assertTrue(g.size == 5 || g.size == 4); assertTrue(g.last().label.startsWith("Part of Fortune")); assertTrue(g.last().pass != false)   // the book's addition never fails the election
        val b = BookElections.business(eng, now); assertTrue(b.size >= 9); assertTrue(b.first().label == "The Ascendant fortunate"); assertTrue(b.all { it.detail.isNotBlank() })
        // the Part of Fortune: by day Ascendant + Moon - Sun, by night reversed
        val day = mapOf("Sun" to 40.0, "Moon" to 200.0); assertTrue(Hellenistic.isDay(100.0, 40.0)); assertEquals(260.0, BookElections.fortune(100.0, day), 1e-9); val night = mapOf("Sun" to 160.0, "Moon" to 200.0); assertFalse(Hellenistic.isDay(100.0, 160.0)); assertEquals(60.0, BookElections.fortune(100.0, night), 1e-9)   // a Sun of lower longitude than the Ascendant has risen
        // a Capricorn Ascendant has one lord for the 1st and 2nd: the aspect test must stand aside, not fail
        var z = now; var seen = false; repeat(72) { if (!seen && (KemetSky.rising(eng, z) / 30).toInt() == 9) { seen = true; val c = BookElections.gain(eng, z); assertEquals(4, c.size); assertNull(c.first().pass); assertTrue(c.first().detail.contains("Saturn rules both")) }; z = z.plusMinutes(20) }; assertTrue(seen)
        // the search joins neighbouring passes into one span and keeps to its limits
        val start = ZonedDateTime.of(2026, 12, 24, 0, 0, 0, 0, utc); val s = BookElections.spans(eng, start, 2) { _, t -> listOf(MoonRules.Check("x", t.hour == 3, ""), MoonRules.Check("no verdict", null, "")) }
        assertEquals(2, s.size); assertEquals(3, s[0].start.hour); assertEquals(4, s[0].end.hour); assertEquals(0, s[0].end.minute); assertEquals(25, s[1].start.dayOfMonth)
        assertEquals(1, BookElections.spans(eng, start, 2, most = 1) { _, t -> listOf(MoonRules.Check("x", t.hour == 3, "")) }.size)
        BookElections.spans(eng, now, 4) { e, t -> BookElections.gain(e, t) }.forEach { w -> val mid = w.start.plusMinutes(java.time.Duration.between(w.start, w.end).toMinutes() / 40 * 20); assertTrue(BookElections.gain(eng, mid).none { it.pass == false }) } }
    @org.junit.Test fun foundationMarriageAndFirstRing() { val eng = AstroEngine(); val z = java.time.ZonedDateTime.of(2026, 12, 23, 12, 0, 0, 0, java.time.ZoneId.of("UTC"))
        val f = BookElections.foundation(eng, z); org.junit.Assert.assertEquals(2, f.size); org.junit.Assert.assertTrue(f.all { it.pass != null && it.page == "53" })
        val m = BookElections.marriage(eng, z); org.junit.Assert.assertEquals(3, m.size); org.junit.Assert.assertTrue(m[0].detail.startsWith("Venus in "))
        /* a found time must pass the very test it was found by */
        BookElections.spans(eng, z, days = 60, most = 2) { e, x -> BookElections.foundation(e, x) }.forEach { sp -> org.junit.Assert.assertTrue(BookElections.foundation(eng, sp.start).all { it.pass == true }); org.junit.Assert.assertTrue(sp.end.isAfter(sp.start)) }
        val r = BookElections.firstRing(eng, z, 3); org.junit.Assert.assertEquals(3, r.size)
        r.forEach { org.junit.Assert.assertEquals(java.time.DayOfWeek.WEDNESDAY, it.make.start.dayOfWeek.let { d -> if (it.make.start.toLocalDate() == it.make.end.toLocalDate()) d else d }); org.junit.Assert.assertEquals("Moon", it.make.ruler); org.junit.Assert.assertEquals(2, it.make.index); org.junit.Assert.assertEquals(2, it.friday.index); org.junit.Assert.assertEquals("Venus", eng.planetaryHours(it.friday.start.toLocalDate())[0].ruler) } }
}
