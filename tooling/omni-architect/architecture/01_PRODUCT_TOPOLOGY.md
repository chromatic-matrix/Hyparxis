# Three-app and optional unified-shell topology

**Magus** — personal command center, local multimodal AI router, encrypted personal memory, goals, journal, study path, notification hub and persona/tone/theme customizer. No assumptions that Magus has permission to read all data from other apps automatically.

**Astra Operandi** — astronomical computation, personal natal blueprint, comparison of chart systems, fixed stars/asteroids/comets, progressions/directions, Hellenistic timing, predictive/electional/horary tools, astronomical event calendars, rendering, map/timezone/time-window calculation. Moon and Elections are existing modules to repair, not reimplement away.

**Arcana Magnum** — Skinner-first correspondence catalog, grimoires, Tree of Life/Qliphoth views, ritual/symbol/planetary-hours studies, entities and iconographic representations, learning paths and safe personal practice/journaling. Magical relationships are attributed rather than asserted as empirical causes.

**Shared components (mobile, private):** `codex-schema`, `source-ledger`, `chart-engine-api`, `correspondence-graph`, `search-runtime`, `design-tokens`, `asset-catalog`, `interapp-sync-contracts`, `settings-interop`, `backup-schema`, `test-fixtures`. Each app can maintain its own DB and share versioned, authorized, user-initiated exports. In-process library modules vs signed ContentProvider/Service IPC are chosen from current repos after audit. No irreversible move of all apps into one package.

**Optional future shell:** combined navigation and deep links to original app entry points, not an involuntary uninstall or silent data migration. Standalone modules/feature splits remain buildable. Independent product flavor can re-use UI and services.

**Optional desktop/research companion:** Tauri 2 + Svelte 5; Python 3.12 FastAPI; SQLite FTS5 + DuckDB analytics and optional LanceDB vectors; Godot 4 3D knowledge world; Three.js/Babylon.js web 3D; OpenXR and Blender/glTF assets. This is an *optional* extension of earlier project specs, not a requirement for the Android app to start. Resist loading heavyweight engine or Python server at every Android startup.

**Implementation boundaries:** chart computation must not import Android UI; knowledge graph must not depend on cloud AI; LLM generation cannot rewrite canon without review; visualizations consume stable typed view models; custom themes cannot alter chart math; importers cannot write directly to production DB without staged validation and upgradable schema; backup/restore must be round-trip tested.
