"""Gnomo, goblin, orc e meio-gigante: engrenagem, sucata, guerra tribal e pedra ancestral."""
from base import *

# ------------------------------------------------------------ gnomo: latão, engrenagens e ametista
def _haste_gnomo(m, y1, punho='couro'):
    m.grupo('haste'); cabo(m, -13, y1, 'cobre', aneis=(-9, 6), mat_anel='latao')
    m.caixa('punho', (6.7, -7, 6.7), (9.3, 4, 9.3), punho); m.caixa('conteira', (6, -15, 6), (10, -12, 10), 'latao')

def gnomo_1():
    m = modelo('gnomo', 1, 'Cetro Telúrico', 'cajado', 'blaze_rod'); _haste_gnomo(m, 13)
    m.grupo('garra'); m.caixa('copo', (5.5, 12, 5.5), (10.5, 14.4, 10.5), 'latao')
    for l in (-1, 1): m.curva('garfo', [(8 + l * 2, 13.4), (8 + l * 4.2, 15.6), (8 + l * 3.4, 19)], [1.6, 1.4], [2, 1.8], 'cobre', sem_id='gf')
    m.grupo('cristal'); m.cx('ametista', (8, 17.6, 8), (3.4, 7.4, 3.4), 'violeta', (0, 45, 0), brilho=6); m.cx('ametista_lasca', (9.6, 16.4, 8.6), (1.8, 4.6, 1.8), 'violeta', (0, 20, -24), brilho=6)
    m.caixa('porca', (9, 8, 7), (11.4, 10, 9), 'latao')
    return m

def gnomo_2():
    m = modelo('gnomo', 2, 'Cetro Telúrico II', 'cajado', 'blaze_rod'); _haste_gnomo(m, 15, 'pano_negro:cinta')
    m.grupo('engrenagem'); roda(m, 'aro', 8, 20, 5, 2, 2.4, 'latao'); dentes(m, 'dente', 8, 20, 6, 2, 2, 'latao:metal@2.4', giro=22.5)
    m.caixa('eixo', (6.6, 13.6, 6.6), (9.4, 16.6, 9.4), 'cobre')
    m.grupo('cristal'); m.losango('ametista', (8, 20, 8), 5, 3.6, 'violeta', brilho=8); m.losango('ametista_face', (8, 20, 8), 3, 4.8, 'violeta:gema@3.6', brilho=8)
    for a in (0, 90, 180, 270):
        with m.giro(0, 0, a, em=(8, 20, 8)): m.caixa('grampo', (7.2, 22.6, 6.4), (8.8, 24.6, 9.6), 'cobre', sem_id='gr')
    m.grupo('valvula'); m.curva('cano', [(9, 6), (11.6, 7), (11.8, 11), (9, 13)], 1.4, 1.4, 'cobre', sobra=.3); m.cx('mostrador', (12, 9, 8), (3, 3, 2.4), 'latao', px={'frente': (['434', '4v4', 'v43'], {'v': ('laca', 3)})})
    return m

def gnomo_3():
    m = modelo('gnomo', 3, 'Cetro Telúrico III', 'cajado', 'blaze_rod'); _haste_gnomo(m, 13, 'pano_negro:cinta')
    m.grupo('esfera'); roda(m, 'aro', 8, 20, 6.6, 1.8, 2.2, 'latao', 10); dentes(m, 'dente', 8, 20, 7.2, 1.8, 1.8, 'cobre:metal@2.6', 10, 18, comp=1.8)
    with m.giro(0, 90, 0, em=(8, 20, 8)): roda(m, 'meridiano', 8, 20, 5, 1.2, 1.4, 'cobre', 8, 22.5)
    m.caixa('base', (5, 11.6, 5), (11, 14.4, 11), 'latao'); m.caixa('eixo', (7, 14, 7), (9, 27, 9), 'cobre')
    m.grupo('geodo')
    for i, (rx, ry, rz, c) in enumerate(((0, 45, 0, 8), (0, 10, 62, 6.4), (0, 60, -58, 6.4), (50, 0, 20, 6), (-50, 20, -14, 6))): m.cx(f'cristal_{i + 1}', (8, 20, 8), (2.6, c, 2.6), 'violeta', (rx, ry, rz), brilho=11)
    m.grupo('pistoes')
    for l in (-1, 1): m.caixa('pistao', (8 + l * 3 - 1, 4, 7), (8 + l * 3 + 1, 10, 9), 'latao', sem_id='pi'); m.caixa('embolo', (8 + l * 3 - .5, 9.6, 7.5), (8 + l * 3 + .5, 12, 8.5), 'aco', sem_id='em'); m.caixa('abraco', (min(8, 8 + l * 3), 5, 7.3), (max(8, 8 + l * 3), 6.4, 8.7), 'cobre', sem_id='ab')
    m.losango('contrapeso', (8, -14.4, 8), 3, 4.6, 'violeta', brilho=6)
    return m

