package net.magnum.core

/**
 * Qabalistic letter operations and number breakdowns.
 *
 * Temurah (letter exchange) by the three classical tables: AtBash (first with last: א↔ת, ב↔ש…), AlBam (the alphabet halved,
 * the first half over the second: א↔ל, ב↔מ… כ↔ת) and AvGad (each letter to the next, ת back to א). Final forms are read as
 * their ordinary letters before the exchange. Notariqon: the initials, or the last letters, of the words of a phrase, read
 * as a word (as AGLA is made from Atah Gibor Le-olam Adonai). Every sum can be shown letter by letter.
 */
object LangTools {
    private val ALEPH_BET = Lang.HEBREW.map { it.glyph }
    private val FINAL_TO_BASE = Lang.HEBREW.filter { it.finalGlyph != null }.associate { it.finalGlyph!! to it.glyph }
    fun base(c: Char) = FINAL_TO_BASE[c] ?: c

    enum class Temurah(val label: String) { ATBASH("AtBash"), ALBAM("AlBam"), AVGAD("AvGad"), AVGAD_BACK("AvGad reversed (each to the one before)") }

    fun exchange(c: Char, t: Temurah): Char { val i = ALEPH_BET.indexOf(base(c)); if (i < 0) return c
        return ALEPH_BET[when (t) { Temurah.ATBASH -> 21 - i; Temurah.ALBAM -> (i + 11) % 22; Temurah.AVGAD -> (i + 1) % 22; Temurah.AVGAD_BACK -> (i + 21) % 22 }] }
    fun temurah(s: String, t: Temurah): String = s.map { exchange(it, t) }.joinToString("")

    /** Notariqon: first (or last) letter of each word. */
    fun notariqon(s: String, last: Boolean = false): String = s.split(Regex("\\s+")).map { w -> w.filter { Lang.hebLetters(it.toString()).isNotEmpty() || it.isLetter() } }
        .filter { it.isNotEmpty() }.map { if (last) it.last() else it.first() }.joinToString("")

    /** "א 1 + ג 3 + ל 30 + א 1 = 35" for a Hebrew word by the chosen method. */
    fun formula(s: String, m: Lang.Method = Lang.Method.STANDARD): String { val ls = Lang.hebLetters(s)
        if (ls.isEmpty()) return ""; return ls.map { "$it ${Lang.gematria(it.toString(), m)}" }.joinToString(" + ") + " = " + Lang.gematria(ls, m) }

    fun greekFormula(s: String): String { val ls = Lang.stripAccents(s).filter { Lang.isopsephy(it.toString()) > 0 }
        if (ls.isEmpty()) return ""; return ls.map { "$it ${Lang.isopsephy(it.toString())}" }.joinToString(" + ") + " = " + Lang.isopsephy(ls) }

    // ── Your own scheme ──────────────────────────────────────────────────────────────────────────────────────────────

    /** A letter-value table you define (for the Latin alphabet or any letters). Parsed from "A=1 B=2 …" or one pair a line. */
    data class Scheme(val name: String, val values: Map<Char, Int>) {
        fun value(s: String) = s.uppercase().sumOf { values[it] ?: 0 }
        fun formula(s: String): String { val ls = s.uppercase().filter { it in values }
            return if (ls.isEmpty()) "" else ls.map { "$it ${values.getValue(it)}" }.joinToString(" + ") + " = " + value(ls) }
        fun text() = values.entries.sortedBy { it.key }.joinToString(" ") { "${it.key}=${it.value}" }
    }
    fun parseScheme(name: String, text: String): Scheme = Scheme(name.trim(), Regex("(\\S)\\s*[=:]\\s*(-?\\d+)").findAll(text).associate { it.groupValues[1].uppercase()[0] to it.groupValues[2].toInt() })

    class Schemes(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("gematria_schemes", android.content.Context.MODE_PRIVATE)
        fun all(): List<Scheme> = sp.all.map { (k, v) -> parseScheme(k, v as String) }.sortedBy { it.name }
        fun save(s: Scheme) = sp.edit().putString(s.name, s.text()).apply()
        fun remove(name: String) = sp.edit().remove(name).apply()
    }

    // ── Roots, vowel points, comparison ──────────────────────────────────────────────────────────────────────────────

    /** Hebrew letters only, finals read as ordinary letters. */
    fun consonants(s: String) = Lang.hebLetters(s).map { base(it) }.joinToString("")
    /** Words containing the root's letters in order (other letters may come between), e.g. root שמר in משמרת. */
    fun hasRoot(word: String, root: String): Boolean { val r = consonants(root); if (r.isEmpty()) return false; var i = 0
        for (c in consonants(word)) if (i < r.length && c == r[i]) i++; return i == r.length }

    /** Vowel points and cantillation marks (U+0591–U+05C7) removed, letters kept. */
    fun stripPoints(s: String) = s.filter { it.code !in 0x0591..0x05C7 || it.code in setOf(0x05BE, 0x05C0, 0x05C3, 0x05C6) }
    /** The marks in a pointed word: (mark, its Unicode name). */
    fun points(s: String): List<Pair<Char, String>> = s.filter { it.code in 0x0591..0x05C7 && it !in stripPoints(it.toString()) }
        .map { it to (Character.getName(it.code) ?: "U+%04X".format(it.code)) }

    data class Compare(val a: Map<Lang.Method, Int>, val b: Map<Lang.Method, Int>, val sharedLetters: String, val equalBy: List<Lang.Method>)
    fun compare(a: String, b: String): Compare { val va = Lang.Method.values().associateWith { Lang.gematria(a, it) }; val vb = Lang.Method.values().associateWith { Lang.gematria(b, it) }
        return Compare(va, vb, consonants(a).toSet().intersect(consonants(b).toSet()).joinToString(""), Lang.Method.values().filter { va[it] == vb[it] && va[it]!! > 0 }) }
}
