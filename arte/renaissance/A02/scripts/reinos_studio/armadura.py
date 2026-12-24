"""Conjuntos de armadura: texturas de equipamento vanilla (64x32) pintadas por face + elmo 3D como item de cabeça.
Cada face é um desenho em texto. Dígitos 0-5 = rampa principal; a-f = segunda rampa; A-F = terceira; '.' = vazio.
Metade esquerda é escrita e espelhada (`<`), garantindo simetria."""
import numpy as np
from .paleta import RAMPAS

def _px(ch, r):
    if ch in '. ': return (0, 0, 0, 0)
    if ch.isdigit(): return RAMPAS[r[0]][int(ch)]
    i = 'abcdef'.find(ch)
    return RAMPAS[r[1]][i] if i >= 0 else RAMPAS[r[2]]['ABCDEF'.find(ch)]

def _face(img, x, y, linhas, r, larg):
    for j, l in enumerate(linhas):
        if len(l) * 2 == larg: l = l + l[::-1]
        assert len(l) == larg, (l, larg)
        for i, ch in enumerate(l): img[y + j, x + i] = _px(ch, r)

def _sombra(img, x, y, w, h):
    """Luz da esquerda: escurece a metade direita da peça em um passo discreto, sem gradiente."""
    a = img[y:y + h, x + w // 2:x + w]; a[..., :3] = (a[..., :3] * .93).astype(np.uint8)

def camada(partes, rampas):
    """partes: {'cabeca'|'corpo'|'braco'|'perna': {'frente','costas','lado','dentro','topo'}: linhas}."""
    U = {'cabeca': ((0, 0), (8, 8, 8)), 'corpo': ((16, 16), (8, 12, 4)), 'braco': ((40, 16), (4, 12, 4)), 'perna': ((0, 16), (4, 12, 4))}
    img = np.zeros((32, 64, 4), np.uint8)
    for p, F in partes.items():
        (u, v), (w, h, d) = U[p]
        pos = {'lado': (u, v + d, d), 'frente': (u + d, v + d, w), 'dentro': (u + d + w, v + d, d), 'costas': (u + 2 * d + w, v + d, w), 'topo': (u + d, v, w), 'base': (u + d + w, v, w)}
        F = dict(F); F.setdefault('costas', F.get('frente')); F.setdefault('dentro', F.get('lado'))
        for f, (x, y, larg) in pos.items():
            if F.get(f):
                _face(img, x, y, F[f], rampas, larg)
                if f in ('frente', 'costas'): _sombra(img, x, y, larg, len(F[f]))
    return img

def vestir(q, P, peitoral=None, calca=None, pecas=('peito', 'pernas', 'botas')):
    """Acrescenta as caixas de armadura a uma lista de quads do boneco, com as mesmas dilatações do cliente."""
    from .boneco import caixa_skin, matriz_parte, PARTES
    U = {'corpo': (16, 16), 'braco_d': (40, 16), 'braco_e': (40, 16), 'perna_d': (0, 16), 'perna_e': (0, 16)}
    def poe(n, tex, inf, faixa=None):
        _, o, d, *_ = PARTES[n]; t = tex
        if faixa:
            t = tex.copy(); u, v = U[n]
            t[v + 4 + faixa[0]:v + 4 + faixa[1], u:u + 16] = 0
            if faixa[0] == 0: t[v:v + 4, u:u + 16] = 0
        q.extend(caixa_skin(matriz_parte(n, P[n]), o, d, U[n], t, inf, n.endswith('_e')))
    if calca is not None and 'pernas' in pecas:
        for n in ('corpo', 'perna_d', 'perna_e'): poe(n, calca, .51 if n == 'corpo' else .5)
    if peitoral is not None:
        if 'peito' in pecas:
            for n in ('corpo', 'braco_d', 'braco_e'): poe(n, peitoral, 1.0)
        if 'botas' in pecas:
            for n in ('perna_d', 'perna_e'): poe(n, peitoral, 1.0 if n == 'perna_d' else .99)
    return q
