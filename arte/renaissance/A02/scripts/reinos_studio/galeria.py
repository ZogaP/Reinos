"""Gera galeria/dados.js: malhas reais dos arquivos exportados, cenas (matrizes do cliente), manifestos, notas e testes."""
import base64, io, json
from pathlib import Path
import numpy as np
from PIL import Image
from . import render as R, boneco as B, exportar as X, avaliacao as Q, armadura as AR, rig as G, bichos as Z, conjuntos as C, oficios as O
from .exibicao import Rxyz
from .nucleo import rot

SKIN = {'humano': 'humano_m_v01', 'anao': 'anao_m_v01', 'elfo': 'elfo_m_v01', 'tritao': 'tritao_m_v01'}
ANT = {'espada': 'weapon_sword', 'lanca': 'weapon_spear', 'cajado': 'weapon_staff', 'machado': 'tool_axe', 'martelo': 'tool_hammer'}
RACA_REF = {'humano': 'humanos', 'anao': 'anoes', 'elfo': 'elfos', 'tritao': 'tritoes'}
CAT_REF = {'espada': 'espadas', 'adaga': 'adagas', 'lanca': 'lancas', 'machado': 'machados', 'picareta_martelo': 'martelos', 'picareta': 'machados', 'martelo': 'martelos', 'escudo': 'escudos', 'tridente': 'tridentes', 'armadura': 'armaduras'}

class Dados:
    def __init__(s): s.tex, s.malha = {}, {}
    def textura(s, k, a):
        if k not in s.tex: s.tex[k] = [a.shape[1], a.shape[0], 'data:image/png;base64,' + base64.b64encode(X.png(a)).decode()]
        return k
    def quads(s, k, q, w=None, h=None):
        """14 números por face: O, U, V, uv (px), brilho."""
        if k not in s.malha: s.malha[k] = [round(float(v), 3) for O, U, V, N, t, uv, b in q for v in (*O, *U, *V, *uv, b)]
        return k
def mat(M): return [round(float(v), 5) for v in np.asarray(M)[:3].ravel()]
I4 = np.eye(4)
def ler(p): return json.load(open(p, encoding='utf8'))
def img(p): return np.array(Image.open(p).convert('RGBA'))

def fp(d, uso=''):
    M = B._t(.56, -.52, -.72)
    if uso == 'tridente': M = M @ B._t(-.5, .7, .1) @ B._r(rot(-55)) @ B._r(rot(0, 35.3)) @ B._r(rot(0, 0, -9.785)) @ B._t(0, 0, .2) @ B._s((1, 1, 1.2)) @ B._r(rot(0, -45))
    return M @ B._t(*[x / 16 for x in d['translation']]) @ B._r(Rxyz(*d['rotation'])) @ B._s([x / 16 for x in d['scale']]) @ B._t(-8, -8, -8)

def antigos(D, base):
    """A01 e V2 rejeitados, lidos dos arquivos preservados, só para comparação."""
    V = {}
    for ver, raiz in (('A01', base), ('V2', base / 'v2')):
        for p in sorted((raiz / 'models').glob('*.json')):
            if p.stem not in list(ANT.values()) + ['creature_moss_golem']: continue
            j = ler(p)
            if not isinstance(j['textures'], dict): continue  # V2 do golem usa malha livre, não é modelo de item do Minecraft
            src = raiz / 'sources' / f'{p.stem}.bbmodel'; tx = ler(src).get('textures', []) if src.exists() else []; partes = []
            for n, nome in j['textures'].items():
                if n == 'particle': continue
                a = None
                if n.isdigit() and int(n) < len(tx) and str(tx[int(n)].get('source', '')).startswith('data:'): a = np.array(Image.open(io.BytesIO(base64.b64decode(tx[int(n)]['source'].split(',')[1]))).convert('RGBA'))
                elif (raiz / 'textures' / f'{p.stem}.png').exists(): a = img(raiz / 'textures' / f'{p.stem}.png')
                if a is None: continue
                els = []
                for e in j['elements']:
                    f = {k: v for k, v in e['faces'].items() if v.get('texture') == '#' + n}
                    if f: els.append({**e, 'faces': f})
                if not els: continue
                w, h = a.shape[1], a.shape[0]; q = [(o, u, v, m, t, [uv[0] / h * w, uv[1], uv[2] / h * w, uv[3]], b) for o, u, v, m, t, uv, b in R.quads_mc({'elements': els}, a)]
                k = f'{ver}/{p.stem}/{n}'; partes.append([D.quads(k, q), D.textura(k, a), mat(I4)])
            if partes: V.setdefault(p.stem, {})[ver] = partes
    return V

