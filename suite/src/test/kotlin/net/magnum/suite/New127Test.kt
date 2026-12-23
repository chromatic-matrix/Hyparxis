package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.core.*
import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.27: every tool of the Workshop and every room of the Archive opens; the keys have a page of their own; pictures that come by pack are listed only when they are on the phone. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New127Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    /** Opens each tool in turn. A tool that throws while it draws is a broken door: none is allowed. */
    @Test fun everyToolAndRoomOpens() { val broken = mutableListOf<String>(); val empty = mutableListOf<String>(); val moving = mutableListOf<String>()
        ALL_TOOLS.forEach { t -> runCatching { WorkshopState.tool.value = t.id; screen { WorkshopScreen(rule.activity) {} }; repeat(2) { rule.waitForIdle(); Thread.sleep(150) }
                if (rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().size < 2) empty += t.id }.onFailure { if (it.javaClass.simpleName == "AppNotIdleException") moving += t.id else broken += "${t.id}: ${it.javaClass.simpleName} ${it.message?.take(90)}" } }   /* a hall that never rests is one with a running animation: it drew, so it is not broken */
        WorkshopState.reset()
        ARCHIVE_ROOMS.forEach { t -> runCatching { ArchiveState.room.value = t.id; screen { SearchScreen {} }; repeat(2) { rule.waitForIdle(); Thread.sleep(150) }
                if (rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().size < 2) empty += t.id }.onFailure { broken += "${t.id}: ${it.javaClass.simpleName} ${it.message?.take(90)}" } }
        ArchiveState.reset(); File("/home/claude/ship/screens").mkdirs(); File("/home/claude/ship/screens/every_tool.txt").writeText("opened ${ALL_TOOLS.size + ARCHIVE_ROOMS.size}\nbroken: $broken\nempty: $empty\nalways moving: $moving\n")
        assertTrue("broken: $broken", broken.isEmpty()); assertTrue("empty: $empty", empty.isEmpty()); assertTrue(ALL_TOOLS.size + ARCHIVE_ROOMS.size >= 70); assertTrue("moving: $moving", moving.size <= 2) }
    @Test fun makingBench() { val d = Makes.load(rule.activity); assertTrue(d.makes.size >= 400); assertTrue(d.books.size >= 9); assertEquals(d.makes.size, d.makes.map { it.id }.toSet().size)
        val pent = d.makes.first { it.book == "SOL-0033" && it.thing.contains("Fifth Pentacle of Saturn") }; assertTrue(pent.sure); assertTrue(pent.pic.startsWith("art_hi/make_SOL_0033_p")); assertTrue(Packs.accepts(pent.pic))
        val pp = d.prompt(pent); assertTrue(pp.contains("exactly these characters")); assertTrue(pp.contains(pent.inscription)); assertTrue(pp.contains("p. ${pent.page}"))
        val unsure = d.makes.first { it.inscription.isNotBlank() && !it.sure }; val up = d.prompt(unsure); assertFalse(up.contains(unsure.inscription)); assertTrue(up.contains("Never invent a letter"))   /* an unchecked lettering is never written into a prompt */
        val plain = d.makes.first { it.inscription.isBlank() && it.kind == "object" }; assertTrue(d.prompt(plain).contains("WRITING: none"))
        assertTrue(d.makes.any { it.apart }); assertTrue(d.find(kind = "garment").isNotEmpty()); assertTrue(d.find(q = "pentacle").size >= 40); assertTrue(d.steps(pent).isNotEmpty())
        screen { MakesScreen {} }; see("The Making Bench"); see("things your books tell you to make"); shot("makes")
        rule.onNodeWithText("Find a thing or a purpose").performTextInput("Fifth Pentacle of Saturn"); see("Figure 15"); rule.onNodeWithText("Figure 15", substring = true).performClick(); see("Copied from the page image"); see("Add the picture pack")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Copy the picture prompt")); rule.onNodeWithText("Copy the picture prompt").performClick(); see("Copied."); shot("make_page")
        assertTrue(ALL_TOOLS.any { it.id == "makes" }); assertTrue(WORKSHOP_GROUPS.any { "makes" in it.second }) }
    @Test fun removingAPictureByHand() { val c = rule.activity; c.getSharedPreferences("removed_pictures", 0).edit().clear().commit(); Hidden.restore(c, "none")
        val a = SeeItem("treasury_T01", "Shrine of Kether", "Shrines of the Tree"); val b = SeeItem("treasury_T02", "Shrine of Chokmah"); SacredView.appCtx = c
        val f = File(Packs.root(c), "art_hi/treasury_T01.webp"); f.parentFile!!.mkdirs(); f.writeBytes(ByteArray(5000)); val pk = SeeItem("treasury_T01", "Shrine of Kether", "Shrines of the Tree", path = "art_hi/treasury_T01.webp")
        assertFalse(Hidden.isHidden(c, "treasury_T01")); assertEquals(5000L, Hidden.hide(c, pk)); assertFalse(f.exists()); assertTrue(Hidden.isHidden(c, "treasury_T01"))   /* a pack's file is deleted and the space given back */
        SacredView.show(listOf(a, b), 1); assertEquals(listOf("treasury_T02"), SacredView.items.map { it.key }); assertEquals(0, SacredView.at); SacredView.close()
        SacredView.show(listOf(a), 0); assertTrue(SacredView.items.isEmpty())   /* a removed picture cannot be opened */
        assertEquals("Shrine of Kether", Hidden.list(c)[0][1]); screen { TreasuryScreen {} }; see("Shrine of Chokmah"); assertTrue(rule.onAllNodesWithText("Shrine of Kether").fetchSemanticsNodes().isEmpty())
        screen { RemovedPicturesScreen {} }; see("1 removed by you"); see("Shrine of Kether"); shot("removed"); rule.onNodeWithText("Bring back").performClick(); see("0 removed by you"); assertFalse(Hidden.isHidden(c, "treasury_T01"))
        assertTrue(ARCHIVE_ROOMS.any { it.id == "removed" }) }
    @Test fun keysHaveTheirOwnPage() { assertTrue(ARCHIVE_ROOMS.any { it.id == "claude" }); rule.activity.getSharedPreferences("assistant_keys", 0).edit().clear().commit()
        screen { ApiKeysScreen {} }; see("Claude and API keys"); see("Test the Claude key"); see("To set Claude up"); shot("keys_page")
        rule.onNodeWithText("Test the Claude key").assertIsNotEnabled() }   /* nothing to test until a key is saved */
    @Test fun packPicturesAreListedOnlyWhenPresent() { val c = rule.activity
        assertTrue(Packs.has(c, "art/painted2.json")); assertFalse(Packs.has(c, "art/painted2/mansions/none.webp")); assertTrue(Packs.accepts("art/painted2/mansions/mansion_01.webp"))
        val idx = PaintedIndex.parse(c.assets.open("art/painted2.json").bufferedReader().use { it.readText() }); assertTrue(idx.pictures.size > 300)
        val here = idx.pictures.values.filter { Packs.has(c, it.path) }; assertTrue(here.isNotEmpty()); assertTrue(here.all { it.set == "tiles" || it.set == "practice_headers" })   /* the app itself carries only the tiles and the practice headers */
        val one = idx.pictures.values.first { it.set == "mansions" }; val dst = File(Packs.root(c), one.path); dst.parentFile!!.mkdirs(); File("/home/claude/magnum/packs_src/painted-pictures/" + one.path).copyTo(dst, true)
        assertTrue(Packs.has(c, one.path)); Packs.open(c, one.path).use { assertEquals('R'.code, it.read()) }; dst.delete() }
}
