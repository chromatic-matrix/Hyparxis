package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** The one-time move of what was saved under old Daily practice ids (audit D-17), over invented stores. */
class PracticeIdMigrationTest {
    private val map = mapOf("DP-old1" to "DP-new1", "DP-old2" to "DP-new2")

    @Test fun favouritesRatingsAndSetsMove() {
        val all = mapOf<String, Any?>("favourites" to setOf("DP-old1", "DP-keep"), "rating:DP-old1" to "9,2", "last:DP-old1" to 5,
            "rating:DP-keep" to "4,1", "set:MORNING:2026-12-21:15:false" to "DP-old2,DP-keep", "budget" to 15)
        val (put, remove) = PracticeIdMigration.prefs(all, map)
        assertEquals(setOf("DP-new1", "DP-keep"), put["favourites"])
        assertEquals("9,2", put["rating:DP-new1"]); assertEquals(5, put["last:DP-new1"])
        assertEquals(setOf("rating:DP-old1", "last:DP-old1"), remove)
        assertEquals("DP-new2,DP-keep", put["set:MORNING:2026-12-21:15:false"])
        assertFalse(put.containsKey("budget"))
    }

    @Test fun aRatingAlreadyUnderTheNewIdIsNotOverwritten() {
        val (put, remove) = PracticeIdMigration.prefs(mapOf("rating:DP-old1" to "1,1", "rating:DP-new1" to "8,2"), map)
        assertFalse(put.containsKey("rating:DP-new1")); assertTrue("rating:DP-old1" in remove)
    }

    @Test fun recentsAndFavouritesRefsMove() {
        val json = """[{"k":"practice","r":"p:DP-old2","l":"Morning breath"},{"k":"ritual","r":"g:rit/RIT-001","l":"QC"}]"""
        val out = PracticeIdMigration.refsJson(json, map)!!
        assertTrue(out.contains("p:DP-new2")); assertFalse(out.contains("DP-old2")); assertTrue(out.contains("g:rit/RIT-001"))
        assertNull(PracticeIdMigration.refsJson("""[{"r":"p:DP-other"}]""", map))
        assertNull(PracticeIdMigration.refsJson(null, map))
    }
}
