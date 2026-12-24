"""Abre fontes .bbmodel no Blockbench instalado: python abrir_blockbench.py id1 id2 ..."""
import subprocess, sys, time
from pathlib import Path
S = Path(__file__).resolve().parents[1] / 'sources'
for i in sys.argv[1:]:
    subprocess.Popen([r'C:\Program Files\Blockbench\Blockbench.exe', str(S / f'{i}.bbmodel')], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL); time.sleep(1.2)
