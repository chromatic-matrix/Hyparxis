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

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New151Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun secretsAndCube() { screen { SecretsScreen {} }; see("Tuesday"); shot("secrets"); rule.onNodeWithText("Book of Fate").performClick(); rule.waitForIdle(); rule.onNodeWithText("Spin the pointer").performScrollTo().performClick(); see("in our own plain words")
        screen { CubeOfSpaceScreen(Gold) {} }; see("Solid stone"); shot("cube")
        screen { SunStoneScreen {} }; see("Touch a sign"); shot("sun") }     @Test fun templeHalls() { rule.runOnUiThread { ArtSkin.setOn(rule.activity, true) }; Thread.sleep(3000); rule.runOnUiThread { rule.activity.recreate() }; rule.waitForIdle(); listOf("Cosmos", "Grimoire", "Workshop", "Archive", "Today").forEach { a -> rule.onNodeWithContentDescription(a).performClick(); shot("hall_$a") } }     @Test fun adjurations() { val a = Adjuration.make(2, listOf("Shadai" to "שדי"), listOf("Rafa'el" to "רפאל"), Triple("x", "tr", "en")); assertTrue(a.spoken.startsWith("Y'hi ratzon milfanecha") && "by the angel Rafa'el" in a.english && a.hebrew.endsWith("רצון"))
        screen { AdjurationScreen {} }; see("Livelihood and success"); shot("adjure"); rule.onNodeWithText("Livelihood and success").performClick(); rule.onNode(hasScrollAction()).performScrollToNode(hasText("Keep or share", substring = true)); rule.waitForIdle(); shot("adjure2"); rule.onNode(hasScrollAction()).performScrollToNode(hasText("Opening the ten Gates", substring = true)); shot("adjure3") }     @Test fun banners() { screen { BannerScreen {} }; see("Woven into one"); shot("banner"); rule.onNode(hasScrollAction()).performScrollToNode(hasText("Angel of the hour", substring = true)); shot("banner2")
        val z = java.time.ZoneId.of("America/New_York"); val e = AstroEngine(); val a = bannerNow(java.time.ZonedDateTime.of(2026, 12, 26, 20, 0, 0, 0, z), e); assertEquals(1, a.second.first); assertTrue(a.second.second)
        val h = java.time.ZonedDateTime.of(2026, 12, 27, 12, 0, 0, 0, z); val b = bannerNow(h, e); assertEquals(1, b.second.first); assertFalse(b.second.second); assertEquals(e.currentHour(h).ruler, b.first.planet) } }
