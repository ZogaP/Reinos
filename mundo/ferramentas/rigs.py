# -*- coding: utf-8 -*-
"""Criaturas feitas do zero, com ossos. Frente = +z, pés em y=0, x/z centrados. Unidade: pixel."""
from rig import cubo as C, osso as O

def pernas4(x, z_frente, z_tras, alt, larg, mat, casco=None):
    """Quatro pernas com pivô no topo. x = distância do centro até a perna."""
    out = []
    for nome, px, pz in (('perna_fe', -x, z_frente), ('perna_fd', x, z_frente), ('perna_te', -x, z_tras), ('perna_td', x, z_tras)):
        h = larg / 2
        cs = [C((px - h, 0, pz - h), (px + h, alt, pz + h), mat)]
        if casco: cs = [C((px - h, 2, pz - h), (px + h, alt, pz + h), mat), C((px - h, 0, pz - h), (px + h, 2, pz + h), casco)]
        out.append(O(nome, (px, alt, pz), cs, papel=nome))
    return out

def olhos(y, sep, cor=None):
    return [('olhos_brilho', y, sep, cor)] if cor else [('olhos', y, sep)]

RIGS = {}

# ------------------------------------------------------------ Raposa Espiritual
RIGS['raposa_espiritual'] = [
    O('corpo', (0, 8, 0), [C((-3, 5, -5), (3, 11, 5), 'pelo_raposa_espiritual')], papel='corpo'),
    O('cabeca', (0, 10, 5), [
        C((-4, 7, 5), (4, 13, 11), 'pelo_raposa_espiritual', {'south': olhos(2, 4, '#7ff6ff')}),
        C((-2, 7, 11), (2, 10, 14), 'pelo_branco', {'south': [('focinho', 0, '#20262a')]}),
        C((-4, 13, 8), (-2, 15, 9), 'pelo_raposa_espiritual'), C((2, 13, 8), (4, 15, 9), 'pelo_raposa_espiritual'),
    ], papel='cabeca'),
    *pernas4(2, 3, -3, 5, 2, 'pelo_raposa_espiritual'),
    O('cauda', (0, 10, -5), [C((-2, 7, -13), (2, 11, -5), 'pelo_raposa_espiritual'), C((-2, 7, -16), (2, 11, -13), 'cristal_azul', brilho=True)], papel='cauda'),
]

# ------------------------------------------------------------ Tigre-dente-de-sabre (montaria)
RIGS['tigre'] = [
    O('corpo', (0, 14, 0), [C((-5, 10, -9), (5, 19, 9), 'pelo_tigre'), C((-4, 9, -7), (4, 10, 7), 'pelo_branco')], papel='corpo'),
    O('cabeca', (0, 16, 9), [
        C((-4, 13, 9), (4, 20, 16), 'pelo_tigre', {'south': olhos(2, 4)}),
        C((-3, 12, 16), (3, 16, 19), 'pelo_branco', {'south': [('focinho', 0, '#2a1e1a')]}),
        C((-2, 9, 16), (-1, 12, 17), 'osso'), C((1, 9, 16), (2, 12, 17), 'osso'),
        C((-4, 20, 11), (-2, 22, 12), 'pelo_tigre'), C((2, 20, 11), (4, 22, 12), 'pelo_tigre'),
    ], papel='cabeca'),
    *pernas4(3.5, 6, -6, 10, 3, 'pelo_tigre'),
    O('cauda', (0, 17, -9), [C((-1, 15, -20), (1, 17, -9), 'pelo_tigre')], papel='cauda'),
]

# ------------------------------------------------------------ Cabra-Montês Blindada (montaria)
RIGS['cabra'] = [
    O('corpo', (0, 14, 0), [C((-4, 10, -7), (4, 18, 7), 'pelo_branco'), C((-4.5, 16, -5), (4.5, 19, 5), 'ferro')], papel='corpo'),
    O('cabeca', (0, 17, 7), [
        C((-3, 14, 7), (3, 20, 13), 'pelo_branco', {'south': olhos(2, 3)}),
        C((-1, 12, 11), (1, 14, 13), 'pelo_branco'),
        C((-5, 19, 8), (-3, 21, 12), 'chifre'), C((3, 19, 8), (5, 21, 12), 'chifre'),
        C((-6, 16, 11), (-4, 20, 13), 'chifre'), C((4, 16, 11), (6, 20, 13), 'chifre'),
    ], papel='cabeca'),
    *pernas4(2.5, 5, -5, 10, 2, 'pelo_branco', casco='unha'),
    O('cauda', (0, 17, -7), [C((-1, 15, -9), (1, 18, -7), 'pelo_branco')], papel='cauda'),
]

