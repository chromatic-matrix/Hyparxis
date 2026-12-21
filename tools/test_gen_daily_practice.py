"""Tests for tools/gen_daily_practice.py on a small invented fixture (no real book is read).
Checks: classification by the entry's words and the record's section, "unclear" instead of a guess, harmful and coercive workings
flagged and kept in full but never offered (and protective ones unflagged), the adult and withheld flags, the plain safety rules, single pages, the 15-word quotation
rule for in-copyright books, one copy of a .v3 record, and the table written. Run: python3 -I tools/test_gen_daily_practice.py"""
import json, os, sqlite3, sys, tempfile, unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_daily_practice as g

def row(sec, it, pd=False):
    r, v = g.classify(sec, it, pd)
    assert r == 'row', (r, v)
    return v

class Classify(unittest.TestCase):
    def test_kinds_and_families(self):
        v = row('practices', {'name': 'Fourfold breath', 'type': 'breath', 'steps': ['Breathe in to a count of four, hold for four, out for four.'], 'duration': '5 minutes', 'page': '12'})
        self.assertEqual((v['kind'], v['family'], v['length_min']), ('breath', 'fourfold and rhythmic', 5))
        v = row('practices', {'name': 'Morning affirmation of gratitude', 'type': 'exercise', 'steps': ['On waking say: I am grateful for this day.'], 'page': '3'})
        self.assertEqual((v['kind'], v['family']), ('affirmation', 'gratitude')); self.assertIn('morning', v['time_of_day'])
        v = row('rituals', {'name': 'Prayer at sunrise to the Sun', 'category': 'devotion', 'steps': ['Face east and say the prayer.'], 'pages': '40-41'})
        self.assertEqual((v['kind'], v['family']), ('prayer', 'sunrise')); self.assertIn('Sun', v['planet'])
        v = row('rituals', {'name': 'Thursday petition', 'category': 'devotion', 'purpose': 'ask Jupiter for good counsel', 'steps': ['Recite on Thursday.'], 'pages': '9'})
        self.assertEqual(v['planet'], 'Jupiter'); self.assertEqual(v['weekday'], 'Thursday')
        v = row('spells', {'name': 'Salt threshold', 'purpose_category': 'protection', 'purpose': 'protect the home', 'steps': ['Sprinkle salt at the door.'], 'page': '7'})
        self.assertEqual((v['kind'], v['family']), ('spell', 'protection'))
        v = row('practices', {'name': 'New Moon visualisation', 'type': 'visualisation', 'steps': ['Picture the crescent.'], 'page': '5'})
        self.assertEqual((v['kind'], v['family'], v['lunar_phase']), ('meditation', 'visualisation', 'new'))

    def test_unclear_not_guessed(self):
        v = row('practices', {'name': 'Lesson 4', 'type': 'other', 'steps': ['Note what you see.'], 'page': '8'})
        self.assertEqual((v['kind'], v['family']), ('unclear', 'unclear'))
        v = row('practices', {'name': 'Breath exercise', 'type': 'breath', 'steps': ['Breathe.'], 'page': '8'})
        self.assertEqual((v['kind'], v['family']), ('breath', 'unclear'))

    def test_not_daily_practice(self):
        self.assertEqual(g.classify('rituals', {'name': 'Evocation of a spirit', 'category': 'evocation', 'steps': ['Call him.'], 'pages': '1'})[0], 'skip')
        self.assertEqual(g.classify('spells', {'name': 'Lucky coin', 'purpose_category': 'luck', 'purpose': 'win money', 'steps': ['Carry a coin.'], 'page': '1'})[0], 'skip')
        self.assertEqual(g.classify('practices', {'name': 'Read chapter one', 'type': 'study', 'steps': ['Read it.'], 'page': '1'})[0], 'skip')

