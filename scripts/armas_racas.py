#!/usr/bin/env python3
"""SUBSTITUÍDO por scripts/armas_pixel.py (sprites 32x32 com peças 3D). Rodar este sobrescreve as armas novas;
só roda com --forcar. A PALETA daqui continua sendo usada pelo armas_pixel.py.

Modelos 3D das armas raciais (14 raças × 3 tiers; o arco do elfo continua vanilla de propósito).

Antes cada arma era 3 a 7 caixas com textura de bloco vanilla esticada, e os três tiers tinham a mesma forma.
Aqui cada raça ganha uma forma própria, com textura em pixel e paleta por tier; o tier 2 acrescenta detalhes
e o tier 3 ganha a forma mais elaborada e uma gema. O enquadramento na mão (display) de cada modelo antigo é
mantido, então a pegada no jogo não muda.

Coordenadas: 0..16 em x e z, a arma de pé ao longo de y (cabo embaixo), centrada em x = z = 8.
Gera textures/item/armas/<raça>_<tier>.png e substitui models/item/armas/<raça>_<tier>.json no pack.
"""
from pathlib import Path
import io, json, sys, zipfile

sys.path.insert(0, str(Path(__file__).resolve().parent))
from acessorios_racas import Textura, cubo  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'

# paleta por raça e tier: metal, cabo, acento, gema
PALETA = {
    'humano':       [((150, 110, 70), (96, 66, 40), (120, 120, 126), None), ((196, 200, 208), (70, 50, 40), (200, 168, 70), None), ((214, 228, 240), (60, 40, 90), (226, 186, 70), (60, 120, 220))],
    'anao':         [((176, 110, 66), (96, 66, 40), (200, 168, 70), None), ((150, 154, 166), (70, 50, 36), (90, 150, 220), None), ((226, 140, 60), (60, 44, 34), (250, 210, 90), (230, 70, 40))],
    'gnomo':        [((160, 160, 168), (110, 80, 50), (176, 110, 66), None), ((170, 230, 240), (90, 70, 60), (200, 200, 210), None), ((150, 90, 200), (60, 50, 80), (230, 220, 250), (190, 120, 240))],
    'goblin':       [((130, 110, 90), (80, 64, 40), (120, 70, 40), None), ((140, 90, 60), (70, 56, 36), (110, 140, 60), None), ((120, 170, 70), (50, 40, 30), (220, 190, 60), (80, 220, 90))],
    'elfo_sombrio': [((50, 40, 60), (40, 34, 44), (110, 100, 130), None), ((90, 80, 140), (36, 30, 46), (170, 170, 200), None), ((40, 30, 60), (30, 26, 40), (190, 60, 220), (220, 60, 120))],
    'fada':         [((200, 190, 120), (120, 160, 90), (240, 200, 220), None), ((140, 200, 130), (110, 80, 60), (250, 170, 200), None), ((230, 230, 250), (200, 180, 240), (250, 220, 120), (180, 240, 255))],
    'orc':          [((120, 120, 126), (90, 60, 40), (90, 60, 40), None), ((60, 60, 70), (70, 46, 34), (150, 40, 34), None), ((80, 80, 90), (50, 36, 30), (170, 30, 30), (240, 90, 40))],
    'meio_gigante': [((110, 80, 52), (90, 64, 40), (120, 120, 126), None), ((140, 140, 134), (80, 60, 44), (110, 110, 116), None), ((170, 160, 140), (90, 80, 70), (200, 170, 80), (120, 200, 220))],
    'draconiano':   [((180, 90, 50), (90, 50, 40), (220, 160, 60), None), ((60, 40, 40), (80, 40, 30), (240, 110, 40), None), ((200, 60, 40), (70, 30, 30), (250, 200, 80), (255, 150, 40))],
    'morto_vivo':   [((120, 90, 70), (90, 76, 60), (150, 150, 140), None), ((40, 40, 46), (210, 204, 186), (120, 120, 126), None), ((60, 70, 80), (180, 176, 160), (110, 220, 200), (110, 230, 210))],
    'tritao':       [((220, 120, 110), (150, 120, 80), (160, 160, 150), None), ((90, 170, 160), (70, 110, 120), (200, 230, 230), None), ((60, 140, 170), (40, 70, 100), (230, 210, 150), (120, 240, 230))],
    'licantropo':   [((120, 120, 126), (90, 64, 44), (150, 140, 120), None), ((190, 196, 210), (60, 56, 60), (160, 170, 190), None), ((220, 220, 230), (70, 60, 56), (230, 220, 160), (250, 220, 120))],
    'vampiro':      [((170, 40, 50), (40, 30, 36), (170, 170, 176), None), ((150, 20, 34), (30, 24, 30), (200, 168, 70), None), ((90, 10, 20), (20, 16, 20), (226, 186, 70), (220, 20, 40))],
    'mumia':        [((190, 160, 100), (140, 110, 70), (120, 110, 90), None), ((226, 186, 70), (60, 70, 130), (40, 70, 150), None), ((240, 200, 80), (40, 60, 140), (60, 90, 190), (40, 160, 200))],
}


