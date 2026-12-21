#!/usr/bin/env python3
"""Sacred architecture study pages for the suite (SacredArchitectureScreen), from the ARS SACRA research atlas.

Sources (the owner's own lab, handoff package 2026-12-20, reports/research_atlas):
  07_MATHEMATICS.md, 08_ARCHITECTURE_GEOMETRY.md, 09_ARCHAEOACOUSTICS.md, and data/geometry_constructions.json.
Writes suite/src/main/assets/sacred_architecture.json. Not wired into build_three.sh: run by hand when the reports change.

Rules kept here (and checked below):
  * Summaries and claims are restated in plain words, never copied prose.
  * Every claim carries the report's own epistemic tag exactly as written (scope "claim"), or, where the report tags only
    the section, that section tag (scope "section"), or "untagged" with the reason. Tags are never invented or merged.
  * Buckets: Established = measured, mathematical or attested-historical statements; Claimed = meanings, practices,
    readings, inferences and debated items held by a tradition or a scholar; Quarantined = what the report marks
    speculative or bars from product copy, each with the lab's reason. A tag containing SPEC must be Quarantined.
  * Every number in a summary, claim, reason or diagram label must occur in the cited section of the cited file
    (thousands commas ignored). Numbers the app computes are kept in "computed" strings, which are marked as such.
Usage: python3 -I tools/gen_sacred_architecture.py [path/to/research_atlas] [path/to/geometry_constructions.json]
"""
import json, math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
PKG = '/home/claude/archive/owner_media/ars_sacra/handoff/ARS_SACRA_HANDOFF_2026-12-20'
ATLAS = sys.argv[1] if len(sys.argv) > 1 else os.path.join(PKG, 'reports', 'research_atlas')
GEOJSON = sys.argv[2] if len(sys.argv) > 2 else os.path.join(PKG, 'data', 'geometry_constructions.json')
OUT = os.path.join(HERE, '..', 'suite', 'src', 'main', 'assets', 'sacred_architecture.json')
FILES = {'07': '07_MATHEMATICS.md', '08': '08_ARCHITECTURE_GEOMETRY.md', '09': '09_ARCHAEOACOUSTICS.md'}
TEXT = {k: open(os.path.join(ATLAS, v), encoding='utf-8').read() for k, v in FILES.items()}


def section(fk, key):
    """The heading line (display form) and the text under it, down to the next heading of the same or a higher level."""
    lines = TEXT[fk].splitlines()
    for i, l in enumerate(lines):
        if l.startswith('#') and key in l:
            level = len(l) - len(l.lstrip('#'))
            body = []
            for m in lines[i + 1:]:
                if m.startswith('#') and len(m) - len(m.lstrip('#')) <= level: break
                body.append(m)
            head = re.sub(r'`[^`]*`', '', l.lstrip('#')).replace('·', '').strip()
            head = re.sub(r"\s*\([^)]*Tony[^)]*\)", '', head).replace("Tony's", "the owner's").replace('Tony', 'the owner')   # personal name stays out of the app
            return head, l + '\n' + '\n'.join(body)
    raise SystemExit(f'heading not found in {FILES[fk]}: {key}')


def nums(s):
    return {n.replace(',', '').rstrip('.') for n in re.findall(r'\d+(?:[.,]\d+)*', s)}


def C(text, tag, bucket, fk, key, scope='claim', reason=''):
    return {'text': text, 'tag': tag, 'scope': scope, 'bucket': bucket, 'file': fk, 'key': key, 'reason': reason}


E, CL, Q = 'Established', 'Claimed', 'Quarantined'
A, M, S = '08', '07', '09'

# ----------------------------------------------------------------------------------------------- diagram helpers (y up)
def rect(x, y, w, h, accent=False, dash=False): return {'t': 'rect', 'x': x, 'y': y, 'w': w, 'h': h, 'accent': accent, 'dash': dash}
def circle(cx, cy, r, accent=False, dash=False): return {'t': 'circle', 'cx': cx, 'cy': cy, 'r': r, 'accent': accent, 'dash': dash}
def line(x1, y1, x2, y2, accent=False, dash=False): return {'t': 'line', 'x1': x1, 'y1': y1, 'x2': x2, 'y2': y2, 'accent': accent, 'dash': dash}
def poly(pts, closed=True, accent=False, dash=False): return {'t': 'poly', 'pts': [[round(x, 6), round(y, 6)] for x, y in pts], 'closed': closed, 'accent': accent, 'dash': dash}
def text(x, y, s): return {'t': 'text', 'x': x, 'y': y, 's': s}


def bars(items, unit, gap=0.35):
    """Vertical bars: items = [(label, value, hi or None)]; hi draws a dashed upper bound (sources differ)."""
    out = []; x = 0.0; top = max((hi or v) for _, v, hi in items)
    for lab, v, hi in items:
        out.append(rect(x, 0, 1, v, accent=True))
        if hi: out.append(rect(x, 0, 1, hi, dash=True))
        out.append(text(x + 0.5, (hi or v) + top * 0.04, f'{fmt(v)}' + (f'–{fmt(hi)}' if hi else '') + f' {unit}'))
        out.append(text(x + 0.5, -top * 0.06, lab))
        x += 1 + gap
    out.append(line(-0.2, 0, x - gap + 0.2, 0))
    return out


def fmt(v):
    return ('%g' % v)


def girih_tiles():
    g = json.load(open(GEOJSON, encoding='utf-8'))
    rec = next(c for c in g['constructions'] if c['id'] == 'girih_five_tiles')
    step = next(s for s in rec['construction_steps'] if 'tabl' in s)
    tiles = [('decagon', [144] * 10), ('pentagon', [108] * 5), ('hexagon', [72, 144, 144, 72, 144, 144]),
             ('bowtie', [72, 72, 216, 72, 72, 216]), ('rhombus', [72, 108, 72, 108])]
    for _, ang in tiles:   # the angle lists must be the data's own
        assert ','.join(map(str, ang)) in step.replace(' ', '') or (ang == [144] * 10 and '10x144' in step) or (ang == [108] * 5 and '5x108' in step), ang
    shapes = []; x0 = 0.0
    for name, ang in tiles:
        p = [(0.0, 0.0)]; h = 0.0
        for i in range(len(ang) - 1):
            p.append((p[-1][0] + math.cos(math.radians(h)), p[-1][1] + math.sin(math.radians(h)))); h += 180 - ang[(i + 1) % len(ang)]
        mx = min(q[0] for q in p); my = min(q[1] for q in p); w = max(q[0] for q in p) - mx
        p = [(q[0] - mx + x0, q[1] - my) for q in p]
        shapes.append(poly(p, accent=True)); shapes.append(text(x0 + w / 2, -0.5, name)); x0 += w + 0.6
    return shapes, step


# ----------------------------------------------------------------------------------------------- topics
T = []

T.append(dict(id='domes', group='architecture', title='Domes over squares: Pantheon, Hagia Sophia, Selimiye, Florence',
    summary='Four great domed buildings answer one problem: how to set a round vault over a square or rectangular floor. '
            'The Pantheon is a sphere that fits exactly inside its drum; Hagia Sophia floats its dome on a ring of windows; '
            'Sinan set the Selimiye dome on eight piers; Brunelleschi built Florence\'s octagonal double-shelled dome without full centering. '
            'The measurements are given with the conflicts between sources left side by side.',
    claims=[
        C('Pantheon (rebuilt c.118–128 CE): the interior diameter equals the height to the oculus, 43.3 m, so a 43.3 m sphere fits inside; the cornice sits at about half height, ~21.7 m. Other surveys give 43.56 m (laser) and 43.57 m (face to face).', 'EMP', E, A, '1.1 Centralised domed plan'),
        C('Pantheon oculus about 9 m, 30 Roman feet; other figures are 8.92 m, 8.3 m and 8.2 m (the last judged an error). The dome thins from about 5.9–6.4 m at its base to 1.2–1.5 m at the oculus; 140 coffers in 5 rings of 28.', 'EMP', E, A, '1.1 Centralised domed plan'),
        C('Hagia Sophia (532–537, dome rebuilt after 558): dome 31.24 m across (31.87 m in one source), crown 55.6 m above the floor, 40 windows and 40 ribs at its base. The first dome was shallower, fell in 558, and was rebuilt about 6 m higher by Isidore the Younger.', 'EMP/HIST', E, A, '1.1 Centralised domed plan'),
        C('Selimiye, Edirne (1568–75): dome 31.25–31.5 m, 42–43.5 m above the floor, carried on 8 piers in an octagon.', 'EMP/HIST', E, A, '1.1 Centralised domed plan'),
        C('Sinan\'s memoir says his dome was 6 cubits higher and 4 wider than Hagia Sophia\'s. As a claim it is historical; on height the measurements contradict it (55.6 m against 43.5 m). Both are kept.', 'EMP/HIST', CL, A, '1.1 Centralised domed plan'),
        C('Florence (1420–36): inner octagon 42.05 m flat to flat, 45.52 m corner to corner; a double shell with 24 ribs (8 at the corners, 16 between), herringbone brick, chain rings, and a pointed "quinto acuto" profile whose arc radius is 4/5 of the span. Built without full centering.', 'EMP/MATH', E, A, '1.1 Centralised domed plan'),
        C('The Pantheon read as the vault of heaven is a symbolic reading; the sphere itself is measurement and geometry. The report uses this pair to show that one building carries several tags.', 'SYMB', CL, A, 'Epistemic tags (never collapse)'),
    ],
    diagram=dict(caption='Pantheon, section: drum and the 43.3 m sphere it holds, with the ~9 m oculus.', units='m', file=A, key='1.1 Centralised domed plan',
        shapes=[rect(0, 0, 43.3, 21.7), circle(21.65, 21.65, 21.65, accent=True), line(21.65 - 4.5, 43.3, 21.65 + 4.5, 43.3, accent=True),
                line(-2, 21.7, 45.3, 21.7, dash=True), text(21.65, 45.5, 'oculus ~9 m'), text(21.65, -2.5, 'diameter 43.3 m'), text(47.5, 21.7, 'cornice ~21.7 m'), text(-5, 43.3, 'height 43.3 m')],
        computed=['Circle drawn as a full sphere tangent to the floor, as the report states; drum and dome outline simplified.']),
    plate='Armature "Squared circle" states the same problem (round within square). For Florence and the Selimiye, "Circle in 8" echoes the octagon and the eight piers. A "Black void" centre reads as an oculus. An echo of form, not a reconstruction.'))