class Harm(unittest.TestCase):
    """Owner's ruling, 16 Dec 2026: harmful and coercive workings are rows, shown in full with cautions, flagged and never offered."""
    def flagged(self, sec, it, words=None):
        r, v = g.classify(sec, it); self.assertEqual(r, 'row', it['name'])
        self.assertEqual((v['flagged'], v['offer']), (1, 0), it['name']); self.assertTrue(v['flag_reason'])
        if words: self.assertIn(words, v['flag_reason'])
        return v
    def test_flagged_not_left_out(self):
        v = self.flagged('spells', {'name': 'Curse of the black candle', 'purpose_category': 'other', 'steps': ['Light it.'], 'page': '1'}, 'Curse')
        self.assertEqual((v['kind'], v['family'], v['steps']), ('spell', 'unclear', ['Light it.']))   # kept in full, not skipped for its family
        v = self.flagged('spells', {'name': 'Sweet jar', 'purpose_category': 'love', 'purpose': 'make him love you again', 'steps': ['Fill a jar.'], 'page': '1'})
        self.assertTrue(v['flag_reason'].startswith('its own words aim at harming or compelling a person: make him love'))
        v = self.flagged('rituals', {'name': 'Tongue binding', 'category': 'binding', 'steps': ['Tie a knot.'], 'pages': '2'})
        self.assertEqual((v['kind'], v['steps']), ('working', ['Tie a knot.']))
        v = self.flagged('rituals', {'name': 'Psalm for victory', 'category': 'thaumaturgy', 'purpose': 'destroy your enemy', 'steps': ['Recite.'], 'pages': '3'}, 'destroy your enemy')
        self.assertEqual(v['kind'], 'prayer')                                                     # kind worked out as for any item
        self.flagged('spells', {'name': 'Rite', 'purpose_category': 'protection', 'purpose': 'protect', 'steps': ['Bind her so she cannot leave.'], 'page': '4'})
        v = self.flagged('rituals', {'name': 'Protection rite', 'category': 'protection', 'ethics_flag': 'baneful/coercive: full record with cautions', 'cautions': ['Aimed at a person.'], 'steps': ['x'], 'pages': '5'})
        self.assertEqual(v['flag_reason'], 'the record marks it baneful or coercive'); self.assertIn('Aimed at a person.', v['safety_notes'])
        v = self.flagged('rituals', {'name': 'Evocation to harm', 'category': 'evocation', 'ethics_flag': 'harmful to a person', 'steps': ['Call.'], 'pages': '6'})
        self.assertEqual((v['kind'], v['family']), ('working', 'unclear')); self.assertIn('its flag: harmful to a person', v['flag_reason'])
    def test_record_withheld_method_keeps_no_steps(self):
        v = self.flagged('rituals', {'name': 'Operation of Saturn', 'category': 'thaumaturgy', 'purpose': 'gain the favour of Saturn', 'cautions': ['Historical only.'],
                                     'withheld': 'physical-harm component: the sacrifice of a calf (pdf 67)', 'steps': ['Burn the incense.', 'Say the prayer.'], 'words': ['O Saturn'], 'pages': '67'})
        self.assertEqual((v['steps'], v['words']), ([], [])); self.assertIn('withheld', v['flags'])
        self.assertEqual(v['withheld_note'], 'Method withheld by the record: physical-harm component: the sacrifice of a calf (pdf 67)')
        self.assertEqual(v['purpose'], 'gain the favour of Saturn'); self.assertIn('Historical only.', v['safety_notes'])
    def test_builder_limit_in_flagged_steps(self):
        v = self.flagged('rituals', {'name': 'Attraction rite', 'category': 'love', 'ethics_flag': 'coercive', 'steps': ['Write the names.', 'Sacrifice the white cock.', 'Say the words.'], 'pages': '7'})
        self.assertEqual(v['steps'], ['Write the names.', 'Say the words.']); self.assertIn('kills or injures an animal', v['withheld_note'])
        v = self.flagged('spells', {'name': 'Love powder', 'purpose_category': 'love', 'purpose': 'make him love you by a powder put into his drink', 'steps': ['Grind the herbs.'], 'page': '8'})
        self.assertEqual(v['steps'], [])
    def test_offer_false_unflagged(self):
        v = row('practices', {'name': 'Long retention', 'type': 'breath', 'offer_as_practice': False, 'steps': ['Hold the breath long.'], 'page': '9'})
        self.assertEqual((v['flagged'], v['offer'], v['flag_reason']), (0, 0, ''))
        v = row('practices', {'name': 'Fourfold breath', 'type': 'breath', 'steps': ['Breathe in for four.'], 'page': '9'})
        self.assertEqual((v['flagged'], v['offer']), (0, 1))
    def test_protective_kept(self):
        v = row('spells', {'name': 'Hex-breaker bath', 'purpose_category': 'Cleansing Spells', 'purpose': 'remove a curse and protect against the evil eye', 'steps': ['Bathe in salt water.'], 'page': '6'})
        self.assertEqual(v['family'], 'cleansing')
        v = row('rituals', {'name': 'Psalm 91 for travellers', 'category': 'thaumaturgy', 'purpose': 'safe journey; no one shall harm him', 'steps': ['Recite Psalm 91.'], 'pages': '10'})
        self.assertEqual((v['kind'], v['family']), ('prayer', 'psalm by need'))

