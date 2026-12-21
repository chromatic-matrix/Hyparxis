#!/usr/bin/env python3
"""Builds /home/claude/magnum/proj/quiz4/index_v2.html.
Sections A-K are version 1's questions unchanged (same question and option ids, so v1 answers import cleanly), read from ../v1/data_*.txt.
Then: data_a2.txt (more purposes, appended to A), data_l.txt (statement builder), from_db.py (database-driven M-T),
data_t.txt (runes, phylacteries, Enochian, scripts; appended to T), gen_more.py (U-Z).
Line format: '## ID | title | description' starts a section ('## ID+' appends to an existing one); 'Q id m|o [D] [S] [R] | question';
'h help'; '- label | note'; 'x label | note' (an exclusive option); '+dec' / '+decx' add 'Decide for me (from my chart)' and 'Skip'."""
import json, re, sys, pathlib, importlib.util

HERE = pathlib.Path(__file__).parent
V1 = HERE.parent / 'v1'
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent.parent / 'index_v2.html'
EXCL = ('None', 'Nothing', 'Neither', 'Nowhere', 'No scarabs', 'No text rings', 'No gazing cards', 'No enclosure',
        'No marks', 'No Enochian', 'No binding pieces', 'No ceiling', 'No runes', 'No study plates', 'No rings', 'No gems', 'No engraving', 'No cloth',
        'Never', 'Not used', 'Not for me', 'Not worn', 'Leave this')
V1_EXCL = EXCL[:12]
STOP = {'a', 'an', 'the', 'of', 'and', 'to', 'for', 'in', 'on', 'my', 'your', 'i', 'with', 'by', 'or', 'at', 'as', 'is', 'it', 'its'}


def slug(label, used):  # identical to v1's, so v1 option ids are kept
    words = [w for w in re.findall(r'[a-z0-9]+', label.lower().replace("'", '')) if w not in STOP] or ['opt']
    s = '_'.join(words[:3])[:24].strip('_')
    base, n = s, 2
    while s in used:
        s = f'{base}{n}'; n += 1
    used.add(s)
    return s


def parse(text, secs, where, excl=EXCL):
    byid = {s['id']: s for s in secs}
    cur = None
    for raw in text.splitlines():
        line = raw.rstrip()
        if not line.strip():
            continue
        if line.startswith('## '):
            head = line[3:]
            if head.rstrip().endswith('+') and ' | ' not in head:
                cur = byid[head.strip()[:-1]]
            else:
                sid, title, desc = [p.strip() for p in head.split(' | ', 2)]
                assert sid not in byid, f'{where}: duplicate section {sid}'
                cur = {'id': sid, 't': title, 'd': desc, 'q': []}
                secs.append(cur); byid[sid] = cur
        elif line.startswith('Q '):
            head, qt = line[2:].split(' | ', 1)
            parts = head.split()
            q = {'id': parts[0], 't': qt.strip(), 'o': [], '_used': set()}
            if parts[1] == 'o': q['one'] = 1
            if 'D' in parts[2:]: q['det'] = 1
            if 'S' in parts[2:]: q['st'] = 1
            if 'R' in parts[2:]: q['rank'] = 10
            cur['q'].append(q)
        elif line.startswith('h '):
            cur['q'][-1]['h'] = line[2:].strip()
        elif line.startswith('- ') or line.startswith('x '):
            q = cur['q'][-1]
            lab, _, note = line[2:].partition(' | ')
            lab = lab.strip(); note = note.strip()
            o = [slug(lab, q['_used']), lab, note]
            if line.startswith('x ') or (not q.get('one') and lab.startswith(excl)):
                o.append(1)
            q['o'].append(o)
        elif line.strip() in ('+dec', '+decx'):
            q = cur['q'][-1]
            if line.strip() == '+dec':
                q['o'].append([slug('decide chart', q['_used']), 'Decide for me from my chart', 'Chosen from your chart and the purpose; the reason is given privately.', 1])
            else:
                q['o'].append([slug('decide', q['_used']), 'Decide for me', 'Use the best fit from what you have told me so far.', 1])
            q['o'].append([slug('skip', q['_used']), 'Skip this question', 'Leave it for later or not needed.', 1])
        else:
            sys.exit(f'{where}: bad line: {line!r}')


def load(name):
    spec = importlib.util.spec_from_file_location(name, HERE / f'{name}.py')
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m


secs = []
for f in sorted(V1.glob('data_*.txt')):
    parse(f.read_text(encoding='utf-8'), secs, f.name, V1_EXCL)
v1_ids = {q['id']: [(o[0], len(o)) for o in q['o']] for s in secs for q in s['q']}
parse((HERE / 'data_a2.txt').read_text(encoding='utf-8'), secs, 'data_a2')
parse((HERE / 'data_l.txt').read_text(encoding='utf-8'), secs, 'data_l')
parse(load('from_db').build(), secs, 'from_db')
parse((HERE / 'data_t.txt').read_text(encoding='utf-8'), secs, 'data_t')
parse(load('gen_more').build(), secs, 'gen_more')
for s in secs:
    for q in s['q']:
        q.pop('_used')

# checks
qids = [q['id'] for s in secs for q in s['q']]
dup = {x for x in qids if qids.count(x) > 1}
assert not dup, f'duplicate question ids {dup}'
for s in secs:
    for q in s['q']:
        ids = [o[0] for o in q['o']]
        assert len(ids) == len(set(ids)), q['id']
        assert len(q['o']) >= 2, f"too few options: {q['id']}"
        for o in q['o']:
            assert o[2], f"option without explanation: {q['id']} {o[1]}"
            assert '|' not in o[1] + o[2], q['id']
        if q['id'] in v1_ids:
            assert [(o[0], len(o)) for o in q['o']] == v1_ids[q['id']], f"v1 ids or flags changed in {q['id']}"
nq = len(qids); no = sum(len(q['o']) for s in secs for q in s['q'])
print(f'sections {len(secs)} questions {nq} options {no} (v1 questions kept: {len(v1_ids)})')

KINDS = [["talisman", "Talisman"], ["amulet", "Amulet"], ["sigil", "Statement sigil"], ["hyper", "Hypersigil plate"],
         ["pentacle", "Grimoire pentacle"], ["kamea", "Kamea seal"], ["psalm", "Psalm amulet"], ["bindrune", "Bind rune"],
         ["angelic", "Angelic sigil"], ["enoch", "Enochian card (study)"], ["memory", "Memory-palace image"],
         ["prayer", "Prayer card"], ["scarab", "Scarab amulet"], ["decide", "Decide for me"]]
PRIO = [["first", "First set"], ["later", "Later"], ["notnow", "Not now"]]

tpl = (HERE / 'template_v2.html').read_text(encoding='utf-8')
data = json.dumps(secs, ensure_ascii=False, separators=(',', ':')).replace('</', '<\\/')
html = (tpl.replace('/*DATA*/[]', data).replace('/*KINDS*/[]', json.dumps(KINDS)).replace('/*PRIO*/[]', json.dumps(PRIO))
        .replace('{{NQ}}', str(nq)).replace('{{NO}}', f'{no:,}').replace('{{NS}}', str(len(secs))))
OUT.write_text(html, encoding='utf-8')
print(OUT, OUT.stat().st_size, 'bytes')
