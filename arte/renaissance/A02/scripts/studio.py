"""Asset Studio REINOS A02 — CLI.
  python studio.py lista                     catálogo
  python studio.py gerar [filtro]            fontes, modelos, texturas, sprites, manifestos
  python studio.py previas [filtro]          frontal, lateral, perspectiva, na mão
  python studio.py validar [filtro]          valida os arquivos gravados
  python studio.py galeria                   dados da galeria 3D (galeria/index.html)
  python studio.py componentes               exporta a biblioteca de peças reutilizáveis
  python studio.py variar [id chave=valor…]  molde de espada: lamina largura punho metal enfeite cabo guarda gema raridade
  python studio.py duplicatas                compara itens entre si e com A01/V2
  python studio.py versoes [nota]            registra revisões por hash
  python studio.py licencas                  confere autoria e licença de cada item
  python studio.py livro                     figuras, Art Bible e catálogo de referências
  python studio.py relatorios                inventário, validação e licenças em reports/
  python studio.py pacote                    monta e confere o resource pack experimental
"""
import argparse, hashlib, importlib, json, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
import numpy as np
from PIL import Image
from reinos_studio import exportar as X, render as R, exibicao as D, boneco as B, icone as I, validar as V, pacote as K, conjuntos as C, bichos as Z, oficios as O, galeria as Y, ferramentas as F, figuras as FG, livro as LV, relatorios as RL
A = Path(__file__).resolve().parents[1]
COLECOES = ['humanos', 'anoes', 'elfos', 'tritoes', 'armaduras', 'cidadaos']
SKIN = {'humano': 'humano_m_v01', 'anao': 'anao_m_v01', 'elfo': 'elfo_m_v01', 'tritao': 'tritao_m_v01'}
FUNDO = ('46566a', '1d232c')

def catalogo(fil=''):
    for c in COLECOES:
        for f in importlib.import_module('reinos_studio.colecao.' + c).ITENS:
            m = f()
            if fil in m.id: yield c, f.__name__, m

def _faz(c, n, *a):
    m = getattr(importlib.import_module('reinos_studio.colecao.' + c), n)(*a); m.fechar(); return m

def _grava_modelo(m, sufixo='', uso=None):
    d = D.exibicao(m, uso); i = m.id + sufixo
    X.gravar(A / 'models' / f'{i}.json', X.mcjson(m, f'reinos_a02:item/{m.id}', d)); return d

def gerar(t):
    c, n = t; m = _faz(c, n); d = _grava_modelo(m); arq = {}
    X.gravar(A / 'sources' / f'{m.id}.bbmodel', X.bbmodel(m, d)); X.gravar(A / 'textures' / f'{m.id}.png', X.png(m.tex))
    est = []
    if m.meta['familia'] == 'arco':
        for k in (0, 1, 2):
            p = _faz(c, n, k); X.gravar(A / 'sources' / f'{p.id}.bbmodel', X.bbmodel(p, _grava_modelo(p))); X.gravar(A / 'textures' / f'{p.id}.png', X.png(p.tex)); est.append(p.id)
    if m.meta['familia'] == 'tridente': _grava_modelo(m, '_carregando', 'carregando'); est.append(m.id + '_carregando')
    if m.meta['familia'] == 'escudo': _grava_modelo(m, '_bloqueando', 'bloqueando'); est.append(m.id + '_bloqueando')
    q = R.carregar(A / 'models' / f'{m.id}.json', A / 'textures' / f'{m.id}.png')
    I.icone(q, diag=m.meta['familia'] not in ('escudo', 'elmo'), lim=.26 if m.meta['familia'] == 'arco' else .46).save(A / 'icons' / f'{m.id}.png')
    arqs = [f'sources/{m.id}.bbmodel', f'models/{m.id}.json', f'textures/{m.id}.png', f'icons/{m.id}.png'] + [f'models/{e}.json' for e in est]
    v = V.validar(A / 'models' / f'{m.id}.json', A / 'textures' / f'{m.id}.png')
    lo, hi = m.limites()
    man = {'id': f'reinos_a02:{m.id}', **{k: m.meta.get(k) for k in ('nome', 'raca', 'familia', 'raridade')}, 'item_base': 'minecraft:' + m.meta['base'],
           'arma_racial_do_plugin': m.meta.get('oficial'), 'versao': 'A02', 'estados': est, 'dimensoes': [round(float(x), 1) for x in hi - lo],
           'tecnico': v, 'display': d, 'arquivos': {a: hashlib.sha256((A / a).read_bytes()).hexdigest() for a in arqs},
           'previas': [f'previews/{m.id}_{k}.png' for k in ('frente', 'lado', 'perspectiva', 'mao')],
           'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A02)', 'licenca': 'Propriedade do projeto REINOS; criação original, sem geometria ou textura de terceiros'}
    X.gravar(A / 'manifests' / f'{m.id}.json', man)
    return m.id, v

