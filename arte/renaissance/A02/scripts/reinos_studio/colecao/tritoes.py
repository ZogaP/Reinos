"""Tritões: coral, pérola, metal oceânico e cristal d'água. Curvas de onda, farpas de arpão, conchas."""
from ..nucleo import Modelo
from ..componentes import *

BARB = ['4   ', '34  ', '334 ', '2334', '1223']

def tridente_pescador():
    m = Modelo('tritao_tridente_pescador', nome='Tridente do Pescador', raca='tritao', familia='tridente', raridade='comum', base='trident')
    m.grupo('haste'); cabo(m, -14, 17, 'casca')
    m.caixa('conteira', (6.5, -15, 6.5), (9.5, -13, 9.5), 'mare')
    m.caixa('corda_punho', (6.6, -2, 6.6), (9.4, 5, 9.4), 'pano_cru:cinta')
    m.grupo('cabeca')
    m.caixa('soquete', (6.5, 13, 6.5), (9.5, 19, 9.5), 'mare')
    m.caixa('travessa', (2, 17, 7), (14, 19, 9), 'mare')
    for r in (-1, 1): m.cx('amarra', (8, 17.8, 8), (1.4, 6, 3.6), 'pano_cru:cinta', (0, 0, r * 45), sem_id='am')
    cabeca_arpao(m, 8, 18, 28, 2, 'mare', 2, nome='dente_meio', farpa=2)
    for l in (-1, 1): cabeca_arpao(m, 8 + l * 5, 18.4, 25, 2, 'mare', 1.8, nome='dente_lado', farpa=l)
    return m

def tridente_coral():
    m = Modelo('tritao_tridente_coral', nome='Tridente do Recife', raca='tritao', familia='tridente', raridade='raro', base='trident')
    m.grupo('haste'); cabo(m, -13, 15, 'abissal')
    m.caixa('punho', (6.6, -3, 6.6), (9.4, 6, 9.4), 'mare:cinta')
    for y in (-4, 6, 12): anel(m, y, 4, 4, 'concha:metal@3', 1, nome='virola')
    m.losango('conteira', (8, -13.4, 8), 2.6, 2.4, 'concha:ponta@3')
    m.grupo('cabeca')
    m.caixa('base', (6, 13, 6.2), (10, 17, 9.8), 'coral')
    def galho(nome, pts, w):
        m.curva(nome, pts, w, [x - .1 for x in w], 'coral', sobra=.2)
        (xa, ya), (xb, yb) = pts[-2:]
        m.cx(nome + '_ponta', (xb, yb, 8), (w[-1] / R2, w[-1] / R2, w[-1] - .2), 'coral:ponta@4.4', (0, 0, math.degrees(math.atan2(yb - ya, xb - xa)) - 45))
    galho('dente_meio', [(8, 16), (7.7, 20), (8.3, 24.4), (8, 28.6)], [2.6, 2, 1.4])
    galho('ramo_a', [(7.9, 19), (10.2, 21.4), (10.4, 23.4)], [1.4, 1.1])
    galho('ramo_b', [(8.1, 22.2), (6.1, 24.2), (6, 25.8)], [1.3, 1])
    for l, k, d in ((-1, 'e', 0), (1, 'd', -.8)):
        X = lambda v: 8 + l * v
        galho('dente_' + k, [(X(1.4), 15), (X(6), 15.8), (X(7.8), 19), (X(6.9), 23), (X(7.6), 26 + d)], [2.6, 2.2, 1.8, 1.3])
        galho('ramo_' + k, [(X(7), 17), (X(10), 18.4), (X(10.8), 20.6 + d)], [1.4, 1.1])
        galho('raminho_' + k, [(X(7.3), 20.6), (X(5.2), 22.4)], [1.1])
    perola(m, (8, 15, 8), 4, 4.8)
    return m

