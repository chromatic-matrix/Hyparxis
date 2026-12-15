package net.magnum.suite

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.ui.*
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders every vision scene at every step, and every pose, to PNG for review (Robolectric native graphics). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class VisionsShotTest {
    private fun render(file: File, w: Int, h: Int, block: DrawScope.() -> Unit) {
        val img = ImageBitmap(w, h); CanvasDrawScope().draw(Density(2.5f), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat()), block)
        file.outputStream().use { img.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun scenesAndPoses() {
        val dir = File(System.getProperty("magnum.screens") ?: "/home/claude/ship/screens", "visions").apply { mkdirs() }
        for (sc in listOf(QABALISTIC_CROSS, MIDDLE_PILLAR, LBRP)) for (i in sc.steps.indices)
            render(File(dir, "${sc.title.take(12).replace(' ', '_')}_$i.png"), 1000, 1110) { sc.draw(this, i, 0.6f) }
        for (k in POSES.keys) render(File(dir, "pose_$k.png"), 600, 760) {
            drawRect(androidx.compose.ui.graphics.Color(0xFF07061A)); bodyFigure(Offset(size.width / 2, size.height * 0.52f), size.height * 0.84f, POSES.getValue(k)) }
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val bmp = CircleOfArt.bitmap(ctx, 2400); File(dir, "circle_of_art.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(dir.listFiles()!!.size >= 20)
    }
}
