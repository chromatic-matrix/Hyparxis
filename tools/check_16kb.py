"""Release gate (audit APK-01): every arm64-v8a native library in the APK must have PT_LOAD segments aligned to 16 KB
and be stored at a 16 KB-aligned offset in the zip, so the app loads on Android's 16 KB page-size devices."""
import sys, struct, zipfile
apk = sys.argv[1]; bad = []
with zipfile.ZipFile(apk) as z:
    for info in z.infolist():
        if not (info.filename.startswith('lib/arm64-v8a/') and info.filename.endswith('.so')): continue
        f = z.read(info)
        phoff = struct.unpack_from('<Q', f, 0x20)[0]; phsz = struct.unpack_from('<H', f, 0x36)[0]; phnum = struct.unpack_from('<H', f, 0x38)[0]
        al = [struct.unpack_from('<Q', f, phoff + i * phsz + 48)[0] for i in range(phnum) if struct.unpack_from('<I', f, phoff + i * phsz)[0] == 1]
        # data offset = header offset + 30 + name + extra (stored libraries only)
        with open(apk, 'rb') as raw:
            raw.seek(info.header_offset); h = raw.read(30); n, e = struct.unpack_from('<HH', h, 26); off = info.header_offset + 30 + n + e
        ok = min(al) >= 16384 and (info.compress_type != 0 or off % 16384 == 0)
        print(info.filename, 'PT_LOAD', al, 'offset', off, 'stored' if info.compress_type == 0 else 'compressed', 'ok' if ok else 'FAIL')
        if not ok: bad.append(info.filename)
sys.exit(1 if bad else 0)
