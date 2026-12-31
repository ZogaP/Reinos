#!/usr/bin/env bash
# Reúne os arquivos de uma versão já compilada, com hashes e notas. Uso: montar_release.sh PASTA_NOVA REPOSITORIO COMMIT
set -euo pipefail
destino="$1"; repo="$2"; commit="$3"
cd "$(dirname "$0")/.."
mkdir "$destino"
cp target/Reinos-*.jar mundo/target/ReinosMundo-*.jar src/main/resources/REINOS-pack.zip mundo/src/main/resources/mundo-pack.zip "$destino/"
# O pack dentro de cada JAR precisa ser o mesmo que o servidor entrega por URL. Se não for, ninguém entra.
unzip -p "$destino"/Reinos-*.jar REINOS-pack.zip | cmp - "$destino/REINOS-pack.zip"
unzip -p "$destino"/ReinosMundo-*.jar mundo-pack.zip | cmp - "$destino/mundo-pack.zip"
(cd "$destino" && sha256sum Reinos-*.jar ReinosMundo-*.jar REINOS-pack.zip mundo-pack.zip > SHA256SUMS.txt)
base="https://raw.githubusercontent.com/$repo/$commit"
cat > "$destino/NOTAS.md" <<NOTAS
Commit \`$commit\`. Mudanças em [CHANGELOG.md](https://github.com/$repo/blob/$commit/CHANGELOG.md). Procedimento em [INSTALACAO_R05_A06.md](https://github.com/$repo/blob/$commit/docs/INSTALACAO_R05_A06.md).

Publicar esta versão não instala nada no servidor. A instalação depende de autorização de Felipe.

\`plugins/Reinos/config.yml\`, em \`pack\`:

\`\`\`yaml
  url: $base/src/main/resources/REINOS-pack.zip
  sha1: $(sha1sum "$destino/REINOS-pack.zip" | cut -d' ' -f1)
\`\`\`

\`plugins/ReinosMundo/config.yml\`, em \`pack\`:

\`\`\`yaml
  url: $base/mundo/src/main/resources/mundo-pack.zip
  sha1: $(sha1sum "$destino/mundo-pack.zip" | cut -d' ' -f1)
\`\`\`

SHA-256:

\`\`\`
$(cat "$destino/SHA256SUMS.txt")
\`\`\`
NOTAS
cat "$destino/NOTAS.md"
