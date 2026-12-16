package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** The daily sets and the browser filter on an invented library (no book is read). Classification and the exclusion of harmful
 *  workings are tested on the generator itself: tools/test_gen_daily_practice.py. */
class DailyPracticeTest {
    private fun item(id: String, kind: String, family: String = "unclear", time: Set<String> = emptySet(), len: Int? = 3, planets: Set<String> = emptySet(),
                     weekdays: Set<String> = emptySet(), moon: Set<String> = emptySet(), flags: Set<String> = emptySet(), level: String = "", chars: Int = 0, count: Int? = null) =
        DailyPractice.Item(id, kind, family, "Item $id", timeOfDay = time, lengthMin = len, planets = planets, weekdays = weekdays, lunarPhases = moon,
            flags = flags, safetyLevel = level, book = "Invented Book", page = "12", textChars = chars, count = count)

    private val lib: List<DailyPractice.Item> = buildList {
        val kinds = listOf("prayer" to "thanks", "breath" to "fourfold and rhythmic", "affirmation" to "courage", "meditation" to "visualisation", "posture" to "asana",
            "relaxation" to "body scan", "routine" to "evening review", "autosuggestion" to "bedtime formula", "chant" to "mantra")
        for ((k, f) in kinds) for (i in 1..12) add(item("$k-$i", k, f, len = 1 + i % 6))
        add(item("jup", "prayer", "planetary day and hour", planets = setOf("Jupiter"), len = 2))
        add(item("thu", "prayer", "petition", weekdays = setOf("Thursday"), len = 2))
        add(item("full", "meditation", "contemplation", moon = setOf("full"), len = 4))
        add(item("dawn", "prayer", "sunrise", time = setOf("morning"), len = 2))
        add(item("night", "autosuggestion", "bedtime formula", time = setOf("bedtime"), len = 2))
        for (i in 1..6) add(item("adult-$i", "energy", "tantric", flags = setOf("adult"), len = 2))
        for (i in 1..6) add(item("held-$i", "prayer", "thanks", flags = setOf("withheld"), len = 2))
        for (i in 1..6) add(item("hard-$i", "breath", "unclear", level = "demanding", len = 2))
        for (i in 1..6) add(item("odd-$i", "unclear", len = 2))
        for (i in 1..6) add(item("spell-$i", "spell", "protection", len = 2))
        for (i in 1..4) add(item("noon-$i", "prayer", "noon", len = 2))
    }
    private val d0 = LocalDate.of(2027, 3, 4)   // a Thursday
    private fun day(date: LocalDate, phase: String = "Waxing crescent", waxing: Boolean = true) = DailyPractice.day(date, phase, waxing)
    private fun ids(s: List<DailyPractice.Chosen>) = s.map { it.item.id }

    @Test fun deterministicForADate() {
        for (set in DailyPractice.SetKind.entries) for (b in DailyPractice.BUDGETS) {
            val a = DailyPractice.build(lib, day(d0), set, b); val c = DailyPractice.build(lib.shuffled(java.util.Random(7)), day(d0), set, b)
            assertEquals("$set $b", ids(a), ids(c)); assertTrue(a.isNotEmpty())
        }
    }

    @Test fun rotatesSoNothingRepeatsOnConsecutiveDays() {
        for (set in DailyPractice.SetKind.entries) for (b in listOf(15, 60)) {
            var prev = ids(DailyPractice.build(lib, day(d0), set, b)).toSet(); val seen = HashSet(prev)
            for (n in 1L..40L) {
                val cur = ids(DailyPractice.build(lib, day(d0.plusDays(n)), set, b)).toSet()
                assertTrue("$set $b day $n repeats ${cur intersect prev}", (cur intersect prev).isEmpty()); seen += cur; prev = cur
            }
            assertTrue("rotation reaches many items: ${seen.size}", seen.size > 20)
        }
    }

