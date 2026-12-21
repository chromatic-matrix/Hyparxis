package net.magnum.suite

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure geometry for the Sacred plate composer: every figure is constructed here exactly (to double precision), with no
 * Android types, so the unit tests can check it. Angles in radians; y grows downward as on a screen, so "up" is -y.
 */
object PlateGeometry {
    data class P(val x: Double, val y: Double)
    val PHI = (1 + sqrt(5.0)) / 2

    /** The n points dividing a circle equally, the first at [startDeg] (default: straight up). */
    fun polygon(n: Int, cx: Double, cy: Double, r: Double, startDeg: Double = -90.0): List<P> {
        require(n >= 3) { "a polygon needs at least 3 points" }
        return List(n) { i -> val t = Math.toRadians(startDeg) + 2 * PI * i / n; P(cx + r * cos(t), cy + r * sin(t)) }
    }

    fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    /** {n/k} is a star polygon when 2 <= k < n/2 (k = 1 is the plain polygon; k and n - k are the same star). */
    fun starValid(n: Int, k: Int): Boolean = n >= 5 && k >= 2 && 2 * k < n

    /**
     * The closed loops of the star figure {n/k}: one loop when n and k share no factor (the heptagram {7/2}),
     * otherwise gcd(n, k) loops of n / gcd points each (the hexagram {6/2} is two triangles). Indices into [polygon].
     */
    fun starLoops(n: Int, k: Int): List<List<Int>> {
        require(starValid(n, k)) { "{$n/$k} is not a star polygon" }
        val g = gcd(n, k)
        return List(g) { s -> List(n / g) { j -> (s + j * k) % n } }
    }

    /** Vesica piscis: two circles of radius [r], each centre on the other's circumference, side by side about the middle. */
    fun vesicaCentres(cx: Double, cy: Double, r: Double): List<P> = listOf(P(cx - r / 2, cy), P(cx + r / 2, cy))

    /** Seed of life: one circle and six of the same radius centred on its circumference (7 circles). */
    fun seedCentres(cx: Double, cy: Double, r: Double): List<P> = listOf(P(cx, cy)) + polygon(6, cx, cy, r)

    /** Flower of life: the 19 circles of the hexagonal lattice (spacing r) whose centres lie within 2r of the middle. */
    fun flowerCentres(cx: Double, cy: Double, r: Double): List<P> {
        val out = mutableListOf<P>()
        for (a in -2..2) for (b in -2..2) {
            val x = r * (a + b / 2.0); val y = r * (b * sqrt(3.0) / 2)
            if (sqrt(x * x + y * y) <= 2 * r + 1e-9) out += P(cx + x, cy + y)
        }
        return out
    }

    /** Metatron's cube: the 13 centres of the fruit of life (middle, 6 at 2r, 6 at 4r) and the 78 lines joining every pair. */
    fun metatronCentres(cx: Double, cy: Double, r: Double): List<P> = listOf(P(cx, cy)) + polygon(6, cx, cy, 2 * r) + polygon(6, cx, cy, 4 * r)
    fun allPairs(n: Int): List<Pair<Int, Int>> = buildList { for (i in 0 until n) for (j in i + 1 until n) add(i to j) }

    /**
     * Nested pentagrams in the golden ratio: each pentagram's inner pentagon has circumradius R / phi^2, and the next
     * pentagram is drawn in that pentagon, turned by 36 degrees so its points meet the corners. Returns (radius, start angle).
     */
    fun pentagramSeries(r: Double, count: Int): List<Pair<Double, Double>> = List(count) { i -> r / Math.pow(PHI * PHI, i.toDouble()) to (-90.0 + 36.0 * (i % 2)) }

    /** Inner pentagon circumradius of a pentagram of circumradius R: R cos 72 / cos 36, which equals R / phi^2. */
    fun pentagramInner(r: Double): Double = r * cos(Math.toRadians(72.0)) / cos(Math.toRadians(36.0))

    /** Squaring the circle by area: the square with the same area as a circle of radius r has side r * sqrt(pi). */
    fun squareOfEqualArea(r: Double): Double = r * sqrt(PI)

    // ---------- magic squares ----------
    fun magicConstant(n: Int): Int = n * (n * n + 1) / 2

