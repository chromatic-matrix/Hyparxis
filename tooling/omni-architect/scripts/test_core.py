#!/usr/bin/env python3
"""Runnable assertions for source schemas, source-specific chart seed and graph invariants."""
import importlib.util,json,unittest
from pathlib import Path
BASE=Path(__file__).resolve().parent.parent

def load(name):
 path=BASE/'scripts'/name; spec=importlib.util.spec_from_file_location(name[:-3],path);mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod);return mod

class CoreTests(unittest.TestCase):
 def test_all_schemas_valid(self):
  from jsonschema import Draft202012Validator
  for p in (BASE/'schemas').glob('*.json'):
   with self.subTest(schema=p.name):Draft202012Validator.check_schema(json.loads(p.read_text()))
 def test_seed_chart_against_schema(self):
  from jsonschema import Draft202012Validator
  chart=json.loads((BASE/'data/initial_chart_seed.json').read_text());schema=json.loads((BASE/'schemas/chart.schema.json').read_text())
  Draft202012Validator(schema).validate(chart)
  self.assertEqual(chart['calculation_profile']['ephemeris_status'],'imported_source')
  self.assertIn('whole',chart['calculation_profile']['house_system'])
  self.assertTrue(any('Lilith' in c['parameter'] for c in chart['conflicts']))
  self.assertEqual(chart['bodies'][0]['sign'],'Aquarius')
  self.assertEqual(chart['bodies'][1]['sign'],'Cancer')
 def test_corpus_coverage(self):
  inv=json.loads((BASE/'data/corpus_inventory.json').read_text())
  self.assertGreaterEqual(inv['total_records_including_archives'],180)
  self.assertGreaterEqual(sum(s.get('pdf_pages',0) for s in inv['sources']),3200)
  self.assertTrue(inv['warnings'],'Known archive exception should not be hidden')
  self.assertEqual(inv['status'],'METADATA_AND_MACHINE_TEXT_COVERAGE_ONLY_NOT_DEEP_MINED')
 def test_graph_non_identity(self):
  g=load('validate_graph.py');nodes=[{'id':'planet:venus'},{'id':'symbol:green'}]
  e={'id':'e1','source_node_id':'planet:venus','target_node_id':'symbol:green','relation':'corresponds_to','tradition':'source-reference','source_refs':[{'source_id':'s1'}],'status':'candidate'}
  self.assertFalse(g.validate(nodes,[e]))
  e2=dict(e,relation='same_as')
  self.assertTrue(any('unsourced identity' in x for x in g.validate(nodes,[e2])))
 def test_lot_fortune_direction(self):
  m=load('lot_fortune_reference.py')
  self.assertEqual(m.lot_fortune(120,50,130,'day'),200)
  self.assertEqual(m.lot_fortune(120,50,130,'night'),40)
  self.assertEqual(m.lot_fortune(10,350,20,'day'),40)
 def test_method_cards_all_located(self):
  cards=json.loads((BASE/'data/first_method_cards.json').read_text())['method_cards']
  self.assertGreaterEqual(len(cards),8)
  for c in cards:
   with self.subTest(card=c['id']):
    self.assertIn('review_state',c)
    self.assertTrue(c['citations'])
    for ref in c['citations']:self.assertGreater(ref['pdf_physical_page'],0)

if __name__=='__main__':unittest.main(verbosity=2)
