package net.magnum.suite

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream

/**
 * The owner's own talismans, amulets and sigil plates (images made outside the app). They are private and never in Git:
 *  - built in: assets/my_talismans/index.json and its images, copied in at build time (the folder is git-ignored);
 *  - imported on the phone: filesDir/my_talismans/<id>/piece.json beside the copied images.
 * Both use one format, documented in proj/MY_TALISMANS_FORMAT.md.
 */
object MyPieces {
    const val ASSET_DIR = "my_talismans"
    const val FORMAT = 1

    val KINDS = listOf("talisman", "amulet", "statement sigil", "hypersigil plate", "pentacle", "kamea seal", "psalm amulet", "bind rune",
        "angelic sigil", "scarab amulet", "prayer card", "memory image", "gazing card")
    /** Waxing Moon shows these (drawing toward); waning shows the amulet kinds (keeping away). Owner's rotation rule, not a source's. */
    val TALISMAN_KINDS = setOf("talisman")
    val AMULET_KINDS = setOf("amulet", "psalm amulet", "scarab amulet")

    /** The key page's text sections, in the order shown: json key to heading. */
    val SECTIONS = listOf("why" to "Why it was chosen", "contents" to "What is on it", "consecrate" to "How to consecrate it", "meditate" to "How to meditate with it",
        "timing" to "Timing rules", "licence_to_depart" to "Licence to depart")

    enum class Origin { BUILT_IN, IMPORTED }

    data class Images(val front: String = "", val back: String = "", val gazing: String = "", val wallpaper: String = "", val extra: List<String> = emptyList())

    data class Piece(
        val id: String, val title: String, val kind: String, val purpose: String, val planets: List<String>,
        val statement: String, val binding: String, val sigilLetters: String, val images: Images,
        val sections: Map<String, String>, val sources: List<String>, val election: String, val claim: String,
        val origin: Origin, val dir: String,
    ) {
        val gazeImage: String get() = images.gazing.ifBlank { images.front }
    }

    private fun JSONObject.str(k: String) = optString(k, "").trim()
    private fun JSONObject.strs(k: String): List<String> = when (val v = opt(k)) {
        is JSONArray -> List(v.length()) { v.optString(it).trim() }.filter { it.isNotEmpty() }
        is String -> v.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
        else -> emptyList() }

    fun parse(j: JSONObject, origin: Origin, dir: String): Piece {
        val im = j.optJSONObject("images") ?: JSONObject()
        val sec = j.optJSONObject("sections") ?: JSONObject()
        val kind = j.str("kind").lowercase().let { k -> KINDS.firstOrNull { it == k } ?: k.ifBlank { "talisman" } }
        return Piece(j.str("id").ifBlank { j.str("title").lowercase().replace(Regex("[^a-z0-9]+"), "-") }, j.str("title").ifBlank { "Untitled piece" }, kind,
            j.str("purpose").ifBlank { "Other" }, j.strs("planets").map { it.lowercase().replaceFirstChar { c -> c.uppercase() } },
            j.str("statement"), j.str("binding"), j.str("sigil_letters"),
            Images(im.str("front"), im.str("back"), im.str("gazing"), im.str("wallpaper"), im.strs("extra")),
            SECTIONS.associate { (k, _) -> k to sec.str(k) }.filterValues { it.isNotEmpty() }, j.strs("sources"), j.str("election"),
            j.str("claim").ifBlank { "personal: the owner's own piece" }, origin, dir)
    }

    fun toJson(p: Piece): JSONObject = JSONObject().put("id", p.id).put("title", p.title).put("kind", p.kind).put("purpose", p.purpose)
        .put("planets", JSONArray(p.planets)).put("statement", p.statement).put("binding", p.binding).put("sigil_letters", p.sigilLetters)
        .put("images", JSONObject().put("front", p.images.front).put("back", p.images.back).put("gazing", p.images.gazing).put("wallpaper", p.images.wallpaper).put("extra", JSONArray(p.images.extra)))
        .put("sections", JSONObject().also { o -> p.sections.forEach { (k, v) -> o.put(k, v) } }).put("sources", JSONArray(p.sources))
        .put("election", p.election).put("claim", p.claim)

    /** What the built-in folder held: its pieces, and a plain status line when it is missing, empty or unreadable. */
    data class Loaded(val pieces: List<Piece>, val builtInStatus: String?)