    /** True when every row, column and both diagonals have the same sum, n*(n^2+1)/2, and the numbers are 1..n^2 once each. */
    fun isMagic(g: List<List<Int>>): Boolean {
        val n = g.size; if (n < 3 || g.any { it.size != n }) return false
        val m = magicConstant(n)
        if (g.flatten().sorted() != (1..n * n).toList()) return false
        if (g.any { it.sum() != m }) return false
        if ((0 until n).any { c -> (0 until n).sumOf { g[it][c] } != m }) return false
        return (0 until n).sumOf { g[it][it] } == m && (0 until n).sumOf { g[it][n - 1 - it] } == m
    }

    /** Odd orders: de la Loubere's (Siamese) method, starting in the middle of the top row, moving up and right. */
    fun siamese(n: Int): List<List<Int>> {
        require(n % 2 == 1)
        val g = Array(n) { IntArray(n) }; var r = 0; var c = n / 2
        for (k in 1..n * n) {
            g[r][c] = k
            val nr = (r - 1 + n) % n; val nc = (c + 1) % n
            if (g[nr][nc] != 0) r = (r + 1) % n else { r = nr; c = nc }
        }
        return g.map { it.toList() }
    }

    /** Orders divisible by 4: fill 1..n^2 in order, then replace the cells on the diagonals of each 4x4 block by n^2 + 1 - value. */
    fun doublyEven(n: Int): List<List<Int>> {
        require(n % 4 == 0)
        return List(n) { i -> List(n) { j -> val v = i * n + j + 1; val a = i % 4; val b = j % 4; if (a == b || a + b == 3) n * n + 1 - v else v } }
    }

    /** Orders 4m+2 (here 6): Strachey's method, from four Siamese squares of order n/2 with columns exchanged. */
    fun singlyEven(n: Int): List<List<Int>> {
        require(n % 4 == 2 && n >= 6)
        val h = n / 2; val sub = siamese(h); val add = h * h; val k = (n - 2) / 4
        val g = Array(n) { IntArray(n) }
        for (i in 0 until h) for (j in 0 until h) {
            val v = sub[i][j]
            g[i][j] = v; g[i + h][j + h] = v + add; g[i][j + h] = v + 2 * add; g[i + h][j] = v + 3 * add
        }
        for (i in 0 until h) {
            val cols = mutableListOf<Int>()
            for (j in 0 until k) cols += j
            for (j in n - k + 1 until n) cols += j
            val swap = if (i == h / 2) cols.map { if (it < k) it + 1 else it } else cols
            for (j in swap) { val t = g[i][j]; g[i][j] = g[i + h][j]; g[i + h][j] = t }
        }
        return g.map { it.toList() }
    }

    fun constructSquare(n: Int): List<List<Int>> = when { n % 2 == 1 -> siamese(n); n % 4 == 0 -> doublyEven(n); else -> singlyEven(n) }

    /** The order of each planet's square in the classical sequence (Agrippa): Saturn 3 to the Moon 9. */
    val PLANET_ORDER = mapOf("Saturn" to 3, "Jupiter" to 4, "Mars" to 5, "Sun" to 6, "Venus" to 7, "Mercury" to 8, "Moon" to 9)

    // ---------- text along a ring ----------
    /**
     * The letter size that lets a line of text fill a ring without running into itself. [widthAtUnit] is the text's width
     * at size 1 (it scales linearly, letter spacing included), [circumference] the length of the ring's baseline,
     * [gapFrac] the part of the ring left empty where the text starts and ends. Returns null when the size needed is below [minSize].
     */
    fun ringFit(widthAtUnit: Double, circumference: Double, maxSize: Double, minSize: Double, gapFrac: Double = 0.04): Double? {
        if (widthAtUnit <= 0) return maxSize
        val s = minOf(maxSize, circumference * (1 - gapFrac) / widthAtUnit)
        return if (s + 1e-9 < minSize) null else s
    }

    /** How many whole words (widths at size 1, each with its following space) fit in [capacityAtUnit]; at least 1 so a ring is never empty. */
    fun wordsThatFit(wordWidths: List<Double>, capacityAtUnit: Double): Int {
        var total = 0.0; var n = 0
        for (w in wordWidths) { if (total + w > capacityAtUnit && n > 0) break; total += w; n++ }
        return n
    }
}