# ------------------------------------------------------------ Coruja das Neves (voa)
RIGS['coruja'] = [
    O('corpo', (0, 7, 0), [C((-4, 3, -3), (4, 12, 4), 'penas_neve'), C((-1, 0, 0), (0, 3, 1), 'bico'), C((1, 0, 0), (2, 3, 1), 'bico')], papel='corpo'),
    O('cabeca', (0, 12, 0), [
        C((-4, 12, -3), (4, 18, 4), 'penas_neve', {'south': [('retangulo', 1, 2, 2, 2, '#f2c230'), ('retangulo', 5, 2, 2, 2, '#f2c230'),
                                                              ('retangulo', 2, 3, 1, 1, '#141414'), ('retangulo', 5, 3, 1, 1, '#141414')]}),
        C((-1, 13, 4), (1, 15, 5), 'bico'),
        C((-4, 18, 0), (-2, 20, 1), 'penas_neve'), C((2, 18, 0), (4, 20, 1), 'penas_neve'),
    ], papel='cabeca'),
    O('asa_e', (-4, 11, 0), [C((-5, 4, -3), (-4, 11, 3), 'penas_neve')], papel='asa_e'),
    O('asa_d', (4, 11, 0), [C((4, 4, -3), (5, 11, 3), 'penas_neve')], papel='asa_d'),
    O('cauda', (0, 5, -3), [C((-2, 3, -5), (2, 6, -3), 'penas_neve')], papel='cauda'),
]

# ------------------------------------------------------------ Fênix Filhote (voa, brilha)
RIGS['fenix'] = [
    O('corpo', (0, 7, 0), [C((-3, 4, -4), (3, 10, 4), 'penas_fogo'), C((-1, 0, 0), (0, 4, 1), 'bico'), C((1, 0, 0), (2, 4, 1), 'bico')], papel='corpo'),
    O('cabeca', (0, 10, 3), [
        C((-2.5, 9, 2), (2.5, 14, 7), 'penas_fogo', {'south': olhos(1, 2)}),
        C((-1, 10, 7), (1, 12, 9), 'bico'),
        C((-0.5, 14, 3), (0.5, 18, 6), 'fogo', brilho=True),
    ], papel='cabeca'),
    O('asa_e', (-3, 9, 0), [C((-4, 5, -4), (-3, 9, 4), 'penas_fogo'), C((-4, 4, -5), (-3, 5, 2), 'fogo', brilho=True)], papel='asa_e'),
    O('asa_d', (3, 9, 0), [C((3, 5, -4), (4, 9, 4), 'penas_fogo'), C((3, 4, -5), (4, 5, 2), 'fogo', brilho=True)], papel='asa_d'),
    O('cauda', (0, 7, -4), [C((-2, 6, -12), (2, 8, -4), 'fogo', brilho=True), C((-1, 8, -10), (1, 9, -4), 'penas_fogo')], papel='cauda'),
]

# ------------------------------------------------------------ Sapo-Boi
RIGS['sapo_boi'] = [
    O('corpo', (0, 6, 0), [C((-7, 2, -6), (7, 10, 4), 'pele_sapo'), C((-6, 1, -5), (6, 2, 4), 'barriga_sapo')], papel='corpo'),
    O('cabeca', (0, 6, 4), [
        C((-7, 3, 4), (7, 10, 10), 'pele_sapo', {'south': [('boca', 4, 12, '#3a1a14')]}),
        C((-7, 10, 5), (-3, 13, 9), 'pele_sapo', {'south': [('retangulo', 1, 0, 2, 2, '#e8c440'), ('retangulo', 1, 1, 2, 1, '#141414')]}),
        C((3, 10, 5), (7, 13, 9), 'pele_sapo', {'south': [('retangulo', 1, 0, 2, 2, '#e8c440'), ('retangulo', 1, 1, 2, 1, '#141414')]}),
        C((-5, 2, 4), (5, 3, 9), 'barriga_sapo'),
    ], papel='mandibula'),
    O('perna_fe', (-6, 3, 7), [C((-8, 0, 6), (-5, 3, 9), 'pele_sapo')], papel='perna_fe'),
    O('perna_fd', (6, 3, 7), [C((5, 0, 6), (8, 3, 9), 'pele_sapo')], papel='perna_fd'),
    O('perna_te', (-7, 5, -3), [C((-10, 0, -7), (-6, 6, 0), 'pele_sapo')], papel='perna_te'),
    O('perna_td', (7, 5, -3), [C((6, 0, -7), (10, 6, 0), 'pele_sapo')], papel='perna_td'),
]

