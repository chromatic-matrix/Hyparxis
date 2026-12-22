"""The film commission (22 Dec 2026, owner: 1,050 credits). Every film starts from a finished still, because stills cost no credits and fix the look before a film is paid for.
FILMS rows: key, title, place, group, wave, seconds, ratio, use, still (words) or '@<registry key>' of a picture of the same ratio, beats, stays, camera, sound, reject.
kind: loop = same picture as first and last frame; end = first and last frame are two pictures; go = first frame only, ending as written.
Wave 1 is what the app needs first; 2 follows; 3 waits for the free daily credits."""
LOCK = 'Locked camera, as if on a stone plinth: no pan, tilt, zoom, focus change or shake'
F = []
def f(kind, key, title, d, g, w, sec, ar, use, still, beats, stays, cam=LOCK, snd='none', rej='', still2=''):
    F.append(dict(kind=kind, key=key, title=title, d=d, g=g, w=w, sec=sec, ar=ar, use=use, still=still, beats=beats, stays=stays, cam=cam, snd=snd, rej=rej, still2=still2))
T, V = '9:16', '16:9'

# 1. The five living halls ------------------------------------------------------------------------------------------------
H = 'Living halls'
f('loop','hall-today','Today hall, living',  'Today',H,1,8,T,'Behind the Today tab at night','@hall__today-night__v1',
  ['one ring spreads from the middle of the lotus pool, no wider than a hand','the ring reaches the stone edge and the reflected starlight bends once along it','the water settles until it is exactly the first picture again'],
  'the door jambs, the sill, the colonnade, every lotus and every star in the sky', rej='flowers open, stars slide, or the frame breathes')
f('loop','hall-cosmos','Cosmos hall, living','Cosmos',H,1,8,T,'Behind the Cosmos tab at night','@hall__cosmos-night__v1',
  ['two or three stars in the dome slot twinkle, slightly brighter, then back','a thread of fine dust drifts through the lamplight near the stair and thins out','all stars return to their first brightness'],
  'the ribs, the coffers, the stair and the position of every star. The star field does not travel or turn', rej='stars move, streak or multiply')
f('loop','hall-grimoire','Grimoire hall, living','Grimoire',H,1,8,T,'Behind the Grimoire tab at night','@hall__grimoire-night__v1',
  ['the light on the gilded bindings swells very gently, as if one candle out of sight drew a breath','a thin thread of smoke rises at the edge of the frame and dissolves before the vault','the light falls back to where it began'],
  'the lectern, the closed book, the shelves and the painted vault. The book never opens', rej='the book opens, or marks appear on the bindings')
f('loop','hall-workshop','Workshop hall, living','Workshop',H,1,8,T,'Behind the Workshop tab at night','@hall__workshop-night__v1',
  ['fine metal dust sinks slowly through the one beam of light','one coal in the small hearth glows brighter and dims','the last dust passes out of the beam and the light is as at the start'],
  'every tool, the anvil, the bowl of blue powder and the blank silver disc', rej='tools shift, hands appear, or the disc gains a mark')
f('loop','hall-archive','Archive hall, living','Archive',H,1,8,T,'Behind the Archive tab at night','@hall__archive-night__v1',
  ['the folded silk in the open drawer lifts at one corner in a faint draught','the corner hangs for a moment and lies down again','one painted star in the vault catches the lamplight and lets it go'],
  'all drawers, cabinets and the vault. No drawer moves', rej='drawers slide or labels appear')
for a, b in (('today','the first sun moves by the width of a finger along the inlaid sill and slides back as a thin cloud passes'),('cosmos','daylight in the dome slot softens as high cloud passes, then clears'),('grimoire','a bar of window light on the floor fades and returns as a cloud passes'),('workshop','sunlight on the blue enamel powder brightens, flashes once and calms'),('archive','a cool shaft of daylight from the stair dims and recovers')):
    f('loop',f'hall-{a}-day',f'{a.capitalize()} hall by day, living',a.capitalize(),H,3,8,T,f'Behind the {a.capitalize()} tab by day',f'@hall__{a}-day__v1',[b,'nothing else in the picture changes','the light ends exactly as it began'],'everything solid. Only light changes',rej='any object moves')

