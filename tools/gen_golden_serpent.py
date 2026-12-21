"""Tarot of the Golden Serpent: the full card descriptions for the Arcana card page.
Usage: gen_golden_serpent.py <owner_descriptions.txt> <booklet_tgs.txt> <out.json>

Sources (owner's own copy of the deck, private single-user app):
  - owner_descriptions.txt: the owner's pasted text of the deck author's card descriptions, one paragraph per line.
    This is the description shown for every card, verbatim (only zero-width spaces dropped and hard wraps joined).
  - booklet_tgs.txt: text layer of the booklet PDF with <<<Pn>>> page markers (made from the bundled PDF).
    The booklet is a set of page images whose text layer loses a few lines at most page breaks, so it is used
    only for (a) page numbers, (b) any passage it has that the owner's text lacks, kept verbatim as an extra
    section with its page, and (c) its introduction (the pages before THE MAJOR ARCANA).
Nothing is typed in by hand: every text in the output is read from these two files. Unmatched cards fail the build."""
import sys, re, json, difflib

MAJ = ['The Fool', 'The Magician', 'The High Priestess', 'The Empress', 'The Emperor', 'The Hierophant', 'The Lovers', 'The Chariot',
       'Strength (Fortitude)', 'The Hermit', 'Wheel of Fortune', 'Justice', 'The Hanged Man', 'Death', 'Temperance', 'The Devil', 'The Tower',
       'The Star', 'The Moon', 'The Sun', 'The Last Judgment', 'The World']
