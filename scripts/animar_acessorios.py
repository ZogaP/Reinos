#!/usr/bin/env python3
"""Texturas animadas nos acessórios 3D (só pack, sem código no servidor).

O Minecraft anima uma textura de item quando ela é uma tira vertical de quadros com um .png.mcmeta ao lado.
Aqui cada acessório escolhido vira 8 quadros a partir do primeiro (a textura original), então rodar de novo
não acumula efeito:
  halo_fada          brilho dourado pulsando
  chifres_draconiano brasa acendendo e apagando
  gola_vampiro       rubi pulsando
  barbatanas_tritao  reflexo de água correndo na diagonal
  coroa_real         joias cintilando
"""
from pathlib import Path
import io, json, math, zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
PASTA = 'assets/reinos/textures/item/acessorios/'
QUADROS = 8


def lim(v):
    return max(0, min(255, int(round(v))))


def pulso(f):
    return 0.5 - 0.5 * math.cos(2 * math.pi * f / QUADROS)   # 0 → 1 → 0


def brilho(c, k):
    return (lim(c[0] * k), lim(c[1] * k), lim(c[2] * k), c[3])


def mistura(c, alvo, t):
    return (lim(c[0] + (alvo[0] - c[0]) * t), lim(c[1] + (alvo[1] - c[1]) * t), lim(c[2] + (alvo[2] - c[2]) * t), c[3])


def halo(base, f, x, y, c):
    return brilho(c, 1 + 0.35 * pulso(f)) if c[0] > 150 and c[1] > 120 else c


def brasa(base, f, x, y, c):
    return mistura(c, (255, 120, 40, 255), 0.38 * pulso(f))


def rubi(base, f, x, y, c):
    if c[0] > 140 and c[1] < 60:                      # vermelho forte = rubi
        return brilho(c, 0.85 + 0.55 * pulso(f))
    if c[0] > 180 and c[1] > 130 and c[2] < 110:      # ouro do broche: brilho leve
        return brilho(c, 1 + 0.12 * pulso(f))
    return c


def agua(base, f, x, y, c):
    d = (x + y - f * 4) % 32
    return brilho(c, 1.28) if d < 3 else brilho(c, 1.12) if d < 5 else c


def cintila(base, f, x, y, c):
    if c[0] < 150:
        return c
    pontos = [(3, 2), (6, 5), (1, 6), (5, 1), (2, 4), (7, 3), (4, 7), (0, 0)]
    px, py = pontos[f % len(pontos)]
    if (x % 8, y % 8) == (px, py):
        return (255, 255, 236, c[3])
    if abs(x % 8 - px) + abs(y % 8 - py) == 1:
        return brilho(c, 1.25)
    return c


EFEITOS = {'halo_fada': (halo, 3, True), 'chifres_draconiano': (brasa, 5, True), 'gola_vampiro': (rubi, 3, True),
           'barbatanas_tritao': (agua, 2, False), 'coroa_real': (cintila, 3, False)}


def animar(png, efeito):
    im = Image.open(io.BytesIO(png)).convert('RGBA')
    w = im.width
    base = im.crop((0, 0, w, w))                       # se já for tira, parte do primeiro quadro
    tira = Image.new('RGBA', (w, w * QUADROS))
    for f in range(QUADROS):
        q = base.copy()
        for y in range(w):
            for x in range(w):
                c = base.getpixel((x, y))
                if c[3]:
                    q.putpixel((x, y), efeito(base, f, x, y, c))
        tira.paste(q, (0, f * w))
    b = io.BytesIO(); tira.save(b, 'PNG')
    return b.getvalue()


def main():
    with zipfile.ZipFile(PACK) as z:
        data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    for nome, (fn, tempo, suave) in EFEITOS.items():
        caminho = PASTA + nome + '.png'
        data[caminho] = animar(data[caminho], fn)
        data[caminho + '.mcmeta'] = json.dumps({'animation': {'frametime': tempo, 'interpolate': suave}}, indent=2).encode()
    temp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED) as z:
        for n, b in sorted(data.items()):
            z.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), b, zipfile.ZIP_DEFLATED)
    temp.replace(PACK)
    print('Animados:', ', '.join(EFEITOS))


if __name__ == '__main__':
    main()
