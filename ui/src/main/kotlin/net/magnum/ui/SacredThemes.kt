package net.magnum.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import net.magnum.core.ThemePacks

/*
 * Four themes from the ARS SACRA style bible (owner, 21 Dec 2026: "more sacred art ... UI design themes look and feel").
 * Every colour is a token the bible gives (syntheses/STYLE_BIBLE.md section 2, "Unified system palette"); where a bible colour is
 * too dark to read as small text on its ground (vermilion and lapis on the dark grounds), the text-safe value is the same hue
 * lifted only as far as WCAG asks, and both values are named below. The packs are held in the ui module (core ThemePacks is
 * not changed); ThemeState looks here first, so choosing one works exactly like choosing a core pack.
 *
 * Contrast (WCAG 2.1, computed by [wcagContrast]; body text aims at 7:1, nothing readable falls below 4.5:1):
 *   Maximal Gold  ink/ground 16.60  ink/panel 15.50  ink/raised 13.29  dim/panel 8.01  gold/panel 10.58  rubric/panel 5.50  lapis/panel 5.65
 *   Lapis         ink/ground 10.33  ink/panel 12.07  ink/raised  8.18  dim/panel 8.33  gold/panel  9.02  rubric/panel 6.73  lapis/panel 7.02
 *   Diagram Noir  ink/ground 15.65  ink/panel 14.38  ink/raised 12.32  dim/panel 7.74  gold/panel  6.25  rubric/panel 5.42  lapis/panel 6.32
 *   Parchment     ink/ground 11.31  ink/panel 15.50  ink/raised 13.37  dim/panel 7.05  gold/panel  6.38  rubric/panel 6.26  lapis/panel 10.33
 *   Body text where a background-field line crosses the ground (line 0.16 alpha under a 0.55 scrim): 15.14, 9.08, 14.68, 10.30.
 * Unit-style assertion (checked by hand against the figures above; ThemePacksTest-style):
 *   for (p in SacredThemes.ALL) for (c in SacredThemes.audit(p)) assert(c.ok) { "${p.label}: ${c.what} ${c.ratio}" }
 */
object SacredThemes {
    /** Bible tokens used below (hex as the bible prints them). */
    const val VOID_BLACK = 0xFF09090BL; const val WARM_BLACK = 0xFF171210L; const val NAVY_VOID = 0xFF0D1523L
    const val LAPIS_CORE = 0xFF20306BL; const val LAPIS_BRIGHT = 0xFF2B3E87L
    const val GOLD_PALE = 0xFFF2C758L; const val GOLD_LIGHT = 0xFFE8BD73L; const val GOLD_MID = 0xFFBC9035L; const val GOLD_SHADOW = 0xFF6F4C2BL
    const val VERMILION_BRIGHT = 0xFFC44F3AL; const val VERMILION_CORE = 0xFF933629L
    const val PARCHMENT = 0xFFE3C5A4L; const val IVORY = 0xFFF3EAD3L; const val STONE_LIGHT = 0xFFB4AA8AL

    val MAXIMAL_GOLD = ThemePacks.Pack("maxgold", "Maximal Gold", "Gold on the void: ivory text on warm black, modelled-gold headings, vermilion rubrics and lapis enamel.",
        VOID_BLACK, WARM_BLACK, 0xFF2A2018, IVORY, STONE_LIGHT, GOLD_LIGHT, "classic", null, "cinzel", "garamond", null,
        "ARS SACRA style bible, colourway A: gold family on void #09090B", "brass", "none")
    val LAPIS = ThemePacks.Pack("lapis", "Lapis", "Gold on lapis lazuli: a lapis ground, deeper lapis panels, pale gold headings and void accents.",
        LAPIS_CORE, 0xFF18255A, LAPIS_BRIGHT, IVORY, 0xFFCFC4A4, GOLD_PALE, "classic", null, "cinzel", "garamond", null,
        "ARS SACRA style bible: lapis #20306B with gold_pale for type on lapis", "plain", "none")
    val DIAGRAM_NOIR = ThemePacks.Pack("noir", "Diagram Noir", "Fine pale line on black and navy, with gold kept for the few things that matter.",
        VOID_BLACK, NAVY_VOID, 0xFF18233A, 0xFFE6E4DE, 0xFFA3A9B4, GOLD_MID, "classic", null, "noto_serif_display", null, null,
        "ARS SACRA style bible, colourway C: black/navy field, minimal gold", "plain", "none")
    val PARCHMENT_PAGE = ThemePacks.Pack("parchment", "Illuminated parchment", "A warm parchment page (never pure white) with ink text, vermilion rubrics and gold-ground initials.",
        PARCHMENT, IVORY, 0xFFEAD9B8, WARM_BLACK, 0xFF5A4A3E, GOLD_SHADOW, "classic", null, "im_fell", "garamond", null,
        "ARS SACRA style bible: parchment never pure white; bronze or gold_shadow type on parchment, never pale gold", "plain", "none")

    val ALL = listOf(MAXIMAL_GOLD, LAPIS, DIAGRAM_NOIR, PARCHMENT_PAGE)

