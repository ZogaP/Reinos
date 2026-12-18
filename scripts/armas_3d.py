#!/usr/bin/env python3
"""Armas raciais em estilo Vanilla+ 3D: cada peça é um bloco (cubóide) próprio, como no Blockbench.

A arma é montada de pé (y = comprimento, x = largura, z = espessura) com peças grossas e silhueta
limpa, e depois o modelo inteiro gira 45° no eixo z (rotação de elemento com a mesma origem para todos),
ficando na diagonal das ferramentas do jogo: cabo embaixo à esquerda, ponta em cima à direita, fio e
cabeça do lado de cima do cabo. O modelo é escalado para caber no quadrado 0–16, então as posições de
mão do jogo (item/handheld) servem sem ajuste; armas pesadas ganham um pouco de escala na mão.

Cada arma tem uma textura 64x64 com 16 ladrilhos de material (metal claro/médio/escuro, fio, cabo,
couro, acento, gema, brilho, osso, pedra, papel, ferro, preto); toda face usa um ladrilho inteiro, com
borda clara em cima e escura embaixo, e o sombreamento por face do próprio Minecraft completa o volume.
No tier III peças de gema e brilho emitem luz.

Tiers diferem na geometria, não só na cor: o II ganha peças (guarda trabalhada, asas, segunda lâmina,
anéis, espinhos) e o III fica maior e mais ornamentado (forma imponente, runas, gema saltada).

Os identificadores continuam os mesmos (reinos:armas/<raça>_<1..3>); atributos e habilidades ficam no
plugin e não mudam. O modelo abre no Blockbench (Java Item Model).

Uso: python3 scripts/armas_3d.py [--previa /tmp/armas3d.png] [--racas orc,humano]
"""
from pathlib import Path
import colorsys, io, json, math, sys, zipfile
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from armas_pixel import PALETA  # noqa: E402  (metal, cabo, acento, gema por raça e tier; inclui as 5 novas)

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
RACAS = ['humano', 'anao', 'gnomo', 'goblin', 'elfo_sombrio', 'fada', 'orc', 'meio_gigante', 'draconiano',
         'morto_vivo', 'tritao', 'licantropo', 'vampiro', 'mumia', 'saci', 'anansi', 'kitsune', 'valhalla', 'arboreo']

# ------------------------------------------------------------------ peças

class Arma:
    def __init__(self): self.pecas = []
    def b(self, y0, y1, w, d=None, mat='metal', x=0.0, z=0.0):
        """Bloco de y0 a y1, largura w (centrado em x), espessura d (centrado em z)."""
        d = w if d is None else d
        self.pecas.append(((x - w / 2, y0, z - d / 2), (x + w / 2, y1, z + d / 2), mat))
    def afina(self, y0, y1, w0, w1, d, mat, passos, x0=0.0, x1=None):
        """Lâmina que afina em degraus (cada degrau é um bloco)."""
        x1 = x0 if x1 is None else x1
        for i in range(passos):
            a, c = y0 + (y1 - y0) * i / passos, y0 + (y1 - y0) * (i + 1) / passos
            t = (i + .5) / passos
            self.b(a, c, w0 + (w1 - w0) * t, d, mat, x0 + (x1 - x0) * t)
    def cabo(self, y0, y1, w, faixas=(), mat='cabo', faixa='couro'):
        self.b(y0, y1, w, w, mat)
        for y in faixas: self.b(y, y + .6, w + .35, w + .35, faixa)

