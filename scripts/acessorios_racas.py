#!/usr/bin/env python3
"""Acessórios 3D das raças que não tinham nenhum: anão, meio-gigante, morto-vivo, múmia e vampiro.

Gera modelo, textura, definição do item e nomes dentro de src/main/resources/REINOS-pack.zip.
Depois de rodar este, rode scripts/animar_acessorios.py para recolocar a animação da gola do vampiro.
Pode rodar de novo: substitui só os arquivos destes acessórios.

Medidas: o modelo usa 0..16 em cada eixo; na cabeça, 16 unidades = 10 pixels de skin, centrado nela.
A cabeça ocupa 1,6..14,4; a frente do rosto é o lado norte (z baixo); y=0 é perto do queixo.
"""
from pathlib import Path
import io, json, random, zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
FACES = ['north', 'south', 'east', 'west', 'up', 'down']


class Textura:
    """Textura 32x32 dividida em quadrados de 4x4 px; cada quadrado é uma "tinta"."""

    def __init__(self, semente):
        self.img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
        self.rnd = random.Random(semente)
        self.livre = 0
        self.uvs = {}

    def tinta(self, nome, cor, ruido=10, listras=None):
        i = self.livre; self.livre += 1
        x0, y0 = (i % 8) * 4, (i // 8) * 4
        for x in range(4):
            for y in range(4):
                d = self.rnd.randint(-ruido, ruido)
                if listras == 'v' and x % 2 == 1:
                    d -= 14
                if listras == 'h' and y % 2 == 1:
                    d -= 14
                self.img.putpixel((x0 + x, y0 + y), tuple(max(0, min(255, c + d)) for c in cor) + (255,))
        u, v = x0 / 2, y0 / 2
        self.uvs[nome] = [u + 0.25, v + 0.25, u + 1.75, v + 1.75]

    def png(self):
        b = io.BytesIO(); self.img.save(b, 'PNG'); return b.getvalue()


def cubo(de, ate, tinta, tex, faces=None, rot=None):
    """faces: dict face->tinta para trocar a tinta só de algumas faces (ex.: forro da gola)."""
    faces = faces or {}
    e = {'from': [round(c, 2) for c in de], 'to': [round(c, 2) for c in ate],
         'faces': {f: {'uv': tex.uvs[faces.get(f, tinta)], 'texture': '#0'} for f in FACES}}
    if rot:
        eixo, ang, origem = rot
        e['rotation'] = {'angle': ang, 'axis': eixo, 'origin': origem}
    return e


DISPLAY = {
    'head': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -2, 0], 'scale': [0.6, 0.6, 0.6]},
    'ground': {'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'fixed': {'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.4, 0.4, 0.4]},
}


def barba_anao():
    t = Textura(11)
    t.tinta('pelo', (92, 56, 34), 8, 'v')
    t.tinta('pelo_escuro', (70, 42, 26), 8, 'v')
    t.tinta('bigode', (82, 50, 30), 6, 'h')
    t.tinta('argola', (214, 168, 64), 12)
    t.tinta('ferro', (150, 150, 158), 10)
    e = [
        # barba larga que desce do queixo até o peito, com volume na frente
        cubo([2.4, -4.8, 0.0], [13.6, 3.2, 1.6], 'pelo', t),
        cubo([3.2, -8.0, 0.4], [12.8, -4.8, 1.6], 'pelo_escuro', t),
        cubo([1.6, -1.6, 1.6], [2.4, 4.8, 6.4], 'pelo', t),           # costeletas
        cubo([13.6, -1.6, 1.6], [14.4, 4.8, 6.4], 'pelo', t),
        # bigode por cima da boca, com pontas caídas
        cubo([4.0, 4.0, 0.4], [12.0, 5.2, 1.6], 'bigode', t),
        cubo([3.2, 2.4, 0.6], [4.4, 4.8, 1.6], 'bigode', t),
        cubo([11.6, 2.4, 0.6], [12.8, 4.8, 1.6], 'bigode', t),
        # duas tranças com argolas de ouro
        cubo([4.0, -12.0, 0.6], [6.0, -8.0, 1.6], 'pelo_escuro', t),
        cubo([10.0, -12.0, 0.6], [12.0, -8.0, 1.6], 'pelo_escuro', t),
        cubo([3.6, -10.4, 0.3], [6.4, -9.2, 1.9], 'argola', t),
        cubo([9.6, -10.4, 0.3], [12.4, -9.2, 1.9], 'argola', t),
        cubo([4.4, -12.8, 0.8], [5.6, -12.0, 1.4], 'ferro', t),
        cubo([10.4, -12.8, 0.8], [11.6, -12.0, 1.4], 'ferro', t),
    ]
    return t, e


