# Claude Code mission contract — Hermetic Omni-Architect Ω∞
Read README.md, AGENTS.md, prompts/meta/00_ORCHESTRATOR.md, and docs/00_START_HERE.md. Then select exactly ONE bounded mission from `missions/` or the highest-priority open issue. Do not assume any task was completed merely because a prompt exists. Confirm repository state, actual APK/package identifiers, modules, manifest, tests, historical bug reports, and device constraints BEFORE touching code. Preserve installed data and users' source files.

## Non-negotiables
- No destructive file operations, renames, replacing whole project, schema resets, API removals, permission escalation, or dependency upgrades without explicit reviewed migration plans and backups.
- Do not log secrets, chart birth data, personal reports or copyrighted passages. No credentials or proprietary scans in the repo.
- Single-writer per worktree; reserve ownership in `missions/LOCKS.json`. Other agents use their own branches/worktrees and open PRs.
- Maintain provenance: every source-derived claim resolves to a file hash, page, locator, tradition, edition, extraction/review status and source citation.
- Each prompt writes a versioned SpecIR and updates `missions/STATUS.jsonl` with deterministic evidence: files created, changed, tests run, output hashes, risks, follow-ups.
- For Moon-module crash and Elections empty state: reproducible bug isolation, logcat/stack trace, unit/instrumented tests, no masking or disabling feature.
- Default symbolic operating mode accepts esoteric doctrine as the internal interpretive premise while still distinguishing astronomical measurements and real-world evidence.
- Proposed features must include user-facing use, dependencies, performance cost, privacy/copyright impact, acceptance test and rollback.

Start with a read-only audit. Produce a plan and the first safe, testable change. Never claim completion without execution proof.
