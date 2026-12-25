package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Tarot spreads, readings and comparisons.
 *
 * Three kinds of spread:
 *  - general ones (one card, three cards, the twelve houses, the Tree of Life), with the usual position names;
 *  - spreads from your books, which open the book's full procedure and deal the number of cards it calls for (positions are
 *    left numbered, because the book's own wording governs how they are read);
 *  - your own, built on a grid.
 * A reading records how the cards were chosen: the app's shuffle (with its receipt) or a physical draw entered by hand.
 * Nothing steers the outcome: the app's draw comes from the shuffle alone.
 */
object Spreads {
    data class Pos(val label: String, val meaning: String = "", val x: Float, val y: Float, val crossed: Boolean = false)
    data class Spread(val key: String, val name: String, val positions: List<Pos>, val source: String, val riteId: String? = null, val custom: Boolean = false) {
        val size get() = positions.size
    }

    private fun row(labels: List<Pair<String, String>>) = labels.mapIndexed { i, (l, m) -> Pos(l, m, i.toFloat(), 0f) }

    val ONE = Spread("one", "One card", listOf(Pos("The card", "the heart of the matter", 0f, 0f)), "General practice")
    val THREE = Spread("three", "Three cards", row(listOf("Past" to "what led here", "Present" to "the situation now", "Future" to "where it is tending")), "General practice")

    /** The twelve houses, as a clock from the Ascendant (the 1st on the left, counted anticlockwise as in a chart). */
    val HOUSES = Spread("houses", "Twelve houses", listOf(
        "1st" to "self, body, the start of things", "2nd" to "money, possessions", "3rd" to "siblings, letters, short journeys",
        "4th" to "home, land, the end of the matter", "5th" to "children, pleasure", "6th" to "illness, work, service",
        "7th" to "partner, open enemies, contracts", "8th" to "death, others' money", "9th" to "long journeys, religion, learning",
        "10th" to "career, honour", "11th" to "friends, hopes", "12th" to "hidden enemies, confinement").mapIndexed { i, (l, m) ->
        val a = Math.toRadians(180.0 + 15 + i * 30.0); Pos(l, m, (3 + 3 * Math.cos(a)).toFloat(), (3 - 3 * Math.sin(a)).toFloat()) }, "Traditional house meanings")

    /** The Tree of Life in its usual figure (Kether at the top, Malkuth at the foot). */
    val TREE = Spread("tree", "Tree of Life", listOf(
        Pos("1 Kether", "the root, the highest aim", 1f, 0f), Pos("2 Chokmah", "force, initiative", 2f, 0.6f), Pos("3 Binah", "form, limitation, understanding", 0f, 0.6f),
        Pos("4 Chesed", "mercy, growth, gifts", 2f, 1.8f), Pos("5 Geburah", "severity, conflict, removal", 0f, 1.8f), Pos("6 Tiphareth", "the centre, harmony, the self", 1f, 2.4f),
        Pos("7 Netzach", "desire, feeling, victory", 2f, 3.6f), Pos("8 Hod", "thought, communication", 0f, 3.6f), Pos("9 Yesod", "foundation, the unconscious, dreams", 1f, 4.2f),
        Pos("10 Malkuth", "the outcome in the world", 1f, 5.4f)), "Qabalistic tradition (sephiroth in their usual places)")

    /** Celtic method positions from Waite (core spread table), laid out as the cross and the staff. */
    fun celtic(core: CoreDb): Spread? {
        val p = runCatching { core.spread("Celtic") }.getOrNull()?.takeIf { it.size == 10 } ?: return null
        val xy = listOf(1f to 1.5f, 1f to 1.5f, 1f to 0f, 1f to 3f, 0f to 1.5f, 2f to 1.5f, 3.5f to 4.5f, 3.5f to 3f, 3.5f to 1.5f, 3.5f to 0f)
        return Spread("celtic", "Celtic method", p.mapIndexed { i, (l, m, _) -> Pos(l, m, xy[i].first, xy[i].second, crossed = i == 1) }, "Waite, Pictorial Key, pp. ${p.first().third}")
    }

