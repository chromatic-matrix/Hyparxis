package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.ui.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The picture viewer and the Long Gallery with the real art, drawn and looked at; and the viewer's arithmetic. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SacredViewShotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String, dialog: Boolean = false) { val dir = File("/home/claude/ship/screens").apply { mkdirs() }
        rule.runOnUiThread { val v = if (dialog) org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView else rule.activity.window.decorView
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b)); File(dir, "v_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun settle(n: Int = 12) { repeat(n) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeBy(100) } }

    @Test fun viewerAndGallery() {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { net.magnum.core.Settings.effects = "off"; ArtSkin.setOn(rule.activity, true); PaintedPictures.ensure(rule.activity); SuiteNav.area.value = Area.WORKSHOP; WorkshopState.tool.value = "longgallery" }
        settle(25); shot("hall")
        rule.onNodeWithText("Decan faces").performClick(); settle(40); shot("hall_decans")
        rule.onNodeWithText("Picture ›").performClick(); settle(30); shot("hall_stood")
        val idx = PaintedPictures.index!!; val p = idx.decan("Leo", 1).first()
        rule.runOnUiThread { SacredView.show(p) }; settle(20); shot("viewer", true)
        assertTrue(SacredView.items.size > 30)
        rule.onNodeWithText("Read about it").performClick(); settle(8); shot("reading", true)
        rule.onNodeWithText("How each tradition pictures this face").assertExists()
        rule.runOnUiThread { SacredView.close(); WorkshopState.tool.value = "gallery" }; settle(20); shot("gallery")
        rule.runOnUiThread { ArtSkin.setOn(rule.activity, false); SuiteNav.reset() }
    }
    private fun calm(ms: Long = 600) { Thread.sleep(ms); rule.waitForIdle() }
    @Test fun sigilBench() {
        rule.runOnUiThread { net.magnum.core.Settings.effects = "off"; net.magnum.arcana.ArcanaNav.req.value = net.magnum.arcana.Screen.Sigil; SuiteNav.area.value = Area.GRIMOIRE }; calm(1500); shot("sigil_empty")
        rule.onNodeWithContentDescription("Statement").performTextInput("I am calm and clear in my work"); calm(1500)
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Draw it again")); calm(); shot("sigil_done"); rule.onNodeWithText("Complete. It holds still now", substring = true).assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Licence to depart")); calm(); shot("sigil_words")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Four-step gaze, three days")); calm(); rule.onNodeWithText("Four-step gaze, three days").performClick(); calm(); shot("sigil_rite")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Draw it again")); calm(); rule.onNodeWithText("Hold it still, full screen").performClick(); calm(2500); shot("sigil_still", true)
        rule.runOnUiThread { SuiteNav.reset() }
    }
    @Test fun packsTakeOnlyTheirOwnFiles() {
        assertTrue(Packs.accepts("art_hi/decan_leo_1_picatrix.webp") && Packs.accepts("art/painted2/muses/muse_calliope.webp") && Packs.accepts("data/painted_add.flow1.json"))
        listOf("../art/x.webp", "art/../../databases/x.json", "art_hi/x.dex", "lib/arm64/x.so", "data/x.sqlite", "/art/x.webp", "art//x.webp", "pack.json").forEach { assertTrue(it, !Packs.accepts(it)) }
        val ctx = rule.activity; val zip = java.io.File(ctx.cacheDir, "t.zip")
        java.util.zip.ZipOutputStream(zip.outputStream()).use { z -> fun put(n: String, b: ByteArray) { z.putNextEntry(java.util.zip.ZipEntry(n)); z.write(b); z.closeEntry() }
            put("pack.json", """{"id":"t1","title":"Test pack","version":"2"}""".toByteArray()); put("art_hi/zz_test.webp", ByteArray(64) { 7 }); put("../evil.json", ByteArray(8)); put("data/art_about.t1.json", """{"zz_test":{"t":"T","k":"K","s":[]}}""".toByteArray()) }
        val uri = android.net.Uri.fromFile(zip); assertEquals("Test pack", Packs.peek(ctx, uri)?.title)
        val info = Packs.install(ctx, uri).getOrThrow(); assertEquals(2, info.files); assertTrue(Packs.file(ctx, "art_hi/zz_test.webp") != null && !java.io.File(ctx.filesDir, "evil.json").exists())
        ArtAbout.reload(); assertEquals("T", ArtAbout.of(ctx, "zz_test")?.title); assertEquals(listOf("t1"), Packs.installed(ctx).map { it.id })
        Packs.remove(ctx, "t1"); assertTrue(Packs.file(ctx, "art_hi/zz_test.webp") == null && Packs.installed(ctx).isEmpty()); ArtAbout.reload()
    }
    /** A real pack file, when one is given in HYP_PACK: every picture is found, decodes and has its summary. */
    @Test fun aRealPackInstalls() {
        val f = java.io.File(System.getenv("HYP_PACK") ?: return); assertTrue(f.isFile); val ctx = rule.activity
        val info = Packs.install(ctx, android.net.Uri.fromFile(f)).getOrThrow(); ArtAbout.reload()
        val add = net.magnum.ui.PaintedIndex.parse(Packs.data(ctx, "painted_add").single().readText()); assertTrue(add.pictures.isNotEmpty())
        add.pictures.forEach { (k, p) ->
            assertTrue(p.set, p.set in add.sets); val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            Packs.open(ctx, p.path).use { android.graphics.BitmapFactory.decodeStream(it, null, o) }; assertTrue("$k small", o.outWidth > 0)
            android.graphics.BitmapFactory.decodeFile(ArtAbout.hiFile(ctx, k)!!.path, o); assertEquals("$k full size", p.w, o.outWidth)
            val a = ArtAbout.of(ctx, k); assertTrue("$k summary", a != null && a.sections.isNotEmpty()) }
        println("REALPACK ${info.title} ${info.files} files, ${add.pictures.size} pictures, sets ${add.sets.values}"); Packs.remove(ctx, info.id); ArtAbout.reload()
    }
    @Test fun penDrawsInOrderAndStops() {
        val prims = listOf(SigilFigure.Prim.Fill(0), SigilFigure.Prim.Poly(listOf(0f to 0f, 100f to 0f, 100f to 100f), false, 4f, 1), SigilFigure.Prim.Circle(50f, 50f, 10f, 2f, 1))
        assertEquals(1, SigilFigure.partial(prims, 0f).size)                                   // only the ground
        val half = SigilFigure.partial(prims, 100f / (200f + 62.83f)); assertEquals(2, half.size); assertEquals(100f, (half[1] as SigilFigure.Prim.Poly).pts.last().first, 0.5f); assertEquals(0f, (half[1] as SigilFigure.Prim.Poly).pts.last().second, 0.5f)
        assertTrue(SigilFigure.partial(prims, 1f) === prims)                                   // finished: the figure itself, unchanged, so it holds still
        val d = SigilRite.parse(java.io.File("../core/build-assets/sigil_rite.json").readText()); assertEquals(7, d.planets.size); assertTrue(d.rites.count { it.kind == "activate" } >= 3 && d.licence.contains("go in peace"))
        val c = SigilRite.charge(d.planets.getValue("Jupiter"), "I am calm", "So mote it be and no harm done"); assertTrue(c.startsWith("In the name of EL, God,") && c.endsWith("I am calm. So mote it be and no harm done."))
    }
    @Test fun arithmetic() {
        val o = SeeMath.clamp(Offset(500f, -9000f), 1000, 2000, 1f, 1000, 1000); assertEquals(0f, o.x, 0f); assertEquals(-1000f, o.y, 0f)
        assertEquals(250f, SeeMath.clamp(Offset.Zero, 500, 500, 1f, 1000, 1000).x, 0f)
        val c = Offset(300f, 400f); val z = SeeMath.zoom(Offset(100f, 100f), 1f, 2f, c); assertEquals(-100f, z.x, 0f)   // the point under the finger stays put
        assertEquals(0f, SeeMath.breath(0f), 0f); assertEquals(1f, SeeMath.breath(4f), 1e-4f)
        for (i in 0..9) { val q = HallMath.quad(i, 1f).map { HallMath.eye(it, HallMath.depth(i), if (i % 2 == 0) -1.5708f else 1.5708f) }; assertTrue(q[0].x < q[1].x && q[0].y < q[3].y && q.all { it.z > 0 }) }   // faced squarely: not mirrored, not upside down
        assertTrue(HallMath.clip(HallMath.quad(0, 1f).map { HallMath.eye(it, 60f, 0f) }).isEmpty())
    }
}
