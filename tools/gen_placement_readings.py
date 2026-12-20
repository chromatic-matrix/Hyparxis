"""Book readings for the extended natal placements (owner request, asked three times: "full interpretations and explanations of
every extended placement", "what each book says, quoted briefly or restated, with the page", "where the books disagree, shown
side by side").

Reads the mined book records and keeps every statement whose subject is something the app computes for a natal chart:
  planet_sign:<Planet>:<Sign>    planet_house:<Planet>:<n>     ruler_in_house:<n>:<m>     house:<n>
  dignity:<Planet>:<condition>   condition:<domicile|exaltation|detriment|fall|peregrine|dignity>
  sect:chart | sect:light | sect:planet | sect:planet:<Planet> | sect:role | sect:rejoicing
  lot:<Name> | lot_sign:<Name>:<Sign> | lot_house:<Name>:<n> | lot:lord | lot_lord:<Name> | technique:lots
  bound_table:<Sign> (with degree span when the record prints one) | bound_of:<Planet> | technique:bounds
  decan:<Sign>:<1-3> | technique:decans
  triplicity:<Element> | triplicity:sect_light | technique:triplicity
  technique:profections | technique:lord_of_year
  planet:<Planet> (a book's reading of the planet's nature, any placement) | asc_sign:<Sign> (the sign rising)
Section astro_readings (records mined from 15 Dec 2026: entity, placement, reading, page, tradition) is read by astro_reading_keys();
each row keeps the record's own tradition tag (e.g. "Hermetic Brotherhood of Luxor, 19th century"), so a modern book never reads as an
ancient one. Readings of Uranus, Neptune, world ages and other things the app does not compute here are counted and left out.
Nothing is written here: the statement is the record's own text (the readers paraphrased in-copyright books; public-domain
records may hold the author's words). A statement without a page is dropped, never given a guessed page. Statements from
in-copyright books that carry a quotation of more than 15 words are dropped and counted.

Usage: python3 -I tools/gen_placement_readings.py RECORDS_DIR CORE_SQLITE [EXCLUDED_JSON]
Writes table placement_reading into CORE_SQLITE (dropped and rebuilt each run).
"""
import glob, json, os, re, sqlite3, sys, collections

PLANETS = ['Sun', 'Moon', 'Mercury', 'Venus', 'Mars', 'Jupiter', 'Saturn']
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
ELEMENT = {s: ['Fire', 'Earth', 'Air', 'Water'][i % 4] for i, s in enumerate(SIGNS)}
P = '|'.join(PLANETS); S = '|'.join(SIGNS)
ORDW = ['first', 'second', 'third', 'fourth', 'fifth', 'sixth', 'seventh', 'eighth', 'ninth', 'tenth', 'eleventh', 'twelfth']
ROMAN = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII']
NUM = r'(?:1[0-2]|[1-9])(?:st|nd|rd|th)?|' + '|'.join(ORDW) + '|' + '|'.join(sorted(ROMAN, key=len, reverse=True))
SECTIONS = ('correspondences', 'timing_rules', 'rules', 'glossary', 'definitions', 'dictionary', 'computable_rules', 'disagreements')
DEFINING = ('glossary', 'definitions', 'dictionary')
MAXLEN = 700

def house_no(t):
    t = t.strip()
    if t.lower() in ORDW: return ORDW.index(t.lower()) + 1
    if t.upper() in ROMAN and not re.search(r'\d', t): return ROMAN.index(t.upper()) + 1
    m = re.match(r'(\d+)', t)
    return int(m.group(1)) if m and 1 <= int(m.group(1)) <= 12 else None

# ---- which books count as astrology (sect, houses, lots etc. mean something else in a book of Jewish lore or geomancy)
ASTRO_ID = re.compile(r'BOOK-AST-|BOOK-PLM-|UPLD-2026B-20|BOOK-GDQ-042[23]|BOOK-CHA-001[34]|BOOK-SOL-002[34]|UPLD-2026D-12|BOOK-THE-0007')
NOT_ASTRO = {'ARCHIVE-BOOK-DIV-0035'}   # geomancy: its "houses" and "Part of Fortune" belong to the geomantic figure

