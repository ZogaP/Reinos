#!/usr/bin/env python3
"""Skins próprias de múmia e vampiro (cidadãos, rei e ícone da raça) dentro do REINOS-pack.zip.

Até a 0.5.0 as duas raças usavam a skin do morto-vivo. Aqui cada uma ganha 4 variantes por sexo,
um rei e o ícone do menu. Os PNGs ficam no pack (para os manequins dos cidadãos) e também em
arte/skins/ para quem for assinar as skins dos jogadores no MineSkin.

Rodar de novo gera exatamente os mesmos arquivos (sementes fixas).
"""
from pathlib import Path
import io, json, random, zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
SAIDA = ROOT / 'arte/skins'

# (u, v) da camada de base e da camada de fora; tamanho w, h, d; altura do pé da peça no corpo
PARTES = {
    'cabeca': ((0, 0), (32, 0), (8, 8, 8), 24),
    'corpo': ((16, 16), (16, 32), (8, 12, 4), 12),
    'braco_d': ((40, 16), (40, 32), (4, 12, 4), 12),
    'braco_e': ((32, 48), (48, 48), (4, 12, 4), 12),
    'perna_d': ((0, 16), (0, 32), (4, 12, 4), 0),
    'perna_e': ((16, 48), (0, 48), (4, 12, 4), 0),
}


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def escurece(c, k):
    return tuple(v * k for v in c)


class Pintor:
    def __init__(self, semente, slim):
        self.img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
        self.rnd = random.Random(semente)
        self.slim = slim

    def faces(self, parte, fora=False):
        """Gera (nome da face, x, y, largura, altura, posição na imagem) de cada pixel da peça."""
        (uv0, uv1, (w, h, d), base) = PARTES[parte]
        if parte.startswith('braco') and self.slim:
            w = 3
        u, v = uv1 if fora else uv0
        rects = {
            'cima': (u + d, v, w, d), 'baixo': (u + d + w, v, w, d),
            'dir': (u, v + d, d, h), 'frente': (u + d, v + d, w, h),
            'esq': (u + d + w, v + d, d, h), 'costas': (u + 2 * d + w, v + d, w, h),
        }
        volta = {'frente': 0, 'esq': w, 'costas': w + d, 'dir': 2 * w + d}
        for nome, (x0, y0, fw, fh) in rects.items():
            for y in range(fh):
                for x in range(fw):
                    altura = base + (fh - 1 - y) if nome not in ('cima', 'baixo') else base + (h if nome == 'cima' else 0)
                    yield nome, x, y, fw, fh, altura, volta.get(nome, 0) + x, (x0 + x, y0 + y)

    def pinta(self, parte, fn, fora=False):
        for nome, x, y, fw, fh, alt, volta, pos in self.faces(parte, fora):
            c = fn(nome, x, y, fw, fh, alt, volta)
            if c is None:
                continue
            if len(c) == 3:
                c = c + (255,)
            self.img.putpixel(pos, clamp(c[:3]) + (c[3],))

    def ruido(self, c, n=6):
        d = self.rnd.randint(-n, n)
        return tuple(v + d for v in c)

    def no_rosto(self, x, y, cor):
        """Pinta um pixel da frente da cabeça (x, y de 0 a 7)."""
        self.img.putpixel((8 + x, 8 + y), clamp(cor) + (255,))

    def no_rosto_fora(self, x, y, cor):
        self.img.putpixel((40 + x, 8 + y), clamp(cor) + (255,))


# ---------------------------------------------------------------- múmia

MUMIA_LINHO = [(208, 196, 160), (196, 178, 132), (170, 160, 140), (168, 140, 100)]
MUMIA_OLHO = [(250, 214, 80), (120, 240, 140), (120, 200, 255), (255, 150, 60)]
OURO = (214, 170, 66)
LAPIS = (40, 70, 150)


def mumia(var, mulher, rei=False):
    p = Pintor(1000 + var * 7 + (500 if mulher else 0) + (99 if rei else 0), mulher)
    linho = MUMIA_LINHO[var]
    pele = (62, 48, 36)
    sombra = escurece(linho, 0.78)

    def faixa(nome, x, y, fw, fh, alt, volta, deslocar=0):
        # faixas de 2 px que dão a volta no corpo, um pouco tortas; costura escura entre elas
        k = alt * 2 + volta // 3 + deslocar
        if k % 4 == 3:
            return p.ruido(sombra, 4)
        if p.rnd.random() < 0.008:
            return p.ruido(pele, 4)  # buraco mostrando a pele seca
        luz = 1.06 if nome in ('frente', 'cima') else 0.92 if nome == 'costas' else 1.0
        return p.ruido(escurece(linho, luz), 7)

    for parte in PARTES:
        p.pinta(parte, faixa)

    # rosto: fresta escura dos olhos, olhos que brilham, boca
    for x in range(1, 7):
        p.no_rosto(x, 3, pele)
    p.no_rosto(2, 3, MUMIA_OLHO[var]); p.no_rosto(5, 3, MUMIA_OLHO[var])
    p.no_rosto(3, 5, pele); p.no_rosto(4, 5, pele)
    p.no_rosto(3, 4, sombra)

    # pontas soltas na camada de fora: uma no ombro, uma na perna, uma na cabeça
    p.img.putpixel((20 + 6, 36), clamp(escurece(linho, 0.95)) + (255,))
    p.img.putpixel((20 + 6, 37), clamp(escurece(linho, 0.88)) + (255,))
    p.img.putpixel((4 + 1, 44), clamp(sombra) + (255,))
    p.img.putpixel((4 + 1, 45), clamp(sombra) + (255,))
    p.no_rosto_fora(6, 1, escurece(linho, 0.95)); p.no_rosto_fora(7, 2, sombra)

    if mulher or var in (1, 3) or rei:
        # colar largo de ouro e lápis-lazúli no peito e nos ombros
        for x in range(8):
            for y, cor in ((0, OURO), (1, LAPIS if x % 2 else OURO), (2, OURO if 1 < x < 6 else None)):
                if cor:
                    p.img.putpixel((20 + x, 20 + y), clamp(p.ruido(cor, 8)) + (255,))
        for x in range(8):
            p.img.putpixel((32 + x, 20), clamp(OURO) + (255,))
    if mulher:
        # tiara de ouro com uma pedra na testa
        for x in range(8):
            p.no_rosto_fora(x, 1, p.ruido(OURO, 8))
        p.no_rosto_fora(3, 1, LAPIS); p.no_rosto_fora(4, 1, LAPIS)
        for x in range(8):
            for face_x in (0, 16, 24):
                p.img.putpixel((32 + face_x + x, 9), clamp(p.ruido(OURO, 8)) + (255,))
    if rei:
        # toucado de faraó listrado (camada de fora da cabeça) e faixa dourada na cintura
        def toucado(nome, x, y, fw, fh, alt, volta):
            if nome == 'baixo':
                return None
            if nome == 'frente' and 1 <= x <= 6 and y >= 2:
                return None  # rosto livre
            if nome == 'cima':
                return p.ruido(OURO if (x + y) % 2 else LAPIS, 6)
            return p.ruido(OURO if (alt * 2 + y) % 2 else LAPIS, 6)
        p.pinta('cabeca', toucado, fora=True)
        p.no_rosto_fora(3, 0, (190, 30, 40)); p.no_rosto_fora(4, 0, (190, 30, 40))  # cobra na testa
        # abas do toucado caindo nos ombros: frente e costas do corpo, camada de fora
        for y in range(5):
            for x in (0, 1, 6, 7):
                cor = OURO if y % 2 == 0 else LAPIS
                p.img.putpixel((20 + x, 36 + y), clamp(p.ruido(cor, 6)) + (255,))
            for x in range(8):
                p.img.putpixel((32 + x, 36 + y), clamp(p.ruido(OURO if y % 2 == 0 else LAPIS, 6)) + (255,))
        for x in range(8):
            for y in (8, 9):
                p.img.putpixel((20 + x, 20 + y), clamp(p.ruido(OURO, 6)) + (255,))
    return p.img


