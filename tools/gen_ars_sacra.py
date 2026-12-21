"""ARS SACRA lab data (the owner's own research lab, handoff of 20 Dec 2026) -> slim as_* tables in core.sqlite.

Follows proj/ARS_SACRA_DATA_FORENSICS_2026-12-21.md and its "must NOT be imported" list:
  as_motif     motifs, minus the lab's seed placeholders ("ontology example instance"), its product profiles and its own generated designs;
               stubs are kept but marked (stub = 1: description owed) with the lab's own witness stage (cleared / still_owed / not_assessed)
  as_edge      curated attribute edges only: no keyword-mention edges, no witness/harvest/plate/blazon bookkeeping, no null-subject rows,
               no exact duplicates, no mechanical angel-suffix names; the owner's personal rune-element edges are kept only under
               scheme "owner's personal scheme". Predicates normalised (one spelling each), the original kept in predicate_original
  as_conflict  the lab's conflict groups, one row per rival value with its scheme and source; trivial_difference = 1 when the rivals
               differ only by case, spacing or punctuation
  as_decan     36 decans x rival streams (Picatrix II.11, Agrippa II.37, Liber Hermetis, Chaldean faces, triplicity/drekkana), one row per
               stream, never merged
  as_tree      10 sephiroth and 22 paths: names, letter, trump, astrological attribution, the four colour scales as NAMES as the data gives
               them; hex_lab (the lab's rendering, never from the source) stays empty where the data has none
  as_triad     the 72 triads of Exodus 14:19-21, consonants only (the lab's mechanical angel names are not imported)
  as_style     palette, gold ramp and planetary field tokens from style_bible.json
  as_meta      what was kept and dropped, and why
Not imported: kamea squares and the sigil-trace rule, images, museum image URLs, idea/business registers, witness/harvest registers.
Personal names that appear in a few of the lab's source strings are replaced by "owner".

Usage: python3 -I tools/gen_ars_sacra.py DATA_DIR CORE_SQLITE
"""
import collections, hashlib, json, os, re, sqlite3, sys

SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
ROMAN = {'I': 1, 'II': 2, 'III': 3}
PERSONAL = "owner's personal scheme"

# one spelling per predicate (forensics 8.3); anything else is lower-cased with spaces and hyphens as underscores
PRED = {}
for norm, alts in {
    'colour': ['colour', 'colours', 'color', 'colors', 'associated_colors', 'associated_colours'],
    'stone': ['stone', 'stones'],
    'plant': ['plant', 'plants', 'plants_herbs', 'herbs', 'herb', 'associated_plants'],
    'element': ['element', 'elements', 'associated_elements'],
    'planet': ['planet', 'planetary_attribution', 'associated_celestial'],
    'animal': ['animal', 'animals', 'associated_animals'],
    'deity': ['deity', 'deities'],
    'perfume': ['perfume', 'perfume_incense', 'perfume_label'],
    'colour_scale_king': ['colour_scale_king', 'color_king_scale', 'colour_king_scale'],
    'colour_scale_queen': ['colour_scale_queen', 'color_queen_scale', 'colour_queen_scale'],
    'tarot_trump': ['tarot_trump', 'tarot'],
}.items():
    for a in alts: PRED[a] = norm

META_PRED = re.compile(r'witness|harvest|plate|blazon')
META_EXACT = {'seal_present_in_source', 'term_frequency_in_corpus', 'product_category'}
MECHANICAL = re.compile(r'angel_mechanical|mechanical suffix|spelling mechanical', re.I)
SYMB_STUB = re.compile(r'^\s*(see correspondence edges|not extracted|keyword associations only)', re.I)
VIS_STUB = re.compile(r'not extracted|witness required|^colour: ; appearance: ', re.I)

# Personal names are matched by hash, so the names themselves are never written into this repository.
_PRIVATE = {'e9e326d5f3b4741f', 'a09c83e7690674bb', '502913bfdd49eab5'}
_DRIVE = re.compile(r'\b1[A-Za-z0-9_-]{32}\b')
_MAIL = re.compile(r'[\w.+-]+@[\w-]+\.[\w.]+')

