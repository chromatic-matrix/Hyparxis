package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class MythsTest {
    private val data by lazy { Myths.parse(java.io.File("build-assets/myths.json").readText()) }
    /** Demetra George's own example chart (Onassis): Ascendant 17 Scorpio 58, a day chart; Sun and Mercury in Leo, the tenth place (pp. 66-67, 106-108). */
    @Test fun theChartPutsItsPlanetsInTheStatedOrder() {
        val lon = mapOf("Sun" to 125.15, "Moon" to 25.6, "Mercury" to 122.4, "Venus" to 81.77, "Mars" to 164.82, "Jupiter" to 69.57, "Saturn" to 264.65)
        val l = Myths.signature(227.967, lon)
        assertEquals(listOf("Sun", "Mars", "Mercury"), l.map { it.planet })
        assertTrue(l[0].reasons.size == 2 && l[0].reasons[0].rule.contains("day chart") && l[0].reasons[1].rule.contains("tenth place"))
        assertTrue(l[1].reasons.single().rule.contains("Scorpio rises"))
        assertEquals("with a lord of the year", listOf("Sun", "Mars", "Mercury", "Jupiter"), Myths.signature(227.967, lon, "Jupiter").map { it.planet })
        /* Picasso, her night chart: Sun 2 Scorpio 42 below the horizon in the fourth place, so the Moon leads (p. 107) */
        val p = Myths.signature(125.0, mapOf("Sun" to 212.7, "Moon" to 248.2, "Mercury" to 234.2, "Venus" to 184.5, "Mars" to 102.35, "Jupiter" to 53.0, "Saturn" to 39.0))
        assertEquals("Moon", p.first().planet); assertTrue(p.first().reasons.first().rule.contains("night chart"))
    }
    @Test fun theStoriesAreThereAndKeptApartByBook() {
        assertTrue(data.stories.size >= 250 && data.beings.size >= 800 && data.stories.map { it.id }.toSet().size == data.stories.size)
        assertTrue(data.stories.all { it.telling.length >= 40 && it.pages.isNotBlank() })
        assertTrue(data.stories.none { Regex("suicid|self-harm", RegexOption.IGNORE_CASE).containsMatchIn(it.telling + it.title + it.variants) })
        Testimony.PLANETS.forEach { pl -> val g = data.godsOf(pl); assertTrue(pl, g.isNotEmpty()); g.forEach { assertNotNull(it.name, data.being(it.name, it.book)) } }
        assertTrue(data.storiesOf("Hermes", "PAN-0001").size >= 10); assertTrue(data.storiesOf("Odin", "NOR-0014").all { it.book == "NOR-0014" })
        assertTrue(data.find("fire", book = "PAN-0001").isNotEmpty()); assertTrue(data.find("qqqzz").isEmpty()); assertEquals(data.stories.size, data.find("").size)
    }
}
