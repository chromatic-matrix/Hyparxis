package net.magnum.suite

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*

/** The drawn emblem of each destination in the bar. Plain geometry, no sacred script; a halo marks the selected one. */
@Composable
fun NavEmblem(a: Area, selected: Boolean, hour: Pair<Float, Color>? = null) {
    val col = if (selected) Gold else Soft
    Canvas(Modifier.size(30.dp)) {
        val c = center; val r = size.minDimension / 2; val w = 1.6.dp.toPx()
        if (selected) drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.35f), Color.Transparent), c, r), r, c)
        when (a) {
            Area.TODAY -> { hour?.let { (f, hc) -> drawCircle(hc.copy(alpha = 0.25f), r * 0.95f, c, style = Stroke(w * 1.4f))
                    drawArc(hc, -90f, 360f * f, false, Offset(c.x - r * 0.95f, c.y - r * 0.95f), Size(r * 1.9f, r * 1.9f), style = Stroke(w * 1.6f)) }
                drawCircle(if (hour != null) hour.second else col, r * 0.32f, c, style = Stroke(w)); drawCircle(col, r * 0.1f, c)
                for (i in 0 until 8) { val t = Math.toRadians(i * 45.0); val a1 = Offset(c.x + (r * 0.48f) * Math.cos(t).toFloat(), c.y + (r * 0.48f) * Math.sin(t).toFloat())
                    val a2 = Offset(c.x + (r * (if (i % 2 == 0) 0.85f else 0.68f)) * Math.cos(t).toFloat(), c.y + (r * (if (i % 2 == 0) 0.85f else 0.68f)) * Math.sin(t).toFloat()); drawLine(col, a1, a2, w) } }
            Area.COSMOS -> { drawCircle(col, r * 0.78f, c, style = Stroke(w)); drawOval(col, Offset(c.x - r * 0.78f, c.y - r * 0.3f), Size(r * 1.56f, r * 0.6f), style = Stroke(w * 0.8f))
                drawLine(col, Offset(c.x, c.y - r * 0.92f), Offset(c.x, c.y + r * 0.92f), w * 0.8f); drawCircle(col, r * 0.14f, Offset(c.x + r * 0.5f, c.y - r * 0.2f)) }
            Area.GRIMOIRE -> { val p = Path(); p.moveTo(c.x, c.y - r * 0.45f); p.lineTo(c.x - r * 0.85f, c.y - r * 0.6f); p.lineTo(c.x - r * 0.85f, c.y + r * 0.5f); p.lineTo(c.x, c.y + r * 0.65f)
                p.lineTo(c.x + r * 0.85f, c.y + r * 0.5f); p.lineTo(c.x + r * 0.85f, c.y - r * 0.6f); p.close(); drawPath(p, col, style = Stroke(w))
                drawLine(col, Offset(c.x, c.y - r * 0.45f), Offset(c.x, c.y + r * 0.65f), w)
                for (i in 0 until 3) { val y = c.y - r * 0.2f + i * r * 0.22f; drawLine(col.copy(alpha = 0.6f), Offset(c.x - r * 0.65f, y - r * 0.04f), Offset(c.x - r * 0.15f, y + r * 0.02f), w * 0.6f)
                    drawLine(col.copy(alpha = 0.6f), Offset(c.x + r * 0.15f, y + r * 0.02f), Offset(c.x + r * 0.65f, y - r * 0.04f), w * 0.6f) } }
            Area.WORKSHOP -> { drawCircle(col, r * 0.8f, c, style = Stroke(w))
                val pts = (0 until 5).map { val t = Math.toRadians(-90.0 + it * 72.0); Offset(c.x + r * 0.8f * Math.cos(t).toFloat(), c.y + r * 0.8f * Math.sin(t).toFloat()) }
                val p = Path(); listOf(0, 2, 4, 1, 3, 0).forEachIndexed { i, k -> if (i == 0) p.moveTo(pts[k].x, pts[k].y) else p.lineTo(pts[k].x, pts[k].y) }; drawPath(p, col, style = Stroke(w * 0.9f)) }
            Area.ARCHIVE -> { val p = Path(); p.moveTo(c.x - r * 0.85f, c.y - r * 0.35f); p.lineTo(c.x, c.y - r * 0.85f); p.lineTo(c.x + r * 0.85f, c.y - r * 0.35f); p.close(); drawPath(p, col, style = Stroke(w))
                for (i in 0 until 4) { val x = c.x - r * 0.6f + i * r * 0.4f; drawLine(col, Offset(x, c.y - r * 0.25f), Offset(x, c.y + r * 0.55f), w) }
                drawLine(col, Offset(c.x - r * 0.9f, c.y + r * 0.7f), Offset(c.x + r * 0.9f, c.y + r * 0.7f), w * 1.3f) }
        }
    }
}

