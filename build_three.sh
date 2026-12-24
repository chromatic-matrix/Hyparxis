#!/bin/bash
# Reproducible build of the three apps from source, with tests, logs, hashes and a release manifest.
# Usage: ./build_three.sh [--rebuild-core]   (rebuild-core regenerates core.sqlite from the archive first)
set -e
SHIP=/home/claude/ship; OUT=/mnt/user-data/outputs; LOG=$SHIP/logs; mkdir -p $LOG $SHIP/apk $SHIP/daily
cd /home/claude/magnum
python3 -I -m unittest discover -s tools/hpc/tests > $LOG/hpc_tests.log 2>&1 || { echo "HPC TESTS FAILED"; exit 1; }
python3 -I tools/tgs_segment.py /home/claude/work/tarot/tgs.txt /home/claude/work/tarot/tgs_sections.json > $LOG/tarot.log 2>&1
python3 -I tools/build_tarot.py /home/claude/lib/tarot_gs /home/claude/archive/corpus.db /home/claude/work/tarot/tgs_sections.json core/data/tgs_notes.json arcana/src/main/assets/tarot core/data/tarot_alt.json >> $LOG/tarot.log 2>&1
python3 -I tools/test_gen_golden_serpent.py >> $LOG/tarot.log 2>&1 || { echo "GOLDEN SERPENT TESTS FAILED"; exit 1; }
python3 -I tools/gen_golden_serpent.py /home/claude/archive/owner_media/golden_serpent/card_descriptions_owner_2026-12-20.txt /home/claude/work/tarot/tgs.txt arcana/src/main/assets/tarot/gs_text.json >> $LOG/tarot.log 2>&1 || exit 1  # full card descriptions, verbatim, for the card page
python3 -I tools/extract_agrippa_seals.py "/home/claude/lib/Books_1_1/Books 1/Three_Books_of_Occult_Philosophy_by_Heinrich_Cornelius_Agrippa_von.pdf" magus/src/main/assets core/build-assets > $LOG/seals.log 2>&1
python3 -I tools/cut_scripts.py "/home/claude/lib/Books_1_1/Books 1/Three_Books_of_Occult_Philosophy_by_Heinrich_Cornelius_Agrippa_von.pdf" arcana/src/main/assets >> $LOG/seals.log 2>&1
python3 -I tools/extract_goetia.py "/home/claude/lib/Books_4/Books 4/The Lesser Key of Solomon - Goetia.pdf" core/build-assets core/data/goetia.json >> $LOG/seals.log 2>&1
python3 -I tools/extract_olympic.py "/home/claude/lib/Books_2_1/Books 2/Arbatel Concerning the Magic of Ancients Joseph H_ Peterson.pdf" "/home/claude/lib/Books_4/Books 4/Turner, Robert, Rowe, Benjamin - Arbatel of Magick - 1655, 1999, Independently Published.pdf" core/build-assets core/data/olympic.json >> $LOG/seals.log 2>&1
python3 -I tools/extract_enochian.py "/home/claude/lib/Books_1_1/Books 1/Mysteriorum Libri Quinque edited by Joseph H. Peterson.pdf" arcana/src/main/assets >> $LOG/seals.log 2>&1
python3 -I tools/extract_hexagrams.py "/home/claude/lib/Books_1_1/Books 1/The Golden Dawn 7th Edition by Israel Regardie (wizardforums.com).pdf" core/build-assets/hexagrams >> $LOG/seals.log 2>&1
python3 -I tools/test_tts_shim.py > $LOG/tts_shim.log 2>&1 || { echo "TTS SHIM TEST FAILED"; exit 1; }
python3 -I tools/test_magus_theme.py > $LOG/magus_theme.log 2>&1 || { echo "MAGUS THEME TEST FAILED"; exit 1; }
if [ "$1" = "--rebuild-core" ]; then
  python3 -I /home/claude/core/build_core.py > $LOG/core_build.log 2>&1; python3 -I /home/claude/core/test_core.py >> $LOG/core_build.log 2>&1
  cp /home/claude/core/build/core.sqlite core/build-assets/core.sqlite
