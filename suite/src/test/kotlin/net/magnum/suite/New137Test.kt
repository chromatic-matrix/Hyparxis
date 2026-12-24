package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import net.magnum.ui.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.37: the ascent, planet strength by three books, and the tools Claude may run. The live call to Claude is not made here (no key). */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New137Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun ascentAndStrength() {
        assertTrue(WORKSHOP_TOOLS.any { it.id == "strength" }); assertTrue(WORKSHOP_TOOLS.any { it.id == "claudedoes" }); assertTrue(WORKSHOP_GROUPS.flatMap { it.second }.containsAll(listOf("strength", "claudedoes")))
        screen { MythsScreen {} }; see("Today is the day of"); rule.onNode(hasText("The ascent") and hasClickAction()).performScrollTo().performClick(); see("names no planets"); see("growth and diminution"); shot("ascent")
        screen { StrengthScreen {} }; rule.onNode(hasText("This hour") and hasClickAction()).performClick(); see("Lilly", 90000); see("Papus"); shot("strength")
        screen { ClaudeDoesScreen {} }; see("Claude works the app's own tools"); shot("claudedoes")
        assertTrue(WORKSHOP_TOOLS.any { it.id == "folk" }); screen { FolkScreen {} }; see("This is lore"); see("Of this season"); shot("folk")
        rule.onNode(hasText("Charms and rites") and hasClickAction()).performClick(); see("found"); shot("folk_charms")
    }
    @Test fun theToolsClaudeMayRun() = runBlocking {
        val ctx = rule.activity; assertEquals(6, ClaudeTools.LIST.length()); (0 until 6).forEach { assertTrue(ClaudeTools.LIST.getJSONObject(it).has("input_schema")) }
        val e = ClaudeTools.run(ctx, "find_election", JSONObject().put("planet", "Jupiter").put("days", 7)); assertTrue(e, e.contains("score"))
        val s = ClaudeTools.run(ctx, "planet_strength", JSONObject().put("planet", "Mars")); assertTrue(s, s.contains("Lilly") && s.contains("Wilson") && s.contains("Papus"))
        val m = ClaudeTools.run(ctx, "find_stories", JSONObject().put("query", "Prometheus")); assertTrue(m, m.contains("STORY"))
        val r = ClaudeTools.run(ctx, "draft_rite", JSONObject().put("aim", "steady income").put("planet", "Jupiter")); assertTrue(r.take(200), r.contains("## "))
        val sp = ClaudeTools.run(ctx, "star_parans_today", JSONObject()); assertTrue(sp, sp.contains(" as ") || sp.contains("No paran")); assertTrue(ClaudeTools.run(ctx, "draw_oracle_cards", JSONObject().put("count", 2)).let { it.contains("CARD") || it.contains("picture pack") })
        File("/home/claude/ship/screens/claude_tools_sample.txt").writeText(listOf(e, s, m.take(600), r.take(1500)).joinToString("\n\n-----\n\n"))
    }
}
