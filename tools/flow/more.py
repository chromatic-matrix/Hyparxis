"""The wide inventory (22 Dec 2026): what the owner's V2.0 prompt and design brief name and the first registry lacked. G(set, heading, ratio, kind, tradition, rule, lines). A line is 'key|subject'."""
M = []
def G(s, head, ar, lines, trad='', rule='', kind='image', det='maximal', med=None, w=2):
    for l in [x.strip() for x in lines.strip().split('\n') if x.strip()]:
        k, t = l.split('|', 1); M.append(dict(set=s, key=k.strip(), s=t.strip(), g=head, ar=ar, tr=trad, rule=rule, m=kind, dt=det, md=med, w=w))
def names(s, head, ar, text, tpl, **k): G(s, head, ar, '\n'.join(f"{a.split('|')[0]}|{tpl.format(*a.split('|'))}" for a in text.strip().split('\n')), **k)

# ---- Nine Muses: beyond the portraits he has ----
MU = '''calliope|Calliope, epic poetry|a wax tablet and stylus|a heroes' gallery of tall bronze shields round a speaker's step
clio|Clio, history|a half-open scroll and a round scroll-box|a long archive of scroll shelves lit by one high window
erato|Erato, lyric and love poetry|a small tortoiseshell lyre wreathed with myrtle and roses|a rose court with a marble bench for two
euterpe|Euterpe, music|a double flute of boxwood with bronze rings|a round echoing music room open to a grove
melpomene|Melpomene, tragedy|a tragic mask and a cypress wreath|an empty stage at dusk with one red curtain
polyhymnia|Polyhymnia, sacred hymn|a veil laid over a small altar|a silent white choir with a single hanging lamp
terpsichore|Terpsichore, dance|a tall seven-stringed lyre and ribbons|a dancing floor of inlaid circles under open sky
thalia|Thalia, comedy and pastoral|a comic mask, ivy and a shepherd's crook|a sunny hillside theatre with sheep on the upper steps
urania|Urania, astronomy|a celestial globe without marks and a pair of compasses|a night terrace with a great bronze armillary sphere'''
R = [x.split('|') for x in MU.split('\n')]
G('muse','The Nine Muses: statues','3:4','\n'.join(f'{a}-statue|a life-size painted marble statue of the Muse {b}, holding {c}, seen whole in a niche-free open space, each statue in its own pose and season of light' for a,b,c,d in R),'classical Greek')
G('muse','The Nine Muses: their objects','1:1','\n'.join(f'{a}-object|{c}' for a,b,c,d in R),'classical Greek',kind='cutout',det='rich')
G('muse','The Nine Muses: their rooms','16:9','\n'.join(f'{a}-room|{d}, no one present, the place of the Muse {b}' for a,b,c,d in R),'classical Greek')
G('muse','The Nine Muses: gems','1:1','\n'.join(f'{a}-cameo|a layered onyx cameo of the Muse {b} in profile with {c}, in a plain gold setting' for a,b,c,d in R),'classical Greek',med='goldwork')
G('muse','The Nine Muses together','16:9','''together-spring|all nine Muses with their attributes round the spring on Mount Helicon, dancing hand in hand at first light
together-parnassus|all nine Muses seated on the terraces of Parnassus, each at her own work, Apollo's lyre lying unplayed in the middle
sanctuary|a monumental sanctuary of the nine Muses: nine work places round one open court, joined by a single stone water channel, no figures
procession|the nine Muses walking in line through a night olive grove, each carrying her attribute, one lamp at the front''','classical Greek',med='visionary',w=1)

# ---- Seven planetary worlds ----
PL = [('saturn','Saturn','lead, jet, blackened silver and deep indigo','cypress and ivy','ancient walls, silence, slow water'),('jupiter','Jupiter','tin, sapphire, royal blue and pale gold','oak and olive','high open air, justice, generous space'),('mars','Mars','forged iron, garnet, red porphyry and ember light','thistle and nettle','red rock, courage, clean edges'),('sun','the Sun','gold, topaz, amber and white marble','laurel and sunflower','noon light, honour, an open centre'),('venus','Venus','copper, emerald, rose and verdigris','rose and myrtle','sea air, blossom, music'),('mercury','Mercury','mixed metals, agate, orange enamel and mirror glass','hazel and fennel','crossroads, quick light, many doors'),('moon','the Moon','silver, pearl, moonstone and pale violet','willow and white water lily','tides, night, reflection')]
PV = [('exterior','the outside of the temple of {0} in its landscape, whole building','16:9'),('chamber','the inner ritual chamber of {0}, altar at the centre bare and ready','9:16'),('observatory','a small roof observatory of {0} with one sighting instrument','16:9'),('altar','an altar dressed for {0}: cloth, lamp, incense dish, flowers','4:3'),('gate','the planetary gate of {0}, closed, seen exactly from the front','9:16'),('floor','the inlaid stone floor of the temple of {0}, seen from straight above, bold plain bands around an empty centre','1:1'),('ceiling','the vault of the temple of {0} seen from straight below, open to its sky in the middle','1:1'),('statue','a standing statue of the classical god of {0}, traditional attributes, seen whole','3:4'),('window','one tall stained window of {0} seen from inside','9:16'),('procession','a procession to the temple of {0} at its own hour of the day','16:9'),('plate','an illuminated page for {0}: a deep border of its plants and metals around one large empty panel','3:4'),('cosmos','the sphere of {0} as an old philosopher would picture it: a crystal heaven with its one light, seen from between two spheres','16:9')]
for k, t, ar in PV: G('planet',f'Planetary worlds: {k}',ar,'\n'.join(f"{p}-{k}|{t.format(n)}; {mt}; {pt}; mood of {mo}" for p,n,mt,pt,mo in PL),'classical and Renaissance planetary tradition',w=1 if k in ('exterior','chamber','gate','altar') else 2)
PO = [('lamp','a hanging lamp'),('ring','a finger ring with one uncut stone'),('censer','an incense censer'),('cup','a footed cup'),('wand','a straight wand with a worked tip'),('blank','a round talisman blank, its whole centre a flat empty field'),('mirror','a hand mirror, back upwards'),('box','a small lidded box for keeping a finished talisman')]
for k, t in PO: G('planet',f'Planetary instruments: {k}','1:1','\n'.join(f"{p}-{k}|{t} made for {n}: {mt}, ornament of {pt}, its own shape, unlike the other six" for p,n,mt,pt,mo in PL),kind='cutout',med='goldwork',det='rich')

