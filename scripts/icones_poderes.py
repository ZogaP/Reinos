#!/usr/bin/env python3
"""Desenha os ícones e as peças do painel de poderes em arte/painel-poderes/ (arte própria, 16x16).

Uso: python scripts/icones_poderes.py [folha.png]   -> depois rode scripts/aplicar_renaissance.py
Cada ícone é um fundo pintado por função + uma figura em letras; a letra indica a cor na paleta. As figuras estão em figuras_poderes.py.
O nome do arquivo é a chave usada pelo plugin: raca_<raça> ou <classe>_<1 a 3>.
"""
import math, sys
from pathlib import Path
from PIL import Image
from figuras_poderes import FIGURAS

SAIDA = Path(__file__).resolve().parents[1] / 'arte/painel-poderes'
FOGO = ['2a0508', '4a0a0a', '7a1408', 'b02a08', 'e04e0a', 'f8800f', 'ffb01f', 'ffd84a', 'fff29a', 'fffbe0']
AZUL = ['071330', '0b2350', '12408a', '1c6cc4', '35a0ec', '7ad4ff', 'd2f6ff']
RUBRO = ['1c0420', '3a0838', '6a0f4c', 'a81a58', 'e23c5c', 'ff7a5c', 'ffc06a']
VERDE_MAR = ['04181c', '08303a', '0f5560', '1a8488', '3cbcb0', '96ecd8', 'e8fff4']

PALETAS = dict(
    FOGO=['2a0508', '4a0a0a', '7a1408', 'b02a08', 'e04e0a', 'f8800f', 'ffb01f'], AZUL=AZUL, RUBRO=RUBRO, VERDE_MAR=VERDE_MAR,
    MATA=['06180a', '0c3014', '165222', '2a7c30', '4cae44', '92dc6a', 'dcffb0'], SOMBRA=['10061e', '220c40', '3e1870', '622ca4', '9250d8', 'c490ff', 'ecd8ff'],
    OURO=['241004', '4a240a', '844410', 'bc7418', 'e8a82c', 'ffd866', 'fff6c4'], SANGUE=['1c0206', '3a060c', '640c14', '961820', 'cc3430', 'f4705a', 'ffc0a0'],
    TERRA=['180c06', '32190c', '563016', '805026', 'ae7a40', 'd8ac70', 'f8e0b0'], NOITE=['060820', '10143c', '20286a', '384aa0', '6078d4', '9cb4f8', 'e0ecff'],
    ROSA=['20061c', '460e3a', '7c1e60', 'b83c88', 'e870b0', 'ffb0d4', 'ffe8f2'], VENENO=['0a1206', '18280a', '304a10', '54781a', '86ac2c', 'bce05a', 'f0ffb4'])
CORES = dict(w='ffffff', W='fff2d8', s='c3d6e6', g='8a9db0', h='4c5a6c', k='14101a', y='ffe07a', o='f0a92c', O='a8641a', r='e0303a', R='8c1626', p='ffa4b0', b='9a6234', B='5e3820',
             t='d9a066', T='f4c898', n='5cc04a', N='2a7030', l='b8f070', c='7ce6f6', C='2a8fb0', u='3a6fe0', U='1c3a8c', v='a860e8', V='5a2a9c', m='f060c8', f='ff8a2a')


def cor(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def tom(paleta, t): return cor(paleta[int(max(0, min(.9999, t)) * len(paleta))])
def ruido(x, y, s=0): v = math.sin(x * 12.9898 + y * 78.233 + s * 37.7) * 43758.5453; return v - math.floor(v)


def fundo(f):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16): im.putpixel((x, y), f(x, y) + (255,))
    return im


def figura(im, linhas, paleta, oy=0):
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c in paleta and 0 <= y + oy < im.height: im.putpixel((x, y + oy), cor(paleta[c]) + (255,))
    return im


