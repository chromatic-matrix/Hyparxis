"""Daily practice library, phases 1 and 2 of the OMNI-PRAXIS track (proj/prompts/DAILY_PRACTICE_MINING_PROMPT_2026-12-16.md).

Harvests from the mined book records every entry that is a thing to say, pray, breathe or do each day, and classifies it by the
entry's own words and the record's section, with no model:
  kind     the numbered heads of section 4 of the prompt (affirmation, autosuggestion, self_talk, mind_method, prayer, spell, chant,
           breath, posture, movement, energy, relaxation, routine), plus meditation (section 2 of the prompt counts "meditation and
           visualisation" as a group of its own); "unclear" when the entry is a practice but its kind cannot be told
  family   the sub-families the prompt lists under each kind; "unclear" when the entry's words do not say which (never guessed)
Every row is of source kind FROM A BOOK (law 1): the record's own text (readers paraphrased in-copyright books; public-domain records may
hold the author's words), with book and the single pdf page. An entry without a page is dropped, never given a guessed page. Entries
from in-copyright books that carry a quotation of more than 15 words are dropped and counted.

Flagged and shown in full with cautions (owner's ruling, 16 Dec 2026: "harmful workings are shown in full, with cautions"): anything the
record flags in ethics_flag (baneful, coercive, animal harm ...), and harmful or coercive workings by their own words (cursing, binding
another person, compelling love, revenge, anything aimed at a person without consent). Such a row has flagged = 1, flag_reason in plain
words, and offer = 0: it never enters a set, a course or "Continue". Its kind is worked out as for other items where possible, else
'working'. One kind of item loses its steps: where the record itself withheld the method because it poisons, drugs or injures a person or
an animal (the builder's limit), the row keeps its title, purpose, cautions and the record's withheld note, and no steps.
offer = 0 also for any record item carrying "offer_as_practice": false (a risk to one's own body: shown as printed, never offered).
Flagged and kept: `adult` (sexual practice, law 6: hidden until the owner turns the switch on); `withheld` (a step that cuts, burns or
injures the body: the name and the flag are kept, the method is dropped, a harmless substitute is given, law 3).
Safety fields (law 3) for every physical item and every item a plain rule flags: level, what it loads, who should not, a gentler form.
The record's own cautions are kept as "From the record"; the rule-based lines are marked as common caution or as the app's.

Usage: python3 -I tools/gen_daily_practice.py RECORDS_DIR CORE_SQLITE [EXCLUDED_JSON]
Writes table daily_practice into CORE_SQLITE (dropped and rebuilt each run), merging the app's translations from
tools/data/practice_translations.json into english_app / translit_app / app_basis / app_note (see apply_translation).
"""
import collections, glob, hashlib, json, os, re, sqlite3, sys

PLANETS = ['Sun', 'Moon', 'Mercury', 'Venus', 'Mars', 'Jupiter', 'Saturn']
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
WEEKDAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
SEPHIROTH = {'Kether': r'Kether|Keter', 'Chokmah': r'Chokmah|Chokhmah|Hokmah|Chochmah', 'Binah': r'Binah', 'Chesed': r'Chesed|Hesed',
             'Geburah': r'Geburah|Gevurah', 'Tiphareth': r'Tiphareth|Tiferet|Tipheret', 'Netzach': r'Netzach|Netsah', 'Hod': r'Hod',
             'Yesod': r'Yesod', 'Malkuth': r'Malkuth|Malkhut|Malchut'}
MAXQ = 15

# ------------------------------------------------------------------------------------------------ text helpers
def j(v):
    if v is None: return ''
    if isinstance(v, list): return '; '.join(j(x) for x in v if j(x))
    if isinstance(v, dict): return '; '.join(f'{k}: {j(x)}' for k, x in v.items() if j(x))
    return str(v).strip()

def strs(v):
    if v is None: return []
    if isinstance(v, list): return [s for s in (j(x) for x in v) if s]
    s = j(v); return [s] if s else []

def clean(t):
    return re.sub(r'\s+', ' ', str(t or '')).strip()

QUOTE = re.compile(r'"([^"]+)"|“([^”]+)”')
def long_quote(t):
    return any(len((a or b).split()) > MAXQ for a, b in QUOTE.findall(t))

def single_page(p):
    """The single page of a page field: the first pdf page when the field names one, else the first number. '' when none."""
    p = clean(p)
    if not p: return ''
    m = re.search(r'pdf\.?\s*(?:pp?\.?\s*)?(\d+)', p, re.I)
    if m: return m.group(1)
    m = re.search(r'\d+', p)
    if m: return m.group(0)
    m = re.match(r'^([ivxlc]+)\b', p, re.I)
    return m.group(1).lower() if m else ''

TXT_LINES = re.compile(r'^txt\s+lines?\s*(\d+)(?:\s*[-\u2013]\s*(\d+))?', re.I)
def txt_lines(raw):
    """'txt lines a-b' (or 'txt line a') when the record's page field names lines of a plain-text copy rather than a page, else ''. Only the
    first range is kept; the row id still hangs on the first number, so ids do not change."""
    m = TXT_LINES.match(clean(raw))
    if not m: return ''
    return f'txt lines {m.group(1)}-{m.group(2)}' if m.group(2) else f'txt line {m.group(1)}'

def page_basis(rec, raw):
    if txt_lines(raw): return 'txt'
    notes = ' '.join(str(rec.get(k) or '') for k in ('edition_note', 'page_note', 'page_convention', 'pagination_note'))
    if re.search(r'pdf', raw, re.I): return 'pdf'
    if re.search(r'Page refs are PRINTED pages', notes): return 'printed'
    return 'pdf'   # mining protocol: every page is the PDF page of the owner's file unless the record says otherwise

# ------------------------------------------------------------------------------------------------ harm, adult, injury
PERSON = r"(?:him|her|someone|somebody|another( person)?|others|a (?:person|man|woman|lover|rival|thief|enemy|husband|wife|girl|boy)|(?:your|his|her|the|an|one'?s|thine) (?:lover|beloved|enemy|enemies|rival|ex|partner|husband|wife|person|man|woman|thief|judge|neighbou?r|foe|foes|adversar\w*))"
HARM_PERSON = (r"\bharm (?:" + PERSON + r")|\b(?:destroy|ruin|overthrow|confound|subdue|defeat|crush|punish|blind|silence) (?:" + PERSON + r")"
               r"|\bcause (?:the )?(?:illness|sickness|disease|death|harm|misfortune|ruin|madness|impotence|poverty)|\bto kill\b(?! (?:the )?(?:pain|fear|doubt|weeds|vermin|pests))|\bkill (?:" + PERSON + r")"
               r"|make (?:" + PERSON + r") (?:ill|sick|suffer|die|love|return|obey|leave|fall|come back|desire|want|impotent|mad|poor|lose)"
               r"|\bbind(?:ing|s)? (?:" + PERSON + r")|\b(?:compel|coerce|dominate|subjugate|enslave|torment|afflict|control)(?:s|d|ing|ling|led)? (?:" + PERSON + r")"
               r"|force .{0,25}\bto (?:love|return|obey|marry)|\bbreak up (?:a|the|their|his|her) (?:couple|marriage|relationship|union)|separat(?:e|ion of) (?:a couple|lovers|husband|man and wife|the lovers)"
               r"|against (?:his|her|their) will|without (?:his|her|their) (?:knowledge|consent)|return(?:ed|s)? to (?:the )?sender|send it back to|\bpoison (?:" + PERSON + r")"
               r"|\brevenge|\btake vengeance|\bimprecat|\bmalefici|black magic|baneful|love[- ]?binding|\bhoney ?jar\b(?=.{0,40}\b(him|her)\b)")
HARM_AIM = re.compile(r"\bcurs(?:e|es|ed|ing)\b|\bhex(?:es|ed|ing)?\b|\bjinx|" + HARM_PERSON, re.I)
HARM_STEPS = re.compile(HARM_PERSON, re.I)
DEFENSIVE = re.compile(r"\b(?:remov\w*|break\w*|lift\w*|undo\w*|cleans\w*|protect\w*|guard\w*|defen[cs]\w*|ward\w*|against|from|antidote\w*|uncross\w*|dispel\w*|repel\w*|free\w*|cure\w*|cancel\w*|neutrali[sz]\w*|safe|defeat\w*|counter\w*|clear\w*|reverse\w*|avert\w*|turn\w* away|escape\w*|survive\w*|vanquish\w*|identify\w*|identifying|non-|detect\w*|test\w* (?:the )?intention\w*)"
                       r"\W+(?:\w+\W+){0,4}?(?:curs(?:e|es|ed|ing)|hex(?:es|ed|ing)?|jinx\w*|evil eye|harm|enem\w*|binding|black magic|malefic\w*|baneful \w+|revenge|witch\w*|sorcer\w*)"
                       r"|\b(?:curse|hex|jinx)[- ]?(?:break\w*|remov\w*|revers\w*|lift\w*|clear\w*|kill\w*)|\b(?:no|none|nothing|not|never|cannot|can't|nor|neither)\b\W+(?:\w+\W+){0,4}?(?:harm|hurt|injure)\w*", re.I)
HARM_CATS = {'curse', 'binding', 'love/binding', 'compulsion', 'imprisonment', 'baneful', 'necromancy', 'sacrifice'}
HARM_SPELL_CATS = re.compile(r'baneful|coercive|Domination', re.I)

ADULT = re.compile(r"\bsex(ual|ually|-magic| magic)?\b|\bcoitus|intercourse|\borgasm|\bsemen\b|seminal|\bkarezza|maithuna|\berotic|\bmasturbat|\bIX[°º]|\bXI[°º]|\bVIII[°º]|sexual fluids|\bsex act|making love\b|tantric union|union of the sexes", re.I)