def faixa_meio_gigante():
    t = Textura(23)
    t.tinta('couro', (104, 70, 44), 8, 'h')
    t.tinta('couro_escuro', (76, 50, 32), 6)
    t.tinta('pedra', (128, 128, 122), 14)
    t.tinta('cabelo', (58, 44, 36), 8, 'v')
    t.tinta('osso', (222, 212, 186), 8)
    e = [
        # faixa de couro em volta da testa
        cubo([0.6, 9.6, 0.6], [15.4, 11.2, 1.4], 'couro', t),
        cubo([0.6, 9.6, 14.6], [15.4, 11.2, 15.4], 'couro', t),
        cubo([0.6, 9.6, 1.4], [1.4, 11.2, 14.6], 'couro', t),
        cubo([14.6, 9.6, 1.4], [15.4, 11.2, 14.6], 'couro', t),
        # três pedras presas na frente, a do meio maior
        cubo([6.6, 9.0, 0.0], [9.4, 11.8, 0.8], 'pedra', t),
        cubo([3.4, 9.8, 0.2], [5.0, 11.0, 0.8], 'pedra', t),
        cubo([11.0, 9.8, 0.2], [12.6, 11.0, 0.8], 'pedra', t),
        # nó da faixa atrás, com as pontas soltas
        cubo([6.8, 9.2, 15.2], [9.2, 11.6, 16.2], 'couro_escuro', t),
        cubo([7.0, 4.0, 15.6], [8.0, 9.2, 16.0], 'couro_escuro', t, rot=('z', 22.5, [7.5, 9.2, 15.8])),
        cubo([8.2, 4.8, 15.6], [9.2, 9.2, 16.0], 'couro_escuro', t, rot=('z', -22.5, [8.7, 9.2, 15.8])),
        # coque no alto da cabeça preso com um osso
        cubo([5.6, 15.2, 7.2], [10.4, 17.6, 12.0], 'cabelo', t),
        cubo([6.4, 17.6, 8.0], [9.6, 19.2, 11.2], 'cabelo', t),
        cubo([2.4, 16.4, 9.2], [13.6, 17.2, 10.0], 'osso', t),
    ]
    return t, e


def flecha_morto_vivo():
    t = Textura(37)
    t.tinta('madeira', (120, 88, 54), 6, 'h')
    t.tinta('ponta', (110, 112, 118), 10)
    t.tinta('pena', (196, 196, 190), 8, 'v')
    t.tinta('pena_tinta', (140, 40, 36), 8)
    t.tinta('musgo', (78, 104, 52), 16)
    t.tinta('cogumelo', (150, 60, 48), 10)
    t.tinta('pe_cogumelo', (214, 204, 178), 6)
    e = [
        # flecha atravessada na cabeça, de um lado ao outro, levemente inclinada
        cubo([-7.2, 10.8, 7.2], [23.2, 12.0, 8.4], 'madeira', t, rot=('z', -22.5, [8, 11.4, 7.8])),
        cubo([22.4, 10.0, 6.6], [25.6, 12.8, 9.0], 'ponta', t, rot=('z', -22.5, [8, 11.4, 7.8])),
        cubo([25.6, 10.8, 7.2], [26.8, 12.0, 8.4], 'ponta', t, rot=('z', -22.5, [8, 11.4, 7.8])),
        cubo([-8.0, 12.0, 7.6], [-3.2, 14.4, 8.0], 'pena', t, rot=('z', -22.5, [8, 11.4, 7.8])),
        cubo([-8.0, 8.4, 7.6], [-3.2, 10.8, 8.0], 'pena_tinta', t, rot=('z', -22.5, [8, 11.4, 7.8])),
        # tufos de musgo e um cogumelo no alto
        cubo([2.4, 14.4, 3.2], [6.4, 15.6, 7.2], 'musgo', t),
        cubo([9.6, 14.4, 9.6], [12.8, 15.2, 13.6], 'musgo', t),
        cubo([10.4, 14.4, 3.6], [11.2, 16.4, 4.4], 'pe_cogumelo', t),
        cubo([9.4, 16.4, 2.6], [12.2, 17.4, 5.4], 'cogumelo', t),
    ]
    return t, e


