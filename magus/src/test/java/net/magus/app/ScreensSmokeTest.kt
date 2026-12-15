package net.magus.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * On-JVM smoke tests (Robolectric) that really start each Magus screen with the real assets, added 1 Dec 2026 after 1.28.0-1.29.0 closed
 * when the "Squares of the hour" card came into view. An exception anywhere in a screen's composition fails the build.
 */
private fun ComposeTestRule.pump(times: Int = 3) = repeat(times) { mainClock.advanceTimeBy(50); ShadowLooper.idleMainLooper() }
/** Pumps frames, letting real time pass for work on background threads, until [cond] holds (up to [ms]); returns whether it did. */
private fun ComposeTestRule.settle(ms: Long = 15_000, cond: () -> Boolean): Boolean { val end = System.currentTimeMillis() + ms
    while (System.currentTimeMillis() < end) { if (runCatching(cond).getOrDefault(false)) return true; Thread.sleep(60); pump(1) }; return runCatching(cond).getOrDefault(false) }

/** Clicks through the semantics action, so a button below the fold of the small test screen is still pressed. */
private fun SemanticsNodeInteraction.tap() = performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
private fun ComposeTestRule.texts(): Set<String> = onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
    .mapNotNull { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString(" ") { t -> t.text } }.toSet()