# ---- Kemet cabinet ----
G('kemet','Kemet cabinet: amulets','1:1','''wedjat|a Wedjat eye amulet in blue and black faience, correct falcon markings below the eye
djed|a Djed pillar amulet, four crossbars, faience and gold
tyet|a Tyet knot amulet in red jasper
shen|a Shen ring in gold and lapis, a circle with a straight line at its foot
ankh|an Ankh in green faience, plain and finely made
was|a Was sceptre in gilded wood, animal head at the top and forked foot
sekhem|a Sekhem sceptre in gold
heart|an Ib heart amulet in carnelian, small jar shape with two side lugs
papyrus-column|a Wadj papyrus column amulet in green feldspar
lotus|a blue lotus flower amulet in faience, seen from the side
two-fingers|a two-fingers amulet in obsidian
headrest|a headrest amulet in hematite
menat|a Menat counterweight with rows of small beads
aegis|an aegis collar with a lioness head, bronze and gold
bes|a Bes amulet, standing dwarf with feather crown and lion mane, front view
taweret|a Taweret amulet, standing hippopotamus with lion paws, side view
bastet|a seated bronze cat with a gold earring
frog|a frog amulet in green stone, sign of new life
fly|a gold fly of honour
nefer|a Nefer sign amulet, heart and windpipe, gold
uraeus|a rearing gold cobra with inlaid hood
vulture|a gold vulture pendant with spread wings holding two Shen rings
hathor-head|a Hathor head pendant with cow ears, seen from the front
sun-boat|a small gold solar boat with a disc amidships
stairway|a stairway amulet in faience, small steps on both sides
carpenter-square|a carpenter's square amulet in dark stone
plummet|a plummet amulet in dark stone
crescent|an electrum crescent and full disc pendant
ba-bird|a Ba bird, human head on a falcon body, gold with inlaid wings
sma|a Sma amulet of joined lungs and windpipe in obsidian''','ancient Egyptian','True Egyptian proportions. The whole object, no invented inscription; where a text belongs leave a smooth band.','cutout','rich',med='goldwork',w=1)
G('kemet','Kemet cabinet: scarabs','4:3','''scarab-lapis|a large lapis scarab seen from above, every leg cut free
scarab-heart|a green stone heart scarab in a gold mount, three-quarter view
scarab-winged|a winged scarab pectoral, falcon wings in turquoise, lapis and carnelian cells
scarab-amethyst|an amethyst scarab ring on a gold wire hoop
scarab-steatite|a worn glazed steatite scarab, small chips showing white stone
scarab-obsidian|an obsidian scarab with silver wing cases
scarab-sundisc|a gold scarab pushing a carnelian sun disc between its forelegs
scarab-underside|the flat underside of a scarab, polished and completely empty, framed by a rope edge
scarab-ram|a ram-headed scaraboid in blue glass
scarab-four-wings|a four-winged scarab in cut gold sheet
scarab-beads|a scarab at the centre of a broad beaded net
scarab-living|a living dung beetle on warm sand at sunrise, iridescent''','ancient Egyptian','Twelve truly different objects: silhouette, stone, making and view all change.',med='goldwork',w=1)
G('kemet','Kemet cabinet: temple things','4:3','''sistrum|a bronze sistrum with a Hathor head handle
naos|a small gilded naos shrine with its doors open, empty
offering-table|a stone offering table in the shape of a Hotep mat with loaf and jars
incense-arm|a long incense arm with a bowl in an open hand and a falcon-headed end
situla|a tall bronze situla with a hinged handle
canopic|four alabaster canopic jars with human, baboon, jackal and falcon heads
ushabti|a blue faience ushabti figure, front view, its text bands left smooth
palette|a scribe's palette with two ink wells and reed pens
barque|a sacred processional boat shrine on carrying poles
collar|a broad collar of many rows of faience petals
crook-flail|a crook and a flail crossed, gold and blue glass
double-crown|the white and red double crown on a plain stand
ritual-adze|an adze of the Opening of the Mouth on a linen cloth
water-clock|an alabaster water clock bowl with a small drain hole
menat-collar|a priestess's Menat necklace laid out whole
obelisk|a pink granite obelisk with a gilded tip in a temple court
sphinx|a sandstone sphinx in an avenue at sunset
false-door|a painted false door in a limestone tomb, its panels left smooth
star-ceiling|a tomb ceiling of golden five-pointed stars on blue
sacred-lake|the sacred lake of a temple before dawn, one priest's stair going down''','ancient Egyptian','No invented hieroglyphs anywhere; smooth bands where they belong.')

# ---- Deities ----
def gods(s, head, trad, text, w=2): G(s, head, '3:4', '\n'.join(f"{l.split('|')[0]}|{l.split('|')[1]}" for l in text.strip().split('\n')), trad, 'One being each, whole figure, traditional attributes only, in the place where the old stories put them. No two in the same pose, distance or light.', w=w)
gods('god','Neteru in their own places','ancient Egyptian','''neter-ra|Ra, falcon-headed with the sun disc and cobra, standing in the day boat
neter-auset|Auset (Isis), throne on her head, wings half spread, among papyrus
neter-ausar|Ausar (Osiris), green-skinned, wrapped in white, crook and flail, tall Atef crown
neter-heru|Heru (Horus), falcon-headed in the double crown on a temple stair
neter-nebet-het|Nebet-Het (Nephthys), house and basket on her head, at the western door at dusk
neter-anpu|Anpu (Anubis), jackal-headed, beside the balance
neter-djehuti|Djehuti (Thoth), ibis-headed, reed pen and palette, by moonlight
neter-maat|Maat, one tall feather on her head, kneeling with spread wings
neter-het-heru|Het-Heru (Hathor), cow horns and sun disc, in a sycamore grove with a sistrum
neter-sekhmet|Sekhmet, lioness-headed with sun disc, on red desert rock at noon
neter-bastet|Bastet, cat-headed, sistrum and small basket, in a lamplit court
neter-ptah|Ptah, wrapped, blue cap, combined sceptre, before his workshop
neter-amun|Amun, two tall plumes, blue skin, in the hypostyle hall
neter-mut|Mut in the double crown over a vulture headdress
neter-khonsu|Khonsu, sidelock and crescent with full disc, on a night terrace
neter-nut|Nut arched over the whole sky, body of stars, hands and feet on the horizon
neter-geb|Geb lying as the green earth, one knee raised as a mountain
neter-khnum|Khnum, ram-headed, at his potter's wheel
neter-min|Min, two plumes, raised arm with flail, before a bed of tall lettuces, robed
neter-neith|Neith, red crown, bow and two arrows, by a loom''')
gods('god','Greek gods and goddesses','classical Greek','''greek-zeus|Zeus enthroned on a storm cloud, sceptre, thunderbolt and eagle
greek-hera|Hera, crown and veil, peacock beside her, in a high marble hall
greek-poseidon|Poseidon with trident driving horses of foam
greek-demeter|Demeter with a sheaf and torch at the edge of a ripe field
greek-athena|Athena, helmet, aegis, spear and owl, by an olive tree
greek-apollo|Apollo with lyre and laurel, sunrise behind Delos
greek-artemis|Artemis with bow, short tunic and a hind, moonlit forest
greek-ares|Ares with crested helmet and round shield on a bare battlefield at dawn
greek-aphrodite|Aphrodite rising robed in sea light, doves and roses
greek-hephaistos|Hephaistos at the anvil, hammer raised, his stick beside him
greek-hermes|Hermes, winged sandals and hat, caduceus with two serpents, at a crossroads
greek-hestia|Hestia veiled beside a round hearth
greek-dionysos|Dionysos with ivy crown, vine staff and a leopard
greek-hades|Hades with bident and dark crown, Kerberos at his feet
greek-persephone|Persephone between two lands, pomegranate in hand, flowers one side and shade the other
greek-hekate-triple|Hekate three-formed at a crossroads, torches, key and dagger, dogs around her
greek-helios|Helios crowned with rays driving four horses up the morning
greek-selene|Selene with a crescent, driving two white horses over the sea
greek-eos|Eos with rosy wings opening the gates of dawn
greek-nyx|Nyx in a starry cloak carrying two sleeping children, one pale and one dark
greek-pan|Pan with reed pipes on a noon hillside
greek-asklepios|Asklepios with one serpent round his staff, in a sleeping hall
greek-hygieia|Hygieia feeding a serpent from a dish
greek-tyche|Tyche with rudder, horn of plenty and a city crown
greek-nemesis|Nemesis with measuring rod and bridle, winged
greek-iris|Iris running down a rainbow with a golden jug
greek-aion|Aion standing in a ring of the seasons, a serpent about him
greek-phanes|Phanes the first-born, winged, breaking from the silver egg wound by a serpent
greek-mnemosyne|Mnemosyne beside a clear spring under a white cypress
greek-moirai|the three Fates: one spins, one measures, one holds the shears''')
gods('god','Roman, Norse and Celtic gods','kept apart: each figure in the style of its own people','''roman-janus|Janus with two faces, key and staff, in an open gateway
roman-vesta|Vesta's round temple hearth with one veiled keeper
roman-minerva|Minerva at a craftsman's bench, helmet laid aside
roman-ceres|Ceres with poppies and wheat
roman-faunus|Faunus in an old oak wood
roman-fortuna|Fortuna standing on a globe, rudder in hand
roman-concordia|Concordia with a dish and double horn of plenty
roman-mithras|the cave of Mithras seen from the door: two torchbearers, one torch up and one down, the altar empty
norse-odin|Odin, one eye, spear and two ravens, under the ash tree
norse-thor|Thor with hammer, belt and iron gloves, two goats, a storm over fields
norse-freyja|Freyja with a falcon cloak, amber necklace and two cats
norse-frigg|Frigg spinning cloud from a distaff
norse-tyr|Tyr with one hand, calm before the great bound wolf
norse-heimdall|Heimdall with the horn at the end of the rainbow bridge
norse-freyr|Freyr with a golden boar in a field of barley
norse-hel|Hel, half pale and half blue-dark, at her quiet gate
norse-loki|Loki by a river weaving the first net
norse-norns|three Norns watering the root of the great ash from a well
norse-idunn|Idunn with a chest of golden apples
norse-njord|Njord on a ship-landing in clear weather
celtic-brigid|Brigid with fire, a well and a smith's hammer
celtic-cernunnos|antlered Cernunnos seated cross-legged, torc in hand, ram-horned serpent beside him
celtic-lugh|Lugh with a long spear and a sun-bright shield
celtic-morrigan|the Morrigan as a cloaked woman and a crow at a ford
celtic-dagda|the Dagda with a great club, cauldron and harp
celtic-epona|Epona seated between two horses with a basket of fruit''')
gods('god','Living traditions, painted with respect','each figure strictly in its own tradition','''navagraha-surya|Surya with two lotuses in a chariot of seven horses
navagraha-chandra|Chandra, pale, in a chariot drawn by ten white horses
navagraha-mangala|Mangala, red, four-armed, on a ram
navagraha-budha|Budha, green, on a lion
navagraha-brihaspati|Brihaspati, golden, teacher's staff and beads, on an elephant
navagraha-shukra|Shukra, white, staff and beads, on a horse
navagraha-shani|Shani, dark blue, on a crow
navagraha-rahu|Rahu, a head without body, smoke-dark
navagraha-ketu|Ketu, a body with a serpent's tail
ganesha|Ganesha seated, broken tusk, sweets and a small mouse
saraswati|Saraswati with a vina and a white swan
shiva-nataraja|Shiva as lord of the dance in a ring of flame, four arms, one foot raised, bronze
kali|Kali as protectress on a cremation ground at night, solemn, not gory
lakshmi|Lakshmi on a lotus between two elephants
tara|Green Tara seated with one foot down, lotus at her shoulder
manjushri|Manjushri with flaming sword and book
avalokiteshvara|Avalokiteshvara with four arms, beads and lotus
quan-yin|Guanyin with a willow branch and a vase of water
eight-immortals|the Eight Immortals crossing the sea, each on his own emblem
queen-mother|the Queen Mother of the West with peaches on Kunlun mountain''',3)

