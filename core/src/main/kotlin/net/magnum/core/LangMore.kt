package net.magnum.core

/**
 * Arabic, Latin and Coptic for the Languages screen (owner request, 2 Dec 2026).
 * Arabic abjad values: the eastern (Mashriqi) and western (Maghribi) orders, which differ in six letters. Test vectors: الله = 66,
 * the basmala = 786, محمد = 92. Latin letter numbers: Agrippa, Three Books II.20, read from the table on pdf p. 326 of the owner's copy.
 * Letter sounds are given as teaching descriptions; old pronunciations are reconstructions, and say so on screen.
 */
object Arabic {
    data class Letter(val glyph: Char, val name: String, val translit: String, val sound: String, val east: Int, val west: Int, val sun: Boolean)

    /** The 28 letters in abjad order (eastern values ascending). */
    val LETTERS = listOf(
        Letter('ا', "alif", "ā / ʾ", "long a; also carries the glottal stop (hamza)", 1, 1, false),
        Letter('ب', "bāʾ", "b", "b", 2, 2, false),
        Letter('ج', "jīm", "j", "j as in jar (g in Egypt)", 3, 3, false),
        Letter('د', "dāl", "d", "d", 4, 4, true),
        Letter('ه', "hāʾ", "h", "h, always sounded", 5, 5, false),
        Letter('و', "wāw", "w / ū", "w, or long u", 6, 6, false),
        Letter('ز', "zāy", "z", "z", 7, 7, true),
        Letter('ح', "ḥāʾ", "ḥ", "a strong breathed h from the throat", 8, 8, false),
        Letter('ط', "ṭāʾ", "ṭ", "t with the tongue drawn back (emphatic)", 9, 9, true),
        Letter('ي', "yāʾ", "y / ī", "y, or long i", 10, 10, false),
        Letter('ك', "kāf", "k", "k", 20, 20, false),
        Letter('ل', "lām", "l", "l", 30, 30, true),
        Letter('م', "mīm", "m", "m", 40, 40, false),
        Letter('ن', "nūn", "n", "n", 50, 50, true),
        Letter('س', "sīn", "s", "s", 60, 300, true),
        Letter('ع', "ʿayn", "ʿ", "a voiced squeeze of the throat; no English equal", 70, 70, false),
        Letter('ف', "fāʾ", "f", "f", 80, 80, false),
        Letter('ص', "ṣād", "ṣ", "s with the tongue drawn back (emphatic)", 90, 60, true),
        Letter('ق', "qāf", "q", "k made far back at the uvula", 100, 100, false),
        Letter('ر', "rāʾ", "r", "rolled r", 200, 200, true),
        Letter('ش', "shīn", "sh", "sh", 300, 1000, true),
        Letter('ت', "tāʾ", "t", "t", 400, 400, true),
        Letter('ث', "thāʾ", "th", "th as in thin", 500, 500, true),
        Letter('خ', "khāʾ", "kh", "ch as in Scottish loch", 600, 600, false),
        Letter('ذ', "dhāl", "dh", "th as in this", 700, 700, true),
        Letter('ض', "ḍād", "ḍ", "d with the tongue drawn back (emphatic)", 800, 90, true),
        Letter('ظ', "ẓāʾ", "ẓ", "emphatic dh / z", 900, 800, true),
        Letter('غ', "ghayn", "gh", "a gargled g, like French r", 1000, 900, false))
    private val BY = LETTERS.associateBy { it.glyph }

    /** How written forms that are not one of the 28 are counted. Each choice is a named convention, shown beside the sum. */
    data class Rules(val western: Boolean = false, val taMarbutaAs400: Boolean = false, val hamzaCounts: Boolean = true, val alifMaqsuraAsAlif: Boolean = false)

    data class Counted(val written: Char, val asLetter: Char?, val value: Int, val note: String)

    private fun isMark(c: Char) = c in 'ً'..'ٟ' || c == 'ٰ' || c == 'ـ' || c in 'ۖ'..'ۭ'

