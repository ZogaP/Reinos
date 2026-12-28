"""Elfos: madeira ancestral, prata, folhas e cristal. Curvas longas, peças finas, assimetria orgânica."""
from ..nucleo import Modelo
from ..componentes import *

PUXAR = {None: (0, 0), 0: (4, 3.0), 1: (8, 6.5), 2: (12, 10)}

def _dobra(pts, g):
    (ox, oy), a = pts[0], math.radians(-g)
    return [(ox + (x - ox) * math.cos(a) - (y - oy) * math.sin(a), oy + (x - ox) * math.sin(a) + (y - oy) * math.cos(a)) for x, y in pts]

def _esp(pts): return [(x, 16 - y) for x, y in pts]

def _corda(m, ponta, puxada, mat='pano_cru:chapado@4', brilho=0):
    """Corda de ponta a ponta; com puxada, dobra no ponto de encaixe e recebe a flecha."""
    g, d = PUXAR[puxada]
    m.grupo('corda')
    n = (ponta[0] + d, 8)
    for q, k in ((ponta, 'cima'), (_esp([ponta])[0], 'baixo')):
        m.segmento('corda_' + k, n, q, .6, .6, mat, brilho=brilho, sem_id='corda')
    if puxada is not None:
        m.grupo('flecha')
        x = n[0]
        m.caixa('haste', (x - 21, 7.5, 7.5), (x, 8.5, 8.5), 'carvalho')
        m.losango('ponta_flecha', (x - 21, 8, 8), 2, .9, 'prata:ponta@3.6', eixo=x - 21)
        for r in (0, 90):
            with m.giro(r, em=(x, 8, 8)):
                m.caixa('pena', (x - 5, 6, 8), (x - 1, 10, 8), 'pano_cru', px={'*': (['4443', '3332', '3332', '4443'], {})}, vazado=True)

def _id(m, puxada):
    if puxada is not None:
        m.meta['semente'] = m.id; m.id += f'_puxando_{puxada}'; m.meta['estado'] = f'puxando_{puxada}'
    return m

def arco_galho(puxada=None):
    m = _id(Modelo('elfo_arco_galho', nome='Arco do Galho Novo', raca='elfo', familia='arco', raridade='comum', base='bow'), puxada)
    g, _ = PUXAR[puxada]
    m.grupo('empunhadura')
    m.caixa('punho', (3, 5, 7), (5, 11, 9), 'couro')
    m.grupo('bracos')
    b = _dobra([(4, 10), (3.4, 15), (5.4, 20), (9, 24)], g)
    p = [b[-1], (b[-1][0] - .6, b[-1][1] + 3)]
    for f, k in ((lambda q: q, 'c'), (_esp, 'b')):
        m.curva('braco_' + k, f(b), [2, 2, 1.6], [2, 2, 1.8], 'ancestral')
        m.curva('volta_' + k, f(p), 1.4, 1.5, 'ancestral')
    m.segmento('amarra_c', (3.86, 11.2), (3.74, 12.8), 2.6, 2.6, 'folha:cinta@3')
    m.segmento('amarra_b', (3.86, 4.8), (3.74, 3.2), 2.6, 2.6, 'folha:cinta@3')
    folha(m, b[2][0] - .6, b[2][1], 8, 48, px=FOLHINHA)
    _corda(m, b[-1], puxada)
    return m

def arco_luar(puxada=None):
    m = _id(Modelo('elfo_arco_luar', nome='Arco do Luar Prateado', raca='elfo', familia='arco', raridade='raro', base='bow'), puxada)
    g, _ = PUXAR[puxada]
    m.grupo('empunhadura')
    m.caixa('punho', (3, 4, 7), (5, 12, 9), 'ancestral')
    m.caixa('punho_pano', (2.6, 5, 6.6), (5.4, 11, 9.4), 'folha:cinta@2')
    m.losango('lua_aro', (4, 8, 8), 2.8, 3.6, 'prata')
    m.losango('lua', (4, 8, 8), 1.6, 4.2, 'lua', brilho=8)
    m.grupo('bracos')
    b = _dobra([(4, 11), (2.6, 16), (4.6, 21.4), (9, 25)], g)
    pt = [b[-1], (b[-1][0] + .4, b[-1][1] + 2.4), (b[-1][0] - 1.6, b[-1][1] + 4.4)]
    lam = _dobra([(3.2, 11.6), (1.0, 16.2), (3.4, 21.2)], g)
    for f, k in ((lambda q: q, 'c'), (_esp, 'b')):
        m.curva('braco_' + k, f(b), [2, 2, 1.6], [2, 2, 1.8], 'ancestral')
        m.curva('fio_prata_' + k, f(lam), [1.4, 1.6], 1.2, 'prata', sobra=.25)
        m.curva('volta_' + k, f(pt), [1.6, 1.2], [1.6, 1.4], 'prata', sobra=.2)
        q = f([b[2]])[0]
        m.cx('virola_' + k, (*q, 8), (2.6, 2, 2.6), 'prata', (0, 0, (-38 - g) * (1 if k == 'c' else -1)))
    _corda(m, b[-1], puxada, 'prata:chapado@4')
    return m