T.append(dict(id='parthenon', group='architecture', title='The Parthenon: a temple of 4 to 9',
    summary='The Parthenon\'s plan and elevation are governed by one simple ratio, 4:9, repeated at several scales, and corrected by small optical refinements: '
            'a rising floor, swelling and leaning columns, thicker corner columns. The popular golden-ratio reading is set aside by the report as a loose fit without ancient evidence.',
    claims=[
        C('Stylobate 69.50 × 30.88 m; 8 × 17 columns (46 outer); column height 10.43 m, lower diameter 1.905 m, axial spacing 4.296 m.', 'EMP/MATH', E, A, '1.3 Peripteral temple'),
        C('The governing ratio is 4:9: diameter to spacing, width to length and order height to front width are each about 4:9; height : width : length = 16 : 36 : 81, the squares of 4, 6 and 9.', 'EMP/MATH', E, A, '1.3 Peripteral temple'),
        C('Optical refinements: the stylobate rises about 11 cm over the 69.5 m flanks and 6.5 cm over the fronts (about 1:600); entasis about 1.7 cm on a 9.6 m shaft; columns lean in about 6–7 cm, their axes meeting about 1.5–2.4 km up (sources differ); corner columns 1.95 m against 1.905 m; corner bay narrowed from 4.29 to 3.68 m.', 'EMP', E, A, '1.3 Peripteral temple'),
        C('It was painted when built, not white.', 'EMP/HIST', E, A, '1.3 Peripteral temple'),
        C('The Parthenon was designed on the golden ratio.', 'SPEC', Q, A, '1.3 Peripteral temple',
          reason='Overlays fit only loosely and there is no ancient evidence; the documented system is the rational 4:9. The report lists it as debunked.'),
        C('No ancient or medieval architectural text prescribes φ; golden-ratio overlays on masterpieces depend on chosen endpoints, and Pacioli\'s own architecture section recommends Vitruvian ratios.', 'untagged', E, M, '2. Proportion systems', scope='untagged'),
    ],
    diagram=dict(caption='Parthenon stylobate, plan, with the 4:9 rectangle of the same length.', units='m', file=A, key='1.3 Peripteral temple',
        shapes=[rect(0, 0, 69.50, 30.88, accent=True), rect(0, 0, 69.50, 69.50 * 4 / 9, dash=True), text(34.75, -3, '69.50 m'), text(74, 15.44, '30.88 m'), text(34.75, 34.5, '4 : 9 (dashed)')],
        computed=['30.88 / 69.50 = 0.4443; 4 / 9 = 0.4444 (computed by the app from the stated figures).']),
    plate='Frame "Double rule": a plain stylobate-like border. The composer has no 4:9 shape, so the echo is restraint rather than ratio. Avoid the "Golden pentagram series" here: it carries the reading this page quarantines.'))

T.append(dict(id='pyramid', group='architecture', title='The Great Pyramid and its seked',
    summary='The Great Pyramid\'s slope is set by a builder\'s rule, the seked: so many palms of run for each cubit of rise. '
            'From that one rule, ratios close to π and to φ follow by arithmetic. The report keeps the measurements and the arithmetic, '
            'and quarantines the idea that the builders meant to encode π, φ or the size of the Earth.',
    claims=[
        C('Base side (mean) 230.36 m = 440 royal cubits; original height 146.7 m = 280 cubits; royal cubit about 0.5236 m; face angle 51°50′–52′.', 'MATH/EMP', E, A, '1.4 Pyramid', scope='section'),
        C('Seked 5½ palms of run per cubit of rise (22 fingers : 28 fingers), so height : half-base = 14 : 11.', 'MATH/EMP', E, A, '1.4 Pyramid', scope='section'),
        C('Perimeter ÷ (2 × height) = 22/7, close to π, and apothem ÷ half-base close to φ, both follow arithmetically from the seked (14/11 ≈ 4/π ≈ √φ, all within about 0.1%).', 'MATH/EMP', E, A, '1.4 Pyramid', scope='section'),
        C('Sides aligned to true north within about 3′06″–3′54″ (Petrie, Cole, Dash: they differ in arcseconds, agree in size).', 'EMP', E, A, '1.4 Pyramid'),
        C('The builders meant to encode π, φ or the Earth (at 1:43,200).', 'SPEC', Q, A, '1.4 Pyramid',
          reason='These ratios are an arithmetic consequence of the seked; intent is not established. The report lists the question as unresolved.'),
    ],
    diagram=dict(caption='Great Pyramid, section through the apex: base 440 cubits, height 280 cubits.', units='royal cubits', file=A, key='1.4 Pyramid',
        shapes=[poly([(0, 0), (440, 0), (220, 280)], accent=True), line(220, 0, 220, 280, dash=True), text(220, -18, '440 cubits (230.36 m)'), text(262, 140, '280 cubits (146.7 m)'), text(60, 30, '51°50′–52′')],
        computed=['Slope angle from 280 : 220 = 51.84° (computed by the app).']),
    plate='Armature "Circle in 4" echoes the four faces turned to the cardinal points; frame "Double rule". Nothing in the composer encodes π or φ, and the plate should not claim to.'))

T.append(dict(id='chartres', group='architecture', title='The Gothic cathedral: Chartres and the rib vault',
    summary='The long church runs from west door to east altar along a processional axis. At Chartres the structure (rib vault, pointed arch, flying buttress, thin wall) '
            'exists to open the walls to glass: the tribune was dropped to leave three storeys, and the nave rose to about 2.2 times its width.',
    claims=[
        C('Nave and aisles, transept, choir and apse, with a processional axis from the west door to the altar in the east.', 'HIST/RIT', E, A, '1.2 Longitudinal basilican', scope='section'),
        C('Chartres: 130–136 m long (sources differ), transept 64 m between porches, nave 16–16.4 m wide, vault 36.5–37 m high; height : width about 2.2 : 1. Three storeys (arcade, triforium, clerestory) after the tribune was dropped.', 'HIST/RIT', E, A, '1.2 Longitudinal basilican', scope='section'),
        C('The pointed arch lets arches of different spans reach one height; ribs gather thrust to points; flying buttresses carry it over the aisle. Nave height is about 1.5–2 times the width (Chartres 2.2). The Beauvais choir, about 48 m, partly collapsed in 1284: the limit case.', 'EMP/MATH', E, A, '4. Vaults, domes, transitions', scope='section'),
        C('Chartres glass: 167–176 windows (count conflict), 2,000–2,600 m² of glass (source conflict), c.1200–1235; west rose about 12.9 m across, north and south roses about 10.5 m.', 'EMP', E, A, '3. Light as material', scope='section'),
        C('Suger at Saint-Denis is where the theology of light is written down; it should not be read back onto every Gothic builder.', 'HIST/SYMB', CL, A, '3. Light as material'),
    ],
    diagram=dict(caption='Chartres nave, cross-section box: width × vault height, both ranges drawn (solid: lower figures; dashed: upper).', units='m', file=A, key='1.2 Longitudinal basilican',
        shapes=[rect(0, 0, 16, 36.5, accent=True), rect(0, 0, 16.4, 37, dash=True), text(8.2, -2.5, '16–16.4 m'), text(21, 18.5, '36.5–37 m')],
        computed=['36.5 / 16 = 2.28 and 37 / 16.4 = 2.26 (computed); the report rounds to about 2.2 : 1.']),
    plate='Portrait 2:3 shape for a tall nave; armature "Circle in 12" for a rose window\'s radial order (the report gives rose diameters, not their division counts, so the number 12 is a free choice).'))