/** A big hall header shared by the Workshop and the Archive: title, motto, guilloche band. */
@Composable
fun HallHero(title: String, motto: String, n: Int) {
    val wall = if (LightPage) null else RealStone.of(if (title == "Archive") "Venus" else "Mars")
    Column(Modifier.fillMaxWidth().then(if (wall != null) Modifier.slab(wall, .58f, false) else Modifier.background(Brush.verticalGradient(listOf(Lapis, Night))).damask(Gold)).statusBarsPadding().padding(top = 14.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        // the art skin: the hall's painted emblem and its name in the illuminated capitals (the plain name stays, hidden, for tests and TalkBack)
        val area = LocalArtArea.current
        if (!PaintedPiece(ArtSkin.areaIconKey(area), 72.dp)) ToolEmblem(n, Gold, 64.dp)
        val painted = illuminatedTitleOn(title)
        Box(Modifier.padding(top = 8.dp), contentAlignment = Alignment.Center) {
            Text(title, color = Ink, fontSize = 26.sp, fontFamily = TitleFont, modifier = Modifier.hiddenIf(painted))
            if (painted) IlluminatedTitle(title, 38.dp, semantic = false) }
        Text(motto, color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp, vertical = 4.dp))
        GuillocheBand(Gold, Modifier.padding(horizontal = 24.dp, vertical = 6.dp), height = 8.dp)
    }
}

/** A square tile with an emblem: used in two-column grids in the Workshop and the Archive. */
@Composable
fun EmblemTile(title: String, line: String, n: Int, mark: String, modifier: Modifier = Modifier, id: String? = null, onClick: () -> Unit) {
    // Art skin (ui ArtSkin.kt): a picture tile from the pack, chosen for the tool (by id, then title, then the area's own picture)
    if (artSkinOn()) { val w = ArtSkin.toolWork(id ?: title, LocalArtArea.current) ?: ArtSkin.toolWork(title, "workshop")
        // the tool's own painted tile (batch 2) is its emblem where one exists for the id; otherwise the painted icon as before
        val tile = toolTilePicture(id)
        if (w != null) { ArtTile(w.key, title, line, onClick, modifier, mark, icon = id?.let { ArtSkin.toolIconKey(it) }, emblemPath = tile?.path); return } }
    // Each room is a lancet doorway (Portals.kt): its star of n points, its mark, a walking light and a gold flash on entry
    val walk by portalMotion()
    PortalDoor(Portal(title, line, mark, n.coerceAtLeast(3), onClick = onClick), Gold, walk, ((title.hashCode() and 0xffff) % 997) / 997f, modifier.padding(5.dp))
}

data class Tool(val id: String, val title: String, val line: String, val n: Int, val mark: String)

object WorkshopState { val tool = mutableStateOf<String?>(null); val planet = mutableStateOf("Sun"); fun reset() { tool.value = null } }

