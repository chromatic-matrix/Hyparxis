package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * The geomancy workbench after John Michael Greer, Earth Divination, Earth Magic (Llewellyn 1999; record ARCHIVE-BOOK-DIV-0011, in
 * copyright: the record's restatements, names and numbers exact). The chart arithmetic is [Geomancy] (the same addition and the same
 * Mothers-to-Judge order the record gives, PDF pp. 76-81); this file adds the reader: Judge check, Way of the Points, the house
 * relationships, the record's further rules, the Pietro de Abano appendix rules, and the data of assets/geomancy_earth.json
 * (tools/gen_geomancy_earth.py). Every reading line names its rule and page. Pages are PDF pages of the owner's copy (printed = PDF - 9).
 *
 * Favourable and unfavourable: the book prints no such list. The class used here is the record reader's reading of the book's words
 * (F, U, N, M; * = depends on the question) and every line that leans on it says so.
 */
object EarthGeomancy {
    /** The sixteen figures as the record gives them (Fire, Air, Water, Earth lines; 1 = one point, 2 = two), in the book's chapter-2 order. */
    val ROWS: Map<String, List<Int>> = linkedMapOf(
        "Puer" to listOf(1, 1, 2, 1), "Amissio" to listOf(1, 2, 1, 2), "Albus" to listOf(2, 2, 1, 2), "Populus" to listOf(2, 2, 2, 2),
        "Fortuna Major" to listOf(2, 2, 1, 1), "Conjunctio" to listOf(2, 1, 1, 2), "Puella" to listOf(1, 2, 1, 1), "Rubeus" to listOf(2, 1, 2, 2),
        "Acquisitio" to listOf(2, 1, 2, 1), "Carcer" to listOf(1, 2, 2, 1), "Tristitia" to listOf(2, 2, 2, 1), "Laetitia" to listOf(1, 2, 2, 2),
        "Cauda Draconis" to listOf(1, 1, 1, 2), "Caput Draconis" to listOf(2, 1, 1, 1), "Fortuna Minor" to listOf(1, 1, 2, 2), "Via" to listOf(1, 1, 1, 1))
    fun nameOf(f: List<Int>): String = ROWS.entries.firstOrNull { it.value == f }?.key ?: "?"

    // ---------- data (assets/geomancy_earth.json) ----------
    data class Fig(val n: Int, val name: String, val english: String, val rows: List<Int>, val quality: String, val planet: String, val sign: String,
                   val outer: String, val inner: String, val keyword: String, val meaning: String, val image: String, val colors: Map<String, String>,
                   val houseFavText: String, val houseUnfavText: String, val houseStrText: String, val fav: Set<Int>, val unfav: Set<Int>, val str: Set<Int>,
                   val bookWords: String, val cls: String, val clsNote: String, val commentary: String, val pages: String, val opposite: String,
                   val compare: List<Compare>, val recordDisagreements: List<String>, val recordSafety: List<String>) {
        val good: Boolean get() = cls.startsWith("F")
        val evil: Boolean get() = cls.startsWith("U")
        val stable: Boolean get() = quality.equals("stable", true)
    }
    data class Value(val who: String, val key: String, val value: String, val page: String, val polarity: String)
    data class Compare(val field: String, val values: List<Value>, val differs: Boolean)
    data class Other(val book: String, val work: String, val author: String, val key: String, val value: String, val page: String, val polarity: String, val talisman: Boolean)
    data class House(val n: Int, val greer: String, val greerPage: String, val pietro: String, val pietroPage: String)
    data class Rule(val name: String, val procedure: String, val example: String, val page: String)
    data class Sigil(val figure: String, val form: Int, val diagram: String, val description: String, val page: String)
    data class Element(val element: String, val direction: String, val colour: String, val godName: String, val pronunciation: String, val figures: List<String>,
                       val disposal: String, val pages: String)
    data class Rite(val name: String, val pages: String, val purpose: String, val timing: String, val materials: String, val steps: List<String>, val cautions: List<String>)
    data class Practice(val name: String, val type: String, val steps: List<String>, val duration: String, val page: String)
    data class Data(val title: String, val author: String, val pageNote: String, val rights: String, val figs: List<Fig>, val houses: List<House>,
                    val triplicities: List<Pair<String, String>>, val rules: List<Rule>, val sigils: List<Sigil>, val spiritSigils: List<List<String>>,
                    val elements: List<Element>, val rites: List<Rite>, val sigilChoice: List<String>, val sigilChoicePages: String, val practices: List<Practice>,
                    val courseTiming: List<Pair<String, String>>, val safety: List<String>, val disagreements: List<String>, val openQuestions: List<String>,
                    val others: Map<String, List<Other>>, val exaltation: Map<String, Int>, val exaltationPage: String, val derivedNote: String) {
        val byName: Map<String, Fig> = figs.associateBy { it.name }
        fun fig(f: List<Int>): Fig? = byName[nameOf(f)]
        fun page(rulePrefix: String): String = rules.firstOrNull { it.name.startsWith(rulePrefix) }?.page ?: ""
    }

