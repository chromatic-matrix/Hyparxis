package net.magnum.ui

import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import net.magnum.ui.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.foundation.horizontalScroll
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import net.magnum.core.ThemePacks
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.drawWithCache
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId

/** Shared settings screen. [notifications] shows Astra's alert options. [onChanged] lets the app recalculate at once. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(notifications: Boolean, onBack: () -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    fun changed() { Settings.load(ctx); tick++; onChanged() }
    val s = remember(tick) { Settings.load(ctx) }
    var msg by rememberSaveable { mutableStateOf("") }
    var name by remember(tick) { mutableStateOf(s.current.name) }
    var lat by remember(tick) { mutableStateOf("%.4f".format(java.util.Locale.US, s.current.lat)) }
    var lon by remember(tick) { mutableStateOf("%.4f".format(java.util.Locale.US, s.current.lon)) }
    var zone by remember(tick) { mutableStateOf(s.current.zone.id) }
    fun usePhone() {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = runCatching { lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull()
        if (loc == null) { msg = "The phone has no recent location. Open a maps app once, then try again, or enter coordinates."; return }
        val pl = Place("Phone location", loc.latitude, loc.longitude, ZoneId.systemDefault())
        val err = Settings.check(pl.lat, pl.lon, pl.zone.id)
        if (err != null) msg = err else { Settings.savePlace(ctx, pl); msg = "Using your phone's location (%.2f, %.2f) and time zone ${pl.zone.id}.".format(pl.lat, pl.lon); changed() }
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) usePhone() else msg = "Location permission was not granted; enter coordinates instead." }
    Column(Modifier.fillMaxSize().verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(bottom = 40.dp)) {
        TopBar("Settings", "Location, astrology, free time, theme", onBack = onBack)
        Section("Location for hours, Moon and elections") {
            Text("Now: ${s.current.name} · %.4f, %.4f · ${s.current.zone.id}".format(s.current.lat, s.current.lon), fontSize = 13.sp)
            Text("Your natal chart always uses your birth place; this setting is where you are now.", fontSize = 12.sp, color = Dim)
            Row {
                TextButton(onClick = { if (ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) usePhone() else perm.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) { Text("Use phone location") }
                TextButton(onClick = { Settings.savePlace(ctx, HOME); msg = "Back to ${HOME.name}."; changed() }) { Text(HOME.name.substringBefore(",")) }
            }
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
            Row { OutlinedTextField(lat, { lat = it }, Modifier.weight(1f).padding(end = 4.dp), label = { Text("Latitude (N +)") }, singleLine = true)
                  OutlinedTextField(lon, { lon = it }, Modifier.weight(1f), label = { Text("Longitude (E +)") }, singleLine = true) }
            OutlinedTextField(zone, { zone = it }, Modifier.fillMaxWidth(), label = { Text("Time zone, e.g. America/New_York") }, singleLine = true)
            TextButton(onClick = {
                val la = lat.toDoubleOrNull(); val lo = lon.toDoubleOrNull(); val err = Settings.check(la, lo, zone.trim())
                if (err != null) msg = err else { Settings.savePlace(ctx, Place(name.ifBlank { "Custom" }, la!!, lo!!, ZoneId.of(zone.trim()))); msg = "Saved."; changed() }
            }) { Text("Save this place") }
        }
        Section("Comfort and privacy") {
            Text("Text size", fontSize = 13.sp)
            // one size for the whole app: it scales every letter through the theme (owner, 20 Dec 2026); an older choice shows as the nearest
            val sizes = listOf(0.9f to "Small", 1.0f to "Normal", 1.2f to "Large", 1.4f to "Very large")
            val near = sizes.minByOrNull { kotlin.math.abs(it.first - Settings.textScale) }?.first
            Row(Modifier.horizontalScroll(rememberScrollState())) { sizes.forEach { (v, l) ->
                FilterChip(near == v, { Settings.putFloat(ctx, "text_scale", v); changed() }, { Text(l) }, Modifier.padding(end = 4.dp)) } }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Lock journals with fingerprint, face or screen lock", Modifier.weight(1f), fontSize = 13.sp)
                Switch(Settings.journalLock, { Settings.putBool(ctx, "journal_lock", it); changed() }) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Show the planetary hour on the lock screen (silent, pinned; updated by the Magus hour alarm)", Modifier.weight(1f), fontSize = 13.sp)
                Switch(Settings.lockHour, { Settings.putBool(ctx, "lock_hour", it); changed(); LockHour.post(ctx) }) }
            Text("Night colours (used from sunset to sunrise, the night planetary hours)", fontSize = 13.sp)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(Settings.nightPack.isBlank(), { Settings.putString(ctx, "night_pack", ""); changed() }, { Text("Same as day") }, Modifier.padding(end = 4.dp))
                (ThemePacks.ALL + SacredThemes.ALL).forEach { pk -> FilterChip(Settings.nightPack == pk.key, { Settings.putString(ctx, "night_pack", pk.key); changed() }, { Text(pk.label) }, Modifier.padding(end = 4.dp)) } }
        }
        Section("Your birth data") {
            Text("Used for your natal chart, transits, profections, time lords and talismans for your chart. Stored only in this app on this phone; it is not in the app's code and is excluded from cloud backup.", fontSize = 12.sp, color = Dim)
            Text("Now: " + net.magnum.core.Natal.summary(), fontSize = 13.sp)
            var bd by remember { mutableStateOf(if (net.magnum.core.Natal.isSet) net.magnum.core.Natal.BIRTH.toLocalDate().toString() else "") }
            var bt by remember { mutableStateOf(if (net.magnum.core.Natal.isSet) net.magnum.core.Natal.BIRTH.toLocalTime().toString() else "") }
            var bz by remember { mutableStateOf(if (net.magnum.core.Natal.isSet) net.magnum.core.Natal.BIRTH.zone.id else "") }
            var bn by remember { mutableStateOf(net.magnum.core.Natal.placeName) }
            var bla by remember { mutableStateOf(if (net.magnum.core.Natal.isSet) net.magnum.core.Natal.lat.toString() else "") }
            var blo by remember { mutableStateOf(if (net.magnum.core.Natal.isSet) net.magnum.core.Natal.lon.toString() else "") }
            Row { OutlinedTextField(bd, { bd = it }, Modifier.weight(1f).padding(end = 4.dp), label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                  OutlinedTextField(bt, { bt = it }, Modifier.weight(1f), label = { Text("Time (HH:MM, 24 h)") }, singleLine = true) }
            OutlinedTextField(bn, { bn = it }, Modifier.fillMaxWidth(), label = { Text("Birth place name") }, singleLine = true)
            Row { OutlinedTextField(bla, { bla = it }, Modifier.weight(1f).padding(end = 4.dp), label = { Text("Latitude (N +)") }, singleLine = true)
                  OutlinedTextField(blo, { blo = it }, Modifier.weight(1f), label = { Text("Longitude (E +)") }, singleLine = true) }
            OutlinedTextField(bz, { bz = it }, Modifier.fillMaxWidth(), label = { Text("Birth time zone, e.g. America/New_York") }, singleLine = true)
            TextButton(onClick = {
                val la = bla.toDoubleOrNull(); val lo = blo.toDoubleOrNull(); val err = Settings.check(la, lo, bz.trim())
                val dt = runCatching { java.time.LocalDateTime.of(java.time.LocalDate.parse(bd.trim()), java.time.LocalTime.parse(bt.trim())) }.getOrNull()
                msg = when { dt == null -> "Date or time not understood: use 1990-05-31 and 14:05."; err != null -> err
                    else -> { net.magnum.core.Natal.save(ctx, dt, ZoneId.of(bz.trim()), bn.ifBlank { "Birth place" }, la!!, lo!!); changed(); "Birth data saved on this phone." } }
            }) { Text("Save birth data") }
        }
        Section("Encrypted backup (everything, with a passphrase)") {
            Text("Saves your journals, notes, bookmarks, settings and birth data into one encrypted file that you keep (Drive, a USB stick, another phone). Nothing is uploaded by the app. Without the passphrase the file cannot be opened, and a lost passphrase cannot be recovered.", fontSize = 12.sp, color = Dim)
            var pass by rememberSaveable { mutableStateOf("") }
            var pending by remember { mutableStateOf<ByteArray?>(null) }
            val scope = rememberCoroutineScope()
            val saveTo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
                val data = pending; pending = null
                if (uri != null && data != null) msg = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(data) }; "Backup saved (${data.size / 1024} KB)." }.getOrElse { "Could not save: ${it.message}" } }
            val openFrom = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) { val pw = pass.toCharArray(); msg = "Restoring…"
                    scope.launch { msg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { net.magnum.core.Backup.restore(ctx, ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }, pw) }
                        .getOrElse { if (it is javax.crypto.AEADBadTagException) "Wrong passphrase, or the file is damaged." else "Could not restore: ${it.message}" } }; changed() } } }
            OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Passphrase (at least 8 characters)") }, singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
            Row {
                TextButton(enabled = pass.length >= 8, onClick = { val pw = pass.toCharArray(); msg = "Encrypting…"
                    scope.launch { pending = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { net.magnum.core.Backup.create(ctx, pw) }; msg = "Choose where to save it."
                        saveTo.launch("${ctx.packageName.substringAfterLast('.')}-backup-${java.time.LocalDate.now()}.mbk") } }) { Text("Export backup") }
                TextButton(enabled = pass.length >= 8, onClick = { openFrom.launch(arrayOf("*/*")) }) { Text("Restore from file") }
            }
        }
        Section("Astrology") {
            Text("Transit orb: %.0f°".format(s.transitOrb), fontSize = 13.sp)
            Slider(s.transitOrb.toFloat(), { Settings.put(ctx, "orb", Math.round(it).toFloat()); changed() }, valueRange = 1f..6f, steps = 4)
            Text("Void of course", fontSize = 13.sp)
            Row {
                FilterChip(!s.modernVoid, { Settings.put(ctx, "modern_void", false); changed() }, { Text("Traditional (to Saturn)") }, Modifier.padding(2.dp))
                FilterChip(s.modernVoid, { Settings.put(ctx, "modern_void", true); changed() }, { Text("Modern (to Pluto)") }, Modifier.padding(2.dp))
            }
            Text("Elections and alerts use the rule you choose; the Moon tab always shows both.", fontSize = 12.sp, color = Dim)
        }
        Section("Free time (elections avoid your work hours)") {
            Text("Days off", fontSize = 13.sp)
            LazyRow { items(DayOfWeek.values().toList()) { d -> FilterChip(d in s.free.offDays, {
                val nd = if (d in s.free.offDays) s.free.offDays - d else s.free.offDays + d
                Settings.put(ctx, "off_days", nd.joinToString(",") { it.value.toString() }); changed() }, { Text(d.name.take(3).lowercase().replaceFirstChar { it.uppercase() }) }, Modifier.padding(2.dp)) } }
            var ws by remember(tick) { mutableStateOf(s.free.workStart.toString()) }; var we by remember(tick) { mutableStateOf(s.free.workEnd.toString()) }
            Row { OutlinedTextField(ws, { ws = it }, Modifier.weight(1f).padding(end = 4.dp), label = { Text("Work starts (HH:mm)") }, singleLine = true)
                  OutlinedTextField(we, { we = it }, Modifier.weight(1f), label = { Text("Work ends") }, singleLine = true) }
            TextButton(onClick = {
                val a = runCatching { LocalTime.parse(ws.trim()) }.getOrNull(); val b = runCatching { LocalTime.parse(we.trim()) }.getOrNull()
                if (a == null || b == null || !a.isBefore(b)) msg = "Use times like 11:15 and 21:45, start before end."
                else { Settings.put(ctx, "work_start", a.toString()); Settings.put(ctx, "work_end", b.toString()); msg = "Saved."; changed() }
            }) { Text("Save work hours") }
        }
        if (notifications) Section("Notifications") {
            @Composable fun sw(label: String, key: String, v: Boolean) = Row(Modifier.fillMaxWidth()) { Text(label, Modifier.weight(1f).padding(top = 12.dp)); Switch(v, { Settings.put(ctx, key, it); changed() }) }
            sw("Chime at each planetary hour", "chimes", s.chimes); sw("Void-of-course start and end", "void_alerts", s.voidAlerts); sw("Exact New and Full Moon", "phase_alerts", s.phaseAlerts)
            Text("Morning brief at ${s.briefHour}:00", fontSize = 13.sp)
            Slider(s.briefHour.toFloat(), { Settings.put(ctx, "brief_hour", Math.round(it)); changed() }, valueRange = 4f..11f, steps = 6)
        }
        ThemePackPicker { changed() }
        Section("Theme") {
            LazyRow { items(listOf("ruler") + CHALDEAN) { t -> FilterChip(s.theme == t, { Settings.put(ctx, "theme", t); changed() },
                { Text(if (t == "ruler") "Planet of the day" else "${GLYPH[t] ?: ""} $t") }, Modifier.padding(2.dp)) } }
            Text("\"Planet of the day\" recolours the app each planetary day.", fontSize = 12.sp, color = Dim)
        }
        Section("Look and feel") {
            Text("Palette", fontSize = 13.sp)
            Row { listOf("lumiere" to "Nebula glass + Lumiere", "classic" to "Classic night").forEach { (k, l) ->
                FilterChip(s.palette == k, { Settings.put(ctx, "palette", k); changed() }, { Text(l) }, Modifier.padding(2.dp)) } }
            Text("Nebula glass: frosted panels over a drifting nebula. Their colour follows the planetary hour, shifts toward the next hour's planet in the hour's last third, and is pearled with your Lumiere Celestial paints.", fontSize = 12.sp, color = Dim)
            Text("Universe", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            androidx.compose.foundation.layout.FlowRow { UNIVERSES.forEach { (k, l) ->
                FilterChip(s.universe == k, { Settings.put(ctx, "universe", k); changed() }, { Text(l) }, Modifier.padding(2.dp)) } }
            Text(UNIVERSES.firstOrNull { it.first == s.universe }?.let { UNIVERSE_NOTE[it.first] } ?: "", fontSize = 12.sp, color = Dim)
            Text("Effects", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            Row { listOf("full" to "Full motion", "calm" to "Still", "off" to "Off").forEach { (k, l) ->
                FilterChip(s.effects == k, { Settings.put(ctx, "effects", k); changed() }, { Text(l) }, Modifier.padding(2.dp)) } }
            Text("Motion also stops when the phone's \"Remove animations\" setting is on.", fontSize = 12.sp, color = Dim)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(s.effectsAuto, { Settings.put(ctx, "effects_auto", it); changed() })
                Text("  Lower effects on battery saver or when the phone runs hot", fontSize = 12.sp) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(s.figureEnhanced, { Settings.put(ctx, "figure_enhanced", it); changed() })
                Text("  Show figures AI-enhanced (originals one tap away)", fontSize = 12.sp) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(s.hiFps, { Settings.put(ctx, "hi_fps", it); changed() })
                Text("  Smooth motion: GPU worlds at 60 fps (uses more battery; 30 fps otherwise)", fontSize = 12.sp) }
            Adaptive.reason(ctx)?.let { Text(it, fontSize = 12.sp, color = Gold) }
            Text("Card material", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            androidx.compose.foundation.layout.FlowRow { MATERIALS.forEach { (k, l) ->
                FilterChip(s.material == k, { Settings.put(ctx, "material", k); changed() }, { Text(l) }, Modifier.padding(2.dp)) } }
            Text("Decoration", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            androidx.compose.foundation.layout.FlowRow { ORNAMENTS.forEach { (k, l) ->
                FilterChip(s.ornament == k, { Settings.put(ctx, "ornament", k); changed() }, { Text(l) }, Modifier.padding(2.dp)) } }
            ORNAMENT_NOTE[s.ornament]?.let { Text(it, fontSize = 12.sp, color = Dim) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { val deco = decorOn(); Switch(deco, { Decor.set(ctx, it); changed() })
                Text("  Decorative touches: corner pieces, flourishes, framed texts, initials and tailpieces", fontSize = 12.sp) }
            run { val decoNow = decorOn(); val level = ornamentDensity()
                Text("Ornament density", Modifier.padding(top = 4.dp), fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(HeaderScroll.on.value, { HeaderScroll.set(ctx, it) }); Text("  The title bar slides away when a page is scrolled", color = Ink, fontSize = 14.sp) }
                run { var mid by remember { mutableStateOf(net.magnum.core.HourCount.fromMidnight) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Switch(mid, { mid = it; net.magnum.core.HourCount.fromMidnight = it; ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).edit().putBoolean("hours_from_midnight", it).apply() })
                        Text("  Planetary hours counted from midnight (Wilson's variant). Off: from sunrise, the usual way", color = Ink, fontSize = 14.sp) } }
                run { var via by remember { mutableStateOf(net.magnum.core.Elections.via) }
                    Text("Via Combusta: which bounds the elections use", Modifier.padding(top = 8.dp), color = Ink, fontSize = 14.sp)
                    net.magnum.core.Elections.VIA.forEachIndexed { i, v -> Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(via == i, { via = i; net.magnum.core.Elections.via = i
                        ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).edit().putInt("via_combusta", i).apply() }); Text("${v.label} (${v.source})", color = Ink, fontSize = 13.sp) } } }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(ReadingMode.on.value, { ReadingMode.set(ctx, it) }); Text("  Reading mode: a plain page with larger type (also the Aa in any title bar)", color = Ink, fontSize = 14.sp) }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(HeaderScene.tall.value, { HeaderScene.set(ctx, it) }); Text("  Show the picture at the top of a page tall", color = Ink, fontSize = 14.sp) }
                androidx.compose.foundation.layout.FlowRow { OrnamentDensity.values().forEach { lv ->
                    FilterChip(level == lv, { Decor.setDensity(ctx, lv); changed() }, { Text(lv.label) }, Modifier.padding(2.dp), enabled = decoNow) } }
                Text(level.note, fontSize = 12.sp, color = Dim) }
            // 21 Dec 2026: illuminated reader, background field and the reading switch (Illumination.kt)
            run { val ill = illuminatedPages(); val decoNow = decorOn()
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(ill, { ReaderArt.setIlluminated(ctx, it); changed() }, enabled = decoNow)
                    Text("  Illuminated pages", fontSize = 13.sp) }
                Text("Long texts (hymns, psalms, a rite's purpose and words, a practice's purpose) are set as manuscript pages: a vermilion heading with a flourish, a decorated initial, line-fillers, a border telling the text's own correspondences with a legend, and a tailpiece. " +
                    if (ReaderArt.illuminatedChoice == null) "Now following the density: on at Rich and Maximal." else "Set by you; the density no longer decides.", fontSize = 12.sp, color = Dim)
                if (ReaderArt.illuminatedChoice != null) TextButton({ ReaderArt.followDensity(ctx); changed() }) { Text("Follow the density again") }
                Text("Background", Modifier.padding(top = 8.dp), fontSize = 13.sp)
                val bf = backgroundField()
                androidx.compose.foundation.layout.FlowRow { ReaderArt.FIELDS.forEach { (k, l) ->
                    FilterChip(bf == k, { ReaderArt.setField(ctx, k); changed() }, { Text(l) }, Modifier.padding(2.dp)) } }
                ReaderArt.FIELD_NOTE[bf]?.let { Text(it, fontSize = 12.sp, color = Dim) }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(reduceForReading(), { ReaderArt.setReduce(ctx, it); changed() })
                    Text("  Reduce decoration for reading", fontSize = 13.sp) }
                Text("Text pages stay plain (no illumination, story borders or background field under them) whatever the density.", fontSize = 12.sp, color = Dim) }
            // 21 Dec 2026: the art skin (ArtSkin.kt): museum and painted art as backdrops, frames, tiles and medallions
            ArtSkinSettings { changed() }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(s.accentHour, { Settings.put(ctx, "accent_hour", it); changed() })
                Text("  Headings take the planetary hour's colour", fontSize = 12.sp) }
            Section("Preview") { Text("How cards look with this material and decoration.", fontSize = 12.sp); KV("Hour", LocalCosmos.current.hour)
                if (decorOn() && ornamentDensity() != OrnamentDensity.MINIMAL) {
                    BeadedRule(Gold, Modifier.padding(vertical = 4.dp))
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                        net.magnum.core.CHALDEAN.forEach { p -> PlanetDisc(p, size = 34.dp) } }
                    if (ornamentDensity() == OrnamentDensity.MAXIMAL) KnotworkBand(Gold, Modifier.padding(top = 6.dp)) } }
            Text("Your Lumiere Celestial paints", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            net.magnum.core.Palette.LUMIERE.forEach { w -> Row(Modifier.padding(vertical = 2.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(Modifier.size(28.dp, 16.dp).background(w.argb.c(), androidx.compose.foundation.shape.RoundedCornerShape(6.dp)))
                Text("  ${w.name.removePrefix("Lumiere ")} → ${w.planet ?: "background"}  (${w.pairing})", fontSize = 12.sp) } }
            Text("Colours sampled from your photo of the paints; pearlescent paints photograph paler than they look. Mars has no paint in the series and keeps its red.", fontSize = 12.sp, color = Dim)
            Text("Title typeface", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            (listOf("auto" to "This app's own style") + TITLE_FACE_NAMES).forEach { (k, l) ->
                Row(Modifier.fillMaxWidth().clickable { Settings.put(ctx, "title_font", k); changed() }.padding(vertical = 4.dp)) {
                    RadioButton(s.titleFont == k, { Settings.put(ctx, "title_font", k); changed() })
                    Text("Arcana Magnum · $l", Modifier.padding(top = 12.dp), fontSize = 18.sp, fontFamily = remember(k) { previewFace(k) }) } }
        }
        Section("Typeface") {
            var f by remember { mutableStateOf(net.magnum.core.Settings.font) }
            Text("Choose the reading face for body text (takes effect when you reopen the screen).", fontSize = 13.sp)
            Row { listOf("system" to "System", "garamond" to "EB Garamond", "cormorant" to "Cormorant", "spectral" to "Spectral").forEach { (k, l) ->
                FilterChip(f == k, { f = k; net.magnum.core.Settings.font = k; ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).edit().putString("font", k).apply() }, { Text(l) }, Modifier.padding(2.dp)) } }
            Text("Fonts: Cinzel, Cinzel Decorative, EB Garamond, Uncial Antiqua, IM Fell English, UnifrakturMaguntia, MedievalSharp, Almendra: all SIL Open Font License.", fontSize = 12.sp, color = Dim)
        }
        BackupSection()
        if (msg.isNotEmpty()) Text(msg, Modifier.padding(16.dp), color = Gold)
    }
}

