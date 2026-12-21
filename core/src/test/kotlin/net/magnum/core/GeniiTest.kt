package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeniiTest {
    @Test fun longitudeRule() {
        assertEquals(1, Genii.byLongitude(0.0))
        assertEquals(1, Genii.byLongitude(4.999))
        assertEquals(2, Genii.byLongitude(5.0))            // a segment edge belongs to the next genius (floor)
        assertEquals(20, Genii.byLongitude(95.0))          // the record's example: Cancer 5-10 -> #20 PHL
        assertEquals(72, Genii.byLongitude(359.0))         // the record's example
        assertEquals(72, Genii.byLongitude(359.99))
        assertEquals(1, Genii.byLongitude(360.0))
        assertEquals(72, Genii.byLongitude(-0.01))
        assertEquals(7, Genii.byLongitude(30.0))           // 0 Taurus opens the seventh
        for (n in 1..72) assertEquals(n, Genii.byLongitude((n - 1) * 5.0 + 2.5))
    }

    @Test fun slotRules() {
        assertEquals(1, Genii.bySlot(0)); assertEquals(1, Genii.bySlot(19)); assertEquals(2, Genii.bySlot(20))
        assertEquals(2, Genii.bySlot(30))                  // the record's example 00:30 -> #2
        assertEquals(19, Genii.bySlot(360))                // the record's example 06:00 -> #19
        assertEquals(72, Genii.bySlot(1439)); assertEquals(1, Genii.bySlot(1440))
        // the printed list puts the boundary minute in the slot that ends there, and 00:00 in #72
        assertEquals(72, Genii.bySlotPrinted(0)); assertEquals(1, Genii.bySlotPrinted(1)); assertEquals(1, Genii.bySlotPrinted(20))
        assertEquals(2, Genii.bySlotPrinted(21)); assertEquals(18, Genii.bySlotPrinted(360)); assertEquals(72, Genii.bySlotPrinted(1439))
        for (m in 0 until 1440) if (m % 20 != 0) assertEquals(Genii.bySlot(m), Genii.bySlotPrinted(m))
    }

    @Test fun choirRule() {
        assertEquals("Seraphim (Keter)", Genii.choir(1)); assertEquals("Thrones (Binah)", Genii.choir(17))   // the record's example
        assertEquals("Powers (Tipheret)", Genii.choir(33)); assertEquals("Angels (Yesod)", Genii.choir(72))
    }

    private fun g(n: Int, printed: String, span: List<Int>, ok: Boolean = true) = Genii.Genius(n, "H$n", "", listOf("a", "b", "c"), "", "", "", "", "", printed, "",
        span, ok, "", "", "", "", 1, 1, 1, "", null, "", "", "", "", emptyList())

    @Test fun dateRule() {
        val gs = listOf(g(38, "Sept 29 - Oct 3", listOf(9, 29, 10, 3)), g(39, "Oct 2-8", listOf(10, 2, 10, 8)),
            g(61, "Jan 21-25", listOf(1, 21, 1, 25)), g(62, "Jan 26-20", listOf(1, 26, 1, 20), ok = false), g(63, "Jan 31- Feb 4", listOf(1, 31, 2, 4)),
            g(68, "Feb 25-28", listOf(2, 25, 2, 28)), g(69, "March 1-5", listOf(3, 1, 3, 5)))
        assertEquals(listOf(61), Genii.byDate(gs, 1, 25).numbers)
        val misprint = Genii.byDate(gs, 1, 27); assertEquals(listOf(62), misprint.numbers); assertTrue(misprint.how.contains("Jan 26-20"))
        assertEquals(listOf(63), Genii.byDate(gs, 1, 31).numbers)
        assertEquals(listOf(38, 39), Genii.byDate(gs, 10, 2).numbers)          // the printed spans overlap
        assertEquals(listOf(68), Genii.byDate(gs, 2, 29).numbers)              // no span prints 29 February
        assertEquals(listOf(69), Genii.byDate(gs, 3, 1).numbers)
    }

    @Test fun parsesTheGeneratorShape() {
        val j = """{"source":{"archive_id":"ARCHIVE-BOOK-THE-0022","title":"T","author":"A","rights":"r"},"rules":[{"name":"n","procedure":"p","example":"e","page":"15"}],
          "disagreements":["d"],"safety":["s"],"open_questions":["q"],"gaps":["1-26"],"overlaps":[],"method":{"name":"m","pages":"15","timing":"t","steps":["a"],"preparation":"","cautions":[],"notes":""},
          "genii":[{"n":1,"heading":"VHV","pronunciation":"VaHeVaYA","forms":["Vehuiah","Vehujah","Vahevayah"],"latin":"L","office":"O","sign":"Aries","sign_alt":"None","degrees":"0° - 5°",
          "dates_printed":"March 21-25","time_printed":"00:01 - 00:20 a.m.","span":[3,21,3,25],"span_ok":true,"planet":"Mars","order_notes":"","choir":"Seraphim (Keter)",
          "psalm_printed":"Psalms 3:3","psalm":3,"verse_from":3,"verse_to":3,"kjv_quoted":"q","kjv_matches_app":null,"rudd":"Bael","hebrew":"not printed","seal":"not given","page":"17-18","notes":[]}]}"""
        val b = Genii.parse(j)
        assertEquals("VHV", b.byNumber(1)!!.heading); assertEquals(null, b.byNumber(1)!!.kjvMatchesApp); assertEquals("Psalm 3:3", b.byNumber(1)!!.psalmRef)
        assertEquals(listOf("Bardon" to "Vehuiah", "Agrippa" to "Vehujah", "Abulafia" to "Vahevayah"), b.byNumber(1)!!.formLabels)
    }
}