# ---- tradition: a named authority in the statement, else one tradition named by the record's title and summary
AUTH = [('Hellenistic', r"\b(Valens|Dorotheus|Ptolem(y|aic)|Paulus|Rhetorius|Antiochus|Porphyry|Firmicus|Teucer|Hephaisti?o|Manilius|Liber Hermetis|Thrasyllus|Nechepso|Petosiris|Serapio|Olympiodorus|Michigan Papyrus|Critodemus|Hellenistic)\b"),
        ('medieval', r"\b(Picatrix|Abu Ma'?shar|Sahl|Masha'?allah|Bonatti|Ibn Ezra|al-Biruni|Abenragel|Thabit|medieval|Persian)\b|\bArabic\b(?! [Pp]arts?)"),
        ('Renaissance', r"\b(Agrippa|Ficino|Lilly|Cardan|Morin|Renaissance|Gadbury|Ramesey|Partridge)\b"),
        ('modern', r"\b(Alan Leo|Sepharial|Wilson|Crowley|777|Golden Dawn|Book T|modern)\b"),
        ('Indian', r"\b(Yavanajataka|Brihat Jataka|Parasara|Jagannath|Somanath|drekkana)\b")]
def traditions(text):
    return [t for t, rx in AUTH if re.search(rx, text)]

def record_tradition(d):
    t = ' '.join(str(d.get(k) or '') for k in ('title', 'summary'))
    found = [n for n, rx in [('Hellenistic', r'\bHellenistic\b'), ('medieval', r'\bmedieval\b'), ('Renaissance', r'\bRenaissance\b'), ('modern', r'\bmodern astrolog')] if re.search(rx, t, re.I)]
    return found[0] if len(found) == 1 else ''

# ---- lots
LOTNAME = {'fortune': 'Fortune', 'fortuna': 'Fortune', 'spirit': 'Spirit', 'daimon': 'Spirit', 'daemon': 'Spirit', 'eros': 'Eros', 'necessity': 'Necessity',
           'courage': 'Courage', 'victory': 'Victory', 'nemesis': 'Nemesis', 'exaltation': 'Exaltation', 'basis': 'Basis', 'foundation': 'Basis'}
LOT_RX = re.compile(r"\b(?:Arabic )?(?:Lot|Part|Point)s? of (?:the )?([A-Z][A-Za-z'-]+(?: (?:and|or) [A-Z][a-z]+)?)")

def lot_name(raw):
    w = raw.split()[0].lower()
    return LOTNAME.get(w, raw.strip())

# ---- statement text for one item, by the record's own fields
def text_of(sec, it):
    j = lambda v: '; '.join(map(str, v)) if isinstance(v, list) else ('' if v is None else str(v))
    if sec == 'correspondences': return j(it.get('value')) + ((' (' + j(it.get('notes')) + ')') if it.get('notes') else '')
    if sec == 'timing_rules': return j(it.get('rule'))
    if sec == 'rules': return ' '.join(x for x in (j(it.get('definition')), j(it.get('procedure'))) if x)
    if sec in DEFINING: return j(it.get('definition') or it.get('meaning') or it.get('rule'))
    if sec == 'computable_rules': return ' '.join(x for x in (j(it.get('rule')), j(it.get('procedure')), ('Result: ' + j(it.get('output'))) if it.get('output') else '') if x)
    if sec == 'disagreements':
        if it.get('position_a'): return 'One position: ' + j(it.get('position_a')) + ' Other position: ' + j(it.get('position_b'))
        return j(it.get('detail') or it.get('positions') or it.get('position') or it.get('note') or it.get('text') or it.get('issue'))
    return ''

def subject_of(sec, it):
    for k in ('entity', 'term', 'name', 'topic', 'issue', 'point', 'applies_to'):
        v = it.get(k)
        if isinstance(v, str) and v.strip(): return re.sub(r'\s+', ' ', v.strip())
    return ''

def page_of(it):
    for k in ('page', 'pages', 'p', 'pdf_page'):
        v = it.get(k)
        if v not in (None, '') and str(v).strip(): return str(v).strip()
    return ''

