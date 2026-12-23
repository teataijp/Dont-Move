#!/bin/bash
# Overlapping surfaces on one map. Usage: MAP=n tools/preview/flicker.sh [x0,z0,x1,z1]   Needs a zero result. Moving pieces only count when they overlap at several moments.
cd "$(dirname "$0")/../.."; O=out/preview; mkdir -p $O; [ $O/flicker -nt tools/preview/flicker.c ] || gcc -O2 -march=native -o $O/flicker tools/preview/flicker.c -lm || exit 1
for c in 157 1033 3391; do TAGS=1 CLOCK=$c SKIP=1 NOSHOT=1 tools/preview/deck.sh > $O/flicker.log 2>&1 || { tail -5 $O/flicker.log; exit 1; }; $O/flicker $O > $O/flicker.$c; done
python3 tools/preview/flicker.py $O "$@"