# ------------------------------------------------------------ goblin: sucata amarrada, dentes de serra e veneno
def goblin_1():
    m = modelo('goblin', 1, 'Faca do Trapaceiro', 'adaga', 'stone_sword', virada=True, inclina1=-30)
    m.grupo('cabo'); m.segmento('osso', (7.4, -6), (8, 4.4), 2.4, 2.4, 'osso'); m.cx('no_osso', (6.6, -6.6, 8), (2.2, 2, 2.4), 'osso'); m.cx('no_osso2', (8.6, -6.8, 8), (2, 2, 2.2), 'osso'); corda(m, -2, 3, 3)
    m.grupo('lamina'); m.caixa('chapa', (6.4, 4, 7.3), (11.6, 14.6, 8.7), 'sucata'); m.caixa('fio', (11.4, 4.6, 7.6), (12.6, 14, 8.4), 'aco_velho:metal@4')
    m.cx('canto', (8.4, 15.2, 8), (4, 2.2, 1.3), 'sucata', (0, 0, 14)); m.cx('mordida', (12.2, 10, 8), (1.5, 1.5, 1.7), 'sucata:metal@1', (0, 0, 45))
    for x, y in ((8, 6), (8, 12)): m.cx('rebite', (x, y, 8), (1, 1, 2), 'aco_velho', sem_id='rb')
    m.segmento('arame', (6.4, 4.6), (11, 3), 1, 2.2, 'aco_velho')
    return m

def goblin_2():
    m = modelo('goblin', 2, 'Faca do Trapaceiro II', 'adaga', 'iron_sword', virada=True, inclina1=-30)
    m.grupo('cabo'); cabo(m, -6, 4, 'carvalho'); corda(m, -5, 1, 2.8, 'couro_verde:cinta'); m.cx('argola', (8, -7, 8), (3, 2, 1.6), 'sucata')
    m.grupo('guarda'); m.segmento('garfo', (3.6, 5.6), (11.4, 3.6), 2, 2.8, 'sucata'); m.segmento('garfo_dente', (4, 5.4), (3, 8.4), 1.4, 1.8, 'aco_velho')
    m.grupo('lamina'); P = [(8, 4), (8.6, 10), (8, 15), (6.4, 19)]; lamina_curva(m, 'serra', P, [4, 4, 3], 'aco_velho', prof=1.5)
    for i, (x, y) in enumerate(((11.2, 7), (11.4, 10), (10.9, 13), (9.9, 15.8))): m.cx('dente', (x, y, 8), (1.9, 1.9, 1.1), 'aco_velho:ponta@3.8', (0, 0, 45 + i * 5), eixo=x, sem_id='de')
    m.grupo('frasco'); m.caixa('vidro', (4.4, 7.4, 6.6), (6.8, 12, 9.4), 'veneno', brilho=7); m.caixa('rolha', (4.9, 11.8, 7.1), (6.3, 13.4, 8.9), 'carvalho'); m.caixa('cinta', (4.2, 9, 6.4), (7.6, 10, 9.6), 'couro')
    return m