    @Test fun keepsWithinTheTimeBudget() {
        for (n in 0L..20L) for (set in DailyPractice.SetKind.entries) {
            val sizes = DailyPractice.BUDGETS.map { b -> val s = DailyPractice.build(lib, day(d0.plusDays(n)), set, b); assertTrue("over $b", DailyPractice.total(s) <= b); s.size }
            assertTrue("bigger budget, no fewer items: $sizes", sizes.zipWithNext().all { (a, b) -> b >= a })
        }
        val longOnly = listOf(item("long", "prayer", "thanks", len = 20))
        assertTrue(DailyPractice.build(longOnly, day(d0), DailyPractice.SetKind.MORNING, 15).isEmpty())
    }

    @Test fun morningSetFollowsTheSlotOrder() {
        val s = DailyPractice.build(lib, day(d0), DailyPractice.SetKind.MORNING, 60)
        val firstKinds = s.map { it.item.kind }.take(5)
        assertEquals("prayer", firstKinds[0]); assertEquals("breath", firstKinds[1])
        assertTrue(s.none { it.item.kind == "relaxation" || it.item.kind == "routine" })
    }

    @Test fun adultSwitch() {
        repeat(30) { n ->
            val off = DailyPractice.build(lib, day(d0.plusDays(n.toLong())), DailyPractice.SetKind.MORNING, 60, showAdult = false)
            assertTrue(off.none { it.item.adult })
        }
        val on = (0L..30L).flatMap { DailyPractice.build(lib, day(d0.plusDays(it)), DailyPractice.SetKind.MORNING, 60, showAdult = true) }
        assertTrue("with the switch on adult items can be chosen", on.any { it.item.adult })
        assertTrue(DailyPractice.filter(lib, DailyPractice.Filter()).none { it.adult })
        assertEquals(6, DailyPractice.filter(lib, DailyPractice.Filter(kind = "energy", showAdult = true)).size)
    }

    /** Owner's ruling, 16 Dec 2026: flagged workings and items not offered are shown, never chosen; favourites may hold them. */
    @Test fun flaggedAndNotOfferedNeverInASet() {
        val bad = (1..8).map { DailyPractice.Item("flag-$it", "prayer", "thanks", "Flagged $it", lengthMin = 1, flagged = true, flagReason = "the record marks it baneful or coercive", offer = false) } +
            (1..8).map { DailyPractice.Item("nooffer-$it", "breath", "fourfold and rhythmic", "Not offered $it", lengthMin = 1, offer = false) }
        val all = lib + bad
        for (x in bad) for (k in DailyPractice.SetKind.values()) { assertFalse(DailyPractice.eligible(x, k, true)) }
        val favs = bad.map { it.id }.toSet()
        repeat(30) { n -> for (k in DailyPractice.SetKind.values()) {
            val s = DailyPractice.build(all, day(d0.plusDays(n.toLong())), k, 60, showAdult = true, favourites = favs)
            assertTrue(s.none { it.item.flagged || !it.item.offer })
        } }
        assertTrue(DailyPractice.filter(all, DailyPractice.Filter()).none { it.flagged })
        assertEquals(8, DailyPractice.filter(all, DailyPractice.Filter(showFlagged = true)).count { it.flagged })
        assertEquals(8, DailyPractice.filter(all, DailyPractice.Filter(favourites = favs)).size)   // not-offered favourites listed; flagged hidden with the switch off
        val c = CourseOfPractice.course(bad.map { it.copy(archiveId = "B") } + lib.take(3).map { it.copy(archiveId = "B") }, 30)
        assertEquals(3, c.itemCount); assertEquals(mapOf(CourseOfPractice.OUT_FLAGGED to 8, CourseOfPractice.OUT_NOT_OFFERED to 8), c.out)
        assertEquals(8, CourseOfPractice.bookStats(bad.map { it.copy(archiveId = "B") }, true).single().flagged)
    }

    @Test fun neverChosenAutomatically() {
        val all = (0L..60L).flatMap { n -> DailyPractice.SetKind.entries.flatMap { DailyPractice.build(lib, day(d0.plusDays(n)), it, 60) } }.map { it.item }
        assertTrue(all.none { it.withheld || it.safetyLevel == "demanding" || it.kind == "unclear" || it.kind == "spell" || it.family == "noon" })
    }