/** The Workshop: the making tools gathered from the three old apps, each opening in place with Back to the hall. */
val WORKSHOP_TOOLS = listOf(
    Tool("forge", "Rite designer", "One working from all your books: candle, cord, prayer, talisman and more, timed to the sky and your chart, then written in full", 9, "✦"),
    Tool("oracle", "Oracle", "Eight decks from the tables of your books, the Deck of All Keys first; draw, see the cards of the sky and of your birth", 9, "✧"),
    Tool("shadow", "Shadow work", "Journal, a thirty-day course, spreads and exercises from your shadow-work books, with the books' own safeguards first", 7, "◐"),
    Tool("makes", "The Making Bench", "Everything your books tell you to make: materials, figure, lettering, steps, the book's own drawing, and a picture prompt for each", 7, "⚒"),
    Tool("strength", "Planet strength, three books", "Each planet of your chart and of this hour scored by Lilly, Wilson and Papus side by side, every point with its row", 7, "♃"),
    Tool("claudedoes", "Ask Claude to do it", "Say what you want in plain words; Claude uses the app's own tools (elections, the rite designer, planet strength, your stories, your oracle deck, the day's star parans) and shows each step it took", 7, "✦"),
    Tool("stars", "Stars", "Brady's sixty-four stars: her meaning, the older writers beside her, the book's figures as printed, and each star's place from a modern star list", 7, "✶"),
    Tool("folk", "Old lore", "Grimm's gathering of what was believed and done: 1,688 superstitions, charms with their old words, customs, herb and stone lore, and the lore of today's season. Lore only", 7, "❦"),
    Tool("weave", "The weave of the day", "Five threads on one page: the day's planet and its gods, the stars on the angles, the season's lore, a card of your own deck and a story, with the words they share", 7, "❋"),
    Tool("river", "The river of astrology", "When each technique first appears and who is said to have passed it on, from Campion's history; every borrowing marked attested, judged, disputed or rejected", 6, "≈"),
    Tool("temperament", "Temperament", "The four humours counted from your chart or this hour in eight steps, after Avelar and Ribeiro, every testimony listed", 5, "♁"),
    Tool("nakshatra", "Nakshatras", "The Moon's lunar mansion of India at your birth or now, under four ayanamsas side by side, and the Vimshottari periods, from Dreyer's tables", 3, "☽"),
    Tool("sunstone", "The Sun Stone", "The Aztec Calendar Stone ring by ring: twenty day signs, the Suns before this one in their rival tellings, the five directions, from Alexander", 1, "☼"),
    Tool("vedicday", "The day by Raman's tests", "Tarabala against your birth star, panchaka and Rahu Kala for today, each shown with its sum; a possible expression, never a forecast", 2, "☽"),
    Tool("descent", "The descent", "Ishtar's way down through seven gates and back: one thing taken at each and given back in reverse, with a note at every gate, from Dalley", 8, "▽"),
    Tool("bard", "The Bard's path", "The tale of Ceridwen and Taliesin walked chapter by chapter, and 98 bardic poems with Davies's 1809 readings marked as his conjecture", 9, "♪"),
    Tool("horary", "Horary desk", "Ask one question; the chart of that moment is cast and the books' rules for weighing it are laid out, each with its page. It weighs, it does not decide", 7, "?"),
    Tool("seals", "Your seal", "Medallions, scarabs and rings you painted, cut out to sit on any page; choose one to wear beside every title", 7, "◉"),
    Tool("stones", "The casting cloth", "Eight planet stones thrown on the twelve houses, a yes or no by distance, a date on the wheel of the year, and 250 stones with their lore", 8, "◍"),
    Tool("scarabs", "The thirty scarabs", "An Egyptian oracle: the seal of today's lunar day, a cast from the pouch in five layouts, and each scarab for love, money, work, family and spirit", 7, "𓆣"),
    Tool("celtic", "Letters of the Celts", "Write a word in Ogham or hide it in seven ciphers, the twenty-five trees, and the bards' Coelbren staves cast, counted and drawn as a sigil", 8, "᚛"),
    Tool("galdr", "Galdrs of the Edda", "Thirty-eight chants of the Poetic Edda in Old Norse, chosen by need, with a ring to count them", 7, "ᚷ"),
    Tool("greatwork", "The Great Work", "Twelve stages of alchemy under twelve signs with the Sun's place now, the seven inner stars by colour and note, and Goddard's tower step by step", 9, "🜍"),
    Tool("who", "The families of the gods", "Any god or hero in any spelling: the family drawn as a tree, how any two are related, and which gods of every people hold one office", 8, "⚭"),
    Tool("hourwall", "Wallpaper of the hour", "Your talisman or oracle card of the ruling planet as your phone's wallpaper, changing by itself with each planetary hour", 7, "◐"),
    Tool("myths", "Stories and gods", "The myths of your books told one by one, the gods behind today's planet, and the gods your chart puts first, each with its rule", 7, "☽"),
    Tool("powers", "Who answers this need", "The rites of sixteen angel, spirit and word books, found in plain words by what each is for; the angel of any degree; and the three-of-nine rule of Secret Angel Magick", 7, "✧"),
    Tool("secrets1796", "Secrets of 1796", "The Heptacle turned to your day with 59 psalm verses for needs, the seven night angels, and the Book of Fate with 112 answers", 7, "✡"),
    Tool("daytables", "Hours and letters of the days", "The Key of Solomon's 24 hours with names and angels (corrected), the seven day letters with their squares, and casting a number", 7, "☉"),
    Tool("treasury", "The Treasury", "Shrines of the spheres, sacred things and holy places made for this app, each with its sources and its checked inscription", 7, "❖"),
    Tool("brand49", "The forty-nine rites", "Brand's Enochian course rite by rite, each with its sigil from your own copy, paced as his book says", 7, "⊞"),
    Tool("banners", "Names of the month and hour", "The turned Name and gold seal of the Sun's sign, its morning working, and the angel and Names of this hour", 7, "✡"),
    Tool("adjure", "Adjuration maker", "Choose a purpose, the Names of God and the angels, and it writes the Hebrew call with how to say it and what it means", 7, "א"),
    Tool("angelic", "Angelic word finder", "Dee's Angelic (Enochian) words in your two dictionaries, either way round, each with its book and page", 5, "⌖"),
    Tool("squares", "Square maker", "A magic square for any name or number in four elemental forms, and the angel and jinn of a number", 7, "▦"),
    Tool("talisman", "Talisman designer", "Planetary talismans: square, seal, character and the time to make it", 6, "☉"),
    Tool("circle", "Heptameron circle", "The circle for today: day, season, angels, winds and hour", 7, "✠"),
    Tool("telesmatic", "Telesmatic images", "Angelic figures built letter by letter from a Hebrew name", 5, "א"),
    Tool("amulets", "Amulets", "Planetary amulets and phylacteries from the books", 8, "♀"),
    Tool("plate", "Sacred plate composer", "Frame, exact geometry, planetary square and psalm rings, saved as an image", 12, "✡"),
    Tool("arssacra", "Ars Sacra", "Symbols, decans in rival sources, Tree colours and the 72 triads from your lab", 11, "❖"),
    Tool("geolab", "Sacred geometry lab", "Thirty-one constructions drawn one step at a time", 10, "△"),
    Tool("sacarch", "Sacred architecture", "Temples, pyramids, cathedrals and acoustics: established, claimed, quarantined", 9, "⌂"),
    Tool("angels", "Angels", "672 entries: find by name, planet, day or sign; the angel for a date", 8, "✧"),
    Tool("kemet", "Kemet", "Egyptian temple calendar, hours, ceremonies and Neteru from Clark", 9, "☥"),
    Tool("mined", "In your books", "Every mined name, table and correspondence by book, and where sources disagree", 12, "❦"),
    Tool("mytalismans", "My talismans", "Your own talismans, amulets and sigil plates: gaze, wallpaper, and the statement sigil bench", 7, "✦"),
    Tool("genii", "Genii", "The 72 genii of Janos: the genius of the moment, your three, the wheel and The 144 side by side", 9, "✡"),
    Tool("temple", "The working temple", "Perform rites with your own hands: turn to the quarters, light the candles, trace the stars in flame, vibrate the Names", 9, "☩"),
    Tool("readysigils", "Ready sigils", "152 statements for every need, each reduced to its exact sigil, on its own plate", 7, "✦"),
    Tool("hypersigils", "Hypersigils", "One wish told in five plates, with your own sigil engraved in each and your story kept beside it", 7, "✺"),
    Tool("visions", "What you see", "The angels, spirits and gods as the books describe them, and each step of the rites, for the inner eye", 3, "◉"),
    Tool("godform", "God-forms", "Take on the form of a god step by step, with the picture, a count for the Name, and the way back out", 9, "☥"),
    Tool("abramelin18", "The eighteen months", "The Abramelin operation in full: your dates, each day's list with sun times, the steps, and two editions side by side", 9, "☉"),
    Tool("namesofhour", "Names of this hour", "Ganell 1346: the name of every thing at this moment, 65 spirits by quarter, and the Hebrew letter wheel", 9, "☿"),
    Tool("heptarchia", "Heptarchia", "Dee's seven Kings and Princes: who rules now, by goal, and the nine-phase working", 8, "✠"),
    Tool("psalmamulet", "Psalm amulets", "Swart Part 2: psalm uses, Names, Atbash, Albam and Achas Beta, counted recitation", 9, "ש"),
    Tool("geomancy", "Geomancy workbench", "Greer: cast and read a chart, the talisman checker with warnings first, the course", 9, "⁘"),
    Tool("runebuilder", "Rune builder", "Kelly: the 24 runes and songs, bind runes, the Helm of Awe, breath pacer", 8, "ᚱ"),
    Tool("cube", "Cube of Space", "The Hebrew letters on faces, edges and centre", 4, "◇"),
    Tool("recite", "Recitation", "Prayers, calls and hymns read aloud, with counters", 9, "☽"),
    Tool("audio", "Audio studio", "Tones, drones and planetary chords", 7, "♪"),
    Tool("scrying", "Scrying", "Mirror, crystal and flame, with a session log", 3, "◉"),
    Tool("armillary", "Armillary sphere", "The heavenly circles in three dimensions", 6, "⊕"),
    Tool("astrotools", "Astrological tools", "Lots, dignities, returns and other calculators", 8, "♃"),
    Tool("practice", "Original practice pages", "The old web pages, kept until every feature is native", 9, "☿"),
    Tool("longgallery", "The Long Gallery", "Walk through candle-lit halls of every painting; stand before one, open it, light it, read about it", 9, "⛩"),
    Tool("gallery", "Sacred art gallery", "Museum works and painted plates behind the app's look: view, read the credits, use one as a tab's backdrop", 9, "❖"),
)