def tex_de(raca, t):
    metal, cabo, acento, gema = PALETA[raca][t - 1]
    x = Textura(hash((raca, t)) & 0xfff if False else 700 + list(PALETA).index(raca) * 10 + t)
    x.tinta('metal', metal, 8)
    x.tinta('metal_claro', tuple(min(255, c + 34) for c in metal), 5)
    x.tinta('metal_escuro', tuple(max(0, c - 34) for c in metal), 6)
    x.tinta('cabo', cabo, 8, 'h')
    x.tinta('couro', tuple(max(0, c - 20) for c in cabo), 6, 'h')
    x.tinta('acento', acento, 8)
    x.tinta('gema', gema or acento, 10)
    return x


def C(de, ate, tinta, x, **k):
    return cubo(de, ate, tinta, x, **k)


def cabo_padrao(x, y0, y1, w=1.6):
    a, b = 8 - w / 2, 8 + w / 2
    e = [C([a, y0, a], [b, y1, b], 'cabo', x)]
    for y in range(int(y0) + 1, int(y1) - 1, 3):
        e.append(C([a - 0.2, y, a - 0.2], [b + 0.2, y + 1, b + 0.2], 'couro', x))   # tiras de couro
    return e


def humano(x, t):
    e = cabo_padrao(x, 0.5, 5)
    e += [C([7.2, 0, 7.2], [8.8, 1, 8.8], 'acento', x),                    # pomo
          C([3.5 if t < 3 else 2.5, 5, 7], [12.5 if t < 3 else 13.5, 6.2, 9], 'acento', x),   # guarda
          C([7, 6.2, 7.6], [9, 21 if t > 1 else 19, 8.4], 'metal', x),     # lâmina
          C([7.6, 6.2, 7.5], [8.4, 20 if t > 1 else 18, 8.5], 'metal_claro', x),  # fio central
          C([7.5, 21 if t > 1 else 19, 7.7], [8.5, 22.5 if t > 1 else 20.2, 8.3], 'metal', x)]   # ponta
    if t == 3:
        e += [C([7.4, 5.1, 6.6], [8.6, 6.1, 9.4], 'gema', x)]
    return e


def anao(x, t):
    e = cabo_padrao(x, 0, 13, 1.8)
    e += [C([3, 12, 5.5], [13, 16.5, 10.5], 'metal', x),                   # cabeça do martelo
          C([2.5, 12.5, 5], [3.5, 16, 11], 'metal_escuro', x), C([12.5, 12.5, 5], [13.5, 16, 11], 'metal_escuro', x),
          C([7, 16.5, 7], [9, 17.5, 9], 'acento', x)]
    if t >= 2:
        e += [C([3.2, 13.5, 4.9], [12.8, 14.5, 11.1], 'acento', x)]        # faixa de runas
    if t >= 2:
        e += [C([13.5, 13, 7], [16, 15.5, 9], 'metal_escuro', x)]          # bico de picareta
    if t == 3:
        e += [C([7, 13, 4.5], [9, 15, 5.1], 'gema', x), C([0.5, 12, 6.5], [2.5, 16.5, 9.5], 'metal', x)]
    return e


