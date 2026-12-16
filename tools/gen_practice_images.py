#!/usr/bin/env python3
"""Exercise pictures for the daily-practice programme, cut from printed photographs in public-domain books in the owner's library.

Only these operations touch a plate: crop (a box as fractions of the pdf page), deskew (none needed so far), scale (longest side 1200) and levels. Nothing is drawn, redrawn or retouched.
Sources: (a) J. P. Muller, My System: 15 Minutes' Work a Day for Health's Sake (London: Ewart, Seymour & Co., 1912), Internet Archive scan b28130121, fetched into
LIB/public_domain_archive/b28130121/. A spec whose PDF is missing is skipped with a note; the run still succeeds.

Usage: python3 -I tools/gen_practice_images.py <outdir>
Writes <outdir>/practice_img/<archive_id>_<n>.webp (longest side 1200, quality 85) and <outdir>/practice_img/manifest.json:
a list of {"archive_id", "page", "file", "caption", "source"}; "page" is the page field, exactly as written, of the practice record it illustrates
(the practices of ARCHIVE-BOOK-PDG-0010 and ARCHIVE-BOOK-PDG-0014). Deterministic: same inputs, same bytes."""
import json, os, sys
import fitz  # PyMuPDF
from PIL import Image

LIB = '/home/claude/lib'
AID = 'ARCHIVE-BOOK-PDG-0010'
AID14 = 'ARCHIVE-BOOK-PDG-0014'
DUDGEON = 'public_domain_archive/beveragesofchine00dudguoft/beveragesofchine00dudguoft.pdf'  # Dudgeon, Kung-fu, or Tauist Medical Gymnastics, in The Beverages of the Chinese (Tientsin Press, 1895), Internet Archive beveragesofchine00dudguoft
SOURCE14 = 'John Dudgeon, Kung-fu, or Tauist Medical Gymnastics (Tientsin: The Tientsin Press, 1895), Internet Archive scan beveragesofchine00dudguoft, woodcut on pdf p. %d, cropped and scaled only'
MULLER = 'public_domain_archive/b28130121/b28130121.pdf'  # Muller, My System, London: Ewart, Seymour 1912 (Wellcome Library scan, Internet Archive b28130121)
SOURCE = 'J. P. Muller, My System: 15 Minutes\' Work a Day for Health\'s Sake (London: Ewart, Seymour & Co., 1912), Internet Archive scan b28130121, photograph on pdf p. %d, cropped and scaled only'
LONG, QUALITY, DPI = 1200, 85, 300
LEVELS = None   # [black, white] grey points, or None for none (the scan is used as printed)