T.append(dict(id='adquadratum', group='architecture', title='Ad quadratum and ad triangulum',
    summary='Medieval masons set out plans and pinnacles from two figures: the square turned within the square (each new square smaller by √2) and the equilateral triangle (giving √3). '
            'Builders argued over which to use, and modern analyses find both in the same cathedral.',
    claims=[
        C('A square inscribed in a square of side s has side s/√2 and half the area; repeating gives s, s/√2, s/2 … (Roriczer\'s pinnacle). Equilateral triangles give √3 ratios.', 'MATH/HIST', E, A, '9. Gothic geometry', scope='section'),
        C('Sources: Villard de Honnecourt\'s drawings (c.1230), the Roriczer and Lechler booklets (c.1500), the Milan debates (1390s) over ad quadratum against ad triangulum. Lechler: wall about W/10 of the choir\'s clear width, members as multiples or fractions.', 'MATH/HIST', E, A, '9. Gothic geometry', scope='section'),
        C('Analyses of Amiens and Chartres (Murray, James) find both systems in one building: walls ad quadratum, buttresses ad triangulum.', 'EMP-analysis', CL, A, '9. Gothic geometry'),
        C('Hambidge\'s dynamic symmetry (1926) as the universal key to Greek design is his interpretation and unproven; the root-rectangle construction itself is sound mathematics.', 'MATH; HIST', CL, M, '2. Proportion systems'),
    ],
    diagram=dict(caption='Ad quadratum: squares of side s, s/√2, s/2 turned within each other; ad triangulum: the equilateral triangle on the same base.', units='s (any length)', file=A, key='9. Gothic geometry',
        shapes=[poly([(0, 0), (1, 0), (1, 1), (0, 1)], accent=True), poly([(0.5, 0), (1, 0.5), (0.5, 1), (0, 0.5)]), poly([(0.25, 0.25), (0.75, 0.25), (0.75, 0.75), (0.25, 0.75)], accent=True),
                poly([(1.3, 0), (2.3, 0), (1.8, math.sqrt(3) / 2)], accent=True), text(0.5, -0.08, 's'), text(1.8, -0.08, 's')],
        computed=['Triangle height √3/2 · s = 0.866 s (computed).']),
    plate='Armature "Octagram {8/2}" is two squares turned 45°, the ad quadratum figure; "Hexagram {6/2}" is two equilateral triangles, ad triangulum. The Geometry lab draws both step by step.'))

T.append(dict(id='stupa', group='architecture', title='Stupa and temple-mountain: Sanchi, Borobudur, Angkor',
    summary='The stupa and the temple-mountain are walked around and climbed. Sanchi is a dome ringed by a railing with four gateways; Borobudur rises in nine platforms; '
            'Angkor Wat stands in a moat and a set of walls around five towers. Measurements, cosmological readings and calendrical theories are kept apart.',
    claims=[
        C('Sanchi Great Stupa: dome 36.6 m across and 16.5 m high (36.8 m in another source), a railing, and 4 gateways at the cardinal points, 8.5–10 m high (sources differ).', 'EMP/RIT', E, A, '1.5 Stupa', scope='claim'),
        C('At Sanchi the monument is walked around keeping it on the right.', 'EMP/RIT', CL, A, '1.5 Stupa'),
        C('Borobudur (c.800 CE): base about 118–123 m square (depending on the encasement), height about 35 m, 9 platforms (6 square, 3 circular; some counts differ), 72 perforated stupas (32 + 24 + 16) and a central stupa, 504 Buddhas, about 2,672 relief panels; a 4:6:9 ratio (foot : body : head) reported from a 1977 survey.', 'SYMB/RIT/HIST', E, A, '1.5 Stupa', scope='section'),
        C('Borobudur\'s levels as the three realms (Kamadhatu, Rupadhatu, Arupadhatu): a traditional reading; how tidy the mapping is, is debated.', 'SYMB', CL, A, '1.5 Stupa'),
        C('Angkor Wat (1113–c.1150): moat 190 m wide, about 1,500 × 1,300 m; outer wall 1,025 × 800 m; central tower 65 m. It faces west, which is unusual; funerary and Vishnu explanations compete. The equinox sun rises over the central tower seen from the western causeway.', 'EMP', E, A, '1.5 Stupa'),
        C('The five towers as the peaks of Mount Meru, the galleries as mountain ranges, the moat as the cosmic ocean.', 'SYMB', CL, A, '1.5 Stupa'),
        C('Angkor\'s axial measurements encode the lengths of the yugas (Mannikka).', 'SPEC/HIST-debated', Q, A, '1.5 Stupa',
          reason='The report tags the yuga encoding speculative and debated; calendrical encodings at Borobudur and Angkor are listed among unresolved conflicts.'),
    ],
    diagram=dict(caption='Angkor Wat, plan sizes: moat and outer wall (drawn centred; the report gives sizes, not offsets).', units='m', file=A, key='1.5 Stupa',
        shapes=[rect(0, 0, 1500, 1300), rect(237.5, 250, 1025, 800, accent=True), text(750, -60, 'moat ~1,500 × 1,300 m'), text(750, 1110, 'outer wall 1,025 × 800 m')],
        computed=[]),
    plate='Armature "Circle in 4" with a "Geometric medallion" centre gives a five-point quincunx; density bands as terraces. For Sanchi, "Circle in 4" for the four gateways.'))

T.append(dict(id='vastu', group='architecture', title='The Hindu temple and the vastu grid',
    summary='A Hindu temple is laid out on a square grid of cells (padas), with the dark sanctum at its centre, and the plan\'s projections are carried up into the tower. '
            'The report uses vastu as a historical design grammar, and keeps its meanings and any health or energy claims apart from the geometry.',
    claims=[
        C('Northern (nagara) towers are curved, with projections (ratha) carried from plan to summit; southern (dravida) towers step up as pyramids, and after the 10th century gateways often outgrow the tower (Brihadisvara vimana 59.82 m). The sanctum is a small dark square at the grid\'s centre.', 'MATH/SYMB/RIT', E, A, '1.6 Hindu temple', scope='section'),
        C('The vastu-purusha mandala is a square grid of 8 × 8 = 64 padas (Manduka) or 9 × 9 = 81 (Paramashayika). Brahma\'s centre takes 4 cells of 64 or 9 of 81 (81 = 9 + 16 + 24 + 32 in rings); the pada module sets walls, projections, doors and elevation.', 'MATH', E, A, '7. Vastu', scope='section'),
        C('Treatises: Brihat Samhita, Manasara, the shilpa texts.', 'HIST', E, A, '7. Vastu', scope='section'),
        C('Head of the purusha figure to the north-east (Ishana), feet to the south-west; square as earthly order, circle as heaven and movement.', 'SYMB', CL, A, '7. Vastu'),
        C('Vastu layout as a health or energy effect.', 'untagged', Q, A, '7. Vastu', scope='untagged',
          reason='The report uses vastu only as a historical design grammar, "tagged, not endorsed as physics", never as a health or energy claim.'),
    ],
    diagram=dict(caption='Vastu-purusha grids: 8 × 8 (Manduka) and 9 × 9 (Paramashayika), with Brahma\'s centre.', units='padas', file=A, key='7. Vastu',
        shapes=[rect(0, 0, 8, 8)] + [line(i, 0, i, 8) for i in range(1, 8)] + [line(0, i, 8, i) for i in range(1, 8)] + [rect(3, 3, 2, 2, accent=True)]
               + [rect(10, 0, 9, 9)] + [line(10 + i, 0, 10 + i, 9) for i in range(1, 9)] + [line(10, i, 19, i) for i in range(1, 9)] + [rect(13, 3, 3, 3, accent=True)]
               + [text(4, -0.6, '64 padas, centre 4'), text(14.5, -0.6, '81 padas, centre 9')],
        computed=[]),
    plate='Centre "Planetary square": Mercury\'s square is 8 × 8 and the Moon\'s 9 × 9, the same counts as the two vastu grids. That is a number match only, not a historical link: correspondence is not identity.'))

T.append(dict(id='fengshui', group='architecture', title='Feng shui: form school and compass school',
    summary='Feng shui has two classical branches: reading landscape (the form school) and reading direction with a compass (the compass school). '
            'Siting a house to face south with shelter and water has practical climate reasons; claims about qi as a force are kept as symbolic or speculative; '
            'the modern Western bagua is a separate, 1980s lineage, shown beside the classical schools and never merged with them.',
    claims=[
        C('The term appears in the Book of Burial attributed to Guo Pu (276–324 CE); the practice is older.', 'HIST/SYMB/RIT', E, A, 'Feng shui', scope='section'),
        C('Facing south, shelter from the north wind and access to water have practical microclimate correlates.', 'EMP', E, A, 'Feng shui'),
        C('Form school: mountain behind, water before; azure dragon left, white tiger right, black tortoise behind, vermilion bird in front (the "armchair" site). Compass school: the luopan, 24 mountains or directions, the bagua trigrams, five elements, yin and yang.', 'HIST/SYMB/RIT', CL, A, 'Feng shui', scope='section'),
        C('The modern Western bagua overlay (life areas such as the wealth corner) is a 1980s Berkeley lineage, distinct from the classical compass school: a rival scheme kept beside it.', 'HIST-modern', CL, A, 'Feng shui'),
        C('Qi flow works as a physical efficacy.', 'SYMB/SPEC', Q, A, 'Feng shui',
          reason='The report labels qi-flow efficacy symbolic or speculative and says not to collapse it into the siting observations; product copy must carry the speculative label.'),
    ],
    diagram=dict(caption='Compass-school ring of 24 mountains (directions); the trigram and element rings are not drawn.', units='directions', file=A, key='Feng shui',
        shapes=[circle(0, 0, 1), circle(0, 0, 0.78)] + [line(0.78 * math.cos(math.radians(90 - 15 * i)), 0.78 * math.sin(math.radians(90 - 15 * i)), math.cos(math.radians(90 - 15 * i)), math.sin(math.radians(90 - 15 * i)), accent=(i % 6 == 0)) for i in range(24)]
               + [text(0, 1.12, 'S'), text(0, -1.16, 'N'), text(0, 0, '24')],
        computed=['South drawn at the top, as Chinese compasses are commonly shown; a drawing convention chosen by the app.']),
    plate='Armature "Circle in 12" is the nearest the composer comes to a 24-fold ring. No plate should claim to direct qi.'))

