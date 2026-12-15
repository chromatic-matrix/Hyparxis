/* Nebula glass theme for Magus pages (1.10.0). Injected after each page loads; changes only colours and the background.
   Colours come from the app (MagusCosmos bridge: planetary hour, next hour, day ruler, Lumiere paints). Toggle with the
   ✦ button (stored per device). Respects the phone's reduced-motion setting. */
(function () {
  if (window.__magusTheme) return; window.__magusTheme = true;
  var KEY = 'magus_theme', mode = localStorage.getItem(KEY) || 'lumiere';   // lumiere | classic | off
  var mq = window.matchMedia && matchMedia('(prefers-reduced-motion: reduce)'), still = !!(mq && mq.matches);
  // audit APK-03 (0.32): follow later changes of the setting, not only the first sample
  if (mq && mq.addEventListener) mq.addEventListener('change', function (e) { still = e.matches; kick(); });
  var st = document.createElement('style'); st.id = 'magusThemeCss'; document.head.appendChild(st);
  // floor for views sized in vh, in case the WebView reports a tiny viewport height (owner screenshot, 1.20.0); applies in every theme mode
  var fix = document.createElement('style'); fix.id = 'magusSizeFix';
  fix.textContent = '#treeSvg{min-height:min(118vw,640px)}#graph3d,#solar,#mind{min-height:min(110vw,620px)}canvas.full{min-height:280px}';
  document.head.appendChild(fix);
  var cv = document.createElement('canvas'); cv.id = 'magusNebula';
  cv.style.cssText = 'position:fixed;inset:0;width:100vw;height:100vh;z-index:-1;pointer-events:none';
  document.body.prepend(cv);
  var btn = document.createElement('button'); btn.textContent = '✦'; btn.title = 'Theme: nebula glass / classic / off';
  btn.style.cssText = 'position:fixed;right:10px;bottom:10px;z-index:9999;border-radius:50%;width:40px;height:40px;padding:0;font-size:18px;opacity:.75';
  btn.onclick = function () { mode = mode === 'lumiere' ? 'classic' : mode === 'classic' ? 'off' : 'lumiere'; localStorage.setItem(KEY, mode); refresh(); kick(); };
  document.body.appendChild(btn);
  var C = {}; var stars = []; for (var i = 0; i < 150; i++) stars.push([Math.random(), Math.random(), Math.random()]);
  function rgba(h, a) { var n = parseInt(h.slice(1), 16); return 'rgba(' + (n >> 16 & 255) + ',' + (n >> 8 & 255) + ',' + (n & 255) + ',' + a + ')'; }
  function refresh() {
    try { C = JSON.parse(window.MagusCosmos ? MagusCosmos.now(mode === 'lumiere') : '{}'); } catch (e) { C = {}; }
    if (mode === 'off' || !C.tint) { st.textContent = ''; cv.style.display = 'none'; return; }
    cv.style.display = 'block';
    var e = C.edge.join(',');
    st.textContent =
      'html,body{background:transparent!important}' +
      ':root{--pan:' + rgba(C.tint, .62) + ';--pan2:' + rgba(C.tint, .78) + ';--card:' + rgba(C.tint, .62) + ';--line:' + rgba(C.hourColour, .45) + ';--gold:' + (mode === 'lumiere' ? '#F1E108' : '#e3c169') + '}' +
      // sticky bars get a solid base under the tint: Android WebView often skips backdrop-filter, and a see-through
      // sticky header lets scrolled text show through it (owner screenshot, Magus 1.18.0)
      'header,.magus-sticky{background:linear-gradient(90deg,' + rgba(C.hourColour, .35) + ',rgba(8,8,15,.55)),linear-gradient(#100E22,#100E22)!important;box-shadow:0 6px 18px rgba(0,0,0,.45)}' +
      '.card,.panel,section,details{border-image:linear-gradient(90deg,' + e + ') 1}';
  }
  var ctx = cv.getContext('2d'), t0 = Date.now(), W = 0, H = 0, DPR = 1, bg = null, timer = 0;
  // audit APK-03 (0.32): the backing store is sized only when the window really changes size (assigning width/height every
  // frame reallocated and cleared it), the pixel ratio is capped at 2 for a soft background, and the background
  // gradient is built once per size instead of every frame.
  function fit() {
    var d = Math.min(window.devicePixelRatio || 1, 2), w = Math.round(innerWidth * d), h = Math.round(innerHeight * d);
    if (w !== W || h !== H || d !== DPR) { W = cv.width = w; H = cv.height = h; DPR = d;
      bg = ctx.createLinearGradient(0, 0, 0, h); bg.addColorStop(0, '#31344C'); bg.addColorStop(.5, '#0B0A1A'); bg.addColorStop(1, '#07061A'); }
  }
  addEventListener('resize', function () { fit(); kick(); });
  // no drawing while the page is hidden (WebView paused, app in the background, another tab)
  document.addEventListener('visibilitychange', function () { if (document.hidden) { clearTimeout(timer); timer = 0; } else kick(); });
  function kick() { if (!timer) frame(); }
  function frame() {
    timer = 0;
    if (document.hidden) return;
    if (cv.style.display !== 'none' && C.nebula) {
      fit(); var w = W, h = H, devicePixelRatio = DPR, g = bg;
      ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);
      var a = still ? 1.9 : (Date.now() - t0) / 90000 * 2 * Math.PI;
      C.nebula.forEach(function (col, i) {
        var ph = a + i * 1.7, cx = w * (.5 + .32 * Math.cos(ph + i)), cy = h * (.35 + .28 * Math.sin(ph * .8 + i * 2)), r = w * (.55 + .1 * i);
        var rg = ctx.createRadialGradient(cx, cy, 0, cx, cy, r); rg.addColorStop(0, rgba(col, .34)); rg.addColorStop(.5, rgba(col, .10)); rg.addColorStop(1, 'rgba(0,0,0,0)');
        ctx.fillStyle = rg; ctx.fillRect(0, 0, w, h);
      });
      var tw = still ? .5 : .5 + .5 * Math.sin((Date.now() - t0) / 1300);
      stars.forEach(function (s, i) { ctx.fillStyle = 'rgba(255,255,255,' + ((.25 + .6 * s[2]) * (i % 3 ? 1 : .55 + .45 * tw)) + ')';
        ctx.beginPath(); ctx.arc(s[0] * w, s[1] * h, (0.6 + 1.6 * s[2]) * devicePixelRatio, 0, 7); ctx.fill(); });
    }
    // ~15 fps soft drift; nothing scheduled when motion is reduced, the canvas is off, or the page is hidden
    if (!still && cv.style.display !== 'none' && !document.hidden) timer = setTimeout(function () { requestAnimationFrame(frame); }, 66);
  }
  function markSticky() {   // any other sticky/fixed bar the page uses (not our own canvas or button)
    document.querySelectorAll('body *').forEach(function (el) {
      if (el === cv || el === btn || el.tagName === 'HEADER') return;
      var p = getComputedStyle(el).position;
      if ((p === 'sticky' || p === 'fixed') && el.offsetHeight > 20 && el.offsetWidth > innerWidth * .5) el.classList.add('magus-sticky');
    });
  }
  refresh(); markSticky(); fit(); frame(); setInterval(function () { refresh(); kick(); }, 30000);
})();
