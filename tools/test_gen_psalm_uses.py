"""Tests for tools/gen_psalm_uses.py and tools/gen_source_pairs.py on small invented fixtures (no real book is read).
Run: python3 -I tools/test_gen_psalm_uses.py"""
import importlib.util, json, os, sqlite3, tempfile, unittest
HERE = os.path.dirname(os.path.abspath(__file__))
def load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, name + '.py')); m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m
pu = load('gen_psalm_uses'); sp = load('gen_source_pairs')

def write(d, name, obj):
    with open(os.path.join(d, name), 'w', encoding='utf-8') as f: json.dump(obj, f)

RIVA = {'archive_id': 'ARCHIVE-BOOK-KAB-0008', 'title': 'Powers of the Psalms', 'author': 'Anna Riva', 'public_domain': False,
        'psalm_uses': [{'psalm': 4, 'numbering': 'KJV (Hebrew) numbering', 'purpose': 'alleviate insomnia', 'procedure': 'Read before sleep.', 'page': 'pdf 10'},
                       {'psalm': 1, 'numbering': 'KJV (Hebrew) numbering', 'purpose': 'diminish the strength of an enemy', 'procedure': 'Pray as needed.', 'page': 'pdf 9',
                        'ethics_flag': 'baneful/coercive: full record with cautions'},
                       {'psalm': 7, 'purpose': 'win a court case', 'procedure': 'Read it.', 'page': ''},
                       {'psalm': 9, 'purpose': 'punish him', 'procedure': 'Mix the powder into his food to poison him.', 'page': 'pdf 12', 'ethics_flag': 'baneful'}],
        'verse_uses': [{'psalm': 2, 'verses': '12', 'purpose': 'relieve tensions', 'page': 'pdf 9'}, {'verses': 'Numbers 12:13', 'purpose': 'fever', 'page': '1'}]}
KENT = {'archive_id': 'ARCHIVE-BOOK-KAB-0005', 'title': 'Master Book of Psalms', 'author': 'Jean Kent', 'public_domain': False,
        'spells': [{'name': 'Psalm 119 ALEPH (Eloeem Ahayay)', 'steps': ['For a person in shock: put salt under the tongue.', 'For a broken promise: write the psalm.'], 'page': '11',
                    'materials': 'none', 'timing': 'none stated'},
                   {'name': 'Psalm 20 working', 'purpose': 'court cases; insomnia', 'steps': ['Write the Psalm and carry it.'], 'page': '35', 'materials': 'paper',
                    'timing': 'none stated', 'pass_phrase': 'In the name of Yahweh I come'},
                   {'name': 'Kabbalistic cross', 'steps': ['x'], 'page': '9'}]}
SINGER = {'archive_id': 'ARCHIVE-BOOK-PDG-0020', 'title': 'Authorised Daily Prayer Book', 'public_domain': True,
          'tables': [{'id': 'psalms-of-the-week', 'title': 'Psalm the book appoints for each day of the week', 'columns': ["Book's day", "Weekday (app's identification)", 'Psalm', 'pdf page'],
                      'rows': [['First Day of the Week', 'Sunday', '24', '175'], ['the Sabbath Day', 'Saturday', '92', '181']]}]}
SWART = {'psalms': [{'psalm': 1, 'record': 'ARCHIVE-UPLD-2026C-01', 'uses': [
    {'purpose': 'Halt a haemorrhage', 'method': ['Write the first three verses', 'Hang it on the neck'], 'divine_name': 'El Chad', 'angels': [], 'timing': '', 'source_cited': 'Shimmush Tehillim', 'verses': '1-3', 'page': 'printed 33, pdf 53'},
    {'purpose': 'Seeking revenge', 'historical_only': True, 'method': [], 'note': 'harms or coerces a person; method deliberately omitted', 'source_cited': 'x', 'verses': '5', 'page': 'printed 42, pdf 62'}]}]}

