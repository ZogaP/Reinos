"""Um escudo por raça, com contorno próprio: tampa de caixão, tábua de lei, folha, lua, engrenagem."""
from base import *

def _novo(raca, nome, raridade='raro'):
    return Modelo(f'{raca}_escudo', nome=nome, raca=raca, familia='escudo', raridade=raridade, base='shield')

def _disco(m, nome, r, mat, prof=1.6, z=8, cx=8, cy=8, **o):
    """Disco de pixel: quatro retângulos cruzados."""
    for i, k in enumerate((1, .8, .55, .28)):
        w = r * k; h = (r * r - w * w) ** .5 if k < 1 else r * .32; h = max(h, r * .3); m.caixa(f'{nome}_{i + 1}', (cx - w, cy - h, z - prof / 2), (cx + w, cy + h, z + prof / 2 - .04 * i), mat, sem_id=f'{nome}{i}', **o)

def gnomo_escudo():
    m = _novo('gnomo', 'Escudo da Escotilha')
    m.grupo('placa'); _disco(m, 'chapa', 8, 'cobre'); roda(m, 'aro', 8, 8, 8, 2.2, 2.6, 'latao', 12, 15); dentes(m, 'dente', 8, 8, 8.6, 2.6, 2.2, 'latao:metal@2.4', 12, 0, comp=1.8)
    m.grupo('escotilha'); roda(m, 'moldura', 8, 8, 4, 1.8, 2.4, 'latao', 8, 22.5, z=9); _disco(m, 'vidro', 3.4, 'violeta', .8, 9.2, brilho=6)
    for a in range(0, 360, 60): t = math.radians(a + 30); m.cx('rebite', (8 + math.cos(t) * 6, 8 + math.sin(t) * 6, 9), (1.2, 1.2, 1), 'latao:metal@4', sem_id='rb')
    alca(m); return m

def elfo_sombrio_escudo():
    m = _novo('elfo_sombrio', 'Escudo da Lua Negra', 'epico')
    m.grupo('lua')
    for l in (-1, 1): m.curva('crescente_' + ('e' if l < 0 else 'd'), [(8, -5), (8 + l * 4.6, -1), (8 + l * 6.6, 5), (8 + l * 6.2, 12), (8 + l * 3, 20)], [5, 5, 4.4, 2.6], [1.8, 1.8, 1.7, 1.5], 'crepusculo', sobra=.6)
    m.caixa('placa', (3.6, 0, 7.4), (12.4, 13, 8.6), 'crepusculo:metal@1.4'); m.losango('fundo', (8, 1, 8), 6, 1.4, 'crepusculo:metal@1.4')
    m.grupo('olho'); joia(m, (8, 7, 9), 5, 'prata', 'violeta', 2.4, brilho=11)
    for a in (-150, -90, -30, 30, 90, 150): t = math.radians(a); espinho(m, f'raio_{a}', (8 + math.cos(t) * 2, 7 + math.sin(t) * 2), (8 + math.cos(t) * 6, 7 + math.sin(t) * 6), 1.4, 1.6, 'prata', z=8.8, sem_id='ra')
    alca(m); return m

def goblin_escudo():
    m = _novo('goblin', 'Escudo de Tampa Roubada', 'incomum')
    m.grupo('tabuas')
    for i, (x, a, b, mt) in enumerate(((1.6, 1, 14, 'carvalho'), (4.8, -1.4, 16.6, 'sucata'), (8, -2, 17, 'carvalho'), (11.2, -.6, 15.4, 'carvalho'), (14.2, 2, 13.4, 'sucata'))): m.cx(f'tabua_{i + 1}', (x, (a + b) / 2, 8), (3, b - a, 1.5 + .1 * (i % 2)), mt, (0, 0, (-3, 2, 0, -2, 4)[i]))
    m.grupo('remendo'); m.cx('chapa', (5.4, 11, 9), (6, 4.6, 1), 'aco_velho', (0, 0, 14)); m.cx('faixa', (8, 3, 9), (15, 1.8, .9), 'sucata:metal@2', (0, 0, -5)); m.caixa('fechadura', (9, 6, 8.6), (13, 11, 10), 'ouro', px={'south': (['....', '.vv.', '.vv.', '..v.', '....'], {'v': ('vazio', 0)})})
    for x, y in ((3.4, 12), (7.4, 10), (2, 3.6), (14, 2.6)): m.cx('prego', (x, y, 9.6), (1, 1, .8), 'aco_velho:metal@4', sem_id='pg')
    m.segmento('flecha', (4, 16), (5, 21), .9, .9, 'carvalho', z=9); m.cx('pena', (5.2, 21.4, 9), (2.4, 2.6, .6), 'pano_verm:chapado@3', (0, 0, -12))
    alca(m); return m

