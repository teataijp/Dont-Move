#!/bin/bash
# Layout checks on the authored deck, without the game. Run deck.sh first (it compiles).
source "$(dirname "$0")/../env.sh"; cd "$ROOT"; O=out/preview; G=$(find $MC/libraries -name 'gson-*.jar' | head -1)
java -cp "$O/classes:src/main/resources:$G" com.dontmove.dev.DeckDump --audit
