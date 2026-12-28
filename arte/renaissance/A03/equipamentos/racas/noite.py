"""Elfo sombrio, morto-vivo, licantropo e vampiro: crepúsculo, sepulcro, luar e sangue."""
from base import *

# ------------------------------------------------------------ elfo sombrio: aço violeta, espinhos e lua negra
def elfo_sombrio_1():
    m = modelo('elfo_sombrio', 1, 'Adaga do Crepúsculo', 'adaga', 'stone_sword')
    m.grupo('cabo'); cabo(m, -5, 4, 'pano_negro:cinta'); m.losango('pomo', (8, -6, 8), 2.6, 2.2, 'crepusculo')
    m.grupo('guarda'); P = arco(8, 8.4, 5, 205, 335, 4); m.curva('lua', P, [1.4, 2, 2, 1.4], [2, 2.4, 2.4, 2], 'crepusculo', sobra=.35)
    m.grupo('lamina'); lamina_curva(m, 'lamina', [(7.4, 4.6), (7.2, 9), (8.4, 13.4), (10.6, 17)], [3.4, 3.8, 3], 'crepusculo', prof=1.5); m.segmento('veio', (7.2, 5.6), (7.2, 9.6), 1, 1.9, 'violeta:chapado@2'); m.cx('entalhe', (5.2, 7, 8), (1.8, 1.8, 1.2), 'crepusculo:metal@3.4', (0, 0, 45))
    m.losango('gema', (8, 3.8, 8), 2, 3.4, 'violeta', brilho=6)
    return m

def elfo_sombrio_2():
    m = modelo('elfo_sombrio', 2, 'Adaga do Crepúsculo II', 'adaga', 'iron_sword')
    m.grupo('cabo'); cabo(m, -6, 4, 'pano_negro:cinta', aneis=(-5.6, 0), mat_anel='crepusculo'); espinho(m, 'pomo', (8, -5.6), (9.6, -10), 2.2, 2, 'crepusculo')
    m.grupo('guarda')
    for l in (-1, 1): espinho(m, 'espinho', (8 + l, 4), (8 + l * 5.4, 1.4), 1.8, 2, 'crepusculo', sem_id='es'); m.curva('asa', [(8 + l * 1.4, 5), (8 + l * 4.4, 6), (8 + l * 5, 9.4)], [1.8, 1.2], [2.2, 1.6], 'crepusculo', sobra=.3, sem_id='as')
    joia(m, (8, 4.6, 8), 3, 'crepusculo', 'violeta', 3.4, brilho=8)
    m.grupo('lamina'); P = [(8, 5), (9.4, 9), (7, 13.4), (9, 17.6), (8, 22.6)]
    for i, (a, b) in enumerate(zip(P, P[1:])): w = (4.4, 4, 3.6, 2.4)[i]; m.segmento(f'onda_{i + 1}', a, b, w, 1.4 - .04 * (i % 2), 'crepusculo', sobra=.6); m.segmento(f'veio_{i + 1}', a, b, 1, 1.9 - .04 * (i % 2), 'violeta:chapado@3', sobra=.1, brilho=8)
    m.losango('ponta', (8, 22.8, 8), 1.7, 1, 'crepusculo:ponta@4')
    return m

def elfo_sombrio_3():
    m = modelo('elfo_sombrio', 3, 'Adaga do Crepúsculo III', 'adaga', 'diamond_sword')
    m.grupo('cabo'); cabo(m, -7, 4, 'pano_negro:cinta', aneis=(-6.6, -1.4), mat_anel='prata'); roda(m, 'lua_pomo', 8, -9.6, 2.6, 1.3, 1.8, 'crepusculo', 8, 22.5); m.losango('lua_gema', (8, -9.6, 8), 2.6, 1.2, 'violeta', brilho=11)
    m.grupo('guarda')
    for l in (-1, 1):
        for a, c, w in ((-28, 7, 1.8), (6, 8.6, 2), (40, 7.4, 1.8)): r = math.radians(a); espinho(m, f'pata_{a}', (8 + l, 4.6), (8 + l * (1 + math.cos(r) * c), 4.6 + math.sin(r) * c), w, 1.9, 'crepusculo', sem_id=f'pt{a}')
    joia(m, (8, 4.6, 8), 4, 'prata', 'violeta', 4, brilho=12)
    m.grupo('laminas')
    for l in (-1, 1): lamina_curva(m, 'presa_' + ('e' if l < 0 else 'd'), [(8 + l * 1.4, 6), (8 + l * 3.4, 11), (8 + l * 3.6, 17), (8 + l * 1.6, 23 if l > 0 else 20.4)], [2.6, 2.6, 1.9], 'crepusculo', 'prata:metal@4.2', lado=l, prof=1.5)
    m.caixa('nucleo', (7.3, 6, 7.5), (8.7, 19.4, 8.5), 'violeta:fluxo@3', brilho=13); m.losango('nucleo_ponta', (8, 19.6, 8), 1.5, .9, 'violeta:gema@4', brilho=13)
    for y in (9, 13.4): m.caixa('ponte', (5.4, y, 7.6), (10.6, y + 1, 8.4), 'crepusculo:metal@2', sem_id=f'po{y}')
    return m

