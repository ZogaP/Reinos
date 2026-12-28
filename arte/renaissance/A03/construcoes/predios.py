"""As dez construções. Cada função recebe o nível (1 a 5) e mantém o mesmo lote e a mesma frente em todos."""
from kit import *

VERDE = 'spruce'
def _canteiro(o, x0, x1, z, y=1):
    for x in range(x0, x1 + 1): o.b(x, y - 1, z, 'grass_block[snowy=false]'); o.b(x, y, z, ['poppy', 'dandelion', 'cornflower', 'oxeye_daisy', 'short_grass'])
def _trilha(o, x0, z0, x1, z1): o.cx(x0, 0, z0, x1, 0, z1, ['dirt_path', 'dirt_path', 'gravel', 'cobblestone'] if o.n < 4 else ['stone_bricks', 'andesite', 'cobblestone', 'polished_andesite'])
def _barris(o, x, y, z, f='up'): o.b(x, y, z, f'barrel[facing={f},open=false]')

def residencia(n):
    o = Obra('residencia', 'Residência', n, (15, 15)); s = E[n]; F = 11  # fachada em z=11
    if n == 1:
        o.corpo(3, 7, 11, 11, 0, 3, s); o.porta(5, 1, 11, 'south', s); o.telhado(3, 7, 11, 11, 3, s); o.chamine(10, 8, 1, 7, 'cobblestone'); o.b(10, 1, 9, 'furnace[facing=south,lit=false]'); o.b(10, 2, 9, 'air'); o.cama(4, 1, 9, 'north') ; o.luz(8, 1, 8); o.b(9, 1, 8, 'crafting_table'); o.posto = (7, 1, 9); _barris(o, 12, 1, 9); o.tora(12, 1, 7, 2, 'z')
        o.b(12, 1, 9, 'air'); _barris(o, 12, 1, 10); _trilha(o, 5, 12, 5, 14); return o
    if n in (2, 3):
        z0 = 5 if n == 2 else 3; h = 4; o.corpo(3, z0 + 2 if n == 2 else 3, 11, 11, 0, h, s); z0 = 7 if n == 2 else 3; o.porta(5, 1, 11, 'south', s); e = 'x'; t = o.telhado(3, z0, 11, 11, h, s, e); o.tirantes(3, z0, 11, 11, h, s); o.chamine(10, z0 + 1, 1, t + 1, 'cobblestone' if n == 2 else 'bricks'); o.b(10, 1, z0 + 2, 'furnace[facing=south,lit=false]'); o.cama(4, 1, z0 + 2, 'north', 'red' if n == 2 else 'blue'); o.b(9, 1, z0 + 1, 'crafting_table'); o.b(8, 1, z0 + 1, 'bookshelf'); o.posto = (8, 1, 9)
        if n == 3:
            o.cama(6, 1, 5, 'north', 'blue')
        # varandinha
        for x in (4, 6): o.b(x, 1, 13, f'{s.mad}_fence'); o.b(x, 2, 13, f'{s.mad}_fence')
        o.cx(3, 3, 12, 7, 3, 14, f'{s.telha}_slab[type=top]'); o.b(6, 1, 13, f'{s.mad}_fence'); o.b(4, 3, 13, f'{s.telha}_planks'); o.b(6, 3, 13, f'{s.telha}_planks'); _trilha(o, 5, 12, 5, 14); _canteiro(o, 8, 10, 12)
        o.cerca(1, 1, 13, 14, 1, f'{s.mad}_fence', vao=[(5, 14)]) if n == 3 else None
        return o
    # dois andares com o de cima em balanço
    o.corpo(3, 3, 11, 11, 0, 4, s, pedra=True); o.corpo(2, 2, 12, 12, 5, 4, s, passo=5)
    for x in range(2, 13):
        for z, f in ((2, 'south'), (12, 'north')): o.b(x, 4, z, f'{s.telha}_stairs[facing={f},half=top]')
    for z in range(3, 12):
        for x, f in ((2, 'east'), (12, 'west')): o.b(x, 4, z, f'{s.telha}_stairs[facing={f},half=top]')
    for x in range(3, 12):
        for z in (3, 11): o.b(x, 4, z, s.base)
    o.tirantes(3, 3, 11, 11, 4, s) ; o.porta(5, 1, 11, 'south', s); o.escadaria(9, 9, 0, 5, 'north', s.mad); t = o.telhado(2, 2, 12, 12, 9, s, 'x'); o.tirantes(2, 2, 12, 12, 9, s, passo=5); o.chamine(4, 4, 1, t + 1, 'bricks'); o.b(4, 1, 5, 'furnace[facing=south,lit=true]'); o.cama(4, 6, 6, 'north', 'blue'); o.cama(6, 6, 6, 'north', 'blue'); o.b(5, 6, 5, 'bookshelf'); o.b(5, 1, 4, 'crafting_table'); o.b(6, 1, 4, 'bookshelf'); o.b(6, 2, 4, 'bookshelf'); o.posto = (6, 1, 7)
    # água-furtada frontal
    o.cx(5, 10, 11, 9, 12, 12, s.muro); o.cx(6, 10, 9, 8, 12, 11, 'air'); o.cx(7, 10, 12, 7, 11, 12, s.vidro); o.telhado(5, 8, 9, 12, 12, s, 'z', ov=1)
    for x in (5, 9): o.cx(x, 10, 12, x, 12, 12, s.poste)
    _trilha(o, 5, 12, 5, 14); _canteiro(o, 7, 11, 13); o.poste_luz(3, 14, s)
    if n == 5:
        o.torre(10, 10, 14, 14, 0, 13, s, mat=PEDRA, topo='cone'); o.cx(11, 1, 11, 13, 12, 13, 'air'); o.cx(11, 5, 11, 13, 5, 13, s.piso); o.cx(10, 6, 11, 10, 7, 11, 'air'); o.cx(10, 1, 10, 11, 2, 10, 'air'); o.cx(11, 6, 11, 12, 7, 12, 'air'); o.cama(12, 6, 13, 'east', 'light_blue'); o.pendente(12, 12, 12, 1); o.luz(12, 4, 12, True)
        for y in (7, 10): o.cx(12, y, 14, 12, y + 1, 14, s.vidro); o.cx(14, y, 12, 14, y + 1, 12, s.vidro)
        _canteiro(o, 7, 9, 13)
    return o

