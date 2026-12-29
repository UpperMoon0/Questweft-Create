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
mkdir "$out/port"
cp -r "$base"/forge-1.16.5/{build.gradle,settings.gradle,src} "$out/port/"
cp "$here/"*.java "$out/port/src/main/java/dev/nstut/questweft/"
bash "$base/gradlew" -p "$out/port" --max-workers=2 "$@" reobfJar
mkdir "$out/server"
cp -r "$server"/{forge-1.16.5-36.2.42.jar,minecraft_server.1.16.5.jar,eula.txt,libraries} "$out/server/"
cd "$out/server"
mkdir mods
cp "$server"/mods/{architectury*,ftb-*,item-filters*,Create.jar,flywheel*} mods/
cp "$out"/port/build/libs/questweft-create-forge-1.16.5-0.0.1.jar "$core" mods/
sha256sum mods/*.jar >../mods.sha256
cat >server.properties <<'PROPERTIES'
server-ip=127.0.0.1
server-port=25718
online-mode=false
view-distance=3
level-type=flat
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
timeout 240s "$JAVA8/bin/java" -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -Xmx2g -jar forge-1.16.5-36.2.42.jar nogui >../run.log 2>&1
grep 'Q16_' ../run.log
grep -q 'Q16_PASS' ../run.log
