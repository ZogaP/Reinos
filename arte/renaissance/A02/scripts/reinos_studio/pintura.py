"""Pintura por face. Paleta restrita, luz de cima à esquerda, sem ruído: só faixas e agrupamentos de pixels."""
import math, random, zlib
import numpy as np
from .paleta import RAMPAS

PADRAO = {  # rampa -> (padrão, tom de base)
    'aco': ('metal', 3), 'aco_velho': ('metal', 3), 'ferro': ('metal', 2.6), 'bronze': ('metal', 3), 'ouro': ('metal', 3),
    'prata': ('metal', 3), 'mare': ('metal', 2.6), 'abissal': ('metal', 2.6),
    'couro': ('couro', 2.6), 'carvalho': ('madeira', 2.7), 'ancestral': ('madeira', 3), 'casca': ('casca', 2.6),
    'pano_azul': ('pano', 2.6), 'pano_verm': ('pano', 2.4), 'pano_cru': ('pano', 3), 'vazio': ('chapado', 1),
    'rubi': ('gema', 2.6), 'safira': ('gema', 2.6), 'cristal': ('gema', 2.7), 'agua': ('gema', 2.7), 'lua': ('gema', 2.7),
    'brasa': ('gema', 3), 'pedra': ('pedra', 2.8), 'basalto': ('pedra', 2.6), 'folha': ('folha', 2.7), 'musgo': ('musgo', 2.8),
    'coral': ('coral', 2.7), 'perola': ('perola', 3), 'concha': ('concha', 3), 'flor': ('pano', 3), 'pelo': ('pelo', 2.6), 'pele': ('chapado', 3),
}

def _corridas(rng, n, op, mi, ma):
    v = []
    ult = None
    while len(v) < n:
        x = rng.choice([o for o in op if o != ult] or op)
        v += [x] * rng.randint(mi, ma)
        ult = x
    return np.array(v[:n], float)

def _luz(e, f):
    O, U, V, N = e.quad(f)
    esq = -1.0 if N[2] >= -0.3 else 1.0
    up = 1.25 * N[1] + 0.55 * N[0] * esq * (1 if abs(N[2]) > 0.3 else 0)
    if abs(N[0]) > 0.75 and abs(N[1]) < 0.5:
        up -= 0.7
    return up, np.array([0.6 * esq, 1.0, 0.0])

def _borda(e, f, W, H, forca=1.0):
    """Aresta viva: +1 nos lados voltados para a luz, -1 nos opostos."""
    O, U, V, N = e.quad(f)
    d = _luz(e, f)[1]
    u, v = U / (np.linalg.norm(U) or 1), V / (np.linalg.norm(V) or 1)
    B = np.zeros((H, W))
    def lado(sl, k, dirv):
        p = float(dirv @ d)
        B[sl] += forca * (1 if p > 0.35 else -1 if p < -0.35 else 0) * k
    if W >= 3:
        lado(np.s_[:, 0], 1, -u); lado(np.s_[:, -1], 1, u)
    elif W == 2:
        lado(np.s_[:, 1], 1, u)
    if H >= 3:
        lado(np.s_[0, :], 1, -v); lado(np.s_[-1, :], 1, v)
    return np.clip(B, -1, 1)

