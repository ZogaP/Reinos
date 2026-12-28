"""Oficina: biblioteca de componentes, variações paramétricas, duplicatas, versões e licenças."""
import datetime, hashlib, itertools, json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from . import componentes as Q, exibicao as D, exportar as X, render as R, validar as V, icone as I
from .nucleo import Modelo
from .paleta import RAMPAS
FUNDO = ('46566a', '1d232c')

def _ler(p): return json.load(open(p, encoding='utf8'))
def _novo(id, **m): return Modelo(id, **{**dict(nome=id, raca='humano', familia='espada', raridade='comum', base='iron_sword'), **m})

# ------------------------------------------------------------------ componentes
def _e(l): return [(6, 8.6, 2, 2.2), (28, 7.8, 2, 1.8), (51, 6.8, 2, 1.4)]
PECAS = {
 'laminas': {'lamina_reta': lambda m: Q.lamina(m, 0, 22, 5, 4), 'lamina_larga': lambda m: Q.lamina(m, 0, 24, 7, 5, 'aco', 'abissal:chapado@2'), 'lamina_folha': lambda m: Q.lamina_folha(m, 0, [(0, 1.6), (6, 2.6), (13, 2.4), (19, 1.2), (22, .5)]),
             'gume_machado': lambda m: (m.caixa('olho', (6.4, 4, 6.4), (9.6, 12, 9.6), 'ferro'), Q.lamina_machado(m, 1, 9, 8, 5, 12, 6, 'aco')), 'dente_arpao': lambda m: Q.cabeca_arpao(m, 8, 0, 11, 2.4, 'mare')},
 'guardas': {'guarda_reta': lambda m: (m.caixa('guarda', (2, 7, 7), (14, 9, 9), 'aco_velho'), m.caixa('centro', (6, 6.5, 6.5), (10, 9.5, 9.5), 'ferro')), 'guarda_asa': lambda m: ([Q.asa(m, l, (8 + l * 1.4, 6), _e(l), ponta=None) for l in (-1, 1)], m.caixa('nucleo', (6, 4.6, 6.2), (10, 9, 9.8), 'aco')),
             'guarda_erguida': lambda m: (m.caixa('centro', (6, 6, 6.4), (10, 10, 9.6), 'bronze'), [(m.segmento('braco', (8 + l * 1.5, 8), (8 + l * 6.4, 7), 2, 2.4, 'aco'), m.segmento('braco_ponta', (8 + l * 6, 7.2), (8 + l * 8.6, 9.8), 2, 2, 'bronze')) for l in (-1, 1)])},
 'empunhaduras': {'cabo_couro': lambda m: Q.cabo(m, 2, 12, 'couro'), 'cabo_pano': lambda m: Q.cabo(m, 2, 13, 'pano_azul:cinta', aneis=(2.6, 8), mat_anel='ouro'), 'cabo_madeira': lambda m: Q.cabo(m, 0, 16, 'carvalho', aneis=(4, 12), mat_anel='bronze')},
 'pomos': {'pomo_disco': lambda m: Q.pomo_disco(m, 6), 'pomo_losango': lambda m: Q.pomo_losango(m, 8, 'ouro', 'safira', 3.6, 2.8)},
 'gemas': {'joia': lambda m: Q.joia(m, (8, 8, 8), 5, 'ouro', 'safira', 4), 'joia_brasa': lambda m: Q.joia(m, (8, 8, 8), 5, 'bronze', 'brasa', 4, brilho=8), 'perola': lambda m: Q.perola(m, (8, 8, 8))},
 'metais': {'anel': lambda m: Q.anel(m, 7.5, 4, 4)}, 'folhas': {'folha': lambda m: Q.folha(m, 8, 6, 8, 20)},
 'escudos': {'alca': lambda m: Q.alca(m)}, 'municao': {'flecha': lambda m: Q.flecha(m, 0, 16)}}

def componentes(A):
    P = A / 'componentes'; P.mkdir(exist_ok=True); L = []
    for cat, d in PECAS.items():
        for n, f in d.items():
            m = _novo('comp_' + n); m.grupo(n); f(m); m.fechar()
            X.gravar(P / f'{n}.bbmodel', X.bbmodel(m)); X.gravar(P / f'{n}.json', X.mcjson(m, 'reinos_a02:componente/' + n)); X.gravar(P / f'{n}.png', X.png(m.tex))
            v = V.validar(P / f'{n}.json', P / f'{n}.png')
            im = R.desenhar(R.carregar(P / f'{n}.json', P / f'{n}.png'), (240, 240), R.camera(-35, 20), persp=.008, ss=2, fundo=FUNDO, sombra=True)
            (P / 'previas').mkdir(exist_ok=True); im.save(P / 'previas' / f'{n}.png')
            L.append({'id': n, 'categoria': cat, 'elementos': len(m.el), 'valido': v['ok'], 'erros': v['erros']})
    X.gravar(P / 'catalogo.json', L)
    return L