# ---------------------------------------------------------------- vampiro

VAMP_PELE = [(222, 214, 216), (206, 210, 222), (230, 222, 210), (200, 196, 204)]
VAMP_CABELO = [(24, 20, 26), (206, 206, 214), (96, 22, 28), (66, 44, 34)]
VAMP_ROUPA = [(30, 26, 36), (58, 18, 28), (26, 30, 46), (44, 40, 42)]
VAMP_FORRO = [(150, 22, 36), (180, 150, 70), (130, 24, 60), (150, 22, 36)]
OLHO_VAMP = (210, 20, 30)


def vampiro(var, mulher, rei=False):
    p = Pintor(2000 + var * 7 + (500 if mulher else 0) + (99 if rei else 0), mulher)
    pele = VAMP_PELE[var]
    cabelo = VAMP_CABELO[var]
    roupa = (40, 16, 48) if rei else VAMP_ROUPA[var]
    forro = OURO if rei else VAMP_FORRO[var]
    camisa = (226, 222, 214)

    def cabeca(nome, x, y, fw, fh, alt, volta):
        if nome == 'cima':
            return p.ruido(cabelo, 6)
        if nome == 'baixo':
            return p.ruido(pele, 3)
        if nome == 'costas':
            return p.ruido(cabelo, 6)
        if nome in ('esq', 'dir'):
            return p.ruido(cabelo if y < (5 if mulher else 3) or (nome == 'esq' and x > 4) or (nome == 'dir' and x < 3) else pele, 5)
        # frente: cabelo penteado para trás com bico no meio da testa
        if y == 0 or (y == 1 and x not in (3, 4)) or (mulher and x in (0, 7) and y < 6):
            return p.ruido(cabelo, 6)
        return p.ruido(pele, 3)

    p.pinta('cabeca', cabeca)
    sombra_olho = escurece(pele, 0.72)
    for x in (1, 2, 5, 6):
        p.no_rosto(x, 3, sombra_olho)
    p.no_rosto(2, 4, (240, 240, 240)); p.no_rosto(1, 4, OLHO_VAMP)
    p.no_rosto(5, 4, OLHO_VAMP); p.no_rosto(6, 4, (240, 240, 240))
    for x in (3, 4):
        p.no_rosto(x, 6, (70, 20, 30))
    p.no_rosto(3, 7, (250, 250, 250)); p.no_rosto(4, 7, escurece(pele, 0.9))  # presa
    p.no_rosto(4, 5, escurece(pele, 0.85))
    if mulher:
        p.no_rosto(3, 6, (150, 20, 40)); p.no_rosto(4, 6, (150, 20, 40))
        # cabelo comprido caindo nas costas (camada de fora do corpo, atrás)
        for x in range(8):
            for y in range(7 if var != 1 else 9):
                p.img.putpixel((32 + x, 36 + y), clamp(p.ruido(cabelo, 6)) + (255,))
        for x in range(8):
            for y in range(1, 6):
                if x in (0, 7):
                    p.no_rosto_fora(x, y, p.ruido(cabelo, 6))

    def corpo(nome, x, y, fw, fh, alt, volta):
        if nome == 'frente':
            if mulher:
                if y <= 1 and 2 <= x <= 5:
                    return p.ruido(pele, 3)  # decote
                if y == 2 and 2 <= x <= 5:
                    return (150, 20, 30) if x in (3, 4) else (20, 14, 20)  # gargantilha com rubi
                if 4 <= y <= 9 and x in (3, 4):
                    return (200, 180, 120) if y % 2 else escurece(roupa, 0.7)  # laço do corpete
                return p.ruido(escurece(roupa, 1.15 if y < 8 else 1.0), 5)
            if 2 <= x <= 5 and y <= 3:
                return p.ruido(camisa, 5)  # gravata de renda
            if x in (3, 4) and y <= 7:
                return p.ruido(escurece(camisa, 0.9), 4)
            if x in (2, 5) and y >= 4:
                return p.ruido(forro, 6)   # borda do casaco aberto
            if y == 8:
                return (60, 40, 30)        # cinto
            if x in (3, 4) and y in (5, 7, 10):
                return OURO
            return p.ruido(roupa, 5)
        if nome == 'costas':
            return p.ruido(escurece(roupa, 0.92), 5)
        return p.ruido(roupa, 5)

    p.pinta('corpo', corpo)

    def braco(nome, x, y, fw, fh, alt, volta):
        if nome == 'baixo' or (nome != 'cima' and y >= fh - 2):
            return p.ruido(pele, 3)  # mão
        if nome != 'cima' and y == fh - 3:
            return p.ruido(forro if not mulher else camisa, 5)  # punho
        return p.ruido(roupa if not mulher else escurece(roupa, 1.1), 5)

    p.pinta('braco_d', braco); p.pinta('braco_e', braco)

    def perna(nome, x, y, fw, fh, alt, volta):
        if mulher and alt >= 3:
            return p.ruido(escurece(roupa, 0.85 + 0.03 * (alt % 3)), 4)  # saia longa
        if alt <= 2:
            return p.ruido((18, 14, 18), 3)  # bota
        return p.ruido((34, 30, 36), 4)

    p.pinta('perna_d', perna); p.pinta('perna_e', perna)

    # capa na camada de fora: costas do corpo, com borda do forro
    if not mulher:
        def capa(nome, x, y, fw, fh, alt, volta):
            if nome == 'costas':
                return p.ruido(forro, 6) if x in (0, fw - 1) else p.ruido(escurece(roupa, 0.8), 4)
            if nome in ('esq', 'dir') and y < 4:
                return p.ruido(escurece(roupa, 0.8), 4)
            return None
        p.pinta('corpo', capa, fora=True)
    if rei:
        # bordado de ouro no peito e medalhão
        for y in range(2, 11, 2):
            for x in (1, 6):
                p.img.putpixel((20 + x, 20 + y), clamp(OURO) + (255,))
        p.img.putpixel((20 + 3, 20 + 6), (190, 22, 40, 255)); p.img.putpixel((20 + 4, 20 + 6), (190, 22, 40, 255))
    return p.img


