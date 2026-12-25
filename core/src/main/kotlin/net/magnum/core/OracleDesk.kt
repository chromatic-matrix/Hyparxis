package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * The reading table of the owner's oracle deck (25 Dec 2026: "a more robust divination system similar to my tarot system"). The deck has no suits and no ranks, so a reading rests on
 * what the cards do have: their place in a spread, their light and shadow, what they are tied to (planet, element, sign, sphere, number), their tone, the stage of a matter they speak of,
 * their family, and who lies beside whom. Every rule is a book's, with its page, or is called the app's own. Nothing here touches which card falls: that is the shuffle's alone.
 */
object OracleDesk {
    // ── what each card is tied to ────────────────────────────────────────────────────────────────────────────────────
    data class Tie(val planets: List<String> = emptyList(), val elements: List<String> = emptyList(), val signs: List<String> = emptyList(), val sphere: Int? = null, val number: Int? = null,
                   val tone: String = "mixed", val motion: String = "still", val basis: Map<String, String> = emptyMap())
    private fun strs(a: JSONArray?): List<String> = if (a == null) emptyList() else List(a.length()) { a.getString(it) }
    fun parseTies(text: String): Map<String, Tie> { val o = JSONObject(text); val out = HashMap<String, Tie>()
        for (id in o.keys()) { val x = o.getJSONObject(id); val b = x.optJSONObject("b"); val basis = HashMap<String, String>(); if (b != null) for (k in b.keys()) basis[k] = b.getString(k)
            out[id] = Tie(strs(x.optJSONArray("p")), strs(x.optJSONArray("e")), strs(x.optJSONArray("s")), if (x.has("k")) x.getInt("k") else null, if (x.has("n")) x.getInt("n") else null, x.optString("t", "mixed"), x.optString("m", "still"), basis) }
        return out }

    // ── the books' spreads and their advice on asking ────────────────────────────────────────────────────────────────
    data class BookSpread(val spread: Spreads.Spread, val purpose: String, val whenToUse: String, val rules: String, val order: String, val book: String, val page: String, val drawn: Boolean, val day: String = "", val occasion: String = "") { val cite get() = "$book, pdf $page" }
    data class Advice(val say: String, val before: String, val after: String, val book: String, val page: String, val source: String)
    class Library(val spreads: List<BookSpread>, val advice: List<Advice>)
    fun parseLibrary(text: String): Library { val o = JSONObject(text); val s = o.getJSONArray("spreads"); val a = o.getJSONArray("ask")
        val sp = List(s.length()) { i -> val x = s.getJSONObject(i); val p = x.getJSONArray("p"); val drawn = x.optBoolean("d", true)
            val raw = List(p.length()) { val y = p.getJSONObject(it); Spreads.Pos(y.getString("l"), y.optString("a"), y.optDouble("x", 0.0).toFloat(), y.optDouble("y", 0.0).toFloat()) }
            BookSpread(Spreads.Spread("book:" + x.getString("id"), x.getString("n"), tidy(raw), "${x.getString("b")}, pdf ${x.getString("pg")}"), x.optString("for"), x.optString("when"), x.optString("r"), x.optString("o"), x.getString("b"), x.getString("pg"), drawn, x.optString("day"), x.optString("oc")) }
        val ad = List(a.length()) { val x = a.getJSONObject(it); Advice(x.optString("a"), x.optString("f"), x.optString("t"), x.optString("b"), x.optString("pg"), x.optString("s")) }
        return Library(sp, ad) }
    /** A layout ready for a phone: moved to the corner, a card laid nearly on another marked as crossing it, and a figure too wide for the screen dealt in rows of four. */
    fun tidy(p: List<Spreads.Pos>): List<Spreads.Pos> { if (p.isEmpty()) return p
        val x0 = p.minOf { it.x }; val y0 = p.minOf { it.y }; var q = p.map { it.copy(x = it.x - x0, y = it.y - y0) }
        q = q.mapIndexed { i, a -> val over = q.take(i).firstOrNull { b -> Math.abs(a.x - b.x) < 0.45f && Math.abs(a.y - b.y) < 0.45f }; if (over != null) a.copy(x = over.x, y = over.y, crossed = true) else a }
        val stacked = q.indices.any { i -> q.indices.any { j -> j < i && q[i].x == q[j].x && q[i].y == q[j].y && (q.count { it.x == q[i].x && it.y == q[i].y } > 2) } }
        return if (q.maxOf { it.x } > 6f || stacked) p.mapIndexed { i, a -> a.copy(x = (i % 4).toFloat(), y = (i / 4).toFloat(), crossed = false) } else q }

