package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

/** 1.20: the rules of the books worked out on the screens, and the desk that reads any of it from the books. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New120Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "z_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private val now = ZonedDateTime.of(2026, 12, 23, 20, 0, 0, 0, ZoneId.of("UTC"))

    @Test fun moonByBooks() { screen { Column(Modifier.verticalScroll(rememberScrollState())) { MoonByBooksSection(now, Gold) } }; see("by The Magus"); see("Solomon's days"); shot("moon") }
    @Test fun natalSections() { Natal.set(ZonedDateTime.of(1990, 6, 15, 8, 30, 0, 0, ZoneId.of("UTC")), "Test place", 40.0, -74.0)   // an invented chart
        screen { Column(Modifier.verticalScroll(rememberScrollState())) { LifeTimesSection(now, Gold) } }; see("The month by profection"); see("Saturn:"); shot("life")
        screen { Column(Modifier.verticalScroll(rememberScrollState())) { TestimonySection(Gold) } }; see("Testimony:"); rule.onAllNodesWithText("Saturn", substring = true).onFirst().performClick(); shot("testimony") }
    @Test fun seals() { screen { Column(Modifier.verticalScroll(rememberScrollState())) { SealWindowsSection(now, Gold) } }; rule.onNodeWithText("Find the next windows", substring = true).performClick(); see("Seal of the Sun", 120000); see("Tuba Veneris"); shot("seals") }
    @Test fun askDesk() { val a = AskAbout("The Moon now", "Moon at 3° Taurus, waxing, day 5.", "What does this mean for me?")
        val p = AskAboutPrompt.build(a, a.question, listOf(Assistant.Passage(1, "The Magus, p. 132", "The Moon is fit when…", ""))); assertTrue(p.contains("[1] The Magus, p. 132")); assertTrue(p.contains("Moon at 3° Taurus")); assertTrue(p.contains("He asks: What does this mean for me?"))
        screen { AskAboutScreen(a) {} }; see("What you ask"); rule.onNodeWithText("See what the app worked out", substring = true).performClick(); see("Moon at 3° Taurus"); shot("ask")
        assertEquals(3, Assistant.CLAUDE_MODELS.size); val u = Assistant.usage(rule.activity); assertEquals(0, u.third) }
    @Test fun kemetSky() { screen { KemetScreen {} }; runCatching { rule.waitUntil(40000) { rule.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty() } }; shot("kemet0")
        File("/home/claude/ship/screens/z_kemet_texts.txt").writeText(rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().joinToString("\n") { it.config.toString().take(160) })
        rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToKey("sky"); Thread.sleep(3000); shot("kemet")
        File("/home/claude/ship/screens/z_kemet_texts.txt").writeText(rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().joinToString("\n") { it.config.toString().substringAfter("Text : ").take(160) })
        see("Dekan of this ten-day week", 30000) }
}
