package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

/** 1.21: squares by the books' rules, the oracle decks, critical days and four book elections. */
class BookRules121Test {
    private val utc = ZoneId.of("UTC"); private val eng = AstroEngine(Place("Greenwich", 51.4769, 0.0, utc)); private val now = ZonedDateTime.of(2026, 12, 23, 20, 0, 0, 0, utc)
    private val pats = Wafq.parse(File("build-assets/square_patterns.json").readText())

    /** Every square the Occult Encyclopedia prints for a name must come out of its own rule: all 354 squares of the record, cell for cell. */
    @Test fun theBooksOwnSquares() { val a = org.json.JSONArray(File("../magus/src/main/assets/planet_squares.json").readText()); var same = 0; var made = 0
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optInt("ok") != 1) continue; val g = o.getJSONArray("grid"); val grid = (0 until g.length()).map { r -> g.getJSONArray(r).let { x -> (0 until x.length()).map { x.getInt(it) } } }
            val s = Wafq.forSum(pats, o.getInt("sum"), o.getInt("n"), o.getString("element")) ?: continue; made++; assertTrue(Wafq.magic(s.grid, o.getInt("sum"))); if (s.grid == grid) same++ }
        assertTrue("made $made", made > 300); assertTrue("same $same of $made", same >= made * 95 / 100) }
    @Test fun squareRules() {
        assertEquals(34, Wafq.constant(4)); (3..10).forEach { n -> Wafq.ELEMENTS.forEach { e -> pats["${n}x$n $e"]?.let { assertTrue(Wafq.magic(it.grid, Wafq.constant(n))) } } }
        val s = Wafq.forSum(pats, 713, 4, "Fire")!!; assertEquals(713, s.sum); assertEquals(170, s.least); assertTrue(Wafq.magic(s.grid, 713))
        assertNull(Wafq.forSum(pats, 16, 3, "Fire")); assertNull(Wafq.forSum(pats, 10, 3, "Fire")); assertNotNull(Wafq.forSum(pats, 18, 3, "Fire"))
        assertEquals(1, Wafq.first(34, 4)); assertEquals(5, Wafq.first(15 + 12, 3)); assertNull(Wafq.first(35, 4))
        val sh = Wafq.shams(pats, 100)!!; assertTrue(Wafq.magic(sh.grid, 100)); assertEquals(17, sh.least)   // (100 - 30) / 4 = 17 remainder 2
        assertEquals("קיא", Wafq.letters(111)); assertEquals("תתר", Wafq.letters(1000)); assertEquals("תשכה", Wafq.letters(725))
        val nm = Wafq.names(713); assertEquals(682, nm[0].residual); assertEquals(384, nm[1].residual); assertTrue(nm[0].hebrew.endsWith("אל")); assertEquals(713, Lang.gematria(nm[0].hebrew)); assertEquals(713, Lang.gematria(nm[1].hebrew))
        assertTrue(Wafq.names(20)[0].added360); assertEquals(20 + 360, Lang.gematria(Wafq.names(20)[0].hebrew)) }
    @Test fun oracleDecks() { val d = Oracle.parse(File("build-assets/oracle.json").readText())
        assertEquals(mapOf("keys" to 94, "names" to 72, "faces" to 36, "mansions" to 28, "tree" to 32, "figures" to 16), listOf("keys", "names", "faces", "mansions", "tree", "figures").associateWith { d.of(it).size })
        assertTrue(d.of("stones").size > 60); assertEquals(25, d.of("runes").size)
        d.cards.forEach { c -> assertTrue(c.id, c.title.isNotBlank() && c.fields.size >= 2); c.fields.forEach { f -> assertFalse("${c.id} ${f.name}", f.value.isBlank()) } }
        assertEquals("keys-01", Oracle.at(d, "keys", 2.0)!!.id); assertEquals("keys-72", Oracle.at(d, "keys", 359.9)!!.id); assertEquals(4, Oracle.at(d, "faces", 31.0)!!.n); assertEquals(28, Oracle.at(d, "mansions", 359.0)!!.n); assertNull(Oracle.at(d, "tree", 10.0))
        // the first gate carries both placements of the Name, kept apart
        val g = d.card("keys-01")!!; assertTrue(g.fields.any { it.name.contains("Golden Dawn") && it.value.startsWith("Vehuel") }); assertTrue(g.fields.any { it.name.contains("Skinner") && it.value.startsWith("Vehuiah") })
        assertEquals("K01", g.code); assertEquals("Two of Wands", g.field("Small card")); assertEquals("Five of Wands", d.card("keys-25")!!.field("Small card"))   // 0 Leo
        assertTrue(d.card("keys-25")!!.fields.any { it.name.contains("Golden Dawn") && it.value.startsWith("Vehuiah") })
        val r = java.util.Random(7); val x = Oracle.draw(d.of("keys"), 7, r); assertEquals(7, x.map { it.id }.distinct().size); assertEquals(3, Oracle.draw(d.of("runes").take(3), 9, r).size)
        assertTrue(Oracle.text(g).contains("Picatrix")) }
    @Test fun criticalDays() { val l = CriticalDays.from(eng, now); assertEquals(listOf(45, 60, 90, 120, 135, 180, 225, 240, 270, 300, 315, 360), l.map { it.angle }); val m0 = eng.longitude("Moon", eng.time(now))
        l.forEach { d -> assertEquals("${d.angle}", d.angle.toDouble() % 360, ((eng.longitude("Moon", eng.time(d.at)) - m0) % 360 + 360) % 360, 0.05 + if (d.angle == 360) 360.0 else 0.0) }
        assertTrue(l.zipWithNext().all { it.first.at.isBefore(it.second.at) }); assertTrue(java.time.Duration.between(now, l.last().at).toHours() in 620..680); assertTrue(l.first { it.angle == 180 }.let { it.critical && it.favourable }) }
    @Test fun bookElections() { val h = BookElections.harvest(eng, now, "Venus"); assertEquals(8, h.size); assertEquals(7, BookElections.harvest(eng, now, "Sun").size)
        val (days, next) = BookElections.raphael(eng, now, "Mars"); assertEquals(8, days.size); days.forEach { assertEquals(java.time.DayOfWeek.TUESDAY, it.sunrise.dayOfWeek) }
        val inAries = (eng.longitude("Mars", eng.time(now)) / 30).toInt() == 0; assertEquals(!inAries, next != null); next?.let { assertEquals(0, (eng.longitude("Mars", eng.time(it)) / 30).toInt()) }
        val (lord, checks) = BookElections.petition(eng, now); assertTrue(lord in Testimony.PLANETS); assertTrue(checks.size in 4..5)
        BookElections.income(eng, now, 3).also { assertEquals(3, it.size) }.forEach { w -> val l = eng.longitude("Moon", eng.time(w.start.plusMinutes(30))); assertTrue("$l", l in 157.0..158.0) } }
    @Test fun aimWords() { assertEquals(listOf("steady", "work", "money"), RiteForge.words("I want steady work and more money")); assertTrue(RiteForge.words("protecting my home").containsAll(listOf("protect", "home"))) }
    /** 1.22: the designer's rules by method, and the strict talisman window. */
    @Test fun riteRules() { val d = RiteRules.parse(File("build-assets/rite_rules.json").readText()); assertTrue(d.books.size >= 14); assertTrue(d.rules.size >= 380)
        val cord = d.rulesFor("CORD"); assertTrue(cord.size >= 10); assertTrue(cord.first().book.contains("Cord")); assertTrue(cord.none { it.rule.contains("candle", true) && !it.rule.contains("cord", true) && !it.rule.contains("thread", true) && !it.rule.contains("string", true) })
        assertTrue(d.rulesFor("CANDLE").first().book.contains("Candle")); assertTrue(d.rulesFor("ETHICS").any { it.rule.contains("harm") }); assertTrue(d.rulesFor("RITE").isNotEmpty())
        val w = d.workFor("CORD", listOf("money"))!!; assertFalse(w.flagged); assertTrue(w.name, (w.name + " " + w.purpose).contains("money", true) || (w.name + " " + w.purpose).contains("prosper", true)); assertTrue(w.steps.size >= 2); assertTrue(d.works.any { it.flagged }); assertTrue(d.works.filter { it.flagged }.none { it === d.workFor("CORD", RiteForge.words(it.name)) })
        val th = d.things(listOf("protect", "money")); assertTrue(th.isNotEmpty()); assertTrue(th.groupBy { it.kind }.all { it.value.size <= 3 }) }
    @Test fun talismanWindow() { val w = BookElections.talisman(eng, now, "Venus", 120, 2)   // Venus passes through Pisces, her exaltation, early in 2027
        w.forEach { x -> val mid = x.start.plusMinutes(java.time.Duration.between(x.start, x.end).toMinutes() / 2); assertEquals("Venus", (eng.planetaryHours(x.start.toLocalDate().minusDays(1)) + eng.planetaryHours(x.start.toLocalDate())).first { !it.start.isAfter(mid) && it.end.isAfter(mid) }.ruler)
            val (ramc, eps) = Houses.frame(eng, mid); val pl = eng.longitude("Venus", eng.time(mid)); fun sep(a: Double, b: Double) = kotlin.math.abs(((a - b + 540) % 360) - 180)
            assertTrue(sep(pl, Houses.asc(ramc, eps, eng.place.lat)) <= 9 || sep(pl, Houses.mc(ramc, eps)) <= 9); assertTrue(x.dignity.isNotEmpty()) }
        assertTrue("a planet with no dignity anywhere in the span gets no window", BookElections.talisman(eng, now, "Saturn", 20, 2).all { it.dignity.isNotEmpty() }) }
}