def orc_escudo():
    m = _novo('orc', 'Escudo da Mandíbula')
    m.grupo('couro'); _disco(m, 'couro', 8.4, 'couro:pelo@2.4', 1.8, cy=8); roda(m, 'aro', 8, 8, 8.4, 2, 2.4, 'aco_velho', 10, 18)
    m.grupo('mandibula'); m.curva('mandibula', [(1.6, 9), (3, 3), (8, .6), (13, 3), (14.4, 9)], [2.6, 3, 3, 2.6], [2, 2.4, 2.4, 2], 'osso', z=9.4, sobra=.5)
    m.caixa('gengiva', (4.4, 2, 9), (11.6, 4.4, 10.8), 'laca:chapado@1')
    for x in (4.9, 7, 9, 11.1): m.caixa('dente', (x - .8, 3.4, 9.2), (x + .8, 6.2, 11), 'osso:metal@4', sem_id='dn')
    for l in (-1, 1): m.curva('presa', [(8 + l * 5, 4), (8 + l * 7.4, 8), (8 + l * 5.8, 13.4)], [3, 2], [2.8, 2], 'osso', z=10.2, sobra=.5, sem_id='pr'); m.cx('presa_ponta', (8 + l * 5.3, 14.6, 10.2), (1.2, 2.4, 1.4), 'osso:metal@4.6', (0, 0, l * 22), sem_id='pp')
    m.grupo('tinta'); m.segmento('pintura', (4.4, 14.4), (11.6, 9.4), 2, 2.1, 'sangue:chapado@3', z=8.1); m.segmento('pintura2', (11.6, 14.4), (4.4, 9.4), 2, 2.05, 'sangue:chapado@3', z=8.1)
    alca(m); return m

def meio_gigante_escudo():
    m = _novo('meio_gigante', 'Escudo do Umbral', 'epico')
    m.grupo('pedra'); m.caixa('laje', (1, -5, 6.6), (15, 18, 9.2), 'pedra'); m.cx('topo', (8, 18, 7.9), (10, 4, 2.4), 'pedra', (0, 0, 4)); m.caixa('base', (.2, -6.4, 6.2), (15.8, -3, 9.8), 'pedra:pedra@2.2')
    m.grupo('porta'); m.caixa('vao', (4.4, -3, 9), (11.6, 11, 9.5), 'basalto:chapado@0.6'); m.caixa('verga', (2.6, 10.6, 9), (13.4, 13.4, 10.6), 'pedra:pedra@3.4')
    for l in (-1, 1): m.caixa('coluna', (8 + l * 4.4 - 1.2, -3, 9), (8 + l * 4.4 + 1.2, 11, 10.4), 'pedra:pedra@3.2', sem_id='co')
    m.caixa('runa', (6, 1, 9.3), (10, 8, 9.8), 'basalto:chapado@0.6', brilho=12, px={'south': (['.cc.', 'c..c', '.cc.', '..c.', '.cc.', 'c...', '.ccc'], {'c': ('ectoplasma', 4)})}); m.caixa('musgo', (.6, 17, 6.4), (6, 19, 9.6), 'musgo'); m.caixa('musgo2', (11, -4, 9.6), (15.4, -2, 10.4), 'musgo')
    alca(m); return m