/** Backup and restore of this app's journal and settings to a file you choose (Drive, Downloads, SD card). */
@Composable
fun BackupSection() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var note by rememberSaveable { mutableStateOf("") }
    val name = "${ctx.packageName.substringAfterLast('.')}-backup-${java.time.LocalDate.now()}.zip"
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) note = runCatching { "Saved ${net.magnum.core.DataBackup.export(ctx, uri)} files." }.getOrElse { "Backup failed: ${it.message}" } }
    val open = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) note = runCatching { val n = net.magnum.core.DataBackup.restore(ctx, uri); "Restored $n files. Close and reopen the app now." }.getOrElse { "Restore failed: ${it.message}" } }
    Section("Quick backup (plain zip, no passphrase)") {
        Text("Saves your journal, readings, tracker progress and settings to a zip file, unencrypted: for a quick copy. Use the encrypted backup for anything private. Keep a copy in Google Drive. Restoring replaces the current data.", fontSize = 13.sp)
        Row {
            Button(onClick = { save.launch(name) }) { Text("Back up now") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { open.launch(arrayOf("application/zip", "application/octet-stream")) }) { Text("Restore…") }
        }
        if (note.isNotEmpty()) Text(note, color = Gold, fontSize = 13.sp)
    }
}

/** The accent colour the theme setting asks for. */
fun themeAccent(dayRuler: String?): Color = (PLANET_COLOR[if (Settings.theme == "ruler") dayRuler else Settings.theme] ?: Gold).legibleOnPanel()

