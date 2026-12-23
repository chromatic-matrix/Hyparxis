package net.magnum.core

import android.content.Context
import org.json.JSONObject
import kotlin.math.floor

/**
 * The oracle decks (tools/flow/gen_oracle.py -> oracle.json). Every line on a card is a row of a table mined from the owner's books, kept with its
 * source; where two traditions place a thing differently the card carries both. Eight decks: the Deck of All Keys (72 Gates of five degrees, 7 Planets,
 * 5 Elements, 10 Spheres: the app's own arrangement of sourced lines), the Seventy-two Names, the Thirty-six Faces, the Twenty-eight Mansions, the
 * Tree of Life and the Sixteen Figures. The spreads are the app's own layouts and say so.
 */
object Oracle {
    data class Field(val name: String, val value: String, val source: String)
    data class Card(val id: String, val deck: String, val n: Int, val title: String, val sub: String, val fields: List<Field>, val scene: String, val below: String) {
        /** The code the painting prompts use (K01, N12 ...), which is also how a painted card is found in a pack. */
        val code get() = "${CODE[deck]}%02d".format(n)
        fun field(name: String) = fields.firstOrNull { it.name == name }?.value.orEmpty()
    }
    class Decks(val titles: LinkedHashMap<String, String>, val cards: List<Card>) { private val by = cards.groupBy { it.deck }; fun of(deck: String) = by[deck].orEmpty(); fun card(id: String) = cards.firstOrNull { it.id == id } }
    val CODE = mapOf("keys" to "K", "names" to "N", "faces" to "F", "mansions" to "M", "tree" to "T", "figures" to "G", "stones" to "S", "runes" to "R")
    val SHORT = mapOf("keys" to "All Keys", "names" to "Names", "faces" to "Faces", "mansions" to "Mansions", "tree" to "Tree", "figures" to "Figures", "stones" to "Stones", "runes" to "Runes")
    val ORDER = listOf("keys", "names", "faces", "mansions", "tree", "figures", "stones", "runes")
    val ABOUT = mapOf(
        "keys" to "One deck that stacks every system on the ground they share: 72 Gates of five degrees each, with the face, small card, both angels, spirit, mansion, figure, letter, colours, gods, beast, plant, stone and perfume of that place; then the 7 Planets, the 5 Elements and the 10 Spheres. The arrangement is the app's own; every line is from a book.",
        "names" to "The 72 angels of the Name with the spirit Rudd sets under each. Skinner's tables A24, A25 and M15.",
        "faces" to "The 36 decans: Picatrix, Agrippa and Liber Hermetis side by side.",
        "mansions" to "The 28 stations of the Moon: Picatrix and Jackson.",
        "tree" to "The ten Spheres and twenty-two Paths, from 777.",
        "figures" to "The sixteen figures of geomancy, from Greer.",
        "stones" to "Every stone of Cunningham's encyclopedia with its energy, planet, element, powers and uses.",
        "runes" to "The twenty-five runes as Blum gives them, upright and reversed. His order and the blank rune are his own, not the old rune row's.")
    data class Spread(val name: String, val places: List<Pair<String, String>>)
    val SPREADS = listOf(
        Spread("One key", listOf("The key" to "the one thing to hold today")),
        Spread("Three", listOf("Behind" to "what has led here", "Here" to "what stands before you", "Ahead" to "what to do")),
        Spread("Four elements", listOf("Fire" to "will and drive", "Water" to "heart and feeling", "Air" to "mind and word", "Earth" to "body and means")),
        Spread("Seven lamps", listOf("Saturn" to "the limit and the duty", "Jupiter" to "the growth offered", "Mars" to "the struggle", "Sun" to "the self at the centre", "Venus" to "the desire", "Mercury" to "the word and the way", "Moon" to "what changes")))

    @Volatile private var kept: Decks? = null
    fun load(ctx: Context): Decks = kept ?: parse(ctx.assets.open("oracle.json").bufferedReader().use { it.readText() }).also { kept = it }
    fun parse(json: String): Decks { val o = JSONObject(json); val d = o.getJSONObject("decks"); val t = LinkedHashMap<String, String>(); ORDER.forEach { if (d.has(it)) t[it] = d.getString(it) }
        val a = o.getJSONArray("cards"); val cards = (0 until a.length()).map { i -> val c = a.getJSONObject(i); val f = c.getJSONArray("fields")
            Card(c.getString("id"), c.getString("deck"), c.getInt("n"), c.getString("title"), c.optString("sub"), (0 until f.length()).map { j -> f.getJSONArray(j).let { Field(it.getString(0), it.getString(1), it.optString(2)) } }, c.optString("scene"), c.optString("below")) }
        return Decks(t, cards) }

    /** [count] different cards, by the phone's secure random source (or [rnd] in a test). */
    fun draw(cards: List<Card>, count: Int, rnd: java.util.Random = java.security.SecureRandom()): List<Card> { val pool = cards.toMutableList(); return List(minOf(count, pool.size)) { pool.removeAt(rnd.nextInt(pool.size)) } }

    private fun n(x: Double) = ((x % 360) + 360) % 360
    /** The card of a deck that holds a tropical longitude; null for decks that are not laid round the zodiac. The Names follow Skinner's table from 0° Aries. */
    fun at(decks: Decks, deck: String, lon: Double): Card? { val l = n(lon); val i = when (deck) { "keys", "names" -> floor(l / 5).toInt() + 1; "faces" -> floor(l / 10).toInt() + 1; "mansions" -> floor(l / (360.0 / 28)).toInt() + 1; else -> return null }
        return decks.of(deck).firstOrNull { it.n == i } }
    /** What a card says, as plain lines with sources, for a reader. */
    fun text(c: Card, most: Int = 40) = buildString { append("${c.title}" + (if (c.sub.isNotBlank()) " (${c.sub})" else "") + "\n"); c.fields.take(most).forEach { append("  ${it.name}: ${it.value}" + (if (it.source.isNotBlank()) " [${it.source}]" else "") + "\n") } }
}
