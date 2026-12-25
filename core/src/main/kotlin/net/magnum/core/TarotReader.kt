package net.magnum.core

import android.content.Context
import org.json.JSONObject

/** One card lying in one place of a spread. */
data class ReaderCard(val card: String, val reversed: Boolean, val position: String, val meaning: String = "", val shownAs: String = card)
/** Everything the reader needs to know about a reading. */
data class ReaderRequest(val question: String, val notes: String, val deck: String, val spread: String, val how: String, val cards: List<ReaderCard>, val kind: String = "tarot", val pattern: List<String> = emptyList())

/**
 * Reads a spread from the owner's mined books. The evidence (tools/gen_tarot_evidence.py) holds every line about each card in every book with its page;
 * this object picks and numbers the lines, works out the pattern of the table, fills the reader's instructions and checks an answer against the lines it was given.
 */
object TarotReader {
    data class Book(val id: String, val title: String, val tradition: String)
    data class Row(val book: Int, val field: String, val text: String, val page: String)
    data class Difference(val what: String, val sides: List<Pair<String, List<Int>>>)
    class Evidence(val books: List<Book>, val cards: Map<String, List<Row>>, val differ: Map<String, List<Difference>>)
    /** A row with the number it has in this reading; [at] is the place on the table, [index] its place in the card's own list. */
    data class Line(val n: Int, val at: Int, val index: Int, val row: Row, val book: Book)

    fun parse(s: String): Evidence { val o = JSONObject(s); val b = o.getJSONArray("books"); val c = o.getJSONObject("cards"); val d = o.getJSONObject("differ")
        return Evidence(List(b.length()) { b.getJSONObject(it).let { x -> Book(x.getString("id"), x.getString("t"), x.optString("tr")) } },
            c.keys().asSequence().associateWith { k -> c.getJSONArray(k).let { a -> List(a.length()) { i -> a.getJSONArray(i).let { r -> Row(r.getInt(0), r.getString(1), r.getString(2), r.getString(3)) } } } },
            d.keys().asSequence().associateWith { k -> d.getJSONArray(k).let { a -> List(a.length()) { i -> a.getJSONArray(i).let { w -> val v = w.getJSONArray(1)
                Difference(w.getString(0), List(v.length()) { j -> v.getJSONArray(j).let { p -> val ix = p.getJSONArray(1); p.getString(0) to List(ix.length()) { m -> ix.getInt(m) } } }) } } } }) }
    private val kept = java.util.concurrent.ConcurrentHashMap<String, Evidence>()
    /** [kind] "tarot" or "oracle" (the owner's painted deck, tools/deck/build_desk.py). */
    fun load(ctx: Context, kind: String = "tarot"): Evidence = kept[kind] ?: parse(ctx.assets.open(if (kind == "oracle") "flowdeck_evidence.json" else "tarot_evidence.json").bufferedReader().use { it.readText() }).also { kept[kind] = it }

    private val WEIGHT = mapOf("meaning" to 0, "reversed" to 1, "title" to 2, "planet or sign" to 3, "letter" to 3, "element" to 3, "tree" to 4, "number" to 4, "angel" to 5, "image" to 6, "yes or no" to 6, "link" to 7, "timing" to 7, "more" to 8)
    /**
     * The lines for this reading. [perCard] is the room in characters for each card: meanings come first and one from every book before a second from any,
     * and every line a difference rests on is kept, so a short selection still holds every voice.
     */
    fun select(ev: Evidence, req: ReaderRequest, perCard: Int, only: Int? = null, clip: Int = 700): List<Line> { val out = mutableListOf<Line>(); var n = 0
        req.cards.forEachIndexed { at, rc -> if (only != null && at != only) return@forEachIndexed
            val rows = ev.cards[rc.card].orEmpty(); val must = ev.differ[rc.card].orEmpty().flatMap { d -> d.sides.map { it.second.first() } }.toSet()
            val seen = HashMap<Pair<Int, String>, Int>()
            val ranked = rows.withIndex().map { (i, r) -> val k = seen.merge(r.book to r.field, 1, Int::plus)!!
                val w = if (i in must) -10 else (WEIGHT[r.field] ?: 8) * 10 + (k - 1) * 25 - (if (r.field == "reversed") (if (rc.reversed) 12 else -40) else 0)
                Triple(w, i, r) }.sortedWith(compareBy({ it.first }, { it.second }))
            var used = 0; val take = mutableListOf<Pair<Int, Row>>()
            for ((_, i, r) in ranked) { val len = minOf(r.text.length, clip) + 60; if (used + len > perCard && i !in must) continue; used += len; take += i to r }
            take.sortedBy { it.first }.forEach { (i, r) -> n++; out += Line(n, at, i, if (r.text.length > clip) r.copy(text = r.text.take(clip).substringBeforeLast(' ') + " …") else r, ev.books[r.book]) } }
        return out }