# archive_id, page (the practice record's page field, exactly), pdf (relative to LIB), pdf_page (of the photograph), box [x0, y0, x1, y1] as fractions of the pdf page, caption
SPECS = [
    dict(archive_id=AID, page='scan b28130121 pdf p. 64', pdf=MULLER, pdf_page=65, box=[0.025, 0.043, 0.964, 0.992], caption='Exercise No. 1: circling the trunk from the hips (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 66', pdf=MULLER, pdf_page=67, box=[0.037, 0.053, 0.943, 0.994], caption='Respiratory exercise with "hip-hold": positions for exhaling, inhaling, and the deep knee-bending (Figs. a to c)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 66', pdf=MULLER, pdf_page=69, box=[0.034, 0.036, 0.943, 0.994], caption='Respiratory exercise with raised arms: exhaling, inhaling, deep knee-bending with clenched hands (Figs. d to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 70', pdf=MULLER, pdf_page=71, box=[0.006, 0.024, 0.964, 0.995], caption='Exercise No. 2: alternate forward and backward swinging of the outstretched leg (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 72', pdf=MULLER, pdf_page=73, box=[0.009, 0.007, 0.949, 0.995], caption='Exercise No. 3: raising the trunk from a recumbent position, degrees from medium to severest (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 74', pdf=MULLER, pdf_page=75, box=[0.006, 0.047, 0.952, 0.981], caption='Exercise No. 4: trunk twisting, "ready" position, side-bending and the twist to the right (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 76', pdf=MULLER, pdf_page=77, box=[0.022, 0.028, 0.955, 0.995], caption='Exercise No. 5: arm circles in the lunge position, left foot and right foot forward (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 78', pdf=MULLER, pdf_page=79, box=[0.069, 0.034, 0.995, 0.995], caption='Exercise No. 6: circling of the legs, lying down (Figs. a to e)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 80', pdf=MULLER, pdf_page=81, box=[0.097, 0.036, 0.986, 0.995], caption='Exercise No. 7: leaning over alternate legs with the trunk twisted (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 82', pdf=MULLER, pdf_page=83, box=[0.118, 0.013, 0.912, 0.995], caption='Exercise No. 8: bending and straightening the arms face down, easy degree to severest (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 86', pdf=MULLER, pdf_page=87, box=[0.034, 0.028, 0.98, 0.977], caption='Exercise No. 9: rubbing of the feet, the top of the back, and round the neck (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 88', pdf=MULLER, pdf_page=89, box=[0.028, 0.0, 0.965, 0.995], caption='Exercise No. 10: rubbing of the arms, shoulders, and from the shoulder-blades under the armpits (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 90', pdf=MULLER, pdf_page=91, box=[0.028, 0.011, 0.968, 0.995], caption='Exercise No. 11: trunk bending with rubbing of breast, stomach, back and legs (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 92', pdf=MULLER, pdf_page=93, box=[0.04, 0.004, 0.986, 0.995], caption='Exercise No. 12: trunk leaning to alternate sides with rubbing of thigh, hip and stomach (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 94', pdf=MULLER, pdf_page=95, box=[0.037, 0.0, 0.99, 0.995], caption='Exercise No. 13: trunk twisting with arm swing, downward pressure and rubbing of the back (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 96', pdf=MULLER, pdf_page=97, box=[0.05, 0.023, 0.995, 0.995], caption='Exercise No. 14: alternate raising of the legs sideways with rubbing of the sides and thighs (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 98', pdf=MULLER, pdf_page=99, box=[0.044, 0.0, 0.993, 0.995], caption='Exercise No. 15: raising of each knee with rubbing of the legs, front and back of the body (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 100', pdf=MULLER, pdf_page=101, box=[0.033, 0.0, 0.995, 0.995], caption='Exercise No. 16: flinging of the trunk to the sides, each hand rubbing its own side (Figs. a to c)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 102', pdf=MULLER, pdf_page=103, box=[0.033, 0.0, 0.961, 0.995], caption='Exercise No. 17: flinging twist of the trunk with rubbing across the breast (Figs. a to c)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 104', pdf=MULLER, pdf_page=105, box=[0.012, 0.038, 0.986, 0.995], caption='Exercise No. 18: flinging of the trunk backwards and forwards, rubbing breast and loins (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 117', pdf=MULLER, pdf_page=119, box=[0.04, 0.056, 0.983, 0.992], caption='Neck exercises Nos. 1 to 3: resisted bending and turning of the head (Figs. a to b and plates)'),
]

