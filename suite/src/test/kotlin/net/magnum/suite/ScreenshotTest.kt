package net.magnum.suite

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Real rendered screenshots (Robolectric native graphics, S24-like window) of the main screens, written to
 * /home/claude/ship/screens for visual review (UI-RUNTIME evidence on the JVM renderer, not the phone).
 * They use the private test profile, so they stay in the private workspace and are never published.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    @Before fun reset() { rule.runOnUiThread { SuiteNav.reset(); SearchState.reset(); TodayState.reset(); CandleState.open.value = false; DataDeskState.open.value = false; net.magnum.astra.ExtendedChartState.open.value = false; net.magnum.ui.DailyPracticeState.open.value = false; net.magnum.ui.OrphicState.open.value = false; net.magnum.ui.OrphicState.num.value = null; net.magnum.ui.PsalmsState.open.value = false; net.magnum.ui.PsalmsState.psalm.value = null } }
    private fun shot(name: String) {
        rule.waitForIdle()
        val dir = File(System.getProperty("magnum.screens") ?: "/home/claude/ship/screens").apply { mkdirs() }
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
            File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    private fun waitFor(t: String) = rule.waitUntil(180_000) { rule.onAllNodes(hasText(t, substring = true, ignoreCase = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun screens() {
        waitFor("Rising degree at the left"); Thread.sleep(500); shot("01_today")
        rule.onNodeWithContentDescription("Workshop").performClick(); waitFor("Counter"); shot("02_workshop")
        rule.runOnUiThread { WorkshopState.tool.value = "armillary" }; waitFor("Armillary sphere"); shot("03_armillary")
        rule.runOnUiThread { WorkshopState.tool.value = "graph" }; waitFor("Copy as outline"); shot("04_graph")
        rule.runOnUiThread { WorkshopState.tool.value = "herbal" }; waitFor("Agrimony"); shot("05_herbal")
        rule.runOnUiThread { WorkshopState.planet.value = "Venus"; WorkshopState.tool.value = "regna" }; waitFor("Throni"); Thread.sleep(500); shot("10_regna")
        rule.runOnUiThread { WorkshopState.tool.value = "portae" }; waitFor("Portae Angelicae"); Thread.sleep(300); shot("11_portae")
        rule.runOnUiThread { WorkshopState.tool.value = "circle" }; waitFor("Heptameron"); Thread.sleep(500); shot("11_circle")
        rule.onRoot().performTouchInput { swipeUp() }; rule.waitForIdle(); shot("12_circle_b")
        rule.runOnUiThread { WorkshopState.tool.value = "florilegium" }; waitFor("Consecratio"); shot("09_florilegium")
        rule.runOnUiThread { WorkshopState.tool.value = null }
        rule.onNodeWithContentDescription("Grimoire").performClick(); rule.waitForIdle(); Thread.sleep(800); shot("06_grimoire")
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Rooms of the Archive"); shot("07_archive")
        rule.onNodeWithContentDescription("Cosmos").performClick(); rule.waitForIdle(); Thread.sleep(1500); rule.waitForIdle(); shot("08_cosmos")
    }
}
