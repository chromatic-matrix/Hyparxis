package net.magnum.suite

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The owner's own statement (24 Dec 2026), by the rule he chose: the letters as he saw them, and each figure drawn for a look. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34])
class SigilCheckTest {
    @Test fun hisStatement() {
        val full = SigilBench.withBinding("I AM GIFTED A HIGH END GAMING LAPTOP AS A GIFT WITHIN TWO WEEKS", "SO MOTE IT BE AND NO HARM DONE")!!
        val letters = SigilBench.reduce(full, SigilBench.Rule.VOWELS_ONLY)
        assertEquals("MGFTDHGHNDGMNGLPTPSGFTWTHNTWWKSSMTTBNDNHRMDN", letters)
        assertEquals("MGFTDHNLPSWKBR", SigilBench.reduce(full, SigilBench.Rule.VOWELS_AND_REPEATS))
        File("/home/claude/ship/screens").mkdirs()
        SigilFigure.plan(SigilFigure.Method.GRID, "MGFTDHNLPSWKBR", full, null, SigilFigure.Numerals.WESTERN, emptyList(), false)!!.let { pl -> File("/home/claude/ship/screens/sigcheck_SHORT.png").outputStream().use { SigilFigure.bitmap(SigilFigure.build(pl, SigilFigure.Style(), full), 700).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        listOf(SigilFigure.Method.GRID, SigilFigure.Method.WHEEL, SigilFigure.Method.STAVE, SigilFigure.Method.MONOGRAM).forEach { m ->
            val plan = SigilFigure.plan(m, letters, full, null, SigilFigure.Numerals.WESTERN, emptyList(), false)!!
            assertTrue(m.name, plan.pts.size >= 2 || plan.glyphs.isNotBlank())
            val bmp = SigilFigure.bitmap(SigilFigure.build(plan, SigilFigure.Style(enclosure = SigilFigure.Enclosure.TRIANGLE), full), 700)
            File("/home/claude/ship/screens/sigcheck_${m.name}.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
    }
}