# ---- ARCHIVE-BOOK-PDG-0014: John Dudgeon, Kung-fu, or Tauist Medical Gymnastics (Tientsin: The Tientsin Press, 1895), woodcuts ----
# BEGIN PDG-0014 SPECS
SPECS += [
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 110', pdf=DUDGEON, pdf_page=111, box=[0.095, 0.371, 0.845, 0.91], caption='Eight Ornamental Sections No. 1: Knocking the teeth and collecting the spirits (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 112', pdf=DUDGEON, pdf_page=112, box=[0.169, 0.265, 0.946, 0.856], caption='Eight Ornamental Sections No. 2: Shaking the "Heavenly Pillar" (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 113', pdf=DUDGEON, pdf_page=113, box=[0.067, 0.232, 0.815, 0.904], caption='Eight Ornamental Sections No. 3: The Tongue Exciting Gargling and Swallowing the Saliva (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 114', pdf=DUDGEON, pdf_page=115, box=[0.07, 0.266, 0.806, 0.822], caption='Eight Ornamental Sections No. 4: Rubbing the Kidneys (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 116', pdf=DUDGEON, pdf_page=116, box=[0.28, 0.299, 0.798, 0.808], caption='Eight Ornamental Sections No. 5: Winding the Single Pulley (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 117', pdf=DUDGEON, pdf_page=117, box=[0.134, 0.341, 0.831, 0.899], caption='Eight Ornamental Sections No. 6: Winding the Double Pulley (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 118', pdf=DUDGEON, pdf_page=118, box=[0.161, 0.246, 0.888, 0.896], caption='Eight Ornamental Sections No. 7: Pressing the Vertex (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 119', pdf=DUDGEON, pdf_page=119, box=[0.092, 0.477, 0.822, 0.901], caption='Eight Ornamental Sections No. 8: Grasping the Hook (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 120', pdf=DUDGEON, pdf_page=121, box=[0.172, 0.225, 0.77, 0.859], caption='Five Animals, Figure 1: The Tiger (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 122', pdf=DUDGEON, pdf_page=122, box=[0.092, 0.303, 0.949, 0.903], caption='Five Animals, Figure 2: The Bear (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 123', pdf=DUDGEON, pdf_page=123, box=[0.175, 0.278, 0.773, 0.889], caption='Five Animals, Figure 3: The Deer (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 124', pdf=DUDGEON, pdf_page=124, box=[0.123, 0.253, 0.899, 0.833], caption='Five Animals, Figure 4: The Monkey (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 125', pdf=DUDGEON, pdf_page=126, box=[0.225, 0.224, 0.919, 0.911], caption='Five Animals, Figure 5: The Bird (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 129', pdf=DUDGEON, pdf_page=130, box=[0.148, 0.113, 0.845, 0.644], caption="Year's Kung-fu, term 1: Beginning of Spring (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 131', pdf=DUDGEON, pdf_page=131, box=[0.076, 0.348, 0.924, 0.912], caption="Year's Kung-fu, term 3: Waking of Insects (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 132', pdf=DUDGEON, pdf_page=132, box=[0.09, 0.383, 0.869, 0.911], caption="Year's Kung-fu, term 4: Spring Equinox (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 133', pdf=DUDGEON, pdf_page=133, box=[0.067, 0.308, 0.949, 0.832], caption="Year's Kung-fu, term 5: Pure Brightness (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 134', pdf=DUDGEON, pdf_page=134, box=[0.177, 0.203, 0.85, 0.896], caption="Year's Kung-fu, term 6: Corn Rain (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 138', pdf=DUDGEON, pdf_page=139, box=[0.067, 0.213, 0.891, 0.774], caption="Year's Kung-fu, term 7: Beginning of Summer (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 139', pdf=DUDGEON, pdf_page=140, box=[0.103, 0.221, 0.949, 0.916], caption="Year's Kung-fu, term 8: Small Full (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 141', pdf=DUDGEON, pdf_page=142, box=[0.181, 0.209, 0.82, 0.909], caption="Year's Kung-fu, term 9: Sprouting Seeds (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 143', pdf=DUDGEON, pdf_page=143, box=[0.073, 0.372, 0.9, 0.857], caption="Year's Kung-fu, term 10: Summer Solstice (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 144', pdf=DUDGEON, pdf_page=144, box=[0.067, 0.365, 0.949, 0.872], caption="Year's Kung-fu, term 11: Slight Heat (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 145', pdf=DUDGEON, pdf_page=145, box=[0.068, 0.348, 0.935, 0.874], caption="Year's Kung-fu, term 12: Great Heat (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 148', pdf=DUDGEON, pdf_page=148, box=[0.112, 0.387, 0.918, 0.932], caption="Year's Kung-fu, term 13: Beginning of Autumn (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 149', pdf=DUDGEON, pdf_page=149, box=[0.087, 0.36, 0.908, 0.892], caption="Year's Kung-fu, term 14: Stopping of Heat (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 150', pdf=DUDGEON, pdf_page=150, box=[0.093, 0.374, 0.943, 0.896], caption="Year's Kung-fu, term 15: White Dew (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 151', pdf=DUDGEON, pdf_page=151, box=[0.07, 0.321, 0.893, 0.859], caption="Year's Kung-fu, term 16: Autumnal Equinox (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 151', pdf=DUDGEON, pdf_page=152, box=[0.114, 0.232, 0.91, 0.92], caption="Year's Kung-fu, term 17: Cold Dew (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 153', pdf=DUDGEON, pdf_page=153, box=[0.067, 0.403, 0.949, 0.923], caption="Year's Kung-fu, term 18: Frost's Descent (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 155', pdf=DUDGEON, pdf_page=155, box=[0.067, 0.38, 0.93, 0.888], caption="Year's Kung-fu, term 19: Beginning of Winter (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 156', pdf=DUDGEON, pdf_page=156, box=[0.096, 0.305, 0.949, 0.889], caption="Year's Kung-fu, term 20: Slight Snow (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 157', pdf=DUDGEON, pdf_page=157, box=[0.067, 0.245, 0.949, 0.949], caption="Year's Kung-fu, term 21: Great Snow (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 158', pdf=DUDGEON, pdf_page=158, box=[0.093, 0.362, 0.946, 0.867], caption="Year's Kung-fu, term 22: Winter Solstice (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 158', pdf=DUDGEON, pdf_page=159, box=[0.067, 0.248, 0.907, 0.896], caption="Year's Kung-fu, term 23: Slight Cold (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 160', pdf=DUDGEON, pdf_page=160, box=[0.067, 0.393, 0.949, 0.9], caption="Year's Kung-fu, term 24: Great Cold (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 163', pdf=DUDGEON, pdf_page=163, box=[0.169, 0.46, 0.812, 0.932], caption="Medicinal Kung No. 3: Hsii Shen-weng's Method of preserving the Air and opening the Passes (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 164', pdf=DUDGEON, pdf_page=165, box=[0.205, 0.138, 0.863, 0.611], caption='Medicinal Kung No. 4: The Immortal with the Iron Crutch pointing the Way (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 166', pdf=DUDGEON, pdf_page=166, box=[0.167, 0.474, 0.809, 0.904], caption='Medicinal Kung No. 5: The Maiden Immortal Ho slowly ascending to Heaven (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 167', pdf=DUDGEON, pdf_page=167, box=[0.159, 0.59, 0.842, 0.914], caption="Medicinal Kung No. 6: Pai Yii-ch'an seizing his Food like the Tiger (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 169', pdf=DUDGEON, pdf_page=169, box=[0.106, 0.317, 0.899, 0.91], caption="Medicinal Kung No. 8: The Immortal Maiden Ts'ao looking at the Figure of the Ultimate Principle of Being (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 171', pdf=DUDGEON, pdf_page=171, box=[0.189, 0.331, 0.833, 0.904], caption='Medicinal Kung No. 11: Chang Tze-yung driving the Pestle (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 172', pdf=DUDGEON, pdf_page=172, box=[0.074, 0.617, 0.949, 0.874], caption='Medicinal Kung No. 12: Miss Huang-hua Sleeping on Ice (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 173', pdf=DUDGEON, pdf_page=173, box=[0.09, 0.539, 0.933, 0.83], caption="Medicinal Kung No. 13: Yin Ch'ing-ho's Sleeping Plan (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 174', pdf=DUDGEON, pdf_page=174, box=[0.103, 0.39, 0.889, 0.814], caption="Medicinal Kung No. 14: Li Ch'i-ch'an's Method of dispersing the Semen (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 175', pdf=DUDGEON, pdf_page=175, box=[0.136, 0.447, 0.844, 0.901], caption='Medicinal Kung No. 15: The Maiden Chang Chen-nu fixing her Animal Spirits (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 177', pdf=DUDGEON, pdf_page=177, box=[0.181, 0.318, 0.9, 0.865], caption='Medicinal Kung No. 18: Ko Hsien-weng opening the Thorax (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 178', pdf=DUDGEON, pdf_page=178, box=[0.166, 0.349, 0.787, 0.881], caption="Medicinal Kung No. 19: Wang Yii-yang's Method of dispersing Pain (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 181', pdf=DUDGEON, pdf_page=181, box=[0.136, 0.579, 0.883, 0.869], caption="Medicinal Kung No. 22: Ch'en's kung for obtaining his Great Sleep (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 181', pdf=DUDGEON, pdf_page=182, box=[0.067, 0.527, 0.949, 0.928], caption="Medicinal Kung No. 22: Ch'en's sleeping kung, second woodcut on the page (as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 185', pdf=DUDGEON, pdf_page=185, box=[0.164, 0.231, 0.855, 0.749], caption="Medicinal Kung No. 24: Han Hsiang-tse's Figure for nourishing Man's Heart (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 186', pdf=DUDGEON, pdf_page=186, box=[0.26, 0.333, 0.723, 0.914], caption="Medicinal Kung No. 25: Miss Chao-ling's Method of making disease go (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 188', pdf=DUDGEON, pdf_page=188, box=[0.095, 0.41, 0.826, 0.801], caption="Medicinal Kung No. 27: Ch'en Hsi-i imitating the Cow descending from looking at the Moon (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 189', pdf=DUDGEON, pdf_page=189, box=[0.114, 0.337, 0.874, 0.907], caption='Medicinal Kung No. 28: Fu-yeu-ti-chiin drawing the Sword from its Scabbard (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 191', pdf=DUDGEON, pdf_page=191, box=[0.123, 0.21, 0.859, 0.702], caption="Medicinal Kung No. 30: Ch'en Ni-wan's Method of grasping the Wind's Nest (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 192', pdf=DUDGEON, pdf_page=192, box=[0.136, 0.202, 0.853, 0.776], caption="Medicinal Kung No. 31: Ts'ao Kwo-chieu taking off his Boots (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 193', pdf=DUDGEON, pdf_page=193, box=[0.161, 0.468, 0.828, 0.901], caption="Medicinal Kung No. 32: Chao Shang-tsao's Method of transferring and stopping the ching (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 194', pdf=DUDGEON, pdf_page=194, box=[0.087, 0.52, 0.922, 0.89], caption="Medicinal Kung No. 33: The pure peaceful Heavenly Preceptor's Sleeping Kung (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 196', pdf=DUDGEON, pdf_page=196, box=[0.071, 0.182, 0.926, 0.665], caption='Medicinal Kung No. 34: Sua Hsuen-hsii imitating the Black Dragon taking hold of his Claws (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 197', pdf=DUDGEON, pdf_page=197, box=[0.153, 0.321, 0.88, 0.853], caption="Medicinal Kung No. 35: Kau Hsiang-sien's imitation of the Phoenix spreading its Wings (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 198', pdf=DUDGEON, pdf_page=198, box=[0.156, 0.351, 0.833, 0.888], caption='Medicinal Kung No. 36: Fu Yuen-hsu embracing the Vertex (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 199', pdf=DUDGEON, pdf_page=199, box=[0.119, 0.34, 0.866, 0.688], caption='Medicinal Kung No. 37: The immortal Li Hung-chi admiring the Moon (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 200', pdf=DUDGEON, pdf_page=200, box=[0.122, 0.163, 0.878, 0.692], caption="Medicinal Kung No. 38: Li T'ieh-kwai the Immortal leaning on his Staff (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 201', pdf=DUDGEON, pdf_page=201, box=[0.122, 0.39, 0.899, 0.897], caption="Medicinal Kung No. 39: The True Jade Immortal's method of harmonizing the Hall of the Kidneys (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 202', pdf=DUDGEON, pdf_page=202, box=[0.067, 0.377, 0.894, 0.884], caption="Medicinal Kung No. 40: Li Ye-p'o imitating the child reverencing (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 203', pdf=DUDGEON, pdf_page=203, box=[0.115, 0.377, 0.845, 0.803], caption="Medicinal Kung No. 41: Lan Ts'ai-ho imitating the Black Dragon shaking his Horns (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 204', pdf=DUDGEON, pdf_page=204, box=[0.067, 0.385, 0.946, 0.699], caption='Medicinal Kung No. 42: Hsia Yiin-feng imitating the Black Dragon in a horizontal position on the Ground (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 205', pdf=DUDGEON, pdf_page=205, box=[0.093, 0.304, 0.87, 0.825], caption="Medicinal Kung No. 43: Ho T'ai-ku supporting Heaven, seated (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 206', pdf=DUDGEON, pdf_page=206, box=[0.084, 0.397, 0.921, 0.904], caption='Medicinal Kung No. 44: Liu Hsi-ku exhibiting terribly the Ferocious Tiger (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 207', pdf=DUDGEON, pdf_page=207, box=[0.137, 0.417, 0.831, 0.904], caption='Medicinal Kung No. 45: Miss Sun Pu-erh waving the Flag (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 208', pdf=DUDGEON, pdf_page=208, box=[0.213, 0.359, 0.792, 0.809], caption='Medicinal Kung No. 46: Chiang Yao-yang imitating the Child worshipping the Goddess of Mercy (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 209', pdf=DUDGEON, pdf_page=209, box=[0.106, 0.271, 0.778, 0.809], caption="Medicinal Kung No. 47: Tung Fang-shuo's Method of grasping his Big Toes (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 210', pdf=DUDGEON, pdf_page=210, box=[0.104, 0.395, 0.949, 0.792], caption="Medicinal Kung No. 48: The Patriarch of P'eng's Method of brightening the Vision (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 216', pdf=DUDGEON, pdf_page=216, box=[0.067, 0.306, 0.949, 0.918], caption='Extra Curative Kung No. 6 (woodcut printed on the page of Nos. 4 to 6)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 217', pdf=DUDGEON, pdf_page=217, box=[0.163, 0.305, 0.941, 0.705], caption='Extra Curative Kung No. 7 (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 218', pdf=DUDGEON, pdf_page=218, box=[0.076, 0.193, 0.787, 0.568], caption='Extra Curative Kung No. 9 (woodcut printed on the page of Nos. 9 and 10)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 221', pdf=DUDGEON, pdf_page=221, box=[0.067, 0.134, 0.93, 0.919], caption='Dragon Series No. 2: The Dragon wagging his Tail (woodcut as printed; shows two standing figures)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 224', pdf=DUDGEON, pdf_page=224, box=[0.067, 0.441, 0.949, 0.816], caption='Tiger Series No. 2: The Tiger coming out of the Cave (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 225', pdf=DUDGEON, pdf_page=225, box=[0.067, 0.254, 0.949, 0.732], caption='Tiger Series No. 4: The Relaxing-Tendon Tiger (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 245', pdf=DUDGEON, pdf_page=246, box=[0.24, 0.238, 0.83, 0.661], caption='Kneading tools: the wooden pestle and the mallet (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 128', pdf=DUDGEON, pdf_page=128, box=[0.067, 0.378, 0.949, 0.894], caption='The liver as a dragon (woodcut as printed; illustration of the viscus for the spring exercises)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 136', pdf=DUDGEON, pdf_page=135, box=[0.067, 0.244, 0.894, 0.671], caption='The gall-bladder as a tortoise coiled round by a serpent (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 136', pdf=DUDGEON, pdf_page=137, box=[0.067, 0.275, 0.932, 0.857], caption='The heart as the Scarlet Bird (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 146', pdf=DUDGEON, pdf_page=146, box=[0.067, 0.437, 0.949, 0.893], caption='The spleen as a phoenix (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 147', pdf=DUDGEON, pdf_page=147, box=[0.067, 0.429, 0.949, 0.807], caption='The lungs as a tiger (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 263', pdf=DUDGEON, pdf_page=263, box=[0.23, 0.335, 0.724, 0.909], caption='Twelve Ornamental Sections, position 1: The First Aspect of Wei-to, offering the Pestle (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 264', pdf=DUDGEON, pdf_page=264, box=[0.139, 0.246, 0.949, 0.804], caption='Twelve Ornamental Sections, position 2: The Second Aspect of Wei-to (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 265', pdf=DUDGEON, pdf_page=265, box=[0.249, 0.135, 0.649, 0.751], caption='Twelve Ornamental Sections, position 3: The Third Aspect of Wei-to (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 266', pdf=DUDGEON, pdf_page=266, box=[0.35, 0.177, 0.751, 0.779], caption='Twelve Ornamental Sections, position 4: Taking away a star and changing the Dipper for it (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 267', pdf=DUDGEON, pdf_page=267, box=[0.09, 0.213, 0.815, 0.72], caption="Twelve Ornamental Sections, position 5: Pulling Nine Oxen's tails backwards (woodcut as printed)"),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 268', pdf=DUDGEON, pdf_page=268, box=[0.219, 0.186, 0.858, 0.781], caption='Twelve Ornamental Sections, position 6: Pushing out the Claws and Extending the Wings (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 269', pdf=DUDGEON, pdf_page=269, box=[0.262, 0.163, 0.635, 0.753], caption='Twelve Ornamental Sections, position 7: Nine Devils drawing a dagger (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 270', pdf=DUDGEON, pdf_page=270, box=[0.219, 0.176, 0.864, 0.691], caption='Twelve Ornamental Sections, position 8: Three Plates falling on the ground (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 271', pdf=DUDGEON, pdf_page=271, box=[0.227, 0.159, 0.698, 0.729], caption='Twelve Ornamental Sections, position 9: The Azure Dragon stretching its Claws (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 272', pdf=DUDGEON, pdf_page=272, box=[0.109, 0.199, 0.905, 0.601], caption='Twelve Ornamental Sections, position 10: The Lying Tiger springing at his Food (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 273', pdf=DUDGEON, pdf_page=273, box=[0.183, 0.211, 0.732, 0.613], caption='Twelve Ornamental Sections, position 11: Making a Bow (woodcut as printed)'),
    dict(archive_id=AID14, page='scan beveragesofchine00dudguoft pdf p. 274', pdf=DUDGEON, pdf_page=274, box=[0.296, 0.141, 0.696, 0.591], caption='Twelve Ornamental Sections, position 12: Wagging the Tail (woodcut as printed)'),
]
# END PDG-0014 SPECS

def main(out):
    d = os.path.join(out, 'practice_img'); os.makedirs(d, exist_ok=True)
    for f in os.listdir(d):
        if f.endswith('.webp') or f == 'manifest.json': os.remove(os.path.join(d, f))
    man, n, docs = [], {}, {}
    for s in SPECS:
        path = os.path.join(LIB, s['pdf'])
        if not os.path.exists(path):
            print('skip (missing pdf):', s['pdf'], s['caption'][:40]); continue
        doc = docs.get(path) or docs.setdefault(path, fitz.open(path))
        page = doc[s['pdf_page'] - 1]
        r = page.rect; b = s['box']
        clip = fitz.Rect(r.x0 + b[0] * r.width, r.y0 + b[1] * r.height, r.x0 + b[2] * r.width, r.y0 + b[3] * r.height)
        pm = page.get_pixmap(dpi=DPI, clip=clip, alpha=False)
        im = Image.frombytes('RGB', (pm.width, pm.height), pm.samples)
        if LEVELS:
            lo, hi = LEVELS; im = im.point(lambda v: 0 if v <= lo else 255 if v >= hi else int((v - lo) * 255 / (hi - lo)))
        k = im.size; sc = LONG / max(k)
        if sc < 1: im = im.resize((max(1, round(k[0] * sc)), max(1, round(k[1] * sc))), Image.LANCZOS)
        n[s['archive_id']] = n.get(s['archive_id'], 0) + 1
        name = '%s_%d.webp' % (s['archive_id'], n[s['archive_id']])
        im.save(os.path.join(d, name), 'WEBP', quality=QUALITY, method=6)
        man.append({'archive_id': s['archive_id'], 'page': s['page'], 'file': name, 'caption': s['caption'], 'source': (SOURCE14 if s['archive_id'] == AID14 else SOURCE) % s['pdf_page']})
    with open(os.path.join(d, 'manifest.json'), 'w', encoding='utf-8') as f: json.dump(man, f, ensure_ascii=False, indent=1)
    print('practice_img: %d pictures written to %s' % (len(man), d))

if __name__ == '__main__':
    if len(sys.argv) != 2: sys.exit('usage: python3 -I tools/gen_practice_images.py <outdir>')
    main(sys.argv[1])