def scrub(t):
    if t is None: return ''
    t = str(t)
    t = _MAIL.sub('[address removed]', _DRIVE.sub('[id removed]', t))
    return re.sub(r"[A-Za-z]+(?:'s)?", lambda m: 'owner' + ("'s" if m.group(0).endswith("'s") else '')
                  if hashlib.sha256(re.sub(r"'s$", '', m.group(0)).lower().encode()).hexdigest()[:16] in _PRIVATE else m.group(0), t)

def norm_pred(p):
    p = re.sub(r'[\s-]+', '_', str(p).strip().lower())
    return PRED.get(p, p)

def fold(v):
    """For trivial-difference tests: case, punctuation and spaces ignored; words in parentheses still count ("Mars" vs "Mars (benevolent)" differ)."""
    return re.sub(r'[^0-9a-z\u0590-\u05ff]+', '', str(v).lower())

def search_term(label):
    """The word to look for in the app's books: 'Binah (sephirah 3)' -> 'Binah'; 'Path 11 — Aleph' -> 'Aleph'."""
    t = re.sub(r'\s*\([^)]*\)', '', label).strip()
    if ' — ' in t: t = t.split(' — ')[-1].strip()
    return t if len(t) >= 3 else ''

class Broken(Exception): pass

def load(d, name):
    p = os.path.join(d, name)
    if not os.path.exists(p): raise Broken(f'missing {p}')
    return json.load(open(p, encoding='utf-8'))