def faixas_mumia():
    t = Textura(41)
    t.tinta('linho', (214, 202, 168), 10, 'h')
    t.tinta('linho_sujo', (176, 160, 122), 14, 'h')
    t.tinta('linho_escuro', (140, 124, 92), 10)
    e = [
        # duas voltas de faixa tortas em volta da cabeça
        cubo([0.6, 11.0, 0.6], [15.4, 12.6, 15.4], 'linho', t, rot=('z', 22.5, [8, 11.8, 8])),
        cubo([0.6, 3.8, 0.6], [15.4, 5.2, 15.4], 'linho_sujo', t, rot=('x', -22.5, [8, 4.5, 8])),
        # faixa que cobre o olho esquerdo, solta embaixo
        cubo([9.6, 6.4, 0.2], [13.6, 10.4, 1.0], 'linho', t),
        cubo([11.2, 2.4, 0.2], [12.8, 6.4, 0.8], 'linho_sujo', t, rot=('z', 22.5, [12, 6.4, 0.5])),
        # pontas soltas caindo atrás da cabeça
        cubo([4.0, -3.2, 15.2], [6.0, 11.2, 16.0], 'linho_sujo', t, rot=('x', 22.5, [5, 11.2, 15.6])),
        cubo([7.6, -6.4, 15.2], [9.2, 9.6, 16.0], 'linho', t, rot=('x', 22.5, [8.4, 9.6, 15.6])),
        cubo([10.4, -1.6, 15.2], [12.0, 10.4, 16.0], 'linho_escuro', t, rot=('x', 22.5, [11.2, 10.4, 15.6])),
        # retalho solto no alto
        cubo([5.6, 15.2, 4.0], [10.4, 16.0, 8.0], 'linho_escuro', t),
    ]
    return t, e


def gola_vampiro():
    t = Textura(53)
    t.tinta('preto', (34, 28, 40), 6)
    t.tinta('forro', (150, 26, 38), 10)
    t.tinta('ouro', (214, 170, 66), 14)
    t.tinta('rubi', (190, 22, 40), 12)
    gola_atras = {'north': 'forro'}
    e = [
        # gola alta: mais larga que a cabeça, sobe atrás dela acima das orelhas; forro vermelho por dentro
        cubo([-3.2, -3.2, 15.2], [19.2, 12.8, 16.4], 'preto', t, gola_atras),
        cubo([-3.2, -3.2, 12.0], [-2.0, 11.2, 15.2], 'preto', t, {'east': 'forro'}),
        cubo([18.0, -3.2, 12.0], [19.2, 11.2, 15.2], 'preto', t, {'west': 'forro'}),
        cubo([-4.0, 12.8, 15.2], [20.0, 13.6, 17.2], 'forro', t),
        # borda vermelha vista de trás
        cubo([-3.2, -3.2, 16.4], [-2.4, 12.8, 16.8], 'forro', t),
        cubo([18.4, -3.2, 16.4], [19.2, 12.8, 16.8], 'forro', t),
        cubo([-2.4, -3.2, 16.4], [18.4, -2.4, 16.8], 'forro', t),
        # broche de ouro com rubi preso no pescoço
        cubo([6.4, -4.8, -0.2], [9.6, -1.6, 0.8], 'ouro', t),
        cubo([7.2, -4.0, -0.6], [8.8, -2.4, -0.2], 'rubi', t),
        cubo([2.4, -2.4, 0.2], [6.4, -1.6, 0.8], 'ouro', t),
        cubo([9.6, -2.4, 0.2], [13.6, -1.6, 0.8], 'ouro', t),
    ]
    return t, e


ACESSORIOS = {
    'barba_anao': (barba_anao, 'Barba de anão', 'Dwarf beard'),
    'faixa_meio_gigante': (faixa_meio_gigante, 'Faixa de meio-gigante', 'Half-giant headband'),
    'flecha_morto_vivo': (flecha_morto_vivo, 'Flecha de morto-vivo', 'Undead arrow'),
    'faixas_mumia': (faixas_mumia, 'Faixas de múmia', 'Mummy wraps'),
    'gola_vampiro': (gola_vampiro, 'Gola de vampiro', 'Vampire collar'),
}


def main():
    with zipfile.ZipFile(PACK) as z:
        data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    lang = {k: json.loads(data[f'assets/reinos/lang/{k}.json']) for k in ('pt_br', 'en_us')}
    for chave, (fabrica, pt, en) in ACESSORIOS.items():
        tex, elementos = fabrica()
        ref = f'reinos:item/acessorios/{chave}'
        modelo = {'textures': {'0': ref, 'particle': ref}, 'elements': elementos, 'display': DISPLAY}
        data[f'assets/reinos/models/item/acessorios/{chave}.json'] = json.dumps(modelo, indent=1).encode()
        data[f'assets/reinos/items/acessorios/{chave}.json'] = json.dumps(
            {'model': {'type': 'minecraft:model', 'model': ref}}, indent=2).encode()
        data[f'assets/reinos/textures/item/acessorios/{chave}.png'] = tex.png()
        lang['pt_br'][f'item.reinos.acessorios.{chave}'] = pt
        lang['en_us'][f'item.reinos.acessorios.{chave}'] = en
    for k, v in lang.items():
        data[f'assets/reinos/lang/{k}.json'] = json.dumps(v, indent=2, ensure_ascii=False).encode()
    temp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED) as z:
        for n, b in sorted(data.items()):
            z.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), b, zipfile.ZIP_DEFLATED)
    temp.replace(PACK)
    print('Acessórios:', ', '.join(ACESSORIOS), '| pack:', len(data), 'arquivos,', PACK.stat().st_size, 'bytes')


if __name__ == '__main__':
    main()
