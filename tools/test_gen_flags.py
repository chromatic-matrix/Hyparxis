"""Tests for tools/gen_flags.py and the shared rule in tools/harm_rules.py, on invented records (no book data). Run: python3 -I tools/test_gen_flags.py"""
import json, os, sqlite3, sys, tempfile, unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_flags as g
import harm_rules as h
import gen_daily_practice as dp


def make_core(path):
    db = sqlite3.connect(path)
    db.execute('CREATE TABLE ritual(id TEXT PRIMARY KEY, name TEXT, family TEXT, layer TEXT, timing TEXT, text_status TEXT, record TEXT)')
    db.execute('CREATE TABLE book_table(archive_id TEXT, tid TEXT, seq INT, title TEXT, page TEXT, book TEXT, cols TEXT, rows TEXT, nrows INT, rights TEXT)')
    db.execute('CREATE TABLE mined(archive_id TEXT, section TEXT, body TEXT)')
    rites = [('MR-TST-0001-01', 'Vengeance sigil on a thief', 'From your books · Thaumaturgy'),
             ('MR-TST-0001-02', 'Ward against curses', 'From your books · Protection'),
             ('MR-TST-0001-03', 'A quiet blessing', 'From your books · Devotion'),
             ('MR-TST-0001-04', 'Reviewed working', 'From your books · Other'),
             ('MR-TST-0001-05', 'Filed already', 'Baneful / coercive (cautions)')]
    for rid, name, fam in rites: db.execute('INSERT INTO ritual VALUES (?,?,?,?,?,?,?)', (rid, name, fam, '', '', '', json.dumps({'name': name})))
    db.execute('INSERT INTO ritual VALUES (?,?,?,?,?,?,?)', ('RIT-900', 'Catalogue rite', 'Pentagram', 'GD', '', '', json.dumps({'name': 'Catalogue rite', 'objective': 'to compel him to obey', 'steps': ['Stand.']})))
    db.execute('INSERT INTO ritual VALUES (?,?,?,?,?,?,?)', ('RIT-901', 'Banishing', 'Pentagram', 'GD', '', '', json.dumps({'name': 'Banishing', 'objective': 'clear the room', 'steps': ['Trace.'], 'closing': 'without causing harm to any'})))
    cols = ['name', 'chapter', 'purpose_category', 'purpose', 'steps', 'summary', 'page', 'withheld', 'ethics_flag']
    rows = [['Make him return', 'Love Spells', 'Love Spells', 'make him return to you', '', 'Burn a candle', '12', '', ''],
            ['Rosemary wash', 'Cleansing Spells', 'Cleansing Spells', 'cleanse the home', '', 'Wash the floor', '13', '', ''],
            ['Dominate a rival', 'Domination Spells', 'Domination Spells', 'win', '', 'Write the name', '14', '', '']]
    db.execute('INSERT INTO book_table VALUES (?,?,?,?,?,?,?,?,?,?)', (g.SPELLS_ID, '0', 0, 'Spells', '', 'Illes', json.dumps(cols), json.dumps(rows), 3, ''))
    db.execute('INSERT INTO mined VALUES (?,?,?)', ('X', 'spells', json.dumps({'name': 'Curse jar', 'purpose': 'curse an enemy', 'page': 3})))
    db.execute('INSERT INTO mined VALUES (?,?,?)', ('X', 'practices', json.dumps({'name': 'Breath count', 'purpose': 'calm', 'page': 4})))
    db.execute('INSERT INTO mined VALUES (?,?,?)', ('X', 'correspondences', json.dumps({'entity': 'Mars', 'key': 'use', 'value': 'curse', 'page': 5})))
    db.commit(); db.close()


def make_records(d):
    rec = {'archive_id': 'ARCHIVE-BOOK-TST-0001', 'title': 'Test book', 'rituals': [
        {'name': 'Vengeance sigil on a thief', 'purpose': 'take vengeance on a thief', 'steps': ['Draw the sigil.']},
        {'name': 'Ward against curses', 'purpose': 'protection against curses and the evil eye', 'steps': ['Hang it.']},
        {'name': 'A quiet blessing', 'purpose': 'bless the house', 'steps': ['Pray.']},
        {'name': 'Reviewed working', 'purpose': 'an ordinary aim', 'steps': ['Do it.']},
        {'name': 'Filed already', 'purpose': 'something', 'steps': ['x'], 'ethics_flag': 'baneful'}]}
    with open(os.path.join(d, 'ARCHIVE-BOOK-TST-0001.json'), 'w') as f: json.dump(rec, f)


class FlagTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.mkdtemp(); self.rdir = os.path.join(self.tmp, 'records'); os.makedirs(self.rdir)
        make_records(self.rdir); self.core = os.path.join(self.tmp, 'core.sqlite'); make_core(self.core)
        self.rev = os.path.join(self.tmp, 'reviews.json')
        with open(self.rev, 'w') as f: json.dump({'ARCHIVE-BOOK-TST-0001::Reviewed working': {'ethics_flag': 'coercive'}}, f)

    def flags(self):
        db = sqlite3.connect(self.core); out = dict((r[0], (r[1], r[2])) for r in db.execute('SELECT id, flagged, flag_reason FROM ritual')); db.close(); return out

    def test_one_rule_shared(self):
        self.assertIs(dp.is_harmful, h.is_harmful)
        self.assertIs(dp.HARM_AIM, h.HARM_AIM)

    def test_rites_flagged_by_words_record_review_and_family(self):
        r = g.build(self.rdir, self.core, self.rev, quiet=True); f = self.flags()
        self.assertEqual(f['MR-TST-0001-01'][0], 1); self.assertIn('vengeance', f['MR-TST-0001-01'][1])
        self.assertEqual(f['MR-TST-0001-02'][0], 0, 'protective mention does not count')
        self.assertEqual(f['MR-TST-0001-03'][0], 0)
        self.assertEqual(f['MR-TST-0001-04'][0], 1, 'the review flag counts')
        self.assertEqual(f['MR-TST-0001-05'][0], 1)
        self.assertEqual(f['RIT-900'][0], 1, 'a catalogue rite is judged on its stored record')
        self.assertEqual(f['RIT-901'][0], 0, '"without causing harm" is a negation')
        self.assertEqual(r['rituals'], 4)

    def test_spells_and_mined(self):
        r = g.build(self.rdir, self.core, self.rev, quiet=True)
        db = sqlite3.connect(self.core); items = dict(((s, k), w) for s, k, w in db.execute('SELECT scope, key, reason FROM flagged_item')); db.close()
        self.assertIn(('spell', 'Make him return|12'), items)
        self.assertIn(('spell', 'Dominate a rival|14'), items)
        self.assertNotIn(('spell', 'Rosemary wash|13'), items)
        self.assertEqual([k for s, k in items if s == 'mined'], ['1'], 'only the spells and practices sections, and only the curse')
        self.assertEqual((r['spells'], r['mined']), (2, 1))

    def test_idempotent(self):
        a = g.build(self.rdir, self.core, self.rev, quiet=True); b = g.build(self.rdir, self.core, self.rev, quiet=True)
        self.assertEqual(a, b)


if __name__ == '__main__':
    unittest.main()
