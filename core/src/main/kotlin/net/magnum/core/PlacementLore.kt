package net.magnum.core

import java.time.LocalDate

/**
 * What the owner's own books say about each extended placement of a natal chart (owner request, 13-15 Dec 2026: "full interpretations
 * and explanations of every extended placement"; "what each book says, quoted briefly or restated, with the page"; "where the books
 * disagree, shown side by side"). Tropical zodiac, whole-sign places, Hellenistic method.
 *
 * The statements come from table placement_reading (tools/gen_placement_readings.py), one row per book statement keyed to something the
 * app computes ("planet_sign:Mars:Aries", "decan:Leo:2", "lot:Fortune", "sect:role" ...). This layer only computes the keys for a chart,
 * gathers the matching statements by book, and marks where two books say opposing things about the same key. It writes no reading of
 * its own: where a placement has no book definition, the one-line explanation it shows is labelled "definition by the app".
 */
object PlacementLore {
    data class Statement(
        val key: String, val kind: String, val context: String, val label: String, val text: String, val rights: String,
        val archiveId: String, val work: String, val book: String, val author: String, val page: String, val pageBasis: String, val pdfPage: String,
        val tradition: String, val facet: String = "", val value: String = "", val degFrom: Int? = null, val degTo: Int? = null) {
        /** "pdf p. 304" when the record's page is the page of the owner's PDF, else the printed page the record gives. */
        val pageLabel: String get() = if (pageBasis == "pdf" && pdfPage.isNotBlank()) "pdf p. $pdfPage" else "p. $page (printed)"
    }

    /** One extended placement: what was computed ([value]), the statement keys it reads, and the keys of its technique's definition. */
    data class Placement(val group: String, val title: String, val value: String, val keys: List<String>, val defKeys: List<String>,
                         val appDefinition: String, val degreeInSign: Double? = null)
    data class Disagreement(val a: Statement, val b: Statement, val reason: String)
    data class BookReading(val work: String, val book: String, val author: String, val statements: List<Statement>)
    data class Reading(val placement: Placement, val definition: Statement?, val books: List<BookReading>, val magicAndElection: List<Statement>,
                       val disagreements: List<Disagreement>) {
        val empty get() = definition == null && books.isEmpty() && magicAndElection.isEmpty()
        /** The books' readings grouped by tradition (Hellenistic and medieval first, modern after), books within a group by title. */
        val byTradition: List<Pair<String, List<BookReading>>> get() = books.flatMap { b -> b.statements.groupBy { traditionGroup(it.tradition) }.map { (g, l) -> g to BookReading(b.work, b.book, b.author, l) } }
            .groupBy({ it.first }, { it.second }).toList().sortedBy { traditionRank(it.first) }.map { (g, l) -> g to l.sortedBy { it.book } }
    }

    private val SIGNS = Dignities.SIGNS
    private val SEVEN = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun signIdx(lon: Double) = (norm(lon) / 30).toInt() % 12
    fun ord(n: Int) = "$n" + when { n in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }

    /** The app's own one-line explanations, shown (and labelled as the app's) only when no book in the library gives a definition. */
    val APP_DEFINITION = mapOf(
        "planet_sign" to "The sign a planet stands in: the tradition reads the planet's action through the nature of that sign and its lord.",
        "planet_house" to "The whole-sign place a planet stands in, counted from the rising sign: the area of life where its action shows.",
        "condition" to "Essential dignity: whether the sign gives the planet rulership, exaltation or triplicity (strength), or detriment or fall (weakness), or none (peregrine).",
        "sect" to "Sect: a chart is of the day or the night by the Sun above or below the horizon; planets of the chart's sect are counted as helping more, those contrary as harming more.",
        "lot" to "A lot is a point found by measuring the distance between two chart factors and casting it from the Ascendant; it is read by its sign, place and lord.",
        "bound" to "Bounds (terms): each sign is divided into five unequal parts, each ruled by one of the five planets; the bound lord colours a planet placed there.",
        "decan" to "Decans (faces): each sign is divided into three parts of ten degrees, each with its own ruler and image.",
        "triplicity" to "Triplicity lords: each element has a day lord, a night lord and a participating lord; they rule the signs of that element alongside the domicile lord.",
        "profection" to "Annual profection: each year of life moves the rising sign on by one sign; the place reached is the year's topic and its lord is the lord of the year.",
        "lord_of_year" to "Lord of the year: the domicile lord of the profected sign, which takes charge of that year.",
        "ruler_in_house" to "The lord of a place standing in another place: the tradition reads the matters of the first through the second.",
        "planet" to "What a book says of the planet itself, wherever it stands: its nature and how it acts in a nativity.",
        "asc_sign" to "The sign rising at birth: books read the body, temper and outlook through it.")

