package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.DeckMapper
import net.magnum.ui.*
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream

/** User-owned Tarot decks imported into the app's private storage (never bundled, never uploaded). */
object Decks {
    private const val MAX_FILES = 200
    private const val MAX_BYTES = 400L * 1024 * 1024
    data class Deck(val id: String, val name: String, val courts: String, val cards: Map<String, String>, val dir: File)
    fun root(ctx: Context) = File(ctx.filesDir, "decks").apply { mkdirs() }
    fun list(ctx: Context): List<Deck> = root(ctx).listFiles()?.mapNotNull { d -> runCatching {
        val j = JSONObject(File(d, "deck.json").readText()); val c = j.getJSONObject("cards")
        Deck(d.name, j.getString("name"), j.optString("courts"), c.keys().asSequence().associateWith { c.getString(it) }, d) }.getOrNull() }.orEmpty().sortedBy { it.name }
    /** The upgraded Golden Serpent is shown first (owner, 22 Dec 2026); a phone that still had the plain one is moved over once, and can move back. */
    fun activeId(ctx: Context): String { val p = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE); var id = p.getString("deck", null) ?: "gs"
        if (hasStone(ctx) && !p.getBoolean("stone_shown", false)) { p.edit().putBoolean("stone_shown", true).putString("deck", STONE).apply(); return STONE }   // his own stone tablets are shown once their pack is in; any deck can be chosen after
        if (id == STONE && !hasStone(ctx)) id = "gs"
        if (id != "gs" || p.getBoolean("gsu_shown", false) || upgraded(ctx).isEmpty()) return id
        p.edit().putBoolean("gsu_shown", true).putString("deck", UPGRADED).apply(); return UPGRADED }
    const val UPGRADED = "gsu"
    const val STONE = "stone"
    fun stonePath(card: String) = "tarot/gss/" + slug(card) + ".webp"
    fun hasStone(ctx: Context) = Packs.has(ctx, stonePath("The Fool"))
    data class Version(val path: String, val note: String)
    @Volatile private var up: Map<String, List<Version>>? = null
    @Volatile private var upGen = -1
    private fun slug(card: String) = card.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    /** The upgraded cards that are on the phone (they come by the picture pack "Golden Serpent, upgraded"): every version of each card, the best one first. Empty without the pack. */
    fun upgraded(ctx: Context): Map<String, List<Version>> = up?.takeIf { upGen == Packs.generation.intValue } ?: runCatching { val gen = Packs.generation.intValue; upGen = gen
        val j = JSONObject(ctx.assets.open("tarot/gsu/deck.json").bufferedReader().use { it.readText() })
        j.keys().asSequence().associateWith { k -> val a = j.getJSONArray(k); (0 until a.length()).map { i -> a.getJSONObject(i).let { Version("tarot/gsu/" + it.getString("file"), it.optString("note")) } }.filter { v -> Packs.has(ctx, v.path) } }.filterValues { it.isNotEmpty() }
    }.getOrDefault(emptyMap()).also { up = it }
    fun versions(ctx: Context, card: String): List<Version> = upgraded(ctx)[slug(card)].orEmpty()
    /** Which picture of a card the owner chose: a version number, or -1 for the first painting. */
    fun choice(ctx: Context, card: String) = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE).getInt("ver2_" + slug(card), 0)
    fun choose(ctx: Context, card: String, n: Int) = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE).edit().putInt("ver2_" + slug(card), n).apply()
    fun label(ctx: Context) = if (activeId(ctx) == STONE) "Golden Serpent in stone" else if (activeId(ctx) == UPGRADED) "Golden Serpent, upgraded" else active(ctx)?.name ?: "Tarot of the Golden Serpent (in-app images)"
    fun setActive(ctx: Context, id: String) = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE).edit().putString("deck", id).apply()
    @Volatile private var cache: Pair<String, Deck?>? = null
    fun active(ctx: Context): Deck? { val id = activeId(ctx); if (id == "gs" || id == UPGRADED || id == STONE) return null
        cache?.let { if (it.first == id) return it.second }
        return list(ctx).firstOrNull { it.id == id }.also { cache = id to it } }
    /** Image for a card in the active private deck ("file:" path), or null to use the bundled Golden Serpent. */
    fun image(ctx: Context, card: String): String? = if (activeId(ctx) == STONE) stonePath(card).takeIf { Packs.has(ctx, it) } else if (activeId(ctx) == UPGRADED) versions(ctx, card).let { v -> val n = choice(ctx, card); if (n < 0) null else (v.getOrNull(n) ?: v.firstOrNull())?.path }
        else active(ctx)?.let { d -> d.cards[card]?.let { "file:" + File(d.dir, it).absolutePath } }

    /** Lists image entries from a folder tree or a zip the user picked. Returns display names and an opener for each. */
    fun scanFolder(ctx: Context, tree: Uri): List<Pair<String, () -> java.io.InputStream>> {
        val out = mutableListOf<Pair<String, () -> java.io.InputStream>>()
        fun walk(docId: String, prefix: String) {
            val children = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            ctx.contentResolver.query(children, arrayOf(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID, android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { c ->
                while (c.moveToNext() && out.size < MAX_FILES) {
                    val id = c.getString(0); val name = c.getString(1); val mime = c.getString(2) ?: ""
                    if (mime == android.provider.DocumentsContract.Document.MIME_TYPE_DIR) walk(id, "$prefix$name/")
                    else if (DeckMapper.safeEntry("$prefix$name")) { val u = android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, id)
                        out += "$prefix$name" to { ctx.contentResolver.openInputStream(u)!! } }
                }
            }
        }
        walk(android.provider.DocumentsContract.getTreeDocumentId(tree), "")
        return out
    }
    fun unzipTo(ctx: Context, zip: Uri, tmp: File): List<String> {
        tmp.deleteRecursively(); tmp.mkdirs(); var total = 0L; val names = mutableListOf<String>()
        ctx.contentResolver.openInputStream(zip)!!.use { ins -> ZipInputStream(ins).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (!e.isDirectory && DeckMapper.safeEntry(e.name)) {
                    require(names.size < MAX_FILES) { "More than $MAX_FILES images: not a single deck?" }
                    val f = File(tmp, "%03d_".format(names.size) + e.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_"))
                    f.outputStream().use { o -> val buf = ByteArray(65536); var n: Int
                        while (z.read(buf).also { n = it } > 0) { total += n; require(total < MAX_BYTES) { "Archive too large" }; o.write(buf, 0, n) } }
                    names += e.name.substringAfterLast('/') + "\u0000" + f.name
                }
                e = z.nextEntry
            }
        } }
        return names
    }
    fun save(ctx: Context, name: String, courts: DeckMapper.Courts, mapped: Map<String, String>, open: (String) -> java.io.InputStream): Deck {
        val id = "deck_" + System.currentTimeMillis(); val dir = File(root(ctx), id).apply { mkdirs() }
        val cards = JSONObject()
        mapped.forEach { (card, src) -> val ext = src.substringAfterLast('.').lowercase()
            val fn = card.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_') + "." + ext
            open(src).use { i -> File(dir, fn).outputStream().use { i.copyTo(it) } }; cards.put(card, fn) }
        File(dir, "deck.json").writeText(JSONObject().put("name", name).put("courts", courts.name).put("created", java.time.Instant.now().toString())
            .put("rights", "user-owned deck; private on this device; not part of the app").put("cards", cards).toString(1))
        cache = null
        return list(ctx).first { it.id == id }
    }
    fun delete(ctx: Context, id: String) { File(root(ctx), id).deleteRecursively(); if (activeId(ctx) == id) setActive(ctx, "gs"); cache = null }
}

