#!/bin/sh
# The owner's own Nova Genesis circle (108 in, East at the top) rendered from his vector PDF for the AR floor. Private art: stays out of Git (build-assets is ignored).
SRC="$1"; OUT="$2"; [ -f "$SRC" ] || exit 0
mkdir -p "$OUT" && T=$(mktemp -d) && pdftocairo -png -transp -singlefile -scale-to 2048 "$SRC" "$T/ng" && python3 -I -c "
import sys
from PIL import Image
im=Image.open(sys.argv[1]).convert('RGBA'); im.save(sys.argv[2],'WEBP',quality=92,method=4); print('nova_genesis', im.size)" "$T/ng.png" "$OUT/nova_genesis.webp"; rm -rf "$T"
