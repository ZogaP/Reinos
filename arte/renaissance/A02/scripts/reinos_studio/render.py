"""Rasterizador em NumPy. Lê os arquivos exportados (JSON do Minecraft + PNG), não o modelo em memória."""
import json, math
import numpy as np
from PIL import Image, ImageFilter
from .nucleo import BASE, rot

def quads_mc(j, tex, M=None):
    """Lista de quads (O,U,V,N,tex,uv,brilho) em unidades; M é uma afim 4x4 opcional."""
    T = tex.shape[0]; out = []
    for e in j['elements']:
        a, b = np.array(e['from'], float), np.array(e['to'], float)
        c, h = (a + b) / 2, (b - a) / 2
        R, org = np.eye(3), c
        if 'rotation' in e:
            r = e['rotation']; org = np.array(r['origin'], float)
            R = rot(*[r['angle'] if x == r['axis'] else 0 for x in 'xyz']) if 'axis' in r else rot(r.get('x', 0), r.get('y', 0), r.get('z', 0))
        for f, d in e['faces'].items():
            o, u, v, n = (np.array(k, float) for k in BASE[f])
            O = org + R @ (c + o * h - org); U = R @ (u * 2 * h); V = R @ (v * 2 * h); N = R @ n
            if M is not None:
                L = M[:3, :3]
                O = L @ O + M[:3, 3]; U = L @ U; V = L @ V; N = np.cross(V, U)
                N = N / (np.linalg.norm(N) or 1)
            uv = [k * T / 16 for k in d['uv']]
            out.append((O, U, V, N, tex, uv, e.get('light_emission', 0)))
    return out

def carregar(jp, tp, M=None):
    return quads_mc(json.load(open(jp, encoding='utf8')), np.array(Image.open(tp).convert('RGBA')), M)

def camera(yaw=30, pitch=18, roll=0):
    return rot(pitch, 0, 0) @ rot(0, yaw, 0) @ np.eye(3) if not roll else rot(0, 0, roll) @ rot(pitch, 0, 0) @ rot(0, yaw, 0)

L1 = np.array([-0.35, 0.80, 0.55]); L1 /= np.linalg.norm(L1)
L2 = np.array([0.45, 0.15, 0.85]); L2 /= np.linalg.norm(L2)