    /** What a question asks for, so the right advice and layouts can be offered. The sorting into kinds is the app's; asking first which kind it is comes from Lipp, Tarot Interactions, pdf 187. */
    enum class Ask(val label: String) { OPEN("What is going on"), YES_NO("Yes or no"), CHOICE("A choice"), WHEN("When"), HOW("What to do"), OTHER_PERSON("Another person") }
    fun kindOf(q: String): Ask { val t = " " + q.trim().lowercase().trimEnd('?', ' ') + " "
        return when { t.isBlank() -> Ask.OPEN
            Regex("^ (when|how long|how soon)\\b").containsMatchIn(t) -> Ask.WHEN
            Regex("\\b(or)\\b").containsMatchIn(t) && Regex("^ (should|do|shall|which|is|would|am|can) ?").containsMatchIn(t) || t.startsWith(" which ") -> Ask.CHOICE
            Regex("^ (will|is|are|am|do|does|did|can|could|should|shall|would|has|have|was) ").containsMatchIn(t) -> if (Regex("\\b(he|she|they|him|her|them)\\b").containsMatchIn(t) && !Regex("\\b(i|my|me|we)\\b").containsMatchIn(t)) Ask.OTHER_PERSON else Ask.YES_NO
            Regex("^ (how|what (should|can|could|must|do) i)").containsMatchIn(t) -> Ask.HOW
            Regex("\\b(he|she|they) (think|feel|want|love)").containsMatchIn(t) -> Ask.OTHER_PERSON
            else -> Ask.OPEN } }
    private val PICK = mapOf(Ask.OPEN to listOf("situation", "general", "wish to say"), Ask.YES_NO to listOf("yes/no", "will-I", "fixed fate", "either way"), Ask.CHOICE to listOf("either/or", "options", "choice"), Ask.WHEN to listOf("timing", "window"), Ask.HOW to listOf("what can be done", "favour", "remedy", "plan"), Ask.OTHER_PERSON to listOf("specific", "withhold", "do not ask", "relationship"))
    fun adviceFor(q: String, all: List<Advice>): List<Advice> { val w = PICK.getValue(kindOf(q)); return all.map { a -> a to w.count { k -> (a.say + " " + a.before + " " + a.after).contains(k, true) } }.filter { it.second > 0 }.sortedByDescending { it.second * 10 + (if (it.first.after.isNotBlank()) 5 else 0) }.map { it.first }.distinctBy { it.after.ifBlank { it.say } }.take(3) }
    /** The layout a book gives this day of the year (Graham: one for every date, 29 February too). */
    fun ofDay(all: List<BookSpread>, d: java.time.LocalDate): BookSpread? = all.firstOrNull { it.day == "%02d-%02d".format(java.util.Locale.ROOT, d.monthValue, d.dayOfMonth) }
    fun spreadsFor(q: String, all: List<BookSpread>): List<BookSpread> { val k = kindOf(q); val rx = when (k) { Ask.YES_NO -> "yes/no|yes or no"; Ask.CHOICE -> "choice|option|fix or replace|heart vs"; Ask.WHEN -> "past-present|winds|season|influences"; Ask.HOW -> "advice|action|challenge|do this|solution"; Ask.OTHER_PERSON -> "relationship|two|other|compromise"; else -> "situation|general|influences|big picture|celtic" }
        return all.filter { it.day.isBlank() && Regex(rx, RegexOption.IGNORE_CASE).containsMatchIn(it.spread.name + " " + it.purpose) }.sortedBy { it.spread.size }.take(6) }

