"""Sprite 32x32 de inventário: projeção a 45° na densidade nativa (~1 texel do modelo = 1 pixel), paleta fechada e contorno."""
import numpy as np
from PIL import Image
from .render import desenhar
from .nucleo import rot

def icone(quads, diag=True, tam=32, giro=None, lim=.46):
    cam = giro if giro is not None else (rot(0, 0, -45) if diag else rot(12, 0, 0) @ rot(0, -18, 0))
    k = 8
    im = desenhar(quads, (tam * k, tam * k), cam, ss=1, contorno=False, margem=1.6 / tam, luz=not diag)
    A = np.array(im).reshape(tam, k, tam, k, 4).transpose(0, 2, 1, 3, 4).reshape(tam, tam, k * k, 4)
    out = np.zeros((tam, tam, 4), np.uint8)
    for y in range(tam):
        for x in range(tam):
            c = A[y, x]; op = c[c[:, 3] > 127]
            if len(op) < k * k * lim: continue
            u, n = np.unique(op[:, :3], axis=0, return_counts=True)  # cor majoritária: nada de mistura
            peso = n * (1 + 0.25 * (np.ptp(u.astype(float), axis=1) / 255))
            out[y, x] = (*u[peso.argmax()], 255)
    a = out[..., 3] > 0
    viz = sum(np.roll(a, d, ax).astype(int) for d, ax in ((1, 0), (-1, 0), (1, 1), (-1, 1)))
    for y, x in zip(*np.where(a & (viz == 0))): out[y, x] = 0  # pixels órfãos
    a = out[..., 3] > 0
    # contorno seletivo: tom escuro da própria cor vizinha
    res = out.copy()
    for y in range(tam):
        for x in range(tam):
            if a[y, x]: continue
            v = [out[y + dy, x + dx, :3] for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)) if 0 <= y + dy < tam and 0 <= x + dx < tam and a[y + dy, x + dx]]
            if v:
                c = np.mean(v, 0) * .24 + np.array([10, 6, 16]); res[y, x] = (*c.astype(int), 255)
    return Image.fromarray(res, 'RGBA')
