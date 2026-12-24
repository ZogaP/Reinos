"""Base da coleção A03: liga ao estúdio da A02 (só leitura), acrescenta materiais das novas raças e moldes de forma."""
import math, sys
import numpy as np  # noqa: F401
from pathlib import Path
AQUI = Path(__file__).resolve().parent
A02 = AQUI.parents[1] / 'A02'
sys.path.insert(0, str(A02 / 'scripts'))
from reinos_studio import paleta as PL, pintura as PT  # noqa: E402
from reinos_studio.nucleo import Modelo  # noqa: E402,F401
from reinos_studio.componentes import *  # noqa: E402,F401,F403

NOVAS = {  # rampa: (seis tons do escuro ao claro, padrão de pintura, tom de base)
    'latao': ('3b2412 6b451b 9f6f22 cf9f36 edcf66 fcf0b0', 'metal', 3), 'cobre': ('3a1410 6e2a1c a74a2a d5774a efa878 fcd8b4', 'metal', 2.8), 'violeta': ('2a0b4a 521a8c 8232c9 b55cf0 dc9cff f8e6ff', 'gema', 2.8),
    'crepusculo': ('150f24 281d40 41335f 675490 9a86c4 d6c9f0', 'metal', 2.6), 'sucata': ('2a1a1a 4d2e26 7b4630 a2603a bf8552 d8b083', 'metal', 2.7), 'veneno': ('10290f 1f4f17 3f8420 71bd2d aee84f ecffae', 'gema', 2.9),
    'osso': ('3f302c 6f5a4a 9f886a c9b58d e7dbb7 fbf6de', 'metal', 3.1), 'sangue': ('22060c 4c0a16 7f1220 b31f2b db4a48 f79a86', 'gema', 2.7), 'escama': ('2b0b12 5a1620 8e2826 bf4531 e27a49 f8bd7c', 'escama', 2.6),
    'sepulcro': ('16191d 2a3034 434c50 657074 8f9b9a c2cbc4', 'metal', 2.6), 'ectoplasma': ('06302f 0e5a55 17917f 36cba6 8ff5cf eafff2', 'gema', 3), 'luar': ('1b2340 36446f 5a71a3 8fa9cf c5d8ee f7fcff', 'metal', 3.2),
    'petala': ('5a1446 93286a cf4e92 f285b5 ffbdd6 fff0f4', 'pano', 3), 'asa': ('2c5c7a 4f93ad 7cc6d3 aee8e6 d8f9f1 ffffff', 'chapado', 3), 'estrela': ('7a4a10 b87a18 f0b429 ffdc5e fff3a6 ffffff', 'gema', 3),
    'lapis': ('0c1546 15246f 2340a4 3b66d0 6f98ea b6d2fb', 'gema', 2.5), 'turquesa': ('073a45 0e626b 159796 3fc7b4 8fe9cf e2fff1', 'gema', 2.8), 'linho': ('5b4632 88704f b59d74 d6c29a ebdfbf faf4e0', 'cinta', 3),
    'bambu': ('2e3310 55601c 84912c b1b944 d6d66e f2efab', 'metal', 2.9), 'vento': ('3c6f7c 6aa3a9 9fd0cd c9ebe2 e8faf2 ffffff', 'chapado', 3), 'quitina': ('120d14 241a26 3c2c3c 5d4659 87697d b89aa8', 'metal', 2.4),
    'seda': ('6b6680 9c99b3 c4c4d6 e2e4ee f5f7fb ffffff', 'chapado', 3), 'laca': ('3b0b10 741417 ad2520 da472c f47d45 ffc080', 'metal', 2.5), 'papel': ('7a5e46 b1916b d9bd8e f0ddb0 fbf1d2 ffffff', 'pano', 3),
    'fatuo': ('101d5c 1c48a8 2f8ae0 5fc8f7 b2f0ff ffffff', 'gema', 3), 'freixo': ('33241d 5a4231 84664a ab8a64 cdb088 e9d6b0', 'madeira', 2.9), 'runa': ('0d2a5e 1a5aa8 38a0e0 7fd8f7 c9f6ff ffffff', 'chapado', 4),
    'ambar': ('4a1d08 8a3c0c cc6f14 f5a62b ffd765 fff6c0', 'gema', 3), 'pano_negro': ('0d0a12 1b1522 2d2433 443848 615263 85748a', 'pano', 2.6), 'couro_verde': ('1b2413 303d1d 4d5a2a 6d7a3a 929c55 bcc283', 'couro', 2.7),
}
for k, (t, p, b) in NOVAS.items(): PL.RAMPAS[k] = PL._r(t); PT.PADRAO[k] = (p, b)


def modelo(raca, nivel, nome, familia, base, **k):
    """Os três níveis de uma arma racial: comum, raro e lendário (o quarto estágio do jogo reaproveita o terceiro, com brilho)."""
    return Modelo(f'{raca}_{nivel}', nome=nome, raca=raca, familia=familia, raridade=('comum', 'raro', 'lendario')[nivel - 1], base=base, oficial=f'{raca}_{nivel}', nivel=nivel, **k)