# ---- Angels ----
G('angel','Angels of the Tree and of the watch','3:4','''tree-chaioth|the Holy Living Creatures round a blazing centre: man, lion, ox and eagle, each winged
tree-auphanim|the Wheels: great turning rings within rings full of eyes, over a grey dawn
tree-aralim|the Mighty Ones: vast calm thrones of dark crystal with veiled presences
tree-chasmalim|the Brilliant Ones: figures of amber light in a blue hall
tree-seraphim|the Burning Ones: six-winged beings of clear flame
tree-malakim|the Kings: crowned messengers in white gold sunlight
tree-elohim|the choir of Netzach: green-winged powers in a grove
tree-beni-elohim|the choir of Hod: orange-robed messengers carrying lamps between mirrors
tree-kerubim|the choir of Yesod: strong violet-winged guardians at a moonlit gate
tree-ashim|the Souls of Fire: many small human-shaped flames above the earth
guardian|a guardian angel standing behind an empty chair by a window, one hand on its back
recording|an angel closing a great blank book at evening
annunciation|an angel arriving in a plain room, lily in hand, curtains still moving
healing|an angel stirring the water of a pool at dawn
four-quarters-east|a tall figure in yellow and violet with a lifted sword, morning wind
four-quarters-south|a tall figure in red and green with a staff of flame, noon heat
four-quarters-west|a tall figure in blue and orange with a brimming cup, evening waterfall
four-quarters-north|a tall figure in green and brown with a sheaf of wheat, black fertile earth
ladder|angels going up and down a ladder of light over a sleeping traveller on stone
host|a great host of angels seen from very far below as one spiral of wings''','Western angelology','Faces calm and human where a face is named; count wings and hands.',w=1)
AE = 'LIL ARN ZOM PAZ LIT MAZ DEO ZID ZIP ZAX ICH LOE ZIM UTA OXO LEA TAN ZEN POP KHR ASP LIN TOR NIA UTI DES ZAA BAG RII TEX'.split()
AV = ['a white height with no further step','a wing-shaped opening in blue cloud','a bridge ending in light','two mountains leaning together','a still sea standing upright like a wall','a ring of black glass','a garden seen through rain of light','an arrow-straight road over water','a desert under a second sky','a chasm with no floor, a thin rail of light across it','a frozen fire','a round city with no gate','a hall of hanging veils','a red river between dark banks','a dance floor of moving stone','a tower holding one flame','a balance as large as a hill','a cave with a rising sun inside','a spiral stair of water','a turning wheel of small worlds','an eye-shaped lake, empty','a quiet plain with one standing stone','a mill turning slowly in the dark','a wood whose trunks are light','a wine-dark field after harvest','a hall of mirrors that show only sky','a road of broken crystal','a cloud lit from within','a village of closed doors under a kind moon','four roads meeting in thick mist']
G('aethyr','Gates of the thirty Aethyrs','9:16','\n'.join(f'{i+1:02d}-{a.lower()}|a visionary gate opening on {AV[i]}' for i,a in enumerate(AE)),'original vision, no historical claim','A gate at the edges, the vision in the opening. No figures, no signs, no Enochian letters. Each has its own colour world.',med='visionary',w=3)
G('enochian','Watchtowers and the table','9:16','''watchtower-east|a colossal watchtower of pale yellow stone in high wind, seen from its foot
watchtower-south|a colossal watchtower of red stone with fire at its top, seen from its foot
watchtower-west|a colossal watchtower of blue-green stone standing in the sea
watchtower-north|a colossal watchtower of black stone in a dark forest
holy-table|a square painted wooden table with a red silk cover, a crystal on it, four small discs under the legs, all surfaces plain
shewstone|a clear shewing stone in a gold frame with a small cross on top, on red silk''','Elizabethan English',w=2)

# ---- Allegories ----
G('allegory','Virtues, arts and powers','3:4','''prudence|Prudence with a mirror and a serpent
justice|Justice with scales and upright sword
fortitude|Fortitude calmly closing a lion's mouth
temperance|Temperance pouring water into wine
faith|Faith with a chalice and a lit candle
hope|Hope with an anchor, looking up
charity|Charity sheltering children under her cloak
grammar|Grammar with a file and a small garden of saplings
logic|Logic with a scorpion in one hand and a flower in the other
rhetoric|Rhetoric with sword and lily in a crowded square
arithmetic|Arithmetic with counting stones on a table, no numbers
geometry|Geometry with compasses over plain sand
music|Music striking small bells with a hammer
astronomy|Astronomy with an unmarked quadrant under stars
time|Time as an old winged man with scythe and hourglass
truth|Truth coming up out of a well, veiled in light
silence|Silence with a finger to the lips in an empty hall
memory|Memory opening a cabinet of small lit rooms
sleep|Sleep with poppies in a cave where a slow river runs
dream|Dream, two gates side by side, one of horn and one of ivory
death|Death as a quiet ferryman in evening mist, dignified
love|Love holding two flames that become one
victory|Victory with wings, setting a wreath on an empty stone
fortune|Fortune turning a great wheel, four small figures on it
night|Night drawing a cloak of stars over a city
wisdom|Wisdom on a seven-pillared porch, table laid
nature|Nature as a veiled woman, veil woven of every plant and beast
soul|the Soul as a butterfly-winged girl holding a lamp over still water
philosophy|Philosophy with a ladder worked into her gown, visiting a prison cell
world-soul|the World Soul as a woman of night sky holding one thread between heaven and earth''','Renaissance emblem tradition')