def goblin_3():
    m = modelo('goblin', 3, 'Faca do Trapaceiro III', 'adaga', 'diamond_sword', virada=True, inclina1=-30)
    m.grupo('cabo'); cabo(m, -7, 4, 'couro_verde:cinta', aneis=(-6.4, -1), mat_anel='ouro'); m.cx('moeda', (8, -8.6, 8), (4, 4, 1.2), 'ouro', (0, 0, 45), px={'frente': (['4554', '5335', '5335', '4554'], {})})
    m.grupo('guarda'); m.caixa('caixa', (5, 3.6, 5.8), (11, 7.4, 10.2), 'sucata'); m.caixa('chapa', (5.8, 4.4, 5.4), (10.2, 6.6, 10.6), 'ouro')
    espinho(m, 'chifre_e', (5.6, 5), (1, 9), 2, 2.2, 'osso'); espinho(m, 'chifre_d', (10.4, 5), (14.4, 2.6), 2, 2.2, 'osso')
    m.grupo('lamina'); P = [(8.6, 7), (10, 12), (9.6, 17), (7.4, 21.6), (4.4, 24.6)]; lamina_curva(m, 'gancho', P, [4.6, 4.6, 4, 2.6], 'sepulcro', 'veneno:metal@4', prof=1.6, brilho_fio=9)
    for i, (x, y) in enumerate(((12.6, 9.4), (13.4, 13), (12.6, 17), (10.4, 20.4))): m.cx('dente', (x, y, 8), (2.2, 2.2, 1), 'sepulcro:metal@3.6', (0, 0, 40 + i * 10), sem_id='de')
    m.grupo('frasco')
    for y, h in ((7.6, 5.4), (13.6, 4)): m.caixa('vidro', (4.4, y, 6.4), (7.4, y + h, 9.6), 'veneno', brilho=10, sem_id=f'v{y}'); m.caixa('tampa', (4.9, y + h - .2, 6.9), (6.9, y + h + 1, 9.1), 'ouro', sem_id=f't{y}')
    m.curva('tubo', [(5.9, 18), (6.6, 20), (8, 20.4)], 1, 1.2, 'cobre', sobra=.2)
    return m

# ------------------------------------------------------------ orc: ferro bruto, presas e pele
def _haste_orc(m, y1, faixa='couro'):
    m.grupo('cabo'); m.segmento('haste', (7.6, -13), (8, y1), 2.8, 2.8, 'carvalho'); m.caixa('punho', (6.2, -10, 6.2), (9.6, 0, 9.8), faixa); m.caixa('virola', (6, 5, 6), (10, 7, 10), 'aco_velho')

def orc_1():
    m = modelo('orc', 1, 'Machado de Guerra do Clã', 'machado', 'stone_axe', virada=True); _haste_orc(m, 22); espinho(m, 'cravo', (7.6, -12.4), (7.6, -15.6), 2.4, 2.4, 'osso')
    m.grupo('cabeca'); m.segmento('lasca', (7, 17.4), (14.4, 18.4), 7, 2.6, 'pedra'); m.segmento('gume_a', (14, 22.6), (16.4, 18), 2.4, 1.6, 'pedra:metal@4'); m.segmento('gume_b', (16.4, 18.4), (13.6, 13), 2.4, 1.6, 'pedra:metal@4'); m.cx('quebra', (12, 21.6, 8), (3, 2, 2.2), 'pedra', (0, 0, 25))
    m.segmento('talao', (7, 18), (3.4, 17), 4, 3, 'pedra')
    m.grupo('amarras')
    for a, b in (((5.6, 14.4), (10.4, 21.4)), ((10.4, 14.4), (5.6, 21.4))): m.segmento('tira', a, b, 1.6, 4, 'pano_cru:cinta', sem_id=f'x{a[0]}')
    m.caixa('pena', (5.4, 7, 8), (8, 13, 8), 'pano_verm', vazado=True, px={'*': ([' 44', '443', '432', '32 ', '2  '], {})})
    return m

