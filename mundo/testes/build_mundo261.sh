#!/bin/sh
# Variante de TESTE do REINOS Mundo para o servidor 26.1.2 dos robôs (datapack no formato 101, api-version 26.1)
set -e
J=/home/claude/reinos-gh/mundo/target/ReinosMundo-0.1.0.jar
rm -rf /tmp/m261 && mkdir -p /tmp/m261 && cd /tmp/m261 && unzip -q $J
rm -rf datapack && cp -r /tmp/mundo261/datapack datapack
sed -i "s/api-version: '26.3'/api-version: '26.1'/" paper-plugin.yml
rm -f /tmp/ReinosMundo-261.jar && zip -qr /tmp/ReinosMundo-261.jar .
echo /tmp/ReinosMundo-261.jar
