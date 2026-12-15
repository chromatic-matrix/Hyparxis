package net.magnum.arcana

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import net.magnum.core.Settings
import net.magnum.core.ThemePacks
import net.magnum.ui.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every material x decoration combination draws; a contact sheet is written for visual review. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeLayersTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun everyMaterialAndDecorationDraws() {
        val combos = listOf("glass" to "sacred", "frosted" to "hud", "brass" to "deco", "stone" to "kemet", "stone" to "grimoire", "crystal" to "sacred", "liquid" to "none", "plain" to "none")
        var i = 0
        rule.runOnUiThread { rule.activity.setContent {
            MagnumTheme {
                Column(Modifier.width(400.dp).background(Color(0xFF07061A))) {
                    combos.forEach { (m, o) -> Settings.material = m; Settings.ornament = o
                        Section("$m · $o") { Text("Saturn rules the first hour of Saturday. Correspondences: lead, cypress, the number three.") } }
                }
            }
        } }
        rule.waitForIdle()
        val root = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(root.width.coerceAtLeast(1), root.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { root.draw(android.graphics.Canvas(bmp)) }
        assertTrue(bmp.width > 0 && bmp.height > 600)
        System.getProperty("theme.sheet")?.let { java.io.File(it).parentFile?.mkdirs(); java.io.FileOutputStream(it).use { o -> bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } }
        Settings.material = "glass"; Settings.ornament = "none"
    }

    @Test fun stylePacksApplyAllLayers() {
        val p = ThemePacks.byKey("grimoire"); assertTrue(p.material == "stone" && p.ornament == "grimoire" && p.universe == "fluid")
        assertTrue(ThemePacks.ALL.count { it.ornament != null && it.ornament != "none" } >= 7)
        assertTrue(GpuEffects.SOURCES.keys.containsAll(listOf("aurora", "fractal", "crystal", "fluid", "orbits", "deepfield")))
        assertTrue(UNIVERSES.map { it.first }.containsAll(GpuEffects.SOURCES.keys))
    }
}