def orc_2():
    m = modelo('orc', 2, 'Machado de Guerra do Clã II', 'machado', 'iron_axe', virada=True); _haste_orc(m, 24, 'pano_verm:cinta'); m.caixa('conteira', (5.8, -15, 6), (9.6, -12, 10), 'aco_velho')
    m.grupo('cabeca'); m.caixa('olho', (5.4, 14.6, 5.4), (10.6, 22.6, 10.6), 'ferro'); lamina_machado(m, 1, 9.6, 18.6, 7, 15, 7, 'aco_velho', fio='aco:metal@4', prof=2.6)
    m.grupo('presas')
    for y, d in ((21, 5.4), (16.4, 3.4)): m.curva('presa', [(5.8, y), (2.4, y + .6), (.6, y + d)], [2.6, 1.6], [2.6, 1.6], 'osso', sobra=.3, sem_id=f'pr{y}')
    m.caixa('cinta', (5, 17.8, 5), (11, 19.4, 11), 'couro'); m.losango('lanca', (8, 25, 8), 3, 2, 'aco_velho:ponta@3.2')
    m.caixa('pele', (4.6, 11.4, 5.6), (11.4, 14.8, 10.4), 'pelo')
    return m

def orc_3():
    m = modelo('orc', 3, 'Machado de Guerra do Clã III', 'machado', 'diamond_axe', esc3=.56); _haste_orc(m, 22, 'pano_verm:cinta'); espinho(m, 'cravo', (7.6, -12.4), (7.6, -15.6), 3, 2.6, 'osso'); m.caixa('virola2', (5.8, -12, 5.8), (9.6, -10, 10), 'ferro')
    m.grupo('laminas')
    for l in (-1, 1): lamina_machado(m, l, 8 + l * 3, 19, 6.4, 16, 6.6, 'ferro', fio='sangue:metal@3.6', prof=2.4, nome='gume_' + ('e' if l < 0 else 'd')); m.segmento('veio', (8 + l * 4, 19), (8 + l * 9, 19), 1.2, 2.9, 'brasa:chapado@3', brilho=10, sem_id='ve')
    m.grupo('cranio'); m.caixa('nuca', (5.4, 14, 5.4), (10.6, 23, 10.6), 'ferro'); caveira(m, (8, 20, 10.6), 1, 'osso', 'brasa', 12)
    for l in (-1, 1): m.curva('chifre', [(8 + l * 2.6, 22.4), (8 + l * 5.4, 25), (8 + l * 4.6, 29.4)], [2.4, 1.5], [2.4, 1.5], 'osso', z=9, sobra=.35, sem_id='ch'); m.curva('presa', [(8 + l * 1.8, 16.4), (8 + l * 3, 15), (8 + l * 3.4, 18)], [1.4, 1], [1.6, 1.2], 'osso', z=12.4, sobra=.2, sem_id='ps')
    m.caixa('pele', (4.4, 9.4, 5.2), (11.6, 13.4, 10.8), 'pelo')
    return m

# ------------------------------------------------------------ meio-gigante: tronco, menir e rosto de pedra
def meio_gigante_1():
    m = modelo('meio_gigante', 1, 'Clava dos Antigos', 'martelo', 'wooden_axe')
    m.grupo('tronco'); m.caixa('punho', (6.4, -13, 6.4), (9.6, -1, 9.6), 'casca'); corda(m, -11, -3, 3.8, 'couro'); m.caixa('meio', (5.6, -1.6, 5.6), (10.4, 9, 10.4), 'casca'); m.caixa('cabeca', (4, 8, 4), (12, 25, 12), 'casca'); m.caixa('topo', (4.8, 24.8, 4.8), (11.2, 26, 11.2), 'carvalho:madeira@4')
    m.segmento('galho', (11, 18), (15, 22), 3, 3, 'casca'); m.segmento('galho2', (5, 13), (1.6, 15.4), 2.6, 2.6, 'casca'); m.cx('corte', (15, 22, 8), (2.2, 2, 2.2), 'carvalho:madeira@4', (0, 0, -45))
    m.caixa('cinta', (3.6, 20, 3.6), (12.4, 22, 12.4), 'aco_velho'); m.caixa('cinta2', (3.6, 10.6, 3.6), (12.4, 12.6, 12.4), 'aco_velho')
    m.caixa('no', (6, -14.4, 6), (10, -12.6, 10), 'casca')
    return m

