#!/bin/bash
# Fast art loop: textures -> layout (plain JVM, no game) -> ray traced stills. Usage: [MAP=0|1] tools/preview/deck.sh [view ...]   0 is the first Asterion, 1 (default) Asterion II
source "$(dirname "$0")/../env.sh"; cd "$ROOT"; set -e
O=out/preview; mkdir -p $O/classes
[ -n "$SKIP" ] || { python3 tools/assets/station.py; python3 tools/assets/noflicker.py block/station; }
G=$(find $MC/libraries -name 'gson-*.jar' | head -1)
javac -nowarn -proc:none --release 21 -d $O/classes -cp "$G:$(cat $MC/compile.cp)" src/main/java/com/dontmove/core/{Room,Plan,Grand,Nova,Layout}.java src/main/java/com/dontmove/station/deck/*.java src/dev/java/com/dontmove/dev/DeckDump.java
java -cp "$O/classes:src/main/resources:$G" com.dontmove.dev.DeckDump $O ${CLOCK:-157} ${DOC:+docs/anchors.md}
python3 tools/preview/bake.py $O
[ $O/trace -nt tools/preview/trace.c ] || gcc -O3 -march=native -ffast-math -pthread -o $O/trace tools/preview/trace.c -lm
[ -n "$NOSHOT" ] || python3 tools/preview/shots.py $O "$@"
