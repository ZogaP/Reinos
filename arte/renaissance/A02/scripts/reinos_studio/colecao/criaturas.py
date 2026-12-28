"""Criaturas piloto. Espaço do rig do plugin: chão em y=0, centro em x=z=0, frente para +Z, esquerda em -X.
Os papéis dos ossos são os que Esqueleto.java já anima; nada aqui exige código novo além do registro no catálogo."""
from ..nucleo import Modelo
from ..componentes import *

def _m(id, nome, **k): return Modelo('criatura_' + id, nome=nome, raca='mundo', familia='criatura', raridade='criatura', chave=id, **k)

def _tufo(m, x, y, z, ry=0, px=('4 5 ', '3444', '2333'), mat='musgo', nome='tufo', esc=1):
    w, h = len(px[0]), len(px)
    for k in (0, 90): m.cx(nome, (x, y + h / 2, z), (w * esc, h * esc, 0), mat, (0, ry + k, 0), px={'*': (list(px), {})}, vazado=True)

def ent_guardiao():
    m = _m('ent_guardiao', 'Ent Guardião')
    m.osso('corpo', (0, 25, 0), papel='corpo')
    m.caixa('quadril', (-6, 13, -4), (6, 19, 4), 'casca')
    m.cx('tronco', (0, 25, 0), (17, 14, 11), 'casca', (8, 0, 0))
    m.cx('peito', (0, 25.4, 5.4), (9, 9, 2.4), 'carvalho:madeira@3', (8, 0, 0))
    m.cx('fenda', (0, 24.6, 6.6), (3, 6, 1.2), 'cristal:fluxo@3', (8, 0, 0), brilho=12)
    m.cx('manto', (0, 32.4, -1.4), (19, 3.4, 12.6), 'musgo', (8, 0, 0)); m.cx('manto2', (0, 29, -6.6), (14, 9, 2.4), 'musgo', (8, 0, 0))
    for l in (-1, 1):
        m.cx('ombro', (l * 9.4, 31.4, -.4), (7.4, 6.4, 9), 'musgo', (0, 0, l * -14), sem_id='omb')
        m.cx('raiz_quadril', (l * 5.4, 15, 3.6), (3, 6, 2.4), 'casca', (0, 0, l * 16), sem_id='rq')
    for (x, z, a, t) in ((-6.4, -3.6, 18, 9), (-3.4, -5.6, -10, 6), (6.8, -4.4, -22, 7)):
        m.cx('galho', (x, 33 + t / 2, z), (1.8, t, 1.8), 'casca', (-14, 0, a)); X = x - math.sin(math.radians(a)) * t * .5; m.cx('copa', (X, 33.4 + t, z - 1), (5.6, 3.6, 5.6), 'folha', (0, a, 0)); m.cx('copa2', (X + .8, 36 + t * .96, z - 1.4), (3.4, 2.4, 3.4), 'folha', (0, a + 20, 0))
    _tufo(m, 3, 33.2, 1, 20); _tufo(m, -4, 33, 3, 50)
    for x, z in ((8.6, 2.6), (-9, 1)): _tufo(m, x, 34.6, z, 30, (' 4 ', '4f4', ' 4 ', ' 2 '), 'flor', 'flor')
    m.osso('cabeca', (0, 28, 5), papel='cabeca')
    m.caixa('cranio', (-4.5, 25, 4), (4.5, 33, 12), 'casca')
    m.caixa('sobrancelha', (-5.2, 30.2, 10.6), (5.2, 32.4, 13), 'casca'); m.caixa('focinho', (-3, 25.4, 11.6), (3, 28.4, 13.4), 'carvalho:madeira@3')
    for l in (-1, 1): m.caixa('olho', (l * 2.6 - 1, 28.6, 11.6), (l * 2.6 + 1, 30.2, 12.5), 'cristal:chapado@4', brilho=15, sem_id='olho')
    m.caixa('barba', (-3.4, 20.6, 10.6), (3.4, 25.6, 12.4), 'musgo'); m.caixa('barba2', (-1.6, 18, 10.8), (1.6, 20.8, 12.2), 'musgo'); m.caixa('gorro', (-5, 32.6, 3.4), (5, 34.4, 12), 'musgo')
    for l in (-1, 1):
        s = 'e' if l < 0 else 'd'
        m.osso('braco_' + s, (l * 11, 30, 0), papel='braco_' + s)
        m.cx('braco', (l * 12.4, 24.4, 0), (5, 13, 5.6), 'casca', (0, 0, l * 8)); m.cx('faixa', (l * 12.9, 20, 0), (5.8, 3, 6.4), 'musgo', (0, 0, l * 8))
        m.cx('antebraco', (l * 14, 13.4, .8), (6.6, 12, 7.2), 'casca', (-6, 0, l * 4)); m.cx('punho', (l * 14.2, 6.6, 1.6), (7.6, 5, 8), 'pedra', (-6, 0, 0))
        for k in (-1, 0, 1): m.cx('dedo', (l * 14.2 + k * 2.5, 3.8, 3), (2, 3.6, 4.6), 'pedra', (-6, 0, 0), sem_id='dedo')
        m.cx('musgo_punho', (l * 14.2, 9.2, 1.2), (8, 1.6, 8.4), 'musgo', (-6, 0, 0))
        m.osso('perna_f' + s, (l * 4, 14, 0), papel='perna_f' + s)
        m.caixa('perna', (l * 4 - 3, 3, -3), (l * 4 + 3, 14, 3), 'casca'); m.caixa('pe', (l * 4 - 3.6, 0, -3.6), (l * 4 + 3.6, 3.6, 4.6), 'casca')
        for k in (-1, 1): m.cx('raiz', (l * 4 + k * 2.2, 1, 5), (2, 2, 3), 'carvalho:madeira@2', (0, k * 14, 0), sem_id='raiz')
        m.caixa('musgo_joelho', (l * 4 - 3.4, 8, 1.4), (l * 4 + 3.4, 11, 3.5), 'musgo')
    return m

