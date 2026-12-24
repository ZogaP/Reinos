"""Anões: ferro, bronze, pedra e brasa rúnica. Massas largas, cantos vivos, encaixes de engenharia."""
from ..nucleo import Modelo
from ..componentes import *

def _bico(m, pts, w, prof, mat, z=8):
    """Bico curvo que afina até uma ponta viva: a cunha final fica fora do último segmento."""
    m.curva('bico', pts, w, prof, mat, z=z, sobra=.35)
    (xa, ya), (xb, yb) = pts[-2:]
    g = math.atan2(yb - ya, xb - xa); k = w[-1]
    m.cx('bico_ponta', (xb + math.cos(g) * k * .3, yb + math.sin(g) * k * .34, z), (k / R2, k / R2, prof[-1] - .1), mat + ':ponta@3.6', (0, 0, math.degrees(g) - 45))

RUNA = {'forja': ['3.3', '333', '.3.', '3.3', '3.3'], 'veio': ['3..', '33.', '3.3', '33.', '3..'], 'rocha': ['.3.', '3.3', '.3.', '.3.', '333']}
def _runa(n, r='brasa', t=4): return {'frente': (RUNA[n], {'3': (r, t)})}

def picareta_aprendiz():
    m = Modelo('anao_picareta_martelo_aprendiz', nome='Picareta-Martelo do Aprendiz', raca='anao', familia='picareta_martelo', raridade='comum', base='iron_pickaxe')
    m.grupo('cabo'); cabo(m, -10, 26, 'carvalho')
    m.caixa('punho', (6.5, -9, 6.5), (9.5, -2, 9.5), 'couro')
    m.caixa('base', (6.5, -11, 6.5), (9.5, -9, 9.5), 'ferro')
    m.grupo('cabeca')
    m.caixa('olho', (5.5, 18.5, 5.5), (10.5, 24.5, 10.5), 'ferro')
    _bico(m, [(6.5, 21.8), (1, 21.6), (-3.6, 19.4), (-6.4, 16.2), (-7.6, 13.8)], [4, 3, 2.2, 1.4], [3, 2.4, 2, 1.6], 'ferro')
    m.caixa('martelo', (10, 18, 5), (17, 25, 11), 'pedra')
    m.caixa('cinta_martelo', (11.5, 17.5, 4.5), (13.5, 25.5, 11.5), 'ferro')
    for r in (-1, 1): m.cx('amarra', (8, 21.5, 8), (1.6, 8, 5.8), 'couro', (0, 0, r * 38), sem_id='am')
    return m

def picareta_veio():
    m = Modelo('anao_picareta_martelo_veio', nome='Picareta-Martelo do Veio Profundo', raca='anao', familia='picareta_martelo', raridade='raro', base='diamond_pickaxe')
    m.grupo('cabo'); cabo(m, -10, 20, 'carvalho')
    m.caixa('punho', (6.5, -9, 6.5), (9.5, 0, 9.5), 'couro')
    for y in (-10, -1, 9): anel(m, y, 4, 4, 'bronze', 2 if y == -10 else 1, nome='virola')
    m.losango('pomo', (8, -11, 8), 2.6, 2.6, 'bronze')
    for z in (6.4, 9.6): m.caixa('tala', (7, 11, z - .6), (9, 19, z + .6), 'ferro', sem_id='tala')
    m.grupo('cabeca')
    m.caixa('olho', (5, 18, 5), (11, 26, 11), 'bronze')
    m.caixa('crista', (6.5, 25, 6.5), (9.5, 27.5, 9.5), 'ferro')
    pts = [(6, 22.6), (0.6, 22.8), (-4.4, 20.4), (-7.4, 16.8), (-8.8, 14)]
    _bico(m, pts, [5, 3.8, 2.6, 1.6], [3.4, 2.8, 2.2, 1.8], 'ferro')
    m.segmento('nervura', (5, 24.6), (0, 24.8), 1.6, 4, 'bronze')
    m.caixa('martelo', (10.5, 18, 4.5), (16.5, 26, 11.5), 'basalto', px=_runa('veio', 'bronze', 4))
    m.caixa('face', (16, 17.5, 4), (18.5, 26.5, 12), 'ferro')
    m.caixa('friso', (10.4, 17.5, 4), (11.8, 26.5, 12), 'bronze')
    return m

