/* The composer: turns one registry item and the chosen settings into the finished Flow prompt. Used by the page and by render.js. */
const MEDIA={
visionary:['Hyperreal visionary painting','a hyperreal visionary painting: every form modelled with the exactness of jewellery, luminous layered colour in lapis, gold, emerald and wine, deep atmospheric space behind, living flowers and carved ornament growing around the subject, light that seems to come from inside gold, water and stone'],
oil:['Oil painting','an oil painting on a gessoed panel: transparent glazes over a warm underpainting, lead-white lights, soft lost edges in the shadows, the smallest forms drawn with a three-hair brush, touches of real shell gold'],
photo:['Photograph of a real place or thing','a large-format photograph of something that physically exists and was built without limit of time or cost: carved and gilded stone, inlaid woods, chased metal, enamel, painted ceilings, woven silk. True materials with honest wear, correct weight, contact shadows, fine natural depth of field'],
vellum:['Illuminated manuscript','a full miniature on calf vellum: burnished raised gold leaf, lapis and vermilion in egg white, hairline white highlights, fine foliage growing into the margins'],
gouache:['Opaque watercolour miniature','an opaque watercolour miniature on burnished paper: flat clear shapes, tiny patterned textiles and leaves, thin even contours, gold painted last'],
tempera:['Egg tempera on wood','egg tempera on a wooden panel: fine cross-hatched modelling, clear matt colour, incised lines in a gilded ground'],
relief:['Carved and painted relief','a low relief carved in fine limestone and painted, edges crisp in raking light, old pigment sitting in the cuts'],
mosaic:['Glass mosaic','a wall mosaic of small glass and gold tesserae set at slight angles, the rows following the forms, visible mortar between them'],
glass:['Stained glass','a leaded stained-glass panel: mouth-blown colours with streaks and seeds, dark painted detail fired on, strong lead lines, light coming through'],
pietra:['Inlaid stone','a panel of inlaid hard stones: lapis, jasper, agate, alabaster and marble cut to hairline joints, the natural figure of each stone used for shading'],
cloisonne:['Enamel on gold','cloisonné and champlevé enamel on gold: thin wire cells, deep translucent colour, slight pooling at the edges, engraved gold showing beneath'],
engraving:['Hand-coloured engraving','a large master engraving printed in warm black and richly coloured by hand with jewel pigments and shell gold: swelling line, dense cross-hatching, deep blacks, the whole sheet worked from edge to edge'],
embroidery:['Embroidery','an embroidery in silk and couched gold thread on dark cloth: directional stitches modelling every form, tiny padding under the raised parts'],
ink:['Ink and light colour on silk','brush ink and pale mineral colour on silk: few sure strokes, wet and dry brush, wide mist and open silk as part of the picture'],
botanical:['Botanical plate','a botanical plate in watercolour over fine pencil on plain ivory paper: every vein, hair and bract observed, true colour, small separate details of flower and seed beside the plant'],
goldwork:['Goldsmith’s work','a piece of goldsmith’s work: chased and engraved gold, granulation, filigree, real gems in hand-made settings, slight tool marks and soft wear on the high points']};
const DETAIL={maximal:'Workmanship: sumptuous sacred art at the very limit of craft, as if one master had spent a lifetime on it. No surface is left bare: stone is carved and inlaid, metal is chased, cloth is woven with pattern, plants are in leaf and flower, skies have depth. Build it in three layers: large clear shapes first; then rich ornament that follows those shapes; then tiny finished things, such as insects, dew, stitches, tool marks and far-off scenes, that appear only when you zoom in. Luminous, deep, alive and slightly visionary, never cluttered: the subject still reads at once from across a room.',rich:'Workmanship: rich where the eye should go, plainer elsewhere. Every ornament is clearly formed and belongs where it is.',quiet:'Workmanship: sumptuous but still. Fine carving, inlay, gilding and living detail gather at the edges and corners; the wide middle stays plain, low in contrast and slightly dark so text can sit on it. Beautiful materials everywhere, even where nothing happens.'};
const NOTEXT='Leave out all writing: no letters, numerals, runes, hieroglyphs, astrological or alchemical signs, sigils, seals or marks that imitate them. Where a craftsman would put an inscription, use plain beading, leaves or a smooth band.';
const NOBAD='Also leave out: signature, watermark, logo, phone or app screen, frame around the picture, collage, several versions in one image, plastic-looking gold, lens flare, neon glow, floating random particles, stock fantasy scenery. Any person or animal has correct anatomy; count hands, fingers, eyes, limbs and wings.';
const AR={'1:1':'square','3:4':'upright 3:4','4:3':'wide 4:3','9:16':'tall 9:16','16:9':'wide 16:9'};
const REF={none:'',style:'Reference image 1 is for surface, light and richness only. Do not copy its subject, figures, layout or any mark in it.',place:'Reference image 1 shows this same place. Keep its architecture, materials, colours and light exactly; change only what this prompt asks for.',subject:'Reference image 1 shows the subject. Keep its form, proportions and colours; everything else follows this prompt.'};
const cap=s=>s?s[0].toUpperCase()+s.slice(1):s, dot=s=>/[.!?”]$/.test(s)?s:s+'.';
function fileName(i){return i.k+({video:'.mp4',audio:'.wav',vector:'.svg'}[i.m]||'.png')}
function settings(i,o){o=o||{};const ar=o.ar||i.ar;
 if(i.m=='video'){const looped=i.k.startsWith('loop__');return `Video · ${ar} · ${i.du} seconds · Veo 3.1 Lite (10 credits)${i.r?' · frames mode':''}${looped?' · same picture as first and last frame':''}`}
 if(i.m=='audio')return 'Google Flow Music · instrumental · download WAV';
 return `Image · Nano Banana 3 · ${ar} · ${(i.pr==1&&i.m!='vector')||i.ar=='9:16'||i.m=='texture'?'2K':'1K, then download as 2K (free upscale)'}${i.m=='cutout'?' · transparent background on':''}${i.m=='vector'?' · then SVG Editor tool (web)':''}`}