class Flags(unittest.TestCase):
    def test_adult(self):
        v = row('practices', {'name': 'Union practice', 'type': 'energy', 'steps': ['With a consenting partner, during intercourse, circulate the breath.'], 'page': '30'})
        self.assertIn('adult', v['flags'])
        v = row('practices', {'name': 'Purification week', 'type': 'meditation', 'steps': ['Abstain from sex and meat for seven days; meditate each morning.'], 'page': '31'})
        self.assertNotIn('adult', v['flags'])
    def test_withheld(self):
        v = row('rituals', {'name': 'Oath of the book', 'category': 'devotion', 'steps': ['Say the oath.', 'Prick your finger and sign with your own blood.', 'Close the book.'], 'pages': '50'})
        self.assertIn('withheld', v['flags']); self.assertEqual(v['steps'], ['Say the oath.', 'Close the book.']); self.assertTrue(v['safety_gentler'])
        self.assertNotIn('blood', json.dumps(v['steps']))
        v = row('practices', {'name': 'Scourging of the flesh', 'type': 'exercise', 'steps': ['Whip yourself nine times.'], 'page': '51'})
        self.assertIn('withheld', v['flags']); self.assertEqual(v['steps'], [])
    def test_safety_rules(self):
        v = row('practices', {'name': 'Breath retention', 'type': 'breath', 'steps': ['Inhale, then hold the breath as long as you can.'], 'page': '60'})
        self.assertEqual(v['safety_level'], 'demanding'); self.assertIn('breath-holding', v['safety_loads']); self.assertTrue(v['safety_not_for'].startswith('Common caution'))
        v = row('practices', {'name': 'Fast of three days', 'type': 'exercise', 'steps': ['Fast for three days before the working.'], 'page': '61'})
        self.assertIn('fasting', v['safety_loads']); self.assertEqual(v['safety_level'], 'demanding')
        v = row('practices', {'name': 'Kneeling meditation', 'type': 'meditation', 'steps': ['Kneel and be still.'], 'page': '62'})
        self.assertIn('knees', v['safety_loads'])
        v = row('practices', {'name': 'Quiet sitting', 'type': 'meditation', 'steps': ['Sit and watch the mind.'], 'page': '63'})
        self.assertEqual(v['safety_level'], '')
        v = row('practices', {'name': 'Cold bath', 'type': 'exercise', 'cautions': ['Not if your heart is weak.'], 'steps': ['Take a cold bath at dawn.'], 'page': '64'})
        self.assertIn('cold', v['safety_loads']); self.assertIn('From the record', v['safety_notes'])

