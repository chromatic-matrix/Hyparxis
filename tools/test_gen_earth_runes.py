"""Tests for tools/gen_geomancy_earth.py and tools/gen_rune_builder.py: helpers, a missing record, and the real records DIV-0011 and NOR-0003
when present (run: python3 -I tools/test_gen_earth_runes.py [RECORDS_DIR])."""
import json, os, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_geomancy_earth as g
import gen_rune_builder as r
bad = 0
def check(c, msg):
    global bad
    if not c: bad += 1; print('FAIL', msg)

# the app's reading of a verdict's wording (used only to mark where sources differ)
check(g.polarity('Very bad: red, vice') == 'U', 'very bad')
check(g.polarity('Boy, yellow, beardless, inconsiderate; good rather than bad') == 'F', 'good rather than bad')
check(g.polarity('A girl, pretty face; not very good') == 'U', 'not very good')
check(g.polarity('Evil in all that is good, good in all that is evil') == 'M', 'mixed')
check(g.polarity('Evil in most questions except war or love') == 'U', 'exception kept apart')
check(g.polarity('Way, street; neither good nor bad') == 'N', 'neither')
check(g.polarity('Indifferent; congregation') == 'N', 'indifferent')
check(g.houses_in('favorable in the first, fifth, sixth, and eleventh houses') == [1, 5, 6, 11], 'house ordinals')

tmp = tempfile.mkdtemp()
check(g.build(tmp, [os.path.join(tmp, 'a.json')]) is None and json.load(open(os.path.join(tmp, 'a.json'))) == {'missing': True}, 'geomancy: missing record')
check(r.build(tmp, [os.path.join(tmp, 'b.json')]) is None and json.load(open(os.path.join(tmp, 'b.json'))) == {'missing': True}, 'runes: missing record')

RD = sys.argv[1] if len(sys.argv) > 1 else '/home/claude/archive/mining/records/agent'
if os.path.exists(os.path.join(RD, g.ID + '.json')):
    o = g.build(RD, [os.path.join(tmp, 'g.json')])
    check([f['name'] for f in o['figures']] == g.FIGS, 'sixteen figures in order')
    check(len(o['rules']) == 49 and len(o['sigils']) == 44 and len(o['houses']) == 12, 'rules, sigils, houses')
    check(all(f['pages'] for f in o['figures']) and all(x['page'] for x in o['rules']), 'every figure and rule has a page')
    check(all(s['description'] and s['page'] for s in o['sigils']), 'sigils described with a page')
    ru = next(f for f in o['figures'] if f['name'] == 'Rubeus')
    check(next(c for c in ru['compare'] if c['field'].startswith('Verdict'))['differs'], 'Rubeus: the sources differ on the verdict')
    check(any(x['talisman'] for x in o['others']['Rubeus']), 'Rubeus: the talisman source is there')
    check(sorted(o['exaltation'].values()).count(1) == 2 and len(o['exaltation']) == 14, 'exaltation houses')
    check({e['element']: e['god_name'] for e in o['elements']} == {'Fire': 'ALHIM', 'Air': 'YHVH', 'Water': 'AL', 'Earth': 'ADNI'}, 'element names')
if os.path.exists(os.path.join(RD, r.ID + '.json')):
    o = r.build(RD, [os.path.join(tmp, 'r.json')])
    check([x['n'] for x in o['runes']] == list(range(1, 25)) and len({x['name'] for x in o['runes']}) == 24, '24 runes, unique names')
    check(all(x['song'] and x['song_page'] for x in o['runes']), 'every rune has its song and page')
    check({x['name'] for x in o['runes'] if len(x['song']) == 4} == {'uruz', 'ansuz', 'isa', 'eihwaz', 'ehwaz', 'othila'}, 'four-line songs as the record says')
    flagged = {p['id'] for p in o['helm_presets'] if p['flag']}
    check(flagged == {'galdrabok3', 'galdrabok6', 'galdrabok12', 'galdrabok16'}, 'flagged helms: %s' % flagged)
    check({p['id'] for p in o['helm_presets'] if p['drawable']} == {'simplest', 'timetravel'}, 'only the helms described in enough words are drawable')
    haz = {x['name'] for x in o['rites'] if x['hazard']}
    check(not any(p['name'] in haz for p in o['practices']), 'no hazard rite among the practices')
print('PASS' if not bad else 'FAILED %d' % bad); sys.exit(1 if bad else 0)