    /** Tradition groups in the order the tab shows them: Hellenistic and medieval first, modern after; unlabelled last. */
    val TRADITION_ORDER = listOf("Hellenistic", "Medieval", "Indian", "Renaissance", "19th century", "Modern", "Tradition not stated")

    /** The group a statement's tradition tag falls in. A tag naming several traditions ("Hellenistic / medieval") goes under its first;
     *  a record's own tag such as "Hermetic Brotherhood of Luxor, 19th century" goes under "19th century". */
    fun traditionGroup(tag: String): String {
        val t = tag.trim(); if (t.isEmpty()) return "Tradition not stated"
        val first = t.substringBefore(" / ").trim()
        return when {
            first.startsWith("Hellenistic", true) -> "Hellenistic"; first.startsWith("medieval", true) -> "Medieval"
            first.startsWith("Indian", true) -> "Indian"; first.startsWith("Renaissance", true) -> "Renaissance"
            Regex("""1[0-9]th century""").containsMatchIn(first) && !first.contains("20th") && !first.contains("21st") -> "19th century"
            first.startsWith("modern", true) || first.contains("20th century") || first.contains("21st century") -> "Modern"
            else -> first }
    }
    fun traditionRank(group: String): Int = TRADITION_ORDER.indexOf(group).let { if (it < 0) TRADITION_ORDER.size - 1 else it }

