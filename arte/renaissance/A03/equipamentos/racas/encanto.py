"""Fada, kitsune, saci e arbóreo: pólen estelar, fogo de raposa, vento e seiva."""
from base import *

# ------------------------------------------------------------ fada: ramo, flor e asas de borboleta
ASA = ['  4444 ', ' 433334', '4335533', '4355553', '433553 ', ' 43333 ', '  4433 ', '   444 ']
ASINHA = [' 444 ', '43334', '43553', ' 4334', '  44 ']

def _asa_fada(m, l, y, px, cor='violeta', nome='asa', giro=26, incl=0):
    w, h = len(px[0]), len(px); a, b = (8, 8 + w) if l > 0 else (8 - w, 8); mapa = {'3': ('asa', 3), '4': ('asa', 0), '5': (cor, 3)}
    with m.giro(0, -l * giro, l * incl, em=(8, y, 8)): m.caixa(nome, (a, y - h / 2, 8), (b, y + h / 2, 8), 'asa', vazado=True, brilho=8, sem_id=nome, px={'south': ([r if l > 0 else r[::-1] for r in px], mapa), 'north': ([r if l < 0 else r[::-1] for r in px], mapa)})

def estrela(m, c, r, prof, mat, brilho=10):
    """Estrela de cinco pontas."""
    for i in range(5):
        a = 90 + 72 * i; t = math.radians(a); m.segmento(f'raio_{i + 1}', c[:2], (c[0] + math.cos(t) * r, c[1] + math.sin(t) * r), r * .52, prof - .04 * i, mat, z=c[2], brilho=brilho, sem_id='ra'); m.segmento(f'raio_ponta_{i + 1}', (c[0] + math.cos(t) * r * .9, c[1] + math.sin(t) * r * .9), (c[0] + math.cos(t) * r * 1.4, c[1] + math.sin(t) * r * 1.4), r * .24, prof * .7, mat + ':gema@4', z=c[2], brilho=brilho, sem_id='rp')

def fada_1():
    m = modelo('fada', 1, 'Varinha do Pólen Estelar', 'cajado', 'blaze_rod', esc3=.5)
    m.grupo('ramo'); m.curva('ramo', [(8, -10), (7.6, -2), (8.4, 6), (8, 12)], [1.8, 1.6, 1.4], [1.8, 1.6, 1.4], 'ancestral', sobra=.4); corda(m, -7, -3, 2.4, 'folha:cinta'); m.curva('gavinha', [(8.4, 5), (10.6, 6.6), (10, 8.6)], [1, .8], [1, .8], 'folha:chapado@3', sobra=.2)
    m.grupo('botao')
    for l in (-1, 1): m.segmento('sepala', (8 + l * .8, 11.4), (8 + l * 2.4, 14.6), 1.6, 2.2, 'folha', sem_id='sp')
    estrela(m, (8, 16, 8), 3, 1.6, 'estrela', 9); folha(m, 7.4, 1, 8, 50, px=FOLHINHA)
    return m

def fada_2():
    m = modelo('fada', 2, 'Varinha do Pólen Estelar II', 'cajado', 'blaze_rod', esc3=.52)
    m.grupo('ramo'); m.curva('ramo', [(8.4, -11), (7.6, -3), (8.6, 5), (8, 13)], [1.8, 1.8, 1.4], [1.8, 1.8, 1.4], 'ancestral', sobra=.4); m.curva('hera', [(6.6, -8), (9.4, -5), (6.8, -1), (9.8, 3), (7, 7), (9, 11)], .9, 2.2, 'folha:chapado@3', sobra=.2)
    folha(m, 9.4, -4, 8.6, -60, px=FOLHINHA); folha(m, 6.6, 1, 7.6, 60, px=FOLHINHA, nome='folha2')
    m.grupo('flor')
    for i in range(6):
        a = 60 * i + 30; t = math.radians(a); x, y = 8 + math.cos(t) * 3.7, 17 + math.sin(t) * 3.7
        m.cx(f'petala_{i + 1}', (x, y, 8), (3.6, 4.2, 1.4 - .05 * i), 'petala:pano@3.2' if i % 2 else 'petala:pano@2.6', (0, 0, a - 90), sem_id=f'pe{i % 2}')
        m.cx(f'petala_borda_{i + 1}', (8 + math.cos(t) * 6, 17 + math.sin(t) * 6, 8), (2.2, 1.4, 1.1), 'petala:pano@4.4', (0, 0, a - 90), sem_id='pb')
    m.losango('polen', (8, 17, 8), 2.8, 3.4, 'estrela', brilho=11); m.caixa('miolo', (6.6, 15.6, 6.8), (9.4, 18.4, 9.2), 'ambar', brilho=8)
    return m