fi
[ -d /home/claude/archive/owner_media/images_2026-11-30 ] && { python3 -I tools/import_owner_images.py /home/claude/archive/owner_media/images_2026-11-30 core/build-assets/owner_images > $LOG/owner_images.log 2>&1 || exit 1; }  # else keep the restored core/build-assets/owner_images
python3 -I tools/gen_egyptian_calendar.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PGM-0011.json core/build-assets magus/src/main/assets >> $LOG/owner_images.log 2>&1 || exit 1
python3 -I tools/gen_workbench.py /home/claude/archive/mining/records/agent core/build-assets magus/src/main/assets >> $LOG/owner_images.log 2>&1 || exit 1
[ -f core/data/extended_interp.json ] && cp core/data/extended_interp.json core/build-assets/extended_interp.json
sh tools/import_nova_genesis.sh /home/claude/archive/owner_media/drive/nova_genesis/NG-0010_vector_108in.pdf core/build-assets/ar >> $LOG/owner_images.log 2>&1
python3 -I tools/gen_ar_plates.py core/build-assets/ar >> $LOG/owner_images.log 2>&1 || exit 1  # magic circles cut from pre-1931 printed plates (manifest read by suite ArExtra)
python3 -I tools/gen_practice_images.py core/build-assets >> $LOG/owner_images.log 2>&1 || exit 1  # exercise photographs cut from Muller, My System (1912) for the daily practices (manifest practice_img/manifest.json)
[ -d /home/claude/archive/media/artpack ] && { python3 -I tools/gen_art_skin.py /home/claude/archive/media/artpack ui/src/main/assets/art --painted /home/claude/archive/media/painted > $LOG/art_skin.log 2>&1 || echo "ART SKIN: generator failed (see $LOG/art_skin.log); the committed assets in ui/src/main/assets/art are kept"; }  # art skin: museum CC0 works + painted plates (ui ArtSkin.kt)
python3 -I tools/gen_psalms.py /home/claude/archive/mining/sources/psalms core/build-assets magus/src/main/assets >> $LOG/owner_images.log 2>&1 || exit 1
python3 -I tools/gen_genii.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-THE-0022.json --psalms /home/claude/archive/mining/sources/psalms core/build-assets/genii.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_heptarchia_book.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-ENO-0008.json core/build-assets/heptarchia_book.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_testimonial.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-UNC-0035.json core/build-assets/testimonial.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_abramelin18.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-HGA-0004.json core/build-assets/abramelin18.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/flow/gen_vision.py $LOG/vision.txt $LOG/vision.json core/build-assets/visions.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/flow/gen_works.py $LOG core/build-assets/statements.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_book_reviews.py /home/claude/archive/mining/records/agent proj/decisions/book_use.json core/build-assets/book_reviews.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_psalm_amulet.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-KAB-0014.json core/build-assets/psalm_amulet.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_geomancy_earth.py /home/claude/archive/mining/records/agent core/build-assets/geomancy_earth.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_rune_builder.py /home/claude/archive/mining/records/agent core/build-assets/rune_builder.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_sigil_rite.py
python3 -I tools/gen_art_about.py /home/claude/archive/media/painted
[ -d /home/claude/archive/media/commons ] && { python3 -I tools/import_commons.py /home/claude/archive/media/commons core/build-assets/commons >> $LOG/owner_images.log 2>&1 || exit 1; }
rm -rf magus/src/main/assets/commons && cp -r core/build-assets/commons magus/src/main/assets/commons
cp /home/claude/archive/mining/personal/natal_extended.json core/build-assets/natal_extended.json
python3 -I tools/gen_dossier.py core/build-assets/core.sqlite /home/claude/archive/mining/sources/heptameron_days.json magus/src/main/assets > $LOG/gen_dossier.log 2>&1 || { cat $LOG/gen_dossier.log; exit 1; }
[ -f /home/claude/archive/owner_media/prayers/daily_archangel_prayers.txt ] && { python3 -I tools/gen_archangel_prayers.py /home/claude/archive/owner_media/prayers/daily_archangel_prayers.txt magus/src/main/assets/archangel_prayers.json core/build-assets/archangel_prayers.json >> $LOG/gen_dossier.log 2>&1 || exit 1; }
python3 -I tools/gen_media_index.py core/build-assets/media.json magus/src/main/assets/media.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_pd_texts.py /home/claude/archive/corpus.db core/build-assets/core.sqlite magus/src/main/assets/pd_texts.json >> $LOG/gen_dossier.log 2>&1 || exit 1
# Book readings of the extended natal placements (table placement_reading; owner request 13-15 Dec 2026): read by core/PlacementLore.kt
python3 -I tools/test_gen_placement_readings.py >> $LOG/gen_dossier.log 2>&1 || { echo "PLACEMENT READING TESTS FAILED"; exit 1; }
python3 -I tools/gen_placement_readings.py /home/claude/archive/mining/records/agent core/build-assets/core.sqlite /home/claude/archive/mining/excluded.json >> $LOG/gen_dossier.log 2>&1 || exit 1
# Fixed stars from Robson, The Fixed Stars and Constellations in Astrology (1923), record PDG-0021 (tables fixed_star*; empty until the record exists): read by core/FixedStars.kt
python3 -I tools/test_gen_fixed_stars.py >> $LOG/gen_dossier.log 2>&1 || { echo "FIXED STAR TESTS FAILED"; exit 1; }
python3 -I tools/gen_fixed_stars.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PDG-0021.json core/build-assets/core.sqlite >> $LOG/gen_dossier.log 2>&1 || exit 1
# Daily practice library from the books (table daily_practice; OMNI-PRAXIS track phases 1-2, 16 Dec 2026): read by core/DailyPractice.kt
python3 -I tools/test_gen_daily_practice.py >> $LOG/gen_dossier.log 2>&1 || { echo "DAILY PRACTICE TESTS FAILED"; exit 1; }
python3 -I tools/gen_daily_practice.py /home/claude/archive/mining/records/agent core/build-assets/core.sqlite /home/claude/archive/mining/excluded.json >> $LOG/gen_dossier.log 2>&1 || exit 1
# Flagged workings outside Daily practice (audit D-02/D-03, 21 Dec 2026): ritual.flagged/flag_reason and table flagged_item (Formularium spells,
# mined spells and practices), by the one shared rule in tools/harm_rules.py: read by core/RiteFlags.kt (lists hide them unless "Show flagged workings" is on)
python3 -I tools/test_gen_flags.py >> $LOG/gen_dossier.log 2>&1 || { echo "FLAG TESTS FAILED"; exit 1; }
python3 -I tools/gen_flags.py /home/claude/archive/mining/records/agent core/build-assets/core.sqlite /home/claude/archive/mining/reviews.json >> $LOG/gen_dossier.log 2>&1 || exit 1
# In your books (audit section 2, 21 Dec 2026): every record's names, correspondences, tables, timing rules, materia, disagreements and source
# texts as rows with a full-text index (tables mined_book, mined_item, mined_item_fts, mined_item_count): read by core/MinedLibrary.kt, suite MinedLibraryScreen
python3 -I tools/test_gen_mined_items.py >> $LOG/gen_dossier.log 2>&1 || { echo "MINED ITEM TESTS FAILED"; exit 1; }
python3 -I tools/gen_mined_items.py /home/claude/archive/mining/records/agent core/build-assets/core.sqlite /home/claude/archive/mining/excluded.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_tarot_evidence.py core/build-assets/core.sqlite /home/claude/archive/mining/records/agent core/build-assets/tarot_evidence.json >> $LOG/gen_dossier.log 2>&1 || exit 1
# Psalm finder (tables psalm_use, psalm_weekday) and two books side by side (source_pair, paired_text; Orphic hymns): after daily_practice, which they link to (20 Dec 2026)
python3 -I tools/test_gen_psalm_uses.py >> $LOG/gen_dossier.log 2>&1 || { echo "PSALM / SOURCE PAIR TESTS FAILED"; exit 1; }
python3 -I tools/gen_psalm_uses.py /home/claude/archive/mining/records/agent /home/claude/archive/mining/sources/swart_psalm_uses.json core/build-assets/core.sqlite /home/claude/archive/mining/excluded.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_source_pairs.py /home/claude/archive/mining/records/agent core/build-assets/core.sqlite >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_squares.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PLM-0024.json core/build-assets/core.sqlite magus/src/main/assets/planet_squares.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_square_patterns.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PLM-0024.json core/build-assets/square_patterns.json >> $LOG/gen_dossier.log 2>&1 || exit 1
# ARS SACRA lab data (owner's research lab, 20 Dec 2026): curated motifs, edges, rival conflicts, decan streams, tree, 72 triads, style tokens (tables as_*): read by core/ArsSacra.kt
python3 -I tools/test_gen_ars_sacra.py >> $LOG/gen_dossier.log 2>&1 || { echo "ARS SACRA TESTS FAILED"; exit 1; }
ASD=/home/claude/archive/owner_media/ars_sacra/handoff/ARS_SACRA_HANDOFF_2026-12-20/data; [ -d "$ASD" ] && { python3 -I tools/gen_ars_sacra.py "$ASD" core/build-assets/core.sqlite >> $LOG/gen_dossier.log 2>&1 || { tail -3 $LOG/gen_dossier.log; exit 1; }; }  # absent package: the screen says the tables are not in this build
python3 -I tools/test_gen_angels.py >> $LOG/gen_dossier.log 2>&1 && python3 -I tools/gen_angels.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-THE-0012.json core/build-assets/core.sqlite >> $LOG/gen_dossier.log 2>&1 || { echo "ANGELS FAILED"; exit 1; }  # Webster, Encyclopedia of Angels (tables angel*): read by core/Angels.kt, suite AngelsScreen
python3 -I tools/test_gen_kemet.py >> $LOG/gen_dossier.log 2>&1 && python3 -I tools/gen_kemet.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-HGA-0003.json core/build-assets/core.sqlite >> $LOG/gen_dossier.log 2>&1 || { echo "KEMET FAILED"; exit 1; }  # Clark, Sacred Magic of Ancient Egypt (HGA-0003): tables kemet_*, read by core/Kemet.kt
python3 -I tools/gen_scrying.py core/build-assets/core.sqlite core/build-assets/scrying.json magus/src/main/assets/scrying.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_amulets.py /home/claude/archive/mining/records/agent/ARCHIVE-UPLD-2026C-08.json core/build-assets/core.sqlite core/build-assets/amulets.json magus/src/main/assets/amulets.json > $LOG/gen_amulets.log 2>&1 || { echo "GEN_AMULETS FAILED"; exit 1; }
python3 -I tools/gen_mansions_buni.py /home/claude/archive/mining/records/agent/ARCHIVE-UPLD-2026D-01.json /home/claude/archive/mining/records/agent/ARCHIVE-UPLD-2026D-16.json core/build-assets/mansions_buni.json magus/src/main/assets/mansions_buni.json > $LOG/gen_mansions_buni.log 2>&1 || { echo "GEN_MANSIONS_BUNI FAILED"; exit 1; }
python3 -I tools/gen_daniel.py /home/claude/archive/mining/records/agent/ARCHIVE-UPLD-2026D-12.json core/build-assets/daniel.json magus/src/main/assets/daniel.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_recitations.py /home/claude/archive/mining/records/agent core/build-assets/recitations_books.json magus/src/main/assets/recitations_books.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_pastlife.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-AST-0004.json core/build-assets/pastlife.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_buni_squares.py /home/claude/archive/mining/records/agent/ARCHIVE-UPLD-2026D-18.json core/build-assets/buni_squares.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_hept_circle.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-CHA-0014.json core/build-assets/hept_circle.json magus/src/main/assets/hept_circle.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_mining_status.py /home/claude/archive/mining/MINING_QUEUE.json /home/claude/archive/mining/records/agent core/build-assets/core.sqlite core/build-assets/mining_status.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_heptarchia.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-ENO-0006.json core/build-assets/heptarchia.json magus/src/main/assets/heptarchia.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_goetic_quinances.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-AST-0014.json magus/src/main/assets/goetic_quinances.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/check_dignities.py core/src/main/kotlin/net/magnum/core/Dignities.kt core/build-assets/core.sqlite /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PLM-0006.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_telesmatic.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-SOL-0060.json core/build-assets/core.sqlite core/build-assets/telesmatic.json magus/src/main/assets/telesmatic.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_baalshem_psalms.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-KAB-0009.json core/build-assets/baalshem_psalm_uses.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_cube.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-CHA-0012.json core/build-assets/cube_of_space.json magus/src/main/assets/cube_of_space.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_hekate.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_luck.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_variants.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_figures.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_magus_day.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_meaning.py >> $LOG/gen_dossier.log 2>&1 || exit 1
P144="/home/claude/lib/uploads/Moone - The 144 of the Left and Right Hand of God (2021).pdf"; [ -f "$P144" ] && { python3 -I tools/gen_the144.py "$P144" core/build-assets >> $LOG/gen_dossier.log 2>&1 || exit 1; }
python3 -I tools/gen_program_days.py magus/src/main/assets/practice.html core/build-assets/program_days.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_suite_assets.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_lib_manifests.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_rite_rules.py /home/claude/archive/mining/records/agent core/build-assets/rite_rules.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_angelic_words.py /home/claude/archive/mining/records/agent core/build-assets/angelic_words.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_mansion_dhikr.py /home/claude/archive/mining/records/agent core/build-assets/mansion_dhikr.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_brand_rites.py /home/claude/archive/mining/records/agent /home/claude/archive/mining/MINING_QUEUE.json /home/claude/lib core/build-assets >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_shadow.py /home/claude/archive/mining/records/agent core/build-assets/shadow_work.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_makes.py /home/claude/archive/mining/records/agent /home/claude/archive/mining/MINING_QUEUE.json /home/claude/lib core/build-assets/makes.json /home/claude/ship/pack_figures >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_day_tables.py /home/claude/archive/mining/records/agent core/build-assets/day_tables.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/flow/gen_oracle.py core/build-assets/core.sqlite core/build-assets/oracle.json /home/claude/ship >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I -c "import gzip,shutil;shutil.copyfileobj(open('core/build-assets/core.sqlite','rb'),gzip.open('core/build-assets/core.sqlite.gzdb','wb',9))" || exit 1
python3 -I tools/gen_abramelin.py magus/src/main/assets/abramelin.json > $LOG/gen_abramelin.log 2>&1
python3 -I tools/gen_cicero.py magus/src/main/assets/cicero.json >> $LOG/gen_abramelin.log 2>&1
python3 -I tools/gen_bardon.py magus/src/main/assets/bardon.json >> $LOG/gen_abramelin.log 2>&1
python3 -I tools/gen_ninedoors.py magus/src/main/assets/ninedoors.json >> $LOG/gen_abramelin.log 2>&1
python3 -I tools/gen_magus_shem.py magus/src/main/assets/shem.json >> $LOG/gen_abramelin.log 2>&1
python3 -I tools/gen_behenian.py core/data/behenian.json >> $LOG/gen_abramelin.log 2>&1 && cp core/data/behenian.json core/build-assets/behenian.json && cp core/data/behenian.json magus/src/main/assets/behenian.json
python3 -I tools/extract_pentacles.py "/home/claude/lib/Books_3/Books 3/Greater Keys Of Solomon II.pdf" core/build-assets/pentacles >> $LOG/gen_abramelin.log 2>&1
gradle clean > $LOG/clean.log 2>&1
# Since 1 Dec 2026 the unit tests include Robolectric smoke tests that really start every screen of all three apps (about 3 extra minutes).
# 21 Dec 2026: the gradle daemon (3g), the Kotlin daemon (1.5g) and the test JVM (3g) together overran the 8 GB machine,
# so tests timed out or were killed. Now: compile first, stop every daemon, then test one module at a time with a small
# gradle daemon, retrying only the module that failed (up to 3 tries).
if [ -z "$SKIP_TESTS" ]; then   # SKIP_TESTS=1: ship on compile + release build + static check; run the tests afterwards (owner, 21 Dec 2026)
gradle :core:compileDebugUnitTestKotlin :magus:compileDebugUnitTestKotlin :astra:compileDebugUnitTestKotlin :arcana:compileDebugUnitTestKotlin :suite:compileDebugUnitTestKotlin > $LOG/build_three.log 2>&1 || { tail -30 $LOG/build_three.log; exit 1; }
for m in core magus astra arcana suite; do
  ok=0
  for try in 1 2 3; do
    gradle --stop > /dev/null 2>&1; pkill -f KotlinCompileDaemon 2>/dev/null || true; sleep 2
    if gradle -Dorg.gradle.jvmargs=-Xmx1536m -Pkotlin.compiler.execution.strategy=in-process :$m:testDebugUnitTest > $LOG/test_$m.log 2>&1; then ok=1; break; fi
    echo "test $m try $try failed"; grep "FAILED" $LOG/test_$m.log | head -5
  done
  cat $LOG/test_$m.log >> $LOG/build_three.log
  [ $ok = 1 ] || { tail -30 $LOG/test_$m.log; exit 1; }
