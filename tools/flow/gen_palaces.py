"""assets/visual_palaces.json for the Visual memory palaces screen, from the same descriptions the pictures are painted from (content.py)."""
import json, os
H = os.path.dirname(os.path.abspath(__file__)); ns = {}; exec(open(H + '/content.py').read(), ns); out = []
for key, title, _, trad, plan, marks, *_r in ns['PALACES']:
    places = [m.strip() for m in marks.split(';')]; assert len(places) == 5, key
    out.append(dict(key=key, title=title, tradition=trad, plan=plan, places=places))
json.dump(out, open(H + '/../../ui/src/main/assets/visual_palaces.json', 'w'), ensure_ascii=False, indent=0); print(len(out), 'palaces')
