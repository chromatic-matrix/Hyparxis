package net.magnum.core

import kotlin.math.pow

/**
 * Theme packs (T-VIS-01): a pack is a named set of base colours plus the look-and-feel settings that go with it
 * (palette, backdrop universe, title face, body face, accent). Choosing a pack writes those settings in one tap;
 * every one of them can still be changed afterwards. All packs are original colour designs for these apps; they
 * are dark-surface packs because many screens draw light text directly.
 *
 * Every pack is checked in ThemePacksTest against WCAG 2.1 contrast: body text 7:1 (AAA) on the background and on
 * panels, secondary text and headings 4.5:1 (AA) on panels and on raised surfaces.
 */
object ThemePacks {
    const val VERSION = 1

    data class Pack(
        val key: String, val label: String, val about: String,
        val night: Long, val panel: Long, val raised: Long, val ink: Long, val dim: Long, val gold: Long,
        /** Settings written when the pack is chosen. null = leave the owner's current choice alone. */
        val palette: String?, val universe: String?, val titleFont: String?, val font: String?, val accent: String?,
        val inspiration: String,
        /** Card material and decoration layers (null = leave as chosen). */
        val material: String? = null, val ornament: String? = null)

    val ALL = listOf(
        Pack("midnight", "Midnight Gold", "The apps' own look: indigo night, violet panels, gold headings.",
            0xFF0B0A1A, 0xFF16142E, 0xFF221F42, 0xFFEDE8F7, 0xFFA9A3C7, 0xFFE3C26B, "lumiere", "nebula", "auto", null, "ruler",
            "night sky; the default since the first builds"),
        Pack("kemet", "Temple of Kemet", "Lapis night and temple gold, under the painted star ceiling.",
            0xFF07101F, 0xFF0F1D36, 0xFF1A2C4D, 0xFFF3EAD3, 0xFFB9B196, 0xFFE8B84A, "lumiere", "kemet", "cinzel", null, "Sun",
            "lapis and gold of Egyptian temple ceilings (colour idea only; no artwork copied)", "stone", "kemet"),
        Pack("emerald", "Emerald Tablet", "Deep green of the alchemist's glass with copper headings and living roots behind.",
            0xFF06140F, 0xFF0E241B, 0xFF16362A, 0xFFE6F2E4, 0xFFA3BCA9, 0xFFD9A05B, "lumiere", "viridarium", "metamorphous", null, "Venus",
            "alchemical verdigris and copper; botanical growth"),
        Pack("techno", "Technomancer", "Cold cyan instrument light on black glass, with range rings behind.",
            0xFF04080F, 0xFF0A1622, 0xFF12283A, 0xFFE2F6FF, 0xFF93B5C9, 0xFF5FE3F0, "lumiere", "aether", "orbitron", null, "ruler",
            "instrument panels and star charts; science fiction interfaces in general, none in particular"),
        Pack("hypersigil", "Violet Gate", "Violet dusk and rose gold, with the ring tunnel behind.",
            0xFF120818, 0xFF1F1030, 0xFF2C1A44, 0xFFF4E9FB, 0xFFBFA8D3, 0xFFF2B5A0, "lumiere", "hyperion", "cinzel_decorative", null, "ruler",
            "visionary art colour: violet, magenta, rose gold"),
        Pack("scriptorium", "Scriptorium", "Dark leather and vellum ink: a plain reading theme with a book face, no moving backdrop.",
            0xFF15100B, 0xFF241B12, 0xFF33271B, 0xFFF1E4CC, 0xFFBBA98B, 0xFFD8B36A, "classic", null, "im_fell", "garamond", "ruler",
            "old libraries: leather bindings, vellum, iron-gall ink"),
        Pack("void", "Black Mirror", "True black for OLED screens: the lowest-power theme, no backdrop.",
            0xFF000000, 0xFF0D0D13, 0xFF1A1A22, 0xFFEAEAF0, 0xFFA6A6B6, 0xFFE3C26B, "classic", null, "auto", null, "ruler",
            "the scrying mirror; also the battery-saving choice", "plain", "none"),
        // The seven styles chosen in the personalization answers (S04-Q01), each mixing world, material, decoration and type.
        Pack("hud", "Celestial HUD", "Instrument light on frosted glass over seven trailing orbits, with corner brackets and range ticks.",
            0xFF02060C, 0xFF07131D, 0xFF0E2232, 0xFFE4F7FF, 0xFF8FB8CC, 0xFF6FF0E8, "lumiere", "orbits", "rajdhani", null, "ruler",
            "observatory consoles and star-tracker displays in general", "frosted", "hud"),
        Pack("aurum", "AMOLED Gold Luxury", "True black and polished brass over a deep-field sky, with Seed of Life corners.",
            0xFF000000, 0xFF17140D, 0xFF221E13, 0xFFF2ECDD, 0xFFB3A88E, 0xFFE8C56A, "lumiere", "deepfield", "cinzel", null, "Sun",
            "gold leaf on black lacquer; deep-field space imagery", "brass", "sacred"),
        Pack("fractal", "Psychedelic Fractal", "A breathing six-fold kaleidoscope behind liquid-metal cards.",
            0xFF0B0414, 0xFF180A26, 0xFF241238, 0xFFF7EAFF, 0xFFC3A6DA, 0xFFFF9BE0, "lumiere", "fractal", "cinzel_decorative", null, "ruler",
            "visionary and fractal art in general", "liquid", "sacred"),
        Pack("crystal", "Crystalline Glass", "Prismatic crystal facets and crystal-edged cards in cool light.",
            0xFF070814, 0xFF10132A, 0xFF1A1F3E, 0xFFEEF2FF, 0xFFA9B2D6, 0xFFB9E6FF, "lumiere", "crystal", "metamorphous", null, "ruler",
            "quartz, selenite and lead crystal", "crystal", "sacred"),
        Pack("deco", "Art Deco Astronomy", "Navy, cream and brass with stepped corners and sunbursts, under aurora curtains.",
            0xFF070B16, 0xFF0E1528, 0xFF18223B, 0xFFF4EEDF, 0xFFB8B09A, 0xFFE2B866, "lumiere", "aurora", "noto_serif_display", null, "Sun",
            "1920s-30s observatory, planetarium and ocean-liner design in general", "brass", "deco"),
        Pack("grimoire", "Illuminated Grimoire", "Leather, vellum and rubric red in a ruled manuscript frame, over marbled endpapers.",
            0xFF120C07, 0xFF22180F, 0xFF302317, 0xFFF3E6CC, 0xFFBFAB88, 0xFFE0B65E, "classic", "fluid", "unifraktur", "garamond", "ruler",
            "illuminated manuscripts and hand-marbled papers in general", "stone", "grimoire"))

