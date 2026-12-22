package net.magnum.suite

import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Flow pictures and films: found by the name of their job, films covering the view without stretching, and a real pack going in. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = android.app.Application::class)
class FlowArtTest {
    private fun pic(k: String) = PaintedPicture(k, "art/flow/$k.webp", "flow_x", k, "", "", "", "", 10, 20)
    @Test fun foundByJobName() {
        val ix = PaintedIndex(listOf("spirit__01_bael", "spirit__010_x", "psalm__001", "hall__today_day").associateWith { pic(it) }, emptyMap(), emptyList(), "")
        assertEquals("spirit__01_bael", FlowArt.find(ix, "spirit__01")!!.key); assertEquals("hall__today_day", FlowArt.find(ix, "hall__today-day")!!.key)
        assertEquals("psalm__001", FlowArt.find(ix, "psalm__001")!!.key); assertNull(FlowArt.find(ix, "spirit__0")); assertNull(FlowArt.find(null, "spirit__01")) }
    @Test fun filmCoversWithoutStretching() { for ((w, h) in listOf(1080 to 2340, 2340 to 1080, 700 to 700)) { val (sx, sy) = FlowArt.cover(720, 1280, w, h)
        assertEquals(720f / 1280f, (w * sx) / (h * sy), 0.001f); assertTrue(sx >= 0.999f && sy >= 0.999f) }; assertEquals(1f to 1f, FlowArt.cover(0, 0, 10, 10)) }
    @Test fun packsTakeFilmsButNothingElse() { assertTrue(Packs.accepts("film/loop__candle.mp4")); assertTrue(Packs.accepts("art/flow/x_1.webp")); listOf("film/../x.mp4", "film/a/b.mp4", "film/x.apk", "film/x.mp4.sh", "data/x.js").forEach { assertFalse(it, Packs.accepts(it)) } }
    @Test fun palaces() { val a = VisualPalaces.load(RuntimeEnvironment.getApplication()); assertEquals(21, a.size); assertTrue(a.all { it.places.size == 5 && it.plan.length > 40 }); assertEquals(21, a.map { it.key }.toSet().size) }
    @Test fun aRealFlowPack() { val zip = File(System.getenv("HYP_FLOW") ?: return); val c = RuntimeEnvironment.getApplication()
        val r = Packs.install(c, android.net.Uri.fromFile(zip)).getOrThrow(); println("FLOWPACK ${r.title}: ${r.files} files")
        val ix = Packs.data(c, "painted_add").map { PaintedIndex.parse(it.readText()) }.reduce { x, y -> PaintedIndex(x.pictures + y.pictures, x.sets + y.sets, x.streams, "") }
        ix.pictures.values.forEach { assertNotNull(it.key, Packs.file(c, it.path)); assertNotNull(it.key, Packs.file(c, "art_hi/${it.key}.webp")) }
        if (FlowArt.films(c).isNotEmpty()) { assertNotNull(FlowArt.film(c, "loop__candle")); assertNotNull(FlowArt.film(c, "film__enter-halls-of-amenti")); assertNotNull(ix.tool("heptarchia")); assertNotNull(ix.neter("Seshat")); assertNotNull(FlowArt.find(ix, "spirit__01")) }
        println("FLOWPACK pictures ${ix.pictures.size} films ${FlowArt.films(c).map(FlowArt::title)}") }
}
