"""Decoração A03. Uso: python gerar.py gerar|folha|pacote [saida.png]"""
import hashlib, json, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
import moveis as D
from reinos_studio import exportar as X, render as R, validar as V

A = Path(__file__).resolve().parent; NOMES = [f.__name__ for f in D.ITENS]
def a03(o): return json.loads(json.dumps(o, ensure_ascii=False).replace('reinos_a02', 'reinos_a03').replace('Renaissance A02', 'Renaissance A03'))
def fazer(n): m = getattr(D, n)(); m.fechar(); return m

def gerar(k):
    m = fazer(k); P = {'models': A / f'models/{k}.json', 'textures': A / f'textures/{k}.png', 'sources': A / f'sources/{k}.bbmodel'}
    X.gravar(P['models'], a03(X.mcjson(m, f'reinos_a03:item/movel_{k}'))); X.gravar(P['textures'], X.png(m.tex)); X.gravar(P['sources'], a03(X.bbmodel(m))); v = V.validar(P['models'], P['textures'])
    X.gravar(A / f'manifests/{k}.json', {'id': k, 'nome': m.meta['nome'], 'raca': m.meta['raca'], 'familia': 'movel', 'versao': 'A03', 'chave_no_mundo': f'reinos_mundo:movel/{k}', 'tecnico': v, 'arquivos': {f'{a}/{p.name}': hashlib.sha256(p.read_bytes()).hexdigest() for a, p in P.items()}, 'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A03)', 'licenca': 'Propriedade do projeto REINOS; criação original, sem geometria ou textura de terceiros'})
    return k, v

def quadro(k):
    m = fazer(k); q = R.quads_mc(X.mcjson(m, 'x'), m.tex); f = R.desenhar(q, (280, 290), R.camera(-35, 18), ss=2, fundo=('46566a', '1d232c'), sombra=True).convert('RGB'); ImageDraw.Draw(f).text((6, 274), f'{k} {len(m.el)}', fill='white'); return np.array(f)

def pacote():
    N = A.parent / 'resource-pack/assets/reinos_a03'; J = lambda p, o: X.gravar(p, json.dumps(o, ensure_ascii=False, separators=(',', ':')) + '\n')
    for k in NOMES: J(N / f'models/item/movel_{k}.json', json.loads((A / f'models/{k}.json').read_text(encoding='utf8'))); X.gravar(N / f'textures/item/movel_{k}.png', (A / f'textures/{k}.png').read_bytes()); J(N / f'items/movel_{k}.json', {'model': {'type': 'minecraft:model', 'model': f'reinos_a03:item/movel_{k}'}})
    print(len(NOMES), 'móveis no pacote')

if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf8'); a = sys.argv[1]
    if a == 'pacote': pacote(); sys.exit()
    with ProcessPoolExecutor(8) as ex:
        if a == 'gerar': L = list(ex.map(gerar, NOMES)); [print('OK  ' if v['ok'] else 'ERRO', k, v['elementos'], v['erros'][:3], v['avisos'][:2]) for k, v in L]; sys.exit(not all(v['ok'] for _, v in L))
        if a == 'folha': L = list(ex.map(quadro, NOMES)); L += [L[0] * 0] * (-len(L) % 9); Image.fromarray(np.vstack([np.hstack(L[i:i + 9]) for i in range(0, len(L), 9)])).save(sys.argv[2])
