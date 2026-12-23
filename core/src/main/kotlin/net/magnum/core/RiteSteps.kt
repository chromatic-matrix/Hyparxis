package net.magnum.core

/**
 * A rite cut into the steps the ritual player walks through, one at a time.
 * A design sheet (RiteForge.sheet) gives its own order: the acts the app joins, with each chosen method opened out into the numbered steps of the whole
 * working the books give for it. A rite written out in prose (the composer's) is cut at its paragraphs and numbered items, headings kept with what follows.
 * Nothing is added to either: every step is a line of the sheet or of the text.
 */
object RiteSteps {
    private val TAG = Regex("""\s*\[[^\[\]]*]\s*(\(caution\))?$""")
    private fun sections(sheet: String): LinkedHashMap<String, MutableList<String>> { val out = LinkedHashMap<String, MutableList<String>>(); var cur: MutableList<String>? = null
        sheet.lines().forEach { l -> if (l.startsWith("## ")) { cur = mutableListOf(); out[l.drop(3).trim()] = cur!! } else if (l.startsWith("- ")) cur?.add(l.drop(2)) }; return out }
    fun isSheet(text: String) = text.trimStart().startsWith("## The aim")
    fun of(text: String): List<String> = if (isSheet(text)) fromSheet(text) else fromText(text)

    fun fromSheet(sheet: String): List<String> { val s = sections(sheet); val order = s["The order of the rite"].orEmpty().filter { it.endsWith("[joined by the app]") }.map { it.replace(TAG, "").trim() }
        val aim = s["The aim"]?.firstOrNull()?.replace(TAG, "")?.trim().orEmpty(); val words = s["The words"].orEmpty().filter { !it.endsWith("[joined by the app]") }
        val whenLine = s["When"]?.firstOrNull { Regex("""\d{1,2}:\d{2}""").containsMatchIn(it) }?.replace(TAG, "")?.trim()
        val out = ArrayList<String>()
        for (o in order) when {
            o.startsWith("State the aim") && aim.isNotBlank() -> out += "$o\n\n“$aim”"
            o.startsWith("Open:") && whenLine != null -> out += "$o\n\nThe hour chosen: $whenLine"
            o.startsWith("Call the power") && words.isNotEmpty() -> out += o + "\n\n" + words.take(3).joinToString("\n") { "• $it" }
            o.startsWith("The act: ") -> { val label = o.removePrefix("The act: ").trimEnd('.'); val part = s.entries.firstOrNull { it.key.equals("Method: $label", ignoreCase = true) }?.value.orEmpty()
                val head = part.indexOfFirst { it.startsWith("A whole working of this kind in your books:") }
                val steps = if (head < 0) emptyList() else part.drop(head + 1).takeWhile { Regex("""^\s+\d+\. """).containsMatchIn(it) }.map { it.replace(Regex("""^\s+\d+\. """), "").trim() }
                val hazard = part.firstOrNull { it.startsWith("The record names these hazards") }?.replace(TAG, "")?.trim()
                if (steps.isEmpty()) out += o + (part.firstOrNull()?.let { "\n\n" + it.replace(TAG, "").trim() } ?: "") + "\n\nThe rules of this method are on the design sheet."
                else { out += o + "\n\n" + part[head].removePrefix("A whole working of this kind in your books: ").let { "Your books give this working: $it" } + (hazard?.let { "\n\n$it" } ?: "")
                    steps.forEachIndexed { i, st -> out += "${label.replaceFirstChar { it.uppercase() }}, ${i + 1} of ${steps.size}\n\n$st" } } }
            else -> out += o }
        return out }

    fun fromText(text: String): List<String> { val blocks = ArrayList<StringBuilder>(); var head = ""; var blank = true
        fun clean(l: String) = l.replace(Regex("""^#{1,6}\s*"""), "").replace("**", "").replace("__", "").trimEnd()
        for (raw in text.lines()) { val l = raw.trimEnd()
            if (l.isBlank()) { blank = true; continue }
            val heading = l.startsWith("#") || (Regex("""^\*\*[^*]{2,80}\*\*:?$""").matches(l.trim())); val item = Regex("""^\s{0,3}\d{1,2}[.)]\s""").containsMatchIn(l)
            if (heading) { if (Regex("""(?i)\bsources\b""").containsMatchIn(l) && blocks.size >= 3) break; head = clean(l); blank = true; continue }
            if (blank || item || blocks.isEmpty()) { blocks += StringBuilder(if (head.isNotBlank()) "$head\n\n" else ""); head = "" } else blocks.last().append('\n')
            blocks.last().append(clean(l)); blank = false }
        val merged = ArrayList<String>(); var carry = ""
        blocks.map { it.toString().trim() }.filter { it.isNotBlank() }.forEach { b -> if (b.length < 28 && !b.contains('\n') && !Regex("""^\d{1,2}[.)]\s""").containsMatchIn(b)) carry = if (carry.isBlank()) b else "$carry\n$b" else { merged += if (carry.isBlank()) b else "$carry\n\n$b"; carry = "" } }
        if (carry.isNotBlank()) { if (merged.isEmpty()) merged += carry else merged[merged.lastIndex] = merged.last() + "\n\n" + carry }
        return merged }
}
