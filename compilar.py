#!/usr/bin/env python3
"""Build from recovered, corrected Java sources using the target server's libraries."""
import argparse
import hashlib
from pathlib import Path
import subprocess
import urllib.request
import zipfile

root = Path(__file__).resolve().parent
args = argparse.ArgumentParser()
args.add_argument('--java', default='java', help='Java 25 executable')
args.add_argument('--libraries', required=True, type=Path, help='Paper 26.3 libraries directory')
args.add_argument('--ecj', type=Path, default=root/'tools/ecj-3.43.0.jar')
opts = args.parse_args()
if not opts.ecj.exists():
    opts.ecj.parent.mkdir(parents=True, exist_ok=True)
    urllib.request.urlretrieve('https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.43.0/ecj-3.43.0.jar', opts.ecj)
classes = root/'target/classes'
if classes.exists():
    assert classes.resolve().is_relative_to((root/"target").resolve())
    __import__("shutil").rmtree(classes)
classes.mkdir(parents=True, exist_ok=True)
classpath = __import__('os').pathsep.join(str(p.resolve()) for p in sorted(opts.libraries.rglob('*.jar')))
if not classpath:
    raise SystemExit('No Paper libraries found')
sources = sorted((root/'src/main/java').rglob('*.java'))
subprocess.run([opts.java, '-jar', str(opts.ecj), '-21', '-encoding', 'UTF-8', '-proc:none', '-warn:none', '-cp', classpath, '-d', str(classes), *map(str,sources)], check=True)
import re
versao = re.search(r'<artifactId>reinos</artifactId>\s*<version>([^<]+)</version>', (root/'pom.xml').read_text(encoding='utf-8')).group(1)
jar = root/f'target/Reinos-{versao}.jar'
with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
    for base in [classes, root/'src/main/resources']:
        for p in sorted(base.rglob('*')):
            if p.is_file():
                if p.name == "plugin.yml":
                    z.writestr(p.relative_to(base).as_posix(),p.read_text(encoding="utf-8").replace("${project.version}",versao))
                else:
                    z.write(p, p.relative_to(base).as_posix())
    z.writestr('META-INF/maven/br.reinos/reinos/pom.xml',(root/'pom.xml').read_bytes())
    z.writestr('META-INF/maven/br.reinos/reinos/pom.properties',f'groupId=br.reinos\nartifactId=reinos\nversion={versao}\n')
print(jar)
print('SHA-256', hashlib.sha256(jar.read_bytes()).hexdigest())
