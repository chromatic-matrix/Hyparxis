package net.magnum.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypted backup of everything the owner creates in an app: every settings and journal store (SharedPreferences),
 * the birth profile, and the app's own files (notes, drafts), but never the rebuildable content database.
 * Format: "MAGUSBK1" + salt(16) + iv(12) + AES-256-GCM(zip), key = PBKDF2-HMAC-SHA256(passphrase, salt, 210,000).
 * The file goes wherever the owner saves it; nothing is sent anywhere.
 */
object Backup {
    private val MAGIC = "MAGUSBK1".toByteArray()
    private const val ITER = 210_000
    private val SKIP_FILES = setOf("core.sqlite", "core.sqlite.part", "core.version")

    fun encrypt(plain: ByteArray, pass: CharArray, iterations: Int = ITER): ByteArray {
        val rnd = SecureRandom(); val salt = ByteArray(16).also(rnd::nextBytes); val iv = ByteArray(12).also(rnd::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key(pass, salt, iterations), GCMParameterSpec(128, iv)) }
        return MAGIC + salt + iv + c.doFinal(plain)
    }
    /** Throws if the file is not a backup or the passphrase is wrong (GCM authentication fails). */
    fun decrypt(data: ByteArray, pass: CharArray, iterations: Int = ITER): ByteArray {
        require(data.size > 36 && data.copyOfRange(0, 8).contentEquals(MAGIC)) { "Not a Magus suite backup file." }
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(pass, data.copyOfRange(8, 24), iterations), GCMParameterSpec(128, data.copyOfRange(24, 36))) }
        return c.doFinal(data, 36, data.size - 36)
    }
    private fun key(pass: CharArray, salt: ByteArray, it: Int) =
        SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pass, salt, it, 256)).encoded, "AES")

    /** All preference stores as typed JSON (string sets kept as sets). */
    fun prefsJson(ctx: Context): JSONObject {
        val dir = File(ctx.applicationInfo.dataDir, "shared_prefs"); val out = JSONObject()
        dir.listFiles { f -> f.name.endsWith(".xml") }?.forEach { f -> val name = f.name.removeSuffix(".xml"); val o = JSONObject()
            ctx.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (k, v) -> o.put(k, JSONObject().put("t", when (v) {
                is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is Set<*> -> "s"; else -> "str" }).put("v", if (v is Set<*>) JSONArray(v.toList()) else v)) }
            out.put(name, o) }
        return out
    }
    fun create(ctx: Context, pass: CharArray): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry("prefs.json")); z.write(prefsJson(ctx).toString().toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("meta.json")); z.write(JSONObject().put("app", ctx.packageName).put("created", java.time.Instant.now().toString()).toString().toByteArray()); z.closeEntry()
            ctx.filesDir.walkTopDown().filter { it.isFile && it.name !in SKIP_FILES && it.length() < 50_000_000 }.forEach { f ->
                z.putNextEntry(ZipEntry("files/" + f.relativeTo(ctx.filesDir).path)); f.inputStream().use { it.copyTo(z) }; z.closeEntry() }
        }
        return encrypt(bos.toByteArray(), pass)
    }
    /** Restores preferences (replacing each store it contains) and files; returns a one-line summary. */
    fun restore(ctx: Context, data: ByteArray, pass: CharArray): String {
        var stores = 0; var files = 0
        ZipInputStream(ByteArrayInputStream(decrypt(data, pass))).use { z ->
            while (true) { val e = z.nextEntry ?: break; val bytes = z.readBytes()
                when {
                    e.name == "prefs.json" -> { val all = JSONObject(String(bytes)); all.keys().forEach { name -> val o = all.getJSONObject(name)
                        val ed = ctx.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
                        o.keys().forEach { k -> val x = o.getJSONObject(k); when (x.getString("t")) {
                            "b" -> ed.putBoolean(k, x.getBoolean("v")); "i" -> ed.putInt(k, x.getInt("v")); "l" -> ed.putLong(k, x.getLong("v"))
                            "f" -> ed.putFloat(k, x.getDouble("v").toFloat()); "s" -> ed.putStringSet(k, x.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() })
                            else -> ed.putString(k, x.getString("v")) } }
                        ed.commit(); stores++ } }
                    e.name.startsWith("files/") && !e.name.contains("..") -> { val f = File(ctx.filesDir, e.name.removePrefix("files/")); f.parentFile?.mkdirs(); f.writeBytes(bytes); files++ }
                } }
        }
        Settings.load(ctx)
        return "Restored $stores settings and journal stores and $files files."
    }
}
