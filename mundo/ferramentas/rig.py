# -*- coding: utf-8 -*-
"""
Modelos com ossos (partes que se mexem), no padrão dos mobs do Minecraft:
- cada osso vira um modelo de item próprio, com o pivô no centro (8,8,8), e o plugin anima cada um;
- textura de 1 texel por pixel de modelo, pintada face a face com padrão do material,
  sombreamento suave e detalhes (olhos, focinho, manchas) pintados na face.

Coordenadas: pixels (1/16 de bloco), x e z centrados em 0, pés em y=0, frente para +z.
"""
import colorsys, math, random
from PIL import Image

# ---------------------------------------------------------------- DSL
def cubo(de, ate, mat, decal=None, inflar=0.0, brilho=False, espelhar=False):
    """decal: {'south': [('olhos', ...)], ...}  (faces: north south east west up down)"""
    return dict(de=list(de), ate=list(ate), mat=mat, decal=decal or {}, inflar=inflar, brilho=brilho)

def osso(nome, pivo, cubos, pai=None, papel=None, rot=(0, 0, 0)):
    """papel: perna_fe perna_fd perna_te perna_td braco_e braco_d asa_e asa_d cabeca cauda corpo
       mandibula tampa nadadeira_e nadadeira_d antena flutua (ver Animador.java)"""
    return dict(nome=nome, pivo=list(pivo), cubos=cubos, pai=pai, papel=papel, rot=list(rot))

def espelho_x(cubos):
    return [dict(c, de=[-c['ate'][0], c['de'][1], c['de'][2]], ate=[-c['de'][0], c['ate'][1], c['ate'][2]]) for c in cubos]

# ---------------------------------------------------------------- paleta e padrões
def hexrgb(h):
    h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def tom(rgb, dl=0.0, ds=0.0, dh=0.0):
    r, g, b = [x / 255 for x in rgb]
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    l = max(0, min(1, l + dl)); s = max(0, min(1, s + ds)); h = (h + dh) % 1
    return tuple(int(round(x * 255)) for x in colorsys.hls_to_rgb(h, l, s))

# material = (cor base, padrão, [cor secundária])
MATERIAIS = {
    'pelo_marrom': ('#7a4e2d', 'pelo'), 'pelo_claro': ('#c9a77c', 'pelo'), 'pelo_cinza': ('#6d6f75', 'pelo'),
    'pelo_branco': ('#e9e6df', 'pelo'), 'pelo_laranja': ('#d0702a', 'pelo'), 'pelo_tigre': ('#e0a33a', 'listras', '#2b2016'),
    'pelo_raposa_espiritual': ('#bfe7f5', 'pelo'),
    'penas_douradas': ('#c9903a', 'penas'), 'penas_brancas': ('#ecebe6', 'penas'), 'penas_fogo': ('#e8571f', 'penas', '#ffd34a'),
    'penas_neve': ('#e9eef2', 'penas_pintadas', '#5f6870'),
    'escamas_verdes': ('#4d7d3a', 'escamas'), 'escamas_lava': ('#3a2724', 'escamas', '#ff7a1a'), 'escamas_areia': ('#c9a35a', 'escamas'),
    'pele_sapo': ('#6b8a3a', 'manchas', '#47602a'), 'barriga_sapo': ('#d9cf8f', 'liso'),
    'pedra': ('#7d7f83', 'pedra'), 'pedra_escura': ('#4d4f55', 'pedra'), 'bronze': ('#b0783e', 'metal'), 'bronze_verde': ('#5f9c84', 'metal'),
    'ferro': ('#b9bcc2', 'metal'), 'ferro_negro': ('#3b3d44', 'metal'), 'ouro': ('#e2b53b', 'metal'),
    'casca': ('#5a3f28', 'casca'), 'madeira': ('#a27445', 'madeira'), 'madeira_escura': ('#5c3d22', 'madeira'),
    'tecido_roxo': ('#4b2d6b', 'tecido'), 'tecido_vermelho': ('#8f2a2a', 'tecido'), 'tecido_escuro': ('#2a2630', 'tecido'),
    'couro': ('#6b4428', 'tecido'),
    'ametista': ('#8d5ac4', 'cristal'), 'cristal_azul': ('#4fc6f2', 'cristal'), 'cristal_rosa': ('#f272c9', 'cristal'), 'cristal_verde': ('#5ee88a', 'cristal'),
    'casco_escaravelho': ('#2a6b6b', 'casco', '#7fe0c8'),
    'chifre': ('#d9ceb0', 'osso'), 'osso': ('#e4dcc4', 'osso'), 'bico': ('#e0a42e', 'liso'), 'unha': ('#3a3530', 'liso'),
    'fogo': ('#ff9a1f', 'fogo'), 'espectral': ('#9fe3e8', 'espectro'), 'fumaca': ('#3c3a48', 'espectro'),
    'terra': ('#6a4a2c', 'pedra'), 'areia': ('#d8c08a', 'pedra'),
    'folha': ('#4d8f2e', 'folhas'), 'folha_escura': ('#2f6b22', 'folhas'), 'caule': ('#6b9a3a', 'liso'),
    'tomate': ('#d9332b', 'fruta'), 'milho': ('#f0c43c', 'graos'), 'palha': ('#c9b26a', 'pelo'), 'uva': ('#5a2a7a', 'graos'),
    'olho_preto': ('#141414', 'liso'),
}