    private fun strs(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }
    private fun ints(a: JSONArray?): List<Int> = if (a == null) emptyList() else (0 until a.length()).map { a.optInt(it) }
    private fun objs(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }

    /** Parses the asset; null when the file says the record was missing. */
    fun parse(json: String): Data? {
        val o = JSONObject(json); if (o.optBoolean("missing")) return null
        val src = o.getJSONObject("source")
        val figs = objs(o.getJSONArray("figures")).map { f ->
            val c = f.optJSONObject("colors"); val colors = c?.keys()?.asSequence()?.associateWith { c.optString(it) } ?: emptyMap()
            val cmp = objs(f.optJSONArray("compare")).map { r -> Compare(r.optString("field"), objs(r.optJSONArray("values")).map { v ->
                Value(v.optString("who"), v.optString("key"), v.optString("value"), v.optString("page"), v.optString("polarity")) }, r.optBoolean("differs")) }
            Fig(f.getInt("n"), f.getString("name"), f.optString("english"), ints(f.getJSONArray("rows")), f.optString("quality"), f.optString("planet"), f.optString("sign"),
                f.optString("outer_element"), f.optString("inner_element"), f.optString("keyword"), f.optString("meaning"), f.optString("image"), colors,
                f.optString("house_favorable"), f.optString("house_unfavorable"), f.optString("house_strengthened"),
                ints(f.optJSONArray("houses_fav")).toSet(), ints(f.optJSONArray("houses_unfav")).toSet(), ints(f.optJSONArray("houses_str")).toSet(),
                f.optString("book_words"), f.optString("derived_class"), f.optString("derived_note"), f.optString("commentary"), f.optString("pages"), f.optString("opposite"),
                cmp, strs(f.optJSONArray("record_disagreements")), strs(f.optJSONArray("record_safety")))
        }
        val others = o.optJSONObject("others")?.let { m -> m.keys().asSequence().associateWith { k -> objs(m.getJSONArray(k)).map { r ->
            Other(r.optString("book"), r.optString("work"), r.optString("author"), r.optString("key"), r.optString("value"), r.optString("page"), r.optString("polarity"), r.optBoolean("talisman")) } } } ?: emptyMap()
        val ex = o.optJSONObject("exaltation")?.let { m -> m.keys().asSequence().associateWith { m.getInt(it) } } ?: emptyMap()
        return Data(src.optString("title"), src.optString("author"), src.optString("page_note"), src.optString("rights"), figs,
            objs(o.getJSONArray("houses")).map { House(it.getInt("n"), it.optString("greer"), it.optString("greer_page"), it.optString("pietro"), it.optString("pietro_page")) },
            objs(o.optJSONArray("triplicities")).map { it.optString("text") to it.optString("page") },
            objs(o.getJSONArray("rules")).map { Rule(it.optString("name"), it.optString("procedure"), it.optString("example"), it.optString("page")) },
            objs(o.optJSONArray("sigils")).map { Sigil(it.optString("figure"), it.optInt("form"), it.optString("diagram"), it.optString("description"), it.optString("page")) },
            objs(o.optJSONArray("spirit_sigils")).map { listOf(it.optString("spirit"), it.optString("planet"), it.optString("description"), it.optString("page")) },
            objs(o.optJSONArray("elements")).map { Element(it.optString("element"), it.optString("direction"), it.optString("colour"), it.optString("god_name"),
                it.optString("pronunciation"), strs(it.optJSONArray("figures")), it.optString("disposal"), listOf(it.optString("colour_page"), it.optString("disposal_page")).filter { p -> p.isNotBlank() }.joinToString("; ")) },
            objs(o.optJSONArray("talisman_rites")).map { Rite(it.optString("name"), it.optString("pages"), it.optString("purpose"), it.optString("timing"), it.optString("materials"),
                strs(it.optJSONArray("steps")), strs(it.optJSONArray("cautions"))) },
            strs(o.optJSONObject("sigil_choice")?.optJSONArray("steps")), o.optJSONObject("sigil_choice")?.optString("pages") ?: "",
            objs(o.optJSONArray("practices")).map { Practice(it.optString("name"), it.optString("type"), strs(it.optJSONArray("steps")), it.optString("duration"), it.optString("page")) },
            objs(o.optJSONArray("course_timing")).map { it.optString("rule") to it.optString("page") },
            strs(o.optJSONArray("safety")), strs(o.optJSONArray("disagreements")), strs(o.optJSONArray("open_questions")), others, ex,
            o.optString("exaltation_page"), o.optString("derived_note"))
    }