    /** Letter-by-letter count. Vowel marks, shadda and the stretching stroke carry no number; anything else unrecognised is listed with value 0. */
    fun count(s: String, r: Rules = Rules()): List<Counted> = s.filter { !it.isWhitespace() && !isMark(it) }.map { c ->
        fun v(l: Char, note: String = "") = BY.getValue(l).let { Counted(c, l, if (r.western) it.west else it.east, note) }
        when (c) {
            in BY.keys -> v(c)
            'أ', 'إ', 'ٱ' -> v('ا', "alif with hamza or wasla, counted as alif")
            'آ' -> v('ا', "alif with madda, counted as one alif")
            'ة' -> if (r.taMarbutaAs400) v('ت', "tāʾ marbūṭa counted as tāʾ") else v('ه', "tāʾ marbūṭa counted as hāʾ")
            'ى' -> if (r.alifMaqsuraAsAlif) v('ا', "alif maqṣūra counted as alif") else v('ي', "alif maqṣūra counted as yāʾ")
            'ؤ' -> v('و', "hamza on wāw, counted as wāw")
            'ئ' -> v('ي', "hamza on yāʾ, counted as yāʾ")
            'ء' -> if (r.hamzaCounts) v('ا', "hamza alone, counted as alif") else Counted(c, null, 0, "hamza alone, not counted")
            else -> Counted(c, null, 0, "not one of the 28 letters")
        }
    }
    fun abjad(s: String, r: Rules = Rules()): Int = count(s, r).sumOf { it.value }

    /** "Rule of the Name" (al-Jawāhir al-Lāmiʿa, record UPLD-2026D-11): value reduced by sevens, 1 Sun, 2 Moon, 3 Jupiter, 4 Mercury,
     *  5 Mars, 6 Venus, 7 Saturn. The book says only "reduce according to the number"; remainder 0 is taken as 7 (Saturn). */
    val RULE_OF_NAME = listOf("Saturn", "Sun", "Moon", "Jupiter", "Mercury", "Mars", "Venus")
    fun planetOfName(value: Int): String = RULE_OF_NAME[((value % 7) + 7) % 7]
    /** Spouse compatibility in the same book: (value of the man + value of the woman) reduced by sevens, read by the same table.
     *  Jupiter, Venus, Sun favourable; Mercury neutral; Saturn, Mars, Moon call for a mitigating talisman. */
    fun compatibility(a: Int, b: Int): Pair<String, String> { val p = planetOfName(a + b)
        return p to when (p) { "Jupiter", "Venus", "Sun" -> "favourable"; "Mercury" -> "neutral"; else -> "needs spiritual help (a mitigating talisman)" } }
    /** Daily recitation counts by planet in the same book (the bases of the planetary squares). */
    val DAILY_COUNT = mapOf("Sun" to 111, "Moon" to 369, "Mars" to 65, "Mercury" to 260, "Jupiter" to 34, "Venus" to 175, "Saturn" to 15)
    fun letter(c: Char): Letter? = BY[c]

    /** "al-" before a sun letter is written but the l is not said: the letter after it doubles (al-shams is said ash-shams). */
    fun article(word: String): String? {
        val w = word.filter { !isMark(it) }
        if (!w.startsWith("ال") || w.length < 3) return null
        val l = BY[w[2]] ?: return null
        return if (l.sun) "Sun letter ${l.name}: the l of al- is silent and ${l.translit} is doubled" else "Moon letter ${l.name}: the l of al- is sounded"
    }