def brief(t):
    t = re.sub(r'\s+', ' ', t).strip()
    if len(t) <= MAXLEN: return t
    cut = t[:MAXLEN]; m = max(cut.rfind('. '), cut.rfind('; '))
    return (cut[:m + 1] if m > 200 else cut.rsplit(' ', 1)[0]) + ' …'

QUOTE = re.compile(r'"([^"]+)"|“([^”]+)”')
def long_quote(t):
    return any(len((a or b).split()) > 15 for a, b in QUOTE.findall(t))

NATAL = re.compile(r"natal|meaning|reading|interpret|delineat|character|personality|temperament|keyword|shadow|signif|nature|theme|health|book's|archetyp|past-life|current life|roadmap", re.I)
ELECT = re.compile(r'operation|work|suitable|election|ritual|talisman|spell|papyri|picatrix', re.I)

MAGIC_BOOKS = re.compile(r'BOOK-PLM-0027|BOOK-GDQ-042[23]|BOOK-PLM-0009|BOOK-PLM-0010|BOOK-PLM-0032|BOOK-PLM-0033|BOOK-PLM-0038')

def classify(sec, subj, key, text, aid):
    out = classify_(sec, subj, key, text, aid)
    if sec == 'timing_rules' and MAGIC_BOOKS.search(aid): out = [(k, kind, 'election' if ctx == 'natal' else ctx, f, v, a, b) for k, kind, ctx, f, v, a, b in out]
    return [o for o in out if not (o[2] == 'magic' and re.search(r'malefic|curse|onto another', text, re.I))]

