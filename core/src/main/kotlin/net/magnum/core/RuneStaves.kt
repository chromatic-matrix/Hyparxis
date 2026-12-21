package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Rune staves as straight strokes, the bind-rune builder and the Helm of Awe designer after Michael Kelly, Aegishjalmur: The Book of
 * Dragon Runes (2011; record ARCHIVE-BOOK-NOR-0003, in copyright: rules restated, names and rune songs exact). Data from
 * assets/rune_builder.json (tools/gen_rune_builder.py).
 *
 * STANDARD FORMS. The stroke table below is the app's own drawing of the common Elder Futhark shapes, not taken from Kelly (his table
 * prints the runes in a font the record could not read). Each rune is keyed by its Unicode character and checked against the Unicode
 * character names ([Runes.UNICODE], the RunesTest) and against the bundled Noto Sans Runic glyphs (tools/check_rune_strokes.py: each
 * drawing is closest to its own glyph among the 24). Coordinates: x across (the main stave at x = 0), y down from 0 (top) to 1 (foot).
 * A rune with [stave] = true stands on its own vertical stave; the others hang on the shared stave of a bind rune.
 */
object RuneStaves {
    data class Seg(val x1: Float, val y1: Float, val x2: Float, val y2: Float)
    data class Stave(val n: Int, val name: String, val cp: Int, val stave: Boolean, val segs: List<Seg>) { val glyph: String get() = String(Character.toChars(cp)) }

    private fun poly(vararg p: Float): List<Seg> = (0 until p.size / 2 - 1).map { Seg(p[it * 2], p[it * 2 + 1], p[it * 2 + 2], p[it * 2 + 3]) }
    private val S = Seg(0f, 0f, 0f, 1f)

    /** The 24, in Kelly's numbering (his table p. 25-26), with the Unicode code point of the same rune. */
    val TABLE: List<Stave> = listOf(
        Stave(1, "fehu", 0x16A0, true, listOf(S) + poly(0f, .28f, .45f, 0f) + poly(0f, .55f, .45f, .27f)),
        Stave(2, "uruz", 0x16A2, true, listOf(S) + poly(0f, 0f, .45f, .3f, .45f, 1f)),
        Stave(3, "thurisaz", 0x16A6, true, listOf(S) + poly(0f, .15f, .45f, .47f, 0f, .8f)),
        Stave(4, "ansuz", 0x16A8, true, listOf(S) + poly(0f, 0f, .45f, .2f) + poly(0f, .22f, .45f, .42f)),
        Stave(5, "raidho", 0x16B1, true, listOf(S) + poly(0f, 0f, .4f, .22f, 0f, .45f, .42f, 1f)),
        Stave(6, "kenaz", 0x16B2, false, poly(.32f, .2f, 0f, .45f, .32f, .7f)),
        Stave(7, "gebo", 0x16B7, false, poly(-.4f, 0f, .4f, 1f) + poly(.4f, 0f, -.4f, 1f)),
        Stave(8, "wunjo", 0x16B9, true, listOf(S) + poly(0f, 0f, .42f, .25f, 0f, .5f)),
        Stave(9, "hagalaz", 0x16BA, true, listOf(S, Seg(.5f, 0f, .5f, 1f)) + poly(0f, .3f, .5f, .7f)),
        Stave(10, "nauthiz", 0x16BE, true, listOf(S) + poly(-.3f, .35f, .3f, .62f)),
        Stave(11, "isa", 0x16C1, true, listOf(S)),
        Stave(12, "jera", 0x16C3, false, poly(-.04f, .1f, -.3f, .35f, -.04f, .6f) + poly(.04f, .4f, .3f, .65f, .04f, .9f)),
        Stave(13, "eihwaz", 0x16C7, true, listOf(S) + poly(0f, 0f, .3f, .18f) + poly(0f, 1f, -.3f, .82f)),
        Stave(14, "perthro", 0x16C8, true, listOf(S) + poly(0f, .08f, .2f, .25f, .4f, .02f) + poly(0f, .92f, .2f, .75f, .4f, .98f)),
        Stave(15, "elhaz", 0x16C9, true, listOf(S) + poly(0f, .4f, -.35f, 0f) + poly(0f, .4f, .35f, 0f)),
        Stave(16, "sowilo", 0x16CA, false, poly(.3f, 0f, -.3f, .35f, .3f, .62f, -.3f, .82f, .3f, 1f)),
        Stave(17, "tiwaz", 0x16CF, true, listOf(S) + poly(-.42f, .2f, 0f, 0f, .42f, .2f)),
        Stave(18, "berkano", 0x16D2, true, listOf(S) + poly(0f, 0f, .36f, .25f, 0f, .5f, .36f, .75f, 0f, 1f)),
        Stave(19, "ehwaz", 0x16D6, true, listOf(S, Seg(.5f, 0f, .5f, 1f)) + poly(0f, 0f, .25f, .3f, .5f, 0f)),
        Stave(20, "mannaz", 0x16D7, true, listOf(S, Seg(.5f, 0f, .5f, 1f)) + poly(0f, 0f, .5f, .55f) + poly(.5f, 0f, 0f, .55f)),
        Stave(21, "laguz", 0x16DA, true, listOf(S) + poly(0f, 0f, .42f, .16f)),
        Stave(22, "ingwaz", 0x16DC, false, poly(0f, .3f, .25f, .5f, 0f, .7f, -.25f, .5f, 0f, .3f)),
        Stave(23, "dagaz", 0x16DE, true, listOf(S, Seg(.6f, 0f, .6f, 1f)) + poly(0f, 0f, .6f, 1f) + poly(.6f, 0f, 0f, 1f)),
        Stave(24, "othila", 0x16DF, false, poly(.32f, .3f, 0f, 0f, -.32f, .3f) + poly(.32f, .3f, -.35f, 1f) + poly(-.32f, .3f, .35f, 1f)),
    )
    fun byName(name: String): Stave? = TABLE.firstOrNull { it.name.equals(name, true) || (name.equals("naudhiz", true) && it.n == 10) || (name.equals("othala", true) && it.n == 24) }