# ------------------------------------------------------------ morto-vivo: foice de coveiro, espinha e caveira
def morto_vivo_1():
    m = modelo('morto_vivo', 1, 'Foice das Criptas', 'machado', 'stone_hoe', virada=True)
    m.grupo('cabo'); m.curva('haste', [(9, -14), (8, -4), (7.4, 8), (8, 21)], 2.2, 2.2, 'ancestral', sobra=.5); m.segmento('pega', (8, 3), (4.6, 4), 1.8, 1.8, 'ancestral'); corda(m, -7, -1, 3, 'pano_negro:cinta')
    m.grupo('lamina'); m.caixa('encaixe', (6.2, 18.6, 6.2), (9.8, 22.4, 9.8), 'sepulcro'); lamina_curva(m, 'foice', [(8.6, 21), (13, 21.6), (17, 19.4), (19.8, 15.4)], [3.4, 3, 2], 'sucata', 'sepulcro:metal@4', prof=1.4)
    m.segmento('esporao', (7, 20.6), (4.4, 21.6), 2, 1.8, 'sepulcro')
    return m

def _espinha(m, pts):
    for i, (x, y) in enumerate(pts):
        m.cx('vertebra', (x, y, 8), (3, 2.2, 3), 'osso', sem_id='vt')
        if i % 2: m.cx('apofise', (x - 2, y, 8), (1.8, 1, 1.2), 'osso', (0, 0, 20), sem_id='ap')

def morto_vivo_2():
    m = modelo('morto_vivo', 2, 'Foice das Criptas II', 'machado', 'iron_hoe', virada=True)
    m.grupo('cabo'); m.segmento('medula', (8, -13), (8, 21), 1.6, 1.6, 'sepulcro'); _espinha(m, [(8, y) for y in range(5, 21, 3)]); m.caixa('punho', (6.6, -10, 6.6), (9.4, 2.4, 9.4), 'pano_negro:cinta'); m.cx('conteira', (8, -13, 8), (3.4, 3, 3.4), 'osso')
    m.grupo('costelas')
    for i, y in enumerate((10, 14, 18)): m.curva('costela', [(7, y), (4, y + .6), (3.4, y - 2.6 + i * .4)], [1.2, .9], [1.4, 1], 'osso', sobra=.2, sem_id=f'co{i}')
    m.grupo('lamina'); m.cx('junta', (8, 22, 8), (4.6, 4, 4.2), 'osso'); lamina_curva(m, 'foice', [(9, 23.4), (13.6, 24), (18, 21.8), (20.8, 17.4), (21.6, 13)], [4, 3.8, 3, 1.8], 'osso', 'osso:metal@4.8', prof=1.6)
    for x, y in ((12, 26), (16.4, 25)): m.cx('farpa', (x, y, 8), (1.8, 1.8, 1.2), 'osso:metal@4', (0, 0, 40), sem_id='fa')
    return m