# ------------------------------------------------------------------ variações
GUARDAS = ('reta', 'erguida', 'asa')
def espada(id, lamina=22, largura=5, metal='aco', enfeite='bronze', cabo='couro', punho=8, guarda='reta', gema=None, raridade='comum', raca='humano'):
    """Molde de espada: combina componentes da biblioteca com medidas livres."""
    for r in (metal, enfeite, cabo.split(':')[0]) + ((gema,) if gema else ()):
        if r not in RAMPAS: raise SystemExit(f'material desconhecido: {r}. Use: ' + ', '.join(RAMPAS))
    if not (10 <= lamina <= 27 and 4 <= largura <= 7 and 6 <= punho <= 11 and guarda in GUARDAS): raise SystemExit('limites: lamina 10–27, largura 4–7, punho 6–11, guarda ' + '/'.join(GUARDAS))
    m = _novo(id, nome=id.replace('_', ' ').capitalize(), raridade=raridade, raca=raca); y = 1.4 - punho
    m.grupo('pomo'); Q.pomo_losango(m, y - 1.6, enfeite, gema, 3.2, 2.6) if gema else Q.pomo_disco(m, y - 4, enfeite)
    m.grupo('empunhadura'); Q.cabo(m, y, 1.4, cabo, aneis=(y + .6,) if raridade != 'comum' else (), mat_anel=enfeite)
    m.grupo('guarda')
    if guarda == 'reta':
        m.caixa('guarda', (8 - largura * 1.2, 1, 7), (8 + largura * 1.2, 3, 9), enfeite); m.caixa('guarda_centro', (6, .5, 6.5), (10, 3.5, 9.5), metal)
    else:
        m.caixa('guarda_centro', (6, .8, 6.4), (10, 4.8, 9.6), enfeite)
        for l in (-1, 1):
            if guarda == 'asa': Q.asa(m, l, (8 + l * 1.4, 2.4), [(6, 8.6, 2, 2.2), (28, 7.8, 2, 1.8), (51, 6.8, 2, 1.4)], metal, ponta=None)
            else:
                m.segmento('braco', (8 + l * 1.5, 3), (8 + l * 6.4, 2), 2, 2.4, metal); m.segmento('braco_ponta', (8 + l * 6, 2.2), (8 + l * 8.6, 4.8), 2, 2, enfeite)
    if gema and guarda != 'reta': Q.joia(m, (8, 2.8, 8), 3.6, enfeite, gema, 4.2, folga=.9)
    m.grupo('lamina'); Q.lamina(m, 2.4, 2.4 + lamina, largura, max(4, largura - 1), metal, canal='ferro:metal@1.4', canal_ate=.75)
    return m

LOTE = {  # demonstração do molde; não fazem parte da coleção revisada
 'var_espada_guarnicao': dict(lamina=20, metal='aco_velho', enfeite='ferro'), 'var_espada_sargento': dict(lamina=22, enfeite='bronze', cabo='pano_verm:cinta', guarda='erguida', raridade='incomum'),
 'var_montante_capitao': dict(lamina=26, largura=7, enfeite='ouro', cabo='pano_azul:cinta', punho=11, guarda='erguida', gema='safira', raridade='raro'),
 'var_espada_rubi': dict(lamina=24, largura=6, enfeite='ouro', cabo='pano_verm:cinta', punho=9, guarda='asa', gema='rubi', raridade='epico')}

