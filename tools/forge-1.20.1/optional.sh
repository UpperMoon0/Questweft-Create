#!/usr/bin/env bash
# Reproduce the Forge development namespace for the two optional-mod GameTests.
set -euo pipefail
: "${INPUT:?Original add-on directory}" "${FART:?ForgeAutoRenamingTool 1.0.2-all}" "${SRG:?Forge SRG JAR}" "${CREATE:?Create slim JAR}"
build=forge-1.20.1/build
wd=$build/run-gameTestServer
mkdir -p "$wd/mods"
map=$(mktemp "$build/optional-XXXXXX.srg")
cp "$build/createSrgToMcp/output.srg" "$map"
# FART follows class inheritance, but a Mixin shadow lives in a separate
# class. Apply the exact ServerPlayerGameMode names to its two field shadows.
source=net/minecraft/server/level/ServerPlayerGameMode
shadow=net/steampn/createhorsepower/mixin/GinBreakPacketMixin
printf '\nCL: %s %s\n' "$shadow" "$shadow" >> "$map"
for field in f_9244_ f_9245_; do
    grep "^FD: $source/$field " "$build/createSrgToMcp/output.srg" | sed "s|$source/|$shadow/|g" >> "$map"
done
for mod in "$INPUT"/create-tiers-forge-1.20.1-0.4.0.jar "$INPUT"/createhorsepower-forge-1.20.1-1.3.2.jar; do
    target="$wd/mods/${mod##*/}"
    if test -e "$target"; then echo "Use an empty disposable mods directory" >&2; exit 1; fi
    java -Xmx512M -jar "$FART" --input "$mod" --output "$target" \
        --map "$map" --threads 2 --lib "$SRG" --lib "$CREATE"
done
