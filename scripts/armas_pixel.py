#!/usr/bin/env python3
"""Armas raciais em pixel art 32x32 com peças em 3D (14 raças × 3 tiers; o arco do elfo continua vanilla).

Cada arma é desenhada como as do próprio jogo: um sprite que o Minecraft engrossa e vira 3D na mão
(item/handheld). O sprite tem o dobro da resolução do vanilla, sombreado com variação de cor (sombra puxa
para o azul, luz para o amarelo), contorno escuro da cor da peça e brilho na lâmina.
Por cima vai um segundo modelo com peças em 3D de verdade (gemas e pomos) que saltam dos dois lados da
lâmina; no tier III a gema emite luz. Os dois modelos se juntam na definição do item (minecraft:composite).

Tiers: o I é a arma simples, o II ganha guarda trabalhada, detalhes em acento e incrustações, o III a forma
mais imponente, runas que brilham e gema.

Desenho: cada peça é uma forma no eixo da arma: u vai do pomo (0) à ponta (~37) na diagonal do sprite,
v é o lado (negativo = acima/esquerda, de onde vem a luz).

Uso: python3 scripts/armas_pixel.py [--previa /tmp/armas.png]
"""
from pathlib import Path
import colorsys, io, json, math, sys, zipfile
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from armas_racas import PALETA  # noqa: E402  (metal, cabo, acento, gema por raça e tier)

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
S = 32
R2 = math.sqrt(2)

# ------------------------------------------------------------------ formas no eixo (u, v)

def R(u0, u1, v0, v1): return lambda u, v: u0 <= u <= u1 and v0 <= v <= v1
def E(uc, vc, ru, rv): return lambda u, v: ((u - uc) / ru) ** 2 + ((v - vc) / rv) ** 2 <= 1
def T(u0, u1, a0, b0, a1, b1):
    def f(u, v):
        if not u0 <= u <= u1: return False
        t = (u - u0) / (u1 - u0); return a0 + (a1 - a0) * t <= v <= b0 + (b1 - b0) * t
    return f
def P(*pts):
    def f(u, v):
        dentro, n = False, len(pts)
        for i in range(n):
            (u1, v1), (u2, v2) = pts[i], pts[(i + 1) % n]
            if (v1 > v) != (v2 > v) and u < (u2 - u1) * (v - v1) / (v2 - v1) + u1: dentro = not dentro
        return dentro
    return f
def C(u0, u1, centro, meia):
    """Lâmina curva: centro(u) e meia-largura(u) como funções."""
    return lambda u, v: u0 <= u <= u1 and abs(v - centro(u)) <= meia(u)
def U(*fs): return lambda u, v: any(f(u, v) for f in fs)
def M(a, b): return lambda u, v: a(u, v) and not b(u, v)

# ------------------------------------------------------------------ cores

def rampa(rgb):
    """contorno, escuro, médio, claro, brilho — com desvio de matiz."""
    r, g, b = (c / 255 for c in rgb); h, s, v = colorsys.rgb_to_hsv(r, g, b)
    def tom(dv, ds, dh):
        hh = (h + dh) % 1.0
        return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(hh, max(0, min(1, s + ds)), max(0, min(1, v * dv))))
    frio = 0.03 if 0.1 < h < 0.6 else -0.03     # sombra puxa para o azul/roxo
    return [tom(0.32, 0.15, frio * 1.5), tom(0.66, 0.08, frio), (round(r * 255), round(g * 255), round(b * 255)),
            tom(1.22, -0.10, -frio * 0.6), tom(1.5, -0.35, -frio)]

