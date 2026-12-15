package net.magnum.core

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Study system: flashcard decks built from the apps' own data (letters, the Tree, Liber 777 columns, Goetia, mansions,
 * Olympic spirits, runes, scripts...), reviewed with spaced repetition (SM-2, the SuperMemo 2 algorithm used by early Anki),
 * multiple-choice quizzes drawn from the same decks, and a curriculum whose modules unlock by mastery (or all at once in
 * no-pressure mode). Every card carries its source so an answer can be checked against the book.
 */
object Study {

    // ---------------- cards and decks ----------------
    /** [font] names a script font for the front ("enochian", "theban", ...); empty = normal text. */
    data class Card(val id: String, val deck: String, val front: String, val back: String, val note: String = "", val source: String = "", val font: String = "", val rtl: Boolean = false)
    data class Deck(val key: String, val title: String, val area: String, val about: String, val cards: List<Card>)

    private val SIGNS = net.magnum.core.SIGNS
    private val SIGN_GLYPH = SIGN_GLYPHS
    private val ELEMENT = listOf("Fire", "Earth", "Air", "Water")
    private val MODALITY = listOf("Cardinal", "Fixed", "Mutable")
    private val TRAD_RULER = listOf("Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter")
    private val PLANETS = net.magnum.core.CHALDEAN
    private val PLANET_GLYPH = listOf("♄", "♃", "♂", "☉", "♀", "☿", "☽")
    private val METAL = listOf("Lead", "Tin", "Iron", "Gold", "Copper", "Quicksilver", "Silver")
    private val DAY = listOf("Saturday", "Thursday", "Tuesday", "Sunday", "Friday", "Wednesday", "Monday")
    private val SQUARE = listOf(3, 4, 5, 6, 7, 8, 9)
    /** Agrippa, Three Books II.22: intelligence and spirit of each planetary square (spellings as in the 1651 English, Golden Dawn usage). */
    private val INTEL = listOf("Agiel", "Iophiel", "Graphiel", "Nachiel", "Hagiel", "Tiriel", "Malcha betharsithim hed beruah schehakim")
    private val SPIRIT = listOf("Zazel", "Hismael", "Barzabel", "Sorath", "Kedemel", "Taphthartharath", "Schedbarschemoth Schartathan")

    private const val AGRIPPA = "Agrippa, Three Books II.22 (planetary squares)"
    private const val TRAD = "traditional astrology (Ptolemaic rulerships)"

    fun staticDecks(): List<Deck> = buildList {
        add(Deck("hebrew", "Hebrew letters", "Languages", "Glyph to name, sound and value (standard gematria).",
            Lang.HEBREW.map { l -> Card("heb-${l.name}", "hebrew", l.glyph.toString(), "${l.name} · ${l.latin} · ${l.value}" + (l.finalGlyph?.let { " (final $it = ${l.finalValue})" } ?: ""), source = "standard Hebrew alphabet and mispar hechrachi", rtl = true) }))
        add(Deck("hebrew_value", "Hebrew letter values", "Languages", "Letter name to its number.",
            Lang.HEBREW.map { l -> Card("hebv-${l.name}", "hebrew_value", l.name, "${l.value}") }))
        add(Deck("greek", "Greek letters", "Languages", "Letter to name and isopsephy value.",
            Lang.GREEK.map { g -> Card("grk-${g.name}", "greek", "${g.upper} ${g.lower}", "${g.name} · ${g.latin} · ${g.value}", source = "Greek alphabet with isopsephy values") }))
        add(Deck("sephiroth", "The Sephiroth", "Qabalah", "Number on the Tree to the Sephirah.",
            TreeOfLife.SEPHIROTH.mapIndexed { i, s -> Card("seph-${i + 1}", "sephiroth", "Sephirah ${i + 1}", s) }))
        add(Deck("paths", "Paths and letters", "Qabalah", "Path number to its Hebrew letter and the Sephiroth it joins.",
            TreeOfLife.PATHS.toSortedMap().map { (p, ab) -> Card("path-$p", "paths", "Path $p", "${TreeOfLife.LETTERS[p - 11]} · ${TreeOfLife.SEPHIROTH[ab.first - 1]} – ${TreeOfLife.SEPHIROTH[ab.second - 1]}", source = "Golden Dawn Tree of Life (Liber 777 col. XII)") }))
        add(Deck("zodiac", "The zodiac", "Astrology", "Sign to element, modality and traditional ruler.",
            SIGNS.mapIndexed { i, s -> Card("sign-$s", "zodiac", "${SIGN_GLYPH[i]} $s", "${ELEMENT[i % 4]} · ${MODALITY[i % 3]} · ruled by ${TRAD_RULER[i]}", source = TRAD) }))
        add(Deck("planets", "The seven planets", "Planetary magick", "Planet to day, metal and the size of its square.",
            PLANETS.mapIndexed { i, p -> Card("pl-$p", "planets", "${PLANET_GLYPH[i]} $p", "${DAY[i]} · ${METAL[i]} · square of ${SQUARE[i]}", source = "$AGRIPPA; days and metals traditional") }))
        add(Deck("intelligences", "Intelligences and spirits of the planets", "Planetary magick", "Planet to the intelligence and spirit of its square.",
            PLANETS.mapIndexed { i, p -> Card("int-$p", "intelligences", "${PLANET_GLYPH[i]} $p", "Intelligence: ${INTEL[i]} · Spirit: ${SPIRIT[i]}", source = AGRIPPA) }))
        add(Deck("runes", "Elder Futhark", "Runes", "Rune to name and sound value.",
            Runes.FUTHARK.map { r -> Card("rune-${r.name}", "runes", r.glyph, "${r.name} · ${r.sound} · ${Runes.AETTIR[r.aett]} ${r.inAett}", source = "Elder Futhark order and aettir") }))
        add(Deck("trigrams", "I Ching trigrams", "Divination", "Trigram lines (bottom to top, yang = 1) to its name.",
            IChing.TRIGRAM_LINES.map { (n, ls) -> Card("tri-$n", "trigrams", ls.reversed().joinToString("\n") { if (it == 1) "━━━━━" else "━━ ━━" }, n, source = "King Wen trigrams") }))
    }

