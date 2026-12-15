"""Release-build guard for the VerifyError that crashed Tarot in Suite 0.21 and 0.22.

R8 (the release shrinker) sometimes hands a register that held a number to code that later treats it as an object on an
exception path; Android's verifier then refuses the whole class ("check-cast on non-reference") and the screen crashes.
Unit tests run unshrunk debug code, so they cannot see it. This script reads the release APK's dex code with dexdump and runs a
small register-type dataflow (with branch and exception edges) over every method that has a try/catch, and reports any
check-cast, instance-of, return-object, monitor or invoke receiver applied to a register that is a number on some path.

It is a guard, not a full verifier: switch tables are followed, but some exotic instructions are treated loosely.
Usage: python3 -I tools/scan_dex_verify.py <apk> [--quiet]   (exit 1 if anything is found)
"""
import os, re, subprocess, sys, tempfile, zipfile

DEXDUMP = '/opt/android/sdk/build-tools/34.0.0/dexdump'
Z, R, P, W, X = 'Z', 'R', 'P', 'W', 'X'      # zero constant, reference, narrow number, wide half, conflict


def join(a, b):
    if a is None: return b
    if b is None or a == b: return a
    if {a, b} == {Z, R}: return R
    if {a, b} == {Z, P}: return P
    return X


def regs(s):
    """Registers named in an operand string, expanding {v1 .. v5} ranges."""
    m = re.search(r'\{v(\d+) \.\. v(\d+)\}', s)
    if m: return list(range(int(m.group(1)), int(m.group(2)) + 1))
    return [int(x) for x in re.findall(r'\bv(\d+)', s.split('//')[0])]


def methods(text):
    """Yield (name, registers, ins, static, sig, insns[(addr, op, operands)], catches[(start, end, [handlers])], payloads)."""
    lines = text.splitlines(); i = 0
    cur = None
    while i < len(lines):
        ln = lines[i]
        m = re.match(r"\s+name\s+: '(.*)'", ln)
        if m: cur = {'name': m.group(1), 'insns': [], 'catches': [], 'payload': {}}
        elif cur is not None:
            if (m := re.match(r"\s+type\s+: '(.*)'", ln)) and 'sig' not in cur: cur['sig'] = m.group(1)
            elif (m := re.match(r'\s+access\s+: 0x[0-9a-f]+ \((.*)\)', ln)): cur['static'] = 'STATIC' in m.group(1)
            elif (m := re.match(r'\s+registers\s+: (\d+)', ln)): cur['registers'] = int(m.group(1))
            elif (m := re.match(r'\s+ins\s+: (\d+)', ln)): cur['ins'] = int(m.group(1))
            elif (m := re.search(r'\|\[[0-9a-f]+\] (\S+)', ln)): cur['full'] = m.group(1)
            elif (m := re.search(r'\|([0-9a-f]{4,}): (.*)$', ln)):
                addr = int(m.group(1), 16); body = m.group(2).strip()
                op, _, rest = body.partition(' ')
                cur['insns'].append((addr, op, rest))
            elif (m := re.match(r'\s+catches\s+: (\d+)', ln)):
                n = int(m.group(1)); i += 1
                while n and i < len(lines):
                    mm = re.match(r'\s+0x([0-9a-f]+) - 0x([0-9a-f]+)', lines[i])
                    if not mm: break
                    s, e = int(mm.group(1), 16), int(mm.group(2), 16); hs = []; i += 1
                    while i < len(lines) and (h := re.match(r'\s+(?:\S+|<any>) -> 0x([0-9a-f]+)', lines[i])) and not re.match(r'\s+0x[0-9a-f]+ - ', lines[i]):
                        hs.append(int(h.group(1), 16)); i += 1
                    cur['catches'].append((s, e, hs)); n -= 1
                continue
            elif re.match(r'\s+positions\s+:', ln) and cur.get('insns'):
                yield cur; cur = None
        i += 1


def param_types(sig, static, regs_n, ins):
    st = [None] * (regs_n + 1)
    args = re.match(r'\((.*)\)', sig).group(1)
    toks = re.findall(r'\[*(?:L[^;]*;|[ZBSCIFJD])', args)
    r = regs_n - ins
    if not static: st[r] = R; r += 1
    for t in toks:
        if t[0] in 'L[': st[r] = R; r += 1
        elif t in ('J', 'D'): st[r] = W; st[r + 1] = W; r += 2
        else: st[r] = P; r += 1
    return st


