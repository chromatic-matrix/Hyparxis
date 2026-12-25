package net.magnum.core

import java.util.zip.GZIPInputStream

/**
 * Who is who among the gods: names, spellings, peoples, offices and kin of some 27,900 figures, places and things, read by program from J. A. Coleman, The Dictionary of Mythology (2007), the owner's copy
 * (tools/gen_who.py). Facts only; the dictionary's prose is not copied. A god the dictionary sets beside another is a correspondence, not proof that the two are one.
 */
object Who {
    /** [kin]: P = this one is the parent, C = this one is the child, S = partners, B = brothers and sisters; [doubt] when the book says "some say" or gives a choice; [both] when both entries say so. */
    data class Kin(val rel: Char, val to: Int, val doubt: Boolean, val both: Boolean)
    data class One(val i: Int, val name: String, val n: String, val people: String, val page: Int, val others: List<String>, val beside: List<Pair<String, String>>, val lines: List<String>, val offices: List<String>, val kin: List<Kin>) {
        /** The dictionary's first line about it that is not a line of kin. */
        val what: String get() = lines.firstOrNull { !KIN.containsMatchIn(it) } ?: lines.firstOrNull() ?: ""
        val female: Boolean? get() { val t = lines.joinToString(" ").lowercase(); val f = Regex("goddess|\\b(daughter|mother|wife|sister|queen|priestess|nymph|princess) of\\b").containsMatchIn(t); val m = Regex("\\bgod\\b|[a-z]-god\\b|\\b(son|father|husband|brother|king) of\\b").containsMatchIn(t); return if (f == m) null else f }
        val divine: Boolean get() = Regex("\\bgod(s|dess|desses)?\\b|\\bdeit(y|ies)\\b|[a-z]-god", RegexOption.IGNORE_CASE).containsMatchIn(what) }
    private val KIN = Regex("^((the|a|one|twin|half|first|second|some|eldest|youngest|only|foster|elder|younger|twin)[- ]?)*\\s*(son|daughter|child|father|mother|husband|wife|consort|lover|brother|sister|mistress|parents?|offspring)s?\\b.*\\bof\\b", RegexOption.IGNORE_CASE)

