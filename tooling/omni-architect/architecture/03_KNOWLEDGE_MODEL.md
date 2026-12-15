# Deep source-mining and knowledge graph model

## Storage tiers
L0 immutable media/ZIP manifest and hashes; L1 extraction evidence page/rectangle/text/figure; L2 normalized entities, equations and tables with versioning; L3 claim and correspondence graph with provenance; L4 mathematical chart-engine output; L5 source-grounded interpretations (source vs new synthesis distinct); L6 personalized notes/journal/knowledge management; L7 UI navigation and embedding/retrieval caches; L8 aggregate diagnostics, build/review/feedback trail.

## Typed nodes (all namespaced)
`SourceWork`, `Edition`, `PDFPage`, `PageRegion`, `TextBlock`, `Diagram`, `Table`, `TableRow`, `TableCell`, `Person`, `Tradition`, `School`, `Date`, `Location`, `Planet`, `Luminary`, `Asteroid`, `Comet`, `FixedStar`, `Asterism`, `Constellation`, `NodeDefinition`, `Point`, `Lot`, `Aspect`, `Chart`, `ChartLayer`, `HouseSystem`, `ZodiacSystem`, `CelestialEvent`, `Technique`, `ProcedureStep`, `Formula`, `InterpretiveClaim`, `Correspondence`, `Sefirah`, `QabalisticPath`, `Qliphah`, `TarotCard`, `Angel`, `Archangel`, `ShemAngel`, `GoeticSpirit`, `OlympicSpirit`, `Deity`, `Herb`, `Metal`, `Stone`, `Color`, `Perfume`, `Alphabet`, `Number`, `Glyph`, `Sigil`, `Ritual`, `UserNote`, `ResearchHypothesis`, `VisualAsset`, `ExperienceReport`, `TestResult`, `PromptSpec`, `Module`, `Feature`.

## Typed edges
`same_as` (very strict verified referent), `variant_name_of`, `attributed_to`, `associated_with`, `corresponds_to`, `rules`, `exalts_in`, `falls_in`, `is_a`, `part_of`, `depicts`, `illustrates`, `contains`, `derived_from`, `is_calculated_from`, `interpreted_under`, `witnesses`, `opposes`, `applies_to`, `contradicts`, `claimed_by`, `in_tradition`, `located_on_page`, `active_during`, `has_orb`, `has_degree`, `depends_on`, `implements`, `tested_by`, `was_reviewed_by`. Require domain/range typing, provenance, certainty and alternative readings. `corresponds_to` must never be inferred into `same_as`.

## Provenance key
SHA256 source file + work/edition metadata + PDF page physical index and printed page label + bbox when possible + typed extraction method + source statement/paraphrase + reviewer state + conditional context (tradition, era, planetary system, timezone, epoch, house/lot formula/sect variants) + licenses + modification history. If book printed page differs from PDF page offset, retain both rather than fabricating a single page.

## Anti-hallucination queries
- 'Show me every cited Skinner correspondence related to natal Mars and their traditions; list incompatible attributions.'
- 'Distinguish the 12th-house claims derived from modern Placidus vs Hellenistic whole sign.'
- 'For 2026 lunar void-of-course, show **which definition** is applied, exact applying aspects and time window, not just a label.'
- 'What source pages actually contain instructions for triplicity rulers?' Return a short source map, not invented verse.
- 'What conflicts arise when adding this grimoire table to the already indexed Liber 777 row?' Preserve every original and identify uncertainty.

## Review invariants
Every record must have stable ID, typed relationship, source or original/user-authored provenance, zero orphan endpoints, no cycle in strict hierarchical `part_of`/`depends_on` DAGs, no duplicate extraction masquerading as multiple authorities, no future canonical overwrite of historical variant, no private source text in embeddings outbound without consent. Text similarity is helpful for candidate retrieval, not evidence that a doctrine is present on a specific page.