# 2. Opening --------------------------------------------------------------------------------------------------------------
f('go','opening','The gate opens','Everywhere','Opening and closing',1,6,T,'First seconds of the app, can be skipped','@identity__splash__v1',
  ['the hair of gold light between the two leaves of the gate widens','both leaves swing inward together, heavy and even, on real hinges; light pours over the threshold and along the carved jambs','the light fills the whole frame and ends as one plain warm gold-white field with nothing in it'],
  'the jambs, the lintel and the paving', cam='The camera stands still until the gate is half open, then moves forward slowly and evenly, no more than one step', snd='one deep stone-and-bronze hinge sound, then quiet air', rej='the leaves open unevenly, or a figure stands in the light')
f('go','closing','The gate closes','Everywhere','Opening and closing',2,6,T,'When a rite or a session is closed','the same tall dark temple gate as the opening picture, both leaves standing wide open, warm lamplit court visible beyond, empty',
  ['both leaves of the gate begin to swing shut together','the light on the paving narrows to one line','the leaves meet, the line goes out, and the carved gate stands dark and whole'],
  'the jambs, the lintel and the paving', snd='a slow heavy door, one soft final knock', rej='the leaves cross or pass through each other')

# 3. Gazing and practice --------------------------------------------------------------------------------------------------
G = 'Gazing and breath'
f('loop','candle','Candle for gazing','Workshop',G,1,8,T,'Candle gazing, focus timer, candle rites','one plain beeswax candle, close, its flame exactly in the centre of the frame, on a background of pure unlit black, no holder ornament, no table edge',
  ['the flame stands tall and still','it leans a very little to the left, recovers, leans less to the right','it stands tall and still again, the same height as at the start'],
  'the wax, the wick and the black background. The wax does not melt or drip', rej='a second flame, sparks, or the black turns grey')
f('loop','flame-breath','Breathing flame','Workshop',G,1,8,T,'Paces the breath: four seconds in, four seconds out','one oil lamp flame seen straight on, exactly centred, on pure unlit black, a thin gold rim of the lamp just visible at the bottom',
  ['over the first four seconds the flame grows steadily to one and a half times its height, and the glow on the rim grows with it','over the last four seconds it sinks steadily back to its first height','one single swell, smooth as a breath, no flicker'],
  'the lamp rim and the black background', rej='the swell stutters or happens twice')
f('loop','incense','Incense for gazing','Workshop',G,1,8,T,'Behind prayers, incense rites and meditation','one single stick of incense near the bottom of the frame, its tip glowing, a thin column of white smoke rising the full height on pure unlit black',
  ['the smoke rises straight for a third of the frame, then opens into two slow curls','the curls widen, thin and dissolve near the top','new smoke has taken their place and the column stands as in the first picture'],
  'the stick, its ember and the black background', rej='the smoke forms faces, letters or figures')
f('loop','black-mirror','Black mirror','Workshop',G,1,8,T,'Scrying screen','a round black obsidian mirror in a narrow worn silver rim, seen exactly straight on, filling the width of the frame, its surface empty and dark',
  ['a breath of grey mist gathers deep under the surface','it turns once, slowly, and thins','the surface is empty and dark as before'],
  'the silver rim and everything outside it. Nothing recognisable ever forms in the mist', rej='any face, eye, figure or room appears')
f('loop','water-bowl','Bowl of still water','Workshop',G,1,8,T,'Water scrying and lunar practice','a wide silver bowl of dark water seen from straight above, exactly centred, one small moon reflected in it, black cloth around',
  ['one drop falls out of sight and a single ring opens from the centre','the reflected moon breaks into bright pieces and gathers again','the water is flat and the moon whole, exactly as at the start'],
  'the bowl and the cloth', rej='the moon changes shape or phase after it gathers')
f('loop','crystal-sphere','Crystal sphere','Workshop',G,2,8,T,'Scrying screen','a clear rock crystal sphere on a small brass ring, exactly centred, dark blue cloth, one unseen candle reflected as a single point of light',
  ['the point of light warms and a faint veil inside the crystal catches it','the veil drifts across and clears','the point of light is as it was'],
  'the sphere, its natural veils and flaws, the ring and the cloth', rej='images form inside the sphere')
f('loop','starfield','Drifting stars','Cosmos',G,1,8,T,'Behind astral, dream and planetary practice','a deep natural night sky filling the frame, many faint stars and a soft band of the Milky Way, no horizon, no planet, no nebula colours',
  ['a few stars twinkle, each at its own moment','one very faint meteor crosses a corner and is gone','the sky is exactly as in the first picture'],
  'the position of every star', rej='the sky zooms, spins or flies forward')
f('loop','lotus-breath','Lotus that breathes','Workshop',G,2,8,T,'Breath and heart practice','one blue lotus half open on black water, seen slightly from above, exactly centred, a warm glow deep in its heart',
  ['over four seconds the petals open by a small, equal amount and the glow rises','over four seconds they fold back and the glow sinks','the flower is exactly as half open as at first'],
  'the leaf, the water and the number of petals', rej='petals are added or the flower turns')
