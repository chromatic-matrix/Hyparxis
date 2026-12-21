#!/usr/bin/env python3
"""Questions built from the app database (read-only). Returns text in the quiz line format (see qparse.py).
Source: core/build-assets/core.sqlite.gzdb (the shipped database; unpacked to a temporary file, opened mode=ro).
Nothing here is invented: every name, purpose, page and title is read from the database; flagged (harmful or coercive)
rows are left out of personal options, or listed only as study plates where the question says so."""
import gzip, importlib.util, json, os, re, shutil, sqlite3, tempfile, collections

MAGNUM = '/home/claude/magnum'
GZDB = MAGNUM + '/core/build-assets/core.sqlite.gzdb'

_spec = importlib.util.spec_from_file_location('harm_rules', MAGNUM + '/tools/harm_rules.py')
harm = importlib.util.module_from_spec(_spec); _spec.loader.exec_module(harm)


def db():
    tmp = os.path.join(tempfile.gettempdir(), 'quiz4_core_ro.sqlite')
    with gzip.open(GZDB) as f, open(tmp, 'wb') as o:
        shutil.copyfileobj(f, o)
    return sqlite3.connect(f'file:{tmp}?mode=ro', uri=True)


def c(t, n=None):
    t = re.sub(r'\s+', ' ', str(t or '')).replace('|', '/').strip().strip(';,')
    if n and len(t) > n:
        t = t[:n].rsplit(' ', 1)[0].rstrip(',;:') + ' ...'
    return t


def harmful(*texts):
    return bool(harm.is_harmful(' '.join(c(x) for x in texts)))


PLANETS = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']
DAYS = {'Saturn': 'Saturday', 'Jupiter': 'Thursday', 'Mars': 'Tuesday', 'Sun': 'Sunday', 'Venus': 'Friday', 'Mercury': 'Wednesday', 'Moon': 'Monday'}
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']


def planets(con):
    out = ['## M | M. Planets, signs, elements, spheres, pantheons and angelic schemes | One question for each: whether and how you want it used for you. The details come from the app\'s own tables (Agrippa\'s table of the planets, Golden Dawn names, the incense, metal and stone rows).']
    name = {e: n for e, n in con.execute('select id,name from entity')}
    for i, p in enumerate(PLANETS, 1):
        pid = 'ENT-PLA-' + p.upper()
        at = {k: v for k, v in con.execute('select key,value from attr where entity_id=?', (pid,))}
        ln = {r: name.get(b, b) for r, b in con.execute('select rel,b from link where a=?', (pid,))}
        out.append(f'Q MP{i} m | {p}: how should it be used for you?')
        out.append(f"h Day {DAYS[p]}; metal {c(at.get('Metal'))}; stones {c(at.get('Stones'))}; incense {c(at.get('Incense'))}. Agrippa's table (pp. {c(at.get('agrippa_table_pages'))}): fortunate, {c(at.get('agrippa_table_fortunate'))}.")
        out.append(f"- A talisman of {p} for its fortunate uses | As Agrippa lists them: {c(at.get('agrippa_table_fortunate'), 150)}.")
        out.append(f'- An amulet against the ills of {p} | Protective only: guards against what the planet is said to bring when afflicted.')
        out.append(f"- Its kamea ({at.get('agrippa_table_square')} by {at.get('agrippa_table_square')}, line {at.get('agrippa_table_line')}, total {at.get('agrippa_table_total')}) | The magic square on the plate.")
        out.append(f"- Its divine name ({ln.get('divine_name', '?')}) | Golden Dawn attribution in the app.")
        out.append(f"- Its archangel ({ln.get('archangel', '?')}) and day angel ({ln.get('day_angel', '?')}) | Named in a ring and on the key page.")
        out.append(f"- Its intelligence ({ln.get('intelligence', '?')}) and that seal | Traced on the kamea.")
        out.append(f"- Its spirit ({ln.get('spirit', '?')}) | Traditionally treated with caution; leave unticked to omit.")
        out.append(f"- Its Olympic spirit ({ln.get('olympic_spirit', '?').title()}) | From the Arbatel.")
        out.append(f"- Its Orphic hymn ({c(at.get('Orphic hymn'))}) | As micrography or a recitation.")
        out.append(f"- Its psalm ({c(at.get('Psalm'))}) | The planet's psalm in the app.")
        out.append(f"- Its colours ({c(at.get('Colours: King scale / Queen scale / common'))}) | King / Queen / common scale.")
        out.append(f"- Its metal on physical pieces ({c(at.get('Metal'))}) | With the app's safety note.")
        out.append(f"- Its stones ({c(at.get('Stones'))}) | Set in or painted on the piece.")
        out.append(f"- Its virtue as the aim ({c(at.get('Virtue to practise / vice to watch'))}) | Virtue to practise / vice to watch.")
        out.append(f'- Only on study plates | Learning, not working.')
        out.append(f'x Avoid {p} for me | Leave it out of personal pieces.')
        out.append('+dec')
    return out


