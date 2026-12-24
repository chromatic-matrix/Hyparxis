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

/** 1.42: the weave of the day, the horary desk, the owner's seals, and a fourth strength table. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New142Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 90000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun scrollTo(text: String) = rule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))

    @Test fun weaveHoraryStrength() {
        listOf("weave", "horary", "seals").forEach { id -> assertTrue(id, WORKSHOP_TOOLS.any { it.id == id } && WORKSHOP_GROUPS.any { id in it.second }) }
        assertEquals(listOf("serpent"), Weave.echoes(mapOf("a" to "the serpent coils", "b" to "a golden serpents ring", "c" to "nothing here")).map { it.first })
        screen { WeaveScreen {} }; see("Five threads from five parts"); see("THE DAY'S PLANET"); shot("weave"); scrollTo("ECHOES"); shot("weave_echoes")
        val hc = horaryChart(net.magnum.core.AstroEngine(), java.time.ZonedDateTime.now()); assertTrue(net.magnum.core.Horary.considerations(hc).isNotEmpty()); assertTrue(net.magnum.core.Horary.testimonies(hc, 10).isNotEmpty())
        screen { HoraryScreen {} }; see("judging one sincere question"); rule.onNode(hasSetTextAction()).performTextInput("Will the work be finished this month?")
        scrollTo("10. Work and calling"); rule.onNode(hasText("10. Work and calling", substring = true)).performClick(); scrollTo("Ask now"); rule.onNode(hasText("Ask now") and hasClickAction()).performClick()
        rule.waitUntil(120000) { rule.onAllNodesWithText("Casting the chart", substring = true).fetchSemanticsNodes().isEmpty() }; scrollTo("BEFORE JUDGMENT"); shot("horary"); scrollTo("THE TESTIMONIES"); scrollTo("Louis p. 54"); shot("horary_testimonies")
        screen { StrengthScreen {} }; rule.onNode(hasText("This hour") and hasClickAction()).performClick(); see("Avelar"); rule.onNode(hasText("Quadrant houses") and hasClickAction()).performClick(); see("Avelar"); shot("strength4")
    }
    @Test fun seals() {
        val ctx = rule.activity; screen { SealScreen {} }; see("The seals come as a picture pack")
        val src = File("/home/claude/ship/pack_seals"); org.junit.Assume.assumeTrue(File(src, "data/seals.yours.json").isFile)
        val root = Packs.root(ctx); File(root, "data").mkdirs(); File(root, "art_hi").mkdirs(); File(src, "data/seals.yours.json").copyTo(File(root, "data/seals.yours.json"), true)
        File(src, "art_hi").listFiles()!!.sortedBy { it.name }.take(6).forEach { it.copyTo(File(root, "art_hi/" + it.name), true) }
        rule.runOnUiThread { Packs.generation.intValue++ }
        val all = Seal.all(ctx); assertEquals(6, all.size); val b = Seal.bitmap(ctx, all[0].id, false)!!; assertTrue(b.hasAlpha()); assertEquals(0, android.graphics.Color.alpha(b.getPixel(1, 1)))   /* the corner is cut away */
        screen { SealScreen {} }; see("6 medallions"); shot("seals"); rule.runOnUiThread { Seal.choose(ctx, all[0].id) }; screen { WeaveScreen {} }; see("Five threads"); shot("weave_seal"); rule.runOnUiThread { Seal.choose(ctx, "") }
    }
}
