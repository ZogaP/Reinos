"""Núcleo: elementos cúbicos orientados, texturas pintadas por face, atlas.

Convenção: 1 unidade = 1 texel. Frente do objeto = face sul (+Z). Eixo longo = +Y. Centro em x = z = 8.
"""
import hashlib, math, zlib
import numpy as np
from .pintura import pintar

FACES = ('north', 'south', 'east', 'west', 'up', 'down')
# origem (canto superior esquerdo), direção U, direção V, normal — em fatores de meia-dimensão
BASE = {
    'north': ((1, 1, -1), (-1, 0, 0), (0, -1, 0), (0, 0, -1)),
    'south': ((-1, 1, 1), (1, 0, 0), (0, -1, 0), (0, 0, 1)),
    'east':  ((1, 1, 1), (0, 0, -1), (0, -1, 0), (1, 0, 0)),
    'west':  ((-1, 1, -1), (0, 0, 1), (0, -1, 0), (-1, 0, 0)),
    'up':    ((-1, 1, -1), (1, 0, 0), (0, 0, 1), (0, 1, 0)),
    'down':  ((-1, -1, 1), (1, 0, 0), (0, 0, -1), (0, -1, 0)),
}

def rot(rx=0, ry=0, rz=0):
    """Rz·Ry·Rx, a mesma ordem do cliente 26.3 e do Blockbench."""
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X

def euler(R):
    b = math.asin(max(-1, min(1, -R[2, 0])))
    if abs(math.cos(b)) > 1e-6:
        a, c = math.atan2(R[2, 1], R[2, 2]), math.atan2(R[1, 0], R[0, 0])
    else:
        a, c = math.atan2(-R[1, 2], R[1, 1]), 0.0
    return [round(math.degrees(v), 4) + 0.0 for v in (a, b, c)]

class Elem:
    def __init__(s, nome, c, dim, R, mat, grupo, **o):
        s.nome, s.c, s.dim, s.R = nome, np.array(c, float), np.array(dim, float), R
        s.dim0 = s.dim.copy()  # medida de projeto; `dim` pode ganhar centésimos no desempate de coplanares
        s.mat, s.grupo, s.o = mat, grupo, o
        s.brilho = o.get('brilho', 0)
        s.osso = o.get('osso')
        s.faces = {}

    def tam(s, f):
        x, y, z = s.dim0
        return {'north': (x, y), 'south': (x, y), 'east': (z, y), 'west': (z, y), 'up': (x, z), 'down': (x, z)}[f]

    def quad(s, f):
        o, u, v, n = (np.array(k, float) for k in BASE[f])
        h = s.dim / 2
        O = s.c + s.R @ (o * h)
        return O, s.R @ (u * s.dim), s.R @ (v * s.dim), s.R @ n

    def dentro(s, P, folga=0.0):
        L = (P - s.c) @ s.R
        return np.all(np.abs(L) <= s.dim / 2 + folga, axis=-1)

class Osso:
    def __init__(s, nome, pivo, pai=None, papel=''):
        s.nome, s.pivo, s.pai, s.papel = nome, list(map(float, pivo)), pai, papel

