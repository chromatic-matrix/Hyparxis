package net.magnum.core

import org.json.JSONObject

/** The tree letters of Ireland (Ogham, after Pennick) and the staves of the Welsh bards (Coelbren, after Greer; the letters were made known by Iolo Morganwg about 1800, and their older history is doubted by scholars). */
object Celtic {
    data class Fid(val key: String, val name: String, val sound: String, val tree: String, val meaning: String, val story: String, val season: String, val colourWord: String, val colour: String, val bird: String, val page: String) { }
    data class Stave(val key: String, val sound: String, val word: String, val meaning: String, val reading: String, val value: Int, val colour: String, val shape: List<List<Pair<Float, Float>>>, val old: Boolean, val page: String)
    data class Word(val welsh: String, val gloss: String, val value: Int, val printed: Int, val page: String)
    class Data(val ogham: List<Fid>, val coelbren: List<Stave>, val words: List<Word>, val matrix: List<List<String>>)
    fun parse(t: String): Data { val o = JSONObject(t); val a = o.getJSONArray("ogham"); val c = o.getJSONArray("coelbren"); val w = o.getJSONArray("words"); val m = o.getJSONArray("matrix")
        return Data(List(a.length()) { a.getJSONObject(it).let { x -> Fid(x.getString("k"), x.getString("n"), x.getString("s"), x.getString("t"), x.getString("m"), x.optString("d"), x.optString("w"), x.optString("cw"), x.optString("cg"), x.getJSONArray("b").let { b -> if (b.length() > 1) "${b.getString(1)} (${b.getString(0)})" else "" }, x.getString("pg")) } },
            List(c.length()) { c.getJSONObject(it).let { x -> Stave(x.getString("k"), x.getString("s"), x.optString("w"), x.getString("m"), x.getString("d"), x.getInt("v"), x.getString("c"), x.getString("g").split(';').map { l -> l.split(' ').map { p -> p.substringBefore(',').toFloat() to p.substringAfter(',').toFloat() } }, x.getBoolean("o"), x.getString("pg")) } },
            List(w.length()) { w.getJSONArray(it).let { x -> Word(x.getString(0), x.optString(1), x.getInt(2), x.getInt(3), x.getString(4)) } }, List(m.length()) { r -> m.getJSONArray(r).let { x -> List(x.length()) { x.getString(it) } } }) }
    private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("celtic.json").bufferedReader().use { it.readText() }).also { kept = it }

    // ── writing in Ogham ─────────────────────────────────────────────────────────────────────────────────────────────
    val ORDER = listOf("B", "L", "F", "S", "N", "H", "D", "T", "C", "Q", "M", "G", "Ng", "St", "R", "A", "O", "U", "E", "I", "Ea", "Oi", "Ui", "Io", "Ae")
    /** A mark on the stem: group 1 right, 2 left, 3 slanting across, 4 straight across, 5 the later five signs (by [n]). */
    data class Mark(val letter: String, val group: Int, val n: Int)
    fun mark(k: String): Mark { val i = ORDER.indexOf(k); return Mark(k, i / 5 + 1, i % 5 + 1) }
    /** Latin letters the Ogham row lacks, written by the app's own substitution (said on the screen): K as C, J and Y as I, V as F, W as U, X as CS, Z as St; P by its late sign, a short upright stroke beside the stem. */
    private val SWAP = mapOf('k' to "C", 'j' to "I", 'y' to "I", 'v' to "F", 'w' to "U", 'z' to "St", 'p' to "P")
    fun spell(text: String): List<String> { val s = java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), ""); val out = ArrayList<String>(); var i = 0
        while (i < s.length) { val two = s.drop(i).take(2)
            if (two == "ng" || two == "st") { out += if (two == "ng") "Ng" else "St"; i += 2; continue }
            val c = s[i++]; if (c == 'x') { out += "C"; out += "S" } else if (c in SWAP) out += SWAP.getValue(c) else if (c.uppercase() in ORDER) out += c.uppercase() else if (c == ' ' && out.lastOrNull() != " " && out.isNotEmpty()) out += " " }
        return out.dropLastWhile { it == " " } }
    enum class Cipher(val label: String, val how: String) {
        BRANCH("Plain", "each letter its own strokes on the stem"), ONE_MORE("One stroke more", "every letter is written with one stroke too many (pdf 83)"), CROWD("The multitude", "every stroke is written three times (pdf 83)"),
        TWINS("Unison", "every letter is written twice (pdf 84)"), BRICRIU("Bricriu's", "each letter is as many strokes as its place in the row, 1 to 20 (pdf 84)"), DISTURBED("Extraordinary disturbance", "first letters of each group change places with the first group (pdf 84)"),
        SERPENT("Serpent round the head", "the first letter in the middle, the word running out from it both ways (pdf 84)") }
    fun write(text: String, c: Cipher): List<Mark?> { val l = spell(text); fun one(k: String): Mark { return if (k == "P") Mark("P", 6, 1) else mark(k) }
        val seq = if (c == Cipher.SERPENT) l.split(" ").flatMapIndexed { i, w -> (if (i > 0) listOf(" ") else emptyList()) + w.drop(1).reversed() + w } else l
        return seq.flatMap { k -> if (k == " ") listOf(null) else { val m = one(k); when { c == Cipher.TWINS -> listOf(m, m); m.group > 4 || c == Cipher.BRANCH || c == Cipher.SERPENT -> listOf(m); c == Cipher.ONE_MORE -> listOf(m.copy(n = m.n + 1)); c == Cipher.CROWD -> listOf(m.copy(n = m.n * 3)); c == Cipher.BRICRIU -> listOf(Mark(k, 1, (m.group - 1) * 5 + m.n)); else -> listOf(mark(ORDER[(m.n - 1) * 5 + m.group - 1])) } } } }
    private fun <T> List<T>.split(by: T): List<List<T>> { val out = mutableListOf(mutableListOf<T>()); forEach { if (it == by) out += mutableListOf<T>() else out.last() += it }; return out }

    // ── the staves of the bards ──────────────────────────────────────────────────────────────────────────────────────
    private val TWO = mapOf("ch" to "Chi", "dd" to "Ddi", "ff" to "Ffi", "ll" to "Lli"); private val ONE = mapOf('a' to "A", 'e' to "E", 'i' to "I", 'o' to "O", 'w' to "W", 'y' to "Y", 'u' to "U", 'b' to "Bi", 'c' to "Ci", 'k' to "Ci", 'd' to "Di", 'f' to "Fi", 'v' to "Fi", 'g' to "Gi", 'h' to "Hi", 'l' to "Li", 'm' to "Mi", 'n' to "Ni", 'p' to "Pi", 'r' to "Ri", 's' to "Si", 't' to "Ti")
    /** A Welsh word in staves: ch, dd, ff and ll are single letters, rh counts as r, f is the English v (Greer pdf 94-95). */
    fun staves(word: String): List<String> { val s = java.text.Normalizer.normalize(word.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace("rh", "r"); val out = ArrayList<String>(); var i = 0
        while (i < s.length) { val t = TWO[s.drop(i).take(2)]; if (t != null) { out += t; i += 2 } else { ONE[s[i]]?.let { out += it }; i++ } }; return out }
    fun value(d: Data, word: String): Int { val v = d.coelbren.associate { it.key to it.value }; return staves(word).sumOf { v.getValue(it) } }
    /** The points of a name's sigil on the five by five square, column and row, in order (Greer pdf 120-122). */
    fun sigil(d: Data, word: String): List<Pair<Int, Int>> = staves(word).mapNotNull { k -> d.matrix.indexOfFirst { k in it }.takeIf { it >= 0 }?.let { r -> d.matrix[r].indexOf(k) to r } }
}
