"""Humanos: aço, couro, madeira e bronze; azul real dos telhados. Guardas em cruz, simetria heráldica."""
from ..nucleo import Modelo
from ..componentes import *

def espada_milicia():
    m = Modelo('humano_espada_milicia', nome='Espada da Milícia', raca='humano', familia='espada', raridade='comum', base='iron_sword')
    m.grupo('pomo'); pomo_disco(m, -11, 'aco_velho')
    m.grupo('empunhadura'); cabo(m, -7, 1, 'couro')
    m.grupo('guarda')
    m.caixa('guarda', (2, 1, 7), (14, 3, 9), 'aco_velho')
    for l in (-1, 1): m.cx('guarda_ponta', (8 + l * 6, 2, 8), (2, 3, 2.6), 'ferro', sem_id='gp')
    m.caixa('guarda_centro', (6, .5, 6.5), (10, 3.5, 9.5), 'ferro')
    m.grupo('lamina'); lamina(m, 2, 24, 5, 4, 'aco_velho', canal='ferro:metal@1.4', canal_ate=.7)
    return m

def espada_cavaleiro():
    m = Modelo('humano_espada_cavaleiro', nome='Espada do Cavaleiro', raca='humano', familia='espada', raridade='raro', base='diamond_sword')
    m.grupo('pomo'); pomo_losango(m, -11, 'bronze', 'safira', 3.4, 2.6)
    m.grupo('empunhadura'); cabo(m, -9.4, 1.4, 'pano_azul:cinta', aneis=(-8.8, -4), mat_anel='bronze')
    m.grupo('guarda')
    m.caixa('guarda_centro', (6, 1, 6.4), (10, 5, 9.6), 'bronze')
    for l in (-1, 1):
        m.segmento('braco', (8 + l * 1.5, 3), (8 + l * 6.4, 2), 2, 2.4, 'aco', sem_id='b')
        m.segmento('braco_ponta', (8 + l * 6, 2.2), (8 + l * 8.6, 4.8), 2, 2, 'bronze', sem_id='bp')
    joia(m, (8, 3, 8), 3.2, 'aco', 'safira', 4.0, folga=.9)
    m.grupo('lamina')
    m.losango('colar', (8, 5.4, 8), 3.2, 2.1, 'bronze:ponta@3')
    lamina(m, 4, 27.5, 6, 4, 'aco', canal='abissal:chapado@2', canal_ate=.8)
    return m

def espada_legado():
    m = Modelo('humano_espada_legado', nome='Espada Longa do Legado', raca='humano', familia='espada', raridade='lendario', base='netherite_sword', oficial='HUMANO')
    m.grupo('pomo'); pomo_losango(m, -12, 'ouro', 'safira', 3.6, 2.8)
    m.grupo('empunhadura'); cabo(m, -10.4, 1.4, 'pano_azul:cinta', aneis=(-10, -4.6), mat_anel='ouro')
    m.grupo('guarda')
    m.caixa('guarda_nucleo', (6, .6, 6.2), (10, 5, 9.8), 'aco')
    for l in (-1, 1):
        asa(m, l, (8 + l * 1.4, 2.4), [(6, 9.6, 2, 2.2), (28, 8.8, 2, 1.8), (51, 7.8, 2, 1.4)], ponta=None)
        m.segmento('faixa_asa', (8 + l * 4.6, 1.6), (8 + l * 3.4, 6.6), 1.2, 2.7, 'ouro', sem_id='fa')
    joia(m, (8, 2.8, 8), 4.2, 'ouro', 'safira', 4.6, folga=1)
    m.grupo('lamina')
    m.losango('colar', (8, 5.6, 8), 3.8, 2.2, 'ouro:ponta@3')
    r = {'frente': (['aa', 'aa', 'aa', 'oo', 'aa', 'aa', 'aa', 'aa', 'oo', 'aa', 'aa', 'aa', 'aa', 'oo', 'aa', 'aa', 'aa', 'aa', 'oo', 'aa', 'aa', 'aa', 'aa'], {'o': ('ouro', 4), 'a': ('pano_azul', 2)})}
    lamina(m, 4, 28.5, 6, 4, 'aco', canal='pano_azul:chapado@1', canal_ate=.92, canal_px=r)
    return m

def adaga_batedor():
    m = Modelo('humano_adaga_batedor', nome='Adaga do Batedor', raca='humano', familia='adaga', raridade='incomum', base='iron_sword')
    m.grupo('pomo'); m.losango('pomo', (8, -3, 8), 2.4, 2.2, 'bronze')
    m.grupo('empunhadura'); cabo(m, -2, 4, 'couro', aneis=(-1.6,), mat_anel='bronze')
    m.grupo('guarda')
    m.caixa('guarda', (5.6, 4, 6.6), (10.4, 6, 9.4), 'bronze')
    for l in (-1, 1): m.segmento('gavinha', (8 + l * 2, 5), (8 + l * 4.4, 6.8), 1.6, 1.8, 'bronze', sem_id='gv')
    m.grupo('lamina'); lamina(m, 6, 16.5, 4, 3, 'aco', canal='ferro:metal@1.4', canal_ate=.6, esp=1.4)
    return m

