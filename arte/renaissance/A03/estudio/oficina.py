"""Oficina do Estúdio REINOS: importa, versiona, recolore, valida, compara e empacota modelos de item.

Nada é sobrescrito: cada mudança vira uma versão nova em oficina/<id>/vN. A coleção A02 é só leitura.
"""
import base64, datetime, hashlib, io, json, math, re, sys, zipfile
from pathlib import Path
import numpy as np
from PIL import Image

AQUI = Path(__file__).resolve().parent
A02 = AQUI.parents[1] / 'A02'
REPO = AQUI.parents[3]
SKINS = REPO / 'arte' / 'skins'
OFICINA = AQUI.parent / 'oficina'
sys.path.insert(0, str(A02 / 'scripts'))
from reinos_studio import boneco as B, exportar as X, icone as I, paleta as PL, render as R, validar as V  # noqa: E402
from reinos_studio.galeria import fp  # noqa: E402
from reinos_studio.nucleo import euler, rot  # noqa: E402

NS = 'reinos_oficina'
ID = re.compile(r'[a-z0-9_]{2,48}')
FAMILIAS = {'espada': 'iron_sword', 'adaga': 'iron_sword', 'machado': 'iron_axe', 'picareta': 'iron_pickaxe', 'enxada': 'iron_hoe', 'pa': 'iron_shovel', 'martelo': 'mace', 'lanca': 'iron_spear',
            'tridente': 'trident', 'arco': 'bow', 'cajado': 'blaze_rod', 'escudo': 'shield', 'elmo': 'iron_helmet', 'decoracao': 'paper'}
MAO = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
PADRAO = {  # item/handheld do próprio jogo, para modelos importados sem posição definida
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, .5], 'scale': [.85, .85, .85]}, 'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, .5], 'scale': [.85, .85, .85]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [.68, .68, .68]}, 'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [.68, .68, .68]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [.5, .5, .5]}, 'fixed': MAO, 'head': MAO, 'gui': MAO}


class Erro(Exception):
    """Mensagem pronta para mostrar na tela."""


def ler(p): return json.loads(Path(p).read_text(encoding='utf8'))
def rgba(p): return np.array(Image.open(p).convert('RGBA'))
def png(a): return X.png(a)
def data_url(a): return 'data:image/png;base64,' + base64.b64encode(png(a)).decode()


# ------------------------------------------------------------------ importar
def _imagem(b):
    try: return np.array(Image.open(io.BytesIO(b)).convert('RGBA'))
    except Exception: raise Erro('A textura não é um PNG válido.')


def _atlas(imgs):
    """Junta as texturas num quadrado em potência de 2. Devolve a imagem e a posição de cada uma."""
    ordem = sorted(range(len(imgs)), key=lambda i: -imgs[i].shape[0]); area = sum(a.shape[0] * a.shape[1] for a in imgs)
    T = 16
    while T * T < area or T < max(max(a.shape[:2]) for a in imgs): T *= 2
    while True:
        pos, x, y, alt = {}, 0, 0, 0
        for i in ordem:
            h, w = imgs[i].shape[:2]
            if x + w > T: x, y, alt = 0, y + alt, 0
            pos[i] = (x, y); x += w; alt = max(alt, h)
        if y + alt <= T: break
        T *= 2
    if T > 1024: raise Erro('As texturas juntas passam de 1024 px. Reduza antes de importar.')
    out = np.zeros((T, T, 4), np.uint8)
    for i, (x, y) in pos.items(): h, w = imgs[i].shape[:2]; out[y:y + h, x:x + w] = imgs[i]
    return out, pos


def _grupos(d):
    """uuid do elemento -> cadeia de (origem, rotação) dos grupos que o contêm, de fora para dentro."""
    soltos = {g['uuid']: g for g in d.get('groups', []) if isinstance(g, dict) and 'uuid' in g}; cad = {}
    def desce(nos, c):
        for n in nos:
            if isinstance(n, str): cad[n] = c; continue
            g = {**soltos.get(n.get('uuid'), {}), **n}; r = g.get('rotation') or [0, 0, 0]
            desce(n.get('children', []), c + ([(g.get('origin') or [0, 0, 0], r)] if any(abs(v) > 1e-6 for v in r) else []))
    desce(d.get('outliner', []), []); return cad