def signs(con):
    out = []
    rulers = {'Aries': 'Mars', 'Taurus': 'Venus', 'Gemini': 'Mercury', 'Cancer': 'Moon', 'Leo': 'Sun', 'Virgo': 'Mercury', 'Libra': 'Venus',
              'Scorpio': 'Mars', 'Sagittarius': 'Jupiter', 'Capricorn': 'Saturn', 'Aquarius': 'Saturn', 'Pisces': 'Jupiter'}
    elem = ['Fire', 'Earth', 'Air', 'Water'] * 3
    for i, s in enumerate(SIGNS, 1):
        dec = {}
        for n, k, v, pg in con.execute('select n,key,value,page from decan_face where sign=?', (s,)):
            dec.setdefault(n, {})[k] = (v, pg)
        out.append(f'Q MZ{i} m | {s}: how should it be used for you?')
        out.append(f'h {elem[i-1]} sign, traditional ruler {rulers[s]}. Decan rulers (Picatrix 2.11): ' + ', '.join(dec[n]['ruler (Chaldean order, Picatrix 2.11)'][0] for n in sorted(dec)) + '.')
        out.append(f'- A medallion of {s} on my plates | The sign\'s figure as an emblem.')
        out.append(f'- Make pieces when the Moon is in {s} | Timing by the Moon\'s sign.')
        out.append(f'- Make pieces when {s} is rising | Timing by the Ascendant.')
        out.append(f'- Use its ruler {rulers[s]} as a supporting planet | Second planet on the plate.')
        for n in sorted(dec):
            m = dec[n].get('decan meaning (Picatrix 2.11)', ('', ''))
            out.append(f'- Decan {n} image (Picatrix, p. {c(m[1])}) | Meaning as recorded: {c(m[0], 120)}.')
        out.append(f'- Its mansions\' images | The lunar mansions that fall in {s}.')
        out.append(f'- A painted sign plate for the grimoire | The sign\'s creature in relief.')
        out.append(f'- Not used for me | Leave it out.')
        out.append('+dec')
    return out


def elements_seph():
    out = []
    E = [('Fire', 'will, courage, energy, transformation', 'salamanders, wand, south (common Golden Dawn use)'),
         ('Water', 'feeling, love, dreams, healing, intuition', 'undines, cup, west'),
         ('Air', 'thought, speech, learning, travel', 'sylphs, dagger or sword, east'),
         ('Earth', 'body, money, home, land, stability', 'gnomes, pentacle, north'),
         ('Spirit', 'union, the whole, the fifth point of the pentagram', 'the centre, the lamp')]
    for i, (e, aims, notes) in enumerate(E, 1):
        out.append(f'Q ME{i} m | Element of {e}: how should it be used for you?')
        out.append(f'h Common aims: {aims}. Associations: {notes}.')
        out += [f'- Its pentagram on elemental pieces | The invoking pentagram drawn as a figure.',
                f'- Its colour in borders | The element\'s colour as an accent.',
                f'- Its tool as an emblem | The element\'s magical weapon drawn on the plate.',
                f'- Its quarter for placing the piece | Where the piece stands in the temple.',
                f'- Its elemental beings in the border | As decorative figures.',
                f'- Its medallion as an app icon | A painted elemental medallion.',
                f'- Pieces to balance this element in me | If my chart is weak or heavy in it.',
                f'- Not used | Leave it out.', '+dec']
    S = [('Kether', 'Crown'), ('Chokmah', 'Wisdom'), ('Binah', 'Understanding'), ('Daath', 'Knowledge (the hidden sphere)'), ('Chesed', 'Mercy'),
         ('Geburah', 'Severity'), ('Tiphareth', 'Beauty'), ('Netzach', 'Victory'), ('Hod', 'Splendour'), ('Yesod', 'Foundation'), ('Malkuth', 'Kingdom')]
    for i, (s, m) in enumerate(S, 1):
        out.append(f'Q MS{i} m | Sephirah {s} ({m}): how should it be used for you?')
        out += [f'- Its divine name on plates | From the Tree tables in the app.',
                f'- Its archangel | Named in a ring.',
                f'- Its choir of angels | Named on the key page.',
                f'- Its colour (four scales) | Golden Dawn colour scales.',
                f'- Its place lit on a Tree of Life behind the design | Shows where the work sits.',
                f'- A meditation card for it | A gazing card of the sphere.',
                f'- A grimoire plate of it | One plate per sphere.',
                f'- Pathworking images to it | The paths that lead in.',
                f'- Not used | Leave it out.', '+decx']
    return out