def classify_(sec, subj, key, text, aid):
    """[(key, kind, context, facet, value, deg_from, deg_to)] for one item; empty when it is not keyed to a computed placement."""
    out = []
    kind_def = 'definition' if sec in DEFINING else ('disagreement' if sec == 'disagreements' else ('rule' if sec in ('timing_rules', 'computable_rules', 'rules') else 'reading'))
    def add(k, kind=None, ctx='natal', facet='', value='', a=None, b=None): out.append((k, kind or kind_def, ctx, facet, value, a, b))
    s = re.sub(r'^(Decan|Decans|Placement):\s*', '', subj)
    sk = f'{s} | {key}' if key and sec != 'rules' else s
    astro = bool(ASTRO_ID.search(aid)) and aid not in NOT_ASTRO

    # decans: "Decan Aries I", "Aries 1", "Aries face 2", "Decanate Aries 3 (20-30°)", "second decan of Leo"
    m = (re.match(rf'^(?:Decan(?:ate)? )?({S})(?: (?:face|decan))? (I{{1,3}}|[123])\b', s) or re.match(rf'^(first|second|third) (?:decan|face) of ({S})$', s, re.I))
    if m and (astro or aid in ('ARCHIVE-BOOK-PLM-0040', 'ARCHIVE-BOOK-PLM-0027')):
        if m.group(1).lower() in ('first', 'second', 'third'): sign, n = m.group(2), ['first', 'second', 'third'].index(m.group(1).lower()) + 1
        else: sign, n = m.group(1), {'I': 1, 'II': 2, 'III': 3}.get(m.group(2), None) or int(m.group(2))
        k = key.lower()
        if re.search(r'angel|goetic|spirit|shem|incense|tarot|deity|egyptian_name|god_36|ink|mode_alchemical|seasonal|card|hexagram|rune', k): return []
        if re.search(r'ruler|lord', k):
            pl = re.match(rf'^\s*(?:[A-Z][a-z]+-)?({P})\b', text); add(f'decan:{sign}:{n}', 'table', 'natal', 'decan ruler', pl.group(1) if pl else '')
        elif re.search(r'magic|talisman|purpose|made in this|use', k): add(f'decan:{sign}:{n}', 'reading', 'magic')
        elif re.search(r'theme|title|image|meaning|signif|power|descr|interpret|historical|nature|keyword', k) or sec in DEFINING or not key: add(f'decan:{sign}:{n}', 'reading')
        return out
    if not astro: return []

    # planet in sign (one or several signs)
    m = re.match(rf'^({P}) in ((?:{S})(?:\s*(?:,|or|and)\s*(?:{S}))*)\s*(\(.*\))?$', s)
    if m and not re.search(r'house|worked example', key + s, re.I):
        signs = re.findall(S, m.group(2))
        if re.search(r'dignit', key, re.I): ctx, kind = 'natal', 'table'
        elif sec == 'timing_rules' or ELECT.search(key): ctx, kind = 'election', 'rule'
        elif NATAL.search(key) or sec in DEFINING: ctx, kind = 'natal', None
        else: return []
        for sg in signs: add(f'planet_sign:{m.group(1)}:{sg}', kind, ctx, 'dignity' if kind == 'table' else '', text.strip().lower() if kind == 'table' else '')
        return out
    # planet in house
    m = re.match(rf'^({P}) in (?:the )?((?:{NUM})(?:\s*(?:,|or|and)\s*(?:{NUM}))*)(?: house| place)s?$', s, re.I) or re.match(rf'^({P}) in (?:house|place) ((?:\d+)(?:\s*(?:,|or|and)\s*\d+)*)$', s, re.I)
    if m:
        if sec == 'timing_rules' or ELECT.search(key): return []
        if not (NATAL.search(key) or sec in DEFINING or not key): return []
        for h in re.split(r'\s*(?:,|or|and)\s*', m.group(2)):
            n = house_no(h)
            if n: add(f'planet_house:{m.group(1)}:{n}')
        return out
    # ruler of one house in another (Rhetorius etc.)
    m = re.match(r'^(\d{1,2})(?:st|nd|rd|th)? (?:ruler|lord) in (?:the )?(\d{1,2})(?:st|nd|rd|th)?(?: house| place)?$', s, re.I)
    if m and 1 <= int(m.group(1)) <= 12 and 1 <= int(m.group(2)) <= 12:
        add(f'ruler_in_house:{int(m.group(1))}:{int(m.group(2))}'); return out
    # houses (places)
    m = re.match(rf'^(?:the )?(?:(?:House|Place) ({NUM})|({NUM}) (?:house|place))(?: \([^)]*\))?$', s, re.I)
    if m:
        n = house_no(m.group(1) or m.group(2))
        if n and not re.search(r'lost|third-party|direction|body part|aspects \(|almuten|points|natural sign|title as printed|ruled via|chronological|phase of', key, re.I):
            add(f'house:{n}'); return out
        return []

    # lots
    m = LOT_RX.search(s)
    if m and not re.search(r'lots? of (the )?(earth|plant|soul|man)', s, re.I) and not re.search(r'transit|progress|return|\bSR\b', s[:m.start()], re.I):
        name = lot_name(m.group(1)); rest = s[m.end():]
        if re.search(r'\bterm of|conj\.|besieged|combust|partile|opposition|square|sextile|trine|node|algol|spica|cor leonis|progress', rest + key, re.I):
            return []
        signs = re.findall(S, rest); houses = [house_no(h) for h in re.findall(r'\b(1[0-2]|[1-9])(?:st|nd|rd|th)\b', rest)]
        if 'debility' in rest.lower() or 'dignity' in rest.lower():
            label_val = ('debility' if 'debility' in rest.lower() else 'dignity')
            for sg in signs: add(f'lot_sign:{name}:{sg}', 'table', 'natal', 'lot condition', label_val)
            for h in houses:
                if h: add(f'lot_house:{name}:{h}', 'table', 'natal', 'lot condition', label_val)
            if re.search(r'\bAsc\.|Midheaven', rest):   # "Asc. or Midheaven": the 1st and the 10th from the rising sign are only approximations; keep as lot-level
                add(f'lot:{name}', 'table', 'natal', 'lot condition', label_val)
            return out
        if signs and re.match(r'^\s*in ', rest): [add(f'lot_sign:{name}:{sg}') for sg in signs]; return out
        if houses and re.match(r'^\s*in ', rest): [add(f'lot_house:{name}:{h}') for h in houses if h]; return out
        if rest.strip() and not rest.strip().startswith('('): return []
        kind = 'table' if re.search(r'formula', key, re.I) else (None if not re.search(r'meaning|signif|definition', key, re.I) else 'definition')
        add(f'lot:{name}', kind, 'natal', 'formula' if kind == 'table' else '', '')
        lm = re.search(r'\b(lord|ruler|master) of (the |this )?(lot|part)\b', text, re.I)
        if lm: add(f'lot_lord:{name}')
        return out
    if re.match(r"^(lots?|lot analysis|lots from places|arabic parts?|parts|the lots|hermetic lots)$", s, re.I) or (sec in DEFINING and re.match(r'^(lot|lots|arabic parts?|part)$', s, re.I)):
        add('technique:lots')
        if re.search(r'\b(lord|ruler) of (the )?(lot|part)', text, re.I): add('lot:lord')
        return out

    # sect
    low = sk.lower()
    if re.search(r'triplicity (lords|rulers) of (the )?sect light', low):
        add('triplicity:sect_light'); return out
    if re.match(r'^(diurnal|nocturnal)( chart)?\b', s, re.I) and (re.search(r'return|lord of the chart', text, re.I) or not re.search(r'sect|horizon', text, re.I)): return []
    if re.search(r'\bsect\b|sect light|sect leader|\bhayz\b|rejoic|^(diurnal|nocturnal)$', low) and not re.search(r'rejoicing planet', key, re.I):
        if re.search(r'rejoic|hayz', low): add('sect:rejoicing')
        elif re.search(r'sect light|sect leader', low): add('sect:light')
        elif re.search(r'benefic|malefic|of the sect|contrary|in sect|out of sect|most positive|interpreting by sect|sect rule|spectrum', low): add('sect:role')
        elif re.match(rf'^({P}) \| ', sk) and 'sect' in key.lower():
            add(f'sect:planet:{re.match(P, sk).group(0)}')
        elif re.search(r'membership|planet sect|sect mates|team|^sect \| (diurnal|nocturnal)|^(diurnal|nocturnal)$', low): add('sect:planet')
        else: add('sect:chart')
        return out

    # dignity conditions: definitions, planet-specific conditions, and the dignity tables
    m = re.match(r'^(domicile|rulership|exaltation|detriment|exile|fall|peregrine|peregrination|essential dignit(?:y|ies)|dignit(?:y|ies)|debilit(?:y|ies))\b', s, re.I)
    if m and (sec in DEFINING or sec in ('rules', 'disagreements') or re.search(r'defin|meaning', key, re.I)):
        w = m.group(1).lower()
        canon = 'domicile' if w in ('domicile', 'rulership') else 'detriment' if w in ('detriment', 'exile') else 'peregrine' if w.startswith('peregrin') else w if w in ('exaltation', 'fall') else 'dignity'
        add(f'condition:{canon}', 'definition' if sec != 'disagreements' else 'disagreement'); return out
    m = re.match(rf'^({P}) (?:in|is in) (?:its |his |her )?(detriment|fall|exaltation|domicile|own sign|exile)\b', s, re.I)
    if m:
        w = m.group(2).lower(); canon = {'own sign': 'domicile', 'exile': 'detriment'}.get(w, w)
        add(f'dignity:{m.group(1)}:{canon}'); return out
    m = re.match(rf'^({P})$', s)
    if m and re.match(r'^(detriment|fall|exaltation|rulership|domicile)( \(sign\))?$', key, re.I) and sec == 'correspondences':
        canon = {'rulership': 'domicile'}.get(key.split()[0].lower(), key.split()[0].lower())
        for sg in re.findall(S, text.split('(')[0]): add(f'planet_sign:{m.group(1)}:{sg}', 'table', 'natal', 'dignity', canon)
        return out
    m = re.match(rf'^({S})$', s)
    if m and sec == 'correspondences':
        km = re.match(r'^(domicile|exaltation|detriment|fall) (lord|ruler)$', key, re.I)
        if km:
            pl = re.match(rf'^\s*({P})\b', text)
            if pl: add(f'planet_sign:{pl.group(1)}:{m.group(1)}', 'table', 'natal', 'dignity', km.group(1).lower())
            return out
        tm = re.match(r'^triplicity ruler\s*-\s*(day|night|participating)', key, re.I)
        if tm:
            pl = re.match(rf'^\s*({P})\b', text)
            if pl: add(f'triplicity:{ELEMENT[m.group(1)]}', 'table', 'natal', f'triplicity {tm.group(1).lower()}', pl.group(1))
            return out
        if re.search(r"terms?\b|bounds?\b", key, re.I):
            bm = re.match(rf'^\s*({P}):\s*(\d+)°\s*-\s*(\d+)°', text); sysm = re.match(r'^(\w+) bound', key)
            if bm: add(f'bound_table:{m.group(1)}', 'table', 'natal', 'bound lord · ' + (sysm.group(1) if sysm else key), bm.group(1), int(bm.group(2)), int(bm.group(3)))
            else: add(f'bound_table:{m.group(1)}', 'table', 'natal', 'bounds of the sign')
            return out
        return []

    # bounds (terms)
    m = re.match(rf'^Term ({S}) (\d+)-(\d+)° \(([^)]*)\)$', s)
    if m and re.search(r'lord', key, re.I):
        pl = re.match(rf'^\s*({P})\b', text); a, b = int(m.group(2)), int(m.group(3))
        inclusive = 'whole degrees' in text
        add(f'bound_table:{m.group(1)}', 'table', 'natal', 'bound lord · ' + m.group(4), pl.group(1) if pl else '', a, b + 1 if inclusive else b)
        return out
    m = re.match(rf'^Term ({S}) \(([^)]*)\)$', s)
    if m: add(f'bound_table:{m.group(1)}', 'table', 'natal', 'bounds of the sign · ' + m.group(2)); return out
    m = re.search(rf'\bin terms? of ((?:{P})(?:\s*(?:,|or|and)\s*(?:{P}))*)', s, re.I)
    if m:
        for pl in re.findall(P, m.group(1)): add(f'bound_of:{pl}', 'table', 'natal', 'in the bound of', '')
        return out
    if re.match(r'^(terms?|bounds?|egyptian bounds?|ptolemaic terms?|terms? \(general\)|bounds? \(|the bounds)\b', s, re.I) or re.match(r'^(egyptian )?bounds?\b|^terms?\b', s, re.I) and sec in DEFINING:
        add('technique:bounds'); return out
    if sec == 'rules' and re.search(r'\bbounds?\b', s, re.I): add('technique:bounds'); return out

    # decans as a technique
    if re.match(r'^(decans?|decanates?|faces?|decans \(history)', s, re.I): add('technique:decans'); return out
    if sec == 'rules' and re.search(r'\bdecans?\b', s, re.I): add('technique:decans'); return out

    # triplicity
    m = re.match(r'^(?:Triplicity rulers: )?(Fire|Earth|Air|Water)(?: triplicity)?$', s)
    if m and re.search(r'ruler|lord', key + s, re.I):
        if re.search(P, text): add(f'triplicity:{m.group(1)}', 'table', 'natal', 'triplicity rulers')
        return out
    if re.match(r'^(triplicit(y|ies)|triplicity (lords|rulers)|day triplicity|triplicity rulers?)\b', s, re.I) or (sec == 'rules' and re.search(r'triplicit', s, re.I)):
        add('technique:triplicity'); return out

    # profections and the lord of the year
    if re.search(r'profect', sk, re.I):
        add('technique:profections')
        if re.search(r'lord of the year', text, re.I): add('technique:lord_of_year')
        return out
    if re.search(r'lord of the year|year.?lord', sk, re.I): add('technique:lord_of_year'); return out
    return out