    // ---------- bind runes (Kelly pp. 109-110) ----------
    /** One rune in a bind rune: [mirror] flips it left to right, [turn] stands it upside down (Kelly names a turned elhaz a "reverse" form). */
    data class Part(val stave: Stave, val mirror: Boolean = false, val turn: Boolean = false)
    fun place(p: Part): List<Seg> = p.stave.segs.map { s ->
        fun x(v: Float) = if (p.mirror) -v else v
        fun y(v: Float) = if (p.turn) 1f - v else v
        Seg(x(s.x1), y(s.y1), x(s.x2), y(s.y2)) }

    private fun key(s: Seg): String { val a = "%.2f,%.2f".format(java.util.Locale.ROOT, s.x1, s.y1); val b = "%.2f,%.2f".format(java.util.Locale.ROOT, s.x2, s.y2); return if (a < b) "$a|$b" else "$b|$a" }
    /** The union of the parts on one shared stave, each segment once. */
    fun bind(parts: List<Part>): List<Seg> { val seen = LinkedHashMap<String, Seg>(); (listOf(S) + parts.flatMap { place(it) }).forEach { seen.putIfAbsent(key(it), it) }; return seen.values.toList() }

    /** Rune that a placed part would be read as, if its drawing equals a different rune's standard form (a mirrored or turned stave read as another). */
    fun readsAs(p: Part): Stave? { val k = place(p).map { key(it) }.toSet(); return TABLE.firstOrNull { it.n != p.stave.n && it.segs.map { s -> key(s) }.toSet() == k } }

    /** Kelly's number rule (pp. 96-97): the sum of the rune numbers and the count of staves. */
    fun numberSum(parts: List<Stave>): Pair<Int, Int> = parts.sumOf { it.n } to parts.size

    // ---------- Helm of Awe (Kelly pp. 110-111) ----------
    data class Arm(val angleDeg: Float, val length: Float, val terminal: Stave?, val mid: Stave?, val crossbars: Int)
    /**
     * Arms radiating equidistantly from one centre (4 or 8); with 8 the diagonal four may be shorter ([shortDiagonals]). A terminal rune
     * stands at the outer end of an arm (objective effects, by Kelly's rule), a mid rune at its midpoint (the subjective universe).
     * Diagonal-only 4-arm helms (Kelly's spell 1 "diagonal arms") are [diagonal] = true. Angles: 0 = up, clockwise.
     */
    fun helm(arms: Int, terminal: Stave?, mid: Stave?, crossbars: Int, shortDiagonals: Boolean = false, diagonal: Boolean = false): List<Arm> {
        require(arms == 4 || arms == 8)
        return (0 until arms).map { i -> val a = i * 360f / arms + (if (diagonal && arms == 4) 45f else 0f)
            Arm(a, if (arms == 8 && shortDiagonals && i % 2 == 1) 0.7f else 1f, terminal, mid, crossbars.coerceIn(0, 3)) }
    }
    /** Segments of a helm in a square of side 2 centred on 0: arms, crossbars and the runes (each rune's head points outward). */
    fun helmSegments(arms: List<Arm>, reach: Float = 0.92f): List<Seg> {
        val out = mutableListOf<Seg>()
        arms.forEach { a ->
            val t = Math.toRadians(a.angleDeg.toDouble()); val dx = Math.sin(t).toFloat(); val dy = -Math.cos(t).toFloat()
            val len = reach * a.length; val runeLen = 0.28f * a.length
            val armEnd = if (a.terminal != null) len - runeLen else len
            out += Seg(0f, 0f, dx * armEnd, dy * armEnd)
            // a rune drawn along the arm: its foot at [from], its head at [from + size] outward; x across the arm
            fun rune(s: Stave, from: Float, size: Float) = s.segs.forEach { g ->
                fun px(x: Float, y: Float): Pair<Float, Float> { val along = from + (1f - y) * size; val across = x * size; return (dx * along - dy * across) to (dy * along + dx * across) }
                val (x1, y1) = px(g.x1, g.y1); val (x2, y2) = px(g.x2, g.y2); out += Seg(x1, y1, x2, y2) }
            a.terminal?.let { rune(it, len - runeLen, runeLen) }
            a.mid?.let { rune(it, armEnd * 0.5f - runeLen * 0.4f, runeLen * 0.8f) }
            for (k in 1..a.crossbars) { val at = armEnd * (0.18f + 0.1f * k); val w = 0.09f * a.length
                out += Seg(dx * at + dy * w, dy * at - dx * w, dx * at - dy * w, dy * at + dx * w) }
        }
        return out
    }