class Modelo:
    """Lista de elementos com pilha de transformações e grupo corrente."""
    def __init__(s, id, **meta):
        s.id, s.meta, s.el, s.ossos = id, meta, [], []
        s._T = [(np.eye(3), np.zeros(3))]
        s._g, s._osso = 'corpo', None
        s.animacoes = {}

    # -- contexto
    def grupo(s, g):
        s._g = g
        return s

    def osso(s, nome, pivo, pai=None, papel=''):
        s.ossos.append(Osso(nome, pivo, pai, papel))
        s._osso, s._g = nome, nome
        return s

    def giro(s, rx=0, ry=0, rz=0, em=(8, 8, 8), mover=(0, 0, 0)):
        m = s
        class C:
            def __enter__(_):
                R0, t0 = m._T[-1]
                R1, o = rot(rx, ry, rz), np.array(em, float)
                t1 = o - R1 @ o + np.array(mover, float)
                m._T.append((R0 @ R1, R0 @ t1 + t0))
            def __exit__(_, *a):
                m._T.pop()
        return C()

    # -- formas
    def caixa(s, nome, a, b, mat, r=(0, 0, 0), em=None, **o):
        a, b = np.minimum(a, b).astype(float), np.maximum(a, b).astype(float)
        c = (a + b) / 2
        R1 = rot(*r)
        if em is not None:
            c = np.array(em, float) + R1 @ (c - np.array(em, float))
        R0, t0 = s._T[-1]
        e = Elem(nome, R0 @ c + t0, b - a, R0 @ R1, mat, s._g, osso=s._osso, **o)
        s.el.append(e)
        return e

    def cx(s, nome, c, dim, mat, r=(0, 0, 0), **o):
        c, d = np.array(c, float), np.array(dim, float) / 2
        return s.caixa(nome, c - d, c + d, mat, r, **o)

    def espelho(s, fn, eixo=8):
        """Executa fn(lado) para -1 e +1; fn posiciona em x = eixo + lado·d."""
        for l in (-1, 1):
            fn(l)

    def segmento(s, nome, p, q, larg, prof, mat, z=8, sobra=0.0, **o):
        """Caixa alongada entre dois pontos do plano XY (eixo longo = +Y local)."""
        p, q = np.array(p, float), np.array(q, float)
        d = q - p
        L = math.hypot(*d)
        ang = -math.degrees(math.atan2(d[0], d[1]))
        c = (p + q) / 2
        return s.cx(nome, (c[0], c[1], z), (larg, L + sobra * 2, prof), mat, (0, 0, ang), **o)

    def curva(s, nome, pts, largs, prof, mat, z=8, sobra=0.35, **o):
        """Cadeia de segmentos; larguras por segmento. Profundidade alterna 0,02 para não haver faces coplanares."""
        for i, (p, q) in enumerate(zip(pts, pts[1:])):
            w = largs[i] if isinstance(largs, (list, tuple)) else largs
            pr = prof[i] if isinstance(prof, (list, tuple)) else prof
            m = mat[i] if isinstance(mat, (list, tuple)) else mat
            s.segmento(f'{nome}_{i+1}', p, q, w, pr - (0.04 if i % 2 else 0), m, z, sobra, **o)

    def losango(s, nome, c, lado, prof, mat, **o):
        """Quadrado girado 45° no plano frontal."""
        return s.cx(nome, c, (lado, lado, prof), mat, (0, 0, 45), **o)

    # -- acabamento
    def fechar(s):
        """Remove faces encobertas, pinta o resto e monta o atlas."""
        s.removidas = 0
        s._desempatar()
        for e in s.el:
            for f in FACES:
                w, h = e.tam(f)
                if w < 1e-6 or h < 1e-6:
                    continue
                if f in e.o.get('sem', ()):
                    continue
                O, U, V, N = e.quad(f)
                k = np.linspace(0.04, 0.96, 7)
                P = O + k[:, None, None] * U + k[None, :, None] * V + N * 0.012
                cob = np.zeros((7, 7), bool)
                for q in s.el:
                    if q is not e and min(q.dim) > 1e-6 and q.osso == e.osso and not q.o.get('vazado'):
                        cob |= q.dentro(P)
                if cob.all():
                    s.removidas += 1
                    continue
                e.faces[f] = {'img': pintar(e, f, s)}
        s._atlas()
        return s

    def _desempatar(s):
        """Faces coplanares sobrepostas cintilam no jogo: afasta uma delas 0,015 por passada."""
        k = np.linspace(.1, .9, 6)
        ex = {'n': 2, 's': 2, 'e': 0, 'w': 0, 'u': 1, 'd': 1}
        for _ in range(8):
            F = []
            for i, e in enumerate(s.el):
                for f in FACES:
                    if min(e.tam(f)) > 1e-6: F.append((i, f, *e.quad(f)))
            N = np.array([q[5] for q in F]); C = np.array([q[2] for q in F]); feito = set()
            iguais = (N @ N.T > .9995) & (np.abs(N @ C.T - np.sum(N * C, 1)[:, None]) < .008)
            for a, b in zip(*np.where(np.triu(iguais, 1))):
                (i, f1, O1, U1, V1, _), (j, f2, O2, U2, V2, _) = F[a], F[b]
                if i == j or s.el[i].osso != s.el[j].osso or (j, ex[f2[0]]) in feito: continue
                D = (O1 + k[:, None, None] * U1 + k[None, :, None] * V1).reshape(-1, 3) - O2
                u, v = D @ U2 / (U2 @ U2), D @ V2 / (V2 @ V2)
                if ((u > .02) & (u < .98) & (v > .02) & (v < .98)).mean() > .04:
                    s.el[j].dim[ex[f2[0]]] += .03; feito.add((j, ex[f2[0]]))
            if not feito: break

    def _atlas(s):
        ims = {}
        for e in s.el:
            for f, d in e.faces.items():
                k = (d['img'].shape, d['img'].tobytes())
                ims.setdefault(k, []).append(d)
        ordem = sorted(ims.items(), key=lambda t: (-t[0][0][0], -t[0][0][1]))
        area = sum(k[0][0] * k[0][1] for k in ims)
        T = 16
        while T * T < area:
            T *= 2
        while True:
            x = y = alt = 0
            pos, ok = [], True
            for (sh, _), _d in ordem:
                h, w = sh[:2]
                if w > T:
                    ok = False; break
                if x + w > T:
                    x, y, alt = 0, y + alt, 0
                if y + h > T:
                    ok = False; break
                pos.append((x, y)); x += w; alt = max(alt, h)
            if ok:
                break
            T *= 2
        A = np.zeros((T, T, 4), np.uint8)
        for (k, ds), (x, y) in zip(ordem, pos):
            im = ds[0]['img']
            A[y:y + im.shape[0], x:x + im.shape[1]] = im
            for d in ds:
                d['pos'] = (x, y)
        s.tex, s.T = A, T
        for e in s.el:
            for f, d in e.faces.items():
                w, h = e.tam(f)
                x, y = d['pos']
                d['uv'] = [x, y, round(x + w, 4), round(y + h, 4)]

    def limites(s):
        P = []
        for e in s.el:
            for f in ('north', 'south'):
                O, U, V, _ = e.quad(f)
                P += [O, O + U, O + V, O + U + V]
        P = np.array(P)
        return P.min(0), P.max(0)

def semente(*a):
    return zlib.crc32('|'.join(map(str, a)).encode())
