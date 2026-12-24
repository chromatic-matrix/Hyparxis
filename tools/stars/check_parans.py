"""An independent reckoning of parans, to lay beside the app's (core/Parans.kt). Different library (PyEphem, VSOP87/libastro, not Astronomy Engine) and a different
method (the library's own rise, set, transit and antitransit solvers, not minute samples). Same definitions: calendar day at the place, true horizon at the body's
centre, no refraction, planets as seen from the place, stars from the same J2000 catalogue places. Usage: check_parans.py <brady_stars.json> <parans_kotlin.tsv>"""
import ephem, json, math, sys, collections
stars = [s for s in json.load(open(sys.argv[1]))['stars'] if s.get('ra2000') is not None]
CASES = {'braunau_1889': ('1889/4/19 23:08', 48.25, 13.033), 'london_1889': ('1889/4/16 00:00', 51.517, -0.1), 'sydney_2026': ('2026/6/20 14:00', -33.87, 151.21),
         'tromso_2026': ('2026/12/23 23:00', 69.65, 18.96), 'quito_2000': ('2000/3/20 05:14', -0.18, -78.47)}
def events(body, obs, t0):
    out = []
    for ang, fn in (('RISE', obs.next_rising), ('SET', obs.next_setting), ('CULM', obs.next_transit), ('NADIR', obs.next_antitransit)):
        t = t0
        while True:
            obs.date = t
            try: e = fn(body, use_center=True) if ang in ('RISE', 'SET') else fn(body)
            except (ephem.AlwaysUpError, ephem.NeverUpError): break
            if e >= t0 + 1: break
            out.append((ang, (e - t0) * 1440)); t = e + 1.0 / 1440
    return out
mine = collections.defaultdict(dict)
for name, (start, lat, lon) in CASES.items():
    obs = ephem.Observer(); obs.lat = str(lat); obs.lon = str(lon); obs.pressure = 0; obs.horizon = '0'; obs.elevation = 0; t0 = ephem.Date(start)
    pl = {'Sun': ephem.Sun(), 'Moon': ephem.Moon(), 'Mercury': ephem.Mercury(), 'Venus': ephem.Venus(), 'Mars': ephem.Mars(), 'Jupiter': ephem.Jupiter(), 'Saturn': ephem.Saturn()}
    pe = {k: events(v, obs, t0) for k, v in pl.items()}
    for s in stars:
        b = ephem.FixedBody(); b._ra = ephem.hours(s['ra2000'] * math.pi / 12); b._dec = ephem.degrees(math.radians(s['dec2000'])); b._epoch = ephem.J2000; b._pmra = (s.get('pmra') or 0) / math.cos(math.radians(s['dec2000'])); b._pmdec = s.get('pmdec') or 0
        for sa, st in events(b, obs, t0):
            for p, evs in pe.items():
                for pa, pt in evs:
                    if abs(st - pt) <= 4.0: mine[name][(s['name'], sa, p, pa, round(pt / 3))] = (pt, abs(st - pt))
app = collections.defaultdict(dict)
for line in open(sys.argv[2]):
    c, star, sa, p, pa, minute, apart = line.rstrip('\n').split('\t'); app[c][(star, sa, p, pa, round(float(minute) / 3))] = (float(minute), float(apart))
def near(d, k):  # the same contact may fall either side of a rounding edge
    for dk in (0, -1, 1):
        kk = k[:4] + (k[4] + dk,)
        if kk in d: return d[kk]
    return None
worst_t = worst_a = 0.0
for c in CASES:
    a, m = app[c], mine[c]; both = [(k, near(m, k)) for k in a if near(m, k)]; only_app = [k for k in a if not near(m, k)]; only_me = [k for k in m if not near(a, k)]
    dt = max((abs(a[k][0] - v[0]) for k, v in both), default=0); da = max((abs(a[k][1] - v[1]) for k, v in both), default=0); worst_t = max(worst_t, dt); worst_a = max(worst_a, da)
    exact_a = sum(1 for k in a if a[k][1] <= 2.0); exact_both = sum(1 for k, v in both if a[k][1] <= 2.0 and v[1] <= 2.0)
    print(f"{c}: app {len(a)}, second reckoning {len(m)}, in both {len(both)}; largest difference in the planet's moment {dt:.2f} min, in the gap between star and planet {da:.2f} min; within the orb in the app {exact_a}, in both {exact_both}")
    for k in only_app: print('   only in the app:', k[:4], 'gap %.2f' % a[k][1])
    for k in only_me: print('   only in the second reckoning:', k[:4], 'gap %.2f' % m[k][1])
print(f"WORST: moment {worst_t:.2f} min, gap {worst_a:.2f} min")
