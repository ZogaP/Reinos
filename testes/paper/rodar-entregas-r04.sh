#!/usr/bin/env bash
set -euo pipefail

paper=$(realpath "$1")
reinos=$(realpath "$2")
destino=$(realpath -m "$3")
fontes=$(cd "$(dirname "$0")" && pwd)
jdk="${JAVA_HOME:?Defina JAVA_HOME apontando para o Java 25}"
[ ! -e "$destino" ] || { echo "Escolha uma pasta nova para o Paper descartável."; exit 2; }
mkdir -p "$destino"/{classes,plugins/{Reinos,bStats}}
cd "$destino"
if [ -n "${PAPER_TEST_RUNTIME:-}" ]; then
  runtime=$(realpath "$PAPER_TEST_RUNTIME")
  ln -s "$runtime/cache" cache
  ln -s "$runtime/libraries" libraries
  cp -a "$runtime/versions" versions
fi
"$jdk/bin/java" -Dpaperclip.patchonly=true -jar "$paper" > preparo.log 2>&1
api=$(find -H libraries versions -name '*.jar' -printf '%p:')
"$jdk/bin/javac" --release 21 -cp "$api$reinos" -d classes "$fontes/EntregasR04Homologacao.java"
cp "$fontes/entregas-r04-plugin.yml" classes/plugin.yml
"$jdk/bin/jar" cf plugins/Sonda.jar -C classes .
cp "$reinos" plugins/Reinos.jar
unzip -p "$reinos" config.yml > plugins/Reinos/config.yml
sed -i '/^npc:/,/^[^ #]/s/^  gerar-automatico: true/  gerar-automatico: false/;
  /^discord:/,/^[^ #]/s/^  ativo: true/  ativo: false/;
  /^discord:/,/^[^ #]/s/^  webhook:.*/  webhook: ""/;
  /^pack:/,/^[^ #]/s/^    ativo: true/    ativo: false/' plugins/Reinos/config.yml
printf '%s\n' 'world-settings:' '  default:' '    entity-activation-range:' '      villagers: 0' > spigot.yml
printf 'enabled: false\n' > plugins/bStats/config.yml
printf 'eula=true\n' > eula.txt
printf '%s\n' server-ip=127.0.0.1 server-port="${PAPER_TEST_PORT:-25638}" online-mode=false \
  pause-when-empty-seconds=-1 view-distance=4 simulation-distance=4 level-name=cenario level-type=minecraft:flat > server.properties
for partida in 1 2 3; do
  timeout 205 "$jdk/bin/java" -Xms256m -Xmx1200m -Dterminal.jline=false -Dterminal.ansi=false \
    -jar "$paper" --nogui < /dev/null > "partida-$partida.log" 2>&1
  if grep -A12 'ENTREGAS_R04 FAIL' "partida-$partida.log"; then exit 1; fi
  case "$partida" in
    1) marco=CHECKPOINT ;;
    2) marco=PASS ;;
    3) marco=PERSISTENCIA ;;
  esac
  grep "ENTREGAS_R04 $marco" "partida-$partida.log"
done
