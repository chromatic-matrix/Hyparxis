package net.magnum.core

/**
 * The soul's way up through the seven zones, as the owner's books give it. Nothing is merged: each source keeps its own list.
 *  - The Way of Hermes (Salaman and others), Corpus Hermeticum 1.24-26, pp. 22-23: seven things given up, in order. The book names NO planets.
 *  - Denzey Lewis, Cosmology and Fate, pdf 129: her reading of the same passage by planet (six planets; Saturn is not in her list),
 *    and the lists of Servius and of a Hermetic fragment in Stobaeus, which differ.
 * Owner, 24 Dec 2026: Saturn may stand on the seventh gate, "marked as the app's own inference". Later the same day Campion's history was read: it prints
 * Saturn with falsehood at the seventh sphere (pdf 209), so the gate now cites that book instead.
 */
object Ascent {
    data class Gate(val n: Int, val givenUp: String, val planet: String, val planetBy: String)
    const val SOURCE = "The Way of Hermes, Corpus Hermeticum 1.24-26, pp. 22-23"
    const val LEWIS = "Denzey Lewis, Cosmology and Fate, pdf 129"
    /** Found 24 Dec 2026: Campion prints the whole sequence with its planets, Saturn included, so the seventh gate no longer rests on the app's inference. */
    const val CAMPION = "Campion, A History of Western Astrology I, pdf 209, who gives the seven in order with their planets"
    const val INFERRED = CAMPION
    val BEFORE = "At the death of the body: the body is given over to change and its form is seen no more; the habitual character is surrendered to the divine power; the senses return to their sources; emotion and desire go back to mechanical nature (p. 22)."
    val GATES = listOf(
        Gate(1, "the activity of growth and diminution", "Moon", LEWIS), Gate(2, "the means of evil, trickery", "Mercury", LEWIS), Gate(3, "covetous deceit", "Venus", LEWIS),
        Gate(4, "the eminence that belongs to a ruler", "Sun", LEWIS), Gate(5, "impious daring and reckless audacity", "Mars", LEWIS), Gate(6, "evil impulses for wealth", "Jupiter", LEWIS),
        Gate(7, "falsehood which waits in ambush", "Saturn", INFERRED))
    val AFTER = listOf("The eighth: the soul enters with its own power and sings praises with those who are there (p. 23).",
        "Above the eighth: it ascends to the Father, surrenders to the powers, becomes a power, and merges in God (p. 23).")
    /** Other ancient lists of what each planet gives the descending soul, as Denzey Lewis reports them (pdf 129). They do not agree, and are shown apart. */
    val OTHER = listOf(
        "Servius on Aeneid 6.714" to listOf("Saturn" to "sloth", "Mars" to "wrath", "Venus" to "lust", "Mercury" to "yearning for money", "Jupiter" to "desire to rule"),
        "Servius on Aeneid 11.51" to listOf("Sun" to "soul", "Moon" to "body", "Mars" to "blood", "Mercury" to "inventiveness", "Jupiter" to "desire for honours", "Venus" to "passions", "Saturn" to "tears"),
        "Hermetic fragment in Stobaeus, On Fate" to listOf("Saturn" to "tears", "Jupiter" to "birth", "Mercury" to "speech", "Mars" to "anger", "Moon" to "sleep", "Venus" to "desire", "Sun" to "laughter"))
    /** The grades of the Mithraic mysteries and their planets, as Campion gives them (pdf 279). A different ladder from a different cult: shown beside, never merged. */
    val MITHRAIC = listOf("Corax, the Raven" to "Mercury", "Nymphus, the Bridegroom" to "Venus", "Miles, the Soldier" to "Mars", "Leo, the Lion" to "Jupiter", "Perses, the Persian" to "Moon", "Heliodromus, the Sun-runner" to "Sun", "Pater, the Father" to "Saturn")
    const val MITHRAIC_SOURCE = "Campion, A History of Western Astrology I, pdf 279 (he notes that Jerome's list of the grades reads differently)"
    const val CAUTION = "The same book notes a disagreement inside the text: an eighth zone above seven here (p. 23), but eight spheres around the Sun in treatise 16 (p. 81)."
}
