# -*- coding: utf-8 -*-
"""Blocos novos (texturas 16x16 no estilo do Minecraft). Vão em estados de note_block com instrument=custom_head."""
import random
from PIL import Image
from rig import hexrgb, tom

def _img(): return Image.new('RGBA', (16, 16), (0, 0, 0, 255))
def _p(img, x, y, c): img.putpixel((x % 16, y % 16), tuple(c) + (255,))

def marmore(r):
    im = _img(); b = hexrgb('#e6e3dc')
    for y in range(16):
        for x in range(16): _p(im, x, y, tom(b, r.uniform(-0.03, 0.025)))
    for k in range(3):  # veios prateados
        y = r.randrange(16); x = 0
        while x < 16:
            _p(im, x, y, tom(hexrgb('#a9b3bd'), r.uniform(-0.04, 0.04)))
            if r.random() < 0.4: _p(im, x, y + 1, hexrgb('#c9d0d6'))
            x += 1; y += r.choice((-1, 0, 0, 1))
    for _ in range(4): _p(im, r.randrange(16), r.randrange(16), hexrgb('#ffffff'))
    return im

RUNA = ["..##..", ".#..#.", "######", ".#..#.", ".#..#.", "##..##"]
def pedra_runica(r):
    im = _img(); b = hexrgb('#3d3f47')
    for y in range(16):
        for x in range(16):
            c = tom(b, r.uniform(-0.05, 0.04))
            if y in (0, 15) or x in (0, 15): c = tom(b, -0.08)
            _p(im, x, y, c)
    for dy, linha in enumerate(RUNA):
        for dx, ch in enumerate(linha):
            if ch == '#':
                _p(im, 5 + dx, 5 + dy, hexrgb('#7fe9ff') if (dx + dy) % 3 else hexrgb('#c8f8ff'))
                _p(im, 5 + dx, 6 + dy, tom(b, -0.15)) if dy == len(RUNA) - 1 else None
    return im

def coral_luminoso(r):
    im = _img()
    pal = [hexrgb(c) for c in ('#ff6fb5', '#ff8fc6', '#e2559c', '#ffd1ea')]
    for y in range(16):
        for x in range(16): _p(im, x, y, pal[int(r.random() ** 1.6 * 3)])
    for _ in range(10):
        x, y = r.randrange(16), r.randrange(16); _p(im, x, y, hexrgb('#7ff6e8')); _p(im, x + 1, y, hexrgb('#c6fff6'))
    return im

def basalto_draconico(r):
    im = _img(); b = hexrgb('#2b2729')
    for y in range(16):
        for x in range(16):
            c = tom(b, r.uniform(-0.04, 0.05))
            if x % 4 == 0: c = tom(b, -0.06)
            _p(im, x, y, c)
    for _ in range(2):  # rachaduras de magma
        x, y = r.randrange(16), 0
        while y < 16:
            _p(im, x, y, hexrgb('#ff7a1a'));
            if r.random() < 0.5: _p(im, x + 1, y, hexrgb('#ffcf4a'))
            y += 1; x += r.choice((-1, 0, 1))
    return im

def pedra_cripta(r):
    im = _img(); b = hexrgb('#4b4753')
    for y in range(16):
        for x in range(16):
            fila = y // 4; desl = 4 if fila % 2 else 0
            junta = y % 4 == 3 or (x + desl) % 8 == 7
            c = tom(b, -0.13) if junta else tom(b, r.uniform(-0.04, 0.05))
            _p(im, x, y, c)
    for _ in range(3):  # rachaduras
        x, y = r.randrange(16), r.randrange(16)
        for k in range(3): _p(im, x + k, y + (k % 2), tom(b, -0.2))
    for x in range(16):  # musgo roxo no topo
        for y in range(r.randrange(0, 3)): _p(im, x, y, hexrgb('#6b3f8f') if r.random() < 0.7 else hexrgb('#8d5ab8'))
    return im

def cogumelo_chapeu(r):
    im = _img(); b = hexrgb('#2f62c4')
    for y in range(16):
        for x in range(16): _p(im, x, y, tom(b, r.uniform(-0.05, 0.04)))
    for (x, y) in ((2, 2), (9, 3), (5, 8), (12, 10), (2, 12), (10, 14)):
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)): _p(im, x + dx, y + dy, hexrgb('#9fe8ff'))
        _p(im, x, y, hexrgb('#e8fbff'))
    return im