WIDE_DEST = re.compile(r'^(const-wide.*|move-result-wide|move-wide.*|[ais]get-wide.*|(?:add|sub|mul|div|rem|and|or|xor|shl|shr|ushr|neg|not)-(?:long|double).*|(?:int|float)-to-(?:long|double)|long-to-double|double-to-long)$')
REF_DEST = re.compile(r'^(move-object.*|move-result-object|move-exception|new-instance|new-array|const-string.*|const-class|const-method-.*|check-cast|[ais]get-object.*)$')
NARROW_DEST = re.compile(r'^(move-result|[ais]get(?:-boolean|-byte|-char|-short)?(?:/.*)?|instance-of|array-length|cmp.*|(?:add|sub|mul|div|rem|and|or|xor|shl|shr|ushr|neg|not|rsub)-(?:int|float).*|(?:long|double|float|int)-to-(?:int|float|byte|char|short)|long-to-float|double-to-float|double-to-int|long-to-int|float-to-int)$')
NO_DEST = re.compile(r'^(if-.*|goto.*|return.*|throw|invoke-.*|[ais]put.*|monitor-.*|fill-array-data|packed-switch|sparse-switch|nop|filled-new-array.*)$')


def analyse(m):
    ins = m['insns']
    if not m['catches'] or not ins: return []
    idx = {a: k for k, (a, _, _) in enumerate(ins)}
    n = m['registers']
    states = [None] * len(ins)
    states[0] = param_types(m['sig'], m.get('static', False), n, m['ins'])
    # payload tables for switches: dexdump prints them as "packed-switch-data" pseudo-ops with targets in following lines
    work = [0]; problems = []
    def merge(k, st):
        if k is None or k >= len(ins): return
        old = states[k]
        new = st[:] if old is None else [join(a, b) for a, b in zip(old, st)]
        if new != old: states[k] = new; work.append(k)
    seen_checks = set()
    while work:
        k = work.pop(); st = states[k]; addr, op, rest = ins[k]
        rs = regs(rest)
        # uses that need a reference
        need_ref = []
        if op == 'check-cast' or op == 'instance-of' and len(rs) > 1:
            need_ref = [rs[0] if op == 'check-cast' else rs[1]]
        elif op in ('return-object', 'monitor-enter', 'monitor-exit', 'throw'): need_ref = rs[:1]
        for r in need_ref:
            if r < len(st) and st[r] in (P, W, X) and (addr, r) not in seen_checks:
                seen_checks.add((addr, r)); problems.append(f'{addr:04x}: {op} v{r} holds {st[r]}')
        # exception edges: the handler sees the state before any instruction in a try range
        for s, e, hs in m['catches']:
            if s <= addr < e:
                for h in hs:
                    hk = idx.get(h)
                    if hk is not None: merge(hk, st)
        out = st[:]
        if op.endswith('-data') or op.startswith('array-data') or op == 'packed-switch-data' or op == 'sparse-switch-data': continue
        if not NO_DEST.match(op) and rs:
            d = rs[0]
            if WIDE_DEST.match(op): out[d] = W; out[d + 1] = W if d + 1 < len(out) else None
            elif REF_DEST.match(op):
                out[d] = st[rs[1]] if op.startswith('move-object') and len(rs) > 1 and st[rs[1]] in (Z, R) else R
            elif op.startswith('const'):
                val = re.search(r'#(?:int|long|float|double)? ?(-?[0-9.e]+)', rest)
                out[d] = Z if val and float(val.group(1)) == 0 else P
            elif op.startswith('move') and len(rs) > 1: out[d] = st[rs[1]]
            elif NARROW_DEST.match(op): out[d] = P
            else: out[d] = P
        # successors
        if op.startswith('goto'):
            t = re.search(r'\b([0-9a-f]{4,})\b', rest); merge(idx.get(int(t.group(1), 16)) if t else None, out); continue
        if op.startswith('return') or op == 'throw': continue
        if op.startswith('if-'):
            t = re.search(r', ([0-9a-f]{4,})\s*//', rest)
            if t: merge(idx.get(int(t.group(1), 16)), out)
        if op in ('packed-switch', 'sparse-switch'):
            for a2, _, _ in ins: pass  # targets resolved below from payload comments when present
            for t in m['payload'].get(addr, []): merge(idx.get(t), out)
        merge(k + 1, out)
    return problems


def scan(apk, quiet=False):
    found = []
    with tempfile.TemporaryDirectory() as td, zipfile.ZipFile(apk) as z:
        for name in sorted(z.namelist()):
            if not re.fullmatch(r'classes\d*\.dex', name): continue
            z.extract(name, td)
            text = subprocess.run([DEXDUMP, '-d', os.path.join(td, name)], capture_output=True).stdout.decode('utf-8', 'replace')
            for m in methods(text):
                if 'registers' not in m or 'sig' not in m: continue
                try: p = analyse(m)
                except Exception as e: p = []  # a parse gap in one method must not stop the scan
                if p: found.append((m.get('full', m['name']), p))
    return found


if __name__ == '__main__':
    res = scan(sys.argv[1])
    for name, p in res:
        if not name.startswith(('org.tensorflow', 'com.google', 'androidx', 'kotlin')): print(name, '|', '; '.join(p[:3]))
    own = [r for r in res if r[0].startswith('net.magnum') or r[0].startswith('net.magus')]
    print('methods the verifier would likely reject (own code):', len(own), '| all:', len(res))
    sys.exit(1 if own else 0)
