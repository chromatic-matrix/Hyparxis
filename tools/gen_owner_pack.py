import json,os,shutil,subprocess
S='/home/claude/archive/owner_media/drive/sacred_graphics/'; O='/home/claude/ship/packs/sacred_graphics/'; shutil.rmtree(O,ignore_errors=True)
for d in ('art_hi','art/owner','data'): os.makedirs(O+d)
A=json.load(open('/home/claude/magnum/core/build-assets/art_about.json'))
HOPE='Practical Greek Magic, p. 54'; SK='Skinner, The Complete Magician’s Tables, P20, p. 246'
M={1:('Clio','History','Heroic trumpet and water-clock','5 Geburah','She holds an open blank scroll, with an armillary sphere, a crane and a ruined harbour city.'),
2:('Euterpe','The flute','The flute','8 Hod','She plays a double pipe among waterfalls, with two swans and a nautilus shell.'),
3:('Thalia','Comedy','Shepherd’s staff and comic mask','9 Yesod','She lifts a laughing mask above a theatre at sunset, with grapes, bees and two leopards.'),
4:('Melpomene','Tragedy','Tragic mask and the club of Hercules','6 Tiphareth','She holds a weeping mask under an eclipse, with two ravens, a pomegranate and a guttering candle.'),
5:('Terpsichore','Lyric poetry and the dance','The cithara','4 Chesed','She dances with a lyre on a mosaic floor among fires, with cranes and gazelles.'),
6:('Erato','Love poetry','None given in that book','7 Netzach','She holds a glowing rose in a night garden, with two doves and stone cupids.'),
7:('Polyhymnia','Heroic hymns, later mime','A meditative pose, finger to the mouth','3 Binah','She stands veiled before a candlelit choir, among white lilies.'),
8:('Urania','Astronomy','Celestial globe and compass','2 Chokmah','She holds a globe of stars, with winged sphinxes, telescopes and a pyramid under a ringed planet.'),
9:('Calliope','Epic poetry and eloquence','Stylus and tablets','1 Kether','She holds a stylus and a blank tablet, with an eagle over ships in a storm.')}
P={'saturn':'An old bearded king enthroned, with hourglass, sickle and a labyrinth floor, under a ringed planet.','jupiter':'An enthroned king with a thunderbolt, an eagle beside him, oak leaves and a storm.','mars':'An armoured warrior with sword and shield, a wolf at his feet, a burning citadel behind.','sun':'A laurel-crowned youth with a lyre, an amber lion, and the sun’s chariot over the sea.','venus':'A goddess in rose silk with doves, roses and a great shell, water at her feet.','mercury':'A winged-sandalled youth with the caduceus and books, a tortoise and a rooster, in a library of stairs.','moon':'A goddess lifting a crescent before the full moon, with white horses, lilies, shells and pearls.'}
X={'muse__00-threshold':('The Threshold','Gate','An ibis-headed figure with a staff floats before a golden pyramid, above a great ankh and a winged scarab, all ringed by a golden serpent.','A place to begin before the Nine Muses. The ibis head is the form of Djehuti (Thoth).'),
'scarab__heart-of-manhata':('Heart of Manhata','Heart vessel','A golden heart-shaped vessel with a red stone at its centre, under an eclipse, between two seated statues.','The title is yours. I found no source for the name, so none is claimed.'),
'scarab__papyrus-gate':('Papyrus Gate','Scarab scene','Two winged green scarabs face each other on papyrus stems above a night marsh, with a kingfisher, a frog and a white lotus.',''),
'scarab__wings-of-dawn':('Wings of Dawn','Winged scarab','A turquoise scarab lifts a red sun disc over a river lined with lotus columns.',''),
'visionary__angels':('Angel in Prayer','Visionary art','A white and gold angel bowed in prayer in a dark vaulted hall. The lower part is left dark for text.',''),
'visionary__cosmos':('The Armillary Cosmos','Visionary art','A blue world inside golden rings among blue clouds of stars.',''),
'visionary__dawn':('Khepri at Dawn','Visionary art','A turquoise scarab with inlaid wings and a red sun disc on black.',''),
'visionary__scribe':('The Scribe of the Gods','Visionary art','A dark seated statue with an ibis head, under the moon between columns.','The ibis-headed scribe is the form of Djehuti (Thoth).'),
'visionary__today':('Temple Sunrise','Visionary art','The sun rises between two columns over a lotus pool.',''),
'visionary__vault':('The Vaulted Hall','Visionary art','A cathedral of stone with a rose window and shafts of coloured light.',''),
'frame__page':('Page Frame','Empty frame','A gold and lapis page frame with roses, serpents and small arches, its centre left clear.',''),
'frame__round':('Round Frame','Empty frame','A round frame of roses and scaled serpents around clear lapis.','')}
SC=[['Symbol of','The sun god Khepera: life, regeneration, renewal','Book page 26 of the amulet handbook in your library']]
src='From your HYPARXIS Sacred Graphics Master Collection on Drive'
import sqlite3
bk=sqlite3.connect('/home/claude/magnum/core/build-assets/core.sqlite').execute('select * from mined_book where rowid=279').fetchone(); SC[0][2]=bk[2].split(':')[0]+', p. 26'
SETS={'own_muse':'The Nine Muses (your art)','own_planet':'Seven planetary sanctuaries (your art)','own_scarab':'Egyptian scarabs (your art)','own_visionary':'Visionary art (your art)','own_frame':'Illuminated frames (your art)'}
pics={};ab={}
for f in sorted(os.listdir(S)):
    st=f[:-4]; s,n=st.split('__'); k='own_'+st.replace('__','_').replace('-','_')
    im=subprocess.run(['identify','-format','%w %h',S+f],capture_output=True,text=True).stdout.split(); w,h=map(int,im)
    from PIL import Image; g=Image.open(S+f).convert('RGB'); g.save(O+f'art_hi/{k}.webp',quality=93,method=5)
    g.resize((720,round(720*h/w)),Image.LANCZOS).save(O+f'art/owner/{k}.webp',quality=84,method=5)
    sec=[]; order=0; planet=''
    if s=='muse' and st in X or s in('scarab','visionary','frame'):
        t,kind,see,note=X[st]; sec=[['What you are looking at',[['Shown',see,'']]+([['Note',note,'']] if note else [])]]
        if 'carab' in see: sec.append(['The scarab',SC])
        order=0 if st=='muse__00-threshold' else sorted(X).index(st)+1
    elif s=='muse':
        i=int(n[:2]); t,field,sym,seph,see=M[i]; t0=t; order=i; kind='Muse'
        sec=[['What you are looking at',[['Shown',see,'']]],['The Muse',[['Rules over',field,HOPE],['Her signs in the book',sym,HOPE],['On the Tree of Life','Sephirah '+seph,SK]]]]
    else:
        planet=n.capitalize(); t='Sanctuary of '+('the ' if n in('sun','moon') else '')+planet; kind='Planetary sanctuary'; see=P[n]
        key=next(x for x in A if x.startswith('planetimage_'+n)); sec=[['What you are looking at',[['Shown',see,''],['Note','A free composition of yours, not painted from one book’s description.','']]]]+[q for q in A[key]['s'] if q[0]!='What you are looking at']
    pics[k]={'path':f'owner/{k}.webp','set':'own_'+s,'caption':t,'source_work':'','source_page':'','stream':'','source_line':src,'w':w,'h':h,'n':order,'planet':planet}
    ab[k]={'t':t,'k':kind,'s':sec}
json.dump({'pictures':pics,'sets':SETS},open(O+'data/painted_add.sacred_graphics.json','w'),ensure_ascii=False)
json.dump(ab,open(O+'data/art_about.sacred_graphics.json','w'),ensure_ascii=False)
print(len(pics),[(k,len(v['s'])) for k,v in ab.items()]); print(json.dumps(ab['own_muse_01_clio'],ensure_ascii=False)); print(json.dumps(ab['own_planet_mars'],ensure_ascii=False)[:900]); print(SC)