def _padrao(nome, e, f, W, H, rng):
    T = np.zeros((H, W))
    longo_v = H >= W
    n, m = (H, W) if longo_v else (W, H)
    def ori(a):  # a: (n ao longo, m através)
        return a if longo_v else a.T
    yy, xx = np.mgrid[0:H, 0:W]
    if nome == 'chapado':
        return T, 0.0
    if nome == 'metal':
        c = _corridas(rng, n, [0, 0, 1, 0, -1], 2, 5)
        T = ori(np.repeat(c[:, None], m, 1)) * 0.75
        if min(W, H) >= 5:  # reflexo diagonal em chapas largas
            d = (xx + yy) - (W + H) * 0.38
            T += np.where(np.abs(d) < 1.1, 1, 0)
        return T, 1.0
    if nome == 'lamina':
        c = _corridas(rng, n, [0, 1, 0, 0, -1], 3, 7)
        T = ori(np.repeat(c[:, None], m, 1)) * 0.6
        if m >= 2:
            meio = m / 2
            col = np.arange(m)
            meia = np.where(col < meio, 0.7, -0.8)
            fio = np.zeros(m)
            if m >= 4:
                fio[0], fio[-1] = 1, 1.2
            T += ori(np.repeat((meia + fio)[None, :], n, 0))
        return T, 0.0
    if nome == 'ponta':  # faceta limpa: um tom por aresta, vértice brilhante
        O, U, V, N = e.quad(f)
        if abs(N[2]) < 0.3: return T + 0.4, 0.0
        X = O[0] + (xx + .5) / W * U[0] + (yy + .5) / H * V[0] - e.o.get('eixo', 8)
        if N[2] < 0: X = -X
        return np.where(X < -0.2, 0.7, np.where(X > 0.2, -0.8, 0.9)), 0.0
    if nome == 'gume':  # metade clara / metade escura pelo eixo do objeto, como nas pontas facetadas
        O, U, V, N = e.quad(f)
        X = O[0] + (xx + .5) / W * U[0] + (yy + .5) / H * V[0] - e.o.get('eixo', 8)
        if N[2] < -0.3: X = -X
        c = _corridas(rng, n, [0, 1, 0, 0, -1], 3, 7)
        T = ori(np.repeat(c[:, None], m, 1)) * 0.35
        lat = abs(N[2]) < 0.3
        return T + (0 if lat else np.where(X < -0.2, 0.7, np.where(X > 0.2, -0.8, 0))), 0.0
    if nome in ('madeira', 'casca'):
        k = np.zeros((n, m))
        for j in range(m):
            k[:, j] = _corridas(rng, n, [0, 0, -1, 1, 0], 3, 8)
        if n >= 9 and m >= 2 and nome == 'madeira':
            p = rng.randrange(2, n - 3); k[p, rng.randrange(m)] = -2
        if min(W, H) <= 4 and f in ('up', 'down') and n < 6:  # topo: anéis
            r = np.maximum(np.abs(xx - (W - 1) / 2), np.abs(yy - (H - 1) / 2))
            return np.where(r.astype(int) % 2 == 0, 1.0, 0.0), 0.0
        return ori(k) * (1.3 if nome == 'casca' else 0.9), 0.7
    if nome == 'couro':  # tiras enroladas na diagonal
        s = 1 if f in ('south', 'west', 'north', 'east') else 0
        a = (yy + (xx // 2) * s) % 3
        return np.where(a == 0, 1.0, np.where(a == 2, -1.0, 0.0)), 0.0
    if nome == 'cinta':  # enrolado em anéis de 2 px
        return np.where((yy // 2) % 2 == 0, 0.8, -0.6) + (np.where(xx < W / 2, 0.4, -0.5) if W > 1 else 0), 0.0
    if nome == 'pano':
        k = np.zeros((n, m))
        for j in range(m):
            k[:, j] = (0.8 if j % 3 == 0 else -0.6 if j % 3 == 2 else 0)
        c = _corridas(rng, n, [0, 0, 0.6, -0.4], 3, 6)
        return ori(k + c[:, None] * 0.6), 0.6
    if nome == 'gema':
        d = (xx + 0.5) / W + (yy + 0.5) / H
        T = np.where(d < 0.65, 1.5, np.where(d < 1.05, 0.5, np.where(d < 1.5, -0.5, -1.4)))
        if W >= 3 and H >= 3:
            T[min(1, H - 1), min(1, W - 1)] = 2.4
        return T, 0.0
    if nome == 'pedra':
        for _ in range(max(1, W * H // 11)):
            w, h = rng.randint(1, 3), rng.randint(1, 2)
            x, y = rng.randrange(max(1, W)), rng.randrange(max(1, H))
            s = rng.choice((-1, -1, 1))
            T[y:y + h, x:x + w] = s
        return T * 0.9, 1.0
    if nome == 'folha':
        meio = (W - 1) / 2
        T = np.where(np.abs(xx - meio) < 0.6, 1.0, 0)
        T += np.where(((yy + np.abs(xx - meio).astype(int)) % 3 == 0) & (np.abs(xx - meio) >= 0.6), -0.9, 0)
        T += np.where(xx < meio, 0.4, -0.4)
        return T, 0.0
    if nome in ('musgo', 'pelo'):
        for _ in range(max(1, W * H // 7)):
            x, y = rng.randrange(W), rng.randrange(H)
            s = rng.choice((-1, 1, -1, 1, 0.8))
            if nome == 'musgo':
                T[y:y + rng.randint(1, 2), x:x + rng.randint(1, 3)] = s
            else:
                T[y:y + rng.randint(2, 4), x:x + 1] = s
        return T, 0.6
    if nome == 'coral':  # clareia para a ponta, poros espaçados
        O, U, V, N = e.quad(f)
        T = np.linspace(0.9, -0.9, H)[:, None] * np.ones((1, W)) if abs(V[1]) > abs(U[1]) else T
        for _ in range(W * H // 12):
            T[rng.randrange(H), rng.randrange(W)] -= 1.2
        return T, 0.5
    if nome == 'perola':
        d = np.hypot((xx + 0.5) / W - 0.35, (yy + 0.5) / H - 0.3)
        return np.where(d < 0.2, 2, np.where(d < 0.45, 0.6, np.where(d < 0.7, -0.4, -1.3))), 0.0
    if nome == 'concha':
        return ori(np.repeat(np.where(np.arange(m) % 2 == 0, 0.8, -0.8)[None, :], n, 0)) + np.linspace(0.6, -0.6, H)[:, None], 0.0
    if nome == 'escama':
        T = np.where((yy % 3 == 2) & ((xx + (yy // 3) * 1) % 2 == 0), -1.2, 0) + np.where(yy % 3 == 0, 0.7, 0)
        return T, 0.4
    if nome == 'fluxo':  # núcleo luminoso com gradiente ao longo do comprimento
        g = np.linspace(1.6, -1.2, n)
        return ori(np.repeat(np.round(g)[:, None], m, 1)), 0.0
    raise KeyError(nome)

def pintar(e, f, modelo):
    w, h = e.tam(f)
    W, H = max(1, math.ceil(w - 1e-6)), max(1, math.ceil(h - 1e-6))
    mat = e.o.get('faces', {}).get(f, e.mat)
    ramp, _, pad = mat.partition(':')
    pad, _, base = pad.partition('@')
    p0, b0 = PADRAO[ramp]
    pad = pad or p0
    base = float(base) if base else b0
    eixo = 'z' if f in ('north', 'south') else 'x' if f in ('east', 'west') else 'y'
    rng = random.Random(zlib.crc32(f"{modelo.meta.get('semente', modelo.id)}|{e.o.get('sem_id', e.nome)}|{eixo}".encode()))
    T, fb = _padrao(pad, e, f, W, H, rng)
    if e.o.get('borda') is not None:
        fb = e.o['borda']
    luz = 0 if e.brilho else round(_luz(e, f)[0] * 1.6) / 2
    T = base + T + _borda(e, f, W, H, fb) + luz + e.o.get('tom', 0)
    if e.o.get('grad'):  # clareia (ou escurece) ao longo do eixo Y do modelo: (y0, y1, tom0, tom1)
        y0, y1, a, b = e.o['grad']
        O, U, V, N = e.quad(f)
        yy, xx = np.mgrid[0:H, 0:W]
        Y = O[1] + (xx + .5) / W * U[1] + (yy + .5) / H * V[1]
        T = T + np.round(np.clip((Y - y0) / (y1 - y0), 0, 1) * (b - a) + a)
    I = np.clip(np.floor(T + 0.5), 0, 5).astype(int)
    im = np.array(RAMPAS[ramp], np.uint8)[I]
    px = e.o.get('px', {})
    d = px.get(f) or px.get('*') or (px.get('frente') if f in ('south', 'north') else None) or (px.get('lados') if f in ('east', 'west') else None)
    if d:
        linhas, mapa = d
        oy, ox = (H - len(linhas)) // 2, (W - max(map(len, linhas))) // 2
        for y, l in enumerate(linhas):
            for x, c in enumerate(l):
                Y, X = y + oy, x + ox
                if c == '.' or not (0 <= Y < H and 0 <= X < W):
                    continue
                if c == ' ':
                    im[Y, X] = 0
                elif c in mapa:  # o mapa tem prioridade sobre dígitos
                    r, t = mapa[c]
                    im[Y, X] = RAMPAS[r][t]
                elif c.isdigit():
                    im[Y, X] = RAMPAS[ramp][int(c)]
    return im.astype(np.uint8)
