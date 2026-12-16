"""Prévia 3D (ortográfica) de skin de jogador + acessório de cabeça no formato de modelo de item. Só para revisar arte, fora do jogo.

Uso: python scripts/previa_3d.py saida.png skin.png[:modelo.json:textura.png] ...
Cada personagem aparece em duas vistas: 3/4 de frente e 3/4 de costas.
"""
import json, math, sys
from PIL import Image, ImageDraw

def caixas_jogador(slim):
    a = 3 if slim else 4
    # (origem x,y,z em pixels de skin, tamanho w,h,d, uv base, uv camada externa, inflar)
    return [
        ((-4, 24, -4), (8, 8, 8), (0, 0), (32, 0)),
        ((-4, 12, -2), (8, 12, 4), (16, 16), (16, 32)),
        ((-4 - a, 12, -2), (a, 12, 4), (40, 16), (40, 32)),   # braço direito (lado -x)
        ((4, 12, -2), (a, 12, 4), (32, 48), (48, 48)),       # braço esquerdo
        ((-4, 0, -2), (4, 12, 4), (0, 16), (0, 32)),
        ((0, 0, -2), (4, 12, 4), (16, 48), (0, 48)),
    ]

def faces_caixa(o, s, uv, infl=0.0):
    """Gera (cantos 3D, retângulo uv, normal) das 6 faces. Frente do jogador = -z."""
    x0, y0, z0 = o[0] - infl, o[1] - infl, o[2] - infl
    x1, y1, z1 = o[0] + s[0] + infl, o[1] + s[1] + infl, o[2] + s[2] + infl
    w, h, d = s
    u, v = uv
    P = lambda x, y, z: (x, y, z)
    return [
        # frente (-z): u da esquerda da imagem = lado +x? Na skin, a frente é vista de frente:
        # a coluna esquerda da textura fica no lado direito do personagem (-x).
        ([P(x0, y1, z0), P(x1, y1, z0), P(x1, y0, z0), P(x0, y0, z0)], (u + d, v + d, w, h), (0, 0, -1)),
        ([P(x1, y1, z1), P(x0, y1, z1), P(x0, y0, z1), P(x1, y0, z1)], (u + 2 * d + w, v + d, w, h), (0, 0, 1)),
        ([P(x0, y1, z1), P(x0, y1, z0), P(x0, y0, z0), P(x0, y0, z1)], (u, v + d, d, h), (-1, 0, 0)),
        ([P(x1, y1, z0), P(x1, y1, z1), P(x1, y0, z1), P(x1, y0, z0)], (u + d + w, v + d, d, h), (1, 0, 0)),
        ([P(x0, y1, z1), P(x1, y1, z1), P(x1, y1, z0), P(x0, y1, z0)], (u + d, v, w, d), (0, 1, 0)),
        ([P(x0, y0, z0), P(x1, y0, z0), P(x1, y0, z1), P(x0, y0, z1)], (u + d + w, v, w, d), (0, -1, 0)),
    ]

def faces_modelo(modelo, tex, conv=None):
    """Elementos do modelo de item (0..16) -> espaço da cabeça (16 un. = 10 px, centrado na cabeça)."""
    k = 10 / 16
    conv = conv or (lambda x, y, z: (-(x - 8) * k, 28 + (y - 8) * k, (z - 8) * k))
    out = []
    tw, th = tex.size
    for e in modelo['elements']:
        (a, b, c), (d, e2, f) = e['from'], e['to']
        x0, y0, z0 = a, b, c; x1, y1, z1 = d, e2, f
        rot = e.get('rotation')
        def P(x, y, z, rot=rot):
            if rot:
                ox, oy, oz = rot['origin']; t = math.radians(rot['angle'])
                x, y, z = x - ox, y - oy, z - oz
                c_, s_ = math.cos(t), math.sin(t)
                if rot['axis'] == 'x': y, z = y * c_ - z * s_, y * s_ + z * c_
                elif rot['axis'] == 'y': z, x = z * c_ - x * s_, z * s_ + x * c_
                else: x, y = x * c_ - y * s_, x * s_ + y * c_
                x, y, z = x + ox, y + oy, z + oz
            return conv(x, y, z)
        mapa = {
            'north': ([P(x1, y1, z0), P(x0, y1, z0), P(x0, y0, z0), P(x1, y0, z0)], (0, 0, -1)),
            'south': ([P(x0, y1, z1), P(x1, y1, z1), P(x1, y0, z1), P(x0, y0, z1)], (0, 0, 1)),
            'west': ([P(x0, y1, z0), P(x0, y1, z1), P(x0, y0, z1), P(x0, y0, z0)], (1, 0, 0)),
            'east': ([P(x1, y1, z1), P(x1, y1, z0), P(x1, y0, z0), P(x1, y0, z1)], (-1, 0, 0)),
            'up': ([P(x0, y1, z0), P(x1, y1, z0), P(x1, y1, z1), P(x0, y1, z1)], (0, 1, 0)),
            'down': ([P(x0, y0, z1), P(x1, y0, z1), P(x1, y0, z0), P(x0, y0, z0)], (0, -1, 0)),
        }
        for nome, fc in e['faces'].items():
            u0, v0, u1, v1 = fc['uv']
            cantos, n = mapa[nome]
            # uv do modelo em 0..16 sobre a textura
            out.append((cantos, (u0 * tw / 16, v0 * th / 16, (u1 - u0) * tw / 16, (v1 - v0) * th / 16), n, tex))
    return out

