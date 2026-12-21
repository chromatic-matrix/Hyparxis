# ARS SACRA idea and rule forensics for the Android study app (21 Dec 2026)

Companion to /home/claude/magnum/proj/ARS_SACRA_INTEGRATION_2026-12-21.md (30 items, drafted from the brief alone). This file adds to it and corrects it (section 9). Machine table of all 742 ideas with class: /home/claude/magnum/proj/ARS_SACRA_IDEAS_TABLE_2026-12-21.csv. Scripts: /tmp/ars_tools2 (python3 -I). Package never modified. No email, Drive id or personal data is written here (the owner is called "the owner").

## 0. Stage honesty (read this first)

The task asked for every markdown file to be read. That was not achieved and is not claimed. The package holds 109 markdown files (not 113) totalling about 463,000 words, roughly 600,000 tokens, more than one session can read. What was done instead, in this order: all four JSON idea registers processed by script; the control files and three syntheses read whole; the specification sections of the research atlas read in full for the chapters that carry drawing and correspondence rules; targeted section reads of the verification and generator reports; a heading map of every other file. Words-by-stage: read in full 4,818 words (6 files); read with long lines clipped 11,258 words (5 files); skimmed (named sections, or headings only) 87 files; not read 11 files. Anything below that comes from a file marked "skimmed: headings only" is a heading-level statement, not a finding.

## 1. Coverage table (109 markdown files)

Stages: "read in full" = every line seen unclipped. "read, long lines clipped" = every line seen but table rows cut at 400 to 900 characters, so treat as skimmed-high. "skimmed: X" = only X was read. "not read" = word count only.

| file | words | stage |
|---|--:|---|
| DECISIONS_PENDING.md | 192 | read in full |
| LEDGER.md | 2629 | read, long lines clipped (skimmed-high) |
| MANIFEST.md | 1587 | not read |
| MASTER_CONTEXT.md | 2440 | not read (caller already read it) |
| PROMPT_CHATGPT.md | 411 | not read |
| PROMPT_CLAUDE.md | 360 | not read |
| PROMPT_GEMINI.md | 386 | not read |
| PROMPT_UNIVERSAL.md | 490 | not read |
| START_HERE.md | 532 | read in full |
| code/REQUIREMENTS_NOTES.md | 72 | read in full |
| code/generator4/README.md | 440 | not read |
| code/sprint1/scene_tarot_PROMPT_RECORDS.md | 265 | not read |
| reports/ideation/01_SOFTWARE_TOOLS.md | 3620 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/02_BOOKS_PUBLISHING.md | 6549 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/03_TEXTILES_FASHION.md | 5964 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/04_OBJECTS_HOME.md | 6724 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/05_DIGITAL_IMMERSIVE.md | 5913 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/06_EDUCATION_COMMUNITY.md | 11401 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/07_RESEARCH_DATA.md | 8199 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/08_BUSINESS_STRATEGY.md | 6413 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/09_MOONSHOTS.md | 11250 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/10_ACCESSIBILITY_SUSTAINABILITY.md | 5996 | skimmed: headings; ideas covered through idea_register.json |
| reports/ideation/11_VISUAL_RICHNESS_HYBRID.md | 5805 | skimmed: headings; ideas covered through idea_register.json |
| reports/research_atlas/01_SACRED_SYMBOLISM.md | 5485 | skimmed: IMPLEMENTABLE SPECS |
| reports/research_atlas/02_SCRIPTS_MICROGRAPHY.md | 7310 | skimmed: sections 8-10 + font table |
| reports/research_atlas/03_ENGRAVING_INSCRIPTIONS.md | 1671 | skimmed: spec A (hatching) |
| reports/research_atlas/04_PAINTING_DRAWING.md | 6037 | skimmed: headings only |
| reports/research_atlas/05_STYLES.md | 7255 | skimmed: sections 5 + S1 schema start |
| reports/research_atlas/06_DESIGN.md | 1631 | skimmed: spec A/B |
| reports/research_atlas/07_MATHEMATICS.md | 3854 | skimmed: 15.1 start |
| reports/research_atlas/08_ARCHITECTURE_GEOMETRY.md | 4262 | skimmed: IMPLEMENTABLE SPECS |
| reports/research_atlas/09_ARCHAEOACOUSTICS.md | 4517 | skimmed: spec A + copy law |
| reports/research_atlas/10_POLYMATH.md | 1977 | skimmed: headings only |
| reports/research_atlas/11_CORRESPONDENCES.md | 6537 | skimmed: 5.2, 9, 10 |
| reports/research_atlas/12_MYTH_STORY.md | 7941 | skimmed: headings only |
| reports/research_atlas/13_SACRED_LANGUAGE.md | 3582 | skimmed: IMPLEMENTABLE SPECS A-D |
| reports/research_atlas/14_QABALAH.md | 5652 | skimmed: 11.1-11.3 |
| reports/research_atlas/15_EGYPT.md | 1318 | skimmed: headings only |
| reports/research_atlas/16_GREECE.md | 4086 | skimmed: headings only |
| reports/research_atlas/17_ANCIENT_WORLD.md | 5545 | skimmed: closed-practice lines + table |
| reports/research_atlas/18_EXPANSION.md | 6545 | skimmed: headings only |
| reports/sprint1_partial/05_SCENE_TAROT.md | 987 | skimmed: headings only |
| reports/sprint1_partial/07_DENSITY_DIAL.md | 1836 | read, long lines clipped (skimmed-high) |
| reports/sprint1_partial/08_BRAINSTORM2.md | 7367 | skimmed: headings; ideas covered through brainstorm2.json |
| reports/sprint1_partial/09_PAINTERLY_RESEARCH.md | 6641 | skimmed: headings only |
| reports/visual_bar/01_VISUAL_AUDIT.md | 5484 | skimmed: headings only |
| reports/visual_bar/02_STYLE_BIBLE.md | 2801 | skimmed: same text as syntheses/STYLE_BIBLE (read there) |
| reports/visual_bar/03_HYBRID_PIPELINE.md | 1590 | skimmed: headings only |
| reports/visual_bar/04_PRODUCT_TRANSLATION.md | 6925 | skimmed: headings only |
| reports/visual_bar/05_REFERENCE_IDEAS.md | 8198 | skimmed: headings; ideas covered through reference_ideas.json |
| reports/wave1/00_FORENSIC_AUDIT.md | 4494 | skimmed: headings only |
| reports/wave1/01_DRIVE_ART_CORPUS_MAP.md | 2634 | skimmed: headings only |
| reports/wave1/02_SACRED_ART_TRADITIONS.md | 8888 | skimmed: headings only |
| reports/wave1/03_MICROGRAPHY_INSCRIPTIONS_DIVINE_NAMES.md | 7529 | skimmed: headings only |
| reports/wave1/04_SACRED_GEOMETRY_ORNAMENT.md | 7212 | skimmed: headings only |
| reports/wave1/05_MAGICK_IMAGES_SYMBOLISM_CORRESPONDENCES.md | 6042 | skimmed: headings only |
| reports/wave1/06_VISIONARY_PSYCHEDELIC_HYPERREAL.md | 11813 | skimmed: headings only |
| reports/wave1/07_MYTHOLOGY_MYSTICISM_ICONOGRAPHY_COLOR.md | 9910 | skimmed: headings only |
| reports/wave1/08_MATERIALS_TECHNIQUES_FABRICATION.md | 10032 | skimmed: 2.1 pigment table |
| reports/wave1/09_ARS_SACRA_SYSTEM_ARCHITECTURE.md | 3469 | skimmed: headings only |
| reports/wave1/10_PROTOTYPE_STUDY.md | 1418 | skimmed: headings only |
| reports/wave2/01_DRIVE_CONTENT_VERIFICATION.md | 4940 | skimmed: headings only |
| reports/wave2/02_GLOBAL_ARCHIVES_LIBRARIES_ATLAS.md | 3710 | skimmed: headings only |
| reports/wave2/03_ONLINE_BOOKS_PRIMARY_SOURCES.md | 10242 | skimmed: headings only |
| reports/wave2/04_VISUAL_WITNESS_REGISTER.md | 11543 | skimmed: headings only |
| reports/wave2/05_ACADEMIC_IIIF_LAYER.md | 5153 | skimmed: headings only |
| reports/wave2/06_DEFERRED_TRADITIONS.md | 12770 | skimmed: headings only |
| reports/wave2/07_VERIFICATION_GAPS.md | 5459 | skimmed: headings only |
| reports/wave2/08_DATASET_REPORT.md | 1862 | skimmed: headings only |
| reports/wave2/09_GENERATOR_V1.md | 1154 | skimmed: headings only |
| reports/wave2/10_PRODUCT_PROOFS.md | 2352 | skimmed: headings only |
| reports/wave2/11_TOOLS_FONTS_FABRICATION.md | 6638 | skimmed: headings only |
| reports/wave2/12_CONTEMPORARY_COMMUNITY.md | 3984 | skimmed: headings only |
| reports/wave3/01_HARVEST_IIIF.md | 4073 | skimmed: headings only |
| reports/wave3/02_DRIVE_TRANCHE2.md | 1629 | skimmed: headings only |
| reports/wave3/03_PLATE_EXTRACTION_DATASET_V2.md | 1646 | skimmed: headings only |
| reports/wave3/04_VERIFICATION_COMPLETION.md | 3586 | skimmed: grep decan/seal lines |
| reports/wave3/05_GENERATOR_V2.md | 1461 | skimmed: headings only |
| reports/wave3/06_PROOFS_V2_ORDER_PACK.md | 3204 | skimmed: headings only |
| reports/wave3/07_PUBLIC_PRIVATE_SPLIT.md | 1883 | skimmed: headings only |
| reports/wave3/08_RESEARCH_EXPANSION.md | 7802 | skimmed: headings only |
| reports/wave3/09_WITNESS_REGISTER_2.md | 13105 | skimmed: headings only |
| reports/wave4/01_DRIVE_TRANCHE3.md | 3262 | skimmed: headings only |
| reports/wave4/02_HARVEST2.md | 1915 | skimmed: headings only |
| reports/wave4/03_DATASET_V3.md | 1652 | skimmed: headings only |
| reports/wave4/04_VERIFICATION_FINISH.md | 2381 | skimmed: section 6 |
| reports/wave4/05_GENERATOR_V3.md | 2878 | skimmed: grep gamut |
| reports/wave4/06_PROOFS_V3.md | 2655 | skimmed: headings only |
| reports/wave4/07_TERRITORIES2.md | 5119 | skimmed: headings only |
| reports/wave4/08_STAGING_REFRESH.md | 1546 | skimmed: headings only |
| reports/wave5_partial/01_DRIVE_TRANCHE4.md | 2719 | skimmed: headings only |
| reports/wave5_partial/02_HARVEST3.md | 2362 | skimmed: headings only |
| reports/wave5_partial/03_DATASET_V4.md | 1897 | skimmed: headings only |
| reports/wave5_partial/04_VERIFICATION_TRACING.md | 2939 | read, long lines clipped (skimmed-high) |
| reports/wave5_partial/05_GENERATOR_V4.md | 2582 | skimmed: section 2 gamut + grep |
| reports/wave5_partial/07_TERRITORIES3.md | 8553 | skimmed: headings only |
| reports/wave5_partial/08_STAGING2.md | 1326 | skimmed: headings only |
| syntheses/01_WAVE001_MASTER_SYNTHESIS.md | 1887 | read, long lines clipped (skimmed-high) |
| syntheses/02_WAVE002_SYNTHESIS.md | 1967 | read, long lines clipped (skimmed-high) |
| syntheses/03_WAVE003_SYNTHESIS.md | 1878 | skimmed: keyword lines |
| syntheses/04_WAVE004_SYNTHESIS.md | 1334 | skimmed: keyword lines |
| syntheses/CAPABILITY_ROADMAP.md | 461 | read in full |
| syntheses/HYBRID_PIPELINE.md | 1590 | skimmed: capability table + pipeline |
| syntheses/IDEATION_ATLAS.md | 1482 | not read |
| syntheses/IDEATION_ROADMAP.md | 2338 | skimmed: first 34 lines |
| syntheses/RESEARCH_ATLAS.md | 760 | read in full |
| syntheses/STYLE_BIBLE.md | 2801 | read in full |
| syntheses/TOP_100.md | 5759 | not read |
| syntheses/VISUAL_BAR_SYNTHESIS.md | 910 | not read |