def arco_madeira_viva(puxada=None):
    m = _id(Modelo('elfo_arco_madeira_viva', nome='Arco da Madeira Viva', raca='elfo', familia='arco', raridade='lendario', base='bow', oficial='ELFO'), puxada)
    g, _ = PUXAR[puxada]
    m.grupo('empunhadura')
    m.caixa('punho', (3, 4.5, 7), (5, 11.5, 9), 'ancestral')
    for y, r in ((5.4, 22), (10.6, -22)): m.cx('cipo_punho', (4, y, 8), (3, 1, 3), 'folha', (0, 0, r), sem_id='cp')
    m.losango('coracao_aro', (2.2, 8, 8), 3.4, 2.2, 'prata')
    m.losango('coracao', (2.2, 8, 8), 2.1, 3, 'cristal', brilho=12)
    m.grupo('bracos')
    b = _dobra([(4, 11), (1.8, 15.4), (3.4, 20.6), (8.6, 24.4)], g)
    t = [b[-1], (b[-1][0] + 1.2, b[-1][1] + 2.6), (b[-1][0] - .4, b[-1][1] + 5.2)]
    cip = _dobra([(3.4, 11), (4.6, 14.6), (2.4, 18.4), (5, 22.6)], g)
    ga = _dobra([(1.8, 15.4), (-1.4, 18.4), (-1.8, 21.4)], g)
    gb = _dobra([(4.6, 21.4), (3.4, 24.8)], g)
    for f, k in ((lambda q: q, 'c'), (_esp, 'b')):
        s = 1 if k == 'c' else -1
        m.curva('braco_' + k, f(b), [2.4, 2.2, 2], [2.4, 2.2, 2], 'ancestral')
        m.curva('cipo_' + k, f(cip), 1, [2.9, 2.8, 2.6], 'folha:madeira@2.6', sobra=.3)
        m.curva('galho_' + k, f(ga), [1.6, 1.2], 1.4, 'ancestral', sobra=.2)
        m.curva('galho2_' + k, f(gb), 1.2, 1.3, 'ancestral', sobra=.2)
        m.curva('chifre_' + k, f(t), [1.6, 1.2], [1.8, 1.4], 'prata', sobra=.2)
        m.losango('galho_ponta_' + k, (*f([ga[-1]])[0], 8), .9, 1.3, 'prata', sem_id='gpt')
        for (px_, py_), a, gi, sh in ((ga[1], 58, 25, FOLHA), (gb[-1], 24, -25, FOLHA), (b[1], 100, -20, FOLHINHA), (b[2], -62, 20, FOLHINHA)):
            x, y = f([(px_, py_)])[0]
            folha(m, x, y, 8, a if s > 0 else 180 - a, gi, sh)
    _corda(m, b[-1], puxada, 'cristal:chapado@4', brilho=10)
    return m

def adaga_espinho():
    m = Modelo('elfo_adaga_espinho', nome='Adaga de Espinho', raca='elfo', familia='adaga', raridade='incomum', base='iron_sword')
    m.grupo('empunhadura')
    m.curva('cabo', [(8.6, -4), (8, -1), (8, 4)], 2, 2, 'ancestral')
    m.segmento('volta', (8.4, -3.6), (6.8, -5.4), 1.6, 1.6, 'ancestral')
    m.segmento('amarra', (8, .6), (8, 3), 2.6, 2.6, 'folha:cinta@3')
    m.grupo('guarda')
    for l in (-1, 1): m.curva('broto', [(8, 4.4), (8 + l * 2.6, 4.8), (8 + l * 4, 7)], [1.8, 1.3], [2, 1.6], 'ancestral', sobra=.2, sem_id='br')
    folha(m, 11.6, 6.4, 8, -28, 20, px=FOLHINHA)
    m.grupo('lamina')
    lamina_folha(m, 4, [(0, 1.2), (3, 2.1), (8, 1.9), (12, 1.0)], 'prata')
    m.losango('ponta', (8, 16.45, 8), 2.3 / R2, 1.14, 'prata:ponta@4', eixo=8)
    return m

