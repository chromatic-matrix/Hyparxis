#!/bin/bash
# Reproducible build of the three apps from source, with tests, logs, hashes and a release manifest.
# Usage: ./build_three.sh [--rebuild-core]   (rebuild-core regenerates core.sqlite from the archive first)
set -e
SHIP=/home/claude/ship; OUT=/mnt/user-data/outputs; LOG=$SHIP/logs; mkdir -p $LOG $SHIP/apk $SHIP/daily
cd /home/claude/magnum

set -- --rebuild-core
  cp /home/claude/core/build/core.sqlite core/build-assets/core.sqlite
[ -d /home/claude/archive/owner_media/images_2026-11-30 ] && { python3 -I tools/import_owner_images.py /home/claude/archive/owner_media/images_2026-11-30 core/build-assets/owner_images > $LOG/owner_images.log 2>&1 || exit 1; }  # else keep the restored core/build-assets/owner_images
python3 -I tools/gen_egyptian_calendar.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PGM-0011.json core/build-assets magus/src/main/assets >> $LOG/owner_images.log 2>&1 || exit 1
python3 -I tools/gen_workbench.py /home/claude/archive/mining/records/agent core/build-assets magus/src/main/assets >> $LOG/owner_images.log 2>&1 || exit 1
[ -f core/data/extended_interp.json ] && cp core/data/extended_interp.json core/build-assets/extended_interp.json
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
python3 -I tools/gen_makes.py /home/claude/archive/mining/records/agent /home/claude/archive/mining/MINING_QUEUE.json /home/claude/lib core/build-assets/makes.json /home/claude/ship/pack_figures >> $LOG/gen_dossier.log 2>&1 || exit 1 ; python3 -I tools/add_objects.py /home/claude/archive/mining/records/agent core/build-assets/makes.json /home/claude/ship/exact
python3 -I tools/gen_powers.py /home/claude/archive/mining/records/agent core/build-assets/makes.json core/build-assets/powers.json /home/claude/archive/mining/MINING_QUEUE.json /home/claude/lib /home/claude/ship/pack_figures >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_day_tables.py /home/claude/archive/mining/records/agent core/build-assets/day_tables.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_myths.py /home/claude/archive/mining/records/agent core/build-assets/myths.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/stars/gen_brady_stars.py /home/claude/archive/mining/records/agent/ARCHIVE-BOOK-M24AST-240.json core/build-assets/brady_stars.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_folk.py /home/claude/archive/mining/records/agent core/build-assets/folk.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_provenance.py /home/claude/archive/mining/records/agent core/build-assets/provenance.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_nakshatra.py /home/claude/archive/mining/records/agent core/build-assets/nakshatra.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_sunstone.py /home/claude/archive/mining/records/agent core/build-assets/sunstone.json core/build-assets/vedic_day.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_days.py /home/claude/archive/mining/records/agent core/build-assets/vedic_acts.json core/build-assets/bard_poems.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_letters.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_stones.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_scarabs.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_who.py >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/deck/build_desk.py /home/claude/treasury/deck /home/claude/archive/mining/records/agent /home/claude/ship/pack_oracle_deck/data/flowdeck.cards.json core/build-assets >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/gen_names72.py /home/claude/archive/mining core/build-assets/names72_variants.json >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I tools/flow/gen_oracle.py core/build-assets/core.sqlite core/build-assets/oracle.json /home/claude/ship >> $LOG/gen_dossier.log 2>&1 || exit 1
python3 -I -c "import gzip,shutil;shutil.copyfileobj(open('core/build-assets/core.sqlite','rb'),gzip.open('core/build-assets/core.sqlite.gzdb','wb',9))" || exit 1
python3 -I tools/gen_sigil_rite.py; python3 -I tools/gen_art_about.py /home/claude/archive/media/painted; echo CHAIN DONE
