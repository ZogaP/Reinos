"""Criaturas A03. Espaço do rig do plugin: chão em y=0, centro em x=z=0, frente para +Z, lado "e" em -X.
Todos os papéis de osso já existem em mundo/.../Esqueleto.java; a integração é só de dados."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'equipamentos'))
from base import *  # noqa: F401,F403
from base import PL, PT

for k, (t, p, b) in {'pelo_cinza': ('14161d 262a35 3e4452 5c6473 868e9b b9bfc6', 'pelo', 2.6), 'pele_verde': ('16290f 2a4a1b 47702a 6b9a3b 95c155 c9e38b', 'chapado', 3), 'astral': ('0c0f2e 171d4d 28337a 4553ad 7a8ee0 bccaff', 'pelo', 2.6),
                     'marfim': ('5b5160 8d8290 bdb2b8 ddd5d3 f3eee8 ffffff', 'pelo', 3), 'quitina_verde': ('0a1512 13261f 1f3d30 316049 4f8a66 86bd90', 'metal', 2.4), 'raia': ('0d1a3a 173064 25509a 3f7cc8 79b2ea c4e2fb', 'pelo', 2.7)}.items(): PL.RAMPAS[k] = PL._r(t); PT.PADRAO[k] = (p, b)

ESCALA = {'cervo_astral': 1.0, 'lobo_gigante': 1.4, 'duende_ladrao': 1.0, 'vagalume_arcano': .6, 'rei_lich': 1.5, 'raia_lunar': 1.0, 'caranguejo_coral': 1.0}
def _m(id, nome, **k): return Modelo('criatura_' + id, nome=nome, raca='mundo', familia='criatura', raridade='criatura', chave=id, **k)
def lados(): return ((-1, 'e'), (1, 'd'))

def cervo_astral():
    m = _m('cervo_astral', 'Cervo Astral'); P = 'astral'
    m.osso('corpo', (0, 15, 0), papel='corpo')
    m.cx('barril', (0, 15.4, -1.4), (7.4, 7.4, 13.6), P)
    m.cx('peito', (0, 16, 4.6), (8, 8.6, 6), P, (-8, 0, 0)); m.cx('garupa', (0, 15.8, -7), (8, 7.8, 5), P, (8, 0, 0)); m.cx('ventre', (0, 11.6, -1), (6, 1.4, 11), 'marfim'); m.cx('peitilho', (0, 14.6, 8), (5, 7, 2), 'marfim', (-14, 0, 0))
    for i, (x, y, z) in enumerate(((3.75, 17, 2), (3.75, 16, -2), (3.75, 17.6, -5), (4.05, 15.6, -7), (3.75, 14.4, .4))):
        for l in (-1, 1): m.cx('estrela', (l * x, y, z), (.5, 1.1, 1.1), 'estrela:chapado@4', brilho=12, sem_id=f'es{i % 2}')
    m.cx('lua_dorso', (0, 19.4, -1), (2.2, .7, 10), 'fatuo:chapado@4', brilho=10)
    m.osso('cabeca', (0, 18, 6), papel='cabeca')
    m.cx('pescoco', (0, 21, 8), (4.6, 9.6, 4.8), P, (24, 0, 0)); m.cx('crina', (0, 22, 5.4), (2, 9, 2.4), 'marfim', (24, 0, 0)); m.cx('cranio', (0, 26, 10.6), (5.4, 5.2, 6), P, (8, 0, 0)); m.cx('focinho', (0, 24.8, 14.6), (3.6, 3.4, 4.4), 'marfim', (8, 0, 0)); m.cx('nariz', (0, 25.6, 16.8), (2.4, 1.6, .8), 'vazio:chapado@1', (8, 0, 0)); m.losango('marca', (0, 28, 13.4), 2, .8, 'fatuo', brilho=14)
    for l, s in lados():
        m.cx('olho', (l * 2.75, 26.4, 12), (.5, 1.6, 1.4), 'estrela:chapado@5', brilho=14, sem_id='ol'); m.cx('orelha', (l * 4.2, 28, 9), (4, 2, 1), P, (0, l * 16, l * 22), sem_id='or')
        G = [(l * 1.6, 28), (l * 3.4, 31.6), (l * 7, 34), (l * 8, 38.4), (l * 5.8, 42)]
        m.curva('galhada_' + s, G, [1.7, 1.6, 1.4, 1.1], [1.7, 1.6, 1.4, 1.1], 'lua:madeira@3.4', z=9, sobra=.4, brilho=8)
        for i, (a, b) in enumerate((((3.4, 31.6), (2, 35.6)), ((7, 34), (11, 35.4)), ((7.8, 38), (11, 40.4)))): m.segmento(f'ponta_{i + 1}', (l * a[0], a[1]), (l * b[0], b[1]), 1.1, 1.1, 'fatuo:chapado@4', z=9, sobra=.35, brilho=12, sem_id=f'pg{i}')
    m.osso('astro', (0, 37, 9), pai='cabeca', papel='segmento'); m.curva('crescente', arco(0, 37, 2.6, 200, 430, 5), [.8, 1.4, 1.7, 1.4, .8], [.8, 1.1, 1.2, 1.1, .8], 'estrela', z=9, sobra=.35, brilho=15); m.segmento('fio_e', (-2.4, 36), (-7.2, 35.6), .5, .5, 'fatuo:chapado@3', z=9, brilho=12, sem_id='fi'); m.segmento('fio_d', (2.2, 38), (7.6, 37), .5, .5, 'fatuo:chapado@3', z=9, brilho=12, sem_id='fi')
    for l, s in lados():
        for q, z in (('f', 4.6), ('t', -7)):
            m.osso(f'perna_{q}{s}', (l * 2.7, 12.6, z), papel=f'perna_{q}{s}'); m.caixa('coxa', (l * 2.7 - 1.7, 8, z - 1.9), (l * 2.7 + 1.7, 14, z + 1.9), P); m.caixa('canela', (l * 2.7 - 1, 2, z - 1), (l * 2.7 + 1, 8.4, z + 1), P); m.caixa('meia', (l * 2.7 - 1.25, 1.4, z - 1.25), (l * 2.7 + 1.25, 5, z + 1.25), 'marfim'); m.caixa('casco', (l * 2.7 - 1.45, 0, z - 1.4), (l * 2.7 + 1.45, 1.8, z + 1.8), 'fatuo:chapado@3', brilho=10)
    m.osso('cauda', (0, 18, -9.4), papel='cauda'); m.cx('cauda', (0, 16.6, -10.6), (2.6, 5, 1.8), P, (30, 0, 0)); m.cx('cauda_luz', (0, 14.2, -12), (1.8, 3, 1.4), 'fatuo', (30, 0, 0), brilho=11)
    return m

def lobo_gigante():
    m = _m('lobo_gigante', 'Lobo Gigante'); P = 'pelo_cinza'
    m.osso('corpo', (0, 13, 0), papel='corpo')
    m.cx('barril', (0, 13.4, -2.4), (8, 8.4, 14), P); m.cx('peito', (0, 14, 4.6), (10, 10.4, 7.4), P, (-6, 0, 0)); m.cx('garupa', (0, 13.4, -8), (8.6, 8, 5), P, (6, 0, 0)); m.cx('ventre', (0, 9, -2), (6.4, 1.6, 12), 'marfim:pelo@2.2'); m.cx('peitilho', (0, 11, 7.8), (6.4, 6, 2), 'pelo_cinza:pelo@3.6', (-16, 0, 0))
    for i, (z, y, h) in enumerate(((6, 19.6, 4.6), (3, 19, 4.2), (-.4, 17.8, 3.4), (-4, 17.2, 2.6))): m.cx('juba', (0, y, z), (5 - i * .8, h, 3.6), P + ':pelo@1.6', (-28, 0, 0), sem_id=f'ju{i}')
    for l in (-1, 1):
        for i, (y, z) in enumerate(((16.6, 6.6), (13, 7))): m.cx('tufo', (l * 5.4, y, z - 1.4), (2, 4.6, 4.4), P + ':pelo@3.2', (-14, 0, l * 12), sem_id=f'tf{i}')
    m.cx('cicatriz', (4.08, 14.6, -3), (.3, 1, 5.4), 'pele:chapado@2', (30, 0, 0))
    m.osso('cabeca', (0, 16, 7), papel='cabeca')
    m.cx('pescoco', (0, 16.6, 8), (7.4, 8, 5), P, (-20, 0, 0)); m.cx('cranio', (0, 19, 12), (8, 7, 7), P); m.cx('testa', (0, 22, 11.4), (5, 1.6, 6), P + ':pelo@1.8', (8, 0, 0)); m.cx('focinho', (0, 18, 17.6), (4.4, 3.4, 5.6), P + ':pelo@3.4', (4, 0, 0)); m.cx('nariz', (0, 19.2, 20.4), (2.6, 1.6, 1), 'vazio:chapado@0'); m.cx('ponte', (0, 20, 16.8), (2, 1, 4.6), P + ':pelo@1.8', (8, 0, 0))
    for l in (-1, 1):
        m.cx('orelha', (l * 3, 24, 10.6), (2.8, 4.8, 1.6), P, (-8, l * 12, l * -12), sem_id='or'); m.cx('orelha_int', (l * 3, 23.6, 11.4), (1.4, 3, .6), 'pele:chapado@2', (-8, l * 12, l * -12), sem_id='oi'); m.cx('olho', (l * 2.5, 20, 15.4), (1.8, 1.1, .6), 'ambar:chapado@4', (0, 0, l * 14), brilho=13, sem_id='ol')
        m.cx('bochecha', (l * 4, 17, 11.4), (2, 5.4, 5), P + ':pelo@3.6', (0, 0, l * 14), sem_id='bc'); m.cx('presa', (l * 1.6, 15.9, 19.4), (.9, 2, .9), 'osso:chapado@4', sem_id='ps')
    m.osso('mandibula', (0, 16.6, 14.6), pai='cabeca', papel='mandibula'); m.cx('mandibula', (0, 15.8, 17), (3.8, 1.5, 5.4), P + ':pelo@2.8', (6, 0, 0)); m.cx('lingua', (0, 16.6, 17), (2, .4, 4), 'pele:chapado@3', (6, 0, 0))
    for l, s in lados():
        for q, z, w in (('f', 5, 4), ('t', -8, 3.6)):
            m.osso(f'perna_{q}{s}', (l * 3.4, 11, z), papel=f'perna_{q}{s}'); m.caixa('coxa', (l * 3.4 - w / 2, 5.4, z - w / 2 - (.6 if q == 't' else 0)), (l * 3.4 + w / 2, 12.6, z + w / 2 + .4), P); m.caixa('canela', (l * 3.4 - 1.4, 1, z - 1.6), (l * 3.4 + 1.4, 6, z + 1.2), P + ':pelo@3'); m.caixa('pata', (l * 3.4 - 2, 0, z - 1.8), (l * 3.4 + 2, 2, z + 2.8), P + ':pelo@3.6')
            for k in (-1.2, 0, 1.2): m.caixa('garra', (l * 3.4 + k - .4, 0, z + 2.6), (l * 3.4 + k + .4, 1, z + 3.8), 'vazio:chapado@1', sem_id='ga')
    m.osso('cauda', (0, 16, -10), papel='cauda'); m.cx('cauda', (0, 13.8, -12.6), (3, 3, 6), P, (-38, 0, 0)); m.cx('cauda2', (0, 9.8, -15.4), (4.2, 4.2, 6.6), P + ':pelo@2', (-58, 0, 0)); m.cx('cauda_ponta', (0, 6.8, -16.8), (2.8, 2.8, 2.6), 'marfim:pelo@3', (-58, 0, 0))
    return m

def duende_ladrao():
    m = _m('duende_ladrao', 'Duende Ladrão'); P = 'pele_verde'
    m.osso('corpo', (0, 6, 0), papel='corpo')
    m.cx('tronco', (0, 8.6, 0), (6.6, 6.4, 4.6), 'couro', (10, 0, 0)); m.cx('cinto', (0, 6.2, -.2), (7.2, 1.6, 5.2), 'vazio:couro@2', (10, 0, 0)); m.losango('fivela', (0, 6.2, 2.5), 1.8, .8, 'ouro'); m.cx('gola', (0, 11.6, .8), (7.4, 1.6, 5.6), 'pano_verm', (10, 0, 0)); m.segmento('tira', (-3, 10.8), (3, 6.6), 1.1, .7, 'vazio:couro@2', z=2.6)
    m.osso('saco', (0, 10, -3), papel='corpo'); m.cx('saco', (.6, 9.4, -5.4), (7.6, 8, 6), 'pano_cru:pano@2.6', (12, 0, 6)); m.cx('saco_boca', (.8, 14, -3.8), (3.8, 2.2, 3.4), 'pano_cru:pano@2.2', (12, 0, 6)); m.cx('corda', (.8, 13, -4), (4.4, 1, 4), 'couro', (12, 0, 6)); m.cx('remendo', (4.5, 9, -5.4), (.4, 3, 3), 'pano_azul:pano@2.6', (12, 0, 6)); m.cx('moeda', (-1, 14.8, -2.6), (2, .7, 2), 'ouro', (24, 20, 0)); m.cx('castical', (2.4, 15.6, -4.4), (1, 4, 1), 'ouro', (0, 0, -14))
    m.osso('cabeca', (0, 11.6, 1), papel='cabeca')
    m.cx('cranio', (0, 14.6, 2.2), (7.6, 6, 6.6), P); m.cx('queixo', (0, 12, 4), (5, 1.8, 3.6), P + ':chapado@2.4'); m.cx('nariz', (0, 13.8, 6.8), (1.9, 2, 4.4), P + ':chapado@3.6', (18, 0, 0)); m.cx('verruga', (.9, 14.6, 8), (.7, .7, .7), 'pele:chapado@2')
    m.cx('capuz', (0, 17.4, 1.2), (8.4, 2.4, 7), 'pano_verm:pano@2'); m.cx('capuz_tras', (0, 14.6, -1.6), (8.2, 6.4, 1.8), 'pano_verm:pano@2'); m.cx('capuz_ponta', (0, 17.4, -4), (3.4, 2.8, 5), 'pano_verm:pano@2', (24, 0, 0)); m.cx('capuz_fim', (0, 15.4, -7), (1.8, 2, 3), 'pano_verm:pano@2', (52, 0, 0)); m.cx('mascara', (0, 15.6, 5.5), (7.8, 1.8, .5), 'vazio:pano@1')
    for l in (-1, 1): m.cx('olho', (l * 1.9, 15.6, 5.8), (1.5, 1, .4), 'estrela:chapado@4', brilho=9, sem_id='ol'); m.cx('orelha', (l * 6, 15, 1.6), (6, 2.6, 1), P, (0, l * 18, l * 16), sem_id='or'); m.cx('orelha_ponta', (l * 9, 16, .6), (2.4, 1.4, .8), P + ':chapado@2.4', (0, l * 18, l * 24), sem_id='op'); m.cx('dente', (l * 1.3, 13, 5.9), (.8, 1.3, .5), 'osso:chapado@4', sem_id='dt')
    m.cx('brinco', (8.2, 13.6, .8), (.6, 1.8, 1.2), 'ouro')
    for l, s in lados():
        m.osso('braco_' + s, (l * 4, 10.8, .4), papel='braco_' + s); m.cx('braco', (l * 4.6, 8.4, .6), (2.2, 5.4, 2.4), 'pano_verm:pano@2.6', (0, 0, l * 8)); m.cx('mao', (l * 5, 4.8, 1), (2, 3, 2.2), P, (0, 0, l * 4))
        if l > 0: m.cx('adaga_cabo', (5, 4, 2.6), (1, 1, 2.6), 'couro'); m.cx('adaga_guarda', (5, 4, 3.8), (2.4, 1.4, .7), 'ouro'); m.cx('adaga', (5, 4, 6.4), (.7, 1.6, 5), 'aco'); m.cx('adaga_ponta', (5, 4, 9.2), (.6, .9, 1.4), 'aco:metal@4')
        m.osso('perna_f' + s, (l * 1.8, 5.6, 0), papel='perna_f' + s); m.caixa('calca', (l * 1.8 - 1.5, 2.4, -1.5), (l * 1.8 + 1.5, 6.4, 1.5), 'pano_azul:pano@1.8'); m.caixa('canela', (l * 1.8 - 1, .8, -1), (l * 1.8 + 1, 3, 1), P); m.caixa('pe', (l * 1.8 - 1.5, 0, -1.4), (l * 1.8 + 1.5, 1.3, 3.4), P + ':chapado@2.6')
        for k in (-.9, .1, 1): m.caixa('dedo', (l * 1.8 + k - .35, 0, 3.2), (l * 1.8 + k + .35, .9, 4.2), P, sem_id='dd')
    return m

def vagalume_arcano():
    m = _m('vagalume_arcano', 'Vaga-lume Arcano', passivo=True); P = 'quitina_verde'
    m.osso('corpo', (0, 8, 0), papel='corpo')
    m.cx('torax', (0, 8, 1.4), (6, 5, 6), P); m.cx('escudo', (0, 10.4, 1.6), (6.6, 1.4, 5.4), 'laca:metal@2.6', (6, 0, 0)); m.cx('faixa', (0, 11.2, 1.6), (1.4, .8, 5.6), 'ouro', (6, 0, 0))
    m.cx('lanterna', (0, 7, -5), (6.6, 6, 7), 'estrela', (-12, 0, 0), brilho=15)
    for i, z in enumerate((-3.2, -5.4, -7.6)): m.cx('anel', (0, 7.1 - i * .46, z), (7.2 - i * .2, 6.6 - i * .2, .9), P, (-12, 0, 0), sem_id=f'an{i}')
    m.cx('ponta', (0, 6, -9.2), (3.6, 3.4, 2), 'estrela:gema@4', (-12, 0, 0), brilho=15)
    m.osso('cabeca', (0, 8, 4), papel='cabeca'); m.cx('cabeca', (0, 7.8, 6), (5, 4.4, 4), P)
    for l in (-1, 1):
        m.cx('olho', (l * 2.3, 8.4, 7.2), (2, 2.4, 2.4), 'fatuo:gema@3', brilho=8, sem_id='ol'); m.cx('antena', (l * 1.6, 11.6, 7.8), (.7, 4.4, .7), P, (36, 0, l * -20), sem_id='at'); m.cx('antena_ponta', (l * 2.3, 13.4, 9.2), (1.3, 1.3, 1.3), 'estrela', brilho=15, sem_id='ap'); m.cx('mandibula', (l * .9, 6, 8.4), (.7, .9, 1.4), 'laca', (0, l * -14, 0), sem_id='md')
        for i, z in enumerate((3.4, 1.4, -.6)): m.cx('pata', (l * 3.4, 4.8, z), (.8, 3.6, .8), P, (0, 0, l * 22), sem_id=f'pt{i}')
    for l, s in lados():
        A = ['.4444...', '433334..', '43553344', '43355334', '.4333334', '..44444.']; A = [r.replace('.', ' ') for r in A]; mp = {'4': ('asa', 2), '3': ('asa', 4), '5': ('fatuo', 3)}
        m.osso('asa_' + s, (l * 1.4, 10.8, 1), papel='asa_' + s); m.caixa('asa', (min(l * 1, l * 13), 11.4, -5), (max(l * 1, l * 13), 11.4, 4), 'asa', vazado=True, brilho=7, px={f: ([(c if l > 0 else c[::-1]) for c in [''.join(ch * 2 for ch in r)[2:14] for r in A for _ in (0, 1)][:9]], mp) for f in ('up', 'down')}); m.cx('raiz_asa', (l * 1.8, 11.2, .6), (2.2, .9, 2.4), P)
        m.osso('elitro_' + s, (l * 1.4, 10.8, 1.4), papel=''); m.cx('elitro', (l * 4.6, 12.6, -1), (4, .9, 6), 'laca:metal@2.6', (10, l * 26, l * 26))
    return m

def rei_lich():
    m = _m('rei_lich', 'Rei Lich'); T = 'crepusculo:pano@1.4'
    m.osso('corpo', (0, 14, 0), papel='flutua')
    m.cx('peito', (0, 21, 0), (9.4, 8, 5.4), T); m.cx('costelas', (0, 20.6, 2.6), (5.6, 6.4, 1), 'osso', px={'south': (['444444', '4....4', '444444', '4....4', '.4444.', '..44..'], {'.': ('vazio', 0), '4': ('osso', 4)})}); m.cx('alma', (0, 20.4, 2.4), (2.4, 2.6, 1.8), 'ectoplasma', brilho=15)
    m.cx('cintura', (0, 16.4, 0), (7.6, 2.4, 4.8), 'ouro:metal@2.4'); m.losango('fivela', (0, 16.4, 2.6), 3, 1, 'ectoplasma', brilho=12); m.cx('gola_tras', (0, 27, -2.6), (11, 6, 1.4), T, (-14, 0, 0)); m.cx('gola_borda', (0, 30, -3.5), (11.6, 1, 1.8), 'ouro', (-14, 0, 0))
    for l in (-1, 1): m.cx('gola_lado', (l * 5, 26, -.8), (1.2, 5.4, 4.4), T, (-8, 0, l * -16), sem_id='gl'); m.cx('ombreira', (l * 6.6, 25, 0), (5.4, 3, 6.6), 'sepulcro', (0, 0, l * -14), sem_id='ob'); m.cx('ombreira_borda', (l * 7, 23.6, 0), (5.8, 1, 7), 'ouro', (0, 0, l * -14), sem_id='oo'); m.cx('espinho', (l * 8.2, 27.6, 0), (1.4, 4, 1.4), 'osso', (0, 0, l * -20), sem_id='ep')
    m.osso('saia', (0, 16, 0), pai='corpo', papel='segmento'); m.caixa('saia', (-4.4, 8, -3), (4.4, 16, 3), T); m.cx('saia_frente', (0, 10, 3.2), (3.4, 11, .8), 'ouro:pano@1.4', px={'south': (['4334', '4.34', '43.4', '4334', '4.34', '43.4', '4334', '.44.'], {'.': ('vazio', 1), '3': ('violeta', 1), '4': ('ouro', 3)})})
    m.osso('barra', (0, 9, 0), pai='saia', papel='segmento'); m.caixa('barra', (-5, 3.4, -3.6), (5, 9, 3.6), T)
    for i, (x, z, h) in enumerate(((-4, 3, 3.6), (-1.4, 3.2, 2.4), (1.6, 3, 3.8), (4.2, 2.8, 2.6), (-4.4, -3, 2.8), (-.6, -3.2, 4), (3.4, -3, 3), (-4.6, 0, 3.4), (4.6, 0, 3.8))): m.caixa('trapo', (x - 1.2, 3.8 - h, z - .5), (x + 1.2, 4, z + .5), T, sem_id=f'tr{i % 3}')
    m.cx('nevoa', (0, 3, 0), (7, 1.4, 5), 'ectoplasma:fluxo@1.6', brilho=11)
    m.osso('cabeca', (0, 25.6, 0), pai='corpo', papel='cabeca')
    m.cx('cranio', (0, 30, .6), (6.6, 6, 6.6), 'osso'); m.cx('face', (0, 27.4, 2.4), (5, 2, 3.6), 'osso:metal@3.4'); m.cx('nariz', (0, 28.8, 4), (1, 1.2, .4), 'vazio:chapado@0'); m.cx('sobrancelha', (0, 31.4, 3.8), (6.2, 1, 1), 'osso:metal@4')
    for l in (-1, 1): m.cx('orbita', (l * 1.7, 30, 3.9), (2.2, 2, .4), 'vazio:chapado@0', sem_id='ob'); m.cx('olho', (l * 1.6, 30, 4.15), (1, 1, .4), 'ectoplasma:chapado@4', brilho=15, sem_id='ol')
    m.cx('coroa', (0, 33.6, .6), (7.6, 2, 7.6), 'ouro', px={'south': (['.r..r..r', '........'], {'r': ('ectoplasma', 4)})})
    for i, (x, z, h) in enumerate(((0, 4, 4.4), (-3.2, 3.8, 3), (3.2, 3.8, 3), (-3.6, .6, 3.4), (3.6, .6, 3.4), (-3, -2.8, 3), (3, -2.8, 3), (0, -3, 3.8))): m.cx('ponta', (x, 34 + h / 2, z), (1.3, h, 1.1), 'ouro', sem_id=f'pc{i % 2}')
    m.losango('joia', (0, 36, 4.5), 1.6, .9, 'ectoplasma', brilho=15)
    m.osso('mandibula', (0, 26.8, 1), pai='cabeca', papel='mandibula'); m.cx('mandibula', (0, 25.8, 2.4), (4.4, 1.3, 3.4), 'osso:metal@2.8'); m.cx('barba', (0, 23.6, 3.6), (2, 3.4, .8), 'marfim:pelo@2.6')
    for l, s in lados():
        m.osso('braco_' + s, (l * 6, 23.6, 0), pai='corpo', papel='braco_' + s); m.cx('manga', (l * 7.2, 19.4, 0), (4, 8.6, 4.6), T, (0, 0, l * 8)); m.cx('manga_borda', (l * 7.9, 15.2, 0), (4.8, 1.4, 5.4), 'ouro', (0, 0, l * 8)); m.cx('mao', (l * 8, 12.8, .4), (2, 4, 1.8), 'osso')
        for k in (-.8, 0, .8): m.cx('dedo', (l * 8 + k, 10.4, 1), (.6, 2.2, .7), 'osso:metal@3.4', (-16, 0, 0), sem_id='dd')
        if l > 0:
            m.caixa('cajado', (7.4, -1, 1), (8.8, 32, 2.4), 'ancestral:madeira@1.4'); m.cx('no', (8.1, 28, 1.7), (2.4, 2, 2.4), 'ouro')
            for k in (-1, 1): m.curva('garra', [(8.1 + k * .6, 30), (8.1 + k * 3, 32.4), (8.1 + k * 2.6, 36.4), (8.1 + k * 1, 38)], [1.2, 1.1, .8], [1.4, 1.2, .9], 'osso', z=1.7, sobra=.3, sem_id='gr')
            m.losango('orbe', (8.1, 34, 1.7), 2.8, 2.8, 'ectoplasma', brilho=15)
    return m

def raia_lunar():
    m = _m('raia_lunar', 'Raia Lunar', passivo=True); P = 'raia'
    m.osso('corpo', (0, 5, 0), papel='corpo')
    m.cx('disco', (0, 5, 0), (9, 3.4, 16), P); m.cx('dorso', (0, 6.8, -.4), (6, 1.6, 12), P + ':pelo@2'); m.cx('ventre', (0, 3.2, .4), (7, .8, 13), 'marfim'); m.cx('cara', (0, 5, 8.4), (7, 2.8, 2), P + ':pelo@3'); m.cx('boca', (0, 4.2, 9.5), (4.4, .8, .4), 'vazio:chapado@1')
    for x, z in ((-1.6, 2.4), (-2.2, .4), (-1.6, -1.6), (.2, 3), (.2, -2.2)): m.cx('luar', (x, 7.7, z), (1.6, .5, 1.6), 'estrela:chapado@4', brilho=13, sem_id='lu')
    for l, s in lados():
        m.cx('olho', (l * 3.8, 5.8, 8), (1.2, 1.4, 1.4), 'fatuo:chapado@4', brilho=12, sem_id='ol'); m.cx('chifre', (l * 2.9, 4.8, 11), (1.6, 1.4, 4), P + ':pelo@3.4', (0, l * -12, 0), sem_id='cf')
        m.osso('nadadeira_' + s, (l * 4, 5, 0), papel='nadadeira_' + s)
        m.cx('asa_1', (l * 7, 5, .4), (6.4, 2.2, 13.4), P); m.cx('asa_2', (l * 11.6, 5, -.8), (5, 1.6, 9.6), P + ':pelo@3'); m.cx('asa_3', (l * 15, 5, -2.6), (3.4, 1.1, 5.4), P + ':pelo@3.4'); m.cx('asa_ponta', (l * 17, 5, -4.2), (2, .8, 2.6), 'fatuo:chapado@3', brilho=10); m.cx('bordo', (l * 8.4, 5.1, 6.8), (8, 1.2, 1.4), 'fatuo:chapado@3', (0, l * 22, 0), brilho=9)
        for i, (x, z) in enumerate(((7, 2), (10, -1), (8, -4))): m.cx('pinta', (l * x, 6.2, z), (1.2, .5, 1.2), 'estrela:chapado@4', brilho=12, sem_id='pi')
    pai = 'corpo'
    for i, (z, w) in enumerate(((-7.6, 2.6), (-13, 1.8), (-18.4, 1.2))):
        n = f'cauda{i + 1}'; m.osso(n, (0, 5, z), pai=pai, papel='segmento'); m.cx('cauda', (0, 5, z - 2.8), (w, w * .8, 6), P + ':pelo@2.4', sem_id=f'cd{i}'); pai = n
    m.cx('ferrao', (0, 5, -24.4), (2.2, .9, 2.4), 'fatuo:gema@3', (0, 45, 0), brilho=13)
    return m

def caranguejo_coral():
    m = _m('caranguejo_coral', 'Caranguejo de Coral'); P = 'coral'
    m.osso('corpo', (0, 6, 0), papel='corpo')
    m.cx('casco', (0, 6.6, 0), (13, 4, 9.4), P); m.cx('casco_topo', (0, 8.8, -.6), (10, 2, 7), P + ':metal@3.4'); m.cx('ventre', (0, 4.6, .2), (9.6, 1.6, 7), 'concha'); m.cx('testa', (0, 7, 5), (8, 2, 1.6), P + ':metal@2.4')
    for x, z, h, a, mt in ((-3, -1.6, 6, 14, 'petala:chapado@3'), (-.8, -2.6, 8, -4, 'violeta:chapado@3'), (2.6, -1.4, 5.4, -16, 'ambar:chapado@3')):
        m.cx('coral', (x, 9 + h / 2, z), (1.8, h, 1.8), mt, (0, 0, a), brilho=5); m.cx('coral_ramo', (x + 1.6, 9 + h * .62, z), (3, 1.3, 1.3), mt, (0, 0, a + 40), brilho=5); m.cx('coral_ponta', (x - math.sin(math.radians(a)) * h * .5, 9.4 + h, z), (2.4, 1.4, 2.4), mt, (0, 20, a), brilho=6)
    m.cx('alga', (4.8, 11, 1.4), (.8, 4.4, 1.8), 'folha:chapado@3', (0, 0, -12)); m.losango('estrela_mar', (-4.4, 10, 2.2), 2.2, 1, 'ambar')
    for l in (-1, 1): m.cx('haste', (l * 2.2, 9.6, 4.8), (1, 3.4, 1), P, (12, 0, 0), sem_id='hs'); m.cx('olho', (l * 2.2, 11.8, 5.3), (1.9, 1.9, 1.9), 'vazio:chapado@1', sem_id='ol'); m.cx('brilho', (l * 2.2 - .4, 12.2, 6.3), (.7, .7, .3), 'perola:chapado@5', sem_id='br')
    for l, s in lados():
        k = 1.25 if l > 0 else 1
        m.osso('braco_' + s, (l * 6, 6.4, 3.6), papel='braco_' + s); m.cx('braco', (l * 7.6, 6, 5), (4, 2.4, 2.6), P, (0, l * -36, 0)); m.cx('pinca', (l * 8.4, 6.2, 9), (3.8 * k, 3.6 * k, 5), P + ':metal@3.2'); m.cx('pinca_alta', (l * (8.4 - .7), 7.2, 13), (1.8 * k, 1.6 * k, 4.6), 'concha:metal@4', (-8, l * -8, 0)); m.cx('pinca_baixa', (l * (8.4 + .6), 5, 12.6), (1.6 * k, 1.4 * k, 4), 'concha:metal@3', (8, l * 6, 0))
        for i, (z, ry) in enumerate(((2, 20), (-.6, 0), (-3.2, -22))):
            m.osso(f'pata{i}{s}', (l * 5.8, 5.6, z), papel='perna_f' + ('e' if (i % 2 == 0) == (l < 0) else 'd'))
            with m.giro(0, -l * ry, 0, em=(l * 5.6, 5.6, z)): m.cx('femur', (l * 8, 6.6, z), (5.4, 1.7, 1.7), P, (0, 0, l * 24)); m.cx('tibia', (l * 10.9, 3.9, z), (1.4, 7.4, 1.4), P + ':metal@3.2', (0, 0, l * 14)); m.cx('ponta', (l * 11.8, .8, z), (1, 1.8, 1), 'vazio:chapado@2', (0, 0, l * 14))
    return m

RIGS = [cervo_astral, lobo_gigante, duende_ladrao, vagalume_arcano, rei_lich, raia_lunar, caranguejo_coral]

# ------------------------------------------------------------ mimic: dois modelos fixos que o plugin alterna
def _bau(m, tampa_y, aberto):
    m.caixa('base', (1, 0, 1), (15, 9, 15), 'carvalho'); 
    for x in (2.6, 11.2): m.caixa('cinta', (x, 0, .6), (x + 2.2, 9.1, 15.4), 'ferro', sem_id='ci')
    m.caixa('rodape', (.5, 0, .5), (15.5, 1.6, 15.5), 'ferro:metal@2.2')

def mimic():
    m = Modelo('mimic', nome='Mimic', raca='mundo', familia='criatura', raridade='criatura'); m.grupo('bau'); _bau(m, 9, False)
    m.caixa('tampa', (1, 9, 1), (15, 13, 15), 'carvalho'); m.caixa('tampa_topo', (1.6, 12.8, 2.4), (14.4, 14.2, 13.6), 'carvalho')
    for x in (2.6, 11.2): m.caixa('cinta_tampa', (x, 9.2, .6), (x + 2.2, 14.5, 15.4), 'ferro', sem_id='ct')
    m.caixa('fecho', (6.4, 6.6, 15), (9.6, 11.4, 16.2), 'ouro', px={'south': (['444', '4v4', '4v4', '333', '222'], {'v': ('vazio', 0)})}); m.caixa('fresta', (3.4, 8.7, 14.8), (6.2, 9.3, 15.1), 'vazio:chapado@0'); m.caixa('fresta2', (9.8, 8.7, 14.8), (12.6, 9.3, 15.1), 'vazio:chapado@0'); return m

def mimic_acordado():
    m = Modelo('mimic_acordado', nome='Mimic acordado', raca='mundo', familia='criatura', raridade='criatura'); m.grupo('bau'); _bau(m, 9, True)
    m.caixa('goela', (2.6, 8.6, 2.6), (13.4, 9.3, 13.4), 'sangue:chapado@1')
    for i, x in enumerate((2, 4.6, 7.2, 9.8, 12.4)): m.cx('dente_baixo', (x + .8, 10, 14), (1.6, 3.2 + (i % 2) * .8, 1.4), 'osso', (0, 0, (-6, 4, 0, -4, 6)[i]), sem_id=f'db{i % 2}')
    for z in (4, 7.4, 10.8):
        for x in (1.9, 14.1): m.cx('dente_lado', (x, 9.9, z), (1.3, 2.8, 1.6), 'osso', sem_id='dl')
    m.cx('lingua', (8, 9.6, 11), (4, 1.4, 9), 'laca:chapado@2', (8, 0, 0)); m.cx('lingua_2', (8.4, 7.2, 16.4), (3.6, 5.4, 1.3), 'laca:chapado@2.6', (-10, 0, 6)); m.cx('lingua_ponta', (8.8, 4, 17.4), (2.6, 2.4, 1.2), 'laca:chapado@3.4', (-24, 0, 10))
    m.grupo('tampa')
    with m.giro(-38, 0, 0, em=(8, 9, 1.4)):
        m.caixa('tampa', (1, 9.4, 1), (15, 13.4, 15), 'carvalho'); m.caixa('tampa_topo', (1.6, 13.2, 2.4), (14.4, 14.6, 13.6), 'carvalho'); m.caixa('ceu', (2.6, 8.9, 2.4), (13.4, 9.6, 13.6), 'sangue:chapado@1')
        for x in (2.6, 11.2): m.caixa('cinta_tampa', (x, 9.6, .6), (x + 2.2, 14.9, 15.4), 'ferro', sem_id='ct')
        for i, x in enumerate((3.2, 5.8, 8.4, 11)): m.cx('dente_alto', (x + .8, 8.2, 14), (1.5, 3.4 - (i % 2) * .8, 1.3), 'osso', sem_id=f'da{i % 2}')
        for l in (-1, 1): m.cx('olho', (8 + l * 3.6, 10.8, 15.2), (3.4, 2.8, 1.4), 'vazio:chapado@0', (0, 0, l * 12), sem_id='ol'); m.cx('iris', (8 + l * 3.4, 10.7, 15.8), (1.5, 1.9, .8), 'ambar:chapado@4', brilho=15, sem_id='ir')
        m.caixa('fecho', (7, 9.2, 15), (9, 12, 16), 'ouro')
    for l in (-1, 1): m.cx('braco', (8 + l * 8, 4.4, 9), (2, 2, 6), 'casca', (18, l * 14, 0), sem_id='bk'); m.cx('garra', (8 + l * 8.9, 2.8, 13), (2.6, 2, 3), 'osso:metal@3', (24, l * 14, 0), sem_id='gk')
    return m

FIXOS = [mimic, mimic_acordado]
