package net.magnum.core

/**
 * Golden Dawn elemental pentagrams, from Regardie, The Golden Dawn (your copy, pp. 493-495):
 * points as drawn in "Attributions of the Pentagram" (p. 493, as you face it): Spirit top, Air upper left, Water upper right,
 * Earth lower left, Fire lower right. Rule (p. 495): invoke towards, and banish from, the point of the element.
 * Fire and Earth invoking begin from Spirit (p. 495, p. 494); Air invoking begins from Water, Water invoking from Air (p. 495);
 * banishing reverses the current. The two Spirit pentagrams: plate on p. 494 and the text on p. 493, "the currents leading from fire to air
 * and from earth to water are those of spirit ... In closing, these currents are reversed" (checked against the page image 14 Dec 2026).
 */
object Pentagram {
    val POINTS = listOf("Spirit", "Air", "Water", "Earth", "Fire")
    /** Screen positions on a unit circle-ish layout, (x, y) with y downwards, as you face the figure. */
    val XY = mapOf("Spirit" to (0.0 to -1.0), "Water" to (0.951 to -0.309), "Fire" to (0.588 to 0.809), "Earth" to (-0.588 to 0.809), "Air" to (-0.951 to -0.309))
    /** The star's edges: a point joins the two points not beside it. */
    val ORDER = listOf("Spirit", "Earth", "Water", "Air", "Fire")   // walking the star from Spirit along its lines
    private fun cycleFrom(start: String, next: String): List<String> {
        val i = ORDER.indexOf(start); val fwd = ORDER[(i + 1) % 5] == next
        return (0..5).map { k -> ORDER[((if (fwd) i + k else i - k) % 5 + 5) % 5] }
    }
    /** The six points visited (first = start, last = start again, closing the angle). */
    fun path(element: String, invoking: Boolean): List<String> {
        val inv = when (element) {
            "Earth" -> cycleFrom("Spirit", "Earth")
            "Fire" -> cycleFrom("Spirit", "Fire")
            "Air" -> cycleFrom("Water", "Air")
            "Water" -> cycleFrom("Air", "Water")
            else -> error("Only the four elemental pentagrams are defined")
        }
        // banishing: start at the element's point and run back along the invoking stroke, continuing round the star
        return if (invoking) inv else cycleFrom(inv[1], inv[0])
    }
    /**
     * The Spirit pentagrams (plate p. 494). Active (equilibration of the active elements; the plate names Exarp and Bitom, and writes
     * Eheieh in the centre) runs from Fire to Air; passive (Hcoma and Nanta; Agla in the centre) runs from Earth to Water. Closing reverses.
     */
    fun spirit(active: Boolean, invoking: Boolean): List<String> = when {
        active && invoking -> cycleFrom("Fire", "Air"); active -> cycleFrom("Air", "Fire")
        invoking -> cycleFrom("Earth", "Water"); else -> cycleFrom("Water", "Earth")
    }
    /** Which Spirit pentagram goes before an element's own in the supreme ritual: active for Air and Fire, passive for Water and Earth (the tablet names on the plate). */
    fun spiritIsActive(element: String) = element == "Air" || element == "Fire"
    val SPIRIT_NAME = mapOf(true to "אהיה", false to "אגלא")
}