    // ---------- chart arithmetic and the reader ----------
    /** Sixteen line counts typed or struck: "13 10 17 15 22 ..." -> 16 numbers, or null. */
    fun parseCounts(s: String): List<Int>? = Regex("\\d+").findAll(s).map { it.value.toInt() }.toList().takeIf { it.size == 16 && it.all { n -> n > 0 } }

    /** Mothers given as figures (each four lines of 1 or 2) -> the same chart [Geomancy.cast] makes from line counts. */
    fun fromMothers(m: List<List<Int>>): Geomancy.Chart { require(m.size == 4 && m.all { it.size == 4 }); return Geomancy.cast(m.flatten()) }

    /** Judge validity (PDF p. 81): an even number of points. */
    fun judgeValid(c: Geomancy.Chart): Boolean = Geomancy.points(c.judge) % 2 == 0

    data class Node(val label: String, val fig: List<Int>, val parents: List<Node>)
    fun tree(c: Geomancy.Chart): Node {
        fun leaf(l: String, f: List<Int>) = Node(l, f, emptyList())
        val m = c.mothers.mapIndexed { i, f -> leaf("Mother ${i + 1}", f) }; val d = c.daughters.mapIndexed { i, f -> leaf("Daughter ${i + 1}", f) }
        val n1 = Node("Niece 1", c.nieces[0], listOf(m[0], m[1])); val n2 = Node("Niece 2", c.nieces[1], listOf(m[2], m[3]))
        val n3 = Node("Niece 3", c.nieces[2], listOf(d[0], d[1])); val n4 = Node("Niece 4", c.nieces[3], listOf(d[2], d[3]))
        return Node("Judge", c.judge, listOf(Node("Right Witness", c.rightWitness, listOf(n1, n2)), Node("Left Witness", c.leftWitness, listOf(n3, n4))))
    }

    /** Way of the Points (PDF pp. 88-90): every path from the Judge through parents sharing its first (Fire) line; empty when no path forms. */
    fun wayOfPoints(c: Geomancy.Chart): List<List<Node>> {
        val root = tree(c); val first = c.judge[0]; val paths = mutableListOf<List<Node>>()
        fun walk(n: Node, path: List<Node>) {
            val next = n.parents.filter { it.fig[0] == first }
            if (next.isEmpty()) { if (path.size > 1) paths += path; return }
            next.forEach { walk(it, path + it) }
        }
        walk(root, listOf(root)); return paths
    }

    fun distance(a: Int, b: Int): Int { val d = Math.abs(a - b) % 12; return minOf(d, 12 - d) }
    fun adjacent(a: Int, b: Int) = distance(a, b) == 1
    /** Houses (1-12) holding the same figure as house [h], other than [h] itself. */
    fun passes(houses: List<List<Int>>, h: Int): List<Int> = (1..12).filter { it != h && houses[it - 1] == houses[h - 1] }