/** Scrolls the first lazy list through every item; returns how many items it has. */
private fun ComposeTestRule.scrollAll(max: Int = 400): Int {
    val list = onAllNodes(hasScrollToIndexAction()).onFirst(); var n = 0
    while (n < max) {
        val r = runCatching { list.performScrollToIndex(n) }
        if (r.isFailure) { val e = r.exceptionOrNull()!!; if (e is IllegalArgumentException) break else throw e }
        pump(); n++
    }
    return n
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ObservatorySmokeTest {
    @get:Rule val rule = createAndroidComposeRule<ObservatoryActivity>()

    private fun waitForSky() {
        rule.mainClock.autoAdvance = false
        repeat(400) {                                  // the sky is computed off the main thread
            rule.mainClock.advanceTimeBy(50); Thread.sleep(50); ShadowLooper.idleMainLooper()
            if (rule.onAllNodesWithText("The hour", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return
        }
        fail("the sky never loaded")
    }

    @Test fun everyCardComposes() {
        waitForSky()
        val n = rule.scrollAll()
        println("observatory items composed: $n")
        assertTrue("too few cards: $n", n >= 18)
    }

    /** The data behind the cards that read asset files: all load, and every square is a full n by n grid. */
    @Test fun cardDataLoads() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val all = planetSquares(ctx)
        assertTrue("planet squares did not load: ${all.size}", all.size > 300)
        assertEquals(setOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"), all.map { it.planet }.toSet())
        assertTrue(all.all { sq -> sq.grid.size == sq.n && sq.grid.all { it.size == sq.n } })
        assertEquals(15, behenianStars(ctx).size)
        assertTrue(vercanusPractices(ctx).isNotEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OtherScreensSmokeTest {
    @get:Rule val rule = createEmptyComposeRule()

    private fun <T : Activity> start(cls: Class<T>, intent: Intent? = null) {
        val c = Robolectric.buildActivity(cls, intent).setup(); ShadowLooper.idleMainLooper(); c.pause().stop().destroy()
    }

    @Test fun webPagesAndDeepLinks() {
        start(MainActivity::class.java)
        listOf("practice", "cosmos", "clock", "sigil", "brief", "abramelin", "grades", "bardon", "ninedoors").forEach {
            start(MainActivity::class.java, Intent(Intent.ACTION_VIEW, Uri.parse("magus://$it")))
        }
    }

    @Test fun trackers() {
        start(RegimenActivity::class.java); start(StepsActivity::class.java); start(GradeActivity::class.java)
        start(GradeActivity::class.java, Intent().putExtra("book", "ninedoors"))
    }

    @Test fun fullTexts() {
        ActivityScenario.launch(TextsActivity::class.java).use {
            rule.mainClock.autoAdvance = false; rule.pump(5)
            assertTrue(rule.scrollAll() >= 5)                     // title, search, works, note
            val first = net.magnum.ui.JsonPd(ApplicationProvider.getApplicationContext(), "pd_texts.json").works().first()
            assertTrue("a work has no sections", first.sections >= 3)
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump()
            rule.onAllNodesWithText("Open").onFirst().tap(); rule.pump(5)
            assertTrue("the work's contents did not open", rule.texts().any { it.contains("${first.sections} sections") })
            assertEquals(first.sections + 1, rule.scrollAll(400))               // title + every section
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1); rule.pump()
            val before = rule.texts(); rule.onAllNodes(hasClickAction() and hasText("", substring = true)).onFirst().tap(); rule.pump(5); rule.settle { rule.texts() != before }
            assertNotEquals("a section did not open", before, rule.texts()); assertTrue(rule.texts().any { it == "Copy" })
            assertTrue(rule.scrollAll(400) >= 3)
        }
    }

    @Test fun talismanElection() {
        ActivityScenario.launch(TalismanActivity::class.java).use {
            rule.mainClock.autoAdvance = false; rule.pump(5)
            assertTrue(rule.scrollAll() >= 4)
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump()
            listOf("Sat" to "Saturn", "Jup" to "Jupiter", "Mar" to "Mars", "Sun" to "Sun", "Ven" to "Venus", "Mer" to "Mercury", "Moo" to "Moon").forEach { (chip, planet) ->
                rule.onAllNodesWithText(chip).onFirst().tap(); rule.pump(4); rule.scrollAll()
                rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2); rule.pump()
                assertTrue("no checks shown for $planet", rule.texts().any { it.startsWith("$planet in ") })
                rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0); rule.pump() }
        }
    }

    /** Scrying in Magus: the moment, a tattva door sitting through its three stages, and the record kept on the phone. */
    @Test fun scryingSitting() {
        ActivityScenario.launch(ScryActivity::class.java).use {
            rule.mainClock.autoAdvance = false; rule.pump(8)
            fun has(t: String) = rule.settle(6_000) { rule.onAllNodesWithText(t, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
            fun press(t: String) { fun seen() = rule.onAllNodes(hasText(t) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
                if (!rule.settle(4_000) { seen() }) { val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()   // below the fold: scroll to it
                    for (i in 0 until 80) { if (runCatching { list.performScrollToIndex(i) }.isFailure || seen()) break; rule.pump(2) } }
                rule.onAllNodes(hasText(t) and hasClickAction()).onFirst().tap(); rule.pump(5) }
            fun findAndPress(t: String) {
                val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
                for (i in 0 until 80) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; rule.pump(2)
                    if (rule.onAllNodes(hasText(t) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) { press(t); return } }
                fail("nothing to press called '$t'")
            }
            assertTrue("methods from the books did not load", (net.magnum.ui.loadScrying(ApplicationProvider.getApplicationContext())?.methods?.size ?: 0) >= 14)
            findAndPress("Tattva door"); press("Apas"); press("Begin the gaze")
            assertTrue("the gaze did not open", has("Gaze at the symbol")); press("Next"); press("Next"); assertTrue(has("Close your eyes")); press("End and record")
            findAndPress("Save to the record")
            val saved = net.magnum.core.UserDb(ApplicationProvider.getApplicationContext()).list().first { it.kind == "Scrying" }
            assertTrue(saved.title, saved.title.startsWith("Tattva door: Apas"))
            assertTrue(rule.scrollAll(80) >= 12)
        }
    }

    /** Hebrew amulets in Magus, opened from the hour's planet: that planet's number squares come first. */
    @Test fun amuletsOpenOnThePlanetOfTheHour() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue(net.magnum.ui.amuletSquareCount(ctx, "Venus") >= 3); assertEquals(0, net.magnum.ui.amuletSquareCount(ctx, "Pluto"))
        ActivityScenario.launch<AmuletActivity>(Intent(ctx, AmuletActivity::class.java).putExtra("planet", "Venus")).use {
            rule.mainClock.autoAdvance = false; rule.pump(8)
            fun seen(t: String): Boolean { val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
                for (i in 0 until 40) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; rule.pump(2)
                    if (rule.onAllNodesWithText(t, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return true }
                return false }
            assertTrue("did not open on Venus", seen("3 shown")); assertTrue(seen("Seventh-order square most used in Jewish magic"))
            assertFalse("another planet's square is listed", seen("Fifth-order square"))
        }
        ActivityScenario.launch(AmuletActivity::class.java).use { rule.pump(8); assertTrue(rule.scrollAll(30) >= 6) }
    }

    /** A saved crash is shown on the next start with Copy and Dismiss; Dismiss deletes it. */
    @Test fun crashReportIsShownOnNextStart() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val h = Thread.getDefaultUncaughtExceptionHandler(); assertEquals("crash log not installed by the Application class", "Handler", h?.javaClass?.simpleName)
        net.magnum.ui.CrashLog.save(ctx, IllegalStateException("test fault 123"))
        ActivityScenario.launch(ObservatoryActivity::class.java).use {
            rule.mainClock.autoAdvance = false; rule.pump(6)
            rule.settle { rule.onAllNodesWithText("test fault 123", substring = true).fetchSemanticsNodes().isNotEmpty() }
            assertTrue(rule.onAllNodesWithText("test fault 123", substring = true).fetchSemanticsNodes().isNotEmpty())
            assertTrue(rule.onAllNodesWithText("net.magus.app 1.", substring = true).fetchSemanticsNodes().isNotEmpty())
            rule.onNodeWithText("Dismiss").tap(); rule.pump(6)
            rule.settle { rule.onAllNodesWithText("test fault 123", substring = true).fetchSemanticsNodes().isEmpty() }
            assertTrue(rule.onAllNodesWithText("test fault 123", substring = true).fetchSemanticsNodes().isEmpty())
            assertNull(net.magnum.ui.CrashLog.read(ctx))
        }
    }

    @Test fun widgetsAndReceivers() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sh = org.robolectric.Shadows.shadowOf(AppWidgetManager.getInstance(ctx))
        val a = sh.createWidget(HourWidget::class.java, R.layout.magus_widget_hour)      // runs onUpdate and draws the widget
        val b = sh.createWidget(BriefWidget::class.java, R.layout.widget_brief)
        assertNotNull(sh.getViewFor(a)); assertNotNull(sh.getViewFor(b))
        HourReceiver().onReceive(ctx, Intent()); BootReceiver().onReceive(ctx, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNotNull(ComponentName(ctx, HourWidget::class.java))
    }

    /** The Daniel almanac opens in Magus with today's lunar day, and the Observatory's Moon card carries the day's line. */
    @Test fun danielAlmanacOpensAndTheMoonCardShowsTheLunarDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val d = net.magnum.ui.loadDaniel(ctx)!!; assertEquals(12, d.tables.size)
        ActivityScenario.launch(DanielActivity::class.java).use { rule.pump(8)
            var seen = false      // the title bar grew an engraved rule (0.26), so the card can start below the fold: look down the list for it
            for (i in 0..8) { if (rule.onAllNodesWithText("Today's lunar day", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) { seen = true; break }
                runCatching { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(i) }; rule.pump(3) }
            assertTrue("lunar-day card not found", seen); assertTrue(rule.scrollAll(30) >= 5) }
    }
}

/** The card that closed 1.28.0-1.29.0, drawn for every planet's beings, every size and element (the home screen only shows the current hour's). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SquaresOfEveryHourTest {
    /** Registers the empty host activity for the test only, so nothing test-related is added to the installed app. */
    @get:Rule(order = 0) val host = object : org.junit.rules.TestWatcher() {
        override fun starting(d: org.junit.runner.Description?) { val app = ApplicationProvider.getApplicationContext<android.app.Application>()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app.packageName, androidx.activity.ComponentActivity::class.java.name)) } }
    @get:Rule(order = 1) val rule = androidx.compose.ui.test.junit4.createComposeRule()

    @Test fun everyPlanetsSquaresDraw() {
        val all = planetSquares(ApplicationProvider.getApplicationContext())
        val shown = androidx.compose.runtime.mutableStateOf(emptyList<net.magnum.core.CoreDb.Square>())
        rule.mainClock.autoAdvance = false
        rule.setContent { net.magnum.ui.MagnumTheme { androidx.compose.foundation.layout.Column { net.magnum.ui.SquarePicker(shown.value, androidx.compose.ui.graphics.Color.White) } } }
        var drawn = 0
        all.groupBy { it.planet to it.entity }.forEach { (_, sq) ->
            shown.value = sq; rule.pump(2)
            sq.map { it.n }.distinct().forEach { n -> rule.onAllNodesWithText("$n×$n").onFirst().performClick(); rule.pump(2); drawn++ }
        }
        println("square pickers drawn: $drawn")
        assertTrue("only $drawn pickers drawn", drawn >= 60)
    }
}