def draconiano_escudo():
    m = _novo('draconiano', 'Escudo da Escama-Mãe', 'epico')
    m.grupo('escamas')
    for i, (y, w) in enumerate(((16, 6), (12, 7.4), (8, 7.6), (4, 6.4), (0, 4.4), (-3.6, 2.2))):
        m.caixa(f'fileira_{i + 1}', (8 - w, y - 2.6, 7.2 + .18 * i), (8 + w, y + 2.4, 8.6 + .18 * i), 'escama', sem_id=f'f{i}')
        for x in np.arange(-w + 1.8, w - .9, 3.4): m.cx('ponta', (8 + float(x), y - 2.6, 7.9 + .18 * i), (2.2, 2.2, 1.3), 'escama:metal@3', (0, 0, 45), sem_id=f'pt{i % 2}')
    m.grupo('olho'); m.cx('palpebra', (8, 9, 10), (9, 5.4, 1.8), 'basalto', (0, 0, 0)); m.cx('iris', (8, 9, 10.6), (6.4, 3.4, 1.4), 'brasa:fluxo@3', brilho=13, px={'south': (['.ovvo.', 'ooovoo', '.ovvo.'], {'v': ('vazio', 0), 'o': ('brasa', 4)})})
    for l in (-1, 1): m.curva('chifre', [(8 + l * 5, 17), (8 + l * 8, 19), (8 + l * 8.4, 23)], [2.8, 1.8], [2.6, 1.8], 'osso', sobra=.4, sem_id='ch')
    alca(m); return m

def morto_vivo_escudo():
    m = _novo('morto_vivo', 'Tampa do Caixão')
    m.grupo('tampa'); m.caixa('meio', (3.4, -6, 7.2), (12.6, 19, 8.8), 'ancestral:madeira@2'); m.caixa('ombro', (1, 7, 7.24), (15, 13.6, 8.76), 'ancestral:madeira@2')
    for l in (-1, 1):
        m.segmento('borda_alta', (8 + l * 4.6, 19), (8 + l * 7, 12), 1.8, 2.4, 'sepulcro', sem_id='ba'); m.segmento('borda_baixa', (8 + l * 7, 12), (8 + l * 4.4, -6), 1.8, 2.4, 'sepulcro', sem_id='bb'); m.segmento('cheio', (8 + l * 5, 12), (8 + l * 3.4, -5), 3, 1.5, 'ancestral:madeira@2', sem_id='ce')
    m.caixa('topo', (3.4, 18.2, 6.8), (12.6, 20, 9.2), 'sepulcro'); m.caixa('pe', (3.6, -7, 6.8), (12.4, -5.2, 9.2), 'sepulcro')
    m.grupo('caveira'); caveira(m, (8, 11, 10), 1, 'osso', 'ectoplasma', 12); m.caixa('cruz', (7, -3, 8.6), (9, 6.6, 9.6), 'osso'); m.caixa('cruz_braco', (4.8, 1.6, 8.7), (11.2, 3.4, 9.5), 'osso')
    for x, y in ((4.4, 16.6), (11.6, 16.6), (5.2, -3.6), (10.8, -3.6)): m.cx('cravo', (x, y, 9), (1.2, 1.2, 1), 'sepulcro:metal@4', sem_id='cv')
    alca(m); return m

def licantropo_escudo():
    m = _novo('licantropo', 'Escudo da Matilha')
    m.grupo('couro'); _disco(m, 'pele', 8.2, 'pelo', 1.8); roda(m, 'aro', 8, 8, 8.2, 1.8, 2.4, 'carvalho', 10, 18)
    m.grupo('lua'); m.curva('lua', arco(8, 8.6, 5.4, 40, 320, 8), [1.4, 2, 2.6, 3, 3, 2.6, 2, 1.4], 1, 'luar', z=9, sobra=.4, brilho=7)
    m.grupo('garras')
    for i in range(3): m.segmento('arranhao', (6.4 + i * 3, 13 - i * .6), (8.6 + i * 3, 3.6 - i * .6 + 1), 1.1, .7, 'sangue:chapado@3', z=9.4, sobra=.2, sem_id='ar')
    for x, a in ((4, 12), (8, 0), (12, -12)): m.caixa('tira', (x - .5, -4.4, 8), (x + .5, .6, 9), 'couro', sem_id='ti'); m.cx('dente', (x, -5.4, 8.5), (1.6, 3, 1.4), 'osso', (0, 0, a), sem_id='dt')
    alca(m); return m

