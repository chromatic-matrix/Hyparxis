#!/usr/bin/env python3
"""Sections U (plate design per type), V (the app's look, screen by screen), W (grimoire chapters), X (making and use),
Y (privacy, budget, safeguards) and Z (final: ranking and anything else). Returns text in the quiz line format."""

TYPES = [('TA', 'Talismans', 'pieces that draw something toward you'), ('AM', 'Amulets', 'pieces that keep something away'),
         ('SS', 'Statement sigils', 'the single sigil of a statement, decorated'), ('HY', 'Hypersigil plates', 'layered plates around a sigil'),
         ('PE', 'Pentacles', 'Key of Solomon pentacles redrawn'), ('GZ', 'Gazing cards', 'cards made for charging and meditation'),
         ('WP', 'Phone wallpapers and lock screens', 'pieces sized for the phone'), ('KP', 'Key pages', 'the explanation page that goes with a plate')]

FRAME = ['Temple aedicule (columns and pediment) | The style bible\'s temple frame.', 'Circular seal rim with beading | A coin or seal edge.',
         'Gothic arch with tracery | Cathedral window.', 'Egyptian pylon and winged sun | Temple gateway.', 'Astrolabe rings | Brass instrument.',
         'Knotwork border | Interlace in gold.', 'Byzantine arch on gold ground | Icon frame.', 'Islamic star border (girih) | Geometric tiling.',
         'Alchemical emblem cartouche | Engraved scrollwork.', 'Plain gold rule | A single fine line.', 'No frame | Floating on the ground.']
CENTRE = ['The sigil | Your statement sigil.', 'Kamea with the traced seal | Magic square and seal.', 'Planet glyph | The planet\'s sign, large.',
          'Deity or angel figure | A painted figure.', 'Pentacle figure | The grimoire figure.', 'Scarab | Egyptian centre.',
          'Sacred geometry figure | Star, vesica or flower.', 'Empty black for gazing | A void for the eyes to rest.']
RINGS = ['Statement and binding | Your words round the rim.', 'Psalm verse | The assigned verse.', 'Orphic hymn micrography | The hymn in tiny letters.',
         'Divine and angel names | Named ring.', 'Zodiac band | The twelve signs.', 'Planetary hour band | The 24 hours.', 'Bead and rosette ring | Ornament only.',
         'Rune row | Twenty-four runes.', 'Date and hour of making | Small margin text.', 'No rings | Clean.']
COLOUR = ['Gold on black | House style.', 'Planet colours | By the piece\'s planet.', 'Lapis and gold | Blue and gold.', 'Vermilion and gold | Red and gold.',
          'Emerald and gold | Green and gold.', 'Violet and silver | Lunar.', 'Parchment and ink | Old page.', 'Flashing colours | Complementary pair; short gazing only.',
          'Gold metal look | Burnished gold leaf.', 'Silver metal look | Silver leaf.', 'Copper or bronze look | Warm metal.', 'Enamel cells | Cloisonne colour.',
          'Gems of the planet set in the rim | e.g. lapis for Jupiter.', 'Pearls | Beaded pearls.', 'No gems | Metal only.']
NATURE = ['The planet\'s animals | e.g. eagle for Jupiter, lion for the Sun.', 'The planet\'s plants | e.g. oak, laurel, rose.', 'Serpents | Wisdom, renewal.',
          'Lions | Sun, strength.', 'Eagles | Jupiter, height.', 'Doves | Venus, peace.', 'Owls | Wisdom, Athena.', 'Ibis | Thoth, learning.', 'Scarabs | Khepri, becoming.',
          'Roses | Love, the Rose Cross.', 'Lotus | Egypt, purity.', 'Laurel | Victory.', 'Vine and grapes | Plenty.', 'Acanthus | Classical ornament.',
          'Deity statues flanking | Classical gods at the sides.', 'Angels at the corners | Guardians.', 'Sphinxes | Egyptian guardians.', 'None | No living things.']