    // ---------- data (assets/rune_builder.json) ----------
    data class RuneRow(val n: Int, val name: String, val sound: String, val meaning: String, val tablePage: String, val draconian: String, val draconianPage: String,
                       val posture: String, val posturePage: String, val song: List<String>, val songPage: String)
    data class Preset(val id: String, val name: String, val purpose: String, val composition: String, val runes: List<String>, val page: String,
                      val flag: List<String>, val drawable: Boolean, val whyNotDrawn: String)
    data class Rite(val name: String, val purpose: String, val pages: String, val timing: String, val steps: List<String>, val cautions: List<String>,
                    val hazard: List<String>, val flag: List<String>)
    data class Text(val text: String, val page: String)
    data class Data(val title: String, val author: String, val pageNote: String, val rights: String, val runes: List<RuneRow>, val songMethod: Map<String, Text>,
                    val bindRule: Text, val helmRule: Text, val helmCharging: Text, val sumRule: Text, val presets: List<Preset>, val rites: List<Rite>,
                    val practices: List<Rite>, val safety: List<String>, val disagreements: List<String>)

    private fun strs(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }
    private fun objs(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }
    private fun rule(o: JSONObject?) = Text(o?.optString("procedure") ?: "", o?.optString("page") ?: "")

    fun parse(json: String): Data? {
        val o = JSONObject(json); if (o.optBoolean("missing")) return null
        val src = o.getJSONObject("source")
        val sm = o.optJSONObject("song_method")
        return Data(src.optString("title"), src.optString("author"), src.optString("page_note"), src.optString("rights"),
            objs(o.getJSONArray("runes")).map { RuneRow(it.getInt("n"), it.getString("name"), it.optString("sound"), it.optString("meaning"), it.optString("table_page"),
                it.optString("draconian"), it.optString("draconian_page"), it.optString("posture"), it.optString("posture_page"), strs(it.optJSONArray("song")), it.optString("song_page")) },
            sm?.keys()?.asSequence()?.associateWith { k -> sm.getJSONObject(k).let { Text(it.optString("text"), it.optString("page")) } } ?: emptyMap(),
            rule(o.optJSONObject("bind_rule")), rule(o.optJSONObject("helm_rules")), rule(o.optJSONObject("helm_charging")), rule(o.optJSONObject("sum_rule")),
            objs(o.optJSONArray("helm_presets")).map { Preset(it.optString("id"), it.optString("name"), it.optString("purpose"), it.optString("composition"), strs(it.optJSONArray("runes")),
                it.optString("page"), strs(it.optJSONArray("flag")), it.optBoolean("drawable"), it.optString("why_not_drawn")) },
            objs(o.optJSONArray("rites")).map { Rite(it.optString("name"), it.optString("purpose"), it.optString("pages"), it.optString("timing"), strs(it.optJSONArray("steps")),
                strs(it.optJSONArray("cautions")), strs(it.optJSONArray("hazard")), strs(it.optJSONArray("flag"))) },
            objs(o.optJSONArray("practices")).map { Rite(it.optString("name"), it.optString("type"), it.optString("page"), it.optString("duration"), strs(it.optJSONArray("steps")), emptyList(), emptyList(), emptyList()) },
            strs(o.optJSONArray("safety")), strs(o.optJSONArray("disagreements")))
    }

    /** Breath pacer for one song line (Kelly p. 100): in for [count], hold, out for double while singing the line, hold. Seconds per phase. */
    data class Phase(val label: String, val seconds: Int)
    fun songCycle(count: Int, hold: Int = 2): List<Phase> = listOf(Phase("Breathe in", count), Phase("Hold", hold), Phase("Sing the line", count * 2), Phase("Hold", hold))
}
