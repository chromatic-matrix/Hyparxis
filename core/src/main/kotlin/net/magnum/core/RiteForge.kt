package net.magnum.core

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * The rite designer: one working drawn together from everything the app holds. The owner gives the aim, whether it draws toward him or sends away,
 * the planet and the methods; the designer gathers, each with its source: why that planet (Agrippa's planetary tables, the Key of Solomon's pentacles,
 * 777), when (the election engine over three weeks, each window tested by The Magus's Moon rules, Solomon's lunar days, the mansion and the critical
 * days after), the matter (colours, metal, stones, plants, incense, oil, number), the words (Orphic hymn, psalms by use, the Heptameron's angels), the
 * seals (square, pentacles), what his books say of each chosen method (full-text search of the mined records), his own chart's state of that planet,
 * and the order of the rite. Lines the app joins itself are marked as its own. Nothing here says a working will succeed: it lays out what the books teach.
 */
object RiteForge {
    enum class Method(val label: String, val find: String, val own: String) {
        CANDLE("Candle", "candle taper", "Dress and light the candle in the planet's hour."),
        CORD("Cord and knots", "knot cord thread", "Tie the knots while speaking the aim; keep or release the cord as your books direct."),
        PRAYER("Spoken prayer", "prayer petition oration", "Speak the petition aloud, facing the planet's quarter if your books give one."),
        HYMN("Hymn and offering", "hymn offering libation", "Recite the planet's hymn over its incense."),
        PSALM("Psalm", "psalm", "Recite the psalm the count your books give."),
        TALISMAN("Talisman", "talisman", "Make and consecrate the talisman within the window."),
        AMULET("Amulet", "amulet phylactery lamella", "Make the amulet to keep the named thing away."),
        SQUARE("Magic square", "square kamea wafq", "Draw the planet's square, or your statement's own square, in the window."),
        SIGIL("Statement sigil", "sigil", "Write the statement with its binding, reduce it and charge the sigil."),
        INCENSE("Incense and oil", "incense suffumigation anoint oil", "Burn the planet's incense and anoint with its oil."),
        WASH("Washing", "bath lustration ablution wash", "Wash before the work as your books direct."),
        MEDITATION("Meditation and pathworking", "meditation visualization pathworking", "Hold the planet's image in the mind for the count of its number.") }
    data class Line(val text: String, val source: String = "", val warn: Boolean = false, val own: Boolean = false)
    data class Part(val title: String, val lines: List<Line>)
    data class Match(val planet: String, val score: Int, val hits: List<Line>)
    data class Window(val e: Election, val fit: MoonRules.Fitness, val age: Int, val solomon: Boolean, val conjure: Boolean, val mansion: Int, val mansionName: String, val mansionFor: String, val days: List<CriticalDays.Day>, val moonAspect: String = "")
    class Plan(val intent: String, val drawing: Boolean, val planet: String, val methods: List<Method>, val parts: List<Part>, val windows: List<Window>)
    val PLANETS = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    private val ROW = mapOf("Saturn" to "32", "Jupiter" to "21", "Mars" to "27", "Sun" to "30", "Venus" to "14", "Mercury" to "12", "Moon" to "13")
    private val STOP = setOf("with", "that", "this", "from", "have", "want", "need", "more", "into", "them", "their", "will", "would", "should", "about", "make", "help", "bring", "give", "keep", "find", "over", "your", "mine", "very", "much", "some", "what", "when", "where", "which", "being", "become", "better", "good")
    fun words(s: String) = Regex("[a-z]{4,}").findAll(s.lowercase()).map { it.value }.filter { it !in STOP }.map { stem(it) }.distinct().toList()
    private fun stem(w: String) = w.removeSuffix("ing").removeSuffix("ness").removeSuffix("ies").removeSuffix("es").removeSuffix("ed").removeSuffix("s").let { if (it.length >= 4) it else w }
    private fun latin(v: String) = v.replace(Regex("[\\u0590-\\u05ff]+"), "").replace(Regex("\\(\\s*\\d+\\s*\\)"), "").replace(Regex("\\[\\[.*?]]"), "").replace(Regex("\\s+"), " ").trim(' ', ',', ';')
    private val F: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm"); private val HM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm"); private val DM: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM HH:mm")

    /** What each planet's own tables say that touches the words of the aim, most matches first; every hit keeps its source. */
    fun rank(core: CoreDb, intent: String): List<Match> { val w = words(intent); val pent = runCatching { core.pentacles() }.getOrDefault(emptyList())
        return PLANETS.map { p -> val hits = ArrayList<Line>(); var score = 0; val a = core.planetAttrs(p)
            fun test(text: String, src: String, weight: Int) { if (text.isBlank()) return; val t = text.lowercase(); val n = w.count { t.contains(it) }; if (n > 0) { score += n * weight; hits += Line(text.trim(), src) } }
            a["agrippa_table_fortunate"]?.split(';')?.forEach { test(it, "Agrippa II.22, p. ${a["agrippa_table_pages"].orEmpty()}", 3) }
            core.t777Row(ROW.getValue(p)).firstOrNull { it[0] == "XLV" }?.let { test(latin(it[2]), "777 col. XLV, p. ${it[3]}", 2) }
            pent.filter { it.planet == p && it.flag.isBlank() }.forEach { x -> test(x.mathers?.optString("purpose").orEmpty(), "Key of Solomon, pentacle ${x.num} of $p", 2) }
            test(a["Study subjects"].orEmpty(), "the planet page of the app", 1)
            Match(p, score, hits.take(6)) }.sortedByDescending { it.score } }

    fun windows(eng: AstroEngine, core: CoreDb, planet: String, drawing: Boolean, from: ZonedDateTime, days: Int = 21, take: Int = 3): List<Window> =
        Elections.find(eng, planet, drawing, from, days).take(take).mapIndexed { i, e -> val mid = e.hour.start.plusMinutes(java.time.Duration.between(e.hour.start, e.hour.end).toMinutes() / 2)
            val m = eng.moon(mid); val (age, _) = MoonRules.age(eng, mid); val rows = runCatching { core.mansion(m.mansion) }.getOrDefault(emptyList())
            Window(e, MoonRules.fit(eng, mid, planet.takeIf { it != "Moon" }), age, MoonRules.solomonGood(age), MoonRules.mayConjure(age, m.waxing), m.mansion, rows.firstOrNull { it[1] == "name" }?.get(2) ?: m.mansionName,
                rows.firstOrNull { it[1].startsWith("workings (beneficial)") }?.get(2).orEmpty(), if (i == 0) runCatching { CriticalDays.from(eng, e.hour.start) }.getOrDefault(emptyList()) else emptyList(),
                if (planet == "Moon") "" else { val t = eng.time(mid); val sp = kotlin.math.abs(((eng.longitude(planet, t) - eng.longitude("Moon", t) + 540) % 360) - 180)
                    listOf(60.0 to "sextile (good)", 120.0 to "trine (good)", 90.0 to "square (hold back)", 180.0 to "opposition (hold back)", 0.0 to "conjunction").firstOrNull { kotlin.math.abs(sp - it.first) <= 6.0 }?.second ?: "no aspect within 6°" }) }

    fun plan(ctx: android.content.Context, eng: AstroEngine, intent: String, drawing: Boolean, planet: String, methods: List<Method>, now: ZonedDateTime): Plan { val core = CoreDb.get(ctx)
        val rr = runCatching { RiteRules.load(ctx) }.getOrNull(); val wds = words(intent)
        val a = core.planetAttrs(planet); val row = core.t777Row(ROW.getValue(planet)).associate { it[0] to (latin(it[2]) to it[3]) }; val parts = ArrayList<Part>()
        fun r(col: String, label: String) = row[col]?.takeIf { it.first.isNotBlank() }?.let { Line("$label: ${it.first}", "777 col. $col, p. ${it.second}") }
        fun at(key: String, label: String = key) = a[key]?.takeIf { it.isNotBlank() }?.let { Line("$label: $it", "the planet page of the app") }
        val num = a["Planetary number"]?.trim()?.toIntOrNull() ?: a["agrippa_table_square"]?.toIntOrNull() ?: 7
        // 1. the aim
        parts += Part("The aim", listOf(Line(intent.trim().ifBlank { "(no aim written yet)" }), Line(if (drawing) "This draws toward you: the growing Moon is sought." else "This sends away: the waning Moon is sought.", core.electBasis("PHASE").firstOrNull()?.let { "${it.first}, p. ${it.second}" } ?: "the election rules of your books"),
            Line("Write the aim as one plain sentence in the present tense. If a statement sigil is part of the working, the binding \"so mote it be and no harm done\" closes the statement there and nowhere else.", own = true)) +
            (rr?.rulesFor("ETHICS", 4)?.map { Line("${it.topic.replaceFirstChar { c -> c.uppercase() }}: ${it.rule}", it.source) } ?: emptyList()) +
            (rr?.rules?.filter { (it.topic.contains("wording") || it.topic.contains("state the desire") || it.topic.contains("affirmation")) && !it.book.contains("Miraculous") }?.take(4)?.map { Line("${it.topic.replaceFirstChar { c -> c.uppercase() }}: ${it.rule}", it.source) } ?: emptyList()))
        // 2. the power
        val why = rank(core, intent).firstOrNull { it.planet == planet }?.hits.orEmpty()
        val hd = core.heptDay(planet); val olym = runCatching { core.olympic().firstOrNull { it.getOrNull(1) == planet }?.get(0) }.getOrNull()
        parts += Part("The power called: $planet", (if (why.isEmpty()) listOf(Line("None of this planet's own tables uses the words of your aim; it stands by your choice.", own = true)) else why.map { Line("Its table gives: ${it.text}", it.source) }) + listOfNotNull(
            core.sephirahOf(planet)?.let { Line("Sphere: ${it.first}", "the Tree in the app") }, r("XXXIV", "Greek gods"), r("XIX", "Egyptian gods"), r("XXXV", "Roman gods"), r("CXCIV", "Intelligence"), r("CXCIII", "Spirit"),
            olym?.let { Line("Olympic spirit: $it", "Arbatel") }, hd?.let { Line("Day ${it["day"]}: angels ${it["angels"]} King of the air ${it["air_king"]} Wind: ${it["wind"]}", "Heptameron") }, r("XLV", "Magical power"), r("L", "Virtue or vice")))
        // 3. when
        val ws = runCatching { windows(eng, core, planet, drawing, now) }.getOrDefault(emptyList())
        parts += Part("When", if (ws.isEmpty()) listOf(Line("No hour of $planet could be worked out for the next three weeks.", warn = true)) else ws.flatMapIndexed { i, w -> val bad = w.fit.checks.filter { it.pass == false }
            listOf(Line("${if (i == 0) "Best" else if (i == 1) "Second" else "Third"}: ${w.e.hour.start.format(F)} to ${w.e.hour.end.format(HM)}, score ${w.e.score}. " + w.e.reasons.joinToString("; ") + ".", "the election engine; rules under Cosmos, Elections"),
                Line(if (w.e.cautions.isEmpty()) "No caution against this hour." else "Against it: " + w.e.cautions.joinToString("; ") + ".", "", warn = w.e.cautions.isNotEmpty()),
                Line(if (w.fit.fit) "The Moon is fit for a work." else "The Moon fails ${bad.size} test${if (bad.size == 1) "" else "s"}: " + bad.joinToString("; ") { it.label.lowercase() } + ".", "Barrett, The Magus, pp. 132-133", warn = !w.fit.fit),
                Line("Day ${w.age} of the Moon: ${if (w.solomon) "a good day" else "not a good day"} by Solomon's list" + (if (w.conjure) "; a day on which conjuration is allowed" else "") + ".", "Summa Sacre Magice p. 155; Liber Terribilis p. 16", warn = !w.solomon),
                Line("Mansion ${w.mansion}, ${w.mansionName}" + (if (w.mansionFor.isNotBlank()) ": good for ${w.mansionFor}" else "") + ".", "Picatrix 1.4")) +
                (if (w.moonAspect.isNotBlank()) listOf(Line("$planet to the Moon in that hour: ${w.moonAspect}. Act in the hours of a planet in good aspect to the Moon; hold back when it is in bad aspect.", "New Dictionary of Astrology p. 48", warn = w.moonAspect.contains("hold back"))) else emptyList()) } +
            (ws.firstOrNull()?.days?.takeIf { it.isNotEmpty() }?.let { d -> listOf(Line("After the best hour, the days to watch: " + d.filter { it.critical }.joinToString(", ") { it.at.format(DM) } + ". Favourable turns: " + d.filter { it.favourable }.joinToString(", ") { it.at.format(DM) } + ".", "New Dictionary of Astrology p. 9")) } ?: emptyList()) +
            (rr?.rulesFor("TIMING", 5)?.filter { !it.topic.contains("sabbat", true) && !it.topic.contains("handfast", true) }?.map { Line("Your books on timing: ${it.rule}", it.source) } ?: emptyList()))
        // 4. the matter
        parts += Part("The matter", listOfNotNull(at("Colours: King scale / Queen scale / common", "Colours (King scale / Queen scale / common)"), at("Metal"), at("Stones"), r("XL", "Stones"), r("XXXIX", "Plants"), at("Incense"), r("XLII", "Perfumes"), hd?.get("perfume")?.takeIf { it.isNotBlank() }?.let { Line("Perfume of the day: $it", "Heptameron") },
            at("Essential oil / anointing", "Oil"), at("Candle"), r("XLI", "Magical weapons"), r("XXXVIII", "Animals"), Line("Number: $num", "Agrippa II.22"),
            r("XLII", "")?.takeIf { it.text.contains("lood", true) || it.text.contains("vil", true) }?.let { Line("Some perfumes 777 lists for this planet are foul or unsafe to burn; choose from the rest.", warn = true, own = true) }))
        runCatching { val wd = words(intent); val st = Oracle.load(ctx).of("stones").map { c -> c to (wd.count { c.field("Powers").lowercase().contains(it) || c.field("Listed under the intention").lowercase().contains(it) } * 2 + if (c.field("Planet").contains(planet)) 1 else 0) }.filter { it.second > 0 }.sortedByDescending { it.second }.take(5)
            if (st.isNotEmpty()) parts[parts.lastIndex] = Part("The matter", parts.last().lines + st.map { (c, _) -> Line("Stone: ${c.title} (${c.field("Energy").lowercase()}; ${c.field("Planet")}; ${c.field("Element")}): ${c.field("Powers").ifBlank { c.field("Powers and uses") }}", c.fields.firstOrNull { it.name == "Powers" }?.source ?: "Cunningham, Encyclopedia of Crystal, Gem and Metal Magic") }) }
        rr?.things(wds)?.takeIf { it.isNotEmpty() }?.let { th -> val mi = parts.indexOfFirst { it.title == "The matter" }
            parts[mi] = Part("The matter", parts[mi].lines + th.filter { it.kind != "Angel" }.map { Line("${it.kind}: ${it.name}: ${it.use}", it.source) })
            th.filter { it.kind == "Angel" }.takeIf { it.isNotEmpty() }?.let { an -> val pi = parts.indexOfFirst { it.title.startsWith("The power called") }
                if (pi >= 0) parts[pi] = Part(parts[pi].title, parts[pi].lines + an.map { Line("An angel your books name for this need: ${it.name}: ${it.use}", it.source) } + Line("These angels are listed by need, not by $planet; each book has its own way of calling them, and a rite keeps to one way.", own = true)) } }
        // 5. the words
        val hymn = core.hymnForPlanet(planet); val ps = runCatching { core.psalmUses() }.getOrDefault(emptyList()); val w = words(intent)
        val hitPs = ps.filter { !it.flagged }.map { u -> u to w.count { u.need.lowercase().contains(it) } }.filter { it.second > 0 }.sortedByDescending { it.second }.distinctBy { it.first.psalm }.take(5)
        parts += Part("The words", listOfNotNull(hymn?.let { Line("Orphic hymn ${it[0]}, ${it[1]}" + (if (it.getOrNull(3).orEmpty().isNotBlank() && it[3] != "none stated") ", with ${it[3]}" else "") + ". The full text is under Recitation.", "Dunn, The Orphic Hymns, pp. ${it.getOrNull(8).orEmpty()}") },
            at("Psalm", "Psalm of the planet"), at("Greek vowel to tone", "Vowel"), hd?.let { Line("The conjuration of ${it["day"]} begins: " + it["english"].orEmpty().take(140).trimEnd() + "… (whole in the Heptameron circle tool)", it["source"].orEmpty().take(80)) }) +
            hitPs.map { (u, _) -> Line("Psalm ${u.psalm}${if (u.verses.isNotBlank()) " (${u.verses})" else ""}: ${u.need}", "${u.book}${if (u.page.isNotBlank()) ", p. ${u.page}" else ""}") } +
            (rr?.worksFor("PRAYER", wds, 3)?.map { Line("A prayer for this need in your books: ${it.name}" + (if (it.purpose.isNotBlank()) ", for ${it.purpose.lowercase().trimEnd('.')}" else "") + (if (it.timing.isNotBlank() && it.timing != "not stated") ". ${it.timing}" else "") + ". The book has the words.", it.source) } ?: emptyList()) +
            listOf(Line("Your own words: a statement of the aim, a call to the power by the names above, and a charge for each act of the working. The composer writes these in full when you ask.", own = true)))
        // 6. the seals
        val pent = runCatching { core.pentacles() }.getOrDefault(emptyList()).filter { it.planet == planet }
        val bestPent = pent.map { p -> p to w.count { (p.mathers?.optString("purpose").orEmpty() + " " + p.title).lowercase().contains(it) } }.sortedByDescending { it.second }.take(3)
        parts += Part("The seals", listOfNotNull(a["agrippa_table_square"]?.let { Line("Square of $planet: $it by $it; each line ${a["agrippa_table_line"]}, the whole ${a["agrippa_table_total"]}. On ${a["agrippa_table_material"].orEmpty()}.", "Agrippa II.22, p. ${a["agrippa_table_pages"].orEmpty()}") }) +
            bestPent.map { (p, n) -> Line("Pentacle ${p.num} of $planet, ${p.title}: ${p.mathers?.optString("purpose").orEmpty()}" + (if (n == 0) " (no word of your aim; listed as this planet's)" else ""), "Key of Solomon (Mathers), p. ${p.mathers?.optString("page").orEmpty()}" + (if (p.flag.isNotBlank()) "; ${p.flag}" else ""), warn = p.flag.isNotBlank()) } +
            listOf(Line("The Talisman designer draws the square, seal and characters exactly; the Square maker makes a square for the number of your own statement or name.", own = true)))
        // 7. each method, from the books
        fun find(terms: List<String>, with: List<String>, kinds: List<String>, most: Int): List<MinedLibrary.Item> { val out = LinkedHashMap<Long, MinedLibrary.Item>()
            for (t in terms) { for (x in with.ifEmpty { listOf("") }) { if (out.size >= most) break; runCatching { MinedLibrary.match(core, if (x.isBlank()) "$t*" else "$t* $x*", kinds, most) }.getOrDefault(emptyList()).forEach { if (out.size < most) out.putIfAbsent(it.id, it) } } }
            return out.values.toList() }
        methods.forEach { m -> val terms = m.find.split(' ')
            val found = find(terms, listOf(planet.lowercase()) + w.take(4), listOf("timing", "theory", "correspondence", "materia", "rule"), 6).ifEmpty { if (rr?.rulesFor(m.name).isNullOrEmpty()) find(terms, emptyList(), listOf("rule", "timing", "theory"), 6) else emptyList() }
            val rules = rr?.rulesFor(m.name).orEmpty(); val work = rr?.workFor(m.name, wds)
            parts += Part("Method: ${m.label}", listOf(Line(m.own, own = true)) + when (m) {
                Method.CANDLE -> listOfNotNull(at("Candle", "Candle of $planet"), Line("Count: $num, the planet's number, for candles, days or repetitions where your books give no count of their own.", own = true), Line("Never leave a flame unwatched; keep cloth, oil and paper clear of it.", warn = true, own = true))
                Method.CORD -> listOf(Line("Knots: your books give nine as the usual count (below); $num is the planet's own number if you would rather tie by the planet. Cord in the planet's colour.", own = true))
                Method.TALISMAN -> runCatching { BookElections.talisman(eng, now, planet) }.getOrDefault(emptyList()).let { tw -> if (tw.isEmpty()) listOf(Line("No window in the next eight months has $planet dignified, on an angle, in its own hour and unafflicted. The book says such windows may not come for years; the hours under When are the lesser election.", "Warnock, The Celestial Way, p. 44", warn = true))
                    else tw.map { Line("Talisman window: ${it.start.format(F)} to ${it.end.format(HM)}, $planet ${it.angle}, in its ${it.dignity.joinToString(", ")}.", "Warnock, The Celestial Way, p. 44") } }
                Method.SIGIL -> listOf(Line("The Statement sigil bench reduces the sentence by the method already in the app; the binding closes the statement.", own = true))
                Method.SQUARE -> listOf(Line("Number of your aim by English letters (A=1 to Z=26): ${Lang.englishOrdinal(intent)}. The Square maker shows which orders can carry it.", own = true))
                else -> emptyList() } +
                rules.map { Line("${it.topic.replaceFirstChar { c -> c.uppercase() }}: ${it.rule}" + (if (it.why.isNotBlank()) " (${it.why})" else ""), it.source) } +
                (work?.let { w -> listOf(Line("A whole working of this kind in your books: ${w.name}" + (if (w.purpose.isNotBlank()) ", for ${w.purpose.lowercase()}" else "") + (if (w.timing.isNotBlank()) ". Timing: ${w.timing}" else "") + (if (w.materials.isNotBlank()) ". Have: ${w.materials}" else "") + ".", w.source)) +
                    w.steps.mapIndexed { i, st -> Line("   ${i + 1}. $st") } + (if (w.hazard.isNotBlank()) listOf(Line("The record names these hazards: ${w.hazard}.", warn = true)) else emptyList()) } ?: emptyList()) +
                (rr?.markedFor(m.name)?.takeIf { it.isNotEmpty() }?.let { mk -> listOf(Line("Kept apart: your books also give workings of this kind that are aimed against a person or compel one. They are in the library in full, each with its warning; the designer names them so you know them and does not build them into a rite.", warn = true, own = true)) +
                    mk.map { Line("   ${it.name}" + (if (it.purpose.isNotBlank()) ": ${it.purpose.trimEnd('.')}" else "") + ".", it.source, warn = true) } } ?: emptyList()) +
                (if (found.isEmpty() && rules.isEmpty()) listOf(Line("Your mined books, as searched, say nothing of this method yet.", own = true)) else found.filter { f -> rules.none { f.text.contains(it.rule.take(40)) } }.take(if (rules.size >= 6) 3 else 8).map { Line((if (it.name.isNotBlank()) it.name + ": " else "") + it.text.replace(Regex("\\s+"), " ").take(300), "${it.work.take(60)}${if (it.page.isNotBlank()) ", p. ${it.page}" else ""}", warn = it.flagged) })) }
        // 8. your chart
        if (Natal.isSet) runCatching { val n = Natal; val ne = AstroEngine(Place(n.placeName, n.lat, n.lon, n.BIRTH.zone)); val t = ne.time(n.BIRTH); val lon = Testimony.PLANETS.associateWith { ne.longitude(it, t) }
            val mo = Testimony.PLANETS.associateWith { ((ne.longitude(it, ne.time(n.BIRTH.plusHours(12))) - ne.longitude(it, ne.time(n.BIRTH.minusHours(12))) + 540) % 360) - 180 }
            val x = Testimony.chart(lon, mo, n.ASC, Hellenistic.isDay(n.ASC, lon.getValue("Sun"))).first { it.planet == planet }; val pr = LifeTimes.monthly(n.ASC, n.BIRTH, now)
            parts += Part("$planet in your own chart", listOfNotNull(Line("In ${SIGNS[x.sign]}, house ${x.house}" + (if (x.own.isNotEmpty()) "; its own ${x.own.joinToString(", ")}" else "; no dignity of its own there") + (if (x.joy) "; in its joy" else "") + (if (x.detriment) "; in detriment" else "") + (if (x.fall) "; in fall" else "") + ".", "George, Ancient Astrology, pp. 235, 261-263"),
                Line("Helped by ${x.helped} and harmed by ${x.harmed} of the special conditions" + (x.findings.filter { it.cancelled == null }.take(3).joinToString("; ") { (if (it.good) "bonified" else "maltreated") + " by ${it.by}" }.let { if (it.isBlank()) "." else ": $it." }), "George, pp. 440-539"),
                if (Dignities.DOMICILE_LORD[pr.yearSign] == planet) Line("$planet is lord of your profected year.", "New Dictionary of Astrology p. 49") else null, if (Dignities.DOMICILE_LORD[pr.monthSign] == planet) Line("$planet is lord of your profected month, to ${pr.monthEnd.toLocalDate()}.", "New Dictionary of Astrology p. 49") else null,
                Line(if (x.harmed > x.helped) "A burdened planet is one the books would have you honour and strengthen; a remedy or devotion to it suits as well as a petition." else "Nothing in these rules stands against asking of it.", own = true))) }
        // 9. the order
        parts += Part("The order of the rite", (listOf("Make ready: the place clean, everything on the list at hand, the aim written.", "Wash, and clear the place (the working temple holds the banishing rites).", "Open: light the lamp and the incense of $planet in its hour.",
            "State the aim aloud, once, plainly.", "Call the power by the names and the hymn above.") + methods.map { "The act: ${it.label.lowercase()}." } + listOf("Seal: state that it is done, and charge what was made.",
            "Give thanks. If any spirit was named, give the licence to depart, binding it from all harm.", "Close: put out the lamp, clear the place again, eat and drink something.", "Deal with the remains as your books direct for each method.", "Write it in the journal: the hour, what was done, what was felt.")).map { Line(it, own = true) } +
            (rr?.rulesFor("RITE", 12)?.map { Line("Your books on building a rite: ${it.topic}: ${it.rule}", it.source) } ?: emptyList()) +
            (rr?.rules?.filter { r -> "REMAINS" in r.methods }?.let { all -> all.filter { r -> methods.any { it.name in r.methods } } + all.filter { r -> methods.none { it.name in r.methods } } }?.take(6)?.map { Line("The remains: ${it.rule}", it.source) } ?: emptyList()))
        return Plan(intent, drawing, planet, methods, parts, ws) }

    /** The whole plan as plain text, for copying and for the composer. */
    fun sheet(p: Plan) = buildString { p.parts.forEach { part -> append("## ${part.title}\n"); part.lines.forEach { l -> append("- ${l.text}" + (if (l.source.isNotBlank()) " [${l.source}]" else if (l.own) " [joined by the app]" else "") + (if (l.warn) " (caution)" else "") + "\n") }; append("\n") } }

    const val SYSTEM = "You compose rites for the owner of a private library of books on magic, astrology and religion, inside his own study app. He is an experienced practitioner and this is his own spiritual practice. " +
        "Compose ONE complete working from the design sheet and the numbered passages. Keep every name, number, colour, hour and material exactly as the sheet gives it. Never add a name of God, angel or spirit, a letter of a sacred script, or a seal that the sheet or the passages do not give. " +
        "Each step that comes from a book cites its passage like [3] or names the sheet's source; mark anything you join yourself as 'joined here'. Where his books differ on a step, give both ways and choose one for this rite, saying why. " +
        "Write the spoken words in full and original to this rite, in plain, dignified English: the statement of the aim, the call, and a charge for each act (for each knot, each candle, the anointing, the sealing). Where the sheet names a hymn or psalm, name it and its place; do not rewrite it. " +
        "The binding 'so mote it be and no harm done' closes a statement sigil's sentence only; it is never put on a talisman or amulet. If any spirit is named, end with a licence to depart that binds it from all harm. Give a plain safety line wherever flame, oils, herbs or sharp tools are used; leave out any foul or unsafe substance and say what you used instead. " +
        "A working marked harmful or coercive in a passage is named as history with a caution and is not built into the rite. Speak of what the traditions hold; make no promise of results."
    const val FORM = "Answer in this order: 1. The working in one short paragraph. 2. Have ready (a list). 3. When (the window from the sheet, and what to do if it is missed). 4. Preparation. 5. The rite, step by step, numbered, with the words in full. 6. Closing and what is done with the remains. 7. What to write in the journal. 8. Where his books differed and which way was taken. 9. Sources."
}