class Text(unittest.TestCase):
    def test_pages(self):
        self.assertEqual(g.single_page('182-184'), '182'); self.assertEqual(g.single_page('printed 12-13 [pdf 30-31]'), '30'); self.assertEqual(g.single_page('pdf 7 (book 5)'), '7')
        self.assertEqual(g.single_page(''), ''); self.assertEqual(g.single_page('xii'), 'xii')
    def test_txt_lines(self):
        raw = 'txt lines 578-604 (HOW TO TEACH); txt lines 3027-3049 (NOTES)'
        self.assertEqual(g.txt_lines(raw), 'txt lines 578-604'); self.assertEqual(g.txt_lines('txt line 12'), 'txt line 12')
        self.assertEqual(g.txt_lines('44-45 (lines read from image)'), ''); self.assertEqual(g.txt_lines('pdf 7'), '')
        self.assertEqual(g.page_basis({}, raw), 'txt'); self.assertEqual(g.single_page(raw), '578')   # the id still hangs on the first number
    def test_quotation_rule(self):
        long = '"' + ' '.join(['word'] * 20) + '"'
        self.assertEqual(g.classify('practices', {'name': 'Prayer of the heart', 'type': 'devotion', 'steps': ['Say ' + long], 'page': '1'})[0], 'drop')
        self.assertEqual(g.classify('practices', {'name': 'Prayer of the heart', 'type': 'devotion', 'steps': ['Say ' + long], 'page': '1'}, True)[0], 'row')
    def test_minutes(self):
        self.assertEqual(g.minutes_of('Start with 10 minutes, increasing to half an hour'), 10); self.assertEqual(g.minutes_of('half an hour'), 30)
        self.assertEqual(g.minutes_of('One week'), None); self.assertEqual(g.minutes_of('ninety seconds'), None); self.assertEqual(g.minutes_of('90 seconds'), 2)

class CountAndTongues(unittest.TestCase):
    def test_count_and_saying(self):
        it = {'name': "Supplication of 'Ya Hayy, Ya Qayyum' (213 times)", 'category': 'devotion', 'page': '5',
              'steps': ["Recite 'Ya Hayy, Ya Qayyum' 1,000 times.", "Recite the supplication 'Allahumma ya Hayy ya man nusibat lahu ...' 213 times and ask."]}
        v = row('rituals', it)
        self.assertEqual(v['count'], 213)                                    # the name's count first; "1,000" is never read as 0
        self.assertEqual(v['saying'], 'Allahumma ya Hayy ya man nusibat lahu ...')   # the phrase quoted beside that same count
        self.assertEqual(g.count_of({}, ['say it 1,000 times']), 1000); self.assertEqual(g.count_of({'count': 0}, ['no number']), None)
        self.assertEqual(g.saying_of(7, "Chant 'IAO' (7 times)", ['Breathe first.']), 'IAO')
        self.assertEqual(g.saying_of(7, 'Chant seven times', ['Chant it 7 times.']), '')     # nothing quoted: no saying is made up
    def test_tongues_only_what_the_record_holds(self):
        sp = [{'slot': 'opening', 'language': 'Arabic (printed with transliteration)', 'opening_words': 'Bismi Allah al-Rahman', 'page': '3'},
              {'slot': 'waking thanks', 'language': 'Hebrew (translation in the book)', 'opening_words': 'I give thanks to You', 'page': '3'},
              {'slot': 'incipit', 'language': 'Latin', 'opening_words': 'Domine, exaudi', 'text': 'Domine, exaudi orationem meam', 'page': '3'},
              {'slot': 'calling', 'language': 'English (improvised)', 'opening_words': 'no fixed text given', 'page': '3'},
              {'slot': 'hymn', 'language': 'English', 'opening_words': 'Hail to thee', 'page': '3'},
              {'slot': 'name', 'language': 'Greek', 'opening_words': 'ΙΑΩ', 'page': '3'}]
        v = row('rituals', {'name': 'Prayer on waking', 'category': 'devotion', 'page': '3', 'steps': ['Say the words.'],
                            'words': ['שדי Shadai', 'Amen'], 'spoken': sp}, True)
        self.assertEqual(v['original'], ['שדי Shadai', 'incipit: Domine, exaudi orationem meam', 'name (opening words): ΙΑΩ'])
        self.assertEqual(v['translit'], ['opening (opening words): Bismi Allah al-Rahman'])
        self.assertEqual(v['english'], ['waking thanks (opening words): I give thanks to You', 'hymn (opening words): Hail to thee'])
        self.assertEqual(v['words'], ['Amen']); self.assertEqual(v['languages'], 'Hebrew,Arabic,Latin,Greek')
        v = row('rituals', {'name': 'Prayer of praise', 'category': 'devotion', 'page': '4', 'steps': ['Say it.'], 'words': ['Praise be']})
        self.assertEqual((v['original'], v['translit'], v['languages']), ([], [], ''))