def tridente_mares():
    m = Modelo('tritao_tridente_mares', nome='Tridente das Marés', raca='tritao', familia='tridente', raridade='lendario', base='trident', oficial='TRITAO')
    m.grupo('haste'); cabo(m, -12, 13, 'abissal')
    m.caixa('punho', (6.6, -4, 6.6), (9.4, 5, 9.4), 'mare:cinta')
    for y in (-5, 5): anel(m, y, 4, 4, 'perola:metal@3', 1, nome='virola')
    m.caixa('veio', (7.5, 6.4, 6.8), (8.5, 11, 9.2), 'agua:fluxo@3', brilho=10)
    m.grupo('conteira')
    m.losango('conteira', (8, -13, 8), 3.2, 2.4, 'mare')
    m.losango('conteira_gema', (8, -13, 8), 1.8, 3.2, 'agua', brilho=8)
    m.grupo('cabeca')
    m.caixa('soquete', (6, 11, 6.2), (10, 16, 9.8), 'mare')
    for l in (-1, 1):
        k = 'e' if l < 0 else 'd'
        onda = [(8 + l * 1.6, 14), (8 + l * 5.4, 14.4), (8 + l * 7.4, 18), (8 + l * 5.8, 22), (8 + l * 6.8, 26)]
        m.curva('onda_' + k, onda, [3, 2.6, 2.4, 2], [2.4, 2.2, 2, 1.8], 'mare')
        m.losango('onda_ponta', (*onda[-1], 8), 2 / R2, 1.7, 'perola:ponta@4', eixo=onda[-1][0], sem_id='op')
        m.curva('agua_' + k, onda[1:4], 1, [2.8, 2.6], 'agua:fluxo@3.4', sobra=.1, brilho=12)
        m.curva('crista_' + k, [(8 + l * 6.6, 16), (8 + l * 10, 16.6), (8 + l * 10.8, 14.2)], [1.6, 1.2], [1.8, 1.5], 'mare', sobra=.2)
        m.caixa('barbatana', (8 + l * 2, 8.4, 8), (8 + l * 6, 13.4, 8), 'coral', vazado=True,
                px={'south': ([r if l > 0 else r[::-1] for r in ['1223', '2334', '334 ', '34  ', '4   ']], {}), 'north': ([r if l < 0 else r[::-1] for r in ['1223', '2334', '334 ', '34  ', '4   ']], {})})
    lamina(m, 15, 26.5, 5, 4, 'mare', canal='agua:chapado@4', canal_ate=.9, brilho_canal=12, esp=1.8)
    m.losango('perola_aro', (8, 14, 8), 4.4, 4.4, 'concha:ponta@3')
    perola(m, (8, 14, 8), 4, 5.2)
    return m

def lanca_mare():
    m = Modelo('tritao_lanca_baixio', nome='Lança do Baixio', raca='tritao', familia='lanca', raridade='incomum', base='iron_spear')
    m.grupo('haste'); cabo(m, -14, 16, 'casca')
    m.caixa('punho', (6.7, -2, 6.7), (9.3, 5, 9.3), 'pano_cru:cinta')
    m.caixa('conteira', (6.6, -15, 6.6), (9.4, -12.6, 9.4), 'concha:metal@3')
    m.grupo('ponta')
    m.caixa('soquete', (6.5, 14, 6.5), (9.5, 18, 9.5), 'mare')
    for l in (-1, 1): m.curva('gancho_' + ('e' if l < 0 else 'd'), [(8 + l, 16), (8 + l * 4, 16.6), (8 + l * 4.6, 13.6)], [1.6, 1.2], [1.8, 1.5], 'mare', sobra=.2)
    cabeca_arpao(m, 8, 17, 26.4, 3, 'mare', 1.8, nome='arpao', farpa=2)
    m.caixa('nervura', (7.5, 17.6, 6.8), (8.5, 25, 9.2), 'mare:metal@4')
    return m

def espada_coral():
    m = Modelo('tritao_espada_coral', nome='Espada do Recife Vivo', raca='tritao', familia='espada', raridade='epico', base='diamond_sword')
    m.grupo('pomo'); perola(m, (8, -10.6, 8), 4, 3.6, nome='pomo')
    m.grupo('empunhadura'); cabo(m, -9, 1.4, 'abissal', aneis=(-8.6, -4), mat_anel='concha:metal@3')
    m.grupo('guarda')
    for l in (-1, 1):
        k = 'e' if l < 0 else 'd'; X = lambda v: 8 + l * v
        m.curva('coral_' + k, [(X(1), 2), (X(4.6), 1.6), (X(7), 3.8), (X(6.8), 7)], [2.4, 2, 1.4], [2.6, 2, 1.6], 'coral', sobra=.25)
        m.curva('coralito_' + k, [(X(5.6), 2.4), (X(8.6), 1.6)], 1.3, 1.4, 'coral', sobra=.2)
    m.losango('concha', (8, 2.6, 8), 3.8, 3.4, 'concha:ponta@3'); perola(m, (8, 2.6, 8), 3, 4.4)
    m.grupo('lamina')
    lamina(m, 4, 25.5, 6, 4, 'mare', canal='agua:fluxo@3', canal_ate=.86, brilho_canal=12)
    for l, y, x in ((-1, 9, 2.7), (1, 9, 2.7), (-1, 14, 2.5), (1, 14, 2.5), (-1, 19, 2.2), (1, 19, 2.2)): m.cx('serra', (8 + l * x, y, 8), (1.9, 1.9, .76), 'mare:metal@4', (0, 0, 45), sem_id='se')
    return m

