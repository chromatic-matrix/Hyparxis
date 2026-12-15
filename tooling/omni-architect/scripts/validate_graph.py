#!/usr/bin/env python3
"""Check typed graph for orphan nodes, bad relations, suspected identity conflation, dependency cycles."""
from pathlib import Path
import argparse,json,collections
VALID={'corresponds_to','associated_with','same_as','alias_of','part_of','rules','exalts_in','depicts','illustrates','derived_from','claimed_by','contradicts','in_tradition','is_a','applies_to'}
def validate(nodes,edges):
 errs=[];nids={x['id'] for x in nodes};adj=collections.defaultdict(list)
 for e in edges:
  a,b=e.get('source_node_id'),e.get('target_node_id');rel=e.get('relation')
  if a not in nids or b not in nids:errs.append('orphan '+str(e.get('id')))
  if rel not in VALID:errs.append('invalid relation '+str(e.get('id')))
  if a==b and rel in ('part_of','is_a'):errs.append('invalid self-hierarchy '+str(e.get('id')))
  if rel in ('part_of','is_a'):adj[a].append(b)
  if rel=='same_as' and not e.get('qualifiers',{}).get('identity_evidence'):errs.append('unsourced identity strength '+str(e.get('id')))
 color={}
 def visit(x):
  if color.get(x)==1:errs.append('hierarchy cycle '+x);return
  if color.get(x)==2:return
  color[x]=1
  for y in adj[x]:visit(y)
  color[x]=2
 for x in nids:visit(x)
 return errs
if __name__=='__main__':
 a=argparse.ArgumentParser();a.add_argument('--nodes',required=True);a.add_argument('--edges',required=True);v=a.parse_args()
 nodes=json.loads(Path(v.nodes).read_text());edges=json.loads(Path(v.edges).read_text());errs=validate(nodes,edges)
 print('\n'.join(errs) if errs else 'PASS graph invariants');raise SystemExit(bool(errs))
