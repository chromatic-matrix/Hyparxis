"""Tests for tools/gen_mined_items.py on invented records (no book data). Run: python3 -I tools/test_gen_mined_items.py"""
import json, os, sqlite3, sys, tempfile, unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_mined_items as g

REC = {'archive_id': 'ARCHIVE-BOOK-TST-0002', 'title': 'An Invented Compendium', 'status': 'complete', 'public_domain': False,
       'correspondences': [{'entity': 'Mars', 'key': 'metal', 'value': 'iron', 'page': '12'}],
       'names': [{'name': 'Testael', 'kind': 'angel', 'role': 'angel of Venus', 'page': 'pdf p. 40'},
                 {'name': 'Cogitor', 'kind': 'spirit', 'role': 'compels', 'page': '41', 'ethics_flag': 'coercive'}],
       'timing_rules': [{'rule': 'Curse an enemy in the hour of Saturn', 'applies_to': 'curse', 'page': '50'},
                        {'rule': 'Bless the house in the hour of Jupiter', 'applies_to': 'blessing', 'page': '51'}],
       'tables': [{'name': 'Metals', 'columns': ['planet', 'metal'], 'rows': [['Mars', 'iron'], ['Sun', 'gold']], 'page': '60'}],
       'materia': [{'item': 'Rosemary', 'use': 'cleansing', 'page': '70'}],
       'disagreements': [{'topic': 'Colour of East', 'positions': [{'source': 'Dee', 'position': 'red'}, {'source': 'Golden Dawn', 'position': 'yellow'}], 'page': '8'},
                         'A plain sentence the reader wrote about a disagreement between two editions.'],
       'source_texts': [{'name': 'Call 9', 'text': 'Cursed are they whose iniquities they are.', 'words_status': 'verbatim PD', 'page': '258'}]}
EXCLUDED = {'archive_id': 'ARCHIVE-BOOK-BAR-0007', 'title': 'Left out', 'names': [{'name': 'Never', 'page': '1'}]}


class MinedItems(unittest.TestCase):
    def setUp(self):
        self.d = tempfile.mkdtemp()
        for r in (REC, EXCLUDED):
            with open(os.path.join(self.d, r['archive_id'] + '.json'), 'w') as f: json.dump(r, f)
        self.core = os.path.join(self.d, 'core.sqlite')

    def rows(self):
        db = sqlite3.connect(self.core)
        out = db.execute('SELECT b.archive_id, i.kind, i.name, i.text, i.page, i.flags, i.flag_reason FROM mined_item i JOIN mined_book b ON b.book = i.book ORDER BY i.id').fetchall()
        db.close(); return out

    def test_every_kind_one_row_each_excluded_left_out(self):
        st = g.build(self.d, self.core, ['ARCHIVE-BOOK-BAR-0007'], quiet=True)
        r = self.rows()
        self.assertEqual({x[0] for x in r}, {'ARCHIVE-BOOK-TST-0002'})
        self.assertEqual(st['rows'], 10); self.assertEqual(st['books'], 1)
        by = {(x[1], x[2]): x for x in r}
        self.assertEqual(by[('correspondence', 'Mars')][3], 'metal: iron')
        self.assertEqual(by[('name', 'Testael')][4], '40', 'the pdf page is kept short')
        self.assertIn('planet | metal', by[('table', 'Metals')][3]); self.assertIn('Mars | iron', by[('table', 'Metals')][3])
        self.assertEqual(by[('materia', 'Rosemary')][3], 'use: cleansing')

    def test_disagreements_keep_every_side_with_its_source(self):
        g.build(self.d, self.core, [], quiet=True)
        d = [x for x in self.rows() if x[1] == 'disagreement']
        self.assertEqual(len(d), 2)
        self.assertEqual(d[0][2], 'Colour of East'); self.assertEqual(d[0][3].split('\n'), ['Dee: red', 'Golden Dawn: yellow'])
        self.assertTrue(d[1][2].startswith('A plain sentence'))

    def test_one_flag_rule(self):
        g.build(self.d, self.core, [], quiet=True)
        f = {x[2]: (x[5], x[6]) for x in self.rows()}
        self.assertIn('flagged', f['Cogitor'][0], "a record's ethics flag on any item")
        self.assertIn('flagged', f['curse'][0], 'the word rule on a timing rule')
        self.assertNotIn('flagged', f['blessing'][0])
        self.assertNotIn('flagged', f['Call 9'][0], 'a quoted text is judged only by its ethics flag')
        self.assertIn('public domain', f['Call 9'][0])

    def test_full_text_search_and_counts(self):
        g.build(self.d, self.core, [], quiet=True)
        db = sqlite3.connect(self.core)
        hit = db.execute("SELECT i.name FROM mined_item_fts f JOIN mined_item i ON i.id = f.docid WHERE mined_item_fts MATCH 'iron'").fetchall()
        self.assertEqual(sorted(h[0] for h in hit), ['Mars', 'Metals'])
        self.assertEqual(dict(db.execute('SELECT kind, n FROM mined_item_count').fetchall())['timing'], 2)
        db.close()

    def test_trimmed_only_when_too_large(self):
        long = dict(REC, source_texts=[{'name': 'Long', 'text': 'word ' * 400, 'page': '9'}])
        with open(os.path.join(self.d, REC['archive_id'] + '.json'), 'w') as f: json.dump(long, f)
        st = g.build(self.d, self.core, [], quiet=True)
        self.assertFalse(st['trimmed'])
        st = g.build(self.d, self.core, [], quiet=True, max_mb=0.0001)
        self.assertTrue(st['trimmed'])
        t = [x[3] for x in self.rows() if x[2] == 'Long'][0]
        self.assertTrue(t.endswith('... (more on p. 9)')); self.assertLess(len(t), g.TRIM + 40)


if __name__ == '__main__':
    unittest.main()