    /** Decks drawn from the content database (Liber 777 columns, Goetia, lunar mansions, Olympic spirits). */
    fun dbDecks(core: CoreDb): List<Deck> = buildList {
        val cols = listOf("V" to "God-names (Assiah)", "VI" to "Heavens of Assiah", "XIV" to "Tarot attributions", "XV" to "King scale colours",
            "XIX" to "Egyptian gods", "XXXIV" to "Greek gods", "XXXV" to "Roman gods", "XXXVIII" to "Animals", "XXXIX" to "Plants", "XL" to "Precious stones",
            "XLI" to "Magical weapons", "XLII" to "Perfumes")
        val rows = runCatching { core.t777Rows() }.getOrDefault(emptyList()).filter { it.first.trimEnd(' ', 'b', 'i', 's').toIntOrNull()?.let { n -> n in 1..32 } == true }
        val byRow = rows.associate { (k, label) -> k to (label to runCatching { core.t777Row(k) }.getOrDefault(emptyList())) }
        for ((c, title) in cols) {
            val cards = byRow.mapNotNull { (k, v) -> val (label, cells) = v
                val cell = cells.firstOrNull { it[0] == c } ?: return@mapNotNull null
                val value = cell[2].trim(); if (value.isBlank() || value == "—" || value == "-") return@mapNotNull null
                Card("777-$c-$k", "777_$c", label.removePrefix("Key Scale ").replace("(", "· ").removeSuffix(")"), value, source = "Liber 777 col. $c" + (cell.getOrNull(3)?.takeIf { it.isNotBlank() }?.let { ", p. $it" } ?: "")) }
            if (cards.size >= 5) add(Deck("777_$c", "777: $title", "Liber 777", "Key scale row to column $c ($title).", cards))
        }
        val goe = runCatching { core.goetia() }.getOrDefault(emptyList())
        if (goe.isNotEmpty()) {
            add(Deck("goetia_names", "Goetia: the 72 spirits", "Solomonic", "Number to name, as in the Lesser Key (Mathers 1904).",
                goe.map { g -> Card("goe-${g[0]}", "goetia_names", "Spirit ${g[0]}", g[1], source = "The Goetia (Mathers/Crowley 1904)") }))
            val rankRx = Regex("\\b(King|Duke|Prince|Marquis|Marquess|President|Earl|Count|Knight)\\b")
            val legRx = Regex("(\\d+) Legions")
            add(Deck("goetia_rank", "Goetia: ranks and legions", "Solomonic", "Spirit to its rank and number of legions, as printed.",
                goe.mapNotNull { g -> val rank = rankRx.find(g[2])?.value ?: return@mapNotNull null
                    Card("goer-${g[0]}", "goetia_rank", g[1], rank + (legRx.find(g[2])?.groupValues?.get(1)?.let { " · $it legions" } ?: ""), source = "The Goetia (Mathers/Crowley 1904), spirit ${g[0]}") }))
        }
        val mans = (1..28).mapNotNull { n -> runCatching { core.mansion(n) }.getOrNull()?.firstOrNull { it[1] == "name" }?.let { r -> Card("man-$n", "mansions", "Lunar mansion $n", r[2], source = r[0]) } }
        if (mans.size >= 20) add(Deck("mansions", "Lunar mansions", "Astrology", "Number to the mansion's name.", mans))
        // Added 7 Dec 2026 (prompt audit gap 24): the 72 Shem angels, the 36 decans, the 16 geomantic figures, the 64 hexagrams.
        val shem = runCatching { core.skinnerList("shem_ha_mephorash_72", "angel name") }.getOrDefault(emptyMap())
        val shemDeg = runCatching { core.skinnerList("shem_ha_mephorash_72", "degrees ruled (quinance of the zodiac from 0 Aries)") }.getOrDefault(emptyMap())
        val shemPs = runCatching { core.skinnerList("shem_ha_mephorash_72", "Psalm verse reference (KJV numbering)") }.getOrDefault(emptyMap())
        if (shem.size >= 60) add(Deck("shem", "Shem ha-Mephorash: the 72 angels", "Qabalah", "Number to angel, with the quinance and the Psalm verse.",
            shem.toSortedMap().map { (n, a) -> Card("shem-$n", "shem", "Angel $n of the 72", a, listOfNotNull(shemDeg[n]?.let { "quinance $it" }, shemPs[n]?.let { "Psalm $it" }).joinToString(" · "), "Skinner, Complete Magician's Tables (Shem list)") }))
        val decs = (0 until 36).mapNotNull { i -> runCatching { core.decan(i) }.getOrNull()?.let { d ->
            Card("dec-$i", "decans", d.name + " (${i % 3 * 10}°-${i % 3 * 10 + 10}° ${SIGNS[i / 3]})", "${d.ruler} · ${d.tarot}", listOfNotNull(d.goetiaDay.ifBlank { null }?.let { "Goetia by day: $it" }, d.goetiaNight.ifBlank { null }?.let { "by night: $it" }).joinToString(" · "), "Golden Dawn decans (Chaldean order of rulers)") } }
        if (decs.size >= 30) add(Deck("decans", "The 36 decans", "Astrology", "Decan to its ruler and small card.", decs))
        val geo = runCatching { core.geoFigures() }.getOrDefault(emptyList())
        if (geo.size >= 16) add(Deck("geomancy", "Geomantic figures", "Divination", "The figure (top line first; one dot or two) to its name.",
            geo.map { (n, rows, _) -> Card("geo-$n", "geomancy", rows.joinToString("\n") { if (it == 1) "•" else "•  •" }, n, source = "Greer, The Art and Practice of Geomancy") }))
        val hex = runCatching { core.skinnerTable("Y1") }.getOrDefault(emptyList()).groupBy { it[1] }
        val hexCards = hex.mapNotNull { (e, cs) -> fun f(c: String) = cs.firstOrNull { it[2].endsWith(c) }?.get(3).orEmpty()
            val u = f("Upper Trigram"); val l = f("Lower Trigram"); val name = f("Name (Wade-Giles & Pinyin)")
            if (u.isBlank() || l.isBlank() || name.isBlank()) null else Card("hex-$u-$l", "hexagrams", "$u over $l", name, f("Literal Meaning in English") + f("Other Meanings").let { if (it.isBlank()) "" else " · $it" }, "Skinner, table Y1") }
        if (hexCards.size >= 60) add(Deck("hexagrams", "The 64 hexagrams", "Divination", "Upper and lower trigram to the hexagram's name.", hexCards.distinctBy { it.id }))
        val oly = runCatching { core.olympic() }.getOrDefault(emptyList())
        if (oly.isNotEmpty()) add(Deck("olympic", "Olympic spirits", "Planetary magick", "Spirit to planet and number of provinces (Arbatel).",
            oly.map { o -> Card("oly-${o[0]}", "olympic", o[0], "${o[1]} · ${o[2]} provinces", source = "Arbatel of Magic (1575), Aphorism 17") }))
    }