def gerar(A, manif):
    D = Dados(); L = []; refs = ler(A / 'references/museus.json'); base = A.parent; ant = antigos(D, base); P = B.poses('segurar'); sk = base.parent / 'skins'
    def corpo(chave, a, pose='segurar'): return [D.quads('corpo_' + pose, B.jogador(a, pose)), D.textura(chave, a), mat(I4)]
    def modelo(i, t=None):
        j, a = ler(A / 'models' / f'{i}.json'), img(A / 'textures' / f'{t or i}.png'); return j, a, D.quads(i, R.quads_mc(j, a)), D.textura(t or i, a)
    def ref(raca, fam): return [{k: r[k] for k in ('titulo', 'cultura', 'data', 'fonte', 'licenca', 'justificativa')} for r in refs if r['raca'] == RACA_REF.get(raca) and r['categoria'] == CAT_REF.get(fam)]
    def reg(k, m, cat, icone, cenas, arqs, **x):
        t = m.get('tecnico') or {}; n = Q.nota(k, t)
        L.append({'id': k, 'nome': m['nome'], 'raca': m['raca'], 'familia': m['familia'], 'categoria': cat, 'raridade': m.get('raridade') or '', 'icone': icone, 'cenas': cenas, 'arquivos': arqs, 'tecnico': {q: t.get(q) for q in ('elementos', 'faces', 'textura', 'ossos') if t.get(q)},
                  'estrutura': bool(t.get('ok', True)), 'blockbench': Q.BLOCKBENCH.get(k, ''), 'minecraft': Q.MINECRAFT.get(k, []), 'nota': n, 'refs': ref(m['raca'], m['familia']), 'licenca': m['licenca'], 'autoria': m['autoria'], **x})
    for m in manif:
        k = m['id'].split(':')[1]; f = m['familia']
        if f == 'elmo': continue
        j, a, q, t = modelo(k); c = {'Modelo': {'p': [[q, t, mat(I4)]]}}; s = img(sk / f"reinos_{SKIN[m['raca']]}.png"); mao = 'e' if f == 'escudo' else 'd'; pose = 'escudo' if f == 'escudo' else 'segurar'
        c['Na mão'] = {'p': [corpo('skin_' + m['raca'], s, pose), [q, t, mat(B.item_na_mao((j, a), B.poses(pose), mao, True))]], 'yaw': 160 if f == 'escudo' else 232}
        c['Primeira pessoa'] = {'fp': 1, 'p': [[q, t, mat(fp(j['display']['firstperson_righthand']))]]}
        for e in m['estados']:
            pr = f == 'arco'; j2, a2, q2, t2 = modelo(e, None if pr else k); fim = e[len(k) + 1:]
            if pr and fim != 'puxando_2': continue
            c[{'puxando_2': 'Puxado', 'carregando': 'Carregado', 'bloqueando': 'Bloqueando'}[fim]] = {'p': [[q2, t2, mat(I4)]]} if pr else {'fp': 1, 'p': [[q2, t2, mat(fp(j2['display']['firstperson_righthand'], 'tridente' if f == 'tridente' else ''))]]}
        reg(k, m, 'Armas', f'../icons/{k}.png', c, {'Fonte Blockbench': f'../sources/{k}.bbmodel', 'Modelo Minecraft': f'../models/{k}.json', 'Textura': f'../textures/{k}.png', 'Sprite': f'../icons/{k}.png', 'Manifesto': f'../manifests/{k}.json'}, antes=ant.get(ANT.get(f), {}), oficial=m.get('arma_racial_do_plugin'))
    for k, c in C.CONJUNTOS.items():
        m = ler(A / 'manifests/armaduras' / f'{k}.json'); e = c['elmo']; j, a, q, t = modelo(e); s = img(sk / f"reinos_{SKIN[c['raca']]}.png"); t1, t2 = C.camadas(c); arm = []
        for nome, kw, tx in (('c2', dict(calca=t2, pecas=('pernas',)), t2), ('c1', dict(peitoral=t1, pecas=('peito', 'botas')), t1)): arm.append([D.quads('arm_' + nome, AR.vestir([], P, **kw)), D.textura(f'{k}_{nome}', tx), mat(I4)])
        vest = [corpo('skin_' + c['raca'], s), *arm, [q, t, mat(B.item_na_cabeca((j, a), P, True))]]
        m['tecnico'] = {**ler(A / 'manifests' / f'{e}.json')['tecnico'], 'textura': None}
        reg(k, m, 'Armaduras', f'../icons/{k}_peitoral.png', {'Vestida': {'p': vest, 'yaw': 205}, 'Elmo': {'p': [[q, t, mat(I4)]]}}, {'Fonte do elmo': f'../sources/{e}.bbmodel', 'Fonte das peças': f'../sources/{k}.bbmodel', 'Textura principal': f'../textures/equipment/humanoid/{k}.png', 'Textura das calças': f'../textures/equipment/humanoid_leggings/{k}.png', 'Manifesto': f'../manifests/armaduras/{k}.json'}, pecas=[f'../icons/{e}.png'] + [f'../icons/{k}_{p}.png' for p in C.PECAS], antes={})
    for f in Z.ITENS:
        b = Z.fazer(f); k = b.meta['chave']; m = ler(A / 'manifests/criaturas' / f'{k}.json'); t = D.textura('cri_' + k, b.tex); os = [[D.quads(f'cri_{k}_{o.nome}', R.quads_mc(X.mcjson(b, 'x', osso=o.nome), b.tex)), t, mat(I4)] for o in b.ossos]; c = {}
        for n in b.animacoes:
            dur, fn = Z.MEDIDA[n]; N = 16; q = [[mat(M[o.nome]) for o in b.ossos] for M in (G.matrizes(b, **Z._kw(fn(i / N))) for i in range(N))]
            c[{'idle': 'Repouso', 'andar': 'Andar', 'atacar': 'Atacar', 'recolher': 'Recolher'}[n]] = {'p': os, 'anim': q, 'dur': dur, 'yaw': -35}
        reg(k, m, 'Criaturas', f'mini/{k}.png', c, {'Fonte Blockbench': f'../sources/criaturas/{k}.bbmodel', 'Modelos por osso': f'../models/criaturas/{k}/', 'Textura': f'../textures/criaturas/{k}.png', 'Folha conceitual': f'../concepts/{k}.png', 'Manifesto': f'../manifests/criaturas/{k}.json'}, antes=ant.get('creature_moss_golem', {}) if k == 'ent_guardiao' else {}, escala=Z.ESCALA[k])
    for k, o in O.OFICIOS.items():
        m = ler(A / 'manifests/cidadaos' / f'{k}.json'); j, a, q, t = modelo('oficio_' + k); s = img(A / 'textures/cidadaos' / f"{o['raca']}_{k}.png"); p = [corpo('cid_' + k, s), [q, t, mat(B.item_na_cabeca((j, a), P, True))]]
        if O.FERR[k]: j2, a2, q2, t2 = modelo(O.FERR[k]); p.append([q2, t2, mat(B.item_na_mao((j2, a2), P, 'd', True))])
        m['tecnico'] = {**ler(A / 'manifests' / f'oficio_{k}.json')['tecnico'], 'textura': None}
        reg(k, m, 'Cidadãos', f'mini/{k}.png', {'Vestido': {'p': p, 'yaw': 205}, 'Chapéu': {'p': [[q, t, mat(I4)]]}}, {'Fonte do chapéu': f'../sources/oficio_{k}.bbmodel', 'Skin': f"../textures/cidadaos/{o['raca']}_{k}.png", 'Só a roupa': f'../textures/cidadaos/roupa_{k}.png', 'Manifesto': f'../manifests/cidadaos/{k}.json'}, antes={}, estado=m['estado'])
    g = A / 'galeria'; (g / 'mini').mkdir(parents=True, exist_ok=True)
    for pasta, ks in (('criaturas', [f.__name__ for f in Z.ITENS]), ('cidadaos', list(O.OFICIOS))):
        for k in ks:
            if pasta == 'criaturas': b = Z.fazer(getattr(Z, '__dict__')['ITENS'][ks.index(k)]); q = Z.quads(b); cam = R.camera(-35, 18); foco = None
            else: q = []; o = O.OFICIOS[k]; j = ler(A / 'models' / f'oficio_{k}.json'); a = img(A / 'textures' / f'oficio_{k}.png'); q = [x for x in B.jogador(img(A / 'textures/cidadaos' / f"{o['raca']}_{k}.png"), '') if x[0][1] > 15] + B.item_na_cabeca((j, a), B.poses('')); cam = R.camera(205, 12)
            R.desenhar(q, (64, 64), cam, ss=3).save(g / 'mini' / f'{k}.png')
    X.gravar(g / 'dados.js', 'window.REINOS=' + json.dumps({'itens': L, 'malhas': D.malha, 'texturas': D.tex}, ensure_ascii=False, separators=(',', ':')) + ';\n'); return L