f('loop','hearth','Hearth fire','Workshop',G,2,8,T,'Fire practice and long reading','a low hearth fire seen straight on, burnt oak logs with bright coals, black stone behind',
  ['small flames run along the upper log','one log settles by a finger’s width and a few sparks rise and die','the flames are as low as they were at the start'],
  'the hearth stones and the shape of the coals', rej='the fire grows or jumps')
f('loop','rain-court','Rain in a stone court','Workshop',G,2,8,T,'Before sleep, with the rain sound','a small stone court at night in steady soft rain, one lamp under an arch, a shallow basin brimming in the middle',
  ['rain falls evenly and rings open and close all over the basin','the lamp’s reflection trembles in the wet paving','the rain goes on at exactly the same strength'],
  'the arch, the lamp and the walls', rej='the rain changes direction or strength')
f('loop','ink','Ink in water','Workshop',G,3,8,T,'Free association and dream journal','a tall clear glass of still water against plain ivory, a small cloud of black ink already hanging in the middle',
  ['the ink cloud unfolds slowly into soft branches','the branches drift and turn once','they draw together into the same small cloud as at the start'],
  'the glass and the ivory ground', rej='the ink forms a face or a letter')
f('go','stairs-down','Ten steps down','Workshop',G,2,8,T,'Induction for trance and pathworking; the app counts the steps','a straight stone stair leading down between two plain walls, one small lamp on every second step, a soft blue darkness at the bottom',
  ['the view moves down at the pace of a slow breath','lamp after lamp passes on the left and falls behind','the soft blue darkness fills the frame and stays'],
  'the walls and the lamps', cam='One smooth forward and downward glide at constant slow speed, eyes level, no bob, no turn', snd='very quiet air in a stone passage', rej='the steps change width or the view speeds up')
f('go','stairs-up','Ten steps back up','Workshop',G,2,8,T,'Return from trance; follows the stair down','the same stone stair seen from its foot looking up, one small lamp on every second step, morning light at the top',
  ['the view climbs at the pace of a slow breath','the air turns from blue to clear warm daylight','plain bright morning light fills the frame and stays'],
  'the walls and the lamps', cam='One smooth forward and upward glide at constant slow speed, eyes level, no bob, no turn', snd='very quiet air, then one far bird', rej='the end is a glare rather than daylight')

# 4. Planetary hours ------------------------------------------------------------------------------------------------------
P = 'Planetary hours'
for pl, b, s in (('Saturn',['one dry leaf still on the bare branch trembles','frost on the wall catches the low sun, a small cold glint that fades','the leaf is still'],'the tree, the wall, the snow and the shadow on the dial'),
  ('Jupiter',['a break in the clouds lets a broad patch of sun cross the oaks','the leaves move together once in a mild wind','the light and the leaves return to where they were'],'the terrace, the trunks and the shadow on the dial'),
  ('Mars',['the watch-fire flares by a hand and drops','its red light runs up the rock and back down','the fire burns as at the start'],'the gorge, the stones and the shadow on the dial'),
  ('Sun',['the gold in the court brightens as the last haze clears','one clean gleam travels along a gilded edge','the haze returns and the gold is as it was'],'the court, the hills and the shadow on the dial'),
  ('Venus',['blossom petals fall, three or four, turning','the green sea behind lifts and lowers once','no petal is left in the air'],'the trees, the fruit and the shadow on the dial'),
  ('Mercury',['the flags lift one after another as a gust passes along the bridge','the last flag snaps lightly','all flags hang as at the start'],'the bridge, the stalls and the shadow on the dial. The flags stay plain coloured cloth'),
  ('Moon',['a thin sheet of tide slides over the causeway stones','it draws back and leaves them shining','the stones are as wet as at the start'],'the island, the causeway and the shadow on the dial')):
    f('loop','hour-'+pl,f'Hour of {pl}, living','Today',P,1,8,V,f'Hour card on Today in the hour of {pl}',f'@hour__{pl.lower()}-day__v1',b,s,rej='people appear, or the shadow on the dial moves')

# 5. Elements -------------------------------------------------------------------------------------------------------------
E_ = 'Elements'
f('loop','element-fire','Fire, whole frame','Grimoire',E_,1,8,T,'Fire quarter, fire pentagrams, southern watchtower','a wall of clean orange and gold flame filling the whole frame from edge to edge, real wood fire, deep blacks between the tongues',
  ['the flames climb in long slow tongues','a darker gap opens in the middle and closes','the wall of flame has the same shape as at the start'],'nothing solid is in the picture; the flames fill every edge the whole time',rej='logs, sparks showers or figures appear')
