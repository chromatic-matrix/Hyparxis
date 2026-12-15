package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun everyTraditionalPlanetHasAColour() { for (p in listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")) assertTrue(p, Palette.CLASSIC.containsKey(p)) }
    @Test fun lumiereSwatchesAsSampled() {
        assertEquals(8, Palette.LUMIERE.size)
        assertEquals(0xFFF1E108, Palette.pearl("Sun")); assertEquals(null, Palette.pearl("Mars"))   // no Mars paint in the series
    }
    @Test fun lerpEndsAndMiddle() {
        assertEquals(0xFF000000, Palette.lerp(0xFF000000, 0xFFFFFFFF, 0.0)); assertEquals(0xFFFFFFFF, Palette.lerp(0xFF000000, 0xFFFFFFFF, 1.0))
        assertEquals(0xFF808080, Palette.lerp(0xFF000000, 0xFFFFFFFF, 0.5)); assertEquals(0xFFFFFFFF, Palette.lerp(0xFF000000, 0xFFFFFFFF, 7.0))
    }
    @Test fun hourShiftsOnlyInItsLastThird() {
        assertEquals(Palette.CLASSIC["Sun"], Palette.hourColour("Sun", "Venus", 0.5))
        assertEquals(Palette.CLASSIC["Venus"], Palette.hourColour("Sun", "Venus", 1.0))
        val mid = Palette.hourColour("Sun", "Venus", 5.0 / 6.0); assertTrue(mid != Palette.CLASSIC["Sun"] && mid != Palette.CLASSIC["Venus"])
    }
    @Test fun glassUsesThePaintWhenAsked() {
        val g = Palette.glass("Jupiter", "Mars", "Sun", 0.1, true); assertTrue(g.edge.contains(0xFFCCCAB3)); assertTrue(g.nebula.contains(Palette.GALAXY))
        assertTrue(!Palette.glass("Jupiter", "Mars", "Sun", 0.1, false).edge.contains(0xFFCCCAB3))
    }
}