    /**
     * Every extended placement of a natal chart. [pos]: the seven planets' longitudes; [asc]: Ascendant longitude; [age]: completed years
     * for the annual profection (null leaves it out); [lots]: computed lots (name to longitude). Day or night by the Sun above the exact
     * Ascendant-Descendant axis (Brennan p. 219; George pp. 106-108).
     */
    fun placements(pos: Map<String, Double>, asc: Double, age: Int? = null, lots: List<Pair<String, Double>> = emptyList()): List<Placement> {
        val sun = pos.getValue("Sun"); val day = Hellenistic.isDay(asc, sun)
        val ascSign = signIdx(asc)
        fun place(lon: Double) = (signIdx(lon) - ascSign + 12) % 12 + 1
        val out = mutableListOf<Placement>()

        // Sect
        val light = if (day) "Sun" else "Moon"
        out += Placement("Sect", "Sect of the chart", "${if (day) "Day" else "Night"} chart: the Sun is ${if (day) "above" else "below"} the horizon; the sect light is the $light.",
            listOf("sect:chart", "sect:light"), listOf("sect:chart", "sect:light"), APP_DEFINITION.getValue("sect"))
        val rejoicers = mutableListOf<String>()
        for (p in SEVEN) { val lon = pos[p] ?: continue
            val (member, role) = sectOf(p, lon, sun, day)
            val inSect = member == (if (day) "day" else "night")
            val rejoice = rejoicing(p, lon, sun, asc, day, member)
            if (rejoice.isNotEmpty()) rejoicers += "$p (${rejoice.joinToString(", ")})"
            out += Placement("Sect", "$p and sect", "$p belongs to the ${member} sect: ${if (inSect) "of the chart's sect" else "contrary to the chart's sect"}" +
                (role?.let { "; the $it" } ?: "") + ".",
                listOfNotNull("sect:planet:$p", if (role != null && role != "sect light") "sect:role" else null, if (role == "sect light") "sect:light" else null),
                listOf("sect:planet", "sect:role"), APP_DEFINITION.getValue("sect"))
        }
        out += Placement("Sect", "Rejoicing by sect", if (rejoicers.isEmpty()) "No planet meets a rejoicing condition." else "Rejoicing: " + rejoicers.joinToString("; ") + ".",
            listOf("sect:rejoicing"), listOf("sect:rejoicing"), APP_DEFINITION.getValue("sect"))
        val el = Dignities.element(signIdx(pos[light] ?: sun)); val t = Dignities.TRIPLICITY.getValue(el)
        out += Placement("Sect", "Triplicity lords of the sect light", "The $light is in a $el sign: ${if (day) t.first else t.second} (lord in sect), ${if (day) t.second else t.first}, ${t.third} (participating).",
            listOf("triplicity:sect_light", "triplicity:$el"), listOf("technique:triplicity"), APP_DEFINITION.getValue("triplicity"))

        // Lots
        for ((name, lon) in lots) { val k = lotKey(name); val s = SIGNS[signIdx(lon)]; val h = place(lon); val lord = Dignities.DOMICILE_LORD[signIdx(lon)]
            out += Placement("Lots", "Lot of $name", "${Natal.format(lon)}, ${ord(h)} place; its lord is $lord" + (pos[lord]?.let { ", in ${SIGNS[signIdx(it)]}, ${ord(place(it))} place" } ?: "") + ".",
                listOf("lot:$k", "lot_sign:$k:$s", "lot_house:$k:$h", "lot_lord:$k", "lot:lord"), listOf("lot:$k", "technique:lots"), APP_DEFINITION.getValue("lot"), norm(lon) % 30) }

        // Annual profection and the lord of the year
        if (age != null && age >= 0) { val ps = SIGNS[(ascSign + age) % 12]; val h = age % 12 + 1; val lord = Dignities.DOMICILE_LORD[(ascSign + age) % 12]
            out += Placement("Profection", "Profected place at age $age", "The year of the ${ord(h)} place ($ps).", listOf("house:$h", "profection_house:$h"),
                listOf("technique:profections"), APP_DEFINITION.getValue("profection"))
            out += Placement("Profection", "Lord of the year: $lord", "$lord rules $ps" + (pos[lord]?.let { "; natally in ${SIGNS[signIdx(it)]}, ${ord(place(it))} place" } ?: "") + ".",
                listOf("lord_of_year:$lord"), listOf("technique:lord_of_year", "technique:profections"), APP_DEFINITION.getValue("lord_of_year")) }

        // Each planet (and the Ascendant): sign, place, condition, bound, decan, triplicity
        for (p in SEVEN + "Ascendant") { val lon = if (p == "Ascendant") asc else pos[p] ?: continue
            val si = signIdx(lon); val s = SIGNS[si]; val d = norm(lon) % 30; val g = if (p == "Ascendant") "Ascendant" else p
            if (p == "Ascendant") out += Placement(g, "$s rising", Natal.format(lon), listOf("asc_sign:$s"), emptyList(), APP_DEFINITION.getValue("asc_sign"), d)
            if (p != "Ascendant") {
                out += Placement(g, "The nature of $p", "", listOf("planet:$p"), emptyList(), APP_DEFINITION.getValue("planet"))
                out += Placement(g, "$p in $s", Natal.format(lon), listOf("planet_sign:$p:$s"), emptyList(), APP_DEFINITION.getValue("planet_sign"), d)
                val h = place(lon)
                out += Placement(g, "$p in the ${ord(h)} place", "Whole-sign place ${h} from the rising sign.", listOf("planet_house:$p:$h"), emptyList(), APP_DEFINITION.getValue("planet_house"))
                val conds = condition(p, lon, day)
                out += Placement(g, "$p: condition by sign", conds.joinToString(", "), conds.map { "dignity:$p:$it" }, conds.map { "condition:$it" } + "condition:dignity", APP_DEFINITION.getValue("condition"))
            }
            val (bl, b0, b1) = Dignities.bound(lon)
            out += Placement(g, "$p in the bound of $bl", "$s $b0°-$b1° (Egyptian bounds, Brennan p. 304 / George Table 17); $p at ${"%.1f".format(d)}° of $s.",
                listOf("bound_table:$s", "bound_of:$bl"), listOf("technique:bounds"), APP_DEFINITION.getValue("bound"), d)
            val n = (d / 10).toInt() + 1
            out += Placement(g, "$p in the ${ord(n)} decan of $s", "Face of ${Dignities.faceLord(lon)} (Chaldean order).", listOf("decan:$s:$n"), listOf("technique:decans"), APP_DEFINITION.getValue("decan"))
            val e = Dignities.element(si); val tr = Dignities.TRIPLICITY.getValue(e)
            out += Placement(g, "$p in a $e sign: triplicity lords", "Day ${tr.first}, night ${tr.second}, participating ${tr.third} (Dorothean).", listOf("triplicity:$e"), listOf("technique:triplicity"), APP_DEFINITION.getValue("triplicity"))
        }

        // The lords of the twelve places
        for (h in 1..12) { val si = (ascSign + h - 1) % 12; val lord = Dignities.DOMICILE_LORD[si]; val ll = pos[lord] ?: continue; val at = place(ll)
            out += Placement("Lords of the places", "Lord of the ${ord(h)} in the ${ord(at)}", "${SIGNS[si]} is ruled by $lord, which stands in ${SIGNS[signIdx(ll)]}.",
                listOf("ruler_in_house:$h:$at"), emptyList(), APP_DEFINITION.getValue("ruler_in_house")) }
        // How each technique works: the books' general statements, rules and their own notes of disagreement
        val T = "How each technique works"
        out += Placement(T, "Lots", "", listOf("technique:lots", "lot:lord"), listOf("technique:lots"), APP_DEFINITION.getValue("lot"))
        out += Placement(T, "Annual profections and the lord of the year", "", listOf("technique:profections", "technique:lord_of_year"), listOf("technique:profections"), APP_DEFINITION.getValue("profection"))
        out += Placement(T, "Essential dignity and debility", "", listOf("condition:domicile", "condition:exaltation", "condition:detriment", "condition:fall", "condition:peregrine", "condition:dignity"),
            listOf("condition:dignity"), APP_DEFINITION.getValue("condition"))
        out += Placement(T, "Bounds (terms)", "", listOf("technique:bounds"), listOf("technique:bounds"), APP_DEFINITION.getValue("bound"))
        out += Placement(T, "Decans (faces)", "", listOf("technique:decans"), listOf("technique:decans"), APP_DEFINITION.getValue("decan"))
        out += Placement(T, "Triplicity lords", "", listOf("technique:triplicity"), listOf("technique:triplicity"), APP_DEFINITION.getValue("triplicity"))
        return out
    }

