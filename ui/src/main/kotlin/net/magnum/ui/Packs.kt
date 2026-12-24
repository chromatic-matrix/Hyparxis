package net.magnum.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream

/**
 * Expansion packs (owner request, 21 Dec 2026): a pack is a zip the owner downloads and opens; the app copies its files into its own storage
 * (filesDir/overlay) and uses them from then on, through app updates, with nothing rebuilt. A pack holds pictures and data, never code:
 *   pack.json                {"id", "title", "version", "about"}
 *   art_hi/<key>.webp        full-size pictures for the viewer
 *   tarot/...                card pictures for the tarot decks (same paths as assets/tarot)
 *   art/...                  pictures laid over, or added to, the app's own (same paths as assets/art)
 *   data/painted_add.<id>.json   new painted pictures for the galleries: {"pictures": {...}, "sets": {...}} as art/painted2.json
 *   data/art_about.<id>.json     what to know about them, as art_about.json
 * Only those places and file kinds are taken; anything else in the zip is left alone. New screens and tools still come in a new app version.
 */
object Packs {
    class Info(val id: String, val title: String, val version: String, val about: String, val files: Int, val bytes: Long, val date: String)
    private val NAME = Regex("(art_hi|art|data|tarot)/[A-Za-z0-9_][A-Za-z0-9_./~-]*\\.(webp|png|jpg|jpeg|json)|film/[A-Za-z0-9_][A-Za-z0-9_-]*\\.(mp4|webm)")
    /** True for a zip entry the app will take. */
    fun accepts(name: String): Boolean = NAME.matches(name) && !name.contains("..") && !name.contains("//")
    fun root(ctx: Context) = File(ctx.filesDir, "overlay")
    /** The pack's copy of an asset path, when a pack brought one. */
    fun file(ctx: Context, path: String): File? = if (path.contains("..")) null else File(root(ctx), path).takeIf { it.isFile }
    /** A pack's copy first, else the app's own asset. */
    /** True when [path] is on the phone, brought by a pack or built into the app. Halls list only pictures that are there. */
    fun has(ctx: Context, path: String): Boolean = file(ctx, path) != null || runCatching { ctx.assets.open(path).close() }.isSuccess
    fun open(ctx: Context, path: String): InputStream = file(ctx, path)?.inputStream() ?: ctx.assets.open(path)
    /** The pack data files named data/<prefix>.<anything>.json. */
    fun data(ctx: Context, prefix: String): List<File> = File(root(ctx), "data").listFiles { f -> f.name.startsWith("$prefix.") && f.name.endsWith(".json") }?.sortedBy { it.name } ?: emptyList()
    /** Changes when a pack is added or removed, so loaders read again. */
    val generation = mutableIntStateOf(0)

    /** A pack this version of the app knows of (packs_known.json), and how it stands on this phone. */
    class Known(val id: String, val title: String, val file: String, val files: Int, val bytes: Long, val without: String, /** files of it on this phone; 0 = not added */ val have: Int, /** without it the app visibly falls back to older pictures */ val essential: Boolean = false) {
        val missing get() = have == 0; val grown get() = have in 1 until files }
    fun known(ctx: Context): List<Known> = runCatching { val here = installed(ctx).associateBy { it.id }
        val a = JSONObject(ctx.assets.open("packs_known.json").bufferedReader().use { it.readText() }).getJSONArray("packs")
        List(a.length()) { a.getJSONObject(it).let { o -> Known(o.getString("id"), o.getString("title"), o.getString("file"), o.getInt("files"), o.getLong("bytes"), o.getString("without"), here[o.getString("id")]?.files ?: 0, o.optBoolean("essential")) } } }.getOrDefault(emptyList())
    private fun ledger(ctx: Context) = File(root(ctx), "installed.json")
    fun installed(ctx: Context): List<Info> = runCatching { val a = JSONArray(ledger(ctx).readText())
        List(a.length()) { a.getJSONObject(it).let { o -> Info(o.optString("id"), o.optString("title"), o.optString("version"), o.optString("about"), o.optInt("files"), o.optLong("bytes"), o.optString("date")) } } }.getOrDefault(emptyList())
    private fun save(ctx: Context, list: List<Info>) { root(ctx).mkdirs(); ledger(ctx).writeText(JSONArray(list.map { JSONObject().put("id", it.id).put("title", it.title).put("version", it.version).put("about", it.about).put("files", it.files).put("bytes", it.bytes).put("date", it.date) }).toString()) }
    private fun listFile(ctx: Context, id: String) = File(root(ctx), "packs/" + id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".files")