def fada_escudo():
    m = _novo('fada', 'Escudo da Corola')
    m.grupo('petalas')
    for i in range(8):
        a = 45 * i; t = math.radians(a); d = 5.6 if i % 2 else 6
        m.cx(f'petala_{i + 1}', (8 + math.cos(t) * d, 8 + math.sin(t) * d, 8 - .3 * (i % 2)), (4.8, 7, 1.2), 'petala:pano@3.2' if i % 2 == 0 else 'petala:pano@2.4', (0, 0, a - 90), sem_id=f'p{i % 2}'); m.cx(f'borda_{i + 1}', (8 + math.cos(t) * (d + 3.9), 8 + math.sin(t) * (d + 3.9), 8 - .3 * (i % 2)), (3, 1.4, 1), 'petala:pano@4.4', (0, 0, a - 90), sem_id='pb')
    m.grupo('miolo'); _disco(m, 'miolo', 3.4, 'ambar:musgo@3', 1.6, 9); m.losango('estrela', (8, 8, 10), 2.8, 1.4, 'estrela', brilho=12)
    for l, y, a in ((-1, -.4, 130), (1, -.4, -130)): folha(m, 8 + l * 3, y, 7.2, a, 0, nome=f'folha{l}')
    alca(m); return m

def vampiro_escudo():
    m = _novo('vampiro', 'Escudo da Linhagem', 'epico')
    m.grupo('placa'); escudo_base(m, [(2.6, 6, 1, 16), (6, 10, -4, 18), (10, 13.4, 1, 16)], 'pano_negro:pano@1.8')
    for l in (-1, 1): m.segmento('lado', (8 + l * 6, 16), (8 + l * 6, 3), 1.8, 2.2, 'sepulcro', sem_id='ld'); m.segmento('baixo', (8 + l * 6, 3.2), (8, -5.4), 1.8, 2.2, 'sepulcro', sem_id='bx'); m.curva('topo', [(8 + l * 6.4, 16), (8 + l * 8.6, 20), (8 + l * 4, 17.4), (8, 20)], [1.8, 1.6, 1.8], 2.2, 'sepulcro', sobra=.4, sem_id='tp')
    m.grupo('morcego'); P = ['4.........4', '44.......44', '444.4.4.444', '44444444444', '.444r4r444.', '.4.44444.4.', '....444....', '.....4.....']
    m.caixa('morcego', (2.6, 6, 9), (13.4, 14, 9), 'sangue', vazado=True, px={'south': ([r.replace('.', ' ') for r in P], {'4': ('sangue', 3), 'r': ('estrela', 4)}), 'north': ([x.replace('.', ' ') for x in P], {'4': ('sangue', 3), 'r': ('estrela', 4)})})
    m.segmento('gota_fio', (8, 7), (8, 3), 1, 2, 'sangue:chapado@3'); m.losango('gota', (8, 2.4, 9), 3, 1.8, 'sangue', brilho=10); alca(m); return m

