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
        if abs(z) > .5:   # enfeite de frente vale para os dois lados da arma
            self.pecas.append(((x - w / 2, y0, -z - d / 2), (x + w / 2, y1, -z + d / 2), mat))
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
    elif raca == 'morto_vivo':   # foice: madeira e ferro velho → caveira → caveira de olhos acesos e lâmina espectral
        haste = {1: '#6b4428', 2: '#3a2a22', 3: '#24242c'}[t]
        faixa = {1: '#a8a8a8', 2: '#e0c890', 3: '#3fe0d0+luz'}[t]
        suporte = {1: '#8a4a2a', 2: '#2a2a30', 3: '#2a2a30'}[t]
        lamina, sombra = {1: ('#e8dcc0', '#c4b48e'), 2: ('#e8dcc0', '#b8a47c'), 3: ('#5ff0e0+luz', '#1f8a86')}[t]
        b(-1, 1.2, 2.8, 2.8, '#5e3320' if t == 1 else '#2a2a30')
        if t == 3: b(-.6, .8, 3, 1.2, '#3fe0d0+luz')
        b(1.2, 25, 1.8, 1.8, haste)
        for y in ((7, 10) if t == 1 else (4, 7, 10, 13, 16)): b(y, y + .8, 2.15, 2.15, faixa)
        b(23.5, 28, 3.6, 3.6, suporte); b(28, 29, 2.8, 2.8, suporte)
        if t >= 2:
            for (x, y) in ((-2.4, 27.4), (2.4, 27.4), (-2.2, 24), (0, 29.4)): b(y, y + 1.2, 1, 1, suporte if t == 2 else '#3fe0d0', x=x)
            b(24.6, 28.6, 4.2, 4, 'osso', z=.2)                                                   # caveira
            olho = '#18181c' if t == 2 else '#3fe0d0+luz'
            b(26.6, 27.6, 1, .5, olho, x=-1, z=2.3); b(26.6, 27.6, 1, .5, olho, x=1, z=2.3)
            b(25.3, 26, .6, .5, '#18181c', z=2.3); b(24, 24.8, 3, 3.4, 'osso')                     # nariz e queixo
        seg = ((25.5, 28.6, 3.2, 3.0), (25, 28.2, 5.6, 2.6), (23.6, 27, 7.6, 2.2), (21.6, 25.4, 9.0, 2.0), (19.2, 23, 9.9, 1.8),
               (16.6, 20.6, 10.2, 1.6), (14.2, 17.6, 10.0, 1.4), (12.4, 15, 9.5, 1.1))
        k = 1.0 + .08 * (t - 1)
        for i, (y0, y1, x, w) in enumerate(seg):
            b(y0 * k - 2 * (k - 1) * 10, y1 * k - 2 * (k - 1) * 10, w, 1.3, lamina, x=x * k)
            b(y0 * k - 2 * (k - 1) * 10, y1 * k - 2 * (k - 1) * 10, .5, 1.36, sombra, x=x * k - w / 2 + .25)          # fio interno
    elif raca == 'tritao':   # lança com coral → lança de jade com guarda → tridente dourado
        haste = {1: '#7a4a2a', 2: '#2f8a84', 3: '#2f8a84'}[t]
        ouro, jade, jade2 = '#e8b040', '#7fe0b8', '#4fb894'
        b(-1, 1.2, 2.4, 2.4, {1: '#5a3a22', 2: jade, 3: ouro}[t])
        if t == 3: b(-.4, .6, 1, 2.6, '#3fe0d0+luz')
        b(1.2, 24, 1.5, 1.5, haste)
        if t >= 2:
            for y in (2, 9, 16): b(y, y + .7, 1.8, 1.8, ouro if t == 3 else jade2)
        if t == 1:   # coral vermelho enrolado na haste
            for (y0, y1, w, x) in ((8.4, 9.4, 4.6, 0), (7.4, 8.4, .9, -2), (9.4, 11, .9, 2), (10.2, 11, 2.2, -1.6), (6.4, 7.4, .9, 1.6),
                                   (11, 12.2, .9, -2.4), (9.6, 10.4, 1.6, 2.8)):
                b(y0, y1, w, .9, '#d8443c', x=x)
        if t == 1:
            b(23.5, 25.5, 2, 2, '#5a5a60')
            a.afina(25.5, 28.5, 1.2, 4, 1.2, '#9aa0a8', 2); a.afina(28.5, 35, 4, .3, 1.2, '#9aa0a8', 5)
            b(26, 32, .6, 1.3, '#70767e')
        elif t == 2:
            b(22.6, 24.6, 7, 1.6, haste); b(23, 24.2, 1.8, 1.8, jade, x=-4); b(23, 24.2, 1.8, 1.8, jade, x=4)
            b(22.4, 25.2, 2.6, 2.6, ouro); b(23.2, 24.4, 1.2, 2.8, '#3fe0d0')
            a.afina(25.2, 28.4, 1.4, 4.6, 1.3, jade, 2); a.afina(28.4, 36, 4.6, .3, 1.3, jade, 5)
            b(26, 33, .6, 1.4, jade2)
        else:
            b(21.6, 23.8, 10, 1.9, ouro); b(21.2, 24.2, 3, 2.6, ouro); b(22, 23.4, 1.4, 2.8, '#3fe0d0+luz')
            for x in (-4.2, 0, 4.2):
                top = 32 if x == 0 else 29.5
                b(23.8, top, 1.4, 1.4, jade, x=x); a.afina(top, top + 3, 2.4, .3, 1.4, jade, 2, x0=x)
                b(top - 1.6, top - .6, 1, 1.2, jade2, x=x + (1 if x >= 0 else -1))
                b(top + .6, top + 2.4, .5, 1.5, '#a8fff0+luz', x=x)
            for s_ in (-1, 1): b(22, 26, .9, 1.6, ouro, x=5.1 * s_); b(26, 27, 1.8, 1.6, ouro, x=4.6 * s_)   # volutas de ouro
    elif raca == 'licantropo':   # manopla: couro e ferro → azul com lua → prata com gema e quatro garras
        corpo = {1: '#6a4028', 2: '#2a3c7a', 3: '#2a3c7a'}[t]
        moldura = {1: '#6e7078', 2: '#6e7078', 3: '#b8bcc8'}[t]
        W, D = (6, 4) if t < 3 else (7, 4.6)
        b(0, 7, W, D, corpo)
        b(-.6, 1, W + .6, D + .6, moldura); b(6, 7.8, W + .6, D + .6, moldura)
        b(0, 7, .8, D + .4, moldura, x=-W / 2); b(0, 7, .8, D + .4, moldura, x=W / 2)
        for x in (-W / 2, W / 2):
            for y in (-.2, 6.6): b(y, y + .8, .9, D + .9, '#a8acb4', x=x)                         # rebites
        if t == 2:
            b(2, 5.4, 3.6, .4, '#1a2550', z=D / 2 + .1)
            b(2.6, 4.8, .8, .5, '#f0e090', x=-.9, z=D / 2 + .3); b(2.2, 2.9, 1.4, .5, '#f0e090', x=-.2, z=D / 2 + .3); b(4.5, 5.2, 1.4, .5, '#f0e090', x=-.2, z=D / 2 + .3)
        if t == 3:
            b(1.6, 5.8, 4.2, .6, '#b8bcc8', z=D / 2 + .1); b(2.2, 5.2, 3, 1.2, '#4a7cf0+luz', z=D / 2 + .4); b(4.2, 5, 1, 1.3, '#cfe0ff+luz', x=-.6, z=D / 2 + .5)
        garras = (-2, 0, 2) if t < 3 else (-2.7, -.9, .9, 2.7)
        L = {1: 9.5, 2: 11.5, 3: 13}[t]
        for x in garras:
            b(7.8, 9, 1.6, 1.6, moldura, x=x)
            a.afina(9, 9 + L, 1.4, .2, 1.1, '#c8ccd4', 5, x0=x, x1=x - .6)
            b(9, 9 + L * .7, .4, 1.15, '#9a9ea8', x=x + .35)
    elif raca == 'vampiro':   # adaga de prata → espada de sangue com ganchos → lâmina escura com ganchos duplos
        prata, rubi = '#b8b8c0', '#e02030'
        b(-1.2, 1, 2.2, 2.2, prata if t == 1 else rubi)
        if t >= 2: b(.8, 1.6, 1.6, 1.6, prata)
        b(1, 6, 1.4, 1.4, '#7a3a30' if t == 1 else '#3a3036'); 
        for y in (2, 3.6, 5): b(y, y + .5, 1.6, 1.6, '#4a2420')
        G = 1.0 + .1 * (t - 1)
        b(6, 7.6, 8 * G, 1.6, prata)
        if t == 1:
            for s_ in (-1, 1): b(6.2, 7.4, .8, 1.7, '#c4202c', x=3 * s_)
        else:
            b(5.8, 8, 2.2, 2.4, rubi)
            for s_ in (-1, 1):
                b(4.4, 6, 1, 1.2, prata, x=4.2 * G * s_); b(3.6, 4.4, 2, 1.2, prata, x=3.6 * G * s_)          # gancho de baixo
                b(7.6, 9.2, 1, 1.2, prata, x=4.6 * G * s_); b(9.2, 10, 1.8, 1.2, prata, x=4.1 * G * s_)       # gancho de cima
                if t == 3:
                    b(4.6, 7.6, .8, 1, '#2a2a30', x=5.6 * s_); b(4, 4.8, 1.6, 1, '#2a2a30', x=6.1 * s_)
                    b(9.6, 11, .9, 1.1, prata, x=2.4 * s_)
        L = {1: 22, 2: 28, 3: 31}[t]
        cor, fio = {1: ('#a8aab0', '#c4202c'), 2: ('#c4202c', '#7a1018'), 3: ('#6a0a14', '#ff3040+luz')}[t]
        a.afina(7.6, L, 2.6 * G, 1.9 * G, .8, cor, 4); a.afina(L, L + 4, 1.9 * G, .2, .8, cor, 3)
        b(8.6, L - 1, .5, .9, fio)
        if t >= 2:
            for s_ in (-1, 1): b(9, L - 1, .3, .85, fio if t == 3 else '#ff5060', x=s_ * 1.05 * G)
    elif raca == 'mumia':   # gancho de arenito → ouro e lápis → ouro, turquesa e escaravelho alado
        lamina, inlay = {1: ('#d8b880', '#a88a58'), 2: ('#e8b040', '#2850b0'), 3: ('#e8b040', '#38c8b0+luz')}[t]
        b(-1.2, 1, 2.6, 2.6, '#d8b880' if t == 1 else '#e8b040')
        if t >= 2: b(-.6, .4, 1.2, 2.8, '#2850b0' if t == 2 else '#38c8b0')
        b(1, 10, 1.8, 1.8, '#6b4428' if t == 1 else '#2850b0')
        for y in ((3, 6) if t == 1 else (2, 3.6, 5.2, 6.8, 8.4)): b(y, y + .8, 2.1, 2.1, '#d8b880' if t == 1 else '#e8b040')
        b(9.6, 12.2, 3, 3, '#d8b880' if t == 1 else '#e8b040')
        if t >= 2: b(10.4, 11.4, 1, 3.2, '#2850b0' if t == 2 else '#38c8b0')
        b(12.2, 20, 3, 1.6, lamina); b(12.6, 19.6, .8, 1.66, inlay, x=-.8)
        gancho = ((20, 23, .6, 3.2), (22.6, 25.2, 2.0, 3.2), (24.4, 26.6, 3.8, 3.0), (25.4, 27.2, 5.8, 2.8), (25.4, 27, 7.8, 2.4),
                  (24.4, 26.2, 9.4, 2.0), (22.8, 24.8, 10.4, 1.6), (21.4, 23.2, 10.8, 1.2))
        k = 1.0 + .07 * (t - 1)
        for (y0, y1, x, w) in gancho:
            b(y0, y1, w * k, 1.6, lamina, x=x * k)
            b(y0 + .1, y1 - .1, .7, 1.66, inlay, x=x * k - w * k / 2 + .45)
        if t == 3:   # escaravelho alado na guarda
            b(10, 13, 2.6, 1.8, '#3050c0', z=1.6); b(12.6, 13.4, 1.4, 1.6, '#3050c0', z=1.6)
            for s_ in (-1, 1):
                b(10.4, 12.6, 2.6, .5, '#f0f0f0', x=2.6 * s_, z=1.2); b(10.8, 12.2, 1.8, .5, '#7fb0f0', x=4.4 * s_, z=1.2)
                b(11.2, 11.9, 1.2, .5, '#2850b0', x=5.6 * s_, z=1.2)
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