def prefeitura(n):
    o = Obra('prefeitura', 'Prefeitura', n, (25, 23)); s = E[n]; c = 12; Z = 17  # fachada
    if n == 1:
        o.corpo(6, 9, 18, 17, 0, 4, s); o.portao(11, 13, 1, 17, 3, s, 'oak'); o.telhado(6, 9, 18, 17, 4, s); o.tirantes(6, 9, 18, 17, 4, s)
        o.cx(12, 10, 13, 12, 10, 13, 'oak_log[axis=y]'); [o.b(12, y, 13, 'oak_fence') for y in (11, 12)]; o.estandarte(10, 4, 18, 'south'); o.estandarte(14, 4, 18, 'south')
    else:
        w = {2: 6, 3: 6, 4: 6, 5: 6}[n]; x0, x1 = c - w, c + w; h = 5; o.corpo(x0, 7, x1, 17, 0, h, s, pedra=n >= 4, passo=4, sem=()); 
        if n >= 3: o.corpo(x0, 7, x1, 17, h, 5, s, passo=4)
        topo = h if n == 2 else h * 2; o.telhado(x0, 7, x1, 17, topo, s); o.tirantes(x0, 7, x1, 17, h, s)
        if n >= 3: o.tirantes(x0, 7, x1, 17, topo, s); o.cx(x0 + 1, h, 8, x1 - 1, h, 16, s.piso); [o.luz(x, h - 1, 12, True) for x in (x0 + 4, x1 - 4)]; o.escadaria(x0 + 1, 14, 0, h, 'north', s.mad)
        if n >= 4:  # alas laterais
            for a, b, f in ((1, x0, 'e'), (x1, 23, 'd')):
                o.corpo(a, 9, b, 15, 0, 4, s, passo=5, pedra=True); o.telhado(a, 9, b, 15, 4, s, 'x'); X = x0 if f == 'e' else x1; o.cx(X, 1, 11, X, 2, 13, 'air'); o.b(X, 3, 12, 'air'); o.tirantes(a, 9, b, 15, 4, s, 'z', 2)
            o.oca(x0, h + 1, 7, x0, h + 1, 7, s.poste)
            for X in (x0, x1): o.cx(X, 5, 8, X, 5, 16, s.base)
        o.portao(c - 1, c + 1, 1, 17, 4 if n >= 3 else 3, s, 'stone_brick' if n >= 3 else 'cobblestone')
        # pórtico com colunas
        P = 'stone_brick_wall' if n >= 3 else 'oak_fence'
        for x in (c - 4, c - 2, c + 2, c + 4): o.cx(x, 1, 19, x, 4, 19, ('quartz_pillar[axis=y]' if n >= 4 else 'stripped_oak_log[axis=y]') if n != 3 else 'polished_andesite')
        o.cx(c - 5, 5, 18, c + 5, 5, 20, 'stone_brick_slab[type=top]' if n >= 3 else 'spruce_slab[type=top]'); [o.b(x, 5, 19, 'stone_bricks' if n >= 3 else 'spruce_planks') for x in range(c - 4, c + 5)]
        o.cx(c - 5, 0, 18, c + 5, 0, 20, s.base); o.luz(c - 3, 4, 19, True); o.luz(c + 3, 4, 19, True)
        if n >= 3: o.cerca(c - 5, 18, c + 5, 20, 6, s.mur, vao=[(x, 18) for x in range(c - 4, c + 5)]); o.cx(c, 6, 17, c, 7, 17, 'air')
        # campanário sobre a cumeeira
        cr = topo + 6; r = 2; H = {2: 4, 3: 5, 4: 8, 5: 11}[n]; zz = 12 if n < 4 else 15
        o.oca(c - r, topo + 1 if n >= 4 else topo + 2, zz - r, c + r, cr + H - 4, zz + r, s.muro if n < 4 else PEDRA); B = cr + H - 3
        o.cx(c - r, B - 1, zz - r, c + r, B - 1, zz + r, s.piso)
        for X in (c - r, c + r):
            for ZZ in (zz - r, zz + r): o.cx(X, topo + 2, ZZ, X, B + 3, ZZ, (s.poste if n < 4 else 'polished_andesite'))
        o.cerca(c - r, zz - r, c + r, zz + r, B, s.mur); o.cx(c - r, B + 3, zz - r, c + r, B + 3, zz + r, s.piso); o.b(c, B + 2, zz, 'bell[attachment=ceiling,facing=south]'); o.cone(c - r, zz - r, c + r, zz + r, B + 4, s.telha if n < 5 else 'waxed_oxidized_cut_copper', 1, [s.mur, 'lightning_rod[facing=up]'] if n < 5 else ['gold_block', 'lightning_rod[facing=up]'], 1 if n >= 4 else 0)
        if n >= 4:  # relógio nas quatro faces
            for f in ('south', 'east', 'west'):
                dx, _, dz = DIR[f]; X, ZZ = c + dx * r, zz + dz * r; y = B - 4
                for a in (-1, 0, 1):
                    for yy in (-1, 0, 1): o.b(X + (a if dz else 0), y + yy, ZZ + (a if dx else 0), 'smooth_quartz' if a or yy else 'gold_block')
        o.estandarte(c - 3, 4, 18, 'south'); o.estandarte(c + 3, 4, 18, 'south')
        if n == 5:
            for X in (c - 8, c + 8): o.cx(X - 1, 0, 19, X + 1, 0, 21, 'polished_andesite'); o.b(X, 1, 20, 'chiseled_stone_bricks'); o.b(X, 2, 20, 'stone_brick_wall'); o.b(X, 3, 20, 'gold_block'); o.luz(X, 4, 20)
            for X in (1, 23): o.estandarte(X, 4, 16, 'south')
    # interior: mesa do prefeito ao fundo
    o.cx(c - 2, 1, 9 if n > 1 else 11, c + 2, 1, 9 if n > 1 else 11, f'{s.mad}_stairs[facing=south,half=top]'); zf = 8 if n > 1 else 10; o.b(c, 1, zf, f'{s.mad}_stairs[facing=north,half=bottom]'); [o.b(c + k, y, zf, 'bookshelf') for k in (-3, 3) for y in (1, 2)]; o.b(c + 2, 2, zf + 1, 'lantern[hanging=false]'); [o.b(c, 1, z, 'red_carpet') for z in range(zf + 2, 17)]
    if n >= 3:  # arquivo e sala do conselho
        for x in range(c - 3, c + 4): o.b(x, h + 1, 8, 'bookshelf'); o.b(x, h + 2, 8, 'bookshelf')
        o.cx(c - 2, h + 1, 11, c + 2, h + 1, 12, f'{s.mad}_slab[type=top]'); [(o.b(x, h + 1, 10, f'{s.mad}_stairs[facing=north,half=bottom]'), o.b(x, h + 1, 13, f'{s.mad}_stairs[facing=south,half=bottom]')) for x in (c - 2, c, c + 2)]; o.b(c, h + 2, 11, 'lantern[hanging=false]')
    o.posto = (c - 1, 1, zf + 2); o.entrada = (c, 1, 21); _trilha(o, c - 1, 21 if n > 1 else 18, c + 1, 22); 
    for x in (c - 5, c + 5): o.poste_luz(x, 22, s)
    return o

