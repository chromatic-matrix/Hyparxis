#!/usr/bin/env python3
"""Art skin: museum art (CC0 / public domain) cut into the app's skin assets.

Usage: python3 -I tools/gen_art_skin.py <artpack dir> <out dir: ui/src/main/assets/art> [--only frames,bands,...] [--preview <dir>]

Reads the curated pack (manifest.json + images/, 110 works from the Met and the Art Institute of Chicago, every one flagged
public domain / open access by its museum) and writes WebP assets plus art/manifest.json, which ui/ArtSkin.kt reads:
  backdrops/  one full-bleed 1080x2400 backdrop per app area, cropped on a focal rectangle chosen by eye, graded toward the
              ARS SACRA palette (void #09090B, lapis #20306B, gold ramp) and darkened so ivory body text over the app's scrim
              keeps 7:1 (computed here by sampling, and asserted)
  frames/     gilded frames with transparent centres and transparent surroundings, nine-slice ready (slice and padding fractions)
  bands/      1080x220 header strips from illumination borders, tile panels and friezes, fading out at the bottom
  tiles/      512 px square crops of every work (picture tiles, gallery thumbnails)
  medallions/ circular crops of roundels with a thin modelled-gold ring, transparent outside
  gallery/    every work at 1400 px for the full-screen gallery (with the scrim it needs as a backdrop, in the manifest)
  pieces/     (with --painted, stage "pieces") the second painted set sliced from its sheets: painted icons, the 26 illuminated capitals
              (A-Z, verified by eye: the only lettering the app draws from art), scarabs, banners, dividers, seamless textures, Egyptian
              statuettes, archangel figures and zodiac medallions; contact sheets of every slice go to /tmp/art2_sheets/
  painted2/   (stage "batch2"; --batch2 <dir>, or <painted>/batch2 when present) the second batch of painted pictures, each described in
              prompts_batch2.json beside the folder: the 70 decan faces (Picatrix II.11 and Agrippa II.37 streams), the 17 planetary images
              (Agrippa), the 48 tool tiles and the 8 practice headers; second round: the 28 lunar mansions in three streams (Picatrix, Agrippa,
              Jackson), 24 Neteru (Clark), 26 Orphic hymn shrines (Taylor's epithets) and the 10 Sephiroth (Skinner after Liber 777). Trimmed to the painted object on its black ground, downscaled (longest
              side 1024 px; tiles 384 px), WebP q82, and indexed in art/painted2.json with each picture's caption and source exactly as given (the work alone where the pack gives no page).
              From samples3/ beside it (or --samples3 <dir>): the Tree plate with its ten sockets found and numbered as the Tree of Life,
              the Regulus medallion and two shrines (set "extras"), and the Water and Air medallions (into the manifest's medallions)
Every asset keeps its provenance (source file, title, maker, date, museum, object URL) in the manifest.
Nothing is invented: no lettering is added to any image; the works' own inscriptions are theirs.
"""
import json, math, os, re, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

Q = 82
VOID = np.array([9, 9, 11], float)
LAPIS = np.array([0x20, 0x30, 0x6B], float)
RAMP = [(0.00, (0x12, 0x0C, 0x06)), (0.18, (0x43, 0x30, 0x1C)), (0.50, (0xAE, 0x81, 0x48)), (0.80, (0xE8, 0xBD, 0x73)), (1.00, (0xF2, 0xC7, 0x58))]
IVORY = (0xF3, 0xEA, 0xD3)          # the Maximal Gold pack's ink; contrast is checked for it (stricter than white)
RUNTIME_SCRIM = 0.30                # ArtSkin.kt draws the void at this alpha over a graded backdrop
TARGET = 7.0

# ---------------------------------------------------------------- colour maths

def srgb_to_lin(c):
    c = np.asarray(c, float) / 255.0
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)

def rel_lum(rgb):
    l = srgb_to_lin(rgb)
    return 0.2126 * l[..., 0] + 0.7152 * l[..., 1] + 0.0722 * l[..., 2]

def contrast(l1, l2):
    a, b = max(l1, l2), min(l1, l2)
    return (a + 0.05) / (b + 0.05)

IVORY_L = float(rel_lum(np.array(IVORY, float)))