/** The same hue, lightened only as far as needed to read as a heading on the pack's panels (WCAG 4.5:1). Saturn, Jupiter and Mars need it. */
fun Color.legibleOnPanel(): Color = SacredThemes.legibleArgb(this.toArgb().toLong() and 0xFFFFFFFFL, ThemeState.pack.panel).c()   // darkens instead on the light parchment page

/** Writes a pack's colours and the look-and-feel settings that go with it. Each setting can still be changed afterwards. */
fun applyPack(ctx: android.content.Context, p: ThemePacks.Pack) {
    Settings.put(ctx, "pack", p.key)
    p.palette?.let { Settings.put(ctx, "palette", it) }; p.universe?.let { Settings.put(ctx, "universe", it) }
    p.titleFont?.let { Settings.put(ctx, "title_font", it) }; p.font?.let { Settings.put(ctx, "font", it) }; p.accent?.let { Settings.put(ctx, "theme", it) }
    p.material?.let { Settings.put(ctx, "material", it) }; p.ornament?.let { Settings.put(ctx, "ornament", it) }
    ReaderArt.setField(ctx, SacredThemes.suggestedField(p) ?: "stars")   // the sacred themes bring their background field; the others the backdrop as before
    ThemeState.sync()
}

/** Theme packs: each card is drawn in the pack's own colours and title face, with its measured contrast, so it can be judged before it is chosen. */
@Composable
fun ThemePackPicker(onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val current = ThemeState.pack.key
    Section("Theme packs") {
        Text("A pack sets the colours, backdrop, title face and accent together. Every one of them can still be changed below afterwards.", fontSize = 12.sp, color = Dim)
        (ThemePacks.ALL + SacredThemes.ALL).forEach { p ->
            val on = p.key == current
            val checks = ThemePacks.audit(p)
            androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(top = 10.dp)
                .background(p.night.c(), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                .border(if (on) 2.dp else 1.dp, if (on) p.gold.c() else p.raised.c(), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(10.dp)) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().background(p.panel.c(), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).padding(10.dp)) {
                    Text(p.label.uppercase(), color = p.gold.c(), fontSize = 15.sp, letterSpacing = 2.sp, fontFamily = previewFace(p.titleFont ?: "auto"))
                    Text(p.about, color = p.ink.c(), fontSize = 13.sp)
                    Text("Inspiration: ${p.inspiration}.", color = p.dim.c(), fontSize = 12.sp)
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        CHALDEAN.forEach { pl -> Text(GLYPH[pl] ?: "", Modifier.padding(end = 8.dp), fontSize = 16.sp, fontFamily = SymbolFont,
                            color = SacredThemes.legibleArgb((PLANET_COLOR.getValue(pl).toArgb().toLong() and 0xFFFFFFFFL), p.panel).c()) }
                        androidx.compose.foundation.layout.Box(Modifier.padding(start = 4.dp).size(34.dp, 16.dp).background(p.raised.c(), androidx.compose.foundation.shape.RoundedCornerShape(6.dp)))
                    }
                    Text("Contrast: text ${"%.1f".format(checks[1].ratio)}:1 · secondary ${"%.1f".format(checks[3].ratio)}:1 · headings ${"%.1f".format(checks[5].ratio)}:1  (4.5:1 is the readable minimum)",
                        color = p.dim.c(), fontSize = 12.sp)
                    ThemeSwatch(p, Modifier.padding(top = 6.dp))
                    if (SacredThemes.byKey(p.key) != null) SacredThemes.accents(p).let { a ->
                        Text("Rubric ${"%.1f".format(SacredThemes.wcagContrast(a.rubric, p.panel))}:1 · lapis ${"%.1f".format(SacredThemes.wcagContrast(a.lapis, p.panel))}:1 on panels", color = p.dim.c(), fontSize = 12.sp) }
                }
                Row(Modifier.padding(top = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    if (on) Text("In use", Modifier.padding(8.dp).semantics { contentDescription = "${p.label}: in use" }, color = p.gold.c(), fontSize = 13.sp)
                    else androidx.compose.material3.OutlinedButton({ applyPack(ctx, p); onChanged() },
                        Modifier.semantics { contentDescription = "Use the ${p.label} theme pack" }) { Text("Use ${p.label}", color = p.ink.c()) }
                    Text(listOfNotNull(p.universe?.let { u -> UNIVERSES.firstOrNull { it.first == u }?.second?.let { "backdrop $it" } }, if (p.palette == "classic") "no backdrop" else null,
                        p.font?.let { "book face" }).joinToString(" · "), Modifier.padding(start = 10.dp), color = p.dim.c(), fontSize = 12.sp)
                }
            }
        }
    }
}