def castelo(n):
    o = Obra('castelo', 'Castelo', n, (45, 45)); s = E[n]; c = 22; a, b = 4, 40; o.entrada = (c, 1, 43)
    pal = ['stripped_oak_log[axis=y]', 'oak_log[axis=y]', 'spruce_log[axis=y]']
    if n <= 2:  # paliçada
        for x in range(a, b + 1):
            for z in range(a, b + 1):
                if x in (a, b) or z in (a, b):
                    if abs(x - c) <= 1 and z == b: continue
                    o.b(x, 0, z, s.base); [o.b(x, y, z, pal[(x + z) % 3]) for y in range(1, 5 + (x + z) % 2)]
        for x in (c - 2, c + 2): o.cx(x, 1, b, x, 7, b, 'dark_oak_log[axis=y]')
        o.cx(c - 3, 7, b, c + 3, 7, b, 'dark_oak_log[axis=x]'); o.estandarte(c, 7, b + 1, 'south', 'red'); o.luz(c - 1, 6, b, True); o.luz(c + 1, 6, b, True)
        for X, Zt in ((a, a), (b, a), (a, b), (b, b)):  # guaritas
            dx, dz = (1 if X == a else -1), (1 if Zt == a else -1); x0, x1 = sorted((X, X + 4 * dx)); z0, z1 = sorted((Zt, Zt + 4 * dz))
            for px in (x0, x1):
                for pz in (z0, z1): o.cx(px, 1, pz, px, 10, pz, 'oak_log[axis=y]')
            o.cx(x0, 7, z0, x1, 7, z1, 'spruce_planks'); o.cerca(x0, z0, x1, z1, 8, 'spruce_fence'); o.cone(x0, z0, x1, z1, 11, 'spruce'); o.luz((x0 + x1) // 2, 8, (z0 + z1) // 2); m = X + 3 * dx; o.escada_mao(m, z0 + 1 if dz > 0 else z1 - 1, 1, 7, 'south' if dz > 0 else 'north'); [o.b(m, y, z0 if dz > 0 else z1, 'spruce_planks') for y in range(1, 7)]
    else:  # muralha de pedra com adarve
        H = {3: 7, 4: 9, 5: 10}[n]
        for x in range(a, b + 1):
            for z in range(a, b + 1):
                k = min(x - a, b - x, z - a, b - z)
                if k > 2: continue
                o.b(x, 0, z, PEDRA)
                if k in (0, 2): o.cx(x, 1, z, x, H, z, PEDRA if n >= 4 or acaso(x, 0, z, 3) else SEIXO)
                else: o.cx(x, 1, z, x, H - 1, z, 'stone'); o.b(x, H, z, 'smooth_stone')
        for i in range(a, b + 1):  # ameias e contrafortes
            for x, z, f in ((i, a - 1, 'south'), (i, b + 1, 'north'), (a - 1, i, 'east'), (b + 1, i, 'west')):
                o.b(x, H, z, f'stone_brick_stairs[facing={f},half=top]'); o.b(x, H + 1, z, PEDRA); o.b(x, H + 2, z, PEDRA if i % 2 else 'stone_brick_slab[type=bottom]')
                if i % 6 == 4 and abs(i - c) > 5: o.cx(x, 1, z, x, H - 1, z, 'polished_andesite')
        for i in range(a + 3, b - 2):
            if i % 8 == 2:
                for x, z in ((i, a + 2), (i, b - 2), (a + 2, i), (b - 2, i)): o.luz(x, H + 1, z)
        T = {3: 11, 4: 15, 5: 18}[n]; r = {3: 3, 4: 3, 5: 4}[n]
        for X in (a, b):
            for Zt in (a, b):
                q = 1 if X == a else -1; w = 1 if Zt == a else -1; cx, cz = X + q, Zt + w; o.torre(cx - r, cz - r, cx + r, cz + r, 0, T, s, topo='ameias' if n < 5 else 'cone', cor='deepslate_tile')
                # portas da torre para o adarve e escada interna
                ex, ez = cx + q * r, cz + w * r; o.cx(ex, H + 1, cz, ex, H + 2, cz, 'air'); o.cx(cx, H + 1, ez, cx, H + 2, ez, 'air'); o.cx(cx - r + 1, H, cz - r + 1, cx + r - 1, H, cz + r - 1, s.piso); L_ = cx - q * (r - 1); f = 'east' if q > 0 else 'west'; o.escada_mao(L_, cz, 1, T, f); o.b(L_ - q, T, cz, PEDRA); o.b(L_ - q, H, cz, PEDRA)
                for yy in range(1, T + 1): o.b(L_ - q, yy, cz, PEDRA)
                o.cx(ex, 1, cz, ex, 2, cz, 'air') ; o.cx(cx + q * (r + 1), 1, cz, cx + q * (r + 1), 2, cz, 'air') if n >= 3 else None
                o.pendente(cx, H - 1, cz); o.pendente(cx, T - 1, cz)
                if n == 5: o.estandarte(cx, T - 3, cz + (r + 1 if Zt == b else -r - 1), 'south' if Zt == b else 'north', 'red')
        # casa da guarda no portão
        g = 4; o.cx(c - g, 0, b - 4, c + g, 0, b + 2, PEDRA)
        for X in (c - g, c + g): o.torre(X - 2, b - 3, X + 2, b + 2, 0, H + 4, s, topo='ameias', seteiras=True); o.luz(X, H + 5, b - 1)
        o.cx(c - 1, 1, b - 3, c + 1, 5, b + 2, 'air'); o.cx(c - 1, 6, b - 3, c + 1, H + 3, b + 1, PEDRA); o.portao(c - 1, c + 1, 1, b + 1, 5, s); o.cx(c - 1, 4, b, c + 1, 5, b, 'iron_bars'); o.ameias(c - 1, b - 2, c + 1, b + 1, H + 4, balanco=False); o.luz(c, 5, b - 2, True); o.estandarte(c, 7, b + 2, 'south', 'red')
        for X in (c - g, c + g): o.estandarte(X, 7, b + 3, 'south', 'red')
        for X in (c - 6, c + 6): o.cx(X, 1, b - 2, X, 2, b - 2, PEDRA)
    # torre de menagem
    if n == 1: x0, x1, z0, z1, h = 18, 26, 10, 18, 4; o.corpo(x0, z0, x1, z1, 0, 4, s, pedra=False); o.corpo(x0, z0, x1, z1, 4, 4, s); o.telhado(x0, z0, x1, z1, 8, s); o.tirantes(x0, z0, x1, z1, 8, s); o.portao(21, 23, 1, z1, 3, s, 'oak'); o.escadaria(19, 16, 0, 4, 'north', 'oak'); o.luz(24, 1, 16); o.luz(20, 3, 13, True); o.luz(24, 3, 13, True)
    else:
        x0, x1, z0, z1 = (16, 28, 8, 20) if n < 5 else (14, 30, 7, 21); A = {2: 2, 3: 3, 4: 3, 5: 4}[n]; h = 5
        for k in range(A): o.corpo(x0, z0, x1, z1, k * h, h, s, pedra=True, passo=4); k and [o.luz(x, k * h - 1, (z0 + z1) // 2, True) for x in (x0 + 4, x1 - 4)]; k and o.cx(x0, k * h, z0, x1, k * h, z1, PEDRA); k and o.cx(x0 + 1, k * h, z0 + 1, x1 - 1, k * h, z1 - 1, s.piso)
        top = A * h; o.cx(x0 + 1, top + 1, z0 + 1, x1 - 1, top + 1, z1 - 1, s.piso); o.oca(x0, top + 1, z0, x1, top + 1, z1, PEDRA); [o.luz(x, top, (z0 + z1) // 2, True) for x in (x0 + 4, x1 - 4)]; o.ameias(x0, z0, x1, z1, top + 2)
        for k in range(A): (o.escadaria(x0 + 1, z1 - 2, k * h, h, 'north', s.mad) if k % 2 == 0 else o.escadaria(x1 - 1, z1 - 2, k * h, h, 'north', s.mad))
        o.portao(c - 1, c + 1, 1, z1, 4, s); o.cx(x0 - 1, 0, z1 + 1, x1 + 1, 0, z1 + 2, PEDRA)
        if n >= 3:  # telhado interno e torreões
            o.cone(x0 + 3, z0 + 3, x1 - 3, z1 - 3, top + 2, s.telha, 0) if n >= 4 else None; R = 2
            for X in (x0, x1):
                for Zt in (z0, z1):
                    o.torre(X - R, Zt - R, X + R, Zt + R, 0, top + (4 if n < 5 else 8), s, topo='ameias' if n == 3 else 'cone', seteiras=True); q, w = (1 if X == x0 else -1), (1 if Zt == z0 else -1); o.pendente(X, top + (3 if n < 5 else 7), Zt); o.luz(X, 1, Zt)
        if n >= 4:
            for X in (c - 4, c + 4): o.estandarte(X, 9, z1 + 1, 'south', 'red')
            o.estandarte(c, 8, z1 + 1, 'south', 'red')
        if n == 5:  # torre central e capela
            o.torre(c - 3, z0 + 4, c + 3, z0 + 10, top + 1, 12, s, topo='cone', cor='waxed_oxidized_cut_copper'); o.pendente(c, top + 12, z0 + 7, 2)
            o.corpo(33, 14, 37, 26, 0, 5, s, pedra=True); o.telhado(33, 14, 37, 26, 5, s, 'z'); o.portao(35, 35, 1, 26, 3, s); o.tirantes(33, 14, 37, 26, 5, s, 'x')
        zt = z0 + 3; o.cx(c - 1, 1, zt, c + 1, 1, zt, 'smooth_stone_slab[type=double]'); o.b(c, 2, zt, 'red_nether_brick_stairs[facing=north,half=bottom]'); o.b(c, 3, zt - 1, 'gold_block') if n >= 4 else None; [o.b(c, 3 - k, zt - 1, 'gold_block' if n >= 4 else 'stone_bricks') for k in range(0, 3)]; o.cx(c, 1, zt + 1, c, 1, z1 - 1, 'red_carpet')
    o.posto = (c + 2, 1, 14); _trilha(o, c - 1, (19 if n == 1 else z1 + 1), c + 1, 44)
    # pátio
    o.corpo(8, 23, 16, 31, 0, 4, s); o.telhado(8, 23, 16, 31, 4, s, 'z'); o.tirantes(8, 23, 16, 31, 4, s, 'x'); o.cx(16, 1, 25, 16, 2, 25, 'air') ; o.porta(16, 1, 25, 'east', s); [o.cama(9, 1, z, 'north', 'red') for z in (25, 29)]
    for x, z in ((30, 30), (33, 30)) if n < 5 else ((30, 31),): o.b(x, 1, z, 'hay_block[axis=y]'); o.b(x, 2, z, 'target[power=0]')
    o.cx(28, 0, 34, 30, 0, 36, SEIXO); o.oca(28, 1, 34, 30, 1, 36, 'cobblestone'); o.b(29, 1, 35, 'water[level=0]'); [o.b(x, y, 35, f'{s.mad}_fence') for x in (28, 30) for y in (2, 3)]; o.cx(28, 4, 34, 30, 4, 36, f'{s.telha}_slab[type=bottom]')
    for z in (26, 34): o.poste_luz(c - 3, z, s); o.poste_luz(c + 3, z, s)
    return o

def armazem(n):
    o = Obra('armazem', 'Armazém', n, (25, 21)); s = E[n]; x0, x1 = {1: (8, 16), 2: (6, 18), 3: (4, 20), 4: (4, 20), 5: (2, 22)}[n]; z0, z1 = (7, 15) if n < 3 else (5, 15); h = 5; c = 12
    o.corpo(x0, z0, x1, z1, 0, h, s, pedra=n >= 4, janelas=True); topo = h
    if n >= 4: o.corpo(x0, z0, x1, z1, h, 5, s); topo = 2 * h; o.cx(x0 + 1, h, z0 + 1, x1 - 1, h, z1 - 1, s.piso); o.escadaria(x0 + 1, z1 - 2, 0, h, 'north', s.mad); [o.luz(x, h - 1, (z0 + z1) // 2, True) for x in range(x0 + 4, x1, 4)]
    t = o.telhado(x0, z0, x1, z1, topo, s, 'x'); o.tirantes(x0, z0, x1, z1, topo, s)
    # portão largo de celeiro e doca
    o.cx(c - 2, 1, z1, c + 2, 4, z1, 'air'); [o.cx(X, 1, z1, X, 4, z1, s.poste + '[axis=y]') for X in (c - 2, c + 2)]; o.cx(c - 2, 5, z1, c + 2, 5, z1, s.viga + '[axis=x]')
    for X, f in ((c - 3, 'south'), (c + 3, 'south')): o.cx(X, 1, z1 + 1, X, 3, z1 + 1, f'{s.mad}_trapdoor[facing=south,half=bottom,open=true]')
    o.cx(x0, 0, z1 + 1, x1, 0, z1 + 3, s.base if n > 1 else 'coarse_dirt')
    if n >= 2:  # guindaste na empena da frente
        yb = topo + 3; o.cx(c, yb, z1 - 3, c, yb, z1 + 3, s.viga + '[axis=z]'); 
        for k in range(1, 3): o.b(c, yb - k, z1 + 3, 'iron_chain[axis=y]')
        _barris(o, c, yb - 3, z1 + 3)
        # empena frontal (trapeira) que abriga o guindaste
        o.cx(c - 2, topo + 1, z1 - 1, c + 2, topo + 2, z1, s.muro); o.cx(c - 1, topo + 1, z1 - 3, c + 1, topo + 2, z1 - 1, 'air'); o.cx(c - 1, topo + 1, z1, c + 1, topo + 2, z1, 'air'); o.b(c - 1, topo + 1, z1, f'{s.mad}_fence'); o.b(c, topo + 1, z1, f'{s.mad}_fence'); o.b(c + 1, topo + 1, z1, f'{s.mad}_fence'); [o.cx(X, topo + 1, z1, X, topo + 2, z1, s.poste + '[axis=y]') for X in (c - 2, c + 2)]; o.telhado(c - 2, z1 - 4, c + 2, z1, topo + 2, s, 'z')
        o.b(c, yb, z1 + 1, s.viga + '[axis=z]'); o.b(c, yb, z1 + 2, s.viga + '[axis=z]'); o.b(c, yb, z1 + 3, s.viga + '[axis=z]'); o.b(c, yb, z1, s.viga + '[axis=z]')
    # prateleiras com barris
    for i, x in enumerate(range(x0 + 1, x1, 1)):
        if abs(x - (x0 + 1)) < 1 and n >= 4: continue
        if (x - x0) % 4 == 0: o.cx(x, 1, z0 + 1, x, 3, z0 + 1, s.poste + '[axis=y]')
        else:
            for y in (1, 2, 3): (_barris(o, x, y, z0 + 1, 'south') if acaso(x, y, 0, 5) or y == 1 else o.b(x, y, z0 + 1, 'air'))
    if n >= 4:  # mezanino
        for x in range(x0 + 4, x1 - 1): x % 4 != x0 % 4 and (_barris(o, x, h + 1, z0 + 1), acaso(x, 7, 0, 3) and _barris(o, x, h + 2, z0 + 1))
        for x in (x1 - 3, x1 - 2): o.b(x, h + 1, z0 + 5, 'hay_block[axis=x]')
    if n >= 3:
        for x in list(range(x0 + 3, c - 2)) + list(range(c + 3, x1 - 1)): _barris(o, x, 1, z0 + 5); acaso(x, 2, 1, 3) and _barris(o, x, 2, z0 + 5)
    for x, z, y in ((x0 + 1, z1 + 2, 1), (x0 + 1, z1 + 2, 2), (x0 + 2, z1 + 2, 1), (x1 - 1, z1 + 2, 1)): _barris(o, x, y, z)
    o.b(x1 - 2, 1, z1 + 2, 'hay_block[axis=x]')
    if n == 5:
        for X in (x0, x1): o.torre(X - 2, z1 - 2, X + 2, z1 + 2, 0, topo + 3, s, topo='cone'); o.pendente(X, topo + 2, z1); o.luz(X, 1, z1)
        o.estandarte(c - 3, 4, z1 + 1, 'south', 'yellow'); o.estandarte(c + 3, 4, z1 + 1, 'south', 'yellow')
    o.entrada = (c, 1, z1 + 4); o.posto = (c + 1, 1, z0 + 3); _trilha(o, c - 1, z1 + 4, c + 1, 20); o.poste_luz(c - 4, 20, s); o.poste_luz(c + 4, 20, s); return o

def ferraria(n):
    o = Obra('ferraria', 'Ferraria', n, (19, 19)); s = E[n]; x0, x1, z0, z1 = {1: (5, 13, 6, 12), 2: (4, 12, 5, 13), 3: (4, 12, 5, 13), 4: (3, 11, 4, 12), 5: (3, 11, 4, 12)}[n]; h = 4
    # corpo fechado atrás, oficina aberta na frente
    if n == 1:
        for X in (x0, x1):
            for zz in (z0, z1): o.cx(X, 1, zz, X, 4, zz, 'oak_log[axis=y]')
        o.chao(x0, z0, x1, z1, SEIXO); o.telhado(x0, z0, x1, z1, 4, s, 'x', empena=False); [o.cx(x0, 5, z, x0, 5, z, 'air') for z in range(z0, z1)]; o.cx(x0, 4, z0, x1, 4, z0, 'oak_log[axis=x]'); o.cx(x0, 4, z1, x1, 4, z1, 'oak_log[axis=x]'); fx, fz = x1 - 2, z0 + 1; T = 10; [o.b(x, y, z0, 'oak_planks') for x in range(x0 + 1, x1) for y in (1, 2)]
    else:
        o.corpo(x0, z0, x1, z1, 0, h, s, pedra=True); topo = h
        if n >= 4: o.corpo(x0, z0, x1, z1, h + 1, 4, s); topo = 2 * h + 1; o.cx(x0, h + 1, z0, x1, h + 1, z1, s.piso); o.oca(x0, h + 1, z0, x1, h + 1, z1, PEDRA); o.escadaria(x0 + 1, z1 - 1 if n == 4 else z1 - 2, 0, h + 1, 'north', s.mad); o.cama(x1 - 1, h + 2, z0 + 3, 'north', 'brown'); [o.luz(x0 + 4, h, z0 + k, True) for k in (3, 6)]
        o.telhado(x0, z0, x1, z1, topo, s, 'z'); o.tirantes(x0, z0, x1, z1, topo, s, 'x'); T = topo + {2: 7, 3: 8, 4: 7, 5: 9}[n]
        # alpendre da forja
        X0, X1 = x1, x1 + 5; o.chao(X0 + 1, z0 + 1, X1, z1, s.base); 
        for zz in (z0 + 1, z1): o.cx(X1, 1, zz, X1, 4, zz, s.poste + '[axis=y]')
        o.cx(X1, 4, z0 + 1, X1, 4, z1, s.viga + '[axis=z]')
        for k in range(6): o.cx(X0 + 1 + k, 6 - k // 2, z0, X0 + 1 + k, 6 - k // 2, z1 + 1, f'{s.telha}_slab[type={"top" if k % 2 == 0 else "bottom"}]')
        [o.b(X0 + k, 5, zz, s.muro) for k in (1, 2) for zz in (z0 + 1,)]; o.cx(X0 + 1, 4, z0 + 1, X1, 4, z0 + 1, s.viga + '[axis=x]'); o.cx(X0 + 1, 4, z1, X1, 4, z1, s.viga + '[axis=x]'); o.b(X0 + 1, 5, z1, s.muro); o.b(X0 + 2, 5, z1, s.muro); o.cx(X0 + 3, 5, z0 + 1, X0 + 3, 5, z0 + 1, s.muro); 
        o.cx(X0, 1, z1 - 2, X0, 3, z1 - 2, 'air'); o.porta(x0 + 2 if n < 4 else x0 + 6, 1, z1, 'south', s); fx, fz = X1 - 2, z0 + 1
        o.luz(X1 - 1, 3, z1, True); o.b(X1, 3, z1, s.poste + '[axis=y]')
    # forja: fornalha, chaminé grossa, fogo
    M = 'cobblestone' if n < 3 else 'bricks'
    o.cx(fx - 1, 1, fz - 1, fx + 1, 3, fz, M); o.b(fx, 1, fz, 'blast_furnace[facing=south,lit=true]'); o.b(fx, 2, fz, 'magma_block'); o.cx(fx - 1, 4, fz - 1, fx + 1, 5, fz, M); 
    w = 1 if n >= 4 else 0; o.cx(fx - w, 5, fz - 1, fx + w, T, fz - 1 + w, M); o.cx(fx - 1, 5, fz - 1, fx + 1, 6, fz, M); 
    if n >= 3: o.b(fx - w - 0, T + 1, fz - 1, 'stone_brick_wall') if w else None; o.b(fx + w, T + 1, fz - 1, 'stone_brick_wall') if w else None
    o.b(fx, T + 1, fz - 1, 'campfire[facing=south,lit=true,signal_fire=false]')
    o.b(fx - 2, 1, fz + 2, 'anvil[facing=east]'); o.b(fx, 1, fz + 3, 'water_cauldron[level=3]'); o.b(fx - 2, 1, fz, 'smithing_table'); o.b(fx + 1, 1, fz + 1, 'grindstone[face=floor,facing=west]') if n >= 2 else None
    if n >= 4:  # cuba de fundição
        o.cx(fx - 1, 1, fz + 5, fx + 1, 1, fz + 6, 'polished_blackstone_bricks'); o.b(fx, 1, fz + 5, 'lava_cauldron'); o.b(fx, 1, fz + 6, 'polished_blackstone_brick_stairs[facing=north,half=bottom]')
    if n == 5:
        o.torre(1, 11, 5, 15, 0, 14, s, topo='cone', cor='waxed_exposed_cut_copper'); o.cx(4, 1, 13, 5, 2, 13, 'air'); o.cx(5, 1, 12, 5, 2, 12, 'air'); o.pendente(3, 13, 13); o.luz(3, 1, 14); o.cx(2, 5, 12, 4, 5, 14, s.piso); o.pendente(3, 4, 12)
        o.estandarte(3, 8, 16, 'south', 'orange')
    o.b(x0 + 1 if n < 4 else x1 - 1, 1, z0 + 1, 'crafting_table'); n > 1 and _barris(o, x0 + 2 if n < 4 else x1 - 2, 1, z0 + 1)
    o.posto = (fx - 2 if n > 1 else fx - 3, 1, fz + 3); zf = z1 + 1; o.entrada = (fx - 1, 1, zf + 2); _trilha(o, fx - 2, zf, fx, 18); o.poste_luz(fx + 2 if n > 1 else 14, 17, s)
    o.b(x0 if n < 5 else 8, 1, zf, 'iron_block' if n == 5 else 'coal_block'); return o

def serraria(n):
    o = Obra('serraria', 'Serraria', n, (27, 19)); s = E[n]; x0, x1 = {1: (8, 16), 2: (6, 18), 3: (6, 18), 4: (6, 22), 5: (6, 22)}[n]; z0, z1 = 5, 13; h = 5; o.chao(x0, z0, x1, z1, ['coarse_dirt', 'spruce_planks'] if n == 1 else s.piso if n < 4 else ['spruce_planks']); M = s.poste + '[axis=y]'
    for x in range(x0, x1 + 1, 4):
        for z in (z0, z1): o.b(x, 0, z, s.base); o.cx(x, 1, z, x, h, z, M); o.b(x, 1, z, s.base) if n >= 2 else None
    for z in (z0, z1): o.cx(x0, h, z, x1, h, z, s.viga + '[axis=x]')
    for x in (x0, x1): o.cx(x, h, z0 + 1, x, h, z1 - 1, s.viga + '[axis=z]'); o.cx(x, 1, z0 + 4, x, h, z0 + 4, M)
    # mãos-francesas
    for x in range(x0, x1 + 1, 4):
        for z in (z0, z1):
            for f, dx in (('west', -1), ('east', 1)):
                if x0 < x + dx < x1: o.b(x + dx, h - 1, z, f'{s.mad}_stairs[facing={OPOSTO[f]},half=top]')
    o.cx(x0, 1, z0, x1, 2, z0, s.muro) if n < 4 else o.cx(x0, 1, z0, x1, h, z0, s.base); t = o.telhado(x0, z0, x1, z1, h, s, 'x'); o.tirantes(x0, z0, x1, z1, h, s)
    # bancada com lâmina
    cx = (x0 + x1) // 2; o.cx(cx - 3, 1, 9, cx + 3, 1, 9, f'{s.mad}_slab[type=top]'); [o.b(X, 1, 9, 'spruce_log[axis=y]') for X in (cx - 3, cx + 3)]; o.b(cx, 1, 9, 'stonecutter[facing=south]'); o.tora(cx + 1, 2, 9, 3, 'x', 'oak_log'); o.tora(cx - 3, 2, 9, 2, 'x', 'stripped_oak_log')
    # pilhas de toras
    for base, m in ((x0 - 5 if n < 4 else 0, 'oak_log'),):
        for y, a, b in ((1, 0, 3), (2, 0, 2), (3, 1, 1)):
            for k in range(a, b + 1): o.tora(max(0, base) + k, y, 5, 5, 'z', m if (k + y) % 2 else 'spruce_log')
    for y in (1, 2, 3 if n > 2 else 2): o.cx(x1 - 4, y, z1 + 2, x1 - 1, y, z1 + 3, 'oak_planks' if y % 2 else 'spruce_planks')
    if n >= 3:  # roda-d'água na lateral leste
        X = x1 + 2; r = 4 if n < 5 else 5; cy, cz = 5 if n < 5 else 6, 9
        o.cx(X - 1, -1, cz - 7, X + 1, -1, cz + 7, 'cobblestone'); o.cx(X, 0, cz - 7, X, 0, cz + 7, 'water[level=0]'); [o.cx(k, 0, cz - 8, k, 0, cz + 8, SEIXO) for k in (X - 1, X + 1)]; o.b(X, 0, cz - 8, 'cobblestone'); o.b(X, 0, cz + 8, 'cobblestone')
        for i in range(-r, r + 1):
            for j in range(-r, r + 1):
                d = math.hypot(i, j)
                if r - .6 <= d < r + .5: o.b(X, cy + j, cz + i, 'spruce_planks' if (i + j) % 2 else 'stripped_spruce_log[axis=x]')
                elif d < r and (i == 0 or j == 0): o.b(X, cy + j, cz + i, 'spruce_fence') if d else None
                elif d < r and abs(i) == abs(j) and n >= 4: o.b(X, cy + j, cz + i, 'spruce_planks')
        o.cx(x1 - 3, cy, cz, X + 1, cy, cz, 'dark_oak_log[axis=x]'); o.cx(X + 1, 1, cz, X + 1, cy - 1, cz, 'spruce_fence' if n < 4 else 'stone_brick_wall'); o.b(X + 1, 0, cz, 'cobblestone'); n >= 5 and o.cx(x1, h, cz, x1, cy, cz, M)
    if n >= 4:  # casa do mestre na ponta oeste
        o.corpo(x0, z0, x0 + 4, z1, 0, h, s, pedra=True); o.porta(x0 + 4, 1, z0 + 6, 'east', s); o.luz(x0 + 2, h - 1, 9, True); o.b(x0 + 2, h, 9, s.viga + '[axis=x]'); o.b(x0 + 1, h, 9, s.viga + '[axis=x]'); o.b(x0 + 3, h, 9, s.viga + '[axis=x]'); o.cama(x0 + 1, 1, z0 + 2, 'north', 'green'); o.b(x0 + 3, 1, z0 + 1, 'crafting_table'); o.entrada = None
    if n == 5: o.torre(x0 - 1, z0 - 1, x0 + 3, z0 + 3, h + 1, 8, s, topo='cone'); o.cx(x0 - 1, 1, z0 - 1, x0 + 3, h, z0 - 1, PEDRA); o.cx(x0 - 1, 1, z0 - 1, x0 - 1, h, z0 + 3, PEDRA); o.pendente(x0 + 1, h + 8, z0 + 1)
    o.b(cx - 4, 1, 7, 'chest[facing=south,type=single]') if n < 4 else None; o.posto = (cx, 1, 11); o.entrada = (cx, 1, 16); _trilha(o, cx - 1, 14, cx + 1, 18); o.poste_luz(cx - 3, 17, s); return o

def fazenda(n):
    o = Obra('fazenda', 'Fazenda', n, (31, 31)); s = E[n]; P = {1: ['wheat'], 2: ['wheat', 'carrots'], 3: ['wheat', 'carrots', 'potatoes'], 4: ['wheat', 'carrots', 'potatoes', 'beetroots'], 5: ['wheat', 'carrots', 'potatoes', 'beetroots', 'wheat', 'wheat']}[n]
    idade = lambda k: 3 if k == 'beetroots' else 7; X = {1: [(2, 18, 14, 28)], 2: [(2, 18, 14, 28), (17, 18, 28, 28)], 3: [(2, 18, 14, 28), (17, 18, 28, 28), (18, 6, 28, 14)]}[min(n, 3)]
    for i, (a, b, c, d) in enumerate(X):
        o.cerca(a, b, c, d, 1, f'{s.mad}_fence', vao=[(a + 6 if i == 0 else a + 5, b if i < 2 else d)]); gx = a + (6 if i == 0 else 5); gz = b if i < 2 else d; o.b(gx, 1, gz, f'{s.mad}_fence_gate[facing=south,in_wall=false,open=false]'); mz = (b + d) // 2
        for x in range(a, c + 1):
            for z in range(b, d + 1):
                if x in (a, c) or z in (b, d): o.b(x, 0, z, 'grass_block[snowy=false]' if n < 4 else SEIXO); continue
                if z == mz: o.b(x, 0, z, 'water[level=0]' if (x - gx) else 'spruce_planks'); o.b(x, -1, z, 'dirt'); continue
                if x == gx: o.b(x, 0, z, 'dirt_path'); continue
                o.b(x, 0, z, 'farmland[moisture=7]'); q = P[(i * 2 + (z > mz) + (2 if x > gx and n >= 4 else 0)) % len(P)]; o.b(x, 1, z, f'{q}[age={idade(q)}]')
        for x, z in ((a, b), (c, d), (a, d), (c, b)): o.b(x, 2, z, 'lantern[hanging=false]')
    o.b(8, 1, 21, 'spruce_fence'); o.b(8, 2, 21, 'hay_block[axis=y]'); o.b(8, 3, 21, 'carved_pumpkin[facing=south]')  # espantalho
    # celeiro
    x0, x1, z0, z1 = {1: (4, 12, 6, 12), 2: (4, 12, 4, 12), 3: (3, 15, 4, 12), 4: (3, 15, 4, 12), 5: (3, 15, 4, 12)}[n]; h = 4 if n < 4 else 5; sc = Estilo(**{**s.__dict__, 'muro': ['oak_planks'] if n == 1 else ['mangrove_planks'], 'poste': 'stripped_birch_log' if n >= 3 else s.poste, 'viga': 'stripped_birch_log' if n >= 3 else s.viga}); o.corpo(x0, z0, x1, z1, 0, h, sc); mx = (x0 + x1) // 2
    if n < 3: o.telhado(x0, z0, x1, z1, h, sc, 'z')
    else:  # telhado de mansarda, típico de celeiro
        i = 0; a, b, y = x0 - 1, x1 + 1, h
        for passo_, sobe in ((3, 2), (9, 1)):
            for _ in range(passo_):
                if a > b: break
                for z in range(z0 - 1, z1 + 2):
                    m = sc.borda if z in (z0 - 1, z1 + 1) else sc.telha
                    if a == b: o.b(a, y, z, f'{m}_slab[type=bottom]')
                    else:
                        for X_, f in ((a, 'east'), (b, 'west')): o.b(X_, y, z, f'{m}_stairs[facing={f},half=bottom]'); sobe == 2 and o.b(X_, y + 1, z, cheio(m))
                    if z0 <= z <= z1 and a > x0 - 1:
                        for yy in range(y, y + sobe):
                            for x in range(a + 1, b): o.b(x, yy, z, sc.muro if z in (z0, z1) else 'air')
                if a == x0 - 1 and sobe == 2:
                    for z in range(z0, z1 + 1): [o.b(x, y + 1, z, sc.muro if z in (z0, z1) else 'air') for x in range(a + 1, b)]
                y += sobe; a += 1; b -= 1
        o.cx(mx - 1, h + 2, z1, mx + 1, h + 4, z1, 'air'); o.cx(mx - 1, h + 2, z1, mx + 1, h + 2, z1, f'{s.mad}_fence'); o.cx(x0 + 1, h + 1, z0 + 1, x1 - 1, h + 1, z0 + 4, 'oak_planks'); o.cx(x0 + 1, h + 2, z0 + 1, x1 - 1, h + 3, z0 + 2, 'hay_block[axis=x]')
    o.tirantes(x0, z0, x1, z1, h, sc); o.cx(mx - 1, 1, z1, mx + 1, 3, z1, 'air')
    for X_ in (mx - 2, mx + 2): o.cx(X_, 1, z1 + 1, X_, 3, z1 + 1, 'birch_trapdoor[facing=south,half=bottom,open=true]')
    for k in range(3): o.b(x0 + 1, 1 + k % 2, z0 + 1 + k // 2, 'hay_block[axis=z]')
    o.b(x1 - 1, 1, z0 + 1, 'composter[level=8]'); o.cx(x1 - 1, 1, z0 + 3, x1 - 1, 1, z1 - 2, f'{s.mad}_fence'); _barris(o, x1 - 1, 1, z1 - 1)
    if n >= 3 : # silo
        sx, sz = 20, 2; 
        for y in range(1, 9 + n):
            for a, b in ((0, -2), (0, 2), (-2, 0), (2, 0), (1, -2), (-1, -2), (1, 2), (-1, 2), (2, 1), (2, -1), (-2, 1), (-2, -1)): o.b(sx + a, y, sz + b, 'waxed_weathered_cut_copper' if y % 4 == 0 else 'birch_planks')
        o.cx(sx - 1, 1, sz - 1, sx + 1, 5, sz + 1, 'hay_block[axis=y]'); o.cone(sx - 2, sz - 2, sx + 2, sz + 2, 9 + n, 'waxed_weathered_cut_copper', 0, ['lightning_rod[facing=up]'])
    if n >= 4:  # moinho de vento
        bx, bz = 26, 3; H = 12 if n == 4 else 15
        for y in range(1, H + 1):
            r = 3 if y <= H // 2 else 2
            for a in range(-r, r + 1):
                for b in range(-r, r + 1):
                    if max(abs(a), abs(b)) == r and abs(a) + abs(b) < 2 * r: o.b(bx + a, y, bz + b, (PEDRA if y <= 4 else s.muro) if abs(a) + abs(b) < 2 * r - 1 or y <= 4 else s.poste)
                    elif max(abs(a), abs(b)) < r: o.b(bx + a, y, bz + b, 'air')
            if y == H // 2: o.cx(bx - 2, y, bz - 2, bx + 2, y, bz + 2, s.piso)
        for a in range(-3, 4):
            for b in range(-3, 4):
                if max(abs(a), abs(b)) == 3 and abs(a) + abs(b) < 6: o.b(bx + a, H // 2 + 1, bz + b, f'{s.telha}_slab[type=bottom]')
        o.cx(bx - 2, 0, bz - 2, bx + 2, 0, bz + 2, s.base); o.cone(bx - 2, bz - 2, bx + 2, bz + 2, H + 1, s.telha, 1, [s.mur], 0); o.cx(bx, 1, bz + 3, bx, 2, bz + 3, 'air'); o.pendente(bx, H // 2 - 1, bz); o.cx(bx - 1, H, bz - 1, bx + 1, H, bz + 1, s.piso); o.pendente(bx, H - 1, bz)
        hy, hz = H - 1, bz + 4; o.cx(bx, hy, bz + 2, bx, hy, hz, 'dark_oak_log[axis=z]')
        for dx, dy in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
            for k in range(1, 7 if n == 4 else 8):
                o.b(bx + dx * k, hy + dy * k, hz, 'spruce_planks'); 
                if k < 6: o.b(bx + dx * (k + 1), hy + dy * k, hz, 'white_wool')
        o.d.update({k: 'spruce_planks' for k in ((bx + a, hy + b, hz) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))})
    c = mx; o.entrada = (c, 1, 15); o.posto = (c, 1, z0 + 4); _trilha(o, c - 1, z1 + 1, c + 1, 16); _trilha(o, 1, 16, 29, 16) if n >= 2 else None; o.poste_luz(16, 15, s); return o

def mina(n):
    o = Obra('mina', 'Mina', n, (21, 21)); s = E[n]; c = 10; F = -9; r = 1 if n < 3 else 2; cz = 9; W = 'spruce_log[axis=y]' if n < 4 else 'polished_deepslate'; pp = 'cobblestone' if n < 3 else 'deepslate_bricks'
    # poço com escada e galeria
    for y in range(F, 0): o.oca(c - r - 1, y, cz - r - 1, c + r + 1, y, cz + r + 1, (['stone', 'cobblestone'] if n < 3 else ['deepslate_bricks', 'deepslate_bricks', 'cracked_deepslate_bricks']) ); o.cx(c - r, y, cz - r, c + r, y, cz + r, 'air')
    o.cx(c - r - 1, F - 1, cz - r - 1, c + r + 1, F - 1, cz + r + 1, pp); G = 5; o.cx(c - 2, F - 1, cz + r + 2, c + 2, F - 1, cz + r + 1 + G, pp); o.oca(c - 2, F, cz + r + 1, c + 2, F + 3, cz + r + 1 + G, ['stone', 'cobblestone', 'coal_ore', 'iron_ore', 'stone'] if n < 4 else ['deepslate', 'deepslate_iron_ore', 'deepslate', 'deepslate_gold_ore', 'cobbled_deepslate']); o.cx(c - 2, F + 3, cz + r + 1, c + 2, F + 3, cz + r + 1 + G, 'spruce_planks'); o.cx(c - 1, F, cz + r + 1, c + 1, F + 2, cz + r + G, 'air'); [o.b(c, F, z, 'rail[shape=north_south]') for z in range(cz - r, cz + r + 1 + G)]; o.luz(c, F + 2, cz + r + 3, True)
    for x in (c - 1, c + 1): o.cx(x, F, cz + r + 4, x, F + 2, cz + r + 4, 'spruce_fence')
    # piso e escada
    o.oca(c - r - 1, 0, cz - r - 1, c + r + 1, 0, cz + r + 1, s.base); o.cx(c - r, 0, cz - r, c + r, 0, cz + r, 'air'); o.escada_mao(c - r, cz, F, 0, 'east'); o.b(c - r - 1, 0, cz, s.base) ; o.luz(c + r, F, cz - r)
    o.cerca(c - r - 1, cz - r - 1, c + r + 1, cz + r + 1, 1, f'{s.mad}_fence', vao=[(c - r - 1, cz)])
    for x in range(c - r - 4, c + r + 4):
        for z in range(cz - r - 3, cz + r + 4): (x, 0, z) in o.d or o.b(x, 0, z, ['gravel', 'coarse_dirt', 'cobblestone', 'gravel'] if n < 3 else ['gravel', 'cobblestone', 'andesite'])
    # cavalete
    H = {1: 6, 2: 8, 3: 11, 4: 13, 5: 17}[n]; R = r + 1; M = 'spruce_log' if n < 3 else 'stripped_dark_oak_log' if n < 5 else 'polished_deepslate'; ax = lambda e: f'[axis={e}]' if 'log' in M else ''
    for x in (c - R, c + R):
        for z in (cz - R, cz + R): o.cx(x, 1, z, x, H, z, M + ax('y'))
    for y in range(4, H + 1, 4 if n > 1 else 3):
        for z in (cz - R, cz + R): o.cx(c - R, y, z, c + R, y, z, M + ax('x'))
        for x in (c - R, c + R): o.cx(x, y, cz - R + 1, x, y, cz + R - 1, M + ax('z'))
        if y + 4 <= H:
            for z in (cz - R, cz + R): [o.b(c - R + 1 + k, y + 1 + min(k, 2), z, f'{s.mad}_fence', True) for k in range(0, min(3, 2 * R - 1))]
    o.cx(c - R, H, cz - R, c + R, H, cz + R, s.piso); (o.telhado(c - R, cz - R, c + R, cz + R, H + 3, s, 'x', empena=False) if n < 4 else o.cone(c - R, cz - R, c + R, cz + R, H + 4, s.telha if n < 5 else 'waxed_oxidized_cut_copper', 1, ['lightning_rod[facing=up]']))
    for x in (c - R, c + R):
        for z in (cz - R, cz + R): o.cx(x, H + 1, z, x, H + 3, z, M + ax('y'))
    # tambor e balde
    o.cx(c - R, H + 2, cz, c + R, H + 2, cz, 'dark_oak_log[axis=x]'); [o.b(x, H + k, cz, f'{s.mad}_fence') for x in (c - R, c + R) for k in (1,)]; o.b(c, H, cz, 'air'); [o.b(c, y, cz, 'iron_chain[axis=y]') for y in range(3, H + 2)]; o.b(c, 2, cz, 'barrel[facing=up,open=false]'); o.luz(c + 1, H + 1, cz, True); o.luz(c - R + 1, 3 if n > 1 else 3, cz - R, True); o.b(c - R + 1, 4, cz - R, M + ax('x'))
    # casa de máquinas / escritório
    if n >= 2:
        a, b = {2: (14, 18), 3: (14, 18), 4: (14, 20), 5: (14, 20)}[n]; z0, z1 = {2: (6, 10), 3: (5, 13), 4: (5, 13), 5: (5, 13)}[n]; h = 4; pas = 4 if n < 4 else 3; o.corpo(a, z0, b, z1, 0, h, s, pedra=n >= 3, passo=pas); o.telhado(a, z0, b, z1, h, s, 'z'); o.tirantes(a, z0, b, z1, h, s, 'x'); o.porta(16, 1, z1, 'south', s); o.b(b - 1, 1, z0 + 1, 'furnace[facing=west,lit=true]'); o.chamine(b - 1, z0 + 1, 2, h + 6, 'bricks'); _barris(o, a + 1, 1, z0 + 1); 
        if n >= 4: o.cama(a + 1, 1, z0 + 5, 'north', 'gray'); o.entrada = None
    # trilho e vagonetas
    for z in range(cz + R + 1, 19): o.b(c, 0, z, 'gravel'); o.b(c, 1, z, 'rail[shape=north_south]')
    for i, (x, z) in enumerate(((3, 14), (4, 14), (3, 15), (5, 15), (4, 16), (2, 15), (4, 15))): o.b(x, 1, z, ['coal_ore', 'iron_ore', 'cobblestone'] if n < 4 else ['raw_iron_block', 'coal_block', 'raw_copper_block', 'raw_gold_block']); i in (2, 6) and o.b(x, 2, z, 'cobblestone' if n < 4 else 'raw_iron_block')
    o.cerca(1, 13, 6, 17, 1, s.mur, vao=[(6, 15), (6, 14)])
    if n >= 3: o.b(3, 1, 9, 'grindstone[face=floor,facing=south]'); o.b(3, 1, 7, 'stonecutter[facing=south]')
    if n == 5:
        o.torre(1, 1, 5, 5, 0, 11, s, topo='cone', mat=['deepslate_bricks', 'deepslate_bricks', 'cracked_deepslate_bricks', 'polished_deepslate']); o.pendente(3, 10, 3); o.cx(3, 1, 5, 3, 2, 5, 'air'); o.luz(4, 1, 2); o.escada_mao(2, 3, 1, 11, 'east'); [o.b(1, y, 3, 'deepslate_bricks') for y in range(1, 12)]
        for x, z in ((8 - 1, 16), (13, 16)): o.cx(x, 1, z, x, 3, z, 'polished_deepslate'); o.b(x, 4, z, 'waxed_copper_bulb[lit=true,powered=false]')
    o.posto = (c - R - 1, 1, cz + 1); o.entrada = (c - 2, 1, 19); _trilha(o, c - 2, 18, c - 1, 20); o.poste_luz(c + 2, 18, s); return o

def quartel(n):
    o = Obra('quartel', 'Quartel', n, (29, 25)); s = E[n]; x0, x1, z0, z1 = {1: (3, 11, 4, 12), 2: (3, 15, 4, 12), 3: (3, 19, 4, 12), 4: (3, 19, 4, 12), 5: (3, 19, 4, 12)}[n]; h = 4 if n < 4 else 5
    o.corpo(x0, z0, x1, z1, 0, h, s, pedra=n >= 3); topo = h
    if n >= 4: o.corpo(x0, z0, x1, z1, h, 5, s, pedra=n == 5); topo = h + 5; o.cx(x0 + 1, h, z0 + 1, x1 - 1, h, z1 - 1, s.piso); [o.luz(x, h - 1, 8, True) for x in range(x0 + 4, x1, 4)]; o.escadaria(x0 + 1, z1 - 2, 0, h, 'north', s.mad)
    if n < 5: o.telhado(x0, z0, x1, z1, topo, s, 'x')
    else: o.cx(x0 + 1, topo + 1, z0 + 1, x1 - 1, topo + 1, z1 - 1, s.piso); o.oca(x0, topo + 1, z0, x1, topo + 1, z1, PEDRA); o.ameias(x0, z0, x1, z1, topo + 2); o.cone(x0 + 3, z0 + 3, x1 - 3, z1 - 3, topo + 2, s.telha, 0)
    o.tirantes(x0, z0, x1, z1, topo, s); dx = x0 + 6; o.porta(dx, 1, z1, 'south', s)
    y = 1 if n < 4 else h + 1
    for k, x in enumerate(range(x0 + (1 if n < 4 else 3), x1 - 1, 2)): (x - x0) % 4 == 0 or o.cama(x, y, z0 + 2, 'north', 'red')
    o.b(x1 - 1, 1, z1 - 1, 'smithing_table'); o.b(x1 - 1, 1, z1 - 2, 'anvil[facing=south]'); _barris(o, x1 - 1, 1, z1 - 3)
    # torre de vigia
    if n >= 2:
        a, b = (21, 25) if n >= 3 else (18, 22); T = {2: 9, 3: 11, 4: 14, 5: 17}[n]
        if n == 2:
            for x in (a, b):
                for z in (5, 9): o.cx(x, 1, z, x, T + 3, z, 'spruce_log[axis=y]')
            o.cx(a, T, 5, b, T, 9, 'spruce_planks'); o.cerca(a, 5, b, 9, T + 1, 'spruce_fence'); o.cone(a, 5, b, 9, T + 4, 'spruce'); o.escada_mao(a + 2, 6, 1, T, 'south'); o.cx(a + 2, 1, 5, a + 2, T - 1, 5, 'spruce_planks'); o.luz(a + 3, T + 1, 8); [o.cx(a, y_, 5, b, y_, 5, 'spruce_log[axis=x]') for y_ in (5,)]; o.b(a + 2, 5, 5, 'spruce_planks')
        else: o.torre(a, 4, b, 8, 0, T, s, topo='ameias' if n < 5 else 'cone'); o.escada_mao(a + 1, 6, 1, T, 'east'); [o.b(a, y_, 6, PEDRA) for y_ in range(1, T + 1)]; o.cx(a + 2, 1, 8, a + 2, 2, 8, 'air'); o.pendente(a + 2, T - 1, 6); o.luz(b - 1, 1, 5); n < 5 and o.luz(a + 3, T + 1, 6); o.estandarte(a + 2, T - 2, 9, 'south', 'red')
    # pátio de treino
    a, b, c, d = 2, 15, 26 if n > 1 else 18, 23; g = 8
    for x in range(a, c + 1):
        for z in range(b, d + 1): o.b(x, 0, z, ['coarse_dirt', 'coarse_dirt', 'gravel', 'sand' if n > 2 else 'coarse_dirt'])
    o.cerca(a, b, c, d, 1, f'{s.mad}_fence' if n < 3 else s.mur, vao=[(g, b), (g + 1, b), (g, d), (g + 1, d)])
    for i, x in enumerate(range(12, c - 1, 3)[:n + 1]): o.b(x, 1, 17, 'hay_block[axis=y]'); o.b(x, 2, 17, 'target[power=0]'); 
    for i, z in enumerate((18, 21)[:1 + (n > 2)]): o.b(4, 1, z, 'spruce_fence'); o.b(4, 2, z, 'hay_block[axis=y]'); o.b(4, 3, z, 'carved_pumpkin[facing=east]')
    for x, z in ((a, b), (c, b), (a, d), (c, d)): o.b(x, 2, z, 'lantern[hanging=false]')
    if n >= 2:
        for x in (dx - 2, dx + 2): o.estandarte(x, 3 if n > 2 else 3, z1 + 1, 'south', 'red') if n >= 3 else None
    o.entrada = (g, 1, 24); o.posto = (dx + 2, 1, z1 - 3); _trilha(o, dx - 1, z1 + 1, dx, 14); return o

def posto_subaquatico(n):
    o = Obra('posto_subaquatico', 'Posto subaquático', n, (23, 23)); o.agua = True; c = 11; A = 'water[level=0]'; R = {1: 4, 2: 5, 3: 6, 4: 7, 5: 8}[n]; V = {1: 'glass', 2: 'glass', 3: 'light_blue_stained_glass', 4: 'cyan_stained_glass', 5: 'cyan_stained_glass'}[n]
    for x in range(o.W):
        for z in range(o.D): o.b(x, 0, z, ['sand'] * 9 + ['gravel'])
    nerv = 'dark_prismarine' if n > 1 else 'prismarine'; o.cx(c - 1, 0, c, c + 1, 0, 22, PRISMA)
    for x in range(-R, R + 1):
        for z in range(-R, R + 1):
            if math.hypot(x, z) <= R + .4: o.b(c + x, 0, c + z, 'dark_prismarine' if (x == 0 or z == 0) or abs(math.hypot(x, z) - R) < .7 else PRISMA)
    # cúpula de concha: nervuras de prismarinho e vidro entre elas
    H = R + (1 if n < 4 else 2)
    for y in range(1, H + 1):
        f = max(0, 1 - ((y - 1) / H) ** 2) ** .5 * (R + .3)
        for x in range(-R, R + 1):
            for z in range(-R, R + 1):
                d = math.hypot(x, z); acima = max(0, 1 - (y / H) ** 2) ** .5 * (R + .3)
                if d <= f + .2 and (d > f - .9 or d > acima - .5):
                    m = nerv if (x == 0 or z == 0 or abs(x) == abs(z)) or y in (1,) else (PRISMA if y <= 2 else V); o.b(c + x, y, c + z, m)
                elif d <= f: o.b(c + x, y, c + z, A)
    # entrada: túnel com arco
    e = c + R; L_ = min(22, e + (3 if n > 1 else 1)); o.oca(c - 2, 1, e - 1, c + 2, 3, L_, PRISMA); o.cx(c - 2, 4, e - 1, c + 2, 4, L_, 'dark_prismarine'); o.cx(c - 1, 1, e - 3, c + 1, 3, L_, A); o.b(c - 1, 3, L_, 'prismarine_brick_stairs[facing=west,half=top]'); o.b(c + 1, 3, L_, 'prismarine_brick_stairs[facing=east,half=top]'); [o.b(c + k, 5, L_, 'prismarine_brick_stairs[facing=%s,half=bottom]' % ('east' if k < 0 else 'west')) for k in (-1, 1)]; o.b(c, 5, L_, 'sea_lantern')
    o.b(c, H, c, 'sea_lantern'); topo = H
    if n >= 2:
        for k in range(4 + n): a = 2 * math.pi * k / (4 + n) + .5; x, z = c + round(math.cos(a) * (R - 2)), c + round(math.sin(a) * (R - 2)); o.b(x, 0, z, 'sea_lantern')
        cor = ['tube_coral', 'brain_coral', 'bubble_coral', 'fire_coral', 'horn_coral']
        for i in range(n * 3):
            a = i * 2.399; q = R + 2 + i % 2; x, z = c + round(math.cos(a) * q), c + round(math.sin(a) * q)
            if 0 <= x < 23 and 0 <= z < 23 and abs(x - c) > 3 and not o.g(x, 1, z): k = cor[i % 5]; alt = 1 + i % 3; o.cx(x, 1, z, x, alt, z, k + '_block'); o.b(x, alt + 1, z, k if i % 2 else k + '_fan')
    if n >= 3:  # torres de vigia em espiral
        for X in (c - R - 1, c + R + 1):
            t = {3: 8, 4: 11, 5: 14}[n]; o.cx(X - 1, 1, c - 1, X + 1, t, c + 1, PRISMA); o.cx(X, 1, c, X, t, c, 'dark_prismarine')
            for y in range(1, t + 1): q = [(-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0)][y % 8]; o.b(X + q[0], y, c + q[1], 'dark_prismarine')
            o.cone(X - 1, c - 1, X + 1, c + 1, t + 1, 'dark_prismarine', 1, None); o.b(X, t + 2, c, 'dark_prismarine'); o.b(X, t + 3, c, 'sea_lantern'); o.b(X, t + 4, c, 'prismarine_wall'); o.b(X, 0, c, 'dark_prismarine')
    if n >= 4:  # coroa de tridente
        o.cx(c - 1, H, c - 1, c + 1, H, c + 1, 'dark_prismarine'); o.b(c, H, c, 'sea_lantern'); o.cx(c, H + 1, c, c, H + 5, c, 'prismarine_wall'); o.cx(c - 2, H + 3, c, c + 2, H + 3, c, 'dark_prismarine'); [o.cx(c + k, H + 4, c, c + k, H + 5, c, 'gold_block' if n == 5 else 'dark_prismarine') for k in (-2, 2)]; o.b(c, H + 6, c, 'gold_block' if n == 5 else 'sea_lantern')
    if n == 5:  # altar com conduíte ativo por moldura
        o.b(c, 1, c - 3, 'dark_prismarine'); o.b(c, 2, c - 3, 'prismarine_wall'); o.b(c, 3, c - 3, 'conduit')
        for k in range(0, 23, 5): (o.g(0, 1, k) or o.cx(0, 1, k, 0, 2, k, 'prismarine_wall'), o.b(0, 3, k, 'sea_lantern')); o.cx(22, 1, k, 22, 2, k, 'prismarine_wall'); o.b(22, 3, k, 'sea_lantern')
    o.b(c - 2, 1, c - 2, 'barrel[facing=up,open=false]'); o.b(c + 2, 1, c - 2, 'smithing_table') ; o.b(c - 3 if n > 1 else c - 2, 1, c + 1, 'sea_pickle[pickles=3]')
    o.entrada = (c, 1, L_ + 1); o.posto = (c, 1, c - 1); return o

PREDIOS = [prefeitura, castelo, armazem, ferraria, serraria, fazenda, mina, quartel, residencia, posto_subaquatico]
