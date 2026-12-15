"""Owner's YouTube playlist "Planetary Magick" (259 videos, fetched 30 Nov 2026 via TubeAlfred) -> media.json:
a per-planet / per-practice index of links the apps open in YouTube. Titles and channels as listed; nothing re-hosted.
Frequencies in the 'Pythagoras Beats' titles are that musician's chosen tones (a sonification), not sounds of planets."""
import json, sys
P = {}
def a(planet, kind, vid, title, ch, extra=None):
    P.setdefault(planet, []).append(dict(kind=kind, id=vid, title=title, channel=ch, **({'num': extra} if extra else {})))
FR, AM, VS, GSA, SAR, EO, MC, CMT, TLL, SA, AS, PB = 'Frater', 'Academia Magicae', 'Vibes of the Sacred', 'Gavin Shri Amneon', 'The Saroth the Mage Experiment', 'Earthen Opus', 'The Marini Consort', 'CHAOS MYSTIC TEMPLE', 'Temple of Limitless Light, ESSG', 'Sibylla Azarica', 'Aloixa Sinclaire', 'Pythagoras Beats'
rows = {
 'Moon': [('prayer','GC-d1QmLYsw','The Daily Archangel Prayers: Monday: Saint Gavriel',FR),('heptameron','ZhWNQpyw4Oc','Heptameron - Monday',AM),('tree','TJjqW4R3Kmg','Tree of Life: Yesod meditation',VS),('angels','sNcH4zAMEco','Yesod Angels',GSA),
   ('hymn','xSHFYrItvm4','Orphic Hymn to the Moon',SAR),('hymn','7xoCaTHFcYg','Orphic Hymns - To the Moon',EO),('music','rfOXi5IeBhk','Invocation to the Moon',MC),('ritual','MKqiZhMAlOc','Initiation and attunement ritual of the sphere of Luna',CMT),
   ('olympic','t3XUSfh4rw4','Ritual of Phul, Olympic spirit of the Moon',CMT),('hexagram','lfQF7dmaNbQ','Greater Ritual of the Hexagram for the Moon',TLL),('intelligence','dhgz_hV-qog','Malcha sigil meditation (intelligence of the Moon)',SA),
   ('square','AAmS8TDUT20',"The Moon's magic square",AS),('tone','YkSClkfkCuA',"Kepler's Moon: Luna 210.42 Hz",PB)],
 'Mars': [('prayer','ebY5lBWo6Lk','The Daily Archangel Prayers: Tuesday: Saint Samael',FR),('heptameron','7nxhJ66PrDA','Heptameron - Tuesday',AM),('tree','CV1jqA_ZmhA','Tree of Life: Geburah meditation',VS),('angels','Fs-_Chs7FYc','The Angels of Gevurah - Mars',GSA),
   ('hymn','ynuLlfAjFMU','Orphic Hymn to Mars',SAR),('hymn','HwarPmupJog','Orphic Hymns - To Mars',EO),('music','1_inQUb-3r8','Invocation to Mars',MC),('ritual','2JVgek0h-74','Initiation and attunement ritual of the sphere of Mars',CMT),
   ('olympic','KOUvIaVTumM','Ritual of Phaleg, Olympic spirit of Mars',CMT),('ritual','OUyBmiBShFM','Forces of Mars protection ritual',CMT),('hexagram','uhsXCubNOpE','Greater Ritual of the Hexagram for Mars',TLL),
   ('intelligence','VbuCCCCoYPI','Graphiel sigil meditation (intelligence of Mars)',SA),('square','yHcDUZs5x-A',"Mars' magic square",AS),('tone','Xu5sl3CiIE0',"Kepler's Mars 144.72 Hz",PB)],
 'Mercury': [('prayer','-LVn8eYVwLw','The Daily Archangel Prayers: Wednesday: Saint Raphael',FR),('heptameron','P1bepZkL0DY','Heptameron - Wednesday',AM),('tree','-rJ1nJ2X2nM','Tree of Life: Hod meditation',VS),('angels','pBmk-l0DEoE','The Angels of the Sephirah Hod',GSA),
   ('hymn','BUWYlE_4FWA','Orphic Hymn to Mercury',SAR),('hymn','xP65DVBD_tw','Orphic Hymns - To Mercury',EO),('prayer2','6ogAEC_Kdq8','Greek Magical Papyri: prayers to Mercury','StellaMantra'),('ritual','AaaD3bTwoGs','Initiation and attunement ritual of the sphere of Mercury',CMT),
   ('olympic','l-5brprDaUE','Ophiel, Olympic spirit ritual',CMT),('intelligence','X-EHfrkVK2U','Tiriel, the intelligence of Mercury',CMT),('hexagram','NltDp633Bsw','Greater Ritual of the Hexagram for Mercury',TLL),
   ('intelligence','_b_RfhJKMks','Tiriel sigil meditation',SA),('square','krLZq3xr4sQ',"Mercury's magic square",AS),('tone','Fc_mu2VCSYY',"Kepler's Mercury 141.27 Hz",PB)],
 'Jupiter': [('prayer','tfqcPBgTb7w','The Daily Archangel Prayers: Thursday: Saint Tzadqiel',FR),('heptameron','Ih5c6NtIzKI','Heptameron - Thursday',AM),('tree','WJ73EXGy068','Tree of Life: Chesed',VS),('angels','wog4YcqE7Po','Angels of Chesed - Jupiter',GSA),
   ('hymn','PRn1o4GdLFs','Orphic Hymn to Jupiter/Zeus',SAR),('music','xLSeHNTXx1Y','Invocation to Jupiter',MC),('ritual','0GHxwHNWYNE','Jupiter ritual of initiation and attunement',CMT),('olympic','xaKpvkGJvjA','Bethor, Olympic spirit of Jupiter',CMT),
   ('hexagram','aekOGAfWE-o','Greater Ritual of the Hexagram for Jupiter',TLL),('seal','jNcG1-sIP6k','Seal of Jupiter sigil meditation',SA),('intelligence','91_i3ajm04A','Jophiel sigil meditation (intelligence of Jupiter)',SA),
   ('square','qICdTRWQvv0',"Jupiter's magic square",AS),('tone','NE70n9-Ft5o',"Kepler's Jupiter 183.58 Hz",PB)],
 'Venus': [('prayer','YQ2SDDNI3JY','The Daily Archangel Prayers: Friday: Saint Haniel',FR),('heptameron','GTwSA8aM_Ak','Heptameron - Friday',AM),('tree','Fg8k_ofnwIM','Tree of Life: Netzach meditation',VS),('angels','YAhs7z9k4C0','The Angels of Netzach - Venus',GSA),
   ('hymn','Dn-ti8Ot2E0','Orphic Hymn to Venus',SAR),('hymn','2jCb0FpgMaU','Orphic Hymns - To Venus',EO),('hymn','xxXozoOwZ9A','Orphic Hymn to Aphrodite (sung)','Queenie Songs'),('music','yPtiLSyrKCs','Invocation to Venus',MC),
   ('ritual','XvWyG5Y6nbA','Oracle of Venus (liturgy)','Fellowship of Isis'),('ritual','Q2fgFeZHjNs','Initiation and attunement ritual of the sphere of Venus',CMT),('olympic','M5Ap19eWd3c','Hagith, Olympic spirit of Venus',CMT),
   ('hexagram','QrJxIYm-RWo','Greater Ritual of the Hexagram for Venus',TLL),('intelligence','VPhJjxckEGY','Hagiel sigil meditation (intelligence of Venus)',SA),('square','jMCH5bSnZ_8',"Venus' magic square",AS),('tone','laEsiA_Ii7o',"Kepler's Venus 221.23 Hz",PB)],
 'Saturn': [('prayer','QmP-PLnfc6g','The Daily Archangel Prayers: Saturday: Saint Tzaphqiel',FR),('heptameron','QE32yPD1y_w','Heptameron - Saturday',AM),('tree','l-u1VKqHFvk','Tree of Life: Binah',VS),('angels','LX0zf5tRTCQ','The Angels of Binah - Saturn',GSA),
   ('hymn','MaGFBB8omIA','Orphic Hymn to Saturn',SAR),('hymn','Ew6HIcCsSng','Orphic Hymns - To Saturn',EO),('music','WuxPDUUkGNg','Invocation of Saturn: meditation, attunement','AJ Khouron'),('ritual','U4JpfGO5GsQ','Initiation and attunement ritual of the sphere of Saturn',CMT),
   ('olympic','1gaDGI0rTYg','Ritual of Aratron, lord of Saturn',CMT),('hexagram','HzYAEzknScQ','Greater Ritual of the Hexagram for Saturn',TLL),('archangel','1J1xZjWaCf4','Archangel Cassiel sigil meditation',SA),
   ('intelligence','tjX_mY-gxmw','Agiel sigil meditation (intelligence of Saturn)',SA),('square','JyLd11epuMw',"Saturn's magic square",AS),('tone','MUpKb3-w8CY',"Kepler's Saturn 147.85 Hz",PB)],
 'Sun': [('prayer','vog7qNGA1jk','The Daily Archangel Prayers: Sunday: Saint Michael',FR),('heptameron','73w1eIEh2jQ','Heptameron - Sunday',AM),('tree','kWsnpteQT3s','Tree of Life: Tiphareth meditation',VS),('angels','Q9UqW49Wvqo','The Angels of Tiphareth',GSA),
   ('hymn','cNuUbdzHddU','Orphic Hymn to the Sun',SAR),('hymn','fGSgc-6LlQQ','Orphic Hymns - To the Sun',EO),('hymn','LNeaKwHbRXE','Orphic Hymn to Helios (sung)','Queenie'),('music','8_LB3Jj8buM','Invocation to the Sun',MC),
   ('ritual','RNv1J8Cc8VY','Initiation and attunement ritual of the sphere of the Sun',CMT),('ritual','Rbr5pyYN8cQ','Planetary ritual of the Sun (Och, Sorath, Nakhiel)',CMT),('olympic','czbYw8LkC7g','Och, lord of the Sun',CMT),
   ('hexagram','BI4NU5pG8rw','Greater Ritual of the Hexagram: the Sun',TLL),('archangel','pTIU4lW-SXQ','Archangel Michael sigil meditation',SA),('intelligence','-ek07KeUW5g','Nachiel sigil meditation (intelligence of the Sun)',SA),
   ('square','XNk1mAAjMbM',"The Sun's magic square",AS),('tone','4ndSKilyG3M',"Kepler's Sun 126.22 Hz",PB)],
}
for p, l in rows.items():
    for k, v, t, c in l: a(p, k, v, t, c)
