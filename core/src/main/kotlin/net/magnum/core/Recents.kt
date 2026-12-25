package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/** "Recently opened" (owner, 20 Dec 2026: quality of life): the last 20 things opened, newest first, each with what reopens it.
 *  [Entry.ref] is a route the suite understands ("g:<screen>" a Grimoire page, "p:<id>" a practice item, "r:<id>" a saved reading,
 *  "c:<tab>" a Cosmos page). Pure rules here (tested); [Store] keeps the list in prefs "recents". Nothing leaves the phone. */
object Recents {
    const val MAX = 20
    data class Entry(val kind: String, val ref: String, val label: String, val at: Long)

    /** Kinds in the order the Favourites page groups them, with plain names. */
    val KINDS = linkedMapOf("ritual" to "Rituals", "prayer" to "Prayers and hymns", "practice" to "Daily practice", "reading" to "Readings",
        "card" to "Tarot cards", "spirit" to "Spirits", "corr" to "Correspondences", "book" to "Books", "chart" to "Chart pages", "page" to "Pages")
    fun kindName(kind: String): String = KINDS[kind] ?: "Other"

    /** [e] goes first; an older entry for the same thing is dropped; at most [max] kept. A blank ref is ignored. */
    fun add(list: List<Entry>, e: Entry, max: Int = MAX): List<Entry> =
        if (e.ref.isBlank()) list else (listOf(e) + list.filter { it.ref != e.ref }).take(max)
    fun remove(list: List<Entry>, ref: String): List<Entry> = list.filter { it.ref != ref }

    fun json(list: List<Entry>): String = JSONArray(list.map { JSONObject().put("k", it.kind).put("r", it.ref).put("l", it.label).put("t", it.at) }).toString()
    fun of(s: String?): List<Entry> = if (s.isNullOrBlank()) emptyList() else runCatching { val a = JSONArray(s)
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> Entry(o.optString("k"), o.getString("r"), o.optString("l"), o.optLong("t")) } } }.getOrDefault(emptyList())

    /** "just now", "12 min ago", "3 h ago", "yesterday", "4 days ago", then the date. */
    fun ago(at: Long, now: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
        val d = (now - at).coerceAtLeast(0) / 1000
        val day = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate(); val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val days = java.time.temporal.ChronoUnit.DAYS.between(day, today)
        return when {
            d < 60 -> "just now"
            d < 3600 -> "${d / 60} min ago"
            days == 0L -> "${d / 3600} h ago"
            days == 1L -> "yesterday"
            days < 7 -> "$days days ago"
            else -> day.toString()
        }
    }

    class Store(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("recents", android.content.Context.MODE_PRIVATE)
        fun all(): List<Entry> = of(sp.getString("list", null))
        fun add(kind: String, ref: String, label: String) { if (label.isBlank()) return; sp.edit().putString("list", json(add(all(), Entry(kind, ref, label, System.currentTimeMillis())))).apply() }
        fun remove(ref: String) = sp.edit().putString("list", json(remove(all(), ref))).apply()
        fun clear() = sp.edit().remove("list").apply()
    }
}

/** Favourites of kinds that had no star before (spirits, correspondences, tarot cards, books, pages), kept as kind|ref|label.
 *  Rituals and daily practice keep their existing stars; the Favourites page reads all three. */
object Favourites {
    data class Fav(val kind: String, val ref: String, val label: String)
    fun toggle(list: List<Fav>, f: Fav): List<Fav> = if (list.any { it.ref == f.ref }) list.filter { it.ref != f.ref } else list + f
    /** Grouped by kind in [Recents.KINDS] order, each group sorted by label. */
    fun grouped(list: List<Fav>): List<Pair<String, List<Fav>>> =
        list.groupBy { it.kind }.toList().sortedBy { (k, _) -> Recents.KINDS.keys.indexOf(k).let { if (it < 0) 99 else it } }.map { (k, v) -> k to v.sortedBy { it.label.lowercase() } }
    fun json(list: List<Fav>): String = JSONArray(list.map { JSONObject().put("k", it.kind).put("r", it.ref).put("l", it.label) }).toString()
    fun of(s: String?): List<Fav> = if (s.isNullOrBlank()) emptyList() else runCatching { val a = JSONArray(s)
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> Fav(o.optString("k"), o.getString("r"), o.optString("l")) } } }.getOrDefault(emptyList())

    class Store(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("favourites", android.content.Context.MODE_PRIVATE)
        fun all(): List<Fav> = of(sp.getString("list", null))
        fun has(ref: String): Boolean = all().any { it.ref == ref }
        fun toggle(f: Fav) = sp.edit().putString("list", json(toggle(all(), f))).apply()
    }
}