    /** Scripts typed in the vector fonts (the app draws the front in the script's font). */
    fun scriptDecks(enochian: List<Pair<String, String>>): List<Deck> = buildList {
        if (enochian.isNotEmpty()) add(Deck("enochian", "Enochian letters", "Languages", "Dee's letter to its name and Latin value.",
            enochian.map { (name, latin) -> Card("eno-$name", "enochian", latin.uppercase(), "$name · ${latin.uppercase()}", source = "Dee, Sloane MS 3188 fol. 64v", font = "enochian") }))
        val theban = "ABCDEFGHIKLMNOPQRSTVXYZ".map { it.toString() }
        add(Deck("theban", "Theban alphabet", "Languages", "Theban letter to its Latin letter.",
            theban.map { l -> Card("theb-$l", "theban", l, l, source = "Agrippa III.29 (Honorius)", font = "theban") }))
        for ((k, t) in listOf("celestial" to "Celestial writing", "malachim" to "Malachim", "passage" to "Passing of the River")) {
            add(Deck(k, t, "Languages", "$t letter to its Hebrew letter.",
                Lang.HEBREW.map { l -> Card("$k-${l.name}", k, l.glyph.toString(), "${l.name} (${l.glyph})", source = "Agrippa III.30", font = k, rtl = true) }))
        }
    }