def previas(t):
    c, n = t; m = getattr(importlib.import_module('reinos_studio.colecao.' + c), n)(); i, f = m.id, m.meta['familia']
    q = R.carregar(A / 'models' / f'{i}.json', A / 'textures' / f'{i}.png')
    for k, cam, p in (('frente', R.camera(0, 0), 0), ('lado', R.camera(-90, 0), 0), ('perspectiva', R.camera(-35, 20), .008)):
        R.desenhar(q, (512, 512), cam, persp=p, ss=3, fundo=FUNDO, sombra=True).save(A / 'previews' / f'{i}_{k}.png')
    if f == 'elmo':
        P = B.poses('segurar'); b = B.jogador(A.parents[1] / 'skins' / f"reinos_{SKIN[m.meta['raca']]}.png", 'segurar', camada=False) + B.item_na_cabeca((json.load(open(A / 'models' / f'{i}.json', encoding='utf8')), np.array(Image.open(A / 'textures' / f'{i}.png').convert('RGBA'))), P)
        R.desenhar(b, (512, 512), R.camera(205, 12), foco=(0, 26, 0), escala=20, ss=2, fundo=FUNDO, sombra=True).save(A / 'previews' / f'{i}_mao.png'); return i
    arco, esc = f == 'arco', f == 'escudo'
    j = i + '_puxando_2' if arco else i
    it = (json.load(open(A / 'models' / f'{j}.json', encoding='utf8')), np.array(Image.open(A / 'textures' / f'{j}.png').convert('RGBA')))
    b = B.jogador(A.parents[1] / 'skins' / f"reinos_{SKIN[m.meta['raca']]}.png", 'arco' if arco else 'escudo' if esc else 'segurar', it, 'e' if esc else 'd')
    R.desenhar(b, (512, 512), R.camera(130 if arco else 160 if esc else 238, 12), foco=(1, 17, -4), escala=11.5, ss=2, fundo=FUNDO, sombra=True).save(A / 'previews' / f'{i}_mao.png')
    return i

def _bicho(t):
    o, i, *r = t; f = Z.ITENS[i]
    return Z.gerar_um(A, f) if o == 'g' else Z.previas_um(A, f, A.parents[1] / 'skins/reinos_humano_m_v01.png') if o == 'p' else Z.gif_um(A, f, *r)

def bichos(fil): return [i for i, f in enumerate(Z.ITENS) if fil in f.__name__]

def manifestos():
    return [json.load(open(A / 'manifests' / f'{m.id}.json', encoding='utf8')) for _, _, m in catalogo()]