/** Import, choose and remove private decks. */
@Composable
fun DeckManagerSection(onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var decks by remember { mutableStateOf(Decks.list(ctx)) }
    var active by remember { mutableStateOf(Decks.activeId(ctx)) }
    var courts by remember { mutableStateOf(DeckMapper.Courts.WAITE) }
    var strength8 by remember { mutableStateOf(true) }
    var pending by remember { mutableStateOf<Pair<DeckMapper.Result, Map<String, () -> java.io.InputStream>>?>(null) }
    var deckName by rememberSaveable { mutableStateOf("My deck") }
    var lastEntries by remember { mutableStateOf<List<Pair<String, () -> java.io.InputStream>>>(emptyList()) }
    var msg by rememberSaveable { mutableStateOf("") }
    fun scanned(entries: List<Pair<String, () -> java.io.InputStream>>) {
        val names = entries.map { it.first }
        courts = DeckMapper.guessCourts(names)                     // suggested from the file names; the chips below can change it
        val r = DeckMapper.map(names, courts, strength8)
        lastEntries = entries
        pending = r to entries.toMap(); msg = ""
    }
    val pickFolder = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()) { u ->
        if (u != null) runCatching { scanned(Decks.scanFolder(ctx, u)) }.onFailure { msg = "Could not read the folder: ${it.message}" } }
    val pickZip = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) runCatching { val tmp = File(ctx.cacheDir, "deck_import")
            val names = Decks.unzipTo(ctx, u, tmp)
            scanned(names.map { n -> val (orig, f) = n.split('\u0000'); orig to { File(tmp, f).inputStream() } }) }.onFailure { msg = "Could not read the zip: ${it.message}" } }
    Section("Your decks") {
        Text("Show the cards from a deck you own instead of the Golden Serpent. Images are copied into this app's private storage only; they are never uploaded or shared.", fontSize = 12.sp)
        LazyRow { if (Decks.hasStone(ctx)) item { FilterChip(active == Decks.STONE, { Decks.setActive(ctx, Decks.STONE); active = Decks.STONE; onChanged() }, { Text("Golden Serpent in stone") }, Modifier.padding(2.dp)) }
            if (Decks.upgraded(ctx).isNotEmpty()) item { FilterChip(active == Decks.UPGRADED, { Decks.setActive(ctx, Decks.UPGRADED); active = Decks.UPGRADED; onChanged() }, { Text("Golden Serpent, upgraded") }, Modifier.padding(2.dp)) }
            item { FilterChip(active == "gs", { Decks.setActive(ctx, "gs"); active = "gs"; onChanged() }, { Text("Golden Serpent") }, Modifier.padding(2.dp)) }
            items(decks) { d -> FilterChip(active == d.id, { Decks.setActive(ctx, d.id); active = d.id; onChanged() }, { Text("${d.name} (${d.cards.size})") }, Modifier.padding(2.dp)) } }
        Text("File names say which card is which. Courts in the files are named (suggested automatically after you pick files; change it if wrong):", fontSize = 12.sp)
        LazyRow { items(DeckMapper.Courts.values().toList()) { c -> FilterChip(courts == c, { courts = c; if (lastEntries.isNotEmpty()) pending = DeckMapper.map(lastEntries.map { it.first }, c, strength8) to lastEntries.toMap() }, { Text(when (c) {
            DeckMapper.Courts.WAITE -> "Page, Knight, Queen, King"; DeckMapper.Courts.GOLDEN_DAWN -> "Princess, Prince, Queen, King (Book T)"; else -> "Princess, Prince, Queen, Knight (Thoth)" }, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(strength8, { strength8 = it }); Text("  Bare number 8 is Strength (off: 8 is Justice)", fontSize = 12.sp) }
        Row { OutlinedButton(onClick = { pickFolder.launch(null) }) { Text("Import folder") }; Spacer(Modifier.width(8.dp)); OutlinedButton(onClick = { pickZip.launch(arrayOf("application/zip", "application/octet-stream")) }) { Text("Import zip") } }
        pending?.let { (r, open) ->
            Text("Matched ${r.mapped.size} of 78", color = if (r.complete) Gold else Color(0xFFE0B05A), fontSize = 15.sp)
            if (r.missing.isNotEmpty()) Text("Missing: " + r.missing.joinToString(", "), fontSize = 12.sp)
            if (r.duplicates.isNotEmpty()) Text("More than one file for: " + r.duplicates.entries.joinToString("; ") { "${it.key} (${it.value.joinToString()})" } + " — the first is used.", fontSize = 12.sp)
            if (r.unmatched.isNotEmpty()) Text("Not recognised: " + r.unmatched.take(12).joinToString(", ") + if (r.unmatched.size > 12) " …" else "", fontSize = 12.sp, color = Dim)
            OutlinedTextField(deckName, { deckName = it }, Modifier.fillMaxWidth(), label = { Text("Deck name") }, singleLine = true)
            Text(if (r.complete) "All 78 cards found." else "Cards not found will keep showing the Golden Serpent image.", fontSize = 12.sp, color = Dim)
            Row { Button(enabled = r.mapped.isNotEmpty(), onClick = { runCatching { val d = Decks.save(ctx, deckName, courts, r.mapped) { open.getValue(it)() }
                    Decks.setActive(ctx, d.id); active = d.id; decks = Decks.list(ctx); pending = null; msg = "Imported ${d.cards.size} cards."; onChanged() }
                    .onFailure { msg = "Import failed: ${it.message}" } }) { Text("Import ${r.mapped.size} cards") }
                Spacer(Modifier.width(8.dp)); TextButton(onClick = { pending = null }) { Text("Cancel") } }
        }
        if (active != "gs" && active != Decks.UPGRADED && active != Decks.STONE) TextButton(onClick = { Decks.delete(ctx, active); active = "gs"; decks = Decks.list(ctx); onChanged() }) { Text("Remove the selected deck from this phone") }
        if (msg.isNotEmpty()) Text(msg, color = Gold, fontSize = 13.sp)
    }
}

/** On a card's page: the pictures of this card side by side, the first painting last. A tap puts one in the deck. */
@Composable
fun CardVersions(card: String, first: String?, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    if (Decks.activeId(ctx) != Decks.UPGRADED) return
    val v = remember(card) { Decks.versions(ctx, card) }; if (v.isEmpty()) return
    var n by remember(card) { mutableStateOf(Decks.choice(ctx, card).let { if (it >= v.size) 0 else it }) }
    var notes by rememberSaveable(card) { mutableStateOf(false) }
    val all = v.mapIndexed { i, x -> Triple(i, x.path, if (v.size == 1) "Upgraded" else "Upgraded ${i + 1}") } + listOfNotNull(first?.let { Triple(-1, it, "Original") })
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { all.forEach { (i, path, t) ->
            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                CardImage(path, false, 104.dp, 4, onClick = { n = i; Decks.choose(ctx, card, i); onChanged() })
                Text(if (i == n) "$t, shown" else t, color = if (i == n) Gold else Dim, fontSize = 12.sp) } } }
        val note = v.getOrNull(n)?.note.orEmpty()
        if (note.isNotBlank()) { TextButton(onClick = { notes = !notes }) { Text(if (notes) "Hide the check" else "What changed from the original") }
            if (notes) Text(note, fontSize = 13.sp) }
    }
}