/** One inscription ring: none, a KJV verse ("kjv"), the Hebrew of a verse ("he"), or the words that did not fit the ring above ("cont"). */
data class PlateRing(val kind: String = "none", val psalm: Int = 23, val verse: Int = 1)

/**
 * Everything the composer's controls set, encoded as one short line so it can live in rememberSaveable and in the recent list.
 * Fields added later (micrography, seal, moment, print size, line-only, paper) are simply absent from older codes and decode to their defaults.
 */
data class PlateSpec(
    val portrait: Boolean = false, val frame: String = "rule", val armature: String = "star7_2", val centre: String = "void",
    val planet: String = "Sun", val colour: String = "void", val stroke: Float = 1f, val density: Int = 2, val small: Boolean = false,
    val rings: List<PlateRing> = listOf(PlateRing("kjv", 19, 1), PlateRing(), PlateRing()),
    /** Micrography: region ("none", "centre", "annulus", "figure", "border"), fill algorithm, the psalm laid in it (KJV, whole). */
    val micro: String = "none", val microAlgo: String = "rings", val microPsalm: Int = 23,
    /** Stated print width of the plate, and its unit ("in" or "cm"); the legibility guard and the PDF use it. */
    val printW: Float = 8f, val printUnit: String = "in",
    /** Only letters at or above the lab's 1.6 mm pass line (otherwise down to its 1.0 mm floor, with a warning). */
    val strict: Boolean = false,
    /** Kamea seal: "none", "latin" (typed name, Latin letters only) or "he" (a held Hebrew name, by key). */
    val sealMode: String = "none", val sealLatin: String = "", val sealKey: String = "",
    /** The moment the plate is set for, epoch seconds; 0 = not set. */
    val moment: Long = 0L,
    /** Colouring-page variant: black line on white, no fills. */
    val lineOnly: Boolean = false,
    /** Paper for the tiled PDF: "a4" or "letter". */
    val paper: String = "a4",
) {
    fun encode(): String = listOf("p=" + (if (portrait) 1 else 0), "f=$frame", "a=$armature", "c=$centre", "pl=$planet", "cw=$colour", "s=$stroke", "d=$density",
        "sm=" + (if (small) 1 else 0)).joinToString(";") + rings.mapIndexed { i, r -> ";r$i=${r.kind},${r.psalm},${r.verse}" }.joinToString("") +
        ";mr=$micro;ma=$microAlgo;mp=$microPsalm;pw=$printW;pu=$printUnit;st=" + (if (strict) 1 else 0) +
        ";sn=$sealMode;sl=${cleanLatin(sealLatin)};sk=$sealKey;mo=$moment;lo=" + (if (lineOnly) 1 else 0) + ";pp=$paper"

    /** The stated print width in millimetres. */
    val printWidthMm: Double get() = printW * (if (printUnit == "cm") 10.0 else 25.4)

    companion object {
        val FRAMES = listOf("rule" to "Double rule", "knot" to "Knot corners", "serpent" to "Serpent ring")
        val CENTRES = listOf("void" to "Black void", "kamea" to "Planetary square", "medallion" to "Geometric medallion")
        val COLOURS = listOf("void" to "Gold on void", "lapis" to "Gold on lapis", "parchment" to "Ink on parchment")
        val PLANETS = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
        /** Armatures: id to label. "divN" = circle divided in N; "starN_K" = star polygon {N/K}. */
        val ARMATURES: List<Pair<String, String>> = (3..12).map { "div$it" to "Circle in $it" } + listOf(
            "star6_2" to "Hexagram {6/2}", "star7_2" to "Heptagram {7/2}", "star7_3" to "Heptagram {7/3}", "star8_3" to "Octagram {8/3}",
            "star8_2" to "Octagram {8/2}", "star9_2" to "Enneagram {9/2}", "star9_4" to "Enneagram {9/4}", "star10_3" to "Decagram {10/3}",
            "star12_5" to "Dodecagram {12/5}", "vesica" to "Vesica piscis", "seed" to "Seed of life", "flower" to "Flower of life",
            "metatron" to "Metatron's cube", "pentagrams" to "Golden pentagram series", "squared" to "Squared circle")
        val RING_KINDS = listOf("none" to "Empty", "kjv" to "Psalm verse (English, KJV)", "he" to "Psalm verse (Hebrew)", "cont" to "Continue the ring above")
        val MICRO_REGIONS = listOf("none" to "No micrography", "centre" to "Centre disc", "annulus" to "Band round the figure", "figure" to "Inside the figure", "border" to "Border band")
        val MICRO_ALGOS = listOf("rings" to "Concentric rings", "spiral" to "Archimedean spiral", "scan" to "Lines clipped to the shape", "spokes" to "Radial spokes")
        val SEAL_MODES = listOf("none" to "No seal", "he" to "A Hebrew name the app holds", "latin" to "A name typed in Latin letters")
        val PAPERS = listOf("a4" to "A4", "letter" to "US Letter")
        /** Largest plate the tiled PDF accepts, in inches. */
        const val MAX_PRINT_IN = 108.0

        /** A typed name keeps Latin letters and single spaces only (so it can never break the code), at most 40 characters. */
        fun cleanLatin(s: String): String = s.filter { it in 'A'..'Z' || it in 'a'..'z' || it == ' ' }.replace(Regex(" +"), " ").take(40)

        /** Print width bounded to 1 cm .. 108 in. */
        fun clampPrint(w: Float, unit: String): Float = if (unit == "cm") w.coerceIn(1f, (MAX_PRINT_IN * 2.54).toFloat()) else w.coerceIn(0.5f, MAX_PRINT_IN.toFloat())

        fun decode(s: String): PlateSpec {
            val m = s.split(";").mapNotNull { kv -> kv.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
            val d = PlateSpec()
            fun ring(i: Int): PlateRing = m["r$i"]?.split(",")?.takeIf { it.size == 3 }?.let { p ->
                PlateRing(p[0].takeIf { k -> RING_KINDS.any { it.first == k } } ?: "none", p[1].toIntOrNull()?.coerceIn(1, 150) ?: 23, p[2].toIntOrNull()?.coerceAtLeast(1) ?: 1) } ?: d.rings[i]
            val unit = m["pu"]?.takeIf { it == "in" || it == "cm" } ?: d.printUnit
            return PlateSpec(
                portrait = m["p"] == "1",
                frame = m["f"]?.takeIf { k -> FRAMES.any { it.first == k } } ?: d.frame,
                armature = m["a"]?.takeIf { k -> ARMATURES.any { it.first == k } } ?: d.armature,
                centre = m["c"]?.takeIf { k -> CENTRES.any { it.first == k } } ?: d.centre,
                planet = m["pl"]?.takeIf { it in PLANETS } ?: d.planet,
                colour = m["cw"]?.takeIf { k -> COLOURS.any { it.first == k } } ?: d.colour,
                stroke = m["s"]?.toFloatOrNull()?.coerceIn(0.4f, 3f) ?: d.stroke,
                density = m["d"]?.toIntOrNull()?.coerceIn(0, 6) ?: d.density,
                small = m["sm"] == "1",
                rings = List(3) { ring(it) },
                micro = m["mr"]?.takeIf { k -> MICRO_REGIONS.any { it.first == k } } ?: d.micro,
                microAlgo = m["ma"]?.takeIf { k -> MICRO_ALGOS.any { it.first == k } } ?: d.microAlgo,
                microPsalm = m["mp"]?.toIntOrNull()?.coerceIn(1, 150) ?: d.microPsalm,
                printW = m["pw"]?.toFloatOrNull()?.let { clampPrint(it, unit) } ?: d.printW,
                printUnit = unit,
                strict = m["st"] == "1",
                sealMode = m["sn"]?.takeIf { k -> SEAL_MODES.any { it.first == k } } ?: d.sealMode,
                sealLatin = m["sl"]?.let { cleanLatin(it) } ?: d.sealLatin,
                sealKey = m["sk"]?.filter { it.isLetterOrDigit() || it == '_' || it == '-' }?.take(40) ?: d.sealKey,
                moment = m["mo"]?.toLongOrNull()?.coerceAtLeast(0L) ?: d.moment,
                lineOnly = m["lo"] == "1",
                paper = m["pp"]?.takeIf { k -> PAPERS.any { it.first == k } } ?: d.paper)
        }
    }
}