private fun previewFace(k: String): androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(when (k) {
    "cinzel_decorative" -> R.font.cinzel_decorative; "uncial" -> R.font.uncial; "im_fell" -> R.font.im_fell; "unifraktur" -> R.font.unifraktur
    "medieval_sharp" -> R.font.medieval_sharp; "almendra" -> R.font.almendra; "orbitron" -> R.font.orbitron; "exo2" -> R.font.exo2; "rajdhani" -> R.font.rajdhani
    "pirataone" -> R.font.pirataone; "grenze" -> R.font.grenze; "noto_serif_display" -> R.font.noto_serif_display; "metamorphous" -> R.font.metamorphous
    "eagle_lake" -> R.font.eagle_lake; "fondamento" -> R.font.fondamento; "new_rocker" -> R.font.new_rocker
    "auto" -> when (AppStyle.defaultTitle) { "orbitron" -> R.font.orbitron; "im_fell" -> R.font.im_fell; else -> R.font.cinzel }; else -> R.font.cinzel }))

/**
 * A small live preview of a pack: its ground, a panel on it, a modelled-gold rule, a vermilion rubric bar, a lapis lozenge and an
 * illuminated-initial square (lapis enamel in a gold frame with corner leaves). Colour and geometry only: nothing in it is lettering.
 */
