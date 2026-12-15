package net.magnum.core

/**
 * The Knights, Queens and Princes each rule 30° of the zodiac, from the 21st degree of one sign to the 20th of the next
 * (Crowley, The Book of Thoth, Part Three and the table at pdf 283; the Golden Dawn Book T scheme). Princesses rule
 * quadrants of the heavens about the pole, not degrees, so they have no span here. Tropical longitude.
 */
object ThothCourts {
    /** (start longitude, Thoth title, Waite name), in zodiac order from 20° Aries. */
    val SPANS = listOf(
        Triple(20.0, "Prince of Disks", "King of Pentacles"), Triple(50.0, "Knight of Swords", "Knight of Swords"), Triple(80.0, "Queen of Cups", "Queen of Cups"),
        Triple(110.0, "Prince of Wands", "King of Wands"), Triple(140.0, "Knight of Disks", "Knight of Pentacles"), Triple(170.0, "Queen of Swords", "Queen of Swords"),
        Triple(200.0, "Prince of Cups", "King of Cups"), Triple(230.0, "Knight of Wands", "Knight of Wands"), Triple(260.0, "Queen of Disks", "Queen of Pentacles"),
        Triple(290.0, "Prince of Swords", "King of Swords"), Triple(320.0, "Knight of Cups", "Knight of Cups"), Triple(350.0, "Queen of Wands", "Queen of Wands"))

    /** The court card whose span contains the longitude: (Thoth title, Waite name). */
    fun forLongitude(lon: Double): Pair<String, String> { val l = ((lon - 20) % 360 + 360) % 360; val s = SPANS[(l / 30).toInt()]; return s.second to s.third }
}