T.append(dict(id='mosque', group='architecture', title='The mosque plan and the qibla',
    summary='A mosque is turned toward the Kaaba: the qibla wall stands across that direction, with the mihrab niche on its axis. '
            'Ottoman builders added a cascade of half-domes around a central dome. The bearing itself is a computable great-circle direction.',
    claims=[
        C('The qibla wall stands perpendicular to the direction of the Kaaba; the mihrab niche on the axis marks the prayer direction and the leader; the stepped minbar beside it; a screened maqsura; a courtyard (sahn) with porticoes and an ablution fountain; minarets whose number and balconies mark rank in Ottoman practice. The ideal hall is wide rather than deep, for the front rows.', 'RIT/HIST', E, A, '1.7 Mosque plan', scope='section'),
        C('Ottoman central-dome cascade: dome, then 2 or 4 half-domes, exedrae, corner domes and buttresses; the külliye joins mosque, school, hospital, kitchen, baths and tombs.', 'RIT/HIST', E, A, '1.7 Mosque plan', scope='section'),
        C('The qibla is a great-circle bearing to the Kaaba, computable from latitude and longitude; the wall is set perpendicular to it.', 'MATH', E, A, '2. Orientation & astronomy'),
    ],
    diagram=None,
    plate='Portrait 2:3 shape with a "Double rule" frame and a "Black void" centre recalls a mihrab niche. Any inscription must be real text from a named source; the composer only sets psalm verses, so leave the rings empty here.'))

T.append(dict(id='ise', group='architecture', title='Ise: the shrine rebuilt every twenty years',
    summary='At Ise the main shrines are rebuilt identically on the next plot every 20 years. The building is plain cypress on a raised floor; '
            'approach is graded through bridges, gates and four rows of fences, so that worship happens from outside.',
    claims=[
        C('125 shrines; the Naiku (Amaterasu) and the Geku (Toyouke). Shinmei-zukuri style: unpainted cypress, raised floor (about 2.4 m platform), 3 × 2 bays, entrance on the long side, straight gabled thatch, crossed chigi finials, katsuogi ridge logs (10 at the Naiku, 9 at the Geku), no windows.', 'RIT/HIST', E, A, '1.8 Shinto shrine', scope='section'),
        C('Shikinen Sengu: rebuilt identically on the adjacent plot every 20 years (the 62nd in 2013, next in 2033). The Uji Bridge is 102 m with a torii at each end; four rows of fences; worship from outside the third gate.', 'RIT/HIST', E, A, '1.8 Shinto shrine', scope='section'),
        C('The heart pillar (shin-no-mihashira) under the floor is not structural: it is the ritual centre.', 'RIT', CL, A, '1.8 Shinto shrine'),
    ],
    diagram=dict(caption='Main hall plan: 3 × 2 bays (bay count only; bay sizes are not given, so the cells are equal).', units='bays', file=A, key='1.8 Shinto shrine',
        shapes=[rect(0, 0, 3, 2, accent=True), line(1, 0, 1, 2), line(2, 0, 2, 2), line(0, 1, 3, 1), text(1.5, -0.3, '3 bays, entrance on this long side'), text(3.5, 1, '2 bays')],
        computed=[]),
    plate='Frame "Double rule" with density 4 for the four fence rows (a counting echo). Centre "Black void": nothing is shown at the heart, as at Ise.'))

T.append(dict(id='orientation', group='architecture', title='Orientation and astronomy',
    summary='Many sacred buildings are turned to a computable direction: true north, the equinox sunrise, a saint\'s feast-day sunrise, the winter-solstice sunrise, or the qibla. '
            'The report treats orientation as an input that can be calculated, and keeps the textual norm, the built practice and the street-grid compromise side by side.',
    claims=[
        C('Pyramid sides turned to true north, east, south and west within about 3–4 arcminutes.', 'EMP', E, A, '2. Orientation & astronomy'),
        C('Newgrange (c.3200 BCE): the winter-solstice sunrise enters a roof-box above the door, runs the 19 m passage and lights the chamber for about 17 minutes, around 18–23 December. Mound 85 m across, 12–13 m high, corbelled vault about 6 m.', 'EMP', E, A, '2. Orientation & astronomy'),
        C('Churches: texts prefer the equinoctial sunrise for the east end (Honorius: versus ortum aequinoctialem, not the solstice); there are many exceptions, and early basilicas were often apsed to the west (11 of 20 in a Constantinian sample).', 'HIST', E, A, '2. Orientation & astronomy'),
        C('Some churches are turned to the sunrise on their saint\'s day or on Marian feasts (25 Mar, 2 Feb, 15 Aug, 8 Sep): supported in some regional surveys (181 Italian churches), not universal.', 'EMP-debated', CL, A, '2. Orientation & astronomy'),
        C('Vastu gnomon: the chord between morning and afternoon shadow tips gives the east–west line; right angles by 3-4-5 and 5-12-13 cords.', 'MATH/HIST', E, A, '2. Orientation & astronomy'),
        C('Forbidden City: a north–south axis of about 7.8–8 km through the city; palace 961 × 753 m; the ruler sits to the north and faces south, with Jingshan hill behind and Jinshui water in front.', 'HIST/SYMB', CL, A, '2. Orientation & astronomy'),
    ],
    diagram=dict(caption='Newgrange plan sizes: mound 85 m across, passage 19 m (drawn radially; the report gives no bearing).', units='m', file=A, key='2. Orientation & astronomy',
        shapes=[circle(0, 0, 42.5), line(0, -42.5, 0, -42.5 + 19, accent=True), circle(0, -42.5 + 19, 3, accent=True), text(0, -48, 'passage 19 m'), text(0, 46, 'mound 85 m')],
        computed=['Chamber drawn as a small circle at the passage end: position only, not a stated size.']),
    plate='Armature "Circle in 4" marks the cardinal directions. The Sky tab computes real sunrise azimuths for a date and place; a plate can only echo the idea.'))

T.append(dict(id='light', group='architecture', title='Light as material',
    summary='Three kinds of daylight shape sacred interiors: the single moving disc of the Pantheon\'s oculus, the ring of windows under Hagia Sophia\'s dome, and the coloured walls of Chartres. '
            'Newgrange is the opposite: darkness all year, and light as a short appointment at midwinter.',
    claims=[
        C('The Pantheon\'s oculus is its only daylight: a disc of sun moves over coffers and floor, and rain falls in and drains through holes in the floor. Aperture : span ≈ 9 : 43.3 ≈ 1 : 4.8.', 'EMP', E, A, '3. Light as material', scope='section'),
        C('Hagia Sophia: 40 windows at the springing of the dome dissolve its visible support; gold mosaic and book-matched marble spread the light.', 'EMP', E, A, '3. Light as material', scope='section'),
        C('Procopius wrote that the dome seems hung from heaven, as if on a golden chain.', 'HIST text, SYMB reading', CL, A, '3. Light as material'),
        C('The Selimiye is said to have 999 windows: a traditional count, not a survey.', 'SYMB/HIST-claim', CL, A, '3. Light as material'),
        C('Newgrange: darkness by default and a 17-minute event once a year.', 'EMP', E, A, '3. Light as material', scope='section'),
    ],
    diagram=dict(caption='Pantheon, plan of the dome: oculus ~9 m within the 43.3 m span.', units='m', file=A, key='3. Light as material',
        shapes=[circle(0, 0, 21.65), circle(0, 0, 4.5, accent=True), line(-21.65, 0, 21.65, 0, dash=True), text(0, -24.5, '43.3 m'), text(0, 6.2, '9 m')],
        computed=['43.3 / 9 = 4.81 (computed); the report gives about 1 : 4.8.']),
    plate='Centre "Black void" as the oculus, with a "Double rule" frame. The 1 : 4.8 aperture cannot be set in the composer.'))

T.append(dict(id='vaults', group='architecture', title='Vaults and transitions: pendentive, squinch, muqarnas',
    summary='Putting a round dome on a square room needs a transition. The pendentive is a curved triangle cut from a sphere; the squinch is an arch across each corner, '
            'turning the square into an octagon; muqarnas build the transition from tiers of small cells. The report warns not to assume muqarnas are structural.',
    claims=[
        C('Pendentive: a spherical triangle carrying square to circle. Over a square of side S the sphere has radius R = S/√2, and the arches are where the sphere meets the side planes. Hagia Sophia used it at unprecedented scale.', 'EMP/MATH', E, A, '4. Vaults, domes, transitions', scope='section'),
        C('Squinch: an arch across the corner, square to octagon to dome; a Sasanian and Iranian lineage.', 'EMP/MATH', E, A, '4. Vaults, domes, transitions', scope='section'),
        C('Muqarnas: tiered niche cells from a small set of plan shapes, corbelled out tier by tier; structural brick or stone in some traditions, suspended gypsum in others.', 'EMP/MATH', E, A, '4. Vaults, domes, transitions', scope='section'),
        C('Muqarnas began in Iraq or in Iran, in the 9th or the 11th century: the dating conflicts.', 'EMP/MATH', CL, A, '4. Vaults, domes, transitions', scope='section'),
        C('The Alhambra\'s Hall of Two Sisters has about 5,000 cells.', 'EMP-claim', CL, A, '4. Vaults, domes, transitions'),
        C('The Pantheon\'s coffers save under 5% of the mass: rhythm matters more than weight saved. Florence\'s double shell separates structure, weather skin and profile, and houses the stair.', 'EMP', E, A, '4. Vaults, domes, transitions'),
    ],
    diagram=dict(caption='Pendentive geometry in plan: a square of side S, the sphere of radius S/√2 through its corners, and the circle of radius S/2 on which the dome stands.', units='S (side of the square)', file=A, key='4. Vaults, domes, transitions',
        shapes=[rect(-0.5, -0.5, 1, 1, accent=True), circle(0, 0, math.sqrt(0.5), dash=True), circle(0, 0, 0.5, accent=True), text(0, -0.62, 'S'), text(0.55, 0.62, 'R = S/√2')],
        computed=['S/√2 = 0.7071 S (computed).']),
    plate='Armature "Squared circle" is the transition problem itself; "Octagram {8/2}" stands for the squinch\'s octagon.'))