def mistura(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

# ------------------------------------------------------------------ desenhos

def desenho(raca, t):
    """Lista de (forma, material, tipo); materiais: metal, cabo, acento, gema, brilho, couro, pedra.
    tipo: lamina (luz por lado e fio), solido, faixa (listras), gema, luz (sem sombra)."""
    p = []
    add = lambda f, mat, tipo='solido': p.append((f, mat, tipo))
    gemas = []   # (u, v, raio) das peças 3D
    if raca == 'humano':
        add(E(1.6, 0, 1.7, 1.7), 'acento')
        add(R(3, 8.6, -1.15, 1.15), 'couro', 'faixa')
        if t == 1: add(R(8.6, 10.4, -5.6, 5.6), 'metal')
        elif t == 2: add(U(R(8.6, 10.4, -6.2, 6.2), R(10.4, 11.9, -6.8, -5.2), R(10.4, 11.9, 5.2, 6.8)), 'acento')
        else: add(P((8.4, -7.6), (10.2, -9.2), (13.2, -7.4), (10.6, -2.2), (10.6, 2.2), (13.2, 7.4), (10.2, 9.2), (8.4, 7.6)), 'acento')
        larg = 2.2 if t < 3 else 2.5
        add(U(T(10.4, 33.5, -larg, larg, -1.6, 1.6), T(33.5, 37.2, -1.6, 1.6, 0, 0)), 'metal', 'lamina')
        if t == 1: add(R(12, 28, -.3, .3), 'metal', 'sulco')
        if t == 2: add(R(12, 29, -.3, .3), 'acento', 'luz')
        if t == 3: add(R(12, 31, -.35, .35), 'gema', 'luz'); gemas += [(9.6, 0, 1.4)]
        if t >= 2: add(E(1.6, 0, .9, .9), 'gema', 'gema'); gemas += [(1.6, 0, 1.2)]
    elif raca == 'anao':
        add(R(0, 26, -1.05, 1.05), 'cabo', 'faixa')
        add(U(R(3, 4.3, -1.4, 1.4), R(13, 14.3, -1.4, 1.4)), 'acento')
        g = 1.0 if t < 3 else 1.15
        cab = lambda f: (lambda u, v: f(27 + (u - 27) / g, v / g))
        add(cab(R(24.2, 29.8, 1.6, 6.8)), 'metal')                                         # martelo
        add(cab(R(23.6, 30.4, 6.8, 8.2)), 'acento' if t >= 2 else 'metal')                  # face de bater
        add(cab(P((24.6, -1.6), (29.4, -1.6), (28.2, -6.5), (27, -10.6))), 'metal', 'lamina')  # picareta
        add(cab(R(23.4, 30.6, -2, 2)), 'acento')                                            # colar
        if t >= 2: add(cab(U(R(26.4, 27.6, 2.4, 6.4), R(25, 29, 4, 4.9))), 'gema', 'luz')     # runa
        if t == 3: add(R(30.6, 34, -.9, .9), 'metal', 'lamina'); gemas += [(27, 0, 1.6)]
    elif raca == 'gnomo':
        add(R(0, 21, -.85, .85), 'cabo', 'faixa'); add(R(1, 7, -1.1, 1.1), 'couro', 'faixa')
        add(P((19.4, -10.2), (22.4, -11), (25, -3.4), (25, 3.4), (22.4, 11), (19.4, 10.2), (20.8, 3.4), (20.8, -3.4)), 'metal')
        add(R(20.6, 24.6, -1.7, 1.7), 'acento')
        mat = 'metal' if t == 1 else 'gema'
        add(T(24.6, 34.5 + t, -1.6, 1.6, 0, 0), mat, 'lamina')
        if t == 3:
            for (u0, v0) in ((21.5, -8), (22, 7.5), (27, -3.2), (27.5, 3)):
                add(T(u0, u0 + 3.2, v0 - .8, v0 + .8, v0, v0), 'gema', 'lamina')
            gemas += [(22.6, 0, 1.5)]
    elif raca == 'goblin':
        add(R(0, 9, -1.25, 1.25), 'couro', 'faixa'); add(R(0, 1.2, -.7, .7), 'metal')
        add(R(9, 10.6, -3.2, 3.2), 'metal')
        borda = 3.6 if t == 1 else 5
        dentes = [P((u, borda - .2), (u + .6, borda + 2.6), (u + 3, borda - .2)) for u in range(12, 27, 3)]
        add(U(P((10.6, -1.9), (30, -1.9), (33.2, -1.4), (29.5, borda), (10.6, borda)), *dentes), 'metal', 'lamina')
        if t == 1:
            for (u, v) in ((15, 0), (20, 2), (24, -0.4), (26.5, 2.4)): add(E(u, v, .7, .7), 'acento', 'solido')   # ferrugem
        if t >= 2:
            for u in range(12, 27, 3): add(E(u + .7, borda + 2.4, .6, .7), 'gema', 'luz')                     # veneno
        if t == 3: add(R(12, 28, -1, -.4), 'gema', 'luz'); gemas += [(9.8, 0, 1.2)]
    elif raca == 'elfo_sombrio':
        add(E(1.3, 0, 1.3, 1.3), 'gema', 'gema')
        add(R(2.6, 8.2, -.95, .95), 'couro', 'faixa')
        add(P((8, -4.6), (9.6, -4.6), (11.8, -6.4), (10.2, -1), (10.2, 1), (11.8, 6.4), (9.6, 4.6), (8, 4.6)), 'acento')
        fim = 30 if t < 3 else 33
        add(U(T(10.2, 19, -1.4, 1.4, -2.3, 2.3), T(19, fim, -2.3, 2.3, 0, 0)), 'metal', 'lamina')
        if t >= 2: add(T(11, fim - 1.5, -1.5, -1.0, -.3, 0), 'gema', 'luz')
        if t == 3: add(T(11, fim - 1.5, 1.0, 1.5, 0, .3), 'gema', 'luz'); gemas += [(1.3, 0, 1.3), (9.2, 0, 1.1)]
        else: gemas += [(1.3, 0, 1.1)]
    elif raca == 'fada':
        add(R(0, 25, -.8, .8), 'cabo', 'faixa')
        if t >= 2: add(P((18, .8), (21, 3.4), (22.5, 2.2), (20, .8)), 'acento'); add(P((14, -.8), (17, -3.4), (18.5, -2.2), (16, -.8)), 'acento')
        if t < 3:
            for (u, v, a, b) in ((31.6, 0, 2.2, 1.6), (29, 2.6, 1.6, 2.2), (29, -2.6, 1.6, 2.2), (26.8, 1.7, 1.4, 1.4), (26.8, -1.7, 1.4, 1.4)):
                add(E(u, v, a + (t - 1) * .4, b + (t - 1) * .4), 'acento')
            add(E(29, 0, 1.3, 1.3), 'gema', 'gema'); gemas += [(29, 0, 1.3)]
        else:
            add(P((29, -6.4), (30.1, -1.1), (35.6, 0), (30.1, 1.1), (29, 6.4), (27.9, 1.1), (22.6, 0), (27.9, -1.1)), 'gema', 'lamina')
            add(E(29, 0, 1.2, 1.2), 'brilho', 'luz')
            for (u, v) in ((24.5, -4.5), (33.5, 4.5), (25, 4.8)): add(E(u, v, .75, .75), 'brilho', 'luz')
            gemas += [(29, 0, 1.6)]
    elif raca == 'orc':
        add(R(0, 31, -1.15, 1.15), 'cabo', 'faixa'); add(R(2, 8, -1.35, 1.35), 'couro', 'faixa')
        k = 1.0 if t < 3 else 1.12
        cab = lambda pts: P(*[(18 + (u - 18) * k, v * k) for u, v in pts])
        add(cab([(18, 1.1), (27, 1.1), (29.5, 5), (31, 9), (27, 10), (23, 9.4), (19, 10), (16.5, 9), (18, 5)]), 'metal', 'lamina')
        if t >= 2: add(cab([(19, -1.1), (26, -1.1), (28, -4.5), (28.5, -7.4), (25, -6.8), (21, -7.4), (18, -4.5)]), 'metal', 'lamina')
        add(R(31, 34.5, -.75, .75), 'metal', 'lamina')
        if t >= 2: add(R(21.5, 23, 1.1, 8), 'acento')
        if t == 3:
            add(U(E(24.5, 5, 1.1, 1.1), E(24.5, -4, 1, 1)), 'gema', 'luz')
            for u in (20.5, 24.5, 28.5): add(P((u, 10.6), (u + 1, 9.6), (u + 2, 10.6)), 'metal', 'lamina')
            gemas += [(22.2, 0, 1.4)]
    elif raca == 'meio_gigante':
        if t == 1:
            add(R(0, 10, -1.35, 1.35), 'cabo', 'faixa')
            add(U(T(9, 31, -1.9, 1.9, -4.3, 4.3), E(31, 0, 3.2, 4.3)), 'cabo', 'veio')
            for (u, v) in ((17, -2.3), (21.5, 2.6), (26, -3.2), (29.5, 2.2), (32.5, -1)): add(E(u, v, .8, .8), 'metal')
        else:
            add(R(0, 22, -1.25, 1.25), 'cabo', 'faixa'); add(R(1.5, 7, -1.5, 1.5), 'couro', 'faixa')
            topo, larg = (33.5, 6) if t == 2 else (34.5, 6.6)
            add(R(20.5, topo, -larg, larg), 'pedra', 'pedra')
            add(U(R(20.5, 22, -larg - .4, larg + .4), R(topo - 1.5, topo, -larg - .4, larg + .4)), 'acento' if t == 3 else 'metal')
            if t == 3:
                add(U(R(24, 31, -3.6, -3), R(24, 31, 3, 3.6), R(24, 24.6, -3.6, 3.6), R(30.4, 31, -3.6, 3.6)), 'gema', 'luz')
                add(E(27.5, 0, 1.6, 1.6), 'gema', 'gema'); gemas += [(27.5, 0, 1.7)]
    elif raca == 'draconiano':
        add(R(0, 8, -1.05, 1.05), 'couro', 'faixa'); add(E(.9, 0, 1.2, 1.2), 'acento')
        add(P((8, -4.2), (10.2, -5.4), (9.8, -1), (9.8, 1), (10.2, 5.4), (8, 4.2)), 'acento')
        if t == 3:
            centro = lambda u: -0.007 * (u - 10) ** 2
            meia = lambda u: max(.3, 2.5 - .07 * (u - 10) + .55 * math.sin(u * 1.3))
        else:
            centro = lambda u: -0.008 * (u - 10) ** 2
            meia = lambda u: max(.3, 2.3 - .065 * (u - 10))
        add(C(9.8, 35, centro, meia), 'metal', 'lamina')
        if t >= 2: add(C(11, 31, lambda u: centro(u) + .2, lambda u: .32), 'gema', 'luz')
        if t >= 2:
            for u in (16, 21, 26): add(P((u, centro(u) - meia(u) + .2), (u + 1.6, centro(u) - meia(u) - 1.6), (u + 1.8, centro(u + 1.8) - meia(u + 1.8) + .2)), 'metal', 'lamina')
        gemas += [(9.1, 0, 1.2)] if t == 3 else []
    elif raca == 'morto_vivo':
        add(R(0, 28.5, -.9, .9), 'cabo', 'faixa' if t == 1 else 'osso')
        add(U(R(8, 10, -1.15, 1.15), R(18, 19.2, -1.15, 1.15)), 'couro', 'faixa')
        lam = P((26.5, -.9), (29.6, -.9), (30.2, -4), (28.6, -8.6), (25.6, -11.6), (21, -12.6), (23.6, -10.1), (25.6, -6.6), (26.1, -3))
        add(lam, 'metal', 'lamina')
        if t >= 2: add(P((24, -11.2), (26.8, -8.4), (28.2, -4.4), (27.6, -2.6), (27, -4.6), (25.7, -8.2), (23.2, -10.4)), 'gema', 'luz')
        if t == 3: add(E(28, 0, 1.7, 1.7), 'acento'); add(U(E(28.4, -.6, .5, .5), E(28.4, .6, .5, .5)), 'gema', 'luz'); gemas += [(28, 0, 1.5)]
    elif raca == 'tritao':
        add(R(0, 24, -.85, .85), 'cabo', 'faixa')
        add(R(23.5, 25.6, -5.6, 5.6), 'metal')
        for v0 in (-4.7, 0, 4.7):
            ext = 33 if v0 == 0 else 31
            add(U(R(25.6, ext, v0 - .85, v0 + .85), P((ext, v0 - 1.8), (ext + 3.4 - (0 if v0 == 0 else .6), v0), (ext, v0 + 1.8))), 'metal', 'lamina')
        if t >= 2: add(U(E(24.5, -5.8, .9, .9), E(24.5, 5.8, .9, .9), E(22.6, 0, 1, 1.4)), 'acento')
        if t == 3:
            for v0 in (-4.7, 0, 4.7): add(R(26, 30, v0 - .25, v0 + .25), 'gema', 'luz')
            add(E(24.5, 0, 1.3, 1.3), 'gema', 'gema'); gemas += [(24.5, 0, 1.4)]
    elif raca == 'licantropo':
        add(R(2, 11.5, -4.3, 4.3), 'couro', 'faixa')
        add(R(1.5, 4.5, -4.8, 4.8), 'metal'); add(R(11, 13.6, -4.9, 4.9), 'metal')
        for v0, fim in ((-3, 28 + t), (0, 30 + t), (3, 28 + t)):
            add(C(13.6, fim, lambda u, v0=v0: v0 + .011 * (u - 13.6) ** 2, lambda u, fim=fim: 1.35 * (1 - (u - 13.6) / (fim - 13.6)) + .2), 'metal', 'lamina')
        if t >= 2: add(U(E(12.3, -3, .6, .6), E(12.3, 0, .6, .6), E(12.3, 3, .6, .6)), 'acento')
        if t == 3: add(E(7.5, 0, 1.9, 1.9), 'gema', 'gema'); gemas += [(7.5, 0, 1.8)]
    elif raca == 'vampiro':
        add(E(1.3, 0, 1.3, 1.3), 'gema' if t >= 2 else 'acento', 'gema' if t >= 2 else 'solido')
        add(R(2.6, 8.3, -.8, .8), 'couro', 'faixa')
        add(P((2.4, 1.2), (3.2, 3.3), (5, 4.3), (7.5, 4.3), (9, 3.6), (9, 2.6), (7.5, 3.3), (5, 3.3), (3.8, 2.6), (3.3, 1.2)), 'acento')
        add(E(9.6, 0, 1.5, 3.9), 'acento')
        add(R(8.8, 9.9, -6.2, -1), 'acento')
        if t == 3: add(P((8.6, -6.2), (11.6, -8), (10.6, -5.6), (12.2, -5.8), (9.9, -3.6)), 'acento')
        add(U(R(10.6, 13, -1.1, 1.1), T(13, 37.3, -.9, .9, -.35, .35)), 'metal', 'lamina')
        if t >= 2: add(R(13, 30, -.18, .18), 'gema', 'luz')
        gemas += [(1.3, 0, 1.2)] if t >= 2 else []
    elif raca == 'mumia':
        add(R(0, 9, -1.05, 1.05), 'couro' if t == 1 else 'cabo', 'faixa'); add(E(.8, 0, 1.2, 1.2), 'acento')
        if t >= 2:
            for u in (2.5, 5, 7.5): add(R(u, u + .9, -1.2, 1.2), 'acento')
        add(R(9, 10.4, -2.3, 2.3), 'acento')
        add(U(R(10.4, 20, -1.4, 1.4), P((20, -1.4), (24, -1.8), (28.5, -.5), (31, 2.5), (31.5, 6), (30, 8.6), (29, 7), (29.2, 4), (27.5, 1.8), (24, .6), (20, 1.4))), 'metal', 'lamina')
        if t >= 2: add(R(11, 19, -.25, .25), 'gema', 'luz')
        if t == 3: add(E(9.7, 0, 1.2, 1.2), 'gema', 'gema'); gemas += [(9.7, 0, 1.3)]
    return p, gemas

# ------------------------------------------------------------------ pintura

def uv(x, y):
    a, b = x + .5 - 2.5, 29.5 - (y + .5)
    return (a + b) / R2, (a - b) / R2

def px_de(u, v): return 2.5 + (u + v) / R2, 29.5 - (u - v) / R2

def pintar(raca, t):
    metal, cabo, acento, gema = PALETA[raca][t - 1]
    gema = gema or acento
    brilho = mistura(gema, (255, 255, 230), .45)
    pedra = (150, 146, 156) if t == 2 else (168, 152, 176)
    couro = tuple(max(0, c - 26) for c in cabo)
    rampas = {k: rampa(c) for k, c in dict(metal=metal, cabo=cabo, acento=acento, gema=gema, brilho=brilho, couro=couro, pedra=pedra).items()}
    partes, gemas = desenho(raca, t)
    dono = {}
    for y in range(S):
        for x in range(S):
            u, v = uv(x, y)
            for i, (f, mat, tipo) in enumerate(partes):
                if f(u, v): dono[x, y] = i
    img = Image.new('RGBA', (S, S)); pxs = img.load()
    vazio = lambda x, y: (x, y) not in dono
    for (x, y), i in dono.items():
        f, mat, tipo = partes[i]; r = rampas[mat]; u, v = uv(x, y)
        mesma = lambda dx, dy: dono.get((x + dx, y + dy)) == i
        tl = not mesma(0, -1) or not mesma(-1, 0)
        br = not mesma(0, 1) or not mesma(1, 0)
        if tipo == 'lamina':
            if vazio(x, y - 1) or vazio(x - 1, y): c = r[4]            # fio iluminado
            elif vazio(x, y + 1) or vazio(x + 1, y): c = r[1]
            else:
                # lado de cima/esquerda da lâmina mais claro: compara com os vizinhos da mesma peça na normal
                acima = sum(1 for k in range(1, 4) if dono.get((x - k, y - k)) == i)
                abaixo = sum(1 for k in range(1, 4) if dono.get((x + k, y + k)) == i)
                c = r[3] if acima < abaixo else r[2]
        elif tipo == 'luz':
            c = r[4] if (x + y) % 3 == 0 else r[3]
        elif tipo == 'gema':
            c = r[1] if br else r[3]
            if tl and not br: c = r[4]
        elif tipo == 'sulco':
            c = r[1]
        else:
            c = r[3] if tl and not br else r[1] if br else r[2]
            if tipo == 'faixa' and int(u * 1.4) % 3 == 0: c = r[1]
            if tipo == 'osso' and int(u) % 6 == 0: c = r[3]
            if tipo == 'veio' and (int(v * 1.6) + int(u / 3.2)) % 5 == 0 and not tl: c = r[1]
            if tipo == 'pedra' and not tl and not br:
                h = ((x * 7 + y * 5) ^ (x * y * 3)) % 13
                c = r[1] if h == 0 else r[3] if h in (5, 9) else c
                if (x - y) % 9 == 0 and h < 6: c = r[1]   # rachaduras
        pxs[x, y] = c + (255,)
    # contorno: pixel vazio colado numa peça leva o tom mais escuro dela
    for y in range(S):
        for x in range(S):
            if not vazio(x, y): continue
            viz = [dono[q] for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)) if q in dono]
            if viz:
                mat = partes[max(viz)][1]
                pxs[x, y] = rampas[mat][0] + (255,)
    if t >= 2:   # reflexo na ponta
        ponta = max(dono, key=lambda q: uv(*q)[0])
        pxs[ponta] = rampas['metal'][4] + (255,)
    return img, gemas, rampas

