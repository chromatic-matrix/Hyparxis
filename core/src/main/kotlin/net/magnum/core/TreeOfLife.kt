package net.magnum.core

/** Geometry of the Golden Dawn Tree of Life and a reader for Liber 777's colour names. */
object TreeOfLife {
    val SEPHIROTH = listOf("Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth")
    /** Diagram coordinates (x: -1 left pillar … 1 right pillar as the reader looks at the page; y: 0 top … 9 bottom). Node 0 = Daath. */
    val POS: Map<Int, Pair<Float, Float>> = mapOf(
        1 to (0f to 0f), 2 to (1f to 1f), 3 to (-1f to 1f), 0 to (0f to 2f), 4 to (1f to 3f), 5 to (-1f to 3f),
        6 to (0f to 4f), 7 to (1f to 5.5f), 8 to (-1f to 5.5f), 9 to (0f to 6.5f), 10 to (0f to 8.2f))
    /** The 22 paths: number to the two Sephiroth they join (Golden Dawn arrangement; checked against Liber 777 col. XII and Greer). */
    val PATHS: Map<Int, Pair<Int, Int>> = mapOf(
        11 to (1 to 2), 12 to (1 to 3), 13 to (1 to 6), 14 to (2 to 3), 15 to (2 to 6), 16 to (2 to 4), 17 to (3 to 6), 18 to (3 to 5),
        19 to (4 to 5), 20 to (4 to 6), 21 to (4 to 7), 22 to (5 to 6), 23 to (5 to 8), 24 to (6 to 7), 25 to (6 to 9), 26 to (6 to 8),
        27 to (7 to 8), 28 to (7 to 9), 29 to (7 to 10), 30 to (8 to 9), 31 to (8 to 10), 32 to (9 to 10))
    val LETTERS = listOf("א", "ב", "ג", "ד", "ה", "ו", "ז", "ח", "ט", "י", "כ", "ל", "מ", "נ", "ס", "ע", "פ", "צ", "ק", "ר", "ש", "ת")
    fun letter(path: Int) = LETTERS.getOrElse(path - 11) { "" }
    val SCALES = listOf("XV" to "King (Atziluth)", "XVI" to "Queen (Briah)", "XVII" to "Prince (Yetzirah)", "XVIII" to "Princess (Assiah)")

    enum class Pattern { SOLID, FLECKED, RAYED, QUARTERED, BANDS }
    /** A drawable reading of a colour name: colours (ARGB) and how they combine. [exact] is false when a word was not recognised. */
    data class Swatch(val colors: List<Long>, val pattern: Pattern, val exact: Boolean)

    private val BASE: List<Pair<String, Long>> = listOf(
        "white brilliance" to 0xFFFFFFF4, "brilliance" to 0xFFFFFFF4, "brilliant flame" to 0xFFFF7A1A, "bright pale yellow" to 0xFFFFF59A,
        "new yellow leather" to 0xFFD8B26E, "mother-of pearl" to 0xFFE6E2EC, "pearl grey" to 0xFFD9D9E3, "stone colour" to 0xFF9E9A8E,
        "slate grey" to 0xFF708090, "early spring green" to 0xFF8BD94A, "sea-green" to 0xFF2E8B57, "pale green" to 0xFF98FB98,
        "emerald green" to 0xFF0F9D58, "blue emerald green" to 0xFF0E8E7E, "yellow green" to 0xFF9ACD32, "olive-green" to 0xFF6B7D2A,
        "blue-green" to 0xFF0D98BA, "green blue" to 0xFF0D98BA, "sky-blue" to 0xFF87CEEB, "sky blue" to 0xFF87CEEB, "soft blue" to 0xFF7FA7E8,
        "venetian red" to 0xFFC80815, "red orange" to 0xFFFF5320, "red-russet" to 0xFF9A3A1C, "gold amber" to 0xFFF5B400,
        "rose of cerise" to 0xFFDE3163, "pink rose" to 0xFFE8608A, "greenish brown" to 0xFF556B2F, "pinksh brown" to 0xFFC4A484,
        "indigo brown" to 0xFF2B2540, "plum colour" to 0xFF8E4585, "violet purple" to 0xFF6A1B9A, "orange scarlet" to 0xFFFF4500,
        "scarlet red" to 0xFFE8160C, "blue black" to 0xFF141A33, "prismatic" to 0xFFFFFFFF,
        "white" to 0xFFFFFFFF, "black" to 0xFF111111, "grey" to 0xFF808080, "silver" to 0xFFC0C0C8, "gold" to 0xFFFFD54A, "amber" to 0xFFFFBF00,
        "yellow" to 0xFFFFE600, "green" to 0xFF2E9E3E, "emerald" to 0xFF0F9D58, "olive" to 0xFF808000, "citrine" to 0xFFD4C04A, "russet" to 0xFF80461B,
        "brown" to 0xFF6B4226, "maroon" to 0xFF800000, "red" to 0xFFE0201B, "scarlet" to 0xFFFF2400, "vermillion" to 0xFFE34234, "crimson" to 0xFFDC143C,
        "pink" to 0xFFFFB6C1, "rose" to 0xFFE8608A, "cerise" to 0xFFDE3163, "salmon" to 0xFFFA8072, "orange" to 0xFFFF8C00, "mauve" to 0xFFC08EBF,
        "plum" to 0xFF8E4585, "purple" to 0xFF7B2D8E, "violet" to 0xFF7F00FF, "indigo" to 0xFF3F00B5, "blue" to 0xFF1F4FE0, "azure" to 0xFF3399FF,
        "buff" to 0xFFDAA06D, "lavender" to 0xFFB57EDC, "magenta" to 0xFFD0208C, "indigo-brown" to 0xFF2B2540, "leather" to 0xFFD8B26E)

