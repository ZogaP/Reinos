"""Draconiano, múmia, Anansi e Valhalla: escama e brasa, areia e lápis, seda e quitina, ouro e runas."""
from base import *

# ------------------------------------------------------------ draconiano: cimitarra de escama e brasa
def draconiano_1():
    m = modelo('draconiano', 1, 'Cimitarra da Brasa Ancestral', 'espada', 'stone_sword', virada=True, inclina1=-35)
    m.grupo('cabo'); m.curva('cabo', [(6.8, -9), (7.6, -4), (8, 1)], 2.2, 2.2, 'couro', sobra=.4); espinho(m, 'pomo', (6.8, -9), (4.6, -11.6), 2.6, 2.2, 'escama:metal@3')
    m.grupo('guarda'); m.segmento('guarda', (4, .6), (12, 2.4), 2, 3, 'escama:metal@2.6'); m.segmento('guarda_ponta', (12, 2.4), (13.4, -.6), 1.6, 2.2, 'escama:metal@3', sobra=.3)
    m.grupo('lamina'); lamina_curva(m, 'lamina', [(8, 2), (8.6, 8), (8, 14), (5.4, 19.4), (1.6, 23)], [3.4, 4, 4.2, 3], 'ferro', prof=1.6); m.segmento('nervura', (7.4, 3), (7.6, 12), 1, 2, 'cobre:chapado@2')
    return m

def draconiano_2():
    m = modelo('draconiano', 2, 'Cimitarra da Brasa Ancestral II', 'espada', 'iron_sword', virada=True, inclina1=-35)
    m.grupo('cabo'); m.curva('cabo', [(6.6, -10), (7.6, -4), (8, 1)], 2.2, 2.2, 'pano_negro:cinta', sobra=.4); m.curva('garra_pomo', [(6.6, -10), (4, -11.6), (2.6, -9.6)], [2.4, 1.4], [2.4, 1.4], 'osso', sobra=.35); anel(m, -5, 3.4, 3.4, 'ouro')
    m.grupo('guarda'); m.caixa('escamas', (4.8, .4, 6), (11.2, 4, 10), 'escama')
    for l, q in ((-1, (1.4, 6)), (1, (14.6, 1))): espinho(m, 'chifre', (8 + l * 2.8, 2.4), q, 2.2, 2.4, 'osso', sem_id=f'ch{l}')
    joia(m, (8, 2.2, 8), 3, 'ouro', 'brasa', 4.8, brilho=9)
    m.grupo('lamina'); P = [(8, 4), (9.2, 9.4), (8.6, 15), (5.6, 20.4), (1, 24)]; lamina_curva(m, 'lamina', P, [4, 5, 5.2, 3.6], 'aco_velho', prof=1.7); m.curva('brasa', [(7.6, 4.6), (8.4, 9.4), (7.8, 14.4), (5.4, 18.6)], [1.2, 1.2, 1], [2.1, 2.1, 2.1], 'brasa:chapado@3', sobra=.1, brilho=11)
    m.cx('entalhe', (4.6, 13.6, 8), (2, 2, 1.3), 'aco_velho', (0, 0, 40)); m.cx('entalhe2', (2.8, 17.6, 8), (2, 2, 1.3), 'aco_velho', (0, 0, 60)); m.segmento('entalhe_base', (4.6, 13.6), (7, 14), 1.4, 1.2, 'aco_velho'); m.segmento('entalhe_base2', (2.8, 17.6), (5, 19), 1.4, 1.2, 'aco_velho')
    return m