    // ---------------- curriculum ----------------
    data class Module(val key: String, val title: String, val decks: List<String>, val needs: List<String>, val reading: String)
    val CURRICULUM = listOf(
        Module("letters", "1. The Hebrew alphabet", listOf("hebrew", "hebrew_value"), emptyList(), "Languages tab: alphabet and gematria."),
        Module("planets", "2. Planets, days and metals", listOf("planets", "zodiac"), emptyList(), "Today screen: planetary days and hours."),
        Module("tree", "3. The Tree of Life", listOf("sephiroth", "paths"), listOf("letters"), "Tree of Life screen; The Four Worlds."),
        Module("squares", "4. Planetary squares and their beings", listOf("intelligences", "olympic"), listOf("planets"), "Kamea tracer; Olympic spirits."),
        Module("tarot", "5. Tarot on the Tree", listOf("777_XIV"), listOf("tree"), "Tarot atlas; Liber 777 col. XIV."),
        Module("correspond", "6. Liber 777: the core columns", listOf("777_V", "777_VI", "777_XV", "777_XLII", "777_XL"), listOf("tree", "planets"), "Liber 777 browser."),
        Module("gods", "7. Gods of the paths", listOf("777_XIX", "777_XXXIV", "777_XXXV"), listOf("correspond"), "777 cols. XIX, XXXIV, XXXV."),
        Module("nature", "8. Plants, animals and weapons", listOf("777_XXXVIII", "777_XXXIX", "777_XLI"), listOf("correspond"), "777 cols. XXXVIII-XLI."),
        Module("mansions", "9. The lunar mansions", listOf("mansions"), listOf("planets"), "Mansions screen (Picatrix, Jackson)."),
        Module("greek", "10. Greek letters and isopsephy", listOf("greek"), emptyList(), "Languages tab."),
        Module("scripts", "11. The magical scripts", listOf("theban", "celestial", "malachim", "passage"), listOf("letters"), "Scripts writer."),
        Module("enochian", "12. Enochian letters", listOf("enochian"), emptyList(), "Enochian tab and the Calls."),
        Module("goetia", "13. The Goetia", listOf("goetia_names", "goetia_rank"), listOf("squares"), "Goetia browser and the recovered conjurations."),
        Module("runes", "14. Runes and trigrams", listOf("runes", "trigrams"), emptyList(), "Runes and I Ching screens."))

    // ---------------- scheduling (SM-2) ----------------
    data class State(val reps: Int = 0, val interval: Int = 0, val ease: Double = 2.5, val due: Long = 0, val lapses: Int = 0, val seen: Boolean = false)
    enum class Grade(val q: Int, val label: String) { AGAIN(1, "Again"), HARD(3, "Hard"), GOOD(4, "Good"), EASY(5, "Easy") }

