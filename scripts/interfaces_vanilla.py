#!/usr/bin/env python3
"""Tema pergaminho e madeira para as telas do próprio Minecraft (inventário, baú, bancada, fornalhas...).

Não desenha tela nova: pega a textura original da versão do jogo e troca cada tom de cinza por um tom da
paleta do REINOS. O formato, os espaços e as setas ficam exatamente onde o jogo espera. Fundo claro de
propósito, porque o jogo escreve os títulos dessas telas em cinza escuro e isso não dá para mudar pelo pack.

Inclui o inventário do modo criativo (abas e barra de rolagem). Também muda a caixa de descrição dos itens (madeira escura com borda dourada), os botões (madeira) e a
barra de atalhos. Os menus próprios do REINOS têm fundo à parte (scripts/fundos_menus.py).

As texturas originais vêm do espelho público de assets do jogo no GitHub (ou de --origem com a pasta
assets/minecraft/textures/gui extraída do client.jar).

Uso: python3 scripts/interfaces_vanilla.py [--versao 26.3] [--origem pasta] [--previa /tmp/interfaces.png]
"""
from pathlib import Path
import argparse, io, urllib.request, zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
ESPELHO = 'https://raw.githubusercontent.com/InventivetalentDev/minecraft-assets/{v}/assets/minecraft/textures/gui/{p}'

TELAS = ['anvil', 'beacon', 'blast_furnace', 'brewing_stand', 'cartography_table', 'crafter', 'crafting_table',
         'dispenser', 'enchanting_table', 'furnace', 'generic_54', 'grindstone', 'hopper', 'horse', 'inventory',
         'loom', 'shulker_box', 'smithing', 'smoker', 'stonecutter', 'villager',
         'creative_inventory/tab_inventory', 'creative_inventory/tab_items', 'creative_inventory/tab_item_search']
# abas e barra de rolagem do inventário do criativo
ABAS = [f'tab_{lado}_{estado}_{i}' for lado in ('top', 'bottom') for estado in ('selected', 'unselected') for i in range(1, 8)] + ['scroller', 'scroller_disabled']
BOTOES = ['button', 'button_disabled', 'button_highlighted']
BARRA = ['hotbar', 'hotbar_selection', 'hotbar_offhand_left', 'hotbar_offhand_right']

# cinza original -> pergaminho (telas)
PERGAMINHO = [(0, (46, 29, 17)), (55, (86, 60, 36)), (85, (124, 90, 54)), (139, (166, 135, 95)),
              (198, (216, 195, 152)), (255, (244, 231, 200))]
# cinza original -> madeira (botões e barra)
MADEIRA = [(0, (28, 18, 11)), (60, (58, 39, 24)), (86, (82, 56, 33)), (111, (112, 78, 46)),
           (170, (168, 128, 80)), (255, (236, 196, 104))]

def curva(pontos, v):
    for (a, ca), (b, cb) in zip(pontos, pontos[1:]):
        if v <= b:
            t = (v - a) / (b - a) if b > a else 0
            return tuple(round(ca[i] + (cb[i] - ca[i]) * t) for i in range(3))
    return pontos[-1][1]