def mumia_escudo():
    m = _novo('mumia', 'Escudo do Sol Alado', 'epico')
    m.grupo('placa'); m.caixa('placa', (2, -5, 7.2), (14, 13, 8.8), 'linho:pano@2.8'); m.caixa('arco', (3.6, 12.8, 7.24), (12.4, 16.6, 8.76), 'linho:pano@2.8'); m.caixa('arco2', (5.6, 16.4, 7.2), (10.4, 18.4, 8.8), 'linho:pano@2.8')
    m.curva('borda', [(1.6, -5), (1.6, 12), (4, 16.6), (8, 19), (12, 16.6), (14.4, 12), (14.4, -5)], 1.8, 2.4, 'ouro', sobra=.45); m.caixa('base', (1, -6.4, 6.8), (15, -4.4, 9.2), 'ouro')
    m.grupo('sol'); _disco(m, 'sol', 2.8, 'laca:gema@3', 1.6, 9.4, 8, 10.4, brilho=9); roda(m, 'aro_sol', 8, 10.4, 3, 1, 1.6, 'ouro', 8, 22.5, z=9.2)
    for l in (-1, 1):
        for i, (y, c, mt) in enumerate(((11.6, 6, 'lapis:chapado@3'), (10, 5.4, 'turquesa:chapado@3'), (8.4, 4.4, 'lapis:chapado@2'))): m.segmento(f'pena_{i + 1}', (8 + l * 2.4, y), (8 + l * (c + 1), y + 1 - i * .7), 1.5, 1 + .05 * i, mt, z=9, sem_id=f'pe{i}')
    m.caixa('glifos', (4.6, -3, 8.7), (11.4, 5, 9.1), 'linho:chapado@3', px={'south': (['.a..t.', 'aaa.tt', '.a..t.', '......', 't.aa.t', 'tta..t', 't.aa.t'], {'a': ('lapis', 2), 't': ('laca', 2)})})
    alca(m); return m

def saci_escudo():
    m = _novo('saci', 'Escudo de Palha Trançada', 'incomum')
    m.grupo('trama')
    for i in range(7):
        x = -.4 + i * 2.8; h = 8.8 * (1 - ((x - 8) / 11) ** 2) ** .5; m.caixa(f'fio_v_{i + 1}', (x - 1.3, 7 - h, 7.4 + .2 * (i % 2)), (x + 1.3, 7 + h, 8.4 + .2 * (i % 2)), 'bambu' if i % 2 else 'pano_cru:cinta')
    for i in range(3): y = 1.4 + i * 5.6; m.caixa(f'fio_h_{i + 1}', (-1, y - 1.1, 8), (17, y + 1.1, 9), 'pano_cru:cinta@2.4', sem_id='fh')
    roda(m, 'aro', 8, 7, 9, 1.8, 2.2, 'bambu', 12, 15); m.caixa('fundo', (5, 3, 6.9), (11, 13, 7.6), 'bambu')
    m.grupo('gorro'); m.caixa('barra', (4.4, 4, 8.8), (11.6, 6, 10.4), 'pano_cru'); m.caixa('gorro', (5, 5.8, 8.8), (11, 9, 10.2), 'pano_verm'); m.cx('gorro_2', (9, 10, 9.5), (4.4, 3.2, 1.3), 'pano_verm', (0, 0, -20)); m.cx('gorro_3', (11.4, 10.4, 9.5), (2.4, 2.4, 1.2), 'pano_verm', (0, 0, -60)); m.cx('pompom', (12.6, 9.4, 9.6), (1.8, 1.8, 1.4), 'estrela', brilho=7)
    alca(m); return m

def anansi_escudo():
    m = _novo('anansi', 'Escudo da Teia-Mãe', 'epico')
    m.grupo('fundo'); _disco(m, 'casco', 8, 'quitina:metal@1.6', 1.2); m.grupo('teia')
    for i in range(4): a = math.radians(45 * i + 22.5); m.segmento('raio', (8 - math.cos(a) * 9.4, 8 - math.sin(a) * 9.4), (8 + math.cos(a) * 9.4, 8 + math.sin(a) * 9.4), .8, 1.7 + .06 * i, 'seda', sem_id='ra')
    for j, r in enumerate((3.4, 6, 8.6)): roda(m, f'volta_{j + 1}', 8, 8, r, .8, 1.8 + .04 * j, 'seda:chapado@2', 8, 22.5)
    m.grupo('aranha'); m.cx('abdomen', (8, 6.6, 10), (4, 4.4, 2.6), 'quitina', px={'south': (['....', '.rr.', '.rr.', '....'], {'r': ('sangue', 4)})}); m.caixa('torax', (6.8, 8.6, 9), (9.2, 11, 11), 'quitina')
    for l in (-1, 1):
        for i, (b, c, d) in enumerate(((12, 4.6, 15.6), (10.4, 6.4, 11), (7, 6.2, 5.4), (4.8, 4.6, .4))): m.curva(f'pata_{i + 1}', [(8 + l * .8, 9), (8 + l * 3, b), (8 + l * c, d)], [1, .8], [1, .8], 'quitina:metal@3', z=9.8, sobra=.3, sem_id=f'pa{i}')
    alca(m); return m