def _modelo(els, tex, display):
    """els: (nome, centro, dimensões, R, brilho, faces{nome: (u0,v0,u1,v1 em px, giro)})."""
    T = tex.shape[0]; out = []
    for nome, c, dim, M, brilho, faces in els:
        e = {'name': nome, 'from': X.n4(c - dim / 2), 'to': X.n4(c + dim / 2)}; r = euler(M); nz = [i for i in range(3) if abs(r[i]) > 1e-4]
        if len(nz) == 1: e['rotation'] = {'angle': r[nz[0]], 'axis': 'xyz'[nz[0]], 'origin': X.n4(c)}
        elif nz: e['rotation'] = {'x': r[0], 'y': r[1], 'z': r[2], 'origin': X.n4(c)}
        if brilho: e['light_emission'] = int(brilho)
        e['faces'] = {f: {'uv': [round(v * 16 / T, 5) for v in uv], 'texture': '#0', **({'rotation': g} if g else {})} for f, (uv, g) in faces.items()}
        if e['faces']: out.append(e)
    if not out: raise Erro('O arquivo não tem nenhum cubo com textura.')
    d = {k: {q: [float(x) for x in {**PADRAO[k], **(display or {}).get(k, {})}[q]] for q in ('rotation', 'translation', 'scale')} for k in PADRAO}
    return {'credit': 'REINOS Renaissance', 'texture_size': [T, T], 'gui_light': 'front', 'textures': {'0': f'{NS}:item/x', 'particle': f'{NS}:item/x'}, 'elements': out, 'display': d}


def de_bbmodel(b):
    try: d = json.loads(b.decode('utf-8-sig'))
    except Exception: raise Erro('O arquivo .bbmodel está corrompido ou não é do Blockbench.')
    if not isinstance(d, dict) or 'elements' not in d or 'meta' not in d: raise Erro('Este arquivo não é um projeto do Blockbench.')
    imgs, uvs = [], []; res = d.get('resolution') or {'width': 16, 'height': 16}
    for t in d.get('textures', []):
        s = str(t.get('source', ''))
        if not s.startswith('data:image/png;base64,'): raise Erro(f"A textura {t.get('name', '')} não está dentro do arquivo. No Blockbench, salve o projeto com as texturas incorporadas.")
        a = _imagem(base64.b64decode(s.split(',', 1)[1])); imgs.append(a); uvs.append((t.get('uv_width') or res['width'], t.get('uv_height') or res['height']))
    if not imgs: raise Erro('O projeto não tem textura.')
    tex, pos = _atlas(imgs); cad = _grupos(d); els = []; ids = {str(t.get('uuid')): i for i, t in enumerate(d['textures'])}
    for n, e in enumerate(d['elements']):
        if e.get('export') is False: continue
        if e.get('type', 'cube') != 'cube': raise Erro(f"O elemento {e.get('name', n)} é do tipo {e['type']}. O Minecraft só aceita cubos em modelos de item.")
        a, z = np.array(e['from'], float), np.array(e['to'], float); inf = float(e.get('inflate') or 0); dim = np.abs(z - a) + 2 * inf; o = np.array(e.get('origin') or [0, 0, 0], float)
        M = rot(*(e.get('rotation') or [0, 0, 0])); c = o + M @ ((a + z) / 2 - o)
        for go, gr in reversed(cad.get(e.get('uuid'), [])): G = rot(*gr); go = np.array(go, float); c = go + G @ (c - go); M = G @ M
        faces = {}
        for f, q in e.get('faces', {}).items():
            t = q.get('texture')
            if t is None or t is False or q.get('enabled') is False: continue
            t = ids.get(str(t), t); t = int(t)
            if not 0 <= t < len(imgs): raise Erro(f"O elemento {e.get('name', n)} usa uma textura que não existe no projeto.")
            h, w = imgs[t].shape[:2]; kx, ky = w / uvs[t][0], h / uvs[t][1]; x, y = pos[t]; u = q['uv']
            faces[f] = ([x + u[0] * kx, y + u[1] * ky, x + u[2] * kx, y + u[3] * ky], int(q.get('rotation') or 0) % 360)
        els.append((e.get('name') or f'cubo_{n}', c, dim, M, e.get('light_emission', 0), faces))
    return _modelo(els, tex, d.get('display')), tex, d.get('name') or ''