def _pal(cor):
    b = hexrgb(cor)
    return dict(b=b, e1=tom(b, -0.07), e2=tom(b, -0.15), e3=tom(b, -0.25), c1=tom(b, 0.06), c2=tom(b, 0.13))

def pintar_face(img, x0, y0, w, h, mat, face, rnd, brilho=False):
    """Pinta uma face w×h a partir de (x0,y0) com o padrão do material."""
    spec = MATERIAIS[mat]
    p = _pal(spec[0]); pad = spec[1]; seg = hexrgb(spec[2]) if len(spec) > 2 else None
    luz = {'up': 0.05, 'down': -0.12, 'north': 0, 'south': 0, 'east': -0.03, 'west': -0.03}[face]
    def put(x, y, c, dl=0.0):
        if 0 <= x < w and 0 <= y < h:
            img.putpixel((x0 + x, y0 + y), tom(c, dl + luz) + (255,))
    for y in range(h):
        for x in range(w):
            r = rnd.random(); c = p['b']
            if pad == 'pelo':
                c = p['e1'] if r < 0.28 else p['c1'] if r < 0.45 else p['b']
                if (x + (y // 2)) % 3 == 0 and r < 0.6: c = p['e1']
                if face not in ('up', 'down') and y >= h - 1 and h > 2: c = p['e2']
            elif pad == 'listras':
                c = p['b'] if r > 0.2 else p['c1']
                if face in ('up', 'down'):
                    if x % 4 == 1: c = seg
                elif x % 4 == 1 and (y + x // 4) % 5 != 4: c = seg
            elif pad == 'penas':
                fila = y // 2; desl = 1 if fila % 2 else 0
                c = p['b'] if (x + desl) % 3 else p['e1']
                if y % 2 == 1: c = p['e2'] if (x + desl) % 3 == 0 else p['e1']
                if seg and y < h // 3: c = seg if (x + desl) % 2 else tom(seg, -0.1)
                if r < 0.1: c = p['c1']
            elif pad == 'penas_pintadas':
                fila = y // 2; desl = 1 if fila % 2 else 0
                c = p['b'] if (x + desl) % 3 else p['e1']
                if seg and (x * 5 + y * 7) % 13 == 0: c = seg
            elif pad == 'escamas':
                c = p['b'] if (x + (y % 2)) % 2 else p['e1']
                if (x + y) % 4 == 0: c = p['c1']
                if seg and (x * 3 + y * 5) % 11 == 0: c = seg
            elif pad == 'manchas':
                c = p['b'] if r > 0.25 else p['c1']
                if seg and ((x * 7 + y * 13) % 17 < 3): c = seg
            elif pad == 'pedra':
                c = [p['b'], p['b'], p['e1'], p['c1'], p['e2']][int(r * 5)]
                if (x * 5 + y * 3) % 13 == 0: c = p['e3']
            elif pad == 'metal':
                c = p['c1'] if y == 0 else p['e2'] if y == h - 1 else p['b']
                if x == 0 or x == w - 1: c = p['e1']
                if r < 0.06: c = p['c2']
                if (x == 1 or x == w - 2) and (y == 1 or y == h - 2) and w > 4 and h > 4: c = p['e3']
            elif pad == 'casca':
                c = p['e1'] if x % 3 == 0 else p['b']
                if r < 0.2: c = p['e2']
                if r > 0.9: c = p['c1']
            elif pad == 'madeira':
                c = p['b'] if (x + int(r * 1.3)) % 4 else p['e1']
                if y % 6 == 5 and face not in ('up', 'down'): c = p['e2']
            elif pad == 'tecido':
                c = p['b'] if (x + y) % 2 else p['e1']
                if r < 0.08: c = p['c1']
            elif pad == 'cristal':
                c = p['b']
                if (x + y) % 5 == 0: c = p['c2']
                elif (x - y) % 4 == 0: c = p['c1']
                if x == 0 or y == 0: c = p['c2']
                if x == w - 1 or y == h - 1: c = p['e2']
            elif pad == 'casco':
                c = p['b'] if r > 0.15 else p['e1']
                if seg and (y == 1 or (x + y) % 6 == 0): c = seg
                if x == w // 2: c = p['e3']
            elif pad == 'osso':
                c = p['b'] if r > 0.2 else p['e1']
                if r < 0.05: c = p['e2']
            elif pad == 'fogo':
                t = y / max(1, h - 1)
                c = tom(hexrgb('#ffe066'), -0.05 * r) if t < 0.3 else hexrgb('#ff9a1f') if t < 0.7 else hexrgb('#d9431a')
                if r < 0.15: c = hexrgb('#fff4b0')
            elif pad == 'espectro':
                c = p['b'] if r > 0.3 else p['c1']
                if y >= h - 2: c = p['e1']
            elif pad == 'folhas':
                c = p['b'] if r > 0.35 else p['e1'] if r > 0.15 else p['c1']
            elif pad == 'fruta':
                c = p['b'] if r > 0.15 else p['e1']
                if x == 1 and y == 1: c = p['c2']
            elif pad == 'graos':
                c = p['c1'] if (x + y) % 2 == 0 else p['b']
                if (x + y) % 2 and y % 2: c = p['e1']
            else:  # liso
                c = p['b'] if r > 0.15 else p['e1']
            put(x, y, c)
    # leve oclusão nas bordas das faces laterais
    if face not in ('up', 'down') and pad not in ('cristal', 'fogo', 'espectro'):
        for x in range(w):
            if h > 3:
                px = img.getpixel((x0 + x, y0 + h - 1)); img.putpixel((x0 + x, y0 + h - 1), tom(px[:3], -0.05) + (255,))

# detalhes pintados: (tipo, x, y, ...) em coordenadas da face (x da esquerda, y de cima)
def decalques(img, x0, y0, w, h, lista):
    def px(x, y, cor):
        if 0 <= x < w and 0 <= y < h: img.putpixel((x0 + x, y0 + y), hexrgb(cor) + (255,))
    for d in lista:
        t = d[0]
        if t == 'olhos':      # ('olhos', y, separação, cor_íris)
            y, sep, cor = d[1], d[2], d[3] if len(d) > 3 else '#141414'
            cx = w // 2
            for xx in (cx - 1 - sep // 2, cx + sep // 2 + (w % 2 == 0 and 0 or 0)):
                px(xx, y, cor); px(xx + (1 if xx < cx else -1) * 0, y, cor)
            px(cx - 1 - sep // 2 - 1, y, '#f4f4f4'); px(cx + sep // 2 + 1, y, '#f4f4f4')
        elif t == 'olhos_brilho':  # ('olhos_brilho', y, separação, cor)
            y, sep, cor = d[1], d[2], d[3]
            cx = w // 2
            for xx in (cx - 1 - sep // 2, cx + sep // 2):
                px(xx, y, cor)
        elif t == 'olho_lado':  # ('olho_lado', x, y)  um olho em face lateral
            px(d[1], d[2], '#141414'); px(d[1] + 1, d[2], '#f4f4f4')
        elif t == 'focinho':   # ('focinho', y, cor)
            y, cor = d[1], d[2]; cx = w // 2
            px(cx - 1, y, cor); px(cx, y, cor)
        elif t == 'boca':      # ('boca', y, largura, cor)
            y, lg, cor = d[1], d[2], d[3]; cx = w // 2
            for xx in range(cx - lg // 2, cx - lg // 2 + lg): px(xx, y, cor)
        elif t == 'dentes':
            y, lg = d[1], d[2]; cx = w // 2
            for i, xx in enumerate(range(cx - lg // 2, cx - lg // 2 + lg)): px(xx, y, '#f2efe6' if i % 2 == 0 else '#3a1414')
        elif t == 'retangulo':  # ('retangulo', x, y, w, h, cor)
            for yy in range(d[2], d[2] + d[4]):
                for xx in range(d[1], d[1] + d[3]): px(xx, yy, d[5])
        elif t == 'faixa':     # ('faixa', y, cor)  linha inteira
            for xx in range(w): px(xx, d[1], d[2])
        elif t == 'runas':     # ('runas', cor)
            r = random.Random(w * 31 + h)
            for _ in range(max(1, w * h // 18)):
                xx, yy = r.randrange(1, max(2, w - 1)), r.randrange(1, max(2, h - 1))
                px(xx, yy, d[1]); px(xx, yy + 1, d[1])

# ---------------------------------------------------------------- empacotar e gerar
FACES = ('north', 'south', 'east', 'west', 'up', 'down')

def _dims(c, face):
    w = c['ate'][0] - c['de'][0]; h = c['ate'][1] - c['de'][1]; d = c['ate'][2] - c['de'][2]
    return {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}[face]

def construir(nome, ossos, semente=1):
    """Devolve (imagem, {osso: modelo_json}, meta) — meta descreve os ossos para o plugin."""
    rnd = random.Random(semente)
    # tamanho da textura: soma das áreas -> quadrado potência de 2
    retas = []
    for oi, o in enumerate(ossos):
        for ci, c in enumerate(o['cubos']):
            for f in FACES:
                w, h = _dims(c, f)
                wi, hi = max(1, int(math.ceil(w))), max(1, int(math.ceil(h)))
                retas.append((hi, wi, oi, ci, f))
    retas.sort(key=lambda r: (-r[0], -r[1]))
    lado = 16
    while True:
        pos = {}; x = y = alt = 0; ok = True
        for (hi, wi, oi, ci, f) in retas:
            if wi > lado: ok = False; break
            if x + wi > lado: x = 0; y += alt; alt = 0
            if y + hi > lado: ok = False; break
            pos[(oi, ci, f)] = (x, y, wi, hi); x += wi; alt = max(alt, hi)
        if ok: break
        lado *= 2
    img = Image.new('RGBA', (lado, lado), (0, 0, 0, 0))
    for (oi, ci, f), (x, y, wi, hi) in pos.items():
        c = ossos[oi]['cubos'][ci]
        pintar_face(img, x, y, wi, hi, c['mat'], f, rnd, c['brilho'])
        if f in c['decal']: decalques(img, x, y, wi, hi, c['decal'][f])
    # modelos: cada osso com o pivô em (8,8,8); se não couber em -16..32, encolhe (e o plugin amplia)
    modelos, meta = {}, []
    for oi, o in enumerate(ossos):
        pv = o['pivo']
        ext = 0
        for c in o['cubos']:
            for k in range(3):
                ext = max(ext, abs(c['de'][k] - c['inflar'] - pv[k]), abs(c['ate'][k] + c['inflar'] - pv[k]))
        fator = 1.0 if ext <= 23.5 else 23.5 / ext
        els = []
        for ci, c in enumerate(o['cubos']):
            de = [8 + (c['de'][k] - c['inflar'] - pv[k]) * fator for k in range(3)]
            at = [8 + (c['ate'][k] + c['inflar'] - pv[k]) * fator for k in range(3)]
            faces = {}
            for f in FACES:
                x, y, wi, hi = pos[(oi, ci, f)]
                u0, v0, u1, v1 = [round(t * 16 / lado, 4) for t in (x, y, x + wi, y + hi)]
                faces[f] = {'uv': [u0, v0, u1, v1], 'texture': '#0'}
            e = {'from': [round(v, 3) for v in de], 'to': [round(v, 3) for v in at], 'faces': faces}
            if c['brilho']: e['light_emission'] = 15
            els.append(e)
        modelos[o['nome']] = {'textures': {'0': f'reinos_mundo:rig/{nome}', 'particle': f'reinos_mundo:rig/{nome}'},
                              'elements': els, 'display': {'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}}
        meta.append(dict(nome=o['nome'], pivo=pv, pai=o['pai'], papel=o['papel'], rot=o['rot'], fator=round(1 / fator, 4)))
    return img, modelos, meta