# ---- Heavens ----
CON = 'andromeda|a chained woman on a sea rock\naquila|an eagle in flight\nara|a smoking altar\nargo|a great ship with one steering oar\nauriga|a charioteer carrying a goat and kids\nbootes|a herdsman with a staff\ncanis-major|a large leaping dog\ncanis-minor|a small dog\ncassiopeia|a queen on a throne\ncentaurus|a centaur with a spear\ncepheus|a king with raised arms\ncetus|a sea monster\ncorona-australis|a small leafy wreath\ncorona-borealis|a jewelled crown\ncorvus|a raven\ncrater|a two-handled cup\ncygnus|a swan with spread wings\ndelphinus|a dolphin\ndraco|a coiled dragon\nequuleus|the head of a foal\neridanus|a winding river\nhercules|a kneeling man with club and lion skin\nhydra|a very long water snake\nlepus|a hare\nlupus|a wolf\nlyra|a lyre\nophiuchus|a man holding a serpent\norion|a hunter with belt, sword and shield\npegasus|the front half of a winged horse\nperseus|a hero with a sword and a covered head in a bag\npiscis-austrinus|a fish drinking a stream\nsagitta|an arrow\nserpens|a serpent\ntriangulum|a plain bronze triangle\nursa-major|a great bear\nursa-minor|a small bear'
G('constellation','The old constellations','1:1','\n'.join(f"{l.split('|')[0]}|the figure of the constellation as the old star books draw it: {l.split('|')[1]}, painted faintly luminous on deep night, no stars marked" for l in CON.split('\n')),'Ptolemaic star lore','The app lays the true stars over this, so paint no star dots on the figure.',med='engraving')
G('season','The wheel of the year','16:9','''samhain|a doorway with a lit turnip lantern, last leaves, a place laid for the absent
yule|a hall with an evergreen, a burning log and a rising sun through the door
imbolc|snowdrops, ewes and candles in a cold bright morning
ostara|a hare in a green field, eggs in a nest, equal light and shade
beltane|two hilltop fires at dusk with a hawthorn in flower
litha|a midsummer dawn over standing stones, long grass, bees
lughnasadh|the first sheaf on a stone, loaves and blackberries
mabon|apples, vines and a full barn, sun low
january|a labour of the month: feasting by a hearth
february|a labour of the month: warming feet by the fire, wood cut outside
march|a labour of the month: pruning vines
april|a labour of the month: gathering flowers, new lambs
may|a labour of the month: riding out hawking in fresh leaf
june|a labour of the month: mowing hay
july|a labour of the month: reaping corn
august|a labour of the month: threshing
september|a labour of the month: treading grapes
october|a labour of the month: ploughing and sowing
november|a labour of the month: gathering acorns for pigs
december|a labour of the month: baking and a great table''','European calendar pictures',w=2)
G('cosmos','Ideas of astrology made visible','16:9','''aspect-conjunction|two lamps burning so close that their light is one
aspect-sextile|two musicians on neighbouring balconies playing together
aspect-square|two streams meeting at a hard corner of stone
aspect-trine|three hills of equal height joined by one soft light
aspect-opposition|two watchtowers facing each other over a wide valley
dignity-domicile|a king at ease in his own house
dignity-exaltation|an honoured guest on the best seat of a feast
dignity-detriment|a traveller in a foreign town, belongings beside him
dignity-fall|a nobleman unregarded in a crowd
dignity-peregrine|a wanderer on an open road with no house in sight
lot-fortune|a round ship arriving with cargo, body and goods
lot-spirit|a lamp carried up a mountain path by one small figure
lot-eros|two hands not yet touching over a table
lot-necessity|a strong knot in a ship's rope
lot-courage|a torch held up in a wind
lot-victory|a palm and wreath on a turning post
lot-nemesis|a deep well with a covered mouth
sect-day|a court at noon with the Sun's company
sect-night|the same court at midnight with the Moon's company
retrograde|a boat being rowed back upstream past a bend
station|a horseman standing still at a crossing at dusk
combust|a small lamp nearly unseen in front of a great fire
cazimi|a small gold figure standing calm in the heart of the sun
void-of-course|an empty road between two towns at night
node-north|a dragon's head rising out of cloud, mouth open to the light
node-south|a dragon's tail sinking into dark water
return-solar|the first sun of a birthday striking the same threshold as last year
transit|a great shadow of a cloud passing over a walled town
progression|one tree shown in a single picture passing from sapling to full crown
election|a doorkeeper with his hand on the latch, waiting for the right moment''','Hellenistic and medieval astrology')
SG = [('aries','a spring hill with a ram'),('taurus','a rich meadow with a bull'),('gemini','a bridge between two like towers'),('cancer','a moonlit shore with a crab'),('leo','a sun-bright court with a lion'),('virgo','a granary at harvest with a maiden'),('libra','an evening terrace with a balance'),('scorpio','a dark lake among black rocks'),('sagittarius','a high plain with an archer'),('capricorn','a winter mountain with a sea-goat carved on it'),('aquarius','a cold clear spring with a water-carrier'),('pisces','a misty river mouth with two fish')]
PF = [('saturn','Saturn, an old robed man with a sickle'),('jupiter','Jupiter, a kindly crowned judge'),('mars','Mars, an armoured soldier'),('sun','the Sun, a young crowned king'),('venus','Venus, a woman with roses'),('mercury','Mercury, a quick young messenger with a caduceus'),('moon','the Moon, a woman in silver with a crescent')]
DO = {'saturn':['keeping a long watch','measuring a field wall','reading two contracts slowly','sheltering alone from the tide','sitting apart from the feast','sorting seed by seed','weighing justly on his own high seat','guarding a deep well','teaching one serious pupil','building his own house of stone','ruling a cold assembly','mending old nets at dusk'],'jupiter':['leading the first charge kindly','giving bread to all who come','losing his place in too many books','blessing a full household','laughing among nobles','struggling with small accounts','settling a quarrel','opening a locked treasury','feasting in his own hall','sitting stiffly on a cold bench','speaking to a large council','walking blessed through rain'],'mars':['at home in his own camp','stuck in deep pasture','fencing with words','restless by the water','fighting for honour in the arena','sharpening every tool','trying to bow politely','waiting unseen in his fortress','galloping far','commanding from the summit','breaking a rule for the many','swimming against a current'],'sun':['crowned on the hill at first light','resting on warm earth','talking with two friends','behind thin sea cloud','on his own throne at noon','checking the harvest','low on the horizon among other people','shining into a dark place','riding a pilgrimage','working at midwinter','half hidden behind a crowd','setting into the sea'],'venus':['picking a quarrel for love','in her own garden','writing two letters','keeping a lamp in the window','on a golden stage','folding linen too carefully','at home among balanced things','behind a dark veil','dancing on a journey','choosing a lasting ring','loving a whole company','raised on a wave with pearls'],'mercury':['shouting a message too early','counting coins slowly','in his own marketplace','remembering a song','announcing a play','in his own study','arguing both sides fairly','breaking a cipher','telling tall tales','writing a plan of work','inventing an instrument','lost in a dream of words'],'moon':['running barefoot at dawn','in her best seat among the herds','chattering at two doors','in her own house by the sea','wanting applause','nursing the sick','smoothing a quarrel','in tears by the lake','packing for a journey','holding feelings in, high and cold','among strangers she calls family','asleep on the water']}
for p, n in PF: G('placement',f'{n.split(",")[0]} in the twelve signs','4:3','\n'.join(f'{p}-in-{s}|{n}, {DO[p][i]}; the place is {pl}' for i,(s,pl) in enumerate(SG)),'Renaissance planet-children pictures','Exactly one planet figure. The sign is only the place. The same figure must be recognisable in all twelve.',w=3)
HP = ['a doorway at sunrise','a treasury','a street with neighbours','an old family house and its well','a garden of children and play','a workshop and sickroom','a wedding table','a vault where wills are kept','a temple on a far road','a high public square','a table of friends','a lonely island or cell']
for p, n in PF: G('placement',f'{n.split(",")[0]} in the twelve houses','4:3','\n'.join(f'{p}-house-{i+1:02d}|{n}, entering {h}' for i,h in enumerate(HP)),'Renaissance planet-children pictures','Exactly one planet figure. The house is the place and its business. The same figure must be recognisable in all twelve.',w=3)

