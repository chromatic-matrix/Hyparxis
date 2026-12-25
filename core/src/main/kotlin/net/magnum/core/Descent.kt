package net.magnum.core

/**
 * The goddess's way down through seven gates and back, from Dalley, Myths from Mesopotamia, The Descent of Ishtar (pdf 177-185; the items pdf 179-182).
 * The mirror of the Hermetic ascent (Ascent.kt): there seven things are given up for good on the way up; here seven are taken on the way down and given back
 * on the way up, in the opposite order. The two come from different peoples and ages; the app sets them side by side and says so, and joins nothing.
 */
object Descent {
    data class Gate(val n: Int, val item: String, val where: String, val returnedAt: Int)
    const val SOURCE = "Dalley, Myths from Mesopotamia, The Descent of Ishtar"
    val GATES = listOf(Gate(1, "the great crown", "on her head", 7), Gate(2, "the rings", "in her ears", 6), Gate(3, "the beads", "around her neck", 5), Gate(4, "the toggle-pins", "at her breast", 4),
        Gate(5, "the girdle of birth-stones", "around her waist", 3), Gate(6, "the bangles", "on her wrists and ankles", 2), Gate(7, "the proud garment", "of her body", 1))
    /** The order on the way up: the last thing taken is the first given back. */
    val RETURN = GATES.sortedBy { it.returnedAt }
    val BELOW = "Below, Ereshkigal has Namtar loose sixty diseases upon her. On the earth all mating stops. Ea makes the beautiful Good-looks, who wins an oath from the queen below; she curses him, but has Ishtar sprinkled with the water of life and sent back through the doors."
    val RANSOM = "A ransom is owed for her. Her lover Dumuzi is washed, anointed and clothed in red, and his sister Belili mourns him, with the hope that on the day he comes up the dead may rise with him and smell the offering."
    val STATE = "The end is abrupt and three lines are missing. The older Sumerian telling, of Inanna, is about three times as long and fuller (pdf 177)."
    /** The doorkeepers as another poem of the same book names them; the two manuscripts differ. */
    val KEEPERS = listOf("Nedu" to "Nedu", "Kishar" to "Enkishar", "Endashurimma" to "Endashurimma", "Enuralla" to "Nerulla", "Endukuga" to "Nerubanda", "Endushuba" to "Endukuga", "Ennugigi" to "Ennugigi")
    const val KEEPERS_SOURCE = "Nergal and Ereshkigal, Dalley pdf 193 and 200: the Sultantepe tablet, then the tablet from Uruk"
}
