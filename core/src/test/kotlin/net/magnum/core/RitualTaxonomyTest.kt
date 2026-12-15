package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class RitualTaxonomyTest {
    private fun r(id: String, name: String, family: String, layer: String = "GD", full: Boolean = false) = Ritual(id, name, family, layer, "", "", if (full) org.json.JSONObject() else null)
    private val T = RitualTaxonomy

    @Test fun everyStoredFamilyHasAPlace() {
        val families = listOf("Thaumaturgy", "Devotion", "Theurgy", "Consecration", "Divination", "Invoking", "Banishing", "Evocation", "Method", "Other", "Purification", "Lunar", "Seasonal",
            "Pentagram", "Hexagram", "Foundations", "Planetary", "Headless/Bornless", "Angelic", "Temple", "HGA", "Elemental", "Solar devotion", "Rose Cross", "Heptagram")
        for (f in families) for (p in listOf("", "From your books · ")) {
            val k = T.categoryOf(p + f, "A rite"); assertTrue("$p$f -> $k", T.CATEGORIES.any { it.key == k })
            if (f != "Other") assertNotEquals("$p$f fell into Other", "other", k) }
        assertEquals("other", T.categoryOf("Something new", "A rite"))                       // an unknown family is visible, not lost
        assertEquals("historical", T.categoryOf("Historical (flagged)", "Psalm 109 against an enemy")); assertEquals("historical", T.categoryOf("Baneful / coercive (cautions)", "Psalm 109 against an enemy"))   // study-only outranks the psalm rule
    }

    @Test fun nameRulesAndTags() {
        assertEquals("psalms", T.categoryOf("From your books · Thaumaturgy", "Psalm 91 for protection at night"))
        assertEquals("thaumaturgy", T.categoryOf("From your books · Thaumaturgy", "A charm for a safe journey"))
        assertEquals("pentagram", T.categoryOf("From your books · Banishing", "Lesser Banishing Ritual of the Pentagram"))
        assertEquals("pentagram", T.categoryOf("From your books · Invoking", "Greater Invoking Ritual of the Hexagram of Jupiter"))
        assertEquals("banishing", T.categoryOf("Purification", "Ritual bath"))
        assertEquals("planetary", T.categoryOf("From your books · Theurgy", "Prayer to Saturn (first form)"))
        assertEquals("planetary", T.categoryOf("From your books · Divination", "Tarot Divination in Luna"))
        assertEquals("consecration", T.categoryOf("From your books · Consecration", "Consecration of a Jupiter talisman"))   // the act decides; the planet is a tag
        assertEquals("invocation", T.categoryOf("From your books · Invoking", "Marshalling the solar plexus"))               // "Mars" and "sol" inside words are not planets
        assertEquals(setOf("Planetary", "Angelic"), T.tagsOf("Invocation of the Archangel of Jupiter"))
        assertTrue("Lunar" in T.tagsOf("Rite of the Full Moon")); assertTrue(T.tagsOf("Opening by Watchtower").contains("Enochian"))
        assertTrue(T.tagsOf("Marshalling the tools").isEmpty())                               // "Mars" inside a word is not a planet
        assertEquals("Golden Dawn", T.traditionOf("GD / Solomonic")); assertEquals("Greek Magical Papyri", T.traditionOf("PGM")); assertEquals("Folk", T.traditionOf("folk")); assertEquals("Other", T.traditionOf("Persian"))
    }

    @Test fun sectionsKeepEveryRiteOnceAndFiltersCombine() {
        val all = listOf(r("A1", "Lesser Banishing Ritual of the Pentagram", "Pentagram", full = true), r("A2", "Psalm 23", "From your books · Devotion", "folk"), r("A3", "Invocation of Jupiter", "From your books · Invoking", "modern", true),
            r("A4", "Consecration of a Jupiter talisman", "From your books · Consecration", "Picatrix"), r("A5", "Unknown thing", "Mystery"), r("A6", "Rite of the New Moon", "Lunar"))
        val s = T.sections(all)
        assertEquals(all.map { it.id }.sorted(), s.flatMap { it.rites }.map { it.id }.sorted())                    // every rite exactly once
        assertEquals(listOf("pentagram", "planetary", "psalms", "consecration", "calendar", "other"), s.map { it.category.key })   // fixed order, no empty sections
        val h = T.headerIndices(s); assertEquals(listOf(0, 2, 4, 6, 8, 10), h)
        assertEquals(0, T.sectionAt(h, 0)); assertEquals(0, T.sectionAt(h, 1)); assertEquals(1, T.sectionAt(h, 2)); assertEquals(5, T.sectionAt(h, 11)); assertEquals(5, T.sectionAt(h, 999))
        assertEquals(listOf("A3", "A4"), T.sections(all, RitualTaxonomy.Query(text = "jupiter")).flatMap { it.rites }.map { it.id })
        assertEquals(listOf("A3"), T.sections(all, RitualTaxonomy.Query(text = "jupiter", fullOnly = true)).flatMap { it.rites }.map { it.id })
        assertEquals(listOf("A4"), T.sections(all, RitualTaxonomy.Query(tags = setOf("Planetary"), tradition = "Picatrix")).flatMap { it.rites }.map { it.id })
        assertEquals(listOf("A6"), T.sections(all, RitualTaxonomy.Query(favouritesOnly = true), favourites = setOf("A6")).flatMap { it.rites }.map { it.id })
        assertTrue(T.sections(all, RitualTaxonomy.Query(text = "zzz")).isEmpty()); assertFalse(RitualTaxonomy.Query().active); assertTrue(RitualTaxonomy.Query(tags = setOf("Lunar")).active)
    }
}