ABSTAIN = re.compile(r"\b(abstain\w*|abstinence|refrain\w*|avoid\w*|no|without|chastity|chaste|celiba\w*|free from|nor)\W+(?:\w+\W+){0,4}?(sex\w*|intercourse|coitus|orgasm\w*)", re.I)
TOXIC = re.compile(r"\b(belladonna|deadly nightshade|henbane|datura|thorn ?apple|jimson|mandrake|aconite|monkshood|wolfsbane|hemlock|opium|arsenic|quicksilver|foxglove|digitalis|ergot|savin|pennyroyal|hellebore|yew)\b", re.I)
INGEST = re.compile(r"\b(drink|drunk|eat|eaten|swallow\w*|ingest\w*|tea|infusion|decoction|potion|ointment|salve|rub\w*|anoint\w*|smok\w*|inhal\w*|apply\w* to (the )?skin|on the skin)\b", re.I)
INJURY = re.compile(r"\b(cut|cutting|prick|pricking|pierc\w*|lanc\w*|gash\w*|slash\w*) (into )?(your|the|one'?s|his|her) (own )?(skin|finger|flesh|arm|thumb|hand|body|tongue|vein|palm|chest|wrist)"
                    r"|(your|one'?s|his|her) own blood|draw(ing)? blood from (your|one'?s|his|her|the) (finger|thumb|arm|hand|body)|bloodlett\w*|\bscourg\w*|flagellat\w*"
                    r"|\bwhip(ping)? (yourself|oneself|himself|the (body|back))|\bbrand(ing)? (the|your|one'?s) (skin|flesh|body)|burn (your|the|one'?s|his) (skin|flesh|hand|arm|body)"
                    r"|scarif\w*|self-harm|self-injur\w*|mutilat\w*|hot iron (to|on) (the )?(skin|flesh)|(swallow|drink|eat) (poison|mercury|arsenic|quicksilver)"
                    r"|(nail|needle|thorn)s? (into|through) (your|the|one'?s) (skin|flesh)", re.I)
ANIMAL = re.compile(r"\banimal\b|\bbird\b|rooster|\bcock\b|hen\b|\bcat\b|\bdog\b|\bgoat|\blamb\b|\bdove\b|\bkid\b|frog|toad|\bkill|slaught|sacrific|behead|human remains|corpse|skull", re.I)

# the builder's limit (first set 13 Dec, kept by the ruling of 16 Dec 2026): a step whose method physically poisons, drugs or injures another
# person, or kills or injures an animal, is not written out in a flagged row; the row keeps its name, purpose, cautions and the rest.
CREATURE = r"(?:animal|beast|bird|cock|rooster|hen|chicken|cat|dog|goat|kid|lamb|sheep|ram|ewe|calf|cow|bull|ox|pig|ass|donkey|dove|pigeon|crow|raven|owl|bat|mouse|mice|frog|toad|lizard|snake|serpent|hare|rabbit|mole|falcon|hawk|swallow|gosling|goose|fish|eel|creature|victim)s?"
PHYS_HARM_OTHER = re.compile(r"\b(?:slaughter\w*|sacrific\w*|kill\w*|slay\w*|slit\w*|behead\w*|strangl\w*|drown\w*|flay\w*|skin(?:s|ned|ning)?|disembowel\w*|cut(?:s|ting)? off (?:the |its |their )?(?:head|throat)|cut(?:s|ting)? (?:the |its |their )?throat|tear(?:s|ing)? out (?:the |its )?(?:heart|eye|tongue)|pierc\w*|stab\w*|burn\w* (?:it |them )?alive|boil\w* (?:it |them )?alive|cook\w*|blind\w*)\W+(?:\w+\W+){0,4}?(?:live |living |young |newborn |black |white |red )?" + CREATURE + r"\b"
                             r"|\bcut\w* off (?:\w+ ){0,2}heads?\b|\b(?:take|took|tear|tore|rip|cut)\w* out (?:\w+ ){0,3}(?:hearts?|eyes?|tongues?|livers?|gall)\b|\bwring\w* (?:\w+ ){0,2}necks?\b"
                             r"|\b(?:live|living) " + CREATURE + r"\b|\bburn\w*\W+(?:\w+\W+){0,3}?" + CREATURE + r"\W+whole\b|\b" + CREATURE + r"\W+(?:\w+\W+){0,3}?(?:alive|while (?:it is |still )?alive)"
                             r"|\bpoison\w* (?:" + PERSON + r")|\b(?:put|mix|slip|add|pour|give|feed)\w*\W+(?:\w+\W+){0,8}?(?:in|into|to) (?:his|her|their|the (?:victim|person|man|woman)'?s?) (?:food|drink|wine|coffee|tea|meal|bread|cup|bath)"
                             r"|\b(?:give|feed)\w* (?:it )?to (?:" + PERSON + r")(?= to (?:eat|drink))", re.I)

COVERT_DOSE = re.compile(r"\bpoison\w* (?:" + PERSON + r")|\b(?:put|mix|mixed|slip|add|pour|give|feed)\w*\W+(?:\w+\W+){0,8}?(?:in|into|to) (?:his|her|their|the (?:victim|person|man|woman)'?s?) (?:food|drink|wine|coffee|tea|meal|bread|cup)", re.I)

def ethics_out(it):
    f = clean(it.get('ethics_flag'))
    return bool(f) and f.lower() not in ('none', 'no', 'false', 'n/a')

def is_harmful(aim, steps='', cat='', spell_cat=''):
    """Why an item is harmful or coercive, or ''. [aim]: its name, purpose and words; [steps]: its method. Protective, defensive and negated
    mentions ("against curses", "hex-breaking", "no one can harm him") do not count."""
    if cat.lower() in HARM_CATS: return 'category: ' + cat
    if spell_cat and HARM_SPELL_CATS.search(spell_cat): return 'category: ' + spell_cat
    m = HARM_AIM.search(DEFENSIVE.sub(' ', aim)) or HARM_STEPS.search(DEFENSIVE.sub(' ', steps))
    return ('words: ' + m.group(0)) if m else ''

# ------------------------------------------------------------------------------------------------ kind and family
def rx(*alts): return re.compile('|'.join(alts), re.I)

KIND_RULES = [   # (kind, pattern) tried in order on the item's name, then its purpose/type, then its steps
    ('affirmation', rx(r'\baffirm')),
    ('autosuggestion', rx(r'auto-?suggest', r'\bCou[ée]\b', r'self-suggestion', r'suggestions? (before|at|on) (sleep|waking)', r'subconscious (programming|suggestion)')),
    ('mind_method', rx(r'self-hypno', r'\bhypnosis', r'hypnotic (induction|trance|suggestion)', r'hypnoti[sz]e (yourself|oneself)', r'(set|setting|fire|firing|create|install)\w* (an |the )?anchor', r'gesture anchor', r'anchor(ing)? (a |the |your )?(state|feeling|response|trigger)', r'\breframing\b', r'future pacing', r'\bswish\b', r'time ?line therapy', r'parts work', r'\bNLP\b',
                       r'neuro-?linguistic', r'neurosculpt', r'memory palace', r'method of loci', r'mental rehearsal', r'mirror work', r'\bscripting\b')),
    ('self_talk', rx(r'letter to (your|my) (future|tomorrow|self)', r'future self', r'self-talk', r'inner dialogue')),
    ('routine', rx(r'evening review', r'review of the day', r'nightly review', r'daily review', r'examination of conscience', r'self-examination', r'retrospect',
                   r'morning (routine|set|programme|program)', r'daily (routine|programme|program|regimen|schedule)', r'midday reset')),
    ('relaxation', rx(r'\brelax', r'body scan', r'yoga nidra', r'dream incubat', r'incubat\w* (a )?dream', r'dream recall', r'recall (of )?(your )?dreams', r'lucid dream',
                      r'\binsomnia', r'\bfor sleep\b', r'good sleep', r'falling asleep', r'restful sleep')),
    ('movement', rx(r'qi ?gong', r'chi kung', r"t'?ai ?chi", r'\bkata\b', r'martial', r'walking (meditation|practice)', r'circumambulat', r'sun salutation', r'surya namaskar',
                    r'yoga sequence', r'\bwhirl', r'sacred dance', r'\bdance\b', r'eight brocades', r'\bstretch(es|ing)?\b')),
    ('energy', rx(r'middle pillar', r'circulation of (the )?(light|body of light|force|energy)', r'body of light', r'light ?body', r'\bchakra', r'kundalini', r'\bmudra', r'\bbandha',
                  r'\btantr', r'sephiroth (on|in) the body', r'\bnadi', r'\bprana\b', r'\bpranic', r'energy (body|centres|centers|work|circulation)', r'\baura\b', r'astral body',
                  r'\bchi\b', r'\bqi\b', r'microcosmic orbit', r'pillar of light', r'sphere of sensation')),
    ('breath', rx(r'\bbreath', r'\bbreathing', r'pranayama', r'\binhal', r'\bexhal', r'nostril')),
    ('posture', rx(r'\basana', r'\bposture', r'god-?form', r'\bstanding (practice|meditation|pose)', r'\bstillness', r'\bsitting (still|practice|meditation)', r'\bpose\b')),
    ('chant', rx(r'\bmantra', r'\bchant', r"\bvibrat\w* (the |a |each |every |his |her |its )?(divine |holy |sacred |god-?|angelic |secret |barbarous )?(names?|words?|letters?|vowels?|formula)", r'\bvibratory formula', r'\bintone', r'\bintoning', r'\bvowel', r'\bjapa\b', r'\bdhikr', r'\bzikr', r'\bremembrance of\b', r'\bAUM\b', r'\bOM\b',
                 r'divine names?\b.{0,30}\b(repeat|recite|times)', r'(repeat|recite)\w* .{0,30}(divine )?name of god')),
    ('prayer', rx(r'\bpray', r'\bprayer', r'\bpsalm', r'\bhymn', r'\badoration', r'\badore\b', r'\blitany', r'\bgrace\b', r'thanksgiving', r'\bconfession', r'\borison',
                  r'\bpraise', r'\bbenediction', r'\bblessing over', r'\bdevotion', r'\binvocation of (god|the lord|the divine)', r'\bcollect\b', r'\bnovena', r'\brosary')),
    ('meditation', rx(r'\bmeditat', r'\bvisuali[sz]', r'\bcontemplat', r'\bconcentrat', r'\bpath-?work', r'\bmindful', r'\bimagin(e|ation) (yourself|the|a)', r'\bawareness exercise',
                      r'\bthought control', r'\bemptiness of mind', r'\bvacancy of mind', r'\btrance\b')),
]
KINDS = [k for k, _ in KIND_RULES]

