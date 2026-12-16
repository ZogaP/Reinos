#!/usr/bin/env python3
"""Compila e executa testes JUnit locais. Não inicia nem altera um mundo Paper."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import urllib.request

root = Path(__file__).resolve().parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--java', default='java', help='Executável Java 25')
parser.add_argument('--libraries', required=True, type=Path, help='Libraries de um Paper 26.3 inicializado')
parser.add_argument('--ecj', type=Path, default=root/'tools/ecj-3.43.0.jar')
parser.add_argument('--junit', type=Path, default=root/'tools/junit-platform-console-standalone-1.11.3.jar')
opts = parser.parse_args()
subprocess.run([__import__('sys').executable, str(root/'compilar.py'), '--java', opts.java,
                '--libraries', str(opts.libraries), '--ecj', str(opts.ecj)], cwd=root, check=True)
if not opts.junit.exists():
    opts.junit.parent.mkdir(parents=True, exist_ok=True)
    urllib.request.urlretrieve('https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.3/junit-platform-console-standalone-1.11.3.jar', opts.junit)
classes = root/'target/test-classes'
if classes.exists():
    shutil.rmtree(classes)
classes.mkdir(parents=True)
libs = sorted(opts.libraries.rglob('*.jar'))
classpath = os.pathsep.join(str(p.resolve()) for p in [root/'target/classes', opts.junit, *libs])
sources = sorted((root/'src/test/java').rglob('*.java'))
subprocess.run([opts.java, '-jar', str(opts.ecj), '-21', '-encoding', 'UTF-8', '-proc:none',
                '-warn:none', '-cp', classpath, '-d', str(classes), *map(str,sources)], cwd=root, check=True)
subprocess.run([opts.java, '-jar', str(opts.junit), 'execute', '--class-path',
                os.pathsep.join([str(classes), classpath]), '--select-package', 'br.reinos',
                '--fail-if-no-tests', '--disable-ansi-colors', '--details', 'summary'], cwd=root, check=True)