    // ── the cards on the table ───────────────────────────────────────────────────────────────────────────────────────
    data class Laid(val id: String, val title: String, val family: String, val reversed: Boolean, val tie: Tie, val place: String, val keys: List<String> = emptyList())
    data class Thread(val what: String, val cards: List<Int>, val written: Boolean)
    data class Odds(val family: String, val drawn: Int, val inDeck: Int, val expected: Double, val chance: Double)
    enum class Meeting(val say: String) { SAME("share the element of %s and strengthen each other"), FRIENDS("%s and %s support each other"), FOES("%s and %s weaken each other") }
    data class Neighbour(val a: Int, val b: Int, val meeting: Meeting, val elements: Pair<String, String>)
    data class Pattern(val threads: List<Thread>, val odds: List<Odds>, val neighbours: List<Neighbour>, val tones: Map<String, Int>, val motions: List<String>, val reversed: Int, val total: Int)

    /** Chance of drawing [k] or more of a family of [K] cards in [n] draws from a pack of [N]: the plain hypergeometric sum. "A frequency beyond chance is itself a message", and an oracle deck must work out its own shares (Lipp pdf 53-60, 76-77). */
    fun atLeast(k: Int, K: Int, n: Int, N: Int): Double { fun lc(a: Int, b: Int): Double { if (b < 0 || b > a) return Double.NEGATIVE_INFINITY; var s = 0.0; for (i in 1..b) s += Math.log((a - b + i).toDouble() / i); return s }
        val all = lc(N, n); var p = 0.0; for (i in k..minOf(K, n)) p += Math.exp(lc(K, i) + lc(N - K, n - i) - all); return p.coerceIn(0.0, 1.0) }
    private val FOES = setOf(setOf("Fire", "Water"), setOf("Air", "Earth"))
    /** Two cards that each name one element (Book T's rule as the tarot table uses it). Spirit has no part in that rule and is passed over. */
    fun meet(a: Tie, b: Tie): Pair<Meeting, Pair<String, String>>? { val x = a.elements.filter { it != "Spirit" }.singleOrNull() ?: return null; val y = b.elements.filter { it != "Spirit" }.singleOrNull() ?: return null
        return (if (x == y) Meeting.SAME else if (setOf(x, y) in FOES) Meeting.FOES else Meeting.FRIENDS) to (x to y) }

    /** The pattern of the table. [families] is the count of each family in the pack drawn from. */
    fun pattern(cards: List<Laid>, families: Map<String, Int>): Pattern {
        val th = ArrayList<Thread>()
        fun gather(kind: String, of: (Tie) -> List<String>) { val m = LinkedHashMap<String, MutableList<Int>>(); cards.forEachIndexed { i, c -> of(c.tie).distinct().forEach { m.getOrPut(it) { ArrayList() }.add(i) } }
            m.filter { it.value.size >= 2 }.forEach { (k, v) -> th += Thread(when (kind) { "sphere" -> "sphere $k of the Tree"; "number" -> "the number $k"; else -> k }, v, v.all { cards[it].tie.basis[kind] == "card" }) } }
        gather("planet") { it.planets }; gather("sign") { it.signs }; gather("sphere") { listOfNotNull(it.sphere?.toString()) }; gather("number") { listOfNotNull(it.number?.toString()) }; gather("element") { it.elements }
        val words = LinkedHashMap<String, MutableList<Int>>(); cards.forEachIndexed { i, c -> c.keys.map { it.lowercase().trim() }.distinct().forEach { words.getOrPut(it) { ArrayList() }.add(i) } }
        words.filter { it.value.size >= 2 }.forEach { (k, v) -> th += Thread("the word \"$k\"", v, false) }
        val N = families.values.sum(); val odds = cards.groupingBy { it.family }.eachCount().filter { it.value >= 2 && (families[it.key] ?: 0) > 0 && N >= cards.size }.map { (f, k) -> val K = families.getValue(f); Odds(f, k, K, cards.size.toDouble() * K / N, atLeast(k, K, cards.size, N)) }.sortedBy { it.chance }
        val nb = (1 until cards.size).mapNotNull { i -> meet(cards[i - 1].tie, cards[i].tie)?.let { (m, e) -> Neighbour(i - 1, i, m, e) } }
        return Pattern(th.sortedByDescending { it.cards.size }, odds, nb, cards.groupingBy { it.tie.tone }.eachCount(), cards.map { it.tie.motion }, cards.count { it.reversed }, cards.size) }

