# Operation: Private tarot deck importer (Arcana Magnum)

_Organising metaphor only: the Tree of Life and the ceremonial phases arrange the same engineering content; no performance claim is made._

## Kether — crown / single intent
- Let the owner import a tarot deck he owns (a folder or zip of 78 card images) into app-private storage, match each image to the app's card entries, validate all 78 cards, and choose which deck the tarot screens show, without bundling unlicensed art.
- All 78 cards matched or the missing ones listed by name
- Imported deck selectable; Golden Serpent stays the default
- No existing data or features lost

## Chokmah — first impulse / strategy
- coding
- extraction
- research
- multimodal interpretation
- evaluation / benchmarking

## Binah — form / context and structure
- Images are copied only into app-private storage; nothing leaves the phone (private storage, no overwrite of bundled assets)
- Validate input: reject paths with '..', non-image files, files over 20 MB, more than 200 entries
- The court mapping follows the user's existing Book T / by-name setting; the priority is to never assign one image to two cards (conflict -> report)
- Untrusted input: zip contents are treated as hostile
- Session state recorded in the handoff file
- Book T court equivalence (DIV-0004)
- V7 spec tarot_deck.schema.json

## Chesed — expansion / capabilities
- Delete an imported deck

## Geburah — severity / constraints, security, rollback
- ambiguity ✓
- hallucination / unsupported certainty ✓
- prompt injection / malicious input ✓
- schema violation ✓
- uncontrolled file/system mutation ✓
- conflicting constraints ✓
- long-context drift ✓
- Storage Access Framework picker only; no broad storage permission

## Tiphareth — harmony / integrated architecture
- Match image file names to the 78 Waite card names, accepting numbers, Roman numerals, Thoth/GD titles and court-name variants
- Import from a zip or a folder via the system picker into app-private storage, with hostile-input checks
- Validate the deck and report missing cards and duplicates
- Choose the active deck; card pages, gallery, spreads and Opening of the Key use it, falling back to Golden Serpent per card

## Netzach — beauty / user experience
- Import button on the Tarot screen
- Match report with thumbnails and a list of unmatched cards
- Deck chooser chips
- Delete deck

## Hod — logic / evaluation and tests
- parse: 78 sample names in each of four naming styles map to 78 distinct cards
- match: ambiguous or unknown names are reported, never guessed
- validate: entries with '..' or absolute paths are rejected
- validate: non-image and oversize entries are skipped and counted
- count: report lists exactly the missing card names
- count: a file matching a card already taken is reported as a duplicate
- manual: switching decks changes the card page image
- manual: a missing card falls back to the bundled image
- manual: deleting removes its files and the chooser entry

## Yesod — foundation / state, memory, data
- Deck(id, name, cards: map card->file, imported_at, count)

## Malkuth — kingdom / tasks, files, release
- core DeckMapper.kt: name mapper, court-style guess, unit tests
- arcana Decks.kt: zip/folder import with path and size checks, deck index JSON, delete
- Tarot screens use the active deck with per-card fallback; deck chooser, import report
- Build, run tests, release receipt and handoff

## The working, in ceremonial order
1. **Banishing**: clear the workspace: inventory current state, back up, define rollback
2. **Circle**: set boundaries: permissions, sandbox, private data, licences
3. **Invocation**: activate dependencies and sources in order
4. **Operation**: implement tasks in dependency order
5. **Consecration**: validate: tests, schema checks, signed release receipt
6. **License to depart / Closing**: record state, handoff, clean up temporary files
