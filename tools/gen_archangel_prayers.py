"""Owner's daily archangel prayers (pasted by the owner, 29 Nov 2026) -> archangel_prayers.json for all three apps.
Text kept exactly as given; split by the '-NAME INVOCATION-' headings. Private use."""
import re, json, sys
t = open(sys.argv[1], encoding='utf-8').read()
parts = re.split(r'^-?([A-Z]+) INVOCATION-\s*$', t, flags=re.M)
DAY = {'Sunday': 'Sun', 'Monday': 'Moon', 'Tuesday': 'Mars', 'Wednesday': 'Mercury', 'Thursday': 'Jupiter', 'Friday': 'Venus', 'Saturday': 'Saturn'}
out = []
for i in range(1, len(parts), 2):
    name, body = parts[i], parts[i + 1].strip()
    m = re.match(r'(\w+)-\s*(Day of [^\n]+)\n\+\n', body)
    day = m.group(1); body = body[m.end():].strip()
    out.append({'archangel': name.capitalize(), 'day': day, 'planet': DAY[day], 'title': f'{name.capitalize()} invocation', 'subtitle': f'{day}: {m.group(2)}',
                'paragraphs': [p.strip() for p in body.split('\n\n') if p.strip()]})
assert len(out) == 7 and {o['planet'] for o in out} == set(DAY.values()), out
for f in sys.argv[2:]: json.dump({'source': "The owner's daily archangel prayers (his own text, private use)", 'prayers': out}, open(f, 'w'), ensure_ascii=False, indent=1)
print('prayers', [(o['archangel'], o['planet'], len(o['paragraphs'])) for o in out])