    @Test fun planetAndMoonWeighAndTheReasonIsTrue() {
        // Over many Thursdays, the Jupiter prayer and the Thursday prayer come up far more often than on other days.
        val thursdays = (0L until 40L).map { d0.plusWeeks(it) }; val others = (0L until 40L).map { d0.plusWeeks(it).plusDays(1) }
        fun hits(days: List<LocalDate>, id: String) = days.count { d -> ids(DailyPractice.build(lib, day(d), DailyPractice.SetKind.MORNING, 15)).contains(id) }
        assertTrue(hits(thursdays, "jup") > hits(others, "jup")); assertTrue(hits(thursdays, "thu") > hits(others, "thu"))
        val thu = day(d0); val jup = lib.first { it.id == "jup" }
        assertEquals(listOf("Thursday is Jupiter's day, and this prayer is given for Jupiter."), DailyPractice.reasons(jup, thu, DailyPractice.SetKind.MORNING, emptyMap()))
        assertEquals(listOf("The book gives this prayer for Thursday."), DailyPractice.reasons(lib.first { it.id == "thu" }, thu, DailyPractice.SetKind.MORNING, emptyMap()))
        val full = day(d0, "Full", false)
        assertTrue(DailyPractice.reasons(lib.first { it.id == "full" }, full, DailyPractice.SetKind.MORNING, emptyMap()).single().startsWith("The Moon is full today"))
        assertTrue(DailyPractice.reasons(lib.first { it.id == "dawn" }, thu, DailyPractice.SetKind.MORNING, emptyMap()).contains("The book gives this for the morning."))
        // a plain item gets the plain reason, never an invented one
        assertTrue(DailyPractice.reasons(lib.first { it.id == "prayer-1" }, thu, DailyPractice.SetKind.MORNING, emptyMap()).single().contains("comes up in turn"))
        assertTrue(DailyPractice.reasons(lib.first { it.id == "prayer-1" }, thu, DailyPractice.SetKind.MORNING, mapOf("prayer-1" to 5.0)).single().startsWith("You rated it 5.0"))
    }

    @Test fun ratingsSteerTheChoice() {
        assertTrue(DailyPractice.ratingFactor(1.0) < DailyPractice.ratingFactor(null)); assertTrue(DailyPractice.ratingFactor(5.0) > DailyPractice.ratingFactor(3.0))
        val prayers = lib.filter { it.kind == "prayer" && it.family == "thanks" && "withheld" !in it.flags }.map { it.id }
        val even = prayers.filter { DailyPractice.parity(it) == 0 }; assertTrue(even.size >= 2)
        val low = even.take(even.size / 2); val high = even.drop(even.size / 2)
        val ratings = (low.map { it to 1.0 } + high.map { it to 5.0 }).toMap()
        val days = (0L until 200L).map { d0.plusDays(2 * it + (if (d0.toEpochDay() % 2 == 0L) 0 else 1)) }   // even days only: the parity of these items
        val chosen = days.flatMap { ids(DailyPractice.build(lib, day(it), DailyPractice.SetKind.MORNING, 5, ratings)) }
        assertTrue("high-rated ${chosen.count { it in high }} vs low-rated ${chosen.count { it in low }}", chosen.count { it in high } > 2 * chosen.count { it in low })
    }

    @Test fun minutesAreTheBooksOrALabelledEstimate() {
        assertEquals(DailyPractice.Minutes(7, true, "7 min (the book)"), DailyPractice.minutesFor(item("a", "breath", len = 7)))
        val spoken = DailyPractice.minutesFor(item("b", "prayer", len = null, chars = 6 * 260))
        assertEquals(2, spoken.minutes); assertFalse(spoken.fromBook); assertTrue(spoken.note.contains("estimate"))
        assertEquals(DailyPractice.ASSUMED_MINUTES, DailyPractice.minutesFor(item("c", "meditation", len = null)).minutes)
        assertTrue(DailyPractice.minutesFor(item("c", "meditation", len = null)).note.contains("no length"))
        assertEquals(4, DailyPractice.minutesFor(item("d", "chant", len = null, chars = 6 * 50, count = 10)).minutes)
    }