def desenho(raca, t):
    a = Arma(); b = a.b
    G = 1.0 + .12 * (t - 1)      # o tier III é maior
    if raca == 'humano':
        b(0, 1.6, 2.2, 2.2, 'acento'); a.cabo(1.6, 7.5, 1.4, (2.6, 4.4, 6.2))
        if t == 1: b(7.5, 8.6, 7, 1.8, 'ferro')
        elif t == 2:
            b(7.5, 8.6, 9, 1.8, 'acento'); b(8.6, 10, 1.1, 1.6, 'acento', x=-4); b(8.6, 10, 1.1, 1.6, 'acento', x=4)
        else:
            b(7.4, 8.8, 11, 2, 'acento')
            for s in (-1, 1):
                b(8.8, 10.4, 1.6, 1.8, 'acento', x=4.6 * s); b(10.4, 12, 1.1, 1.5, 'acento', x=5.6 * s); b(12, 13, .8, 1.2, 'acento', x=6.2 * s)
            b(7.2, 9, 2, 2.8, 'gema')
        L = 26 * G
        a.afina(8.6, L, 3.2 * G, 2.2 * G, 1.0, 'metal', 4); a.afina(L, L + 3.6, 2.2 * G, .4, 1.0, 'metal', 3)
        b(9.4, L - 2, .7, 1.15, {1: 'ferro', 2: 'acento', 3: 'luz'}[t])
        if t >= 2: b(.3, 1.3, 1, 2.5, 'gema')
    elif raca == 'anao':
        a.cabo(0, 21 * G, 1.6, (2, 9, 16)); b(-.6, .4, 2, 2, 'acento')
        h = 21 * G
        b(h - 1, h + 5, 3.2, 3.2, 'acento')                                    # colar
        b(h - .5, h + 4.5, 5 * G, 5 * G, 'metal', x=-3.6 * G)                   # martelo (frente)
        b(h - 1, h + 5, 1.2, 5.6 * G, 'ferro' if t == 1 else 'acento', x=-6.6 * G)   # face de bater
        for i, (w, x) in enumerate(((2.4, 2.6), (2, 4.6), (1.4, 6.4), (.8, 7.8))):   # picareta (trás)
            b(h + .6 + i * .15, h + 3.4 - i * .25, w * 1.0, 2.2 - i * .35, 'metal', x=x * G)
        if t >= 2: b(h + .5, h + 3.5, .5, 2.6, 'luz', x=-6.9 * G, z=0)
        if t == 3:
            b(h + 5, h + 8, 1.2, 1.2, 'metal'); b(h + 1, h + 3, 2.4, 3.6, 'gema')
            for y in (h - .5, h + 4): b(y, y + .5, 5.4 * G, 5.4 * G, 'acento', x=-3.6 * G)
    elif raca == 'gnomo':
        a.cabo(0, 20, 1.3, (1.5, 3, 4.5)); b(-.5, .5, 1.8, 1.8, 'acento')
        b(19.5, 22.5, 2.4, 2.4, 'acento')
        for s in (-1, 1):
            b(20, 22, 2.4, 1.6, 'metal', x=2.4 * s); b(19.3, 21.4, 2.2, 1.4, 'metal', x=4.6 * s)
            b(18.4, 20.4, 1.6, 1.2, 'metal', x=6.3 * s); b(17.6, 19, 1, 1, 'metal', x=7.4 * s)
        mat = 'metal' if t == 1 else 'gema'
        a.afina(22.5, 30 + 2 * t, 1.8, .4, 1.6, mat, 4)
        if t == 3:
            for (x, y0, y1) in ((-3.4, 22, 25), (3.4, 22, 24.5), (-1.8, 24, 26.5)): a.afina(y0, y1, 1.1, .3, 1.1, 'gema', 2, x0=x)
            b(20.2, 21.8, 1.4, 3, 'luz')
    elif raca == 'goblin':
        a.cabo(0, 7, 1.5, (1, 2.6, 4.2, 5.8), mat='couro', faixa='cabo'); b(-.6, .4, .8, .8, 'ferro')
        b(7, 8, 4.4, 1.8, 'ferro')
        W = 3.8 if t == 1 else 5.2
        b(8, 19 * G, W, 1, 'metal', x=-(W - 3.8) / 2 - .3); a.afina(19 * G, 24 * G, W, 1, 1, 'metal', 3, x0=-.3 - (W - 3.8) / 2, x1=.8)
        for y in range(9, int(19 * G), 2): b(y, y + 1, 1, .9, 'metal', x=-W / 2 - .8 - (W - 3.8) / 2)      # dentes no fio
        if t == 1:
            for (y, x) in ((10, .8), (14, -.6), (17, .4)): b(y, y + 1.2, 1.1, 1.08, 'ferrugem', x=x)
        if t >= 2:
            for y in range(9, int(19 * G), 4): b(y - .6, y + .2, .5, .5, 'luz', x=-W / 2 - 1.1 - (W - 3.8) / 2)    # veneno pingando
        if t == 3: b(9, 17 * G, .6, 1.12, 'luz', x=W / 2 - 1.2); b(7.1, 7.9, 1.4, 2.2, 'gema')
    elif raca == 'elfo_sombrio':
        b(-.4, 1.4, 1.8, 1.8, 'gema'); a.cabo(1.4, 7, 1.2, (2.4, 4, 5.6))
        b(7, 8, 4.4, 1.6, 'acento')
        for s in (-1, 1): b(8, 9.6, 1, 1.4, 'acento', x=2.4 * s); b(9.6, 11, .8, 1.2, 'acento', x=3 * s)
        L = 20 + 3 * (t - 1)
        a.afina(8, 13, 2, 3.2, 1, 'metal', 2); a.afina(13, L, 3.2, .4, 1, 'metal', 5)
        if t >= 2: a.afina(9, L - 2, .5, .3, 1.1, 'luz', 3, x0=-1.2, x1=-.4)
        if t == 3: a.afina(9, L - 2, .5, .3, 1.1, 'luz', 3, x0=1.2, x1=.4); b(7.1, 7.9, 1.4, 2.2, 'gema')
    elif raca == 'fada':
        a.cabo(0, 20, 1, (3, 7, 11, 15), faixa='acento'); b(-.5, .4, 1.4, 1.4, 'acento')
        if t >= 2:
            b(12, 13.6, 2.6, .5, 'folha', x=-1.6); b(15, 16.6, 2.6, .5, 'folha', x=1.6)
        if t < 3:
            P = 1.6 + .4 * (t - 1)
            b(20, 22.4, 2, 2, 'gema')
            b(22.4, 22.4 + P, 1.6, 1, 'acento'); b(20 - P + .6, 20.6, 1.6, 1, 'acento')
            b(20.4, 22, P, 1, 'acento', x=-1 - P / 2); b(20.4, 22, P, 1, 'acento', x=1 + P / 2)
        else:
            b(18.5, 28, 1.4, 1.4, 'gema'); b(22.6, 24, 9, 1.4, 'gema')
            for (x, y) in ((-1.8, 25), (1.8, 25), (-1.8, 21.4), (1.8, 21.4)): b(y, y + 1.2, 1, 1, 'gema', x=x)
            b(22.4, 24.2, 1.8, 1.8, 'luz')
            for (x, y) in ((-4.5, 26.5), (4.2, 20), (3.6, 27)): b(y, y + .8, .8, .8, 'luz', x=x)
    elif raca == 'orc':
        a.cabo(0, 24 * G, 1.7, (1.5, 3.2, 4.9, 6.6)); b(-.6, .4, 2.2, 2.2, 'ferro')
        if t >= 2: b(9, 10.2, 2.2, 2.2, 'osso')
        H = 15 * G; k = G
        b(H, H + 6 * k, 2.6, 2.6, 'ferro')                                               # alvado
        b(H + .3, H + 5.7 * k, 3.6 * k, 1.2, 'metal', x=-3 * k)                         # lâmina
        b(H - 1.2 * k, H + 7 * k, 2.2 * k, 1.1, 'metal', x=-5.8 * k)
        b(H - 2.6 * k, H + 7.6 * k, 1.2, 1.0, 'fio', x=-7.4 * k)                         # fio iluminado
        b(H - 2.6 * k, H - .6 * k, 1.6, 1.05, 'metal', x=-6.4 * k)                       # barba
        if t == 1:
            for y in (H + 1.4, H + 4.4): b(y, y + 1, .8, 1.3, 'preto', x=-7.6 * k)         # dentes de batalha
        b(24 * G, 24 * G + 3, 1.1, 1.1, 'osso')                                           # ponta de osso
        for (x, y) in ((-1.9, H + 1.2), (-1.9, H + 4.2)): b(y, y + .7, .7, 1.5, 'acento' if t == 1 else 'ferro', x=x * k)
        if t >= 2:
            b(H + 1, H + 5 * k, 2.6 * k, 1.1, 'metal', x=2.6 * k); b(H + .2, H + 5.8 * k, 1, 1, 'fio', x=4.2 * k)   # segunda lâmina
            b(H + 1, H + 5 * k, .8, 1.25, 'acento', x=-4.2 * k)                          # pintura de guerra
        if t == 3:
            b(H + 1.8, H + 4.2, 2.4, 3.2, 'osso'); b(H + 3, H + 3.7, .6, 3.4, 'luz', x=-.55); b(H + 3, H + 3.7, .6, 3.4, 'luz', x=.55)  # caveira
            for y in (H - 2, H + 1.5, H + 5): b(y, y + 1, .7, .9, 'fio', x=-8.2 * k)        # serrilha
    elif raca == 'meio_gigante':
        if t == 1:
            a.cabo(0, 8, 2.2, (1, 3, 5))
            a.afina(8, 26, 2.8, 5.4, 4.4, 'cabo', 6)
            b(26, 27.4, 4.6, 4, 'cabo')
            for (x, y, z) in ((-2.8, 12, 0), (2.9, 16, 0), (-3.2, 20, 0), (0, 23, 2.6), (0, 14, -2.2), (3.2, 23.6, 0)):
                b(y, y + 1.2, 1.2, 1.2, 'ferro', x=x, z=z)
        else:
            a.cabo(0, 18, 1.9, (1, 2.6, 4.2, 5.8)); b(-.6, .4, 2.6, 2.6, 'ferro')
            top, W = (26, 9) if t == 2 else (28.5, 10)
            b(17, top, W, 6.4 if t == 2 else 7.2, 'pedra')
            ring = 'ferro' if t == 2 else 'acento'
            b(17, 18.2, W + .6, 7.2 if t == 2 else 8, ring); b(top - 1.2, top, W + .6, 7.2 if t == 2 else 8, ring)
            if t == 3:
                b(19.5, 25.8, .6, 7.6, 'luz', x=-3); b(19.5, 25.8, .6, 7.6, 'luz', x=3); b(21.6, 23.6, 3, 8, 'gema')
    elif raca == 'draconiano':
        a.cabo(0, 7, 1.3, (1.5, 3, 4.5), mat='couro', faixa='cabo'); b(-.6, .6, 1.8, 1.8, 'acento')
        b(7, 8, 6, 1.8, 'acento')
        for s in (-1, 1): b(8, 9.2, 1.2, 1.4, 'acento', x=3.1 * s); b(9.2, 10.2, .8, 1.2, 'acento', x=3.6 * s)
        n = 10
        for i in range(n):
            y0 = 8 + i * 2.1 * G; tt = i / (n - 1)
            off = -.05 * (i * 2.1) ** 1.6 / 2.2
            w = 3.2 - 2.4 * tt
            if t == 3: w += .9 * (i % 2)
            b(y0, y0 + 2.2 * G, w, 1, 'metal', x=off)
            if t >= 2 and i < n - 2: b(y0, y0 + 2.2 * G, .5, 1.1, 'luz', x=off)
            if t >= 2 and i % 3 == 1: b(y0 + .4, y0 + 1.6, 1, .9, 'metal', x=off + w / 2 + .5)
        if t == 3: b(7.1, 7.9, 1.4, 2.4, 'gema')
    elif raca == 'morto_vivo':
        a.cabo(0, 25, 1.4, (8, 9, 17), mat='cabo' if t == 1 else 'osso', faixa='couro'); b(-.6, .4, 1.8, 1.8, 'ferro')
        b(23.8, 26.2, 2.2, 2.2, 'ferro')
        segs = ((25, 27, 3.2, -2.2), (24.4, 26.6, 3.2, -5.2), (23.2, 25.6, 3, -8), (21.6, 24, 2.6, -10.4), (20, 22.2, 2, -12.2), (18.8, 20.4, 1.2, -13.4))
        for (y0, y1, w, x) in segs: b(y0, y1, w, 1, 'metal', x=x * G)
        for (y0, y1, w, x) in segs[1:]: b(y0, y0 + .6, w, 1.05, 'fio' if t == 1 else 'luz', x=x * G)
        if t == 3: b(24.4, 26.6, 2.2, 2.8, 'osso'); b(25.2, 25.8, .5, 3, 'luz', x=-.5); b(25.2, 25.8, .5, 3, 'luz', x=.5)
    elif raca == 'tritao':
        L = 20 * G
        a.cabo(0, L, 1.2, (2, 4, 6) if t >= 2 else ()); b(-.6, .4, 1.6, 1.6, 'acento')
        b(L, L + 1.5, 8.6, 1.5, 'metal')
        for x in (-3.6, 0, 3.6):
            top = L + (9 if x == 0 else 6.5) * G
            b(L + 1.5, top, 1.2, 1.2, 'metal', x=x * G); a.afina(top, top + 2.4, 1.6, .3, 1.2, 'metal', 2, x0=x * G)
            b(top - 1.4, top - .4, .9, 1, 'metal', x=x * G + (.9 if x >= 0 else -.9))   # farpa
            if t == 3: b(top - 2.5, top, .5, 1.3, 'luz', x=x * G)
        if t >= 2: b(L - .6, L + .6, 1.6, 1.6, 'acento', x=-4.6); b(L - .6, L + .6, 1.6, 1.6, 'acento', x=4.6)
        if t == 3: b(L + .2, L + 1.3, 1.6, 2.2, 'gema')
    elif raca == 'licantropo':
        b(0, 2.6, 6.4, 3.6, 'metal'); b(2.6, 7.4, 5.8, 3.2, 'couro'); b(7.4, 9.4, 6.6, 3.6, 'metal')
        for x in (-2.2, 0, 2.2):
            L = (11 if x == 0 else 9.5) * G
            parts = ((0, .32, 1.1), (.32, .6, .9), (.6, .82, .7), (.82, 1, .45))
            for (f0, f1, w) in parts: b(9.4 + L * f0, 9.4 + L * f1, w, w, 'metal', x=x - 2.2 * f0 ** 2)
            if t == 3: b(9.4 + L * .82, 9.4 + L, .5, .5, 'luz', x=x - 2.2 * .82 ** 2 - .1)
        if t >= 2:
            for x in (-2.2, 0, 2.2): b(8, 8.8, .8, 4, 'acento', x=x)
        if t == 3: b(3.6, 6.4, 2.6, 3.8, 'gema')
    elif raca == 'vampiro':
        b(-.4, 1.4, 1.8, 1.8, 'gema' if t >= 2 else 'acento'); a.cabo(1.4, 7, 1.1, (2.6, 4.2, 5.8))
        b(1.6, 2.4, 2, 1, 'acento', x=1.4); b(2.4, 6.6, .8, 1, 'acento', x=2.6); b(6.6, 7.4, 2, 1, 'acento', x=1.8)   # arco da mão
        b(7, 8.6, 4.6, 2.8, 'acento'); b(7.6, 8.2, 8, .8, 'acento')
        if t == 3:
            for s in (-1, 1): b(8.2, 9.4, 1.6, .8, 'acento', x=4 * s); b(9.4, 10.4, 1, .7, 'acento', x=4.8 * s)
        L = 29 * G
        b(8.6, 11, 1.4, 1, 'metal'); a.afina(11, L, 1.1, .7, .8, 'metal', 3); a.afina(L, L + 3, .7, .2, .8, 'metal', 2)
        if t >= 2: b(11.5, L - 3, .35, .9, 'luz')
    elif raca == 'mumia':
        a.cabo(0, 8, 1.4, (1.5, 3.5, 5.5) if t >= 2 else (2, 5), mat='couro' if t == 1 else 'cabo', faixa='acento')
        b(-.5, .5, 1.8, 1.8, 'acento'); b(8, 9.2, 3.8, 1.8, 'acento')
        b(9.2, 16, 2.6, 1, 'metal')
        hook = ((16, 18.4, 2.8, -.5), (18.4, 20.6, 3, -1.4), (20.6, 22.6, 2.8, -2.7), (22.2, 24.2, 2.4, -4.2), (23, 24.8, 2, -5.7), (22.4, 24, 1.4, -6.9), (21, 22.6, .9, -7.6))
        for (y0, y1, w, x) in hook: b(y0 * G, y1 * G, w, 1, 'metal', x=x * G)
        if t >= 2: b(10, 15.4, .5, 1.1, 'luz')
        if t == 3: b(8, 9.2, 1.6, 2.4, 'gema')
    elif raca == 'saci':
        L = 28 * G
        a.cabo(0, L, 1.6, [y for y in (5, 10, 15, 20, 25) if y < L], faixa='no')
        b(22, 23.2, 2.1, 2.1, 'acento'); b(18.6, 22, .5, .4, 'acento', x=1.3); b(19.4, 22, .5, .4, 'acento', x=1.9)
        if t >= 2:
            for y in (3, 8, 13, 18): b(y, y + .5, 1.9, 1.9, 'branco')
        if t == 3:
            for i, w in enumerate((2, 3, 4, 5.2)): b(L + i * 1.1, L + i * 1.1 + 1, w, w * .6, 'luz', x=.3 * (i % 2))
            b(L + 4.4, L + 5.4, 1.4, 1.4, 'gema')
        else: b(L, L + 1, 1.8, 1.8, 'no')
    elif raca == 'anansi':
        a.cabo(0, 6, 1.2, (1, 2.4, 3.8, 5.2), faixa='acento'); b(-.6, .4, 1.6, 1.6, 'metal')
        b(6, 8.4, 2.6, 2.6, 'gema' if t >= 2 else 'metal')
        for s in (-1, 1):
            for j, yy in enumerate((6.4, 7.6)):
                b(yy, yy + .5, 2.8, .5, 'metal', x=2.6 * s); b(yy - 1.8 + j * .6, yy + .5, .5, .5, 'metal', x=4 * s)
        L = 30 * G
        a.afina(8.4, L, 1.2, .8, 1, 'metal', 3); a.afina(L, L + 3, .8, .2, 1, 'metal', 2)
        b(10, 11.6, .5, 1.05, 'preto')                                               # olho da agulha
        if t >= 2: b(12, L - 2, .35, 1.1, 'luz')
        if t == 3:
            for y in (13, 18, 23): b(y, y + .5, 4, .4, 'acento'); b(y + .5, y + 1.6, .4, .4, 'luz', x=-2)
    elif raca == 'kitsune':
        a.cabo(0, 6, 1.4, (1.5, 3.5), faixa='acento'); b(5.6, 7, 2, 2, 'acento' if t < 3 else 'gema')
        topo = 19 if t < 3 else 21
        for i, y in enumerate(range(7, topo)):
            f = (y - 7) / (topo - 7)
            w = 2 + 15 * math.sin(f * math.pi / 2 * .95)
            b(y, y + 1, w, .6, 'papel')
        b(topo, topo + 1, 15, .7, 'acento'); b(topo - 1.4, topo - .4, 16, .65, 'acento')
        for x in (-6, -3, 0, 3, 6): b(8.5 + abs(x) * .4, topo, .4, .8, 'cabo', x=x)
        for x in (-4.5, 1.5, 4.5): b(topo - 5, topo - 3.6, 1.4, .7, 'acento', x=x)
        if t >= 2:
            for x in (-6.5, -2, 2.5, 6.8): b(topo + 1, topo + 2.2, .9, .9, 'luz', x=x)
    elif raca == 'valhalla':
        L = 24 * G
        a.cabo(0, L, 1.3, (2, 12, 22), faixa='acento'); b(-.6, .4, 1.8, 1.8, 'acento')
        b(L - 1, L + 1.2, 1.9, 1.9, 'acento')
        W = 3.4 if t < 3 else 4
        a.afina(L + 1.2, L + 3.4, 1.2, W, 1, 'metal', 2); a.afina(L + 3.4, L + 10 * G, W, .4, 1, 'metal', 5)
        if t >= 2:
            for s in (-1, 1): b(L - .5, L + .5, 2, 1, 'acento', x=1.9 * s); b(L + .5, L + 1.8, .8, .9, 'acento', x=2.6 * s)
            b(L + 3, L + 8, .35, 1.1, 'luz')
        if t == 3: b(L - .8, L + 1, 1.3, 2.4, 'gema')
    elif raca == 'arboreo':
        for i in range(12):
            y = i * 2.1; b(y, y + 2.3, 1.9 - .03 * i, 1.9 - .03 * i, 'cabo', x=.7 * math.sin(i * .9))
        top = 25.2
        b(top, top + 1.2, 5.2, 2.2, 'cabo')
        for s in (-1, 1): b(top + 1.2, top + 4.8, 1.1, 2, 'cabo', x=2.1 * s); b(top + 4.8, top + 6, 1.4, 1.6, 'cabo', x=1.4 * s)
        b(top + 1.2, top + 4.6, 2.8, 2.8, 'gema')
        folhas = [(14, -1.8), (20, 1.9)] + ([(8, 1.8), (23, -2)] if t >= 2 else [])
        for (y, x) in folhas: b(y, y + 1.2, 2, .5, 'folha', x=x)
        if t == 3:
            for i in range(0, 11, 2): b(i * 2.1 + .5, i * 2.1 + 1.5, .4, 2.0, 'luz', x=.7 * math.sin(i * .9))
            b(top + 6, top + 7, .8, .8, 'folha', x=-1.5); b(top + 6.2, top + 7.2, .8, .8, 'folha', x=1.6)
    return a