    /** Spreads described in your books: the procedure opens from the ritual page; the count is what the book deals. */
    data class SourceSpread(val riteId: String, val title: String, val cards: Int?)
    val SOURCE = listOf(
        SourceSpread("MR-DIV-0033-02", "Simple yes/no layout", 6), SourceSpread("MR-DIV-0033-03", "Tree of Life layout", 10),
        SourceSpread("MR-DIV-0033-04", "Overview layout", null), SourceSpread("MR-DIV-0033-05", "Event layout", null),
        SourceSpread("MR-DIV-0033-06", "Directional/location layout", null), SourceSpread("MR-DIV-0033-07", "Resources layout", null),
        SourceSpread("MR-DIV-0033-08", "Timing layout", null), SourceSpread("MR-DIV-0033-09", "Manifestation/Causation layout", null),
        SourceSpread("MR-DIV-0033-10", "Solution layout", null), SourceSpread("MR-DIV-0033-11", "Health layout", null),
        SourceSpread("MR-DIV-0033-12", "Fate Pattern layout", null), SourceSpread("MR-DIV-0033-13", "Angelic layout", null),
        SourceSpread("MR-DIV-0033-14", "Landscape layout", null), SourceSpread("MR-DIV-0033-15", "Map of the Self layout", null),
        SourceSpread("MR-GDQ-0418-04", "Spiral spread of 21 cards (Knight)", 21), SourceSpread("MR-GDQ-0418-05", "Circle spread, Major Arcana only", null),
        SourceSpread("MR-GDQ-0418-06", "Divination of the Rose Cross (Kraig)", null), SourceSpread("MR-DIV-0014-01", "Case's sequence of spreads", null),
        SourceSpread("MR-PLM-0004-45", "Tarot divination in Luna", null), SourceSpread("MR-PLM-0004-46", "Tarot divination in Mercury", null),
        SourceSpread("MR-PLM-0004-47", "Tarot divination in Venus", null), SourceSpread("MR-PLM-0004-48", "Tarot divination in Sol", null),
        SourceSpread("MR-PLM-0004-49", "Tarot divination in Mars", null), SourceSpread("MR-PLM-0004-50", "Tarot divination in Jupiter", null),
        SourceSpread("MR-PLM-0004-51", "Tarot divination in Saturn", null))

    /** A numbered spread for a source procedure: n cards in rows of up to seven. */
    fun numbered(s: SourceSpread, n: Int) = Spread("src:${s.riteId}:$n", s.title, List(n) { Pos("Card ${it + 1}", "", (it % 7).toFloat(), (it / 7).toFloat()) }, "Your books", s.riteId)

    fun general(core: CoreDb): List<Spread> = listOfNotNull(ONE, THREE, celtic(core), HOUSES, TREE)

    // ── Your own spreads ─────────────────────────────────────────────────────────────────────────────────────────────

    fun toJson(s: Spread) = JSONObject().put("key", s.key).put("name", s.name).put("positions", JSONArray(s.positions.map {
        JSONObject().put("label", it.label).put("meaning", it.meaning).put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("crossed", it.crossed) }))
    fun fromJson(o: JSONObject) = Spread(o.getString("key"), o.getString("name"), (0 until o.getJSONArray("positions").length()).map { i ->
        val p = o.getJSONArray("positions").getJSONObject(i); Pos(p.getString("label"), p.optString("meaning"), p.getDouble("x").toFloat(), p.getDouble("y").toFloat(), p.optBoolean("crossed")) },
        "Your own", custom = true)

    // ── Readings ─────────────────────────────────────────────────────────────────────────────────────────────────────

    enum class Method(val label: String) { APP("Shuffled in the app"), PHYSICAL("Physical cards, entered by hand") }
    data class Reading(val id: Long, val at: String, val spread: Spread, val question: String, val method: Method, val receipt: String,
                       val cards: List<Tarot.Drawn>, val notes: String = "", val deck: String = TAROT)

    fun readingJson(r: Reading) = JSONObject().put("id", r.id).put("at", r.at).put("spread", toJson(r.spread)).put("source", r.spread.source).put("rite", r.spread.riteId ?: "")
        .put("question", r.question).put("method", r.method.name).put("receipt", r.receipt).put("notes", r.notes)
        .put("deck", r.deck).put("cards", JSONArray(r.cards.map { JSONObject().put("card", it.card).put("rev", it.reversed) }))
    fun readingFrom(o: JSONObject): Reading { val s = fromJson(o.getJSONObject("spread")).copy(source = o.optString("source", "Your own"), riteId = o.optString("rite").ifBlank { null }, custom = o.getJSONObject("spread").getString("key").startsWith("my:"))
        return Reading(o.getLong("id"), o.getString("at"), s, o.optString("question"), Method.valueOf(o.getString("method")), o.optString("receipt"),
            (0 until o.getJSONArray("cards").length()).map { val c = o.getJSONArray("cards").getJSONObject(it); Tarot.Drawn(c.getString("card"), c.getBoolean("rev")) }, o.optString("notes"), o.optString("deck", TAROT)) }

