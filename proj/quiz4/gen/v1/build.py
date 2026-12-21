#!/usr/bin/env python3
"""Builds /home/claude/magnum/proj/quiz4/index.html from data_*.txt (simple line format)."""
import json, re, sys, pathlib

HERE = pathlib.Path(__file__).parent
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent.parent / 'index.html'
EXCL = ('None', 'Nothing', 'Neither', 'Nowhere', 'No scarabs', 'No text rings', 'No gazing cards', 'No enclosure',
        'No marks', 'No Enochian', 'No binding pieces', 'No ceiling')
STOP = {'a', 'an', 'the', 'of', 'and', 'to', 'for', 'in', 'on', 'my', 'your', 'i', 'with', 'by', 'or', 'at', 'as', 'is', 'it', 'its'}

def slug(label, used):
    words = [w for w in re.findall(r'[a-z0-9]+', label.lower().replace("'", '')) if w not in STOP] or ['opt']
    s = '_'.join(words[:3])[:24].strip('_')
    base, n = s, 2
    while s in used:
        s = f'{base}{n}'; n += 1
    used.add(s)
    return s

def parse(text):
    secs = []
    for raw in text.splitlines():
        line = raw.rstrip()
        if not line.strip():
            continue
        if line.startswith('## '):
            sid, title, desc = [p.strip() for p in line[3:].split(' | ', 2)]
            secs.append({'id': sid, 't': title, 'd': desc, 'q': []})
        elif line.startswith('Q '):
            head, qt = line[2:].split(' | ', 1)
            parts = head.split()
            q = {'id': parts[0], 't': qt.strip(), 'o': []}
            if parts[1] == 'o': q['one'] = 1
            if 'D' in parts[2:]: q['det'] = 1
            if 'S' in parts[2:]: q['st'] = 1
            q['_used'] = set()
            secs[-1]['q'].append(q)
        elif line.startswith('h '):
            secs[-1]['q'][-1]['h'] = line[2:].strip()
        elif line.startswith('- ') or line.startswith('x '):
            q = secs[-1]['q'][-1]
            lab, _, note = line[2:].partition(' | ')
            lab = lab.strip(); note = note.strip()
            o = [slug(lab, q['_used']), lab, note]
            if line.startswith('x ') or (not q.get('one') and lab.startswith(EXCL)):
                o.append(1)
            q['o'].append(o)
        elif line.strip() in ('+dec', '+decx'):
            q = secs[-1]['q'][-1]
            if line.strip() == '+dec':
                q['o'].append([slug('decide chart', q['_used']), 'Decide for me from my chart', 'Chosen from your chart and the purpose; the reason is given privately.', 1])
            else:
                q['o'].append([slug('decide', q['_used']), 'Decide for me', 'Use the best fit from what you have told me so far.', 1])
            q['o'].append([slug('skip', q['_used']), 'Skip this question', 'Leave it for later or not needed.', 1])
        else:
            sys.exit(f'bad line: {line!r}')
    for s in secs:
        for q in s['q']:
            q.pop('_used')
    return secs

secs = []
for f in sorted(HERE.glob('data_*.txt')):
    secs += parse(f.read_text(encoding='utf-8'))

# checks
qids = [q['id'] for s in secs for q in s['q']]
assert len(qids) == len(set(qids)), 'duplicate question id'
for s in secs:
    for q in s['q']:
        ids = [o[0] for o in q['o']]
        assert len(ids) == len(set(ids)), q['id']
        for o in q['o']:
            assert o[2], f"option without explanation: {q['id']} {o[1]}"
nq = len(qids); no = sum(len(q['o']) for s in secs for q in s['q'])
print(f'sections {len(secs)} questions {nq} options {no}')

KINDS = [["talisman", "Talisman"], ["amulet", "Amulet"], ["sigil", "Statement sigil"], ["hyper", "Hypersigil plate"],
         ["pentacle", "Grimoire pentacle"], ["kamea", "Kamea seal"], ["psalm", "Psalm amulet"], ["bindrune", "Bind rune"],
         ["angelic", "Angelic sigil"], ["enoch", "Enochian card (study)"], ["memory", "Memory-palace image"],
         ["prayer", "Prayer card"], ["scarab", "Scarab amulet"], ["decide", "Decide for me"]]
PRIO = [["first", "First set"], ["later", "Later"], ["notnow", "Not now"]]

tpl = (HERE / 'template.html').read_text(encoding='utf-8')
data = json.dumps(secs, ensure_ascii=False, separators=(',', ':')).replace('</', '<\\/')
html = (tpl.replace('/*DATA*/[]', data)
           .replace('/*KINDS*/[]', json.dumps(KINDS))
           .replace('/*PRIO*/[]', json.dumps(PRIO))
           .replace('{{NQ}}', str(nq)).replace('{{NO}}', str(no)))
OUT.write_text(html, encoding='utf-8')
print(OUT, OUT.stat().st_size, 'bytes')