# ---------------------------------------------------------------- humano

HUM_PELE = [(232, 190, 160), (212, 164, 126), (178, 126, 90), (120, 82, 58)]
HUM_CABELO = [(96, 62, 38), (34, 28, 26), (212, 172, 96), (150, 72, 38)]
HUM_OLHO = [(60, 110, 170), (90, 60, 40), (70, 130, 70), (60, 60, 60)]
HUM_ROUPA = [(56, 88, 140), (64, 110, 62), (130, 56, 44), (110, 108, 104)]
COURO = (104, 70, 44)
ARMINHO = (236, 234, 228)
PURPURA = (92, 36, 110)


def humano(var, mulher, rei=False, anciao=False):
    p = Pintor(3000 + var * 7 + (500 if mulher else 0) + (99 if rei else 0) + (55 if anciao else 0), mulher)
    pele = HUM_PELE[var]
    cabelo = (176, 172, 168) if anciao else HUM_CABELO[var]
    roupa = PURPURA if rei else HUM_ROUPA[var]
    calca = (70, 52, 40) if var % 2 else (52, 50, 60)
    sombra_pele = escurece(pele, 0.82)

    def cabeca(nome, x, y, fw, fh, alt, volta):
        if nome == 'baixo':
            return p.ruido(sombra_pele, 3)
        if nome == 'cima' or nome == 'costas':
            return p.ruido(cabelo, 7)
        if nome in ('esq', 'dir'):
            perto_rosto = (nome == 'esq' and x < 2) or (nome == 'dir' and x > 5)
            if y < 2 or (not perto_rosto and y < (8 if mulher else 5)):
                return p.ruido(cabelo, 7)
            return p.ruido(pele if y < 7 else sombra_pele, 3)
        # frente
        if y == 0 or (y == 1 and (x < 2 or x > 5 or mulher)):
            return p.ruido(cabelo, 7)
        if mulher and x in (0, 7) and y < 7:
            return p.ruido(cabelo, 7)
        return p.ruido(pele, 3)

    p.pinta('cabeca', cabeca)
    # rosto: sobrancelhas, olhos, nariz, boca
    for x in (1, 2, 5, 6):
        p.no_rosto(x, 2 if not mulher else 3, escurece(cabelo, 0.8))
    yo = 4 if not mulher else 4
    p.no_rosto(1, yo, (240, 240, 236)); p.no_rosto(2, yo, HUM_OLHO[var])
    p.no_rosto(5, yo, HUM_OLHO[var]); p.no_rosto(6, yo, (240, 240, 236))
    p.no_rosto(3, 5, escurece(pele, 0.88)); p.no_rosto(4, 5, escurece(pele, 0.8))
    boca = (150, 70, 70) if mulher else escurece(pele, 0.68)
    p.no_rosto(3, 6, boca); p.no_rosto(4, 6, boca)
    if not mulher and (var in (1, 3) or anciao or rei):
        # barba curta
        for x in range(8):
            for y in (6, 7):
                if y == 6 and x in (3, 4):
                    continue
                if 1 <= x <= 6 or y == 7:
                    p.no_rosto(x, y, p.ruido(escurece(cabelo, 0.9), 5))
    if anciao:
        p.no_rosto(1, 3, escurece(pele, 0.85)); p.no_rosto(6, 3, escurece(pele, 0.85))  # rugas
    if mulher:
        # cabelo comprido nas costas e franja em 3D
        for x in range(8):
            for y in range(6):
                p.img.putpixel((32 + x, 36 + y), clamp(p.ruido(cabelo, 7)) + (255,))
        for x in range(8):
            p.no_rosto_fora(x, 0, p.ruido(cabelo, 7))
        for y in range(1, 7):
            p.no_rosto_fora(0, y, p.ruido(cabelo, 7)); p.no_rosto_fora(7, y, p.ruido(cabelo, 7))

    def corpo(nome, x, y, fw, fh, alt, volta):
        if y == 7 and nome != 'cima':
            return (66, 44, 28) if not (nome == 'frente' and x in (3, 4)) else (200, 164, 70)  # cinto e fivela
        if nome == 'frente':
            if rei and x in (0, 1, 6, 7):
                return p.ruido(ARMINHO, 4) if (x + y) % 4 else (20, 20, 20)  # gola de arminho
            if rei and y == 3 and 2 <= x <= 5:
                return OURO  # corrente
            if not mulher and y <= 2 and x in (3, 4):
                return p.ruido(pele, 3)  # gola aberta
            if mulher and y <= 1 and 2 <= x <= 5:
                return p.ruido(pele, 3)
            if not rei and var == 3 and x in (0, 1, 6, 7) and y < 7:
                return p.ruido(COURO, 6)  # colete de couro
            return p.ruido(roupa, 6)
        if nome == 'costas':
            if rei:
                return p.ruido((150, 26, 36), 6)  # capa vermelha
            return p.ruido(escurece(roupa, 0.94), 6)
        return p.ruido(roupa, 6)

    p.pinta('corpo', corpo)

    def braco(nome, x, y, fw, fh, alt, volta):
        if nome == 'baixo' or (nome != 'cima' and y >= fh - 3):
            return p.ruido(pele, 3)
        if nome != 'cima' and y == fh - 4:
            return p.ruido(escurece(roupa, 0.8), 4)  # punho
        if rei and nome != 'cima' and y < 3:
            return p.ruido(ARMINHO, 4)
        return p.ruido(roupa, 6)

    p.pinta('braco_d', braco); p.pinta('braco_e', braco)

    def perna(nome, x, y, fw, fh, alt, volta):
        if alt <= 2:
            return p.ruido((60, 42, 30) if not rei else (30, 24, 20), 4)  # bota
        if mulher and alt >= 4:
            return p.ruido(escurece(roupa, 0.9 if alt % 3 else 0.82), 5)  # saia
        if rei:
            return p.ruido(escurece(PURPURA, 0.7), 4)
        return p.ruido(calca, 5)

    p.pinta('perna_d', perna); p.pinta('perna_e', perna)
    return p.img


