# Mining audit and priority order (2 December 2026)

Generated 01:57 UTC by `archive/tools/mining_audit.py` from the coverage registry, the mining queue and the record files. Every number is a count of files or pages on disk, not an estimate, unless it says so.

## Bottom line

- **Deep-mined: 132 books and texts** (130 finished records, 2 being read now). They hold 65,668 research items; 60,009 rows are in the apps' database.
- **Not yet deep-mined: 1,043 books and papers, 128,419 pages.** Their text is extracted and searchable (146,931 pages in the index), but no reader has gone through them.
- So about **11% of the library by title** is deep-mined. This is the honest position: the library is far from fully mined.
- 62 scans have no text layer and wait for OCR; 7 files could not be opened.

## Audit findings

1. **Depth differs between records.** 108 records were made under the first protocol, which read the app-relevant chapters of each book (rituals, tables, timing, names) within a reading budget and skipped front matter and narrative. The 22 records made since 1 December read every page. The older ones are sound for what they hold but are not page-complete. The thinnest of them are listed below as second-pass candidates.
2. **The public-domain tier was not started.** Thirteen public-domain books sit at the top of the queue because their full text may go into the apps word for word. None had been read: the reader slot went to your uploads of 29 November to 2 December first. Barrett's *The Magus* (both volumes) is now being read.
3. **Ten astrology books are unread**, including Demetra George's *Ancient Astrology*, Volume One (Volume Two is mined). Volume One is now being read.
4. **Your chart files were only partly read.** Before today 92 chart PDFs had only been listed, never opened. Their page text (every page) is now extracted into the private chart store. Turning each kind of table into structured data and checking it against the engine is the remaining work (table below).
5. **One reader at a time was too slow for this library.** From today up to three readers run side by side, within the plan's included usage. Nothing is bought.

## Priority order

Highest value first means: what puts the most usable, citable material into the apps per page read.

1. **Public-domain texts** (full rituals, prayers and tables may be stored word for word).
2. **Astrology method books and your chart files** (they feed the calculation engine and your own chart work).
3. **Your 2 December Arabic letter-magic uploads** still unread.
4. **Talismans, squares, seals and image magic.**
5. **Reference tables and encyclopedias** (they back every other entry).
6. **Grimoires, spirits, theurgy, Kabbalah**, by score.
7. **Divination, runes, alchemy, Thelema, Bardon.**
8. **Golden Dawn papers** (450 short papers, read several per reader).
9. **Other subjects.**

Second passes over thin older records are slotted in after step 2.

## What is left, by tier

| Tier | Books | Pages |
|---|---|---|
| T0 public-domain: full text into the apps | 2 | 0 |
| T1 astrology and astral magic | 5 | 1,681 |
| T1 Arabic letter and star magic (owner upload 2 Dec 2026) | 13 | 5,292 |
| T2 talismans, squares, seals, image magic | 45 | 5,383 |
| T3 reference tables for every entry | 15 | 6,290 |
| T4 grimoires, spirits, theurgy, Kabbalah | 171 | 30,566 |
| T5 divination, runes, alchemy, Thelema, Bardon | 128 | 21,964 |
| T6 Golden Dawn papers (series; targeted) | 450 | 17,895 |
| T7 other subjects | 214 | 39,348 |
| **Total** | **1043** | **128,419** |

### T0 public-domain: full text into the apps (2)

| Id | Title | Pages | Note |
|---|---|---|---|
| PAN-0006 | george-robert-stowe-mead thrice-greatest-hermes-volume-i | ? |  |
| PAN-0007 | george-robert-stowe-mead thrice-greatest-hermes-volume-ii | ? |  |

### T1 astrology and astral magic (5)

| Id | Title | Pages | Note |
|---|---|---|---|
| AST-0002 | ASTROLOGY - Guide to natural health using the horoscope as a key to | 340 |  |
| AST-0013 | Esoteric Astrology | 549 |  |
| AST-0001 | ASTROLOGY - Astrology & Shadow Work | 248 |  |
| AST-0007 | ASTROLOGY - The book of runic astrology unlock the ancient power of | 276 |  |
| AST-0004 | ASTROLOGY - Sun signs and past lives your soul's evolutionary path | 268 |  |

### T1 Arabic letter and star magic (owner upload 2 Dec 2026) (13)

