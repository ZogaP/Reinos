#!/usr/bin/env bash
# Atualiza e desfaz, com os dois plugins. Uso: rodar-atualizacao.sh PAPER.jar PASTA_ANTIGA PASTA_NOVA DESTINO
# Cada pasta tem Reinos-*.jar e ReinosMundo-*.jar.
set -euo pipefail
paper=$(realpath "$1"); antigo=$(realpath "$2"); novo=$(realpath "$3"); destino=$(realpath -m "$4")
fontes=$(cd "$(dirname "$0")" && pwd)
[ ! -e "$destino" ] || { echo "Escolha uma pasta que ainda não existe."; exit 2; }
mkdir -p "$destino"/{classes,plugins/{Reinos,ReinosMundo,bStats}}; cd "$destino"
java -Dpaperclip.patchonly=true -jar "$paper" > preparo.log 2>&1
api=$(find libraries versions -name '*.jar' -printf "$destino/%p:")
javac --release 21 -cp "$api$(ls "$antigo"/Reinos-*.jar)" -d classes "$fontes/AtualizacaoHomologacao.java"
cp "$fontes/atualizacao-plugin.yml" classes/plugin.yml
jar cf plugins/Sonda.jar -C classes .
# Configuração do JAR antigo, como no servidor: o novo precisa aceitar um config.yml sem as chaves recentes.
unzip -p "$antigo"/Reinos-*.jar config.yml > plugins/Reinos/config.yml
unzip -p "$antigo"/ReinosMundo-*.jar config.yml > plugins/ReinosMundo/config.yml
sed -i '/^npc:/,/^[^ #]/s/^  gerar-automatico: true/  gerar-automatico: false/;
  /^discord:/,/^[^ #]/s/^  ativo: true/  ativo: false/;
  /^discord:/,/^[^ #]/s/^  webhook:.*/  webhook: ""/;
  /^pack:/,/^[^ #]/s/^    ativo: true/    ativo: false/' plugins/Reinos/config.yml
printf 'atual: CACADA\ninicioMs: %s000\npontos:\n  teste-atualizacao: 3\n' "$(date +%s)" > plugins/Reinos/contratos.yml
printf 'enabled: false\n' > plugins/bStats/config.yml; printf 'eula=true\n' > eula.txt
printf '%s\n' server-ip=127.0.0.1 server-port=25641 online-mode=false pause-when-empty-seconds=-1 view-distance=4 simulation-distance=4 \
  level-name=cenario level-type=minecraft:flat level-seed=20261224 > server.properties
for fase in antigo novo reinicio volta; do
  origem="$novo"; case "$fase" in antigo|volta) origem="$antigo" ;; esac
  cp "$origem"/Reinos-*.jar plugins/Reinos.jar; cp "$origem"/ReinosMundo-*.jar plugins/ReinosMundo.jar
  codigo=0
  timeout 240 java -Xms512m -Xmx2g -Dterminal.jline=false -Dterminal.ansi=false -Dsonda.fase="$fase" -jar "$paper" --nogui < /dev/null > "$fase.log" 2>&1 || codigo=$?
  grep -E "ATUALIZACAO (PASS|FAIL)" "$fase.log" || true
  if [ "$codigo" != 0 ] || ! grep -q "ATUALIZACAO PASS $fase" "$fase.log"; then tail -90 "$fase.log"; exit 1; fi
  if grep -E -A12 '\[(Reinos|ReinosMundo)\].*(Exception|SEVERE)|Error occurred while enabling|Could not (pass event|load)' "$fase.log"; then exit 1; fi
  echo "contratos em $fase: $(grep '^atual' plugins/Reinos/contratos.yml)"
done
grep -q '^atual: COLHEITA' plugins/Reinos/contratos.yml || { echo "a Caçada voltou"; exit 1; }
echo "atualização e volta: 4 partidas aprovadas"
