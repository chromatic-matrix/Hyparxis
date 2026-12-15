package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class StatementSigilTest {
    @Test fun reduceLikeConfluenceOne() {
        assertEquals("MYWLSTRNGH", StatementSigil.reduce("My will is strong then"))   // Y is kept: only A E I O U are vowels in this method
        assertEquals("C", StatementSigil.reduce("Ça"))
    }
    @Test fun gridSharesIAndJ() {
        assertEquals(listOf(3 to 1), StatementSigil.cells("Jo"))   // J shares the I cell: index 8 -> column 3, row 1
    }
}