    /** The pattern in plain words, for the screen and for the reader's prompt. */
    fun say(p: Pattern, cards: List<Laid>): List<String> { val out = ArrayList<String>(); fun name(i: Int) = "${i + 1}. ${cards[i].title}"
        val b = p.tones["bright"] ?: 0; val g = p.tones["grave"] ?: 0; val m = p.tones["mixed"] ?: 0
        out += "Tone: $b bright, $m mixed, $g grave" + when { p.total < 3 -> "."; g > p.total / 2.0 -> ". The table is mostly grave: take it slowly."; b > p.total / 2.0 -> ". The table is mostly bright."; else -> ". No tone has the table to itself." }
        if (p.reversed > 0) out += "${p.reversed} of ${p.total} fell reversed and speak from their shadow" + (if (p.total >= 3 && p.reversed > p.total / 2.0) ": the shadow side leads." else ".")
        p.odds.filter { it.chance < 0.10 }.forEach { out += "${it.drawn} cards of ${it.family}, where chance would bring about ${"%.1f".format(it.expected)}: this many falls about once in ${Math.round(1 / it.chance)} draws. That family is speaking loudly." }
        p.threads.take(8).forEach { t -> out += "${t.what.replaceFirstChar { it.uppercase() }} joins ${t.cards.joinToString(", ") { name(it) }}" + (if (t.written) " (written on the cards)." else " (from the cards or their meanings).") }
        p.neighbours.forEach { n -> out += "${name(n.a)} and ${name(n.b)}: " + (if (n.meeting == Meeting.SAME) n.meeting.say.format(n.elements.first) else n.meeting.say.format(n.elements.first, n.elements.second)) + "." }
        if (p.total >= 3) { val first = p.motions.first(); val last = p.motions.last(); if (first != last) out += "The row opens with a card of ${STAGE.getValue(first)} and closes with one of ${STAGE.getValue(last)}." else out += "It opens and closes on the same stage, ${STAGE.getValue(first)}." }
        return out }
    val STAGE = mapOf("beginning" to "beginning", "building" to "building", "turning" to "turning", "ending" to "ending", "still" to "stillness")

    /** Yes or no by reversals: the count of cards upright and reversed (Lipp pdf 97-99; Moore pdf 137-141 gives a like rule). An even split is no answer: ask better or later. */
    fun yesNo(cards: List<Laid>): String { val up = cards.count { !it.reversed }; val down = cards.size - up
        return when { up == down -> "The cards are split evenly, $up to $down: no answer now. Moore says a split can mean the question is unclear or unsuited."; up > down -> "More fell upright, $up to $down: the cards lean to yes."; else -> "More fell reversed, $down to $up: the cards lean to no." } }