FAMILY_RULES = {
    'affirmation': [('if-then', r'\bwhen\b.{1,60}\bI will\b|\bif\b.{1,60}\bthen\b'), ('gratitude', r'grateful|gratitude|thank'), ('courage', r'courage|brave|fear(less)?\b|bold'),
                    ('discipline', r'disciplin|habit|persever|persist'), ('study and memory', r'\bstud(y|ies)|memory|\blearn|remember'),
                    ('money and stewardship', r'money|wealth|prosper|abundan|riches|financ|income'), ('body and health', r'health|\bbody\b|\bheal|vitality|strength of body'),
                    ('relationships', r'\blove\b|friend|partner|relationship|family'), ('service', r'\bserv(e|ice)'), ('release and forgiveness', r'forgiv|release|let go'),
                    ('protection and boundary', r'protect|boundar|shield|safe'), ('shadow and integration', r'shadow|integrat'), ('mortality and proportion', r'mortal|death|\bdie\b'),
                    ('craft and vocation', r'\bwork\b|craft|vocation|career|\bart\b'), ('devotion', r'\bGod\b|divine|holy|\bLord\b|angel'), ('magical will', r'\bwill\b|magic|magick'),
                    ('values', r'\bvalue|truth|honest'), ('self-respect', r'self-(respect|worth|love|esteem|compassion)|worthy'), ('identity', r'\bI am\b'),
                    ('process', r'\bI (do|act|choose|go|work|practise|practice)\b|\btoday I\b')],
    'autosuggestion': [('counted on a cord', r'\bknot|\bcord\b|\bbead|rosary|\d+ times|count(ed|ing)? (repetitions|on)'), ('general formula', r'Cou[ée]|every day,? in every (way|respect)|general formula'),
                       ('whispered or silent', r'whisper|silent|silently|under (the|your) breath'), ('waking formula', r'\bwak(e|ing)\b|on rising|morning'), ('bedtime formula', r'sleep|\bbed\b|night'),
                       ('specific formula', r'specific|particular (aim|wish|goal)')],
    'self_talk': [('letter to tomorrow', r'letter'), ('future self', r'future self'), ('question form', r'\?|question'), ('by name', r'by (your|one\'s) (own )?name'),
                  ('second person', r'\byou are\b|second person'), ('first person', r'\bI am\b|first person')],
    'mind_method': [('self-hypnosis', r'hypnosis|hypnoti[sz]e|induction|deepener'), ('anchoring', r'\banchor'), ('reframing', r'refram'), ('future pacing', r'future pacing'), ('swish', r'swish'),
                    ('timeline', r'time ?line'), ('parts work', r'parts work|\bparts\b'), ('scripting', r'scripting|write (it|them) out by hand'), ('mirror work', r'mirror'),
                    ('mental rehearsal', r'rehears'), ('memory palace', r'memory palace|method of loci|\bloci\b')],
    'prayer': [('on waking', r'on waking|upon waking|on rising|upon rising|wak(e|ing) up|when (you|one) (wake|rise)'), ('sunrise', r'sunrise|\bdawn\b|daybreak|rising sun|sun ?rise'),
               ('noon', r'\bnoon\b|midday|mid-day'), ('sunset', r'sunset|sun ?set|\bdusk\b|setting sun'), ('midnight', r'midnight'),
               ('before food', r'before (eating|meals?|food|breakfast|dinner|supper)|\bgrace\b|over (the )?(food|bread|meal|wine)'), ('before work', r'before (work|beginning (any|a|the) work|any undertaking|an undertaking)'),
               ('before study', r'before (study|studying|reading|lessons?)'), ('before sleep', r'before (sleep|bed|retiring)|bed ?time|on retiring|lying down|compline|night prayer|falling asleep'),
               ('for the dead and ancestors', r'\bthe dead\b|\bancestor|departed|deceased|soul of the|requiem'), ('psalm by need', r'\bpsalm'),
               ('Orphic, Homeric and papyri hymns', r'orphic|homeric|\bPGM\b|papyr|\bhymn'), ('Egyptian adoration', r'adoration|\bRa\b|\bRe\b|\bOsiris|\bIsis\b|\bAmen\b-?Ra|Egyptian|Book of the Dead|\bHathor|\bThoth\b'),
               ('litany of names', r'litany|names of god|divine names|\b72 names|shem ha|the names of'), ('thanks', r'thank|gratitude|praise'),
               ('confession', r'confess|repent|forgive (me|us)|contrition'), ('intercession', r'intercess|on behalf of|for (another|others|the sick|a friend)'),
               ('petition', r'petition|request|\bask (for|god)|\bbeseech|supplicat'), ('planetary day and hour', r'\b(' + '|'.join(PLANETS + WEEKDAYS) + r')\b|planetary (day|hour)')],
    'spell': [('safe travel', r'travel|journey|voyage|\broad\b(?! open)|safe passage'), ('good sleep', r'\bsleep|insomnia|nightmare|restful night'),
              ('opening the way', r'road[- ]open|open(ing|s)? the (way|road|roads|doors?)|unblock|remove (obstacles|blocks|blockages)|clear the path|crossroads'),
              ('cleansing', r'cleans|purif|uncross|banish|exorci[sz]e? (the|your) (house|home|room|space)|wash away|spiritual bath|lustration|clearing (the|a) (space|home|house)'),
              ('protection', r'protect|evil eye|\bguard|\bward\b|shield|safety|defen[cs]e'), ('steadying the mind', r'\bcalm|peace of mind|anxiet|\bnerves|\bsteady|concentrat|\bfocus|clear mind|fear'),
              ('blessing', r'\bbless|happy home|harmony in the home|peace (of|in) the home|consecrat\w* (the )?home')],
    'chant': [('vowels', r'\bvowel'), ('mantra', r'mantra|\bjapa|\bOM\b|\bAUM\b'), ('divine names', r'\bname|dhikr|zikr|remembrance|tetragrammaton|\bIAO\b|vibrat|intone')],
    'breath': [('alternate nostril', r'alternate nostril|nadi shodhana|anuloma|one nostril'), ('fourfold and rhythmic', r'four-?fold|square breath|rhythm|count of (four|4)|equal (count|parts)|\bfour counts|4-4-4|box breath'),
               ('lengthened out-breath', r'(longer|lengthen\w*|slow\w*|long) (out-?breath|exhal)|exhal\w* (twice|longer|slowly)|double the exhal'), ('breath counting', r'count(ing)? (the |your |each )?breath')],
    'posture': [('god-form', r'god-?form'), ('asana', r'asana|yoga pose|\bpose\b'), ('standing practice', r'\bstand'), ('sitting forms', r'\bsit|\bseated|chair')],
    'movement': [('circumambulation', r'circumambulat|walk (round|around) the (circle|altar|temple)'), ('walking practice', r'\bwalk'), ('tai chi', r"t'?ai ?chi"),
                 ('qigong', r'qi ?gong|chi kung|eight brocades'), ('martial solo drill', r'martial|\bkata\b|drill'), ('yoga sequence', r'sun salutation|surya|yoga sequence|sequence of (asanas|postures)|\byoga\b')],
    'energy': [('Middle Pillar', r'middle pillar'), ('circulation of light', r'circulat'), ('body of light', r'body of light|light ?body|astral body'), ('mudra', r'\bmudra'),
               ('bandha', r'\bbandha'), ('tantric', r'\btantr|kundalini'), ('Sephiroth on the body', r'sephir\w* (on|in) the body|tree of life (on|in) the body'), ('chakra', r'chakra|lotus centre')],
    'relaxation': [('yoga nidra', r'yoga nidra'), ('body scan', r'body scan|scan the body|through the body part by part'), ('progressive relaxation', r'progressive|tense and (release|relax)|relax\w* each (part|muscle)'),
                   ('dream incubation', r'incubat'), ('dream recall', r'dream recall|recall (of )?(your |the )?dreams?|remember (your |the )?dreams?|dream (journal|diary)')],
    'routine': [('evening review', r'evening review|review of the day|nightly review|examination of conscience|self-examination|retrospect|review the day'),
                ('morning set', r'morning (routine|set|programme|program|practice)'), ('midday reset', r'midday|noon'), ('bedtime set', r'bed ?time|before sleep'),
                ('weekly programme', r'\bweek'), ('lunar-month programme', r'lunar month|moon cycle|new moon to'), ('long operation', r'\b\d+ (days|months)|novena|operation')],
    'meditation': [('pathworking', r'path-?work'), ('visualisation', r'visuali[sz]|imagin'), ('concentration', r'concentrat|one[- ]point|focus on'), ('contemplation', r'contemplat|reflect on|ponder')],
}
FAMILY_RX = {k: [(f, re.compile(p, re.I)) for f, p in v] for k, v in FAMILY_RULES.items()}