# ---------------------------------------------------------------- elfo, orc e anão (mesmo molde, traços próprios)

RACAS = {
    'elfo': dict(
        pele=[(240, 216, 192), (226, 198, 170), (202, 172, 140), (176, 146, 122)],
        cabelo=[(232, 226, 204), (214, 182, 104), (122, 74, 42), (32, 30, 36)],
        olho=[(80, 170, 110), (70, 130, 190), (130, 90, 170), (200, 160, 60)],
        roupa=[(52, 96, 64), (40, 90, 96), (150, 156, 150), (96, 72, 120)],
        calca=(70, 84, 56), detalhe=(200, 176, 96), cabelo_longo_homem=True,
        rei_roupa=(226, 226, 216), rei_detalhe=(60, 120, 76)),
    'orc': dict(
        pele=[(104, 146, 72), (86, 126, 62), (112, 132, 82), (74, 104, 64)],
        cabelo=[(30, 28, 26), (60, 40, 30), (30, 28, 26), (120, 40, 30)],
        olho=[(230, 190, 40), (210, 60, 40), (230, 190, 40), (240, 140, 40)],
        roupa=[(102, 70, 44), (72, 58, 46), (124, 42, 34), (132, 126, 112)],
        calca=(62, 48, 36), detalhe=(150, 150, 156), moicano=True, presas=True, bracos_nus=True,
        rei_roupa=(70, 62, 60), rei_detalhe=(150, 30, 30)),
    'anao': dict(
        pele=[(228, 182, 150), (208, 158, 122), (182, 132, 98), (152, 106, 78)],
        cabelo=[(156, 74, 36), (96, 60, 36), (34, 30, 28), (206, 168, 92)],
        olho=[(70, 100, 150), (90, 62, 40), (70, 110, 70), (90, 62, 40)],
        roupa=[(130, 52, 40), (52, 76, 120), (96, 98, 104), (74, 98, 60)],
        calca=(66, 50, 38), detalhe=(110, 74, 46), barba_longa=True, avental=True,
        rei_roupa=(40, 60, 120), rei_detalhe=OURO),
    'gnomo': dict(
        pele=[(236, 196, 166), (220, 176, 140), (196, 150, 112), (160, 116, 86)],
        cabelo=[(150, 70, 40), (214, 180, 110), (110, 70, 44), (60, 44, 36)],
        olho=[(70, 120, 180), (80, 140, 80), (110, 80, 50), (70, 120, 180)],
        roupa=[(96, 62, 120), (60, 92, 150), (150, 60, 50), (60, 120, 90)],
        calca=(70, 56, 46), detalhe=(220, 180, 80), barba_longa=True, gorro=True, avental=True,
        rei_roupa=(120, 40, 120), rei_detalhe=OURO),
    'elfo_sombrio': dict(
        pele=[(132, 124, 152), (110, 104, 132), (150, 140, 160), (96, 92, 116)],
        cabelo=[(230, 230, 236), (200, 196, 214), (40, 36, 50), (180, 60, 80)],
        olho=[(220, 60, 60), (200, 120, 220), (240, 200, 80), (220, 60, 60)],
        roupa=[(58, 40, 74), (34, 32, 44), (80, 30, 50), (50, 56, 70)],
        calca=(30, 28, 38), detalhe=(170, 170, 190), cabelo_longo_homem=True,
        rei_roupa=(30, 26, 40), rei_detalhe=(150, 40, 170)),
    'goblin': dict(
        pele=[(130, 170, 70), (110, 150, 60), (150, 170, 80), (96, 130, 70)],
        cabelo=[(40, 34, 30), (80, 50, 30), (40, 34, 30), (130, 120, 110)],
        olho=[(240, 200, 40), (240, 120, 40), (220, 60, 40), (240, 200, 40)],
        roupa=[(110, 76, 46), (90, 90, 70), (120, 60, 40), (70, 80, 60)],
        calca=(64, 50, 38), detalhe=(170, 150, 90), nariz=True, remendos=True,
        rei_roupa=(90, 60, 30), rei_detalhe=OURO),
    'draconiano': dict(
        pele=[(176, 78, 48), (70, 120, 70), (176, 130, 60), (60, 90, 150)],
        cabelo=[(110, 40, 26), (40, 76, 40), (120, 80, 30), (36, 54, 100)],
        olho=[(250, 200, 40), (250, 200, 40), (220, 80, 40), (200, 240, 255)],
        roupa=[(200, 190, 160), (110, 96, 80), (60, 60, 70), (150, 120, 70)],
        calca=(90, 84, 70), detalhe=(170, 140, 80), crista=True, escamas=True,
        rei_roupa=(120, 30, 30), rei_detalhe=OURO),
    'morto_vivo': dict(
        pele=[(176, 186, 156), (150, 166, 140), (186, 180, 170), (130, 150, 130)],
        cabelo=[(40, 40, 44), (90, 84, 76), (40, 40, 44), (140, 136, 130)],
        olho=[(120, 220, 200), (220, 220, 120), (230, 80, 80), (150, 200, 255)],
        roupa=[(70, 80, 90), (90, 76, 60), (60, 60, 64), (80, 70, 90)],
        calca=(40, 42, 44), detalhe=(110, 110, 110), podre=True, remendos=True,
        rei_roupa=(50, 40, 60), rei_detalhe=(140, 140, 150)),
    'tritao': dict(
        pele=[(70, 170, 180), (60, 140, 170), (90, 180, 150), (50, 120, 140)],
        cabelo=[(30, 70, 100), (30, 100, 70), (200, 220, 230), (20, 50, 80)],
        olho=[(240, 240, 255), (255, 220, 120), (240, 240, 255), (120, 255, 220)],
        roupa=[(200, 190, 160), (60, 80, 120), (210, 140, 110), (90, 120, 110)],
        calca=(70, 90, 100), detalhe=(240, 230, 210), guelras=True, escamas=True,
        rei_roupa=(30, 60, 110), rei_detalhe=(240, 200, 120)),
    'licantropo': dict(
        pele=[(214, 170, 134), (190, 146, 110), (166, 120, 90), (130, 94, 70)],
        cabelo=[(90, 64, 44), (60, 54, 50), (140, 120, 100), (40, 32, 28)],
        olho=[(230, 170, 40), (230, 170, 40), (200, 120, 40), (220, 200, 80)],
        roupa=[(70, 100, 60), (100, 76, 52), (80, 80, 90), (110, 60, 46)],
        calca=(60, 64, 46), detalhe=(120, 90, 60), costeletas=True, cabelo_longo_homem=True,
        rei_roupa=(60, 50, 44), rei_detalhe=(150, 140, 120)),
    'fada': dict(
        pele=[(246, 222, 208), (236, 210, 196), (220, 196, 186), (200, 176, 170)],
        cabelo=[(230, 190, 210), (200, 180, 240), (170, 230, 200), (240, 210, 120)],
        olho=[(80, 160, 220), (170, 110, 220), (80, 190, 140), (220, 150, 60)],
        roupa=[(150, 190, 130), (200, 170, 220), (170, 210, 230), (240, 200, 160)],
        calca=(130, 160, 110), detalhe=(250, 240, 200), asas=True, cabelo_longo_homem=True,
        rei_roupa=(240, 240, 250), rei_detalhe=(200, 170, 240)),
    'meio_gigante': dict(
        pele=[(190, 150, 120), (166, 128, 100), (150, 130, 110), (120, 96, 80)],
        cabelo=[(60, 44, 36), (110, 70, 40), (30, 28, 26), (150, 120, 80)],
        olho=[(90, 70, 50), (70, 100, 140), (90, 70, 50), (100, 120, 80)],
        roupa=[(60, 66, 80), (100, 80, 60), (90, 60, 50), (70, 80, 64)],
        calca=(56, 48, 42), detalhe=(140, 130, 112), pele_animal=True, bracos_nus=True,
        rei_roupa=(70, 60, 56), rei_detalhe=(150, 140, 120)),
}