def draconiano_3():
    m = modelo('draconiano', 3, 'Cimitarra da Brasa Ancestral III', 'espada', 'diamond_sword', esc3=.54, virada=True, inclina1=-35)
    m.grupo('cabo'); m.curva('cauda', [(8, 1), (7.4, -5), (5.4, -9.6), (2, -11), (.4, -8.4)], [2.4, 2.4, 2, 1.4], [2.4, 2.4, 2, 1.4], 'escama', sobra=.45); corda(m, -4, 0, 3, 'ouro:cinta')
    m.grupo('dragao'); m.caixa('cranio', (5, .6, 5.4), (11.4, 6, 10.6), 'escama'); m.caixa('focinho', (10.6, .8, 6), (15.4, 4.2, 10), 'escama', px={'lados': (['....', 'v..v', '....'], {'v': ('vazio', 0)})}); m.caixa('queixo', (9.6, -1, 6.4), (14, .4, 9.6), 'escama:metal@1.8')
    for x in (11.4, 13.4): m.caixa('dente', (x, -.2, 9.4), (x + .9, 1.4, 10.2), 'osso', sem_id='de')
    for z in (5.3, 10.7): m.cx('olho', (10, 4.4, z), (1.8, 1.4, .5), 'brasa:chapado@4', brilho=14, sem_id='ol')
    for z in (6.4, 9.6): m.curva('chifre', [(6, 5), (2.6, 6), (.4, 9)], [1.8, 1.2], [1.6, 1.2], 'osso', z=z, sobra=.35, sem_id='ch')
    m.grupo('lamina'); P = [(8.4, 5), (10, 10), (9.4, 16), (6.4, 21.4), (1.6, 25.4)]; lamina_curva(m, 'lamina', P, [4.4, 5.2, 5.4, 4], 'basalto:metal@2.4', 'brasa:metal@4', prof=1.8, brilho_fio=13)
    m.curva('magma', [(8, 6), (9, 10), (8.4, 15.4), (5.8, 20), (3, 22.8)], [1.4, 1.4, 1.2, 1], 2.3, 'brasa:chapado@3', sobra=.1, brilho=13)
    for x, y, a in ((5.4, 13, 30), (3.6, 17.4, 45), (.8, 21.4, 60)): m.cx('chama', (x, y, 8), (3, 2.2, 1.3), 'brasa:metal@2.6', (0, 0, a), brilho=12, sem_id='cm'); m.cx('chama_ponta', (x - 1.2, y + 1, 8), (2, 1.6, .9), 'brasa:chapado@4', (0, 0, a), brilho=12, sem_id='cp')
    return m

# ------------------------------------------------------------ múmia: khopesh de bronze, ouro e lápis
def _khopesh(m, mat, fio, k=1.0, brilho=0, prof=1.6):
    m.segmento('ricasso', (8, 2), (8, 10), 2.6, prof, mat, sobra=.3)
    lamina_curva(m, 'lamina', [(8, 9.6), (10.6 * k, 12.4), (12.4 * k, 16.6), (11.6 * k, 21), (8.4, 24)], [3.4, 4, 3.8, 2.8], mat, fio, prof=prof, brilho_fio=brilho)

def mumia_1():
    m = modelo('mumia', 1, 'Khopesh dos Selos Antigos', 'espada', 'stone_sword', virada=True, inclina1=-20)
    m.grupo('cabo'); cabo(m, -9, 1.6, 'linho'); m.caixa('pomo', (6, -11, 6.4), (10, -8.6, 9.6), 'bronze'); m.segmento('tira', (9, -3), (12, -7.6), 1.4, .8, 'linho'); m.segmento('tira2', (12, -7.4), (11.4, -10.4), 1.2, .7, 'linho')
    m.grupo('guarda'); m.caixa('guarda', (5.4, 1, 6.4), (10.6, 3, 9.6), 'bronze')
    m.grupo('lamina'); _khopesh(m, 'bronze', 'bronze:metal@4.6')
    m.caixa('amarra', (6.4, 5, 6.9), (9.6, 7.6, 9.1), 'linho')
    return m

def mumia_2():
    m = modelo('mumia', 2, 'Khopesh dos Selos Antigos II', 'espada', 'iron_sword', virada=True, inclina1=-20)
    m.grupo('cabo'); cabo(m, -8, 1.6, 'lapis:cinta@2.6', aneis=(-7.6, -3.4), mat_anel='ouro')
    m.grupo('ankh'); m.segmento('ankh_haste', (8, -11), (8, -7.6), 1.6, 1.8, 'ouro'); roda(m, 'ankh', 8, -12.6, 2.2, 1.3, 1.8, 'ouro', 6, 30); m.caixa('ankh_braco', (5.4, -10.4, 7.2), (10.6, -9, 8.8), 'ouro')
    m.grupo('guarda')
    for l in (-1, 1): m.segmento('asa', (8 + l, 2), (8 + l * 5.4, 3.6), 2, 2.6, 'ouro', sem_id='as'); m.segmento('asa_azul', (8 + l * 1.4, 3.2), (8 + l * 4.8, 4.8), 1.2, 2.2, 'turquesa:chapado@3', sem_id='az')
    joia(m, (8, 2.6, 8), 3.2, 'ouro', 'laca:gema@3', 4)
    m.grupo('lamina'); _khopesh(m, 'ouro', 'aco:metal@4.2', 1.02); m.curva('selo', [(8, 5), (8.2, 9.6), (10.4, 13), (11.6, 16.6)], [1.2, 1.2, 1.2], 2.1, 'lapis:chapado@2', sobra=.1)
    return m

