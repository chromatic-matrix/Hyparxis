package net.magnum.suite

import net.magnum.core.Lang
import org.junit.Assert.*
import org.junit.Test

class PlateSealTest {
    private val saturn = listOf(listOf(4, 9, 2), listOf(3, 5, 7), listOf(8, 1, 6))

    @Test fun heldNamesAddUpToTheirSquares() {
        // each intelligence and spirit, as spelled in the records, totals its square's line sum or its whole sum (Agrippa's scheme)
        val expect = mapOf("agiel" to 45, "zazel" to 45, "hismael" to 136, "graphiel" to 325, "bartzabel" to 325, "nachiel" to 111, "sorath" to 666,
            "hagiel" to 49, "kedemel" to 175, "tiriel" to 260, "taphthartharath" to 2080, "chashmodai" to 369)
        expect.forEach { (k, v) -> val h = PlateSeal.held(k)!!; assertEquals(k, v, Lang.gematria(h.hebrew))
            val n = PlateGeometry.PLANET_ORDER.getValue(h.planet); assertTrue(k, v == PlateGeometry.magicConstant(n) || v == n * n * (n * n + 1) / 2 || v == n * n) }
        assertEquals(PlateSeal.HELD.size, PlateSeal.HELD.map { it.key }.toSet().size)
        PlateSeal.HELD.forEach { assertTrue(it.key, it.planet in PlateSpec.PLANETS); assertTrue(it.record.startsWith("SW-")) }
    }

    @Test fun zazelOnSaturn() {
        // Zayin 7, Aleph 1, Zayin 7, Lamed 30 -> 3: all inside the square of 3
        val s = PlateSeal.steps("זאזל", saturn)
        assertEquals(listOf(7, 1, 7, 30), s.map { it.value }); assertEquals(listOf(7, 1, 7, 3), s.map { it.reduced })
        assertEquals(listOf(1 to 2, 2 to 1, 1 to 2, 1 to 0), s.map { it.cell })
        assertEquals(listOf("Zayin", "Aleph", "Zayin", "Lamed"), s.map { it.name })
    }

    @Test fun reductionDropsOnlyTheZerosNeeded() {
        val mars = PlateGeometry.constructSquare(5)
        val s = PlateSeal.steps("ר", mars).single(); assertEquals(200, s.value); assertEquals(20, s.reduced)   // 200 -> 20 on a square of 25
        val sun = PlateGeometry.constructSquare(6)
        assertEquals(30, PlateSeal.steps("ל", sun).single().reduced)                                       // 30 fits a square of 36: kept
        assertEquals(5, PlateSeal.steps("ן", saturn).single().reduced)                                     // final Nun counts 50 -> 5
    }

    @Test fun repeatedCellsAreJoinedOnce() {
        val s = PlateSeal.steps("ככ", saturn)                                                               // Kaph 20 -> 2, twice
        assertEquals(2, s.size); assertEquals(1, PlateSeal.path(s).size)
        assertTrue(PlateSeal.fromLatin("Michael").isNotEmpty())
        assertEquals("", PlateSpec.cleanLatin(";=,123"))
    }
}