def morto_vivo_3():
    m = modelo('morto_vivo', 3, 'Foice das Criptas III', 'machado', 'diamond_hoe', esc3=.58, virada=True)
    m.grupo('cabo'); m.segmento('haste', (8, -14), (8, 19), 2.4, 2.4, 'sepulcro'); m.caixa('punho', (6.5, -9, 6.5), (9.5, 1, 9.5), 'pano_negro:cinta')
    for y in (-10, 1, 9): anel(m, y, 4, 4, 'osso', 1.4, nome='virola')
    espinho(m, 'conteira', (8, -13), (8, -15.6), 2.6, 2.4, 'osso')
    m.segmento('veio', (8, 3), (8, 8.4), 1, 2.9, 'ectoplasma:chapado@4', brilho=12)
    m.grupo('cranio'); caveira(m, (8, 20.4, 9), 1, 'osso', 'ectoplasma', 13); m.caixa('capuz', (4.4, 17, 5), (11.6, 24.4, 8.6), 'pano_negro'); m.caixa('capuz_topo', (4.8, 23, 5.4), (11.2, 25, 12.2), 'pano_negro')
    m.grupo('lamina'); lamina_curva(m, 'foice', [(11, 23), (15.6, 24.6), (20, 23), (23.2, 18.6), (24.2, 13)], [4.6, 4.4, 3.6, 2.2], 'sepulcro', 'ectoplasma:metal@4', prof=1.7, brilho_fio=12)
    lamina_curva(m, 'contra', [(5, 23), (1.4, 24.6), (-1.6, 23)], [2.8, 1.8], 'sepulcro', 'ectoplasma:metal@4', lado=-1, prof=1.5, brilho_fio=12)
    m.grupo('corrente')
    for i, y in enumerate((16.4, 14.4, 12.4)): m.cx('elo', (10.4, y, 8), (1.6, 2.4, .8) if i % 2 else (.8, 2.4, 1.6), 'sepulcro:metal@3.6', sem_id=f'e{i % 2}')
    m.caixa('gancho', (9, 16.4, 7.5), (11, 17.6, 8.5), 'sepulcro')
    return m

# ------------------------------------------------------------ licantropo: manopla de garras e lua
def _talao(m, nome, x, y, alt, abre, w, mat, fio, brilho=0):
    """Um talão: base larga, dorso curvo e ponta em gancho para a direita. Triangular, para não ler como dedo."""
    P = [(x, y), (x + abre * .7 - 1.2, y + alt * .4), (x + abre - .6, y + alt * .74), (x + abre + 2.4, y + alt)]
    lamina_curva(m, nome, P, [w, w * .78, w * .46], mat, fio, prof=1.8, brilho_fio=brilho, sobra=.35)

def licantropo_1():
    m = modelo('licantropo', 1, 'Garra da Lua', 'adaga', 'stone_sword', esc3=.56)
    m.grupo('punho'); cabo(m, -6, 4, 'couro:cinta', 2.6, 2.6); m.caixa('barra', (1.4, 4, 6.6), (14.6, 6.8, 9.4), 'carvalho')
    for x in (1.6, 14.4): m.segmento('correia', (8, -3.4), (x, 4.6), 1.4, 2, 'couro', sem_id=f'cr{x}')
    m.caixa('pele', (5, 2.4, 6), (11, 5, 10), 'pelo')
    m.grupo('garras')
    for i, (x, h) in enumerate(((3, 11), (7.6, 13), (12.2, 11))): _talao(m, f'garra_{i + 1}', x, 6.4, h, .8, 3, 'osso', 'osso:metal@4.8'); m.caixa(f'amarra_{i + 1}', (x - 1.9, 4.6, 6.2), (x + 1.9, 6.2, 9.8), 'pano_cru:cinta', sem_id='am')
    return m

def licantropo_2():
    m = modelo('licantropo', 2, 'Garra da Lua II', 'adaga', 'iron_sword', esc3=.56)
    m.grupo('punho'); cabo(m, -7, 4, 'pano_negro:cinta', 2.4, 2.4, aneis=(-6.6,), mat_anel='luar'); m.caixa('pele', (4, .6, 5.6), (12, 4.4, 10.4), 'pelo')
    m.caixa('barra', (.8, 4, 6.2), (15.2, 7.4, 9.8), 'luar'); joia(m, (8, 5.6, 9.4), 3, 'prata', 'fatuo', 2.6, brilho=8)
    m.grupo('garras')
    for i, (x, h) in enumerate(((2.6, 14), (7.4, 17), (12.2, 14))): _talao(m, f'garra_{i + 1}', x, 7, h, .8, 3.4, 'luar', 'prata:metal@4.6')
    for l in (-1, 1): espinho(m, 'espora', (8 + l * 6.8, 5.2), (8 + l * 10, 1.6), 2, 2, 'luar', sem_id='es')
    return m