# ------------------------------------------------------------------ modelos

# tamanho na mão: todas 20% maiores que a espada do jogo; as armas pesadas ainda mais
BASE = 1.2
GRANDES = {'meio_gigante': 1.45, 'orc': 1.35, 'morto_vivo': 1.4, 'tritao': 1.35, 'anao': 1.3}

def display(raca):
    k = GRANDES.get(raca, BASE)
    s = lambda base: [round(base * k, 3)] * 3
    return {
        'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, .5], 'scale': s(.85)},
        'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, .5], 'scale': s(.85)},
        'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': s(.68)},
        'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': s(.68)},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': s(.5)},
        'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': s(1)},
        'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    }

def modelo_3d(chave, gemas, tier):
    """Gemas e pomos em cubo, saltando dos dois lados do sprite; textura = o próprio sprite naquele ponto."""
    els = []
    for (u, v, r) in gemas:
        x, y = px_de(u, v)                     # em pixels do sprite (0..32)
        mx, my, h = x / 2, 16 - y / 2, max(.55, r * .45)
        uvq = [round(max(0, min(16, x / 2 - h / 2)), 3), round(max(0, min(16, y / 2 - h / 2)), 3),
               round(max(0, min(16, x / 2 + h / 2)), 3), round(max(0, min(16, y / 2 + h / 2)), 3)]
        el = {'from': [round(mx - h, 3), round(my - h, 3), 6.6], 'to': [round(mx + h, 3), round(my + h, 3), 9.4],
              'rotation': {'angle': 45, 'axis': 'z', 'origin': [round(mx, 3), round(my, 3), 8]},
              'faces': {f: {'uv': uvq, 'texture': '#0'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
        if tier == 3: el['light_emission'] = 12
        els.append(el)
    return {'textures': {'0': f'reinos:item/armas/{chave}', 'particle': f'reinos:item/armas/{chave}'},
            'gui_light': 'front', 'elements': els}

RACAS = ['humano', 'anao', 'gnomo', 'goblin', 'elfo_sombrio', 'fada', 'orc', 'meio_gigante', 'draconiano',
         'morto_vivo', 'tritao', 'licantropo', 'vampiro', 'mumia']

def main():
    with zipfile.ZipFile(PACK) as z: data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    for n in [n for n in data if '/armas/' in n and '_icone' in n]: del data[n]      # ícones 16 px da versão anterior
    imgs = []
    for raca in RACAS:
        for t in (1, 2, 3):
            k = f'{raca}_{t}'
            img, gemas, _ = pintar(raca, t); imgs.append(img)
            buf = io.BytesIO(); img.save(buf, 'PNG')
            data[f'assets/reinos/textures/item/armas/{k}.png'] = buf.getvalue()
            data[f'assets/reinos/models/item/armas/{k}.json'] = json.dumps(
                {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'reinos:item/armas/{k}'}, 'display': display(raca)}, indent=1).encode()
            modelos = [{'type': 'minecraft:model', 'model': f'reinos:item/armas/{k}'}]
            if gemas:
                m3 = modelo_3d(k, gemas, t); m3['display'] = display(raca)
                data[f'assets/reinos/models/item/armas/{k}_3d.json'] = json.dumps(m3, indent=1).encode()
                modelos.append({'type': 'minecraft:model', 'model': f'reinos:item/armas/{k}_3d'})
            else:
                data.pop(f'assets/reinos/models/item/armas/{k}_3d.json', None)
            data[f'assets/reinos/items/armas/{k}.json'] = json.dumps(
                {'model': modelos[0] if len(modelos) == 1 else {'type': 'minecraft:composite', 'models': modelos}}, indent=1).encode()
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for n, b in sorted(data.items()): z.writestr(n, b)
    tmp.replace(PACK)
    print(f'Armas: {len(imgs)} sprites 32x32; pack com {PACK.stat().st_size // 1024} KB')
    if '--previa' in sys.argv:
        dest = sys.argv[sys.argv.index('--previa') + 1]
        esc = 5; cel = S * esc + 12
        prev = Image.new('RGBA', (len(RACAS) * cel + 12, 3 * cel + 12), (56, 52, 60, 255))
        for i, img in enumerate(imgs):
            prev.alpha_composite(img.resize((S * esc, S * esc), Image.NEAREST), (12 + (i // 3) * cel, 12 + (i % 3) * cel))
        prev.save(dest)

if __name__ == '__main__': main()