    /** The sect a planet belongs to (Mercury by morning or evening rising) and its benefic/malefic role (Brennan p. 222; George pp. 108-119). */
    fun sectOf(p: String, lon: Double, sun: Double, day: Boolean): Pair<String, String?> {
        val member = when (p) { "Sun", "Jupiter", "Saturn" -> "day"; "Mercury" -> if (Condition.morning(lon, sun)) "day" else "night"; else -> "night" }
        val role = when (p) { "Jupiter" -> if (day) "benefic of the sect" else "benefic contrary to the sect"; "Venus" -> if (day) "benefic contrary to the sect" else "benefic of the sect"
            "Saturn" -> if (day) "malefic of the sect" else "malefic contrary to the sect"; "Mars" -> if (day) "malefic contrary to the sect" else "malefic of the sect"
            "Sun" -> if (day) "sect light" else null; "Moon" -> if (!day) "sect light" else null; else -> null }
        return member to role
    }

    /** Rejoicing conditions met (George pp. 121-134): hemisphere, sign gender, and solar phase for the four superior/inferior planets. */
    fun rejoicing(p: String, lon: Double, sun: Double, asc: Double, day: Boolean, member: String): List<String> = buildList {
        if (p != "Sun") { val same = Condition.above(lon, asc) == Condition.above(sun, asc); if (if (member == "day") same else !same) add("hemisphere") }
        val masc = signIdx(lon) % 2 == 0; if (if (member == "day") masc else !masc) add("sign")
        when (p) { "Jupiter", "Saturn" -> if (Condition.morning(lon, sun)) add("solar phase (morning star)"); "Venus", "Mars" -> if (!Condition.morning(lon, sun)) add("solar phase (evening star)")
            "Moon" -> if ((norm(lon - sun) < 180.0) == day) add("phase (${if (day) "waxing by day" else "waning by night"})") }
    }

