#!/usr/bin/env python3
"""Ícones 2D das armas raciais no inventário (16x16, em diagonal como a espada do jogo).

O modelo 3D de scripts/armas_racas.py continua na mão, no chão e em terceira pessoa; o ícone plano vale só
na tela (inventário, baú, barra de atalhos), onde um modelo 3D de 16 px fica embolado. A troca é feita na
definição do item com "display_context". Mesma paleta por raça e tier do modelo 3D: tier 2 ganha os
detalhes em acento e o tier 3 a gema e um brilho na ponta. O arco do elfo continua vanilla.

Cada arma é um punhado de caixas no eixo da diagonal: u vai do cabo (0) à ponta (15) e v é a distância
para o lado (negativo = baixo/esquerda). Contorno e sombreado saem automáticos.

Uso: python3 scripts/icones_armas.py [--previa /tmp/icones.png]
"""
from pathlib import Path
import io, json, sys, zipfile
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from armas_racas import PALETA  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'

# (u0, u1, v0, v1, material); material: m metal, c cabo, a acento, g gema, x detalhe (tier 2+)
def b(u0, u1, v0, v1, mat): return (u0, u1, v0, v1, mat)

def curva(u0, u1, v0a, v0b, larg, mat, passo=0.5):
    """Lâmina curva: faixa de largura larg cujo lado de baixo vai de v0a a v0b ao longo de u."""
    out, u = [], u0
    while u < u1:
        t = (u - u0) / max(0.01, u1 - u0); v = v0a + (v0b - v0a) * t
        out.append(b(u, u + passo, v, v + larg, mat)); u += passo
    return out

FORMAS = {
    'humano': [b(0, 1, -.6, .6, 'a'), b(1, 3.6, -.5, .5, 'c'), b(3.6, 4.6, -2.6, 2.6, 'a'), b(4.6, 13.6, -1.1, 1.1, 'm'),
               b(13.6, 14.8, -.6, .6, 'm'), b(4.6, 12, -.2, .2, 'x'), b(3.6, 4.6, -.4, .4, 'g')],
    'anao': [b(0, 10.5, -.5, .5, 'c'), b(10.5, 14, -3.6, 3.6, 'm'), b(11.6, 12.4, -3.6, 3.6, 'x'), b(14, 15, -1.6, 1.6, 'm'),
             b(11.5, 12.5, -.6, .6, 'g'), b(0, .8, -.8, .8, 'a')],
    'gnomo': [b(0, 9, -.5, .5, 'c'), b(9, 10.6, -5.2, 5.2, 'm'), b(9.4, 10.2, -5.8, -4.6, 'm'), b(9.4, 10.2, 4.6, 5.8, 'm'),
              b(10.6, 14.6, -.6, .6, 'm'), b(9.2, 10.4, -.6, .6, 'g'), b(10.6, 12, -.6, .6, 'x')],
    'goblin': [b(0, 4, -.5, .5, 'c'), b(4, 5, -1.6, 1.6, 'a'), b(5, 12.5, -1.1, 1.6, 'm'), b(12.5, 13.8, -.6, 1.1, 'm')]
              + [b(u, u + .9, 1.6, 2.4, 'm') for u in (6, 8, 10)] + [b(5, 11, -.2, .4, 'x'), b(0, .8, -.6, .6, 'g')],
    'elfo_sombrio': [b(1, 4.5, -.5, .5, 'c'), b(4.5, 5.5, -1.6, 1.6, 'a'), b(5.5, 11.5, -.9, .9, 'm'), b(11.5, 12.8, -.4, .4, 'm'),
                     b(.2, 1.2, -.7, .7, 'g'), b(5.5, 10, -.2, .2, 'x')],
    'fada': [b(0, 10.5, -.5, .5, 'c'), b(10.5, 14.5, -.6, .6, 'a'), b(11.9, 13.1, -2.2, 2.2, 'a'), b(11.9, 13.1, -.6, .6, 'g'),
             b(3, 4, -.7, .7, 'x'), b(6, 7, -.7, .7, 'x')],
    'orc': [b(0, 13.5, -.5, .5, 'c'), b(8.6, 13.4, .5, 4.6, 'm'), b(9.2, 12.8, 4.6, 5.4, 'm'), b(9.8, 12.2, -2.6, -.5, 'x'),
            b(10.4, 11.6, .5, 1.5, 'g'), b(0, 1, -.7, .7, 'a')],
    'meio_gigante': [b(0, 4, -.6, .6, 'c'), b(4, 8, -1.6, 1.6, 'c'), b(8, 13, -2.4, 2.4, 'c'), b(13, 14.4, -1.6, 1.6, 'c'),
                     b(6, 7, -2, 2, 'a'), b(9.4, 10.4, -2.8, -1.8, 'x'), b(11.4, 12.4, 1.8, 2.8, 'x'), b(9.4, 10.4, 1.8, 2.8, 'x'),
                     b(11.4, 12.4, -.5, .5, 'g')],
    'draconiano': [b(0, 3.6, -.5, .5, 'c'), b(3.6, 4.6, -2.2, 2.2, 'a')] + curva(4.6, 13.6, -1.0, 0.6, 2.0, 'm')
                  + [b(13.6, 14.6, .6, 1.8, 'm'), b(3.6, 4.6, -.4, .4, 'g'), b(6, 11, .3, .7, 'x')],
    'morto_vivo': [b(0, 12.5, -.5, .5, 'c')] + curva(7.5, 11.6, -3.9, -1.3, 1.3, 'm', 0.5)
                  + [b(11, 12.8, -1.6, .5, 'm'), b(5, 6, -.7, .7, 'x'), b(11.4, 12.4, -.4, .4, 'g')],
    'tritao': [b(0, 10.5, -.5, .5, 'c'), b(10.5, 11.5, -3.2, 3.2, 'm'), b(11.5, 14.8, -.5, .5, 'm'),
               b(11.5, 13.8, -3.2, -2.2, 'm'), b(11.5, 13.8, 2.2, 3.2, 'm'), b(4, 5, -.7, .7, 'x'), b(10.5, 11.5, -.5, .5, 'g')],
    'licantropo': [b(0, 3.5, -2.4, 2.4, 'c'), b(3, 4, -2.6, 2.6, 'a')]
                  + [x for v in (-2, 0, 2) for x in curva(4, 12.5 - abs(v) * .5, v - .4, v + .6, .8, 'm')]
                  + [b(.5, 1.5, -.5, .5, 'g'), b(3, 4, -.4, .4, 'x')],
    'vampiro': [b(0, 3, -.5, .5, 'c'), b(3, 4.2, -2.2, 2.2, 'a'), b(2.2, 3.2, 1.6, 2.8, 'a'), b(4.2, 15, -.5, .5, 'm'),
                b(4.2, 9, -.15, .15, 'x'), b(0, .8, -.6, .6, 'g')],
    'mumia': [b(0, 4.6, -.5, .5, 'c'), b(4.6, 5.6, -1.8, 1.8, 'a'), b(5.6, 10, -.8, .8, 'm')]
             + curva(10, 14, -.8, 2.2, 1.6, 'm') + [b(12.6, 14, 2.6, 3.6, 'm'), b(4.6, 5.6, -.4, .4, 'g'), b(6, 9, -.2, .2, 'x')],
}

