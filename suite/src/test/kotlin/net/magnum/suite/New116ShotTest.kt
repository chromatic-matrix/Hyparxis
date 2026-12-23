package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.arcana.*
import net.magnum.ui.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pictures of the 1.16 screens, to be looked at before the owner sees them (private workspace only). */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New116ShotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(700) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "z_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    @Test fun names() { screen { TestimonialScreen {} }; shot("names")
        rule.onNodeWithText("The 65 spirits").performClick(); shot("spirits"); rule.onNodeWithText("Letter wheel").performClick(); shot("wheel"); rule.onNodeWithText("How it is said").performClick(); shot("how") }
    @Test fun deck() { val c = rule.activity; Decks.activeId(c)
        screen { LazyColumn { item { CardImage(Decks.image(c, "Eight of Swords")!!, false, androidx.compose.ui.unit.Dp(440f)) }; item { CardVersions("Eight of Swords", "tarot/gs/eight_of_swords.webp") {} } } }; shot("deck") }
}