# ------------------------------------------------------------ Escaravelho de Areia (6 patas)
def patas6(mat):
    out = []
    for i, z in enumerate((3, -1, -5)):
        for lado, s in (('e', -1), ('d', 1)):
            papel = ('perna_fe' if (i % 2 == 0) == (lado == 'e') else 'perna_fd')
            x0 = 5 * s
            cs = [C((min(x0, x0 + 4 * s), 1, z), (max(x0, x0 + 4 * s), 2, z + 1), mat),
                  C((min(x0 + 3 * s, x0 + 4 * s), 0, z), (max(x0 + 3 * s, x0 + 4 * s), 2, z + 1), mat)]
            out.append(O(f'pata{i}{lado}', (x0, 2, z), cs, papel=papel))
    return out

RIGS['escaravelho'] = [
    O('corpo', (0, 5, 0), [C((-5, 2, -7), (5, 8, 5), 'casco_escaravelho'), C((-4, 1, -6), (4, 2, 4), 'unha')], papel='corpo'),
    O('cabeca', (0, 4, 5), [
        C((-3, 2, 5), (3, 6, 9), 'unha', {'south': olhos(1, 4, '#7fe0c8')}),
        C((-1, 5, 8), (1, 7, 11), 'casco_escaravelho'), C((-1, 7, 10), (1, 9, 11), 'casco_escaravelho'),
    ], papel='cabeca'),
    *patas6('unha'),
]

# ------------------------------------------------------------ Salamandra de Lava (montaria)
RIGS['salamandra'] = [
    O('corpo', (0, 7, 0), [C((-5, 3, -11), (5, 10, 9), 'escamas_lava'),
                           C((-1, 10, -8), (1, 12, -6), 'fogo', brilho=True), C((-1, 10, -2), (1, 12, 0), 'fogo', brilho=True),
                           C((-1, 10, 4), (1, 12, 6), 'fogo', brilho=True)], papel='corpo'),
    O('cabeca', (0, 7, 9), [C((-4, 3, 9), (4, 9, 17), 'escamas_lava', {'south': olhos(1, 5, '#ffb02e')}),
                            C((-3, 2, 13), (3, 3, 17), 'fogo', brilho=True)], papel='cabeca'),
    O('perna_fe', (-5, 5, 5), [C((-9, 0, 4), (-5, 5, 7), 'escamas_lava')], papel='perna_fe'),
    O('perna_fd', (5, 5, 5), [C((5, 0, 4), (9, 5, 7), 'escamas_lava')], papel='perna_fd'),
    O('perna_te', (-5, 5, -7), [C((-9, 0, -8), (-5, 5, -5), 'escamas_lava')], papel='perna_te'),
    O('perna_td', (5, 5, -7), [C((5, 0, -8), (9, 5, -5), 'escamas_lava')], papel='perna_td'),
    O('cauda', (0, 6, -11), [C((-3, 4, -22), (3, 8, -11), 'escamas_lava'), C((-1, 8, -18), (1, 9, -12), 'fogo', brilho=True)], papel='cauda'),
]

