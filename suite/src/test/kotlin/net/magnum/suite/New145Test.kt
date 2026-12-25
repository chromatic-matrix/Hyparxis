package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.45: the oracle deck's reading table, the descent, the Bard's path, Raman's days, and the pictures of My talismans. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class New145Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 90000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun scrollTo(text: String) = rule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))

    private fun tap(text: String) = rule.onAllNodes(hasText(text, substring = true) and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
    private fun list(text: String) = rule.onAllNodes(hasScrollAction() and hasAnyDescendant(hasScrollAction()).not()).let { rule.onAllNodes(hasScrollToNodeAction()).onLast() }.performScrollToNode(hasText(text, substring = true))

    private fun reach(text: String) = rule.waitUntil(120000) { runCatching { list(text) }.isSuccess }
    @Test fun readsWithTheDeck() {
        val ctx = rule.activity; val src = File("/home/claude/ship/pack_oracle_deck"); org.junit.Assume.assumeTrue(File(src, "data/flowdeck.cards.json").isFile)
        val root = Packs.root(ctx); File(root, "data").mkdirs(); File(root, "art_hi").mkdirs(); File(src, "data/flowdeck.cards.json").copyTo(File(root, "data/flowdeck.cards.json"), true)
        val all = org.json.JSONObject(File(src, "data/flowdeck.cards.json").readText()).getJSONArray("cards"); (0 until all.length() step 15).forEach { i -> val p = all.getJSONObject(i).getJSONArray("pics").getString(0); File(src, "art_hi/$p.webp").copyTo(File(root, "art_hi/$p.webp"), true) }
        rule.runOnUiThread { Packs.generation.intValue++ }
        screen { FlowDeckScreen {} }; see("ALL LAYOUTS", 60000); shot("oracle_ask")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Will the shop do well this year?"); see("THIS SOUNDS LIKE"); shot("oracle_asked")
        list("Three cards"); tap("Three cards"); list("Shuffle and lay it"); tap("Shuffle and lay it"); see("Before you begin".uppercase()); rule.onNode(hasText("Shuffle and cut three times for me")).performScrollTo().performClick(); rule.waitForIdle()
        rule.onNode(hasText("Deal the first 3 cards")).performScrollTo().performClick(); see("Look at the pictures first"); shot("oracle_table")
        val d = OracleTable.store(ctx).draft()!!; assertEquals(3, d.cards.size); assertEquals(3, d.cards.map { it.card }.toSet().size); assertTrue(d.cards.none { it.card in FlowDeck.meanings(ctx).apart })
        list("Draw one card to explain"); tap("Draw one card to explain"); assertEquals(1, OracleTable.extras(ctx).size); assertTrue(OracleTable.extras(ctx)[0].card.card !in d.cards.map { it.card })
        list("THE PATTERN OF THE TABLE"); shot("oracle_pattern"); list("THE ROW AS ONE STORY"); list("The card on the bottom"); tap("The card on the bottom"); assertEquals(2, OracleTable.extras(ctx).size)
        list("Keep this reading"); tap("Keep this reading"); assertEquals(1, OracleTable.store(ctx).readings().size); assertTrue(net.magnum.core.UserDb(ctx).list().any { it.kind == "Oracle" && it.notes.contains("Tone:") })
        tap("Kept readings"); see("Three cards")
        val deck = FlowDeck.load(ctx)!!; val rq = net.magnum.core.ReaderRequest("What now?", "", "his own", "Three cards", "", d.cards.mapIndexed { i, c -> net.magnum.core.ReaderCard(OracleTable.key(deck, c.card), c.reversed, "place $i") }, "oracle", listOf("Tone: mixed."))
        screen { TarotReaderScreen(rq) {} }; see("THE TABLE"); list("Weave it into one reading".uppercase()); shot("oracle_reader"); assertFalse(ReaderPrompt.original(ctx, "oracle").contains("Waite"))
    }
    @Test fun aPersonFirst() { val deck = FlowDeck.Deck(FlowDeck.meanings(rule.activity).by.keys.map { FlowDeck.Card(it, it, "", listOf("x"), false) }, emptyList()); screen { OracleReadTab(deck) {} }; see("ALL LAYOUTS"); rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("should I kill myself"); see("call or text 988"); assertTrue(rule.onAllNodesWithText("Shuffle and lay it").fetchSemanticsNodes().isEmpty()) }

    @Test fun pathsAndDays() {
        listOf("descent", "bard").forEach { id -> assertTrue(id, WORKSHOP_TOOLS.any { it.id == id } && WORKSHOP_GROUPS.any { id in it.second }) }
        screen { DescentScreen {} }; see("At the threshold"); list("Go below".replace("Go below", "Through the next gate")); tap("Through the next gate"); see("Going down: gate 1 of 7"); shot("descent"); list("Turn back from here"); tap("Turn back from here"); see("Coming up: gate 7 of 7")
        screen { BardScreen {} }; see("1 OF 5: THE HOUSE IN THE LAKE"); list("Go on"); tap("Go on"); see("2 OF 5: THE CAULDRON"); shot("bard"); list("Walk the tale"); tap("The poems"); see("98 poems")
        screen { VedicDayScreen {} }; reach("TODAY AT SUNRISE"); reach("TARABALA"); reach("DAYS FOR AN UNDERTAKING"); rule.onAllNodes(hasText("Starting education") and hasClickAction()).onFirst().performScrollTo().performClick(); rule.waitForIdle(); see("His other conditions"); see("of the next sixty days"); rule.onNodeWithText("His other conditions", substring = true).performScrollTo(); shot("vedic_acts")
    }
    @Test fun talismansShow() { screen { MyTalismansScreen {} }; see("PIECE FOR THIS HOUR", 60000); Thread.sleep(3000); shot("mytalismans") }
}
