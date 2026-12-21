"""Tests for tools/gen_ars_sacra.py with an invented lab package (run: python3 -I tools/test_gen_ars_sacra.py)."""
import json, os, sqlite3, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_ars_sacra as g
bad = 0
def check(c, msg):
    global bad
    if not c: bad += 1; print('FAIL', msg)

check(g.norm_pred('Colours') == 'colour' and g.norm_pred('associated_colors') == 'colour' and g.norm_pred('stones') == 'stone', 'predicate synonyms')
check(g.norm_pred('Face Ruler') == 'face_ruler', 'predicate spelling')
check(g.search_term('Binah (sephirah 3)') == 'Binah' and g.search_term('Path 11 — Aleph') == 'Aleph' and g.search_term('Path 15 — He') == '', 'search term')
check(g.fold('Lead') == g.fold('lead ') and g.fold('Mars') != g.fold('Mars (benevolent)'), 'trivial-difference folding')
check(g.scrub('mail a.b@c.org now') == 'mail [address removed] now', 'address scrubbed')
g._PRIVATE.add(__import__('hashlib').sha256(b'zorblax').hexdigest()[:16])
check(g.scrub("Zorblax's engine; zorblax") == "owner's engine; owner", 'private token scrubbed by hash')

def motif(i, label, cls='motif', trad='t', sym='Real meaning', vis='A figure', **kw):
    return dict(id=i, label=label, **{'class': cls}, tradition=trad, symbolism=sym, visual_description=vis, provenance_sources=['src p.1'],
                epistemic_tag='symbolic', evidence_grade='D_interpretive_tradition', rights={'status': 'unknown_do_not_publish'}, conflicts=[], **kw)
def edge(i, s, p, o, scheme='S', grade='D_interpretive_tradition', cg=None, notes=None, label=''):
    return dict(id=i, subject=s, subject_label=label, predicate=p, object=o, scheme=scheme, source='Book p.2', epistemic_tag='symbolic', evidence_grade=grade,
                conflict_group=cg, notes=notes)