def javali():
    m = _m('javali', 'Javali Selvagem')
    m.osso('corpo', (0, 11, 0), papel='corpo')
    m.cx('barril', (0, 11.4, -1.6), (10.4, 9.4, 17), 'pelo'); m.cx('cernelha', (0, 13.4, 3.4), (11.4, 9.4, 9.4), 'pelo', (6, 0, 0)); m.cx('ventre', (0, 7, -1), (8.4, 2, 14), 'couro:pelo@3')
    for i, (z, y, h) in enumerate(((7, 18, 4), (3.6, 18.4, 4.6), (0, 17.2, 4), (-3.6, 16.2, 3.2), (-7, 15.6, 2.4))):
        m.cx('crina', (0, y + h / 2 - 1.2, z), (2 - i * .1, h, 4.4), 'vazio:pelo@3', (-20, 0, 0), sem_id=f'cr{i}')
    m.osso('cabeca', (0, 12, 8), papel='cabeca')
    m.cx('cranio', (0, 11.6, 10.6), (8, 8, 7), 'pelo', (10, 0, 0));
    m.cx('testa', (0, 15.8, 9.4), (3, 1.8, 6), 'vazio:pelo@3', (10, 0, 0))
    for l in (-1, 1):
        m.cx('orelha', (l * 3.8, 16.6, 8.8), (2.4, 3.8, 1.4), 'pelo', (-10, 0, l * -24), sem_id='or')
        m.cx('olho', (l * 3.9, 12.8, 12.4), (.6, 1.4, 1.4), 'brasa:chapado@2', (10, 0, 0), sem_id='ol')
        m.cx('bochecha', (l * 3.6, 8.6, 12), (2, 4.6, 4.4), 'pelo', (10, 0, l * 6), sem_id='bc')
    m.osso('focinho', (0, 9.6, 13), pai='cabeca', papel='mandibula')
    m.cx('focinho', (0, 9.4, 14.9), (5, 5, 7.4), 'pelo', (10, 0, 0)); m.cx('nariz', (0, 9, 18.8), (5.6, 4, 1.6), 'pele', (10, 0, 0), px={'south': (['444444', '414414', '333333', '222222'], {})})
    for l in (-1, 1):
        m.cx('presa', (l * 3, 8.6, 16.6), (1.4, 1.6, 2), 'perola:chapado@3', (0, l * 14, 0), sem_id='pr'); m.cx('presa_ponta', (l * 3.7, 10.2, 17.4), (1.1, 3.2, 1.1), 'perola:chapado@4', (12, 0, l * -16), sem_id='pp')
    for l in (-1, 1):
        s = 'e' if l < 0 else 'd'
        for q, z, w in (('f', 5, 3.6), ('t', -7, 3.2)):
            m.osso(f'perna_{q}{s}', (l * 3.4, 8, z), papel=f'perna_{q}{s}')
            m.caixa('coxa', (l * 3.4 - w / 2 - .4, 4, z - w / 2 - .4), (l * 3.4 + w / 2 + .4, 9.6, z + w / 2 + .6), 'pelo'); m.caixa('canela', (l * 3.4 - 1.3, 1, z - 1.3), (l * 3.4 + 1.3, 4.6, z + 1.3), 'vazio:pelo@3'); m.caixa('casco', (l * 3.4 - 1.6, 0, z - 1.5), (l * 3.4 + 1.6, 1.6, z + 2), 'ferro:chapado@1')
    m.osso('cauda', (0, 14, -10), papel='cauda')
    m.cx('cauda', (0, 12, -10.8), (1.2, 4.6, 1.2), 'pelo', (18, 0, 0)); m.cx('pompom', (0, 9.2, -11.6), (2, 2.4, 2), 'vazio:pelo@3', (18, 0, 0))
    return m