def figura(raca, var, mulher, rei=False, anciao=False):
    e = RACAS[raca]
    p = Pintor(4000 + list(RACAS).index(raca) * 1000
               + var * 7 + (500 if mulher else 0) + (99 if rei else 0) + (55 if anciao else 0), mulher)
    pele = e['pele'][var]
    cabelo = (178, 174, 170) if anciao else e['cabelo'][var]
    roupa = e['rei_roupa'] if rei else e['roupa'][var]
    det = e['rei_detalhe'] if rei else e['detalhe']
    sombra_pele = escurece(pele, 0.82)
    longo = mulher or e.get('cabelo_longo_homem')
    moicano = (e.get('moicano') and not mulher) or e.get('crista')

    def tom(x, y, c=None):
        c = c or pele
        if e.get('escamas') and (x + 2 * y) % 4 == 0:
            return p.ruido(escurece(c, 0.84), 3)
        if e.get('podre') and p.rnd.random() < 0.10:
            return p.ruido((214, 208, 190) if p.rnd.random() < 0.5 else escurece(c, 0.7), 4)  # osso ou carne escura
        return p.ruido(c, 3)

    def cabeca(nome, x, y, fw, fh, alt, volta):
        if nome == 'baixo':
            return p.ruido(sombra_pele, 3)
        if moicano:
            if nome == 'cima':
                return p.ruido(cabelo, 6) if 3 <= x <= 4 else p.ruido(escurece(pele, 0.95), 4)
            if nome == 'costas':
                return p.ruido(cabelo, 6) if 3 <= x <= 4 and y < 5 else p.ruido(escurece(pele, 0.9), 4)
            if nome == 'frente' and y == 0 and 3 <= x <= 4:
                return p.ruido(cabelo, 6)
            return tom(x, y, pele if nome == 'frente' else escurece(pele, 0.95))
        if nome == 'cima' or nome == 'costas':
            return p.ruido(cabelo, 7)
        if nome in ('esq', 'dir'):
            perto = (nome == 'esq' and x < 2) or (nome == 'dir' and x > 5)
            if y < 2 or (not perto and y < (8 if longo else 5)):
                return p.ruido(cabelo, 7)
            if e.get('guelras') and y in (5, 6) and x % 2 == 0:
                return p.ruido(escurece(pele, 0.7), 3)
            if e.get('costeletas') and y < 7 and perto:
                return p.ruido(cabelo, 7)
            return tom(x, y, pele if y < 7 else sombra_pele)
        if e.get('gorro') and y < 2:
            return p.ruido(roupa, 6)
        if y == 0 or (y == 1 and (x < 2 or x > 5 or mulher)):
            return p.ruido(cabelo, 7)
        if longo and x in (0, 7) and y < 7:
            return p.ruido(cabelo, 7)
        if e.get('costeletas') and x in (0, 7) and y < 6:
            return p.ruido(cabelo, 7)
        return tom(x, y)

    p.pinta('cabeca', cabeca)
    if e.get('gorro'):
        # gorro pontudo de feltro (cima e lados da cabeça, camada de fora)
        def gorro(nome, x, y, fw, fh, alt, volta):
            if nome == 'baixo' or (nome != 'cima' and y > 2):
                return None
            return p.ruido(escurece(roupa, 1.1 if nome == 'cima' else 1.0), 6)
        p.pinta('cabeca', gorro, fora=True)
    sobr = escurece(cabelo, 0.8) if not moicano else escurece(pele, 0.6)
    for x in (1, 2, 5, 6):
        p.no_rosto(x, 2 if not mulher else 3, sobr)
    olho = e['olho'][var]
    branco = (240, 240, 236) if raca != 'orc' else (220, 210, 150)
    p.no_rosto(1, 4, branco); p.no_rosto(2, 4, olho); p.no_rosto(5, 4, olho); p.no_rosto(6, 4, branco)
    p.no_rosto(3, 5, escurece(pele, 0.86)); p.no_rosto(4, 5, escurece(pele, 0.78))
    if e.get('nariz'):
        p.no_rosto(3, 4, escurece(pele, 0.9)); p.no_rosto(4, 4, escurece(pele, 0.84))
        p.no_rosto(3, 5, escurece(pele, 0.72)); p.no_rosto(4, 5, escurece(pele, 0.66))
    if e.get('crista'):
        p.no_rosto(2, 4, (20, 16, 10)); p.no_rosto(5, 4, (20, 16, 10))  # pupila em fenda
        p.no_rosto(1, 4, olho if False else e['olho'][var]); p.no_rosto(6, 4, e['olho'][var])
    boca = (150, 70, 70) if mulher and raca != 'orc' else escurece(pele, 0.6)
    p.no_rosto(3, 6, boca); p.no_rosto(4, 6, boca)
    if e.get('presas'):
        p.no_rosto(2, 6, (236, 228, 200)); p.no_rosto(5, 6, (236, 228, 200))
        p.no_rosto(2, 5, (236, 228, 200)); p.no_rosto(5, 5, (236, 228, 200))
        if var in (1, 3):
            p.no_rosto(6, 2, (70, 40, 34)); p.no_rosto(6, 3, (70, 40, 34))  # cicatriz
    barba = e.get('barba_longa') and not mulher
    if barba and raca == 'gnomo':
        cabelo = (232, 230, 226) if var in (0, 2) or anciao else cabelo
    if barba or (not mulher and raca == 'elfo' and False):
        for x in range(8):
            for y in (5, 6, 7):
                if y == 5 and 2 <= x <= 5:
                    continue
                if y == 6 and x in (3, 4):
                    continue
                p.no_rosto(x, y, p.ruido(escurece(cabelo, 0.95), 6))
        p.no_rosto(3, 5, escurece(cabelo, 0.75)); p.no_rosto(4, 5, escurece(cabelo, 0.75))  # bigode
    if mulher and raca == 'anao':
        # tranças laterais em vez de barba
        for y in range(2, 8):
            p.no_rosto_fora(0, y, p.ruido(cabelo, 7)); p.no_rosto_fora(7, y, p.ruido(cabelo, 7))
        p.no_rosto_fora(0, 6, OURO); p.no_rosto_fora(7, 6, OURO)
    if longo:
        for x in range(8):
            for y in range(7 if mulher else 4):
                p.img.putpixel((32 + x, 36 + y), clamp(p.ruido(cabelo, 7)) + (255,))
        if mulher:
            for x in range(8):
                p.no_rosto_fora(x, 0, p.ruido(cabelo, 7))
    if anciao:
        p.no_rosto(1, 3, escurece(pele, 0.85)); p.no_rosto(6, 3, escurece(pele, 0.85))
    if rei and raca == 'elfo':
        for x in range(8):
            p.no_rosto_fora(x, 1, p.ruido((210, 210, 214), 6))  # diadema de prata
        p.no_rosto_fora(3, 1, (80, 170, 110)); p.no_rosto_fora(4, 1, (80, 170, 110))

    def corpo(nome, x, y, fw, fh, alt, volta):
        if y == 7 and nome != 'cima':
            return (66, 44, 28) if not (nome == 'frente' and x in (3, 4)) else (200, 164, 70)
        if nome == 'frente':
            if barba and y <= 4 and 1 <= x <= 6 and not (y == 4 and x in (1, 6)):
                return p.ruido(escurece(cabelo, 0.92 - 0.03 * y), 6)  # barba descendo no peito
            if e.get('avental') and not rei and 2 <= x <= 5 and y >= 3:
                return p.ruido((120, 84, 54), 5)  # avental de couro
            if rei and x in (2, 5):
                return p.ruido(det, 6)
            if raca == 'elfo' and y < 7 and x in (3, 4) and y % 2 == 1:
                return det  # botões
            if e.get('pele_animal') and not rei and y < 3:
                return p.ruido((150, 140, 120), 10)  # gola de pele
            if (raca == 'orc' or e.get('remendos')) and not rei and y < 7 and (x + y) % 5 == 0:
                return p.ruido(escurece(roupa, 0.75), 4)  # remendos
            return p.ruido(roupa, 6)
        if nome == 'costas':
            if e.get('pele_animal') and not rei and y < 3:
                return p.ruido((150, 140, 120), 10)
            if rei:
                return p.ruido(det if raca != 'anao' else (130, 30, 34), 6)
            return p.ruido(escurece(roupa, 0.94), 6)
        return p.ruido(roupa, 6)

    p.pinta('corpo', corpo)

    def braco(nome, x, y, fw, fh, alt, volta):
        if nome == 'baixo' or (nome != 'cima' and y >= fh - 3):
            return tom(x, y)
        if e.get('bracos_nus') and not rei and nome != 'cima' and y >= 4:
            if y == fh - 4:
                return p.ruido((90, 64, 44), 4)  # bracelete de couro
            return tom(x, y)
        if nome != 'cima' and y == fh - 4:
            return p.ruido(det, 4)
        return p.ruido(roupa, 6)

    p.pinta('braco_d', braco); p.pinta('braco_e', braco)

    def perna(nome, x, y, fw, fh, alt, volta):
        if alt <= 2:
            return p.ruido((54, 40, 30), 4)
        if mulher and raca == 'elfo' and alt >= 4:
            return p.ruido(escurece(roupa, 0.9 if alt % 3 else 0.82), 5)
        return p.ruido(e['calca'], 5)

    p.pinta('perna_d', perna); p.pinta('perna_e', perna)

    if e.get('asas'):
        # asas translúcidas nas costas, camada de fora
        for x in range(8):
            for y in range(9):
                if (x in (0, 1, 6, 7) and y < 7) or (x in (2, 5) and 2 <= y < 8):
                    c = mix(e['roupa'][var], (240, 250, 255), 0.65)
                    if y in (2, 5):
                        c = escurece(c, 0.85)  # nervuras
                    p.img.putpixel((32 + x, 36 + y), clamp(p.ruido(c, 4)) + (170,))
    if raca == 'orc' and not mulher:
        # ombreiras de pele na camada de fora
        for x in range(8):
            p.img.putpixel((20 + x, 36), clamp(p.ruido((140, 130, 112), 10)) + (255,))
        for x in range(4):
            for y in range(2):
                p.img.putpixel((44 + x, 36 + y), clamp(p.ruido((140, 130, 112), 10)) + (255,))
                p.img.putpixel((52 + x, 52 + y), clamp(p.ruido((140, 130, 112), 10)) + (255,))
    return p.img


