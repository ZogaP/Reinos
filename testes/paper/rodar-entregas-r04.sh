#!/usr/bin/env bash
set -euo pipefail

paper=$(realpath "$1")
reinos=$(realpath "$2")
destino=$(realpath -m "$3")
fontes=$(cd "$(dirname "$0")" && pwd)
case "${4:-entregas-r04}" in
  entregas-r04)
    classe=EntregasR04Homologacao manifesto=entregas-r04-plugin.yml prefixo=ENTREGAS_R04
    marcos=(CHECKPOINT PASS PERSISTENCIA) ;;
  abastecimento-r09)
    classe=AbastecimentoR09Homologacao manifesto=abastecimento-r09-plugin.yml prefixo=ABASTECIMENTO_R09
    marcos=(CHECKPOINT PERSISTENCIA) ;;
  *) echo "Cenário de reinício desconhecido."; exit 2 ;;
esac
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
"$jdk/bin/javac" --release 21 -cp "$api$reinos" -d classes "$fontes/$classe.java"
cp "$fontes/$manifesto" classes/plugin.yml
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
for indice in "${!marcos[@]}"; do
  partida=$((indice + 1))
  timeout 205 "$jdk/bin/java" -Xms256m -Xmx1200m -Dterminal.jline=false -Dterminal.ansi=false \
    -jar "$paper" --nogui < /dev/null > "partida-$partida.log" 2>&1
  if grep -A12 "$prefixo FAIL" "partida-$partida.log"; then exit 1; fi
  grep "$prefixo ${marcos[$indice]}" "partida-$partida.log"
done
