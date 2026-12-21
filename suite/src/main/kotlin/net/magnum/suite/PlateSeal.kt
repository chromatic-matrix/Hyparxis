package net.magnum.suite

import net.magnum.core.Kamea
import net.magnum.core.Lang

/**
 * Kamea seal tracer for the plate composer: a name, letter by letter, as a line through the cells of the planet's square.
 * Letter values come from the app's gematria (net.magnum.core.Lang, standard values); the reduction is the common modern one
 * (Kamea.reduce with only the zeros needed dropped). The result is traced by the app, not copied from a printed seal.
 */
object PlateSeal {
    /** A Hebrew name the app already holds, with its record in the app's amulet data (Swart) and the page. */
    data class HeldName(val key: String, val latin: String, val hebrew: String, val planet: String, val role: String, val record: String, val page: String)

    const val SOURCE = "Swart, The Book of Seals & Amulets, as recorded in the app's amulet data (Hebrew confirmed on the page image)"

    /**
     * Copied letter for letter from the app's amulet records (assets/amulets.json, records SW-095 to SW-115), where each spelling is
     * marked "confirmed on page image". Roles follow Agrippa, Three Books II.22 (planetary squares). Names whose
     * record spelling is uncertain (the bracketed letter in SW-104's Yofi'el) are left out.
     */
    val HELD: List<HeldName> = listOf(
        HeldName("shabetai", "Shabetai", "שבתאי", "Saturn", "name of the planet", "SW-095", "120"),
        HeldName("agiel", "Agi'el", "אגיאל", "Saturn", "intelligence", "SW-095", "120"),
        HeldName("zazel", "Zazel", "זאזל", "Saturn", "spirit", "SW-095", "120"),
        HeldName("tzedek", "Tzedek", "צדק", "Jupiter", "name of the planet", "SW-104", "132"),
        HeldName("hismael", "Hisma'el", "הסמאל", "Jupiter", "spirit", "SW-104", "132"),
        HeldName("madim", "Madim", "מאדים", "Mars", "name of the planet", "SW-109", "143"),
        HeldName("graphiel", "Grafi'el", "גראפיאל", "Mars", "intelligence", "SW-109", "143"),
        HeldName("bartzabel", "Bartzab'el", "ברצבאל", "Mars", "spirit", "SW-109", "143"),
        HeldName("shemesh", "Shemesh", "שמש", "Sun", "name of the planet", "SW-111", "149"),
        HeldName("nachiel", "Nachi'el", "נכיאל", "Sun", "intelligence", "SW-111", "149"),
        HeldName("sorath", "Sorat", "סורת", "Sun", "spirit", "SW-111", "149"),
        HeldName("nogah", "Nogah", "נוגה", "Venus", "name of the planet", "SW-112", "151"),
        HeldName("hagiel", "Hagi'el", "הגיאל", "Venus", "intelligence", "SW-112", "151"),
        HeldName("bneiserafim", "Bnei Serafim", "בני שרפים", "Venus", "intelligences", "SW-112", "151"),
        HeldName("kedemel", "Kedem'el", "קדמאל", "Venus", "spirit", "SW-112", "151"),
        HeldName("kochav", "Kochav", "כוכב", "Mercury", "name of the planet", "SW-114", "158"),
        HeldName("tiriel", "Tiri'el", "טיריאל", "Mercury", "intelligence", "SW-114", "158"),
        HeldName("taphthartharath", "Taftartarat", "תפתרתרת", "Mercury", "spirit", "SW-114", "158"),
        HeldName("levanah", "Levanah", "לבנה", "Moon", "name of the planet", "SW-115", "160"),
        HeldName("chashmodai", "Chashmodai", "חשמודאי", "Moon", "spirit", "SW-115", "160"),
        HeldName("shedbarshemot", "Shed Barshemot Sartatan", "שד ברשמות שרתתן", "Moon", "spirit of the spirits", "SW-115", "160"),
        HeldName("malcha", "Malcha ba-Tarshisim ad ba-Ruach Shechakim", "מלכא בתרשיסים עד ברוח שחקים", "Moon", "intelligence of the intelligences", "SW-115", "160"),
    )

    fun held(key: String): HeldName? = HELD.firstOrNull { it.key == key }

    const val RULE = "A common modern method (values above the square's highest number are reduced by dropping zeros)."
    const val LABEL = "Traced by the app; not copied from a printed seal."
    const val LEGEND = "Small circle: where the name begins. Short bar across the line: where it ends. The line joins the cells in the order of the letters."
    const val LATIN_NOTE = "Hebrew spelling made from your Latin letters by the app's approximate rule (inner vowels dropped except I/Y and O/U; " +
        "a first A or E becomes Aleph). It is not a sourced spelling: check it before you use it."

    /** One letter of the trace: the letter, its name, its value, the value after reduction, and its cell (row, column), or null if the square has no such number. */
    data class Step(val glyph: Char, val name: String, val value: Int, val reduced: Int, val cell: Pair<Int, Int>?)

    fun letterName(c: Char): String = Lang.HEBREW.firstOrNull { it.glyph == c || it.finalGlyph == c }?.name ?: c.toString()

    /** The steps for a Hebrew name on [square]: each letter's standard value (finals count as their base letter), reduced to fit. */
    fun steps(hebrew: String, square: List<List<Int>>): List<Step> {
        val n = square.size; val max = n * n
        val where = buildMap { square.forEachIndexed { r, row -> row.forEachIndexed { c, v -> put(v, r to c) } } }
        return Lang.hebLetters(hebrew).map { c ->
            val v = Lang.gematria(c.toString()); val red = Kamea.reduce(v, max, full = false)
            Step(c, letterName(c), v, red, where[red])
        }
    }

    /** The cells to join, in order; a letter that lands in the same cell as the one before is kept once (the line cannot move). */
    fun path(steps: List<Step>): List<Pair<Int, Int>> = steps.mapNotNull { it.cell }.fold(mutableListOf()) { acc, c -> if (acc.lastOrNull() != c) acc += c; acc }

    /** The Hebrew for a typed Latin name, by the app's approximate rule. */
    fun fromLatin(latin: String): String = Lang.latinToHebrew(PlateSpec.cleanLatin(latin))
}
