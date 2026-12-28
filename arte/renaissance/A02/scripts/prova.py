"""Prancha rápida de prova: python prova.py humanos [filtro]"""
import sys, importlib, math
sys.path.insert(0, '.')
from PIL import Image
from reinos_studio import exportar as X, render as R
mod = importlib.import_module('reinos_studio.colecao.' + sys.argv[1]); fil = sys.argv[2] if len(sys.argv) > 2 else ''
fs = [f for f in mod.ITENS if fil in f.__name__]; T = int(sys.argv[3]) if len(sys.argv) > 3 else 520
o = Image.new('RGBA', (T * len(fs), T * 2))
for i, f in enumerate(fs):
    m = f(); m.fechar(); lo, hi = m.limites()
    q = R.quads_mc(X.mcjson(m, 'x'), m.tex)
    print(m.id, len(m.el), 'faces', sum(len(e.faces) for e in m.el), 'cull', m.removidas, 'tex', m.T, lo.round(1), hi.round(1))
    o.paste(R.desenhar(q, (T, T), R.camera(0, 0), ss=2, fundo=('3b4a5c', '1c222c')), (T * i, 0))
    o.paste(R.desenhar(q, (T, T), R.camera(-35, 20), persp=.008, ss=2, fundo=('3b4a5c', '1c222c'), sombra=True), (T * i, T))
o.convert('RGB').save(sys.argv[4] if len(sys.argv) > 4 else 'prova.png')