def gnomo(x, t):
    e = cabo_padrao(x, 0, 9, 1.4)
    e += [C([4, 8.5, 7.2], [12, 10, 8.8], 'metal', x), C([3, 7, 7.4], [4.5, 9, 8.6], 'metal_claro', x),
          C([11.5, 7, 7.4], [13, 9, 8.6], 'metal_claro', x)]
    if t >= 2:
        e += [C([7.3, 10, 7.3], [8.7, 13, 8.7], 'metal_claro', x)]         # ponta de cristal
    if t == 3:
        e += [C([7, 13, 7], [9, 15, 9], 'gema', x, rot=('y', 45, [8, 14, 8])), C([6.8, 4, 6.8], [9.2, 5, 9.2], 'acento', x)]
    return e


def goblin(x, t):
    e = cabo_padrao(x, 0, 4.5, 1.6)
    larg = 3.5 if t == 1 else 5
    e += [C([6.5, 4.5, 6.5], [9.5, 5.5, 9.5], 'acento', x),
          C([7, 5.5, 7.6], [7 + larg, 15 if t > 1 else 13, 8.4], 'metal', x)]
    for y in range(6, 15 if t > 1 else 13, 2):                             # dentes da serra
        e.append(C([7 + larg, y, 7.7], [8 + larg, y + 1, 8.3], 'metal_escuro', x))
    if t >= 2:
        e += [C([7.5, 8, 7.5], [8.5, 9, 8.5], 'metal_escuro', x), C([9, 11, 7.5], [10, 12, 8.5], 'metal_escuro', x)]  # ferrugem
    if t == 3:
        e += [C([7.4, 4.6, 6.4], [8.6, 5.4, 9.6], 'gema', x)]
    return e


def elfo_sombrio(x, t):
    e = cabo_padrao(x, 0, 4, 1.4)
    e += [C([5, 4, 7.2], [11, 5, 8.8], 'acento', x)]
    comp = [10, 13, 15][t - 1]
    e += [C([7.3, 5, 7.6], [8.9, 5 + comp * 0.6, 8.4], 'metal', x),
          C([7.6, 5 + comp * 0.6, 7.6], [9.6, 5 + comp, 8.4], 'metal', x, rot=('z', -22.5, [8, 5 + comp * 0.6, 8]))]
    if t >= 2:
        e += [C([4.5, 3.5, 7.5], [5.5, 6, 8.5], 'acento', x), C([10.5, 3.5, 7.5], [11.5, 6, 8.5], 'acento', x)]
    if t == 3:
        e += [C([7.4, 0, 7.4], [8.6, 1, 8.6], 'gema', x)]
    return e


def fada(x, t):
    alto = [12, 16, 22][t - 1]
    e = [C([7.4, 0, 7.4], [8.6, alto, 8.6], 'cabo', x)]
    topo = alto
    e += [C([6, topo, 7], [10, topo + 1, 9], 'acento', x), C([7, topo - 1, 6], [9, topo + 2, 10], 'acento', x),
          C([7.2, topo + 0.5, 7.2], [8.8, topo + 2.5, 8.8], 'gema', x)]
    if t >= 2:
        e += [C([5, topo + 1, 7.6], [6.5, topo + 3, 8.4], 'acento', x), C([9.5, topo + 1, 7.6], [11, topo + 3, 8.4], 'acento', x)]
    if t == 3:
        e += [C([6.8, topo + 2.5, 6.8], [9.2, topo + 5, 9.2], 'gema', x, rot=('y', 45, [8, topo + 3.7, 8])),
              C([7, alto * 0.45, 7], [9, alto * 0.45 + 1, 9], 'acento', x)]
    return e


def orc(x, t):
    e = cabo_padrao(x, 0, 16, 1.8)
    e += [C([8.9, 11, 7.3], [13.5, 15.5, 8.7], 'metal', x), C([13.5, 10, 7.4], [14.5, 16.5, 8.6], 'metal_claro', x)]
    if t >= 2:
        e += [C([2.5, 11, 7.3], [7.1, 15.5, 8.7], 'metal', x), C([1.5, 10, 7.4], [2.5, 16.5, 8.6], 'metal_claro', x)]  # lâmina dupla
    e += [C([7, 16, 7], [9, 18, 9], 'metal_escuro', x)]
    if t >= 2:
        e += [C([6.8, 9, 6.8], [9.2, 10, 9.2], 'acento', x)]
    if t == 3:
        e += [C([7.5, 18, 7.5], [8.5, 20, 8.5], 'metal_escuro', x), C([7.3, 12.5, 6.9], [8.7, 14, 9.1], 'gema', x)]
    return e


