package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Books and courses on an invented library (no book is read). */
class CourseOfPracticeTest {
    private fun item(id: String, page: String, kind: String = "prayer", len: Int? = 3, seq: Int = 0, flags: Set<String> = emptySet(), aid: String = "BOOK-A",
                     basis: String = "pdf", languages: Set<String> = emptySet(), rights: String = "paraphrase", family: String = "thanks") =
        DailyPractice.Item(id, kind, family, "Item $id", lengthMin = len, flags = flags, archiveId = aid, book = "Book $aid", page = page, pageBasis = basis,
            seq = seq, languages = languages, rights = rights)

    @Test fun readsPagesAndTextLines() {
        assertEquals(CourseOfPractice.Locator(1, 12, 12), CourseOfPractice.locator("12"))
        assertEquals(CourseOfPractice.Locator(1, 182, 184), CourseOfPractice.locator("182-184"))
        assertEquals(CourseOfPractice.Locator(2, 494, 507), CourseOfPractice.locator("txt lines 494-507"))
        assertEquals(CourseOfPractice.Locator(2, 12, 12), CourseOfPractice.locator("txt line 12"))
        assertEquals(CourseOfPractice.Locator(0, 12, 12), CourseOfPractice.locator("xii"))
        assertEquals(3, CourseOfPractice.locator("").group)
        assertEquals(14, CourseOfPractice.roman("xiv"))
    }

    @Test fun bookOrderIsNumericAndStable() {
        val xs = listOf(item("c", "100", seq = 5), item("a", "9", seq = 9), item("b", "9", seq = 2), item("d", "iv", seq = 1), item("e", "txt lines 20-30", seq = 0),
            item("f", "3", seq = 0, basis = "txt"))
        val want = listOf("d", "b", "a", "c", "f", "e")   // roman first; pages 9 (by table order), 100; then text lines 3, 20
        assertEquals(want, CourseOfPractice.ordered(xs).map { it.id })
        assertEquals(want, CourseOfPractice.ordered(xs.shuffled(java.util.Random(3))).map { it.id })
    }

    @Test fun daysFitTheTimeAndSkipNothing() {
        val xs = (1..20).map { item("i$it", "$it", len = 1 + it % 4, seq = it) } + item("long", "21", len = 40, seq = 21)
        for (b in DailyPractice.BUDGETS) {
            val days = CourseOfPractice.divide(CourseOfPractice.ordered(xs), b)
            assertEquals("every item once, in order ($b)", CourseOfPractice.ordered(xs).map { it.id }, days.flatMap { d -> d.items.map { it.id } })
            assertEquals((1..days.size).toList(), days.map { it.n })
            days.forEach { d -> assertTrue("day ${d.n} at $b", d.minutes <= b || d.items.size == 1); assertTrue(d.items.isNotEmpty())
                assertEquals(d.items.sumOf { DailyPractice.minutesFor(it).minutes }, d.minutes) }
        }
        assertEquals(listOf("long"), CourseOfPractice.divide(listOf(item("long", "1", len = 40)), 5).single().items.map { it.id })
        assertTrue(CourseOfPractice.divide(CourseOfPractice.ordered(xs), 60).size < CourseOfPractice.divide(CourseOfPractice.ordered(xs), 5).size)
    }

    @Test fun spellsFlaggedAndWithheldAreCountedNotSilentlyDropped() {
        val xs = listOf(item("p", "1"), item("s", "2", kind = "spell"), item("x", "3", flags = setOf("adult")), item("w", "4", flags = setOf("withheld")),
            item("sw", "5", kind = "spell", flags = setOf("withheld")))
        val c = CourseOfPractice.course(xs, 15)
        assertEquals(listOf("p"), c.days.flatMap { d -> d.items.map { it.id } })
        assertEquals(mapOf(CourseOfPractice.OUT_ADULT to 1, CourseOfPractice.OUT_SPELL to 1, CourseOfPractice.OUT_WITHHELD to 2), c.out)
        assertEquals(xs.size, c.itemCount + c.outCount)
    }