# ------------------------------------------------------------ Grifo (montaria que voa)
RIGS['grifo'] = [
    O('corpo', (0, 15, 0), [C((-5, 11, -9), (5, 20, 6), 'pelo_claro'), C((-5.5, 12, 3), (5.5, 21, 9), 'penas_douradas')], papel='corpo'),
    O('cabeca', (0, 20, 8), [
        C((-3.5, 19, 8), (3.5, 26, 14), 'penas_brancas', {'south': olhos(2, 4)}),
        C((-1.5, 20, 14), (1.5, 23, 18), 'bico'), C((-1.5, 19, 16), (1.5, 20, 18), 'bico'),
        C((-3, 26, 9), (-1, 28, 11), 'penas_brancas'), C((1, 26, 9), (3, 28, 11), 'penas_brancas'),
    ], papel='cabeca'),
    O('asa_e', (-5, 19, 2), [C((-19, 18, -6), (-5, 19, 6), 'penas_douradas'), C((-17, 17, -8), (-5, 18, 2), 'penas_brancas')], papel='asa_e'),
    O('asa_d', (5, 19, 2), [C((5, 18, -6), (19, 19, 6), 'penas_douradas'), C((5, 17, -8), (17, 18, 2), 'penas_brancas')], papel='asa_d'),
    O('perna_fe', (-3, 11, 5), [C((-4.5, 2, 4), (-1.5, 11, 7), 'penas_douradas'), C((-4.5, 0, 4), (-1.5, 2, 8), 'bico')], papel='perna_fe'),
    O('perna_fd', (3, 11, 5), [C((1.5, 2, 4), (4.5, 11, 7), 'penas_douradas'), C((1.5, 0, 4), (4.5, 2, 8), 'bico')], papel='perna_fd'),
    O('perna_te', (-3, 11, -6), [C((-4.5, 0, -7.5), (-1.5, 11, -4.5), 'pelo_claro')], papel='perna_te'),
    O('perna_td', (3, 11, -6), [C((1.5, 0, -7.5), (4.5, 11, -4.5), 'pelo_claro')], papel='perna_td'),
    O('cauda', (0, 18, -9), [C((-1, 16, -19), (1, 18, -9), 'pelo_claro'), C((-1.5, 15.5, -22), (1.5, 18.5, -19), 'pelo_marrom')], papel='cauda'),
]

# ------------------------------------------------------------ Rastejador de Cristal (8 patas)
def patas8(mat):
    out = []
    for i, z in enumerate((2, 0, -2, -4)):
        for lado, s in (('e', -1), ('d', 1)):
            papel = 'perna_fe' if (i % 2 == 0) == (lado == 'e') else 'perna_fd'
            x0 = 5 * s
            cs = [C((min(x0, x0 + 7 * s), 5, z), (max(x0, x0 + 7 * s), 6, z + 1), mat),
                  C((min(x0 + 6 * s, x0 + 7 * s), 0, z), (max(x0 + 6 * s, x0 + 7 * s), 6, z + 1), mat)]
            out.append(O(f'pata{i}{lado}', (x0, 6, z), cs, papel=papel))
    return out

RIGS['rastejador_cristal'] = [
    O('corpo', (0, 6, 0), [
        C((-5, 4, -10), (5, 10, -2), 'pedra_escura'),
        C((-2, 10, -8), (0, 15, -6), 'ametista', brilho=True), C((1, 10, -6), (3, 13, -4), 'ametista', brilho=True),
        C((-3, 10, -4), (-1, 12, -2), 'ametista', brilho=True),
    ], papel='corpo'),
    O('cabeca', (0, 6, 1), [C((-4, 3, -2), (4, 8, 5), 'pedra_escura', {'south': [('retangulo', 1, 1, 1, 1, '#d6a8ff'), ('retangulo', 6, 1, 1, 1, '#d6a8ff'),
                                                                                    ('retangulo', 2, 2, 1, 1, '#d6a8ff'), ('retangulo', 5, 2, 1, 1, '#d6a8ff')]})],
      papel='cabeca'),
    *patas8('pedra_escura'),
]

# ------------------------------------------------------------ Gárgula de Vigia
RIGS['gargula'] = [
    O('corpo', (0, 12, 0), [C((-4, 10, -2), (4, 20, 3), 'pedra')], papel='corpo'),
    O('cabeca', (0, 20, 0), [C((-4, 20, -3), (4, 27, 4), 'pedra', {'south': olhos(3, 3, '#ff4a2a') + [('dentes', 5, 4)]}),
                             C((-4, 27, -1), (-2, 30, 1), 'pedra_escura'), C((2, 27, -1), (4, 30, 1), 'pedra_escura')], papel='cabeca'),
    O('braco_e', (-5, 19, 0), [C((-7, 9, -1), (-4, 20, 2), 'pedra')], papel='braco_e'),
    O('braco_d', (5, 19, 0), [C((4, 9, -1), (7, 20, 2), 'pedra')], papel='braco_d'),
    O('perna_fe', (-2, 10, 0), [C((-4, 0, -1), (-1, 10, 3), 'pedra')], papel='perna_fe'),
    O('perna_fd', (2, 10, 0), [C((1, 0, -1), (4, 10, 3), 'pedra')], papel='perna_fd'),
    O('asa_e', (-3, 19, -2), [C((-14, 11, -3), (-3, 22, -2), 'pedra_escura')], papel='asa_e'),
    O('asa_d', (3, 19, -2), [C((3, 11, -3), (14, 22, -2), 'pedra_escura')], papel='asa_d'),
]