T.append(dict(id='labyrinth', group='architecture', title='Labyrinths',
    summary='A labyrinth is a single path with no branches, not a maze. The classical seven-circuit form grows from a simple seed of cross, dots and brackets; '
            'the Chartres floor has eleven circuits. What medieval people did on them is largely unknown; later and modern uses are labelled as such.',
    claims=[
        C('Classical (Cretan) 7-circuit labyrinth: a seed of cross, 4 dots and 4 L-brackets (16 endpoints) joined in sequence in 8 strokes; one path, no branches or dead ends. Pylos tablet c.1200 BCE, Knossos coins. Only 42 workable 7-circuit types arise from seed combinatorics (typology research).', 'MATH/RIT', E, A, '5. Labyrinths', scope='section'),
        C('Chartres 11-circuit labyrinth: 12.88–12.9 m across, path 261–261.5 m, 34 turns (28 half-turns plus 6 on the semi-axes), 4 quadrants, a 6-petal rosette at the centre, a lunation border.', 'MATH/RIT', E, A, '5. Labyrinths', scope='section'),
        C('Its diameter about equals the west rose\'s, and the distance from rose to floor about equals the distance from labyrinth centre to the west wall: a fold-down correspondence. The measurements are empirical; the meaning is an interpretation.', 'EMP measurement, SYMB interpretation', CL, A, '5. Labyrinths'),
        C('Modern walking meditation on labyrinths is a revival of the 1990s.', 'RIT-modern', CL, A, '5. Labyrinths'),
        C('Medieval Christians walked the labyrinth on their knees as a substitute pilgrimage ("chemin de Jérusalem").', 'SPEC/HIST-late', Q, A, '5. Labyrinths',
          reason='Medieval sources say little about actual use; the pilgrimage-substitute story is a later inference. Product copy must carry the speculative label.'),
    ],
    diagram=dict(caption='Chartres labyrinth: 11 circuits within 12.9 m (rings evenly spaced for illustration; path widths are not given) and the 6-petal centre.', units='m', file=A, key='5. Labyrinths',
        shapes=[circle(0, 0, 6.45, accent=True)] + [circle(0, 0, 6.45 - 0.42 * i) for i in range(1, 12)] + [circle(0.7 * math.cos(math.radians(60 * k)), 0.7 * math.sin(math.radians(60 * k)), 0.7) for k in range(6)]
               + [text(0, -7.3, '12.9 m, 11 circuits')],
        computed=['Ring spacing 0.42 m and rosette size are drawing choices, not stated measurements.']),
    plate='Frame "Serpent ring" for the encircling path; armature "Seed of life" for the six-petal centre (the Chartres centre is a rosette, not the modern "Seed of Life" figure).'))

T.append(dict(id='city', group='architecture', title='Sacred city planning',
    summary='Roman colony towns were founded with rites and a ploughed boundary and laid out on two crossing axes; the Chinese capital followed an ideal square of gates and avenues. '
            'The city as a diagram of the cosmos is a symbolic reading that sits beside the practical water and defence works.',
    claims=[
        C('Roman founding: auspices, the first furrow, the pomerium boundary (no burials or troops inside), the plough lifted at the gates; the cardo (north–south) crosses the decumanus (east–west) with the forum at the crossing; grid surveyed with the groma. Rome itself was not gridded.', 'HIST/SYMB', E, A, '6. Sacred city planning', scope='section'),
        C('Timgad (c.100 CE): a walled square of about 355 m a side, blocks about 20 m, forum about 50 × 43 m.', 'HIST/SYMB', E, A, '6. Sacred city planning', scope='section'),
        C('The Chinese ideal capital (Zhou Li, Kao Gong Ji): 9 li square, 3 gates a side, 9 avenues each way. The Forbidden City as built: 961 × 753 m, 72 ha, about 980 buildings, outer and inner courts, rank shown by bays, roof tiers, ridge figures and colour.', 'HIST/SYMB', E, A, '6. Sacred city planning', scope='section'),
        C('"9,999.5 rooms" in the Forbidden City is a numerological claim, not a count.', 'SYMB', CL, A, '6. Sacred city planning'),
        C('The temple-city as a mandala or diagram of the cosmos; its water and enclosure works also had practical functions. Both readings are kept, tagged separately.', 'SYMB', CL, A, '6. Sacred city planning'),
    ],
    diagram=dict(caption='Timgad: 355 m square, cardo and decumanus, forum 50 × 43 m at the crossing (placed by the general Roman rule, not a survey of Timgad).', units='m', file=A, key='6. Sacred city planning',
        shapes=[rect(0, 0, 355, 355, accent=True), line(177.5, 0, 177.5, 355, dash=True), line(0, 177.5, 355, 177.5, dash=True), rect(152.5, 156, 50, 43, accent=True),
                text(177.5, -18, '~355 m'), text(177.5, 215, 'forum ~50 × 43 m')],
        computed=[]),
    plate='Armature "Circle in 4" for the crossing axes; "Squared circle" for the city as mandala.'))

T.append(dict(id='orders', group='architecture', title='The orders: a grammar from one diameter',
    summary='The classical orders are rules that derive every part of a column and its entablature from one measure, the lower diameter. '
            'Vitruvius and Vignola give different tables, and Greek buildings follow neither exactly: three systems, kept apart.',
    claims=[
        C('Vitruvius, Book IV: Doric at first 6 diameters high, later 7; Ionic at first 8, later 8.5 (also transmitted as 9); Tuscan 7. Flutes: Doric 20, Ionic 24.', 'MATH/HIST', E, A, '8. Architectural orders', scope='section'),
        C('Vignola: module M = ½D; pedestal 1/3 of the column, entablature 1/4 (4 : 12 : 3). Tuscan 14M (7D), Doric 16M (8D), Ionic 18M (9D), Corinthian and Composite 20M (10D). Stacked bottom to top: Tuscan, Doric, Ionic, Corinthian, Composite.', 'MATH/HIST', E, A, '8. Architectural orders', scope='section'),
        C('Vitruvius\'s Corinthian is Ionic proportion with a capital 1 diameter high, against the Ionic capital of 1/3 D in Book IV and 1/2 D with volutes in Book III: an internal conflict.', 'MATH/HIST', CL, A, '8. Architectural orders', scope='section'),
        C('The Doric as a man\'s proportion (foot = 1/6 of height) is an origin story.', 'SYMB-origin story', CL, A, '8. Architectural orders'),
        C('Doric for strength and gravity, Ionic for dignity, Corinthian for delicacy and splendour.', 'SYMB/HIST', CL, A, '8. Architectural orders'),
    ],
    diagram=dict(caption='Vignola\'s columns at 7, 8, 9 and 10 D, each with pedestal 1/3 and entablature 1/4 of the column (4 : 12 : 3).', units='D (lower column diameter)', file=A, key='8. Architectural orders',
        shapes=[s for i, (h, n) in enumerate([(7, 'Tuscan'), (8, 'Doric'), (9, 'Ionic'), (10, 'Corinthian')]) for s in
                (rect(i * 3.2, 0, 1.6, h / 3), rect(i * 3.2 + 0.3, h / 3, 1, h, accent=True), rect(i * 3.2, h / 3 + h, 1.6, h / 4), text(i * 3.2 + 0.8, -0.7, n), text(i * 3.2 + 0.8, h / 3 + h + h / 4 + 0.5, f'{h}D'))],
        computed=['Pedestal and entablature widths are drawing choices; heights follow Vignola\'s 1/3 and 1/4.']),
    plate='A frame built as an order: pilasters at the margins, an entablature band above, a pedestal below. The app\'s own aedicule frame (ornament kit, Maximal density) is this grammar; in the composer, "Double rule" with portrait 2:3 is the nearest echo.'))

