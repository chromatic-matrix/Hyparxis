"""Workbench assets from mined records: (1) index of words of power in the papyri records, (2) Testament of Solomon spirits from Lecouteux (SOL-0040)."""
import json, glob, os, re, sys
recs, *outs = sys.argv[1:]
SKIP = re.compile(r"^(spoken|locator|see |not printed|none|n/a|\(|p\.|pp\.|pdf )", re.I)
words = []
for f in sorted(glob.glob(recs + "/ARCHIVE-BOOK-PGM-*.json")):
    if ".part" in f: continue
    if not f.endswith(".v3.json") and os.path.exists(f[:-5] + ".v3.json"): continue      # a later pass replaces the earlier record
    try: d = json.load(open(f, encoding="utf-8"))
    except Exception: continue
    book = (d.get("title") or d.get("book") or os.path.basename(f)[13:-5]); book = book if isinstance(book, str) else os.path.basename(f)[13:-5]
    for r in d.get("rituals") or []:
        if not isinstance(r, dict): continue
        for w in r.get("words") or []:
            if not isinstance(w, str): continue
            w = w.strip()
            if not (3 <= len(w) <= 140) or SKIP.match(w) or "locator" in w.lower(): continue
            words.append({"w": w, "r": str(r.get("name", ""))[:140], "u": str(r.get("purpose", ""))[:160], "p": str(r.get("pages", r.get("page", "")))[:40],
                          "b": book[:70], "id": os.path.basename(f)[:-5], "e": bool(r.get("ethics_flag"))})
sol = json.load(open(recs + "/ARCHIVE-BOOK-SOL-0040.json", encoding="utf-8"))
spirits = [{"n": s.get("name", ""), "o": s.get("office", ""), "s": s.get("star", ""), "t": s.get("thwarted_by", ""), "l": s.get("labor", ""), "p": str(s.get("page", ""))}
           for s in sol.get("spirits", []) if isinstance(s, dict) and s.get("name")]
for o in outs:
    json.dump({"words": words}, open(o + "/words_of_power.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump({"source": "Claude Lecouteux, King Solomon the Magus (2022), paraphrased; the Testament of Solomon tradition", "spirits": spirits},
              open(o + "/solomon_spirits.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
print("words", len(words), "spirits", len(spirits))