def licantropo_3():
    m = modelo('licantropo', 3, 'Garra da Lua III', 'adaga', 'diamond_sword', esc3=.58)
    m.grupo('punho'); cabo(m, -8, 4, 'pano_negro:cinta', 2.4, 2.4, aneis=(-7.6, -3), mat_anel='prata'); m.losango('pomo', (8, -9, 8), 2.6, 2.4, 'fatuo', brilho=10)
    m.grupo('lua'); m.curva('crescente', arco(8, 11, 10, 192, 348, 8), [1.6, 2.4, 3, 3.4, 3.4, 3, 2.4, 1.6], [1.6, 1.8, 2, 2.2, 2.2, 2, 1.8, 1.6], 'luar', sobra=.5); m.curva('crescente_fio', arco(8, 11, 11.8, 200, 340, 8), 1.2, 1.1, 'fatuo:metal@4', sobra=.4, brilho=12)
    m.grupo('lobo'); m.caixa('cabeca', (4.6, .6, 8.2), (11.4, 6.4, 11), 'abissal', px={'south': (['.......', '.f...f.', '.ff.ff.', '.......', '.......'], {'f': ('fatuo', 5)})}); m.caixa('focinho', (6.4, .2, 10.6), (9.6, 3.4, 13.4), 'abissal:metal@3.4', px={'south': (['nnn', '...', 'd.d'], {'n': ('vazio', 0), 'd': ('osso', 5)})})
    for l in (-1, 1): m.cx('orelha', (8 + l * 2.6, 7.4, 9.4), (2.2, 3.2, 1.6), 'abissal', (0, 0, -l * 10), sem_id='or'); m.caixa('juba', (8 + l * 4.2 - 1.2, -.8, 7), (8 + l * 4.2 + 1.2, 5, 9.6), 'pelo', sem_id='ju')
    m.grupo('garras')
    for i, (x, h) in enumerate(((2.8, 16), (7.4, 21), (12, 16))): _talao(m, f'garra_{i + 1}', x, 4, h, .8, 3.6, 'luar', 'fatuo:metal@4.4', 12)
    return m

# ------------------------------------------------------------ vampiro: aço negro, asas de morcego e sangue
def _asa_morcego(m, l, y, esc=1.0, mat='pano_negro', osso='sepulcro'):
    m.curva('braco', [(8 + l * 1.4, y), (8 + l * 4 * esc, y + 2.6 * esc), (8 + l * 8 * esc, y + 1.4 * esc)], [1.5, 1.2], [1.8, 1.4], osso, sobra=.3, sem_id='br')
    w = round(7 * esc); h = round(5 * esc); L = []
    for j in range(h):
        k = (j * 3) // max(1, h); L.append(''.join('3' if (i % 3 != 1 or j < h - 1 - (i // 3) % 2) and i < w - j * .8 else ' ' for i in range(w)))
    L = [r.replace('3', '3', 1) for r in L]; a = 8 + l * 1.2; b = a + l * w
    m.caixa('membrana', (min(a, b), y + 2 * esc - h, 8), (max(a, b), y + 2 * esc, 8), mat, vazado=True, sem_id='mb', px={'south': ([r if l > 0 else r[::-1] for r in L], {'3': ('sangue', 2)}), 'north': ([r if l < 0 else r[::-1] for r in L], {'3': ('sangue', 2)})})

def vampiro_1():
    m = modelo('vampiro', 1, 'Presas Sanguinárias', 'espada', 'stone_sword')
    m.grupo('cabo'); cabo(m, -9, 1, 'pano_negro:cinta', aneis=(-8.6,), mat_anel='sepulcro'); m.losango('pomo', (8, -10.4, 8), 2.6, 2.4, 'sepulcro')
    m.grupo('guarda'); m.caixa('nucleo', (6, .6, 6.4), (10, 4, 9.6), 'sepulcro')
    for l in (-1, 1): espinho(m, 'asa', (8 + l * 1.6, 2.4), (8 + l * 6.4, 5), 2, 2, 'sepulcro', sem_id='as'); m.segmento('gancho', (8 + l * 4, 3.4), (8 + l * 4.6, 0), 1.2, 1.4, 'sepulcro', sem_id='ga')
    m.losango('gota', (8, 2.2, 8), 2.4, 4, 'sangue', brilho=4)
    m.grupo('lamina'); lamina(m, 3.6, 22, 4, 3, 'aco', canal='sangue:chapado@2', canal_ate=.7, esp=1.4)
    return m

