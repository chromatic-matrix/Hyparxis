package net.magnum.core

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Backs up the app's own user data (journal database, settings) to a zip the user chooses, and restores it.
 *  The bundled reference database (core.sqlite) is not included: it ships with the app. */
object DataBackup {
    private val DIRS = listOf("databases", "shared_prefs", "app_webview")
    /** databases/ and shared_prefs/ one level deep; the WebView's Local Storage (Magus pages keep their logs there) at any depth. */
    fun isUserFile(rel: String): Boolean {
        if (".." in rel || rel.startsWith("/")) return false
        val parts = rel.split('/')
        if (parts.any { it.isBlank() }) return false
        return when (parts[0]) {
            "databases", "shared_prefs" -> parts.size == 2 && !parts[1].startsWith("core")
            "app_webview" -> parts.size >= 3 && (rel.contains("/Local Storage/") || rel.contains("/IndexedDB/"))
            else -> false
        }
    }
    fun export(ctx: Context, uri: Uri): Int {
        var n = 0
        ctx.contentResolver.openOutputStream(uri)?.use { os -> ZipOutputStream(os).use { z ->
            z.putNextEntry(ZipEntry("MAGNUM_BACKUP.txt")); z.write("app=${ctx.packageName}\ncreated=${java.time.Instant.now()}\n".toByteArray()); z.closeEntry()
            for (d in DIRS) File(ctx.dataDir, d).walkTopDown().filter { it.isFile }.forEach { f ->
                val rel = f.relativeTo(ctx.dataDir).invariantSeparatorsPath
                if (isUserFile(rel)) { z.putNextEntry(ZipEntry(rel)); f.inputStream().use { it.copyTo(z) }; z.closeEntry(); n++ } }
        } } ?: error("Could not open the chosen file.")
        return n
    }
    /** Restores files from a backup made by [export] for the same app. Returns the number of files restored. Restart the app afterwards. */
    fun restore(ctx: Context, uri: Uri): Int {
        var n = 0; var ok = false
        val tmp = File(ctx.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        ctx.contentResolver.openInputStream(uri)?.use { ins -> ZipInputStream(ins).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (e.name == "MAGNUM_BACKUP.txt") ok = String(z.readBytes()).contains("app=${ctx.packageName}")
                else if (!e.isDirectory && isUserFile(e.name)) { File(tmp, e.name).apply { parentFile?.mkdirs() }.outputStream().use { z.copyTo(it) } }
                e = z.nextEntry
            }
        } } ?: error("Could not open the chosen file.")
        require(ok) { "This is not a backup of ${ctx.packageName}." }
        tmp.walkTopDown().filter { it.isFile }.forEach { f -> val rel = f.relativeTo(tmp).invariantSeparatorsPath
            if (isUserFile(rel)) { f.copyTo(File(ctx.dataDir, rel).apply { parentFile?.mkdirs() }, overwrite = true); n++ } }
        tmp.deleteRecursively()
        return n
    }
}
