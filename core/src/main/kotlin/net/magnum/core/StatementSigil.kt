package net.magnum.core

/**
 * Modern statement sigil (the letter-reduction method popularised by Austin Osman Spare and later chaos magic), ported
 * from the owner's Confluence One prototype (confluence-core.js reducePhrase/gridCoords, 2026-11-23) so both give the same
 * result: upper-case, drop accents and non-letters, drop vowels (A E I O U), keep each remaining letter's first
 * occurrence; place letters on a 5x5 grid of the 25-letter alphabet (I and J share a cell) and join them in order.
 * Not Golden Dawn rose-cross sigilization and not a historical seal.
 */
object StatementSigil {
    const val GRID = "ABCDEFGHIKLMNOPQRSTUVWXYZ"
    fun reduce(text: String): String {
        val clean = java.text.Normalizer.normalize(text.uppercase(), java.text.Normalizer.Form.NFKD).filter { it in 'A'..'Z' }.filter { it !in "AEIOU" }
        return clean.toCharArray().distinct().joinToString("")
    }
    /** Grid cell (column, row), 0..4, for each reduced letter, in order. */
    fun cells(text: String): List<Pair<Int, Int>> = reduce(text).mapNotNull { ch -> GRID.indexOf(if (ch == 'J') 'I' else ch).takeIf { it >= 0 }?.let { it % 5 to it / 5 } }
}
