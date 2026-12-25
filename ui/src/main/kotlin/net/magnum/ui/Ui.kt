package net.magnum.ui

import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.saveable.rememberSaveable
import net.magnum.core.Settings

import net.magnum.core.PracticeLog
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import org.json.JSONArray

/** Planetary colours (Golden Dawn King-scale inspired) used as day accents. */
val PLANET_COLOR = mapOf(
    "Saturn" to Color(0xFF5B4B8A), "Jupiter" to Color(0xFF3F6FD8), "Mars" to Color(0xFFD84343), "Sun" to Color(0xFFF2B636),
    "Venus" to Color(0xFF3FBF7F), "Mercury" to Color(0xFFF08A24), "Moon" to Color(0xFFB8C7E0))
val GLYPH = mapOf("Saturn" to "♄", "Jupiter" to "♃", "Mars" to "♂", "Sun" to "☉", "Venus" to "♀", "Mercury" to "☿", "Moon" to "☽")
/** The chosen theme pack's base colours (core ThemePacks). Held in Compose state, so every screen redraws when the pack changes. */
object ThemeState {
    private val key = mutableStateOf(net.magnum.core.Settings.pack)
    /** The current planetary hour's ruler (set by the cosmos clock), for "headings take the hour's colour". */
    val hour = mutableStateOf<String?>(null)
    val pack: ThemePacks.Pack get() = SacredThemes.byKey(key.value) ?: ThemePacks.byKey(key.value)   // the four ARS SACRA themes live in ui (SacredThemes.kt)
    @Volatile private var nightCache: Pair<java.time.LocalDate, Pair<java.time.ZonedDateTime, java.time.ZonedDateTime>>? = null
    /** True during the night planetary hours (sunset to sunrise) at the chosen place. */
    fun isNight(now: java.time.ZonedDateTime = java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone)): Boolean = runCatching {
        val d = now.toLocalDate(); val c = nightCache?.takeIf { it.first == d }?.second ?: net.magnum.core.AstroEngine().let { e -> e.sunEvent(d, true) to e.sunEvent(d, false) }.also { nightCache = d to it }
        now.isBefore(c.first) || !now.isBefore(c.second) }.getOrDefault(false)
    /** Call after settings are loaded or a pack is chosen. Night colours apply during the night hours when chosen (owner choice C3). */
    fun sync() { val s = net.magnum.core.Settings; val want = if (s.nightPack.isNotBlank() && isNight()) s.nightPack else s.pack; if (key.value != want) key.value = want }
}
/** Headings and highlights. */
val Gold: Color get() = ThemeState.hour.value?.takeIf { net.magnum.core.Settings.accentHour }?.let { PLANET_COLOR[it]?.legibleOnPanel() } ?: ThemeState.pack.gold.c()
/** Secondary text. */
val Dim: Color get() = ThemeState.pack.dim.c()
/** Text ink on glass: explicit, because a glass Card has no scheme colour to derive content colour from (that made values near-black). */
val Ink: Color get() = ThemeState.pack.ink.c()
/** Secondary text that follows the theme (was a fixed lilac in 7 places, which vanished on the light parchment themes). */
val Soft: Color get() = Ink.copy(alpha = 0.78f)
/** Warnings and cautions: one red for the whole app (was 6 different reds). */
val Warn: Color get() = if (LightPage) Color(0xFF9B2C1F) else Color(0xFFE57373)   // a darker red on the light parchment page (7:1 on ivory)
val Night: Color get() = ThemeState.pack.night.c()
val Panel: Color get() = ThemeState.pack.panel.c()
/** Raised surfaces: chips, fields, dialogs. */
val Raised: Color get() = ThemeState.pack.raised.c()

/** Open Font License typefaces bundled with the apps: Cinzel for titles, EB Garamond as an optional body face. */
val BookFont = FontFamily(androidx.compose.ui.text.font.Font(R.font.ebgaramond))

/** Words on a filled button: near-black or near-white, whichever reads better on [c]. (Material's own default was a dark violet, unreadable on a red accent.) */
fun onColour(c: Color): Color {
    val dark = Color(0xFF120E08); val light = Color(0xFFFFFBF2); val l = luminanceOf(c)
    val onDark = (l + 0.05f) / (luminanceOf(dark) + 0.05f); val onLight = (luminanceOf(light) + 0.05f) / (l + 0.05f)
    return if (onDark >= onLight) dark else light
}
private fun linearPart(v: Float): Float = if (v <= 0.03928f) v / 12.92f else Math.pow((v + 0.055) / 1.055, 2.4).toFloat()
private fun luminanceOf(x: Color): Float = 0.2126f * linearPart(x.red) + 0.7152f * linearPart(x.green) + 0.0722f * linearPart(x.blue)

@Composable
fun MagnumTheme(accent: Color = Gold, artArea: String? = null, content: @Composable () -> Unit) {
    val body = if (net.magnum.core.Settings.font == "garamond") BookFont else bodyFamily(net.magnum.core.Settings.font) ?: FontFamily.Default
    val base = androidx.compose.material3.Typography()
    val typo = if (body == FontFamily.Default) base else base.copy(
        bodyLarge = base.bodyLarge.copy(fontFamily = body), bodyMedium = base.bodyMedium.copy(fontFamily = body), bodySmall = base.bodySmall.copy(fontFamily = body),
        labelLarge = base.labelLarge.copy(fontFamily = body), titleMedium = base.titleMedium.copy(fontFamily = body))
    val cos = rememberCosmos()
    ThemeState.sync()
    val scheme = if (LightPage) lightColorScheme(primary = accent, secondary = Gold, background = if (cos.on) Color.Transparent else Night, surface = Panel,
        onBackground = Ink, onSurface = Ink, surfaceVariant = Raised, onSurfaceVariant = Dim)
        else darkColorScheme(primary = accent, secondary = Gold, background = if (cos.on) Color.Transparent else Night, surface = Panel,
        onBackground = Ink, onSurface = Ink, surfaceVariant = Raised, onSurfaceVariant = Dim)
    val field = backgroundField()
    MaterialTheme(colorScheme = scheme.copy(onPrimary = onColour(scheme.primary), onSecondary = onColour(scheme.secondary)), typography = typo) {
        val dens = androidx.compose.ui.platform.LocalDensity.current
        CompositionLocalProvider(LocalCosmos provides cos, androidx.compose.material3.LocalContentColor provides Ink,
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dens.density, dens.fontScale / net.magnum.core.Settings.contextTextScale * net.magnum.core.Settings.textScale)) {
            // art skin (ArtSkin.kt): with [artArea] given and an art backdrop for it, the museum or painted backdrop replaces the star field
            val within = LocalArtBackdrop.current   // a part of the app shown inside a tab that already stands in its temple hall: let the hall show through
            val art = !within && artArea != null && artSkinOn() && ArtSkin.backdropFor(artArea) != null
            Box(Modifier.fillMaxSize().then(if (within) Modifier else Modifier.background(Night))) {
                if (within) Unit else if (art) AreaBackdrop(artArea!!)
                else when (field) { "plain" -> Unit; "lattice", "guilloche" -> BackgroundField(field); else -> CosmicBackdrop(cos) }   // Settings -> Look and feel -> Background
                if (art) CompositionLocalProvider(LocalArtBackdrop provides true, LocalArtArea provides artArea!!) { content() } else content() }
        }
    }
}