def desenhar(quads, tam=(640, 640), cam=None, foco=None, escala=None, persp=0.0, ss=3, contorno=True, fundo=None, margem=0.08, sombra=False, luz=True):
    """cam: rotação 3x3 mundo->câmera (câmera olha para -Z). persp: 0 = ortográfica; ~0.012 = perspectiva suave."""
    cam = camera() if cam is None else cam
    W, H = tam[0] * ss, tam[1] * ss
    pts = np.array([cam @ p for (O, U, V, *_ ) in quads for p in (O, O + U, O + V, O + U + V)])
    lo, hi = pts.min(0), pts.max(0)
    c = (lo + hi) / 2 if foco is None else cam @ np.array(foco, float)
    if escala is None:
        ext = max((hi[0] - lo[0]) / W, (hi[1] - lo[1]) / H)
        escala = (1 - 2 * margem) / ext
    else:
        escala *= ss
    cor = np.zeros((H, W, 3), np.float32); alfa = np.zeros((H, W), bool); Z = np.full((H, W), -1e9, np.float32); ID = np.zeros((H, W), np.int32)
    for qi, (O, U, V, N, tex, uv, bri) in enumerate(quads):
        n = cam @ N
        o, u, v = cam @ O - c, cam @ U, cam @ V
        if persp == 0 and n[2] <= 1e-4: continue
        if persp and n @ (o + (u + v) / 2 - np.array([0, 0, 1 / persp])) >= 0: continue
        # homografia (s,t,1) -> (x·w, y·w, w)
        def col(p, h): return np.array([p[0] * escala + (W / 2) * (h - persp * p[2]), -p[1] * escala + (H / 2) * (h - persp * p[2]), h - persp * p[2]])
        M = np.stack([col(u, 0), col(v, 0), col(o, 1)], 1)
        if abs(np.linalg.det(M)) < 1e-9: continue
        cs = [M @ np.array([s, t, 1]) for s, t in ((0, 0), (1, 0), (0, 1), (1, 1))]
        xs, ys = [k[0] / k[2] for k in cs], [k[1] / k[2] for k in cs]
        x0, x1 = max(0, int(min(xs))), min(W, int(max(xs)) + 2); y0, y1 = max(0, int(min(ys))), min(H, int(max(ys)) + 2)
        if x0 >= x1 or y0 >= y1: continue
        I = np.linalg.inv(M)
        X, Y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
        q = I[2, 0] * X + I[2, 1] * Y + I[2, 2]
        s = (I[0, 0] * X + I[0, 1] * Y + I[0, 2]) / q; t = (I[1, 0] * X + I[1, 1] * Y + I[1, 2]) / q
        ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        if not ok.any(): continue
        z = o[2] + s * u[2] + t * v[2]
        tx = np.clip((uv[0] + s * (uv[2] - uv[0])), 0, tex.shape[1] - 1e-3).astype(int); ty = np.clip((uv[1] + t * (uv[3] - uv[1])), 0, tex.shape[0] - 1e-3).astype(int)
        ok2 = np.where(ok, True, False); tx = np.where(ok, tx, 0); ty = np.where(ok, ty, 0)
        c4 = tex[ty, tx]
        ok2 &= (c4[..., 3] > 25) & (z > Z[y0:y1, x0:x1] + 1e-4)
        lum = 1.0 if (bri or not luz) else min(1.1, 0.54 + 0.36 * max(0, n @ L1) + 0.24 * max(0, n @ L2))
        cor[y0:y1, x0:x1][ok2] = c4[ok2][:, :3] * lum
        Z[y0:y1, x0:x1][ok2] = z[ok2]; alfa[y0:y1, x0:x1][ok2] = True; ID[y0:y1, x0:x1][ok2] = qi + 1
    if contorno:
        # oclusão suave e vincos por descontinuidade de profundidade
        zf = np.where(alfa, Z, Z[alfa].min() if alfa.any() else 0)
        r = max(1, int(ss * 3))
        bl = _media(zf, r * 2)
        ao = np.clip((bl - zf) * 0.07, 0, 0.26)
        cor *= (1 - ao)[..., None]
        k = max(1, ss // 2 + 1)
        mx = np.max([np.roll(zf, d, a) for d, a in ((k, 0), (-k, 0), (k, 1), (-k, 1))], 0)
        cor *= np.where((mx - zf > 1.2) & alfa, 0.55, 1)[..., None]
    rgba = np.dstack([np.clip(cor, 0, 255).astype(np.uint8), (alfa * 255).astype(np.uint8)])
    im = Image.fromarray(rgba, 'RGBA')
    if contorno:
        e = max(1, int(round(max(tam) / 640 * 2.2 * ss)))
        a = im.getchannel('A'); g = a
        for _ in range(e): g = g.filter(ImageFilter.MaxFilter(3))
        b = Image.new('RGBA', im.size, (22, 16, 30, 255)); b.putalpha(g); b.alpha_composite(im); im = b
    # pré-multiplica antes de reduzir
    A = np.array(im).astype(np.float32); A[..., :3] *= A[..., 3:] / 255
    A = A.reshape(tam[1], ss, tam[0], ss, 4).mean((1, 3)); a = np.maximum(A[..., 3:], 1e-3) / 255
    A[..., :3] = np.clip(A[..., :3] / a, 0, 255)
    im = Image.fromarray(A.astype(np.uint8), 'RGBA')
    if fundo is not None:
        bg = fundo.copy() if isinstance(fundo, Image.Image) else gradiente(tam, *fundo)
        if sombra:
            s = Image.new('RGBA', tam, (0, 0, 0, 0)); s.putalpha(im.getchannel('A').filter(ImageFilter.GaussianBlur(max(tam) / 70)).point(lambda v: int(v * .55)))
            bg.alpha_composite(s, (int(tam[0] * .012), int(tam[1] * .02)))
        bg.alpha_composite(im); im = bg
    return im

def _media(a, r):
    for ax in (0, 1):
        p = np.pad(a, [(r + 1, r) if i == ax else (0, 0) for i in (0, 1)], mode='edge').astype(np.float64)
        c = np.cumsum(p, ax); n = a.shape[ax]
        a = (np.take(c, np.arange(2 * r + 1, 2 * r + 1 + n), ax) - np.take(c, np.arange(n), ax)) / (2 * r + 1)
    return a

def gradiente(tam, a, b):
    a, b = (np.array(tuple(bytes.fromhex(c)), float) for c in (a, b))
    t = np.linspace(0, 1, tam[1])[:, None, None]
    g = np.repeat(a * (1 - t) + b * t, tam[0], 1)
    return Image.fromarray(np.dstack([g, np.full(g.shape[:2], 255.)]).astype(np.uint8), 'RGBA')