class PsalmUses(unittest.TestCase):
    def setUp(self):
        self.t = tempfile.mkdtemp(); self.rd = os.path.join(self.t, 'records'); os.mkdir(self.rd)
        for r in (RIVA, KENT, SINGER): write(self.rd, r['archive_id'] + '.json', r)
        write(self.t, 'swart.json', SWART); self.db = os.path.join(self.t, 'core.sqlite')
        con = sqlite3.connect(self.db)
        con.execute('CREATE TABLE daily_practice(id TEXT, archive_id TEXT, section TEXT, title TEXT, purpose TEXT, page TEXT)')
        con.execute("INSERT INTO daily_practice VALUES ('DP-1','ARCHIVE-BOOK-KAB-0008','psalm_uses','Psalm 4: alleviate insomnia','','10')"); con.commit(); con.close()
        self.rows, self.stats, self.week = pu.build(self.rd, os.path.join(self.t, 'swart.json'), self.db, quiet=True)
        self.by = {(r['psalm'], r['need']): r for r in self.rows}

    def test_rows_and_books(self):
        self.assertIn((4, 'alleviate insomnia'), self.by); self.assertIn((2, 'relieve tensions'), self.by)
        self.assertNotIn((7, 'win a court case'), self.by)                       # no page: dropped, never guessed
        self.assertFalse(any('fever' == r['need'] for r in self.rows))          # a verse use naming no psalm is not a psalm use
        self.assertFalse(any('cross' in r['need'].lower() for r in self.rows))   # a Kent spell not named for a psalm
        self.assertEqual(self.by[(2, 'relieve tensions')]['verses'], 'v. 12')

    def test_need_kept_and_families(self):
        r = self.by[(4, 'alleviate insomnia')]; self.assertEqual(r['families'], ['sleep and dreams'])
        k = self.by[(20, 'court cases; insomnia')]; self.assertEqual(set(k['families']), {'court and justice', 'sleep and dreams'})
        self.assertEqual(k['names'], ['In the name of Yahweh I come'])
        a = self.by[(119, 'a person in shock; a broken promise')]; self.assertEqual(a['verses'], 'section ALEPH')   # need from the steps' own "For ...:"
        self.assertEqual(pu.families('zzz'), ['other'])

    def test_flags_and_builders_limit(self):
        e = self.by[(1, 'diminish the strength of an enemy')]; self.assertEqual(e['flagged'], 1); self.assertEqual(e['steps'], ['Pray as needed.'])
        p = self.by[(9, 'punish him')]; self.assertEqual(p['flagged'], 1); self.assertEqual(p['steps'], []); self.assertIn('poisons', p['withheld_note'])
        s = self.by[(1, 'Seeking revenge')]; self.assertEqual(s['flagged'], 1); self.assertIn('no method', s['withheld_note'])
        h = self.by[(1, 'Halt a haemorrhage')]; self.assertEqual(h['flagged'], 0); self.assertEqual(h['names'], ['El Chad']); self.assertEqual(h['archive_id'], 'ARCHIVE-UPLD-2026C-01')

    def test_table_link_and_weekday(self):
        con = sqlite3.connect(self.db)
        self.assertEqual(con.execute('SELECT count(*) FROM psalm_use').fetchone()[0], len(self.rows))
        self.assertEqual(con.execute("SELECT dp_id FROM psalm_use WHERE psalm=4").fetchone()[0], 'DP-1')
        self.assertEqual(con.execute("SELECT families FROM psalm_use WHERE psalm=20").fetchone()[0], 'court and justice,sleep and dreams')
        self.assertEqual(con.execute("SELECT psalm, book_day, page FROM psalm_weekday WHERE weekday='Saturday'").fetchone(), (92, 'the Sabbath Day', '181'))
        self.assertEqual(len(set(r['id'] for r in self.rows)), len(self.rows))

TAYLOR = {'archive_id': 'ARCHIVE-BOOK-PDG-0017', 'title': 'Mystical Hymns', 'public_domain': True, 'rituals': [
    {'name': 'Orphic Hymn 1: TO HECATE.', 'number': 1, 'title_printed': 'TO HECATE.', 'deity_or_power': 'HECATE', 'fumigation_printed': '', 'words': ['Einodian Hecate, Trivia, lovely dame, of earthly watery and celestial frame sepulchral saffron veil arrayed pleased with dark ghosts that wander through the shade persaea solitary goddess hail'], 'pages': 'txt lines 1-9'},
    {'name': 'Orphic Hymn 8: TO THE SUN.', 'number': 8, 'title_printed': 'TO THE SUN.', 'deity_or_power': 'THE SUN', 'fumigation_printed': 'THE FUMIGATION FROM FRANKINCENSE.', 'planet': 'Sun', 'words': ['Hear golden Titan'], 'pages': 'txt lines 10-20'},
    {'name': 'Taylor: a note', 'words': [], 'pages': '1'}]}
