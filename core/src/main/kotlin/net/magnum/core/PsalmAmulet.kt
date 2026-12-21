package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * The letter ciphers Swart uses to draw Divine Names from psalm verses (Book of Magical Psalms Part 2), on the 22 Hebrew letters.
 * Final forms are read as their ordinary letters; vowel points and accents are dropped. These are the standard tables:
 *  - Atbash: first letter with last (א-ת, ב-ש ...). Its own inverse.
 *  - Albam: the alphabet in two halves of eleven, each letter with the one eleven places on (א-ל, ב-מ ... כ-ת). Its own inverse.
 *  - Achas Beta: three rows of seven (א-ז, ח-נ, ס-ש), each letter to the letter in the same place in the next row, the third row back to
 *    the first (א→ח→ס→א); ת stands alone and is kept. Not its own inverse: three steps return the letter.
 *  - Ayak Bachar: letters of the same units digit (א י ק, ב כ ר ...; the finals count 500-900): a group, not a single letter.
 * The book's own examples (kept in the unit test): Kaf → Tzade by Achas Beta (Ps 42), Mem → Bet by Albam (Ps 42), Tav → Alef by Atbash (Ps 84),
 * Shin Mem → Bet Yod by Atbash (Ps 87:6), Kof with Yod and Mem with Dalet by Ayak Bachar.
 */
object HebrewCiphers {
    const val ALEPHBET = "אבגדהוזחטיכלמנסעפצקרשת"
    val FINALS = mapOf('ך' to 'כ', 'ם' to 'מ', 'ן' to 'נ', 'ף' to 'פ', 'ץ' to 'צ')
    private val VALUE = mapOf('א' to 1, 'ב' to 2, 'ג' to 3, 'ד' to 4, 'ה' to 5, 'ו' to 6, 'ז' to 7, 'ח' to 8, 'ט' to 9, 'י' to 10, 'כ' to 20, 'ל' to 30, 'מ' to 40,
        'נ' to 50, 'ס' to 60, 'ע' to 70, 'פ' to 80, 'צ' to 90, 'ק' to 100, 'ר' to 200, 'ש' to 300, 'ת' to 400, 'ך' to 500, 'ם' to 600, 'ן' to 700, 'ף' to 800, 'ץ' to 900)

    fun base(c: Char): Char = FINALS[c] ?: c
    fun isLetter(c: Char): Boolean = base(c) in ALEPHBET
    /** The consonants of a Hebrew string: points, accents, maqaf and other marks dropped, finals kept as typed. */
    fun letters(s: String): String = s.filter { isLetter(it) }

    fun atbash(c: Char): Char = ALEPHBET.indexOf(base(c)).let { if (it < 0) c else ALEPHBET[21 - it] }
    fun albam(c: Char): Char = ALEPHBET.indexOf(base(c)).let { if (it < 0) c else ALEPHBET[(it + 11) % 22] }
    fun achasBeta(c: Char): Char = ALEPHBET.indexOf(base(c)).let { i -> if (i < 0 || i == 21) base(c) else ALEPHBET[((i / 7 + 1) % 3) * 7 + i % 7] }
    /** Achas Beta read backwards (the row before), for checking a derivation either way. */
    fun achasBetaBack(c: Char): Char = achasBeta(achasBeta(c))
    /** The Ayak Bachar group of a letter: every letter (finals included) whose value has the same leading digit. */
    fun ayakBachar(c: Char): List<Char> { val v = VALUE[c] ?: return emptyList(); val d = lead(v); return VALUE.filter { lead(it.value) == d && it.key != c }.keys.toList() }
    private fun lead(v: Int): Int { var x = v; while (x >= 10) x /= 10; return x }

    enum class Cipher(val label: String) { ATBASH("Atbash"), ALBAM("Albam"), ACHAS_BETA("Achas Beta"), ACHAS_BETA_BACK("Achas Beta, backwards") }
    fun apply(cipher: Cipher, s: String): String = letters(s).map { c -> when (cipher) {
        Cipher.ATBASH -> atbash(c); Cipher.ALBAM -> albam(c); Cipher.ACHAS_BETA -> achasBeta(c); Cipher.ACHAS_BETA_BACK -> achasBetaBack(c) } }.joinToString("")
    /** Standard gematria of the letters (finals at their ordinary value unless [finalsHigh]). */
    fun gematria(s: String, finalsHigh: Boolean = false): Int = letters(s).sumOf { c -> if (finalsHigh) VALUE[c] ?: 0 else VALUE[base(c)] ?: 0 }
    fun name(c: Char): String = Lang.HEBREW.firstOrNull { it.glyph == base(c) }?.name ?: c.toString()
}