    @Test fun aStatedCountMultipliesOneSaying() {
        // "Supplication of Ya Hayy, Ya Qayyum (213 times)": the record quotes an 8-word supplication beside the count of 213
        val ya = DailyPractice.Item("ya", "prayer", "petition", "Supplication of 'Ya Hayy, Ya Qayyum' (213 times)", count = 213, textChars = 400,
            saying = "Allahumma ya Hayy ya man nusibat lahu al-hayah ...")
        val m = DailyPractice.minutesFor(ya)
        assertEquals(14, m.minutes)   // 8 words at 130 a minute = 3.7 s, times 213 = 786 s = 13.1 min, rounded up
        assertEquals("about 14 min for 213 times (the app's estimate)", m.note); assertFalse(m.fromBook)
        // the book's own length wins over the count
        assertEquals(DailyPractice.Minutes(10, true, "10 min (the book)"), DailyPractice.minutesFor(ya.copy(lengthMin = 10)))
        // a very short formula still takes at least 2 s a time: 1,000 sayings of a two-word name = 2000 s = 34 min
        assertEquals(34, DailyPractice.minutesFor(ya.copy(count = 1000, saying = "Ya Hayy")).minutes)
        // no 108 cap: 500 times takes longer than 108 times
        assertTrue(DailyPractice.minutesFor(ya.copy(count = 500)).minutes > DailyPractice.minutesFor(ya.copy(count = 108)).minutes)
        // a count of 0 or 1 is no count; a non-spoken item with a quoted saying is counted too
        assertTrue(DailyPractice.minutesFor(ya.copy(count = 0)).note.contains("to say once"))
        assertEquals("about 1 min for 20 times (the app's estimate)", DailyPractice.minutesFor(item("br", "breath", len = null, count = 20).copy(saying = "So ham")).note)
        assertEquals(3, DailyPractice.wordCount("Allahumma ya Hayy ..."))
    }

    @Test fun tonguesShowOnlyTheRecordsLinesAndReadAloudNeverSpeaksOriginalLetters() {
        val x = DailyPractice.Item("t", "prayer", "thanks", "Modeh Ani (\u05DE\u05D5\u05D3\u05D4)", words = listOf("Amen"),
            original = listOf("\u05DE\u05D5\u05D3\u05D4 \u05D0\u05E0\u05D9 (modeh ani)"), translit = listOf("opening (opening words): Modeh ani lefanecha"),
            english = listOf("waking thanks (opening words): I give thanks to You"), languages = setOf("Hebrew"))
        assertEquals(listOf(DailyPractice.ENGLISH_LABEL, DailyPractice.WORDS_LABEL), DailyPractice.blocks(x, DailyPractice.Tongue.ENGLISH).map { it.label })
        assertEquals(listOf("Original (Hebrew)", DailyPractice.TRANSLIT_LABEL), DailyPractice.blocks(x, DailyPractice.Tongue.ORIGINAL).map { it.label })
        assertEquals(4, DailyPractice.blocks(x, DailyPractice.Tongue.BOTH).size)
        val plain = x.copy(original = emptyList(), translit = emptyList(), languages = emptySet())
        assertEquals(listOf(DailyPractice.ENGLISH_LABEL, DailyPractice.WORDS_LABEL), DailyPractice.blocks(plain, DailyPractice.Tongue.ORIGINAL).map { it.label })
        val say = DailyPractice.speakable(x)
        assertEquals("Modeh Ani. waking thanks (opening words): I give thanks to You. Amen", say)
        assertFalse(say.any { it in '\u0590'..'\u05FF' })
        assertTrue(DailyPractice.speakable(x, withTranslit = true).endsWith("Modeh ani lefanecha"))
        assertEquals("Ya Hayy", DailyPractice.withoutOriginalLetters("Ya Hayy (\u064A\u0627 \u062D\u064A)"))
    }

