"""Decoração A03: 22 peças raciais e 5 móveis comuns. O id de cada peça é a chave que o Mundo já usa.
Centro do bloco em x=z=8, chão em y=0, frente para +Z."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'equipamentos'))
from base import *  # noqa: F401,F403

def _n(id, nome, raca='mundo'): return Modelo(id, nome=nome, raca=raca, familia='movel', raridade='decoracao')
def _cantos(m, nome, r, y0, y1, w, mat, cx=8, cz=8, **o):
    for a in (-1, 1):
        for b in (-1, 1): m.caixa(nome, (cx + a * r - w / 2, y0, cz + b * r - w / 2), (cx + a * r + w / 2, y1, cz + b * r + w / 2), mat, sem_id=nome, **o)
def _prisma(m, nome, r, y0, y1, mat, cx=8, cz=8, **o):
    """Corpo de oito lados: duas caixas em cruz e uma girada 45°."""
    k = r * .72; m.caixa(nome + '_a', (cx - r, y0, cz - k), (cx + r, y1, cz + k), mat, sem_id=nome, **o); m.caixa(nome + '_b', (cx - k, y0 + .02, cz - r), (cx + k, y1 - .02, cz + r), mat, sem_id=nome, **o); 
def _chama(m, x, y, z, k=1.0, mat='brasa', bril=15):
    m.cx('chama', (x, y + 2 * k, z), (3.4 * k, 4 * k, 3.4 * k), mat, (0, 45, 0), brilho=bril, sem_id='ch1'); m.cx('chama_alta', (x + .4 * k, y + 4.6 * k, z - .3 * k), (2 * k, 3.6 * k, 2 * k), mat + ':gema@4', (0, 20, 8), brilho=bril, sem_id='ch2')
def _roda_y(m, nome, r, y, larg, alt, mat, n=8, cx=8, cz=8, **o):
    """Anel deitado."""
    for i in range(n): a = math.radians(360 * i / n); L = 2 * r * math.sin(math.pi / n) + larg * .4; rr = r * math.cos(math.pi / n); b = a + math.pi / n; m.cx(f'{nome}_{i + 1}', (cx + math.cos(b) * rr, y, cz + math.sin(b) * rr), (larg, alt - .04 * (i % 2), L), mat, (0, -math.degrees(b), 0), sem_id=nome, **o)

# ------------------------------------------------------------ comuns
def cadeira():
    m = _n('cadeira', 'Cadeira'); m.grupo('cadeira')
    for x in (4, 12): m.caixa('pe_frente', (x - 1, 0, 11), (x + 1, 7, 13), 'ancestral', sem_id='pf'); m.caixa('montante', (x - 1, 0, 3), (x + 1, 19, 5), 'ancestral', sem_id='mo'); m.caixa('travessa', (x - .5, 2.6, 4.6), (x + .5, 3.8, 11.4), 'ancestral:madeira@2', sem_id='tv'); m.cx('pinha', (x, 19.8, 4), (2.4, 2, 2.4), 'bronze', (0, 45, 0), sem_id='pi')
    m.caixa('assento', (3, 6.4, 3.6), (13, 8, 13.4), 'carvalho'); m.caixa('almofada', (3.8, 7.8, 5), (12.2, 9.2, 12.8), 'pano_verm'); m.caixa('encosto_alto', (4.6, 15.6, 3.4), (11.4, 18.6, 4.6), 'carvalho'); m.caixa('encosto_baixo', (4.6, 10.4, 3.4), (11.4, 12, 4.6), 'carvalho')
    for x in (6, 8, 10): m.caixa('fuso', (x - .5, 11.8, 3.5), (x + .5, 15.8, 4.5), 'ancestral:madeira@3.4', sem_id='fu')
    m.losango('entalhe', (8, 17.2, 4.6), 2, .8, 'bronze'); return m
def banco():
    m = _n('banco', 'Banco'); m.grupo('banco'); m.caixa('tampo', (-6, 5.6, 4), (22, 7.2, 8.02), 'carvalho'); m.caixa('tampo_2', (-6, 5.6, 8.1), (22, 7.16, 12), 'carvalho:madeira@3.2')
    for x in (-2.6, 18.6):
        m.caixa('perna', (x - 1.2, 0, 5), (x + 1.2, 5.8, 11), 'ancestral', sem_id='pe'); m.caixa('sapata', (x - 1.6, 0, 4), (x + 1.6, 1.4, 12), 'ancestral:madeira@2', sem_id='sp')
        m.segmento('mao', (x + (2.6 if x < 0 else -2.6), 5.6), (x, 2), 1.2, 1.6, 'ancestral:madeira@2.4', sem_id='ma')
    m.caixa('viga', (-2, 2.2, 7.3), (18, 3.6, 8.7), 'ancestral:madeira@2.4'); m.caixa('caneca', (14, 7.1, 6), (16.6, 10, 8.6), 'carvalho:madeira@3.4'); m.caixa('espuma', (14.3, 9.8, 6.3), (16.3, 10.6, 8.3), 'pano_cru:chapado@4'); m.caixa('alca', (16.4, 7.8, 6.8), (17.6, 9.4, 7.8), 'ferro'); return m
def mesa():
    m = _n('mesa', 'Mesa'); m.grupo('mesa')
    for i in range(4): m.caixa(f'tabua_{i + 1}', (0, 14 + .05 * (i % 2), i * 4 + .05), (16, 16 - .05 * (i % 2), i * 4 + 3.95), 'carvalho:madeira@' + ('3', '2.7', '3.2', '2.8')[i], sem_id=f'tb{i}')
    m.caixa('saia', (1.6, 12, 1.6), (14.4, 14.1, 14.4), 'ancestral'); _cantos(m, 'perna', 5.4, 0, 12.4, 2.4, 'ancestral'); _cantos(m, 'bola', 5.4, 5, 7.4, 3.2, 'ancestral:madeira@3.2')
    m.caixa('barra_x', (2.4, 2, 7.2), (13.6, 3.4, 8.8), 'ancestral:madeira@2.2'); 
    for x in (2.6, 13.4): m.caixa('barra_z', (x - .7, 2, 2.4), (x + .7, 3.38, 13.6), 'ancestral:madeira@2.2', sem_id='bz')
    return m
def barril_taverna():
    m = _n('barril_taverna', 'Barril de Taverna'); m.grupo('barril')
    for y0, y1, r in ((0, 3, 5.8), (3, 11.6, 6.8), (11.6, 14.6, 5.8)): _prisma(m, f'corpo{int(y0)}', r, y0, y1, 'carvalho:madeira@2.9')
    for y, r in ((2, 6.5), (4.4, 7.2), (9.6, 7.2), (12, 6.5)): _prisma(m, f'aro{int(y)}', r, y, y + 1.1, 'ferro')
    m.caixa('tampo', (3.6, 14.2, 3.6), (12.4, 15, 12.4), 'ancestral:madeira@3'); m.caixa('torneira', (7.2, 5.6, 14.4), (8.8, 7.2, 17.2), 'latao'); m.caixa('registro', (6.4, 7, 15.6), (9.6, 8.2, 16.6), 'latao'); m.caixa('bica', (7.4, 4.4, 16.2), (8.6, 5.8, 17.2), 'latao'); return m
def lustre():
    m = _n('lustre', 'Lustre de Velas'); m.grupo('roda')
    m.caixa('corrente', (7.4, 9, 7.4), (8.6, 16, 8.6), 'ferro:cinta@2.8'); m.caixa('florao', (6, 15, 6), (10, 16, 10), 'ferro'); _roda_y(m, 'aro', 6.6, 7.6, 1.6, 1.6, 'carvalho', 8); _roda_y(m, 'cinta', 6.8, 7.6, 1.8, .6, 'ferro', 8)
    m.caixa('raio_x', (1.6, 7.2, 7.4), (14.4, 8.2, 8.6), 'ferro'); m.caixa('raio_z', (7.4, 7.22, 1.6), (8.6, 8.18, 14.4), 'ferro'); m.losango('no', (8, 7.4, 8), 3, 3, 'ferro')
    for i in range(6): a = math.radians(60 * i + 15); x, z = 8 + math.cos(a) * 6.2, 8 + math.sin(a) * 6.2; m.caixa('prato', (x - 1.3, 8.2, z - 1.3), (x + 1.3, 8.9, z + 1.3), 'ferro', sem_id='pr'); m.caixa('vela', (x - .7, 8.8, z - .7), (x + .7, 11.4 + (i % 2) * .8, z + .7), 'pano_cru:chapado@4', sem_id=f'vl{i % 2}'); m.cx('chama', (x, 12.2 + (i % 2) * .8, z), (.9, 1.8, .9), 'estrela', (0, 45, 0), brilho=15, sem_id='cm')
    return m

# ------------------------------------------------------------ raciais
def caixao_vampiro():
    m = _n('caixao_vampiro', 'Caixão', 'vampiro'); m.grupo('caixao')
    for y0, y1, w, mt in ((0, 6, 0, 'pano_negro:madeira@2.6'), (6, 7.4, .7, 'ouro:metal@2.6')): m.caixa(f'ombro{y0}', (1.6 - w, y0, 1.4), (14.4 + w, y1, 6.6), mt); m.caixa(f'meio{y0}', (2.6 - w, y0 + .02, 0), (13.4 + w, y1 - .02, 11), mt); m.caixa(f'pe{y0}', (3.6 - w, y0 + .04, 10), (12.4 + w, y1 - .04, 16), mt)
    m.caixa('tampa', (3, 7.2, .6), (13, 9, 15.4), 'pano_negro:madeira@2.2'); m.caixa('tampa_topo', (4.4, 8.8, 1.8), (11.6, 9.8, 14.4), 'pano_negro:madeira@3'); m.caixa('cruz', (7.2, 9.6, 3), (8.8, 10.4, 12.6), 'ouro'); m.caixa('cruz_braco', (5, 9.62, 5), (11, 10.38, 6.6), 'ouro'); m.losango('gema', (8, 9.9, 5.8), 1.8, 1.8, 'sangue', brilho=7)
    m.caixa('rosa', (9.6, 9.6, 10), (11.2, 11, 11.6), 'pano_verm:pelo@3'); m.caixa('talo', (9.8, 9.7, 11.2), (10.4, 10.2, 14.6), 'folha:chapado@2')
    for x in (1.2, 14.8): m.caixa('alca', (x - .6, 3, 3), (x + .6, 4.4, 5.6), 'ouro', sem_id='al')
    return m
def candelabro_gotico():
    m = _n('candelabro_gotico', 'Candelabro Gótico', 'vampiro'); m.grupo('haste'); _prisma(m, 'base', 3.4, 0, 1.4, 'sepulcro'); _prisma(m, 'base2', 2.2, 1.4, 2.8, 'sepulcro'); m.caixa('haste', (7.3, 2.6, 7.3), (8.7, 13, 8.7), 'sepulcro'); m.losango('no', (8, 6.4, 8), 2.4, 2.4, 'sangue', brilho=6)
    for l in (-1, 1): m.curva('braco', [(8, 7), (8 + l * 3.4, 7.4), (8 + l * 4.6, 10.4)], [1.2, 1.1], [1.2, 1.1], 'sepulcro', sobra=.35, sem_id='br'); m.segmento('espinho', (8 + l * 2.4, 7), (8 + l * 3.6, 4.8), .9, .9, 'sepulcro', sem_id='es')
    for x, y in ((8, 12.8), (3.4, 10.2), (12.6, 10.2)): m.caixa('prato', (x - 1.5, y, 6.5), (x + 1.5, y + .8, 9.5), 'sepulcro:metal@3.6', sem_id='pr'); m.caixa('vela', (x - .8, y + .7, 7.2), (x + .8, y + 3, 8.8), 'sangue:chapado@3', sem_id='vl'); m.cx('cera', (x + .7, y + 1.6, 8.6), (.7, 1.6, .7), 'sangue:chapado@4', sem_id='cr'); m.cx('chama', (x, y + 3.9, 8), (.9, 1.9, .9), 'estrela', (0, 45, 0), brilho=15, sem_id='cm')
    return m
def trono_gotico():
    m = _n('trono_gotico', 'Trono Gótico', 'vampiro'); P = 'pano_negro:madeira@2.4'; m.grupo('trono'); m.caixa('base', (2, 0, 2), (14, 2, 14.6), 'sepulcro'); m.caixa('caixa', (3, 2, 3), (13, 7.4, 13), P); m.caixa('almofada', (3.8, 7.2, 5), (12.2, 8.6, 13.4), 'sangue:pano@2.4'); m.caixa('encosto', (3, 7, 2.4), (13, 19, 4.6), P); m.caixa('estofo', (4.6, 9, 4.4), (11.4, 18, 5.2), 'sangue:pano@2.4')
    for l in (-1, 1):
        m.caixa('torre', (8 + l * 5 - 1.1, 2, 2.2), (8 + l * 5 + 1.1, 21, 4.8), P, sem_id='to'); m.cx('agulha', (8 + l * 5, 22.4, 3.5), (1.3, 3.4, 1.3), 'sepulcro:metal@3.6', (0, 45, 0), sem_id='ag'); m.caixa('braco', (8 + l * 5.4 - 1, 10.6, 4), (8 + l * 5.4 + 1, 12, 13), P, sem_id='bc'); m.caixa('poste', (8 + l * 5.4 - .8, 2, 11), (8 + l * 5.4 + .8, 10.8, 12.8), P, sem_id='po'); m.losango('garra', (8 + l * 5.4, 11.8, 13), 2, 1.6, 'ouro', sem_id='ga')
        m.segmento('ogiva', (8 + l * 4.4, 18.6), (8, 23), 1.8, 2, P, z=3.5, sem_id='og'); m.cx('asa', (8 + l * 2.2, 20.4, 4.8), (3.6, 1.4, .8), 'ouro', (0, 0, l * 16), sem_id='as')
    m.losango('joia', (8, 20, 4.9), 2.2, 1.2, 'sangue', brilho=9); return m
def estandarte_real():
    m = _n('estandarte_real', 'Estandarte Real', 'humano'); m.grupo('mastro'); _prisma(m, 'base', 4, 0, 1.6, 'pedra'); _prisma(m, 'base2', 2.6, 1.6, 3.2, 'ouro:metal@2.6'); m.caixa('mastro', (7.3, 3, 6.3), (8.7, 21, 7.7), 'ancestral'); m.caixa('verga', (2.4, 19.4, 6.4), (13.6, 20.8, 7.8), 'ouro')
    for x in (2, 14): m.losango('ponta', (x, 20.1, 7.1), 2, 1.8, 'ouro', sem_id='pt')
    m.losango('lanca', (8, 22.4, 7), 2.4, 1.2, 'aco')
    m.grupo('pano'); m.caixa('pano', (3, 6, 7.8), (13, 19.6, 8.6), 'pano_azul', px={'south': (['4333333334', '43333e3334', '433e3e3e34', '433eeeee34', '433eeeee34', '4333333334', '43333e3334', '4333eee334', '433e3e3e34', '43333e3334', '43333e3334', '4333eee334', '4333333334', '4444444444'], {'e': ('ouro', 4), '4': ('ouro', 2)})})
    for x in (4.2, 8, 11.8): m.cx('bico', (x, 5.8, 8.2), (2.6, 2.6, .7), 'pano_azul:pano@2', (0, 0, 45), sem_id='bi'); m.caixa('borla', (x - .5, 2.8, 7.8), (x + .5, 4.6, 8.6), 'ouro', sem_id='bo')
    return m
def forja_ana():
    m = _n('forja_ana', 'Forja Anã', 'anao'); m.grupo('fornalha'); m.caixa('base', (1, 0, 1), (15, 2.4, 15), 'basalto'); m.caixa('corpo', (2, 2.4, 2), (10.4, 11, 13), 'pedra'); m.caixa('boca', (3.6, 3.4, 12.6), (8.8, 8, 13.3), 'vazio:chapado@0'); m.caixa('fogo', (4, 3.4, 12.8), (8.4, 5.8, 13.6), 'brasa', brilho=15); m.caixa('arco', (3, 7.8, 12.6), (9.4, 9.4, 14), 'bronze')
    m.caixa('coifa', (3, 11, 3), (9.4, 13, 11), 'basalto'); m.caixa('chamine', (4.2, 13, 4), (8.2, 19, 8), 'pedra'); m.caixa('chamine_topo', (3.6, 18.4, 3.4), (8.8, 20, 8.6), 'basalto'); m.caixa('brasas', (4.8, 19.4, 4.6), (7.6, 20.3, 7.4), 'brasa:chapado@2', brilho=12)
    m.grupo('bigorna'); m.caixa('cepo', (11.2, 2.4, 6), (14.8, 6.4, 11), 'carvalho'); m.caixa('bigorna', (11.6, 6.4, 7), (14.4, 8, 10), 'ferro'); m.caixa('bigorna_topo', (11.2, 8, 5), (14.8, 9.8, 11.6), 'ferro:metal@3.2'); m.caixa('chifre', (12.2, 8.4, 11.4), (13.8, 9.6, 14), 'ferro:metal@3.2'); m.caixa('lingote', (12, 9.7, 6), (14, 10.5, 9.6), 'brasa:chapado@3', brilho=13)
    m.cx('martelo_cabo', (10.6, 6, 13.6), (1, 7, 1), 'carvalho', (0, 0, -14)); m.cx('martelo', (11.4, 9.6, 13.6), (4, 2, 2.2), 'aco', (0, 0, -14)); return m
def relogio_gnomico():
    m = _n('relogio_gnomico', 'Relógio Gnômico', 'gnomo'); m.grupo('caixa'); m.caixa('base', (3, 0, 3.6), (13, 2.6, 12.4), 'ancestral'); m.caixa('corpo', (4.4, 2.6, 4.8), (11.6, 11.4, 11.2), 'carvalho'); m.caixa('vidro', (5.6, 3.6, 10.8), (10.4, 10.6, 11.4), 'vazio:chapado@1'); m.caixa('pendulo', (7.6, 6, 11.2), (8.4, 10.4, 11.7), 'latao'); m.losango('peso', (8, 5.4, 11.5), 2.2, .7, 'latao')
    m.grupo('mostrador'); m.caixa('cabeca', (3.4, 11.2, 4.4), (12.6, 18.6, 10.8), 'carvalho:madeira@3.2'); roda(m, 'aro', 8, 15, 3.6, 1.2, 1.6, 'latao', 8, 22.5, z=11); m.caixa('face', (5.2, 12.2, 10.6), (10.8, 17.8, 11.3), 'papel:chapado@4', px={'south': (['..n..n', '......', 'n.nn..', '..n..n', '......', '..n..n'], {'.': ('papel', 4), 'n': ('vazio', 1)})}); m.segmento('ponteiro', (8, 15), (8, 17.2), .7, .5, 'laca:chapado@2', z=11.6); m.segmento('ponteiro2', (8, 15), (9.6, 14), .7, .5, 'laca:chapado@2', z=11.65)
    for l in (-1, 1): m.segmento('telhado', (8 + l * 5.4, 18), (8, 21.4), 1.8, 7.4, 'cobre', z=7.6, sem_id='te')
    m.caixa('cuco', (7.2, 18.4, 9.8), (8.8, 20, 12), 'estrela'); roda(m, 'engrenagem', 13.4, 14.4, 2, 1.2, 1.4, 'latao', 6, 0, z=7.6); dentes(m, 'dente', 13.4, 14.4, 2.6, 1.2, 1.2, 'latao', 6, 30, z=7.6); m.caixa('eixo', (12.4, 13.8, 7), (14, 15, 8.2), 'cobre'); m.caixa('tubo', (2.6, 4, 7), (4.6, 9, 9), 'cobre'); m.caixa('lampada', (2.4, 9, 6.8), (4.8, 11.4, 9.2), 'violeta', brilho=12); return m
def harpa_elfica():
    m = _n('harpa_elfica', 'Harpa Élfica', 'elfo'); m.grupo('harpa'); m.caixa('base', (3.4, 0, 5.4), (12.6, 1.8, 10.6), 'ancestral'); m.curva('caixa_som', [(11.4, 1.4), (11, 7), (8, 13), (4.4, 17)], [3.4, 2.8, 2, 1.6], [4, 3.4, 2.6, 2], 'ancestral', sobra=.5); m.curva('coluna', [(4.4, 1.4), (2.8, 6), (3, 12), (4.4, 17.4)], [1.8, 1.6, 1.6, 1.6], 2, 'prata', sobra=.45)
    m.curva('voluta', [(4.4, 17), (2.2, 19.4), (4, 21.6), (6, 20)], [1.8, 1.6, 1.3], [1.9, 1.7, 1.4], 'prata', sobra=.4)
    for i, (x, a, b) in enumerate(((4.4, 1.7, 15.8), (5.8, 1.7, 14.6), (7.2, 1.7, 13), (8.6, 1.7, 11), (9.8, 1.7, 8.6))): m.caixa('corda', (x - .2, a, 7.8), (x + .2, b, 8.2), 'cristal:chapado@4', brilho=9, sem_id=f'co{i}')
    folha(m, 11.6, 8, 8.6, -34); folha(m, 5.4, 19.6, 8.4, -50, px=FOLHINHA, nome='folha2'); m.curva('hera', [(12.6, 2), (12.4, 6), (10.2, 11)], .8, 3.6, 'folha:chapado@3', sobra=.2); joia(m, (11, 4.4, 9.8), 2, 'prata', 'cristal', 1.4, brilho=8); return m
def braseiro_umbral():
    m = _n('braseiro_umbral', 'Braseiro Umbral', 'elfo_sombrio'); m.grupo('aranha'); m.losango('nucleo', (8, 5, 8), 4, 4, 'crepusculo')
    for i in range(6):
        with m.giro(0, 60 * i, 0, em=(8, 0, 8)): m.curva('pata', [(9, 5), (12.4, 7.4), (14.4, .4)], [1.5, 1.2], [1.5, 1.2], 'crepusculo', sobra=.4, sem_id='pa')
    m.grupo('taca'); _prisma(m, 'taca', 3.4, 7, 8.6, 'crepusculo'); _prisma(m, 'borda', 5, 8.6, 10.6, 'crepusculo:metal@3'); _prisma(m, 'aro', 5.4, 10.2, 11, 'prata'); _prisma(m, 'carvao', 4.2, 10.8, 11.4, 'violeta:chapado@1', brilho=8); _chama(m, 8, 10.8, 8, 1.15, 'violeta')
    for l in (-1, 1): m.losango('gota', (8 + l * 5.4, 8, 8), 1.6, 1.4, 'violeta', brilho=10, sem_id='gt')
    return m
def bau_tesouro_goblin():
    m = _n('bau_tesouro_goblin', 'Tesouro Goblin', 'goblin'); m.grupo('bau'); m.cx('caixa', (8, 3.4, 7.4), (13, 6.8, 9), 'sucata:madeira@2.4', (0, 4, 0)); 
    for x in (3.4, 12.6): m.cx('cinta', (x, 3.5, 7.4), (1.6, 7.2, 9.6), 'aco_velho', (0, 4, 0), sem_id='ci')
    m.cx('remendo', (8.6, 3.4, 12.2), (4, 3.4, .8), 'aco_velho:metal@3.2', (0, 4, 12)); m.cx('tampa', (8, 9.4, 2), (13.4, 2.4, 8.6), 'sucata:madeira@2.8', (-68, 0, 5)); m.cx('tampa_cinta', (8, 9.6, 2.7), (2, 2.8, 8.8), 'aco_velho', (-68, 0, 5))
    m.grupo('tesouro'); m.cx('ouro', (8, 7, 7.6), (11, 1.8, 7), 'ouro:musgo@3'); m.cx('ouro_monte', (7, 8.4, 7), (6.6, 1.8, 5), 'ouro:musgo@3.4', (0, 20, 0)); m.cx('esmeralda', (11, 8.8, 8.6), (2, 2.4, 2), 'veneno', (20, 30, 10), brilho=8); m.cx('rubi', (4.4, 8.6, 9.6), (1.8, 1.8, 1.8), 'rubi', (30, 20, 40), brilho=7); m.cx('taca', (9, 10.6, 5.6), (2.4, 3, 2.4), 'ouro', (0, 0, -18)); m.cx('taca_borda', (9.5, 12, 5.6), (3.2, 1, 3.2), 'ouro:metal@4', (0, 0, -18)); m.cx('osso', (4.6, 10, 5.6), (1.2, 5.6, 1.2), 'osso', (14, 0, 30))
    for x, z, r in ((2, 13.6, 20), (6, 14.4, 60), (12, 14, 10), (14.4, 12, 40)): m.cx('moeda', (x, .5, z), (2.2, .9, 2.2), 'ouro', (0, r, 0), sem_id='md'); 
    m.segmento('trilha', (2, .5), (14.4, .5), .5, .5, 'ouro:metal@3', z=12.6); m.cx('moedas', (4, .5, 13), (5, .8, 2.4), 'ouro:musgo@3', (0, 10, 0)); m.cx('moedas2', (12.6, .5, 13), (4, .8, 2.6), 'ouro:musgo@3', (0, -14, 0)); return m
def totem_guerra_orc():
    m = _n('totem_guerra_orc', 'Totem de Guerra', 'orc'); m.grupo('totem'); m.cx('pedra', (8, 1.2, 8), (11, 2.6, 9), 'pedra', (0, 8, 0)); m.caixa('poste', (6.4, 2, 6.4), (9.6, 21, 9.6), 'casca'); m.caixa('travessa', (1.4, 13.6, 7), (14.6, 15.4, 9), 'casca'); corda(m, 12.6, 16.2, 3.8, 'couro')
    m.grupo('cranio'); caveira(m, (8, 19.4, 10), 1.5, 'osso', 'sangue', 8)
    for l in (-1, 1): m.curva('chifre', [(8 + l * 3, 21), (8 + l * 6.4, 21), (8 + l * 7.4, 24)], [2, 1.5], [2, 1.5], 'osso', z=9.4, sobra=.4, sem_id='ch'); m.segmento('presa', (8 + l * 5.6, 14.4), (8 + l * 5.6, 10), 1.4, 1.2, 'osso', sem_id='ps'); m.segmento('machado_cabo', (8 + l * 5.4, 2.4), (8 - l * 2.6, 12), 1.1, 1.1, 'carvalho', z=10.2 + l * .3, sem_id='mc'); m.cx('machado', (8 - l * 3.6, 11, 10.2 + l * .3), (3.6, 4.2, 1), 'aco_velho', (0, 0, l * 40), sem_id='ma')
    m.caixa('pano', (5, 3.4, 9.6), (11, 10.4, 10), 'pano_verm', vazado=True, px={'south': (['333333', '3v33v3', '33vv33', '33vv33', '3v33v3', '333333', '3 33 3'], {'v': ('vazio', 1)}), 'north': (['333333'] * 6 + ['3 33 3'], {})}); m.caixa('pano_barra', (4.6, 10, 9.2), (11.4, 11, 10.2), 'couro'); return m
def pedra_runica_gigante():
    m = _n('pedra_runica_gigante', 'Pedra Rúnica', 'meio_gigante'); m.grupo('menir'); m.cx('base', (8, 1, 8), (13, 2, 11), 'pedra:pedra@2.2', (0, -6, 0)); m.cx('menir', (8, 9.4, 8), (9.4, 16, 6.4), 'pedra', (0, 0, 2)); m.cx('topo', (8.4, 19, 8), (7.4, 5, 5.6), 'pedra:pedra@3.2', (0, 0, -7)); m.cx('lasca', (3.8, 6, 8.4), (3, 10, 5), 'pedra:pedra@2.4', (0, 0, -9)); m.cx('lasca2', (12.6, 4.4, 7.6), (3, 7, 5), 'pedra:pedra@2.6', (0, 0, 10))
    m.caixa('runas', (5.4, 4, 10.9), (10.6, 16, 11.4), 'basalto:chapado@1', brilho=12, px={'south': (['.c..c', '.cc.c', '.c.cc', '.c..c', '.....', 'cc.cc', '.ccc.', '..c..', '.....', 'c.c.c', '.ccc.', '..c..'], {'c': ('runa', 4)})})
    m.caixa('musgo', (4.6, 20.8, 5.4), (9, 22, 10.4), 'musgo'); m.cx('musgo2', (12.4, 2.4, 10.6), (4, 1.4, 3.6), 'musgo', (0, 20, 0)); m.cx('pedrinha', (3, 1.6, 12), (2.6, 2, 2.4), 'pedra:pedra@3.4', (0, 30, 0)); return m
def altar_chama_dragao():
    m = _n('altar_chama_dragao', 'Altar da Chama', 'draconiano'); m.grupo('dragao'); _prisma(m, 'base', 6, 0, 2, 'basalto'); m.curva('cauda', [(12.6, 2.4), (13.6, 5.4), (11, 8), (8, 8.4)], [2.6, 2.8, 3], [2.8, 3, 3.4], 'escama', z=6.4, sobra=.5); m.curva('pescoco', [(3.6, 2.4), (2.6, 7), (5, 11)], [3.4, 3], [3.4, 3], 'escama', z=9, sobra=.5); m.cx('cranio', (5.4, 13, 10), (4.6, 3.6, 5), 'escama', (0, 24, 0)); m.cx('focinho', (6.6, 12.4, 13.2), (3.4, 2.4, 3.6), 'escama:metal@3', (0, 24, 0))
    for l in (-1, 1): m.cx('chifre', (4.4 + l * 1.7, 15.4, 7.6), (1.1, 1.1, 4.6), 'osso', (30, 24, 0), sem_id='ch'); m.cx('olho', (5.6 + l * 2.2, 13.6, 11 - l * .9), (.6, 1.1, 1.3), 'brasa:chapado@4', (0, 24, 0), brilho=14, sem_id='ol')
    m.grupo('taca'); m.caixa('pilar', (6.4, 2, 6.4), (9.6, 7, 9.6), 'basalto'); _prisma(m, 'taca', 4.6, 7, 9.6, 'basalto:metal@3'); _prisma(m, 'taca_aro', 5, 9.2, 10.2, 'ouro'); _prisma(m, 'lava', 3.8, 9.8, 10.6, 'brasa:chapado@2', brilho=15); _chama(m, 8.6, 10, 7, 1.2); return m
def lapide_cripta():
    m = _n('lapide_cripta', 'Lápide', 'morto_vivo'); m.grupo('lapide'); m.caixa('terra', (1.6, 0, 3), (14.4, 1.4, 15), 'pelo:musgo@2'); m.caixa('degrau', (2, 0, 3.4), (14, 2.6, 8.6), 'sepulcro:pedra@2'); m.cx('laje', (8, 8, 6), (9.4, 11, 2.8), 'sepulcro:pedra@2.8', (0, 0, -3)); m.cx('arco', (8.4, 14, 6), (7, 2.6, 2.76), 'sepulcro:pedra@3', (0, 0, -3)); m.cx('arco2', (8.6, 15.6, 6), (4, 1.6, 2.72), 'sepulcro:pedra@3.2', (0, 0, -3))
    caveira(m, (8.3, 12, 7.8), .85, 'osso', 'ectoplasma', 12); m.cx('inscricao', (8, 6.4, 7.5), (6, 4.4, .4), 'sepulcro:chapado@1', (0, 0, -3), px={'south': (['444.44', '......', '44.444', '......'], {'4': ('sepulcro', 4)})})
    m.cx('mao', (11, 2.6, 12), (2, 3.4, 1.4), 'osso', (-8, 20, 6)); 
    for i, k in enumerate((-.8, 0, .8)): m.cx('dedo', (11.2 + k, 5, 12 + k * .3), (.6, 2, .7), 'osso:metal@4', (-14, 20, 6 + k * 6), sem_id=f'dd{i}')
    m.caixa('vela', (3.6, 2.4, 6.4), (5, 5, 7.8), 'pano_cru:chapado@4'); m.cx('chama', (4.3, 5.9, 7.1), (.9, 1.8, .9), 'ectoplasma', (0, 45, 0), brilho=15); m.cx('musgo', (11.6, 2.8, 7.6), (3, 1, 2), 'musgo'); return m
def concha_atlante():
    m = _n('concha_atlante', 'Concha Atlante', 'tritao'); m.grupo('coral'); _prisma(m, 'rocha', 5.2, 0, 2.4, 'mare:pedra@2'); m.caixa('pe', (6.4, 2.2, 6.4), (9.6, 5, 9.6), 'coral')
    m.grupo('concha')
    for i in range(7): a = -60 + 20 * i; t = math.radians(a); m.segmento(f'gomo_{i + 1}', (8 + math.sin(t) * 1.4, 6.4 + math.cos(t) * 1.4), (8 + math.sin(t) * 9.4, 6.4 + math.cos(t) * 9.4), 3.6, 1.8 - .08 * (i % 2), 'concha' if i % 2 else 'concha:metal@3.6', z=4.4, sem_id=f'gm{i % 2}'); m.cx(f'crista_{i + 1}', (8 + math.sin(t) * 9.8, 6.4 + math.cos(t) * 9.8, 4.4), (3, 1.6, 2.2), 'coral:metal@3', (0, 0, -a), sem_id='cr')
    m.cx('valva', (8, 5.4, 9), (10.4, 2, 7.6), 'concha', (8, 0, 0)); m.cx('valva_borda', (8, 5.8, 12.8), (8.6, 1.8, 1.4), 'coral:metal@3', (8, 0, 0)); m.cx('manto', (8, 6.6, 8.6), (8, .8, 6), 'petala:chapado@3', (8, 0, 0)); m.cx('perola', (8, 8.8, 8.4), (3.8, 3.8, 3.8), 'perola', brilho=15); m.cx('perola_face', (8, 8.8, 8.4), (2.6, 4.4, 2.6), 'perola:gema@4', (0, 45, 0), brilho=15)
    m.cx('anemona', (3.4, 3.6, 11), (1.2, 3.4, 1.2), 'petala', (0, 0, 10)); m.cx('anemona2', (12.8, 3.8, 10.4), (1.2, 4, 1.2), 'agua', (0, 0, -10)); return m
def totem_lua_lobo():
    m = _n('totem_lua_lobo', 'Totem da Lua', 'licantropo'); m.grupo('totem'); _prisma(m, 'base', 5, 0, 2, 'pedra'); m.caixa('tronco', (5.6, 2, 5.6), (10.4, 12, 10.4), 'casca'); m.caixa('faixa', (5.2, 5, 5.2), (10.8, 6.6, 10.8), 'pano_verm:cinta'); m.caixa('lobo', (4.6, 8.6, 6), (11.4, 14.4, 12), 'casca:madeira@3.4'); m.caixa('focinho', (6.4, 8.8, 11.6), (9.6, 11.8, 15), 'casca:madeira@4'); m.caixa('nariz', (7.2, 11, 14.6), (8.8, 12, 15.4), 'vazio:chapado@0')
    for l in (-1, 1): m.cx('orelha', (8 + l * 2.6, 15.6, 8.4), (2.4, 3.6, 1.8), 'casca:madeira@3', (0, 0, -l * 12), sem_id='or'); m.caixa('olho', (8 + l * 2 - .8, 12, 11.8), (8 + l * 2 + .8, 13, 12.3), 'luar:chapado@5', brilho=14, sem_id='ol'); m.segmento('osso', (8 + l * 5, 7.4), (8 + l * 5, 3.4), 1, 1, 'osso', z=10, sem_id='os'); m.segmento('cordao', (8 + l * 2.6, 5.8), (8 + l * 5, 7.2), .6, .6, 'couro', z=10, sem_id='cd')
    m.grupo('lua'); m.caixa('haste', (7.4, 14, 7.2), (8.6, 17, 8.4), 'casca'); m.curva('lua', arco(8, 20, 3.4, 170, 370, 7), [1.2, 1.8, 2.4, 2.8, 2.4, 1.8, 1.2], [1.6, 1.8, 2, 2, 2, 1.8, 1.6], 'luar', z=7.8, sobra=.4, brilho=13); return m
def lanterna_feica():
    m = _n('lanterna_feica', 'Lanterna Feérica', 'fada'); m.grupo('flor'); m.curva('cipo', [(8, 16), (7.2, 14), (8.4, 12), (8, 10.6)], 1, 1, 'folha:chapado@2', sobra=.3); m.caixa('calice', (6, 9.6, 6), (10, 11, 10), 'folha')
    for i in range(6):
        with m.giro(0, 60 * i, 0, em=(8, 0, 8)): m.cx('petala', (8, 7.4, 11.2), (3.8, 6, .9), 'petala:pano@' + ('3.2' if i % 2 else '2.6'), (-24, 0, 0), sem_id=f'pe{i % 2}'); m.cx('ponta', (8, 4.4, 12.9), (2.8, 1.6, .9), 'petala:pano@4.4', (-44, 0, 0), sem_id='pp')
    m.cx('luz', (8, 7, 8), (4.4, 5, 4.4), 'estrela', brilho=15); m.cx('luz2', (8, 6.6, 8), (3, 6.4, 3), 'estrela:gema@4', (0, 45, 0), brilho=15); m.caixa('pistilo', (7.6, 2.4, 7.6), (8.4, 4, 8.4), 'ambar', brilho=12); folha(m, 7.6, 13.4, 8.4, 50, px=FOLHINHA); return m
def altar_faraonico():
    m = _n('altar_faraonico', 'Altar Faraônico', 'mumia'); m.grupo('base'); m.caixa('degrau', (2, 0, 2), (14, 1.8, 14), 'linho:pedra@2.4'); m.caixa('degrau2', (3.4, 1.8, 3.4), (12.6, 3.4, 12.6), 'linho:pedra@3'); m.caixa('bloco', (4.6, 3.4, 4.6), (11.4, 9, 11.4), 'linho:chapado@3', px={'lados': (['tttttt', '.a..t.', 'aaa.tt', '.a..t.', 't.aa.t', 'tttttt'], {'a': ('lapis', 2), 't': ('laca', 2)})}); m.caixa('cornija', (3.6, 9, 3.6), (12.4, 10.6, 12.4), 'ouro')
    m.grupo('gato'); m.caixa('corpo', (6, 10.6, 5.8), (10, 15.4, 9.4), 'vazio:metal@2.4'); m.caixa('patas', (6.2, 10.6, 9), (9.8, 14, 10.8), 'vazio:metal@2.6'); m.caixa('colar', (5.6, 14.6, 5.6), (10.4, 16, 10.2), 'ouro'); m.caixa('cabeca', (5.8, 15.8, 6.4), (10.2, 19, 10.2), 'vazio:metal@2.8'); m.caixa('focinho', (7, 16, 10), (9, 17.4, 11.2), 'vazio:metal@3.4')
    for l in (-1, 1): m.cx('orelha', (8 + l * 1.5, 20, 7.4), (1.5, 2.8, 1.1), 'vazio:metal@3', sem_id='or'); m.caixa('olho', (8 + l * 1.4 - .6, 17.4, 10), (8 + l * 1.4 + .6, 18.2, 10.5), 'turquesa:chapado@4', brilho=14, sem_id='ol'); m.caixa('tigela', (8 + l * 4.4 - 1.2, 10.5, 10), (8 + l * 4.4 + 1.2, 11.6, 12.2), 'bronze', sem_id='tg'); m.cx('fogo', (8 + l * 4.4, 12.4, 11.1), (1.2, 2, 1.2), 'turquesa', (0, 45, 0), brilho=15, sem_id='fg')
    m.losango('escaravelho', (8, 6.2, 11.6), 2.6, 1, 'turquesa', brilho=9); return m
def braseiro_saci():
    m = _n('braseiro_saci', 'Braseiro do Saci', 'saci'); m.grupo('tripe')
    for i in range(3):
        with m.giro(0, 120 * i + 30, 0, em=(8, 0, 8)): m.segmento('taquara', (14, 0), (6.6, 15.6), 1.5, 1.5, 'bambu', sem_id='tq'); m.cx('no', (11, 6.3, 8), (2, 1.2, 2), 'bambu:metal@4', (0, 0, 25), sem_id='nt')
    m.caixa('amarra', (6.2, 12.4, 6.2), (9.8, 14.4, 9.8), 'pano_verm:cinta'); m.caixa('corrente', (7.5, 9, 7.5), (8.5, 13, 8.5), 'ferro:cinta@2.6'); m.grupo('fogo'); 
    for a in (20, 80, 140): m.cx('lenha', (8, 1, 8), (9, 1.6, 1.8), 'casca', (0, a, 0), sem_id=f'ln{a}')
    _chama(m, 8, 1.2, 8, 1); m.grupo('panela'); _prisma(m, 'panela', 3.2, 6.8, 9.4, 'ferro:metal@2'); _prisma(m, 'boca', 3.6, 9.2, 10, 'ferro:metal@3'); m.caixa('caldo', (6, 9.6, 6), (10, 10.2, 10), 'ambar:chapado@2', brilho=6)
    m.grupo('gorro'); m.caixa('gorro_barra', (5.8, 15.2, 5.8), (10.2, 16.4, 10.2), 'pano_cru'); m.caixa('gorro', (6.2, 16.2, 6.2), (9.8, 18, 9.8), 'pano_verm'); m.cx('gorro_ponta', (9.4, 18.6, 8), (3.4, 2.4, 2.6), 'pano_verm', (0, 0, -34)); return m
def tear_anansi():
    m = _n('tear_anansi', 'Tear de Anansi', 'anansi'); m.grupo('tear')
    for l in (-1, 1): m.curva('montante', [(8 + l * 6.4, 0), (8 + l * 5.8, 7), (8 + l * 6.6, 14), (8 + l * 4.4, 18.4)], [1.8, 1.7, 1.6], [2, 1.9, 1.7], 'quitina', sobra=.4, sem_id='mt'); m.caixa('pe', (8 + l * 6.4 - 1, 0, 4.4), (8 + l * 6.4 + 1, 1.6, 11.6), 'quitina', sem_id='pe')
    m.caixa('rolo_alto', (2.4, 15.4, 7), (13.6, 17.2, 9), 'ancestral'); m.caixa('rolo_baixo', (2, 3, 7), (14, 4.8, 9), 'ancestral'); m.caixa('teia', (3, 4.6, 8), (13, 15.6, 8), 'seda', vazado=True, brilho=7, px={f: (['4.4.4.4.4.', '4.4.4.4.4.', '4.5.5.5.4.', '45.4.4.54.', '5.5.5.5.5.', '45.4.4.54.', '4.5.5.5.4.', '4444444444', 'vv4vvv4vvv', '4v444v444v', 'vvvvvvvvvv'], {'4': ('seda', 3), '5': ('seda', 5), 'v': ('violeta', 3), '.': ('violeta', 1)}) for f in ('north', 'south')})
    m.grupo('aranha'); m.cx('abdomen', (10.6, 13, 9.4), (2.6, 3, 2.4), 'quitina:metal@3', px={'south': (['...', '.r.', '...'], {'r': ('sangue', 4)})}); m.cx('torax', (10.6, 11, 9.2), (1.8, 1.6, 1.8), 'quitina:metal@3')
    for l in (-1, 1):
        for i, (dy, y) in enumerate(((2.6, 12), (0, 11.2), (-2.4, 10.6))): m.segmento('perna', (10.6 + l * .8, y), (10.6 + l * 2.8, y + dy), .6, .6, 'quitina:metal@3', z=8.8, sem_id=f'pn{i}')
    m.caixa('novelo', (3, 0, 9.6), (6, 3, 12.6), 'seda:cinta@3'); m.caixa('novelo2', (6.4, 0, 10.4), (8.8, 2.4, 12.8), 'violeta:cinta@2.4'); m.segmento('fio', (6, 1.4), (12.8, 3.4), .5, .5, 'seda', z=10.6); m.segmento('fio2', (12.8, 1), (12.8, 3.8), .5, 3.6, 'seda', z=9); return m
def lanterna_torii():
    m = _n('lanterna_torii', 'Lanterna Torii', 'kitsune'); m.grupo('torii'); _prisma(m, 'base', 5, 0, 1.6, 'pedra')
    for l in (-1, 1): m.caixa('pe', (8 + l * 4.6 - 1.3, 0, 6.7), (8 + l * 4.6 + 1.3, 2, 9.3), 'vazio:pedra@2', sem_id='pe'); m.segmento('coluna', (8 + l * 4.6, 1.4), (8 + l * 4.2, 15), 1.7, 1.7, 'laca', sem_id='co'); m.cx('ponta', (8 + l * 7, 17.9, 8), (3, 1.5, 3), 'vazio:madeira@2', (0, 0, l * 14), sem_id='pt')
    m.caixa('viga_baixa', (2, 12, 7.3), (14, 13.4, 8.7), 'laca'); m.caixa('viga', (1.4, 15, 7), (14.6, 16.6, 9), 'laca'); m.caixa('cumeeira', (1.4, 16.5, 6.4), (14.6, 18, 9.6), 'vazio:madeira@2'); m.caixa('placa', (7, 13.2, 7.4), (9, 15.2, 9.2), 'ouro')
    m.grupo('lanterna'); m.caixa('cordao', (7.6, 10.6, 7.6), (8.4, 12.2, 8.4), 'pano_verm'); m.caixa('tampa', (6, 9.8, 6), (10, 10.8, 10), 'vazio:madeira@2'); m.caixa('papel', (5.4, 4.6, 5.4), (10.6, 10, 10.6), 'papel:cinta@4', brilho=15, px={'lados': (['.....', '..r..', '.rrr.', '..r..', '.....'], {'r': ('laca', 3), '.': ('papel', 4)})}); m.caixa('fundo', (6, 3.8, 6), (10, 4.8, 10), 'vazio:madeira@2'); m.caixa('borla', (7.5, 1.5, 7.5), (8.5, 4, 8.5), 'pano_verm'); return m
def trono_valhalla():
    m = _n('trono_valhalla', 'Trono de Valhalla', 'valhalla'); P = 'freixo'; m.grupo('trono'); m.caixa('base', (2, 0, 2), (14, 2, 14.6), 'pedra'); m.caixa('caixa', (3, 2, 3), (13, 7.4, 13), P); m.caixa('frente', (4, 3, 12.8), (12, 6.4, 13.6), 'ouro', px={'south': (['.r.rr.r.', 'r.r..r.r', '.r.rr.r.'], {'r': ('runa', 4)})}); m.caixa('pele', (3.4, 7.2, 4.6), (12.6, 8.8, 13.8), 'pano_cru:pelo@3'); m.cx('pele_cai', (8, 5.8, 14), (7, 3.4, .9), 'pano_cru:pelo@3.4')
    m.caixa('encosto', (3.4, 7, 2.4), (12.6, 18, 4.4), P); m.caixa('placa', (5.4, 9.4, 4.2), (10.6, 16.6, 4.9), 'pano_azul:pano@2.4'); m.losango('runa', (8, 13, 5), 3, 1, 'runa:gema@3', brilho=12)
    for l in (-1, 1):
        m.caixa('montante', (8 + l * 5 - 1, 2, 2.2), (8 + l * 5 + 1, 18.6, 4.8), P + ':madeira@2.4', sem_id='mo'); m.curva('dragao', [(8 + l * 5, 18.4), (8 + l * 6.6, 21), (8 + l * 4.4, 23.4), (8 + l * 2.4, 22)], [2, 1.7, 1.4], [2, 1.7, 1.4], 'ouro', z=3.5, sobra=.4, sem_id='dr'); m.caixa('braco', (8 + l * 5.4 - 1, 10.4, 4), (8 + l * 5.4 + 1, 12, 12.6), P, sem_id='bc'); m.caixa('poste', (8 + l * 5.4 - .8, 2, 10.6), (8 + l * 5.4 + .8, 10.6, 12.4), P, sem_id='po'); m.cx('cabeca', (8 + l * 5.4, 12.4, 13), (1.8, 2.4, 2.6), 'ouro', sem_id='cb'); m.cx('bico', (8 + l * 5.4, 11.8, 14.8), (1, 1.2, 1.6), 'ouro:metal@4', sem_id='bi')
    m.segmento('arco_e', (3.4, 17.6), (8, 20), 1.8, 2, P, z=3.5); m.segmento('arco_d', (12.6, 17.6), (8, 20), 1.8, 1.96, P, z=3.5); return m
def fonte_seiva():
    m = _n('fonte_seiva', 'Fonte de Seiva', 'arboreo'); m.grupo('tronco'); m.curva('tronco', [(5.4, 0), (4.6, 6), (5.4, 12), (8, 16)], [5, 4, 3.4], [5, 4.4, 3.6], 'casca', z=6, sobra=.6)
    for i, (x, z) in enumerate(((1.4, 4), (2.6, 10.4), (8.6, 3))): m.cx(f'raiz_{i + 1}', ((x + 5) / 2, 1, (z + 6) / 2), (abs(x - 5) + 2, 2, 2.2), 'casca', (0, -math.degrees(math.atan2(z - 6, x - 5)), 0), sem_id=f'rz{i}')
    m.cx('no', (6, 9.6, 8.4), (2.4, 2.4, 1.4), 'ambar', brilho=14); m.cx('bica', (6.6, 9, 9.8), (1.8, 1.4, 3.4), 'casca:madeira@3.6', (12, 20, 0)); m.cx('seiva', (7.4, 6, 11.4), (1.3, 6, 1.3), 'ambar', brilho=15)
    m.grupo('pia'); _prisma(m, 'pia', 4.2, 0, 2.6, 'casca:madeira@2.4', 9, 11); _prisma(m, 'pia_borda', 4.6, 2.4, 3.6, 'casca:madeira@3.6', 9, 11); m.caixa('poca', (6.2, 3.2, 8.2), (11.8, 3.9, 13.8), 'ambar:chapado@3', brilho=14)
    m.grupo('copa'); m.cx('copa', (9, 17, 6.4), (9, 4, 8.4), 'folha:musgo@2.6', (0, 10, 0)); m.cx('copa2', (8.4, 19.6, 6.4), (6, 3, 5.6), 'folha:musgo@3.4', (0, 10, 0)); m.cx('copa3', (4.4, 14.4, 7), (4.4, 2.6, 4.4), 'folha:musgo@2.2', (0, -14, 0)); 
    for x, y, z in ((12, 18, 10.4), (6, 19, 9.8), (9, 21.2, 7)): m.cx('flor', (x, y, z), (1.6, 1.6, 1.2), 'petala:chapado@3', sem_id='fl')
    m.caixa('musgo', (3, 1.6, 7.4), (5.6, 3, 9.4), 'musgo'); return m

ITENS = [cadeira, banco, mesa, barril_taverna, lustre, caixao_vampiro, candelabro_gotico, trono_gotico, estandarte_real, forja_ana, relogio_gnomico, harpa_elfica, braseiro_umbral, bau_tesouro_goblin, totem_guerra_orc, pedra_runica_gigante, altar_chama_dragao, lapide_cripta, concha_atlante, totem_lua_lobo, lanterna_feica, altar_faraonico, braseiro_saci, tear_anansi, lanterna_torii, trono_valhalla, fonte_seiva]
