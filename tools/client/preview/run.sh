#!/bin/bash
# Offline preview of the real client classes. Usage: tools/client/preview/run.sh outdir [post|sky|resize|ui ...]   Run tools/build.sh first.
here="$(cd "$(dirname "$0")" && pwd)"; source "$here/../../env.sh"; out="$1"; mkdir -p "$out"; b="$ROOT/out/preview"; rm -rf "$b"; mkdir -p "$b/src" "$b/shim" "$b/cls/assets/dontmove/glsl"
python3 -I "$here/../genshim.py" "$b/src"; cp "$here/../scene.fsh" "$b/cls/assets/dontmove/glsl/"
mkdir -p "$b/cls/assets/minecraft/lang"; echo "{}" > "$b/cls/assets/minecraft/lang/en_us.json"
CP="$ROOT/out/classes:$(cat $MC/compile.cp)"
javac -nowarn -proc:none --enable-preview --release 21 -d "$b/shim" $(find "$b/src" -name '*.java') 2>&1 | grep -v '^Note' 
javac -nowarn -proc:none --enable-preview --source 21 -d "$b/cls" -cp "$b/shim:$CP" "$here/Preview.java" 2>&1 | grep -vE '^Note|warning|XXXX' 
cd "$out" && java --enable-preview -Djava.awt.headless=true -Dgl33=true -cp "$b/shim:$b/cls:$ROOT/out/lang:$ROOT/src/main/resources:$CP" Preview "$@"
