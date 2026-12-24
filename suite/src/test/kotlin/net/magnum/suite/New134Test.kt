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

/** 1.34: stories and gods. The stories open, the gods of today's planet are shown with their reason, and a story's page names its book and pages. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New134Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun storiesAndGods() { val d = Myths.load(rule.activity); assertTrue(d.stories.size >= 250); assertTrue(WORKSHOP_TOOLS.any { it.id == "myths" })
        screen { MythsScreen {} }; see("Today is the day of"); see("it does not say the gods are one god"); shot("myths_today")
        rule.onNode(hasText("Stories") and hasClickAction()).performScrollTo().performClick(); see("${d.stories.size} stories")
        rule.onNode(hasSetTextAction()).performTextInput("Prometheus"); see("stories"); rule.waitUntil(30000) { rule.onAllNodesWithText("Prometheus", substring = true).fetchSemanticsNodes().size >= 2 }
        rule.onAllNodes(hasText("Prometheus", substring = true) and hasClickAction() and !hasSetTextAction()).onFirst().performClick(); see("Restated from the book in the app's words"); shot("myths_story")
    }
}
