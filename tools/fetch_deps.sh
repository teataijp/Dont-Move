#!/bin/bash
# Fills libs/ with the exact third-party jars listed in tools/deps.lock. Nothing here is ever committed to a source branch.
# Modrinth files are looked up by content hash, so a different build can never slip in. Stalker (the repo owner's own mod)
# comes from the orphan branch ci-deps of this repository. Set MODS_DIR to copy from a local folder instead.
set -euo pipefail; cd "$(dirname "$0")/.."; mkdir -p libs
UA="dontmove-build/1.0"
while read -r name sha256 sha512 src; do
  [[ -z "$name" || "$name" == \#* ]] && continue
  if [ -f "libs/$name" ] && echo "$sha256  libs/$name" | sha256sum -c --quiet 2>/dev/null; then echo "cached  $name"; continue; fi
  if [ -n "${MODS_DIR:-}" ]; then cp "$MODS_DIR/$name" "libs/$name.part"
  elif [ "$src" = branch ]; then
    git fetch -q --depth=1 origin ci-deps
    git show "FETCH_HEAD:$name" > "libs/$name.part"
  else
    url=$(curl -fsS --retry 4 -A "$UA" "https://api.modrinth.com/v2/version_file/$sha512?algorithm=sha512" \
      | python3 -I -c 'import json,sys; want=sys.argv[1]; print(next(f["url"] for f in json.load(sys.stdin)["files"] if f["hashes"]["sha512"]==want))' "$sha512") \
      || { echo "NOT ON MODRINTH: $name"; rm -f "libs/$name.part"; MISSING=1; continue; }
    curl -fsSL --retry 4 -A "$UA" -o "libs/$name.part" "$url"
  fi
  echo "$sha256  libs/$name.part" | sha256sum -c --quiet
  mv "libs/$name.part" "libs/$name"; echo "fetched $name ($src)"
done < tools/deps.lock
# The two creator-supplied jars must also match the design package's own list.
while read -r sum path; do
  case "$path" in *ragdollified*) f=libs/ragdollified-neoforge-1.21.1-1.2.2.jar;; *stalker*) f=libs/stalker-neoforge-1.21.1-1.0.0.jar;; *) continue;; esac
  [ -f "$f" ] && echo "$sum  $f" | sha256sum -c --quiet && echo "matches Build-inputs.txt: $f"
done < docs/design/Build-inputs.txt
[ -z "${MISSING:-}" ]
