package net.magnum.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GuideState { val open = mutableStateOf(false); val topic = mutableStateOf<String?>(null) }

/** One page of the How-to guide: what a part of the app is for, where to find it, and the steps to use it. */
data class GuidePage(val title: String, val area: String, val what: String, val steps: List<String>, val words: String = "")

/** The How-to guide (owner request 14 Dec 2026): every main tool, where it lives and how to use it. Searchable; the palette opens it too. */
object Guide {
    val PAGES = listOf(
        GuidePage("Setting up Claude", "Ask (the books' answer desk), API keys", "Use your own Claude Console credit inside the app: your key stays on this phone.",
            listOf("In the Claude Console (platform.claude.com) open API keys, tap Create key, name it and copy it. Paste it in the Claude box under API keys and tap Save Claude. The key is kept only in this app on this phone; it is left out of cloud backup.",
                "Tap Test the Claude key. If it fails, the app says why in plain words: the key was not accepted, the account has no credit, the model is not open to the key, or the phone is offline.",
                "Models: Quick (Haiku) for small questions, Full (Sonnet) for most work, Deepest (Opus) and Most advanced (Fable) for composing rites and hard questions. The dearer the model, the faster the credit is used.",
                "Under the keys the app shows this month's calls, tokens and about what they cost against your monthly credit. It is an estimate by list prices; the Console's Cost page is the true figure, and the app never stops a call on its own.",
                "Where Claude is used: Ask, the ✦ star on every screen (ask about what you see), the rite designer's composer, and the tarot reader. Each sends only what it shows you first, unless you turn on sending freely.")),
        GuidePage("Hours and letters of the days", "Workshop, Powers and names, Hours and letters of the days", "Three tables from your books, each tested against the printed page.",
            listOf("The Key's hours: the Key of Solomon's 24 hours from midnight, each with its name, planet and angel. Rows 5 and 12 are misprinted in your copy and are shown corrected, with what the copy prints beside them. These are clock hours from midnight, as the table is laid out; the app's planetary hours elsewhere are counted from sunrise.",
                "Letters of the days: the seven letters of Shams al-Ma'arif, each with its day, planet, divine Name and 7 by 7 square. Where your copy's printed square breaks the rule, both are shown and the cells that differ are shaded.",
                "Rune tides: the sixteen runes of the Younger Futhark as tides of the year and of the day, from Rune Might's table.",
                "Cast a number: the same book's casting of a number by 12, 7, 28, 4 and 3 for the sign, day, mansion, nature and incense.",
                "Sky, Elections by the books now also has: laying a foundation and making a marriage (the Treasure of Alexander), and the window for the first ring (Summa Sacre Magice).")),
        GuidePage("The Making Bench", "Workshop, Make, The Making Bench", "Everything your books tell you to make: talismans, pentacles, seals, tools, robes, mixtures, tables.",
            listOf("Find a thing by name or purpose, or narrow by kind and by book. Each page gives what it is for, what it is made of, when, the figure described part by part, the lettering, and the steps to make and consecrate it, with the page in your copy.",
                "The lettering says whether it was copied from the page image letter by letter. Where it was not, go by the book's own drawing: See the book's own drawing shows the page from your copy once the picture pack The books' own figures is added.",
                "Copy the picture prompt puts a prompt for Gemini, Flow or ChatGPT on the clipboard, built from that page only. A checked lettering is given character for character; an unchecked one is never written out.",
                "A working that is marked is kept apart: it is shown in full for study and has no Make it step by step.")),
        GuidePage("Picture packs and the size of the app", "Settings, Picture packs; or open a pack zip with Hyparxis", "Most large pictures now come as packs, so the app itself stays small.",
            listOf("Packs so far: Golden Serpent, upgraded (the upgraded tarot); The painted pictures (Moon mansions, decans, planets, gods and the rest); The Treasury at full size; The books' own figures. Keep the zips in Google Drive and add only the ones you want on the phone.",
                "Without a pack the app still works: the tarot uses the first paintings, the painted places show their text, the Treasury shows its smaller pictures.",
                "Removing a pack under Picture packs gives the space back; the zip in Drive brings it back at any time.",
                "Settings lists every pack this version uses and says for each whether it is on the phone, complete, or has grown since you added it. Add packs from my phone or Google Drive opens your files; choose Drive in its side menu.",
                "Nothing was taken out to make the app smaller: before each release a check confirms that every file the app ever carried is in the app or in a pack, byte for byte.")),
        GuidePage("Who answers this need", "Workshop, Who answers this need", "Find the angel, spirit, word or call your books give for a need.",
            listOf("Type the need in plain words, or tap a need button. The rites are ranked by your words in what each book says the rite is for. The need buttons are the app's own word lists, so money also finds prosperity; what is shown is always the book's wording, with its page.",
                "Narrow by book with the second row. Open a rite for what it is for, when, what to have ready, the steps as the book orders them, the names and words as printed, and the book's own sigil from your copy when the figures pack is on the phone.",
                "Begin, step by step opens the rite in the player, one card at a time, starting with what to have ready and the names and words you will use. Marked workings (to sway, bind or harm) are shown with a warning and kept out of the rite player. A working that aims to injure is named with its aim and page; its preparation is not written out.",
                "Angel of a degree: The 360 Angels of Power gives an angel to each degree of each sign. Choose sign and degree for the angel, its powers, the one method the book gives, and its sigil page from your copy. The same tab lists the angels of your own chart (Ascendant, Midheaven and each planet) by the tropical zodiac, and of the Sun and Moon now. The book numbers degrees 1 to 30, so 0°00′ up to 1°00′ is taken as the first degree; the screen says so.",
                "Two sigils the book misprints (Aries 27 and Gemini 19 carry another angel's name bar) are shown corrected from the book's own letters, with the page as printed one tap away and the reason given.",
                "Three of nine: Secret Angel Magick makes 84 Collectives from three of its nine Angels. Choose three and the app gives the Collective's number, power and rite. The rule was checked against all 84 printed triads.",
                "Square maker now also reads Arabic letters by abjad and gives the verse square by the key from Red Magick, set out in quarters as the book draws it.")),
        GuidePage("The figure with its rite", "Workshop, Who answers this need, any rite; the Making Bench", "Where a rite tells you to look at, hold or have ready a figure of the book, that figure is there with it.",
            listOf("A rite's page has a part called What this rite has you look at: each sigil, seal or image its steps point to, with the words that call for it and its page. Tap to open it large.",
                "In Begin, step by step, the figure comes up on the screen at the step that uses it, so you can gaze at it while the step is open.",
                "These are pages of your own copies, kept in the picture pack The books' own figures. They are never redrawn: a sigil is shown as the book prints it.",
                "A thing a book describes only in words (a robe, a wand, an altar) can carry a picture made from that description on the Making Bench. It is marked as pictured from the words, and where picture and words differ, the words rule.")),
        GuidePage("The heads of the Earth Zone", "Workshop, Who answers this need, Angel and head of a degree", "The head of each of the 360 degrees, from Talerman's four volumes, beside the degree's angel.",
            listOf("Choose a sign and a degree: the angel of the degree is shown, and under it the head of the Earth Zone for the same degree, with what it teaches.",
                "Its page gives the colour of the space, the candles, the things for the triangle, the offering, the names for the circle and its seal from your copy, with the general way of working the volumes give. Each conjuration is found by its page in your book; it is not copied out.",
                "Your chart and the sky now show the head of each degree as well. By the book, the head of your Sun's degree is your birth guardian, with the heads of the degrees before and after it (vol. 1 pp. 206-207).",
                "The degrees are counted like the angels': the first degree runs from 0°00′ to 1°00′. The volumes do not say; their one example is 19 Gemini, Debam.",
                "Fourteen heads carry a mark (work on other people's minds or will, blood, harm): they are shown in full and kept out of the step-by-step player. Poisonous plants and metals named for a triangle are for display only.",
                "Three seals are not printed in your copies (heads 98, 127 and 274). Only Talerman's volumes are used; Bardon's own book is not.")),
        GuidePage("Stories and gods", "Workshop, Stories and gods", "The myths your books tell, the gods behind today's planet, and the gods your chart puts first.",
            listOf("Stories: every myth a book tells, restated with its pages; search by a name, a thing or a word, or choose a kind (creation, descent, hero's journey...). Each book's version stands by itself; versions are never merged.",
                "A story's page lists who is in it, the places and rites tied to it, what recurs in it, and other stories that share one of those. A shared motif is a likeness the app notes, not a claim that one story comes from another.",
                "Today: the gods each book sets behind the planet of the day, each with the reason for the link (the planet's Greek name; the weekday's northern name) and one of their stories.",
                "The gods of your chart: the planets your nativity puts first, by stated rules of the whole-sign method (light of the sect, lord of the Ascendant, planets in the four angles, lord of the year), then their gods and stories. The order is the app's and says so.",
                "Rings true / Unsure / Does not: mark a god as often as you like. The tally lets you test the matches over months instead of taking them on trust. These are a tradition's symbols for reflection, not findings about you.",
                "So far: Greek and Roman myths (Berens, public domain) and Norse Mythology A to Z. More books are being read.")),
        GuidePage("The rose of letters", "Workshop, Telesmatic image; My talismans, the sigil bench", "Rose-cross sigils now follow the rose as your books print it.",
            listOf("Two of your books fix the rose: Echols prints it in Ritual (p. 172), and all 360 sigils of The 360 Angels of Power are traced on the same one. The signs go down the left side; Peh and Kaph stand either side of the upright; Mem is lower left and Shin lower right.",
                "Before 24 Dec 2026 the app drew the mirror of this, because the book it was built from does not say which side the signs descend. Rose sigils therefore look turned left for right compared with before. The first drawing is kept: in Telesmatic image choose The first drawing to have it back, here and in the sigil bench.",
                "Each petal once leaves out a letter already used, as The 360 Angels of Power does in the 33 names that repeat a letter.",
                "In the sigil bench, Place the kept letters by Echols' rose of English letters puts an English word on the petals as his book does (its own word, magick, runs M, A, G, I, the CH petal for C, K). Letters printed on two petals are listed so you can change them.",
                "All 360 sigils of The 360 Angels of Power were checked against their names. 358 agree. Two were corrected from the book's own letters. Two more (Cancer 9 and Pisces 12) carry a name that their own figure does not trace; by your ruling the figure is followed, so Cancer 9 is shown as Aphiel and Pisces 12 with the Hebrew its figure spells. Each has the page as printed one tap away, with the evidence.")),
        GuidePage("Choosing which pictures are shown", "Archive, Choose your pictures", "Set every picture that has two versions exactly as you want it.",
            listOf("Each picture is shown with its first version and its new version side by side. Tap the one the app should show; the gold edge marks it. Your choice holds everywhere that picture appears, and through updates.",
                "All new versions and All first pictures set the general rule and clear your single choices. The chips above the list show only those now showing the new, the first, or set by you.",
                "Remove under a version takes that version away and keeps the other. With a picture open large, Show this one in the app and Remove do the same for that one picture.",
                "The tarot has its own chooser on each card. A picture shows its first version again if the pack with its new version is not on the phone: Settings lists the packs and says which are missing.")),
        GuidePage("Removing pictures yourself", "Any picture, opened large: Remove", "Take a picture out of the app without asking for a new version.",
            listOf("Open a picture, tap Remove in the row at the bottom, and confirm. It leaves the viewer and the galleries it is listed in.",
                "A picture that came by picture pack is deleted from the phone, which gives the space back. A picture built into the app is hidden.",
                "Archive, Removed pictures lists what you removed, with Bring back for each.")),
        GuidePage("Claude and API keys", "Archive, Claude and API keys", "Where the Claude Console key goes.",
            listOf("Paste the key in the Claude box, tap Save Claude, then Test the Claude key. The key stays on this phone.",
                "The same page shows this month's calls and an estimate of the cost, and lets you set your monthly credit.")),
        GuidePage("Shadow work", "Workshop, Daily practice, Shadow work", "A journal, a thirty-day course, spreads and exercises from Knight's Dark Shadow, Golden Shadow and Mística's The Esoteric Carl Jung.",
            listOf("The first time, the screen shows what the two books say before you begin: when not to do this work, the signs to pause, and that it is self-study and not therapy. Nothing else opens until you have read it. Safeguards keeps it one tap away.",
                "Today gives the day's question of Knight's course once you begin it (one a day for thirty days) and Mística's daily journal question. What you write is kept in the Journal, on this phone only.",
                "Prompts has every question of both books by group; Spreads has the card layouts with what each position asks; Exercises has the books' exercises and rites with their steps restated, each with the book's own caution, and Do it step by step opens the ritual player. Every line gives its page.",
                "One line is the app's own and says so: what to do in a crisis. Neither book gives one.")),
        GuidePage("The Treasury", "Workshop, Galleries, The Treasury", "Shrines of the ten spheres, sacred things and holy places made for this app.",
            listOf("Tap a piece to see it large. Its page says what it is dressed with and where that stands in your books: for a sphere's shrine, the colour, stone, plant, perfume, weapon and creature of 777's columns.",
                "Where a piece carries writing, the spelling was read letter by letter against the page before the piece came in. A piece whose writing came back wrong stays out until it is right.",
                "A piece from a working that is marked is shown for study and says so.",
                "The app carries a smaller picture of each piece. The full-size pictures come as a picture pack, Hyparxis-pack-treasury: open that zip with Hyparxis, as with the other packs.")),
        GuidePage("The forty-nine rites", "Workshop, Rites, The forty-nine rites", "Damon Brand's Enochian course, one rite at a time, with each sigil from your own copy.",
            listOf("Where you are shows the rite the course is at: the first not yet done for three days. The book's pacing is one rite at a time, in order, once a day; three days at least, seven as the rule, rest or move on after eleven.",
                "Open a rite to see its purpose, its sigil (tap to see it large or print it to size), the names with the pronunciations the book prints, and the steps restated. Perform it step by step opens the ritual player. The words of the call are read from your copy at the page given.",
                "I did it today counts one day for the rite, once a day. The sigils are pictures from your own copy for your own use and are not in the app's code on GitHub.")),
        GuidePage("Flagged workings", "Any list with the Show flagged workings switch", "Workings your books aim against a person, or that compel one, are kept in full and shown with a red tag and a warning.",
            listOf("The switch is on unless you turn it off: nothing your books say is hidden. One switch serves Daily practice, the Psalms, the Spellbook, the library and the rest.",
                "They are never put into a daily set or a course, and the rite designer does not build one into a rite. Under each method it names the marked workings your books hold, with book and page, so you know them.",
                "Where a book gives a physical way to poison, drug or injure a person or an animal, the app names the working, its aim, the substances and why they are dangerous, with the page in your own copy; it does not write the preparation out as steps.")),
        GuidePage("Elections for gain and the mansion's practice", "Astra, Elections (foot of the page) and The Moon by the books", "Three more rules of your books worked out for the hour.",
            listOf("A talisman for gain now tests the hour by Barrett's rule (The Magus, p. 155): the lord of the 2nd applying to the lord of the Ascendant by trine or sextile, the two in reception, the 11th and 8th unafflicted. Search the next 45 days lists the hours that pass.",
                "A business begun now tests the hour by Thābit ibn Qurra (De Imaginibus, pp. 31-32), both versions. The book judges this from your own chart or a question's; the app shows the chart of the moment and says so.",
                "The practice of this mansion (The Moon by the books) gives al-Kattānī's verse, Names and counts for the mansion the Moon is in, from Manbaʿ Uṣūl al-Ḥikma, pp. 658-671. The Names stay in the book's spelling. Three entries aimed against a person are shown with a caution; turn Show flagged workings off if you would rather not see them.")),
        GuidePage("Angelic word finder", "Workshop, Powers and names, Angelic word finder", "Dee's Angelic (Enochian) tongue in your dictionaries, Leitch, Laycock and Vinci, side by side.",
            listOf("Type an Angelic word or its first letters to see its gloss, or switch to English to Angelic to find the word for an English one: the books' own English indexes come first, then the glosses.",
                "Leitch comes first, by your choice, then Laycock, then Vinci for comparison. Every row names its book and page. A pronunciation is shown only where the book prints one; the app builds none. Laycock's rows also say where a form comes from: Dee, Casaubon, the Golden Dawn or Crowley. Dee's forms only keeps to the first.",
                "A variant shows the gloss of its main entry and says so. The two books differ on some letter names and on how z is said; both are shown. Laycock's glosses were read by machine from a scan: check a word against the page before you use it on anything.",
                "The nineteen Calls: tap that chip to read any Call in Laycock's or Vinci's text, with Dee's English under it. Tap any word to see it in both dictionaries. In the Call of the Thirty Aethyrs, choose the Aethyr and its name is set where the book prints LIL.",
                "The quarter of the day by Trithemius is under Astra, Elections, More elections: his angel of the planet's day holds the first three hours and three subordinates the rest.")),
        GuidePage("Print any figure to size", "Tap any picture to see it large, then Print to size", "The engraving bench: any seal, pentacle, square, talisman or plate, on an A4 page with its longer side at the measure you choose.",
            listOf("Open a picture large and tap Print to size, then a measure from 25 to 180 mm. The page is made on the phone and opens the share sheet: send it to your printer or keep the PDF.",
                "Print at 100 per cent, with fit to page turned off. A 50 mm rule is printed under the figure: measure it before you cut, trace or engrave, since printers differ.",
                "The figure is the picture exactly as the app holds it, scaled and nothing else; its title and credit are printed under it. A figure your books mark for study only stays for study: the page does not change what it is.")),
        GuidePage("Rite designer", "Workshop, Design and divine, Rite designer", "Design one working from everything in the app: your aim, a planet and any methods go in; a full design sheet comes out, each line with its book; Claude then writes the rite in full.",
            listOf("Write the aim in your own words and choose Draw toward me or Send away. The planet chips show a number where that planet's own tables (Agrippa, the Key of Solomon, 777) use your words; choose the planet yourself.",
                "Tick the methods: candle, cord and knots, spoken prayer, hymn, psalm, talisman, amulet, square, statement sigil, incense and oil, washing, meditation. They are joined into one rite.",
                "Perform it step by step opens the design, or any rite you kept, in the ritual player: one act on the screen at a time, each chosen method opened out into the numbered steps of the working your books give for it, with the counter, the timer and the journal entry at the end. A rite Claude wrote is cut at its own paragraphs and numbers. Nothing is added to either.",
                "Under The power called the sheet also names angels your books list for the need (by need, not by planet); under The words it names up to three prayers your books give for the need, with the page: the book has the words.",
                "Tap Design the working. The sheet gives the power called, the three best hours in the next three weeks (each tested by The Magus's Moon rules, Solomon's lunar days and the mansion), the matter, the words, the seals, what your books say of each method, that planet in your own chart, and the order of the rite.",
                "Each method section now gives the rules your books state for it, the book that is about that method first, and then one whole working of that kind from a book, step by step. With Talisman ticked it also searches eight months for the strict window (planet dignified, on an angle, in its own hour).", "\"Put the best hour in my calendar\" opens your calendar with the hour filled in.", "A line marked \"joined by the app\" is the app's own joining, not a book's. Red lines are cautions.", "\"Compose the rite in full with Claude\" sends the sheet and the matching passages of your books; the rite comes back with every step and the spoken words, citing the passages. \"Keep in My rites\" stores it at the foot of the designer.",
                "The binding \"so mote it be and no harm done\" is put only in a statement sigil's sentence."), "ritual design custom spell candle knot cord prayer talisman amulet manifestation combine stack correspondences election compose claude my rites"),
        GuidePage("Oracle and the Deck of All Keys", "Workshop, Design and divine, Oracle", "Eight decks made from the tables of your books. The Deck of All Keys stacks every system on one card; the others are the Names, Faces, Mansions, Tree, Figures, Stones and Runes.",
            listOf("Choose a deck (or All together), a layout, and tap Draw. The draw uses the phone's secure random source.", "\"Cards of the sky now\" lays the cards whose degrees the Sun, the Moon and the eastern horizon hold this minute. \"My birth cards\" does the same for your Sun, Moon and Ascendant.",
                "Tap a card to see every line on it with its book. Where two traditions place a thing differently, such as the angel of five degrees by Skinner's table and by the Golden Dawn, the card shows both.", "\"Read this draw from my books\" sends the cards and your question to the reader.",
                "The faces are drawn by the app until your paintings arrive. The oracle prompt files paint each card with an empty plaque; the app sets the true names on them."), "oracle deck cards draw divination all keys gates angels faces mansions tree figures stones runes birth cards sky"),
        GuidePage("Square maker", "Workshop, Make, Square maker", "A magic square for any number or name, in the four elemental forms of the Occult Encyclopedia of Magic Squares, with the angel and the jinn of the number.",
            listOf("Type a number, or a name in Hebrew, Greek or English letters and choose how to count it.", "Choose the element and an order from 3 to 10; orders that cannot carry the number are greyed, with the reason.", "Every square is added up along all its lines before it is shown. The same rule reproduces the squares printed in the book.", "\"Print at true size\" makes an A4 page with the square at 40 to 160 mm a side; print it at 100 per cent and check with a ruler.",
                "Below: the first number by Manbaʿ Uṣūl al-Ḥikma, the four-square of Shams al-Maʿārif, and the angel and jinn names the Encyclopedia's rule makes. Those names are made by rule, not found in an old book: check before engraving."), "magic square wafq kamea name number angel jinn elemental fire air water earth gematria"),
        GuidePage("Ask about this screen", "Every screen: the small star at the top right", "Claude looks at the screen you are on, finds what your books say about it, and explains it to you with citations.",
            listOf("Tap the star (✦) beside the title of any screen. The app takes a picture of the screen as it stands and opens the reader.", "Change the question if you like, choose Quick, Full or Deepest, and tap Read. The first time, put your Claude key in the box; it stays on this phone only.",
                "The answer must rest on numbered passages from your own books; where they are silent it says so. \"Passages used\" lists them.", "Turn on \"Send to Claude without asking each time\" if you do not want the approval box. The line under it counts the tokens used this month.",
                "Under many results there is also \"Read this from my books\": it sends the worked-out figures, not a picture. On this phone (Gemini Nano) works without the internet, but cannot read a picture."), "claude ai ask explain screen star key credits tokens vision picture books citations"),
        GuidePage("The rules of the books, worked out", "Cosmos: Moon, Elections and the chart's Time lords; Kemet, Today", "What your books tell how to calculate is now calculated: the Moon judged by each book's rule, the seals of the Treasure of Alexander, the times of your life, and how your planets help and harm one another.",
            listOf("Moon: \"The Moon by the books\" tests her by The Magus, shows the Via Combusta as three sources bound it, the day of the Moon with Liber Terribilis and Solomon's days, her nodes, the bond, the Hellenistic void and the work the papyri give her sign.",
                "Elections, at the foot: \"More elections, book by book\" tests gathering a herb (Liber Noctis), Raphael's planet day, a petition (The Magus) and the income talisman; \"Seals of the Treasure of Alexander\" finds when each planet next holds its named degree, and the Venus hours of Friday night for the Tuba Veneris.",
                "Chart, Time lords: \"Times in your life\" gives the monthly profection, Saturn's, Jupiter's and the nodes' returns, the ages your planets mature, the lunation before birth and the Moon's days. \"Help and harm among your planets\" applies George's rules; tap a planet for each finding and its page.",
                "Kemet, Today: \"Worked out for your place\" gives the dekan of the ten-day week, tonight's dekan hours, the season by the stars with its moons, Sopdet's rising where you live, and eclipses.",
                "Every line names its book and page. Where a book gives no figure, the line says which figure the app used."), "moon fit magus via combusta lunar day solomon conjuration node bond void seals alexander returns saturn profection activation maltreatment bonification bodyguard dekan sopdet sirius eclipse computed rules"),
        GuidePage("Read these cards from my books", "Grimoire, Tarot or Spreads, under the cards on the table", "Every meaning, sign, letter and disagreement your books give for each card, then one reading woven from them.",
            listOf("Deal or enter your cards, then tap \"Read these cards from my books\". What you see first is only your books: no AI has touched it. \"All lines\" opens everything a card has, each with its page.",
                "Where books disagree (Star and Emperor letters, Strength and Justice numbers, King or Prince) both sides stand there with the books on each side.",
                "\"Send to the Claude app\" copies one complete prompt: your question, the cards, neighbours, dignities and the numbered passages. Choose Claude in the list, or paste it there. No key and no extra cost.",
                "Copy the answer, come back and tap \"Paste an answer\". The app checks that every number points to a real passage and that no card is left out or invented. Tap any gold number to read the passage.",
                "\"Read on this phone\" uses Gemini Nano, card by card, with nothing leaving the phone. It is short and simpler than Claude.",
                "Answer its questions, draw a clarifier for a position, and send the second round. Save to journal keeps it all.",
                "\"Edit the instructions\" changes how the reader works for good; \"Back to the original\" undoes it."), "tarot reading interpret clarifier claude gemini nano aicore"),
        GuidePage("AI on this phone (AICore)", "Archive, Ask your books · or under a tarot reading", "Gemini Nano runs inside the phone through Google's AICore. Keep AICore installed: the app reaches the model through it.",
            listOf("There is nothing to connect. Open Archive, Ask your books, and choose \"On this phone\". The line in gold names the model in use.", "If it says downloadable, tap Download and stay on Wi-Fi.", "If it says unavailable although the AICore app lists the model, open the AICore app once, run any prompt with that model, then come back. Restart the phone if it stays so.", "Pick \"Gemini Nano 4 Fast (preview)\" by hand if Automatic chooses another."), "aicore gemini nano local model hermes"),
        GuidePage("Hypersigils", "Workshop, Hypersigils", "One wish told in five plates: seed, root, field, crown, whole. Your own statement's sigil is cut into each.", listOf("Choose a wish and write your own statement; the sigil changes with it.", "Work one plate at a time and write in the box under it. Take the real step the third plate asks for before you open the fourth.", "Tap a plate to gaze at it full screen."), "hypersigil sigil story"),
        GuidePage("Consecrate the four weapons", "Workshop, Working temple", "The full elemental consecration, step by step, with the stars drawn by your finger.", listOf("Choose Fire, Air, Water or Earth. The rite is long: about seventy acts. Give it an hour.", "When a weapon is asked for, it lies glowing on the altar: touch it.", "The long prayers are described, not copied, because the book is in copyright. Read them from your copy at the pages given."), "consecrate dagger wand cup pentacle"),
        GuidePage("Find anything: the command palette", "Today, the ⌕ at the top", "One bar that goes, does and finds.", listOf("Tap ⌕ at the top of Today.", "Type a place (\"mansions\", \"circle\"), an action (\"Mars hour\") or any name (\"Bael\", \"LBRP\").", "Tap a result. \"Search everything\" at the bottom opens the full archive search."), "search palette find"),
        GuidePage("Today", "the first tab", "The present hour and day, the Moon, your practice, what is coming, and the best rites now.", listOf("The chapter strip under the header jumps between Now, Practice, Moon, Day, Hours, Transits and Hymn.", "The ring round the Today tab shows how far into the planetary hour you are, in the hour ruler's colour.", "Tap a folio title to open it; your choice is remembered.")),
        GuidePage("Choosing a time: elections", "Cosmos, Elect tab · or palette: \"Mars hour\"", "Scores each hour of a planet over the next 14 days and says why.", listOf("Pick the planet and whether the work draws or banishes.", "The summary says how many hours are free of cautions and what holds them all back.", "Tap \"Why?\" on an hour for the rules and pages behind each point.")),
        GuidePage("May I petition this planet now?", "Cosmos, Planetary condition", "Five tests from the Picatrix tradition for each planet: dignity, direction, the Sun's beams, the Moon increasing, the Moon joined to it.", listOf("Open Planetary condition with \"Now\" selected.", "Each planet shows how many of five tests it passes and which fail.")),
        GuidePage("Your chart read in full", "Cosmos, Extended chart, Reading", "Each planet's place, condition, house, aspects, what each of your books says, its magic, and how to work with it.", listOf("Set your birth data first (Settings).", "Open Extended chart; the Reading tab is first.", "Books are kept apart with their pages; the working rules are labelled as composed.")),
        GuidePage("Transits today", "Cosmos, Today tab, Transits to your chart", "Which planets touch your chart now, what it means for practice, and which houses it stirs.", listOf("Tap a transit to open its meaning, the practice advice and where it lands in your houses.")),
        GuidePage("Rituals: reading and doing", "Grimoire, Rituals · or palette", "Every rite from your books, with safety first, what to visualise, the postures, the steps and the sources.", listOf("A ⚠ box opens the page when a rite has cautions: read it before you begin.", "\"See it\" plays the visualisation step by step (Qabalistic Cross, Middle Pillar, LBRP so far).", "\"Begin\" opens the full-screen player: tap anywhere to count repetitions, start a timer, and open \"How to\" for the diagram, the pose and how to pronounce the names.", "Finishing logs the session in your journal with the sky.")),
        GuidePage("The circle of art and the AR studio", "Cosmos, Circle of art; or search \"AR studio\"", "Your room through the camera, with the circle, the quarters, the Tree and your figures laid into it at true size.", listOf("Move the phone over the floor until it is found, then tap where you will stand. The circle turns itself to true East by the compass; drag sideways to fine-tune, or face East and press \"I am facing East\" where metal upsets the compass.", "Circle: Circle of art, the Heptameron circle for this hour, your Nova Genesis circle, the Goetia circle with its triangle (1904 plate, the book's colours), or the Key of Solomon circle (Mathers, figure 2), 6 to 11 ft. The AR button at the top of Today opens the studio.", "Quarters: the flaming pentagrams (lesser, greater by element, supreme) or hexagrams stand East, South, West and North, each with its stroke order.", "Tree: the whole Tree on the floor, or \"Walk one path\": a door-sized trump stands ahead; walk through it into the next Sephirah, where its names stand round you.", "Vision: the Qabalistic Cross, Middle Pillar or pentagram ritual stands life-size before you, one step at a time.", "Table: choose a seal, pentacle, kamea, talisman or your own sigil, pick a size, lay it flat or stand it up, and tap the altar. Candle: a working from your books stands as a card beside the candle.", "Tarot: any of the 78 cards stands before you, door-sized to walk up to or smaller to sit before, from the Golden Serpent deck or a deck you imported (Thoth, Rider-Waite-Smith) under Grimoire, Tarot, Decks. The doors on the Tree are the trumps of the same deck.", "Full AR needs light and detail to see by. In a dim room press Light (the torch) or add a lamp, and move slowly; \"Place at my feet\" works even when no floor is found. For candlelit work use Compass AR, which needs no light.", "Two engines. Full AR (ARCore) fixes things to the real floor and follows you as you walk. Compass AR needs only the camera and compass: things keep their true direction and distance but do not lock to surfaces, and you walk the Tree by counted steps. Switch between them at the top.", "If Full AR stops with an internal error the app stays open and shows a report with ARCore's own log lines: press Copy report and send it, then carry on in Compass AR.", "\"Hide\" clears the screen, descriptions included. In Compass AR, tap a Sephirah's disc or a path's door to read about it, and tap empty floor to put the description away; tap the description itself to fold it to its title. Tree tab: choose the door size and whether each card has its title under it. Walk round the projected circle once with chalk if you want a mark on the real floor.", "Full AR needs no found floor: press \"Place at my feet\" or tap, and the layout is set by the phone's height; when ARCore later finds the real floor under it, the layout settles onto it and says so. \"Save a photo of the scene\" puts the camera view with the overlays, without the controls, in your gallery under Pictures/Hyparxis.", "Full AR, Lab: the green line shows pictures drawn and camera pictures each second, the work per frame, stalls, and whether ARCore is tracking. Change focus, draw rate or camera set-up one at a time; \"Copy a report now\" saves the readings even when nothing has failed.")),
        GuidePage("Ritual mode: hands-free, read aloud, large type", "Any rite, Begin", "Switches at the top of the ritual player. They stay as you leave them. The screen stays on while the player is open.", listOf("Buzz when a timer ends (on at first): a short vibration marks the end of a step's timer.", "Hands-free: tap anywhere, press volume down, or knock on the table beside the phone to go to the next step; volume up goes back. A step's timer moves on by itself when it ends. On a counting step, taps count first; after the last, the next tap goes on.", "The knock is felt by the motion sensor, not heard: the phone must be lying still, and handling it does not count.", "Read aloud uses the phone's own voice. Names that carry a pronunciation note are shown, not spoken.", "Large type is for reading from across the room.")),
        GuidePage("Sky ring in AR", "AR studio, Circle tab, in either engine", "The zodiac and the seven planets as they stand over you now, laid round your circle with true North at the top.", listOf("Each sign's wedge runs between the compass directions where it begins and ends at this moment, so the wedges are unequal; signs below the horizon are dimmed.", "A planet is a filled disc when it is above the horizon and a hollow one when below. Where planets crowd together they are eased apart, and a line from the inner edge marks each one's true direction.", "ASC, MC, DSC and IC are ticked where the zodiac meets the horizon and the meridian. Everything is written to be read from the middle of the circle.", "It is redrawn each minute. It shows where things are and reads nothing into it.")),
        GuidePage("Candle", "Search \"Candle\"", "A candle that burns for the time you set, in any colour, carved with your words.", listOf("Choose how long it lasts (fifteen minutes to seven days), its shape and its colour, then press Light. It burns by the clock, so it has burned the right amount when you come back, even if the app was closed.", "Carve words, names, runes and signs: type them, or tap the signs in the row. The carving is lost from the top as the wax goes. A taper carries one letter to a line.", "Tap the candle to hide the controls for gazing. \"Beside a real candle\" adds the safety reminders and keeps time for the real flame.", "The drawn flame gives no signs: it moves by arithmetic. Read omens only from a real candle.")),
        GuidePage("Phone check and fault reports", "Search \"Phone check\"", "One tap checks what AR and the reminders depend on; every fault report is kept and can be copied at once.", listOf("Run the check and copy it when something misbehaves: power saving, heat, memory, sensors, permissions, cameras and ARCore are each marked OK or CHECK.", "The last fifteen fault reports are kept. \"Copy all\" puts them in one paste.", "Backups are in Settings: the encrypted backup holds your journal, settings, birth profile and files.")),
        GuidePage("Daily practice", "Today, the Daily practice card · or palette: \"Daily practice\"", "Morning and Bedtime sets of things to say, pray, breathe and do, from your books, and a browser of the whole library.",
            listOf("Choose the time you have (5, 15, 30 or 60 minutes). The set stays the same all day; nothing in it comes back tomorrow.",
                "Open an item to see its source, safety notes, steps and words. Lengths the book does not give are the app's estimate; an item said many times is counted as one saying times the count.",
                "Where the record holds the original tongue, choose English, Original or Both. Transliterations and English are shown only as the book gives them. Read aloud uses the English; original letters are never spoken.",
                "Tap ☆ to keep an item among your favourites. Browse can show only favourites, only items with an original tongue, or one tongue. Favourites come up a little more often in the sets.",
                "\"Record this in my voice\" keeps your own reading of an item on this phone. On a set with recordings, \"Play my recordings\" plays them in order; at Bedtime a sleep timer (5 to 30 minutes) fades the sound out and stops.",
                "Rate an item after use (1 to 5); it steers tomorrow's choice.",
                "Books lists each book with counts from the library: all its items, how many the Morning and Bedtime sets can use, its kinds, original tongue, flagged and withheld items, and its rights as recorded. Books are sorted by the number the sets can use. That number shows how much of a book is usable here, not how good the book is.",
                "Tap a book for its Course: its items in the book's own order (by page, or by line for a plain-text copy), a few each day. Choose 5, 15, 30 or 60 minutes a day, then start. Spells, items flagged adult and withheld items are not in a course; the course says how many are left out, and they stay in Browse.",
                "\"Done for today\" marks the day. Every fifth day begins with a short look back at earlier items. The streak counts days in a row with a course day done, in any book. Morning shows \"Continue\" while a course is under way. Reset a course from its page (you are asked first; the streak is kept).",
                "Workings meant to harm, bind or compel a person are kept in full with a warning, so that you can recognise one and never do one unawares. They are hidden in Browse until you turn on \"Show flagged workings\", and they carry a red \"flagged\" tag.",
                "The app never puts a flagged working, or an item it does not offer as a practice, in a set, a course or \"Continue\"; read aloud, the counter, recording and logging are off for flagged workings.",
                "Practices that risk your own body are shown as the source prints them, with the safety notes first, and are not offered as practice.")),
        GuidePage("Psalms: uses from your books", "Grimoire, Psalms · Today, the psalm of the day · or palette: \"Psalms\"", "Every use of a psalm that five of your books give (Riva, Laremy, Baal-Shem, Kent, Swart), found by need or by psalm.",
            listOf("By need: pick a need (protection, health, court, travel, sleep ...) or type one. Every psalm any book gives for it is listed, the psalms more books give first; each book's use is its own card with book and page.",
                "Tap a card for the steps, materials, timing, names to say and the page. \"Open in Daily practice\" opens the same use there, with the counter and read aloud.",
                "By psalm: type 1 to 150. Every book's uses are shown book by book, with one line where the books give different kinds of use, and the psalm in full.",
                "Numbering: these books number the psalms as the Hebrew and the King James do. Catholic and Orthodox books (Greek and Latin numbering) are one lower from Psalm 10 to 147. Turn on \"I have a Greek or Latin number\" to type theirs.",
                "Uses meant to harm, bind or compel follow the same \"Show flagged workings\" switch as Daily practice and open with a warning.",
                "On Today, a card gives the psalm the Singer prayer book appoints for the day of the week."), "psalm psalms psalter need verse"),
        GuidePage("Placements in depth: readings by tradition", "Cosmos, Extended chart, Placements in depth", "Each placement of your chart with what each of your books says of it, grouped by tradition.",
            listOf("Under each placement the books are grouped: Hellenistic, medieval, Indian, Renaissance, 19th century, modern, then books whose tradition is not stated.",
                "\"Show readings from\" at the top keeps one tradition only. The short explanation of each placement always stays.",
                "Each planet has \"The nature of\" the planet, and the Ascendant has its rising sign: Burgoyne's Light of Egypt (1889, Hermetic Brotherhood of Luxor) reads these.",
                "Burgoyne's \"rising\" and \"mid-heaven\" readings are listed under the 1st and 10th whole-sign places; his label says which he meant."), "placements tradition burgoyne light of egypt filter"),
        GuidePage("Fixed stars (Robson)", "Cosmos, Extended chart, Fixed stars (Robson)", "Vivian Robson's fixed stars (1923): which stars touch your natal chart and the sky now, with his words and page.",
            listOf("A star counts when a planet, the Ascendant, the Midheaven or a lot is within the orb of it in longitude; the star's latitude is shown beside it.",
                "The orb is Robson's when his record gives one figure, else 1°, the app's default. The chips change it; your choice is kept.",
                "Robson printed positions for 1920. The app moves them to the date with its own astronomy engine (the model that places the planets). Robson's own rate is shown for comparison.",
                "For each touch: his nature of the star, his general influence, and his text for that planet, rising or culminating, with the page. Where he gives none, the app says so.",
                "\"All stars\" lists every star with today's place. A note marks figures the reader found hard to read in the scan.",
                "When his mansions are in the record, the Moon's mansion now is shown by his limits.",
                "Until his book is read into the app, the tab says \"no source yet\". The older \"Fixed stars (your chart files)\" tab shows the stars printed on your own chart sheets."), "fixed stars robson constellation star conjunction mansion"),
        GuidePage("Orphic hymns: two translations", "Grimoire, Orphic hymns, \"Two translations\" · or palette", "Thomas Taylor's 1824 translation in full with its incense, and Sara Mastros's Orphic Hymns Grimoire for the same hymn, one under the other.",
            listOf("The list gives each hymn's number, the god as each book names it, Taylor's incense and a planet where Taylor's record gives one.",
                "The books are joined by hymn number; the hymn page says so. A hymn only one book has is left unpaired.",
                "\"Pray this\" opens Taylor's hymn in the ritual player; \"Open in Daily practice\" opens it there.",
                "Mastros's own English is in copyright: the app gives her uses and directions restated, and the workings she builds on the hymn, with pages.",
                "Hymns the Temple of Solomon crash course reprints from Taylor are listed once in Daily practice, under Taylor, marked \"same text\"."), "orphic hymn taylor mastros translation"),
        GuidePage("Practice journal and check-ins", "Today, Practice journal", "Your log, streak, and the follow-ups a day, three days, a week and a month after a working.", listOf("Log from the ritual player or \"Log as done\".", "Check-ins due appear on Today and in the journal.")),
        GuidePage("Long operations", "Cosmos, Long operations", "Novenas, nine-day preparations, Saint Cyprian's thirty nights, a lunar month, Abramelin's six moons, or your own length.", listOf("Begin an operation and choose its first day.", "Mark each day kept; missed days are listed so you can mark them.")),
        GuidePage("Intent studio", "Cosmos, Intent studio", "Write a statement of intent, check its wording, see its sigil, and repeat it aloud.", listOf("Write and keep the statement.", "Set the daily count (3, 7, 9, 21 or 108).", "\"Speak the rest\" has the phone speak it with you and counts each one.")),
        GuidePage("Words of power and Solomon's spirits", "Cosmos, Moon section", "The voces magicae of the papyri with every rite that uses them; the Testament's spirits by complaint, star and thwarting angel.", listOf("Search by a word, a god's name or a purpose.")),
        GuidePage("Your place, recently opened, favourites", "Today, under CONTINUE · Archive, under the search box", "The app keeps where you were, lists what you opened lately, and keeps one page of everything you starred.", listOf(
            "Closing the app keeps the Grimoire's whole back stack, each list's scroll, and the tab open in the Cosmos and the Grimoire. The app opens on Today; \"Back to where you were\" takes you back.",
            "\"Recently opened\" lists the last 20 rituals, prayers, practice items, readings, books, cards, spirits and chart pages, with when. Tap one to open it again.",
            "Tap ☆ at the top right of a rite, spirit, card, book, hymn or correspondence page to star it. Rituals and practice items keep the stars they had. \"Favourites\" shows them all, by kind.",
            "Search boxes remember your last ten searches; they show under the empty box. ✕ clears the box.",
            "After deleting a journal entry, a reading, a favourite or a recording, \"Undo\" shows for five seconds.",
            "Text size (small, normal, large, very large) is in Settings, Comfort and privacy. It changes every letter in the app."), "recent favourites star undo text size place"),
        GuidePage("Back up your data", "Archive, Settings", "Encrypted backup with a passphrase (everything), or a quick plain zip.", listOf("Use the encrypted backup for anything private; keep the file on Drive.")),
        GuidePage("New in this version", "Today, the strip at the very top", "The newest tools, each with an Open button, so that nothing new stays hidden.",
            listOf("Tap Open under a tool to go straight to it in the Workshop.", "\"Hide\" puts the strip away until the next version, when it comes back with that version's tools.",
                "\"What's new\" opens once after each update with a few lines for every version since the last one you saw."), "new version what's new latest strip"),
        GuidePage("Sacred plate composer", "Workshop, Making, Sacred plate composer · or palette: \"plate\"", "A sacred plate built in layers: a frame, exact geometry, a planetary square and rings of psalm verses, saved as a picture or a PDF.",
            listOf("Choose the frame, the geometry and the planet; the square comes from the app's table of kameas, with its sums checked.",
                "Add psalm-verse rings in English (King James) or Hebrew (Leningrad text). Micrography writes a whole psalm along the lines in very small letters; a legibility guard says when the letters get too small.",
                "The seal tracer draws a name's path over the planetary square; it is labelled as traced by the app.",
                "\"From this moment\" sets the plate for the present hour and Moon.",
                "Save as a picture (2048 or 4096 px), a true-size PDF, a tiled PDF to print on A4 or Letter and join, or a colouring page."), "plate composer kamea micrography psalm ring seal pdf colouring"),
        GuidePage("Ars Sacra", "Workshop, Making, Ars Sacra", "The symbols, decans, Tree colours and 72 triads from your Ars Sacra lab files, each with its source and how sure it is.",
            listOf("Symbols: search 2,149 symbols; a symbol's page shows its links to other symbols and where the lab's sources disagree.",
                "Decans: the 36 decans side by side in five rival sources, never merged into one.",
                "Tree: the colours and attributions of the Tree of Life as the lab records them.",
                "72 triads: the letter triads of the 72-fold name (consonants only, as the lab gives them).",
                "About: what was imported from the lab and what was left out."), "ars sacra symbols motif decans triads tree lab"),
        GuidePage("Sacred geometry lab", "Workshop, Making, Sacred geometry lab", "Thirty-one constructions with compass and straightedge, drawn one step at a time.",
            listOf("Pick a construction from the list. Next and Back walk through its steps; each step says what is drawn.",
                "Where a construction has measurements you can change, change them and watch the figure redraw; \"Reset to the data's defaults\" puts them back.",
                "Each construction says how sure the lab is of it. Constructions the lab lists but has not yet drawn are listed by name only."), "geometry construction compass straightedge vesica"),
        GuidePage("Sacred architecture", "Workshop, Making, Sacred architecture", "Study pages on temples, pyramids, cathedrals, stone circles and sound in sacred buildings.",
            listOf("Open a page for its claims. Each claim is marked established, claimed or quarantined (set aside as unsupported), with its source.",
                "The acoustics pages give measurements and say how sure each one is."), "architecture temple pyramid cathedral acoustics"),
        GuidePage("Angels", "Workshop, Making, Angels", "672 entries from Richard Webster's Encyclopedia of Angels, with page numbers.",
            listOf("Find: type a name or a spelling, or filter by planet, day, sign and more.",
                "By date: the angel the book gives for any date; where the book's table and its entries disagree, both are shown.",
                "Today: the angels for today. Index: the angels by heaven, choir, Tarot trump and other headings.",
                "Fallen angels are hidden until you turn on their switch; entries the book marks as coercive follow \"Show flagged workings\".",
                "Search in the Archive finds angels too, and opens the angel's page."), "angels webster angel date guardian"),
        GuidePage("Kemet", "Workshop, Making, Kemet", "Rosemary Clark's Egyptian temple calendar, hours, ceremonies and Neteru (The Sacred Magic of Ancient Egypt), as the book assigns them.",
            listOf("Today: what the calendar gives for today. Ceremonies: the 57 rites with their steps and pages.",
                "Calendar, Hours, Neteru and Tables: the book's months, decans, night hours, gods and tables. Items the reader was unsure of say so.",
                "A working the record flags follows \"Show flagged workings\" and opens with a warning."), "kemet egypt egyptian neteru clark calendar hours"),
        GuidePage("Genii", "Workshop, Making, Genii", "The 72 genii of A. M. Janos's The 72 Genii of the Tetragrammaton, each as printed, with its KJV psalm verse.",
            listOf("Now: three genii for this moment, by the record's rules: the Sun's degree (n = floor(L/5)+1 from 0° Aries), the printed date span, and the 20-minute slot of the day.",
                "Birth: the same three from the birth data in Settings (it is not shown or stored by this tool).",
                "Wheel: 72 sectors; tap one. List: search by number, name, office, sign, planet or Rudd. A genius's page compares it with The 144, each book apart.",
                "Printed errors (a misprinted date span, a boundary minute, an odd psalm reference) are shown beside the printed value, never mended silently."), "genii genius shem 72 janos tetragrammaton rudd"),
        GuidePage("Heptarchia (Easy Enochian)", "Workshop, Making, Heptarchia", "Goldsmith's beginner's book on Dee's seven Kings and Princes, beside Dee's own Compendium.",
            listOf("Now: the King and Prince of the planetary day (from sunrise), their hours today, and whom the book's ladder (Best, Good, Acceptable, Backup, Emergency) allows in this hour.",
                "A King works in his own planet's hour; a Prince on the same day in another hour from the book's table. The book says this is Dee's; the app has not checked it against Dee.",
                "By goal: the book's goal table and the next right day and hour for each name.",
                "Working: the nine-phase working step by step, with Dee's Oration, the Keys and the conjurations of Carmara and Hagonel in full; every working ends with the licence to depart.",
                "Seals, ministers and per-entity conjurations are not in the book; the screen says so."), "heptarchia enochian dee kings princes carmara hagonel bobogel goldsmith"),
        GuidePage("Psalm amulets (Swart, Part 2)", "Workshop, Making, Psalm amulets", "Swart's uses of Psalms 42 to 89, with Names, ciphers and a recitation counter.",
            listOf("Finder: a need or a psalm number; Swart's index and his uses, and optionally the app's other psalm uses, each labelled by book.",
                "Psalm: every use of one psalm, with the psalm in the KJV.",
                "Names and ciphers: Atbash, Albam and Achas Beta (with Ayak Bachar groups) on letters you type or take from a Hebrew verse. Hebrew the record calls garbled says \"needs checking against the page image\".",
                "Counter: counted recitation with the counts Swart gives. Flagged uses follow \"Show flagged workings\" and have no counter."), "psalm amulet swart atbash albam achas names counter recitation"),
        GuidePage("Looks: themes, ornaments and illuminated pages", "Archive, Settings, Theme packs and Look and feel", "How to give the app the sacred-art look added in versions 1.02 to 1.04.",
            listOf("Theme packs: choose Maximal Gold, Lapis, Diagram Noir or Illuminated parchment (the one light theme). Choosing a pack also sets its own background; set the background again afterwards if you want another.",
                "Look and feel: Decorative touches on, then Ornament density (Minimal, Classic, Rich or Maximal).",
                "Illuminated pages are on by themselves at Rich and Maximal. Background: Stars, Lattice, Guilloche or Plain.",
                "\"Reduce decoration for reading\" keeps text pages plain whatever the density."), "theme themes ornament illuminated parchment lapis gold look"),
        GuidePage("Golden Serpent card text", "Grimoire, Tarot, any card", "Each card of the Golden Serpent deck with its full description from your own file, word for word.",
            listOf("Open a card: the description, its subtitle and the notes shared by the Aces, the small cards and the courts are shown with the card."), "golden serpent tarot card description"),
        GuidePage("Flagged workings everywhere", "Rituals, Formularium and Search, beside Daily practice and Psalms", "Workings meant to harm, bind, coerce or compel a person are hidden unless you ask for them.",
            listOf("One switch, \"Show flagged workings\", is shared by Daily practice, Psalms, Angels, Kemet, the Rituals list (under Filters), the Formularium and Search.",
                "With it on, flagged workings are listed with a plain warning and a red \"flagged\" tag; in Search a warning shows before one opens.",
                "Whatever the switch, they are never suggested: Best rites now, Best now and Today's practice leave them out."), "flagged harm binding curse baneful coercive switch warning")
    )
    fun search(q: String): List<GuidePage> { val w = q.trim().lowercase(); if (w.isEmpty()) return PAGES
        return PAGES.filter { (it.title + " " + it.what + " " + it.words + " " + it.steps.joinToString(" ")).lowercase().contains(w) } }
}