# ------------------------------------------------------------ Colosso de Bronze (chefe)
RIGS['colosso'] = [
    O('corpo', (0, 28, 0), [C((-9, 20, -5), (9, 36, 6), 'bronze', {'south': [('runas', '#7fe9ff')]}),
                            C((-3, 26, 6), (3, 32, 7), 'cristal_azul', brilho=True)], papel='corpo'),
    O('cabeca', (0, 36, 0), [C((-5, 36, -4), (5, 45, 5), 'bronze_verde', {'south': olhos(4, 4, '#5ff2ff')})], papel='cabeca'),
    O('braco_e', (-10, 34, 0), [C((-15, 14, -3), (-9, 36, 4), 'bronze'), C((-15.5, 9, -3.5), (-8.5, 15, 4.5), 'bronze_verde')], papel='braco_e'),
    O('braco_d', (10, 34, 0), [C((9, 14, -3), (15, 36, 4), 'bronze'), C((8.5, 9, -3.5), (15.5, 15, 4.5), 'bronze_verde')], papel='braco_d'),
    O('perna_fe', (-4.5, 20, 0), [C((-8, 0, -4), (-1, 20, 4), 'bronze')], papel='perna_fe'),
    O('perna_fd', (4.5, 20, 0), [C((1, 0, -4), (8, 20, 4), 'bronze')], papel='perna_fd'),
]

# ------------------------------------------------------------ Cavaleiro Sem Cabeça
RIGS['cavaleiro'] = [
    O('corpo', (0, 18, 0), [C((-4, 12, -2), (4, 24, 2), 'ferro_negro'), C((-2, 24, -1), (2, 26, 1), 'fogo', brilho=True)], papel='corpo'),
    O('capa', (0, 24, -2), [C((-4, 7, -3), (4, 24, -2), 'tecido_vermelho')], papel='cauda'),
    O('braco_e', (-5, 22, 0), [C((-8, 12, -2), (-4, 24, 2), 'ferro_negro')], papel='braco_e'),
    O('braco_d', (5, 22, 0), [C((4, 12, -2), (8, 24, 2), 'ferro_negro'), C((5.5, 11, -1), (6.5, 13, 5), 'madeira_escura'),
                              C((5.5, 10.5, 5), (6.5, 13.5, 6), 'ouro'), C((5.5, 11, 6), (6.5, 13, 20), 'ferro')], papel='braco_d'),
    O('perna_fe', (-2, 12, 0), [C((-4, 0, -2), (0, 12, 2), 'ferro_negro')], papel='perna_fe'),
    O('perna_fd', (2, 12, 0), [C((0, 0, -2), (4, 12, 2), 'ferro_negro')], papel='perna_fd'),
]

# ------------------------------------------------------------ Espectro (flutua)
RIGS['espectro'] = [
    O('corpo', (0, 12, 0), [C((-4, 6, -3), (4, 20, 3), 'fumaca'), C((-3, 2, -2), (3, 6, 2), 'fumaca')], papel='flutua'),
    O('cabeca', (0, 20, 0), [C((-4, 20, -4), (4, 27, 4), 'tecido_escuro', {'south': [('retangulo', 1, 2, 6, 4, '#0b0a10')] + olhos(3, 2, '#9fe3e8')})], papel='cabeca'),
    O('braco_e', (-5, 19, 0), [C((-7, 6, -1), (-4, 20, 1), 'fumaca'), C((-7, 3, -1), (-4, 6, 1), 'osso')], papel='braco_e'),
    O('braco_d', (5, 19, 0), [C((4, 6, -1), (7, 20, 1), 'fumaca'), C((4, 3, -1), (7, 6, 1), 'osso')], papel='braco_d'),
]

# ------------------------------------------------------------ Verme Escavador (sai do chão)
RIGS['verme'] = [
    O(f'seg{i}', (0, 6 + i * 9, 0), [C((-6 + i * 0.5, i * 9, -6 + i * 0.5), (6 - i * 0.5, 9 + i * 9, 6 - i * 0.5), 'escamas_areia',
                                       {'south': [('faixa', 8, '#8a6a3a')]})], pai=(f'seg{i-1}' if i else None), papel='segmento')
    for i in range(4)
] + [O('cabeca', (0, 36, 0), [C((-5, 36, -5), (5, 42, 5), 'escamas_areia', {'up': [('retangulo', 2, 2, 6, 6, '#3a1414'), ('dentes', 1, 8)],
                                                                            'south': [('dentes', 5, 10)]})], pai='seg3', papel='mandibula')]