def build(data_dir, core):
    motifs = load(data_dir, 'motif_dataset_v4.json')['records']
    edges = load(data_dir, 'correspondence_edges_v4.json')['records']
    verif = load(data_dir, 'verification_records4.json')
    triads = load(data_dir, 'triads72.json')
    style = load(data_dir, 'style_bible.json')
    drop = {t: collections.Counter() for t in ('as_motif', 'as_edge', 'as_conflict', 'as_decan', 'as_tree', 'as_triad', 'as_style')}

    # ---- motifs
    all_ids = {m['id'] for m in motifs}
    if len(all_ids) != len(motifs): raise Broken('duplicate motif ids')
    keep_m = {}
    for m in motifs:
        trad = m.get('tradition') or ''
        if 'ontology example instance' in trad.lower(): drop['as_motif']['seed placeholder (ontology example)'] += 1; continue
        if trad.startswith('ARS SACRA product profile'): drop['as_motif']['lab product profile (business)'] += 1; continue
        if trad.startswith('Ars Sacra generated design'): drop['as_motif']["lab's own generated design"] += 1; continue
        sym = scrub(m.get('symbolism')).strip(); vis = scrub(m.get('visual_description')).strip()
        parts = [x for x in (sym if sym and not SYMB_STUB.search(sym) and 'not extracted' not in sym.lower() else '',
                             vis if vis and not VIS_STUB.search(vis) else '') if x]
        if len(parts) == 2 and parts[1] == parts[0]: parts = parts[:1]
        wa = m.get('witness_assessment_wave5') or {}
        stage = wa.get('status') or ('still_owed' if 'witness required' in vis.lower() else 'not_assessed')
        keep_m[m['id']] = dict(id=m['id'], label=scrub(m['label']), class_=m.get('class') or '', tradition=scrub(trad), description='\n\n'.join(parts),
            stub=0 if parts else 1, stage=stage, evidence_grade=m.get('evidence_grade') or '', epistemic_tag=m.get('epistemic_tag') or '',
            rights=(m.get('rights') or {}).get('status') or '', provenance=scrub('; '.join(m.get('provenance_sources') or []))[:300],
            lab_conflict_note=scrub('; '.join(m.get('conflicts') or []))[:600])

    # ---- edges
    kept_e, seen = [], set()
    for e in edges:
        s = e.get('subject')
        if not s: drop['as_edge']['no subject (witness/harvest rows, claims about the dataset)'] += 1; continue
        if s not in all_ids: raise Broken(f"edge {e.get('id')} points to missing motif {s}")
        p = e.get('predicate') or ''; notes = e.get('notes') or ''
        if p == 'domain_keyword' or 'not a curated correspondence' in notes.lower(): drop['as_edge']['keyword mention, not curated'] += 1; continue
        if META_PRED.search(p) or p in META_EXACT: drop['as_edge']['witness/harvest/plate/blazon bookkeeping'] += 1; continue
        if MECHANICAL.search(notes) or MECHANICAL.search(str(e.get('object') or '')): drop['as_edge']['mechanical angel-suffix name'] += 1; continue
        if s not in keep_m: drop['as_edge']['subject motif not imported'] += 1; continue
        obj = scrub(e.get('object')).strip()
        if not obj: drop['as_edge']['empty value'] += 1; continue
        pn = norm_pred(p); scheme = scrub(e.get('scheme')).strip()
        personal = str(e.get('evidence_grade') or '').startswith('F_')
        key = (s, pn, obj.lower(), (PERSONAL if personal else scheme).lower())
        if key in seen: drop['as_edge']['duplicate'] += 1; continue
        seen.add(key)
        kept_e.append(dict(id=e['id'], subject=s, subject_label=keep_m[s]['label'], predicate=pn, predicate_original=p, object=obj,
            scheme=PERSONAL if personal else scheme, scheme_original=scheme, source=scrub(e.get('source'))[:400], epistemic_tag=e.get('epistemic_tag') or '',
            evidence_grade=e.get('evidence_grade') or '', conflict_group=e.get('conflict_group') or '', notes=scrub(notes)[:400], personal=personal))
    ids = [e['id'] for e in kept_e]
    if len(set(ids)) != len(ids): raise Broken('duplicate edge ids')
    n_personal = sum(1 for e in kept_e if e['personal'])
    for m in keep_m.values(): m['n_edges'] = 0
    for e in kept_e: keep_m[e['subject']]['n_edges'] += 1

    # ---- conflicts (from kept edges only; a group needs two rival rows)
    groups = collections.defaultdict(list)
    for e in kept_e:
        if e['conflict_group']: groups[e['conflict_group']].append(e)
    all_groups = {e.get('conflict_group') for e in edges if e.get('conflict_group')}
    conf_rows = []
    for g, es in sorted(groups.items()):
        if len(es) < 2: drop['as_conflict']['fewer than two rivals left after filtering'] += 1; continue
        subj = {x['subject'] for x in es}
        if len(subj) != 1: raise Broken(f'conflict group {g} spans {len(subj)} subjects')
        trivial = 1 if len({fold(x['object']) for x in es}) == 1 else 0
        for x in es: conf_rows.append((g, x['subject'], x['subject_label'], x['predicate'], x['object'], x['scheme'], x['source'], x['id'], trivial))
    drop['as_conflict']['group with no kept edges (about the dataset itself, or bookkeeping)'] += len(all_groups - set(groups))

    # ---- decans
    by_label = {m['label']: m for m in keep_m.values()}
    face = collections.defaultdict(list)
    for e in kept_e:
        mm = re.fullmatch(r'Decan (\w+) ([123])', e['subject_label'])
        if mm and e['predicate'] == 'face_ruler': face[(mm.group(1), int(mm.group(2)))].append(e)
    dec_rows = []; chaldean_disagree = 0
    recs = [r for r in verif.get('records', []) if re.match(r'Decan \d+ \w+ I{1,3} collation', r.get('item', ''))]
    for r in recs:
        mm = re.match(r'Decan (\d+) (\w+) (I{1,3}) ', r['item']); idx, sign, no = int(mm.group(1)), mm.group(2), ROMAN[mm.group(3)]
        if sign not in SIGNS or idx != SIGNS.index(sign) * 3 + no: raise Broken(f'decan record out of order: {r["item"]}')
        n = scrub(r.get('notes'))
        def grab(rx):
            x = re.search(rx, n, re.S)
            if not x: raise Broken(f'decan {idx}: cannot read {rx!r}')
            return x.group(1).strip()
        pic = grab(r'Picatrix: (.*?)\. Agrippa: '); agr = grab(r'Agrippa: (.*?)\. Liber Hermetis figure: ')
        lh_early = grab(r'Liber Hermetis figure: (.*?)\. Images diverge'); lh_name = grab(r'LH name (\S+?) \(')
        x = re.search(r'WAVE4 LH figure: (.*)$', n, re.S); lh = x.group(1).strip() if x else lh_early
        chal = grab(r'Chaldean ruler (\w+)')
        srcs = [scrub(s) for s in r.get('sources') or []]
        def src(prefix): return '; '.join(s for s in srcs if s.startswith(prefix))
        o = 0
        for fe in face.get((sign, no), []):
            o += 1; dec_rows.append((idx, sign, no, fe['scheme'], fe['object'], '', '', fe['source'], '', o))
            if fe['scheme'].lower().startswith('chaldean') and fe['object'] != chal: chaldean_disagree += 1
        for stream, ruler, name, image, s, note in (
                ('Picatrix', '', '', pic, src('Picatrix'), ''),
                ('Agrippa', '', '', agr, src('Agrippa'), ''),
                ('Liber Hermetis', '', lh_name, lh, src('Liber Hermetis'), '' if lh == lh_early else 'earlier reading: ' + lh_early)):
            o += 1; dec_rows.append((idx, sign, no, stream, ruler, name, image, s, note, o))
    if len({r[0] for r in dec_rows}) != 36: raise Broken(f'expected 36 decans, found {len({r[0] for r in dec_rows})}')

    # ---- tree
    attr = collections.defaultdict(lambda: collections.defaultdict(list))
    for e in kept_e: attr[e['subject']][e['predicate']].append(e)
    def first(mid, p): v = attr[mid].get(p) or []; return v[0]['object'] if v else ''
    def srcof(mid, ps):
        for p in ps:
            v = attr[mid].get(p)
            if v: return v[0]['source']
        return ''
    trump_by_path = {}
    for m in keep_m.values():
        mm = re.fullmatch(r'Tarot trump (\d+) — (.+)', m['label'])
        if mm and first(m['id'], 'path_777'): trump_by_path[int(first(m['id'], 'path_777'))] = (mm.group(2), m['id'])
    tree = []
    scales = ('colour_scale_king', 'colour_scale_queen', 'colour_scale_emperor', 'colour_scale_empress')
    for m in sorted(keep_m.values(), key=lambda m: m['id']):
        s = re.fullmatch(r'(\S+) \(sephirah (\d+)\)', m['label']); p = re.fullmatch(r'Path (\d+) — (\S+)', m['label'])
        if s:
            mid = m['id']
            tree.append(('sephirah', int(s.group(2)), s.group(1), '', '', '', '', first(mid, 'sphere'), srcof(mid, ['sphere']), first(mid, 'intelligence'),
                         *[first(mid, k) for k in scales], srcof(mid, scales), '', mid))
        elif p:
            mid = m['id']; n = int(p.group(1)); tr = trump_by_path.get(n)
            tree.append(('path', n, p.group(2), first(mid, 'hebrew_letter') or p.group(2), first(tr[1], 'letter_class') if tr else '', first(mid, 'joins_sephiroth'),
                         first(mid, 'tarot_trump') or (tr[0] if tr else ''), first(tr[1], 'attribution') if tr else '', srcof(tr[1], ['attribution']) if tr else '',
                         first(mid, 'intelligence'), *[first(mid, k) for k in scales], srcof(mid, scales), '', mid))
    ns = sorted(r[1] for r in tree if r[0] == 'sephirah'); np_ = sorted(r[1] for r in tree if r[0] == 'path')
    if ns != list(range(1, 11)) or np_ != list(range(11, 33)): raise Broken(f'tree incomplete: sephiroth {ns}, paths {np_}')
    hex_cells = sum(1 for r in tree if r[15])

    # ---- triads (consonants only; angel names from the lab's Shem angel motifs, never the mechanical suffix names)
    shem = {}
    for m in keep_m.values():
        mm = re.fullmatch(r'(.+) \(Shem angel (\d+)\)', m['label'])
        if mm: shem[int(mm.group(2))] = (mm.group(1), m['id'])
    tri = []
    for t in triads.get('triads') or []:
        h = t.get('hebrew') or ''; hn = t.get('hebrew_normalized') or ''
        for w in (h, hn):
            if len(w) != 3 or any(not ('\u05d0' <= ch <= '\u05ea') for ch in w): raise Broken(f"triad {t.get('n')}: not three Hebrew consonants: {w!r}")
        sl = t.get('sources_letters') or {}
        pos = f"Exodus 14:19 letter {sl.get('ex14_19_pos')}, 14:20 letter {sl.get('ex14_20_pos_from_end')} from the end, 14:21 letter {sl.get('ex14_21_pos')}"
        a = shem.get(int(t['n']), ('', ''))
        tri.append((int(t['n']), h, hn, t.get('transliteration') or '', pos, a[0], a[1]))
    if sorted(r[0] for r in tri) != list(range(1, 73)): raise Broken('expected triads 1..72')
    tri_statement = f"{triads.get('witness', '')}. Method: {triads.get('method', '')}. {triads.get('epistemic', '')}."

    # ---- style tokens
    sty = []
    for i, c in enumerate(style.get('palette') or []):
        sty.append(('palette', c.get('name', ''), c.get('hex', ''), scrub(c.get('role', '')), i))
    for i, (pos, hx) in enumerate((style.get('gold_recipe') or {}).get('gradient_stops_linear') or []):
        sty.append(('gold_ramp', f'stop {pos}', hx, f'position {pos}', i))
    for i, (k, v) in enumerate(sorted((style.get('planetary_fields') or {}).items())):
        sty.append(('planet_field', k + ' field', v.get('field', ''), scrub(v.get('note', '')), 2 * i))
        sty.append(('planet_field', k + ' glow', v.get('glow', ''), scrub(v.get('note', '')), 2 * i + 1))
    for r in sty:
        if not re.fullmatch(r'#[0-9A-Fa-f]{6}', r[2]): raise Broken(f'style token {r[1]} has no hex: {r[2]!r}')
    drop['as_style']['prompt descriptors, references (study images) and print rules: not tokens'] += sum(1 for k in ('prompt_descriptors', 'references') if k in style)

    # ---- write
    db = sqlite3.connect(core)
    for t in ('as_motif', 'as_edge', 'as_conflict', 'as_decan', 'as_tree', 'as_triad', 'as_style', 'as_meta'): db.execute(f'DROP TABLE IF EXISTS {t}')
    db.execute('''CREATE TABLE as_motif(id TEXT PRIMARY KEY, label TEXT, search_term TEXT, class TEXT, tradition TEXT, description TEXT, stub INT, stage TEXT,
        evidence_grade TEXT, epistemic_tag TEXT, rights TEXT, provenance TEXT, lab_conflict_note TEXT, n_edges INT)''')
    db.execute('''CREATE TABLE as_edge(id TEXT PRIMARY KEY, subject TEXT, subject_label TEXT, predicate TEXT, predicate_original TEXT, object TEXT, scheme TEXT,
        scheme_original TEXT, source TEXT, epistemic_tag TEXT, evidence_grade TEXT, conflict_group TEXT, notes TEXT)''')
    db.execute('CREATE TABLE as_conflict(group_id TEXT, subject TEXT, subject_label TEXT, predicate TEXT, value TEXT, scheme TEXT, source TEXT, edge_id TEXT, trivial_difference INT)')
    db.execute('CREATE TABLE as_decan(idx INT, sign TEXT, decan_no INT, stream TEXT, ruler TEXT, name TEXT, image TEXT, source TEXT, note TEXT, ord INT)')
    db.execute('''CREATE TABLE as_tree(kind TEXT, n INT, name TEXT, hebrew_letter TEXT, letter_class TEXT, joins TEXT, tarot_trump TEXT, astro TEXT, astro_source TEXT,
        intelligence TEXT, king TEXT, queen TEXT, emperor TEXT, empress TEXT, scale_source TEXT, hex_lab TEXT, motif_id TEXT)''')
    db.execute('CREATE TABLE as_triad(n INT PRIMARY KEY, hebrew TEXT, hebrew_normalized TEXT, transliteration TEXT, verse_positions TEXT, angel_name TEXT, shem_motif_id TEXT)')
    db.execute('CREATE TABLE as_style(grp TEXT, name TEXT, value TEXT, note TEXT, ord INT)')
    db.execute('CREATE TABLE as_meta(key TEXT PRIMARY KEY, value TEXT)')
    db.executemany('INSERT INTO as_motif VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)', [(m['id'], m['label'], search_term(m['label']), m['class_'], m['tradition'], m['description'],
        m['stub'], m['stage'], m['evidence_grade'], m['epistemic_tag'], m['rights'], m['provenance'], m['lab_conflict_note'], m['n_edges']) for m in keep_m.values()])
    db.executemany('INSERT INTO as_edge VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)', [(e['id'], e['subject'], e['subject_label'], e['predicate'], e['predicate_original'], e['object'],
        e['scheme'], e['scheme_original'], e['source'], e['epistemic_tag'], e['evidence_grade'], e['conflict_group'], e['notes']) for e in kept_e])
    db.executemany('INSERT INTO as_conflict VALUES (?,?,?,?,?,?,?,?,?)', conf_rows)
    db.executemany('INSERT INTO as_decan VALUES (?,?,?,?,?,?,?,?,?,?)', dec_rows)
    db.executemany('INSERT INTO as_tree VALUES (' + ','.join('?' * 17) + ')', [(*r[:15], r[15] or None, r[16]) for r in tree])
    db.executemany('INSERT INTO as_triad VALUES (?,?,?,?,?,?,?)', tri)
    db.executemany('INSERT INTO as_style VALUES (?,?,?,?,?)', sty)
    for sql in ('CREATE INDEX as_edge_subj ON as_edge(subject, predicate)', 'CREATE INDEX as_conflict_subj ON as_conflict(subject)',
                'CREATE INDEX as_motif_label ON as_motif(label COLLATE NOCASE)', 'CREATE INDEX as_decan_sign ON as_decan(sign, decan_no)'): db.execute(sql)
    counts = dict(as_motif=len(keep_m), as_edge=len(kept_e), as_conflict=len(conf_rows), as_conflict_groups=len({r[0] for r in conf_rows}),
                  as_conflict_trivial_groups=len({r[0] for r in conf_rows if r[8]}), as_decan=len(dec_rows), as_tree=len(tree), as_triad=len(tri), as_style=len(sty),
                  motif_stubs=sum(m['stub'] for m in keep_m.values()), motif_witness_owed=sum(1 for m in keep_m.values() if m['stage'] == 'still_owed'),
                  edge_personal_scheme=n_personal, tree_hex_cells=hex_cells, decan_chaldean_disagreements=chaldean_disagree,
                  source_motifs=len(motifs), source_edges=len(edges))
    meta = {f'count.{k}': str(v) for k, v in counts.items()}
    for t, c in drop.items():
        for reason, n in c.items():
            if n: meta[f'dropped.{t}.{reason}'] = str(n)
    meta['triad_source'] = tri_statement
    meta['withheld'] = ("Kamea squares and the lab's sigil-trace rule (its 5, 7 and 9 squares are not Agrippa's); images, reference pictures and museum image URLs; "
                        "idea, brainstorm and business registers; witness, harvest and source registers; the lab's mechanical angel-suffix names; "
                        "seed placeholders, product profiles and the lab's own generated designs.")
    meta['generated_by'] = 'tools/gen_ars_sacra.py'
    db.executemany('INSERT INTO as_meta VALUES (?,?)', sorted(meta.items()))
    db.commit(); db.close()
    return counts, drop

def main(argv):
    if len(argv) != 3: print(__doc__); return 2
    try:
        counts, drop = build(argv[1], argv[2])
    except Broken as e:
        print('ARS SACRA IMPORT FAILED:', e); return 1
    print('ARS SACRA import:')
    for k, v in counts.items(): print(f'  kept {k}: {v}')
    for t, c in drop.items():
        for reason, n in sorted(c.items(), key=lambda x: -x[1]):
            if n: print(f'  dropped {t}: {n} ({reason})')
    return 0

if __name__ == '__main__':
    sys.exit(main(sys.argv))