@Composable
fun Section(title: String, accent: Color = Gold, modifier: Modifier = Modifier, titleColor: Color = accent, content: @Composable ColumnScope.() -> Unit) {
    val cos = LocalCosmos.current
    val shape = RoundedCornerShape(if (Settings.ornament == "deco" || Settings.ornament == "hud") 6.dp else 18.dp)
    val m = Settings.material
    val edge = if (cos.on) cos.glass.edge.map { it.c() } else emptyList()
    // ornament kit: corner pieces (or a framed plate for full texts) when decorative touches are on and no card decoration is chosen
    val deco = decorOn() && Settings.ornament == "none"; val corners = LocalCornerStyle.current; val plate = LocalPlate.current
    val level = ornamentDensity(); val way = currentColourway()
    val temple = deco && plate && level == OrnamentDensity.MAXIMAL     // Maximal: a full text stands in a miniature temple (aedicule)
    // art skin (ArtSkin.kt): a gilded nine-slice frame round the card at Rich and Maximal (or as "Frames" says), heavier with a dark centre for text plates;
    // it replaces the drawn corners and plate frame only when its image is there, so a missing asset leaves the card as before
    val artPlate = plate || LocalArtPlate.current
    val artOn = artFramesOn() && (Settings.ornament == "none" || ArtSkin.frames == "always")
    val artBorder = if (artPlate) 24.dp else 15.dp
    val artMod = if (artOn) Modifier.artFrame(null, artBorder, darkCentre = artPlate) else Modifier
    val framed = artMod != Modifier
    val decoMod = if (!deco || framed) Modifier else if (temple) Modifier.aediculeFrame(accent, 18.dp, way) else if (plate) Modifier.plateFrame(accent, 18.dp, level, way)
        else if (corners != null) Modifier.cornerPieces(corners, accent, 18.dp, level = level, colourway = way) else Modifier
    val pad = if (framed) androidx.compose.foundation.layout.PaddingValues(artFramePadding(artBorder)) else if (temple) AediculePadding else androidx.compose.foundation.layout.PaddingValues(16.dp)
    // second painted set: at Rich and Maximal the heading sits on the painted lapis ribbon (the same words, in the ink the generator checked)
    // and the card takes a faint lapis texture; both only when their pieces are in this build
    val ribbon = artSkinOn() && decorOn() && level >= OrnamentDensity.RICH && ArtSkin.piece("ribbon_lapis") != null
    val texture = if (ribbon) Modifier.artTexture("tex_lapis", shape) else Modifier
    Card(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).then(artMod).materialBorder(m, edge, shape, accent), shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = Ink)) {
        Column(Modifier.fillMaxWidth().background(materialFill(m, if (cos.on) cos.glass.tint.c() else null, cos.on), shape).then(texture).ornament(Settings.ornament, accent).then(decoMod).padding(pad)) {
            val headStone = if (ribbon) RealStone.of("Moon") else null
            if (headStone != null) Box(Modifier.padding(bottom = 4.dp).fillMaxWidth().heightIn(min = 38.dp).slab(headStone, .30f, true).padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                var fit by remember(title) { mutableFloatStateOf(14f) }   // a carved lapis slab; the words on one line, made smaller until they fit
                Text(title.uppercase(), color = Color(0xFFFFEFC2), fontSize = fit.sp, fontFamily = TitleFont, letterSpacing = (fit / 6.5f).sp, maxLines = if (fit > 8f) 1 else 2, softWrap = fit <= 8f, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 4f)), onTextLayout = { if (it.hasVisualOverflow && fit > 8f) fit *= .92f }) }
            else if (ribbon) ArtBanner("ribbon_lapis", Modifier.padding(bottom = 2.dp), 38.dp) {
                var fit by remember(title) { mutableFloatStateOf(13f) }   // one line on the ribbon, made smaller until it fits
                Text(title.uppercase(), color = artBannerInk("ribbon_lapis") ?: titleColor, fontSize = fit.sp, fontFamily = TitleFont, letterSpacing = (fit / 6.5f).sp, maxLines = if (fit > 7f) 1 else 2, softWrap = fit <= 7f, onTextLayout = { if (it.hasVisualOverflow && fit > 7f) fit *= .9f }) }
            else {
            Text(title.uppercase(), color = titleColor, fontSize = 13.sp, fontFamily = TitleFont, letterSpacing = 2.sp,
                modifier = if (Settings.ornament == "grimoire") Modifier.padding(start = 10.dp) else Modifier)
            Flourish(titleColor, Modifier.padding(top = 3.dp).fillMaxWidth(0.6f), centered = false) }
            Spacer(Modifier.height(8.dp)); CompositionLocalProvider(LocalPlate provides false, LocalArtPlate provides false) { content() }
        }
    }
}

@Composable fun KV(k: String, v: String) {
    if (v.isBlank()) return
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(k, Modifier.width(118.dp), color = Soft, fontSize = 13.sp)
        Text(v, color = Ink, fontSize = 14.sp)
    }
}

/** An engraved rule: a line that fades away from a small lozenge with a dot at its heart and a bead to either side.
 *  Centred it closes a title bar; left-aligned it underlines a panel heading. Drawn, so it follows every theme's accent. */