def pintar_fundo(tipo, paleta):
    def f(x, y):
        dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy); a = math.atan2(dy, dx); g = (ruido(x, y) - .5) * .10
        if tipo == 'raios': t = .74 - .034 * r + (.16 if math.cos(a * 8) > .25 and r > 4 else -.08)
        elif tipo == 'riscos': t = .22 + .30 * (x + 15 - y) / 30 + (.30 if (x + y) % 5 == 0 and ruido(x + y, 3) > .25 else 0)
        elif tipo == 'vento': t = .36 + (.28 if y % 4 == 1 and ruido(x // 5, y, 4) > .35 else 0) + .10 * x / 15
        elif tipo == 'ondas': t = .42 + .20 * math.sin(y * 1.3 + math.sin(x * .8) * 1.4)
        elif tipo == 'bruma': t = .40 + .17 * math.sin(x * .9 + y * .5) * math.cos(y * .8 - x * .3) + .02 * dy
        elif tipo == 'lua': t = .95 if math.hypot(x - 11, y - 4.5) < 4.2 else .52 - .035 * math.hypot(x - 11, y - 4.5)
        elif tipo == 'cruzes': t = .70 - .045 * r + (.30 if any(abs(x - cx) + abs(y - cy) <= 1 for cx, cy in ((1, 6), (14, 3), (14, 10), (1, 13))) else 0)
        else: t = .92 - .070 * r
        return tom(PALETAS[paleta], t + g)
    return fundo(f)


def desenhar(tipo, paleta, texto):
    linhas = texto.strip('\n').split('\n'); w, h = max(map(len, linhas)), len(linhas)
    if w > 16 or h > 16: raise SystemExit(f'figura {w}x{h} não cabe em 16x16')
    im = pintar_fundo(tipo.rstrip('~'), paleta); ox, oy = (16 - w) // 2, (16 - h) // 2
    pontos = {(x + ox, y + oy): c for y, l in enumerate(linhas) for x, c in enumerate(l) if c != '.'}
    if not tipo.endswith('~'):
        borda = tuple(int(v * .55) for v in cor(PALETAS[paleta][0])) + (255,)
        for x, y in pontos:
            for vx, vy in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if (vx, vy) not in pontos and 0 <= vx < 16 and 0 <= vy < 16: im.putpixel((vx, vy), borda)
    for p, c in pontos.items(): im.putpixel(p, cor(CORES[c]) + (255,))
    return im


def raca_draconiano():
    def f(x, y):
        dx, dy = x - 4.5, y - 8.6
        if dx <= 0: return tom(FOGO, .06 + .10 * ruido(x, y))
        d = abs(dy + .5 * math.sin(x * 1.1)) / (1 + dx * .62)
        return tom(FOGO, 1.02 - d * .62 - dx * .028 + (ruido(x, y, 2) - .5) * .17)
    return figura(fundo(f), [
        '..k.k...........', '.kakak..........', '.kbakak.........', '..kbbakkk.......', '.kbbbbbbak......', 'kbcbbyebbak.....', 'kccbbbbbbbk.....', 'kccbbccwkw......',
        'kccbbk..........', 'kdccbk..........', 'kdcccbcwkw......', 'kddcccccck......', '.kddddddk.......', '.kkddkkk........', '..kkk...........'],
        dict(k='1c0407', a='ffb35a', b='c23a1e', c='8c1f18', d='5a1014', y='fff29a', e='1c0407', w='fff6dc'), 1)


def guerreiro_1():
    """Investida: espada em disparada com riscos de velocidade."""
    def f(x, y):
        u, v = (x + 15 - y) / 30, x + y - 15; t = .10 + .30 * u + .08 * ruido(x, y)
        for c, w in ((-7, .9), (-3, .5), (4, .6), (8, .9)):
            if abs(v - c) <= w and u < .62 + .03 * c / 8: t = .35 + .55 * u
        if 2.6 < abs(v) <= 4.2 and u > .45: t = .55 + .40 * u
        return tom(AZUL, t)
    return figura(fundo(f), [
        '...........kkkk.', '..........kwwsk.', '.........kwwwsk.', '........kwwwsgk.', '.......kwwwsgk..', '......kwwwsgk...', '.....kwwwsgk....', '.kk.kwwwsgk.....',
        '.kyokwwsgk......', '.kyookwgk.......', '..kyookk........', '..kkyyook.......', '.kbkkyyok.......', 'kbbk.kkkk.......', 'kobk............', '.kk.............'],
        dict(k='081024', w='ffffff', s='c3d6e6', g='7c95b0', o='f0a92c', y='ffe07a', b='8a5228'))


def guerreiro_2():
    """Grito provocador: boca aberta com ondas em volta."""
    def f(x, y):
        dx, dy = x - 7.5, (y - 7.8) * 1.12; r = math.hypot(dx, dy)
        t = .80 - .034 * r + (.20 if math.cos(math.atan2(dy, dx) * 10) > .2 and r > 5.2 else -.08) + (ruido(x, y) - .5) * .10
        return tom(RUBRO, t + (.15 if r < 6.2 else 0))
    return figura(fundo(f), [
        '....kkkkkkkk....', '...krrrrrrrrk...', '..krooorroorrk..', '.krokkkkkkkkork.', '.krkwwwwwwwwkrk.', 'krrkwdwwdwwdkrrk', 'krkkkkkkkkkkkkrk', 'krkkmmmmmmmmkkrk',
        'krkkmmppppmmkkrk', 'krrkmppqqppmkrrk', '.krkwpqqqqpwkrk.', '.krrkwwdwwwkrrk.', '..krrkkkkkkrrk..', '...krrrrrrrrk...', '....kkkkkkkk....'],
        dict(k='22040f', r='c2203a', o='ff7a6a', w='fff4e0', d='c9b196', m='5c0a22', p='d8405a', q='ff8f94'))


def guerreiro_3():
    """Escudo de ferro: escudo de aço com brilho atrás."""
    def f(x, y):
        dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy)
        return tom(VERDE_MAR, 1.02 - .066 * r + (ruido(x, y) - .5) * .12 + (.18 if abs(abs(dx) - abs(dy)) < .8 and r > 5 else 0))
    return figura(fundo(f), [
        '................', '..kkkkkkkkkkkk..', '..kwwwwwsssssk..', '..kwggghhggdsk..', '..kwgwwhhsgdsk..', '..kwgwwhhsgdsk..', '..kwhhhyyhhhsk..', '..kwhhhyyhhhsk..',
        '..kwgwwhhsgdsk..', '..kwgwshhsgdsk..', '...kwgshhggsk...', '...kwsghhgdsk...', '....kwshhdsk....', '.....kwhhsk.....', '......kwsk......', '.......kk.......'],
        dict(k='0a1418', w='ffffff', s='7d8b99', g='b4c2cc', d='66747f', h='5a6b7c', y='ffd25a'))


def moldura(claro, meio, escuro):
    im = Image.new('RGBA', (20, 20), (12, 12, 14, 255))
    for i in range(1, 19):
        for x, y, c in ((i, 18, escuro), (18, i, escuro), (i, 1, claro), (1, i, claro)): im.putpixel((x, y), cor(c) + (255,))
    im.putpixel((18, 1), cor(meio) + (255,)); im.putpixel((1, 18), cor(meio) + (255,))
    return im


def sombra():
    """Oito quadros: a parte escura encolhe de cima para baixo conforme o poder volta."""
    im = Image.new('RGBA', (128, 16))
    for q in range(8):
        for y in range(16):
            for x in range(16): im.putpixel((q * 16 + x, y), (0, 0, 0, 112 if y < (q + 1) * 2 else 26))  # alfa mínimo mantém a largura do glifo
    return im


NUMEROS = ['.###. #...# #..## #.#.# ##..# #...# .###.', '..#.. .##.. ..#.. ..#.. ..#.. ..#.. #####', '.###. #...# ....# ..##. .#... #...# #####', '.###. #...# ....# ..##. ....# #...# .###.',
           '...## ..#.# .#..# #...# ##### ....# ....#', '##### #.... ####. ....# ....# #...# .###.', '..##. .#... #.... ####. #...# #...# .###.', '##### #...# ....# ...#. ..#.. ..#.. ..#..',
           '.###. #...# #...# .###. #...# #...# .###.', '.###. #...# #...# .#### ....# ...#. .##..']


def numeros():
    im = Image.new('RGBA', (60, 7))
    for n, d in enumerate(NUMEROS):
        for y, linha in enumerate(d.split()):
            for x, c in enumerate(linha):
                if c == '#': im.putpixel((n * 6 + x, y), (255, 255, 255, 255))
    return im


def teclas():
    """Selos 7x8: clique esquerdo, clique direito, F e Q."""
    im = Image.new('RGBA', (28, 8), cor('18181c') + (255,)); mouse = '.aa.bb.', '.aa.bb.', '.aa.bb.', '.......', '.ccccc.', '.ccccc.'
    for s, (a, b) in enumerate((('ffcd46', '96969c'), ('96969c', 'ffcd46'))):
        for y, linha in enumerate(mouse):
            for x, c in enumerate(linha):
                if c != '.': im.putpixel((s * 7 + x, y + 1), cor(dict(a=a, b=b, c='96969c')[c]) + (255,))
    for s, letra in ((2, ('####', '#...', '###.', '#...', '#...')), (3, ('.##.', '#..#', '#..#', '#.#.', '.#.#'))):
        for y, linha in enumerate(letra):
            for x, c in enumerate(linha):
                if c == '#': im.putpixel((s * 7 + 2 + x, y + 1 + (y >= 0)), (255, 255, 255, 255))
    return im


ICONES = {f.__name__: f for f in (raca_draconiano, guerreiro_1, guerreiro_2, guerreiro_3)} | {n: (lambda d=d: desenhar(*d)) for n, d in FIGURAS.items()}
PECAS = {'moldura_pronta': lambda: moldura('e8f0de', 'c4d0be', '96a492'), 'moldura_recarga': lambda: moldura('96969a', '76767a', '525258'),
         'sombra': sombra, 'numeros': numeros, 'teclas': teclas}

if __name__ == '__main__':
    feitos = {k: f() for k, f in (ICONES | PECAS).items()}
    for pasta, nomes in (('icones', ICONES), ('pecas', PECAS)):
        (SAIDA / pasta).mkdir(parents=True, exist_ok=True)
        for n in nomes: feitos[n].save(SAIDA / pasta / f'{n}.png', optimize=True)
    if len(sys.argv) > 1:  # folha para revisar: raças em cima, depois uma classe a cada três ícones
        from PIL import ImageDraw
        nomes = sorted(ICONES, key=lambda n: (not n.startswith('raca_'), n)); col = 12; folha = Image.new('RGB', (col * 118, -(-len(nomes) // col) * 128), (40, 42, 46)); d = ImageDraw.Draw(folha)
        for i, n in enumerate(nomes):
            x, y = i % col * 118 + 3, i // col * 128 + 2; folha.paste(feitos[n].resize((112, 112), 0), (x, y)); d.text((x, y + 113), n.removeprefix('raca_'), fill='white')
        folha.save(sys.argv[1])
    print(len(ICONES), 'icones em', SAIDA)
