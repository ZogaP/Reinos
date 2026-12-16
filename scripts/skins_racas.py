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
    return arquivos


def main():
    skins = gerar()
    SAIDA.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(PACK) as z:
        data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    for nome, im in skins.items():
        b = png(im)
        data[f'assets/reinos/textures/entity/raca/{nome}.png'] = b
        (SAIDA / f'{nome}.png').write_bytes(b)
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
