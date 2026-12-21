package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** The finding, date and index logic of [Angels] over invented rows (no book data). */
class AngelsTest {
    private fun angel(id: Int, name: String, kind: String = "angel", planet: String = "", day: String = "", month: String = "", sign: String = "",
                      variants: String = "", flag: String = "", seeId: Int = 0, heaven: String = "", tarot: String = "") =
        Angels.Angel(id, name, variants, kind, kind, "", "", "", planet, sign, day, "", month, "", "", heaven, "", tarot, "", "", "", "src", "1", flag, "", seeId)
    private fun rule(id: Int, kind: String, source: String, from: Int, to: Int, name: String, spellings: Set<String> = setOf(name.lowercase())) =
        Angels.Rule(id, kind, source, from, to, listOf(name), "", "$name row", "9", spellings)

    private val all = listOf(
        angel(1, "Testiel", planet = "Venus", day = "Friday", month = "December", variants = "Testael"),
        angel(2, "Fallax", kind = "fallen", flag = "fallen", planet = "Venus"),
        angel(3, "Cogiel", flag = "coercive", day = "Friday|Monday"),
        angel(4, "Testiel", seeId = 1),
        angel(5, "Solael", planet = "Sun", heaven = "Fourth Heaven", tarot = "19 The Sun|0 The Fool"))

    @Test fun hidesFallenAndFlaggedAndSecondRowsByDefault() {
        assertEquals(listOf(1, 5), Angels.visible(all, showFallen = false, showFlagged = false).map { it.id })
        assertEquals(listOf(1, 2, 5), Angels.visible(all, showFallen = true, showFlagged = false).map { it.id })
        assertEquals(listOf(1, 2, 3, 5), Angels.visible(all, showFallen = true, showFlagged = true).map { it.id })
    }

    @Test fun searchesNameVariantAndFilters() {
        val v = Angels.visible(all, true, true)
        assertEquals(listOf(1), Angels.search(v, "testael", emptyMap()).map { it.id })
        assertEquals(listOf(1, 2), Angels.search(v, "", mapOf("Planet" to "Venus")).map { it.id })
        assertEquals(listOf(3), Angels.search(v, "", mapOf("Day" to "Monday")).map { it.id })
        assertEquals(emptyList<Int>(), Angels.search(v, "zzz", emptyMap()).map { it.id })
    }

    @Test fun facetsAndIndexesComeFromStoredValuesInOrder() {
        assertEquals(listOf("Monday", "Friday"), Angels.facet(all, "Day"))
        assertEquals(listOf("Sun", "Venus"), Angels.facet(all, "Planet"))
        assertEquals(listOf("0 The Fool", "19 The Sun"), Angels.index(all, "By Tarot trump").map { it.first })
        assertEquals(listOf("Fourth Heaven"), Angels.index(all, "By heaven").map { it.first })
    }

    @Test fun dateRuleTableAndEntrySideBySide() {
        val rules = listOf(
            rule(1, "guardian", "table", 321, 325, "Testiel", setOf("testiel", "testael")),
            rule(2, "guardian", "entry", 321, 325, "Testael", setOf("testael")),
            rule(3, "guardian", "table", 401, 404, "Solael"),
            rule(4, "guardian", "entry", 402, 406, "Cogiel"),
            rule(5, "weekday", "src", 5, 5, "Testiel"), rule(6, "month", "src", 4, 4, "Solael"),
            rule(7, "olympian", "src", 1900, 2390, "Ophiel"), rule(8, "steiner", "src", 1879, 9999, "Michael"))
        val logged = listOf(Angels.Disagreement(1, "Cogiel: entry vs table", listOf("Cogiel")))
        val same = Angels.forDate(rules, logged, LocalDate.of(2026, 3, 22))
        assertFalse("a spelling difference is not a difference", same.differ)
        assertEquals(listOf(1), same.table.map { it.id }); assertEquals(listOf(2), same.entries.map { it.id })
        val diff = Angels.forDate(rules, logged, LocalDate.of(2026, 4, 3))      // a Friday in April 2026
        assertTrue(diff.differ)
        assertEquals(listOf(1), diff.logged.map { it.n })
        assertEquals(listOf(5), diff.weekday.map { it.id }); assertEquals(listOf(6), diff.month.map { it.id })
        assertEquals(listOf(7), diff.olympian.map { it.id }); assertEquals(listOf(8), diff.steiner.map { it.id })
        val none = Angels.forDate(rules, logged, LocalDate.of(2026, 4, 1))
        assertFalse("no entry, nothing to differ", none.differ)
    }

    @Test fun todayByWeekdayMonthAndPlanet() {
        val t = Angels.today(Angels.visible(all, false, false), emptyList(), LocalDate.of(2026, 12, 18), "Venus")   // a Friday
        assertEquals("Friday", t.weekdayName); assertEquals("December", t.monthName)
        assertEquals(listOf(1), t.byWeekday.map { it.id }); assertEquals(listOf(1), t.byMonth.map { it.id }); assertEquals(listOf(1), t.byPlanet.map { it.id })
    }
}