def worst_contrast(arr, scrim):
    """Ivory text over the image under a void scrim of alpha [scrim], blended in sRGB as Android does; the 99.5th percentile pixel."""
    small = np.asarray(Image.fromarray(arr.astype(np.uint8)).resize((max(1, arr.shape[1] // 4), max(1, arr.shape[0] // 4)), Image.BILINEAR), float)
    comp = small * (1 - scrim) + VOID * scrim
    lum = rel_lum(comp)
    return contrast(IVORY_L, float(np.percentile(lum, 99.5)))

def scrim_needed(arr):
    for s in np.arange(0.0, 0.96, 0.02):
        if worst_contrast(arr, s) >= TARGET: return round(float(s), 2)
    return 0.96

def ramp_map(t):
    t = np.clip(t, 0, 1); out = np.zeros(t.shape + (3,))
    for (a, ca), (b, cb) in zip(RAMP, RAMP[1:]):
        m = (t >= a) & (t <= b); f = ((t - a) / (b - a))[m][:, None]
        out[m] = np.array(ca) * (1 - f) + np.array(cb) * f
    return out

def luminance01(arr):
    return (0.299 * arr[..., 0] + 0.587 * arr[..., 1] + 0.114 * arr[..., 2]) / 255.0

def grade(arr, cap_lum=0.065, keep=0.62):
    """Grades toward the palette: keeps [keep] of the work's own colour, the rest from a void-lapis-gold map of its luminance,
    then compresses highlights with a soft knee until the 99.5th percentile relative luminance is under [cap_lum]."""
    L = luminance01(arr)
    pal = np.where(L[..., None] < 0.35, VOID * (1 - L[..., None] / 0.35) + LAPIS * (L[..., None] / 0.35), ramp_map((L - 0.35) / 0.65 * 0.85 + 0.1))
    mixed = arr * keep + pal * (1 - keep)
    # soft-knee darkening: scale in linear light
    lin = srgb_to_lin(mixed)
    lum = 0.2126 * lin[..., 0] + 0.7152 * lin[..., 1] + 0.0722 * lin[..., 2]
    p = float(np.percentile(lum, 99.5)) + 1e-6
    k = min(1.0, cap_lum / p)
    lin2 = lin * k
    # lift the deep shadows a touch toward lapis so the darks are not dead black
    lin2 = lin2 + srgb_to_lin(LAPIS)[None, None, :] * 0.012
    out = np.where(lin2 <= 0.0031308, lin2 * 12.92, 1.055 * np.power(np.clip(lin2, 0, None), 1 / 2.4) - 0.055) * 255
    return np.clip(out, 0, 255)

def vignette(arr, strength=0.55):
    h, w = arr.shape[:2]
    y, x = np.mgrid[0:h, 0:w]
    d = np.sqrt(((x - w / 2) / (w / 2)) ** 2 + ((y - h / 2) / (h / 2)) ** 2) / math.sqrt(2)
    v = 1 - strength * np.clip((d - 0.35) / 0.65, 0, 1) ** 1.6
    return arr * v[..., None] + VOID * (1 - v[..., None])

def cover(im, W, H, focal):
    """Crops [im] to the aspect W:H around the focal rectangle (fractions x0,y0,x1,y1) as tightly as the aspect allows, then resizes."""
    w, h = im.size; x0, y0, x1, y1 = focal
    fx0, fy0, fx1, fy1 = x0 * w, y0 * h, x1 * w, y1 * h
    fw, fh = fx1 - fx0, fy1 - fy0; aspect = W / H
    if fw / fh > aspect: cw, ch = fw, fw / aspect
    else: cw, ch = fh * aspect, fh
    if cw > w: cw, ch = w, w / aspect
    if ch > h: ch, cw = h, h * aspect
    cx, cy = (fx0 + fx1) / 2, (fy0 + fy1) / 2
    l = min(max(0, cx - cw / 2), w - cw); t = min(max(0, cy - ch / 2), h - ch)
    return im.crop((int(l), int(t), int(l + cw), int(t + ch))).resize((W, H), Image.LANCZOS)

def save_webp(im, path, q=Q):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path, "WEBP", quality=q, method=6)

# ---------------------------------------------------------------- tables chosen by eye (from the contact sheets and full views)

# area -> (image key, focal rectangle x0,y0,x1,y1). One per area; the five tabs also get an alternate.
BACKDROPS = {
    "today":     ("G_met458971", (0.08, 0.05, 0.62, 0.95)),    # Giovanni di Paolo: the Creation, God and the circles of the world
    "cosmos":    ("E_met416926", (0.05, 0.22, 0.95, 0.98)),    # zodiac chart with Venus: the wheel of the signs
    "grimoire":  ("B_met456964", (0.03, 0.04, 0.48, 0.97)),    # Qur'an manuscript double page, gold and lapis illumination (left page)
    "workshop":  ("F_met366817", (0.18, 0.05, 0.62, 0.95)),    # Bruegel, The Alchemist
    "archive":   ("H_met335592", (0.12, 0.08, 0.88, 0.98)),    # interior of Strasbourg Cathedral
    "tarot":     ("B_met469963", (0.05, 0.05, 0.95, 0.95)),    # Last Judgment leaf, Book of Hours
    "angels":    ("G_met360117", (0.10, 0.02, 0.90, 0.75)),    # Durer, St Michael fighting the dragon
    "kemet":     ("C_met550791", (0.05, 0.02, 0.95, 0.98)),    # painted panel of Tabakenkhonsu
    "psalms":    ("B_met455250", (0.10, 0.02, 0.98, 0.98)),    # illuminated frontispiece
    "geometry":  ("I_met454361", (0.03, 0.02, 0.97, 0.98)),    # star and hexagon tile panel
}
ALT_BACKDROPS = {
    "today2":    ("E_aic106550", (0.05, 0.08, 0.95, 0.95)),    # Durer, celestial map of the northern sky
    "cosmos2":   ("E_met923639", (0.20, 0.10, 0.85, 0.92)),    # astrolabe 1462
    "grimoire2": ("B_met451286", (0.05, 0.05, 0.95, 0.95)),    # rosette (shamsa) of Shah Jahan
    "workshop2": ("E_met451699", (0.15, 0.08, 0.85, 0.92)),    # planispheric astrolabe
    "archive2":  ("H_met382200", (0.15, 0.08, 0.75, 0.98)),    # Roberts, Temple at Dendur
}

# header bands: key -> (image key, focal rectangle)
BANDS = {
    "geese":     ("C_met544531", (0.0, 0.05, 1.0, 0.95)),
    "relief":    ("C_met548212", (0.0, 0.0, 1.0, 0.55)),
    "iznik":     ("I_met454352", (0.04, 0.05, 0.96, 0.36)),
    "stars":     ("I_met454361", (0.0, 0.10, 1.0, 0.32)),
    "illum":     ("B_met456964", (0.02, 0.06, 0.98, 0.22)),
    "shamsa":    ("B_met451286", (0.05, 0.30, 0.95, 0.60)),
    "tapestry":  ("I_aic2102", (0.02, 0.02, 0.98, 0.16)),
    "carpet":    ("I_met450716", (0.02, 0.02, 0.98, 0.14)),
}
# area -> band key
# rejected by eye: a border tile on its grey mount, the Hebrew Bible's gutter and margins, a marbled margin with nothing in it, and the zodiac
# woodcut (too coarse at this crop)
AREA_BANDS = {"today": "shamsa", "cosmos": "stars", "grimoire": "illum", "workshop": "iznik", "archive": "tapestry", "tarot": "carpet",
              "angels": "illum", "kemet": "geese", "psalms": "illum", "geometry": "stars"}

# frames: key -> config. mode: natural (own colours) or gold (luminance through the gold ramp).
# tol_out / tol_in: colour distance that still counts as the backdrop outside / the opening inside.
# slice: nine-slice cut as fractions of the cropped frame (corners keep their aspect; edges tile).
FRAMES = {
    "gilt_acanthus":  {"src": "A_met459723", "mode": "natural", "tol_out": 70, "tol_in": 40, "dark_bg": True},
    "cassetta":       {"src": "A_met460359", "mode": "natural", "tol_out": 40, "tol_in": 60, "grow": 9},
    "carved_dark":    {"src": "A_met189531", "mode": "gold", "tol_out": 70, "tol_in": 46},
    "canaletto":      {"src": "A_met460432", "mode": "gold", "tol_out": 34, "tol_in": 30, "holes": 0},
    "scrolls":        {"src": "A_met460553", "mode": "gold", "tol_out": 30, "tol_in": 26, "gamma": 2.1},
    "louis":          {"src": "A_met461358", "mode": "gold", "tol_out": 34, "tol_in": 30},
    "rococo":         {"src": "A_met209073", "mode": "gold", "tol_out": 22, "tol_in": 18},
    # pen-and-ink designs on paper: the paper is keyed out and the ink becomes gold; [crop] keeps the frame and leaves the maker's notes
    # outside it, [clear] empties the inside (a note and a collector's stamp sit there on the rococo sheet)
    "rococo_design":  {"src": "A_met335803", "mode": "ink", "crop": (0.055, 0.065, 0.945, 0.945), "clear": (0.215, 0.235, 0.79, 0.855), "slice": None},
    "pencil_design":  {"src": "A_met367290", "mode": "ink", "crop": (0.14, 0.14, 0.872, 0.862), "clear": (0.25, 0.228, 0.765, 0.772), "slice": None},
}
# rejected by eye: A_met461586 (a white mount and a strip of wall stay round the frame), A_met209056 (pale frame on a pale wall: ragged cut),
# A_met461728 (crest and feet: a nine-slice repeats them along every edge)

# medallions: key -> (image key, cx, cy, r as fractions of the image width/height/min side)
MEDALLIONS = {
    "shamsa":      ("B_met451286", 0.500, 0.500, 0.36),
    "shamsa2":     ("B_met451288", 0.500, 0.505, 0.37),
    "zodiac_disc": ("E_aic68106", 0.500, 0.500, 0.30),
    "astrolabe":   ("E_met923639", 0.508, 0.560, 0.36),
    "astrolabe2":  ("E_met444408", 0.500, 0.640, 0.31),
    "astrolabe3":  ("E_met451699", 0.505, 0.565, 0.33),
    "scarab":      ("C_met552844", 0.500, 0.500, 0.30),
    "creation":    ("G_met458971", 0.290, 0.660, 0.34),
    "zodiac_wheel":("E_met416926", 0.490, 0.640, 0.35),
    "intaglio":    ("F_met248222", 0.500, 0.480, 0.33),
    "harpocrates": ("F_met253781", 0.500, 0.490, 0.34),
    "temple_round":("D_met386636", 0.500, 0.500, 0.46),
    "sundial":     ("E_met202011", 0.500, 0.500, 0.40),
}

# rejected by eye: a quilt star and a tile star (crops too coarse to read as roundels), the lion-headed god intaglio (its grey ground shows)

# tiles: key -> (cx, cy, zoom) override of the default centre crop; "contain" shows the whole work (frames: their empty centres would fill the tile)
TILE_FOCUS = {
    "B_met456964": (0.25, 0.5, 1.0), "B_met773026": (0.7, 0.5, 1.0), "B_met919132": (0.5, 0.5, 1.0), "B_met454664": (0.3, 0.5, 1.0),
    "B_met468539": (0.62, 0.5, 1.0), "C_met544531": (0.55, 0.5, 1.0), "C_met548212": (0.55, 0.5, 1.0), "C_met548575": (0.62, 0.5, 1.0),
    "C_met552816": (0.5, 0.45, 1.0), "C_met552844": (0.5, 0.5, 1.0), "D_met398043": (0.55, 0.55, 1.0), "E_aic268320": (0.6, 0.5, 1.0),
    "E_met416926": (0.5, 0.62, 1.0), "E_met923639": (0.5, 0.56, 1.1), "E_met444408": (0.5, 0.62, 1.25), "E_met451699": (0.5, 0.56, 1.15),
    "E_aic90589": (0.5, 0.62, 1.15), "E_met207816": (0.5, 0.5, 1.0), "F_met366817": (0.4, 0.45, 1.0), "F_met544243": (0.5, 0.5, 1.0),
    "G_met458971": (0.3, 0.6, 1.0), "G_met471975": (0.5, 0.5, 1.0), "H_met363049": (0.38, 0.45, 1.0), "H_met382200": (0.45, 0.45, 1.0),
    "H_met400194": (0.45, 0.45, 1.0), "H_met931397": (0.5, 0.45, 1.0), "I_aic2102": (0.5, 0.5, 1.0), "D_met254925": (0.5, 0.35, 1.0),
    "D_met242223": (0.5, 0.35, 1.4), "D_met253575": (0.5, 0.45, 1.3), "D_met255881": (0.5, 0.4, 1.2), "C_met553002": (0.5, 0.45, 1.0),
    "C_aic160171": (0.5, 0.3, 1.0), "G_met464358": (0.5, 0.4, 1.0), "G_met360117": (0.5, 0.35, 1.0), "G_met397057": (0.5, 0.35, 1.0),
    "G_aic55330": (0.5, 0.35, 1.0), "G_aic8390": (0.5, 0.4, 1.0), "H_aic118101": (0.5, 0.45, 1.3), "H_aic13404": (0.5, 0.42, 1.5),
}

# ---------------------------------------------------------------- stages

def rgb(path):
    return Image.open(path).convert("RGB")

def provenance(m):
    return {"source": os.path.basename(m["file"]), "title": m.get("title", ""), "maker": m.get("maker", ""), "date": m.get("date", ""),
            "culture": m.get("culture_place", ""), "medium": m.get("medium", ""), "museum": m.get("museum", ""), "url": m.get("object_url", ""),
            "licence": "public domain (CC0) per museum"}

def brightest_cap(a, scrim, target=TARGET + 0.4, keep=0.62, vig=0.6):
    """The highest highlight cap that still keeps ivory text at [target] over the graded, vignetted image under [scrim]."""
    small = np.asarray(Image.fromarray(a.astype(np.uint8)).resize((max(1, a.shape[1] // 4), max(1, a.shape[0] // 4)), Image.BILINEAR), float)
    lo, hi = 0.01, 0.5
    for _ in range(14):
        mid = (lo + hi) / 2
        g = grade(small, mid, keep)
        if worst_contrast(vignette(g, vig) if vig > 0 else g, scrim) >= target: lo = mid
        else: hi = mid
    return lo

def make_backdrop(img, focal, W=1080, H=2400):
    im = cover(img, W, H, focal)
    a = np.asarray(im, float)
    cap = brightest_cap(a, RUNTIME_SCRIM, target=TARGET + 0.8)
    while True:   # the cap was found on a quarter-size copy: confirm on the full image, and tighten if a highlight slipped through
        g = vignette(grade(a, cap), 0.6); c = worst_contrast(g, RUNTIME_SCRIM)
        if c >= TARGET or cap < 0.012: break
        cap *= 0.9
    a = g
    assert c >= TARGET, f"backdrop contrast {c:.2f} < {TARGET}"
    return Image.fromarray(a.astype(np.uint8)), c

def make_band(img, focal, W=1080, H=220):
    im = cover(img, W, H, focal)
    a0 = np.asarray(im, float)
    cap = brightest_cap(a0, 0.0, target=TARGET + 0.8, keep=0.7, vig=0)
    while True:
        a = grade(a0, cap_lum=cap, keep=0.7); c = worst_contrast(a, 0.0)
        if c >= TARGET or cap < 0.012: break
        cap *= 0.9
    assert c >= TARGET, f"band contrast {c:.2f} < {TARGET}"
    alpha = np.ones((H, W))
    y = np.arange(H) / (H - 1)
    alpha *= np.clip((1.0 - y) / 0.45, 0, 1)[:, None] ** 1.2            # fades to transparent over the bottom 45%
    alpha[:, :] = np.minimum(alpha, 1.0)
    out = np.dstack([a, alpha * 255]).astype(np.uint8)
    return Image.fromarray(out, "RGBA"), c

def components_like(arr, seeds, tol):
    """Pixels within [tol] (RGB distance) of any seed colour, as labelled components."""
    d = np.full(arr.shape[:2], 1e9)
    for s in seeds: d = np.minimum(d, np.sqrt(((arr - np.array(s, float)) ** 2).sum(-1)))
    like = d < tol
    lab, n = ndimage.label(like)
    return like, lab

def make_ink_frame(img, cfg):
    """A pen-and-ink frame design: paper keyed out, ink density becomes alpha, colour from the gold ramp (denser ink, brighter gold)."""
    w, h = img.size; c = cfg["crop"]; cl = cfg["clear"]
    im = img.crop((int(c[0] * w), int(c[1] * h), int(c[2] * w), int(c[3] * h)))
    a = np.asarray(im, float); L = luminance01(a)
    paper = ndimage.median_filter(L, size=31)                          # local paper tone (follows stains and folds)
    d = np.clip((paper - L) / np.maximum(paper, 0.2), 0, 1)
    lo, hi = 0.06, max(0.2, float(np.percentile(d, 99.5)))
    d = np.clip((d - lo) / (hi - lo), 0, 1) ** 0.75
    cw, ch = im.size
    x0, y0, x1, y1 = [int(round((cl[i] - c[i % 2]) / (c[2 + i % 2] - c[i % 2]) * (cw if i % 2 == 0 else ch))) for i in range(4)]
    d[y0:y1, x0:x1] = 0
    col = ramp_map(0.42 + 0.58 * d)
    rgba = np.dstack([col, np.clip(d * 1.25, 0, 1) * 255]).astype(np.uint8)
    out = Image.fromarray(rgba, "RGBA")
    pad = (x0 / cw, y0 / ch, (cw - x1) / cw, (ch - y1) / ch)
    scale = min(1.0, 1000 / max(out.size))
    if scale < 1: out = out.resize((int(out.width * scale), int(out.height * scale)), Image.LANCZOS)
    return out, [round(float(p), 4) for p in pad]

def make_frame(img, entry, cfg):
    if cfg["mode"] == "ink": return make_ink_frame(img, cfg)
    a = np.asarray(img, float); h, w = a.shape[:2]
    # outside: components of backdrop-like pixels touching the image border (seeded by colours sampled round the edge)
    border_px = np.concatenate([a[0, :], a[-1, :], a[:, 0], a[:, -1]])
    seeds = [border_px[i] for i in np.linspace(0, len(border_px) - 1, 24).astype(int)]
    like, lab = components_like(a, seeds, cfg["tol_out"])
    edge_labels = set(np.unique(np.concatenate([lab[0, :], lab[-1, :], lab[:, 0], lab[:, -1]]))) - {0}
    outside = np.isin(lab, list(edge_labels))
    # opening: the component of centre-like pixels containing the middle of the museum's empty-centre rectangle
    r = entry["empty_centre_rect"]
    cx0, cy0, cx1, cy1 = int(r["left"] * w), int(r["top"] * h), int(r["right"] * w), int(r["bottom"] * h)
    mid = a[(cy0 + cy1) // 2 - 5:(cy0 + cy1) // 2 + 5, (cx0 + cx1) // 2 - 5:(cx0 + cx1) // 2 + 5].reshape(-1, 3)
    like_in, lab_in = components_like(a, [np.median(mid, 0)], cfg["tol_in"])
    lid = lab_in[(cy0 + cy1) // 2, (cx0 + cx1) // 2]
    opening = (lab_in == lid) if lid else np.zeros((h, w), bool)
    # the opening of a frame is a rectangle: fill it from the detected bbox (shrunk slightly), so stray specks inside do not stay
    ys, xs = np.nonzero(opening)
    oy0, oy1, ox0, ox1 = np.percentile(ys, 0.5), np.percentile(ys, 99.5), np.percentile(xs, 0.5), np.percentile(xs, 99.5)
    rect = np.zeros((h, w), bool); rect[int(oy0) + 2:int(oy1) - 1, int(ox0) + 2:int(ox1) - 1] = True
    opening = ndimage.binary_dilation(opening | rect, iterations=cfg.get("grow", 3))
    # openwork: gaps in the carving that show the backdrop (pixels very close to it) become transparent too
    holes = components_like(a, seeds, cfg["tol_out"] * cfg.get("holes", 0.45))[0] if cfg.get("holes", 0.45) > 0 else np.zeros((h, w), bool)
    solid = ~(outside | opening | holes)
    # a pale sight edge or mount left round the opening: cut pale pixels within 2% of the size from it
    near = ndimage.binary_dilation(opening, iterations=max(4, int(0.02 * max(w, h)))) & ~opening
    solid &= ~(near & (luminance01(a) > cfg.get("pale_cut", 0.82)))
    solid = ndimage.binary_opening(solid, iterations=2)
    lab2, n2 = ndimage.label(solid)
    if n2 > 1:   # keep the frame itself: the largest component
        sizes = ndimage.sum(solid, lab2, range(1, n2 + 1)); solid = lab2 == (1 + int(np.argmax(sizes)))
    solid = ndimage.binary_fill_holes(solid | rect) & ~rect
    ys, xs = np.nonzero(solid)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    alpha = Image.fromarray((solid * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2))
    al = np.asarray(alpha, float) / 255.0
    if cfg["mode"] == "gold":
        L = luminance01(a); vals = L[solid]
        lo, hi = np.percentile(vals, 3), np.percentile(vals, 99.7)
        t = np.clip((L - lo) / max(1e-3, hi - lo), 0, 1) ** cfg.get("gamma", 1.35)       # modelled: most of the surface in the body tones, highlights rare
        col = ramp_map(t)
    else:
        col = a
        if cfg.get("dark_bg"):   # lift the gilt a little: it was photographed on black
            col = np.clip(a * 1.08, 0, 255)
    col = np.where(solid[..., None], col, np.array([0x43, 0x30, 0x1C], float))   # the soft edge shades to the ramp's shadow, never to the photo's backdrop
    rgba = np.dstack([col, al * 255]).astype(np.uint8)[y0:y1, x0:x1]
    im = Image.fromarray(rgba, "RGBA")
    # padding: where the opening begins, as fractions of the crop
    pad = ((ox0 - x0) / (x1 - x0), (oy0 - y0) / (y1 - y0), (x1 - ox1) / (x1 - x0), (y1 - oy1) / (y1 - y0))
    scale = min(1.0, 1000 / max(im.size))
    if scale < 1: im = im.resize((int(im.width * scale), int(im.height * scale)), Image.LANCZOS)
    return im, [round(float(p), 4) for p in pad]

def nine_slice_preview(fr, slice_, W, H, border):
    """What ArtSkin.kt draws: corners at their aspect, edges tiled in whole tiles ("round")."""
    fw, fh = fr.size; l, t, r, b = [int(round(s * d)) for s, d in zip(slice_, (fw, fh, fw, fh))]
    s = border / max(1, (l + t + r + b) / 4)
    L, T, R, B = l * s, t * s, r * s, b * s
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    def put(box, dst):
        x0, y0, x1, y1 = box; dx0, dy0, dx1, dy1 = dst
        if x1 <= x0 or y1 <= y0 or dx1 - dx0 < 1 or dy1 - dy0 < 1: return
        piece = fr.crop(box).resize((max(1, int(round(dx1 - dx0))), max(1, int(round(dy1 - dy0)))), Image.LANCZOS)
        out.alpha_composite(piece, (int(round(dx0)), int(round(dy0))))
    put((0, 0, l, t), (0, 0, L, T)); put((fw - r, 0, fw, t), (W - R, 0, W, T))
    put((0, fh - b, l, fh), (0, H - B, L, H)); put((fw - r, fh - b, fw, fh), (W - R, H - B, W, H))
    def tiles(n_len, tile):
        n = max(1, round(n_len / max(1, tile))); return n, n_len / n
    n, tl = tiles(W - L - R, (fw - l - r) * s)
    for i in range(n):
        put((l, 0, fw - r, t), (L + i * tl, 0, L + (i + 1) * tl, T)); put((l, fh - b, fw - r, fh), (L + i * tl, H - B, L + (i + 1) * tl, H))
    n, tl = tiles(H - T - B, (fh - t - b) * s)
    for i in range(n):
        put((0, t, l, fh - b), (0, T + i * tl, L, T + (i + 1) * tl)); put((fw - r, t, fw, fh - b), (W - R, T + i * tl, W, T + (i + 1) * tl))
    return out

def make_tile(img, key, S=512):
    w, h = img.size
    cx, cy, z = TILE_FOCUS.get(key, (0.5, 0.5, 1.0))
    side = min(w, h) / z
    l = min(max(0, cx * w - side / 2), w - side); t = min(max(0, cy * h - side / 2), h - side)
    return img.crop((int(l), int(t), int(l + side), int(t + side))).resize((S, S), Image.LANCZOS)

def make_tile_contain(img, S=512):
    bg = Image.new("RGB", (S, S), tuple(int(v) for v in VOID))
    im = img.copy(); im.thumbnail((int(S * 0.9), int(S * 0.9)), Image.LANCZOS)
    bg.paste(im, ((S - im.width) // 2, (S - im.height) // 2)); return bg

def make_medallion(img, cx, cy, rf, S=384):
    w, h = img.size; r = rf * min(w, h); x, y = cx * w, cy * h
    crop = img.crop((int(x - r), int(y - r), int(x + r), int(y + r))).resize((S, S), Image.LANCZOS).convert("RGBA")
    ss = 4; big = S * ss
    mask = Image.new("L", (big, big), 0); d = ImageDraw.Draw(mask)
    ring_w = int(big * 0.045)
    d.ellipse((ring_w, ring_w, big - ring_w, big - ring_w), fill=255)
    mask = mask.resize((S, S), Image.LANCZOS)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0)); out.paste(crop, (0, 0), mask)
    # the ring: modelled gold (dark under-stroke, body, highlight toward the upper left)
    ring = Image.new("RGBA", (big, big), (0, 0, 0, 0)); rd = ImageDraw.Draw(ring)
    rw = int(big * 0.05); o = int(big * 0.006)
    rd.ellipse((rw // 2 + o, rw // 2 + o, big - rw // 2 + o, big - rw // 2 + o), outline=(0x43, 0x30, 0x1C, 255), width=rw)
    rd.ellipse((rw // 2, rw // 2, big - rw // 2, big - rw // 2), outline=(0xAE, 0x81, 0x48, 255), width=int(rw * 0.75))
    rd.arc((rw // 2 - o, rw // 2 - o, big - rw // 2 - o, big - rw // 2 - o), 160, 290, fill=(0xF2, 0xC7, 0x58, 255), width=max(2, rw // 4))
    rd.ellipse((rw + 2 * o, rw + 2 * o, big - rw - 2 * o, big - rw - 2 * o), outline=(0xE8, 0xBD, 0x73, 200), width=max(2, rw // 6))
    ring = ring.resize((S, S), Image.LANCZOS)
    out.alpha_composite(ring)
    return out

# tool and area pictures for the app's tiles (tool id or tile title -> image key); every key must exist in the pack
TOOL_ART = {
    # Workshop: making
    "talisman": "F_met458263", "circle": "E_aic106550", "telesmatic": "G_met466163", "amulets": "F_met556148", "plate": "B_met451286",
    "arssacra": "B_met456964", "geolab": "I_met454361", "sacarch": "H_met335592", "angels": "G_met360117", "kemet": "C_met550791",
    "cube": "I_met13884", "recite": "B_met469044", "audio": "G_met464358", "scrying": "F_met307635", "armillary": "E_met207816",
    "astrotools": "E_met416926", "practice": "E_met8026", "gallery": "A_met459723",
    # Workshop: practice
    "regna": "G_met458971", "spellbook": "B_met467520", "praesidium": "G_met360117", "portae": "G_met471975", "habits": "E_met202011",
    "counter": "F_met253781", "palace": "D_met386636", "findhour": "E_met451699", "timeline": "E_met358366", "graph": "I_met450716",
    "florilegium": "B_met475399", "herbal": "I_aic1885", "seven": "E_met923639",
    # Workshop: into the Grimoire
    "Kameas and sigils": "F_met458263", "Scripts and runes": "B_met773026",
    # Archive rooms
    "tables": "B_met454664", "pd": "B_met363562", "mylib": "B_met919132", "glossary": "B_met455250", "occsci": "E_aic268320",
    "goetia": "F_met248224", "sumerian": "C_met547283", "esoterica": "H_aic13404", "ledger": "H_met931397", "concord": "B_met468539",
    "variants": "G_aic8390", "study": "F_met366817", "journal": "E_met444408", "divjournal": "E_aic90589", "import": "H_met400194",
    "settings": "E_met202011",
    # Grimoire tiles (by title)
    "Seal gallery": "F_met458263", "Runes": "F_met544243", "Tree of Life": "G_met458971", "Symbol atlas": "F_met248222",
    "Magic squares": "I_met13884", "44 pentacles": "E_aic68106", "Olympic spirits": "E_met416926", "Goetia": "F_met248224",
    "Orphic hymns": "D_met254925", "Tarot": "B_met469963", "Geomancy": "C_met549700", "I Ching": "I_met452296", "Languages": "B_met773026",
    "Dream journal": "G_met397057", "Statement sigil": "F_met556148", "Materia": "I_aic1885", "Skinner tables": "B_met454664",
    "Liber 777": "B_aic151901", "Treasure-House": "B_met919132", "My library": "B_met363562", "Scrying": "F_met307635",
    "Hebrew amulets": "F_met458263", "Daniel's almanac": "E_met358366", "Heptameron circle": "E_aic106550", "Talismans for your chart": "E_met923639",
    "Telesmatic image": "G_met466163", "Psalms": "B_met455250", "Orphic hymns: two translations": "D_met255983", "Cube of Space": "I_met13884",
    "Orrery in 3D": "E_met207816", "Study": "F_met366817", "Daily recitations": "B_met469044", "Audio studio": "G_met464358",
    "Divination journal": "E_aic90589", "Spreads and readings": "A_met389582", "Astrology toolkit": "E_met416926", "Armillary sphere": "E_met207816",
    "The Four Worlds": "G_met458971", "Encyclopedia of Spirits": "G_met397057", "Gods of Mesopotamia": "C_met547283",
    "Hekate's lunar month": "D_met255881", "Luck and games of chance": "E_met8026", "Both versions": "G_aic8390", "Figure Atlas": "G_met347889",
    "Practice journal": "E_met444408", "Angel squares": "I_aic72855", "Talisman election": "E_met451699", "Fifteen stars": "E_met358366",
    "Full texts": "B_met467520", "Library concordance": "B_met468539", "The Psalter": "B_met475399", "Watch and listen": "G_met464358",
    "Settings": "E_met202011",
}
AREA_TILE_DEFAULT = {"today": "G_met458971", "cosmos": "E_met416926", "grimoire": "B_met456964", "workshop": "F_met366817", "archive": "H_met335592"}
AREA_MEDALLION = {"today": "creation", "cosmos": "zodiac_disc", "grimoire": "shamsa", "workshop": "astrolabe", "archive": "temple_round"}


# ---------------------------------------------------------------- painted art (second input, preferred where present)

PAINTED_NOTE = "Painted for this app with an AI image model from the owner's account, 21 Dec 2026; no lettering"
PAINTED_FRAMES = ["frame_today", "frame_cosmos", "frame_grimoire", "frame_workshop", "frame_archive", "frame_kemet", "frame_angels", "frame_tarot", "frame_wide"]
PAINTED_BACKS = {"today": "back_today", "cosmos": "back_cosmos", "grimoire": "back_grimoire", "workshop": "back_workshop", "archive": "back_archive"}
PAINTED_MEDS = ["med_sun", "med_moon", "med_mercury", "med_venus", "med_mars", "med_jupiter", "med_saturn", "med_fire", "med_water", "med_air", "med_earth"]
# painted frames whose border is even enough to be cut as a nine-slice for cards (the rest are plates only)
PAINTED_NINE = {"frame_wide"}

def painted_provenance(name):
    return {"source": name, "title": name.replace("_", " "), "maker": "", "date": "21 Dec 2026", "culture": "", "medium": "", "museum": "",
            "url": "", "licence": PAINTED_NOTE, "painted": True}

def inscribed_rect(mask):
    """The largest axis-aligned rectangle inside [mask] around its centroid: (x0, y0, x1, y1) in pixels."""
    ys, xs = np.nonzero(mask); cy, cx = int(np.median(ys)), int(np.median(xs))
    h, w = mask.shape; best = None
    left = np.zeros(h, int); right = np.zeros(h, int)
    for y in range(h):
        row = mask[y]
        if not row[cx]: left[y] = right[y] = -1; continue
        l = cx
        while l > 0 and row[l - 1]: l -= 1
        r = cx
        while r < w - 1 and row[r + 1]: r += 1
        left[y], right[y] = l, r
    lo, hi = cx - 0, cx; L, R = -10**9, 10**9
    for hh in range(0, h):
        y0, y1 = cy - hh, cy + hh
        if y0 < 0 or y1 >= h or left[y0] < 0 or left[y1] < 0: break
        L = max(L, left[y0], left[y1]); R = min(R, right[y0], right[y1])
        half = min(cx - L, R - cx)
        if half <= 0: break
        area = (2 * hh) * (2 * half)
        if best is None or area > best[0]: best = (area, cx - half, y0, cx + half, y1)
    return best[1:]

def make_painted_frame(img):
    a = np.asarray(img, float); h, w = a.shape[:2]
    dark = a.max(-1) < 30
    lab, n = ndimage.label(dark)
    edge = set(np.unique(np.concatenate([lab[0, :], lab[-1, :], lab[:, 0], lab[:, -1]]))) - {0}
    outside = np.isin(lab, list(edge))
    sizes = ndimage.sum(dark, lab, range(1, n + 1)) if n else []
    inner = [(sz, i + 1) for i, sz in enumerate(sizes) if (i + 1) not in edge]
    if not inner: return None
    cid = max(inner)[1]; centre = lab == cid
    if centre.sum() < 0.05 * h * w: return None
    centre = ndimage.binary_fill_holes(centre)
    solid = ~(outside | centre)
    al = np.asarray(Image.fromarray((solid * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.5)), float)
    ys, xs = np.nonzero(solid); y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    rgba = np.dstack([a, al]).astype(np.uint8)[y0:y1, x0:x1]
    cyx = np.nonzero(centre); bb = (cyx[1].min(), cyx[0].min(), cyx[1].max() + 1, cyx[0].max() + 1)
    ir = inscribed_rect(centre)
    W, H = x1 - x0, y1 - y0
    frac = lambda r: [round(float((r[0] - x0) / W), 4), round(float((r[1] - y0) / H), 4), round(float((r[2] - x0) / W), 4), round(float((r[3] - y0) / H), 4)]
    im = Image.fromarray(rgba, "RGBA")
    if max(im.size) > 1400:
        sc = 1400 / max(im.size); im = im.resize((int(im.width * sc), int(im.height * sc)), Image.LANCZOS)
    hole = frac(bb); text = frac(ir)
    shape = "rect" if centre.sum() > 0.93 * (bb[2] - bb[0]) * (bb[3] - bb[1]) else "round"
    return im, hole, text, shape

def make_painted_medallion(img, S=384):
    a = np.asarray(img, float)
    # some came on a black velvet square photographed on white: the white surround (touching the edge) counts as ground too
    pale = a.min(-1) > 190
    lab0, _ = ndimage.label(pale)
    edge0 = set(np.unique(np.concatenate([lab0[0, :], lab0[-1, :], lab0[:, 0], lab0[:, -1]]))) - {0}
    if edge0: a = a.copy(); a[np.isin(lab0, list(edge0))] = 0; img = Image.fromarray(a.astype(np.uint8))
    lit = a.max(-1) > 34
    lit = ndimage.binary_opening(lit, iterations=2)
    lab, n = ndimage.label(lit)
    if n == 0: return None
    sizes = ndimage.sum(lit, lab, range(1, n + 1)); body = ndimage.binary_fill_holes(lab == 1 + int(np.argmax(sizes)))
    ys, xs = np.nonzero(body); cy, cx = (ys.min() + ys.max()) / 2, (xs.min() + xs.max()) / 2
    r = max(ys.max() - ys.min(), xs.max() - xs.min()) / 2 * 1.01
    im = img.crop((int(cx - r), int(cy - r), int(cx + r), int(cy + r))).resize((S, S), Image.LANCZOS).convert("RGBA")
    yy, xx = np.mgrid[0:S, 0:S]; d = np.sqrt((xx - S / 2 + 0.5) ** 2 + (yy - S / 2 + 0.5) ** 2) / (S / 2)
    soft = np.clip((1.0 - d) / 0.025, 0, 1)                              # soft circular edge
    arr = np.asarray(im, float); lum = arr[..., :3].max(-1)
    keyed = np.clip((lum - 14) / 30, 0, 1)                               # black ground fades out, the painting stays
    inside = d < 0.9
    alpha = np.where(inside, soft, soft * keyed) * 255
    arr[..., 3] = alpha
    return Image.fromarray(arr.astype(np.uint8), "RGBA")

# ---------------------------------------------------------------- painted sheets, second set (21 Dec 2026): sliced into pieces
# Each sheet holds several items on black. They are found by connected components of non-black pixels (components closer than [gap] px
# merged into one item), ordered in rows (top to bottom, then left to right, by the [rows] counts) and keyed by the table below, which was
# written by eye from the sheets. [rect] lists replace detection where it fails. Every piece: transparent black ground with a soft edge.
PIECES_NOTE = "Painted for this app with an AI image model from the owner's account, 21 Dec 2026"
L_AM = list("ABCDEFGHIJKLM"); L_NZ = list("NOPQRSTUVWXYZ")
SHEETS = {
    "icons_tabs":   {"cat": "icons", "rows": [3, 3, 3], "size": 256, "holes": 1.0, "keys": [
        ("sun_horizon", "Sun rising over the sea"), ("armillary", "Armillary sphere"), ("book", "Clasped book"),
        ("pentagram", "Pentagram with compass"), ("temple", "Temple front"), ("eye", "Eye in a triangle of rays"),
        ("key", "Key"), ("lamp", "Oil lamp"), ("lens", "Magnifying lens")]},
    "icons_tools1": {"cat": "icons", "rows": [4, 4, 4, 4], "size": 256, "holes": 1.0, "keys": [
        ("talisman_disc", "Talisman disc"), ("ritual_circle", "Ritual circle"), ("angel", "Angel at prayer"), ("scarab_icon", "Winged scarab"),
        ("grid_tablet", "Square grid tablet"), ("cube", "Cube"), ("mouth", "Mouth with sound"), ("harp", "Harp"),
        ("black_mirror", "Black mirror"), ("candle", "Candle"), ("chalice", "Chalice"), ("dagger", "Dagger"),
        ("wand", "Wand"), ("pentacle", "Pentacle"), ("censer", "Censer"), ("bell", "Bell")]},
    "icons_tools2": {"cat": "icons", "rows": [4, 4, 4, 4], "size": 256, "holes": 1.0, "keys": [
        ("tarot", "Tarot card"), ("tree", "Fruiting tree"), ("hourglass", "Hourglass"), ("quill", "Quill and scroll"),
        ("pyramid", "Stepped pyramid"), ("ankh", "Ankh"), ("owl", "Owl"), ("ouroboros", "Ouroboros"),
        ("lotus", "Lotus"), ("crescent_star", "Crescent and star"), ("scales", "Scales"), ("crown", "Crown"),
        ("rose", "Rose"), ("flaming_heart", "Flaming heart"), ("lightning", "Lightning"), ("labyrinth", "Labyrinth")]},
    "letters_am":   {"cat": "letters", "rows": [4, 4, 4, 1], "size": 256, "tile": True, "keys": [("letter_" + c, "Illuminated capital " + c) for c in L_AM]},
    "letters_nz":   {"cat": "letters", "rows": [4, 4, 4, 1], "size": 256, "tile": True, "keys": [("letter_" + c, "Illuminated capital " + c) for c in L_NZ]},
    "scarab_sheet": {"cat": "scarabs", "rows": [3, 3, 3], "size": 512, "holes": 1.0, "thr": 12, "hull": 8, "keys": [
        ("scarab_lapis", "Scarab in lapis lazuli"), ("scarab_turquoise", "Scarab in turquoise blue"), ("scarab_carnelian", "Scarab in carnelian"),
        ("scarab_jasper", "Scarab in green stone"), ("scarab_gold", "Scarab in gold"), ("scarab_obsidian", "Scarab in black stone"),
        ("scarab_amethyst", "Scarab in amethyst"), ("scarab_malachite", "Scarab in malachite"), ("scarab_winged", "Winged scarab pectoral")]},
    "banners":      {"cat": "banners", "rows": [1, 1, 1, 1, 1], "width": 1024, "gap": 6, "keys": [
        ("ribbon_parchment", "Parchment ribbon"), ("ribbon_lapis", "Lapis ribbon"), ("cartouche", "Cartouche"),
        ("plate_marble", "Marble label plate"), ("plate_gold", "Gold label plate")]},
    "dividers":     {"cat": "dividers", "rows": [1, 1, 1, 1, 1, 1], "width": 1024, "gap": 6, "keys": [
        ("div_scroll", "Acanthus scroll with rosette"), ("div_lotus", "Lotus frieze"), ("div_knot", "Interlace band"),
        ("div_wings", "Winged sun disc"), ("div_jewel", "Bar with lapis jewel"), ("div_laurel", "Laurel garland")]},
    "gods_egypt":   {"cat": "deities", "rows": [3, 3, 3], "height": 512, "gap": 10, "bg_cols": 3, "thr": 10, "grow": 4, "keys": [
        ("god_thoth", "Thoth"), ("god_isis", "Isis"), ("god_osiris", "Osiris"), ("god_horus", "Horus"), ("god_anubis", "Anubis"),
        ("god_hathor", "Hathor"), ("god_maat", "Maat"), ("god_ra", "Ra"), ("god_sekhmet", "Sekhmet")]},
    "archangels":   {"cat": "angels", "rows": [2, 2], "height": 512, "gap": 20, "keys": [
        ("angel_sword", "Angel with sword and scales"), ("angel_lily", "Angel with lily and trumpet"),
        ("angel_staff", "Angel with staff and fish"), ("angel_book", "Angel with book and flame")]},
    "scarab_hero":  {"cat": "scarabs", "rows": [1], "size": 512, "gap": 40, "keys": [("scarab_hero", "Winged scarab with sun disc")]},
    "scarab_hero2": {"cat": "scarabs", "rows": [1], "size": 512, "gap": 40, "keys": [("scarab_hero2", "Winged scarab with golden sun")]},
}
# Deities: the names a heading may carry (English, Greek-derived and the Egyptian forms Clark and the kemet tables use)
DEITY_NAMES = {
    "god_thoth": ["Thoth", "Djehuty", "Tehuti", "Djehuti", "Thot"], "god_isis": ["Isis", "Aset", "Auset", "Ast"], "god_osiris": ["Osiris", "Asar", "Ausar", "Wesir", "Usir"],
    "god_horus": ["Horus", "Heru", "Hor", "Har"], "god_anubis": ["Anubis", "Anpu", "Inpu", "Anup"], "god_hathor": ["Hathor", "Het-Her", "Hethert", "Het-Heru", "Hwt-Hr"],
    "god_maat": ["Maat", "Ma'at", "Ma’at", "Mayet"], "god_ra": ["Ra", "Re", "Ra-Horakhty", "Re-Horakhty"], "god_sekhmet": ["Sekhmet", "Sakhmet", "Sekhet"]}
ZODIAC = ["aries", "taurus", "gemini", "cancer", "leo", "virgo", "libra", "scorpio", "sagittarius", "capricorn", "aquarius", "pisces"]
PLANET_PLATES = ["sun", "moon", "mercury", "venus", "mars", "jupiter", "saturn"]
# icon for each tool (Workshop and Archive ids, Grimoire titles), area tabs and the bar's own buttons; chosen by meaning
TOOL_ICONS = {
    "talisman": "talisman_disc", "circle": "ritual_circle", "telesmatic": "angel", "amulets": "scarab_icon", "plate": "grid_tablet",
    "arssacra": "eye", "geolab": "labyrinth", "sacarch": "temple", "angels": "angel", "kemet": "ankh", "mined": "quill", "cube": "cube",
    "recite": "mouth", "audio": "harp", "scrying": "black_mirror", "armillary": "armillary", "astrotools": "crescent_star", "practice": "candle",
    "gallery": "rose", "regna": "crown", "spellbook": "book", "praesidium": "scarab_icon", "portae": "dagger", "habits": "hourglass", "counter": "bell",
    "palace": "temple", "findhour": "hourglass", "timeline": "ouroboros", "graph": "tree", "florilegium": "lotus", "herbal": "rose", "seven": "sun_horizon",
    "Kameas and sigils": "grid_tablet", "Scripts and runes": "quill",
    "tables": "grid_tablet", "pd": "quill", "mylib": "book", "glossary": "book", "occsci": "crescent_star", "goetia": "pentacle", "sumerian": "pyramid",
    "esoterica": "owl", "ledger": "scales", "concord": "lens", "variants": "scales", "study": "owl", "journal": "candle", "divjournal": "tarot",
    "import": "key", "settings": "key",
    "Seal gallery": "pentacle", "Runes": "quill", "Tree of Life": "tree", "Symbol atlas": "eye", "Magic squares": "grid_tablet", "44 pentacles": "pentacle",
    "Olympic spirits": "angel", "Goetia": "pentacle", "Orphic hymns": "harp", "Tarot": "tarot", "Geomancy": "talisman_disc", "I Ching": "hourglass",
    "Languages": "quill", "Dream journal": "crescent_star", "Statement sigil": "flaming_heart", "Materia": "chalice", "Skinner tables": "grid_tablet",
    "Liber 777": "book", "Treasure-House": "crown", "My library": "book", "Scrying": "black_mirror", "Hebrew amulets": "scarab_icon",
    "Daniel's almanac": "hourglass", "Heptameron circle": "ritual_circle", "Talismans for your chart": "talisman_disc", "Telesmatic image": "angel",
    "Psalms": "harp", "Orphic hymns: two translations": "harp", "Cube of Space": "cube", "Orrery in 3D": "armillary", "Study": "owl",
    "Daily recitations": "mouth", "Audio studio": "harp", "Divination journal": "tarot", "Spreads and readings": "tarot", "Astrology toolkit": "crescent_star",
    "Armillary sphere": "armillary", "The Four Worlds": "tree", "Encyclopedia of Spirits": "angel", "Gods of Mesopotamia": "pyramid",
    "Hekate's lunar month": "crescent_star", "Luck and games of chance": "key", "Both versions": "scales", "Figure Atlas": "eye", "Practice journal": "candle",
    "Angel squares": "grid_tablet", "Talisman election": "hourglass", "Fifteen stars": "crescent_star", "Full texts": "quill", "Library concordance": "lens",
    "The Psalter": "harp", "Watch and listen": "lamp", "Settings": "key",
}
AREA_ICONS = {"today": "sun_horizon", "cosmos": "armillary", "grimoire": "book", "workshop": "pentagram", "archive": "temple",
              "search": "lens", "help": "lamp", "settings": "key"}

def piece_provenance(title):
    return {"source": "", "title": title, "maker": "", "date": "21 Dec 2026", "culture": "", "medium": "", "museum": "", "url": "",
            "licence": PIECES_NOTE, "painted": True}

def ground_by_rows(L, cols):
    """The ground's brightness at every pixel: per row, the 35th percentile within each of [cols] vertical strips (items fill under a third of a row)."""
    h, w = L.shape; bg = np.zeros_like(L)
    for c in range(cols):
        x0, x1 = c * w // cols, (c + 1) * w // cols
        prof = np.percentile(L[:, x0:x1], 35, axis=1)
        bg[:, x0:x1] = ndimage.uniform_filter1d(prof, 15)[:, None]
    return bg

def find_items(a, n, rows, thr, gap, bg_cols=0, grow=0):
    """Bounding boxes and masks of the [n] items on a sheet, ordered by [rows]. thr: brightness over the ground; gap: merge distance."""
    L = a.max(-1)
    m = (L > ground_by_rows(L, bg_cols) + thr) if bg_cols else (L > thr)
    m = ndimage.binary_opening(m, iterations=2)
    m = ndimage.binary_closing(m, iterations=3)
    big = ndimage.binary_dilation(m, iterations=gap)
    lab, k = ndimage.label(big)
    sizes = ndimage.sum(m, lab, range(1, k + 1))
    order = np.argsort(sizes)[::-1][:n]
    items = []
    for i in order:
        comp = (lab == i + 1) & m
        ys, xs = np.nonzero(comp)
        items.append({"mask": comp, "bbox": (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1), "cy": (ys.min() + ys.max()) / 2, "cx": (xs.min() + xs.max()) / 2})
    items.sort(key=lambda it: it["cy"])
    if grow:   # dark parts of an item (Anubis is black): pixels just over the ground, joined to the item, are added to it
        low = ndimage.binary_closing((L > ground_by_rows(L, bg_cols) + grow) if bg_cols else (L > grow), iterations=2)
        ll, _ = ndimage.label(low)
        for it in items:
            ids = np.unique(ll[it["mask"]]); ids = ids[ids > 0]
            x0, y0, x1, y1 = it["bbox"]; box = np.zeros_like(low); box[max(0, y0 - 20):y1 + 20, max(0, x0 - 20):x1 + 20] = True
            it["mask"] = it["mask"] | (np.isin(ll, ids) & box)
            ys, xs = np.nonzero(it["mask"]); it["bbox"] = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
    out = []; i = 0
    for r in rows:
        out += sorted(items[i:i + r], key=lambda it: it["cx"]); i += r
    return out

def cut_piece(a, it, pad=10, hole_frac=0.02, tile=False):
    """The item as RGBA: its region (small enclosed holes filled, so dark inner work stays) on a transparent ground with a soft edge."""
    x0, y0, x1, y1 = it["bbox"]; h, w = a.shape[:2]
    x0, y0, x1, y1 = max(0, x0 - pad), max(0, y0 - pad), min(w, x1 + pad), min(h, y1 + pad)
    sub = a[y0:y1, x0:x1]
    if tile:   # an illuminated capital: a square tile, kept whole and opaque, trimmed of its edge pixel
        return Image.fromarray(a[it["bbox"][1] + 2:it["bbox"][3] - 2, it["bbox"][0] + 2:it["bbox"][2] - 2].astype(np.uint8)).convert("RGBA")
    m = it["mask"][y0:y1, x0:x1]
    filled = ndimage.binary_fill_holes(m)
    holes = filled & ~m
    hl, hn = ndimage.label(holes)
    if hn:
        hs = ndimage.sum(holes, hl, range(1, hn + 1))
        keep = np.isin(hl, [j + 1 for j, s in enumerate(hs) if s < hole_frac * m.shape[0] * m.shape[1]])
        m = m | keep
    al = np.asarray(Image.fromarray((m * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.6)), float) / 255.0
    L = sub.max(-1)
    edge = al < 0.999
    al = np.where(edge, al * np.clip((L - 8) / 40.0, 0, 1), al)        # the fringe keeps only lit pixels, so no dark halo
    return Image.fromarray(np.dstack([sub, al * 255]).astype(np.uint8), "RGBA")

def cut_round(a, S):
    """A round medallion: the largest item (threshold over its own ground) cut as a circle with a soft edge, [S] px."""
    L = a.max(-1); border = np.concatenate([L[:60, :60].ravel(), L[-60:, -60:].ravel(), L[:60, -60:].ravel(), L[-60:, :60].ravel()])
    it = find_items(a, 1, [1], max(30.0, float(np.percentile(border, 99.9)) + 20), 4)[0]
    x0, y0, x1, y1 = it["bbox"]; cx, cy = (x0 + x1) / 2, (y0 + y1) / 2; r = max(x1 - x0, y1 - y0) / 2 * 0.995
    im = Image.fromarray(a.astype(np.uint8)).crop((int(cx - r), int(cy - r), int(cx + r), int(cy + r))).resize((S, S), Image.LANCZOS).convert("RGBA")
    yy, xx = np.mgrid[0:S, 0:S]; d = np.sqrt((xx - S / 2 + 0.5) ** 2 + (yy - S / 2 + 0.5) ** 2) / (S / 2)
    arr = np.asarray(im, float).copy(); arr[..., 3] = np.clip((1.0 - d) / 0.02, 0, 1) * 255
    return Image.fromarray(arr.astype(np.uint8), "RGBA")

def fit_piece(im, cfg):
    if "size" in cfg:      # square: the item centred, its longer side to the size
        S = cfg["size"]; sc = S / max(im.size)
        im = im.resize((max(1, round(im.width * sc)), max(1, round(im.height * sc))), Image.LANCZOS)
        out = Image.new("RGBA", (S, S), (0, 0, 0, 0)); out.alpha_composite(im, ((S - im.width) // 2, (S - im.height) // 2)); return out
    if "width" in cfg: sc = cfg["width"] / im.width
    else: sc = cfg["height"] / im.height
    return im.resize((max(1, round(im.width * sc)), max(1, round(im.height * sc))), Image.LANCZOS)

def seamless(im, S=512):
    """A tile that repeats without seams: the crop at S/2, mirrored into a 2x2 block."""
    q = im.resize((S // 2, S // 2), Image.LANCZOS)
    out = Image.new("RGB", (S, S))
    out.paste(q, (0, 0)); out.paste(q.transpose(Image.FLIP_LEFT_RIGHT), (S // 2, 0))
    out.paste(q.transpose(Image.FLIP_TOP_BOTTOM), (0, S // 2)); out.paste(q.transpose(Image.ROTATE_180), (S // 2, S // 2))
    return out

TEXTURES = [("tex_lapis", "Lapis lazuli", (0, 0)), ("tex_gold", "Gold leaf", (1, 0)), ("tex_marble", "Marble", (0, 1)), ("tex_parchment", "Parchment", (1, 1))]
GOLD_LABEL = (0xE8, 0xBD, 0x73)       # gold_light: label text on dark grounds

def texture_fill_alpha(tile, under, ink, target):
    """The highest alpha at which [tile] laid over the [under] colour keeps [ink] text at [target] contrast (99.5th percentile pixel)."""
    t = np.asarray(tile, float).reshape(-1, 3)
    il = float(rel_lum(np.array(ink, float)))
    best = 0.0
    for al in np.arange(0.0, 1.001, 0.01):
        comp = t * al + np.array(under, float) * (1 - al)
        lum = rel_lum(comp)
        worst = min(contrast(il, float(np.percentile(lum, 99.5))), contrast(il, float(np.percentile(lum, 0.5))))
        if worst >= target: best = al
        else: break
    return round(float(best), 2)

def make_pieces(painted, out, man, preview):
    pieces = {}
    def pfile(name):
        for ext in (".jpg", ".png", ".webp", ".jpeg"):
            p = os.path.join(painted, name + ext)
            if os.path.exists(p): return p
        return None
    sheets_dir = "/tmp/art2_sheets"; os.makedirs(sheets_dir, exist_ok=True)
    def contact(name, ims):
        S = 200; cols = 4; rows_ = (len(ims) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * S, rows_ * (S + 24)), (70, 50, 90)); d = ImageDraw.Draw(sheet)
        for i, (k, im) in enumerate(ims):
            t = im.copy(); t.thumbnail((S - 8, S - 8)); x, y = (i % cols) * S, (i // cols) * (S + 24)
            bg = Image.new("RGBA", (S, S), (70, 50, 90, 255)); bg.alpha_composite(t.convert("RGBA"), ((S - t.width) // 2, (S - t.height) // 2))
            sheet.paste(bg.convert("RGB"), (x, y)); d.text((x + 4, y + S + 4), k, fill=(255, 255, 255))
        sheet.save(os.path.join(sheets_dir, name + ".jpg"), quality=85)
    for name, cfg in SHEETS.items():
        p = pfile(name)
        if p is None: print("pieces: missing", name); continue
        a = np.asarray(rgb(p), float)
        L = a.max(-1); border = np.concatenate([L[:60, :60].ravel(), L[-60:, -60:].ravel(), L[:60, -60:].ravel(), L[-60:, :60].ravel()])
        thr = cfg.get("thr", max(30.0, float(np.percentile(border, 99.9)) + 20))
        n = sum(cfg["rows"])
        items = find_items(a, n, cfg["rows"], thr, cfg.get("gap", 14), cfg.get("bg_cols", 0), cfg.get("grow", 0))
        assert len(items) == n, f"{name}: found {len(items)} of {n}"
        ims = []
        for j, it in enumerate(items[:cfg.get("hull", 0)]):
            ys, xs = np.nonzero(it["mask"]); pts = np.stack([xs, ys], 1)
            from scipy.spatial import ConvexHull
            hull = pts[ConvexHull(pts).vertices]
            hm = Image.new("L", (a.shape[1], a.shape[0]), 0); ImageDraw.Draw(hm).polygon([tuple(map(float, q)) for q in hull], fill=255)
            it["mask"] = np.asarray(hm) > 0
        for it, (key, title) in zip(items, cfg["keys"]):
            im = fit_piece(cut_piece(a, it, hole_frac=cfg.get("holes", 0.02), tile=cfg.get("tile", False)), cfg)
            path = f"pieces/{key}.webp"; save_webp(im, os.path.join(out, path), 84)
            pieces[key] = {"path": path, "category": cfg["cat"], "w": im.width, "h": im.height, "sheet": name, **piece_provenance(title)}
            ims.append((key, im))
        contact(name, ims); print("pieces", name, len(ims), "thr", round(thr))
    # banners: the text that sits on each (ivory under a void glaze, or warm-black ink under an ivory glaze), with the least glaze over the
    # face (the middle of the banner, its own colour only, trim excluded) that keeps labels at 4.5:1 for the 0.5th and 99.5th percentile pixel
    WARM_BLACK = (0x17, 0x12, 0x10)
    for key, sel in [("ribbon_lapis", lambda p: p[:, 2] > p[:, 0] + 40), ("ribbon_parchment", lambda p: p.min(1) > 150),
                     ("cartouche", lambda p: (p[:, 0] > p[:, 2] + 40) & (p.max(1) > 120)), ("plate_marble", lambda p: p.min(1) > 150),
                     ("plate_gold", lambda p: (p[:, 0] > p[:, 2] + 40) & (p.max(1) > 120))]:
        e = pieces.get(key)
        if e is None: continue
        im = np.asarray(Image.open(os.path.join(out, e["path"])).convert("RGBA"), float); h, w = im.shape[:2]
        reg = im[int(h * 0.2):int(h * 0.8), int(w * 0.3):int(w * 0.7)]; px = reg[reg[..., 3] > 250][:, :3]; px = px[sel(px)]
        best = None
        for ink, glaze in [(IVORY, tuple(VOID)), (WARM_BLACK, IVORY)]:
            il = float(rel_lum(np.array(ink, float)))
            for s in np.arange(0, 0.91, 0.05):
                lum = rel_lum(px * (1 - s) + np.array(glaze, float) * s)
                c = min(contrast(il, float(np.percentile(lum, 99.5))), contrast(il, float(np.percentile(lum, 0.5))))
                if c >= 4.5:
                    if best is None or s < best[2]: best = (ink, glaze, round(float(s), 2), round(c, 2))
                    break
        assert best is not None, key
        e["ink"] = "#%02X%02X%02X" % tuple(int(v) for v in best[0]); e["glaze"] = "#%02X%02X%02X" % tuple(int(v) for v in best[1]); e["alpha"] = best[2]
        e["contrast"] = best[3]; e["caps"] = {"ribbon_lapis": 0.22, "ribbon_parchment": 0.24, "cartouche": 0.16, "plate_marble": 0.2, "plate_gold": 0.2}[key]
        print("banner", key, e["ink"], "glaze", e["glaze"], e["alpha"], "contrast", e["contrast"])
    # zodiac medallions (one per file)
    ims = []
    for z in ZODIAC:
        p = pfile("zodiac_" + z)
        if p is None: continue
        im = cut_round(np.asarray(rgb(p), float), 320)
        key = "zodiac_" + z; path = f"pieces/{key}.webp"; save_webp(im, os.path.join(out, path), 84)
        pieces[key] = {"path": path, "category": "zodiac", "w": im.width, "h": im.height, **piece_provenance(z.capitalize() + " medallion")}
        ims.append((key, im))
    contact("zodiac", ims)
    # textures: the four quadrants (cut inside the black cross), made seamless; with the fill alpha that keeps text legible
    p = pfile("textures")
    if p is not None:
        src = rgb(p); W, H = src.size; ims = []
        for key, title, (qx, qy) in TEXTURES:
            m = 40; box = (qx * W // 2 + m, qy * H // 2 + m, (qx + 1) * W // 2 - m, (qy + 1) * H // 2 - m)
            t = seamless(src.crop(box), 512)
            path = f"pieces/{key}.webp"; save_webp(t, os.path.join(out, path), 80)
            e = {"path": path, "category": "textures", "w": 512, "h": 512, **piece_provenance(title)}
            if key in ("tex_lapis", "tex_gold"):
                # over the void, under ivory body text (7:1) and gold labels (4.5:1): the lower of the two alphas
                e["alpha"] = min(texture_fill_alpha(t, VOID, IVORY, TARGET), texture_fill_alpha(t, VOID, GOLD_LABEL, 4.5))
                assert e["alpha"] > 0, key
            if key == "tex_parchment":
                # the parchment theme: ink (warm black #171210) on the parchment page (#E3C5A4) with the texture laid over it
                e["alpha"] = texture_fill_alpha(t, (0xE3, 0xC5, 0xA4), (0x17, 0x12, 0x10), TARGET)
            pieces[key] = e; ims.append((key, t)); print("texture", key, e.get("alpha"))
        contact("textures", ims)
    # plates: elements, temple and the seven planets (painted frames with a dark centre); the Tree plate whole, for the gallery
    plates = man.get("plates", {}); ims = []
    for name, key, title in [("plate_elements", "elements", "Plate of the four elements")] + \
            [("plate_" + pl, "planet_" + pl, pl.capitalize() + " plate") for pl in PLANET_PLATES if pl != "saturn"]:
        pp = pfile(name)
        if pp is None: continue
        r = make_painted_frame(rgb(pp))
        if r is None: print("plate: no clear centre in", name); continue
        im, hole, text, shape = r
        if max(im.size) > 1000: sc = 1000 / max(im.size); im = im.resize((round(im.width * sc), round(im.height * sc)), Image.LANCZOS)
        path = f"plates/{key}.webp"; save_webp(im, os.path.join(out, path), 82)
        plates[key] = {"path": path, "hole": hole, "text": text, "shape": shape, "w": im.width, "h": im.height, "category": "plates", **piece_provenance(title)}
        bg = Image.new("RGBA", im.size, (70, 50, 90, 255)); bg.alpha_composite(im); d = ImageDraw.Draw(bg)
        d.rectangle([text[0] * im.width, text[1] * im.height, text[2] * im.width, text[3] * im.height], outline=(0, 255, 0), width=4)
        ims.append((key, bg)); print("plate", key, shape, text)
    # the Tree plate's ten sockets sit 1, 2, 1, 2, 1, 2, 1 down the plate, which is not the Tree of Life's arrangement
    # (1, 2, 2, 1, 2, 1, 1): the sephiroth cannot be laid in them faithfully, so it is shown whole in the gallery only. Its successor,
    # samples3/plate_tree_v2 (stage batch2, set "extras"), is laid as the Tree; its sockets are found and numbered, and the Tree screens use it
    for name, key, title in [("plate_tree", "plate_tree", "Tree plate with ten sockets"), ("plate_temple", "plate_temple", "Temple plate")]:
        pp = pfile(name)
        if pp is None: continue
        a = np.asarray(rgb(pp), float)
        it = find_items(a, 1, [1], 30, 20)[0]
        im = cut_piece(a, it, hole_frac=1.0)
        sc = 1000 / max(im.size); im = im.resize((round(im.width * sc), round(im.height * sc)), Image.LANCZOS)
        path = f"pieces/{key}.webp"; save_webp(im, os.path.join(out, path), 82)
        pieces[key] = {"path": path, "category": "plates", "w": im.width, "h": im.height, **piece_provenance(title)}
        ims.append((key, im))
    contact("plates", ims)
    man["plates"] = plates
    man["pieces"] = pieces
    man["tool_icons"] = {k: v for k, v in TOOL_ICONS.items() if v in pieces}
    man["area_icons"] = {k: v for k, v in AREA_ICONS.items() if v in pieces}
    man["deity_names"] = {k: v for k, v in DEITY_NAMES.items() if k in pieces}
    man["piece_categories"] = {"icons": "Icons", "letters": "Lettering", "scarabs": "Scarabs", "deities": "Deities", "angels": "Angels",
                               "zodiac": "Zodiac", "planets": "Planets", "plates": "Plates", "banners": "Banners", "dividers": "Dividers", "textures": "Textures"}
    missing = [v for v in set(TOOL_ICONS.values()) | set(AREA_ICONS.values()) if v not in pieces]
    assert not missing, f"icons named but not cut: {missing}"
    assert all(("letter_" + c) in pieces for c in L_AM + L_NZ), "a letter is missing"

# ---------------------------------------------------------------- batch 2: painted pictures for decans, planetary images, tools and practices
# (and, second round, the lunar mansions in three streams, the Neteru, the Orphic hymns and the Sephiroth)

BATCH2_SIZE = {"decans": 1024, "planet_images": 1024, "practice_headers": 1024, "tiles": 384,
               "mansions": 1024, "neteru": 1024, "orphic": 1024, "sephiroth": 1024}
# WebP quality: 80 for the 1024 px pictures keeps the 143 under the 25 MB cap (82 came to 25.1 MB); 82 for the small tiles
BATCH2_Q = {"decans": 80, "planet_images": 80, "practice_headers": 80, "tiles": 82, "mansions": 80, "neteru": 80, "orphic": 80, "sephiroth": 80}
BATCH2_DIR = {"decans": "decans", "planet_images": "planets", "practice_headers": "practice", "tiles": "tiles",
              "mansions": "mansions", "neteru": "neteru", "orphic": "orphic", "sephiroth": "sephiroth"}
BATCH2_LABELS = {"decans": "Decan faces (Picatrix and Agrippa)", "planet_images": "Images of the planets (Agrippa)", "tiles": "Tool tiles",
                 "practice_headers": "Daily practice", "mansions": "Lunar mansions (Picatrix, Agrippa and Jackson)", "neteru": "Neteru (Clark)",
                 "orphic": "Orphic hymns (Taylor's epithets)", "sephiroth": "Magical images of the Sephiroth (Skinner, after Liber 777)",
                 "extras": "Plates, medallions and shrines"}
BATCH2_NOTE = "Painted for this app with an AI image model from the owner's account, 21 Dec 2026, from the description named; no lettering"
# the first round (decans, planets, tiles, practice) came to 23 MB; the second round (mansions, Neteru, Orphic, Sephiroth and the extras) is
# held under 30 MB on its own, and the whole folder under the sum
BATCH2_CAP_MB = 55.0
BATCH2_ROUND2_CAP_MB = 30.0
ROUND2 = {"mansions", "neteru", "orphic", "sephiroth", "extras"}
# the sets painted from a book's words: their source line names the work and (when the prompt pack gives one) the page
PAINTED_FROM = {"decans", "planet_images", "mansions", "neteru", "orphic", "sephiroth"}
DECAN_KEY = re.compile(r"^decan_([a-z]+)_([123])_([a-z]+)$")
PLANET_KEY = re.compile(r"^planetimage_([a-z]+)_(\d+)$")
MANSION_KEY = re.compile(r"^mansion_(\d+)_([a-z]+)$")
NETER_KEY = re.compile(r"^neter_([a-z-]+)$")
ORPHIC_KEY = re.compile(r"^orphic_(\d+)_([a-z]+)$")
SEPHIRAH_KEY = re.compile(r"^sephirah_(\d+)$")
SEPHIROTH = ["Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth"]

def trim_to_object(im, thr=28, pad=0.03):
    """The painted object on its flat black ground: the square around the bright pixels' bounding box (rows and columns with more than
    0.4% of their pixels over [thr]), with [pad] of margin; the whole image when nothing stands out."""
    a = np.asarray(im, float).max(-1); h, w = a.shape
    m = a > thr
    rows = np.nonzero(m.sum(1) > 0.004 * w)[0]; cols = np.nonzero(m.sum(0) > 0.004 * h)[0]
    if len(rows) == 0 or len(cols) == 0: return im
    y0, y1, x0, x1 = rows[0], rows[-1] + 1, cols[0], cols[-1] + 1
    side = int(max(y1 - y0, x1 - x0) * (1 + 2 * pad)); cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    side = min(side, max(w, h))
    l = int(round(cx - side / 2)); t = int(round(cy - side / 2))
    out = Image.new("RGB", (side, side), (0, 0, 0)); out.paste(im.crop((max(0, l), max(0, t), min(w, l + side), min(h, t + side))), (max(0, -l), max(0, -t)))
    return out

def batch2_source_line(e):
    """The caption's source line: "Painted from the description in <source>, <page>" for the pictures painted from a book's words (the work
    alone when the prompt pack gives no page: no page is ever made up); the tool and practice pictures were composed from what the tool or
    practice does, and say so."""
    if e["set"] in PAINTED_FROM:
        page = (e.get("source_page") or "").strip()
        return f"Painted from the description in {e['source_work']}, {page}" if page else f"Painted from the description in {e['source_work']}"
    return (e.get("note") or "Interface art; scene chosen from what it is for.").rstrip(".") + "."

def caption_name(caption, before, after):
    """The name inside a caption: the words between [before] and [after] ("... image of Het-Her according to ..." -> "Het-Her")."""
    m = re.search(re.escape(before) + r"\s+(.+?)\s+" + re.escape(after), caption)
    return m.group(1).strip() if m else ""

def name_tokens(s):
    return [t for t in re.split(r"[^a-z']+", s.lower()) if t]

# ---- samples3: the pieces painted to fill gaps (21 Dec 2026): the Tree plate with ten sockets laid as the Tree of Life, the Water and
# Air medallions the element set lacked, the Regulus medallion and two shrine scenes. None was painted from a book's words.
SAMPLES3_NOTE = "Interface art, composed for this app; not painted from a book's description."
SAMPLES3_PICTURES = {
    "plate_tree_v2": "A gilded plate of the Tree of Life: ten empty sockets in the Tree's order on lapis, between a black and a white pillar.",
    "star_regulus": "Regulus, the Heart of the Lion: a crowned lion beneath its star.",
    "shrine_hekate": "A shrine of Hekate: her three-formed statue at a crossroads by night, with torches, key and two dogs.",
    "shrine_djehuti": "A shrine of Djehuti: his gilded ibis-headed statue with palette and reed pen in a temple sanctuary.",
}

def crop_plaque(img, pad=0.006):
    """A plaque photographed on a grey ground: the box of rows and columns where coloured (gold, lapis) pixels pass a quarter of the line."""
    a = np.asarray(img, float); H, W = a.shape[:2]
    m = (a.max(-1) - a.min(-1)) > 45
    rows = np.nonzero(m.sum(1) > 0.25 * W)[0]; cols = np.nonzero(m.sum(0) > 0.25 * H)[0]
    px, py = int(W * pad), int(H * pad)
    return (max(0, cols[0] - px), max(0, rows[0] - py), min(W, cols[-1] + 1 + px), min(H, rows[-1] + 1 + py))

def tree_sockets(img):
    """The ten sockets of the Tree plate: dark discs found by threshold, each refined to the circle that best fits its gold rim (rim bright,
    inside dark). Numbered as the Tree of Life is laid out facing the reader: Kether at the top; Chokmah, Chesed, Netzach on the right;
    Binah, Geburah, Hod on the left; Tiphareth, Yesod, Malkuth down the middle. Asserts the 1, 2, 2, 1, 2, 1, 1 arrangement and the
    left-right symmetry, so a plate that is not the Tree is refused. Returns [{n, x, y, r}] as fractions of the width (x, r) and height (y)."""
    a = np.asarray(img, float); L = a.max(-1); H, W = L.shape
    dark = ndimage.binary_opening(L < 28, iterations=4)
    lab, _ = ndimage.label(dark)
    cands = []
    for sl in ndimage.find_objects(lab):
        hh = sl[0].stop - sl[0].start; ww = sl[1].stop - sl[1].start
        cx0 = (sl[1].start + sl[1].stop) / 2   # the pillars at the sides are dark too: sockets lie between them
        if 0.05 * W <= hh <= 0.15 * W and 0.05 * W <= ww <= 0.15 * W and 0.15 * W < cx0 < 0.85 * W: cands.append(((sl[1].start + sl[1].stop) / 2, (sl[0].start + sl[0].stop) / 2))
    assert len(cands) == 10, f"tree plate: {len(cands)} sockets found, not 10"
    th = np.linspace(0, 2 * np.pi, 90, endpoint=False); cs, sn = np.cos(th), np.sin(th)
    def ring(x, y, R): return L[np.clip((y + R * sn).astype(int), 0, H - 1), np.clip((x + R * cs).astype(int), 0, W - 1)].mean()
    step = max(2, W // 400); reach = int(0.025 * W)
    out = []
    for cx, cy in cands:
        best = None
        for R in range(int(0.05 * W), int(0.07 * W), step):
            for dy in range(-reach, reach + 1, step):
                for dx in range(-reach, reach + 1, step):
                    sc = ring(cx + dx, cy + dy, R + 0.005 * W) - ring(cx + dx, cy + dy, R - 0.006 * W)
                    if best is None or sc > best[0]: best = (sc, cx + dx, cy + dy, R)
        out.append(best[1:])
    rmed = float(np.median([o[2] for o in out]))
    pts = sorted(out, key=lambda o: o[1])
    rows, cur = [], [pts[0]]
    for p in pts[1:]:
        if abs(p[1] - cur[-1][1]) < rmed: cur.append(p)
        else: rows.append(cur); cur = [p]
    rows.append(cur)
    assert [len(r) for r in rows] == [1, 2, 2, 1, 2, 1, 1], f"tree plate: rows {[len(r) for r in rows]}, not the Tree's 1, 2, 2, 1, 2, 1, 1"
    mid = np.mean([r[0][0] for r in rows if len(r) == 1])
    order = iter(range(1, 11)); socks = []
    for r in rows:
        if len(r) == 1: socks.append((next(order), r[0]))
        else:
            left, right = sorted(r, key=lambda p: p[0])
            assert abs((mid - left[0]) - (right[0] - mid)) < 0.03 * W, "tree plate: a pair of sockets is not symmetric"
            socks.append((next(order), right)); socks.append((next(order), left))   # the right-hand socket first: Chokmah, Chesed, Netzach
    return [{"n": n, "x": round(float(p[0] / W), 4), "y": round(float(p[1] / H), 4), "r": round(rmed / W, 4)} for n, p in socks]

def make_samples3(sdir, out, man, pics):
    def path(name):
        for ext in (".jpg", ".png", ".webp", ".jpeg"):
            p = os.path.join(sdir, name + ext)
            if os.path.exists(p): return p
        print("samples3: missing", name, "(skipped)"); return None
    os.makedirs(os.path.join(out, "painted2", "extras"), exist_ok=True)
    def entry(key, im, rel, **kw):
        return {"path": rel, "set": "extras", "caption": SAMPLES3_PICTURES[key], "source_work": "", "source_page": "", "stream": "",
                "source_line": SAMPLES3_NOTE, "w": im.width, "h": im.height, "file": os.path.basename(path(key)), **kw}
    p = path("plate_tree_v2")
    if p:
        src = rgb(p); im = src.crop(crop_plaque(src))
        socks = tree_sockets(im)
        if max(im.size) > 1400: sc = 1400 / max(im.size); im = im.resize((round(im.width * sc), round(im.height * sc)), Image.LANCZOS)
        rel = "painted2/extras/plate_tree_v2.webp"; save_webp(im, os.path.join(out, rel), 82)
        pics["plate_tree_v2"] = entry("plate_tree_v2", im, rel, sockets=socks)
        print("tree plate", im.size, "sockets", [(s["n"], s["x"], s["y"]) for s in socks])
    p = path("star_regulus")
    if p:
        im = make_painted_medallion(rgb(p), 512)
        rel = "painted2/extras/star_regulus.webp"; save_webp(im, os.path.join(out, rel), 84)
        pics["star_regulus"] = entry("star_regulus", im, rel, star="Regulus")
    for key, deity in (("shrine_hekate", "Hekate"), ("shrine_djehuti", "Djehuti")):
        p = path(key)
        if not p: continue
        im = rgb(p)
        if max(im.size) > 1400: sc = 1400 / max(im.size); im = im.resize((round(im.width * sc), round(im.height * sc)), Image.LANCZOS)
        rel = f"painted2/extras/{key}.webp"; save_webp(im, os.path.join(out, rel), 80)
        pics[key] = entry(key, im, rel, name=deity)
    # the element medallions Water and Air (Fire and Earth came with the first painted set): into the manifest's medallions, as those are
    meds = man.setdefault("medallions", {})
    for name in ("med_water", "med_air"):
        p = path(name)
        if not p: continue
        im = make_painted_medallion(rgb(p))
        if im is None: print("samples3: no medallion found in", name); continue
        key = name.replace("med_", ""); rel = f"medallions/painted_{key}.webp"; save_webp(im, os.path.join(out, rel), 86)
        meds["painted_" + key] = {"path": rel, "image": name, **painted_provenance(name)}
        print("medallion", key)

def make_batch2(bdir, prompts_path, out, man=None, samples3=None):
    entries = {e["key"]: e for e in json.load(open(prompts_path))}
    files = sorted(f for f in os.listdir(bdir) if os.path.splitext(f)[1].lower() in (".jpg", ".jpeg", ".png", ".webp"))
    pics, unmatched = {}, []
    import shutil; shutil.rmtree(os.path.join(out, "painted2"), ignore_errors=True)   # no stale pictures from an earlier run
    for f in files:
        key = os.path.splitext(f)[0]; e = entries.get(key)
        if e is None or e.get("set") not in BATCH2_SIZE: unmatched.append(f); continue
        S = BATCH2_SIZE[e["set"]]
        im = trim_to_object(rgb(os.path.join(bdir, f)))
        if max(im.size) > S: im = im.resize((S, S) if im.width == im.height else (round(im.width * S / max(im.size)), round(im.height * S / max(im.size))), Image.LANCZOS)
        path = f"painted2/{BATCH2_DIR[e['set']]}/{key}.webp"; save_webp(im, os.path.join(out, path), BATCH2_Q[e["set"]])
        p = {"path": path, "set": e["set"], "caption": e.get("caption", ""), "source_work": e.get("source_work", ""), "source_page": e.get("source_page", ""),
             "stream": e.get("stream", ""), "source_line": batch2_source_line(e), "w": im.width, "h": im.height, "file": f}
        m = DECAN_KEY.match(key)
        if e["set"] == "decans":
            assert m, f"decan key not understood: {key}"
            p["sign"] = m.group(1).capitalize(); p["n"] = int(m.group(2))
            assert p["sign"].lower() in ZODIAC, key
        m = PLANET_KEY.match(key)
        if e["set"] == "planet_images":
            assert m and m.group(1) in PLANET_PLATES, f"planet key not understood: {key}"
            p["planet"] = m.group(1).capitalize(); p["n"] = int(m.group(2))
        if e["set"] == "tiles": p["tool"] = key[len("tile_"):]
        if e["set"] == "practice_headers": p["practice"] = key[len("practice_"):]
        if e["set"] == "mansions":
            m = MANSION_KEY.match(key)
            assert m and 1 <= int(m.group(1)) <= 28, f"mansion key not understood: {key}"
            assert e.get("stream", "").lower() == m.group(2), f"{key}: stream {e.get('stream')!r} is not the key's"
            p["n"] = int(m.group(1))
        if e["set"] == "neteru":
            m = NETER_KEY.match(key); name = caption_name(p["caption"], "image of", "according to")
            assert m and name and name_tokens(name) == name_tokens(m.group(1)), f"neter key and caption disagree: {key} / {name!r}"
            p["name"] = name
        if e["set"] == "orphic":
            m = ORPHIC_KEY.match(key); name = caption_name(p["caption"], "image of", "built from")
            assert m and name and name_tokens(name) == name_tokens(m.group(2)), f"orphic key and caption disagree: {key} / {name!r}"
            assert (p["source_page"] or "").startswith(f"Hymn {int(m.group(1))}:"), f"{key}: its source page is not hymn {m.group(1)}"
            p["n"] = int(m.group(1)); p["name"] = name
        if e["set"] == "sephiroth":
            m = SEPHIRAH_KEY.match(key); name = caption_name(p["caption"], "image of", "according to")
            assert m and 1 <= int(m.group(1)) <= 10 and name == SEPHIROTH[int(m.group(1)) - 1], f"sephirah key and caption disagree: {key} / {name!r}"
            p["n"] = int(m.group(1)); p["name"] = name
        pics[key] = p
    if samples3 and os.path.isdir(samples3) and man is not None: make_samples3(samples3, out, man, pics)
    sub = os.path.join(out, "painted2")
    total = sum(os.path.getsize(os.path.join(dp, x)) for dp, _, fs in os.walk(sub) for x in fs) if os.path.isdir(sub) else 0
    round2 = sum(os.path.getsize(os.path.join(out, p["path"])) for p in pics.values() if p["set"] in ROUND2)
    assert total / 1e6 <= BATCH2_CAP_MB, f"batch2: {total / 1e6:.1f} MB is over the {BATCH2_CAP_MB} MB cap"
    assert round2 / 1e6 <= BATCH2_ROUND2_CAP_MB, f"batch2 round 2: {round2 / 1e6:.1f} MB is over the {BATCH2_ROUND2_CAP_MB} MB cap"
    idx = {"version": 1, "note": BATCH2_NOTE, "sets": BATCH2_LABELS, "pictures": pics, "unmatched": unmatched,
           "streams": ["Picatrix", "Agrippa", "Jackson"]}   # the order streams are shown in (decans: the first two; mansions: all three)
    json.dump(idx, open(os.path.join(out, "painted2.json"), "w"), ensure_ascii=False, indent=1)
    by = {}
    for p in pics.values(): by[p["set"]] = by.get(p["set"], 0) + 1
    print(f"batch2: {len(pics)} pictures {by}, {total / 1e6:.1f} MB (second round {round2 / 1e6:.1f} MB); unmatched: {unmatched or 'none'}")

def main():
    if len(sys.argv) < 3: print(__doc__); sys.exit(2)
    pack, out = sys.argv[1], sys.argv[2]
    only = None; preview = None
    if "--only" in sys.argv: only = set(sys.argv[sys.argv.index("--only") + 1].split(","))
    painted = None
    if "--painted" in sys.argv: painted = sys.argv[sys.argv.index("--painted") + 1]
    if "--preview" in sys.argv: preview = sys.argv[sys.argv.index("--preview") + 1]; os.makedirs(preview, exist_ok=True)
    pm = json.load(open(os.path.join(pack, "manifest.json")))
    by = {os.path.splitext(os.path.basename(m["file"]))[0]: m for m in pm["images"]}
    for k in list(TOOL_ART.values()) + [v[0] for v in BACKDROPS.values()] + [v[0] for v in ALT_BACKDROPS.values()] + [v[0] for v in BANDS.values()] + [v[0] for v in MEDALLIONS.values()] + list(AREA_TILE_DEFAULT.values()):
        assert k in by, f"unknown image key {k}"
    man_path = os.path.join(out, "manifest.json")
    man = json.load(open(man_path)) if (only and os.path.exists(man_path)) else {}
    man["version"] = 1
    man["note"] = "Museum works flagged public domain / open access (Met Open Access CC0; Art Institute of Chicago public domain). Cut by tools/gen_art_skin.py. No lettering was added to any image."
    man["palette"] = {"void": "#09090B", "lapis": "#20306B", "gold_ramp": ["#43301C", "#AE8148", "#E8BD73", "#F2C758"]}
    man["runtime_scrim"] = RUNTIME_SCRIM
    def img(k): return rgb(os.path.join(pack, by[k]["file"]))
    def want(s): return only is None or s in only

    if want("backdrops"):
        bd = {}
        for area, (k, focal) in list(BACKDROPS.items()) + list(ALT_BACKDROPS.items()):
            im, c = make_backdrop(img(k), focal)
            p = f"backdrops/{area}.webp"; save_webp(im, os.path.join(out, p), 80)
            bd[area] = {"path": p, "image": k, "contrast": round(c, 2), "scrim": RUNTIME_SCRIM, **provenance(by[k])}
            if preview: im.resize((270, 600)).save(os.path.join(preview, f"bd_{area}.jpg"))
            print("backdrop", area, k, f"contrast {c:.2f}")
        man["backdrops"] = bd
        man["area_alternates"] = {a: [a, a + "2"] for a in AREA_TILE_DEFAULT}
    if want("bands"):
        bands = {}
        for key, (k, focal) in BANDS.items():
            im, c = make_band(img(k), focal)
            p = f"bands/{key}.webp"; save_webp(im, os.path.join(out, p), 84)
            bands[key] = {"path": p, "image": k, "contrast": round(c, 2), **provenance(by[k])}
            if preview: im.save(os.path.join(preview, f"band_{key}.png"))
            print("band", key, k, f"contrast {c:.2f}")
        man["bands"] = bands; man["area_bands"] = AREA_BANDS
    if want("frames"):
        frames = {}
        for key, cfg in FRAMES.items():
            e = by[cfg["src"]]
            im, pad = make_frame(img(cfg["src"]), e, cfg)
            sl = cfg.get("slice") or [round(min(0.45, p * 1.0), 4) for p in pad]
            p = f"frames/{key}.webp"; save_webp(im, os.path.join(out, p), 86)
            frames[key] = {"path": p, "image": cfg["src"], "mode": cfg["mode"], "slice": sl, "pad": pad, "w": im.width, "h": im.height, **provenance(e)}
            if preview:
                bg = Image.new("RGBA", (1000, 520), (9, 9, 11, 255)); bg.alpha_composite(nine_slice_preview(im, sl, 1000, 520, 56))
                bg.convert("RGB").save(os.path.join(preview, f"frame9_{key}.jpg"))
                full = Image.new("RGBA", im.size, (9, 9, 11, 255)); full.alpha_composite(im); full.convert("RGB").save(os.path.join(preview, f"frame_{key}.jpg"))
            print("frame", key, cfg["src"], im.size, "pad", pad)
        man["frames"] = frames
    if want("medallions"):
        meds = {}
        for key, (k, cx, cy, r) in MEDALLIONS.items():
            im = make_medallion(img(k), cx, cy, r)
            p = f"medallions/{key}.webp"; save_webp(im, os.path.join(out, p), 86)
            meds[key] = {"path": p, "image": k, **provenance(by[k])}
            if preview:
                bg = Image.new("RGBA", im.size, (9, 9, 11, 255)); bg.alpha_composite(im); bg.convert("RGB").save(os.path.join(preview, f"med_{key}.jpg"))
        man["medallions"] = meds; man["area_medallions"] = AREA_MEDALLION
    def pimg(name):
        if not painted: return None
        for ext in (".jpg", ".png", ".webp", ".jpeg"):
            p = os.path.join(painted, name + ext)
            if os.path.exists(p): return rgb(p)
        print("painted: missing", name, "(skipped)"); return None
    if painted and want("painted"):
        plates = man.get("plates", {})
        for name in PAINTED_FRAMES:
            src = pimg(name)
            if src is None: continue
            r = make_painted_frame(src)
            if r is None: print("painted: no clear centre in", name, "(skipped)"); continue
            im, hole, text, shape = r; key = name.replace("frame_", "")
            p = f"plates/{key}.webp"; save_webp(im, os.path.join(out, p), 84)
            plates[key] = {"path": p, "hole": hole, "text": text, "shape": shape, "w": im.width, "h": im.height, **painted_provenance(name)}
            if name in PAINTED_NINE:
                pad = [hole[0], hole[1], 1 - hole[2], 1 - hole[3]]
                man.setdefault("frames", {})["painted_" + key] = {"path": p, "image": name, "mode": "painted", "slice": pad, "pad": pad, "w": im.width, "h": im.height, **painted_provenance(name)}
            if preview:
                bg = Image.new("RGBA", im.size, (40, 30, 60, 255)); bg.alpha_composite(im)
                d = ImageDraw.Draw(bg); W, H = im.size
                d.rectangle([text[0] * W, text[1] * H, text[2] * W, text[3] * H], outline=(0, 255, 0), width=3)
                bg.convert("RGB").save(os.path.join(preview, f"plate_{key}.jpg"))
            print("plate", key, shape, "text", text)
        man["plates"] = plates
        bd = man.get("backdrops", {})
        for area, name in PAINTED_BACKS.items():
            src = pimg(name)
            if src is None: continue
            im, c = make_backdrop(src, (0.0, 0.0, 1.0, 1.0))
            p = f"backdrops/painted_{area}.webp"; save_webp(im, os.path.join(out, p), 80)
            bd["painted_" + area] = {"path": p, "image": name, "contrast": round(c, 2), "scrim": RUNTIME_SCRIM, **painted_provenance(name)}
            if preview: im.resize((270, 600)).save(os.path.join(preview, f"bd_painted_{area}.jpg"))
            print("painted backdrop", area, f"contrast {c:.2f}")
        man["backdrops"] = bd
        meds = man.get("medallions", {})
        for name in PAINTED_MEDS:
            src = pimg(name)
            if src is None: continue
            im = make_painted_medallion(src)
            if im is None: continue
            key = name.replace("med_", "")
            p = f"medallions/painted_{key}.webp"; save_webp(im, os.path.join(out, p), 86)
            meds["painted_" + key] = {"path": p, "image": name, **painted_provenance(name)}
            if preview:
                bg = Image.new("RGBA", im.size, (40, 30, 60, 255)); bg.alpha_composite(im); bg.convert("RGB").save(os.path.join(preview, f"med_painted_{key}.jpg"))
        man["medallions"] = meds
    if painted and want("pieces"):
        make_pieces(painted, out, man, preview)
    if want("batch2"):
        bdir = sys.argv[sys.argv.index("--batch2") + 1] if "--batch2" in sys.argv else (os.path.join(painted, "batch2") if painted else None)
        if bdir and os.path.isdir(bdir):
            prompts = os.path.join(os.path.dirname(os.path.abspath(bdir)), "prompts_batch2.json")
            s3 = sys.argv[sys.argv.index("--samples3") + 1] if "--samples3" in sys.argv else os.path.join(os.path.dirname(os.path.abspath(bdir)), "samples3")
            if os.path.exists(prompts): make_batch2(bdir, prompts, out, man, s3)
            else: print("batch2: no prompts_batch2.json beside", bdir, "(skipped; the committed painted2 assets are kept)")
    if want("tiles") or want("gallery"):
        works = {}
        for k, m in by.items():
            im = img(k)
            entry = {"category": m.get("category", ""), "hero": bool(m.get("hero")), **provenance(m)}
            if want("tiles"):
                t = make_tile_contain(im) if m.get("category") == "A" else make_tile(im, k)
                p = f"tiles/{k}.webp"; save_webp(t, os.path.join(out, p), 80); entry["tile"] = p
            if want("gallery"):
                g = im.copy(); g.thumbnail((1400, 1400), Image.LANCZOS)
                p = f"gallery/{k}.webp"; save_webp(g, os.path.join(out, p), 78); entry["gallery"] = p
                entry["w"], entry["h"] = g.width, g.height
                # as a backdrop: the void scrim this work needs for 7:1 (checked on its centre crop at the phone's aspect)
                cc = np.asarray(cover(g, 540, 1200, (0.25, 0.0, 0.75, 1.0)), float)
                entry["scrim"] = scrim_needed(vignette(cc, 0.6))
            works[k] = entry
        prev = man.get("works", {})
        for k, e in works.items(): prev.setdefault(k, {}).update(e)
        man["works"] = prev
        man["tool_art"] = TOOL_ART; man["area_tiles"] = AREA_TILE_DEFAULT
        man["categories"] = {"A": "Frames and cartouches", "B": "Illumination", "C": "Egypt", "D": "Greece and Rome", "E": "Heavens and instruments",
                             "F": "Alchemy and magic", "G": "Angels and visions", "H": "Sacred architecture", "I": "Pattern"}
    os.makedirs(out, exist_ok=True)
    json.dump(man, open(man_path, "w"), ensure_ascii=False, indent=1)
    total = sum(os.path.getsize(os.path.join(dp, f)) for dp, _, fs in os.walk(out) for f in fs)
    print(f"art skin: {total / 1e6:.1f} MB in {out}")

if __name__ == "__main__":
    main()