# ---------------------------------------------------------------- personagens especiais (NPCs de eventos)

def _por_cima(p, parte, fn):
    p.pinta(parte, fn, fora=True)


def especial(tipo, raca):
    base_raca = raca if raca in RACAS else None
    im = figura(raca, 2, False) if base_raca else humano(2, False)
    p = Pintor(9000 + hash(tipo + raca) % 997 if False else 9000 + len(tipo) * 31 + len(raca) * 7, False)
    p.img = im
    if tipo == 'espiao':
        capuz = (46, 44, 52)
        def hood(nome, x, y, fw, fh, alt, volta):
            if nome == 'baixo':
                return None
            if nome == 'frente' and 1 <= x <= 6 and y >= 2:
                return None
            return p.ruido(capuz, 5)
        _por_cima(p, 'cabeca', hood)
        def capa(nome, x, y, fw, fh, alt, volta):
            if nome in ('costas', 'esq', 'dir') or (nome == 'frente' and x in (0, 7)):
                return p.ruido(escurece(capuz, 0.9), 4)
            return None
        _por_cima(p, 'corpo', capa)
        for x in range(1, 7):
            p.no_rosto(x, 6, (30, 30, 34)); p.no_rosto(x, 7, (30, 30, 34))  # lenço sobre a boca
    elif tipo == 'mercador':
        for y in range(8):
            for x in range(8):
                if x in (0, 1, 6, 7):
                    p.img.putpixel((20 + x, 20 + y), clamp(p.ruido((110, 40, 110), 6)) + (255,))  # casaco aberto roxo
        for y in (8, 9):
            for x in (5, 6):
                p.img.putpixel((20 + x, 20 + y), clamp(p.ruido((150, 110, 60), 6)) + (255,))  # bolsa de moedas
        p.img.putpixel((20 + 5, 20 + 10), OURO + (255,))
        for x in range(8):
            p.no_rosto_fora(x, 0, p.ruido((110, 40, 110), 6)); p.no_rosto_fora(x, 1, OURO if x % 2 else (110, 40, 110))  # chapéu
    elif tipo == 'barbaro':
        for x in (1, 2, 5, 6):
            p.no_rosto(x, 3, (170, 30, 30))  # pintura de guerra
        p.no_rosto(3, 6, (170, 30, 30)); p.no_rosto(4, 6, (170, 30, 30))
        def pelagem(nome, x, y, fw, fh, alt, volta):
            if nome == 'baixo' or y > 3:
                return None
            return p.ruido((120, 104, 84), 14)
        _por_cima(p, 'corpo', pelagem)
    elif tipo == 'capitao':
        def armadura(nome, x, y, fw, fh, alt, volta):
            if nome == 'frente' and 2 <= x <= 5 and 1 <= y <= 9:
                return p.ruido((150, 30, 34), 5) if not (y == 3 and x in (3, 4)) else OURO  # tabardo com brasão
            return p.ruido((150, 152, 160), 8) if y < 8 else p.ruido((110, 112, 120), 6)
        p.pinta('corpo', armadura)
        def elmo(nome, x, y, fw, fh, alt, volta):
            if nome == 'baixo' or (nome == 'frente' and 1 <= x <= 6 and y >= 2) or (nome != 'cima' and y > 4):
                return None
            return p.ruido((160, 162, 170), 8)
        _por_cima(p, 'cabeca', elmo)
    elif tipo == 'chefe':
        def armadura(nome, x, y, fw, fh, alt, volta):
            return p.ruido((50, 46, 52), 6) if (x + y) % 6 else p.ruido((120, 30, 30), 6)
        p.pinta('corpo', armadura)
        p.no_rosto(2, 4, (255, 60, 40)); p.no_rosto(5, 4, (255, 60, 40))
        def chifres(nome, x, y, fw, fh, alt, volta):
            if nome == 'cima' and x in (0, 7) and y in (2, 3, 4, 5):
                return p.ruido((220, 210, 190), 6)
            return None
        _por_cima(p, 'cabeca', chifres)
    return p.img