    @Test fun tongueAndFavouriteFilters() {
        val heb = item("heb", "prayer").copy(languages = setOf("Hebrew")); val ar = item("ar", "prayer").copy(languages = setOf("Arabic"))
        val all = lib + heb + ar
        assertEquals(setOf("heb", "ar"), DailyPractice.filter(all, DailyPractice.Filter(tongue = DailyPractice.ANY_TONGUE)).map { it.id }.toSet())
        assertEquals(listOf("ar"), DailyPractice.filter(all, DailyPractice.Filter(tongue = "Arabic")).map { it.id })
        assertEquals(setOf("prayer-1", "heb"), DailyPractice.filter(all, DailyPractice.Filter(favourites = setOf("prayer-1", "heb"))).map { it.id }.toSet())
    }

    @Test fun favouritesWeighALittleMore() {
        val x = item("f", "prayer", "thanks"); val d = day(d0)
        assertEquals(DailyPractice.FAVOURITE_FACTOR, DailyPractice.weight(x, d, DailyPractice.SetKind.MORNING, emptyMap(), setOf("f")) /
            DailyPractice.weight(x, d, DailyPractice.SetKind.MORNING, emptyMap()), 1e-9)
        assertEquals(1.25, DailyPractice.FAVOURITE_FACTOR, 0.0)
        val prayers = lib.filter { it.kind == "prayer" && it.family == "thanks" && "withheld" !in it.flags }.map { it.id }.filter { DailyPractice.parity(it) == 0 }
        val fav = prayers.take(prayers.size / 2).toSet(); val rest = prayers.drop(prayers.size / 2).toSet()
        val days = (0L until 400L).map { d0.plusDays(2 * it + (if (d0.toEpochDay() % 2 == 0L) 0 else 1)) }
        val chosen = days.flatMap { ids(DailyPractice.build(lib, day(it), DailyPractice.SetKind.MORNING, 5, favourites = fav)) }
        val nf = chosen.count { it in fav }; val nr = chosen.count { it in rest }
        assertTrue("favourites $nf vs others $nr", nf > nr)                   // more often ...
        assertTrue("favourites $nf vs others $nr", nf < 2 * nr)               // ... but only a little
        assertTrue(DailyPractice.reasons(x, d, DailyPractice.SetKind.MORNING, emptyMap(), setOf("f")).last().contains("favourites"))
    }

    @Test fun browserFilter() {
        assertEquals(setOf("dawn"), DailyPractice.filter(lib, DailyPractice.Filter(time = "morning")).map { it.id }.toSet())
        assertEquals(setOf("jup", "thu"), DailyPractice.filter(lib, DailyPractice.Filter(planet = "Jupiter")).map { it.id }.toSet())
        assertTrue(DailyPractice.filter(lib, DailyPractice.Filter(maxMinutes = 2)).all { DailyPractice.minutesFor(it).minutes <= 2 })
        assertEquals(listOf("prayer-3"), DailyPractice.filter(lib, DailyPractice.Filter(matchingIds = setOf("prayer-3"))).map { it.id })
        assertEquals(setOf("new", "waxing"), DailyPractice.moonPhases("New", true)); assertEquals(setOf("waning"), DailyPractice.moonPhases("Last quarter / waning crescent", false))
    }