@Composable
fun GuideScreen(accent: Color, onBack: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf(GuideState.topic.value) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("How to", "Every main tool: where it is and how to use it", accent, onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("What do you want to do?") }, singleLine = true) }
        items(Guide.search(q)) { g -> Column(Modifier.fillMaxWidth().clickable { open = if (open == g.title) null else g.title }.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(g.title, color = accent, fontSize = 16.sp); Text("Where: ${g.area}", fontSize = 12.sp, color = Dim)
            if (open == g.title) { Text(g.what, Modifier.padding(top = 4.dp), fontSize = 14.sp); g.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 14.sp, lineHeight = 20.sp) } } } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** The first-run tour (owner request): a few pages that say what the app is and set up place and birth data. Shown once; Settings can show it again. */
object Tour {
    fun seen(ctx: android.content.Context) = ctx.getSharedPreferences("tour", 0).getBoolean("seen", false)
    fun done(ctx: android.content.Context) = ctx.getSharedPreferences("tour", 0).edit().putBoolean("seen", true).apply()
    fun reset(ctx: android.content.Context) = ctx.getSharedPreferences("tour", 0).edit().putBoolean("seen", false).apply()
}

@Composable
fun TourScreen(onSettings: () -> Unit, onFinish: () -> Unit) {
    val pages = listOf(
        Triple("Hyparxis", "A private observatory, library and practice book for the Great Work: the sky computed on this phone, your books mined into rites, names and correspondences, and your practice kept.", "✦"),
        Triple("Five rooms", "Today: the hour, the Moon and your practice.\nCosmos: the sky, elections, your chart, the circle.\nGrimoire: rituals, spirits, correspondences.\nWorkshop: tools for making.\nArchive: search, books, study and settings.", "☉"),
        Triple("Your place and birth", "The hours, elections and readings need where you are and, for your chart, when and where you were born. They stay on this phone.", "♁"),
        Triple("Find and do anything", "Tap ⌕ on Today for the command palette: type \"Mars hour\", \"circle\", \"LBRP\" or any name.", "⌕"),
        Triple("Safety and sources", "Rites with cautions open with a ⚠ box. Every reading names its book and page; anything composed is labelled. Where your book differs, your book leads.", "⚠"),
    )
    var i by rememberSaveable { mutableIntStateOf(0) }; val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(Night).statusBarsPadding().navigationBarsPadding().padding(24.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextButton({ Tour.done(ctx); onFinish() }) { Text("Skip") } }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(pages[i].third, fontSize = 64.sp, color = Gold); Spacer(Modifier.height(16.dp))
            Text(pages[i].first, fontSize = 28.sp, color = Ink, fontFamily = TitleFont, textAlign = TextAlign.Center); Spacer(Modifier.height(12.dp))
            Text(pages[i].second, fontSize = 17.sp, lineHeight = 25.sp, color = Ink, textAlign = TextAlign.Center)
            if (i == 2) Button({ onSettings() }, Modifier.padding(top = 16.dp)) { Text("Set place and birth data") } }
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { pages.indices.forEach { k -> Text(if (k == i) "●" else "○", Modifier.padding(4.dp), color = Gold) } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton({ if (i > 0) i-- }, enabled = i > 0) { Text("Back") }
                Button({ if (i < pages.size - 1) i++ else { Tour.done(ctx); onFinish() } }) { Text(if (i < pages.size - 1) "Next" else "Begin") } } }
    }
}