    /** SM-2: quality < 3 resets the repetitions; intervals 1, 6, then interval x ease; ease moves by 0.1 - (5-q)(0.08 + (5-q)0.02), floor 1.3.
     *  Easy adds a 1.3x bonus to the interval (as Anki does); Hard keeps the interval growing at 1.2x without the ease. */
    fun schedule(s: State, g: Grade, today: Long): State {
        val q = g.q
        val ease = max(1.3, s.ease + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
        if (q < 3) return State(0, 1, ease, today + 1, s.lapses + (if (s.reps > 0) 1 else 0), true)
        val reps = s.reps + 1
        val base = when (reps) { 1 -> 1; 2 -> 6; else -> (s.interval * (if (g == Grade.HARD) 1.2 else s.ease)).roundToInt() }
        val interval = max(1, if (g == Grade.EASY) (base * 1.3).roundToInt().coerceAtLeast(if (reps == 1) 4 else base + 1) else base)
        return State(reps, interval, ease, today + interval, s.lapses, true)
    }
    fun preview(s: State, today: Long): Map<Grade, Int> = Grade.values().associateWith { (schedule(s, it, today).due - today).toInt() }
    fun mastered(s: State) = s.interval >= 21

    // ---------------- storage ----------------
    class Store(private val ctx: Context) {
        private val p = ctx.getSharedPreferences("study_state", Context.MODE_PRIVATE)
        fun state(id: String): State = p.getString("c:$id", null)?.let { t -> runCatching { val o = JSONObject(t)
            State(o.getInt("r"), o.getInt("i"), o.getDouble("e"), o.getLong("d"), o.optInt("l"), true) }.getOrNull() } ?: State()
        fun save(id: String, s: State, g: Grade, today: Long) {
            p.edit().putString("c:$id", JSONObject().put("r", s.reps).put("i", s.interval).put("e", s.ease).put("d", s.due).put("l", s.lapses).toString())
                .putInt("log:$today", p.getInt("log:$today", 0) + 1).putInt("ok:$today", p.getInt("ok:$today", 0) + (if (g != Grade.AGAIN) 1 else 0)).apply()
        }
        fun activeDecks(): Set<String> = p.getStringSet("active", null) ?: setOf("hebrew", "planets", "zodiac", "sephiroth")
        fun setActive(keys: Set<String>) = p.edit().putStringSet("active", keys).apply()
        var newPerDay: Int get() = p.getInt("new_per_day", 10); set(v) { p.edit().putInt("new_per_day", v).apply() }
        var noPressure: Boolean get() = p.getBoolean("no_pressure", true); set(v) { p.edit().putBoolean("no_pressure", v).apply() }
        fun newToday(today: Long) = p.getInt("new:$today", 0)
        fun countNew(today: Long) = p.edit().putInt("new:$today", newToday(today) + 1).apply()
        fun log(days: Int, today: Long): List<Triple<Long, Int, Int>> = (0 until days).map { d -> val day = today - d; Triple(day, p.getInt("log:$day", 0), p.getInt("ok:$day", 0)) }.reversed()
    }

    /** Today's queue: due cards first (oldest due first), then up to the daily allowance of new cards. */
    fun queue(decks: List<Deck>, store: Store, today: Long): List<Card> {
        val active = store.activeDecks(); val all = decks.filter { it.key in active }.flatMap { it.cards }
        val due = all.map { it to store.state(it.id) }.filter { (_, s) -> s.seen && s.due <= today }.sortedBy { it.second.due }.map { it.first }
        val allowance = (store.newPerDay - store.newToday(today)).coerceAtLeast(0)
        val fresh = all.filter { !store.state(it.id).seen }.take(allowance)
        return due + fresh
    }
    fun deckMastery(d: Deck, store: Store): Float = if (d.cards.isEmpty()) 0f else d.cards.count { mastered(store.state(it.id)) }.toFloat() / d.cards.size
    fun moduleMastery(m: Module, decks: Map<String, Deck>, store: Store): Float {
        val cs = m.decks.mapNotNull { decks[it] }.flatMap { it.cards }; return if (cs.isEmpty()) 0f else cs.count { mastered(store.state(it.id)) }.toFloat() / cs.size
    }
    fun unlocked(m: Module, decks: Map<String, Deck>, store: Store): Boolean =
        store.noPressure || m.needs.all { n -> CURRICULUM.firstOrNull { it.key == n }?.let { moduleMastery(it, decks, store) >= 0.6f } ?: true }

    // ---------------- quiz ----------------
    data class Question(val card: Card, val options: List<String>, val answer: Int)
    /** Four options: the right back and three other backs from the same deck (distinct). */
    fun quiz(d: Deck, n: Int, rnd: java.util.Random = java.util.Random()): List<Question> {
        val backs = d.cards.map { it.back }.distinct(); if (backs.size < 4) return emptyList()
        return d.cards.shuffled(rnd).take(n).map { c ->
            val opts = (listOf(c.back) + backs.filter { it != c.back }.shuffled(rnd).take(3)).shuffled(rnd)
            Question(c, opts, opts.indexOf(c.back)) }
    }

    // ---------------- export ----------------
    /** Tab-separated, importable into Anki (front, back, tags). */
    fun exportTsv(decks: List<Deck>): String = buildString {
        append("#separator:tab\n#html:false\n#tags column:3\n")
        decks.forEach { d -> d.cards.forEach { c -> append(c.front.replace('\t', ' ').replace("\n", " / ")).append('\t')
            .append((c.back + if (c.source.isNotBlank()) " [${c.source}]" else "").replace('\t', ' ').replace("\n", " / ")).append('\t').append("magus::${d.key}").append('\n') } }
    }
    fun today(): Long = LocalDate.now().toEpochDay()
}