    fun loadBuiltIn(ctx: Context): Pair<List<Piece>, String?> {
        val text = runCatching { ctx.assets.open("$ASSET_DIR/index.json").use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
            ?: return emptyList<Piece>() to "This build carries no folder of your pieces (assets/$ASSET_DIR/index.json is not in it)."
        return runCatching {
            val root = text.trim().let { if (it.startsWith("[")) JSONObject().put("pieces", JSONArray(it)) else JSONObject(it) }
            val a = root.optJSONArray("pieces") ?: JSONArray()
            val list = List(a.length()) { parse(a.getJSONObject(it), Origin.BUILT_IN, ASSET_DIR) }
            list to (if (list.isEmpty()) "The folder of your pieces in this build is empty." else null)
        }.getOrElse { emptyList<Piece>() to "The index of your pieces could not be read (${it.message ?: it.javaClass.simpleName})." }
    }

    fun importRoot(ctx: Context) = File(ctx.filesDir, ASSET_DIR).apply { mkdirs() }

    fun loadImported(ctx: Context): List<Piece> = importRoot(ctx).listFiles()?.filter { it.isDirectory }?.mapNotNull { d ->
        runCatching { parse(JSONObject(File(d, "piece.json").readText()), Origin.IMPORTED, d.absolutePath) }.getOrNull() }?.sortedBy { it.title } ?: emptyList()

    fun loadAll(ctx: Context): Loaded { val (b, s) = loadBuiltIn(ctx); return Loaded(b + loadImported(ctx), s) }

    private fun open(ctx: Context, p: Piece, rel: String): InputStream? = runCatching {
        if (p.origin == Origin.BUILT_IN) ctx.assets.open("$ASSET_DIR/$rel") else File(p.dir, rel).inputStream() }.getOrNull()

    /** The owner prefers sigils in a hairline ("its easier to see everything", 25 Dec 2026): drawn thin unless he chooses them as painted. */
    fun hair(ctx: Context) = ctx.getSharedPreferences("my_pieces", Context.MODE_PRIVATE).getBoolean("hair", true)
    fun setHair(ctx: Context, on: Boolean) = ctx.getSharedPreferences("my_pieces", Context.MODE_PRIVATE).edit().putBoolean("hair", on).apply()
    /** The letters whose path a bare sigil picture is: the statement's own letters; for the nine planetary gaze pictures the consonants of the statement and its binding, each once. All 54 painted sigils were laid over this path and agree with it (25 Dec 2026). */
    fun pathLetters(p: Piece, rel: String): String = if (p.origin != Origin.BUILT_IN) "" else if (p.kind == "statement sigil" && (rel == p.images.front || rel == p.images.gazing)) p.sigilLetters
        else if (p.images.gazing.isNotBlank() && rel == p.images.gazing && rel != p.images.front) (p.statement + p.binding).uppercase().filter { it in 'A'..'Z' && it !in "AEIOU" }.toList().distinct().joinToString("") else ""
    /** The same sigil in a thin line, drawn again from its own letters; null when the picture is not a bare sigil. The painted one is kept. */
    private fun thin(ctx: Context, p: Piece, rel: String, maxDim: Int): Bitmap? { if (!hair(ctx)) return null
        val l = pathLetters(p, rel); if (l.length < 2) return null
        val plan = SigilFigure.plan(SigilFigure.Method.GRID, l, l, null, SigilFigure.Numerals.WESTERN, emptyList(), false) ?: return null
        return SigilFigure.bitmap(SigilFigure.build(plan, SigilFigure.Style(line = SigilFigure.Line.MEDIUM, enclosure = SigilFigure.Enclosure.CIRCLE, marks = false), ""), maxDim.coerceIn(300, 2048)) }

    /** Decodes one of a piece's images no larger than [maxDim] on its long side (full resolution when it is smaller). */
    fun bitmap(ctx: Context, p: Piece, rel: String, maxDim: Int): Bitmap? {
        if (rel.isBlank()) return null
        thin(ctx, p, rel, maxDim)?.let { return it }
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Measuring always answers null (that is what inJustDecodeBounds means), so its answer must not be read as "no picture": only a file that will not open is.
        // Until 25 Dec 2026 it was read so, and no picture of this library was ever shown (the owner found it).
        val source = open(ctx, p, rel) ?: return null
        source.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= maxDim) s *= 2
        return open(ctx, p, rel)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
    }