PRAYER_NAME = re.compile(r'^\W*(?:\w+\W+){0,3}?(psalm|prayer|hymn|orphic hymn|homeric hymn|adoration|litany|orison|collect|grace)\b', re.I)
def prayer_by_name(name):
    return 'prayer' if PRAYER_NAME.search(name) else ''

def kind_of(name, middle, steps):
    for part in (name, middle, steps):
        if not part: continue
        for k, r in KIND_RULES:
            if r.search(part): return k
    return ''

def family_of(kind, name, middle, steps, extra=''):
    if kind not in FAMILY_RX: return 'unclear'
    for part in (name, middle, extra, steps):
        if not part: continue
        for f, r in FAMILY_RX[kind]:
            if r.search(part): return f
    return 'unclear'

# ------------------------------------------------------------------------------------------------ time, length, astrology, posture, breath
TIMES = [('morning', rx(r'\bmorning', r'on waking', r'upon waking', r'on rising', r'upon rising', r'wak(e|ing) up', r'\bdawn\b', r'sunrise', r'daybreak', r'first thing', r'before breakfast', r'rising sun', r'\bwaking formula')),
         ('midday', rx(r'\bnoon\b', r'midday', r'mid-day')),
         ('evening', rx(r'\bevening', r'sunset', r'\bdusk\b', r'twilight', r'vesper')),
         ('bedtime', rx(r'bed ?time', r'before (going to )?(sleep|bed)', r'going to (sleep|bed)', r'on retiring', r'before retiring', r'lying down to sleep', r'falling asleep', r'edge of sleep',
                        r'(fall|falls|drift|drifts) (off )?(to sleep|asleep)', r'compline', r'\bin bed\b', r'\bbefore sleep', r'immediately before sleep', r'\bat bedtime')),
         ('night', rx(r'\bmidnight', r'\bat night', r'night-?time', r'\bnightly', r'\bby night'))]

def times_of(t):
    return ','.join(k for k, r in TIMES if r.search(t))

