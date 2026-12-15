"""The owner's practice programme from the old practice page (DAYS in magus/src/main/assets/practice.html, 2026-11-16 to 2033-12-31):
for each date the programme day number, its phase, and any Moon enclosure warning. Kept: day number, phase, enclosures and
the work-day flag (for the work-vs-free analytics); the free-hour windows are left out. Output: {date: [n, phase, [[from, to, text], ...], work]}."""
import json, re, sys
src, out = sys.argv[1], sys.argv[2]
s = open(src, encoding='utf-8').read()
m = re.search(r'(?:const|let|var)\s+DAYS\s*=\s*\{', s)
if not m: sys.exit('DAYS not found')
i = m.end() - 1; depth = 0; j = i
while True:
    c = s[j]
    if c == '{': depth += 1
    elif c == '}':
        depth -= 1
        if depth == 0: break
    elif c == '"':
        j += 1
        while s[j] != '"': j += 2 if s[j] == '\\' else 1
    j += 1
days = json.loads(s[i:j + 1])
res = {d: [v.get('n'), v.get('phase', ''), v.get('enc', []), bool(v.get('work'))] for d, v in days.items() if v.get('n') is not None or v.get('enc') or 'work' in v}
json.dump(res, open(out, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('program days', len(res), min(res), max(res))