f('loop','element-water','Water, whole frame','Grimoire',E_,1,8,T,'Water quarter, water pentagrams, western watchtower','deep clear blue-green water filling the whole frame, seen from just under the surface looking up, light nets moving on it',
  ['the nets of light widen and slide slowly to the right','one long swell lifts and lowers the surface','the light is as at the start'],'nothing solid is in the picture; no fish, no bubbles, no shore',rej='the surface breaks or an object appears')
f('loop','element-air','Air, whole frame','Grimoire',E_,1,8,T,'Air quarter, air pentagrams, eastern watchtower','high white and pale gold cloud filling the whole frame at sunrise, seen from inside the sky, no ground',
  ['the nearer cloud drifts left while the far cloud hardly moves','a window of clear blue opens and closes','the clouds stand as at the start'],'nothing solid is in the picture; no birds, no sun disc, no horizon',rej='the view flies forward')
f('loop','element-earth','Earth, whole frame','Grimoire',E_,1,8,T,'Earth quarter, earth pentagrams, northern watchtower','a close wall of dark living earth filling the whole frame: moss, roots, small quartz and a trickle of water, soft side light',
  ['the thread of water runs and glints over a piece of quartz','a tiny fern tip uncurls a little and rests back','light and water are as at the start'],'the stones, roots and moss',rej='insects crawl or plants grow quickly')
f('loop','element-spirit','Spirit, whole frame','Grimoire',E_,2,8,T,'Spirit pentagrams and the centre of the circle','a field of soft white light with the faintest mother-of-pearl colours, filling the whole frame, no centre and no object',
  ['a slow warmth passes through the light from below upward','the pearl colours turn by a little','the light is exactly as at the start'],'nothing solid is in the picture; no rays, no star, no figure',rej='rays, a face or a tunnel appears')

# 6. Moments of a rite ----------------------------------------------------------------------------------------------------
R = 'Moments of a rite'
f('go','lamp-lit','The lamp is lit','Grimoire',R,1,4,T,'A rite or a prayer begins','one small unlit bronze oil lamp on dark stone, exactly centred, wick clean and oiled, near darkness',
  ['a taper’s small flame comes in from the right edge and touches the wick','the wick catches and the taper leaves by the same way','the flame settles and warm light rests on the stone'],'the lamp and the stone. Only the taper and its flame enter; no hand is seen',snd='a soft catch of flame',rej='a hand appears or the lamp changes shape')
f('go','lamp-out','The lamp is put out','Grimoire',R,1,4,T,'A rite ends','the same small bronze oil lamp on dark stone, exactly centred, burning with one steady flame',
  ['the flame draws down to a blue bead','it goes out and one thread of smoke rises','the smoke thins and the dark stone is still'],'the lamp and the stone',snd='almost nothing, one breath of air',rej='the lamp relights')
f('go','veil-parts','The veil parts','Grimoire',R,1,6,T,'Opening of the temple; next picture follows','a heavy woven veil in deep violet and gold hanging from edge to edge and top to bottom, closed at the middle, plain woven pattern without signs',
  ['the two halves stir as if from a breath behind them','they draw apart evenly to left and right, the folds gathering','clear soft white light fills the space between and then the whole frame'],'the pattern of the cloth. The folds move like heavy wool, not like silk',snd='heavy cloth moving, wooden rings',rej='a figure stands behind the veil')
f('go','veil-closes','The veil closes','Grimoire',R,2,6,T,'Closing of the temple','the same violet and gold woven veil drawn open to both edges, soft white light between the halves',
  ['the halves move toward each other from both sides','the light narrows to a line and goes','the closed veil hangs, sways once and is still'],'the pattern of the cloth',snd='heavy cloth moving, wooden rings',rej='the halves overlap wrongly or change colour')
f('go','incense-on-coal','Incense on the coal','Grimoire',R,1,6,T,'The incense step of a rite','a glowing charcoal in a small brass censer seen from slightly above, three grains of golden resin already lying on it, dark background',
  ['the resin softens and shines','it bubbles at the edge and the first white smoke comes','a full slow column of smoke rises past the top of the frame'],'the censer and the coal',snd='a faint crackle',rej='flames shoot up')
