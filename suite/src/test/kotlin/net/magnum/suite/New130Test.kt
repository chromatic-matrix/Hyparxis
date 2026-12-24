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

/** 1.30: who answers this need (sixteen books), the angel of a degree, three of nine, and the verse square by the key: each rule against the book's own printed case. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New130Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun theRules() { val d = Powers.load(rule.activity); assertTrue(d.books.size >= 16 && d.rows.size > 1200); assertEquals(d.rows.size, d.rows.map { it.id }.toSet().size)
        val t = d.triad!!; assertEquals(9, t.angels.size); assertEquals(84, t.ids.size)
        assertEquals("the book's example, pp. 59, 72", 1, t.number(listOf("Atuesuel", "Elubatel", "Ebuhuel"))); assertEquals(84, t.number(t.angels.takeLast(3))); assertNull(t.number(listOf("Elubatel", "Ebuhuel"))); assertNull(t.number(listOf("Elubatel", "Ebuhuel", "Nobody")))
        (1..84).forEach { n -> val names = t.names(n)!!; assertEquals(n, t.number(names)); val r = d.row(t.ids[n - 1])!!; assertTrue(r.who, r.who == "Collective $n: " + names.joinToString(", ")) }   /* all 84 as printed */
        val g = d.degrees!!; assertEquals(360, g.ids.size); assertEquals("the book's worked call, pp. 38, 42", "Biel", d.row(g.id(0, 1)!!)!!.who); assertEquals("Caiael", d.row(g.id(11, 30)!!)!!.who); assertNull(g.id(0, 31)); assertNull(g.id(12, 1))
        d.row(g.id(0, 1)!!)!!.let { r -> assertTrue(r.steps.size >= 8 && r.words.first().startsWith("Biel: BEE-EL") && r.words.contains("EE-AH-OH-EH") && r.pic.endsWith("_p43.webp")) }   /* the one method, kept once, reaches every angel */
        d.row(g.id(0, 27)!!)!!.let { r -> assertTrue("Aries 27: the name bar put right from the figure, the print kept", r.words.first().endsWith("טבאל") && r.pic.endsWith("_p95c.webp") && r.printedPic.endsWith("_p95.webp") && r.correction.contains("טוהאל")) }
        d.row(g.id(2, 19)!!)!!.let { r -> assertTrue("Gemini 19", r.who == "Chazael" && r.words.first().endsWith("חזיאל") && r.pic.endsWith("_p201c.webp") && r.printedPic.endsWith("_p201.webp")) }
        d.row(g.id(3, 9)!!)!!.let { r -> assertTrue("Cancer 9 follows its figure (owner, 24 Dec 2026): " + r.who + r.words, r.who == "Aphiel" && r.words.first().endsWith("עפיאל") && r.pic.endsWith("_p242c.webp") && r.printedPic.endsWith("_p242.webp") && r.correction.contains("Athiel") && r.correction.contains("עטיאל")) }
        d.row(g.id(11, 12)!!)!!.let { r -> assertTrue("Pisces 12 follows its figure: " + r.who + r.words, r.who == "Gobiel" && r.words.first().endsWith("גביאל") && r.pic.endsWith("_p736c.webp") && r.printedPic.endsWith("_p736.webp") && r.correction.contains("גוביאל")) }
        assertEquals("four corrected, no more", 4, d.rows.count { it.correction.isNotBlank() }); assertTrue("no page is left undecided", d.rows.none { it.altNote.isNotBlank() })
        val h = d.heads!!; assertEquals(360, h.ids.size); assertTrue("the book's own example, vol. 1 p. 14: 19 Gemini is Debam", d.row(h.id(2, 19)!!)!!.who.startsWith("Debam"))
        d.row(h.id(6, 8)!!)!!.let { r -> assertTrue(r.who + r.need, r.who == "Soteri" && r.need.contains("8 red candles") && r.words.first().contains("Sandalphon") && r.pic.endsWith("UNC_0006_p35.webp") && r.steps.isNotEmpty()) }
        assertTrue("marked heads are kept apart", d.row(h.id(7, 12)!!)!!.let { it.flagged && d.playerSteps(it).isEmpty() })
        d.rows.first { it.id == "THE-0027#0" }.let { r -> assertTrue("the activation sigil is with its rite (owner, 24 Dec 2026)", r.figs.single().let { it.page == 57 && it.pic.endsWith("THE_0027_p57.webp") && it.caption.contains("activation sigil") }) }
        assertTrue("every figure a rite points to has its page", d.rows.flatMap { it.figs }.let { f -> f.size > 150 && f.all { it.pic.matches(Regex("art_hi/make_[A-Z0-9_]+_p\\d+\\.webp")) } })
        assertEquals(0 to 1, g.at(0.0)); assertEquals(0 to 1, g.at(0.99)); assertEquals(0 to 2, g.at(1.0)); assertEquals(0 to 30, g.at(29.999)); assertEquals(1 to 1, g.at(30.0)); assertEquals(11 to 30, g.at(359.99)); assertEquals(0 to 15, g.at(374.42)); assertEquals(11 to 30, g.at(-0.5))
        val sleep = d.find("I can't sleep"); assertTrue(sleep.take(5).map { it.row.title }.toString(), sleep.take(5).any { it.row.title == "Obtain Peaceful Sleep and Dreams" })
        val money = d.find("money"); assertTrue(money.size > 20 && money.first().found == listOf("money")); assertTrue("a need word list reaches the books' other words", d.find("", need = "Money").size > money.count { it.found.isNotEmpty() })
        assertTrue(d.find("qqqqzz").isEmpty()); assertEquals(d.rows.size, d.find("").size); assertTrue(d.find("", showFlagged = false).none { it.row.flagged }); assertTrue(d.find("love", book = "THE-0009").all { it.row.book == "THE-0009" })
        assertTrue("no working aimed at self-harm is offered; a head that guards against it is not such a working", d.rows.none { "#h" !in it.id && Regex("suicid|self-harm", RegexOption.IGNORE_CASE).containsMatchIn(it.title + it.powers) })
        assertTrue(d.rows.filter { it.flagged || it.namedOnly }.all { d.playerSteps(it).isEmpty() }); d.row(g.id(0, 1)!!)!!.let { r -> val p = d.playerSteps(r); assertTrue(p.size == r.steps.size + 4 && p.takeLast(r.steps.size) == r.steps && p.any { it.contains("BEE-EL") }) }
        d.rows.filter { it.namedOnly }.let { n -> assertTrue(n.isNotEmpty() && n.all { it.steps.isEmpty() && it.prep.isEmpty() && it.spoken.isEmpty() && it.page.isNotBlank() }) }   /* named with aim and page; the preparation is not written out */
        val k = Wafq.keySquare(14294)!!; assertEquals(3566, k.key); assertEquals(0, k.remainder)
        assertEquals("cell for cell as printed, Red Magick p. 100", listOf(listOf(3572, 3569, 3578, 3575), listOf(3566, 3573, 3574, 3581), listOf(3568, 3571, 3576, 3579), listOf(3570, 3567, 3580, 3577)), k.quarters); assertTrue(k.quarters.all { it.sum() == 14294 })
        Wafq.keySquare(16787)!!.let { assertEquals("p. 96", 4189, it.key); assertEquals(1, it.remainder); assertEquals(16786, it.quarterSum) }; assertNull(Wafq.keySquare(33))
        assertEquals(66, Arabic.abjad("الله")) }

    @Test fun thePage() { screen { PowersScreen {} }; see("of your books, by what each is for"); see("What do you need?")
        rule.onNode(hasSetTextAction()).performTextInput("sleep"); see("Obtain Peaceful Sleep and Dreams"); see("found"); shot("powers_need")
        rule.onNodeWithText("Obtain Peaceful Sleep and Dreams").performClick(); see("Calm a period of broken sleep"); see("pp. 35-36"); shot("powers_rite")
        screen { PowersScreen {} }; see("Angel and head of a degree"); rule.onNode(hasText("Angel and head of a degree") and hasClickAction()).performClick(); see("Biel"); see("BEE-EL"); shot("powers_degree")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Tropical zodiac, as in your settings", substring = true)); see("A planet at 14°25′ is in the 15th degree"); shot("powers_chart")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Three of nine"))
        rule.onNode(hasText("Three of nine") and hasClickAction()).performScrollTo().performClick(); see("Choose three")
        listOf("Elubatel", "Ebuhuel", "Atuesuel").forEach { rule.onNode(hasText(it) and hasClickAction()).performClick(); rule.waitForIdle() }; see("Disruption of Reality in Financial Areas"); see("place among the 84"); shot("powers_three") }

    @Test fun squareByTheKey() { screen { SquareMakerScreen {} }; see("Square maker"); rule.onNode(hasSetTextAction()).performTextInput("14294")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Verse square by the key", substring = true)); see("gives the key 3566"); see("top 3572 · left 3569 · right 3578 · bottom 3575"); shot("square_key") }
}
