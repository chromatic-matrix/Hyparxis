package net.magnum.arcana

import net.magnum.ui.legibleOnPanel
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import net.magnum.core.CoreDb
import org.junit.After
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Starts Arcana Magnum on the JVM (Robolectric) with the real core.sqlite and opens every screen: each Grimoire tile, every entity page,
 * every tarot card, pentacle, Goetic spirit, hymn and a spread of rituals, scrolling each list to its end. Any exception fails the build.
 */
private fun ComposeTestRule.pump(times: Int = 3) = repeat(times) { mainClock.advanceTimeBy(50); ShadowLooper.idleMainLooper() }
private fun SemanticsNodeInteraction.tap() = performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
private fun ComposeTestRule.texts(): Set<String> = onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
    .mapNotNull { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString(" ") { t -> t.text } }.toSet()
private fun ComposeTestRule.scrollAll(max: Int = 300): Int {
    val lists = onAllNodes(hasScrollToIndexAction()); if (lists.fetchSemanticsNodes().isEmpty()) return 0
    var list = lists.onFirst(); var n = 0; var again = 0
    while (n < max) {
        val r = runCatching { list.performScrollToIndex(n) }
        if (r.isFailure) { val e = r.exceptionOrNull()!!; if (e is IllegalArgumentException) break
            // the first list can be a row of chips that a finished load replaces: take the list that is there now, and only fail when that happens again and again
            if (e is AssertionError && "no longer in the tree" in e.message.orEmpty() && again++ < 3) { pump(3); if (onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().isEmpty()) return n; list = onAllNodes(hasScrollToIndexAction()).onFirst(); n = 0; continue }
            throw e }
        pump(2); n++
    }
    return n
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArcanaSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private fun resetDb() { CoreDb::class.java.getDeclaredField("inst").apply { isAccessible = true }.set(null, null); ArcanaNav.req.value = null }
    @Before fun before() { rule.runOnUiThread { ArcanaNav.stack.clear(); ArcanaNav.req.value = null }   // the kept back stack outlives an activity; each test starts at home
        rule.mainClock.autoAdvance = false; rule.pump(6) }
    @After fun after() { net.magnum.ui.DanielState.reset(); net.magnum.ui.CircleState.reset(); net.magnum.ui.GeniusState.reset(); net.magnum.ui.TelesmaticState.reset(); net.magnum.ui.CubeState.reset(); net.magnum.ui.LuckState.reset(); net.magnum.ui.FigureGalleryState.reset(); net.magnum.ui.HeptarchiaState.pick.value = null; net.magnum.ui.HeptarchiaState.open.value = false; resetDb(); TarotSession.forgetMemory(); GeoSession.reset(); KeySession.reset(); net.magnum.ui.RitualBrowserState.forgetMemory() }

    private val core get() = CoreDb.get(rule.activity)
    private fun show(s: Screen, what: String = s.toString()): Int = try {
        rule.runOnUiThread { ArcanaNav.req.value = s }; rule.pump(4); rule.scrollAll()
    } catch (e: Throwable) { throw AssertionError("screen failed: $what", e) }

    @Test fun homeTabsAndEveryTile() {
        assertTrue(rule.scrollAll() >= 3)
        var shown = rule.texts()
        listOf("Rituals", "Notes", "Library", "Grimoire").forEach { t ->
            try { rule.onAllNodes(hasText(t) and hasClickAction()).onLast().tap(); rule.pump(8)
                val now = rule.texts(); assertNotEquals("tab $t did not change the screen", shown, now); assertTrue("tab $t is empty", now.size >= 5); shown = now; rule.scrollAll(60) }
            catch (e: Throwable) { throw AssertionError("tab failed: $t", e) }
        }
        // every screen pushed below must replace what is on screen
        var last = rule.texts()
        fun opened(s: Screen) { show(s); rule.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().firstOrNull()?.let { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump() }
            val now = rule.texts(); assertNotEquals("screen $s did not open", last, now); last = now }
        show(Screen.AngelSquares); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump()
        assertTrue("Angel squares screen not shown", rule.onAllNodesWithText("Angel squares", ignoreCase = true).fetchSemanticsNodes().isNotEmpty())
        listOf(Screen.T777, Screen.Hymns, Screen.TarotHome, Screen.Geo, Screen.Pents, Screen.Prefs, Screen.Kameas, Screen.TarotGallery, Screen.OpenKey, Screen.Tree,
            Screen.Lang, Screen.Treasure, Screen.Skinner, Screen.Goetia, Screen.Olympic, Screen.Materia, Screen.IChing, Screen.Dreams, Screen.Seals, Screen.Runes, Screen.Sigil,
            Screen.Library, Screen.Symbols, Screen.Media, Screen.Psalter, Screen.Concord, Screen.FullTexts, Screen.Stars, Screen.AngelSquares, Screen.Talisman, Screen.Scrying, Screen.Amulets, Screen.SourceDiff,
            Screen.Booklet(1)).forEach { opened(it) }
    }

    @Test fun everyEntityPage() {
        var n = 0
        core.kinds().forEach { (k, _) -> show(Screen.Kind(k)); core.entities(k).forEach { e -> show(Screen.Ent(e.id), "entity ${e.id} ${e.name}"); n++ } }
        println("entity pages opened: $n"); assertTrue(n > 250)
    }

    @Test fun cardsPentaclesSpiritsHymnsFigures() {
        core.tarot().forEach { c -> show(Screen.Card(c[0], false), "card ${c[0]}") }
        show(Screen.Card(core.tarot().first()[0], true))
        core.pentacles().forEach { p -> show(Screen.Pent(p.planet, p.num), "pentacle ${p.planet} ${p.num}") }
        (1..72).forEach { show(Screen.Spirit(it), "spirit $it") }
        core.hymns().forEach { h -> h[0].toIntOrNull()?.let { show(Screen.Hymn(it), "hymn $it") } }
        core.geoFigures().forEach { f -> show(Screen.GeoFig(f.first), "geomancy ${f.first}") }
        core.skinnerTables().take(40).forEach { t -> show(Screen.SkinnerTbl(t.first), "skinner ${t.first}") }
        core.t777Rows().take(12).forEach { r -> show(Screen.T777Row(r.first, r.second), "777 row ${r.first}") }
    }

    @Test fun ritualsSpread() {
        val rs = core.rituals(); var n = 0
        rs.filterIndexed { i, r -> i % 6 == 0 || r.id.startsWith("MR-PLM-0004") || r.id.startsWith("MR-PLM-0015") || r.id.startsWith("MR-PLM-0032") || r.id.startsWith("MR-PLM-0034") || r.id.startsWith("MR-AST-00") }
            .forEach { r -> val items = show(Screen.Rit(r.id), "ritual ${r.id}"); n++
                if (n <= 3 || n % 100 == 0) {      // proof that the page on screen is this ritual's, not a stale one
                    rule.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().firstOrNull()?.let { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump() }
                    if (rule.onAllNodesWithText(r.name.take(18), substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty()) { rule.pump(8)   // a large page can need more frames
                        rule.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().firstOrNull()?.let { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(4) } }
                    if (rule.onAllNodesWithText(r.name.take(18), substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty()) {   // still composing (seen with very large pages): open it once more
                        show(Screen.Rit(r.id), "ritual ${r.id} (again)"); rule.pump(12)
                        rule.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().firstOrNull()?.let { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(6) } }
                    assertTrue("ritual ${r.id} '${r.name}' not on screen (items $items)", rule.onAllNodesWithText(r.name.take(18), substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) } }
        println("ritual pages opened: $n of ${rs.size}"); assertTrue(n > 150)
    }

    private fun has(text: String) = rule.onAllNodesWithText(text, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
    private fun press(text: String) { rule.onAllNodes(hasText(text) and hasClickAction()).onFirst().tap(); rule.pump(5) }
    private fun hold(label: String) { rule.onAllNodes(hasContentDescription(label, substring = true) and hasClickAction()).onFirst().tap(); rule.pump(4) }
    /** Scrolls the list until a clickable with this text is on screen, then presses it. */
    private fun findAndPress(text: String) {
        val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
        for (i in 0 until 80) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; rule.pump(2)
            if (rule.onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) { press(text); return } }
        fail("nothing to press called '$text'")
    }
    /** Pumps until [ready] (a screen that loads its data off the main thread), for at most about five seconds. */
    private fun loaded(ready: () -> Boolean) { repeat(600) { if (ready()) return; rule.pump(2); Thread.sleep(50) } }
    private fun seenSomewhere(text: String): Boolean {
        val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
        for (i in 0 until 120) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; rule.pump(2); if (has(text)) return true }
        return false
    }
    private fun freshTarot(): android.content.SharedPreferences { rule.runOnUiThread { ArcanaNav.req.value = Screen.Geo }; rule.pump(4); return rule.activity.getSharedPreferences("tarot", 0) }

    /** Owner's report of 1 Dec 2026 and the new method: today's card is drawn from the kept pack after the querent shuffles and cuts it. */
    @Test fun todaysCardIsShuffledCutAndTurnedUpByHand() {
        val prefs = freshTarot(); prefs.edit().clear().commit()
        show(Screen.TarotHome); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
        press("Shuffle and draw today's card")
        assertTrue("the shuffle screen did not open", has("Riffles 0 · packets turned round 0 · cuts 0")); assertTrue(has("formulate your question definitely"))
        rule.onAllNodes(hasText("Turn up the top card") and hasClickAction()).onFirst().assertIsNotEnabled()        // nothing can be turned up before a shuffle
        repeat(4) { press("Riffle") }; press("Turn some round"); press("Cut"); press("Cut for me")
        assertTrue("counts not shown", has("Riffles 4 · packets turned round 1 · cuts 1"))
        press("Turn up the top card")
        val v = prefs.all.entries.first { it.key.startsWith("day:") }.value.toString()
        assertTrue(v, v.endsWith("|true") || v.endsWith("|false"))
        assertTrue("the card's way up is not stated", has(v.substringBefore("|") + " · " + if (v.endsWith("|true")) "reversed" else "upright"))
        assertTrue("no receipt", has("Shuffled by your own hand: 4 riffles, 1 packet turned round, cut at"))
        val pack = net.magnum.core.Pack(core.tarot().map { it[0] }, prefs.getString("pack_v1", null)); assertFalse("the pack was not kept", pack.fresh)
        assertEquals(v.substringBefore("|"), pack.top(1).first().card)                                               // the card shown is the one on top of the kept pack
        assertEquals(v.endsWith("|true"), pack.top(1).first().reversed)

        // "for me": Waite's three shuffles and cuts
        freshTarot().edit().remove(prefs.all.keys.first { it.startsWith("day:") }).commit()
        show(Screen.TarotHome); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
        press("Shuffle and draw today's card"); press("Shuffle and cut three times for me")
        assertTrue(has("Riffles 12 · packets turned round 3 · cuts 3")); press("Turn up the top card")
        assertTrue(has("Shuffled and cut for you: 12 riffles, 3 packets turned round"))

        // reversed cards switched off: every card upright, however many times it is drawn
        net.magnum.arcana.TarotPack.setReversals(rule.activity, false)
        repeat(6) {
            val p = freshTarot(); p.all.keys.filter { it.startsWith("day:") }.forEach { k -> p.edit().remove(k).commit() }
            show(Screen.TarotHome); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
            press("Shuffle and draw today's card"); assertFalse("turning offered with reversals off", has("Turn some round"))
            press("Shuffle and cut three times for me"); press("Turn up the top card")
            assertTrue(p.all.entries.first { it.key.startsWith("day:") }.value.toString().endsWith("|false"))
        }
        assertEquals(0, net.magnum.arcana.TarotPack.load(rule.activity, core.tarot().map { it[0] }).reversedCount())
        net.magnum.arcana.TarotPack.setReversals(rule.activity, true)
    }

    @Test fun celticSpreadRunesIChingAndGeomancyAreCastAtTheQuerentsRelease() {
        freshTarot(); show(Screen.TarotHome)
        findAndPress("Shuffle and deal ten cards"); press("Shuffle and cut three times for me"); press("Deal the first 10 cards")
        assertTrue("ten positions not dealt", seenSomewhere("10. ")); assertTrue("no receipt for the spread", rule.activity.getSharedPreferences("tarot", 0).contains("pack_v1"))
        show(Screen.OpenKey); rule.scrollAll(30)

        show(Screen.Runes); findAndPress("Cast"); rule.scrollAll(8); hold("release to draw")
        rule.scrollAll(20); assertTrue("no runes drawn", has("Save to journal"))

        show(Screen.IChing); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
        repeat(6) { hold("release to throw the coins") }
        assertTrue("six coin lines not cast", has("Line 6: ")); assertTrue("no hexagram shown", seenSomewhere("Changing lines"))
        findAndPress("Yarrow stalks"); press("Cast all six for me")
        assertTrue("yarrow lines not counted out", has("stalks to the left")); assertTrue(has("laid aside"))

        show(Screen.Geo); findAndPress("Strike the lines for me"); assertTrue(has("Sixteen lines made")); rule.scrollAll(30)
    }

    @Test fun scryingSittingIsHeldAndRecorded() {
        show(Screen.Scrying); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
        assertTrue("the moment is not shown", has("Tattva in course")); assertTrue(has("planetary hour"))
        findAndPress("Tattva door"); press("Tejas"); assertTrue(has("Tejas: Fire. Symbol: a red triangle."))
        press("Begin the gaze"); assertTrue("the gaze did not open", has("Gaze at the symbol"))
        press("Next"); assertTrue(has("A white surface")); press("Next"); assertTrue(has("Close your eyes")); press("End and record")
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
        assertTrue("no record form", has("Record the sitting"))
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("a red door, then a desert at noon"); rule.pump()
        press("Save to the record")
        val saved = net.magnum.core.UserDb(rule.activity).list().first { it.kind == "Scrying" }
        assertTrue(saved.title, saved.title.startsWith("Tattva door: Tejas")); assertTrue(saved.notes.contains("a red door")); assertTrue(saved.sky, saved.sky.contains("tattva"))
        for (sp in listOf("Black mirror", "Crystal")) {
            findAndPress(sp); press("Begin the gaze")
            assertTrue(has("End and record")); press("End and record"); findAndPress("Discard")
        }
        assertTrue("methods from the books missing", rule.scrollAll(60) >= 18)
    }

    /** Swart's amulets: every kind listed, a planetary square drawn, re-added and compared with the square already in the app, and a making recorded. */
    @Test fun hebrewAmuletsSquaresAreDrawnCheckedAndCompared() {
        val d = net.magnum.ui.loadAmulets(rule.activity)!!
        assertTrue("items ${d.items.size}", d.items.size >= 200); assertTrue(d.names.size >= 150); assertTrue(d.items.all { it.pdf.isNotBlank() && it.printed.isNotBlank() })
        val grids = d.items.filter { it.grid != null }; assertEquals(31, grids.size); assertEquals(30, grids.count { it.ok })
        grids.filter { it.ok }.forEach { a -> val g = a.grid!!; val n = g.size                       // the sum is re-added here too, not taken from the file
            assertTrue(a.name, g.all { it.sum() == a.sum } && (0 until n).all { j -> g.sumOf { it[j] } == a.sum } && (0 until n).sumOf { g[it][it] } == a.sum && (0 until n).sumOf { g[it][n - 1 - it] } == a.sum) }
        assertEquals("one planetary square per planet at least", 7, d.items.filter { it.type == "magic_square" && it.planet.isNotBlank() }.map { it.planet }.toSet().size)
        show(Screen.Amulets)
        assertTrue(seenSomewhere("All ${d.items.size}")); findAndPress("Number squares 24"); press("Mars")
        assertTrue(seenSomewhere("4 shown")); findAndPress("Fifth-order square as given by Agrippa")
        assertTrue("sum not shown", seenSomewhere("every row, column and both diagonals add to 65")); assertTrue(seenSomewhere("The same arrangement as the Mars square already in this app."))
        findAndPress("Record that I made or used this")
        val e = net.magnum.core.UserDb(rule.activity).list().first { it.kind == "Amulet" }; assertEquals("Fifth-order square as given by Agrippa", e.title); assertTrue(e.notes, e.notes.contains("printed p."))
        findAndPress("Names ${d.names.size}"); assertTrue(seenSomewhere("${d.names.size} names"))
        val hits = d.names.count { it.name.lowercase().contains("sanoi") || it.role.lowercase().contains("sanoi") || it.kind.lowercase().contains("sanoi") }; assertTrue(hits in 1..10)
        seenSomewhere("Search name"); rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Sanoi"); rule.pump(4); assertTrue("search did not narrow the names", seenSomewhere("$hits names"))
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextClearance(); rule.pump(4)
        findAndPress("Amulets ${d.items.count { it.type == "amulet" }}"); assertTrue(rule.scrollAll(40) >= 5)
    }

    private fun backButton() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.pump(6) }
    private fun cardsOnTheTable(): List<String> = rule.onAllNodes(hasContentDescription("Card ", substring = true)).fetchSemanticsNodes()
        .mapNotNull { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription)?.firstOrNull() }.filter { Regex("^Card \\d+, ").containsMatchIn(it) }

    /**
     * Owner's report of 1 Dec 2026: in a reading, opening one card and pressing Back lost the reading, and the ten cards were shown without their names.
     * Now: every card on the table is named; a touched card opens over the reading; the card's full page and the Back button return to the same reading;
     * the reading is still there after the app's memory is gone; "Take the cards up" ends it.
     */
    @Test fun aReadingSurvivesLookingAtACardAndGoingBack() {
        freshTarot().edit().clear().commit(); TarotSession.forgetMemory()
        show(Screen.TarotHome)
        findAndPress("Shuffle and deal ten cards"); press("Shuffle and cut three times for me"); press("Deal the first 10 cards")
        val dealt = TarotSession.spread!!; assertEquals(10, dealt.size)
        assertTrue("the cross is not on screen", seenSomewhere("The cards as they lie"))
        val table = cardsOnTheTable(); assertTrue("cards are not named on the table: $table", table.size >= 6)
        table.forEach { d -> val n = Regex("^Card (\\d+), ").find(d)!!.groupValues[1].toInt(); val c = dealt[n - 1]
            assertTrue(d, d.endsWith(": ${c.card}, ${if (c.reversed) "reversed" else "upright"}")) }
        dealt.forEach { c -> assertTrue("${c.card} is not named in the list of the ten", seenSomewhere(c.card)) }          // all ten named, without opening any

        seenSomewhere("The cards as they lie")
        rule.onAllNodes(hasContentDescription("Card 3, ", substring = true) and hasClickAction()).onFirst().tap(); rule.pump(6)
        assertTrue("the card did not open over the reading", has("3 of 10")); assertTrue(has("Back to the reading")); assertTrue(has(dealt[2].card))
        press("Next →"); assertTrue(has("4 of 10")); assertTrue(has(dealt[3].card)); press("← Previous"); assertTrue(has("3 of 10"))
        press("Back to the reading"); assertFalse(has("3 of 10")); assertTrue("the reading is gone after closing the card", has("The cards as they lie"))

        rule.onAllNodes(hasContentDescription("Card 5, ", substring = true) and hasClickAction()).onFirst().tap(); rule.pump(6)
        press("The card's full page"); assertFalse("still on the reading", has("The cards as they lie"))                   // now on the card's own page
        backButton()                                                                                                          // the phone's Back button, as the owner pressed it
        assertEquals("the reading changed", dealt, TarotSession.spread)
        assertTrue("Back did not return to the reading", seenSomewhere("The cards as they lie")); assertEquals(table.toSet().size, table.toSet().intersect(run { seenSomewhere("The cards as they lie"); cardsOnTheTable().toSet() }).size)
        assertFalse("Back went to the home page", has("Hebrew amulets"))

        TarotSession.forgetMemory(); backButton(); show(Screen.TarotHome)                                                    // the app closed and opened again
        assertEquals("the reading was not kept on the phone", dealt, TarotSession.spread); assertTrue(seenSomewhere("The cards as they lie"))
        findAndPress("Take the cards up (end this reading)"); assertNull(TarotSession.spread); assertFalse(seenSomewhere("The cards as they lie"))
        assertFalse(rule.activity.getSharedPreferences("tarot", 0).contains("reading_v1"))
    }

    /** The same fault class elsewhere: a geomantic chart and an Opening of the Key in progress are still there after another page was opened over them. */
    @Test fun geomancyChartAndOpeningOfTheKeySurviveOpeningAnotherPage() {
        show(Screen.Geo); findAndPress("Strike the lines for me"); findAndPress("Cast from the lines below")
        val chart = GeoSession.chart; assertNotNull("no chart cast", chart)
        show(Screen.GeoFig(core.geoFigures().first().first)); backButton()
        assertSame("the chart was cast again or lost", chart, GeoSession.chart); assertTrue(seenSomewhere("Sixteen lines made"))
        backButton()
        show(Screen.OpenKey); KeySession.sig = core.tarot().map { it[0] }.first { it.startsWith("Queen") }; rule.pump(4)
        findAndPress("Begin: first operation"); val op = KeySession.op; val packs = KeySession.packs; assertTrue(op >= 0 && packs.isNotEmpty())
        show(Screen.Card(packs.first().first(), false)); backButton()
        assertEquals(op, KeySession.op); assertEquals(packs, KeySession.packs); assertTrue("the operation is not shown after Back", seenSomewhere("Start again"))
    }

    /**
     * RITUAL-NAV-001 acceptance (owner request, 2 Dec 2026): a category bar above the ritual list; a tab jumps to its section's heading;
     * the lit tab follows the list; search, filters and favourites combine; opening a rite and coming back, or the app's memory being
     * dropped, returns to the same place. A01-A05 and A07 are checked here; landscape, large fonts, TalkBack and speed need the phone.
     */
    @Test fun ritualCategoryBarJumpsFollowsFiltersAndRemembers() {
        val T = net.magnum.core.RitualTaxonomy; val st = net.magnum.ui.RitualBrowserState
        st.forgetMemory(); rule.activity.getSharedPreferences("rituals", 0).edit().clear().commit()
        val all = net.magnum.core.RiteFlags.visible(core.rituals(), false)   // the list hides flagged workings until the owner's switch is on (1.08)
        val secs = T.sections(all); val heads = T.headerIndices(secs)
        // A01: every rite is in exactly one section, none lost, none in "Other" without being visible there
        assertEquals(all.map { it.id }.sorted(), secs.flatMap { it.rites }.map { it.id }.sorted()); assertEquals(2209.coerceAtMost(all.size), secs.sumOf { it.rites.size }.coerceAtMost(2209))
        assertTrue("sections ${secs.map { it.category.key }}", secs.size >= 12); assertTrue(secs.all { it.rites.isNotEmpty() })
        rule.onAllNodes(hasText("Rituals") and hasClickAction()).onLast().tap(); rule.pump(8)
        run { var k = 0; while (k < 60 && !has("${all.size} rites in ${secs.size} sections")) { k++; Thread.sleep(250); rule.pump(4) } }   // the list is read off the main thread since 1.08
        assertTrue("count line not shown; on screen: " + rule.onAllNodes(hasText("rites", substring = true)).fetchSemanticsNodes().take(4).map { it.config.toString().take(90) }, has("${all.size} rites in ${secs.size} sections"))
        fun tab(i: Int) = rule.onNode(hasContentDescription("${secs[i].category.label}, ${secs[i].rites.size} rites. Jump to this section"))
        fun list() = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
        fun headingTop(i: Int) = rule.onAllNodesWithText(secs[i].category.about).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top
        val minTouch = with(rule.density) { 48.dp.toPx() }
        // A02 + A07: every tab is there, is at least 48 dp high, and takes its heading to the top of the list, below the bar and not behind it
        for (i in secs.indices) {
            tab(i).tap(); rule.pump(5); tab(i).assertIsSelected()
            val bar = tab(i).fetchSemanticsNode().boundsInRoot; assertTrue("tab ${secs[i].category.label} is ${bar.height} px high", bar.height >= minTouch - 1)
            val top = headingTop(i); assertNotNull("heading of ${secs[i].category.label} is not on screen after its tab was pressed", top)
            assertTrue("heading of ${secs[i].category.label} is behind the bar (top $top, bar bottom ${bar.bottom})", top!! >= bar.bottom - 1)
            assertTrue("heading of ${secs[i].category.label} is not at the top of the list (top $top, bar bottom ${bar.bottom})", top - bar.bottom < with(rule.density) { 90.dp.toPx() })
            (0 until secs.size).filter { it != i }.forEach { o -> assertFalse(rule.onAllNodes(hasContentDescription("${secs[o].category.label}, ${secs[o].rites.size} rites. Jump to this section") and isSelected()).fetchSemanticsNodes().isNotEmpty()) }
        }
        // A03: scrolling by hand moves the lit tab; quick taps end on the last one pressed
        val mid = secs.size / 2
        list().performScrollToIndex(heads[mid] + 2); rule.pump(5); tab(mid).assertIsSelected()
        list().performScrollToIndex(heads[1] + 1); rule.pump(5); tab(1).assertIsSelected()
        tab(2).tap(); tab(secs.size - 2).tap(); tab(4).tap(); rule.pump(6); tab(4).assertIsSelected(); assertNotNull(headingTop(4))
        // the section index does the same jump
        press("Sections ☰"); assertTrue(has("Jump to a section")); rule.onAllNodes(hasText("${secs[1].category.label}  ·  ${secs[1].rites.size}", substring = true) and hasClickAction()).onFirst().tap(); rule.pump(6)
        tab(1).assertIsSelected(); assertNotNull(headingTop(1)); assertFalse("the section index stayed open", has("Jump to a section"))

        // A05: search and filters combine; the count is the real one; nothing matching is said plainly and can be cleared
        val field = { rule.onAllNodes(hasSetTextAction()).onFirst() }
        field().performTextReplacement("jupiter"); rule.pump(6)
        val q = T.sections(all, net.magnum.core.RitualTaxonomy.Query(text = "jupiter")); val n = q.sumOf { it.rites.size }; assertTrue(n in 5 until all.size)
        assertTrue("count line wrong", has("$n of ${all.size} rites"))
        assertEquals(q.size, rule.onAllNodes(hasContentDescription("rites. Jump to this section", substring = true)).fetchSemanticsNodes().size)   // only sections that have results get a tab
        press("Filters"); press("Full text"); val nf = T.sections(all, net.magnum.core.RitualTaxonomy.Query(text = "jupiter", fullOnly = true)).sumOf { it.rites.size }; assertTrue(has("$nf of ${all.size} rites")); press("Full text"); press("Hide filters")
        // A04: open a rite and come back: same search, same count, same rite on screen
        val first = q.first().rites.first()
        run { var k = 0; while (k < 12 && rule.onAllNodes(hasText(first.name) and hasClickAction()).fetchSemanticsNodes().isEmpty()) { k++; runCatching { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(k) }; rule.pump(3) } }   // more sections now match, so the first rite can start below the fold
        rule.onAllNodes(hasText(first.name) and hasClickAction()).onFirst().tap(); rule.pump(8); assertFalse("the rite did not open", has("$n of ${all.size} rites"))
        backButton(); run { var k = 0; while (k < 60 && !has("$n of ${all.size} rites")) { k++; Thread.sleep(250); rule.pump(4) } }; assertTrue("search lost after Back", has("$n of ${all.size} rites")); assertTrue(has(first.name)); assertEquals(listOf(first.id), st.recent.take(1))
        // the app's memory is dropped (process gone): the place comes back from the phone
        rule.onAllNodes(hasText("Notes") and hasClickAction()).onLast().tap(); rule.pump(6); st.forgetMemory()
        rule.onAllNodes(hasText("Rituals") and hasClickAction()).onLast().tap(); rule.pump(8); run { var k = 0; while (k < 60 && !has("$n of ${all.size} rites")) { k++; Thread.sleep(250); rule.pump(4) } }; assertEquals("jupiter", st.query.text); assertTrue(has("$n of ${all.size} rites"))
        // favourites: a star on the row, then the filter
        rule.onAllNodes(hasContentDescription("Favourite: ${first.name}")).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.pump(4)
        assertEquals(setOf(first.id), st.favourites); press("Clear all"); assertTrue(has("${all.size} rites in ${secs.size} sections"))
        if (!has("★ Favourites 1")) press("Filters"); press("★ Favourites 1"); assertTrue(has("1 of ${all.size} rites")); press("Hide filters"); assertTrue(has(first.name)); press("Filters"); press("★ Favourites 1"); press("Hide filters")
        field().performTextReplacement("zzzzqqq"); rule.pump(6); assertTrue(has("No rites match")); press("Clear search and filters"); assertTrue(has("${all.size} rites in ${secs.size} sections"))
        println("ritual sections: " + secs.joinToString { it.category.label + " " + it.rites.size })
    }

    /** Latin, Arabic and Coptic in Languages (owner request, 2 Dec 2026): the counters give the known values on screen and the Heptameron's Latin can be read word by word. */
    @Test fun latinArabicAndCopticInLanguages() {
        show(Screen.Lang)
        findAndPress("Start"); assertTrue(seenSomewhere("Where to begin")); findAndPress("Arabic")
        assertTrue("Allah = 66 is not shown", seenSomewhere("= 66")); assertTrue(seenSomewhere("The twenty-eight letters")); assertTrue(seenSomewhere("ghayn"))
        findAndPress("Mansions"); assertTrue(seenSomewhere("al-Naʿāʾim")); assertTrue(seenSomewhere("Baṭn al-Ḥūt"))
        findAndPress("Latin"); assertTrue(seenSomewhere("Reading the conjurations"))
        val lat = net.magnum.ui.loadHeptameron(rule.activity).second.first { it.latin.isNotBlank() }.latin; val w = net.magnum.core.Latin.words(lat).first { net.magnum.core.Latin.gloss(it) != null }
        rule.onAllNodes(hasText("$w ") and hasClickAction()).onFirst().tap(); rule.pump(4); assertTrue("no gloss for $w", has("$w: ${net.magnum.core.Latin.gloss(w)!!.meaning}"))
        assertTrue(seenSomewhere("= ${net.magnum.core.Latin.agrippaSum("Iohannes")}")); assertTrue(seenSomewhere("Roman numerals")); assertTrue(seenSomewhere("1559"))
        findAndPress("Coptic"); assertTrue(seenSomewhere("The Coptic letters")); assertTrue(seenSomewhere("= 811"))
        findAndPress("Hebrew"); assertTrue(rule.scrollAll(20) >= 2)                                   // the tabs that were there before still open
    }

    @Test fun widgetAndRefresh() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val sh = org.robolectric.Shadows.shadowOf(android.appwidget.AppWidgetManager.getInstance(ctx))
        assertNotNull(sh.getViewFor(sh.createWidget(PracticeWidget::class.java, R.layout.arcana_widget_daily)))
        RefreshReceiver().onReceive(ctx, android.content.Intent(android.content.Intent.ACTION_BOOT_COMPLETED))
    }

    /** T-VIS-01: a theme pack changes the base colours and the settings that go with it, in one tap, and the default pack puts them back. */
    @Test fun themePacksChangeTheColoursAndCanBeUndone() {
        show(Screen.Prefs); assertEquals("midnight", net.magnum.core.Settings.pack); val gold = net.magnum.ui.Gold; val night = net.magnum.ui.Night
        assertTrue(has("Theme packs")); net.magnum.core.ThemePacks.ALL.forEach { assertTrue("pack not listed: ${it.label}", has(it.label)) }
        assertTrue(rule.onAllNodesWithContentDescription("Midnight Gold: in use").fetchSemanticsNodes().isNotEmpty())
        press("Use Temple of Kemet")
        assertEquals("kemet", net.magnum.core.Settings.pack); assertEquals("kemet", net.magnum.core.Settings.universe); assertEquals("cinzel", net.magnum.core.Settings.titleFont); assertEquals("Sun", net.magnum.core.Settings.theme)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFE8B84A), net.magnum.ui.Gold); assertEquals(androidx.compose.ui.graphics.Color(0xFF07101F), net.magnum.ui.Night)
        assertTrue(rule.onAllNodesWithContentDescription("Temple of Kemet: in use").fetchSemanticsNodes().isNotEmpty())
        press("Use Scriptorium"); assertEquals("classic", net.magnum.core.Settings.palette); assertEquals("garamond", net.magnum.core.Settings.font); assertEquals("kemet", net.magnum.core.Settings.universe)   // a pack leaves alone what it does not set
        show(Screen.TarotHome); show(Screen.Lang); show(Screen.Prefs)                                  // other screens still draw in the new colours
        press("Use Midnight Gold"); assertEquals("midnight", net.magnum.core.Settings.pack); assertEquals(gold, net.magnum.ui.Gold); assertEquals(night, net.magnum.ui.Night)
        assertEquals("lumiere", net.magnum.core.Settings.palette); assertEquals("nebula", net.magnum.core.Settings.universe)
        // the accent for a Saturn day is lifted to a readable heading colour; a Sun day's is left as it was
        val saturn = net.magnum.ui.PLANET_COLOR.getValue("Saturn"); val sun = net.magnum.ui.PLANET_COLOR.getValue("Sun")
        assertNotEquals(saturn, saturn.legibleOnPanel()); assertEquals(sun, sun.legibleOnPanel())
    }

    /** The Daniel almanac: today's lunar day, the year by its first weekday under each New Year, sky signs by Syriac month, and gaps said plainly. */
    @Test fun danielAlmanacShowsTodayTheYearAndTheSkySigns() {
        val d = net.magnum.ui.loadDaniel(rule.activity)!!; assertEquals(12, d.tables.size); assertNull("the illness table must stay out", d.tables.firstOrNull { it.printedAs.contains("Illness", true) })
        assertTrue(d.lunarDay(7)!!.gap); assertFalse(d.lunarDay(12)!!.gap); assertNull(d.lunarDay(31)); assertEquals(7, d.table("year_weekday")!!.rows.size)
        assertEquals(1, d.skySigns(4).first { it.first.id == "eclipse_moon" }.second.size); assertTrue(d.skySigns(7).first { it.first.id == "eclipse_moon" }.second.isEmpty())
        val today = java.time.LocalDate.now(net.magnum.core.Settings.current.zone); val F = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM yyyy")
        show(Screen.Daniel); assertTrue(seenSomewhere("Today's lunar day")); assertTrue(seenSomewhere("it is not a forecast"))
        val l = net.magnum.core.Daniel.lunarDay(today)!!; assertTrue(seenSomewhere("Day ${l.day} of ${l.monthName} ${l.year}"))
        assertTrue(seenSomewhere("This year entered on ${net.magnum.core.Daniel.yearEntry(net.magnum.core.Daniel.NewYear.TISHRIN, today)!!.format(F)}"))
        findAndPress("1 Kanun al-Thani (January)"); val jan = net.magnum.core.Daniel.yearEntry(net.magnum.core.Daniel.NewYear.JANUARY, today)!!
        assertTrue(seenSomewhere("This year entered on ${jan.format(F)}")); assertTrue(seenSomewhere(d.yearByWeekday(net.magnum.core.Daniel.weekdayName(jan.dayOfWeek))!!.says.take(40)))
        findAndPress("Nisan"); assertTrue(seenSomewhere(d.table("eclipse_moon")!!.rows.first { it.month == 4 }.says.take(40)))
        findAndPress("Tammuz"); assertTrue(seenSomewhere("No entry for Tammuz in this list: the list is incomplete in this translation."))
        val th = d.table("thunder")!!; findAndPress("▸ ${th.title}  (${th.rows.count { !it.gap }} entries, incomplete)"); assertTrue(seenSomewhere("Printed as: ${th.printedAs}".take(50))); assertTrue(seenSomewhere("Not in this translation."))
        backButton(); show(Screen.Daniel); assertEquals("the chosen New Year was forgotten", net.magnum.core.Daniel.NewYear.JANUARY, net.magnum.ui.DanielState.newYear.value)
        // name reckonings on the Arabic tab
        show(Screen.Lang); findAndPress("Arabic"); assertTrue(seenSomewhere("Name reckonings (Daniel almanac)"))
        rule.onAllNodes(hasSetTextAction() and hasText("Name, in Arabic letters")).onFirst().performTextInput("محمد"); rule.pump(4)
        assertTrue(seenSomewhere("Sign by the name: Scorpio")); assertTrue(seenSomewhere("Abjad 92, cast out by twelves"))
        rule.onAllNodes(hasSetTextAction() and hasText("Father's name, in Arabic letters")).onFirst().performTextInput("علي"); rule.pump(4)
        assertTrue(seenSomewhere("Planet by the two names: ♀ Venus"))
    }

    /** al-Buni's squares on the Arabic tab: every one is drawn, re-added, and compared with the traditional planetary square. */
    @Test fun buniSquaresAreDrawnCheckedAndCompared() {
        val sq = net.magnum.ui.loadBuniSquares(rule.activity); assertTrue(sq.size >= 9); assertTrue(sq.all { it.magic && it.normal && it.page.isNotBlank() && it.traditional.isNotBlank() })
        sq.forEach { s -> val n = s.order; val c = s.cells; assertEquals(n * (n * n + 1) / 2, s.constant)
            assertTrue((0 until n).all { i -> c[i].sum() == s.constant && (0 until n).sumOf { c[it][i] } == s.constant }) }
        assertEquals("the 3x3 is the traditional Saturn square", listOf(listOf(4, 9, 2), listOf(3, 5, 7), listOf(8, 1, 6)), sq.first { it.order == 3 }.cells)
        show(Screen.Lang); findAndPress("Arabic"); assertTrue(seenSomewhere("al-Būnī's number squares")); assertTrue(seenSomewhere("add to ${sq[0].constant}"))
        findAndPress("3×3"); assertTrue(seenSomewhere("add to 15")); assertTrue(seenSomewhere("traditional square of Saturn"))
        findAndPress("10×10"); assertTrue(seenSomewhere("add to 505")); assertTrue(seenSomewhere("No traditional planetary square of this order"))
    }

    /** The Heptameron circle: the hour now, the book's middle-circle order, a chosen day and hour, and the two season readings. */
    @Test fun heptameronCircleComposesTheHourAndLetsAnotherBeChosen() {
        val t = net.magnum.ui.loadCircleTables(rule.activity)!!; assertEquals(7, t.days.size); assertEquals(4, t.seasons.size); assertEquals(12, t.hourNames.size)
        show(Screen.Circle); assertTrue(seenSomewhere("1. Name of the hour")); assertTrue(seenSomewhere("9. Names of the sun and moon")); assertTrue(seenSomewhere("King of the air"))
        val sat = t.days.first { it.planet == "Saturn" }
        findAndPress(sat.day); findAndPress("D3")
        val c = net.magnum.core.HeptameronCircle.compose(t, "Saturn", 3, net.magnum.core.HeptameronCircle.seasonIndex(net.magnum.ui.CircleState.rule.value,
            net.magnum.core.AstroEngine().let { it.longitude("Sun", it.time(java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone))) }, java.time.LocalDate.now().monthValue))
        assertTrue(seenSomewhere("${sat.day}, day hour 3")); assertTrue(seenSomewhere(c.hourName)); assertTrue(seenSomewhere(c.king))
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump(3)      // the drawing is in the first section
        assertTrue("the drawing does not describe the chosen hour", rule.onAllNodes(hasContentDescription("Heptameron circle for the 3", substring = true)).fetchSemanticsNodes().isNotEmpty())
        findAndPress("Now"); assertNull(net.magnum.ui.CircleState.planet.value)
    }

    /** Dee's Heptarchia on the Enochian tab: the day's King and Prince, another day on request, and the 42 ministers' table. */
    @Test fun heptarchiaShowsTheDaysKingPrinceAndMinisters() {
        val h = net.magnum.ui.loadHeptarchia(rule.activity)!!; assertEquals(7, h.days.size)
        assertTrue(h.days.all { it.ministers.size == 6 && it.ministers.all { r -> r.length == 7 } && it.invitation.isNotBlank() })
        assertEquals(listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn"), h.days.map { it.planet })
        show(Screen.Lang); findAndPress("Enochian"); assertTrue(seenSomewhere("Heptarchia · "))
        findAndPress("Tue"); assertTrue(seenSomewhere("King BABALEL")); assertTrue(seenSomewhere("Prince BEFAFES"))
        findAndPress("▸ Forms and the 42 ministers"); assertTrue(seenSomewhere("THE 42 MINISTERS"))
        assertTrue(rule.onAllNodes(hasContentDescription("Table of the 42 ministers of Tuesday", substring = true)).fetchSemanticsNodes().isNotEmpty())
        findAndPress("Thu"); assertTrue(seenSomewhere("King BYNEPOR")); assertTrue(seenSomewhere("The Prince: life and breath"))
    }

    /** Warnock's natal test for every planet and the genius name, with the alphabet variants labelled. */
    @Test fun talismansForTheChartAndTheGeniusName() {
        val eng = net.magnum.core.AstroEngine(); val f = net.magnum.core.Genius.natalTest(eng, net.magnum.core.Natal.BIRTH, net.magnum.core.Natal.ASC)
        val nm = net.magnum.core.Genius.name(net.magnum.core.Genius.places(eng, net.magnum.core.Natal.BIRTH, net.magnum.core.Natal.ASC).list); assertEquals(5, nm.length)
        show(Screen.Genius); assertTrue(seenSomewhere("Which planetary talismans suit your chart"))
        f.forEach { assertTrue(it.planet, rule.onAllNodes(hasContentDescription("${it.planet} talisman: ${it.verdict}")).fetchSemanticsNodes().isNotEmpty()) }
        val al = net.magnum.core.Almuten.scores(net.magnum.core.Genius.places(eng, net.magnum.core.Natal.BIRTH, net.magnum.core.Natal.ASC).list,
            net.magnum.core.Almuten.PLANETS.associateWith { eng.longitude(it, eng.time(net.magnum.core.Natal.BIRTH)) }, net.magnum.core.Natal.ASC, null, null)
        assertTrue(seenSomewhere("Almuten figuris")); assertTrue(rule.onAllNodes(hasContentDescription("Almuten figuris: ${al[0].planet}")).fetchSemanticsNodes().isNotEmpty() || seenSomewhere("${al[0].planet}"))
        assertTrue(seenSomewhere(nm)); findAndPress("Hebrew, 22 letters (variant)"); assertTrue(seenSomewhere("This alphabet is a variant"))
        assertTrue(seenSomewhere(net.magnum.core.Genius.name(net.magnum.core.Genius.places(eng, net.magnum.core.Natal.BIRTH, net.magnum.core.Natal.ASC).list, net.magnum.core.Genius.Alphabet.HEBREW)))
    }

    /** The telesmatic image: the book's Sandalphon example and a name ending in EL. */
    @Test fun telesmaticImageFromAHebrewName() {
        val t = net.magnum.ui.loadTelesmatic(rule.activity)!!; assertEquals(22, t.size); assertNull(t.getValue("Daleth").attribute)
        show(Screen.Telesmatic); findAndPress("Example: Sandalphon"); assertTrue(seenSomewhere("Sex of the figure")); assertTrue(seenSomewhere("masculine (masculine 4.0"))
        assertTrue(seenSomewhere("Samekh: head")); assertTrue(seenSomewhere("Nun: feet"))
        assertTrue(seenSomewhere("Rose-cross sigil of the name")); assertTrue(seenSomewhere("start circle (Samekh)"))
        findAndPress("Clear"); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump(3)
        listOf("Gimel", "Beth", "Resh", "Yod", "Aleph", "Lamed").forEach { l -> rule.onAllNodes(hasText(" $l", substring = true) and hasClickAction()).onFirst().tap(); rule.pump(3) }
        assertTrue(seenSomewhere("Ends in EL"))
    }

    /** Psalms by need across the books (each book's use on its own card), Baal-Shem's uses under a psalm; withheld methods stay withheld. */
    @Test fun psalmFinderAndBaalShemUses() {
        val bs = loadBaalShem(rule.activity); assertTrue(bs.size >= 200); assertEquals(150, bs.map { it.psalm }.toSet().size)
        assertTrue(bs.filter { it.historical }.all { it.procedure.isBlank() })
        val uses = net.magnum.core.CoreDb.get(rule.activity).psalmUses(); assertTrue(uses.size >= 1500); assertEquals(150, uses.map { it.psalm }.toSet().size)
        show(Screen.PsalmFind); loaded { rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("miscarriage"); rule.pump(4)
        assertTrue(seenSomewhere("against miscarriage")); assertTrue(seenSomewhere("Psalm 1"))
        show(Screen.PsalmAt(91)); loaded { has("Psalm 91") }; assertTrue(seenSomewhere("Greek and Latin numbering")); assertTrue(seenSomewhere("Psalm 91"))
    }

    /** The Orphic hymns in two books: Taylor's text with its incense, Mastros's row beneath, joined by number. */
    @Test fun orphicHymnsSideBySide() {
        val core = net.magnum.core.CoreDb.get(rule.activity); val set = core.pairSet("orphic-hymns")!!
        val rows = net.magnum.core.SourcePairs.rows(set, core.pairedItems(set.id), core.sourcePairs(set.id))
        assertEquals(87, rows.count { it.paired }); assertTrue(rows.filter { !it.paired }.all { it.a == null || it.b == null })
        show(Screen.OrphicPair); loaded { has("87 paired") }; assertTrue(has("Orphic Hymns: two translations"))
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("8"); rule.pump(3); findAndPress("8. The Sun"); rule.pump(4)
        assertTrue(seenSomewhere("same hymn number (8)")); assertTrue(seenSomewhere("FRANKINCENSE"))
    }

    /** The Cube of Space: 22 letters placed, edges on two faces, a letter's details on tap. */
    @Test fun cubeOfSpacePlacesEveryLetter() {
        val c = net.magnum.ui.loadCube(rule.activity); assertEquals(22, c.size); assertEquals(12, c.count { it.kind == "edge" })
        c.filter { it.kind == "edge" }.forEach { e -> val (a, b) = net.magnum.ui.cubeSegment(e); assertEquals(2.0, Math.abs(a.first - b.first) + Math.abs(a.second - b.second) + Math.abs(a.third - b.third), 1e-9) }
        show(Screen.Cube); assertTrue(seenSomewhere("Drag to turn the cube")); findAndPress("Heh"); assertTrue(seenSomewhere("Aries")); assertTrue(seenSomewhere("4 The Emperor"))
    }

    /** Hekate's lunar month: tonight's phase goddess, the epithet cycle and the nine nights before the new moon. */
    @Test fun hekateMonthShowsTheNineNights() {
        val e = net.magnum.ui.loadHekateEpithets(rule.activity); assertEquals(27, e.size); assertEquals("BRIMO", e.first().name)
        show(Screen.Hekate); assertTrue(seenSomewhere("Deipnon")); assertTrue(seenSomewhere("Rite 9")); assertTrue(seenSomewhere("Selene"))
    }

    /** Luck: the Compilation's sign-to-day table (p. 8) as printed, and the screen's day and hours. */
    @Test fun luckTableAsPrinted() {
        val d = net.magnum.ui.loadLuck(rule.activity)!!; assertEquals(12, d.days.size)
        assertEquals(java.time.DayOfWeek.MONDAY, net.magnum.ui.luckyWeekday(d, "Leo")); assertEquals(java.time.DayOfWeek.SATURDAY, net.magnum.ui.luckyWeekday(d, "Gemini"))
        assertEquals(7, d.incense.size)
        show(Screen.Luck); assertTrue(seenSomewhere("Your sign's lucky day")); findAndPress("Leo"); assertTrue(seenSomewhere("Monday"))
    }

    /** Verified disagreements (Practical Elemental Magick) are shown with both versions; the Moses seals carry their 1910 conjurations. */
    @Test fun variantsAndSealsShown() {
        val v = net.magnum.ui.loadVariants(rule.activity); assertTrue(v.size >= 2); assertTrue(v.all { it.a.isNotBlank() && it.b.isNotBlank() })
        val l = net.magnum.ui.loadLuck(rule.activity)!!; assertEquals(6, l.seals.size); assertTrue(l.seals.all { it.optString("conjuration_verbatim").length > 40 })
        show(Screen.Variants); assertTrue(seenSomewhere("Version A")); assertTrue(seenSomewhere("metals"))
    }

    /** Figure Atlas: public-domain crops ship and decode; in-copyright figures carry only page + bbox (no image in the app). */
    @Test fun figureAtlasShipsOnlyPublicDomainCrops() {
        val f = net.magnum.ui.FigureAtlas.all(rule.activity); assertTrue(f.size > 100)
        assertTrue(f.filter { it.mode == "OWN_COPY" }.all { it.asset.isBlank() && it.bbox.size == 4 })
        val pd = f.first { it.mode == "BUNDLE" }; assertTrue(net.magnum.ui.FigureAtlas.bitmap(rule.activity, pd) != null)
        assertTrue(f.any { it.caption.contains("Pentacle of the Moon", true) })
        show(Screen.Figures); assertTrue(seenSomewhere("Figure Atlas"))
    }

    /** Enhanced figures: every bundled figure with an enhanced version decodes; enhanced is larger; the exact crop stays reachable. */
    @Test fun enhancedFiguresShipWithOriginals() {
        val f = net.magnum.ui.FigureAtlas.all(rule.activity)
        val e = f.filter { it.enh.isNotBlank() }; assertTrue("enhanced figures ship", e.size > 300)
        assertTrue(e.all { it.mode == "BUNDLE" && it.asset.isNotBlank() && it.enhNote.contains("re-") })
        val one = e.first { !it.review }
        val big = net.magnum.ui.FigureAtlas.bitmap(rule.activity, one, 4000)!!; val small = net.magnum.ui.FigureAtlas.bitmap(rule.activity, one, 4000, original = true)!!
        assertTrue(big.width * big.height >= small.width * small.height)
        assertTrue(f.filter { it.mode == "OWN_COPY" }.none { it.enh.isNotBlank() })   // nothing from in-copyright books ships
        assertTrue(net.magnum.ui.FigureAtlas.enhancementLabel(one).startsWith("AI-enhanced"))
    }

    /** Figure tools on a drawn ring: ink mask, vector trace to SVG, relief STL, print PDF, tracing score. */
    @Test fun figureToolsExport() {
        val bmp = android.graphics.Bitmap.createBitmap(200, 200, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp); c.drawColor(android.graphics.Color.WHITE)
        c.drawCircle(100f, 100f, 60f, android.graphics.Paint().apply { color = android.graphics.Color.BLACK; style = android.graphics.Paint.Style.STROKE; strokeWidth = 10f })
        val T = net.magnum.ui.FigureTools
        val m = T.inkMask(bmp); val ink = m.count { it }; assertTrue(ink in 2500..5500)
        val tr = T.trace(bmp); assertTrue("a ring traces to two loops", tr.loops.size >= 2)
        val svg = T.svg(tr, "Ring", "test"); assertTrue(svg.contains("fill-rule=\"evenodd\"") && svg.contains("Z"))
        val stl = T.stl(bmp, 40f, grid = 80); val n = java.nio.ByteBuffer.wrap(stl, 80, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).int
        assertEquals(84 + 50 * n, stl.size); assertTrue(n > 12000)
        // PdfDocument is a stub under Robolectric (always closed); the PDF path is exercised on the phone checklist.
        val onRing = listOf((0..60).map { i -> val a = i * Math.PI * 2 / 60; ((100 + 60 * Math.cos(a)) / 200).toFloat() to ((100 + 60 * Math.sin(a)) / 200).toFloat() })
        assertTrue(T.traceScore(bmp, onRing) > 0.9f)
        assertTrue(T.traceScore(bmp, listOf(listOf(0.5f to 0.5f, 0.02f to 0.02f))) < 0.5f)
        assertTrue(rule.activity.packageManager.resolveContentProvider(T.authority(rule.activity), 0) != null)
        // on-device upscaler: the model ships; on the JVM (no Android native LiteRT) it reports unavailable instead of crashing
        assertEquals(3_500_000.0, rule.activity.assets.open("sr/realesr_general_x4v3.tflite").use { it.readBytes().size }.toDouble(), 200_000.0)
        runCatching { net.magnum.ui.OnDeviceSR.available(rule.activity) }.onFailure { throw AssertionError("upscaler must fail soft", it) }
    }

    /** Study: every deck builds (777 columns, Goetia, mansions, Olympic spirits, scripts), the screen opens and a review grades a card. */
    @Test fun studyDecksAndReview() {
        val decks = net.magnum.ui.allStudyDecks(rule.activity, net.magnum.core.CoreDb.get(rule.activity)); val k = decks.associateBy { it.key }
        assertTrue(decks.size >= 30)
        assertEquals(72, k.getValue("goetia_names").cards.size); assertTrue(k.getValue("goetia_rank").cards.size >= 60)
        assertEquals(28, k.getValue("mansions").cards.size); assertEquals(7, k.getValue("olympic").cards.size)
        assertTrue(k.getValue("777_XIV").cards.size >= 20); assertTrue(k.getValue("777_XLII").cards.all { it.source.startsWith("Liber 777 col. XLII") })
        assertEquals(21, k.getValue("enochian").cards.size); assertEquals("enochian", k.getValue("enochian").cards[0].font)
        net.magnum.core.Study.CURRICULUM.forEach { m -> m.decks.forEach { d -> assertTrue("${m.key}: deck $d exists", d in k) } }
        show(Screen.Study); assertTrue(has("to review today"))
        rule.onNodeWithText("Tap to show the answer", substring = true).tap(); rule.pump(4); assertTrue(has("Good"))
        rule.onAllNodesWithText("Good", substring = true).onFirst().tap(); rule.pump(4)
        assertTrue(rule.activity.getSharedPreferences("study_state", 0).all.keys.any { it.startsWith("c:") })
    }

    /** Astrology toolkit: all three tabs open; a horary chart casts with its considerations; a person saves for synastry. */
    @Test fun astroToolkit() {
        show(Screen.AstroTools); val t0 = rule.texts().joinToString(" | ")
        assertTrue(t0, (has("Lunar return") || has("Solar return") || has("birth data")) && !has("Could not compute"))
        rule.onNodeWithText("Horary").tap(); rule.pump(4); rule.onNodeWithText("Cast the chart now", substring = true).tap(); rule.pump(6); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(3); rule.pump(4)
        assertTrue(has("Considerations before judgement")); assertTrue(has("radical"))
        net.magnum.core.AstroToolkit.People(rule.activity).save(net.magnum.core.AstroToolkit.Person("Test", java.time.ZonedDateTime.parse("1990-06-15T14:30-04:00[America/New_York]"), "NY", 40.7, -74.0))
        assertEquals("Test", net.magnum.core.AstroToolkit.People(rule.activity).all().single().name)
        rule.onNodeWithText("Synastry").tap(); rule.pump(4); assertTrue(has("kept on this phone only"))
        listOf("Parans" to "birth", "Transits" to "birth", "Releasing" to "birth").forEach { (tab, _) -> rule.onNodeWithText(tab).tap(); rule.pump(6)
            assertFalse("$tab failed", has("Could not calculate")) }
        rule.onNodeWithText("Transits").tap(); rule.pump(4); assertTrue(net.magnum.core.Natal.isSet.not() || has("Daily alert"))
        net.magnum.core.AstroToolkit.People(rule.activity).remove("Test")
    }

    /** Spreads: lists open; a physical draw is entered card by card and saved; two readings compare. */
    @Test fun spreadsPhysicalDrawAndCompare() {
        val st = net.magnum.core.Spreads.Store(rule.activity); st.readings().forEach { st.remove(it.id) }
        // order-dependent flake seen in 0.39 (passes alone): open the screen again until its heading shows
        var ok = false; repeat(4) { if (!ok) { show(Screen.Spreads); rule.pump(4); ok = has("Spreads from your books") } }
        assertTrue(ok)
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump(3)
        rule.onAllNodesWithText("Three cards", substring = true).onFirst().tap(); rule.pump(4)
        rule.onNodeWithText("I'm using my own cards", substring = true).tap(); rule.pump(4)
        listOf("The Star", "Ace of Cups", "Five of Swords").forEach { c -> rule.onNode(hasSetTextAction()).performTextReplacement(c); rule.pump(3)
            rule.onAllNodes(hasText(c) and hasClickAction() and !hasSetTextAction()).onFirst().tap(); rule.pump(3) }
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2); rule.pump(3); assertTrue(has("Past: The Star"))
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(5); rule.pump(3); assertTrue(has("At a glance"))
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(6); rule.pump(3)
        rule.onNodeWithText("Save the reading").tap(); rule.pump(3)
        val r = st.readings().single(); assertEquals(net.magnum.core.Spreads.Method.PHYSICAL, r.method); assertEquals("Five of Swords", r.cards[2].card)
        st.save(r.copy(id = r.id + 1, cards = listOf(net.magnum.core.Tarot.Drawn("The Star", true))))
        val c = net.magnum.core.Spreads.compare(st.readings()[0], st.readings()[1]); assertEquals(listOf("The Star"), c.shared)
        st.readings().forEach { st.remove(it.id) }
    }

    /** Divination journal: an I Ching cast by hand saves, appears in the journal, and takes an outcome; an oracle deck deals a spread. */
    @Test fun divinationJournalAndOwnCasts() {
        val db = net.magnum.core.UserDb(rule.activity); db.list().filter { it.kind in net.magnum.ui.DivinationJournal.KINDS }.forEach { db.delete(it.id) }
        show(Screen.IChing); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(3)
        rule.onNodeWithText("My own").tap(); rule.pump(3)
        listOf("7", "8", "9", "7", "8", "6").forEach { v -> rule.onAllNodes(hasText(v) and hasClickAction()).onFirst().tap(); rule.pump(2) }
        rule.pump(4); rule.scrollAll(); assertTrue(rule.texts().joinToString(" | "), has("Save to journal")); rule.onNodeWithText("Save to journal").tap(); rule.pump(3)
        val e = db.list().first { it.kind == "I Ching" }; assertTrue(e.notes.contains("entered by hand")); assertTrue(e.notes.startsWith("Lines 7 8 9 7 8 6"))
        show(Screen.DivJournal); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(3); assertTrue(has("Divination journal"))
        db.setOutcome(e.id, "came true in a week"); assertEquals("came true in a week", db.list().first { it.id == e.id }.outcome)
        val d = net.magnum.core.Spreads.parseDeck("Test oracle", "A — a\nB — b\nC — c\nD — d"); net.magnum.core.Spreads.Decks(rule.activity).save(d)
        show(Screen.Spreads); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump(3)
        rule.onNodeWithText("Test oracle").tap(); rule.pump(3); assertTrue(has("Delete this deck"))
        net.magnum.core.Spreads.Decks(rule.activity).remove("Test oracle"); db.list().filter { it.kind in net.magnum.ui.DivinationJournal.KINDS }.forEach { db.delete(it.id) }
    }

    /** Language tools: notariqon and temurah show; tracing scores a faithful trace high and a scribble low, in every script's font. */
    @Test fun languageToolsAndTracing() {
        show(Screen.Lang); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump(2)
        rule.onNodeWithText("Tools").tap(); rule.pump(4); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2); rule.pump(2)
        assertTrue(has("אגלא")); assertTrue(has("AtBash"))
        val P = net.magnum.ui.LetterPractice; val n = 240
        P.SCRIPTS.forEach { sc -> val tf = P.typeface(rule.activity, sc); val l = sc.letters.first()
            val m = P.glyphMask(l, tf, n); val buf = java.nio.ByteBuffer.allocate(n * n); m.copyPixelsToBuffer(buf); val a = buf.array()
            val dots = (0 until n * n).filter { (a[it].toInt() and 0xFF) > 96 }.map { listOf(androidx.compose.ui.geometry.Offset((it % n).toFloat(), (it / n).toFloat())) }
            assertTrue("${sc.label} $l renders", dots.size > 50)
            val good = P.score(l, tf, n, dots, 4f); val bad = P.score(l, tf, n, (0 until n step 12).map { y -> listOf(androidx.compose.ui.geometry.Offset(0f, y.toFloat()), androidx.compose.ui.geometry.Offset(n.toFloat(), y.toFloat())) }, 10f)
            assertTrue("${sc.label}: faithful ${good.total}", good.total >= 85); assertTrue("${sc.label}: scribble ${bad.total}", bad.total < 40) }
    }

    /** Audio studio: all three tabs open. */
    @Test fun audioStudioOpens() {
        show(Screen.Audio); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(2); assertTrue(rule.texts().joinToString(" | "), has("minutes"))
        rule.onNodeWithText("Soundscapes").tap(); rule.pump(3); assertTrue(has("Temple drone"))
        rule.onNodeWithText("Recordings").tap(); rule.pump(3); assertTrue(has("private storage"))
    }

    /** The Book of Thoth and Wen's glossary appear on card pages; the court spans are complete. */
    @Test fun thothLayer() {
        val src = core.tarotSources("Justice"); assertTrue(src.any { it.title.contains("Adjustment") && it.design.length > 100 })
        assertEquals(78, core.tarot().count { core.tarotSources(it[0]).any { s -> s.sourceId == "ARCHIVE-UPLD-2026E-01" } })
        assertTrue(core.tarotSources("The Fool").any { it.sourceId == "ARCHIVE-UPLD-2026E-03" })
        net.magnum.core.ThothCourts.SPANS.forEach { assertTrue(it.third, core.tarotCard(it.third) != null) }
        assertTrue(core.tarotSources("Two of Wands").first { it.sourceId == "ARCHIVE-UPLD-2026E-01" }.divinatory.startsWith("Book T, as Crowley printed it"))
        // owner ruling 6 Dec 2026: evocations without a closing get the licence to depart with its no-harm clause
        val closings = core.rituals().count { r -> r.record?.optString("closing")?.startsWith("Licence to depart") == true }
        assertTrue("closings $closings", closings >= 50)
    }

    /** Daily recitations: add one, count it through, and the day shows it done; the Images tab of the toolkit opens. */
    @Test fun recitationsAndImages() {
        val st = net.magnum.core.Recitation.Store(rule.activity); st.items().forEach { st.remove(it.id) }
        st.add(net.magnum.core.Recitation.Item(1, "Test litany", "", 3, net.magnum.core.Recitation.When.ANY))
        show(Screen.Recite); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(2); assertTrue(has("Test litany"))
        rule.onNodeWithText("Begin").tap(); rule.pump(3); repeat(3) { rule.onNodeWithText("of 3").tap(); rule.pump(2) }
        assertEquals(1, st.done(1)); st.remove(1)
        show(Screen.Recite); rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2); rule.pump(2)
        rule.onNodeWithText("From the books", substring = true).tap(); rule.pump(3)
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(5); rule.pump(2); assertTrue(has("Use this"))
        show(Screen.AstroTools); rule.onNodeWithText("Images").tap(); rule.pump(6); assertTrue(has("Paired images"))
    }

    /** The home is arranged in halls with inscriptions; the finder narrows them to matching tools; the wheel of the year is shown. */
    @Test fun hallsAndFinder() {
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(3); rule.pump(4); assertTrue(has("wheel of the year"))
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(4); rule.pump(4); assertTrue(has("THE ORACLE")); assertTrue(has("Fata viam invenient"))
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("rune"); rule.pump(4)
        assertTrue(has("Elder Futhark wheel")); assertFalse(has("THE ORACLE"))
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(""); rule.pump(4)
        for (i in 8..40) { runCatching { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(i) }; rule.pump(1) }
        assertFalse("a home tile is in no hall (audit F-14)", has("Further rooms"))
    }

    /** Ashman's 36 zones load; 5 October is Libra's second zone ruled by Aquarius (the book's own example); 25 December and 1 January fall in Capricorn's first. */
    @Test fun pastLifeZones() {
        val z = net.magnum.ui.loadPastLife(rule.activity); assertEquals(36, z.size)
        val l = net.magnum.ui.pastLifeZoneFor(z, 10, 5)!!; assertEquals("Libra Second Zone", l.zone); assertEquals("Aquarius", l.ruler)
        assertTrue(l.patterns.any { it.first == "Cold Shoulder" && it.third.isNotBlank() })
        assertTrue(net.magnum.ui.pastLifeZoneFor(z, 12, 25)!!.zone.startsWith("Capricorn")); assertTrue(net.magnum.ui.pastLifeZoneFor(z, 1, 1)!!.zone.startsWith("Capricorn"))
        (1..12).forEach { m -> (1..28).forEach { d -> assertNotNull("no zone for $m/$d", net.magnum.ui.pastLifeZoneFor(z, m, d)) } }
    }

    /** Vector fonts for the magical scripts load and map their letters. */
    @Test fun scriptFontsLoad() {
        listOf(net.magnum.ui.R.font.magus_theban, net.magnum.ui.R.font.magus_celestial, net.magnum.ui.R.font.magus_malachim, net.magnum.ui.R.font.magus_passage, net.magnum.ui.R.font.magus_enochian).forEach {
            val tf = androidx.core.content.res.ResourcesCompat.getFont(rule.activity, it); assertTrue(tf != null) }
        val p = android.graphics.Paint().apply { typeface = androidx.core.content.res.ResourcesCompat.getFont(rule.activity, net.magnum.ui.R.font.magus_celestial) }
        assertTrue(p.hasGlyph("א") && p.hasGlyph("ת") && p.hasGlyph("ך"))
        val t = android.graphics.Paint().apply { typeface = androidx.core.content.res.ResourcesCompat.getFont(rule.activity, net.magnum.ui.R.font.magus_theban) }
        assertTrue(t.hasGlyph("A") && t.hasGlyph("w") && t.hasGlyph("j"))
    }

    /** The 3D screens open and draw: orrery with real positions, Four Worlds with 777 colours. */
    @Test fun spaceScreens() {
        show(Screen.Orrery); assertTrue(has("Orrery")); assertTrue(has(" AU"))
        show(Screen.FourWorlds); assertTrue(has("The Four Worlds")); assertTrue(has("Atziluth"))
        show(Screen.Armillary); assertTrue(has("Armillary sphere")); assertTrue(has("ecliptic longitude"))
        // 0.36: drawn from spherical geometry (the Filament 3D version crashed on the owner's phone and was removed)
        val g = net.magnum.ui.ArmillaryGeometry
        assertEquals(Math.sin(Math.toRadians(g.OBLIQUITY)), g.ecliptic(90.0)[2], 1e-12)       // the solstice point sits 23.44° north
        assertEquals(0.0, g.ecliptic(0.0)[2], 1e-12); assertEquals(1.0, g.parallel(90.0, 0.0)[2], 1e-12)
        val v = g.view(doubleArrayOf(0.0, 0.0, 1.0), 0.0, 0.0); assertEquals(1.0, v[1], 1e-12)                  // the pole points up with no tilt
    }

    /** Encrypted backup: journals and settings survive a wipe and restore; the content database is not included. */
    @Test fun encryptedBackupRoundTrip() {
        val ctx = rule.activity; val p = ctx.getSharedPreferences("dream_journal_test", android.content.Context.MODE_PRIVATE)
        p.edit().putString("2026-12-03", "Saw a silver key").putInt("count", 3).putStringSet("tags", setOf("moon", "key")).commit()
        java.io.File(ctx.filesDir, "notes/practice.txt").apply { parentFile!!.mkdirs(); writeText("Hour of Venus: talisman consecrated") }
        val file = net.magnum.core.Backup.create(ctx, "correct horse".toCharArray())
        assertTrue(String(file).indexOf("Saw a silver key") < 0)
        p.edit().clear().commit(); java.io.File(ctx.filesDir, "notes/practice.txt").delete()
        assertTrue(runCatching { net.magnum.core.Backup.restore(ctx, file, "wrong pass".toCharArray()) }.isFailure)
        net.magnum.core.Backup.restore(ctx, file, "correct horse".toCharArray())
        assertEquals("Saw a silver key", p.getString("2026-12-03", null)); assertEquals(3, p.getInt("count", 0)); assertEquals(setOf("moon", "key"), p.getStringSet("tags", null))
        assertEquals("Hour of Venus: talisman consecrated", java.io.File(ctx.filesDir, "notes/practice.txt").readText())
    }
}
