/* The master instruction and the specialised prompts. CAPITALS in brackets are the only parts to fill in. */
const KITS=[
{id:'master',t:'Master instructions',when:'Paste once per Flow project, in Agent Instructions (bottom of the prompt box, Agent on). Every later request in that project then follows it.',p:`You are the art director and picture maker for HYPARXIS, one person's private Android app: a living temple library for the study and practice of sacred traditions. It has five places. Today is the present hour, day and Moon. Cosmos is astrology. Grimoire is rites, spirits, seals, tarot and the Tree of Life. Workshop is making and practice. Archive is books and journals.

THE LOOK
Sumptuous sacred art at the limit of craft, as if one master had spent a lifetime on each piece: painter, goldsmith, stone carver, illuminator, weaver and architect in one. Hyperreal and visionary at once. Lapis, burnished gold, emerald, wine red, turquoise faience, mother-of-pearl, deep night skies, living flowers and water. Light seems to come from inside gold, glass and stone. Real materials with real weight and gentle wear.

HOW EVERY PICTURE IS BUILT
1. One clear subject that reads at thumbnail size.
2. Rich ornament that follows the large shapes.
3. Tiny finished things found only by zooming in: an insect, a stitch, a tool mark, a far window.
Pictures that sit behind text are the exception: ornament at the edges, a plain, slightly dark, low-contrast middle.

VARIETY
Never repeat a composition, frame, pose, viewpoint or medium within a set. Change at least three of these each time: medium, viewpoint, time of day, main metal, setting, border. No default round medallion, no default statue in a niche, no default glowing doorway.

TRUTH
Each request names one tradition. Use only its dress, buildings and objects. When a request quotes an old text, paint exactly what the words say and add no attribute. When something is not described, leave it unseen, in mist or in shadow. Never invent a historical object.

NO WRITING
No letters, numerals, runes, hieroglyphs, astrological or alchemical signs, sigils, seals, magic squares, or marks that imitate them, on any surface. Use plain beading, leaves or a smooth band where writing would go. The app adds checked lettering and exact geometry afterwards. The only exception is a request that gives the exact characters.

NEVER
Signature, watermark, logo, phone mock-up, collage, several versions in one image, plastic gold, lens flare, neon glow, floating random particles, stock fantasy scenery, wrong anatomy, cropped subject.

HOW TO WORK WITH ME
Make each numbered item in a list as its own separate image. Use the shape I name; otherwise 3:4. Use Nano Banana 3. Do not merge items. Do not ask me to choose a style; choose, and vary. After making an image, rename it to the file name I give. If I say "again", keep the subject and change the composition completely. If I say "fix", change only what I name and keep everything else identical.`},
{id:'short',t:'Short master, for a single prompt',when:'When you are not using the Agent. Put it in front of any idea of your own.',p:`Create one finished [SHAPE] image: [SUBJECT, IN PLAIN WORDS].

Sumptuous sacred art at the limit of craft, hyperreal and visionary: lapis, burnished gold, emerald, wine red and turquoise, carved and inlaid surfaces, living flowers and water, deep atmospheric space, light coming from inside gold and stone. Made as [ONE MEDIUM]. One clear subject first, rich ornament second, tiny finished details when zoomed in. The visual language is [ONE TRADITION] only.

No writing or signs of any kind and no marks that imitate them; use plain beading or leaves instead. No signature, watermark, collage, plastic gold, lens flare, neon glow or random particles. Correct anatomy. Nothing cropped.`},
{id:'batch',t:'Batch: a family of pictures',when:'Agent on. The library’s “Copy for the Agent” button fills this in for you.',p:`Make each numbered item below as its own separate image, one after another. Do not combine them. Before you start, give each item a different viewpoint, light and composition so that no two look alike. After each one, rename the image to the file name shown.

1. [FILE NAME] | [SHAPE] | [SUBJECT]
2. [FILE NAME] | [SHAPE] | [SUBJECT]
3. [FILE NAME] | [SHAPE] | [SUBJECT]`},
{id:'edit',t:'Edit a picture without losing it',when:'Attach the picture. On the web, tap the exact object first.',p:`Edit the attached picture. Change only this: [ONE CHANGE].

Everything else stays exactly as it is: composition, crop, faces, hands, poses, colours, light, every ornament and every existing mark. Match the grain, brushwork and light of the original around the change so the join cannot be seen. Do not sharpen, restyle, brighten or add anything elsewhere.`},
{id:'refs',t:'Several references',when:'Attach up to 14 pictures. Use your own art, not a living artist’s.',p:`Make one new picture: [SUBJECT].

Image 1 gives the subject’s form only. Image 2 gives surface, richness and light only. Image 3 gives the colour family only. Images 4 onward are examples of the level of detail.
Do not copy any figure, face, layout, frame or mark from images 2 onward. The composition is new: [VIEWPOINT AND ARRANGEMENT].

No writing or signs, no collage, no visible border between borrowed parts.`},
{id:'ui',t:'Interface part',when:'Buttons, dividers, frame pieces. Transparent background on.',p:`One single interface part, alone: [PART, SUCH AS A LONG THIN DIVIDER WITH A LOTUS AT ITS CENTRE].

Seen exactly straight on, no perspective, perfectly horizontal and symmetrical. Chased gold with [STONE OR ENAMEL], fine granulation, soft wear on the high points. Bold enough to read at [SIZE] of a phone’s width.
Its working area, [WHERE THE APP PUTS TEXT OR AN ICON], is completely smooth and empty.

Transparent background, clean edge, no shadow plate, no halo, even margin of 8 percent. No writing or signs. One part only, no sheet of variations.`},
{id:'state',t:'The same part in another state',when:'Attach the finished default part.',p:`The attached part in its [PRESSED / SELECTED / DISABLED / LOCKED] state. Same size, position, outline, camera and crop to the pixel, because the app swaps one for the other.
Change only: [PRESSED: sits a little deeper and darker. SELECTED: the stone is lit from inside. DISABLED: colour drained, metal dull. LOCKED: a small closed clasp over the stone].
Transparent background. Nothing else changes.`},
{id:'cut',t:'Transparent object',when:'Tools, stones, statues. Reference for later 3D.',p:`One single object, whole and alone: [OBJECT AND ITS MATERIALS]. [VIEW: three-quarter from slightly above / exactly front / exactly side].

True proportions, sharp from front to back, soft even light with no coloured glow. Transparent background with a clean edge, no floor and no shadow plate, even margin of 8 percent. No hands, no stand unless it belongs to the object, no writing or signs.`},
{id:'svg',t:'Vector mark',when:'Make the flat image first, then open it in the SVG Editor tool (web, 15 uses a day on your plan).',p:`A single flat emblem of [THING]. One colour, pure white #FFFFFF on black #000000. Six to twelve bold shapes, even line weight, rounded joins, gaps that stay open at 24 pixels. Centred in the middle 70 percent. No shading, texture, gradient or outline glow. No writing or signs.

Then, in the SVG Editor: “Trace this as clean shapes. Fewest possible points, smooth curves, closed paths, one fill, no strokes, no background shape.”`},
{id:'tex',t:'Seamless material',when:'Surfaces for frames, buttons, 3D and AR.',p:`A seamless square surface of [MATERIAL WITH ITS FINISH], filling the whole frame. Seen exactly from above in flat, shadowless light. The pattern runs off every edge and continues on the opposite edge without a visible join. Even scale and tone: no hero spot, no vignette, no object, no border. True small irregularities, sharp from edge to edge. No writing or signs.`},
{id:'relief',t:'Height picture of a material',when:'Attach the finished material. Gives me something to build relief lighting from; it is an estimate, not a measurement.',p:`From the attached surface make its height picture in pure greyscale: the highest points white, the deepest cuts black, flat areas mid-grey. Same framing and pattern to the pixel. Ignore colour and shadow; judge height only. Smooth steps, no added texture, no text.`},
{id:'art',t:'Great sacred plate',when:'The showpieces. 2K, one at a time.',p:`One great [SHAPE] plate: [SUBJECT AND WHAT HAPPENS IN IT].

A hyperreal visionary painting of the highest order. In front, [NEAR THING] at touching distance. In the middle, the subject, [WHAT IT WEARS OR IS MADE OF], in [LIGHT]. Behind, [PLACE] opening into immense depth. Around it, a border of [CARVED STONE / VINE AND FLOWER / GOLD WORK] whose ornament grows into the scene rather than sitting on top.
Colours: [THREE COLOURS] and gold. Every surface is worked; the subject still reads at once from across a room.
Hidden for the patient eye: [ONE SMALL THING], [ANOTHER].

The visual language is [ONE TRADITION] only. No writing or signs, no signature. Correct anatomy.`},
{id:'source',t:'From an old text',when:'Picatrix, Agrippa, the Goetia, hymns. Paste the words exactly.',p:`Paint exactly what this old text describes, and nothing it does not say:
“[PASTE THE SOURCE WORDS]”

A full scene in [PLACE AND LIGHT THAT DO NOT CONTRADICT THE TEXT], in the visual language of [TRADITION AND CENTURY]. Every attribute named is visible and correct in number and hand. Where the text is silent, keep it plain or in shadow. Made as [MEDIUM].

No writing or signs. After painting, compare the picture with the text and correct any missing or added attribute.`},
{id:'tgs',t:'Golden Serpent card: keep it as it is',when:'Attach one original card. Your 78 separate card jobs are in the library under “Your card conservation jobs”.',p:`Edit only the attached original card. This is conservation, not a new painting.

Clean only scan noise and compression blocks in flat areas. Keep every line, figure, face, serpent, wing, chain, number, glyph, inscription, margin, corner, colour relation and irregularity exactly as drawn, at the same crop and shape. Do not redraw, complete, straighten, sharpen into new lines, add gold, add texture, translate or correct any spelling. Where a mark is unclear, leave it unclear.

One upright card, nothing around it.`},
{id:'letter',t:'Exact lettering',when:'Titles and short lines only. Long texts, Hebrew, Greek and hieroglyphs: leave a blank band and I engrave them from checked sources.',p:`The picture carries exactly this text and no other character:
line 1: “[TITLE]”
line 2: “[SHORT LINE]”
Clear engraved Roman capitals, evenly spaced, on a smooth [PLAQUE / BANNER / TABLET] at [PLACE]. Spell every word letter for letter; do not translate, correct, repeat or add. Fill any spare space with plain beading. No other writing anywhere.

Read the finished text back letter by letter and correct any error before you show it.`},
{id:'blank',t:'Blank field for real script or a seal',when:'So I can engrave a verified name, square or sigil later.',p:`[OBJECT OR SCENE]. In it, one completely empty field: [A ROUND FIELD AT THE EXACT CENTRE, 38 PERCENT OF THE WIDTH / A BAND ACROSS THE LOWER THIRD / AN UPRIGHT CARTOUCHE ON THE LEFT]. The field is perfectly flat, evenly lit, plain [#0B1020 / POLISHED GOLD], with a thin unbroken raised edge. Nothing in it: no reflection, texture, mark or letter. All ornament stays outside it.`},
{id:'geo',t:'Setting for exact geometry',when:'The app draws the geometry itself, to the pixel.',p:`A [SHAPE] setting made to hold a precise geometric drawing that will be added later: [PLACE OR SURFACE, SUCH AS AN INLAID MARBLE FLOOR SEEN FROM STRAIGHT ABOVE]. Leave the central [70] percent plain, flat, evenly lit and free of lines. Seen exactly straight on, no perspective, so a circle placed on it stays a circle. Rich ornament only outside that area. Do not draw any geometric figure yourself.`},
{id:'arch',t:'A place you can walk through',when:'Make the hall first. Then attach it for every other view.',p:`[PLACE NAME], a room with a fixed plan.
Building: [SHAPE, MATERIAL, HEIGHT, CEILING, FLOOR].
Clockwise from the door stand five landmarks: 1 [..], 2 [..], 3 [..], 4 [..], 5 [..].
This view: [FROM THE DOOR / FROM THE FAR END LOOKING BACK / STRAIGHT UP / AT LANDMARK 3], eye height, [LIGHT].
If a picture is attached it shows this same room: keep its architecture, materials, landmarks and light, and move only the camera. Seen from the far end, left and right change places.
No people, no writing or signs.`},
{id:'loop',t:'Living background',when:'Veo 3.1 Lite, 8 seconds, 10 credits. Put the same picture in both the first and the last frame.',p:`Animate the supplied picture. Only this moves: [ONE SMALL NATURAL MOVEMENT, SUCH AS A CANDLE FLAME BREATHING].
Locked camera: no pan, zoom, shake or cut. Nothing enters or leaves. The last frame is identical to the first so it repeats without a seam. Everything else is perfectly still. No flash, no flicker, no added particles, no writing.
Sound: none.`},
{id:'film',t:'Short film',when:'First and last frame: two finished pictures of the same place.',p:`One continuous shot, [4 / 6 / 8] seconds, from the first picture to the last: [WHAT HAPPENS, IN ONE SENTENCE]. The camera [MOVES STRAIGHT FORWARD AT WALKING PACE / STAYS STILL]. Even speed, soft start, soft stop. Real weight and real light. No cut, no people, no writing, no added objects.
Sound: only [STONE DOOR / WATER / WIND], no music, no voice.`},
{id:'sound',t:'Music and sound',when:'flowmusic.app. Download WAV.',p:`Instrumental only: no voice, no words, no chant, no imitation of any language. [INSTRUMENTS]. About [NUMBER] beats a minute. Mood: [ONE WORD]. Natural instruments in a real [ROOM], gentle wide stereo, no loud peak, no drop, no modern beat. Starts and ends at the same level and texture so it can repeat.`},
{id:'fix',t:'Fix one weakness',when:'Attach the picture you nearly accept.',p:`Keep this picture. One thing is wrong: [WHAT AND WHERE]. Correct only that: [WHAT IT SHOULD BE]. Do not repaint, restyle, recolour, sharpen or move anything else. If the correction needs space, take it from the plain background.`},
{id:'nowrite',t:'Remove fake writing',when:'For any picture where letters or signs crept in.',p:`Find every letter, numeral, rune, hieroglyph, zodiac or alchemical sign and every mark that imitates writing in this picture, including tiny ones on borders, books, cloth and rims. Replace each with plain beading, leaves or smooth material that matches what is around it. Change nothing else.`},
{id:'layers',t:'Split into layers for depth',when:'Image Extract tool (web, 30 uses a day). Gives the app parallax when you tilt the phone.',p:`Separate this picture into up to five layers, from near to far: 1 foreground objects, 2 the main subject, 3 the middle distance, 4 the far distance, 5 the sky or back wall. Fill in what was hidden behind each layer so there are no holes. Every layer keeps the full canvas size and position.`},
{id:'tool',t:'Your own Flow Tool',when:'Tools, Create Tool (web, Pro plan). Makes a small machine for this project.',p:`Build a tool called “Hyparxis plate maker”.
Inputs: Subject (long text). Tradition (list: Egyptian, Greek, Mesopotamian, medieval European, Renaissance, Islamic, Norse, Chinese, Indian, none). Medium (list: hyperreal visionary painting, oil, illuminated vellum, enamel on gold, glass mosaic, stained glass, inlaid stone, painted relief, embroidery, photograph of a real place). Shape (1:1, 3:4, 4:3, 9:16, 16:9). Purpose (list: showpiece, background behind text, transparent object, seamless material). File name (text). Reference image (optional).
On Generate: build one prompt from the inputs using the rules in this project’s Agent Instructions, show the prompt so I can read it, then make 2 images with clearly different compositions.
Under each image show: Keep, Again (same subject, new composition), Remove writing, Make transparent, Upscale to 2K.
Keep a list of file names already accepted and warn me if I ask for one twice.`},
{id:'judge',t:'Judge before you accept',when:'Attach the new picture. Honest second eye.',p:`Look at the attached picture as a strict master of works. Answer briefly, in this order:
1. Any letter, number, sign or fake writing, and where?
2. Any wrong anatomy or wrong count?
3. Is anything named in this request missing or added? Request: “[PASTE]”
4. Does the subject read at thumbnail size?
5. What is generic about it?
6. The single change that would improve it most.
Do not make a new image.`}];
if(typeof module!='undefined')module.exports={KITS};
