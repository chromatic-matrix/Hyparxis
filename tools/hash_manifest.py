"""ARCHIVUM §4: SHA-256 of every original the owner gave us (books, uploads, owner media), with size, content-sniffed type,
exact-duplicate groups, and changes since the previous run (a changed hash on an existing path = flagged, never overwritten).
Writes archive/SOURCE_HASHES.json. Reads files only."""
import hashlib, json, os, sys, time
roots = sys.argv[2:]; out = sys.argv[1]
old = {r['path']: r for r in json.load(open(out))['files']} if os.path.exists(out) else {}
def sniff(b):
    for sig, t in [(b'%PDF', 'pdf'), (b'PK\x03\x04', 'zip/epub/docx'), (b'\x89PNG', 'png'), (b'\xff\xd8\xff', 'jpeg'), (b'RIFF', 'riff/webp'), (b'GIF8', 'gif'), (b'ID3', 'mp3')]:
        if b.startswith(sig): return t
    return 'text' if all(32 <= c < 127 or c in (9, 10, 13) for c in b[:256]) else 'other'
files = []; changed = []
for root in roots:
    for d, _, fs in os.walk(root):
        for f in fs:
            p = os.path.join(d, f)
            try:
                h = hashlib.sha256(); head = b''
                with open(p, 'rb') as fh:
                    head = fh.read(512); h.update(head)
                    for chunk in iter(lambda: fh.read(1 << 20), b''): h.update(chunk)
                r = dict(path=p, sha256=h.hexdigest(), bytes=os.path.getsize(p), type=sniff(head))
                if p in old and old[p]['sha256'] != r['sha256']: changed.append(p)
                files.append(r)
            except Exception as e: print('skip', p, e)
dup = {}
for r in files: dup.setdefault(r['sha256'], []).append(r['path'])
groups = [v for v in dup.values() if len(v) > 1]
json.dump(dict(generated=time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime()), roots=roots, count=len(files), bytes=sum(r['bytes'] for r in files),
               duplicate_groups=groups, changed_since_last=changed, files=files), open(out, 'w'), indent=0)
print('files', len(files), 'GB %.1f' % (sum(r['bytes'] for r in files) / 1e9), 'duplicate groups', len(groups), 'dup bytes wasted MB %.0f' % (sum((len(g) - 1) * os.path.getsize(g[0]) for g in groups) / 1e6), 'changed', len(changed))