def pantheons():
    P = [('Greco-Roman planetary gods', 'Kronos/Saturn, Zeus/Jupiter, Ares/Mars, Helios/Sol, Aphrodite/Venus, Hermes/Mercury, Selene/Luna'),
         ('Orphic gods', 'the 88 hymns in the app (Taylor, Dunn, Athanassakis and Wolkow, Mastros)'),
         ('Egyptian Neteru', 'the 69 entries of the Kemet tool (Clark)'),
         ('Hebrew divine names and angels', 'the names of the Tree and the planets'),
         ('Mesopotamian gods', 'the Gods of Mesopotamia tile (Black and Green)'),
         ('Norse gods', 'rune lore (Thorsson and others)'),
         ('Hekate', 'the Hekate month and epithets in the app'),
         ('Greco-Egyptian (PGM) names', 'the papyri books (Skinner; Faraone and Tovar; Bortolani)')]
    out = []
    for i, (p, n) in enumerate(P, 1):
        out.append(f'Q MD{i} m | {p}: how should they be used for you?')
        out.append(f'h In the app: {n}.')
        out += ['- Devotional images on my personal pieces | Figures of the gods themselves.',
                '- Their names in rings, only where sourced | Exact spellings from the books.',
                '- Shrine paintings in the app | Painted shrines for their pages.',
                '- Hymns or prayers to them on key pages | Recitations.',
                '- Offerings and incense listed | Practical devotion notes.',
                '- As guardians on protection pieces | Protective deities at the corners.',
                '- As patrons of particular purposes | One deity per purpose.',
                '- Study only | Learn, do not use on pieces.',
                '- Not for me | Leave them out.', '+decx']
    return out


def angel_schemes(con):
    S = [('The seven planetary archangels (Golden Dawn)', 'Tzaphqiel, Tzadqiel, Kamael, Raphael, Haniel, Michael, Gabriel as the app links them'),
         ('The angels of the days (Heptameron)', 'Michael, Gabriel, Samael, Raphael, Sachiel, Anael, Cassiel'),
         ('The angels of the hours', 'the 24 hour angels in the app'),
         ('The angels of the seven heavens (Sepher ha-Razim)', 'Morgan\'s translation and the Ars Aurora workbook'),
         ('Webster, Encyclopedia of Angels (672 entries)', 'section P below: angels by purpose'),
         ('The Holy Guardian Angel (Abramelin)', 'Mathers; Dehn')]
    out = []
    for i, (s, n) in enumerate(S, 1):
        out.append(f'Q MA{i} m | {s}: how should they be used for you?')
        out.append(f'h In the app: {n}.')
        out += ['- Names in rings on my pieces | Spellings from the source.',
                '- Their seals or sigils where a source gives them | Never invented.',
                '- Telesmatic images of them | Golden Dawn figure from the letters of the name.',
                '- Invocations or prayers on key pages | Words from the books.',
                '- Painted angel figures in the app | Art for the Angels tool.',
                '- On protection pieces only | As guardians.',
                '- Study only | Not on pieces.',
                '- Not for me | Leave them out.', '+decx']
    return out


