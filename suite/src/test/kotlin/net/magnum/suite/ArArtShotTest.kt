package net.magnum.suite

import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.core.TreeOfLife
import net.magnum.ui.ArArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders the AR overlay textures to PNG for review, and checks their shapes (Robolectric native graphics). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ArArtShotTest {
    private val dir = File(System.getProperty("magnum.screens") ?: "/home/claude/ship/screens", "ar").apply { mkdirs() }
    private fun save(name: String, b: android.graphics.Bitmap) = File(dir, "$name.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    private fun inked(b: android.graphics.Bitmap): Int { var n = 0; for (y in 0 until b.height step 8) for (x in 0 until b.width step 8) if ((b.getPixel(x, y) ushr 24) > 40) n++; return n }
    @Test fun textures() {
        for (e in listOf("Fire", "Water", "Air", "Earth")) for (inv in listOf(true, false)) { val b = ArArt.pentagram(e, inv, 640); assertEquals(0, b.getPixel(2, 2) ushr 24); assertTrue(inked(b) > 300)
            save("pentagram_${e}_${if (inv) "invoking" else "banishing"}", b) }
        for (act in listOf(true, false)) for (inv in listOf(true, false)) save("spirit_${if (act) "active" else "passive"}_${if (inv) "invoking" else "closing"}", ArArt.spiritPentagram(act, inv, 640).also { assertTrue(inked(it) > 300) })
        assertTrue("flicker frames differ", !ArArt.pentagram("Fire", true, 320, 0).sameAs(ArArt.pentagram("Fire", true, 320, 1)))
        for (p in listOf("Saturn", "Sun", "Moon")) save("hexagram_$p", ArArt.hexagram(p, true, 640).also { assertTrue(inked(it) > 300) })
        val seph = (1..10).associateWith { listOf(0xFFFFFFFF, 0xFF808080, 0xFF101010, 0xFF2040C0, 0xFFD02020, 0xFFE8C020, 0xFF20A040, 0xFFE07020, 0xFF7030A0, 0xFF806020)[it - 1] }
        val paths = TreeOfLife.PATHS.keys.associateWith { 0xFF000000 or (0x30 + it * 6L shl 16) or (0x90L shl 8) or (0xF0 - it * 5L) }
        val tree = ArArt.treeFloor(seph, paths, 2000); assertEquals(760, tree.width); assertEquals(2000, tree.height); save("tree_floor", tree)
        val door = ArArt.trumpDoor(32, "The Universe", "תו Tau · Saturn", 0xFF3B2A6B, 1000); assertEquals(550, door.width); assertEquals(255, door.getPixel(275, 600) ushr 24); save("door_32", door)
        save("banner", ArArt.banner("תפארת Tiphareth", listOf("Beauty", "Sphere of Sol", "Liber 777"), 0xFFE8C020, 768, 480))
        save("candle", ArArt.candleGuide("A candle working", listOf("Purpose line", "1. First step of the working, long enough to wrap onto a second line.", "2. Second step.", "From the book, p. 1. Never leave a flame unattended."), 0xFFE8C878, 800))
    }
    @Test fun grimoireCircles() {
        val g = ArCircles.goetiaCircle(1800); save("goetia_circle", g); assertTrue(inked(g) > 5000)
        save("goetia_triangle", ArCircles.goetiaTriangle(700)); save("key_of_solomon_circle", ArCircles.keyOfSolomonCircle(1800))
        assertEquals(9, ArCircles.GOETIA_SETS.size); assertTrue(ArCircles.GOETIA_SETS.first().startsWith("Ehyeh")); assertTrue(ArCircles.GOETIA_SETS.last().contains("Levanah"))
    }
    /** Compass AR drawn off-screen: the phone held 1.4 m up, facing East and tilted 40 degrees down, Goetia circle underfoot, lesser pentagrams at the quarters. */
    @Test fun compassArView() {
        val east = 90.0; val list = mutableListOf<Quad>()
        list += Quad(listOf(ArCircles.goetiaCircle(1200)), net.magnum.core.ArLens.floor(0f, 0f, 2.74f * ArCircles.GOETIA_EXTENT, 2.74f * ArCircles.GOETIA_EXTENT, east), 12, true)
        for (k in 0..3) { val b = east + 90.0 * k; val (e, n) = net.magnum.core.ArLens.step(0f, 0f, b, 1.6f)
            list += Quad(listOf(ArArt.pentagram("Earth", false, 400)), net.magnum.core.ArLens.upright(e, n, 1.35f, 1f, 1f, b + 180.0), 1, false) }
        fun matrix(heading: Double, down: Double): FloatArray { val h = Math.toRadians(heading); val p = Math.toRadians(down)
            val look = doubleArrayOf(Math.sin(h) * Math.cos(p), Math.cos(h) * Math.cos(p), -Math.sin(p)); val z = look.map { -it }; val x = doubleArrayOf(Math.cos(h), -Math.sin(h), 0.0)
            val y = doubleArrayOf(z[1] * x[2] - z[2] * x[1], z[2] * x[0] - z[0] * x[2], z[0] * x[1] - z[1] * x[0])
            return floatArrayOf(x[0].toFloat(), y[0].toFloat(), z[0].toFloat(), x[1].toFloat(), y[1].toFloat(), z[1].toFloat(), x[2].toFloat(), y[2].toFloat(), z[2].toFloat()) }
        for ((name, hd, dn) in listOf(Triple("east_down40", 90.0, 40.0), Triple("south_level", 180.0, 5.0), Triple("feet", 90.0, 80.0))) {
            val b = android.graphics.Bitmap.createBitmap(540, 1170, android.graphics.Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(b); cv.drawColor(0xFF2B2622.toInt())
            drawQuads(cv, list, matrix(hd, dn), 0f, 0f, 1.4f, net.magnum.core.ArLens.focalPx(5.4f, 7.3f, 1170f), 540f, 1170f, 0); save("compass_ar_$name", b); assertTrue(inked(b) > 9000) }
    }
}