@Composable
fun ThemeSwatch(p: ThemePacks.Pack, modifier: Modifier = Modifier) {
    val acc = SacredThemes.accents(p)
    androidx.compose.foundation.layout.Spacer(modifier.fillMaxWidth().height(34.dp).semantics { contentDescription = "${p.label} colour preview" }.drawWithCache {
        val u = 1.dp.toPx(); val w = size.width; val h = size.height
        val night = p.night.c(); val panel = p.panel.c(); val raised = p.raised.c(); val gold = p.gold.c(); val rubric = acc.rubric.c(); val lapis = acc.lapis.c(); val ink = p.ink.c()
        val pen = GoldPen(GoldRamp.of(gold, Colourway.forTheme(p.key)), 0.9f * u, 0.95f)
        val sq = androidx.compose.ui.geometry.Rect(w * 0.06f + 3f * u, 6f * u, w * 0.06f + h - 9f * u, h - 6f * u)
        val frame = androidx.compose.ui.graphics.Path().apply { addRect(sq) }
        val rule = androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.26f, h * 0.38f); lineTo(w * 0.62f, h * 0.38f) }
        val leaves = androidx.compose.ui.graphics.Path()
        for ((cx, cy, sx, sy) in listOf(listOf(sq.left, sq.top, -1f, -1f), listOf(sq.right, sq.top, 1f, -1f), listOf(sq.left, sq.bottom, -1f, 1f), listOf(sq.right, sq.bottom, 1f, 1f))) {
            val l = 3f * u; leaves.moveTo(cx, cy); leaves.quadraticBezierTo(cx + sx * l, cy, cx + sx * l, cy + sy * l); leaves.quadraticBezierTo(cx, cy + sy * l, cx, cy); leaves.close() }
        val loz = androidx.compose.ui.graphics.Path().apply { val cx = w * 0.86f; val cy = h / 2; val s = 5f * u; moveTo(cx, cy - s); lineTo(cx + s, cy); lineTo(cx, cy + s); lineTo(cx - s, cy); close() }
        onDrawBehind {
            drawRect(night)
            drawRoundRect(panel, androidx.compose.ui.geometry.Offset(w * 0.03f, 3f * u), androidx.compose.ui.geometry.Size(w * 0.94f, h - 6f * u), androidx.compose.ui.geometry.CornerRadius(5f * u))
            drawRect(StyleBible.LapisBlue, sq.topLeft, sq.size); pen.stroke(this, frame); pen.fill(this, leaves)
            pen.stroke(this, rule)
            drawRect(rubric, androidx.compose.ui.geometry.Offset(w * 0.26f, h * 0.56f), androidx.compose.ui.geometry.Size(w * 0.16f, 2.6f * u))
            drawRect(ink.copy(alpha = 0.9f), androidx.compose.ui.geometry.Offset(w * 0.45f, h * 0.56f), androidx.compose.ui.geometry.Size(w * 0.17f, 2.6f * u))
            drawRect(raised, androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.3f), androidx.compose.ui.geometry.Size(w * 0.1f, h * 0.4f))
            drawPath(loz, lapis)
        }
    })
}