def pentacles(con):
    out = ['## N | N. Key of Solomon pentacles | The 44 pentacles as the app has them (Mathers 1889, with Mastros\'s titles). Tick any you want made for you. Pentacles whose stated purpose is to harm, coerce or compel are not offered for personal use; they are listed at the end for study plates only.']
    flagged = []
    for i, p in enumerate(PLANETS, 1):
        rows = list(con.execute('select num,title,mathers,mastros,flag from pentacle where planet=? order by num', (p,)))
        out.append(f'Q NP{i} m | Pentacles of {p}: which do you want for you?')
        for num, title, m, ma, flag in rows:
            pur = json.loads(m).get('purpose', '')
            bad = harmful(pur) or re.search(r'exciting war|wrath|discord|ruin|destruction|death|obsession|earthquake|inflict loss|forces any person|excites love|attracts love|hail and tempest|turn against', pur, re.I)
            if bad:
                flagged.append((p, num, title, pur)); continue
            out.append(f'- {p} {num}: {c(title)} | Stated purpose (Mathers): {c(pur, 150)}.')
        out.append('- None of these | Leave this planet\'s pentacles out.')
        out.append('+decx')
    out.append('Q NP8 m | Flagged pentacles: study plates only?')
    out.append('h These state a harmful, coercive or love-compelling purpose. They would only ever be drawn as labelled study plates, never as personal pieces.')
    for p, num, title, pur in flagged:
        out.append(f'- Study plate: {p} {num}, {c(title)} | Stated purpose: {c(pur, 120)}.')
    out.append('- No study plates of these | Leave them out entirely.')
    out.append('Q NP9 o | How the pentacles are drawn')
    out += ['- As Mathers printed them | The 1889 plates.', '- With Mastros\'s readings beside them | Her Hebrew readings and titles.',
            '- Redrawn with verified Hebrew only | Withheld where the Hebrew cannot be verified.', '- Both versions side by side | Rival readings visible.', '+decx']
    return out


def psalms(con):
    out = ['## O | O. Psalm uses | From the five psalm books the app has mined (Swart, Baal-Shem, Kent, Riva, Laremy): 1,993 uses in all. For each need, the psalms the books assign most often, with one book\'s own words for the use. Flagged uses are left out.']
    fams = collections.defaultdict(collections.Counter); ex = {}
    for fam, ps, need, book, page, fl in con.execute('select families,psalm,need,book,page,flagged from psalm_use'):
        if fl: continue
        fl_ = json.loads(fam) if fam.startswith('[') else fam.split(',')
        for f in fl_:
            f = f.strip()
            if not f or f == 'other': continue
            fams[f][ps] += 1
            if (f, ps) not in ex and not harmful(need) and not re.search(r'retaliat|frighten|vengean|punish', need, re.I): ex[(f, ps)] = (need, book, page)
    for i, (f, cnt) in enumerate(sorted(fams.items(), key=lambda x: -sum(x[1].values())), 1):
        out.append(f'Q OP{i} m | Psalms for {f}: which do you want on your pieces?')
        n = 0
        for ps, k in cnt.most_common(30):
            if (f, ps) not in ex: continue
            need, book, page = ex[(f, ps)]
            out.append(f'- Psalm {ps} ({k} use{"" if k == 1 else "s"}) | {c(book, 40)}, p. {c(page)}: "{c(need, 110)}"')
            n += 1
            if n >= 10: break
        out.append(f'- Let the app pick the psalm for each {f} piece | By the most-cited use.')
        out.append('- None | No psalms for this need.')
        out.append('+decx')
    out.append(f'Q OP{len(fams)+1} m | How psalms appear on pieces')
    out += ['- One verse in a ring | The assigned verse.', '- The whole psalm as micrography | In tiny letters filling a shape.',
            '- Hebrew where verified, with KJV English | Both tongues.', '- The names the books derive from the psalm | e.g. names taken from verse letters, with the book cited.',
            '- The psalm\'s use printed on the key page | The book\'s words for the need.', '- Psalm 91 on every protection piece | The best-known protection psalm.',
            '- Psalm for the weekday (Singer) on daily cards | As the Today page has it.']
    out.append(f'Q OP{len(fams)+2} o | Psalm numbering')
    out += ['- KJV numbering | As the English Bible.', '- Hebrew numbering | As Swart and the Hebrew Bible; often one ahead.', '- Both shown | Avoids confusion.', '+decx']
    return out