def vampiro_2():
    m = modelo('vampiro', 2, 'Presas Sanguinárias II', 'espada', 'iron_sword')
    m.grupo('cabo'); cabo(m, -10, 1, 'pano_verm:cinta', aneis=(-9.6, -4), mat_anel='sepulcro'); joia(m, (8, -11.6, 8), 3.2, 'sepulcro', 'sangue', 2.6, brilho=6)
    m.grupo('guarda'); m.caixa('nucleo', (5.8, .4, 6), (10.2, 4.6, 10), 'sepulcro')
    for l in (-1, 1): _asa_morcego(m, l, 2.4)
    joia(m, (8, 2.6, 8), 3.4, 'prata', 'sangue', 4.6, brilho=8)
    m.grupo('laminas')
    for l in (-1, 1): lamina_curva(m, 'presa_' + ('e' if l < 0 else 'd'), [(8 + l * 1.3, 4), (8 + l * 2.6, 11), (8 + l * 2.4, 18), (8 + l * .9, 25)], [2.2, 2.2, 1.7], 'aco', lado=l, prof=1.4)
    m.caixa('canal', (7.4, 4, 7.6), (8.6, 13, 8.4), 'sangue:fluxo@3', brilho=8); m.caixa('ponte', (5.6, 13, 7.5), (10.4, 14.2, 8.5), 'sepulcro')
    return m

def vampiro_3():
    m = modelo('vampiro', 3, 'Presas Sanguinárias III', 'espada', 'diamond_sword', esc3=.54)
    m.grupo('cabo'); cabo(m, -11, 1, 'pano_negro:cinta', aneis=(-10.6, -4.6), mat_anel='ouro'); espinho(m, 'pomo', (8, -11), (8, -15.6), 2.4, 2.2, 'sepulcro'); m.losango('pomo_gema', (8, -11.6, 8), 2.6, 3.4, 'sangue', brilho=10)
    m.grupo('morcego'); m.caixa('corpo', (6, -.4, 5.8), (10, 5, 10.2), 'pelo:pelo@1.4'); m.caixa('cabeca', (5.6, 3.6, 6), (10.4, 7.4, 11), 'pelo:pelo@1.8', px={'south': (['.....', 'r...r', '.v.v.'], {'r': ('sangue', 4), 'v': ('osso', 5)})})
    for l in (-1, 1): m.cx('orelha', (8 + l * 1.8, 8.4, 8.8), (1.6, 2.8, 1.2), 'pelo:pelo@1.6', (0, 0, -l * 12), sem_id='or'); _asa_morcego(m, l, 2.6, 1.45)
    m.grupo('laminas')
    for l in (-1, 1): lamina_curva(m, 'presa_' + ('e' if l < 0 else 'd'), [(8 + l * 1.5, 7), (8 + l * 3.2, 13), (8 + l * 3.2, 20), (8 + l * 1.4, 27 if l > 0 else 24.4)], [2.6, 2.8, 2], 'sepulcro', 'sangue:metal@4', lado=l, prof=1.6, brilho_fio=11)
    m.caixa('sangue', (7.2, 7, 7.5), (8.8, 21, 8.5), 'sangue:fluxo@3.4', brilho=12)
    for y in (11, 16): m.caixa('ponte', (5.4, y, 7.4), (10.6, y + 1.2, 8.6), 'ouro', sem_id=f'po{y}')
    m.cx('gota', (8, 21.9, 8), (1.6, 2.6, 1.6), 'sangue', brilho=12)
    return m

ITENS = [elfo_sombrio_1, elfo_sombrio_2, elfo_sombrio_3, morto_vivo_1, morto_vivo_2, morto_vivo_3, licantropo_1, licantropo_2, licantropo_3, vampiro_1, vampiro_2, vampiro_3]