ESPECIAIS = [('espiao', 'elfo'), ('espiao', 'goblin'), ('espiao', 'humano'), ('mercador', 'anao'), ('mercador', 'goblin'),
             ('mercador', 'tritao'), ('barbaro', 'licantropo'), ('barbaro', 'meio_gigante'), ('barbaro', 'orc'),
             ('chefe', 'morto_vivo'), ('chefe', 'orc')]


LOBO = [(110, 90, 70), (70, 66, 64), (150, 140, 124), (52, 46, 44)]


def fera(var, mulher):
    """Forma de fera do licantropo: pelo no corpo todo, focinho, orelhas, garras."""
    p = Pintor(8000 + var * 7 + (500 if mulher else 0), mulher)
    pelo = LOBO[var]
    claro = mix(pelo, (230, 220, 200), 0.35)

    def tudo(nome, x, y, fw, fh, alt, volta):
        c = pelo if nome != 'baixo' else escurece(pelo, 0.8)
        if nome == 'frente' and alt < 22 and alt > 12 and 2 <= x <= 5:
            c = claro  # peito mais claro
        return p.ruido(c, 12)

    for parte in PARTES:
        p.pinta(parte, tudo)
    # rosto: focinho claro, nariz, olhos amarelos, dentes
    for x in range(2, 6):
        for y in range(4, 8):
            p.no_rosto(x, y, p.ruido(claro, 6))
    p.no_rosto(3, 4, (20, 18, 18)); p.no_rosto(4, 4, (20, 18, 18))
    p.no_rosto(1, 3, (250, 200, 40)); p.no_rosto(6, 3, (250, 200, 40))
    p.no_rosto(3, 6, (240, 236, 220)); p.no_rosto(4, 6, (240, 236, 220)); p.no_rosto(3, 7, (60, 20, 20)); p.no_rosto(4, 7, (60, 20, 20))
    # focinho e orelhas em 3D na camada de fora
    for x in range(2, 6):
        for y in range(5, 8):
            p.no_rosto_fora(x, y, p.ruido(claro, 6))
    p.no_rosto_fora(3, 5, (20, 18, 18)); p.no_rosto_fora(4, 5, (20, 18, 18))
    for x in (0, 1, 6, 7):
        p.img.putpixel((40 + x, 0 + 4), clamp(p.ruido(pelo, 10)) + (255,))  # topo: base das orelhas
        p.no_rosto_fora(x, 0, p.ruido(pelo, 10))
    # garras nas mãos
    for px, py in ((44, 31), (45, 31), (46, 31), (36, 63), (37, 63), (38, 63)):
        p.img.putpixel((px, py), (226, 222, 210, 255))
    return p.img


