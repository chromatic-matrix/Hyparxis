# Shared agent instructions (Codex, Claude, Gemini, external agent runners)

## Agent responsibility map
- **Coordinator**: backlog/requirements/decisions, mission-scoped spec, merge gates; no parallel edit collision.
- **Source Miner**: per-page text/table/layout/image capture, page hashes, OCR escalation queue; no unsupported claims.
- **Astrological Computation Specialist**: deterministic ephemeris/chart math with peer-reviewed comparisons and uncertainty.
- **Tradition/Correspondence Specialist**: source-specific edge types and variants; no correspondence-as-identity.
- **Interpretation Specialist**: long-form delineations with evidence links, astrology technique separation and uncertainty.
- **Android Engineer**: actual Kotlin/Compose app modules, settings, optimized rendering, instrumentation.
- **Graphics/3D Engineer**: original visual assets, interaction, shader fallbacks, accessibility.
- **Security/Release Auditor**: privacy, licenses, key management, integrity, backups, recovery, regression.

## Shared memory = files, database, and Git, not implied model-to-model telepathy
Every agent reads `missions/DECISIONS.md`, `missions/STATUS.jsonl`, `missions/LOCKS.json` and task-specific source artifacts on its turn. Use branches/worktrees for isolation. Merge only after diff, tests, code review and verified no-regression. Do not feed a whole multi-book corpus into prompts; use retrieved, bounded, cited contexts. The context budget, model names and IDE capabilities are environment-specific and must be detected, not fabricated.

## Output contract for every mission
`Mission ID`, `scope`, `read-only discoveries`, `changed files`, `source-derived assertions with locators`, `new data schemas`, `code and tests`, `commands executed + exit codes`, `behavioral screenshots/recordings where relevant`, `performance check`, `security/license check`, `roll-forward`, `rollback`, `unresolved items`, `next atomic mission`.

Do not run broad source uploads to third-party model endpoints without user approval and source-rights review. Do not silently turn on telemetry or cloud sync.