/** The last ten searches, newest first, offered under an empty search box. */
object SearchHistory {
    const val MAX = 10
    fun add(list: List<String>, q: String, max: Int = MAX): List<String> { val t = q.trim()
        return if (t.length < 2) list else (listOf(t) + list.filter { !it.equals(t, ignoreCase = true) }).take(max) }
    fun json(list: List<String>): String = JSONArray(list).toString()
    fun of(s: String?): List<String> = if (s.isNullOrBlank()) emptyList() else runCatching { val a = JSONArray(s); (0 until a.length()).map { a.getString(it) } }.getOrDefault(emptyList())
    class Store(ctx: android.content.Context, private val box: String) {
        private val sp = ctx.getSharedPreferences("search_history", android.content.Context.MODE_PRIVATE)
        fun all(): List<String> = of(sp.getString(box, null))
        fun add(q: String) = sp.edit().putString(box, json(add(all(), q))).apply()
        fun clear() = sp.edit().remove(box).apply()
    }
}

/** "What's new in this version", shown once on the first open after an update. */
object WhatsNew {
    data class Note(val version: String, val lines: List<String>)
    val NOTES = listOf(
        Note("0.96", listOf(
            "The app keeps your place: a ritual's step and timer, the reading on the table, Daily practice's tab and filters.",
            "Opening a rite you left part way offers \"Continue from step N\" or \"Start again\".",
            "Today offers \"Back to where you were\" after the app was closed.",
            "Daily practice: \"Mark done today\" on each item; the counter keeps its count.",
            "Journal and intention drafts are kept until you log them.",
            "A crash when the camera closed in the AR circle is now caught.")),
        Note("0.97", listOf(
            "The Grimoire remembers its whole back stack and each list's scroll, even after the app is closed.",
            "\"Recently opened\": the last 20 things you opened, from Today or search.",
            "Stars on rituals, spirits, cards, books and more, with one Favourites page.",
            "Text size: small, normal, large or very large (Settings).",
            "Searches are remembered; \"Deleted. Undo\" after deleting.",
            "A light buzz when a ritual timer ends (switch in the player).")),
        Note("0.98", listOf(
            "Psalms: find a psalm by need across five books, or see every book's uses of one psalm side by side.",
            "Today names the psalm the Singer prayer book appoints for the day.",
            "Orphic hymns in two translations: Taylor in full, Mastros's uses beneath.",
            "Hymns reprinted from Taylor are listed once in Daily practice.")),
        Note("0.99", listOf(
            "Placements in depth: Burgoyne's Light of Egypt (1889) readings of each planet, its houses and the rising sign.",
            "Readings are grouped by tradition, Hellenistic and medieval first, modern after, with a filter.",
            "New tab Fixed stars (Robson): stars on your natal chart and in the sky now, with his text and page.",
            "Until Robson's book is read in, that tab says \"no source yet\".")),
        Note("1.00", listOf(
            "A checking round: six mined books audited against their pages, the faults found repaired.",
            "Fixed stars: Robson's missing pages filled from a second scan and 450 misread words corrected; no position changed.",
            "Fixed stars tab: the orb choice stays on top, method notes fold under \"How this is worked out\".",
            "Herb and substance entries now carry the book's printed cautions; where a poisonous plant has none, the app's own caution is added and labelled as the app's.",
            "New in the library: Claves Intelligentiarum (planetary intelligences, seven kameas) and Practical Greek Magic.")),
        Note("1.01", listOf(
            "Fixed stars: Robson's orbs by magnitude (chip \"Robson (by magnitude)\" in the Extended chart).",
            "Daily practice: 65 items that opened empty now show the book's own text.",
            "Today: \"Continue where you left off\" lists the last three things you opened.",
            "New in the library: Bomo's Keys of Power, the Coimbra Book of St Cyprian and a Book of Shadows.")),
        Note("1.02", listOf(
            "Tarot: each Golden Serpent card page shows the full card description from your own file, word for word.",
            "Ornaments: corner pieces, frames, drop capitals and emblems on empty pages (Settings, Look and feel, Decorative touches).",
            "New in the library: Tzadok's Walk in the Fire, Enochiana and Reuchlin.")),
        Note("1.03", listOf(
            "Sacred plate composer (Workshop, Making): frame, exact geometry, planetary square and psalm-verse rings, saved as a picture.",
            "Ornament density: Minimal, Classic, Rich or Maximal (Settings, Look and feel).",
            "New in the library: Ars Theurgia Goetia (Nottingham), Grimoirium Imperium, Kabbalah of Maat and Budge's plates of Ani.")),
        Note("1.04", listOf(
            "Ars Sacra (Workshop, Making): 2,149 symbols, the decans in five rival sources, Tree colours and the 72 triads.",
            "Plate composer: a whole psalm written along the lines, a seal traced on the planetary square, true-size and tiled PDF, a colouring page.",
            "Four sacred themes: Maximal Gold, Lapis, Diagram Noir and Illuminated parchment (Settings, Theme packs).",
            "Illuminated pages and two new backgrounds, Lattice and Guilloche. \"Reduce decoration for reading\" keeps text pages plain.")),
        Note("1.05", listOf(
            "Sacred geometry lab (Workshop, Making): 31 constructions drawn one step at a time.",
            "Sacred architecture (Workshop, Making): 27 study pages on temples, pyramids, cathedrals and sound.",
            "Every claim there is marked established, claimed or set aside, with its source.")),
        Note("1.06", listOf(
            "Angels (Workshop, Making): 672 entries from Webster's Encyclopedia of Angels. Find one by name, planet, day or sign, or the angel for any date.",
            "Kemet (Workshop, Making): Clark's Egyptian temple calendar, the hours, 57 ceremonies and 69 Neteru.",
            "New in the library: Plaisance, Stenwick's Enochian work, the 72 angels with their degrees and dates, and three more books.")),
        Note("1.07", listOf(
            "Workings meant to harm, bind or compel are hidden from Best rites, the Rituals list, the Formularium and Search unless \"Show flagged workings\" is on. They are never suggested.",
            "Search also looks in Daily practice, Psalms, Angels, Kemet, Ars Sacra and the fixed stars. Each result names its book and page, and opens at the item.",
            "\"New in this version\" at the top of Today opens the newest tools with one tap.",
            "Daily practice: favourites, course days and ratings keep their link when a step's wording is corrected.",
            "Lunar mansions: Robson's Arabic, Hindu and Chinese mansions beside Picatrix, Jackson and al-Buni, and the Moon's mansion now by his limits.")),
        Note("1.11", listOf(
            "Art skin: each lunar mansion's image in Picatrix, Agrippa and Jackson, side by side, on the Mansions screen, Today's Moon and the Moon tabs.",
            "Kemet: a painted image for 24 Neteru; Orphic hymns: a shrine at the head of 26 hymns; the Sephiroth's magical images on the Tree screens.",
            "Tree of Life: a painted plate with each Sephirah's image in its socket. Tap a socket to read it.",
            "Water and Air medallions complete the four elements. Every picture names the book and page it was painted from, and is in the Art gallery.")),
        Note("1.55", listOf(
            "The Sun Stone, Cube of Space, planet medals and seals in carved stone and gold; temple halls behind the pages.",
            "Living amulets, planet shrines, sacred objects and your own stone tarot tablets, each as a picture pack.",
            "Secrets of 1796: the Heptacle, the night angels and the Book of Fate.")),
        Note("1.56", listOf(
            "Adjuration maker (Workshop, Call): choose what it is for, the Names of God and the angels, and it writes the Hebrew call, how to say it, and what it means.",
            "Under it, 24 practices and workings from Swart: the ten Gates, the Rite of Rebirth, the Mother Breath, the Four Elements, clearing the space, the Tree in your hand and more.",
            "Names of the month and hour (Workshop, Time): a gold seal and turned Name for each sign, its morning working, and the angel and Names of this hour.")),
    )
    /** The newest tools, for the "New in this version" strip on Today: (Workshop tool id, title). "gallery" opens only once the Workshop has it. */
    val NEW_TOOLS = listOf("adjure" to "Adjuration maker", "banners" to "Names of the month and hour", "secrets1796" to "Secrets of 1796", "sunstone" to "The Sun Stone", "cube" to "Cube of Space",
        "makes" to "The Making Bench", "claudedoes" to "Ask Claude to do it", "gallery" to "Sacred art gallery")
    /** Whether the strip shows: not dismissed for this version (a new version brings it back). */
    fun stripShows(dismissedFor: String?, current: String): Boolean = dismissedFor == null || rank(dismissedFor) < rank(current)
    /** Major.minor as a comparable number ("0.97.0-beta" -> 97). */
    fun rank(v: String): Int = v.substringBefore('-').split('.').let { (it.getOrNull(0)?.toIntOrNull() ?: 0) * 1000 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
    /** Notes to show: those after [lastSeen] up to [current]; with nothing seen before, the current version's only; none when already seen. */
    fun toShow(lastSeen: String?, current: String, notes: List<Note> = NOTES): List<Note> {
        val c = rank(current)
        if (lastSeen != null && rank(lastSeen) >= c) return emptyList()
        val from = lastSeen?.let { rank(it) } ?: (c - 1)
        return notes.filter { rank(it.version) in (from + 1)..c }
    }
}
