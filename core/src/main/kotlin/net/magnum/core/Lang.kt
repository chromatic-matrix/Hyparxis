package net.magnum.core

import java.text.Normalizer

/**
 * Scripts, transliteration and number values: Hebrew (gematria), Greek (isopsephy), English, Enochian letter names, Egyptian uniliterals.
 * Letter values are the standard traditional ones. Latin-to-script helpers are approximate spellings and say so in the UI.
 */
object Lang {
    data class HebLetter(val glyph: Char, val name: String, val latin: String, val value: Int, val finalGlyph: Char? = null, val finalValue: Int? = null)
    val HEBREW = listOf(
        HebLetter('א', "Aleph", "A", 1), HebLetter('ב', "Beth", "B", 2), HebLetter('ג', "Gimel", "G", 3), HebLetter('ד', "Daleth", "D", 4),
        HebLetter('ה', "Heh", "H", 5), HebLetter('ו', "Vav", "V", 6), HebLetter('ז', "Zayin", "Z", 7), HebLetter('ח', "Cheth", "Ch", 8),
        HebLetter('ט', "Teth", "T", 9), HebLetter('י', "Yod", "Y", 10), HebLetter('כ', "Kaph", "K", 20, 'ך', 500), HebLetter('ל', "Lamed", "L", 30),
        HebLetter('מ', "Mem", "M", 40, 'ם', 600), HebLetter('נ', "Nun", "N", 50, 'ן', 700), HebLetter('ס', "Samekh", "S", 60), HebLetter('ע', "Ayin", "'", 70),
        HebLetter('פ', "Peh", "P", 80, 'ף', 800), HebLetter('צ', "Tzaddi", "Tz", 90, 'ץ', 900), HebLetter('ק', "Qoph", "Q", 100), HebLetter('ר', "Resh", "R", 200),
        HebLetter('ש', "Shin", "Sh", 300), HebLetter('ת', "Tav", "Th", 400))
    private val byGlyph: Map<Char, HebLetter> = HEBREW.associateBy { it.glyph } + HEBREW.filter { it.finalGlyph != null }.associateBy { it.finalGlyph!! }

    enum class Method(val label: String) { STANDARD("Standard (mispar hechrachi)"), GADOL("Finals as 500–900 (mispar gadol)"), ORDINAL("Ordinal (1–22)"), KATAN("Reduced (mispar katan / Aiq Bekar)") }

    fun hebLetters(s: String) = s.filter { it in byGlyph }
    fun gematria(s: String, m: Method = Method.STANDARD): Int = hebLetters(s).sumOf { c ->
        val l = byGlyph.getValue(c); val isFinal = c == l.finalGlyph
        when (m) {
            Method.STANDARD -> l.value
            Method.GADOL -> if (isFinal) l.finalValue!! else l.value
            Method.ORDINAL -> HEBREW.indexOf(l) + 1
            Method.KATAN -> l.value.toString().trimEnd('0').toInt()
        }
    }
    /** Repeated digit-sum to one digit (theosophic reduction). */
    fun reduce(n: Int): Int { var v = n; while (v > 9) v = v.toString().sumOf { it - '0' }; return v }

    /** Hebrew to Golden Dawn style consonantal transliteration (e.g. אגיאל -> AGYAL). */
    fun hebToLatin(s: String): String = s.map { c -> byGlyph[c]?.latin?.uppercase() ?: if (c == ' ') " " else "" }.joinToString("")