@Composable
fun Flourish(accent: Color, modifier: Modifier = Modifier, centered: Boolean = true) {
    androidx.compose.foundation.Canvas(modifier.height(9.dp)) {
        val y = size.height / 2; val d = 3.5.dp.toPx(); val cx = if (centered) size.width / 2 else d + 1f
        val strong = accent.copy(alpha = 0.85f); val gap = d * 2.4f
        if (centered && cx - gap > 0f) drawLine(Brush.horizontalGradient(listOf(Color.Transparent, strong), 0f, cx - gap), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(cx - gap, y), 1.2f)
        if (size.width > cx + gap) drawLine(Brush.horizontalGradient(listOf(strong, Color.Transparent), cx + gap, size.width), androidx.compose.ui.geometry.Offset(cx + gap, y), androidx.compose.ui.geometry.Offset(size.width, y), 1.2f)
        val p = androidx.compose.ui.graphics.Path(); p.moveTo(cx, y - d); p.lineTo(cx + d, y); p.lineTo(cx, y + d); p.lineTo(cx - d, y); p.close()
        drawPath(p, strong, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f)); drawCircle(strong, 1.1.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, y))
        drawCircle(strong, 1.dp.toPx(), androidx.compose.ui.geometry.Offset(cx + d * 1.7f, y)); if (centered) drawCircle(strong, 1.dp.toPx(), androidx.compose.ui.geometry.Offset(cx - d * 1.7f, y))
    }
}

@Composable
fun TopBar(title: String, subtitle: String? = null, accent: Color = Gold, onBack: (() -> Unit)? = null) {
    // art skin: the area's header band (an illumination border, tile panel or frieze, darkened for 7:1) lies behind the bar
    val bandOn = artSkinOn() && ArtSkin.band(LocalArtArea.current) != null
    LaunchedEffect(title) { HeaderScroll.offset.floatValue = 0f }   /* a new page starts with its bar in view */
    val slide = if (HeaderScroll.on.value) HeaderScroll.offset.floatValue else 0f
    Box(Modifier.fillMaxWidth().clipToBounds().layout { m, c -> val pl = m.measure(c); HeaderScroll.height = pl.height.toFloat()
        val h = (pl.height + slide).toInt().coerceIn(0, pl.height); layout(pl.width, h) { pl.place(0, h - pl.height) } }) {
    if (bandOn) { val bandArea = LocalArtArea.current; ArtHeaderBand(bandArea, Modifier.matchParentSize().tapToSee("See the painting behind this hall") { SacredView.showBackdrop(bandArea) }) }
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(accent.copy(alpha = if (bandOn) .12f else .25f), if (LocalCosmos.current.on || bandOn || LocalArtBackdrop.current) Color.Transparent else Night)))) {
        val scene = SceneHeader()
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = if (scene) 4.dp else 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            run { val sealCtx = androidx.compose.ui.platform.LocalContext.current; val sid = Seal.chosen.value   /* the owner's chosen seal, worn in the title bar */
                if (sid.isNotBlank() && !ReadingMode.on.value) { val sb = androidx.compose.runtime.remember(sid, Packs.generation.intValue) { Seal.bitmap(sealCtx, sid, true) }
                    if (sb != null) androidx.compose.foundation.Image(sb.asImageBitmap(), "Your seal", Modifier.padding(end = 10.dp).size(38.dp)) } }
            Column(Modifier.weight(1f)) {
                // the title in the painted illuminated capitals when it is all letters (the plain title stays, hidden, for search, tests and TalkBack)
                val painted = illuminatedTitleOn(title)
                var titleSize by androidx.compose.runtime.remember(title, androidx.compose.ui.platform.LocalDensity.current.fontScale) { androidx.compose.runtime.mutableFloatStateOf(22f) }
                Box { Text(title, Modifier.hiddenIf(painted), color = Ink, fontSize = titleSize.sp, fontFamily = TitleFont, letterSpacing = 0.5.sp,   // never broken inside a word: set smaller instead
                        onTextLayout = { r -> if (titleSize > 13f && (0 until r.lineCount - 1).any { l -> val e = r.getLineEnd(l); e in 1 until title.length && !title[e - 1].isWhitespace() && title[e - 1] != '-' && !title[e].isWhitespace() }) titleSize -= 1f })
                    if (painted) IlluminatedTitle(title, 30.dp, Modifier.fillMaxWidth(), semantic = false) }
                if (subtitle != null) Text(subtitle, color = Soft, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {   // picture above, the two small buttons under it: the title keeps the width of the bar
                if (!scene && !ToolHeaderPicture(60.dp, Modifier.padding(start = 6.dp)) && decorOn()) MomentEmblem(accent, Modifier.padding(start = 6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
            // reading mode: one tap for a plain, larger page; again to bring the ornament back
            run { val rctx = LocalContext.current; val reading = ReadingMode.on.value
                Text("Aa", Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable(onClickLabel = if (reading) "Leave reading mode" else "Reading mode: a plain page with larger type") { ReadingMode.set(rctx, !reading) }
                    .semantics { this[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription] = listOf(if (reading) "Leave reading mode" else "Reading mode") }.padding(horizontal = 8.dp, vertical = 6.dp), color = if (reading) accent else Soft, fontSize = 15.sp) }
            // ask about the screen as it stands: the suite photographs it and opens the reader
            if (AskDesk.open.value == null) Text("✦", Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable(onClickLabel = "Ask about this screen") { AskDesk.capture.value = listOfNotNull(title, subtitle).joinToString(": ") }.semantics { this[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription] = listOf("Ask about this screen") }.padding(horizontal = 12.dp, vertical = 8.dp), color = accent, fontSize = 20.sp)
                } }
        }
        // at Rich and Maximal with the skin: the area's painted divider bar in place of the drawn flourish
        val paintedRule = decorOn() && ornamentDensity() >= OrnamentDensity.RICH && PaintedDivider(LocalArtArea.current, Modifier.padding(horizontal = 28.dp), 20.dp)
        if (!paintedRule) { if (decorOn() && ornamentDensity() != OrnamentDensity.MINIMAL) SectionFlourish(accent, Modifier.fillMaxWidth().padding(horizontal = 28.dp)) else Flourish(accent, Modifier.fillMaxWidth().padding(horizontal = 28.dp)) }
        Spacer(Modifier.height(6.dp))
    }
    }
}

/** The moment emblem: with the art skin, the painted medallion of the day's planet with the drawn emblem (day beads, Moon at its phase) over it; else the drawn emblem. */
@Composable
fun MomentEmblem(accent: Color = Gold, modifier: Modifier = Modifier) {
    val day = LocalCosmos.current.day
    if (!hasMedallion(day)) { SeasonEmblem(accent, 26.dp, modifier); return }
    Box(modifier.size(34.dp), contentAlignment = Alignment.Center) {
        Medallion(day, 34.dp)
        Box(Modifier.size(24.dp).background(StyleBible.VoidBlack.copy(alpha = 0.55f), androidx.compose.foundation.shape.CircleShape))
        SeasonEmblem(accent, 22.dp)
    }
}

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }

/** The ritual library. Since RITUAL-NAV-001 this is the category browser (RitualBrowser.kt); the name is kept for its callers. */
@Composable
fun RitualList(core: CoreDb, onOpen: (String) -> Unit) = RitualBrowser(core, Gold, onOpen)

/** Ritual detail with a step-by-step guided mode. */
@Composable
fun RitualDetail(core: CoreDb, id: String, onBack: () -> Unit, onOpen: ((String) -> Unit)? = null) {
    val r = remember(id) { core.ritual(id) } ?: return
    val versions = remember(id) { if (r.record == null) core.ritualVersions(id) else emptyList() }
    val parents = remember(id) { core.ritualParents(id) }
    val siblings = remember(id) { (parents.flatMap { p -> core.ritualVersions(p.id) } + if (r.record != null) core.ritualVersions(id) else emptyList()).filter { it.first.id != id }.distinctBy { it.first.id } }
    var pick by androidx.compose.runtime.saveable.rememberSaveable(id) { mutableIntStateOf(0) }   // the version chosen survives leaving the page
    val shown = if (r.record != null) r else versions.getOrNull(pick)?.first
    val rec = shown?.record
    val src = remember(shown?.id ?: id) { core.ritualSources(shown?.id ?: id) }
    val steps = rec?.optJSONArray("steps").strings()
    var playing by rememberSaveable(shown?.id) { mutableStateOf(false) }
    // illuminated reader (21 Dec 2026): the rite's own planet when its name or timing names one, else the day's planet; and the Moon now
    val illum = illuminatedOn(); val cz = LocalCosmos.current
    val story = remember(shown?.id ?: id, cz.day, cz.moonWaxing, cz.moonLit > 0.97f) {
        val own = StoryKeys.planet(listOf(r.name, r.timing, rec?.optString("timing") ?: "").joinToString(" "), "the rite's planet")
        listOf(own ?: StoryKey(StoryKind.PLANET, cz.day, "planet of the day")) + StoryKeys.moment(cz).drop(1) }
    Column(Modifier.fillMaxSize().background(Base).then(readingGround())) {
        TopBar(r.name, "${r.id} · ${r.family} · ${r.layer}", onBack = onBack)
        src.firstOrNull()?.let { Box(Modifier.padding(horizontal = 12.dp)) { SourceBadge(it.title.take(90) + (it.author?.takeIf { a -> a.isNotBlank() }?.let { a -> " ($a)" } ?: ""), it.pages.take(3).joinToString(", "), if (src.size > 1) "first of ${src.size} sources" else "", Gold) } }
        if (playing && steps.isNotEmpty()) RitualPlayer(shown?.name ?: r.name, shown?.id ?: r.id, steps.map { it.toString() }, Gold) { playing = false }
        Column(Modifier.verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(bottom = 32.dp)) {
            if (versions.isNotEmpty()) Section("Full versions in your books (${versions.size})") {
                Text("This entry is a heading in the catalogue; these are the rite as your books give it. Different books are different versions: they are kept separate, not merged.", fontSize = 12.sp, color = Dim)
                androidx.compose.foundation.lazy.LazyRow { items(versions.size) { i -> FilterChip(pick == i, { pick = i }, { Text(versions[i].first.name.take(38), fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
                versions.getOrNull(pick)?.let { (v, note) ->
                    Text(v.name, fontWeight = FontWeight.Bold, color = Gold)
                    if (note.isNotBlank()) Text(note, fontSize = 12.sp)
                    Text("${v.id} · ${v.textStatus}", fontSize = 12.sp, color = Dim)
                }
            }
            if (siblings.isNotEmpty() || parents.isNotEmpty()) Section("Other versions of this rite") {
                parents.forEach { p -> Text("Catalogue heading: ${p.name}", fontSize = 12.sp, color = Dim) }
                siblings.forEach { (v, note) ->
                    if (onOpen != null) TextButton(onClick = { onOpen(v.id) }) { Text("${v.name}${if (note.isNotBlank()) " — $note" else ""}", fontSize = 13.sp) }
                    else Text("• ${v.name}", fontSize = 13.sp)
                }
            }
            PentagramSection(shown?.name ?: r.name)
            HexagramSection(shown?.name ?: r.name)
            rec?.optString("safety")?.takeIf { it.isNotBlank() }?.let { sf -> Box(Modifier.padding(12.dp).fillMaxWidth().background(Warn.copy(alpha = 0.14f), RoundedCornerShape(10.dp)).padding(12.dp)) { Column {
                Text("⚠ Read before you begin", color = Warn, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(sf, fontSize = 14.sp, lineHeight = 20.sp)
                rec.optString("alternatives").takeIf { it.isNotBlank() }?.let { Text("Safer substitutes: $it", Modifier.padding(top = 6.dp), fontSize = 14.sp) } } } }
            if (steps.isNotEmpty()) Button(onClick = { playing = true }, Modifier.padding(12.dp).fillMaxWidth()) { Text("Begin: ritual player (${steps.size} steps)") }
            val scenes = remember(shown?.id ?: id) { visionsFor(shown?.name ?: r.name, steps.joinToString(" ")) }
            if (scenes.isNotEmpty()) Section("See it: what to visualise") { var k by remember(shown?.id ?: id) { mutableIntStateOf(0) }
                if (scenes.size > 1) Row { scenes.forEachIndexed { i, sc -> FilterChip(k == i, { k = i }, { Text(sc.title.substringBefore(" (").take(28), fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
                VisionPlayer(scenes[k.coerceIn(0, scenes.size - 1)]) }
            val poseKeys = remember(shown?.id ?: id) { val t = steps.joinToString(" ").lowercase()
                listOf("enterer" to "enterer", "horus" to "enterer", "silence" to "silence", "harpocrates" to "silence", "osiris slain" to "cross", "isis mourning" to "l", "osiris mourning" to "l",
                    "apophis" to "v", "typhon" to "v", "osiris risen" to "x", "arms extended" to "cross", "arms outstretched" to "cross").filter { t.contains(it.first) }.map { it.second }.distinct() }
            if (poseKeys.isNotEmpty()) Section("The signs and postures in this rite") { androidx.compose.foundation.lazy.LazyRow { items(poseKeys.size) { i -> PoseCard(poseKeys[i]) } } }
            // 0.40 timing advisor for this rite: now, and its best hours this week
            run { val tl = rec?.optString("timing")?.ifBlank { null } ?: r.timing; val obj = rec?.optString("objective") ?: ""
                val now by produceState<Pair<net.magnum.core.RitualTiming.Score, List<Pair<net.magnum.core.PlanetaryHour, net.magnum.core.RitualTiming.Score>>>?>(null, r.id) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { val eng = net.magnum.core.AstroEngine(); val t = java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone)
                        net.magnum.core.RitualTiming.score(r.name, r.family, tl, obj, net.magnum.core.RitualTiming.skyAt(eng, t)) to net.magnum.core.RitualTiming.bestHours(eng, t, 7, r.name, r.family, tl, obj) }.getOrNull() } }
                now?.let { (sc, best) -> Folio("Timing now: ${sc.label} (${sc.total})", Gold, key = "timing-${r.id}", summary = (sc.planet?.let { "$it rite · " } ?: "") + sc.reasons.filter { it.good == true }.take(2).joinToString(" · ") { it.text }) {
                    sc.reasons.forEach { rr -> Text((when (rr.good) { true -> "✓ "; false -> "✗ "; null -> "· " }) + rr.text, fontSize = 13.sp, color = when (rr.good) { true -> Ink; false -> Warn; null -> Soft }) }
                    if (best.isNotEmpty()) { Text("Best hours in the next 7 days", color = Gold, fontSize = 13.sp, fontFamily = TitleFont, modifier = Modifier.padding(top = 8.dp))
                        best.forEach { (h, s2) -> KV(h.start.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM h:mm a")), "hour of ${h.ruler} · ${s2.label} (${s2.total})") } }
                    Text("The app's weighting of the planetary hour and day, the rite's own timing line, the Moon (phase, sign, void) and transits to your chart; every reason is listed.", fontSize = 12.sp, color = Dim)
                } }
                // 13 Dec 2026: better suited now: rites of the same family or intent that score higher at this moment
                val altCtx = LocalContext.current
                val alts by produceState<List<Pair<net.magnum.core.Ritual, net.magnum.core.RitualTiming.Score>>>(emptyList(), r.id, now) {
                    val mine = now?.first ?: return@produceState
                    if (mine.total >= 75) return@produceState
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching {
                        val sky = net.magnum.core.RitualTiming.skyAt(net.magnum.core.AstroEngine(), java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone))
                        val myIntent = net.magnum.core.RitualTiming.intentOf(r.name, r.family, obj)
                        net.magnum.core.CoreDb.get(altCtx).rituals().asSequence().filter { it.id != r.id && (it.family == r.family ||
                            (myIntent != net.magnum.core.RitualTiming.Intent.NEUTRAL && net.magnum.core.RitualTiming.intentOf(it.name, it.family, it.record?.optString("objective") ?: "") == myIntent)) }
                            .map { it to net.magnum.core.RitualTiming.score(it.name, it.family, it.record?.optString("timing")?.ifBlank { null } ?: it.timing, it.record?.optString("objective") ?: "", sky) }
                            .filter { it.second.total >= mine.total + 10 }.sortedByDescending { it.second.total }.take(5).toList() }.getOrDefault(emptyList()) } }
                if (alts.isNotEmpty()) Folio("Better suited right now", Gold, key = "alts-${r.id}", summary = alts.take(2).joinToString(" · ") { "${it.first.name.take(40)} (${it.second.total})" }) {
                    Text("Rites of the same family or aim that the sky favours more at this moment:", fontSize = 12.sp, color = Dim)
                    alts.forEach { (a2, s2) -> if (onOpen != null) TextButton({ onOpen(a2.id) }) { Text("${a2.name} · ${s2.label} (${s2.total})" + (s2.reasons.firstOrNull { it.good == true }?.let { " · ${it.text}" } ?: ""), fontSize = 13.sp) }
                        else Text("• ${a2.name} · ${s2.label} (${s2.total})", fontSize = 13.sp) } } }
            if (rec != null) run { val dims = remember(r.id) { net.magnum.core.RitualCompleteness.check(rec) }; val sc = net.magnum.core.RitualCompleteness.score(dims)
                Folio("Completeness of this record: $sc%", if (sc >= 85) Gold else Warn, key = "complete-${r.id}", summary = dims.filter { it.level == net.magnum.core.RitualCompleteness.Level.MISSING }.joinToString(" · ") { "missing: ${it.name.lowercase()}" }.ifBlank { "nothing missing" }) {
                    dims.forEach { d -> Text("${d.level.mark} ${d.name}" + (if (d.note.isNotBlank()) " · ${d.note}" else ""), fontSize = 13.sp, color = when (d.level) { net.magnum.core.RitualCompleteness.Level.FULL -> Ink; net.magnum.core.RitualCompleteness.Level.MISSING -> Warn; else -> Soft }) }
                    Text("Checked dimension by dimension; gaps are queued for the audit.", fontSize = 12.sp, color = Dim) } }
            if (rec != null) {
                Section("When") { KV("Timing", rec.optString("timing").ifBlank { shown?.timing ?: "" }); if (r.record != null) KV("Policy", r.timing) }
                rec.optString("objective").takeIf { it.isNotBlank() }?.let { Section("Purpose", titleColor = if (illum) Rubric else Gold) {
                    if (illum) IlluminatedPage(story, Gold) { IlluminatedText(it, fontFamily = null, color = Ink, fontSize = 16.sp) } else DropCapText(it, fontFamily = null, color = Ink, fontSize = 16.sp) } }
                val figCtx = LocalContext.current
                val figs = remember(src) { FigureAtlas.forSources(figCtx, src.associate { it.archiveId to it.pages }, r.name) }
                if (figs.isNotEmpty()) Section("Figures from the source") { FigureStrip(figs, Gold) }
                Section("Prepare") { KV("Materials", rec.optString("materials")); KV("Preparation", rec.optString("preparation")); KV("Setup", rec.optString("setup")); KV("Opening", rec.optString("opening")) }
                val words = rec.optJSONArray("words").strings()
                val wstat = rec.optString("words_status").replace("prose via source view (in copyright)", "full prose below, from your own copy")
                if (words.isNotEmpty()) CompositionLocalProvider(LocalPlate provides true) { Section("Words · $wstat", titleColor = if (illum) Rubric else Gold) { androidx.compose.foundation.text.selection.SelectionContainer { Column { words.forEachIndexed { wi, wl ->
                    if (illum) IlluminatedText(wl, Modifier.padding(vertical = 3.dp), fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 23.sp, initial = wi == 0)
                    else Text(wl, Modifier.padding(vertical = 3.dp), fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 23.sp) } } } } }
                // 0.40: the rite as printed, read from the owner's own copy of each source at its cited pages
                src.filter { it.pages.isNotEmpty() }.take(3).forEach { s0 ->
                    Folio("The full words, as printed: ${s0.title.take(60)}", Gold, initiallyOpen = rec.optString("words_status").contains("source view") || words.isEmpty(),
                        key = "printed-${r.id}-${s0.archiveId}", summary = "pp. " + s0.pages.distinct().sorted().take(8).joinToString(", ") + " of your copy") {
                        SourcePagesInline(s0.archiveId, s0.title, s0.pages) } }
                rec.optJSONArray("spoken")?.takeIf { it.length() > 0 }?.let { sp -> Section("Spoken passages") {
                    Text("Each passage is read from your own copy of the book at its page (the wording is the author's; it is not reproduced here).", fontSize = 12.sp, color = Dim)
                    for (i in 0 until sp.length()) { val o = sp.optJSONObject(i) ?: continue
                        KV(o.optString("slot").ifBlank { "Passage ${i + 1}" }, listOf(o.optString("purpose"), o.optString("opening_words").takeIf { it.isNotBlank() }?.let { "begins: “$it …”" }, o.optString("length").takeIf { it.isNotBlank() }, "p. " + o.optString("page")).filterNotNull().filter { it.isNotBlank() }.joinToString(" · "))
                        val pg = Regex("\\d+").find(o.optString("page"))?.value?.toIntOrNull(); val aid = src.firstOrNull()
                        if (pg != null && aid != null) OpenMyCopy(aid.archiveId, aid.title, pg) }
                } }
                if (steps.isNotEmpty()) Row(Modifier.padding(horizontal = 12.dp)) {
                    androidx.compose.material3.Button({ playing = true }) { Text("Start the ritual player") }
                    TextButton({ PracticeLog.log(figCtx, r.name, r.id); PracticeLogState.reset() }) { Text("Log as done") } }
                Section("Steps", titleColor = if (illum) Rubric else Gold) { steps.forEachIndexed { i, s -> if (illum) Text(rubricPrefix("${i + 1}. $s", Rubric), Modifier.padding(vertical = 4.dp)) else Text("${i + 1}. $s", Modifier.padding(vertical = 4.dp)) }; rec.optString("steps_note").takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 12.sp, color = Dim) } }
                rec.optString("visualization").takeIf { it.isNotBlank() }?.let { Section("Visualisation") { Text(it) } }
                Section("Close and record") { KV("Closing", rec.optString("closing").ifBlank { if (steps.isNotEmpty()) "As in the final steps above" else "" }); KV("Follow-up", rec.optString("followup")); KV("Journal", rec.optString("journal")) }
                Section("Alternatives and safety") { KV("Alternatives", rec.optString("alternatives")); KV("Safety and notes", rec.optString("safety")) }
                Section("Source") { Text(rec.optString("source"), fontSize = 13.sp) }
            } else Section("Status") { Text("No full version has been mined from your books yet (${r.textStatus}). These books in your library describe it:") }
            Section("In your library") {
                src.forEach { s -> Text("• ${s.title}${s.author?.let { " — $it" } ?: ""}  (pp. ${s.pages.joinToString(", ")})", Modifier.padding(vertical = 3.dp), fontSize = 13.sp)
                    s.pages.firstOrNull()?.let { pg -> OpenMyCopy(s.archiveId, s.title, pg) } }
            }
            Section("Ask an AI about this working") {
                Text("Your Planetary Solomonic Magick prompt, filled with this rite, its versions and sources in your library, and the current sky. Its rules apply: sources first, conflicts stated, nothing filled from memory.", fontSize = 12.sp, color = Dim)
                PromptActions("Working: ${r.name}") {
                    val t = core.promptTemplate("planetary_solomonic")
                    val txt = listOf(r.name, rec?.optString("purpose") ?: "", rec?.optString("timing") ?: "", r.timing).joinToString(" ")
                    val planet = net.magnum.core.CHALDEAN.firstOrNull { txt.contains(it) } ?: "(not stated)"
                    val eng = AstroEngine(); val now = java.time.ZonedDateTime.now(eng.place.zone)
                    val srcs = (listOfNotNull(shown?.let { "${it.id} ${it.name}: ${rec?.optString("source") ?: ""}" }) + (versions.map { it.first } + siblings.map { it.first }).map { "${it.id} ${it.name}" } +
                        src.map { "${it.title}${it.author?.let { a -> " — $a" } ?: ""}, pp. ${it.pages.joinToString(", ")}" }).distinct().take(20)
                    PromptPack.compose(t?.third ?: "", PromptPack.workingInput(r.name, planet, listOf("purpose", "objective", "intent").firstNotNullOfOrNull { k -> rec?.optString(k)?.takeIf { it.isNotBlank() } } ?: "", emptyList(), PromptPack.skyLines(eng, now), srcs),
                        "WORKING INPUT (prepared from the app's ritual library; template: ${t?.second ?: "missing"})")
                }
            }
            Tailpiece(0, Gold)
        }
    }
}

@Composable
fun BottomTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    // 0.36: a slim chapter strip (sub-navigation inside a destination) instead of a second full navigation bar with letter
    // icons; it sits directly above the Hyparxis destination bar and reads as the chapters of the open hall.
    Row(Modifier.fillMaxWidth().height(42.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Panel, Obsidian)))
        .drawBehind { drawLine(Gold.copy(alpha = 0.35f), androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), 1f) }) {
        tabs.forEachIndexed { i, t -> val sel = i == selected
            Box(Modifier.weight(1f).fillMaxHeight().clickable { onSelect(i) }
                .semantics { role = androidx.compose.ui.semantics.Role.Tab; this.selected = sel }
                .drawBehind { if (sel) drawRoundRect(Gold, androidx.compose.ui.geometry.Offset(size.width * 0.2f, size.height - 3.dp.toPx()),
                    androidx.compose.ui.geometry.Size(size.width * 0.6f, 2.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2f)) },
                contentAlignment = Alignment.Center) {
                Text(t, color = if (sel) Gold else Soft, fontSize = 12.sp, fontFamily = TitleFont, maxLines = 1) }
        }
    }
}


/**
 * Animated Golden Dawn elemental pentagram (Regardie pp. 493-495): numbered strokes, start point marked, arrow on the first stroke.
 */
@Composable
fun PentagramFigure(element: String, invoking: Boolean, color: Color = Gold) {
    val path = remember(element, invoking) { Pentagram.path(element, invoking) }
    val anim = remember(element, invoking) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(element, invoking) { anim.snapTo(0f); anim.animateTo(5f, androidx.compose.animation.core.tween(4000, easing = androidx.compose.animation.core.LinearEasing)) }
    androidx.compose.foundation.Canvas(Modifier.magnify("The pentagram, stroke by stroke", "Ritual figure").fillMaxWidth().aspectRatio(1.1f).padding(16.dp)) {
        val r = size.minDimension / 2.4f; val cx = size.width / 2; val cy = size.height / 2 + r * 0.08f
        fun o(p: String) = Pentagram.XY.getValue(p).let { (x, y) -> androidx.compose.ui.geometry.Offset(cx + r * x.toFloat(), cy + r * y.toFloat()) }
        val ghost = color.copy(alpha = .18f)
        Pentagram.ORDER.zipWithNext().plus(Pentagram.ORDER.last() to Pentagram.ORDER.first()).forEach { (a, b) -> drawLine(ghost, o(a), o(b), 3f) }
        val paint = android.graphics.Paint(); paint.isAntiAlias = true; paint.textAlign = android.graphics.Paint.Align.CENTER; paint.textSize = r * .13f; paint.color = android.graphics.Color.rgb(207, 203, 230)
        val numPaint = android.graphics.Paint(paint); numPaint.color = android.graphics.Color.WHITE
        Pentagram.POINTS.forEach { p -> val q = o(p); val lab = androidx.compose.ui.geometry.Offset(cx + (q.x - cx) * 1.25f, cy + (q.y - cy) * 1.22f)
            drawContext.canvas.nativeCanvas.drawText(p, lab.x, lab.y + paint.textSize / 3, paint) }
        val t = anim.value
        path.zipWithNext().forEachIndexed { i, (a, b) ->
            if (t <= i) return@forEachIndexed
            val f = (t - i).coerceAtMost(1f); val A = o(a); val B = o(b); val end = A + (B - A) * f
            drawLine(color, A, end, 7f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val mid = A + (B - A) * 0.5f
            if (f >= .5f) drawContext.canvas.nativeCanvas.drawText("${i + 1}", mid.x + 14f, mid.y - 10f, numPaint)
        }
        drawCircle(color, r * .06f, o(path.first()))
        val a0 = o(path[0]); val a1 = o(path[1]); val d = (a1 - a0); val len = kotlin.math.sqrt(d.x * d.x + d.y * d.y); val u = androidx.compose.ui.geometry.Offset(d.x / len, d.y / len)
        val tip = a0 + u * (len * .55f); val n = androidx.compose.ui.geometry.Offset(-u.y, u.x)
        drawLine(Color.White, tip, tip - u * 26f + n * 14f, 4f); drawLine(Color.White, tip, tip - u * 26f - n * 14f, 4f)
    }
}

/** Figure picker shown on pentagram ritual pages. */
@Composable
fun PentagramSection(name: String) {
    if (!name.contains("entagram", ignoreCase = true) || name.contains("Spirit", true) && !name.contains("Lesser", true)) return
    var el by remember(name) { mutableStateOf("Earth") }
    var inv by remember(name) { mutableStateOf(!name.contains("Banishing", ignoreCase = true)) }
    Section("The pentagram figure") {
        androidx.compose.foundation.lazy.LazyRow { items(listOf("Earth", "Air", "Water", "Fire")) { e -> FilterChip(el == e, { el = e }, { Text(e) }, Modifier.padding(2.dp)) } }
        Row { FilterChip(inv, { inv = true }, { Text("Invoking") }, Modifier.padding(2.dp)); FilterChip(!inv, { inv = false }, { Text("Banishing") }, Modifier.padding(2.dp)) }
        PentagramFigure(el, inv)
        val p = Pentagram.path(el, inv)
        Text("Start at ${p[0]}, then ${p.drop(1).joinToString(" → ")}. ${if (inv) "Invoke towards" else "Banish from"} the point of $el.", fontSize = 13.sp)
        Text("As you face the figure. Regardie, The Golden Dawn, pp. 493-495 of your copy. The Spirit pentagrams are not drawn yet.", fontSize = 12.sp, color = Dim)
    }
}


/** Animated planetary hexagram (core Hexagram): two triangles drawn stroke by stroke, start dots, numbers 1 and 2 at the starts. */
@Composable
fun HexagramFigure(planet: String, invoking: Boolean, color: Color = Gold) {
    val tris = remember(planet, invoking) { Hexagram.path(planet, invoking) }
    val anim = remember(planet, invoking) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(planet, invoking) { anim.snapTo(0f); anim.animateTo(6f, androidx.compose.animation.core.tween(4200, easing = androidx.compose.animation.core.LinearEasing)) }
    androidx.compose.foundation.Canvas(Modifier.magnify("The hexagram, stroke by stroke", "Ritual figure").fillMaxWidth().aspectRatio(1.1f).padding(16.dp)) {
        val r = size.minDimension / 2.5f; val cx = size.width / 2; val cy = size.height / 2
        fun o(p: String) = Hexagram.XY.getValue(p).let { (x, y) -> androidx.compose.ui.geometry.Offset(cx + r * x.toFloat(), cy + r * y.toFloat()) }
        val ghost = color.copy(alpha = .18f)
        listOf(listOf("Saturn", "Venus", "Mercury", "Saturn"), listOf("Moon", "Mars", "Jupiter", "Moon")).forEach { t -> t.zipWithNext().forEach { (a, b) -> drawLine(ghost, o(a), o(b), 3f) } }
        val paint = android.graphics.Paint(); paint.isAntiAlias = true; paint.textAlign = android.graphics.Paint.Align.CENTER; paint.textSize = r * .12f; paint.color = android.graphics.Color.rgb(207, 203, 230)
        val num = android.graphics.Paint(paint); num.color = android.graphics.Color.WHITE; num.textSize = r * .15f
        Hexagram.ANGLES.forEach { p -> val q = o(p); drawContext.canvas.nativeCanvas.drawText(p, cx + (q.x - cx) * 1.28f, cy + (q.y - cy) * 1.2f + paint.textSize / 3, paint) }
        val t = anim.value
        tris.forEachIndexed { ti, tri -> tri.zipWithNext().forEachIndexed { i, (a, b) ->
            val k = ti * 3 + i; if (t <= k) return@forEachIndexed
            val f = (t - k).coerceAtMost(1f); val A = o(a); val B = o(b)
            drawLine(color, A, A + (B - A) * f, 7f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            if (f >= 1f) { val m = A + (B - A) * 0.55f; val d = B - A; val len = kotlin.math.hypot(d.x, d.y).coerceAtLeast(1f); val ux = d.x / len; val uy = d.y / len; val a = r * .09f
                drawLine(color, m, androidx.compose.ui.geometry.Offset(m.x - a * (ux - uy * .6f), m.y - a * (uy + ux * .6f)), 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(color, m, androidx.compose.ui.geometry.Offset(m.x - a * (ux + uy * .6f), m.y - a * (uy - ux * .6f)), 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round) } }
            if (t > ti * 3) { val s = o(tri[0]); drawCircle(color, r * .06f, s); drawContext.canvas.nativeCanvas.drawText("${ti + 1}", s.x + (s.x - cx) * .18f, s.y + (s.y - cy) * .18f, num) } }
    }
}

/** Printed Golden Dawn hexagram figures (Regardie, 7th ed., pdf pp. 504-512; private use) shown on hexagram ritual pages:
 *  the four forms of the lesser ritual, the planetary hexagrams with numbered strokes, and the six of the Sun. */
@Composable
fun HexagramSection(name: String) {
    if (!name.contains("exagram", ignoreCase = true) || name.contains("nicursal", ignoreCase = true)) return   // GD figures only; unicursal rites differ
    val groups = listOf("Lesser forms" to listOf("lesser_fire" to "Fire", "lesser_earth" to "Earth", "lesser_air" to "Air", "lesser_water" to "Water"),
        "Planets" to listOf("saturn" to "Saturn", "jupiter" to "Jupiter", "mars" to "Mars", "venus" to "Venus", "mercury" to "Mercury", "moon" to "Moon"),
        "Sun" to listOf("sun_invoking" to "Invoking", "sun_banishing" to "Banishing"))
    var g by remember(name) { mutableStateOf(if (name.contains("Lesser", true)) 0 else 1) }
    var f by remember(name) { mutableStateOf(groups[g].second[0].first) }
    Section("The hexagram figures") {
        Row { groups.forEachIndexed { i, (t, l) -> FilterChip(g == i, { g = i; f = l[0].first }, { Text(t) }, Modifier.padding(2.dp)) } }
        androidx.compose.foundation.lazy.LazyRow { items(groups[g].second) { (k, t) -> FilterChip(f == k, { f = k }, { Text(t) }, Modifier.padding(2.dp)) } }
        if (g == 1) { var inv by remember(f) { mutableStateOf(!name.contains("Banishing", true)) }
            Row { FilterChip(inv, { inv = true }, { Text("Invoking") }, Modifier.padding(2.dp)); FilterChip(!inv, { inv = false }, { Text("Banishing") }, Modifier.padding(2.dp)) }
            val pl = f.replaceFirstChar { it.uppercase() }
            HexagramFigure(pl, inv)
            val p = Hexagram.path(pl, inv)
            Text("Triangle 1 from ${p[0][0]}: ${p[0].joinToString(" → ")}. Triangle 2 from ${p[1][0]}: ${p[1].joinToString(" → ")}. ${if (inv) "Clockwise, with the course of the Sun" else "Counter-clockwise, against the Sun"}; then trace the symbol of $pl in the centre.", fontSize = 13.sp)
            Text("Drawn from Regardie's rule (pdf p. 504); the printed figure follows for comparison. Arrows show the direction of each stroke.", fontSize = 12.sp, color = Dim) }
        Folio("ARARITA: the word vibrated with every hexagram", initiallyOpen = false) {
            Text("ARARITA (אראריתא) is a notariqon: the first letters of the Hebrew sentence Achad Rosh Achdotho Rosh Ichudo Temurahzo Achad, \"One is His beginning, one is His individuality, His permutation is one\".", fontSize = 14.sp)
            KV("Spoken", "ah-rah-ree-tah, four even syllables, vibrated")
            KV("When", "vibrated as each hexagram is completed, the hand pointing to its centre; in the lesser ritual once at each quarter")
            Text("The Golden Dawn usage (Regardie, The Golden Dawn); the sentence and its translation are tradition. Record your own in the Audio studio to compare.", fontSize = 12.sp, color = Dim) }
        AssetFigure("hexagrams/$f.webp", "Regardie, The Golden Dawn (your copy), pdf p. " + when { f.startsWith("lesser_fire") || f.startsWith("lesser_earth") -> "511"; f.startsWith("lesser") -> "512"; f == "saturn" -> "504"; f == "sun_invoking" -> "508"; f == "sun_banishing" -> "509"; else -> "506" })
        Text(when (g) {
            0 -> "The lesser ritual traces one of these four forms at each quarter: Fire east, Earth south, Air west, Water north (Regardie pdf pp. 511-513: the quarter each form has affinity with). Saturn's angle is at the top, the Moon's at the bottom."
            1 -> "Numbers mark where each triangle starts; arrows show the direction. Invoking follows the course of the Sun, banishing reverses it. Trace the planet's symbol in the centre."
            else -> "For the Sun all six planetary hexagrams are traced, in planetary order, with the Sun's symbol in the centre."
        }, fontSize = 13.sp)
        Text("Printed figures from your copy (private use). Check the quarter order against the ritual text you are following.", fontSize = 12.sp, color = Dim)
    }
}

/** A figure image from the bundled assets (e.g. "pentacles/saturn_1.webp"), shown on a paper-white card; tap to see it large. */
@Composable
fun AssetFigure(path: String, caption: String, height: androidx.compose.ui.unit.Dp = 340.dp) {
    val bmp = rememberAssetBitmap(path).value
    if (bmp == null) { Text("Figure not available ($path).", fontSize = 12.sp, color = Dim); return }
    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(height).padding(8.dp).background(Color(0xFFF6F1E4), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).tapToSee { SacredView.showFile(path, caption.substringBefore(". ").take(120), caption) }) {
            androidx.compose.foundation.Image(bmp, caption, Modifier.fillMaxSize().padding(10.dp))
        }
        Text(caption, fontSize = 13.sp, color = Dim)
    }
}