    /** The reading on the table, kept exactly as it is until "New reading" (owner, 20 Dec 2026). [method] null: not dealt yet. */
    data class Draft(val spread: Spread, val question: String = "", val method: Method? = null, val receipt: String = "", val cards: List<Tarot.Drawn> = emptyList(),
                     val notes: String = "", val saved: Boolean = false, val deck: String = TAROT)
    fun draftJson(d: Draft) = JSONObject().put("spread", toJson(d.spread)).put("source", d.spread.source).put("rite", d.spread.riteId ?: "").put("question", d.question)
        .put("method", d.method?.name ?: "").put("receipt", d.receipt).put("notes", d.notes).put("saved", d.saved).put("deck", d.deck)
        .put("cards", JSONArray(d.cards.map { JSONObject().put("card", it.card).put("rev", it.reversed) }))
    fun draftFrom(o: JSONObject): Draft { val s = fromJson(o.getJSONObject("spread")).copy(source = o.optString("source", "Your own"), riteId = o.optString("rite").ifBlank { null }, custom = o.getJSONObject("spread").getString("key").startsWith("my:"))
        val a = o.optJSONArray("cards") ?: JSONArray()
        return Draft(s, o.optString("question"), o.optString("method").ifBlank { null }?.let { runCatching { Method.valueOf(it) }.getOrNull() }, o.optString("receipt"),
            (0 until a.length()).map { val c = a.getJSONObject(it); Tarot.Drawn(c.getString("card"), c.getBoolean("rev")) }, o.optString("notes"), o.optBoolean("saved"), o.optString("deck", TAROT)) }

    class Store(ctx: android.content.Context, name: String = "tarot_spreads") {
        private val sp = ctx.getSharedPreferences(name, android.content.Context.MODE_PRIVATE)
        fun draft(): Draft? = sp.getString("draft", null)?.let { runCatching { draftFrom(JSONObject(it)) }.getOrNull() }
        fun saveDraft(d: Draft) = sp.edit().putString("draft", draftJson(d).toString()).apply()
        fun clearDraft() = sp.edit().remove("draft").apply()
        fun custom(): List<Spread> = sp.all.filterKeys { it.startsWith("spread:") }.values.mapNotNull { runCatching { fromJson(JSONObject(it as String)) }.getOrNull() }.sortedBy { it.name }
        fun saveCustom(s: Spread) = sp.edit().putString("spread:" + s.key, toJson(s).toString()).apply()
        fun removeCustom(key: String) = sp.edit().remove("spread:$key").apply()
        fun readings(): List<Reading> = sp.all.filterKeys { it.startsWith("reading:") }.values.mapNotNull { runCatching { readingFrom(JSONObject(it as String)) }.getOrNull() }.sortedByDescending { it.id }
        fun save(r: Reading) = sp.edit().putString("reading:${r.id}", readingJson(r).toString()).apply()
        fun remove(id: Long) = sp.edit().remove("reading:$id").apply()
    }

    // ── Your own decks (oracle or custom) ──────────────────────────────────────────────────────────────────────────────

    const val TAROT = "Tarot (Waite)"
    /** The same 78 cards under Crowley and Harris's Thoth titles (Adjustment, Lust, Art, Aeon, Universe; Princess/Prince/Queen/Knight; minor titles). */
    const val THOTH = "Thoth (Crowley–Harris)"
    data class Deck(val name: String, val cards: List<Pair<String, String>>, val reversals: Boolean = false)

    /** A deck from pasted text: one card a line, "Name — meaning" (an em dash, a colon or a tab separates them; the meaning is optional). */
    fun parseDeck(name: String, text: String, reversals: Boolean = false) = Deck(name.trim(), text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { l ->
        val m = Regex("\\s*(—|–| - |:|\t)\\s*").find(l); if (m == null) l to "" else l.substring(0, m.range.first).trim() to l.substring(m.range.last + 1).trim() }
        .filter { it.first.isNotEmpty() }.distinctBy { it.first }, reversals)

