"""Jogador (modelo clássico 64x64) e item na mão, com a mesma cadeia de matrizes do cliente."""
import numpy as np
from PIL import Image
from .nucleo import rot
from .exibicao import Rxyz
from .render import quads_mc

def _t(x, y, z): M = np.eye(4); M[:3, 3] = (x, y, z); return M
def _r(R): M = np.eye(4); M[:3, :3] = R; return M
def _s(k): return np.diag([k, k, k, 1.0]) if np.isscalar(k) else np.diag([*k, 1.0])
MUNDO = np.array([[-1, 0, 0, 0], [0, -1, 0, 24], [0, 0, 1, 0], [0, 0, 0, 1.0]])  # modelo (y para baixo) -> y para cima

# parte: (pivô, origem da caixa, dimensões, uv base, uv camada)
PARTES = {
    'cabeca': ((0, 0, 0), (-4, -8, -4), (8, 8, 8), (0, 0), (32, 0)), 'corpo': ((0, 0, 0), (-4, 0, -2), (8, 12, 4), (16, 16), (16, 32)),
    'braco_d': ((-5, 2, 0), (-3, -2, -2), (4, 12, 4), (40, 16), (40, 32)), 'braco_e': ((5, 2, 0), (-1, -2, -2), (4, 12, 4), (32, 48), (48, 48)),
    'perna_d': ((-1.9, 12, 0), (-2, 0, -2), (4, 12, 4), (0, 16), (0, 32)), 'perna_e': ((1.9, 12, 0), (-2, 0, -2), (4, 12, 4), (16, 48), (0, 48)),
}

def caixa_skin(M, o, d, uv, tex, inf=0.0, espelho=False, esc=1):
    """Quads com o desdobramento padrão de caixa da skin."""
    x, y, z = o; w, h, p = d; u, v = uv; out = []
    x0, y0, z0, x1, y1, z1 = x - inf, y - inf, z - inf, x + w + inf, y + h + inf, z + p + inf
    # canto sup. esq., direção u, direção v (y do modelo cresce para baixo)
    F = {'frente': ((x0, y0, z0), (x1, y0, z0), (x0, y1, z0), (u + p, v + p, w, h)), 'costas': ((x1, y0, z1), (x0, y0, z1), (x1, y1, z1), (u + 2 * p + w, v + p, w, h)),
         'dir': ((x0, y0, z1), (x0, y0, z0), (x0, y1, z1), (u, v + p, p, h)), 'esq': ((x1, y0, z0), (x1, y0, z1), (x1, y1, z0), (u + p + w, v + p, p, h)),
         'topo': ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0), (u + p, v, w, p)), 'base': ((x0, y1, z1), (x1, y1, z1), (x0, y1, z0), (u + p + w, v, w, p))}
    n = {'frente': (0, 0, -1), 'costas': (0, 0, 1), 'dir': (-1, 0, 0), 'esq': (1, 0, 0), 'topo': (0, -1, 0), 'base': (0, 1, 0)}
    for f, (a, b, c, (tu, tv, tw, th)) in F.items():
        a, b, c = (np.array(k, float) for k in (a, b, c)); L = M[:3, :3]
        uvr = [tu, tv, tu + tw, tv + th]
        if espelho: uvr = [tu + tw - 1e-3, tv, tu, tv + th]
        N = L @ np.array(n[f], float)
        out.append((L @ a + M[:3, 3], L @ (b - a), L @ (c - a), N / np.linalg.norm(N), tex, [k * esc for k in uvr], 0))
    return out

def poses(pose):
    """Rotações (graus) por parte: idle segurando, mirando arco, andando."""
    p = {k: (0, 0, 0) for k in PARTES}
    if pose == 'segurar': p.update(braco_d=(-18, 0, 0), braco_e=(4, 0, 0), perna_d=(6, 0, 0), perna_e=(-6, 0, 0))
    if pose == 'arco': p.update(braco_d=(-90, -5.7, 0), braco_e=(-90, 28.6, 0))
    if pose == 'escudo': p.update(braco_e=(-18, 0, 0), braco_d=(4, 0, 0))
    return p

def matriz_parte(nome, ang):
    pv = PARTES[nome][0]
    return MUNDO @ _t(*pv) @ _r(rot(*ang))

def jogador(skin, pose='segurar', item=None, mao='d', camada=True):
    """item = (json, textura RGBA); usa o display de terceira pessoa do próprio JSON."""
    tex = np.array(Image.open(skin).convert('RGBA')) if not isinstance(skin, np.ndarray) else skin
    P = poses(pose); q = []
    for n, (pv, o, d, uv, uv2) in PARTES.items():
        M = matriz_parte(n, P[n]); q += caixa_skin(M, o, d, uv, tex)
        if camada: q += caixa_skin(M, o, d, uv2, tex, .5 if n == 'cabeca' else .25)
    if item: q += item_na_mao(item, P, mao)
    return q

def item_na_mao(item, P, mao='d', so_matriz=False):
    j, t = item; esq = mao == 'e'
    d = j['display']['thirdperson_lefthand' if esq else 'thirdperson_righthand']
    r, tr, s = d['rotation'], d['translation'], d['scale']
    if esq: r, tr = [r[0], -r[1], -r[2]], [-tr[0], tr[1], tr[2]]
    M = matriz_parte('braco_' + mao, P['braco_' + mao]) @ _r(rot(-90)) @ _r(rot(0, 180)) @ _t(-1 if esq else 1, 2, -10) @ _t(*tr) @ _r(Rxyz(*r)) @ _s(s) @ _t(-8, -8, -8)
    return M if so_matriz else quads_mc(j, t, M)

def item_na_cabeca(item, P, so_matriz=False):
    """Mesma cadeia do CustomHeadLayer: sobe 4 px, gira 180° e escala 0,625."""
    j, t = item; d = j['display']['head']
    M = matriz_parte('cabeca', P['cabeca']) @ _t(0, -4, 0) @ _r(rot(0, 180)) @ _s((.625, -.625, -.625)) @ _t(*d['translation']) @ _r(Rxyz(*d['rotation'])) @ _s(d['scale']) @ _t(-8, -8, -8)
    return M if so_matriz else quads_mc(j, t, M)