# ---- Beasts, dreams, practice ----
G('beast','A sacred bestiary','4:3','''phoenix|a phoenix in its nest of spices at the moment of fire
basilisk|a basilisk, crowned, half cock and half serpent, in a ruined court
unicorn|a unicorn dipping its horn in a spring
griffin|a griffin guarding gold in a mountain
pelican|a pelican in her piety over the nest
dragon-east|a cloud-dragon with a pearl, East Asian form
dragon-west|a winged European dragon on a hoard
ouroboros|a serpent swallowing its tail, scales gold and black
salamander|a salamander at ease in flame
undine|an undine in a waterfall
sylph|a sylph in high cloud
gnome|a gnome with a lamp in a crystal seam
sphinx|a Greek sphinx on a pillar at a crossroads
chimera|a chimera, lion, goat and serpent, on a burning hill
hippogriff|a hippogriff landing on a cliff
kerberos|Kerberos lying at a dark gate, three heads, one awake
pegasus|a winged horse striking a spring from rock
hydra|a many-headed water serpent in a marsh
simurgh|the Simurgh on the tree of all seeds
lamassu|a winged human-headed bull at a palace gate
bennu|the Bennu heron on the first mound
ammit|Ammit waiting beside the balance, lion, crocodile and hippopotamus
white-stag|a white stag in a birch wood
raven|a raven on a bare branch with one bright berry
owl|an owl in a hollow oak
bee|bees entering a golden hive
lion-green|a green lion devouring the sun, alchemical emblem
peacock|a peacock on a garden wall
toad|a toad with a jewel in its head
crocodile|a crocodile on a temple bank
baboon|baboons greeting the sunrise
jackal|a jackal on a desert ridge at dusk
falcon|a falcon in the eye of the wind
snake-shed|a snake leaving its old skin on warm stone
butterfly|a butterfly coming out of its case
wolf|a wolf on snow under stars
bear|a bear at a mountain spring
horse|a grey horse in surf
cat|a black cat on a library stair
spider|a spider at the centre of a dewy web''','medieval bestiary craft, each beast from its own people',w=2)
G('dream','Dream book','4:3','''falling|falling softly past the lit windows of an endless tower
flying|flying low over moonlit fields
teeth|a handful of small pearls that were teeth
house-rooms|finding a new room in an old house
water-rising|water rising quietly in a corridor
lost-exam|an empty school hall with one desk
train|a train leaving across a lake
stairs|a stair that turns back into itself
mirror|a mirror showing a different season
key|a key that is warm in the palm
forest-path|a path that lights up ahead only
naked-crowd|a cloaked figure in a hall where all others wear masks
baby|a cradle in the branches of a tree
snake|a snake crossing a white bed
wolf-door|a wolf waiting politely at a door
bridge|a bridge with a gap in the middle
dead-friend|two chairs and two cups by a sunny window
market|a night market selling small lights
theatre|a stage seen from behind the curtain
storm|a storm inside a glass bottle
desert-door|a door standing alone in a desert
elevator|a lift opening on a forest
library|a library where the books breathe
garden-wall|a hand's width of light under a garden wall
moon-close|the moon so near it can be touched
two-suns|two suns over one sea
ship-in-street|a ship passing down a street
black-dog|a friendly black dog beside a grave path
hands|a hand held up to count its fingers, five of them, clear and still
light-switch|a lamp that will not light in a familiar room''','dream imagery, no fixed tradition',med='visionary',w=2)
G('practice','Breath, body and mind','4:3','''chakra-1-root|a red lotus of exactly four petals on dark earth
chakra-2-sacral|an orange lotus of exactly six petals on water
chakra-3-navel|a yellow lotus of exactly ten petals over coals
chakra-4-heart|a green lotus of exactly twelve petals in morning air
chakra-5-throat|a blue lotus of exactly sixteen petals in open sky
chakra-6-brow|an indigo lotus of exactly two broad petals under a full moon
chakra-7-crown|a great white lotus of countless petals opening upward
breath-in|curtains filling with morning wind
breath-hold|a feather resting in still air
breath-out|mist leaving a valley
stillness|one stone in raked sand
focus|a single candle on a plain table
body-scan|a warm light passing slowly along a stone sleeper on a tomb
grounding|bare roots holding a boulder
centring|a potter's hands over a turning bowl, clay exactly in the middle
energy-ball|two cupped hands with warm air shimmering between them
walking|a worn garden path in a circle
gratitude|a table with bread, water and one flower
letting-go|a paper boat leaving the shore
courage|a small lamp in a storm window
healing-sleep|a stone bed with linen by a temple spring
prosperity|a full granary with open doors
protection|a round wall of light-coloured stones about a small house
learning|a stair of closed books rising to a window
memory|a string of lamps through a dark corridor
service|a hand offering a cup to another hand
teaching|two chairs and a drawing in sand
morning|shutters opening on birdsong
evening|shoes by a door and a low fire
sleep|a boat with a sleeper drifting under stars''','no religious claim','Hands must have five fingers each.',w=2)
G('movement','Movement studies','3:4','''baduanjin-1|one practitioner in plain loose clothes, standing, both hands joined and pushed up overhead, palms to the sky
baduanjin-2|the practitioner in a wide low stance drawing a bow to the left, one arm out, the other bent
baduanjin-3|the practitioner standing, one palm pressed up, the other pressed down
baduanjin-4|the practitioner standing, arms turned open and down, head turned to look behind
baduanjin-5|the practitioner in a wide low stance, hands on thighs, upper body circling to one side
baduanjin-6|the practitioner bending forward from the hips, hands reaching to the feet, knees straight
baduanjin-7|the practitioner in a wide low stance, one fist extended, eyes intent
baduanjin-8|the practitioner risen on the balls of both feet, heels off the ground, arms at the sides
sun-1|one practitioner in plain clothes standing at the front of a mat, palms together at the chest
sun-2|standing, arms raised overhead, slight backward arch
sun-3|standing forward fold, hands beside the feet
sun-4|low lunge, one leg stretched back, hands on the floor
sun-5|straight plank on hands and toes
sun-6|knees, chest and chin on the mat, hips raised
sun-7|chest lifted in a low cobra, legs along the floor
sun-8|inverted V, hips high, hands and feet on the mat
zhan-zhuang|standing post: knees soft, arms rounded as if holding a tree
wuji|standing quietly, feet parallel, arms hanging
seated|sitting cross-legged on a cushion, back upright, hands resting
kneeling|kneeling upright on the heels, hands on the thighs''','clear teaching studies','One person, whole body, plain warm ground, seen from the angle that shows the posture best. Exactly two arms and two legs, joints natural, weight believable. Quiet watercolour over pencil.',det='rich',med='botanical',w=2)

# ---- Things for rites ----
G('altar','Altars ready for a rite','4:3','''morning|a small home altar at sunrise: candle, water, flower
new-moon|a dark cloth, one covered bowl, one unlit candle
full-moon|silver bowl of water, white flowers, mirror
ancestors|empty photograph frames, bread, a glass of water, marigolds
prosperity|green cloth, wheat, honey, a bowl of plain coins
protection|a ring of salt, iron nail, rosemary, four small lamps
healing|white linen, oil, herbs, warm water
love|roses, two candles, a bowl of apples
study|a lamp, a closed book, sage and a cup of coffee
travel|a small bag, a staff, a little lamp and bread
hekate|torches, garlic, eggs, honey cakes and a key at a crossroads stone
djehuti|a palette, a feather, white flowers and an ibis figure
sun|gold cloth, laurel, frankincense, an orange
storm|thunder outside, one steady lamp, a branch of oak
winter|evergreen, beeswax candles, nuts
spring|eggs, primroses, a bowl of seed
summer|sunflowers, bread, wine jug
autumn|apples, corn, vine leaves
solomonic|white cloth, four candles, sword, water and hyssop, plain book
artist|brushes, pigments, a small lamp and an unpainted panel''','','A still life without people. Every cloth and book is unmarked.',w=1)
G('candle','Candles by colour','3:4','\n'.join(f'{c}|one {c} candle burning, holder and setting made to suit that colour, unlike the others' for c in 'white black red orange yellow green blue indigo violet pink brown silver gold'.split())+'\nseven-knob|a seven-knob candle with the first knob burnt\nskull|a wax skull candle, solemn\nfigure|a plain human-shaped wax candle standing on a dish\ndouble|a red and black double-action candle\nfloating|floating candles in a stone basin\nvotive|a rack of small votive lights in a dark chapel\nbeeswax|raw beeswax rolls with a hive frame','','',w=2)
G('incense','Resins, woods and herbs for burning','1:1','\n'.join(f'{k}|{v}, one natural heap and a few loose pieces' for k,v in [x.split('=') for x in 'frankincense=frankincense tears;myrrh=myrrh resin;benzoin=benzoin blocks;copal=white copal;storax=storax bark;dragons-blood=dragon’s blood resin;mastic=mastic tears;labdanum=dark labdanum;galbanum=galbanum;camphor=camphor crystals;sandalwood=sandalwood chips;agarwood=agarwood splinters;cedar=cedar shavings;juniper=juniper berries and twigs;bay=dried bay leaves;rosemary=rosemary sprigs;sage=dried garden sage;mugwort=dried mugwort;lavender=dried lavender;cinnamon=cinnamon bark;clove=cloves;star-anise=star anise;saffron=saffron threads;rose=dried rose petals;kyphi=dark kyphi pellets'.split(';')]),'','',kind='cutout',det='rich',med='photo',w=2)
G('tool','Tools of many crafts','1:1','''white-knife|a white-handled ritual knife
black-knife|a black-handled ritual knife
boline|a small curved herb knife
staff|a tall carved oak staff
rod-hazel|a peeled hazel rod
strophalos|a gold and blue spinning top on a thong, plain surface
bullroarer|a carved wooden bullroarer on a cord
rattle|a gourd rattle
frame-drum|a hide frame drum with beater
singing-bowl|a bronze singing bowl with striker
sistrum-loop|a loop sistrum
lyre|a seven-string lyre
flute|a bone flute
rosary|a wooden rosary laid in a circle
mala|a string of 108 seeds with one tassel
prayer-rope|a knotted black wool prayer rope
tefillin-box|a plain carved wooden prayer box, closed
pendulum|a brass pendulum on a chain
scrying-bowl|a black glazed scrying bowl
rune-bag|a leather bag with blank wooden staves
yarrow|a bundle of fifty yarrow stalks
coins|three old bronze coins with square holes, faces worn smooth
dice|two astragali knucklebones
astrolabe|a brass astrolabe, all plates smooth and unmarked
armillary|a bronze armillary sphere, rings unmarked
sundial|a stone sundial with a bronze gnomon, face unmarked
hourglass|an hourglass in a carved ebony frame
quill|a goose quill and horn inkwell
burin|an engraver's burin with a mushroom handle
crucible|a clay crucible with tongs
alembic|a glass alembic and receiver
mortar|a bronze mortar and pestle
athanor|a small brick athanor furnace
censer-hand|a small hand censer with three feet
aspergillum|a hyssop sprinkler tied with white thread
bell-book|a closed plain book with a small bell on it
cauldron|an iron three-legged cauldron
broom|a birch broom
cord|a nine-foot red cord, coiled
mask|a plain white ritual mask''','','',kind='cutout',det='rich',med='photo',w=2)