def picareta_forja():
    m = Modelo('anao_picareta_martelo_forja', nome='Picareta-Martelo da Forja', raca='anao', familia='picareta_martelo', raridade='lendario', base='netherite_pickaxe', oficial='ANAO')
    m.grupo('cabo'); cabo(m, -9, 20, 'ferro')
    m.caixa('punho', (6.5, -8, 6.5), (9.5, 1, 9.5), 'couro')
    for y in (-9, 0, 9): anel(m, y, 4, 4, 'bronze', 2, nome='virola')
    m.caixa('fenda', (7.5, 3, 6.7), (8.5, 8, 9.3), 'brasa:fluxo@3', brilho=12)
    m.grupo('pomo')
    m.caixa('pomo_bigorna', (5.5, -12, 6), (10.5, -9, 10), 'ferro')
    m.caixa('pomo_pe', (6.5, -13, 6.5), (9.5, -11.8, 9.5), 'bronze')
    m.grupo('cabeca')
    m.caixa('olho', (5, 17.5, 4.8), (11, 26.5, 11.2), 'ferro')
    for l in (-1, 1): m.segmento('ombro', (8 + l * 1.6, 13.4), (8 + l * 3, 18), 1.6, 3.4, 'bronze', sem_id='ombro')
    m.losango('forno_aro', (8, 22, 8), 5, 7.4, 'bronze')
    m.losango('forno', (8, 22, 8), 3.2, 8.2, 'brasa', brilho=15)
    m.caixa('crista', (6, 26, 6), (10, 28, 10), 'bronze')
    pts = [(5.6, 22.4), (0.4, 23.2), (-4.6, 21), (-7.8, 17.2), (-9.4, 14)]
    _bico(m, pts, [5.6, 4.2, 3, 1.8], [3.8, 3.2, 2.6, 2], 'ferro')
    m.curva('brasa_bico', pts[:3], 1, [4.4, 3.8], 'brasa:fluxo@3', sobra=.1, brilho=12)
    m.curva('lombo_bico', [(5.4, 25.4), (0.6, 26), (-4.8, 23.8)], 1.6, [4.6, 4], 'bronze', sobra=.3)
    m.caixa('martelo', (10.5, 17, 4), (16, 27, 12), 'basalto', px=_runa('forja'))
    m.caixa('face', (15.6, 16.4, 3.4), (18.6, 27.6, 12.6), 'ferro')
    for y in (16.6, 25.4): m.caixa('chifre', (10.6, y, 5.5), (15.8, y + 2, 10.5), 'bronze', sem_id='chifre')
    return m

def picareta_mineiro():
    m = Modelo('anao_picareta_mineiro', nome='Picareta do Mineiro', raca='anao', familia='picareta', raridade='comum', base='iron_pickaxe')
    m.grupo('cabo'); cabo(m, -11, 24, 'carvalho')
    m.caixa('punho', (6.6, -9, 6.6), (9.4, -2, 9.4), 'couro')
    m.grupo('cabeca')
    m.caixa('olho', (6, 18, 6), (10, 23, 10), 'ferro')
    _bico(m, [(7, 21), (2.4, 20.8), (-2.2, 18.8), (-5.6, 15)], [3.4, 2.8, 1.8], [2.8, 2.4, 1.8], 'ferro')
    pts = [(9, 21), (13.6, 20.8), (18.2, 18.8), (21.6, 15)]
    m.curva('bico_d', pts, [3.4, 2.8, 1.8], [2.8, 2.4, 1.8], 'ferro', sobra=.35)
    m.cx('bico_d_ponta', (22, 14.6, 8), (1.8 / R2, 1.8 / R2, 1.7), 'ferro:ponta@3.6', (0, 0, -93))
    for y in (17.4, 22.4): m.caixa('cinta', (5.6, y, 5.6), (10.4, y + 1.2, 10.4), 'bronze', sem_id='cinta')
    return m

