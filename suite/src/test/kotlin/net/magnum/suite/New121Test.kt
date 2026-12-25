package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.astra.*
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

/** 1.21: the oracle, the rite designer, the square maker, the ordered Workshop and the book elections. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New121Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private val now = ZonedDateTime.of(2026, 12, 23, 20, 0, 0, 0, ZoneId.of("UTC"))

    @Test fun oracle() { screen { OracleScreen {} }; see("Deck of All Keys"); rule.onNodeWithText("Draw").performClick(); rule.waitForIdle(); rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Draw"))).performScrollToNode(hasText("Tap a card", substring = true)); shot("oracle")
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Draw"))).performScrollToNode(hasText("Cards of the sky now")); rule.onNodeWithText("Cards of the sky now").performClick(); rule.waitForIdle(); rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Draw"))).performScrollToNode(hasText("The Sun now", substring = true)); shot("oracle_sky")
        val d = Oracle.load(rule.activity); screen { Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("keys-01", "keys-76", "keys-81", "keys-90", "names-37", "faces-13", "mansions-05", "tree-19", "figures-01", "stones-08", "runes-01").forEach { OracleFace(d.card(it)!!, 150.dp, Modifier.padding(3.dp)) } } }; shot("oracle_faces") }
    @Test fun riteDesigner() { Natal.set(ZonedDateTime.of(1990, 6, 15, 8, 30, 0, 0, ZoneId.of("UTC")), "Test place", 40.0, -74.0)   // an invented chart
        val p = RiteForge.plan(rule.activity, AstroEngine(), "steady work and honest wealth for my household", true, "Jupiter", listOf(RiteForge.Method.CANDLE, RiteForge.Method.CORD, RiteForge.Method.PRAYER), now)
        assertEquals(listOf("The aim", "The power called: Jupiter", "When", "The matter", "The words", "The seals", "Method: Candle", "Method: Cord and knots", "Method: Spoken prayer", "Jupiter in your own chart", "The order of the rite"), p.parts.map { it.title })
        assertEquals(3, p.windows.size); p.windows.forEach { assertEquals("Jupiter", it.e.hour.ruler) }; assertTrue(p.windows[0].days.size == 12)
        val sheet = RiteForge.sheet(p); File("/home/claude/ship/screens/rite_sheet_example.txt").writeText(sheet); assertTrue(sheet.contains("Agrippa")); assertTrue(sheet.contains("[joined by the app]")); assertTrue(sheet.length > 3000)
        val cord = p.parts.first { it.title == "Method: Cord and knots" }.lines; assertTrue("the books' own knot rules", cord.count { it.source.contains("Cord Magic") } >= 6); assertTrue(cord.any { it.text.startsWith("A whole working of this kind") }); assertTrue(cord.any { it.text.trimStart().startsWith("1. ") })
        assertTrue(p.parts.first { it.title == "The order of the rite" }.lines.any { it.text.startsWith("Your books on building a rite") }); assertTrue(p.parts.first { it.title == "The aim" }.lines.any { it.source.isNotBlank() })   /* which book leads changes as books are read */
        assertTrue(p.parts.first { it.title == "When" }.lines.any { it.source == "New Dictionary of Astrology p. 48" })
        val tp = RiteForge.plan(rule.activity, AstroEngine(), "love and friendship", true, "Venus", listOf(RiteForge.Method.TALISMAN), now); assertTrue(tp.parts.first { it.title == "Method: Talisman" }.lines.any { it.source.contains("Warnock") })
        val r = RiteForge.rank(CoreDb.get(rule.activity), "wealth and honour, safe journeys"); assertTrue(r.first().score > 0)
        val a = AskAbout("Jupiter: steady work", sheet, "Compose this working", system = RiteForge.SYSTEM, form = RiteForge.FORM); val pr = AskAboutPrompt.build(a, a.question, emptyList()); assertTrue(pr.contains("The design sheet")); assertTrue(pr.endsWith(RiteForge.FORM))
        screen { RiteForgeScreen {} }; see("The aim, in your own words"); shot("forge") }
    @Test fun myRites() { RiteStore.add(rule.activity, "Jupiter: test", "sheet", "The rite text"); assertEquals("Jupiter: test", RiteStore.all(rule.activity).first().title); screen { RiteForgeScreen {} }; rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("My rites")); rule.onNodeWithText("Jupiter: test").performClick(); see("The rite text")
        RiteStore.remove(rule.activity, 0); assertTrue(RiteStore.all(rule.activity).none { it.title == "Jupiter: test" }) }
    @Test fun squareMaker() { val sq = Wafq.forSum(Wafq.patterns(rule.activity), 713, 4, "Fire")!!; val bmp = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
        SquarePrint.draw(android.graphics.Canvas(bmp), sq, 60, "test")   // the page drawing; PdfDocument itself has no native side under Robolectric, so the file is only made on a phone
        runCatching { SquarePrint.pdf(rule.activity, sq, 60, "test") }.onSuccess { assertTrue(it.exists()) }
        screen { SquareMakerScreen {} }; rule.onNode(hasSetTextAction()).performTextInput("713"); see("Least cell 170"); shot("squares"); rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("names the rule makes", substring = true)) }
    @Test fun workshopFinder() { WorkshopState.reset(); screen { WorkshopScreen(rule.activity) {} }; see("MAKE"); shot("workshop"); assertEquals(ALL_TOOLS.size, ALL_TOOLS.map { it.id }.distinct().size)
        WORKSHOP_GROUPS.flatMap { it.second }.let { ids -> assertEquals(ids.size, ids.distinct().size); ids.forEach { id -> assertTrue(id, ALL_TOOLS.any { it.id == id }) } }
        rule.onNode(hasSetTextAction()).performTextInput("cord"); see("FOUND"); see("Rite designer"); shot("workshop_find") }
    @Test fun bookElections() { screen { Column(Modifier.verticalScroll(rememberScrollState())) { BookElectionsSection(now, "Venus", Gold) } }; see("Gathering a herb of Venus now"); see("The income talisman"); shot("elections") }
}
