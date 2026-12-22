package net.magnum.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Newly read books brought by an expansion pack (data/books.<pack id>.json, made by tools/make_book_pack.py): their rows go into the phone's own
 * copy of the content database (filesDir/core.sqlite), so search, "In your books", the ritual browser and the player find them like any other book.
 * An app update unpacks a fresh database; [sync] then puts the packs' books back. A book the app itself already carries is never added twice, and
 * taking a pack out takes out only the books that pack brought.
 */
object BookPacks {
    fun files(ctx: Context): List<File> = File(ctx.filesDir, "overlay/data").listFiles { f -> f.name.startsWith("books.") && f.name.endsWith(".json") }?.sortedBy { it.name } ?: emptyList()

    /** Brings the database at [path] in line with [packs]. Returns the number of books added. Cheap when nothing changed. */
    fun sync(path: File, packs: List<File>): Int {
        if (!path.exists()) return 0
        val db = SQLiteDatabase.openDatabase(path.path, null, SQLiteDatabase.OPEN_READWRITE)
        db.use {
            db.disableWriteAheadLogging(); runCatching { db.rawQuery("PRAGMA journal_mode=TRUNCATE", null).use { it.moveToFirst() } }   // one plain file, so replacing it is always safe
            db.execSQL("CREATE TABLE IF NOT EXISTS pack_applied(pack TEXT PRIMARY KEY, stamp TEXT)")
            db.execSQL("CREATE TABLE IF NOT EXISTS pack_book(pack TEXT, archive_id TEXT)"); db.execSQL("CREATE TABLE IF NOT EXISTS pack_ritual(pack TEXT, id TEXT)")
            val want = packs.associate { it.name to "${it.length()}:${it.lastModified()}" }
            val have = HashMap<String, String>(); db.rawQuery("SELECT pack, stamp FROM pack_applied", null).use { c -> while (c.moveToNext()) have[c.getString(0)] = c.getString(1) }
            var n = 0
            have.filter { want[it.key] != it.value }.keys.forEach { p -> tx(db) { takeOut(db, p) } }
            packs.filter { have[it.name] != want[it.name] }.forEach { f -> tx(db) { n += putIn(db, f.name, JSONObject(f.readText())); db.execSQL("INSERT OR REPLACE INTO pack_applied VALUES (?,?)", arrayOf(f.name, want[f.name])) } }
            return n
        }
    }
    private inline fun tx(db: SQLiteDatabase, f: () -> Unit) { db.beginTransaction(); try { f(); db.setTransactionSuccessful() } finally { db.endTransaction() } }

    private fun takeOut(db: SQLiteDatabase, pack: String) {
        val own = "SELECT b.book FROM mined_book b JOIN pack_book p ON p.archive_id = b.archive_id WHERE p.pack = ?"; val a = arrayOf(pack)
        db.execSQL("DELETE FROM mined_item_fts WHERE docid IN (SELECT id FROM mined_item WHERE book IN ($own))", a)   // before the rows it indexes
        db.execSQL("DELETE FROM mined_item WHERE book IN ($own)", a); db.execSQL("DELETE FROM mined_item_count WHERE book IN ($own)", a)
        db.execSQL("DELETE FROM mined_book WHERE archive_id IN (SELECT archive_id FROM pack_book WHERE pack = ?)", a)
        db.execSQL("DELETE FROM ritual WHERE id IN (SELECT id FROM pack_ritual WHERE pack = ?)", a)
        listOf("pack_book", "pack_ritual", "pack_applied").forEach { db.execSQL("DELETE FROM $it WHERE pack = ?", a) }
    }

    private fun one(db: SQLiteDatabase, sql: String, vararg a: String): Long = db.rawQuery(sql, a).use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else 0L }
    private fun putIn(db: SQLiteDatabase, pack: String, o: JSONObject): Int {
        var added = 0; val books = o.optJSONArray("books") ?: JSONArray()
        for (i in 0 until books.length()) { val b = books.getJSONObject(i); val aid = b.getString("id")
            if (one(db, "SELECT COUNT(*) FROM mined_book WHERE archive_id = ?", aid) > 0) continue
            val no = one(db, "SELECT MAX(book) FROM mined_book") + 1
            db.insertOrThrow("mined_book", null, ContentValues().apply { put("book", no); put("archive_id", aid); put("work", b.optString("work")) })
            val items = b.optJSONArray("items") ?: JSONArray(); val counts = LinkedHashMap<String, Int>()
            for (j in 0 until items.length()) { val r = items.getJSONArray(j); val kind = r.getString(0)
                val id = db.insertOrThrow("mined_item", null, ContentValues().apply { put("book", no); put("kind", kind); put("name", r.optString(1)); put("text", r.optString(2)); put("page", r.optString(3)); put("flags", r.optString(4)); put("flag_reason", r.optString(5)); put("seq", r.optInt(6)) })
                db.execSQL("INSERT INTO mined_item_fts(docid, name, text) VALUES (?,?,?)", arrayOf<Any>(id, r.optString(1), r.optString(2))); counts[kind] = (counts[kind] ?: 0) + 1 }
            counts.forEach { (k, c) -> db.execSQL("INSERT INTO mined_item_count VALUES (?,?,?)", arrayOf<Any>(no, k, c)) }
            val rites = b.optJSONArray("rituals") ?: JSONArray()
            for (j in 0 until rites.length()) { val r = rites.getJSONArray(j); val id = r.getString(0); if (one(db, "SELECT COUNT(*) FROM ritual WHERE id = ?", id) > 0) continue
                db.insertOrThrow("ritual", null, ContentValues().apply { listOf("id", "name", "family", "layer", "timing", "text_status", "record").forEachIndexed { c, k -> put(k, r.optString(c)) }; put("flagged", r.optInt(7)); put("flag_reason", r.optString(8)) })
                db.execSQL("INSERT INTO pack_ritual VALUES (?,?)", arrayOf(pack, id)) }
            db.execSQL("INSERT INTO pack_book VALUES (?,?)", arrayOf(pack, aid)); added++ }
        return added
    }
}