def textura(raca, t, extras=()):
    metal, cabo, acento, gema = PALETA[raca][t - 1]
    gema = gema or acento
    cores = dict(metal=metal, fio=mistura(metal, (255, 255, 245), .55), ferro=mul(metal, .62), cabo=cabo,
                 couro=mul(cabo, .72), acento=acento, gema=gema, luz=mistura(gema, (255, 255, 235), .45),
                 osso=(226, 214, 186), pedra=(150, 146, 156) if t < 3 else (172, 156, 182), papel=mul(metal, 1.05),
                 preto=(28, 24, 30), folha=(96, 168, 70) if t < 3 else (120, 210, 96), no=mul(cabo, .78),
                 branco=(236, 236, 236), ferrugem=(150, 84, 46))
    nomes = LADRILHOS + [e for e in extras if e not in LADRILHOS]
    for e in nomes:
        if e.startswith('#'): cores[e] = tuple(int(e[i:i + 2], 16) for i in (1, 3, 5))   # cor própria da peça
    cols = 4 if len(nomes) <= 16 else 8
    img = Image.new('RGBA', (cols * 16, cols * 16))
    px = img.load()
    for i, nome in enumerate(nomes):
        c = cores[nome]; ox, oy = (i % cols) * 16, (i // cols) * 16
        for y in range(16):
            for x in range(16):
                f = 1.0 + (.06 if nome in ('metal', 'fio', 'gema', 'luz') or nome.startswith('#') else .1) * (ruido(x, y, i) - .5)
                if nome in ('cabo', 'no') and (x * 3 + y // 5) % 7 == 0: f *= .9          # veio
                if nome == 'couro' and (x + y) % 5 == 0: f *= .86                          # trama
                if nome == 'pedra' and ruido(x, y, 9) > .9: f *= .8
                if nome == 'papel' and (x - y) % 6 == 0: f *= .9
                if y == 0 or x == 0: f *= 1.22                                            # borda iluminada
                elif y == 15 or x == 15: f *= .7                                          # borda de sombra
                px[ox + x, oy + y] = mul(c, f) + (255,)
    return img

def uv_ladrilho(mat, nomes):
    cols = 4 if len(nomes) <= 16 else 8; tam = 16 / cols
    i = nomes.index(mat); ox, oy = (i % cols) * tam, (i // cols) * tam
    return [round(ox + .05, 3), round(oy + .05, 3), round(ox + tam - .05, 3), round(oy + tam - .05, 3)]

def materiais(arma):
    extras = []
    for (_, _, mat) in arma.pecas:
        m = mat.split('+')[0]
        if m not in LADRILHOS and m not in extras: extras.append(m)
    return LADRILHOS + extras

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
    nomes = materiais(arma); cols = 4 if len(nomes) <= 16 else 8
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
        luz_propria = mat.endswith('+luz'); mat = mat.split('+')[0]
        uv = uv_ladrilho(mat, nomes)
        el = {'from': f, 'to': tt, 'rotation': {'angle': -45, 'axis': 'z', 'origin': [8, 8, 8]},
              'faces': {fc: {'uv': uv, 'texture': '#0'} for fc in ('north', 'east', 'south', 'west', 'up', 'down')}}
        if (tier == 3 and mat in ('gema', 'luz')) or luz_propria: el['light_emission'] = 12
        if mat == 'luz' or luz_propria: el['shade'] = False
        els.append(el)
    return {'credit': 'REINOS · scripts/armas_3d.py', 'texture_size': [cols * 16, cols * 16],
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
            arma = desenho(raca, t); tex = textura(raca, t, materiais(arma)[len(LADRILHOS):])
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