def variar(A, pares=()):
    """Sem argumentos gera o lote de demonstração; com `id chave=valor…` gera uma espada sob medida."""
    itens = LOTE
    if pares:
        kw = dict(p.split('=', 1) for p in pares[1:]); itens = {pares[0]: {k: float(v) if k in ('lamina', 'largura', 'punho') else v for k, v in kw.items()}}
    P = A / 'variacoes'; P.mkdir(exist_ok=True); out = []
    for id, kw in itens.items():
        m = espada(id, **kw); m.fechar(); d = D.exibicao(m)
        X.gravar(P / f'{id}.bbmodel', X.bbmodel(m, d)); X.gravar(P / f'{id}.json', X.mcjson(m, 'reinos_a02:variacao/' + id, d)); X.gravar(P / f'{id}.png', X.png(m.tex))
        q = R.carregar(P / f'{id}.json', P / f'{id}.png'); v = V.validar(P / f'{id}.json', P / f'{id}.png')
        R.desenhar(q, (512, 512), R.camera(-35, 20), persp=.008, ss=2, fundo=FUNDO, sombra=True).save(P / f'{id}_perspectiva.png'); I.icone(q).save(P / f'{id}_icone.png')
        X.gravar(P / f'{id}_receita.json', {'molde': 'espada', 'parametros': kw, 'situacao': 'variação de demonstração, fora da coleção revisada', 'tecnico': v}); out.append((id, v))
    return out

# ------------------------------------------------------------------ duplicatas
def _assinatura(p):
    S = set()
    for e in _ler(p).get('elements', []):
        r = e.get('rotation') or {}; r = dict(zip('xyz', r)) if isinstance(r, list) else r
        S.add((tuple(round(b - a, 1) for a, b in zip(e['from'], e['to'])), tuple(round((a + b) / 2) for a, b in zip(e['from'], e['to'])), tuple(round(r.get(k, r.get('angle', 0) if r.get('axis') == k else 0)) for k in 'xyz')))
    return S

def duplicatas(A, ids, limite=.6):
    """Compara geometria (elementos em comum) e textura (hash) entre todos os itens e contra A01/V2."""
    M = {i: (A / 'models' / f'{i}.json', A / 'textures' / f'{i}.png') for i in ids}
    B = A.parent
    for raiz, tag in ((B / 'models', 'A01'), (B / 'v2', 'V2')):
        if raiz.exists():
            for p in raiz.rglob('*.json'):
                try:
                    if 'elements' in _ler(p): M.setdefault(f'{tag}:{p.stem}', (p, None))
                except Exception: pass
    S = {k: _assinatura(p) for k, (p, _) in M.items()}; H = {k: hashlib.sha256(np.array(Image.open(t).convert('RGBA')).tobytes()).hexdigest() for k, (_, t) in M.items() if t}
    G, T, topo = [], [], []
    for a, b in itertools.combinations(M, 2):
        if a not in ids and b not in ids: continue
        j = len(S[a] & S[b]) / max(1, len(S[a] | S[b])); topo.append((round(j, 2), a, b))
        if j >= limite: G.append((a, b, round(j, 2)))
        if a in H and b in H and H[a] == H[b]: T.append((a, b))
    return {'modelos_comparados': len(M), 'anteriores': sum(':' in k for k in M), 'limite': limite, 'geometria_repetida': G, 'textura_repetida': T, 'mais_parecidos': sorted(topo, reverse=True)[:8]}

# ------------------------------------------------------------------ versões
def versoes(A, nota=''):
    """Registra o estado de cada item. Um item só ganha revisão nova quando algum arquivo dele mudou."""
    p = A / 'manifests' / 'versoes.json'; H = _ler(p) if p.exists() else {}; mud = []
    for f in sorted((A / 'manifests').rglob('*.json')):
        if f == p: continue
        m = _ler(f); arq = m.get('arquivos')
        if not arq: continue
        L = arq if isinstance(arq, dict) else {a: hashlib.sha256((A / a).read_bytes()).hexdigest() for a in arq if (A / a).is_file()}
        k = f.stem; h = hashlib.sha256(json.dumps(L, sort_keys=True).encode()).hexdigest()[:16]; R_ = H.setdefault(k, [])
        if not R_ or R_[-1]['hash'] != h: R_.append({'revisao': f'A02.{len(R_) + 1}', 'data': datetime.date.today().isoformat(), 'hash': h, 'nota': nota or ('registro inicial' if not R_ else 'arquivos alterados')}); mud.append(k)
    X.gravar(p, H); return len(H), mud

# ------------------------------------------------------------------ licenças
def licencas(A):
    L = []
    for f in sorted((A / 'manifests').rglob('*.json')):
        m = _ler(f)
        if f.name != 'versoes.json': L.append({'item': f.stem, 'autoria': m.get('autoria'), 'licenca': m.get('licenca')})
    M = _ler(A / 'references' / 'museus.json'); M = M if isinstance(M, list) else list(M.values())
    X.gravar(A / 'reports' / 'licencas.json', {'criacoes': L, 'referencias': M}); return L, M