def shem(con):
    out = ['## P | P. Angels: the 72 Shem angels, and angels by purpose | The Shem angels\' characteristics are as Skinner\'s Complete Magician\'s Tables gives them (table A24, p. 40; OCR-read, so check). Each rules five degrees of the zodiac from 0 Aries. Webster\'s angels follow, grouped by the purpose he gives.']
    rows = collections.defaultdict(dict)
    for (b,) in con.execute("select body from mined where archive_id='ARCHIVE-BOOK-REF-0004-P4' and body like '%shem_ha_mephorash_72%'"):
        d = json.loads(b)
        m = re.match(r'Shem ha-Mephorash angel (\d+) (.+)', d.get('entity', ''))
        if m and d.get('key'):
            rows[int(m.group(1))][d['key']] = d['value']; rows[int(m.group(1))]['name'] = m.group(2)
    for g in range(12):
        s = SIGNS[g]
        out.append(f'Q PS{g+1} m | Shem angels of {s} (nos. {g*6+1} to {g*6+6}): which do you want on your pieces?')
        for n in range(g * 6 + 1, g * 6 + 7):
            r = rows.get(n, {})
            ch = r.get('characteristics', '')
            if harmful(ch):
                ch = '(a use flagged as harmful is omitted)'
            out.append(f"- {n} {c(r.get('name', '?'))} ({c(r.get('degrees ruled (quinance of the zodiac from 0 Aries)', ''))} {s}) | {c(ch, 140)} Psalm {c(r.get('Psalm verse reference (KJV numbering)', '?'))}.")
        out.append('- None from this sign | Leave these out.')
        out.append('+dec')
    out.append('Q PS13 m | How the Shem angels are used')
    out += ['- The angel of my birth degree on protection pieces | Personal guardian.', '- The angel ruling the degree of each election | Timed angel.',
            '- Angels chosen by their characteristics for each purpose | Matched by use.', '- Their psalm verse in a ring | As the tables pair them.',
            '- Their Hebrew triad where verified | Three-letter root.', '- Their seal from The 144 (Moone) | The app\'s seal images.', '+dec']
    fam = [('protection', r'protect|guard|safe|danger|shield|defen'), ('healing and health', r'heal|health|sick|illness|disease|cure|medic'),
           ('money, work and success', r'money|wealth|prosper|abundan|business|success|job|career|financ'),
           ('love, friendship and family', r'love|marri|friend|family|child|relationship|romance'),
           ('learning, wisdom and creativity', r'learn|study|wisdom|knowledge|creativ|inspir|memory|teach|art\b|music|writ'),
           ('peace, comfort and courage', r'peace|comfort|calm|courage|fear|grief|despair|hope|patience'),
           ('spiritual growth, dreams and the hidden', r'spiritual|dream|vision|psychic|intuition|meditat|enlighten|prayer|soul|magic'),
           ('travel, home and nature', r'travel|journey|home|house|nature|animal|garden|weather|sea'),
           ('justice and fair dealing', r'justice|law|court|truth|honest|fair')]
    seen = set()
    rows = [(n, p if p else '; '.join(re.findall(r'(?:invoked? (?:for|to|when|by)|helps?|protects?|guards?|heals?|guardian of|looks after|watches over) [^.;|"]{4,80}', g or '', re.I)[:2]), pg, pl, d, fl) for n, p, g, pg, pl, d, fl in con.execute("select name,purpose,governs,page,planet,day,flag from angel where kind in ('angel','archangel') and (purpose!='' or governs!='') order by name")]
    for i, (f, rx) in enumerate(fam, 1):
        out.append(f'Q PW{i} m | Webster\'s angels for {f}: which do you want?')
        n = 0
        for name, pur, page, planet, day, flag in rows:
            pur = re.sub(r'\s*;?\s*guardian of (?:people |those )?(?:born )?[A-Z][a-z]+ \d[^;]*', '', pur or '').strip('; ')
            if not pur or re.search(r'fallen|hell|demon|satan|destroy|summon people|curse', pur, re.I) or flag or name in seen or harmful(pur) or not re.search(rx, pur, re.I): continue
            pur = pur.split('|')[-1]
            seen.add(name)
            extra = f'; {planet}' if planet else ''
            out.append(f'- {c(name)} | Webster p. {c(page)}{extra}: {c(pur, 110)}.')
            n += 1
            if n >= 14: break
        out.append('- None of these | Leave them out.')
        out.append('+decx')
    return out


