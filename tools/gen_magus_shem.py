"""Shem angel names (Skinner A24 via core.sqlite) -> magus assets shem.json, so Magus shows the angel of the Sun's quinance."""
import sqlite3, json, sys
c = sqlite3.connect('core/build-assets/core.sqlite')
names = {int(r): v for r, v in c.execute("SELECT row, value FROM skinner WHERE list='shem_ha_mephorash_72' AND col='angel name'")}
assert len(names) == 72
json.dump({'source': 'Skinner, Complete Magician\'s Tables A24 (names); count from 0 deg Leo (Golden Dawn) chosen by the owner', 'names': [names[i] for i in range(1, 73)]}, open(sys.argv[1], 'w'))
print('shem', len(names))