    /** The row told as one story, joined by Lipp's words: "and therefore" when the next card agrees, "but now" when it turns, "watch out for" when it darkens (pdf 84-85, 123). Agreement is judged by tone and element. */
    fun story(cards: List<Laid>): String = buildString { cards.forEachIndexed { i, c -> val what = c.keys.take(2).joinToString(" and ").ifBlank { c.family.lowercase() } + (if (c.reversed) ", in its shadow" else "")
        if (i == 0) append("It opens with ${c.title}: $what") else { val b = cards[i - 1]; val foe = meet(b.tie, c.tie)?.first == Meeting.FOES
            append(when { c.tie.tone == "grave" && b.tie.tone != "grave" -> "; watch out for ${c.title}: $what"; foe || (b.tie.tone == "grave" && c.tie.tone != "grave") || (c.reversed && !b.reversed) -> "; but now ${c.title}: $what"; else -> "; and therefore ${c.title}: $what" }) } }; append(".") }
    private val HURT = Regex("\\b(kill(ing)? myself|suicid\\w*|end(ing)? (my life|it all)|take my (own )?life|(want|wish|like|going) to die|hurt(ing)? myself|harm(ing)? myself|self.?harm\\w*|(don'?t|do not) want to (live|be alive|be here)|better off dead|cut(ting)? myself)\\b", RegexOption.IGNORE_CASE)
    /** Whether a question speaks of ending or harming oneself. Then the table gives a person to call, not a card (Katz and Goodwin, pdf 263, tell of a reader who met this). */
    fun hurting(q: String) = HURT.containsMatchIn(q.replace('\u2019', '\''))

    // ── the deck's memory: which cards keep coming back ──────────────────────────────────────────────────────────────
    data class Visit(val card: String, val times: Int, val readings: Int, val last: String, val chance: Double)
    /** Cards met more than once in the saved readings, with how likely that many meetings would be by chance alone for a given card. */
    fun returning(saved: List<Spreads.Reading>, packSize: Int): List<Visit> { val hits = HashMap<String, MutableList<String>>(); saved.forEach { r -> r.cards.map { it.card }.distinct().forEach { hits.getOrPut(it) { ArrayList() }.add(r.at) } }
        if (packSize <= 0) return emptyList(); val ps = saved.map { (it.cards.size.toDouble() / packSize).coerceIn(0.0, 1.0) }
        val dist = DoubleArray(ps.size + 1); dist[0] = 1.0; ps.forEach { p -> for (k in dist.size - 1 downTo 1) dist[k] = dist[k] * (1 - p) + dist[k - 1] * p; dist[0] *= (1 - p) }
        return hits.filter { it.value.size >= 2 }.map { (c, at) -> Visit(c, at.size, saved.size, at.max().take(10), (at.size until dist.size).sumOf { dist[it] }) }.sortedWith(compareByDescending<Visit> { it.times }.thenByDescending { it.last }) }

    // ── loading ──────────────────────────────────────────────────────────────────────────────────────────────────────
    private var ties: Map<String, Tie>? = null; private var lib: Library? = null
    private fun read(ctx: android.content.Context, f: String) = ctx.assets.open(f).bufferedReader().use { it.readText() }
    fun ties(ctx: android.content.Context): Map<String, Tie> = ties ?: runCatching { parseTies(read(ctx, "flowdeck_ties.json")) }.getOrDefault(emptyMap()).also { ties = it }
    fun library(ctx: android.content.Context): Library = lib ?: runCatching { parseLibrary(read(ctx, "oracle_spreads.json")) }.getOrElse { Library(emptyList(), emptyList()) }.also { lib = it }

    /** Where the table's rules come from, shown on the screen. */
    val RULES = listOf("Reversed cards speak from their shadow" to "the app's own rule for this deck, since every card has a light and a shadow; Lipp reads a reversal as a card unsettled (Tarot Interactions, pdf 60-65)",
        "More of a family than chance would bring is itself a message" to "Lipp, Tarot Interactions, pdf 53-60 and 76-77; the odds are the app's arithmetic",
        "Two cards beside each other by their elements" to "the Golden Dawn's rule, as your tarot table uses it",
        "A card that jumps from the pack, or the one on the bottom, may be read too" to "Lipp pdf 196; Moore, Tarot Spreads, pdf 182-183",
        "One clarifier explains one card; too many blur the reading" to "Lipp pdf 114-115; Moore pdf 232-233",
        "The last card is drawn when all has been said" to "Moore pdf 155-156 and 231-232",
        "Look at the picture before the meaning" to "Lipp pdf 25-34 and 201-205; Place, Astrology and Divination, pdf 97-100",
        "Read an answer as a riddle: test the comfortable reading first" to "Johnston, Ancient Greek Divination, pdf 63-68")
}