    /** Rubric (vermilion) and lapis accents for text, per pack. The bible's own values are VERMILION_* and LAPIS_*; these are text-safe on the pack's panels. */
    data class Accents(val rubric: Long, val lapis: Long)
    private val ACCENTS = mapOf(
        "maxgold" to Accents(0xFFE0674F, 0xFF6F8BDB),      // vermilion_bright #C44F3A and lapis_bright #2B3E87, lifted to 4.5:1 on #171210
        "lapis" to Accents(0xFFF39A84, 0xFF9FB4EA),        // on lapis the rubric must be light: the same vermilion hue, lifted
        "noir" to Accents(0xFFE0674F, 0xFF7C97D6),
        "parchment" to Accents(VERMILION_CORE, LAPIS_CORE)) // exact bible tokens: vermilion_core and lapis_core read dark on parchment

    /** The sacred pack with [key], or null when [key] is a core pack. */
    fun byKey(key: String?): ThemePacks.Pack? = ALL.firstOrNull { it.key == key }

    /** True for a light ground (dark text): the parchment page. */
    fun isLight(p: ThemePacks.Pack): Boolean = ThemePacks.luminance(p.night) > 0.4

    /** The rubric and lapis text accents for any pack: the table above for the four, else the bible's colours made legible on the pack's panel. */
    fun accents(p: ThemePacks.Pack): Accents = ACCENTS[p.key] ?: derived.getOrPut(p.key) { Accents(legibleArgb(VERMILION_BRIGHT, p.panel), legibleArgb(LAPIS_BRIGHT, p.panel)) }
    private val derived = java.util.concurrent.ConcurrentHashMap<String, Accents>()

    /** The background-field style the pack suggests when it is chosen (the owner can change it): see [ReaderArt]. */
    fun suggestedField(p: ThemePacks.Pack): String? = when (p.key) { "maxgold" -> "guilloche"; "lapis", "noir" -> "lattice"; "parchment" -> "plain"; else -> null }

    /** WCAG 2.1 contrast ratio of two opaque ARGB colours, 1.0 to 21.0. Pure: no state. */
    fun wcagContrast(fg: Long, bg: Long): Double = ThemePacks.contrast(fg, bg)

    /** [fg] over [bg] at [alpha] (0..1), as opaque ARGB: what the eye sees where a faint background line crosses the ground. */
    fun blend(fg: Long, bg: Long, alpha: Double): Long {
        fun ch(v: Long, s: Int) = (v shr s and 0xFF).toDouble()
        fun mix(s: Int) = (ch(bg, s) + (ch(fg, s) - ch(bg, s)) * alpha).toLong().coerceIn(0L, 255L)
        return 0xFF000000L or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    /** The highest alpha a background-field line reaches on screen after the scrim (line alpha x what the scrim lets through). */
    const val FIELD_EFFECTIVE_ALPHA = 0.16 * 0.45

    /** The checks a sacred pack must pass: the core audit, rubric and lapis headings 4.5:1 on panels, and body text still 7:1 where a background line crosses the ground. */
    fun audit(p: ThemePacks.Pack): List<ThemePacks.Check> {
        val a = accents(p); val worst = blend(p.gold, p.night, FIELD_EFFECTIVE_ALPHA)
        return ThemePacks.audit(p) + listOf(ThemePacks.Check("rubric on panel", wcagContrast(a.rubric, p.panel), 4.5),
            ThemePacks.Check("lapis on panel", wcagContrast(a.lapis, p.panel), 4.5),
            ThemePacks.Check("text over the background field", wcagContrast(p.ink, worst), 7.0))
    }

    /**
     * [argb] made readable on [bg] at [need]: unchanged when it already is; otherwise the same hue moved step by step toward white on a dark
     * ground, or toward black on a light ground (core ThemePacks.legible only lightens, which cannot work on parchment).
     */
    fun legibleArgb(argb: Long, bg: Long, need: Double = 4.5): Long {
        if (ThemePacks.luminance(bg) <= 0.4) return ThemePacks.legible(argb, bg, need)
        if (wcagContrast(argb, bg) >= need) return argb
        val r = (argb shr 16 and 0xFF); val g = (argb shr 8 and 0xFF); val b = (argb and 0xFF)
        for (i in 1..40) { val t = 1.0 - i / 40.0
            val c = 0xFF000000L or ((r * t).toLong() shl 16) or ((g * t).toLong() shl 8) or (b * t).toLong()
            if (wcagContrast(c, bg) >= need) return c }
        return 0xFF000000L
    }
}

/** Rubric: the theme's vermilion for rubricated headings, verse numbers and step numbers (readable on its panels). */
val Rubric: Color get() = SacredThemes.accents(ThemeState.pack).rubric.c()
/** The theme's lapis accent for text and fine lines (readable on its panels); enamel fills use [StyleBible.LapisBlue]. */
val LapisAccent: Color get() = SacredThemes.accents(ThemeState.pack).lapis.c()
/** True when the theme in use is a light page (dark text). */
val LightPage: Boolean get() = SacredThemes.isLight(ThemeState.pack)

/** [c] made readable on the theme's panels, on light and dark themes alike. */
fun legibleOnTheme(c: Color): Color = SacredThemes.legibleArgb(c.toArgb().toLong() and 0xFFFFFFFFL, ThemeState.pack.panel).c()