def recolorir(img, pontos, grao=False, todos=False):
    img = img.convert('RGBA'); px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a == 0 or (not todos and max(r, g, b) - min(r, g, b) > 6): continue   # só tons de cinza; setas e ícones coloridos ficam
            c = curva(pontos, (r + g + b) // 3)
            if grao and r == 198:   # fibra leve do pergaminho, só no fundo das telas
                d = ((x * 7 + y * 13) ^ (x * y)) % 9
                c = tuple(v + (-3 if d == 0 else 3 if d == 1 else 0) for v in c)
            px[x, y] = c + (a,)
    return img

def dica_fundo(img):
    img = img.convert('RGBA'); px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            if px[x, y][3]: px[x, y] = (30, 21, 14, 238)
    return img

def dica_borda(img):
    """Moldura roxa da dica (claro em cima, escuro embaixo) vira dourada no mesmo degradê."""
    img = img.convert('RGBA'); px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if not a: continue
            t = max(0.0, min(1.0, (b - 127) / 128))
            px[x, y] = tuple(round(lo + (hi - lo) * t) for lo, hi in zip((150, 104, 40), (236, 190, 92))) + (210,)
    return img

def selecao(img):
    """Moldura branca do item escolhido na barra vira dourada."""
    img = img.convert('RGBA'); px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a:   # a moldura original é levemente esverdeada, então vai pelo brilho
                px[x, y] = curva([(0, (60, 40, 16)), (160, (176, 128, 52)), (255, (250, 214, 120))], (r + g + b) // 3) + (a,)
    return img

def baixar(versao, origem, caminho):
    if origem: return (Path(origem) / caminho).read_bytes()
    with urllib.request.urlopen(ESPELHO.format(v=versao, p=caminho), timeout=30) as r: return r.read()

def gerar(versao, origem):
    saida = {}
    abrir = lambda c: Image.open(io.BytesIO(baixar(versao, origem, c)))
    for t in TELAS:
        saida[f'container/{t}.png'] = recolorir(abrir(f'container/{t}.png'), PERGAMINHO, grao=True)
    for a in ABAS:
        saida[f'sprites/container/creative_inventory/{a}.png'] = recolorir(abrir(f'sprites/container/creative_inventory/{a}.png'), PERGAMINHO, grao=True)
    for b in BOTOES:
        saida[f'sprites/widget/{b}.png'] = recolorir(abrir(f'sprites/widget/{b}.png'), MADEIRA)
        saida[f'sprites/widget/{b}.png.mcmeta'] = baixar(versao, origem, f'sprites/widget/{b}.png.mcmeta')
    saida['sprites/tooltip/background.png'] = dica_fundo(abrir('sprites/tooltip/background.png'))
    saida['sprites/tooltip/frame.png'] = dica_borda(abrir('sprites/tooltip/frame.png'))
    for f in ('background', 'frame'):
        saida[f'sprites/tooltip/{f}.png.mcmeta'] = baixar(versao, origem, f'sprites/tooltip/{f}.png.mcmeta')
    for h in BARRA:
        img = abrir(f'sprites/hud/{h}.png')
        saida[f'sprites/hud/{h}.png'] = selecao(img) if h == 'hotbar_selection' else recolorir(img, MADEIRA, todos=True)
    return saida

def main():
    ap = argparse.ArgumentParser(); ap.add_argument('--versao', default='26.3'); ap.add_argument('--origem')
    ap.add_argument('--previa'); a = ap.parse_args()
    arquivos = gerar(a.versao, a.origem)
    with zipfile.ZipFile(PACK) as z: data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    for caminho, conteudo in arquivos.items():
        if isinstance(conteudo, Image.Image):
            buf = io.BytesIO(); conteudo.save(buf, 'PNG'); conteudo = buf.getvalue()
        data['assets/minecraft/textures/gui/' + caminho] = conteudo
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for n, b in sorted(data.items()): z.writestr(n, b)
    tmp.replace(PACK)
    print(f'Interfaces: {len(TELAS)} telas, {len(ABAS)} abas do criativo, {len(BOTOES)} botões, dica e barra; pack com {PACK.stat().st_size // 1024} KB')
    if a.previa:
        mostrar = [arquivos[f'container/{t}.png'].crop((0, 0, 176, 222 if t == 'generic_54' else 166)) for t in ('inventory', 'crafting_table', 'furnace', 'generic_54')]
        W = sum(m.width + 8 for m in mostrar) ; prev = Image.new('RGBA', (W, 260), (40, 40, 40, 255)); x = 0
        for m in mostrar: prev.alpha_composite(m, (x, 0)); x += m.width + 8
        prev.alpha_composite(arquivos['sprites/widget/button.png'], (0, 232)); prev.alpha_composite(arquivos['sprites/widget/button_highlighted.png'], (210, 232))
        dica = Image.new('RGBA', (100, 100)); dica.alpha_composite(arquivos['sprites/tooltip/background.png']); dica.alpha_composite(arquivos['sprites/tooltip/frame.png'])
        prev.alpha_composite(dica.crop((0, 0, 100, 24)), (420, 232))
        prev.alpha_composite(arquivos['sprites/hud/hotbar.png'], (530, 234)); prev.alpha_composite(arquivos['sprites/hud/hotbar_selection.png'], (529, 233))
        prev.resize((prev.width * 2, prev.height * 2), Image.NEAREST).save(a.previa)

if __name__ == '__main__': main()