    /** domicile / exaltation / detriment / fall, or peregrine when none of these. */
    fun condition(p: String, lon: Double, day: Boolean): List<String> =
        Dignities.dignitiesAt(p, lon, day).map { it.substringBefore(" (") }.filter { it in setOf("domicile", "exaltation", "detriment", "fall") }.ifEmpty { listOf("peregrine") }

    /** Statement key name for a lot as Lots.kt names it ("Foundation (Basis)" -> Basis, "Eros (Valens)" -> Eros). */
    fun lotKey(name: String): String { val n = name.trim().removePrefix("Arabic ").removePrefix("Lot of ").removePrefix("Part of ").removePrefix("Pars ").removePrefix("the ").trim()
        return when { n.startsWith("Foundation") || n.startsWith("Basis") -> "Basis"; n.startsWith("Fortun") -> "Fortune"; n.startsWith("Daimon") -> "Spirit"; else -> n.substringBefore(" (").trim() } }

    /** Whether [s] belongs to [p]: same key, and for degree-spanned bound rows, the placement's degree falls in the span. */
    fun matches(s: Statement, p: Placement): Boolean {
        if (s.key !in p.keys) return false
        if (s.degFrom != null && s.degTo != null) { val d = p.degreeInSign ?: return false; return d >= s.degFrom && d < s.degTo }
        return true
    }

    /** All statements for one placement, grouped by book ([groups]: only readings of these tradition groups; null keeps all; the definition is never filtered), with one definition line and the disagreements between books. */
    fun read(p: Placement, all: List<Statement>, groups: Set<String>? = null): Reading {
        val defs = all.filter { it.key in p.defKeys && it.kind == "definition" && it.context == "natal" }
        val definition = defs.sortedWith(compareBy({ if (it.tradition.contains("Hellenistic")) 0 else 1 }, { it.text.length })).firstOrNull()
        val own = all.filter { matches(it, p) }.filter { it != definition }.filter { groups == null || traditionGroup(it.tradition) in groups }.distinctBy { listOf(it.key, it.archiveId, it.text, it.facet, it.degFrom) }
        val (main, other) = own.partition { it.context == "natal" }
        val books = main.groupBy { it.work }.map { (w, l) -> BookReading(w, l.first().book, l.first().author, l) }.sortedBy { it.book }
        return Reading(p, definition, books, other, disagreements(main))
    }

    // ---- disagreement marking ------------------------------------------------------------------------------------------------------
    private val POS = Regex("""\b(good|fortunate|favou?rable|beneficial|auspicious|success(ful)?|ease|easy|bless(ed|ing|ings)?|happy|happiness|gains?|honou?rs?|prosper(ity|ous|s)?|wealth|helps?|helpful|advantageous|harmon(y|ious)|dignified|best|excellent|lucky|luck|victory|increase|flourish(es|ing)?|benefits?|strengthen(s|ed)?)\b""", RegexOption.IGNORE_CASE)
    private val NEG = Regex("""\b(bad|unfortunate|unfavou?rable|harm(s|ful)?|difficult(y|ies)?|hardships?|weak(ness|ened)?|loss(es)?|lose|danger(ous)?|illness|sickness|injur(y|ies|ious|ed)|enem(y|ies)|misfortunes?|troubles?|troubled|afflict(ed|ion)?|obstacles?|hinder(s|ed)?|hindrance|poverty|sorrows?|grief|failures?|fails?|worse|worst|toilsome|conflicts?|quarrels?|unhappy|ruin(s|ed)?|disgrace)\b""", RegexOption.IGNORE_CASE)
    private val NEGATOR = Regex("""\b(not|no|never|without|less|lack(s|ing)?)\s+(\w+\s+)?$""", RegexOption.IGNORE_CASE)

