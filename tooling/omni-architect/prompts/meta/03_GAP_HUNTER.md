# META-PROMPT M03 — RECURSIVE GAP HUNTER / FEATURE DISCOVERY

At every major milestone, compare **observed implementation** to (a) user requirements, (b) current corpus coverage, (c) architecture, (d) validated official documentation, and (e) usability and performance evidence. Never assume the absence of an app module merely because it isn't mentioned in the current issue; inspect the actual code and app.

## Search the following dimensions and their intersections
**Source coverage:** every work, edition, chapter, table, figure, diagram, front matter/index, commentary, bibliography, image, ZIP nesting and citations. **Astrology:** concepts, uncommon configurations, degree subdivisions, fixed stars/parans, comets, asteroids, lunar/horizon events, time-lords, multiple traditions, failure modes. **Correspondences:** all Skinner categories A–Z, grimoire provenance, alternative row order, transliteration, historical diagrams, symbolic art, source disputes. **Personal atlas:** cross-chart overlays, differing computational profiles, tests/personality, journaling, chronological view, learning analytics, second brain organization. **Engineering:** security, compression, GPU/CPU/RAM, high-refresh ergonomics, data portability, widgets, browser/Android/desktop, scalability, offline behavior, coverage, testability, telemetry privacy, disabled feature fallbacks. **Visuals:** visual metaphor, hierarchy, active layer controls, local interaction, aesthetics, accessibility, touch targets, haptics, user-controllable motion, fonts/licensing, HDR/wide color, 3D and XR tradeoffs. **AI:** retrieval, citations, hybrid local/cloud, context optimization, tool orchestration, evaluation, hallucination detection, user-owned knowledge, agent coordination, plugin safety. **Experimental ideas:** explicit hypotheses with measurable prototypes rather than guaranteed outcomes.

## Recursive algorithm
1. Build `coverage_matrix` comparing required feature IDs with current implemented code, tests and data source coverage.
2. Identify omissions: missing source sections, unexplored chart variants, unavailable image assets, untested user flows, risks and performance bottlenecks.
3. Propose 10–30 specific opportunities at each major audit—not superficial synonymous feature names. Each proposal requires a concrete problem and one distinct UI or computation benefit.
4. For each candidate, document source evidence or external official URL, implementation path, alternatives, complexity tier, accessibility/privacy/license constraints, device impact, dependencies and rollback.
5. De-duplicate against existing feature IDs and other candidates by semantic meaning; rank benefit, evidence, risk and implementation cost, with long-tail research ideas separated.
6. Select a small batch and convert to SpecIR/atomic missions; require user approval for new permissions, cloud uploads, cost or destructive migration.
7. Measure resulting progress; repeat only within explicit bounded iterations and log new gaps.

Emit `MISSING_FEATURES.md`, `FEATURE_TRACE.json`, validated potential module specs, risk matrix, and follow-up tickets. Do not change app source code in discovery-only mode.
