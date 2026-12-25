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

/** 1.43: the river of astrology, temperament, the gates as a journal, and the spellings of the seventy-two. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New143Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 90000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun scrollTo(text: String) = rule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))

    @Test fun sunStoneDayTestsPins() {
        listOf("sunstone", "vedicday").forEach { id -> assertTrue(id, WORKSHOP_TOOLS.any { it.id == id } && WORKSHOP_GROUPS.any { id in it.second }) }
        assertTrue(WORKSHOP_GROUPS.any { it.first == "Chart" && "nakshatra" in it.second }); assertEquals(WORKSHOP_GROUPS.flatMap { it.second }.size, WORKSHOP_GROUPS.flatMap { it.second }.toSet().size)
        screen { SunStoneScreen {} }; see("counterclockwise from Cipactli"); shot("sunstone"); scrollTo("TELLINGS THAT DO NOT AGREE"); scrollTo("THE FIVE DIRECTIONS")
        screen { VedicDayScreen {} }; see("TODAY AT SUNRISE"); scrollTo("PANCHAKA"); shot("vedicday"); scrollTo("RAHU KALA")
        WorkshopKept.togglePin(rule.activity, "sunstone"); assertTrue("sunstone" in WorkshopKept.pins.value); WorkshopKept.opened(rule.activity, "river"); assertEquals("river", WorkshopKept.recent.value.first()); WorkshopKept.togglePin(rule.activity, "sunstone"); assertFalse("sunstone" in WorkshopKept.pins.value)
    }
    @Test fun riverAndTemperament() {
        listOf("river", "temperament", "nakshatra").forEach { id -> assertTrue(id, WORKSHOP_TOOLS.any { it.id == id } && WORKSHOP_GROUPS.any { id in it.second }) }
        screen { RiverScreen {} }; see("From one book"); see("BCE"); shot("river"); rule.onNode(hasText("Who took what", substring = true) and hasClickAction()).performClick(); see("As the book puts it"); shot("river_claims")
        screen { TemperamentScreen {} }; rule.onNode(hasText("This hour") and hasClickAction()).performClick(); see("THE COUNT"); scrollTo("EVERY TESTIMONY"); shot("temperament")
        screen { NakshatraScreen {} }; rule.onNode(hasText("This hour") and hasClickAction()).performClick(); see("FOUR WAYS"); rule.onAllNodes(hasText("Krishnamurti", substring = true) and hasClickAction())[0].performClick(); scrollTo("ITS DEITY AND SIGN"); scrollTo("Caste"); shot("nakshatra"); scrollTo("VIMSHOTTARI"); scrollTo("Tap a period for its nine"); scrollTo("WHAT THE AYANAMSA IS")
    }
}
