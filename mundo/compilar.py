#!/usr/bin/env python3
"""Compila o REINOS Mundo (mesma ideia do compilar.py do REINOS): python3 compilar.py --java <java25> --libraries <pasta libraries do Paper>
Rode antes ferramentas/gerar.py se mudou o catálogo."""
import argparse, hashlib, os, re, shutil, subprocess, urllib.request, zipfile
from pathlib import Path
root = Path(__file__).resolve().parent
a = argparse.ArgumentParser()
a.add_argument('--java', default='java'); a.add_argument('--libraries', required=True, type=Path)
a.add_argument('--ecj', type=Path, default=root.parent/'tools/ecj-3.43.0.jar')
o = a.parse_args()
if not o.ecj.exists():
    o.ecj.parent.mkdir(parents=True, exist_ok=True)
    urllib.request.urlretrieve('https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.43.0/ecj-3.43.0.jar', o.ecj)
classes = root/'target/classes'
shutil.rmtree(classes, ignore_errors=True); classes.mkdir(parents=True)
cp = os.pathsep.join(str(p) for p in sorted(o.libraries.rglob('*.jar')))
src = sorted((root/'src/main/java').rglob('*.java'))
if subprocess.run([o.java, '-jar', str(o.ecj), '-21', '-encoding', 'UTF-8', '-proc:none', '-warn:none', '-cp', cp, '-d', str(classes), *map(str, src)]).returncode: raise SystemExit('compilação falhou')
versao = re.search(r'<artifactId>reinos-mundo</artifactId>\s*<version>([^<]+)</version>', (root/'pom.xml').read_text()).group(1)
jar = root/f'target/ReinosMundo-{versao}.jar'
with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
    for base in (classes, root/'src/main/resources'):
        for p in sorted(base.rglob('*')):
            if not p.is_file(): continue
            n = p.relative_to(base).as_posix()
            if n == 'paper-plugin.yml': z.writestr(n, p.read_text(encoding='utf-8').replace('${project.version}', versao))
            else: z.write(p, n)
print(jar); print('SHA-256', hashlib.sha256(jar.read_bytes()).hexdigest())
