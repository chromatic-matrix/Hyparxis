package net.magnum.core

import android.content.Context

/**
 * Flagged workings outside Daily practice (owner ruling 16 Dec 2026; audit D-02 / D-03, 21 Dec 2026). A rite, spell or mined note meant to
 * harm, bind, coerce or compel a person is kept in full and shown with a plain warning, but only while "Show flagged workings" is on (the
 * same switch as Daily practice and Psalms, off by default), and it is never suggested (Best rites now, Best now, any ranking).
 * The flags come from tools/gen_flags.py, which uses the one rule in tools/harm_rules.py.
 */
object RiteFlags {
    /** The plain warning shown above a list while the switch is on, and beside a flagged hit. */
    const val WARNING = "Flagged workings are meant to harm, bind, coerce or compel a person. They are kept in full so that you can recognise one and never do one unawares. The app never suggests them."
    const val BADGE = "flagged"

    /** The shared switch (store "daily_practice", key "show_flagged"; the same one Daily practice, Psalms, Angels and Kemet use). */
    fun showFlagged(ctx: Context): Boolean = ctx.getSharedPreferences("daily_practice", Context.MODE_PRIVATE).getBoolean("show_flagged", true)   /* on unless he turns it off (owner, 23 Dec 2026: nothing of the books is to be hidden) */
    fun setShowFlagged(ctx: Context, on: Boolean) = ctx.getSharedPreferences("daily_practice", Context.MODE_PRIVATE).edit().putBoolean("show_flagged", on).apply()

    /** Flagged by the rule, or filed by build_core under "Baneful / coercive" (or "Historical"). */
    fun isFlagged(r: Ritual): Boolean = r.flagged || RitualTaxonomy.categoryOf(r.family, r.name) == "historical"
    fun reason(r: Ritual): String = r.flagReason.ifBlank { if (isFlagged(r)) "the record marks it baneful or coercive" else "" }

    /** The rites a list shows: all of them while the switch is on, else only the unflagged. */
    fun visible(all: List<Ritual>, showFlagged: Boolean): List<Ritual> = if (showFlagged) all else all.filter { !isFlagged(it) }
    /** The rites that may ever be suggested or ranked: never a flagged one, whatever the switch. */
    fun suggestible(all: List<Ritual>): List<Ritual> = all.filter { !isFlagged(it) }
    fun hiddenCount(all: List<Ritual>, showFlagged: Boolean): Int = if (showFlagged) 0 else all.count { isFlagged(it) }

    /** Formularium key of a spell row: its name and page, as tools/gen_flags.py writes it. */
    fun spellKey(name: String, page: String): String = name.trim().replace(Regex("\\s+"), " ") + "|" + page.trim().replace(Regex("\\s+"), " ")
}