/** The practice tools moved from the old web pages into the app (habits, counter, palace, hours, timeline, planets). */
val PRACTICE_TOOLS = listOf(
    Tool("regna", "Septem Regna", "The seven planetary realms: throne, gems, garden, beasts, metal, music, hours", 7, "♔"),
    Tool("spellbook", "Formularium", "The spellbook: Illes' spells by need, material and tradition, each scored for this hour", 8, "✶"),
    Tool("praesidium", "Praesidium", "Protection, warding and cleansing from Shippey's handbook, each scored for this hour", 5, "✠"),
    Tool("portae", "Portae Angelicae", "The four quarters: archangels, names, elements, Kerubs; align to the room", 4, "✚"),
    Tool("habits", "Habits", "The thirteen daily practices, streaks, 90-day map and analytics", 9, "✓"),
    Tool("counter", "Counter", "Mantras, names and affirmations, with a goal and haptic rounds", 8, "◎"),
    Tool("palace", "Memory palace", "The method of loci: rooms, items, images and a recall walk", 4, "⌂"),
    Tool("visualpalaces", "Visual memory palaces", "Twenty-one painted places to walk, five landmarks each, with your own things to remember", 9, "⌂"),
    Tool("living", "Living pictures", "Flames, water, smoke and halls to gaze into, full screen, with a timer", 8, "◉"),
    Tool("findhour", "Find an hour", "The next hours of any planet, and a study timer", 7, "⌛"),
    Tool("timeline", "Timeline", "Elections, lunations, ingresses and stations ahead", 6, "⟿"),
    Tool("graph", "Correspondence graph", "Where the planets' tables share a word; copy as outline or mind map", 7, "✶"),
    Tool("florilegium", "Florilegium", "Prayers, hymns and rites by purpose: consecration to closing", 9, "✝"),
    Tool("herbal", "Herbal", "Cunningham's herbs by planet, element, gender and power, with cautions", 7, "✿"),
    Tool("seven", "The seven planets", "Theme, intent, prayer, mantra, mudra and practices for each day", 7, "☉"),
)

