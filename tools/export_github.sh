#!/bin/sh
# Makes the clean snapshot that goes to the private GitHub repository: the current tree without the documents that list the owner's
# Drive or quote old defaults, as one commit on the local branch "github-export" (each new snapshot follows the last one).
# The working history is not rewritten. Usage: tools/export_github.sh "Hyparxis 0.78"
set -e
LEAVE_OUT="proj/DRIVE_AUDIT_FULL_2026-12-14.md proj/DRIVE_INVENTORY_2026-12-14.md proj/13_archive_file_index.csv"
export GIT_INDEX_FILE=$(mktemp); git read-tree HEAD; git rm -q --cached --ignore-unmatch $LEAVE_OUT; T=$(git write-tree); rm -f "$GIT_INDEX_FILE"; unset GIT_INDEX_FILE
P=$(git rev-parse -q --verify refs/heads/github-export || true)
C=$(git -c user.name=Claude -c user.email=noreply@anthropic.com commit-tree $T ${P:+-p $P} -m "$1: clean source snapshot (full history is kept in the owner's Drive checkpoints)")
# refuse to hand over a snapshot that still carries a personal value
# the values to look for are themselves private, so they are read from a file outside Git (one pattern to a line)
[ -f private/scan_patterns.txt ] || { echo "STOP: private/scan_patterns.txt is missing, so the snapshot cannot be checked."; exit 1; }
while IFS= read -r pat; do [ -z "$pat" ] && continue; if git grep -I -q -i -e "$pat" $C; then echo "STOP: a personal value is still in the snapshot, in:"; git grep -I -l -i -e "$pat" $C | head -5; exit 1; fi; done < private/scan_patterns.txt
git branch -f github-export $C; echo "github-export -> $C"