def machado_quebra_rocha():
    m = Modelo('anao_machado_quebra_rocha', nome='Machado Quebra-Rocha', raca='anao', familia='machado', raridade='incomum', base='iron_axe')
    m.grupo('cabo'); cabo(m, -11, 24, 'carvalho', 2.4, 2.4)
    m.caixa('punho', (6.4, -9, 6.4), (9.6, -1, 9.6), 'couro')
    m.caixa('base', (6.2, -12, 6.2), (9.8, -9, 9.8), 'ferro')
    m.grupo('cabeca')
    m.caixa('olho', (5.4, 14, 5.4), (10.6, 23, 10.6), 'ferro')
    m.caixa('contrapeso', (1.6, 15.4, 5), (5.6, 21.6, 11), 'pedra')
    m.caixa('cinta', (3, 14.8, 4.5), (4.4, 22.2, 11.5), 'bronze')
    lamina_machado(m, 1, 10, 18.6, 7.4, 14, 7.4, 'ferro', prof=3)
    return m

def martelo_trovao():
    m = Modelo('anao_martelo_salao', nome='Martelo do Salão Profundo', raca='anao', familia='martelo', raridade='epico', base='mace')
    m.grupo('cabo'); cabo(m, -11, 17, 'ferro')
    m.caixa('punho', (6.4, -9, 6.4), (9.6, 1, 9.6), 'couro')
    for y in (-10, 1, 10): anel(m, y, 4.2, 4.2, 'bronze', 2 if y < 0 else 1, nome='virola')
    m.losango('pomo', (8, -11.6, 8), 3, 3, 'basalto'); m.losango('pomo_brasa', (8, -11.6, 8), 1.7, 3.6, 'brasa', brilho=10)
    m.grupo('cabeca')
    m.caixa('bloco', (3.6, 14, 4), (12.4, 25, 12), 'basalto', px=None or {'frente': (['....3....', '...333...', '..33.33..', '.33...33.', '..33.33..', '.3.333.3.', '....3....', '....3....', '...333...'], {'3': ('brasa', 4)})})
    for l in (-1, 1):
        m.caixa('colar', (8 + l * 5.2 - 1, 13.4, 3.4), (8 + l * 5.2 + 1, 25.6, 12.6), 'bronze', sem_id='col')
        m.caixa('face', (8 + l * 8 - 2, 14.4, 4.4), (8 + l * 8 + 2, 24.6, 11.6), 'ferro', sem_id='face')
        m.segmento('ombro', (8 + l * 1.4, 10.6), (8 + l * 3, 14.4), 1.8, 3.4, 'bronze', sem_id='omb')
    m.caixa('crista', (5, 25, 5.4), (11, 26.8, 10.6), 'bronze'); m.caixa('crista2', (6.6, 26.6, 6.4), (9.4, 28.2, 9.6), 'ferro')
    return m

def escudo_bastiao():
    m = Modelo('anao_escudo_bastiao', nome='Escudo do Bastião', raca='anao', familia='escudo', raridade='raro', base='shield')
    m.grupo('placa')
    escudo_base(m, [(2, 6, -1, 17), (6, 10, -2, 18), (10, 14, -1, 17)], 'ferro', prof=1.8)
    for l in (-1, 1): m.caixa('quina', (8 + l * 5.6 - 1.4, -1.6, 6.8), (8 + l * 5.6 + 1.4, 17.6, 9.6), 'bronze', sem_id='qn')
    for y in (-2.4, 15.6): m.caixa('travessa', (3.4, y, 6.9), (12.6, y + 3, 9.8), 'bronze', sem_id='tv')
    m.grupo('emblema')
    m.caixa('pedra', (5, 4, 8.6), (11, 13, 10.4), 'basalto', px={'frente': (['......', '.3..3.', '.3333.', '..33..', '..33..', '.3333.', '.3..3.', '......', '......'], {'3': ('brasa', 4)})})
    for l in (-1, 1):
        for y in (1.4, 14): m.losango('rebite', (8 + l * 5.6, y, 9.4), 1.4, 1.4, 'ferro:metal@4', sem_id='rb')
    alca(m)
    return m

ITENS = [picareta_aprendiz, picareta_veio, picareta_forja, picareta_mineiro, machado_quebra_rocha, martelo_trovao, escudo_bastiao]
