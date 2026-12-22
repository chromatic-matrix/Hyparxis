"""Makes an expansion pack (see ui Packs.kt): python3 -I tools/make_pack.py <id> "<title>" <version> "<about>" <out.zip> <folder>
The folder holds art_hi/, art/ and data/ as the app expects them. Files are stored uncompressed (they are already compressed)."""
import sys, os, json, zipfile, re
pid, title, ver, about, out, src = sys.argv[1:7]; OK = re.compile(r"((art_hi|art|data)/[A-Za-z0-9_][A-Za-z0-9_./-]*\.(webp|png|jpg|jpeg|json)|film/[A-Za-z0-9_][A-Za-z0-9_-]*\.(mp4|webm))$")
files = sorted(os.path.relpath(os.path.join(r, f), src).replace(os.sep, "/") for r, _, fs in os.walk(src) for f in fs)
take = [f for f in files if OK.match(f) and ".." not in f]; skip = [f for f in files if f not in take and f != "pack.json"]
with zipfile.ZipFile(out, "w", zipfile.ZIP_STORED) as z:
    z.writestr("pack.json", json.dumps({"id": pid, "title": title, "version": ver, "about": about, "files": len(take), "bytes": sum(os.path.getsize(os.path.join(src, f)) for f in take)}))
    for f in take: z.write(os.path.join(src, f), f)
print("pack", out, len(take), "files", os.path.getsize(out) // 1000000, "MB", "skipped", skip[:5])