ROM = ['0', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII', 'XIII', 'XIV', 'XV', 'XVI', 'XVII', 'XVIII', 'XIX', 'XX', 'XXI']
NUM = {'2': 'Two', '3': 'Three', '4': 'Four', '5': 'Five', '6': 'Six', '7': 'Seven', '8': 'Eight', '9': 'Nine', '10': 'Ten'}
SUITS = ['Wands', 'Cups', 'Swords', 'Pentacles']
# Book T equivalence used everywhere in the app (tools/tgs_segment.py): GS King = Waite Knight, Prince = King, Princess = Page
COURT = {'KING': 'Knight', 'QUEEN': 'Queen', 'PRINCE': 'King', 'PRINCESS': 'Page'}
DECK = MAJ + [f'{r} of {s}' for s in SUITS for r in ['Ace'] + list(NUM.values()) + ['Page', 'Knight', 'Queen', 'King']]
MIN_EXTRA_WORDS = 8   # a booklet-only run shorter than this is a page-break fragment, not a passage


def clean(s):
    return s.replace('\u200b', '').replace('\ufeff', '').rstrip()


def heading_key(s):
    """Return (kind, waite_key) for a heading line of the owner's file, or None."""
    s = s.strip().rstrip(':').strip()
    m = re.fullmatch(r'(0|[IVX]+) (.+)', s)
    if m and m.group(1) in ROM and m.group(2).isupper():
        return 'card', MAJ[ROM.index(m.group(1))]
    m = re.fullmatch(r'THE ACE OF (WANDS|CUPS|SWORDS|PENTACLES)', s)
    if m: return 'card', f'Ace of {m.group(1).title()}'
    m = re.fullmatch(r'(10|[2-9]) OF (WANDS|CUPS|SWORDS|PENTACLES)', s)
    if m: return 'card', f'{NUM[m.group(1)]} of {m.group(2).title()}'
    m = re.fullmatch(r'(KING|QUEEN|PRINCE|PRINCESS) OF (WANDS|CUPS|SWORDS|PENTACLES)', s)
    if m: return 'card', f'{COURT[m.group(1)]} of {m.group(2).title()}'
    if s.startswith('ADDITIONAL NOTES ON THE ACES'): return 'note', 'aces'
    if s.startswith('ADDITIONAL NOTE ON THE MINORS'): return 'note', 'minors'
    if s == 'THE COURT CARDS': return 'note', 'courts'
    if s in ('THE MAJOR ARCANA', 'THE MINOR ARCANA'): return 'part', s
    return None


def parse_owner(path):
    lines = [clean(l) for l in open(path, encoding='utf-8').read().split('\n')]
    blocks, cur = [], None
    for l in lines:
        h = heading_key(l) if l.strip() else None
        if h:
            cur = {'kind': h[0], 'key': h[1], 'heading': l.strip(), 'paras': []}; blocks.append(cur); continue
        if cur is None or not l.strip(): continue
        cur['paras'].append(l.strip())
    cards, notes = {}, {}
    for b in blocks:
        if b['kind'] == 'card':
            if b['key'] in cards: raise SystemExit(f"duplicate card heading in owner file: {b['heading']}")
            paras, sub = b['paras'], ''
            if paras and re.fullmatch(r'“[^”]{2,60}”', paras[0]):
                sub = paras[0][1:-1].strip(); paras = paras[1:]
            cards[b['key']] = {'heading': b['heading'], 'subtitle': sub, 'paragraphs': paras}
        elif b['kind'] == 'note':
            paras = b['paras']
            if b['key'] == 'courts':
                foot = [p for p in paras if p.startswith('*')]
                notes['courts'] = {'heading': b['heading'].title(), 'paragraphs': [p for p in paras if not p.startswith('*')]}
                if foot: notes['courts_footnote'] = {'heading': 'Footnote to the Court Cards', 'paragraphs': foot}
            else:
                notes[b['key']] = {'heading': b['heading'].rstrip(':').strip(), 'paragraphs': paras}
    return cards, notes


def parse_booklet(path):
    """Booklet paragraphs as (page, text); a line starting with a space opens a paragraph."""
    paras, page = [], 0
    for raw in open(path, encoding='utf-8').read().split('\n'):
        m = re.fullmatch(r'<<<P(\d+)>>>', raw.strip())
        if m: page = int(m.group(1)); continue
        if not raw.strip(): continue
        t = clean(raw)
        new = raw.startswith(' ') or not paras or heading_key(t) is not None or (paras and heading_key(paras[-1][1]) is not None)
        if new: paras.append([page, t.strip()])
        else: paras[-1][1] = (paras[-1][1].rstrip() + ' ' + t.strip())
    return [(p, re.sub(r'[ \t]+', ' ', t).strip()) for p, t in paras]


def words(text):
    return re.findall(r"[a-z0-9]+", text.lower().replace('’', "'").replace("'", ''))


def build(owner_path, booklet_path):
    cards, notes = parse_owner(owner_path)
    missing = [c for c in DECK if c not in cards]
    extra = [c for c in cards if c not in DECK]
    if missing or extra: raise SystemExit(f'Golden Serpent: unmatched cards. missing={missing} unexpected={extra}')
    for k in ('aces', 'minors', 'courts'):
        if k not in notes: raise SystemExit(f'Golden Serpent: shared note not found in owner file: {k}')

    bparas = parse_booklet(booklet_path)
    start = next((i for i, (p, t) in enumerate(bparas) if t.startswith('THE MAJOR ARCANA')), None)
    if start is None: raise SystemExit('Golden Serpent: booklet has no THE MAJOR ARCANA heading')
    intro = bparas[:start]
    body = bparas[start:]
    # word streams: booklet body (with page of each word) vs owner text in deck-file order (with owning block)
    bw, bpage = [], []
    for p, t in body:
        for w in words(t): bw.append(w); bpage.append(p)
    ow, owner_of = [], []
    owner_lines = open(owner_path, encoding='utf-8').read()
    # owner stream in file order: re-walk the parsed blocks in the order they appear
    seq = []
    for l in [clean(x) for x in owner_lines.split('\n')]:
        h = heading_key(l) if l.strip() else None
        if h and h[0] == 'card': seq.append(('card', h[1]))
        elif h and h[0] == 'note': seq.append(('note', h[1]))
    for kind, key in seq:
        if kind == 'card':
            c = cards[key]; txt = ' '.join([c['heading'], c['subtitle']] + c['paragraphs'])
        else:
            txt = notes[key]['heading'] + ' ' + ' '.join(notes[key]['paragraphs']) + (' ' + ' '.join(notes['courts_footnote']['paragraphs']) if key == 'courts' and 'courts_footnote' in notes else '')
        for w in words(txt): ow.append(w); owner_of.append((kind, key))
    sm = difflib.SequenceMatcher(None, ow, bw, autojunk=False)
    blocks = sm.get_matching_blocks()
    # first booklet page for each owner block
    first_page = {}
    for a, b, n in blocks:
        for i in range(n):
            first_page.setdefault(owner_of[a + i], bpage[b + i])
    # booklet-only runs (insertions in the booklet relative to the owner text)
    extras = {}
    for tag, a1, a2, b1, b2 in sm.get_opcodes():
        if (b2 - b1) < MIN_EXTRA_WORDS or not (tag == 'insert' or (tag == 'replace' and a2 - a1 <= 2)): continue  # a differing wording keeps the owner's text
        anchor = owner_of[min(a1, len(owner_of) - 1)] if a1 > 0 else owner_of[0]
        if a1 > 0: anchor = owner_of[a1 - 1]
        # recover the verbatim booklet text for this word run from the paragraphs on those pages
        pages = sorted(set(bpage[b1:b2]))
        run = ' '.join(bw[b1:b2])
        src = [t for p, t in body if p in pages]
        verb = next((t for t in src if run in ' '.join(words(t))), None)
        if verb is None:
            raise SystemExit(f'Golden Serpent: booklet passage on p. {pages} could not be recovered verbatim: {run[:80]}')
        extras.setdefault(anchor, []).append({'heading': 'From the booklet', 'page': pages[0], 'text': verb})
    out_cards = []
    for k in DECK:
        c = cards[k]
        if not c['paragraphs'] or not ''.join(c['paragraphs']).strip(): raise SystemExit(f'Golden Serpent: empty description for {k}')
        rank = k.split(' of ')[0]
        shared = ['aces'] if rank == 'Ace' else ['minors'] if rank in NUM.values() else ['courts', 'courts_footnote'] if rank in COURT.values() else []
        page = first_page.get(('card', k))
        if page is None: raise SystemExit(f'Golden Serpent: no booklet page matched for {k}')
        out_cards.append({'card': k, 'heading': c['heading'], 'subtitle': c['subtitle'], 'page': page, 'paragraphs': c['paragraphs'],
                          'booklet_extra': extras.get(('card', k), []), 'notes': [s for s in shared if s in notes] + ['intro']})
    out_notes = {}
    for k, n in notes.items():
        out_notes[k] = {'heading': n['heading'], 'source': 'owner', 'page': first_page.get(('note', 'courts' if k == 'courts_footnote' else k), 0),
                        'paragraphs': n['paragraphs'], 'booklet_extra': extras.get(('note', k), [])}
    out_notes['intro'] = {'heading': 'The artist\'s introduction (booklet)', 'source': 'booklet', 'page': intro[0][0] if intro else 0,
                          'paragraphs': [f'{t}' for p, t in intro], 'pages': [p for p, t in intro], 'booklet_extra': []}
    return {'deck': 'Tarot of the Golden Serpent', 'cards': out_cards, 'notes': out_notes,
            'source_note': "The deck author's own words, from the owner's copy of the deck and booklet, for private use."}


if __name__ == '__main__':
    owner, booklet, out = sys.argv[1:4]
    data = build(owner, booklet)
    with open(out, 'w', encoding='utf-8') as f: json.dump(data, f, ensure_ascii=False, indent=1)
    ex = {c['card']: len(c['booklet_extra']) for c in data['cards'] if c['booklet_extra']}
    print(f"Golden Serpent: {len(data['cards'])}/78 cards; subtitles {sum(1 for c in data['cards'] if c['subtitle'])}; "
          f"shared notes {sorted(data['notes'])}; booklet-only passages per card {ex or 'none'}")