/** Every tool of the hall, and the order they are shown in: by what they are for. A tool in no group falls under "More". */
val ALL_TOOLS: List<Tool> get() = WORKSHOP_TOOLS + PRACTICE_TOOLS
/* Owner, 24 Dec 2026: "Yes option 5". Five halls by what one wants to do; the painted tiles, ornament and pictures are as before. */
val WORKSHOP_GROUPS = listOf(
    "Make" to listOf("claudedoes", "seals", "forge", "makes", "talisman", "mytalismans", "hourwall", "squares", "amulets", "psalmamulet", "plate", "circle", "telesmatic", "readysigils", "hypersigils", "runebuilder", "audio", "spellbook", "herbal"),
    "Time" to listOf("weave", "banners", "findhour", "vedicday", "daytables", "secrets1796", "namesofhour", "seven", "timeline", "abramelin18", "habits", "counter"),
    "Chart" to listOf("strength", "temperament", "nakshatra", "stars", "horary", "astrotools", "armillary"),
    "Call" to listOf("adjure", "powers", "angels", "genii", "brand49", "heptarchia", "angelic", "portae", "regna", "godform", "temple", "recite", "galdr", "praesidium", "florilegium"),
    "Study" to listOf("myths", "who", "greatwork", "descent", "bard", "river", "sunstone", "folk", "mined", "kemet", "arssacra", "geolab", "sacarch", "cube", "graph", "palace", "visualpalaces", "practice", "treasury", "longgallery", "gallery", "living"),
    "Divine" to listOf("oracle", "stones", "scarabs", "celtic", "geomancy", "scrying", "visions", "shadow"))