T.append(dict(id='aedicule', group='architecture', title='The frame as a miniature temple (aedicule)',
    summary='The aedicule is a small building used as a frame: two columns or pilasters, an entablature or pediment, and a base, set around a niche, statue, window or picture. '
            'It runs from Roman household shrines through Gothic tabernacles to the painted frames of manuscript initials and the winged altarpiece. '
            'The report calls it a complete grammar, not decoration, and the direct ancestor of architectural page frames.',
    claims=[
        C('Aedicule is the diminutive of aedes, temple: paired columns or pilasters, pediment or entablature and base around a niche, statue or window. Roman lararia (household shrines), painted aediculae at Pompeii and Herculaneum, Gothic tabernacle frames, and painted aediculae around figures in manuscript initials.', 'HIST', E, A, '10. Miniature architecture', scope='section'),
        C('Renaissance tabernacle frame: pilasters, perspective arch, spandrels, cornice, predella with inscription; the frame-maker could be paid as much as the painter.', 'HIST', E, A, '10. Miniature architecture', scope='section'),
        C('Veit Stoss\'s altarpiece, Kraków (1477–89): 15.70 m floor to summit in one measurement, 13 m in another (scope differs); shrine 5.28 m wide, wings about 2.6 m each, over 200 figures. The portable Stavelot Triptych (c.1156–58) is 48 × 66 cm open.', 'HIST', E, A, '10. Miniature architecture', scope='section'),
        C('The little building sets its contents apart and lends them a temple\'s gravity.', 'HIST', CL, A, '10. Miniature architecture', scope='section'),
        C('Opening and closing the wings shows different programmes, revealed on feast days.', 'RIT', CL, A, '10. Miniature architecture'),
        C('The manuscript page as a building: the initial an aedicule, the border a cloister, the miniature a shrine interior scaled to the figures; the gold ground a field of light, not sky.', 'HIST', CL, A, '10. Miniature architecture', scope='section'),
        C('The lab\'s own frame recipe: pilaster 1D wide, entablature 0.25 × the column (after Vignola), predella 0.5–1.0D carrying real text only, never pseudo-script.', 'untagged', CL, A, 'C. Frame / shrine grammar', scope='untagged'),
    ],
    diagram=dict(caption='Aedicule after the lab\'s recipe, on a Tuscan column of 7D: pilasters 1D × 7D, entablature 0.25 × the column, predella 0.5–1.0D (dashed: 0.5D).', units='D', file=A, key='C. Frame / shrine grammar',
        shapes=[rect(0, 1, 1, 7, accent=True), rect(4, 1, 1, 7, accent=True), rect(0, 8, 5, 1.75, accent=True), rect(0, 0, 5, 1), line(0, 0.5, 5, 0.5, dash=True),
                text(2.5, -0.6, 'predella 0.5–1.0D'), text(2.5, 10.4, 'entablature'), text(-0.9, 4.5, '7D')],
        computed=['Column height 7D is Vignola\'s Tuscan (§8); the opening between pilasters (3D) is a drawing choice, the recipe leaves it free; entablature 7/4 = 1.75D (computed).']),
    plate='This page is the composer\'s frame question itself. Portrait 2:3 with a "Double rule" frame is the nearest echo; the app\'s aedicule frame in the ornament kit draws the full grammar around texts at Maximal density.'))

T.append(dict(id='stage', group='architecture', title='Stage and set as sacred space',
    summary='The report has no historical source for modern stage design. It offers a synthesis of its own: proscenium as aedicule, backdrop as apse or rose, wings as altarpiece wings, '
            'with lighting taken from the oculus, the ring and the clerestory. That synthesis is speculative by the report\'s own label; the safety rules are not.',
    claims=[
        C('Safety and access (exits, trip hazards from labyrinth cords, keeping candles and fire apart) are constraints that override symbolic layout.', 'EMP', E, A, '11. Stage / set sacred space'),
        C('Proscenium as aedicule at room scale; backdrop as apse or rose; side flats as altarpiece wings with reveal states; thrust or central stage as circumambulation; a threshold sequence of gates and fences as entrance choreography.', 'SPEC', Q, A, '11. Stage / set sacred space',
          reason='No historical source covers modern stage design; the report labels this the lab\'s own synthesis from attested devices.'),
    ],
    diagram=None,
    plate='A plate can stand as a backdrop panel: portrait 2:3, "Double rule" frame, "Black void" centre. Labelled as design, not as tradition.'))

T.append(dict(id='proportion', group='architecture', title='Proportion systems and the golden ratio',
    summary='Most documented building proportions are simple rational ratios or module counts, not the golden ratio. φ is a real and rich mathematical proportion and a historical design choice, '
            'but the claim that people find it most beautiful fails measurement. The report keeps φ as an option, off by default, with a warning.',
    claims=[
        C('Documented systems are mostly rational or modular: Parthenon 4:9, Vignola 4:12:3, vastu 8 × 8 and 9 × 9 grids, Borobudur 4:6:9, Gothic √2 and √3, the pyramid seked of 5½ palms.', 'untagged', E, A, 'Headline findings', scope='untagged'),
        C('Golden ratio φ = 1.6180339887, x² = x + 1 (Euclid VI.30); Pacioli, De Divina Proportione, 1509; the name "golden section" from the 1830s.', 'MATH; HIST', E, M, '2. Proportion systems'),
        C('Vitruvian modular proportion: face 1/10, foot 1/6, forearm 1/4, span equal to height: commensurability by a module, not φ. Leonardo\'s Vitruvian Man (c.1490) follows these fractions.', 'HIST', E, M, '2. Proportion systems'),
        C('Musical ratios 2:1, 3:2, 4:3, 5:4, 6:5 were used for rooms by Alberti and Palladio: historical practice, and as visual proportion an analogy. Le Corbusier\'s Modulor (1940s–48): red 70/113/183, blue 86/140/226 cm, steps of φ, on a 183 cm male norm. The 1 : √2 rectangle halves into itself, which is why ISO A-paper works.', 'HIST', E, M, '2. Proportion systems'),
        C('No strong, consistent preference for φ: a review of 1995–2025 with a preregistered experiment (N = 301) found 1:1 most reliably preferred and φ typically third, effects small. Markowsky (1992): people neither prefer nor identify the φ rectangle (modal choice about 1.83). Höge (1995): no preference found. Fechner\'s 1876 result (about 35% chose φ) was small and uncontrolled.', 'EMPIRICAL', E, M, '2.1 φ-preference empirics', scope='section'),
        C('Hambidge\'s root rectangles as the key to all Greek design.', 'MATH; HIST', CL, M, '2. Proportion systems'),
        C('The golden ratio is the proven most beautiful proportion.', 'EMPIRICAL — NEGATIVE', Q, M, 'Headline findings',
          reason='Fechner\'s result does not replicate cleanly; later studies find no strong, consistent preference. The lab sells φ as mathematics and as a historical choice, never as proven beauty.'),
        C('A φ proportion setting in the lab\'s generators.', 'SPEC-flagged', Q, A, 'B. Proportion systems',
          reason='Off by default; it needs an explicit opt-in with a warning, because φ claims are usually loose fits without a primary text.'),
    ],
    diagram=dict(caption='Rectangles on one short side, at the ratios the reports name: 1:1, 1:√2, 1:φ, 1:√3, 4:9, and Markowsky\'s modal choice 1.83.', units='ratio to the short side', file=M, key='2.1 φ-preference empirics',
        shapes=[s for i, (w, lab) in enumerate([(1, '1 : 1'), (math.sqrt(2), '1 : √2'), ((1 + 5 ** 0.5) / 2, '1 : φ'), (math.sqrt(3), '1 : √3'), (9 / 4, '4 : 9'), (1.83, '1.83')]) for s in
                (rect(0, -1.4 * i, w, 1, accent=(lab in ('1 : 1', '4 : 9'))), text(w + 0.45, -1.4 * i + 0.5, lab))],
        computed=['√2, φ, √3 and 9/4 drawn from their exact values; 1.83 from Markowsky (§2.1); 4:9 from the Parthenon page.']),
    plate='Choose φ ("Golden pentagram series") as a chosen proportion, not a secret. The Geometry lab draws the golden section and root rectangles with their exact constructions.'))

T.append(dict(id='girih', group='architecture', title='Girih, zellige and the five-fold problem',
    summary='Islamic star patterns on shrines and mosques were, by about 1200, designed from five equal-edged tiles whose strap lines run on across the joins. '
            'In the 15th century a self-similar version produced almost perfect quasi-crystalline order on a shrine in Isfahan. '
            'How the designers thought about it is a scholarly reconstruction. Five-fold order cannot repeat periodically, a theorem rather than a choice.',
    claims=[
        C('Lu and Steinhardt (Science, 2007): by about 1200 girih was reconceived as a tiling of 5 equilateral tiles (angles multiples of 36°) with strap lines continuing across edges; by the 15th century self-similar subdivision gave a near-perfect quasi-crystalline pattern (Darb-i Imam shrine, Isfahan, 1453).', 'HISTORICAL reconstruction + MATH', E, M, '4.2 Girih'),
        C('There is no evidence the designers used matching rules; their intent and method remain a scholarly reconstruction.', 'HISTORICAL reconstruction + MATH', CL, M, '4.2 Girih'),
        C('Five-fold order cannot be periodic (crystallographic restriction): decagonal stars live as motifs inside a periodic supercell, or as quasiperiodic order.', 'MATHEMATICAL/HISTORICAL', E, M, '0. Headline findings'),
        C('Maghrebi zellige: the circle divided into 8, 12 or 16 (four-fold family dominant); the eight-point khatam is two squares at 45°; a 16-point star by 22.5° bisection; named tesserae, assembled face down, grout hairlines.', 'HISTORICAL craft + MATH', E, M, '4.3 Zellige'),
        C('"The Alhambra contains all 17 wallpaper groups" is debated in detail (which patterns count, restored or original).', 'MATH', CL, M, '3. Symmetry groups'),
    ],
    diagram=dict(caption='The five girih tiles, edge a, angles in multiples of 36° (angle lists from the lab\'s geometry_constructions.json, girih_five_tiles).', units='a (tile edge)', file='geo', key='girih_five_tiles',
        shapes=None, computed=['Tile outlines computed from the stated angle lists with every edge equal.']),
    plate='Armatures "Decagram {10/3}" (ten-fold) and "Octagram {8/3}"; the khatam is the eight-point star of two squares. The Geometry lab draws the five tiles and their strap lines.'))