# ---- section astro_readings: {entity, placement, reading, page, tradition}
ASTRO_SKIP = re.compile(r'Governor of the world|world-age|marriage compatibility|healing|\bbrain\b|transit|birth month|undiscovered|Dark Satellite', re.I)
def astro_reading_keys(it):
    """Keys for one astro_readings row, or [] when it is about something the placement tab does not compute."""
    ent = re.sub(r'\s+', ' ', str(it.get('entity') or '')).strip(); pl = re.sub(r'\s+', ' ', str(it.get('placement') or '')).strip()
    if not ent or ASTRO_SKIP.search(ent + ' ' + pl): return []
    m = re.match(rf'^({S})(?: \(rising\))?$', ent)
    if m and re.search(r'ascendant|rising', pl, re.I): return [f'asc_sign:{m.group(1)}']
    m = re.match(rf'^({P})\b(.*)$', ent)
    if not m or re.match(rf'^\s*(?:,|and|/)\s*(?:{P}|planets)', m.group(2)): return []
    planet = m.group(1)
    if re.match(rf'^{planet}\b', pl):
        h = re.search(rf'\bin the ((?:1[0-2]|[1-9])(?:st|nd|rd|th)?|{"|".join(ORDW)}) (?:house|angle)', pl, re.I)
        if h: return [f'planet_house:{planet}:{house_no(h.group(1))}']
        if re.search(r'\bin the ascendant\b|\brising$', pl, re.I) and not re.search(r'afflict|configured', pl, re.I): return [f'planet_house:{planet}:1']
        if re.search(r'\bin the mid-?heaven\b', pl, re.I): return [f'planet_house:{planet}:10']
    return [f'planet:{planet}']