    /** What a zip is, before anything is copied: its pack.json, or null when it is not a pack. */
    fun peek(ctx: Context, uri: Uri): Info? = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { raw -> java.util.zip.ZipInputStream(raw.buffered()).use { z ->
        var n = 0; while (n < 40) { val e = z.nextEntry ?: break; n++
            if (e.name == "pack.json") { val o = JSONObject(z.readBytes().toString(Charsets.UTF_8)); return@runCatching Info(o.getString("id"), o.optString("title", o.getString("id")), o.optString("version", "1"), o.optString("about"), o.optInt("files"), o.optLong("bytes"), "") } }
        null } } }.getOrNull()

    /** Copies the pack at [uri] in. Each file is written whole before it replaces an older one, so a stopped install leaves nothing half-made. */
    fun install(ctx: Context, uri: Uri, progress: (Int) -> Unit = {}): Result<Info> = runCatching {
        val base = root(ctx).apply { mkdirs() }; val canon = base.canonicalPath + File.separator; var head: JSONObject? = null; val names = ArrayList<String>(); var bytes = 0L
        ctx.contentResolver.openInputStream(uri)!!.use { raw -> java.util.zip.ZipInputStream(raw.buffered(1 shl 16)).use { z ->
            while (true) { val e = z.nextEntry ?: break
                if (e.name == "pack.json") { head = JSONObject(z.readBytes().toString(Charsets.UTF_8)); continue }
                if (e.isDirectory || !accepts(e.name)) continue
                val dst = File(base, e.name); if (!dst.canonicalPath.startsWith(canon)) continue
                dst.parentFile?.mkdirs(); val tmp = File(dst.path + ".part"); tmp.outputStream().use { z.copyTo(it, 1 shl 16) }
                if (tmp.length() > 0 && (!dst.exists() || dst.delete()) && tmp.renameTo(dst)) { names += e.name; bytes += dst.length(); if (names.size % 8 == 0) progress(names.size) } else tmp.delete() } } }
        val h = head ?: error("This file is not a Hyparxis pack: it has no pack.json."); if (names.isEmpty()) error("The pack holds no files the app can use.")
        val info = Info(h.getString("id"), h.optString("title", h.getString("id")), h.optString("version", "1"), h.optString("about"), names.size, bytes, java.time.LocalDate.now().toString())
        listFile(ctx, info.id).apply { parentFile?.mkdirs() }.writeText(names.joinToString("\n")); save(ctx, installed(ctx).filter { it.id != info.id } + info); info
    }
    /** Takes a pack's files out again (files a later pack also brought go too; install that pack again to put them back). */
    fun remove(ctx: Context, id: String) { val lf = listFile(ctx, id); runCatching { lf.readLines().forEach { n -> if (accepts(n)) File(root(ctx), n).delete() } }; lf.delete(); save(ctx, installed(ctx).filter { it.id != id }) }
    fun size(b: Long) = if (b >= 1 shl 20) "%.0f MB".format(b / 1048576.0) else "%.0f KB".format(b / 1024.0)
}

/** A pack the owner opened from his files (the app is offered for zip files): asked about once, then copied in. Placed at the app's root. */
object PackInstall { val pending = mutableStateOf<Uri?>(null); private val queue = ArrayDeque<Uri>()
    /** Several packs chosen at once are asked about one after another. */
    fun offer(uris: List<Uri>) { queue.addAll(uris); if (pending.value == null) next() }
    fun next() { pending.value = queue.removeFirstOrNull() } }

/** Books in packs go into the content database (off the main thread). */
private fun syncBooks(ctx: Context) { runCatching { net.magnum.core.CoreDb.get(ctx); net.magnum.core.BookPacks.sync(File(ctx.filesDir, "core.sqlite"), net.magnum.core.BookPacks.files(ctx)) } }
private fun reloadAfterPack() { ArtSkin.forget(); Packs.generation.intValue++; PaintedPictures.reload(); ArtAbout.reload() }