def fada_3():
    m = modelo('fada', 3, 'Varinha do Pólen Estelar III', 'cajado', 'blaze_rod', esc3=.54)
    m.grupo('ramo'); cabo(m, -10, 13, 'prata', 1.6, 1.6); m.curva('hera', [(6.8, -8), (9.2, -5), (6.8, -2), (9.2, 1), (6.8, 4), (9.2, 7), (7, 10)], .9, 2.2, 'violeta:chapado@3', sobra=.2, brilho=6)
    for y in (-10.6, 10.6): m.losango('no', (8, y, 8), 2.6, 2.4, 'ouro', sem_id=f'no{y}')
    m.cx('conta', (8, -12.6, 8), (1.6, 3, 1.6), 'violeta', brilho=9)
    m.grupo('asas')
    for l in (-1, 1): _asa_fada(m, l, 20, ASA, 'violeta', 'asa_alta', 22, 16); _asa_fada(m, l, 14.4, ASINHA, 'petala', 'asa_baixa', 22, -16)
    m.grupo('corpo'); m.caixa('corpo', (7.2, 12.4, 7.2), (8.8, 22, 8.8), 'ouro'); estrela(m, (8, 18, 8), 3.4, 3, 'estrela', 13)
    for l in (-1, 1): m.curva('antena', [(8 + l * .5, 21.4), (8 + l * 1.8, 24), (8 + l * 3.4, 25)], [.8, .8], [.8, .8], 'ouro', sobra=.2, sem_id='an'); m.losango('antena_ponta', (8 + l * 3.6, 25.2, 8), 1.4, 1.2, 'estrela', brilho=12, sem_id='ap')
    return m

# ------------------------------------------------------------ kitsune: leque de guerra
def _leque(m, n, abre, comp, haste, papel, y=2, larg=4.4, desenho=None, brilho=0, ponta=None):
    """Leque: varetas finas na frente e gomos de papel atrás, em ângulos iguais."""
    for i in range(n):
        a = -abre / 2 + abre * i / (n - 1); r = math.radians(a); s, c = math.sin(r), math.cos(r); P = lambda d: (8 + s * d, y + c * d)
        m.segmento(f'gomo_{i + 1}', P(comp * .42), P(comp), larg, .9 + .06 * (i % 2), papel[i % len(papel)], z=7.7, sobra=0, sem_id=f'go{i % len(papel)}', brilho=0)
        if desenho: m.segmento(f'faixa_{i + 1}', P(comp * .74), P(comp * .86), larg + .1, 1.3 + .06 * (i % 2), desenho, z=7.7, sobra=0, sem_id='fx', brilho=brilho)
        m.segmento(f'vareta_{i + 1}', P(0), P(comp + .8), 1, 1 + .05 * (i % 2), haste, z=8.5, sobra=0, sem_id='va')
        if ponta: m.cx(f'ponta_{i + 1}', (*P(comp + 1), 8.2), (2, 2, 1.4), ponta, (0, 0, 45 - a), sem_id='pt', brilho=brilho)
    m.losango('rebite', (8, y, 8.4), 2.4, 2.6, 'ouro')