def lanca_vigia():
    m = Modelo('humano_lanca_vigia', nome='Lança da Vigia', raca='humano', familia='lanca', raridade='incomum', base='iron_spear')
    m.grupo('haste'); cabo(m, -15, 17, 'carvalho')
    m.caixa('conteira', (6.6, -15.6, 6.6), (9.4, -12, 9.4), 'ferro')
    m.caixa('punho', (6.7, -3, 6.7), (9.3, 5, 9.3), 'couro')
    m.grupo('flamula')
    m.caixa('no', (6.6, 13, 6.6), (9.4, 14.4, 9.4), 'pano_azul')
    with m.giro(0, 0, -6, em=(9, 14, 8)):
        m.caixa('flamula', (9, 7, 8), (14, 14, 8), 'pano_azul', vazado=True, px={'south': (['44444', '43333', '3bb32', '3bb32', '33322', '332  ', '32   '], {'b': ('ouro', 4)}), 'north': (['44444', '33334', '23bb3', '23bb3', '22333', '  233', '   23'], {'b': ('ouro', 4)})})
    m.grupo('ponta')
    m.caixa('soquete', (6.5, 15.6, 6.5), (9.5, 19, 9.5), 'ferro')
    for l in (-1, 1): m.segmento('asa', (8 + l, 17.4), (8 + l * 4, 19), 1.4, 1.4, 'ferro', sem_id='as')
    lamina(m, 18.6, 27, 5, 3, 'aco', canal='ferro:metal@1.4', canal_ate=.7, esp=1.5)
    return m

def escudo_guarnicao():
    m = Modelo('humano_escudo_guarnicao', nome='Escudo da Guarnição', raca='humano', familia='escudo', raridade='raro', base='shield')
    m.grupo('placa')
    escudo_base(m, [(3, 7, 0, 18), (7, 9, -3, 19), (9, 13, 0, 18)], 'pano_azul:pano@2')
    for l in (-1, 1):
        m.caixa('aba', (8 + l * 6 - 1, 3, 7.2), (8 + l * 6 + 1, 17, 8.8), 'aco', sem_id='aba')
        m.segmento('borda_baixa', (8 + l * 6, 3.4), (8 - l * .5, -4.2), 2, 1.8, 'aco', sem_id='bb')
        m.segmento('borda_alta', (8 + l * 6.4, 17), (8 - l * .5, 19.2), 2, 1.8, 'aco', sem_id='ba')
    m.grupo('brasao')
    m.caixa('pala', (7, -1, 8.4), (9, 18, 9.4), 'ouro:metal@3')
    m.caixa('faixa', (3.4, 10, 8.3), (12.6, 12, 9.3), 'ouro:metal@3')
    m.losango('umbo', (8, 11, 9), 4.2, 2.4, 'aco')
    m.losango('umbo_gema', (8, 11, 9.4), 2.2, 2.6, 'safira')
    alca(m)
    return m

def machado_carrasco():
    m = Modelo('humano_machado_estandarte', nome='Machado do Estandarte', raca='humano', familia='machado', raridade='epico', base='diamond_axe')
    m.grupo('cabo'); cabo(m, -12, 24, 'carvalho')
    m.caixa('punho', (6.6, -10, 6.6), (9.4, -1, 9.4), 'pano_azul:cinta')
    for y in (-11, -1, 9): anel(m, y, 3.6, 3.6, 'ouro', 1, nome='virola')
    m.losango('pomo', (8, -12.6, 8), 2.8, 2.6, 'aco')
    m.grupo('cabeca')
    m.caixa('olho', (6, 15, 6), (10, 23, 10), 'aco')
    lamina_machado(m, 1, 9.6, 19, 6, 13, 7.6, 'aco', fio='aco:metal@4.4')
    m.caixa('friso', (10, 18, 6.6), (14.6, 20, 9.4), 'ouro')
    m.cx('friso_ponta', (14.6, 19, 8), (2 / R2, 2 / R2, 2.7), 'ouro', (0, 0, 45))
    m.segmento('esporao', (6.4, 19), (2.4, 19.6), 2.4, 2, 'aco')
    m.cx('esporao_ponta', (2.4, 19.6, 8), (2.4 / R2, 2.4 / R2, 1.8), 'aco:ponta@4', (0, 0, 40))
    joia(m, (8, 19, 8), 3.2, 'ouro', 'safira', 4.6, folga=.9)
    m.losango('lanceta', (8, 25, 8), 2.6, 1.8, 'aco:ponta@3.6')
    return m

def martelo_juramento():
    m = Modelo('humano_martelo_juramento', nome='Martelo do Juramento', raca='humano', familia='martelo', raridade='epico', base='mace')
    m.grupo('cabo'); cabo(m, -12, 18, 'carvalho')
    m.caixa('punho', (6.6, -10, 6.6), (9.4, 0, 9.4), 'pano_verm:cinta')
    for y in (-11, 0, 12): anel(m, y, 3.8, 3.8, 'ouro', 1, nome='virola')
    m.losango('pomo', (8, -12.6, 8), 3, 2.8, 'ouro'); m.losango('pomo_gema', (8, -12.6, 8), 1.7, 3.4, 'rubi')
    m.grupo('cabeca')
    m.caixa('bloco', (4, 16, 5), (12, 24, 11), 'aco')
    for l in (-1, 1):
        m.caixa('colar', (8 + l * 4.6 - .8, 15.4, 4.4), (8 + l * 4.6 + .8, 24.6, 11.6), 'ouro', sem_id='col')
        m.caixa('face', (8 + l * 7.2 - 2, 16.2, 5.2), (8 + l * 7.2 + 2, 23.8, 10.8), 'aco', sem_id='face')
        m.segmento('mao', (8 + l * 1.2, 13), (8 + l * 3, 16.4), 1.6, 3, 'ouro', sem_id='mao')
    joia(m, (8, 20, 8), 4, 'ouro', 'rubi', 6.8, folga=1)
    m.caixa('coroa', (6, 24, 6), (10, 26, 10), 'ouro'); m.losango('coroa_ponta', (8, 26, 8), 2, 2, 'aco:ponta@4')
    return m

ITENS = [espada_milicia, espada_cavaleiro, espada_legado, adaga_batedor, lanca_vigia, escudo_guarnicao, machado_carrasco, martelo_juramento]
