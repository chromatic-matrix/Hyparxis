"""Joins the oracle deck's meanings (treasury/deck/meanings_*.json) into the app's file. Usage: build_meanings.py <deck dir> <out json>
APART: cards kept out of readings (owner, 24 Dec 2026). 'title' = the deck's own title or signature cards, still shown; 'tarot' = cards whose title is a tarot card's
name ("There shouldnt be tarot cards in the oracle deck"), taken out of the deck; the picture is kept and listed apart, since nothing is to be lost."""
import json, glob, sys
src, out = sys.argv[1:3]
APART = {'c0187': 'title', 'c0477': 'title', 'c0663': 'title', 'c0172': 'tarot', 'c0412': 'tarot', 'c0600': 'tarot', 'c0719': 'tarot'}
cards = {}
for f in sorted(glob.glob(f'{src}/meanings_*.json')):
    for m in json.load(open(f)): cards[m['id']] = m
titles = json.load(open(f'{src}/book_titles.json')); used = set(); res = {}
for i, m in cards.items():
    s = [{'book': x['book'], 'page': str(x.get('page', '')).replace('p.None', 'page not recorded')} for x in (m.get('sources') or []) if isinstance(x, dict) and x.get('book') in titles]
    used |= {x['book'] for x in s}
    res[i] = {'group': m.get('group', 'Other'), 'sub': m.get('sub', ''), 'keys': (m.get('keys') or [])[:5], 'meaning': m.get('meaning', ''), 'light': m.get('light', ''), 'shadow': m.get('shadow', ''), 'ask': m.get('ask', ''), 'sources': s, 'basis': m.get('basis', 'general')}
json.dump({'cards': res, 'books': {b: titles[b] for b in sorted(used)}, 'apart': APART}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(res), 'cards,', len(APART), 'kept apart,', len(res) - len(APART), 'in readings')
