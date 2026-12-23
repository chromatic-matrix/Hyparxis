package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.Kamea
import net.magnum.ui.*

/** The last five compositions, kept as their one-line codes (PlateSpec.encode) in the app's preferences. */
object PlateRecents {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("plate_composer", Context.MODE_PRIVATE)
    fun list(ctx: Context): List<String> = prefs(ctx).getString("recent", "").orEmpty().split("\n").filter { it.isNotBlank() }
    fun push(ctx: Context, code: String) { prefs(ctx).edit().putString("recent", (listOf(code) + list(ctx).filter { it != code }).take(5).joinToString("\n")).apply() }
}

/** The planet's square as the app holds it (Rankine's numbers, checked), or a constructed square when the book's cannot be read. */
private fun plateKamea(core: net.magnum.core.CoreDb, planet: String): Pair<List<List<Int>>, String> {
    val order = PlateGeometry.PLANET_ORDER[planet] ?: 6; val m = PlateGeometry.magicConstant(order)
    val held = runCatching { core.kameaRows() }.getOrDefault(emptyList()).firstOrNull { it.first == planet }?.let { (_, rows, page) ->
        runCatching { Kamea.parse(rows) }.getOrNull()?.takeIf { it.size == order && PlateGeometry.isMagic(it) }?.let { g ->
            g to "Square of $planet: numbers as printed in David Rankine, Conjuring the Planetary Intelligences (Sloane MS 3821), p. $page. Checked by the app: every row, column and both diagonals sum to $m." } }
    return held ?: (PlateGeometry.constructSquare(order) to "Square of $planet: the book's square could not be read here, so the app built one of order $order by a standard construction " +
        "(de la Loubère for odd orders, the complement method for 4 and 8, Strachey's for 6). Every line sums to $m, but the arrangement may differ from the traditional square.")
}

/** One piece of text on the plate, for the legibility guard: what it is, its letter size (fraction of W) and its capital-height ratio. */
private data class GuardItem(val label: String, val size: Double, val capRatio: Double, val blocks: Boolean = true)