# ---- Geometry, matter, buildings ----
G('geometry','Geometry made of real things','1:1','''vesica|two overlapping stone basins of water, seen from straight above
sixfold|a six-petal rosette cut in alabaster with light behind it
pentagon|a pentagonal fort in snow from straight above
pentagram-apple|an apple cut across, its five-pointed core
hexagon|honeycomb in close view with golden light
heptagon|a seven-sided chapel vault from below
octagon|an eight-sided baptistery floor from above
nonagon|a nine-petal lotus temple from above
twelvefold|a twelve-pointed inlaid star floor
golden-rectangle|a nautilus shell cut open on dark slate
spiral-galaxy|a spiral galaxy
spiral-fern|an uncurling fern
sunflower|a sunflower head with its crossing spirals
tetrahedron|a clear quartz tetrahedron
cube|a polished basalt cube
octahedron|a fluorite octahedron
dodecahedron|a pierced bronze dodecahedron
icosahedron|a carved ivory-coloured wooden icosahedron
sphere|a perfect black glass sphere on sand
torus|a gold torus ring with light on its inner curve
star-polyhedron|a many-pointed star solid in folded brass
penrose|a floor of two rhomb tiles that never repeats
girih|an interlacing strap pattern in turquoise tile
muqarnas|a honeycomb vault seen from below
voronoi|dried mud cracked into cells
branching|a river delta from high above
snowflake|one snow crystal, six exact arms
cymatic|sand standing in a clear pattern on a metal plate
knot|a gold knot with no ends
labyrinth|a stone floor labyrinth of eleven rings from above
mobius|a silver band with one twist
hypercube|a cube within a cube joined at the corners, in thin gold rods
catenary|a hanging chain and the arch that mirrors it
metatron-lamp|thirteen equal glass spheres laid in a hexagonal pattern
squaring|a round table standing exactly on a square carpet
fractal-tree|a bare tree whose every branch repeats the whole
wave|two rings of ripples crossing on a pond
kaleidoscope|flowers seen through a kaleidoscope, eightfold
mandala-sand|a finished sand mandala of plain colours
city-ideal|an ideal star-shaped city from above''','','Counts are exact. If the count cannot be kept, simplify until it can.',med='photo',w=2)
G('building','Sacred building seen as a builder sees it','16:9','''egypt-hypostyle-cutaway|a cutaway of an Egyptian hypostyle hall showing light falling from the clerestory
egypt-pyramid-passage|the great stepped passage inside a pyramid
egypt-pylon|a painted pylon with flag masts, reliefs left smooth
greek-tholos|a round tholos in a mountain valley
greek-oracle|the inner room of an oracle with a tripod
roman-dome|the inside of a great coffered dome with one round opening
roman-mithraeum|an underground vaulted hall with side benches
gothic-nave|a Gothic nave at the hour when the west rose lights the floor
gothic-scaffold|master masons raising a rib vault, wooden centring in place
gothic-crypt|a low crypt with one lamp
byzantine-apse|a gold mosaic apse, empty throne in the middle
romanesque-cloister|a cloister with paired columns, each capital different
islamic-court|a mosque court with a long pool at noon
islamic-dome|the inside of a tiled dome like a flower
hindu-tower|a carved temple tower at sunrise
hindu-stepwell|a deep stepwell with crossing stairs
jain-hall|a white marble hall of a hundred carved pillars
stupa|a great white stupa with a gilded spire
cave-temple|a rock-cut hall with a ribbed stone ceiling
tibetan|a monastery on a cliff with butter lamps inside
pagoda|a wooden pagoda in snow
torii|a line of red gates climbing a cedar hill
zen-garden|a raked stone garden seen from a wooden porch
maya-plaza|a stepped pyramid over jungle mist
inca-stone|fitted giant stones round a sun window
kiva|a round underground kiva with a ladder of light
longhouse|a Norse hall with carved pillars and a long hearth
broch|a round stone tower on a sea cliff
stave-church|a dark timber stave church in winter
rock-church|a church cut down into red rock in one piece
synagogue-ark|a carved wooden ark for scrolls, doors closed
essene-caves|desert caves above a salt lake at dawn
alchemists-house|a cutaway house with laboratory, library and roof terrace
memory-theatre|a wooden memory theatre with rising tiers of small doors
star-fort-observatory|a night observatory with giant stone instruments
floating-temple|a temple on a lake reached by a causeway
winter-solstice-tomb|a passage grave in snow, sun at the door
sound-chamber|a small round stone room made for chanting
garden-labyrinth|a hedge labyrinth with a tree at its heart
bridge-chapel|a chapel built into the middle of a bridge''','each building strictly of its own people','An impression, not a photograph of a named monument. Construction believable down to the joints.',med='photo',w=2)
G('elemental','Element and season skies for backgrounds','9:16','''fire-dawn|a red dawn over black lava, calm in the middle
fire-forge|sparks rising in a dark forge
water-deep|blue-green depth with light from above
water-fall|a veil of water in front of dark rock
air-high|thin high cloud and a crescent
air-feathers|soft white feathers falling past deep blue
earth-cave|a dark cave with one vein of crystal
earth-forest|a mossy forest floor in green shade
spirit-pearl|pearl light with the faintest colours
aurora|green and violet northern lights over ice
milky-way|the Milky Way over a desert
nebula-lapis|a deep lapis nebula with gold dust, very dark in the middle
nebula-rose|a rose and copper nebula, dark in the middle
eclipse|a black sun with a pale crown over a dark sea
storm|a thunderhead with inner light
moon-sea|a path of moonlight on black water
snow-night|snow falling through lamplight
rain-window|rain on dark glass with city lights far off
sandstorm|gold dust over dunes at dusk
spring-mist|blossom in mist
summer-noon|white heat over a wheat field
autumn-wood|red leaves on a dark pool
winter-stars|Orion's season: hard stars over snow
faience|a wall of blue faience tiles, plain, softly lit
midnight-lapis|a slab of midnight lapis with fine gold veins at the edges only
obsidian|black obsidian with gold inlay along the edges
gothic-sapphire|a dark sapphire window with stone tracery at the edges
sandstone|warm sandstone wall with carved lotus border at top and bottom
parchment|clean warm parchment with vine border at the edges
hermetic-green|a dark green enamel field with gold edge work''','','These lie behind text: detail at top, bottom and edges; the middle 60 percent dark, plain and low in contrast.',det='quiet',w=1)
G('texts','Old texts in pictures','4:3','''emerald-1|heaven above and a lake below holding the same mountain
emerald-2|one seed and the forest that came from it
emerald-3|sun and moon as father and mother over a cradle of wind
emerald-4|earth as a nurse with a small star in her arms
emerald-5|smoke parted gently from fire by an unseen hand
emerald-6|a spark going up to heaven and coming down again
emerald-7|light driving darkness from every corner of a room
poimandres-light|a sleeper facing a boundless light that turns to a coiling dark
poimandres-spheres|a soul passing up through seven gates, leaving a coloured cloak at each
poimandres-mind|a craftsman setting seven rings turning
krater|a great bowl set down among people, some stepping into it
rebirth|father and son on a hill at sunrise, the son's body becoming light
cloud-of-incense|Asklepios' three friends in a temple, incense rising as they fall silent
chaldean-fire|a formless fire leaping over water
chaldean-iynx|a spinning wheel of blue fire above a hand
chaldean-dogs|earth-dogs leaping from the ground beside a calm traveller
genesis-light|the first light between waters
genesis-garden|two trees in one garden
jacob|a sleeper with a stone pillow under an opened sky
ezekiel|four living creatures and wheels within wheels in a whirlwind
burning-bush|a bush burning and green at once
elijah|a cave mouth after the fire, one still breath of air
solomon-temple|a temple with two free-standing bronze pillars before the porch
song-of-songs|a locked garden with a fountain
revelation-woman|a woman clothed with the sun, moon under her feet, twelve stars
revelation-city|a cube-shaped city of light with twelve gates
orphic-egg|a silver egg in the arms of night
orphic-tablet|a thirsty soul between two springs, a white cypress by one
eleusis|a great door opening and one ear of wheat held up in the light
cave-of-nymphs|a cave with two doors, looms of stone and bees
plato-cave|prisoners, a wall of shadows and one man climbing to the day
plato-chariot|a winged chariot with one white and one dark horse at the rim of heaven
er-spindle|the spindle of the world with eight nested whorls and three seated women
timaeus|a craftsman mixing the soul of the world in a bowl
golden-ass|a donkey eating roses in a moonlit procession and becoming a man
enoch|a man carried by wind to a house of crystal and fire
tobias|a boy, a dog and a hidden angel by a river with a great fish
inanna|a queen at the seventh gate, putting down her last jewel
gilgamesh|a man at the bottom of the sea holding a thorny plant
enuma|sweet water and salt water mingling before there was land''','each from its own text and people','Paint only what the line says.',w=2)
G('magus','Workers of the art, imagined','3:4','''hermes-trismegistus|Hermes Trismegistus teaching by an obelisk, an imagined likeness
zoroaster|a Persian magus before a fire altar
pythagoras|Pythagoras listening to a blacksmith's hammers
empedocles|Empedocles on the edge of a volcano
apollonius|Apollonius of Tyana in white linen on a road
plotinus|Plotinus dictating in a plain Roman room
iamblichus|Iamblichus at a shrine with a lamp
proclus|Proclus at dawn prayer to the sun on a roof
hypatia|Hypatia with an unmarked globe in Alexandria
maria-prophetissa|Maria the Prophetess at a still
zosimos|Zosimos dreaming on temple steps
jabir|Jabir ibn Hayyan in his laboratory
al-kindi|Al-Kindi watching rays cross in a dark room
thabit|Thabit ibn Qurra with instruments in Baghdad
abulafia|Abraham Abulafia writing by candlelight in white
luria|Isaac Luria walking with students in the hills at sunset
hildegard|Hildegard of Bingen with a wax tablet and light on her brow
albertus|Albertus Magnus with herbs and stones
llull|Ramon Llull with turning paper wheels, unmarked
ficino|Marsilio Ficino playing a lyre to the sun
pico|Pico della Mirandola among many books
trithemius|Trithemius in his abbey library
agrippa|Cornelius Agrippa with a black dog
paracelsus|Paracelsus by a sickbed, sword at his side
dee|John Dee at Mortlake with a shewstone
kelley|a scryer bending over a crystal, a scribe beside him
bruno|Giordano Bruno under a sky of many worlds
fludd|Robert Fludd with a one-stringed world instrument
boehme|Jakob Böhme seeing light in a pewter dish
kircher|Athanasius Kircher in his museum''','each in the dress of his or her own time','Persons long dead, imagined and never presented as a true portrait. One adult figure at work, a fact of their life visible.',w=3)
G('qliphoth','The shells of the Tree','9:16','''1-thaumiel|two dark towers turned against each other under one crown of cloud
2-ghagiel|a thicket of black iron branches that hides a light
3-satariel|a veiled hollow with one closed eye of stone
4-gamchicoth|a banquet hall ruined by its own excess
5-golachab|a burning field with nothing left to burn
6-thagirion|a black sun over a cracked golden court
7-oreb-zaraq|ravens over an overgrown garden
8-samael|a hall of mirrors that all lie
9-gamaliel|a drowned moonlit theatre
10-nahemoth|a mine under a silent city''','Western Qliphothic writing, study only','Places only: no figures, no gore, no signs. Severe and beautiful.',med='visionary',w=3)

