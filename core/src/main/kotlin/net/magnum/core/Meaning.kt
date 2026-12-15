package net.magnum.core

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.Normalizer

/**
 * Meaning search (owner choice E1), fully on the phone: potion-base-8M static embeddings (model2vec, MIT licence).
 * A query is lower-cased, accent-stripped, split like BERT and WordPiece-tokenised; its vector is the mean of the token rows,
 * normalised; documents are ranked by cosine. Same algorithm as tools/meaning_ref.py (parity-tested).
 */
class Meaning(vocabLines: List<String>, private val tokens: ByteArray, private val scales: FloatArray, private val docs: ByteArray, val meta: List<Doc>) {
    data class Doc(val kind: String, val title: String, val detail: String, val ref: String)
    data class Hit(val doc: Doc, val score: Float)
    private val vocab: Map<String, Int> = vocabLines.withIndex().associate { (i, t) -> t to i }
    private val unk = vocab["[UNK]"] ?: -1
    private val dim = 256

    fun tokenize(text: String): List<Int> = pretokenize(normalize(text)).flatMap { wordpiece(it) }.filter { it != unk }

    fun embed(text: String): FloatArray {
        val ids = tokenize(text); val v = FloatArray(dim); if (ids.isEmpty()) return v
        for (id in ids) { val s = scales[id] / 127f; val o = id * dim; for (k in 0 until dim) v[k] += tokens[o + k] * s }
        var n = 0f; for (k in 0 until dim) { v[k] /= ids.size; n += v[k] * v[k] }
        n = kotlin.math.sqrt(n); if (n > 0) for (k in 0 until dim) v[k] /= n
        return v
    }
    /** Best [limit] documents for [query], optionally only of some kinds (Rite, Name, Text, Figure). */
    fun search(query: String, limit: Int = 30, kinds: Set<String>? = null): List<Hit> {
        val q = embed(query); if (q.all { it == 0f }) return emptyList()
        val scores = FloatArray(meta.size)
        for (d in meta.indices) { if (kinds != null && meta[d].kind !in kinds) { scores[d] = -9f; continue }
            var s = 0f; val o = d * dim; for (k in 0 until dim) s += docs[o + k] * q[k]; scores[d] = s / 127f }
        return scores.indices.sortedByDescending { scores[it] }.take(limit).filter { scores[it] > 0.25f }.map { Hit(meta[it], scores[it]) }
    }

    private fun normalize(text: String): String {
        val sb = StringBuilder()
        for (ch in text) { val t = Character.getType(ch); val cp = ch.code
            when {
                cp == 0 || cp == 0xFFFD -> {}
                ch == '\t' || ch == '\n' || ch == '\r' || t == Character.SPACE_SEPARATOR.toInt() -> sb.append(' ')
                t == Character.CONTROL.toInt() || t == Character.FORMAT.toInt() || t == Character.PRIVATE_USE.toInt() || t == Character.SURROGATE.toInt() || t == Character.UNASSIGNED.toInt() -> {}
                cp in 0x4E00..0x9FFF -> sb.append(' ').append(ch).append(' ')
                else -> sb.append(ch) } }
        val low = sb.toString().lowercase(java.util.Locale.ROOT)
        return Normalizer.normalize(low, Normalizer.Form.NFD).filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
    }
    private fun isPunct(ch: Char): Boolean { val cp = ch.code
        if (cp in 33..47 || cp in 58..64 || cp in 91..96 || cp in 123..126) return true
        return when (Character.getType(ch).toByte()) { Character.CONNECTOR_PUNCTUATION, Character.DASH_PUNCTUATION, Character.START_PUNCTUATION, Character.END_PUNCTUATION,
            Character.INITIAL_QUOTE_PUNCTUATION, Character.FINAL_QUOTE_PUNCTUATION, Character.OTHER_PUNCTUATION -> true; else -> false } }
    private fun pretokenize(s: String): List<String> { val out = mutableListOf<String>()
        for (w in s.split(' ').filter { it.isNotEmpty() }) { val cur = StringBuilder()
            for (ch in w) if (isPunct(ch)) { if (cur.isNotEmpty()) { out += cur.toString(); cur.clear() }; out += ch.toString() } else cur.append(ch)
            if (cur.isNotEmpty()) out += cur.toString() }
        return out }
    private fun wordpiece(word: String): List<Int> {
        if (word.length > 100) return listOf(unk)
        val ids = mutableListOf<Int>(); var start = 0
        while (start < word.length) { var end = word.length; var cur: Int? = null
            while (start < end) { val sub = if (start == 0) word.substring(start, end) else "##" + word.substring(start, end)
                vocab[sub]?.let { cur = it }; if (cur != null) break; end-- }
            if (cur == null) return listOf(unk)
            ids += cur!!; start = end }
        return ids }

    companion object {
        @Volatile private var inst: Meaning? = null
        fun load(open: (String) -> InputStream): Meaning {
            fun bytes(n: String) = open("meaning/$n").use { it.readBytes() }
            val sc = ByteBuffer.wrap(bytes("scales.bin")).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().let { b -> FloatArray(b.remaining()).also { b.get(it) } }
            val meta = org.json.JSONArray(String(bytes("docs.json"))).let { a -> (0 until a.length()).map { a.getJSONArray(it) }.map { Doc(it.getString(0), it.getString(1), it.getString(2), it.getString(3)) } }
            return Meaning(String(bytes("vocab.txt")).split('\n'), bytes("tokens.bin"), sc, bytes("docs.bin"), meta)
        }
        /** Shared instance from the app's assets (about 9 MB, loaded once, off the main thread). */
        fun get(ctx: android.content.Context): Meaning = inst ?: synchronized(this) { inst ?: load { ctx.assets.open(it) }.also { inst = it } }
    }
}
