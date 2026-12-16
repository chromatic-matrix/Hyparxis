package net.magnum.suite

import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.core.Place
import net.magnum.core.Sky
import net.magnum.ui.ArArt
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

/** The sky ring drawn for an invented observer, saved for looking at (private workspace only). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SkyRingShotTest {
    @Test fun skyRing() { val place = Place("Test hill", 40.0, -75.0, ZoneId.of("America/New_York"))
        val ring = Sky.ring(place, ZonedDateTime.of(2026, 3, 10, 21, 30, 0, 0, place.zone)); val b = ArArt.skyRing(ring, 1024)
        File("/home/claude/ship/screens/ar").apply { mkdirs() }.resolve("sky_ring.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue((b.getPixel(512, 512) ushr 24) == 0)                                  // the middle is left clear for the circle
        var inked = 0; for (y in 0 until 1024 step 8) for (x in 0 until 1024 step 8) if ((b.getPixel(x, y) ushr 24) > 40) inked++
        assertTrue("ring drawn ($inked)", inked > 3000)
        File("/home/claude/ship/screens/ar/sky_ring.txt").writeText(ring.planets.joinToString("\n") { "%s %s az %.0f alt %.0f%s".format(it.name, Sky.signDegree(it.lon), it.az, it.alt, if (it.retrograde) " R" else "") } + "\n" + ring.angles.joinToString("\n") { "%s %s az %.0f".format(it.name, Sky.signDegree(it.lon), it.az) }) }
}