def kitsune_escudo():
    m = _novo('kitsune', 'Escudo da Máscara Branca', 'epico')
    m.grupo('rosto'); m.caixa('testa', (2, 6, 7), (14, 14, 9), 'papel:chapado@4'); m.caixa('bochecha', (3.4, 1.4, 7.04), (12.6, 6.2, 9), 'papel:chapado@4'); m.caixa('queixo', (5.6, -2.6, 7), (10.4, 1.6, 9.04), 'papel:chapado@4')
    m.caixa('focinho', (6, -1.6, 9), (10, 5, 11.4), 'papel:chapado@4', px={'south': (['....', '....', 'nnnn', '.nn.', 'v..v', '.vv.'], {'n': ('vazio', 1), 'v': ('laca', 2)})})
    for l in (-1, 1):
        m.cx('orelha', (8 + l * 4.4, 17, 8), (4, 7, 1.8), 'papel:chapado@4', (0, 0, -l * 9), sem_id='or', px={'south': (['.55.', '.vv.', '.vv.', 'vvvv', 'vvvv', '....'], {'v': ('laca', 3), '5': ('papel', 5)})})
        m.cx('olho', (8 + l * 3.4, 8.4, 9.1), (4, 1.6, .8), 'vazio:chapado@0', (0, 0, l * 16), sem_id='ol'); m.cx('brilho_olho', (8 + l * 3.2, 8.4, 9.5), (1.4, 1, .5), 'fatuo', (0, 0, l * 16), brilho=13, sem_id='bo'); m.cx('risco', (8 + l * 5, 4.8, 9), (3.4, .9, .6), 'laca:chapado@3', (0, 0, l * 12), sem_id='ri'); m.cx('risco2', (8 + l * 4.4, 3.2, 9), (2.6, .9, .6), 'laca:chapado@3', (0, 0, l * 12), sem_id='ri')
        m.curva('cordao', [(8 + l * 6, 9), (8 + l * 7.6, 6), (8 + l * 7, 1)], 1, 1, 'pano_verm:cinta', sobra=.25, sem_id='cd'); m.caixa('borla', (8 + l * 7 - .9, -2.6, 7.2), (8 + l * 7 + .9, 1.4, 8.8), 'pano_verm', sem_id='bl')
    m.losango('chama', (8, 11.6, 9), 2.6, 1.2, 'laca:gema@3'); alca(m); return m

def valhalla_escudo():
    m = _novo('valhalla', 'Escudo do Corvo', 'epico')
    m.grupo('tabuas'); _disco(m, 'tabua', 8.4, 'pano_azul:madeira@2.4', 1.5); roda(m, 'aro', 8, 8, 8.6, 1.8, 2.4, 'ouro', 12, 15)
    for i in range(4): t = math.radians(45 + 90 * i); m.segmento('raio', (8 + math.cos(t) * 2, 8 + math.sin(t) * 2), (8 + math.cos(t) * 8.2, 8 + math.sin(t) * 8.2), 1.6, 1.9, 'ouro', sem_id='ra')
    m.grupo('umbo'); _disco(m, 'umbo', 3.4, 'aco', 2, 9.2); roda(m, 'umbo_aro', 8, 8, 3.4, 1, 2.2, 'ouro', 8, 22.5, z=9.2); m.losango('runa', (8, 8, 10.4), 2.6, 1, 'runa:gema@3', brilho=11)
    m.grupo('corvos')
    C = ['..44...', '.4r44..', 'b444...', '..4444.', '..43444', '..433444', '...4334', '....443', '.....44']; C = [x.ljust(8, '.')[:8].replace('.', ' ') for x in C]; M = {'4': ('vazio', 1), '3': ('abissal', 3), 'r': ('runa', 5), 'b': ('ouro', 4)}
    for l in (-1, 1):
        P = C if l > 0 else [x[::-1] for x in C]; x = 8 + l * 5.8
        m.caixa('corvo', (x - 4, 4, 9.6 + .02 * l), (x + 4, 13, 9.6 + .02 * l), 'vazio', vazado=True, sem_id='cv', px={'south': (P, M), 'north': ([k[::-1] for k in P], M)})
    alca(m); return m

