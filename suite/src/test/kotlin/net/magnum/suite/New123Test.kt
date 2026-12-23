package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.verticalScroll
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
import java.time.ZoneId
import java.time.ZonedDateTime

/** 1.23: a design performed step by step, prayers and angels by need, any figure printed to size. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New123Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private val now = ZonedDateTime.of(2026, 12, 23, 20, 0, 0, 0, ZoneId.of("UTC"))

    @Test fun designToSteps() { Natal.set(ZonedDateTime.of(1990, 6, 15, 8, 30, 0, 0, ZoneId.of("UTC")), "Test place", 40.0, -74.0)   // an invented chart
        val p = RiteForge.plan(rule.activity, AstroEngine(), "abundance and steady money, and protection for my house", true, "Jupiter", listOf(RiteForge.Method.CANDLE, RiteForge.Method.CORD), now); val sheet = RiteForge.sheet(p)
        val s = RiteSteps.of(sheet); File("/home/claude/ship/screens/rite_steps_example.txt").writeText(s.mapIndexed { i, x -> "${i + 1}. $x" }.joinToString("\n\n"))
        assertTrue("steps ${s.size}", s.size >= 13); assertTrue(s.first().startsWith("Make ready")); assertTrue(s.any { it.startsWith("Candle, 1 of ") }); assertTrue(s.any { it.startsWith("Cord and knots, 1 of ") }); assertTrue(s.any { it.contains("abundance and steady money") && it.startsWith("State the aim") })
        assertTrue(s.last().startsWith("Write it in the journal")); assertTrue(s.none { it.contains("[joined by the app]") })
        val power = p.parts.first { it.title.startsWith("The power called") }.lines; assertTrue(power.any { it.text.startsWith("An angel your books name for this need") && it.source.contains("Angel Wealth Magic") })
        assertTrue(p.parts.first { it.title == "The matter" }.lines.none { it.text.startsWith("Angel:") })
        assertTrue(p.parts.first { it.title == "The words" }.lines.any { it.text.startsWith("A prayer for this need in your books") && it.source.contains("p.") }) }
    @Test fun performFromTheScreen() { RiteStore.add(rule.activity, "Jupiter: kept test", "sheet", "1. Light the lamp and breathe until quiet.\n\n2. Say the aim three times.\n\n3. Close and give thanks to the power named.")
        screen { RiteForgeScreen {} }; rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Jupiter: kept test")); rule.onNodeWithText("Jupiter: kept test").performClick(); see("Perform it step by step"); shot("rite_kept")
        rule.onNodeWithText("Perform it step by step").performClick(); see("Step 1 of 3"); see("Large type") /* words only the player shows */; RiteStore.remove(rule.activity, 0) }
    @Test fun angelicFinder() { screen { AngelicWordsScreen {} }; see("Angelic word finder"); rule.onNode(hasSetTextAction()).performTextInput("abai"); see("stooping"); see("a-bai"); rule.onNode(hasSetTextAction()).performTextReplacement("zong"); see("Said, by Leitch"); shot("angelic")
        rule.onNodeWithText("English to Angelic").performClick(); rule.onNode(hasSetTextAction()).performTextReplacement("harlot"); see("BABALOND"); see("own English indexes"); shot("angelic_english")
        assertTrue(ALL_TOOLS.any { it.id == "angelic" }); assertTrue(WORKSHOP_GROUPS.any { "angelic" in it.second }) }
    @Test fun callReader() { screen { AngelicWordsScreen {} }; see("Angelic word finder"); rule.onNodeWithText("The nineteen Calls").performClick(); see("Tap a word"); see("Leitch numbers the Call of the Aethyrs Key 30"); rule.onAllNodesWithText("reign").onFirst().assertExists() /* Leitch's English under its word */; shot("calls"); rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("I reign over you", substring = true)); rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Tap a word", substring = true))
        rule.onAllNodesWithText("Iad").onFirst().performClick(); see("in your dictionaries"); shot("calls_word")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Aethyrs")); rule.onNodeWithText("Aethyrs").performScrollTo().performClick() /* the last of nineteen chips in a row that scrolls sideways */; see("Name the Aethyr"); rule.onNodeWithText("2 ARN").performScrollTo().performClick(); see("ARN is set where the book prints LIL"); shot("calls_aethyr") }
    @Test fun gainBusinessAndMansion() { screen { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) { net.magnum.astra.BookElectionsSection(now, "Jupiter", Gold); net.magnum.astra.MoonByBooksSection(now, Gold) } }
        see("A talisman for gain now"); see("A business begun now"); see("The Magus, p. 155"); see("The practice of this mansion"); see("pp. 658-671"); shot("gain_business") }
    @Test fun printToSize() { val b = FigureTools.trueBox(1000, 500, 100); val pt = 72f / 25.4f
        assertEquals(100 * pt, b[2], 0.01f); assertEquals(50 * pt, b[3], 0.01f); assertEquals((595 - 100 * pt) / 2, b[0], 0.01f)
        val tall = FigureTools.trueBox(500, 1000, 60); assertEquals(60 * pt, tall[3], 0.01f); assertEquals(30 * pt, tall[2], 0.01f)
        val most = FigureTools.trueBox(800, 800, 999); assertEquals(FigureTools.TRUE_MOST_MM * pt, most[2], 0.01f); assertTrue(most[0] > 0 && most[1] + most[3] + 70 < 842)   // the figure, its caption and the rule all stay on the page
        val fig = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLACK) }; val page = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
        FigureTools.drawTrue(android.graphics.Canvas(page), fig, 50, "Test figure", "a test"); val box = FigureTools.trueBox(400, 400, 50)
        assertEquals(android.graphics.Color.BLACK, page.getPixel((box[0] + box[2] / 2).toInt(), (box[1] + box[3] / 2).toInt())); assertEquals(android.graphics.Color.WHITE, page.getPixel((box[0] - 6).toInt(), (box[1] + box[3] / 2).toInt()))
        assertEquals(android.graphics.Color.WHITE, page.getPixel((box[0] + box[2] + 6).toInt(), (box[1] + box[3] / 2).toInt()))
        page.compress(Bitmap.CompressFormat.PNG, 100, File("/home/claude/ship/screens/a_print_true.png").outputStream()) }
}