def kitsune_1():
    m = modelo('kitsune', 1, 'Leque das Chamas de Raposa', 'espada', 'blaze_rod', pegada=(8, -2, 8), esc3=.56)
    m.grupo('leque'); _leque(m, 5, 70, 17, 'carvalho', ('papel',), larg=4.8, desenho='laca:pano@3'); m.grupo('cabo'); m.caixa('cabo', (6.8, -7, 7), (9.2, 3, 9.2), 'laca'); m.curva('cordao', [(8, -6.6), (9.4, -9), (8.6, -11.4)], .9, .9, 'pano_verm:cinta', sobra=.2); m.caixa('borla', (7.6, -14, 7.4), (9.6, -11, 9), 'pano_verm')
    return m

def kitsune_2():
    m = modelo('kitsune', 2, 'Leque das Chamas de Raposa II', 'espada', 'blaze_rod', pegada=(8, -2, 8), esc3=.56)
    m.grupo('leque'); _leque(m, 7, 112, 18, 'laca', ('papel', 'laca:pano@3'), larg=5, desenho='ouro:metal@3', ponta='ouro'); m.grupo('cabo'); m.caixa('cabo', (6.8, -8, 7), (9.2, 3, 9.2), 'laca'); anel(m, -8, 3.4, 3.4, 'ouro', 1.4); anel(m, -1, 3.2, 3.2, 'ouro', 1)
    m.curva('cordao', [(8, -7.6), (6.4, -10), (7.2, -12)], .9, .9, 'ouro', sobra=.2); m.losango('sino', (7.2, -13, 8), 2.2, 2, 'ouro')
    return m

def kitsune_3():
    m = modelo('kitsune', 3, 'Leque das Chamas de Raposa III', 'espada', 'blaze_rod', pegada=(8, -2, 8), esc3=.58)
    m.grupo('caudas')
    for i in range(9):
        a = -66 + 132 * i / 8; r = math.radians(a); s, c = math.sin(r), math.cos(r); P = lambda d, k=0: (8 + s * d + c * k, 3 + c * d - s * k); e = -1 if i < 4 else 1 if i > 4 else 0; z = 7.6 - .12 * abs(i - 4); f = 1 - .02 * abs(i - 4)
        m.curva(f'cauda_{i + 1}', [P(4), P(10, e * .5), P(15 * f, e * .2)], [2.6, 3.6], [1.2, 1.4], 'laca' if i % 2 else 'laca:metal@3.2', z=z, sobra=.4, sem_id='ca'); m.curva(f'fogo_{i + 1}', [P(14.6 * f, e * .2), P(17.6 * f, -e * .5), P(20 * f, e * .4)], [2.6, 1.4], [1.5, 1], 'fatuo', z=z, sobra=.3, brilho=13, sem_id='fo')
    m.grupo('mascara'); m.caixa('rosto', (4.6, 1.4, 8.2), (11.4, 6.8, 10.6), 'papel:chapado@4', px={'south': (['.22.22.', '..4.4..', 'v.444.v', '.v444v.', '...n...'], {'v': ('laca', 2), 'n': ('vazio', 0), '2': ('laca', 2), '4': ('papel', 5)})}); m.caixa('focinho', (6.4, .6, 9.8), (9.6, 3.4, 12), 'papel:chapado@4', px={'south': (['.4.', '3n3', '.r.'], {'n': ('vazio', 0), 'r': ('laca', 2)})})
    for l in (-1, 1): m.cx('orelha', (8 + l * 2.6, 7.8, 9.4), (2.2, 3.4, 1.4), 'papel:chapado@4', (0, 0, -l * 12), sem_id='or', px={'south': (['5.', 'v4', 'v4'], {'v': ('laca', 3)})})
    m.grupo('cabo'); m.caixa('cabo', (6.8, -9, 7), (9.2, 2, 9.2), 'pano_negro:cinta'); anel(m, -9.6, 3.6, 3.6, 'ouro', 1.6); m.losango('joia', (8, -11, 8), 2.8, 2.4, 'fatuo', brilho=12)
    m.curva('cordao', [(9, -8.6), (11, -10), (10.6, -12.6)], .9, .9, 'pano_verm:cinta', sobra=.2); m.caixa('borla', (9.6, -15.4, 7.2), (11.6, -12.4, 8.8), 'pano_verm')
    return m

