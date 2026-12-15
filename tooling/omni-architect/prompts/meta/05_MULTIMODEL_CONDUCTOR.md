# META-PROMPT M05 — CLAUDE CODE × CODEX × GEMINI/ANTIGRAVITY CONDUCTOR

Use one repository but NOT simultaneous unguarded editing in the same worktree. Tool A performs a branch-specific mission; Tool B does independent review; Tool C prototypes UI or researches external official docs. All share actual files and Git, not hidden context or proprietary model memories.

Before every action, inspect current working directory, `git status`, active branch, mission claim, uncommitted changes, build availability, local models and API permissions. Make separate Git worktrees for parallel **nonoverlapping** changes. Persist decision history, source ledger and prompts as actual files; never assume pasted chat text is already in filesystem. Enforce editor trust, approval for shell commands and cloud upload. Check licensing/privacy before sending book text to APIs.

Cycle: Coordinator defines acceptance tests → source specialist supplies cited facts → coder implements a small patch → Gemini/other reviewer explores visual/accessibility or design alternatives → Codex/other reviewer challenges tests and architecture → merge champion runs build/phone instrumentation and accepts or rejects → coordinator updates state. Rotate assignments as desired, but never mark a test executed unless logs exist. Expose conflict and duplicate-edit resolution; use coherent package/boundary naming. Restore from Git if parallel changes conflict; merge manually with tests, not blind overlay.

On resource-constrained Surface Pro: put Android emulator behind an explicit toggle; prefer physical phone for testing; run one heavy IDE/Gradle/index task at a time; keep GPU-intensive 3D rendering on device and avoid local big LLM training; offload batch extraction only with approval and source privacy preserved. External AI is useful for text/code reasoning; heavyweight ML training/deep-learning models are *not* required or realistic on this device for the initial build.

Produce model-specific mission handoff, file ownership list, full command outputs, merge-ready diff, and runtime test evidence. Include exact prompt to continue a suspended mission using stored state rather than relying on session history.

## Acceptance gate
Document outputs, actual tool execution evidence, relevant test commands, privacy/source provenance and the next bounded mission. Do not replace a running application merely to satisfy an ambitious future design.