done
fi
# Since 0.32.0 (owner ruling 7 Dec 2026: "drop the three separate apps and ship only the suite") only the Suite is assembled.
# The three app modules stay in the project because their Robolectric smoke tests start every screen the Suite hosts.
python3 -I tools/asset_ledger.py /home/claude/ship > $LOG/asset_ledger.log 2>&1 || { echo "ASSET LEDGER: SOMETHING WAS LOST"; cat $LOG/asset_ledger.log; exit 1; }; cat $LOG/asset_ledger.log
python3 -I tools/gen_pack_registry.py /home/claude/ship core/build-assets/packs_known.json > $LOG/pack_registry.log 2>&1 || { cat $LOG/pack_registry.log; exit 1; }
gradle --stop > /dev/null 2>&1; gradle :suite:assembleRelease > $LOG/build_suite.log 2>&1 || { tail -30 $LOG/build_suite.log; exit 1; }
ver() { grep -o 'versionName = "[^"]*"' $1/build.gradle.kts | cut -d'"' -f2; }   # APK names follow the gradle versionName
mkdir -p $SHIP/apk/previous; rm -f $SHIP/apk/previous/*.apk; for f in $SHIP/apk/*.apk; do [ -e "$f" ] || continue; mv "$f" $SHIP/apk/previous/; done
# Since 1.2.0 the shipped APKs are release builds (R8-shrunk, same signing key); debug builds stay in build/ as a fallback.
cp suite/build/outputs/apk/release/suite-release.apk $SHIP/apk/Hyparxis-$(ver suite).apk
# Since 0.23 (7 Dec 2026): the Tarot VerifyError of 0.21/0.22 came from R8 and is invisible to unit tests. Check every release APK's code.
for a in $SHIP/apk/Hyparxis-$(ver suite).apk; do
  python3 -I tools/scan_dex_verify.py "$a" > $LOG/dex_verify.log 2>&1 || { echo "DEX VERIFY FAILED: $a"; cat $LOG/dex_verify.log; exit 1; }
  python3 -I tools/check_16kb.py "$a" > $LOG/native_16kb.log 2>&1 || { echo "16 KB ALIGNMENT FAILED: $a"; cat $LOG/native_16kb.log; exit 1; }; done
cp core/build/daily/*.ics core/build/daily/*.pdf core/build/daily/daily_snapshot_2026*.json $SHIP/daily/
python3 -I tools/verify_outputs.py core/build/daily /home/claude/eco/Claude_Fable52_20_Credit_Ecosystem/contracts/daily_snapshot.schema.json > $LOG/verify_outputs.log 2>&1 || { cat $LOG/verify_outputs.log; exit 1; }
python3 -I tools/release_manifest.py > $LOG/release_manifest.log 2>&1 || { cat $LOG/release_manifest.log; exit 1; }
cat $LOG/release_manifest.log