    /** +1 when a statement uses only favourable words, -1 when only unfavourable ones, 0 when it uses both or neither. A negator just
     *  before a word ("not good", "without harm") turns it round. A word count, not a judgement of meaning. */
    fun polarity(text: String): Int {
        var pos = 0; var neg = 0
        fun count(rx: Regex, plus: Boolean) = rx.findAll(text).forEach { m -> val flipped = NEGATOR.containsMatchIn(text.substring(maxOf(0, m.range.first - 24), m.range.first))
            if (plus != flipped) pos++ else neg++ }
        count(POS, true); count(NEG, false)
        return when { pos > 0 && neg == 0 -> 1; neg > 0 && pos == 0 -> -1; else -> 0 }
    }

    private fun facetFamily(f: String) = f.substringBefore(" ·").trim()
    private fun facetValue(s: Statement) = s.value.trim().lowercase()

    /**
     * Pairs of statements from two different books about the same key that oppose each other. Give it statements already matched to one
     * placement (see [matches]). Two kinds are marked:
     *  - a fact named differently: for one kind of fact (bound lord, decan ruler, triplicity lord, dignity ...) the values one book names and
     *    the values the other names have nothing in common (a book that gives two systems agrees with a book that gives either of them);
     *  - one reading uses only favourable words and the other only unfavourable ones ([polarity]), once per pair of books.
     * Statements of one book are never set against each other. Both statements are always shown; the app does not choose.
     */
    fun disagreements(stmts: List<Statement>): List<Disagreement> {
        val out = mutableListOf<Disagreement>()
        for ((_, l) in stmts.groupBy { it.key }) {
            for ((fam, fl) in l.filter { it.facet.isNotBlank() && it.value.isNotBlank() }.groupBy { facetFamily(it.facet) }) {
                val works = fl.groupBy { it.work }.entries.toList()
                for (i in works.indices) for (j in i + 1 until works.size) {
                    val va = works[i].value.map { facetValue(it) }.toSet(); val vb = works[j].value.map { facetValue(it) }.toSet()
                    if (va.intersect(vb).isEmpty()) { val a = works[i].value.first(); val b = works[j].value.first()
                        out += Disagreement(a, b, "The books name a different $fam: ${va.joinToString(", ") { it.replaceFirstChar(Char::uppercase) }} and ${vb.joinToString(", ") { it.replaceFirstChar(Char::uppercase) }}.") }
                }
            }
            val readings = l.filter { it.facet.isBlank() && it.kind != "definition" }
            val flagged = HashSet<Pair<String, String>>()
            for (i in readings.indices) for (j in i + 1 until readings.size) { val a = readings[i]; val b = readings[j]
                if (a.work == b.work) continue
                val pair = minOf(a.work, b.work) to maxOf(a.work, b.work)
                if (pair in flagged) continue
                val pa = polarity(a.text); val pb = polarity(b.text)
                if (pa != 0 && pb != 0 && pa != pb) { flagged += pair
                    out += Disagreement(if (pa > 0) a else b, if (pa > 0) b else a, "One reading uses only favourable words and the other only unfavourable ones (the app's word check, not a judgement).") }
            }
        }
        return out
    }

    /** Completed years of age on [on] for a birth date. */
    fun age(birth: LocalDate, on: LocalDate): Int = java.time.temporal.ChronoUnit.YEARS.between(birth, on).toInt()

    /** All keys a list of placements reads, for one database query. */
    fun allKeys(ps: List<Placement>): Set<String> = ps.flatMap { it.keys + it.defKeys }.toSet()
}
