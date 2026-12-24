package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.core.BradyStars
import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.38: the owner's own oracle deck from its pack, and Brady's stars with a computed place beside the printed figures. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New138Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun hisOracleDeck() {
        val ctx = rule.activity; screen { FlowDeckScreen {} }; see("The deck comes as a picture pack")
        val src = File("/home/claude/ship/pack_oracle_deck"); org.junit.Assume.assumeTrue(File(src, "data/flowdeck.cards.json").isFile)
        val root = Packs.root(ctx); File(root, "data").mkdirs(); File(root, "art_hi").mkdirs(); File(src, "data/flowdeck.cards.json").copyTo(File(root, "data/flowdeck.cards.json"), true)
        val all = org.json.JSONObject(File(src, "data/flowdeck.cards.json").readText()).getJSONArray("cards"); val first = (0 until 4).map { all.getJSONObject(it) }
        first.forEach { c -> val p = c.getJSONArray("pics").getString(0); File(src, "art_hi/$p.webp").copyTo(File(root, "art_hi/$p.webp"), true) }
        rule.runOnUiThread { Packs.generation.intValue++ }
        val d = FlowDeck.load(ctx)!!; assertEquals(4, d.cards.size); assertEquals(first[0].getString("title"), d.cards[0].title); assertEquals(1, FlowDeck.draw(d, 1, 5).size); assertNotNull(FlowDeck.bitmap(ctx, d.cards[0].pics[0], true))
        screen { FlowDeckScreen {} }; see("4 cards painted by you"); rule.onNode(hasText("All cards") and hasClickAction()).performClick(); see(d.cards[0].title); shot("flowdeck_all")
        val mean = FlowDeck.meanings(ctx); assertEquals(782, mean.by.size); assertEquals(7, mean.apart.size); assertEquals(3, mean.apart.values.count { it == "title" })
        val fake = FlowDeck.Deck(mean.by.keys.map { FlowDeck.Card(it, it, "", listOf("x"), false) }, emptyList())
        for (seed in 0L until 40L) org.junit.Assert.assertTrue(FlowDeck.draw(fake, 3, seed, mean.apart.keys).none { it.id in mean.apart })
        org.junit.Assert.assertEquals(775, FlowDeck.draw(fake, 999, 1L, mean.apart.keys).size)
        rule.onAllNodes(hasText(d.cards[0].title) and hasClickAction()).onFirst().performClick(); rule.waitForIdle()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("LIGHT AND SHADOW")); rule.onNode(hasScrollAction()).performScrollToNode(hasText("WHERE THIS READING COMES FROM")); shot("flowdeck_card")
    }
    @Test fun bradysStars() {
        val d = BradyStars.load(rule.activity); assertEquals(64, d.stars.size); val reg = d.stars.first { it.name == "Regulus" }
        val l = BradyStars.longitudeOn(reg, java.time.LocalDate.of(2026, 12, 24))!!; assertEquals(150.2, l, 0.1); assertTrue(BradyStars.place(l).contains("Virgo")); assertTrue(reg.earlier.any { it.startsWith("Robson") })
        assertNull(d.stars.first { it.name == "Facies" }.lon2000)
        assertTrue(WORKSHOP_TOOLS.any { it.id == "stars" })
        screen { StarsScreen {} }; see("64 stars from Brady"); rule.onNode(hasScrollAction()).performScrollToNode(hasText("Regulus") and hasClickAction() and !hasSetTextAction()); rule.onAllNodes(hasText("Regulus") and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
        see("THE OLDER WRITERS"); rule.onNode(hasScrollAction()).performScrollToNode(hasText("AS THE BOOK PRINTS IT")); shot("star_regulus")
        screen { StarsScreen {} }; rule.onNode(hasText("Parans of today, here") and hasClickAction()).performClick(); rule.waitUntil(120000) { rule.onAllNodesWithText("Turning the sky", substring = true).fetchSemanticsNodes().isEmpty() }; shot("parans_today")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("How this is reckoned", substring = true))
        val m = net.magnum.core.Myths.load(rule.activity); assertTrue(m.beings.any { it.conjectures.isNotEmpty() }); assertTrue(m.beings.any { it.headword })
    }
}
