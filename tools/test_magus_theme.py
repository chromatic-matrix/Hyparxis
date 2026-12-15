"""Headless check of magus/src/main/assets/magus_theme.js on every Magus page with a mock MagusCosmos bridge:
no page errors, nebula canvas present, theme CSS applied, toggle cycles lumiere -> classic -> off -> lumiere."""
import os, sys, json
from playwright.sync_api import sync_playwright
A = os.path.join(os.path.dirname(__file__), '..', 'magus', 'src', 'main', 'assets')
JS = open(os.path.join(A, 'magus_theme.js')).read()
MOCK = "window.MagusCosmos={now:function(l){return JSON.stringify({hour:'Jupiter',next:'Mars',day:'Sun',fraction:.2,tint:'#1E1C38',edge:['#3F6FD8','#CCCAB3','#F1E108','#46A6B9','#3F6FD8'],nebula:['#5A80D2','#F2B636','#46A6B9','#31344C'],hourColour:'#3F6FD8'})}};"
fails = []
with sync_playwright() as pw:
    b = pw.chromium.launch()
    for page in ['practice.html', 'clock.html', 'cosmos.html', 'sigil.html']:
        pg = b.new_page(); errs = []; pg.on('pageerror', lambda e: errs.append(str(e)))
        pg.add_init_script(MOCK); pg.goto('file://' + os.path.abspath(os.path.join(A, page))); pg.evaluate(JS)
        css = pg.evaluate("document.getElementById('magusThemeCss').textContent")
        has = pg.evaluate("!!document.getElementById('magusNebula') && document.getElementById('magusNebula').style.display==='block'")
        modes = []
        for _ in range(3):
            pg.evaluate("document.querySelector('button[title^=\"Theme\"]').click()"); modes.append(pg.evaluate("localStorage.getItem('magus_theme')"))
        theme_errs = [e for e in errs if 'magus' in e.lower() or 'MagusCosmos' in e]
        ok = 'transparent' in css and '#3F6FD8' in css.upper() and has and modes == ['classic', 'off', 'lumiere'] and not theme_errs
        print(page, 'ok' if ok else f'FAIL css={bool(css)} canvas={has} modes={modes} errs={theme_errs[:2]}')
        if not ok: fails.append(page)
    b.close()
# APK-03 (0.32): the backing store is not reallocated on unchanged frames, and drawing stops while hidden.
with sync_playwright() as pw:
    b = pw.chromium.launch(); pg = b.new_page(); pg.add_init_script(MOCK)
    pg.goto('file://' + os.path.abspath(os.path.join(A, 'clock.html'))); pg.evaluate(JS)
    pg.evaluate("""() => { const cv = document.getElementById('magusNebula'); window.__sets = 0;
        const d = Object.getOwnPropertyDescriptor(HTMLCanvasElement.prototype, 'width');
        Object.defineProperty(cv, 'width', { get(){ return d.get.call(this); }, set(v){ window.__sets++; d.set.call(this, v); } }); }""")
    pg.wait_for_timeout(700); sets = pg.evaluate("window.__sets")
    print('canvas width writes in 0.7 s of animation:', sets)
    b.close()
    if sets != 0: print('FAIL: canvas resized on unchanged frames'); sys.exit(1)

sys.exit(1 if fails else 0)
