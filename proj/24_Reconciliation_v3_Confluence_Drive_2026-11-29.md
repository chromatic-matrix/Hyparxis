# Reconciliation of the 2026-11-29 uploads with the actual build (Astra/Arcana 0.58.0, Magus 1.9.0)

Evidence: S source · T automated test · A APK built · P phone-verified. Nothing below is P.

## 1. What arrived, and what it is
| Upload | What it is | Disposition |
|---|---|---|
| Astra Unified Claude Master v3.0 (380 files) | Another AI's governance + 12 missions (R01-R12) + registry (30 retained requirements, 129 recovered legacy prompts, Drive recovery list) | Filed as Project docs 21-23 (legacy originals kept in workspace magnum/tooling/astra_v3, 3.4 MB, too large for the Project). Its rules agree with ours (preserve everything, evidence levels, private data out of Git/cloud, Skinner default, no invented geometry). |
| Astra Omni Codex Omega v2.0, Astra CloudForge v2.0 | Earlier packages | **Byte-identical to the copies inside v3.0** (diff empty): redundant, kept once. |
| Grand Confluence Omega V1-V11.1 "_2" | Same 1,447-file archive audited 2026-11-23 | Only differences: the widgets-are-optional correction and updated READMEs, already applied on 11-23. Redundant. |
| Confluence One 0.1.0 source + APK | ChatGPT-made **repackaging** of the Magus 1.8.0 APK (package net.confluence.one, different key) with an HTML dashboard and data exported from Arcana 0.29 | Kept as a prototype in magnum/tooling/confluence_one_prototype. Its data is stale (6,167 Skinner cells vs 11,300 now; 1,024 vs 1,070 rituals; approximate planetary hours vs the tested engine). Not developed further. Ideas ported natively: the statement sigilizer (0.58.0, same algorithm, test). Its 3 ambient loops are candidates for a native soundscape player once you say they may be bundled. |
| Magus 1.9.0, Arcana/Astra 0.57.0 APKs | Our own builds re-uploaded | Identical to ship/apk (hash match): nothing to do. |

The v3 package assumed "Dev21/Phase73" might be the latest native source. It is not available anywhere here; the real latest source is /home/claude/magnum (Gradle, offline toolchain, 104 unit tests). v3's "solar illumination" requirement (RC-026) depends on that missing checkpoint and stays open.

## 2. v3's 30 retained requirements against the real apps
| ID | Requirement | Status now |
|---|---|---|
| RC-001 | Prompt genealogy | Partial: 44 owner prompts digested (doc 14), OmniArchitect (15-18), v3 (21-23). The 53-prompt ledgers are not in any upload. |
| RC-002 | Native/source lineage | S A: packages net.magnum.astra/arcana and net.magus.app, debug key continuous, versionCode 62; Confluence One is a separate identity. No Git history yet (see §4). |
| RC-003 | BRH action completeness | S A: printed Regardie figures (0.35) + tested tracing rule and animation (0.36) on 21 hexagram rites. Pronunciation of every name: open. |
| RC-004 | Affirmation playback | S T A: Magus speaks through Android TTS (1.9.0); simulated test only. P needed. |
| RC-005 | Calendar/vault import | Open by rule (40,186 events not imported); ICS preview tool not built. |
| RC-006 | Audio forensics | Partial: 67 MP3s catalogued (bitrates, mono); loudness/clipping analysis not done; your decision pending. |
| RC-007/008 | Surface classes, widget policy | S A: 5 widgets with stale-data handling; widgets optional per your correction. |
| RC-009/010 | Audio services, original composition | Not built. |
| RC-011 | Sigil/talisman geometry | Partial: kamea traces (tested), statement sigil (tested), 277 printed seals with sources. No print scale/material passport yet. |
| RC-012 | Enochian tools | S T A: Dee's glyphs, Great Table read cell by cell, Leitch values and pronunciation with both spellings kept. Directional paths: open. |
| RC-013 | Visual asset hierarchy | Partial: every printed plate carries its source line; no generated artwork mixed in. |
| RC-014 | Table lab | Tooling only (parsers with page refs and OCR flags); no in-app editor. |
| RC-015/016 | Non-identity, source authorization | Policy in force: Skinner first, others beside, never merged; paraphrase for in-copyright books. |
| RC-017 | Optional model training | Not started (needs your consent and a laptop/GPU). |
| RC-018/019 | Hermetic compiler, prompt testing | Partial: HPC v0.1 with tests; your prompts used as live templates (0.54). No eval harness. |
| RC-020/021 | Gateway, mobile-only config | Apps make no network calls. Work runs in this cloud session. |
| RC-022 | Spatial knowledge world | Not built. |
| RC-023 | Cross-app contracts | Partial: deep links astra://, arcana://, magus://; no versioned envelopes. |
| RC-024 | Chart precision | Partial: engine tested against your Swiss Ephemeris chart; house systems selectable; birth-time versioning not built. |
| RC-025 | Election debugging | S A: "Why? Rules from your books" per factor. |
| RC-026 | Solar illumination (Phase73) | Blocked: source not available. |
| RC-027 | Signing and builds | Partial: pinned offline toolchain, deterministic assets; debug key; no CI. |
| RC-028 | Tarot research | S T A: Golden Serpent, Waite, Book T, Thoth titles, Skinner, GD Journal, Case, McCarthy, journaling. |
| RC-029 | Cross-domain learning | Not built. |
| RC-030 | Novelty audit | Open. |

## 3. Google Drive (searched read-only, 2026-11-29)
- Astrology library folder "02_Natal Interpretation and Foundations" and others: Cunningham (2), Tyl (2), Koolman & Neff, Perry, Taylor, Llewellyn A-Z, Keyes, How to Read and Interpret a Birth Chart, plus your markdown conversions of several. Most are in the local archive already; new titles go into the mining queue after a dedup check.
- "Original Chart Archives": AstrologyCharts.zip (53 MB) and Personal Charts + Files(1).zip (72 MB): smaller re-packs of archives already here (107 MB, 122 MB). Not re-downloaded.
- New since the last pass: natal+transits 11_24_26 Regiomontanus Hellenistic chart image (29 Nov). Queued for visual mining into private notes.
- Nothing was moved, changed or shared.

## 4. GitHub
Not used yet. Pushing the code is an upload of private work, so it waits for your yes and your choice of repository. If yes: a **private** repo with the Gradle source and tools only; no books, page images, private art, natal data, signing keys or core.sqlite. Because the content database comes from your private archive, CI could only build with a small placeholder database; the real APKs would still be built here.