    data class Line(val text: String, val rule: String, val page: String, val tone: Char = ' ', val section: String = "")

    /** Projection of Points (PDF p. 111): single points in the twelve house figures, less 12 while above 12; 0 -> 12. */
    fun projection(c: Geomancy.Chart): Pair<Int, Int> { val n = c.houses.sumOf { f -> f.count { it == 1 } }; var r = n; while (r > 12) r -= 12; return n to (if (r == 0) 12 else r) }

    /** The figure to add to [situation] to give [desired] (the sigil rite's advanced method, the record: PDF pp. 187-189); unique by the adding rule. */
    fun figureToAdd(situation: List<Int>, desired: List<Int>): List<Int> = situation.indices.map { i -> if (desired[i] == 2) situation[i] else 3 - situation[i] }

    /** Pietro's 96-point rule (PDF p. 222): all points of the fifteen figures and the Reconciler. */
    fun points96(c: Geomancy.Chart): Int = (c.mothers + c.daughters + c.nieces + listOf(c.rightWitness, c.leftWitness, c.judge, c.reconciler)).sumOf { Geomancy.points(it) }

    private fun cls(f: Fig?) = when { f == null -> "?"; f.good -> "favourable"; f.evil -> "unfavourable"; f.cls.startsWith("M") -> "mixed"; else -> "neutral" }

