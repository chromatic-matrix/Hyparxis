package net.magnum.core

import org.json.JSONObject

/**
 * The stories and beings of the mythology books (owner, 24 Dec 2026: a storytelling layer). Each telling is a reader's restatement of one book's
 * story with its pages; versions from different books are kept apart and never merged. Built by tools/gen_myths.py.
 *
 * [godsOf] and [signature] say which gods stand behind a planet and which planets a chart puts first. Both are rules stated on the screen:
 * the Greek names are the names the planets themselves bore ("the star of Hermes"); the Norse ones are those of the weekdays; neither says the
 * gods are the same god. The order of a chart's planets is the builder's, from the Hellenistic method the owner uses, and says so.
 */
object Myths {
    data class Book(val id: String, val title: String, val author: String, val n: Int)
    data class Story(val id: String, val book: String, val title: String, val kind: String, val pages: String, val figures: List<String>, val telling: String,
                     val motifs: List<String>, val places: List<Pair<String, String>>, val variants: List<String>, val conjectures: List<String> = emptyList())
    data class Being(val id: String, val book: String, val name: String, val others: List<String>, val kin: String, val domain: String, val symbols: String,
                     val stories: List<String>, val page: String, val appearance: String, val conjectures: List<String> = emptyList(), val headword: Boolean = false, val kind: String = "")
    /** A god a tradition sets behind a planet: [name] as the book spells it, and [why] the link is made. */
    data class God(val name: String, val book: String, val why: String)
    /** Why a chart puts a planet forward: the rule in plain words and where the manual gives it. */
    data class Reason(val rule: String, val page: String)
    data class Lead(val planet: String, val reasons: List<Reason>)

    class Data(val books: List<Book>, val stories: List<Story>, val beings: List<Being>) {
        private val byBook = books.associateBy { it.id }
        val kinds: List<String> = stories.groupingBy { it.kind }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
        fun source(s: Story) = (byBook[s.book]?.title ?: s.book) + (if (s.pages.isNotBlank()) ", p. ${s.pages}" else "")
        fun source(b: Being) = (byBook[b.book]?.title ?: b.book) + (if (b.page.isNotBlank()) ", p. ${b.page}" else "")
        fun story(id: String) = stories.firstOrNull { it.id == id }
        fun being(id: String) = beings.firstOrNull { it.id == id }
        /** The being a book lists under this name (its own spelling), in that book only. */
        fun being(name: String, book: String) = beings.firstOrNull { it.book == book && it.name.equals(name, true) }
        /** Stories of one book in which this name is among the figures, the being's own listed stories first. */
        fun storiesOf(name: String, book: String): List<Story> { val own = being(name, book)?.stories.orEmpty()
            return stories.filter { it.book == book && (it.title in own || it.figures.any { f -> f.equals(name, true) || f.startsWith("$name ", true) }) }.sortedBy { if (it.title in own) 0 else 1 } }
        fun find(q: String, kind: String = "", book: String = ""): List<Story> { val w = q.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            return stories.filter { s -> (kind.isBlank() || s.kind == kind) && (book.isBlank() || s.book == book) &&
                w.all { x -> s.title.lowercase().contains(x) || s.figures.any { it.lowercase().contains(x) } || s.motifs.any { it.lowercase().contains(x) } || s.telling.lowercase().contains(x) } } }
        fun findBeings(q: String): List<Being> { val x = q.trim().lowercase(); return if (x.isBlank()) beings else beings.filter { it.name.lowercase().contains(x) || it.others.any { o -> o.lowercase().contains(x) } || it.domain.lowercase().contains(x) } }
        /** The gods behind a planet that the loaded books have an entry for. */
        fun godsOf(planet: String): List<God> = GODS[planet].orEmpty().filter { being(it.name, it.book) != null }
    }

