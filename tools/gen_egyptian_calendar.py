"""Egyptian day calendar from the mined record of Rankine, Heka (PGM-0011, pp. 154-172): festival and auspice per day. Facts with page refs."""
import json, sys
rec, *outs = sys.argv[1:]
d = json.load(open(rec, encoding="utf-8"))
days = [{"m": r["month"], "s": r["season"], "d": r["day"], "f": r.get("festival", ""), "a": r.get("auspice", "-"), "p": r.get("page", "")} for r in d["calendar"]]
assert len(days) == 365 and days[0]["m"] == "Djehuti" and days[-1]["m"] == "Epagomenal"
import os
lunar = {}
m = os.path.join(os.path.dirname(rec), "ARCHIVE-BOOK-PGM-0007.json")
if os.path.exists(m):
    t = json.load(open(m, encoding="utf-8"))
    for tb in t.get("tables", []):
        if tb.get("title", "").startswith("Egyptian phonemes"): lunar["letters"] = {"rows": tb["rows"], "page": tb.get("page", ""), "note": "Mogg Morgan's own proposal (labelled hypothetical in the book)"}
        if tb.get("title", "").startswith("Khonsu cosmology"): lunar["khonsu"] = {"rows": tb["rows"], "page": tb.get("page", "")}
for o in outs:
    json.dump({"source": "David Rankine, Heka (2nd ed. 2022), pp. 154-172; the book fixes month 1 day 1 at 1 August", "days": days, "lunar": lunar}, open(o + "/egyptian_calendar.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
print("egyptian_calendar.json", len(days))