    private fun scale(c: Long, f: Float): Long {   // f > 0 lighten toward white, f < 0 darken toward black
        val r = (c shr 16 and 0xFF).toInt(); val g = (c shr 8 and 0xFF).toInt(); val b = (c and 0xFF).toInt()
        fun ch(v: Int) = if (f >= 0) (v + (255 - v) * f).toInt() else (v * (1 + f)).toInt()
        return 0xFF000000 or (ch(r).toLong() shl 16) or (ch(g).toLong() shl 8) or ch(b).toLong()
    }

    /** One colour phrase, e.g. "deep warm olive", "cold pale blue". */
    fun colour(phrase: String): Long? {
        val p = phrase.lowercase().replace(Regex("\\(.*?\\)|\\*"), " ").replace("greenish", "green").replace("yellowish", "yellow").replace("blueish", "blue").trim()
        val hit = BASE.filter { p.contains(it.first) }.maxByOrNull { it.first.length } ?: return null
        var c = hit.second
        if (Regex("\\b(pale|light|clear|early)\\b").containsMatchIn(p)) c = scale(c, 0.35f)
        if (Regex("\\b(very dark|near black)\\b").containsMatchIn(p)) c = scale(c, -0.65f)
        else if (Regex("\\b(deep|dark|livid)\\b").containsMatchIn(p)) c = scale(c, -0.35f)
        if (Regex("\\b(dull|cold)\\b").containsMatchIn(p)) c = scale(c, -0.12f)
        return c
    }

    /** Normalises the spelling variants of 777 and Greer ("rayed with", "bluish", "vermilion", "gray"). */
    fun normalise(name: String): String = name.lowercase().replace("rayed with", "rayed").replace("flecked with", "flecked").replace("tinged with", "tinged")
        .replace("bluish", "blue").replace("brownish", "brown").replace("greenish", "green").replace("yellowish", "yellow").replace("gray", "grey")
        .replace("vermilion", "vermillion").replace("nearing black", "near black").replace("blue-black", "blue black").replace("color of ", "")
        .replace("colour of ", "").replace(Regex(",? like a (black )?beetle.*$|\\(like a black beetle\\)"), "").replace("brilliant white", "white brilliance").replace("rose pink", "pink rose").replace(Regex("\\s+"), " ").trim()

    /** [fallback] supplies the base when the name says "as Briah/Queen scale, but …". */
    fun swatch(name: String, fallback: String? = null): Swatch {
        var n = normalise(name)
        if (n.startsWith("as ")) {
            val base = fallback?.let { colour(normalise(it)) } ?: 0xFF808080
            val acc = n.substringAfter("flecked ", "").let { colour(it) }
            return Swatch(listOfNotNull(base, acc), if (acc != null) Pattern.FLECKED else Pattern.SOLID, fallback != null)
        }
        if ("prismatic" in n) return Swatch(listOf(0xFFE0201B, 0xFFFF8C00, 0xFFFFE600, 0xFF2E9E3E, 0xFF1F4FE0, 0xFF3F00B5, 0xFF7F00FF), Pattern.BANDS, true)
        val (pattern, parts) = when {
            " flecked " in n || ", flecked" in n || n.startsWith("flecked") -> Pattern.FLECKED to n.split(Regex(",? ?flecked "), 2)
            " rayed " in n || ", rayed" in n -> Pattern.RAYED to n.split(Regex(",? ?rayed "), 2)
            "quartered" in n || n.count { it == ',' } >= 2 -> Pattern.QUARTERED to n.replace("(quartered)", "").split(Regex(",| and "))
            " tinged " in n || " merging " in n || ", tinged" in n -> Pattern.RAYED to n.split(Regex(",? ?(tinged|merging) "), 2)
            " and " in n -> Pattern.RAYED to n.split(" and ", limit = 2)
            else -> Pattern.SOLID to listOf(n)
        }
        val words = parts.flatMap { it.split(Regex(" or | & |, | and ")) }.map { it.trim(' ', ',', '.') }.filter { it.isNotBlank() }
        val cols = words.mapNotNull { colour(it) }
        val exact = cols.size == words.size && cols.isNotEmpty()
        return when {
            cols.isEmpty() -> Swatch(listOf(0xFF808080), Pattern.SOLID, false)
            cols.size == 1 -> Swatch(cols, Pattern.SOLID, exact)
            else -> Swatch(cols, pattern, exact)
        }
    }
}