def projetar(p, yaw, pitch, esc, cx, cy):
    x, y, z = p
    cy_, sy_ = math.cos(yaw), math.sin(yaw)
    x, z = x * cy_ - z * sy_, x * sy_ + z * cy_
    cp, sp = math.cos(pitch), math.sin(pitch)
    y, z = y * cp - z * sp, y * sp + z * cp
    return (cx + x * esc, cy - y * esc, z)

def desenhar(img, faces, yaw, pitch, esc, cx, cy):
    luz = (-0.4, 0.8, -0.5)
    lm = math.sqrt(sum(c * c for c in luz)); luz = tuple(c / lm for c in luz)
    quads = []
    for cantos, (u, v, w, h), n, tex in faces:
        A_, B_, D_ = cantos[0], cantos[1], cantos[3]
        u_ = [B_[k] - A_[k] for k in range(3)]; v_ = [D_[k] - A_[k] for k in range(3)]
        nc = (u_[1] * v_[2] - u_[2] * v_[1], u_[2] * v_[0] - u_[0] * v_[2], u_[0] * v_[1] - u_[1] * v_[0])
        m_ = math.sqrt(sum(c * c for c in nc)) or 1
        nc = tuple(c / m_ for c in nc)
        if sum(nc[k] * n[k] for k in range(3)) < 0: nc = tuple(-c for c in nc)
        n = nc
        nx, ny, nz = n
        cy_, sy_ = math.cos(yaw), math.sin(yaw)
        nx2, nz2 = nx * cy_ - nz * sy_, nx * sy_ + nz * cy_
        cp, sp = math.cos(pitch), math.sin(pitch)
        ny2, nz3 = ny * cp - nz2 * sp, ny * sp + nz2 * cp
        if nz3 > -1e-6:
            continue  # câmera olha para +z: só faces com normal para -z aparecem
        brilho = 0.55 + 0.45 * max(0.0, n[0] * luz[0] + n[1] * luz[1] + n[2] * luz[2])
        A, B, C, D = cantos
        cols = max(1, round(abs(w))); lins = max(1, round(abs(h)))
        for i in range(cols):
            for j in range(lins):
                px = int(u + (i + 0.5) * w / cols) if w >= 0 else int(u + w + (cols - i - 0.5) * (-w) / cols)
                py = int(v + (j + 0.5) * h / lins) if h >= 0 else int(v + h + (lins - j - 0.5) * (-h) / lins)
                if not (0 <= px < tex.size[0] and 0 <= py < tex.size[1]):
                    continue
                r, g, b, a = tex.getpixel((px, py))
                if a < 10:
                    continue
                def lerp(s, t):
                    top = [A[k] + (B[k] - A[k]) * s for k in range(3)]
                    bot = [D[k] + (C[k] - D[k]) * s for k in range(3)]
                    return tuple(top[k] + (bot[k] - top[k]) * t for k in range(3))
                q = [lerp(i / cols, j / lins), lerp((i + 1) / cols, j / lins), lerp((i + 1) / cols, (j + 1) / lins), lerp(i / cols, (j + 1) / lins)]
                pq = [projetar(p, yaw, pitch, esc, cx, cy) for p in q]
                prof = sum(p[2] for p in pq) / 4
                cor = (int(r * brilho), int(g * brilho), int(b * brilho))
                quads.append((prof, [(p[0], p[1]) for p in pq], cor))
    quads.sort(key=lambda q: -q[0])
    d = ImageDraw.Draw(img)
    for _, pts, cor in quads:
        d.polygon(pts, fill=cor, outline=cor)

def personagem(skin_path, modelo=None, tex=None):
    sk = Image.open(skin_path).convert('RGBA')
    slim = '_f_' in skin_path
    faces = []
    for o, s, uv, uv2 in caixas_jogador(slim):
        faces += [(c, r, n, sk) for c, r, n in faces_caixa(o, s, uv)]
        faces += [(c, r, n, sk) for c, r, n in faces_caixa(o, s, uv2, 0.5 if s[0] == 8 and s[1] == 8 else 0.25)]
    if modelo:
        t = Image.open(tex).convert('RGBA')
        faces += faces_modelo(json.load(open(modelo)), t.crop((0, 0, t.width, t.width)))  # textura animada: primeiro quadro
    return faces

if __name__ == '__main__':
    saida, itens = sys.argv[1], sys.argv[2:]
    import os
    zoom = os.environ.get('ZOOM')
    esc, larg, alt, base = (16, 300, 400, 610) if zoom else (7, 150, 300, 265)
    img = Image.new('RGB', (larg * 2 * len(itens), alt), (58, 66, 76))
    for i, it in enumerate(itens):
        partes = it.split(':')
        f = personagem(*partes) if len(partes) == 3 else personagem(partes[0])
        desenhar(img, f, math.radians(-35), math.radians(-15), esc, larg * 2 * i + larg // 2 + 5, base)
        desenhar(img, f, math.radians(30) + math.pi, math.radians(-15), esc, larg * 2 * i + larg + larg // 2 - 5, base)
    img.save(saida)