def rastejador_cristal():
    m = _m('rastejador_cristal', 'Rastejador de Cristal')
    C = lambda x, y, z, w, h, r, mat='lua': m.cx('cristal', (x, y, z), (w, h, w), mat, r, brilho=9)
    m.osso('corpo', (0, 6, 0), papel='corpo')
    m.cx('torax', (0, 6, -1), (8, 5, 9), 'basalto'); m.cx('abdomen', (0, 7.4, -8.4), (10.4, 7.6, 9), 'basalto', (12, 0, 0)); m.cx('placa', (0, 11.4, -8.8), (8, 1.6, 7), 'pedra', (12, 0, 0))
    m.cx('veio', (0, 8.6, -1), (2, 1, 8), 'lua:fluxo@3', brilho=12)
    for a in ((0, 15, -9, 3, 9, (-14, 45, 0)), (-3, 13.6, -7, 2.2, 7, (-6, 30, 24)), (3.2, 13.8, -10, 2.2, 7.4, (-22, 20, -22)), (-1.8, 13, -12, 1.8, 5.6, (-38, 30, 12)), (2, 10.6, -3, 1.6, 4.4, (8, 20, -20)), (-2.4, 10.4, -2, 1.5, 3.8, (12, 30, 20))): C(*a)
    m.osso('cabeca', (0, 6, 1), papel='cabeca')
    m.cx('cabeca', (0, 6, 6), (7, 4.8, 5.4), 'basalto'); m.cx('visor', (0, 7.8, 7), (7.6, 1.6, 5), 'pedra')
    for x in (-2.4, -.8, .8, 2.4): m.cx('olho', (x, 6.4 - abs(x) * .16, 8.8), (1, 1, .6), 'lua:chapado@5', brilho=15, sem_id='olho')
    C(0, 9.8, 5.6, 1.6, 3.4, (-16, 45, 0))
    m.osso('queliceras', (0, 5, 8.4), pai='cabeca', papel='mandibula')
    for l in (-1, 1): m.cx('quelicera', (l * 1.7, 3.6, 8.8), (1.4, 3.4, 1.6), 'pedra', (-18, 0, l * 12), sem_id='ql'); m.cx('quelicera_ponta', (l * 1.4, 1.9, 9.6), (.9, 1.8, .9), 'lua', (-18, 0, l * -10), brilho=9, sem_id='qp')
    for i, (z, ry) in enumerate(((2, 32), (0, 10), (-2, -12), (-4, -34))):
        for l in (-1, 1):
            m.osso(f'pata{i}' + ('e' if l < 0 else 'd'), (l * 5, 6, z), papel='perna_f' + ('e' if (i % 2 == 0) == (l < 0) else 'd'))
            with m.giro(0, -l * ry, 0, em=(l * 4, 6, z)):
                m.cx('femur', (l * 6.6, 7.8, z), (7, 2, 2), 'basalto', (0, 0, l * 32)); m.cx('joelho', (l * 9.6, 9.6, z), (2.6, 2.6, 2.6), 'pedra', (0, 0, l * 45))
                m.cx('tibia', (l * 11.4, 5.4, z), (1.7, 9, 1.7), 'basalto', (0, 0, l * 20)); m.cx('garra', (l * 13.1, .9, z), (1.1, 2.4, 1.1), 'lua', (0, 0, l * 20), brilho=9)
    return m