    data class Word(val arabic: String, val translit: String, val meaning: String, val group: String)
    /** Standard Arabic words the star and letter books use constantly. Values on screen are computed from the spelling, not typed. */
    val WORDS = listOf(
        Word("الشمس", "al-Shams", "the Sun", "Planets"), Word("القمر", "al-Qamar", "the Moon", "Planets"), Word("عطارد", "ʿUṭārid", "Mercury", "Planets"),
        Word("الزهرة", "al-Zuhara", "Venus", "Planets"), Word("المريخ", "al-Mirrīkh", "Mars", "Planets"), Word("المشتري", "al-Mushtarī", "Jupiter", "Planets"), Word("زحل", "Zuḥal", "Saturn", "Planets"),
        Word("نار", "nār", "fire", "Elements"), Word("هواء", "hawāʾ", "air", "Elements"), Word("ماء", "māʾ", "water", "Elements"), Word("تراب", "turāb", "earth, dust", "Elements"),
        Word("الأحد", "al-Aḥad", "Sunday (the first)", "Days"), Word("الاثنين", "al-Ithnayn", "Monday (the second)", "Days"), Word("الثلاثاء", "al-Thulāthāʾ", "Tuesday", "Days"),
        Word("الأربعاء", "al-Arbiʿāʾ", "Wednesday", "Days"), Word("الخميس", "al-Khamīs", "Thursday", "Days"), Word("الجمعة", "al-Jumʿa", "Friday (the gathering)", "Days"), Word("السبت", "al-Sabt", "Saturday", "Days"),
        Word("حرف", "ḥarf", "letter (plural ḥurūf)", "Terms"), Word("علم الحروف", "ʿilm al-ḥurūf", "the science of letters", "Terms"), Word("وفق", "wafq", "magic square (plural awfāq)", "Terms"),
        Word("طلسم", "ṭilasm", "talisman", "Terms"), Word("خاتم", "khātam", "seal, signet ring", "Terms"), Word("منزل", "manzil", "mansion, station (plural manāzil)", "Terms"),
        Word("منازل القمر", "manāzil al-qamar", "the mansions of the Moon", "Terms"), Word("برج", "burj", "zodiac sign, tower (plural burūj)", "Terms"), Word("كوكب", "kawkab", "planet, star", "Terms"),
        Word("فلك", "falak", "celestial sphere", "Terms"), Word("ساعة", "sāʿa", "hour", "Terms"), Word("ملك", "malak", "angel", "Terms"), Word("روحانية", "rūḥāniyya", "the spirit of a planet or letter", "Terms"),
        Word("بخور", "bukhūr", "incense", "Terms"), Word("دعوة", "daʿwa", "invocation, call", "Terms"), Word("اسم", "ism", "name (plural asmāʾ)", "Terms"), Word("ذكر", "dhikr", "remembrance, recitation", "Terms"),
        Word("خلوة", "khalwa", "retreat", "Terms"), Word("سر", "sirr", "secret", "Terms"), Word("حكمة", "ḥikma", "wisdom", "Terms"), Word("غاية الحكيم", "Ghāyat al-Ḥakīm", "The Goal of the Wise (the Picatrix)", "Terms"),
        Word("شمس المعارف", "Shams al-Maʿārif", "The Sun of Knowledge", "Terms"),
        Word("الشرطان", "al-Sharaṭān", "1 the two signs", "Mansions"), Word("البطين", "al-Buṭayn", "2 the little belly", "Mansions"), Word("الثريا", "al-Thurayyā", "3 the Pleiades", "Mansions"),
        Word("الدبران", "al-Dabarān", "4 the follower", "Mansions"), Word("الهقعة", "al-Haqʿa", "5 the white spot", "Mansions"), Word("الهنعة", "al-Hanʿa", "6 the brand", "Mansions"),
        Word("الذراع", "al-Dhirāʿ", "7 the forearm", "Mansions"), Word("النثرة", "al-Nathra", "8 the gap", "Mansions"), Word("الطرف", "al-Ṭarf", "9 the glance", "Mansions"),
        Word("الجبهة", "al-Jabha", "10 the forehead", "Mansions"), Word("الزبرة", "al-Zubra", "11 the mane", "Mansions"), Word("الصرفة", "al-Ṣarfa", "12 the changer", "Mansions"),
        Word("العواء", "al-ʿAwwāʾ", "13 the barker", "Mansions"), Word("السماك", "al-Simāk", "14 the unarmed", "Mansions"), Word("الغفر", "al-Ghafr", "15 the covering", "Mansions"),
        Word("الزبانى", "al-Zubānā", "16 the claws", "Mansions"), Word("الإكليل", "al-Iklīl", "17 the crown", "Mansions"), Word("القلب", "al-Qalb", "18 the heart", "Mansions"),
        Word("الشولة", "al-Shawla", "19 the sting", "Mansions"), Word("النعائم", "al-Naʿāʾim", "20 the ostriches", "Mansions"), Word("البلدة", "al-Balda", "21 the city", "Mansions"),
        Word("سعد الذابح", "Saʿd al-Dhābiḥ", "22 the luck of the slaughterer", "Mansions"), Word("سعد بلع", "Saʿd Bulaʿ", "23 the luck of the swallower", "Mansions"),
        Word("سعد السعود", "Saʿd al-Suʿūd", "24 the luck of lucks", "Mansions"), Word("سعد الأخبية", "Saʿd al-Akhbiya", "25 the luck of the tents", "Mansions"),
        Word("الفرغ المقدم", "al-Fargh al-Muqaddam", "26 the fore spout", "Mansions"), Word("الفرغ المؤخر", "al-Fargh al-Muʾakhkhar", "27 the rear spout", "Mansions"),
        Word("بطن الحوت", "Baṭn al-Ḥūt", "28 the belly of the fish", "Mansions"))
}

