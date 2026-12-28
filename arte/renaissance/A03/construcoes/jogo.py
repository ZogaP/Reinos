"""Lê estados, modelos e texturas do cliente instalado para validar e desenhar. Nada do jogo é copiado para o repositório."""
import json, os, sys, zipfile
from functools import lru_cache
from pathlib import Path
import numpy as np
from PIL import Image
sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'A02/scripts'))
from reinos_studio import render as R
from kit import DIR, sep

VERSAO = '26.3'
JAR = Path(os.environ.get('MC_JAR') or Path(os.environ['APPDATA']) / f'.minecraft/versions/{VERSAO}/{VERSAO}.jar')
Z = zipfile.ZipFile(JAR); NOMES = set(Z.namelist())
def versao_dados(): return json.loads(Z.read('version.json'))['world_version']
def _j(n): return json.loads(Z.read(n))
class Estados(dict):
    """Propriedades aceitas por bloco, deduzidas dos blockstates do cliente."""
    LIVRES = {'waterlogged': ('true', 'false'), 'powered': ('true', 'false'), 'persistent': ('true', 'false'), 'distance': tuple('1234567'), 'occupied': ('true', 'false'), 'signal_fire': ('true', 'false'), 'lit': ('true', 'false'), 'moisture': tuple('01234567'), 'has_book': ('true', 'false'), 'facing': tuple(DIR), 'part': ('foot', 'head'), 'power': tuple(map(str, range(16))), 'level': tuple(map(str, range(16))), 'rotation': tuple(map(str, range(16))), 'open': ('true', 'false'), 'hinge': ('left', 'right'), 'enabled': ('true', 'false'), 'in_wall': ('true', 'false'), 'note': (), 'type': ('single', 'left', 'right'), 'bottom': ('true', 'false')}
    def __contains__(s, n): return f'assets/minecraft/blockstates/{n}.json' in NOMES
    def __missing__(s, n):
        d = _j(f'assets/minecraft/blockstates/{n}.json'); p = {}
        for k in d.get('variants', {}):
            for x in filter(None, k.split(',')): a, b = x.split('='); p.setdefault(a, set()).add(b)
        def quando(w):
            for a, b in w.items():
                if a in ('OR', 'AND'): [quando(x) for x in b]
                else: p.setdefault(a, set()).update(str(b).split('|'))
        for m in d.get('multipart', []): quando(m.get('when', {}))
        for a in list(p):
            if p[a] <= {'true', 'false'}: p[a] = {'true', 'false'}
            if p[a] <= {'none', 'low', 'tall'}: p[a] = {'none', 'low', 'tall'}
        for a, b in s.LIVRES.items(): p.setdefault(a, set(b))
        s[n] = p; return p

@lru_cache(None)
def modelo(n):
    n = n.split(':')[-1]; j = _j(f'assets/minecraft/models/{n}.json'); t = {}
    if 'parent' in j and not j['parent'].endswith('block/block') and not j['parent'].startswith('builtin'): p = modelo(j['parent']); t = dict(p[0]); el = p[1]
    else: el = []
    t.update(j.get('textures', {})); return t, j.get('elements', el)