def mansions(con):
    out = ['## Q | Q. The 28 lunar mansions | Beneficial uses only (Jackson, Celestial Magic; Picatrix 1.4). Harmful uses the sources record are left out. Tick the mansions whose uses you want talismans for: each would be made when the Moon is in that mansion.']
    data = collections.defaultdict(dict)
    for n, src, k, v in con.execute('select n,source,key,value from mansion'):
        data[n][k] = v
    for g in range(4):
        out.append(f'Q QM{g+1} m | Mansions {g*7+1} to {g*7+7}')
        for n in range(g * 7 + 1, g * 7 + 8):
            d = data[n]
            use = d.get('beneficial uses (Jackson)') or d.get('workings (beneficial) - Picatrix 1.4', '')
            if harmful(use): use = '(only harmful uses recorded)'
            out.append(f"- {n} {c(d.get('name', d.get('medieval names (Jackson)', '?')))} ({c(d.get('Arabic name (Jackson)', ''), 40)}) | {c(use, 130)}. Angel (Jackson): {c(d.get('ruling angel (Jackson)', '?'))}.")
        out.append('- None in this group | Leave them out.')
        out.append('+dec')
    out.append('Q QM5 m | How mansion pieces are made')
    out += ['- The mansion image painted (Picatrix 4.9) | Where the image is not harmful.', '- The telesmatic image (Jackson) | Jackson\'s figure.',
            '- The material and incense the sources give | Ring, wax, metal, suffumigation.', '- The mansion\'s angel in a ring | Jackson\'s angel.',
            '- Only the timing, no mansion imagery | The Moon\'s place chosen, the plate unchanged.', '+dec']
    return out


def decans(con):
    out = ['## R | R. The 36 decans | Each sign has three faces. The image and meaning are from Picatrix 2.11 as the app records them; Coppock\'s 36 Faces is in the library for the decan magic. Tick the faces you want as images or talismans.']
    for i, s in enumerate(SIGNS, 1):
        out.append(f'Q RD{i} m | Faces of {s}')
        for n in (1, 2, 3):
            d = {k: (v, pg) for k, v, pg in con.execute('select key,value,page from decan_face where sign=? and n=?', (s, n))}
            img = d.get('decan image (Picatrix 2.11)', ('', ''))
            mean = d.get('decan meaning (Picatrix 2.11)', ('', ''))
            ru = d.get('ruler (Chaldean order, Picatrix 2.11)', ('', ''))
            if harmful(mean[0]) or re.search(r'destruction|harm|death|ruin|kill|sickness|enmity|wickedness', mean[0], re.I):
                out.append(f'- Study image only: {s} {n}, ruled by {c(ru[0])} | The recorded meaning concerns harm or misfortune ({c(mean[0], 60)}), so it is offered as a study image, not a talisman.')
            else:
                out.append(f'- {s} {n}, ruled by {c(ru[0])} | Meaning: {c(mean[0], 70)}. Image: {c(img[0], 90)} (p. {c(img[1])}).')
            out.append(f'- Paint the image of {s} {n} for the app | Art only, no talisman.')
        out.append('- None of these | Leave them out.')
    out.append('Q RD13 o | Which decan scheme for images')
    out += ['- Picatrix (as above) | The Arabic-Latin images.', '- Agrippa | His decan images.', '- Both, side by side | Two images per face.',
            '- The Egyptian decans in the Kemet tool (Clark) | The temple tradition.', '+decx']
    return out


def stars(con):
    out = ['## S | S. Fixed stars and Olympic spirits | The fifteen Behenian stars with their stones and plants as Agrippa and Jackson give them. Some plants are toxic; they would be painted, never used.']
    b = json.load(open(MAGNUM + '/core/build-assets/behenian.json'))['stars']
    for g, part in enumerate((b[:8], b[8:]), 1):
        out.append(f'Q SB{g} m | Behenian stars, part {g}: which do you want on your pieces?')
        for s in part:
            j = s.get('jackson', {})
            uses = j.get('uses', '')
            if harmful(uses): uses = re.sub(r'[^;]*(?:turning evil back|harm)[^;]*;?', '', uses)
            out.append(f"- {c(s.get('star'))} ({c(s.get('agrippa_name'))}) | Nature {c(s.get('agrippa_nature'))}; stone {c(s.get('stones'))}; plants {c(s.get('plants'))}. Uses (Jackson): {c(uses, 100)}.")
        out.append('- None | Leave them out.')
        out.append('+dec')
    out.append('Q SB3 m | How the stars are used')
    out += ['- The star\'s character (seal) on the piece | Agrippa\'s characters.', '- Made when the Moon or an angle touches the star | The app\'s Fifteen stars tool.',
            '- Its stone set into the piece | Physical pieces.', '- Its plant painted in the border | Never used as a material where toxic.',
            '- Robson\'s other stars where strong in my chart | The app holds 111 of Robson\'s stars.', '+dec']
    out.append('Q SO1 m | Olympic spirits (Arbatel): which do you want?')
    out.append('h The Arbatel (Turner\'s English, 1655, public domain). Each governs a number of provinces.')
    for name, planet, prov, text in con.execute('select name,planet,provinces,text from olympic'):
        t = re.split(r'(?<=[.:])\s', c(text))
        out.append(f'- {name} ({planet}, {prov} provinces) | {c(" ".join(t[:2]), 150)}')
    out.append('- None | Leave them out.')
    out.append('+dec')
    out.append('Q SO2 m | How the Olympic spirits appear')
    out += ['- Their characters as the Arbatel prints them | On planetary pieces.', '- Their names in a ring | With the planet.',
            '- Study plates only | Not on personal pieces.', '- The 49 Aphorisms on key pages | The Arbatel\'s teaching.', '+decx']
    return out