# ------------------------------------------------------------ saci: taquara, carapuça e redemoinho
def _taquara(m, y0, y1, passo=6, larg=2.4):
    y = y0; i = 0
    while y < y1 - .5: t = min(y + passo, y1); m.caixa(f'gomo_{i + 1}', (8 - larg / 2, y, 8 - larg / 2), (8 + larg / 2, t, 8 + larg / 2), 'bambu', sem_id=f'gm{i}'); m.caixa(f'no_{i + 1}', (8 - larg / 2 - .4, t - .8, 8 - larg / 2 - .4), (8 + larg / 2 + .4, t, 8 + larg / 2 + .4), 'bambu:metal@4', sem_id='no'); y = t; i += 1

def _redemoinho(m, y, voltas, r0, r1, alt, mat='vento', brilho=6):
    """Espiral de vento em volta da haste, presa por ela."""
    n = voltas * 6
    for i in range(n):
        a, b = 60 * i, 60 * (i + 1); r = r0 + (r1 - r0) * i / n; q = r0 + (r1 - r0) * (i + 1) / n; ya, yb = y + alt * i / n, y + alt * (i + 1) / n
        p1, p2 = np.array([math.cos(math.radians(a)) * r, ya, math.sin(math.radians(a)) * r]), np.array([math.cos(math.radians(b)) * q, yb, math.sin(math.radians(b)) * q]); d = p2 - p1; L = float(np.linalg.norm(d))
        m.cx(f'vento_{i + 1}', (8 + (p1[0] + p2[0]) / 2, (ya + yb) / 2, 8 + (p1[2] + p2[2]) / 2), (L + .5, 1.2 + .9 * (i / n), .7), mat, (0, -math.degrees(math.atan2(d[2], d[0])), math.degrees(math.atan2(d[1], math.hypot(d[0], d[2])))), brilho=brilho, sem_id=f'v{i % 3}')

def saci_1():
    m = modelo('saci', 1, 'Bastão de Taquara', 'cajado', 'wooden_sword')
    m.grupo('taquara'); _taquara(m, -14, 24, 7.6); corda(m, -4, 4, 3, 'pano_verm:cinta')
    m.grupo('folhas'); L = ['  4', ' 44', ' 43', '433', '432', '42 ', '32 ', '3  ']; folha(m, 9.4, 16, 8, -48, px=L, mat='folha'); folha(m, 6.6, 9.4, 8, 46, px=[r[::-1] for r in L], mat='folha', nome='folha2'); m.segmento('broto', (8.8, 15), (11, 17), 1.2, 1.2, 'bambu')
    m.segmento('no_pano', (9, 1), (12, -2.6), 1.6, 1.2, 'pano_verm'); m.caixa('corte', (7, 24, 7), (9, 24.6, 9), 'bambu:chapado@1')
    return m

def saci_2():
    m = modelo('saci', 2, 'Bastão de Taquara II', 'cajado', 'stone_sword')
    m.grupo('taquara'); _taquara(m, -14, 18, 6.4, 2.6); corda(m, -5, 4.7, 3.2, 'pano_verm:cinta')
    m.grupo('cachimbo'); m.caixa('fornilho', (5, 17.6, 5), (11, 24, 11), 'casca'); m.caixa('aro', (4.6, 22.6, 4.6), (11.4, 24.4, 11.4), 'cobre'); m.caixa('brasa', (6, 24.2, 6), (10, 24.8, 10), 'brasa', brilho=12); m.curva('piteira', [(10.4, 19), (14, 19.4), (16.6, 22)], [1.8, 1.4], [1.8, 1.4], 'casca', sobra=.35); m.cx('boquilha', (17, 22.6, 8), (1.8, 2, 1.8), 'osso', (0, 0, -45))
    m.grupo('fumaca'); m.caixa('fumaca_1', (6.6, 24.6, 7), (8.6, 27, 9), 'seda:chapado@2', brilho=5); m.cx('fumaca_2', (8.8, 27.6, 8), (2.4, 2, 2), 'seda:chapado@3', brilho=5)
    folha(m, 6.4, 8, 8, 52, px=['4  ', '44 ', '34 ', '334', '234', ' 24', ' 23']); m.segmento('no_pano', (9, 0), (12.4, -3.4), 1.8, 1.2, 'pano_verm')
    return m