def clamp(c): return tuple(max(0, min(255, round(v))) for v in c)
def mul(c, f): return clamp(v * f for v in c)

def icone(raca, tier):
    metal, cabo, acento, gema = PALETA[raca][tier - 1]
    cores = {'m': metal, 'c': cabo, 'a': acento, 'g': gema if tier == 3 and gema else (acento if tier == 2 else mul(metal, .8)),
             'x': acento}
    mapa = {}
    for y in range(16):
        for x in range(16):
            u, v = (x + 15 - y) / 2, (x - (15 - y)) / 2
            for (u0, u1, v0, v1, mat) in FORMAS[raca]:   # a última caixa que cobre o pixel vence
                if mat == 'x' and tier < 2: continue
                if u0 <= u + .25 < u1 + .25 and v0 <= v + .0 <= v1:
                    mapa[x, y] = (mat, v)
    img = Image.new('RGBA', (16, 16)); px = img.load()
    for (x, y), (mat, v) in mapa.items():
        c = cores[mat]
        if mat in 'mc':   # luz vindo de cima à esquerda: lado de baixo da diagonal mais claro no vanilla
            c = mul(c, 1.22) if v > .6 else mul(c, .78) if v < -.6 else c
        px[x, y] = c + (255,)
    borda = mul(min(metal, cabo, key=sum), .35)
    for y in range(16):
        for x in range(16):
            if (x, y) in mapa: continue
            if any((x + dx, y + dy) in mapa for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = borda + (255,)
    if tier == 3:   # brilho na ponta
        topo = max(mapa, key=lambda p: p[0] - p[1])
        px[topo[0], topo[1]] = (255, 250, 230, 255)
    return img

def main():
    with zipfile.ZipFile(PACK) as z: data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    imgs = []
    for raca in FORMAS:
        for t in (1, 2, 3):
            k = f'{raca}_{t}'; img = icone(raca, t); imgs.append(img)
            buf = io.BytesIO(); img.save(buf, 'PNG')
            data[f'assets/reinos/textures/item/armas/{k}_icone.png'] = buf.getvalue()
            data[f'assets/reinos/models/item/armas/{k}_icone.json'] = json.dumps(
                {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'reinos:item/armas/{k}_icone'}}).encode()
            data[f'assets/reinos/items/armas/{k}.json'] = json.dumps({'model': {
                'type': 'minecraft:select', 'property': 'minecraft:display_context',
                'cases': [{'when': ['gui', 'fixed'], 'model': {'type': 'minecraft:model', 'model': f'reinos:item/armas/{k}_icone'}}],
                'fallback': {'type': 'minecraft:model', 'model': f'reinos:item/armas/{k}'}}}, indent=1).encode()
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for n, bt in sorted(data.items()): z.writestr(n, bt)
    tmp.replace(PACK)
    print(f'Ícones: {len(imgs)} armas; pack com {PACK.stat().st_size // 1024} KB')
    if '--previa' in sys.argv:
        dest = sys.argv[sys.argv.index('--previa') + 1]
        prev = Image.new('RGBA', (len(FORMAS) * 20 + 4, 3 * 20 + 4), (139, 139, 139, 255))
        for i, img in enumerate(imgs):
            prev.alpha_composite(img, (4 + (i // 3) * 20, 4 + (i % 3) * 20))
        prev.resize((prev.width * 6, prev.height * 6), Image.NEAREST).save(dest)

if __name__ == '__main__': main()