def arco(cx, cy, r, a0, a1, n):
    """Pontos de um arco; ângulo 0 aponta para +X e cresce para cima."""
    return [(cx + math.cos(math.radians(a0 + (a1 - a0) * i / n)) * r, cy + math.sin(math.radians(a0 + (a1 - a0) * i / n)) * r) for i in range(n + 1)]


def roda(m, nome, cx, cy, r, larg, prof, mat, n=8, giro=0, z=8, **o):
    """Anel fechado de n lados."""
    P = arco(cx, cy, r, giro, giro + 360, n)
    for i, (p, q) in enumerate(zip(P, P[1:])): m.segmento(f'{nome}_{i + 1}', p, q, larg, prof - (.04 if i % 2 else 0), mat, z=z, sobra=larg * .2, sem_id=nome, **o)


def dentes(m, nome, cx, cy, r, tam, prof, mat, n=8, giro=0, z=8, comp=1.6):
    """Dentes de engrenagem ou raios para fora do anel."""
    for i in range(n):
        a = math.radians(giro + 360 / n * i); c, s = math.cos(a), math.sin(a)
        m.segmento(f'{nome}_{i + 1}', (cx + c * (r - .5), cy + s * (r - .5)), (cx + c * (r + comp), cy + s * (r + comp)), tam, prof, mat, z=z, sem_id=nome)


def lamina_curva(m, nome, pts, largs, mat, fio=None, lado=1, prof=1.6, z=8, ponta=True, brilho_fio=0, sobra=.5):
    """Lâmina ao longo de uma curva, com o fio claro do lado `lado` (à direita de quem sobe a curva)."""
    n = len(pts) - 1; largs = largs if isinstance(largs, (list, tuple)) else [largs] * n; fio = fio or mat.split(':')[0] + ':metal@4.4'
    for i, (p, q) in enumerate(zip(pts, pts[1:])):
        dx, dy = q[0] - p[0], q[1] - p[1]; L = math.hypot(dx, dy); nx, ny = dy / L * lado, -dx / L * lado; w = largs[i]
        m.segmento(f'{nome}_{i + 1}', p, q, w, prof - (.04 if i % 2 else 0), mat, z=z, sobra=sobra)
        k = w / 2 + .2; m.segmento(f'{nome}_fio_{i + 1}', (p[0] + nx * k, p[1] + ny * k), (q[0] + nx * k, q[1] + ny * k), 1.2, prof * .5 - (.04 if i % 2 else 0), fio, z=z, sobra=sobra + .35, brilho=brilho_fio)
    if ponta:  # a lâmina afina em dois lances encostados no fio, em vez de terminar reta
        (a, b), (c, d) = pts[-2:]; L = math.hypot(c - a, d - b); ux, uy = (c - a) / L, (d - b) / L; nx, ny = uy * lado, -ux * lado; w = largs[-1]; x, y = c, d; cru = mat.split(':')[0]
        for i, (k, comp, des) in enumerate(((.72, .8, .1), (.42, .85, .2))):
            q = (x + ux * w * comp, y + uy * w * comp); o = w * des
            m.segmento(f'{nome}_ponta_{i + 1}', (x + nx * o, y + ny * o), (q[0] + nx * o, q[1] + ny * o), max(.8, w * k), prof * (.8 - .2 * i), fio if i else cru + ':metal@3.8', z=z, sobra=.3, brilho=brilho_fio if i else 0); x, y = q


def espinho(m, nome, p, q, w, prof, mat, z=8, **o):
    """Espinho em dois lances: base grossa e ponta fina."""
    mx, my = p[0] + (q[0] - p[0]) * .55, p[1] + (q[1] - p[1]) * .55
    m.segmento(nome, p, (mx, my), w, prof, mat, z=z, sobra=.2, **o); m.segmento(nome + '_ponta', (mx, my), q, w * .55, prof * .7, mat, z=z, sobra=.1, tom=.8, **o)


def caveira(m, c, s=1.0, mat='osso', olhos='vazio:chapado@0', brilho=0):
    """Caveira de frente, com órbitas, nariz e dentes pintados. `c` é o centro do crânio."""
    x, y, z = c; o = olhos.split(':')[0]; t = 4 if brilho else 1; w = round(6 * s)
    rosto = ['444444', '444443', 'oo33oo', 'oo33oo', '33nn33'] if w >= 6 else ['4444', '4443', 'o33o', '3nn3']
    m.cx('cranio', (x, y, z), (w, len(rosto), w * .85), mat, px={'frente': (rosto, {'o': (o, t), 'n': ('vazio', 1)})})
    m.cx('mandibula', (x, y - len(rosto) / 2 - .8, z + .1), (w - 2, 2, w * .7), mat, px={'frente': (['3v3v' if w >= 6 else '33', '4v4v' if w >= 6 else '44'], {'v': ('vazio', 1)})})


def corda(m, y0, y1, larg=2.8, mat='pano_cru:cinta', nome='amarra', x=8, z=8):
    m.caixa(nome, (x - larg / 2, y0, z - larg / 2), (x + larg / 2, y1, z + larg / 2), mat)