object Latin {
    /** Agrippa, Three Books of Occult Philosophy II.20 (table on pdf p. 326 of the owner's copy): ones A-I, tens K-S, hundreds T V X Y Z, then consonant I, consonant V, HI, HU. */
    val AGRIPPA = listOf("A" to 1, "B" to 2, "C" to 3, "D" to 4, "E" to 5, "F" to 6, "G" to 7, "H" to 8, "I" to 9, "K" to 10, "L" to 20, "M" to 30, "N" to 40, "O" to 50, "P" to 60, "Q" to 70, "R" to 80, "S" to 90,
        "T" to 100, "V" to 200, "X" to 300, "Y" to 400, "Z" to 500, "I (consonant, J)" to 600, "V (consonant)" to 700, "HI" to 800, "HU" to 900)
    private val SIMPLE = AGRIPPA.take(23).toMap()
    private const val VOWELS = "AEIOUY"

    data class Counted(val written: String, val value: Int, val note: String)

    /**
     * Agrippa's count. Typed J is consonant I (600). U is the vowel (his V, 200). V before a vowel is the consonant (700), otherwise the vowel (200).
     * HI and HU before a vowel are his aspirates (800, 900): Hieronymus, Huilhelmus. W is counted as HU, as he says the Germans write it.
     * A word-initial I before a vowel (Iohannes) is the consonant. Other letters outside his table are listed with 0.
     */
    fun agrippa(s: String): List<Counted> {
        val out = ArrayList<Counted>()
        for (word in s.uppercase().split(Regex("[^A-Z]+")).filter { it.isNotEmpty() }) {
            var i = 0
            while (i < word.length) {
                val c = word[i]; val next = word.getOrNull(i + 1); val after = word.getOrNull(i + 2)
                when {
                    c == 'H' && next == 'I' && after != null && after in VOWELS -> { out += Counted("HI", 800, "aspirate HI before a vowel"); i += 2; continue }
                    c == 'H' && next == 'U' && after != null && after in VOWELS -> { out += Counted("HU", 900, "aspirate HU before a vowel"); i += 2; continue }
                    c == 'W' -> out += Counted("W", 900, "W counted as HU")
                    c == 'J' -> out += Counted("J", 600, "consonant I")
                    c == 'I' && i == 0 && next != null && next in VOWELS -> out += Counted("I", 600, "consonant I at the head of the word")
                    c == 'U' -> out += Counted("U", 200, "vowel, Agrippa's V")
                    c == 'V' -> out += if (next != null && next in VOWELS) Counted("V", 700, "consonant V") else Counted("V", 200, "vowel V")
                    else -> out += Counted(c.toString(), SIMPLE[c.toString()] ?: 0, if (c.toString() in SIMPLE) "" else "not in Agrippa's table")
                }
                i++
            }
        }
        return out
    }
    fun agrippaSum(s: String): Int = agrippa(s).sumOf { it.value }

