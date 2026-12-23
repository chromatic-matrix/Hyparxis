package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.arcana.*
import net.magnum.core.*
import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.19: the jewel kit, the reader from the books, hypersigils and the weapon consecrations. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New119Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "y_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private val req = ReaderRequest("Should I open my own shop this spring?", "", "Golden Serpent, upgraded", "Three cards", "shuffled by hand", listOf(ReaderCard("The Star", false, "Past", "what has led here"), ReaderCard("Three of Swords", true, "Present", "where you stand"), ReaderCard("King of Cups", false, "Future", "where this leads", "Prince of Cups")))

    @Test fun everyCardHasEvidence() { val ev = TarotReader.load(rule.activity); val names = CoreDb.get(rule.activity).tarot().map { it[0] }; assertEquals(78, names.size)
        names.forEach { n -> val r = ev.cards.getValue(n); assertTrue(n, r.any { it.field == "meaning" }); assertTrue(n, r.any { it.field == "reversed" } || n == "x"); assertTrue(n, r.map { it.book }.distinct().size >= 5) }
        assertTrue(ev.differ.getValue("The Star").any { d -> d.what == "Hebrew letter" && d.sides.map { it.first }.toSet() == setOf("Heh", "Tzaddi") })
        assertTrue(ev.differ.getValue("Strength (Fortitude)").any { d -> d.what == "Number" && d.sides.map { it.first }.toSet() == setOf("8", "11") }) }
    @Test fun thePromptIsWhole() { val ev = TarotReader.load(rule.activity); val lines = TarotReader.select(ev, req, 6500); val p = TarotReader.prompt(ReaderPrompt.original(rule.activity), ev, req, lines)
        assertFalse(p.contains("{{")); req.cards.forEach { assertTrue(p.contains(it.card)) }; assertTrue(p.contains("DIFFER, Hebrew letter")); assertEquals(lines.indices.map { it + 1 }, lines.map { it.n }); assertTrue(p.length < 60_000)
        assertTrue("reversed text comes with a reversed card", lines.any { it.at == 1 && it.row.field == "reversed" })
        File("/home/claude/ship/screens/reader_prompt_example.txt").writeText(p)
        val small = TarotReader.select(ev, req, 4200, 1, 420); assertTrue(small.map { it.row.book }.distinct().size >= 4); val cp = TarotReader.cardPrompt(ev, req, small, 1); assertTrue("${cp.length}", cp.length < 9000) }
    @Test fun slipsAreCaught() { val ev = TarotReader.load(rule.activity); val l = TarotReader.select(ev, req, 6500); val a = l.first { it.at == 0 }.n; val b = l.first { it.at == 1 }.n; val c = l.first { it.at == 2 }.n
        assertEquals(emptyList<String>(), TarotReader.check("The Star brings hope [$a]. The Three of Swords speaks of loss [$b]. The King of Cups is subtle [$c].", l, req))
        assertTrue(TarotReader.check("The Star [9999]. Three of Swords, King of Cups.", l, req).any { it.contains("9999") }); assertTrue(TarotReader.check("The Star [$a]. Three of Swords [$b].", l, req).any { it.contains("King of Cups") })
        assertTrue(TarotReader.check("The Star [$a], Three of Swords [$b], King of Cups [$c] and the Ten of Wands.", l, req).any { it.contains("Ten of Wands") }); assertTrue(TarotReader.check("The Star brings hope [$b]. Three of Swords, King of Cups.", l, req).any { it.contains("different card") }) }
    @Test fun weaponsGoRound() { WorkingTemple.WEAPONS.forEach { w -> val a = WorkingTemple.consecrate(w).acts; val t = a.filterIsInstance<WorkingTemple.Trace>(); assertEquals(8 + 8 + 2 + 8, t.size)
        assertEquals(8, a.filterIsInstance<WorkingTemple.Vibrate>().count { it.word == w.name && it.say.startsWith("Charge") }); assertEquals(Pentagram.spirit(w.element == "Fire" || w.element == "Air", true), t[4].path) } }
    @Test fun reader() { screen { TarotReaderScreen(req) {} }; rule.waitUntil(20000) { rule.onAllNodesWithText("lines from", substring = true).fetchSemanticsNodes().isNotEmpty() }; shot("reader"); rule.onNode(hasScrollToIndexAction()).performScrollToIndex(6); shot("reader2") }
    @Test fun tree() { screen { TreeScreen(CoreDb.get(rule.activity), {}, { _, _ -> }, {}) }; shot("tree"); rule.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(3); shot("tree2") }
    @Test fun runes() { screen { Column { RuneWheel(null) {}; SacredNavBar(Area.WORKSHOP) {} } }; shot("runes") }
    @Test fun planet() { screen { SeptemRegnaScreen(CoreDb.get(rule.activity), Gold, "Mars") {} }; shot("planet") }
    @Test fun hypersigils() { val root = Packs.root(rule.activity); java.util.zip.ZipFile("/home/claude/ship/Hyparxis-pack-best-of-flow-1.zip").use { z -> z.entries().asSequence().filter { it.name.contains("hyper__wealth") || it.name.startsWith("data/") }.forEach { e -> File(root, e.name).apply { parentFile!!.mkdirs() }.outputStream().use { o -> z.getInputStream(e).copyTo(o) } } }
        val faces = Hypersigils.faces(rule.activity); assertTrue("${faces.size}", faces.size > 50)
        val sheet = Bitmap.createBitmap(2000, 800, Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(sheet); val names = listOf("wealth-1-seed", "wealth-2-root", "wealth-3-field", "wealth-4-crown", "wealth-5-whole")
        names.take(3).forEachIndexed { i, n -> val k = "hyper__$n".replace('-', '_'); val f = File(root, "art_hi/$k.webp"); if (f.exists()) cv.drawBitmap(Hypersigils.engrave(android.graphics.BitmapFactory.decodeFile(f.path), faces[k], "Wealth that stays", "Jupiter"), null, android.graphics.Rect((i % 3) * 660, 0, (i % 3) * 660 + 650, 650), null) else error(k) }
        File("/home/claude/ship/screens/y_plates.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
        PaintedPictures.reload(); Packs.generation.intValue++; screen { HypersigilsScreen {} }; shot("hyper") }
    @Test fun weaponRite() { screen { TempleScreen {} }; rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(hasText("for your dagger", substring = true)); shot("weapons") }
}