def espada_folha_prata():
    m = Modelo('elfo_espada_folha_prata', nome='Lâmina Folha-de-Prata', raca='elfo', familia='espada', raridade='epico', base='diamond_sword')
    m.grupo('empunhadura')
    m.curva('cabo', [(8.8, -10), (8, -6), (8, 1)], 2, 2, 'ancestral')
    m.curva('cipo', [(8.7, -8.6), (7.7, -5.4), (8.3, -2), (7.8, .6)], 1, 2.7, 'folha:madeira@2.6', sobra=.3)
    m.losango('pomo', (9, -11, 8), 2.8, 2.4, 'prata'); m.losango('pomo_gema', (9, -11, 8), 1.6, 3, 'cristal', brilho=8)
    m.grupo('guarda')
    for l in (-1, 1):
        k = 'e' if l < 0 else 'd'
        m.curva('ramo_' + k, [(8, 1.4), (8 + l * 3.4, 1.2), (8 + l * 6.4, 3), (8 + l * 7, 6)], [2.2, 1.8, 1.4], [2.4, 2, 1.6], 'prata', sobra=.25)
        folha(m, 8 + l * 6.4, 3.4, 8, -l * 62, l * 18, px=FOLHINHA)
    joia(m, (8, 2.4, 8), 3.2, 'prata', 'cristal', 3.6, brilho=12, folga=.9)
    m.grupo('lamina')
    lamina_folha(m, 3, [(0, 1.4), (4, 2.2), (10, 2.8), (17, 2.4), (23.6, 1.1)], 'prata', 1.5)
    m.curva('nervura', [(8, 5), (8, 12), (8, 20)], 1, 1.9, 'cristal:chapado@3.6', sobra=.1, brilho=10)
    m.losango('ponta', (8, 27.1, 8), 2.5 / R2, 1.44, 'prata:ponta@4.2', eixo=8)
    return m

def lanca_alvorada():
    m = Modelo('elfo_lanca_alvorada', nome='Lança da Clareira', raca='elfo', familia='lanca', raridade='raro', base='diamond_spear')
    m.grupo('haste'); cabo(m, -14, 16, 'ancestral')
    m.caixa('punho', (6.7, -2, 6.7), (9.3, 5, 9.3), 'folha:cinta@2')
    m.losango('conteira', (8, -14, 8), 2.6, 2.2, 'prata:ponta@3.4')
    for y in (-3, 5): anel(m, y, 3.4, 3.4, 'prata', 1, nome='virola')
    m.curva('cipo', [(7.4, 6.6), (8.7, 9.4), (7.3, 12.4), (8.4, 15)], 1, 2.8, 'folha:madeira@2.6', sobra=.3)
    m.grupo('ponta')
    for l in (-1, 1):
        m.curva('petala_' + ('e' if l < 0 else 'd'), [(8, 15), (8 + l * 3.2, 16.8), (8 + l * 3.6, 20.4)], [1.8, 1.2], [2.2, 1.6], 'prata', sobra=.2)
    folha(m, 9.4, 13.6, 8, -58, 20); folha(m, 6.6, 12.4, 8, 60, -20, px=FOLHINHA)
    lamina_folha(m, 15.6, [(0, 1.1), (4, 2.3), (8, 1.9), (12, .9)], 'prata', 1.4)
    m.losango('ponta', (8, 28.05, 8), 2.1 / R2, 1.34, 'prata:ponta@4.2', eixo=8)
    m.losango('gema', (8, 16, 8), 2, 3, 'cristal', brilho=10)
    return m

def cajado_raiz():
    m = Modelo('elfo_cajado_raiz', nome='Cajado da Raiz Antiga', raca='elfo', familia='cajado', raridade='epico', base='blaze_rod')
    m.grupo('haste')
    m.curva('haste', [(8.6, -15), (7.7, -7), (8.2, 2), (7.8, 11), (8, 15)], [1.8, 2, 2.2, 2.4], [1.8, 2, 2.2, 2.4], 'ancestral')
    m.curva('cipo', [(7.2, -2), (8.9, 2), (7.2, 6), (8.8, 10), (7.6, 13.6)], 1, 3, 'folha:madeira@2.6', sobra=.3)
    m.segmento('punho', (7.98, -2), (8.18, 1.6), 2.7, 2.7, 'folha:cinta@2')
    m.grupo('copa')
    for l, k, d in ((-1, 'e', 0), (1, 'd', 1)):
        X = lambda v: 8 + l * v
        m.curva('garra_' + k, [(8, 14), (X(4.2), 16.4), (X(5.6), 21), (X(3.6), 25.4 + d), (X(1.4), 26.8 + d)], [2.4, 2.2, 1.8, 1.3], [2.4, 2.1, 1.8, 1.4], 'ancestral')
        m.curva('ramo_' + k, [(X(5.2), 19), (X(8), 21), (X(8.2), 23.4 + d)], [1.4, 1.1], [1.4, 1.2], 'ancestral', sobra=.2)
        folha(m, X(8.2), 23.2 + d, 8, -l * 20, 20 * l); folha(m, X(5), 17, 8, -l * 95, -20 * l, px=FOLHINHA)
    m.segmento('engaste', (8, 14.8), (8, 18), 1.4, 1.4, 'prata')
    for l in (-1, 1): m.segmento('garra_prata', (8 + l * .6, 15.4), (8 + l * 2, 18.6), 1, 1.6, 'prata', sem_id='gpr')
    m.losango('cristal', (8, 20.6, 8), 3.6, 3.6, 'cristal', brilho=15)
    m.cx('cristal_eixo', (8, 20.6, 8), (2, 7, 2), 'cristal', (0, 45, 0), brilho=15)
    return m

ITENS = [arco_galho, arco_luar, arco_madeira_viva, adaga_espinho, espada_folha_prata, lanca_alvorada, cajado_raiz]
