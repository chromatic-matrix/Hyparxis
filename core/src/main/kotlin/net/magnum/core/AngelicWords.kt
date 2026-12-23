package net.magnum.core

import org.json.JSONObject

/**
 * The Angelic (Enochian) words of the owner's dictionaries, side by side (tools/gen_angelic_words.py -> angelic_words.json):
 * Leitch, The Angelical Language vol. II (the owner's first choice for how a word is said), Laycock, The Complete Enochian Dictionary, and Vinci, GMICALZOMA.
 * Every row is as its book prints it: the word in Latin letters, the gloss,
 * a pronunciation only where the book prints one, Laycock's source code, the page. Nothing here spells a word in the Angelic characters,
 * builds a pronunciation, or merges the two books; where they differ both are shown.
 */
object AngelicWords {
    data class Word(val book: String, val word: String, val meaning: String, val said: String, val source: String, val variantOf: String, val page: String)
    data class Phrase(val book: String, val english: String, val angelic: String, val page: String)
    data class Letter(val book: String, val name: String, val value: String, val page: String)
    data class Number(val book: String, val value: String, val words: String, val page: String)
    /** One of the nineteen Calls (Leitch's Keys 1 to 18 and 30) as one edition prints it: Dee's Angelic text and his English. */
    data class Call(val book: String, val n: Int, val name: String, val page: String, val words: String, val english: String) {
        /** The Angelic text word by word, each as printed. */
        val tokens: List<String> get() = if (words.contains('|')) words.split('|') else words.split(Regex("""\s+""")).filter { it.isNotBlank() }
        /** The English set under each word, where the edition gives it word by word (Leitch's Keys); otherwise empty. */
        val under: List<String> get() = if (words.contains('|') && english.contains('|')) english.split('|') else emptyList()
        /** The English as running text. */
        val prose: String get() = english.replace('|', ' ')
        /** The place where the Aethyr is named in the Call of the Thirty Aethyrs (printed LIL), or -1. */
        val aethyrAt: Int get() = if (n != 19) -1 else tokens.indexOfFirst { key(it) == "lil" } }
    data class Aethyr(val n: Int, val name: String, val page: String)
    class Data(val books: Map<String, String>, val words: List<Word>, val phrases: List<Phrase>, val letters: List<Letter>, val numbers: List<Number>, val calls: List<Call> = emptyList(), val aethyrs: List<Aethyr> = emptyList()) {
        fun call(book: String, n: Int) = calls.firstOrNull { it.book == book && it.n == n }
        /** A word of a Call looked up as a headword: Leitch first, then the Call's own book, then the other. Empty when neither lists that form. */
        fun lookup(word: String, book: String): List<Word> { val k = key(word); if (k.isEmpty()) return emptyList(); val hit = byKey[k].orEmpty(); return hit.filter { it.book == "E" } + hit.filter { it.book == book && it.book != "E" } + hit.filter { it.book != book && it.book != "E" } }
        private val byKey: Map<String, List<Word>> = words.groupBy { key(it.word) }
        /** The owner's order of witnesses (23 Dec 2026): Leitch first, then Laycock, then Vinci for comparison. */
        private fun rank(b: String) = when (b) { "E" -> 0; "L" -> 1; else -> 2 }
        /** The gloss to show: a variant row carries none of its own and stands under its main entry (Laycock p. 78). */
        fun meaningOf(w: Word): String = w.meaning.ifBlank { if (w.variantOf.isBlank()) "" else byKey[key(w.variantOf)]?.firstOrNull { it.book == w.book && it.meaning.isNotBlank() }?.meaning.orEmpty() }
        /** Angelic to English: the same word first, then words that begin with it, then words that hold it. [book] is "E", "L", "V" or blank for all; [deeOnly] keeps Laycock's rows with no source code (his mark for Dee). */
        fun findAngelic(q: String, book: String = "", deeOnly: Boolean = false, most: Int = 80): List<Word> { val k = key(q); if (k.isEmpty()) return emptyList()
            val pool = words.filter { (book.isBlank() || it.book == book) && (!deeOnly || (it.book == "L" && it.source.isBlank())) }
            val keys = pool.map { it to key(it.word) }
            return (keys.filter { it.second == k }.sortedBy { rank(it.first.book) } + keys.filter { it.second != k && it.second.startsWith(k) }.sortedWith(compareBy({ it.second }, { rank(it.first.book) })) + (if (k.length >= 3) keys.filter { !it.second.startsWith(k) && it.second.contains(k) } else emptyList())).map { it.first }.take(most) }
        /** English to Angelic: the books' own English indexes first, then any gloss that holds the word. */
        fun findEnglish(q: String, book: String = "", most: Int = 80): Pair<List<Phrase>, List<Word>> { val t = q.trim().lowercase(); if (t.length < 2) return emptyList<Phrase>() to emptyList()
            val rx = Regex("""(?<![a-z])${Regex.escape(t)}""")
            val ph = phrases.filter { (book.isBlank() || it.book == book) && rx.containsMatchIn(it.english.lowercase()) }.sortedBy { it.english.length }
            val ws = words.filter { (book.isBlank() || it.book == book) && it.meaning.isNotBlank() && rx.containsMatchIn(it.meaning.lowercase()) }.sortedWith(compareBy({ rank(it.book) }, { it.meaning.length }))
            return ph.take(most) to ws.take(most) }
    }
    /** Laycock's filing rule (p. 78): U with V, I with Y, J with G, K with C; capitals, hyphens, spaces and his asterisk set aside. Used for finding only; the word is always shown as printed. */
    fun key(w: String): String = w.lowercase().filter { it in 'a'..'z' }.map { when (it) { 'v' -> 'u'; 'y' -> 'i'; 'j' -> 'g'; 'k' -> 'c'; else -> it } }.joinToString("")
    /** Laycock's source codes spelled out (pp. 76-77). */
    fun sourceName(code: String, book: String): String = if (book != "L") "" else if (code.isBlank()) "Dee" else code.split(",").joinToString(", ") { when (it.trim()) { "C" -> "Casaubon"; "GD" -> "Golden Dawn"; "AC:C" -> "Crowley's Calls"; "AC:VV" -> "Crowley, The Vision and the Voice"; "AC:G" -> "Crowley's Goetia"; "G" -> "Crowley's Goetia"; "VV" -> "The Vision and the Voice"; else -> it.trim() } }
    fun parse(json: String): Data { val o = JSONObject(json); val b = o.getJSONObject("books")
        fun <T> rows(k: String, f: (org.json.JSONArray) -> T): List<T> = o.getJSONArray(k).let { a -> (0 until a.length()).map { f(a.getJSONArray(it)) } }
        return Data(b.keys().asSequence().associateWith { b.getString(it) }, rows("words") { Word(it.getString(0), it.getString(1), it.getString(2), it.getString(3), it.getString(4), it.getString(5), it.getString(6)) },
            rows("phrases") { Phrase(it.getString(0), it.getString(1), it.getString(2), it.getString(3)) }, rows("letters") { Letter(it.getString(0), it.getString(1), it.getString(2), it.getString(3)) }, rows("numbers") { Number(it.getString(0), it.getString(1), it.getString(2), it.getString(3)) },
            if (o.has("calls")) rows("calls") { Call(it.getString(0), it.getInt(1), it.getString(2), it.getString(3), it.getString(4), it.getString(5)) } else emptyList(), if (o.has("aethyrs")) rows("aethyrs") { Aethyr(it.getInt(0), it.getString(1), it.getString(2)) } else emptyList()) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("angelic_words.json").bufferedReader().use { it.readText() }).also { kept = it }
}