# ---- App parts ----
IC = 'search|a magnifier\nfilter|three nested sieves\nbookmark|a ribbon with a notch\nfavourite|a small flame\nhistory|an hourglass\nsettings|a cogwheel with six teeth\nshare|a hand passing a scroll\ndownload|an arrow into a dish\npack|a tied parcel\nlock|a closed padlock\nunlock|an open padlock\nplay|a triangle in a ring\npause|two pillars\nstop|a square stone\nrepeat|a serpent biting its tail\nsound|a small bell with one wave\nmute|a bell with a bar\nmicrophone|a plain microphone\ncamera|a camera obscura box\ncompass|a compass needle\ncalendar|a page with one corner turned\nalarm|a cock crowing\ntimer|a sand glass half run\nmoon|a crescent\nsun|a disc with eight rays\nplanets|a ringed planet\nstar|a five-pointed star\nchart|a divided circle\ntarot|two crossed cards\nrunes|a blank stave stone\ngeomancy|a hand over sand\niching|three stacked bars\npendulum|a pendulum\nscrying|a round mirror\nspirit|a circle and triangle side by side\nangel|a pair of wings\npsalm|a harp\nhymn|a lyre\nprayer|joined hands\ncandle|a candle\nincense|a censer\nherb|a leaf sprig\nstone|a faceted gem\nmetal|an ingot\noil|a flask\nwater|a drop\nfire|a flame\nair|a feather\nearth|a mountain\ntalisman|a pierced disc\namulet|a hand-shaped charm without signs\nsigil|a blank wax seal\nritual|a circle of six dots\njournal|a quill\ndream|a cloud over a pillow\nbook|a closed book\nlibrary|three spines on a shelf\nmap|a folded map\npalace|a pillared doorway\ngarden|a tree in a ring\ndice|a knucklebone\nmoney|a stack of two coins\nheart|a heart\nshield|a shield\nkey|a key\nladder|a ladder\nwarning|a red cord knot\nhelp|a lantern\nadd|a cross of equal arms\ndone|a laurel leaf'
G('icon','Small icons','1:1','\n'.join(f"{l.split('|')[0]}|{l.split('|')[1]}" for l in IC.split('\n')),'','A single flat emblem in pure white on pure black. Six to twelve bold shapes, even weight, rounded joins, gaps that stay open at 24 pixels, inside the middle 70 percent. No shading, no texture.',kind='vector',det='rich',w=1)
PK = [l for l in IC.split('\n')][:0]
G('jewel','Jewel icons, large','1:1','''today|a small gold and enamel sunrise over a horizon bar
cosmos|a gold ringed planet with a sapphire body
grimoire|a jewelled closed book with a serpent clasp
workshop|a crossed burin and hammer in gold
archive|a cedar cabinet with one gold drawer open
rites|an enamelled altar with a flame
spirits|a brass circle and triangle on dark enamel
angels|a pair of enamelled wings
tarot|a fan of three card backs in gold
astrology|a gold divided wheel, no signs
kabbalah|ten pearls joined by thin gold rods as a tree
runes|a set of blank gold-edged stave stones
herbs|an enamelled sprig in a gold vase
stones|a cluster of seven different gems
alchemy|a gold and glass flask with a small sun inside
dreams|a moonstone cloud over a silver pillow
journal|a gold quill across a lapis tablet
gallery|a small triptych with its doors open
palace|a gold temple front with a lit door
practice|a gold lotus with a flame
music|a gold lyre with silver strings
protection|a round shield with a cut garnet
healing|a gold cup with one serpent
prosperity|a gold horn of plenty
love|two linked rings with a rose
study|a gold lamp on a stack of closed books
divination|a crystal sphere on three gold feet
ar|a gold ring standing upright with a view through it
packs|a jewelled casket, lid half open
settings|a gold astrolabe rule on a cogwheel''','','One goldsmith’s object each, clear silhouette at 48 pixels, transparent ground.',kind='cutout',det='rich',med='goldwork',w=1)
G('uipart','Buttons, bars and plates','4:3','''button-lapis|a long low button: lapis slab in a chased gold rim, its face smooth and empty
button-faience|a long low button: blue faience in a bronze rim, face empty
button-garnet|a long low button: garnet enamel in a gold rim, face empty
button-emerald|a long low button: green enamel in a gold rim, face empty
button-silver|a long low button: moonstone in a silver rim, face empty
button-stone|a long low button: carved sandstone with a lotus edge, face empty
button-wood|a long low button: polished cedar with brass ends, face empty
button-round-sun|a round button: gold disc with ray edge, face empty
button-round-moon|a round button: silver disc with bead edge, face empty
chip|a small tag shape in enamel with a pierced end, face empty
chip-on|the same small tag lit from within
card-lapis|a wide card plate: midnight lapis field in a thin worked gold frame, field empty
card-vellum|a wide card plate: clean vellum with a painted vine edge, field empty
card-stone|a wide card plate: alabaster in a papyrus-column frame, field empty
card-night|a wide card plate: dark enamel with tiny gold stars at the edge only, field empty
header-winged|a wide header: a winged sun disc over an empty band
header-serpents|a wide header: two gold serpents facing across an empty band
header-lotus|a wide header: a row of lotus and buds over an empty band
header-stars|a wide header: a crescent and seven plain stars over an empty band
header-books|a wide header: a shelf of closed gilt spines under an empty band
tabbar|a very wide low bar of dark stone with five shallow empty niches
slider-rail|a long thin gold rail with small end caps
progress-lamps|a row of seven small lamps, three lit
badge-1|a round medal of beaten copper, laurel edge, centre empty
badge-2|a round medal of silver, oak edge, centre empty
badge-3|a round medal of gold, lotus edge, centre empty
badge-4|a round medal of lapis and gold, star edge, centre empty
corner-kemet|one upper left corner piece in Egyptian style, papyrus and lotus
corner-gothic|one upper left corner piece in Gothic tracery
corner-islamic|one upper left corner piece in interlaced star work
corner-celtic|one upper left corner piece in knotwork
corner-greek|one upper left corner piece with palmettes
corner-vine|one upper left corner piece of living vine and small birds
corner-alchemy|one upper left corner piece with sun, moon and flask
divider-scarab|a long thin divider with a small winged scarab
divider-torch|a long thin divider with a small double torch
divider-vine|a long thin divider of vine and berries
divider-knot|a long thin divider with one knot
divider-moon|a long thin divider with moon phases as plain discs, new to full to new
divider-eye|a long thin divider with a small blue glass eye bead''','','Seen exactly straight on, symmetrical where it should be, transparent ground, empty fields perfectly smooth. The app adds words, signs and shadows.',kind='cutout',det='rich',med='goldwork',w=1)
G('seal','Wax and metal seals, empty','1:1','\n'.join(f'{k}|{v}, its whole centre one smooth empty field inside a raised ring' for k,v in [x.split('=') for x in 'wax-red=a red wax seal with an uneven edge;wax-black=a black wax seal;wax-gold=a gold-dusted wax seal;wax-green=a green wax seal on a silk cord;wax-blue=a deep blue wax seal;lead=a lead seal hanging from a cord;clay=a dried clay seal on papyrus string;silver-disc=a hammered silver disc;gold-disc=a hammered gold disc;copper-disc=a copper disc with a green edge;iron-disc=a blackened iron disc;tin-disc=a bright tin disc;vellum-disc=a round of virgin parchment with a ruled border left blank;slate-disc=a round of polished slate;wood-disc=a round slice of hazel wood with bark'.split(';')]),'','The app engraves the checked seal here afterwards.',kind='cutout',det='rich',med='photo',w=1)
G('border','Borders of twelve peoples','3:4','\n'.join(f'{k}|a full page border in {v}; the border is one tenth of the width, the whole inside is empty and even' for k,v in [x.split('=') for x in 'kemet=Egyptian block, feather and lotus bands;greek=Greek palmette and wave scroll;roman=Roman acanthus and mask;byzantine=Byzantine jewelled gold;insular=Insular knotwork and beasts;gothic=late Gothic ivy leaf and gold balls;persian=Persian lotus arabesque in blue and gold;ottoman=Ottoman tulip and saz leaf;armenian=Armenian headpiece birds and arcades;ethiopian=Ethiopian interlaced harag bands;tibetan=Tibetan cloud and brocade bands;renaissance=Florentine white vine;alchemical=sun, moon, flasks and vines of the Splendor age;art-nouveau=long water-plant curves;tiedye=resist-dyed spirals and web lines in jewel colours'.split(';')]),'each border strictly of its own people','',det='rich',med='vellum',w=2)