    /** The automatic reading. [q] is the quesited house (2-12). Each line: what the rule finds, the rule's name and page. */
    fun read(c: Geomancy.Chart, q: Int, d: Data): List<Line> {
        val out = mutableListOf<Line>()
        fun f(x: List<Int>) = d.fig(x)
        fun n(x: List<Int>) = nameOf(x)
        fun add(sec: String, t: String, rule: String, tone: Char = ' ') { out += Line(t, rule, d.page(rule), tone, sec) }
        val H = c.houses; val qn = q.coerceIn(2, 12)
        val J = f(c.judge); val RW = f(c.rightWitness); val LW = f(c.leftWitness)
        // Judge and Witnesses
        val sec1 = "Judge and Witnesses"
        if (!judgeValid(c)) add(sec1, "The Judge ${n(c.judge)} has an odd number of points: an addition error. Check the lines before reading on.", "Judge validity check", '!')
        else add(sec1, "The Judge ${n(c.judge)} has ${Geomancy.points(c.judge)} points: a possible Judge.", "Judge validity check")
        add(sec1, "Judge ${n(c.judge)}: ${J?.meaning ?: ""} Class ${J?.cls ?: "?"} (derived): ${cls(J)} for a yes/no question; a neutral Judge takes its colour from the rest of the chart.", "Yes/no from the Judge")
        val rw = cls(RW); val lw = cls(LW); val j = cls(J)
        val witness = when {
            rw == "favourable" && lw == "favourable" && j == "favourable" -> "Both Witnesses and the Judge favourable: a strongly positive sign."
            rw == "unfavourable" && lw == "unfavourable" && j == "unfavourable" -> "Both Witnesses and the Judge unfavourable: the worst sign."
            setOf(rw, lw) == setOf("favourable", "unfavourable") && j == "favourable" -> "One Witness favourable, one not, the Judge favourable: success with difficulty or delay."
            setOf(rw, lw) == setOf("favourable", "unfavourable") && j == "unfavourable" -> "One Witness favourable, one not, the Judge unfavourable: failure with something to soften it."
            rw == "unfavourable" && lw == "unfavourable" && j == "favourable" -> "A favourable Judge from two unfavourable Witnesses: unfavourable, though not extremely (a good turn that ends less well)."
            rw == "favourable" && lw == "favourable" && j == "unfavourable" -> "An unfavourable Judge from two favourable Witnesses: somewhat favourable (a negative outcome with important good effects elsewhere)."
            else -> "Witnesses $rw and $lw, Judge $j: the book's rule covers favourable and unfavourable Witnesses; with a neutral or mixed figure no rule is applied here."
        }
        add(sec1, "Right Witness ${n(c.rightWitness)}, Left Witness ${n(c.leftWitness)}. $witness (Classes are the record reader's reading of the book's words.)", "Judge qualified by Witnesses")
        add(sec1, "Right Witness (the past): ${n(c.rightWitness)}. Judge (the present): ${n(c.judge)}. Left Witness (the future): ${n(c.leftWitness)}." +
            (if (rw == "unfavourable" && lw == "favourable" && j == "favourable") " A turn for the better." else if (rw == "favourable" && lw == "unfavourable" && j == "favourable") " Past and present success paid for later." else ""),
            "Time orientation of Witnesses and Judge")
        // Way of the Points
        val sec2 = "Way of the Points"
        val way = wayOfPoints(c)
        if (way.isEmpty()) add(sec2, "No figure behind the Judge shares its first line (${if (c.judge[0] == 1) "one point" else "two points"}): the Way does not form, so nothing deeper drives the matter.", "Way of the Points")
        else {
            way.forEach { p -> add(sec2, p.joinToString(" → ") { "${it.label} ${n(it.fig)}" } + ". Root: ${p.last().label}, ${n(p.last().fig)}.", "Way of the Points") }
            add(sec2, if (c.judge[0] == 1) "A Judge with one point in its first line: one path and a single root cause." else "A Judge with two points in its first line: the causes may be many (${way.size} path${if (way.size == 1) "" else "s"}).", "Way of the Points")
        }
        // Triplicities
        val tri = listOf(listOf(H[0], H[1], H[8]), listOf(H[2], H[3], H[9]), listOf(H[4], H[5], H[10]), listOf(H[6], H[7], H[11]))
        tri.forEachIndexed { i, t -> add("Triplicities", "${i + 1}: ${t.joinToString(", ") { n(it) }}. ${d.triplicities.getOrNull(i)?.first ?: ""}", "Four triplicities") }
        // Significators and relationships
        val sec3 = "The question in the houses"
        val Q = H[0]; val S = H[qn - 1]; val qp = passes(H, 1); val sp = passes(H, qn)
        add(sec3, "Querent (house 1): ${n(Q)}${if (qp.isNotEmpty()) ", passing to house ${qp.joinToString()}" else ", passing nowhere"}. Quesited (house $qn: ${d.houses.getOrNull(qn - 1)?.greer ?: ""}): ${n(S)}${if (sp.isNotEmpty()) ", passing to house ${sp.joinToString()}" else ", passing nowhere"}.", "Passing")
        val occ = Q == S
        if (occ) add(sec3, "Occupation: the same figure holds house 1 and house $qn. Yes, the strongest sign; ${if (f(Q)?.good == true) "a favourable figure: the querent is pleased" else if (f(Q)?.evil == true) "an unfavourable figure: he gets what he wants but may regret it" else "a neutral figure"}.", "Occupation", '+')
        val conjQ = qp.filter { adjacent(it, qn) }; val conjS = sp.filter { adjacent(it, 1) }
        if (!occ) {
            conjQ.forEach { add(sec3, "Conjunction: the querent's figure passes to house $it, next to house $qn. It can be had, but by the querent's own effort.", "Conjunction (relationship)", '+') }
            conjS.forEach { add(sec3, "Conjunction: the quesited's figure passes to house $it, next to house 1. It comes without effort.", "Conjunction (relationship)", '+') }
        }
        val mut = if (occ) emptyList() else qp.filter { it != qn }.flatMap { a -> sp.filter { it != 1 && adjacent(a, it) }.map { a to it } }
        mut.forEach { (a, b) -> add(sec3, "Mutation: the querent's figure in house $a and the quesited's in house $b lie side by side. The goal is reached by an unexpected path; house $b suggests where.", "Mutation", '+') }
        val trans = (1..12).filter { it != 1 && it != qn }.map { H[it - 1] }.distinct().filter { t -> t != Q && t != S }.mapNotNull { t ->
            val hs = (1..12).filter { H[it - 1] == t && it != 1 && it != qn }
            val a = hs.filter { adjacent(it, 1) }; val b = hs.filter { adjacent(it, qn) }
            if (a.isNotEmpty() && b.isNotEmpty()) Triple(t, a, b) else null }
        trans.forEach { (t, a, b) -> val tf = f(t)
            add(sec3, "Translation: ${n(t)} stands next to house 1 (house ${a.joinToString()}) and next to house $qn (house ${b.joinToString()}): an outside factor or person carries the matter." +
                (if (tf?.evil == true) " An unfavourable translator: unpleasantness first." else "") + (if (n(t) == "Albus" || n(t) == "Populus") " A weak figure: the end comes by coincidence." else ""), "Translation", '+') }
        // aspects: only where a significator has passed
        val qHouses = listOf(1) + qp; val sHouses = listOf(qn) + sp
        val aspects = qHouses.flatMap { a -> sHouses.map { b -> a to b } }.filter { (a, b) -> !(a == 1 && b == qn) && a != b }.mapNotNull { (a, b) ->
            when (distance(a, b)) { 2 -> Triple(a, b, "sextile (favourable)"); 3 -> Triple(a, b, "square (unfavourable)"); 4 -> Triple(a, b, "trine (favourable)"); 6 -> Triple(a, b, "opposition (unfavourable)"); else -> null } }
        aspects.forEach { (a, b, k) -> add(sec3, "Aspect: house $a (querent's figure) and house $b (quesited's figure) are in $k.", "Aspects between houses", if (k.contains("unfav")) '-' else '+') }
        val major = occ || conjQ.isNotEmpty() || conjS.isNotEmpty() || mut.isNotEmpty() || trans.isNotEmpty()
        val favAsp = aspects.any { !it.third.contains("unfav") }
        if (!major && !favAsp) add(sec3, if (aspects.isNotEmpty()) "Only an unfavourable aspect links the two: a negative answer." else
            "No occupation, conjunction, mutation, translation or favourable aspect: a negative answer, unless the Witnesses and Judge are favourable (here: $rw, $lw, $j).", "Lack of relationship", '-')
        else if (major && aspects.any { it.third.contains("unfav") }) add(sec3, "A link and an unfavourable aspect: favourable, but with trouble.", "Lack of relationship")
        // strength of the significators in their houses (the figure table)
        listOf(1 to Q, qn to S).forEach { (h, x) -> val fx = f(x) ?: return@forEach
            val w = listOfNotNull(if (h in fx.fav) "favourable" else null, if (h in fx.unfav) "unfavourable" else null, if (h in fx.str) "strengthened" else null)
            if (w.isNotEmpty()) add(sec3, "${fx.name} is ${w.joinToString(" and ")} in house $h (the figure table: ${listOf(fx.houseFavText, fx.houseUnfavText, fx.houseStrText).filter { it.isNotBlank() }.joinToString("; ")}).",
                "Planetary class of favorable houses", if ("unfavourable" in w) '-' else '+') }
        val comb = Geomancy.add(Q, S)
        add(sec3, "Querent and quesited added: ${n(comb)}, how the two meet (check it against the Judge).", "Combining the significators")
        add(sec3, "Reconciler (house 1 + Judge): ${n(c.reconciler)}, the effect of the outcome on the querent.", "Reconciler")
        val (singles, ph) = projection(c)
        add(sec3, "Projection of Points: $singles single points, so house $ph (${n(H[ph - 1])}) holds the hidden factor." + (if (singles <= 12) " (The record notes the book does not discuss totals of 12 or less: shown as counted.)" else ""), "Projection of Points")
        // company
        fun pair(h: Int) = if (h % 2 == 1) h + 1 else h - 1
        listOf(1, qn).distinct().forEach { h -> val o = pair(h); val a = f(H[h - 1]); val b = f(H[o - 1])
            val kind = when { H[h - 1] == H[o - 1] -> "simple (the same figure)"; a != null && b != null && a.planet == b.planet && !a.planet.contains("node") -> "demi-simple (the same planet, ${a.planet})"
                a?.opposite == b?.name && a != null -> "compound (opposite figures)"; H[h - 1][0] == H[o - 1][0] -> "the fourth kind (the same first line)"; else -> null }
            if (kind != null) add("Company of houses", "Houses $h and $o (${n(H[h - 1])}, ${n(H[o - 1])}) are in company: $kind. ${if (o > h) "House $o shows the future." else "House $h shows the future."}", "Company of Houses") }
        // Pietro de Abano appendix (a second, medieval voice; kept apart)
        val sec4 = "Pietro de Abano (the appendix)"
        val f1 = f(H[0]); val f4 = f(H[3]); val mid = listOfNotNull(f(H[6]), f(H[9]))
        fun ge(x: Fig?) = when { x == null -> "?"; x.good -> "good"; x.evil -> "evil"; else -> "neither" }
        add(sec4, "Beginning (house 1, ${n(H[0])}): ${ge(f1)}. Middle (houses 7 and 10: ${n(H[6])}, ${n(H[9])}): ${mid.joinToString(" and ") { ge(it) }}. End (house 4, ${n(H[3])}): ${ge(f4)}." +
            when { J?.good == true && f4?.good == true -> " Judge and house 4 both good: the best conclusion."; (J?.good == true && f4?.evil == true) || (J?.evil == true && f4?.good == true) -> " One good and one evil: a middling end."; else -> "" } +
            " (good/evil: the derived class)", "Pietro: four cardinal houses")
        (1..12).forEach { h -> val x = f(H[h - 1]) ?: return@forEach
            if (d.exaltation[x.name] == h) add(sec4, "${x.name} stands in house $h, its house of exaltation: its ${if (x.evil) "evil" else "good"} is doubled.", "Pietro: exaltation houses", if (x.evil) '-' else '+') }
        listOf(3, 11, 5, 9).forEach { h -> val x = f(H[h - 1]); if (x?.good == true) add(sec4, "${x.name} (good) in house $h, ${if (h == 3 || h == 11) "sextile" else "trine"} to the first house: ${if (h == 3 || h == 11) "good" else "better than all"}.", "Pietro: aspects to the ascendant", '+') }
        listOf(4, 10, 7).forEach { h -> val x = f(H[h - 1]); if (x?.evil == true) add(sec4, "${x.name} (evil) in house $h, ${if (h == 7) "opposite" else "square to"} the first house: the ascendant is weakened.", "Pietro: aspects to the ascendant", '-') }
        add(sec4, "Right Witness ${ge(RW)}, Left Witness ${ge(LW)}: " + when { RW?.good == true && LW?.evil == true -> "the matter tends worse."; RW?.evil == true && LW?.good == true -> "the matter tends better, if the Judge supports."; else -> "no trend by this rule." }, "Pietro: Right Witness / Left Witness")
        val p = points96(c)
        add(sec4, "All sixteen figures hold $p points: " + when { p == 96 -> "exactly 96, swift and sure."; p > 96 -> "${p - 96} over 96, slower by that much."; else -> "${96 - p} under 96, quicker by that much." }, "Pietro: speed of the outcome")
        return out
    }