def cogumelo_caule(r):
    im = _img(); b = hexrgb('#d7d0be')
    for y in range(16):
        for x in range(16):
            c = tom(b, r.uniform(-0.03, 0.03))
            if x % 3 == 1: c = tom(b, -0.06)
            _p(im, x, y, c)
    return im

def cristal_bruto(r):
    im = _img(); b = hexrgb('#4fc6f2')
    for y in range(16):
        for x in range(16):
            c = tom(b, -0.08) if (x + y) % 6 < 3 else b
            if (x - y) % 8 == 0: c = tom(b, 0.18)
            if (x + y) % 6 == 0: c = tom(b, 0.1)
            _p(im, x, y, tom(c, r.uniform(-0.03, 0.03)))
    return im

# id: (nome, nota, pintor, luz, receita(forma, legenda), quantidade)
BLOCOS = {
    "marmore_elfico": ("Mármore Élfico", 0, marmore, False, (["CCC", "CNC", "CCC"], {"C": "CALCITE", "N": "IRON_NUGGET"}), 8),
    "pedra_runica": ("Pedra Rúnica Anã", 1, pedra_runica, False, (["DDD", "DED", "DDD"], {"D": "DEEPSLATE_BRICKS", "E": "estilhaco_arcano"}), 8),
    "coral_luminoso": ("Coral Luminoso", 2, coral_luminoso, True, (["CCC", "CGC", "CCC"], {"C": "BRAIN_CORAL_BLOCK", "G": "GLOWSTONE_DUST"}), 8),
    "basalto_draconico": ("Basalto Dracônico", 3, basalto_draconico, False, (["BBB", "BMB", "BBB"], {"B": "POLISHED_BASALT", "M": "MAGMA_CREAM"}), 8),
    "pedra_cripta": ("Pedra de Cripta", 4, pedra_cripta, False, (["SSS", "SAS", "SSS"], {"S": "STONE_BRICKS", "A": "SOUL_SAND"}), 8),
    "cogumelo_chapeu": ("Chapéu de Cogumelo Azul", 5, cogumelo_chapeu, True, (["MMM", "MLM", "MMM"], {"M": "BROWN_MUSHROOM_BLOCK", "L": "LAPIS_LAZULI"}), 8),
    "cogumelo_caule": ("Caule de Cogumelo Gigante", 6, cogumelo_caule, False, (["MMM", "MBM", "MMM"], {"M": "MUSHROOM_STEM", "B": "BONE_MEAL"}), 8),
    "cristal_bruto": ("Cristal Bruto", 7, cristal_bruto, True, (["AAA", "ADA", "AAA"], {"A": "AMETHYST_BLOCK", "D": "LIGHT_BLUE_DYE"}), 8),
}
INSTRUMENTOS = ['harp', 'basedrum', 'snare', 'hat', 'bass', 'flute', 'bell', 'guitar', 'chime', 'xylophone', 'iron_xylophone', 'cow_bell',
                'didgeridoo', 'bit', 'banjo', 'pling', 'trumpet', 'trumpet_exposed', 'trumpet_oxidized', 'trumpet_weathered', 'zombie',
                'skeleton', 'creeper', 'dragon', 'wither_skeleton', 'piglin', 'custom_head']

def blockstate_note_block(ns):
    por_nota = {v[1]: k for k, v in BLOCOS.items()}
    var = {}
    for ins in INSTRUMENTOS:
        for n in range(25):
            if ins == 'custom_head' and n in por_nota: var[f"instrument={ins},note={n}"] = {"model": f"{ns}:block/{por_nota[n]}"}
            else: var[f"instrument={ins},note={n}"] = {"model": "minecraft:block/note_block"}
    return {"variants": var}

def modelo_bloco(ns, ident, luz):
    if not luz: return {"parent": "minecraft:block/cube_all", "textures": {"all": f"{ns}:block/{ident}"}}
    faces = {f: {"texture": "#all", "cullface": f} for f in ("north", "south", "east", "west", "up", "down")}
    return {"parent": "minecraft:block/block", "textures": {"all": f"{ns}:block/{ident}", "particle": f"{ns}:block/{ident}"},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 15, "faces": faces}]}