PENT = {'Moon': ['4h2Uw0CzDlU','tWKxOOeVFnU','m_dYAkmaE-4','JdPMKCc2tAM','hoH1sVwiO_k','EXjR-quHm4o'],
        'Mars': ['Ef4F8VblNvA','wFF70RljdZ4','-LQwcu05hYQ','sHRE02D6qj8','kUuDlwVdwBQ','A5Ti2DGIEcU','OWE-PJ2Dd7M'],
        'Mercury': ['Gt-vUD4fP0E','h7Lx6UXh6_k','y4DEqxw8zLU','Bu_7Kq-6TV4','HsDfDd4uvdc'],
        'Jupiter': ['goxwpUni8ac','z4-n3KXkdm8','A40Yx2gmibs','Jk6GrgwYQKw','ffHkQMp8eoc','bvS5Hk_qP4A','8wRP0YBv_lA'],
        'Venus': ['zDMb5LEBsww','jJke0LEL03c','XgxxEy3gfpQ','41_cIzdAqoo','JxdN_nWn_Gg'],
        'Saturn': ['w0plXWeGJrA','nd6zOAaTedo','Fjf4CIIi6gA','IcBnU8WEHmI','hftDelxGlLs','021pzjLZr7c','82YpNczZ9kc'],
        'Sun': ['8EOMJ4Hh66c','m2Ujp9vPDhY','4kDsAQFOS48','f1oQEyK6UYM','Pc1BuwVNDZ4','4XM4qrHWcjU','sw7pdSKl4JQ']}
