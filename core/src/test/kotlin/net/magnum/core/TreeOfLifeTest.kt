package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class TreeOfLifeTest {
    @Test fun twentyTwoPathsTenSephirothDaath() {
        assertEquals(22, TreeOfLife.PATHS.size); assertEquals((11..32).toList(), TreeOfLife.PATHS.keys.sorted())
        assertEquals(11, TreeOfLife.POS.size); assertEquals(22, (11..32).map { TreeOfLife.letter(it) }.toSet().size)
        assertTrue(TreeOfLife.PATHS.values.none { it.first == 0 || it.second == 0 })   // Daath is not a terminus of any of the 22 paths
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), TreeOfLife.PATHS.values.flatMap { listOf(it.first, it.second) }.distinct().sorted())
    }
    /** The seven connections Greer states in the text agree with the diagram. */
    @Test fun agreesWithGreer() {
        val stated = mapOf(32 to setOf(10, 9), 22 to setOf(5, 6), 20 to setOf(4, 6), 19 to setOf(5, 4), 17 to setOf(6, 3), 18 to setOf(5, 3), 11 to setOf(1, 2))
        for ((n, ends) in stated) { val p = TreeOfLife.PATHS.getValue(n); assertEquals("path $n", ends, setOf(p.first, p.second)) }
    }
    @Test fun everyGreerColourIsReadable() {
        val all = listOf(
        "Blue",
        "Deep blue-green",
        "Deep vivid blue",
        "Emerald green",
        "Green",
        "Pale green",
        "Venetian red",
        "Yellow",
        "amber",
        "amber, rayed with red",
        "as Briah, but flecked with gold",
        "black",
        "black rayed with yellow",
        "black, rayed with blue",
        "blue",
        "blue-black",
        "bluish emerald green",
        "bluish mauve",
        "bright blue, rayed with yellow",
        "bright pale yellow",
        "bright red, rayed with azure and emerald",
        "bright rose or cerise, rayed with pale green",
        "bright scarlet",
        "bright yellow-green",
        "brilliant flame red",
        "brilliant white",
        "brownish-gray stone",
        "buff, flecked with silver-white",
        "citrine, flecked with azure",
        "citrine, olive, russet, and black",
        "clear rose pink",
        "clear yellow",
        "cold dark grey, nearing black",
        "cold pale blue",
        "color of new yellow leather",
        "crimson",
        "dark brown",
        "dark greenish brown",
        "deep azure, flecked with yellow",
        "deep blue",
        "deep indigo",
        "deep olive green",
        "deep purple",
        "deep violet",
        "deep warm olive",
        "dull brown",
        "emerald",
        "emerald green",
        "emerald green, flecked with gold",
        "glowing red",
        "glowing scarlet orange",
        "golden amber",
        "golden yellow",
        "gray",
        "gray, flecked with gold",
        "gray, flecked with pink",
        "greenish blue",
        "greenish grey",
        "indigo",
        "indigo, flecked with violet",
        "iridescent pearl gray",
        "lavender",
        "lemon yellow",
        "livid indigo-brown, like a beetle’s shell",
        "magenta",
        "maroon",
        "olive, flecked with gold",
        "orange",
        "pale mauve",
        "pale silver-gray",
        "pale spring green",
        "pale translucent pinkish-brown",
        "plum",
        "pure brilliance",
        "pure soft blue",
        "pure violet",
        "purple",
        "red",
        "red, flecked with black",
        "red-orange",
        "reddish grey, tinged with mauve",
        "reddish russet",
        "reddish yellow",
        "rich amber",
        "rich bright russet",
        "rich brown",
        "rich purple",
        "rich salmon-pink",
        "scarlet",
        "scarlet, flecked with gold",
        "sea green",
        "silver",
        "silver, rayed with sky blue",
        "sky blue",
        "slate grey",
        "vermilion",
        "vermilion, flecked with crimson and emerald",
        "very dark brown",
        "very dark purple",
        "violet",
        "violet purple",
        "white, flecked with gold",
        "white, flecked with purple",
        "white, flecked with red, blue and yellow",
        "white, tinged with purple",
        "yellow",
        "yellowish brown, flecked with white",
        "yellowish green")
        val unknown = all.filter { !it.startsWith("as Briah") && !TreeOfLife.swatch(it).exact }
        assertTrue(unknown.toString(), unknown.isEmpty())
        val q = TreeOfLife.swatch("citrine, olive, russet, and black"); assertEquals(TreeOfLife.Pattern.QUARTERED, q.pattern); assertEquals(4, q.colors.size)
        assertEquals(TreeOfLife.Pattern.FLECKED, TreeOfLife.swatch("white, flecked with gold").pattern)
        assertEquals(TreeOfLife.Pattern.RAYED, TreeOfLife.swatch("amber, rayed with red").pattern)
        assertEquals(TreeOfLife.swatch("Blue").colors[0], TreeOfLife.swatch("as Briah, but flecked with gold", "Blue").colors[0])
        assertEquals(TreeOfLife.Pattern.BANDS, TreeOfLife.swatch("The 7 prismatic colours, the violet being outside").pattern)
    }
}
