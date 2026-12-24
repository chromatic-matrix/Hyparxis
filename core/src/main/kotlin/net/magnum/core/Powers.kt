package net.magnum.core

import org.json.JSONObject

/**
 * Who answers this need (tools/gen_powers.py -> powers.json): the rites of the books that give one angel, spirit, word or call for one need,
 * searchable in plain words. Every row is as its reading record holds it, with its page. The need lists below are the app's own word lists for
 * searching; they say nothing about what a rite is for beyond what the book says.
 */
object Powers {
    data class Book(val id: String, val title: String, val author: String, val n: Int)
    /** A figure a rite calls for: its page in the book, the picture of that page in the figures pack, and the words of the rite that call for it. */
    data class Fig(val page: Int, val pic: String, val caption: String)
    data class Row(val id: String, val book: String, val title: String, val who: String, val n: Int, val powers: List<String>, val cat: String, val page: String, val whenDone: String,
                   val need: String, val prep: String, val steps: List<String>, val words: List<String>, val spoken: String, val why: String, val cautions: String, val flag: String,
                   val held: String, val substitute: String, val closing: String, /** aim, cautions and page only: the preparation is not written out */ val namedOnly: Boolean, val make: String,
                   /** the page of his own copy that prints this rite's sigil, in the figures pack; empty when a Making Bench row carries it instead */ val pic: String = "", val note: String = "",
                   /** when the book's sigil was misprinted and has been put right: the page as printed, and what was corrected and why */ val printedPic: String = "", val correction: String = "",
                   /** when the page's name and its figure disagree and it cannot be told which slipped: the page with the bar made to agree with the figure, and the evidence */ val altPic: String = "", val altNote: String = "",
                   /** the figures of the book that this rite's own steps point to by page (a sigil to gaze at, a seal to have ready), each a page of his copy in the figures pack */ val figs: List<Fig> = emptyList()) {
        val flagged get() = flag.isNotBlank()
        val head get() = who.ifBlank { title }
        internal val aimWords: Set<String> by lazy { wordsOf(powers.joinToString(" ")) }
        internal val nameWords: Set<String> by lazy { wordsOf("$title $who") }
    }
    /** Secret Angel Magick, pp. 19-20, 72: three of the nine Angels, taken in the book's order, name one of 84 Collectives; its number is the triad's place in dictionary order. */
    class Triad(val book: String, val page: String, val angels: List<String>, val ids: List<String>) {
        fun number(three: Collection<String>): Int? { val ix = three.map { angels.indexOf(it) }.distinct().sorted(); if (ix.size != 3 || ix.first() < 0) return null
            var n = 0; for (a in 0 until 9) for (b in a + 1 until 9) for (c in b + 1 until 9) { n++; if (a == ix[0] && b == ix[1] && c == ix[2]) return n }; return null }
        fun names(number: Int): List<String>? { var n = 0; for (a in 0 until 9) for (b in a + 1 until 9) for (c in b + 1 until 9) { n++; if (n == number) return listOf(angels[a], angels[b], angels[c]) }; return null }
    }
    /** The 360 Angels of Power, pp. 27-28, 42: one angel for each degree of each sign, counted 1 to 30. The book gives no dates and no rule for turning a position into a degree. */
    class Degrees(val book: String, val page: String, val signs: List<String>, val ids: List<String>) {
        /** [sign] 0 = Aries .. 11 = Pisces; [degree] 1..30 as the book counts them. */
        fun id(sign: Int, degree: Int): String? = if (sign in 0..11 && degree in 1..30) ids.getOrNull(sign * 30 + degree - 1) else null
        /**
         * The sign (0 = Aries) and the book's degree number of an ecliptic longitude. The book numbers the degrees 1 to 30 and never names a degree 0, so the
         * first degree is taken as 0°00' up to 1°00' (the ordinal count usual in lists of degrees). The book does not state this; the screen says so.
         */
        fun at(longitude: Double): Pair<Int, Int> { val l = ((longitude % 360.0) + 360.0) % 360.0; val s = (l / 30.0).toInt().coerceIn(0, 11); return s to ((l - s * 30.0).toInt().coerceIn(0, 29) + 1) }
    }
    class Need(val label: String, val words: List<String>)
    /** The app's own word lists, for searching only. */
    val NEEDS = listOf(
        Need("Money", "money wealth rich riches prosper prosperity income finance financial abundance fortune debt sales profit cash earn gold treasure customers trade sustenance".split(' ')),
        Need("Work", "work job career employ employment promotion interview business boss success ambition project skill talent profession".split(' ')),
        Need("Love", "love romance lover passion marriage attract attraction relationship partner desire fidelity reconcile heart beloved spouse".split(' ')),
        Need("Friends and influence", "friend friendship charisma influence persuade popular favour favor esteem respect reputation social fame recognition reception".split(' ')),
        Need("Healing", "heal healing health illness sick recover pain body vitality cure disease wellbeing medicine restore".split(' ')),
        Need("Peace of mind", "peace calm anxiety fear worry stress serenity emotional grief sorrow depression comfort balance stability anger".split(' ')),
        Need("Sleep and dreams", "sleep dream nightmare rest insomnia lucid".split(' ')),
        Need("Mind and learning", "learn study memory exam intellect knowledge focus concentration clarity understand wisdom intelligence think cognitive".split(' ')),
        Need("Creativity", "creative creativity inspiration art artist music write writer invention imagination ideas".split(' ')),
        Need("Protection", "protect protection defend shield guard safe safety enemy enemies attack curse evil danger ward".split(' ')),
        Need("Banishing", "banish cleanse purify remove dispel negative exorcise break release uncross".split(' ')),
        Need("Courage and will", "courage confidence will willpower strength brave discipline habit determination motivation perseverance resolve".split(' ')),
        Need("Justice", "justice legal law court judge lawsuit truth fair contract".split(' ')),
        Need("Luck", "luck lucky chance gambling opportunity win lottery risk".split(' ')),
        Need("Travel and home", "travel journey home house move land property".split(' ')),
        Need("Insight", "intuition psychic vision divination clairvoyance prophecy insight guidance secret hidden discern discernment".split(' ')),
        Need("Spiritual growth", "spiritual soul enlighten divine sacred growth transform purpose meditation awakening".split(' ')),
        Need("Change", "change begin beginning transform breakthrough obstacle path decision choice".split(' ')),
        Need("Family", "family child children parent mother father fertility pregnancy birth".split(' ')),
        Need("Finding", "find lost stolen return thief discover".split(' ')))
    private val STOP = setOf("the", "and", "for", "with", "that", "this", "from", "have", "need", "want", "help", "more", "get", "can", "how", "who", "what", "you", "your", "are", "not", "but", "any", "into", "some", "make", "give", "being", "when", "they", "them", "their", "his", "her")
    fun stem(w: String): String = if (w.length <= 4) w else w.dropLast(when { w.endsWith("ness") -> 4; w.endsWith("ing") || w.endsWith("ies") || w.endsWith("ity") -> 3; w.endsWith("ed") || w.endsWith("es") || w.endsWith("ly") || w.endsWith("al") -> 2; w.endsWith("s") || w.endsWith("e") || w.endsWith("y") -> 1; else -> 0 }).let { if (it.length < 3) w else it }
    internal fun wordsOf(s: String): Set<String> = s.lowercase().split(Regex("[^\\p{L}]+")).filter { it.length >= 3 }.toSet()
    private fun has(words: Set<String>, stem: String) = words.any { it.startsWith(stem) }
    class Hit(val row: Row, val score: Int, /** the searched words found in what the book says the rite is for */ val found: List<String>)
    class Data(val books: List<Book>, val rows: List<Row>, val triad: Triad?, val degrees: Degrees? = null,
               /** the 360 heads of the Earth Zone, one to a degree (Talerman, vol. 1 p. 14); counted like the angels */ val heads: Degrees? = null) {
        val bookOf: Map<String, Book> = books.associateBy { it.id }
        fun row(id: String) = rows.firstOrNull { it.id == id }
        /** The cards of the step-by-step player, or none: a marked working, or one named only, is never given to the player (owner ruling: kept apart). */
        fun playerSteps(r: Row): List<String> = if (r.flagged || r.namedOnly || r.steps.isEmpty()) emptyList() else
            listOfNotNull(if (r.need.isNotBlank()) "Have ready: ${r.need}." else null, if (r.whenDone.isNotBlank()) "When: ${r.whenDone}." else null, if (r.prep.isNotBlank()) "Before you begin: ${r.prep}" else null,
                if (r.cautions.isNotBlank()) "Caution: ${r.cautions}" else null, if (r.words.isNotEmpty()) "The names and words you will use, as printed:\n" + r.words.joinToString("\n") else null) + r.steps
        fun source(r: Row) = (bookOf[r.book]?.let { it.title.substringBefore(':') + (if (it.author.isNotBlank()) " (" + it.author.substringBefore(" (") + ")" else "") } ?: r.book) + (if (r.page.isNotBlank()) (if (r.page.any { it == '-' || it == ',' || it == ';' }) ", pp. " else ", p. ") + r.page else "")
        /**
         * Rites for a need said in plain words. A word found in what the book says the rite is for counts most, in its name less; words of the same
         * need list as a searched word count a little, so "money" also finds "prosperity". [need] adds a whole list. Nothing is found by anything else.
         */
        fun find(q: String, need: String = "", book: String = "", showFlagged: Boolean = true): List<Hit> {
            val asked = wordsOf(q).filter { it !in STOP }.map { it to stem(it) }; val list = NEEDS.firstOrNull { it.label == need }
            val near = (asked.flatMap { (w, st) -> NEEDS.filter { n -> n.words.any { it.startsWith(st) || st.startsWith(stem(it)) } }.flatMap { it.words }.filter { it != w } } + (list?.words ?: emptyList())).map { stem(it) }.distinct()
            val pool = rows.filter { (book.isBlank() || it.book == book) && (showFlagged || !it.flagged) }
            if (asked.isEmpty() && list == null) return pool.map { Hit(it, 0, emptyList()) }
            return pool.mapNotNull { r -> var s = 0; val found = ArrayList<String>()
                asked.forEach { (w, st) -> if (has(r.aimWords, st)) { s += 6; found += w } else if (has(r.nameWords, st)) { s += 4; found += w } }
                val nearHits = near.filter { has(r.aimWords, it) }; s += minOf(nearHits.size, 4) * (if (asked.isEmpty()) 2 else 1)
                if (s == 0) null else Hit(r, s, found) }.sortedWith(compareByDescending<Hit> { it.score }.thenBy { rows.indexOf(it.row) })
        }
    }
    fun parse(json: String): Data { val o = JSONObject(json)
        fun strs(x: org.json.JSONArray?) = if (x == null) emptyList() else (0 until x.length()).map { x.getString(it) }
        fun figs(x: org.json.JSONArray?) = if (x == null) emptyList() else (0 until x.length()).map { x.getJSONArray(it).let { f -> Fig(f.getInt(0), f.getString(1), f.getString(2)) } }
        val b = o.getJSONArray("books"); val a = o.getJSONArray("rows"); val t = o.optJSONObject("triad"); val dg = o.optJSONObject("degrees"); val ms = o.optJSONObject("methods")
        fun m(x: JSONObject) = x.optString("m").takeIf { it.isNotBlank() }?.let { ms?.optJSONObject(it) }   /* the one method a book gives for all its angels, kept once */
        return Data((0 until b.length()).map { b.getJSONObject(it).let { x -> Book(x.getString("id"), x.optString("title"), x.optString("author"), x.optInt("n")) } },
            (0 until a.length()).map { a.getJSONObject(it).let { x -> val k = m(x)
                Row(x.getString("id"), x.getString("b"), x.getString("t"), x.optString("who"), x.optInt("n"), strs(x.optJSONArray("p")), x.optString("cat"), x.optString("pg"), k?.optString("when") ?: x.optString("when"),
                listOf(x.optString("need"), k?.optString("need") ?: "").filter { it.isNotBlank() }.joinToString("; ") /* a head's own colour, candles and triangle, then what the method asks for all */, k?.optString("prep") ?: x.optString("prep"), k?.let { strs(it.optJSONArray("steps")) } ?: strs(x.optJSONArray("steps")), strs(x.optJSONArray("words")) + (k?.let { strs(it.optJSONArray("words")) } ?: emptyList()),
                k?.optString("spoken") ?: x.optString("spoken"), x.optString("why"), x.optString("caut"), x.optString("flag"),
                x.optString("held"), x.optString("sub"), x.optString("close"), x.optBoolean("named"), x.optString("make"), x.optString("pic"), x.optString("note"), x.optString("pic2"), x.optString("fix"), x.optString("alt"), x.optString("altn"), figs(x.optJSONArray("figs")) + figs(k?.optJSONArray("figs"))) } },
            t?.let { Triad(it.getString("book"), it.optString("page"), strs(it.getJSONArray("angels")), strs(it.getJSONArray("ids"))) },
            dg?.let { Degrees(it.getString("book"), it.optString("page"), strs(it.getJSONArray("signs")), strs(it.getJSONArray("ids"))) },
            o.optJSONObject("heads")?.let { Degrees(it.getString("book"), it.optString("page"), strs(it.getJSONArray("signs")), strs(it.getJSONArray("ids"))) })
    }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("powers.json").bufferedReader().use { it.readText() }).also { kept = it }
}