MASTROS = {'archive_id': 'ARCHIVE-BOOK-SOL-0046', 'title': 'Orphic Hymns Grimoire', 'public_domain': False, 'rituals': [
    {'name': 'Hymn 0: Mousaios', 'hymn_number': 0, 'deity': 'Mousaios', 'purpose': 'opening', 'pages': '30', 'steps': [], 'working_built_on_hymn': 'none stated', 'ethics_flag': ''},
    {'name': 'Hymn 1: Hekate', 'hymn_number': 1, 'deity': 'Hekate', 'purpose': 'gates', 'pages': '46-49', 'steps': ['Chant it.'], 'working_built_on_hymn': 'Spell to Open the Gates (below)', 'ethics_flag': ''},
    {'name': 'A Spell to Open the Gates', 'purpose': 'entry', 'pages': '47-49', 'steps': ['Light the candle.'], 'ethics_flag': ''},
    {'name': 'A Spell far away', 'purpose': 'x', 'pages': '300', 'steps': ['y'], 'ethics_flag': ''}]}
CRASH = {'archive_id': 'ARCHIVE-BOOK-SOL-0083', 'title': 'Crash Course', 'public_domain': False, 'rituals': [
    {'name': 'Orphic Hymn: To Hecate', 'words': ['Einodian Hecate, Trivia, lovely dame, of earthly watery and celestial frame sepulchral saffron veil arrayed pleased with dark ghosts that wander through the shade persaea solitary goddess hail'], 'pages': '13'},
    {'name': 'Orphic Hymn: To Something Else', 'words': ['entirely different words written here about nothing whatsoever that matches anything printed elsewhere in these little fixtures today friends always'], 'pages': '14'}]}

class SourcePairs(unittest.TestCase):
    def test_pairs(self):
        t = tempfile.mkdtemp(); rd = os.path.join(t, 'r'); os.mkdir(rd)
        for r in (TAYLOR, MASTROS, CRASH): write(rd, r['archive_id'] + '.json', r)
        db = os.path.join(t, 'core.sqlite'); con = sqlite3.connect(db)
        con.execute('CREATE TABLE daily_practice(id TEXT, archive_id TEXT, title TEXT)')
        con.executemany('INSERT INTO daily_practice VALUES (?,?,?)', [('DP-T1', 'ARCHIVE-BOOK-PDG-0017', 'Orphic Hymn 1: TO HECATE.'), ('DP-C1', 'ARCHIVE-BOOK-SOL-0083', 'Orphic Hymn: To Hecate'),
                                                                         ('DP-C2', 'ARCHIVE-BOOK-SOL-0083', 'Orphic Hymn: To Something Else')])
        con.execute('CREATE TABLE ritual(id TEXT, name TEXT)'); con.execute("INSERT INTO ritual VALUES ('MR-1','Orphic Hymn 1: TO HECATE.')"); con.commit(); con.close()
        items, pairs, stats = sp.build(rd, db, quiet=True)
        hp = [p for p in pairs if p[6] == 'pair']
        self.assertEqual([(p[2], p[4]) for p in hp], [('hymn:1', 'hymn:1')])          # 8 only in Taylor, 0 only in Mastros: unpaired
        self.assertIn('same hymn number (1)', hp[0][5]); self.assertIn('Hekate', hp[0][5])
        self.assertEqual(stats['Mastros hymns unpaired'], 1); self.assertEqual(stats['Taylor hymns unpaired'], 1)
        st = [p for p in pairs if p[6] == 'same_text']; self.assertEqual([(p[2], p[4]) for p in st], [('DP-T1', 'DP-C1')])
        con = sqlite3.connect(db)
        w = con.execute("SELECT number, details FROM paired_text WHERE kind='working'").fetchall()
        self.assertEqual(len(w), 1); self.assertEqual(w[0][0], 1); self.assertIn('within its pages', w[0][1])   # the far-away spell is not attached
        self.assertEqual(con.execute("SELECT rit_id, dp_id, planet FROM paired_text WHERE archive_id='ARCHIVE-BOOK-PDG-0017' AND number=1").fetchone(), ('MR-1', 'DP-T1', ''))
        self.assertEqual(con.execute("SELECT planet, incense FROM paired_text WHERE number=8").fetchone(), ('Sun', 'THE FUMIGATION FROM FRANKINCENSE.'))

if __name__ == '__main__':
    unittest.main()
