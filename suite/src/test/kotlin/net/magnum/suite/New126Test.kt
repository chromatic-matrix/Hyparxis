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

/** 1.26: shadow work from two of the owner's books (the books' safeguards first), and the Treasury of pieces whose inscriptions were checked. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New126Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun shadowWork() { val d = ShadowWork.load(rule.activity); assertEquals(30, d.course.size); assertEquals((1..30).toList(), d.course.map { it.day }); assertTrue(d.prompts.size >= 200); assertTrue(d.spreads.size >= 19); assertTrue(d.works.size >= 90)
        assertTrue(d.gate.size >= 15); assertTrue(d.gate.none { it.second.startsWith("(reader") }); assertTrue(d.gate.any { it.second.contains("p17") }); assertTrue(d.prompts.all { it.page.isNotBlank() && it.text.isNotBlank() })
        assertNull(d.courseDay(0, 100)); assertEquals(1, d.courseDay(100, 100)!!.day); assertEquals(30, d.courseDay(100, 129)!!.day); assertNull(d.courseDay(100, 130)); assertEquals("50", d.daily!!.page)
        val w = d.works.first { it.warning.isNotBlank() && it.materials.isNotBlank() }; val st = d.steps(w); assertTrue(st[0].startsWith("Have ready")); assertTrue(st[1].startsWith("The book's caution")); assertTrue(st.size >= w.steps.size + 2)
        val ctx = rule.activity; ctx.getSharedPreferences("shadow_work", 0).edit().clear().commit(); java.io.File(ctx.filesDir, "shadow_journal.json").delete()
        screen { ShadowWorkScreen {} }; see("Read this first"); see("do not engage if emotionally fragile"); shot("shadow_gate")   /* nothing opens before the books' safeguards are read */
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("I have read this. Begin.")); rule.onNodeWithText("The app's own note", substring = true).assertExists(); rule.onNodeWithText("I have read this. Begin.").performClick()
        see("Begin the course today"); see("What bothers you in others today"); rule.onNodeWithText("Begin the course today").performClick(); see("DAY 1 OF 30"); see("vulnerable"); shot("shadow_today")
        ShadowJournal.add(ctx, "Q", "Knight, p. 180", "  an answer  "); assertEquals("an answer", ShadowJournal.all(ctx)[0].text); rule.onNodeWithText("Journal").performClick(); see("1 entries"); see("an answer")
        rule.onNodeWithText("Spreads").performClick(); see("Window of Tolerance"); rule.onNodeWithText("Window of Tolerance").performClick(); see("3 Panic"); shot("shadow_spread")
        assertTrue(ALL_TOOLS.any { it.id == "shadow" }); assertTrue(WORKSHOP_GROUPS.any { "shadow" in it.second }) }
    @Test fun treasury() { val ps = Treasury.load(rule.activity); assertTrue(ps.size >= 20); assertEquals(ps.size, ps.map { it.code }.toSet().size)
        ps.forEach { p -> assertTrue(p.file.startsWith("art_hi/treasury_")); assertTrue(Packs.accepts(p.file)); rule.activity.assets.open(p.thumb).use { assertTrue(p.code, it.available() > 8000) }   /* the small picture is in the app, the full one comes by pack */
            if (p.inscription.isNotBlank()) { assertTrue(p.code, p.checked.startsWith("Read letter by letter")); assertTrue(p.code, p.source.contains("p. ")) } }   /* writing only with a page and a check */
        val k = ps.first { it.code == "T01" }; assertEquals("אהיה", k.inscription); assertTrue(k.facts.any { it.first.startsWith("Perfume") && it.second.startsWith("Ambergris") }); assertEquals("ΑΒΛΑΝΑΘΑΝΑΛΒΑ", ps.first { it.code == "T10" }.inscription)
        val it3 = Treasury.item(ps.first { it.code == "T03" }); assertTrue(it3.credit.contains("smoothed")); assertEquals(2, it3.sections.size); assertTrue(Treasury.item(ps.first { it.code == "T14" }).sections.isEmpty())
        assertNotNull(it3.load!!(rule.activity)); assertFalse(Treasury.full(rule.activity, ps[0])); assertTrue(Treasury.item(ps[0], false).credit.contains("Treasury pack")); assertFalse(Treasury.item(ps[0], true).credit.contains("Treasury pack"))
        val st = ps.first { it.code == "M09" }; assertTrue(st.place); assertTrue(st.shows.startsWith("Stonehenge on Salisbury Plain")); assertTrue(Treasury.item(st).credit.contains("not a photograph")); assertTrue(st.source.contains("not from your books")); assertTrue(ps.none { it.code == "M07" || it.code == "M05" })   /* two held back for marks that look like writing */
        screen { TreasuryScreen {} }; see("Shrines of the Tree"); see("Shrine of Kether"); shot("treasury"); assertTrue(ALL_TOOLS.any { it.id == "treasury" }); assertTrue(WORKSHOP_GROUPS.any { "treasury" in it.second }) }
}
