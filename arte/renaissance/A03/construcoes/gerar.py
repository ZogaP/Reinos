"""Construções A03. Uso: python gerar.py gerar|folha|cortes [filtro] [--niveis 35] [--saida arquivo.png]"""
import hashlib, json, math, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
import jogo as J, kit as K, predios as P
from reinos_studio import render as R

A = Path(__file__).resolve().parent; NOMES = [f.__name__ for f in P.PREDIOS]
def topo(k): return max(getattr(P, k)(n).limites()[1][1] for n in range(1, 6))
def fazer(k, n, limpo=True): o = getattr(P, k)(n); return (o.limpar(topo(k)) if limpo else o).fechar()

def gerar(k):
    out = []; est = J.Estados(); V = J.versao_dados()
    for n in range(1, 6):
        o = fazer(k, n); er, av = K.verificar(o, est); d = A / 'estruturas' / k; d.mkdir(parents=True, exist_ok=True); arq = {f'{k}_{n}.nbt': K.nbt(o, V), f'{k}_{n}.litematic': K.litematic(o, V)}
        for nome, b in arq.items(): (d / nome).write_bytes(b)
        lo, hi = o.limites(); mat = o.materiais(); out.append({'nivel': n, 'tamanho': [hi[i] - lo[i] + 1 for i in range(3)], 'camada_do_chao': -lo[1], 'canto': list(lo), 'entrada': list(o.entrada), 'posto': list(o.posto), 'camas': sum('part=head' in s for s in o.d.values()), 'blocos': sum(mat.values()), 'materiais': dict(mat.most_common()), 'sha256': {a: hashlib.sha256(b).hexdigest() for a, b in arq.items()}, 'verificacao': {'ok': not er, 'erros': er, 'avisos': av, 'posicoes_alcancaveis': getattr(o, 'andavel', 0)}})
    m = {'id': k, 'nome': o.nome, 'versao': 'A03', 'jogo': J.VERSAO, 'lote': [o.W, o.D], 'frente': 'sul (+Z)', 'submerso': o.agua, 'niveis': out, 'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A03)', 'licenca': 'Propriedade do projeto REINOS; planta original, sem estruturas de terceiros'}
    (A / 'manifests').mkdir(exist_ok=True); (A / f'manifests/{k}.json').write_text(json.dumps(m, ensure_ascii=False, indent=1) + '\n', encoding='utf8', newline='\n'); return k, out

PX = 24; CAM = R.camera(-45, 30)
def sprite(s, cache={}):
    if s not in cache:
        q = J.quads(s); S = PX * 4; cache[s] = R.desenhar(q, (S, S), CAM, foco=(8, 8, 8), escala=PX * math.sqrt(2) / 16, ss=1, contorno=False) if q else None
    return cache[s]
def desenhar(o, corte=None, chao=True):
    """Compõe os blocos de trás para a frente; `corte` remove a metade da frente para mostrar o interior."""
    D = {p: s for p, s in o.d.items() if s != 'air' and (corte is None or not corte(p)) and not (o.agua and s.startswith('water'))}
    if chao: lo, hi = o.limites(); D.update({(x, 0, z): 'grass_block[snowy=false]' for x in range(-1, o.W + 1) for z in range(-1, o.D + 1) if (x, 0, z) not in o.d and not (corte and corte((x, 0, z)))}) if not o.agua else None
    if corte is None: D = {p: s for p, s in D.items() if p[1] >= 0}
    op = {p for p, s in D.items() if not K.sep(s)[1] and not any(t in s for t in ('glass', 'pane', 'bars', 'fence', 'wall', 'leaves', 'carpet', 'poppy', 'dandelion', 'flower', 'daisy', 'grass', 'coral', 'conduit', 'anvil', 'cauldron', 'dirt_path')) or 'log[' in s or 'barrel' in s}
    vis = [p for p in D if not ((p[0], p[1] + 1, p[2]) in op and (p[0] + 1, p[1], p[2]) in op and (p[0], p[1], p[2] + 1) in op)]
    f = np.array([[1, 0, 0], [0, 1, 0], [0, 0, 1]]) * 16.0; e = PX * math.sqrt(2) / 16; ux, uy, uz = (CAM @ v * e for v in f)
    pos = lambda p: ux * p[0] + uy * p[1] + uz * p[2]
    L = [(pos(p), D[p]) for p in vis]; xs = [q[0] for q, _ in L]; ys = [-q[1] for q, _ in L]; m = PX * 3; X0, Y0 = min(xs) - m, min(ys) - m; im = Image.new('RGBA', (int(max(xs) - X0 + m), int(max(ys) - Y0 + m)), (0, 0, 0, 0)); L.sort(key=lambda t: t[0][2])
    for q, s in L:
        sp = sprite(s)
        if sp is not None: im.alpha_composite(sp, (max(0, round(q[0] - X0) - PX * 2), max(0, round(-q[1] - Y0) - PX * 2)))
    return im
def quadro(t):
    k, n, modo = t; o = fazer(k, n, False); c = (o.D // 2, o.W // 2); im = desenhar(o, (lambda p: p[2] > 11 and p[1] > 0) if modo == 'cortes' else None); return k, n, im
def folha(ks, modo, saida, larg=560, alt=560, nv=(1, 2, 3, 4, 5)):
    T = [(k, n, modo) for k in ks for n in nv]; L = []
    with ProcessPoolExecutor(8) as ex:
        Q = list(ex.map(quadro, T))
    for i in range(0, len(Q), len(nv)):
        g = Q[i:i + len(nv)]; e = min(min(larg * .96 / q.width, alt * .94 / q.height) for *_, q in g); linha = []
        for k, n, q in g:
            q = q.resize((max(1, int(q.width * e)), max(1, int(q.height * e))), Image.LANCZOS); b = R.gradiente((larg, alt), '6f93b8', 'c9d6dc').convert('RGBA'); b.alpha_composite(q, ((larg - q.width) // 2, alt - q.height - 6)); ImageDraw.Draw(b).text((8, 6), f'{k} {n}', fill='black'); linha.append(np.array(b.convert('RGB')))
        L.append(np.hstack(linha))
    Image.fromarray(np.vstack(L)).save(saida)

if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf8'); a = sys.argv[1]; f = sys.argv[2].split(',') if len(sys.argv) > 2 and not sys.argv[2].startswith('--') else NOMES; saida = sys.argv[sys.argv.index('--saida') + 1] if '--saida' in sys.argv else 'folha.png'
    if a == 'gerar':
        with ProcessPoolExecutor(8) as ex: X = list(ex.map(gerar, f))
        for k, L in X:
            for x in L: print('OK  ' if x['verificacao']['ok'] else 'ERRO', k, x['nivel'], 'x'.join(map(str, x['tamanho'])), x['blocos'], 'blocos', *x['verificacao']['erros'][:4], *x['verificacao']['avisos'][:1])
        sys.exit(not all(x['verificacao']['ok'] for _, L in X for x in L))
    elif '--niveis' in sys.argv: folha(f, a, saida, 900, 760, [int(c) for c in sys.argv[sys.argv.index('--niveis') + 1]])
    else: folha(f, a, saida)