def mumia_3():
    m = modelo('mumia', 3, 'Khopesh dos Selos Antigos III', 'espada', 'golden_sword', esc3=.54, virada=True, inclina1=-32)
    m.grupo('cabo'); cabo(m, -10, 1.6, 'lapis:cinta@2.6', aneis=(-9.6, -5.4, -1), mat_anel='ouro'); m.losango('pomo', (8, -11.4, 8), 3.4, 3, 'ouro'); m.losango('pomo_gema', (8, -11.4, 8), 2, 3.8, 'turquesa', brilho=8)
    m.grupo('naja'); m.curva('corpo', [(6, 1), (2.4, 1.6), (-.6, 4.4), (.4, 8)], [2, 1.8, 1.8], [2.2, 2, 2], 'ouro', z=8, sobra=.4); m.caixa('capelo', (-3, 7.4, 7.2), (3.8, 13.4, 8.8), 'ouro', px={'frente': (['aa.o.aa', 'ata.ata', 'aa.o.aa', ' aa.aa ', '  a.a  ', '  a.a  '], {'a': ('lapis', 2), 'o': ('laca', 4), 't': ('turquesa', 4)})}, vazado=True); m.caixa('cabeca', (-1, 12.4, 7.6), (1.8, 15, 11.4), 'ouro', px={'south': (['r.r', '...'], {'r': ('laca', 4)})}); m.segmento('lingua', (.4, 13), (.4, 11.6), .8, .6, 'laca:chapado@3', z=11.4)
    m.grupo('escaravelho'); m.caixa('corpo_e', (5.4, .4, 8.4), (10.6, 5, 10.8), 'turquesa', brilho=6); m.caixa('divisa', (7.6, .2, 8.8), (8.4, 4, 11.1), 'ouro'); m.caixa('testa', (6.2, 4.6, 8.4), (9.8, 6.4, 10.4), 'lapis')
    m.caixa('guarda', (5, .6, 6), (11, 4.4, 9), 'ouro'); m.segmento('asa', (10, 2.6), (15, 4.4), 2.4, 2.4, 'ouro'); m.segmento('asa_azul', (10, 4.6), (14, 6.2), 1.4, 2, 'lapis:chapado@3')
    m.grupo('lamina'); _khopesh(m, 'ouro', 'turquesa:metal@4', 1.06, 12, 1.8); m.curva('selo', [(8, 6), (8.4, 10), (11, 13.4), (12.2, 17), (11.4, 20)], [1.4, 1.4, 1.4, 1.2], 2.3, 'turquesa:chapado@3', sobra=.1, brilho=12)
    return m

# ------------------------------------------------------------ Anansi: agulha, patas e teia
def _teia(n=16):
    """Teia pintada: oito fios saindo do centro e três voltas de contorno octogonal."""
    c = (n - 1) / 2; L = []
    for y in range(n):
        r = ''
        for x in range(n):
            a, b = abs(x - c), abs(y - c); d = max(a, b, (a + b) * .72); r += '5' if min(a, b) < .6 or abs(a - b) < .6 else '4' if any(abs(d - k) < .42 for k in (2.6, 5, 7.3)) else ' '
        L.append(r)
    return L
def _patas(m, y, L, mat='quitina', w=1.6):
    for l in (-1, 1):
        for i, (a, b, c, d) in enumerate(L): m.curva(f'pata_{i + 1}', [(8 + l * 1.4, y), (8 + l * a, y + b), (8 + l * c, y + d)], [w, w * .7], [w, w * .7], mat, sobra=.35, sem_id=f'pa{i}')

def _agulha(m, y0, y1, w, mat, fio):
    m.segmento('agulha', (8, y0), (8, y1), w, w, mat, sobra=0); m.segmento('agulha_2', (8, y1 - .2), (8, y1 + 4), w * .62, w * .62, fio, sobra=0); m.segmento('agulha_3', (8, y1 + 3.8), (8, y1 + 6.6), w * .34, w * .34, fio, sobra=0)