    @Test fun theAppsTranslationShowsBeneathTheBooksAndSaysWhereItComesFrom() {
        val kjv = DailyPractice.Item("ps23", "prayer", "psalm by need", "Psalm 23:1", original = listOf("יהוה רעי לא אחסר"), languages = setOf("Hebrew"),
            englishApp = DailyPractice.appLines("The LORD is my shepherd; I shall not want.\n"), appBasis = "King James Version, Ps 23:1", appNote = "Al'b'vi'el is an angel name.")
        assertEquals("English (King James Version, Ps 23:1)", DailyPractice.blocks(kjv, DailyPractice.Tongue.ENGLISH).first().label)
        assertEquals(listOf("English (King James Version, Ps 23:1)", DailyPractice.APP_NOTE_LABEL), DailyPractice.blocks(kjv, DailyPractice.Tongue.ENGLISH).map { it.label })
        assertEquals(listOf("Original (Hebrew)"), DailyPractice.blocks(kjv, DailyPractice.Tongue.ORIGINAL).map { it.label })   // no app reading: no note either
        val app = DailyPractice.Item("gr", "prayer", "unclear", "Lustration", original = listOf("Χερνίπτομαι"), translit = listOf("book: cherniptomai"), english = listOf("book's English"),
            languages = setOf("Greek"), englishApp = listOf("I wash my hands in lustral water."), translitApp = listOf("cherniptomai"), appBasis = "translated for the app", appNote = "One verb.")
        assertEquals(listOf("Original (Greek)", DailyPractice.TRANSLIT_LABEL, DailyPractice.ENGLISH_LABEL, "English (translated for the app; not from the book)",
            DailyPractice.APP_TRANSLIT_LABEL, DailyPractice.APP_NOTE_LABEL), DailyPractice.blocks(app, DailyPractice.Tongue.BOTH).map { it.label })
        assertEquals(listOf("Original (Greek)", DailyPractice.TRANSLIT_LABEL, DailyPractice.APP_TRANSLIT_LABEL, DailyPractice.APP_NOTE_LABEL),
            DailyPractice.blocks(app, DailyPractice.Tongue.ORIGINAL).map { it.label })
        assertEquals("Transliteration (the app's, not from the book)", DailyPractice.APP_TRANSLIT_LABEL)
        assertEquals("English (King James Version, Ps 16:8 (first half); line 2 translated for the app)", DailyPractice.appEnglishLabel("King James Version, Ps 16:8 (first half); line 2 translated for the app"))
        assertEquals("English (translated for the app; line 3 King James Version, Exod 22:18; not from the book)", DailyPractice.appEnglishLabel("translated for the app; line 3 King James Version, Exod 22:18"))
        // names only: no English, the note alone says why
        val names = DailyPractice.Item("nm", "chant", "divine names", "al-Malik", original = listOf("al-Malik (الملك)"), languages = setOf("Arabic"), appNote = "names only; nothing to translate")
        assertEquals(listOf(DailyPractice.APP_NOTE_LABEL), DailyPractice.blocks(names, DailyPractice.Tongue.ENGLISH).map { it.label })
        // read aloud: the app's English is spoken, original letters never; the app's reading only when asked
        val say = DailyPractice.speakable(app)
        assertTrue(say.contains("I wash my hands in lustral water.")); assertFalse(say.contains("Χ")); assertFalse(say.contains("cherniptomai"))
        assertTrue(DailyPractice.speakable(app, withTranslit = true).endsWith("cherniptomai"))
        // an item with no original never shows app blocks, whatever is stored
        val plain = DailyPractice.Item("pl", "prayer", "unclear", "Plain", words = listOf("Praise be"), englishApp = listOf("stray"))
        assertEquals(listOf(DailyPractice.WORDS_LABEL), DailyPractice.blocks(plain, DailyPractice.Tongue.BOTH).map { it.label })
    }

    @Test fun hasEnglishFilterCountsTheBooksAndTheAppsEnglish() {
        val a = DailyPractice.Item("a", "prayer", "unclear", "A", languages = setOf("Hebrew"), englishInDb = true)          // known from the list query
        val b = DailyPractice.Item("b", "prayer", "unclear", "B", languages = setOf("Hebrew"))
        val c = DailyPractice.Item("c", "prayer", "unclear", "C", languages = setOf("Arabic"), englishApp = listOf("In the name of God."))
        val d = DailyPractice.Item("d", "prayer", "unclear", "D", languages = setOf("Greek"), english = listOf("book"))
        assertEquals(listOf("a", "c", "d"), DailyPractice.filter(listOf(a, b, c, d), DailyPractice.Filter(hasEnglish = true)).map { it.id })
        assertEquals(4, DailyPractice.filter(listOf(a, b, c, d), DailyPractice.Filter()).size)
        assertEquals(listOf("In the name of God.", "two"), DailyPractice.appLines(" In the name of God.\n\n two \n"))
    }
}