class Build(unittest.TestCase):
    def test_build_table(self):
        with tempfile.TemporaryDirectory() as d:
            rec = {'archive_id': 'ARCHIVE-TEST-0001', 'title': 'An Invented Manual', 'author': 'A. Nobody', 'public_domain': False, 'status': 'complete',
                   'practices': [{'name': 'Evening review', 'type': 'meditation', 'steps': ['Before sleep review the day backwards.'], 'page': '21'},
                                 {'name': 'No page here', 'type': 'breath', 'steps': ['Breathe.']}],
                   'spells': [{'name': 'Curse jar', 'purpose_category': 'other', 'steps': ['x'], 'page': '2'}]}
            def put(name, obj):
                with open(os.path.join(d, name), 'w') as h: json.dump(obj, h)
            put('ARCHIVE-TEST-0001.json', dict(rec, status='draft', practices=rec['practices'][:1] * 2))   # the first pass: superseded by the complete .v3
            put('ARCHIVE-TEST-0001.v3.json', rec); put('ARCHIVE-TEST-0001.v3.part1.json', rec)          # a .part is a piece of the .v3: never read
            db = os.path.join(d, 'core.sqlite')
            rows, stats, left, _ = g.build(d, db, set(), quiet=True)
            self.assertEqual(len(rows), 2); self.assertEqual(stats['dropped: no page'], 1); self.assertEqual(sum(left.values()), 1)
            con = sqlite3.connect(db)
            self.assertEqual(con.execute('SELECT title, kind, flagged, offer, flag_reason FROM daily_practice WHERE flagged = 1').fetchall(),
                             [('Curse jar', 'spell', 1, 0, 'its own words aim at harming or compelling a person: Curse')])
            r = con.execute('SELECT kind, family, source_kind, page, rights, time_of_day FROM daily_practice WHERE flagged = 0').fetchall()
            self.assertEqual(con.execute('SELECT flagged, offer, flag_reason FROM daily_practice WHERE flagged = 0').fetchall(), [(0, 1, '')])
            self.assertEqual(con.execute('SELECT original, translit, english, languages, saying FROM daily_practice WHERE flagged = 0').fetchall(), [('[]', '[]', '[]', '', '')]); con.close()
            self.assertEqual(r, [('routine', 'evening review', 'from a book', '21', 'paraphrase', 'evening,bedtime')])