f('go','water-poured','Water and salt','Grimoire',R,2,6,T,'Purification step of a rite','a white stone basin of clear water seen from slightly above, a small heap of salt on the rim, plain linen beneath',
  ['the salt slides from the rim into the water in one soft fall','it sinks, whirls once and dissolves','the water clears and one ring runs out to the edge'],'the basin, the rim and the linen',snd='one soft pour and quiet water',rej='hands appear or the water clouds over and stays')
f('go','bell','One stroke of the bell','Grimoire',R,2,4,T,'Marks a bell or battery in a rite','one small silver hand bell hanging still on a dark cord, exactly centred, plain dark background',
  ['a small wooden striker swings in from the right and touches the rim once','the bell trembles and swings by a finger’s width','it comes to rest'],'the cord and the background',snd='one clear silver bell stroke that rings out fully',rej='more than one stroke')
f('go','wax-seal','The wax is sealed','Workshop',R,2,6,T,'A pact, vow or talisman record is saved','a folded sheet of plain vellum with a pool of fresh red wax in the middle, exactly centred, a plain brass stamp standing beside it',
  ['the stamp rises, moves over the wax and comes straight down','it presses, rests and lifts straight away','a clean round impression remains, its middle a smooth empty field with a beaded edge'],'the vellum. The impression carries no sign at all; the app adds the real one',snd='wax pressed, a small lift',rej='any letter or sign appears in the wax')
f('go','brazier','The brazier takes fire','Grimoire',R,2,6,T,'Evocation and fire rites','a bronze brazier on three feet on bare paving at night, filled with laid dry wood, unlit, seen straight on',
  ['a small flame wakes low in the wood','it climbs until the whole brazier burns with a steady fire','the light reaches the paving in a wide circle and holds'],'the brazier, its feet and the paving',snd='wood catching fire',rej='the fire explodes upward')
f('go','licence','The licence to depart','Grimoire',R,1,6,T,'After every evocation: the door is held open and closed in peace','a heavy wooden door standing open to a quiet starlit night, the last smoke of incense drifting toward it across a stone floor',
  ['the smoke gathers and moves out through the open door','the threshold is empty and the night outside is calm','the door swings gently shut and stays shut'],'the room, the floor and the stars',snd='soft air, then a door closing gently',rej='the smoke takes the form of a figure')

# 7. Palace entrances (they end in light; the app then fades into the hall picture, so no second frame of another shape is needed) ----
Q = 'Palace entrances'
GATE = [('akashic-library','The Akashic Library','the crystal door turns clear from its edges inward','deep blue light'),('halls-of-amenti','The Halls of Amenti','the two granite leaves grind apart over the sill','soft lamp-gold light'),
 ('hall-of-records','The Hall of Records','the limestone slab sinks straight down into the floor','dusty sunlight'),('temple-of-thoth','The Temple of Djehuti','two bronze leaves open and moonlight comes over the water behind them','silver moonlight'),
 ('palace-of-the-muses','The Palace of the Nine Muses','the white marble door swings inward on one quiet hinge','clear morning light'),('zodiacal-chambers','The Twelve Zodiacal Chambers','the round bronze door rolls aside into the wall','violet dusk light'),
 ('elemental-realms','The Four Elemental Realms','the stone door divides into four quarters that slide outward','light that is warm on one side and cool on the other'),('chamber-of-quintessence','The Chamber of Quintessence','the mother-of-pearl door opens like the iris of an eye','pearl-white light'),
 ('alchemical-laboratory','The Alchemical Laboratory','the iron-bound oak door is drawn open inward','orange furnace light'),('hermetic-library','The Hermetic Library','two walnut leaves open inward','amber reading light'),
 ('temple-of-languages','The Temple of Sacred Languages','eight thin panels of stone fold back in turn','cool white light'),('hall-of-geometry','The Hall of Sacred Geometry','the plain white door slides exactly upward','even white light'),
 ('celestial-observatory','The Celestial Observatory','the copper door swings out and night air moves a cord','starlight'),('chamber-of-names','The Chamber of Divine Names','the onyx door grows bright from within and swings inward','milk-white light'),
 ('angelic-archives','The Angelic Archives','the tall narrow gold door opens a hand, waits, and opens fully','gold light'),('egyptian-mysteries','The Egyptian Mystery Temple','the cedar doors with bronze bands open inward','deep amber light'),
 ('greek-mysteries','The Greek Mystery Temple','the heavy doors part and torchlight flares behind them, then steadies','red-gold torchlight'),('temple-of-correspondences','The Temple of Correspondences','seven bars of seven metals draw back one after another and the door opens','light of seven soft colours that merge to white'),
 ('infinite-library','The Infinite Library','the dark wooden door opens on another door, which opens as well','lamp-yellow light'),('sacred-garden','The Sacred Garden','the painted garden gate opens inward and leaves stir behind it','green-gold sunlight'),
 ('gold-hypercube','The Gold-Lined Hypercube','the square gold door turns once on its centre and is gone into its own edge','plain gold light')]
