# Build brief: Private tarot deck importer (Arcana Magnum, Android (Kotlin, Jetpack Compose))

## Goal
Let the owner import a tarot deck he owns (a folder or zip of 78 card images) into app-private storage, match each image to the app's card entries, validate all 78 cards, and choose which deck the tarot screens show, without bundling unlicensed art.

## Constraints
- Images are copied only into app-private storage; nothing leaves the phone (private storage, no overwrite of bundled assets)
- Validate input: reject paths with '..', non-image files, files over 20 MB, more than 200 entries
- The court mapping follows the user's existing Book T / by-name setting; the priority is to never assign one image to two cards (conflict -> report)
- Untrusted input: zip contents are treated as hostile
- Session state recorded in the handoff file

## Sources
- Book T court equivalence (DIV-0004)
- V7 spec tarot_deck.schema.json

## Assumptions
- File names carry the card name or number (e.g. 'ace_of_cups.jpg', '00-fool.png', 'XVI Tower.webp')
- Court names may follow Waite (Page/Knight/Queen/King) or Golden Dawn/Thoth (Princess/Prince/Queen/Knight-King)

## Permissions
- Storage Access Framework picker only; no broad storage permission

## Licences
- Imported art is the owner's private copy; never bundled into the APK or uploaded

## UX
- Import button on the Tarot screen
- Match report with thumbnails and a list of unmatched cards
- Deck chooser chips
- Delete deck

## Requirements
- **REQ-001** (must): Match image file names to the 78 Waite card names, accepting numbers, Roman numerals, Thoth/GD titles and court-name variants
- **REQ-002** (must): Import from a zip or a folder via the system picker into app-private storage, with hostile-input checks
- **REQ-003** (must): Validate the deck and report missing cards and duplicates
- **REQ-004** (must): Choose the active deck; card pages, gallery, spreads and Opening of the Key use it, falling back to Golden Serpent per card
- **REQ-005** (should): Delete an imported deck

## Capabilities beyond the core (should / could)
- Delete an imported deck

## Tasks (dependency order)
1. core DeckMapper.kt: name mapper, court-style guess, unit tests  ← REQ-001, REQ-003
2. arcana Decks.kt: zip/folder import with path and size checks, deck index JSON, delete  ← REQ-002, REQ-005
3. Tarot screens use the active deck with per-card fallback; deck chooser, import report  ← REQ-004, REQ-003
4. Build, run tests, release receipt and handoff  ← REQ-001, REQ-002, REQ-003, REQ-004, REQ-005

## Acceptance tests
- TEST-001-1 [unit] parse: 78 sample names in each of four naming styles map to 78 distinct cards
- TEST-001-2 [unit] match: ambiguous or unknown names are reported, never guessed
- TEST-002-1 [unit] validate: entries with '..' or absolute paths are rejected
- TEST-002-2 [unit] validate: non-image and oversize entries are skipped and counted
- TEST-003-1 [unit] count: report lists exactly the missing card names
- TEST-003-2 [unit] count: a file matching a card already taken is reported as a duplicate
- TEST-004-1 [manual] manual: switching decks changes the card page image
- TEST-004-2 [manual] manual: a missing card falls back to the bundled image
- TEST-005-1 [manual] manual: deleting removes its files and the chooser entry

## Output
Return changed files, test results and a release receipt; mark any requirement not built as blocked or deferred with the reason.