def _uv(e, a):
    (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
    return {'down': [x0, 16 - z1, x1, 16 - z0], 'up': [x0, z0, x1, z1], 'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0]}[a]
def _tex(t, k):
    while isinstance(k, dict): k = k.get('sprite')
    n = 0
    while k.startswith('#') and n < 9: k = t.get(k[1:], 'missing'); k = k.get('sprite') if isinstance(k, dict) else k; n += 1
    return k.split(':')[-1]
TINTA = {'grass_block_top': (124, 189, 107), 'grass_block_side_overlay': (124, 189, 107), 'short_grass': (124, 189, 107), 'oak_leaves': (89, 174, 48), 'dark_oak_leaves': (89, 174, 48), 'spruce_leaves': (97, 153, 97), 'birch_leaves': (128, 167, 85), 'vine': (89, 174, 48), 'fern': (124, 189, 107)}
@lru_cache(None)
def textura(n):
    f = f'assets/minecraft/textures/{n}.png'
    if f not in NOMES: return np.full((16, 16, 4), (200, 0, 200, 255), np.uint8)
    im = np.array(Image.open(Z.open(f)).convert('RGBA'))[:16, :16].copy(); c = TINTA.get(n.split('/')[-1])
    if c: im[..., :3] = im[..., :3] * np.array(c) // 255
    return im
def _rot(ax, ay):
    a, b = np.radians(-ax), np.radians(-ay); ca, sa, cb, sb = np.cos(a), np.sin(a), np.cos(b), np.sin(b)
    return np.array([[cb, 0, sb], [0, 1, 0], [-sb, 0, cb]]) @ np.array([[1, 0, 0], [0, ca, -sa], [0, sa, ca]])
def _bate(w, p):
    if 'OR' in w: return any(_bate(x, p) for x in w['OR'])
    if 'AND' in w: return all(_bate(x, p) for x in w['AND'])
    return all(p.get(a, 'false') in str(b).split('|') for a, b in w.items())
CORES = {'red': (160, 39, 34), 'blue': (53, 57, 157), 'white': (233, 236, 236), 'cyan': (21, 137, 145), 'brown': (114, 71, 40), 'green': (84, 109, 27), 'yellow': (248, 197, 39), 'light_blue': (58, 175, 217), 'gray': (62, 68, 71), 'orange': (240, 118, 19)}
def _solido(cor, caixas):
    t = np.zeros((16, 16, 4), np.uint8); t[...] = (*cor, 255); t[::4, :, :3] = np.array(cor) * .86; f = lambda: {k: {'uv': [0, 0, 16, 16], 'texture': '#0'} for k in DIR}
    return R.quads_mc({'textures': {'0': 'x'}, 'elements': [{'from': a, 'to': b, 'faces': f()} for a, b in caixas]}, t)
@lru_cache(None)
def quads(s):
    n, p = sep(s)
    if n in ('air', 'cave_air'): return []
    if n == 'water': return _solido((52, 92, 190), [([0, 0, 0], [16, 14, 16])])
    if n == 'lava': return _solido((235, 110, 20), [([0, 0, 0], [16, 14, 16])])
    cor = next((v for k, v in sorted(CORES.items(), key=lambda t: -len(t[0])) if n.startswith(k + '_')), (120, 80, 40))
    if n.endswith('_bed'): return _solido(cor, [([0, 3, 0], [16, 9, 16])])
    if n.endswith('_wall_banner'):
        f = p['facing']; cx = {'south': ([1, -14, 0], [15, 14, 2]), 'north': ([1, -14, 14], [15, 14, 16]), 'east': ([0, -14, 1], [2, 14, 15]), 'west': ([14, -14, 1], [16, 14, 15])}[f]; return _solido(cor, [cx])
    if n in ('chest', 'trapped_chest'): return _solido((150, 100, 40), [([1, 0, 1], [15, 14, 15])])
    if n == 'conduit': return _solido((190, 160, 120), [([5, 5, 5], [11, 11, 11])])
    if n == 'decorated_pot': return _solido((150, 85, 60), [([1, 0, 1], [15, 16, 15]), ([4, 16, 4], [12, 20, 12])])
    d = _j(f'assets/minecraft/blockstates/{n}.json'); pecas = []
    if 'variants' in d:
        for k, v in d['variants'].items():
            if all(p.get(a, None) in (b, None) for a, b in (x.split('=') for x in filter(None, k.split(',')))): pecas = [v]; break
    else: pecas = [m['apply'] for m in d['multipart'] if 'when' not in m or _bate(m['when'], p)]
    q = []
    for v in pecas:
        v = v[0] if isinstance(v, list) else v; t, el = modelo(v['model']); M = np.eye(4); r = _rot(v.get('x', 0), v.get('y', 0)); M[:3, :3] = r; M[:3, 3] = np.array([8, 8, 8]) - r @ np.array([8, 8, 8])
        for nome in {f['texture'] for e in el for f in e['faces'].values()}:
            sub = [{**e, 'faces': {a: {'uv': _uv(e, a), **f, 'texture': '#0'} for a, f in e['faces'].items() if f['texture'] == nome}} for e in el if any(f['texture'] == nome for f in e['faces'].values())]
            q += R.quads_mc({'textures': {'0': 'x'}, 'elements': sub}, textura(_tex(t, nome)), M)
    return q