def meio_gigante(x, t):
    e = [C([7.2, 0, 7.2], [8.8, 5, 8.8], 'cabo', x), C([6.5, 5, 6.5], [9.5, 11, 9.5], 'cabo', x),
         C([5.5, 11, 5.5], [10.5, 18 if t > 1 else 16, 10.5], 'metal' if t > 1 else 'cabo', x)]
    if t == 1:
        e += [C([5.3, 12, 5.3], [10.7, 13, 10.7], 'acento', x), C([10.4, 14, 7], [11.5, 15, 8], 'metal_escuro', x)]
    if t >= 2:
        e += [C([5.2, 13, 5.2], [10.8, 14, 10.8], 'acento', x), C([5.2, 16, 5.2], [10.8, 17, 10.8], 'acento', x)]
    if t == 3:
        e += [C([4.5, 18, 4.5], [11.5, 20, 11.5], 'metal_claro', x), C([7, 20, 7], [9, 21, 9], 'gema', x)]
    return e


def draconiano(x, t):
    if t == 1:
        e = cabo_padrao(x, 0, 4.5, 1.6) + [C([5, 4.5, 7], [11, 5.5, 9], 'acento', x),
             C([7, 5.5, 7.6], [9.5, 13, 8.4], 'metal', x), C([8, 13, 7.6], [10.5, 17, 8.4], 'metal', x, rot=('z', -22.5, [9, 13, 8]))]
        return e
    alto = 18 if t == 2 else 20
    e = [C([7.3, 0, 7.3], [8.7, alto, 8.7], 'cabo', x)]
    e += [C([8.7, alto - 6, 7.5], [13, alto - 1, 8.5], 'metal', x), C([7, alto, 7.6], [9, alto + 4, 8.4], 'metal_claro', x),
          C([6.8, alto - 7, 6.8], [9.2, alto - 6, 9.2], 'acento', x)]
    if t == 3:
        e += [C([3, alto - 5, 7.5], [7.3, alto - 2, 8.5], 'metal', x), C([7.4, alto - 4, 7.0], [8.6, alto - 3, 9.0], 'gema', x)]
    return e


def morto_vivo(x, t):
    alto = [16, 18, 20][t - 1]
    e = [C([7.3, 0, 7.3], [8.7, alto, 8.7], 'cabo', x)]
    e += [C([8.7, alto - 2, 7.6], [14, alto - 0.5, 8.4], 'metal', x),       # lâmina da foice
          C([13, alto - 4, 7.6], [14.5, alto - 2, 8.4], 'metal', x), C([14, alto - 6, 7.6], [15.2, alto - 4, 8.4], 'metal_claro', x)]
    if t >= 2:
        e += [C([6.8, alto - 1, 6.8], [9.2, alto + 0.5, 9.2], 'acento', x), C([7.1, 3, 7.1], [8.9, 4, 8.9], 'acento', x)]
    if t == 3:
        e += [C([7.2, alto + 0.5, 7.2], [8.8, alto + 2, 8.8], 'gema', x), C([2, alto - 1.5, 7.7], [7.3, alto - 0.5, 8.3], 'metal_escuro', x)]
    return e


def tritao(x, t):
    alto = [18, 20, 22][t - 1]
    e = [C([7.4, 0, 7.4], [8.6, alto, 8.6], 'cabo', x), C([7.1, alto - 1, 7.1], [8.9, alto, 8.9], 'acento', x)]
    e += [C([7.3, alto, 7.6], [8.7, alto + 3, 8.4], 'metal', x), C([7.6, alto + 3, 7.7], [8.4, alto + 4, 8.3], 'metal_claro', x)]
    if t == 1:
        e += [C([6.8, alto + 0.5, 7.7], [7.3, alto + 1.5, 8.3], 'metal', x)]   # farpa
    if t == 3:
        e += [C([5, alto, 7.6], [11, alto + 1, 8.4], 'metal', x),
              C([5, alto + 1, 7.6], [6, alto + 3.5, 8.4], 'metal', x), C([10, alto + 1, 7.6], [11, alto + 3.5, 8.4], 'metal', x),
              C([7.4, alto - 2.5, 7.0], [8.6, alto - 1.5, 9.0], 'gema', x)]
    return e