    fun norm(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace(Regex("[^a-z0-9]+"), " ").trim()
    /** "Ygg(r)" is written for both Ygg and Yggr. */
    fun spellings(s: String): List<String> = if ('(' !in s) listOf(s) else listOf(s.replace(Regex("\\([^)]*\\)"), ""), s.replace(Regex("[()]"), "")).map { it.trim() }.filter { it.isNotBlank() }.distinct()

    class Data(val all: List<One>) {
        private val byName: Map<String, List<Int>> by lazy { val m = HashMap<String, MutableList<Int>>(all.size * 2); all.forEach { o -> (listOf(o.name) + o.others.flatMap { spellings(it) }).map { norm(it) }.distinct().forEach { m.getOrPut(it) { ArrayList(1) } += o.i } }; m }
        private val sorted: List<Pair<String, Int>> by lazy { byName.flatMap { (k, v) -> v.map { k to it } }.sortedBy { it.first } }
        /** Exact names first, then names that begin so, then names with the word inside; a fuller entry before a barer one. */
        fun find(q: String, most: Int = 60): List<One> { val w = norm(q); if (w.length < 2) return emptyList(); val seen = LinkedHashSet<Int>()
            fun rich(i: Int) = all[i].let { it.kin.size * 2 + it.others.size + it.beside.size * 2 + it.lines.size }
            byName[w].orEmpty().sortedByDescending { (if (norm(all[it].name) == w) 1000 else 0) + rich(it) }.forEach { seen += it }
            sorted.filter { it.first.startsWith(w) }.map { it.second }.distinct().sortedByDescending { rich(it) }.take(most).forEach { seen += it }
            if (seen.size < most && w.length > 2) sorted.filter { " $w" in it.first }.map { it.second }.distinct().sortedByDescending { rich(it) }.take(most - seen.size).forEach { seen += it }
            return seen.take(most).map { all[it] } }
        fun named(name: String, people: String = ""): List<One> = byName[norm(name)].orEmpty().map { all[it] }.let { l -> if (people.isBlank()) l else l.filter { it.people.equals(people, true) }.ifEmpty { l } }
        val offices: List<Pair<String, Int>> by lazy { all.flatMap { it.offices }.groupingBy { it }.eachCount().toList().sortedByDescending { it.second } }
        fun holders(office: String): Map<String, List<One>> = all.filter { office in it.offices }.groupBy { it.people.ifBlank { "People not given" } }.toList().sortedByDescending { it.second.size }.toMap()
        fun parents(o: One) = o.kin.filter { it.rel == 'C' }; fun children(o: One) = o.kin.filter { it.rel == 'P' }; fun partners(o: One) = o.kin.filter { it.rel == 'S' }
        /** Brothers and sisters the book names, and those who share a parent by its other entries. */
        fun siblings(o: One): List<Kin> { val said = o.kin.filter { it.rel == 'B' }; val have = said.map { it.to }.toSet() + o.i
            return said + parents(o).flatMap { p -> children(all[p.to]).map { c -> Kin('B', c.to, p.doubt || c.doubt, false) } }.filter { it.to !in have }.distinctBy { it.to } }

        data class Step(val from: Int, val rel: Char, val to: Int, val doubt: Boolean)
        /** The shortest road of kinship between two figures: blood first (a marriage counts as a longer step, a doubtful link as a slightly longer one), so the road found is the one a storyteller would give. */
        fun road(a: Int, b: Int, most: Int = 14): List<Step>? { if (a == b) return emptyList(); val far = HashMap<Int, Int>(); val via = HashMap<Int, Step>(); val q = java.util.PriorityQueue<Pair<Int, Int>>(compareBy({ it.first }, { it.second })); far[a] = 0; q += 0 to a
            while (q.isNotEmpty()) { val (d, x) = q.poll()!!; if (x == b) break; if (d > far.getValue(x) || d > most * 10) continue
                for (k in all[x].kin) { val nd = d + 10 + (if (k.rel == 'S') 7 else 0) + (if (k.doubt) 3 else 0); if (nd < (far[k.to] ?: Int.MAX_VALUE)) { far[k.to] = nd; via[k.to] = Step(x, k.rel, k.to, k.doubt); q += nd to k.to } } }
            if (b !in via) return null; val out = ArrayList<Step>(); var x = b; while (x != a) { val s = via.getValue(x); out += s; x = s.from }; return out.reversed() }
        fun word(rel: Char, who: One): String = when (rel) { 'P' -> when (who.female) { true -> "mother"; false -> "father"; else -> "parent" }; 'C' -> when (who.female) { true -> "daughter"; false -> "son"; else -> "child" }; 'S' -> "partner"; else -> when (who.female) { true -> "sister"; false -> "brother"; else -> "brother or sister" } }
        /** The road in words, one sentence a step. */
        fun say(r: List<Step>): List<String> = r.map { s -> "${all[s.from].name} is the ${word(s.rel, all[s.from])} of ${all[s.to].name}" + (if (s.doubt) ", some say" else "") + "." }
        /** What two figures are to each other by blood, when the road is only up and then down: "grandson", "aunt or uncle", "first cousins". */
        fun blood(r: List<Step>): String? { if (r.isEmpty()) return null; val s = r.flatMap { if (it.rel == 'B') listOf('C', 'P') else listOf(it.rel) }; val up = s.takeWhile { it == 'C' }.size; val down = s.size - up; if (s.drop(up).any { it != 'P' }) return null
            val g = all[r.first().from].female
            fun w(f: String, m: String, n: String): String { return if (g == true) f else if (g == false) m else n }
            fun great(n: Int, t: String): String { return (if (n > 2) "great-".repeat(n - 2) else "") + (if (n > 1) "grand" else "") + t }
            return when { down == 0 -> great(up, w("daughter", "son", "child")); up == 0 -> great(down, w("mother", "father", "parent")); up == 1 && down == 1 -> w("sister", "brother", "brother or sister")
                up == 1 -> (if (down > 2) "great-".repeat(down - 2) else "") + w("aunt", "uncle", "aunt or uncle"); down == 1 -> (if (up > 2) "great-".repeat(up - 2) else "") + w("niece", "nephew", "niece or nephew")
                up == down -> listOf("first", "second", "third", "fourth", "fifth").getOrElse(up - 2) { "distant" } + " cousin"; else -> "cousin, ${Math.abs(up - down)} generation${if (Math.abs(up - down) > 1) "s" else ""} apart" } }
        /** Every office of a figure with the figures of other peoples who hold most of the same offices: the app's own comparison, by counting; shared offices do not make two gods one. */
        fun kindred(o: One, most: Int = 12): List<Pair<One, List<String>>> { if (o.offices.isEmpty()) return emptyList(); val n = offices.toMap(); val mine = o.offices.toSet()
            return all.asSequence().filter { it.i != o.i && it.people != o.people && it.offices.isNotEmpty() }.mapNotNull { x -> val s = x.offices.filter { it in mine }; if (s.isEmpty()) null else Triple(x, s, s.sumOf { 1.0 / n.getValue(it) } / Math.sqrt(x.offices.size.toDouble())) }.sortedByDescending { it.third }.take(most).map { it.first to it.second }.toList() }
        /** For an office: how many of its holders are goddesses and how many gods, by people. Holders whose sex the entry does not show are left out. */
        fun sexes(office: String): List<Triple<String, Int, Int>> = holders(office).map { (p, l) -> Triple(p, l.count { it.female == true }, l.count { it.female == false }) }.filter { it.second + it.third > 0 }
    }
    fun parse(text: String): Data { var i = 0; return Data(text.split('\n').filter { it.isNotBlank() }.map { line -> val f = line.split('\t'); fun l(k: Int) = f[k].split('|').filter { it.isNotBlank() }
        One(i++, f[0], f[1], f[2], f[3].toInt(), l(4), l(5).map { it.substringBefore(':') to it.substringAfter(':') }, l(6), l(7), f[8].split(' ').filter { it.isNotBlank() }.map { k -> Kin(k[0], k.drop(1).trimEnd('?', '=').toInt(), '?' in k, '=' in k) }) }) }
    fun read(s: java.io.InputStream): Data = parse(GZIPInputStream(s).bufferedReader().use { it.readText() })
    private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: read(ctx.assets.open("who.tsvz")).also { kept = it }
    const val SOURCE = "J. A. Coleman, The Dictionary of Mythology (2007)"
}