def de_json(b, textura):
    try: j = json.loads(b.decode('utf-8-sig'))
    except Exception: raise Erro('O modelo JSON está corrompido.')
    if not j.get('elements'): raise Erro('Este JSON não tem cubos. Modelos que só herdam de outro não podem ser importados.')
    if not textura: raise Erro('Envie também o PNG da textura junto com o modelo JSON.')
    a = _imagem(textura); tex, _ = _atlas([a]); h, w = a.shape[:2]; els = []
    for e, c, dim, M in V._els({'elements': [{'name': f'cubo_{i}', **e} for i, e in enumerate(j['elements'])]}):
        els.append((e['name'], c, dim, M, e.get('light_emission', 0), {f: ([q['uv'][0] * w / 16, q['uv'][1] * h / 16, q['uv'][2] * w / 16, q['uv'][3] * h / 16], int(q.get('rotation', 0))) for f, q in e['faces'].items() if 'uv' in q}))
    return _modelo(els, tex, j.get('display')), tex, ''


# ------------------------------------------------------------------ malhas e cenas
def quads(j, tex, M=None):
    """Como render.quads_mc, mas respeitando o giro de UV das faces."""
    q = R.quads_mc(j, tex, M); giros = [f.get('rotation', 0) for e in j['elements'] for f in e['faces'].values()]; out = []
    for (O, U, W, *resto), g in zip(q, giros):
        for _ in range(g // 90): O, U, W = O + U, W, -U
        out.append((O, U, W, *resto))
    return out


def _malha(q): return [round(float(v), 3) for O, U, W, N, t, uv, b in q for v in (*O, *U, *W, *uv, b)]
def _mat(M): return [round(float(v), 5) for v in np.asarray(M)[:3].ravel()]


def cenas(j, tex, familia, raca='humano'):
    skin = SKINS / f'reinos_{raca}_m_v01.png'; skin = skin if skin.exists() else SKINS / 'reinos_humano_m_v01.png'; s = rgba(skin)
    if s.shape[1] != 64: s = np.array(Image.fromarray(s).resize((64, 64), 0))
    esc = familia == 'escudo'; pose = 'escudo' if esc else 'segurar'; I4 = _mat(np.eye(4))
    c = {'Modelo': {'partes': [['item', 'item', I4]], 'yaw': -35}}
    if familia == 'elmo': c['Vestido'] = {'partes': [['corpo', 'skin', I4], ['item', 'item', _mat(B.item_na_cabeca((j, tex), B.poses(''), True))]], 'yaw': 205}
    else:
        c['Na mão'] = {'partes': [['corpo', 'skin', I4], ['item', 'item', _mat(B.item_na_mao((j, tex), B.poses(pose), 'e' if esc else 'd', True))]], 'yaw': 160 if esc else 232}
        c['Primeira pessoa'] = {'fp': 1, 'partes': [['item', 'item', _mat(fp(j['display']['firstperson_righthand']))]]}
    return {'cenas': c, 'malhas': {'item': _malha(quads(j, tex)), 'corpo': _malha(B.jogador(s, pose))}, 'texturas': {'item': [tex.shape[1], tex.shape[0], data_url(tex)], 'skin': [64, 64, data_url(s)]}}


# ------------------------------------------------------------------ versões
def _pasta(id):
    if not ID.fullmatch(id or ''): raise Erro('Use só letras minúsculas sem acento, números e _ no identificador (2 a 48).')
    return OFICINA / id


def _ficha(id):
    p = _pasta(id) / 'ficha.json'
    if not p.exists(): raise Erro(f'O item {id} não está na oficina.')
    return ler(p)


def _so_a02():
    out = {}
    for p in sorted((A02 / 'manifests').glob('*.json')):
        m = ler(p) if p.name != 'versoes.json' else {}
        if m.get('id') and (A02 / 'models' / f'{p.stem}.json').exists(): out[p.stem] = m
    return out


def itens():
    L = []
    for p in sorted(OFICINA.glob('*/ficha.json')): f = ler(p); L.append({'origem': 'oficina', 'id': f['id'], 'nome': f['nome'], 'raca': f['raca'], 'familia': f['familia'], 'versoes': f['versoes'], 'icone': f"/arquivo/oficina/{f['id']}/v{f['versoes'][-1]['v']}/icone.png"})
    for k, m in _so_a02().items(): L.append({'origem': 'a02', 'id': k, 'nome': m['nome'], 'raca': m['raca'], 'familia': m['familia'], 'versoes': [], 'icone': f'/arquivo/a02/icons/{k}.png'})
    return L


def _abrir(origem, id, v=None):
    if origem == 'a02':
        m = _so_a02().get(id)
        if not m: raise Erro(f'O item {id} não existe na coleção A02.')
        j, t = ler(A02 / 'models' / f'{id}.json'), rgba(A02 / 'textures' / f'{id}.png')
        return m, 0, j, t
    f = _ficha(id); v = int(v or f['versoes'][-1]['v']); p = _pasta(id) / f'v{v}'
    if not p.is_dir(): raise Erro(f'A versão {v} de {id} não existe.')
    return f, v, ler(p / 'modelo.json'), rgba(p / 'textura.png')


def validar(j, tex):
    import tempfile
    with tempfile.TemporaryDirectory() as d:
        a, b = Path(d) / 'm.json', Path(d) / 't.png'; a.write_text(json.dumps(j), encoding='utf8'); b.write_bytes(png(tex)); return V.validar(a, b)


def paleta(tex):
    """Cores usadas, agrupadas pelas rampas do projeto. As demais ficam em 'fora'."""
    c, n = np.unique(tex[tex[..., 3] > 0][:, :3], axis=0, return_counts=True); uso = {bytes(k.tolist()).hex(): int(q) for k, q in zip(c, n)}
    nome = {}
    for r, tons in PL.RAMPAS.items():
        for i, t in enumerate(tons): nome.setdefault(bytes(t[:3]).hex(), []).append((r, i))
    peso = {r: sum(uso.get(bytes(t[:3]).hex(), 0) for t in tons) for r, tons in PL.RAMPAS.items()}; grupos, fora = {}, []
    for k, q in sorted(uso.items(), key=lambda x: -x[1]):
        if k in nome: r, i = max(nome[k], key=lambda x: peso[x[0]]); grupos.setdefault(r, []).append({'cor': k, 'tom': i, 'uso': q})
        else: fora.append({'cor': k, 'uso': q})
    return {'rampas': [{'nome': r, 'cores': sorted(g, key=lambda x: x['tom'])} for r, g in sorted(grupos.items(), key=lambda x: -sum(c['uso'] for c in x[1]))], 'fora': fora[:64], 'total': len(uso)}


def rampas(): return {k: [bytes(t[:3]).hex() for t in v] for k, v in PL.RAMPAS.items()}


def abrir(origem, id, v=None):
    f, v, j, t = _abrir(origem, id, v)
    lo = np.min([c - np.abs(M) @ d / 2 for _, c, d, M in V._els(j)], 0); hi = np.max([c + np.abs(M) @ d / 2 for _, c, d, M in V._els(j)], 0)
    return {'origem': origem, 'id': id, 'v': v, 'nome': f['nome'], 'raca': f['raca'], 'familia': f['familia'], 'versoes': f.get('versoes', []) if origem == 'oficina' else [], **cenas(j, t, f['familia'], f['raca']),
            'tecnico': validar(j, t), 'medidas': [round(float(x), 1) for x in hi - lo], 'paleta': paleta(t), 'editando': (_pasta(id) / 'editar' / f'{id}.bbmodel').exists() if origem == 'oficina' else False}


def para_bbmodel(id, j, tex, familia):
    """Projeto do Blockbench a partir do modelo do Minecraft, para edição."""
    T = tex.shape[0]; els = []
    for i, (e, c, d, M) in enumerate(V._els(j)):
        r = euler(M); f = {k: ({'uv': [round(v * T / 16, 4) for v in e['faces'][k]['uv']], 'texture': 0, **({'rotation': e['faces'][k]['rotation']} if e['faces'][k].get('rotation') else {})} if k in e['faces'] else {'uv': [0, 0, 0, 0], 'texture': None}) for k in ('north', 'south', 'east', 'west', 'up', 'down')}
        els.append({'name': e.get('name', f'cubo_{i}'), 'box_uv': False, 'rescale': False, 'locked': False, 'light_emission': e.get('light_emission', 0), 'from': X.n4(c - d / 2), 'to': X.n4(c + d / 2), 'autouv': 0, 'color': i % 8, 'origin': X.n4(c), **({'rotation': r} if any(abs(x) > 1e-4 for x in r) else {}), 'faces': f, 'type': 'cube', 'uuid': X.uid(id, 'oficina', i)})
    return {'meta': {'format_version': '4.10', 'model_format': 'java_block', 'box_uv': False}, 'name': id, 'parent': '', 'ambientocclusion': True, 'front_gui_light': True, 'java_block_version': '26.3', 'credit': 'REINOS Renaissance', 'visible_box': [3, 3, 1], 'resolution': {'width': T, 'height': T}, 'elements': els, 'outliner': [e['uuid'] for e in els],
            'textures': [{'path': '', 'name': id + '.png', 'folder': 'item', 'namespace': NS, 'id': '0', 'particle': True, 'width': T, 'height': T, 'uv_width': T, 'uv_height': T, 'render_mode': 'default', 'visible': True, 'internal': True, 'saved': True, 'uuid': X.uid(id, 'oficina', 'tex'), 'source': data_url(tex)}], 'display': j['display']}


def _igual(a, b):
    """Mesmo desenho? Compara a malha com folga de arredondamento, porque o Blockbench reescreve os números."""
    (j, t), (k, u) = a, b; p, q = np.array(_malha(quads(j, t))), np.array(_malha(quads(k, u)))
    if p.shape != q.shape or t.shape != u.shape or (t != u).any() or np.abs(p - q).max() > .01: return False
    return all(np.allclose(j['display'].get(c, MAO)[e], k['display'].get(c, MAO)[e], atol=.01) for c in set(j['display']) | set(k['display']) for e in MAO)


def _gravar(f, j, tex, nota, origem, fonte=None):
    id = f['id']; v = (f['versoes'][-1]['v'] + 1) if f['versoes'] else 1; p = _pasta(id) / f'v{v}'; j = {**j, 'textures': {'0': f'{NS}:item/{id}', 'particle': f'{NS}:item/{id}'}}
    h = hashlib.sha256(json.dumps(j, sort_keys=True).encode() + tex.tobytes()).hexdigest()[:16]
    if f['versoes'] and _igual(_abrir('oficina', id)[2:], (j, tex)): raise Erro('Nada mudou desde a última versão, então não criei outra.')
    p.mkdir(parents=True); X.gravar(p / 'modelo.json', j); X.gravar(p / 'textura.png', png(tex)); X.gravar(p / 'fonte.bbmodel', fonte if fonte else para_bbmodel(id, j, tex, f['familia']))
    I.icone(quads(j, tex), diag=f['familia'] not in ('escudo', 'elmo', 'decoracao')).save(p / 'icone.png')
    f['versoes'].append({'v': v, 'data': datetime.datetime.now().strftime('%d/%m/%Y %H:%M'), 'nota': nota.strip()[:200] or origem, 'origem': origem, 'hash': h}); X.gravar(_pasta(id) / 'ficha.json', f); return v


def _novo(id, nome, familia, raca):
    if (_pasta(id) / 'ficha.json').exists(): raise Erro(f'Já existe um item {id} na oficina. Escolha outro identificador ou importe como versão nova dele.')
    if familia not in FAMILIAS and familia != 'picareta_martelo': raise Erro('Escolha o tipo do item.')
    return {'id': id, 'nome': (nome or id).strip()[:60], 'familia': familia, 'raca': raca or 'humano', 'versoes': []}


def importar(arquivo, dados, textura=None, id='', nome='', familia='espada', raca='humano', versao_de=''):
    fonte = None
    if arquivo.lower().endswith('.bbmodel'): j, t, _ = de_bbmodel(dados); fonte = dados
    elif arquivo.lower().endswith('.json'): j, t, _ = de_json(dados, textura)
    else: raise Erro('Envie um .bbmodel, ou um .json com o PNG da textura.')
    f = _ficha(versao_de) if versao_de else _novo(id, nome, familia, raca)
    return f['id'], _gravar(f, j, t, '', f'importado de {Path(arquivo).name}', fonte)


def copiar(id):
    m, _, j, t = _abrir('a02', id); f = _novo(id, m['nome'], m['familia'], m['raca']); src = A02 / 'sources' / f'{id}.bbmodel'
    return id, _gravar(f, j, t, '', 'cópia da A02', src.read_bytes() if src.exists() else None)


def recolorir(id, v, mapa, nota=''):
    f, v, j, t = _abrir('oficina', id, v); novo = t.copy(); n = 0
    for a, b in mapa.items():
        if not all(re.fullmatch('[0-9a-f]{6}', x) for x in (a, b)): raise Erro('Cor inválida.')
        m = (t[..., :3] == np.frombuffer(bytes.fromhex(a), np.uint8)).all(-1) & (t[..., 3] > 0); novo[m, :3] = np.frombuffer(bytes.fromhex(b), np.uint8); n += int(m.sum())
    if not n: raise Erro('Nenhum pixel usa as cores escolhidas.')
    return id, _gravar(f, j, novo, nota, f'cores alteradas a partir da versão {v}')


def editar(id, v):
    """Deixa uma cópia de trabalho para o Blockbench e devolve o caminho."""
    f, v, j, t = _abrir('oficina', id, v); p = _pasta(id) / 'editar' / f'{id}.bbmodel'; X.gravar(p, para_bbmodel(id, j, t, f['familia'])); return p


def trazer(id, nota=''):
    p = _pasta(id) / 'editar' / f'{id}.bbmodel'
    if not p.exists(): raise Erro('Abra o item no Blockbench primeiro.')
    b = p.read_bytes(); j, t, _ = de_bbmodel(b); return id, _gravar(_ficha(id), j, t, nota, 'editado no Blockbench', b)


# ------------------------------------------------------------------ comparar, conflitos, pacote
def comparar(a, b):
    """a, b: (origem, id, versão). Diferenças de geometria, cores e medidas."""
    A, Z = abrir(*a), abrir(*b); g = [{(tuple(e['from']), tuple(e['to']), json.dumps(e.get('rotation'), sort_keys=True)) for e in _abrir(*k)[2]['elements']} for k in (a, b)]
    cor = [{c['cor'] for r in k['paleta']['rampas'] for c in r['cores']} | {c['cor'] for c in k['paleta']['fora']} for k in (A, Z)]
    return {'a': A, 'b': Z, 'diferencas': {'cubos_iguais': len(g[0] & g[1]), 'cubos_so_a': len(g[0] - g[1]), 'cubos_so_b': len(g[1] - g[0]), 'cores_so_a': sorted(cor[0] - cor[1])[:24], 'cores_so_b': sorted(cor[1] - cor[0])[:24]}}


def pacotes_conhecidos():
    L = {'Pack oficial do Reinos': REPO / 'src/main/resources/REINOS-pack.zip', 'Pack do Reinos Mundo': REPO / 'mundo/src/main/resources/mundo-pack.zip', 'Coleção A02': A02 / 'resource-pack/REINOS-A02-experimental.zip'}
    L.update({f'Oficina: {p.stem}': p for p in sorted((OFICINA / 'pacotes').glob('*.zip'))}); return {k: p for k, p in L.items() if p.exists()}


def conflitos(pacotes=None):
    """Mesmo caminho com conteúdo diferente em dois pacotes: no jogo, só um aparece."""
    onde = {}; P = pacotes or pacotes_conhecidos()
    for nome, p in P.items():
        with zipfile.ZipFile(p) as z:
            vistos = set()
            for i in z.infolist():
                if i.is_dir() or i.filename in ('pack.mcmeta', 'pack.png'): continue
                if i.filename in vistos: onde.setdefault(i.filename, {})[nome + ' (repetido dentro do pacote)'] = 'repetido'
                vistos.add(i.filename); onde.setdefault(i.filename, {})[nome] = hashlib.sha256(z.read(i)).hexdigest()
    ruins = [{'arquivo': a, 'pacotes': sorted(q)} for a, q in sorted(onde.items()) if len(set(q.values())) > 1]
    a02 = _so_a02(); nomes = [{'id': p.parent.name, 'motivo': 'mesmo identificador de um item da A02. Não colide no jogo, porque a oficina usa outro espaço de nomes'} for p in sorted(OFICINA.glob('*/ficha.json')) if p.parent.name in a02]
    return {'pacotes': {k: len(zipfile.ZipFile(p).infolist()) for k, p in P.items()}, 'conflitos': ruins, 'avisos': nomes}


def empacotar(nome, escolhidos):
    """escolhidos: [[id, versão]]. Grava oficina/pacotes/<nome>.zip e confere todas as referências."""
    if not ID.fullmatch(nome or ''): raise Erro('Dê ao pacote um nome com letras minúsculas, números e _.')
    if not escolhidos: raise Erro('Escolha ao menos um item.')
    arq = {'pack.mcmeta': json.dumps({'pack': {'description': f'REINOS Renaissance · {nome}', 'min_format': 97, 'max_format': 97}}, ensure_ascii=False).encode()}; cmd, ruins = [], []; N = f'assets/{NS}'
    for id, v in escolhidos:
        f, v, j, t = _abrir('oficina', id, v); q = validar(j, t); ruins += [f'{f["nome"]}: {e}' for e in q['erros']]
        ic = (_pasta(id) / f'v{v}' / 'icone.png').read_bytes()
        arq[f'{N}/models/item/{id}.json'] = json.dumps(j, separators=(',', ':')).encode(); arq[f'{N}/textures/item/{id}.png'] = png(t); arq[f'{N}/textures/item/{id}_gui.png'] = ic
        arq[f'{N}/models/item/{id}_gui.json'] = json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{id}_gui'}}).encode()
        arq[f'{N}/items/{id}.json'] = json.dumps({'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': ['gui'], 'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{id}_gui'}}], 'fallback': {'type': 'minecraft:model', 'model': f'{NS}:item/{id}'}}}).encode()
        cmd.append(f'/give @s {FAMILIAS.get(f["familia"], "iron_pickaxe")}[item_model="{NS}:{id}"]')
    if ruins: raise Erro('Não empacotei porque há erros: ' + '; '.join(ruins[:4]))
    p = OFICINA / 'pacotes' / f'{nome}.zip'; p.parent.mkdir(parents=True, exist_ok=True); b = io.BytesIO()
    with zipfile.ZipFile(b, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for a in sorted(arq): i = zipfile.ZipInfo(a, (2026, 12, 24, 0, 0, 0)); i.compress_type = zipfile.ZIP_DEFLATED; z.writestr(i, arq[a])
    p.write_bytes(b.getvalue()); c = [x for x in conflitos()['conflitos'] if f'Oficina: {nome}' in x['pacotes']]
    return {'arquivo': str(p), 'kb': round(len(b.getvalue()) / 1024, 1), 'sha1': hashlib.sha1(b.getvalue()).hexdigest(), 'comandos': cmd, 'conflitos': c}