for p, ids in PENT.items():
    for i, v in enumerate(ids, 1): a(p, 'pentacle', v, f'Pentacle {i} of {p}: meditation with music', SA, i)
GENERAL = [('Daily foundations','RU0UNau3wzM','The Middle Pillar exercise, explanation and demonstration',TLL),('Daily foundations','kL1V1AdwggQ','Middle Pillar guided meditation','Magnetar'),
  ('Daily foundations','bSOX7soNCYs','How to do the Kabbalistic Cross (with visuals)','Gebo the Shaman'),('Daily foundations','o3RIieKCRA4','The Kabbalistic Cross: guided meditation','The Magick Field Guide'),
  ('Daily foundations','T6im7WMRuv4','Master the Lesser Banishing Ritual of the Pentagram','Aaron J. Cunningham'),('Daily foundations','vwU2hK70OxU','Master the Lesser Ritual of the Hexagram','Aaron J. Cunningham'),
  ('Daily foundations','eUIZdUCKkO0','Lesser Banishing Ritual of the Hexagram, explanation and demonstration',TLL),('Daily foundations','0LnzGCv-f84','The LVX ritual: guided meditation','MageSpace'),
  ('Daily foundations','gFjQCBwV1E8','Daily practice with the 7 rays / 7 planetary forces',TLL),('Daily foundations','CW64mUtXl-4','The Kabbalistic Invocation of Solomon the King','Elikal'),
  ('Daily foundations','0R_cL12umBU',"King Solomon's Kabbalistic Invocation (prayer)",'Ad Gloriam Dei X'),('Daily foundations','f-Cp6rAmjfo','Three prayers from the PGM for the Hermetic practitioner','Schola Hermetica'),
  ('Elements (Bardon)','wgL1VzsZuFM','Introduction to the Elements',TLL),('Elements (Bardon)','65YuGFx5baQ','Bardon pore breathing: Air',TLL),('Elements (Bardon)','8ruA9o0CAMo','Bardon pore breathing: Water',TLL),
  ('Elements (Bardon)','Y5n0w4IYg9s','Bardon pore breathing: Earth',TLL),('Elements (Bardon)','P0bFShKiVdQ','Bardon pore breathing: Spirit (active)',TLL),('Elements (Bardon)','Y3tbuZyFGgQ','Bardon pore breathing: Spirit (passive)',TLL),
  ('Elements (Bardon)','ow9_XZWb8ms','Elemental pore breathing: all four elements and spirit',TLL),
  ('Greater pentagram','gMfGlLNKxAc','Greater Ritual of the Pentagram: Fire (Djinn)',TLL),('Greater pentagram','iGk873wvm04','Greater Ritual of the Pentagram: Water (Nixsa)',TLL),
  ('Greater pentagram','5PupKdDWA7c','Greater Ritual of the Pentagram: Air (Paralda)',TLL),('Greater pentagram','fF0E2VLtkfM','Greater Ritual of the Pentagram: Earth (Ghob)',TLL),
  ('Greater pentagram','3mFcoKIKWiM','The Supreme Invoking Ritual of the Pentagram','POTB'),('Greater pentagram','5rtKqVGTlWE','Thelemic Supreme Pentagram Ritual (breakdown)','POTB'),('Greater pentagram','WBbVK_Upr_o','The Greater Invoking Ritual of the Pentagram','POTB'),
  ('Theurgy','InIbA_csl6M','The Ritual of the Headless One','IOT BIS'),('Theurgy','MBJoJhtEIpU','The Bornless Ritual','Morino Ravenberg'),('Theurgy','a7NfHNGn03w','Combined Seven Spheres culmination rite','Rufus Opus'),
  ('Theurgy','WYju19jutdI','Earth of Sun talismanic planetary rite',TLL),('Theurgy','UsnjhD93XJ8','231 Gates: Kabbalistic prayer','Ari Akiva'),('Theurgy','lXb1-Fw0LVI','The Declarations of Thoth','Altrusian Grace Media'),
  ('Tree of Life','PcmY516avNU','Tree of Life: Malkuth meditation',VS),('Tree of Life','HZp3L6qzysU','Malkuth Angels',GSA),('Tree of Life','l7dXxs47MfQ','Tree of Life: Chokmah',VS),('Tree of Life','2s2thPrplPc','The Angels of Chokmah',GSA),
  ('Tree of Life','3P4AX_PHFGA','Tree of Life: Kether meditation',VS),('Tree of Life','w8taV-vdpeE','The Angels of Kether',GSA),('Tree of Life','l5Od9qYANUI','Omnisutra: Tree of Life (short)',GSA),('Tree of Life','O4fgfp_VxLg','Omnisutra: Tree of Life',GSA),
  ('Archangels','KGlW13kOEDk','Archangel Raziel sigil meditation',SA),('Archangels','hIEmh3sOb0g','Archangel Sandalphon sigil meditation',SA),('Archangels','HuBT_6NYp0U','Archangel Azrael sigil meditation',SA),
  ('Zodiac angels','6pAEMCtRISs','Machidiel, archangel of Aries: sigil meditation',SA),('Zodiac angels','5nUInaYPJ_4','Asmodel, archangel of Taurus: sigil meditation',SA),
  ('Music of the spheres','sPFU41Jf17Q','Music of the Spheres: the harmonic series played by planets','SYSTEM Sounds'),('Music of the spheres','3CF2NASFK7g','Music of the Spheres: orbital frequency sound journey','Sound Coherence'),
  ('Music of the spheres','WDQftZuO3iA','The Music of the Spheres: 2020-2030','Cyclical Dynamics'),('Music of the spheres','iex2nloIQ48',"Kepler's Earth Year 136.10 Hz",PB),('Music of the spheres','6jhgA5gBpxs',"Kepler's Earth Day 194.18 Hz",PB),
  ('Music of the spheres','-YTIufR6E-A',"Kepler's Uranus 207.36 Hz",PB),('Music of the spheres','EM6EVTyHUCk',"Kepler's Neptune 211.44 Hz",PB),('Music of the spheres','ZVwOmwFd4m4',"Kepler's Pluto 140.25 Hz",PB),
  ('Shem ha-Mephorash','RKvx7OyyTfA','72 Shem angels: introduction',CMT),('Shem ha-Mephorash','jPUxBfoTaa0','Vehuiah, the first Shem angel',CMT),('Shem ha-Mephorash','t8JHmITtYwk','Jeliel, the second Shem angel',CMT),
  ('Shem ha-Mephorash','NCf2S2r8DbU','Sitael',CMT),('Shem ha-Mephorash','f8af5jSou6c','Elemiah',CMT),('Shem ha-Mephorash','2FfRoSwgZDQ','Mahasiah',CMT)]
