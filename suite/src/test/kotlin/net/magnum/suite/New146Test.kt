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
import java.time.ZonedDateTime

/** 1.46: the wallpaper of the hour, cards taken out of the deck, the families of the gods, the Celtic letters, the galdrs, the Great Work, the scarabs and the layout of the day. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class New146Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun save(b: Bitmap, name: String) = File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "b_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(500) }; rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b)); save(b, name) } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 90000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun list(text: String) = rule.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(text, substring = true))
    private fun tap(text: String) = rule.onAllNodes(hasText(text, substring = true) and hasClickAction() and !hasSetTextAction()).onFirst().performScrollTo().performClick()
    private fun pack() { val src = File("/home/claude/ship/pack_oracle_deck"); val root = Packs.root(rule.activity); File(root, "data").mkdirs(); File(root, "art_hi").mkdirs(); File(src, "data/flowdeck.cards.json").copyTo(File(root, "data/flowdeck.cards.json"), true)
        val want = setOf("c0816", "c0817", "c0818", "c0819", "c0820", "c0821", "c0822", "c0011", "c0237", "c0519", "c0647", "c0727", "c0740", "c0479", "c0621", "c0236", "c0343"); val all = org.json.JSONObject(File(src, "data/flowdeck.cards.json").readText()).getJSONArray("cards")
        (0 until all.length()).map { all.getJSONObject(it) }.filterIndexed { i, c -> c.getString("id") in want || i % 25 == 0 }.forEach { c -> val p = c.getJSONArray("pics").getString(0); File(src, "art_hi/$p.webp").copyTo(File(root, "art_hi/$p.webp"), true) }; rule.runOnUiThread { Packs.generation.intValue++ }; rule.waitForIdle() }

    @Test fun wallpaper() { pack(); val ctx = rule.activity; Settings.load(ctx); val e = AstroEngine(); val day = java.time.LocalDate.of(2026, 12, 25); val hours = e.planetaryHours(day); assertEquals(12, hours.count { it.isDay }); assertEquals(0, HourWall.beadOf(hours[0])); assertEquals(0, HourWall.beadOf(hours[12])); assertEquals(11, HourWall.beadOf(hours[23]))
        HourWall.setFrom(ctx, HourWall.From.MINE); hours.take(14).forEach { h -> val s = HourWall.now(ctx, h.start.plusMinutes(3))!!; assertEquals(h.ruler, s.hour.ruler); val b = s.load(ctx, 600); assertNotNull("${h.ruler}: ${s.title}", b); b!!.recycle() }   // every hour of the day has a picture that opens
        CHALDEAN.forEach { p -> HourWall.setFrom(ctx, HourWall.From.CARDS); val l = HourWall.pool(ctx, p, true); assertTrue("$p ${l.map { it.first }}", l.isNotEmpty() && l[0].first.contains("Hour of")) }
        HourWall.setFrom(ctx, HourWall.From.MINE); HourWall.give(ctx, "Mercury", "stmt-l30", true); assertTrue(HourWall.pool(ctx, "Mercury", false).any { it.first == "Coding mastery" })
        listOf(0, 1, 6).forEach { i -> val b = Bitmap.createBitmap(540, 1170, Bitmap.Config.ARGB_8888); HourWall.paint(ctx, android.graphics.Canvas(b), 540, 1170, HourWall.now(ctx, hours[i].start.plusMinutes(3))); save(b, "wall_$i") }
        screen { HourWallScreen {} }; see("Use it as my wallpaper"); Thread.sleep(2500); shot("hourwall")
        val sv = org.robolectric.Robolectric.buildService(HourWallService::class.java).create().get(); assertNotNull(sv.onCreateEngine()) }

    @Test fun takingCardsOut() { pack(); val ctx = rule.activity; screen { FlowDeckScreen {} }; see("TODAY'S LAYOUT"); shot("oracle_today"); tap("All cards"); see("Painted twice"); tap("Painted twice"); see("Take this out"); shot("twice"); val m = FlowDeck.meanings(ctx); val before = m.apart.size
        tap("Take this out"); rule.waitUntil(20000) { FlowDeck.meanings(ctx).apart.size == before + 1 }; val gone = m.takenOut.first(); repeat(20) { assertTrue(gone in OracleTable.sittingOut(m, emptySet(), "")) }
        val pair = OracleTable.PAIRS.first { gone == it.first || gone == it.second }; val other = if (gone == pair.first) pair.second else pair.first; repeat(20) { assertFalse(other in OracleTable.sittingOut(m, emptySet(), "")) }
        rule.runOnUiThread { FlowDeck.takeOut(ctx, gone, false) }; assertEquals(before, m.apart.size) }

    @Test fun theLayoutOfTheDay() { val l = OracleDesk.library(rule.activity).spreads; assertTrue(l.size > 600); assertEquals("Opening a Gift", OracleDesk.ofDay(l, java.time.LocalDate.of(2026, 12, 25))!!.spread.name); val miss = (0 until 366).map { java.time.LocalDate.of(2028, 1, 1).plusDays(it.toLong()) }.filter { OracleDesk.ofDay(l, it) == null }; println("days without a layout: $miss"); assertTrue(miss.size <= 1)
        l.forEach { b -> assertTrue(b.spread.name, b.spread.positions.all { it.x in 0f..6.5f && it.label.isNotBlank() }) } }

    @Test fun families() { screen { WhoScreen {} }; see("figures, places and things"); rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Akhilleus"); see("Achilles"); tap("Achilles"); see("THE FAMILY"); shot("who_achilles"); list("BROTHERS AND SISTERS".takeIf { false } ?: "How is Achilles related"); tap("How is Achilles related"); see("The second")
        rule.onAllNodes(hasSetTextAction()).onLast().performTextInput("Zeus"); rule.waitForIdle(); tap("Zeus  ·  Greek"); see("great-grandson"); shot("who_road"); list("Who rules what"); tap("Who rules what"); see("the moon"); tap("the moon"); see("GODDESS OR GOD"); shot("who_moon") }

    @Test fun lettersAndChants() {
        listOf("who", "hourwall", "celtic", "galdr", "greatwork", "scarabs", "stones").forEach { id -> assertTrue(id, WORKSHOP_TOOLS.any { it.id == id } && WORKSHOP_GROUPS.any { id in it.second }) }
        screen { CelticScreen {} }; see("A name or a word"); rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Hyparxis"); rule.waitForIdle(); shot("ogham"); tap("The 24 staves"); see("Iolo Morganwg"); shot("coelbren"); tap("Cast the staves"); see("Draw the staves"); tap("Draw the staves"); see("KNOWLEDGE:"); shot("coel_cast"); tap("A Welsh name"); rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Pryderi"); see("ITS NUMBER IS 281"); see("Peredur"); shot("coel_name")
        screen { GaldrScreen {} }; see("Divination"); tap("Divination"); see("vitti hon ganda"); shot("galdr"); val apart = Galdrs.load(rule.activity).filter { it.apart }; assertEquals(4, apart.size)
        screen { GreatWorkScreen {} }; see("The Sun is here now"); shot("greatwork"); tap("The seven stars"); see("1. Saturn"); shot("stars"); tap("The tower"); see("Middle Pillar")
        screen { ScarabScreen {} }; see("of the Moon"); shot("scarab_day"); tap("Cast"); see("Draw from the pouch"); tap("Temple"); rule.waitForIdle(); tap("Draw from the pouch"); rule.waitForIdle(); shot("scarab_cast"); assertEquals(1, Scarabs.ofMoon(0.0)); assertEquals(30, Scarabs.ofMoon(359.9)); assertEquals(15, Scarabs.ofMoon(180.0)) }

    @Test fun stonesAndSymbols() { val ctx = rule.activity; screen { StoneScreen {} }; see("Throw the stones"); tap("Throw the stones"); rule.waitForIdle(); shot("stones"); tap("When?"); see("Throw one stone"); tap("Throw one stone"); rule.waitForIdle(); shot("stones_when"); tap("250 stones"); see("250 stones"); see("Adder stone")
        screen { androidx.compose.foundation.lazy.LazyColumn { item { SeenSection("c0001") } } }; see("WHAT DO YOU SEE IN IT?"); tap("Crown"); see("Unmark"); shot("seen"); SeenOn.mark(ctx, "c0002", "Crown", true); assertEquals(listOf("Crown" to 2), SeenOn.shared(ctx, listOf("c0001", "c0002", "c0003"))) }
}
