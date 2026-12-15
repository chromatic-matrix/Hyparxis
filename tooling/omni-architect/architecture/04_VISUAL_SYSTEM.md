# Visual experience encyclopedia and design tokens

## Identity and UX principle
**A JARVIS-like personal observatory meets a cathedral-library and interactive scientific instrument.** Build useful data-rich 2D first, upgrade chosen modules to cinematic 2.5D/3D. Elaborate effects are optional; legibility, accessibility, truthfulness and performance must survive with all effects disabled. Original iconography only; do not trace modern book diagrams unlicensed.

## Visual themes / palette profiles
1. `Aether HUD`: graphite-black, ice-blue spectral lines, cyan data nodes, restrained amber warnings; vector grid, subtle hexagon orbit paths, glass panels, holographic depth, circular command center.
2. `Hermetic Gold`: deep midnight indigo, gold leaf style lines, parchment/glass mix, illuminated manuscript typography, architectural arches and metallic foil emphasis; avoid actual copyrighted plates.
3. `Astral Observatory`: deep ultraviolet/nebula dusk, accurate starfield when using real coordinate catalog, constellation arcs, atmospheric gradients, parallax controlled by motion setting.
4. `Alchemical Laboratory`: aged copper, teal, ash, amber, seven-stage process rings, retorts/geometry diagrams, interactive symbolic transmutation stages.
5. `Tree of Life Cartographer`: contrast-accessible ivory/navy and paths ranked by relation type; selectable Qabalah source-traditions; fractal/foldout graph with labeled paths and source chips.
6. `Qliphoth Shadow`: minimal black/crimson highlights, safe non-jumpscare imagery, consent-based reflective prompts and optional less-intense scheme. Avoid psychological diagnosis or fear manipulation.
7. `Solar / Lunar`: warm horizon and silver moonlit adaptive cycle; scientifically computed phase/altitude separate from metaphorical moon mood.
8. `Minimal Research`: light/high-contrast, readable scholarly text, side-by-side citations and mathematical derivation, full keyboard/touch accessibility.

## Theme token system
Colors: foreground, background, primary/accent, secondary, surface levels, container, danger, data category, chart aspects (do not rely on hue alone), symbolic correspondence hue, high-contrast alternate. Type: optical variable serif for historical quotes/headings when licensed; modern legible sans for all settings, displays, tables and numeric readouts; monospace for time coordinates; fully customizable fonts with font provenance/license. Spacing token series 4/8/12/16/24/32 dp; radius 0/8/12/24/48 dp; touch targets at least 48dp; text scale support 200%+; animated duration tokens fast/medium/slow and reduced-motion=0.

## Visualization inventory — each needs its own source/interaction/fallback
- Natal wheel with equal/whole sign/quadrant comparison, axis/ruler overlay, declination/parans, aspect geometry, orbs, fixed-star overlay, asteroid/comet layers; dense layer filtering, PDF/PNG/SVG/CSV/JSON exports.
- Dynamic heliocentric/geocentric orrery, orbital trail, zodiac belts, risings/settings, body selection, time scrubber, distance/angle scale disclaimers.
- Temporal timelines: transits, annual profections, zodiacal releasing L1-L4, directions, solar/lunar returns, Firdaria/decennials/other rule-based systems; compare methods and capture source page.
- 3D/2.5D Sefirot/paths & Qliphoth mirrored/alternate views, typology toggle, themed path layout and original glyphs; selection reveals provenance and alternatives.
- Skinner correspondence network: origin entity at center, typed edges in separate styles, source/table/page chips, depth 1–n, hover/touch drilldown, incompatible traditions isolated by filters, export graph JSON/GraphML.
- Immersive annotated astronomical sky/starfield; ground truth for sky positions, constellation sky myths clearly marked.
- Mandala chart explorer, sacred-geometry calculators with chosen rules, animated planetary kameas, sigil viewer and generator using source-defined rules where authorized.
- Time-election optimization panel, candidate calendar, contradictory rules explanation, geographical DST/timezone indicator, source-driven evaluation profile.
- Hermetic grade/path study map, multi-book concordance, side-by-side page transcriptions and diagrams with rights-aware private viewer.
- Research workbench: source evidence trace, confidence and contradiction graph, history of edits, personal journal chronology, annotations and provenance diff.
- Image atlas: original/generated/public-domain or licensed graphic for every supported entity type *where available*, cite origin and avoid inaccurate invented traditional seals.
- Color/blend/gradient explorer (HSL/HSV/HCT and sRGB/P3); accessibility preview and color blindness simulations; user-definable dashboard layouts/widgets.

## Effects toolkit (progressive)
Compose Canvas and VectorDrawable; Lottie/Rive only if licenses/footprint fit; AGSL RuntimeShader (API 33+ with fallback) for ripples, aurora/nebula, reactive outlines; `RenderEffect` blur sparingly; haptic effect envelope; particle emitters with budget; shared transitions/physics/spring motion, predictive back; 60/90/120Hz based on device capability, thermal state and preferences; OpenGL ES/Vulkan or Filament as individually justified backends; optional ARCore for supported devices with permission and no ungrounded reality overlays; Jetpack XR/OpenXR separate from ordinary phone build. Motion and shader performance modes: `off`, `efficient`, `balanced`, `cinematic`, `adaptive`.

## Screen family and navigation
`Observatory Dashboard`, `My Cosmic Blueprint`, `Chart Studio`, `Celestial Atlas`, `Chronos Timelines`, `Elections/Hours`, `Horary Lab`, `Correspondence Constellations`, `Tree Atlas`, `Shadow Reflection`, `Grimoire Reader`, `Ritual Planner`, `Research Lab`, `AI Source Assistant`, `Learning Academy`, `Personal Memory`, `Exports/Backup`, `Deep Settings`, `App Diagnostics`. Phone: bottom bar+overflow. Tablet: nav rail+multi-pane. Keyboard: shortcuts/hover/drag; wrist/wear/TV are optional surface-specific modules, not clone of phone UI.

## Settings specification
Theme + color scheme + palette editor + per-module colorways + custom glyph pack + color-blind mode + true black OLED + font/number formats + text scale + density + margins + charts/layout defaults + zodiac/house/calculation/time/coordinate preferences + tradition/profile filters + default aspect/orb profiles + star magnitude filtering + search weight profiles + online/offline AI provider + citations mandatory + quote length + privacy sync controls + biometrics + encryption + data import/export + backup + crash diagnostics + update behavior + notifications + planetary-hour alert thresholds + animation/motion + 3D frame limits + battery saver + data saver + accessibility + language/RTL + plugin management + clear cache (not source knowledge) + safety confirmations.

**Visual acceptance tests:** 320dp phone viewport, Galaxy S24 portrait/landscape, tablet split view, large font, reduced motion, TalkBack, dark/light/high contrast; original glyph readability at tiny sizes; screen capture regression; visual effects not obscuring app features; 3D resource teardown on pause; tap targets and keyboard navigation.