def arboreo_escudo():
    m = _novo('arboreo', 'Escudo do Cerne')
    m.grupo('cerne'); _disco(m, 'cerne', 7.4, 'ancestral:madeira@3.4', 2); roda(m, 'casca', 8, 8, 8, 2.4, 2.8, 'casca', 10, 18)
    for i, r in enumerate((2.2, 4, 5.8)): roda(m, f'anel_{i + 1}', 8, 8, r, .8, 2.3 + .04 * i, 'ancestral:chapado@1.6', 8, 22.5)
    m.losango('seiva', (8, 8, 9), 2.2, 1.6, 'ambar', brilho=11); m.segmento('fenda', (8.6, 9), (11.4, 14), 1, 2.5, 'ambar:chapado@3', brilho=9)
    m.grupo('broto'); m.curva('galho', [(3, 14), (2.4, 18), (4.4, 21)], [2, 1.4], [2, 1.4], 'casca', sobra=.4); folha(m, 4.6, 20.4, 8, -40); folha(m, 2.4, 17.6, 8.6, 50, nome='folha2'); folha(m, 13.6, 13.4, 8.6, -30, nome='folha3'); m.caixa('musgo', (1.4, 1, 8.4), (5.6, 3.4, 9.8), 'musgo'); m.caixa('musgo2', (2.6, -.6, 8.4), (8, 1.2, 9.7), 'musgo')
    alca(m); return m

def elfo_escudo():
    m = _novo('elfo', 'Escudo da Folha Antiga')
    m.grupo('folha')
    for i, (y, w, h) in enumerate(((-3.4, 2.4, 3), (1, 5, 6), (7, 6.4, 6.4), (12.6, 4.8, 5.4), (17, 2.6, 4))): m.caixa(f'limbo_{i + 1}', (8 - w, y - h / 2, 7.2 + .04 * (i % 2)), (8 + w, y + h / 2, 8.8 - .04 * (i % 2)), 'folha:musgo@2.6')
    m.curva('nervura', [(8, -9), (8, 2), (8, 12), (8.6, 20.4)], [2, 2, 1.6, 1.2], [2.6, 2.6, 2.4, 2], 'ancestral', sobra=.3)
    for l in (-1, 1):
        m.curva('borda', [(8, -5.6), (8 + l * 5.4, -1), (8 + l * 7, 6), (8 + l * 5.6, 13.4), (8 + l * 1.6, 19.4)], [1.5, 1.6, 1.6, 1.4], 2.2, 'prata', sobra=.4, sem_id='bo')
        for y in (1, 6, 11): m.segmento('veio', (8 + l * .6, y), (8 + l * 4.8, y + 3.4), 1, 2.1, 'folha:chapado@4', sem_id='ve')
    joia(m, (8, 7, 9), 3.6, 'prata', 'cristal', 2.6, brilho=8); alca(m); return m

ITENS = [elfo_escudo, gnomo_escudo, elfo_sombrio_escudo, goblin_escudo, orc_escudo, meio_gigante_escudo, draconiano_escudo, morto_vivo_escudo, licantropo_escudo, fada_escudo, vampiro_escudo, mumia_escudo, saci_escudo, anansi_escudo, kitsune_escudo, valhalla_escudo, arboreo_escudo]
