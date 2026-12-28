"""Pranchas renderizadas (não são capturas do jogo). O atril desenhado aqui só imita as medidas do atril do Minecraft."""
import json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import marcadores as M
from reinos_studio import exportar as X, render as R

A = Path(__file__).resolve().parent
F = lambda s: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', s)
FUNDO = ('7d9a6b', '5a7350')


def atril():
    m = M.Modelo('atril'); m.caixa('base', (0, 0, 0), (16, 2, 16), 'carvalho'); m.caixa('pe', (4, 2, 4), (12, 14, 12), 'carvalho')
    m.caixa('tampo', (0, 12, 0), (16, 16, 13), 'carvalho:madeira@3.4', (22.5, 0, 0), em=(8, 8, 8)); m.fechar()
    return R.quads_mc(X.mcjson(m, 'x'), m.tex)


def ler(id): return R.carregar(A / f'models/{id}.json', A / f'textures/{id}.png')


def tudo(pasta):
    pasta.mkdir(parents=True, exist_ok=True); at = atril(); W, H = 230, 290
    def q(id, esc=6.9, foco=(8, 16, 8), yaw=-28, com=True, tam=(W, H)): return np.array(R.desenhar((at if com else []) + ler(id), tam, R.camera(yaw, 14), ss=2, foco=foco, escala=esc, fundo=FUNDO).convert('RGB'))
    def prancha(linhas, titulo, colunas, lados, nome):
        corpo = np.vstack([np.hstack(l) for l in linhas]); im = Image.new('RGB', (corpo.shape[1] + 130, corpo.shape[0] + 78), (38, 32, 28)); im.paste(Image.fromarray(corpo), (130, 78)); d = ImageDraw.Draw(im)
        d.text((14, 8), titulo, font=F(20), fill=(240, 206, 130)); d.text((14, 34), 'Renderização dos modelos. Não é captura do Minecraft.', font=F(12), fill=(190, 178, 160))
        for i, c in enumerate(colunas): d.text((130 + i * W + W // 2, 66), c, font=F(14), fill=(235, 225, 205), anchor='mm')
        for i, l in enumerate(lados): d.text((12, 78 + i * linhas[0][0].shape[0] + 140), l, font=F(14), fill=(235, 225, 205), anchor='lm')
        im.save(pasta / nome)
    prancha([[q(f'hut_{t}_{n}') for n in range(1, 6)] for t in M.NOMES], 'Marcadores de construção A07', [f'Nível {n}' for n in range(1, 6)], list(M.NOMES.values()), 'marcadores-niveis.png')
    prancha([[q(f'hut_{t}_1') for t in M.PROPOSTAS], [q(f'placa_{t}', 10, (8, 8, 8), -20, False) for t in M.PROPOSTAS]], 'Propostas: ofícios sem construção própria ainda', list(M.PROPOSTAS.values()), ['Marcador', 'Placa'], 'marcadores-propostas.png')
    def ic(t, k): return np.array(Image.alpha_composite(Image.new('RGBA', (32 * k, 32 * k), (139, 139, 139, 255)), Image.open(A / f'icons/hut_{t}.png').convert('RGBA').resize((32 * k, 32 * k), 0)).convert('RGB'))
    linhas = [[q(f'placa_{t}', 10, (8, 8, 8), -20, False) for t in M.NOMES], [np.pad(ic(t, 6), ((49, 49), (19, 19), (0, 0)), constant_values=60) for t in M.NOMES], [q(f'hut_{t}_3', yaw=205) for t in M.NOMES]]
    prancha(linhas, 'Placa, ícone de inventário e costas', list(M.NOMES.values()), ['Placa', 'Inventário', 'Costas'], 'marcadores-usos.png')
