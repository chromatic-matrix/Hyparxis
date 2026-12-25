# Hyparxis: how to carry on from nothing

Written 25 December 2026 at version 1.46.0-beta (versionCode 147). Private Android app, package `net.magnum.suite`.
If the workspace is ever empty, give Claude this file and the kit files and say: "Restore Hyparxis from the kit and read proj/NEXT_SESSION.md".

## The kit (keep all in Google Drive, folder "Hyparxis - everything in one place")
| File | Holds |
|---|---|
| Hyparxis_Kit_1_Source_And_Notes.zip | `hyparxis-full.bundle` (every version of the code with its whole history, rulings and notes), the database builder, build scripts, small working tools |
| Hyparxis_Kit_2_Private_Files.zip | everything Git leaves out: built content, tarot plates, your talismans, your chart files, the signing key |
| Hyparxis_Kit_3_Book_Records.zip | every book record, the reading queue, briefs, page figures: what mining has produced |
| Hyparxis_Kit_4_Book_Text.zip | the page text of the library, so books need not be scanned again (optional) |
Also needed: the picture packs, and your book folders on Drive (the library itself).

## Restore
1. Unzip kit 1 at `/home/claude`. `git clone hyparxis-full.bundle magnum && cd magnum && git checkout master || git checkout main`.
2. Unzip kits 2, 3 and 4 at `/home/claude` as well: their paths fall into place.
3. Unzip each picture pack to `/home/claude/ship/pack_...` as `ship/dbchain.sh` and `tools/gen_pack_registry.py` name them.
4. Books go back under `/home/claude/lib` (paths in `archive/mining/MINING_QUEUE.json`).
5. Install JDK 21, Android SDK 34, Gradle 8.14, Python with pymupdf and opencv; write `magnum/local.properties` with `sdk.dir=`.
6. Build: `ship/dbchain.sh` (content), then `ship/tail_build.sh` (release). Handover: `proj/NEXT_SESSION.md`. Rules: `proj/decisions/OWNER_RULINGS.md`.

## The signing key
Kit 2 holds the key file. Its password is NOT in any kit: `signing/signing.properties` was left out. Keep the password yourself, apart from the kit. Without both, a new build cannot install over the app on your phone.

Not in the kit, because they are yours or can be made again: API keys, raw Flow and Hugging Face downloads (the packs hold the pictures used), the books.
