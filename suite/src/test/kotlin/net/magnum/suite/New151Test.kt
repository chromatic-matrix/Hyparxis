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
        screen { SunStoneScreen {} }; see("Touch a sign"); shot("sun") }     @Test fun templeHalls() { rule.runOnUiThread { ArtSkin.setOn(rule.activity, true) }; Thread.sleep(3000); rule.runOnUiThread { rule.activity.recreate() }; rule.waitForIdle(); listOf("Cosmos", "Grimoire", "Workshop", "Archive", "Today").forEach { a -> rule.onNodeWithContentDescription(a).performClick(); shot("hall_$a") } } }
