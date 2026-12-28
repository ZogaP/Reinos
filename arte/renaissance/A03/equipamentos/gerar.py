"""Coleção A03. Uso: python gerar.py gerar|folha|lista|pacote [filtro]"""
import argparse, hashlib, importlib, json, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
import base  # noqa: F401  (materiais novos)
from reinos_studio import exportar as X, render as R, exibicao as D, boneco as B, icone as I, validar as V

D.GIRO_PE = -10  # armas longas inclinadas para a frente, com a ponta abaixo do rosto
A = Path(__file__).resolve().parent
MODULOS = [p.stem for p in sorted((A / 'racas').glob('*.py')) if p.stem != '__init__']
SKINS = A.parents[2] / 'skins'
FUNDO = ('46566a', '1d232c')

def catalogo(fil=''): return [(k, f.__name__) for k in MODULOS for f in importlib.import_module('racas.' + k).ITENS if fil in f.__name__]
def fazer(k, n): m = getattr(importlib.import_module('racas.' + k), n)(); m.fechar(); return m
def a03(o): return json.loads(json.dumps(o, ensure_ascii=False).replace('reinos_a02', 'reinos_a03').replace('Renaissance A02', 'Renaissance A03'))
def skin(raca): p = SKINS / f'reinos_{raca}_m_v01.png'; return p if p.exists() else SKINS / 'reinos_humano_m_v01.png'

def gerar(t):
    m = fazer(*t); i, fam = m.id, m.meta['familia']; d = D.exibicao(m); P = {k: A / k / f'{i}.{e}' for k, e in (('models', 'json'), ('textures', 'png'), ('sources', 'bbmodel'), ('icons', 'png'))}
    X.gravar(P['models'], a03(X.mcjson(m, f'reinos_a03:item/{i}', d))); X.gravar(P['textures'], X.png(m.tex)); X.gravar(P['sources'], a03(X.bbmodel(m, d))); est = []
    if fam == 'escudo': X.gravar(A / 'models' / f'{i}_bloqueando.json', a03(X.mcjson(m, f'reinos_a03:item/{i}', D.exibicao(m, 'bloqueando')))); est = [i + '_bloqueando']
    (A / 'icons').mkdir(exist_ok=True); I.icone(R.carregar(P['models'], P['textures']), diag=fam not in ('escudo', 'elmo'), lim=m.meta.get('lim', .4)).save(P['icons']); v = V.validar(P['models'], P['textures'])
    X.gravar(A / 'manifests' / f'{i}.json', {'id': f'reinos_a03:{i}', **{k: m.meta.get(k) for k in ('nome', 'raca', 'familia', 'raridade')}, 'item_base': 'minecraft:' + m.meta['base'], 'arma_racial_do_plugin': m.meta.get('oficial'), 'versao': 'A03', 'estados': est, 'tecnico': v,
             'arquivos': {f'{k}/{p.name}': hashlib.sha256(p.read_bytes()).hexdigest() for k, p in P.items()}, 'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A03)', 'licenca': 'Propriedade do projeto REINOS; criação original, sem geometria ou textura de terceiros'})
    return i, v

def pacote():
    """Monta ../resource-pack (namespace reinos_a03) com tudo que foi gerado: definição, modelos, texturas e ícone 2D."""
    N = A.parent / 'resource-pack/assets/reinos_a03'; J = lambda p, o: X.gravar(p, json.dumps(o, ensure_ascii=False, separators=(',', ':')) + '\n'); M = lambda m: {'type': 'minecraft:model', 'model': 'reinos_a03:item/' + m}; n = 0
    for f in sorted((A / 'manifests').glob('*.json')):
        i = f.stem; est = json.loads(f.read_text(encoding='utf8'))['estados']; n += 1
        for k in [i, *est]: J(N / f'models/item/{k}.json', json.loads((A / f'models/{k}.json').read_text(encoding='utf8')))
        X.gravar(N / f'textures/item/{i}.png', (A / f'textures/{i}.png').read_bytes()); X.gravar(N / f'textures/item/{i}_gui.png', (A / f'icons/{i}.png').read_bytes())
        J(N / f'models/item/{i}_gui.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos_a03:item/{i}_gui'}})
        base = {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': M(i), 'on_true': M(i + '_bloqueando')} if est else M(i)
        J(N / f'items/{i}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': ['gui'], 'model': M(i + '_gui')}], 'fallback': base}})
    return n

def quadro(t):
    """Perspectiva, mão e ícone de um item, para a folha de revisão."""
    m = fazer(*t); i, fam = m.id, m.meta['familia']; j = json.loads((A / f'models/{i}.json').read_text(encoding='utf8')); tx = np.array(Image.open(A / f'textures/{i}.png').convert('RGBA')); e = fam == 'escudo'; q = R.quads_mc(j, tx)
    f = Image.new('RGB', (420, 470), (70, 86, 106)); a = R.desenhar(q, (230, 420), R.camera(-32, 16), persp=.006, ss=2, fundo=FUNDO); b = R.desenhar(q, (190, 200), R.camera(0, 0), ss=2, fundo=FUNDO)
    h = R.desenhar(B.jogador(skin(m.meta['raca']), 'escudo' if e else 'segurar', (j, tx), 'e' if e else 'd'), (190, 200), R.camera(160 if e else 238, 12), foco=(1, 17, -4), escala=4.9, ss=2, fundo=FUNDO)
    f.paste(a, (0, 0)); f.paste(b, (230, 0)); f.paste(h, (230, 200)); k = Image.open(A / f'icons/{i}.png').resize((64, 64), 0); f.paste(k, (350, 402), k); ImageDraw.Draw(f).text((8, 440), f"{i}  {m.meta['nome']}  {len(m.el)}el", fill=(255, 255, 255)); return i, np.array(f)

if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf8'); p = argparse.ArgumentParser(); p.add_argument('acao'); p.add_argument('filtro', nargs='?', default=''); p.add_argument('--saida', default='D:/REINOS/workspace/folha-a03.png'); p.add_argument('--colunas', type=int, default=6); a = p.parse_args(); L = [t for f in a.filtro.split(',') for t in catalogo(f)]
    if a.acao == 'pacote': print(pacote(), 'itens no resource pack'); sys.exit()
    with ProcessPoolExecutor(8) as ex:
        if a.acao == 'gerar':
            ruim = 0
            for i, v in ex.map(gerar, L): ruim += not v['ok']; print('OK  ' if v['ok'] else 'ERRO', i, v['elementos'], 'el', v['textura'], 'px', v['erros'][:3], v['avisos'][:2])
            print(len(L), 'itens; com erro:', ruim); sys.exit(bool(ruim))
        if a.acao == 'folha':
            F = [q for _, q in ex.map(quadro, L)]; n = a.colunas; F += [np.zeros_like(F[0])] * (-len(F) % n); Image.fromarray(np.vstack([np.hstack(F[k:k + n]) for k in range(0, len(F), n)])).save(a.saida); print(a.saida)
        if a.acao == 'lista': print(*(f'{k:8} {n}' for k, n in L), sep='\n')