for n, (k, t, how, li) in enumerate(GATE):
    f('go','enter-'+k,f'Entering {t}','Workshop',Q,1 if n in (0,1,3) else (2 if n < 10 else 3),6,T,f'Entrance to “{t}”; the app fades into the hall picture',f'@palace__{k}-gate__v1',
      ['the closed entrance stands still for a moment',how,f'{li} fills the opening and then the whole frame, which ends as one plain soft field of that colour'],'the wall around the entrance and the ground before it',
      cam='The camera moves straight toward the entrance at a slow walking pace, eyes level, no bob, no turn', snd='only the sound of this door and the air behind it',rej='the building changes shape, or a person or the inside of a different room appears')

# 8. Temples of the Tree --------------------------------------------------------------------------------------------------
S_ = 'Temples of the Tree'
for n, k, b, s in ((1,'Kether',['the brilliance above the cloud grows by a little and rests','a slow wave passes through the cloud below','light and cloud are as at the start'],'the altar and the summit'),(2,'Chokmah',['single stars in the dome kindle and fade, never two at once','the grey-blue air clears and dims once','the dome is as at the start'],'the altar, the floor and the ribs of the dome'),
  (3,'Binah',['one long black swell passes under the veil of sky','the veil lifts at its lower edge and falls','the sea is as level as at the start'],'the altar and the shore'),(4,'Chesed',['the last rain drips from the cornice, three bright drops','a patch of blue light moves over the floor and back','the hall is as at the start'],'the pillars and the altar'),
  (5,'Geburah',['the forge breathes: the coals go from red to orange','a few sparks rise straight up and go out','the coals are red as at the start'],'the anvil, the racks and the altar'),(6,'Tiphareth',['sunlight slides over the rose and one petal catches fire with light','dust in the beam turns to gold','the light rests where it began'],'the rose, the plain cross-shaped support and the altar'),
  (7,'Netzach',['the roses nod together in a warm wind','two petals fall and lie still at the edge of the frame','the roses stand as at the start'],'the copper pavilion and the altar'),(8,'Hod',['a point of light jumps from mirror to mirror across the hall','it returns by the same way','every mirror is as at the start'],'the lattice, the shelves and the altar'),
  (9,'Yesod',['the pool lifts and lowers and violet light climbs the cave wall','the light nets slide back down','the pool is as at the start'],'the cave, the altar and the reflection’s place'),(10,'Malkuth',['chaff drifts through the low sun in the barn door','a hanging sheaf turns a little and turns back','the barn is as at the start'],'the beams, the grain and the altar')):
    f('loop',f'temple-{n}-{k}',f'Temple of {k}, living','Grimoire',S_,2 if n >= 6 else 3,8,V,f'Pathworking and the page of {k}',f'@sephirah__temple-{n}-{k.lower()}__v1',b,s,rej='anything appears on the altar, or any sign appears')

# 9. Casting ---------------------------------------------------------------------------------------------------------------
C = 'Casting'
f('go','cards-shuffle','The cards are drawn together','Grimoire',C,1,4,T,'While the app shuffles; it shows no card face','a deck of cards with one plain serpent-pattern back lying in a loose fan on indigo velvet, seen from straight above, all face down',
  ['the fan closes from both ends into one deck','the deck squares itself','it lies still in the exact centre'],'the velvet and its border. Every card stays face down the whole time',snd='soft cards on cloth',rej='a card face shows, or the number of corners is wrong')
f('go','coins-fall','Three coins are thrown','Grimoire',C,2,4,T,'I Ching cast; ends before the coins land, because the app decides the throw','an empty dark lacquered tray seen from straight above, plain and polished',
  ['three round bronze coins with square holes, worn blank, drop in from the top of the frame, spinning on edge','they spin so fast that no side can be read','a soft veil of dust and light covers them before they come to rest, and the tray is seen again empty'],'the tray',snd='coins spinning on lacquer',rej='a coin comes to rest showing a side')
f('go','sand-smoothed','The sand is smoothed','Grimoire',C,2,4,T,'Geomancy; the app then draws the points','a shallow wooden box of fine pale sand seen from straight above, its surface disturbed by old furrows without pattern',
  ['a straight wooden edge enters from the left and moves across','the sand lies smooth behind it','the edge leaves on the right and the sand is perfectly even'],'the box',snd='wood over sand',rej='dots or figures appear in the sand')
