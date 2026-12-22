"""Makes a pack of newly read books: python3 -I tools/make_book_pack.py <pack id> "<title>" <version> "<about>" <out.zip> <core.sqlite> <ARCHIVE-ID> [...]
Rows come from the built content database (after gen_flags and gen_mined_items), so a pack's book reads exactly as it would inside the app. See core BookPacks.kt."""
import sys, os, json, sqlite3, tempfile, subprocess
pid, title, ver, about, out, core = sys.argv[1:7]; ids = sys.argv[7:]; db = sqlite3.connect(core); books = []
for a in ids:
    b = db.execute('SELECT book, work FROM mined_book WHERE archive_id=?', (a,)).fetchone()
    if not b: sys.exit('not in the database: ' + a)
    pre = 'MR-' + a.replace('ARCHIVE-BOOK-', '').replace('ARCHIVE-', '') + '-'
    books.append({'id': a, 'work': b[1], 'items': [list(r) for r in db.execute('SELECT kind,name,text,page,flags,flag_reason,seq FROM mined_item WHERE book=? ORDER BY id', (b[0],))],
                  'rituals': [list(r) for r in db.execute('SELECT id,name,family,layer,timing,text_status,record,flagged,flag_reason FROM ritual WHERE substr(id,1,?)=?', (len(pre), pre))]})
    print(a, b[1][:50], len(books[-1]['items']), 'items', len(books[-1]['rituals']), 'rites')
with tempfile.TemporaryDirectory() as t:
    os.makedirs(t + '/data'); json.dump({'books': books}, open(f'{t}/data/books.{pid}.json', 'w'), ensure_ascii=False, separators=(',', ':'))
    subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'make_pack.py'), pid, title, ver, about, out, t], check=True)