class StableIds(unittest.TestCase):
    """Since 1.07 (audit D-17) an id is the record, the section and the item's key: rewording a step keeps it, and the old id maps to it."""
    def build(self, d, steps):
        rec = {'archive_id': 'ARCHIVE-TEST-0009', 'title': 'Invented', 'status': 'complete',
               'practices': [{'name': 'Evening review', 'type': 'meditation', 'steps': steps, 'page': '21'},
                             {'name': 'Morning breath', 'id': 'P-7', 'type': 'breath', 'steps': ['Breathe in for four.'], 'page': '22'}]}
        with open(os.path.join(d, 'ARCHIVE-TEST-0009.json'), 'w') as h: json.dump(rec, h)
        db = os.path.join(d, 'core.sqlite'); rows, stats, _, _ = g.build(d, db, set(), quiet=True)
        con = sqlite3.connect(db); out = (dict(con.execute('SELECT title, id FROM daily_practice').fetchall()), dict(con.execute('SELECT old_id, new_id FROM daily_practice_id_map').fetchall())); con.close()
        return out
    def test_rewording_keeps_the_id_and_old_ids_map(self):
        with tempfile.TemporaryDirectory() as d:
            a, m1 = self.build(d, ['Before sleep review the day backwards.'])
            b, m2 = self.build(d, ['Before sleep, review the day backwards, slowly.'])
            self.assertEqual(a, b, 'a corrected step keeps the id')
            self.assertEqual(a['Evening review'], g.stable_id('ARCHIVE-TEST-0009', 'practices', 'evening review|21'))
            self.assertEqual(a['Morning breath'], g.stable_id('ARCHIVE-TEST-0009', 'practices', 'id:p-7'), "the record's own item id is the key")
            old = g.legacy_id('ARCHIVE-TEST-0009', 'Evening review', '21', ['Before sleep review the day backwards.'])
            self.assertEqual(m1[old], a['Evening review'], 'the id saved up to 1.06 maps to the new one')
            self.assertNotIn(old, m2, 'the map follows the current wording')

class ContentInOtherFields(unittest.TestCase):
    """Items whose content sits in another field than steps or words (1.01): picked up, and an item with none is left out and counted."""
    LONG = ' '.join(['word'] * 30)
    def test_conditions_description_and_quoted_text(self):
        v = row('divine_name_practices', {'name': 'Ya Hayy', 'count': 40, 'timing': 'every day', 'purpose': 'life', 'conditions': 'with salt; repeated in the heart', 'page': '5'})
        self.assertEqual(v['steps'], ['with salt; repeated in the heart']); self.assertFalse(v['empty'])
        v = row('practices', {'name': 'libation before the emblem', 'description': 'worshippers pour liquid before the symbols', 'page': '52'})
        self.assertEqual(v['steps'], ['worshippers pour liquid before the symbols'])
        pdtext = 'At the ending of the night\nThe voice was vibrated.\n\nSecond paragraph ' + self.LONG
        v = row('prayers', {'name': 'Formula', 'text': pdtext, 'status': 'verbatim PD (Golden Dawn paper, c.1890s)', 'page': '32'})
        self.assertEqual(len(v['steps']), 2); self.assertTrue(v['pd_item']); self.assertTrue(v['steps'][1].endswith('word'))
        v = row('prayers', {'name': 'Formula', 'text': pdtext, 'page': '32'})       # no public-domain mark in a book in copyright: the text is not taken
        self.assertEqual((v['steps'], v['empty']), ([], True))

    def test_words_marked_public_domain(self):
        it = {'name': 'Invocation of al-Latif', 'category': 'devotion', 'purpose': 'protection', 'words': [self.LONG], 'pages': '9'}
        self.assertEqual(row('rituals', it)['words'], [])                                                  # in copyright, over 15 words: dropped
        ok = dict(it, words_status='names and words exact; Arabic source text public domain, romanised as printed; English translation (c) 2026 not transcribed')
        v = row('rituals', ok); self.assertEqual(v['words'], [self.LONG]); self.assertTrue(v['pd_words'])
        mixed = dict(it, words_status="Greek words public domain; editors' English translation in copyright, restated in own words")
        self.assertEqual(row('rituals', mixed)['words'], [])                                               # a mixed status keeps the 15-word rule
        self.assertFalse(g.marked_pd('not public domain')); self.assertTrue(g.marked_pd('verbatim PD (Mathers, GD paper)'))

    def test_build_leaves_out_and_counts_empty(self):
        with tempfile.TemporaryDirectory() as d:
            rec = {'archive_id': 'ARCHIVE-TEST-0002', 'title': 'Invented', 'author': 'A. Nobody', 'public_domain': False,
                   'practices': [{'name': 'Evening review', 'type': 'meditation', 'steps': ['Review the day.'], 'page': '1'},
                                 {'name': 'Morning meditation', 'type': 'meditation', 'purpose': 'calm', 'page': '2'}],
                   'prayers': [{'name': 'Quoted prayer', 'text': 'O light ' + self.LONG, 'status': 'verbatim PD (old paper)', 'page': '3'}]}
            with open(os.path.join(d, 'ARCHIVE-TEST-0002.json'), 'w') as h: json.dump(rec, h)
            db = os.path.join(d, 'core.sqlite')
            rows, stats, _, _ = g.build(d, db, set(), quiet=True)
            self.assertEqual(sorted(r['title'] for r in rows), ['Evening review', 'Quoted prayer'])
            self.assertEqual(stats['left out: the record holds no steps and no words for it'], 1)
            con = sqlite3.connect(db)
            self.assertEqual(dict(con.execute('SELECT title, rights FROM daily_practice').fetchall()), {'Evening review': 'paraphrase', 'Quoted prayer': 'quoted public domain'})
            con.close()

