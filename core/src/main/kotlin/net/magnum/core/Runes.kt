package net.magnum.core


/**
 * The Elder Futhark: order, Unicode code points (names checked against the Unicode character names), common
 * transliteration and the three aettir. Interpretation comes from the books (Skinner L35-L37 first, then Thorsson,
 * NOR-0017), never from here. Order: Dagaz 23, Othala 24 (the order Thorsson and Skinner use; some sources swap them).
 */
object Runes {
    data class Rune(val n: Int, val name: String, val glyph: String, val sound: String, val unicodeName: String) {
        val aett: Int get() = (n - 1) / 8          // 0 Freyr's, 1 Hagal's, 2 Tyr's
        val inAett: Int get() = (n - 1) % 8 + 1
    }
    val AETTIR = listOf("Freyr's aett", "Hagal's aett", "Tyr's aett")

    /** Unicode character names, for the test that the glyphs are the right characters. */
    val UNICODE = listOf("FEHU FEOH FE F", "URUZ UR U", "THURISAZ THURS THORN", "ANSUZ A", "RAIDO RAD REID R", "KAUNA", "GEBO GYFU G",
        "WUNJO WYNN W", "HAGLAZ H", "NAUDIZ NYD NAUD N", "ISAZ IS ISS I", "JERAN J", "IWAZ EOH", "PERTHO PEORTH P", "ALGIZ EOLHX",
        "SOWILO S", "TIWAZ TIR TYR T", "BERKANAN BEORC BJARKAN B", "EHWAZ EH E", "MANNAZ MAN M", "LAUKAZ LAGU LOGR L", "INGWAZ",
        "DAGAZ DAEG D", "OTHALAN ETHEL O")

    val FUTHARK: List<Rune> = listOf(
        Triple("Fehu", 0x16A0, "f"), Triple("Uruz", 0x16A2, "u"), Triple("Thurisaz", 0x16A6, "th"), Triple("Ansuz", 0x16A8, "a"),
        Triple("Raidho", 0x16B1, "r"), Triple("Kenaz", 0x16B2, "k"), Triple("Gebo", 0x16B7, "g"), Triple("Wunjo", 0x16B9, "w"),
        Triple("Hagalaz", 0x16BA, "h"), Triple("Naudhiz", 0x16BE, "n"), Triple("Isa", 0x16C1, "i"), Triple("Jera", 0x16C3, "j"),
        Triple("Eihwaz", 0x16C7, "ei"), Triple("Perthro", 0x16C8, "p"), Triple("Elhaz", 0x16C9, "z/-R"), Triple("Sowilo", 0x16CA, "s"),
        Triple("Tiwaz", 0x16CF, "t"), Triple("Berkano", 0x16D2, "b"), Triple("Ehwaz", 0x16D6, "e"), Triple("Mannaz", 0x16D7, "m"),
        Triple("Laguz", 0x16DA, "l"), Triple("Ingwaz", 0x16DC, "ng"), Triple("Dagaz", 0x16DE, "d"), Triple("Othala", 0x16DF, "o"))
        .mapIndexed { i, (n, cp, s) -> Rune(i + 1, n, String(Character.toChars(cp)), s, UNICODE[i]) }

    /**
     * Younger Futhark (16), long-branch forms, in Thorsson's order (Northern Magic, NOR-0017); ids match that record's
     * entities "Rune (Younger) <id>". Aettir of 6, 5 and 5. Short-twig forms exist and are not shown.
     */
    data class Younger(val n: Int, val id: String, val name: String, val glyph: String) { val aett: Int get() = if (n <= 6) 0 else if (n <= 11) 1 else 2 }
    val YOUNGER: List<Younger> = listOf(
        Triple("fe", "fé", 0x16A0), Triple("ur", "úr", 0x16A2), Triple("thurs", "þurs", 0x16A6), Triple("ass", "áss", 0x16AC),
        Triple("reidh", "reið", 0x16B1), Triple("kaun", "kaun", 0x16B4), Triple("hagall", "hagall", 0x16BC), Triple("naudh", "nauðr", 0x16BE),
        Triple("iss", "íss", 0x16C1), Triple("ar", "ár", 0x16C5), Triple("sol", "sól", 0x16CB), Triple("tyr", "týr", 0x16CF),
        Triple("bjarkan", "bjarkan", 0x16D2), Triple("madhr", "maðr", 0x16D8), Triple("logr", "lögr", 0x16DA), Triple("yr", "ýr", 0x16E6))
        .mapIndexed { i, (id, nm, cp) -> Younger(i + 1, id, nm, String(Character.toChars(cp))) }

