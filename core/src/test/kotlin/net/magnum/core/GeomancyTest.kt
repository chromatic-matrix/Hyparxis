package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
class GeomancyTest {
    @Test fun judgeAlwaysEven() {
        val r = java.util.Random(7)
        repeat(2000) { val c = Geomancy.cast(List(16) { r.nextInt(20) + 1 }); assertEquals(0, Geomancy.points(c.judge) % 2)
            assertTrue(c.index in 1..12 && c.partOfFortune in 1..12) }
    }
    @Test fun transpositionAndAddition() {
        // Mothers: Via (1111), Populus (2222), Puer (1121), Puella (1211)
        val c = Geomancy.cast(listOf(1, 1, 1, 1, 2, 2, 2, 2, 1, 1, 2, 1, 1, 2, 1, 1))
        assertEquals(listOf(1, 2, 1, 1), c.daughters[0]); assertEquals(listOf(1, 2, 2, 1), c.daughters[2])
        assertEquals(listOf(1, 1, 1, 1), c.nieces[0])           // Via + Populus = Via
        assertEquals(listOf(2, 1, 1, 2), c.nieces[1])           // Puer + Puella
        assertEquals(c.judge, Geomancy.add(c.rightWitness, c.leftWitness))
    }
}