    /** Agrippa II.20: divide the sum by nine; the remainder names the ruling planet (a remainder of nothing counts as nine). */
    fun rulingPlanet(sum: Int): String = when (((sum - 1) % 9) + 1) { 1, 4 -> "Sun"; 2, 7 -> "Moon"; 3 -> "Jupiter"; 5 -> "Mercury"; 6 -> "Venus"; 8 -> "Saturn"; else -> "Mars" }

    private val ROMAN = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    fun toRoman(n: Int): String? { if (n !in 1..3999) return null; var v = n; val sb = StringBuilder(); for ((k, r) in ROMAN) while (v >= k) { sb.append(r); v -= k }; return sb.toString() }
    /** Reads a Roman numeral; null unless it is the standard form of a number from 1 to 3999 (so IIII and IC are refused, not guessed). */
    fun fromRoman(s: String): Int? {
        val t = s.trim().uppercase().replace('J', 'I').replace('U', 'V'); if (t.isEmpty() || t.any { it !in "MDCLXVI" }) return null
        var i = 0; var n = 0; for ((k, r) in ROMAN) while (t.startsWith(r, i)) { n += k; i += r.length }
        return n.takeIf { i == t.length && toRoman(n) == t }
    }

    data class Sound(val written: String, val classical: String, val church: String)
    /** The two pronunciations a student meets: restored Classical (Cicero's time, a scholarly reconstruction) and Ecclesiastical (Italian church use, as the grimoires' readers spoke). */
    val SOUNDS = listOf(
        Sound("c", "always k: Cicero = Kikero", "ch before e, i, ae, oe (caelum = chelum); otherwise k"),
        Sound("g", "always hard, as in get", "soft j before e, i (angelus = anjelus); otherwise hard"),
        Sound("gn", "ngn: magnus = mang-nus", "ny: agnus = anyus"),
        Sound("v (u as consonant)", "w: veni = weni", "v: veni"),
        Sound("i as consonant (j)", "y: Iesus = Yesus", "y"),
        Sound("ae", "like eye", "like e in met"),
        Sound("oe", "like oy", "like e in met"),
        Sound("ti before a vowel", "tee: oratio = o-ra-ti-o", "tsee: oratio = oratsio"),
        Sound("sc before e, i", "sk", "sh: descendit = deshendit"),
        Sound("h", "breathed", "silent or faint; mihi, nihil often miki, nikil"),
        Sound("y", "like French u", "ee"),
        Sound("x", "ks", "ks"),
        Sound("r", "rolled", "rolled"),
        Sound("vowel length", "long and short vowels differ in length, and the stress follows them", "length is not kept; stress as marked in service books"))