| Id | Title | Pages | Note |
|---|---|---|---|
| UPLD-2026D-02 | Elucidation of Necromancy Lucidarium Artis Nigromantice attributed to Peter of A | 453 |  |
| UPLD-2026D-03 | Hādhā Ḥijāb ʿAẓīm al-Shaʾn wa-al-Burhān : The Mighty Talisman of Rank and Proof: | 85 |  |
| UPLD-2026D-04 | Kitab al-Ajnas: The Book of the Races: The Solomonic Grimoire of Asif ibn Barkhi | 350 |  |
| UPLD-2026D-05 | Majmu'at al-Awrad: Collection of Litanies: Prayers, Protective Formulas, and Inv | 85 |  |
| UPLD-2026D-06 | Majmūʿat Thalāth Rasā'il: Collection of Three Treatises: Kitāb fī al-Ṭarīqah, Sh | 337 |  |
| UPLD-2026D-07 | Manbaʿ Uṣūl al-Ḥikma: The Source of the Foundations of Wisdom: Four Treatises on | 945 |  |
| UPLD-2026D-08 | Muḍīḥ al-Ṭarīq: The Clarifier of the Path: On the Wayfaring of the Stations, the | 676 |  |
| UPLD-2026D-09 | Suns of Lights and the Great Treasures of Secrets: A Translation of Shams al-Anw | 100 |  |
| UPLD-2026D-10 | Shams al-Ma'arif al-Kubra: The Complete Sun of Divine Knowledge: Letter Magic, L | 1574 |  |
| UPLD-2026D-11 | The Radiant Jewels for Summoning the Kings of Jinn at the Right Time and Hour (a | 109 |  |
| UPLD-2026D-13 | The Complete Magic of the Jinn Kings: A Manual of Conjuration for the Seven King | 117 |  |
| UPLD-2026D-14 | The Tested Remedies of the Monks: Mujarrabat al-Ruhban — A Complete Translation  | 107 |  |
| UPLD-2026D-15 | Tumtum al-Hindi: The Book of Tumtum the Indian: An Arabic Grimoire of Stellar Ma | 354 |  |

### T2 talismans, squares, seals, image magic (45)

| Id | Title | Pages | Note |
|---|---|---|---|
| PLM-0018 | How To Make Amulets, Charms And Talismans What They Mean and How to Use Them | 216 |  |
| PLM-0026 | Opus-Seven Spheres-2014 | 144 |  |
| PLM-0016 | David Rankine Sorita d'Este - 2008 | 162 |  |
| PLM-0008 | Arbatel Concerning the Magic of Ancients Joseph H Peterson | 149 |  |
| PLM-0020 | Joints of Fate A Planetary Magical Working In The Arbatel | 28 |  |
| PLM-0025 | Olympick Magick A Short Guide to Summoning the Planetary Spirits | 27 |  |
| PLM-0038 | The Picatrix- Gayat al Hakim - Planetary talismanic magic | 73 |  |
| SOL-0060 | Talismans Evocations of the Golden Dawn | 252 |  |
| PLM-0028 | Planetary Magick The Ultimate Guide to Magickal Spells, Rituals, and Magic Assoc | 57 |  |
| PLM-0030 | Saturn Magic - Saturn Sigils - Self-Contained System of Practical and Esoteric M | 256 |  |
| PLM-0021 | Magical Talismans To Succeed In Life, Protect Yourself | 244 |  |
| PLM-0023 | Migene-Gonzalez-Wippler-The-Complete-Book-of-Amulets-and-Talismans | 134 |  |
| KAB-0009 | Qabalistic Magic Talismans Psalms Amulets amp amp the Practice of High Ritual | 330 |  |
| PLM-0011 | COMPILATION ON SPELLS, TALISMANS | 108 |  |
| CHA-0012 | The Cube Of Space | 283 |  |
| CHA-0006 | Hekataeon Jack Grayle | 184 |  |
| SOL-0055 | Secrets of Magical Seals - A Modern Grimoire of Amulets, Charms, Symbols and Tal | 35 |  |
| CHA-0004 | Digital Sigil Magic | 215 |  |
| PLM-0002 | 7 Pantacles | 49 |  |
| PLM-0039 | The Planetary Talismans | 30 |  |
| PLM-0014 | Creating Sigils with Planetary Magick Squares The Ultimate Guide to Harnessing P | 55 |  |
| PLM-0009 | Astral High Magic-De Imaginibus of Thabit Ibn Qurra | 67 |  |
| CHA-0009 | Sigils for Magic (2023) | 110 |  |
| CHA-0011 | The Art Of Memetics | 239 |  |
| CHA-0008 | Money Sigils and Success Sigils Made Easy Two Volumes in One, for | 74 |  |
| NOR-0021 | Runic Amulets and Magic Objects, Mindy MacLeod and Bernard Mees 2006 | 289 |  |
| ENO-0024 | Sigillum Dei Aemeth | 182 |  |
| CHA-0003 | Defense Sigils Made Easy A Beginner's Guide to Protection Magic | 32 |  |
| CHA-0001 | 11 Sigils for Improving Your Life | 59 |  |
| PLM-0031 | Scripture of the Hidden Talisman | 25 |  |
| CHA-0010 | Sigils of Power and Transformation - 111 Magick Sigils to Change and Control You | 212 |  |
| CHA-0005 | Empowered Chaos Magick | 20 |  |
| HGA-0002 | Abramelin's Magickal Word Squares | 92 |  |
| GDQ-0276 | MagickForSquares | 37 |  |
| CHA-0007 | Magickal Servitors Create Your | 61 |  |
| ENO-0009 | Enoch s Book Of Sigils Sigil Meanings For The Watchers And The Sigils Of Desire | 53 |  |
| THE-0005 | Angelic Sigils Keys and Calls 142 Ways to Make Instant Contact with Angels and A | 325 |  |
| GDQ-0267 | Liber Azag The Book of Sigils good | 59 |  |
| TAN-0003 | Daoist Magical Incantations, Hand Seals, and Star Stepping | 138 |  |
| ENO-0014 | Enochian Sigils of Magick -The Elemental Sigils | 75 |  |
| GDQ-0033 | Consecration Ceremony for a A Talisman | 21 |  |
| UNC-0013 | Anna-Riva-Secrets-of-Magical-Seals | 68 |  |
| GDQ-0034 | Consecration of a Jupiter Talisman | 12 |  |
| GDQ-0035 | Consecration of a Jupiter Talisman | 12 |  |
| TEC-0010 | The Power of Digital Amulets | 90 |  |

### T3 reference tables for every entry (15)

| Id | Title | Pages | Note |
|---|---|---|---|
| REF-0010 | Encyclopedia of 5,000 spells - The Ultimate Reference Book | 664 |  |
| REF-0017 | The Encyclopedia of Spirits | 2018 |  |
| REF-0006 | Dictionary of Gnosis and Western Esotericism | 1262 |  |
| REF-0009 | Encyclopedia Of Occult Sciences | 490 |  |
| REF-0008 | ENCYCLOPEDIA - of Natural Magic | 316 |  |
| REF-0001 | 776 1 2 tables of correspondences for practical ceremonial | 202 |  |
| REF-0005 | Cunningham's Encyclopedia of Magical Herbs - Scott Cunningham | 452 |  |
| REF-0014 | John Alan Halloran | 160 |  |
| REF-0012 | Gods, Demons and Symbols of Ancient Mesopotamia | 193 |  |
| REF-0007 | ENCYCLOPEDIA - Cunningham's Encyclopedia of Magical Herbs | 15 |  |
| REF-0013 | Gottfried de Purucker - Occult Glossary A Compendium Of Oriental And Theosophica | 146 |  |
| REF-0011 | Encyclopedia of Fifty Year Old Magic | 209 |  |
| REF-0015 | Occult Periodic Table of Elements | 12 |  |
| REF-0016 | Praesidium - A Handbook of Magical Defense and Protection | 76 |  |
| REF-0003 | Bernardo | 75 |  |

### T4 grimoires, spirits, theurgy, Kabbalah (171)

| Id | Title | Pages | Note |
|---|---|---|---|
| SOL-0086 | The Three Magical Books of Solomon- The Greater and Lesser | 306 |  |
| SOL-0027 | Goetia illustrated with pathworkings | 203 |  |
| SOL-0023 | Geosophia Volume I | 341 |  |
| SOL-0078 | The Magick of the Shem Ha-Mephorash's Angels and Goetia's Demons - How to Make P | 256 |  |
| SOL-0045 | Mysteriorum Libri Quinque edited | 523 |  |
| SOL-0087 | The True Grimoire 2022 | 284 |  |
| SOL-0003 | A Modern Goetic Grimoire | 157 |  |
| SOL-0009 | An Inventorie of Demons | 42 |  |
| SOL-0026 | Goetia Pathworking | 198 |  |
| SOL-0046 | Orphic Hymns Grimoire | 440 |  |
| SOL-0091 | the 24 Triads of Solomon proofff | 55 |  |
| SOL-0041 | Luminarium A Grimoire of Cunning Conjuration | 212 |  |
| PGM-0004 | Dictionary of Ancient Magic Words and Spells | 452 |  |
| SOL-0063 | The Book of Grimoires | 266 |  |
| SOL-0089 | Witchs Master Grimoire - An Encyclopaedia of Charms, | 221 |  |
| SOL-0031 | Goetic Words of Power Instant access to the Demons of the Goetia for Transformat | 248 |  |
| SOL-0018 | Cyprian's offices of Spirits or Terestrial inteligencer (2024) | 139 |  |
| SOL-0010 | Ancient Wisdom The Master Grimoire (2005) | 298 |  |
| SOL-0036 | JINN MAGICK The Hidden Keys to Power, Wealth, and Desire with the Spirits of Fir | 267 |  |
| PGM-0001 | Athanassakis & Wolkow | 414 |  |
| SOL-0077 | The Magicians Workbook A Modern Grimoire | 271 |  |
| PGM-0010 | Greek and Egyptian Magical Formularies by Christopher A. Faraone and Sofía T. To | 559 |  |
| SOL-0052 | Raziel's Paths of Power Volume I - 72 Angels of the Name - 2019, Independently P | 96 |  |
| SOL-0015 | Claves Spirituum | 227 |  |
| SOL-0062 | The Book Of Treasure Spirits | 184 |  |
| SOL-0040 | King Solomon the Magus Master of the Djinns and Occult Traditions of East and We | 329 |  |
| PGM-0011 | Heka The Practices of Ancient Egyptian Ritual and Magic | 211 |  |
| SOL-0050 | Polyphanes - The Book of Saint Cyprian | 82 |  |
| PGM-0007 | Egyptian Magick - A Spirited Guide | 446 |  |
| PGM-0008 | Eternal Egypt Ancient Rituals for the Modern World opening the mouth ritual | 336 |  |
| SOL-0056 | Solomonic Grimoires | 263 |  |
| SOL-0035 | Grimoire-Of-Ascension - Unknown | 130 |  |
| SOL-0038 | Jake Stratton-Kent | 97 |  |
| SOL-0090 | goetic | 3 |  |
| KAB-0015 | The Encyclopedia of Jewish Myth | 910 |  |
| SOL-0080 | The Petit Albert | 108 |  |
| SOL-0081 | The Sworn and Secret Grimoire | 105 |  |
| SOL-0042 | Magic Circles in the Grimoire Tradition | 68 |  |
| ENO-0031 | The Trumpet of Venus | 189 |  |
| SOL-0079 | The Mystic Grimoire Of Mighty Spells and Rituals Optimized | 199 |  |

…and 131 more in this tier (full list: `archive/mining/MINING_QUEUE.json`).

### T5 divination, runes, alchemy, Thelema, Bardon (128)

| Id | Title | Pages | Note |
|---|---|---|---|
| DIV-0031 | Tarot Architect, The | 447 |  |
| DIV-0027 | TAROT - Rachel Pollack's Tarot Wisdom | 564 |  |
| DIV-0023 | TAROT - Essential Tarot Writings | 467 |  |
| ALC-0020 | The True And Invisible Rosicrucian Order 4th Ed | 339 |  |
| DIV-0012 | Hieroglyphic Words of Power Symbols for Magic, Divination, and Dreamwork | 372 |  |
| DIV-0005 | COMPLETE BOOK - Llewellyn's Complete Book of Divination | 480 |  |
| DIV-0026 | TAROT - Portable magic tarot is the only tool you need | 240 |  |
| DIV-0003 | Amber K - Stone Witchery & Divination - Lithomancy and Magick with Rocks, Gems,  | 307 |  |
| ALC-0016 | The Alchemy Key | 642 |  |
| ALC-0011 | Hermetic Alchemy Science and Practice | 311 |  |
| DIV-0036 | The Book of Tokens - Tarot Meditations (colour edition) | 216 |  |
| DIV-0034 | Tarot for Your Self A Workbook | 360 |  |
| DIV-0011 | Earth Divination, Earth Magic-A Practical Guide to Geomancy | 233 |  |
| THA-0030 | The Book of Gold (Le Livre d'Or) | 289 |  |
| DIV-0038 | The Secret Language of Tarot | 373 |  |
| DIV-0021 | Regula deTraci - Sacred Scarabs for Divination and Personal Power | 172 |  |
| ALC-0008 | Dr Stephen Skinner Trithemius Daniel Clark Steganographia-compressed | 345 |  |
| ALC-0019 | The Tower of Alchemy An Advanced Guide to the Great Work | 187 |  |
| THA-0040 | Yogini Magic, The Sorcery, Enchantment and Witchcraft of the divine feminine (20 | 184 |  |
| DIV-0032 | Tarot Prediction & Divination | 248 |  |
| DIV-0009 | Didier Blau The Art Of Divination | 252 |  |
| DIV-0024 | TAROT - Meditation and Tarot | 191 |  |
| DIV-0007 | Coelbren-Traditions, Divination Lore and Magic of the Welsh Bardic Alphabet | 157 |  |
| NOR-0014 | Norse Mythology A to Z | 143 |  |
| ALC-0003 | ALCHEMY - The Path of Alchemy | 256 |  |
| DIV-0019 | RUNES - A Practical Guide to the Runes Their Uses in Divination an | 196 |  |
| DIV-0020 | RUNES - Rune magic [a complete kit for divination & magic | 228 |  |
| ALC-0013 | Paracelsus Vol 2 | 412 |  |
| ALC-0012 | Paracelsus Vol 1 | 414 |  |
| NOR-0002 | A Guide to Reading the Runes | 129 |  |
| BAR-0008 | Summoning Spirits The Art of Magical Evocation (Llewellyn's Practical Magi | 256 |  |
| DIV-0040 | geomancy final nick farrell | 77 |  |
| THA-0024 | Prosperity Magick | 342 |  |
| DIV-0028 | TAROT - Tarot Interactions | 250 |  |
| DIV-0004 | Book T (The Tarot) | 27 |  |
| ALC-0002 | ALCHEMY - Israel Regardie Chic Cicero Sandra Tabatha Cicero - Gold Israel Regard | 225 |  |
| DIV-0030 | TAROT - The New Tarot Handbook Master | 222 |  |
| ALC-0009 | Esoteric Keys of Alchemy | 152 |  |
| THA-0013 | Gary St M Nottingham Otz Chim Foundations of Practical Sorcery Book | 148 |  |
| DIV-0022 | TAROT - 365 tarot spreads revealing the magic in each day | 1135 |  |

…and 88 more in this tier (full list: `archive/mining/MINING_QUEUE.json`).

### T6 Golden Dawn papers (series; targeted) (450)

| Id | Title | Pages | Note |
|---|---|---|---|
| GDQ-0006 | 5 Zelator Adeptus Minor | 766 |  |
| GDQ-0038 | DuQuette, Lon Milo, Shoemaker, David - Llewellyn's Complete Book of Ceremonial M | 614 |  |
| GDQ-0279 | Mathers' Last Secret Revised - The Rituals and Teachings of the Alpha et Omega | 347 |  |
| GDQ-0032 | Complete Golden Dawn | 1258 |  |
| GDQ-0045 | Frather YShY, Adept Magic in the Golden Dawn Tradition | 200 |  |
| GDQ-0441 | Yechidah, Frater, Wilson, Dean F. - Enochian Magic in Theory - 2012, Kerubim Pre | 381 |  |
| GDQ-0243 | High Magick | 435 |  |
| GDQ-0039 | EBOOK Kemetic Tree of Life 1-884564-74-7 | 314 |  |
| GDQ-0274 | Magic- An Occult Primer - The Complete Do-It-Yourself Guide | 324 |  |
| GDQ-0408 | Tavaria - A Manual of Khshnoom | 492 |  |
| GDQ-0336 | Regardie Middle Pillar | 290 |  |
| GDQ-0031 | Climbing the tree of life - a manual of practical magickal | 324 |  |
| GDQ-0273 | Magic - Chic Cicero | 492 |  |
| GDQ-0424 | The Picatrix-Liber Rubeus Edition | 312 |  |
| GDQ-0242 | Hecate & The Black Arts Liber Necromantia | 287 |  |
| GDQ-0411 | The Book of Spells | 235 |  |
| GDQ-0231 | Green Wizardry | 258 |  |
| GDQ-0227 | Gary St M Nottingham Liber Terribilis Foundations of Practical Sorcery | 203 |  |
| GDQ-0259 | LIBER DECATRIARCHIA MYSTICA | 374 |  |
| GDQ-0002 | 231 Gates Of Initiation | 308 |  |
| GDQ-0427 | The Tree of Life a Study in Magic | 282 |  |
| GDQ-0253 | Karr, Don - Liber Lunae - Book of the Moon - Sepher ha-Levanah | 197 |  |
| GDQ-0351 | STAFF AND SWORD GUIDEBOOK ON MAGIC AND MAGICK A4 | 329 |  |
| GDQ-0285 | Order of the Golden Dawn - Theoricus Initiation of the Hermetic Order of the Gol | 182 |  |
| GDQ-0420 | The Magician's Workbook Practicing the Rituals of the Western Tradition | 353 |  |
| GDQ-0440 | Weather Magick | 90 |  |
| GDQ-0383 | THE GREEK CUBICAL CROSS | 182 |  |
| GDQ-0261 | Learning Ritual Magic | 286 |  |
| GDQ-0300 | PRACTICUS INIT. OF THE H.O.G.D | 18 |  |
| GDQ-0226 | Gary St M Nottingham Liber Noctis Foundations of Practical Sorcery | 194 |  |
| GDQ-0390 | THE PLANETARY ASPECTS | 20 |  |
| GDQ-0413 | The Earth Mysteries Workbook | 215 |  |
| GDQ-0412 | The Celtic Golden Dawn - an Original and Complete Curriculum | 459 |  |
| GDQ-0438 | Visual Magick A Manual of Freestyle Shamanism | 190 |  |
| GDQ-0353 | Secrets of the Lost Symbol-The Unauthorized Guide to Secret Societies, Hidden Sy | 152 |  |
| GDQ-0335 | RITUALS - Ritual Magic What It Is & How To Do It (Llewellyn's | 290 |  |
| GDQ-0445 | ZELATOR INITIATION OF THE HERMETIC ORDER OF THE GOLDEN DAWN | 116 |  |
| GDQ-0361 | TAROT - Tarot Magic Ceremonial Magic Using Golden Dawn | 190 |  |
| GDQ-0238 | HIGHLIGHTS OF THE SECOND KNOWLEDGE LECTURE | 11 |  |
| GDQ-0275 | Magical Path Working | 239 |  |

…and 410 more in this tier (full list: `archive/mining/MINING_QUEUE.json`).

### T7 other subjects (214)

| Id | Title | Pages | Note |
|---|---|---|---|
| MED-0024 | [Vedanta Philosophy] Swami Vivekananda - Raja Yoga (1920) | 300 |  |
| HRB-0003 | Encyclopedia of Crystal, Gem, and Metal Magic | 236 |  |
| MED-0016 | Serpent Rising The Kundalini Compendium | 860 |  |
| MED-0003 | Advanced Yoga Practices eBook | 526 |  |
| HRB-0002 | CRYSTAL - Crystal Magic | 399 |  |
| HRB-0001 | Arcana Viridia - The Green Mysteries | 478 |  |
| HRB-0007 | Golden Secrets of Mystic Oils | 177 |  |
| HRB-0008 | Handbook of Incense, Oils, and Candles | 124 |  |
| MED-0007 | Egyptian Yoga The Philosophy of Enlightenment | 509 |  |
| HRB-0013 | Mellie Uyldert The Magic Of Precious Stones | 159 |  |
| MED-0013 | Llewellyns Complete Book of Meditation a Comprehensive Guide to Effective Techni | 386 |  |
| HRB-0015 | The Crystal Bible - A Definitive Guide to Crystals - 2003, Godsfield Press | 401 |  |
| MED-0009 | Holotropic Breathwork - A New Approach to Self-Exploration and Therapy | 268 |  |
| MED-0011 | Llewellyn's Complete Book of Chakra - Cyndi Dale | 1267 |  |
| HEK-0002 | Hecatean Magick | 332 |  |
| PAN-0001 | An Encyclopedia of Ancient Greek and Roman Mythology | 301 |  |
| HRB-0011 | Llewellyn's Complete Book of Ayurveda - Hans H. Rhyner | 799 |  |
| MED-0004 | COMPLETE BOOK The Complete Book of Chakra Healing | 633 |  |
| HRB-0005 | Gateways Through Stone and Crystal A Manual of Evocation | 188 |  |
| HRB-0004 | Fumigations for the Seven Planets | 32 |  |
| TAN-0007 | Modern Tantra Donald Michael Kraig 2015 | 569 |  |
| PAN-0004 | INVOKING - Invoking the Egyptian Gods | 200 |  |
| HRB-0009 | Healing Gemstones And Crystals | 48 |  |
| UNC-0005 | 360 Heads of The Earth Zone vol 2 Summer | 246 |  |
| UNC-0004 | 360 Heads of The Earth Zone vol 1 Spring | 257 |  |
| LHP-0003 | DictionaryOfDemonolatry | 81 |  |
| UNC-0016 | Babylonian star-lore - an illustrated guide to the star-lore | 328 |  |
| HIS-0002 | Magical Hymns from Roman Egypt A Study of Greek and Egyptian Traditions of Divin | 404 |  |
| MED-0015 | Science of breath | 88 |  |
| MED-0012 | Llewellyn's Complete Book of Mindful living - Michael Bernard Beckwith | 454 |  |
| TAN-0012 | Secret Power of Tantric Breathing | 86 |  |
| MED-0018 | The Power of Breath and Hand Yoga | 169 |  |
| MED-0021 | The Yogi’s Handbook with 37 Pranayama Exercises | 170 |  |
| MED-0001 | A Meditator's Practice Guide to | 208 |  |
| VOX-0010 | Magical Symbols and Alphabets | 219 |  |
| DRM-0008 | James R Lewis & Evelyn Dorothy Oliver - The Dream Encyclopedia (2009) [1eBook -  | 433 |  |
| UNC-0047 | The Magical Knowledge Trilogy | 780 |  |
| LHP-0002 | Cosmic Protection Block Evil Eye, Spirits & Energy Vampires | 61 |  |
| LHP-0009 | demdic | 13 |  |
| UNC-0053 | d'Olivet - The Golden Verses of Pythagoras | 299 |  |

…and 174 more in this tier (full list: `archive/mining/MINING_QUEUE.json`).

## Being read now

- AST-0014: Qliphothic Astrology (IN PROGRESS - partial save: pdf pages 1-62 done)
- PGM-0017: The Book of the Dead: The Papyrus of Ani, Scribe and Treasurer of the Temples of Egypt, ab (IN PROGRESS - partial save: pdf pages 1-114 done (pdf 110-112 are hieroglyphic text of Unas 496-525 only, not transcribed))

## Deep-mined so far (130)

Items = entries in the record (rituals, correspondences, names, timing rules, objects, tables). App rows = rows in the apps' database from that record. PD = public domain, full words stored.

| Id | Title | Pages | Items | Rituals | App rows | Depth |
|---|---|---|---|---|---|---|
| ALC-0005 | The Alchemist's Handbook (Manual for Practical Laboratory Alchemy) | 64 | 50 | 3 | 52 | targeted chapters |
| ALC-0018 | The Pictorial Symbols of Alchemy (PD) | 10 | 83 | 0 | 65 | every page |
| AST-0003 | Secrets of Predictive Astrology: Improve the Scope of Your Forecasts U | 454 | 154 | 24 | 138 | targeted chapters |
| AST-0005 | The Art of Predictive Astrology: Forecasting Your Life Events | 290 | 396 | 7 | 388 | targeted chapters |
| AST-0006 | The Astrological Moon: Aspects, Signs, Cycles and the Mythology of the | 234 | 199 | 2 | 202 | targeted chapters |
| AST-0008 | Ars Vercanus: Advanced Magickal Techniques | 440 | 404 | 42 | 365 | targeted chapters |
| AST-0009 | Astro Magick Essentials | 39 | 201 | 8 | 174 | every page |
| AST-0010 | Llewellyn's Complete Book of Astrology: The Easy Way to Learn Astrolog | 421 | 742 | 21 | 729 | targeted chapters |
| AST-0011 | Encyclopedia of Astrology | 347 | 1,185 | 0 | 1196 | targeted chapters |
| AST-0015 | New Dictionary of Astrology | 79 | 1,175 | 0 | 662 | every page |
| AST-0016 | Stellas Daemonum: The Orders of the Daemons | 466 | 1,486 | 12 | 1476 | targeted chapters |
| AST-0017 | The Inner Zodiac | 18 | 63 | 0 | 59 | every page |
| AST-0018 | Hellenistic Astrology: The Study of Fate and Fortune | 698 | 498 | 0 | 608 | targeted chapters |
| AST-0018-P2 | Hellenistic Astrology: The Study of Fate and Fortune (second pass: new | ? | 97 | 0 | 101 | targeted chapters |
| BAR-0004 | Initiation into Hermetics: A Course of Instruction of Magic Theory and | 155 | 127 | 4 | 128 | targeted chapters |
| BAR-0007 | The Practice of Magical Evocation: Instructions for Invoking Spirit Be | 534 | 824 | 5 | 0 | targeted chapters |
| CHA-0002 | Celestial Gems & Sigils | 143 | 69 | 3 | 70 | targeted chapters |
| CHA-0013 | The Magus, or Celestial Intelligencer; being a Complete System of Occu (PD) | 158 | 1,019 | 5 | 960 | every page |
| CHA-0014 | The Magus, or Celestial Intelligencer. Book II (Volume 2): Magnetism;  (PD) | 129 | 1,058 | 31 | 883 | every page |
| DIV-0014 | Learning Tarot Essentials: Tarot Cards for Beginners | 319 | 858 | 1 | 838 | targeted chapters |
| DIV-0033 | Tarot Skills for the 21st Century | 335 | 342 | 17 | 331 | targeted chapters |
| DIV-0035 | The Art and Practice of Geomancy: Divination, Magic, and Earth Wisdom  | 258 | 1,111 | 0 | 1114 | targeted chapters |
| DIV-0037 | The Pictorial Key to the Tarot (PD) | 134 | 579 | 0 | 585 | targeted chapters |
| ENO-0001 | 48 Enochian Calls or Keys in the Enochian Language, Crowley's Phonetic (PD) | 13 | 154 | 19 | 134 | every page |
| ENO-0002 | The Angelical Language, Volume II: An Encyclopedic Lexicon of the Tong | 595 | 840 | 0 | 836 | targeted chapters |
| ENO-0006 | Compendium Heptarchiae Mysticae (English version) (PD) | 38 | 233 | 11 | 185 | every page |
| ENO-0027 | The Angelical Language, Volume I: The Complete History and Mythos of t | 314 | 256 | 3 | 249 | targeted chapters |
| GDQ-0280 | Mysteria Magica: Fundamental Techniques of High Magick (The Magical Ph | 435 | 627 | 44 | 591 | targeted chapters |
| GDQ-0303 | Paths of Wisdom: Cabala in the Golden Dawn Tradition | 337 | 744 | 6 | 746 | targeted chapters |
| GDQ-0354 | Self-Initiation into the Golden Dawn Tradition | 1120 | 227 | 32 | 203 | targeted chapters |
| GDQ-0355 | Skrying on the Tree of Life | 315 | 226 | 37 | 197 | targeted chapters |
| GDQ-0371 | The Chaldean Oracles (of Julianus) (PD) | 12 | 32 | 3 | 32 | targeted chapters |
| GDQ-0417 | The Golden Dawn (7th edition) | 1135 | 279 | 51 | 242 | targeted chapters |
| GDQ-0418 | The Golden Dawn Journal, Book I: Divination | 306 | 1,300 | 11 | 1276 | targeted chapters |
| GDQ-0421 | The Magick of Aleister Crowley: A Handbook of the Rituals of Thelema | 308 | 155 | 14 | 148 | targeted chapters |
| GDQ-0422 | The Picatrix, Books 1 & 2 (Liber Atratus Edition) | 114 | 516 | 5 | 521 | targeted chapters |
| GDQ-0423 | The Picatrix, Books 3 & 4 (Liber Atratus Edition) | 165 | 420 | 48 | 379 | targeted chapters |
| HGA-0007 | The Book of the Sacred Magic of Abramelin the Mage (PD) | 343 | 817 | 35 | 792 | targeted chapters |
| KAB-0007 | Kabbalah, Magic & the Great Work of Self-Transformation: A Complete Co | 372 | 344 | 36 | 313 | targeted chapters |
| MED-0019 | The Sacred Cord Meditations | 159 | 72 | 3 | 72 | targeted chapters |
| NOR-0008 | Futhark: A Handbook of Rune Magic | 213 | 788 | 12 | 785 | targeted chapters |
| NOR-0017 | Northern Magic: Rune Mysteries and Shamanism | 231 | 490 | 8 | 488 | targeted chapters |
| NOR-0026 | The Nine Doors of Midgard: A Curriculum of Rune-Work | 237 | 131 | 26 | 112 | targeted chapters |
| PGM-0022 | The Greek Magical Papyri in Translation, Including the Demotic Spells | 397 | 324 | 66 | 265 | targeted chapters |
| PGM-0026 | The Orphic Hymns: A New Translation for the Occult Practitioner | 344 | 406 | 90 | 321 | targeted chapters |
| PLM-0001 | 36 Faces: The History, Astrology and Magic of the Decans | 354 | 1,353 | 7 | 1345 | targeted chapters |
| PLM-0003 | Identifying Planetary Triggers: Astrological Techniques for Prediction | 388 | 483 | 7 | 474 | targeted chapters |
| PLM-0004 | Planetary Magick: Invoking and Directing the Powers of the Planets (Th | 476 | 579 | 66 | 512 | targeted chapters |
| PLM-0005 | Advanced Planetary Magic | 64 | 170 | 50 | 127 | targeted chapters |
| PLM-0006 | Ancient Astrology in Theory and Practice: A Manual of Traditional Tech | 628 | 731 | 0 | 88 | every page |
| PLM-0007 | Ancient Astrology in Theory and Practice: A Manual of Traditional Tech | 704 | 238 | 0 | 244 | targeted chapters |
| PLM-0010 | Astrological Magic: Basic Rituals & Meditations | 373 | 315 | 26 | 295 | targeted chapters |
| PLM-0012 | Celestial Magic: Principles and Practises of the Talismanic Art | 184 | 620 | 16 | 614 | targeted chapters |
| PLM-0013 | Commentaries on the Occult Philosophy of Agrippa | 176 | 181 | 3 | 180 | every page |
| PLM-0015 | Practical Planetary Magick: Working the Magick of the Classical Planet | 215 | 741 | 16 | 732 | targeted chapters |
| PLM-0017 | De Quindecim Stellis: The Comprehensive Translations of Hermes on the  | 149 | 624 | 5 | 627 | targeted chapters |
| PLM-0019 | How to Make and Use Talismans | 101 | 118 | 2 | 123 | targeted chapters |
| PLM-0022 | Making Talismans: Living Entities of Power | 241 | 383 | 20 | 371 | targeted chapters |
| PLM-0024 | Occult Encyclopedia of Magic Squares: Planetary Angels and Spirits of  | 802 | 3,312 | 1 | 3322 | targeted chapters |
| PLM-0027 | Picatrix: A Medieval Treatise on Astral Magic | 385 | 1,005 | 26 | 991 | targeted chapters |
| PLM-0029 | Raphael's Ancient Manuscript of Talismanic Magic (PD) | 110 | 499 | 21 | 465 | every page |
| PLM-0032 | Secrets of Planetary Magic | 115 | 322 | 15 | 308 | targeted chapters |
| PLM-0033 | Secrets of Planetary Ritual: Sabian Planetary Invocations from Picatri | 71 | 159 | 30 | 134 | targeted chapters |
| PLM-0034 | Stellar Magic: A Practical Guide to the Rites of the Moon, Planets, St | 258 | 306 | 16 | 302 | targeted chapters |
| PLM-0035 | Talismanic Magic | 128 | 1,117 | 9 | 1083 | every page |
| PLM-0036 | The Celestial Way: The Spiritual Path of the Stars and Planets | 130 | 190 | 11 | 133 | every page |
| PLM-0037 | The Occult Philosophy Workbook | 229 | 172 | 4 | 170 | targeted chapters |
| PLM-0040 | Three Books of Occult Philosophy | 1106 | 664 | 3 | 667 | targeted chapters |
| PLM-0041 | Arbatel of Magick (Arbatel de Magia Veterum), First Tome: Isagoge (PD) | 36 | 123 | 4 | 124 | targeted chapters |
| REF-0002 | Liber 777 vel Prolegomena Symbolica ad Systemam Sceptico-Mysticae Viae (PD) | 65 | 2,618 | 0 | 2627 | targeted chapters |
| REF-0004 | The Complete Magician's Tables | 430 | 281 | 0 | 12045 | targeted chapters |
| REF-0004-P10 | The Complete Magician's Tables | ? | 650 | 0 | 650 | targeted chapters |
| REF-0004-P11 | The Complete Magician's Tables | ? | 47 | 0 | 47 | targeted chapters |
| REF-0004-P12 | The Complete Magician's Tables | ? | 211 | 0 | 211 | targeted chapters |
| REF-0004-P13 | The Complete Magician's Tables | ? | 222 | 0 | 241 | targeted chapters |
| REF-0004-P14 | The Complete Magician's Tables | ? | 360 | 0 | 364 | targeted chapters |
| REF-0004-P15 | The Complete Magician's Tables | ? | 132 | 0 | 133 | targeted chapters |
| REF-0004-P16 | The Complete Magician's Tables | ? | 421 | 0 | 425 | targeted chapters |
| REF-0004-P17 | The Complete Magician's Tables | ? | 448 | 0 | 447 | targeted chapters |
| REF-0004-P18 | The Complete Magician's Tables | ? | 243 | 0 | 245 | targeted chapters |
| REF-0004-P2 | The Complete Magician's Tables | ? | 1,802 | 0 | 1810 | targeted chapters |
| REF-0004-P3 | The Complete Magician's Tables | ? | 1,339 | 0 | 1347 | targeted chapters |
| REF-0004-P4 | The Complete Magician's Tables | ? | 1,641 | 0 | 1649 | targeted chapters |
| REF-0004-P5 | The Complete Magician's Tables | ? | 1,563 | 0 | 1567 | targeted chapters |
| REF-0004-P6 | The Complete Magician's Tables | ? | 1,858 | 0 | 1858 | targeted chapters |
| REF-0004-P7 | The Complete Magician's Tables | ? | 195 | 0 | 195 | targeted chapters |
| REF-0004-P8 | The Complete Magician's Tables | ? | 413 | 0 | 413 | targeted chapters |
| REF-0004-P9 | The Complete Magician's Tables | ? | 159 | 0 | 159 | targeted chapters |
| SOL-0007 | The Sorcery of Solomon: A Guide to the 44 Planetary Pentacles of the M | 379 | 322 | 28 | 291 | targeted chapters |
| SOL-0011 | Ars Notoria: The Forbidden Medieval Grimoire of Wisdom and Memory - A  | 47 | 46 | 8 | 42 | targeted chapters |
| SOL-0016 | Conjuring the Planetary Intelligences: A Series of Conjurations found  | 52 | 97 | 7 | 96 | targeted chapters |
| SOL-0021 | Secrets of the Magickal Grimoires: The Classical Texts of Magick Decip | 859 | 331 | 48 | 293 | targeted chapters |
| SOL-0024 | Geosophia: The Argo of Magic, Volume II (Encyclopaedia Goetica, Volume | 325 | 1,414 | 61 | 1275 | every page |
| SOL-0037 | The Headless One | 45 | 87 | 7 | 84 | targeted chapters |
| SOL-0057 | Solomonic Magic: Methodology, Texts, and Histories | 378 | 122 | 19 | 108 | targeted chapters |
| SOL-0059 | The Sworn Book of Honorius (Liber Iuratus Honorii) | 338 | 286 | 8 | 285 | targeted chapters |
| SOL-0064 | The Complete Lemegeton (The Complete Lesser Key of Solomon) | 144 | 1,166 | 4 | 1169 | targeted chapters |
| SOL-0065 | The Goetia of Dr Rudd: The Angels & Demons of Liber Malorum Spirituum  | 445 | 826 | 6 | 826 | targeted chapters |
| SOL-0068 | The Greater Key of Solomon, Book One (PD) | 60 | 315 | 23 | 298 | targeted chapters |
| SOL-0069 | The Greater Key of Solomon, Book Two (PD) | 48 | 152 | 23 | 133 | targeted chapters |
| SOL-0074 | The Goetia: The Lesser Key of Solomon the King (Lemegeton, Book I) (PD) | 50 | 305 | 16 | 294 | targeted chapters |
| SOL-0076 | The Magical Treatise of Solomon, or Hygromanteia | 372 | 1,100 | 22 | 1088 | targeted chapters |
| SOL-0085 | The Testament of Cyprian the Mage, Volume II | 256 | 339 | 14 | 331 | targeted chapters |
| THA-0007 | Consorting with Spirits: Your Guide to Working with Invisible Allies | 264 | 103 | 18 | 91 | targeted chapters |
| THA-0010 | Financial Sorcery: Magical Strategies to Create Real and Lasting Wealt | 262 | 151 | 8 | 148 | targeted chapters |
| THA-0023 | Practical Prosperity Magick: Crafting Success & Abundance | 213 | 156 | 2 | 161 | targeted chapters |
| THA-0031 | The Elements of Spellcrafting: 21 Keys to Successful Sorcery | 168 | 113 | 7 | 111 | targeted chapters |
| THE-0007 | Llewellyn's Complete Book of the Moon: Lunar Wisdom for Magic, Healing | 577 | 288 | 22 | 270 | targeted chapters |
| THE-0014 | Living Theurgy: A Course in Iamblichus' Philosophy, Theology and Theur | 394 | 136 | 16 | 120 | targeted chapters |
| UNC-0034 | Steganographia: Secret Writing (Latin text; Book I chapters 1-8 and Bo (PD) | 43 | 449 | 10 | 395 | every page |
| UNC-0040 | The Book of the Magi: a verbatim reprint of Barrett's Magus, London, 1 (PD) | 312 | 102 | 0 | 44 | every page |
| UPLD-2026B-01 | Liber CMLXIII (963): The Treasure-House of Images (PD) | ? | 73 | 2 | 38 | targeted chapters |
| UPLD-2026B-02 | The Invoking Pentagram Ritual of Water (PD) | ? | 16 | 1 | 17 | targeted chapters |
| UPLD-2026B-03 | The Invoking Pentagram Ritual of Fire (PD) | ? | 16 | 1 | 18 | targeted chapters |
| UPLD-2026B-04 | The Invoking Pentagram Ritual of Air (PD) | ? | 16 | 1 | 18 | targeted chapters |
| UPLD-2026B-05 | The Invoking Pentagram Ritual of Earth (PD) | ? | 20 | 1 | 21 | targeted chapters |
| UPLD-2026B-06 | Lesser Invoking Ritual of the Pentagram (LIRP) (PD) | ? | 18 | 1 | 18 | targeted chapters |
| UPLD-2026B-07 | Lesser Banishing Ritual of the Pentagram: An all-in-one Guide for the  | ? | 30 | 1 | 32 | targeted chapters |
| UPLD-2026B-08 | Lesser Banishing Ritual of the Pentagram (LBRP) - compact (PD) | ? | 17 | 1 | 17 | targeted chapters |
| UPLD-2026B-09 | The Zodiac and the Tarot | ? | 70 | 0 | 73 | targeted chapters |
| UPLD-2026B-20 | Ancient Astrology in Theory and Practice: A Manual of Traditional Tech | ? | 242 | 0 | 252 | targeted chapters |
| UPLD-2026C-01 | The Book of Magical Psalms - Part 1 (Shadow Tree Series Vol. 5) | ? | 433 | 261 | 176 | targeted chapters |
| UPLD-2026C-02 | The Book of Magical Psalms - Part 2 (Shadow Tree Series Vol. 5) | ? | 355 | 224 | 134 | targeted chapters |
| UPLD-2026C-03 | The Book of Magical Psalms - Part 3 (Shadow Tree Series Vol. 5) | ? | 497 | 309 | 191 | targeted chapters |
| UPLD-2026C-08 | The Book of Seals & Amulets (Shadow Tree Series Vol. 3) | 510 | 688 | 55 | 606 | every page |
| UPLD-2026D-01 | The Sun of Knowledge (Shams al-Ma'arif): An Arabic Grimoire in Selecte | 324 | 925 | 25 | 815 | every page |
| UPLD-2026D-12 | The Book of the Prophet Daniel: Astrology, Divination, and Herbal Wisd | 100 | 270 | 10 | 227 | every page |
| UPLD-2026D-16 | Uṣūl ʿIlm al-Ḥurūf: The Principles of the Science of Letters: On the S | 196 | 810 | 42 | 669 | every page |
| UPLD-2026D-17 | Wisdom of the Ages and Secret of the Sages: On Talismans, Secret Alpha | 326 | 436 | 27 | 293 | every page |
| UPLD-2026D-18 | al-Asrar al-Rabbaniyyah: The Divine Secrets: On the Mysteries of the A | 183 | 597 | 31 | 417 | every page |

## Second-pass candidates (older records with fewer than one item per page)

| Id | Title | Pages | Items | Items per 100 pages |
|---|---|---|---|---|
| GDQ-0354 | Self-Initiation into the Golden Dawn Tradition | 1120 | 227 | 20 |
| GDQ-0417 | The Golden Dawn (7th edition) | 1135 | 279 | 25 |
| SOL-0057 | Solomonic Magic: Methodology, Texts, and Histories | 378 | 122 | 32 |
| PLM-0007 | Ancient Astrology in Theory and Practice: A Manual of Traditional Tech | 704 | 238 | 34 |
| AST-0003 | Secrets of Predictive Astrology: Improve the Scope of Your Forecasts U | 454 | 154 | 34 |
| THE-0014 | Living Theurgy: A Course in Iamblichus' Philosophy, Theology and Theur | 394 | 136 | 35 |
| SOL-0021 | Secrets of the Magickal Grimoires: The Classical Texts of Magick Decip | 859 | 331 | 39 |
| THA-0007 | Consorting with Spirits: Your Guide to Working with Invisible Allies | 264 | 103 | 39 |
| MED-0019 | The Sacred Cord Meditations | 159 | 72 | 45 |
| THE-0007 | Llewellyn's Complete Book of the Moon: Lunar Wisdom for Magic, Healing | 577 | 288 | 50 |
| GDQ-0421 | The Magick of Aleister Crowley: A Handbook of the Rituals of Thelema | 308 | 155 | 50 |
| NOR-0026 | The Nine Doors of Midgard: A Curriculum of Rune-Work | 237 | 131 | 55 |
| THA-0010 | Financial Sorcery: Magical Strategies to Create Real and Lasting Wealt | 262 | 151 | 58 |
| PLM-0040 | Three Books of Occult Philosophy | 1106 | 664 | 60 |
| REF-0004 | The Complete Magician's Tables | 430 | 281 | 65 |
| THA-0031 | The Elements of Spellcrafting: 21 Keys to Successful Sorcery | 168 | 113 | 67 |
| AST-0018 | Hellenistic Astrology: The Study of Fate and Fortune | 698 | 498 | 71 |
| GDQ-0355 | Skrying on the Tree of Life | 315 | 226 | 72 |
| THA-0023 | Practical Prosperity Magick: Crafting Success & Abundance | 213 | 156 | 73 |
| PLM-0037 | The Occult Philosophy Workbook | 229 | 172 | 75 |
| ENO-0027 | The Angelical Language, Volume I: The Complete History and Mythos of t | 314 | 256 | 82 |
| PGM-0022 | The Greek Magical Papyri in Translation, Including the Demotic Spells | 397 | 324 | 82 |
| BAR-0004 | Initiation into Hermetics: A Course of Instruction of Magic Theory and | 155 | 127 | 82 |
| PLM-0010 | Astrological Magic: Basic Rituals & Meditations | 373 | 315 | 84 |
| SOL-0059 | The Sworn Book of Honorius (Liber Iuratus Honorii) | 338 | 286 | 85 |
| SOL-0007 | The Sorcery of Solomon: A Guide to the 44 Planetary Pentacles of the M | 379 | 322 | 85 |
| AST-0006 | The Astrological Moon: Aspects, Signs, Cycles and the Mythology of the | 234 | 199 | 85 |
| AST-0008 | Ars Vercanus: Advanced Magickal Techniques | 440 | 404 | 92 |
| KAB-0007 | Kabbalah, Magic & the Great Work of Self-Transformation: A Complete Co | 372 | 344 | 92 |

BARRED: BAR-0007 stays out of the apps on your instruction and is not a candidate.

## Your astrology files and charts

| Kind of file | Listed only | Text extracted | Partly structured | Duplicate of another file | Left out by your rule |
|---|---|---|---|---|---|
| Archive copy | 0 | 0 | 1 | 0 | 0 |
| Astrology calendar (ICS) | 59 | 0 | 0 | 118 | 0 |
| Chart image / screenshot | 65 | 0 | 0 | 48 | 0 |
| Chart report | 3 | 115 | 19 | 81 | 0 |
| Past AI work / prompt (own work) | 41 | 0 | 0 | 0 | 1 |
| Private (not opened) | 0 | 0 | 0 | 0 | 3 |

- "Text extracted" for chart reports means the words and numbers of every page are in the private chart store. Structured so far: the natal data sheets (positions, asteroids, comets, fixed stars, lots, parans) and, from today, the Firdaria periods.
- Chart images and screenshots have to be read by eye, one at a time; none of the "listed only" images has been read yet.
- The calendar files hold 40,186 events and stay unimported on your instruction.
- The prompt and past-work files were digested into the prompt register on 29 November (Project doc 14); the coverage registry still shows them as listed only.
- Chart data stays in the private store. It is not in Project documents and not in Git.

## How long the rest takes (estimate)

Measured today: one reader covers about 100 pages in about ten minutes. 128,419 pages is therefore about 214 reader-hours; with three readers side by side, about 71 hours of running time. The plan's usage limits stopped the readers on 30 November and 1 December, so in practice this is several weeks of sessions, not one. Each session resumes from the saved page of each book.