def astro_rows(d, aid, title, author, pd, rtrad, work, dropped, unkeyed):
    rows = []
    for it in d.get('astro_readings') or []:
        if not isinstance(it, dict): continue
        text = re.sub(r'\s+', ' ', str(it.get('reading') or '')).strip()
        if not text: continue
        keys = astro_reading_keys(it)
        if not keys: unkeyed[aid] += 1; continue
        page = page_of(it)
        if not page: dropped['no page'] += 1; continue
        # the row is the reader's restatement unless the record marks it verbatim
        verbatim = pd and bool(it.get('verbatim'))
        if not verbatim and not pd and long_quote(text): dropped['quotation over 15 words in an in-copyright book'] += 1; continue
        basis, pdfp = page_fields(d, page)
        trad = str(it.get('tradition') or '').strip() or rtrad
        label = str(it.get('entity')).strip() + ' · ' + str(it.get('placement') or '').strip()
        for k in keys:
            rows.append((k, 'reading', 'natal', label[:240], brief(text), 'public domain' if verbatim else 'paraphrase', aid, work, title[:240], author[:160], page, basis, pdfp, trad, '', '', None, None, 'astro_readings'))
    return rows

def load_records(rdir):
    out = []
    for f in sorted(glob.glob(os.path.join(rdir, '*.json'))):
        if '.v3.' in f or '.part' in f or f.endswith('.tmp'): continue
        v3 = f[:-5] + '.v3.json'
        if os.path.exists(v3):
            try:
                if json.load(open(v3)).get('status') == 'complete': f = v3
            except Exception: pass
        try: d = json.load(open(f))
        except Exception: continue
        if isinstance(d, dict) and d.get('archive_id'): out.append(d)
    return out

