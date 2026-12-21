"""The one rule for workings meant to harm, bind, coerce or compel a person (owner ruling 16 Dec 2026: such workings are kept in full, shown
with a plain warning, only behind the "Show flagged workings" switch, and never suggested). Shared by every generator that marks rows
flagged: gen_daily_practice.py (daily_practice), gen_psalm_uses.py and gen_source_pairs.py (through it), and gen_flags.py (the ritual table,
the Formularium spells, the mined notes; audit D-02 / D-03, 21 Dec 2026). Pure: no I/O.
"""
import re


def clean(t):
    return re.sub(r'\s+', ' ', str(t or '')).strip()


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
                       r"|\b(?:curse|hex|jinx)[- ]?(?:break\w*|remov\w*|revers\w*|lift\w*|clear\w*|kill\w*)|\b(?:no|none|nothing|not|never|without|cannot|can't|nor|neither)\b\W+(?:\w+\W+){0,4}?(?:harm|hurt|injure)\w*", re.I)
HARM_CATS = {'curse', 'binding', 'love/binding', 'compulsion', 'imprisonment', 'baneful', 'necromancy', 'sacrifice'}
HARM_SPELL_CATS = re.compile(r'baneful|coercive|Domination', re.I)

ANIMAL = re.compile(r"\banimal\b|\bbird\b|rooster|\bcock\b|hen\b|\bcat\b|\bdog\b|\bgoat|\blamb\b|\bdove\b|\bkid\b|frog|toad|\bkill|slaught|sacrific|behead|human remains|corpse|skull", re.I)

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


def harm_reasons(it, name, purpose, words, steps, timing='', cat='', scat='', rec_withheld=''):
    """Why record item [it] is a flagged working, in plain words (a list; empty when it is not), and whether the record withheld its method
    because it harms a person or an animal. [words] and [steps] are lists of strings. The reasons, in order: the record's own ethics_flag;
    else its own words or its filed category (is_harmful); and the builder's limit (a withheld method that harms a person or an animal)."""
    reasons = []
    if ethics_out(it):
        ef = clean(it.get('ethics_flag')).split(':')[0].strip()
        reasons.append('the record marks it baneful or coercive' + ('' if ef.lower() in ('baneful/coercive', 'baneful', 'coercive', 'true', 'yes') else ' (its flag: ' + ef[:80] + ')'))
    rec_harm = bool(rec_withheld and rec_withheld.lower() not in ('none', 'no') and (ANIMAL.search(rec_withheld) or re.search(r'poison|for a person|another|baneful', rec_withheld, re.I)))
    h = is_harmful(' '.join([name, purpose, ' '.join(words)]), ' '.join(list(steps) + [timing]), cat, scat)
    if h and not reasons:
        reasons.append('its own words aim at harming or compelling a person: ' + h.split(': ', 1)[-1][:60] if h.startswith('words') else 'the record files it as ' + h.split(': ', 1)[-1][:60])
    if rec_harm: reasons.append('its method harms a person or an animal; the record withholds that method')
    return reasons, rec_harm
