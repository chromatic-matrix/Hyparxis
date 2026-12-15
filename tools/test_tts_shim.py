"""Magus speech: practice.html + tts_shim.js against a simulated native MagusTTS bridge (headless Chromium).
Checks: lines spoken in order for N loops, rate passed through, errors reported, Stop cancels. Exit 1 on failure."""
import os, sys
from playwright.sync_api import sync_playwright
A = os.path.join(os.path.dirname(__file__), '..', 'magus', 'src', 'main', 'assets')
FAKE = """window.__spoken=[];window.__stopped=0;window.MagusTTS={available:()=>true,voices:()=>JSON.stringify([{name:'en-us-x-local',lang:'en-US'}]),
speak:(t,r,p,v,voice,id)=>{window.__spoken.push({t,r});setTimeout(()=>window.__ttsDone(id,window.__err||null),20)},stop:()=>{window.__stopped++}};"""
with sync_playwright() as pw:
    b = pw.chromium.launch(); pg = b.new_page(); errs = []; pg.on('pageerror', lambda e: errs.append(str(e)))
    pg.add_init_script(FAKE); pg.goto('file://' + os.path.abspath(A) + '/practice.html'); pg.wait_for_timeout(600)
    r = pg.evaluate("""async()=>{const $=i=>document.getElementById(i);$('pText').value='One\\nTwo';$('pLoops').value='2';$('pPause').value='0';$('pRate').value='0.8';
      $('pPlay').click();await new Promise(r=>setTimeout(r,500));const a={now:$('pNow').textContent,s:window.__spoken.map(x=>x.t),r:window.__spoken[0].r};
      window.__err='error -5';window.__spoken=[];$('pPlay').click();await new Promise(r=>setTimeout(r,200));a.err=$('pNow').textContent;
      window.__err=null;$('pPlay').click();$('pStop').click();await new Promise(r=>setTimeout(r,100));a.stop=$('pNow').textContent;return a}""")
    b.close()
ok = not errs and r['s'] == ['One', 'Two', 'One', 'Two'] and r['now'] == 'Finished.' and abs(r['r'] - 0.8) < 1e-9 and 'refused' in r['err'] and r['stop'] == 'Stopped.'
print('tts shim', 'OK' if ok else 'FAIL', r, errs); sys.exit(0 if ok else 1)