    data class Gloss(val forms: String, val meaning: String)
    /** Words the conjurations and prayers use again and again. Forms are the ones met in the texts; a word in a text is matched on any of them. */
    val GLOSSARY = listOf(
        Gloss("conjuro", "I conjure, I bind by oath"), Gloss("exorcizo exorciso", "I exorcise, I adjure"), Gloss("adjuro adiuro", "I adjure"), Gloss("invoco", "I call upon"),
        Gloss("obsecro", "I beseech"), Gloss("impero", "I command"), Gloss("praecipio", "I order"), Gloss("confirmo", "I strengthen, I establish"), Gloss("veni venite", "come!"),
        Gloss("fiat", "let it be done"), Gloss("per", "through, by"), Gloss("nomen nomina nomine nominis nominibus", "name, names"), Gloss("sanctus sancta sanctum sancti sanctos sanctorum sanctis sanctissimum", "holy"),
        Gloss("spiritus spiritum spiritui", "spirit"), Gloss("angelus angeli angelos angelorum angelis angelum", "angel, angels"), Gloss("deus dei deum deo", "God"),
        Gloss("dominus domini dominum domine domino", "Lord"), Gloss("pater patris patrem", "father"), Gloss("filius filii filium", "son"), Gloss("virtus virtutem virtute virtutes", "power, virtue"),
        Gloss("potestas potestatem potestates", "authority, power"), Gloss("magnus magna magnum magni magnos", "great"), Gloss("fortis fortes fortem", "strong"),
        Gloss("omnis omnes omnia omnium omnibus", "all, every"), Gloss("omnipotens omnipotentis omnipotentem", "almighty"), Gloss("altissimus altissimi altissimum", "most high"),
        Gloss("creator creatoris creatorem", "creator"), Gloss("creavit", "he created"), Gloss("caelum coelum caeli coeli caelo coelo caelos coelos", "heaven"), Gloss("terra terrae terram", "earth"),
        Gloss("ignis ignem igne", "fire"), Gloss("aqua aquae aquam aquas", "water"), Gloss("aer aeris aerem", "air"), Gloss("lux lucis lucem", "light"), Gloss("sol solis solem", "the Sun"),
        Gloss("luna lunae lunam", "the Moon"), Gloss("stella stellae stellas stellarum", "star"), Gloss("hora horae horam", "hour"), Gloss("dies diei diem die", "day"), Gloss("nox noctis noctem", "night"),
        Gloss("in", "in, on, into"), Gloss("et", "and"), Gloss("qui quae quod quem quam quos quas cujus cuius", "who, which"), Gloss("est", "is"), Gloss("sunt", "are"), Gloss("ut", "so that, as"),
        Gloss("cum", "with; when"), Gloss("sine", "without"), Gloss("super", "over, upon"), Gloss("sub", "under"), Gloss("ante", "before"), Gloss("contra", "against"), Gloss("pro", "for, on behalf of"),
        Gloss("ad", "to, toward"), Gloss("a ab", "from, by"), Gloss("e ex", "out of"), Gloss("vos vobis", "you (many)"), Gloss("tu te tibi", "you (one)"), Gloss("ego me mihi", "I, me"),
        Gloss("noster nostra nostrum nostri nostris", "our"), Gloss("meus mea meum mei meam", "my"), Gloss("tuus tua tuum tui tuam", "your"), Gloss("amen", "so be it"), Gloss("pax pacis pacem", "peace"),
        Gloss("benedictus benedicta benedictum", "blessed"), Gloss("gloria gloriae gloriam", "glory"), Gloss("regnum regni", "kingdom"), Gloss("sigillum sigilli", "seal"), Gloss("circulus circuli circulum", "circle"),
        Gloss("verbum verbi verba", "word"), Gloss("vox vocis vocem", "voice"), Gloss("oratio orationis orationem", "prayer, speech"), Gloss("sedes sedem", "seat, throne"),
        Gloss("saeculum saecula saeculorum seculum secula seculorum", "age, world; in saecula saeculorum = for ever and ever"), Gloss("primus prima primum primi primo", "first"),
        Gloss("secundus secunda secundum secundi", "second; secundum also = according to"), Gloss("tertius tertia tertium tertii", "third"), Gloss("mundus mundi mundum", "the world"),
        Gloss("vivus vivi vivum viventis", "living"), Gloss("verus veri verum", "true"), Gloss("exercitus exercitui exercituum", "host, army"), Gloss("fecit", "he made"), Gloss("dixit", "he said"),
        Gloss("hic haec hoc hujus huius hanc hunc his", "this"), Gloss("ille illa illud illius illum", "that"), Gloss("ipse ipsa ipsum ipsius", "himself, the very"), Gloss("non", "not"), Gloss("sed", "but"),
        Gloss("vel", "or"), Gloss("etiam", "also, even"), Gloss("sicut", "just as"), Gloss("quia", "because"), Gloss("ubi", "where"), Gloss("nunc", "now"), Gloss("semper", "always"))
    /** i and j, u and v are one letter each in the old spelling, so a word is looked up with both pairs folded together. */
    private fun fold(w: String) = w.lowercase().replace("æ", "ae").replace("œ", "oe").replace('j', 'i').replace('v', 'u')
    private val FORM = GLOSSARY.flatMap { g -> g.forms.split(' ').map { fold(it) to g } }.toMap()
    fun gloss(word: String): Gloss? = FORM[fold(word)]
    fun words(text: String): List<String> = Regex("[A-Za-zÆæŒœ]+").findAll(text).map { it.value }.toList()
    /** The commonest words of a Latin text with how many times each occurs and its gloss where the glossary has one. */
    fun frequency(text: String, top: Int = 60): List<Triple<String, Int, Gloss?>> =
        words(text).groupingBy { it.lowercase() }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(top).map { Triple(it.key, it.value, gloss(it.key)) }
}

