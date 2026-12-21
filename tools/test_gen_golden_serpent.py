"""Tests for tools/gen_golden_serpent.py against the real sources (owner's text and the booklet text layer).
Run: python3 -I tools/test_gen_golden_serpent.py [owner.txt] [tgs.txt]"""
import importlib.util, os, sys, unittest
HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('gen_golden_serpent', os.path.join(HERE, 'gen_golden_serpent.py'))
gs = importlib.util.module_from_spec(spec); spec.loader.exec_module(gs)
OWNER = '/home/claude/archive/owner_media/golden_serpent/card_descriptions_owner_2026-12-20.txt'
BOOKLET = '/home/claude/work/tarot/tgs.txt'


class GoldenSerpent(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.d = gs.build(OWNER, BOOKLET)
        cls.by = {c['card']: c for c in cls.d['cards']}

    def text(self, card): return ' '.join(self.by[card]['paragraphs'])

    def test_78_cards_in_deck_order(self):
        self.assertEqual(len(self.d['cards']), 78)
        self.assertEqual([c['card'] for c in self.d['cards']], gs.DECK)

    def test_every_description_non_empty(self):
        for c in self.d['cards']:
            self.assertTrue(c['paragraphs'] and all(p.strip() for p in c['paragraphs']), c['card'])
            self.assertGreater(c['page'], 3, c['card'])

    def test_minors_2_to_10_have_subtitles(self):
        for c in self.d['cards']:
            if c['card'].split(' of ')[0] in gs.NUM.values(): self.assertTrue(c['subtitle'], c['card'])
        self.assertEqual(self.by['Two of Wands']['subtitle'], 'The Hand of God')
        self.assertEqual(self.by['Two of Cups']['subtitle'], 'Eros and Psyche')

    def test_anchors(self):
        self.assertIn('SAVT', self.text('The Fool'))
        self.assertIn('YALTABAOTH', self.text('Ten of Pentacles'))
        self.assertIn('Tal (M)', self.text('Knight of Wands'))          # GS King of Wands = Waite Knight (Book T)
        self.assertTrue(self.by['Knight of Wands']['heading'].startswith('KING OF WANDS'))
        self.assertTrue(self.by['Page of Cups']['heading'].startswith('PRINCESS OF CUPS'))

    def test_shared_notes_attached(self):
        n = self.d['notes']
        for k in ('aces', 'minors', 'courts', 'courts_footnote', 'intro'): self.assertIn(k, n)
        self.assertIn('E H N B', ' '.join(n['aces']['paragraphs']))
        self.assertIn('Shem ha-Mephorash', ' '.join(n['minors']['paragraphs']))
        self.assertTrue(n['courts_footnote']['paragraphs'][0].startswith('*'))
        self.assertIn('aces', self.by['Ace of Cups']['notes'])
        self.assertIn('minors', self.by['Seven of Swords']['notes'])
        self.assertIn('courts', self.by['Queen of Pentacles']['notes'])
        self.assertNotIn('minors', self.by['The Fool']['notes'])
        self.assertIn('ophidian', ' '.join(n['intro']['paragraphs']))


if __name__ == '__main__':
    if len(sys.argv) >= 3: OWNER, BOOKLET = sys.argv[1], sys.argv[2]; del sys.argv[1:3]
    unittest.main()
