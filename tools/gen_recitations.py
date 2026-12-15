"""Recitations from the books: every mined practice, rite or spell that tells you to say something a stated number of times.

Writes one list per entry: the book, page, the entry's name, the count the text gives and the sentence it comes from,
so the owner can check the count against the source before adding it to the daily recitations.
Usage: python3 -I tools/gen_recitations.py <records dir> <out.json> [<out2.json> ...]
"""
import glob, json, os, re, sys

COUNT = re.compile(r'\b(\d{1,3}(?:,\d{3})+|\d{1,6})\s*times\b', re.I)
SAY = re.compile(r'recit|repeat|\bsay|\bread|dhikr|invok|utter|chant|pronounc|psalm|pray', re.I)


def texts(e):
    """The entry's strings, steps first (where counts usually sit)."""
    out = []
    for k in ('steps', 'words', 'procedure', 'text', 'notes', 'description', 'purpose', 'timing'):
        v = e.get(k)
        if isinstance(v, str): out.append(v)
        elif isinstance(v, list): out += [s if isinstance(s, str) else json.dumps(s, ensure_ascii=False) for s in v]
    return out


def when(s):
    m, ev = re.search(r'morning|dawn|sunrise|fajr', s, re.I), re.search(r'evening|night|sunset|maghrib|isha', s, re.I)
    return 'BOTH' if m and ev else 'MORNING' if m else 'EVENING' if ev else 'ANY'


def main(src, outs):
    rows = []
    for f in sorted(glob.glob(os.path.join(src, '*.json'))):
        if '.v3.' in f or '.part' in f: continue
        v3 = f[:-5] + '.v3.json'
        if os.path.exists(v3) and json.load(open(v3)).get('status') == 'complete': f = v3
        r = json.load(open(f)); aid = r.get('archive_id', ''); title = r.get('title', '')
        for sec in ('practices', 'rituals', 'spells'):
            for e in r.get(sec) or []:
                if not isinstance(e, dict): continue
                for s in texts(e):
                    m = COUNT.search(s)
                    if not m or not SAY.search(s): continue
                    n = int(m.group(1).replace(',', ''))
                    if not 1 < n <= 100000: continue
                    a = max(0, m.start() - 140); ctx = ('…' if a else '') + s[a:m.end() + 60].strip() + ('…' if m.end() + 60 < len(s) else '')
                    rows.append(dict(src=aid, book=title, name=e.get('name', '') or e.get('title', ''), count=n, when=when(s),
                                     context=ctx, page=str(e.get('page', '')), flag=e.get('ethics_flag', '') or ''))
                    break
    rows.sort(key=lambda x: (x['book'], x['name']))
    for o in outs:
        os.makedirs(os.path.dirname(o), exist_ok=True)
        json.dump({'note': 'Counts as each book states them; check the page before relying on one.', 'items': rows}, open(o, 'w'), ensure_ascii=False)
    print('recitations from the books:', len(rows), 'from', len({x['src'] for x in rows}), 'books')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2:])
