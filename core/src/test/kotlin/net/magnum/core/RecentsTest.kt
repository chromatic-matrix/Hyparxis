package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class RecentsTest {
    private fun e(ref: String, at: Long = 0) = Recents.Entry("ritual", ref, "Rite $ref", at)

    @Test fun newestFirstNoDuplicatesCapped() {
        var l = emptyList<Recents.Entry>()
        (1..25).forEach { l = Recents.add(l, e("g:$it", it.toLong())) }
        assertEquals(20, l.size); assertEquals("g:25", l.first().ref)
        l = Recents.add(l, e("g:10", 99))
        assertEquals("g:10", l.first().ref); assertEquals(1, l.count { it.ref == "g:10" }); assertEquals(20, l.size)
        assertEquals(l, Recents.add(l, e("")))
    }
    @Test fun jsonRoundTripAndBadInput() {
        val l = listOf(e("g:Rit|a\"b", 5), Recents.Entry("practice", "p:x", "Psalm 23", 7))
        assertEquals(l, Recents.of(Recents.json(l)))
        assertTrue(Recents.of("not json").isEmpty()); assertTrue(Recents.of(null).isEmpty())
    }
    @Test fun agoInPlainWords() {
        val z = java.time.ZoneId.of("UTC"); val now = java.time.ZonedDateTime.of(2026, 12, 20, 18, 0, 0, 0, z).toInstant().toEpochMilli()
        assertEquals("just now", Recents.ago(now - 30_000, now, z))
        assertEquals("12 min ago", Recents.ago(now - 12 * 60_000, now, z))
        assertEquals("3 h ago", Recents.ago(now - 3 * 3_600_000, now, z))
        assertEquals("yesterday", Recents.ago(now - 20 * 3_600_000, now, z))
        assertEquals("4 days ago", Recents.ago(now - 4 * 86_400_000L, now, z))
        assertEquals("2026-12-01", Recents.ago(now - 19 * 86_400_000L, now, z))
    }
    @Test fun favouritesToggleAndGroup() {
        var l = emptyList<Favourites.Fav>()
        l = Favourites.toggle(l, Favourites.Fav("book", "g:Book|1|B", "Zeta"))
        l = Favourites.toggle(l, Favourites.Fav("spirit", "g:Spirit|3", "Bael"))
        l = Favourites.toggle(l, Favourites.Fav("book", "g:Book|2|A", "Alpha"))
        val g = Favourites.grouped(l)
        assertEquals(listOf("spirit", "book"), g.map { it.first }); assertEquals(listOf("Alpha", "Zeta"), g[1].second.map { it.label })
        l = Favourites.toggle(l, Favourites.Fav("spirit", "g:Spirit|3", "Bael"))
        assertEquals(2, l.size); assertEquals(l, Favourites.of(Favourites.json(l)))
    }
    @Test fun searchHistoryTenNewestNoCaseDuplicates() {
        var l = emptyList<String>()
        (1..12).forEach { l = SearchHistory.add(l, "query $it") }
        assertEquals(10, l.size); assertEquals("query 12", l.first())
        l = SearchHistory.add(l, "  QUERY 5 ")
        assertEquals("QUERY 5", l.first()); assertEquals(1, l.count { it.equals("query 5", true) })
        assertEquals(l, SearchHistory.add(l, "a")); assertEquals(l, SearchHistory.of(SearchHistory.json(l)))
    }
    @Test fun whatsNewOnceAfterUpdate() {
        assertEquals(listOf("0.97"), WhatsNew.toShow(null, "0.97.0-beta").map { it.version })
        assertEquals(listOf("0.96", "0.97"), WhatsNew.toShow("0.95.0-beta", "0.97.0-beta").map { it.version })
        assertTrue(WhatsNew.toShow("0.97.0-beta", "0.97.0-beta").isEmpty())
        assertTrue(WhatsNew.NOTES.all { it.lines.size <= 6 && it.lines.isNotEmpty() })
    }
    @Test fun stackAndScrollCodec() {
        val s = listOf(listOf("Rit", "lbrp"), listOf("Book", "B-1", "A title, with | marks"), listOf("Tree"))
        assertEquals(s, Kept.stackOf(Kept.stackJson(s)))
        assertTrue(Kept.stackOf("[[").isEmpty()); assertTrue(Kept.stackOf(null).isEmpty())
        assertEquals(12 to 40, Kept.scrollOf("12,40")); assertEquals(0 to 0, Kept.scrollOf("x")); assertEquals(0 to 0, Kept.scrollOf(null))
    }

    @Test fun whatsNewCoversEveryVersionUpToTheNewest() {
        val v = WhatsNew.NOTES.map { it.version }
        assertTrue(listOf("1.01", "1.02", "1.03", "1.04", "1.05", "1.06", "1.07").all { it in v })
        assertEquals(v.sortedBy { WhatsNew.rank(it) }, v)
        assertTrue(WhatsNew.NOTES.filter { WhatsNew.rank(it.version) >= WhatsNew.rank("1.01") }.all { it.lines.size in 3..5 })
    }

    @Test fun newStripComesBackWithANewVersion() {
        assertTrue(WhatsNew.stripShows(null, "1.07.0-beta"))
        assertFalse(WhatsNew.stripShows("1.07.0-beta", "1.07.0-beta"))
        assertTrue(WhatsNew.stripShows("1.07.0-beta", "1.08.0-beta"))
        assertTrue(WhatsNew.NEW_TOOLS.map { it.first }.containsAll(listOf("adjure", "banners", "secrets1796", "sunstone", "cube", "makes")))
    }
}
