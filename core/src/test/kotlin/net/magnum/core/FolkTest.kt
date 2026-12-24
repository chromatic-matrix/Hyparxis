package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class FolkTest {
    private val d by lazy { Folk.parse(File("build-assets/folk.json").readText()) }
    @Test fun theLoreIsThereAndKeyedToItsSeasons() {
        assertTrue(d.of("superstition").size >= 1600); assertTrue(d.of("charm").size >= 300); assertTrue(d.of("herb").size >= 90)
        val eve = d.onDay(LocalDate.of(2026, 12, 24)); assertTrue(eve.size >= 60); assertTrue(eve.any { it.text.contains("Christmas", true) })
        assertTrue(d.seasonsOn(LocalDate.of(2027, 1, 3)).any { d.seasons[it].label == "The Twelve Nights" })   /* a season that runs over the year's end */
        assertTrue(d.onDay(LocalDate.of(2026, 8, 12)).isEmpty()); assertTrue(d.onDay(LocalDate.of(2026, 6, 24)).any { it.text.contains("John", true) || it.title.contains("John", true) })
        assertTrue(d.rows.all { it.book in d.books })
    }
}
