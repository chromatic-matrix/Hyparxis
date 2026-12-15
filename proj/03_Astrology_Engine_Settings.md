# Astrology Engine: Settings and Technique Spec
*Decided 21 Nov 2026. Applies to the Magus app, the chart reconciliation (P01) and all elections and talisman timing. Birth data is deliberately not stored here.*

## 1. Your chosen defaults
| Setting | Default | Also computed for comparison |
|---|---|---|
| Zodiac | **Tropical** | **Golden Dawn sidereal (Regulus = 0° Leo)**; Fagan-Bradley sidereal (reference only) |
| Houses | **Regiomontanus** | **Whole Sign, Placidus, Topocentric**; also Alcabitius, Porphyry, Campanus, Koch, Equal |
| Lilith | **True (osculating) apogee** | Mean Lilith, shown and labelled "reference" |
| Node | True node (my default; tell me if you want mean) | Mean node |
| Lots | Sect-reversed (day/night formulas) | — |

## 2. Why the Golden Dawn sidereal is "the ceremonial magician's sidereal"
- **The rule itself.** In the Tarot papers, Mathers starts the zodiac from **Regulus (Cor Leonis), taken as 0° Leo**, so the signs and constellations coincide.
  - *VERIFIED FROM UPLOADED SOURCE:* Regardie, *The Golden Dawn*, 7th ed. (ARCHIVE-BOOK-GDQ-0417, p. 983).
  - Same text: *The Complete Golden Dawn System of Magic* (ARCHIVE-BOOK-GDQ-0032, p. 932).
  - Francis King's account of Mathers' later Theoricus Adeptus Minor paper, with Mathers' own yearly correction table for 1800–1911: GDQ-0032, p. 157–158.
- **It's an inner-order teaching, not the whole GD.** The outer GD (Portal grade knowledge lectures) taught ordinary tropical astrology (King, GDQ-0032 p. 157). The sidereal Regulus system belongs to the inner-order Tarot and astrology papers.
- **Regardie himself was sceptical.** He said his own Ascendant didn't fit the shifted sign (GDQ-0032 p. 157). Cicero, *Self-Initiation into the Golden Dawn Tradition* (GDQ-0354 p. 1118), argues that much GD esoteric astrology is sidereal. *Label: credible but disputed interpretation within the tradition.*
- **Practical consequence for the Shem angels.** Skinner notes that the 72 angels' degrees can start at 0° Aries (French authorities) or **0° Leo (GD)**, and that Mathers began them at Leo to match the decans (*Complete Magician's Tables*, ARCHIVE-BOOK-REF-0004, p. 303). The engine must support both starting points.
- **Check of the computation.** Ayanamsa = Regulus's tropical longitude − 120°, computed from the star for each date.
  - It reproduces Mathers' table within ~1′ for 1800 (27°03′ vs 27°04′), 1827 (27°26′ vs 27°27′) and 1855 (27°49′ vs 27°50′).
  - At 2000 it is about 29°50′. That is roughly 5° more than Fagan-Bradley and 6° more than Lahiri.
  - *Label: VERIFIED BY CALCULATION against an uploaded source.*
- **Observation (SPECULATIVE link, not a claim of identity).** The GD Regulus ayanamsa sits within about 10′ of the IAU-1958 Galactic Equator ayanamsa (29°56′ in 1994). That is worth a footnote in the comparative atlas, nothing more.
- **Other ceremonial-relevant sidereal points:**
  - **Agrippa II.33** says the 28 lunar mansions are "fixed in the eighth sphere", i.e. measured against the stars (ARCHIVE-BOOK-PLM-0040, p. 391). The engine therefore offers both tropical and sidereal mansions.
  - **Dykes uses whole-sign houses in his magical elections** but says Placidus or Regiomontanus are fine too (ARCHIVE-BOOK-PLM-0010, p. 26).

## 3. What changes with the zodiac (and what doesn't)
- **Changes:** signs, rulers, exaltations, triplicities, terms, faces and decans, Shem degrees, lunar mansions, and Whole Sign houses.
- **Does not change:** aspects, fixed-star contacts, planetary hours, lunar phase, combustion and cazimi, and house placement in quadrant systems (every point and cusp shifts by the same amount).

## 4. Techniques the engine must cover
**A. Magic, talismans, amulets**
- **Planetary days and hours:**
  - unequal hours, sunrise to sunset, Chaldean order;
  - sunrise from the disc centre, with a disc-edge option.
- **Essential dignities:**
  - domicile, exaltation, Dorothean triplicity by sect, Egyptian terms, Chaldean faces;
  - detriment and fall;
  - Lilly-style scoring, with the weights shown and changeable.
- **Accidental dignities and condition:**
  - angularity (in the chosen house system);
  - speed and direction (retrograde/stationary);
  - combust, under the beams, cazimi;
  - oriental/occidental;
  - in sect, or rejoicing (house joys);
  - besieged.
- **Moon condition:**
  - phase;
  - void of course (traditional and modern definitions, labelled);
  - via combusta;
  - applying and separating aspects;
  - aspects with and without latitude.
- **Fixed stars:**
  - the 15 Behenian stars with Agrippa's/Hermes' associations;
  - adjustable orb, default 1°30′;
  - star rising/culminating times (parans) for star talismans.
- **Lunar mansions:**
  - 28 equal mansions of 12°51′26″, names from Agrippa II.33;
  - Picatrix mansion images and uses (to extract in mining);
  - tropical or sidereal start.
- **Decans:**
  - Chaldean faces;
  - Picatrix and Agrippa decan images;
  - GD Tarot small-card decans (from Regulus in the GD layer).
- **Shem ha-Mephorash quinances:** 72 × 5°, starting at 0° Aries or 0° Leo.
- **Election search.** Find windows where conditions are met, for example:
  - planet dignified and angular;
  - Moon applying to the planet;
  - in that planet's day and hour;
  - Moon not void and not afflicted.

  Results are ranked by score, with the reasons shown.

**B. Forecasting and life timing**
- **Hellenistic and medieval methods:**
  - annual profections;
  - firdaria (with the node variants labelled);
  - zodiacal releasing (from Fortune and from Spirit);
  - decennials;
  - circumambulations/primary directions (Regiomontanus and Placidus methods, labelled).
- **Returns, transits and progressions:**
  - solar and lunar returns;
  - transits with ingress and station dates;
  - secondary progressions.
- **Eclipses** and eclipse-sensitive points.

**C. Horary and judgment**
- Lilly-style horary with Regiomontanus.
- Considerations before judgment.
- Receptions.
- Almuten of the chart and of each house.

**D. Comparison layer**
- Any chart can be shown in tropical, GD sidereal and Fagan-Bradley side by side.
- Any chart can be shown in all nine house systems side by side.
- Tabs or columns flag every placement that changes between systems.

## 5. Status
- The natal comparison workbook was built from these settings on 21 Nov 2026. It is a private file, not stored in the Project.
- P01 will reconcile the uploaded Astrodienst and Astro-Seek PDFs against these settings.
- The AI-generated Shem file gets rechecked under both starting points.
