package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class ThemePacksTest {
    @Test fun contrastFormulaMatchesTheWcagReferenceValues() {
        assertEquals(21.0, ThemePacks.contrast(0xFF000000, 0xFFFFFFFF), 1e-9)
        assertEquals(1.0, ThemePacks.contrast(0xFF123456, 0xFF123456), 1e-9)
        assertEquals(4.54, ThemePacks.contrast(0xFF767676, 0xFFFFFFFF), 0.005)      // the well-known lightest grey that passes AA on white
        assertEquals(ThemePacks.contrast(0xFF16142E, 0xFFE3C26B), ThemePacks.contrast(0xFFE3C26B, 0xFF16142E), 1e-12)
    }
    @Test fun everyPackPassesEveryContrastCheck() {
        assertEquals(13, ThemePacks.ALL.size); assertEquals(ThemePacks.ALL.size, ThemePacks.ALL.map { it.key }.toSet().size)
        for (p in ThemePacks.ALL) for (c in ThemePacks.audit(p)) assertTrue("${p.label}: ${c.what} is ${"%.2f".format(c.ratio)}:1, needs ${c.need}:1", c.ok)
    }
    @Test fun theDefaultPackIsTheColoursTheAppsAlreadyHad() {
        val p = ThemePacks.byKey(null); assertEquals("midnight", p.key); assertEquals(p, ThemePacks.byKey("no such pack"))
        assertEquals(0xFF0B0A1A, p.night); assertEquals(0xFF16142E, p.panel); assertEquals(0xFFEDE8F7, p.ink); assertEquals(0xFFA9A3C7, p.dim); assertEquals(0xFFE3C26B, p.gold)
    }
    @Test fun packsOnlyNameSettingsThatExist() {
        val universes = setOf("nebula", "shader", "aether", "crystallum", "viridarium", "hyperion", "kemet", "logos", "deepfield", "aurora", "orbits", "crystal", "fractal", "fluid")
        val faces = setOf("auto", "cinzel", "cinzel_decorative", "uncial", "im_fell", "unifraktur", "medieval_sharp", "almendra", "orbitron", "exo2", "rajdhani", "pirataone",
            "grenze", "noto_serif_display", "metamorphous", "eagle_lake", "fondamento", "new_rocker")
        for (p in ThemePacks.ALL) {
            assertTrue(p.key, p.palette in setOf("lumiere", "classic")); p.universe?.let { assertTrue("${p.key} $it", it in universes) }
            p.titleFont?.let { assertTrue("${p.key} $it", it in faces) }; p.font?.let { assertTrue(it in setOf("system", "garamond", "cormorant", "spectral")) }
            p.material?.let { assertTrue("${p.key} $it", it in setOf("glass", "frosted", "brass", "stone", "crystal", "liquid", "plain")) }
            p.ornament?.let { assertTrue("${p.key} $it", it in setOf("none", "sacred", "hud", "deco", "kemet", "grimoire")) }
            p.accent?.let { assertTrue(it == "ruler" || it in listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")) }
        }
    }
    /** Saturn, Jupiter and Mars accents were below 4.5:1 as headings (2.4, 3.8, 4.1 on the default panel): legible() lifts them and leaves the rest alone. */
    @Test fun planetAccentsAreMadeReadableOnEveryPack() {
        val planets = mapOf("Saturn" to 0xFF5B4B8A, "Jupiter" to 0xFF3F6FD8, "Mars" to 0xFFD84343, "Sun" to 0xFFF2B636, "Venus" to 0xFF3FBF7F, "Mercury" to 0xFFF08A24, "Moon" to 0xFFB8C7E0)
        assertTrue(ThemePacks.contrast(planets.getValue("Saturn"), 0xFF16142E) < 3.0)
        for (p in ThemePacks.ALL) for ((n, c) in planets) {
            val l = ThemePacks.legible(c, p.panel)
            assertTrue("$n on ${p.label}", ThemePacks.contrast(l, p.panel) >= 4.5)
            if (ThemePacks.contrast(c, p.panel) >= 4.5) assertEquals("$n on ${p.label} was changed though it already passed", c, l)
        }
        assertEquals(0xFFFFFFFF, ThemePacks.legible(0xFF000000, 0xFF000000, 21.0))
    }
}