object Coptic {
    /** Unicode's own letter name, the usual name, the sound, and the number the letter stands for (0 = none). Code points are checked against Unicode names in a test. */
    data class Letter(val codePoint: Int, val unicode: String, val name: String, val sound: String, val value: Int, val origin: String) { val glyph: String get() = String(Character.toChars(codePoint)) }
    val LETTERS = listOf(
        Letter(0x2C80, "ALFA", "alpha", "a", 1, "Greek"), Letter(0x2C82, "VIDA", "bēta, vida", "b, later v", 2, "Greek"), Letter(0x2C84, "GAMMA", "gamma", "g", 3, "Greek"),
        Letter(0x2C86, "DALDA", "dalda", "d", 4, "Greek"), Letter(0x2C88, "EIE", "ei", "short e", 5, "Greek"), Letter(0x2C8A, "SOU", "sou", "number only", 6, "Greek"),
        Letter(0x2C8C, "ZATA", "zēta", "z", 7, "Greek"), Letter(0x2C8E, "HATE", "ēta", "long e", 8, "Greek"), Letter(0x2C90, "THETHE", "thēta", "t+h", 9, "Greek"),
        Letter(0x2C92, "IAUDA", "iōta", "i, y", 10, "Greek"), Letter(0x2C94, "KAPA", "kappa", "k", 20, "Greek"), Letter(0x2C96, "LAULA", "laula", "l", 30, "Greek"),
        Letter(0x2C98, "MI", "mē", "m", 40, "Greek"), Letter(0x2C9A, "NI", "ne", "n", 50, "Greek"), Letter(0x2C9C, "KSI", "ksi", "ks", 60, "Greek"), Letter(0x2C9E, "O", "ou", "short o", 70, "Greek"),
        Letter(0x2CA0, "PI", "pi", "p", 80, "Greek"), Letter(0x2CA2, "RO", "rō", "r", 100, "Greek"), Letter(0x2CA4, "SIMA", "sēmma", "s", 200, "Greek"), Letter(0x2CA6, "TAU", "tau", "t", 300, "Greek"),
        Letter(0x2CA8, "UA", "he, upsilon", "u, w", 400, "Greek"), Letter(0x2CAA, "FI", "phi", "p+h", 500, "Greek"), Letter(0x2CAC, "KHI", "khi", "k+h", 600, "Greek"),
        Letter(0x2CAE, "PSI", "psi", "ps", 700, "Greek"), Letter(0x2CB0, "OOU", "ō", "long o", 800, "Greek"),
        Letter(0x03E2, "SHEI", "shai", "sh", 0, "Demotic"), Letter(0x03E4, "FEI", "fai", "f (also the number 90)", 90, "Demotic"), Letter(0x03E6, "KHEI", "khai", "kh (Bohairic)", 0, "Demotic"),
        Letter(0x03E8, "HORI", "hori", "h", 0, "Demotic"), Letter(0x03EA, "GANGIA", "janja", "j", 0, "Demotic"), Letter(0x03EC, "SHIMA", "chima", "ky, ch", 0, "Demotic"), Letter(0x03EE, "DEI", "ti", "ti", 0, "Demotic"))
    private val VAL = LETTERS.associate { it.codePoint to it.value }
    /** Number of a word by the letters' numeral values, as Greek isopsephy is carried into Coptic; small letters count as their capitals. Letters without a number add nothing. */
    fun value(s: String): Int { var n = 0; var i = 0
        while (i < s.length) { val cp = s.codePointAt(i); i += Character.charCount(cp)
            val cap = if ((cp in 0x2C81..0x2CB1 && cp % 2 == 1) || (cp in 0x03E3..0x03EF && cp % 2 == 1)) cp - 1 else cp
            n += VAL[cap] ?: 0 }
        return n }
}