# ------------------------------------------------------------------ textura

def mul(c, f): return tuple(max(0, min(255, round(v * f))) for v in c)
def mistura(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

LADRILHOS = ['metal', 'fio', 'ferro', 'cabo', 'couro', 'acento', 'gema', 'luz', 'osso', 'pedra', 'papel', 'preto', 'folha', 'no', 'branco', 'ferrugem']

def ruido(x, y, s):
    h = (x * 374761393 + y * 668265263 + s * 2246822519) & 0xffffffff
    h = ((h ^ (h >> 13)) * 1274126177) & 0xffffffff
    return ((h ^ (h >> 16)) & 0xffff) / 0xffff

def textura(raca, t):
    metal, cabo, acento, gema = PALETA[raca][t - 1]
    gema = gema or acento
    cores = dict(metal=metal, fio=mistura(metal, (255, 255, 245), .55), ferro=mul(metal, .62), cabo=cabo,
                 couro=mul(cabo, .72), acento=acento, gema=gema, luz=mistura(gema, (255, 255, 235), .45),
                 osso=(226, 214, 186), pedra=(150, 146, 156) if t < 3 else (172, 156, 182), papel=mul(metal, 1.05),
                 preto=(28, 24, 30), folha=(96, 168, 70) if t < 3 else (120, 210, 96), no=mul(cabo, .78),
                 branco=(236, 236, 236), ferrugem=(150, 84, 46))
    img = Image.new('RGBA', (64, 64))
    px = img.load()
    for i, nome in enumerate(LADRILHOS):
        c = cores[nome]; ox, oy = (i % 4) * 16, (i // 4) * 16
        for y in range(16):
            for x in range(16):
                f = 1.0 + (.06 if nome in ('metal', 'fio', 'gema', 'luz') else .1) * (ruido(x, y, i) - .5)
                if nome in ('cabo', 'no') and (x * 3 + y // 5) % 7 == 0: f *= .9          # veio
                if nome == 'couro' and (x + y) % 5 == 0: f *= .86                          # trama
                if nome == 'pedra' and ruido(x, y, 9) > .9: f *= .8
                if nome == 'papel' and (x - y) % 6 == 0: f *= .9
                if y == 0 or x == 0: f *= 1.22                                            # borda iluminada
                elif y == 15 or x == 15: f *= .7                                          # borda de sombra
                px[ox + x, oy + y] = mul(c, f) + (255,)
    return img

def uv_ladrilho(mat):
    i = LADRILHOS.index(mat); ox, oy = (i % 4) * 4, (i // 4) * 4
    return [ox + .05, oy + .05, ox + 3.95, oy + 3.95]

# ------------------------------------------------------------------ modelo

BASE = 1.15
GRANDES = {'meio_gigante': 1.35, 'orc': 1.3, 'morto_vivo': 1.3, 'tritao': 1.3, 'anao': 1.25, 'valhalla': 1.3, 'arboreo': 1.25, 'saci': 1.2}

def display(raca):
    k = GRANDES.get(raca, BASE); s = lambda v: [round(v * k, 3)] * 3
    return {
        'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, .5], 'scale': s(.85)},
        'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, .5], 'scale': s(.85)},
        'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': s(.68)},
        'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': s(.68)},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': s(.5)},
        'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
        'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    }

C45 = math.cos(math.radians(45))

def modelo(chave, arma, tier):
    """Escala a arma para caber no quadrado 0–16 depois de girar −45° em z e grava os elementos."""
    pts = []
    for (a, b_, _) in arma.pecas:
        for x in (a[0], b_[0]):
            for y in (a[1], b_[1]): pts.append(((x + y) * C45, (-x + y) * C45))   # giro de −45°
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    s = 15.4 / max(max(xs) - min(xs), max(ys) - min(ys))
    cx, cy = (max(xs) + min(xs)) / 2 * s, (max(ys) + min(ys)) / 2 * s
    tx, ty = 8 - (cx * C45 - cy * C45), 8 - (cx * C45 + cy * C45)     # inverso do giro, para centrar em (8, 8)
    els = []
    for (a, b_, mat) in arma.pecas:
        f = [round(a[0] * s + tx, 3), round(a[1] * s + ty, 3), round(8 + a[2] * s, 3)]
        tt = [round(b_[0] * s + tx, 3), round(b_[1] * s + ty, 3), round(8 + b_[2] * s, 3)]
        uv = uv_ladrilho(mat)
        el = {'from': f, 'to': tt, 'rotation': {'angle': -45, 'axis': 'z', 'origin': [8, 8, 8]},
              'faces': {fc: {'uv': uv, 'texture': '#0'} for fc in ('north', 'east', 'south', 'west', 'up', 'down')}}
        if tier == 3 and mat in ('gema', 'luz'): el['light_emission'] = 12
        if mat == 'luz': el['shade'] = False
        els.append(el)
    return {'credit': 'REINOS · scripts/armas_3d.py', 'texture_size': [64, 64],
            'textures': {'0': f'reinos:item/armas/{chave}', 'particle': f'reinos:item/armas/{chave}'},
            'gui_light': 'front', 'elements': els}

def main():
    so = None
    if '--racas' in sys.argv: so = sys.argv[sys.argv.index('--racas') + 1].split(',')
    with zipfile.ZipFile(PACK) as z: data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    gerados = []
    for raca in RACAS:
        if so and raca not in so: continue
        for t in (1, 2, 3):
            k = f'{raca}_{t}'
            arma = desenho(raca, t); tex = textura(raca, t)
            buf = io.BytesIO(); tex.save(buf, 'PNG')
            data[f'assets/reinos/textures/item/armas/{k}.png'] = buf.getvalue()
            m = modelo(k, arma, t); m['display'] = display(raca)
            data[f'assets/reinos/models/item/armas/{k}.json'] = json.dumps(m, separators=(',', ':')).encode()
            data[f'assets/reinos/items/armas/{k}.json'] = json.dumps({'model': {'type': 'minecraft:model', 'model': f'reinos:item/armas/{k}'}}, indent=1).encode()
            gerados.append((k, len(m['elements'])))
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for n, b in sorted(data.items()): z.writestr(n, b)
    tmp.replace(PACK)
    n = [g[1] for g in gerados]
    print(f'Armas 3D: {len(gerados)} modelos, {min(n)}–{max(n)} blocos (média {sum(n) // len(n)}); pack com {PACK.stat().st_size // 1024} KB')
    if '--previa' in sys.argv: previa(sys.argv[sys.argv.index('--previa') + 1], [g[0] for g in gerados], data)

def previa(dest, chaves, data):
    from previa_3d import faces_modelo, desenhar
    W = 230; racas = sorted({k.rsplit('_', 1)[0] for k in chaves}, key=RACAS.index)
    out = Image.new('RGB', (W * len(racas), W * 3), (66, 70, 84))
    for i, r in enumerate(racas):
        for t in (1, 2, 3):
            k = f'{r}_{t}'
            m = json.loads(data[f'assets/reinos/models/item/armas/{k}.json'])
            tex = Image.open(io.BytesIO(data[f'assets/reinos/textures/item/armas/{k}.png'])).convert('RGBA')
            img = Image.new('RGB', (W, W), (66, 70, 84))
            desenhar(img, faces_modelo(m, tex, lambda x, y, z: (x - 8, y - 8, z - 8)), math.radians(28), math.radians(-16), 12.5, W / 2, W / 2)
            out.paste(img, (i * W, (t - 1) * W))
    out.save(dest)

if __name__ == '__main__': main()
