#!/usr/bin/env bash
set -euo pipefail

if [[ $# != 3 ]]; then
  echo "Uso: $0 <runtime Paper 26.3 já inicializado> <JAR Reinos> <diretório novo para o teste>" >&2
  exit 2
fi
raiz=$(cd "$(dirname "$0")/../.." && pwd)
runtime=$(realpath "$1")
jar_reinos=$(realpath "$2")
destino=$(realpath -m "$3")
java_exe=${JAVA_HOME:+$JAVA_HOME/bin/}java
javac_exe=${JAVA_HOME:+$JAVA_HOME/bin/}javac
jar_exe=${JAVA_HOME:+$JAVA_HOME/bin/}jar
mkdir "$destino"
mkdir -p "$destino"/{classes,plugins/{Reinos,bStats}}
ln -s "$runtime/cache" "$destino/cache"
ln -s "$runtime/libraries" "$destino/libraries"
cp -a "$runtime/versions" "$destino/versions"
cp "$jar_reinos" "$destino/plugins/Reinos.jar"
classpath=$(find -L "$runtime/libraries" "$runtime/versions" -name '*.jar' -printf ':%p')
"$javac_exe" --release 21 -cp "$jar_reinos$classpath" -d "$destino/classes" "$raiz/testes/paper/TridenteRacialHomologacao.java"
cp "$raiz/testes/paper/tridente-racial.yml" "$destino/classes/plugin.yml"
"$jar_exe" cf "$destino/plugins/Sonda.jar" -C "$destino/classes" .
cp "$raiz/src/main/resources/config.yml" "$destino/plugins/Reinos/config.yml"
sed -i '/^npc:/,/^[^ #]/s/^  gerar-automatico: true/  gerar-automatico: false/;
  /^discord:/,/^[^ #]/s/^  webhook:.*/  webhook: ""/;
  /^pack:/,/^[^ #]/s/^  url:.*/  url: ""/;
  /^pack:/,/^[^ #]/s/^    ativo: true/    ativo: false/' "$destino/plugins/Reinos/config.yml"
printf 'enabled: false\n' > "$destino/plugins/bStats/config.yml"
printf 'eula=true\n' > "$destino/eula.txt"
cat > "$destino/server.properties" <<PROPS
server-ip=127.0.0.1
server-port=${PAPER_TEST_PORT:-25787}
enable-rcon=false
enable-query=false
online-mode=false
pause-when-empty-seconds=-1
view-distance=4
simulation-distance=4
level-name=cenario
level-type=minecraft:flat
level-seed=20261224
PROPS
cd "$destino"
for fase in interacoes reinicio; do
  timeout 120 "$java_exe" -Dterminal.jline=false -Dterminal.ansi=false -Xms256m -Xmx950m -jar "$runtime/paper.jar" --nogui </dev/null > "$fase.log" 2>&1
  rg -A 12 'TRIDENTE_(PASS|FAIL)' "$fase.log"
  if rg -q 'TRIDENTE_FAIL' "$fase.log"; then exit 1; fi
done
rg -q 'TRIDENTE_PASS cinco poderes raciais e recargas' interacoes.log
rg -q 'TRIDENTE_PASS retorno real: reinício limpo' reinicio.log
rg -q 'TRIDENTE_PASS resgate sem duplicação, reunião e troféu' reinicio.log
rg -q 'TRIDENTE_PASS troféu direto de contribuição persistida' reinicio.log
rg -q 'TRIDENTE_PASS obra tritã física com estoque intacto' reinicio.log
rg -q 'TRIDENTE_PASS retorno real: fallback periódico sem Lealdade' reinicio.log
rg -q 'TRIDENTE_PASS retorno real: proteção emergencial do vazio' reinicio.log
