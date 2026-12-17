#!/usr/bin/env python3
"""Run actual geometry tests without a Paper server or packaging a plugin JAR."""
import argparse
import hashlib
from pathlib import Path
import subprocess
import urllib.request

parser = argparse.ArgumentParser()
parser.add_argument('--java', default='java')
parser.add_argument('--javac', default='javac')
opts = parser.parse_args()
root = Path(__file__).resolve().parent
runner = root / 'tools/junit-platform-console-standalone-1.11.3.jar'
url = 'https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.3/' + runner.name
# Always verify the runner against Maven Central's published checksum, including cached copies.
expected = urllib.request.urlopen(url + '.sha512', timeout=30).read().decode().split()[0]
runner.parent.mkdir(parents=True, exist_ok=True)
if not runner.exists() or hashlib.sha512(runner.read_bytes()).hexdigest() != expected:
    with urllib.request.urlopen(url, timeout=60) as response:
        payload = response.read()
    if hashlib.sha512(payload).hexdigest() != expected:
        raise SystemExit('JUnit runner checksum mismatch')
    runner.write_bytes(payload)
classes = root / 'target/test-plantas'
classes.mkdir(parents=True, exist_ok=True)
sources = ['modelo/Raca.java', 'regras/Regras.java', 'servico/VariacaoBase.java',
           'servico/AmbienteBase.java', 'servico/PaletaAldeia.java', 'servico/PlantaAldeia.java', 'servico/PlantaRacial.java', 'servico/PlantaReferencias.java', 'servico/PlantaComposta.java', 'servico/PlantaHumana.java']
subprocess.run([opts.javac, '--release', '21', '-encoding', 'UTF-8', '-cp', str(runner), '-d', str(classes),
                *(str(root / 'src/main/java/br/reinos' / name) for name in sources),
                str(root / 'src/test/java/br/reinos/servico/PlantaAldeiaTest.java'),
                str(root / 'src/test/java/br/reinos/servico/PlantaReferenciasTest.java'),
                str(root / 'src/test/java/br/reinos/servico/PlantaCompostaTest.java'),
                str(root / 'src/test/java/br/reinos/servico/PlantaHumanaTest.java')], check=True)
subprocess.run([opts.java, '-Xmx1g', '-jar', str(runner), 'execute', '--class-path', str(classes),
                '--select-class', 'br.reinos.servico.PlantaAldeiaTest', '--select-class', 'br.reinos.servico.PlantaReferenciasTest', '--select-class', 'br.reinos.servico.PlantaCompostaTest', '--select-class', 'br.reinos.servico.PlantaHumanaTest', '--fail-if-no-tests'], check=True)
