package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** The pure parts of [MinedLibrary] (queries, flags, sides) over invented values. */
class MinedLibraryTest {
    @Test fun fullTextQueriesAreSafePrefixes() {
        assertEquals("Raph* gab*", MinedLibrary.ftsQuery("  Raph  \"gab\" "))
        assertEquals("", MinedLibrary.ftsQuery(" - * \" "))
        assertEquals("שדי*", MinedLibrary.ftsQuery("שדי"))
        assertEquals("NOT* Mars*".lowercase(), MinedLibrary.ftsQuery("NOT- Mars").lowercase())
        assertEquals("name:Michael name:Gabriel", MinedLibrary.namePhrase("Michael, Gabriel"))
        assertEquals("", MinedLibrary.namePhrase("…"))
    }

    @Test fun flagsAndSides() {
        val d = MinedLibrary.Item(1, "A", "Book", "disagreement", "Colour of East", "Dee: red\n Golden Dawn: yellow \n", "8", "flagged,public domain", "why")
        assertTrue(d.flagged); assertTrue(d.publicDomain); assertFalse(d.unsure)
        assertEquals(listOf("Dee: red", "Golden Dawn: yellow"), d.lines())
        assertEquals("p. 8", MinedLibrary.pageLabel("8")); assertEquals("", MinedLibrary.pageLabel(" ")); assertEquals("txt lines 3-4", MinedLibrary.pageLabel("txt lines 3-4"))
        assertEquals(10, MinedLibrary.KINDS.size); assertEquals("Disagreements", MinedLibrary.kindLabel("disagreement"))
    }
}
