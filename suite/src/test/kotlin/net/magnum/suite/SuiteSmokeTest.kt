package net.magnum.suite

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The merged app really starts: Today computes the day, each area opens, and universal search finds rites, names and figures. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SuiteSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    @Before fun reset() { rule.runOnUiThread { SuiteNav.reset(); SearchState.reset(); TodayState.reset(); AskState.reset() } }

    /** The page's vertical list (Today also has a horizontal chapter strip, which scrolls too). */
    private val vScroll = hasScrollAction() and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)
    private fun seen(t: String) = rule.onAllNodes(hasText(t, substring = true, ignoreCase = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun waitFor(t: String, ms: Long = 60_000) = rule.waitUntil(ms) { seen(t) }

    @Test fun todayShowsTheHourMoonAndPractice() {
        waitFor("Rising degree at the left"); assertTrue(seen("Moon"))
        rule.onNode(vScroll).performScrollToNode(hasText("Today's practice", ignoreCase = true)); assertTrue(seen("Today's practice"))
        rule.onNode(vScroll).performScrollToNode(hasText("Practice journal", ignoreCase = true)); assertTrue(seen("Streak"))
        rule.onNode(vScroll).performScrollToNode(hasText("Mantra", ignoreCase = true)); assertTrue(seen("Mudra"))          // Magus day themes
        rule.onNode(vScroll).performScrollToNode(hasText("Year and season", ignoreCase = true)); assertTrue(seen("Profection year"))
        assertTrue(net.magnum.core.Natal.isSet)   // the private test profile is loaded (never from the code)
    }

    @Test fun everyAreaOpens() {
        waitFor("Rising degree at the left")
        rule.onNodeWithContentDescription("Cosmos").performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Grimoire").performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Workshop").performClick(); waitFor("Rite designer")
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Search everything"); assertTrue(seen("Rooms of the Archive"))
        rule.onNodeWithContentDescription("Today").performClick(); waitFor("Rising degree at the left")
    }

    @Test fun universalSearchFindsRitesNamesAndFigures() {
        val hits = net.magnum.core.CoreDb.get(rule.activity).searchAll("Venus")
        assertTrue(hits.any { it.kind == "Rite" }); assertTrue(hits.any { it.kind == "Name" })
        assertTrue(net.magnum.ui.FigureAtlas.all(rule.activity).any { f -> f.entities.any { it.equals("Venus", true) } || f.caption.contains("Venus", true) })
        assertTrue(net.magnum.core.CoreDb.get(rule.activity).searchAll("Raphael").isNotEmpty())
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Search everything")
        rule.runOnUiThread { SearchState.query.value = "Venus" }
        waitFor("Rites (")
    }

    /** The new shell: the instrument on Today, the planet inspector, a Workshop tool and an Archive room open and come back; old shortcut names still work. */
    @Test fun shellInstrumentWorkshopArchive() {
        waitFor("Rising degree at the left")
        assertTrue(rule.onAllNodes(hasContentDescription("Celestial instrument", substring = true)).fetchSemanticsNodes().isNotEmpty())
        run { var k = 0; while (k < 14 && rule.onAllNodes(hasText("Day of", substring = true)).fetchSemanticsNodes().isEmpty()) { k++; runCatching { rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(k) }; rule.waitForIdle() } }   // newer cards on Today can push the "now" row below the fold
        rule.onAllNodes(hasText("Day of", substring = true)).onFirst().performClick(); waitFor("Search the books")
        rule.runOnUiThread { SuiteNav.reset() }
        rule.onNodeWithContentDescription("Workshop").performClick(); waitFor("Workshop"); rule.onNode(vScroll).performScrollToNode(hasText("Memory palace", substring = true, ignoreCase = true)); rule.onNode(vScroll).performScrollToIndex(0)
        rule.runOnUiThread { WorkshopState.tool.value = "cube" }; rule.waitForIdle()
        rule.runOnUiThread { WorkshopState.tool.value = null }; waitFor("Rite designer")
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Rooms of the Archive")
        rule.runOnUiThread { ArchiveState.room.value = "variants" }; rule.waitForIdle()
        rule.runOnUiThread { ArchiveState.room.value = null }; waitFor("Rooms of the Archive")
        assertTrue(Area.of("SKY") == Area.COSMOS && Area.of("LIBRARY") == Area.GRIMOIRE && Area.of("PRACTICE") == Area.WORKSHOP && Area.of("SEARCH") == Area.ARCHIVE)
    }

    /** Tables of the books: extracted tables are in the database, a Key Scale row compares across sources, the room opens; the observatory computes any moment. */
    @Test fun bookTablesAndObservatory() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        val books = core.bookTableBooks(); assertTrue(books.size >= 5)
        assertTrue(books.any { it[0] == "ARCHIVE-BOOK-REF-0001" })
        val row = core.bookTableRowsByKey("11"); assertTrue(row.isNotEmpty() && row.all { it.second.first().trim() == "11" })
        assertTrue(core.bookTableSearch("Venus").isNotEmpty())
        val sky = net.magnum.ui.computeSky(net.magnum.core.AstroEngine(), java.time.ZonedDateTime.now().plusDays(3))!!
        assertTrue(sky.lons.size == 7 && sky.hours.size == 24 && "Sun" !in sky.retro && "Moon" !in sky.retro)
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Rooms of the Archive")
        rule.runOnUiThread { ArchiveState.room.value = "tables" }; waitFor("Tables of the books")
        rule.runOnUiThread { ArchiveState.room.value = null }; waitFor("Rooms of the Archive")
    }

    /** The old pages' data moves copy-first: habits merge without overwriting, palaces and minutes arrive, ledger entries become journal entries once. */
    @Test fun webDataImportAndPracticeTools() {
        val ctx = rule.activity
        net.magnum.core.Habits.set(ctx, java.time.LocalDate.parse("2026-11-02"), "dawn", 1)          // native value that must survive
        val raw = org.json.JSONObject()
            .put("mp.habits", """{"2026-11-02":{"dawn":2,"study":2},"2026-11-03":{"bed":1}}""")
            .put("mp.mins", """{"2026-11-02":25}""")
            .put("cosmos.palaces", """{"Test palace":[{"l":"Door","i":"Kether","m":"a white light"}]}""")
            .put("mp.ledger", """[{"d":"2026-11-01","p":"Jupiter","m":"Talisman","i":"Synthetic intent","r":"went well","s":4,"rd":"2026-11-20"}]""")
        val r1 = net.magnum.core.WebImport.apply(ctx, raw)
        assertTrue(r1.ledger == 1 && r1.palaces == 1 && r1.minutesDays == 1 && r1.habitsDays == 2)
        val h = net.magnum.core.Habits.all(ctx)
        assertTrue(net.magnum.core.Habits.value(h, java.time.LocalDate.parse("2026-11-02"), "dawn") == 1)     // not overwritten
        assertTrue(net.magnum.core.Habits.value(h, java.time.LocalDate.parse("2026-11-02"), "study") == 2)
        assertTrue(net.magnum.core.Palaces.loci(net.magnum.core.Palaces.all(ctx), "Test palace").first().item == "Kether")
        val j = net.magnum.core.PracticeLog.all(ctx).first { it.title == "Jupiter: Talisman" }
        assertTrue(j.outcome.contains("rating 4/5") && j.notes.contains("Synthetic intent"))
        assertTrue(net.magnum.core.WebImport.apply(ctx, raw).ledger == 0)                                 // idempotent
        assertTrue(java.io.File(ctx.filesDir, "web_storage_backup.json").exists())
        rule.onNodeWithContentDescription("Workshop").performClick(); waitFor("Workshop")
        listOf("habits", "counter", "palace", "findhour", "timeline", "seven", "graph", "herbal", "florilegium", "regna", "portae").forEach { t ->
            rule.runOnUiThread { WorkshopState.tool.value = t }; rule.waitForIdle() }
        rule.runOnUiThread { WorkshopState.tool.value = "habits" }; waitFor("Dawn adoration")
        rule.runOnUiThread { WorkshopState.tool.value = "graph" }; waitFor("Copy as outline")
        val data = net.magnum.core.CHALDEAN.associateWith { net.magnum.core.CoreDb.get(ctx).planetAttrs(it) }
        assertTrue(net.magnum.ui.CorrGraph.edges(data, "Incense").isNotEmpty())
        assertTrue(net.magnum.ui.CorrGraph.mermaid("Venus", data.getValue("Venus")).startsWith("mindmap"))
        val herbs = net.magnum.ui.Herbal.plants(net.magnum.core.CoreDb.get(ctx).bookTables(net.magnum.ui.Herbal.BOOK).firstOrNull { it.title.startsWith("Plant entries") })
        assertTrue(herbs.size > 400 && herbs.any { it.name == "Agrimony" && it.planet == "Jupiter" })
        val lv = net.magnum.ui.Herbal::level
        assertTrue(lv("G | safe") == 0 && lv("none printed") == 0 && lv("Leaf: G") == 0 && lv("Poison P V") == 2 && lv("D+ X") == 2 && lv("P K") == 1 && lv("Sk") == 1)
        assertTrue(herbs.count { lv(it.toxicity) == 2 } in 30..120)
        val core = net.magnum.core.CoreDb.get(ctx)
        assertTrue(core.ritual("RIT-002")?.name?.contains("Pentagram") == true)
        val c0 = androidx.compose.ui.geometry.Offset(500f, 500f)
        assertTrue(net.magnum.ui.Portae.gateAt(androidx.compose.ui.geometry.Offset(500f, 190f), c0, 500f, 0f)?.dir == "East")       // top = East
        assertTrue(net.magnum.ui.Portae.gateAt(androidx.compose.ui.geometry.Offset(810f, 500f), c0, 500f, 0f)?.dir == "South")      // right = South
        assertTrue(net.magnum.ui.Portae.gateAt(androidx.compose.ui.geometry.Offset(810f, 500f), c0, 500f, 90f)?.dir == "East")      // turned 90° clockwise
        val filled = net.magnum.ui.Florilegium.DIVISIONS.count { core.ritualsMatching(it.words, 5).isNotEmpty() }
        assertTrue("divisions with rites: $filled", filled >= 15)
        rule.runOnUiThread { WorkshopState.tool.value = "herbal" }; waitFor("Agrimony")
        rule.runOnUiThread { WorkshopState.tool.value = null }; waitFor("Rite designer")
    }

    /** The 144 (Moone): 72 pairs in the book's order, the enn names its spirit, and the pair shows on a Goetia spirit's page in the Grimoire. */
    @Test fun the144Pairs() {
        val all = net.magnum.ui.The144.all(rule.activity); assertTrue(all.size == 72)
        assertTrue(all.first().goetia == "Bael" && all.first().shem == "Vehuiah" && all.last().goetia == "Andromalius" && all.last().shem == "Mumiah")
        assertTrue(all.first().enn.contains("Ba") && all[2].enn.contains("Vassago"))
        assertTrue(net.magnum.ui.booksRecitations(rule.activity).count { it.book == net.magnum.ui.The144.SOURCE } == 144)
        rule.onNodeWithContentDescription("Grimoire").performClick(); rule.waitForIdle()
        rule.runOnUiThread { net.magnum.arcana.ArcanaNav.req.value = net.magnum.arcana.Screen.Spirit(1) }; waitFor("Enn of Bael")
        assertTrue(seen("Vehuiah"))
        // 0.40 timing advisor on a rite page, and the printed-pages section
        val rite = net.magnum.core.CoreDb.get(rule.activity).rituals().first { it.record != null }
        rule.runOnUiThread { SuiteNav.library("arcana://ritual/" + rite.id) }; waitFor("Timing now")
        rule.onNodeWithContentDescription("Today").performClick(); waitFor("Rising degree at the left")
        rule.onNode(vScroll).performScrollToNode(hasText("Best rites now", ignoreCase = true)); assertTrue(seen("Best rites now"))
    }

    /** The suite carries every asset the three apps ship (Arcana's tarot and scripts, Magus's own files). */
    @Test fun carriesAllThreeAppsAssets() {
        val a = rule.activity.assets
        listOf("tarot", "enochian", "scripts", "figures", "pentacles").forEach { assertTrue(it, (a.list(it) ?: emptyArray()).isNotEmpty()) }
        listOf("symbols.json", "abramelin.json", "cosmos.html", "pd_texts.json", "goetic_quinances.json", "core.sqlite.gzdb", "program_days.json", "ls_export.html", "the144.json", "the144/g_01.webp", "the144/s_72.webp").forEach { f -> assertTrue(f, runCatching { a.open(f).close() }.isSuccess) }
    }

    /** Practice journal: logging stamps the sky; the ritual player reads repetition counts and minutes from a step's words. */
    @Test fun practiceJournalAndPlayerCues() {
        val e = net.magnum.core.PracticeLog.log(rule.activity, "Lesser Banishing Ritual of the Pentagram", null, 10, 2, 4)
        assertTrue(e.hourRuler.isNotBlank() && e.moonSign.isNotBlank())
        assertTrue(net.magnum.core.PracticeLog.all(rule.activity).any { it.title.startsWith("Lesser Banishing") })
        assertTrue(net.magnum.ui.StepCues.reps("Vibrate the name seven times") == 7 && net.magnum.ui.StepCues.reps("Knock thrice") == 3 && net.magnum.ui.StepCues.reps("Repeat 72 times") == 72)
        assertTrue(net.magnum.ui.StepCues.minutes("Meditate for 5 minutes on the flame") == 5 && net.magnum.ui.StepCues.reps("Face east") == null)
        rule.runOnUiThread { TodayState.journal.value = true }; waitFor("Log a session")
    }

    /** Icon choice switches the enabled launcher alias. */
    @Test fun appIconChoice() {
        net.magnum.suite.SuiteIcons.choose(rule.activity, "IconMoon"); assertTrue(net.magnum.suite.SuiteIcons.current(rule.activity) == "IconMoon")
        net.magnum.suite.SuiteIcons.choose(rule.activity, "IconHexagram"); assertTrue(net.magnum.suite.SuiteIcons.current(rule.activity) == "IconHexagram")
    }

    /** Meaning search on the phone finds rites without the exact words; Ask your books retrieves cited passages and opens safely. */
    @Test fun meaningSearchAndAskYourBooks() {
        val m = net.magnum.core.Meaning.get(rule.activity)
        assertTrue(m.search("keep evil spirits away", 10, setOf("Rite")).isNotEmpty())
        val ps = Assistant.retrieve(rule.activity, "protection against enemies", 3000)
        assertTrue(ps.isNotEmpty() && ps.all { it.source.isNotBlank() } && ps.sumOf { it.text.length } <= 3200)
        val p = Assistant.prompt("protection against enemies", ps); assertTrue(p.contains("[1]") && p.contains("Never invent a source"))
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Search everything")
        rule.runOnUiThread { SearchState.query.value = "keep evil spirits away" }; waitFor("Close in meaning")
        rule.runOnUiThread { SearchState.ask.value = true }; waitFor("Ask your books"); assertTrue(seen("On this phone"))
    }

    /** Grimoire lists keep their traditional order; doors and chips replaced text links; the observatory lives once, on Today. */
    @Test fun traditionalOrderAndDoors() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        assertEquals(listOf("Bael", "Agares", "Vassago"), core.entitiesInOrder("GOE").take(3).map { it.name })
        assertEquals(listOf("Aleph", "Beth", "Gimel"), core.entitiesInOrder("HEB").take(3).map { it.name })
        assertEquals(listOf("Aries I", "Aries II", "Aries III", "Taurus I"), core.entitiesInOrder("DEC").take(4).map { it.name })
        assertEquals("Pisces III", core.entitiesInOrder("DEC").last().name)
        assertEquals((1..72).toList(), core.entitiesInOrder("SHM").map { it.name.substringBefore(' ').toInt() })
        waitFor("Rising degree at the left"); rule.onNode(vScroll).performScrollToNode(hasText("Travel in time")); rule.onNodeWithText("Travel in time").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); waitFor("Back to now")
        rule.onNodeWithText("+1 d").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); waitFor("ahead")
        rule.onNodeWithContentDescription("Cosmos").performClick(); waitFor("Workings for your chart")
        assertTrue(rule.onAllNodesWithText("Observatory").fetchSemanticsNodes().isEmpty())
        rule.runOnUiThread { SuiteNav.library("arcana://kind/GOE") }; waitFor("Goetia")
    }

    /** Newly mined books arrive as working rooms: Praesidium in the Workshop, the Occult Glossary in the Archive, Mesopotamia in the Grimoire. */
    @Test fun protectionGlossaryAndTemples() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        assertTrue(core.bookTables(net.magnum.ui.PRAESIDIUM_ID).any { it.title.contains("method", true) && it.rows.size >= 10 })
        val g = net.magnum.ui.glossEntries(core.bookTables(net.magnum.ui.GLOSSARY_ID).first { it.title.contains("Glossary", true) })
        assertTrue(g.size >= 250); assertTrue(g.any { it.term == "Absolute" && "Moksha" in it.seeAlso })
        assertTrue(core.bookTables("ARCHIVE-BOOK-REF-0012").size >= 15)
        waitFor("Rising degree at the left"); rule.runOnUiThread { WorkshopState.tool.value = "praesidium"; SuiteNav.area.value = Area.WORKSHOP }; waitFor("METHODS")
        rule.runOnUiThread { WorkshopState.tool.value = null; ArchiveState.room.value = "glossary"; SuiteNav.area.value = Area.ARCHIVE }; waitFor("Absolute")
        rule.runOnUiThread { SuiteNav.library("arcana://mesopotamia") }; waitFor("Tabulae Mesopotamiae")
    }

    /** Search reaches the glossary and the books' tables; Florilegium rites carry their timing score; the Queen scale reads from Liber 777. */
    @Test fun searchGlossaryTablesAndTiming() {
        waitFor("Rising degree at the left")
        rule.runOnUiThread { SearchState.query.value = "Venus"; SuiteNav.area.value = Area.ARCHIVE }; waitFor("Rites ("); Thread.sleep(1500); rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("In the books' tables", substring = true))
        rule.runOnUiThread { SearchState.query.value = ""; WorkshopState.tool.value = "florilegium"; SuiteNav.area.value = Area.WORKSHOP }; waitFor("Protectio")
        rule.onNodeWithText("Protectio").performClick(); waitFor("Gathered by")
        // the scores the division shows (rendered in the screenshot test): every gathered rite gets one
        val core = net.magnum.core.CoreDb.get(rule.activity); val sky = net.magnum.core.RitualTiming.skyAt(net.magnum.core.AstroEngine(), java.time.ZonedDateTime.now())
        val rites = core.ritualsMatching(listOf("protect", "banish", "defen", "ward off")); assertTrue(rites.size >= 5)
        assertTrue(rites.all { r -> net.magnum.core.RitualTiming.score(r.name, r.family, r.timing, "", sky).total in 0..100 })
        val q = net.magnum.core.TreeOfLife.swatch("Sky blue"); assertTrue(q.colors.isNotEmpty())
        val sp = net.magnum.ui.spiritEntries(core.bookTables(net.magnum.ui.SPIRITS_ID).first { it.title.startsWith("Spirits") })
        assertTrue(sp.size >= 1300); assertTrue(sp.any { it.name == "Aatxe" && it["page"] == "161" })
    }

    @Test fun minedNotesReadAsText() {
        assertEquals("correspondences Venus · Aphrodite/Venus: love", readableDetail("correspondences …{\"entity\": \"Venus\", \"key\": \"reading\", \"value\": \"Aphrodite/Venus: love\""))
        assertEquals("plain line", readableDetail("plain line"))
    }

    /** The calligraphy's divine names are Liber 777 col. V rows 3-9 as stored (row 8 differs only by the transposed letters noted in the code). */
    @Test fun sacredNamesMatchLiber777() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        val rows = mapOf("Saturn" to "3", "Jupiter" to "4", "Mars" to "5", "Sun" to "6", "Venus" to "7", "Mercury" to "8", "Moon" to "9")
        rows.forEach { (p, k) -> val v = core.t777Row(k).first { it[0] == "V" }[2]
            if (p == "Mercury") assertEquals("אלהים בצאות", v) else assertEquals(net.magnum.ui.SacredNames.HEBREW[p], v) }
        assertEquals("Moon", core.hymns().first { it[0] == "9" }[9])
    }

    @Test fun esotericaDictionary() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        val a = net.magnum.ui.esoArticles(core.bookTables(net.magnum.ui.ESOTERICA_ID).first { it.title == "Articles" })
        assertTrue(a.size >= 300); assertTrue(a.any { it.headword.startsWith("Abellio") && it.refs.isNotEmpty() })
        waitFor("Rising degree at the left"); rule.runOnUiThread { ArchiveState.room.value = "esoterica"; SuiteNav.area.value = Area.ARCHIVE }; waitFor("ARTICLES")
    }

    @Test fun miningLedger() {
        val m = net.magnum.ui.MiningStatus.load(rule.activity)!!; assertTrue(m.first >= 1000 && m.second >= 100 && m.third.count { it.mined } == m.second)
        waitFor("Rising degree at the left"); rule.runOnUiThread { ArchiveState.room.value = "ledger"; SuiteNav.area.value = Area.ARCHIVE }; waitFor("BOOKS")
    }

    @Test fun spellbook() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        val sp = net.magnum.ui.spells(core.bookTables(net.magnum.ui.SPELLS_ID).first { it.title == "Spells" })
        assertTrue(sp.size >= 4500); assertTrue(sp.any { it.withheld }); assertTrue(sp.first().materials.isNotEmpty())
        val mi = core.bookTables(net.magnum.ui.SPELLS_ID).first { it.title == "Materials index" }; val ic = mi.cols.indexOf("cautions")
        assertTrue("poisonous materials are flagged", ic >= 0 && mi.rows.any { it.getOrNull(ic)?.contains("poison", true) == true })
        waitFor("Rising degree at the left"); rule.runOnUiThread { WorkshopState.tool.value = "spellbook"; SuiteNav.area.value = Area.WORKSHOP }; waitFor("SPELLS")
    }

    @Test fun occultSciencesAndSumerian() {
        val core = net.magnum.core.CoreDb.get(rule.activity)
        val ts = core.bookTables(net.magnum.ui.OCCULT_SCIENCES_ID)
        val arts = net.magnum.ui.occArticles(ts.first { it.title == "Articles" }); assertTrue(arts.size >= 100); assertTrue("completeness ruling (13 Dec): only the builder's limit may be withheld", arts.count { it.withheld } <= 3)
        assertTrue(net.magnum.ui.occRules(ts.first { it.title == "Computable rules" }).size >= 20)
        val lex = net.magnum.ui.sumerianWords(core.bookTables(net.magnum.ui.SUMERIAN_ID).first { t -> t.cols.any { it.equals("headword", true) } })
        assertTrue(lex.size >= 1000); assertTrue(lex.any { it.gloss.contains("temple", true) })
    }

    @Test fun goetiaConcordance() {
        val ts = net.magnum.core.CoreDb.get(rule.activity).bookTablesTitled("Spirits")
        val bael = net.magnum.ui.goetiaEntries(ts, 1)
        assertTrue("at least three books describe spirit 1", bael.size >= 3); assertTrue(bael.any { it.name.contains("Bael", true) })
        assertTrue(net.magnum.ui.goetiaEntries(ts, 72).isNotEmpty())
    }
}