def caracol_musgo():
    m = _m('caracol_musgo', 'Caracol Gigante de Musgo', passivo=True)
    m.osso('corpo', (0, 4, 0), papel='corpo')
    m.caixa('pe', (-4.4, 0, -11), (4.4, 3.2, 8), 'pano_cru:pelo@2.4'); m.caixa('saia', (-5.2, 0, -9), (5.2, 1.4, 6), 'pano_cru:pelo@1.6'); m.caixa('cauda', (-2.6, 0, -14.4), (2.6, 2, -11), 'pano_cru:pelo@2.4')
    m.caixa('dorso', (-3.6, 3, -8), (3.6, 5, 5), 'pano_cru:pelo@2.6')
    m.osso('concha', (0, 11, -3), papel='corpo')
    m.cx('concha_h', (0, 12, -3), (9, 11, 15.4), 'casca:madeira@3'); m.cx('concha_v', (0, 12, -3), (8.94, 15.4, 11), 'casca:madeira@3')
    for l in (-1, 1):
        m.cx('espira1', (l * 4.9, 12, -3), (1.4, 10, 10), 'carvalho:madeira@3', (45, 0, 0), sem_id='e1'); m.cx('espira2', (l * 5.8, 12.4, -2.6), (1.4, 6, 6), 'casca:madeira@4', (45, 0, 0), sem_id='e2'); m.cx('espira3', (l * 6.6, 12.6, -2.4), (1.2, 2.8, 2.8), 'carvalho:madeira@4', (45, 0, 0), sem_id='e3')
    m.cx('musgo_topo', (0, 19.6, -3), (10, 2.4, 12), 'musgo'); m.cx('musgo_tras', (0, 15.6, -10.2), (9.8, 7, 2.6), 'musgo', (18, 0, 0)); m.cx('musgo_frente', (0, 17.4, 3.6), (9.4, 4, 2.6), 'musgo', (-24, 0, 0))
    for l in (-1, 1): m.cx('pingo', (l * 4.8, 17.4, -4 + l), (1.4, 4, 5), 'musgo', sem_id='pg')
    for x, z, h, w in ((-1.6, -2, 3.4, 5), (2.6, -6, 2.4, 3.6), (2, 1.2, 1.8, 2.8)):
        m.cx('talo', (x, 20.6 + h / 2, z), (1.3, h, 1.3), 'pano_cru:chapado@4'); m.cx('chapeu', (x, 21 + h, z), (w, 1.8, w), 'pano_verm', sem_id=f'ch{x}'); m.cx('chapeu_topo', (x, 22.4 + h, z), (w - 1.6, 1.2, w - 1.6), 'pano_verm:chapado@4')
    _tufo(m, -3, 20.6, -6.4, 25); _tufo(m, 3.4, 20.6, -1.6, 60, (' 4 ', '4f4', ' 4 ', ' 2 '), 'flor', 'flor')
    m.osso('cabeca', (0, 4, 6), papel='cabeca')
    m.cx('pescoco', (0, 5.4, 8), (6, 7, 5), 'pano_cru:pelo@2.8', (18, 0, 0)); m.cx('cara', (0, 8.4, 10.4), (6.6, 5, 5), 'pano_cru:pelo@3')
    m.cx('boca', (0, 7, 13), (3, 1, .4), 'couro:chapado@1')
    for l in (-1, 1):
        m.cx('antena', (l * 2, 13, 10.8), (1.2, 5.4, 1.2), 'pano_cru:pelo@3', (10, 0, l * -12), sem_id='an'); m.cx('olho', (l * 2.6, 16, 11.3), (2.2, 2.2, 2.2), 'perola:chapado@4', sem_id='ol'); m.cx('pupila', (l * 2.6, 16, 12.5), (1, 1, .4), 'vazio:chapado@0', sem_id='pu')
        m.cx('bigode', (l * 2.6, 6.6, 13.4), (.9, .9, 2.4), 'pano_cru:pelo@3', (20, l * 24, 0), sem_id='bi')
    return m

ITENS = [ent_guardiao, javali, rastejador_cristal, caracol_musgo]
ESCALA = {'ent_guardiao': 1.15, 'javali': .75, 'rastejador_cristal': .5, 'caracol_musgo': 1.5}