def licantropo(x, t):
    e = [C([6, 0, 6], [10, 5, 10], 'couro', x), C([5.8, 4, 5.8], [10.2, 5.5, 10.2], 'metal', x)]
    comp = [4, 5, 6][t - 1]
    for i, zx in enumerate((6, 7.5, 9)):
        e.append(C([zx, 5.5, 7.4], [zx + 1, 5.5 + comp, 8.6], 'metal_claro', x, rot=('x', -22.5, [zx + 0.5, 5.5, 8])))
    if t >= 2:
        e += [C([5.7, 2, 5.7], [10.3, 3, 10.3], 'acento', x)]
    if t == 3:
        e += [C([7.4, 2.8, 5.4], [8.6, 4, 5.8], 'gema', x)]
    return e


def vampiro(x, t):
    e = cabo_padrao(x, 0.5, 4.5, 1.3)
    e += [C([7.2, 0, 7.2], [8.8, 0.8, 8.8], 'acento', x), C([5, 4.5, 7.3], [11, 5.3, 8.7], 'acento', x),
          C([10.2, 1.5, 7.5], [11, 4.5, 8.5], 'acento', x),                   # guarda em arco
          C([7.6, 5.3, 7.7], [8.4, 20 if t > 1 else 18, 8.3], 'metal_claro', x)]
    if t >= 2:
        e += [C([7.3, 5.3, 7.5], [8.7, 9, 8.5], 'metal', x)]
    e += [C([7.5, 4.6, 6.9], [8.5, 5.4, 9.1], 'gema' if t == 3 else 'metal', x)]
    return e


def mumia(x, t):
    e = cabo_padrao(x, 0, 4.5, 1.5)
    e += [C([6, 4.5, 7.2], [10, 5.3, 8.8], 'acento', x),
          C([7.2, 5.3, 7.6], [8.8, 11, 8.4], 'metal', x),                     # parte reta
          C([7.5, 11, 7.6], [11.5, 12.5, 8.4], 'metal', x),                   # curva do khopesh
          C([10.5, 12.5, 7.6], [12.5, 15.5, 8.4], 'metal', x), C([8.5, 15, 7.6], [11, 16.5, 8.4], 'metal_claro', x)]
    if t >= 2:
        e += [C([7.1, 1.5, 7.1], [8.9, 2.5, 8.9], 'acento', x)]
    if t == 3:
        e += [C([7.4, 0, 7.4], [8.6, -1.5, 8.6], 'acento', x) if False else C([7.2, -1.2, 7.2], [8.8, 0, 8.8], 'acento', x),
              C([7.4, 4.4, 6.7], [8.6, 5.4, 9.3], 'gema', x), C([11, 15.5, 7.7], [12, 17, 8.3], 'metal_claro', x)]
    return e


FORMAS = {'humano': humano, 'anao': anao, 'gnomo': gnomo, 'goblin': goblin, 'elfo_sombrio': elfo_sombrio, 'fada': fada,
          'orc': orc, 'meio_gigante': meio_gigante, 'draconiano': draconiano, 'morto_vivo': morto_vivo, 'tritao': tritao,
          'licantropo': licantropo, 'vampiro': vampiro, 'mumia': mumia}


def main():
    if '--forcar' not in sys.argv:
        print('Substituído por scripts/armas_pixel.py; use --forcar para gerar os modelos antigos.'); return
    with zipfile.ZipFile(PACK) as z:
        data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    for raca, forma in FORMAS.items():
        for t in (1, 2, 3):
            caminho = f'assets/reinos/models/item/armas/{raca}_{t}.json'
            antigo = json.loads(data[caminho])
            x = tex_de(raca, t)
            ref = f'reinos:item/armas/{raca}_{t}'
            novo = {'parent': 'minecraft:item/handheld', 'textures': {'0': ref, 'particle': ref}, 'elements': forma(x, t)}
            if 'display' in antigo:
                novo['display'] = antigo['display']
            data[caminho] = json.dumps(novo, indent=1).encode()
            data[f'assets/reinos/textures/item/armas/{raca}_{t}.png'] = x.png()
    temp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED) as z:
        for n, b in sorted(data.items()):
            z.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), b, zipfile.ZIP_DEFLATED)
    temp.replace(PACK)
    print('Armas:', len(FORMAS) * 3, 'modelos')


if __name__ == '__main__':
    main()
