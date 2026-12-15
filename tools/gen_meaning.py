#!/usr/bin/env python3
"""Meaning search index (owner choice E1): potion-base-8M static embeddings (model2vec, MIT licence), computed for every
rite, name, public-domain text section and figure. Ships the model as int8 rows with a per-row scale, the vocabulary and the
document vectors (int8). core/Meaning.kt embeds a query on the phone with the same algorithm (tools/meaning_ref.py)."""
import json, sqlite3, struct, os, sys, numpy as np
sys.path.insert(0, 'tools'); import meaning_ref as R
MODEL = os.environ.get('POTION_DIR', '/home/claude/archive/models/potion-base-8M')
OUT = 'core/build-assets/meaning'; os.makedirs(OUT, exist_ok=True)
vocab, E = R.load(MODEL)
inv = sorted(vocab.items(), key=lambda kv: kv[1]); assert [i for _, i in inv] == list(range(len(inv)))
open(f'{OUT}/vocab.txt', 'w').write('\n'.join(t for t, _ in inv))
sc = np.abs(E).max(1).astype(np.float32); sc[sc == 0] = 1
Q = np.clip(np.round(E / sc[:, None] * 127), -127, 127).astype(np.int8)
open(f'{OUT}/tokens.bin', 'wb').write(Q.tobytes()); open(f'{OUT}/scales.bin', 'wb').write(sc.astype('<f4').tobytes())
Eq = Q.astype(np.float32) * (sc[:, None] / 127)   # the phone sees the quantised model: index with the same numbers
db = sqlite3.connect('core/build-assets/core.sqlite'); docs = []
def txt(v): return ' '.join(map(str, v)) if isinstance(v, list) else str(v or '')
for rid, name, fam, rec in db.execute('SELECT id,name,family,record FROM ritual'):
    r = json.loads(rec) if rec else {}
    body = ' '.join(txt(r.get(k)) for k in ('objective', 'category', 'timing', 'materials')) + ' ' + ' '.join(txt(s) for s in (r.get('steps') or [])[:4])
    docs.append(('Rite', name, fam or '', f'arcana://ritual/{rid}', f'{name}. {name}. {body[:700]}'))
for eid, kind, name, note in db.execute('SELECT id,kind,name,note FROM entity'):
    docs.append(('Name', name, kind, f'arcana://entity/{eid}', f'{name}. {name}. {kind}. {(note or "")[:400]}'))
for work, title, seq, section, text in db.execute('SELECT work,title,seq,section,text FROM pd_text'):
    docs.append(('Text', section, title, f'pd:{work}:{seq}', f'{section}. {section}. {(text or "")[:600]}'))
figs = json.load(open('core/build-assets/figures.json'))['figures'] if os.path.exists('core/build-assets/figures.json') else []
for f in figs:
    docs.append(('Figure', f['caption'] or f['kind'], f"{f['title']}, p. {f['page']}", 'figure:' + f['fid'], f"{f['caption']}. {f['kind']}. {' '.join(f['entities'])}. {f['purpose']}"))
V = np.stack([R.embed(d[4], vocab, Eq) for d in docs]).astype(np.float32)
Vq = np.clip(np.round(V * 127), -127, 127).astype(np.int8)
open(f'{OUT}/docs.bin', 'wb').write(Vq.tobytes())
json.dump([[k, t, dt, ref] for k, t, dt, ref, _ in docs], open(f'{OUT}/docs.json', 'w'), ensure_ascii=False, separators=(',', ':'))
# parity fixture for the Kotlin port: token ids and the top results for a few queries
tests = ['protection against enemies', 'love talisman of Venus', 'Raphaël, Tzaphqiel; Agla & Tetragrammaton — vibrate 7 times!', 'healing the sick', 'Hekate crossroads supper']
fx = []
for q in tests:
    qv = R.embed(q, vocab, Eq); s = Vq.astype(np.float32) @ qv
    fx.append({'q': q, 'ids': [i for i in R.tokenize(q, vocab) if i != vocab['[UNK]']], 'top': [int(i) for i in np.argsort(-s)[:5]]})
os.makedirs('core/src/test/resources', exist_ok=True); json.dump(fx, open('core/src/test/resources/meaning_fixture.json', 'w'), ensure_ascii=False, indent=0)
print('meaning index', len(docs), 'docs;', 'model', Q.nbytes // 1024, 'KB')
for f in fx[:2]: print(f['q'], '->', [docs[i][1][:40] for i in f['top'][:3]])
