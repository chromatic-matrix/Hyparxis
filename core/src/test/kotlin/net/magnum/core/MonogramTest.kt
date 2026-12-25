package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class MonogramTest {
    @Test fun fuses() { val b = StringBuilder(); listOf("MYHSGRDNVTB", "DVNLGHTRSMYB", "NGLSDMYWVRTBH", "RLBCSMNTDH", "LOVE", "MWCDRSNBPVFLTH").forEach { w -> val f = Monogram.fuse(w); assertEquals(w.toSet(), f.letters.map { it.letter }.toSet()); assertTrue("$w ${f.shared}", f.shared > .15); println("$w shared ${(f.shared * 100).toInt()}%")
            b.append(w).append('\n'); Monogram.unit(f).forEach { s -> assertTrue(s.all { it.first in -.001f..1.001f && it.second in -.001f..1.001f }); b.append(s.joinToString(" ") { "${it.first},${it.second}" }).append('\n') }; b.append("--\n") }; File("/tmp/mono.txt").writeText(b.toString()) }
}