    private const val GREEK = "PAN-0001"; private const val NORSE = "NOR-0014"
    private const val STAR = "the Greeks called this planet the star of this god; the Roman name it still bears is that god's Roman name"
    private const val DAY = "the weekday of this planet bears this god's name in English (the old northern rendering of the Roman day names); a naming, not an identity"
    /** Rival namings side by side. Sun and Moon: the Greek gods who are the lights themselves, then the Olympians later joined to them. */
    val GODS: Map<String, List<God>> = mapOf(
        "Sun" to listOf(God("Helios", GREEK, "Helios is the Sun himself in Greek myth"), God("Apollo", GREEK, "joined with the Sun in later Greek and Roman religion; in Homer and Hesiod he is a different god from Helios"), God("Sol", NORSE, "Sol drives the Sun's chariot in the Norse tellings")),
        "Moon" to listOf(God("Selene", GREEK, "Selene is the Moon herself in Greek myth"), God("Artemis", GREEK, "joined with the Moon in later Greek and Roman religion; at first a different goddess from Selene"), God("Mani", NORSE, "Mani guides the Moon in the Norse tellings")),
        "Mercury" to listOf(God("Hermes", GREEK, STAR), God("Odin", NORSE, DAY)),
        "Venus" to listOf(God("Aphrodite", GREEK, STAR), God("Frigg", NORSE, DAY), God("Freya", NORSE, "some derive Friday from Freya rather than Frigg; the two are distinct in the Norse books")),
        "Mars" to listOf(God("Ares", GREEK, STAR), God("Tyr", NORSE, DAY)),
        "Jupiter" to listOf(God("Zeus", GREEK, STAR), God("Thor", NORSE, DAY)),
        "Saturn" to listOf(God("Cronus", GREEK, STAR)))

    private val SIGNS = Dignities.SIGNS
    private fun sg(lon: Double) = Dignities.signOf(lon)
    /**
     * Which planets a nativity puts first, each with its rule. Order (the builder's, from the whole-sign Hellenistic method of Demetra George's
     * manual; the screen says so): the light of the sect; the lord of the Ascendant; planets in the first, tenth, seventh and fourth places; the lord
     * of the year by profection when [lordOfYear] is given. A planet named by several rules is listed once with all of them.
     */
    fun signature(asc: Double, lon: Map<String, Double>, lordOfYear: String? = null): List<Lead> {
        val day = Hellenistic.isDay(asc, lon.getValue("Sun")); val out = LinkedHashMap<String, MutableList<Reason>>()
        fun add(p: String, rule: String, page: String) { out.getOrPut(p) { mutableListOf() } += Reason(rule, page) }
        add(if (day) "Sun" else "Moon", if (day) "The Sun is above the horizon: a day chart, and the Sun is the light of the sect" else "The Sun is below the horizon: a night chart, and the Moon is the light of the sect", "George, pp. 106-108")
        val rising = sg(asc); add(Dignities.DOMICILE_LORD[rising], "Lord of the Ascendant: ${SIGNS[rising]} rises, and this planet rules it", "George, pp. 65-68")
        listOf(1 to "first", 10 to "tenth", 7 to "seventh", 4 to "fourth").forEach { (h, name) -> Testimony.PLANETS.filter { lon[it] != null && Hellenistic.place(lon.getValue(it), asc) == h }
            .forEach { add(it, "In the $name place by whole sign, one of the four angles (${SIGNS[sg(lon.getValue(it))]})", "George, pp. 66-67") } }
        if (lordOfYear != null) add(lordOfYear, "Lord of this year by annual profection", "the app's Year and season")
        return out.map { Lead(it.key, it.value) }
    }

    fun parse(json: String): Data { val o = JSONObject(json)
        fun strs(x: org.json.JSONArray?) = if (x == null) emptyList() else (0 until x.length()).map { x.getString(it) }
        val b = o.getJSONArray("books"); val s = o.getJSONArray("stories"); val g = o.getJSONArray("beings")
        return Data((0 until b.length()).map { b.getJSONObject(it).let { x -> Book(x.getString("id"), x.optString("title"), x.optString("author"), x.optInt("n")) } },
            (0 until s.length()).map { s.getJSONObject(it).let { x -> val pr = x.optJSONArray("pr")
                Story(x.getString("id"), x.getString("b"), x.getString("t"), x.optString("k"), x.optString("pg"), strs(x.optJSONArray("f")), x.optString("tell"), strs(x.optJSONArray("mo")),
                    if (pr == null) emptyList() else (0 until pr.length()).map { i -> pr.getJSONArray(i).let { p -> p.getString(0) to p.optString(1) } }, strs(x.optJSONArray("var")), strs(x.optJSONArray("cj"))) } },
            (0 until g.length()).map { g.getJSONObject(it).let { x -> Being(x.getString("id"), x.getString("b"), x.getString("n"), strs(x.optJSONArray("o")), x.optString("kin"), x.optString("dom"), x.optString("sym"),
                strs(x.optJSONArray("st")), x.optString("pg"), x.optString("app"), strs(x.optJSONArray("cj")), x.optBoolean("hw"), x.optString("kd")) } })
    }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("myths.json").bufferedReader().use { it.readText() }).also { kept = it }
}
