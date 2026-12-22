#!/bin/bash
# Applies mixin configs offline, client ones included. Usage: tools/client/mixincheck/run.sh dontmove.client.mixins.json [...]   After tools/build.sh.
here="$(cd "$(dirname "$0")" && pwd)"; source "$here/../../env.sh"; b="$ROOT/out/mixincheck"; rm -rf "$b"; mkdir -p "$b/META-INF/services"
echo 'MixinCheck$Boot' > "$b/META-INF/services/org.spongepowered.asm.service.IMixinServiceBootstrap"; echo 'MixinCheck$Service' > "$b/META-INF/services/org.spongepowered.asm.service.IMixinService"; echo 'MixinCheck$Props' > "$b/META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService"
CP="$ROOT/out/classes:$ROOT/src/main/resources:$(cat $MC/compile.cp):$(ls $MC/mods/*.jar | tr '\n' ':')"
javac -nowarn -proc:none -d "$b" -cp "$CP" "$here/MixinCheck.java" 2>&1 | grep -v '^Note'
java -cp "$b:$CP" MixinCheck "$@"
