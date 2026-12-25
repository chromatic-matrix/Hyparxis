package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
class BannerHoursTest {
    @Test fun matchesThePrintedTables() { assertEquals(168, BannerHours.WEEK.length)
        val printed = "יאהויב הויגהו ייהוית הויצהו יקהויר הויעהו ישהויט הוינהו ינהויג הוידהו ייהויכ הוישהו יבהויט הוירהו יצהוית הויגהו יחהויק הויבהו יטהוינ הויעהו ייהויג הוילהו יפהויז הויקהו ישהויק הויוהו יצהויי הויתהו".split(" ")
        val got = (1..7).flatMap { d -> listOf(true to 1, true to 7, false to 1, false to 7).map { (n, h) -> BannerHours.at(d, n, h).quarterName } }; assertEquals(printed, got)
        assertEquals("Mercury", BannerHours.at(1, true, 1).planet); assertEquals(listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn"), (1..7).map { BannerHours.at(it, false, 1).planet })
        assertEquals(24, BannerHours.ADONAI.flatMap { listOf(it.first, it.second) }.toSet().size); assertTrue(BannerHours.ADONAI.all { (a, b) -> a.toList().sorted() == "אדני".toList().sorted() && b.toList().sorted() == a.toList().sorted() })
        assertEquals("יאהויבהויגהויי", BannerHours.signLetters(0)); assertEquals(12, BannerHours.YHVH.toSet().size); assertEquals(12, BannerHours.EHYEH.toSet().size) }
}
