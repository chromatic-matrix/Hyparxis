package net.magnum.core

/** The Names of the present hour after Swart, Immediate Magic Part 2 (pdf 280-294): the turned Names of each hour, the angel, and the six-letter Name that rules each quarter of a day through the week. Counted from sunset on Saturday. */
object BannerHours {
    private const val NAME42 = "אבגיתצקרעשטננגדיכשבטרצתגחקבטנעיגלפזקשקוצית"
    /** All 168 letters: each letter of the Forty-two Letter Name set inside YHV. */
    val WEEK: String = NAME42.map { "י${it}הו" }.joinToString("")
    val YHVH = listOf("יהוה", "יההו", "יוהה", "הוהי", "הויה", "ההיו", "והיה", "וההי", "ויהה", "היהו", "היוה", "ההוי")
    val EHYEH = listOf("אהיה", "אההי", "איהה", "היהא", "היאה", "ההאי", "יהאה", "יההא", "יאהה", "האהי", "האיה", "ההיא")
    val ADONAI = listOf("אדני" to "אדינ", "אנדי" to "אניד", "אינד" to "אידנ", "דניא" to "דנאי", "דינא" to "דיאנ", "דאינ" to "דאני", "ניאד" to "נידא", "נאיד" to "נאדי", "נדאי" to "נדיא", "יאדנ" to "יאנד", "ידאנ" to "ידנא", "ינדא" to "ינאד")
    val ANGEL = mapOf("Saturn" to ("Kaftzi'el" to "קפציאל"), "Jupiter" to ("Tzadki'el" to "צדקיאל"), "Mars" to ("Sama'el" to "סמאל"), "Sun" to ("Micha'el" to "מיכאל"), "Venus" to ("Ani'el" to "עניאל"), "Mercury" to ("Rafa'el" to "רפאל"), "Moon" to ("Gavri'el" to "גבריאל"))
    private val CHALDEAN = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
    data class Now(val planet: String, val angel: Pair<String, String>, val names: Pair<String, String>, val quarter: Int, val quarterName: String)
    /** [day] 1 Sunday to 7 Saturday, each beginning at the sunset before; [night] and [hour] 1 to 12 within it. */
    fun at(day: Int, night: Boolean, hour: Int): Now { val n = (day - 1) * 24 + (if (night) 0 else 12) + hour - 1; val p = CHALDEAN[(5 + n) % 7]; val q = n / 6
        return Now(p, ANGEL.getValue(p), if (night) ADONAI[hour - 1] else YHVH[hour - 1] to EHYEH[hour - 1], q + 1, WEEK.substring(q * 6, q * 6 + 6)) }
    /** The fourteen letters of a sign, 0 Aries to 11 Pisces. */
    fun signLetters(sign: Int) = WEEK.substring(sign * 14, sign * 14 + 14)
}