def work_of(d):
    """One id per book, so that two records of one book (a second pass, an upload of the same title, the parts of one table book) are never
    set against each other; the volumes of a multi-volume work stay apart."""
    full = str(d.get('title') or d['archive_id'])
    t = re.split(r'[:(]', full)[0].strip().lower()
    vm = re.search(r'\b(?:Volume|Vol\.)\s*(One|Two|Three|I{1,3}|IV|\d+)\b', full, re.I)
    if vm: t += ' vol ' + {'one': '1', 'two': '2', 'three': '3', 'i': '1', 'ii': '2', 'iii': '3', 'iv': '4'}.get(vm.group(1).lower(), vm.group(1))
    a = d.get('author'); a = (a[0] if isinstance(a, list) and a else a) or ''
    return t + ' / ' + (str(a).split()[0].strip(',;').lower() if str(a).split() else '')

def page_fields(d, page):
    notes = ' '.join(str(d.get(k) or '') for k in ('edition_note', 'page_note'))
    pdf = re.findall(r'pdf\s*(\d+(?:\s*[-–]\s*\d+)?)', page, re.I)
    if pdf: return 'pdf', ', '.join(re.sub(r'\s+', '', x) for x in pdf)
    if re.search(r'Page refs are PRINTED pages', notes): return 'printed', ''
    return 'pdf', page   # mining protocol: every page is the PDF page of the owner's file unless the record says otherwise