    /** The record's special questions (PDF pp. 118-133): each needs only the chart. */
    fun special(kind: String, c: Geomancy.Chart, d: Data): List<Line> {
        val H = c.houses
        fun f(h: Int) = d.fig(H[h - 1])
        fun n(h: Int) = nameOf(H[h - 1])
        val out = mutableListOf<Line>()
        fun add(t: String, rule: String) { out += Line(t, rule, d.page(rule)) }
        when (kind) {
            "lost" -> { val x = f(4); val p = passes(H, 4)
                add("House 4: ${n(4)}, ${x?.quality}: ${if (x?.stable == true) "the thing will be found" else "gone for good"}.", "Lost objects")
                add(if (p.isEmpty()) "It passes nowhere: lost at home." else "It passes to house ${p.joinToString()}: " + p.joinToString("; ") { when (it) { 1 -> "where the querent spends most time"; 7 -> "a place linked to a partner"; 11 -> "a crowded place"; else -> "house $it" } } + ".", "Lost objects")
                add("Direction by its outer element (${x?.outer}): ${d.elements.firstOrNull { it.element == x?.outer }?.direction ?: "?"}.", "Lost objects") }
            "news" -> { val x = f(3); add("House 3: ${n(3)}: " + when { n(3) == "Via" || n(3) == "Populus" -> "garbled, neither wholly true nor false."; x?.stable == true -> "stable: true."; else -> "mobile: false." }, "News and rumors") }
            "dream" -> { val x = f(9); val p = passes(H, 9); add("House 9: ${n(9)}: ${if (x?.stable == true) "a significant dream" + (if (p.isNotEmpty()) "; it passes to house ${p.joinToString()}, the life area" else "") else "mobile: not significant"}.", "Dream significance") }
            "weather" -> { val x = f(10); val w = mapOf("Fire" to "warm and dry", "Water" to "cold and wet", "Air" to "warm and wet", "Earth" to "cold and dry")
                add("House 10: ${n(10)}, inner element ${x?.inner}: ${w[x?.inner] ?: "?"}. A change by the day asked: ${if (x?.stable == true) "no (stable)" else "yes (mobile)"}.", "Weather")
                val crop = listOf(f(10), f(4)).map { it?.inner in setOf("Air", "Water") }
                add("Crops: house 10 ${if (crop[0]) "favours" else "does not favour"} and house 4 ${if (crop[1]) "favours" else "does not favour"} the yield (Air and Water favour, Fire and Earth do not).", "Weather") }
            "treasure" -> { val x = f(4); val p = passes(H, 4)
                add("House 4: ${n(4)}: ${if (x?.stable == true) "may still exist" else "nothing will be found"}; ${if (x?.good == true) "valuable" else if (x?.evil == true) "worthless" else "of uncertain worth"} (derived class); ${if (p.isEmpty()) "not moved since it was buried" else "moved: look by house ${p.joinToString()}"}.", "Buried treasure") }
            "travel" -> {
                if (n(1) == "Tristitia" && n(2) == "Rubeus") add("Tristitia in house 1 with Rubeus in house 2: danger by ship or aircraft.", "Travel dangers")
                if (n(9) in setOf("Conjunctio", "Carcer", "Populus")) add("${n(9)} in house 9: risk of thieves.", "Travel dangers")
                val six = listOf(f(6), f(12))
                add(when { six.all { it != null && !it.stable && it.good } -> "Houses 6 and 12 mobile and favourable: safe passage."; six.all { it?.stable == true } -> "Houses 6 and 12 stable: trouble that cannot be evaded."; else -> "Houses 6 and 12 (${n(6)}, ${n(12)}) give no clear sign by this rule." }, "Travel dangers")
                if (setOf(n(6), n(12)) == setOf("Rubeus", "Puer")) add("Rubeus and Puer in these houses: disaster if travelling at all.", "Travel dangers") }
        }
        return out
    }

