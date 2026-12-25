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
        listOf(SigilFigure.Method.GRID, SigilFigure.Method.WHEEL, SigilFigure.Method.STAVE, SigilFigure.Method.MONOGRAM, SigilFigure.Method.NINE, SigilFigure.Method.COELBREN, SigilFigure.Method.MARS, SigilFigure.Method.KEYS, SigilFigure.Method.TWIGS, SigilFigure.Method.CHAMBERS).forEach { m ->
            val plan = SigilFigure.plan(m, letters, full, null, SigilFigure.Numerals.WESTERN, emptyList(), false)!!
            assertTrue(m.name, plan.pts.size >= 2 || plan.strokes.size > 5)
            val bmp = SigilFigure.bitmap(SigilFigure.build(plan, SigilFigure.Style(enclosure = SigilFigure.Enclosure.TRIANGLE), full), 700)
            File("/home/claude/ship/screens/sigcheck_${m.name}.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
    }
    /** His painted sigils come out thin, and the painted ones are still there when he asks. */
    @Test fun thinOnes() { val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val all = MyPieces.loadBuiltIn(ctx).first.filter { it.origin == MyPieces.Origin.BUILT_IN }; assertEquals(54, all.count { MyPieces.pathLetters(it, it.gazeImage).length > 2 })
        fun lit(b: android.graphics.Bitmap): Int { var n = 0; for (x in 0 until b.width step 3) for (y in 0 until b.height step 3) { val c = b.getPixel(x, y); if (android.graphics.Color.red(c) > 150) n++ }; return n * 1000 / (b.width * b.height / 9) }
        listOf("protection", "service", "stmt-l1", "stmt-l7").forEach { id -> val p = all.first { it.id == id }
            MyPieces.setHair(ctx, true); val t = MyPieces.bitmap(ctx, p, p.gazeImage, 700)!!; MyPieces.setHair(ctx, false); val o = MyPieces.bitmap(ctx, p, p.gazeImage, 700)!!; MyPieces.setHair(ctx, true)
            assertTrue(id, lit(t) > 5 && !t.sameAs(o)); File("/home/claude/ship/screens/thin_$id.png").outputStream().use { t.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } } }
    /** The books' own worked examples. */
    @Test fun asTheBooksWorkThem() { fun red(max: Int, vararg v: Int) = v.map { net.magnum.core.Kamea.reduce(it, max, false) }
        assertEquals(listOf(1, 3, 1, 1, 3), red(9, 1, 3, 10, 1, 30)); assertEquals(listOf(7, 1, 7, 3), red(9, 7, 1, 7, 30)); assertEquals(listOf(40, 8, 40, 20, 40, 20, 40), red(64, 400, 8, 400, 200, 400, 200, 400))
        assertEquals(listOf(10, 30, 20, 1, 30), red(36, 10, 300, 200, 1, 30))
        val w = SigilFigure.Numerals.WESTERN; val sat = SigilFigure.Square("Saturn", listOf(listOf(4, 9, 2), listOf(3, 5, 7), listOf(8, 1, 6)), "")
        assertEquals("5 5 5 8 6 4 5", SigilFigure.plan(SigilFigure.Method.NINE, "NEWHOME", "", null, w, emptyList(), false)!!.glyphs)
        assertEquals("1 5 1 3 3 7 1 1 1 4 7 5 6 1 4", SigilFigure.plan(SigilFigure.Method.KAMEA, "IWILLPASSMYEXAM".replace("I", "A"), "", sat, w, emptyList(), false)!!.glyphs)
        // Agiel on Saturn: a wave where 1 is met twice running; and the noose of a letter in the middle of a straight line (4, 9, 2 in a row)
        val at = { n: Int -> val r = sat.rows.indexOfFirst { n in it }; (sat.rows[r].indexOf(n) + .5f) / 3 to (r + .5f) / 3 }
        assertEquals(listOf(Triple("wave", 2, 1)), SigilFigure.marks(listOf(1, 3, 1, 1, 3).map(at))); assertEquals(listOf(Triple("noose", 1, 1)), SigilFigure.marks(listOf(4, 9, 2).map(at))); assertEquals("m", SigilFigure.marks(listOf(2, 2, 9, 3).map(at))[0].first)
        assertEquals("nehame", SigilBench.chant("NHM", "NEW HAMEN")); assertEquals(listOf(3 to 4), SigilFigure.twigs("M"))
        SigilFigure.plan(SigilFigure.Method.KAMEA, "ACJAL", "", sat, w, emptyList(), false)!!.let { pl -> File("/home/claude/ship/screens/sigcheck_AGIEL.png").outputStream().use { SigilFigure.bitmap(SigilFigure.build(pl, SigilFigure.Style(), ""), 700).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } } }
}