def cajado_abissal():
    m = Modelo('tritao_cajado_correnteza', nome='Cajado da Correnteza', raca='tritao', familia='cajado', raridade='epico', base='blaze_rod')
    m.grupo('haste'); cabo(m, -14, 14, 'abissal')
    m.caixa('punho', (6.7, -3, 6.7), (9.3, 5, 9.3), 'mare:cinta')
    for y in (-4, 5, 11): anel(m, y, 3.6, 3.6, 'concha:metal@3', 1, nome='virola')
    m.losango('conteira', (8, -14, 8), 2.8, 2.4, 'mare')
    m.grupo('onda')
    m.curva('onda', [(8, 13), (4, 15), (2.4, 19.4), (4.4, 24), (9, 26), (13, 24), (13.4, 20.6), (11, 19.4)], [2.6, 2.6, 2.4, 2.2, 2, 1.6, 1.2], [2.6, 2.4, 2.2, 2.1, 2, 1.6, 1.4], 'mare')
    m.curva('agua', [(4, 15), (2.4, 19.4), (4.4, 24), (9, 26), (13, 24)], 1, [3, 2.8, 2.7, 2.6], 'agua:fluxo@3.4', sobra=.1, brilho=12)
    m.curva('coral', [(8.6, 13), (11, 15), (11.4, 17)], [1.8, 1.2], [1.8, 1.4], 'coral', sobra=.2)
    m.segmento('coral2', (10.4, 14.6), (13, 15), 1.2, 1.2, 'coral')
    m.segmento('suporte', (8, 13), (8, 17), 1.6, 2, 'concha:metal@3')
    perola(m, (8, 19.6, 8), 5, 5)
    return m

def escudo_concha():
    m = Modelo('tritao_escudo_concha', nome='Escudo da Grande Concha', raca='tritao', familia='escudo', raridade='raro', base='shield')
    m.grupo('leque')
    for i, a in enumerate((-58, -39, -19.5, 0, 19.5, 39, 58)):
        r = math.radians(a); c = 17.4 - abs(a) * .055
        x, y = 8 + math.sin(r) * c, 1 + math.cos(r) * c
        m.segmento(f'gomo_{i+1}', (8 + math.sin(r) * 2, 1 + math.cos(r) * 2), (x, y), 5.7 - abs(a) * .012, 2 - .14 * abs(i - 3), 'concha:concha@3' if i % 2 else 'concha:concha@2.4')
        m.cx(f'crista_{i+1}', (x, y, 8), (3.95, 3.95, 1.6 - .1 * abs(i - 3)), 'concha:metal@3.8', (0, 0, 45 - a))
        m.segmento(f'raio_{i+1}', (8 + math.sin(r) * 4, 1 + math.cos(r) * 4), (8 + math.sin(r) * (c - 1), 1 + math.cos(r) * (c - 1)), 1, 2.9 - .14 * abs(i - 3), 'coral:madeira@3')
    m.grupo('charneira')
    m.caixa('base', (4, -1.6, 6.6), (12, 2.4, 9.4), 'mare')
    for l in (-1, 1): m.segmento('voluta', (8 + l * 3.4, .4), (8 + l * 7, 2), 2, 2.4, 'mare', sem_id='vo')
    m.losango('aro', (8, 1.4, 8.6), 4, 3.2, 'mare'); perola(m, (8, 1.4, 9), 4, 3.8)
    alca(m)
    return m

ITENS = [tridente_pescador, tridente_coral, tridente_mares, lanca_mare, espada_coral, cajado_abissal, escudo_concha]