class AppTranslations(unittest.TestCase):
    """The app's own translations (owner's ruling, 15 Dec 2026): merged into their own columns, never over the book's."""
    def base(self, **kw):
        r = dict(archive_id='ARCHIVE-TEST-0001', original=['יהוה רעי לא אחסר'], english=[], translit=[]); r.update(kw); return r
    def test_key_is_stable_and_follows_the_text(self):
        k = g.app_key('ARCHIVE-TEST-0001', ['a', 'b'])
        self.assertEqual(k, g.app_key('ARCHIVE-TEST-0001', ['a', 'b'])); self.assertTrue(k.startswith('ARCHIVE-TEST-0001:'))
        self.assertNotEqual(k, g.app_key('ARCHIVE-TEST-0001', ['a', 'c'])); self.assertNotEqual(k, g.app_key('ARCHIVE-TEST-0002', ['a', 'b']))
    def test_merge_and_never_over_the_book(self):
        r = self.base(); k = g.app_key(r['archive_id'], r['original'])
        tr = {k: {'english': "The LORD is my shepherd; I shall not want.", 'translit': None, 'basis': 'King James Version, Ps 23:1', 'confidence': 'high', 'note': ''}}
        self.assertTrue(g.apply_translation(r, tr))
        self.assertEqual((r['english_app'], r['translit_app'], r['app_basis']), ("The LORD is my shepherd; I shall not want.", '', 'King James Version, Ps 23:1'))
        b = self.base(english=['The book\'s English']); self.assertFalse(g.apply_translation(b, tr))
        self.assertEqual((b['english'], b['english_app'], b['app_note']), (['The book\'s English'], '', ''))   # the book's own English wins; nothing added
        c = self.base(original=['changed text']); self.assertFalse(g.apply_translation(c, tr)); self.assertEqual(c['english_app'], '')
    def test_names_only_low_and_unconfident(self):
        r = self.base(); k = g.app_key(r['archive_id'], r['original'])
        self.assertFalse(g.apply_translation(r, {k: {'english': None, 'translit': None, 'basis': None, 'confidence': None, 'note': 'names only; nothing to translate'}}))
        self.assertEqual((r['english_app'], r['app_basis'], r['app_note']), ('', '', 'names only; nothing to translate'))
        for conf in ('low', None):
            r = self.base(); self.assertFalse(g.apply_translation(r, {k: {'english': 'x', 'basis': 'translated for the app', 'confidence': conf, 'note': ''}}))
            self.assertEqual(r['english_app'], '')
    def test_build_writes_the_columns(self):
        with tempfile.TemporaryDirectory() as d:
            orig = 'ΧΕΡΝΙΠΤΟΜΑΙ'
            rec = {'archive_id': 'ARCHIVE-TEST-0003', 'title': 'An Invented Rite', 'author': 'A. Nobody', 'public_domain': True, 'status': 'complete',
                   'practices': [{'name': 'Morning prayer of washing', 'type': 'devotion', 'steps': ['Wash the hands and pray.'], 'words': [orig], 'page': '5'}]}
            with open(os.path.join(d, 'ARCHIVE-TEST-0003.json'), 'w') as h: json.dump(rec, h)
            tr = {g.app_key('ARCHIVE-TEST-0003', [orig]): {'english': 'I wash my hands in lustral water.', 'translit': 'cherniptomai', 'basis': 'translated for the app',
                                                           'confidence': 'high', 'note': 'One verb.'}}
            db = os.path.join(d, 'core.sqlite'); g.build(d, db, set(), quiet=True, translations=tr)
            con = sqlite3.connect(db)
            self.assertEqual(con.execute('SELECT english, english_app, translit_app, app_basis, app_note FROM daily_practice').fetchall(),
                             [('[]', 'I wash my hands in lustral water.', 'cherniptomai', 'translated for the app', 'One verb.')]); con.close()