f('go','runes-poured','The staves are poured','Grimoire',C,3,4,T,'Rune cast; the app draws the staves','a white linen cloth seen from straight above, empty, with one small closed leather bag at the top',
  ['the bag opens and small flat wooden staves tumble out','all of them are blank on every side','they come to rest scattered, none covering another'],'the cloth',snd='small wood on cloth',rej='any mark on a stave')
f('go','mirror-clears','The glass clears','Grimoire',C,3,4,T,'A reading is ready','a round glass filled with white mist in a plain dark frame, seen straight on',
  ['the mist turns once','it draws back from the middle to the rim','the glass is clear and dark and empty'],'the frame',rej='an image appears in the glass')

# 10. Turning points of the year ------------------------------------------------------------------------------------------
Y = 'Turning points of the year'
f('go','solstice-winter','Winter solstice','Today',Y,2,8,V,'Winter solstice; near the day itself','a long dark temple passage of huge stones seen from its innermost end looking out to a small square doorway, first grey light outside',
  ['the first edge of the sun stands in the doorway','one narrow beam runs down the whole length of the floor toward us','it reaches the innermost stone and the passage glows'],'the stones',snd='very quiet air',rej='the beam bends or comes from another side')
f('go','equinox','Equinox','Today',Y,3,8,V,'Spring and autumn equinox','a broad stone gate on a level plain seen exactly from the front, the sky divided evenly between night blue and day gold, sun below the horizon',
  ['the sun rises exactly in the middle of the gate','the shadows of both pillars fall to the same length','light and shadow stand equal'],'the gate and the plain',snd='light wind',rej='the sun rises to one side')
f('go','solstice-summer','Summer solstice','Today',Y,3,8,V,'Summer solstice','a round roofless temple court at noon with one straight pillar in the middle, seen from slightly above',
  ['the pillar’s shadow draws in toward its foot','it is as short as it will be all year','the whole court lies in full light and the air shimmers once'],'the walls and the pillar',snd='bees far off',rej='the shadow swings round quickly like a clock')
f('loop','eclipse-lunar','Copper Moon','Cosmos',Y,3,8,V,'Lunar eclipse days','@phase__eclipse-lunar__v1',['a few flakes of snow drift past','the copper light on the snow deepens a little and lightens','no flake is left in the air'],'the Moon, its colour and its place in the sky',rej='the Moon changes phase or moves')

# 11. The archive ---------------------------------------------------------------------------------------------------------
A = 'Books and records'
f('go','book-opens','A book opens','Archive',A,1,4,T,'A book is opened in the reading room','one closed old book with a plain tooled leather binding and gilt edges lying on dark wood, seen from straight above, exactly centred',
  ['the cover lifts and turns to the left','a few leaves follow it','two blank vellum pages lie open and flat, evenly lit'],'the table. Both pages are completely empty',snd='leather and vellum turning',rej='any writing on the pages or the cover')
f('go','page-turn','A page turns','Archive',A,2,4,T,'Next chapter','an open old book with two blank vellum pages seen from straight above, exactly centred on dark wood',
  ['the right page lifts at its lower corner','it turns over to the left in one curve','two blank pages lie flat again'],'the book’s left cover and the table',snd='one vellum page',rej='writing appears or two pages turn')
f('go','quill','The pen is laid down','Archive',A,3,4,T,'A journal entry is saved','a cut reed pen standing in a small pot of black ink beside a blank sheet, seen from slightly above',
  ['the pen lifts out, one drop falls back into the pot','it is laid down beside the sheet','nothing moves'],'the pot and the blank sheet. No hand is seen',snd='a drop and a small tap of wood',rej='writing or a hand appears')