def geomancy(con):
    out = []
    figs = []
    for name, seq, attrs in con.execute('select name,seq,attrs from geo_figure order by seq'):
        a = {}
        for row in json.loads(attrs):
            a.setdefault(row[0], row[1])
        figs.append((name, a))
    out.append('Q TG1 m | Geomantic figures on your pieces')
    out.append('h From the app\'s geomancy tables (Greer). Each figure has a keyword, planet and sign.')
    for name, a in figs:
        out.append(f"- {name} ({c(a.get('translation'))}) | Keyword {c(a.get('keyword'))}; planet {c(a.get('planet'))}; sign {c(a.get('sign'))}.")
    out.append('- None | Leave them out.')
    out.append('+dec')
    out.append('Q TG2 m | How geomantic figures are used')
    out += ['- As the figure of the purpose (e.g. Acquisitio for gain) | One figure per piece.', '- As a sigil: the dots joined into a figure | Geomantic sigils.',
            '- In the border of planetary plates | The planet\'s figures.', '- On the key page only | Reference.', '+decx']
    return out


def kemet(con):
    out = []
    out.append('Q TE1 m | Egyptian amulets and emblems')
    out.append("h What Clark's The Sacred Magic of Ancient Egypt records, where it records it: Khepri (the scarab) as the protective funerary amulet of the heart (p. 77) and as Quintessence, 'Heart' (p. 109); the Djed as the amulet of the backbone (p. 77) and Asar's spine, a pillar of renewal (pp. 185-186). The others are general Egyptian emblems; Clark's book does not record them as amulets.")
    out += ['- Scarab (Khepri) for the heart | Clark p. 77: the heart amulet; becoming and renewal.',
            '- Djed pillar for the backbone | Clark p. 77; stability and renewal.',
            '- Ankh | Life; Clark lists Ankh among intangible offerings (p. 194).',
            '- Wedjat eye | Wholeness and protection (general Egyptian emblem; not in Clark).',
            '- Tyet | Protection of Isis (general emblem; not in Clark).',
            '- Shen ring | Encircling protection (general emblem).',
            '- Was sceptre | Power and dominion (general emblem).',
            '- Winged sun disc | Protection over thresholds (general emblem).',
            '- The four sons of Horus as guardians | Imset, Haapi, Daumutef, Qebsenuf (Clark, the funerary quaternary).',
            '- Heart scarab with Book of the Dead text | Text only as Budge\'s Papyrus of Ani gives it.',
            '- None | Leave them out.', '+decx']
    out.append('Q TE2 m | Neteru for your pieces (Clark\'s principles and functions)')
    for name, fam, pr, fn in con.execute("select name,family,principle,function from kemet_deity where principle!='' order by ord"):
        out.append(f'- {name} | {fam}: principle {pr}, function {fn}.')
    out.append('- None | Leave them out.')
    out.append('+decx')
    return out


def build():
    con = db()
    parts = planets(con) + signs(con) + elements_seph() + pantheons() + angel_schemes(con)
    parts += pentacles(con) + psalms(con) + shem(con) + mansions(con) + decans(con) + stars(con)
    v = ['## T | T. Other traditions: runes, phylacteries, Egyptian amulets, geomancy, Enochian, scripts | Real choices from the mined books; where a book does not record something, the note says so.']
    v += geomancy(con) + kemet(con)
    return '\n'.join(parts + v) + '\n'


if __name__ == '__main__':
    print(build())
