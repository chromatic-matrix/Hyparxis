package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The phone's meaning search gives the same tokens and the same top results as the Python reference. */
class MeaningTest {
    private val m by lazy { Meaning.load { File("build-assets", it).inputStream() } }
    @Test fun matchesTheReferenceTokensAndRanking() {
        val fx = org.json.JSONArray(javaClass.classLoader!!.getResource("meaning_fixture.json")!!.readText())
        for (i in 0 until fx.length()) { val o = fx.getJSONObject(i); val q = o.getString("q")
            val ids = o.getJSONArray("ids").let { a -> (0 until a.length()).map { a.getInt(it) } }
            assertEquals(q, ids, m.tokenize(q))
            val want = o.getJSONArray("top").let { a -> (0 until a.length()).map { m.meta[a.getInt(it)] } }
            assertEquals(q, want.take(3), m.search(q, 5).take(3).map { it.doc }) }
    }
    @Test fun findsByMeaningNotSpelling() {
        assertTrue(m.search("keep evil spirits away").any { it.doc.kind == "Rite" })
        assertTrue(m.search("love talisman of Venus").take(5).any { it.doc.title.contains("Love", true) || it.doc.title.contains("Venus", true) })
    }
}
