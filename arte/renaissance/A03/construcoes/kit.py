"""Kit de construção REINOS: planta em blocos, exportação .nbt/.litematic e verificação.

Frente do lote para o sul (+Z). y=0 é a camada do chão; valores negativos ficam abaixo dele.
"""
import gzip, io, math, struct, zlib
from collections import Counter, deque

DIR = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
OPOSTO = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}
HORARIO = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
ANTI = {v: k for k, v in HORARIO.items()}

def sep(s):
    n, _, r = s.partition('['); return n, dict(p.split('=') for p in r.rstrip(']').split(',')) if r else {}
def jun(n, p): return n + ('[' + ','.join(f'{k}={p[k]}' for k in sorted(p)) + ']' if p else '')
def acaso(x, y, z, n): return zlib.crc32(struct.pack('<iii', x, y, z)) % n

PEDRA = ['stone_bricks'] * 9 + ['cracked_stone_bricks', 'mossy_stone_bricks', 'andesite']
SEIXO = ['cobblestone'] * 6 + ['mossy_cobblestone', 'stone', 'andesite']
PRISMA = ['prismarine_bricks'] * 8 + ['prismarine', 'prismarine']

def cheio(m): return m if 'copper' in m or m == 'dark_prismarine' else m + 's' if m.endswith(('brick', 'tile')) else m + '_planks'

class Estilo:
    def __init__(s, **k): s.__dict__.update(k)
E = {
    1: Estilo(base=['cobblestone', 'coarse_dirt', 'cobblestone'], muro=['oak_planks'], poste='oak_log', viga='oak_log', piso='oak_planks', telha='spruce', borda='oak', mad='oak', vidro=None, luz='lantern', mur='cobblestone_wall'),
    2: Estilo(base=SEIXO, muro=['oak_planks'], poste='stripped_oak_log', viga='stripped_oak_log', piso='oak_planks', telha='spruce', borda='dark_oak', mad='oak', vidro='glass_pane', luz='lantern', mur='cobblestone_wall'),
    3: Estilo(base=SEIXO, muro=['white_terracotta', 'white_terracotta', 'calcite'], poste='stripped_dark_oak_log', viga='stripped_dark_oak_log', piso='spruce_planks', telha='dark_oak', borda='spruce', mad='spruce', vidro='glass_pane', luz='lantern', mur='cobblestone_wall'),
    4: Estilo(base=PEDRA, muro=['white_terracotta', 'calcite'], poste='dark_oak_log', viga='stripped_dark_oak_log', piso='spruce_planks', telha='deepslate_tile', borda='dark_oak', mad='dark_oak', vidro='glass_pane', luz='lantern', mur='stone_brick_wall'),
    5: Estilo(base=PEDRA, muro=['smooth_quartz', 'calcite', 'calcite'], poste='dark_oak_log', viga='stripped_dark_oak_log', piso='dark_oak_planks', telha='deepslate_tile', borda='polished_blackstone_brick', mad='dark_oak', vidro='light_blue_stained_glass_pane', luz='lantern', mur='stone_brick_wall')}