WORDNUM = {'one': 1, 'two': 2, 'three': 3, 'four': 4, 'five': 5, 'six': 6, 'seven': 7, 'eight': 8, 'nine': 9, 'ten': 10, 'twelve': 12, 'fifteen': 15, 'twenty': 20, 'thirty': 30, 'forty': 40, 'forty-five': 45, 'sixty': 60, 'a few': 3}
def minutes_of(t):
    """Session length in whole minutes from the record's words (the first length named), or None. Only minutes, seconds and hours count;
    days and weeks are course lengths, not session lengths."""
    if not t: return None
    t = t.lower(); found = []
    for m in re.finditer(r'half an hour|half-hour|half hour', t): found.append((m.start(), 30))
    for m in re.finditer(r'quarter of an hour|quarter-hour', t): found.append((m.start(), 15))
    for m in re.finditer(r'(\d+(?:\.\d+)?)\s*(?:[-–]|to)?\s*(?:\d+(?:\.\d+)?)?\s*(?:min\b|mins\b|minutes?)', t): found.append((m.start(), max(1, round(float(m.group(1))))))
    for m in re.finditer(r'\b(' + '|'.join(sorted(WORDNUM, key=len, reverse=True)) + r')\s*(?:[-–]|to|or)?\s*(?:\w+\s*)?minutes?', t): found.append((m.start(), WORDNUM[m.group(1)]))
    for m in re.finditer(r'(\d+)\s*(?:[-–]|to)?\s*(?:\d+)?\s*seconds?', t): found.append((m.start(), max(1, -(-int(m.group(1)) // 60))))
    for m in re.finditer(r'\b(an|one|1|two|2)\s*hours?\b', t): found.append((m.start(), 60 * {'an': 1, 'one': 1, '1': 1, 'two': 2, '2': 2}[m.group(1)]))
    return min(found)[1] if found else None

TIMES_RX = re.compile(r'(?<![\d,])(\d{1,3}(?:,\d{3})+|\d{1,5})\s*(?:times|repetitions|recitations)\b', re.I)
QUOTED = re.compile(r"""(?:^|(?<=[\s(\[:]))['‘"“]([^'‘’"“”]{2,240}?)['’"”](?=[\s.,;:)\]!?]|$)""")
def _num(s): return int(s.replace(',', ''))

def count_of(it, parts):
    """The number of times the record says to say or do the item: its own count field, else the first "N times" in [parts] (the item's name
    first, then its timing, steps and purpose). "1,000 times" is 1000. None when no count above zero is given."""
    c = it.get('count')
    if isinstance(c, (int, float)) and c > 0: return int(c)
    if isinstance(c, str) and re.match(r'^\d[\d,]*$', c.strip()) and _num(c.strip()) > 0: return _num(c.strip())
    for t in parts:
        for m in TIMES_RX.finditer(t or ''):
            if _num(m.group(1)) > 0: return _num(m.group(1))
    return None

def saying_of(n, name, texts):
    """The words said each time, for the length estimate of an item said [n] times: the phrase the record quotes in the same step as that
    count (the last quotation before the count, else the first after it), else the phrase quoted in the item's name. '' when the record
    quotes none: the app then estimates from the whole text and says so."""
    if not n or n < 2: return ''
    for t in texts:
        for m in TIMES_RX.finditer(t or ''):
            if _num(m.group(1)) != n: continue
            qs = [(q.start(), q.group(1)) for q in QUOTED.finditer(t)]
            before = [q for pos, q in qs if pos < m.start()]; after = [q for pos, q in qs if pos >= m.start()]
            if before or after: return clean((before[-1] if before else after[0]))[:240]
    q = QUOTED.findall(name or '')
    return clean(q[0])[:240] if q else ''

# ------------------------------------------------------------------------------------------------ original tongues
# Letters outside the Latin alphabet, by block. A line that holds any is original-script text; it is kept whole, as the record gives it
# (with any reading the record puts beside it). The language is named by its letters: Hebrew letters may also write Aramaic.
SCRIPTS = [('Hebrew', '\u0590-\u05FF\uFB1D-\uFB4F'), ('Arabic', '\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF'), ('Coptic', '\u2C80-\u2CFF\u03E2-\u03EF'),
           ('Greek', '\u0370-\u03E1\u03F0-\u03FF\u1F00-\u1FFF'), ('Syriac', '\u0700-\u074F'), ('Devanagari', '\u0900-\u097F'), ('Ethiopic', '\u1200-\u137F'),
           ('Chinese characters', '\u4E00-\u9FFF')]
SCRIPT_RX = [(n, re.compile('[' + r + ']')) for n, r in SCRIPTS]
ANY_SCRIPT = re.compile('[' + ''.join(r for _, r in SCRIPTS) + ']')
LATIN_TONGUES = {'latin', 'french', 'german', 'italian', 'spanish', 'portuguese'}   # original tongues written in Latin letters
NO_TEXT = re.compile(r'^\(?\s*no (fixed |set )?text|own words|improvised|^free\b', re.I)

def scripts_in(t):
    return [n for n, r in SCRIPT_RX if r.search(t)]

def tongues(words, spoken, pd):
    """Split an item's spoken text by tongue, keeping only what the record holds:
      original  lines in original letters (any line of `words` with non-Latin letters; a spoken entry in Latin, French ...; kept whole)
      translit  spoken entries the record itself marks as a transliteration or romanisation
      english   spoken entries the record marks as English, or as the translation of an original
      words     the other lines of `words`, and spoken entries whose tongue the record leaves open (shown as the record gives them)
      languages the tongues of the original and transliterated lines
    A spoken entry often holds only its opening words: such a line says so. Nothing is translated or transliterated here."""
    out = dict(original=[], translit=[], english=[], words=[], languages=[])
    def lang(n):
        if n and n not in out['languages']: out['languages'].append(n)
    for w in words:
        sc = scripts_in(w)
        if sc: out['original'].append(w); [lang(n) for n in sc]
        else: out['words'].append(w)
    for x in spoken:
        if not isinstance(x, dict):
            out['words'].extend(strs(x)); continue
        text = clean(j(x.get('text'))); opening = clean(j(x.get('opening_words'))); body = text or opening
        L = clean(x.get('language')); low = L.lower(); head = (re.findall(r'[A-Za-z]+', L) or [''])[0].lower()
        if not body or NO_TEXT.search(body) or not L or head in ('any', 'none', 'not', 'own', 'unknown') or 'not specified' in low or NO_TEXT.search(low):
            if body and not NO_TEXT.search(body): out['words'].append(j(x))
            continue
        if not pd and len(body.split()) > MAXQ: continue
        slot = clean(j(x.get('slot')))
        line = (slot + (' (opening words)' if not text else '') + ': ' if slot else ('(opening words) ' if not text else '')) + body
        sc = scripts_in(body)
        if sc: out['original'].append(line); [lang(n) for n in sc]
        elif head == 'english': out['english'].append(line)
        elif re.search(r'translit|romani[sz]', low): out['translit'].append(line); lang(head.capitalize())
        elif re.search(r'translat', low): out['english'].append(line)
        elif head in LATIN_TONGUES: out['original'].append(line); lang(head.capitalize())
        else: out['words'].append(j(x))
    return out

def planets_of(t):
    found = []
    for p in PLANETS:
        r = rf'\b{p}\b' if p not in ('Sun', 'Moon') else rf'\b(?:the )?{p}\b(?!\w)'
        if re.search(r, t): found.append(p)
    for d, p in zip(WEEKDAYS, ['Sun', 'Moon', 'Mars', 'Mercury', 'Jupiter', 'Venus', 'Saturn']):
        if re.search(rf'\b(day|hour) of {p}\b', t): found.append(p)
    # "the Moon" inside a lunar-phase phrase is the phase, not a planetary attribution
    if 'Moon' in found and not re.search(r'\bMoon\b(?! (is |was )?(new|full|waxing|waning|phase|wax|wan))', re.sub(r'\b(new|full|waxing|waning|dark|crescent|gibbous) moon\b', '', t, flags=re.I)): found.remove('Moon')
    if 'Sun' in found and not re.search(r'\bSun\b', re.sub(r'\b(rising|setting|risen|set) sun\b', '', t, flags=re.I)): found.remove('Sun')
    return ','.join(dict.fromkeys(found))

def weekdays_of(t):
    return ','.join(d for d in WEEKDAYS if re.search(rf'\b{d}s?\b', t))

def signs_of(t):
    return ','.join(s for s in SIGNS if re.search(rf'\b{s}\b', t))

def elements_of(t):
    return ','.join(e for e in ('Fire', 'Water', 'Air', 'Earth') if re.search(rf'\b{e}\b', t) and not (e == 'Earth' and re.search(r'\b(the|on|to) Earth\b', t)))

def sephiroth_of(t):
    return ','.join(s for s, r in SEPHIROTH.items() if re.search(rf'\b(?:{r})\b', t))

def phase_of(t):
    out = []
    if re.search(r'\bnew moon|\bdark (of the )?moon|\bnoumenia|\bdeipnon', t, re.I): out.append('new')
    if re.search(r'\bwaxing|\bincreasing (moon|light)|\bfirst quarter|\bcrescent moon', t, re.I): out.append('waxing')
    if re.search(r'\bfull moon', t, re.I): out.append('full')
    if re.search(r'\bwaning|\bdecreasing (moon|light)|\blast quarter|\bold moon', t, re.I): out.append('waning')
    return ','.join(out)

def posture_of(t):
    out = [w for w, r in [('seated', r'\b(sit|sits|sitting|seated)\b'), ('standing', r'\b(stand|stands|standing)\b'), ('lying', r'\b(lie|lies|lying) (down|flat|on (the|your) back)|\bsupine\b|\bcorpse pose|\bsavasana'),
                          ('kneeling', r'\bkneel'), ('walking', r'\bwalk(ing)?\b'), ('god-form', r'god-?form')] if re.search(r, t, re.I)]
    m = re.search(r'\b([A-Z][a-z]+asana)\b', t)
    if m: out.append(m.group(1))
    return ', '.join(dict.fromkeys(out))

def breath_of(t):
    out = [w for w, r in [('fourfold', r'four-?fold|square breath|count of (four|4)|4-4-4'), ('rhythmic', r'rhythmic|\brhythm'), ('alternate nostril', r'alternate nostril|nadi shodhana|anuloma'),
                          ('long out-breath', r'(longer|lengthen\w*|slow\w*) (out-?breath|exhal)'), ('retention', r'retention|retain the breath|hold(ing)? (the |your )?breath|kumbhaka'),
                          ('counted', r'count(ing)? (the |your |each )?breath'), ('forceful', r'bellows|bhastrika|kapalabhati|breath of fire|forceful')] if re.search(r, t, re.I)]
    return ', '.join(out)

# ------------------------------------------------------------------------------------------------ safety (law 3)
ALWAYS = [   # (load, pattern, who should not (common caution), gentler form (the app's))
    ('breath-holding', r'retention|retain(ing)? the breath|hold(ing)? (the |your |one\'?s )?breath|kumbhaka|suspend(ed|ing)? (the )?breath|breath (is )?held',
     'not in pregnancy, or with high or low blood pressure, heart or lung disease, glaucoma, epilepsy or a history of fainting',
     'breathe evenly without holding the breath, or pause only for a comfortable moment'),
    ('inversion', r'headstand|shoulder ?stand|sirsasana|sarvangasana|inverted (pose|posture|position)|\binversion|plough pose|halasana|handstand|upside down',
     'not with neck or back injury, high blood pressure, glaucoma or other eye pressure, heart disease, or in pregnancy',
     'lie on the back with the legs raised against a wall'),
    ('forceful breathing', r'bellows|bhastrika|kapalabhati|breath of fire|hyperventilat|forceful(ly)? (breath|exhal|inhal)|rapid (breath|breathing)|holotropic',
     'not in pregnancy, with high blood pressure, heart disease, epilepsy or panic attacks, or after recent abdominal surgery; stop if dizzy',
     'breathe slowly and evenly through the nose'),
    ('fasting', r'\bfasting\b|\bfast (for|until|from|on|one|two|three|seven|forty|a day|the day|all day|that day)|\bto fast\b|\bfasted\b|abstain(ing)? from (all )?(food|meat and drink)|without (eating|food)|bread and water',
     'not with diabetes or low blood sugar, an eating disorder, in pregnancy or while nursing, or on medicines taken with food; ask a doctor first',
     'eat lightly and plainly on the day instead of fasting'),
    ('sleep loss', r'\bvigil|stay(ing)? awake|without sleep|all[- ]night|sleep depriv|keep(ing)? watch (all|through) the night|wake (at|in the) (midnight|night)|rise at midnight|forgo sleep|no sleep',
     'not before driving or work with machines, or with epilepsy, bipolar disorder or other conditions that sleep loss worsens',
     'keep your hours of sleep and do the practice before your usual bedtime'),
    ('cold', r'cold (water|bath|shower|plunge)|\bice[- ]?(water|bath)|icy water|immers\w* (yourself |oneself )?in (cold|icy|a river|the sea)|snow bath|cold exposure',
     'not with heart disease, high blood pressure or Raynaud\'s; never alone in open water',
     'wash the face and hands in cool water'),
    ('heat', r'\bsauna|sweat ?lodge|hot (bath|water bath|steam)|heat exposure|\btummo|inner heat|fire ?walk',
     'not with heart disease, low or high blood pressure, in pregnancy, or after alcohol; drink water',
     'a warm, not hot, bath for a short time'),
    ('eyes', r'(gaze|gazing|stare|staring|look(ing)?) (directly |straight )?(at|into) the (sun|solar disc)|sun-?gaz',
     'never look at the Sun\'s disc: it can damage the eyes',
     'face the Sun\'s direction with eyes closed, or look at the glow on the horizon, never at the disc'),
]
LOADS = [
    ('knees', r'\bkneel|\blotus\b|padmasana|\bsquat|cross-legged|vajrasana|on (your|the|one\'?s) knees|prostrat', 'not with a knee injury; stop at pain', 'sit on a chair instead'),
    ('spine', r'back ?bend|backward arch|arch(ing)? (the |your )?back|twist(ing)? (the )?(spine|torso|trunk|body)|prostrat|forward bend|bend(ing)? (forward|backward|over)|\bcobra\b|bow pose|wheel pose|bridge pose|\blift(ing)? (heavy|weights)',
     'not with a back injury or disc trouble; stop at pain', 'make the movement smaller, or do it seated'),
    ('neck', r'neck roll|head (roll|circl)|chin lock|jalandhara|roll(ing)? the head|tilt(ing)? the head back', 'not with a neck injury', 'keep the head level and turn it slowly and only a little'),
    ('balance', r'one leg|one foot|on tiptoe|tree pose|\bbalance on|\bspin(ning)?\b|\bwhirl', 'take care if prone to dizziness or falls', 'stand with both feet down and a hand on a chair or wall'),
]
ALWAYS_RX = [(n, re.compile(p, re.I), w, g) for n, p, w, g in ALWAYS]
LOADS_RX = [(n, re.compile(p, re.I), w, g) for n, p, w, g in LOADS]
PHYSICAL = {'breath', 'posture', 'movement', 'energy', 'relaxation'}

def safety(kind, text, record_notes, substitute, withheld):
    loads = [(n, w, g) for n, r, w, g in ALWAYS_RX if r.search(text)]
    always = bool(loads)
    loads += [(n, w, g) for n, r, w, g in LOADS_RX if r.search(text)]
    if not (kind in PHYSICAL or loads or withheld or record_notes): return {}
    level = 'demanding' if always or withheld else ('moderate' if loads or kind == 'movement' else 'gentle')
    if kind not in PHYSICAL and not loads and not withheld: level = ''
    who = '; '.join(f'{n}: {w}' for n, w, _ in loads)
    gentler = '; '.join(f'{n}: {g}' for n, _, g in loads)
    if withheld: gentler = ('From the record: ' + substitute) if substitute else 'Harmless substitute (the app\'s): leave out the injuring step; a symbolic act such as red ink or a red thread may stand for it'
    elif substitute: gentler = ('From the record: ' + substitute + ('; ' if gentler else '')) + (('Gentler form (the app\'s): ' + gentler) if gentler else '')
    elif gentler: gentler = 'Gentler form (the app\'s): ' + gentler
    return {'level': level, 'loads': ', '.join(n for n, _, _ in loads), 'not_for': ('Common caution: ' + who) if who else '', 'gentler': gentler,
            'notes': ('From the record: ' + record_notes) if record_notes else ''}

# ------------------------------------------------------------------------------------------------ one item
SKIP_RIT_CATS = {'evocation', 'divination', 'consecration', 'talisman', 'making', 'scrying', 'dismissal', 'exorcism', 'sigil', 'spirit', 'gathering', 'invisibility',
                 'alchemy', 'sīmiyāʾ', 'paredros', 'servitor', 'initiation', 'ordeal', 'preparation', 'amulet', 'talisman consecration', 'information', 'letter work', 'love'}
DEFAULT_KIND_BY_RIT_CAT = {'devotion': 'prayer', 'protection': 'spell', 'purification': 'spell', 'banishing': 'spell'}
DEFAULT_KIND_BY_PRACTICE = {'meditation': 'meditation', 'visualisation': 'meditation', 'energy': 'energy', 'breath': 'breath', 'devotion': 'prayer', 'prayer': 'prayer',
                            'reflection/self-study': 'routine', 'discipline': 'routine', 'sex magic (adult, consenting)': 'energy', 'aethyre pathworking - psychological hazard': 'meditation'}
NOT_DAILY_PRACTICE_TYPES = re.compile(r'study|talisman|evocation|divination|spell|astrolog|call|object charging|ritual', re.I)

PD_MARK = re.compile(r'\bverbatim pd\b|\bpublic[- ]domain\b', re.I)
NOT_PD = re.compile(r'\bnot (?:in the )?public[- ]domain\b|\bnot pd\b', re.I)
MIXED = re.compile(r"copyright|\(c\)|©|modern|restated|adapt|author's own|editor|own words|via source", re.I)
def marked_pd(v):
    """Whether a status field of one item says its text is public domain ("verbatim PD (Golden Dawn ...)", "Arabic source text public domain,
    romanised as printed"): the reader's own ruling on that item, in a record whose book is otherwise in copyright. A status that also names
    an in-copyright part (a modern translation, the editor's prose, a restatement) does not count, unless it says that part was not
    transcribed: the text may then mix the two, and the 15-word rule stays."""
    v = clean(j(v))
    if not v or not PD_MARK.search(v) or NOT_PD.search(v): return False
    v = re.sub(r'[^;]*(?:copyright|\(c\)|©)[^;]*\bnot transcribed\b', '', v, flags=re.I)
    return not MIXED.search(v)

def paras(v):
    """A text field as paragraphs (blank-line breaks), or one paragraph."""
    out = []
    for x in strs(v): out.extend(p for p in (clean(y) for y in re.split(r'\n\s*\n', x)) if p)
    return out

def classify(sec, it, pd=False):
    """One record item -> ('row', fields) | ('out', reason) | ('skip', reason). Pure: no I/O, so the rules can be tested on invented items."""
    name = clean(it.get('name') or it.get('title') or it.get('slot') or (f"Psalm {it['psalm']}" if it.get('psalm') else '') or it.get('purpose'))
    if not name: return ('skip', 'no name')
    cat = clean(it.get('category')); scat = clean(it.get('purpose_category') or it.get('chapter')); ptype = clean(it.get('type'))
    purpose = clean(j(it.get('purpose')) or j(it.get('use')) or j(it.get('summary')))
    if sec == 'spells': steps = strs(it.get('steps')) or strs(it.get('summary'))
    else: steps = strs(it.get('steps')) or strs(it.get('procedure')) or strs(it.get('method'))
    if not steps and pd and not strs(it.get('words')):   # a meditation recorded in its own parts (prayer, preludes, points, colloquy) and not as steps
        def _texts(v):
            if isinstance(v, str): return [v]
            if isinstance(v, dict): return _texts(v.get('text'))
            if isinstance(v, list): return [s for x in v for s in _texts(x)]
            return []
        steps = [clean(re.sub(r'_', '', s)) for k in ('intro', 'preparatory_prayer', 'composition_of_place', 'preludes', 'points', 'colloquy') for s in _texts(it.get(k)) if clean(s)]
    if not steps and pd and isinstance(it.get('source_text'), str) and it['source_text'].strip() and not strs(it.get('words')): steps = [clean(x) for x in re.split(r'\n\s*\n', it['source_text']) if clean(x)]   # a public-domain entry whose whole content is the quoted text
    if sec == 'prayers_hymns': steps = strs(it.get('text'))
    # an item the reader marked public domain (an older text quoted whole in a book in copyright): its text, and separately its words
    item_pd = pd or marked_pd(it.get('status')); words_pd = item_pd or marked_pd(it.get('words_status'))
    if sec == 'prayers': steps = strs(it.get('content')) or (paras(it.get('text')) if item_pd else [])
    if not steps and sec == 'divine_name_practices': steps = strs(it.get('conditions'))   # how the name is used: with what, where, how often
    if not steps and sec == 'practices': steps = strs(it.get('description'))
    if sec == 'hymns': steps = [clean(v.get('text')) for v in it.get('verses') or [] if isinstance(v, dict) and v.get('text')]; name = clean(it.get('chapter_title') or name) + (f" ({it['sign']})" if it.get('sign') else '')
    if sec == 'psalm_uses' and not steps: steps = strs(it.get('procedure'))
    if sec == 'verse_uses': steps = ['Verses: ' + clean(it.get('verses'))] if it.get('verses') else []
    spoken = it.get('spoken') if isinstance(it.get('spoken'), list) else strs(it.get('spoken'))
    words = strs(it.get('words')) + [j(x) for x in spoken]   # all spoken text, for the checks below; split by tongue after them
    timing = ' '.join(clean(j(it.get(k))) for k in ('timing', 'time', 'duration', 'conditions', 'when'))
    materials = j(it.get('materials'))
    cautions = '; '.join(strs(it.get('cautions')) + strs(it.get('caution')) + [h for h in strs(it.get('hazard')) if not h.startswith('auto:')])
    substitute = clean(j(it.get('substitute')))
    rec_withheld = clean(j(it.get('withheld')))
    trad = clean(it.get('tradition'))
    alltext = ' '.join([name, purpose, cat, scat, ptype, timing, ' '.join(steps), ' '.join(words), materials])

    # 1. flagged (shown in full with cautions, never offered): flagged by the record, or harmful and coercive by its own words; and the
    # builder's limit: a method the record withheld because it poisons, drugs or injures a person or an animal
    reasons = []
    if ethics_out(it):
        ef = clean(it.get('ethics_flag')).split(':')[0].strip()
        reasons.append('the record marks it baneful or coercive' + ('' if ef.lower() in ('baneful/coercive', 'baneful', 'coercive', 'true', 'yes') else ' (its flag: ' + ef[:80] + ')'))
    rec_harm = bool(rec_withheld and rec_withheld.lower() not in ('none', 'no') and (ANIMAL.search(rec_withheld) or re.search(r'poison|for a person|another|baneful', rec_withheld, re.I)))
    h = is_harmful(' '.join([name, purpose, ' '.join(words)]), ' '.join(steps + [timing]), cat, scat)
    if h and not reasons:
        reasons.append('its own words aim at harming or compelling a person: ' + h.split(': ', 1)[-1][:60] if h.startswith('words') else 'the record files it as ' + h.split(': ', 1)[-1][:60])
    if rec_harm: reasons.append('its method harms a person or an animal; the record withholds that method')
    flagged = bool(reasons)
    offer = not flagged and it.get('offer_as_practice') is not False

    # 2. is it a daily practice at all, and of which kind
    middle = ' '.join([purpose, ptype, cat])
    stext = ' '.join(steps)
    kind = ''
    if sec == 'spells' and re.search(r'Death Spells|Gamblers|Courtcase|Fertility|Pregnancy|Animal Spells|Weather|Theft|Invisibility', scat):
        if not flagged: return ('skip', 'spell chapter ' + scat.split(':')[0])
        kind = 'spell'
    elif sec == 'rituals' and cat.lower() in SKIP_RIT_CATS:
        if not flagged: return ('skip', 'ritual category ' + cat)
        kind = 'working'
    if kind: pass
    elif sec == 'rituals':
        kind = prayer_by_name(name) or kind_of(name, '', '') or DEFAULT_KIND_BY_RIT_CAT.get(cat.lower(), '') or kind_of('', middle, '')
        if not kind: kind = kind_of('', '', stext) if cat.lower() in ('devotion', 'theurgy', 'method', 'practice', 'mantra', 'energy', 'dream', 'gnosis', 'trance', 'observance', 'retreat') else ''
        if not kind:   # the record's own word for the item: readers of affirmation books file each formula as a ritual with kind 'affirmation', 'denial', 'spoken word'
            rk = clean(it.get('kind')).lower()
            if re.search(r'affirm|\bdenial', rk) or (re.search(r'spoken word|statement|treatment', rk) and 'read, not directed' not in rk and re.search(r'new thought', trad, re.I) and words): kind = 'affirmation'
        if not kind:
            if not flagged: return ('skip', 'ritual not of a daily-practice kind')
            kind = 'working'
    elif sec == 'practices':
        kind = prayer_by_name(name) or kind_of(name, '', '') or DEFAULT_KIND_BY_PRACTICE.get(ptype.lower(), '') or kind_of('', middle, '')
        if not kind and NOT_DAILY_PRACTICE_TYPES.search(ptype):
            if not flagged: return ('skip', 'practice type ' + ptype)
            kind = 'working'
        kind = kind or kind_of('', '', stext) or 'unclear'
    elif sec == 'spells':
        kind = 'spell'
    elif sec in ('prayers_hymns', 'prayers', 'hymns'):
        kind = 'prayer'
    elif sec == 'divine_name_practices':
        kind = 'chant'
    elif sec in ('psalm_uses', 'verse_uses'):
        if re.search(r'\bwrit|parchment|amulet|hang|engrav|\bink\b|carry', stext, re.I) and not re.search(r'recit|say|read|pray|chant|\btimes\b', stext, re.I):
            if not flagged: return ('skip', 'written use (amulet), not spoken')
            kind = 'working'
        else: kind = 'prayer'
    else:
        return ('skip', 'section ' + sec)

    # 3. family
    if kind == 'spell':
        fam = family_of('spell', name, ' '.join([purpose, scat, cat]), stext)
        if fam == 'unclear':
            if sec == 'spells' and not flagged: return ('skip', 'spell outside the daily-use families')
            fam = {'protection': 'protection', 'purification': 'cleansing', 'banishing': 'cleansing'}.get(cat.lower(), 'unclear')
    elif kind == 'chant' and sec == 'divine_name_practices':
        fam = 'divine names'
    elif kind == 'working':
        fam = 'unclear'
    elif kind == 'prayer' and sec == 'psalm_uses':
        fam = 'psalm by need'
    elif kind == 'prayer' and sec == 'hymns':
        fam = family_of('prayer', name + ' ' + clean(it.get('invocation_heading')), purpose, '')
    elif kind == 'routine':
        fam = family_of(kind, name, middle + ' ' + timing, '')
    else:
        fam = family_of(kind, name, middle + ' ' + timing, stext, ' '.join(words))
    if kind == 'unclear': fam = 'unclear'

    # 4. flags
    flags = []
    adult_text = ' '.join([name, purpose, cat, ptype, timing, stext, ' '.join(words), materials])   # not the book's chapter title ("... Seduction, and Sex")
    adult = bool(ADULT.search(ABSTAIN.sub(' ', adult_text))) or 'sex magic' in ptype.lower()
    if adult: flags.append('adult')
    def hurts(t): return bool(INJURY.search(t)) or bool(TOXIC.search(t) and INGEST.search(t))
    aim_hurts = hurts(' '.join([name, purpose]))
    bad_steps = [x for x in steps if hurts(x)]
    rec_says = bool(rec_withheld and rec_withheld.lower() not in ('none', 'no') and re.search(r'blood|cut|burn|wound|injur|pierc|physical-harm|toxic|poison', rec_withheld, re.I))
    if rec_says and re.search(r'ointment', rec_withheld, re.I) and not re.search(r'ointment|salve|unguent', alltext, re.I): rec_says = False   # a record-wide note about a withheld ointment recipe must not empty items that have no ointment in them
    other_steps = [x for x in steps if PHYS_HARM_OTHER.search(x)] if flagged else []   # the builder's limit, in flagged rows only
    if flagged and COVERT_DOSE.search(' '.join([name, purpose])): rec_harm = True; other_steps = []   # the aim itself is to dose a person
    bad_steps = bad_steps + [x for x in other_steps if x not in bad_steps]
    injures = aim_hurts or bool(bad_steps) or rec_says or hurts(' '.join(words + [materials])) or rec_harm
    if injures: flags.append('withheld')

    # 5. text, rights
    qtext = alltext if not words_pd else ' '.join([name, purpose, cat, scat, ptype, timing, ' '.join(steps), materials])
    if not item_pd and long_quote(qtext): return ('drop', 'quotation over 15 words in an in-copyright book')
    tg = tongues(strs(it.get('words')), spoken, words_pd)
    words = tg['words']
    if not words_pd:
        words = [w for w in words if len(w.split()) <= MAXQ]
        for k in ('original', 'translit', 'english'): tg[k] = [w for w in tg[k] if len(w.split()) <= MAXQ]
    if injures:
        # the injuring method is withheld: the whole method when the aim itself injures or the harm is not in a step of its own (the record's
        # withheld note, a toxic material), else only the steps that injure
        if aim_hurts or not bad_steps or rec_harm: steps = []; words = []; tg.update(original=[], translit=[], english=[], languages=[])
        else:
            steps = [x for x in steps if x not in bad_steps]; words = [w for w in words if not hurts(w)]
            for k in ('original', 'translit', 'english'): tg[k] = [w for w in tg[k] if not hurts(w)]
        materials = ''
    elif materials and sec == 'spells':
        steps = ['Materials: ' + clean(materials)] + steps

    tod_text = ' '.join([name, purpose, timing]) + ' ' + ' '.join(steps)
    tod = times_of(tod_text)
    length = minutes_of(clean(j(it.get('duration')))) or minutes_of(timing) or minutes_of(stext)
    astro_text = ' '.join([name, purpose, timing, clean(it.get('planet')), clean(it.get('sign')), clean(it.get('deity'))])
    sf = safety(kind, alltext, cautions, substitute, injures)
    n_times = count_of(it, [name, timing, stext, purpose])
    return ('row', dict(
        kind=kind, family=fam, title=name[:240], purpose=purpose[:1200], steps=[clean(s) for s in steps if clean(s)], words=words,
        time_of_day=tod, length_min=length, length_note=clean(j(it.get('duration')) or j(it.get('timing')))[:200], count=n_times, saying=saying_of(n_times, name, steps + [timing, purpose]),
        original=tg['original'], translit=tg['translit'], english=tg['english'], languages=','.join(tg['languages']) if (tg['original'] or tg['translit']) else '',
        posture=posture_of(alltext), breath=breath_of(alltext), planet=planets_of(astro_text), weekday=weekdays_of(astro_text), element=elements_of(astro_text),
        sign=clean(it.get('sign')) if sec == 'hymns' else signs_of(astro_text), sephirah=sephiroth_of(astro_text), lunar_phase=phase_of(' '.join([name, purpose, timing])),
        tradition=trad[:160], flags=','.join(flags), safety_level=sf.get('level', ''), safety_loads=sf.get('loads', ''), safety_not_for=sf.get('not_for', ''),
        safety_gentler=sf.get('gentler', ''), safety_notes=sf.get('notes', ''),
        withheld_note=('' if not injures else ('Method withheld' + (' by the record: ' + rec_withheld[:600] if rec_withheld and rec_withheld.lower() not in ('none', 'no') else ': it poisons, drugs or injures a person or an animal.')) if rec_harm
                       else ('A step that kills or injures an animal, or poisons, drugs or injures a person, is withheld; the rest is shown.' if other_steps and steps else
                             'Method withheld: it cuts, burns, poisons or otherwise injures the body.' if not steps else 'A step that cuts, burns, poisons or otherwise injures the body is withheld; the rest is shown.')),
        flagged=1 if flagged else 0, flag_reason='; '.join(reasons)[:400], offer=1 if offer else 0, pd_item=bool(item_pd and not pd), pd_words=bool(words_pd and not item_pd),
        empty=not injures and not flagged and not [s for s in steps if clean(s)] and not (words or tg['original'] or tg['translit'] or tg['english'])))

# ------------------------------------------------------------------------------------------------ records
SECTIONS = ('practices', 'rituals', 'spells', 'prayers_hymns', 'prayers', 'hymns', 'divine_name_practices', 'psalm_uses', 'verse_uses')

def read_json(f):
    with open(f, encoding='utf-8') as h: return json.load(h)

def load_records(rdir):
    """One copy of each record: the .v3 file when it is complete (it supersedes the first pass); .part files are pieces of a .v3 and are skipped."""
    out = []
    for f in sorted(glob.glob(os.path.join(rdir, '*.json'))):
        if '.v3.' in f or '.part' in f or f.endswith('.tmp'): continue
        v3 = f[:-5] + '.v3.json'
        if os.path.exists(v3):
            try:
                if read_json(v3).get('status') == 'complete': f = v3
            except Exception: pass
        try: d = read_json(f)
        except Exception: continue
        if isinstance(d, dict) and d.get('archive_id'): out.append(d)
    return out

def work_of(d):
    full = str(d.get('title') or d['archive_id'])
    t = re.split(r'[:(]', full)[0].strip().lower()
    a = d.get('author'); a = (a[0] if isinstance(a, list) and a else a) or ''
    return t + ' / ' + (str(a).split()[0].strip(',;').lower() if str(a).split() else '')

def stable_id(aid, title, page, steps):
    return 'DP-' + hashlib.sha1('|'.join([aid, title.lower(), page, ' '.join(steps)[:200].lower()]).encode()).hexdigest()[:12]

# ------------------------------------------------------------------------------------------------ the app's translations (owner, 15 Dec 2026)
# tools/data/practice_translations.json holds the app's own English and transliteration for items whose original-tongue text the book leaves
# untranslated. The row id hangs on the steps' wording, so entries are keyed by the record and the original text itself: a rebuild that keeps
# the text keeps the translation, and a changed text drops it (it is never shown against words it was not made for).
# The book's own english / translit columns are never touched; the app's go in english_app, translit_app, app_basis, app_note.
TRANSLATIONS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'data', 'practice_translations.json')

def app_key(aid, original):
    return aid + ':' + hashlib.sha1('\n'.join(original).encode('utf-8')).hexdigest()[:12]

def load_translations(path=TRANSLATIONS):
    if not path or not os.path.exists(path): return {}
    return {k: v for k, v in read_json(path).items() if not k.startswith('_') and isinstance(v, dict)}

def apply_translation(r, tr):
    """Fill the app's columns of row [r] from [tr] (key -> entry). Only rows with original text and no English from the book take one; an
    entry whose english is null still gives its note (names only, or why it was not translated)."""
    r.update(english_app='', translit_app='', app_basis='', app_note='')
    if not r.get('original') or r.get('english'): return False
    e = tr.get(app_key(r['archive_id'], r['original']))
    if not e: return False
    if e.get('confidence') not in ('high', 'medium', None) or (e.get('english') and e.get('confidence') is None): return False   # no "low" entries
    r.update(english_app=clean_lines(e.get('english')), translit_app=clean_lines(e.get('translit')), app_basis=clean(e.get('basis')) if e.get('english') else '',
             app_note=clean(e.get('note')))
    return bool(r['english_app'])

def clean_lines(v):
    return '\n'.join(clean(x) for x in str(v or '').split('\n') if clean(x))

COLS = ['id', 'kind', 'family', 'source_kind', 'title', 'purpose', 'steps', 'words', 'time_of_day', 'length_min', 'length_note', 'count', 'saying', 'posture', 'breath',
        'planet', 'weekday', 'element', 'sign', 'sephirah', 'lunar_phase', 'archive_id', 'work', 'book_title', 'author', 'page', 'page_basis', 'page_as_recorded', 'rights',
        'tradition', 'section', 'flags', 'safety_level', 'safety_loads', 'safety_not_for', 'safety_gentler', 'safety_notes', 'withheld_note', 'original', 'translit', 'english', 'languages',
        'english_app', 'translit_app', 'app_basis', 'app_note', 'flagged', 'flag_reason', 'offer']

def build(rdir, core, excluded, quiet=False, translations=TRANSLATIONS):
    tr = load_translations(translations) if isinstance(translations, (str, type(None))) else translations
    rows = []; stats = collections.Counter(); seen = set(); seen_flagged = set(); left_out = collections.Counter(); skipped = collections.Counter()   # left_out: flagged rows, by reason
    for d in load_records(rdir):
        aid = d['archive_id']
        if aid in excluded: continue
        title = str(d.get('title') or aid); author = d.get('author') or ''
        author = '; '.join(author) if isinstance(author, list) else str(author)
        pd = bool(d.get('public_domain')); work = work_of(d)
        for sec in SECTIONS:
            items = d.get(sec)
            if not isinstance(items, list): continue
            for it in items:
                if not isinstance(it, dict): continue
                res, val = classify(sec, it, pd)
                if res == 'skip': skipped[val] += 1; continue
                if res == 'drop': stats['dropped: ' + val] += 1; continue
                raw = clean(it.get('page') or it.get('pages') or it.get('pdf_page'))
                page = single_page(raw)
                if not page: stats['dropped: no page'] += 1; continue
                r = val
                if r.pop('empty', False): stats['left out: the record holds no steps and no words for it'] += 1; continue
                pd_item = r.pop('pd_item', False); pd_words = r.pop('pd_words', False)
                if re.search(r"my system|strength and how to obtain|physical training|muscle control|jiu-?jitsu|boxing", title, re.I):   # a whole book of bodily exercise
                    if r.get('kind') in ('unclear', 'working'): r['kind'] = 'movement'
                    if r.get('family') in ('unclear', '', None): r['family'] = 'bodyweight exercise and physical culture'
                if re.search(r"gheranda|hatha ?yoga|pradipika|siva samhita", title, re.I):
                    if r.get('family') in ('unclear', '', None): r['family'] = 'hatha yoga'
                if re.search(r'kung-?fu|tauist|taoist gymnast|qi ?gong|tai chi|eight brocade', title, re.I):   # a whole book of Chinese exercise: file it where it can be found
                    if r.get('kind') in ('unclear', 'working'): r['kind'] = 'movement'
                    if r.get('family') in ('unclear', '', None): r['family'] = 'qigong and kung fu'
                sig = (work, r['title'].lower(), page, r['kind'])
                sig2 = (work, r['title'].lower(), page, json.dumps(r.get('steps'), sort_keys=True, default=str), json.dumps(r.get('words'), sort_keys=True, default=str))   # the same working filed in two sections of one record, under two kinds
                # flagged rows keep a seen-set of their own, so that a flagged copy never displaces an unflagged row (whose id must not change)
                sn = seen_flagged if r['flagged'] else seen
                if sig in sn or sig2 in sn or (r['flagged'] and (sig in seen or sig2 in seen)): stats['duplicate copy'] += 1; continue
                sn.add(sig); sn.add(sig2)
                if r['flagged']: left_out[r['flag_reason'].split(':')[0].split(' (')[0]] += 1
                r.update(id=stable_id(aid, r['title'], page, r['steps']), source_kind='from a book', archive_id=aid, work=work, book_title=title[:240], author=author[:160], page=txt_lines(raw) or page,
                         page_basis=page_basis(d, raw), page_as_recorded=raw[:120], rights='public domain' if pd else 'quoted public domain' if pd_item else 'paraphrase; words public domain' if pd_words else 'paraphrase', section=sec)
                rows.append(r)
    ids = collections.Counter(r['id'] for r in rows if not r['flagged'])   # unflagged ids exactly as before flagged rows were kept
    for r in rows:
        if not r['flagged'] and ids[r['id']] > 1: r['id'] = r['id'] + '-' + hashlib.sha1((r['section'] + r['purpose']).encode()).hexdigest()[:4]
    taken = set(r['id'] for r in rows if not r['flagged'])
    for r in rows:
        if not r['flagged']: continue
        base = r['id']; n = 0
        while r['id'] in taken:
            n += 1; r['id'] = base + '-' + hashlib.sha1((r['section'] + r['purpose'] + str(n)).encode()).hexdigest()[:4]
        taken.add(r['id'])
    for r in rows:
        if apply_translation(r, tr): stats['translated for the app'] += 1
        elif r['app_note']: stats['app note only (names, or not translated)'] += 1
    db = sqlite3.connect(core)
    db.execute('DROP TABLE IF EXISTS daily_practice')
    db.execute('''CREATE TABLE daily_practice(id TEXT PRIMARY KEY, kind TEXT NOT NULL, family TEXT NOT NULL, source_kind TEXT NOT NULL, title TEXT NOT NULL, purpose TEXT,
        steps TEXT, words TEXT, time_of_day TEXT, length_min INT, length_note TEXT, count INT, saying TEXT, posture TEXT, breath TEXT, planet TEXT, weekday TEXT, element TEXT, sign TEXT,
        sephirah TEXT, lunar_phase TEXT, archive_id TEXT, work TEXT, book_title TEXT, author TEXT, page TEXT NOT NULL, page_basis TEXT, page_as_recorded TEXT, rights TEXT,
        tradition TEXT, section TEXT, flags TEXT, safety_level TEXT, safety_loads TEXT, safety_not_for TEXT, safety_gentler TEXT, safety_notes TEXT, withheld_note TEXT,
        original TEXT, translit TEXT, english TEXT, languages TEXT, english_app TEXT, translit_app TEXT, app_basis TEXT, app_note TEXT,
        flagged INT NOT NULL DEFAULT 0, flag_reason TEXT, offer INT NOT NULL DEFAULT 1)''')
    def val(r, c):
        v = r.get(c)
        if c in ('steps', 'words', 'original', 'translit', 'english'): return json.dumps(v or [], ensure_ascii=False)
        return v if v is not None else ('' if c not in ('length_min', 'count') else None)
    db.executemany(f'INSERT INTO daily_practice VALUES ({",".join("?" * len(COLS))})', [tuple(val(r, c) for c in COLS) for r in rows])
    db.execute('CREATE INDEX ix_daily_practice_kind ON daily_practice(kind, family)')
    db.commit(); db.close()
    if not quiet: report(rows, stats, left_out, skipped)
    return rows, stats, left_out, skipped

def report(rows, stats, left_out, skipped):
    print('daily_practice rows', len(rows))
    for k, n in collections.Counter(r['kind'] for r in rows).most_common(): print('  kind', k, n)
    for k, n in sorted(collections.Counter((r['kind'], r['family']) for r in rows).items()): print('  family', k[0], '/', k[1], n)
    print('  family unclear', sum(1 for r in rows if r['family'] == 'unclear'))
    print('  flag adult', sum(1 for r in rows if 'adult' in r['flags'])); print('  flag withheld', sum(1 for r in rows if 'withheld' in r['flags']))
    print('  with safety level', sum(1 for r in rows if r['safety_level'])); print('  demanding', sum(1 for r in rows if r['safety_level'] == 'demanding'))
    print('  with time of day', sum(1 for r in rows if r['time_of_day'])); print('  with length', sum(1 for r in rows if r['length_min']))
    print('  with planet', sum(1 for r in rows if r['planet'] or r['weekday'])); print('  with lunar phase', sum(1 for r in rows if r['lunar_phase']))
    tl = collections.Counter(l for r in rows for l in (r['languages'].split(',') if r['languages'] else []))
    print('  with original tongue', sum(1 for r in rows if r['original']), 'with transliteration', sum(1 for r in rows if r['translit']), 'with English from the book', sum(1 for r in rows if r['english']))
    for k, n in tl.most_common(): print('    tongue', k, n)
    print('  with a count', sum(1 for r in rows if r['count']), 'with the saying quoted', sum(1 for r in rows if r['saying']))
    print('  flagged (harm, binding, compelling: shown in full with cautions, never offered)', sum(1 for r in rows if r['flagged']))
    for k, n in collections.Counter(r['flag_reason'].split(':')[0].split(' (')[0] for r in rows if r['flagged']).most_common(): print('    flagged', k, n)
    print('  flagged with the method withheld (builder\'s limit)', sum(1 for r in rows if r['flagged'] and 'withheld' in r['flags']))
    print('  not offered as practice (offer = 0)', sum(1 for r in rows if not r['offer']), 'of them unflagged', sum(1 for r in rows if not r['offer'] and not r['flagged']))
    for k, n in stats.most_common(): print('  ', k, n)
    for k, n in skipped.most_common(12): print('   not daily practice:', k, n)
    for k, n in collections.Counter(r['book_title'][:70] for r in rows).most_common(10): print('  book', n, k)

if __name__ == '__main__':
    rdir, core = sys.argv[1], sys.argv[2]
    exf = sys.argv[3] if len(sys.argv) > 3 else os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(rdir.rstrip('/')))), 'excluded.json')
    excl = set(k for k in (read_json(exf) if os.path.exists(exf) else {}) if not k.startswith('_'))
    build(rdir, core, excl)