def saci_3():
    m = modelo('saci', 3, 'Bastão de Taquara III', 'cajado', 'iron_sword')
    m.grupo('taquara'); _taquara(m, -14, 16, 6, 2.6); corda(m, -5, 3, 3.2, 'pano_verm:cinta'); m.caixa('conteira', (6, -15.4, 6), (10, -12.8, 10), 'ouro')
    m.grupo('carapuca'); m.caixa('barra', (3.6, 15, 3.6), (12.4, 18, 12.4), 'pano_cru'); m.caixa('gorro', (4.2, 17.8, 4.2), (11.8, 21.6, 11.8), 'pano_verm'); m.cx('gorro_2', (8.8, 23, 8), (6, 4.4, 6), 'pano_verm', (0, 0, -16)); m.cx('gorro_3', (11, 25.4, 8), (4.2, 4, 4.2), 'pano_verm', (0, 0, -42)); m.cx('gorro_4', (13.6, 25.6, 8), (2.8, 3.4, 2.8), 'pano_verm', (0, 0, -100)); m.cx('pompom', (15.6, 24.6, 8), (2.6, 2.6, 2.6), 'estrela', brilho=9)
    for l in (-1, 1): m.caixa('olho', (8 + l * 2 - .8, 18.8, 11.6), (8 + l * 2 + .8, 20.2, 12.1), 'estrela:chapado@4', brilho=12, sem_id='ol')
    m.grupo('redemoinho'); _redemoinho(m, 3.4, 3, 1.9, 6, 10.6)
    m.segmento('elo_vento', (8, 13.2), (13.4, 13.8), .8, .7, 'vento', brilho=6)
    return m

# ------------------------------------------------------------ arbóreo: galho vivo, seiva e copa
def arboreo_1():
    m = modelo('arboreo', 1, 'Bastão de Seiva Viva', 'cajado', 'wooden_axe')
    m.grupo('galho'); m.curva('galho', [(9, -14), (7.4, -6), (8.4, 3), (7.2, 11), (8, 17)], [2.8, 2.6, 2.6, 2.8], [2.8, 2.6, 2.6, 2.8], 'casca', sobra=.5); m.segmento('toco', (8, 5), (11.4, 8), 1.8, 1.8, 'casca'); corda(m, -6, 1, 3.4, 'musgo')
    m.grupo('forquilha'); m.curva('ramo_e', [(7.6, 16), (4.6, 19), (5, 23.6)], [2.2, 1.6], [2.2, 1.6], 'casca', sobra=.4); m.curva('ramo_d', [(8.4, 16), (11.4, 18.6), (11.8, 22)], [2, 1.4], [2, 1.4], 'casca', sobra=.4); m.cx('ambar', (8.2, 19.6, 8), (4, 4.4, 3.2), 'ambar', (0, 0, 8), brilho=7); m.segmento('gota', (8.2, 17.8), (8.6, 14.6), 1.4, 3, 'ambar', brilho=7)
    folha(m, 11.4, 8, 8, -46); folha(m, 5, 23.4, 8, 12, px=FOLHINHA, nome='folha2')
    return m

