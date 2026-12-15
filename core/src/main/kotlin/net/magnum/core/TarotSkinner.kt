package net.magnum.core

private val HEB_LETTERS = listOf("Aleph","Beth","Gimel","Daleth","He","Vav","Zayin","Cheth","Teth","Yod","Kaph","Lamed","Mem","Nun","Samekh","Ayin","Peh","Tzaddi","Qoph","Resh","Shin","Tau")
/** Skinner entity names for a Waite card: trump n sits on path 11+n (Waite and the Golden Dawn both put Strength at VIII, Justice at XI);
 *  courts follow Book T (Waite Knight = GD King, Waite King = GD Prince, Queen, Page = Princess); Pentacles = Skinner's Coins. */
fun skinnerEntities(card: String, suit: String, arcanum: Int?): List<String> {
    if (suit == "Major Arcana" && arcanum != null && arcanum in 0..21) return listOf("Hebrew letter ${HEB_LETTERS[arcanum]} (path ${11 + arcanum})")
    val s = card.substringAfter(" of ").replace("Pentacles", "Coins"); val rank = card.substringBefore(" of ")
    val court = mapOf("Knight" to "King" to "Fire (path 31)", "King" to "Prince" to "Air (path 11)", "Queen" to "Queen" to "Water (path 23)", "Page" to "Princess" to "Earth (path 32b)")
        .entries.firstOrNull { it.key.first == rank }
    if (court != null) return listOf("${court.key.second} of $s (${court.value})")
    val n = listOf("Ace","Two","Three","Four","Five","Six","Seven","Eight","Nine","Ten").indexOf(rank)
    return if (n < 0) emptyList() else listOf(if (n == 0) "Ace of $s" else "${n + 1} of $s")
}

/** Entity name used by the Golden Dawn Journal record (GDQ-0418) for a Waite-named card: trumps keep their names; small cards use
 *  numerals ("2 of Cups"); courts follow Book T (Waite Knight = King, Waite King = Prince, Queen, Page = Princess). */
fun gdJournalEntity(card: String, suit: String): String {
    if (suit == "Major Arcana") return "Tarot " + when (card) { "Strength (Fortitude)" -> "Strength"; "The Last Judgment" -> "Judgment"; else -> card }
    val rank = card.substringBefore(" of "); val s = card.substringAfter(" of ")
    val court = mapOf("Knight" to "King", "King" to "Prince", "Queen" to "Queen", "Page" to "Princess")[rank]
    if (court != null) return "Tarot $court of $s"
    val n = listOf("Ace","Two","Three","Four","Five","Six","Seven","Eight","Nine","Ten").indexOf(rank)
    return if (n == 0) "Tarot Ace of $s" else "Tarot ${n + 1} of $s"
}

/** Entity name in the Case record (DIV-0014) for a Major Arcana card in the app's Waite naming. */
fun caseEntity(card: String): String = "Tarot " + when (card) { "Strength (Fortitude)" -> "Strength"; "The Last Judgment" -> "Judgement"; else -> card }

/** Entity name in the McCarthy record (DIV-0033): no leading "The", Pentacles = Coins, Strength, Judgement. */
fun mcCarthyEntity(card: String): String = "Tarot " + when (card) { "Strength (Fortitude)" -> "Strength"; "The Last Judgment" -> "Judgement"; else -> card.removePrefix("The ") }.replace("Pentacles", "Coins")