def anansi_1():
    m = modelo('anansi', 1, 'Agulha do Tecelão', 'espada', 'stone_sword')
    m.grupo('cabo'); cabo(m, -9, 1, 'seda:cinta@2.6', 2.6, 2.6)
    m.grupo('olho_agulha'); m.curva('olho', [(8, -8.6), (6, -11), (8, -14), (10, -11), (8, -8.6)], 1.3, 1.8, 'aco', sobra=.35); m.curva('linha', [(8, -11.4), (11.4, -9.6), (12.4, -5), (9, -2)], .8, .8, 'seda', sobra=.2); m.segmento('linha_no', (6.6, -11.4), (9.4, -11.4), .8, 2.4, 'seda')
    m.grupo('guarda'); m.caixa('carretel', (5.4, .6, 5.8), (10.6, 1.8, 10.2), 'carvalho'); m.caixa('carretel2', (5.4, 4.4, 5.8), (10.6, 5.6, 10.2), 'carvalho'); m.caixa('fio', (6.2, 1.6, 6.4), (9.8, 4.6, 9.6), 'seda:cinta@3')
    m.grupo('lamina'); _agulha(m, 5, 19, 1.8, 'aco', 'aco:metal@4.2')
    return m

def anansi_2():
    m = modelo('anansi', 2, 'Agulha do Tecelão II', 'espada', 'iron_sword')
    m.grupo('cabo'); cabo(m, -9, 1, 'pano_negro:cinta', aneis=(-8.6, -4), mat_anel='quitina:metal@3.4'); m.curva('olho', [(8, -9), (6, -11.4), (8, -14.4), (10, -11.4), (8, -9)], 1.3, 1.8, 'quitina:metal@3.2', sobra=.35)
    m.grupo('aranha'); m.cx('abdomen', (8, 2.4, 9), (5, 5, 4), 'quitina', px={'south': (['.....', '.v.v.', '..v..', '.v.v.', '.....'], {'v': ('laca', 3)})}); m.caixa('torax', (6.2, 4.6, 7), (9.8, 7, 10), 'quitina'); m.caixa('nucleo', (6.4, .4, 6.4), (9.6, 5, 8), 'quitina')
    _patas(m, 4.4, ((4, 3.4, 5.6, 8), (5.6, 1.6, 8.4, 4), (5.2, -1.4, 7.6, -5)))
    m.grupo('lamina'); _agulha(m, 5.4, 20, 2, 'aco', 'violeta:metal@4'); m.curva('linha', [(6.8, 8), (9.2, 10), (6.8, 12), (9.2, 14), (6.8, 16)], .7, 2.4, 'seda', sobra=.15)
    return m

def anansi_3():
    m = modelo('anansi', 3, 'Agulha do Tecelão III', 'espada', 'diamond_sword', esc3=.54)
    m.grupo('cabo'); cabo(m, -10, 1, 'pano_negro:cinta', aneis=(-9.6, -4.6), mat_anel='ouro'); m.curva('olho', [(8, -10), (5.6, -12.4), (8, -15), (10.4, -12.4), (8, -10)], 1.4, 2, 'ouro', sobra=.35); m.losango('olho_gema', (8, -12.4, 8), 2, 1.4, 'violeta', brilho=11)
    m.grupo('teia')
    m.caixa('teia', (-1, -3.6, 7.4), (17, 14.4, 7.4), 'seda', vazado=True, brilho=6, px={'*': (_teia(18), {'5': ('seda', 5), '4': ('seda', 2)})})
    m.grupo('aranha'); m.cx('abdomen', (8, 1.6, 9.4), (6.4, 6, 5), 'quitina'); m.losango('ampulheta', (8, 2.8, 11.8), 2, 1, 'sangue', brilho=12); m.losango('ampulheta2', (8, .6, 11.8), 2, 1, 'sangue', brilho=12); m.caixa('torax', (5.8, 4.4, 7), (10.2, 8, 10.8), 'quitina', px={'south': (['.r..r.', 'r.rr.r', '......'], {'r': ('violeta', 4)})}); m.caixa('nucleo', (6.4, .4, 6.4), (9.6, 5.4, 8), 'quitina')
    _patas(m, 5.4, ((3.6, 6.4, 4.4, 13), (6, 4, 8.4, 9), (6.6, .4, 9.6, 1), (5.4, -3, 7.8, -8)), w=1.8)
    for l in (-1, 1): m.curva('quelicera', [(8 + l * 1, 7.6), (8 + l * 1.8, 9.6), (8 + l * 1.2, 11.6)], [1.2, .9], [1.4, 1], 'ouro', z=9.4, sobra=.25, sem_id='qu')
    m.grupo('lamina'); _agulha(m, 6, 21, 2.2, 'crepusculo', 'violeta:metal@4.2'); m.curva('linha', [(6.6, 11), (9.4, 13), (6.6, 15), (9.4, 17), (6.6, 19)], .8, 2.8, 'violeta:chapado@4', sobra=.15, brilho=12)
    return m

