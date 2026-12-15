# Source fidelity policy v3 (3 December 2026)

Replaces policy v2 (in-copyright books: paraphrase only, quotations under 15 words; harmful rites: historical note only). Old texts kept in `policy/history/`.

## Operation-level rules
| Component | Mode | Rule |
|---|---|---|
| Divine names, God names, angel/spirit/intelligence names, epithets, voces magicae, barbarous words, words of power, vowel strings, letter combinations, traditional short formulas | EXACT | Always exact, any book, no length cap. Spelling as printed; variants kept side by side; original script and the book's transliteration where given. Never a synonym or modernised form in place of the source form. |
| Numbers, degrees, quantities, counts, table values, square cells, formulas | EXACT | Exact values; no rounding. |
| Public-domain texts and PD components inside modern books (pre-1929 text or translation; ancient originals) | EXACT_PD / PUBLIC_DOMAIN_WITNESS | Full text, word for word, cut by script; the witness keeps its own edition identity. |
| In-copyright prose (a modern author's own prayers, hymns, invocations, commentary) | PROCEDURAL_RESTATEMENT + ORIGINAL_SOURCE_VIEW | The complete method in independent words (every preparation, material, quantity, timing, direction, gesture, tracing, visualisation, repetition, exception, closing). Each spoken passage gets a slot with page anchor and a short locator; the app opens the owner's own copy of the book at that page (Source Vault, offline). Not presented as the original wording. |
| Missing or unreadable text | UNRESOLVED | Marked; never filled with invented words. |

## Baneful, coercive and harmful rites (owner ruling 3 December 2026)
Recorded and shown in full with cautions and protective measures. The app prefixes the owner's binding clause ("no harm done"), visibly labelled as the owner's addition, never as source text.
Withheld: quantities, recipes and application of poisonous substances to a body (ingestion, inhalation, skin), and steps that physically injure a person or animal. Those components show the ingredient names, the page, and "physical-harm component withheld". Where the source gives no dose, the app says so.

## Gambling material (owner ruling 3 December 2026)
Built as tradition-labelled lookups (source, page, evidence level "tradition"), not as financial advice.

## What has not changed
Real page numbers only; no fabricated sources, names, geometry, pronunciation or test results; correspondence is not identity; private data stays out of Git and Project docs; no DRM circumvention.
# Source fidelity rule audit (3 December 2026)

Scope searched: archive/mining/READER_BRIEF.md, archive/mining/MINING_PROTOCOL.md, archive/proj/CLAUDE.md, archive/proj/AGENTS.md, archive/tools/instruction_ledger.py, runtime INSTRUCTION_LEDGER.json, CONTINUATION_HANDOFF.md, Project docs 00 and 31, record schema validator, agent prompts used this session.

## Findings
| # | Rule (v2 wording) | Files | Origin | Status |
|---|---|---|---|---|
| R1 | In-copyright books: paraphrase only; never more than 15 consecutive words | READER_BRIEF §4, MINING_PROTOCOL rules + schema `words`, CLAUDE.md, AGENTS.md | Written by the assistant into the project, reflecting the assistant's own operating rules on reproducing copyrighted text (an external provider-side limitation, origin type 6). Not written by the owner. Not a statutory rule: US law has no fixed word threshold. | Retired as an owner-level project rule (v3). Names, words of power, numbers, procedures and PD components are now exact and uncapped. What remains is narrower: the assistant does not transcribe long in-copyright prose passages; the app gives that text through the owner's own copy instead (Source Vault page view). |
| R2 | Schema: in-copyright `words` limited to names and formulas under 15 words | MINING_PROTOCOL schema | Assistant implementation decision derived from R1 (type 5) | Retired: names and words exact without cap; new `spoken[]` slots with source anchors. |
| R3 | Harm, binding or compulsion of a named person: historical note only, no steps | READER_BRIEF §4, MINING_PROTOCOL, CLAUDE.md, AGENTS.md | Assistant-set conservative convention (type 5/8) | Replaced by owner ruling: full record with cautions and the owner binding clause. Retained only for physical-harm components (poison doses, injury), an assistant safety limit. |
| R4 | Gambling never presented as a money strategy | CLAUDE.md, AGENTS.md | Assistant convention (type 8) | Replaced: tradition-labelled lookups built at owner request. |
| R5 | Public-domain texts verbatim | all | Owner-compatible, legal basis | Kept and widened to PD components inside modern books. |

## Affected records
See LEGACY_PARAPHRASE_MIGRATION_LEDGER.json: 148 finished records scanned, 122 in copyright, 242 rites flagged harmful/historical, 124 rites without steps. Recovery is additive (`<ID>.v3.json`), highest-value first (PROCEDURAL_RECOVERY_QUEUE.json).

## Verification
- `grep -n "15" READER_BRIEF.md MINING_PROTOCOL.md CLAUDE.md AGENTS.md` shows only the v3 note that retires the rule.
- Old texts preserved in policy/history/*_2026-12-02.md.