    @Test fun currentDayAndReview() {
        val xs = (1..30).map { item("i$it", "$it", len = 5, seq = it) }
        val c = CourseOfPractice.course(xs, 5)
        assertEquals(30, c.days.size)
        assertEquals(1, CourseOfPractice.currentDay(c, emptySet())); assertEquals(3, CourseOfPractice.currentDay(c, setOf(1, 2, 4)))
        assertNull(CourseOfPractice.currentDay(c, (1..30).toSet()))
        assertTrue(CourseOfPractice.review(c, 4).isEmpty()); assertTrue(CourseOfPractice.review(c, 1).isEmpty())
        for (n in listOf(5, 10, 25)) {
            val r = CourseOfPractice.review(c, n)
            assertEquals(CourseOfPractice.REVIEW_SIZE, r.size)
            assertTrue("only earlier days", r.all { it.id.removePrefix("i").toInt() < n })
            assertEquals("same every time", r, CourseOfPractice.review(c, n))
            assertEquals("book order", CourseOfPractice.ordered(r), r)
        }
        val tiny = CourseOfPractice.course(xs.take(5), 5)
        assertEquals(minOf(CourseOfPractice.REVIEW_SIZE, 4), CourseOfPractice.review(tiny, 5).size)
    }

    @Test fun streakCountsConsecutiveDays() {
        val t = LocalDate.of(2027, 1, 10)
        assertEquals(0, CourseOfPractice.streak(emptyList(), t))
        assertEquals(3, CourseOfPractice.streak(listOf(t, t.minusDays(1), t.minusDays(2), t.minusDays(4)), t))
        assertEquals(2, CourseOfPractice.streak(listOf(t.minusDays(1), t.minusDays(2)), t))   // today not done yet: the streak still stands
        assertEquals(0, CourseOfPractice.streak(listOf(t.minusDays(2), t.minusDays(3)), t))
        assertEquals(1, CourseOfPractice.streak(listOf(t, t, t), t))
    }

    @Test fun bookStatsAreHonestCounts() {
        val xs = listOf(
            item("a1", "1", kind = "prayer", aid = "A"), item("a2", "2", kind = "breath", aid = "A", family = "fourfold"), item("a3", "3", kind = "spell", aid = "A"),
            item("a4", "4", kind = "prayer", aid = "A", flags = setOf("withheld"), languages = setOf("Hebrew")),
            item("b1", "1", kind = "spell", aid = "B", rights = "public domain"), item("b2", "2", kind = "spell", aid = "B", rights = "public domain"),
            item("b3", "3", kind = "energy", aid = "B", flags = setOf("adult"), rights = "public domain"))
        val s = CourseOfPractice.bookStats(xs, showAdult = false)
        assertEquals(listOf("A", "B"), s.map { it.archiveId })
        val a = s[0]
        assertEquals(4, a.total); assertEquals(2, a.usable); assertEquals(1, a.withOriginal); assertEquals(1, a.withheld); assertEquals(0, a.adult)
        assertEquals(listOf("prayer" to 2, "breath" to 1, "spell" to 1), a.byKind); assertEquals(listOf("paraphrase"), a.rights); assertEquals(2, a.inCourse)
        val b = s[1]
        assertEquals(0, b.usable); assertEquals(1, b.adult); assertEquals(listOf("public domain"), b.rights); assertEquals(0, b.inCourse)
        assertEquals(1, CourseOfPractice.bookStats(xs, showAdult = true).single { it.archiveId == "B" }.usable)
    }

    @Test fun pageLabelForTextLines() {
        assertEquals("txt lines 494-507", item("t", "txt lines 494-507", basis = "txt").pageLabel)
        assertEquals("txt line 494", item("t", "494", basis = "txt").pageLabel)
        assertEquals("pdf p. 12", item("t", "12").pageLabel)
    }
}