def build(rdir, core, excluded):
    rows = []; dropped = collections.Counter(); unkeyed = collections.Counter(); astro_added = collections.Counter()
    for d in load_records(rdir):
        aid = d['archive_id']
        if aid in excluded: continue
        title = str(d.get('title') or aid); author = d.get('author') or ''
        author = '; '.join(author) if isinstance(author, list) else str(author)
        pd = bool(d.get('public_domain')); rtrad = record_tradition(d); work = work_of(d)
        ar = astro_rows(d, aid, title, author, pd, rtrad, work, dropped, unkeyed); rows += ar
        if ar: astro_added[aid] += len(ar)
        for sec in SECTIONS:
            for it in d.get(sec) or []:
                if not isinstance(it, dict): continue
                subj = subject_of(sec, it); key = str(it.get('key') or (it.get('topic') if sec == 'rules' else '') or '')
                text = text_of(sec, it).strip()
                if not subj or not text: continue
                keys = classify(sec, subj, key, text, aid)
                if not keys: continue
                page = page_of(it)
                if not page: dropped['no page'] += 1; continue
                if not pd and long_quote(text): dropped['quotation over 15 words in an in-copyright book'] += 1; continue
                basis, pdfp = page_fields(d, page)
                srcs = it.get('source_authors'); srcs = ' '.join(srcs) if isinstance(srcs, list) else str(srcs or '')
                trad = ' / '.join(traditions(' '.join((subj, key, text, srcs)))) or rtrad
                label = subj + (' · ' + key if key and key != subj else '')
                for k, kind, ctx, facet, value, a, b in keys:
                    rows.append((k, kind, ctx, label[:240], brief(text), 'public domain' if pd else 'paraphrase', aid, work, title[:240], author[:160], page, basis, pdfp, trad, facet, value, a, b, sec))
    seen = set(); uniq = []
    for r in rows:
        sig = (r[0], r[6], r[4], r[14], r[16])
        if sig in seen: continue
        seen.add(sig); uniq.append(r)
    db = sqlite3.connect(core)
    db.execute('DROP TABLE IF EXISTS placement_reading')
    db.execute('''CREATE TABLE placement_reading(key TEXT NOT NULL, kind TEXT, context TEXT, label TEXT, statement TEXT NOT NULL, rights TEXT,
        archive_id TEXT, work TEXT, book_title TEXT, author TEXT, page TEXT NOT NULL, page_basis TEXT, pdf_page TEXT, tradition TEXT,
        facet TEXT, value TEXT, deg_from INT, deg_to INT, section TEXT)''')
    db.executemany('INSERT INTO placement_reading VALUES (' + ','.join('?' * 19) + ')', uniq)
    db.execute('CREATE INDEX ix_placement_reading_key ON placement_reading(key)')
    db.commit()
    by_type = collections.Counter(r[0].split(':')[0] + (':' + r[0].split(':')[1] if r[0].split(':')[0] in ('technique', 'sect', 'condition') else '') for r in uniq)
    by_book = collections.Counter(r[8][:60] for r in uniq)
    print('placement_reading rows', len(uniq))
    for k, n in sorted(by_type.items()): print('  key', k, n)
    for k, n in by_book.most_common(15): print('  book', n, k)
    for k, n in dropped.items(): print('  dropped', k, n)
    au = collections.Counter(r[6] for r in uniq if r[18] == 'astro_readings')
    for k, n in au.items(): print('  astro_readings rows from', k, n, '(not keyed to a computed placement:', unkeyed[k], ')')
    db.close()
    return uniq

if __name__ == '__main__':
    rdir, core = sys.argv[1], sys.argv[2]
    exf = sys.argv[3] if len(sys.argv) > 3 else os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(rdir.rstrip('/')))), 'excluded.json')
    excl = set(k for k in (json.load(open(exf)) if os.path.exists(exf) else {}) if not k.startswith('_'))
    build(rdir, core, excl)