    /** When (PDF pp. 120-123): season from the sign of the figure in the event house, week from where it next passes, weekday from its planet. */
    fun timing(c: Geomancy.Chart, h: Int, d: Data): List<Line> {
        val H = c.houses; val x = d.fig(H[h - 1]); val rule = "Date: season, week, day"; val pg = d.page(rule)
        val name = nameOf(H[h - 1]); val out = mutableListOf<Line>()
        out += Line(when (name) { "Caput Draconis" -> "Caput Draconis: too early to tell the season."; "Cauda Draconis" -> "Cauda Draconis: the event will never happen."
            else -> "Season: when the Sun is in ${x?.sign}." }, rule, pg)
        val p = passes(H, h).map { ((it - h) % 12 + 12) % 12 }.minOrNull()
        out += Line(if (p == null) "Week: the first (the figure does not pass)." else "Week: the ${listOf("first", "second", "third", "fourth")[p % 4]} (the nearest house it passes to is $p on from house $h; the record notes the book does not say which house to use when there are several).", rule, pg)
        val days = mapOf("Sun" to "Sunday", "Moon" to "Monday", "Mars" to "Tuesday", "Mercury" to "Wednesday", "Jupiter" to "Thursday", "Venus" to "Friday", "Saturn" to "Saturday")
        out += Line("Day: ${days[x?.planet] ?: "no weekday (the figure's planet line names a node of the Moon)"}.", rule, pg)
        return out
    }
}