def png(im):
    b = io.BytesIO(); im.save(b, 'PNG'); return b.getvalue()


def icone(skin):
    """Ícone do menu: rosto 8x8 ampliado para 12x12, com borda escura, como os das outras raças."""
    rosto = skin.crop((8, 8, 16, 16)).convert('RGBA')
    fora = skin.crop((40, 8, 48, 16)).convert('RGBA')
    rosto.alpha_composite(fora)
    ic = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    borda = Image.new('RGBA', (14, 14), (30, 28, 34, 255))
    ic.alpha_composite(borda, (1, 1))
    ic.alpha_composite(rosto.resize((12, 12), Image.NEAREST), (2, 2))
    return ic


def gerar():
    arquivos = {}
    for nome, fab in (('mumia', mumia), ('vampiro', vampiro)):
        for mulher in (False, True):
            for var in range(4):
                arquivos[f'reinos_{nome}_{"f" if mulher else "m"}_v0{var + 1}'] = fab(var, mulher)
        arquivos[f'reinos_rei_{nome}'] = fab(0, False, rei=True)
    for mulher in (False, True):
        for var in range(4):
            arquivos[f'reinos_humano_{"f" if mulher else "m"}_v0{var + 1}'] = sombrear(humano(var, mulher), f'humano{var}{mulher}')
        arquivos[f'reinos_humano_{"f" if mulher else "m"}_anciao'] = sombrear(humano(0, mulher, anciao=True), f'humano-anciao{mulher}')
    arquivos['reinos_rei_humano'] = sombrear(humano(2, False, rei=True), 'rei-humano')
    for r in RACAS:
        for mulher in (False, True):
            for var in range(4):
                arquivos[f'reinos_{r}_{"f" if mulher else "m"}_v0{var + 1}'] = sombrear(figura(r, var, mulher), f'{r}{var}{mulher}')
            arquivos[f'reinos_{r}_{"f" if mulher else "m"}_anciao'] = sombrear(figura(r, 0, mulher, anciao=True), f'{r}-anciao{mulher}')
        arquivos[f'reinos_rei_{r}'] = sombrear(figura(r, 0, False, rei=True), f'rei-{r}')
    for tipo, r in ESPECIAIS:
        arquivos[f'reinos_{tipo}_{r}'] = sombrear(especial(tipo, r), f'{tipo}-{r}')
    arquivos['reinos_capitao_guarda'] = sombrear(especial('capitao', 'humano'), 'capitao-guarda')
    for mulher in (False, True):
        for var in range(4):
            arquivos[f'reinos_licantropo_{"f" if mulher else "m"}_fera_v0{var + 1}'] = sombrear(fera(var, mulher), f'fera{var}{mulher}')
    return arquivos


def sombrear(im, semente):
    """Mesma sombra por face e cabelo em 3D do realce das outras raças."""
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from realce_skins import realcar
    return realcar(im, semente)


def main():
    skins = gerar()
    SAIDA.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(PACK) as z:
        data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    for nome, im in skins.items():
        b = png(im)
        data[f'assets/reinos/textures/entity/raca/{nome}.png'] = b
        (SAIDA / f'{nome}.png').write_bytes(b)
    # ícones do menu de raças a partir das skins novas (as outras raças já tinham ícone e modelo próprios)
    for r in ['humano'] + list(RACAS):
        data[f'assets/reinos/textures/item/racas/{r}.png'] = png(icone(skins[f'reinos_{r}_m_v01']))
    for r in ('mumia', 'vampiro'):
        data[f'assets/reinos/textures/item/racas/{r}.png'] = png(icone(skins[f'reinos_{r}_m_v01']))
        data[f'assets/reinos/models/item/racas/{r}.json'] = json.dumps(
            {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos:item/racas/{r}'}}, indent=2).encode()
        data[f'assets/reinos/items/racas/{r}.json'] = json.dumps(
            {'model': {'type': 'minecraft:model', 'model': f'reinos:item/racas/{r}'}}, indent=2).encode()
    for k in ('pt_br', 'en_us'):
        lang = json.loads(data[f'assets/reinos/lang/{k}.json'])
        lang['item.reinos.racas.mumia'] = 'Múmia' if k == 'pt_br' else 'Mummy'
        lang['item.reinos.racas.vampiro'] = 'Vampiro' if k == 'pt_br' else 'Vampire'
        data[f'assets/reinos/lang/{k}.json'] = json.dumps(lang, indent=2, ensure_ascii=False).encode()
    temp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED) as z:
        for n, b in sorted(data.items()):
            z.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), b, zipfile.ZIP_DEFLATED)
    temp.replace(PACK)
    print('Skins:', len(skins), '| pack:', len(data), 'arquivos,', PACK.stat().st_size, 'bytes')


if __name__ == '__main__':
    main()
