# Google Flow system, 22 December 2026

**Upgrade commission, 23 December: `Hyparxis_Flow_UPGRADE_PROMPT.txt`** (`tools/flow/gen_upgrade.py`, `scenes.json`, `pieces.json`, `plates.json`, `upgrade_head.txt`): 556 pictures in 28 batches: 39 dragons, one wide scene for each of 58 tools, and a new version of every painted picture, gilded part, medallion and great frame. STEP ONE is a message for the project that is already running: tests showed the first wording gives plain storybook pictures; naming a place, four colours and a point of view gives far stronger ones.
File names: `up__<old name>` takes the old picture's place (`ui/Upgrades.kt`, a switch in Settings and "See the first version" in the viewer), `dragon__ring-<planet>` replaces the code-drawn dragon, `dragon__realm-<planet>` shows in Septem Regna, `scene__<tool>` heads the tool's screen. `tools/flow_pack.py` fits each new picture to the old one's shape, clears flat grounds and matches frame openings; pass both registries, comma-separated.
Museum works, printed figures, seals, squares and scripts have no upgrade name on purpose.
Not covered yet: code-drawn screens other than the dragons (armillary, astrolabe, portals, candle, circles).
Costs: OpenRouter is used up (the last requests were refused). Hugging Face ran out of its free daily allowance after eight pictures; FLUX 3 Klein there gives the look the owner wants.

**Main route since the evening of 22 December: one text file, `Hyparxis_Flow_MASTER_PROMPT.txt`** (the owner finds the page too complicated). 2,666 pictures in 134 batches of 20, 108 films in 7 batches, 33 music pieces. Waves one and two of the films cost 650 credits; 200 more are kept for retakes. Built by `tools/flow/gen_master.py` from `more.py`, `films.py` and the texts beside them. Untested inside Flow itself.

Accepted files become an app pack with `tools/flow_pack.py`. In 1.15 these appear in place: tab backgrounds and loops, palaces, spirits, genii, runes, hexagrams, psalms, tool tiles. Films need 1.15.

Three films were tested on Veo 3.1 Lite: a candle loop that ends on its first frame, a gate that failed, and the same gate working once the last frame was plain light.

## Older record

The working copy is the artifact "Hyparxis Flow prompt library": https://claude.ai/artifact/BzFbzpJVKziytm8Vy6gzmn. Source: `tools/flow/`. Text copies are in Drive, "Hyparxis project (main storage)".

| Asked for | Where |
|---|---|
| Master prompt and short version | Prompt kit, first two entries (`kits.js`) |
| Specialised prompts | Prompt kit, 26 in all |
| Inventory of what the app needs | 1,341 jobs built from the app's own data (`gen_flow.py`), plus the owner's 178 earlier jobs |
| Production order | 139 first, 597 next, 605 later |
| Separate copy-paste prompts | one per job, complete without the master |
| Drive intake | folder "Hyparxis Flow in"; `tools/intake_art.py` checks names, size, repeats, transparency and file type |
| Searchable phone library | the artifact; progress is saved in its database |
| Continuing without repeats | ticks remove a job from the next batch; near-identical pictures are refused at intake |
| Further opportunities | last section of the artifact |

## Plan limits, from Google's help pages on 22 December 2026
AI Pro: 150 Nano Banana 3 images a day at 1K, 75 at 2K, 500 upscales to 2K. Films use credits: 50 a day plus 1,000 a month; Veo 3.1 Lite costs 10 a film.

## Tested and not tested
14 pictures were painted with the same model family through OpenRouter (about $1.05). None had fake writing and the transparent part had real transparency. Films, music, vector prompts and anything inside Flow itself are untested.

## What needs app code before it appears in its own place
Tab backgrounds, loops, palace rooms, spirits and genii beside their entries, hexagrams, plants, stones, screen states, sounds. Until then they show in the Gallery.

## Continuing
When the owner writes "Flow folder ready": download the folder, run `python3 -I tools/intake_art.py <folder> <accepted>`, look at every accepted picture, build a pack with `tools/make_pack.py`, send it, and report the refusals with the reason.