/** Swart, Book of Magical Psalms Part 2 (record ARCHIVE-BOOK-KAB-0014; assets/psalm_amulet.json from tools/gen_psalm_amulet.py). */
object PsalmAmulet {
    data class Use(val id: String, val name: String, val psalms: List<Int>, val category: String, val method: String, val timing: String, val steps: List<String>,
                   val page: String, val counts: List<Int>, val flag: String, val kind: String, val materials: String = "", val preparation: String = "",
                   val words: List<String> = emptyList(), val wordsStatus: String = "", val cautions: List<String> = emptyList(), val withheld: String = "", val notes: String = "") {
        val flagged: Boolean get() = flag.isNotBlank()
    }
    data class IndexEntry(val need: String, val category: String, val refs: String, val psalms: List<Int>, val page: String, val flag: String) { val flagged get() = flag.isNotBlank() }
    data class Construct(val name: String, val kind: String, val role: String, val page: String, val hebrew: String) { val needsImage get() = hebrew.startsWith("needs checking") }
    data class Derivation(val text: String, val psalms: List<Int>, val page: String, val garbled: Boolean)
    data class Obj(val type: String, val name: String, val purpose: String, val material: String, val timing: String, val consecration: String, val page: String,
                   val hebrewRows: List<String>, val hebrewNote: String)
    data class Book(val title: String, val author: String, val short: String, val archiveId: String, val rights: String, val pageNote: String, val hebrewNote: String,
                    val uses: List<Use>, val index: List<IndexEntry>, val constructs: List<Construct>, val derivations: List<Derivation>, val objects: List<Obj>,
                    val timingRules: List<Triple<String, String, String>>, val safety: List<String>, val disagreements: List<String>, val openQuestions: List<String>)

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else List(length()) { optString(it) }
    private fun JSONArray?.ints(): List<Int> = if (this == null) emptyList() else List(length()) { optInt(it) }
    private inline fun <T> JSONArray?.objs(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }

    fun parse(text: String): Book {
        val o = JSONObject(text); val s = o.getJSONObject("source")
        return Book(s.optString("title"), s.optString("author"), s.optString("short"), s.optString("archive_id"), s.optString("rights"), o.optString("page_note"), o.optString("hebrew_note"),
            o.optJSONArray("uses").objs { u -> Use(u.optString("id"), u.optString("name"), u.optJSONArray("psalms").ints(), u.optString("category"), u.optString("method"),
                u.optString("timing"), u.optJSONArray("steps").strings(), u.optString("page"), u.optJSONArray("counts").ints(), u.optString("flag"), u.optString("kind"),
                u.optString("materials"), u.optString("preparation"), u.optJSONArray("words").strings(), u.optString("words_status"), u.optJSONArray("cautions").strings(),
                u.optString("withheld"), u.optString("notes")) },
            o.optJSONArray("index").objs { IndexEntry(it.optString("need"), it.optString("category"), it.optString("refs"), it.optJSONArray("psalms").ints(), it.optString("page"), it.optString("flag")) },
            o.optJSONArray("constructs").objs { Construct(it.optString("name"), it.optString("kind"), it.optString("role"), it.optString("page"), it.optString("hebrew")) },
            o.optJSONArray("derivations").objs { Derivation(it.optString("text"), it.optJSONArray("psalms").ints(), it.optString("page"), it.optBoolean("garbled")) },
            o.optJSONArray("objects").objs { Obj(it.optString("type"), it.optString("name"), it.optString("purpose"), it.optString("material"), it.optString("timing"),
                it.optString("consecration"), it.optString("page"), it.optJSONArray("hebrew_rows").strings(), it.optString("hebrew_note")) },
            o.optJSONArray("timing_rules").objs { Triple(it.optString("rule"), it.optString("applies_to"), it.optString("page")) },
            o.optJSONArray("safety").strings(), o.optJSONArray("disagreements").strings(), o.optJSONArray("open_questions").strings())
    }

    @Volatile private var cache: Book? = null
    fun load(ctx: android.content.Context): Book? = cache ?: runCatching { parse(ctx.assets.open("psalm_amulet.json").bufferedReader().use { it.readText() }) }.getOrNull()?.also { cache = it }

    private fun words(q: String) = q.lowercase().split(Regex("[^a-z0-9']+")).filter { it.length > 1 }
    /** Whether every typed word is in the use's name, category or steps (a number matches the psalm). */
    fun matches(u: Use, q: String): Boolean { val w = words(q); if (w.isEmpty()) return true
        val hay = (u.name + " " + u.category + " " + u.steps.joinToString(" ")).lowercase()
        return w.all { t -> t.toIntOrNull()?.let { n -> n in u.psalms } ?: hay.contains(t) } }
    fun matches(e: IndexEntry, q: String): Boolean { val w = words(q); if (w.isEmpty()) return true
        val hay = (e.need + " " + e.category).lowercase(); return w.all { t -> t.toIntOrNull()?.let { n -> n in e.psalms } ?: hay.contains(t) } }
    fun matches(u: PsalmFinder.Use, q: String): Boolean { val w = words(q); if (w.isEmpty()) return true
        val hay = (u.need + " " + u.families.joinToString(" ") + " " + u.steps.joinToString(" ")).lowercase()
        return w.all { t -> t.toIntOrNull()?.let { n -> n == u.psalm } ?: hay.contains(t) } }

    /** Uses visible under the shared "Show flagged workings" switch (RiteFlags): flagged ones only while it is on. */
    fun visible(uses: List<Use>, showFlagged: Boolean) = if (showFlagged) uses else uses.filter { !it.flagged }
}
