package net.magnum.core

/**
 * Where each card sits in the sky (Golden Dawn attributions, Liber 777 column XIV and Book T): trumps to a sign, planet or element;
 * the small cards Two to Ten to a decan; Kings, Queens and Knights to a 30° span (from the 21st degree of one sign, see ThothCourts);
 * Aces and Pages (Princesses) to an element only. With a chart this tells which of the owner's natal or transiting bodies a card touches.
 */
object TarotSky {
    private val SIGNS = net.magnum.core.SIGNS
    data class Sky(val card: String, val kind: String, val sign: String? = null, val planet: String? = null, val element: String? = null,
                   val from: Double? = null, val to: Double? = null) {
        fun contains(lon: Double): Boolean { val f = from ?: return false; val t = to ?: return false; val l = ((lon % 360) + 360) % 360
            return if (f <= t) l >= f && l < t else l >= f || l < t }
        val label: String get() {
            val f = from; val t = to
            if (f == null || t == null) return planet ?: sign ?: element ?: ""
            val span = ((t - f) % 360 + 360) % 360
            fun at(l: Double) = "${(l % 30).toInt()}° ${SIGNS[(((l % 360) + 360) % 360 / 30).toInt()]}"
            return if (span == 30.0 && f % 30 == 0.0) SIGNS[(f / 30).toInt()] else if (span <= 10.0) "${SIGNS[(f / 30).toInt()]} ${(f % 30).toInt()}°-${(f % 30 + span).toInt()}°" else "${at(f)} to ${at(t)}"
        }
    }

    private val TRUMPS = listOf("Fool" to "Air", "Magician" to "Mercury", "High Priestess" to "Moon", "Empress" to "Venus", "Emperor" to "Aries", "Hierophant" to "Taurus",
        "Lovers" to "Gemini", "Chariot" to "Cancer", "Strength" to "Leo", "Fortitude" to "Leo", "Lust" to "Leo", "Hermit" to "Virgo", "Wheel" to "Jupiter", "Fortune" to "Jupiter",
        "Justice" to "Libra", "Adjustment" to "Libra", "Hanged" to "Water", "Death" to "Scorpio", "Temperance" to "Sagittarius", "Art" to "Sagittarius", "Devil" to "Capricorn",
        "Tower" to "Mars", "Star" to "Aquarius", "Moon" to "Pisces", "Sun" to "Sun", "Judgement" to "Fire", "Judgment" to "Fire", "Aeon" to "Fire", "World" to "Saturn", "Universe" to "Saturn")
    private val PLANETS = setOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    private val SUIT_SIGNS = mapOf("Wands" to listOf("Aries", "Leo", "Sagittarius"), "Cups" to listOf("Cancer", "Scorpio", "Pisces"),
        "Swords" to listOf("Libra", "Aquarius", "Gemini"), "Pentacles" to listOf("Capricorn", "Taurus", "Virgo"))
    private val ELEMENT = mapOf("Wands" to "Fire", "Cups" to "Water", "Swords" to "Air", "Pentacles" to "Earth")
    private val NUMS = listOf("Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten")

    fun of(card: String): Sky? {
        val c = card.trim(); val suit = listOf("Wands", "Cups", "Swords", "Pentacles").firstOrNull { c.endsWith(it) } ?: if (c.endsWith("Disks") || c.endsWith("Coins")) "Pentacles" else null
        if (suit == null) {
            // "The Moon" must not match "Moon" as the High Priestess; the longest key that matches a whole word wins
            val hit = TRUMPS.filter { (k, _) -> Regex("\\b" + Regex.escape(k) + "\\b").containsMatchIn(c) }.maxByOrNull { it.first.length } ?: return null
            val v = if (c.contains("Priestess")) "Moon" else hit.second
            return when { v in PLANETS -> Sky(c, "trump", planet = v); v in SIGNS -> SIGNS.indexOf(v).let { Sky(c, "trump", sign = v, from = it * 30.0, to = it * 30.0 + 30) }; else -> Sky(c, "trump", element = v) }
        }
        val num = NUMS.indexOfFirst { c.startsWith("$it ") }
        if (num >= 0) { val sign = SUIT_SIGNS.getValue(suit)[num / 3]; val start = SIGNS.indexOf(sign) * 30.0 + (num % 3) * 10
            return Sky(c, "small card", sign = sign, element = ELEMENT[suit], from = start, to = start + 10) }
        val waite = c.replace("Disks", "Pentacles").replace("Coins", "Pentacles")
        ThothCourts.SPANS.firstOrNull { it.third == waite || it.second == c }?.let { (start, _, _) ->
            return Sky(c, "court card", sign = SIGNS[(start / 30).toInt()], element = ELEMENT[suit], from = start, to = (start + 30) % 360) }
        return Sky(c, if (c.startsWith("Ace")) "ace" else "page", element = ELEMENT[suit])
    }

    /** Bodies of a chart (name to longitude) that fall in the card's span, or, for a planet trump, that planet itself. */
    fun touches(sky: Sky, bodies: Map<String, Double>): List<String> = when {
        sky.planet != null -> bodies.keys.filter { it == sky.planet }
        sky.from != null -> bodies.filter { sky.contains(it.value) }.keys.toList()
        else -> emptyList()
    }
}
