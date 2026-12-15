package net.magnum.suite

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.arcana.ArcanaNav
import net.magnum.arcana.Screen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Rendered sweep of Grimoire screens for visual audit (written to /home/claude/ship/screens/g_*.png; private workspace only). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class GrimoireScreensShotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    @org.junit.Before fun reset() { rule.runOnUiThread { SuiteNav.reset(); SearchState.reset(); TodayState.reset() } }
    private fun shot(name: String) { rule.waitForIdle(); Thread.sleep(700); rule.waitForIdle()
        val dir = File("/home/claude/ship/screens").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File(dir, "g_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }

    @Test fun sweep() {
        rule.waitUntil(60_000) { rule.onAllNodes(hasText("Rising degree at the left", substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Grimoire").performClick(); rule.waitForIdle()
        val screens = listOf("circle" to Screen.Circle, "daniel" to Screen.Daniel, "telesmatic" to Screen.Telesmatic, "cube" to Screen.Cube, "orrery" to Screen.Orrery,
            "fourworlds" to Screen.FourWorlds, "hekate" to Screen.Hekate, "stars" to Screen.Stars, "psalter" to Screen.Psalter, "luck" to Screen.Luck, "talisman" to Screen.Talisman, "genius" to Screen.Genius, "spirit1" to Screen.Spirit(1), "spirit29" to Screen.Spirit(29))
        for ((n, s) in screens) { runCatching { rule.runOnUiThread { ArcanaNav.req.value = s }; shot(n) }
            .onFailure { File("/home/claude/ship/screens/g_$n.ERROR.txt").writeText(it.toString()) }
            rule.runOnUiThread { androidx.activity.OnBackPressedDispatcher().let { } }
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }
    }
}