# ---------------------------------------------------------------------------------------------- acoustics
T.append(dict(id='acou_method', group='acoustics', title='Reading archaeoacoustics without fooling yourself',
    summary='Sound in an old building can be measured; meaning cannot be read off the measurement. The report separates three questions: '
            'what the space does now, what it did then, and whether anyone intended it. Any closed room of a few metres has low resonances, so finding one near a singing pitch is expected.',
    claims=[
        C('What the space does now: impulse response, reverberation time (T30, RT60), early decay, clarity, speech intelligibility, modal frequencies, measured by ISO 3382-1 practice with several source and receiver positions.', 'EMPIRICAL/MATHEMATICAL', E, S, '1.1 The three questions', scope='section'),
        C('What it did then needs a reconstruction of geometry, furnishings, occupancy and surfaces; each assumption widens the error. Auralization (dry sound convolved with a measured or modelled response) is a model, not a time machine.', 'EMPIRICAL/MATHEMATICAL', E, S, '1.1 The three questions', scope='section'),
        C('Whether it was intended, or what it meant, needs independent archaeological, textual or ethnographic evidence: any enclosed volume of a few metres must have low-frequency modes (half-wavelength about the room size).', 'EMPIRICAL/MATHEMATICAL', E, S, '1.1 The three questions', scope='section'),
    ],
    diagram=None,
    plate='None needed. If a plate refers to a sound study, the lab\'s rule is that it states which of the three questions the number answers.'))

T.append(dict(id='hypogeum', group='acoustics', title='Ħal Saflieni Hypogeum, Malta',
    summary='The Neolithic underground chambers of the Hypogeum have been measured with sine sweeps. They show a ladder of low resonances whose spacing is close to a whole tone, '
            'and simulations show the peaks are room modes of the rock geometry. One team argues the walls were shaped; another reports a different pair of resonances; '
            'claims about effects on the brain are quarantined.',
    claims=[
        C('Wolfe, Swanson and Till (2020): first full sine-sweep survey (45 s sweeps, 20 Hz–22.5 kHz, ISO 3382-1) of the inner middle-level chambers. Shared peaks at 37.2, 41.0, 46.1, 50.4, 57.1, 64.3, 72.7, 81.8 and 92.5 Hz; neighbouring ratios about 9:8 or 10:9 (a whole tone). A geometry-only 3-D wave simulation reproduces the peaks: they are room modes.', 'EMPIRICAL', E, S, '2.1 Ħal Saflieni Hypogeum'),
        C('The authors\' own caveats: cleared bare rock may differ from the ancient deposits; peak amplitudes resolved only to about 10 dB; the box model simplifies very irregular chambers.', 'EMPIRICAL', E, S, '2.1 Ħal Saflieni Hypogeum'),
        C('Till (2017, Antiquity): low-frequency reverberation up to about 16 s at 63 Hz; Oracle Chamber resonances about 41, 72 and 76 Hz (not a clean 110 Hz); the study does not set out to prove intent.', 'EMPIRICAL', E, S, '2.1 Ħal Saflieni Hypogeum'),
        C('The same authors argue the combined spectrum would need several separate walls tuned together to about 10–25 cm, so is "unlikely coincidental": an argument for deliberate shaping, offered as inference.', 'EMPIRICAL', CL, S, '2.1 Ħal Saflieni Hypogeum'),
        C('Debertolis, Coimbra and Eneix (2015): Oracle Room double resonance 70 + 114 Hz, excited by a male voice at those pitches or by percussion harmonics, sounds hanging 7–8 s. A weaker method, and in conflict with the sweep survey\'s peaks.', 'EMPIRICAL — weaker method', CL, S, '2.1 Ħal Saflieni Hypogeum'),
        C('These frequencies strongly affect brain activity.', 'SPECULATIVE', Q, S, '2.1 Ħal Saflieni Hypogeum',
          reason='It rests on preliminary EEG work and is tagged speculative pending replication.'),
        C('"The Hypogeum note."', 'untagged', Q, S, '2.1 Ħal Saflieni Hypogeum', scope='untagged',
          reason='70/114 Hz, the 72.7/81.8 Hz peaks with 41 Hz dominant, and the whole-tone ladder 37–93 Hz are kept as a conflict; source position matters, and the report says not to collapse them into one note.'),
    ],
    diagram=dict(caption='Shared resonance peaks of the inner chambers (Wolfe, Swanson & Till 2020). Measured room modes, shown as data; nothing is played.', units='Hz', file=S, key='2.1 Ħal Saflieni Hypogeum',
        shapes='BARS_HYPOGEUM', computed=[]),
    plate='Armature "Circle in 9" counts the nine peaks: a counting echo only. No plate should state a frequency as a power.'))

T.append(dict(id='caves', group='acoustics', title='Palaeolithic painted caves',
    summary='In several French caves, paintings cluster where the cave answers the voice most strongly. The correlation was measured; '
            'that people sang or held ceremonies there is a supposition, and the report quarantines it as intent.',
    claims=[
        C('Reznikoff (from 1983; Acoustics \'08) mapped vocal resonance points against painting locations (Niaux Salon Noir, Arcy-sur-Cure, Le Portel, Isturitz and others): most paintings lie at or within about 1 m of a resonance point; the best points are almost always marked; red dots in crawl tunnels sit at resonance maxima where no figure fits.', 'EMPIRICAL correlation', E, S, '2.2 Palaeolithic painted caves', scope='section'),
        C('Caveats: resonance and a smooth paintable wall may both follow chamber size and shape; vocal mapping depends on the observer; correlation is not demonstrated ritual.', 'EMPIRICAL correlation', E, S, '2.2 Palaeolithic painted caves', scope='section'),
        C('Chant or music was part of cave ceremonies around 20,000 BP.', 'SPECULATIVE intent', Q, S, '2.2 Palaeolithic painted caves', scope='section',
          reason='Scarre\'s 1989 summary presents it as supposition and notes the risk in the reconstruction.'),
    ],
    diagram=None,
    plate='The lab\'s labelled design idea: "place the image where the room answers the voice". For a plate, a centre that is a void, with the figure placed at the edge.'))

T.append(dict(id='stonehenge', group='acoustics', title='Stonehenge',
    summary='A 1:12 scale model of Stonehenge as it stood around 2200 BC shows that the stones held sound modestly: a little over half a second of reverberation and a few decibels of help to speech. '
            'Open stone circles are not cathedrals, and the authors do not claim acoustics was the purpose.',
    claims=[
        C('Cox, Fazenda and Greaney (2020): a 1:12 model of 157 stones (c.2200 BC), tested at frequencies scaled by 12. Mid-frequency reverberation 0.64 ± 0.03 s inside (about 0.8 s at low frequencies); speech raised about 4.3 dB on average by reflections; no strong echo.', 'EMPIRICAL model', E, S, '2.3 Stonehenge', scope='section'),
        C('The authors do not claim it was built for acoustics.', 'EMPIRICAL model', E, S, '2.3 Stonehenge', scope='section'),
    ],
    diagram=None,
    plate='Armature "Circle in 12" or "Circle in 10" as a ring of standing stones (a form echo; the stone count does not map onto the composer).'))

T.append(dict(id='chavin', group='acoustics', title='Chavín de Huántar, Peru',
    summary='The stone galleries at Chavín give short, dense, enveloping reflections, and shell trumpets excavated there are loud and rich in overtones. '
            'The idea of a "sounding oracle" that joined them is a proposed mechanism, quarantined as interpretation.',
    claims=[
        C('Stanford CCRMA: labyrinthine galleries (c.1500–400 BC) have short reverberation, dense early reflections and low inter-aural correlation, so sound feels enveloping and hard to place.', 'EMPIRICAL + HISTORICAL instruments', E, S, '2.4 Chavín de Huántar', scope='section'),
        C('Twenty Strombus galeatus shell trumpets (pututus), excavated in 2001, decorated, with cut mouthpieces and a V-notch, have rich overtones and were measured up to about 111 dBA at 1 m (a loudness, not a frequency).', 'EMPIRICAL + HISTORICAL instruments', E, S, '2.4 Chavín de Huántar', scope='section'),
        C('A "sounding oracle" linked the trumpets to the Lanzón Gallery and the Circular Plaza.', 'SPECULATIVE interpretation of EMPIRICAL data', Q, S, '2.4 Chavín de Huántar',
          reason='It is a proposed mechanism built on the measurements, not shown by them.'),
    ],
    diagram=None,
    plate='None. A gallery maze is better echoed by the labyrinth page\'s plate than by any sound claim.'))

T.append(dict(id='churches', group='acoustics', title='Cathedrals and great churches',
    summary='Long reverberation in great churches comes from volume, hard surfaces and linked spaces, and falls when the building is full. '
            'Measured times range from under a second in an open stone circle to over ten seconds under Hagia Sophia\'s dome. Chant fits stone through centuries of co-adaptation, not because it was designed by physics.',
    claims=[
        C('Ripon Cathedral: T30 (mid frequencies) 4.3 s in the nave, 2.7 s in the chancel; within the range cited as preferred for organ and Gregorian chant, poor for speech. One building, several acoustic rooms.', 'EMPIRICAL', E, S, '2.5 Cathedrals', scope='section'),
        C('Seville Cathedral: the standard parameters vary with configuration, source position and occupancy; there is no single "cathedral sound".', 'EMPIRICAL', E, S, '2.5 Cathedrals', scope='section'),
        C('Hagia Sophia: reverberation about 10 s with the source in the apse to over 11 s under the dome; peak about 12 s at 250–500 Hz, 8–10 s at 1–2 kHz; volume 255,800 m³. Icons of Sound (Pentcheva and Abel) convolved recorded chant with balloon-pop responses.', 'EMPIRICAL', E, S, '2.5 Cathedrals', scope='section'),
        C('Reading Byzantine ekphrasis as saying the church was "designed for reverberation".', 'HISTORICAL/SYMBOLIC interpretation', CL, S, '2.5 Cathedrals'),
        C('Pisa Baptistery: long reverberation, flutter echo and a whispering-gallery effect; liturgy favoured envelopment over intelligibility. St Paul\'s whispering gallery (about 34 m across): sound creeps round the wall (Rayleigh 1878/1910; Raman and Sutherland, Nature 1921), unlike focus-to-focus elliptical rooms.', 'EMPIRICAL', E, S, '2.5 Cathedrals', scope='section'),
        C('Why chant fits stone: one melodic line survives the smearing, slow stepwise motion, sustained vowels, modal finals. Co-adaptation over centuries, not proof that chant was designed by physics.', 'EMPIRICAL acoustics + HISTORICAL repertoire', E, S, '2.5 Cathedrals', scope='section'),
    ],
    diagram=dict(caption='Measured reverberation times from the report (Stonehenge model, §2.3; Ripon and Hagia Sophia, §2.5). Dashed: upper figure where sources give a range.', units='s', file=S, key='2.5 Cathedrals',
        shapes='BARS_RT', computed=[]),
    plate='None for sound. For the building, see the Gothic cathedral and domes pages.'))