@Composable
fun PlateComposerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { net.magnum.core.CoreDb.get(ctx) }
    var code by rememberSaveable { mutableStateOf(PlateRecents.list(ctx).firstOrNull() ?: PlateSpec().encode()) }
    val spec = remember(code) { PlateSpec.decode(code) }
    fun set(s: PlateSpec) { code = s.encode() }
    var big by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    var showAllLines by rememberSaveable { mutableStateOf(false) }
    var widthText by rememberSaveable(spec.printUnit) { mutableStateOf("%.1f".format(java.util.Locale.ROOT, spec.printW)) }
    var busy by remember { mutableStateOf(false) }
    var recents by remember { mutableStateOf(PlateRecents.list(ctx)) }
    val scope = rememberCoroutineScope()
    val hOverW = if (spec.portrait) 1.5 else 1.0

    val psalms = remember { Psalter.all(ctx) }
    val hasHebrew = psalms.isNotEmpty() && psalms.all { it.he.isNotEmpty() }
    val texts: List<RingText?> = remember(spec.rings, psalms) { spec.rings.map { r ->
        val p = psalms.getOrNull(r.psalm - 1)
        when (r.kind) {
            "kjv" -> p?.kjv?.getOrNull(r.verse - 1)?.let { RingText(it.uppercase(java.util.Locale.ROOT), false, "Psalm ${r.psalm}:${r.verse}, King James Version, in capitals", Psalter.source) }
            "he" -> p?.he?.getOrNull(r.verse - 1)?.let { RingText(Psalter.plain(it), true,
                "Psalm ${r.psalm}, verse ${r.verse} as numbered in the Hebrew (cantillation marks left out, vowels kept). No English is set beside it: Hebrew verse numbers count the title, so they can run one ahead of the English.", Psalter.source) }
            else -> null
        } } }
    val rings = remember(spec, texts) { PlateRenderer.layout(spec, texts) }
    val kamea = remember(spec.planet) { plateKamea(core, spec.planet) }

    // the moment, its caption for the lower margin
    val moment = remember(spec.moment) { if (spec.moment > 0) PlateMoment.info(spec.moment) else null }
    val caption = moment?.caption ?: ""

    // micrography: a whole psalm in the King James English, in capitals, word by word with its verse
    val microVerses = remember(spec.microPsalm, psalms) { psalms.getOrNull(spec.microPsalm - 1)?.kjv ?: emptyList() }
    val microWords = remember(microVerses) { PlateMicrography.words(microVerses.map { it.uppercase(java.util.Locale.ROOT) }) }
    val microKey = code + "|" + caption
    val microState by produceState(Triple("", null as MicroOut?, ""), microKey, rings, microWords) {
        val r = withContext(Dispatchers.Default) { runCatching { PlateRenderer.microLayout(spec, rings, microWords.map { it.first }, hOverW, caption.isNotBlank()) }
            .getOrElse { null to "The micrography could not be laid out: ${it.message ?: it.javaClass.simpleName}" } }
        value = Triple(microKey, r.first, r.second)
    }
    val micro = microState.second.takeIf { microState.first == microKey && spec.micro != "none" }
    val microNote = if (microState.first == microKey) microState.third else ""

    // the seal: a name traced on the square
    val sealHeld = if (spec.sealMode == "he") PlateSeal.held(spec.sealKey) else null
    val sealHebrew = when (spec.sealMode) { "he" -> sealHeld?.hebrew ?: ""; "latin" -> PlateSeal.fromLatin(spec.sealLatin); else -> "" }
    val sealSteps = remember(sealHebrew, kamea.first) { if (sealHebrew.isBlank()) emptyList() else PlateSeal.steps(sealHebrew, kamea.first) }
    val trace = if (spec.centre == "kamea") PlateSeal.path(sealSteps) else emptyList()

    fun extrasFor(m: MicroOut?) = PlateExtras(m, trace, caption)
    /** The micrography for an export: the one on screen when it is current, otherwise laid out now (exports never use a stale layout). */
    fun microNow(): MicroOut? = if (spec.micro == "none") null else micro ?: PlateRenderer.microLayout(spec, rings, microWords.map { it.first }, hOverW, caption.isNotBlank()).first

    // the legibility guard: every piece of text, at the stated print width
    val guardItems = buildList {
        rings.forEachIndexed { i, r -> if (r != null && r.ok && r.text.isNotEmpty()) add(GuardItem("Ring ${i + 1}", r.sizeFrac.toDouble(), if (r.rtl) PlateMicrography.Guard.CAP_HEBREW else PlateMicrography.Guard.CAP_LATIN)) }
        micro?.let { add(GuardItem("Micrography", it.fill.size, PlateMicrography.Guard.CAP_LATIN)) }
        if (caption.isNotBlank()) add(GuardItem("Moment line", PlateRenderer.CAPTION.toDouble(), PlateMicrography.Guard.CAP_LATIN))
        if (spec.centre == "kamea") add(GuardItem("Numbers in the square", PlateRenderer.kameaNumeralSize(spec, rings, kamea.first.size).toDouble(), PlateMicrography.Guard.CAP_LATIN, blocks = false))
    }
    fun capMm(g: GuardItem) = PlateMicrography.Guard.capMm(g.size, spec.printWidthMm, g.capRatio)
    val blocked = guardItems.filter { it.blocks && PlateMicrography.Guard.level(capMm(it)) == PlateMicrography.Guard.Level.BLOCK }
    fun refusal(): String? = if (blocked.isEmpty()) null else "Export refused by the lab's legibility guard: " + blocked.joinToString("; ") { "%s would print %.2f mm tall".format(java.util.Locale.ROOT, it.label, capMm(it)) } +
        ". Under 1.0 mm blocks (its rule AR-19). State a larger print width, or let that text go."

    fun render(px: Int): Bitmap {
        val w = if (spec.portrait) px * 2 / 3 else px
        val b = Bitmap.createBitmap(w, px, Bitmap.Config.ARGB_8888)
        PlateRenderer.draw(android.graphics.Canvas(b), w.toFloat(), px.toFloat(), spec, rings, if (spec.centre == "kamea") kamea.first else null, extrasFor(microNow()))
        return b
    }
    fun drawer(): PlateExport.Drawer { val m = microNow(); val k = if (spec.centre == "kamea") kamea.first else null
        return PlateExport.Drawer { c, w, h -> PlateRenderer.draw(c, w, h, spec, rings, k, extrasFor(m)) } }
    fun stamp() = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    fun save() { refusal()?.let { status = it; return }; busy = true; status = "Drawing the plate…"; val px = if (big) 4096 else 2048; val c = code
        scope.launch { status = withContext(Dispatchers.Default) { runCatching {
            val bmp = render(px)
            val name = "Hyparxis-Plate-${stamp()}.png"
            val values = android.content.ContentValues().apply { put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Hyparxis") }
            val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("the gallery refused the file")
            val dims = "${bmp.width} × ${bmp.height} px"
            ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; bmp.recycle()
            PlateRecents.push(ctx, c)
            "Saved to your gallery, in Pictures/Hyparxis: $name ($dims)" }.getOrElse { "The plate could not be saved: ${it.message ?: it.javaClass.simpleName}" } }
            recents = PlateRecents.list(ctx); busy = false } }
    fun share() { refusal()?.let { status = it; return }; busy = true; status = "Drawing the plate to share…"; val c = code
        scope.launch { status = withContext(Dispatchers.Default) { runCatching {
            val bmp = render(2048); val f = FigureTools.png(ctx, bmp, "Hyparxis-Plate-${stamp()}"); bmp.recycle()
            PlateRecents.push(ctx, c); FigureTools.share(ctx, f, "image/png", "Sacred plate"); "" }.getOrElse { "The plate could not be shared: ${it.message ?: it.javaClass.simpleName}" } }
            recents = PlateRecents.list(ctx); busy = false } }
    fun pdf(tiled: Boolean) { refusal()?.let { status = it; return }; busy = true; val c = code
        status = if (tiled) "Laying the plate out on sheets…" else "Drawing the plate at its true size…"
        scope.launch { status = withContext(Dispatchers.Default) { runCatching {
            val (wMm, hMm) = PlateExport.plateMm(spec)
            val size = "%.1f × %.1f mm (%.2f × %.2f in)".format(java.util.Locale.ROOT, wMm, hMm, wMm / 25.4, hMm / 25.4)
            val title = "Sacred plate" + (if (spec.lineOnly) " (colouring page)" else "") + ", " + size
            val base = "Hyparxis-Plate-${stamp()}" + (if (spec.lineOnly) "-colouring" else "")
            val what = if (tiled) { val (f, n) = PlateExport.tiled(PlateExport.file(ctx, "$base-tiled-${spec.paper}.pdf"), spec, title, drawer())
                val saved = PlateExport.toDownloads(ctx, f, "application/pdf"); FigureTools.share(ctx, f, "application/pdf", "Sacred plate, tiled")
                "Tiled PDF: an assembly map and $n ${PlateTiles.paper(spec.paper).label} sheets, $size, 10 mm shared strips, crop marks. Print at 100%." + (saved?.let { " Saved to $it." } ?: "") }
            else { val f = PlateExport.whole(PlateExport.file(ctx, "$base.pdf"), spec, drawer())
                val saved = PlateExport.toDownloads(ctx, f, "application/pdf"); FigureTools.share(ctx, f, "application/pdf", "Sacred plate, true size")
                "PDF on one page of $size." + (saved?.let { " Saved to $it." } ?: "") }
            PlateRecents.push(ctx, c); what }.getOrElse { "The PDF could not be made: ${it.message ?: it.javaClass.simpleName}" } }
            recents = PlateRecents.list(ctx); busy = false } }

    fun setMoment(epoch: Long, toKamea: Boolean) {
        val i = PlateMoment.info(epoch)
        if (i == null) { status = "The app's engine could not compute the planetary hour for that moment (no sunrise at this latitude, or no place set)."; return }
        set(spec.copy(moment = epoch, planet = i.hour, centre = if (toKamea && spec.micro != "centre") "kamea" else spec.centre))
    }

    @Composable fun chips(options: List<Pair<String, String>>, sel: String, pick: (String) -> Unit) {
        Row(Modifier.horizontalScroll(rememberScrollState())) { options.forEach { (k, t) -> FilterChip(sel == k, { pick(k) }, { Text(t, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar("Sacred plate composer", "Geometry, planetary squares, psalm rings and micrography, saved as an image or a true-size PDF", Gold, onBack) }
        item {
            Canvas(Modifier.magnify("Your plate", "Composed plate").fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).aspectRatio(if (spec.portrait) 2f / 3f else 1f)) {
                drawIntoCanvas { PlateRenderer.draw(it.nativeCanvas, size.width, size.height, spec, rings, if (spec.centre == "kamea") kamea.first else null, extrasFor(micro)) }
            }
        }
        item { Section("What the plate holds", Gold) {
            val label = PlateSpec.ARMATURES.firstOrNull { it.first == spec.armature }?.second ?: spec.armature
            Text("Armature: $label, constructed exactly by the app.", fontSize = 13.sp, color = Ink)
            Text("Centre: " + when {
                spec.micro == "centre" && spec.centre != "kamea" -> "a disc of micrography (see below)."
                spec.centre == "kamea" -> kamea.second
                spec.centre == "medallion" -> "a rosette of compass circles, no letters."
                else -> "a black void." }, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 4.dp))
            spec.rings.forEachIndexed { i, r ->
                if (r.kind == "none") return@forEachIndexed
                val out = rings[i]; val t = texts[i]
                val head = "Ring ${i + 1}" + (if (i == 0) " (outermost)" else "") + ": "
                val body = when {
                    out == null -> "empty."
                    !out.ok -> out.note
                    r.kind == "cont" -> "continues the ring above: \"${out.text}\""
                    t != null -> "${t.label}. It reads: \"${out.text}\"" + (if (out.text != t.text) " (the rest continues on the next ring)" else "") + (if (out.note.isNotEmpty()) " ${out.note}" else "")
                    else -> out.note
                }
                Text(head + body, fontSize = 13.sp, color = if (out != null && !out.ok) Gold else Ink, modifier = Modifier.padding(top = 4.dp))
            }
            if (spec.rings.any { it.kind == "kjv" || it.kind == "he" } && Psalter.source.isNotBlank()) Text("Psalter: ${Psalter.source}", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
            if (rings.any { it != null && !it.ok && it.note.startsWith("Too long") }) Row(Modifier.padding(top = 4.dp)) {
                if (!spec.small) TextButton({ set(spec.copy(small = true)) }) { Text("Allow smaller letters") }
                val i = rings.indexOfFirst { it != null && !it.ok && it.note.startsWith("Too long") }
                if (i in 0..1) TextButton({ set(spec.copy(rings = spec.rings.mapIndexed { j, r -> if (j == i + 1) r.copy(kind = "cont") else r })) }) { Text("Continue on ring ${i + 2}") }
            }
            if (moment != null) Text(PlateMoment.assignment(spec.planet, moment), fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 6.dp))
        } }
        item { Section("Print size and legibility", Gold) {
            Text("Stated print width of the plate" + (if (spec.portrait) " (its height is 1.5 times that)" else ""), fontSize = 12.sp, color = Soft)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(widthText, { t -> widthText = t.filter { it.isDigit() || it == '.' }.take(6); widthText.toFloatOrNull()?.let { set(spec.copy(printW = PlateSpec.clampPrint(it, spec.printUnit))) } },
                    Modifier.width(120.dp), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                FilterChip(spec.printUnit == "in", { set(spec.copy(printUnit = "in", printW = PlateSpec.clampPrint((spec.printWidthMm / 25.4).toFloat(), "in"))) }, { Text("inches") }, Modifier.padding(2.dp))
                FilterChip(spec.printUnit == "cm", { set(spec.copy(printUnit = "cm", printW = PlateSpec.clampPrint((spec.printWidthMm / 10).toFloat(), "cm"))) }, { Text("cm") }, Modifier.padding(2.dp))
            }
            Text("Now %.1f %s = %.0f mm. Up to 108 inches.".format(java.util.Locale.ROOT, spec.printW, spec.printUnit, spec.printWidthMm), fontSize = 12.sp, color = Dim)
            guardItems.forEach { g -> val mm = capMm(g); val lv = PlateMicrography.Guard.level(mm)
                val px = PlateMicrography.Guard.capPx(g.size, if (big) 4096 else 2048, g.capRatio)
                Text("%s: capitals %.2f mm tall: %s%s · %.0f px in the %d px image".format(java.util.Locale.ROOT, g.label, mm, PlateMicrography.Guard.words(lv),
                    if (!g.blocks && lv != PlateMicrography.Guard.Level.PASS) " (numbers are shown for information; the rule is about lettering)" else "", px, if (big) 4096 else 2048),
                    fontSize = 12.sp, color = if (lv == PlateMicrography.Guard.Level.PASS) Ink else Gold, modifier = Modifier.padding(top = 2.dp)) }
            Text(PlateMicrography.Guard.RULE, fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
        } }
        item { Section("Micrography", Gold) {
            Text("A whole psalm, King James English in capitals, laid in tiny letters as whole words in reading order. Nothing is cut in the middle of a word; when the text does not fit, it stops and says where.", fontSize = 12.sp, color = Soft)
            Text("Region", fontSize = 12.sp, color = Soft); chips(PlateSpec.MICRO_REGIONS, spec.micro) { set(spec.copy(micro = it)) }
            if (spec.micro != "none") {
                Text("How the lines run", fontSize = 12.sp, color = Soft); chips(PlateSpec.MICRO_ALGOS, spec.microAlgo) { set(spec.copy(microAlgo = it)) }
                Text(when (spec.microAlgo) { "rings" -> "Concentric lines, outermost first, each read clockwise from the top (in the border: each side its own line, so no word turns a corner)."
                    "spiral" -> "One Archimedean spiral, read from the outside inward, clockwise."; "scan" -> "Level lines, top to bottom, left to right, each cut to the shape; the edge is left ragged and no letter is stretched."
                    else -> "Spokes clockwise from the top, each read outward from the middle." }, fontSize = 12.sp, color = Dim)
                Text("Psalm ${spec.microPsalm}" + (if (microVerses.isNotEmpty()) " · ${microVerses.size} verses, ${microWords.size} words" else " · not in the app's psalter"), fontSize = 12.sp, color = Soft)
                Row { TextButton({ set(spec.copy(microPsalm = (spec.microPsalm - 1).coerceAtLeast(1))) }) { Text("−") }
                    Slider(spec.microPsalm.toFloat(), { set(spec.copy(microPsalm = Math.round(it).coerceIn(1, 150))) }, valueRange = 1f..150f, modifier = Modifier.weight(1f))
                    TextButton({ set(spec.copy(microPsalm = (spec.microPsalm + 1).coerceAtMost(150))) }) { Text("+") } }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(spec.strict, { set(spec.copy(strict = it)) })
                    Text("  Keep every letter at 1.6 mm or more (the lab's pass line)", fontSize = 12.sp, color = Soft) }
                if (microNote.isNotBlank()) Text(microNote, fontSize = 12.sp, color = if (micro == null) Gold else Dim, modifier = Modifier.padding(top = 4.dp))
                when {
                    microState.first != microKey -> Text("Laying out the text…", fontSize = 12.sp, color = Dim)
                    micro != null -> { val f = micro.fill; val mm = PlateMicrography.Guard.capMm(f.size, spec.printWidthMm)
                        val head = "Placed ${f.placed.size} of ${f.total} words, capitals %.2f mm at the stated width.".format(java.util.Locale.ROOT, mm)
                        val tail = if (f.whole) " The whole psalm fitted." else {
                            val lastW = f.placed.lastOrNull()?.word
                            if (lastW == null) " Not one word fits here at a size the guard allows: make the plate larger or choose a bigger region."
                            else " The whole psalm did NOT fit: the text stops after \"${microWords[lastW].first}\" (verse ${microWords[lastW].second}); the remaining ${f.total - f.placed.size} words are not drawn. Make the plate larger, choose a shorter psalm or a bigger region."
                        }
                        Text(head + tail, fontSize = 13.sp, color = if (f.whole) Ink else Gold, modifier = Modifier.padding(top = 4.dp)) }
                }
            }
            Text(PlateMicrography.HEBREW_WITHHELD, fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
        } }
        item { Section("Seal on the square", Gold) {
            chips(PlateSpec.SEAL_MODES, spec.sealMode) { m -> set(spec.copy(sealMode = m, centre = if (m != "none" && spec.micro != "centre") "kamea" else spec.centre)) }
            if (spec.sealMode != "none" && spec.centre != "kamea") Text("The seal is drawn on the planetary square: choose that centre (the centre disc now holds micrography).", fontSize = 12.sp, color = Gold)
            if (spec.sealMode == "he") {
                val mine = PlateSeal.HELD.filter { it.planet == spec.planet }
                Text("Names of ${PlateMoment.of(spec.planet)} held by the app (${PlateSeal.SOURCE})", fontSize = 12.sp, color = Soft)
                chips(mine.map { it.key to "${it.hebrew} ${it.latin}" }, spec.sealKey) { set(spec.copy(sealKey = it)) }
                sealHeld?.let { Text("${it.latin}, ${it.role} of ${PlateMoment.of(it.planet)} (Agrippa, Three Books II.22). Spelling as in the app's record ${it.record}, Swart p. ${it.page}." +
                    (if (it.planet != spec.planet) " It belongs to ${it.planet}; it is traced here on the square of ${spec.planet}." else ""), fontSize = 12.sp, color = Dim) }
            }
            if (spec.sealMode == "latin") {
                OutlinedTextField(spec.sealLatin, { set(spec.copy(sealLatin = PlateSpec.cleanLatin(it))) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Name in Latin letters") })
                if (sealHebrew.isNotBlank()) Text("Hebrew: $sealHebrew. ${PlateSeal.LATIN_NOTE}", fontSize = 12.sp, color = Dim)
            }
            if (sealSteps.isNotEmpty()) {
                val n = kamea.first.size
                Text(PlateSeal.LABEL, fontSize = 13.sp, color = Gold, modifier = Modifier.padding(top = 6.dp))
                Text("Letter values: the app's gematria (standard values; a final form counts as its letter). " + PlateSeal.RULE + " The square of ${spec.planet} holds 1 to ${n * n}.", fontSize = 12.sp, color = Soft)
                sealSteps.forEachIndexed { i, st -> Text("${i + 1}. ${st.glyph} ${st.name}: ${st.value}" + (if (st.reduced != st.value) " → ${st.reduced}" else "") + " · " +
                    (st.cell?.let { "row ${it.first + 1}, column ${it.second + 1}" } ?: "no cell holds ${st.reduced}: left out of the line"), fontSize = 12.sp, color = if (st.cell == null) Gold else Ink) }
                if (PlateSeal.path(sealSteps).size < sealSteps.count { it.cell != null }) Text("Where two letters fall in the same cell one after the other, the line stays there (that cell is joined once).", fontSize = 12.sp, color = Dim)
                Text(PlateSeal.LEGEND, fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
                if (kamea.second.contains("could not be read")) Text("The square here is the app's constructed one, so the trace is on that arrangement.", fontSize = 12.sp, color = Gold)
            }
        } }
        item { Section("From this moment", Gold) {
            Text("Sets the plate from a planetary day and hour (the app's engine, at the place set in the app): the square and accent become the hour's planet, and the date, day ruler and hour ruler are printed in small capitals in the lower margin.", fontSize = 12.sp, color = Soft)
            Row { Button({ setMoment(System.currentTimeMillis() / 1000, true) }, Modifier.padding(2.dp)) { Text("From this moment") }
                if (spec.moment > 0) OutlinedButton({ set(spec.copy(moment = 0L)) }, Modifier.padding(2.dp)) { Text("Clear") } }
            if (spec.moment > 0) {
                moment?.let { i -> Text("${i.at.format(PlateMoment.CLOCK)} · day of ${PlateMoment.of(i.day)} · hour ${i.index} (${if (i.isDay) "day" else "night"}) of ${PlateMoment.of(i.hour)}, " +
                    "${i.hourStart.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH))} to ${i.hourEnd.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH))}", fontSize = 13.sp, color = Ink) }
                Text("Another moment", fontSize = 12.sp, color = Soft, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("−1 day" to -86400L, "−1 h" to -3600L, "−10 min" to -600L, "+10 min" to 600L, "+1 h" to 3600L, "+1 day" to 86400L).forEach { (t, d) ->
                        TextButton({ setMoment(spec.moment + d, false) }) { Text(t) } }
                    TextButton({ PlateMoment.nextHour(spec.moment)?.let { setMoment(it, false) } }) { Text("Next hour") }
                }
            }
        } }
        item { Section("Save", Gold) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(spec.lineOnly, { set(spec.copy(lineOnly = it)) })
                Text("  Colouring page: black line on white, no fills", fontSize = 12.sp, color = Soft) }
            Row { FilterChip(!big, { big = false }, { Text("2048 px") }, Modifier.padding(2.dp)); FilterChip(big, { big = true }, { Text("4096 px") }, Modifier.padding(2.dp)) }
            Row { Button({ save() }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text(if (busy) "Working…" else "Save to gallery") }
                OutlinedButton({ share() }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text("Share") } }
            Text("PDF, drawn by the same renderer at the stated print size (lines and letters stay sharp)", fontSize = 12.sp, color = Soft, modifier = Modifier.padding(top = 6.dp))
            Row { OutlinedButton({ pdf(false) }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text("True-size PDF") }
                OutlinedButton({ pdf(true) }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text("Tiled PDF") } }
            Row { PlateSpec.PAPERS.forEach { (k, t) -> FilterChip(spec.paper == k, { set(spec.copy(paper = k)) }, { Text(t) }, Modifier.padding(2.dp)) } }
            val (pw, ph) = PlateExport.plateMm(spec); val lay = remember(pw, ph, spec.paper) { PlateTiles.layout(pw, ph, PlateTiles.paper(spec.paper)) }
            Text("Tiled: ${lay.tiles.size} ${PlateTiles.paper(spec.paper).label} sheet" + (if (lay.tiles.size == 1) "" else "s") + " (${lay.rows} × ${lay.cols}, ${if (lay.landscape) "landscape" else "portrait"}), " +
                "each sharing a 10 mm strip with its neighbours, crop marks in a 12 mm margin, an assembly map first.", fontSize = 12.sp, color = Dim)
            refusal()?.let { Text(it, fontSize = 12.sp, color = Gold, modifier = Modifier.padding(top = 4.dp)) }
            if (status.isNotBlank()) Text(status, fontSize = 12.sp, color = Soft)
            if (recents.isNotEmpty()) {
                Text("Recent compositions", fontSize = 13.sp, color = Gold, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) { recents.forEachIndexed { i, rc -> val s = PlateSpec.decode(rc)
                    FilterChip(rc == code, { code = rc }, { Text("${i + 1}. " + (PlateSpec.ARMATURES.firstOrNull { it.first == s.armature }?.second ?: "") + " · ${s.planet}", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
            }
        } }
        item { Section("Shape", Gold) {
            Row { FilterChip(!spec.portrait, { set(spec.copy(portrait = false)) }, { Text("Square") }, Modifier.padding(2.dp)); FilterChip(spec.portrait, { set(spec.copy(portrait = true)) }, { Text("Portrait 2:3") }, Modifier.padding(2.dp)) }
            Text("Frame", fontSize = 12.sp, color = Soft); chips(PlateSpec.FRAMES, spec.frame) { set(spec.copy(frame = it)) }
            Text("Armature", fontSize = 12.sp, color = Soft); chips(PlateSpec.ARMATURES, spec.armature) { set(spec.copy(armature = it)) }
            Text("Centre", fontSize = 12.sp, color = Soft); chips(PlateSpec.CENTRES, spec.centre) { set(spec.copy(centre = it)) }
            Text("Planet (square and accent colour)", fontSize = 12.sp, color = Soft); chips(PlateSpec.PLANETS.map { it to "${GLYPH[it] ?: ""} $it" }, spec.planet) { set(spec.copy(planet = it)) }
            Text("Colourway", fontSize = 12.sp, color = Soft); chips(PlateSpec.COLOURS, spec.colour) { set(spec.copy(colour = it)) }
            Text("Stroke weight ${"%.1f".format(spec.stroke)}", fontSize = 12.sp, color = Soft)
            Slider(spec.stroke, { set(spec.copy(stroke = (Math.round(it * 10) / 10f))) }, valueRange = 0.4f..3f)
            Text("Density: ${spec.density} bands of rules and beads", fontSize = 12.sp, color = Soft)
            Slider(spec.density.toFloat(), { set(spec.copy(density = Math.round(it))) }, valueRange = 0f..6f, steps = 5)
        } }
        items(3) { i -> val r = spec.rings[i]
            Section("Inscription ring ${i + 1}" + (if (i == 0) " (outermost)" else ""), Gold) {
                val kinds = PlateSpec.RING_KINDS.filter { (k, _) -> (k != "he" || hasHebrew) && (k != "cont" || i > 0) && ((k != "kjv" && k != "he") || psalms.isNotEmpty()) }
                chips(kinds, r.kind) { k -> set(spec.copy(rings = spec.rings.mapIndexed { j, x -> if (j == i) x.copy(kind = k) else x })) }
                if (r.kind == "kjv" || r.kind == "he") {
                    val p = psalms.getOrNull(r.psalm - 1); val count = (if (r.kind == "he") p?.he?.size else p?.kjv?.size) ?: 1
                    fun upd(ps: Int, v: Int) = set(spec.copy(rings = spec.rings.mapIndexed { j, x -> if (j == i) x.copy(psalm = ps, verse = v) else x }))
                    Text("Psalm ${r.psalm}", fontSize = 12.sp, color = Soft)
                    Row { TextButton({ upd((r.psalm - 1).coerceAtLeast(1), 1) }) { Text("−") }
                        Slider(r.psalm.toFloat(), { upd(Math.round(it).coerceIn(1, 150), 1) }, valueRange = 1f..150f, modifier = Modifier.weight(1f))
                        TextButton({ upd((r.psalm + 1).coerceAtMost(150), 1) }) { Text("+") } }
                    Text("Verse ${r.verse.coerceAtMost(count)} of $count", fontSize = 12.sp, color = Soft)
                    Row { TextButton({ upd(r.psalm, (r.verse - 1).coerceAtLeast(1)) }) { Text("−") }
                        if (count > 1) Slider(r.verse.coerceAtMost(count).toFloat(), { upd(r.psalm, Math.round(it).coerceIn(1, count)) }, valueRange = 1f..count.toFloat(), modifier = Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                        TextButton({ upd(r.psalm, (r.verse + 1).coerceAtMost(count)) }) { Text("+") } }
                }
            }
        }
        item { Section("Transcript: exactly what is drawn, and where", Gold) {
            var any = false
            rings.forEachIndexed { i, r -> if (r != null && r.ok && r.text.isNotEmpty()) { any = true
                Text("Ring ${i + 1}: \"${r.text}\" (${texts[i]?.label ?: "continued from the ring above"}; ${Psalter.source})", fontSize = 12.sp, color = Ink, modifier = Modifier.padding(top = 2.dp)) } }
            micro?.let { m -> any = true
                val lines = PlateMicrography.transcript(m.fill, m.words)
                Text("Micrography, Psalm ${spec.microPsalm}, King James Version in capitals (${Psalter.source}): ${m.fill.placed.size} of ${m.fill.total} words, " +
                    (if (m.fill.whole) "the whole psalm" else "stopping after word ${m.fill.placed.size}; the rest is not drawn") + ".", fontSize = 12.sp, color = Ink, modifier = Modifier.padding(top = 6.dp))
                (if (showAllLines) lines else lines.take(12)).forEach { l -> Text("${l.label} (words ${l.first}–${l.last}): ${l.text}", fontSize = 11.sp, color = Soft) }
                if (lines.size > 12) TextButton({ showAllLines = !showAllLines }) { Text(if (showAllLines) "Show fewer lines" else "Show all ${lines.size} lines") }
            }
            if (trace.isNotEmpty()) { any = true
                Text("Seal on the square of ${spec.planet}: $sealHebrew" + (sealHeld?.let { " (${it.latin}; record ${it.record}, Swart p. ${it.page})" } ?: " (from your Latin letters, approximate spelling)") +
                    ". ${PlateSeal.LABEL}", fontSize = 12.sp, color = Ink, modifier = Modifier.padding(top = 6.dp)) }
            if (caption.isNotBlank()) { any = true; Text("Lower margin: ${caption.uppercase(java.util.Locale.ROOT)} (from the app's planetary-hour engine)", fontSize = 12.sp, color = Ink, modifier = Modifier.padding(top = 6.dp)) }
            if (spec.centre == "kamea") { any = true; Text("Centre: the numbers of the square (${kamea.second.substringBefore(". Checked")}).", fontSize = 12.sp, color = Ink, modifier = Modifier.padding(top = 6.dp)) }
            if (!any) Text("No text on the plate.", fontSize = 12.sp, color = Dim)
        } }
        item { Text("Geometry is drawn exactly by the app. Texts are from the sources named. No decorative lettering is ever invented.", fontSize = 12.sp, color = Dim,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) }
        item { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