DENS = ['Calm | Much black space.', 'Classic | Balanced.', 'Rich | Full.', 'Maximal | Every space worked.']
BACK = ['Pure black | Highest contrast.', 'Black with faint stars | Night sky.', 'Lapis field | Deep blue.', 'Parchment | Light page.',
        'Nebula | Cosmic colour.', 'Marble | Temple stone.', 'Guilloche lattice | Engraved pattern.']


def opts(lst):
    return ['- ' + o for o in lst]


def plate_types():
    out = ['## U | U. Plate design, type by type | The same design questions for each kind of piece, so each can have its own look. Use "Decide for me" where you do not mind.']
    for code, name, what in TYPES:
        p = f'U{code}'
        out += [f'Q {p}1 o | {name}: frame and architecture', f'h {name}: {what}.'] + opts(FRAME) + ['+decx']
        out += [f'Q {p}2 o | {name}: what sits at the centre'] + opts(CENTRE) + ['+decx']
        out += [f'Q {p}3 m | {name}: rings'] + opts(RINGS)
        out += [f'Q {p}4 m | {name}: colour, metal and gems'] + opts(COLOUR)
        out += [f'Q {p}5 m | {name}: flora, fauna and statues'] + opts(NATURE)
        out += [f'Q {p}6 o | {name}: density'] + opts(DENS) + ['+decx']
        out += [f'Q {p}7 o | {name}: background'] + opts(BACK) + ['+decx']
    return out


SCREENS = [('TD', 'Today'), ('CO', 'Cosmos'), ('GR', 'Grimoire hall'), ('WS', 'Workshop hall'), ('AR', 'Archive'), ('DP', 'Daily practice'),
           ('RP', 'Rite pages'), ('PS', 'Psalms and hymns'), ('TA', 'Tarot'), ('KE', 'Kemet'), ('AN', 'Angels'), ('PC', 'Sacred plate composer')]
SBACK = ['Painted backdrop: celestial temple terrace | Dawn sky over marble.', 'Painted backdrop: observatory and orrery | Brass and nebula.',
         'Painted backdrop: candle-lit scriptorium | Books and lectern.', 'Painted backdrop: alchemical laboratory | Furnace and glass.',
         'Painted backdrop: golden library hall | Endless shelves.', 'Painted backdrop: Egyptian temple | Columns and lamps.',
         'Painted backdrop: heavenly clouds and wings | Angelic.', 'Code-drawn pattern (lattice or guilloche) | Free: no credits.',
         'Stars (the current nebula) | As now.', 'Plain black | Nothing behind the text.']
SLOOK = ['Painted frame around the page | Art pack frame.', 'Painted header picture | A banner at the top.', 'Painted jewel icon for this screen | In the tab bar or hall.',
         'Gilt line icons on its buttons | Drawn gold.', 'Cinzel lettering for titles | Roman capitals.', 'Illuminated drop capitals | First letters gilded.',
         'Ornament at Maximal here | Every surface.', 'Ornament at Classic here | Balanced.', 'Leave the text areas plain | Decoration only at edges.',
         'Leave this whole screen plain | No painting.']


def screens():
    out = ['## V | V. The app\'s look, screen by screen | Two questions per screen: what is behind it, and how it is dressed. Painted pieces cost about 6 US cents; code-drawn patterns cost nothing.']
    for code, name in SCREENS:
        out += [f'Q VS{code}1 o | {name}: backdrop'] + opts(SBACK) + ['+decx']
        out += [f'Q VS{code}2 m | {name}: frame, header, icon, lettering, density, plain areas'] + opts(SLOOK)
    return out


CHAPTERS = ['Planets (the seven, done)', 'Zodiac signs', 'Decans', 'Lunar mansions', 'Elements', 'Sephiroth', 'The 72 Shem angels', 'Archangels',
            'Olympic spirits', 'Key of Solomon pentacles', 'Behenian stars', 'Neteru', 'Orphic gods', 'Personal talismans', 'Sigil gazing cards']