T.append(dict(id='frequencies', group='acoustics', title='Quarantined frequency claims: 110/111 Hz, solfeggio, 432 Hz, bowls, cymatics',
    summary='A few measured findings sit underneath a large shell of popular claims about "healing frequencies". The report keeps the findings, '
            'states where the claims came from, and quarantines every efficacy claim. Nothing on this page plays a sound or claims an effect.',
    claims=[
        C('Jahn, Devereux and Ibison (1996, J. Acoust. Soc. Am.) reported strong resonances at 95–120 Hz in six British and Irish Neolithic chambers.', 'EMPIRICAL', E, S, '1.2 The 95–120 Hz'),
        C('Cook, Pajot and Leuchter (2008) played 90, 100, 110, 120 and 130 Hz tones to 30 healthy adults under EEG: left-temporal activity was lower at 110 Hz and prefrontal asymmetry shifted right. The authors called it a pilot needing a wider study; it tested 110 Hz, not 111 Hz; an EEG difference is not a clinical benefit.', 'EMPIRICAL', E, S, '1.2 The 95–120 Hz'),
        C('Guido of Arezzo\'s 11th-century syllables (ut, re, mi …) are historical.', 'HISTORICAL', E, S, '1.3 Solfeggio, 432 Hz'),
        C('528 Hz is about C5 + 16 cents with A4 = 440.', 'untagged', E, S, '1.3 Solfeggio, 432 Hz', scope='untagged'),
        C('Ancient temples were tuned to 111 Hz to heal, regenerate cells, release endorphins or shift consciousness.', 'SPECULATIVE', Q, S, '1.2 The 95–120 Hz',
          reason='No published human study supports the cell or endorphin versions, intent is contested, and the one EEG pilot tested 110 Hz. The lab may use 110 Hz only as a labelled design tone, never as a health claim.'),
        C('The solfeggio frequencies 396/417/528/639/741/852 Hz are medieval healing tones.', 'SPECULATIVE', Q, S, '1.3 Solfeggio, 432 Hz',
          reason='They are not medieval: popularised through Joseph Puleo\'s numerology on Numbers 7 and Horowitz\'s 1999 Healing Codes for the Biological Apocalypse. The most-cited study had n = 9 and 5 minutes of music and cannot separate frequency from music or expectation; DNA-repair claims have no peer-reviewed support.'),
        C('432 Hz is a cosmic standard superior to 440 Hz.', 'SPECULATIVE', Q, S, '1.3 Solfeggio, 432 Hz',
          reason='The studies are small pilots (for example n = 33, about 4.8 bpm heart-rate difference): interesting, unreplicated, not a standard. Such sets may appear only as modern wellness mythology with their origin stated.'),
        C('Singing bowls are ancient Tibetan secret, chakra-tuned healing instruments.', 'SPECULATIVE', Q, S, '4.4 Singing bowls',
          reason='Documented Tibetan liturgical sound centres on bell and vajra, tingsha, conch, drums and long horns; bowl meditation studies are small or pre-post. The physics of the bowl is measured; provenance and healing claims are not.'),
        C('Cymatic figures reveal the inherent sacred or healing geometry of a tone, word or place (Jenny\'s universal form-principle, CymaScope).', 'SPECULATIVE', Q, S, '6.2 Faraday waves',
          reason='The symmetry largely follows the container: a circular dish cannot help making centred figures. The photographs are real modal patterns; the gloss is not shown by them.'),
    ],
    diagram=None,
    plate='None. The lab\'s rule bars frequency efficacy from product copy, and the composer has no place for it.'))


# ----------------------------------------------------------------------------------------------- build, check, write
def resolve():
    out = []; problems = []; counts = {}
    for t in T:
        claims = []
        for c in t['claims']:
            head, body = section(c['file'], c['key'])
            assert c['bucket'] in (E, CL, Q), c
            if 'SPEC' in c['tag'].upper(): assert c['bucket'] == Q, ('SPEC outside Quarantined', c['text'])
            if c['bucket'] == Q: assert c['reason'], ('Quarantined without reason', c['text'])
            if c['scope'] != 'untagged' and c['tag'] != 'untagged':
                # the tag (or each part of it) must be written in the cited section
                for part in re.split(r'[;,]\s*|\s*\+\s*', c['tag']):
                    if part and part not in body: problems.append(f"tag '{part}' not in {FILES[c['file']]} § {head}: {c['text'][:60]}")
            for n in nums(c['text'] + ' ' + c['reason']) - nums(body):
                problems.append(f"number {n} not in {FILES[c['file']]} § {head}: {c['text'][:60]}")
            claims.append({'text': c['text'], 'tag': c['tag'], 'scope': c['scope'], 'bucket': c['bucket'], 'reason': c['reason'],
                           'cite': f"{FILES[c['file']]} · {head}"})
            fam = re.split(r'[/ ;,+—-]', c['tag'].strip())[0].upper() or 'UNTAGGED'
            counts[fam] = counts.get(fam, 0) + 1
        d = t['diagram']
        if d:
            if d['file'] == 'geo':
                shapes, step = girih_tiles(); cite = 'geometry_constructions.json · girih_five_tiles'; body = step
            else:
                head, body = section(d['file'], d['key']); cite = f"{FILES[d['file']]} · {head}"; shapes = d['shapes']
                if shapes == 'BARS_HYPOGEUM':
                    shapes = [x for x in bars([(f'{v}', v, None) for v in (37.2, 41.0, 46.1, 50.4, 57.1, 64.3, 72.7, 81.8, 92.5)], 'Hz', gap=0.6) if not (x['t'] == 'text' and not x['s'].endswith('Hz'))]
                elif shapes == 'BARS_RT':
                    _, b23 = section(S, '2.3 Stonehenge'); body = body + '\n' + b23
                    shapes = bars([('Stonehenge (model)', 0.64, None), ('Ripon chancel', 2.7, None), ('Ripon nave', 4.3, None), ('Hagia Sophia', 10, 11)], 's', gap=1.6)
            labels = ' '.join([d['caption']] + [s['s'] for s in shapes if s['t'] == 'text'])
            topic_text = body + '\n' + '\n'.join(section(c['file'], c['key'])[1] for c in t['claims'])
            for n in nums(labels) - nums(topic_text):
                problems.append(f"diagram number {n} not in its source: {t['id']}")
            d = {'caption': d['caption'], 'units': d['units'], 'cite': cite, 'shapes': shapes, 'computed': d['computed']}
        for n in nums(t['summary']):
            if not any(n in nums(section(c['file'], c['key'])[1]) for c in t['claims']): problems.append(f"summary number {n} not in any cited section: {t['id']}")
        out.append({'id': t['id'], 'group': t['group'], 'title': t['title'], 'summary': t['summary'], 'claims': claims, 'diagram': d, 'plate': t['plate']})
    return out, problems, counts


topics, problems, counts = resolve()
blob = json.dumps(topics, ensure_ascii=False)
assert 'Tony' not in blob and '@' not in blob, 'personal data in output'
if problems:
    print('\n'.join(problems)); raise SystemExit(f'{len(problems)} problems')
legend = {
    'buckets': {E: 'Measured, mathematical, or attested in a dated text or building.',
                CL: 'Meanings, practices, readings, inferences and debated items: true as reports of a tradition or a scholar, not as physical fact.',
                Q: 'Marked speculative or barred from product copy by the lab, shown with its reason. Never presented as fact.'},
    'tags': 'Tags are the reports\' own, unchanged. 08 uses EMP, MATH, HIST, SYMB, RIT, SPEC; 09 uses EMPIRICAL, MATHEMATICAL, HISTORICAL, SYMBOLIC, RITUAL_PRACTICE, SPECULATIVE, TECHNICAL; 07 uses MATHEMATICAL, HISTORICAL, SYMBOLIC, RITUAL, EMPIRICAL. "section" means the report tags the whole section, not the sentence; "untagged" means the report gives no tag there.',
    'source': 'ARS SACRA research atlas RA-001 (the owner\'s lab), reports 07, 08 and 09, compiled 2026-12-20 from web research; and data/geometry_constructions.json.',
}
os.makedirs(os.path.dirname(OUT), exist_ok=True)
json.dump({'schema': 'hyparxis.sacred_architecture/1', 'legend': legend, 'topics': topics}, open(OUT, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
by_bucket = {b: sum(1 for t in topics for c in t['claims'] if c['bucket'] == b) for b in (E, CL, Q)}
print(f"topics {len(topics)} ({sum(1 for t in topics if t['group'] == 'architecture')} architecture, {sum(1 for t in topics if t['group'] == 'acoustics')} acoustics), "
      f"claims {sum(len(t['claims']) for t in topics)}, diagrams {sum(1 for t in topics if t['diagram'])}; buckets {by_bucket}; tag families {dict(sorted(counts.items()))}")