class Obra:
    def __init__(o, id, nome, nivel, lote): o.id, o.nome, o.n, o.W, o.D = id, nome, nivel, *lote; o.d = {}; o.posto = None; o.entrada = None; o.agua = False
    def b(o, x, y, z, s, so_vazio=False):
        if isinstance(s, (list, tuple)): s = s[acaso(x, y, z, len(s))]
        if so_vazio and o.d.get((x, y, z), 'air') != 'air': return
        o.d[x, y, z] = s
    def g(o, x, y, z): return o.d.get((x, y, z))
    def tira(o, x, y, z): o.d.pop((x, y, z), None)
    def cx(o, x0, y0, z0, x1, y1, z1, s):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for x in range(min(x0, x1), max(x0, x1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): o.b(x, y, z, s)
    def oca(o, x0, y0, z0, x1, y1, z1, s):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    if x in (x0, x1) or z in (z0, z1): o.b(x, y, z, s)

    # ---------------------------------------------------------------- partes
    def corpo(o, x0, z0, x1, z1, y, h, s, janelas=True, pedra=False, sem=(), piso=None, passo=4):
        """Paredes com postes a cada `passo`, viga no topo, janelas entre postes e interior vazio. Paredes de y+1 a y+h."""
        o.cx(x0, y, z0, x1, y, z1, piso or s.piso); o.cx(x0 + 1, y + 1, z0 + 1, x1 - 1, y + h, z1 - 1, 'air')
        mur = s.base if pedra else s.muro
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                nx, nz = x in (x0, x1), z in (z0, z1)
                if not (nx or nz): continue
                k = (z - z0) if nx and not nz else (x - x0); canto = nx and nz; poste = canto or k % passo == 0
                o.b(x, y, z, s.base)
                for yy in range(y + 1, y + h + 1):
                    if poste and not (pedra and not canto): o.b(x, yy, z, s.poste if not pedra else 'polished_andesite')
                    elif yy == y + h: o.b(x, yy, z, s.viga + ('[axis=z]' if nx else '[axis=x]') if not pedra else s.base)
                    elif yy == y + 1 and o.n >= 2: o.b(x, yy, z, s.base)
                    else: o.b(x, yy, z, mur)
                if janelas and not poste and k % passo == passo // 2:
                    f = ('west' if x == x0 else 'east') if nx else ('north' if z == z0 else 'south')
                    if f in sem: continue
                    for yy in range(y + 2, y + (4 if h >= 5 else 3 if h < 4 else 4)):
                        o.b(x, yy, z, s.vidro or f'{s.mad}_fence')
                    if o.n >= 3 and not pedra and passo >= 4: o.persianas(x, y + 2, z, f, s, 2 if h >= 4 else 1)
    def persianas(o, x, y, z, f, s, alt=2):
        dx, _, dz = DIR[f]
        for l in (-1, 1):
            for yy in range(y, y + alt): o.b(x + dx + (l if dz else 0), yy, z + dz + (l if dx else 0), f'{s.mad}_trapdoor[facing={f},half=bottom,open=true]', True)
        o.b(x + dx, y - 1, z + dz, f'{s.mad}_trapdoor[facing={f},half=top,open=false]', True)

    def telhado(o, x0, z0, x1, z1, y, s, eixo='x', ov=1, empena=True, chapeu=True):
        """Duas águas com cumeeira no eixo dado. Primeira fiada em `y`."""
        T, B = s.telha, s.borda; a0, a1 = (z0 - ov, z1 + ov) if eixo == 'x' else (x0 - ov, x1 + ov); c0, c1 = (x0 - ov, x1 + ov) if eixo == 'x' else (z0 - ov, z1 + ov); n = a1 - a0 + 1; fs = ('south', 'north') if eixo == 'x' else ('east', 'west')
        P = lambda a, c: (c, a) if eixo == 'x' else (a, c)
        for i in range((n + 1) // 2):
            yy = y + i
            for c in range(c0, c1 + 1):
                m = B if c in (c0, c1) else T
                for a, f in ((a0 + i, fs[0]), (a1 - i, fs[1])):
                    X, Z = P(a, c)
                    if a0 + i == a1 - i: o.b(X, yy, Z, f'{m}_slab[type=bottom]' if chapeu else f'{m}_slab[type=bottom]')
                    else: o.b(X, yy, Z, f'{m}_stairs[facing={f},half=bottom]')
                    if a0 + i != a1 - i and c in (c0, c1) and i and ov: o.b(X, yy - 1, Z, f'{m}_stairs[facing={OPOSTO[f]},half=top]', True)
            for a in range(a0 + i + 1, a1 - i) if i or not ov else ():
                for c in range(c0 + ov, c1 - ov + 1):
                    X, Z = P(a, c); pa = c in (c0 + ov, c1 - ov)
                    if pa and empena: o.b(X, yy, Z, s.viga + ('[axis=z]' if eixo == 'x' else '[axis=x]') if a in (a0 + i + 1, a1 - i - 1) and o.n >= 3 else s.muro)
                    elif not pa: o.b(X, yy, Z, 'air')
        return y + (n + 1) // 2 - 1
    def oculo(o, x, y, z, s): o.b(x, y, z, s.vidro or f'{s.mad}_fence')

    def cone(o, x0, z0, x1, z1, y, mat, ov=1, bico=None, reto=0):
        """Telhado de quatro águas; `reto` sobe a mais em cada fiada para dar ponta fina."""
        i = 0
        while x0 - ov + i <= x1 + ov - i and z0 - ov + i <= z1 + ov - i:
            a, b, c, d = x0 - ov + i, z0 - ov + i, x1 + ov - i, z1 + ov - i
            if a == c or b == d:
                o.cx(a, y, b, c, y, d, f'{mat}_slab[type=double]' if bico else f'{mat}_slab[type=bottom]'); break
            for x in range(a, c + 1):
                for z, f in ((b, 'south'), (d, 'north')): o.b(x, y, z, f'{mat}_stairs[facing={f},half=bottom]')
            for z in range(b + 1, d):
                for x, f in ((a, 'east'), (c, 'west')): o.b(x, y, z, f'{mat}_stairs[facing={f},half=bottom]')
            o.cx(a + 1, y, b + 1, c - 1, y, d - 1, 'air')
            for _ in range(reto if i and c - a > 2 else 0): y += 1; o.oca(a + 1, y, b + 1, c - 1, y, d - 1, cheio(mat))
            y += 1; i += 1
        if bico:
            for k, s in enumerate(bico): o.b((x0 + x1) // 2, y + 1 + k, (z0 + z1) // 2, s)
        return y

    def ameias(o, x0, z0, x1, z1, y, m='stone_brick', cheio=PEDRA, balanco=True):
        """Parapeito ameado, um bloco para fora da parede, com mísulas."""
        k = 1 if balanco else 0; a, b, c, d = x0 - k, z0 - k, x1 + k, z1 + k
        for x in range(a, c + 1):
            for z in range(b, d + 1):
                if not (x in (a, c) or z in (b, d)): continue
                f = 'south' if z == b else 'north' if z == d else 'east' if x == a else 'west'
                if balanco: o.b(x, y - 1, z, f'{m}_stairs[facing={f},half=top]', True)
                o.b(x, y, z, cheio); o.b(x, y + 1, z, cheio if (x - a + z - b) % 2 == 0 else f'{m}_slab[type=bottom]')
    def torre(o, x0, z0, x1, z1, y, h, s, mat=PEDRA, topo='ameias', cor=None, seteiras=True, piso=None):
        o.cx(x0, y, z0, x1, y, z1, mat); o.oca(x0, y + 1, z0, x1, y + h, z1, mat); o.cx(x0 + 1, y + 1, z0 + 1, x1 - 1, y + h, z1 - 1, 'air'); mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
        if o.n >= 4:
            for X, Z in ((x0, z0), (x0, z1), (x1, z0), (x1, z1)): o.cx(X, y + 1, Z, X, y + h, Z, 'polished_andesite')
        if seteiras:
            for yy in range(y + 4, y + h - 1, 5):
                for X, Z in ((mx, z0), (mx, z1), (x0, mz), (x1, mz)): o.b(X, yy, Z, 'iron_bars'); o.b(X, yy + 1, Z, 'iron_bars')
        o.cx(x0 + 1, y + h, z0 + 1, x1 - 1, y + h, z1 - 1, piso or s.piso)
        if topo == 'ameias': o.ameias(x0, z0, x1, z1, y + h + 1); return y + h + 1
        o.oca(x0, y + h + 1, z0, x1, y + h + 1, z1, mat); return o.cone(x0, z0, x1, z1, y + h + 2, cor or s.telha, 1, [f'{s.mur}', 'lightning_rod[facing=up]'], 1)
    def escada_mao(o, x, z, y0, y1, f):
        """Escada de mão presa ao bloco oposto a `f`; abre os pisos no caminho."""
        for y in range(y0, y1 + 1): o.b(x, y, z, f'ladder[facing={f}]')
    def escadaria(o, x, z, y, h, f, m):
        """Lance reto de h degraus a partir de (x, y+1, z), subindo na direção f; abre o vão."""
        dx, _, dz = DIR[f]
        for i in range(h):
            X, Z = x + dx * i, z + dz * i; o.b(X, y + 1 + i, Z, f'{m}_stairs[facing={f},half=bottom]')
            if i: o.b(X, y + i, Z, f'{m}_stairs[facing={OPOSTO[f]},half=top]', True)
            for k in range(2, 5):
                if y + 1 + i + k - 1 <= y + h + 3: o.b(X, y + i + k, Z, 'air')

    def porta(o, x, y, z, f, s, dupla=False, alt=2):
        dx, _, dz = DIR[f]
        for a in range(-1, 3 if dupla else 2):  # a janela que havia aqui leva junto as persianas
            for h in range(3):
                q = (x + dx + (a if dz else 0), y + h, z + dz + (a if dx else 0)); '_trapdoor' in o.d.get(q, '') and o.tira(*q)
        for k, X in enumerate((x, x + 1) if dupla else (x,)):
            # porta gira para dentro: "facing" aponta para o interior
            for h in ('lower', 'upper'): o.b(X, y + (h == 'upper'), z, f'{s.mad}_door[facing={OPOSTO[f]},half={h},hinge={("left" if (k == 0) == (f == "south") else "right") if dupla else "left"},open=false]')
        if o.entrada is None: o.entrada = (x + dx * 2, y, z + dz * 2)
    def portao(o, x0, x1, y, z, h, s, arco='stone_brick'):
        for q in [q for q in o.d if q[2] == z + 1 and x0 - 1 <= q[0] <= x1 + 1 and y <= q[1] < y + h and '_trapdoor' in o.d[q]]: o.tira(*q)
        o.cx(x0, y, z, x1, y + h - 1, z, 'air'); o.b(x0, y + h - 1, z, f'{arco}_stairs[facing=west,half=top]'); o.b(x1, y + h - 1, z, f'{arco}_stairs[facing=east,half=top]')
        if o.entrada is None: o.entrada = ((x0 + x1) // 2, y, z + 2)
    def luz(o, x, y, z, preso=False): o.b(x, y, z, f'lantern[hanging={"true" if preso else "false"}]')
    def pendente(o, x, y, z, corrente=0):
        for k in range(corrente): o.b(x, y - k, z, 'iron_chain[axis=y]')
        o.luz(x, y - corrente, z, True)
    def poste_luz(o, x, z, s, y=1): o.b(x, y, z, s.mur); o.b(x, y + 1, z, f'{s.mad}_fence'); o.b(x, y + 2, z, f'{s.mad}_fence'); o.luz(x, y + 3, z)
    def chamine(o, x, z, y0, y1, m='bricks', w=0):
        o.cx(x - w, y0, z - w, x + w, y1, z + w, m)
        o.b(x, y1 + 1, z, 'campfire[facing=south,lit=true,signal_fire=false]') 
        for f, (dx, _, dz) in list(DIR.items())[:4]: o.b(x + dx * (w + 1), y1 + 1, z + dz * (w + 1), f'{o.mad}_trapdoor[facing={f},half=bottom,open=true]', True) if w == 0 else None
    def estandarte(o, x, y, z, f, cor='blue'): o.b(x, y, z, f'{cor}_wall_banner[facing={f}]')
    def cama(o, x, y, z, f, cor='red'):
        dx, _, dz = DIR[f]; o.b(x, y, z, f'{cor}_bed[facing={f},part=foot,occupied=false]'); o.b(x + dx, y, z + dz, f'{cor}_bed[facing={f},part=head,occupied=false]')
    def cerca(o, x0, z0, x1, z1, y, m, vao=()):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if (x in (x0, x1) or z in (z0, z1)) and (x, z) not in vao: o.b(x, y, z, m, True)
    def chao(o, x0, z0, x1, z1, m, y=0): o.cx(x0, y, z0, x1, y, z1, m)
    def tora(o, x, y, z, n, eixo='x', m='oak_log'):
        for k in range(n): o.b(x + (k if eixo == 'x' else 0), y, z + (k if eixo == 'z' else 0), f'{m}[axis={eixo}]')
    mad = 'spruce'

    def tirantes(o, x0, z0, x1, z1, y, s, eixo='z', passo=4, luz=True):
        """Vigas atravessando a sala, com lampião pendurado."""
        a, b = (x0, x1) if eixo == 'z' else (z0, z1); m = (z0 + z1) // 2 if eixo == 'z' else (x0 + x1) // 2
        for k in range(a + passo, b, passo):
            if eixo == 'z': o.cx(k, y, z0 + 1, k, y, z1 - 1, s.viga + '[axis=z]'); luz and o.luz(k, y - 1, m, True)
            else: o.cx(x0 + 1, y, k, x1 - 1, y, k, s.viga + '[axis=x]'); luz and o.luz(m, y - 1, k, True)
    def limpar(o, topo):
        """Ocupa o resto do lote com ar (ou água) para que um nível substitua o anterior sem sobras."""
        lo, hi = o.limites(); f = 'water[level=0]' if o.agua else 'air'
        for x in range(min(0, lo[0]), max(o.W - 1, hi[0]) + 1):
            for z in range(min(0, lo[2]), max(o.D - 1, hi[2]) + 1):
                for y in range(1, topo + 1): o.d.setdefault((x, y, z), f)
        return o

    # ---------------------------------------------------------------- acabamento
    def fechar(o):
        """Preenche conexões de cercas, muros, vidros e cantos de escada, como o jogo faria."""
        D = o.d
        inteiro = lambda s: s is not None and not any(k in s for k in ('air', 'fence', 'pane', 'bars', 'wall', 'stairs', 'slab', 'door', 'lantern', 'chain', 'ladder', 'bed[', 'banner', 'carpet', 'campfire', 'rail', 'torch', 'water', 'lava', 'leaves', 'wheat', 'potted', 'rod', 'anvil', 'bell', 'button', 'coral_fan', 'pickle', 'conduit', 'composter', 'cauldron', 'grindstone', 'stonecutter', 'lectern', 'sign', 'flower', 'tulip', 'poppy', 'dandelion', 'seagrass', 'kelp', 'candle', 'short_grass', 'farmland', 'dirt_path', 'hopper', 'chest', 'carrots', 'potatoes', 'beetroots', 'cornflower', 'pressure', 'scaffolding', 'enchanting', 'brewing', 'cobweb', 'vine', 'azalea', 'big_drip', 'decorated_pot', 'head', 'lever', 'tripwire')) or (s is not None and s.split('[')[0] in ('red_nether_bricks', 'waxed_copper_bulb', 'sea_lantern'))
        aba = lambda v, f: v is not None and '_trapdoor' in v and 'open=true' in v and sep(v)[1]['facing'] == f  # alçapão aberto encostado conta como face cheia
        muro = lambda v: v is not None and v.split('[')[0].endswith('_wall')
        def liga(x, y, z): return {f: bool(v) and (inteiro(v) or muro(v) or 'pane' in v or v.startswith('iron_bars') or aba(v, f) or ('_fence_gate' in v and sep(v)[1]['facing'] not in (f, OPOSTO[f]))) for f in OPOSTO for v in [D.get((x + DIR[f][0], y, z + DIR[f][2]))]}
        E_ = lambda s: s is not None and s.split('[')[0].endswith('_stairs')
        for (x, y, z), s in list(D.items()):
            n, p = sep(s); viz = {f: D.get((x + DIR[f][0], y, z + DIR[f][2])) for f in OPOSTO}
            if n.endswith('_fence') or n.endswith('_pane') or n == 'iron_bars':
                fam = (lambda v: v.split('[')[0].endswith('_fence') and (n == 'nether_brick_fence') == (v.startswith('nether_brick_fence'))) if n.endswith('_fence') else (lambda v: v.split('[')[0].endswith('_pane') or v.startswith('iron_bars') or v.split('[')[0].endswith('_wall'))
                for f, v in viz.items():
                    porteira = v is not None and '_fence_gate' in v and n.endswith('_fence') and sep(v)[1]['facing'] not in (f, OPOSTO[f])
                    p[f] = 'true' if v and (fam(v) or inteiro(v) or aba(v, f) or porteira or (E_(v) and sep(v)[1]['facing'] == OPOSTO[f])) else 'false'
                p.setdefault('waterlogged', 'false')
            elif n.endswith('_wall') and not n.endswith('banner_wall'):
                c = liga(x, y, z); cima = D.get((x, y + 1, z), 'air'); alto = liga(x, y + 1, z) if muro(cima) else {}
                for f in c: p[f] = ('tall' if inteiro(cima) or alto.get(f) else 'low') if c[f] else 'none'
                reto = (c['north'] and c['south'] and not c['east'] and not c['west']) or (c['east'] and c['west'] and not c['north'] and not c['south'])
                p['up'] = 'false' if reto and (cima.split('[')[0] in ('air', 'water') or ('_trapdoor' in cima and 'open=true' in cima)) else 'true'; p.setdefault('waterlogged', 'false')
            elif E_(s):
                f, h = p['facing'], p.setdefault('half', 'bottom')
                def pode(l): v = viz[l]; return not (E_(v) and sep(v)[1]['facing'] == f and sep(v)[1].get('half', 'bottom') == h)
                forma = 'straight'; v = viz[f]
                if E_(v) and sep(v)[1].get('half', 'bottom') == h:
                    g = sep(v)[1]['facing']
                    if g not in (f, OPOSTO[f]) and pode(OPOSTO[g]): forma = 'outer_left' if g == ANTI[f] else 'outer_right'
                if forma == 'straight':
                    v = viz[OPOSTO[f]]
                    if E_(v) and sep(v)[1].get('half', 'bottom') == h:
                        g = sep(v)[1]['facing']
                        if g not in (f, OPOSTO[f]) and pode(g): forma = 'inner_left' if g == ANTI[f] else 'inner_right'
                p['shape'] = forma; p.setdefault('waterlogged', 'false')
            elif n.endswith('_slab') or n.endswith('_trapdoor') or n in ('ladder', 'lantern', 'iron_chain', 'soul_lantern', 'campfire', 'lightning_rod', 'sea_pickle', 'conduit') or 'coral' in n and 'block' not in n: p.setdefault('waterlogged', 'false')
            if n == 'dirt_path' and D.get((x, y + 1, z), 'air').split('[')[0] not in ('air', 'poppy') and (inteiro(D[x, y + 1, z]) or 'fence' in D[x, y + 1, z] or 'log' in D[x, y + 1, z]): n = 'dirt'
            if n.endswith('_trapdoor'): p.setdefault('powered', 'false')
            if n.endswith('_door'): p.setdefault('powered', 'false')
            if n.endswith('_leaves'): p.update(persistent='true', distance='1', waterlogged='false')
            if o.agua and 'waterlogged' in p and not (n.endswith('_slab') and p.get('type') == 'double') and n != 'campfire': p['waterlogged'] = 'true'
            D[x, y, z] = jun(n, p)
        return o

    def limites(o): P = list(o.d); return tuple(min(p[i] for p in P) for i in range(3)), tuple(max(p[i] for p in P) for i in range(3))
    def materiais(o):
        c = Counter()
        for s in o.d.values():
            n, p = sep(s)
            if n in ('air', 'water') or p.get('half') == 'upper' or p.get('part') == 'head': continue
            c[n] += 2 if p.get('type') == 'double' else 1
        return c

# -------------------------------------------------------------------- NBT
def _s(t): b = t.encode(); return struct.pack('>H', len(b)) + b
class L(list):
    """Lista NBT com tipo explícito."""
    def __init__(s, t, v=()): super().__init__(v); s.t = t
class LongArray(list): pass
class Long(int): pass
def _tipo(v): return 3 if type(v) is int else 4 if isinstance(v, Long) else 8 if isinstance(v, str) else 9 if isinstance(v, L) else 12 if isinstance(v, LongArray) else 10
def _val(v):
    t = _tipo(v)
    if t == 3: return struct.pack('>i', v)
    if t == 4: return struct.pack('>q', v)
    if t == 8: return _s(v)
    if t == 9: return bytes([v.t if v else 0]) + struct.pack('>i', len(v)) + b''.join(map(_val, v))
    if t == 12: return struct.pack('>i', len(v)) + struct.pack(f'>{len(v)}Q', *v)
    return b''.join(bytes([_tipo(x)]) + _s(k) + _val(x) for k, x in v.items()) + b'\0'
def gravar_nbt(raiz):
    b = io.BytesIO()
    with gzip.GzipFile(fileobj=b, mode='wb', mtime=0) as z: z.write(b'\x0a\0\0' + _val(raiz))
    return b.getvalue()
def _estado(s, a='id', b='properties'):
    """A 26.3 grava `id`/`properties`; até a 1.21.11 era `Name`/`Properties`. Com a chave errada o jogo lê tudo como ar, sem avisar."""
    n, p = sep(s); return {a: 'minecraft:' + n, **({b: dict(sorted(p.items()))} if p else {})}
ANTIGO = 4671  # 1.21.11: o .litematic declara esta versão e usa os nomes antigos
def nbt(o, versao):
    lo, hi = o.limites(); P = sorted(set(o.d.values())); I = {s: i for i, s in enumerate(P)}
    return gravar_nbt({'DataVersion': versao, 'size': L(3, [hi[i] - lo[i] + 1 for i in range(3)]), 'palette': L(10, [_estado(s) for s in P]), 'blocks': L(10, [{'pos': L(3, [p[i] - lo[i] for i in range(3)]), 'state': I[s]} for p, s in sorted(o.d.items(), key=lambda t: (t[0][1], t[0][2], t[0][0]))]), 'entities': L(10)})
def litematic(o, versao=ANTIGO):
    lo, hi = o.limites(); X, Y, Z = (hi[i] - lo[i] + 1 for i in range(3)); P = ['air'] + sorted(set(o.d.values()) - {'air'}); I = {s: i for i, s in enumerate(P)}; bits = max(2, (len(P) - 1).bit_length()); acc = 0; tot = 0
    for (x, y, z), s in o.d.items():
        if I[s]: acc |= I[s] << (((y - lo[1]) * Z + (z - lo[2])) * X + (x - lo[0])) * bits; tot += 1
    n = (X * Y * Z * bits + 63) // 64; b = acc.to_bytes(n * 8, 'little'); V = lambda x, y, z: {'x': x, 'y': y, 'z': z}
    return gravar_nbt({'MinecraftDataVersion': versao, 'Version': 6, 'SubVersion': 1, 'Metadata': {'Name': f'{o.nome} {o.n}', 'Author': 'REINOS Renaissance', 'Description': 'Asset Studio A03', 'RegionCount': 1, 'TotalVolume': X * Y * Z, 'TotalBlocks': tot, 'TimeCreated': Long(0), 'TimeModified': Long(0), 'EnclosingSize': V(X, Y, Z)},
        'Regions': {f'{o.id}_{o.n}': {'Position': V(0, 0, 0), 'Size': V(X, Y, Z), 'BlockStatePalette': L(10, [_estado(s, 'Name', 'Properties') for s in P]), 'BlockStates': LongArray(struct.unpack(f'<{n}Q', b)), 'TileEntities': L(10), 'Entities': L(10), 'PendingBlockTicks': L(10), 'PendingFluidTicks': L(10)}}})

# -------------------------------------------------------------------- verificação
PASSA = ('water', 'carpet', 'torch', 'rail', 'banner', 'pressure_plate', 'button', 'wheat', 'carrots', 'potatoes', 'beetroots', 'short_grass', 'poppy', 'dandelion', 'cornflower', 'tulip', 'seagrass', 'ladder', '_door[', 'fence_gate', 'sign', 'coral_fan', 'vine', 'cobweb', 'tall_', 'allium', 'oxeye')
VIZ18 = [(a, b, c) for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if 0 < abs(a) + abs(b) + abs(c) < 3]
LUZ = {'lantern': 15, 'sea_lantern': 15, 'glowstone': 15, 'campfire': 15, 'lava': 15, 'soul_lantern': 10, 'torch': 14, 'wall_torch': 14, 'jack_o_lantern': 15, 'conduit': 15, 'shroomlight': 15, 'waxed_copper_bulb': 15, 'lava_cauldron': 15, 'verdant_froglight': 15, 'pearlescent_froglight': 15, 'sea_pickle': 6}
def _passa(s): n = s.split('[')[0] + '['; return n == 'air[' or ('_trapdoor' not in n and any(k in n for k in PASSA))
def verificar(o, estados):
    """Estados válidos na versão, peças ligadas ao chão, caminho da entrada ao posto e a cada cama, e luz interna."""
    err, av = [], []; D = o.d
    for s in sorted(set(D.values())):
        n, p = sep(s)
        if n not in estados: err.append('bloco inexistente: ' + n); continue
        for k, v in p.items():
            if v not in estados[n].get(k, ()): err.append(f'estado inválido: {n}[{k}={v}]')
        if err and len(err) > 6: break
    sol = {p for p, s in D.items() if s != 'air' and not s.startswith('water')}; vis = {p for p in sol if p[1] <= 0 or (p[1] == 1 and (p[0], 0, p[2]) not in D)}; q = deque(vis)
    while q:
        x, y, z = q.popleft()
        for dx, dy, dz in VIZ18:  # aresta conta: é como as fiadas de um telhado se apoiam
            p = (x + dx, y + dy, z + dz)
            if p in sol and p not in vis: vis.add(p); q.append(p)
    solto = sol - vis
    if solto: err.append(f'{len(solto)} blocos soltos: ' + ', '.join(f'{p} {D[p].split("[")[0]}' for p in sorted(solto)[:3]))
    livre = lambda p: (D.get(p) is None and p[1] > 0) or (D.get(p) is not None and _passa(D[p]))
    def apoio(p):
        s = D.get(p)
        return p[1] <= 0 if s is None else not _passa(s) or 'ladder' in s
    if o.entrada and o.posto:
        ini = o.entrada; vis = {ini}; q = deque([ini])
        while q:
            x, y, z = q.popleft()
            if o.agua: viz = [(x + a, y + b, z + c) for a, b, c in DIR.values()]; ok = lambda p: livre(p) and -1 <= p[1] <= 40
            else:
                viz = [(x + a, y + dy, z + c) for a, _, c in list(DIR.values())[:4] for dy in (1, 0, -1, -2, -3)]
                if 'ladder' in str(D.get((x, y, z))) or 'ladder' in str(D.get((x, y - 1, z))): viz += [(x, y + 1, z), (x, y - 1, z)]
                def ok(p):
                    s = D.get(p); a = D.get((p[0], p[1] - 1, p[2])); alto = a and any(k in a for k in ('fence', '_wall[')) and 'gate' not in a
                    meio = s and s.split('[')[0].endswith('_slab') and 'type=bottom' in s
                    if p[1] == y + 1 and not livre((x, y + 2, z)): return False
                    if p[1] < y and not all(livre((p[0], k, p[2])) for k in range(p[1], y + 2)): return False
                    return (livre(p) or meio) and livre((p[0], p[1] + 1, p[2])) and (apoio((p[0], p[1] - 1, p[2])) or 'ladder' in str(s)) and not alto
            for p in viz:
                if p not in vis and -3 <= p[0] <= o.W + 2 and -3 <= p[2] <= o.D + 3 and ok(p): vis.add(p); q.append(p)
        perto = lambda p: any((p[0] + a, p[1] + b, p[2] + c) in vis for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if abs(a) + abs(c) <= 1)
        if not perto(o.posto): err.append(f'posto {o.posto} fora do caminho')
        for p, s in D.items():
            if 'part=head' in s and not perto(p): err.append(f'cama {p} fora do caminho')
        o.andavel = len(vis)
        L_ = {}; q = deque()
        for p, s in D.items():
            v = LUZ.get(s.split('[')[0], 0)
            if v: L_[p] = v; q.append(p)
        while q:
            x, y, z = q.popleft(); l = L_[x, y, z] - 1
            if l <= 0: continue
            for dx, dy, dz in DIR.values():
                p = (x + dx, y + dy, z + dz); s = D.get(p, 'air')
                if L_.get(p, 0) < l and (livre(p) or any(k in s for k in ('fence', 'pane', 'bars', 'slab', 'stairs', 'chain', 'trapdoor', 'glass', 'leaves', 'bed', 'lectern', 'wall['))): L_[p] = l; q.append(p)
        teto = lambda p: any(D.get((p[0], k, p[2]), 'air') != 'air' for k in range(p[1] + 2, p[1] + 40))
        parede = lambda p: sum(any(not livre((p[0] + a * k, p[1] + 1, p[2] + c * k)) for k in range(1, 15)) for a, _, c in list(DIR.values())[:4]) == 4
        esc = [p for p in vis if teto(p) and parede(p) and L_.get(p, 0) == 0 and p in D]
        if esc: av.append(f'{len(esc)} pontos internos sem luz, ex. {min(esc)}')
    return err, av