    /** Copies an image of a piece, bytes unchanged, to the share folder; returns the file and its type. */
    fun exportCopy(ctx: Context, p: Piece, rel: String): Pair<File, String>? {
        val ext = rel.substringAfterLast('.', "png").lowercase()
        val mime = when (ext) { "jpg", "jpeg" -> "image/jpeg"; "webp" -> "image/webp"; else -> "image/png" }
        val f = File(File(ctx.cacheDir, "figure_exports").apply { mkdirs() }, (p.id + "_" + rel.substringAfterLast('/')).replace(Regex("[^A-Za-z0-9._ -]"), "_"))   // the FileProvider's shared folder
        thin(ctx, p, rel, 2048)?.let { b -> val g = File(f.parentFile, f.nameWithoutExtension + "_thin.png"); g.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; return g to "image/png" }
        return open(ctx, p, rel)?.use { i -> f.outputStream().use { i.copyTo(it) }; f to mime }
    }

    private fun newId(title: String) = (title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(32).ifBlank { "piece" }) + "-" + System.currentTimeMillis().toString(36)

    /** Writes an imported or generated piece: the folder, the images already in it, and piece.json. */
    private fun write(dir: File, p: Piece): Piece { File(dir, "piece.json").writeText(toJson(p).toString(2)); return p.copy(origin = Origin.IMPORTED, dir = dir.absolutePath) }

    /**
     * Imports files picked on the phone (images, or a PDF whose pages are rendered as images, at most 12 pages). In the order picked:
     * the first becomes the front, the second the back, the rest extra pictures. Copies into app-private storage.
     */
    fun import(ctx: Context, uris: List<Uri>, meta: Piece): Piece {
        val id = newId(meta.title); val dir = File(importRoot(ctx), id).apply { mkdirs() }
        val names = mutableListOf<String>()
        uris.forEachIndexed { i, u ->
            val type = ctx.contentResolver.getType(u) ?: ""
            if (type == "application/pdf" || u.toString().lowercase().endsWith(".pdf")) names += renderPdf(ctx, u, dir, "pdf${i}")
            else { val ext = when { type.endsWith("jpeg") -> "jpg"; type.endsWith("webp") -> "webp"; else -> "png" }
                val n = "img$i.$ext"; ctx.contentResolver.openInputStream(u)?.use { inp -> File(dir, n).outputStream().use { inp.copyTo(it) } }; names += n }
        }
        val im = Images(names.getOrElse(0) { "" }, names.getOrElse(1) { "" }, meta.images.gazing, meta.images.wallpaper, names.drop(2))
        return write(dir, meta.copy(id = id, images = im))
    }

    private fun renderPdf(ctx: Context, u: Uri, dir: File, stem: String): List<String> {
        val pfd = ctx.contentResolver.openFileDescriptor(u, "r") ?: return emptyList()
        return pfd.use { fd -> android.graphics.pdf.PdfRenderer(fd).use { r ->
            (0 until minOf(r.pageCount, 12)).map { i -> r.openPage(i).use { pg ->
                val w = 2048; val h = (w.toFloat() * pg.height / pg.width).toInt().coerceAtLeast(1)
                val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE)
                pg.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val n = "${stem}_p${i + 1}.png"; File(dir, n).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; b.recycle(); n } } } }
    }

    /** Saves a figure made on the bench as a piece of its own (front image = the figure). */
    fun saveGenerated(ctx: Context, bmp: Bitmap, meta: Piece): Piece {
        val id = newId(meta.title); val dir = File(importRoot(ctx), id).apply { mkdirs() }
        File(dir, "front.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return write(dir, meta.copy(id = id, images = Images(front = "front.png")))
    }

    /** Deletes an imported piece (built-in pieces live in the build and cannot be deleted here). */
    fun delete(p: Piece): Boolean = p.origin == Origin.IMPORTED && File(p.dir).let { d -> d.parentFile?.name == ASSET_DIR && d.deleteRecursively() }

    /** The pieces for this hour: the hour's planet, talismans while the Moon waxes and amulets while it wanes. */
    fun forHour(all: List<Piece>, planet: String, waxing: Boolean): List<Piece> =
        all.filter { planet in it.planets && it.kind in (if (waxing) TALISMAN_KINDS else AMULET_KINDS) }

    fun blank(kind: String = "talisman") = Piece("", "", kind, "", emptyList(), "", SigilBench.DEFAULT_BINDING, "", Images(), emptyMap(), emptyList(), "",
        "personal: the owner's own piece", Origin.IMPORTED, "")
}