    /** Names other books use for the same rune, so the app can find Skinner's and Thorsson's rows. */
    val ALIASES = mapOf("Raidho" to listOf("Raido", "Raidho"), "Kenaz" to listOf("Kenaz", "Kaunaz", "Kauna"), "Naudhiz" to listOf("Naudhiz", "Nauthiz", "Naudiz"),
        "Isa" to listOf("Isa", "Isaz"), "Jera" to listOf("Jera", "Jeran", "Jeraz"), "Eihwaz" to listOf("Eihwaz", "Eiwaz", "Ihwaz", "Iwaz"),
        "Perthro" to listOf("Perthro", "Perth", "Pertho"), "Elhaz" to listOf("Elhaz", "Algiz"), "Sowilo" to listOf("Sowilo", "Sowelu"),
        "Berkano" to listOf("Berkano", "Berkana", "Berkanan"), "Laguz" to listOf("Laguz", "Laukaz"), "Ingwaz" to listOf("Ingwaz", "Inguz"),
        "Othala" to listOf("Othala", "Othila", "Othalan", "Odhala"), "Thurisaz" to listOf("Thurisaz", "Thurs"), "Wunjo" to listOf("Wunjo", "Wunjaz"),
        "Hagalaz" to listOf("Hagalaz", "Haglaz"), "Mannaz" to listOf("Mannaz"), "Dagaz" to listOf("Dagaz"))
    fun names(r: Rune) = ALIASES[r.name] ?: listOf(r.name)

    /**
     * Modern Latin -> Elder Futhark transliteration (a convention, not a historical spelling rule): th, ng, ei first;
     * c, k, q -> Kenaz; x -> ks; y -> Jera; v -> Uruz; z -> Elhaz. Other characters pass through.
     */
    fun write(latin: String): String {
        val s = latin.lowercase(); val out = StringBuilder(); var i = 0
        fun g(name: String) = FUTHARK.first { it.name == name }.glyph
        val single = mapOf('a' to "Ansuz", 'b' to "Berkano", 'c' to "Kenaz", 'k' to "Kenaz", 'q' to "Kenaz", 'd' to "Dagaz", 'e' to "Ehwaz",
            'f' to "Fehu", 'g' to "Gebo", 'h' to "Hagalaz", 'i' to "Isa", 'j' to "Jera", 'y' to "Jera", 'l' to "Laguz", 'm' to "Mannaz",
            'n' to "Naudhiz", 'o' to "Othala", 'p' to "Perthro", 'r' to "Raidho", 's' to "Sowilo", 't' to "Tiwaz", 'u' to "Uruz",
            'v' to "Uruz", 'w' to "Wunjo", 'z' to "Elhaz")
        while (i < s.length) {
            when {
                s.startsWith("th", i) -> { out.append(g("Thurisaz")); i += 2 }
                s.startsWith("ng", i) -> { out.append(g("Ingwaz")); i += 2 }
                s[i] == 'x' -> { out.append(g("Kenaz")).append(g("Sowilo")); i++ }
                s[i] == ' ' -> { out.append('᛫'); i++ }      // RUNIC SINGLE PUNCTUATION as word divider
                single.containsKey(s[i]) -> { out.append(g(single.getValue(s[i]))); i++ }
                else -> { out.append(s[i]); i++ }
            }
        }
        return out.toString()
    }

    /**
     * Staves that look the same either way up, so they cannot lie reversed. Decided from the glyph shapes themselves (tools/rune_symmetry.py
     * turns each glyph a half-turn and compares; checked by eye): Gebo, Hagalaz, Naudhiz, Isa, Jera, Eihwaz, Ingwaz, Dagaz.
     * Sowilo is added: its usual three-stroke form is also unchanged by a half-turn (the four-stroke form drawn here only mirrors).
     */
    val SAME_EITHER_WAY = setOf("Gebo", "Hagalaz", "Naudhiz", "Isa", "Jera", "Eihwaz", "Ingwaz", "Dagaz", "Sowilo")

    data class Drawn(val rune: Rune, val reversed: Boolean)
    /**
     * Take [count] staves out of the bag one at a time (no stave twice). With [reversals] (some readers read "murkstaves") each stave lies as
     * it comes to hand, either way up with even odds, except the staves that look the same either way up, which are never reversed.
     */
    fun draw(count: Int, reversals: Boolean, rnd: java.util.Random = EntropyPool()): List<Drawn> {
        val bag = FUTHARK.toMutableList(); val out = mutableListOf<Drawn>()
        repeat(count.coerceIn(1, 24)) { val r = bag.removeAt(rnd.nextInt(bag.size)); val turned = rnd.nextBoolean(); out += Drawn(r, reversals && turned && r.name !in SAME_EITHER_WAY) }
        return out
    }
}