# ---- Print and cloth ----
G('line','Plates for colouring','3:4','''scarab|a winged scarab filled with feather and lotus patterns
kemet-temple|an Egyptian temple court with palms
muses|a wreath of nine attributes: lyre, mask, scroll, globe and the rest
serpent-egg|a serpent round an egg among flowers
moon-gate|a moon gate with willow and hares
tree|a great tree with a hidden owl, fox and stag
hekate|three torches, keys, hounds and a crossroads
dragon|a dragon curled round a tower
peacock|a peacock whose tail fills the page
lotus-mandala|an eightfold lotus mandala
gothic-window|a rose window
labyrinth|a leaf labyrinth
phoenix|a phoenix with spreading tail
mermaid|a sea garden with shells and fish
sun-face|a sun with a calm face and long rays
moon-face|a sleeping moon among clouds
library|a towering library with ladders and cats
apothecary|an alchemist's shelf of jars and plants
bees|a skep hive in a herb garden
elements|four winds, wave, flame and mountain in one page
owl|an owl of patterned feathers
mushrooms|a ring of mushrooms and ferns
mandala-tiedye|a pleated resist-dye mandala as clean lines
angel|a six-winged seraph of feathers and flame''','','Pure black line on pure white. Closed regions, two line weights, no grey, no hatching, no filled shadow, extraordinarily intricate but every space can be coloured.',det='rich',med='ink',w=3)
G('cloth','Dyed and woven cloth','1:1','''spiral|a tie-dye spiral in lapis, turquoise and gold
mandala|a pleated tie-dye mandala of twelve parts in wine and orange
geode|an ice-dyed geode with crystal edges
galaxy|a dark reverse-dyed galaxy
scrunch-moss|a scrunch dye in moss, bark and stone colours
bullseye-sun|a dyed sun bullseye in amber and red
chevron|a deep V-pleat dye in rainbow order
web|fine web lines over deep blue
honeycomb|stitched resist honeycomb in indigo and white
shibori-arashi|pole-wrapped indigo storm lines
shibori-kumo|spider-web tied circles in indigo
altar-cloth-kemet|a woven linen altar cloth with a lotus border
altar-cloth-night|a velvet altar cloth with a stitched star edge
altar-cloth-moon|a silver-grey silk cloth with a single pale disc
tapestry-tree|a wool tapestry of a flowering tree and birds
tapestry-hunt|a millefleurs tapestry ground with no figures
prayer-rug|a woven prayer rug with an arch and hanging lamp, no writing
brocade|a silk brocade of dragons and clouds
embroidered-zodiac|an embroidered ring of twelve small animals and figures of the zodiac pictures
patchwork|a patchwork of eight sacred star blocks''','','Seen exactly from above, flat and even, filling the frame.',det='rich',med='photo',w=2)
G('cover','Book and journal covers','3:4','''grimoire-black|a black leather grimoire with blind tooling and one garnet
grimoire-lapis|a cover of lapis panels and gilt corners
grimoire-green|a green velvet cover with silver clasps
book-of-shadows|a hand-stitched leather journal with a leaf press
dream-journal|a midnight silk cover with a moonstone
moon-journal|a silver-grey cloth cover with thirteen small discs
tarot-journal|a wine-red cover with a gold serpent edge
astrology-journal|a blue cover with an empty gold ring
rite-record|a cedar-board book with leather hinges
prayer-book|a small ivory-coloured book with a gilt edge and ribbon
spirit-book|a parchment-bound folio with ties, stained by use
herbal|a linen cover with a pressed fern under glass''','','Straight on, whole book, title panel left empty and smooth.',det='rich',med='photo',w=2)
