package net.magnum.suite

import android.database.sqlite.SQLiteDatabase
import net.magnum.core.BookPacks
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Books in a pack: added once, found in full text, put back into a fresh database, taken out again; the app's own books untouched. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = android.app.Application::class)
class BookPackTest {
    private fun fresh(dir: File): File { val f = File(dir, "core.sqlite"); f.delete(); SQLiteDatabase.openOrCreateDatabase(f, null).use { d ->
        listOf("CREATE TABLE mined_book(book INTEGER PRIMARY KEY, archive_id TEXT NOT NULL, work TEXT)", "CREATE TABLE mined_item(id INTEGER PRIMARY KEY, book INT NOT NULL, kind TEXT NOT NULL, name TEXT, text TEXT, page TEXT, flags TEXT, flag_reason TEXT, seq INT)",
            "CREATE VIRTUAL TABLE mined_item_fts USING fts4(content=\"mined_item\", name, text)", "CREATE TABLE mined_item_count(book INT, kind TEXT, n INT)", "CREATE TABLE ritual(id TEXT PRIMARY KEY, name TEXT, family TEXT, layer TEXT, timing TEXT, text_status TEXT, record TEXT, flagged INT, flag_reason TEXT)",
            "INSERT INTO mined_book VALUES (1,'OWN','Own book')", "INSERT INTO mined_item VALUES (1,1,'name','Bael','king','3','','',0)", "INSERT INTO mined_item_fts(docid,name,text) VALUES (1,'Bael','king')", "INSERT INTO mined_item_count VALUES (1,'name',1)", "INSERT INTO ritual VALUES ('R1','Own rite','','','','','{}',0,'')").forEach(d::execSQL) }; return f }
    private fun n(f: File, sql: String) = SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { d -> d.rawQuery(sql, null).use { it.moveToFirst(); it.getInt(0) } }
    @Test fun addedFoundRestoredRemoved() {
        val dir = RuntimeEnvironment.getApplication().filesDir; var db = fresh(dir); val p = File(dir, "books.t.json")
        p.writeText("""{"books":[{"id":"NEW","work":"New book","items":[["theory","Rays","Every star casts rays","12","","",0],["name","Aratron","Saturn","4","flagged","harm",1]],"rituals":[["MR-NEW-01","New rite","f","l","t","s","{}",0,""]]},{"id":"OWN","work":"again","items":[["name","x","y","1","","",0]],"rituals":[]}]}""")
        assertEquals(1, BookPacks.sync(db, listOf(p))); assertEquals(0, BookPacks.sync(db, listOf(p)))   // the app's own book is not added again; nothing twice
        fun check() { assertEquals(2, n(db, "SELECT COUNT(*) FROM mined_book")); assertEquals(3, n(db, "SELECT COUNT(*) FROM mined_item")); assertEquals(2, n(db, "SELECT COUNT(*) FROM ritual"))
            assertEquals(1, n(db, "SELECT COUNT(*) FROM mined_item_fts WHERE mined_item_fts MATCH 'star*'")); assertEquals(1, n(db, "SELECT n FROM mined_item_count WHERE kind='theory'")) }
        check(); db = fresh(dir); assertEquals(1, BookPacks.sync(db, listOf(p))); check()                  // after an app update
        assertEquals(0, BookPacks.sync(db, emptyList())); assertEquals(1, n(db, "SELECT COUNT(*) FROM mined_book")); assertEquals(1, n(db, "SELECT COUNT(*) FROM mined_item")); assertEquals(1, n(db, "SELECT COUNT(*) FROM ritual"))
        assertEquals(0, n(db, "SELECT COUNT(*) FROM mined_item_fts WHERE mined_item_fts MATCH 'star*'")); assertEquals(1, n(db, "SELECT COUNT(*) FROM mined_item_fts WHERE mined_item_fts MATCH 'king'"))
    }
    /** The real content database and a real pack, when their paths are given. */
    @Test fun aRealBookPack() { val core = File(System.getenv("HYP_CORE") ?: return); val zip = File(System.getenv("HYP_BOOKS") ?: return); val dir = RuntimeEnvironment.getApplication().filesDir
        val db = File(dir, "core.sqlite"); core.copyTo(db, true); val before = n(db, "SELECT COUNT(*) FROM mined_item"); val p = File(dir, "books.real.json")
        java.util.zip.ZipFile(zip).use { z -> z.entries().asSequence().first { it.name.startsWith("data/books.") }.let { e -> p.outputStream().use { o -> z.getInputStream(e).copyTo(o) } } }
        val t = System.currentTimeMillis(); val b = BookPacks.sync(db, listOf(p)); println("REALBOOKS $b books, ${n(db, "SELECT COUNT(*) FROM mined_item") - before} items, ${System.currentTimeMillis() - t} ms, ${n(db, "SELECT COUNT(*) FROM pack_ritual")} rites, 'stellar rays' hits ${n(db, "SELECT COUNT(*) FROM mined_item_fts WHERE mined_item_fts MATCH 'rays'")}")
        assertTrue(b > 0); BookPacks.sync(db, emptyList()); assertEquals(before, n(db, "SELECT COUNT(*) FROM mined_item")) }
}