    fun deckJson(d: Deck) = JSONObject().put("name", d.name).put("rev", d.reversals).put("cards", JSONArray(d.cards.map { JSONObject().put("n", it.first).put("m", it.second) }))
    fun deckFrom(o: JSONObject) = Deck(o.getString("name"), (0 until o.getJSONArray("cards").length()).map { val c = o.getJSONArray("cards").getJSONObject(it); c.getString("n") to c.optString("m") }, o.optBoolean("rev"))

    class Decks(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("oracle_decks", android.content.Context.MODE_PRIVATE)
        fun all(): List<Deck> = sp.all.values.mapNotNull { runCatching { deckFrom(JSONObject(it as String)) }.getOrNull() }.sortedBy { it.name }
        fun save(d: Deck) = sp.edit().putString(d.name.lowercase(), deckJson(d).toString()).apply()
        fun remove(name: String) = sp.edit().remove(name.lowercase()).apply()
    }

    // ── Comparing readings ───────────────────────────────────────────────────────────────────────────────────────────

    private val SUITS = listOf("Wands", "Cups", "Swords", "Pentacles")
    fun suitOf(card: String): String = SUITS.firstOrNull { card.contains(it, true) } ?: if (card.contains("Coins", true) || card.contains("Disks", true)) "Pentacles" else "Major"

    data class Profile(val majors: Int, val suits: Map<String, Int>, val reversed: Int, val total: Int)
    fun profile(r: Reading) = Profile(r.cards.count { suitOf(it.card) == "Major" }, SUITS.associateWith { s -> r.cards.count { suitOf(it.card) == s } }, r.cards.count { it.reversed }, r.cards.size)

    // ── A reading at a glance: elemental dignity of every card and the tallies a reader makes by eye ──────────────

    data class CardDignity(val index: Int, val card: String, val dignity: String)
    data class Glance(val dignities: List<CardDignity>, val elements: Map<String, Int>, val majors: Int, val courts: Int, val reversed: Int,
                      val repeatedRanks: Map<String, Int>, val dominant: String?, val lacking: List<String>, val total: Int)
    val ELEMENT = mapOf("Wands" to "Fire", "Cups" to "Water", "Swords" to "Air", "Pentacles" to "Earth")
    private val COURTS = listOf("Page", "Knight", "Queen", "King", "Princess", "Prince")
    private val RANKS = listOf("Ace", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten") + COURTS

    /**
     * Elemental dignity of each card from the cards on either side in the order the spread lays them (Book T's rule, as the Opening of the
     * Key uses it: same suit strengthens, friendly suits support, Fire and Water or Air and Earth weaken). Trumps have no suit here, so they
     * are "neutral" and do not alter their neighbours; the first and last cards have one neighbour.
     */
    fun glance(cards: List<Tarot.Drawn>): Glance {
        val names = cards.map { it.card }
        val dig = names.mapIndexed { i, c -> CardDignity(i, c, if (suitOf(c) == "Major") "a trump: no suit, so not dignified by its neighbours"
            else OpeningKey.dignity(names.getOrNull(i - 1), c, names.getOrNull(i + 1))) }
        val el = ELEMENT.entries.associate { (s, e) -> e to names.count { suitOf(it) == s } }
        val ranks = names.mapNotNull { n -> RANKS.firstOrNull { n.startsWith("$it ") } }.groupingBy { it }.eachCount().filter { it.value >= 2 }
        val top = el.maxByOrNull { it.value }; val dominant = top?.takeIf { t -> t.value > 0 && el.values.count { it == t.value } == 1 }?.key
        return Glance(dig, el, names.count { suitOf(it) == "Major" }, names.count { n -> COURTS.any { n.startsWith("$it ") } }, cards.count { it.reversed },
            ranks, dominant, if (names.size >= 4) el.filter { it.value == 0 }.keys.toList() else emptyList(), names.size)
    }

    data class Comparison(val shared: List<String>, val onlyA: List<String>, val onlyB: List<String>, val a: Profile, val b: Profile)
    fun compare(a: Reading, b: Reading): Comparison { val ca = a.cards.map { it.card }; val cb = b.cards.map { it.card }
        return Comparison(ca.filter { it in cb }.distinct(), ca.filter { it !in cb }, cb.filter { it !in ca }, profile(a), profile(b)) }
}