# 12. The Great Work ------------------------------------------------------------------------------------------------------
W = 'The Great Work'
for n, k, still, b in ((1,'calcination','a clay crucible glowing white in a small brick furnace, grey salt inside it',['the salt cracks along its middle','it falls slowly to fine white ash','the white heat sinks to red over the ash']),(2,'solution','a rough green crystal hanging in a tall glass of clear water',['fine threads of green stream down from the crystal','the crystal shrinks until it is gone','the whole glass is one even clear green']),
  (3,'separation','a tall glass with one cloudy brown liquid',['the cloud begins to sink','a clear gold layer stands above and a black one below','the line between them is sharp and still']),(4,'conjunction','a glass egg with a red and a white rose on two stems growing toward each other',['the two stems lean together','they touch and bind into one stem','both roses stand open on one plant']),
  (5,'putrefaction','a sealed round flask holding dull red matter in near darkness',['the red matter darkens from the middle','a black skin closes over all of it','the flask is wholly black and one grey bubble rises']),(6,'congelation','a shallow glass dish of clear liquid in cold light',['one white needle starts at the rim','needles branch inward from every side','the dish is closed over with white crystal']),
  (7,'cibation','a warm glass retort with a little dry red earth, a silver spoon above it holding clear drops',['one drop falls and the earth drinks it','a second and a third fall','the earth is dark, soft and swells a little']),(8,'sublimation','a tall closed glass vessel with yellow matter at the bottom over a low flame',['a white vapour leaves the matter','it climbs the glass without touching the sides','it settles at the top as a rim of snow']),
  (9,'fermentation','a stone vat of heavy brown dough-like matter',['a slow bubble opens at the centre','gold froth spreads from it','the whole surface rises and shines']),(10,'exaltation','a round flask of dark oil lit from behind',['a film of colour spreads over the oil','it runs through green, blue, violet and rose like a peacock’s tail','the colours draw together into one clear white']),
  (11,'multiplication','one glowing red grain on a gold tray of dark powder',['the grain divides into two','each of the two divides, and again','the tray is full of small steady lights']),(12,'projection','an iron pan of molten grey lead with a pinch of red powder on a spoon above it',['the red powder falls on the lead','a gold spot opens where it fell and spreads in a ring','the whole surface is still, bright gold'])):
    f('go','alch-'+k,f'{k.capitalize()}, in motion','Grimoire',W,3,8,T,f'Shows the stage “{k}” as the old books describe it; a picture, not a recipe',still+', exactly centred, plain dark workshop behind',b,'the vessel, its place and the background',snd='only the quiet sound of the vessel and the fire',rej='the change jumps or a hand enters')

# 13. Craft and matter --------------------------------------------------------------------------------------------------
X_ = 'Craft and matter'
f('go','turn-scarab','A scarab turns','Workshop',X_,2,8,T,'Shows an object from all sides; also a study for the later 3D model','one lapis and gold winged scarab standing free on pure unlit black, seen exactly from the front, whole, sharp',
  ['the scarab turns to its left at one constant slow speed','its back and the other side come into view, every leg and wing cell keeping its shape','it completes exactly one full turn and stops in the first position'],'the light, the background and the height of the object',rej='the object changes shape, or the turn speeds up')
f('go','border-grows','The border grows','Archive',X_,2,8,T,'A new page or chapter opens','an empty clean vellum page seen exactly from above, one small green shoot in the lower left corner',
  ['the shoot climbs the left edge, putting out leaves and small gold flowers','it runs along the top and down the right edge','it closes the lower edge and stands complete, the inside of the page still empty'],'the page. The middle stays completely empty',rej='letters appear or the vine crosses the middle')
f('go','gold-leaf','Gold is laid','Workshop',X_,3,6,T,'A talisman or picture is finished','a round field of red clay ground on dark wood, seen from above, dull and even',
  ['a sheet of gold leaf comes down by itself, trembling, and lies flat over the round','its loose edges fold in and fall away','an unseen stone passes once and the gold turns bright and smooth'],'the wood around the round. No hand is seen',rej='any sign appears in the gold')
f('go','lotus-dawn','The lotus opens','Today',X_,2,8,T,'First opening of the day','one closed white lotus bud on still dark water, first grey light',
  ['light warms from the left edge','the petals open layer by layer from outside in','the open flower rests, its gold heart lit'],'the leaves and the horizon',snd='very quiet water, one early bird',rej='petals multiply or flicker')
f('go','moon-rise','The Moon comes up','Today',X_,3,8,V,'Night begins; the app shows the true phase separately','a calm dark sea and horizon, a glow behind thin cloud, no moon visible yet',
  ['the glow on the horizon brightens','its light runs toward us along the water as one path','the cloud keeps the disc hidden and the glow holds steady'],'the horizon',snd='slow small waves',rej='a moon disc of a wrong phase appears')
f('loop','mandala','A mandala that breathes','Workshop',X_,3,8,T,'Long gazing','an eightfold mandala of cut stone and gold petals on lapis, seen exactly from the front, filling the width',
  ['light passes slowly outward from the centre, ring after ring','it fades at the rim','the whole is as at the start'],'every petal and line. Only light moves; the figure does not turn',rej='the pattern rotates, melts or changes its count')