class TranslationFile(unittest.TestCase):
    """The shipped file itself: well formed, no low confidence, counts in the header true, no email address."""
    def test_file(self):
        if not os.path.exists(g.TRANSLATIONS): self.skipTest('no translations file')
        with open(g.TRANSLATIONS, encoding='utf-8') as h: raw = h.read()
        self.assertNotRegex(raw, r'[\w.+-]+@[\w-]+\.[\w.]+')
        d = json.loads(raw); ents = {k: v for k, v in d.items() if not k.startswith('_')}
        self.assertTrue(d.get('_scheme'))
        n = dict(translated=0, kjv_matched=0, names_only=0, declined=0)
        for k, e in ents.items():
            self.assertRegex(k, r'^ARCHIVE-[A-Z0-9-]+:[0-9a-f]{12}$')
            self.assertEqual(k, g.app_key(k.split(':')[0], e['_original']))   # the key is the hash of the text it was made for
            self.assertTrue(e['note'] is not None)
            if e['english']:
                self.assertIn(e['confidence'], ('high', 'medium'))
                self.assertTrue(e['basis'] == 'translated for the app' or e['basis'].startswith('King James Version') or e['basis'].startswith('translated for the app; line'))
                n['kjv_matched' if e['basis'].startswith('King James Version') else 'translated'] += 1
            else:
                self.assertEqual((e['confidence'], e['basis'], e['translit']), (None, None, None))
                n['names_only' if e['note'].startswith('names only') else 'declined'] += 1
                if not e['note'].startswith('names only'): self.assertTrue(e['note'].startswith('not translated: '))
        c = d['_counts']; self.assertEqual(c['items'], len(ents))
        self.assertEqual({k: c[k] for k in n}, n)

class RecordKind(unittest.TestCase):
    def test_a_ritual_the_record_calls_an_affirmation_is_one(self):
        base = {'name': 'Shinn 04: the right apartment', 'category': 'other', 'tradition': 'modern (New Thought, 1925)', 'steps': ['Say the words.'], 'words': ['Infinite Spirit, open the way.'], 'pages': 'txt lines 1-2'}
        for k in ('affirmation', 'denial', 'spoken word', 'affirmation (closing list)'):
            r, v = g.classify('rituals', dict(base, kind=k), True); self.assertEqual((r, v['kind']), ('row', 'affirmation'), k)
        self.assertEqual(g.classify('rituals', dict(base, kind='statement (read, not directed to be said)'), True)[0], 'skip')
        self.assertEqual(g.classify('rituals', dict(base, kind='spoken word', tradition='Solomonic'), True)[0], 'skip')

if __name__ == '__main__':
    unittest.main(verbosity=1)
