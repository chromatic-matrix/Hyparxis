# My talismans: folder and index format (format 1)

The owner's own pieces are private and never in Git. At build time the main session copies them into
`suite/src/main/assets/my_talismans/` (git-ignored). The Workshop tool "My talismans" (`suite/.../MyTalismans.kt`,
reader `MyPieces.kt`) reads that folder. Pieces added on the phone ("Import from phone") are copied to
app-private storage, `filesDir/my_talismans/<id>/`, each with a sidecar `piece.json` holding one piece object in the
same format. A missing or empty folder is fine: the screen says so in plain words.

## Folder

```
my_talismans/
  index.json
  jupiter_wealth_front.png      (any names; paths are relative to this folder; subfolders allowed)
  jupiter_wealth_back.png
  ...
```

## index.json

Either `{"format": 1, "pieces": [ ... ]}` or a bare array of pieces. One piece:

```json
{
  "id": "jupiter-wealth-1",
  "title": "Jupiter talisman for steady income",
  "kind": "talisman",
  "purpose": "Wealth, income and business",
  "planets": ["Jupiter"],
  "statement": "It is my will that my shop has steady sales",
  "binding": "SO MOTE IT BE AND NO HARM DONE",
  "sigil_letters": "TSMWLLHPS",
  "images": {
    "front": "jupiter_wealth_front.png",
    "back": "jupiter_wealth_back.png",
    "gazing": "jupiter_wealth_gaze.png",
    "wallpaper": "jupiter_wealth_wall.png",
    "extra": ["jupiter_wealth_detail.png"]
  },
  "sections": {
    "why": "Why this piece was chosen.",
    "contents": "What is on it, element by element, each with its source and page.",
    "consecrate": "How to consecrate it.",
    "meditate": "How to meditate with it.",
    "timing": "Timing rules.",
    "licence_to_depart": "Only where spirits are named on the piece."
  },
  "sources": ["Book, page", "..."],
  "election": "Election notes: the moment chosen and why.",
  "claim": "personal: the owner's own piece"
}
```

| Field | Required | Notes |
|---|---|---|
| id | yes (made from the title if absent) | unique, letters, digits and hyphens |
| title | yes | |
| kind | yes | one of: talisman, amulet, statement sigil, hypersigil plate, pentacle, kamea seal, psalm amulet, bind rune, angelic sigil, scarab amulet, prayer card, memory image, gazing card |
| purpose | yes | the purpose group the grid is grouped by (free text, e.g. the quiz's group names) |
| planets | no | list (or comma-separated string) of Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon; drives the planet filter and "Piece for this hour" |
| statement, binding, sigil_letters | no | shown on the key page; gazing mode can show or speak statement + binding |
| images.front | yes for a picture | the grid thumbnail and the zoomable picture |
| images.back | no | enables "Turn over" |
| images.gazing | no | used by gazing mode (falls back to front) |
| images.wallpaper | no | phone-shaped image used by "Set as wallpaper", filling the screen; otherwise the gazing image or front is centred on black |
| images.extra | no | kept with the piece |
| sections.* | no | key page text, shown in this order: why, contents, consecrate, meditate, timing, licence_to_depart |
| sources | no | list of source lines (book and real page) |
| election | no | election notes |
| claim | no | epistemic label; default "personal: the owner's own piece" |

Text is shown as written. Images: PNG, JPEG or WebP, any size (decoded to at most 4096 px on the long side for zoom).

## Rotation rule ("Piece for this hour")

The planet of the current planetary hour (the app's own hours) selects pieces whose `planets` include it; a waxing Moon
shows kind `talisman`, a waning Moon shows `amulet`, `psalm amulet` and `scarab amulet`. This is the owner's rule, not a
source's. Automatic wallpaper rotation is not built.
