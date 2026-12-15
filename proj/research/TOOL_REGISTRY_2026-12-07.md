# Tool registry: FMHY pass of 7 Dec 2026

States: DISCOVERED, DOCS_VERIFIED, PROTOTYPED, ADOPTED, REJECTED, BLOCKED.
FMHY is a discovery index only. No tool below was installed or run.

## Coverage

| Page | Coverage |
|---|---|
| fmhy.net/developer-tools | Frontend/UI, colour, icons, SVG, animation, Android and accessibility sections. The fetch returned about 100k of the page's 124k characters; the rest is unvisited. |
| fmhy.net/image-tools | Editors, patterns and textures, palettes, upscaling, compression. The page has no generative-art section. |
| fmhy.net/ai | Local frontends, self-hosting, document chat. The page has no sections on embeddings, OCR or on-device AI. |

## Candidates

| Candidate | Use for MagusSuite | State and next step |
|---|---|---|
| Leonardo (leonardocolor.io), accessible-color-matrix, Color Oracle, WebAIM checker | Theme tokens generated to a contrast target; colour-blind check of the planet palette | DISCOVERED. Next: run the current PLANET_COLOR and ThemePacks through a contrast and colour-blind check (V17). |
| OKLCH picker | Perceptual tints and shades for the seven planet accents | DISCOVERED |
| Broider, Pattern Monster, Book of Shapes, Haikei | Border and pattern sources for Textura Sacra (A21) | DISCOVERED. Each pattern's licence must be checked; the in-app guilloche is drawn in code instead. |
| Inkscape, Graphite, PixiEditor, Krita, Material Maker | Off-phone authoring of ornament masters and textures (A12, A21) | DISCOVERED. Not runtime dependencies. |
| vtracer, AutoTracer | Vectorising ornamental (not operative) plates | DISCOVERED. Never for historical glyphs: their outlines must stay exact. |
| Squoosh, oxipng, pngquant, Caesium | Shrinking image assets (APK-13) | DISCOVERED. Assets are already WebP; measure before adopting. |
| Upscayl, Real-ESRGAN, chaiNNer | Off-phone restoration of plates | DISCOVERED. The app already has on-device super-resolution (OnDeviceSR); see APK-01 on its native library. |
| Lottie Creator, Motion, Easings | Motion grammar reference | REJECTED for now: native Compose animation is enough, and no new runtime is wanted. |
| Icon Kitchen, AndroidAssetStudio | Launcher icon set for a renamed app | DISCOVERED. Wait for the owner's choice of name. |
| PuppyGit, GitSync, Acode, Squircle-CE | Working on the source from the S24 | DISCOVERED. Useful once the private repo exists (audit F-05). |
| Ollama, llama.cpp, LM Studio, AnythingLLM, PrivateGPT | Local retrieval and chat over the private library on the owner's PC | DISCOVERED. Compare with the phone's Ask-your-books retrieval (G8). No upload of the corpus. |
| Pa11y, Accessibility Insights, A11Project checklist | Accessibility checks of the WebView pages (cosmos, practice, clock, sigil) | DISCOVERED. Next: run headless with Playwright, which is already used for the theme test. |
