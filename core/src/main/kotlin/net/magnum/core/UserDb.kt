package net.magnum.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class LedgerEntry(val id: Long, val at: String, val kind: String, val title: String, val intent: String, val sky: String, val notes: String, val outcome: String)

/** Private user records (Ledger, daily slot check-offs). App-private storage; SQLCipher encryption is a planned upgrade. */
class UserDb(ctx: Context) : SQLiteOpenHelper(ctx, "user.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE ledger(id INTEGER PRIMARY KEY, at TEXT, kind TEXT, title TEXT, intent TEXT, sky TEXT, notes TEXT, outcome TEXT)")
        db.execSQL("CREATE TABLE slot(day TEXT, slot TEXT, done INTEGER, PRIMARY KEY(day, slot))")
    }
    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {}

    fun add(e: LedgerEntry): Long = writableDatabase.insert("ledger", null, ContentValues().apply {
        put("at", e.at); put("kind", e.kind); put("title", e.title); put("intent", e.intent); put("sky", e.sky); put("notes", e.notes); put("outcome", e.outcome) })

    fun delete(id: Long) { writableDatabase.delete("ledger", "id=?", arrayOf(id.toString())) }
    fun setOutcome(id: Long, outcome: String) { writableDatabase.update("ledger", ContentValues().apply { put("outcome", outcome) }, "id=?", arrayOf(id.toString())) }

    fun list(): List<LedgerEntry> = readableDatabase.rawQuery("SELECT id,at,kind,title,intent,sky,notes,outcome FROM ledger ORDER BY id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(LedgerEntry(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getString(7) ?: "")) } }

    fun slots(day: String): Set<String> = readableDatabase.rawQuery("SELECT slot FROM slot WHERE day=? AND done=1", arrayOf(day)).use { c ->
        buildSet { while (c.moveToNext()) add(c.getString(0)) } }

    fun toggle(day: String, slot: String, done: Boolean) {
        writableDatabase.insertWithOnConflict("slot", null, ContentValues().apply { put("day", day); put("slot", slot); put("done", if (done) 1 else 0) }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Markdown export for Obsidian. */
    fun exportMarkdown(): String = buildString {
        append("# Workings Ledger\n\n")
        list().forEach { e -> append("## ${e.at} · ${e.kind} · ${e.title}\n- Intent: ${e.intent}\n- Sky: ${e.sky}\n- Notes: ${e.notes}\n- Outcome: ${e.outcome}\n\n") }
    }
}