SHEM_NAMES = [(1,'Rqyb8A6A38g','VEHU'),(2,'mwwb8I0jcrk','YELI'),(3,'6ddsFx_jz6E','SIT'),(4,'rfGPwDSDB-E','ELEM'),(5,'3eRgWOcOaJI','MAHASH'),(6,'5T-0Heu27Wo','LELAH'),(7,'8n_B05hZUmo','ACHA'),
  (8,'Ux9M9Mcftbc','KAHET'),(9,'jPozdYJELBM','HEZI'),(10,'luhhTkQ0-CI','ELAD'),(11,'wt27Yzo1aWw','LAV'),(12,'iOlayD428Tk','HAHA'),(13,'r39Zz0dSfKA','YEZEL'),(14,'D_RmlicnRvA','MEBAH'),(15,'kKDfJSUpfWQ','HARI'),
  (16,'q8xqihxi2Xs','HAKEM'),(17,'Ady5vUA59mA','LAV (17th)'),(18,'2ksxJ6PiEhI','KELI'),(19,'K8RL-qsqqi4','Lamed Vav Vav'),(20,'U6M7KwBWJJ4','PAHAL'),(21,'KaR4baWZBA8','NELAK'),(22,'FFEMFM9E2Uc','YEYAYA'),
  (23,'udOXoJmTSx8','MELAH'),(24,'YG70mJV0SBc','CHAHO'),(25,'P_9qawmNhGg','NETAH'),(26,'8V1tgDWR7Y0','HAAH'),(27,'s8I1mymON7U','YERET'),(28,'d-mCMYUcLao','SHAAH'),(29,'vqDCKDaSBaU','RIYI'),(30,'-hu2ujbjFBc','LEKAB')]
gen = [dict(kind=k, id=v, title=t, channel=c) for k, v, t, c in GENERAL] + [dict(kind='Shem ha-Mephorash', id=v, title=f'Name {n}: {nm} (72 Names meditation)', channel=CMT, num=n) for n, v, nm in SHEM_NAMES]
out = dict(source="Owner's YouTube playlist 'Planetary Magick' (PLgaopd186UPMhA5sKwmo1tnKKKwgRkPES), 259 videos; links open in YouTube. Kepler tones are one musician's chosen frequencies, not sounds of the planets.",
           playlist='https://youtube.com/playlist?list=PLgaopd186UPMhA5sKwmo1tnKKKwgRkPES', planets=P, general=gen)
n = sum(len(v) for v in P.values()) + len(gen)
for f in sys.argv[1:]: json.dump(out, open(f, 'w'), ensure_ascii=False)
print('media links', n)