def grimoire():
    out = ['## W | W. The grimoire, chapter by chapter | For each chapter: whether it is made, how full, and how each page is laid out.']
    for i, ch in enumerate(CHAPTERS, 1):
        out += [f'Q WC{i} m | Chapter: {ch}',
                '- Make this chapter | Include it.', '- One plate per item | Full set.', '- Selected items only (name them in the box) | Partial.',
                '- Key page facing each plate | Explanations beside.', '- Painted frame per plate | Uses credits.', '- Code-drawn frame per plate | Free.',
                '- Micrography on every plate | Texts in tiny letters.', '- A chapter title page | Opening plate.', '- Later, not in the first edition | Postpone.',
                '- Leave this chapter out | Not wanted.']
    return out


def closing():
    out = ['## X | X. Making, materials and use in more detail | Practical choices for physical and digital pieces.']
    out += ['Q XM1 m | Printing papers', '- Plain matte paper | Cheap and quick.', '- Heavy art paper | Thick, quality feel.', '- Parchment paper | Old-page look.',
            '- Real vellum or parchment | Traditional; costly.', '- Photo gloss | Bright colours.', '- Metallic gold paper | Shimmer.', '- Black card with gold ink | Night look.',
            '- Sticker vinyl | For stickers.', '- Transparent film | For window or light-box.', '+decx']
    out += ['Q XM2 m | Engraving and carving', '- Metal disc engraved (planet\'s metal or a safe stand-in) | Classic talisman.',
            '- Laser-engraved wood | Clean lines.', '- Hand-carved wood | Your own hand.', '- Engraved glass or mirror | Light and reflection.',
            '- Engraved stone or slate | Durable.', '- Ring or pendant from a jeweller | Wearable.', '- None | No engraving.', '+decx']
    out += ['Q XM3 m | Cloth and textile', '- Tie-dye shirt with the plate printed | Your craft and the plate together.', '- Altar cloth | Under the work.',
            '- Banner for the quarters | Temple hangings.', '- Embroidered patch | Sewn on a bag or robe.', '- Robe or stole | Ritual clothing.',
            '- Pouch for carrying a talisman | Made of the planet\'s colour.', '- None | No cloth.', '+decx']
    out += ['Q XM4 m | Wearing and carrying', '- Pendant | Round the neck.', '- Ring | On the finger.', '- Wallet card | In the wallet.', '- In a pouch | In a pocket or bag.',
            '- Sewn into clothing | Hidden.', '- Under the pillow | At night.', '- In the car | Glove box or mirror.', '- Not worn | Kept in place.']
    out += ['Q XM5 m | Placement', '- On the altar | The temple.', '- Above the front door | The threshold.', '- At the four corners of the home | A ward.',
            '- On the desk | Study and work.', '- In the shop or studio | Business.', '- Buried on the land | When you have land.', '- In the garden | Plants and growth.',
            '- Framed on the wall | Display.', '- Hidden | Out of sight.']
    out += ['Q XM6 m | Consecration texts by source', '- Key of Solomon (Mathers) | Prayers for the pentacles.', '- Agrippa | Book III consecrations.',
            '- Picatrix (Greer and Warnock) | Planetary prayers.', '- Heptameron | The day\'s Latin and English.', '- Orphic hymn of the planet | With the incense.',
            '- The planet\'s psalm | KJV and Hebrew.', '- Golden Dawn (Zalewski; Regardie) | The order\'s rite.', '- Warnock | Practical method.',
            '- Denning and Phillips | Planetary rites.', '- Rankine and d\'Este | From manuscripts.', '- Arbatel aphorisms | Short and devout.', '- My own words | Written by you.', '+decx']
    out += ['Q XM7 m | Timing rules in detail', '- Planetary day and hour | The base rule.', '- Moon waxing for talismans | Growth.', '- Moon waning for amulets | Release.',
            '- Moon not void of course | Effective timing.', '- Planet dignified | Strong planet.', '- Planet angular | Strong placement.', '- Planet direct | Not retrograde.',
            '- Moon applying to the planet | Classic election.', '- Moon in a suitable mansion | Picatrix and Agrippa uses.', '- Behenian star rising or culminating | Star talismans.',
            '- Avoid eclipses | No making near eclipses.', '- Use the app\'s election finder for all of this | Automatic.', '+decx']
    out += ['## Y | Y. Privacy, budget, pace and safeguards in more detail | Rules that govern everything above.']
    out += ['Q YP1 m | Who may ever see the personal pieces?', '- Only me | Private.', '- My teacher or mentor | One trusted person.', '- Students, as examples | Non-personal versions only.',
            '- Nobody, not even in backups | Delete-only.', '- Shown in chat with Claude for checking | As now.']
    out += ['Q YP2 m | Personal data in files and file names', '- No names in file names | Generic names only.', '- No dates of birth anywhere | Never written.',
            '- Personal reasons only in chat, not in files | Nothing on disk.', '- Encrypted backup of personal pieces | Kept safe.']
    out += ['Q YB1 o | Total budget for this whole project', '- Up to 5 dollars | Small.', '- Up to 10 dollars | Moderate.', '- Up to 20 dollars | Generous.',
            '- Up to 50 dollars | Large.', '- As needed, asking at each 10 dollars | Checkpoints.', '+decx']
    out += ['Q YB2 o | Pace', '- A few pieces at a time, perfected | Slow and careful.', '- One full set per week | Steady.', '- As fast as possible | Quick.', '+decx']
    out += ['Q YS1 m | Safeguards', '- Every drawn word checked against its source | As the plates now.', '- A proof report for each piece | Checks listed.',
            '- No piece shown to you until checked | Quality gate.', '- Caution notes on toxic materials | Lead, quicksilver, plants.',
            '- Flagged material never on personal pieces | Default.', '- A licence to depart printed wherever spirits are named | Your rule.', '- Show me the sources for every choice | Full transparency.']
    out += ['Q YS2 o | If a source is uncertain (OCR, garbled, disputed)', '- Withhold it and say so | Default.', '- Use it with a warning | Marked uncertain.',
            '- Ask me | Case by case.', '+decx']
    out += ['## Z | Z. Last: your top ten and anything else | Rank what matters most, and add anything not asked.']
    rank = ['Protection talismans and amulets', 'Peace and calm', 'Wealth and income', 'The tie-dye shop and website', 'Health and vitality', 'Happiness and joy',
            'Home and land', 'Learning and memory', 'Spiritual gifts and the Holy Guardian Angel', 'Teaching and healing others', 'Statement sigils and gazing cards',
            'Hypersigil plates', 'Key of Solomon pentacles', 'Psalm amulets', 'Shem angel pieces', 'Egyptian scarabs and amulets', 'Runes and bind runes',
            'Mansion and decan talismans', 'Behenian star talismans', 'The app\'s painted look', 'The grimoire of sacred images', 'Phone wallpapers and lock screens',
            'Physical engraved pieces', 'Love and friendship', 'Courage and confidence', 'Discipline and daily practice', 'Dreams and sleep', 'Creative work and art']
    out += ['Q Z1 m R | Your top ten priorities, in order', 'h Tap in order of importance: the first you tap is number 1. Up to ten.']
    out += [f'- {r} | Rank it.' for r in rank]
    out += ['Q Z2 m | Anything I have not asked', 'h Write it in the box: anything at all.', '- I have more to say in the box | Read my note.', '- Nothing more | That covers it.']
    return out


def build():
    return '\n'.join(plate_types() + screens() + grimoire() + closing()) + '\n'


if __name__ == '__main__':
    print(build())
