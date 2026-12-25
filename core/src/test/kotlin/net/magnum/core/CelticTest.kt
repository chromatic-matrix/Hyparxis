package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class CelticTest {
    private val d by lazy { Celtic.parse(File("build-assets/celtic.json").readText()) }
    @Test fun ogham() { assertEquals(Celtic.Mark("B", 1, 1), Celtic.mark("B")); assertEquals(Celtic.Mark("Q", 2, 5), Celtic.mark("Q")); assertEquals(Celtic.Mark("I", 4, 5), Celtic.mark("I"))
        assertEquals(listOf("L", "U", "G"), Celtic.spell("Lug")); assertEquals(20, Celtic.write("i", Celtic.Cipher.BRICRIU)[0]!!.n); assertEquals(1, Celtic.write("b", Celtic.Cipher.BRICRIU)[0]!!.n); assertEquals(6, Celtic.write("n", Celtic.Cipher.ONE_MORE)[0]!!.n)
        assertEquals(listOf("G", "U", "L", "U", "G"), Celtic.write("Lug", Celtic.Cipher.SERPENT).map { it!!.letter }); assertEquals(listOf("H", "M"), Celtic.write("LF", Celtic.Cipher.DISTURBED).map { it!!.letter }); assertNull(Celtic.write("a b", Celtic.Cipher.BRANCH)[1]) }
    @Test fun coelbren() { assertEquals(24, d.coelbren.size); assertEquals(281, Celtic.value(d, "Pryderi")); assertEquals(281, Celtic.value(d, "Peredur")); assertEquals(listOf("Mi", "A", "Bi", "O", "Ni"), Celtic.staves("Mabon")); assertEquals(5, Celtic.sigil(d, "Mabon").size)
        assertTrue(d.words.count { it.value == it.printed } == 136) }
}