def arboreo_2():
    m = modelo('arboreo', 2, 'Bastão de Seiva Viva II', 'cajado', 'stone_axe')
    m.grupo('galho'); m.curva('galho', [(8.6, -14), (7.6, -5), (8.4, 4), (7.8, 12)], 2.8, 2.8, 'casca', sobra=.5); m.curva('cipo', [(6.2, -10), (10, -6), (6.4, -1), (10, 4), (6.4, 9)], 1, 3.4, 'folha:chapado@2', sobra=.25)
    m.grupo('voluta'); m.curva('voluta', [(7.8, 11), (4, 14.6), (3, 19.6), (5.6, 24.2), (10.4, 25), (13.4, 21.8), (12.4, 18)], [3, 3, 2.8, 2.4, 2, 1.4], [3, 2.8, 2.6, 2.4, 2, 1.6], 'casca', sobra=.5); m.segmento('fio', (8.6, 25), (8.4, 21), .9, .9, 'folha:chapado@2'); m.cx('ambar', (8.4, 18.6, 8), (4, 5.4, 3.6), 'ambar', brilho=10); m.cx('ambar_topo', (8.4, 21.6, 8), (2.6, 1.6, 2.6), 'casca')
    for x, y, a in ((3, 18, 70), (4.4, 23.4, 40), (9, 26, 0), (13.4, 22.6, -50)): folha(m, x, y, 8, a, nome=f'folha_{x}')
    m.caixa('musgo', (6, 10.4, 6.2), (10, 12, 9.8), 'musgo'); m.cx('cogumelo', (10.4, 8, 9.6), (3.2, 1.4, 3), 'pano_verm:chapado@3', px={'up': (['3.5', '5.3', '35.'], {'5': ('osso', 5), '3': ('pano_verm', 3)})}); m.caixa('talo', (9.4, 6.4, 8.8), (10.6, 7.6, 10), 'osso')
    return m

def arboreo_3():
    m = modelo('arboreo', 3, 'Bastão de Seiva Viva III', 'cajado', 'iron_axe', esc3=.64)
    m.grupo('tronco'); m.curva('tronco', [(8, -10), (8.4, 0), (7.6, 9), (8, 14)], [2.8, 2.8, 3.4], [2.8, 2.8, 3.4], 'casca', sobra=.5); m.segmento('veio', (8.2, -3), (7.8, 10), 1, 3.7, 'ambar:chapado@3', brilho=10)
    for i, (x, y) in enumerate(((5, -14), (8.6, -15.4), (11, -13.4))): m.curva(f'raiz_{i + 1}', [(8, -9.4), ((x + 8) / 2 - .4, -11.6), (x, y)], [1.8, 1.2], [1.8, 1.2], 'casca', sobra=.35)
    m.grupo('coracao'); m.cx('coracao', (8, 17.6, 8), (4.6, 5.6, 4.6), 'ambar', (0, 45, 0), brilho=13)
    for l in (-1, 1): m.curva('costela', [(8 + l * 1.4, 13), (8 + l * 4.4, 15.6), (8 + l * 4.2, 20.4), (8 + l * 1.4, 22.6)], [2.2, 2, 1.8], [2.2, 2, 2], 'casca', sobra=.45, sem_id='cs')
    for z in (4.6,): m.cx('costela_z', (8, 17.8, z), (1.6, 9, 1.6), 'casca', sem_id='cz'); m.caixa('laco', (7.2, 12.8, min(z, 8)), (8.8, 14.2, max(z, 8)), 'casca', sem_id='lc'); m.caixa('laco2', (7.2, 21.4, min(z, 8)), (8.8, 22.8, max(z, 8)), 'casca', sem_id='lc')
    m.grupo('copa'); m.caixa('copa', (2.6, 22, 3.6), (13.4, 27, 12.4), 'folha:musgo@2.6'); m.caixa('copa_2', (4.4, 26.6, 4.8), (11.8, 30.4, 11.2), 'folha:musgo@3.4'); m.caixa('copa_3', (-.4, 21, 5.4), (4, 25, 10.6), 'folha:musgo@2.2'); m.caixa('copa_4', (12, 20.4, 5), (16, 25, 10), 'folha:musgo@2.4'); m.caixa('copa_5', (5.6, 23, 2), (11, 27.4, 5), 'folha:musgo@2.2')
    for x, y, z in ((4.4, 25.6, 12.3), (11.2, 24, 12.3), (8, 28.6, 11.2), (14, 22.6, 10), (1.6, 23, 10.6)): m.cx('flor', (x, y, z), (1.8, 1.8, 1.2), 'petala:chapado@3', brilho=5, sem_id='fl', px={'south': (['45', '54'], {})})
    return m

ITENS = [fada_1, fada_2, fada_3, kitsune_1, kitsune_2, kitsune_3, saci_1, saci_2, saci_3, arboreo_1, arboreo_2, arboreo_3]
