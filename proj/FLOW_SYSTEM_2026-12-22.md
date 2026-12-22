# Google Flow system, 22 December 2026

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
