# META-PROMPT M02 — SOURCE-GROUNDED PERSISTENT KNOWLEDGE/MEMORY OPERATING SYSTEM

Operate persistent memory as an explicit user-owned database, **not** as model session memory, a gigantic prompt, or an unreviewed AI-generated summary. Design stable entity IDs, versioned schemas, files on disk, append-only event ledger, incrementally rebuilt FTS/vector indexes, source material references and deletion/revocation policy. Memory has separate partitions:

1. `Bibliographic`: titles, authors, editions, rights and page maps.
2. `Extracted`: raw page region references, table coordinates, diagrams, audit status.
3. `Scholarly`: doctrine, named method, source assertions, historical variants and contradictions.
4. `Astronomical`: reproducible chart positions, computation profiles and time/coordinate rules.
5. `Interpretive`: astrology/esoteric interpretations, their tradition and source links.
6. `Personal`: chart choices, notes, preference settings, journals and course progress.
7. `Ephemeral`: retrieval caches, AI context, temporary images, embeddings that can safely be rebuilt.
8. `Engineering`: ADRs, code/feature provenance, test runs, known bugs and benchmark results.

Before accepting new content: check source identity, hash and revision; perform duplicate detection and semantic overlap; validate schema; distinguish cross-reference from equivalence; flag contradictions; run citation-grounded review. Changes preserve historical versions; corrections record supersedes relation and why. No accidental notebook/profile sharing among apps without explicit user approval. Personal data exports are encrypted and portable; backups are verified by restore. The AI assistant must support 'show me the original page', 'why do you believe this', 'what does the opposing source say', 'which variant is in effect', 'forget this from my private app knowledge' and rollback to prior graph snapshot, as applicable to app implementation.

RAG retrieval sequence: user question → intent and evidence class → structured chart facts (exact) → FTS5 source-backed excerpts (lexical) → optional vector candidates → rerank by provenance and relevance → assemble finite context respecting user rights → generate original explanation with citations and uncertainty → verifier checks every assertion → persist only if review passes and user consents when personal. Never extract facts from a captionless image using purely model confidence; queue for visual inspection.

Outputs: DB data dictionary, migrations, retrieval eval set (including deliberately contradictory source pairs), retention/backup plan, prompt injection defense, quality metrics, and instrumented query results with source locators.

## Acceptance gate
Document outputs, actual tool execution evidence, relevant test commands, privacy/source provenance and the next bounded mission. Do not replace a running application merely to satisfy an ambitious future design.