@Composable
fun PackInstallHost() {
    val uri = PackInstall.pending.value ?: return
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var info by remember(uri) { mutableStateOf<Packs.Info?>(null) }; var looked by remember(uri) { mutableStateOf(false) }; var state by remember(uri) { mutableStateOf("") }; var done by remember(uri) { mutableStateOf(false) }; var busy by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) { info = withContext(Dispatchers.IO) { Packs.peek(ctx.applicationContext, uri) }; looked = true }
    AlertDialog(onDismissRequest = { if (!busy) PackInstall.pending.value = null },
        title = { Text(if (!looked) "Reading the file…" else info?.title ?: "Not a Hyparxis pack") },
        text = { Column { val i = info
            if (looked && i == null) Text("This file has no pack.json, so nothing was changed.", fontSize = 16.sp)
            if (i != null) { if (i.about.isNotBlank()) Text(i.about, fontSize = 16.sp, lineHeight = 22.sp)
                Text("Version ${i.version}" + (if (i.files > 0) " · ${i.files} files" else "") + (if (i.bytes > 0) " · ${Packs.size(i.bytes)}" else ""), Modifier.padding(top = 6.dp), fontSize = 14.sp, color = Dim)
                Packs.installed(ctx).firstOrNull { it.id == i.id }?.let { Text("You have version ${it.version} of this pack; this replaces it.", fontSize = 14.sp, color = Dim) } }
            if (state.isNotBlank()) Text(state, Modifier.padding(top = 8.dp), fontSize = 16.sp, color = Gold) } },
        confirmButton = { if (info != null && !done) TextButton(enabled = !busy, onClick = { busy = true; state = "Adding…"
            scope.launch { val r = withContext(Dispatchers.IO) { Packs.install(ctx.applicationContext, uri) { n -> state = "Adding… $n files" }.onSuccess { syncBooks(ctx.applicationContext) } }
                state = r.fold({ "Added: ${it.files} files, ${Packs.size(it.bytes)}. It is in use now." }, { it.message ?: "It could not be added." }); if (r.isSuccess) reloadAfterPack(); busy = false; done = true } }) { Text("Add it to the app") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { PackInstall.next() }) { Text(if (done || (looked && info == null)) "Close" else "Not now") } })
}

/** The packs on this phone, with a way to add one by hand and to take one out. */
@Composable
fun PacksPanel(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current; val gen = Packs.generation.intValue
    val list = remember(gen) { Packs.installed(ctx) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) PackInstall.offer(uris) }
    val scope = rememberCoroutineScope()
    Column(modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text("EXPANSION PACKS", color = Gold, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 2.sp)
        Text(if (list.isEmpty()) "None added yet. A pack brings pictures and data into the app without a new version: download it, open it and choose Hyparxis, or add it here. The button opens your files; choose Drive in its side menu to take packs straight from Google Drive, several at once if you like." else "On this phone:", color = Soft, fontSize = 14.sp, lineHeight = 19.sp)
        list.forEach { p -> Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(p.title, color = Ink, fontSize = 16.sp); Text("Version ${p.version} · ${p.files} files · ${Packs.size(p.bytes)} · added ${p.date}", color = Dim, fontSize = 13.sp) }
            TextButton({ Packs.remove(ctx, p.id); reloadAfterPack(); scope.launch(Dispatchers.IO) { syncBooks(ctx.applicationContext) } }) { Text("Remove") } } }
        val known = remember(gen) { Packs.known(ctx) }
        if (known.isNotEmpty()) { Text("THE PACKS THIS VERSION USES", Modifier.padding(top = 10.dp), color = Gold, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 2.sp)
            Text("Large pictures live in packs so the app stays small. Nothing was taken out of Hyparxis: every picture is in the app or in one of these.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            known.forEach { k -> Column(Modifier.padding(vertical = 4.dp)) { Text(k.title, color = Ink, fontSize = 16.sp)
                Text(if (k.missing) "Not on this phone. Without it ${k.without}. Add ${k.file} (${k.files} files, ${Packs.size(k.bytes)})." else if (k.grown) "On this phone, but it has grown: ${k.have} of ${k.files} files. Add the newer ${k.file} to have them all." else "On this phone, complete: ${k.files} files.",
                    color = if (k.missing || k.grown) Warn else Soft, fontSize = 13.sp, lineHeight = 19.sp) } } }
        val better = remember(gen) { Upgrades.count(ctx) }
        if (better > 0) { var on by remember(gen) { mutableStateOf(Upgrades.on(ctx)) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Show the $better new versions in place of the first pictures. This is the general rule; any one picture can be set its own way under Archive, Choose your pictures, or with Show this one in the app when it is open large", Modifier.weight(1f), color = Ink, fontSize = 15.sp); androidx.compose.material3.Switch(on, { on = it; Upgrades.set(ctx, it) }) } }
        OutlinedButton({ pick.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")) }) { Text("Add packs from my phone or Google Drive") }
    }
}