    fun byKey(k: String?): Pack = ALL.firstOrNull { it.key == k } ?: ALL[0]

    /** WCAG 2.1 relative luminance of an ARGB colour (alpha ignored). */
    fun luminance(argb: Long): Double {
        fun ch(v: Long): Double { val c = v / 255.0; return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * ch(argb shr 16 and 0xFF) + 0.7152 * ch(argb shr 8 and 0xFF) + 0.0722 * ch(argb and 0xFF)
    }
    /** WCAG 2.1 contrast ratio, 1.0 to 21.0. */
    fun contrast(a: Long, b: Long): Double { val la = luminance(a); val lb = luminance(b); return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05) }

    data class Check(val what: String, val ratio: Double, val need: Double) { val ok get() = ratio >= need }

    /** The contrast checks a pack must pass. */
    fun audit(p: Pack): List<Check> = listOf(
        Check("text on background", contrast(p.ink, p.night), 7.0), Check("text on panel", contrast(p.ink, p.panel), 7.0),
        Check("text on raised surface", contrast(p.ink, p.raised), 7.0), Check("secondary text on panel", contrast(p.dim, p.panel), 4.5),
        Check("secondary text on raised surface", contrast(p.dim, p.raised), 4.5), Check("headings on panel", contrast(p.gold, p.panel), 4.5),
        Check("headings on raised surface", contrast(p.gold, p.raised), 4.5), Check("panel edge against background", contrast(p.raised, p.night), 1.15))

    /**
     * A colour that is readable as text on [bg]: [argb] itself when it already reaches [need], otherwise the same hue
     * lightened step by step toward white until it does. Used for the planetary accents, three of which (Saturn,
     * Jupiter, Mars) are too dark for small headings on every pack as first chosen.
     */
    fun legible(argb: Long, bg: Long, need: Double = 4.5): Long {
        if (contrast(argb, bg) >= need) return argb
        val r = (argb shr 16 and 0xFF).toInt(); val g = (argb shr 8 and 0xFF).toInt(); val b = (argb and 0xFF).toInt()
        for (i in 1..40) {
            val t = i / 40.0
            val c = 0xFF000000 or ((r + (255 - r) * t).toLong() shl 16) or ((g + (255 - g) * t).toLong() shl 8) or (b + (255 - b) * t).toLong()
            if (contrast(c, bg) >= need) return c
        }
        return 0xFFFFFFFF
    }
}
