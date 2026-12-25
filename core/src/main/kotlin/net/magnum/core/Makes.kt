package net.magnum.core

import org.json.JSONObject

/**
 * Everything the mined books tell the reader to make (tools/gen_makes.py -> makes.json): talismans, seals, pentacles, tools, robes, mixtures, tables.
 * Each row is as the reading record holds it, with its page. A lettering counts as checked only when the reader copied it from the page image without doubt.
 */
object Makes {
    data class Make(val id: String, val book: String, val thing: String, val kind: String, val materials: String, val form: String, val colours: String, val figure: String,
                    val inscription: String, val check: String, val sure: Boolean, val whenMade: String, val how: List<String>, val consecration: List<String>, val use: String,
                    val rule: String, val substitute: String, val page: String, val pic: String, val flag: String, val apart: Boolean)
    class Data(val books: Map<String, String>, val makes: List<Make>) {
        val kinds: List<String> = makes.map { it.kind }.distinct().sorted()
        fun find(book: String = "", kind: String = "", q: String = ""): List<Make> = makes.filter { (book.isBlank() || it.book == book) && (kind.isBlank() || it.kind == kind) && (q.isBlank() || it.thing.contains(q.trim(), true) || it.use.contains(q.trim(), true)) }
        fun source(m: Make) = (books[m.book] ?: m.book) + (if (m.page.isNotBlank()) ", p. ${m.page}" else "")
        /** The steps for the ritual player: making, then consecrating, as the book orders them. */
        fun steps(m: Make): List<String> = listOfNotNull(if (m.materials.isNotBlank()) "Have ready: ${m.materials}." else null, if (m.whenMade.isNotBlank()) "The time the book sets: ${m.whenMade}." else null, if (m.flag.isNotBlank()) "Caution: ${m.flag}" else null) + m.how + m.consecration
        /**
         * A picture prompt for an image generator, built only from the row. A checked lettering is given character for character; an unchecked one is never written out:
         * the prompt then asks for the book's own figure to be attached and kept, or for blank fields.
         */
        fun prompt(m: Make): String = buildString {
            append("ONE THING, ALONE AND COMPLETE: ").append(m.thing).append(", made as ").append(source(m)).append(" describes it.\n")
            if (m.materials.isNotBlank()) append("MATERIALS: ").append(m.materials).append('\n'); if (m.form.isNotBlank()) append("FORM AND SIZE: ").append(m.form).append('\n'); if (m.colours.isNotBlank()) append("COLOURS: ").append(m.colours).append('\n')
            if (m.figure.isNotBlank()) append("THE FIGURE, PART BY PART: ").append(m.figure).append('\n')
            when { m.inscription.isBlank() -> append("WRITING: none. No letters, numerals or signs anywhere.\n")
                m.sure -> append("WRITING, exactly these characters in the places named, copied character for character, nothing translated, nothing added: ").append(m.inscription).append("\nNo other writing or signs anywhere.\n")
                else -> append("WRITING: attach the book's own drawing of this figure and keep every letter and sign exactly as it is drawn there, in the same place. Without the drawing, leave every lettering field smooth and blank. Never invent a letter.\n") }
            append("HOW TO SHOW IT: one image of one object, standing free and whole on a plain dark ground with clear space on every side, as if it were to be scanned into a 3D temple. Hyperrealistic and fully three-dimensional: real weight, thickness, edges, engraving and tool marks, true reflections of the true materials named above, one soft light. The finest sacred craftsmanship, as a master goldsmith and stone-carver would finish it; a stand of dark marble, gold and lapis lazuli is allowed and is our choice, not the book's. No plastic gold, no glow without a source, no people, room, page or border.")
        }
    }
    fun parse(json: String): Data { val o = JSONObject(json); val b = o.getJSONObject("books"); val a = o.getJSONArray("makes")
        fun strs(x: org.json.JSONArray?) = if (x == null) emptyList() else (0 until x.length()).map { x.getString(it) }
        return Data(b.keys().asSequence().associateWith { b.getString(it) }, (0 until a.length()).map { a.getJSONObject(it).let { x -> Make(x.getString("id"), x.getString("book"), x.getString("thing"), x.optString("kind"), x.optString("materials"), x.optString("form"),
            x.optString("colours"), x.optString("figure"), x.optString("inscription"), x.optString("check"), x.optBoolean("sure"), x.optString("when"), strs(x.optJSONArray("how")), strs(x.optJSONArray("consecration")), x.optString("use"),
            x.optString("rule"), x.optString("substitute"), x.optString("page"), x.optString("pic"), x.optString("flag"), x.optBoolean("apart")) } }) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("makes.json").bufferedReader().use { it.readText() }).also { kept = it }
}
