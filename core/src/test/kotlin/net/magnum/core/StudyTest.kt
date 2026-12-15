package net.magnum.core

import net.magnum.core.Study.Grade
import org.junit.Assert.*
import org.junit.Test

class StudyTest {
    @Test fun sm2Intervals() {
        val t = 1000L
        var s = Study.State()
        s = Study.schedule(s, Grade.GOOD, t); assertEquals(1, s.interval); assertEquals(t + 1, s.due)
        s = Study.schedule(s, Grade.GOOD, t + 1); assertEquals(6, s.interval)
        s = Study.schedule(s, Grade.GOOD, t + 7); assertEquals(15, s.interval)          // 6 x 2.5
        assertEquals(2.5, s.ease, 1e-9)                                                    // Good (q=4) leaves the ease unchanged
        val lapsed = Study.schedule(s, Grade.AGAIN, t + 22); assertEquals(0, lapsed.reps); assertEquals(1, lapsed.interval); assertEquals(1, lapsed.lapses)
        assertEquals(2.5 - 0.54, lapsed.ease, 1e-9)                                       // q=1: 0.1 - 4*(0.08+4*0.02)
        var e = Study.State(); repeat(10) { e = Study.schedule(e, Grade.AGAIN, t) }; assertEquals(1.3, e.ease, 1e-9)   // floor
        assertTrue(Study.schedule(Study.State(), Grade.EASY, t).interval >= 4)
        val p = Study.preview(s, t); assertTrue(p.getValue(Grade.AGAIN) < p.getValue(Grade.HARD) && p.getValue(Grade.HARD) <= p.getValue(Grade.GOOD) && p.getValue(Grade.GOOD) < p.getValue(Grade.EASY))
    }
    @Test fun staticDecksAreComplete() {
        val d = Study.staticDecks().associateBy { it.key }
        assertEquals(22, d.getValue("hebrew").cards.size); assertEquals(10, d.getValue("sephiroth").cards.size); assertEquals(22, d.getValue("paths").cards.size)
        assertEquals(12, d.getValue("zodiac").cards.size); assertEquals(7, d.getValue("planets").cards.size); assertEquals(24, d.getValue("runes").cards.size); assertEquals(8, d.getValue("trigrams").cards.size)
        assertEquals("Path 11", d.getValue("paths").cards.first().front); assertTrue(d.getValue("paths").cards.first().back.startsWith("א · Kether – Chokmah"))
        assertTrue(d.getValue("intelligences").cards.first { it.front.endsWith("Saturn") }.back.contains("Agiel") )
        assertTrue(d.getValue("zodiac").cards.first().back == "Fire · Cardinal · ruled by Mars")
        val ids = Study.staticDecks().flatMap { it.cards }.map { it.id }; assertEquals(ids.size, ids.toSet().size)
    }
    @Test fun quizHasOneRightAnswerAmongFour() {
        val d = Study.staticDecks().first { it.key == "hebrew" }
        val qs = Study.quiz(d, 10, java.util.Random(3)); assertEquals(10, qs.size)
        qs.forEach { q -> assertEquals(4, q.options.size); assertEquals(4, q.options.toSet().size); assertEquals(q.card.back, q.options[q.answer]) }
    }
    @Test fun curriculumIsWellFormed() {
        val keys = Study.CURRICULUM.map { it.key }.toSet()
        Study.CURRICULUM.forEach { m -> assertTrue(m.needs.all { it in keys }) }
        val order = Study.CURRICULUM.map { it.key }; Study.CURRICULUM.forEach { m -> m.needs.forEach { n -> assertTrue("${m.key} needs $n earlier", order.indexOf(n) < order.indexOf(m.key)) } }
    }
    @Test fun ankiExport() {
        val t = Study.exportTsv(Study.staticDecks().take(1)); val lines = t.lines().filter { it.isNotBlank() && !it.startsWith("#") }
        assertEquals(22, lines.size); assertTrue(lines.all { it.split('\t').size == 3 && it.endsWith("magus::hebrew") })
    }
}