    fun cite(l: Line) = "${l.book.title}${if (l.row.page.isNotBlank()) ", p. ${l.row.page}" else ""}"
    /** The numbered passages of one or all places, with the lines on which the books disagree. */
    fun payload(ev: Evidence, req: ReaderRequest, lines: List<Line>): String = buildString { req.cards.forEachIndexed { at, rc -> val mine = lines.filter { it.at == at }; if (mine.isEmpty()) return@forEachIndexed
        append("\n-- ${at + 1}. ${rc.card} --\n"); mine.forEach { append("[${it.n}] ${cite(it)}${if (it.book.tradition.isNotBlank()) " (${it.book.tradition})" else ""} | ${it.row.field} | ${it.row.text}\n") }
        ev.differ[rc.card].orEmpty().forEach { d -> val s = d.sides.mapNotNull { (v, ix) -> mine.filter { it.index in ix }.map { "[${it.n}]" }.takeIf { it.isNotEmpty() }?.let { "$v ${it.joinToString("")}" } }
            if (s.size > 1) append("DIFFER, ${d.what}: ${s.joinToString(" against ")}\n") } } }

    /** The table in words: each card with its place, neighbours and dignity, then the tallies. */
    fun table(req: ReaderRequest, only: Int? = null): String { if (req.kind == "oracle") return buildString { req.cards.forEachIndexed { i, c -> if (only == null || i == only) append("${i + 1}. ${c.position}${if (c.meaning.isNotBlank()) " (${c.meaning})" else ""}: ${c.card}, ${if (c.reversed) "reversed: it speaks from its shadow" else "upright: it speaks from its light"}\n") }
            if (only == null) append("Worked out by the app: " + req.pattern.joinToString(" ")) }
        val drawn = req.cards.map { Tarot.Drawn(it.card, it.reversed) }; val g = Spreads.glance(drawn)
        return buildString { req.cards.forEachIndexed { i, c -> if (only != null && i != only) return@forEachIndexed
            append("${i + 1}. ${c.position}${if (c.meaning.isNotBlank()) " (${c.meaning})" else ""}: ${c.card}${if (c.shownAs != c.card) ", called ${c.shownAs} in this deck" else ""}, ${if (c.reversed) "reversed" else "upright"}")
            val nb = listOfNotNull(req.cards.getOrNull(i - 1)?.card, req.cards.getOrNull(i + 1)?.card); if (nb.isNotEmpty()) append("; beside ${nb.joinToString(" and ")}"); append("; dignity: ${g.dignities[i].dignity}\n") }
            if (only == null) { append("Tallies: ${g.majors} trump${if (g.majors == 1) "" else "s"} among ${g.total} card${if (g.total == 1) "" else "s"}; "); append(g.elements.entries.joinToString(", ") { "${it.key} ${it.value}" }); append("; ${g.courts} court card${if (g.courts == 1) "" else "s"}; ${g.reversed} reversed")
                g.dominant?.let { append("; $it leads") }; if (g.lacking.isNotEmpty()) append("; no ${g.lacking.joinToString(" or ")}"); if (g.repeatedRanks.isNotEmpty()) append("; repeated: ${g.repeatedRanks.entries.joinToString(", ") { "${it.value} ${it.key}s" }}"); append(".\n") } } }

    /** The full prompt: the reader's instructions with every gap filled. */
    fun prompt(template: String, ev: Evidence, req: ReaderRequest, lines: List<Line>): String { val fill = mapOf("USER_QUESTION" to req.question.ifBlank { "(no question: read the table as a picture of the present)" }, "OPTIONAL_CONTEXT" to req.notes.ifBlank { "(none)" }, "SELECTED_DECK_NAME" to req.deck,
        "SPREAD_NAME" to req.spread, "CARD_COUNT" to "${req.cards.size}", "SENSOR_SHUFFLE_SUMMARY" to req.how.ifBlank { "not recorded" }, "DRAWN_CARDS_JSON_OR_LIST" to table(req).trim(), "MINED_BOOK_RECORDS_PAYLOAD" to payload(ev, req, lines).trim())
        return Regex("\\{\\{([A-Z_]+)\\}\\}").replace(template) { m -> fill[m.groupValues[1]] ?: m.value } }

