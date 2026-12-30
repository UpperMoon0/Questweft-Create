#!/usr/bin/env bash
# Only an offline, disposable copy of an installed, EULA-accepted Forge server.
set -euo pipefail
here=$(realpath "$(dirname "$0")")
base=$(realpath "$here/../../..")
server=$(realpath "${1:?clean Forge 36.2.42 server directory with matched dependencies}")
out=$(realpath -m "${2:?new empty output directory}")
core=$(realpath "${3:?Questweft core jar}")
shift 3
test "$(cat "$server/eula.txt" |grep -c '^eula=true')" = 1
test ! -e "$server/world"
mkdir "$out"
mkdir "$out/forge-1.16.5"
if [[ -f "$base/gradle/core.gradle" ]]; then
    mkdir "$out/gradle"
    cp "$base"/gradle/*.gradle "$out/gradle/"
fi
cp "$base/LICENSE" "$out/"
cp -r "$base"/forge-1.16.5/{build.gradle,settings.gradle,src} "$out/forge-1.16.5/"
cp "$here/"*.java "$out/forge-1.16.5/src/main/java/dev/nstut/questweft/"
recipes="$out/forge-1.16.5/src/main/resources/data/questweft_create/recipes"
mkdir -p "$recipes"
for pair in milling:paper cutting:brick crushing:clay_ball; do
    cat >"$recipes/test_${pair%:*}.json" <<JSON
{
  "type": "create:${pair%:*}",
  "ingredients": [{"item": "minecraft:${pair#*:}"}],
  "results": [{"item": "minecraft:gold_ingot"}, {"item": "minecraft:iron_ingot", "count": 2}],
  "processingTime": 100
}
JSON
done
bash "$base/gradlew" -p "$out/forge-1.16.5" --max-workers=2 "$@" reobfJar
mkdir "$out/server"
cp -r "$server"/{forge-1.16.5-36.2.42.jar,minecraft_server.1.16.5.jar,eula.txt,libraries} "$out/server/"
cd "$out/server"
mkdir mods
cp "$server"/mods/{architectury*,ftb-*,item-filters*,Create.jar,flywheel*} mods/
cp "$out"/forge-1.16.5/build/libs/questweft-create-forge-1.16.5-0.0.1.jar "$core" mods/
sha256sum mods/*.jar >../mods.sha256
cat >server.properties <<'PROPERTIES'
server-ip=127.0.0.1
server-port=0
online-mode=false
view-distance=3
level-type=flat
generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],"structures":{"structures":{}}}
generate-structures=false
level-seed=1048576
spawn-protection=0
spawn-monsters=false
enable-rcon=false
enable-query=false
PROPERTIES
mkdir -p config/ftbquests/quests/chapters
echo "{ version: 13 }" >config/ftbquests/quests/data.snbt
cp "$base"/docs/evidence/1.16.5/chapters/*.snbt config/ftbquests/quests/chapters/
touch disposable-only
timeout 240s "$JAVA8/bin/java" -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -Xmx960m "-Dq16.factory=${Q16_FACTORY:-false}" "-Dq16.assembly=${Q16_ASSEMBLY:-false}" "-Dq16.basins=${Q16_BASINS:-false}" "-Dq16.stale=${Q16_BASINS:-false}" "-Dq16.recycle=${Q16_RECYCLE:-false}" "-Dq16.started=${Q16_STARTED:-false}" -jar forge-1.16.5-36.2.42.jar nogui >../run.log 2>&1
grep 'Q16_' ../run.log
grep -q 'Q16_PASS' ../run.log
