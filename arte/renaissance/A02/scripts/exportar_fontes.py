"""Grava .bbmodel, JSON e PNG de uma coleção: python exportar_fontes.py humanos [filtro]"""
import sys, importlib
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from reinos_studio import exportar as X
A = Path(__file__).resolve().parents[1]
mod = importlib.import_module('reinos_studio.colecao.' + sys.argv[1]); fil = sys.argv[2] if len(sys.argv) > 2 else ''
for f in mod.ITENS:
    if fil in f.__name__:
        m = f(); m.fechar()
        X.gravar(A / 'sources' / f'{m.id}.bbmodel', X.bbmodel(m))
        X.gravar(A / 'models' / f'{m.id}.json', X.mcjson(m, f'reinos_a02:item/{m.id}'))
        X.gravar(A / 'textures' / f'{m.id}.png', X.png(m.tex))
        print(m.id, len(m.el), 'elementos')
