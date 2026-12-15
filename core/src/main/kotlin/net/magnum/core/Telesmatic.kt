package net.magnum.core

/**
 * The Golden Dawn telesmatic image of a Hebrew name, by the rule Zalewski sets out after Mathers (Talismans & Evocations of the Golden Dawn,
 * pp. 212-221; record SOL-0060, paraphrased): the figure is divided into as many parts as the name has letters, the head from the first
 * letter and the feet from the last, the rest in order; each part takes its letter's attribute and the King-scale colour of the letter's
 * path; the figure's sex follows the masculine or feminine letters that predominate (epicene letters "rather male" or "rather female"
 * count half); a name ending in EL takes wings and the symbols of Justice, a name ending in YAH is enthroned with flaming glory at its feet.
 * Body parts between head and feet are spread evenly over neck, shoulders, chest, hips and legs (the book's seven-letter example uses all seven).
 */
object Telesmatic {
    data class Letter(val name: String, val attribute: String?, val colour: String)
    data class Part(val letter: String, val body: String, val attribute: String, val colour: String)
    data class Image(val parts: List<Part>, val masculine: Double, val feminine: Double, val sex: String, val endings: List<String>)
    val BODY = listOf("head", "neck", "shoulders", "chest and heart", "hips and thighs", "legs", "feet")

    /** Body part of letter [i] of [n]. */
    fun body(i: Int, n: Int): String = when { n == 1 -> "the whole figure"; i == 0 -> BODY.first(); i == n - 1 -> BODY.last()
        else -> BODY[1 + ((i - 1) * 5) / (n - 2)] }

    fun build(name: List<String>, table: Map<String, Letter>): Image {
        var m = 0.0; var f = 0.0
        val parts = name.mapIndexed { i, l -> val t = table.getValue(l); val a = t.attribute
            if (a != null) { val s = a.lowercase()
                when { s.contains("rather male") -> m += 0.5; s.contains("rather female") -> f += 0.5
                    s.contains("feminine") -> f += 1.0; s.contains("masculine") || Regex("\\bmale\\b").containsMatchIn(s) -> m += 1.0 } }
            Part(l, body(i, name.size), a ?: "not in Mathers' table as printed", t.colour) }
        val sex = when { m > f -> "masculine"; f > m -> "feminine"; else -> "balanced: the book advises against mixing; choose by the nature of the name" }
        val ends = buildList {
            if (name.size >= 2 && name.takeLast(2) == listOf("Aleph", "Lamed")) add("ends in EL: give it wings and the symbols of Justice")
            if (name.size >= 2 && name.takeLast(2) == listOf("Yod", "Heh")) add("ends in YAH: enthrone it as a king or queen, with flaming glory at its feet") }
        return Image(parts, m, f, sex, ends)
    }
}