def main():
    sys.stdout.reconfigure(encoding='utf8')
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter); ap.add_argument('acao'); ap.add_argument('filtro', nargs='?', default=''); ap.add_argument('resto', nargs='*'); a = ap.parse_args()
    L = [(c, n) for c, n, m in catalogo(a.filtro)]
    if a.acao == 'lista':
        for c, n, m in catalogo(a.filtro): print(f"{m.id:42} {m.meta['raca']:8} {m.meta['familia']:18} {m.meta['raridade']:10} {m.meta['nome']}")
    elif a.acao == 'gerar':
        C.gerar(A, a.filtro); O.gerar(A, a.filtro)
        with ProcessPoolExecutor(8) as ex:
            for r in ex.map(_bicho, [('g', i) for i in bichos(a.filtro)]): print('OK   ' if r[1] else 'ERRO ', 'criatura', r[0], r[2], r[3][:4], r[4], 'el', r[5], 'ossos')
            for i, v in ex.map(gerar, L): print(('OK   ' if v['ok'] else 'ERRO ') + i, v['elementos'], 'el', v['faces'], 'faces', v['textura'], 'px', v['erros'], v['avisos'][:3], '...' if len(v['avisos']) > 3 else '')
    elif a.acao == 'previas':
        C.previas(A, SKIN, FUNDO, a.filtro)
        with ProcessPoolExecutor(8) as ex:
            for r in ex.map(_bicho, [('p', i) for i in bichos(a.filtro)] + [('a', i, n) for i in bichos(a.filtro) for n in Z.fazer(Z.ITENS[i]).animacoes]): print('prévia', r)
            for i in ex.map(previas, L): print('prévia', i)
            for i in ex.map(O.previa, *zip(*[(A, k) for k in O.OFICIOS if a.filtro in 'oficio_' + k])) if any(a.filtro in 'oficio_' + k for k in O.OFICIOS) else (): print('prévia cidadão', i)
    elif a.acao == 'validar':
        ruim = 0
        for c, n, m in catalogo(a.filtro):
            for e in [m.id] + json.load(open(A / 'manifests' / f'{m.id}.json', encoding='utf8'))['estados']:
                t = m.id if e.endswith(('carregando', 'bloqueando')) else e
                v = V.validar(A / 'models' / f'{e}.json', A / 'textures' / f'{t}.png'); ruim += not v['ok']; print('OK  ' if v['ok'] else 'ERRO', e, v['erros'], v['avisos'][:2])
        print('modelos com erro:', ruim); sys.exit(bool(ruim))
    elif a.acao == 'galeria':
        L = Y.gerar(A, manifestos()); r = sorted((i['nota']['total'], i['id']) for i in L); print(len(L), 'fichas;', round((A / 'galeria/dados.js').stat().st_size / 1e6, 2), 'MB; menores notas', r[:5]); sys.exit(r[0][0] < 85)
    elif a.acao == 'componentes':
        L = F.componentes(A); print(len(L), 'componentes;', 'com erro:', [(c['id'], c['erros']) for c in L if not c['valido']]); sys.exit(not all(c['valido'] for c in L))
    elif a.acao == 'variar':
        r = F.variar(A, [a.filtro, *a.resto] if a.filtro else ())
        for i, v in r: print('OK  ' if v['ok'] else 'ERRO', i, v['elementos'], 'el', v['erros'])
        sys.exit(not all(v['ok'] for _, v in r))
    elif a.acao == 'duplicatas':
        r = F.duplicatas(A, [m.id for _, _, m in catalogo()]); X.gravar(A / 'reports' / 'duplicatas.json', r); print(json.dumps(r, ensure_ascii=False, indent=1)); sys.exit(bool(r['geometria_repetida'] or r['textura_repetida']))
    elif a.acao == 'versoes':
        n, mud = F.versoes(A, ' '.join([a.filtro, *a.resto]).strip()); print(n, 'itens registrados;', len(mud), 'com revisão nova')
    elif a.acao == 'licencas':
        L, M = F.licencas(A); falta = [l['item'] for l in L if not l['licenca'] or not l['autoria']]; print(len(L), 'criações,', len(M), 'referências; sem licença ou autoria:', falta); sys.exit(bool(falta))
    elif a.acao == 'relatorios':
        F.licencas(A); print('itens, menor e maior nota:', RL.gerar(A))
    elif a.acao == 'livro':
        FG.gerar(A); n, falta = LV.catalogo(A, Path(r'D:/REINOS/references')); p = LV.biblia(A); print(p, n, 'referências; imagens ausentes:', falta); sys.exit(bool(falta))
    elif a.acao == 'pacote':
        L = manifestos(); P = K.montar(A, L, lambda N: (C.no_pack(A, N), Z.no_pack(A, N), O.no_pack(A, N))); K.datapack(A, L, {**C.funcoes(), **Z.funcoes(), **O.funcoes()}); falta, orf = K.conferir(P)
        print(len(L), 'itens; referências faltando:', falta, '; modelos sem uso:', orf); sys.exit(bool(falta))
    else: ap.error('ação desconhecida: ' + a.acao)
if __name__ == '__main__': main()