# ------------------------------------------------------------ Valhalla: freixo, asas de corvo e runas
RUNA = ['.c...', '.cc..', '.c.c.', '.cc..', '.c...', '.....', '.c.c.', '.ccc.', '.c.c.']
def valhalla_1():
    m = modelo('valhalla', 1, 'Lança do Salão Dourado', 'lanca', 'stone_sword')
    m.grupo('haste'); cabo(m, -15, 16, 'freixo'); m.caixa('punho', (6.7, -3, 6.7), (9.3, 5, 9.3), 'couro'); m.caixa('conteira', (6.6, -15.6, 6.6), (9.4, -12, 9.4), 'bronze')
    m.grupo('ponta'); m.caixa('soquete', (6.5, 14.6, 6.5), (9.5, 18, 9.5), 'bronze'); lamina_folha(m, 17, [(0, 1.4), (3, 2.8), (6, 2.4), (10, .8)], 'aco', 1.4); m.losango('ponta', (8, 27.2, 8), 1.4, 1, 'aco:ponta@4')
    m.caixa('fita', (6.4, 12.6, 6.4), (9.6, 14, 9.6), 'pano_verm'); m.caixa('fita_ponta', (9.4, 8, 8), (12.4, 13.6, 8), 'pano_verm', vazado=True, px={'*': (['443', '432', '432', '32 ', '3  '], {})})
    return m

def valhalla_2():
    m = modelo('valhalla', 2, 'Lança do Salão Dourado II', 'lanca', 'iron_sword')
    m.grupo('haste'); cabo(m, -15, 14, 'freixo', aneis=(-4, 5, 9), mat_anel='ouro'); m.caixa('punho', (6.7, -3, 6.7), (9.3, 5, 9.3), 'pano_azul:cinta'); m.losango('conteira', (8, -14, 8), 2.4, 2.6, 'ouro')
    m.grupo('asas')
    for l in (-1, 1): asa(m, l, (8 + l * 1, 13.4), [(4, 7, 1.8, 2), (28, 6.6, 1.8, 1.7), (52, 5.4, 1.8, 1.4)], 'ouro', 'ouro:ponta@4')
    m.caixa('soquete', (6.2, 11.4, 6.2), (9.8, 17, 9.8), 'ouro'); joia(m, (8, 14, 8), 3, 'aco', 'runa:gema@3', 4.4, brilho=7)
    m.grupo('ponta'); lamina(m, 16.6, 26.4, 5, 3, 'aco', canal='ouro:metal@3', canal_ate=.8, esp=1.6)
    return m

def valhalla_3():
    m = modelo('valhalla', 3, 'Lança do Salão Dourado III', 'lanca', 'diamond_sword', esc3=.66)
    m.grupo('haste'); cabo(m, -14, 13, 'freixo', aneis=(-4, 5), mat_anel='ouro'); m.caixa('punho', (6.7, -3, 6.7), (9.3, 5, 9.3), 'pano_azul:cinta'); m.caixa('runas', (6.6, 6, 6.6), (9.4, 11, 9.4), 'ouro', px={'*': (['.c.', 'cc.', '.cc', '.c.'], {'c': ('runa', 4)})}); espinho(m, 'conteira', (8, -12.4), (8, -15.8), 3, 2.6, 'ouro')
    m.grupo('corvos'); m.caixa('soquete', (5.8, 11, 5.8), (10.2, 16.6, 10.2), 'ouro')
    for l in (-1, 1): asa(m, l, (8 + l * 1.4, 11.6), [(-14, 7.4, 1.9, 1.8), (8, 8.8, 2, 2), (30, 8.8, 2, 1.7), (52, 7.6, 1.9, 1.4)], 'abissal', 'ouro:ponta@4', nome='pena_' + ('e' if l < 0 else 'd'))
    joia(m, (8, 13.6, 8), 3.6, 'prata', 'runa:gema@3', 5.4, brilho=12)
    m.grupo('ponta'); lamina(m, 16, 25.8, 7, 4, 'prata', canal='runa:chapado@3', canal_ate=.95, brilho_canal=13, esp=1.8, canal_px={'frente': (['c.c', 'ccc', 'c.c', '...', '.c.', 'cc.', '.cc', '...', 'c.c'], {'c': ('runa', 5), '.': ('runa', 2)})})
    for l in (-1, 1): m.segmento('farpa', (8 + l * 2.8, 18), (8 + l * 5, 20.4), 1.6, 1.5, 'ouro', sem_id='fa')
    return m

ITENS = [draconiano_1, draconiano_2, draconiano_3, mumia_1, mumia_2, mumia_3, anansi_1, anansi_2, anansi_3, valhalla_1, valhalla_2, valhalla_3]