function compose(i,o){o=o||{};if(i.raw)return i.raw;const ar=o.ar||i.ar,med=MEDIA[o.med||i.md]||MEDIA.photo,det=DETAIL[o.det||i.dt||'maximal'],P=[];
 if(i.m=='audio')return `Instrumental only, no voice, no words, no chant, no imitation of any language. ${cap(dot(i.s))} Natural acoustic instruments and real rooms, wide but gentle stereo, no loud peaks, no drop, no build-up, no modern beat. ${/ambience|practice-(focus|sleep|gazing|breath)/.test(i.k)?'Start and end at the same level and texture so it can repeat without a seam.':'End with a natural decay into silence.'}`;
 if(i.m=='video'){const lp=i.k.startsWith('loop__');P.push(`${i.r?'Animate the supplied frame'+(/ to /.test(i.r)?'s, starting on the first and ending on the last':'')+'. ':''}${cap(dot(i.s))}`);
  P.push(lp?'Locked camera on a tripod: no pan, zoom, shake or cut. Nothing enters or leaves the frame. The last frame is identical to the first so the clip repeats without a visible seam. Movement is small enough to read text over it.':'One continuous shot, no cut. Even speed, soft start and soft stop. No shake.');
  P.push('Real materials and real light. Everything not named stays still. No people unless named, no writing or signs, no added objects, no flash or flicker.');P.push('Sound: '+(lp?'none.':'only the natural sound of what is seen, no music, no voice.'));return P.join('\n\n')}
 if(i.m=='texture'){return `A seamless square surface of ${i.s}, filling the whole frame.\n\nSeen exactly from above, no perspective. Even, flat, shadowless light so the surface can be relit later. The pattern runs off every edge and continues on the opposite edge without a visible join. The same scale and tone everywhere: no hero spot, no vignette, no dark corner, no object, no border.\n\nTrue to the real material, with small honest irregularities, sharp from edge to edge.\n\n${NOTEXT} No watermark.`}
 if(i.m=='vector'){return `A single flat emblem: ${i.s}.\n\nOne solid colour, pure white (#FFFFFF), on a plain black (#000000) square. Bold simple shapes, even line weight, rounded joins, wide gaps that stay open at 24 pixels. Straight on, centred, inside the middle 70 percent of the square. No shading, gradient, texture, outline glow or background detail.\n\n${NOTEXT} One emblem only.`}
 const who=i.tr?` The visual language is ${i.tr} throughout; borrow nothing from other cultures.`:'';
 if(i.m=='cutout')P.push(`One single object: ${dot(i.s)}`);else P.push(`${cap(dot(i.s))}${who}`);
 if(i.m=='cutout'&&who)P.push(who.trim());
 P.push(`Make it as ${med[1]}.`);
 const c=[];if(i.p)c.push(`Colours: ${i.p}.`);if(i.l)c.push(`Light: ${i.l}.`);if(c.length)P.push(c.join(' '));
 P.push(det);
 let co=`Format: ${AR[ar]||ar}. ${i.co||''}`.trim();
 co+=i.m=='cutout'?' Transparent background with clean edges: no floor, shadow plate, backdrop or halo. The whole object is visible with an even margin of about 8 percent.':(i.d!='x'&&!i.co?' One clear focus. Nothing important touches the edges.':'');P.push(co);
 const rf=REF[o.ref||(i.r?'place':'none')];if(rf)P.push(rf);
 P.push(i.x?`${i.x} ${NOBAD}`:`${NOTEXT} ${NOBAD}`);
 if(o.note)P.push(o.note);
 return P.join('\n\n')}
if(typeof module!='undefined')module.exports={MEDIA,DETAIL,REF,compose,settings,fileName};
