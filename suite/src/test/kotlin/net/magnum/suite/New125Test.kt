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

/** 1.25: Brand's forty-nine rites as a course with the sigils of the owner's copy, and the Claude set-up (plain errors, the cost meter). */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New125Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun brandCourse() { val d = BrandRites.load(rule.activity); assertEquals(49, d.rites.size); assertEquals((1..49).toList(), d.rites.map { it.n }); assertTrue(d.rules.size >= 10)
        d.rites.forEach { r -> assertTrue(r.name, r.steps.size >= 5); assertTrue(r.sigilPage in 50..210); rule.activity.assets.open(r.sigil).use { assertTrue(it.available() > 5000) } }   // every rite has its sigil picture in the app
        val r2 = d.rites[1]; assertTrue(r2.powers.contains("God name" to "Pdoce")); assertTrue(r2.say.contains("PED-OH-KAY")); val st = BrandRites.steps(r2); assertEquals(r2.steps.size, st.size); assertTrue(st.any { it.contains("The words are in your copy, p. 62") && it.contains("Pdoce") })
        assertEquals("not begun", BrandRites.standing(0)); assertTrue(BrandRites.standing(2).contains("at least 3")); assertTrue(BrandRites.standing(7).contains("done by the book's rule")); assertTrue(BrandRites.standing(11).contains("rest or move on"))
        val done = mutableMapOf(1 to 7, 2 to 3, 3 to 1); assertEquals(3, BrandRites.current(d) { done[it] ?: 0 }!!.n); assertNull(BrandRites.current(d) { 3 })
        rule.activity.getSharedPreferences("brand_rites", 0).edit().clear().commit()
        screen { BrandRitesScreen {} }; see("paced as his book says"); see("Rite 1"); see("0 of 49 done"); shot("brand_course"); rule.onNodeWithText("Open this rite").performClick(); see("Rite 1 of 49"); see("The sigil, from your own copy"); shot("brand_rite")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("I did it today")); rule.onNodeWithText("I did it today").performClick(); see("Done today"); see("1 of at least 3 days")
        rule.onNodeWithText("Perform it step by step").performClick(); see("Step 1 of"); assertTrue(ALL_TOOLS.any { it.id == "brand49" }); assertTrue(WORKSHOP_GROUPS.any { "brand49" in it.second }) }
    @Test fun claudeSetUp() {
        assertTrue(Assistant.explain(401, """{"type":"error","error":{"type":"authentication_error","message":"invalid x-api-key"},"request_id":"req_x"}""").startsWith("Claude did not accept the key"))   // the body Claude returns for a bad key
        assertTrue(Assistant.explain(400, """{"type":"error","error":{"type":"invalid_request_error","message":"Your credit balance is too low to access the Anthropic API."}}""").startsWith("This key's account has no credit"))
        assertTrue(Assistant.explain(404, """{"type":"error","error":{"type":"not_found_error","message":"model: claude-x"}}""").startsWith("That model is not open")); assertTrue(Assistant.explain(429, "{}").startsWith("Your account's limit")); assertTrue(Assistant.explain(529, "").startsWith("Claude is busy"))
        assertTrue(Assistant.explain(401, "x").contains("Claude said: x"))
        assertEquals(12.0, Assistant.cost("claude-sonnet-5-6", 1_000_000, 1_000_000)!!, 1e-9); assertEquals(0.6, Assistant.cost("claude-haiku-5-5", 1_000_000, 1_000_000)!!, 1e-9); assertEquals(48.0, Assistant.cost("claude-fable-5-2", 1_000_000, 1_000_000)!!, 1e-9); assertNull(Assistant.cost("some-other-model", 1, 1))
        assertEquals(Assistant.PRICES.keys, Assistant.CLAUDE_MODELS.map { it.first }.toSet())   // every model offered has a price for the meter
        val ctx = rule.activity; val m = java.time.YearMonth.now().toString(); ctx.getSharedPreferences("assistant_keys", 0).edit().clear().putLong("in_${m}_claude-opus-5-6", 500_000).putLong("out_${m}_claude-opus-5-6", 100_000).putLong("in_$m", 600_000).putLong("out_$m", 100_000).commit()
        val (usd, unpriced) = Assistant.spent(ctx); assertEquals(4.0, usd, 1e-9); assertEquals(100_000L, unpriced); assertEquals(100, Assistant.budget(ctx)); Assistant.setBudget(ctx, 250); assertEquals(250, Assistant.budget(ctx))
        assertEquals("", Assistant.key(ctx, Assistant.Engine.CLAUDE)) }
}