    /** Approximate Latin to Hebrew: digraphs first; inner vowels dropped except I/Y (Yod) and O/U (Vav); word-initial vowels become Aleph (A, E) or as above. Finals applied. */
    fun latinToHebrew(s: String): String = s.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ") { w0 ->
        val w = w0.lowercase().filter { it.isLetter() || it == '\'' }
        val out = StringBuilder(); var i = 0
        while (i < w.length) {
            val two = w.substring(i, minOf(i + 2, w.length))
            val d = when (two) { "sh" -> 'ש'; "ch", "kh" -> 'ח'; "th" -> 'ת'; "tz", "ts" -> 'צ'; "ph" -> 'פ'; else -> null }
            if (d != null && two.length == 2) { out.append(d); i += 2; continue }
            val c = w[i]
            val h: Char? = when (c) {
                'a', 'e' -> if (i == 0) 'א' else null
                'i', 'y', 'j' -> 'י'; 'o', 'u', 'w', 'v' -> 'ו'
                'b' -> 'ב'; 'g' -> 'ג'; 'd' -> 'ד'; 'h' -> 'ה'; 'z' -> 'ז'; 't' -> 'ט'; 'k', 'c' -> 'כ'; 'l' -> 'ל'; 'm' -> 'מ'; 'n' -> 'נ'
                's' -> 'ס'; '\'' -> 'ע'; 'p', 'f' -> 'פ'; 'q' -> 'ק'; 'r' -> 'ר'; 'x' -> 'צ'
                else -> null
            }
            if (h != null) out.append(h); i++
        }
        finals(out.toString())
    }
    /** Use final forms at the end of each word, and base forms elsewhere. */
    fun finals(s: String): String = s.split(' ').joinToString(" ") { w ->
        val base = w.map { c -> HEBREW.firstOrNull { it.finalGlyph == c }?.glyph ?: c }.joinToString("")
        if (base.isEmpty()) base else base.dropLast(1) + (HEBREW.firstOrNull { it.glyph == base.last() }?.finalGlyph ?: base.last())
    }

    // ---------------- Greek
    data class GreekLetter(val upper: Char, val lower: Char, val name: String, val latin: String, val value: Int)
    val GREEK = listOf(
        GreekLetter('Α', 'α', "alpha", "a", 1), GreekLetter('Β', 'β', "beta", "b", 2), GreekLetter('Γ', 'γ', "gamma", "g", 3), GreekLetter('Δ', 'δ', "delta", "d", 4),
        GreekLetter('Ε', 'ε', "epsilon", "e", 5), GreekLetter('Ϛ', 'ϛ', "stigma (digamma)", "st", 6), GreekLetter('Ζ', 'ζ', "zeta", "z", 7), GreekLetter('Η', 'η', "eta", "ē", 8),
        GreekLetter('Θ', 'θ', "theta", "th", 9), GreekLetter('Ι', 'ι', "iota", "i", 10), GreekLetter('Κ', 'κ', "kappa", "k", 20), GreekLetter('Λ', 'λ', "lambda", "l", 30),
        GreekLetter('Μ', 'μ', "mu", "m", 40), GreekLetter('Ν', 'ν', "nu", "n", 50), GreekLetter('Ξ', 'ξ', "xi", "x", 60), GreekLetter('Ο', 'ο', "omicron", "o", 70),
        GreekLetter('Π', 'π', "pi", "p", 80), GreekLetter('Ϙ', 'ϙ', "koppa", "q", 90), GreekLetter('Ρ', 'ρ', "rho", "r", 100), GreekLetter('Σ', 'σ', "sigma", "s", 200),
        GreekLetter('Τ', 'τ', "tau", "t", 300), GreekLetter('Υ', 'υ', "upsilon", "y", 400), GreekLetter('Φ', 'φ', "phi", "ph", 500), GreekLetter('Χ', 'χ', "chi", "ch", 600),
        GreekLetter('Ψ', 'ψ', "psi", "ps", 700), GreekLetter('Ω', 'ω', "omega", "ō", 800), GreekLetter('Ϡ', 'ϡ', "sampi", "ss", 900))
    private val greekVal: Map<Char, Int> = GREEK.flatMap { listOf(it.upper to it.value, it.lower to it.value) }.toMap() + mapOf('ς' to 200, 'Ϝ' to 6, 'ϝ' to 6, 'Ϲ' to 200, 'ϲ' to 200)
    fun stripAccents(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
    fun isopsephy(s: String): Int = stripAccents(s).sumOf { greekVal[it] ?: 0 }

    /** Approximate Latin to Greek: th ph ch kh ps x; ē/ō (or "ee"/"oo") for eta/omega; final sigma. */
    fun latinToGreek(s: String): String {
        val w = s.lowercase().replace("ee", "ē").replace("oo", "ō")
        val out = StringBuilder(); var i = 0
        while (i < w.length) {
            val two = w.substring(i, minOf(i + 2, w.length))
            val d = when (two) { "th" -> 'θ'; "ph" -> 'φ'; "ch", "kh" -> 'χ'; "ps" -> 'ψ'; "ks" -> 'ξ'; else -> null }
            if (d != null && two.length == 2) { out.append(d); i += 2; continue }
            val c = w[i]
            out.append(when (c) {
                'a' -> 'α'; 'b' -> 'β'; 'g' -> 'γ'; 'd' -> 'δ'; 'e' -> 'ε'; 'ē' -> 'η'; 'z' -> 'ζ'; 'i', 'j' -> 'ι'; 'k', 'c', 'q' -> 'κ'; 'l' -> 'λ'; 'm' -> 'μ'
                'n' -> 'ν'; 'x' -> 'ξ'; 'o' -> 'ο'; 'ō' -> 'ω'; 'p' -> 'π'; 'r' -> 'ρ'; 's' -> 'σ'; 't' -> 'τ'; 'y', 'u' -> 'υ'; 'f' -> 'φ'; 'w' -> 'υ'
                ' ' -> ' '; else -> null
            } ?: Char(0))
            i++
        }
        return out.toString().replace(Char(0).toString(), "").replace(" ", "").let { g -> g.replace(Regex("σ(?=$|\\s)"), "ς") }
    }

    // ---------------- English
    fun englishOrdinal(s: String) = s.uppercase().filter { it in 'A'..'Z' }.sumOf { it - 'A' + 1 }
    fun englishReduced(s: String) = s.uppercase().filter { it in 'A'..'Z' }.sumOf { (it - 'A') % 9 + 1 }

    // ---------------- Enochian (Dee's 21 letters: name and English equivalent)
    data class EnoLetter(val name: String, val english: String)
    val ENOCHIAN = listOf(EnoLetter("Un", "A"), EnoLetter("Pa", "B"), EnoLetter("Veh", "C, K"), EnoLetter("Gal", "D"), EnoLetter("Graph", "E"), EnoLetter("Orth", "F"),
        EnoLetter("Ged", "G"), EnoLetter("Na", "H"), EnoLetter("Gon", "I, J, Y"), EnoLetter("Ur", "L"), EnoLetter("Tal", "M"), EnoLetter("Drux", "N"),
        EnoLetter("Med", "O"), EnoLetter("Mals", "P"), EnoLetter("Ger", "Q"), EnoLetter("Don", "R"), EnoLetter("Fam", "S"), EnoLetter("Gisg", "T"),
        EnoLetter("Van", "U, V, W"), EnoLetter("Pal", "X"), EnoLetter("Ceph", "Z"))
    fun enochianNames(s: String): List<Pair<Char, String>> = s.uppercase().filter { it.isLetter() }.map { c ->
        c to (ENOCHIAN.firstOrNull { e -> e.english.split(", ").any { it.first() == c } }?.name ?: "?") }

    // ---------------- Egyptian uniliteral signs (Gardiner no., Unicode code point, conventional transliteration)
    data class Uniliteral(val translit: String, val gardiner: String, val codePoint: Int, val sign: String)
    val UNILITERALS = listOf(
        Uniliteral("ꜣ", "G1", 0x1313F, "Egyptian vulture"), Uniliteral("j", "M17", 0x131CB, "flowering reed"), Uniliteral("y", "M17A", 0x131CC, "two reeds"),
        Uniliteral("ꜥ", "D36", 0x1309D, "forearm"), Uniliteral("w", "G43", 0x13171, "quail chick"), Uniliteral("b", "D58", 0x130C0, "foot"),
        Uniliteral("p", "Q3", 0x132AA, "stool"), Uniliteral("f", "I9", 0x13191, "horned viper"), Uniliteral("m", "G17", 0x13153, "owl"),
        Uniliteral("n", "N35", 0x13216, "water"), Uniliteral("r", "D21", 0x1308B, "mouth"), Uniliteral("h", "O4", 0x13254, "reed shelter"),
        Uniliteral("ḥ", "V28", 0x1339B, "twisted wick"), Uniliteral("ḫ", "Aa1", 0x1340D, "placenta (?)"), Uniliteral("ẖ", "F32", 0x13121, "animal belly"),
        Uniliteral("z", "O34", 0x13283, "door bolt"), Uniliteral("s", "S29", 0x132F4, "folded cloth"), Uniliteral("š", "N37", 0x13219, "pool"),
        Uniliteral("q", "N29", 0x1320E, "sandy slope"), Uniliteral("k", "V31", 0x133A1, "basket"), Uniliteral("g", "W11", 0x133BC, "jar stand"),
        Uniliteral("t", "X1", 0x133CF, "bread loaf"), Uniliteral("ṯ", "V13", 0x1337F, "tethering rope"), Uniliteral("d", "D46", 0x130A7, "hand"),
        Uniliteral("ḏ", "I10", 0x13193, "cobra"))
    fun glyph(u: Uniliteral) = String(Character.toChars(u.codePoint))
    private val LION = Uniliteral("rw (for L)", "E23", 0x130ED, "lion")
    /** Modern name-writing convention with uniliterals (approximate; not how Egyptian words were spelled). */
    fun englishToUniliterals(s: String): List<Uniliteral> {
        val w = s.lowercase().filter { it.isLetter() }; val out = mutableListOf<Uniliteral>(); var i = 0
        fun u(t: String) = UNILITERALS.first { it.translit == t }
        while (i < w.length) {
            val two = w.substring(i, minOf(i + 2, w.length))
            val d = when (two) { "sh" -> u("š"); "kh" -> u("ḫ"); "ch" -> u("ṯ"); "dj" -> u("ḏ"); else -> null }
            if (d != null && two.length == 2) { out += d; i += 2; continue }
            out += when (w[i]) {
                'a' -> u("ꜣ"); 'b' -> u("b"); 'c', 'k' -> u("k"); 'd' -> u("d"); 'e', 'i' -> u("j"); 'f', 'v' -> u("f"); 'g' -> u("g"); 'h' -> u("h")
                'j' -> u("ḏ"); 'l' -> LION; 'm' -> u("m"); 'n' -> u("n"); 'o', 'u', 'w' -> u("w"); 'p' -> u("p"); 'q' -> u("q"); 'r' -> u("r")
                's' -> u("s"); 't' -> u("t"); 'x' -> u("k"); 'y' -> u("y"); 'z' -> u("z"); else -> u("ꜣ")
            }
            if (w[i] == 'x') out += u("s")
            i++
        }
        return out
    }
}