Non-markdown data files: idea_register.json, reference_ideas.json, brainstorm2.json, atlas_register.json (structure and records processed by script; atlas_register's 951 records were counted and one sampled, not classified); verification_records4.json, geometry_constructions.json, triads72.json, schemas/qa_rubric.json (read by script). Not opened: motif_dataset_v4, correspondence_edges_v4, witness and source registers, book_register, bibliography, style_bible.json (its content was read through STYLE_BIBLE.md), product_profiles, harvest_register3, images and code.

## 2. The idea registers, processed by script and classified

Total ideas processed by script: 742 (IA-001 register 604, VB-001 reference_ideas 72, HS-001 brainstorm round 2 new_ideas 66). All ids unique across sources. Classified by me (manual lists in the script, keyed by id), not by the lab.

| Class | Count | Meaning |
|---|---:|---|
| A | 138 | buildable in the Android app now (pure code, or data the app already holds) |
| B | 83 | app feature that first needs a lab dataset, font, image set or text imported |
| C | 457 | belongs to the lab or the business (physical products, publishing, marketplaces, community, courses, hosted services) |
| D | 64 | anti-idea, or blocked (BYOK image generation, pending divine-name decision), or speculative with feasibility <= 2 |

By source: IA: A 102, B 79, C 365, D 58; VB: A 23, B 0, C 47, D 2; B2: A 13, B 4, C 45, D 4

| Category | A | B | C | D | total |
|---|--:|--:|--:|--:|--:|
| Accessibility, Inclusion & Sustainability | 16 | 5 | 32 | 2 | 55 |
| B2:Accessibility — Hybrid | 2 | 0 | 1 | 0 | 3 |
| B2:Black-Center Personalization | 1 | 0 | 3 | 0 | 4 |
| B2:Books — Hybrid | 0 | 0 | 2 | 0 | 2 |
| B2:Business — Services | 0 | 0 | 4 | 0 | 4 |
| B2:Community | 0 | 0 | 3 | 0 | 3 |
| B2:Data & Standards | 1 | 1 | 1 | 0 | 3 |
| B2:Density-Dial Products | 1 | 0 | 3 | 0 | 4 |
| B2:Education — Hybrid | 1 | 0 | 2 | 0 | 3 |
| B2:Exact-Text Rescue | 0 | 0 | 4 | 0 | 4 |
| B2:Frame Foundry Marketplace | 1 | 0 | 3 | 0 | 4 |
| B2:Gold & Foil Editions | 2 | 0 | 2 | 0 | 4 |
| B2:Hybrid Pipeline Ops | 1 | 1 | 3 | 1 | 6 |
| B2:Moonshots — Hybrid | 0 | 0 | 1 | 3 | 4 |
| B2:Products — Hybrid Native | 2 | 0 | 2 | 0 | 4 |
| B2:Scene & Tarot Commissions | 0 | 0 | 4 | 0 | 4 |
| B2:Sprite-Sheet Ornament Library | 1 | 1 | 2 | 0 | 4 |
| B2:Textiles — Hybrid | 0 | 0 | 2 | 0 | 2 |
| B2:X-Ray Auditor | 0 | 1 | 3 | 0 | 4 |
| Books & Publishing | 7 | 12 | 31 | 4 | 54 |
| Business, Services & Strategy | 0 | 0 | 41 | 13 | 54 |
| Digital, Interactive & Immersive | 18 | 10 | 23 | 5 | 56 |
| Education & Community | 2 | 7 | 40 | 2 | 51 |
| Research & Data Products | 4 | 21 | 26 | 5 | 56 |
| Sacred Objects, Home & Furnishings | 2 | 0 | 52 | 1 | 55 |
| Software Tools & Generators | 15 | 19 | 18 | 6 | 58 |
| Textiles, Fashion & Wearables | 1 | 0 | 52 | 4 | 57 |
| VB:Business | 0 | 0 | 12 | 0 | 12 |
| VB:Experiences | 7 | 0 | 5 | 0 | 12 |
| VB:Products | 1 | 0 | 17 | 0 | 18 |
| VB:Series | 2 | 0 | 9 | 1 | 12 |
| VB:Tools | 13 | 0 | 4 | 1 | 18 |
| Visual Richness & Hybrid Pipeline | 30 | 2 | 17 | 5 | 54 |
| Wild, Speculative & Moonshots | 7 | 3 | 33 | 11 | 54 |

The 5 anti-ideas (all D): bz-49 Anti-Idea: Efficacy / Magickal-Results Claims in Marketing; bz-05 Anti-Idea: Paywall the Generator; bz-12 Anti-Idea: 500-SKU Design Spam; bz-48 Anti-Idea: Sell Private/Monetization-Planned Drive Work Early; bz-50 Anti-Idea: AI-Generated Pseudo-Sacred Art Line

Other D items (blocked): sw-prompt-brief-exporter Prompt & Brief Exporter for AI Tools; vr-blank-cartouche-generation Blank-Cartouche Generation Protocol; vr-two-pass-paint-exact Two-Pass Paint-Then-Exacten; vr-inpaint-text-zones Inpaint-and-Typeset Repair; vr-reference-guided-gen-rights Reference-Guided Generation with Rights Discipline; vr-style-lora-own-corpus House-Style Model from Own Corpus (speculative); ms-027 The Constrained AI Co-Calligrapher; vb-ref-12 Hybrid Studio — AI Paints, We Typeset; vb-ref-47 Tetragrammaton Heptagram — Rival Schemes Edition; hs001-b2-033 Blank-Center Prompt Pack — Anti-Text Generation Recipes

D by rule (speculative and feasibility <= 2): ac-045 Tactile Wayfinding Sacred Spaces; ac-043 SMS/USSD Daily Motif; bk-041 Micrography Portraits — Faces Made of Words (Origi; bk-053 Braille & Large-Print Sacred Geometry — Accessible; bk-024 Architecture of Light — Sacred Buildings as Geomet; bk-052 Subscription: The Monthly Plate — Print Club; bz-27 Publisher Book-Packaging: Illustrated Grimoire Edi; bz-28 Self-Published Flagship Art Book (Crowdfunded); bz-24 B2B: Film/TV Prop & Set Sacred Graphics; bz-44 White-Label Design System for Occult Brands; bz-32 Grants: Digital Humanities / Open Knowledge; bz-47 Museum/Library Digital Partnership; bz-33 Grants/Residency: Craft & Textile; bz-34 Fiscal Sponsorship / Nonprofit Arm (Later); dg-007 Temple of Correspondences VR; dg-015 Pilgrim's Atlas — Exploration Game; dg-024 Building-Scale Rose Window Projection; dg-021 Shadow & Light Ornament Table; dg-050 Virtual Procession Livestream Stage; ed-037 Ars Sacra Symposium (Hybrid, Annual); ed-045 Ars Sacra for Therapists & Chaplains (Care Setting; rd-035 AI Sacred-Image Rendering Benchmark; rd-049 Tradition Crosswalk Graph; rd-052 Ornament Similarity / Reverse-Image Search (PD Onl; rd-017 Witness-Owed Verification Queue (Expert/Crowd); rd-032 Print-Ready Construction Templates (SVG/DXF); ob-048 Mezuzah-Form / Doorpost Case Designs (Respectful, ; sw-fold-space-compiler Fold-Space Textile Compiler; sw-ai-output-audit AI Output Audit Harness; sw-animation-vr-export Animation & VR Ritual-Space Exporter; sw-stained-glass-mapper Stained-Glass Piece Mapper; sw-embroidery-assist Embroidery Digitizing Assistant; tx-ar-preview-garment AR Garment Preview; tx-glow-uv-reveal UV-Reveal Sacred Geometry Line; tx-hooded-cloak-weather Weatherproof Ritual Cloak; tx-thermochromic-altar Heat-Reveal Altar Cloth; ms-001 Cathedral of Cloth: A 30-Metre Tie-Dye & Micrograp; ms-004 Solstice Mandala Pavilion; ms-005 Dome of Verified Names; ms-028 Robotic Sinew: Machine-Tied, Hand-Dyed; ms-034 The Book That Folds Into a Temple; ms-040 Robe of Forty-Five Profiles; ms-054 Thousand-Year Archive: Etched Micrography Time Cap; ms-006 River of Scripts: A Kilometre of Community Cloth; ms-051 Ars Sacra Institute: Museum, Workshop, Residency; ms-045 Zero-Gravity / Underwater Sacred Art; hs001-b2-059 Living Frame — E-Ink Aperture Print; hs001-b2-060 Projection Frame — Light as Center; hs001-b2-061 Generative Frame That Typesets Itself

Score field: composite = 2*impact + novelty + 1.5*feasibility for IA-001 and B2 ('composite'); VB-001 reference ideas use impact+novelty+feasibility total (max 15, not comparable with composite; its own scale). Ranking below is score descending within each scale: IA/B2 composite first, then VB totals listed after. Ties: fit (3 core, 1 peripheral), then A before B.


### A ideas: buildable in the app now (138)

| # | id | title | cat | score | I/N/F | fit | how it works in this app |
|--:|---|---|---|--:|---|--:|---|
| 1 | ed-002 | Never-Invent-Script: Inscription Literacy Primer | Education & Community | 22.5 | 5/5/5 | 3 | Never-Invent-Script primer as an in-app lesson (Hebrew RTL, Arabic joins, Latin epigraphy) with a fake-vs-real quiz. |
| 2 | bk-004 | Micrography Colouring Book Vol.1 — Script as Image | Books & Publishing | 21.5 | 5/4/5 | 2 | Micrography colouring plates where the line art is real text with facing translation. |
| 3 | ed-018 | 30-Day Sacred Geometry Challenge | Education & Community | 21.5 | 5/4/5 | 2 | 30-day challenge: one classical construction a day, drawn by the user on Canvas, streak saved locally. |
| 4 | dg-012 | Knotwork Keeper — Puzzle Game | Digital, Interactive & | 21.5 | 5/4/5 | 1 | Knotwork Keeper puzzle: rotate interlace tiles to close a border; levels generated from the knotwork engine. |
| 5 | sw-inscription-proofreader | Inscription Proofreader | Software Tools & Gener | 21 | 5/5/4 | 3 | Debug/CI audit walking every drawn string: source id present, no .notdef, bidi order, joins; fails the build otherwise. |
| 6 | sw-micrography-studio | Micrography Studio | Software Tools & Gener | 21 | 5/5/4 | 3 | Pick a sourced text (psalm, Orphic hymn, Call) and a carrier (disc, star, vesica); Compose flows shaped text along it and records a reading-order map. |
| 7 | vr-micrography-texture-rings | Micrography-as-Texture Rings (real text) | Visual Richness & Hybr | 21 | 5/5/4 | 3 | Dense concentric rings of real shaped micro-text as texture, each ring sourced. |
| 8 | ms-009 | Provenance Micrography: Text That Carries Its Own Source | Wild, Speculative & Mo | 21 | 5/5/4 | 2 | Provenance micrography: a plate whose small ring carries its own citation text. |
| 9 | ms-026 | AR Altar Cloth: Layers of Meaning | Wild, Speculative & Mo | 21 | 5/5/4 | 2 | AR altar cloth layers of meaning: rings rotate and labels appear on a printed plate. |
| 10 | ob-019 | Etched Metal Talisman Plaque — Kamea Compiler | Sacred Objects, Home & | 21 | 5/5/4 | 2 | Kamea plaque art file (etched metal) exported from an election. |
| 11 | hs001-b2-039 | Planetary Disc Exact Remake Set (R8) | B2:Products — Hybrid N | 20.5 | 5/3/5 | 3 | Planetary discs fully vector-drawn, exact. |
| 12 | sw-rosette-mandala-engine | Rosette, Mandala & Triad Engine | Software Tools & Gener | 20.5 | 5/3/5 | 3 | Seeded n-fold rosettes with ring slots, motif slots and palette triads drawn on Canvas; becomes the plate armature. |
| 13 | ac-002 | Braille Micrography Companion | Accessibility, Inclusi | 20.5 | 5/3/5 | 2 | Braille transcription companion for every inscription and plate text (Unicode braille, proofread). |
| 14 | bk-003 | Grimoire of the Maker — Blank Illuminated Working Book | Books & Publishing | 20.5 | 5/3/5 | 2 | Blank illuminated working-book pages exported as printable PDF. |
| 15 | dg-047 | Printable Grimoire PDF Editions | Digital, Interactive & | 20.5 | 5/3/5 | 2 | Export illuminated ritual/journal pages as hyperlinked PDF with correspondence index. |
| 16 | ac-029 | Multilingual Inscription Studio | Accessibility, Inclusi | 20 | 5/4/4 | 3 | Multilingual inscription composer in Arabic, Hebrew, Greek and Latin through Android text shaping. |
| 17 | dg-027 | Interactive Illuminated Manuscript | Digital, Interactive & | 20 | 5/4/4 | 3 | Illuminated reader mode: page-turn, rubricated headings, marginalia that expand into correspondences. |
| 18 | hs001-b2-037 | Interior Density Upgrade Kit — Sector Microtext Fills | B2:Hybrid Pipeline Ops | 20 | 5/4/4 | 3 | Sector microtext fills with kamea squares inside planetary sectors. |
| 19 | hs001-b2-040 | Scriptura Medallion Hybrid v2 — Six Exact Rings | B2:Products — Hybrid N | 20 | 5/4/4 | 3 | Medallion with six or more real inscription rings. |
| 20 | vr-frame-grammar-taxonomy | Architectural Frame Grammar Taxonomy | Visual Richness & Hybr | 20 | 5/4/4 | 3 | Frame types as data: portal, shrine niche, arched scene, circular diagram, garment seal. |
| 21 | vr-ornament-field-engine | Ornament Field Engine (knotwork, acanthus, stars) | Visual Richness & Hybr | 20 | 5/4/4 | 3 | Generative fill for borders and empty ground: interlace, acanthus scroll, stars, beads. |
| 22 | vr-procedural-gilt | Procedural Gilt Rendering | Visual Richness & Hybr | 20 | 5/4/4 | 3 | Modelled gold ramp (#43301C to #AE8148 to #E8BD73 to #F2C758) with hammered noise and burnished highlight; never flat. |
| 23 | hs001-b2-009 | Black-Center Mode Preset Library — Void/Name/Chart/Sigil | B2:Black-Center Person | 20 | 5/4/4 | 2 | Black-centre presets: void, name, chart, sigil. |
| 24 | hs001-b2-013 | Density Dial Exporter — One Design, Print/Colour/Tee Densities | B2:Density-Dial Produc | 20 | 5/4/4 | 2 | Export one design at three densities tuned to print, colouring, shirt. |
| 25 | hs001-b2-053 | Audio Companion for Maximal Plates | B2:Accessibility — Hyb | 20 | 5/4/4 | 2 | Auto-generated audio description from plate parameters (frame, rings, centre). |
| 26 | ms-032 | Provenance Passport for Sacred Art | Wild, Speculative & Mo | 20 | 5/4/4 | 2 | Provenance passport: each exported plate carries a JSON sidecar of seed, sources, rights, rivals. |
| 27 | vr-richness-qa-v2 | Visual QA Rubric v2 — Richness Metrics | Visual Richness & Hybr | 20 | 5/4/4 | 2 | Richness gates (coverage, edge density, ring count) as unit tests on composed plates. |
| 28 | hs001-b2-003 | Aperture Fit Checker — Photo-to-Frame Matcher | B2:Frame Foundry Marke | 20 | 5/4/4 | 1 | Aperture fit checker: score a picture against frame apertures. |
| 29 | hs001-b2-029 | Foil Map Exporter — Gold Zones as Print Layer | B2:Gold & Foil Edition | 20 | 5/4/4 | 1 | Export gold zones as a separate spot layer. |
| 30 | sw-carrier-shape-library | Inscription Carrier Library | Software Tools & Gener | 19.5 | 4/4/5 | 3 | Reusable Compose Path carriers (ring, arch, crescent, vesica, spiral) that any source-gated string can follow. |
| 31 | vr-inscription-transcript | Published Inscription Transcript | Visual Richness & Hybr | 19.5 | 4/4/5 | 3 | Every plate ships a transcript: each ring's text, source, translation, glyph count. |
| 32 | ac-054 | Accessibility QA Rubric (Public) | Accessibility, Inclusi | 19.5 | 4/4/5 | 2 | The accessibility checklist adopted as the app's own acceptance test. |
| 33 | dg-002 | Living Altar Cloth AR Layer | Digital, Interactive & | 19.5 | 5/5/3 | 2 | ARCore augmented image on a printed plate: rings slowly rotate, labels appear. |
| 34 | dg-020 | Micrography Portrait Booth | Digital, Interactive & | 19.5 | 5/5/3 | 2 | Type a name or phrase (verified scripts only) and get a micrography rosette. |
| 35 | rd-011 | Epistemic-Tag SDK & Filters | Research & Data Produc | 19.5 | 4/4/5 | 2 | Epistemic-tag enum (empirical, mathematical, historical, symbolic, ritual, speculative) as coloured chips on every correspondence. |
| 36 | tx-tarot-spread-cloth | Tarot Spread Cloth with Position Geometry | Textiles, Fashion & We | 19.5 | 4/4/5 | 2 | Draw tarot spread position diagrams geometrically for the tarot module. |
| 37 | ac-027 | Voice-Controlled Generator | Accessibility, Inclusi | 19.5 | 5/5/3 | 1 | Speak a plate: recogniser turns a spoken brief into composer parameters. |
| 38 | ms-036 | Four Scripts, One Page | Wild, Speculative & Mo | 19.5 | 5/5/3 | 1 | Four scripts on one page through the composer. |
| 39 | ob-022 | Planetary Hour Candle Label System | Sacred Objects, Home & | 19.5 | 4/4/5 | 1 | Planetary hour label plates for candles and jars. |
| 40 | dg-039 | Daily Motif Live Wallpaper | Digital, Interactive & | 19 | 5/3/4 | 2 | Android live wallpaper: new generated motif each day (seed = date), tap opens provenance card. |
| 41 | hs001-b2-052 | Frame Grammar Schema (JSON) | B2:Data & Standards | 19 | 4/5/4 | 2 | Frame grammar as a JSON schema the app's frames are defined by. |
| 42 | sw-wallpaper-frieze-lab | Wallpaper & Frieze Symmetry Lab | Software Tools & Gener | 19 | 5/3/4 | 2 | 17 wallpaper and 7 frieze groups as symmetry tilers for backgrounds and margins; seamless tile export. |
| 43 | vr-proofreader-gate | Human Proofreader Gate (script-literate) | Visual Richness & Hybr | 19 | 5/3/4 | 2 | A string cannot be drawn without a source id; a script-literate reader tick is recorded for Hebrew/Arabic. |
| 44 | ms-033 | Kamea Music: Geometry as Composition | Wild, Speculative & Mo | 19 | 4/5/4 | 1 | Kamea music: geometry to composition, labelled speculative. |
| 45 | ms-050 | Seventeen Wallpaper Groups, One Collection | Wild, Speculative & Mo | 19 | 4/5/4 | 1 | Collection of the seventeen wallpaper groups as plates. |
| 46 | sw-transcription-companion | Transcription & Alt-Text Companion Generator | Software Tools & Gener | 18.5 | 4/3/5 | 3 | Each exported plate gets a sidecar page: transcription, transliteration, translation, alt text (TalkBack reads it). |
| 47 | vr-cardinal-shrine-frame | Cardinal Shrine Frame (Oriens/Occidens) | Visual Richness & Hybr | 18.5 | 5/4/3 | 3 | Four shrine niches at cardinal points with labelled cartouches (Oriens, Occidens, Meridies, Septentrio). |
| 48 | vr-palette-material-swatches | Palette & Material Swatch System | Visual Richness & Hybr | 18.5 | 4/3/5 | 3 | Named swatches (lapis ground, vermilion accent, gold ramp) as the app's palette tokens. |
| 49 | ac-047 | Colorblind-Safe Correspondence Palettes | Accessibility, Inclusi | 18.5 | 4/3/5 | 2 | Colour-blind safe correspondence palettes with pattern and label redundancy. |
| 50 | bk-014 | Book of Seals & Sigils — Construction Manual | Books & Publishing | 18.5 | 5/4/3 | 2 | Seals and sigils construction manual generated from the kamea tracer. |
| 51 | dg-003 | Wall Rosette AR Stencil | Digital, Interactive & | 18.5 | 4/3/5 | 2 | AR projects a life-size rose-window or circle stencil at chosen diameter with level guide. |
| 52 | vr-cartouche-plaque-system | Cartouche & Plaque Title System | Visual Richness & Hybr | 18.5 | 4/3/5 | 2 | Stone/bronze/parchment plaque titles with carved look. |
| 53 | vr-detail-budget-planner | Detail Budget Planner by Product Size | Visual Richness & Hybr | 18.5 | 4/3/5 | 2 | Plan density by output size: what reads at thumbnail versus print. |
| 54 | vr-glyph-integrity-render | Glyph-Integrity Rendering Rules | Visual Richness & Hybr | 18.5 | 4/3/5 | 2 | Rendering rules: minimum glyph size, stroke contrast, emboss limits, so text never mushes. |
| 55 | vr-nested-frame-depth | Nested Frame Depth Stack | Visual Richness & Hybr | 18.5 | 4/3/5 | 2 | Three to five nested frames: knotwork border, inscription ring, architecture, aperture. |
| 56 | vr-parchment-marble-grounds | Parchment, Marble & Stone Grounds | Visual Richness & Hybr | 18.5 | 4/3/5 | 2 | Procedural parchment (foxing, deckle) and marble grounds, never pure white. |
| 57 | vr-portal-frame-system | Portal Frame System (columns & shrines) | Visual Richness & Hybr | 18.5 | 5/4/3 | 2 | Paired columns, entablature, cusped arch as parametric aedicule. |
| 58 | ac-022 | Low-Stimulation Coloring Book | Accessibility, Inclusi | 18.5 | 4/3/5 | 1 | Low-stimulation colouring mode: single motif, thick lines. |
| 59 | bk-042 | Book of Borders — 200 Illuminated Frames | Books & Publishing | 18.5 | 4/3/5 | 1 | Border library generated from frieze groups and knotwork. |
| 60 | vr-painterly-relight | Painterly Relight & Grade Pass | Visual Richness & Hybr | 18.5 | 4/3/5 | 1 | Final grade pass: warm highlights, vignette, grain to unify layers. |
| 61 | vr-ornament-density-grammar | Ornament Density Grammar | Visual Richness & Hybr | 18 | 4/4/4 | 3 | Rules for where density lives (dense borders and corners, breathing centre) driving the density dial. |
| 62 | vr-sigil-exactness-overlay | Sigil & Kamea Exactness Overlay | Visual Richness & Hybr | 18 | 4/4/4 | 3 | Planetary sigils, kamea and seals always drawn from exact vectors over any background. |
| 63 | dg-030 | Palimpsest Layer Manuscript | Digital, Interactive & | 18 | 4/4/4 | 2 | Palimpsest slider revealing the ten-layer stack: underdrawing, pigment, gilding, inscription. |
| 64 | dg-056 | Accessible Sacred Design Playground | Digital, Interactive & | 18 | 4/4/4 | 2 | Playground testing ornament accessibility: contrast, density, motion reduction, colour-vision simulation. |
| 65 | hs001-b2-055 | Low-Density Maximal — Sensory-Friendly Editions | B2:Accessibility — Hyb | 18 | 4/4/4 | 2 | Calm low-density editions of any maximal plate. |
| 66 | sw-accessibility-auditor | Accessibility & Tactile Auditor | Software Tools & Gener | 18 | 4/4/4 | 2 | On-device check of contrast, colour-blind safety, minimum text size and alt text before export. |
| 67 | sw-girih-engine | Girih & Islamic Geometric Pattern Engine | Software Tools & Gener | 18 | 4/4/4 | 2 | Girih tile sets and strapwork as an ornament layer, always captioned with its attribution. |
| 68 | sw-knotwork-engine | Knotwork & Interlace Engine | Software Tools & Gener | 18 | 4/4/4 | 2 | Over-under interlace bands for borders and corner pieces with a crossing-parity check. |
| 69 | sw-seed-archive-vault | Seed & Archive Vault (.arsacra) | Software Tools & Gener | 18 | 4/4/4 | 2 | Save a plate as seed plus parameters plus hash so it regenerates identically; gallery of days. |
| 70 | vr-enamel-jewel-inlay | Enamel & Jewel Inlay Renderer | Visual Richness & Hybr | 18 | 4/4/4 | 2 | Cloisonne cells with jewel gradients for planet bands. |
| 71 | vr-symmetry-with-variation | Symmetry-with-Variation Engine | Visual Richness & Hybr | 18 | 4/4/4 | 2 | Exact mirror/rotation of ornament then a small seeded asymmetry for life. |
| 72 | ac-028 | Switch & Eye-Gaze Design Mode | Accessibility, Inclusi | 18 | 5/5/2 | 1 | Switch and eye-gaze scanning mode for composer choices. |
| 73 | bk-021 | Illuminated Alphabet — A Specimen & Colouring Book | Books & Publishing | 18 | 4/4/4 | 1 | Illuminated alphabet drop caps for the reader mode. |
| 74 | dg-014 | Girih Architect — Tiling Builder Game | Digital, Interactive & | 18 | 4/4/4 | 1 | Girih Architect: build strapwork tilings from tile sets and export. |
| 75 | dg-045 | Sigil Signature Sticker Maker | Digital, Interactive & | 18 | 4/4/4 | 1 | Typed intention becomes a seeded sigil monogram, labelled as a modern method. |
| 76 | hs001-b2-022 | Corner Sprite Composer — 4-Corner Symmetry Lock | B2:Sprite-Sheet Orname | 18 | 4/4/4 | 1 | Corner sprite composer with four-corner symmetry lock. |
| 77 | hs001-b2-045 | Density & Legibility Lab for Designers | B2:Education — Hybrid | 18 | 4/4/4 | 1 | Density and legibility lab teaching the guard thresholds. |
| 78 | sw-android-studio | ARS SACRA Android Studio (Offline) | Software Tools & Gener | 17.5 | 5/3/3 | 3 | The app's own Workshop tab: offline geometry, micrography and ornament tools on the phone (this is the host feature). |
| 79 | ac-006 | Sonified Geometry | Accessibility, Inclusi | 17.5 | 4/5/3 | 2 | Sonified geometry: fold count to rhythm, radius to pitch, with the copy law. |
| 80 | ac-024 | High-Contrast / Dark-Mode Plates | Accessibility, Inclusi | 17.5 | 4/2/5 | 2 | High-contrast and dark-mode variants of every plate. |
| 81 | ac-042 | Offline-First Access App | Accessibility, Inclusi | 17.5 | 5/3/3 | 2 | Offline-first, small install, works on cheap phones (the app's existing stance made a stated requirement). |
| 82 | ac-048 | Dyslexia-Friendly Typography Layer | Accessibility, Inclusi | 17.5 | 4/2/5 | 2 | Dyslexia-friendly typography layer (Atkinson Hyperlegible/OpenDyslexic, spacing). |
| 83 | sw-colouring-plate-generator | Colouring Plate Generator | Software Tools & Gener | 17.5 | 4/2/5 | 2 | One-tap line-only, low-density export of any plate for printing and colouring. |
| 84 | ms-010 | Living Wallpaper: Ornament That Keeps Time | Wild, Speculative & Mo | 17.5 | 4/5/3 | 1 | Living wallpaper: ornament that keeps time with the planetary hour. |
| 85 | sw-kamea-sigil-forge | Kamea Sigil Forge | Software Tools & Gener | 17 | 4/3/4 | 3 | Trace a planetary seal on its kamea by the number-path method, show the magic constant check and rival square variants. |
| 86 | vr-medallion-corner-system | Corner Medallion & Instrument System | Visual Richness & Hybr | 17 | 4/3/4 | 3 | Corner roundels with armillary, globe, astrolabe, compass drawn in code. |
| 87 | ac-007 | Spoken Inscription Player | Accessibility, Inclusi | 17 | 4/3/4 | 2 | Tap an inscription to hear it via TTS (where a voice exists) with slow/repeat; recorded audio preferred. |
| 88 | ac-021 | Sensory-Friendly Mode | Accessibility, Inclusi | 17 | 4/3/4 | 2 | Sensory-friendly mode: reduced motion, muted palette, no flashing. |
| 89 | vr-print-foil-spot-sim | Foil / Spot / Metallic Simulation | Visual Richness & Hybr | 17 | 4/3/4 | 2 | On-screen gold foil, spot gloss and metallic simulation, labelled as simulation. |
| 90 | vr-seed-locked-style | Seed-Locked House Style | Visual Richness & Hybr | 17 | 4/3/4 | 2 | Fixed seed, palette and style per collection so a set of plates reads as one deck. |
| 91 | bk-035 | The One-Plate-a-Day Sketchbook — 365 Sacred Motifs | Books & Publishing | 17 | 4/3/4 | 1 | One plate a day sketchbook export. |
| 92 | dg-044 | Knotwork Frame Story Template | Digital, Interactive & | 17 | 4/3/4 | 1 | Animated knotwork/girih frame templates for story or reel export. |
| 93 | rd-020 | Border, Frame & Frieze Plate Pack | Research & Data Produc | 17 | 4/3/4 | 1 | Border, frame and frieze plates generated in code from the seven frieze groups. |
| 94 | vr-layered-print-file | Layered Print File Standard | Visual Richness & Hybr | 17 | 4/3/4 | 1 | Export plates as separated layers (ground, ornament, inscription). |
| 95 | bk-019 | Prayer Cards & Pocket Devotional Set | Books & Publishing | 16.5 | 3/3/5 | 2 | Prayer cards and pocket devotional cards with psalm verse, ring text and border. |
| 96 | vr-emboss-relief-lighting | Emboss, Relief & Raking Light | Visual Richness & Hybr | 16.5 | 4/4/3 | 2 | Height map from linework and raking light so ornament has relief. |
| 97 | vr-scale-feather-foliage | Scale, Feather & Foliage Micro-Texture | Visual Richness & Hybr | 16.5 | 4/4/3 | 2 | Procedural serpent scales, feathers, acanthus micro-textures. |
| 98 | vr-serpent-ring-frame | Serpent / Ouroboros Ring Frame | Visual Richness & Hybr | 16.5 | 4/4/3 | 2 | Ouroboros ring frame with scales and gilt gradient around any aperture. |
| 99 | ac-031 | Interfaith Access Editions | Accessibility, Inclusi | 16.5 | 4/4/3 | 1 | Aniconic option: same geometry with inscriptions or without figures. |
| 100 | ac-049 | Time-Flexible Ritual Kits | Accessibility, Inclusi | 16 | 3/4/4 | 2 | Ten-minute versions of practices for shift workers, caregivers and low-energy days. |
| 101 | dg-019 | Correspondence Weather Wall | Digital, Interactive & | 16 | 3/4/4 | 2 | Today ambient view: day planet, hour and Moon choose motif and colour from the app's own ephemeris. |
| 102 | rd-025 | Hebrew Micrography Shaping & Specimen Kit | Research & Data Produc | 16 | 3/4/4 | 2 | Specimen screen proving Hebrew shaping with the app's fonts (RTL, finals, niqqud clearance). |
| 103 | rd-026 | Arabic / Greek / Latin Inscription Specimen Kit | Research & Data Produc | 16 | 3/4/4 | 2 | Specimen screen for Arabic joins, Greek and Latin on the app's fonts. |
| 104 | ac-025 | Magnification-Ready Vector Pack | Accessibility, Inclusi | 16 | 4/2/4 | 1 | True-vector SVG/PDF export that stays sharp at 400% zoom. |
| 105 | dg-022 | Breath-Reactive Mandala | Digital, Interactive & | 16 | 3/4/4 | 1 | Breath-reactive mandala using on-device microphone only; expands and contracts with breathing. |
| 106 | dg-032 | Planetary Tone Garden | Digital, Interactive & | 16 | 3/4/4 | 1 | Planetary tone garden: motif-to-tone mapping labelled speculative, built on the app's planetary audio. |
| 107 | dg-042 | Seasonal Wheel Ambient Display | Digital, Interactive & | 16 | 3/4/4 | 1 | Year-wheel ambient display with solstice and equinox markers. |
| 108 | vr-print-legibility-test | Print-Size Legibility & Richness Test | Visual Richness & Hybr | 15.5 | 4/3/3 | 2 | Legibility meter at true physical size, using the lab's 1.6 mm / 1.0 mm cap-height thresholds. |
| 109 | dg-033 | Chant Geometry Visualiser | Digital, Interactive & | 15.5 | 3/5/3 | 1 | Chant geometry visualiser: draw geometry from pitch contour of a recording, not fake cymatics. |
| 110 | hs001-b2-031 | Gold-on-Black Proof Ladder | B2:Gold & Foil Edition | 15.5 | 4/3/3 | 1 | Gold-on-black proof ladder: four gold treatments side by side. |
| 111 | sw-stencil-dxf-exporter | Stencil, DXF & Laser Exporter | Software Tools & Gener | 15.5 | 4/3/3 | 1 | Export plate layers as SVG/DXF cut paths (plotter, laser, stencil) with bridge/island warnings. |
| 112 | sw-calendar-almanac | Sacred Calendar & Almanac Generator | Software Tools & Gener | 15 | 3/3/4 | 2 | Layer date-verified feast and astronomical dates on the almanac, each with a small generated motif. |
| 113 | dg-040 | Planetary Hour Clock Face | Digital, Interactive & | 14.5 | 3/4/3 | 3 | Planetary hour ring as watch face or widget with day-ruler colour. |
| 114 | vr-negative-space-filler | Negative-Space Foliage Filler | Visual Richness & Hybr | 14.5 | 3/4/3 | 1 | Detect empty zones and fill with graded foliage or stars. |
| 115 | vr-large-format-tiling | Large-Format & Tiling Richness | Visual Richness & Hybr | 13 | 3/4/2 | 1 | Tiled A4/Letter print for a large floor circle or altar cloth. |
| 116 | vb-ref-03 | Black-Center Personalization Composer | VB:Tools | 14* | 5/5/4 | 3 | Black-centre composer: the empty centre holds the user's name, chart, sigil or own picture in exact inscription rings. |
| 117 | vb-ref-04 | Inscription-Band Stack Editor | VB:Tools | 14* | 5/5/4 | 3 | Inscription-band stack editor: ordered rings, each with sourced text, script, width, colour. |
| 118 | vb-ref-06 | Planetary Disc Forge (Saturn 3 → Moon 9) | VB:Tools | 14* | 5/4/5 | 3 | Planetary disc forge: n-gon inscription geometry per planet (Saturn 3 to Moon 9) with exact kamea. |
| 119 | vb-ref-10 | Density Dial — Maximalism with Legibility Guard | VB:Tools | 14* | 5/5/4 | 3 | Density dial 0 Void to 10 Scriptura with legibility guard that refuses unreadable text. |
| 120 | vb-ref-01 | Frame Foundry — Aperture Template Studio | VB:Tools | 13* | 5/4/4 | 3 | Frame foundry: arch, scalloped, ouroboros, cardinal-shrine frames with a true empty aperture. |
| 121 | vb-ref-05 | Seven-Satellite Micrography Circle Composer | VB:Tools | 13* | 5/5/3 | 3 | Seven-satellite micrography circle: large empty centre with seven planetary discs. |
| 122 | vb-ref-07 | Heptagram Correspondence Engine | VB:Tools | 13* | 5/5/3 | 3 | Heptagram {7/3} engine: rotate which planet is ascendant and watch panels, colours, kamea and weekday follow. |
| 123 | vb-ref-50 | Rotate the Heptagram — Interactive Instrument | VB:Experiences | 13* | 5/5/3 | 3 | Rotate the heptagram as an instrument: weekday, planet, angel, kamea and colour change together. |
| 124 | vb-ref-02 | Ouroboros Ring Weaver | VB:Tools | 13* | 5/5/3 | 2 | Ouroboros ring weaver: serpent body along any closed path. |
| 125 | vb-ref-11 | Gold-Foil, Enamel & Lapis Material Simulator | VB:Tools | 13* | 5/4/4 | 2 | Gold foil, enamel and lapis material preview on screen. |
| 126 | vb-ref-38 | Seven Planets, Two Densities — Minimal Disc / Maximal Circle | VB:Series | 13* | 5/5/3 | 2 | Seven planets at two densities: minimal disc and maximal plate from the same data. |
| 127 | vb-ref-52 | Density Dial Live — Before/After Exhibit Slider | VB:Experiences | 13* | 4/5/4 | 2 | Density dial live: before/after slider on one design with legibility meter. |
| 128 | vb-ref-31 | Density-Dial Colouring Edition — Same Design, Three Densities | VB:Products | 13* | 4/5/4 | 1 | Colouring edition at three densities from one design. |
| 129 | vb-ref-16 | Cardinal Shrine-Niche Composer | VB:Tools | 12* | 4/4/4 | 3 | Cardinal shrine-niche composer with sunrise/noon/sunset interiors. |
| 130 | vb-ref-54 | Planetary Disc Hour Timer & Meditation Light | VB:Experiences | 12* | 4/4/4 | 3 | Planetary disc hour timer: discs light in Chaldean order, current hour glows, name band shows. |
| 131 | vb-ref-08 | Architect Tarot Armature Builder | VB:Tools | 12* | 4/5/3 | 2 | Vertical armature (title cartouche, central figure zone, flanking columns) reused for Golden Serpent card plates. |
| 132 | vb-ref-15 | Corner Medallion & Instrument Swapper | VB:Tools | 12* | 4/3/5 | 2 | Corner medallion and instrument swapper. |
| 133 | vb-ref-42 | Heptagram Week — Seven Weekday Plates | VB:Series | 12* | 4/4/4 | 2 | Heptagram week: seven weekday plates, one shown each day. |
| 134 | vb-ref-51 | Deep-Zoom Micrography Reading Room | VB:Experiences | 12* | 5/4/3 | 2 | Deep-zoom reading room: pinch from full circle to single letters with transcript highlight. |
| 135 | vb-ref-49 | Step Into the Frame — AR Portrait Booth | VB:Experiences | 12* | 5/4/3 | 1 | AR portrait inside an ouroboros or inscription frame. |
| 136 | vb-ref-17 | Serpent-Scale & Acanthus Path Engine | VB:Tools | 11* | 4/4/3 | 2 | Serpent-scale and acanthus path engine: ornament that follows any path. |
| 137 | vb-ref-59 | Ouroboros Breathing Loop | VB:Experiences | 11* | 3/4/4 | 2 | Ouroboros breathing loop for meditation, slow and reduced-motion safe. |
| 138 | vb-ref-57 | Gold-Foil Reveal — Light-Sweep Animation Kit | VB:Experiences | 11* | 3/4/4 | 1 | Gold-foil light-sweep animation for plates. |

### B ideas: need data import first (83)

| # | id | title | cat | score | I/N/F | fit | how it works in this app |
|--:|---|---|---|--:|---|--:|---|
| 1 | vr-style-bible-measurable | Measurable Style Bible from Tony References | Visual Richness & Hybr | 22.5 | 5/5/5 | 2 | Import style_bible.json (28 palette entries, ratios, gold stops) as the plate style source. |
| 2 | ed-003 | Sacred Geometry Construction Lab (59 Constructions) | Education & Community | 21.5 | 5/4/5 | 2 | Construction course on the 59 constructions; needs the constructions JSON. |
| 3 | sw-qa-gate-validator | QA Gate Validator (G0–G5) | Software Tools & Gener | 21.5 | 5/4/5 | 2 | Run the on-device subset of the 21-criterion rubric on a plate and show PASS/CONDITIONAL/BLOCKED per gate. |
| 4 | ed-004 | Correspondences Without Collapse: Reading Rival Schemes | Education & Community | 21 | 5/5/4 | 3 | Course on reading rival schemes (Agrippa vs Picatrix vs GD) using the conflict groups. |
| 5 | sw-correspondence-explorer | Correspondence Graph Explorer | Software Tools & Gener | 21 | 5/5/4 | 3 | Graph browser over imported edges with epistemic-tag and conflict badges, joined to the app's mined books. |
| 6 | sw-layered-design-compiler | ARS SACRA Layered Design Compiler | Software Tools & Gener | 21 | 5/5/4 | 2 | Intent to correspondences to geometry to inscription to ornament to palette in one pipeline; needs motif dataset and schemas. |
| 7 | sw-geometry-playground | Sacred Geometry Playground | Software Tools & Gener | 20.5 | 5/3/5 | 3 | Replay the 59 constructions step by step on Canvas; needs geometry_constructions.json imported (classical ones can ship first). |
| 8 | ac-012 | Non-Toxic Palette Standard (Public) | Accessibility, Inclusi | 20.5 | 5/3/5 | 2 | Non-toxic palette standard embedded in the palette picker; needs pigment table import. |
| 9 | dg-028 | IIIF Deep-Zoom Witness Explorer | Digital, Interactive & | 20.5 | 5/3/5 | 1 | Deep-zoom witness explorer with annotation layers; needs IIIF data. |
| 10 | rd-014 | PD/CC0 Witness Image Pack (73) with Rights Manifest | Research & Data Produc | 20.5 | 5/3/5 | 1 | Bundle the 73 PD/CC0 witnesses with rights manifest. |
| 11 | sw-brief-builder-studio | Brief Builder Studio | Software Tools & Gener | 20.5 | 5/3/5 | 1 | Guided plate brief form emitting schema-valid JSON; needs brief_schema imported. |
| 12 | ed-001 | Ars Sacra Open Curriculum: The 28-Tradition Atlas Course | Education & Community | 20 | 5/4/4 | 2 | 28-tradition atlas course, one card per tradition; needs tradition summaries imported. |
| 13 | rd-028 | Geometry Constructions Library — 59+ Interactive | Research & Data Produc | 20 | 5/4/4 | 2 | Constructions library with step list, SVG and proof note. |
| 14 | rd-051 | Faceted Sacred Motif Search Engine | Research & Data Produc | 20 | 5/4/4 | 2 | Faceted search over motifs, witnesses and books. |
| 15 | hs001-b2-021 | Ornament Sprite Atlas — Roses/Acanthus/Instruments/Shrines | B2:Sprite-Sheet Orname | 20 | 5/4/4 | 1 | Ornament sprite atlas (roses, acanthus, instruments); needs generated or drawn asset import. |
| 16 | rd-013 | Witness Atlas — 308 Registered Witnesses | Research & Data Produc | 20 | 5/4/4 | 1 | Witness atlas map/timeline from 308 registered witnesses. |
| 17 | sw-motif-instance-registry | Motif Instance Registry | Software Tools & Gener | 20 | 5/4/4 | 1 | Each motif linked to a renderable vector instance with style and QA status. |
| 18 | bk-002 | Codex of Correspondences — Conflict-Preserving Atlas | Books & Publishing | 19.5 | 5/5/3 | 2 | Codex of correspondences with conflicts side by side. |
| 19 | vr-hybrid-armature-pipeline | Hybrid Armature Pipeline (flagship) | Visual Richness & Hybr | 19.5 | 5/5/3 | 2 | Exact armature drawn over a user-supplied painterly frame; frames need rights-cleared import. |
| 20 | ed-025 | IIIF Witness Explorer for Classrooms | Education & Community | 19.5 | 5/5/3 | 1 | Browse IIIF canvases for study; needs manifests. |
| 21 | hs001-b2-019 | Glyph Autopsy — Single-Letter Deep Dives | B2:X-Ray Auditor | 19.5 | 4/4/5 | 1 | Glyph autopsy: zoom one broken glyph and show the correct form. |
| 22 | ms-018 | Shared Sky, Different Maps | Wild, Speculative & Mo | 19.5 | 5/5/3 | 1 | Shared sky different maps: rival constellation maps; needs data. |
| 23 | rd-009 | Conflict Query API & Conflict Browser | Research & Data Produc | 19 | 4/5/4 | 3 | Conflict browser: claim A vs claim B with sources across 109 conflict groups. |
| 24 | sw-rival-schemes-compare | Rival Schemes Comparator | Software Tools & Gener | 19 | 4/5/4 | 3 | Side-by-side rival schemes (planet colours, double letters, sign colours), never merged; needs conflict groups imported. |
| 25 | ac-005 | Audio-Described Plate Library | Accessibility, Inclusi | 19 | 5/3/4 | 2 | Audio description for each plate and witness; needs text for the 73 witnesses. |
| 26 | hs001-b2-038 | Inscriptional Display Font Pack (OFL) | B2:Hybrid Pipeline Ops | 19 | 5/3/4 | 2 | Bundle OFL inscriptional display fonts; needs font import and licence record. |
| 27 | ms-039 | Book of Conflicts | Wild, Speculative & Mo | 19 | 4/5/4 | 2 | Book of Conflicts as an in-app reading. |
| 28 | rd-006 | Per-Record Rights & Provenance Ledger | Research & Data Produc | 19 | 4/5/4 | 2 | Per-record rights and provenance ledger shown on every imported item. |
| 29 | ac-020 | Plain-Language Sacred Art Guide | Accessibility, Inclusi | 19 | 5/3/4 | 1 | Plain-language layer for every motif; needs authored text. |
| 30 | hs001-b2-050 | Maximalism Metrics Dataset — References vs Ours | B2:Data & Standards | 19 | 4/5/4 | 1 | Measured style metrics (density, gold, rings) of references versus own plates. |
| 31 | sw-blazon-builder | Blazon Builder & Renderer | Software Tools & Gener | 19 | 4/5/4 | 1 | Write a blazon-style description of a plate and diff it against the render for QA. |
| 32 | sw-iiif-witness-viewer | IIIF Witness Viewer & Annotator | Software Tools & Gener | 19 | 5/3/4 | 1 | Deep zoom of PD witnesses with rights badges; needs IIIF manifests or bundled crops. |
| 33 | bk-008 | The Planetary Week — Seven-Day Prayer & Practice Journal | Books & Publishing | 18.5 | 4/3/5 | 3 | Planetary week: seven days of prayer and practice from sourced texts. |
| 34 | bk-005 | Seventy-Two Decans — Illustrated Field Guide | Books & Publishing | 18.5 | 5/4/3 | 2 | Decans field guide using verified cells. |
| 35 | bk-043 | Sacred Colour — A Palette Atlas | Books & Publishing | 18.5 | 5/4/3 | 2 | Sacred colour palette atlas from the colour-scale tables. |
| 36 | dg-035 | Geomancy Figure Caster | Digital, Interactive & | 18.5 | 4/3/5 | 2 | Geomancy caster with shield chart built step by step; needs geomancy tables with provenance from mined books. |
| 37 | dg-036 | Rune & Ogham Study Oracle | Digital, Interactive & | 18.5 | 4/3/5 | 2 | Rune and Ogham study oracle with corrected Ogham order; needs letter dataset. |
| 38 | rd-005 | Open Bibliography — 121-Book & Source Registers | Research & Data Produc | 18.5 | 4/3/5 | 2 | Open bibliography (121 books, 97 DOIs) searchable and joined to mined books. |
| 39 | sw-construction-animator | Construction Proof Animator | Software Tools & Gener | 18.5 | 4/3/5 | 2 | Same construction data exported as animated GIF/MP4/SVG with citation caption. |
| 40 | ac-019 | Accessible Dataset Explorer | Accessibility, Inclusi | 18.5 | 5/4/3 | 1 | Screen-reader-first explorer for the motif dataset. |
| 41 | bk-007 | Oracle of Motifs — 56-Card Correspondence Deck | Books & Publishing | 18.5 | 5/4/3 | 1 | Oracle of motifs cards from the motif dataset. |
| 42 | ed-051 | Sacred Art in the Feed: Ars Sacra Daily (Muse Feed / Newsletter) | Education & Community | 18.5 | 4/3/5 | 1 | Daily/weekly digest card: motif, construction, one conflict table. |
| 43 | rd-018 | Ornament Plate Library — PD Vector Redraws | Research & Data Produc | 18.5 | 5/4/3 | 1 | Vector redraws of PD ornament plates; needs the redraw library. |
| 44 | rd-054 | Citation Generator — BibTeX/CSL/DOI-Ready | Research & Data Produc | 18.5 | 4/3/5 | 1 | One-tap citation for any motif, witness, book or construction. |
| 45 | dg-038 | Tarot Correspondence Explorer | Digital, Interactive & | 18 | 4/4/4 | 3 | Tarot correspondence explorer: tap a Golden Serpent card, see motifs and rival attributions; needs motif and card data linked. |
| 46 | ed-005 | Decans, Mansions & 72 Triads Studio Course | Education & Community | 18 | 4/4/4 | 3 | Decans, mansions and 72 triads study module using verified cells and generated triads. |
| 47 | rd-004 | Decan & Delatte Verified-Cells Dataset | Research & Data Produc | 18 | 4/4/4 | 3 | Decan and Delatte verified-cells dataset as a browsable grid. |
| 48 | rd-034 | Sacred-Art QA Rubric Suite (Executable) | Research & Data Produc | 18 | 4/4/4 | 2 | Executable QA rubric loaded from qa_rubric.json. |
| 49 | bk-029 | Sourcebook: 121 Books & Where to Find Them | Books & Publishing | 18 | 4/4/4 | 1 | Sourcebook of 121 books and where to find them. |
| 50 | dg-004 | Pocket Shrine AR Alcove | Digital, Interactive & | 18 | 4/4/4 | 1 | AR pocket shrine alcove showing PD icons; needs witness images. |
| 51 | dg-053 | IIIF Comparative Cabinet | Digital, Interactive & | 18 | 4/4/4 | 1 | Side-by-side comparison of one motif across traditions; needs IIIF crops. |
| 52 | ms-021 | Calendar of Many New Years | Wild, Speculative & Mo | 18 | 4/4/4 | 1 | Calendar of many new years; needs calendar data. |
| 53 | rd-016 | Deep-Zoom Witness Viewer (IIIF) | Research & Data Produc | 18 | 4/4/4 | 1 | Deep-zoom viewer for PD witnesses. |
| 54 | sw-correspondence-pathfinder | Correspondence Pathfinder | Software Tools & Gener | 17.5 | 4/5/3 | 3 | Find sourced paths planet to metal to colour to motif, showing each edge's tag, source and rivals. |
| 55 | bk-040 | The Conflict Book — Rival Schemes, Side by Side | Books & Publishing | 17.5 | 4/5/3 | 2 | Conflict book: rival schemes as a reading. |
| 56 | rd-050 | Graph Explorer — Rival Schemes Side-by-Side | Research & Data Produc | 17.5 | 4/5/3 | 2 | Select a node and see rival schemes side by side. |
| 57 | rd-053 | Semantic Search with Conflict-Aware Ranking | Research & Data Produc | 17.5 | 4/5/3 | 2 | Search returning rival claims together instead of one ranked answer. |
| 58 | sw-motif-browser | Motif Dataset Browser | Software Tools & Gener | 17.5 | 4/2/5 | 2 | Faceted search over motifs by tradition, class and rights status; needs motif dataset import (rights-filtered). |
| 59 | sw-seal-trace-verifier | Seal & Pentacle Trace Verifier | Software Tools & Gener | 17.5 | 4/5/3 | 1 | Overlay traced seals on PD facsimile images; needs witness images and rights manifest. |
| 60 | rd-012 | Offline-First Dataset Pack (SQLite + WASM) | Research & Data Produc | 17 | 4/3/4 | 3 | Offline dataset pack (SQLite) imported into Room: the mechanism that unlocks every B idea. |
| 61 | bk-012 | Calendar of Correspondences — Perpetual Wall Calendar | Books & Publishing | 17 | 4/3/4 | 2 | Calendar of correspondences with date-verified entries. |
| 62 | ed-016 | 365 Days of Motifs — Daily Post Engine | Education & Community | 17 | 4/3/4 | 2 | 365 days of motifs: one daily motif card with tradition, function, restraint note. |
| 63 | sw-colour-correspondence-auditor | Colour Correspondence Auditor | Software Tools & Gener | 17 | 3/5/4 | 2 | Check a plate's colours against a chosen scheme; list matches, rivals and unattested colours. |
| 64 | sw-learning-tutor | Traditions & Geometry Learning Tutor | Software Tools & Gener | 17 | 4/3/4 | 2 | Lessons and quizzes from constructions, rival schemes and verified datasets. |
| 65 | dg-037 | I Ching Hexagram Studio | Digital, Interactive & | 17 | 4/3/4 | 1 | I Ching hexagram studio with PD translation text; needs text import. |
| 66 | rd-029 | Girih, Knotwork & Wallpaper (17/17) Construction Pack | Research & Data Produc | 17 | 4/3/4 | 1 | Girih, knotwork and wallpaper construction pack with proofs. |
| 67 | bk-054 | Bilingual Editions — Facing-Page Script & Translation | Books & Publishing | 16.5 | 4/4/3 | 2 | Bilingual facing-page editions of texts in the app. |
| 68 | dg-031 | Sounding Inscriptions | Digital, Interactive & | 16.5 | 4/4/3 | 2 | Tap an inscription band to hear a recorded reading with transliteration; needs recordings. |
| 69 | rd-030 | Compass-and-Straightedge Step Player | Research & Data Produc | 16.5 | 4/4/3 | 2 | Compass-and-straightedge step player compiled from construction steps. |
| 70 | sw-divine-name-lexicon | Divine Names & Inscription Lexicon | Software Tools & Gener | 16.5 | 4/4/3 | 2 | Lexicon of attested names with witness, script, handling flags; export gated by pending decision 9. |
| 71 | bk-032 | Decan Oracle — 36 Cards of the Faces | Books & Publishing | 16.5 | 4/4/3 | 1 | Decan oracle cards from verified cells (study use). |
| 72 | dg-013 | Scribe's Apprentice — Calligraphy Game | Digital, Interactive & | 16.5 | 4/4/3 | 1 | Trace letterforms scored against historical ductus; needs PD reference paths. |
| 73 | rd-015 | Witness Comparison Lightbox — Rival Variants | Research & Data Produc | 16.5 | 4/4/3 | 1 | Variant witness lightbox (e.g. Alciato 1548 vs earlier). |
| 74 | rd-021 | Initials, Drop Caps & Inscription Plates | Research & Data Produc | 16.5 | 4/4/3 | 1 | Historically grounded initials and drop caps for the reader mode; needs plate sources. |
| 75 | sw-historical-pigment-palettes | Historical Pigment Palette Builder | Software Tools & Gener | 16.5 | 4/4/3 | 1 | Palette picker annotated with historical pigment, hazard and non-toxic equivalent from the lab's table. |
| 76 | sw-decan-cell-browser | Decan & Figure Cell Browser | Software Tools & Gener | 16 | 3/4/4 | 3 | 36 decans by three rival streams grid; empty witness cells shown as empty; needs verification records imported. |
| 77 | rd-024 | Magical Alphabets Open Font — PD-Sourced | Research & Data Produc | 16 | 4/5/2 | 2 | Theban/magical alphabets as vector glyphs transcribed from PD witnesses, rivals kept. |
| 78 | sw-book-locator-explorer | Book & Source Locator Explorer | Software Tools & Gener | 15.5 | 3/2/5 | 2 | 121 book locators and 97 DOIs cross-linked to the app's 400+ mined books by title. |
| 79 | ac-030 | Diaspora Language Packs | Accessibility, Inclusi | 15.5 | 4/3/3 | 1 | Inscription packs in community languages; needs verified texts. |
| 80 | bk-046 | Runes & Ogham — Letterform Atlas (Corrected) | Books & Publishing | 15.5 | 4/3/3 | 1 | Runes and Ogham letterform atlas with corrected order. |
| 81 | dg-041 | Ambient Shrine Screensaver | Digital, Interactive & | 15.5 | 3/2/5 | 1 | Ambient shrine screensaver of PD witnesses with captions; needs rights-cleared images. |
| 82 | rd-027 | Rune / Ogham / Coelbren Glyph Font with Rivals | Research & Data Produc | 14.5 | 3/4/3 | 1 | Rune/Ogham/Coelbren glyph tables with rival orders. |
| 83 | bk-045 | Geomancy & Divination History — Illustrated Primer | Books & Publishing | 13.5 | 3/3/3 | 1 | Geomancy history primer. |

(* = VB-001 scale, max 15.)


## 3. Implementable rules, algorithms, parameter tables and datasets

Status words are the lab's own. "verified" = the lab says attested in a named source or measured; "rival" = attested forms conflict, all kept; "unattested" = not verified, left empty; "spec" = written specification, not yet shown on a physical proof (the lab's gate G4 physical proof is BLOCKED for every product). Epistemic tags in brackets are the lab's.

| # | Item | Where (file, heading) | What it states | Lab status | How the app can use it |
|--:|---|---|---|---|---|
| S1 | 12 micrography fill algorithms | reports/research_atlas/02_SCRIPTS_MICROGRAPHY.md, 10.2 | (1) contour-follow along an offset silhouette path, break only at word boundaries, never stretch glyphs; (2) silhouette scanline fill, justify by word spacing only; (3) grid-intext (Tier 0 only); (4) distance-transform tonal fill; (5) negative-space reserve cartouche; (6) scale-layered calligram; (7) skeleton calligram; (8) radial/petal yantra installation; (9) hieroglyph quadrat packing; (10) band/frame text with corner breaks; (11) spiral/labyrinth fill (joining scripts: radius at least 6 x x-height); (12) weave-constrained. Each emits a reading-order map. Divine names never upside-down: split into upright arcs | spec; shaped fill for Arabic/Hebrew/Greek/Latin implemented in generator v3/v4 and crop-verified (wave4/05) | Build 1, 2, 10, 11 first (contour, scanline, band, spiral); store the reading-order map next to each plate; Arabic/Syriac/Mongolian as whole word runs only |
| S2 | Shaping tiers 0 to 4 and bidi rules | 02, section 8 | Tier 0 default shaper (Latin, Greek, Armenian, Georgian, Coptic, Ethiopic, runic); Tier 1 mark-heavy (Hebrew niqqud, polytonic Greek, Thai, Vedic); Tier 2 joining RTL (Arabic, Syriac, Mongolian): no letter-spacing, no per-letter path placement, no string reversal; Tier 3 reordering abugidas: never split clusters; Tier 4 2-D systems need their own layout engine. Store logical order, NFC, no presentation-form codepoints; HarfBuzz shapes, a bidi implementation orders runs; "if a script is not in a tested shaper+font pair, it does not ship" | [empirical/technical], spec | One script-router table in the Compose engine mapping script to tier to allowed ops; refuse illegal ops at compile time; Android's text stack is HarfBuzz-based so the rule is about placement, not shaping |
| S3 | Inscription intake record and gate G0 | 02, 10.1 | Per inscription: tradition, ISO 15924 script, BCP 47 language, hand, source edition and image, logical-order string, transliteration scheme, translation with named translator, direction, closed/sensitive flag. "No record, no inscription" | spec | The source-id gate (draft item 5) can carry exactly these fields |
| S4 | Automated glyph QA list | 02, 10.3 | .notdef scan, presentation-form scan, NFC with variation selectors kept, join-break detection, bidi sanity, mark clipping at final size, legibility floors, outline diff, confusables (Hebrew finals only word-final, Greek final sigma, Ogham order B-L-F-S-N). Human specialist reader sign-off "never designer alone, never AI" | spec | Debug audit (draft item 7) plus a "reader ticked" flag stored per Hebrew/Arabic string; the app must show unticked strings as unproofed |
| S5 | Open fonts per script with honest limits | 02, section 9 | About 26 script/hand rows: Amiri, Scheherazade New, Noto families, Frank Ruhl Libre, EB Garamond, Cardo, Junicode etc. all OFL (verify per release). No adequate open font for thuluth, diwani, maghrebi, shikasteh, square kufic, micrography semi-cursive Hebrew, Khom Thai, Raniana, ume. Rule: stop and route to commissioned calligraphy, never approximate and label as the real hand | verified at research date; "coverage is not correctness" | Font specimen screen (my idea M43); "withheld: no adequate font" state instead of a fallback face. Note: the lab's "28 scripts table" was not located as one table; section 8 tiers and section 9 rows are what I read |
| S6 | 53 styles as parameter vectors | research_atlas/05_STYLES.md, section 1 and S1 schema | A style = palette roles x line logic x composition armature x ornament engine x figure canon x space model x material/light. JSON schema with vector (density 0 to 1 and more), palette hex, generator rules, prompt module, negative. Rules: blend by layer with a stated reason; one ornament engine per layer or zone; `gold_mode: field / modeled / mosaic / line`; figure canons not interchangeable | [speculative system proposal over historical records] | Style chooser for the ornament kit (Insular interlace, girih, Gothic tracery, Byzantine, Mamluk...) keyed by tradition of the text being shown; ignore prompt modules (BYOK blocked) |
| S7 | Style bible measured parameters | syntheses/STYLE_BIBLE.md, sections 2 to 11 (same text as visual_bar/02) | 28-colour palette with hex and CMYK; gold ramp stops 0.00 #43301C, 0.18 #6F4C2B, 0.38 #AE8148, 0.55 #E8BD73, 0.68 #F2C758, 0.80 #BC9035, 1.00 #543A23, at least 4 value steps, specular at 55 to 70% across the form, shadows warm; target ratios (maximal: void 25 to 40%, gold 30 to 45%, lapis 8 to 18%, vermilion family 6 to 14%); line weights as fractions of canvas short side (hairline 0.0015W ... hero outline 0.008W); corner medallion diameter 0.16 to 0.20W; centre void diameter 0.28 to 0.45W; knotwork repeat 0.03 to 0.045W; starfield 200 to 800 points; grain 4 to 8%; vignette -12%; cap heights micro 0.012 to 0.02W, ring 0.025 to 0.04W, title 0.05 to 0.075W; thumbnail test (128 px must read gold form + black centre + one accent) | measured from the owner's 8 reference images by PIL sampling; the lab itself warns hue buckets are crude (the vermilion bucket includes warm browns) | Adopt as design tokens in the ornament kit; thumbnail test as an automated check on exported plates; never ship the reference images |
| S8 | Frame grammar for the five formats | STYLE_BIBLE.md section 4 | Rectangular maximal (hairline rule, knotwork band 2.5 to 4% of width, corner medallions, cusped arch with 5 to 7 cusps, paired columns, sphinx pair at about 1/4 height, acanthus frieze); arched scene (parchment margin 2 to 3%, lapis border 5 to 7%, knot medallions at N/E/S/W midpoints overlapping the arch); circular diagram (2 to 4 outer rings, void 28 to 45%); garment seal (ouroboros outer ring, four shrines breaking the ring, laurel lower half); tarot (bleed, cartouche bottom 14 to 16% of height) | measured from references | Frame foundry templates (vb-ref-01) and the Golden Serpent card plate (vertical armature, cartouche at bottom) |
| S9 | Aedicule / shrine frame grammar | research_atlas/08, specs C | Module D = column diameter; predella 0.5 to 1.0 D inscription band, pilaster 1 D, entablature 0.25 x column, pediment options, spandrel motifs, niche types, wings 0/2/4 with states, pinnacles 0 to 7; inscription slots (predella, frieze, architrave, spandrels) real text only; orders from a table, not eyeballed | spec; proportions must carry source and unit | Parametric temple frame around any plate; the shrine device as a cardinal marker |
| S10 | Emblem page compiler and symbol validators | research_atlas/01, 10.2 and 10.3 | EmblemPage with locked slots motto / pictura / subscriptio, each with its own provenance; validate_cluster (identity needs at least 2 attributes or unique companion or inscription), validate_set (mixed sets), validate_count, validate_tincture, validate_enclosure, validate_colour_claim (culture+period+occasion required, no global lookup), validate_flags (harmful allegory blocked outside critical mode; restricted or living-tradition forms need acknowledgement) | spec | Tarot card plate = emblem page; identity validator stops mislabelled figures in generated diagrams |
| S11 | Symmetry law | STYLE_BIBLE.md section 7; qa_rubric QA-SYM-01 | Architecture and armature strictly bilateral or radial; life (serpent head, figure, flame) deliberately asymmetric; tolerance 0.1% of canvas or asymmetry declared. Lab prototype measured 90-degree mean difference 1.061/255 | measured | Seeded asymmetry only in the "life" layer (vr-symmetry-with-variation); symmetry test in unit tests |
| S12 | 10-layer stack | STYLE_BIBLE.md section 10 | 0 void ground, 1 cosmic field, 2 architecture, 3 exact armature, 4 inscription bands, 5 figures/flora, 6 props, 7 frame system, 8 light effects, 9 texture finish. Layers 3 and 4 and all text, kamea and sigils always exact vector | spec | Compose layer order; layers 3 and 4 never touched by raster effects |
| S13 | QA rubric, 21 criteria, 6 gates | data/schemas/qa_rubric.json | G0 intake (INT-01 brief schema valid, INT-02 profile), G1 evidence (PROV-01 per-motif provenance 100%, PROV-02 rival schemes preserved, ATTR-01 attribution), G2 geometry/text (GEO-01 operative geometry exact, GEO-02 operative vs ornamental labelled, GLYPH-01 real text correct sequence, GLYPH-02 companion, LEG-01 legible at final scale), G3 composition (SYM-01, COH-01, COL-01), G4 medium (FAB-01, FAB-02 physical proof, LEG-02, SAFE-01), G5 release (PROV-03 hashes, ATTR-02 AI/simulation disclosure, RIGHTS-01 zero unknown rights, FILE-01). Severities blocker/major/minor | schema parse-verified; every product in the lab: G0 and G2 PASS, G1/G3/G5 CONDITIONAL, G4 BLOCKED | On-device subset: INT-01, PROV-01/02, ATTR-01/02, GEO-01/02, GLYPH-01/02, LEG-01, SYM-01, COL-01, RIGHTS-01. FAB/SAFE gates do not apply to a screen app but apply to printed exports |
| S14 | Density dial and legibility guard | reports/sprint1_partial/07_DENSITY_DIAL.md, sections 2 to 4 | One scalar 0 to 10 drives bands active, centre disc (0.44 R at 0, 0.37 at 5, 0.30 at 10), micrography size (34 / 24.5 / 15 px at 2400), ornament field. Named stops 0 Void, 2 Diagram, 5 Inscribed, 8 Maximal, 10 Scriptura. Guard: cap height at declared print width >= 1.6 mm PASS, 1.0 to 1.6 WARN, < 1.0 BLOCK (1.0 mm about 4 pt). Reflow capped at 1.7 x. Band without citation cannot be added. Density 10 is BLOCK at 8 in and PASS at 16 in | prototype visually verified by the lab; cap-height ratios (Latin/Greek 0.70, Hebrew 0.66, Arabic 0.52 of em) are disclosed approximations needing a physical print test | The dial exactly as specified; brief-schema mapping 0-2 calm, 3-5, 6-8, 9-10 maximal hero plate. Correction to draft item 2 (section 9) |
| S15 | Golden Dawn 22-path colour scales | research_atlas/11, 5.2 (source: 777 table I columns XV to XVIII) | Full 22-row table King / Queen / Prince(Emperor) / Princess(Empress) names, e.g. path 11 Aleph Air: bright pale yellow / sky blue / blue emerald green / emerald flecked gold; path 32 Tav Saturn: indigo / black / blue black / black rayed blue; plus 31-bis Spirit and 32-bis Earth. Minutum Mundum convention (Queen for spheres, King for paths) is the familiar printed Tree: a generator must name the composite. Princess "flecked / rayed" is a texture instruction: flecked(base, fleck, seed, 0.18), rayed(base, ray, 24), quartered | names verified complete (wave2/07); hex values in 14_QABALAH 11.2 are the lab's own interpretation, tagged speculative | Store names as data, hex as a replaceable rendering; seeded fleck/ray primitives; scale chooser |
| S16 | Tree of Life generator parameters | research_atlas/14, 11.1 | 1000 x 1400 canvas, node centres (Keter 500,140; Chokhmah 780,300; Binah 220,300; Chesed 780,560; Geburah 220,560; Tiferet 500,700; Netzach 780,940; Hod 220,940; Yesod 500,1080; Malkhut 500,1280; Da'at 500,430), node radius 78; variants golden_dawn, kircher_1653, ari, gra, fludd_palm; attribution schemes; daat_mode (4); validation rules: ari or gra variants block the tarot overlay, thoth scheme swaps paths 15/28 and shows a conflict badge, counted Da'at modes show exactly 10 counted nodes, every render embeds lineage + scheme + scale | positions "chosen for legibility" [computational, speculative]; Kircher-faithful proportions not transcribed; Ari letter-to-edge assignment flagged for verification | Tree screen coordinates and the validation rules as written |
| S17 | Gematria calculator with test vectors | 14, 11.3 | Maps standard, finals-standard, gadol, katan, siduri, atbash, albam, milui (spelling table user-visible and overridable). Test vectors: shalom 376 / gadol 936 / katan 16 / siduri 52 / atbash 112 / albam 93; ahavah 13; echad 13; YHVH 26; chai 18; emet 441; Tetragrammaton milui fillings Av 72, Sag 63, Mah 45, Ban 52 by spelling choice. No "your number means" copy | spec with known answers | Unit tests for the app's gematria; cross-link to words of equal value in mined texts |
| S18 | Planetary day / hour / election layer stack | 11, section 9 | Day ruler; unequal hours (daylight/12, night/12) in Chaldean order Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon, first hour = day ruler, day starts at sunrise; worked check Sunday hours Sun, Venus, Mercury, Moon, Saturn, Jupiter, Mars, Sun and +3 shift gives Monday; then Moon condition, planet dignity (Lilly points), ascendant, mansion/decan/star, aspects. Record stores zodiac, hours, houses, ephemeris source and epoch; output a ranked window list with rule-by-rule pass/fail; weights are the lab's [speculative] and must be exposed | historical rules cited; ranking weights speculative | Election finder UI shows each rule pass/fail; no single power score (M9) |
| S19 | Double-letter planet rival | 11, 5.3 | Yetzirah (Kaplan): Beth Saturn, Gimel Jupiter, Daleth Mars, Kaph Sun, Peh Venus, Resh Mercury, Tav Moon. GD: Beth Mercury, Gimel Moon, Daleth Venus, Kaph Jupiter, Peh Mars, Resh Sun, Tav Saturn. "Irreconcilable as one table, both attested" | verified rival | Field double_letter_scheme in the app; any untagged "ancient Hebrew planetary letter" claim rejected |
| S20 | Decan collation | wave3/04 and wave4/04 (grep only) | Picatrix 36/36, Agrippa 36/36, Liber Hermetis names 36/36, figures 34/36; image cells 106/108 (98.1%); every row rival by design; two cells witness-empty (Leo II Zachor, Pisces III Piatris), verified absent, never to be filled from Picatrix/Agrippa | cells verified; rows rival; 2 unattested | Decan browser with empty cells shown as empty |
| S21 | Behenian glyphs, eyes-on | wave5_partial/04, section 1 | 15/15 traced from Agrippa 1533 p.CXCVII (correction: p.197, not 196) and 1651 pp.321 to 323; editions differ at Algol (3 vs 4 hash strokes), Cauda ursae (terminal circle absent in 1651), Cor Scorpii (pendants). Declare edition per artwork; 1531 quarto not eyes-on; Kircher set unattested, lab recommends dropping the attribution | 15/15 verified per edition; Kircher unattested | Seal glyph drawn from trace vectors with an edition badge; never a modern redraw unlabelled |
| S22 | Enochian letters, eyes-on | same file, section 2 | 21/21 from Sloane 3188 f.104 (RTL layout) and Sloane 3189 r.57 (LTR layout); sequence Pa, Veh, Ged, Gal, Or, Un, Graph, Tal, Gon, Na, Ur, Mals, Ger, Drux, Pal, Med, Don, Ceph, Van, Fam, Gisg; neither facsimile has the dot on Pal or on Gon; 3188 has an extra duplicate mark above Veh (not a 22nd letter); angelic origin is Dee's attribution [ritual] | glyph shapes verified; names/order rival | Same rule: witness and direction declared, no later redraw |
| S23 | Delatte Hygromanteia seals | same file, section 3; data/verification_records4.json | 24 seals, Delatte 1927 pp.19 to 20, 12 per page row-major, numbering is modern editorial; Harley 5596 f.31r array order differs (rival, low-resolution, per-seal tracing unattested) | 24/24 verified from the plate (US public domain, 1927); Harley rival | Seal study cards with plate crop only if rights manifest allows |
| S24 | 72 triads | data/triads72.json | Derived column-wise from consonantal Exodus 14:19, 20 (reversed), 21 of the Westminster Leningrad Codex; checks #1, #37, #72 pass; angel suffix layer (-iah / -el) is "rival/later", the "angel_mechanical" spelling is mechanical, not attested | derivation verified; angel layer rival | Show the Hebrew triad; show angel names only as "mechanical, not attested" or from a named edition |
| S25 | Toxic pigment to equivalent table | wave1/08, 2.1 | 17 rows: ultramarine PB29, azurite to cerulean hue PB35/36 or phthalo PB15, vermilion to pyrrole red PR254, lead white to titanium PW6, orpiment to bismuth vanadate PY184, realgar to PO73, verdigris to viridian PG18 or phthalo PG7/36, red lead to PR254 + PR101, chrome yellow to PY184/PY74, cadmium to PR254/PO73/PY184/PY74, cobalt, Egyptian blue, iron oxides kept (PY43, PBr7, PR101), blacks, madder/indigo to PR122/PV19/PB66, gold as separate products. "Hue" on a label means substitute | [empirical/historical]; "appearance and safety substitutions, not conservation reconstruction"; drawdown swatches required | Material notes under any colour used in a "making" instruction (ink, pigment, dye); safety first |
| S26 | Gamut findings | wave5_partial/05, section 2; wave4/05 | Lapis #1B2A6B and #111C47 and ink fail uncoated: printed deltaE00 16.1, 18.6, 15.3; no redesign prints closer than the naive conversion (negative result); lifted palette #6664A3 / #5A67A8 / #6F6A61 is stable (deltaE00 <= 2 round trip); vivid azure alternative is a different colour family; coated stock deep lapis still deltaE00 6.4; trap: pasting the soft-proof hex double-converts and prints worse | measured with LittleCMS; owner choice among four options pending | Screens unaffected. Printed exports: warn when lapis_core is used for print, offer the lifted palette |
| S27 | Hatching algorithms | research_atlas/03, spec A | coverage c = T^gamma; parallel pitch = clamp(w/c); cross-hatch layers at 0, +60, -60 degrees with thresholds .05 / .38 / .68; burin width w(t) = wmax sin(pi t)^0.7; stipple density lambda = lmax T^1.5, dot radius 0.08 to 0.25 mm; woodcut black ridge >= 0.4 mm; rotate hatch >= 15 degrees from halftone angle | [mathematical], spec | Monochrome and colouring-page export with engraving tone |
| S28 | Grid presets and type scale tokens | research_atlas/06, spec A and B | canon_ninths (inner W/9, top H/9, outer 2W/9, bottom 2H/9), canon_twelfths, swiss 6 x 8, radial_wheel sectors 7/12/22/36 with centre radius 18 to 25% R; book type scale base 10 pt ratio 1.25 (caption 8 to display 24.4), leading 14 pt | spec | Reader-mode page layout and wheel layouts |
| S29 | Math generator pack | research_atlas/07, 15.1 | frieze7, uniform_tilings11 + Laves duals, einstein hat / spectre, hyperbolic tiling {p,q}, with CI assertions (group invariance 1e-9, vertex angle sums, no overlaps); exact parameters kept as expressions; every output carries exact-or-approximate + error + symmetry group; phi preference empirically negative, phi off by default with warning | spec | Frieze/wallpaper tilers with built-in invariance tests |
| S30 | Ratio-to-design mappings and copy law | research_atlas/09, spec A | cents = 1200 log2(ratio); ring radii r_n = r0 x ratio_n; Lissajous a:b = interval, detune 2 to 6 cents precession 1/abs(f1-f2) s; comma wedge 23.46 c; copy law: measured = number + method + source; symbolic = tradition + era; speculative = labelled; never "heals / repairs / activates" as fact | [mathematical]; copy law is a rule | Sonified geometry and bell synth, each with a source line |
| S31 | Name register and respect gate | research_atlas/13, spec A to D | One row per name per witness (script, transliteration scheme, gloss with named translator, enumeration set with rival sets, witness locus, handling: pronounce / erase_dispose / transmission_status); no row without witness or declared modern invention; ring name count must equal enumeration claim (99 / 72 / 108) or be labelled an excerpt; respect_gate = pre-export checklist; transliteration schemes never mixed in one product; round-trip tests where reversible | spec | Export gate dialog (M31); name list screens with handling flags |
| S32 | boundary_guard / closed material | research_atlas/17, boundary lines and table | "Closed" (record that the restriction exists and stop): Aboriginal Australian designs (no generation module), moko/tatau, Egungun and Ifa imitation, Ethiopian tabot never depicted, Shinto honden contents, Golden Stool as a logo, goshuin and ofuda not to be fabricated. Fusion labelled; living-tradition attribution stamp; pseudo-script detector pre-generation | rule | Acceptance rules in section 5 |
| S33 | 59 geometry constructions | data/geometry_constructions.json | Typed parameters, steps, symmetry, generator notes, historical status per item (Euclid I.1, vesica, Seed of Life, pentagon and golden section, heptagon approximate, girih tiles, 17 wallpaper groups, knotwork breaks, spirals, Sri Yantra numeric construction, muqarnas, zellige, Kufic grid...) | JSON parse-verified; "approximate" and "modern" flags kept per item | Geometry playground; label approximations (heptagon, squared circle) |
| S34 | Wallpaper 17/17, Arabic shaping, CMYK | wave3/05 via wave3 synthesis | 17 groups closure-verified, seam difference 0.0 for 12 groups (hex groups at most 0.79 px rounding); Arabic "النور والحق" 11 glyphs, 0 .notdef, 6 contextual forms, crop-verified; ring phrases are rigid units | verified by lab | Test strings for the app's Arabic ring placement |
| S35 | Hybrid pipeline | syntheses/HYBRID_PIPELINE.md, section 2 | pictorial plate with reserved blank zones, ray-cast registration of the reserved disc, exact armature at final resolution, composite with grain (sigma about 5.5, unsharp on plate only, never on text), export. Hosted image model is not FOSS: must sit behind BYOK, decision 6 pending | proven by the lab at about 3.9/5 against references; none production-releasable | The app keeps only the "exact overlay on a user-supplied picture" half; no in-app generation |

## 4. Verified versus open, conflicting, quarantined

The app must carry the lab's three-way vocabulary (verified / rival / unattested) as data on every record, so an open item is never rendered as settled.

### 4.1 The lab marks these verified or complete
- 22-path Golden Dawn colour scales (all four scales, names) from 777 columns XV to XVIII (record "22-path GD colour table").
- Behenian glyph shapes 15/15, edition-specific (Agrippa 1533 p.197; 1651 pp.321 to 323).
- Enochian glyph shapes 21/21 in two Sloane witnesses, with direction declared per witness.
- Delatte Hygromanteia seals 24/24 from the 1927 plate.
- 72 triads generated from Exodus 14:19 to 21 (derivation only).
- Liber Hermetis decan figures 34/36 plus two verified absences; decan image cells 106/108.
- Picatrix, Agrippa and Liber Hermetis names filled 36/36 each (streams still rival).
- Agrippa II.52 locus correction; wallpaper 17/17; Arabic shaping via outlines; 59 constructions (parse-verified); QA schemas (parse-verified).
- Record totals in verification_records4.json: 88 records, 45 verified, 41 rival, 2 unattested.

### 4.2 Open, rival, conflicting or unattested (never present as settled)
- Rival (41): 36 decan row collations; 72 angel names (-iah / -el layer; the file's "angel_mechanical" strings are mechanical spellings); Enochian letter names and order (Fam/Fan, Veh C/K, Ged G/J, Van U/V); sign-to-colour scheme (Agrippa gives houses, not signs, and de Laurence's 1913 gloss is the interpolation); 99 Names enumeration; Harley 5596 seal order versus Delatte.
- Unattested (2): the Kircher Behenian set (no locus in three waves; lab recommends dropping the attribution, decision pending) and the two witness-empty Liber Hermetis figures.
- Still owed by the lab: 1531 quarto Behenian forms eyes-on; high-resolution Harley f.31r; Gundel's Latin for production-grade decan citation; attested angel-name spellings from a named edition; Kircher Tree endpoints (not plate-transcribed); Ari-variant letter-to-edge assignment (flagged); Ch.17 object-level verification; witness-owed motifs (1,463 in dataset v3, 486 entities after v4 burn-down) and a rights default of unknown_do_not_publish on most records (1,949 of 2,178 in v2).
- Conflicting records inside the lab: the atlas gap list (Ch.11) says Agrippa I.44 / I.49 direct verification is open, while wave4 report 04 says the I.49 Latin houses-versus-signs question is closed. Treat as open until the owner or a later wave settles it.
- Conflicts the app must show as pairs: planet colour (Agrippa, Key, GD King, GD Queen); planet metal; double letters (Yetzirah vs GD); Heh/Tzaddi (GD vs Thelema); Emperor/Empress vs Prince/Princess names; quarters (GD, Enochian tablet, Solomonic, Wiccan); Kerubim; water triplicity rulers; implement materials; sign colours; term/face tables; election frames (tropical/sidereal, unequal/equal hours, house systems).
- Speculative by the lab's own tag: hex values for the Tree colour scales; Tree node coordinates; election ranking weights; ratio-to-design and sonification mappings; all style prompt modules; the 144 speculative ideas in the register.
- Quarantined or negative: golden-ratio universal preference (measured negative, phi off by default with warning); frequency and solfeggio claims (quarantined in the brief, per the earlier plan); efficacy claims of any kind; Kircher Behenian set; reference-image lettering (pseudo-text and misspellings such as OMIUM, VIVENRA, SVPERRIORA, truncated divine names, mirrored Jupiter glyph); the four foundation PNG studies (pseudo-text, direction only).
- Production status: nothing is production-releasable; G4 physical proof blocked for all 14 product families; CMYK/PDF-X self-verified only; lapis fails uncoated gamut; 7 generator hard blockers partial.

## 5. Disciplines and boundary guards as app acceptance rules

Each rule is written so it can become a test or a release checklist line.

1. AR-01 No invented script. Every string drawn as an inscription carries a source id; a string without one throws at compose time; abstract ornament never resembles letters.
2. AR-02 Shaping honesty. Any script/font pair not tested on the exact string shows "withheld" instead of drawing; Arabic, Syriac, Mongolian are placed as whole runs; no letter-spacing or per-glyph path placement on joining scripts; Hebrew on a ring reads counter-clockwise in logical order; Hebrew finals only word-final.
3. AR-03 Hand honesty. Where the lab records no adequate open font (thuluth, diwani, maghrebi, shikasteh, square kufic, micrography semi-cursive Hebrew, Khom Thai) the app says so and does not approximate and label it as the real hand.
4. AR-04 Proofreading. Hebrew and Arabic strings show an "unproofed" badge until the owner (or a reader) ticks them; the tick is stored per string.
5. AR-05 Epistemic tags never collapse. Each correspondence shows one tag (empirical, mathematical, historical, symbolic, ritual, speculative); a card never shows two tags merged.
6. AR-06 Rivals side by side. A selected scheme never deletes the others; every table with a known conflict shows a conflict badge and a toggle.
7. AR-07 Provenance for everything. Each motif, name, colour and path shows source locator or "original work"; "traditional" without locator is refused for historical claims.
8. AR-08 Edition declared. Glyph sets (Behenian, Enochian, Hygromanteia) show witness, edition and direction; no blending of 1533 and 1651, or 3188 and 3189.
9. AR-09 No efficacy as fact. Labels say what a tradition assigns and where; the words heals, activates, empowers, guarantees do not appear as claims; sound features use the copy law (measured, symbolic, speculative).
10. AR-10 Closed and sensitive practices. The app does not generate or reproduce material the lab marks closed (Aboriginal designs, moko/tatau, Egungun/Ifa imitation, tabot, honden contents, Golden Stool as logo, goshuin/ofuda forgeries); it states that the restriction exists and stops. Living-tradition forms carry an attribution stamp.
11. AR-11 Living artists: technique only. No imitation of a living artist's work; the 8 reference images are study-only and are never copied into the app.
12. AR-12 Divine names. The Tetragrammaton and other divine names are drawn only from verified text, never upside-down (split into upright arcs on rings), never as decoration without the source; before any divine name goes onto an exportable plate the app asks (decision 9 is pending, so the default is to ask each time).
13. AR-13 AI and simulation disclosure. Gold and foil are labelled as simulation; any imported picture generated by AI is labelled; the app generates no pictorial layer itself (decision 6 pending).
14. AR-14 Rights. Items with unknown rights are never displayed outside the private app or put into an export; the 8 reference images and the lab's foundation studies are excluded.
15. AR-15 Privacy. Natal data, journals and private identifiers never enter a plate, QR code, sidecar or filename.
16. AR-16 Honest counts. The app never says "complete" or "all" about data it has not fully imported; stage words (inventoried, read, extracted) shown where counts appear.
17. AR-17 Conflicts of count. Name rings must match the enumeration claim (72, 99, 108) or be labelled an excerpt.
18. AR-18 Operative geometry is exact. Kamea values, seal paths and sigil geometry are exact vectors with zero deviation; ornamental geometry is labelled apart from operative geometry.
19. AR-19 Accessibility floor. Every plate has a transcript and alt text; text under the lab's 1.0 mm cap-height floor at the chosen print size blocks export, 1.0 to 1.6 mm warns.
20. AR-20 No silent substitution of colour schemes: the palette picker names the scheme in use and shows that printed lapis may shift on uncoated paper.

## 6. The owner's pending decisions (DECISIONS_PENDING.md, headings verbatim; the owner's name is replaced)

Title: "ARS SACRA - Decisions pending [owner]". Opening line: "Nothing below proceeds from silence. Research/local building continues without these."

1. **Free API-key accounts** - Europeana, DPLA, Smithsonian, NYPL, Cooper Hewitt (signups; credentials via secure flow, never chat). Unlocks major archive harvests.
2. **Physical-proof spend** - order packs A $15.44 to 25.44 / B $30.44 to 40.44 / C $68.72 to 78.72 (Wave-003 pricing; re-verify live before ordering). Highest-leverage spend: unblocks QA gate G4 for every product.
3. **Public release** - license split (GPLv3 + CC-BY-SA direction), attribution handle, artwork tier, dataset path, R2 spec generalization. Staging is validator-clean; nothing published.
4. **Google Docs connection** - enables native Doc reads in the owner's Drive corpus.
5. **Drive backup** - this handoff package in Drive partially satisfies it; full deliverables backup still optional.
6. **BYOK image-generation policy** - how the free app accesses painterly plate generation (user-supplied keys vs local models).
7. **Scriptura Vivens naming** - keep/rename the line; reference provenance confirmation.
8. **Gold-simulation policy** - foil/metallic ink vs ochre simulation per product tier.
9. **Divine-name review preference** - review process for Tetragrammaton/divine names in products.
10. **Creator handle / social launch** - lock handle, bio, first posts (pseudo-text series is ready-made content).

Further owner choices recorded elsewhere in the package (not in DECISIONS_PENDING.md, so listed separately): the Kircher Behenian drop-or-produce-locus decision (wave5_partial/04); the lapis-on-uncoated four options (accept grey-blue / lifted periwinkle / vivid azure / coated only, wave5_partial/05); commissioned calligraphy for font-less scripts (CAPABILITY_ROADMAP, Blocked); the eight public-release decisions in the staging reports (license split, attribution, artwork tier, dataset path, R2/ARCANA source, method draft, release target and timing, R2 generalization, per wave4 synthesis); the Tony Verdict Loop (ideation vr-tony-verdict-loop).
App rule: decisions 6, 8 and 9 touch the app directly. Until answered, the app (a) has no in-app image generation, (b) labels gold as simulation, (c) asks before placing any divine name on an exportable plate. Decisions 1 to 5 and 10 have no app effect.

## 7. Additional ideas (M1 to M52), distinct from the three registers and from the 30 drafted items

Each is one line: what, then why. "Needs" names the import where one is required (B-type).

M1. Sourced value type: a Kotlin `Sourced<String>` (text plus SourceRef) is the only type the plate engine accepts, so AR-01 is enforced by the compiler, not by review.
M2. Hour card: each planetary hour auto-draws the ruler's n-gon disc (Saturn 3 to Moon 9, per vb-ref-06) with the hour's start and end; the Today screen shows the current disc.
M3. Tarot card diagram plates: beside each Golden Serpent description draw a diagram of the card's path letter, planet or sign and the four colour-scale swatches (needs the path/card mapping from the owner's deck).
M4. Four-scale chooser on the Tree of Life: King, Queen, Prince, Princess with flecked and rayed fills, citing 777 col. XV to XVIII and naming the composite when Minutum Mundum is used.
M5. Gematria bench using the lab's test vectors as unit tests, plus "words of equal value found in my mined books" (needs the text index).
M6. Psalm-of-the-day ring: the day's psalm verse flows around the day-planet's polygon (psalm text from the app's own sources only).
M7. Psalm 119 wheel: its 22 acrostic stanzas around a 22-path wheel, tapping a stanza shows the letter and the path (verify the stanza-letter map against the app's psalm text first).
M8. Orphic hymn plate: each hymn's own deity, incense and ring text in Greek, drawn only where the app holds the hymn text.
M9. Election window card: ranked windows with a rule-by-rule pass/fail column and the weights visible, never a single "power score" (S18).
M10. Global scheme switch: choose a default correspondence scheme (GD, Agrippa, Picatrix, Key) once; every table renders in it and still shows the rival badge.
M11. Edition badge on glyph sets: Behenian 1533 vs 1651, Enochian 3188 RTL vs 3189 LTR, shown on every seal and letter (needs trace vectors, rights check).
M12. Seal-of-the-day study card from the 24 Delatte seals with the plate crop and its numbering marked "modern editorial" (needs the PD plate crop).
M13. Ring of the rite: the ritual reader lays steps on a circle with the current step highlighted and quarter shrines at the cardinal points as navigation.
M14. Quarter shrine navigation: four shrine icons as a bottom bar, each opening the rival quarter attributions (GD, Enochian, Solomonic) side by side.
M15. Path-working reader: tap a Tree path to see letter, trump, four scales, double-letter rival and the passages in the owner's mined books (needs the book index).
M16. Lamen builder: rose-cross and planetary lamen templates with grade colours, from implement templates in research_atlas/11, 11.2 (needs template import).
M17. Circle designer with variants register (Solomonic, GD, Thelemic) whose name ring comes from sourced text, then placed in AR at true scale.
M18. Pentacle anatomy overlay: Key of Solomon rule skeleton (slots for names and figures) so the user fills sourced content; no content invented.
M19. Lunar mansion ring (28) on the app's ephemeris with the owner's sidereal setting shown as the default and the tropical alternative one tap away.
M20. Decan day view: today's decan with Picatrix, Agrippa and Liber Hermetis streams side by side and empty cells shown empty.
M21. Spaced-repetition cards where the answer must also name the scheme ("Mars colour: which scheme?") so correspondence is not learned as identity.
M22. Orphic hymn scansion view showing metre line by line (needs hymn text with quantities marked).
M23. "Where in my books" button on any motif, path, name or number, listing hits from the 400+ mined records with page references.
M24. Hour boundary haptics: n pulses for an n-sided planetary disc at each hour change (3 for Saturn to 9 for Moon).
M25. Hour disc home-screen widget and Wear OS tile showing the current ruler's polygon and its colour.
M26. Quick-capture tile for a dream or vision note stamped with planetary hour and Moon phase (stored locally only).
M27. Provenance QR on each export that encodes seed, parameters and hash so the plate can be regenerated from the QR on the same app version.
M28. Print calibration sheet: a one-page test of 1.0 mm and 1.6 mm cap-height text in each script at the user's printer, so the guard thresholds are calibrated for free (the lab flags calibration as spend-gated).
M29. Fleck, ray and quartered fill primitives (seeded) as a reusable painter for Tree nodes, tarot borders and Malkhut.
M30. Chaldean versus weekday star: draw both heptagram orders and animate the +3 step, showing why Sunday follows Saturday (a learning tool for S18).
M31. Respect-gate dialog at export: lists divine names, closed-practice flags and unproofed strings, stores the owner's acknowledgement and implements decision 9 as a per-plate answer.
M32. Magic-square puzzle: fill missing kamea cells to reach the constant; teaches construction before tracing seals.
M33. Guided seal tracing: finger-trace the seal path on its kamea with haptic ticks at each cell, as kinaesthetic study.
M34. True-east alignment in AR: align circle quarters to true east at sunrise using the ephemeris and compass; show solstice and equinox azimuths for placing an altar (ch08 orientation instrument).
M35. Bookplate for every mined book: a generated ex libris from the book's tradition with the book id as seed; the library shelf becomes 400+ distinct small plates.
M36. Reader borders by tradition: Insular interlace for Celtic works, girih for Islamic, Gothic tracery for grimoires, using the style vectors with an attribution line.
M37. Rubrication engine: headings and initials in vermilion (#933629), drop capitals from the illuminated-alphabet kit, applied automatically in reader mode.
M38. Lapidary mode: V-for-U epigraphic spelling toggle on Latin rings with the normal spelling in the transcript.
M39. Year frieze for daily practice: each completed practice adds a bead or leaf to a border that fills across the year; missing days leave plain ground, with no score or streak penalty.
M40. Epistemic-tag lens: one switch dims everything except historical, or except symbolic, so a page can be read in one register at a time.
M41. Offline font verification: on first run render a test string per script and list scripts that show .notdef as "withheld" in settings.
M42. Bell and gong synth using the inharmonic partial ratios from the archaeoacoustics chapter, labelled by the copy law, for ritual timing cues.
M43. Specimen screen for every bundled font showing the exact strings the app uses, with the reader-ticked state.
M44. Symbol ledger per Golden Serpent card: every described object listed with the attribute-cluster rule (two or more attributes before an identity is asserted) to catch misreadings.
M45. Variants table for kamea construction orders and seal-tracing methods with source per variant (Agrippa tables, others), never merged.
M46. Number-path animation of a seal being drawn stroke by stroke over the kamea, exportable as a short loop.
M47. Moon and planet "dignity strip": Lilly dignity points for the election planet as a small bar so users see why a window ranks.
M48. Print-and-fold altar card: a one-sheet export (quarter names, planetary hour table, a psalm ring) in the spirit of the lab's one-sheet kit, from the app's own data.
M49. Gold simulation toggle with three honest labels (real foil, metallic ink, ochre simulation) per decision 8, defaulting to "simulation" on screen.
M50. Cross-book concordance map: where two mined books give different values for the same correspondence, draw an edge between them labelled with page references (the lab's conflict browser applied to the owner's own library).
M51. Frame-per-chapter dividers: each chapter of a long text gets a different cardinal-shrine frame so position in a long reading is visible without a progress bar.
M52. Study mode "draw it from memory": the user redraws a construction or a Tree on Canvas, the app overlays the exact version and lists deviations in vector units (QA-GEO-01 as a game).

## 8. Proposed build order, next five rounds

Numbers D1 to D30 are items in the existing integration draft; ids are register ids; M items are section 7.

Round 1 (rules before beauty): source-gated text type and the proofreader audit (D5, D7, M1, sw-inscription-proofreader); the style tokens, gold ramp and density dial 0 to 10 with the 1.6 / 1.0 mm guard (D1, D2, S7, S14); planetary disc forge with the hour card and widget (vb-ref-06, M2, M25); epistemic-tag chips and the global scheme switch (rd-011, M10).
Round 2 (the plate): micrography fill with contour, scanline, band and spiral algorithms (D6, S1); transcript, alt text, provenance sidecar and QR (vr-inscription-transcript, ms-032, M27); frame foundry with cardinal shrines and corner medallions (vb-ref-01, vb-ref-16, vb-ref-15); talisman plate from an election with the kamea tracer and the rule-by-rule window card (D4, M9).
Round 3 (import the lab's data): the offline dataset import mechanism (rd-012) with the constructions, 22-path scales, verification records, QA rubric and triads; the Tree of Life with four scales, fleck/ray fills and the gematria bench with test vectors (D10, S15 to S17, M4, M5, M29); decan browser and rival comparator (rd-004, rd-009, M20); Golden Serpent card plates with path diagram and symbol ledger (D27, M3, M44).
Round 4 (reading and making): illuminated reader mode with rubrication, tradition borders and bookplates (D8, M35 to M37); geometry playground with the 30-day challenge (D15, S33, ed-018); AR circle at true scale with tiled print and true-east alignment (D11, D12, M17, M34); SVG and PDF export with colouring-page mode (D12, D14).
Round 5 (care and gates): accessibility pack: braille companion, TTS inscriptions, high contrast, sensory mode, haptic hours (ac-002, ac-007, ac-021, ac-024, M24); export respect gate and the pending-decision settings (M31, section 6); edition-badged seal sets from trace vectors if rights allow (S21 to S23, M11); on-device QA subset, richness tests, font specimens and the print calibration sheet (S13, M28, M41, M43). Later: sound pack under the copy law (D29, M42), lab bridge (D30).

## 9. Corrections to the 30-item integration draft

- D1 gold ramp: the lab's ramp has seven stops, not four: 0.00 #43301C, 0.18 #6F4C2B, 0.38 #AE8148, 0.55 #E8BD73, 0.68 #F2C758, 0.80 #BC9035, 1.00 #543A23, with at least four value steps per shape and the specular band at 55 to 70% across the form. Lapis #20306B fails uncoated print (deltaE00 about 16 to 18); fine on screen, warn on print export.
- D2 density dial: the lab's dial is a scalar 0 to 10 with named stops 0 Void, 2 Diagram, 5 Inscribed, 8 Maximal, 10 Scriptura, mapped to its schema bands 0-2, 3-5, 6-8, 9-10; draft levels Minimal / Classic / Rich / Maximal map onto these. The guard (1.6 mm pass, 1.0 mm block, reflow cap 1.7x) is part of the feature.
- D3 plate composer: Arabic rings are whole phrase units, Hebrew rings run counter-clockwise in logical order, joining scripts never get letter-spacing or per-glyph placement.
- D4 election to talisman: the seal-by-number-path tracing is attested method [historical]; the ranking weights are the lab's speculative layer and must be exposed; the rule record must store zodiac, hours, houses, ephemeris epoch.
- D5 exact-text engine: the 72 triads are consonantal (no niqqud) and the angel-name layer is rival and "mechanical, not attested"; show angel names only from a named edition or label them.
- D6 micrography: "concentric, spiral, scanline" are not the lab's names; use contour-follow (1), silhouette scanline (2), band/frame (10), spiral (11).
- D8 vermilion: the 21.8% is the lab's pooled "vermilion/warm" hue bucket, which includes warm browns; use #933629 and #C44F3A as the real enamel colours, not the percentage.
- D9 correspondence-driven ornament: the planetary disc fields (Saturn #121014, Jupiter #0F2443, Mars #4A1217, Sun #4E401B, Venus #123B2E, Mercury #563316, Moon #311F45) are measured from the owner's reference image, not a historical scheme; label them "ARS SACRA reference palette" and keep the four rival planet-colour schemes selectable.
- D10 GD scales: names are the dataset, hex is the lab's speculative rendering; Princess scale "flecked/rayed" must be drawn as texture; Heh/Tzaddi swap (Thelema) and Emperor/Empress naming are rivals.
- D12 exports: CMYK and PDF/X are not available on Android; a screen-to-print warning for lapis and gold is the right substitute. Gold in CMYK is ochre.
- D16 and D17 motif browser: roughly 1,949 of 2,178 dataset-v2 records are self-marked unknown_do_not_publish and most records are witness-owed; the app must show rights and witness status on every record and import only rights-cleared ones.
- D18 style vectors: the 53 styles are records with `[speculative system proposal]` vectors over historical descriptions; show them as "style grammar", not as historical fact.
- D21 QA rubric: the G4 (physical proof) and SAFE criteria cannot be passed by a screen app; adopt the on-device subset (S13).
- D22 frame foundry: lab renders were made with a hosted image model; they are AI-generated (QA-ATTR-02 disclosure) and the foundation studies contain pseudo-text, so shipping them is blocked by decision 6 and the rights rules; draw frames in code.
- D23 verification records: the file has 88 records (45 verified, 41 rival, 2 unattested); Behenian and Enochian are now eyes-on traced, not "owed".
- D29 sound with image: also covered by the copy law (S30), not only the quarantine of frequency claims.
- Draft section 0 listed the zips as unread; this file read the unpacked handoff folder, so the "needs unzip" caveats can be dropped for the items marked read above, but not for the motif and edge datasets, which are still unopened.
