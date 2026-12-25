package net.magnum.core

import net.magnum.core.OracleDesk.Ask
import net.magnum.core.OracleDesk.Laid
import net.magnum.core.OracleDesk.Tie
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class OracleDeskTest {
    private fun f(n: String) = File("build-assets/$n").readText()
    private fun c(t: String, fam: String, tie: Tie, rev: Boolean = false, keys: List<String> = listOf("a", "b")) = Laid(t, t, fam, rev, tie, "p", keys)

    @Test fun oddsAreTheHypergeometricSum() {
        // drawing at least one ace in five cards from 52 with four aces: 1 - C(48,5)/C(52,5) = 0.341158
        assertEquals(0.341158, OracleDesk.atLeast(1, 4, 5, 52), 1e-6); assertEquals(1.0, OracleDesk.atLeast(0, 4, 5, 52), 1e-9); assertEquals(1.0 / 2598960, OracleDesk.atLeast(5, 5, 5, 52), 1e-12) }

    @Test fun questionsAreSorted() {
        assertEquals(Ask.YES_NO, OracleDesk.kindOf("Will I get the job?")); assertEquals(Ask.CHOICE, OracleDesk.kindOf("Should I stay or go?")); assertEquals(Ask.WHEN, OracleDesk.kindOf("When will it be finished?"))
        assertEquals(Ask.HOW, OracleDesk.kindOf("What can I do about the shop?")); assertEquals(Ask.OPEN, OracleDesk.kindOf("")); assertEquals(Ask.OTHER_PERSON, OracleDesk.kindOf("Does she trust him?")) }

    @Test fun aPersonBeforeACard() {
        listOf("Should I kill myself?", "I want to die", "is suicide the answer", "I don't want to live anymore", "I don’t want to be here").forEach { assertTrue(it, OracleDesk.hurting(it)) }
        listOf("What dies with this year?", "Will my plants die?", "The death of the old self", "How do I end this contract?").forEach { assertFalse(it, OracleDesk.hurting(it)) } }

    @Test fun patternAndStory() {
        val l = listOf(c("A", "Runes", Tie(planets = listOf("Venus"), elements = listOf("Fire"), tone = "bright", motion = "beginning", basis = mapOf("planet" to "card"))), c("B", "Runes", Tie(planets = listOf("Venus"), elements = listOf("Water"), tone = "grave", motion = "turning", basis = mapOf("planet" to "card")), true), c("C", "Decans", Tie(elements = listOf("Water"), tone = "bright", motion = "ending")))
        val p = OracleDesk.pattern(l, mapOf("Runes" to 16, "Decans" to 7, "Other" to 868)); assertTrue(p.threads.any { it.what == "Venus" && it.cards == listOf(0, 1) && it.written }); assertEquals(OracleDesk.Meeting.FOES, p.neighbours[0].meeting); assertEquals(OracleDesk.Meeting.SAME, p.neighbours[1].meeting)
        assertEquals(1, p.odds.size); assertTrue(p.odds[0].chance < 0.01); val s = OracleDesk.say(p, l).joinToString("\n"); assertTrue(s, s.contains("Venus joins 1. A, 2. B (written on the cards)")); assertTrue(s, s.contains("speaking loudly")); assertTrue(s, s.contains("opens with a card of beginning and closes with one of ending"))
        val t = OracleDesk.story(l); assertTrue(t, t.contains("It opens with A") && t.contains("watch out for B") && t.contains("but now C") && t.endsWith(".")) }

    @Test fun yesNoAndReturning() { val u = c("A", "x", Tie()); val r = c("B", "x", Tie(), true); assertTrue(OracleDesk.yesNo(listOf(u, u, r)).contains("lean to yes")); assertTrue(OracleDesk.yesNo(listOf(u, r)).contains("no answer now"))
        val rd = { id: Long, k: List<String> -> Spreads.Reading(id, "2026-12-2${id}T10:00", Spreads.THREE, "", Spreads.Method.APP, "", k.map { Tarot.Drawn(it, false) }) }
        val v = OracleDesk.returning(listOf(rd(1, listOf("a", "b", "c")), rd(2, listOf("a", "d", "e"))), 100); assertEquals(1, v.size); assertEquals("a", v[0].card); assertEquals(0.03 * 0.03, v[0].chance, 1e-9); assertEquals("2026-12-22", v[0].last) }

    @Test fun theBooksLayoutsAreWhole() { val lib = OracleDesk.parseLibrary(f("oracle_spreads.json")); assertTrue(lib.spreads.size >= 150); assertEquals(lib.spreads.size, lib.spreads.map { it.spread.key }.toSet().size)
        lib.spreads.forEach { b -> assertTrue(b.spread.name, b.spread.size in 1..25 && b.page.isNotBlank() && b.book.isNotBlank()); assertTrue(b.spread.name + " too wide", b.spread.positions.maxOf { it.x } <= 6f && b.spread.positions.minOf { minOf(it.x, it.y) } >= 0f)
            val at = b.spread.positions.groupingBy { it.x to it.y }.eachCount(); assertTrue(b.spread.name + " has cards hidden under others", at.values.all { it <= 2 }) }
        assertTrue(lib.advice.size > 40); assertTrue(OracleDesk.adviceFor("Will I get the job?", lib.advice).isNotEmpty()); assertTrue(OracleDesk.spreadsFor("Should I stay or go?", lib.spreads).isNotEmpty()) }

    @Test fun everyCardIsTiedAndEvidenced() { val t = OracleDesk.parseTies(f("flowdeck_ties.json")); assertEquals(898, t.size); assertTrue(t.values.all { it.tone in setOf("bright", "mixed", "grave") && it.motion in OracleDesk.STAGE }); val e = TarotReader.parse(f("flowdeck_evidence.json")); assertEquals(898, e.cards.size); assertTrue(e.cards.values.all { r -> r.all { it.book in e.books.indices } })
        val rq = ReaderRequest("What now?", "", "his own", "Three cards", "", e.cards.keys.take(3).mapIndexed { i, k -> ReaderCard(k, i == 1, "p$i") }, "oracle", listOf("Tone: mixed.")); val ls = TarotReader.select(e, rq, 6500); assertTrue(ls.size >= 6); val tb = TarotReader.table(rq); assertTrue(tb.contains("from its shadow") && tb.contains("Tone: mixed.")) }

    @Test fun ramansDays() { val a = VedicDay.parseActs(f("vedic_acts.json")); assertEquals(14, a.size); val buy = a.first { it.name.startsWith("Buying") }
        assertTrue(buy.against(5, 13, 3, false).isEmpty()); assertEquals(listOf("the weekday"), buy.against(2, 13, 3, false)); assertEquals(listOf("the lunar day"), buy.against(5, 13, 9, true)); assertTrue(buy.against(5, 13, 15, true).contains("the new Moon")); assertTrue(buy.against(5, 13, 15, false).isEmpty())
        val tr = a.first { it.name == "Travel" }; assertTrue(tr.against(3, 1, 2, false, "East").isEmpty()); assertFalse(tr.against(3, 1, 2, false, "South").isEmpty()) }

    @Test fun descentReturnsInReverse() { assertEquals(listOf(7, 6, 5, 4, 3, 2, 1), Descent.RETURN.map { it.n }); for (n in 1..7) assertEquals(n, Descent.RETURN[(16 - n) - 9].n) }
}