def meio_gigante_2():
    m = modelo('meio_gigante', 2, 'Clava dos Antigos II', 'martelo', 'stone_axe')
    m.grupo('cabo'); m.caixa('haste', (6.4, -13, 6.4), (9.6, 10, 9.6), 'carvalho'); corda(m, -11, -1, 3.8, 'couro'); m.caixa('pomo', (5.4, -15, 5.4), (10.6, -12.4, 10.6), 'pedra')
    m.grupo('menir'); m.caixa('base', (3, 8, 3.6), (13, 15, 12.4), 'pedra'); m.caixa('corpo', (3.6, 14.6, 4.2), (12.4, 23, 11.8), 'pedra'); m.cx('topo', (8, 23.4, 8), (7.4, 4.4, 6.4), 'pedra', (0, 0, -9))
    e = {'frente': (['.ccc.', 'c...c', 'c.c.c', 'c.ccc', 'c....', '.cccc'], {'c': ('basalto', 1)})}; m.caixa('espiral', (5, 15.4, 4), (11, 22.4, 12), 'pedra:chapado@3', px=e)
    for y in (9.6, 12.4): m.caixa('amarra', (2.6, y, 3.2), (13.4, y + 1.6, 12.8), 'pano_cru:cinta', sem_id=f'am{y}')
    m.caixa('musgo', (2.8, 14, 3.4), (6.4, 15.6, 12.6), 'musgo'); m.caixa('musgo2', (8.4, 24.4, 5.4), (11.4, 25.6, 10.6), 'musgo')
    return m

def meio_gigante_3():
    m = modelo('meio_gigante', 3, 'Clava dos Antigos III', 'martelo', 'iron_axe', esc3=.56)
    m.grupo('cabo'); m.caixa('haste', (6.2, -13, 6.2), (9.8, 9, 9.8), 'ancestral'); corda(m, -11, -1, 4, 'couro_verde:cinta')
    for y in (-12.6, 0, 5): anel(m, y, 5, 5, 'ouro', 1.6, nome='virola')
    m.losango('pomo', (8, -13.6, 8), 3.2, 4, 'pedra')
    m.grupo('rosto'); m.caixa('cabeca', (2.4, 8, 2.8), (13.6, 23, 13.2), 'pedra')
    m.caixa('testa', (2, 18.6, 2.4), (14, 23.6, 14.2), 'pedra:pedra@3.4'); m.caixa('nariz', (6.8, 13, 13), (9.2, 19, 15), 'pedra:pedra@3.6'); m.caixa('queixo', (4, 7, 11), (12, 10, 14.2), 'pedra')
    for l in (-1, 1): m.caixa('olho', (8 + l * 3.2 - 1.4, 16.6, 13), (8 + l * 3.2 + 1.4, 18.4, 13.5), 'ectoplasma:chapado@4', brilho=13, sem_id='ol'); m.caixa('orelha', (8 + l * 6.4 - .8, 12, 5.6), (8 + l * 6.4 + .8, 18, 9.4), 'pedra', sem_id='or'); m.caixa('runa', (8 + l * 5.7 - .1, 10, 4), (8 + l * 5.7 + .1, 20, 12), 'pedra', sem_id='ru', px={'lados': (['...c....', '..ccc...', '.c.c.c..', '...c....', '...cc...', '...c....', '..ccc...', '........'], {'c': ('ectoplasma', 4)})})
    m.caixa('boca', (5.4, 10.8, 13), (10.6, 12, 13.3), 'basalto:chapado@0')
    m.grupo('coroa'); m.caixa('musgo', (2.6, 23.4, 3), (13.4, 25, 12.6), 'musgo')
    for x, h in ((4, 27.6), (8, 29.4), (12, 27.6)): m.caixa('pedra_coroa', (x - 1.3, 24, 6.6), (x + 1.3, h, 9.4), 'pedra', sem_id=f'pc{x}')
    folha(m, 3.4, 24.6, 12.4, 20); folha(m, 12.4, 24.6, 12.4, -24, nome='folha2')
    return m

ITENS = [gnomo_1, gnomo_2, gnomo_3, goblin_1, goblin_2, goblin_3, orc_1, orc_2, orc_3, meio_gigante_1, meio_gigante_2, meio_gigante_3]