def package(extra_edges=()):
    M = [motif('M1', 'Saturn (planetary personification)'), motif('SEED', 'kamea grid', trad='ontology example instance (tradition to be pinned per witness)'),
         motif('PROD', 'Tote bag', cls='product_form', trad='ARS SACRA product profile / accessory'),
         motif('STUB', 'Tarot suit — Wands', sym='Not extracted; see correspondence edges.', vis='Not extracted in source record; witness required before rendering.',
               witness_assessment_wave5={'status': 'still_owed'}),
         motif('RUNE', 'elder futhark — Fehu')]
    E = [edge('E1', 'M1', 'metal', 'lead', 'Agrippa', cg='CG-metal'), edge('E2', 'M1', 'metal', 'iron, part of gold', 'Picatrix', cg='CG-metal'),
         edge('E3', 'M1', 'colours', 'Black', 'GD'), edge('E3b', 'M1', 'colour', 'black', 'GD'),
         edge('E4', 'M1', 'domain_keyword', 'earth'), edge('E5', 'M1', 'associated_animals', 'crow', notes='Keyword mention in encyclopedia entry, not a curated correspondence.'),
         edge('E6', 'M1', 'witness_cleared_wave5', 'x'), edge('E7', None, 'rival_claim', 'about the data'), edge('E8', 'SEED', 'shape', 'square'),
         edge('E9', 'RUNE', 'element', 'Fire', 'personal engine scheme', grade='F_personal_symbolism'),
         edge('E10', 'M1', 'planet', 'Saturn', 'A', cg='CG-triv'), edge('E11', 'M1', 'planet', 'saturn ', 'B', cg='CG-triv'),
         edge('E12', 'M1', 'stone', 'onyx', 'A', cg='CG-lonely'), edge('E13', 'M1', 'stone', 'onyx', 'A', cg='CG-lonely')]
    for k, s in enumerate(g.SIGNS):
        for n in (1, 2, 3):
            mid = f'D{k}{n}'; M.append(motif(mid, f'Decan {s} {n}', cls='cosmological_diagram'))
            E.append(edge(f'F{k}{n}a', mid, 'face_ruler', 'Mars', 'Chaldean faces (George Table 18)'))
            E.append(edge(f'F{k}{n}b', mid, 'face_ruler', 'Sun', 'triplicity/drekkana (George Table 19; Coppock)'))
    for n, name in enumerate(['Kether', 'Chokmah', 'Binah', 'Chesed', 'Geburah', 'Tiphareth', 'Netzach', 'Hod', 'Yesod', 'Malkuth'], 1):
        M.append(motif(f'S{n}', f'{name} (sephirah {n})', cls='cosmological_diagram'))
        for sc, v in (('colour_scale_king', 'Crimson'), ('colour_scale_queen', 'Black'), ('colour_scale_emperor', 'Dark brown'), ('colour_scale_empress', 'Grey'), ('sphere', 'Saturn')):
            E.append(edge(f'S{n}{sc}', f'S{n}', sc, v, 'GD 777'))
    for n in range(11, 33):
        M.append(motif(f'P{n}', f'Path {n} — L{n}', cls='cosmological_diagram')); E.append(edge(f'P{n}k', f'P{n}', 'colour_scale_king', 'Blue', 'GD 777'))
        M.append(motif(f'T{n}', f'Tarot trump {n - 11} — Card{n}')); E.append(edge(f'T{n}p', f'T{n}', 'path_777', str(n), 'GD'))
        E.append(edge(f'T{n}a', f'T{n}', 'attribution', 'Air', 'GD'))
    for n in range(1, 73): M.append(motif(f'A{n}', f'Angel{n} (Shem angel {n})'))
    E += list(extra_edges)
    signs = g.SIGNS; recs = []
    for i in range(36):
        s, no = signs[i // 3], i % 3 + 1
        recs.append({'item': f'Decan {i + 1} {s} {"I" * no} collation (Picatrix/Agrippa/Liber Hermetis)', 'status': 'rival',
                     'sources': ['Picatrix II.11 p.1', 'Agrippa, Three Books II.37 p.2', 'Liber Hermetis names p.3'],
                     'notes': f'Chaldean ruler Mars [mathematical sequence]. LH name Nm{i} (spelling rival across witnesses). Picatrix: a man with an axe. '
                              f'Agrippa: a man in white. Liber Hermetis figure: unattested in this pass. Images diverge across streams; none silently chosen.'
                              + (' WAVE4 LH figure: armed man; Ocean.' if i == 0 else '')})
    tri = {'witness': 'Codex, Exodus 14:19-21 (consonantal)', 'method': 'v19 forward + v20 reversed + v21 forward', 'epistemic': 'verified',
           'triads': [{'n': n, 'hebrew': 'ךהת' if n == 8 else 'והו', 'hebrew_normalized': 'כהת' if n == 8 else 'והו', 'transliteration': 'VHV', 'angel_mechanical': 'VHViah',
                       'sources_letters': {'ex14_19_pos': n, 'ex14_20_pos_from_end': n, 'ex14_21_pos': n}} for n in range(1, 73)]}
    sty = {'palette': [{'name': 'void_black', 'hex': '#09090B', 'role': 'ground'}], 'gold_recipe': {'gradient_stops_linear': [[0.0, '#43301C'], [1.0, '#543A23']]},
           'planetary_fields': {'saturn_3': {'field': '#121014', 'glow': '#3A3542', 'note': 'near-black'}}, 'prompt_descriptors': {'core': 'x'}}
    d = tempfile.mkdtemp()
    for name, obj in (('motif_dataset_v4.json', {'records': M}), ('correspondence_edges_v4.json', {'records': E}),
                      ('verification_records4.json', {'records': recs}), ('triads72.json', tri), ('style_bible.json', sty)):
        json.dump(obj, open(os.path.join(d, name), 'w'), ensure_ascii=False)
    return d

d = package(); core = os.path.join(tempfile.mkdtemp(), 'c.sqlite')
counts, drop = g.build(d, core)
db = sqlite3.connect(core)
ids = {r[0] for r in db.execute('select id from as_motif')}
check('SEED' not in ids and 'PROD' not in ids and 'M1' in ids, 'seed placeholders and product profiles dropped')
check(db.execute("select stub, stage from as_motif where id='STUB'").fetchone() == (1, 'still_owed'), 'stub kept and marked')
check(db.execute("select stub, description from as_motif where id='M1'").fetchone() == (0, 'Real meaning\n\nA figure'), 'description')
e = {r[0]: r[1:] for r in db.execute('select id, predicate, predicate_original, scheme, scheme_original from as_edge')}
check('E4' not in e and 'E5' not in e, 'keyword edges dropped')
check('E6' not in e and 'E7' not in e and 'E8' not in e, 'bookkeeping, null-subject and dropped-motif edges dropped')
check(e.get('E3') == ('colour', 'colours', 'GD', 'GD') and 'E3b' not in e, 'predicate normalised and case-duplicate dropped')
check(e.get('E9') == ('element', 'element', g.PERSONAL, 'personal engine scheme'), 'personal edge kept only under the personal scheme')
check(drop['as_edge']['duplicate'] == 2, f"duplicates {drop['as_edge']}")
conf = {r[0]: r[1] for r in db.execute('select group_id, max(trivial_difference) from as_conflict group by group_id')}
check(conf == {'CG-metal': 0, 'CG-triv': 1}, f'conflict groups and trivial flag {conf}')
check(db.execute("select count(*) from as_conflict where group_id='CG-metal'").fetchone()[0] == 2, 'each rival a row')
check(db.execute('select count(distinct idx) from as_decan').fetchone()[0] == 36 and db.execute('select count(*) from as_decan').fetchone()[0] == 36 * 5, 'decans x 5 streams')
r = db.execute("select name, image, note from as_decan where idx=1 and stream='Liber Hermetis'").fetchone()
check(r == ('Nm0', 'armed man; Ocean.', 'earlier reading: unattested in this pass'), f'Liber Hermetis stream {r}')
check(db.execute("select image from as_decan where idx=5 and stream='Picatrix'").fetchone()[0] == 'a man with an axe', 'Picatrix stream')
check(db.execute("select ruler from as_decan where idx=5 and stream like 'triplicity%'").fetchone()[0] == 'Sun', 'ruler scheme kept apart')
t = db.execute("select king, queen, emperor, empress, astro, hex_lab from as_tree where kind='sephirah' and n=3").fetchone()
check(t == ('Crimson', 'Black', 'Dark brown', 'Grey', 'Saturn', None), f'sephirah row {t}')
t = db.execute("select tarot_trump, astro, king, emperor from as_tree where kind='path' and n=11").fetchone()
check(t == ('Card11', 'Air', 'Blue', ''), f'path row {t}')
check(db.execute('select hebrew, hebrew_normalized, angel_name from as_triad where n=8').fetchone() == ('ךהת', 'כהת', 'Angel8'), 'triad as given, normalised, real name')
check(db.execute('select count(*) from as_triad').fetchone()[0] == 72, '72 triads')
check('VHViah' not in json.dumps(db.execute('select * from as_triad').fetchall(), ensure_ascii=False), 'no mechanical angel names')
check(db.execute('select count(*) from as_style').fetchone()[0] == 5, 'style tokens')
meta = dict(db.execute('select key, value from as_meta').fetchall())
check(meta.get('count.as_triad') == '72' and 'kamea' in meta.get('withheld', '').lower(), 'meta counts and withheld note')
db.close()

# broken reference fails loudly
d2 = package([edge('BAD', 'NO-SUCH-MOTIF', 'metal', 'tin')])
try: g.build(d2, os.path.join(tempfile.mkdtemp(), 'c.sqlite')); check(False, 'broken reference must fail')
except g.Broken as x: check('NO-SUCH-MOTIF' in str(x), 'broken reference message')
check(g.main(['x', d2, os.path.join(tempfile.mkdtemp(), 'c.sqlite')]) == 1, 'main exits 1 on broken data')
print(f'{"all" if not bad else bad} {"passed" if not bad else "failed"}'); sys.exit(1 if bad else 0)
