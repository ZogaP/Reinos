#!/usr/bin/env python3
"""Ícones do brasão de reino: escudo na cor do pano, borda e símbolo na cor do detalhe. O jogo pinta os três na hora.

  python scripts/brasoes_a08.py --aplicar [--previa arquivo.png]

São 20 símbolos e 2 desenhos, todos em cinza. As 16 cores do Minecraft dão 4.800 combinações sem nenhuma textura a mais.
Só acrescenta ao pack do Reinos. O mesmo conteúdo gera sempre o mesmo arquivo.
"""
import hashlib, io, json, re, sys, zipfile
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

RAIZ = Path(__file__).resolve().parents[1]
PACK = RAIZ / 'src/main/resources/REINOS-pack.zip'
DESENHOS = RAIZ / 'arte/renaissance/A08/brasoes/simbolos.txt'
SIMBOLOS = re.findall(r'"([a-z]+)"', re.search(r'SIMBOLOS = List\.of\((.*?)\);', (RAIZ / 'src/main/java/br/reinos/regras/Brasao.java').read_text('utf-8'), re.S)[1])
js = lambda o: json.dumps(o, separators=(',', ':')).encode()
CORTE = {15: 6, 14: 4, 13: 2, 12: 1}  # a ponta do escudo, igual aos brasões de raça

def png(im):
    b = io.BytesIO(); im.save(b, 'PNG'); return b.getvalue()

def camadas():
    pano, orla = Image.new('RGBA', (16, 16)), Image.new('RGBA', (16, 16))
    dentro = lambda x, y: 0 <= y < 16 and CORTE.get(y, 0) <= x < 16 - CORTE.get(y, 0)
    for y in range(16):
        for x in range(16):
            if not dentro(x, y): continue
            borda = not all(dentro(x + a, y + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if borda: v = 255 if x + y < 14 else 200; orla.putpixel((x, y), (v, v, v, 255))
            else: v = 236 if (x // 4 + y // 5) % 2 else 214; pano.putpixel((x, y), (v, v, v, 255))
    return pano, orla

def simbolos():
    L = DESENHOS.read_text('utf-8').split('\n'); fim = {}
    for i in range(0, 200, 10):
        im = Image.new('RGBA', (16, 16)); assert all(len(l) == 10 for l in L[i + 1:i + 10]), L[i]
        for y, l in enumerate(L[i + 1:i + 10]):
            for x, c in enumerate(l):
                if c != '.': v = 255 if c == '#' else 168; im.putpixel((x + 3, y + 3), (v, v, v, 255))
        fim[L[i]] = im
    return fim

def main():
    if '--aplicar' not in sys.argv: raise SystemExit(__doc__)
    assert len(SIMBOLOS) == len(set(SIMBOLOS)) == 20; pano, orla = camadas(); desenho = simbolos(); assert set(desenho) == set(SIMBOLOS); novo = {}
    novo['assets/reinos/textures/item/brasoes/pano.png'], novo['assets/reinos/textures/item/brasoes/orla.png'] = png(pano), png(orla)
    for s in SIMBOLOS:
        novo[f'assets/reinos/textures/item/brasoes/{s}.png'] = png(desenho[s])
        novo[f'assets/reinos/models/item/brasoes/{s}.json'] = js({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'reinos:item/brasoes/pano', 'layer1': 'reinos:item/brasoes/orla', 'layer2': f'reinos:item/brasoes/{s}'}})
        novo[f'assets/reinos/items/brasoes/{s}.json'] = js({'model': {'type': 'minecraft:model', 'model': f'reinos:item/brasoes/{s}', 'tints': [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 3949738}, {'type': 'minecraft:custom_model_data', 'index': 1, 'default': 16701501}, {'type': 'minecraft:custom_model_data', 'index': 1, 'default': 16701501}]}})
    with zipfile.ZipFile(PACK) as z: velhos = [(i, z.read(i)) for i in z.infolist() if not i.is_dir() and i.filename not in novo]
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED) as z:
        for i, b in velhos: z.writestr(i, b)
        for n, b in sorted(novo.items()):
            i = zipfile.ZipInfo(n, (2026, 12, 28, 0, 0, 0)); i.compress_type = zipfile.ZIP_DEFLATED; i.external_attr = 0o644 << 16; z.writestr(i, b)
    with zipfile.ZipFile(tmp) as d: assert d.testzip() is None and all(d.read(i.filename) == b for i, b in velhos)
    tmp.replace(PACK); print(f'{len(velhos)} arquivos preservados, {len(novo)} de brasão, {PACK.stat().st_size} bytes\nSHA-1', hashlib.sha1(PACK.read_bytes()).hexdigest())
    if '--previa' in sys.argv: previa(pano, orla, desenho, sys.argv[sys.argv.index('--previa') + 1])

def previa(pano, orla, desenho, saida):
    C = dict(WHITE='f9fffe', ORANGE='f9801d', MAGENTA='c74ebd', LIGHT_BLUE='3ab3da', YELLOW='fed83d', LIME='80c71f', PINK='f38baa', GRAY='474f52', LIGHT_GRAY='9d9d97', CYAN='169c9c', PURPLE='8932b8', BLUE='3c44aa', BROWN='835432', GREEN='5e7c16', RED='b02e26', BLACK='1d1d21')
    rgb = lambda c: tuple(int(C[c][i:i + 2], 16) for i in (0, 2, 4)); F = lambda s: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', s)
    java = (RAIZ / 'src/main/java/br/reinos/regras/Brasao.java').read_text('utf-8'); pares = re.findall(r'\{DyeColor\.(\w+), DyeColor\.(\w+)\}', java); assert len(pares) == 20
    def um(s, a, b, e=5):
        im = Image.new('RGBA', (16, 16))
        for cam, c in ((pano, rgb(a)), (orla, rgb(b)), (desenho[s], rgb(b))):
            t = Image.new('RGBA', (16, 16))
            for i, q in enumerate(cam.get_flattened_data() if hasattr(cam, 'get_flattened_data') else cam.getdata()): t.putpixel((i % 16, i // 16), tuple(q[k] * c[k] // 255 for k in range(3)) + (q[3],))
            im.alpha_composite(t)
        return im.resize((16 * e, 16 * e), 0)
    im = Image.new('RGB', (1000, 470), (60, 52, 46)); d = ImageDraw.Draw(im); d.text((14, 10), 'Brasão por reino: os 20 símbolos com as cores da raça', font=F(16), fill=(240, 206, 130)); d.text((14, 32), 'Montagem com a arte do pack. Não é captura do Minecraft.', font=F(11), fill=(200, 188, 170))
    for i, s in enumerate(SIMBOLOS): q = um(s, *pares[i]); im.paste(q, (18 + i % 10 * 97, 60 + i // 10 * 96), q)
    d.text((14, 262), 'O mesmo símbolo com outras cores', font=F(16), fill=(240, 206, 130)); L = list(C)
    for i in range(20): s = SIMBOLOS[(i // 10) * 8]; q = um(s, L[i % 16], L[(i * 5 + 7) % 16] if L[(i * 5 + 7) % 16] != L[i % 16] else 'WHITE'); im.paste(q, (18 + i % 10 * 97, 290 + i // 10 * 90), q)
    im.save(saida)

if __name__ == '__main__': main()