@Composable
fun WorkshopScreen(act: ComponentActivity, refresh: () -> Unit) {
    var tool by WorkshopState.tool
    val back = { tool = null }
    val actx = androidx.compose.ui.platform.LocalContext.current
    tool?.let { id ->
        LaunchedEffect(id) { WorkshopKept.opened(actx, id) }
        BackHandler { tool = null }
        CompositionLocalProvider(LocalToolPicture provides id) {   // the tool's painted tile heads its screen (TopBar; art skin only)
        when (id) {
            "talisman" -> TalismanScreen(Gold, back)
            "circle" -> HeptameronCircleScreen(Gold, back)
            "telesmatic" -> TelesmaticScreen(Gold, back)
            "amulets" -> AmuletsScreen(Gold, back)
            "plate" -> PlateComposerScreen(back)
            "arssacra" -> ArsSacraScreen(back)
            "geolab" -> GeometryLabScreen(back)
            "sacarch" -> SacredArchitectureScreen(back)
            "angels" -> AngelsScreen(back)
            "kemet" -> KemetScreen(back)
            "longgallery" -> LongGalleryScreen(back)
            "gallery" -> ArtGalleryScreen(back)
            "mined" -> MinedLibraryScreen(back)
            "mytalismans" -> MyTalismansScreen(back)
            "genii" -> GeniiScreen(back)
            "heptarchia" -> HeptarchiaScreen(back)
            "namesofhour" -> TestimonialScreen(back)
            "godform" -> GodFormScreen(back)
            "visions" -> VisionsScreen(back)
            "temple" -> TempleScreen(back)
            "readysigils" -> ReadySigilsScreen(back)
            "hypersigils" -> HypersigilsScreen(back)
            "forge" -> RiteForgeScreen(back)
            "oracle" -> OracleScreen(back)
            "squares" -> SquareMakerScreen(back)
            "banners" -> BannerScreen(back)
            "adjure" -> AdjurationScreen(back)
            "angelic" -> AngelicWordsScreen(back)
            "brand49" -> BrandRitesScreen(back)
            "treasury" -> TreasuryScreen(back)
            "daytables" -> DayTablesScreen(back)
            "secrets1796" -> SecretsScreen(back)
            "myths" -> MythsScreen(back)
            "who" -> WhoScreen(back)
            "celtic" -> CelticScreen(back)
            "scarabs" -> ScarabScreen(back)
            "stones" -> StoneScreen(back)
            "galdr" -> GaldrScreen(back)
            "greatwork" -> GreatWorkScreen(back)
            "hourwall" -> HourWallScreen(back)
            "strength" -> StrengthScreen(back)
            "stars" -> StarsScreen(back)
            "folk" -> FolkScreen(back)
            "weave" -> WeaveScreen(back)
            "horary" -> HoraryScreen(back)
            "river" -> RiverScreen(back)
            "descent" -> DescentScreen(back)
            "bard" -> BardScreen(back)
            "sunstone" -> SunStoneScreen(back)
            "vedicday" -> VedicDayScreen(back)
            "nakshatra" -> NakshatraScreen(back)
            "temperament" -> TemperamentScreen(back)
            "seals" -> SealScreen(back)
            "claudedoes" -> ClaudeDoesScreen(back)
            "powers" -> PowersScreen(back)
            "makes" -> MakesScreen(back)
            "shadow" -> ShadowWorkScreen(back)
            "abramelin18" -> Abramelin18Screen(back)
            "psalmamulet" -> PsalmAmuletScreen(back)
            "geomancy" -> GeomancyScreen(back)
            "runebuilder" -> RuneBuilderScreen(back)
            "cube" -> CubeOfSpaceScreen(Gold, back)
            "recite" -> RecitationScreen(Gold, back)
            "audio" -> AudioStudioScreen(Gold, back)
            "scrying" -> ScryingScreen(Gold, back) { SuiteNav.library("arcana://ritual/$it") }
            "armillary" -> ArmillaryScreen(Gold, back)
            "astrotools" -> AstroToolsScreen(Gold, back)
            "regna" -> SeptemRegnaScreen(net.magnum.core.CoreDb.get(act), Gold, WorkshopState.planet.value, back)
            "portae" -> PortaeScreen(net.magnum.core.CoreDb.get(act), Gold, back)
            "habits" -> HabitsScreen(Gold, back)
            "counter" -> CounterScreen(Gold, onBack = back)
            "visualpalaces" -> net.magnum.ui.VisualPalacesScreen(Gold, back)
            "living" -> net.magnum.ui.LivingPicturesScreen(Gold, back)
            "palace" -> PalaceScreen(net.magnum.core.CoreDb.get(act), Gold, back)
            "findhour" -> HourFinderScreen(Gold, back)
            "timeline" -> TimelineScreen(Gold, back)
            "seven" -> SevenPlanetsScreen(Gold, back)
            "florilegium" -> FlorilegiumScreen(net.magnum.core.CoreDb.get(act), Gold, back) { WorkshopState.tool.value = "praesidium" }
            "spellbook" -> SpellbookScreen(onBack = back)
            "praesidium" -> PraesidiumScreen(onMesopotamia = { WorkshopState.tool.value = null; SuiteNav.library("arcana://mesopotamia") }, onBack = back)
            "herbal" -> HerbalScreen(net.magnum.core.CoreDb.get(act), Gold, back)
            "graph" -> CorrespondenceGraphScreen(net.magnum.core.CoreDb.get(act), Gold, back)
            "practice" -> Column(Modifier.fillMaxSize()) {
                TopBar("Practice observatory", "Magus practice pages", Gold, back)
                TextButton({ act.startActivity(android.content.Intent(act, net.magus.app.MainActivity::class.java)) }, Modifier.padding(horizontal = 8.dp)) {
                    Text("Open the full practice pages: habits, mantra counter, cycles, analytics, results ledger →", color = Gold, fontSize = 13.sp) }
                Box(Modifier.weight(1f)) { net.magus.app.Observatory(act, refresh) } }
            else -> { tool = null }
        }
        }
        return
    }
    var find by rememberSaveable { mutableStateOf("") }; var pinning by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { WorkshopKept.load(actx) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { HallHero("Workshop", "Make, trace, sound and consecrate. Every tool keeps its sources.", 7) }
        item { androidx.compose.material3.OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Find a tool") }, singleLine = true) }
        val f = find.trim().lowercase()
        if (f.isEmpty()) { val pins = WorkshopKept.pins.value.mapNotNull { id -> ALL_TOOLS.firstOrNull { it.id == id } }; val rec = WorkshopKept.recent.value.filter { it !in WorkshopKept.pins.value }.mapNotNull { id -> ALL_TOOLS.firstOrNull { it.id == id } }.take(4)
            item(key = "kept") { Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { androidx.compose.material3.FilterChip(pinning, { pinning = !pinning }, { Text(if (pinning) "Pinning: tap tools, then tap here" else "★ Pin tools to the top") })
                if (pinning) Text("  Tap a tool to pin or unpin it", color = Soft, fontSize = 12.sp) } }
            listOf("Pinned" to pins, "Lately opened" to rec).filter { it.second.isNotEmpty() }.forEach { (name, tools) ->
                item(key = "k:$name") { Text(name.uppercase(), color = Gold, fontSize = 12.sp, letterSpacing = 3.sp, fontFamily = TitleFont, modifier = Modifier.padding(start = 16.dp, top = 10.dp)) }
                tools.chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) { row.forEach { t -> EmblemTile((if (t.id in WorkshopKept.pins.value) "★ " else "") + t.title, t.line, t.n, t.mark, Modifier.weight(1f), id = t.id) { if (pinning) WorkshopKept.togglePin(actx, t.id) else tool = t.id } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } } } } }
        (if (f.isEmpty()) WORKSHOP_GROUPS.map { (name, ids) -> name to ids.mapNotNull { id -> ALL_TOOLS.firstOrNull { it.id == id } } } + listOf("More" to ALL_TOOLS.filter { t -> WORKSHOP_GROUPS.none { t.id in it.second } })
         else listOf("Found" to ALL_TOOLS.filter { it.title.lowercase().contains(f) || it.line.lowercase().contains(f) })).filter { it.second.isNotEmpty() }.forEach { (name, tools) ->
            item(key = "g:$name") { Text(name.uppercase(), color = Gold, fontSize = 12.sp, letterSpacing = 3.sp, fontFamily = TitleFont, modifier = Modifier.padding(start = 16.dp, top = 10.dp)) }
            tools.chunked(2).forEach { row ->
                item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                    row.forEach { t -> EmblemTile((if (t.id in WorkshopKept.pins.value) "★ " else "") + t.title, t.line, t.n, t.mark, Modifier.weight(1f), id = t.id) { if (pinning) WorkshopKept.togglePin(actx, t.id) else tool = t.id } }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                } }
            }
        }
        if (f.isNotEmpty() && ALL_TOOLS.none { it.title.lowercase().contains(f) || it.line.lowercase().contains(f) }) item { Text("No tool has those words.", Modifier.padding(16.dp), color = Dim) }
        item { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        item { Text("In the Grimoire", color = Gold, fontSize = 13.sp, fontFamily = TitleFont, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
        item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
            EmblemTile("Kameas and sigils", "The seven squares, traced sigils and the Rose Cross", 4, "♄", Modifier.weight(1f)) { SuiteNav.library("arcana://kamea") }
            EmblemTile("Scripts and runes", "Magical alphabets, Hebrew, Greek, runes", 9, "ᚠ", Modifier.weight(1f)) { SuiteNav.library("arcana://lang") }
        } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}


/** The owner's pinned tools and the ones opened lately, kept on the phone (owner: "find anything + favourites + recents"; "make sure the app is organized"). */
object WorkshopKept {
    val pins = mutableStateOf(listOf<String>()); val recent = mutableStateOf(listOf<String>()); private var loaded = false
    private fun sp(ctx: android.content.Context) = ctx.getSharedPreferences("workshop_kept", android.content.Context.MODE_PRIVATE)
    fun load(ctx: android.content.Context) { if (loaded) return; loaded = true; pins.value = (sp(ctx).getString("pins", "") ?: "").split(",").filter { it.isNotBlank() }; recent.value = (sp(ctx).getString("recent", "") ?: "").split(",").filter { it.isNotBlank() } }
    fun opened(ctx: android.content.Context, id: String) { load(ctx); recent.value = (listOf(id) + recent.value.filter { it != id }).take(8); sp(ctx).edit().putString("recent", recent.value.joinToString(",")).apply() }
    fun togglePin(ctx: android.content.Context, id: String) { load(ctx); pins.value = if (id in pins.value) pins.value - id else pins.value + id; sp(ctx).edit().putString("pins", pins.value.joinToString(",")).apply() }
}