    /** One card at a time, for a small model on the phone whose memory holds about 4,000 words in all. */
    fun cardPrompt(ev: Evidence, req: ReaderRequest, lines: List<Line>, at: Int): String { val c = req.cards[at]
        return "You read one card for its owner, only from the numbered passages. Put the passage number in brackets after each claim, like [3]. Add nothing from memory. If books disagree, say what each says and what that would change. Talk of tendencies, not fate.\n\n" +
            "Question: ${req.question.ifBlank { "What does this moment show?" }}\nThe card and its place: ${table(req, at).trim()}\n\nPassages:${payload(ev, req, lines)}\n" +
            "Write 90 to 130 words about ${c.card}${if (c.reversed) " reversed" else ""} as \"${c.position}\": first what the books say for this place and question, then where they differ, then one sentence beginning \"I read this as\"." }
    fun joinPrompt(req: ReaderRequest, parts: List<String>): String = "You join the parts of a card reading for its owner. Use only what the parts and the tallies say, and keep the numbers in brackets. Add no new meanings.\n\nQuestion: ${req.question.ifBlank { "What does this moment show?" }}\n${table(req)}\nParts:\n" +
        parts.mapIndexed { i, p -> "${i + 1}. ${req.cards[i].card}: ${p.replace(Regex("\\s+"), " ").take(620)}" }.joinToString("\n") +
        "\n\nWrite: THE ANSWER in three sentences. THE CASE AGAINST IT in two. WHAT IS IN YOUR HANDS: one or two acts, each tied to a card. ONE QUESTION for the owner to answer honestly."

    /** The second round: his answers and the clarifier cards, joined to the first reading. */
    fun followUp(ev: Evidence, req: ReaderRequest, first: String, answers: String, clarifiers: ReaderRequest?, perCard: Int): String { val lines = clarifiers?.let { select(ev, it, perCard) }.orEmpty().map { it.copy(n = it.n + 1000) }
        return "Go on with this card reading under the same rules: only numbered passages count as book meanings, disagreements are kept, your own inference begins with \"I read this as\".\n\nQuestion: ${req.question}\nThe table:\n${table(req)}\nYour first reading:\n$first\n\nHis answers:\n${answers.ifBlank { "(none)" }}\n\n" +
            (clarifiers?.let { "Clarifier cards:\n${table(it)}\nPassages for them:${payload(ev, it, lines)}\n" } ?: "") + "Say plainly what these change, what they confirm, and give the revised answer. End with NONE REQUIRED if nothing more should be drawn." }

    /** Looks for slips a reader of a machine's answer should know about. Empty when nothing was found. */
    fun check(answer: String, lines: List<Line>, req: ReaderRequest): List<String> { val out = mutableListOf<String>(); val known = lines.associateBy { it.n }; val used = Regex("\\[(\\d{1,4})\\]").findAll(answer).map { it.groupValues[1].toInt() }.toList()
        val bad = used.filter { it !in known }.distinct(); if (bad.isNotEmpty()) out += "It cites passages that do not exist: ${bad.joinToString(", ")}. Do not trust those sentences."
        if (used.isEmpty()) out += "It cites no passage at all, so nothing here is tied to your books."
        val on = req.cards.map { it.card }.toSet(); val minor = Regex("\\b(Ace|Two|Three|Four|Five|Six|Seven|Eight|Nine|Ten|Page|Knight|Queen|King) of (Wands|Cups|Swords|Pentacles)\\b"); val strange = minor.findAll(answer).map { it.value }.distinct().filter { it !in on && lines.none { l -> l.row.text.contains(it) } }.toList()
        if (strange.isNotEmpty()) out += "It names cards that are not on the table: ${strange.joinToString(", ")}."
        val left = req.cards.filter { c -> !answer.contains(c.card.substringBefore(" ("), true) && !answer.contains(c.shownAs, true) }; if (left.isNotEmpty()) out += "It leaves out: ${left.joinToString(", ") { it.card }}."
        val wrong = Regex("([^.\\n]{0,200})\\[(\\d{1,4})\\]").findAll(answer).count { m -> val l = known[m.groupValues[2].toInt()] ?: return@count false; val name = req.cards[l.at].card.substringBefore(" ("); val others = req.cards.map { it.card.substringBefore(" (") }.filter { it != name }; !m.value.contains(name, true) && others.count { m.value.contains(it, true) } == 1 }
        if (wrong > 0) out += "$wrong citation${if (wrong == 1) "" else "s"} may belong to a different card than the sentence names. Tap the number to compare."
        val quotes = Regex("[“\"]([^”\"]{18,200})[”\"]").findAll(answer).map { it.groupValues[1] }.filter { q -> val k = q.lowercase().replace(Regex("[^a-z ]"), "").trim(); k.split(' ').size > 4 && lines.none { it.row.text.lowercase().replace(Regex("[^a-z ]"), "").contains(k) } }.toList()
        if (quotes.isNotEmpty()) out += "It puts words in quotation marks that are not in the passages: “${quotes.first().take(70)}”."
        return out }
}
