package net.magnum.astra

import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.compose.runtime.MutableState
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import net.magnum.core.CoreDb
import net.magnum.ui.BehenianState
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** Starts Astra Operandi on the JVM (Robolectric) with the real core.sqlite: every tab, every sub-screen, both widgets. Any exception fails the build. */
private fun ComposeTestRule.pump(times: Int = 3) = repeat(times) { mainClock.advanceTimeBy(50); ShadowLooper.idleMainLooper() }
private fun SemanticsNodeInteraction.tap() = performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
private fun ComposeTestRule.texts(): Set<String> = onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
    .mapNotNull { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString(" ") { t -> t.text } }.toSet()
private fun ComposeTestRule.scrollAll(max: Int = 300): Int {
    val lists = onAllNodes(hasScrollToIndexAction()); if (lists.fetchSemanticsNodes().isEmpty()) return 0
    val list = lists.onFirst(); var n = 0
    while (n < max) {
        val r = runCatching { list.performScrollToIndex(n) }
        if (r.isFailure) { val e = r.exceptionOrNull()!!; if (e is IllegalArgumentException) break else throw e }
        pump(2); n++
    }
    return n
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AstraSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Before fun before() { rule.mainClock.autoAdvance = false }
    @After fun after() { CoreDb::class.java.getDeclaredField("inst").apply { isAccessible = true }.set(null, null) }

    private fun waitForSky() {
        repeat(600) {                                   // the day's codex is computed off the main thread
            rule.mainClock.advanceTimeBy(50); Thread.sleep(50); ShadowLooper.idleMainLooper()
            if (rule.onAllNodesWithText("Calculating the sky…").fetchSemanticsNodes().isEmpty() && rule.onAllNodesWithText("Ledger").fetchSemanticsNodes().isNotEmpty()) return
        }
        fail("the sky never loaded")
    }
    private fun settle(ms: Long = 1500) { val end = System.currentTimeMillis() + ms; while (System.currentTimeMillis() < end) { rule.pump(1); Thread.sleep(40) } }

    @Test fun everyTab() {
        waitForSky()
        var shown = rule.texts(); assertTrue("Today is empty", shown.size > 15)
        listOf("Hours", "Moon", "Elect", "Rituals", "Ledger", "Today").forEach { t ->
            try { rule.onAllNodes(hasText(t) and hasClickAction()).onLast().tap(); settle(if (t == "Elect") 6000 else 1200)
                val now = rule.texts(); assertNotEquals("tab $t did not change the screen", shown, now); assertTrue("tab $t is nearly empty: $now", now.size > 8); shown = now
                rule.scrollAll() }
            catch (e: Throwable) { throw AssertionError("tab failed: $t", e) }
        }
    }

    @Test fun everySubScreen() {
        waitForSky()
        val screens: List<Pair<String, MutableState<Boolean>>> = listOf("Settings" to SettingsState.open, "Concordance" to ConcordState.open, "Angel squares" to SquaresState.open,
            "Talisman election" to TalismanState.open, "Full texts" to TextsState.open, "Forecast" to ForecastState.open, "Extended chart" to ExtendedChartState.open,
            "Read my chart" to ChartReadState.open, "My library" to LibState.open, "Lexicon" to LexiconState.open, "Behenian stars" to BehenianState.open, "Words of power" to net.magnum.ui.WordsState.open, "Intent studio" to net.magnum.ui.IntentState.open, "Circle of art" to net.magnum.ui.ArtCircleState.open, "Solomon's spirits" to net.magnum.ui.SolomonState.open, "Long operations" to net.magnum.ui.OperationState.open, "Liber Resh" to net.magnum.ui.LiberReshState.open, "Resting until" to net.magnum.ui.AftercareState.open,
            "Lunar mansions" to MansionState.open, "Year ahead" to YearState.open, "Chart wheel" to ChartState.open, "Scrying" to ScryState.open, "Hebrew amulets" to AmuletState.open, "House systems" to HousesState.open, "Daniel's almanac" to net.magnum.ui.DanielState.open, "Heptameron circle" to net.magnum.ui.CircleState.open, "Planetary condition" to net.magnum.ui.ConditionState.open, "Talismans for your chart" to net.magnum.ui.GeniusState.open)
        val home = rule.texts()
        screens.forEach { (name, st) ->
            try { rule.runOnUiThread { st.value = true }; settle(if (name in setOf("Forecast", "Talisman election", "Year ahead", "Behenian stars")) 5000 else 1000)
                val now = rule.texts(); assertNotEquals("$name did not open", home, now); assertTrue("$name is nearly empty: $now", now.size >= 3)
                rule.scrollAll(); rule.runOnUiThread { st.value = false }; rule.pump(3) }
            catch (e: Throwable) { throw AssertionError("screen failed: $name", e) }
        }
    }

    @Test fun widgetsAndChimes() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sh = org.robolectric.Shadows.shadowOf(AppWidgetManager.getInstance(ctx))
        assertNotNull(sh.getViewFor(sh.createWidget(HourWidget::class.java, R.layout.widget_hour)))
        assertNotNull(sh.getViewFor(sh.createWidget(LunarWidget::class.java, R.layout.widget_daily)))
        ChimeReceiver().onReceive(ctx, Intent(Intent.ACTION_BOOT_COMPLETED))
    }

    /** al-Buni's mansions: 28 letters in the eastern abjad order on the dial, the mansion's own nature and its letter's element shown apart. */
    @Test fun buniMansionsShowTheLetterAndKeepTheTwoBooksApart() {
        val b = net.magnum.ui.loadBuniMansions(rule.activity); assertEquals(28, b.size); assertEquals((1..28).toList(), b.map { it.n })
        assertEquals("ابجدهوزحطيكلمنسعفصقرشتثخذضظغ", b.joinToString("") { it.letter }); assertEquals(200, b[19].value)
        assertTrue(b.all { it.letterElement.isNotBlank() && it.letterAngel.isNotBlank() && it.page.isNotBlank() }); assertEquals(1, b.count { it.angel.isNotBlank() })
        assertTrue("mansion 20's own nature and its letter's element are different statements", b[19].nature.contains("fiery") && b[19].letterElement == "water")
        rule.runOnUiThread { MansionState.open.value = true }; rule.pump(8)
        val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst(); var seen = false
        for (i in 0 until 12) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; rule.pump(2)
            if (rule.onAllNodesWithText("By its letter", substring = true).fetchSemanticsNodes().isNotEmpty()) { seen = true; break } }
        assertTrue("the al-Buni section is not on the mansion screen", seen)
        rule.runOnUiThread { MansionState.open.value = false }; rule.pump(4)
    }

    /** T-UX-01: an election search is kept while a sub-screen is open over the Elect tab; coming back shows it at once and does not search again. */
    @Test fun electResultsSurviveOpeningAnotherScreen() {
        waitForSky(); ElectState.kept.clear(); ElectState.searches = 0
        rule.onAllNodes(hasText("Elect") and hasClickAction()).onLast().tap(); settle(8000)
        assertEquals("one search for the first visit", 1, ElectState.searches); assertEquals(1, ElectState.kept.size)
        val before = rule.texts(); assertTrue("no results on screen: $before", before.size > 8)
        rule.runOnUiThread { ScryState.open.value = true }; settle(600); assertNotEquals(before, rule.texts())
        rule.runOnUiThread { ScryState.open.value = false }; settle(300)
        assertEquals("the search was repeated after coming back", 1, ElectState.searches)
        assertEquals("the results shown after coming back are not the ones kept", before, rule.texts())
        rule.onAllNodes(hasText("Hours") and hasClickAction()).onLast().tap(); settle(800)
        rule.onAllNodes(hasText("Elect") and hasClickAction()).onLast().tap(); settle(300)
        assertEquals("changing tab and returning repeated the search", 1, ElectState.searches)
    }

    /** Firdaria on the Today tab: the period in force, a sect choice, and the whole 75-year table with the undivided Nodes. */
    @Test fun firdariaShowsThePeriodInForceAndTheWholeTable() {
        waitForSky(); FirdariaState.sect.value = null; FirdariaState.all.value = false
        fun find(t: String): Boolean { rule.pump(2); if (rule.onAllNodesWithText(t, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return true
            val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()      // Today is a plain scrolling column: everything is in the tree at once
            for (i in 0 until 60) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; rule.pump(2)
                if (rule.onAllNodesWithText(t, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return true }
            return false }
        assertTrue("no Firdaria card on Today", find("Firdaria (medieval planetary periods)"))
        val today = java.time.LocalDate.now(net.magnum.core.Settings.current.zone); val birth = net.magnum.core.Natal.BIRTH.toLocalDate()
        val F = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
        rule.onAllNodes(hasText("Day birth") and hasClickAction()).onFirst().tap(); rule.pump(4)
        val day = net.magnum.core.Firdaria.at(birth, net.magnum.core.Firdaria.Sect.DAY, today)!!
        assertTrue(find("${day.period.lord}, ${day.period.years} years: ${day.period.start.format(F)}"))
        rule.onAllNodes(hasText("Night birth, Nodes at the end") and hasClickAction()).onFirst().tap(); rule.pump(4)
        val night = net.magnum.core.Firdaria.at(birth, net.magnum.core.Firdaria.Sect.NIGHT_NODES_LAST, today)!!
        assertTrue(find("${night.period.lord}, ${night.period.years} years: ${night.period.start.format(F)}"))
        rule.onAllNodes(hasText("▸ The whole table (75 years)") and hasClickAction()).onFirst().tap(); rule.pump(6)
        assertTrue(find("South Node  ")); assertTrue(find("Sun 10, Venus 8, Mercury 13"))
        assertTrue(find("Decennials (planetary decades)")); assertTrue(find("Counted from the Sun")); assertTrue(find("Counted from the Moon")); assertTrue(find("Planetary year of life")); assertTrue(find("True (osculating) Black Moon")); assertTrue(find("Asteroid 1181 Lilith"))
        FirdariaState.sect.value = null; FirdariaState.all.value = false
    }

    /** Extended chart: "Placements in depth" groups the books by tradition; "Fixed stars (Robson)" opens, with stars or with "no source yet". */
    @Test fun placementsByTraditionAndRobsonStars() {
        // an invented birth (noon, 1 Jan 2000, Greenwich) when none is set, so the natal parts are drawn too
        if (!net.magnum.core.Natal.isSet) net.magnum.core.Natal.set(java.time.ZonedDateTime.of(2000, 1, 1, 12, 0, 0, 0, java.time.ZoneOffset.UTC), "Greenwich (test)", 51.48, 0.0)
        waitForSky(); rule.runOnUiThread { ExtendedChartState.open.value = true }; settle(1500)
        fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
        rule.onAllNodes(hasText("Placements in depth") and hasClickAction()).onFirst().tap(); settle(4000)
        assertTrue(has("not predictions"))
        repeat(80) { if (!has("Gathering")) return@repeat; settle(250) }
        assertTrue("no tradition filter", has("Show readings from")); rule.scrollAll(400)
        rule.onAllNodes(hasText("Fixed stars (Robson)") and hasClickAction()).onFirst().tap(); settle(3000)
        repeat(80) { if (!has("Placing the stars")) return@repeat; settle(250) }
        val stars = net.magnum.core.CoreDb.get(ApplicationProvider.getApplicationContext()).fixedStars()
        if (stars.isEmpty()) assertTrue("no 'no source yet' line", has("No source yet")) else { assertTrue("stars present but the tab says no source", !has("No source yet")); rule.scrollAll(400) }   // the list of all stars sits below the fold of a lazy list
        rule.runOnUiThread { ExtendedChartState.open.value = false }; rule.pump(3)
    }

    /** The condition screen for the sky now and for the birth chart, with the book's limits switchable. */
    @Test fun conditionScreenShowsEveryPlanetNowAndAtBirth() {
        waitForSky(); net.magnum.ui.ConditionState.reset(); rule.runOnUiThread { net.magnum.ui.ConditionState.open.value = true }; settle(1500)
        fun seen(t: String): Boolean { val l = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
            for (i in 0 until 14) { if (rule.onAllNodesWithText(t, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return true; runCatching { l.performScrollToIndex(i) }; rule.pump(2) }
            return false }
        assertTrue(seen("The sky now")); assertTrue(rule.onAllNodes(hasContentDescription("Solar phase dial:", substring = true)).fetchSemanticsNodes().isNotEmpty()); assertTrue(seen("Sect")); listOf("Saturn", "Jupiter", "Mars", "Venus", "Mercury").forEach { assertTrue(it, rule.onAllNodes(hasContentDescription("Condition of $it")).fetchSemanticsNodes().isNotEmpty() || seen("$it · ")) }
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump(2)
        rule.onAllNodes(hasText("Your birth chart") and hasClickAction()).onFirst().tap(); settle(1500)
        val c = net.magnum.core.Condition.chart(net.magnum.core.AstroEngine(), net.magnum.core.Natal.BIRTH, net.magnum.core.Natal.ASC)
        assertTrue(seen(if (c.day) "a day chart" else "a night chart"))
        rule.onAllNodes(hasText("Medieval limits") and hasClickAction()).onFirst().tap(); settle(800); assertTrue(seen("Combust within 12°"))
        net.magnum.ui.ConditionState.reset()
    }

    /** Mansion talisman times in both zodiacs (owner's decision). */
    @Test fun mansionScreenGivesTalismanTimesInBothZodiacs() {
        waitForSky(); rule.runOnUiThread { MansionState.open.value = true }; settle(2500)
        val l = rule.onAllNodes(hasScrollToIndexAction()).onFirst(); runCatching { l.performScrollToIndex(1) }; rule.pump(3)
        assertTrue(rule.onAllNodes(hasContentDescription("talisman times", substring = true)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(rule.onAllNodesWithText("GD sidereal", substring = true).fetchSemanticsNodes().isNotEmpty())
        rule.runOnUiThread { MansionState.open.value = false }
    }
}
